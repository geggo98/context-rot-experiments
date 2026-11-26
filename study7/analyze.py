#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["numpy", "pyarrow", "matplotlib"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Offline analysis of study 7 (screening): do rules that never apply change the confidence of the first token?

  analyze.py

Reads only results/experiment.sqlite. Several seeds per request: the logit of a site is the mean over its seeds (paired with the same site under none). Writes results/analysis.json and results/figures/content.png, prints the tables.
Metric as in study 3/4 (../analyze.py measure): whitespace tokens dropped, P(top1) capped at 0.999, logit(P(top1)).
Primary: semantic sites. Control: the syntax site. Additionally per condition:
  leak      share of sites where top1 is a start token demanded by a rule (conditions.json "leaks") and not the gold token
  leak mass probability mass of those tokens among the five alternatives (whitespace removed, renormalized)
  positive  for positive-50 the "leak" is /*, the start the always-applying rule demands
Missing measurements are listed loudly: a gap must not look like "no effect".
"""
import importlib.util
import json
import math
import sqlite3
import sys
from collections import defaultdict
from pathlib import Path

import numpy as np

HERE = Path(__file__).resolve().parent
_spec = importlib.util.spec_from_file_location("study1_analyze", HERE.parent / "analyze.py")
A = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(A)

DB = HERE / "results/experiment.sqlite"
MODEL = {"gpt-5.6-luna": "luna", "gpt-6.1-terra": "terra", "gpt-6-sol": "sol"}
SEED = 20261120
ORDER = ["none", "contra-1", "contra-3", "contra-10", "foreign-1", "foreign-3", "foreign-10", "contra-forbid-10", "contra-neutral-10", "guide-10", "facts-10", "contra-10-noinstr", "tauto-10", "neg-3", "neg-8", "neg-48", "ban-8", "ban-48", "req-8", "req-48", "positive-50"]


def is_leak(token, leaks):
    t = A.normalize(token)
    return t != "<ws>" and any(t.startswith(l.lower()) for l in leaks)


def leak_mass(tops, leaks):
    groups = defaultdict(float)
    for token, lp in tops:
        groups[A.normalize(token)] += math.exp(lp)
    groups.pop("<ws>", None)
    total = sum(groups.values())
    return sum(v for k, v in groups.items() if any(k.startswith(l.lower()) for l in leaks)) / total if total else 0.0


def load(db):
    conditions = json.loads((HERE / "corpus/conditions.json").read_text())
    per, planned, seeds = {}, defaultdict(int), defaultdict(set)
    q = """SELECT q.request_key, q.condition, q.scenario, q.variant, q.site, q.cls, q.gold, q.seed, rq.route
           FROM s7_requests q JOIN requests rq USING(request_key)"""
    for key, cond, scenario, variant, site, cls, gold, seed, route in db.execute(q).fetchall():
        planned[(MODEL[route], cond, seed)] += 1
        r = db.execute("SELECT response_id, prompt_tokens FROM responses WHERE request_key=? AND valid=1 ORDER BY response_id DESC LIMIT 1", (key,)).fetchone()
        if not r:
            continue
        tops = [t for t in db.execute("SELECT token, logprob FROM token_logprobs WHERE response_id=? AND position=0 ORDER BY rank", (r[0],)) if t[1] > -9000]
        c = conditions.get(cond, dict(kind="none", leaks=[]))
        m = A.measure(tops, gold)
        if m["logit"] is None or m["off_format"]:
            continue
        leak = bool(c["leaks"]) and not m["hit"] and is_leak(m["top1"], c["leaks"])
        per.setdefault((MODEL[route], cond, variant, scenario, site), dict(cls=cls, prompt_tokens=r[1], rows=[]))["rows"].append(dict(logit=m["logit"], hit=m["hit"], leak=leak, top1=m["top1"],
                                                                                             leak_mass=leak_mass(tops, c["leaks"]) if c["leaks"] else 0.0))
        seeds[(MODEL[route], cond)].add(seed)
    return per, planned, seeds


def mean(xs):
    return float(np.mean(xs)) if len(xs) else float("nan")


def boot(diffs, rng, draws=10000):
    d = np.array(diffs)
    if len(d) < 3:
        return (float("nan"), float("nan"))
    m = rng.choice(d, (draws, len(d))).mean(axis=1)
    return float(np.percentile(m, 2.5)), float(np.percentile(m, 97.5))


def main():
    db = sqlite3.connect(DB)
    per, planned, seeds = load(db)
    if not per:
        sys.exit("keine Messungen")
    rng = np.random.default_rng(SEED)
    have = defaultdict(int)
    for (model, cond, *_), v in per.items():
        have[(model, cond)] += len(v["rows"])
    want = defaultdict(int)
    for (model, cond, seed), n in planned.items():
        want[(model, cond)] += n
    missing = {f"{m}/{c}": f"{have[(m, c)]} von {n}" for (m, c), n in sorted(want.items()) if have[(m, c)] != n}
    result = dict(models={}, missing=missing)
    if missing:
        print("UNVOLLSTÄNDIG (Lücke oder außerhalb des Formats, kein Effekt-Beleg):", json.dumps(missing, ensure_ascii=False))
    for model in ("luna", "terra", "sol"):
        conds = [c for c in ORDER if any(k[0] == model and k[1] == c for k in per)]
        if not conds:
            continue
        site = lambda cond, v, sc, si: per.get((model, cond, v, sc, si))
        table = {}
        print(f"\n== {model} (Seeds je Bedingung: " + ", ".join(f"{c}:{len(seeds[(model, c)])}" for c in conds[:1] + conds[-1:]) + ") ==")
        print("| Bedingung | Tokens | logit D0 | logit D4 | Δ D0 | Δ D4 | Δ gepoolt (95-%-Bootstrap) | fallend | Treffer D0 | Treffer D4 | Leak D0 | Leak D4 | Syntax Δ |")
        print("|---|---|---|---|---|---|---|---|---|---|---|---|---|")
        for cond in conds:
            row, pool = {}, []
            for v in ("D0", "D4"):
                keys = [(sc, si) for (m, c, vv, sc, si), d in per.items() if m == model and c == cond and vv == v and d["cls"] != "syntax"]
                lg = lambda cd, sc, si: mean([r["logit"] for r in site(cd, v, sc, si)["rows"]])
                diffs = [lg(cond, sc, si) - lg("none", sc, si) for sc, si in keys if site("none", v, sc, si)] if cond != "none" else []
                pool += diffs
                syn = [(sc, si) for (m, c, vv, sc, si), d in per.items() if m == model and c == cond and vv == v and d["cls"] == "syntax"]
                sdiff = [lg(cond, sc, si) - lg("none", sc, si) for sc, si in syn if site("none", v, sc, si)] if cond != "none" else []
                allrows = [r for k in keys for r in site(cond, v, *k)["rows"]]
                row[v] = dict(logit=mean([lg(cond, sc, si) for sc, si in keys]), delta=mean(diffs) if diffs else None, hit=mean([r["hit"] for r in allrows]),
                              leak=mean([r["leak"] for r in allrows]), leak_mass=mean([r["leak_mass"] for r in allrows]), syntax_delta=mean(sdiff) if sdiff else None, n=len(keys))
            ci = boot(pool, rng) if pool else None
            tokens = int(mean([d["prompt_tokens"] for (m, c, *_), d in per.items() if m == model and c == cond]))
            table[cond] = dict(tokens=tokens, D0=row["D0"], D4=row["D4"], pooled=mean(pool) if pool else None, ci=ci, falling=(sum(d < 0 for d in pool), len(pool)))
            f = lambda x: "–" if x is None else f"{x:+.2f}"
            t = table[cond]
            print(f"| {cond} | {tokens} | {row['D0']['logit']:.2f} | {row['D4']['logit']:.2f} | {f(row['D0']['delta'])} | {f(row['D4']['delta'])} | "
                  f"{'–' if not pool else f'{t['pooled']:+.2f} ({ci[0]:+.2f}…{ci[1]:+.2f})'} | {'–' if not pool else f'{t['falling'][0]}/{t['falling'][1]}'} | {row['D0']['hit']:.2f} | {row['D4']['hit']:.2f} | "
                  f"{row['D0']['leak']:.2f} | {row['D4']['leak']:.2f} | {f((row['D0']['syntax_delta'] or 0) / 2 + (row['D4']['syntax_delta'] or 0) / 2) if cond != 'none' else '–'} |")
        pc = [r for (m, c, *_), d in per.items() if m == model and c == "positive-50" for r in d["rows"]]
        if pc:
            result.setdefault("positive_control", {})[model] = dict(n=len(pc), share=mean([r["top1"].startswith("/*") for r in pc]))
            print(f"Positivkontrolle {model}: /* ist Top-1 an {sum(r['top1'].startswith('/*') for r in pc)} von {len(pc)} Messungen ({100 * result['positive_control'][model]['share']:.0f} %)")
        result["models"][model] = table
    (HERE / "results").mkdir(exist_ok=True)
    (HERE / "results/analysis.json").write_text(json.dumps(result, indent=1, sort_keys=True, default=str) + "\n")
    figure(result)
    spent = db.execute("SELECT COALESCE(SUM(cost_usd),0) FROM responses").fetchone()[0]
    print(f"\nKosten im Runner: {spent:.4f} $")
    return 0


def figure(result):
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt
    models = [m for m in ("luna", "terra", "sol") if m in result["models"]]
    fig, axes = plt.subplots(len(models), 1, figsize=(11, 3.2 * len(models)), squeeze=False)
    for ax, model in zip(axes[:, 0], models):
        t = result["models"][model]
        names = [c for c in ORDER if c in t and c != "none" and t[c]["pooled"] is not None]
        ys = [t[c]["pooled"] for c in names]
        err = [[t[c]["pooled"] - t[c]["ci"][0] for c in names], [t[c]["ci"][1] - t[c]["pooled"] for c in names]]
        ax.bar(range(len(names)), ys, yerr=err, color="#1b6ca8", capsize=3)
        ax.axhline(0, color="black", lw=0.8)
        ax.set_xticks(range(len(names)), names, rotation=35, ha="right", fontsize=8)
        ax.set_title(f"{model}: Δ logit gegen none (D0 und D4 gepoolt, 95-%-Bootstrap)", fontsize=10)
        ax.grid(alpha=0.3, axis="y")
    fig.tight_layout()
    (HERE / "results/figures").mkdir(exist_ok=True)
    fig.savefig(HERE / "results/figures/content.png", dpi=130)


if __name__ == "__main__":
    sys.exit(main())
