#!/usr/bin/env python3
"""Checks the store texts. Google Play listings: lengths, the "no stars" rule, banned words (competitor names,
"free / no ads", features the app does not have) and how often the main term appears (ASO, docs/redesign/ASO_PLAN.md).
App Store metadata (../app_store/<locale>/): name, subtitle and keyword lengths, keywords repeated from name/subtitle.
Exit code 1 on a problem."""
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
LIMITS = {"Title": 30, "Short description": 80, "Full description": 4000, "What's new": 500}
STARS = set("★☆✦✧✩✪✫✬✭✮✯✰⭐🌟۞✡⍟⭑⭒※")  # the owner forbids star shapes everywhere, in text too
EMOJI = re.compile("[\U0001F300-\U0001FAFF☀-➿]")
# Competitor names are rejected by both stores; "free / no ads" is the owner's rule; the rest are features we do not have.
BANNED = ["tarteel", "muslim pro", "quran majeed", "athan", "azan", "qibla", "prayer time", "бесплатно", "без рекламы",
          "намаз", "кибла", "ücretsiz", "reklamsız", "namaz vakit", "kıble", "no ads", "free",
          "مجاني", "إعلانات", "قبلة", "أذان", "مواقيت الصلاة", "gratuit", "sans pub", "horaires de prière", "gratis",
          "sin anuncios", "tanpa iklan", "jadwal sholat", "kiblat", "percuma", "waktu solat"]
# Main search term per listing and the minimum count in the full description (ASO_PLAN.md §4.2).
MAIN_TERM = {"en-US.md": ("quran", 6), "ru-RU.md": ("коран", 6), "tr-TR.md": ("kur", 6), "ar.md": ("قرآن", 6),
             "fr-FR.md": ("coran", 6), "es-419.md": ("corán", 6), "id.md": ("quran", 6), "ms.md": ("quran", 6)}

bad = 0
for path in sorted(HERE.glob("*.md")):
    text = path.read_text(encoding="utf-8")
    sections = {}
    for m in re.finditer(r"^## (.+?)\n(.*?)(?=^## |\Z)", text, re.S | re.M):
        sections[m.group(1).strip()] = m.group(2).strip()
    row = []
    for name, limit in LIMITS.items():
        body = sections.get(name)
        if body is None:
            print(f"{path.name}: missing section {name}")
            bad += 1
            continue
        n = len(body)
        flag = "" if n <= limit else "  <-- TOO LONG"
        if n > limit:
            bad += 1
        row.append(f"{name} {n}/{limit}{flag}")
    stars = sorted(set(text) & STARS)
    if stars:
        print(f"{path.name}: star glyphs found: {stars}")
        bad += 1
    if EMOJI.search(text):
        print(f"{path.name}: emoji found")
        bad += 1
    low = text.lower()
    for word in BANNED:
        if re.search(r"(?<![\w])" + re.escape(word), low):
            print(f"{path.name}: banned word: {word}")
            bad += 1
    if path.name in MAIN_TERM:
        term, need = MAIN_TERM[path.name]
        n = sections.get("Full description", "").lower().count(term)
        row.append(f"'{term}' x{n}")
        if n < need:
            print(f"{path.name}: main term '{term}' only {n} times in the full description (need {need})")
            bad += 1
    review = "needs native review" if "NEEDS NATIVE-SPEAKER REVIEW" in text else "-"
    print(f"{path.name:10} " + " | ".join(row) + f" | {review}")
APP_STORE = HERE.parent / "app_store"
AS_LIMITS = {"name.txt": 30, "subtitle.txt": 30, "keywords.txt": 100, "promotional_text.txt": 170, "description.txt": 4000}
for loc in sorted(d for d in APP_STORE.iterdir() if (d / "keywords.txt").exists()):
    row = []
    for name, limit in AS_LIMITS.items():
        f = loc / name
        if not f.exists():
            continue
        n = len(f.read_text(encoding="utf-8").strip())
        if n > limit:
            bad += 1
        row.append(f"{name[:-4]} {n}/{limit}" + ("  <-- TOO LONG" if n > limit else ""))
    head = " ".join((loc / f).read_text(encoding="utf-8").lower() for f in ("name.txt", "subtitle.txt"))
    head_words = set(re.findall(r"[\w']+", head))
    keywords = (loc / "keywords.txt").read_text(encoding="utf-8").strip().lower().split(",")
    dup = [k for k in keywords if k in head_words]
    if dup:
        print(f"app_store/{loc.name}: keywords already in name/subtitle (wasted): {dup}")
        bad += 1
    if any(k != k.strip() for k in keywords):
        print(f"app_store/{loc.name}: spaces after commas in keywords")
        bad += 1
    print(f"app_store/{loc.name:6} " + " | ".join(row))
sys.exit(1 if bad else 0)
