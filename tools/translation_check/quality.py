import json,re,sys,os,unicodedata,statistics
sys.path.insert(0,os.path.dirname(__file__))
Q=sys.argv[1]
ar={}
for l in open(Q,encoding='utf-8'):
    if l.startswith('A\t'):
        p=l.rstrip('\n').split('\t'); ar[(int(p[2]),int(p[3]))]=p[-1]
def load(path):
    if path.endswith('.tsv'):
        d={}
        for l in open(path,encoding='utf-8'):
            p=l.rstrip('\n').split('\t')
            if len(p)>=3 and p[0].isdigit(): d[(int(p[0]),int(p[1]))]=p[2]
        return d
    j=json.load(open(path))
    if 'data' in j: return {(s['number'],a['numberInSurah']):a['text'] for s in j['data']['surahs'] for a in s['ayahs']}
    return {k:re.sub('<[^>]+>','',t['text']) for k,t in zip(sorted(ar),j['translations'])}
FOREIGN={'tg':'ўғқҳ'[0:1],'ru':'ӯҳқғҷӣўәөүұ','uz':'ӯҷӣ'}
for arg in sys.argv[2:]:
    path,lang=arg.split('=')
    t=load(path); keys=sorted(ar)
    empty=[k for k in keys if len(t.get(k,'').strip())<2]
    dup=[k for a,k in zip(keys,keys[1:]) if t.get(a)==t.get(k) and len(t.get(k,''))>20]
    comm=[k for k in keys if '[[' in t.get(k,'') or ']]' in t.get(k,'')]
    numpref=[k for k in keys if re.match(r'^\s*\(?\d+[\).]\s',t.get(k,''))]
    html=[k for k in keys if re.search(r'<|&[a-z]+;|\{|\}',t.get(k,''))]
    lat=[]; cyr=[]
    for k in keys:
        s=t.get(k,'')
        if lang in('ru','tg') and re.search(r'[a-zA-Z]{2,}',re.sub(r'\[\d+\]','',s)): lat.append(k)
        if lang in('en','tr') and re.search(r'[а-яА-Я]',s): cyr.append(k)
    foreign=[k for k in keys if lang in FOREIGN and any(c in t.get(k,'').lower() for c in FOREIGN[lang])]
    r=[len(t.get(k,''))/max(1,len(ar[k])) for k in keys]; med=statistics.median(r)
    short=[k for k,x in zip(keys,r) if x<med*0.25 and len(ar[k])>40]
    f=lambda L:f"{len(L)} {[f'{a}:{b}' for a,b in L[:8]]}"
    print(f"## {os.path.basename(path)} ({lang})\n  empty {f(empty)}\n  same-as-previous {f(dup)}\n  number-prefix {f(numpref)}\n  markup {f(html)}\n  markup [[...]] - explained by renderer (TranslationCommentary; ru.muntahab only) {f(comm)}\n  latin-in-cyrillic {f(lat)}\n  cyrillic-in-latin {f(cyr)}\n  wrong-alphabet-letters {f(foreign)}\n  too-short {f(short)}")
