#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = []
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Offline analysis of study 5: does accuracy fall from m=1 to m=15 distractors? Reads only results/gsmdc.sqlite.

  analyze.py

Each base problem is rendered twice (m=1, m=15), so every comparison is paired per problem: exact two-sided McNemar test on the
discordant pairs, bootstrap interval of the difference over problems (orientation only). Writes results/analysis.json.
Aborts if the scorer self-test fails or a model has unpaired problems: a gap must not look like "no effect".
"""
import importlib.util
import json
import random
import sqlite3
import sys
from math import comb
from pathlib import Path

HERE = Path(__file__).resolve().parent
_spec = importlib.util.spec_from_file_location("gsmdc", HERE / "gsmdc.py")
G = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(G)
DB = HERE / "results/gsmdc.sqlite"
SEED_BASE = 1000
METRICS = ("sacc", "pacc", "eacc")


def mcnemar_exact(b, c):
    """Two-sided exact p for b = pairs 1->0 and c = pairs 0->1 (m=1 correct, m=15 wrong, and the reverse)."""
    n = b + c
    if n == 0:
        return 1.0
    tail = sum(comb(n, k) for k in range(0, min(b, c) + 1)) / 2 ** n
    return min(1.0, 2 * tail)


def boot(diffs, rng, draws=10000):
    means = sorted(sum(rng.choices(diffs, k=len(diffs))) / len(diffs) for _ in range(draws))
    return means[int(0.025 * draws)], means[int(0.975 * draws) - 1]


def main():
    if G.selftest() != 0:
        sys.exit("scorer self-test failed")
    db = sqlite3.connect(DB)
    rng = random.Random(20261120)
    rows = {}
    for model, item, m, text, finish, ptok, ctok, cost in db.execute("SELECT model, item, m, text, finish_reason, prompt_tokens, completion_tokens, cost_usd FROM responses WHERE valid=1"):
        rows[(model, item, m)] = dict(text=text, finish=finish, ptok=ptok, ctok=ctok, cost=cost)
    result = {}
    for model in sorted({k[0] for k in rows}):
        items = sorted({k[1] for k in rows if k[0] == model})
        missing = [i for i in items if (model, i, 1) not in rows or (model, i, 15) not in rows]
        if missing:
            sys.exit(f"{model}: unpaired problems {missing}")
        scored = {(i, m): G.score(rows[(model, i, m)]["text"], G.make_item(SEED_BASE + i)) for i in items for m in (1, 15)}
        out = dict(n=len(items))
        print(f"\n== {model}: {len(items)} paired problems ==")
        print("| Maß | m=1 | m=15 | Differenz (95-%-Bootstrap) | 1→0 | 0→1 | McNemar p |\n|---|---|---|---|---|---|---|")
        for metric in METRICS:
            a = [scored[(i, 1)][metric] for i in items]
            b = [scored[(i, 15)][metric] for i in items]
            down, up = sum(x == 1 and y == 0 for x, y in zip(a, b)), sum(x == 0 and y == 1 for x, y in zip(a, b))
            diffs = [y - x for x, y in zip(a, b)]
            lo, hi = boot(diffs, rng)
            p = mcnemar_exact(down, up)
            out[metric] = dict(m1=sum(a), m15=sum(b), down=down, up=up, diff=sum(diffs) / len(items), ci=[lo, hi], p=p)
            print(f"| {metric.upper()} | {sum(a)}/{len(a)} ({100 * sum(a) / len(a):.0f} %) | {sum(b)}/{len(b)} ({100 * sum(b) / len(b):.0f} %) | {100 * sum(diffs) / len(items):+.0f} Punkte ({100 * lo:+.0f}…{100 * hi:+.0f}) | {down} | {up} | {p:.3f} |")
        # format compliance: the answer follows the required "Define ... so ..." format with a numeric step for every path node and ends with <<x>>.
        # (the first version counted any five Define lines, distractor steps included; an independent re-scoring showed that overstates compliance)
        # SAcc and PAcc can only be 1 for such answers, so they measure format as much as reasoning. Report both, and the rates among compliant answers.
        compliant = {k: s["path_defined"] == 5 and s["has_final"] for k, s in scored.items()}   # every path node has a Define step with a number, and the <<x>> line
        a_fmt = [int(compliant[(i, 1)]) for i in items]
        b_fmt = [int(compliant[(i, 15)]) for i in items]
        down, up = sum(x == 1 and y == 0 for x, y in zip(a_fmt, b_fmt)), sum(x == 0 and y == 1 for x, y in zip(a_fmt, b_fmt))
        lo, hi = boot([y - x for x, y in zip(a_fmt, b_fmt)], rng)
        out["format_ok"] = dict(m1=sum(a_fmt), m15=sum(b_fmt), down=down, up=up, ci=[lo, hi], p=mcnemar_exact(down, up))
        print(f"| FORMAT (Define-Zeilen und <<x>>) | {sum(a_fmt)}/{len(items)} ({100 * sum(a_fmt) / len(items):.0f} %) | {sum(b_fmt)}/{len(items)} ({100 * sum(b_fmt) / len(items):.0f} %) | {100 * (sum(b_fmt) - sum(a_fmt)) / len(items):+.0f} Punkte ({100 * lo:+.0f}…{100 * hi:+.0f}) | {down} | {up} | {mcnemar_exact(down, up):.3f} |")
        out["among_compliant"] = {}
        for m in (1, 15):
            keys = [(i, m) for i in items if compliant[(i, m)]]
            out["among_compliant"][m] = dict(n=len(keys), **{x: sum(scored[k][x] for k in keys) for x in METRICS})
            if keys:
                print(f"Unter den formatgerechten Antworten bei m={m} (n={len(keys)}): " + ", ".join(f"{x.upper()} {sum(scored[k][x] for k in keys)}/{len(keys)}" for x in METRICS))
        noncomp = [k for k in scored if not compliant[k]]
        out["noncompliant_eacc"] = dict(n=len(noncomp), eacc=sum(scored[k]["eacc"] for k in noncomp), at_m1=sum(1 for k in noncomp if k[1] == 1), at_m15=sum(1 for k in noncomp if k[1] == 15))
        print(f"Nicht formatgerechte Antworten: {len(noncomp)} (m=1: {out['noncompliant_eacc']['at_m1']}, m=15: {out['noncompliant_eacc']['at_m15']}), davon richtige Endantwort: {out['noncompliant_eacc']['eacc']}/{len(noncomp)}")
        fmt_bad = [(i, m) for (i, m), s in scored.items() if not s["parsed"] or not s["has_final"] or s["parsed"] != s["n_chunks"]]
        trunc = [k for k in rows if k[0] == model and rows[k]["finish"] != "stop"]
        out.update(format_problems=len(fmt_bad), truncated=len(trunc), mean_out_tokens=sum(r["ctok"] for k, r in rows.items() if k[0] == model) / (2 * len(items)),
                   mean_prompt_tokens={m: sum(rows[(model, i, m)]["ptok"] for i in items) / len(items) for m in (1, 15)},
                   cost_usd=sum(r["cost"] for k, r in rows.items() if k[0] == model))
        print(f"Formatprobleme (nicht lesbar oder ohne Endantwort): {len(fmt_bad)} von {2 * len(items)}, abgeschnitten: {len(trunc)}, mittlere Ausgabe {out['mean_out_tokens']:.0f} Tokens, mittlere Prompt-Größe m=1 {out['mean_prompt_tokens'][1]:.0f}, m=15 {out['mean_prompt_tokens'][15]:.0f}, Kosten {out['cost_usd']:.4f} $")
        # where does the error sit when SAcc/EAcc fail: wrong equation, distractor used on the path, or wrong constant
        kinds = {"arithmetic": 0, "path": 0, "answer_only": 0}
        for (i, m), s in scored.items():
            if m != 15 or s["eacc"]:
                continue
            kinds["arithmetic" if not s["sacc"] else "path" if not s["pacc"] else "answer_only"] += 1
        out["failures_at_m15"] = kinds
        print("Fehlerart bei m=15 (nur falsche Endantworten):", kinds)
        out["per_problem"] = {str(i): {m: [scored[(i, m)][x] for x in METRICS] for m in (1, 15)} for i in items}
        result[model] = out
    (HERE / "results/analysis.json").write_text(json.dumps(result, indent=1, sort_keys=True) + "\n")
    spent = db.execute("SELECT COALESCE(SUM(cost_usd),0) FROM responses").fetchone()[0]
    print(f"\nKosten gesamt: {spent:.4f} $")
    return 0


if __name__ == "__main__":
    sys.exit(main())
