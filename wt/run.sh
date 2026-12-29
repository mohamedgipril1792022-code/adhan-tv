P=com.gipril.adhan.phone
adb install -r -g app.apk; adb logcat -c; rm -f w*.png; n=0
for a in "" "--ez long true" "--ez tall true" "--ez tall true --ez long true"; do n=$((n+1)); adb shell am force-stop $P; adb shell am start -W -n $P/com.gipril.adhan.WT $a; sleep 4; adb exec-out screencap -p > w$n.png; done
adb logcat -d | grep -E 'adhan-widget|FATAL|RemoteViews|Caused' | tail -30 > log.txt; true
