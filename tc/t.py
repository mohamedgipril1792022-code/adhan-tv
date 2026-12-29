from math import *
import datetime as D
S=lambda x:sin(radians(x));C=lambda x:cos(radians(x))
def jul(y,m,d):
    if m<=2:y-=1;m+=12
    A=y//100;return floor(365.25*(y+4716))+floor(30.6001*(m+1))+d+2-A+A//4-1524.5
def sun(j):
    d=j-2451545.0;g=357.529+.98560028*d;q=(280.459+.98564736*d)%360;L=q+1.915*S(g)+.02*S(2*g);e=23.439-3.6e-7*d
    ra=(degrees(atan2(C(e)*S(L),C(L)))/15)%24
    return degrees(asin(S(e)*S(L))),q/15-ra
def times(lat,lng,y,m,d,tz):
    J=jul(y,m,d)-lng/360
    mid=lambda t:(12-sun(J+t)[1])%24
    def ang(a,t,s):
        dc=sun(J+t)[0];return mid(t)+s*degrees(acos((-S(a)-S(dc)*S(lat))/(C(dc)*C(lat))))/15
    dc=sun(J+13/24)[0];aa=-degrees(atan(1/(1+tan(radians(abs(lat-dc))))))
    h=[ang(19.5,5/24,-1),ang(.833,.25,-1),mid(.5),ang(aa,13/24,1),ang(.833,.75,1),ang(17.5,.75,1)]
    return [((x+tz-lng/15)%24)*60 for x in h]
f=lambda m:"%d:%02d:%02d"%(m//60,m%60,m*60%60)
import json,urllib.request,time
from collections import Counter
src=open('PT.java',encoding='utf-8').read()
import re
co=[(float(a),float(b)) for a,b in re.findall(r'\{(\d\d\.\d+), (\d\d\.\d+)\}',src)][:28]
N=["Fajr","Sunrise","Dhuhr","Asr","Maghrib","Isha"]
O=[Counter() for _ in N];W=[Counter() for _ in N];R=[[] for _ in N]
ext=[(30.0131,31.2089),(30.06,31.20),(29.9668,30.95),(30.05,31.34)]
for la,lo in co[:12:2]+ext:
  for mo in (1,3,6,9,12):
    for k in range(4):
        try:
            r=json.load(urllib.request.urlopen(urllib.request.Request(f"https://api.aladhan.com/v1/calendar/2026/{mo}?latitude={la}&longitude={lo}&method=5&timezonestring=Africa/Cairo",headers={'User-Agent':'adhan'}),timeout=30));break
        except Exception as e: print(e);time.sleep(5)
    for d in r['data']:
        g=d['date']['gregorian']['date'].split('-');y,m,dd=int(g[2]),int(g[1]),int(g[0])
        tz=3 if '(EEST)' in d['timings']['Fajr'] else 2
        t=times(la,lo,y,m,dd,tz)
        for i,n in enumerate(N):
            h,mi=d['timings'][n].split(' ')[0].split(':');q=int(h)*60+int(mi)
            O[i][ceil(t[i]+(i==2)-1e-6)-q]+=1;W[i][floor(t[i]+.5)-q]+=1;R[i].append(t[i]-q)
        if mo==12 and dd in(28,29) and (la,lo) in ext+[co[0]]: print(la,lo,dd,[d['timings'][n][:5] for n in N],[f(x) for x in t])
    time.sleep(1)
for i,n in enumerate(N):print(n,'old',dict(O[i]),'new',dict(W[i]),'range',round(min(R[i]),2),round(max(R[i]),2))
