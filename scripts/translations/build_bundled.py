#!/usr/bin/env python3
"""Builds the translations that ship inside the app (stage 1 of the offline translations plan).

Editions of QuranEnc (`qe:`), quran.com (`qc:84`) and alquran.cloud (`ru.muntahab`) are bundled; the last two as the app
downloads them (text of alquran.cloud unchanged, quran.com with footnote markers and tags removed, no footnotes).
An edition that only tanzil.net has (`ru.kalam`, in TANZIL_ONLY: a plain file `sura|aya|text`, no API, not on alquran.cloud) is
bundled the same way, in the numbering of its source file; where that differs from the standard one (Kalam Sharif: Al-Fatiha) the
app declares the mapping in the catalog (AyahRemap), the file keeps the text exactly as Tanzil has it.

For every edition of EDITIONS from QuranEnc it downloads the 114 surahs
(https://quranenc.com/api/v1/translation/sura/{key}/{sura}, the same address the app uses), checks them (114 surahs, 6236 ayahs,
the ayah count of every surah, no empty text) and writes
composeApp/src/commonMain/composeResources/files/translations/{key with ':' -> '_'}.tsvgz
plus the manifest index.json next to the files.

The extension is .tsvgz, not .tsv.gz: the Android Gradle plugin unpacks assets named *.gz while merging them (the app
would then ship the big text and not find the file).

File format: gzip (level 9, mtime 0) of UTF-8 text, one line per ayah, `\\n` as the line end:

    sura <TAB> aya <TAB> translation <TAB> footnotes

The text is exactly what the API returns (the terms of QuranEnc forbid changing it: the markers like [9] stay). Only the
framing characters are escaped inside a field, so that one ayah is one line of four fields:

    backslash -> two backslashes, newline -> backslash + n, tab -> backslash + t, carriage return -> backslash + r

Unescaping is the reverse, read left to right. Footnotes are the `footnotes` field of the API (empty when there are none).

Re-run to refresh the editions, then commit the files:  python3 scripts/translations/build_bundled.py [key ...]
Python 3, standard library only.
"""
import gzip
import hashlib
import json
import re
import sys
import time
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

API = "https://quranenc.com/api/v1/"
CLOUD_API = "https://api.alquran.cloud/v1/"
COM_API = "https://api.quran.com/api/v4/"
SURAH_COUNT = 114
AYAH_COUNT = 6236
AYAHS = [
    7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
    112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85,
    54, 53, 89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
    14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42,
    29, 19, 36, 25, 22, 17, 19, 26, 30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11,
    11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6,
]
# key -> language of the text
# Origins: `qe:` = QuranEnc, `qc:` = quran.com (resource id), anything else = an edition id of alquran.cloud (`ru.muntahab`).
EDITIONS = {
    "qc:84": "en",
    "ru.muntahab": "ru",
    "qe:turkish_shahin": "tr",
    "qe:tajik_arifi": "tg",
    "qe:uzbek_sadiq": "uz",
    "ru.kalam": "ru",
}
# Editions that only tanzil.net has (https://tanzil.net/trans/?transID={id}&type=txt-2).
TANZIL_ONLY = {"ru.kalam"}
TANZIL = "https://tanzil.net/trans/?transID={id}&type=txt-2"
OUT = Path(__file__).resolve().parents[2] / "composeApp/src/commonMain/composeResources/files/translations"


def get_json(url):
    last = None
    for attempt in range(5):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "quran-hifz-build/1.0"})
            with urllib.request.urlopen(req, timeout=60) as response:
                return json.loads(response.read().decode("utf-8"))
        except Exception as error:  # noqa: BLE001 - retried, then reported
            last = error
            time.sleep(1 + attempt * 2)
    raise RuntimeError(f"{url}: {last}")


def escape(field):
    return field.replace("\\", "\\\\").replace("\n", "\\n").replace("\t", "\\t").replace("\r", "\\r")


def clean_quran_com(raw):
    """The same cleaning as TranslationText.cleanQuranCom of the app (footnote markers with their number, tags, entities)."""
    text = raw
    if "<" in text:
        text = re.sub(r"<sup\b[^>]*>[\s\S]*?</sup>", "", text, flags=re.IGNORECASE)
        text = re.sub(r"<br\s*/?>", " ", text, flags=re.IGNORECASE)
        text = re.sub(r"<[^>]*>", "", text)
    if "&" in text:
        text = re.sub(r"&(#x[0-9a-fA-F]+|#[0-9]+|[a-zA-Z]+);", decode_entity, text)
    return re.sub(r"\s+", " ", text).strip()


def decode_entity(match):
    body = match.group(1)
    if body[:2] in ("#x", "#X"):
        code = int(body[2:], 16)
    elif body.startswith("#"):
        code = int(body[1:])
    else:
        named = {"amp": "&", "lt": "<", "gt": ">", "quot": '"', "apos": "'", "nbsp": " "}.get(body.lower())
        return named if named is not None else match.group(0)
    return chr(code) if 1 <= code <= 0xFFFF and not 0xD800 <= code <= 0xDFFF else match.group(0)


def lines_from_texts(key, texts):
    """texts: the 6236 texts in the order of the Quran."""
    if len(texts) != AYAH_COUNT:
        raise RuntimeError(f"{key}: {len(texts)} ayahs, expected {AYAH_COUNT}")
    lines, n = [], 0
    for sura in range(1, SURAH_COUNT + 1):
        for index in range(1, AYAHS[sura - 1] + 1):
            text = texts[n]
            n += 1
            if not text or not text.strip():
                raise RuntimeError(f"{key} {sura}:{index}: empty text")
            lines.append("\t".join([str(sura), str(index), escape(text), ""]))
    return ("\n".join(lines) + "\n").encode("utf-8")


def fetch_alquran_cloud(key):
    """GET /v1/quran/{id}: the same request and the same text as WholeTranslation.fromAlquranCloud (text unchanged)."""
    surahs = get_json(f"{CLOUD_API}quran/{key}")["data"]["surahs"]
    if len(surahs) != SURAH_COUNT:
        raise RuntimeError(f"{key}: {len(surahs)} surahs")
    texts = []
    for number, surah in enumerate(surahs, start=1):
        if surah["number"] != number or len(surah["ayahs"]) != AYAHS[number - 1]:
            raise RuntimeError(f"{key} {number}: {len(surah['ayahs'])} ayahs")
        texts += [ayah["text"] for ayah in surah["ayahs"]]
    return lines_from_texts(key, texts)


def fetch_quran_com(key):
    """GET /quran/translations/{id}: the 6236 verses in order, cleaned like WholeTranslation.fromQuranCom."""
    verses = get_json(f"{COM_API}quran/translations/{key.split(':', 1)[1]}")["translations"]
    return lines_from_texts(key, [clean_quran_com(verse["text"]) for verse in verses])


def fetch_tanzil(key):
    """A tanzil.net text file: `sura|aya|text` lines after `#` comments. The 6236 lines are kept in the order and numbering of the
    source (the surah has as many lines as the standard one; the app maps the places where a source counts differently)."""
    request = urllib.request.Request(TANZIL.format(id=key), headers={"User-Agent": "quran-hifz-build/1.0"})
    with urllib.request.urlopen(request, timeout=120) as response:
        raw = response.read().decode("utf-8")
    rows = {}
    for line in raw.split("\n"):
        line = line.rstrip("\r")
        if not line.strip() or line.startswith("#"):
            continue
        sura, aya, text = line.split("|", 2)
        rows[(int(sura), int(aya))] = text
    lines = []
    for sura in range(1, SURAH_COUNT + 1):
        for index in range(1, AYAHS[sura - 1] + 1):
            text = rows.get((sura, index), "")
            if not text.strip():
                raise RuntimeError(f"{key} {sura}:{index}: empty text")
            lines.append("\t".join([str(sura), str(index), escape(text), ""]))
    if len(rows) != AYAH_COUNT:
        raise RuntimeError(f"{key}: {len(rows)} lines, expected {AYAH_COUNT}")
    return ("\n".join(lines) + "\n").encode("utf-8")


def fetch_edition(key):
    if key in TANZIL_ONLY:
        return fetch_tanzil(key)
    if key.startswith("qc:"):
        return fetch_quran_com(key)
    if not key.startswith("qe:"):
        return fetch_alquran_cloud(key)
    assert sum(AYAHS) == AYAH_COUNT and len(AYAHS) == SURAH_COUNT
    remote = key.split(":", 1)[1]
    lines = []
    for sura in range(1, SURAH_COUNT + 1):
        result = get_json(f"{API}translation/sura/{remote}/{sura}")["result"]
        if len(result) != AYAHS[sura - 1]:
            raise RuntimeError(f"{key} {sura}: {len(result)} ayahs, expected {AYAHS[sura - 1]}")
        for index, item in enumerate(result, start=1):
            if int(item["sura"]) != sura or int(item["aya"]) != index:
                raise RuntimeError(f"{key}: ayah {item['sura']}:{item['aya']} at {sura}:{index}")
            text = item["translation"]
            if not text or not text.strip():
                raise RuntimeError(f"{key} {sura}:{index}: empty text")
            lines.append("\t".join([str(sura), str(index), escape(text), escape(item.get("footnotes") or "")]))
    if len(lines) != AYAH_COUNT:
        raise RuntimeError(f"{key}: {len(lines)} ayahs, expected {AYAH_COUNT}")
    return ("\n".join(lines) + "\n").encode("utf-8")


def source_of(key):
    if key in TANZIL_ONLY:
        return "https://tanzil.net/trans/?transID=" + key
    if key.startswith("qe:"):
        return "https://quranenc.com/en/browse/" + key.split(":", 1)[1]
    if key.startswith("qc:"):
        return "https://api.quran.com/api/v4/quran/translations/" + key.split(":", 1)[1]
    return "https://api.alquran.cloud/v1/quran/" + key


def main():
    wanted = sys.argv[1:] or list(EDITIONS)
    OUT.mkdir(parents=True, exist_ok=True)
    versions = {t["key"]: t.get("version") for t in get_json(API + "translations/list")["translations"]}
    manifest_path = OUT / "index.json"
    manifest = {}
    if manifest_path.exists():
        manifest = {e["key"]: e for e in json.loads(manifest_path.read_text("utf-8"))["editions"]}
    for key in wanted:
        raw = fetch_edition(key)
        data = gzip.compress(raw, compresslevel=9, mtime=0)
        name = key.replace(":", "_") + ".tsvgz"
        (OUT / name).write_bytes(data)
        manifest[key] = {
            "key": key,
            "language": EDITIONS[key],
            "file": name,
            "version": versions.get(key.split(":", 1)[1]) if key.startswith("qe:") else None,
            "ayahs": AYAH_COUNT,
            "bytes": len(data),
            "sha256": hashlib.sha256(data).hexdigest(),
            "fetchedAt": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
            "source": source_of(key),
        }
        print(f"{key}: {len(data) // 1024} KB gzip, {len(raw) // 1024} KB raw, version {manifest[key]['version']}")
    ordered = [manifest[k] for k in EDITIONS if k in manifest]
    manifest_path.write_text(json.dumps({"editions": ordered}, ensure_ascii=False, indent=2) + "\n", "utf-8")


if __name__ == "__main__":
    main()
