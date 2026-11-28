import json,re,sys,unicodedata,os
S=sys.argv[1]; Q=sys.argv[2]
def strip(t):
    t=''.join(c for c in t if not unicodedata.category(c).startswith('M') and c not in 'ـ')
    return t.replace('ٱ','ا').replace('أ','ا').replace('إ','ا').replace('آ','ا')
ar={}
for l in open(Q,encoding='utf-8'):
    if l.startswith('A\t'):
        p=l.rstrip('\n').split('\t'); ar[(int(p[2]),int(p[3]))]=strip(p[-1])
assert len(ar)==6236,len(ar)
# name: arabic regex, per-language regex (lowercased text)
N={
 'Ismail':(r'اسمعيل|اسماعيل',{'tg':r'исмоил','ru':r'исмаил','uz':r'исмоил|ismoil','tr':r'ismail','en':r'ishmael|ismail|isma\'il'}),
 'Israil':(r'اسرءيل|اسرائيل',{'tg':r'исроил','ru':r'исраил|израил','uz':r'исроил|isroil','tr':r'israil','en':r'israel|isra\'il'}),
 'Ishaq':(r'اسحق|اسحاق',{'tg':r'исҳоқ','ru':r'исхак|исаак','uz':r'исҳоқ|ishoq','tr':r'ishak','en':r'isaac|ishaq'}),
 'Ibrahim':(r'ابرهيم|ابراهيم',{'tg':r'иброҳим','ru':r'ибрахим|ибрагим|авраам','uz':r'иброҳим|ibrohim','tr':r'ibrahim','en':r'abraham|ibrahim'}),
 'Musa':(r'(^|\s)(و|ف|ل|ب|يا|ي)?موسى',{'tg':r'мусо','ru':r'\\bмус[аеуыо]\\b|моисе','uz':r'мусо|muso','tr':r'musa','en':r'moses|musa'}),
 'Isa':(r'عيسى',{'tg':r'\\bисо\\b','ru':r'\\bис[аеуы]\\b|иисус','uz':r'\\b(ийсо|исо|iyso|iso)\\b','tr':r'\\bisa\\b','en':r'jesus|\\bisa\\b'}),
 'Harun':(r'هرون|هارون',{'tg':r'ҳорун','ru':r'харун|аарон','uz':r'ҳорун|horun','tr':r'harun','en':r'aaron|harun'}),
 'Yusuf':(r'يوسف',{'tg':r'юсуф','ru':r'юсуф|иосиф','uz':r'юсуф|yusuf','tr':r'yusuf','en':r'joseph|yusuf'}),
 'Yaqub':(r'يعقوب',{'tg':r'яъ?қуб','ru':r'иаков|[йя]а?куб','uz':r'яъқуб|ya.?qub','tr':r'yakub|yakup|yâkub|ya\'kub','en':r'jacob|ya.?qub'}),
 'Harun_Haman':(r'هامن|هامان',{'tg':r'ҳомон|ҳомон','ru':r'хаман|гаман','uz':r'ҳомон|homon','tr':r'hâmân|haman','en':r'haman'}),
 'Sulayman':(r'سليمن|سليمان',{'tg':r'сулаймон','ru':r'сулейман|соломон','uz':r'сулаймон|sulaymon','tr':r'süleyman','en':r'solomon|sulayman'}),
 'Dawud':(r'داود|داوود',{'tg':r'довуд|довуд','ru':r'дауд|давуд|давид','uz':r'довуд|dovud','tr':r'davud|dâvûd','en':r'david|dawud'}),
 'Nuh':(r'(^|\s)(و|ل|ب|يا|ي)?نوح',{'tg':r'нуҳ','ru':r'нух|ноя|ной','uz':r'нуҳ|nuh','tr':r'nuh','en':r'noah|nuh'}),
 'Lut':(r'(^|\s)(و|ل|ب|ف)?(ءال)?لوط',{'tg':r'лут','ru':r'лут','uz':r'лут|lut','tr':r'lût|lut','en':r'\blot\b|lut'}),
 'Yunus':(r'يونس',{'tg':r'юнус','ru':r'юнус|иона','uz':r'юнус|yunus','tr':r'yunus','en':r'jonah|yunus'}),
 'Zakariya':(r'زكريا',{'tg':r'закариё','ru':r'закари','uz':r'закариё|zakariyo','tr':r'zekeriya','en':r'zechariah|zakariya'}),
 'Maryam':(r'مريم',{'tg':r'марям|маръям','ru':r'марь?ям|марии|мария','uz':r'марям|maryam','tr':r'meryem','en':r'mary|maryam'}),
 'Firawn':(r'فرعون',{'tg':r'фиръавн|фирӯън|фиравн','ru':r'фараон|фираун','uz':r'фиръавн|fir.?avn','tr':r'firavun|fir\'avn','en':r'pharaoh'}),
}
CONF=[('Ismail','Israil'),('Ishaq','Ismail'),('Ishaq','Israil'),('Musa','Isa'),('Harun','Harun_Haman'),('Yunus','Yusuf'),('Yaqub','Yusuf')]
def norm(t):
    t=t.lower()
    t=''.join(c for c in unicodedata.normalize('NFD',t) if not unicodedata.category(c).startswith('M'))
    return re.sub("[‘’'ʼ`ʻ]",'',t)
def load(path):
    b=os.path.basename(path)
    if path.endswith('.tsv'):
        d={}
        for l in open(path,encoding='utf-8'):
            p=l.rstrip('\n').split('\t')
            if len(p)>=3 and p[0].isdigit(): d[(int(p[0]),int(p[1]))]=p[2]
        return d
    j=json.load(open(path))
    if 'data' in j: return {(s['number'],a['numberInSurah']):a['text'] for s in j['data']['surahs'] for a in s['ayahs']}
    keys=sorted(ar.keys())
    return {k:re.sub('<[^>]+>','',t['text']) for k,t in zip(keys,j['translations'])}
for path,lang in [a.split('=') for a in sys.argv[3:]]:
    tr=load(path); missing=[];extra=[];swap=[]
    for k,a in ar.items():
        t=norm(tr.get(k,''))
        has={n:bool(re.search(v[0],a)) for n,v in N.items()}
        got={n:bool(re.search(v[1][lang],t)) for n,v in N.items()}
        for x,y in CONF:
            for p,q in ((x,y),(y,x)):
                if has[p] and not got[p] and got[q] and not has[q]: swap.append((k,p,q))
        for n in N:
            if has[n] and not got[n]: missing.append((k,n))
    print(f'## {os.path.basename(path)} ({lang}) ayahs={len(tr)} missing_name={len(missing)} SWAPS={len(swap)}')
    for k,p,q in swap: print('   SWAP',f'{k[0]}:{k[1]}',f'arabic={p}',f'translation_has={q}',tr[k][:160].replace('\n',' '))
