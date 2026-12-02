#!/bin/zsh
# Raw v4 App Store captures from ONE iPhone 17 Pro Max simulator (1320x2868), debug build, demo data of IosDebugSeed
# (docs/redesign/STORE_SCREENS_V4.md is the contract).
#
#   capture_ios_v4.sh <udid> <bundle id> [--langs "ru en"] [--only 02_memory] [--out <dir>]
#
# Output: <out>/<lang>/<id>.png  (default out: play_store_assets/capture/raw_v4/ios/phone), plus <lang>/boxes.json and
# <lang>/widgets/ayah-card.png. Debug launch arguments (QuranHifzApp.swift, Router.swift, Features/Debug/DemoState.swift):
#   -qhSeedDemo YES  -qhOpen <link>  -qhMushaf YES|NO  -qhTajweed YES|NO  -qhDemoState memory|check|follow|echo|report
#   -qhTranslationPicker YES  -qhRenderWidgets <dir>
# Build the Debug app and install it first (xcodebuild ... -derivedDataPath <outside the repo>, xcrun simctl install).
UD=${1:?udid}; BID=${2:?bundle id}; shift 2
HERE=${0:A:h}
OUT=$HERE/../capture/raw_v4/ios/phone
LANGS=(ru en tg uz tr)
ONLY=""
APP=""   # unused (kept for the callers)
while [[ $# -gt 0 ]]; do
  case $1 in
    --langs) LANGS=(${=2}); shift 2;;
    --only) ONLY=$2; shift 2;;
    --out) OUT=$2; shift 2;;
    --app) APP=$2; shift 2;;
    *) echo "unknown arg $1"; exit 2;;
  esac
done
mkdir -p $OUT
xcrun simctl status_bar $UD override --time 9:41 --batteryState charged --batteryLevel 100 --cellularMode active --cellularBars 4 --wifiBars 3 --operatorName ""

shoot() { # lang id wait link extra launch args...
  local lang=$1 id=$2 wait=$3 url=$4; shift 4
  [[ -n $ONLY && $id != $ONLY && $id != ${ONLY}_b ]] && return
  case $lang in ru) loc=ru_RU;; tg) loc=tg_TJ;; uz) loc=uz_UZ;; en) loc=en_US;; tr) loc=tr_TR;; esac
  mkdir -p $OUT/$lang
  xcrun simctl terminate $UD $BID >/dev/null 2>&1
  # every screen sets the reader prefs explicitly: they persist between launches
  xcrun simctl launch $UD $BID -qhSeedDemo YES -AppleLanguages "($lang)" -AppleLocale $loc \
    -qhUpdateWelcome NO -qhMushaf NO -qhTajweed NO -qhOpen "$url" "$@" >/dev/null
  sleep $wait
  xcrun simctl io $UD screenshot $OUT/$lang/$id.png >/dev/null 2>&1
  echo "$lang/$id"
}

for l in $LANGS; do
  shoot $l 01_today 8 quranhifz://today
  shoot $l 02_memory 12 quranhifz://mushaf/604 -qhMushaf YES -qhDemoState memory
  shoot $l 03_review 8 quranhifz://plan
  shoot $l 04_follow 10 quranhifz://follow/67/1 -qhDemoState follow
  shoot $l 05_listen 10 quranhifz://lesson -qhDemoState echo
  shoot $l 06_mushaf 12 quranhifz://mushaf/42 -qhMushaf YES
  # tajweed colours exist only in the text reader on iOS (the mushaf pages have none): second shot
  shoot $l 06_mushaf_b 20 quranhifz://reader/2/255 -qhTajweed YES
  shoot $l 07_meaning 8 quranhifz://tafsir/2/255
  shoot $l 07_meaning_b 12 quranhifz://tafsir/2/255 -qhTranslationPicker YES
  shoot $l 09_report 10 quranhifz://progress -qhDemoState report
  # the daily ayah: the wallpaper screen; the app also writes the ayah card (3x) to widgets/ayah-card.png
  if [[ -z $ONLY || $ONLY == 10_daily ]]; then
    mkdir -p $OUT/$l/widgets
    WDIR=$(xcrun simctl get_app_container $UD $BID data)/Documents/qh-widgets
    rm -rf $WDIR
    shoot $l 10_daily 10 quranhifz://wallpaper/94/5 -qhWallpaperStyle paper -qhWallpaperTo 6 -qhRenderWidgets $WDIR
    [[ -f $WDIR/ayah-card.png ]] && cp $WDIR/ayah-card.png $OUT/$l/widgets/ayah-card.png
  fi
  # last: the feed moves the reading place shown on Today
  shoot $l 13_feed 10 quranhifz://feed/13/28
  # pop boxes: fractions [x0, y0, x1, y1] of the frame, see boxes.json next to this script (derived by inspecting the ru captures)
  [[ -f $HERE/boxes_v4.json ]] && python3 -I - "$HERE/boxes_v4.json" "$OUT/$l/boxes.json" <<'PY'
import json, sys
src, dst = sys.argv[1], sys.argv[2]
json.dump(json.load(open(src)), open(dst, "w"), indent=1)
PY
done
xcrun simctl status_bar $UD clear
