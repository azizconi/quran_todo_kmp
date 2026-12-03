#!/bin/zsh
# r.sh launch LANG LINK | r.sh start NAME | r.sh stop NAME | r.sh pause SECONDS (paces a recording between taps)
SIM=D2764347-811B-4BA8-AE3A-32FD2363DED1; D=${0:A:h}
case $1 in
  launch) xcrun simctl launch --terminate-running-process $SIM tj.app.quran-todo -AppleLanguages "($2)" -AppleLocale "$2" -qhSeedDemo YES -qhShowTouches YES -qhTouchRings NO ${3:+-qhOpen} ${3:+$3} >/dev/null; sleep 4 ;;
  start) rm -f "$D/$2.log"; nohup xcrun simctl io $SIM recordVideo --codec h264 --force "$D/$2.mp4" >"$D/$2.log" 2>&1 & for i in {1..40}; do grep -q "Recording started" "$D/$2.log" 2>/dev/null && break; sleep 0.25; done; sleep 0.5; cat "$D/$2.log" ;;
  stop) sleep 1; pkill -INT -f "recordVideo --codec h264 --force $D/$2.mp4"; sleep 2.5; ls -la "$D/$2.mp4" ;;
  pause) python3 -c "import time,sys;time.sleep(float(sys.argv[1]))" "$2" ;;
esac
