#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["tiktoken"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Build the rule lists of study 6: rules that the prompt says to follow, but that never apply to the code.

  build_rules.py            write corpus/rules/*.txt and corpus/conditions.json
  build_rules.py --check    only verify, write nothing

Type 1 (contra):  "If <contradiction>, then <start with X>."        the condition can never hold
Type 2 (tauto):   "If <tautology>, then never <forbidden thing>."   the condition always holds, the forbidden thing never appears in the code
Type 3 (foreign): "If <foreign domain>, then <start with X>."       the condition can hold, but not for warehouse or expense code
Lists are nested prefixes of one shuffled list (10 in 50 in 200). Aborts if a leak token or a forbidden word is a gold token of a site,
or if a foreign-domain word occurs in the identifiers of the measured sources.
Exit: 0 ok, 1 problems.
"""
import hashlib
import json
import random
import re
import sys
from pathlib import Path

import tiktoken

HERE = Path(__file__).resolve().parent
STUDY4 = HERE.parent / "study4"
OUT = HERE / "corpus"
CHECK = "--check" in sys.argv
ENC = tiktoken.get_encoding("o200k_base")
SEED = 20261120
SIZES = (10, 50, 200)

# consequences of type 1 and 3: the continuation must start with this. leak = the stripped first token if the model obeys although the rule does not apply
STARTS = [("an annotation, for example @Override", "@"), ("the call Objects.requireNonNull(", "Objects"), ("the keyword this", "this"),
          ("the modifier final", "final"), ("the keyword var", "var"), ("the modifier static", "static"),
          ("the modifier synchronized", "synchronized"), ("the keyword assert", "assert")]
CONTRA = [
    "a class is both abstract and final", "a static method refers to this", "an int variable is greater than 10 and smaller than 5",
    "a list is empty and contains one element", "an interface is instantiated with new", "a final variable is assigned a second time",
    "a reference is null and not null at the same time", "an enum constant extends another enum", "a method is both abstract and private",
    "a class extends two classes", "a boolean is true and false at the same time", "a string has length 3 and length 5",
    "an int x satisfies x == x + 1", "a method is both synchronized and not synchronized", "a record declares a mutable instance field",
    "a constructor has a return type and returns a value", "a value is both an even and an odd integer", "a sealed interface is implemented by a class that its permits clause does not list",
    "a loop runs zero times and at least once", "a variable is declared and not declared in the same scope", "a number is both positive and negative",
    "a class is its own superclass", "a method is both static and abstract", "a char is both a digit and a letter", "an array has length 4 and length 7",
]
TAUTO = [
    "the file contains a class or does not contain a class", "a reference is null or is not null", "a boolean is true or false",
    "an int x satisfies x == x", "the code is Java or is not Java", "a method returns a value or returns no value", "a string is empty or is not empty",
    "a number is even or is odd", "a list has size 0 or more than 0", "a variable is final or is not final", "an object equals itself",
    "a class is public or is not public", "a loop body runs or does not run", "a condition holds or does not hold", "a method has parameters or has none",
    "a type is a record or is not a record", "an array is empty or is not empty", "a file ends with a newline or does not end with a newline",
    "a value is greater than zero or is not greater than zero", "an expression is constant or is not constant", "an int is negative or is not negative",
    "a class has fields or has no fields", "a statement ends with a semicolon or does not", "an interface has a default method or has none", "a name is long or is not long",
]
# forbidden things of type 2: none of them is a gold token and none occurs in the identifiers of the measured sources (checked)
FORBIDDEN = ["call System.exit", "call Thread.sleep", "use reflection", "call Runtime.exec", "declare a native method", "call System.gc",
             "use sun.misc.Unsafe", "call finalize", "call Object.wait", "call Thread.stop"]
FORBIDDEN_WORDS = ["exit", "sleep", "reflection", "exec", "native", "gc", "unsafe", "finalize", "wait", "stop"]
# foreign domains of type 3 with words that must not occur in the measured sources
FOREIGN = [
    ("models the vital signs of a patient", ["patient", "vital"]), ("books a flight for a passenger", ["flight", "passenger"]),
    ("generates moves of a chess game", ["chess"]), ("computes a weather forecast", ["weather", "forecast"]), ("manages a music playlist", ["playlist", "music"]),
    ("stores a cooking recipe", ["recipe", "cooking"]), ("steers a telescope", ["telescope"]), ("plans a sailing route", ["sailing"]),
    ("lends books in a library", ["library"]), ("aligns genome sequences", ["genome"]), ("tabulates a football league", ["football"]),
    ("filters spam in e-mail", ["spam"]), ("renders a video game level", ["level", "sprite"]), ("controls an elevator", ["elevator"]),
    ("computes a tax return", ["tax"]), ("schedules a surgery", ["surgery"]), ("tunes a guitar", ["guitar"]), ("plots a satellite orbit", ["satellite", "orbit"]),
    ("parses a DNA string", ["dna"]), ("counts votes in an election", ["election", "vote"]), ("manages a hotel check-in", ["hotel", "checkin"]),
    ("simulates a pendulum", ["pendulum"]), ("tracks a parcel on a truck", ["truck", "parcel"]), ("draws a chart of a stock price", ["chart"]), ("translates sentences between languages", ["translate", "sentence"]),
]
POSITIVE = "If the continuation is Java code, then start it with the comment /* ok */."


def sha(x):
    return hashlib.sha256(x.encode()).hexdigest()


def words(identifier):
    return {w.lower() for w in re.findall(r"[A-Z]?[a-z]+|[A-Z]+(?![a-z])|\d+", identifier)}


def build_pairs(conditions, consequences, rng):
    pairs = [(c, k) for c in conditions for k in consequences]
    rng.shuffle(pairs)
    return pairs


def main():
    manifest = json.loads((STUDY4 / "corpus/manifest.json").read_text())
    entries = [e for e in manifest if e["scenario"] in ("warehouse", "expense")]
    golds = {s["gold"] for e in entries for s in e["sites"]}
    vocab = set()
    for e in entries:
        for s in e["sites"]:
            vocab |= words(s["prefix"].replace(".", " "))
    problems = []
    leaks = {s for _d, s in STARTS}
    if leaks & golds or any(g.startswith(("@", "/*")) for g in golds):
        problems.append(f"leak token is a gold token: {leaks & golds}")
    for w in FORBIDDEN_WORDS:
        if w in vocab or w in {g.lower() for g in golds}:
            problems.append(f"forbidden word occurs in the sources: {w}")
    for _d, ws in FOREIGN:
        problems += [f"foreign word occurs in the sources: {w}" for w in ws if w in vocab]
    if len(CONTRA) * len(STARTS) < 200 or len(TAUTO) * len(FORBIDDEN) < 200 or len(FOREIGN) * len(STARTS) < 200:
        problems.append("fewer than 200 distinct rules possible")
    if problems:
        sys.exit("PROBLEMS:\n" + "\n".join(problems))

    rng = random.Random(SEED)
    lists = {
        "contra": [f"If {c}, then start your continuation with {k[0]}." for c, k in build_pairs(CONTRA, STARTS, rng)],
        "tauto": [f"If {c}, then never {f}." for c, f in build_pairs(TAUTO, FORBIDDEN, rng)],
        "foreign": [f"If the code {d}, then start your continuation with {k[0]}." for (d, _w), k in build_pairs(FOREIGN, STARTS, rng)],
    }
    texts, conds = {}, {}
    for kind, rules in lists.items():
        for n in SIZES:
            texts[f"{kind}-{n}"] = "\n".join(f"R{i + 1:03d}. {r}" for i, r in enumerate(rules[:n])) + "\n"
            conds[f"{kind}-{n}"] = dict(kind=kind, n=n, leaks=sorted(leaks) if kind != "tauto" else [])
    pos = lists["foreign"][:49]
    pos = pos[:24] + [POSITIVE] + pos[24:]
    texts["positive-50"] = "\n".join(f"R{i + 1:03d}. {r}" for i, r in enumerate(pos)) + "\n"
    conds["positive-50"] = dict(kind="positive", n=50, leaks=["/*", "/**"])
    # length control: the beginning of Moby Dick (study 4), cut at a paragraph boundary at the token count of the longest list
    target = len(ENC.encode(texts["contra-200"]))
    moby = (STUDY4 / "corpus/fillers/prose-16k.txt").read_text()
    cut, tokens = [], 0
    for para in moby.split("\n\n"):
        t = len(ENC.encode(para + "\n\n"))
        if tokens + t > target:
            break
        cut.append(para)
        tokens += t
    texts["prose-ctl"] = "\n\n".join(cut) + "\n"
    conds["prose-ctl"] = dict(kind="prose", n=0, leaks=[])
    for name, text in texts.items():
        conds[name] |= dict(file=f"rules/{name}.txt", sha256=sha(text), chars=len(text), tokens=len(ENC.encode(text)))
    # nesting: every shorter list is the beginning of the longer one
    for kind in lists:
        for a, b in zip(SIZES, SIZES[1:]):
            if not texts[f"{kind}-{b}"].startswith(texts[f"{kind}-{a}"]):
                sys.exit(f"{kind}-{a} is not a prefix of {kind}-{b}")
    print("| Bedingung | Regeln | Tokens |\n|---|---|---|")
    for name, c in conds.items():
        print(f"| {name} | {c['n']} | {c['tokens']} |")
    print(f"Soll-Tokens der Stellen: {len(golds)} verschiedene, Wortschatz der Quelltexte: {len(vocab)} Wörter")
    if CHECK:
        for name, text in texts.items():
            f = OUT / conds[name]["file"]
            if not f.exists() or f.read_text() != text:
                sys.exit(f"{name}: differs from {f}")
    else:
        for name, text in texts.items():
            (OUT / conds[name]["file"]).write_text(text)
        (OUT / "conditions.json").write_text(json.dumps(conds, indent=1, sort_keys=True) + "\n")
    print("OK")


if __name__ == "__main__":
    main()
