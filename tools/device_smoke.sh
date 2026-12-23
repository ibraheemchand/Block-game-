#!/bin/sh
# Installs both builds on the connected device in turn. Each is started without a network, touched,
# sent to the background, killed and started again. Fails on a crash, an ANR or a missing process.
# Usage: tools/device_smoke.sh [folder holding the APKs]
set -e
DIR=${1:-android/build/outputs}
mkdir -p device
adb shell settings put global hide_error_dialogs 0 || true
# Android 7 lets only root switch the network. Emulator images allow it; on a phone, use flight mode.
adb root || true
sleep 3; adb wait-for-device
network() {
  adb shell svc wifi "$1" || true; adb shell svc data "$1" || true
  sleep 3
  if adb shell ping -c 1 -W 2 8.8.8.8 | grep -q "1 received"; then echo "network: on"; else echo "network: off"; fi
}
picture() { # file: fails when the screen is blank, or cannot be read in three tries
  for try in 1 2 3; do
    # Saved on the device first: streaming the picture through adb sometimes corrupts it.
    adb shell screencap -p /data/local/tmp/shot.png && adb pull /data/local/tmp/shot.png "$1" > /dev/null
    command -v identify > /dev/null || return 0
    if n=$(identify -format %k "$1"); then
      echo "$1: $n colours"
      [ "$n" -gt 2000 ] || { echo "BLANK SCREEN"; exit 1; }
      return 0
    fi
    echo "$1: unreadable, try $try"; sleep 1
  done
  echo "NO PICTURE"; exit 1
}
SIZE=$(adb shell wm size | tail -1 | sed 's/.*: //' | tr -d '\r')
W=${SIZE%x*}; H=${SIZE#*x}

check() {
  PKG=$1; APK=$2; OUT=device/$3
  ACT="$PKG/io.github.ibraheemchand.slabwork.android.AndroidLauncher"
  mkdir -p "$OUT"
  echo "== $3: $APK"
  adb install -r "$APK"
  state=$(network disable); echo "$state"
  if echo "$state" | grep -q "network: on" && [ -z "$ALLOW_ONLINE" ]; then
    echo "The device is still online, so the offline start would prove nothing."; exit 1
  fi
  adb logcat -c
  adb shell am start -W -n "$ACT" | tee "$OUT/start.txt"
  sleep 10; picture "$OUT/1-launch.png"
  # The tray sits near the bottom: try to pull a piece from the middle of it on to the board.
  adb shell input swipe $((W/2)) $((H*78/100)) $((W/2)) $((H*60/100)) 900
  sleep 2; picture "$OUT/2-drag.png"
  adb shell input keyevent KEYCODE_BACK
  sleep 3; picture "$OUT/3-back.png"
  adb shell am start -W -n "$ACT"; sleep 4
  adb shell input keyevent KEYCODE_HOME; sleep 3
  adb shell am start -W -n "$ACT"; sleep 5
  picture "$OUT/4-return.png"
  adb shell pidof "$PKG" || { echo "process is gone"; adb logcat -d > "$OUT/logcat.txt"; exit 1; }
  adb shell dumpsys meminfo "$PKG" > "$OUT/meminfo.txt" || true
  adb shell am force-stop "$PKG"
  network enable
  adb shell am start -W -n "$ACT"; sleep 12
  picture "$OUT/5-relaunch-online.png"
  adb logcat -d > "$OUT/logcat.txt"
  adb shell pidof "$PKG" || { echo "process is gone"; exit 1; }
  # Only this app counts: system tools log fatal exceptions of their own.
  if grep -A1 "FATAL EXCEPTION" "$OUT/logcat.txt" | grep "Process: $PKG," \
      || grep ">>> $PKG" "$OUT/logcat.txt" || grep "ANR in $PKG" "$OUT/logcat.txt"; then
    grep -A25 "FATAL EXCEPTION" "$OUT/logcat.txt" | head -60; echo "CRASH in $3"; exit 1
  fi
  grep -E "SlabworkAds" "$OUT/logcat.txt" | tail -5 || true
  grep -E "TOTAL" "$OUT/meminfo.txt" | head -2 || true
  adb shell am force-stop "$PKG"
  echo "$3: ok"
}

check com.chandcostudio.slabwork.debug "$(find "$DIR" -name '*-debug.apk' | head -1)" debug
check com.chandcostudio.slabwork "$(find "$DIR" -name '*-testsigned.apk' | head -1)" release
