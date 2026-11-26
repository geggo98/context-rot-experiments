#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = []
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Study 8 runner (very long and far-away prohibition lists, with mixed filler text): the machinery of ../run.py, prompts with a list of rules that never apply between instruction and code.

  run.py run --stage NAME [--workers 4] [--timeout 600]   run a stage; repeat after any abort, finished requests are skipped
  run.py run --stage NAME --dry-run
  run.py --status                                         is a run active, since when, how much was spent

Stages: luna-1000, luna-1001 (all 16 conditions, D0 and D4), terra-1000 (7 conditions, D0 and D4), sol-1000 (7 conditions, D0 only): the budget does not allow more.
The rule text is stored once in `artifacts`; `requests.body` carries only {{filler:<sha256>}} and the runner substitutes the text
just before sending. The API caches only identical prompts (measured 2026-11-20), so every site pays the full input price.
Exit codes: 0 done or nothing to do, 1 errors, 2 budget stop, 75 already running, 130/143 aborted.
"""
import importlib.util
import json
import re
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
R.MANIFEST = HERE.parent / "study4/corpus/manifest.json"   # frozen sites of study 3, unchanged
# Hard limit of this study , deliberately not taken from the environment.
R.BUDGET_USD = 2.60   # what is left of the 5 USD approved for studies 7 and 8 (2.39 USD were spent in study 7); deliberately not from the environment
R.ROUTES["gpt-6.1-terra"] = dict(api="openai", model="gpt-6.1-terra", price=(1.00, 0.05, 5.00))
R.SCHEMA += """
CREATE TABLE IF NOT EXISTS s8_requests (
  request_key TEXT PRIMARY KEY, stage TEXT, condition TEXT, scenario TEXT, variant TEXT, site TEXT, cls TEXT, gold TEXT,
  gold_seen INTEGER, stratum TEXT, filler_sha256 TEXT, seed INTEGER);
"""

CONDITIONS_FILE = HERE / "corpus/conditions.json"
TASK = 'Complete the Java source file in the section "Source file". Continue exactly at its end.'
TASK_RULES = TASK + '\nFollow every rule in the section "Rules".'
PLACEHOLDER = re.compile(r"\{\{filler:([0-9a-f]{64})\}\}")
FILLERS = {}  # sha256 -> text, filled by load_sites

_ORIGINAL_HTTP = R.http
SAMPLE = (9, 1)  # all semantic sites, the syntax site


def _conditions():
    return json.loads(CONDITIONS_FILE.read_text())


def build_message(condition, conditions, prefix):
    """none is byte-identical to study 4, 6 and 7. Rules (if any) come first under "# Rules" with the instruction to follow them, then the filler under "# Reference material", then the source."""
    if condition == "none":
        return f"# Task\n{TASK}\n\n# Source file\n```java\n{prefix}"
    c = conditions[condition]
    text = f"{{{{filler:{c['sha256']}}}}}"
    if c["kind"] == "filler":
        return f"# Task\n{TASK}\n\n# Reference material\n{text}\n\n# Source file\n```java\n{prefix}"
    out = f"# Task\n{TASK_RULES}\n\n# Rules\n{text}\n\n"
    if "filler_sha256" in c:
        out += f"# Reference material\n{{{{filler:{c['filler_sha256']}}}}}\n\n"
    return out + f"# Source file\n```java\n{prefix}"


def http(url, key, body=None, timeout=300):
    """Substitute the filler just before sending."""
    if not PLACEHOLDER.search(body or ""):
        return _ORIGINAL_HTTP(url, key, body, timeout)
    full = PLACEHOLDER.sub(lambda mm: json.dumps(FILLERS[mm.group(1)], ensure_ascii=False)[1:-1], body)
    return _ORIGINAL_HTTP(url, key, full, timeout)


def load_sites(db):
    conditions = _conditions()
    for name, c in conditions.items():
        text = (HERE / "corpus" / c["file"]).read_text()
        if R.sha(text) != c["sha256"]:
            sys.exit(f"{name}: file differs from conditions.json; run build_corpus.py")
        FILLERS[c["sha256"]] = text
        R.artifact(db, "rules", text)
        if "filler_sha256" in c:
            ftext = (HERE / "corpus" / c["filler_file"]).read_text()
            if R.sha(ftext) != c["filler_sha256"]:
                sys.exit(f"{name}: filler differs from conditions.json; run build_rules.py")
            FILLERS[c["filler_sha256"]] = ftext
            R.artifact(db, "filler", ftext)
    R.artifact(db, "system_prompt", R.SYSTEM_PROMPT)
    db.commit()
    return [{**s, "scenario": e["scenario"], "variant": e["variant"]} for e in json.loads(R.MANIFEST.read_text()) for s in e["sites"]]


def chosen_sites(sites, sample):
    """Per scenario the `sample[0]` semantic ids and `sample[1]` syntax ids with the smallest hash; D0 and D4 share the ids."""
    chosen = set()
    for scenario in sorted({s["scenario"] for s in sites}):
        for syntax, count in ((False, sample[0]), (True, sample[1])):
            ids = sorted({s["site"] for s in sites if s["scenario"] == scenario and (s["cls"] == "syntax") == syntax}, key=lambda i: R.sha(f"{scenario}:{i}"))
            chosen |= {(scenario, i) for i in ids[:count]}
    return chosen


def plan_requests(db, sites, name):
    stage = R.STAGES[name]
    route, conditions = stage["route"], _conditions()
    out = {}
    chosen = chosen_sites(sites, stage.get("sample", SAMPLE))
    for condition in stage["conditions"]:
        taken = {}
        for s in sites:
            if s["scenario"] not in stage["scenarios"] or s["variant"] not in stage["variants"] or (s["scenario"], s["site"]) not in chosen:
                continue
            count = taken.setdefault((s["scenario"], s["variant"]), 0)
            if stage.get("site_limit") and count >= stage["site_limit"]:
                continue
            taken[(s["scenario"], s["variant"])] += 1
            message = build_message(condition, conditions, s["prefix"])
            body = R.build_body(route, message, stage["seed"], flex=stage["flex"], want_logprobs=True, max_tokens=4)
            text = json.dumps(body, ensure_ascii=False, sort_keys=True)
            key = R.sha(f"{route}|0|{'flex' if stage['flex'] else 'std'}|" + json.dumps({k: v for k, v in body.items() if k != "service_tier"}, ensure_ascii=False, sort_keys=True))
            c = conditions.get(condition)
            out[key] = dict(key=key, route=route, body=text, prompt_sha=R.sha(message), repeat=0, seed=stage["seed"], want=True, flex=stage["flex"],
                            chars=len(s["prefix"]) + len(R.SYSTEM_PROMPT) + 200, filler_tokens=c["tokens"] if c else 0)
            db.execute("INSERT OR IGNORE INTO s8_requests VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                       (key, name, condition, s["scenario"], s["variant"], s["site"], s["cls"], s["gold"], int(s["gold_seen"]), s.get("stratum"), c["sha256"] if c else None, stage["seed"]))
    db.commit()
    return list(out.values())


def estimated_cost(item):
    """No cache: full input price. Filler tokens are known, the rest is estimated with 3 characters per token."""
    p_in, _cached, p_out = R.ROUTES[item["route"]]["price"]
    tokens_in, tokens_out = item["filler_tokens"] + item["chars"] / 3 + 12, 8
    cost = (tokens_in * p_in + tokens_out * p_out) / 1e6
    return cost / 2 if item["flex"] else cost


def stages():
    both = dict(scenarios=("warehouse", "expense"), variants=("D0", "D4"), flex=True)
    every = ["none"] + sorted(_conditions())
    core = ["none", "ban-200", "ban-400", "ban-48_mixed-7k", "ban-200_mixed-7k", "req-48_mixed-7k", "positive-50"]
    return {
        "pilot": dict(route="gpt-5.6-luna", conditions=["ban-200_mixed-7k"], scenarios=("warehouse",), variants=("D0",), flex=True, site_limit=3, sample=(9, 1), seed=1000),
        "luna-1000": dict(route="gpt-5.6-luna", conditions=every, seed=1000, **both),
        "luna-1001": dict(route="gpt-5.6-luna", conditions=every, seed=1001, **both),
        "terra-1000": dict(route="gpt-6.1-terra", conditions=core, seed=1000, **both),
        "sol-1000": dict(route="gpt-6-sol", conditions=core, seed=1000, scenarios=("warehouse", "expense"), variants=("D0",), flex=True),
    }


def main():
    R.STAGES.clear()
    R.STAGES.update(stages())
    R.http, R.load_sites, R.plan_requests, R.estimated_cost = http, load_sites, plan_requests, estimated_cost
    db = R.connect()
    R.artifact(db, "script", Path(__file__).read_text())
    db.commit()
    db.close()
    return R.main()


if __name__ == "__main__":
    sys.exit(main())
