from pathlib import Path
import shutil

root = Path("app-src/android/app/src/main")
java_src = Path("android-widget/src/main/java/com/bajkindima/uroki")
java_dst = root / "java/com/bajkindima/uroki"
java_dst.mkdir(parents=True, exist_ok=True)
for name in ("MainActivity.java", "ScheduleWidgetPlugin.java", "UrokiWidgetProvider.java"):
    shutil.copy2(java_src / name, java_dst / name)

for rel in ("res/layout/uroki_widget.xml", "res/xml/uroki_widget_info.xml", "res/drawable/widget_lesson_bg.xml"):
    target = root / rel
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(Path("android-widget/src/main") / rel, target)

manifest = root / "AndroidManifest.xml"
xml = manifest.read_text(encoding="utf-8")
permission = '    <uses-permission android:name="android.permission.INTERNET" />\n'
if "android.permission.INTERNET" not in xml:
    xml = xml.replace("<application", permission + "    <application", 1)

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
if "UrokiWidgetProvider" not in xml:
    xml = xml.replace("</application>", receiver + "\n    </application>")
manifest.write_text(xml, encoding="utf-8")
print("Injected screenshot-style native lesson widget, weather and JSON export plugin.")
