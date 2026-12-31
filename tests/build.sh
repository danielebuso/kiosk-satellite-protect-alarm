#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
version=${1:-0.0.0}
android=$(cd "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK}" && pwd)
tools=35.0.0
if [[ ! -x "$android/build-tools/$tools/d8" || ! -f "$android/platforms/android-35/android.jar" ]]; then
    echo "Install Android platform 35 and Build Tools $tools with sdkmanager." >&2
    exit 1
fi

# The Kiosk SDK selects the newest D8 it can see. Expose just this version.
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
classes="$tmp/classes"
mkdir -p "$classes" "$tmp/build-tools"
ln -s "$android/build-tools/$tools" "$tmp/build-tools/$tools"
ln -s "$android/platforms" "$tmp/platforms"

python3 card.py
ANDROID_HOME="$tmp" ANDROID_SDK_ROOT="$tmp" python3 "${SDK:?Set SDK to the plugin SDK checkout}/tools/build.py" . --android-platform 35 --version "$version"
python3 tests/check_package.py "$version"
cp="${JSON_JAR:?Set JSON_JAR to an org.json jar}:dist/kiosk-plugin-sdk-1.jar:$ANDROID_HOME/platforms/android-35/android.jar"
javac --release 8 -encoding UTF-8 -cp "$cp" -d "$classes" src/protect/*.java tests/AlarmTest.java tests/ReviewKiosk.java
java -ea -cp "$classes:$cp" protect.AlarmTest
java -ea -cp "$classes:$cp" protect.ReviewKiosk
