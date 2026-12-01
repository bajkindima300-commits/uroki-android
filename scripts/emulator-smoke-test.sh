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

adb logcat -d -v threadtime > emulator-logcat.txt
if grep -A12 "FATAL EXCEPTION" emulator-logcat.txt | grep -q "Process: $PACKAGE"; then
  echo "Application crashed during launch"
  exit 1
fi

adb shell am start -W -n "$PACKAGE/com.bajkindima.uroki.UrokiWidgetConfigActivity" --ei appWidgetId 1
sleep 3
adb shell uiautomator dump /sdcard/window.xml
adb pull /sdcard/window.xml widget-config.xml
grep -q "Оформление виджета" widget-config.xml
grep -qi "Сохранить оформление" widget-config.xml

adb shell input keyevent 4
echo "Emulator smoke tests passed."
