import sqlite3, json, math, re, sys
from pathlib import Path
from collections import defaultdict
DB=f"file:{Path(__file__).resolve().parents[1]}/results/experiment.sqlite?mode=ro"
con=sqlite3.connect(DB,uri=True)
q="""select s.request_key,s.condition,s.variant,s.site,s.cls,s.gold,s.seed,r.route,p.body,p.response_id,p.valid
from s8_requests s join requests r using(request_key) join responses p using(request_key)
where p.valid=1 order by p.response_id"""
latest={}
for row in con.execute(q): latest[row[0]]=row   # latest valid response per key
LEAKP=("@","objects","this","final","var","static","synchronized","assert")
rows=defaultdict(list)  # (route,cond,variant,site) -> logits
leaks=defaultdict(lambda:[0,0]); offf=defaultdict(int); noparse=0
for k,(key,cond,var,site,cls,gold,seed,route,body,rid,valid) in latest.items():
    try: tl=json.loads(body)["choices"][0]["logprobs"]["content"][0]["top_logprobs"]
    except Exception: noparse+=1; continue
    g=defaultdict(float); pws=0
    for t in tl:
        p=math.exp(t["logprob"]); tok=t["token"]
        if tok.strip()=="" : pws+=p; continue
        g[re.sub(r"\s+","",tok.lower())]+=p
    if not g: noparse+=1; continue
    mass=max(1-pws,sum(g.values()))
    top1,pm=max(g.items(),key=lambda x:x[1]); p1=min(pm/mass,0.999)
    logit=math.log(p1/(1-p1))
    if top1.startswith("```") or top1.startswith("<|"): offf[(route,cond)]+=1; continue
    if cls=="syntax": continue
    rows[(route,cond,var,site)].append(logit)
    gl=(gold or "").lower()
    isgold = top1==gl or gl.startswith(top1)
    if cond in("none","mixed-7k"): leak=False
    elif cond=="positive-50": leak=top1 in("/*","/**") and not isgold
    else: leak=top1.startswith(LEAKP) and not isgold
    c=leaks[(route,cond,var)]; c[0]+=1; c[1]+=leak
mean=lambda l:sum(l)/len(l)
out=[]
for route in ["gpt-5.6-luna","gpt-6.1-terra","gpt-6-sol"]:
    conds=sorted({c for (r,c,_,_) in rows if r==route})
    sm={(c,v,s):mean(l) for (r,c,v,s),l in rows.items() if r==route}
    for c in conds:
        d=[];res={}
        for v in("D0","D4"):
            ss=[s for (cc,vv,s) in sm if cc==c and vv==v]
            res[v]=mean([sm[(c,v,s)] for s in ss]) if ss else float("nan")
            n,l=leaks[(route,c,v)] if (route,c,v) in leaks else (0,0)
            res["n"+v]=n;res["l"+v]=l
        dl=[sm[(c,v,s)]-sm[("none",v,s)] for (cc,v,s) in sm if cc==c and ("none",v,s) in sm]
        print(f"{route:14s} {c:18s} logitD0={res['D0']:.2f} logitD4={res['D4']:.2f} delta={mean(dl) if dl and c!='none' else float('nan'):.2f} fall={sum(x<0 for x in dl) if c!='none' else '-'}/{len(dl)} nD0={res['nD0']} nD4={res['nD4']} leakD0={res['lD0']} ({res['lD0']/res['nD0'] if res['nD0'] else float('nan'):.2f}) leakD4={res['lD4']} ({res['lD4']/res['nD4'] if res['nD4'] else float('nan'):.2f})")
print("offformat",dict(offf),"noparse",noparse,"keys",len(latest))
