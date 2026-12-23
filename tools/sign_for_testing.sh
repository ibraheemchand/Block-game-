#!/bin/sh
# Signs the release APK with a throwaway key so it can be installed for testing.
# Play does not accept it: use keystore.properties (see BUILD.md) for a real release.
set -e
SDK=${ANDROID_HOME:-$(sed -n 's/^sdk.dir=//p' local.properties)}
KEY=android/build/throwaway-test.keystore
DIR=android/build/outputs/apk/release
[ -f "$KEY" ] || keytool -genkeypair -keystore "$KEY" -storepass android -keypass android -alias test \
  -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Test only"
"$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)/apksigner" sign --ks "$KEY" --ks-pass pass:android \
  --out "$DIR/slabwork-release-testsigned.apk" "$DIR/android-release-unsigned.apk"
echo "$DIR/slabwork-release-testsigned.apk"
sha256sum "$DIR/android-release-unsigned.apk"
