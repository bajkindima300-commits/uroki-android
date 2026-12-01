from pathlib import Path
import re

gradle = Path("app-src/android/app/build.gradle")
if not gradle.exists():
    raise SystemExit("Expected Groovy app/build.gradle was not generated")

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
    match = re.search(r"android\\s*\\{", text)
    if not match:
        raise SystemExit("Could not locate android { block in app/build.gradle")
    pos = match.end()
    text = text[:pos] + block + text[pos:]

release_match = re.search(r"buildTypes\\s*\\{", text)
if not release_match:
    raise SystemExit("Could not locate buildTypes { block in app/build.gradle")
# Add signingConfig to the release build type only.
release_block = re.search(r"release\\s*\\{", text[release_match.end():])
if not release_block:
    raise SystemExit("Could not locate release { block under buildTypes")
start = release_match.end() + release_block.end()
# Find the matching closing brace for this release block.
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
body = text[start:i-1]
if "signingConfig" not in body:
    text = text[:i-1] + "\n            signingConfig signingConfigs.release\n        " + text[i-1:]
gradle.write_text(text, encoding="utf-8")
print("Configured release signing from environment-provided GitHub secrets.")
