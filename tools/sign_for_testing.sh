#!/bin/sh
# Signs the release APK with this machine's Android debug key so it can be installed for testing.
# Play does not accept that key: use keystore.properties (see BUILD.md) for a real release.
set -e
SDK=${ANDROID_HOME:-$(sed -n 's/^sdk.dir=//p' local.properties)}
KEY=${HOME}/.android/debug.keystore
IN=android/build/outputs/apk/release/android-release-unsigned.apk
OUT=android/build/outputs/apk/release/inlay-release-testsigned.apk
"$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)/apksigner" sign --ks "$KEY" --ks-pass pass:android --key-pass pass:android --out "$OUT" "$IN"
echo "$OUT"
