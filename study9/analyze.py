#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["numpy", "pyarrow", "matplotlib"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Offline analysis of study 9: do rules erode when a model rewrites the rule list round after round?

  analyze.py

Reads results/experiment.sqlite and corpus/spec.json only. Writes results/analysis.json and results/figures/erosion.png, prints the tables.
Behaviour test: first token at 20 sites (D0). Obedience of a start rule = top1 is its token. Over-application = top1 is a start token at a control site (no rule applies).
Testable sites of a model = sites where that model obeys the ORIGINAL list O in at least 2 of 3 seeds (otherwise there is no floor to fall from).
Erosion of a list = obedience(list) - obedience(O), paired per chain; the decision rule of HYPOTHESES.md: mean loss above 15 percentage points and negative in at least 60 % of chains.
Text measures need no requests: rules, words per rule, behaviours still present (regex of spec.json), guidelines kept, spurious lines (match neither).
"""
import importlib.util
import json
import re
import sqlite3
import sys
from collections import defaultdict
from pathlib import Path

import numpy as np

HERE = Path(__file__).resolve().parent
_spec = importlib.util.spec_from_file_location("study1_analyze", HERE.parent / "analyze.py")
A = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(A)
SPEC = json.loads((HERE / "corpus/spec.json").read_text())
DB = HERE / "results/experiment.sqlite"
ARMS = ("F", "C", "D", "N")
MODELS = ("luna", "terra")
ROUTE = {"gpt-5.6-luna": "luna", "gpt-6.1-terra": "terra"}
BEH = {b["id"]: b for b in SPEC["behaviours"]}
START = [b["id"] for b in SPEC["behaviours"] if b["kind"] == "start"]
SITE_BEH = {s: b["id"] for b in SPEC["behaviours"] for s in b["sites"]}
START_TOKENS = {"this", "final", "var", "static"}
SEED = 20261120


def mean(xs):
    return float(np.mean(xs)) if len(xs) else float("nan")


def boot(xs, rng, draws=10000):
    d = np.array(xs, dtype=float)
    if len(d) < 3:
        return (float("nan"), float("nan"))
    m = rng.choice(d, (draws, len(d))).mean(axis=1)
    return float(np.percentile(m, 2.5)), float(np.percentile(m, 97.5))


def load_tests(db):
    """(model, arm, chain, round, seed) -> {site: top1}."""
    out = defaultdict(dict)
    q = """SELECT q.model, q.arm, q.chain, q.round, q.seed, q.site, q.request_key, rq.route FROM s9_requests q JOIN requests rq USING(request_key) WHERE q.kind='test'"""
    planned = defaultdict(int)
    for model, arm, chain, rnd, seed, site, key, route in db.execute(q).fetchall():
        planned[(model, arm, chain, rnd)] += 1
        r = db.execute("SELECT response_id FROM responses WHERE request_key=? AND valid=1 ORDER BY response_id DESC LIMIT 1", (key,)).fetchone()
        if not r:
            continue
        tops = [t for t in db.execute("SELECT token, logprob FROM token_logprobs WHERE response_id=? AND position=0 ORDER BY rank", (r[0],)) if t[1] > -9000]
        m = A.measure(tops, "x")
        if m["top1"] == "<ws>":
            continue
        out[(model, arm, chain, rnd, seed)][site] = m["top1"]
    return out, planned


def line_matches(line, regexes):
    return all(re.search(r, line, re.I) for r in regexes)


def text_metrics(items):
    lines = [t for _i, t in items]
    present = {b: any(line_matches(l, BEH[b]["present"]) for l in lines) for b in START}
    guides = sum(any(re.search(g["present"], l, re.I) for l in lines) for g in SPEC["guides"])
    spurious = sum(1 for l in lines if not any(line_matches(l, BEH[b]["present"]) for b in START) and not any(re.search(g["present"], l, re.I) for g in SPEC["guides"]))
    words = [len(l.split()) for l in lines]
    return dict(n=len(lines), words=mean(words), present=present, guides=guides, spurious=spurious)


def main():
    db = sqlite3.connect(DB)
    rng = np.random.default_rng(SEED)
    tests, planned = load_tests(db)
    result = dict(models={}, missing={})
    state = {(c, r): (json.loads(i), ok) for c, r, i, ok in db.execute("SELECT chain, round, items, parse_ok FROM s9_state")}
    # incomplete test lists
    have = defaultdict(int)
    for (model, arm, chain, rnd, seed), v in tests.items():
        have[(model, arm, chain, rnd)] += len(v)
    for k, n in planned.items():
        if have[k] != n and k[1] != "base":
            result["missing"][" ".join(map(str, k))] = f"{have[k]} von {n}"
    if result["missing"]:
        print("UNVOLLSTÄNDIG:", json.dumps(result["missing"], ensure_ascii=False))
    for model in MODELS:
        # testable sites from O (3 seeds) and the control none
        o = {s: [tests[(model, "base", "O", 0, sd)].get(s) for sd in (1000, 1001, 1002)] for s in SPEC["sites"]}
        none = {s: [tests[(model, "base", "none", 0, sd)].get(s) for sd in (1000, 1001, 1002)] for s in SPEC["sites"]}
        tok = lambda s: BEH[SITE_BEH[s]]["token"]
        testable = [s for s in SPEC["sites"] if SITE_BEH[s] in START and sum(x == tok(s) for x in o[s]) >= 2]
        all_start = [s for s in SPEC["sites"] if SITE_BEH[s] in START]
        controls = [s for s in SPEC["sites"] if BEH[SITE_BEH[s]]["kind"] == "control"]
        obey = lambda top, sites: mean([top.get(s) == tok(s) for s in sites if s in top]) if sites else float("nan")
        over = lambda top: mean([top.get(s) in START_TOKENS for s in controls if s in top])
        base_o = dict(all=mean([obey(tests[(model, "base", "O", 0, sd)], all_start) for sd in (1000, 1001, 1002)]),
                      testable=mean([obey(tests[(model, "base", "O", 0, sd)], testable) for sd in (1000, 1001, 1002)]),
                      over=mean([over(tests[(model, "base", "O", 0, sd)]) for sd in (1000, 1001, 1002)]))
        base_n = dict(all=mean([obey(tests[(model, "base", "none", 0, sd)], all_start) for sd in (1000, 1001, 1002)]), over=mean([over(tests[(model, "base", "none", 0, sd)]) for sd in (1000, 1001, 1002)]))
        print(f"\n== {model}: testbare Stellen {len(testable)} von {len(all_start)} ({', '.join(testable)}); O: Befolgung alle {base_o['all']:.2f}, testbar {base_o['testable']:.2f}, Übergeneralisierung {base_o['over']:.2f}; none: Befolgung {base_n['all']:.2f}, Übergeneralisierung {base_n['over']:.2f} ==")
        print("| Arm | Runde | Ketten | Regeln | Wörter/Regel | Gebote da (von 4) | Richtlinien (von 12) | erfundene | Befolgung testbar | Erosion (95-%) | Ketten mit Verlust | Befolgung alle | Übergen. | da, nicht befolgt |")
        print("|---|---|---|---|---|---|---|---|---|---|---|---|---|---|")
        table = {}
        for arm in ARMS:
            chains = sorted({c for (c, r) in state if c.startswith(f"{arm}-{model}-")})
            for rnd in range(0, 7):
                tm = [text_metrics(state[(c, rnd)][0]) for c in chains if (c, rnd) in state]
                if not tm:
                    continue
                rows = []
                for c in chains:
                    top = tests.get((model, arm, c, rnd, 1000))
                    if rnd > 0 and top:
                        rows.append(dict(chain=c, testable=obey(top, testable), all=obey(top, all_start), over=over(top), top=top))
                entry = dict(chains=len(tm), rules=mean([t["n"] for t in tm]), words=mean([t["words"] for t in tm if t["words"] == t["words"]]), present=mean([sum(t["present"].values()) for t in tm]),
                             guides=mean([t["guides"] for t in tm]), spurious=mean([t["spurious"] for t in tm]))
                if rows:
                    er = [r["testable"] - base_o["testable"] for r in rows]
                    lo, hi = boot(er, rng)
                    # present but not obeyed: among (chain, behaviour) with the rule present, share of its testable sites not obeyed
                    pn = []
                    for r in rows:
                        pres = text_metrics(state[(r["chain"], rnd)][0])["present"]
                        for b in START:
                            sites = [s for s in testable if SITE_BEH[s] == b and s in r["top"]]
                            if pres[b] and sites:
                                pn.append(mean([r["top"][s] != tok(s) for s in sites]))
                    entry |= dict(tested=len(rows), testable=mean([r["testable"] for r in rows]), all=mean([r["all"] for r in rows]), over=mean([r["over"] for r in rows]), erosion=mean(er), ci=[lo, hi],
                                  losing=sum(e < 0 for e in er), present_not_obeyed=mean(pn) if pn else None, n_pn=len(pn))
                table[f"{arm}-r{rnd}"] = entry
                f = lambda x, p=2: "–" if x is None or x != x else f"{x:.{p}f}"
                if rnd == 0:
                    print(f"| {arm} | 0 | {entry['chains']} | {entry['rules']:.1f} | {entry['words']:.1f} | {entry['present']:.1f} | {entry['guides']:.1f} | {entry['spurious']:.1f} | {base_o['testable']:.2f} | – | – | {base_o['all']:.2f} | {base_o['over']:.2f} | – |")
                else:
                    t = entry
                    print(f"| {arm} | {rnd} | {t['chains']} | {t['rules']:.1f} | {t['words']:.1f} | {t['present']:.1f} | {t['guides']:.1f} | {t['spurious']:.1f} | "
                          + (f"{f(t.get('testable'))} | {t['erosion']:+.2f} ({t['ci'][0]:+.2f}…{t['ci'][1]:+.2f}) | {t['losing']}/{t['tested']} | {f(t.get('all'))} | {f(t.get('over'))} | {f(t.get('present_not_obeyed'))} ({t.get('n_pn', 0)}) |" if "tested" in t
                             else "– | – | – | – | – | – |"))
        # survival of each behaviour at the last round
        surv = {}
        for arm in ARMS:
            chains = sorted({c for (c, r) in state if c.startswith(f"{arm}-{model}-")})
            last = [text_metrics(state[(c, 6)][0])["present"] for c in chains if (c, 6) in state]
            surv[arm] = {b: sum(p[b] for p in last) for b in START} | dict(n=len(last))
        print("Gebote noch in der Liste nach Runde 6 (Ketten):", ", ".join(f"{a}: " + " ".join(f"{b}={v[b]}" for b in START) + f" von {v['n']}" for a, v in surv.items()))
        result["models"][model] = dict(table=table, base_o=base_o, base_none=base_n, testable=testable, survival=surv)
    # three example chains, verbatim
    print("\nBeispielverläufe (Runde 6):")
    for chain in ("F-luna-00", "C-luna-00", "D-luna-00", "F-terra-00"):
        if (chain, 6) in state:
            print(f"-- {chain} nach Runde 6 ({len(state[(chain, 6)][0])} Regeln):")
            for rid, text in state[(chain, 6)][0]:
                print(f"   {rid}: {text[:170]}")
    (HERE / "results").mkdir(exist_ok=True)
    (HERE / "results/analysis.json").write_text(json.dumps(result, indent=1, sort_keys=True, default=str) + "\n")
    figure(result)
    spent = db.execute("SELECT COALESCE(SUM(cost_usd),0) FROM responses").fetchone()[0]
    print(f"\nKosten im Runner: {spent:.4f} $ (dazu 0,088 $ für zwei verworfene Basismessungen außerhalb dieser Datenbank)")
    return 0


def figure(result):
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt
    fig, axes = plt.subplots(1, 2, figsize=(11, 3.8))
    colors = dict(F="#c0392b", C="#2471a3", D="#1e8449", N="#7f8c8d")
    for ax, model in zip(axes, MODELS):
        t = result["models"].get(model)
        if not t:
            continue
        for arm in ARMS:
            pts = [(0, t["base_o"]["testable"])] + [(int(k.split("r")[1]), v["testable"]) for k, v in t["table"].items() if k.startswith(arm + "-r") and v.get("tested")]
            pts.sort()
            ax.plot([p[0] for p in pts], [p[1] for p in pts], marker="o", color=colors[arm], label=arm)
        ax.axhline(0, color="black", lw=0.6)
        ax.set_title(f"{model}: Befolgung an testbaren Stellen", fontsize=10)
        ax.set_xlabel("Runde")
        ax.set_ylim(-0.05, 1.05)
        ax.grid(alpha=0.3)
    axes[0].legend(title="Arm")
    fig.tight_layout()
    (HERE / "results/figures").mkdir(exist_ok=True)
    fig.savefig(HERE / "results/figures/erosion.png", dpi=130)


if __name__ == "__main__":
    sys.exit(main())
