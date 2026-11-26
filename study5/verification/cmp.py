import importlib.util, json, sqlite3, sys, collections
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]  # study5/
spec = importlib.util.spec_from_file_location("gsmdc", str(ROOT / "gsmdc.py"))
G = importlib.util.module_from_spec(spec); spec.loader.exec_module(G)
db = sqlite3.connect(f"file:{ROOT}/results/gsmdc.sqlite?immutable=1", uri=True)
rows = {(mo,i,m):t for mo,i,m,t in db.execute("SELECT model,item,m,text FROM responses WHERE valid=1")}
print("rows", len(rows))
ind = {(r["model"],r["item"],r["m"]):r for r in json.load(open(sys.argv[1]))}
print("indep", len(ind), "keys equal", set(ind)==set(rows))
ours = {}
for k,t in rows.items():
    s = G.score(t, G.make_item(1000+k[1])); s["format_ok"] = s["parsed"]>=5 and s["has_final"]; ours[k]=s
json.dump({f"{k[0]}|{k[1]}|{k[2]}":{x:(int(v) if isinstance(v,bool) else v) for x,v in s.items()} for k,s in ours.items()}, open(sys.argv[2],"w"))
agree = collections.Counter(); tot = collections.Counter(); dis=[]
for k in sorted(rows):
    for met in ("sacc","pacc","eacc","format_ok"):
        a, b = int(ours[k][met]), int(ind[k][met])
        tot[(k[0],met,k[2])]+=1; agree[(k[0],met,k[2])]+= a==b
        if a!=b: dis.append((k,met,a,b))
for key in sorted(tot): print(key, f"{agree[key]}/{tot[key]}")
print(len(dis))
for d in dis: print(d, "ours errors:", ours[d[0]]["errors"][:3], "| ind:", {x:ind[d[0]][x] for x in ("n_define_steps","n_malformed_define","final_line_ok","lenient_path_values_correct")})
