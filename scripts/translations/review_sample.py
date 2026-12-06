#!/usr/bin/env python3
"""Prints the fixed review sample of one edition next to an English reference (Taqi Usmani, qc:84, bundled in the app).
Usage:
    python3 scripts/translations/review_sample.py <quranenc_key>                 # a mirror file build/translations_mirror/qe_<key>.tsvgz
    python3 scripts/translations/review_sample.py --tsv FILE [--remap tz:ru.kalam]   # a file written by `build_mirror.py verify --dir`
With --remap the declared numbering table of build_mirror.REMAPS is applied (the text is not edited, only its place); an ayah the
table leaves empty is printed as "(no text: declared)"."""
import argparse, gzip, sys
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(Path(__file__).resolve().parent))
SAMPLE = [(1, range(1, 8)), (2, range(124, 142)), (2, [255]), (7, [54]), (19, [58]), (20, [5]), (48, [10]),
          (112, range(1, 5)), (113, range(1, 6)), (114, range(1, 7))]
def load_lines(text):
    out = {}
    for line in text.splitlines():
        s, a, t, notes = (line.split("\t") + ["", ""])[:4]
        out[(int(s), int(a))] = (t.replace("\\n", " "), notes.replace("\\n", " "))
    return out
ap = argparse.ArgumentParser()
ap.add_argument("key", nargs="?")
ap.add_argument("--tsv")
ap.add_argument("--remap")
args = ap.parse_args()
if args.tsv:
    ed = load_lines(Path(args.tsv).read_text("utf-8"))
else:
    ed = load_lines(gzip.open(ROOT / "build/translations_mirror" / f"qe_{args.key}.tsvgz", "rt", encoding="utf-8").read())
if args.remap:
    from build_mirror import apply_remap
    mapped = apply_remap(args.remap, {k: v[0] for k, v in ed.items()})
    ed = {k: (v, "") for k, v in mapped.items()}
ref = load_lines(gzip.open(ROOT / "composeApp/src/commonMain/composeResources/files/translations/qc_84.tsvgz", "rt", encoding="utf-8").read())
for s, ayahs in SAMPLE:
    for a in ayahs:
        t, n = ed[(s, a)]
        print(f"### {s}:{a}\nREF (English, Taqi Usmani): {ref[(s, a)][0]}\nEDITION: {t or '(no text: declared)'}")
        if n.strip():
            print(f"EDITION FOOTNOTES: {n[:600]}")
        print()
