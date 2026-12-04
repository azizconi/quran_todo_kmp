#!/bin/zsh
# rec.sh launch <deeplink|-> [more launch args...]  : relaunch the app (Hifz+, touch log without rings, optional deep link)
# rec.sh start NAME                                  : start recording NAME.mp4 (epoch in NAME.start)
# rec.sh stop NAME                                   : stop, copy the app's touch log to NAME.touches
# SIM overrides the simulator (default: the lead's iPhone 17).
SIM=${SIM:-D2764347-811B-4BA8-AE3A-32FD2363DED1}
D=$(cd "$(dirname "$0")" && pwd)
case $1 in
  launch)
    link=$2; shift 2
    extra=()
    [[ $link != "-" ]] && extra=(-qhOpen "$link")
    xcrun simctl launch --terminate-running-process $SIM tj.app.quran-todo -qhPlus YES -qhShowTouches YES -qhTouchRings NO $extra "$@" >/dev/null ;;
  start)
    python3 -c 'import time;print(time.time())' > "$D/$2.start"
    nohup xcrun simctl io $SIM recordVideo --codec h264 --force "$D/$2.mp4" >/dev/null 2>&1 &
    sleep 1 ;;
  stop)
    sleep 4; pkill -INT -f "recordVideo --codec h264 --force $D/$2.mp4"; sleep 3
    C=$(xcrun simctl get_app_container $SIM tj.app.quran-todo data)
    cp "$C/Documents/qh_touches.log" "$D/$2.touches" 2>/dev/null || : > "$D/$2.touches"
    ls -la "$D/$2.mp4" ;;
esac
