#!/usr/bin/env python3
"""Check viz/commented/<scenario>.java and .json against S0 of the frozen corpus.

  check_commented.py [scenario ...]      default: every scenario in corpus/manifest.json

The commented file may only ADD comment lines: removing every line whose stripped text starts with
//, /*, * or */ must give the S0 domain byte for byte. The JSON needs a non-empty "summary".
Exit 0 all ok, 1 problems.
"""
import json
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
# matches comment-only lines: "    // text", "/** Doc", " * more", " */"
COMMENT_LINE = re.compile(r"^\s*(//|/\*|\*/|\*)")


def strip_comments(text):
    return "".join(line for line in text.splitlines(keepends=True) if not COMMENT_LINE.match(line))


def s0_domains():
    manifest = json.loads((HERE.parent / "corpus/manifest.json").read_text())
    return {e["scenario"]: e["domain"] for e in manifest if e["variant"] == "S0"}


def check(scenario, domain):
    problems = []
    java, meta = HERE / f"commented/{scenario}.java", HERE / f"commented/{scenario}.json"
    if not java.exists():
        return [f"{java} fehlt"]
    text = java.read_text()
    stripped = strip_comments(text)
    if stripped != domain:
        a, b = stripped.splitlines(), domain.splitlines()
        line = next((i for i, (x, y) in enumerate(zip(a, b)) if x != y), min(len(a), len(b)))
        problems.append(f"{scenario}: ohne Kommentarzeilen nicht gleich S0, erste Abweichung in Codezeile {line + 1}:\n"
                        f"  kommentiert: {a[line] if line < len(a) else '<Ende>'!r}\n  S0:          {b[line] if line < len(b) else '<Ende>'!r}")
    comments = sum(1 for line in text.splitlines() if COMMENT_LINE.match(line))
    if comments < 10:
        problems.append(f"{scenario}: nur {comments} Kommentarzeilen")
    if not meta.exists():
        problems.append(f"{meta} fehlt")
    else:
        summary = json.loads(meta.read_text()).get("summary", "")
        if not summary.strip():
            problems.append(f"{scenario}: summary leer")
    return problems or [f"OK {scenario}: {comments} Kommentarzeilen"]


def main():
    domains = s0_domains()
    names = sys.argv[1:] or sorted(domains)
    failed = False
    for name in names:
        for line in check(name, domains[name]) if name in domains else [f"unbekannt: {name}"]:
            failed |= not line.startswith("OK")
            print(line)
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
