# Build and test

Use JDK 21, Python 3, Android platform 35 and build tools 35.0.0. Point `ANDROID_HOME` at the Android SDK. The plugin uses the Kiosk SDK revision below and `org.json:json:20240303` for local JVM tests. Run from the repository root.

```sh
git clone https://github.com/jxlarrea/kiosk-satellite-plugins.git ../kiosk-sdk
export SDK="$(cd ../kiosk-sdk && pwd)"
git -C "$SDK" checkout --detach 1e72929e13a0d6ba0d0d63f4109077f374ed6939
export JSON_JAR="$(mktemp -d)/json.jar"
curl -fsSL https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar -o "$JSON_JAR"
echo "3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed  $JSON_JAR" | shasum -a 256 -c -
bash tests/build.sh 1.0.0
```

The build uses only Android Build Tools 35.0.0, even when newer versions are installed. Run `sdkmanager 'platforms;android-35' 'build-tools;35.0.0'` if the required tools are missing.

The script regenerates both card templates, compiles the Android plugin, checks the release files and runs the JVM tests with simulated HA data. Omit the version to use the development version `0.0.0`. The source manifest stays unchanged. After modifying `card.py`, include the updated files under `assets/cards`.

## Add a language

1. Copy `languages/en.json` to a new file, for example `languages/es.json`. Set `name` to the language’s own name.
2. Translate `card` and `strings`, preserving placeholders and spacing. Add the same `name` to the `language` options in `kiosk-satellite-plugin.json`.
3. Run the build above. It checks the keys, regenerates the cards and builds the Java dictionary.

Commit the new language file, the manifest and the updated templates in `assets/cards`. The build generates `Translations.java` locally. Keep Plugin Manager labels in English.

## Flutter tests

Use a disposable [Kiosk Satellite 2026.12.27 checkout](https://github.com/jxlarrea/kiosk-satellite/tree/2026.12.27/app) with dependencies installed. Set `APP` to the absolute path of its `app` directory.

```sh
export ALARM_PLUGIN="$PWD"
export ALARM_OUTPUT="$(mktemp -d)"
cp tests/panel_test.dart "$APP/test/panel_test.dart"
(cd "$APP" && flutter test --no-pub test/panel_test.dart)
```

The widget tests render the dashboard in four skins, each in light and dark mode. Set `ALARM_OUTPUT` to save screenshots. Check the overlays separately on a test device.

## Releases

**Build and release** runs on pull requests, pushes to main, manual runs and published releases. A branch build creates test artifacts only. A release tag supplies the plugin version. After a release is published, Actions builds and attaches `kiosk-satellite-plugin.json`, the ZIP and its SHA-256 file. A manual run on the existing tag retries that upload. Only the upload job has write permission.

Wait for the upload to finish before sharing a release link. The [Kiosk repository installer](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/creating-plugins.md#repository-and-release) requires a stable release with all three files uploaded by GitHub Actions.
