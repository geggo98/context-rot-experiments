#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = []
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Study 2 runner: the machinery of ../run.py with its own database, corpus, budget and stages.

  run.py probe                 which model versions return logprobs without reasoning
  run.py run --stage NAME      run a stage; repeat after any abort, finished requests are skipped
  run.py run --stage NAME --dry-run
  run.py --status              is a run active, since when, how much was spent

Exit codes: 0 done or nothing to do, 1 errors, 2 budget stop, 75 already running, 130/143 aborted.
"""
import hashlib
import importlib.util
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
_spec = importlib.util.spec_from_file_location("study1_run", HERE.parent / "run.py")
R = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(R)

R.RESULTS = HERE / "results"
R.DB = R.RESULTS / "experiment.sqlite"
R.LOCK = R.RESULTS / ".run.lock"
R.STATUS = R.RESULTS / ".run.status"
R.MANIFEST = HERE / "corpus/manifest.json"
R.BUDGET_USD = 1.00  # hard limit of this study, deliberately not taken from the environment

R.ROUTES.update({
    "gpt-6.1-terra": dict(api="openai", model="gpt-6.1-terra", price=(1.00, 0.05, 5.00)),
})
PROBE_ROUTES = ("gpt-6.1-sol", "gpt-6-sol", "gpt-5.6-sol", "gpt-6.1-terra", "gpt-5.6-terra", "gpt-6-luna", "gpt-5.6-luna")
PROBE_SITES = (("order", "V0"), ("order", "N4"))


def probe_prompts():
    """Neutral prompts: two fixed sites per variant from the corpus of study 1, chosen by hash, not by outcome."""
    manifest = json.loads((HERE.parent / "corpus/manifest.json").read_text())
    prompts = []
    for scenario, variant in PROBE_SITES:
        entry = next(e for e in manifest if e["scenario"] == scenario and e["variant"] == variant)
        semantic = [s for s in entry["sites"] if s["cls"] != "syntax"]
        semantic.sort(key=lambda s: R.sha(s["site"]))
        prompts += [(scenario, variant, s["site"], s["prefix"]) for s in semantic[:2]]
    return prompts


def probe():
    db = R.connect()
    run_id = R.start_run(db, "probe")
    R.artifact(db, "script", Path(__file__).read_text())
    R.snapshot_models(db, run_id, ["gpt-5.6-luna"])
    for route in PROBE_ROUTES:
        for flex in (False, True):
            # A route is tried once per tier first: a hard refusal should not cost six requests.
            prompts = probe_prompts()
            for index, (_scenario, _variant, _site, prefix) in enumerate(prompts):
                body = R.build_body(route, prefix, 1, flex=flex)
                text = json.dumps(body, ensure_ascii=False, sort_keys=True)
                key = R.sha(f"probe|{route}|{flex}|{text}")
                if db.execute("SELECT 1 FROM responses WHERE request_key=? AND valid=1", (key,)).fetchone():
                    continue
                db.execute("INSERT OR IGNORE INTO requests VALUES (?,?,?,?,?,?,?,?,?)", (key, "probe", route, R.URLS["openai"], None, 0, 1, text, R.now()))
                sent = R.now()
                status, headers, raw, err, latency = R.http(R.URLS["openai"], R.load_key("openai"), text, timeout=180)
                valid, reason = R.store_response(db, run_id, key, route, 1, sent, status, headers, raw, err, latency, True, flex)
                db.commit()
                rid = db.execute("SELECT MAX(response_id) FROM responses WHERE request_key=?", (key,)).fetchone()[0]
                tops = db.execute("SELECT token, round(exp(logprob),4) FROM token_logprobs WHERE response_id=? AND position=0 ORDER BY rank", (rid,)).fetchall()
                tier, returned, reasoning, cost = db.execute("SELECT service_tier, returned_model, reasoning_tokens, cost_usd FROM responses WHERE response_id=?", (rid,)).fetchone()
                detail = "" if status == 200 else (raw or "")[:200]
                print(f"{route} flex={flex} #{index} status={status} valid={valid} reason={reason} tier={tier} model={returned} reasoning={reasoning} cost={cost:.6f} n_alt={len(tops)} top={tops[:3]} {detail}", flush=True)
                if not valid:
                    break
    R.finish_run(db, run_id, 0, 0, 0, 0)
    print(f"spent total: {R.spent(db):.4f} USD", file=sys.stderr)
    return 0


def stages_from_manifest():
    """Stage definitions depend on the corpus, see corpus/stages.json, written when the corpus is frozen."""
    path = HERE / "corpus/stages.json"
    if not path.exists():
        return {}
    return {name: dict(stage, scenarios=tuple(stage["scenarios"]), variants=tuple(stage["variants"])) for name, stage in json.loads(path.read_text()).items()}


def main():
    R.STAGES.clear()
    R.STAGES.update(stages_from_manifest())
    if sys.argv[1:2] == ["probe"]:
        return probe()
    db = R.connect()
    R.artifact(db, "script", Path(__file__).read_text())
    if sys.argv[1:2] == ["run"]:
        db.execute("DELETE FROM sites")  # derived from the manifest; rows of an older corpus state would block current ones
    db.commit()
    db.close()
    return R.main()


if __name__ == "__main__":
    sys.exit(main())
