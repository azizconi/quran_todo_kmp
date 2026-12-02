#!/usr/bin/env python3
"""Exports every UI string of the app for the native reviewers of Tajik, Uzbek and Turkish.

The words of the app live in Kotlin "Copy" files (composeApp/src/commonMain/kotlin/.../ui/i18n and common/i18n): one branch per language
(`AppLanguage.RU -> ...`, or `fun ru() = ...`), strings written as literals. This script reads those files without compiling them:
it finds the branches of every language, takes the string literals in each, names them (file, enclosing function, argument name or
position) and aligns the five languages by that name.

Output: docs/redesign/review/<lang>.csv for tg, uz and tr with the columns  key, ru, en, <lang>  (UTF-8 with BOM, so that Excel and
Google Sheets open Cyrillic and Latin letters right). Russian is the source text, English the second reference. The reviewer fills or
corrects the last column; docs/redesign/review is not committed.

Usage:  python3 scripts/i18n/export_review.py [--out DIR]

`extract()` is also used by check_consistency.py.
"""
from __future__ import annotations

import argparse
import csv
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SOURCES = [
    ROOT / "composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/i18n",
    ROOT / "composeApp/src/commonMain/kotlin/tj/app/quran_todo/common/i18n",
]
LANGS = ["ru", "en", "tg", "uz", "tr"]
TARGETS = ["tg", "uz", "tr"]

MARKER = re.compile(r"\bAppLanguage\.(RU|EN|TG|UZ|TR)((?:\s*,\s*AppLanguage\.(?:RU|EN|TG|UZ|TR))*)\s*->")
FUN_MARKER = re.compile(r"^\s*(?:private |internal )?fun (ru|en|tg|uz|tr)\(\)")
FUN_DECL = re.compile(r"\b(?:fun|val)\s+(?:<[^>]*>\s*)?(?:[A-Za-z_][\w.]*\.)?([A-Za-z_]\w*)")
NAMED_ARG = re.compile(r"([A-Za-z_]\w*)\s*=(?!=)")
HAS_LETTER = re.compile(r"[^\W\d_]", re.UNICODE)


class Literal:
    __slots__ = ("name", "text")

    def __init__(self, name: str | None, text: str):
        self.name = name
        self.text = text


def read_literals(code: str) -> list[Literal]:
    """The string literals of a piece of Kotlin, in order, each with the name of the argument it is assigned to (or None)."""
    out: list[Literal] = []
    i, n = 0, len(code)
    name: str | None = None
    ident_start = -1
    while i < n:
        c = code[i]
        if code.startswith("//", i):
            j = code.find("\n", i)
            i = n if j < 0 else j
            continue
        if code.startswith("/*", i):
            j = code.find("*/", i + 2)
            i = n if j < 0 else j + 2
            continue
        if c == '"':
            raw = code.startswith('"""', i)
            j = i + (3 if raw else 1)
            buf: list[str] = []
            depth = 0
            while j < n:
                d = code[j]
                if depth == 0 and raw and code.startswith('"""', j):
                    j += 3
                    break
                if depth == 0 and not raw and d == '"':
                    j += 1
                    break
                if d == "\\" and not raw and depth == 0 and j + 1 < n:
                    esc = code[j + 1]
                    if esc == "u" and j + 5 < n:
                        try:
                            buf.append(chr(int(code[j + 2 : j + 6], 16)))
                            j += 6
                            continue
                        except ValueError:
                            pass
                    buf.append({"n": "\n", "t": "\t", '"': '"', "\\": "\\", "$": "$", "'": "'"}.get(esc, esc))
                    j += 2
                    continue
                if d == "$" and j + 1 < n and code[j + 1] == "{":
                    depth += 1
                    buf.append("${")
                    j += 2
                    continue
                if depth > 0:
                    if d == "{":
                        depth += 1
                    elif d == "}":
                        depth -= 1
                    buf.append(d)
                    j += 1
                    continue
                buf.append(d)
                j += 1
            text = "".join(buf)
            if HAS_LETTER.search(text):
                out.append(Literal(name, text))
            name = None
            i = j
            continue
        m = NAMED_ARG.match(code, i) if (c.isalpha() or c == "_") and (i == 0 or not (code[i - 1].isalnum() or code[i - 1] == "_")) else None
        if m:
            name = m.group(1)
            i = m.end()
            continue
        i += 1
    return out


def branches(lines: list[str]) -> list[tuple[str, list[str], str, str]]:
    """(language, [languages sharing it], function name, code) for every language branch of a file, in order."""
    result = []
    func = "top"
    idx = 0
    while idx < len(lines):
        line = lines[idx]
        decl = FUN_DECL.search(line) if re.match(r"\s*(?:(?:private|internal|public|override|actual|expect)\s+)*(?:fun|val)\b", line) else None
        marker = MARKER.search(line)
        fun_marker = FUN_MARKER.match(line)
        if marker or fun_marker:
            indent = len(line) - len(line.lstrip())
            if marker:
                langs = [x.lower() for x in re.findall(r"AppLanguage\.(RU|EN|TG|UZ|TR)", marker.group(0))]
                first = line[marker.end():]
            else:
                langs = [fun_marker.group(1)]
                first = line[fun_marker.end():]
            body = [first]
            j = idx + 1
            while j < len(lines):
                nxt = lines[j]
                if nxt.strip() == "":
                    body.append(nxt)
                    j += 1
                    continue
                nind = len(nxt) - len(nxt.lstrip())
                if nind <= indent and not nxt.lstrip().startswith((")", "}")):
                    break
                body.append(nxt)
                j += 1
            result.append((langs[0], langs, func, "\n".join(body)))
            idx = j
            continue
        if decl and not marker:
            func = decl.group(1)
        idx += 1
    return result


def extract() -> dict[str, dict[str, dict[str, str]]]:
    """{file stem: {key: {lang: text}}}. A key is `function.argument` (or `function.#n` for a literal without a name; `~k` marks repeats)."""
    files: dict[str, dict[str, dict[str, str]]] = {}
    for folder in SOURCES:
        for path in sorted(folder.glob("*.kt")):
            lines = path.read_text(encoding="utf-8").split("\n")
            found = branches(lines)
            if not found:
                continue
            per_lang_count: dict[tuple[str, str], int] = {}
            table: dict[str, dict[str, str]] = {}
            for lang, shared, func, code in found:
                for target_lang in shared:
                    # The k-th branch of a language in the same function lines up with the k-th branch of the others.
                    occurrence = per_lang_count.get((target_lang, func), 0)
                    per_lang_count[(target_lang, func)] = occurrence + 1
                    seen: dict[str, int] = {}
                    unnamed = 0
                    for literal in read_literals(code):
                        if literal.name:
                            seen[literal.name] = seen.get(literal.name, 0) + 1
                            leaf = literal.name if seen[literal.name] == 1 else f"{literal.name}~{seen[literal.name]}"
                        else:
                            unnamed += 1
                            leaf = f"#{unnamed}"
                        key = f"{func}[{occurrence}].{leaf}" if occurrence else f"{func}.{leaf}"
                        table.setdefault(key, {})[target_lang] = literal.text
            files[path.stem] = table
    return files


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--out", type=Path, default=ROOT / "docs/redesign/review")
    args = parser.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)
    files = extract()
    for target in TARGETS:
        path = args.out / f"{target}.csv"
        rows = 0
        with path.open("w", encoding="utf-8-sig", newline="") as handle:
            writer = csv.writer(handle)
            writer.writerow(["key", "ru", "en", target])
            for stem, table in files.items():
                for key, texts in table.items():
                    # Same text in every language (a code, a name): nothing to review.
                    if len({texts.get(lang) for lang in LANGS}) == 1:
                        continue
                    writer.writerow([f"{stem}:{key}", texts.get("ru", ""), texts.get("en", ""), texts.get(target, "")])
                    rows += 1
        print(f"{path.relative_to(ROOT) if path.is_relative_to(ROOT) else path}: {rows} strings")
    return 0


if __name__ == "__main__":
    sys.exit(main())
