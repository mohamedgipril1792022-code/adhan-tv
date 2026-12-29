P=com.gipril.adhan.phone
adb root; sleep 3; adb install -r -g app.apk; adb shell appwidget grantbind --package $P --user 0; rm -f w*.png
adb shell appops set $P SYSTEM_ALERT_WINDOW allow
cat > t.py <<'PY'
import sys,re,subprocess as S
S.run("adb shell uiautomator dump /sdcard/u.xml; adb pull /sdcard/u.xml u.xml",shell=True,capture_output=True)
x=open("u.xml",encoding="utf-8").read(); ok=0
for m in re.finditer(r'content-desc="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x):
    if sys.argv[1] in m[1]:
        a=list(map(int,m.groups()[1:])); S.run(f"adb shell input tap {(a[0]+a[2])//2} {(a[1]+a[3])//2}",shell=True); print("tap",m[1],a); ok=1; break
if not ok: print("not found",sys.argv[1],re.findall(r'content-desc="([^"]+)"',x))
PY
say(){ adb shell "log -t adhan-radio '--- $1'"; }
adb logcat -c
say "first address broken"; adb shell am force-stop $P; adb shell am start -W -n $P/com.gipril.adhan.WT --ez host true --ez bad true; sleep 6; adb exec-out screencap -p > w4.png
adb shell input tap 700 470; sleep 2; adb exec-out screencap -p > w1.png; sleep 16; adb exec-out screencap -p > w5.png
say "stop from the widget"; adb shell input tap 700 470; sleep 3; adb exec-out screencap -p > w6.png
(adb logcat -d | grep -E 'adhan-radio|adhan-widget|adhan-ui|FATAL|com.gipril.*Exception| E AndroidRuntime' | tail -60) > log.txt; true
