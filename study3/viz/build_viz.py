#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["numpy", "pyarrow", "matplotlib"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Build viz/index.html: the corpus of study 3 with every measured site, top-5 tokens per model and the analysis curves.

  build_viz.py

Reads results/experiment.sqlite, corpus/manifest.json and results/analysis.json; writes viz/index.html from viz/template.html.
Metrics come from the same load()/measure() as analyze.py, so the page shows the numbers of REPORT.md.
"""
import importlib.util
import json
import sqlite3
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
STUDY = HERE.parent
_spec = importlib.util.spec_from_file_location("study3_analyze", STUDY / "analyze.py")
AN = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(AN)
S2 = AN.S2
_spec = importlib.util.spec_from_file_location("check_commented", HERE / "check_commented.py")
CC = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(CC)
ROUTES = {"luna": "gpt-5.6-luna", "sol": "gpt-6-sol", "terra": "gpt-6.1-terra"}
assert {v: k for k, v in ROUTES.items()} == S2.MODELS


def commented_entries(entries):
    """Add S0k/D0k: S0 with comment lines inserted (viz/commented/, not part of the study, never measured).

    The checker guarantees that dropping comment-only lines gives S0 exactly, so every S0/D0 site maps to the same code line.
    """
    summaries = {}
    for scenario in sorted({e["scenario"] for e in entries}):
        java, meta = HERE / f"commented/{scenario}.java", HERE / f"commented/{scenario}.json"
        if not java.exists():
            continue
        base = next(e for e in entries if e["scenario"] == scenario and e["variant"] == "S0")
        problems = CC.check(scenario, base["code"])
        if not problems[0].startswith("OK"):
            sys.exit("\n".join(problems))
        summaries[scenario] = json.loads(meta.read_text())["summary"]
        text = java.read_text()
        starts, offset = [], 0                      # offset of each code line (comment lines skipped) in the commented text
        for line in text.splitlines(keepends=True):
            if not CC.COMMENT_LINE.match(line):
                starts.append(offset)
            offset += len(line)
        for ladder, variant in (("steps", "S0"), ("dose", "D0")):
            source = next(e for e in entries if e["scenario"] == scenario and e["variant"] == variant)
            if source["code"] != base["code"]:
                sys.exit(f"{scenario}/{variant} weicht von S0 ab, Abbildung unmöglich")
            sites = []
            for s in source["sites"]:
                line = base["code"].count("\n", 0, s["pos"])
                column = s["pos"] - (base["code"].rfind("\n", 0, s["pos"]) + 1)
                pos = starts[line] + column
                rest = lambda code, at: code[at:code.find("\n", at)]  # rest of the code line after the site
                if rest(text, pos) != rest(base["code"], s["pos"]):
                    sys.exit(f"{scenario}/{variant}/{s['site']}: Abbildung trifft nicht dieselbe Codezeile")
                sites.append(dict(s, pos=pos, m={k: None for k in ROUTES}, ref=variant))
            entries.append(dict(scenario=scenario, ladder=ladder, variant=variant + "k", code=text, sites=sites, commented=True))
    return summaries


def main():
    db = sqlite3.connect(STUDY / "results/experiment.sqlite")
    rows, _noise, _sites, _gave_up = S2.load(db)
    # Raw top-5 of the response that load() used: the last valid one for repeat 0.
    last = {}
    for rid, route, prompt_sha in db.execute(
            "SELECT r.response_id,q.route,q.prompt_sha256 FROM responses r JOIN requests q USING(request_key) "
            "WHERE r.valid=1 AND q.stage!='probe' AND q.repeat_index=0 ORDER BY r.response_id"):
        last[(route, prompt_sha)] = rid
    tops = {}
    for rid, token, lp in db.execute("SELECT response_id,token,logprob FROM token_logprobs WHERE position=0 ORDER BY response_id,rank"):
        if lp > -9000:
            tops.setdefault(rid, []).append([token, round(min(lp, 0.0), 5)])
    measured = {}
    for r in rows:
        model = r["model"]  # S2.MODELS maps route -> short name
        rid = last.get((ROUTES[model], r["prompt_sha"]))
        measured[(r["scenario"], r["variant"], r["site"], model)] = dict(
            top=tops.get(rid, []), p1=r["p1"], logit=r["logit"], top1=r["top1"], hit=bool(r["hit"]), off=bool(r["off_format"]))

    manifest = json.loads((STUDY / "corpus/manifest.json").read_text())
    entries = []
    for e in manifest:
        sites = []
        for s in e["sites"]:
            sites.append(dict(id=s["site"], pos=len(s["prefix"]), cls=s["cls"], gold=s["gold"], stratum=s.get("stratum"),
                              m={k: measured.get((e["scenario"], e["variant"], s["site"], k)) for k in ROUTES}))
        entries.append(dict(scenario=e["scenario"], ladder=e["kind"], variant=e["variant"], code=e["domain"], sites=sites))
    summaries = commented_entries(entries)
    analysis = json.loads((STUDY / "results/analysis.json").read_text())
    curves = {}
    for model, data in analysis["models"].items():
        curves[model] = {ladder: dict(means={v: data[ladder]["means"][v]["logit"] for v in data[ladder]["means"]}, curves=data[ladder]["curves"],
                                    slope=data[ladder]["slope"], p=data[ladder]["p_trend"]) for ladder in ("steps", "dose") if data.get(ladder)}
    system = db.execute("SELECT text FROM artifacts WHERE kind='system_prompt'").fetchall()
    if len(system) != 1:
        sys.exit(f"erwartet genau einen System-Prompt, gefunden {len(system)}")
    payload = dict(entries=entries, summaries=summaries, curves=curves, routes=ROUTES, system=system[0][0], p_max=S2.A.P_MAX)
    missing = sum(1 for e in entries for s in e["sites"] for k in ROUTES if s["m"][k] is None)
    data = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).replace("</", "<\\/")
    html = (HERE / "template.html").read_text().replace("/*__DATA__*/null", data)
    (HERE / "index.html").write_text(html)
    print(f"{len(entries)} Varianten, {sum(len(e['sites']) for e in entries)} Stellen, {missing} ohne Messung; {len(html) / 1e6:.2f} MB -> {HERE / 'index.html'}", file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())
