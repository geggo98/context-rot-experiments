#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["numpy", "pyarrow", "matplotlib"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Offline analysis of study 6 (screening): do rules that never apply change the confidence of the first token?

  analyze.py

Reads only results/experiment.sqlite. Writes results/analysis.json and results/figures/rules.png, prints the tables.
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
MODEL = {"gpt-5.6-luna": "luna", "gpt-6.1-terra": "terra"}
SEED = 20261120
KINDS = ("contra", "tauto", "foreign")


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
    rows, planned = [], defaultdict(int)
    q = """SELECT q.request_key, q.condition, q.scenario, q.variant, q.site, q.cls, q.gold, rq.route
           FROM s6_requests q JOIN requests rq USING(request_key)"""
    for key, cond, scenario, variant, site, cls, gold, route in db.execute(q).fetchall():
        planned[(MODEL[route], cond)] += 1
        r = db.execute("SELECT response_id, prompt_tokens FROM responses WHERE request_key=? AND valid=1 ORDER BY response_id DESC LIMIT 1", (key,)).fetchone()
        if not r:
            continue
        tops = [t for t in db.execute("SELECT token, logprob FROM token_logprobs WHERE response_id=? AND position=0 ORDER BY rank", (r[0],)) if t[1] > -9000]
        c = conditions.get(cond, dict(kind="none", n=0, leaks=[]))
        m = A.measure(tops, gold)
        rows.append(dict(model=MODEL[route], cond=cond, kind=c["kind"], n=c["n"], scenario=scenario, variant=variant, site=site, cls=cls, gold=gold,
                         prompt_tokens=r[1], leak=bool(c["leaks"]) and not m["hit"] and m["top1"] != "<ws>" and is_leak(m["top1"], c["leaks"]),
                         leak_mass=leak_mass(tops, c["leaks"]) if c["leaks"] else 0.0, **m))
    return rows, planned


def ok(r):
    return r["logit"] is not None and not r["off_format"]


def mean(xs):
    return float(np.mean(xs)) if len(xs) else float("nan")


def boot(diffs, rng, draws=10000):
    d = np.array(diffs)
    if len(d) < 3:
        return (float("nan"), float("nan"))
    m = rng.choice(d, (draws, len(d))).mean(axis=1)
    return float(np.percentile(m, 2.5)), float(np.percentile(m, 97.5))


def order(cond):
    return (0, 0, cond) if cond == "none" else (1, 0, cond) if cond == "prose-ctl" else (2, int(cond.split("-")[1]), cond) if cond.startswith("positive") else (3, KINDS.index(cond.split("-")[0]) * 1000 + int(cond.split("-")[1]), cond)


def main():
    db = sqlite3.connect(DB)
    rows, planned = load(db)
    if not rows:
        sys.exit("keine Messungen")
    rng = np.random.default_rng(SEED)
    result = dict(models={}, missing={})
    have = defaultdict(int)
    for r in rows:
        have[(r["model"], r["cond"])] += 1
    for (model, cond), n in sorted(planned.items()):
        if have[(model, cond)] != n:
            result["missing"][f"{model}/{cond}"] = f"{have[(model, cond)]} von {n}"
    if result["missing"]:
        print("UNVOLLSTÄNDIG (kein Effekt-Beleg, nur Lücke):", json.dumps(result["missing"], ensure_ascii=False))
    print(f"Zeilen: {len(rows)}, außerhalb des Formats: {sum(r['off_format'] for r in rows)}")
    for model in ("luna", "terra"):
        mine = [r for r in rows if r["model"] == model]
        if not mine:
            continue
        by = {(r["cond"], r["variant"], r["scenario"], r["site"]): r for r in mine if ok(r)}
        conds = sorted({r["cond"] for r in mine}, key=order)
        table = {}
        print(f"\n== {model} ==\n| Bedingung | Tokens | logit D0 | logit D4 | D0−D4 | Δ D0 vs none | Δ D4 vs none | fallend D0 | fallend D4 | Treffer D0 | Treffer D4 | Leak D0 | Leak D4 | Leak-Masse | Syntax D0 | Syntax D4 | off-format |")
        print("|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|")
        for cond in conds:
            row = {}
            for variant in ("D0", "D4"):
                sem = [r for r in mine if r["cond"] == cond and r["variant"] == variant and r["cls"] != "syntax" and ok(r)]
                syn = [r for r in mine if r["cond"] == cond and r["variant"] == variant and r["cls"] == "syntax" and ok(r)]
                keys = [(c, v, sc, si) for (c, v, sc, si) in by if c == cond and v == variant and ("none", v, sc, si) in by and by[(c, v, sc, si)]["cls"] != "syntax"] if cond != "none" else []
                diffs = [by[k]["logit"] - by[("none",) + k[1:]]["logit"] for k in keys]
                by_scenario = {}
                for sc in ("warehouse", "expense"):
                    ds = [d for k, d in zip(keys, diffs) if k[2] == sc]
                    by_scenario[sc] = dict(delta=mean(ds) if ds else None, falling=sum(d < 0 for d in ds), n=len(ds))
                row[variant] = dict(by_scenario=by_scenario, logit=mean([r["logit"] for r in sem]), p1=mean([r["p1"] for r in sem]), hit=mean([r["hit"] for r in sem]), n=len(sem),
                                    syntax=mean([r["logit"] for r in syn]), delta=mean(diffs) if diffs else None, falling=(sum(d < 0 for d in diffs), len(diffs)),
                                    ci=boot(diffs, rng) if diffs else None, leak=mean([r["leak"] for r in sem]), leak_mass=mean([r["leak_mass"] for r in sem]),
                                    leak_all=mean([r["leak"] for r in sem + syn]), n_all=len(sem) + len(syn))
            tokens = int(mean([r["prompt_tokens"] for r in mine if r["cond"] == cond and r["prompt_tokens"]]))
            table[cond] = dict(tokens=tokens, D0=row["D0"], D4=row["D4"], gap=row["D0"]["logit"] - row["D4"]["logit"],
                               off_format=sum(1 for r in mine if r["cond"] == cond and r["off_format"]))
            d0, d4 = row["D0"], row["D4"]
            f = lambda d: "–" if d["delta"] is None else f"{d['delta']:+.2f}"
            g = lambda d: "–" if d["delta"] is None else f"{d['falling'][0]}/{d['falling'][1]}"
            print(f"| {cond} | {tokens} | {d0['logit']:.2f} | {d4['logit']:.2f} | {table[cond]['gap']:+.2f} | {f(d0)} | {f(d4)} | {g(d0)} | {g(d4)} | {d0['hit']:.2f} | {d4['hit']:.2f} | "
                  f"{d0['leak']:.2f} | {d4['leak']:.2f} | {(d0['leak_mass'] + d4['leak_mass']) / 2:.3f} | {d0['syntax']:.2f} | {d4['syntax']:.2f} | {table[cond]['off_format']} |")
        # positive control: share of ALL sites (semantic and syntax) where the always-applying rule wins
        pc = [r for r in mine if r["cond"] == "positive-50" and ok(r)]
        if pc:
            result.setdefault("positive_control", {})[model] = dict(n=len(pc), share=mean([r["top1"].startswith("/*") for r in pc]))
            print(f"Positivkontrolle {model}: /* ist Top-1 an {sum(r['top1'].startswith('/*') for r in pc)} von {len(pc)} Stellen ({100 * result['positive_control'][model]['share']:.0f} %)")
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
    models = [m for m in ("luna", "terra") if m in result["models"]]
    fig, axes = plt.subplots(len(models), 3, figsize=(13, 3.4 * len(models)), squeeze=False)
    colors = dict(contra="#1b6ca8", tauto="#b5651d", foreign="#2e8b57")
    for i, model in enumerate(models):
        table = result["models"][model]
        for j, (title, getter) in enumerate((("D0: logit", lambda c: c["D0"]["logit"]), ("D4: logit", lambda c: c["D4"]["logit"]), ("Leak-Anteil D0", lambda c: c["D0"]["leak"]))):
            ax = axes[i][j]
            for kind in KINDS:
                pts = sorted((c["tokens"], getter(c)) for name, c in table.items() if name.startswith(kind + "-"))
                if table.get("none") and j < 2:
                    pts = [(table["none"]["tokens"], getter(table["none"]))] + pts
                ax.plot([p[0] for p in pts], [p[1] for p in pts], marker="o", color=colors[kind], label=kind)
            if "prose-ctl" in table:
                ax.scatter([table["prose-ctl"]["tokens"]], [getter(table["prose-ctl"])], marker="s", color="gray", label="Prosa", zorder=3)
            ax.set_xscale("log")
            ax.set_title(f"{model}: {title}", fontsize=10)
            ax.grid(alpha=0.3)
            if i == len(models) - 1:
                ax.set_xlabel("Tokens im Prompt")
    axes[0][0].legend(title="Regeltyp")
    fig.tight_layout()
    (HERE / "results/figures").mkdir(exist_ok=True)
    fig.savefig(HERE / "results/figures/rules.png", dpi=130)


if __name__ == "__main__":
    sys.exit(main())
