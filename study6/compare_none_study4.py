import importlib.util, sqlite3, statistics as st
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]  # repository root
spec = importlib.util.spec_from_file_location("a", str(ROOT / "analyze.py")); A = importlib.util.module_from_spec(spec); spec.loader.exec_module(A)
def vals(s, route):
    db = sqlite3.connect(f"{ROOT}/study{s}/results/experiment.sqlite"); out = {}
    for rid, sc, v, site, gold in db.execute(f"select r.response_id, q.scenario, q.variant, q.site, q.gold from responses r join s{s}_requests q using(request_key) join requests x using(request_key) where r.valid=1 and q.condition='none' and q.cls!='syntax' and x.route=?", (route,)):
        m = A.measure([t for t in db.execute("select token, logprob from token_logprobs where response_id=? and position=0 order by rank", (rid,)) if t[1] > -9000], gold)
        out[(sc, v, site)] = (m["logit"], m["hit"])
    return out
for route in ("gpt-5.6-luna", "gpt-6.1-terra"):
    a, b = vals(4, route), vals(6, route); keys = sorted(set(a) & set(b))
    for var in ("D0", "D4"):
        k = [x for x in keys if x[1] == var]
        d = [b[x][0] - a[x][0] for x in k]
        print(route, var, len(k), "mean4 %.2f mean6 %.2f" % (st.mean(a[x][0] for x in k), st.mean(b[x][0] for x in k)), "meandiff %.2f absdiff %.2f maxabs %.2f" % (st.mean(d), st.mean(map(abs, d)), max(map(abs, d))), "hit4", sum(a[x][1] for x in k), "hit6", sum(b[x][1] for x in k), "same<0.05:", sum(abs(x) < 0.05 for x in d))
a, b = vals(4, "gpt-5.6-luna"), vals(6, "gpt-5.6-luna")
for var in ("D0","D4"):
    k=[x for x in a if x[1]==var]
    print(var, "study6 lower than study4:", sum(b[x][0] < a[x][0] for x in k), "higher:", sum(b[x][0] > a[x][0] for x in k), "of", len(k))
