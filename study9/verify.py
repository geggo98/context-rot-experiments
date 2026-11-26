#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["numpy", "pyarrow", "matplotlib"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Checks of study 9: (1) replay of the metric from the raw responses, (2) analysis twice identical, (3) secret scan of the database.

  verify.py      exit 0 if all checks pass, 1 otherwise. No network, no requests.
"""
import hashlib
import importlib.util
import json
import os
import sqlite3
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
_spec = importlib.util.spec_from_file_location("study1_analyze", HERE.parent / "analyze.py")
A = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(A)
db = sqlite3.connect(HERE / "results/experiment.sqlite")
bad = 0

# 1. replay: logit and top1 from `responses.body` must equal the values from the table `token_logprobs`
checked = differing = 0
for rid, body, gold in db.execute("""SELECT r.response_id, r.body, 'x' FROM responses r JOIN s9_requests q USING(request_key) WHERE r.valid=1 AND q.kind='test'"""):
    content = json.loads(body)["choices"][0]["logprobs"]["content"][0]["top_logprobs"]
    raw = A.measure([(t["token"], t["logprob"]) for t in content if t["logprob"] > -9000], gold)
    table = A.measure([t for t in db.execute("SELECT token, logprob FROM token_logprobs WHERE response_id=? AND position=0 ORDER BY rank", (rid,)) if t[1] > -9000], gold)
    checked += 1
    differing += (raw["top1"], raw["logit"]) != (table["top1"], table["logit"])
print(f"replay: {checked} responses, {differing} differ")
bad += differing > 0 or checked == 0

# 2. analysis twice identical
def run():
    out = subprocess.run([str(HERE / "analyze.py")], capture_output=True, text=True).stdout
    return out, hashlib.sha256((HERE / "results/analysis.json").read_bytes()).hexdigest()
(a, ha), (b, hb) = run(), run()
print(f"analysis twice: stdout {'identical' if a == b else 'DIFFERENT'}, analysis.json {'identical' if ha == hb else 'DIFFERENT'} ({ha[:12]})")
bad += a != b or ha != hb

# 3. secret scan: the OpenAI key must not appear; positive control: the model name must appear (else the dump is empty)
key = Path(os.environ["OPENAI_API_KEY_PATH"]).read_text().strip()
dump = subprocess.run(["sqlite3", str(HERE / "results/experiment.sqlite"), ".dump"], capture_output=True, text=True).stdout.splitlines()
hits, control = sum(key in line for line in dump), sum("gpt-5.6-luna" in line for line in dump)
print(f"secret scan: {hits} hits in {len(dump)} lines, positive control {control} hits")
bad += hits > 0 or control == 0
print("OK" if not bad else "FAILED")
sys.exit(1 if bad else 0)
