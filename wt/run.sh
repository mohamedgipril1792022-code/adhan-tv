P=com.gipril.adhan.phone
adb root; sleep 3; adb install -r -g app.apk
adb shell settings put system time_12_24 12; adb shell settings put global auto_time 0; adb shell setprop persist.sys.timezone Africa/Cairo; adb shell cmd alarm set-timezone Africa/Cairo
adb logcat -c
adb shell am start -W -n $P/com.gipril.adhan.WT; sleep 6; adb exec-out screencap -p > w1.png
adb shell am force-stop $P; adb shell am start -W -n $P/com.gipril.adhan.WT --ez long true; sleep 5; adb exec-out screencap -p > w2.png
adb shell am force-stop $P; adb shell setprop persist.sys.locale ar-EG; adb shell "stop; start"; sleep 45; adb wait-for-device; sleep 15
adb shell input keyevent 82
adb shell am start -W -n $P/com.gipril.adhan.WT; sleep 6; adb exec-out screencap -p > w3.png
adb shell appwidget grantbind --package $P --user 0
adb shell "TZ=Africa/Cairo date 122923592026.10"; sleep 1
adb shell am force-stop $P; adb shell am start -W -n $P/com.gipril.adhan.WT --ez host true; sleep 8; adb exec-out screencap -p > w4.png; adb shell dumpsys alarm | grep -B1 -A4 WIDGET_DAY | head -20 > log.txt
sleep 60; adb exec-out screencap -p > w5.png
adb shell date >> log.txt; adb logcat -d | grep -E ' wt |adhan-widget|FATAL|AndroidRuntime|RemoteViews' | tail -60 >> log.txt; true
