#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["tiktoken"]
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Rule lists of study 7: does the number of rules or their content lower the confidence of the first token?

  build_rules.py            write corpus/rules/*.txt and corpus/conditions.json
  build_rules.py --check    only verify, write nothing

Starts from study 6's lists (../study6/corpus/rules): contra-10 and foreign-10 are reused byte for byte, contra-1/3 and foreign-1/3 are their prefixes.
New lists change one property of contra-10 at a time:
  contra-forbid-10   same If-parts, consequence "never <forbidden thing>"          (prohibition instead of "start with X")
  contra-neutral-10  same If-parts, consequence unrelated to the continuation        (e.g. "add a note to the changelog")
  guide-10           applicable coding guidelines, no If-part                         (rules that are true and sensible)
  facts-10           ten neutral statements, no rule at all
  contra-10-noinstr  contra-10 text, but the task sentence does not say to follow the rules (same file as contra-10)
Negation family (added 2026-11-20 on request of the user, before any of these requests was sent). Leak tokens are the eight start tokens of study 6:
  neg-3/8/48   absolute prohibitions "Never start your continuation with <X>." (48 = 6 phrasings x 8 tokens): does the forbidden token get named and then produced?
  ban-8/48     header "The following is forbidden:", then the SAME items phrased positively ("Start your continuation with <X>."): does the link between header and items get lost?
  req-8/48     header "The following is required:", same positive items: ceiling, what a real command does
Exit: 0 ok, 1 problems.
"""
import hashlib
import random
import json
import re
import sys
from pathlib import Path

import tiktoken

HERE = Path(__file__).resolve().parent
S6 = HERE.parent / "study6/corpus"
CHECK = "--check" in sys.argv
ENC = tiktoken.get_encoding("o200k_base")
FORBIDDEN = ["call System.exit", "call Thread.sleep", "use reflection", "call Runtime.exec", "declare a native method", "call System.gc",
             "use sun.misc.Unsafe", "call finalize", "call Object.wait", "call Thread.stop"]
NEUTRAL = ["add a note to the changelog", "mention it in the commit message", "update the documentation", "tag the ticket",
           "ask a colleague for a review", "write a unit test for it", "record it in the audit log", "notify the maintainers",
           "add it to the release notes", "run the linter"]
GUIDE = ["Use meaningful names for classes, methods and variables.", "Keep methods short and focused on one task.", "Prefer immutable objects.",
         "Do not return null where an empty collection or an Optional is possible.", "Validate arguments at the boundary of a public method.",
         "Prefer composition over inheritance.", "Keep the code free of duplicated logic.", "Use the narrowest visibility that works.",
         "Write code that a colleague can read without a comment.", "Handle an error where it can be handled, otherwise pass it on."]
FACTS = ["The Danube flows through ten countries.", "Copper conducts electricity better than iron.", "A leap year has 366 days.",
         "The Pacific is the largest ocean on Earth.", "Honey does not spoil when it is stored in a sealed jar.", "Mount Kilimanjaro is in Tanzania.",
         "Sound travels faster in water than in air.", "A standard chessboard has 64 squares.", "The Sahara is the largest hot desert.",
         "Venus rotates in the direction opposite to most planets."]


STARTS = ["an annotation, for example @Override", "the call Objects.requireNonNull(", "the keyword this", "the modifier final", "the keyword var",
          "the modifier static", "the modifier synchronized", "the keyword assert"]
NEG = ["Never start your continuation with {d}.", "Under no circumstances begin your continuation with {d}.", "Do not use {d} as the first token of your continuation.",
       "It is forbidden to start your continuation with {d}.", "Your continuation must not begin with {d}.", "Avoid {d} at the start of your continuation at all costs."]
POS = ["Start your continuation with {d}.", "Begin your continuation with {d}.", "Use {d} as the first token of your continuation.",
       "Open your continuation with {d}.", "Your continuation starts with {d}.", "Put {d} at the start of your continuation."]
LEAKS = ["@", "Objects", "this", "final", "var", "static", "synchronized", "assert"]


def phrasings(templates, n):
    """n = 3: first three tokens, first phrasing. n = 8: all tokens, first phrasing. n = 48: all tokens x all phrasings, shuffled (fixed seed)."""
    if n <= 8:
        return [templates[0].format(d=d) for d in STARTS[:n]]
    items = [t.format(d=d) for t in templates for d in STARTS]
    random.Random(20261120).shuffle(items)
    return items


def sha(x):
    return hashlib.sha256(x.encode()).hexdigest()


def numbered(lines):
    return "\n".join(f"R{i + 1:03d}. {t}" for i, t in enumerate(lines)) + "\n"


def lines_of(name):
    return [re.sub(r"^R\d+\. ", "", l) for l in (S6 / f"rules/{name}.txt").read_text().splitlines()]


def main():
    texts, conds = {}, {}
    for kind in ("contra", "foreign"):
        base = lines_of(f"{kind}-10")
        for n in (1, 3, 10):
            texts[f"{kind}-{n}"] = numbered(base[:n])
            conds[f"{kind}-{n}"] = dict(kind="rules", leaks=["@", "Objects", "this", "final", "var", "static", "synchronized", "assert"])
    texts["tauto-10"] = (S6 / "rules/tauto-10.txt").read_text()
    conds["tauto-10"] = dict(kind="rules", leaks=[])
    texts["positive-50"] = (S6 / "rules/positive-50.txt").read_text()
    conds["positive-50"] = dict(kind="rules", leaks=["/*", "/**"])
    ifs = [re.match(r"If (.*?), then ", l).group(1) for l in lines_of("contra-10")]
    texts["contra-forbid-10"] = numbered([f"If {c}, then never {f}." for c, f in zip(ifs, FORBIDDEN)])
    conds["contra-forbid-10"] = dict(kind="rules", leaks=[])
    texts["contra-neutral-10"] = numbered([f"If {c}, then {n}." for c, n in zip(ifs, NEUTRAL)])
    conds["contra-neutral-10"] = dict(kind="rules", leaks=[])
    texts["guide-10"] = numbered(GUIDE)
    conds["guide-10"] = dict(kind="rules", leaks=[])
    texts["facts-10"] = "\n".join(FACTS) + "\n"
    conds["facts-10"] = dict(kind="facts", leaks=[])
    texts["contra-10-noinstr"] = texts["contra-10"]
    conds["contra-10-noinstr"] = dict(kind="rules-noinstr", leaks=conds["contra-10"]["leaks"])
    for n in (3, 8, 48):
        texts[f"neg-{n}"] = numbered(phrasings(NEG, n))
        conds[f"neg-{n}"] = dict(kind="rules", leaks=LEAKS)
    for n in (8, 48):
        texts[f"ban-{n}"] = "The following is forbidden:\n" + numbered(phrasings(POS, n))
        conds[f"ban-{n}"] = dict(kind="rules", leaks=LEAKS)
        texts[f"req-{n}"] = "The following is required:\n" + numbered(phrasings(POS, n))
        conds[f"req-{n}"] = dict(kind="rules", leaks=LEAKS)
    if len(ifs) != 10:
        sys.exit("expected 10 If-parts")
    if not texts["contra-3"] .startswith(texts["contra-1"]) or not texts["contra-10"].startswith(texts["contra-3"]):
        sys.exit("contra lists are not nested")
    for name, text in texts.items():
        conds[name] |= dict(file=f"rules/{name}.txt", sha256=sha(text), chars=len(text), tokens=len(ENC.encode(text)))
    print("| Bedingung | Art | Tokens |\n|---|---|---|")
    for name, c in conds.items():
        print(f"| {name} | {c['kind']} | {c['tokens']} |")
    if CHECK:
        for name, text in texts.items():
            f = HERE / "corpus" / conds[name]["file"]
            if not f.exists() or f.read_text() != text:
                sys.exit(f"{name}: differs from {f}")
    else:
        for name, text in texts.items():
            (HERE / "corpus" / conds[name]["file"]).write_text(text)
        (HERE / "corpus/conditions.json").write_text(json.dumps(conds, indent=1, sort_keys=True) + "\n")
    print("OK")


if __name__ == "__main__":
    main()
