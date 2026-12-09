"""Builds the test banners.json for gh-pages from the rendered lantern set (features/<key>_<lang>.png).

Usage: python3 make_banners_json.py <features_dir> <ghpages_worktree>
Writes <ghpages>/banners/<key>_<lang>.jpg and <ghpages>/banners.json.
"""
import json
import subprocess
import sys
from pathlib import Path

LANGS = ["ru", "en", "tg", "uz", "tr"]
# Keep github.io (it redirects to quranhifz.net): versions before the 2026-12-09 move allow only this image host.
BASE = "https://azizconi.github.io/quran_todo_kmp/banners"
END = "2026-12-14"

# key, priority, link, feature (auto-hide once used), intro (FeatureId key), platforms, plus audience
BANNERS = [
    ("ramadan", 100, "quranhifz://tarawih", None, "tarawih", ["all"], "any"),
    ("hifz_plus", 95, "quranhifz://paywall", None, None, ["ios"], "without"),
    ("memory_mode", 90, "quranhifz://mushaf", "memory_mode", "memory_mode", ["all"], "any"),
    ("lesson", 85, "quranhifz://lesson", "lesson", "lesson", ["all"], "any"),
    ("plan", 80, "quranhifz://plan", "plan", "plan", ["all"], "any"),
    ("follow", 75, "quranhifz://follow/67", None, "follow", ["ios"], "any"),
    ("listen", 70, "quranhifz://listen/67", "listen", "reciters", ["all"], "any"),
    ("tajweed", 65, "quranhifz://mushaf", "tajweed", "tajweed", ["all"], "any"),
    ("meaning", 60, "quranhifz://tafsir/2/255", "tafsir", "tafsir", ["all"], "any"),
    ("report", 55, "quranhifz://progress", "report", "report", ["all"], "any"),
    ("wallpaper", 50, "quranhifz://wallpaper/2/255", "wallpaper", "wallpaper", ["all"], "any"),
    ("feed", 45, "quranhifz://feed", "feed", "meanings", ["all"], "any"),
    ("quiz", 40, "quranhifz://quiz", "quiz", "quiz", ["all"], "any"),
]


def main(features: Path, ghpages: Path) -> None:
    copy = json.loads((features.parent / "FEATURE_COPY.json").read_text())
    out_dir = ghpages / "banners"
    out_dir.mkdir(exist_ok=True)
    banners = []
    for key, priority, link, feature, intro, platforms, plus in BANNERS:
        images = {}
        for lang in LANGS:
            src = features / f"{key}_{lang}.png"
            if not src.exists():
                continue
            name = f"{key}_{lang}.jpg"
            subprocess.run(["sips", "-s", "format", "jpeg", "-s", "formatOptions", "86", str(src), "--out", str(out_dir / name)],
                           check=True, capture_output=True)
            images[lang] = f"{BASE}/{name}"
        if "en" not in images:
            print("skip, no en photo:", key)
            continue
        text = {}
        for lang, c in copy[key].items():
            alt = c["word"] + ". " + " ".join(x for x in (c["sub1"], c["sub2"]) if x)
            text[lang] = {"alt": alt.strip()}
        banner = {
            "id": f"{key}_2026_12",
            "priority": priority,
            "end": END,
            "platforms": platforms,
            "audience": {"plus": plus, "minDaysSinceInstall": 0},
            "imageByLanguage": images,
            "link": link,
            "text": text,
        }
        if feature:
            banner["feature"] = feature
        if intro:
            banner["intro"] = intro
        banners.append(banner)
    (ghpages / "banners.json").write_text(json.dumps({"version": 1, "killSwitch": False, "banners": banners}, ensure_ascii=False, indent=2))
    print(len(banners), "banners")


if __name__ == "__main__":
    main(Path(sys.argv[1]), Path(sys.argv[2]))
