#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["numpy", "pyarrow", "matplotlib"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Offline analysis of study 2: reads only results/experiment.sqlite, no network.

  analyze.py [--scenarios a,b,c]    limit the minimal and combined comparisons, for the development phase

Writes results/analysis.json and results/super_tables.md, prints the tables.
Aborts if a group is only partly measured, so that a missing measurement cannot look like no effect.
"""
import argparse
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
MODELS = {"gpt-5.6-luna": "luna", "gpt-6-sol": "sol", "gpt-6.1-terra": "terra"}
DIMENSIONS = ("naming", "types", "mutability", "functional", "clean", "structure", "pattern")
FACTORIAL = {"N": ("Ng", "Nb"), "T": ("Tg", "Tb"), "M": ("Mg", "Mb")}
SEED = 20261106


def load(db):
    """One row per site and model. Variants can share a prompt; every site still gets its own row."""
    sites = defaultdict(list)
    for key, scenario, variant, site, cls, gold, seen, chars in db.execute(
            "SELECT prompt_sha256,scenario,variant,site,cls,gold,gold_seen,prefix_chars FROM sites"):
        sites[key.split(":")[0]].append(dict(scenario=scenario, variant=variant, site=site, cls=cls, gold=gold, gold_seen=seen, chars=chars))
    responses = defaultdict(list)
    for rid, route, prompt_sha, repeat in db.execute(
            "SELECT r.response_id,q.route,q.prompt_sha256,q.repeat_index FROM responses r JOIN requests q USING(request_key) "
            "WHERE r.valid=1 AND q.stage!='probe' ORDER BY r.response_id"):
        responses[(route, prompt_sha, repeat)].append(rid)
    tops = defaultdict(list)
    for rid, token, lp in db.execute("SELECT response_id,token,logprob FROM token_logprobs WHERE position=0 ORDER BY response_id,rank"):
        if lp > -9000:
            tops[rid].append((token, min(lp, 0.0)))  # the API occasionally reports a logprob slightly above 0
    rows, noise = [], defaultdict(list)
    for (route, prompt_sha, repeat), rids in responses.items():
        model = MODELS.get(route)
        for site in sites.get(prompt_sha, []) if model else []:
            m = A.measure(tops[rids[-1]], site["gold"])
            if repeat == 0:
                rows.append(dict(site, model=model, prompt_sha=prompt_sha, **m))
            if m["logit"] is not None:
                noise[(model, prompt_sha)].append(m["logit"])
    gave_up = {(MODELS.get(route), prompt_sha) for route, prompt_sha in db.execute(
        "SELECT q.route,q.prompt_sha256 FROM requests q WHERE q.stage!='probe' AND NOT EXISTS (SELECT 1 FROM responses r WHERE r.request_key=q.request_key AND r.valid=1) "
        "AND (SELECT COUNT(*) FROM responses r WHERE r.request_key=q.request_key)>=3")}
    return rows, noise, sites, gave_up


def snippet_means(rows):
    """Mean per snippet over semantic sites, the unit of comparison."""
    grouped = defaultdict(list)
    for r in rows:
        if r["p1"] is not None and not r["off_format"]:
            grouped[(r["model"], r["scenario"], r["variant"], "syntax" if r["cls"] == "syntax" else "semantic")].append(r)
    out = {}
    for key, items in grouped.items():
        margins = [i["margin"] for i in items if i["margin"] is not None]
        out[key] = dict(logit=np.mean([i["logit"] for i in items]), p1=np.mean([i["p1"] for i in items]),
                        lt99=np.mean([i["p1"] < 0.99 for i in items]), lt90=np.mean([i["p1"] < 0.9 for i in items]),
                        saturated=np.mean([i["p1"] >= 0.999 for i in items]), hit=np.mean([i["hit"] for i in items]),
                        margin=np.mean(margins) if margins else None, n_margin=len(margins), chars=np.mean([i["chars"] for i in items]), n=len(items))
    return out


def summarize(values, rng):
    values = [v for v in values if v is not None]
    if not values:
        return None
    pos, neg = int(sum(v > 0 for v in values)), int(sum(v < 0 for v in values))
    low, high = A.bootstrap(values, rng) if len(values) > 3 else (None, None)
    return dict(mean=float(np.mean(values)), low=low, high=high, positive=pos, negative=neg, n=len(values))


def pairs(means, model, scenarios, a, b, part="semantic", metric="logit"):
    out = {}
    for s in scenarios:
        x, y = means.get((model, s, a, part)), means.get((model, s, b, part))
        if x and y and x[metric] is not None and y[metric] is not None:
            out[s] = float(x[metric] - y[metric])
    return out


def compare_all(means, model, scenarios, rng):
    result = {}
    for dim in DIMENSIONS:
        for level in ("bad_a", "bad_b"):
            a, b = f"{dim}.good", f"{dim}.{level}"
            result[f"{dim} good-{level}"] = {
                metric: summarize(list(pairs(means, model, scenarios, a, b, metric=metric).values()), rng) for metric in ("logit", "p1", "lt99", "lt90", "hit", "margin")}
            result[f"{dim} good-{level}"]["syntax"] = summarize(list(pairs(means, model, scenarios, a, b, part="syntax").values()), rng)
            result[f"{dim} good-{level}"]["chars"] = summarize(list(pairs(means, model, scenarios, a, b, metric="chars").values()), rng)
            result[f"{dim} good-{level}"]["per_scenario"] = pairs(means, model, scenarios, a, b)
    return result


def primary(means, model, scenarios, rng):
    p1, p1_a, p1_b = {}, {}, {}
    for s in scenarios:
        diffs = {level: [] for level in ("bad_a", "bad_b")}
        for dim in DIMENSIONS:
            for level in diffs:
                d = pairs(means, model, [s], f"{dim}.good", f"{dim}.{level}").get(s)
                if d is not None:
                    diffs[level].append(d)
        if all(len(v) == len(DIMENSIONS) for v in diffs.values()):
            p1[s] = float(np.mean(diffs["bad_a"] + diffs["bad_b"]))
            p1_a[s], p1_b[s] = float(np.mean(diffs["bad_a"])), float(np.mean(diffs["bad_b"]))
    p2 = pairs(means, model, scenarios, "combined.NgTgMg", "combined.ALL_BAD")
    p2_syntax = pairs(means, model, scenarios, "combined.NgTgMg", "combined.ALL_BAD", part="syntax")
    return dict(P1=summarize(list(p1.values()), rng), P1_scenarios=p1, P1_bad_a=summarize(list(p1_a.values()), rng), P1_bad_b=summarize(list(p1_b.values()), rng),
                P2=summarize(list(p2.values()), rng), P2_scenarios=p2, P2_syntax=summarize(list(p2_syntax.values()), rng),
                P2_lt99=summarize(list(pairs(means, model, scenarios, "combined.NgTgMg", "combined.ALL_BAD", metric="lt99").values()), rng),
                P2_margin=summarize(list(pairs(means, model, scenarios, "combined.NgTgMg", "combined.ALL_BAD", metric="margin").values()), rng),
                P2_hit=summarize(list(pairs(means, model, scenarios, "combined.NgTgMg", "combined.ALL_BAD", metric="hit").values()), rng))


def factorial(means, model, scenarios, rng):
    variants = [f"combined.{n}{t}{m}" for n in FACTORIAL["N"] for t in FACTORIAL["T"] for m in FACTORIAL["M"]]
    effects = defaultdict(dict)
    for s in scenarios:
        cell = {v: means.get((model, s, v, "semantic")) for v in variants}
        if not all(cell.values()):
            continue
        value = lambda n, t, m: cell[f"combined.{n}{t}{m}"]["logit"]
        for factor, index in (("N", 0), ("T", 1), ("M", 2)):
            diffs = []
            for v in variants:
                parts = [v[9:11], v[11:13], v[13:15]]
                if parts[index].endswith("g"):
                    bad = list(parts)
                    bad[index] = bad[index][0] + "b"
                    diffs.append(value(*parts) - value(*bad))
            effects[factor][s] = float(np.mean(diffs))
        effects["additive_prediction"][s] = sum(value("Ng", "Tg", "Mg") - x for x in (value("Nb", "Tg", "Mg"), value("Ng", "Tb", "Mg"), value("Ng", "Tg", "Mb")))
        effects["observed_all_three"][s] = float(value("Ng", "Tg", "Mg") - value("Nb", "Tb", "Mb"))
    return {k: summarize(list(v.values()), rng) for k, v in effects.items()}


def prefix_adjusted(rows, model, rng):
    """Site-level OLS within scenario and dimension: is 'good' still ahead when prefix length is held constant?"""
    per_scenario = defaultdict(list)
    for r in rows:
        if r["model"] == model and r["cls"] != "syntax" and r["p1"] is not None and "." in r["variant"] and r["variant"].split(".")[0] in DIMENSIONS:
            dim, level = r["variant"].split(".")
            per_scenario[r["scenario"]].append((r["logit"], level == "good", math.log(r["chars"]), dim))
    out = {}
    for s, items in per_scenario.items():
        dims = sorted({i[3] for i in items})
        X = np.array([[1.0 * i[1], i[2]] + [1.0 * (i[3] == d) for d in dims] for i in items])
        y = np.array([i[0] for i in items])
        out[s] = float(np.linalg.lstsq(X, y, rcond=None)[0][0])
    return summarize(list(out.values()), rng), out


def noise_summary(noise):
    by_model = defaultdict(list)
    for (model, _prompt), values in noise.items():
        if len(values) > 1:
            by_model[model].append(np.std(values, ddof=1))
    return {m: dict(sites=len(v), mean_sd=float(np.mean(v))) for m, v in by_model.items()}


def fmt(s):
    if not s:
        return "–"
    interval = f" ({s['low']:+.2f}…{s['high']:+.2f})" if s["low"] is not None else ""
    return f"{s['mean']:+.2f}{interval} {s['positive']}/{s['negative']}"


def super_tables(rows, db):
    """Side by side, per snippet: at each site the tokens with their probabilities."""
    tops = defaultdict(list)
    for route, prompt_sha, token, lp, rid in db.execute(
            "SELECT q.route,q.prompt_sha256,t.token,t.logprob,r.response_id FROM token_logprobs t JOIN responses r USING(response_id) "
            "JOIN requests q USING(request_key) WHERE t.position=0 AND r.valid=1 ORDER BY r.response_id,t.rank"):
        tops[(route, prompt_sha, rid)].append((token, lp))
    latest = {}
    for (route, prompt_sha, rid), items in tops.items():
        latest[(route, prompt_sha)] = items
    by_route = {v: k for k, v in MODELS.items()}
    lines = []
    grouped = defaultdict(list)
    for r in rows:
        if r["scenario"].startswith("super_"):
            grouped[(r["scenario"], r["variant"], r["model"])].append(r)
    for (scenario, variant, model), items in sorted(grouped.items()):
        lines.append(f"\n### {scenario} {variant} {model}\n\n| Stelle | Klasse | Soll | Tokens |\n|---|---|---|---|")
        for r in sorted(items, key=lambda i: int(i["site"][1:])):
            shown = ", ".join(f"`{t.strip() or repr(t)}` {math.exp(lp):.3f}" for t, lp in latest.get((by_route[model], r["prompt_sha"]), [])[:3])
            lines.append(f"| {r['site']} | {r['cls']} | `{r['gold']}` | {shown} |")
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--scenarios")
    args = parser.parse_args()
    rng = np.random.default_rng(SEED)
    db = sqlite3.connect(DB)
    rows, noise, sites, gave_up = load(db)
    if not rows:
        sys.exit("keine Messungen")
    # coupon v1 and v2 share a misleading file, so Sol and Terra answer a few sites of a version they never measured.
    final = json.loads((HERE / "corpus/super/FINAL.json").read_text())
    is_final = lambda r: not r["scenario"].startswith("super_") or r["model"] == "luna" or r["variant"].endswith("." + final[r["scenario"][6:]])
    rows = [r for r in rows if is_final(r)]
    expected = defaultdict(int)
    for items in sites.values():
        for s in items:
            expected[(s["scenario"], s["variant"])] += 1
    seen = defaultdict(int)
    for r in rows:
        seen[(r["model"], r["scenario"], r["variant"])] += 1
    given_up = defaultdict(int)  # e.g. an empty answer on every attempt; reported, not silently dropped
    for model, prompt_sha in gave_up:
        for s in sites.get(prompt_sha, []):
            given_up[(model, s["scenario"], s["variant"])] += 1
    for (model, scenario, variant), count in seen.items():
        if count + given_up[(model, scenario, variant)] != expected[(scenario, variant)]:
            sys.exit(f"unvollständig: {model} {scenario} {variant}: {count} von {expected[(scenario, variant)]} Stellen")
    means = snippet_means(rows)
    scenarios_all = sorted({r["scenario"] for r in rows if not r["scenario"].startswith("super_")})
    scope = args.scenarios.split(",") if args.scenarios else scenarios_all
    result = {"scope": scope, "n_rows": len(rows), "given_up": {"/".join(k): v for k, v in sorted(given_up.items()) if v}, "noise": noise_summary(noise), "models": {}}
    for model in sorted({r["model"] for r in rows}):
        in_scope = [r for r in rows if r["model"] == model and r["scenario"] in scope and r["cls"] != "syntax"]
        if not in_scope:
            continue
        covered = sorted({r["scenario"] for r in in_scope})
        comparisons = compare_all(means, model, scope, rng)
        adjusted, adjusted_by_scenario = prefix_adjusted([r for r in rows if r["scenario"] in scope], model, rng)
        variants = defaultdict(list)
        for r in in_scope:
            if r["p1"] is not None:
                variants[r["variant"]].append(r)
        table = {v: dict(p1=float(np.mean([i["p1"] for i in items])), lt99=float(np.mean([i["p1"] < 0.99 for i in items])), lt90=float(np.mean([i["p1"] < 0.9 for i in items])),
                         saturated=float(np.mean([i["p1"] >= 0.999 for i in items])), only_top1=float(np.mean([i["n_alt"] == 1 for i in items])), hit=float(np.mean([i["hit"] for i in items])), n=len(items))
                 for v, items in sorted(variants.items())}
        all_items = [i for items in variants.values() for i in items]
        result["models"][model] = dict(covered=covered, primary=primary(means, model, scope, rng), comparisons=comparisons, factorial=factorial(means, model, scope, rng),
                                       prefix_adjusted=adjusted, prefix_adjusted_by_scenario=adjusted_by_scenario, variants=table,
                                       saturation=dict(saturated=float(np.mean([i["p1"] >= 0.999 for i in all_items])), lt99=float(np.mean([i["p1"] < 0.99 for i in all_items])),
                                                       only_top1=float(np.mean([i["n_alt"] == 1 for i in all_items])), n=len(all_items)))
    (HERE / "results/analysis.json").write_text(json.dumps(result, indent=1, sort_keys=True) + "\n")
    (HERE / "results/super_tables.md").write_text(super_tables(rows, db))
    spent = db.execute("SELECT COALESCE(SUM(cost_usd),0) FROM responses").fetchone()[0]
    print(f"Kosten bisher: {spent:.4f} $; Zeilen: {len(rows)}; aufgegeben: {result['given_up']}; Rauschen: {result['noise']}")
    for model, data in result["models"].items():
        print(f"\n== {model} ({','.join(data['covered'])}), Sättigung: {data['saturation']}")
        print("P1 alle Dimensionen:", fmt(data["primary"]["P1"]), "| bad_a:", fmt(data["primary"]["P1_bad_a"]), "| bad_b:", fmt(data["primary"]["P1_bad_b"]))
        print("P2 ALL_GOOD-ALL_BAD:", fmt(data["primary"]["P2"]), "| Syntax:", fmt(data["primary"]["P2_syntax"]), "| P<0,99:", fmt(data["primary"]["P2_lt99"]), "| Abstand:", fmt(data["primary"]["P2_margin"]), "| Treffer:", fmt(data["primary"]["P2_hit"]))
        print("Prefix-bereinigt (good):", fmt(data["prefix_adjusted"]))
        print("Faktorplan:", {k: fmt(v) for k, v in data["factorial"].items()})
        print("| Vergleich | logit | P(top1) | P<0,99 | Abstand | Syntax | Treffer | Prefix-Zeichen |\n|---|---|---|---|---|---|---|---|")
        for name, c in data["comparisons"].items():
            print(f"| {name} | {fmt(c['logit'])} | {fmt(c['p1'])} | {fmt(c['lt99'])} | {fmt(c['margin'])} | {fmt(c['syntax'])} | {fmt(c['hit'])} | {fmt(c['chars'])} |")
    return 0


if __name__ == "__main__":
    sys.exit(main())
