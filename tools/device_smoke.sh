#!/bin/sh
# Installs both builds on the connected device in turn. Each is started without a network, touched,
# sent to the background, killed and started again. Fails on a crash, an ANR or a missing process.
# Usage: tools/device_smoke.sh [folder holding the APKs]
set -e
DIR=${1:-android/build/outputs}
mkdir -p device
adb shell settings put global hide_error_dialogs 0 || true
adb shell svc wifi disable || true
adb shell svc data disable || true
SIZE=$(adb shell wm size | tail -1 | sed 's/.*: //' | tr -d '\r')
W=${SIZE%x*}; H=${SIZE#*x}

check() {
  PKG=$1; APK=$2; OUT=device/$3
  ACT="$PKG/io.github.ibraheemchand.slabwork.android.AndroidLauncher"
  mkdir -p "$OUT"
  echo "== $3: $APK"
  adb install -r "$APK"
  adb logcat -c
  adb shell am start -W -n "$ACT" | tee "$OUT/start.txt"
  sleep 10; adb exec-out screencap -p > "$OUT/1-launch.png"
  # The tray sits near the bottom: try to pull a piece from the middle of it on to the board.
  adb shell input swipe $((W/2)) $((H*78/100)) $((W/2)) $((H*60/100)) 900
  sleep 2; adb exec-out screencap -p > "$OUT/2-drag.png"
  adb shell input keyevent KEYCODE_BACK
  sleep 3; adb exec-out screencap -p > "$OUT/3-back.png"
  adb shell am start -W -n "$ACT"; sleep 4
  adb shell input keyevent KEYCODE_HOME; sleep 3
  adb shell am start -W -n "$ACT"; sleep 5
  adb exec-out screencap -p > "$OUT/4-return.png"
  adb shell pidof "$PKG" || { echo "process is gone"; adb logcat -d > "$OUT/logcat.txt"; exit 1; }
  adb shell dumpsys meminfo "$PKG" > "$OUT/meminfo.txt" || true
  adb shell am force-stop "$PKG"
  adb shell svc wifi enable || true; adb shell svc data enable || true
  adb shell am start -W -n "$ACT"; sleep 12
  adb exec-out screencap -p > "$OUT/5-relaunch-online.png"
  adb logcat -d > "$OUT/logcat.txt"
  adb shell pidof "$PKG" || { echo "process is gone"; exit 1; }
  if grep -E "FATAL EXCEPTION|Fatal signal|ANR in $PKG" "$OUT/logcat.txt" | grep -v "system_server"; then
    grep -A25 "FATAL EXCEPTION" "$OUT/logcat.txt" | head -60; echo "CRASH in $3"; exit 1
  fi
  adb shell am force-stop "$PKG"
  adb shell svc wifi disable || true; adb shell svc data disable || true
  echo "$3: ok"
}

check io.github.ibraheemchand.slabwork.debug "$(find "$DIR" -name '*-debug.apk' | head -1)" debug
check io.github.ibraheemchand.slabwork "$(find "$DIR" -name '*-testsigned.apk' | head -1)" release
