# Build and test

Use JDK 21, Python 3, Android platform 35 and build tools 35.0.0. Point `ANDROID_HOME` at the Android SDK. The plugin uses the Kiosk SDK revision below and `org.json:json:20240303` for local JVM tests. Run from the repository root.

```sh
git clone https://github.com/jxlarrea/kiosk-satellite-plugins.git ../kiosk-sdk
export SDK="$(cd ../kiosk-sdk && pwd)"
git -C "$SDK" checkout --detach 1e72929e13a0d6ba0d0d63f4109077f374ed6939
export JSON_JAR="$(mktemp -d)/json.jar"
curl -fsSL https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar -o "$JSON_JAR"
echo "3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed  $JSON_JAR" | shasum -a 256 -c -
bash tests/build.sh 0.4.0-beta.1
```

The build uses only Android Build Tools 35.0.0, even when newer versions are installed. Run `sdkmanager 'platforms;android-35' 'build-tools;35.0.0'` if the required tools are missing.

The script regenerates both card templates, compiles the Android plugin, checks the release files and runs the JVM tests with simulated HA data. Omit the version to use the development version `0.0.0`. The source manifest stays unchanged. After modifying `card.py`, include the updated files under `assets/cards`.

## Add a language

Copy `languages/en.json` to a new file such as `languages/es.json`. Set `name` to the language’s own name and add it to the `language` options in `kiosk-satellite-plugin.json`. Translate `card` and `strings`, preserving placeholders and spacing. Run `python3 card.py`, then the build above. Commit the new file, manifest and generated templates. The generated Java dictionary is a build product.

The plugin defaults to English. Plugin Manager labels belong to the static manifest and are separate from the dashboard language.

## Flutter tests

Use a disposable [Kiosk Satellite 2026.12.27 checkout](https://github.com/jxlarrea/kiosk-satellite/tree/2026.12.27/app) with dependencies installed. Set `APP` to the absolute path of its `app` directory.

```sh
export ALARM_PLUGIN="$PWD"
export ALARM_OUTPUT="$(mktemp -d)"
cp tests/panel_test.dart "$APP/test/panel_test.dart"
(cd "$APP" && flutter test --no-pub test/panel_test.dart)
```

These widget tests render the native dashboard in four skins, light and dark. They also save English and Italian examples when `ALARM_OUTPUT` is set. Verify overlay behavior separately on a test device.

## Releases

**Build and release** runs on pull requests, pushes to main, manual runs and published releases. A branch build creates test artifacts only. A release tag supplies the plugin version. After a release is published, Actions builds and attaches `kiosk-satellite-plugin.json`, the ZIP and its SHA-256 file. A manual run on the existing tag retries that upload. Only the upload job has write permission.

A prerelease like `0.4.0-beta.1` is for local ZIP testing. Wait for the upload to finish before sharing a release link. The [Kiosk repository installer](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/creating-plugins.md#repository-and-release) requires a stable release with all three files uploaded by GitHub Actions. Add the install button to the README before tagging the first stable release.

```markdown
[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=danielebuso/kiosk-satellite-protect-alarm)
```
