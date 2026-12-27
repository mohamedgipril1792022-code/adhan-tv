import re,json,subprocess as S,concurrent.futures as C,urllib.request as U
J='src/android/app/src/main/java/com/gipril/adhan/'
rd=lambda f:open(J+f,encoding='utf8').read()
q=rd('QuranService.java'); a=rd('AyahAudio.java'); l=rd('LearnActivity.java')
cnt=[int(x) for x in re.search(r'COUNT = \{([^}]+)\}',l).group(1).replace('\n','').split(',')]
def head(u):
    for i in range(3):
        try:
            r=U.urlopen(U.Request(u,method='HEAD',headers={'User-Agent':'Mozilla/5.0'}),timeout=25); return r.status,int(r.headers.get('Content-Length') or -1)
        except U.HTTPError as e: 
            if e.code in(404,403,410): return e.code,0
            err=e.code
        except Exception as e: err=str(e)[:60]
    return err,0
def run(us):
    with C.ThreadPoolExecutor(8) as p: return dict(zip(us,p.map(head,us)))
for m in re.findall(r'\{"(\w+)", "[^"]+", "([^"]+/r\d)", "(\d+)"\}',q):
    r=run([f'https://cdn.mp3quran.net/audio/{m[1]}/{n:03d}.mp3' for n in range(1,115)])
    print('PACK',m[0],'bad',[(u[-7:-4],v[0]) for u,v in r.items() if v[0]!=200],'small',[(u[-7:-4],v[1]) for u,v in r.items() if v[0]==200 and v[1]<20000],'MB',sum(v[1] for v in r.values())//1048576,'app says',m[2],flush=True)
seen=set()
for f in re.findall(r'\{"\w+", "([^"/]+)"\}',a):
    if f in seen: continue
    seen.add(f)
    us=[f'https://everyayah.com/data/{f}/{s+1:03d}{x:03d}.mp3' for s in range(114) for x in {1,(cnt[s]+1)//2,cnt[s]}]
    r=run(us); print('AYAH',f,len(us),'bad',[(u[-10:-4],v[0]) for u,v in r.items() if v[0]!=200][:40],'tiny',[(u[-10:-4],v[1]) for u,v in r.items() if v[0]==200 and v[1]<2500][:20],flush=True)
us=[f'https://verses.quran.com/Minshawi/Murattal/mp3/{s:03d}{x:03d}.mp3' for s in range(1,115) for x in range(1,cnt[s-1]+1) if s in(1,2,20,36,55) or s>=74]
r=run(us); print('LEARN',len(us),'bad',[(u[-10:-4],v[0]) for u,v in r.items() if v[0]!=200],'under10000',[(u[-10:-4],v[1]) for u,v in r.items() if v[0]==200 and v[1]<=10000],flush=True)
def get(u): return json.load(U.urlopen(U.Request(u,headers={'User-Agent':'Mozilla/5.0'}),timeout=40))
norm=lambda t: re.sub('[\u064B-\u0652\u0670\u06D6-\u06ED\u0640]','',t).translate(str.maketrans('أإآٱىة','ااااىه'.replace('ى','ي')))
for s in (1,2,26,112):
    v=get(f'https://api.quran.com/api/v4/verses/by_chapter/{s}?fields=text_uthmani&per_page=300&language=ar')['verses']; print('API',s,'got',len(v),'want',cnt[s-1])
    if s in(1,2):
        T=[norm(x['text_uthmani']) for x in v]
        for w in ('العالمين','مالك','الصراط','الكتاب','الصلاة','الحي القيوم','السماوات','ملك'): print('SEARCH',s,w,sum(norm(w) in t for t in T))
v=get('https://api.quran.com/api/v4/verses/by_chapter/2?per_page=300&fields=text_qpc_hafs,page_number,verse_key&words=false')['verses']; print('API hafs',len(v),v[0].get('text_qpc_hafs','')[:20])
