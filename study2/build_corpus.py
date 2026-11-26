#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = []
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Build the corpus of study 2: expand renames, verify behaviour, select measurement sites by rule.

Source layout, see corpus/SPEC.md:
  corpus/src/<scenario>/<dimension>/{good,bad_a,bad_b}.java   minimal examples, naming: renames only
  corpus/src/<scenario>/combined/{TgMg,TgMb,TbMg,TbMb,ALL_BAD}.java
  corpus/renames/<scenario>.json                              naming_a, naming_b, combined_naming
  corpus/super/<example>/{clear,misleading}.v<N>.java

Everything after //---HARNESS--- is never sent to a model; it proves that the variants of a group behave identically.
--only <scenario> checks one scenario and writes nothing. Otherwise writes corpus/manifest.json and corpus/stages.json. Exit: 0 ok, 1 problems (no manifest is written).
"""
import concurrent.futures as cf
import hashlib
import importlib.util
import json
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
_spec = importlib.util.spec_from_file_location("study1_build", HERE.parent / "build_corpus.py")
B = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(B)

SRC, RENAMES, SUPER = HERE / "corpus/src", HERE / "corpus/renames", HERE / "corpus/super"
MANIFEST, STAGES = HERE / "corpus/manifest.json", HERE / "corpus/stages.json"
SPLIT = "//---HARNESS---"
DIMENSIONS = ("naming", "types", "mutability", "functional", "clean", "structure", "pattern")
LEVELS = ("good", "bad_a", "bad_b")
FACTORIAL = ("TgMg", "TgMb", "TbMg", "TbMb")
DEV = ("order", "transfer", "claim")
HELD_OUT = ("loan", "billing", "reservation")
SITES = {"minimal": (5, 1), "combined": (5, 1), "super": (10, 2)}  # semantic, syntax
ONLY = sys.argv[2] if sys.argv[1:2] == ["--only"] else None  # check one scenario, write nothing
ROUTES = {"luna": "gpt-5.6-luna", "sol": "gpt-6-sol", "terra": "gpt-6.1-terra"}

# Masks string and character literals and comments, so that no site lands inside them.
LITERAL = re.compile(r'"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])*\'|//[^\n]*|/\*.*?\*/', re.S)
# matches a trigger directly before an identifier: "return total", "= new", "order.total", "(line", "new Money"
SEMANTIC = re.compile(r"(?P<trigger>return |= |\.|\(|new )(?=[A-Za-z_])")
SYNTAX = re.compile(r"[;{]")
CLS = {"return ": "return", "= ": "assign", ".": "call", "(": "arg", "new ": "type"}


def mask(code):
    return LITERAL.sub(lambda m: " " * len(m.group(0)), code)


def candidates(domain):
    masked = mask(domain)
    # import lines are boilerplate that says nothing about the design
    skip = [(m.start(), m.end()) for m in re.finditer(r"^import [^\n]*$", masked, re.M)]
    inside = lambda pos: any(a <= pos < b for a, b in skip)
    semantic = [(m.end(), CLS[m.group("trigger")]) for m in SEMANTIC.finditer(masked) if not inside(m.end())]
    syntax = [(m.start(), "syntax") for m in SYNTAX.finditer(masked) if not inside(m.start())]
    return semantic, syntax


def common_prefix(a, b):
    n = 0
    for x, y in zip(a, b):
        if x != y:
            break
        n += 1
    return n


def select_sites(scenario, variant, domain, others, quota, stats):
    """Only positions past the first difference from every other variant: the prefix must carry the treatment."""
    floor = max(common_prefix(domain, o) for o in others)
    semantic, syntax = candidates(domain)
    semantic, syntax = [c for c in semantic if c[0] > floor], [c for c in syntax if c[0] > floor]
    stats["semantic"] += len(semantic)
    stats["syntax"] += len(syntax)
    key = lambda c: hashlib.sha256(f"{scenario}|{variant}|{c[0]}".encode()).hexdigest()
    n_semantic, n_syntax = quota
    chosen = sorted(semantic, key=key)[:n_semantic] + sorted(syntax, key=key)[:n_syntax]
    sites = []
    for pos, cls in sorted(chosen):
        prefix = domain[:pos]
        gold = B.GOLD.match(domain, pos).group(0)
        sites.append({"site": f"p{pos}", "cls": cls, "gold": gold, "prefix": prefix,
                      "gold_seen": re.search(rf"(?<!\w){re.escape(gold)}(?!\w)", prefix) is not None})
    return sites, len(semantic) >= n_semantic and len(syntax) >= n_syntax


def groups():
    """Yield (kind, scenario, group, {variant: code})."""
    for scenario_dir in sorted(p for p in SRC.iterdir() if p.is_dir()):
        scenario = scenario_dir.name
        if ONLY and scenario != ONLY:
            continue
        table = json.loads((RENAMES / f"{scenario}.json").read_text())
        for dim in DIMENSIONS:
            if dim == "naming":
                good = (scenario_dir / dim / "good.java").read_text()
                code = {"good": good, "bad_a": B.rename(good, table["naming_a"]), "bad_b": B.rename(good, table["naming_b"])}
            else:
                code = {level: (scenario_dir / dim / f"{level}.java").read_text() for level in LEVELS}
            yield "minimal", scenario, dim, {f"{dim}.{level}": text for level, text in code.items()}
        combined = {}
        for name in FACTORIAL:
            text = (scenario_dir / "combined" / f"{name}.java").read_text()
            combined[f"combined.Ng{name}"] = text
            combined[f"combined.Nb{name}"] = B.rename(text, table["combined_naming"])
        combined["combined.ALL_BAD"] = (scenario_dir / "combined/ALL_BAD.java").read_text()
        yield "combined", scenario, "combined", combined
    if SUPER.exists() and not ONLY:
        for example_dir in sorted(p for p in SUPER.iterdir() if p.is_dir()):
            versions = sorted({m.group(1) for p in example_dir.glob("*.java") if (m := re.search(r"\.v(\d+)\.java$", p.name))}, key=int)
            for version in versions:
                code = {f"{side}.v{version}": (example_dir / f"{side}.v{version}.java").read_text() for side in ("clear", "misleading")}
                yield "super", f"super_{example_dir.name}", f"v{version}", code


def stage(model, scenarios, variants, repeats=1, **extra):
    return dict(route=ROUTES[model], repeats=repeats, flex=True, scenarios=list(scenarios), variants=list(variants), **extra)


def write_stages(entries):
    minimal = [f"{d}.{l}" for d in DIMENSIONS for l in LEVELS]
    combined = sorted({e["variant"] for e in entries if e["kind"] == "combined"})
    core = ["combined.NgTgMg", "combined.ALL_BAD"]
    supers = sorted({e["scenario"] for e in entries if e["kind"] == "super"})
    all_super = sorted({e["variant"] for e in entries if e["kind"] == "super"})
    final_path = SUPER / "FINAL.json"
    final = json.loads(final_path.read_text()) if final_path.exists() else {}  # example -> version, set when the corpus is frozen
    out = {"luna-dev": stage("luna", DEV, minimal + combined),
           "luna-super": stage("luna", supers, all_super),
           "luna-heldout": stage("luna", HELD_OUT, minimal + combined)}
    noise_variants = core + ["naming.good", "naming.bad_b"]
    for model in ("luna", "sol", "terra"):
        out[f"{model}-noise"] = stage(model, DEV, noise_variants, repeats=2, site_filter=noise_variants)
    for model in ("sol", "terra"):
        out[f"{model}-core"] = stage(model, DEV + HELD_OUT, core)
        for example, version in final.items():
            out[f"{model}-super-{example}"] = stage(model, [f"super_{example}"], [f"clear.{version}", f"misleading.{version}"])
        out[f"{model}-factorial"] = stage(model, DEV + HELD_OUT, combined)
        for dim in DIMENSIONS:
            out[f"{model}-{dim}"] = stage(model, DEV + HELD_OUT, [f"{dim}.{l}" for l in LEVELS])
    STAGES.write_text(json.dumps(out, indent=1) + "\n")
    return len(out)


def main():
    entries, jobs, problems = [], [], []
    stats = {"semantic": 0, "syntax": 0}
    with cf.ThreadPoolExecutor(8) as pool:
        for kind, scenario, group, code in groups():
            domains = {}
            for variant, text in code.items():
                if SPLIT not in text:
                    problems.append(f"{scenario}/{variant}: harness separator missing")
                    continue
                domains[variant] = text.split(SPLIT)[0]
                jobs.append((scenario, group, pool.submit(B.check_java, scenario, variant, text)))
            for variant, domain in domains.items():
                others = [d for v, d in domains.items() if v != variant]
                if not others or any(o == domain for o in others):
                    problems.append(f"{scenario}/{variant}: identical to another variant of {group}")
                    continue
                sites, complete = select_sites(scenario, variant, domain, others, SITES[kind], stats)
                if not complete:
                    problems.append(f"{scenario}/{variant}: only {len(sites)} sites past the first difference")
                entries.append({"kind": kind, "group": group, "scenario": scenario, "variant": variant, "language": "java",
                                "domain_sha256": hashlib.sha256(domain.encode()).hexdigest(), "domain": domain, "sites": sites})
        outputs = {}
        for scenario, group, job in jobs:
            _s, variant, stdout, stderr = job.result()
            if stdout is None or not stdout.strip():
                problems.append(f"{scenario}/{variant}: FAILED\n{stderr[:800]}")
            outputs.setdefault((scenario, group), {})[variant] = stdout
    for (scenario, group), by_variant in outputs.items():
        if len(set(by_variant.values())) > 1:
            problems.append(f"{scenario}/{group}: behaviour differs: {by_variant}")

    print(f"{len(entries)} Varianten, {sum(len(e['sites']) for e in entries)} Messstellen; "
          f"Kandidaten nach der ersten Abweichung: {stats['semantic']} Semantik, {stats['syntax']} Syntax", file=sys.stderr)
    for e in entries:
        lines = e["domain"].count("\n")
        low, high = {"minimal": (12, 32), "combined": (45, 110), "super": (10, 200)}[e["kind"]]
        if not low <= lines <= high:
            print(f"Hinweis: {e['scenario']}/{e['variant']} hat {lines} Zeilen", file=sys.stderr)
    if problems:
        print("\n".join(problems), file=sys.stderr)
        print(f"{len(problems)} Probleme, kein Manifest geschrieben", file=sys.stderr)
        return 1
    if ONLY:
        print(f"OK: {ONLY}, nichts geschrieben", file=sys.stderr)
        return 0
    MANIFEST.write_text(json.dumps(entries, indent=1, ensure_ascii=False) + "\n")
    print(f"OK: {MANIFEST}, {write_stages(entries)} Stufen", file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())
