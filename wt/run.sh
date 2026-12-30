P=com.gipril.adhan
adb root; sleep 3; adb install -r -g app.apk; adb shell appops set $P SYSTEM_ALERT_WINDOW allow; rm -f w*.png
adb shell settings put system accelerometer_rotation 0; adb shell wm size 1920x1080; adb shell wm density 260; sleep 3
k(){ for x in "$@"; do adb shell input keyevent $x; sleep 1; done; }
s(){ adb exec-out screencap -p > w$1.png; }
say(){ adb shell "log -t adhan-radio '--- $1'"; }
adb logcat -c
adb shell am start -W -n $P/com.gipril.adhan.MainActivity; sleep 10
cat > f.py <<'PY'
import re,subprocess as S,sys
S.run("adb shell rm -f /sdcard/u.xml; rm -f u.xml; adb shell uiautomator dump /sdcard/u.xml; adb pull /sdcard/u.xml u.xml",shell=True,capture_output=True)
try: x=open("u.xml",encoding="utf-8").read()
except OSError: x=""
n=[m for m in re.findall(r"<node[^>]*>",x) if 'focused="true"' in m]
d=" | ".join(re.search(r'content-desc="([^"]*)"',m)[1] for m in n) or "none"
print(sys.argv[1],"->",d)
PY
g(){ k $1; python3 f.py "$2" >> focus.txt; }
rm -f focus.txt; k 21 20 20 20 20 20; python3 f.py "bottom row" >> focus.txt
g 22 right; g 22 right; s 1; g 22 right; g 19 up; s 2
say "OK on the strip"; k 23; sleep 15; s 3; python3 f.py "after OK" >> focus.txt
say "home key"; k 3; sleep 20; say "20s in the background"; adb shell dumpsys media_session | grep -A12 radio | grep -E 'state=P' >> focus.txt
adb shell am start -W -n $P/com.gipril.adhan.MainActivity; sleep 4; python3 f.py "back in the app" >> focus.txt; s 4
g 20 "down from radio"; g 19 "up"; g 21 "left from radio"; g 22 "right back"; g 19 "up"; g 20 down; g 19 up
s 5; say "OK again"; k 23; sleep 2; s 6
say "play then adhan"; adb shell am start-foreground-service -n $P/com.gipril.adhan.RadioService -a toggle; sleep 12; adb shell am start-foreground-service -n $P/com.gipril.adhan.AdhanService --es name العصر; sleep 5
(cat focus.txt; adb logcat -d | grep -E 'adhan-radio|adhan-ui|FATAL| E AndroidRuntime' | tail -60) > log.txt; true
