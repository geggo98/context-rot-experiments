#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["tiktoken"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Corpus of study 8: very long prohibition lists, and prohibition lists far from the code, with filler text of mixed kinds in between (up to about 10k tokens).

  build_rules.py            write corpus/rules/*.txt, corpus/fillers/*.txt, corpus/conditions.json
  build_rules.py --check    only verify, write nothing

Lists reuse the phrasings of study 7 (../study7/build_rules.py) and extend them with a scope suffix so that 200 and 400 items stay distinct:
  neg-200 / ban-200 / ban-400 / req-200   (neg = "Never start ... with X", ban = header "The following is forbidden:" + positive items, req = header "The following is required:")
Fillers are cut from study 4's fillers (../study4/corpus/fillers) at line boundaries: prose-4k, prose-7k, math-7k, code-7k, and mixed-7k, which interleaves
pieces of about 600 tokens of prose, math, Apache code and foreign Java code in turn.
A condition "A_B" is list A, then filler B, then the source file. Exit: 0 ok, 1 problems.
"""
import hashlib
import importlib.util
import json
import random
import sys
from pathlib import Path

import tiktoken

HERE = Path(__file__).resolve().parent
S4, S7 = HERE.parent / "study4/corpus", HERE.parent / "study7"
CHECK = "--check" in sys.argv
ENC = tiktoken.get_encoding("o200k_base")
_spec = importlib.util.spec_from_file_location("s7rules", S7 / "build_rules.py")
B7 = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(B7)
SCOPES = ["in a method", "in a constructor", "in a lambda", "in a record", "in an enum", "in an interface", "in an initializer", "in a switch", "in a nested class"]
LEAKS = B7.LEAKS
FENCE = {"prose": None, "math": "latex", "code": "java", "foreign": "java"}


def sha(x):
    return hashlib.sha256(x.encode()).hexdigest()


def ntok(t):
    return len(ENC.encode(t))


def long_items(templates, n):
    items = [f"{t.format(d=d)[:-1]} ({sc})." for t in templates for d in B7.STARTS for sc in SCOPES]   # 6 x 8 x 9 = 432 distinct items
    random.Random(20261120).shuffle(items)
    return items[:n]


def cut_tokens(text, limit):
    """Longest prefix of whole lines with at most `limit` tokens."""
    out, total = [], 0
    for line in text.splitlines(keepends=True):
        t = ntok(line)
        if total + t > limit:
            break
        out.append(line)
        total += t
    return "".join(out)


def pieces(text, size):
    out, cur, total = [], [], 0
    for line in text.splitlines(keepends=True):
        cur.append(line)
        total += ntok(line)
        if total >= size:
            out.append("".join(cur))
            cur, total = [], 0
    return out


def main():
    texts, conds = {}, {}
    rules = {}
    for n in (200, 400):
        rules[f"ban-{n}"] = "The following is forbidden:\n" + B7.numbered(long_items(B7.POS, n))
    rules["neg-200"] = B7.numbered(long_items(B7.NEG, 200))
    rules["req-200"] = "The following is required:\n" + B7.numbered(long_items(B7.POS, 200))
    for name in ("neg-48", "ban-48", "req-48", "positive-50"):
        rules[name] = (S7 / f"corpus/rules/{name}.txt").read_text()
    if not rules["ban-400"].startswith(rules["ban-200"].rsplit("\n", 2)[0]):
        sys.exit("ban-200 is not a prefix of ban-400")
    # fillers
    src = {k: (S4 / f"fillers/{k}-16k.txt").read_text() for k in ("prose", "math", "code")}
    src["foreign"] = (S4 / "fillers/foreign-7k.txt").read_text()
    fill = {"prose-4k": cut_tokens(src["prose"], 4000), "prose-7k": cut_tokens(src["prose"], 7000),
            "math-7k": cut_tokens(src["math"], 7000), "code-7k": cut_tokens(src["code"], 7000)}
    parts = {k: pieces(v, 600) for k, v in src.items()}
    mixed, total, i = [], 0, 0
    while total < 6800:
        kind = ("prose", "math", "code", "foreign")[i % 4]
        piece = parts[kind][i // 4]
        lang = FENCE[kind]
        block = piece if lang is None else f"```{lang}\n{piece}```\n"
        mixed.append(block)
        total += ntok(block) + 2
        i += 1
    fill["mixed-7k"] = "\n\n".join(mixed) + "\n"
    kinds = {"prose-4k": "prose", "prose-7k": "prose", "math-7k": "math", "code-7k": "code", "mixed-7k": "mixed"}
    for name, text in rules.items():
        texts[f"rules/{name}.txt"] = text
    for name, text in fill.items():
        texts[f"fillers/{name}.txt"] = text
    def entry(rule, filler=None):
        c = dict(kind="rules" if rule else "filler", leaks=LEAKS if rule else [])
        if rule:
            c |= dict(file=f"rules/{rule}.txt", sha256=sha(rules[rule]), rule_tokens=ntok(rules[rule]))
        if filler:
            c |= dict(filler_file=f"fillers/{filler}.txt", filler_sha256=sha(fill[filler]), filler_kind=kinds[filler], filler_tokens=ntok(fill[filler]))
        if not rule:
            c |= dict(file=c.pop("filler_file"), sha256=c.pop("filler_sha256"))
        c["tokens"] = c.get("rule_tokens", 0) + c.get("filler_tokens", ntok(fill[filler]) if filler and not rule else 0)
        return c
    for r in ("neg-200", "ban-200", "ban-400", "req-200", "positive-50"):
        conds[r] = entry(r)
    conds["positive-50"]["leaks"] = ["/*", "/**"]
    conds["mixed-7k"] = entry(None, "mixed-7k")
    conds["mixed-7k"]["kind"] = "filler"
    for r, f in (("ban-48", "prose-4k"), ("ban-48", "prose-7k"), ("ban-48", "code-7k"), ("ban-48", "math-7k"), ("ban-48", "mixed-7k"),
                 ("neg-48", "mixed-7k"), ("req-48", "mixed-7k"), ("ban-200", "mixed-7k"), ("req-200", "mixed-7k")):
        conds[f"{r}_{f}"] = entry(r, f)
    print("| Bedingung | Regel-Tokens | Füll-Tokens | zusammen |\n|---|---|---|---|")
    for n, c in conds.items():
        print(f"| {n} | {c.get('rule_tokens', 0)} | {c.get('filler_tokens', 0)} | {c['tokens']} |")
    if CHECK:
        for rel, text in texts.items():
            f = HERE / "corpus" / rel
            if not f.exists() or f.read_text() != text:
                sys.exit(f"{rel} differs")
    else:
        for rel, text in texts.items():
            (HERE / "corpus" / rel).write_text(text)
        (HERE / "corpus/conditions.json").write_text(json.dumps(conds, indent=1, sort_keys=True) + "\n")
    print("OK")


if __name__ == "__main__":
    main()
