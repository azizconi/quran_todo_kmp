#!/usr/bin/env python3
"""Prints the fixed review sample of one edition next to the English Saheeh reference.
Usage: python3 scripts/translations/review_sample.py <edition_key_without_qe>   e.g. german_bubenheim"""
import gzip, sys
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2]
SAMPLE = [(1, range(1, 8)), (2, range(124, 142)), (2, [255]), (7, [54]), (19, [58]), (20, [5]), (48, [10]),
          (112, range(1, 5)), (113, range(1, 6)), (114, range(1, 7))]
def load(path):
    out = {}
    for line in gzip.open(path, "rt", encoding="utf-8").read().splitlines():
        s, a, text, notes = (line.split("\t") + ["", ""])[:4]
        out[(int(s), int(a))] = (text.replace("\\n", " "), notes.replace("\\n", " "))
    return out
key = sys.argv[1]
ed = load(ROOT / "build/translations_mirror" / f"qe_{key}.tsvgz")
ref = load(ROOT / "composeApp/src/commonMain/composeResources/files/translations/qe_english_saheeh.tsvgz")
for s, ayahs in SAMPLE:
    for a in ayahs:
        t, n = ed[(s, a)]
        print(f"### {s}:{a}\nREF (English, Saheeh International): {ref[(s, a)][0]}\nEDITION: {t}")
        if n.strip():
            print(f"EDITION FOOTNOTES: {n[:600]}")
        print()
