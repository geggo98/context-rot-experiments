#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["numpy", "pyarrow", "matplotlib"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Offline analysis of study 3: does the effect grow step by step? Reads only results/experiment.sqlite.

  analyze.py [--scenarios a,b,c]

Writes results/analysis.json, prints the tables. Aborts if a step is only partly measured.
"""
import argparse
import importlib.util
import json
import sqlite3
import sys
from collections import defaultdict
from pathlib import Path

import numpy as np

HERE = Path(__file__).resolve().parent
_spec = importlib.util.spec_from_file_location("study2_analyze", HERE.parent / "study2/analyze.py")
S2 = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(S2)
A = S2.A

DB = HERE / "results/experiment.sqlite"
LADDERS = {"steps": [f"S{i}" for i in range(7)], "dose": [f"D{i}" for i in range(5)]}
SEED = 20261107
METRICS = ("logit", "p1", "lt90", "hit")


def level_table(rows, model, scenario, ladder, keep):
    out = {}
    for variant in LADDERS[ladder]:
        items = [r for r in rows if r["model"] == model and r["scenario"] == scenario and r["variant"] == variant and keep(r) and r["p1"] is not None and not r["off_format"]]
        if items:
            out[variant] = dict(logit=float(np.mean([i["logit"] for i in items])), p1=float(np.mean([i["p1"] for i in items])), lt90=float(np.mean([i["p1"] < 0.9 for i in items])),
                                hit=float(np.mean([i["hit"] for i in items])), saturated=float(np.mean([i["p1"] >= 0.999 for i in items])), n=len(items))
    return out


def slope(values):
    return float(np.polyfit(np.arange(len(values)), values, 1)[0])


def trend(curves, rng, draws=20000):
    """curves: one logit curve per scenario. One-sided permutation test: levels are shuffled within each scenario."""
    matrix = np.array(curves)
    observed = float(np.mean([slope(c) for c in matrix]))
    x = np.arange(matrix.shape[1]) - (matrix.shape[1] - 1) / 2
    denominator = float((x ** 2).sum())
    keys = rng.random((draws, matrix.shape[0], matrix.shape[1]))
    shuffled = np.take_along_axis(np.repeat(matrix[None], draws, axis=0), keys.argsort(axis=2), axis=2)
    null = (shuffled * x).sum(axis=2).mean(axis=1) / denominator
    return observed, float((1 + (null <= observed).sum()) / (draws + 1))


def ladder_summary(rows, model, scenarios, ladder, rng, keep=lambda r: r["cls"] != "syntax"):
    per_scenario = {}
    for scenario in scenarios:
        table = level_table(rows, model, scenario, ladder, keep)
        if len(table) == len(LADDERS[ladder]):
            per_scenario[scenario] = table
    if not per_scenario:
        return None
    levels = LADDERS[ladder]
    curves = {s: [t[v]["logit"] for v in levels] for s, t in per_scenario.items()}
    slopes = {s: slope(c) for s, c in curves.items()}
    falling = {s: sum(c[i + 1] < c[i] for i in range(len(c) - 1)) for s, c in curves.items()}
    values = list(slopes.values())
    observed, p_value = trend(list(curves.values()), rng)
    interval = A.bootstrap(values, rng) if len(values) > 3 else (None, None)
    means = {v: {m: float(np.mean([per_scenario[s][v][m] for s in per_scenario])) for m in (*METRICS, "saturated")} for v in levels}
    steps = {f"{levels[i]}->{levels[i + 1]}": S2.summarize([curves[s][i] - curves[s][i + 1] for s in curves], rng) for i in range(len(levels) - 1)}
    total = S2.summarize([curves[s][0] - curves[s][-1] for s in curves], rng)
    return dict(slope=observed, slope_low=interval[0], slope_high=interval[1], p_trend=p_value, negative=sum(v < 0 for v in values), n=len(values),
                falling=falling, possible=len(levels) - 1, means=means, steps=steps, total=total, curves=curves, slopes=slopes, per_scenario=per_scenario)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--scenarios")
    args = parser.parse_args()
    rng = np.random.default_rng(SEED)
    db = sqlite3.connect(DB)
    rows, noise, sites, gave_up = S2.load(db)
    if not rows:
        sys.exit("keine Messungen")
    expected = defaultdict(int)
    for items in sites.values():
        for s in items:
            expected[(s["scenario"], s["variant"])] += 1
    seen, given_up = defaultdict(int), defaultdict(int)
    for r in rows:
        seen[(r["model"], r["scenario"], r["variant"])] += 1
    for model, prompt_sha in gave_up:
        for s in sites.get(prompt_sha, []):
            given_up[(model, s["scenario"], s["variant"])] += 1
    for (model, scenario, variant), count in seen.items():
        if count + given_up[(model, scenario, variant)] != expected[(scenario, variant)]:
            sys.exit(f"unvollständig: {model} {scenario} {variant}: {count} von {expected[(scenario, variant)]} Stellen")
    strata = {(e["scenario"], e["variant"], s["site"]): s.get("stratum") for e in json.loads((HERE / "corpus/manifest.json").read_text()) for s in e["sites"]}
    for r in rows:
        r["stratum"] = strata.get((r["scenario"], r["variant"], r["site"]))
    scope = args.scenarios.split(",") if args.scenarios else sorted({r["scenario"] for r in rows})
    result = {"scope": scope, "n_rows": len(rows), "noise": S2.noise_summary(noise), "given_up": {"/".join(k): v for k, v in sorted(given_up.items()) if v}, "models": {}}
    for model in sorted({r["model"] for r in rows}):
        result["models"][model] = {}
        for ladder in LADDERS:
            result["models"][model][ladder] = ladder_summary(rows, model, scope, ladder, rng)
            result["models"][model][ladder + "_syntax"] = ladder_summary(rows, model, scope, ladder, rng, keep=lambda r: r["cls"] == "syntax")
        for name in ("fach", "boilerplate"):
            result["models"][model]["steps_" + name] = ladder_summary(rows, model, scope, "steps", rng, keep=lambda r, n=name: r.get("stratum") == n)
    (HERE / "results/analysis.json").write_text(json.dumps(result, indent=1, sort_keys=True) + "\n")
    spent = db.execute("SELECT COALESCE(SUM(cost_usd),0) FROM responses").fetchone()[0]
    print(f"Kosten bisher: {spent:.4f} $; Zeilen: {len(rows)}; aufgegeben: {result['given_up']}; Rauschen: {result['noise']}")
    for model, data in result["models"].items():
        for ladder in LADDERS:
            s = data[ladder]
            if not s:
                continue
            interval = f" ({s['slope_low']:+.2f}…{s['slope_high']:+.2f})" if s["slope_low"] is not None else ""
            control = data[ladder + "_syntax"]
            print(f"\n== {model} {ladder}: Steigung {s['slope']:+.3f}{interval}, fallend {s['negative']}/{s['n']}, Trend p={s['p_trend']:.4f}, Gesamt {S2.fmt(s['total'])}, Syntax-Steigung {control['slope'] if control else float('nan'):+.3f}")
            print("Fallende Schritte je Fachgebiet:", s["falling"], f"von {s['possible']}")
            if ladder == "steps":
                print("Nach Stellenart:", {n: f"{data['steps_' + n]['slope']:+.3f} ({data['steps_' + n]['negative']}/{data['steps_' + n]['n']}), Gesamt {S2.fmt(data['steps_' + n]['total'])}" for n in ("fach", "boilerplate") if data["steps_" + n]})
            print("| Stufe | logit | P(top1) | P<0,9 | Treffer | gesättigt | Schritt |\n|---|---|---|---|---|---|---|")
            levels = LADDERS[ladder]
            for i, v in enumerate(levels):
                m = s["means"][v]
                step = S2.fmt(s["steps"][f"{levels[i - 1]}->{v}"]) if i else ""
                print(f"| {v} | {m['logit']:.2f} | {m['p1']:.3f} | {m['lt90']:.2f} | {m['hit']:.2f} | {m['saturated']:.2f} | {step} |")
            print("Kurven:", {k: [round(x, 2) for x in c] for k, c in s["curves"].items()})
    return 0


if __name__ == "__main__":
    sys.exit(main())
