from pathlib import Path
import re

repo_root = Path(__file__).resolve().parent.parent
gradle = repo_root / "app-src" / "android" / "app" / "build.gradle"
if not gradle.exists():
    raise SystemExit(f"Expected Gradle file was not generated: {gradle}")

text = gradle.read_text(encoding="utf-8")
if "signingConfigs" not in text:
    block = """
    signingConfigs {
        release {
            storeFile file(System.getenv("UROKI_KEYSTORE_PATH"))
            storePassword System.getenv("UROKI_KEYSTORE_PASSWORD")
            keyAlias System.getenv("UROKI_KEY_ALIAS")
            keyPassword System.getenv("UROKI_KEY_PASSWORD")
        }
    }

"""
    match = re.search(r"android\s*\{", text)
    if not match:
        raise SystemExit("Could not locate android { block in app/build.gradle")
    text = text[:match.end()] + block + text[match.end():]

build_types = re.search(r"buildTypes\s*\{", text)
if not build_types:
    raise SystemExit("Could not locate buildTypes { block in app/build.gradle")
release = re.search(r"release\s*\{", text[build_types.end():])
if not release:
    raise SystemExit("Could not locate release { block under buildTypes")

start = build_types.end() + release.end()
depth = 1
i = start
while i < len(text) and depth:
    if text[i] == "{":
        depth += 1
    elif text[i] == "}":
        depth -= 1
    i += 1
if depth:
    raise SystemExit("Unbalanced release build type block")

body = text[start:i - 1]
if "signingConfig" not in body:
    text = text[:i - 1] + "\n            signingConfig signingConfigs.release\n        " + text[i - 1:]

gradle.write_text(text, encoding="utf-8")
print("Configured release signing from environment-provided GitHub secrets.")
