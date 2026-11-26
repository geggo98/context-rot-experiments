#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = []
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Replay and secret checks on results/experiment.sqlite, offline. Exit 1 on any finding."""
import json
import os
import sqlite3
import sys
import tempfile
from pathlib import Path

DB = Path(__file__).resolve().parent / "results/experiment.sqlite"
db = sqlite3.connect(f"file:{DB}?mode=ro", uri=True)
problems = []

# Replay: token_logprobs must be derivable from the stored response bodies.
stored = {(r[0], r[1], r[2]): (r[3], r[4]) for r in db.execute("SELECT response_id,position,rank,token,logprob FROM token_logprobs")}
rebuilt = {}
for rid, body in db.execute("SELECT response_id, body FROM responses WHERE http_status=200 AND body IS NOT NULL"):
    choices = json.loads(body).get("choices") or [{}]
    for pos, entry in enumerate((choices[0].get("logprobs") or {}).get("content") or []):
        for rank, top in enumerate(entry.get("top_logprobs") or []):
            rebuilt[(rid, pos, rank)] = (top["token"], top["logprob"])
print(f"replay: {len(stored)} gespeichert, {len(rebuilt)} neu aufgebaut")
if not stored or stored != rebuilt:
    problems.append("token_logprobs does not match the raw responses")

# Secret scan: first prove on a planted value that the scan can find something.
def scan(connection, needles):
    hits = []
    for (table,) in connection.execute("SELECT name FROM sqlite_master WHERE type='table'").fetchall():
        cursor = connection.execute(f'SELECT * FROM "{table}"')
        columns = [c[0] for c in cursor.description]
        for row in cursor:
            for name, value in zip(columns, row):
                if isinstance(value, str):
                    hits += [(table, name, label) for label, needle in needles.items() if needle in value]
    return hits

with tempfile.TemporaryDirectory() as tmp:
    planted = "planted-secret-value-1234567890"
    probe = sqlite3.connect(Path(tmp) / "probe.sqlite")
    probe.execute("CREATE TABLE responses (body TEXT)")
    probe.execute("INSERT INTO responses VALUES (?)", (f"Authorization: Bearer {planted}",))
    control = len(scan(probe, {"planted": planted}))
    print(f"Positivkontrolle: {control} Treffer auf den eingepflanzten Wert")
    if control != 1:
        problems.append("secret scan cannot find a planted value")

needles = {"Bearer": "Bearer "}
for label, env in (("openai", "OPENAI_API_KEY_PATH"), ("openrouter", "OPENROUTER_API_KEY_PATH")):
    needles[label] = Path(os.environ[env]).read_text().strip()
hits = scan(db, needles)
rows = sum(db.execute(f'SELECT COUNT(*) FROM "{t}"').fetchone()[0] for (t,) in db.execute("SELECT name FROM sqlite_master WHERE type='table'").fetchall())
print(f"Scan: {rows} Zeilen, {len(hits)} Treffer")
if hits:
    problems.append(f"secret hits: {sorted(set(hits))}")

for problem in problems:
    print("PROBLEM:", problem, file=sys.stderr)
sys.exit(1 if problems else 0)
