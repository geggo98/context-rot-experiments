#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = []
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Build the ladders of study 3, verify behaviour, select sites by rule. See corpus/SPEC.md.

  corpus/src/<scenario>/S0..S4.java       hand-written, each step adds one defect to the step before
  corpus/renames/<scenario>.json          ladder_technical, ladder_wrong (S5, S6 from S4), dose (D0..D4 from S0)

--only <scenario> checks one scenario and writes nothing. Otherwise writes corpus/manifest.json and corpus/stages.json.
Exit: 0 ok, 1 problems (no manifest is written).
"""
import concurrent.futures as cf
import hashlib
import importlib.util
import json
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent


def load(name, path):
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


argv, sys.argv = sys.argv, sys.argv[:1]  # the study 2 builder reads --only itself
C = load("study2_build", HERE.parent / "study2/build_corpus.py")
sys.argv = argv
B = C.B

SRC, RENAMES = HERE / "corpus/src", HERE / "corpus/renames"
MANIFEST, STAGES = HERE / "corpus/manifest.json", HERE / "corpus/stages.json"
ONLY = sys.argv[2] if sys.argv[1:2] == ["--only"] else None
DEV = ("parking", "payroll", "warehouse")
HELD_OUT = ("ticketing", "rental", "expense")
STEPS = tuple(f"S{i}" for i in range(7))
DOSES = tuple(f"D{i}" for i in range(5))
SEMANTIC, SYNTAX = 9, 1  # 15 per step would exceed the budget: the ladders are longer than planned
# Every step measures this mix. Unstratified, JDK and keyword gold tokens rise from 20 % of the candidates in S0 to 67 % in S4.
QUOTA = {"fach": 5, "boilerplate": 4, "syntax": SYNTAX}
STEP_GROUPS = (("S0",), ("S1",), ("S2",), ("S3",), ("S4", "S5", "S6"))  # S4 to S6 differ only in names and share their sites
ROUTES = {"luna": "gpt-5.6-luna", "sol": "gpt-6-sol", "terra": "gpt-6.1-terra"}


def key(*parts):
    return hashlib.sha256("|".join(map(str, parts)).encode()).hexdigest()


def dose_tables(entries, scenario):
    """D1 renames the first half to technical, D2 all, D3 the first half to wrong and the rest technical, D4 all to wrong."""
    ordered = sorted(entries, key=lambda e: key(scenario, e["id"]))
    half = {e["id"] for e in ordered[:len(ordered) // 2]}
    return {"D0": {},
            "D1": {e["id"]: e["technical"] for e in ordered if e["id"] in half},
            "D2": {e["id"]: e["technical"] for e in ordered},
            "D3": {e["id"]: e["wrong"] if e["id"] in half else e["technical"] for e in ordered},
            "D4": {e["id"]: e["wrong"] for e in ordered}}


def line_repeated(domain, pos):
    """Is the whole line around pos already in the prefix, so that the model could simply copy it?"""
    start = domain.rfind("\n", 0, pos) + 1
    end = domain.find("\n", pos)
    line = domain[start:end if end >= 0 else len(domain)].strip()
    return line in {l.strip() for l in domain[:start].split("\n")}


def stratum(domain, pos, cls, own):
    """fach: gold is a name from this file's rename tables. boilerplate: JDK or keyword. None: copied line, never measured."""
    if cls == "syntax":
        return "syntax"
    if line_repeated(domain, pos):
        return None
    return "fach" if B.GOLD.match(domain, pos).group(0) in own else "boilerplate"


def stepped_sites(scenario, group, own):
    """Fixed quotas per stratum past the first difference from every other step, so that all steps measure the same mix.

    group: {variant: (domain, others, table)}; the first variant holds the original names. Variants of one group
    share their token sequence and therefore get the same candidate indices, which is verified here.
    """
    lists = {v: sorted(sum(C.candidates(d), [])) for v, (d, _o, _t) in group.items()}
    reference, *rest = group
    sizes = {len(items) for items in lists.values()}
    if len(sizes) != 1:
        return None, None, f"{scenario}: candidates of {'+'.join(group)} differ in number: {sizes}"
    gold = lambda v, i: B.GOLD.match(group[v][0], lists[v][i][0]).group(0)
    for v in rest:
        for i, (_pos, cls) in enumerate(lists[v]):
            if cls != lists[reference][i][1] or gold(v, i) != group[v][2].get(gold(reference, i), gold(reference, i)):
                return None, None, f"{scenario}: {v} is not aligned with {reference} at candidate {i}"
    floors = {v: max(C.common_prefix(d, o) for o in others) for v, (d, others, _t) in group.items()}
    strata = {name: [] for name in QUOTA}
    for i, (pos, cls) in enumerate(lists[reference]):
        name = stratum(group[reference][0], pos, cls, own)
        if name and all(lists[v][i][0] > floors[v] for v in group):
            strata[name].append(i)
    order = lambda i: key(scenario, "+".join(group), i)
    chosen = {i: name for name, items in strata.items() for i in sorted(items, key=order)[:QUOTA[name]]}
    label = (lambda i, pos: f"c{i:03}") if rest else (lambda i, pos: f"p{pos}")
    sites = {v: [dict(site(group[v][0], lists[v][i][0], lists[v][i][1], label(i, lists[v][i][0])), stratum=chosen[i]) for i in sorted(chosen)] for v in group}
    return sites, {name: len(items) for name, items in strata.items()}, None


def site(domain, pos, cls, name):
    prefix = domain[:pos]
    gold = B.GOLD.match(domain, pos).group(0)
    return {"site": name, "cls": cls, "gold": gold, "prefix": prefix, "gold_seen": re.search(rf"(?<!\w){re.escape(gold)}(?!\w)", prefix) is not None}


def aligned_sites(scenario, domains):
    """The same candidate index in every dose. A rename keeps the token sequence, which is verified here."""
    lists = {v: sorted(sum(C.candidates(d), [])) for v, d in domains.items()}
    sizes = {len(items) for items in lists.values()}
    if len(sizes) != 1:
        return None, f"{scenario}: dose candidates differ in number: {sizes}"
    names = list(domains)
    floor = max(C.common_prefix(domains[a], domains[b]) for a in names for b in names if a < b)
    reference = lists["D0"]
    usable = [i for i, (pos, cls) in enumerate(reference) if all(lists[v][i][1] == cls for v in names) and all(lists[v][i][0] > floor for v in names)]
    order = lambda i: key(scenario, "dose", i)
    semantic = sorted((i for i in usable if reference[i][1] != "syntax"), key=order)[:SEMANTIC]
    syntax = sorted((i for i in usable if reference[i][1] == "syntax"), key=order)[:SYNTAX]
    chosen = sorted(semantic + syntax)
    if len(semantic) < SEMANTIC or len(syntax) < SYNTAX:
        return None, f"{scenario}: only {len(semantic)} semantic and {len(syntax)} syntax dose sites"
    return {v: [site(domains[v], lists[v][i][0], lists[v][i][1], f"c{i:03}") for i in chosen] for v in names}, None


def main():
    entries, jobs, problems = [], [], []
    stats = []
    with cf.ThreadPoolExecutor(8) as pool:
        for scenario in DEV + HELD_OUT:
            if ONLY and scenario != ONLY:
                continue
            directory = SRC / scenario
            if not directory.exists():
                problems.append(f"{scenario}: missing")
                continue
            table = json.loads((RENAMES / f"{scenario}.json").read_text())
            code = {f"S{i}": (directory / f"S{i}.java").read_text() for i in range(5)}
            code["S5"] = B.rename(code["S4"], table["ladder_technical"])
            code["S6"] = B.rename(code["S4"], table["ladder_wrong"])
            tables = dose_tables(table["dose"], scenario)
            code |= {d: B.rename(code["S0"], t) for d, t in tables.items()}
            for variant, text in code.items():
                if C.SPLIT not in text:
                    problems.append(f"{scenario}/{variant}: harness separator missing")
                    continue
                jobs.append((scenario, pool.submit(B.check_java, scenario, variant, text)))
            domains = {v: t.split(C.SPLIT)[0] for v, t in code.items() if C.SPLIT in t}
            own = set(table["ladder_technical"]) | {e["id"] for e in table["dose"]}
            renames = {"S5": table["ladder_technical"], "S6": table["ladder_wrong"]}
            for steps in STEP_GROUPS:
                if any(step not in domains for step in steps):
                    continue
                others = {step: [domains[s] for s in STEPS if s != step and s in domains] for step in steps}
                identical = [step for step in steps if any(o == domains[step] for o in others[step])]
                if identical:
                    problems += [f"{scenario}/{step}: identical to another step" for step in identical]
                    continue
                sites, counts, problem = stepped_sites(scenario, {step: (domains[step], others[step], renames.get(step, {})) for step in steps}, own)
                if problem:
                    problems.append(problem)
                    continue
                short = [f"{counts[name]} {name}" for name in QUOTA if counts[name] < QUOTA[name]]
                if short:
                    problems.append(f"{scenario}/{'+'.join(steps)}: only {', '.join(short)} candidates past the first difference")
                for step in steps:
                    stats.append((scenario, step, counts["fach"], counts["boilerplate"], counts["syntax"], domains[step].count("\n")))
                    entries.append(dict(kind="steps", group="steps", scenario=scenario, variant=step, language="java",
                                        domain_sha256=hashlib.sha256(domains[step].encode()).hexdigest(), domain=domains[step], sites=sites[step]))
            dose_sites, problem = aligned_sites(scenario, {d: domains[d] for d in DOSES if d in domains})
            if problem:
                problems.append(problem)
            else:
                for d, sites in dose_sites.items():
                    entries.append(dict(kind="dose", group="dose", scenario=scenario, variant=d, language="java",
                                        domain_sha256=hashlib.sha256(domains[d].encode()).hexdigest(), domain=domains[d], sites=sites))
        outputs = {}
        for scenario, job in jobs:
            _s, variant, stdout, stderr = job.result()
            if stdout is None or not stdout.strip():
                problems.append(f"{scenario}/{variant}: FAILED\n{stderr[:800]}")
            outputs.setdefault(scenario, {})[variant] = stdout
    for scenario, by_variant in outputs.items():
        if len(set(by_variant.values())) > 1:
            problems.append(f"{scenario}: behaviour differs: {by_variant}")
    print(f"{len(entries)} Varianten, {sum(len(e['sites']) for e in entries)} Messstellen", file=sys.stderr)
    for s in stats:
        print("  %s %s: %d Fach-, %d Boilerplate- und %d Syntax-Kandidaten, %d Zeilen" % s, file=sys.stderr)
    if problems:
        print("\n".join(problems), file=sys.stderr)
        print(f"{len(problems)} Probleme, kein Manifest geschrieben", file=sys.stderr)
        return 1
    if ONLY:
        print(f"OK: {ONLY}, nichts geschrieben", file=sys.stderr)
        return 0
    MANIFEST.write_text(json.dumps(entries, indent=1, ensure_ascii=False) + "\n")
    variants = list(STEPS + DOSES)
    stage = lambda model, scenarios, chosen=variants, repeats=1, **extra: dict(route=ROUTES[model], repeats=repeats, flex=True, scenarios=list(scenarios), variants=list(chosen), **extra)
    stages = {"luna-dev": stage("luna", DEV), "luna-heldout": stage("luna", HELD_OUT)}
    for model in ("luna", "sol", "terra"):
        noise = ["S0", "S6"]
        stages[f"{model}-noise"] = stage(model, DEV, noise, repeats=2, site_filter=noise)
    for model in ("terra", "sol"):
        stages[f"{model}-all"] = stage(model, DEV + HELD_OUT)
    STAGES.write_text(json.dumps(stages, indent=1) + "\n")
    print(f"OK: {MANIFEST}, {len(stages)} Stufen", file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())
