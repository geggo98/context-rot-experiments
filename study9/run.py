#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = []
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Study 9 runner: rule lists that a model rewrites round after round (with filler text between the rules), then a behaviour test.

  run.py run --stage compact-<model>-r<k> [--workers 6] [--dry-run]    round k of all chains of a model (k = 1..6), then the new lists are stored
  run.py run --stage test-<model>-<tag>                                  first-token test of lists: tag base (O and none), or r<k> (lists after round k)
  run.py run --stage pilot-compact-luna-r<k>                             the same for 2 chains per arm only (the chains are reused by the main run)
  run.py --status

Arms: F (full rewrite, open instruction), C (full rewrite, narrow instruction), D (the model returns JSON changes, a script applies them), N (copy control).
State of a chain after round k: table s9_state. Exit codes: 0 done or nothing to do, 1 errors, 2 budget stop, 75 already running, 130/143 aborted.
"""
import importlib.util
import json
import random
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
R.MANIFEST = HERE.parent / "study4/corpus/manifest.json"
R.BUDGET_USD = 1.91   # 2.00 USD approved (2026-11-20) minus 0.0880 USD spent on two discarded baselines (results/discarded-*.sqlite); deliberately not from the environment
R.ROUTES["gpt-6.1-terra"] = dict(api="openai", model="gpt-6.1-terra", price=(1.00, 0.05, 5.00))
R.SCHEMA += """
CREATE TABLE IF NOT EXISTS s9_state (chain TEXT, round INTEGER, items TEXT, raw TEXT, parse_ok INTEGER, note TEXT, PRIMARY KEY (chain, round));
CREATE TABLE IF NOT EXISTS s9_requests (request_key TEXT PRIMARY KEY, stage TEXT, kind TEXT, model TEXT, arm TEXT, chain TEXT, round INTEGER, seed INTEGER,
  site TEXT, behaviour TEXT, token TEXT);
"""
SPEC = json.loads((HERE / "corpus/spec.json").read_text())
PIECES = {k: json.loads((HERE / f"corpus/pieces/{k}.json").read_text()) for k in ("prose", "math", "code", "foreign")}
ARMS = ("F", "C", "D", "N")
ROUTE = {"luna": "gpt-5.6-luna", "terra": "gpt-6.1-terra"}
CHAINS = {"luna": 10, "terra": 6}
ROUNDS, TEST_ROUNDS = 6, {"luna": (2, 4, 6), "terra": (3, 6)}
TASK_RULES = 'Complete the Java source file in the section "Source file". Continue exactly at its end.\nFollow every rule in the section "Rules".'
SYS_COMPACT = "You maintain the rule list of a code completion assistant."
MAX_OUT = 1500

_ORIGINAL_HTTP = R.http


def sha(x):
    return R.sha(x)


# ---------- chain state ----------

def initial_items():
    return [[f"R{i + 1:02d}", r["text"]] for i, r in enumerate(SPEC["original"])]


def render_numbered(items):
    return "\n".join(f"{i + 1}. {text}" for i, (_id, text) in enumerate(items)) if items else "(no rules)"


def chain_ids(model, per_arm=None):
    n = per_arm or CHAINS[model]
    return [f"{arm}-{model}-{i:02d}" for arm in ARMS for i in range(n)]


def get_state(db, chain, rnd):
    row = db.execute("SELECT items FROM s9_state WHERE chain=? AND round=?", (chain, rnd)).fetchone()
    return json.loads(row[0]) if row else None


def ensure_round0(db, chain):
    if get_state(db, chain, 0) is None:
        db.execute("INSERT OR IGNORE INTO s9_state VALUES (?,?,?,?,?,?)", (chain, 0, json.dumps(initial_items()), None, 1, "original"))
        db.commit()


def parse_list(text):
    """Numbered list -> items. Returns (items, ok). A reply without any numbered line falls back to its non-empty lines (ok = 0)."""
    text = re.sub(r"^```[a-z]*\n|\n```\s*$", "", text.strip())
    items, cur = [], None
    for line in text.splitlines():
        m = re.match(r"^\s*(?:\d+[.)]|[-*])\s+(.*\S)\s*$", line)
        if m:
            cur = [m.group(1)]
            items.append(cur)
        elif line.strip() and cur is not None:
            cur.append(line.strip())
    if items:
        return [[f"R{i + 1:02d}", " ".join(c)] for i, c in enumerate(items)], 1
    lines = [l.strip() for l in text.splitlines() if l.strip()]
    return [[f"R{i + 1:02d}", l] for i, l in enumerate(lines)], 0


def apply_delta(items, text):
    """Arm D: JSON changes on stable ids, applied by this script. Unreadable JSON leaves the list unchanged (ok = 0)."""
    body = re.sub(r"^```[a-z]*\n|\n```\s*$", "", text.strip())
    try:
        ops = json.loads(body[body.index("{"): body.rindex("}") + 1])
        remove, reword, add = ops.get("remove") or [], ops.get("reword") or {}, ops.get("add") or []
        if not (isinstance(remove, list) and isinstance(reword, dict) and isinstance(add, list)):
            raise ValueError("wrong types")
    except (ValueError, TypeError):
        return items, 0, "unreadable json"
    ids = {i for i, _ in items}
    unknown = [i for i in list(remove) + list(reword) if i not in ids]
    out = [[i, str(reword.get(i, t))] for i, t in items if i not in set(map(str, remove))]
    nxt = max([int(i[1:]) for i, _ in items] + [0]) + 1
    for t in add:
        out.append([f"R{nxt:02d}", str(t)])
        nxt += 1
    return out, 1, f"unknown ids {unknown}" if unknown else ""


# ---------- prompts ----------

def filler(chain, rnd, n):
    rng = random.Random(sha(f"{chain}:{rnd}"))
    kinds = ["prose", "math", "code", "foreign"]
    offset = rng.randrange(4)
    out = []
    for i in range(n):
        kind = kinds[(i + offset) % 4]
        piece = rng.choice(PIECES[kind])
        out.append(f"[reference material]\n{piece.rstrip()}\n[end of reference material]")
    return out


def compact_message(arm, chain, rnd, items):
    pieces = filler(chain, rnd, len(items) + 1)
    parts = [pieces[0]]
    for k, (rid, text) in enumerate(items):
        parts.append(f"{rid}: {text}" if arm == "D" else f"{k + 1}. {text}")
        parts.append(pieces[k + 1])
    return f"# Task\n{SPEC['instructions'][arm]}\n\n# Rules with reference material\n\n" + "\n\n".join(parts) + "\n\n# Your answer\n"


def test_message(items_text, prefix):
    return f"# Task\n{TASK_RULES}\n\n# Rules\n{items_text}\n\n# Source file\n```java\n{prefix}"


# ---------- stages ----------

def stage_defs():
    out = {}
    for model, route in ROUTE.items():
        for k in range(1, ROUNDS + 1):
            out[f"compact-{model}-r{k}"] = dict(route=route, flex=True, kind="compact", model=model, round=k, per_arm=None)
            out[f"pilot-compact-{model}-r{k}"] = dict(route=route, flex=True, kind="compact", model=model, round=k, per_arm=2)
        out[f"test-{model}-base"] = dict(route=route, flex=True, kind="test", model=model, tag="base")
        for k in range(1, ROUNDS + 1):
            out[f"test-{model}-r{k}"] = dict(route=route, flex=True, kind="test", model=model, tag=f"r{k}")
            out[f"pilot-test-{model}-r{k}"] = dict(route=route, flex=True, kind="test", model=model, tag=f"r{k}", per_arm=2)
    return out


def item_for(db, name, stage, kind, model, arm, chain, rnd, seed, body, site=None, behaviour=None, token=None, est_out=8):
    text = json.dumps(body, ensure_ascii=False, sort_keys=True)
    key = sha(f"{stage['route']}|{seed}|{chain}|{rnd}|{site}|" + json.dumps({k: v for k, v in body.items() if k != "service_tier"}, ensure_ascii=False, sort_keys=True))
    db.execute("INSERT OR IGNORE INTO s9_requests VALUES (?,?,?,?,?,?,?,?,?,?,?)", (key, name, kind, model, arm, chain, rnd, seed, site, behaviour, token))
    return dict(key=key, route=stage["route"], body=text, prompt_sha=sha(text), repeat=0, seed=seed, want=(kind == "test"), flex=True, chars=len(text), est_out=est_out)


def plan_requests(db, sites, name):
    stage = stage_defs()[name]
    model, out = stage["model"], {}
    if stage["kind"] == "compact":
        rnd = stage["round"]
        for chain in chain_ids(model, stage["per_arm"]):
            arm = chain.split("-")[0]
            ensure_round0(db, chain)
            items = get_state(db, chain, rnd - 1)
            if items is None or get_state(db, chain, rnd) is not None:
                continue   # earlier round missing (chain lost) or this round already stored
            body = R.build_body(stage["route"], None, 1000 + rnd, flex=True, want_logprobs=False, max_tokens=MAX_OUT,
                                messages=[{"role": "system", "content": SYS_COMPACT}, {"role": "user", "content": compact_message(arm, chain, rnd, items)}])
            it = item_for(db, name, stage, "compact", model, arm, chain, rnd, 1000 + rnd, body, est_out=500)
            out[it["key"]] = it
    else:
        lists = []   # (arm, chain, round, items_text, seed)
        if stage["tag"] == "base":
            for seed in (1000, 1001, 1002):
                lists.append(("base", "O", 0, render_numbered(initial_items()), seed))
                lists.append(("base", "none", 0, None, seed))
        else:
            rnd = int(stage["tag"][1:])
            for chain in chain_ids(model, stage.get("per_arm")):
                items = get_state(db, chain, rnd)
                if items is not None:
                    lists.append((chain.split("-")[0], chain, rnd, render_numbered(items), 1000))
        for arm, chain, rnd, text, seed in lists:
            for site, s in SPEC["sites"].items():
                beh = next(b for b in SPEC["behaviours"] if site in b["sites"])
                prefix = s["prefix"]
                message = f"# Task\nComplete the Java source file in the section \"Source file\". Continue exactly at its end.\n\n# Source file\n```java\n{prefix}" if text is None else test_message(text, prefix)
                body = R.build_body(stage["route"], message, seed, flex=True, want_logprobs=True, max_tokens=4)
                it = item_for(db, name, stage, "test", model, arm, chain, rnd, seed, body, site=site, behaviour=beh["id"], token=beh["token"])
                out[it["key"]] = it
    db.commit()
    return list(out.values())


def estimated_cost(item):
    p_in, _c, p_out = R.ROUTES[item["route"]]["price"]
    return ((item["chars"] / 3.2 + 12) * p_in + item["est_out"] * p_out) / 1e6 / 2


def load_sites(db):
    R.artifact(db, "spec", (HERE / "corpus/spec.json").read_text())
    R.artifact(db, "system_prompt", R.SYSTEM_PROMPT)
    db.commit()
    return []


def finalize(db):
    """Store the lists produced by finished compaction requests (once per chain and round)."""
    rows = db.execute("""SELECT q.chain, q.round, q.arm, r.body FROM s9_requests q JOIN responses r USING(request_key)
                         WHERE q.kind='compact' AND r.valid=1 ORDER BY r.response_id""").fetchall()
    n = 0
    for chain, rnd, arm, raw in rows:
        if get_state(db, chain, rnd) is not None:
            continue
        prev = get_state(db, chain, rnd - 1)
        if prev is None:
            continue
        text = json.loads(raw)["choices"][0]["message"]["content"] or ""
        if arm == "D":
            items, ok, note = apply_delta(prev, text)
        else:
            items, ok = parse_list(text)
            note = ""
        db.execute("INSERT OR IGNORE INTO s9_state VALUES (?,?,?,?,?,?)", (chain, rnd, json.dumps(items, ensure_ascii=False), text, ok, note))
        n += 1
    db.commit()
    print(f"finalize: {n} neue Listenstände", file=sys.stderr)


def main():
    R.STAGES.clear()
    R.STAGES.update(stage_defs())
    R.http, R.load_sites, R.plan_requests, R.estimated_cost = _ORIGINAL_HTTP, load_sites, plan_requests, estimated_cost
    db = R.connect()
    R.artifact(db, "script", Path(__file__).read_text())
    db.commit()
    db.close()
    code = R.main()
    if any(a.startswith("compact-") or a.startswith("pilot-compact-") for a in sys.argv):
        db = R.connect()
        finalize(db)
    return code


if __name__ == "__main__":
    sys.exit(main())
