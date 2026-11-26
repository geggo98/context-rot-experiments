#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = []
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Experiment runner: every request and response goes into results/experiment.sqlite.

  run.py probe                 test which routes return logprobs
  run.py run --stage NAME      run a stage; repeat after any abort, finished requests are skipped
  run.py run --stage NAME --dry-run
  run.py --status              is a run active, since when, how much was spent

Exit codes: 0 done or nothing to do, 1 errors, 2 budget stop, 75 already running, 130/143 aborted.
"""
import argparse
import concurrent.futures as cf
import fcntl
import hashlib
import json
import os
import platform
import random
import signal
import sqlite3
import subprocess
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent
RESULTS = ROOT / "results"
DB = RESULTS / "experiment.sqlite"
LOCK = RESULTS / ".run.lock"
STATUS = RESULTS / ".run.status"
MANIFEST = ROOT / "corpus/manifest.json"

BUDGET_USD = float(os.environ.get("BUDGET_USD", "2.00"))
MAX_ATTEMPTS = 3
TEMPLATE_VERSION = "v1"
SYSTEM_PROMPT = (
    "You are a code completion engine. The user message is a source file that ends at the cursor. "
    "Continue the file exactly at the cursor, starting with the very next character. "
    "Output only the raw continuation. No markdown, no code fences, no explanation, no repetition of existing code."
)

# Route: where to send it and USD per 1M tokens (input, cached input, output), from the price pages of 2026-11-05.
ROUTES = {
    "gpt-6.1-sol": dict(api="openai", model="gpt-6.1-sol", price=(2.00, 0.10, 10.00)),
    "gpt-6-sol": dict(api="openai", model="gpt-6-sol", price=(2.00, 0.20, 10.00)),
    "gpt-6-luna": dict(api="openai", model="gpt-6-luna", price=(0.10, 0.01, 0.50)),
    "gpt-5.6-sol": dict(api="openai", model="gpt-5.6-sol", price=(4.00, 0.40, 20.00)),
    "gpt-5.6-terra": dict(api="openai", model="gpt-5.6-terra", price=(2.00, 0.20, 12.00)),
    "gpt-5.6-luna": dict(api="openai", model="gpt-5.6-luna", price=(0.20, 0.02, 1.20)),
    "gpt-5.4-mini": dict(api="openai", model="gpt-5.4-mini", price=(0.75, 0.075, 4.50)),
    "kimi-k2.6": dict(api="openrouter", model="moonshotai/kimi-k2.6", provider="moonshotai", price=(0.95, 0.95, 4.00)),
    "glm-5.3": dict(api="openrouter", model="z-ai/glm-5.3", provider="fireworks", price=(0.98, 0.98, 3.08)),
    "qwen3.8-27b": dict(api="openrouter", model="qwen/qwen3.8-27b", provider="alibaba", price=(0.42, 0.42, 2.55)),
    "mistral-large-4": dict(api="openrouter", model="mistralai/mistral-large-4-0", provider="mistral", price=(0.70, 0.70, 2.10)),
    "or-gpt-5.6-sol": dict(api="openrouter", model="openai/gpt-5.6-sol", price=(4.00, 0.40, 20.00), require=False),
    "or-gpt-5.6-terra": dict(api="openrouter", model="openai/gpt-5.6-terra", price=(2.00, 0.20, 12.00), require=False),
    "or-gpt-5.6-luna": dict(api="openrouter", model="openai/gpt-5.6-luna", price=(0.20, 0.02, 1.20), require=False),
    "or-gpt-6.1-sol": dict(api="openrouter", model="openai/gpt-6.1-sol", price=(2.00, 0.10, 10.00), require=False),
    "or-gpt-6-luna": dict(api="openrouter", model="openai/gpt-6-luna", price=(0.10, 0.01, 0.50), require=False),
    "or-gpt-5.4-mini": dict(api="openrouter", model="openai/gpt-5.4-mini", price=(0.75, 0.075, 4.50), require=False),
    "or-gpt-5.4-nano": dict(api="openrouter", model="openai/gpt-5.4-nano", price=(0.20, 0.02, 1.25), require=False),
    "or-gpt-5.5": dict(api="openrouter", model="openai/gpt-5.5", price=(5.00, 0.50, 30.00), require=False),
    "or-gpt-4.1": dict(api="openrouter", model="openai/gpt-4.1", price=(2.00, 0.50, 8.00), require=False),
    "or-gpt-5.6-sol-batch": dict(api="openrouter", model="openai/gpt-5.6-sol:batch", price=(2.00, 0.20, 10.00), require=False),
    "deepseek-v4-pro": dict(api="openrouter", model="deepseek/deepseek-v4-pro", provider="novita", price=(1.60, 1.60, 3.20)),
    "qwen3.7-plus": dict(api="openrouter", model="qwen/qwen3.7-plus", provider="alibaba", price=(0.32, 0.32, 1.28)),
    "grok-4.3": dict(api="openrouter", model="x-ai/grok-4.3", price=(1.25, 1.25, 2.50)),
    "muse-spark": dict(api="openrouter", model="meta/muse-spark-open", price=(1.25, 1.25, 4.25)),
    "claude-haiku-4.5": dict(api="openrouter", model="anthropic/claude-haiku-4.5", price=(1.00, 0.10, 5.00), logprobs=False, no_reasoning_field=True),
    "claude-sonnet-4.6": dict(api="openrouter", model="anthropic/claude-sonnet-4.6", price=(3.00, 0.30, 15.00), logprobs=False, no_reasoning_field=True),
    "az-gpt-5.6-sol": dict(api="openrouter", model="openai/gpt-5.6-sol", provider="azure", price=(4.00, 0.40, 20.00), require=False),
    "az-gpt-5.6-terra": dict(api="openrouter", model="openai/gpt-5.6-terra", provider="azure", price=(2.00, 0.20, 12.00), require=False),
    "az-gpt-5.6-luna": dict(api="openrouter", model="openai/gpt-5.6-luna", provider="azure", price=(0.20, 0.02, 1.20), require=False),
    "az-gpt-5.4-mini": dict(api="openrouter", model="openai/gpt-5.4-mini", provider="azure", price=(0.75, 0.075, 4.50), require=False),
    "flex-gpt-5.6-sol": dict(api="openrouter", model="openai/gpt-5.6-sol", provider="openai/flex", price=(2.00, 0.20, 10.00), require=False),
    "claude-haiku-5.5": dict(api="openrouter", model="anthropic/claude-haiku-5.5", price=(0.10, 0.01, 0.50), logprobs=False),
    "claude-sonnet-5.5": dict(api="openrouter", model="anthropic/claude-sonnet-5.5", price=(2.00, 0.10, 10.00), logprobs=False),
}
URLS = {"openai": "https://api.openai.com/v1/chat/completions", "openrouter": "https://openrouter.ai/api/v1/chat/completions"}
KEY_ENV = {"openai": "OPENAI_API_KEY_PATH", "openrouter": "OPENROUTER_API_KEY_PATH"}
KEEP_HEADERS = ("x-request-id", "openai-model", "openai-processing-ms", "x-ratelimit-remaining-requests", "x-ratelimit-remaining-tokens", "x-generation-id")

JAVA = ("order", "transfer", "claim", "loan", "billing", "reservation")
ALL_JAVA_VARIANTS = ("V0", "N1", "N2", "N3", "N4", "C0", "C1", "T1", "T2", "S1", "S2")
PY_SCENARIOS = ("py_cart", "py_ticket")
PY_VARIANTS = ("PY_T", "PY_U", "PY_W")


def full(route, repeats=1, flex=False, scenarios=JAVA + PY_SCENARIOS, **extra):
    return dict(route=route, repeats=repeats, flex=flex, scenarios=scenarios, variants=ALL_JAVA_VARIANTS + PY_VARIANTS, **extra)


STAGES = {
    "pilot": full("az-gpt-5.6-luna", repeats=2, scenarios=("order",)),
    "luna": full("az-gpt-5.6-luna"),
    "luna-noise": dict(full("az-gpt-5.6-luna", repeats=2), site_filter=("V0", "N4", "S1")),
    "sol": full("flex-gpt-5.6-sol"),
    "sol-noise": dict(full("flex-gpt-5.6-sol", repeats=2, scenarios=JAVA), site_filter=("V0", "N4", "S1")),
    "family2-noise": dict(full("qwen3.7-plus", repeats=2, scenarios=JAVA), site_filter=("V0", "N4", "S1")),
    "sol-half": full("az-gpt-5.6-sol", scenarios=JAVA[:3]),
    "family2": full(os.environ.get("FAMILY2_ROUTE", "qwen3.7-plus")),
    # Sampling stages: first word frequencies instead of logprobs. Deterministic site subset, see select_sampling_sites.
    "luna-calibrate": dict(route="az-gpt-5.6-luna", repeats=20, flex=False, scenarios=JAVA, variants=("V0", "N4", "S1"),
                           sampling=True, sampling_sites=2, keep_logprobs=True),
    "haiku": dict(route="claude-haiku-5.5", repeats=20, flex=False, scenarios=JAVA, variants=("V0", "N1", "N4", "T2", "S1"),
                  sampling=True, sampling_sites=4),
    "sonnet": dict(route="claude-sonnet-4.6", repeats=12, flex=False, scenarios=JAVA[:4], variants=("V0", "N4", "S1"),
                   sampling=True, sampling_sites=2),
}

SCHEMA = """
PRAGMA journal_mode=WAL;
CREATE TABLE IF NOT EXISTS artifacts (sha256 TEXT PRIMARY KEY, kind TEXT NOT NULL, text TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS sites (
  prompt_sha256 TEXT PRIMARY KEY, scenario TEXT, variant TEXT, language TEXT, site TEXT, cls TEXT,
  gold TEXT, gold_seen INTEGER, prefix_chars INTEGER, domain_sha256 TEXT, template_version TEXT,
  system_sha256 TEXT, UNIQUE (scenario, variant, site, template_version));
CREATE TABLE IF NOT EXISTS runs (
  run_id INTEGER PRIMARY KEY, stage TEXT, started_utc TEXT, ended_utc TEXT, script_sha256 TEXT, lock_sha256 TEXT,
  corpus_sha256 TEXT, python TEXT, uv TEXT, javac TEXT, platform TEXT, budget_usd REAL, spent_before_usd REAL,
  spent_after_usd REAL, ok INTEGER, skip INTEGER, error INTEGER, exit_code INTEGER);
CREATE TABLE IF NOT EXISTS model_snapshots (
  snapshot_id INTEGER PRIMARY KEY, run_id INTEGER, source TEXT, fetched_utc TEXT, http_status INTEGER, body TEXT);
CREATE TABLE IF NOT EXISTS requests (
  request_key TEXT PRIMARY KEY, stage TEXT, route TEXT, endpoint TEXT, prompt_sha256 TEXT, repeat_index INTEGER,
  seed INTEGER, body TEXT NOT NULL, created_utc TEXT);
CREATE TABLE IF NOT EXISTS responses (
  response_id INTEGER PRIMARY KEY, request_key TEXT NOT NULL REFERENCES requests, run_id INTEGER, attempt INTEGER,
  sent_utc TEXT, latency_ms INTEGER, http_status INTEGER, headers TEXT, body TEXT, error TEXT, valid INTEGER,
  invalid_reason TEXT, requested_model TEXT, returned_model TEXT, system_fingerprint TEXT, provider TEXT, service_tier TEXT,
  prompt_tokens INTEGER, cached_tokens INTEGER, completion_tokens INTEGER, reasoning_tokens INTEGER,
  computed_cost_usd REAL, reported_cost_usd REAL, cost_usd REAL);
CREATE INDEX IF NOT EXISTS responses_key ON responses(request_key);
CREATE TABLE IF NOT EXISTS token_logprobs (
  response_id INTEGER, position INTEGER, rank INTEGER, token TEXT, bytes TEXT, logprob REAL, chosen INTEGER,
  PRIMARY KEY (response_id, position, rank));
CREATE TABLE IF NOT EXISTS samples (response_id INTEGER PRIMARY KEY, text TEXT, first_word TEXT);
CREATE TABLE IF NOT EXISTS local_models (
  name TEXT PRIMARY KEY, hf_repo TEXT, hf_commit TEXT, weights_sha256 TEXT, mlx_version TEXT, quantization TEXT, recorded_utc TEXT);
"""


def now():
    return datetime.now(timezone.utc).isoformat(timespec="milliseconds")


def sha(text):
    return hashlib.sha256(text.encode()).hexdigest()


def tool_version(*cmd):
    try:
        r = subprocess.run(cmd, capture_output=True, text=True, timeout=20)
        return (r.stdout or r.stderr).strip().splitlines()[0]
    except (OSError, IndexError, subprocess.SubprocessError):
        return None


def connect():
    RESULTS.mkdir(exist_ok=True)
    db = sqlite3.connect(DB, timeout=30)
    db.executescript(SCHEMA)
    return db


def spent(db):
    return db.execute("SELECT COALESCE(SUM(cost_usd),0) FROM responses").fetchone()[0]


def artifact(db, kind, text):
    digest = sha(text)
    db.execute("INSERT OR IGNORE INTO artifacts VALUES (?,?,?)", (digest, kind, text))
    return digest


def load_key(api):
    path = os.environ.get(KEY_ENV[api])
    if not path:
        sys.exit(f"{KEY_ENV[api]} is not set")
    return Path(path).read_text().strip()


def http(url, key, body=None, timeout=300):
    data = None if body is None else body.encode()
    req = urllib.request.Request(url, data=data, headers={"Authorization": f"Bearer {key}", "Content-Type": "application/json"})
    started = time.monotonic()
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            return r.status, dict(r.headers), r.read().decode(), None, int((time.monotonic() - started) * 1000)
    except urllib.error.HTTPError as e:
        return e.code, dict(e.headers), e.read().decode(errors="replace"), f"HTTP {e.code}", int((time.monotonic() - started) * 1000)
    except (urllib.error.URLError, TimeoutError, OSError) as e:
        return None, {}, None, f"{type(e).__name__}: {e}", int((time.monotonic() - started) * 1000)


def snapshot_models(db, run_id, routes):
    sources = {}
    if any(ROUTES[r]["api"] == "openai" for r in routes):
        sources["openai:/v1/models"] = ("https://api.openai.com/v1/models", load_key("openai"))
    if any(ROUTES[r]["api"] == "openrouter" for r in routes):
        sources["openrouter:/models"] = ("https://openrouter.ai/api/v1/models", load_key("openrouter"))
        for r in routes:
            if ROUTES[r]["api"] == "openrouter":
                sources[f"openrouter:{ROUTES[r]['model']}/endpoints"] = (f"https://openrouter.ai/api/v1/models/{ROUTES[r]['model']}/endpoints", load_key("openrouter"))
    for source, (url, key) in sources.items():
        status, _h, body, err, _l = http(url, key, timeout=60)
        db.execute("INSERT INTO model_snapshots (run_id,source,fetched_utc,http_status,body) VALUES (?,?,?,?,?)",
                   (run_id, source, now(), status, body if body is not None else err))
    db.commit()


def start_run(db, stage):
    script = Path(__file__).read_bytes()
    lock_file = ROOT / "run.py.lock"
    corpus = MANIFEST.read_bytes() if MANIFEST.exists() else b""
    cur = db.execute(
        "INSERT INTO runs (stage,started_utc,script_sha256,lock_sha256,corpus_sha256,python,uv,javac,platform,budget_usd,spent_before_usd) "
        "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
        (stage, now(), hashlib.sha256(script).hexdigest(),
         hashlib.sha256(lock_file.read_bytes()).hexdigest() if lock_file.exists() else None,
         hashlib.sha256(corpus).hexdigest(), sys.version.split()[0], tool_version("uv", "--version"),
         tool_version("javac", "-version"), platform.platform(), BUDGET_USD, spent(db)))
    db.commit()
    return cur.lastrowid


def finish_run(db, run_id, ok, skip, error, code):
    db.execute("UPDATE runs SET ended_utc=?, spent_after_usd=?, ok=?, skip=?, error=?, exit_code=? WHERE run_id=?",
               (now(), spent(db), ok, skip, error, code, run_id))
    db.commit()


def build_body(route, user_text, seed, flex=False, want_logprobs=True, max_tokens=4, reasoning=True, messages=None):
    r = ROUTES[route]
    body = {"model": r["model"],
            "messages": messages or [{"role": "system", "content": SYSTEM_PROMPT}, {"role": "user", "content": user_text}]}
    if r["api"] == "openai":
        body["max_completion_tokens"] = max_tokens
        body["seed"] = seed
        if reasoning:
            body["reasoning_effort"] = "none"
        if flex:
            body["service_tier"] = "flex"
    else:
        body["max_tokens"] = max_tokens
        body["usage"] = {"include": True}
        if reasoning and not r.get("no_reasoning_field"):
            body["reasoning"] = {"enabled": False}
        provider = {"require_parameters": want_logprobs and r.get("require", True)}
        if r.get("provider"):
            provider |= {"only": [r["provider"]], "allow_fallbacks": False}
        body["provider"] = provider
    if want_logprobs and r.get("logprobs", True):
        body["logprobs"] = True
        body["top_logprobs"] = 5
    return body


def cost_of(route, usage, flex):
    p_in, p_cached, p_out = ROUTES[route]["price"]
    prompt = usage.get("prompt_tokens") or 0
    cached = (usage.get("prompt_tokens_details") or {}).get("cached_tokens") or 0
    out = usage.get("completion_tokens") or 0
    cost = ((prompt - cached) * p_in + cached * p_cached + out * p_out) / 1e6
    return cost / 2 if flex else cost


def first_word(text):
    stripped = (text or "").strip()
    if not stripped:
        return ""
    word = ""
    for ch in stripped:
        if ch.isalnum() or ch == "_":
            word += ch
        else:
            break
    return word or stripped[0]


def store_response(db, run_id, key, route, attempt, sent, status, headers, raw, err, latency, want_logprobs, flex):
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
    requested = ROUTES[route]["model"]
    if parsed and not choice:
        reason = f"no choices: {raw[:200]}"
    elif choice:
        content = (choice.get("logprobs") or {}).get("content")
        text = (choice.get("message") or {}).get("content")
        if want_logprobs and not content:
            reason = "logprobs missing"
        elif want_logprobs and not any(t["logprob"] > -9000 for t in content[0].get("top_logprobs") or []):
            reason = "no real alternative (placeholders like -9999 do not count)"
        elif not want_logprobs and not text:
            reason = "empty text"
        elif reasoning:
            reason = f"{reasoning} reasoning tokens"
        elif returned and not (returned == requested or returned.startswith(requested + "-") or requested.endswith(returned)):
            reason = f"model mismatch: {returned}"
        else:
            valid, reason = 1, None
    computed = cost_of(route, usage, flex) if usage else 0.0
    reported = usage.get("cost") if isinstance(usage.get("cost"), (int, float)) else None
    keep = {k.lower(): v for k, v in headers.items() if k.lower() in KEEP_HEADERS}
    cur = db.execute(
        "INSERT INTO responses (request_key,run_id,attempt,sent_utc,latency_ms,http_status,headers,body,error,valid,invalid_reason,"
        "requested_model,returned_model,system_fingerprint,provider,service_tier,prompt_tokens,cached_tokens,completion_tokens,"
        "reasoning_tokens,computed_cost_usd,reported_cost_usd,cost_usd) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
        (key, run_id, attempt, sent, latency, status, json.dumps(keep), raw, err, valid, reason, requested, returned,
         (parsed or {}).get("system_fingerprint"), (parsed or {}).get("provider"), (parsed or {}).get("service_tier"),
         usage.get("prompt_tokens"), (usage.get("prompt_tokens_details") or {}).get("cached_tokens"), usage.get("completion_tokens"),
         reasoning, computed, reported, reported if reported is not None else computed))
    response_id = cur.lastrowid
    if choice:
        store_tokens(db, response_id, choice)
    return valid, reason


def store_tokens(db, response_id, choice):
    for position, entry in enumerate((choice.get("logprobs") or {}).get("content") or []):
        tops = entry.get("top_logprobs") or []
        for rank, top in enumerate(tops):
            db.execute("INSERT OR REPLACE INTO token_logprobs VALUES (?,?,?,?,?,?,?)",
                       (response_id, position, rank, top["token"], json.dumps(top.get("bytes")), top["logprob"], int(top["token"] == entry["token"])))
    text = (choice.get("message") or {}).get("content")
    if text is not None:
        db.execute("INSERT OR REPLACE INTO samples VALUES (?,?,?)", (response_id, text, first_word(text)))


# --- probe -----------------------------------------------------------------------------------------------------------

PROBE_CODE = "record Money(java.math.BigDecimal amount) {\n    Money plus(Money other) {\n        return new "


def probe(args):
    db = connect()
    run_id = start_run(db, "probe")
    routes = args.routes or list(ROUTES)
    snapshot_models(db, run_id, routes)
    limit = float(os.environ.get("PROBE_LIMIT_USD", "0.05"))
    rows = []
    cases = [(r, {}) for r in routes]
    cases += [("gpt-5.6-luna", {"flex": True}), ("gpt-5.6-sol", {"flex": True}), ("gpt-6.1-sol", {"reasoning": False}), ("gpt-6-luna", {"reasoning": False}),
              ("or-gpt-6.1-sol", {"reasoning": False}), ("or-gpt-6-luna", {"reasoning": False})]
    for route, opts in cases:
        if route not in routes:
            continue
        if spent(db) > limit:
            print(f"stop: probe limit {limit} reached", file=sys.stderr)
            break
        r = ROUTES[route]
        want = r.get("logprobs", True)
        body = build_body(route, PROBE_CODE, 1, flex=opts.get("flex", False), want_logprobs=want, max_tokens=6, reasoning=opts.get("reasoning", True))
        text = json.dumps(body, ensure_ascii=False, sort_keys=True)
        key = sha(f"probe|{route}|{text}|run{run_id}")
        db.execute("INSERT OR IGNORE INTO requests VALUES (?,?,?,?,?,?,?,?,?)", (key, "probe", route, URLS[r["api"]], None, 0, 1, text, now()))
        sent = now()
        status, headers, raw, err, latency = http(URLS[r["api"]], load_key(r["api"]), text, timeout=120)
        valid, reason = store_response(db, run_id, key, route, 1, sent, status, headers, raw, err, latency, want, opts.get("flex", False))
        db.commit()
        rid, model, fp, prov, tier, cost, sample = db.execute(
            "SELECT r.response_id,returned_model,system_fingerprint,provider,service_tier,cost_usd,s.text FROM responses r "
            "LEFT JOIN samples s USING(response_id) WHERE request_key=? ORDER BY response_id DESC", (key,)).fetchone()
        tops = db.execute("SELECT token,round(logprob,3) FROM token_logprobs WHERE response_id=? AND position=0 ORDER BY rank", (rid,)).fetchall()
        rows.append((route, opts, status, valid, reason, model, fp, prov, tier, cost, sample, tops, raw if status != 200 else None))
        print(f"{route} {opts or ''} status={status} valid={valid} reason={reason} model={model} fp={fp} provider={prov} tier={tier} "
              f"cost={cost:.6f} text={sample!r} top={tops}" + (f" body={raw[:300]}" if status != 200 and raw else ""))
    finish_run(db, run_id, sum(r[3] for r in rows), 0, sum(1 - r[3] for r in rows), 0)
    print(f"spent total: {spent(db):.4f} USD", file=sys.stderr)
    return 0


# --- stage runs ------------------------------------------------------------------------------------------------------


def load_sites(db):
    manifest = json.loads(MANIFEST.read_text())
    system_sha = artifact(db, "system_prompt", SYSTEM_PROMPT)
    sites = []
    for entry in manifest:
        artifact(db, "domain_source", entry["domain"])
        for s in entry["sites"]:
            prompt_sha = artifact(db, "prompt_prefix", s["prefix"])
            db.execute("INSERT OR IGNORE INTO sites VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                       (prompt_sha + ":" + entry["scenario"] + ":" + entry["variant"] + ":" + s["site"], entry["scenario"], entry["variant"], entry["language"], s["site"], s["cls"], s["gold"],
                        int(s["gold_seen"]), len(s["prefix"]), entry["domain_sha256"], TEMPLATE_VERSION, system_sha))
            sites.append({**s, "scenario": entry["scenario"], "variant": entry["variant"], "prompt_sha": prompt_sha})
    db.commit()
    return sites


def select_sampling_sites(sites, stage):
    """Deterministic: for each scenario take the n semantic site ids with the smallest hash."""
    chosen = set()
    for scenario in stage["scenarios"]:
        ids = sorted({s["site"] for s in sites if s["scenario"] == scenario and s["cls"] != "syntax"}, key=lambda i: sha(f"{scenario}:{i}"))
        chosen |= {(scenario, i) for i in ids[:stage["sampling_sites"]]}
    return chosen


def plan_requests(db, sites, name):
    stage = STAGES[name]
    route = stage["route"]
    sampling = stage.get("sampling", False)
    chosen = select_sampling_sites(sites, stage) if sampling else None
    want = ROUTES[route].get("logprobs", True) and (not sampling or stage.get("keep_logprobs", False))
    out = {}
    for s in sites:
        if s["scenario"] not in stage["scenarios"] or s["variant"] not in stage["variants"]:
            continue
        if chosen is not None and (s["scenario"], s["site"]) not in chosen:
            continue
        for repeat in range(stage["repeats"]):
            if stage.get("site_filter") and repeat == 0:
                continue
            if stage.get("site_filter") and s["variant"] not in stage["site_filter"]:
                continue
            seed = 1000 + repeat
            body = build_body(route, s["prefix"], seed, flex=stage["flex"], want_logprobs=want, max_tokens=8 if sampling else 4)
            text = json.dumps(body, ensure_ascii=False, sort_keys=True)
            key = sha(f"{route}|{repeat}|{'flex' if stage['flex'] else 'std'}|" + json.dumps({k: v for k, v in body.items() if k != "service_tier"}, ensure_ascii=False, sort_keys=True))
            # Variants can share a prefix up to their first difference; such a prompt is sent only once.
            out[key] = dict(key=key, route=route, body=text, prompt_sha=s["prompt_sha"], repeat=repeat, seed=seed, want=want, flex=stage["flex"], chars=len(s["prefix"]) + len(SYSTEM_PROMPT))
    return list(out.values())


def estimated_cost(item):
    p_in, _c, p_out = ROUTES[item["route"]]["price"]
    tokens_in, tokens_out = item["chars"] / 3.2 + 12, 8
    cost = (tokens_in * p_in + tokens_out * p_out) / 1e6
    return cost / 2 if item["flex"] else cost


def run_stage(args):
    name = args.stage
    db = connect()
    sites = load_sites(db)
    items = plan_requests(db, sites, name)
    if not items:
        print(f"keine Requests für Stufe {name}: Korpus prüfen", file=sys.stderr)
        return 1
    attempts = dict(db.execute("SELECT request_key, COUNT(*) FROM responses GROUP BY request_key"))
    done = {k for (k,) in db.execute("SELECT DISTINCT request_key FROM responses WHERE valid=1")}
    todo = [i for i in items if i["key"] not in done and attempts.get(i["key"], 0) < MAX_ATTEMPTS]
    given_up = [i for i in items if i["key"] not in done and attempts.get(i["key"], 0) >= MAX_ATTEMPTS]
    forecast = sum(estimated_cost(i) for i in todo)
    if args.dry_run:
        print(f"{name}: {len(items)} Requests, {len(items) - len(todo) - len(given_up)} fertig, {len(given_up)} aufgegeben, {len(todo)} offen; "
              f"Prognose {forecast:.3f} USD; bisher {spent(db):.3f} USD; Limit {BUDGET_USD:.2f} USD")
        return 0

    STATUS.write_text(f"pid={os.getpid()} stage={name} start={now()}\n")
    run_id = start_run(db, name)
    snapshot_models(db, run_id, [STAGES[name]["route"]])

    stop = []
    for sig in (signal.SIGINT, signal.SIGTERM):
        signal.signal(sig, lambda s, _f: stop.append(s))

    route = STAGES[name]["route"]
    api = ROUTES[route]["api"]
    key = load_key(api)
    url = URLS[api]
    ok, error, budget_stop = 0, 0, False
    skip = len(items) - len(todo)
    n_total, n_seen, t0, last = len(todo), 0, time.monotonic(), 0.0

    def call(item, attempt):
        sent = now()
        for backoff in range(5):
            status, headers, raw, err, latency = http(url, key, item["body"], timeout=args.timeout)
            if status in (429, 500, 502, 503, 504, None) and backoff < 4 and not stop:
                time.sleep((2 ** backoff) + random.random())
                continue
            break
        return item, attempt, sent, status, headers, raw, err, latency

    queue = iter(todo)
    with cf.ThreadPoolExecutor(args.workers) as pool:
        running = set()
        reserved = 0.0
        while True:
            while not stop and not budget_stop and len(running) < args.workers:
                item = next(queue, None)
                if item is None:
                    break
                cost = estimated_cost(item)
                if spent(db) + reserved + cost > BUDGET_USD:
                    budget_stop = True
                    break
                db.execute("INSERT OR IGNORE INTO requests VALUES (?,?,?,?,?,?,?,?,?)",
                           (item["key"], name, item["route"], url, item["prompt_sha"], item["repeat"], item["seed"], item["body"], now()))
                reserved += cost
                running.add(pool.submit(call, item, attempts.get(item["key"], 0) + 1))
            if not running:
                break
            finished, running = cf.wait(running, return_when=cf.FIRST_COMPLETED)
            for job in finished:
                item, attempt, sent, status, headers, raw, err, latency = job.result()
                valid, reason = store_response(db, run_id, item["key"], item["route"], attempt, sent, status, headers, raw, err, latency, item["want"], item["flex"])
                db.commit()
                reserved -= estimated_cost(item)
                n_seen += 1
                ok, error = ok + valid, error + (1 - valid)
                if not valid:
                    print(f"ERROR {item['key'][:10]} attempt={attempt} status={status} {reason}", file=sys.stderr)
            t = time.monotonic()
            if t - last >= 5 or n_seen == n_total:
                last, el = t, t - t0
                rate = n_seen / el if el else 0
                eta = f"{(n_total - n_seen) / rate:.0f}s" if rate else "?"
                print(f"{n_seen}/{n_total}  {rate:.1f}/s  ETA {eta}  elapsed {el:.0f}s  spent {spent(db):.4f} USD", file=sys.stderr)

    left = n_total - n_seen
    note = " — abgebrochen" if stop else " — Budgetgrenze" if budget_stop else "" if left or error else " — nichts mehr zu tun"
    print(f"{ok} ok, {skip} skip, {error} error, 0 cleanup, {left} übrig{note}; gesamt {spent(db):.4f} USD", file=sys.stderr)
    code = 128 + stop[0] if stop else 2 if budget_stop else 1 if error else 0
    finish_run(db, run_id, ok, skip, error, code)
    return code


def status_report():
    lock = open(LOCK, "a")
    try:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        print("läuft nicht")
    except BlockingIOError:
        line = STATUS.read_text().strip() if STATUS.exists() else "?"
        pid = line.split()[0].removeprefix("pid=")
        etime = subprocess.run(["ps", "-o", "etime=", "-p", pid], capture_output=True, text=True).stdout.strip()
        print(f"läuft: {line} seit {etime or '?'}")
    if DB.exists():
        db = sqlite3.connect(DB)
        print(f"ausgegeben: {spent(db):.4f} USD von {BUDGET_USD:.2f} USD")
        for row in db.execute("SELECT stage, COUNT(DISTINCT q.request_key), SUM(valid), SUM(valid=0), ROUND(SUM(cost_usd),4) FROM responses r JOIN requests q USING(request_key) GROUP BY stage"):
            print("  stage=%s requests=%d valid=%d invalid=%d cost=%s" % row)
    return 0


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--status", action="store_true")
    sub = parser.add_subparsers(dest="command")
    p = sub.add_parser("probe")
    p.add_argument("routes", nargs="*")
    r = sub.add_parser("run")
    r.add_argument("--stage", required=True, choices=sorted(STAGES))
    r.add_argument("--dry-run", action="store_true")
    r.add_argument("--workers", type=int, default=8)
    r.add_argument("--timeout", type=int, default=300)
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
    return probe(args) if args.command == "probe" else run_stage(args)


if __name__ == "__main__":
    sys.exit(main())
