#!/usr/bin/env python3
"""Android capture driver for the v4 store screenshots (docs/redesign/STORE_SCREENS_V4.md). Replaces capture.py (stale).

Navigation is only by deep link plus the debug extras of MainActivity (debug builds only):
  am start -n tj.app.quran_todo/.MainActivity -a android.intent.action.VIEW -d <link> --ez qhSeedDemo true --es qhDemoState X
No taps. Language: the system per-app locale (`cmd locale set-app-locales`), which the app takes over at start (AppLocale.syncFromSystem).

Output: play_store_assets/capture/raw_v4/android/<device>/<lang>/<id>.png (+ <id>_b.png) and boxes.json (fractions of the frame).

  python3 capture_v4.py --device phone --serial emulator-5554 --langs ru,en,tg,uz,tr
  python3 capture_v4.py --device tablet --serial emulator-5556 --langs ru --only 01_today,08_ramadan
  python3 capture_v4.py --dry-run          # prints every adb command, runs nothing

Every step is logged as "[lang/step]"; a failing step stops the run with its name.
"""
import argparse
import json
import os
import re
import struct
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "tj.app.quran_todo"
ACTIVITY = f"{PKG}/.MainActivity"
HERE = os.path.dirname(os.path.abspath(__file__))
SDK = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT") or os.path.expanduser("~/Library/Android/sdk")
ADB = os.path.join(SDK, "platform-tools", "adb")
LANGS = ["ru", "en", "tg", "uz", "tr"]

# id -> link, extras, seconds to wait after launch, group.
# Group "main" runs on one seeded install; group "ramadan" needs its own clean install (the debug date moves to day 18 of Ramadan).
# `box`: how to find the pop box in the uiautomator dump: wide cards (min width as a fraction of the frame) inside a band of y.
SCREENS = [
    dict(id="01_today", link="quranhifz://today", extras=[], wait=6, group="main",
         box=dict(y=(0.08, 0.85), min_w=0.8, pick="largest", clickable=True)),
    dict(id="02_memory", link="quranhifz://mushaf/604", extras=["--es", "qhDemoState", "memory"], wait=9, group="main"),
    dict(id="03_review", link="quranhifz://plan", extras=[], wait=6, group="main",
         box=dict(y=(0.08, 0.85), min_w=0.8, pick="largest", clickable=True)),
    # the lesson opens on the listening of the new passage; `echo` freezes it in "your turn" (ring + ayah highlight, no sound)
    dict(id="05_listen", link="quranhifz://lesson", extras=["--es", "qhDemoState", "echo"], wait=8, group="main"),
    dict(id="05_listen_b", link="quranhifz://listen/2/255", extras=[], wait=14, group="main"),
    # Android has no tajweed colours on the mushaf pages (MushafScreen has none): 06 is the list reader with tajweed (the markup is
    # fetched the first time, so a long wait), 06_mushaf_b is the mushaf page without colours.
    dict(id="06_mushaf", link="quranhifz://reader/2/255", extras=["--ez", "qhMushaf", "false", "--ez", "qhTajweed", "true"], wait=16, group="main"),
    dict(id="06_mushaf_b", link="quranhifz://mushaf/42", extras=["--ez", "qhMushaf", "true"], wait=9, group="main"),
    # a short ayah, so the source chips (tafsir selector) under its card are inside the frame
    dict(id="07_meaning", link="quranhifz://tafsir/2/152", extras=[], wait=9, group="main"),
    # second shot: the translation language picker (sheet of editions, "Other languages" open), then scrolled down to show many languages
    dict(id="07_meaning_b", link="quranhifz://settings", extras=["--es", "qhDemoState", "translations"], wait=8, group="main",
         swipe=(0.5, 0.8, 0.5, 0.35)),
    dict(id="09_report", link="quranhifz://progress", extras=["--es", "qhDemoState", "report"], wait=8, group="main"),
    # light look with dark text and 94:5-6 (two ayahs), so the Arabic and the translation are big
    dict(id="10_daily", link="quranhifz://wallpaper/94/5", extras=["--es", "qhWallpaperStyle", "paper", "--ei", "qhWallpaperTo", "6"], wait=8, group="main"),
    # «Листать»: one short ayah per screen (2:255 Ayat al-Kursi; use 13:28 if it does not fit), the swipe hint is hidden by qhDemoState=feed
    dict(id="13_feed", link="quranhifz://feed/2/255", extras=["--es", "qhDemoState", "feed"], wait=9, group="main"),
    # the quiz opens on the ayah-order question (qhDemoState=quiz), the card with its options is the pop box
    dict(id="12_quiz", link="quranhifz://quiz", extras=["--es", "qhDemoState", "quiz"], wait=8, group="main",
         box=dict(y=(0.12, 0.95), min_w=0.8, pick="largest", clickable=None)),
    dict(id="08_ramadan", link="quranhifz://tarawih", extras=["--ez", "qhRamadan", "true"], wait=7, group="ramadan",
         box=dict(y=(0.15, 0.95), min_w=0.8, pick="first", clickable=None)),
    dict(id="08_ramadan_b", link="quranhifz://ramadan", extras=["--ez", "qhRamadan", "true"], wait=7, group="ramadan"),
]

DRY = False
SERIAL = None


def log(lang, step, msg=""):
    print(f"[{lang}/{step}] {msg}".rstrip(), flush=True)


class StepError(RuntimeError):
    pass


def adb(args, lang="-", step="adb", capture=False, check=True, binary=False):
    cmd = [ADB] + (["-s", SERIAL] if SERIAL else []) + list(args)
    log(lang, step, "$ " + " ".join(cmd))
    if DRY:
        return b"" if binary else ""
    res = subprocess.run(cmd, capture_output=True)
    if check and res.returncode != 0:
        raise StepError(f"{lang}/{step}: adb {' '.join(args)} failed ({res.returncode}): {res.stderr.decode(errors='replace')[:400]}")
    if binary:
        return res.stdout
    return res.stdout.decode(errors="replace")


def sh(cmd, lang="-", step="shell", **kw):
    return adb(["shell", cmd], lang, step, **kw)


def sleep(seconds, lang="-", step="wait"):
    log(lang, step, f"sleep {seconds}s")
    if not DRY:
        time.sleep(seconds)


def display_id():
    out = sh("dumpsys SurfaceFlinger --display-id | head -1", step="display-id")
    m = re.search(r"Display\s+(\d+)", out)
    if DRY:
        return "<DISPLAY_ID>"
    if not m:
        raise StepError(f"display-id: cannot read a display id from: {out!r}")
    return m.group(1)


def png_size(data):
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise StepError("screenshot is not a PNG (is the screen off or the display id wrong?)")
    return struct.unpack(">II", data[16:24])


def screenshot(path, lang, step, disp):
    log(lang, step, f"-> {path}")
    if DRY:
        adb(["exec-out", "screencap", "-d", disp, "-p"], lang, step)
        return None
    os.makedirs(os.path.dirname(path), exist_ok=True)
    data = adb(["exec-out", "screencap", "-d", disp, "-p"], lang, step, binary=True)
    w, h = png_size(data)
    if len(data) < 20_000:
        raise StepError(f"{lang}/{step}: screenshot is only {len(data)} bytes (blank screen?)")
    with open(path, "wb") as fh:
        fh.write(data)
    return w, h


def dump_nodes(lang, step):
    """uiautomator dump -> list of nodes {x1,y1,x2,y2,clickable,text,desc}."""
    sh("uiautomator dump /sdcard/qh_dump.xml", lang, step)
    if DRY:
        adb(["exec-out", "cat", "/sdcard/qh_dump.xml"], lang, step)
        return []
    xml = adb(["exec-out", "cat", "/sdcard/qh_dump.xml"], lang, step, binary=True).decode("utf-8", errors="replace")
    root = ET.fromstring(xml[xml.index("<"):])
    nodes = []
    for el in root.iter("node"):
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", el.get("bounds", ""))
        if not m:
            continue
        x1, y1, x2, y2 = map(int, m.groups())
        nodes.append(dict(x1=x1, y1=y1, x2=x2, y2=y2, clickable=el.get("clickable") == "true",
                          text=el.get("text", ""), desc=el.get("content-desc", ""), pkg=el.get("package", "")))
    return nodes


def find_box(nodes, rule, size):
    """The pop box as fractions [x0,y0,x1,y1] of the frame, or None (the compositor then uses its defaults)."""
    if not rule or not nodes:
        return None
    w, h = size
    y0, y1 = rule["y"]
    cands = []
    for n in nodes:
        nw, nh = n["x2"] - n["x1"], n["y2"] - n["y1"]
        if nw < rule["min_w"] * w or nh < 0.08 * h or nh > 0.7 * h:
            continue
        if n["y1"] < y0 * h or n["y2"] > y1 * h:
            continue
        if rule.get("clickable") is True and not n["clickable"]:
            continue
        cands.append(n)
    if not cands:
        return None
    n = max(cands, key=lambda c: (c["x2"] - c["x1"]) * (c["y2"] - c["y1"])) if rule["pick"] == "largest" else min(cands, key=lambda c: c["y1"])
    return [round(n["x1"] / w, 4), round(n["y1"] / h, 4), round(n["x2"] / w, 4), round(n["y2"] / h, 4)]


def foreground_ok(nodes, lang, step):
    if DRY or not nodes:
        return
    if not any(n["pkg"] == PKG for n in nodes):
        pkgs = sorted({n["pkg"] for n in nodes})
        raise StepError(f"{lang}/{step}: the app is not in front (packages on screen: {pkgs}); is a system dialog open?")


def launch(link, extras, lang, step):
    sh(f"am force-stop {PKG}", lang, step + "/stop")
    cmd = ["shell", "am", "start", "-W", "-n", ACTIVITY, "-a", "android.intent.action.VIEW", "-d", f"'{link}'"] + extras
    out = adb(cmd, lang, step + "/start")
    if not DRY and ("Error" in out or "Exception" in out):
        raise StepError(f"{lang}/{step}: am start failed: {out[:400]}")


def clean_install_state(lang, group):
    """Fresh app data, permissions that would open dialogs, the app language, then the first launch seeds the demo."""
    step = f"clean-{group}"
    sh(f"am force-stop {PKG}", lang, step)
    sh(f"pm clear {PKG}", lang, step)
    for perm in ("android.permission.POST_NOTIFICATIONS", "android.permission.RECORD_AUDIO"):
        sh(f"pm grant {PKG} {perm}", lang, step, check=False)
    sh(f"cmd locale set-app-locales {PKG} --user 0 --locales {lang}", lang, step)


def seed_launch(lang, group, ramadan):
    extras = ["--ez", "qhSeedDemo", "true"] + (["--ez", "qhRamadan", "true"] if ramadan else [])
    launch("quranhifz://today", extras, lang, f"seed-{group}")
    # the first start imports the Quran database and the seed writes ~a hundred rows: wait generously
    sleep(25, lang, f"seed-{group}")


def run_lang(lang, args, out_root, disp):
    out_dir = os.path.join(out_root, lang)
    boxes_path = os.path.join(out_dir, "boxes.json")
    boxes = {}
    if os.path.exists(boxes_path) and not DRY:
        boxes = json.load(open(boxes_path))
    wanted = [s for s in SCREENS if not args.only or s["id"] in args.only or s["id"].rsplit("_", 1)[0] in args.only or s["id"].split("_b")[0] in args.only]
    for group in ("main", "ramadan"):
        todo = [s for s in wanted if s["group"] == group]
        if not todo:
            continue
        clean_install_state(lang, group)
        seed_launch(lang, group, ramadan=(group == "ramadan"))
        for s in todo:
            sid = s["id"]
            try:
                launch(s["link"], s["extras"], lang, sid)
                sleep(s["wait"], lang, sid)
                path = os.path.join(out_dir, sid + ".png")
                if s.get("swipe"):
                    # scroll the sheet: the first frame is the top, this one is after one swipe
                    wh = sh("wm size", lang, sid + "/size")
                    m = re.search(r"(\d+)x(\d+)", wh)
                    if m:
                        w0, h0 = int(m.group(1)), int(m.group(2))
                        x1, y1, x2, y2 = s["swipe"]
                        sh(f"input swipe {int(x1*w0)} {int(y1*h0)} {int(x2*w0)} {int(y2*h0)} 400", lang, sid + "/swipe")
                        sleep(2, lang, sid)
                size = screenshot(path, lang, sid + "/shot", disp)
                nodes = dump_nodes(lang, sid + "/dump")
                foreground_ok(nodes, lang, sid)
                box = find_box(nodes, s.get("box"), size) if size else None
                if box:
                    boxes[sid] = box
                    log(lang, sid, f"box {box}")
                elif s.get("box"):
                    log(lang, sid, "WARNING: no box found, the compositor will use its default")
            except StepError as err:
                if s.get("optional"):
                    log(lang, sid, f"WARNING (optional shot skipped): {err}")
                    continue
                raise
    if not DRY:
        os.makedirs(out_dir, exist_ok=True)
        json.dump(boxes, open(boxes_path, "w"), indent=2, sort_keys=True)
        log(lang, "boxes", f"wrote {boxes_path}")


def main():
    global DRY, SERIAL
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--device", choices=["phone", "tablet"], default="phone")
    ap.add_argument("--serial", help="adb serial (emulator-5554); needed when more than one device is attached")
    ap.add_argument("--langs", default=",".join(LANGS))
    ap.add_argument("--only", default="", help="comma list of screen ids (01_today,08_ramadan); a base id also takes its _b shot")
    ap.add_argument("--orientation", choices=["portrait", "landscape"], default=None, help="default: portrait for phone, landscape for tablet")
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--out", default=os.path.join(HERE, "raw_v4", "android"))
    args = ap.parse_args()
    args.only = {x.strip() for x in args.only.split(",") if x.strip()}
    DRY = args.dry_run
    SERIAL = args.serial
    langs = [x.strip() for x in args.langs.split(",") if x.strip()]
    bad = [x for x in langs if x not in LANGS]
    if bad:
        sys.exit(f"unknown languages: {bad}")
    if not DRY and not os.path.exists(ADB):
        sys.exit(f"adb not found at {ADB} (set ANDROID_HOME)")

    # the device: ready, status bar clean, rotation fixed
    adb(["wait-for-device"], step="device")
    orientation = args.orientation or ("landscape" if args.device == "tablet" else "portrait")
    sh("settings put system accelerometer_rotation 0", step="rotation")
    sh(f"settings put system user_rotation {1 if orientation == 'landscape' else 0}", step="rotation")
    sh("settings put global window_animation_scale 0; settings put global transition_animation_scale 0; settings put global animator_duration_scale 0", step="animations")
    sh("settings put secure show_ime_with_hard_keyboard 0", step="ime", check=False)
    log("-", "status-bar", "demo_mode.sh (12:00, full battery)")
    if not DRY:
        env = dict(os.environ, ADB=ADB + (f" -s {SERIAL}" if SERIAL else ""))
        subprocess.run(["sh", os.path.join(HERE, "demo_mode.sh")], env=env, check=False)
    disp = display_id()
    out_root = os.path.join(args.out, args.device)
    try:
        for lang in langs:
            run_lang(lang, args, out_root, disp)
    except StepError as err:
        sys.exit(f"FAILED at step {err}")
    finally:
        # the system language of the app goes back to follow the device
        sh(f"cmd locale set-app-locales {PKG} --user 0 --locales ''", step="locale-reset", check=False)
    print("done:", out_root)


if __name__ == "__main__":
    main()
