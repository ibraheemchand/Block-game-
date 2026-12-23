#!/bin/sh
# Renders store pictures for all themes at once. Usage: tools/capture.sh [WxH] [output folder]
set -e
cd "$(dirname "$0")/.."
SIZE=${1:-1080x1920}; OUT=${2:-shots/capture}
./gradlew -q :desktop:installDist
mkdir -p "$OUT"
for t in WOOD MARBLE METAL CRYSTAL NEON; do
  NO_AUDIO=1 xvfb-run -a -s "-screen 0 1700x2700x24" java -Dsize=$SIZE -Dtheme=$t -Dout="$OUT" \
    -cp "desktop/build/install/desktop/lib/*" io.github.ibraheemchand.slabwork.desktop.Capture &
done
wait
