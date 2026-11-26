#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["numpy", "pyarrow", "matplotlib"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Offline analysis: reads only results/experiment.sqlite, no network.

Writes results/parquet/*.parquet, results/measures.parquet, results/analysis.json, results/figures/*.png.
Exit 1 if the expected row count is not met, so that a missing measurement cannot look like "no effect".
"""
import hashlib
import json
import math
import re
import sqlite3
import sys
from collections import defaultdict
from pathlib import Path

import numpy as np
import pyarrow as pa
import pyarrow.parquet as pq

ROOT = Path(__file__).resolve().parent
RESULTS = ROOT / "results"
DB = RESULTS / "experiment.sqlite"
JAVA = ("order", "transfer", "claim", "loan", "billing", "reservation")
PY = ("py_cart", "py_ticket")
LOGPROB_STAGES = {"az-gpt-5.6-luna": "luna", "flex-gpt-5.6-sol": "sol", "az-gpt-5.6-sol": "sol", "qwen3.7-plus": "qwen3.7", "local-qwen2.5-coder-7b": "local-qwen2.5", "local-qwen2.5-coder-7b-chat": "local-qwen2.5-chat"}
SAMPLE_ROUTES = {"az-gpt-5.6-luna": "luna-samples", "claude-haiku-5.5": "haiku-5.5", "claude-sonnet-4.6": "sonnet-4.6"}
P_MAX = 0.999
COMPARISONS = [  # hypothesis, better, worse: positive difference means the first variant is more confident
    ("H1 V0-N1", "V0", "N1"), ("H1 N1-N2", "N1", "N2"), ("H1 V0-N2", "V0", "N2"), ("H1b V0-N3", "V0", "N3"),
    ("H2 V0-N4", "V0", "N4"), ("H2 C0-C1", "C0", "C1"), ("C0-V0 comments", "C0", "V0"),
    ("H3 V0-T1", "V0", "T1"), ("H3 T1-T2", "T1", "T2"), ("H3 V0-T2", "V0", "T2"),
    ("H4 V0-S1", "V0", "S1"), ("S2 V0-S2", "V0", "S2"),
]
PY_COMPARISONS = [("H3py T-U", "PY_T", "PY_U"), ("H3py T-W", "PY_T", "PY_W")]


def normalize(token):
    stripped = re.sub(r"\s+", "", token).lower()
    return stripped or "<ws>"


def word(token):
    m = re.match(r"\W*([A-Za-z0-9_]+)", token)
    return m.group(1).lower() if m else normalize(token)


def is_hit(top, gold):
    """A token may cover only the start of the gold identifier, or run past it like "(amount".

    examples: "DRAFT hits ", D hits DRAFT, ;\\n hits ;, amount does not hit the identifier a
    """
    a, b = normalize(top), gold.lower()
    if a == "<ws>":
        return False
    if b.startswith(a):
        return True
    if not a.startswith(b):
        return False
    return not (b[-1].isalnum() or b[-1] == "_") or not (a[len(b)].isalnum() or a[len(b)] == "_")


def measure(tops, gold):
    """tops: list of (token, logprob) at position 0, placeholders removed.

    Whitespace-only tokens are dropped and the rest renormalized: at a line start they measure
    indentation, not content (pilot: ('   ', -0.1) ahead of ('}', -2.72)).
    """
    groups = defaultdict(float)
    for token, lp in tops:
        groups[normalize(token)] += math.exp(lp)
    p_ws = groups.pop("<ws>", 0.0)
    if not groups:
        return dict(top1="<ws>", p1=None, logit=None, margin=None, n_alt=0, entropy=None, off_format=True, hit=False, p_ws=p_ws)
    mass = max(1 - p_ws, sum(groups.values()))
    ranked = sorted(((k, v / mass) for k, v in groups.items()), key=lambda kv: -kv[1])
    p1 = min(ranked[0][1], P_MAX)
    p2 = ranked[1][1] if len(ranked) > 1 else None
    rest = max(1 - sum(p for _k, p in ranked), 0.0)
    entropy = -sum(p * math.log(p) for _k, p in ranked if p > 0) - (rest * math.log(rest) if rest > 1e-12 else 0)
    return dict(top1=ranked[0][0], p1=p1, logit=math.log(p1 / (1 - p1)), margin=math.log(p1 / p2) if p2 else None,
                n_alt=len(ranked), entropy=entropy, off_format=ranked[0][0].startswith("```") or ranked[0][0].startswith("<|"),
                hit=is_hit(ranked[0][0], gold), p_ws=p_ws)


def load_measures(db):
    site_rows = db.execute("SELECT scenario,variant,language,site,cls,gold,gold_seen,prefix_chars,prompt_sha256 FROM sites").fetchall()
    sites = {r[8].split(":")[0] + ":" + r[0] + ":" + r[1] + ":" + r[3]: r for r in site_rows}
    by_prompt = defaultdict(list)
    for r in site_rows:
        by_prompt[r[8].split(":")[0]].append(r)
    rows = []
    query = """SELECT q.route,q.prompt_sha256,q.repeat_index,r.response_id,r.returned_model,r.system_fingerprint,r.provider
               FROM responses r JOIN requests q USING(request_key)
               WHERE r.valid=1 AND q.prompt_sha256 IS NOT NULL AND q.body LIKE '%"top_logprobs"%' AND q.repeat_index < 2 AND q.stage != 'luna-calibrate'"""
    for route, prompt, repeat, rid, model, fp, provider in db.execute(query).fetchall():
        tops = [t for t in db.execute("SELECT token,logprob FROM token_logprobs WHERE response_id=? AND position=0 ORDER BY rank", (rid,)) if t[1] > -9000]
        for s in by_prompt[prompt]:
            rows.append(dict(route=route, scenario=s[0], variant=s[1], language=s[2], site=s[3], cls=s[4], gold=s[5], gold_seen=s[6], prefix_chars=s[7],
                             repeat=repeat, response_id=rid, returned_model=model, system_fingerprint=fp, provider=provider, **measure(tops, s[5])))
    return rows


def bootstrap(per_scenario, rng, draws=10000):
    values = np.array(per_scenario, dtype=float)
    means = values[rng.integers(0, len(values), (draws, len(values)))].mean(axis=1)
    return float(np.percentile(means, 2.5)), float(np.percentile(means, 97.5))


def compare(rows, a, b, metric, cls_filter, rng, min_scenarios):
    per = defaultdict(list)
    index = {(r["scenario"], r["variant"], r["site"]): r for r in rows if r["repeat"] == 0}
    for (scenario, variant, site), ra in index.items():
        if variant != a or not cls_filter(ra["cls"]):
            continue
        rb = index.get((scenario, b, site))
        if rb and ra[metric] is not None and rb[metric] is not None:
            per[scenario].append(float(ra[metric]) - float(rb[metric]))
    if len(per) < min_scenarios:
        return None
    means = {k: float(np.mean(v)) for k, v in per.items()}
    values = list(means.values())
    lo, hi = bootstrap(values, rng)
    return dict(mean=float(np.mean(values)), ci95=[lo, hi], positive=sum(v > 0 for v in values), negative=sum(v < 0 for v in values),
                scenarios=len(values), n_pairs=sum(len(v) for v in per.values()), per_scenario=means)


def noise(rows):
    """Absolute difference between repeat 0 and 1 of the same site."""
    pairs = defaultdict(dict)
    for r in rows:
        if not r["off_format"]:
            pairs[(r["scenario"], r["variant"], r["site"])][r["repeat"]] = r["logit"]
    diffs = [abs(v[0] - v[1]) for v in pairs.values() if 0 in v and 1 in v]
    return dict(n=len(diffs), mean_abs_logit_diff=float(np.mean(diffs)) if diffs else None, median=float(np.median(diffs)) if diffs else None)


def sampling_measures(db):
    """Stage 5: share of the most frequent first word per site, per route."""
    out = defaultdict(lambda: defaultdict(list))
    prompts = {}
    for r in db.execute("SELECT scenario,variant,site,cls,gold,prompt_sha256 FROM sites"):
        prompts.setdefault(r[5].split(":")[0], []).append(r)
    query = """SELECT q.route,q.prompt_sha256,s.first_word FROM responses r JOIN requests q USING(request_key)
               JOIN samples s USING(response_id) WHERE r.valid=1 AND q.stage IN ('haiku','sonnet','luna-calibrate')"""
    for route, prompt, first in db.execute(query):
        for s in prompts.get(prompt, []):
            out[route][(s[0], s[1], s[2], s[3], s[4])].append(first)
    rows = []
    for route, sites in out.items():
        for (scenario, variant, site, cls, gold), words in sites.items():
            counts = defaultdict(int)
            for w in words:
                counts[w.lower()] += 1
            ranked = sorted(counts.values(), reverse=True)
            n, c1, c2 = len(words), ranked[0], ranked[1] if len(ranked) > 1 else 0
            top = max(counts, key=counts.get)
            rows.append(dict(route=route, scenario=scenario, variant=variant, site=site, cls=cls, gold=gold, n=n, share=c1 / n,
                             logratio=math.log((c1 + 0.5) / (c2 + 0.5)), distinct=len(counts), top=top, hit=is_hit(top, gold),
                             repeat=0, gold_seen=0))
    return rows


def calibration(sample_rows, logprob_rows):
    samples = {(r["scenario"], r["variant"], r["site"]): r for r in sample_rows if r["route"] == "az-gpt-5.6-luna"}
    measured = {(r["scenario"], r["variant"], r["site"]): r for r in logprob_rows if r["route"] == "az-gpt-5.6-luna" and r["repeat"] == 0}
    xs, ys = [], []
    for k, s in samples.items():
        if k in measured:
            xs.append(s["share"])
            ys.append(measured[k]["p1"])
    if len(xs) < 3:
        return dict(n=len(xs))
    return dict(n=len(xs), pearson=float(np.corrcoef(xs, ys)[0, 1]), mean_abs_diff=float(np.mean(np.abs(np.array(xs) - np.array(ys)))))


def local_controls(db, measures, rng):
    """Does the top-5 cut change the result, and does the chat wrapper? Same model, raw against chat."""
    raw = [m for m in measures if m["route"] == "local-qwen2.5-coder-7b" and not m["off_format"]]
    if not raw:
        return None
    logit_5, logit_20, entropy_5, entropy_full = [], [], [], []
    for m in raw:
        tops = db.execute("SELECT token,logprob FROM token_logprobs WHERE response_id=? AND position=0 ORDER BY rank", (m["response_id"],)).fetchall()
        cut = measure(tops[:5], m["gold"])
        if cut["logit"] is None:
            continue
        logit_5.append(cut["logit"])
        logit_20.append(m["logit"])
        entropy_5.append(cut["entropy"])
        body = db.execute("SELECT body FROM responses WHERE response_id=?", (m["response_id"],)).fetchone()[0]
        entropy_full.append(json.loads(body)["full_entropy"])
    chat = [m for m in measures if m["route"] == "local-qwen2.5-coder-7b-chat" and not m["off_format"]]
    raw_index = {(m["scenario"], m["variant"], m["site"]): m for m in raw}
    x, y = [], []
    for m in chat:
        other = raw_index.get((m["scenario"], m["variant"], m["site"]))
        if other:
            x.append(other["logit"])
            y.append(m["logit"])
    subset = [m for m in raw if m["variant"] in ("V0", "N4", "S1") and m["language"] == "java"]
    semantic = lambda c: c != "syntax"
    return dict(
        top5_vs_top20_logit_pearson=float(np.corrcoef(logit_5, logit_20)[0, 1]),
        top5_vs_top20_mean_abs_logit_diff=float(np.mean(np.abs(np.array(logit_5) - np.array(logit_20)))),
        top5_entropy_vs_full_entropy_pearson=float(np.corrcoef(entropy_5, entropy_full)[0, 1]),
        raw_vs_chat_logit_pearson=float(np.corrcoef(x, y)[0, 1]) if len(x) > 2 else None, raw_vs_chat_pairs=len(x),
        raw_mean_logit_on_chat_sites=float(np.mean(x)) if x else None, chat_mean_logit=float(np.mean(y)) if y else None,
        effect_raw={n: compare(subset, a, b, "logit", semantic, rng, 3) for n, a, b in (("V0-N4", "V0", "N4"), ("V0-S1", "V0", "S1"))},
        effect_chat={n: compare(chat, a, b, "logit", semantic, rng, 3) for n, a, b in (("V0-N4", "V0", "N4"), ("V0-S1", "V0", "S1"))})


def export_parquet(db):
    out = RESULTS / "parquet"
    out.mkdir(parents=True, exist_ok=True)
    tables = ["artifacts", "sites", "runs", "model_snapshots", "requests", "responses", "token_logprobs", "samples", "local_models"]
    for table in tables:
        cursor = db.execute(f"SELECT * FROM {table}")
        names = [c[0] for c in cursor.description]
        rows = cursor.fetchall()
        columns = {n: [r[i] for r in rows] for i, n in enumerate(names)}
        pq.write_table(pa.table(columns), out / f"{table}.parquet", compression="zstd")


def figure(results):
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt
    figures = RESULTS / "figures"
    figures.mkdir(exist_ok=True)
    routes = [r for r in results["routes"] if results["routes"][r].get("semantic") and not r.endswith("-chat")]
    labels = [c[0] for c in COMPARISONS]
    colors = {"luna": "#2a6f97", "sol": "#c1121f", "qwen3.7": "#588157", "local-qwen2.5": "#b08900"}
    fig, ax = plt.subplots(figsize=(9, 5.5))
    y = np.arange(len(labels))
    for i, route in enumerate(routes):
        semantic = results["routes"][route]["semantic"]
        offset = (i - (len(routes) - 1) / 2) * 0.22
        for j, label in enumerate(labels):
            e = semantic.get(label)
            if e:
                ax.errorbar(e["mean"], j + offset, xerr=[[e["mean"] - e["ci95"][0]], [e["ci95"][1] - e["mean"]]], fmt="o", ms=4, capsize=2,
                            color=colors.get(route, "#555555"), label=route if j == 0 else None)
    ax.axvline(0, color="#888888", lw=1)
    ax.set_yticks(y, labels)
    ax.invert_yaxis()
    ax.set_xlabel("Differenz logit(P(top1)), positiv = erste Variante sicherer; 95 %-Bootstrap über Szenarien")
    ax.legend(frameon=False)
    fig.tight_layout()
    fig.savefig(figures / "effects.png", dpi=160)


def main():
    db = sqlite3.connect(f"file:{DB}?mode=ro", uri=True)
    measures = load_measures(db)
    sample_rows = sampling_measures(db)
    rng = np.random.default_rng(20261105)
    results = dict(database_sha256=hashlib.sha256(DB.read_bytes()).hexdigest(), routes={}, instruments={})
    problems = []

    expected = {r[0]: r[1] for r in db.execute("SELECT route, COUNT(*) FROM requests WHERE prompt_sha256 IS NOT NULL GROUP BY route")}
    by_route = defaultdict(list)
    for m in measures:
        by_route[m["route"]].append(m)

    for route, label in LOGPROB_STAGES.items():
        rows = by_route.get(route)
        if not rows:
            continue
        semantic = lambda c: c != "syntax"
        result = dict(semantic={}, syntax={}, hit={}, margin={}, p1={}, novel={}, seen={})
        prefix_diff = {}
        clean = [r for r in rows if not r["off_format"]]
        java_rows = [r for r in clean if r["language"] == "java"]
        py_rows = [r for r in clean if r["language"] == "python"]
        for name, a, b in COMPARISONS:
            min_s = 3
            result["semantic"][name] = compare(java_rows, a, b, "logit", semantic, rng, min_s)
            result["syntax"][name] = compare(java_rows, a, b, "logit", lambda c: c == "syntax", rng, min_s)
            result["hit"][name] = compare(java_rows, a, b, "hit", semantic, rng, min_s)
            result["p1"][name] = compare(java_rows, a, b, "p1", semantic, rng, min_s)
            margin_rows = [r for r in java_rows if r["margin"] is not None]
            result["margin"][name] = compare(margin_rows, a, b, "margin", semantic, rng, min_s)
            result["novel"][name] = compare([r for r in java_rows if not r["gold_seen"]], a, b, "logit", semantic, rng, min_s)
            result["seen"][name] = compare([r for r in java_rows if r["gold_seen"]], a, b, "logit", semantic, rng, min_s)
        for name, a, b in PY_COMPARISONS:
            result["semantic"][name] = compare(py_rows, a, b, "logit", semantic, rng, 2)
        rep0 = [r for r in rows if r["repeat"] == 0]
        variants = defaultdict(list)
        for r in clean:
            if r["repeat"] == 0 and r["cls"] != "syntax":
                variants[r["variant"]].append(r)
        result["variant_means"] = {v: dict(logit=float(np.mean([r["logit"] for r in rs])), p1=float(np.mean([r["p1"] for r in rs])),
                                           hit=float(np.mean([r["hit"] for r in rs])), n=len(rs),
                                           capped=float(np.mean([r["p1"] >= P_MAX for r in rs])),
                                           low_conf=float(np.mean([r["p1"] < 0.9 for r in rs]))) for v, rs in sorted(variants.items())}
        xs = np.array([r["prefix_chars"] for r in clean if r["cls"] != "syntax" and r["repeat"] == 0], dtype=float)
        ys = np.array([r["logit"] for r in clean if r["cls"] != "syntax" and r["repeat"] == 0], dtype=float)
        result["prefix_length_corr"] = float(np.corrcoef(xs, ys)[0, 1]) if len(xs) > 2 else None
        result["noise"] = noise(rows)
        results["routes"][label] = result
        distinct = sorted({(r["returned_model"], r["system_fingerprint"], r["provider"]) for r in rows}, key=str)
        results["instruments"][label] = dict(
            route=route, measurements=len(rep0), off_format_share=float(np.mean([r["off_format"] for r in rep0])),
            single_alternative_share=float(np.mean([r["n_alt"] == 1 for r in rep0])), mean_alternatives=float(np.mean([r["n_alt"] for r in rep0])),
            model_versions=[list(d) for d in distinct])

    if sample_rows:
        results["sampling"] = {}
        for route, label in SAMPLE_ROUTES.items():
            rows = [r for r in sample_rows if r["route"] == route]
            if not rows:
                continue
            entry = dict(sites=len(rows), semantic={})
            for name, a, b in COMPARISONS:
                entry["semantic"][name] = dict(share=compare(rows, a, b, "share", lambda c: c != "syntax", rng, 2),
                                               hit=compare(rows, a, b, "hit", lambda c: c != "syntax", rng, 2))
            variants = defaultdict(list)
            for r in rows:
                variants[r["variant"]].append(r)
            entry["variant_means"] = {v: dict(share=float(np.mean([r["share"] for r in rs])), distinct=float(np.mean([r["distinct"] for r in rs])),
                                              hit=float(np.mean([r["hit"] for r in rs])), n=len(rs)) for v, rs in sorted(variants.items())}
            results["sampling"][label] = entry
        results["calibration"] = calibration(sample_rows, measures)

    results["local_controls"] = local_controls(db, measures, rng)

    # Row count validation: every planned request must end as a valid measurement or as an explicit error.
    done = dict(db.execute("SELECT q.route, COUNT(DISTINCT q.request_key) FROM responses r JOIN requests q USING(request_key) WHERE r.valid=1 AND q.prompt_sha256 IS NOT NULL GROUP BY q.route"))
    results["request_counts"] = {route: dict(planned=expected[route], valid=done.get(route, 0)) for route in expected}
    for route, c in results["request_counts"].items():
        if c["planned"] != c["valid"]:
            problems.append(f"{route}: {c['valid']} von {c['planned']} Requests gültig")
    if not measures and not sample_rows:
        problems.append("keine Messwerte gefunden")

    results["costs"] = {str(r[0]): round(r[1], 4) for r in db.execute("SELECT q.stage, SUM(cost_usd) FROM responses r JOIN requests q USING(request_key) GROUP BY q.stage")}
    results["cost_total_usd"] = db.execute("SELECT SUM(cost_usd) FROM responses").fetchone()[0]

    export_parquet(db)
    columns = sorted(measures[0]) if measures else []
    if measures:
        pq.write_table(pa.table({c: [m[c] for m in measures] for c in columns}), RESULTS / "measures.parquet", compression="zstd")
    if sample_rows:
        pq.write_table(pa.table({c: [m[c] for m in sample_rows] for c in sorted(sample_rows[0])}), RESULTS / "samples_measures.parquet", compression="zstd")
    (RESULTS / "analysis.json").write_text(json.dumps(results, indent=1, sort_keys=True) + "\n")
    if results["routes"]:
        figure(results)
    for problem in problems:
        print("PROBLEM:", problem, file=sys.stderr)
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
