#!/usr/bin/env python3
"""Checks the five languages of the UI strings against each other.

Reads the same Copy files as export_review.py and reports:
  missing      a string that exists in some languages of a Copy file but not in all five (a key without a translation);
  placeholder  a placeholder ($name, ${name}, {name}, %s, %d) that one language has and another lacks, compared with Russian;
  forbidden    the phrases the owner forbids in the app ("бесплатно, без рекламы", "free, no ads" and their spellings), in the strings and
               in the Swift/Kotlin/XML sources of the apps.

Usage:  python3 scripts/i18n/check_consistency.py [--all]     (--all prints every finding, not the first 40 of each kind)
Exit code 1 when anything was found.
"""
from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from export_review import LANGS, ROOT, extract  # noqa: E402

PLACEHOLDER = re.compile(r"\$\{\s*([A-Za-z_]\w*)\s*\}|\$([A-Za-z_]\w*)|\{([A-Za-z_]\w*)\}|(%\d*\$?[sd])")
FORBIDDEN = [
    re.compile(r"бесплатно[,\s]+без\s+рекламы", re.IGNORECASE),
    re.compile(r"free[,\s]+(?:and\s+)?(?:with\s+)?no\s+ads", re.IGNORECASE),
    re.compile(r"free[,\s]+(?:and\s+)?ad[- ]free", re.IGNORECASE),
    re.compile(r"ad[- ]free\s+and\s+free", re.IGNORECASE),
]
SCANNED = [ROOT / "composeApp/src", ROOT / "iosApp"]
SCANNED_SUFFIXES = {".kt", ".swift", ".xml", ".xcstrings", ".plist", ".json", ".strings"}


def placeholders(text: str) -> list[str]:
    """The simple placeholders of a text; a `${expression}` with code in it (a plural rule) is not compared."""
    return sorted("".join(filter(None, m.groups())) for m in PLACEHOLDER.finditer(text))


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--all", action="store_true")
    args = parser.parse_args()
    files = extract()

    missing_by_func: dict[tuple[str, str], list[tuple[str, list[str]]]] = {}
    findings: dict[str, list[str]] = {"missing": [], "placeholder": [], "forbidden": []}
    total = 0
    for stem, table in files.items():
        for key, texts in table.items():
            total += 1
            absent = [lang for lang in LANGS if lang not in texts]
            if absent:
                leaf = key.split(".", 1)[1] if "." in key else key
                # Extra forms of a plural (#2, #3, name~2) exist in the languages that need them: not a missing key.
                if re.fullmatch(r"#([2-9]|\d{2,})|.*~\d+|last", leaf):
                    continue
                func = key.split(".", 1)[0]
                missing_by_func.setdefault((stem, func), []).append((key, absent))
                continue
            reference = placeholders(texts["ru"])
            for lang in LANGS:
                if lang != "ru" and placeholders(texts[lang]) != reference:
                    findings["placeholder"].append(f"{stem}:{key}: {lang} {placeholders(texts[lang])} vs ru {reference}")
            for lang in LANGS:
                if any(p.search(texts[lang]) for p in FORBIDDEN):
                    findings["forbidden"].append(f"{stem}:{key}: {lang}: {texts[lang]}")

    for (stem, func), items in missing_by_func.items():
        all_keys = [k for k in files[stem] if k.split(".", 1)[0] == func]
        for lang in LANGS:
            gone = [k for k, absent in items if lang in absent]
            if gone and len(gone) == len(all_keys):
                findings["missing"].append(f"{stem}:{func}: no branch for {lang} (a default value?)")
            else:
                findings["missing"].extend(f"{stem}:{k}: no {lang}" for k in gone)

    for base in SCANNED:
        for path in sorted(base.rglob("*")):
            if path.suffix not in SCANNED_SUFFIXES or not path.is_file() or "/build/" in str(path) or "Test" in path.parts[-1] or "Tests/" in str(path) or "/Pods/" in str(path):
                continue
            try:
                lines = path.read_text(encoding="utf-8").split("\n")
            except (UnicodeDecodeError, OSError):
                continue
            for number, line in enumerate(lines, 1):
                if any(p.search(line) for p in FORBIDDEN):
                    findings["forbidden"].append(f"{path.relative_to(ROOT)}:{number}: {line.strip()[:160]}")

    print(f"{total} strings in {len(files)} Copy files, {len(LANGS)} languages")
    count = 0
    for kind, items in findings.items():
        items = sorted(set(items))
        print(f"\n{kind}: {len(items)}")
        for item in items if args.all else items[:40]:
            print(f"  {item}")
        if not args.all and len(items) > 40:
            print(f"  ... {len(items) - 40} more (--all)")
        count += len(items)
    print("\nOK" if count == 0 else f"\n{count} findings")
    return 1 if count else 0


if __name__ == "__main__":
    sys.exit(main())
