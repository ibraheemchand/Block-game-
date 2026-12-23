#!/bin/sh
# Builds launcher icons, the Play icon and the feature graphic. Needs xvfb and ImageMagick.
set -e
cd "$(dirname "$0")/.."
./gradlew -q :desktop:installDist
mkdir -p shots/art store
for m in icon feature; do
  NO_AUDIO=1 xvfb-run -a -s "-screen 0 2200x1400x24" java -cp "desktop/build/install/desktop/lib/*" \
    io.github.ibraheemchand.slabwork.desktop.Artwork $m
done
cd shots/art
convert background.png foreground.png -composite full.png
RES=../../android/src/main/res
for d in mdpi:108:48 hdpi:162:72 xhdpi:216:96 xxhdpi:324:144 xxxhdpi:432:192; do
  IFS=: read -r n adaptive legacy <<X
$d
X
  mkdir -p $RES/mipmap-$n
  convert background.png -resize ${adaptive}x$adaptive -strip -quality 90 $RES/mipmap-$n/ic_launcher_background.webp
  convert foreground.png -resize ${adaptive}x$adaptive -strip -define webp:lossless=true $RES/mipmap-$n/ic_launcher_foreground.webp
  # Old launchers: the middle two thirds with rounded corners.
  convert full.png -gravity center -crop 864x864+0+0 +repage -resize ${legacy}x$legacy \
    \( -size ${legacy}x$legacy xc:none -fill white -draw "roundrectangle 0,0 $((legacy-1)),$((legacy-1)) $((legacy/5)),$((legacy/5))" \) \
    -compose DstIn -composite -strip $RES/mipmap-$n/ic_launcher.webp
done
convert full.png -gravity center -crop 960x960+0+0 +repage -resize 512x512 -alpha off -strip ../../store/icon-512.png
F=../../assets/font
convert feature.png -resize 1024x500! \
  \( -size 1024x500 xc:none -font $F/outfit-semibold.ttf -pointsize 36 -fill '#000000cc' -gravity north -annotate +0+366 'Set the piece. Clear the line. Every hand is fair.' -blur 0x6 \) -compose over -composite \
  -font $F/outfit-semibold.ttf -pointsize 36 -fill '#FBF3E4' -gravity north -annotate +0+364 'Set the piece. Clear the line. Every hand is fair.' \
  -alpha off -strip ../../store/feature-graphic-1024x500.png
