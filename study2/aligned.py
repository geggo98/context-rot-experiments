#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["numpy", "pyarrow", "matplotlib"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Follow-up to study 2: billing naming good/bad_a measured at the same positions, every rule candidate, no thinning.

  aligned.py --dry-run     forecast
  aligned.py               measure; repeat after any abort, finished requests are skipped
  aligned.py --report      offline, writes results/aligned.md and results/aligned.json

Own database results/aligned.sqlite, so the frozen data of study 2 stay untouched.
Exit codes: 0 done or nothing to do, 1 errors or invalid alignment, 2 budget stop, 75 already running, 130/143 aborted.
"""
import argparse
import fcntl
import hashlib
import importlib.util
import json
import math
import sqlite3
import sys
from pathlib import Path

import numpy as np

HERE = Path(__file__).resolve().parent


def load(name, path):
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


S = load("study2_run", HERE / "run.py")
C = load("study2_build", HERE / "build_corpus.py")
A = load("study1_analyze", HERE.parent / "analyze.py")
R = S.R

R.DB = HERE / "results/aligned.sqlite"
R.LOCK = HERE / "results/.aligned.lock"
R.STATUS = HERE / "results/.aligned.status"
R.MANIFEST = HERE / "corpus/aligned_manifest.json"
SPENT_BY_STUDY2 = 0.3576  # the 1.00 USD limit covers study 2 and this follow-up together
R.BUDGET_USD = 1.00 - SPENT_BY_STUDY2
MODELS = {"luna": "gpt-5.6-luna", "sol": "gpt-6-sol", "terra": "gpt-6.1-terra"}
SCENARIO, CLEAR, BAD = "billing_aligned", "fachlich", "technisch"
SOURCE = HERE / "corpus/src/billing/naming/good.java"
TABLE = HERE / "corpus/renames/billing.json"


def build_manifest():
    """Pairs positions by index. The rename keeps the token sequence, which the asserts below verify."""
    good = SOURCE.read_text().split(C.SPLIT)[0]
    table = json.loads(TABLE.read_text())["naming_a"]
    bad = C.B.rename(good, table)
    entries = {CLEAR: (good, []), BAD: (bad, [])}
    candidates = {name: sum(C.candidates(code), []) for name, (code, _) in entries.items()}
    candidates = {name: sorted(items) for name, items in candidates.items()}
    if len(candidates[CLEAR]) != len(candidates[BAD]):
        sys.exit(f"Zuordnung ungültig: {len(candidates[CLEAR])} gegen {len(candidates[BAD])} Kandidaten")
    for index, ((pos_good, cls_good), (pos_bad, cls_bad)) in enumerate(zip(candidates[CLEAR], candidates[BAD])):
        gold_good, gold_bad = C.B.GOLD.match(good, pos_good).group(0), C.B.GOLD.match(bad, pos_bad).group(0)
        if cls_good != cls_bad or table.get(gold_good, gold_good) != gold_bad:
            sys.exit(f"Zuordnung ungültig an Stelle {index}: {gold_good} ({cls_good}) gegen {gold_bad} ({cls_bad})")
        prefix_good, prefix_bad = good[:pos_good], bad[:pos_bad]
        if prefix_good == prefix_bad:  # names not yet different, nothing to compare
            continue
        for name, prefix, gold, cls in ((CLEAR, prefix_good, gold_good, cls_good), (BAD, prefix_bad, gold_bad, cls_bad)):
            entries[name][1].append({"site": f"c{index:03}", "cls": cls, "gold": gold, "prefix": prefix,
                                     "gold_seen": C.re.search(rf"(?<!\w){C.re.escape(gold)}(?!\w)", prefix) is not None})
    manifest = [{"kind": "aligned", "group": "naming", "scenario": SCENARIO, "variant": name, "language": "java",
                 "domain_sha256": hashlib.sha256(code.encode()).hexdigest(), "domain": code, "sites": sites}
                for name, (code, sites) in entries.items()]
    R.MANIFEST.write_text(json.dumps(manifest, indent=1, ensure_ascii=False) + "\n")
    return manifest


def stages():
    return {f"aligned-{m}": dict(route=route, repeats=1, flex=True, scenarios=(SCENARIO,), variants=(CLEAR, BAD)) for m, route in MODELS.items()}


def measure(args):
    build_manifest()
    R.STAGES.clear()
    R.STAGES.update(stages())
    code = 0
    for name in R.STAGES:
        code = R.run_stage(argparse.Namespace(stage=name, dry_run=args.dry_run, workers=8, timeout=300))
        if code not in (0, 1):
            return code
    return code


def top_tokens(db, route, prefix):
    sha = hashlib.sha256(prefix.encode()).hexdigest()
    rid = db.execute("SELECT MAX(r.response_id) FROM responses r JOIN requests q USING(request_key) WHERE q.prompt_sha256=? AND q.route=? AND r.valid=1", (sha, route)).fetchone()[0]
    if rid is None:
        return None
    return db.execute("SELECT token,logprob FROM token_logprobs WHERE response_id=? AND position=0 AND logprob>-9000 ORDER BY rank", (rid,)).fetchall()


def report():
    manifest = {e["variant"]: {s["site"]: s for s in e["sites"]} for e in json.loads(R.MANIFEST.read_text())}
    db = sqlite3.connect(f"file:{R.DB}?mode=ro", uri=True)
    result, lines = {}, ["# Paar `billing/naming` an denselben Positionen\n"]
    rows = {}
    for model, route in MODELS.items():
        rows[model] = {}
        for site, good in manifest[CLEAR].items():
            bad = manifest[BAD][site]
            a, b = top_tokens(db, route, good["prefix"]), top_tokens(db, route, bad["prefix"])
            if a is None or b is None:
                print(f"aufgegeben: {model} {site}", file=sys.stderr)
                continue
            rows[model][site] = (A.measure([(t, min(p, 0.0)) for t, p in a], good["gold"]), A.measure([(t, min(p, 0.0)) for t, p in b], bad["gold"]), a, b)
    for part, keep in (("semantic", lambda c: c != "syntax"), ("syntax", lambda c: c == "syntax")):
        lines.append(f"\n## {'Semantik' if part == 'semantic' else 'Syntax (Kontrolle)'}\n\n| Modell | Stellen | P(top1) fachlich → technisch | Anteil P<0,9 | logit-Differenz | besser/schlechter/gleich | Soll-Treffer |\n|---|---|---|---|---|---|---|")
        for model in MODELS:
            items = [v for site, v in rows[model].items() if keep(manifest[CLEAR][site]["cls"]) and v[0]["p1"] is not None and v[1]["p1"] is not None]
            diffs = [v[0]["logit"] - v[1]["logit"] for v in items]
            summary = dict(n=len(items), p_good=float(np.mean([v[0]["p1"] for v in items])), p_bad=float(np.mean([v[1]["p1"] for v in items])),
                           lt90_good=float(np.mean([v[0]["p1"] < 0.9 for v in items])), lt90_bad=float(np.mean([v[1]["p1"] < 0.9 for v in items])),
                           diff=float(np.mean(diffs)), better=int(sum(d > 0 for d in diffs)), worse=int(sum(d < 0 for d in diffs)), same=int(sum(d == 0 for d in diffs)),
                           hit_good=float(np.mean([v[0]["hit"] for v in items])), hit_bad=float(np.mean([v[1]["hit"] for v in items])))
            result[f"{model}/{part}"] = summary
            lines.append(f"| {model} | {summary['n']} | {summary['p_good']:.3f} → {summary['p_bad']:.3f} | {summary['lt90_good']:.0%} → {summary['lt90_bad']:.0%} | {summary['diff']:+.2f} | {summary['better']}/{summary['worse']}/{summary['same']} | {summary['hit_good']:.2f} → {summary['hit_bad']:.2f} |")
    lines.append("\n## Alle Stellen\n\n| Stelle | Klasse | Modell | fachlich | technisch |\n|---|---|---|---|---|")
    show = lambda tops: ", ".join(f"`{t.strip() or repr(t)}` {math.exp(p):.3f}" for t, p in tops[:3])
    for site, good in manifest[CLEAR].items():
        tail = lambda s: s["prefix"].rsplit("\n", 1)[-1].strip()[-45:].replace("|", "\\|")
        for model in MODELS:
            if site in rows[model]:
                lines.append(f"| `{tail(good)}` / `{tail(manifest[BAD][site])}` | {good['cls']} | {model} | {show(rows[model][site][2])} | {show(rows[model][site][3])} |")
    (HERE / "results/aligned.md").write_text("\n".join(lines) + "\n")
    (HERE / "results/aligned.json").write_text(json.dumps(result, indent=1, sort_keys=True) + "\n")
    print("\n".join(l for l in lines if not l.startswith("| `")))
    spent = db.execute("SELECT COALESCE(SUM(cost_usd),0) FROM responses").fetchone()[0]
    print(f"Kosten Nachmessung: {spent:.4f} $")
    return 0


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--dry-run", action="store_true")
    parser.add_argument("--report", action="store_true")
    args = parser.parse_args()
    if args.report:
        return report()
    R.RESULTS.mkdir(exist_ok=True)
    lock = open(R.LOCK, "a")
    try:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
    except BlockingIOError:
        print("läuft bereits: " + (R.STATUS.read_text().strip() if R.STATUS.exists() else "?"), file=sys.stderr)
        return 75
    return measure(args)


if __name__ == "__main__":
    sys.exit(main())
