#!/bin/zsh
D=${0:A:h}
C="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
for bl in A_ru A_en A_tg B_ru B_en B_tr; do
  b=${bl%_*}; l=${bl#*_}
  "$C" --headless=new --hide-scrollbars --force-device-scale-factor=1 --allow-file-access-from-files --window-size=1200,600 --virtual-time-budget=6000 --screenshot="$D/$bl.png" "file://$D/banner.html?b=$b&l=$l" 2>/dev/null
done
"$C" --headless=new --hide-scrollbars --force-device-scale-factor=2 --allow-file-access-from-files --window-size=390,560 --virtual-time-budget=4000 --screenshot="$D/phone.png" "file://$D/phone.html" 2>/dev/null
