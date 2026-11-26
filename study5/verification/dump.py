import importlib.util, sqlite3, sys
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]  # study5/
spec = importlib.util.spec_from_file_location("gsmdc", str(ROOT / "gsmdc.py"))
G = importlib.util.module_from_spec(spec); spec.loader.exec_module(G)
db = sqlite3.connect(f"file:{ROOT}/results/gsmdc.sqlite?immutable=1", uri=True)
for a in sys.argv[1:]:
    mo,i,m = a.split(":"); i=int(i); m=int(m)
    t = db.execute("SELECT text FROM responses WHERE valid=1 AND model=? AND item=? AND m=?",(mo,i,m)).fetchone()[0]
    it = G.make_item(1000+i)
    print("="*20, a); print("--- GOLD"); print(G.gold_text(it)); print("--- RESPONSE"); print(t)
    s=G.score(t,it); print("--- OURS", {k:s[k] for k in ("sacc","pacc","eacc","n_chunks","parsed","has_final")}); print("errors:", s["errors"])
