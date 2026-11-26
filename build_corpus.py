#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = []
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Build the corpus: expand mechanical variants, verify, write corpus/manifest.json.

Source layout:
  corpus/src/<scenario>/{V0,T1,T2,S1,S2}.java   hand-written Java variants
  corpus/renames/<scenario>.json                N1, N2, N3, N4, comments
  corpus/src/<scenario>/PY.py                   Python scenario, «typed|wrong» annotations

Marker: ⟦id:class⟧ stands directly before the token the model has to predict.
Everything after the line //---HARNESS--- (Java) or #---HARNESS--- (Python) is
never sent to a model; it only proves that all variants behave identically.
"""
import concurrent.futures as cf
import hashlib
import json
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SRC, RENAMES, GENERATED = ROOT / "corpus/src", ROOT / "corpus/renames", ROOT / "corpus/generated"
MANIFEST = ROOT / "corpus/manifest.json"

# matches: ⟦s03:type⟧OrderLine   ->  id=s03, cls=type
MARKER = re.compile(r"⟦(?P<id>\w+):(?P<cls>call|type|arg|return|cond|syntax)⟧")
# Python annotation choice, matches: «: Money|: str»  ->  typed=": Money", wrong=": str"
ANNOTATION = re.compile(r"«(?P<typed>[^|»]*)\|(?P<wrong>[^»]*)»")
GOLD = re.compile(r"[A-Za-z_][A-Za-z0-9_]*|\S")
HAND_WRITTEN = ("V0", "T1", "T2", "S1", "S2")
JAVA_VARIANTS = ("V0", "N1", "N2", "N3", "N4", "C0", "C1", "T1", "T2", "S1", "S2")
PY_VARIANTS = ("PY_T", "PY_U", "PY_W")


def rename(text, table):
    """Replace whole identifiers simultaneously, so that a table can swap names."""
    if not table:
        return text
    pattern = re.compile(r"(?<![\w])(" + "|".join(map(re.escape, sorted(table, key=len, reverse=True))) + r")(?![\w])")
    return pattern.sub(lambda m: table[m.group(1)], text)


def scoped_rename(text, scopes):
    """Synonym drift: each scope renames identifiers only between two anchor strings."""
    for scope in scopes:
        start = text.index(scope["from"])
        end = text.index(scope["to"], start + len(scope["from"]))
        text = text[:start] + rename(text[start:end], scope["rename"]) + text[end:]
    return text


def insert_comments(text, comments, pick):
    for entry in comments:
        anchor = entry["before"]
        if text.count(anchor) != 1:
            raise ValueError(f"comment anchor must match once: {anchor!r} ({text.count(anchor)}x)")
        index = text.index(anchor)
        line_start = text.rfind("\n", 0, index) + 1
        indent = re.match(r"\s*", text[line_start:]).group(0)
        text = text[:line_start] + f"{indent}// {entry[pick]}\n" + text[line_start:]
    return text


def java_sources(scenario_dir, table):
    v0 = (scenario_dir / "V0.java").read_text()
    out = {name: (scenario_dir / f"{name}.java").read_text() for name in HAND_WRITTEN}
    out["N1"] = rename(v0, table["N1"])
    out["N2"] = rename(v0, table["N2"])
    out["N3"] = scoped_rename(v0, table["N3"])
    out["N4"] = rename(v0, table["N4"])
    out["C0"] = insert_comments(v0, table["comments"], "true")
    out["C1"] = insert_comments(v0, table["comments"], "false")
    return {name: out[name] for name in JAVA_VARIANTS}


def python_sources(path):
    src = path.read_text()
    return {
        "PY_T": ANNOTATION.sub(lambda m: m.group("typed"), src),
        "PY_U": ANNOTATION.sub("", src),
        "PY_W": ANNOTATION.sub(lambda m: m.group("wrong"), src),
    }


def extract_sites(marked):
    sites, clean, pos = [], [], 0
    for m in MARKER.finditer(marked):
        clean.append(marked[pos:m.start()])
        pos = m.end()
        prefix = "".join(clean)
        gold = GOLD.match(marked, pos).group(0)
        sites.append({"site": m.group("id"), "cls": m.group("cls"), "gold": gold, "prefix": prefix,
                      "gold_seen": re.search(rf"(?<!\w){re.escape(gold)}(?!\w)", prefix) is not None})
    clean.append(marked[pos:])
    return sites, "".join(clean)


def check_java(scenario, variant, code):
    with tempfile.TemporaryDirectory() as tmp:
        src = Path(tmp) / "Domain.java"
        src.write_text(code)
        c = subprocess.run(["javac", "-Xlint:none", "-d", tmp, str(src)], capture_output=True, text=True)
        if c.returncode:
            return scenario, variant, None, c.stderr
        r = subprocess.run(["java", "-cp", tmp, "Harness"], capture_output=True, text=True)
        return scenario, variant, r.stdout if r.returncode == 0 else None, r.stderr


def check_python(scenario, variant, code):
    with tempfile.TemporaryDirectory() as tmp:
        src = Path(tmp) / "domain.py"
        src.write_text(code)
        r = subprocess.run([sys.executable, "-I", str(src)], capture_output=True, text=True)
        return scenario, variant, r.stdout if r.returncode == 0 else None, r.stderr


def main():
    if GENERATED.exists():
        shutil.rmtree(GENERATED)
    entries, jobs, problems = [], [], []
    with cf.ThreadPoolExecutor(8) as pool:
        for scenario_dir in sorted(p for p in SRC.iterdir() if p.is_dir()):
            scenario = scenario_dir.name
            is_python = (scenario_dir / "PY.py").exists()
            if is_python:
                sources = python_sources(scenario_dir / "PY.py")
            else:
                sources = java_sources(scenario_dir, json.loads((RENAMES / f"{scenario}.json").read_text()))
            for variant, marked in sources.items():
                sites, clean = extract_sites(marked)
                split = "#---HARNESS---" if is_python else "//---HARNESS---"
                if split not in clean:
                    problems.append(f"{scenario}/{variant}: harness separator missing")
                    continue
                domain = clean.split(split)[0]
                if any(len(s["prefix"]) > len(domain) for s in sites):
                    problems.append(f"{scenario}/{variant}: marker inside harness")
                out = GENERATED / scenario / variant
                out.mkdir(parents=True)
                (out / ("domain.py" if is_python else "Domain.java")).write_text(clean)
                entries.append({"scenario": scenario, "variant": variant, "language": "python" if is_python else "java",
                                "domain_sha256": hashlib.sha256(domain.encode()).hexdigest(), "domain": domain, "sites": sites})
                jobs.append(pool.submit(check_python if is_python else check_java, scenario, variant, clean))
        outputs = {}
        for job in jobs:
            scenario, variant, stdout, stderr = job.result()
            if stdout is None:
                problems.append(f"{scenario}/{variant}: FAILED\n{stderr[:1500]}")
            outputs[(scenario, variant)] = stdout

    # Verify: identical behaviour, same site ids and classes in all variants of a scenario.
    by_scenario = {}
    for e in entries:
        by_scenario.setdefault(e["scenario"], []).append(e)
    for scenario, group in by_scenario.items():
        reference = group[0]
        ref_output = outputs[(scenario, reference["variant"])]
        if not ref_output or not ref_output.strip():
            problems.append(f"{scenario}/{reference['variant']}: harness printed nothing")
        ref_sites = {s["site"]: s["cls"] for s in reference["sites"]}
        for e in group:
            if outputs[(scenario, e["variant"])] != ref_output:
                problems.append(f"{scenario}/{e['variant']}: output differs from {reference['variant']}: "
                                f"{outputs[(scenario, e['variant'])]!r} vs {ref_output!r}")
            sites = {s["site"]: s["cls"] for s in e["sites"]}
            if sites != ref_sites:
                problems.append(f"{scenario}/{e['variant']}: sites differ: {sorted(set(sites.items()) ^ set(ref_sites.items()))}")
            order = [s["site"] for s in e["sites"]]
            if len(order) != len(set(order)):
                problems.append(f"{scenario}/{e['variant']}: duplicate site id")
            if e["variant"] in ("N1", "N2", "N3", "N4", "C0", "C1"):
                pass  # mechanical variants inherit the order of V0

    n_sites = sum(len(e["sites"]) for e in entries)
    print(f"{len(by_scenario)} Szenarien, {len(entries)} Varianten, {n_sites} Messstellen", file=sys.stderr)
    if problems:
        print("\n".join(problems), file=sys.stderr)
        print(f"{len(problems)} Probleme, kein Manifest geschrieben", file=sys.stderr)
        return 1
    MANIFEST.write_text(json.dumps(entries, indent=1, ensure_ascii=False) + "\n")
    print(f"OK: {MANIFEST}", file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())
