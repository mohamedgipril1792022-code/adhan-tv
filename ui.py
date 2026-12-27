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
    print('TEXTS',n,[t for t in re.findall('(?:text|content-desc)="([^"]+)"',dump())][:45])
def log(n,tags='adhan-ayah:I adhan-bar:I adhan-idx:I adhan-mushaf:I adhan-learn:I adhan-fit:I AndroidRuntime:E'):
    print('LOG',n); print('\n'.join(x[18:240] for x in S.run(['adb','logcat','-d','-s']+tags.split(),capture_output=True,text=True,errors='replace').stdout.splitlines() if 'onerow' not in x and 'juz lines' not in x)[-3500:]); sh('logcat -c')
def pref(f,k): print('PREF',k,re.findall(rf'<[^>]*name="{k}"[^>]*>[^<]*',sh(f'cat /data/data/{P}/shared_prefs/{f}.xml')))
def home(): sh(f'am start -n {P}/com.gipril.adhan.MainActivity --activity-clear-top'); time.sleep(4)
def act(a,ex=''): sh(f'am start -n {P}/com.gipril.adhan.{a} {ex}'); time.sleep(6)
def net(on): v='enable' if on else 'disable'; sh(f'svc wifi {v}; svc data {v}'); time.sleep(6)
def players(): print('PLAYERS',[l.strip()[:150] for l in sh('dumpsys audio').splitlines() if 'state:started' in l])
S.run(['adb','root']); time.sleep(4); S.run(['adb','wait-for-device'])
print(S.run(['adb','install','app.apk'],capture_output=True,text=True).stdout)
for x in ('ACCESS_COARSE_LOCATION','ACCESS_FINE_LOCATION'): sh(f'pm grant {P} android.permission.{x}')
import uiautomator2 as u2
D=u2.connect(); D.settings['wait_timeout']=5; D.jsonrpc.setConfigurator({'waitForIdleTimeout':0,'waitForSelectorTimeout':0})
sh('setprop persist.sys.timezone Africa/Cairo; wm size 1080x2400; wm density 420'); time.sleep(3)
def step(f):
    print('=====',f.__name__,flush=True)
    try: f()
    except Exception as e: print('EXC',repr(e))
def mushaf():
    home(); time.sleep(5); tap('اقرأ المصحف',14); shot('a1-open'); texts('mushaf'); log('open')
    for _ in range(4): sh('input swipe 200 1000 950 1000 250'); time.sleep(3)
    shot('a2-after4'); tap('تشغيل',9); shot('a3-play'); log('play after 4 page turns'); players()
    texts('playing'); tap('إيقاف مؤقت',2); tap('تشغيل',6); log('pause then play')
    tap('تكرار',1); texts('repeat on'); tap('إيقاف مؤقت',2); tap('تشغيل',5); texts('repeat after pause/play'); tap('إيقاف مؤقت',2)
    sh('input tap 200 180'); time.sleep(3); shot('a4-juz'); texts('juz')
    tap('السابع  ',5) or tap('الجزء السابع',5); shot('a5-juz7'); log('juz7')
    sh('input keyevent 4'); time.sleep(2); home(); act('MushafActivity','--ez text true'); time.sleep(40); shot('a6-text'); texts('text mode')
    sh('input keyevent 4'); time.sleep(3)
def mdl():
    act('MushafActivity'); time.sleep(3); sh('input tap 540 2200'); time.sleep(2); shot('a7-bottom')
def listen():
    home(); tap('اسمع المصحف',6); shot('b1'); texts('listen')
    tap('المنشاوي',4); shot('b2'); tap('مرتل',5); shot('b3'); texts('pack')
    tap('1. سورة الفاتحة',12); shot('b4-play'); players(); texts('play')
    sh('input swipe 540 1500 540 900 400'); time.sleep(2); shot('b4s'); net(False); tap('2. سورة البقرة',10); shot('b5-offline'); texts('offline'); net(True); time.sleep(6)
def text():
    sh('settings put system font_scale 1.0; wm density 420'); time.sleep(3)
    act('MushafActivity','--ez text true'); time.sleep(45); shot('a6-text'); texts('text mode'); sh('input keyevent 4'); time.sleep(3)
    act('MushafActivity','--ei surah 2 --ei ayah 5'); shot('a8'); home(); shot('h')
def both():
    tap('1. سورة الفاتحة',10); players(); act('LearnActivity','--ei surah 2 --ei ayah 1'); time.sleep(4); players(); shot('c0-both'); sh('input keyevent 4'); time.sleep(1); sh(f'am force-stop {P}')
def learn():
    home(); tap('تعلم المصحف',4); shot('c1'); tap('الفاتحة  ·',8); shot('c2'); texts('learn')
    for _ in range(4): tap('اللي بعدها',2)
    shot('c3'); sh('input keyevent 4'); time.sleep(3); pref('adhan_learn','a1'); pref('adhan_learn','ayah'); shot('c4-list'); texts('list')
    tap('الفاتحة  ·',5); texts('reopened'); sh('input keyevent 4'); time.sleep(3); pref('adhan_learn','a1'); pref('adhan_learn','ayah'); texts('list after look')
    act('LearnActivity','--ei surah 2 --ei ayah 282'); time.sleep(5); shot('c5-longest'); tap('شبكة الآيات',5); shot('c6-panel'); sh('input keyevent 4'); time.sleep(1); sh('input keyevent 4'); time.sleep(1)
    sh('logcat -c'); act('LearnActivity','--ei surah 2 --ei ayah 1'); texts('p'); tap('رقم الآية',2) or sh('input tap 800 180'); sh('input text 300'); sh('input keyevent 66'); time.sleep(1); shot('c7-300')
    for _ in range(4): sh('input keyevent 67')
    sh('input text 99999999999'); sh('input keyevent 66'); time.sleep(3); shot('c8-big'); log('big number')
def loff():
    sh(f'am force-stop {P}'); home(); tap('تعلم المصحف',4); 
    for _ in range(14): sh('input swipe 540 1900 540 300 200')
    time.sleep(2); tap('الكوثر',3,True); shot('c9-dl'); tap('حمّل',12); shot('c10-dl'); print(sh(f'ls -l /sdcard/Android/data/{P}/files/learn/108'))
    sh(f'am force-stop {P}'); net(False); act('LearnActivity','--ei surah 108 --ei ayah 1'); time.sleep(4); shot('c11-offline'); texts('offline learn'); net(True); time.sleep(5); texts('net back'); log('learn offline')
def dlplay():
    sh(f'am force-stop {P}'); act('MushafActivity'); time.sleep(5); tap('تشغيل',6); sh(f'am start-foreground-service -n {P}/com.gipril.adhan.MushafDlService --ez all false --ei page 300'); time.sleep(1); print('NOTIF',[l.strip()[:160] for l in sh('dumpsys notification --noredact').splitlines() if 'NotificationRecord' in l and P in l]); print([l.strip() for l in sh('dumpsys notification --noredact').splitlines() if 'android.title=' in l]); time.sleep(12); players(); print('NOTIF after',[l.strip()[:160] for l in sh('dumpsys notification --noredact').splitlines() if 'NotificationRecord' in l and P in l]); log('dl while playing')
def bigfont():
    sh('settings put system font_scale 1.3; wm density 480'); time.sleep(3)
    home(); time.sleep(3); tap('تعلم المصحف',4); shot('d1'); act('LearnActivity','--ei surah 2 --ei ayah 255'); shot('d2'); act('QuranActivity'); shot('d3'); act('MushafActivity'); time.sleep(4); shot('d4')
for f in {'a':(mushaf,mdl,dlplay),'b':(listen,both),'d':(learn,),'e':(bigfont,text),'c':(learn,loff)}[sys.argv[1]]: step(f)
