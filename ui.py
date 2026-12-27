import subprocess as S0,re,time,sys,html
class S:
    @staticmethod
    def run(c,**k):
        try: return S0.run(c,timeout=60,**k)
        except S0.TimeoutExpired:
            print('TIMEOUT',c[:6]); return S0.CompletedProcess(c,1,'' if k.get('text') else b'','')
P='com.gipril.adhan.phone'
def sh(c): return S.run(['adb','shell',c],capture_output=True,text=True,errors='replace').stdout
def shot(n): open('out/'+n+'.png','wb').write(S.run(['adb','exec-out','screencap','-p'],capture_output=True).stdout)
def dump():
    for _ in range(2):
        try: return html.unescape(D.dump_hierarchy()).replace('\n',' ')
        except Exception as e: print('DUMPERR',repr(e)[:100]); time.sleep(2)
    return ''
def find(d,x=None):
    m=re.search('(?:text|content-desc)="[^"]*'+d+r'[^"]*"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x or dump()); return list(map(int,m.groups())) if m else None
def tap(d,wait=3,long=False):
    a=find(d)
    if not a: print('NOTFOUND',d); return False
    x,y=(a[0]+a[2])//2,(a[1]+a[3])//2
    sh(f'input swipe {x} {y} {x} {y} 900' if long else f'input tap {x} {y}'); print('tap',d,a); time.sleep(wait); return True
def texts(n):
    print('TEXTS',n,[t for t in re.findall('(?:text|content-desc)="([^"]+)"',dump()) if not re.search('notification|signal|bars|Battery|Alarm|^Back$|Overview|^Home$',t)][:46])
def log(n,tags='adhan-ayah:I adhan-bar:I adhan-idx:I adhan-mushaf:I adhan-learn:I adhan-ui:I adhan-fit:I AndroidRuntime:E'):
    print('LOG',n); print('\n'.join(x[18:240] for x in S.run(['adb','logcat','-d','-s']+tags.split(),capture_output=True,text=True,errors='replace').stdout.splitlines() if 'onerow' not in x and 'juz lines' not in x)[-3500:]); sh('logcat -c')
def pref(f,k): print('PREF',k,re.findall(rf'<[^>]*name="{k}"[^>]*>[^<]*',sh(f'cat /data/data/{P}/shared_prefs/{f}.xml')))
def home(): sh(f'am start -n {P}/com.gipril.adhan.MainActivity --activity-clear-top'); time.sleep(4)
def act(a,ex=''): sh(f'am start -n {P}/com.gipril.adhan.{a} {ex}'); time.sleep(6)
def net(on): v='enable' if on else 'disable'; sh(f'svc wifi {v}; svc data {v}'); time.sleep(6)
def players(): print('PLAYERS',[l.strip()[:150] for l in sh('dumpsys audio').splitlines() if 'state:started' in l])
S.run(['adb','root']); time.sleep(4); S.run(['adb','wait-for-device'])
TV=sys.argv[1].startswith('t')
if TV: P='com.gipril.adhan'
print(S.run(['adb','install','tv.apk' if TV else 'app.apk'],capture_output=True,text=True).stdout)
for x in ('ACCESS_COARSE_LOCATION','ACCESS_FINE_LOCATION'): sh(f'pm grant {P} android.permission.{x}')
import uiautomator2 as u2
D=u2.connect(); D.settings['wait_timeout']=5; D.jsonrpc.setConfigurator({'waitForIdleTimeout':0,'waitForSelectorTimeout':0})
sh('setprop persist.sys.timezone Africa/Cairo; '+('wm size 1920x1080; wm density 213' if TV else 'wm size 1080x2400; wm density 420')); time.sleep(3)

def step(f):
    print('=====',f.__name__,flush=True)
    try: f()
    except Exception as e: print('EXC',repr(e)[:300])
    print('CRASH',[l[18:220] for l in S.run(['adb','logcat','-d','-s','AndroidRuntime:E','adhan-ui:E'],capture_output=True,text=True,errors='replace').stdout.splitlines() if not l.startswith('-')][:14])
def ed(t): D(className='android.widget.EditText').set_text(t); time.sleep(2)
def read():
    home(); time.sleep(4); tap('اقرأ المصحف',10); shot('a1-read'); texts('read')
    for _ in range(4): sh('input swipe 200 1000 950 1000 250'); time.sleep(3)
    shot('a2-after4'); texts('after 4'); sh('input tap 540 900'); time.sleep(2); shot('a3-tap'); players()
    sh('input swipe 540 900 540 900 900'); time.sleep(2); tap('الجزء',3); tap('السابع  ',5); shot('a4-juz7'); texts('juz7'); tap('وقفتي',5); shot('a5-mark')
    tap('القايمة',3); shot('a6-menu'); texts('menu'); sh('input keyevent 4'); time.sleep(1); tap('نص مريح',35); shot('a7-text'); tap('صفحة المصحف',6); shot('a8-back'); texts('back to page')
def look():
    act('QuranActivity'); time.sleep(3); tap('عرض صفحة سورة البقرة',9); shot('b1-look'); texts('look baqara')
    for _ in range(3): sh('input swipe 200 1000 950 1000 250'); time.sleep(3)
    sh('logcat -c'); tap('تشغيل',9); shot('b2-play'); texts('play after 3 turns'); log('play from page seen')
    tap('تكرار الآية',1); tap('إيقاف مؤقت',2); tap('تشغيل',2); texts('repeat kept'); log('resume in place'); tap('إيقاف مؤقت',1)
    tap('المنشاوي',3); shot('b3-who'); texts('reciters'); sh('input keyevent 4'); time.sleep(1)
    tap('تشغيل',5); sh(f'am start-foreground-service -n {P}/com.gipril.adhan.MushafDlService --ez all false --ei page 300'); time.sleep(1); print('NOTIFS',re.findall(r'pkg='+P+r' .*? id=(\d+)',sh('dumpsys notification')))
    net(False); time.sleep(3); tap('الآية التالية',2); tap('الآية التالية',1); shot('b4-offline'); time.sleep(4); texts('offline ayah'); log('offline ayah'); net(True)
def listen():
    sh(f'am force-stop {P}'); home(); tap('اسمع المصحف',7); shot('c1'); texts('listen'); tap('تشغيل سورة الفاتحة',10); shot('c2'); texts('playing'); players()
    tap('مجوّد',4); shot('c3'); tap('عبد الباسط',4); shot('c4'); tap('بحث عن سورة',2); ed('كهف'); shot('c5-search'); sh('input keyevent 4'); time.sleep(1); tap('بحث عن سورة',2)
    tap('تحميل سورة البقرة',1); shot('c6-dl'); tap('تحميل سورة البقرة',1); tap('تحميل الكل',3) or tap('كمّل التحميل',3); shot('c7-all'); sh('input keyevent 4'); time.sleep(1)
    net(False); tap('تشغيل سورة آل عمران',2); shot('c8-offline'); texts('offline'); net(True); tap('تشغيل سورة الفاتحة',8)
def learn():
    print('quran playing:'); players(); act('LearnSurahsActivity'); shot('d1'); texts('list'); tap('سورة الفاتحة',8); shot('d2'); print('learn playing:'); players()
    for _ in range(4): (D(description='اللي بعدها').click(), time.sleep(3))
    shot('d3'); tap('تكرار 3',1); D(description='سماع تاني').click(); time.sleep(3); shot('d4-rep'); texts('rep'); time.sleep(14); texts('after rep'); sh('input keyevent 4'); time.sleep(3); shot('d5-list'); texts('list')
    tap('سورة الفاتحة',4); texts('reopened'); sh('input keyevent 4'); time.sleep(2); pref('adhan_learn','a1')
    act('LearnActivity','--ei surah 2 --ei ayah 282'); time.sleep(4); shot('d6-long'); tap('آية ٢٨٢',4); shot('d7-panel')
    ed('الكتاب'); shot('d8-word'); texts('search word')
    ed('99999999999'); sh('input keyevent 66'); time.sleep(2); ed('255'); sh('input keyevent 66'); time.sleep(5); shot('d9-255'); texts('255')
def loff():
    act('LearnSurahsActivity'); ed('كوثر'); sh('input keyevent 4'); time.sleep(1); tap('تحميل سورة الكوثر',3); shot('e1'); D(text='حمّل').click(); time.sleep(10); shot('e2')
    sh(f'am force-stop {P}'); net(False); act('LearnActivity','--ei surah 108 --ei ayah 1'); time.sleep(5); shot('e3-offline'); texts('offline'); act('LearnActivity','--ei surah 110 --ei ayah 1'); time.sleep(3); texts('offline none'); net(True); time.sleep(8); D(description='سماع تاني').click(); time.sleep(6); texts('net back')
def big():
    sh(f'am force-stop {P}'); sh('settings put system font_scale 1.3; wm density 480'); time.sleep(3); act('QuranActivity'); shot('f1'); act('LearnActivity','--ei surah 2 --ei ayah 255'); time.sleep(3); shot('f2'); act('MushafActivity','--ei surah 114 --ei ayah 1'); time.sleep(4); shot('f3')
    sh('settings put system font_scale 1.0; wm size 720x1280; wm density 320'); time.sleep(3); act('QuranActivity'); shot('f4'); act('LearnSurahsActivity'); shot('f5'); act('MushafActivity'); time.sleep(4); shot('f6')
def foc():
    return [(re.search('content-desc="([^"]*)"',n).group(1) or re.search('text="([^"]*)"',n).group(1) or re.search('class="([^"]*)"',n).group(1)) for n in re.findall('<node[^>]*focused="true"[^>]*>',dump())]
def keys(*k):
    for i in k: sh(f'input keyevent {i}'); time.sleep(0.5)
def tvhome():
    home(); time.sleep(6); shot('t1-home'); print('focus',foc()); keys(19); print('up',foc()); keys(21); print('left',foc()); keys(23); time.sleep(3); shot('t2-edit'); print('edit focus',foc()); keys(19); print('up',foc()); keys(20); print('down',foc()); keys(23); time.sleep(2); print('after ok',foc()); shot('t3')
    for _ in range(5): keys(22); print('right',foc())
    keys(20,20,20,20,20); print('down',foc()); keys(21); print('left',foc())
def tvadhan():
    at=int(time.time()*1000)
    sh(f'am start -n {P}/com.gipril.adhan.AdhanActivity --es name المغرب --el at {at} --ez preview true'); time.sleep(5); shot('t4-adhan'); keys(4); time.sleep(2)
def tvread():
    act('MushafActivity'); time.sleep(25); shot('t5-read'); texts('tv read'); keys(20); print(foc()); keys(4)
def tvlook():
    act('MushafActivity','--ei surah 18 --ei ayah 1'); time.sleep(8); shot('t12-look'); keys(4)
def tvlisten():
    act('QuranActivity'); time.sleep(3); shot('t6-listen'); keys(20,20,20); print('d',foc()); keys(20); print('d',foc()); keys(20); print('d',foc()); keys(23); time.sleep(9); shot('t7-play'); keys(21); print('l',foc()); keys(21); print('l',foc()); keys(20); print('d',foc()); keys(22); print('r',foc()); keys(22); print('r',foc()); keys(20,20,20,20); print('d',foc()); shot('t7b'); keys(22); print('PLAYER',foc()); keys(19); print('back up',foc()); keys(19); print('u',foc()); keys(19); print('u',foc()); keys(19); print('u',foc()); keys(21); print('l',foc()); keys(23); time.sleep(3); shot('t8'); keys(4)
def tvlearn():
    act('LearnSurahsActivity'); shot('t9'); print('f',foc()); keys(20); print('d',foc()); keys(21); print('l',foc()); keys(22); print('r',foc()); act('LearnActivity','--ei surah 2 --ei ayah 255'); time.sleep(4); shot('t10'); print('f',foc()); keys(21); print('l',foc()); keys(23); time.sleep(2); keys(19); print('u',foc()); keys(19); print('u',foc()); keys(23); time.sleep(2); shot('t11-panel'); keys(4,4)

import random, collections
def nm(n):
    g=lambda k: re.search(k+'="([^"]*)"',n).group(1)
    s=(g('content-desc') or g('text') or g('class').split('.')[-1]).strip()
    s=re.sub('(تشغيل|تحميل|عرض صفحة|^)( ?)سورة .*',lambda m:(m.group(1)+' سورة *').strip(),s)
    if g('class').endswith('Button') and re.match(r'^\d+( |$)',s): s='آية رقم *'
    if g('class').endswith('EditText'): s='خانة البحث'
    return s[:40]
def state():
    x=dump(); ns=re.findall('<node[^>]*>',x)
    web=[n for n in ns if 'com.gipril.adhan' in n]
    act={nm(n) for n in web if ('clickable="true"' in n or 'class="android.widget.SeekBar"' in n) and 'enabled="true"' in n and 'class="android.view.View"' not in n and 'TextView' not in n.split('class="')[1][:30] and 'android.view.View"' not in n}
    f=[nm(n) for n in web if 'focused="true"' in n]
    g=[x for x in f if x!='WebView'] or f
    return act,(g[0] if g else None)
def crawl(title,steps=130):
    seen=collections.Counter(); allb=set(); edge=collections.defaultdict(dict); tries=collections.Counter()
    keys(20); a,cur=state(); allb|=a; pkg=0
    for _ in range(steps):
        seen[cur]+=1
        k=min((19,20,21,22),key=lambda q:(tries[(cur,q)],random.random())); tries[(cur,k)]+=1
        sh(f'input keyevent {k}'); time.sleep(0.25); a,nx=state(); allb|=a
        edge[cur].setdefault({19:'فوق',20:'تحت',21:'شمال',22:'يمين'}[k],nx); cur=nx
    print('CRAWL',title); print('  buttons',len(allb),'reached',len([b for b in allb if seen[b]])); print('  MISSED',sorted(b for b in allb if not seen[b])); print('  other focus',[s for s in seen if s not in allb])
    for s,e in edge.items(): print('   ',s,'=>',e)
def path(title,*ks):
    o=[]
    for k in ks: keys(k); o.append(state()[1])
    print('PATH',title,o)
U,W,L,R,OK,BK=19,20,21,22,23,4
def c_listen():
    act('QuranActivity'); time.sleep(3); crawl('اسمع من غير مشغل',70); sh(f'am force-stop {P}'); act('QuranActivity'); time.sleep(3)
    path('من الأول',W,U,U,U,U); path('المشايخ شمال',W,*[L]*11); path('المشايخ يمين',*[R]*11); path('الأنواع',W,L,L,L,R); path('السور',W,W,W,L,L,R,R); keys(OK); time.sleep(8); path('المشغل',R,L,L,L,R,R,R,R,W,L,R,U,U); shot('l1')
    path('رجوع من تحت',*[W]*12); path('زر الرجوع',BK,U,U)
def c_search():
    path('بحث',L,OK); time.sleep(2); keys(BK); time.sleep(1); print('visible',find('اسم السورة')); path('من البحث',W,U,U,U,W,W,W); shot('l4'); sh(f'am force-stop {P}')
def rtl():
    sh('settings put global debug.force_rtl 1; setprop debug.force_rtl 1; setprop debug.force_rtl true'); sh(f'am force-stop {P}')
def c_read():
    for q in (0,1):
        if q: rtl()
        act('MushafActivity'); time.sleep(20 if not q else 10); keys(W,U); path('اقرأ',W,*[L]*5,*[R]*6,*[L]*5,U)
        shot(f'r{q}1'); D(description='السورة').exists; path('خط',W); 
        D(text='A+').click() if D(text='A+').exists else None; keys(U)
        for _ in range(7): D(text='A+').click(); time.sleep(0.4)
        keys(U,U,U); shot(f'r{q}2'); path('تمرير مع خط كبير',W); shot(f'r{q}3'); path('كمان',W,W,W,U,U); shot(f'r{q}4')
        for _ in range(7): D(text='A−').click(); time.sleep(0.4)
        keys(BK); time.sleep(1); sh(f'am force-stop {P}')
        act('MushafActivity','--ei surah 18 --ei ayah 1'); time.sleep(8); keys(W,U); path('من اسمع',W,*[L]*10,*[R]*10,U); sh(f'am force-stop {P}')
def c_learn():
    for q in (0,1):
        if q: rtl()
        act('LearnActivity','--ei surah 2 --ei ayah 25'); time.sleep(6); keys(W); path('للقايمة',U,U,L,OK); time.sleep(2); path('القايمة',W,U,U); keys(*[U]*27); print('top',state()[1]); path('التابات',U,W,R,L,OK); time.sleep(2); print('grid',state()[1]); keys(U,U); path('الشبكة',U,U,W,W,W,W,W,R,L,L); print(foc()); keys(W); print(foc()); keys(L); print(foc()); shot(f'n{q}'); keys(BK); time.sleep(1); print('after close',state()[1]); path('السهم',L,R,W,L,R,R,W,L,L); sh(f'am force-stop {P}')
        act('LearnSurahsActivity'); time.sleep(3); keys(W); path('السور',U,U,U,W,W,W,L,L,R,W); shot(f'm{q}'); sh(f'am force-stop {P}')
def c_listen2():
    rtl(); act('QuranActivity'); time.sleep(3); keys(W); path('شمال',U,U,U,U,L,R,W,L,L,R,W,L,W,L,L,R,R); shot('q1')
for f in {'t3':(c_listen2,),'t4':(c_read,),'t5':(c_learn,)}[sys.argv[1]]: step(f)
