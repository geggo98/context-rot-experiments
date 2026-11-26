#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["pyarrow"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Replace the OpenRouter account identifier in stored error bodies by a placeholder.

Origin: four error responses of study 1 (table responses, column body) carry the
account identifier of the OpenRouter account that ran the requests, as the JSON member
"user_id":"user_<id>". The identifier is not needed for any analysis, so it was replaced
before publication. The script holds only the pattern, never the value.

Usage: scrub_user_id.py <experiment.sqlite> <parquet-dir>
It rewrites the database in place (then VACUUM) and rewrites <parquet-dir>/responses.parquet
from the database with the same code as export_parquet() in analyze.py (zstd).
Exit 0 only if no identifier is left and the row counts are unchanged.
"""
import re
import sqlite3
import sys
from pathlib import Path

import pyarrow as pa
import pyarrow.parquet as pq

# matches:  ,"user_id":"user_<alphanumeric>"}   (member may sit at the end of the object)
PATTERN = re.compile(r'("user_id":")user_[A-Za-z0-9]+(")')
REPLACEMENT = r"\1user_REDACTED\2"


def main(db_path, parquet_dir):
    db = sqlite3.connect(db_path)
    before = db.execute("SELECT count(*) FROM responses").fetchone()[0]
    changed = 0
    for response_id, body in db.execute("SELECT response_id, body FROM responses WHERE body LIKE '%\"user_id\"%'").fetchall():
        new_body, n = PATTERN.subn(REPLACEMENT, body)
        if n:
            db.execute("UPDATE responses SET body = ? WHERE response_id = ?", (new_body, response_id))
            changed += 1
    db.commit()
    db.execute("VACUUM")
    after = db.execute("SELECT count(*) FROM responses").fetchone()[0]
    left = [r for r in db.execute("SELECT response_id, body FROM responses WHERE body LIKE '%user_id%'")
            if re.search(r'"user_id":"user_(?!REDACTED")', r[1])]

    cursor = db.execute("SELECT * FROM responses")
    names = [c[0] for c in cursor.description]
    rows = cursor.fetchall()
    columns = {n: [r[i] for r in rows] for i, n in enumerate(names)}
    pq.write_table(pa.table(columns), Path(parquet_dir) / "responses.parquet", compression="zstd")
    db.close()

    print(f"rows {before} -> {after}, bodies changed: {changed}, identifiers left: {len(left)}")
    return 0 if before == after and not left else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv[1], sys.argv[2]))
