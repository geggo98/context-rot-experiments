#!/usr/bin/env python3
"""Independent scorer for study 5 (SAcc/PAcc/EAcc per Section 3.4 of arXiv 2505.18761, plus a format-agnostic reading).
Run: python3 -I score_indep.py   (writes scores.json next to this file).
Uses make_item/_name/gold_lines/gold_text and item['nodes'] from gsmdc.py; does not use its scorer."""
import importlib.util, json, os, re, sqlite3, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)  # study5/
DB = os.path.join(ROOT, "results", "gsmdc.sqlite")
spec = importlib.util.spec_from_file_location("gsmdc_mod", os.path.join(ROOT, "gsmdc.py"))
G = importlib.util.module_from_spec(spec); spec.loader.exec_module(G)
MOD = 5

# ---------------------------------------------------------------- text normalisation
def norm_quotes(t):
    return t.replace("\u2019", "'").replace("\u2018", "'").replace("`", "'")

def norm_math(t):
    """Strip LaTeX and unicode operators so equation chains become plain ASCII."""
    t = norm_quotes(t)
    t = re.sub(r"\\text\{([^}]*)\}", r"\1", t)
    t = re.sub(r"\\p?mod\s*\{?\s*5\s*\}?", "", t)
    t = re.sub(r"\(\s*mod\s*5\s*\)|\bmod\s*5\b|\(\s*modulo\s*5\s*\)", "", t, flags=re.I)
    t = re.sub(r"\\(?:cdot|times)(?![A-Za-z])|[\u00d7\u00b7\u22c5]", "*", t)
    t = re.sub(r"\\(?:equiv|approx)(?![A-Za-z])|[\u2261\u2248]", "=", t)
    t = t.replace("\u2212", "-").replace("\u2013", "-")
    t = re.sub(r"\\[()\[\]]|\$", "", t)
    t = re.sub(r"\\[,;! ]", " ", t)
    t = re.sub(r"_\{([A-Za-z0-9]+)\}", r"_\1", t)
    t = t.replace("**", "")  # markdown bold
    return t

# ---------------------------------------------------------------- tiny arithmetic parser (strict format)
TOK = re.compile(r"\s*(?:(?P<num>\d+)|(?P<id>[A-Za-z][A-Za-z0-9]*)|(?P<op>[-+*()]))")

class Bad(Exception): pass

def tokenize(s):
    s = norm_quotes(s).replace("\u2212", "-").replace("\u00d7", "*").replace("\u00b7", "*")
    pos, out = 0, []
    s = s.strip()
    while pos < len(s):
        m = TOK.match(s, pos)
        if not m: raise Bad(f"bad char at {s[pos:pos+10]!r}")
        out.append((m.lastgroup, m.group(m.lastgroup))); pos = m.end()
        while pos < len(s) and s[pos].isspace(): pos += 1
    return out

def evaluate(s, env):
    """Evaluate +,-,*,() over ints and symbols in env (exact ints). Returns (value, symbols_used). Raises Bad."""
    toks = tokenize(s); i = [0]; used = []
    def peek(): return toks[i[0]] if i[0] < len(toks) else (None, None)
    def eat(): t = toks[i[0]]; i[0] += 1; return t
    def atom():
        k, v = peek()
        if k == "num": eat(); return int(v)
        if k == "id":
            eat(); used.append(v)
            if v not in env: raise Bad(f"undefined symbol {v}")
            return env[v]
        if (k, v) == ("op", "("):
            eat(); r = expr()
            if peek() != ("op", ")"): raise Bad("missing )")
            eat(); return r
        if (k, v) == ("op", "-"): eat(); return -atom()
        raise Bad("unexpected token")
    def term():
        r = atom()
        while peek() == ("op", "*"): eat(); r *= atom()
        return r
    def expr():
        r = term()
        while peek()[0] == "op" and peek()[1] in "+-": o = eat()[1]; b = term(); r = r + b if o == "+" else r - b
        return r
    if not toks: raise Bad("empty")
    r = expr()
    if i[0] != len(toks): raise Bad("trailing tokens")
    return r, used

def names_in(s):
    """symbols referenced, without needing them defined (for dependency analysis of undefined cases)"""
    return [v for k, v in tokenize(s) if k == "id"]

# ---------------------------------------------------------------- entity name matching
def node_index(item):
    idx = []
    for n in item["nodes"]:
        pat = re.escape(G._name(n)).replace("\\ ", r"\s+")
        idx.append((n["id"], re.compile(pat, re.I)))
    return idx

def match_name(name, idx):
    name = norm_quotes(name)
    for nid, rx in idx:
        if rx.search(name): return nid
    return None

# ---------------------------------------------------------------- strict step parsing
DEF_START = re.compile(r"^\s*Define\b")
DEF_LISTED = re.compile(r"^\s*(?:[-*\u2022]|\d+[.)])\s+\**Define\b")
HEAD = re.compile(r"^\s*Define\s+(?P<name>.+?)\s+as\s+(?P<sym>[A-Za-z][A-Za-z0-9]*)\s*;\s*so\s+(?P<sym2>[A-Za-z][A-Za-z0-9]*)\s*=\s*(?P<rest>.+?)\s*\.?\s*$")
FINAL_LINE = re.compile(r"^\s*The final answer is <<\s*(-?\d+)\s*>>\.?\s*$")
FINAL_ANY = re.compile(r"final\s+answer\s+is\s*<<\s*(-?\d+)\s*>>", re.I)

def parse_steps(text, idx):
    """Returns list of step dicts (parsed or malformed) in text order."""
    steps = []
    for ln, line in enumerate(text.splitlines()):
        if DEF_START.match(line):
            st = dict(line=ln, ok=False, listed=False)
            m = HEAD.match(line)
            if m and m["sym"] == m["sym2"]:
                parts = [p.strip() for p in m["rest"].split("=")]
                st.update(name=m["name"], node=match_name(m["name"], idx), sym=m["sym"], parts=parts, ok=all(parts))
            steps.append(st)
        elif DEF_LISTED.match(line):
            steps.append(dict(line=ln, ok=False, listed=True))
    return steps

def run_strict(steps, item):
    """Executes steps in text order. Returns dict with sacc, pacc, step results."""
    env = {}            # symbol -> value mod 5 (model's own symbols)
    symnode = {}        # symbol -> node id (for dependency resolution)
    defs = {}           # node id -> list of (deps frozenset or None, value)
    sacc = bool(steps) and all(s["ok"] for s in steps)
    for s in steps:
        if not s["ok"]: continue
        parts = s["parts"]; vals = []
        try:
            for p in parts:
                v, used = evaluate(p, env)       # raises Bad on symbols not yet defined (the current symbol is not in env yet)
                vals.append(v)
                if p is parts[0]: s["used"] = used
            if len({v % MOD for v in vals}) != 1: sacc = False
            if not re.fullmatch(r"-?\d+", parts[-1]): sacc = False   # last part must be the bare numeric value
        except Bad:
            sacc = False
            s["bad"] = True
            try: s["used_names"] = names_in(parts[0])
            except Bad: s["used_names"] = None
            vals = None
        s["val"] = (vals[-1] % MOD) if vals else None
        if vals is not None:
            env[s["sym"]] = s["val"]
        elif env.get(s["sym"]) is None:
            pass
        if s["node"] is not None:
            deps = None
            if vals is not None:
                deps = frozenset(symnode[u] for u in s["used"] if u in symnode) if all(u in symnode for u in s["used"]) else None
            defs.setdefault(s["node"], []).append((deps, s["val"], s["sym"]))
        symnode[s["sym"]] = s["node"]   # may be None (entity not recognised): then it can never be a valid dependency
    return sacc, defs

def path_alignment(defs, item):
    """PAcc: every path node defined (first definition is used) with exactly the gold dependency set; irrelevant => mismatch."""
    nodes = item["nodes"]
    for n in nodes:
        if not n["path"]: continue
        if n["id"] not in defs: return False
        deps, val, sym = defs[n["id"]][0]
        if deps is None or deps != frozenset(n["ops"]): return False
    return True

# ---------------------------------------------------------------- lenient (format-agnostic) value extraction
NAME_RX = None
def name_rx(item):
    alts = "|".join(re.escape(G._name(n)).replace("\\ ", r"\s+") for n in item["nodes"])
    return re.compile(r"(?:the\s+number\s+of\s+)?(?:each\s+)?(?P<name>%s)" % alts, re.I)

SYM = r"[A-Za-z][A-Za-z0-9_]*"
CH_ATOM = r"(?:\d+|%s)" % SYM
# one expression piece: operands joined by operators or juxtaposition (2L, 2(D-C)), optional parens
CH_TERM = r"(?:\(\s*)*%s(?:\s*\))*" % CH_ATOM
CH_EXPR = r"-?\s*%s(?:\s*[-+*]\s*-?\s*%s|(?<=[0-9A-Za-z_)])(?=[A-Za-z(])%s)*" % (CH_TERM, CH_TERM, CH_TERM)
CHAIN = re.compile(r"(?<![A-Za-z0-9_])(?P<chain>(?:%s\s*=\s*)+-?\d+)(?![A-Za-z0-9_])(?!\s*[-+*/(])" % CH_EXPR)

def units_of(text):
    """Split into units: blank lines and lines starting with Let/Define/list marker/Therefore... begin a new unit."""
    out, cur = [], []
    start = re.compile(r"^\s*(?:Let\b|Define\b|[-*\u2022]\s|\d+[.)]\s|Therefore\b|Thus\b|Hence\b|So\b|Then\b)", re.I)
    for line in text.splitlines():
        if not line.strip():
            if cur: out.append("\n".join(cur)); cur = []
            continue
        if cur and start.match(line) and not re.match(r"^\s*Then\b", line, re.I): out.append("\n".join(cur)); cur = []
        cur.append(line)
    if cur: out.append("\n".join(cur))
    return out

def lenient_values(text, item):
    """Returns {node_id: value mod 5} for every node with a recognisable computed value (first occurrence wins), plus conflict flag."""
    t = norm_math(text)
    t = re.sub(r"(?i)the final answer is\s*<<.*", "", t)  # drop the final line (it is not a node value)
    nr = name_rx(item); idx = node_index(item)
    vals = {}; symmap = {}
    def put(nid, v):
        if nid is None: return
        vals.setdefault(nid, int(v) % MOD)
    def nid_of(nm): return match_name(nm, idx)
    NAME = nr.pattern
    num = r"-?\d+"
    patterns = [  # (regex, handler)
        (r"Let\s+(?P<s>%s)\s*=\s*(?P<v>%s)\s*(?:be|denote|represent)\s+%s" % (SYM, num, NAME), "sv"),
        (r"Let\s+(?P<s>%s)\s*(?:be|denote|represent)\s+%s" % (SYM, NAME), "s"),
        (r"Let\s+%s\s*(?:be|denote)\s*(?P<s>%s)\s*(?:=\s*(?P<v>%s))?" % (NAME, SYM, num), "s"),
        (r"Define\s+%s\s+as\s+(?P<s>%s)" % (NAME, SYM), "s"),
        (r"%s\s*\(\s*(?P<s>%s)\s*\)" % (NAME, SYM), "s"),
        (r"(?P<s>%s)\s*\(\s*%s\s*\)" % (SYM, NAME), "s"),
        (r"(?:^|[,;(]|\band\b)\s*(?P<s>%s)\s*=\s*(?P<v>%s)\s*(?:be|is|denotes|for)\s+%s" % (SYM, num, NAME), "sv"),
        (r"(?:\band|,)\s+(?P<s>%s)\s+%s" % (SYM, NAME), "s"),
    ]
    for pat, kind in patterns:
        for m in re.finditer(pat, t, re.I):
            nm = m.group("name")
            nid = nid_of(nm)
            if nid is None: continue
            s = m.group("s")
            if s.lower() in ("be", "as", "is", "and", "then", "so"): continue
            symmap.setdefault(s, nid)
            v = m.groupdict().get("v")
            if v is not None and re.fullmatch(num, v): put(nid, v)
    # "Let (D) be X, L its Language Lab" : "SYM its ROOM" -> same school as the previous mention
    last_school = None
    for m in re.finditer(r"%s|(?P<s>\b%s)\s+(?:its|their)\s+(?P<room>%s)" % (NAME, SYM, "|".join(G.ROOMS)), t, re.I):
        if m.group("name"):
            nid = nid_of(m.group("name")); last_school = item["nodes"][nid]["school"] if nid is not None else last_school
        elif last_school:
            full = f"{last_school}'s {m.group('room')}"
            nid = nid_of(full)
            if nid is not None: symmap.setdefault(m.group("s"), nid)
    # chains, per unit
    for u in (norm_math(x) for x in units_of(norm_quotes(re.sub(r"(?i)the final answer is\s*<<.*", "", text)))):
        ments = [(m.start(), nid_of(m.group("name"))) for m in nr.finditer(u)]
        first = ments[0][1] if ments else None
        for m in CHAIN.finditer(u):
            parts = [p.strip() for p in m.group("chain").split("=")]
            val = parts[-1]
            head = parts[0].lstrip("-( \t\n")
            if re.fullmatch(SYM, head) and head in symmap:
                put(symmap[head], val)
            elif re.fullmatch(SYM, head) and first is not None and head not in symmap:
                symmap[head] = first; put(first, val)
            elif first is not None:
                # bind to the mention nearest before the chain, falling back to the first of the unit
                before = [nid for pos, nid in ments if pos < m.start()]
                put(before[-1] if before else first, val)
    # direct statements: "NAME is 2", "NAME: 2", "NAME equals 2", "NAME be 1"
    for m in re.finditer(r"%s\s*(?:'s)?\s*(?:is|equals|be|has|:|=)\s*\**(?P<v>%s)\b(?!\s*(?:more|times|\*|[-+]|\)?\s*[A-Za-z]))" % (NAME, num), t, re.I):
        put(nid_of(m.group("name")), m.group("v"))
    return vals

# ---------------------------------------------------------------- scoring one response
def score(text, item):
    idx = node_index(item)
    steps = parse_steps(text, idx)
    sacc, defs = run_strict(steps, item)
    pacc = path_alignment(defs, item) if steps else False
    fin = FINAL_ANY.findall(text)
    eacc = bool(fin) and int(fin[-1]) == item["answer"]
    nonempty = [l for l in text.splitlines() if l.strip()]
    final_line_ok = bool(nonempty) and bool(FINAL_LINE.match(nonempty[-1]))
    path_ids = [n["id"] for n in item["nodes"] if n["path"]]
    all_ok_steps = all(s["ok"] for s in steps) if steps else False
    format_ok = final_line_ok and all(any(d for d in [defs.get(p)]) for p in path_ids) and all_ok_steps
    # lenient: strict stated values (when the step parsed) override, then extractor values
    lv = lenient_values(text, item)
    nodes_out = {}
    for p in path_ids:
        v = None; src = None
        if p in defs and defs[p][0][1] is not None: v, src = defs[p][0][1], "define"
        elif p in lv: v, src = lv[p], "lenient"
        nodes_out[p] = None if v is None else v
    gold = {p: item["nodes"][p]["val"] % MOD for p in path_ids}
    known = {p: v for p, v in nodes_out.items() if v is not None}
    if any(known[p] != gold[p] for p in known): lpv = False
    elif len(known) < len(path_ids): lpv = None
    else: lpv = True
    return dict(sacc=int(sacc), pacc=int(pacc), eacc=int(eacc), format_ok=bool(format_ok), lenient_path_values_correct=lpv,
                n_define_steps=len(steps), n_malformed_define=sum(1 for s in steps if not s["ok"]),
                final_line_ok=final_line_ok, lenient_node_values={str(k): v for k, v in nodes_out.items()},
                gold_node_values={str(k): v for k, v in gold.items()})

def main():
    con = sqlite3.connect("file:%s?immutable=1" % DB, uri=True)
    rows = con.execute("select model,item,m,text from responses where valid=1 order by model,item,m").fetchall()
    items = {}
    out = []
    for model, it, m, text in rows:
        if it not in items: items[it] = G.make_item(1000 + it)
        r = dict(model=model, item=it, m=m); r.update(score(text or "", items[it])); out.append(r)
    json.dump(out, open(os.path.join(HERE, "scores.json"), "w"), indent=1)
    print("scored", len(out))
    return out

if __name__ == "__main__":
    main()
