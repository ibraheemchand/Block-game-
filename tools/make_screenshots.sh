#!/bin/sh
# Store screenshots (1080x1920): unretouched game pictures under a caption.
set -e
cd "$(dirname "$0")/.."
tools/capture.sh 1080x1920 shots/store
mkdir -p store/screenshots
F=assets/font
shot() { # number source background ink caption
  convert -size 1080x1920 xc:"$3" \
    \( "shots/store/$2.png" -resize 880x -alpha set \
       \( +clone -alpha transparent -fill white -draw "roundrectangle 0,0 879,1563 44,44" \) -compose DstIn -composite \) \
    -gravity north -geometry +0+300 -compose over -composite \
    -font $F/outfit-extrabold.ttf -pointsize 78 -fill "$4" -interline-spacing -8 -gravity north -annotate +0+66 "$5" \
    -alpha off -strip -quality 92 "store/screenshots/$1.jpg"
}
shot 1 wood-clear    '#C98B45' '#2A1808' 'Fill a row.
Clear the board.' &
shot 2 crystal-hold  '#8FE3F5' '#0E1C40' 'Every hand fits.
Always. Checked.' &
shot 3 marble-play   '#2F6B5B' '#FBF8F2' 'Five materials
to master' &
wait
shot 4 neon-clear    '#26E0FF' '#03121C' 'Build streaks,
break lines' &
shot 5 metal-clear   '#F0A55A' '#241304' 'No timer unless
you want one' &
shot 6 crystal-menu  '#201F55' '#F5F4FF' 'Play offline,
any time' &
wait
