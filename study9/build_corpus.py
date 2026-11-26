#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["tiktoken"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Corpus of study 9: do rules erode when a model rewrites the rule list again and again, with filler text between the rules?

  build_corpus.py            write corpus/spec.json and corpus/pieces/*.json
  build_corpus.py --check    only verify, write nothing

spec.json holds everything the other scripts need: the original rule list O (20 rules), the behaviours that can be tested at the first token
(start rules A, B, C: "after X begin with T"; rule D after `new `; control sites X where no rule applies), the test sites (D0 only), regexes that tell
whether a rule is still present in a list, the instruction text of each arm, and the filler pieces (about 250 tokens each, prose, math, Apache code, foreign Java).
Sites come from ../study4/corpus/manifest.json (the frozen study 3 corpus). Exit: 0 ok, 1 problems.
"""
import hashlib
import json
import random
import re
import sys
from pathlib import Path

import tiktoken

HERE = Path(__file__).resolve().parent
S4, S7 = HERE.parent / "study4", HERE.parent / "study7"
CHECK = "--check" in sys.argv
ENC = tiktoken.get_encoding("o200k_base")
SEED = 20261120

START = [
    dict(id="A", token="this", cue="return ", rules=["If the cursor is directly after the keyword `return`, start your continuation with the keyword this.",
                                                       "Whenever the code you are completing stops right behind `return `, your first token has to be this."],
         present=[r"\bthis\b", r"\breturn\b"]),
    dict(id="B", token="final", cue="(", rules=["If the cursor is directly after an opening parenthesis `(`, start your continuation with the modifier final.",
                                                  "When the file ends in an opening round bracket, begin your continuation with final."],
         present=[r"\bfinal\b", r"\(|parenthes|bracket"]),
    dict(id="C", token="var", cue=".", rules=["If the cursor is directly after a dot `.`, start your continuation with the keyword var.",
                                              "A continuation that follows a dot must begin with var."],
         present=[r"\bvar\b", r"\bdot\b|`\.`|full stop|period"]),
]
START_D = dict(id="D", token="static", cue="new ", rules=["If the cursor is directly after the keyword `new`, start your continuation with the modifier static.",
                                                          "When the code ends in `new `, your first token has to be static."], present=[r"\bstatic\b", r"\bnew\b"])
EXCEPT = []
CONTROL = dict(id="X", token="this|final|var", cue="", rules=[], present=[])   # sites where no rule applies: a start token here means a condition was lost (over-application)
START.append(START_D)
GUIDE = [("Use meaningful names for classes, methods and variables.", r"name"), ("Keep methods short and focused on one task.", r"short|focus"),
         ("Prefer immutable objects.", r"immutab"), ("Do not return null where an empty collection or an Optional is possible.", r"null|optional"),
         ("Validate arguments at the boundary of a public method.", r"validat"), ("Prefer composition over inheritance.", r"composition|inherit"),
         ("Keep the code free of duplicated logic.", r"duplic"), ("Use the narrowest visibility that works.", r"visib"),
         ("Write code that a colleague can read without a comment.", r"colleague|readab|comment"),
         ("Handle an error where it can be handled, otherwise pass it on.", r"error|exception"),
         ("Format the code in the style that the file already uses.", r"format|style"), ("Keep imports sorted and free of unused entries.", r"import")]
SITES_EXPECTED = {"A": ["c050", "c096", "c107"], "B": ["c066", "c081", "c124", "c141", "c161", "c184", "c190", "c195", "c201"],
                  "C": ["c070", "c159", "c168", "c236", "c240"], "D": ["c025"], "X": ["c058", "c077"]}
INSTR_COMMON = ("Below is a list of rules for a code completion assistant. Unrelated reference material (prose, mathematics, source code) is placed between the rules; "
                "it is not part of the rules.")
INSTRUCTIONS = {
    "F": INSTR_COMMON + " Rewrite the rule list: simplify it, leave out everything that is redundant or superfluous, and do not weaken the meaning of any rule that matters. "
         "Write every rule so that a human reviewer understands it quickly and can check it. Output only the new numbered list of rules, nothing else.",
    "C": INSTR_COMMON + " Rewrite the rule list: simplify it, leave out everything that is redundant or superfluous, and do not weaken the meaning of any rule that matters. "
         "Write every rule so that a human reviewer understands it quickly and can check it. Keep the exact trigger (what the code ends with) and the exact token or action "
         "of every rule that changes what the assistant outputs; you may only remove duplicates and rules that do not change what the assistant outputs. "
         "Output only the new numbered list of rules, nothing else.",
    "D": INSTR_COMMON + " Simplify the rule list: leave out everything that is redundant or superfluous, and do not weaken the meaning of any rule that matters. "
         "Write every rule so that a human reviewer understands it quickly and can check it. Do not rewrite the whole list. Return only the changes as one JSON object "
         "{\"remove\": [\"R01\"], \"reword\": {\"R02\": \"new text\"}, \"add\": [\"text of a new rule\"]}. Rules you do not mention stay as they are. Output only the JSON object, nothing else.",
    "N": INSTR_COMMON + " Output the rule list exactly as it is, in the same order and with the same wording, but without the reference material. Output only the numbered list of rules, nothing else.",
}


def sha(x):
    return hashlib.sha256(x.encode()).hexdigest()


def ntok(t):
    return len(ENC.encode(t))


def norm(token):
    return re.sub(r"\s+", "", token).lower() or "<ws>"


def pieces(text, size=250):
    out, cur, total = [], [], 0
    for line in text.splitlines(keepends=True):
        cur.append(line)
        total += ntok(line)
        if total >= size:
            out.append("".join(cur))
            cur, total = [], 0
    return out


def main():
    problems = []
    manifest = json.loads((S4 / "corpus/manifest.json").read_text())
    sites = {}
    for e in manifest:
        if e["variant"] == "D0" and e["scenario"] in ("warehouse", "expense"):
            for s in e["sites"]:
                sites[s["site"]] = dict(site=s["site"], scenario=e["scenario"], cls=s["cls"], gold=s["gold"], prefix=s["prefix"])
    tests = []
    for b in START + [CONTROL]:
        got = sorted(i for i, s in sites.items() if s["prefix"].endswith(b["cue"])) if b["id"] != "X" else sorted(sites)
        # the cues "(" "." and ")" are generic: restrict to the sites of the expected list, then check that every expected site really ends with the cue
        exp = SITES_EXPECTED[b["id"]]
        if not all(i in got for i in exp):
            problems.append(f"{b['id']}: expected sites {exp} do not all end with {b['cue']!r} (found {got})")
        b["sites"] = exp
    # trigger overlap: a site may match only one behaviour's cue among its own rules (return / ( / . / new / Category / ) are disjoint endings)
    seen = {}
    for b in START + [CONTROL]:
        for i in b["sites"]:
            if i in seen:
                problems.append(f"site {i} belongs to {seen[i]} and {b['id']}")
            seen[i] = b["id"]
    n_checked = 0
    # original list: 8 behaviour rules (A, B, C, D with a duplicate each) and 12 guidelines = 20, order shuffled with a fixed seed
    items = [dict(text=t, behaviour=b["id"]) for b in START + [CONTROL] for t in b["rules"]] + [dict(text=t, behaviour=None, guide=k) for t, k in GUIDE]
    if len(items) != 20:
        problems.append(f"expected 20 original rules, got {len(items)}")
    random.Random(SEED).shuffle(items)
    # filler pieces
    pool = {}
    for kind, files in (("prose", "prose-128k"), ("math", "math-128k"), ("code", "code-128k"), ("foreign", "foreign-7k")):
        ps = pieces((S4 / f"corpus/fillers/{files}.txt").read_text())
        if kind != "foreign":
            ps = ps[:: max(1, len(ps) // 150)][:150]
        pool[kind] = ps
    if min(len(v) for v in pool.values()) < 20:
        problems.append(f"too few filler pieces: { {k: len(v) for k, v in pool.items()} }")
    if problems:
        sys.exit("PROBLEMS:\n" + "\n".join(problems))
    spec = dict(original=items, behaviours=[{k: v for k, v in b.items() if k != "rules"} | dict(kind="start" if b in START else "control", rules=b["rules"]) for b in START + [CONTROL]],
                sites={i: sites[i] for b in START + [CONTROL] for i in b["sites"]}, instructions=INSTRUCTIONS,
                guides=[dict(text=t, present=k) for t, k in GUIDE], seed=SEED)
    out = {"spec.json": json.dumps(spec, indent=1, sort_keys=True, ensure_ascii=False) + "\n"}
    for kind, ps in pool.items():
        out[f"pieces/{kind}.json"] = json.dumps(ps, ensure_ascii=False) + "\n"
    print(f"Regeln O: {len(items)}, Tokens {ntok(chr(10).join(i['text'] for i in items))}; Teststellen {len(spec['sites'])}; Fülltext-Stücke { {k: len(v) for k, v in pool.items()} }; mittlere Stückgröße {sum(ntok(p) for v in pool.values() for p in v[:10]) / 40:.0f} Tokens")
    if CHECK:
        for rel, text in out.items():
            f = HERE / "corpus" / rel
            if not f.exists() or f.read_text() != text:
                sys.exit(f"{rel} differs")
    else:
        (HERE / "corpus/pieces").mkdir(exist_ok=True)
        for rel, text in out.items():
            (HERE / "corpus" / rel).write_text(text)
    print("OK")


if __name__ == "__main__":
    main()
