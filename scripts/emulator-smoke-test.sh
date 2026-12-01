#!/usr/bin/env bash
set -euxo pipefail

APK="app-src/android/app/build/outputs/apk/debug/app-debug.apk"
test -s "$APK"
adb install -r "$APK"

AAPT="$(find "$ANDROID_HOME/build-tools" -type f -name aapt | sort -V | tail -1)"
test -n "$AAPT"
PACKAGE="$("$AAPT" dump badging "$APK" | sed -n "s/^package: name='\\([^']*\\)'.*/\\1/p")"
test -n "$PACKAGE"
echo "Testing package: $PACKAGE"

adb shell monkey -p "$PACKAGE" -c android.intent.category.LAUNCHER 1
sleep 20
adb shell pidof "$PACKAGE"

# Exercise the notification receiver end-to-end on the emulator.
SDK="$(adb shell getprop ro.build.version.sdk | tr -d '\r')"
if [ "$SDK" -ge 33 ]; then
  adb shell pm grant "$PACKAGE" android.permission.POST_NOTIFICATIONS
fi
adb shell run-as "$PACKAGE" am broadcast --user 0 -n "$PACKAGE/com.bajkindima.uroki.UrokiNotificationReceiver" \
  -a com.bajkindima.uroki.NOTIFY --es title UrokiNotificationSmokeTest \
  --es body NotificationReceiverWorks --ei notification_id 314159
sleep 2
adb shell dumpsys notification --noredact > notification-dump.txt
adb logcat -d -v threadtime > notification-logcat.txt
grep -E "UrokiNotificationReceiver|NotificationService|FATAL EXCEPTION|SecurityException" notification-logcat.txt | tail -80 || true
grep -n -C 3 "com.bajkindima.uroki" notification-dump.txt | tail -80 || true
grep -q "Posted notification id=314159 active=1" notification-logcat.txt

adb logcat -d -v threadtime > emulator-logcat.txt
if grep -A12 "FATAL EXCEPTION" emulator-logcat.txt | grep -q "Process: $PACKAGE"; then
  echo "Application crashed during launch"
  exit 1
fi

# Open widget appearance settings and verify all primary controls are present.
adb shell am start -W -n "$PACKAGE/com.bajkindima.uroki.UrokiWidgetConfigActivity" --ei appWidgetId 1
sleep 3
adb shell uiautomator dump /sdcard/window.xml
adb pull /sdcard/window.xml widget-config.xml
grep -q "Оформление виджета" widget-config.xml
grep -qi "Сохранить оформление" widget-config.xml
grep -qi "Прозрачность" widget-config.xml
grep -qi "Скругление" widget-config.xml
grep -qi "Выбрать фотографию на фон" widget-config.xml

# Scroll to the bottom, locate the actual save button by its UI text and tap it.
adb shell input swipe 500 1500 500 450 450
sleep 1
adb shell uiautomator dump /sdcard/window.xml
adb pull /sdcard/window.xml widget-config.xml
read -r X Y < <(python3 - <<'PY'
import re
import xml.etree.ElementTree as ET
root=ET.parse("widget-config.xml").getroot()
for node in root.iter("node"):
    if "сохранить оформление" in node.attrib.get("text","").lower():
        m=re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]",node.attrib.get("bounds",""))
        if m:
            x1,y1,x2,y2=map(int,m.groups())
            print((x1+x2)//2,(y1+y2)//2)
            break
else:
    raise SystemExit("Save button not found in visible UI hierarchy")
PY
)
adb shell input tap "$X" "$Y"
sleep 2

# Verify that the Save action persisted the selected appearance values.
adb shell run-as "$PACKAGE" cat shared_prefs/uroki_widget.xml > widget-preferences.xml
grep -q 'name="widget_theme"' widget-preferences.xml
grep -q 'name="widget_opacity"' widget-preferences.xml
grep -q 'name="widget_radius"' widget-preferences.xml
adb shell pidof "$PACKAGE"

adb logcat -d -v threadtime > emulator-logcat.txt
if grep -A12 "FATAL EXCEPTION" emulator-logcat.txt | grep -q "Process: $PACKAGE"; then
  echo "Application crashed during widget appearance save"
  exit 1
fi

echo "Emulator smoke tests passed, including widget appearance save."
