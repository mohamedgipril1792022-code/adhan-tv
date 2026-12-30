P=com.gipril.adhan
adb root; sleep 3; adb install -r -g app.apk; adb shell appops set $P SYSTEM_ALERT_WINDOW allow; rm -f w*.png
adb shell settings put system accelerometer_rotation 0; adb shell wm size 1920x1080; adb shell wm density 320; sleep 3
k(){ for x in "$@"; do adb shell input keyevent $x; sleep 1; done; }
s(){ adb exec-out screencap -p > w$1.png; }
say(){ adb shell "log -t adhan-radio '--- $1'"; }
adb logcat -c
adb shell am start -W -n $P/com.gipril.adhan.MainActivity; sleep 8; adb shell input keyevent 4; sleep 2; adb shell am start -W -n $P/com.gipril.adhan.MainActivity; sleep 4
k 22; k 19; k 19; s 1
say "OK on the strip"; k 23; s 2; sleep 14; s 3
say "home key"; k 3; sleep 20; say "20s in the background"; adb shell dumpsys media_session | grep -A12 radio | grep -E 'state=P' > audio.txt
adb shell am start -W -n $P/com.gipril.adhan.MainActivity; sleep 4; s 4
say "OK again"; k 23; sleep 2; s 5
k 20; k 21; k 21; k 19; s 6
say "play then adhan"; adb shell am start-foreground-service -n $P/com.gipril.adhan.RadioService -a toggle; sleep 12; adb shell am start-foreground-service -n $P/com.gipril.adhan.AdhanService --es name العصر; sleep 5
(cat audio.txt; adb logcat -d | grep -E 'adhan-radio|adhan-ui|FATAL| E AndroidRuntime' | tail -60) > log.txt; true
