#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["tiktoken"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Build the corpus of study 4: free filler texts in nested sizes, plus the measuring sites of study 3.

  build_corpus.py            download (once), clean, cut, write corpus/*.json and corpus/fillers/*.txt
  build_corpus.py --check    only verify an existing corpus, write nothing

Fillers (see corpus/fillers/SOURCES.md): prose = Moby Dick, math = Calculus Made Easy (LaTeX), code = Apache Commons Lang 3,
foreign = clean S0 files (study 3) and V0 files (study 1) of the other domains. Every size is the beginning of the next bigger one, cut at a
paragraph or line boundary. Sizes count tokens of o200k_base; the real count comes from the API.
Exit: 0 ok, 1 problems (nothing is written).
"""
import hashlib
import io
import json
import re
import sys
import tarfile
import urllib.request
from pathlib import Path

import tiktoken

HERE = Path(__file__).resolve().parent
STUDY3 = HERE.parent / "study3"
CORPUS = HERE / "corpus"
RAW, FILLERS = CORPUS / "fillers/raw", CORPUS / "fillers"
CHECK = "--check" in sys.argv

SIZES = {"prose": (1000, 4000, 16000, 64000, 128000), "math": (1000, 4000, 16000, 64000, 128000),
         "code": (1000, 4000, 16000, 64000, 128000), "foreign": (1000, 4000, 7000)}
TARGET_SCENARIOS = ("warehouse", "expense")   # measured, never used as foreign filler
TARGET_VARIANTS = ("D0", "D4")
STUDY3_SHA = "22974bb9143761cc47e00b2746e249bbb3dd5718cfbb3f03f17048bb72cb8c5f"

# The Gutenberg site was down for maintenance on 2026-11-20; pglaf.org is the mirror that PG itself lists.
SOURCES = {
    "moby": "https://gutenberg.pglaf.org/2/7/0/2701/2701-0.txt",
    "calculus": "https://gutenberg.pglaf.org/3/3/2/8/33283/33283-t/33283-t.tex",
    "lang3": "https://codeload.github.com/apache/commons-lang/tar.gz/refs/tags/rel/commons-lang-3.17.0",
}
ENC = tiktoken.get_encoding("o200k_base")


def sha(data):
    return hashlib.sha256(data if isinstance(data, bytes) else data.encode()).hexdigest()


def fetch(name):
    path = RAW / name
    if not path.exists():
        if CHECK:
            sys.exit(f"missing {path}")
        RAW.mkdir(parents=True, exist_ok=True)
        req = urllib.request.Request(SOURCES[name.split(".")[0]], headers={"User-Agent": "token-confidence-study/4 (public-domain text download)"})
        with urllib.request.urlopen(req, timeout=120) as r:
            path.write_bytes(r.read())
    return path.read_bytes()


def prose():
    text = fetch("moby.txt").decode("utf-8-sig").replace("\r\n", "\n")
    start = re.search(r"\*\*\* START OF (THE|THIS) PROJECT GUTENBERG EBOOK.*?\*\*\*\n", text)
    end = re.search(r"\*\*\* END OF (THE|THIS) PROJECT GUTENBERG EBOOK", text)
    body = text[start.end():end.start()].strip("\n")
    return re.split(r"\n{2,}", body), "\n\n"


def math():
    text = fetch("calculus.tex").decode("utf-8").replace("\r\n", "\n")
    start = text.index("\\documentclass")
    end = re.search(r"^\*\*\* END OF THE PROJECT GUTENBERG EBOOK.*$", text, re.M).start()
    body = text[start:end]
    body = re.sub(r"^\*\*\* START OF THE PROJECT GUTENBERG EBOOK.*\n", "", body, flags=re.M)
    return re.split(r"\n{2,}", body.strip("\n")), "\n\n"


def code():
    archive = tarfile.open(fileobj=io.BytesIO(fetch("lang3.tar.gz")))
    files = sorted((m for m in archive.getmembers() if m.isfile() and "/src/main/java/org/apache/commons/lang3/" in m.name
                    and m.name.endswith(".java") and m.name.count("/") == 8), key=lambda m: m.name)
    text = "\n\n".join(archive.extractfile(m).read().decode("utf-8").replace("\r\n", "\n").strip("\n") for m in files)
    return text.split("\n"), "\n"


def foreign():
    """Clean S0 files of other domains (study 3, harness removed) and the V0 files of study 1. The measured domains are left out."""
    parts = []
    for path in sorted((STUDY3 / "corpus/src").glob("*/S0.java")):
        if path.parent.name in TARGET_SCENARIOS:
            continue
        parts.append(path.read_text().split("//---HARNESS---")[0].strip("\n"))
    study1 = json.loads((HERE.parent / "corpus/manifest.json").read_text())   # V0 files of study 1: clean, no harness inside
    parts += [e["domain"].strip("\n") for e in study1 if e["variant"] == "V0" and e["language"] == "java"]
    return "\n\n".join(parts).split("\n"), "\n"


KINDS = {"prose": prose, "math": math, "code": code, "foreign": foreign}


def cut(units, joiner, sizes):
    """Largest prefix of units whose token sum stays within each size. Returns {size: text}, counted with the real encoder."""
    cumulative, total = [], 0
    for u in units:
        total += len(ENC.encode_ordinary(u + joiner))
        cumulative.append(total)
    out = {}
    for size in sizes:
        k = max((i + 1 for i, c in enumerate(cumulative) if c <= size), default=0)
        if k == 0 or cumulative[-1] < size:
            raise SystemExit(f"source too short for {size}: only {cumulative[-1]} tokens")
        out[size] = joiner.join(units[:k])
    return out


def main():
    manifest3 = (STUDY3 / "corpus/manifest.json")
    if sha(manifest3.read_bytes()) != STUDY3_SHA:
        sys.exit("study 3 manifest changed: expected " + STUDY3_SHA)
    conditions, table = {}, []
    texts = {}
    for kind, make in KINDS.items():
        units, joiner = make()
        for size, text in cut(units, joiner, SIZES[kind]).items():
            if "````" in text:
                sys.exit(f"{kind}-{size} contains the fence ````")
            name = f"{kind}-{size // 1000}k"
            tokens = len(ENC.encode_ordinary(text))
            texts[name] = text
            conditions[name] = dict(kind=kind, size=size, tokens=tokens, chars=len(text), sha256=sha(text), file=f"fillers/{name}.txt")
            table.append((kind, size, tokens, len(text)))
    for kind in KINDS:   # nested: every size is the beginning of the next one
        names = sorted((n for n in texts if n.startswith(kind + "-")), key=lambda n: conditions[n]["size"])
        for small, big in zip(names, names[1:]):
            if not texts[big].startswith(texts[small]):
                sys.exit(f"{small} is not the beginning of {big}")
    sites = []
    for e in json.loads(manifest3.read_text()):
        if e["scenario"] in TARGET_SCENARIOS and e["variant"] in TARGET_VARIANTS:
            sites.append({k: e[k] for k in ("scenario", "variant", "language", "domain_sha256")} | {"sites": e["sites"]})
    if len(sites) != len(TARGET_SCENARIOS) * len(TARGET_VARIANTS) or any(len(s["sites"]) != 10 for s in sites):
        sys.exit("expected 4 entries with 10 sites")
    if CHECK:
        for name, c in conditions.items():
            if json.loads((CORPUS / "conditions.json").read_text())[name]["sha256"] != c["sha256"]:
                sys.exit(f"{name}: differs from the written corpus")
        print("OK (check)")
        return 0
    FILLERS.mkdir(parents=True, exist_ok=True)
    for name, text in texts.items():
        (FILLERS / f"{name}.txt").write_text(text)
    (CORPUS / "conditions.json").write_text(json.dumps(conditions, indent=1, sort_keys=True) + "\n")
    (CORPUS / "manifest.json").write_text(json.dumps(sites, indent=1) + "\n")
    print(f"{'kind':8} {'target':>7} {'tokens':>8} {'chars':>8}")
    for kind, size, tokens, chars in table:
        print(f"{kind:8} {size:>7} {tokens:>8} {chars:>8}")
    print(f"sites: {sum(len(s['sites']) for s in sites)} in {len(sites)} entries; manifest sha256 {sha((CORPUS / 'manifest.json').read_text())[:12]}")
    print("OK")
    return 0


if __name__ == "__main__":
    sys.exit(main())
