from pathlib import Path
import shutil

root = Path("app-src/android/app/src/main")
java_src = Path("android-widget/src/main/java/com/bajkindima/uroki")
java_dst = root / "java/com/bajkindima/uroki"
java_dst.mkdir(parents=True, exist_ok=True)
for name in ("MainActivity.java", "ScheduleWidgetPlugin.java", "UrokiWidgetProvider.java", "UrokiWidgetConfigActivity.java",
             "NotificationScheduler.java", "ScheduleNotificationsPlugin.java", "UrokiNotificationReceiver.java"):
    shutil.copy2(java_src / name, java_dst / name)

for rel in ("res/layout/uroki_widget.xml", "res/xml/uroki_widget_info.xml", "res/drawable/widget_lesson_bg.xml"):
    target = root / rel
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(Path("android-widget/src/main") / rel, target)

manifest = root / "AndroidManifest.xml"
xml = manifest.read_text(encoding="utf-8")
permissions = [
    '    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />',
    '    <uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />',
    '    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />'
]
for permission in permissions:
    marker = permission.split('"')[1]
    if marker not in xml:
        xml = xml.replace("<application", permission + "\n    <application", 1)

receiver = """
        <receiver
            android:name=".UrokiWidgetProvider"
            android:exported="true"
            android:label="Уроки">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
            </intent-filter>
            <meta-data
                android:name="android.appwidget.provider"
                android:resource="@xml/uroki_widget_info" />
        </receiver>
"""
config_activity = """
        <activity
            android:name=".UrokiWidgetConfigActivity"
            android:exported="true"
            android:label="Оформление виджета" />
"""
notification_receiver = """
        <receiver
            android:name=".UrokiNotificationReceiver"
            android:enabled="true"
            android:exported="false">
            <intent-filter>
                <action android:name="android.intent.action.BOOT_COMPLETED" />
                <action android:name="android.intent.action.MY_PACKAGE_REPLACED" />
                <action android:name="android.intent.action.TIME_SET" />
                <action android:name="android.intent.action.TIMEZONE_CHANGED" />
            </intent-filter>
        </receiver>
"""
if "UrokiWidgetConfigActivity" not in xml:
    xml = xml.replace("</application>", config_activity + "\n    </application>")
if "UrokiWidgetProvider" not in xml:
    xml = xml.replace("</application>", receiver + "\n    </application>")
if "UrokiNotificationReceiver" not in xml:
    xml = xml.replace("</application>", notification_receiver + "\n    </application>")
manifest.write_text(xml, encoding="utf-8")
print("Injected widget and configurable Android notifications with boot rescheduling.")
