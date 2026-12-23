# Building Slabwork

## You need

- JDK 17 or newer (built here with 21)
- For Android: the Android SDK with `platforms;android-36` and `build-tools;36.0.0`

Tell Gradle where the SDK is, either through `ANDROID_HOME` or in a `local.properties` file:

```properties
sdk.dir=/path/to/Android/Sdk
```

Without an SDK the `android` module is left out and everything else still builds. Android Studio
opens the project directly and writes `local.properties` for you.

## Commands

Debug APK, installable at once (`android/build/outputs/apk/debug/`):

```bash
./gradlew :android:assembleDebug
```

Install it on a connected phone:

```bash
./gradlew :android:installDebug
```

Release bundle for Google Play (`android/build/outputs/bundle/release/android-release.aab`):

```bash
./gradlew :android:bundleRelease
```

Tests:

```bash
./gradlew :engine:test
```

```bash
./gradlew :desktop:uiTest -Psize=540x1170
```

The UI test plays every screen through real touch events and needs a display. On a server, put
`xvfb-run -a -s "-screen 0 1700x2700x24"` in front of it. With a phone or emulator connected:

```bash
./gradlew :android:assembleDebug :android:assembleRelease && tools/sign_for_testing.sh && tools/device_smoke.sh
```

## Signing

Create an upload key once, keep it outside the repository, and back it up:

```bash
keytool -genkeypair -v -keystore ~/slabwork-upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
```

Then create `keystore.properties` in the project root. Git ignores it.

```properties
storeFile=/absolute/path/to/slabwork-upload.jks
storePassword=...
keyAlias=upload
keyPassword=...
```

Without this file the release is built unsigned and Play will reject it. The build prints a warning.

## Production AdMob

The project ships only Google's public test IDs. To earn anything:

1. In [AdMob](https://apps.admob.com), add an Android app and create one **interstitial** and one
   **rewarded** ad unit.
2. Create `admob.properties` in the project root. Git ignores it.

   ```properties
   appId=ca-app-pub-XXXXXXXXXXXXXXXX~XXXXXXXXXX
   interstitial=ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX
   rewarded=ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX
   ```
3. In AdMob → Privacy & messaging, create and publish a European regulations message, and US state
   messages if you want them. The app already shows them; without a published message no form appears.
4. Register your own phone as a test device in AdMob before opening a release build. Tapping your own
   live ads can get the account suspended.
5. Host an `app-ads.txt` on the developer website named in your Play listing.

Debug builds always use test ads, whatever the file says.

## Versions

`slabwork.versionCode` in `gradle.properties` must go up with every upload. `slabwork.applicationId` can be
changed only before the first upload, never after.

## Regenerating assets

`tools/make_textures.py` and `tools/make_audio.py` (Python with numpy, scipy, Pillow), `tools/make_ui.js`
(Playwright), `tools/make_art.sh` and `tools/make_screenshots.sh` (xvfb, ImageMagick).
The output is committed, so this is needed only when you change the look or sound.
