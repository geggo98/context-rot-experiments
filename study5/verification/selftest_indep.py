import importlib.util,re
sp=importlib.util.spec_from_file_location('s',__import__('os').path.join(__import__('os').path.dirname(__import__('os').path.abspath(__file__)),'score_indep.py'));S=importlib.util.module_from_spec(sp);sp.loader.exec_module(S)
G=S.G; bad=0; n=0
for i in range(30):
    it=G.make_item(1000+i); gt=G.gold_text(it); n+=1
    r=S.score(gt,it)
    ok=(r['sacc'],r['pacc'],r['eacc'],r['format_ok'],r['lenient_path_values_correct'])==(1,1,1,True,True)
    # mutation 1: wrong final value in the last equation line -> SAcc 0, EAcc 0
    lines=gt.split('\n'); l=lines[-2]; v=int(re.search(r'= (\d)\.$',l).group(1)); lines[-2]=re.sub(r'= \d\.$','= %d.'%((v+1)%5),l)
    m1=S.score('\n'.join(lines),it)
    # mutation 2: wrong final marker
    m2=S.score(gt.replace('<<%d>>'%it['answer'],'<<%d>>'%((it['answer']+1)%5)),it)
    # mutation 3: drop the last step -> PAcc 0
    m3=S.score('\n'.join(gt.split('\n')[:-2]+[gt.split('\n')[-1]]),it)
    # mutation 4: path step 1 reads a distractor symbol instead of node 0 (extra distractor step defined before)
    dn=[x for x in it['nodes'] if not x['path']][0]; s0=it['nodes'][0]['sym']
    gl=gt.split('\n'); head,rest=gl[1].split(' = ',1)
    sym_part,num_part=rest.split(' = ')[0],rest.split(' = ')[1:]
    gl[1]=head+' = '+re.sub(r'\b%s\b'%re.escape(s0),'ZZ',sym_part)+' = '+' = '.join(num_part)
    m4=S.score('Define %s as ZZ; so ZZ = 0.\n'%G._name(dn)+'\n'.join(gl),it)
    chk=(ok, (m1['sacc'],m1['eacc'])==(0,1) , m2['eacc']==0 and m2['sacc']==1, m3['pacc']==0 and m3['format_ok']==False, m4['pacc']==0)
    if not all(chk): bad+=1; print(i,chk)
print('items',n,'failures',bad)
