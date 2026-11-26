#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12,<3.13"
# dependencies = ["mlx-lm>=0.28", "huggingface-hub"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Stage 6: Qwen2.5-Coder-7B locally through MLX, with the complete distribution over the vocabulary.

Controls two weaknesses of the API runs:
  raw   the prefix as plain text, no chat wrapper; all sites; top-20 plus full entropy, so no top-5 cut
  chat  the same model with the system prompt of the API runs; variants V0, N4, S1 of the Java scenarios

Resumable like run.py: a site with a stored valid response is skipped. Exit: 0 done, 75 running, 130/143 aborted.
"""
import fcntl
import hashlib
import json
import re
import signal
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import run as R  # noqa: E402

REPO = "mlx-community/Qwen2.5-Coder-7B-4bit"
REVISION = "cab20e400ce53ba487d9403ad7fddc3db793277b"
ROUTES = {"raw": "local-qwen2.5-coder-7b", "chat": "local-qwen2.5-coder-7b-chat"}
TOP_N = 20


def main():
    lock = open(R.LOCK, "a")
    try:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
    except BlockingIOError:
        print("läuft bereits: " + (R.STATUS.read_text().strip() if R.STATUS.exists() else "?"), file=sys.stderr)
        return 75
    stop = []
    for sig in (signal.SIGINT, signal.SIGTERM):
        signal.signal(sig, lambda s, _f: stop.append(s))

    import mlx.core as mx
    import mlx_lm
    from huggingface_hub import snapshot_download

    path = Path(snapshot_download(REPO, revision=REVISION))
    model, tokenizer = mlx_lm.load(str(path))
    db = R.connect()
    weights = hashlib.sha256((path / "model.safetensors").read_bytes()).hexdigest()
    db.execute("INSERT OR REPLACE INTO local_models VALUES (?,?,?,?,?,?,?)",
               (ROUTES["raw"], REPO, REVISION, weights, f"mlx {mx.__version__}, mlx-lm {mlx_lm.__version__}", "4bit", R.now()))
    sites = R.load_sites(db)
    run_id = R.start_run(db, "local")
    script_sha = hashlib.sha256(Path(__file__).read_bytes()).hexdigest()
    R.STATUS.write_text(f"pid={R.os.getpid()} stage=local start={R.now()}\n")

    jobs, seen = [], set()
    for s in sites:
        modes = ["raw"]
        if s["variant"] in ("V0", "N4", "S1") and s["scenario"] in R.JAVA:
            modes.append("chat")
        for mode in modes:
            key = R.sha(f"{ROUTES[mode]}|{REVISION}|{s['prefix']}")
            if key not in seen:
                seen.add(key)
                jobs.append((mode, key, s))
    done = {k for (k,) in db.execute("SELECT DISTINCT request_key FROM responses WHERE valid=1")}
    todo = [j for j in jobs if j[1] not in done]
    ok, skip, error, n, t0, last = 0, len(jobs) - len(todo), 0, 0, time.monotonic(), 0.0
    for mode, key, s in todo:
        if stop:
            break
        n += 1
        # "return " would force a token split that real text never has; indentation at a line start stays.
        prefix = re.sub(r"(?<=\S) $", "", s["prefix"])
        if mode == "raw":
            prompt = prefix
        else:
            messages = [{"role": "system", "content": R.SYSTEM_PROMPT}, {"role": "user", "content": prefix}]
            prompt = tokenizer.apply_chat_template(messages, tokenize=False, add_generation_prompt=True)
        body = json.dumps({"model": REPO, "revision": REVISION, "mode": mode, "prompt": prompt, "top_logprobs": TOP_N, "script_sha256": script_sha}, ensure_ascii=False, sort_keys=True)
        db.execute("INSERT OR IGNORE INTO requests VALUES (?,?,?,?,?,?,?,?,?)", (key, f"local-{mode}", ROUTES[mode], "mlx", s["prompt_sha"], 0, None, body, R.now()))
        sent, started = R.now(), time.monotonic()
        ids = tokenizer.encode(prompt)
        logits = model(mx.array(ids)[None])[0, -1]
        logp = logits - mx.logsumexp(logits)
        order = mx.argsort(-logp)[:TOP_N].tolist()
        entropy = -mx.sum(mx.exp(logp) * logp).item()
        tops = [{"token": tokenizer.decode([i]), "logprob": logp[i].item(), "bytes": None} for i in order]
        raw = json.dumps({"model": REPO, "prompt_tokens": len(ids), "full_entropy": entropy,
                          "choices": [{"logprobs": {"content": [{"token": tops[0]["token"], "logprob": tops[0]["logprob"], "top_logprobs": tops}]}}]}, ensure_ascii=False)
        cur = db.execute(
            "INSERT INTO responses (request_key,run_id,attempt,sent_utc,latency_ms,http_status,body,valid,requested_model,returned_model,prompt_tokens,computed_cost_usd,cost_usd) "
            "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
            (key, run_id, 1, sent, int((time.monotonic() - started) * 1000), 200, raw, 1, REPO, f"{REPO}@{REVISION}", len(ids), 0.0, 0.0))
        R.store_tokens(db, cur.lastrowid, json.loads(raw)["choices"][0])
        db.commit()
        ok += 1
        now = time.monotonic()
        if now - last >= 5 or n == len(todo):
            last, el = now, now - t0
            rate = n / el if el else 0
            print(f"{n}/{len(todo)}  {rate:.1f}/s  ETA {(len(todo) - n) / rate if rate else 0:.0f}s  elapsed {el:.0f}s", file=sys.stderr)
    left = len(todo) - n
    print(f"{ok} ok, {skip} skip, {error} error, 0 cleanup, {left} übrig" + (" — abgebrochen" if stop else " — nichts mehr zu tun" if not left else ""), file=sys.stderr)
    code = 128 + stop[0] if stop else 0
    R.finish_run(db, run_id, ok, skip, error, code)
    return code


if __name__ == "__main__":
    sys.exit(main())
