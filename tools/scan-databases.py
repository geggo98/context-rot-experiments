#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = []
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Scan the text inside the packed SQLite databases with gitleaks and trufflehog.

Why: both scanners read files, not databases. A key inside a `*.sqlite.gz` is invisible to
them (measured on 26.11.2026 with a planted GitHub token: found in a plain file and in a
`.gz` of text, not in a `.gz` of a SQLite file). This script unpacks every tracked
`*.sqlite.gz`, writes the content of every text column to one text file per table, and runs
both scanners over those files. 193 MB of text take about 15 seconds.

Findings are listed by detector or rule, dump file and line, never with the secret value.
Two known false alarms are suppressed, each for a stated reason:
  - trufflehog detector `Circle` (CircleCI): it fires on a 40-character hash next to the
    Java variable `circle` in the generated study code.
  - gitleaks `generic-api-key` on `password = ` in `study2` artifacts: a generated Java
    variable named `password`, followed in the export by a SHA-256 line.

Before it scans, the script plants a GitHub token (made at run time) in a temporary database
and requires that both scanners report it.

Tools: set TRUFFLEHOG and GITLEAKS to the executables, or have them on PATH.
Exit 0: nothing found. 1: findings. 2: self-test failed. 3: a scanner is missing.
"""
import gzip
import json
import os
import secrets
import shutil
import sqlite3
import string
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
GITLEAKS_CONFIG = ROOT / "tools" / "gitleaks-databases.toml"
TRUFFLEHOG_EXCLUDE = "Circle"


def tool(env_name, program):
    return os.environ.get(env_name) or shutil.which(program)


def dump_text_cells(db_path, out_dir, label):
    """Write every TEXT column of every table to <out_dir>/<label>.<table>.txt, one cell per line group."""
    connection = sqlite3.connect(f"file:{db_path}?immutable=1", uri=True)
    for (table,) in connection.execute("SELECT name FROM sqlite_master WHERE type='table'").fetchall():
        columns = [r[1] for r in connection.execute(f'PRAGMA table_info("{table}")') if "TEXT" in (r[2] or "").upper()]
        if not columns:
            continue
        quoted = ",".join(f'"{c}"' for c in columns)
        with open(out_dir / f"{label}.{table}.txt", "w", encoding="utf-8", errors="replace") as out:
            for row in connection.execute(f'SELECT {quoted} FROM "{table}"'):
                for value in row:
                    if isinstance(value, str):
                        out.write(value + "\n")
    connection.close()


def run_trufflehog(binary, dump_dir):
    result = subprocess.run(
        [binary, "filesystem", str(dump_dir), "--no-verification", "--json",
         "--results=verified,unknown,unverified", f"--exclude-detectors={TRUFFLEHOG_EXCLUDE}"],
        capture_output=True, text=True)
    found = []
    for line in result.stdout.splitlines():
        if line.startswith("{"):
            item = json.loads(line)
            if "DetectorName" in item:
                where = item["SourceMetadata"]["Data"]["Filesystem"]
                found.append(f"trufflehog {item['DetectorName']}: {Path(where['file']).name} line {where.get('line', '?')}")
    return found


def run_gitleaks(binary, dump_dir):
    with tempfile.TemporaryDirectory() as tmp:
        report = Path(tmp) / "report.json"
        subprocess.run([binary, "dir", str(dump_dir), "--no-banner", "--redact", "--config", str(GITLEAKS_CONFIG),
                        "--report-format", "json", "--report-path", str(report)], capture_output=True, text=True)
        items = json.loads(report.read_text()) if report.exists() and report.stat().st_size else []
    return [f"gitleaks {i['RuleID']}: {Path(i['File']).name} line {i['StartLine']}" for i in items]


def self_test(trufflehog, gitleaks):
    token = "ghp_" + "".join(secrets.choice(string.ascii_letters + string.digits) for _ in range(36))
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        db = sqlite3.connect(tmp / "probe.sqlite")
        db.execute("CREATE TABLE t (body TEXT)")
        db.execute("INSERT INTO t VALUES (?)", (f"Authorization: token {token}",))
        db.commit()
        db.close()
        dump = tmp / "dump"
        dump.mkdir()
        dump_text_cells(tmp / "probe.sqlite", dump, "probe")
        return bool(run_trufflehog(trufflehog, dump)), bool(run_gitleaks(gitleaks, dump))


def tracked_databases():
    out = subprocess.run(["git", "-C", str(ROOT), "ls-files", "-z", "*.sqlite.gz"], capture_output=True, check=True).stdout
    return [ROOT / name.decode() for name in out.split(b"\0") if name]


def main():
    trufflehog, gitleaks = tool("TRUFFLEHOG", "trufflehog"), tool("GITLEAKS", "gitleaks")
    if not (trufflehog and gitleaks):
        print("scan-databases: trufflehog or gitleaks not found (set TRUFFLEHOG and GITLEAKS)", file=sys.stderr)
        return 3
    seen_by_truffle, seen_by_leaks = self_test(trufflehog, gitleaks)
    if not (seen_by_truffle and seen_by_leaks):
        print(f"scan-databases: self-test failed (trufflehog saw the planted token: {seen_by_truffle}, "
              f"gitleaks: {seen_by_leaks})", file=sys.stderr)
        return 2
    databases = tracked_databases()
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        dump = tmp / "dump"
        dump.mkdir()
        for gz in databases:
            plain = tmp / "db.sqlite"
            with gzip.open(gz, "rb") as src, open(plain, "wb") as dst:
                shutil.copyfileobj(src, dst)
            dump_text_cells(plain, dump, str(gz.relative_to(ROOT)).replace("/", "__").removesuffix(".sqlite.gz"))
            plain.unlink()
        size = sum(f.stat().st_size for f in dump.iterdir())
        findings = run_trufflehog(trufflehog, dump) + run_gitleaks(gitleaks, dump)
    print(f"scan-databases: {len(databases)} databases, {size / 1e6:.0f} MB of text, {len(findings)} findings (self-test passed)")
    for finding in findings:
        print(f"  {finding}", file=sys.stderr)
    return 1 if findings else 0


if __name__ == "__main__":
    sys.exit(main())
