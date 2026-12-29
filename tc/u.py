import json,urllib.request,time,re,subprocess
from collections import Counter
src=open('tc/j/com/gipril/adhan/PrayerTimes.java',encoding='utf-8').read()
co=[(float(a),float(b)) for a,b in re.findall(r'\{(\d\d\.\d+), (\d\d\.\d+)\}',src)][:28]+[(30.06,31.20),(29.9668,30.95)]
N=["Fajr","Sunrise","Dhuhr","Asr","Maghrib","Isha"];I=[];Q=[]
for la,lo in co:
  for y,mo in ((2026,12),(2027,2),(2027,4),(2027,6),(2027,8),(2027,10)):
    for k in range(5):
        try: r=json.load(urllib.request.urlopen(urllib.request.Request(f"https://api.aladhan.com/v1/calendar/{y}/{mo}?latitude={la}&longitude={lo}&method=5&timezonestring=Africa/Cairo",headers={'User-Agent':'adhan'}),timeout=30));break
        except Exception as e: time.sleep(5)
    for d in r['data']:
        g=d['date']['gregorian']['date'].split('-');I.append(f"{la} {lo} {int(g[2])} {int(g[1])} {int(g[0])}")
        Q.append([int(x[:2])*60+int(x[3:5]) for x in (d['timings'][n] for n in N)])
    time.sleep(.5)
o=subprocess.run(['java','-cp','out','com.gipril.adhan.T'],input='\n'.join(I),capture_output=True,text=True,check=True).stdout.split('\n')
C=[Counter() for _ in N]
for l,q in zip(o,Q):
    for i,v in enumerate(l.split()): C[i][int(v)-q[i]]+=1
print('RESULT days',len(Q),{n:dict(c) for n,c in zip(N,C)})
