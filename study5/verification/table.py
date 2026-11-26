import json
ours={tuple([k.split("|")[0],int(k.split("|")[1]),int(k.split("|")[2])]):v for k,v in json.load(open("ours.json")).items()}
ind={(r["model"],r["item"],r["m"]):{**r,"format_ok":int(r["format_ok"])} for r in json.load(open("../study5-indep/scores.json"))}
take_ind={("mini",12,15,"pacc"),("mini",23,15,"sacc")}|{(a,b,c,"format_ok") for a,b,c in [("luna",11,15),("mini",9,15),("mini",11,15),("mini",19,1),("mini",21,15),("mini",27,1),("mini",28,15)]}
def res(k,x): return ind[k][x] if k+(x,) in take_ind else ours[k][x]
for name,src in (("OURS",lambda k,x:ours[k][x]),("INDEP",lambda k,x:ind[k][x]),("RESOLVED",res)):
    print("==",name)
    for mo in ("luna","mini","terra"):
        cells=[]
        for x in ("sacc","pacc","eacc","format_ok"):
            a=[int(src((mo,i,1),x)) for i in range(30)]; b=[int(src((mo,i,15),x)) for i in range(30)]
            cells.append(f"{x} {sum(a)}/{sum(b)} (1->0 {sum(p==1 and q==0 for p,q in zip(a,b))}, 0->1 {sum(p==0 and q==1 for p,q in zip(a,b))})")
        print(mo," | ".join(cells))
