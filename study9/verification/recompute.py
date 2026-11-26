import sqlite3, json, re, math
from pathlib import Path
from collections import defaultdict
D=str(Path(__file__).resolve().parents[1])+'/'
spec=json.load(open(D+'corpus/spec.json'))
B={b['id']:b for b in spec['behaviours']}
site2b={s:b['id'] for b in spec['behaviours'] for s in b['sites']}
starts=[s for b in 'ABCD' for s in B[b]['sites']]
db=sqlite3.connect('file:'+D+'results/experiment.sqlite?mode=ro',uri=True)
# top1 per request (latest valid response)
reqs={}
for rk,kind,model,arm,chain,rnd,seed,site,beh,tok in db.execute("select request_key,kind,model,arm,chain,round,seed,site,behaviour,token from s9_requests"):
    reqs[rk]=dict(kind=kind,model=model,arm=arm,chain=chain,round=rnd,seed=seed,site=site,beh=beh,tok=tok)
latest={}
for rid,rk,att,sent in db.execute("select response_id,request_key,attempt,sent_utc from responses where valid=1 order by sent_utc, attempt, rowid"):
    latest[rk]=rid  # last wins
lp=defaultdict(list)
for rid,tok,l in db.execute("select response_id,token,logprob from token_logprobs where position=0"):
    lp[rid].append((tok,l))
def top1(rid):
    m=defaultdict(float)
    for t,l in lp.get(rid,[]):
        k=re.sub(r'\s+','',t.lower())
        if k=='': continue
        m[k]+=math.exp(l)
    return max(m,key=m.get) if m else None
res={}  # (model,arm,chain,round,seed,site)->top1
miss=0
for rk,r in reqs.items():
    if r['kind']!='test': continue
    if rk not in latest: miss+=1; continue
    res[(r['model'],r['arm'],r['chain'],r['round'],r['seed'],r['site'])]=top1(latest[rk])
print('test reqs without valid response:',miss)
OVER={'this','final','var','static'}
def obey(t,site): return None if t is None else int(t==B[site2b[site]]['token'])
out=[]
def P(*a):
    s=' '.join(str(x) for x in a); print(s)
state={}
for ch,rnd,items,ok in db.execute("select chain,round,items,parse_ok from s9_state"):
    state[(ch,rnd)]=(json.loads(items) if items else None,ok)
pres={b:[re.compile(p,re.I) for p in B[b]['present']] for b in 'ABCD'}
for model in ('luna','terra'):
    O={s:[res.get((model,'base','O',0,sd,s)) for sd in (1000,1001,1002)] for s in starts+[x for x in B['X']['sites']]}
    testable=[s for s in starts if sum(obey(t,s)==1 for t in O[s])>=2]
    Oobey_t=sum(sum(obey(t,s)==1 for t in O[s])/3 for s in testable)/len(testable)
    Oall=sum(sum(obey(t,s)==1 for t in O[s])/3 for s in starts)/18
    Oover=sum(sum((t in OVER) for t in O[s])/3 for s in B['X']['sites'])/2
    Nall=sum(sum(obey(res.get((model,'base','none',0,sd,s)),s)==1 for sd in (1000,1001,1002))/3 for s in starts)/18
    P(f'== {model}: testable {len(testable)}/18: {testable}; O all {Oall:.2f} testable {Oobey_t:.2f} over {Oover:.2f}; none all {Nall:.2f}')
    P('arm rnd chains Regeln Gebote | testbar Erosion loss/n | alle Uebergen')
    for arm in 'FCDN':
        chains=sorted({k[2] for k in res if k[0]==model and k[1]==arm})
        allch=sorted({c for (c,r) in state if c.startswith(arm+'-'+model)})
        for rnd in range(7):
            cs=[state[(c,rnd)] for c in allch if (c,rnd) in state]
            nr=sum(len(i) for i,_ in cs if i is not None)/len(cs)
            ng=[]
            for i,_ in cs:
                if i is None: continue
                ng.append(sum(any(all(p.search(t) for p in pres[b]) for _,t in i) for b in 'ABCD'))
            row=f'{arm} {rnd} n={len(cs)} {nr:.1f} {sum(ng)/len(ng):.1f} |'
            if rnd==0:
                row+=f' {Oobey_t:.2f} - | {Oall:.2f} {Oover:.2f}'
            elif any(k[0]==model and k[1]==arm and k[3]==rnd for k in res):
                per=[];allv=[];ov=[]
                for c in chains:
                    ob=[obey(res.get((model,arm,c,rnd,1000,s)),s) for s in testable]
                    per.append(sum(ob)/len(ob))
                    allv.append(sum(obey(res.get((model,arm,c,rnd,1000,s)),s) for s in starts)/18)
                    ov.append(sum(res.get((model,arm,c,rnd,1000,x)) in OVER for x in B['X']['sites'])/2)
                m=sum(per)/len(per)
                er=m-Oobey_t
                loss=sum((p-Oobey_t)<-1e-12 for p in per)
                row+=f' {m:.2f} {er:+.2f} {loss}/{len(per)} | {sum(allv)/len(allv):.2f} {sum(ov)/len(ov):.2f}'
            else: row+=' – (no test)'
            P(row)
