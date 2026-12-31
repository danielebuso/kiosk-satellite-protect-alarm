#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
version=${1:-0.0.0}
python3 card.py
python3 "${SDK:?Set SDK to the plugin SDK checkout}/tools/build.py" . --android-platform 35 --version "$version"
python3 tests/check_package.py "$version"
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
cp="${JSON_JAR:?Set JSON_JAR to an org.json jar}:dist/kiosk-plugin-sdk-1.jar:$ANDROID_HOME/platforms/android-35/android.jar"
javac --release 8 -encoding UTF-8 -cp "$cp" -d "$classes" src/protect/*.java tests/AlarmTest.java tests/ReviewKiosk.java
java -ea -cp "$classes:$cp" protect.AlarmTest
java -ea -cp "$classes:$cp" protect.ReviewKiosk
