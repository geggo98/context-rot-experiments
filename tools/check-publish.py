#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = []
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Last check before a push: look for what generic secret scanners do not know.

Scans every tracked file (`git ls-files`), and the decompressed content of every `*.gz`, for

  1. the exact values of the key files named by environment variables `*_KEY_PATH` and
     `*_TOKEN_PATH` (a scanner cannot know a key it has never seen),
  2. local paths of a user account (`/Users/<name>/`, `/private/tmp/`, `/home/<name>/`),
  3. an OpenRouter account identifier (`"user_id":"user_<id>"`, only the placeholder
     `user_REDACTED` is allowed),
  4. key formats: OpenRouter (`sk-or-v1-<64 hex>`), OpenAI (`sk-...T3BlbkFJ...`),
     `Authorization: Bearer <20+ characters>`.

Origin: on 26.11.2026 a scan found an OpenRouter account identifier in four stored error
responses and absolute paths of the author's account in 21 text files. Neither is a secret in
the format sense, so gitleaks and trufflehog do not report them.
Limit: a key whose value is not in a local key file and whose format is not listed here is not
found. Run gitleaks and trufflehog as well (see devenv.nix).

Before it scans, the script plants each kind of finding in a temporary directory and requires
that the scan finds all of them. Without that control a scan that cannot see anything would
look like a clean result.

Exit 0: nothing found. Exit 1: findings (listed without the secret values). Exit 2: the
self-test failed.
"""
import gzip
import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path

CHUNK = 1 << 24  # 16 MiB per read; patterns are shorter than OVERLAP, so a split cannot hide one
OVERLAP = 512
PATTERNS = {
    "local path": re.compile(rb"/Users/[A-Za-z0-9._-]+/|/private/tmp/|/home/[A-Za-z0-9._-]+/"),
    "openrouter user_id": re.compile(rb'"user_id":"user_(?!REDACTED")[A-Za-z0-9]+"'),
    "openrouter key": re.compile(rb"sk-or-v1-[a-f0-9]{64}"),
    "openai key": re.compile(rb"sk-[A-Za-z0-9_-]{0,40}T3BlbkFJ[A-Za-z0-9_-]{10,}"),
    "bearer token": re.compile(rb"Authorization: Bearer [A-Za-z0-9._~+/=-]{20,}"),
}


def key_file_values():
    """Values of the key files that this machine has. Returns {label: bytes}."""
    values = {}
    for name, path in os.environ.items():
        if not (name.endswith("_KEY_PATH") or name.endswith("_TOKEN_PATH")):
            continue
        try:
            for i, line in enumerate(Path(path).read_bytes().splitlines()):
                line = line.strip()
                if len(line) >= 8:  # shorter values would match by accident
                    values[f"key file from {name}" + (f" line {i + 1}" if i else "")] = line
        except OSError:
            pass
    return values


def scan_stream(stream, needles):
    """Yield the label of every needle found in a binary stream."""
    found, tail = set(), b""
    while True:
        block = stream.read(CHUNK)
        if not block:
            break
        data = tail + block
        for label, needle in needles.items():
            if label in found:
                continue
            hit = needle.search(data) if isinstance(needle, re.Pattern) else (needle in data)
            if hit:
                found.add(label)
        tail = data[-OVERLAP:]
    return found


def scan_file(path, needles):
    opener = gzip.open if path.suffix == ".gz" else open
    try:
        with opener(path, "rb") as stream:
            return scan_stream(stream, needles)
    except (OSError, EOFError) as error:
        return {f"unreadable: {error}"}


def tracked_files(root):
    out = subprocess.run(["git", "-C", str(root), "ls-files", "-z"], capture_output=True, check=True).stdout
    return [root / name.decode() for name in out.split(b"\0") if name]


def scan_all(files, needles):
    findings = []
    for path in files:
        if path.is_file():
            findings += [(path, label) for label in sorted(scan_file(path, needles))]
    return findings


def self_test():
    planted = {
        "plain.txt": b"home: /Users/someone/project\n",
        "uid.txt": b'{"user_id":"user_abc123XYZ"}',
        "orkey.txt": b"sk-or-v1-" + b"0123456789abcdef" * 4,
        "bearer.txt": b"Authorization: Bearer abcdefghijklmnopqrstuvwxyz012345",
    }
    expected = {"local path", "openrouter user_id", "openrouter key", "bearer token"}
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        for name, content in planted.items():
            (tmp / name).write_bytes(content)
        (tmp / "inside.gz").write_bytes(gzip.compress(b"x" * 100 + b"/Users/someone/p/" + b"y" * 100))
        local_needles = {**PATTERNS, "planted key": b"planted-key-value-1234567890"}
        (tmp / "pk.txt").write_bytes(b"token=planted-key-value-1234567890")
        labels = {label for _, label in scan_all(sorted(tmp.iterdir()), local_needles)}
        gz_hit = any(p.name == "inside.gz" for p, _ in scan_all([tmp / "inside.gz"], local_needles))
    missing = (expected | {"planted key"}) - labels
    return (not missing and gz_hit), missing, gz_hit


def main():
    root = Path(__file__).resolve().parent.parent
    needles = {**PATTERNS, **key_file_values()}
    ok, missing, gz_hit = self_test()
    if not ok:
        print(f"self-test failed: not found {sorted(missing)}, inside gzip found: {gz_hit}", file=sys.stderr)
        return 2
    # This file holds the patterns and the self-test values as literals and would report itself.
    files = [f for f in tracked_files(root) if f.resolve() != Path(__file__).resolve()]
    findings = scan_all(files, needles)
    print(f"check-publish: {len(files)} tracked files, {len(needles) - len(PATTERNS)} local key values, "
          f"{len(findings)} findings (self-test passed)")
    for path, label in findings:
        print(f"  {path.relative_to(root)}: {label}", file=sys.stderr)
    return 1 if findings else 0


if __name__ == "__main__":
    sys.exit(main())
