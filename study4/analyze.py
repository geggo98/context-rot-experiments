#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["numpy", "pyarrow", "matplotlib"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Offline analysis of study 4 (screening): does filler text before the code change the confidence of the first token?

  analyze.py

Reads only results/experiment.sqlite (and, read-only, ../study3 for the drift check). Writes results/analysis.json and
results/figures/size.png, prints the tables. Same metric as study 3 (../analyze.py measure): whitespace tokens dropped,
P(top1) capped at 0.999, logit(P(top1)). Primary: semantic sites. Control: the syntax site.
Missing measurements are listed loudly: a gap must not look like "no effect".
"""
import importlib.util
import json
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
STUDY3_DB = HERE.parent / "study3/results/experiment.sqlite"
# s4_requests.stage keeps the first stage that planned a request; identical requests of later stages carry that label. So rows are
# selected by content: everything except the five pilot requests (body with prompt_cache_key, a parameter dropped afterwards).
MODEL = {"gpt-5.6-luna": "luna", "gpt-6.1-terra": "terra", "gpt-6-sol": "sol"}
SEED = 20261120
KINDS = ("prose", "math", "code", "foreign")


def load(db):
    conditions = json.loads((HERE / "corpus/conditions.json").read_text())
    rows, planned = [], defaultdict(int)
    q = """SELECT q.request_key, q.stage, q.condition, q.scenario, q.variant, q.site, q.cls, q.gold, q.gold_seen, rq.route
           FROM s4_requests q JOIN requests rq USING(request_key) WHERE rq.body NOT LIKE '%prompt_cache_key%'"""
    for key, stage, cond, scenario, variant, site, cls, gold, seen, route in db.execute(q).fetchall():
        planned[(MODEL[route], cond)] += 1
        r = db.execute("SELECT response_id, prompt_tokens FROM responses WHERE request_key=? AND valid=1 ORDER BY response_id DESC LIMIT 1", (key,)).fetchone()
        if not r:
            continue
        tops = [t for t in db.execute("SELECT token, logprob FROM token_logprobs WHERE response_id=? AND position=0 ORDER BY rank", (r[0],)) if t[1] > -9000]
        c = conditions.get(cond)
        rows.append(dict(model=MODEL[route], stage="replay" if cond == "study3" else "main", cond=cond, kind=c["kind"] if c else cond, size=c["size"] if c else 0, scenario=scenario, variant=variant,
                         site=site, cls=cls, gold=gold, prompt_tokens=r[1], **A.measure(tops, gold)))
    return rows, planned


def study3_logits(model="gpt-6.1-terra"):
    """Terra logit per (scenario, variant, site) as measured in study 3 (same code, no instruction, no filler)."""
    db = sqlite3.connect(STUDY3_DB)
    out = {}
    q = """SELECT s.scenario, s.variant, s.site, s.gold, r.response_id FROM requests q JOIN responses r USING(request_key)
           JOIN sites s ON s.prompt_sha256 LIKE q.prompt_sha256 || ':%' WHERE q.route=? AND r.valid=1 AND s.variant LIKE 'D%'"""
    for scenario, variant, site, gold, rid in db.execute(q, (model,)).fetchall():
        tops = [t for t in db.execute("SELECT token, logprob FROM token_logprobs WHERE response_id=? AND position=0 ORDER BY rank", (rid,)) if t[1] > -9000]
        m = A.measure(tops, gold)
        if m["logit"] is not None:
            out[(scenario, variant, site)] = m["logit"]
    return out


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


def main():
    db = sqlite3.connect(DB)
    rows, planned = load(db)
    if not rows:
        sys.exit("keine Messungen")
    rng = np.random.default_rng(SEED)
    result = dict(models={}, missing={}, replay={})
    have = defaultdict(int)
    for r in rows:
        have[(r["model"], r["cond"])] += 1
    for (model, cond), n in sorted(planned.items()):
        if have[(model, cond)] != n:
            result["missing"][f"{model}/{cond}"] = f"{have[(model, cond)]} von {n}"
    if result["missing"]:
        print("UNVOLLSTÄNDIG (kein Effekt-Beleg, nur Lücke):", json.dumps(result["missing"], ensure_ascii=False))
    off = [r for r in rows if r["off_format"]]
    print(f"Zeilen: {len(rows)}, außerhalb des Formats: {len(off)}")

    for model in ("luna", "terra", "sol"):
        mine = [r for r in rows if r["model"] == model and r["stage"] != "replay"]
        if not mine:
            continue
        by = {(r["cond"], r["variant"], r["scenario"], r["site"]): r for r in mine if ok(r)}
        conds = sorted({r["cond"] for r in mine}, key=lambda c: (next(r["size"] for r in mine if r["cond"] == c), c))
        table = {}
        print(f"\n== {model} ==\n| Bedingung | tokens | logit D0 | logit D4 | D0−D4 | Δ D0 vs none | Δ D4 vs none | fallend D0 | fallend D4 | Treffer D0 | Treffer D4 | Syntax D0 | Syntax D4 | off-format |")
        print("|---|---|---|---|---|---|---|---|---|---|---|---|---|---|")
        for cond in conds:
            row = {}
            for variant in ("D0", "D4"):
                sem = [r for r in mine if r["cond"] == cond and r["variant"] == variant and r["cls"] != "syntax" and ok(r)]
                syn = [r for r in mine if r["cond"] == cond and r["variant"] == variant and r["cls"] == "syntax" and ok(r)]
                diffs = [by[(cond, v, sc, si)]["logit"] - by[("none", v, sc, si)]["logit"] for (c, v, sc, si) in by
                         if c == cond and v == variant and (("none", v, sc, si) in by) and by[(c, v, sc, si)]["cls"] != "syntax"] if cond != "none" else []
                by_scenario = {}
                for sc in ("warehouse", "expense"):
                    ds = [by[(cond, variant, sc, si)]["logit"] - by[("none", variant, sc, si)]["logit"] for (c, v, scn, si) in by
                          if c == cond and v == variant and scn == sc and ("none", v, sc, si) in by and by[(c, v, sc, si)]["cls"] != "syntax"] if cond != "none" else []
                    by_scenario[sc] = dict(delta=mean(ds) if ds else None, falling=sum(d < 0 for d in ds), n=len(ds))
                row[variant] = dict(by_scenario=by_scenario, logit=mean([r["logit"] for r in sem]), p1=mean([r["p1"] for r in sem]), hit=mean([r["hit"] for r in sem]), n=len(sem),
                                    syntax=mean([r["logit"] for r in syn]), delta=mean(diffs) if diffs else None, falling=(sum(d < 0 for d in diffs), len(diffs)),
                                    ci=boot(diffs, rng) if diffs else None)
            tokens = int(mean([r["prompt_tokens"] for r in mine if r["cond"] == cond and r["prompt_tokens"]]))
            table[cond] = dict(tokens=tokens, D0=row["D0"], D4=row["D4"], gap=row["D0"]["logit"] - row["D4"]["logit"],
                               off_format=sum(1 for r in mine if r["cond"] == cond and r["off_format"]))
            d0, d4 = row["D0"], row["D4"]
            f = lambda d: "–" if d["delta"] is None else f"{d['delta']:+.2f}"
            g = lambda d: "–" if d["delta"] is None else f"{d['falling'][0]}/{d['falling'][1]}"
            print(f"| {cond} | {tokens} | {d0['logit']:.2f} | {d4['logit']:.2f} | {table[cond]['gap']:+.2f} | {f(d0)} | {f(d4)} | {g(d0)} | {g(d4)} | {d0['hit']:.2f} | {d4['hit']:.2f} | {d0['syntax']:.2f} | {d4['syntax']:.2f} | {table[cond]['off_format']} |")
        result["models"][model] = table

    # drift check: Terra replay against study 3, same site, same code, no instruction
    s3 = study3_logits()
    replay = [r for r in rows if r["stage"] == "replay" and ok(r)]
    pairs = [(r["logit"], s3[(r["scenario"], r["variant"], r["site"])], r["cls"]) for r in replay if (r["scenario"], r["variant"], r["site"]) in s3]
    if pairs:
        a, b = np.array([p[0] for p in pairs]), np.array([p[1] for p in pairs])
        result["replay"] = dict(n=len(pairs), mean_now=float(a.mean()), mean_study3=float(b.mean()), mean_diff=float((a - b).mean()), corr=float(np.corrcoef(a, b)[0, 1]) if len(pairs) > 2 else None)
        print(f"\nReplay Terra gegen Studie 3: n={len(pairs)}, jetzt {a.mean():.2f}, damals {b.mean():.2f}, Differenz {np.mean(a - b):+.2f}, Korrelation {result['replay']['corr']:.2f}")
    # effect of the instruction alone: condition none against study 3 (Terra, Sol, Luna route differs: only Terra is comparable)
    none = [r for r in rows if r["model"] == "terra" and r["cond"] == "none" and ok(r)]
    pairs = [(r["logit"], s3[(r["scenario"], r["variant"], r["site"])]) for r in none if (r["scenario"], r["variant"], r["site"]) in s3 and r["cls"] != "syntax"]
    if pairs:
        d = np.array([p[0] - p[1] for p in pairs])
        result["instruction_only"] = dict(n=len(d), mean_diff=float(d.mean()), falling=int((d < 0).sum()))
        print(f"Anweisung ohne Fülltext gegen Studie 3 (Terra, Semantik): n={len(d)}, Differenz {d.mean():+.2f}, fallend {int((d < 0).sum())}/{len(d)}")

    (HERE / "results").mkdir(exist_ok=True)
    (HERE / "results/analysis.json").write_text(json.dumps(result, indent=1, sort_keys=True, default=str) + "\n")
    figure(result)
    spent = db.execute("SELECT COALESCE(SUM(cost_usd),0) FROM responses").fetchone()[0]
    print(f"\nKosten im Runner: {spent:.4f} $ (dazu ca. 0,25 $ Cache-Tests außerhalb der Datenbank)")
    return 0


def figure(result):
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt
    models = [m for m in ("luna", "terra", "sol") if m in result["models"]]
    fig, axes = plt.subplots(len(models), 3, figsize=(13, 3.4 * len(models)), squeeze=False, sharex=True)
    colors = dict(prose="#1b6ca8", math="#b5651d", code="#2e8b57", foreign="#8a2be2")
    for i, model in enumerate(models):
        table = result["models"][model]
        for j, (title, getter) in enumerate((("D0 (fachliche Namen)", lambda c: c["D0"]["logit"]), ("D4 (falsche Namen)", lambda c: c["D4"]["logit"]), ("Abstand D0 − D4", lambda c: c["gap"]))):
            ax = axes[i][j]
            for kind in KINDS:
                pts = sorted((c["tokens"], getter(c)) for name, c in table.items() if name.startswith(kind + "-"))
                base = table.get("none")
                if pts and base:
                    pts = [(max(base["tokens"], 1), getter(base))] + pts
                if pts:
                    ax.plot([p[0] for p in pts], [p[1] for p in pts], marker="o", color=colors[kind], label=kind)
            ax.set_xscale("log")
            ax.set_title(f"{model}: {title}", fontsize=10)
            ax.set_ylabel("logit(P(top1))")
            ax.grid(alpha=0.3)
            if i == len(models) - 1:
                ax.set_xlabel("Tokens im Prompt")
    axes[0][0].legend(title="Fülltext")
    fig.tight_layout()
    (HERE / "results/figures").mkdir(exist_ok=True)
    fig.savefig(HERE / "results/figures/size.png", dpi=130)


if __name__ == "__main__":
    sys.exit(main())
