#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = []
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Study 5 runner: GSM-DC-style problems (gsmdc.py) with m=1 and m=15 distractors on Terra and Luna; stage mini adds gpt-4o-mini, a model of the paper, as calibration.

  run.py run --stage pilot|main|mini [--workers 4] [--dry-run]    finished requests are skipped, repeat after any abort
  run.py --status                                             is a run active, how much was spent

Every response is stored raw in results/gsmdc.sqlite; scoring happens offline in analyze.py.
Exit codes: 0 done or nothing to do, 1 errors, 2 budget stop, 75 already running, 130/143 aborted.
"""
import argparse
import concurrent.futures as cf
import fcntl
import hashlib
import importlib.util
import json
import os
import signal
import sqlite3
import subprocess
import sys
import time
from datetime import datetime, timezone
from pathlib import Path

HERE = Path(__file__).resolve().parent


def _load(name, path):
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


R = _load("study1_run", HERE.parent / "run.py")   # http(), load_key(), cost_of(), ROUTES
G = _load("gsmdc", HERE / "gsmdc.py")
R.ROUTES["gpt-6.1-terra"] = dict(api="openai", model="gpt-6.1-terra", price=(1.00, 0.05, 5.00))
# Calibration control with a model of the paper. The price is from memory (0.15 / 0.60 per million) and doubled here for the budget guard, the API reports no cost.
R.ROUTES["gpt-4o-mini"] = dict(api="openai", model="gpt-4o-mini", price=(0.30, 0.15, 1.20))
RESULTS = HERE / "results"
DB, LOCK, STATUS = RESULTS / "gsmdc.sqlite", RESULTS / ".run.lock", RESULTS / ".run.status"
BUDGET_USD = 0.30   # the rest of the 3 USD that the user approved for the token studies, deliberately not from the environment
MODELS = {"terra": "gpt-6.1-terra", "luna": "gpt-5.6-luna", "mini": "gpt-4o-mini"}
FLEX = {"terra": True, "luna": True, "mini": False}   # gpt-4o-mini has no Flex tier and no reasoning_effort
N_ITEMS, M_LEVELS, SEED_BASE, SHOT_BASE = 30, (1, 15), 1000, 42000
MAX_ATTEMPTS = 3
SCHEMA = """
PRAGMA journal_mode=WAL;
CREATE TABLE IF NOT EXISTS responses (
  key TEXT, attempt INTEGER, stage TEXT, model TEXT, item INTEGER, m INTEGER, sent_utc TEXT, latency_ms INTEGER, http_status INTEGER,
  body TEXT, valid INTEGER, invalid_reason TEXT, returned_model TEXT, finish_reason TEXT, prompt_tokens INTEGER, cached_tokens INTEGER,
  completion_tokens INTEGER, reasoning_tokens INTEGER, cost_usd REAL, text TEXT, PRIMARY KEY (key, attempt));
CREATE TABLE IF NOT EXISTS requests (key TEXT PRIMARY KEY, model TEXT, item INTEGER, m INTEGER, prompt_sha256 TEXT, body TEXT);
"""


def now():
    return datetime.now(timezone.utc).isoformat(timespec="milliseconds")


def connect():
    RESULTS.mkdir(exist_ok=True)
    db = sqlite3.connect(DB, timeout=30)
    db.executescript(SCHEMA)
    return db


def spent(db):
    return db.execute("SELECT COALESCE(SUM(cost_usd),0) FROM responses").fetchone()[0]


def plan(models, n_items):
    shots = [G.make_item(SHOT_BASE + i) for i in range(5)]
    out = []
    for i in range(n_items):
        item = G.make_item(SEED_BASE + i)
        for m in M_LEVELS:
            for name in models:
                body = {"model": MODELS[name], "messages": G.messages(item, m, shots), "max_completion_tokens": 1500, "seed": 1000}
                if FLEX[name]:
                    body |= {"reasoning_effort": "none", "service_tier": "flex"}
                text = json.dumps(body, ensure_ascii=False, sort_keys=True)
                key = hashlib.sha256(f"{name}|{i}|{m}|{text}".encode()).hexdigest()
                out.append(dict(key=key, model=name, item=i, m=m, body=text, est=estimate(name, text)))
    return out


def estimate(model, text):
    p_in, _c, p_out = R.ROUTES[MODELS[model]]["price"]
    return (len(text) / 3.3 * p_in + 600 * p_out) / 1e6 / (2 if FLEX[model] else 1)   # flex halves the price; 600 output tokens is a generous guess


def store(db, job, attempt, sent, stage, status, raw, err, latency):
    parsed, valid, reason = None, 0, err
    if raw and status == 200:
        try:
            parsed = json.loads(raw)
        except json.JSONDecodeError:
            reason = "response is not JSON"
    choice = ((parsed or {}).get("choices") or [None])[0]
    usage = (parsed or {}).get("usage") or {}
    reasoning = (usage.get("completion_tokens_details") or {}).get("reasoning_tokens") or 0
    returned = (parsed or {}).get("model")
    text = ((choice or {}).get("message") or {}).get("content")
    requested = MODELS[job["model"]]
    if choice is not None:
        if not text:
            reason = "empty answer"
        elif reasoning:
            reason = f"{reasoning} reasoning tokens"
        elif returned and not (returned == requested or returned.startswith(requested + "-")):
            reason = f"model mismatch: {returned}"
        else:
            valid, reason = 1, None
    cost = R.cost_of(requested, usage, FLEX[job["model"]]) if usage else 0.0
    db.execute("INSERT OR REPLACE INTO responses VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
               (job["key"], attempt, stage, job["model"], job["item"], job["m"], sent, latency, status, raw, valid, reason, returned,
                (choice or {}).get("finish_reason"), usage.get("prompt_tokens"), (usage.get("prompt_tokens_details") or {}).get("cached_tokens"),
                usage.get("completion_tokens"), reasoning, cost, text))
    db.commit()
    return valid, reason


def run_stage(args):
    models, n_items = {"pilot": (("terra",), 2), "main": (("terra", "luna"), N_ITEMS), "mini": (("mini",), N_ITEMS)}[args.stage]
    db = connect()
    jobs = plan(models, n_items)
    for j in jobs:
        db.execute("INSERT OR IGNORE INTO requests VALUES (?,?,?,?,?,?)", (j["key"], j["model"], j["item"], j["m"], hashlib.sha256(j["body"].encode()).hexdigest(), j["body"]))
    db.commit()
    attempts = dict(db.execute("SELECT key, COUNT(*) FROM responses GROUP BY key"))
    done = {k for (k,) in db.execute("SELECT DISTINCT key FROM responses WHERE valid=1")}
    todo = [j for j in jobs if j["key"] not in done and attempts.get(j["key"], 0) < MAX_ATTEMPTS]
    forecast = sum(j["est"] for j in todo)
    print(f"{args.stage}: {len(jobs)} Requests, {len(done & {j['key'] for j in jobs})} fertig, {len(todo)} offen; Prognose {forecast:.3f} USD; bisher {spent(db):.3f} USD; Limit {BUDGET_USD:.2f} USD", file=sys.stderr)
    if args.dry_run:
        return 0
    STATUS.write_text(f"pid={os.getpid()} stage={args.stage} start={now()}\n")
    stop = []
    for sig in (signal.SIGINT, signal.SIGTERM):
        signal.signal(sig, lambda s, _f: stop.append(s))
    key = R.load_key("openai")
    url = R.URLS["openai"]

    def call(job):
        sent = now()
        for backoff in range(5):
            status, _h, raw, err, latency = R.http(url, key, job["body"], timeout=300)
            if status in (429, 500, 502, 503, 504, None) and backoff < 4 and not stop:
                time.sleep(2 ** backoff)
                continue
            break
        return job, sent, status, raw, err, latency

    ok = error = 0
    budget_stop = False
    t0 = last = time.monotonic()
    queue, running, reserved = iter(todo), set(), 0.0
    with cf.ThreadPoolExecutor(args.workers) as pool:
        while True:
            while not stop and not budget_stop and len(running) < args.workers:
                job = next(queue, None)
                if job is None:
                    break
                if spent(db) + reserved + job["est"] > BUDGET_USD:
                    budget_stop = True
                    break
                reserved += job["est"]
                running.add(pool.submit(call, job))
            if not running:
                break
            finished, running = cf.wait(running, return_when=cf.FIRST_COMPLETED)
            for fut in finished:
                job, sent, status, raw, err, latency = fut.result()
                valid, reason = store(db, job, attempts.get(job["key"], 0) + 1, sent, args.stage, status, raw, err, latency)
                reserved -= job["est"]
                ok, error = ok + valid, error + (1 - valid)
                if not valid:
                    print(f"ERROR {job['model']} item={job['item']} m={job['m']} status={status} {reason}", file=sys.stderr)
            if time.monotonic() - last >= 5:
                last, el = time.monotonic(), time.monotonic() - t0
                rate = (ok + error) / el
                print(f"{ok + error}/{len(todo)}  {rate:.1f}/s  ETA {(len(todo) - ok - error) / rate:.0f}s  elapsed {el:.0f}s  spent {spent(db):.4f} USD", file=sys.stderr)
    left = len(todo) - ok - error
    note = " — abgebrochen" if stop else " — Budgetgrenze" if budget_stop else "" if left or error else " — nichts mehr zu tun"
    print(f"{ok} ok, {len(jobs) - len(todo)} skip, {error} error, 0 cleanup, {left} übrig{note}; gesamt {spent(db):.4f} USD", file=sys.stderr)
    return 128 + stop[0] if stop else 2 if budget_stop else 1 if error else 0


def status_report():
    lock = open(LOCK, "a")
    try:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        print("läuft nicht")
    except BlockingIOError:
        line = STATUS.read_text().strip() if STATUS.exists() else "?"
        etime = subprocess.run(["ps", "-o", "etime=", "-p", line.split()[0].removeprefix("pid=")], capture_output=True, text=True).stdout.strip()
        print(f"läuft: {line} seit {etime or '?'}")
    if DB.exists():
        db = sqlite3.connect(DB)
        print(f"ausgegeben: {spent(db):.4f} USD von {BUDGET_USD:.2f} USD")
        for row in db.execute("SELECT model, m, COUNT(*), SUM(valid) FROM responses GROUP BY model, m"):
            print("  model=%s m=%d responses=%d valid=%d" % row)
    return 0


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--status", action="store_true")
    sub = parser.add_subparsers(dest="command")
    r = sub.add_parser("run")
    r.add_argument("--stage", required=True, choices=["pilot", "main", "mini"])
    r.add_argument("--dry-run", action="store_true")
    r.add_argument("--workers", type=int, default=4)
    args = parser.parse_args()
    RESULTS.mkdir(exist_ok=True)
    if args.status:
        return status_report()
    if not args.command:
        parser.error("command required")
    lock = open(LOCK, "a")
    try:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
    except BlockingIOError:
        print("läuft bereits: " + (STATUS.read_text().strip() if STATUS.exists() else "?"), file=sys.stderr)
        return 75
    return run_stage(args)


if __name__ == "__main__":
    sys.exit(main())
