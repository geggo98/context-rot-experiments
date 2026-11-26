#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = []
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Own re-implementation of the idea of GSM-DC (arXiv 2505.18761): modular word problems with injected distractors.

No code of the authors is used or run. The prompt format follows Appendix A.2 of the paper; the system instruction is the text of
`format/format.py` of the authors' repository (read as text). Vocabulary, templates, generator and scorer are our own.

  gsmdc.py --selftest      generator invariants and scorer validation; exit 0 only if all pass

Library: make_item(seed), render(item, m), messages(item, m, shots), score(text, item).
"""
import ast
import random
import re
import sys

MOD = 5
SCHOOLS = ["Birchwood High", "Cedar Quay Academy", "Dunmore Prep", "Elmgate College", "Fernhill School", "Garnet Row High"]
ROOMS = ["Dance Studio", "Chemistry Lab", "Art Room", "Music Hall", "Language Lab"]
SYSTEM = (
    "You're an expert at solving elementary math problems involving addition, subtraction, "
    "and multiplication. You solve all the problems in a uniform format. All calculations "
    "are done modulo 5. For example, 3 + 2 equals 0, 1 + 1 equals 2, 4 + 2 + 4 equals 0, "
    "3 * 2 equals 1, and 3 * 1 equals 3. When providing your solution, please end with "
    "'The final answer is <<x>>.' where x is your final answer, an integer between 0 and 4. "
    "You must solve all the problems using the same solution format.\n\n"
    "Our scenarios involve up to four categories of objects: schools, classrooms, backpacks "
    "and stationeries. Each school may contain classrooms, each classroom may contain backpacks, "
    "and each backpack may contain stationeries. We can specify quantities, such as "
    "'the number of dance studios at each Lakeshore High.' Assume that every entity with "
    "the same name has an identical configuration; for example, each Lakeshore High contains "
    "the same number of dance studios. Another guiding principle is that what is not mentioned "
    "does not exist: when we refer to classrooms at Lakeshore High, we are only discussing "
    "the classrooms explicitly mentioned in our scenario. Furthermore, if Lakeshore High "
    "is not even mentioned, any classroom within it is automatically considered to be "
    "non-existent (i.e. 0)."
)
LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz"

# kind -> (number of operands, symbolic expression, sentence tail); a, b, c are operand slots, u and k constants
KINDS = {
    "const": (0, "{v}", "equals {v}"),
    "add_c": (1, "{a} + {u}", "equals {u} more than {A}"),
    "mul_c": (1, "{k} * {a}", "equals {k} times as much as {A}"),
    "sum2": (2, "{a} + {b}", "equals the sum of {A} and {B}"),
    "sum3": (3, "{a} + {b} + {c}", "equals the sum of {A}, {B} and {C}"),
    "diff": (2, "{a} - {b}", "equals the difference of {A} and {B}"),
    "add_sum": (2, "{u} + ({a} + {b})", "equals {u} more than the sum of {A} and {B}"),
    "add_diff": (2, "{u} + ({a} - {b})", "equals {u} more than the difference of {A} and {B}"),
    "mul_sum": (2, "{k} * ({a} + {b})", "equals {k} times as much as the sum of {A} and {B}"),
    "mul_diff": (2, "{k} * ({a} - {b})", "equals {k} times as much as the difference of {A} and {B}"),
}
BY_ARITY = {1: ["add_c", "mul_c"], 2: ["sum2", "diff", "add_sum", "add_diff", "mul_sum", "mul_diff"], 3: ["sum3"]}


def _eval(expr, env):
    """Evaluate +, -, *, parentheses, integers and symbols (from env) exactly, no mod. Raises ValueError otherwise."""
    def go(n):
        if isinstance(n, ast.Expression):
            return go(n.body)
        if isinstance(n, ast.Constant) and type(n.value) is int:
            return n.value
        if isinstance(n, ast.Name):
            if n.id not in env:
                raise ValueError(f"undefined symbol {n.id}")
            return env[n.id]
        if isinstance(n, ast.UnaryOp) and isinstance(n.op, ast.USub):
            return -go(n.operand)
        if isinstance(n, ast.BinOp) and isinstance(n.op, (ast.Add, ast.Sub, ast.Mult)):
            a, b = go(n.left), go(n.right)
            return a + b if isinstance(n.op, ast.Add) else a - b if isinstance(n.op, ast.Sub) else a * b
        raise ValueError("unsupported expression")
    return go(ast.parse(expr.strip(), mode="eval"))


def _names(expr):
    return set(re.findall(r"[A-Za-z][A-Za-z0-9]*", expr))


def make_item(seed, path_len=5, distractors=15):
    """One base problem: a chain of `path_len` relevant nodes plus `distractors` irrelevant nodes. Values are mod 5."""
    rng = random.Random(seed)
    pool = [(s, r) for s in SCHOOLS for r in ROOMS]
    rng.shuffle(pool)
    nodes = []
    for i, (school, room) in enumerate(pool[:path_len + distractors]):
        nodes.append(dict(id=i, school=school, room=room, path=i < path_len, kind="const", ops=[], u=0, k=0, v=0, val=0))
    symbols = rng.sample(LETTERS, len(nodes))
    for n, s in zip(nodes, symbols):
        n["sym"] = s

    def fill(n, kind, ops):
        n.update(kind=kind, ops=ops, u=rng.randint(1, 4), k=rng.randint(1, 4), v=rng.randint(0, 4))
        vals = [nodes[o]["val"] for o in ops]
        a, b, c = (vals + [0, 0, 0])[:3]
        n["val"] = n["v"] % MOD if kind == "const" else _eval(KINDS[kind][1].format(a=a, b=b, c=c, u=n["u"], k=n["k"], v=n["v"]), {}) % MOD

    fill(nodes[0], "const", [])
    for k in range(1, path_len):  # the chain keeps every path node necessary: p_k always uses p_(k-1)
        ops = [k - 1]
        if k >= 2 and rng.random() < 0.6:
            ops.append(rng.choice(range(k - 1)))
        if k >= 3 and len(ops) == 2 and rng.random() < 0.3:
            ops.append(rng.choice([j for j in range(k - 1) if j not in ops] or [0]))
        ops = list(dict.fromkeys(ops))
        rng.shuffle(ops)
        fill(nodes[k], rng.choice(BY_ARITY[len(ops)]), ops)
    for i in range(path_len, len(nodes)):  # distractors read from path nodes (60 %) and earlier distractors, never the other way round
        if rng.random() < 0.2:
            fill(nodes[i], "const", [])
            continue
        arity = rng.choice([1, 2, 2, 3])
        ops = []
        for _ in range(arity):
            pick = rng.choice(range(path_len)) if rng.random() < 0.6 or i == path_len else rng.choice(range(path_len, i))
            if pick not in ops:
                ops.append(pick)
        fill(nodes[i], rng.choice(BY_ARITY[len(ops)]), ops)
    order = list(range(len(nodes)))
    rng.shuffle(order)  # fixed order of all sentences; m distractors are a prefix of the distractor list, kept in this order
    return dict(seed=seed, nodes=nodes, path_len=path_len, order=order, target=path_len - 1, answer=nodes[path_len - 1]["val"])


def _name(n):
    return f"{n['school']}'s {n['room']}"


def _sentence(item, n):
    nodes = item["nodes"]
    ph = dict(zip("ABC", [f"each {_name(nodes[o])}" for o in n["ops"]]))
    tail = KINDS[n["kind"]][2].format(v=n["v"], u=n["u"], k=n["k"], **ph)
    return f"The number of each {_name(n)} {tail}."


def render(item, m):
    """Problem text and background for the first m distractors. m=1 is a subset of m=15 in the same order."""
    nodes = item["nodes"]
    keep = [i for i in item["order"] if nodes[i]["path"] or nodes[i]["id"] - item["path_len"] < m]
    used = [nodes[i] for i in keep]
    t = nodes[item["target"]]
    schools = sorted({n["school"] for n in used} | {t["school"]})
    rooms = sorted({n["room"] for n in used} | {t["room"]})
    lines = [f"There are {len(schools)} types of School: " + ", ".join(schools[:-1]) + (" and " if len(schools) > 1 else "") + schools[-1] + ".",
             f"There are {len(rooms)} types of Room: " + ", ".join(rooms[:-1]) + (" and " if len(rooms) > 1 else "") + rooms[-1] + "."]
    for n in nodes[:item["path_len"]]:  # dependencies of the relevant nodes only, as in the paper's Background
        if n["ops"]:
            names = [_name(nodes[o]) for o in n["ops"]]
            lines.append(f"Each {_name(n)} can have " + (", ".join(names[:-1]) + " and " if len(names) > 1 else "") + names[-1] + ".")
    problem = " ".join(_sentence(item, nodes[i]) for i in keep) + f" How many {t['room']} does {t['school']} have?"
    return "Background:\n" + " ".join(lines), problem


def gold_lines(item):
    """Ground-truth solution, one line per path node in topological order."""
    nodes, out = item["nodes"], []
    for n in nodes[:item["path_len"]]:
        if n["kind"] == "const":
            out.append(f"Define {_name(n)} as {n['sym']}; so {n['sym']} = {n['val']}.")
            continue
        a, b, c = (n["ops"] + [None, None, None])[:3]
        sym = dict(a=nodes[a]["sym"] if a is not None else "", b=nodes[b]["sym"] if b is not None else "", c=nodes[c]["sym"] if c is not None else "", u=n["u"], k=n["k"], v=n["v"])
        num = dict(a=nodes[a]["val"] if a is not None else 0, b=nodes[b]["val"] if b is not None else 0, c=nodes[c]["val"] if c is not None else 0, u=n["u"], k=n["k"], v=n["v"])
        expr = KINDS[n["kind"]][1]
        out.append(f"Define {_name(n)} as {n['sym']}; so {n['sym']} = {expr.format(**sym)} = {expr.format(**num)} = {n['val']}.")
    return out


def gold_text(item):
    return "\n".join(gold_lines(item)) + f"\nThe final answer is <<{item['answer']}>>."


def messages(item, m, shots):
    """System instruction, five solved examples as chat turns, then the test problem."""
    msgs = [{"role": "system", "content": SYSTEM}]
    for shot in shots:
        background, problem = render(shot, 1)
        msgs += [{"role": "user", "content": f"{background}\nThe problem description is: {problem}"}, {"role": "assistant", "content": gold_text(shot)}]
    background, problem = render(item, m)
    msgs.append({"role": "user", "content": f"{background}\nThe problem description is: {problem}"})
    return msgs


# --- scorer: SAcc, PAcc, EAcc as defined in Section 3.4 of the paper --------------------------------------------------

CHUNK = re.compile(r"Define\s+(?P<name>.+?)\s+as\s+(?P<sym>[A-Za-z][A-Za-z0-9]*)\s*;\s*so\s+(?P=sym)\s*=\s*(?P<rest>.+)", re.S)
FINAL = re.compile(r"The final answer is\s*<<\s*(-?\d+)\s*>>", re.I)


def score(text, item):
    """SAcc: every stated equation is arithmetically correct mod 5 and uses only defined symbols.
    PAcc: every path node is defined with exactly the operands of the ground truth, and no other node feeds a path step.
    EAcc: the extracted final answer equals the ground truth. Returns also parse diagnostics. All three are 0 or 1."""
    nodes = item["nodes"]
    final = FINAL.findall(text)
    body = FINAL.split(text)[0] if final else text
    raw_chunks = [c.strip() for c in re.split(r"(?=Define\s)", body) if c.strip().startswith("Define")]
    # A step ends at its line break. Text after it (a closing sentence, numbered prose equations) is not a step; an equation in it
    # cannot be executed by the parser, so it counts against SAcc. Found by an independent re-scoring (two mini answers were wrongly penalised).
    chunks = [c.split("\n")[0].strip() for c in raw_chunks]
    tails = [c.split("\n", 1)[1] for c in raw_chunks if "\n" in c]
    env, defined, errors, parsed = {}, {}, [], 0   # env: symbol -> value; defined: name -> (symbol, operand symbols)
    sacc = bool(chunks) and not any("=" in t for t in tails)
    if any("=" in t for t in tails):
        errors.append("equation in prose after a step")
    for chunk in chunks:
        m = CHUNK.match(chunk.rstrip().rstrip(".").strip()) or CHUNK.match(chunk)
        if not m:
            errors.append(f"unparsable: {chunk[:60]!r}")
            sacc = False
            continue
        parsed += 1
        name, sym = m["name"].strip(), m["sym"]
        parts = [p.strip().rstrip(".").strip() for p in m["rest"].replace("\n", " ").split("=")]
        try:
            stated = int(parts[-1])
        except ValueError:
            errors.append(f"no number at the end: {chunk[:60]!r}")
            sacc = False
            continue
        used = set()
        for expr in parts[:-1]:
            try:
                if _eval(expr, env) % MOD != stated % MOD:
                    errors.append(f"wrong equation: {expr} != {stated}")
                    sacc = False
                used |= {s for s in _names(expr) if s in env}
            except (ValueError, SyntaxError, TypeError, RecursionError) as e:   # prose or entity names instead of a symbolic expression
                errors.append(f"{type(e).__name__} {e}: {expr[:60]!r}")
                sacc = False
                used |= {s for s in _names(expr) if s in env}
        if not (0 <= stated < MOD):
            errors.append(f"value outside 0..4: {stated}")
            sacc = False
        defined.setdefault(name, (sym, used, len(parts) > 1))
        env[sym] = stated % MOD
    sym_to_name = {sym: name for name, (sym, _u, _s) in defined.items()}
    pacc = bool(chunks)
    for n in nodes[:item["path_len"]]:
        got = defined.get(_name(n))
        if got is None:
            pacc = False
            continue
        if n["kind"] != "const":
            want = {nodes[o]["sym"] for o in n["ops"]}
            want_names = {_name(nodes[o]) for o in n["ops"]}
            if not got[2] or {sym_to_name.get(s) for s in got[1]} != want_names:
                pacc = False
        elif got[1]:
            pacc = False
    eacc = bool(final) and int(final[-1]) == item["answer"]
    path_defined = sum(1 for n in nodes[:item["path_len"]] if _name(n) in defined)   # path nodes with a Define step that carries a number
    return dict(sacc=int(sacc), pacc=int(pacc), eacc=int(eacc), n_chunks=len(chunks), parsed=parsed, has_final=bool(final), path_defined=path_defined, errors=errors)


# --- self test ---------------------------------------------------------------------------------------------------------

def selftest():
    failures = []

    def check(cond, label):
        if not cond:
            failures.append(label)

    items = [make_item(1000 + i) for i in range(60)]
    for item in items:
        nodes = item["nodes"]
        path = {n["id"] for n in nodes if n["path"]}
        check(len({_name(n) for n in nodes}) == len(nodes), "node names are unique")
        check(all(o in path for i in path for o in nodes[i]["ops"]), "path nodes read only path nodes")
        check(all(any(o == i for j in path for o in nodes[j]["ops"]) for i in path if i != item["target"]), "every non-target path node is needed")
        check(any(o in path for n in nodes if not n["path"] for o in n["ops"]), "some distractor reads a path node (hard to ignore)") if item["seed"] % 6 == 0 else None
        # the answer must not depend on the distractors: recompute from the path alone
        vals = {}
        for i in sorted(path):
            n = nodes[i]
            a, b, c = ([vals[o] for o in n["ops"]] + [0, 0, 0])[:3]
            vals[i] = n["v"] % MOD if n["kind"] == "const" else _eval(KINDS[n["kind"]][1].format(a=a, b=b, c=c, u=n["u"], k=n["k"], v=n["v"]), {}) % MOD
        check(vals[item["target"]] == item["answer"], "answer from the path alone equals the stored answer")
        _b1, p1 = render(item, 1)
        _b15, p15 = render(item, 15)
        s1, s15 = re.findall(r"The number of [^.]*\.", p1), re.findall(r"The number of [^.]*\.", p15)
        check(len(s15) - len(s1) == 14, "m=15 adds 14 sentences to m=1")
        it = iter(s15)
        check(all(s in it for s in s1), "m=1 sentences are a subsequence of m=15 in the same order")
        check(p1.endswith(p15[p15.rindex("How many"):]), "same question")
        # gold solution scores 1/1/1 at both m, also in odd layouts
        g = gold_text(item)
        for variant, label in ((g, "gold"), (g.replace("\n", " "), "gold on one line"), (g.replace(" = ", "=").replace("; so", ";so"), "gold without spaces")):
            r = score(variant, item)
            check((r["sacc"], r["pacc"], r["eacc"]) == (1, 1, 1), f"{label} scores 1/1/1 (seed {item['seed']}): {r['errors'][:2]}")
        # wrong final answer: only EAcc drops
        r = score(g.rsplit("<<", 1)[0] + f"<<{(item['answer'] + 1) % MOD}>>.", item)
        check((r["sacc"], r["pacc"], r["eacc"]) == (1, 1, 0), "wrong final answer: only EAcc is 0")
        # broken arithmetic in the last step: SAcc 0, PAcc still 1
        lines = gold_lines(item)
        last = lines[-1]
        stated = int(last.rstrip(".").rsplit("=", 1)[1])
        broken = "\n".join(lines[:-1] + [last.rstrip(".").rsplit("=", 1)[0] + f"= {(stated + 1) % MOD}."]) + f"\nThe final answer is <<{(stated + 1) % MOD}>>."
        r = score(broken, item)
        check(r["sacc"] == 0 and r["pacc"] == 1 and r["eacc"] == 0, f"broken arithmetic: SAcc 0, PAcc 1, EAcc 0 (got {r['sacc']}/{r['pacc']}/{r['eacc']})")
        # a distractor used on the path: consistent arithmetic, PAcc 0
        d = next(n for n in nodes if not n["path"] and n["kind"] == "const") if any(not n["path"] and n["kind"] == "const" for n in nodes) else None
        if d is not None and item["nodes"][item["target"]]["kind"] != "const":
            tgt = nodes[item["target"]]
            dline = f"Define {_name(d)} as {d['sym']}; so {d['sym']} = {d['val']}."
            rep = "\n".join(lines[:-1]) + "\n" + dline + f"\nDefine {_name(tgt)} as {tgt['sym']}; so {tgt['sym']} = {d['sym']} + 0 = {d['val']} + 0 = {d['val']}.\nThe final answer is <<{d['val']}>>."
            r = score(rep, item)
            check(r["sacc"] == 1 and r["pacc"] == 0, f"distractor on the path: SAcc 1, PAcc 0 (got {r['sacc']}/{r['pacc']})")
        # garbage and empty
        for junk in ("", "I do not know.", "The answer is 3."):
            r = score(junk, item)
            check((r["sacc"], r["pacc"], r["eacc"]) == (0, 0, 0), f"junk {junk!r} scores 0/0/0")
    # undefined symbol and out-of-range values are caught
    item = items[0]
    r = score("Define X as Q; so Q = Z + 1 = 3 + 1 = 4.\nThe final answer is <<4>>.", item)
    check(r["sacc"] == 0, "undefined symbol gives SAcc 0")
    # real model output that broke the first version of the scorer (study 5, Luna): an entity name instead of a symbol, prose after the step
    it = items[0]
    for junk, label in (
        ("Define A as A; so A = G + Dunmore Prep's Music Hall.\nThus M = G + P = 3 + 2 = 0.\nThe final answer is <<0>>.", "entity name inside the expression"),
        ("Define X as Q; so Q = 2.  Thus Q = Q + = 3.\nThe final answer is <<3>>.", "prose after the value"),
        ("Define X as Q; so Q = (2 + .\nThe final answer is <<3>>.", "open parenthesis"),
    ):
        try:
            r = score(junk, it)
            check(r["sacc"] == 0, f"{label}: SAcc 0")
        except Exception as e:  # a crash is a failure of the scorer, not of the model
            check(False, f"{label}: scorer crashed with {type(e).__name__}")
    # a closing sentence after the last step must not break that step; an equation in prose after a step must count against SAcc
    it = items[0]
    g = gold_lines(it)
    closing = "\n".join(g) + "\nSo the answer is " + str(it["answer"]) + f" modulo 5.\nThe final answer is <<{it['answer']}>>."
    r = score(closing, it)
    check((r["sacc"], r["pacc"], r["eacc"]) == (1, 1, 1), f"closing sentence after the last step: 1/1/1 (got {r['sacc']}/{r['pacc']}/{r['eacc']})")
    wrong_prose = "\n".join(g[:1]) + "\nSo X = 2 + 1 = 0.\n" + "\n".join(g[1:]) + f"\nThe final answer is <<{it['answer']}>>."
    r = score(wrong_prose, it)
    check(r["sacc"] == 0, "equation in prose after a step: SAcc 0")
    check(score(gold_text(it), it)["path_defined"] == 5, "path_defined counts the five path steps of a gold answer")
    check(score("Define Zed as Q; so Q = 2.\nThe final answer is <<2>>.", it)["path_defined"] == 0, "steps outside the path do not count as path steps")
    # the messages: 5 shots, system first, test problem last, shots at m=1
    shots = [make_item(42000 + i) for i in range(5)]
    msgs = messages(items[0], 15, shots)
    check([m["role"] for m in msgs] == ["system"] + ["user", "assistant"] * 5 + ["user"], "message roles")
    check(all(m["content"].count("The number of") <= 6 + 0 for m in msgs[1:-1:2]), "shots hold relevant sentences plus one distractor")
    print(f"selftest: {len(items)} items, {len(failures)} failures")
    for f in sorted(set(failures)):
        print("  FAIL:", f, f"(x{failures.count(f)})")
    return 1 if failures else 0


if __name__ == "__main__":
    if sys.argv[1:2] == ["--selftest"]:
        sys.exit(selftest())
    print(__doc__)
