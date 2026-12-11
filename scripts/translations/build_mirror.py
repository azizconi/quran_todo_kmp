#!/usr/bin/env python3
"""Builds the downloadable translations of more languages (stage 2 of docs/redesign/MORE_LANGUAGES_PLAN.md).

Three steps, each its own command:

    python3 scripts/translations/build_mirror.py fetch [key ...]   # QuranEnc -> build/translations_mirror/*.tsvgz + index.json
    python3 scripts/translations/build_mirror.py check             # checks every file -> build/translations_mirror/report.md
    python3 scripts/translations/build_mirror.py catalog           # writes GeneratedTranslations.kt for the app
    python3 scripts/translations/build_mirror.py verify KEY... --dir DIR   # fetch + check_edition of any source (see below)
    python3 scripts/translations/build_mirror.py publish --repo OWNER/NAME [--all] [--yes]   # the mirror (stage 3)

`fetch` downloads every edition of scripts/translations/wave_a.json and wave_b.json from QuranEnc, surah by surah (the same request the app
uses, with the checks of build_bundled.py: 114 surahs, the ayah count of every surah, no empty text), and writes it in the
format of the bundled files (see build_bundled.py). The text is never changed (QuranEnc terms; AGENTS.md). An edition that is
already in the output folder in the same version is not downloaded again (--refresh downloads it anyway). The name, the
version and the publisher line come from the QuranEnc home page, which lists every edition (the API list misses some).

The output folder is the mirror: these files are what stage 3 publishes on our own server. It is under build/ and is not
committed (25 languages are ~15 MB).

`check` runs the automated part of the translation check of AGENTS.md on every file and writes a report. Hard failures
(wrong ayah count, empty ayah, a broken file) make it exit with 1; the other findings are listed for a person to judge:
an ayah number inside the text, markup, the same text as the previous ayah, letters of another script inside a word, and the
Ismail/Israil pair checked against the Arabic ayah (the error found in Ayati 2:127). Every finding is decided in
docs/redesign/TRANSLATION_QUALITY.md before the edition is approved.

`verify` runs the same check_edition on editions of ANY source, by key: `qe:id` (QuranEnc), `qc:id` (quran.com), `tz:id`
(tanzil.net, plain text `sura|aya|text`) or an alquran.cloud id (`de.zaidan`). The files go to --dir (outside the repository,
never committed); the result is printed. An edition whose numbering differs from the standard one is checked after its declared
mapping (REMAPS, the same table as AyahRemap in the catalog; text is not edited, only its place), and the ayahs the mapping
leaves empty are listed in ALLOWED_EMPTY. `tz:` editions are also written as a bundled `.tsvgz` with --bundle (source numbering).

`catalog` writes composeApp/.../data/translation/GeneratedTranslations.kt from wave_a.json and index.json: the new text
languages and the editions. An edition with "approved": false in wave_a.json is in the catalog but never offered.

`publish` puts the files on our mirror: the GitHub Release `translations` of the repository (stage 3). The app reads
`index.json` there, downloads one `.tsvgz` and stores it only when its size and sha256 match and its version is the newest
the app knows; otherwise it asks QuranEnc surah by surah. Only approved editions are published (--all adds those still
waiting, for readers testing a debug build). Every file is checked again (sum, 6236 ayahs) and a failure stops the publish.
Without --yes it only prints what it would do. The files go up first and the index last, so the index never names a file
that is not there. Needs the GitHub CLI (`gh auth login`). Do not publish before QuranEnc has answered the letter of stage 0
(docs/redesign/TRANSLATION_LETTERS.md §1a).

Python 3, standard library only.
"""
import argparse
import gzip
import hashlib
import html
import json
import re
import shutil
import subprocess
import sys
import unicodedata
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from build_bundled import AYAH_COUNT, AYAHS, fetch_edition  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
# Wave A (stage 2) and wave B (stage 8); a language of both would have its editions joined, in this order.
CONFIGS = [Path(__file__).resolve().parent / name for name in ("wave_a.json", "wave_b.json")]
OUT = ROOT / "build/translations_mirror"
QURAN = ROOT / "composeApp/src/commonMain/composeResources/files/quran/quran-uthmani.tsv"
KOTLIN = ROOT / "composeApp/src/commonMain/kotlin/tj/app/quran_todo/data/translation/GeneratedTranslations.kt"
HOME = "https://quranenc.com/en/home"


def load_config():
    languages = {}
    for path in CONFIGS:
        if not path.exists():
            continue
        for language in json.loads(path.read_text("utf-8"))["languages"]:
            if language["code"] in languages:
                languages[language["code"]]["editions"] += language["editions"]
            else:
                languages[language["code"]] = dict(language, editions=list(language["editions"]))
    return {"languages": list(languages.values())}


def editions(config):
    for language in config["languages"]:
        for edition in language["editions"]:
            yield language, edition


def get_text(url):
    request = urllib.request.Request(url, headers={"User-Agent": "quran-hifz-build/1.0"})
    with urllib.request.urlopen(request, timeout=120) as response:
        return response.read().decode("utf-8")


def home_cards():
    """key -> (version, title, publisher line) from the QuranEnc home page."""
    page = get_text(HOME)
    pattern = re.compile(
        r'tab_card_header.*?\d\d/\d\d/\d{4}\s*-\s*V([\d.]+).*?<h2[^>]*>\s*(.*?)\s*</h2>\s*<span[^>]*><small>(.*?)</small>'
        r'.*?/en/browse/([a-z_]+)"',
        re.S,
    )
    cards = {}
    for version, title, line, key in pattern.findall(page):
        clean = lambda text: " ".join(html.unescape(re.sub(r"<[^>]+>", "", text)).split())  # noqa: E731
        cards.setdefault(key, (version, clean(title), clean(line)))
    return cards


def read_manifest():
    path = OUT / "index.json"
    if not path.exists():
        return {}
    return {e["key"]: e for e in json.loads(path.read_text("utf-8"))["editions"]}


def write_manifest(manifest, config):
    order = [f"qe:{e['key']}" for _, e in editions(config)]
    rows = [manifest[k] for k in order if k in manifest]
    (OUT / "index.json").write_text(json.dumps({"editions": rows}, ensure_ascii=False, indent=2) + "\n", "utf-8")


def cmd_fetch(args):
    config = load_config()
    OUT.mkdir(parents=True, exist_ok=True)
    cards = home_cards()
    manifest = read_manifest()
    wanted = set(args.keys)
    failures = []
    for language, edition in editions(config):
        remote = edition["key"]
        if wanted and remote not in wanted:
            continue
        if remote not in cards:
            raise SystemExit(f"{remote}: not on the QuranEnc home page")
        version, title, publisher = cards[remote]
        key = f"qe:{remote}"
        name = key.replace(":", "_") + ".tsvgz"
        known = manifest.get(key)
        if known and known.get("version") == version and (OUT / name).exists() and not args.refresh:
            print(f"{key}: {version} already here")
            continue
        try:
            raw = fetch_edition(key)
        except RuntimeError as error:
            # An edition that does not come whole (an empty ayah) is reported and left out; the others go on.
            failures.append(f"{key}: {error}")
            print(f"{key}: FAILED {error}")
            continue
        data = gzip.compress(raw, compresslevel=9, mtime=0)
        (OUT / name).write_bytes(data)
        manifest[key] = {
            "key": key,
            "language": language["code"],
            "file": name,
            "version": version,
            "title": title,
            "publisher": publisher,
            "ayahs": AYAH_COUNT,
            "bytes": len(data),
            "sha256": hashlib.sha256(data).hexdigest(),
            "fetchedAt": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
            "source": "https://quranenc.com/en/browse/" + remote,
        }
        write_manifest(manifest, config)
        print(f"{key}: {len(data) // 1024} KB gzip, {len(raw) // 1024} KB raw, version {version}")
    if failures:
        raise SystemExit("not fetched:\n" + "\n".join(failures))


# -- check ---------------------------------------------------------------------------------------------------------------

def unescape(field):
    out, i = [], 0
    while i < len(field):
        c = field[i]
        if c == "\\" and i + 1 < len(field):
            out.append({"n": "\n", "t": "\t", "r": "\r", "\\": "\\"}.get(field[i + 1], field[i + 1]))
            i += 2
        else:
            out.append(c)
            i += 1
    return "".join(out)


def read_tsvgz(path):
    rows = {}
    for line in gzip.decompress(path.read_bytes()).decode("utf-8").split("\n"):
        if not line:
            continue
        parts = line.split("\t")
        rows[(int(parts[0]), int(parts[1]))] = unescape(parts[2])
    return rows


def strip_marks(text):
    return "".join(c for c in unicodedata.normalize("NFD", text) if not unicodedata.category(c).startswith("M"))


def arabic_norm(text):
    text = strip_marks(text).replace("ـ", "")
    for a, b in (("ٱ", "ا"), ("أ", "ا"), ("إ", "ا"), ("آ", "ا"), ("ی", "ي"), ("ى", "ي"), ("ک", "ك"), ("ې", "ي"), ("ێ", "ي")):
        text = text.replace(a, b)
    return text


def arabic_ayahs():
    rows = {}
    for line in QURAN.read_text("utf-8").split("\n"):
        if line.startswith("A\t"):
            parts = line.split("\t")
            rows[(int(parts[2]), int(parts[3]))] = arabic_norm(parts[-1])
    assert len(rows) == AYAH_COUNT, len(rows)
    return rows


# Letters of each script, by Unicode block.
SCRIPTS = {
    "latin": r"A-Za-zÀ-ɏḀ-ỿ",
    "cyrillic": r"Ѐ-ӿԀ-ԯ",
    "arabic": r"؀-ۿݐ-ݿﭐ-﷿ﹰ-﻿",
    "bengali": r"ঀ-৿",
    "devanagari": r"ऀ-ॿ",
    "ethiopic": r"ሀ-᎟",
    "malayalam": r"ഀ-ൿ",
    "tamil": r"஀-௿",
    "greek": r"Ͱ-Ͽἀ-῿",
    "georgian": r"Ⴀ-ჿ",
    "hebrew": r"֐-׿",
    "han": r"一-鿿",
    "japanese": r"぀-ヿ一-鿿",
    "hangul": r"가-힯ᄀ-ᇿ",
    "thai": r"฀-๿",
    "khmer": r"ក-៿",
    "gujarati": r"઀-૿",
    "telugu": r"ఀ-౿",
    "kannada": r"ಀ-೿",
    "gurmukhi": r"਀-੿",
    "sinhala": r"඀-෿",
    "nko": r"߀-߿",
}

# The Ismail/Israil pair: the start of the name in each script (lowercase, marks removed). A pattern that finds the name in
# few of the ayahs that name it in Arabic is reported as "pattern unverified": then a person checks those ayahs.
ARABIC_NAMES = {"ismail": r"اسمعيل|اسماعيل", "israil": r"اسرءيل|اسرائيل|اسراييل"}
NAME_STEMS = {
    "latin": {"ismail": r"\b(isma|ismo|ishma|isima|ysma)", "israil": r"\b(isra|izra|isro|isira|ysra|ishra)"},
    "cyrillic": {"ismail": r"\b(исма|ысма|исмо|ысмо)", "israil": r"\b(исра|изра|исро|ысра|ысыра|исыра|изро)"},
    # Arabic, Urdu, Persian, Pashto, Uyghur (ئىسمائىل), Sorani and Badini Kurdish (ئیسماعیل), after arabic_norm.
    "arabic": {"ismail": r"[اىي]سما?[عئي][يى]?ل", "israil": r"[اىي]سرا[ءئي][يى]?ل|[اىي]سرءيل"},
    "bengali": {"ismail": r"ইসমা|ইস্মা", "israil": r"ইসরা|ইস্রা"},
    "devanagari": {"ismail": r"इस्मा|इसमा", "israil": r"इस्रा|इसरा|इस्राई"},
    "ethiopic": {"ismail": r"ኢስማ|እስማ|ኢስመ", "israil": r"እስራ|ኢስራ"},
    "malayalam": {"ismail": r"ഇസ്മാ|ഇസ്മ", "israil": r"ഇസ്രാ|ഇസ്റാ|ഇസ്ര"},
    "tamil": {"ismail": r"இஸ்மா|இஸ்மா", "israil": r"இஸ்ரா|இஸ்ராயீ"},
    # Wave B. A script whose stems find the name in few ayahs is reported as unverified, and a person checks those ayahs.
    "greek": {"ismail": r"ισμα", "israil": r"ισρα"},
    "georgian": {"ismail": r"ისმა", "israil": r"ისრა"},
    "hebrew": {"ismail": r"ישמע|איסמא|אסמאע", "israil": r"ישרא|איסרא"},
    "han": {"ismail": r"易司马|伊斯玛|伊斯马|以实玛", "israil": r"以色列|伊斯拉"},
    "japanese": {"ismail": r"イスマ", "israil": r"イスラーイール|イスラエル|イスラーイ"},
    "hangul": {"ismail": r"이스마", "israil": r"이스라"},
    "thai": {"ismail": r"อิสมา", "israil": r"อิสรออี|อิสรา|อิสรอ"},
    "khmer": {"ismail": r"ស្មា", "israil": r"ស្រា"},
    "gujarati": {"ismail": r"ઇસ્મા|ઈસ્મા|ઇસમા", "israil": r"ઇસ્રા|ઈસ્રા|ઇસરા"},
    "telugu": {"ismail": r"ఇస్మా|ఇస్మ", "israil": r"ఇస్రా|ఇస్ర"},
    "kannada": {"ismail": r"ಇಸ್ಮಾ|ಇಸ್ಮ", "israil": r"ಇಸ್ರಾ|ಇಸ್ರ"},
    "gurmukhi": {"ismail": r"ਇਸਮਾ|ਇਸਮਾ|ਇਸ੍ਮਾ", "israil": r"ਇਸਰਾ|ਇਸ੍ਰਾ"},
    "sinhala": {"ismail": r"ඉස්මා|ඉස්මා", "israil": r"ඉස්රා|ඉස්රා"},
    "nko": {"ismail": r"ߌߛߡߊ", "israil": r"ߌߛߙߊ"},
}


def pearson(xs, ys):
    n = len(xs)
    mx, my = sum(xs) / n, sum(ys) / n
    sx = sum((x - mx) ** 2 for x in xs) ** 0.5
    sy = sum((y - my) ** 2 for y in ys) ** 0.5
    if sx == 0 or sy == 0:
        return 0.0
    return sum((x - mx) * (y - my) for x, y in zip(xs, ys)) / (sx * sy)


def alignment_findings(rows, arabic, window=24, step=12, reach=4, gain=0.3):
    """Lines of the edition that sit under the wrong Arabic ayah (the translator numbers the ayahs differently, or merges and
    splits some): the length of every ayah is compared with the Arabic one, window by window, with the text shifted by 0, +-1 ... +-reach.
    A window where a shift correlates clearly better than no shift is reported ("surah:first-last shift s"). Text is never moved,
    this only finds what a person has to look at."""
    found = []
    for sura, count in enumerate(AYAHS, start=1):
        if count < 8:
            continue
        ar = [len(arabic[(sura, a)]) for a in range(1, count + 1)]
        ed = [len(rows.get((sura, a), "")) for a in range(1, count + 1)]
        first = 0
        while first < count:
            last = min(count, first + window)
            if last - first < 8:
                break
            best = (pearson(ar[first:last], ed[first:last]), 0)
            for shift in range(-reach, reach + 1):
                if shift == 0 or first + shift < 0 or last + shift > count:
                    continue
                best = max(best, (pearson(ar[first:last], ed[first + shift:last + shift]), shift))
            zero = pearson(ar[first:last], ed[first:last])
            if best[1] != 0 and best[0] - zero > gain and best[0] > 0.65:
                found.append(f"{sura}:{first + 1}-{last} shift {best[1]:+d} (r {zero:.2f} -> {best[0]:.2f})")
            first += step
    return found


def check_edition(rows, arabic, script, allowed_missing=frozenset()):
    """allowed_missing: ayahs the edition legitimately has no text for (a declared mapping leaves them empty); rows then has them removed."""
    hard, soft = [], {}
    if len(rows) + len(allowed_missing) != AYAH_COUNT:
        hard.append(f"{len(rows)} ayahs, expected {AYAH_COUNT - len(allowed_missing)}")
    for sura, count in enumerate(AYAHS, start=1):
        for aya in range(1, count + 1):
            if (sura, aya) in allowed_missing:
                continue
            if not rows.get((sura, aya), "").strip():
                hard.append(f"{sura}:{aya} empty")
    keys = sorted(rows)
    add = lambda kind, key: soft.setdefault(kind, []).append(f"{key[0]}:{key[1]}")  # noqa: E731
    own = SCRIPTS[script]
    # Chinese characters are part of Japanese: the two blocks overlap and are never "another script" of each other.
    overlapping = {"han": {"japanese"}, "japanese": {"han"}}.get(script, set())
    others = [p for name, p in SCRIPTS.items() if name != script and name != "arabic" and name not in overlapping]
    for prev, key in zip([None] + keys, keys):
        text = rows[key]
        # The danda (।, ॥) is shared by the Indic scripts although Unicode puts it in the Devanagari block.
        plain = text.replace("\u0964", " ").replace("\u0965", " ")
        if re.match(r"^\s*[\(\[]?\d+[\)\].]\s", text):
            add("ayah number at the start of the text", key)
        if re.search(r"<[a-zA-Z/]|&[a-z]+;", text):
            add("markup in the text", key)
        # The translator's commentary of ru.muntahab: markup that the apps split off and draw as a note (TranslationCommentary).
        if "[[" in text or "]]" in text:
            add("markup [[...]] - explained by renderer (TranslationCommentary), expected for ru.muntahab only", key)
        if prev and len(text) > 20 and rows[prev] == text:
            add("same text as the previous ayah", key)
        # A word that mixes the letters of this script with those of another one (OCR: "IIарвардигори").
        for other in others:
            if re.search(f"[{own}][{other}]|[{other}][{own}]", plain):
                add("letters of two scripts in one word", key)
                break
    # Ismail / Israil against the Arabic ayah.
    stems = NAME_STEMS[script]
    named, found = 0, 0
    for key, ar in arabic.items():
        text = rows.get(key, "")
        # Marks are removed only where they are accents (Latin, Cyrillic): in the Indic scripts and Ethiopic they are vowels.
        if script == "arabic":
            norm = arabic_norm(text)
        elif script in ("latin", "cyrillic", "greek"):
            norm = strip_marks(text).lower()
        else:
            norm = text
        has = {n: bool(re.search(p, ar)) for n, p in ARABIC_NAMES.items()}
        got = {n: bool(re.search(p, norm)) for n, p in stems.items()}
        if has["ismail"]:
            named += 1
            found += got["ismail"]
        for a, b in (("ismail", "israil"), ("israil", "ismail")):
            if has[a] and not has[b] and got[b] and not got[a]:
                add(f"Arabic names {a.capitalize()}, the translation only {b.capitalize()}", key)
    coverage = f"{found} of {named} ayahs that name Ismail"
    shifted = alignment_findings(rows, arabic)
    if shifted:
        soft["numbering looks shifted against the Arabic (lengths)"] = shifted
    return hard, soft, coverage


def cmd_check(args):
    config = load_config()
    manifest = read_manifest()
    arabic = arabic_ayahs()
    lines = [
        "# Translation check report",
        "",
        f"Generated {datetime.now(timezone.utc).strftime('%Y-%m-%d %H:%M')} UTC by scripts/translations/build_mirror.py check.",
        "Hard failures block the edition. Every other finding is judged by a person and recorded in",
        "docs/redesign/TRANSLATION_QUALITY.md (AGENTS.md: translations and tafsirs). The text is never edited by us.",
        "",
    ]
    failed = False
    for language, edition in editions(config):
        key = f"qe:{edition['key']}"
        entry = manifest.get(key)
        lines.append(f"## {key} ({language['code']}, {edition['kind']}, {edition['role']})")
        if not entry or not (OUT / entry["file"]).exists():
            lines += ["", "- **not fetched**", ""]
            failed = True
            continue
        data = (OUT / entry["file"]).read_bytes()
        if hashlib.sha256(data).hexdigest() != entry["sha256"]:
            lines += ["", "- **HARD: the file does not match its checksum**", ""]
            failed = True
            continue
        rows = read_tsvgz(OUT / entry["file"])
        hard, soft, coverage = check_edition(rows, arabic, language["script"])
        lines += ["", f"{entry['title']} · version {entry['version']} · {entry['bytes'] // 1024} KB", f"Publisher: {entry['publisher']}", ""]
        for item in hard[:20]:
            lines.append(f"- **HARD: {item}**")
        failed |= bool(hard)
        lines.append(f"- Ismail/Israil check: name found in {coverage}" + ("" if coverage.split()[0] != "0" else " — pattern unverified, check by hand"))
        if not soft:
            lines.append("- no other findings")
        for kind, where in soft.items():
            shown = ", ".join(where[:12]) + (f" … (+{len(where) - 12})" if len(where) > 12 else "")
            lines.append(f"- {kind}: {len(where)} — {shown}")
        lines.append("")
    (OUT / "report.md").write_text("\n".join(lines), "utf-8")
    print(f"report: {OUT / 'report.md'}")
    if failed:
        raise SystemExit(1)


# -- verify: any source ----------------------------------------------------------------------------------------------------

TANZIL = "https://tanzil.net/trans/?transID={id}&type=txt-2"

# Editions whose numbering differs from the standard one (basmala of Al-Fatiha = 1:1). The same table as AyahRemap in
# TranslationCatalog.kt: standard ayah -> the source ayahs shown there (joined with a space). The standard ayahs that are not
# listed have no text (ALLOWED_EMPTY): Kalam Sharif does not count the basmala as an ayah (owner decision 2026-12-06).
REMAPS = {
    "tz:ru.kalam": {1: {2: [1], 3: [2], 4: [3], 5: [4], 6: [5], 7: [6, 7]}},
}
ALLOWED_EMPTY = {"tz:ru.kalam": {(1, 1)}}


def fetch_tanzil(remote):
    """Source rows (sura, aya) -> text of a tanzil.net edition, exactly as the file has them."""
    raw = get_text(TANZIL.format(id=remote))
    rows = {}
    for line in raw.split("\n"):
        line = line.rstrip("\r")
        if not line.strip() or line.startswith("#"):
            continue
        sura, aya, text = line.split("|", 2)
        rows[(int(sura), int(aya))] = text
    return rows, raw


def parse_tsv_bytes(raw):
    rows = {}
    for line in raw.decode("utf-8").split("\n"):
        if line:
            parts = line.split("\t")
            rows[(int(parts[0]), int(parts[1]))] = unescape(parts[2])
    return rows


def fetch_source_rows(key):
    if key.startswith("tz:"):
        return fetch_tanzil(key[3:])[0]
    return parse_tsv_bytes(fetch_edition(key))


def apply_remap(key, rows):
    """The rows of the source under the standard numbering; a surah without a mapping is taken as it is."""
    remap = REMAPS.get(key)
    if not remap:
        return dict(rows)
    out = {k: v for k, v in rows.items() if k[0] not in remap}
    for sura, table in remap.items():
        for aya in range(1, AYAHS[sura - 1] + 1):
            parts = [rows[(sura, a)] for a in table.get(aya, [])]
            out[(sura, aya)] = " ".join(parts)
    return out


def source_rows_ok(key, rows):
    """Structure of the source file itself, before any mapping: how many lines, which surahs differ in length."""
    notes = []
    if len(rows) != AYAH_COUNT:
        notes.append(f"source has {len(rows)} lines, expected {AYAH_COUNT}")
    for sura, count in enumerate(AYAHS, start=1):
        have = sum(1 for (s, _a) in rows if s == sura)
        if have != count:
            notes.append(f"surah {sura}: {have} lines in the source, standard {count}")
    return notes


def cmd_verify(args):
    arabic = arabic_ayahs()
    out_dir = Path(args.dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    worst = 0
    for key in args.keys:
        source = fetch_source_rows(key)
        tsv = "".join(f"{s_}\t{a}\t{TsvEscape(t)}\t\n" for (s_, a), t in sorted(source.items()))
        (out_dir / (key.replace(":", "_") + ".tsv")).write_text(tsv, "utf-8")
        rows = apply_remap(key, source)
        allowed = ALLOWED_EMPTY.get(key, set())
        script = args.script
        check_rows = {k: v for k, v in rows.items() if k not in allowed}
        hard, soft, coverage = check_edition(check_rows, arabic, script, allowed_missing=allowed)
        notes = source_rows_ok(key, source)
        # Names are checked on the mapped text, which is what the person sees under that Arabic ayah.
        print(f"== {key} ({script}) ==")
        print(f"source: {len(source)} lines" + (f"; mapped {sum(1 for v in rows.values() if v.strip())} of {AYAH_COUNT} ayahs have text" if key in REMAPS else ""))
        for n in notes:
            print(f"  source note: {n}")
        for h in hard[:20]:
            print(f"  HARD: {h}")
        print(f"  Ismail/Israil: name found in {coverage}")
        if not soft:
            print("  no other findings")
        for kind, where in soft.items():
            print(f"  {kind}: {len(where)} - " + ", ".join(where[:15]) + (f" ... (+{len(where) - 15})" if len(where) > 15 else ""))
        if args.bundle and key.startswith("tz:"):
            _, raw = fetch_tanzil(key[3:])
            lines = [f"{s}\t{a}\t{TsvEscape(t)}\t" for (s, a), t in sorted(source.items())]
            data = gzip.compress(("\n".join(lines) + "\n").encode("utf-8"), compresslevel=9, mtime=0)
            Path(args.bundle).write_bytes(data)
            print(f"  bundle: {args.bundle} {len(data)} bytes sha256 {hashlib.sha256(data).hexdigest()}")
        worst |= bool(hard)
    if worst:
        raise SystemExit(1)


def TsvEscape(field):
    return field.replace("\\", "\\\\").replace("\n", "\\n").replace("\t", "\\t").replace("\r", "\\r")


# -- catalog -------------------------------------------------------------------------------------------------------------

def kotlin_string(text):
    return '"' + text.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$") + '"'


def cmd_catalog(args):
    config = load_config()
    manifest = read_manifest()
    out = [
        "package tj.app.quran_todo.data.translation",
        "",
        "// Generated by scripts/translations/build_mirror.py catalog from scripts/translations/wave_a.json, wave_b.json and the QuranEnc",
        "// manifest. Do not edit by hand: change the JSON and run the script again.",
        "",
        "/** The text languages of the editions below (more languages, waves A and B): code, name in itself, right to left. */",
        "internal object GeneratedTextLanguages {",
        "    val rows: List<Triple<String, String, Boolean>> = listOf(",
    ]
    for language in config["languages"]:
        out.append(f"        Triple({kotlin_string(language['code'])}, {kotlin_string(language['nativeName'])}, {str(language['direction'] == 'rtl').lower()}),")
    out += [
        "    )",
        "}",
        "",
        "/**",
        " * The editions of more languages, all from QuranEnc. One with `approved = false` is known (a saved key still resolves) but never",
        " * offered: it waits for its check and its native reader (AGENTS.md, docs/redesign/TRANSLATION_QUALITY.md).",
        " */",
        "internal object GeneratedEditions {",
        "    private fun language(code: String) = TextLanguage.byCode(code) ?: error(\"unknown text language \" + code)",
        "",
        "    private fun name(text: String) = LocalizedText(text, text, text, text, text)",
        "",
        "    val all: List<TranslationEdition> = listOf(",
    ]
    for language, edition in editions(config):
        key = f"qe:{edition['key']}"
        entry = manifest.get(key)
        if not entry:
            raise SystemExit(f"{key}: not fetched, run `fetch` first")
        script = "CYRILLIC" if language["script"] == "cyrillic" else "LATIN"
        kind = "TAFSIR" if edition["kind"] == "tafsir" else "TRANSLATION"
        out += [
            "        TranslationEdition(",
            f"            key = {kotlin_string(key)},",
            f"            language = language({kotlin_string(language['code'])}),",
            "            origin = TranslationOrigin.QURAN_ENC,",
            f"            remoteId = {kotlin_string(edition['key'])},",
            f"            name = name({kotlin_string(edition['name'])}),",
            f"            author = name({kotlin_string(entry['title'])}),",
            f"            script = TranslationScript.{script},",
            f"            wireKb = {max(1, entry['bytes'] // 1024)},",
            f"            version = {kotlin_string(entry['version'])},",
            f"            kind = EditionKind.{kind},",
            f"            approved = {str(bool(edition.get('approved'))).lower()},",
            "        ),",
        ]
    out += ["    )", "}", ""]
    KOTLIN.write_text("\n".join(out), "utf-8")
    print(f"wrote {KOTLIN.relative_to(ROOT)}")


# -- publish -------------------------------------------------------------------------------------------------------------

MIRROR_TAG = "translations"
APP_FIELDS = ("key", "language", "file", "version", "ayahs", "bytes", "sha256", "fetchedAt", "source")


def cmd_publish(args):
    config = load_config()
    manifest = read_manifest()
    chosen = [(language, edition) for language, edition in editions(config) if args.all or edition.get("approved")]
    if not chosen:
        raise SystemExit("nothing to publish: no edition is approved in wave_a.json (--all publishes those still waiting)")
    dist = OUT / "publish"
    if dist.exists():
        shutil.rmtree(dist)
    dist.mkdir(parents=True)
    rows = []
    for language, edition in chosen:
        key = f"qe:{edition['key']}"
        entry = manifest.get(key)
        if not entry or not (OUT / entry["file"]).exists():
            raise SystemExit(f"{key}: not fetched (run fetch)")
        data = (OUT / entry["file"]).read_bytes()
        if hashlib.sha256(data).hexdigest() != entry["sha256"] or len(data) != entry["bytes"]:
            raise SystemExit(f"{key}: the file does not match index.json (run fetch --refresh)")
        if len(read_tsvgz(OUT / entry["file"])) != AYAH_COUNT:
            raise SystemExit(f"{key}: not {AYAH_COUNT} ayahs")
        shutil.copyfile(OUT / entry["file"], dist / entry["file"])
        rows.append({field: entry.get(field) for field in APP_FIELDS})
    (dist / "index.json").write_text(json.dumps({"editions": rows}, ensure_ascii=False, indent=2) + "\n", "utf-8")
    files = [str(dist / row["file"]) for row in rows]
    size = sum(row["bytes"] for row in rows)
    print(f"{len(rows)} editions, {size // 1024} KB, release '{MIRROR_TAG}' of {args.repo}:")
    for row in rows:
        print(f"  {row['key']} {row['version']} {row['bytes'] // 1024} KB")
    if not args.yes:
        print("dry run: nothing published (add --yes)")
        return
    exists = subprocess.run(["gh", "release", "view", MIRROR_TAG, "--repo", args.repo], capture_output=True).returncode == 0
    if not exists:
        subprocess.run(
            ["gh", "release", "create", MIRROR_TAG, "--repo", args.repo, "--title", "Translations mirror", "--notes",
             "Quran translations of QuranEnc.com, unchanged, one file per edition (scripts/translations/build_mirror.py). "
             "index.json lists the version, size and sha256 of every file."],
            check=True,
        )
    subprocess.run(["gh", "release", "upload", MIRROR_TAG, *files, "--repo", args.repo, "--clobber"], check=True)
    subprocess.run(["gh", "release", "upload", MIRROR_TAG, str(dist / "index.json"), "--repo", args.repo, "--clobber"], check=True)
    print("published")


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    sub = parser.add_subparsers(dest="command", required=True)
    fetch = sub.add_parser("fetch")
    fetch.add_argument("keys", nargs="*", help="QuranEnc keys (default: every edition of wave_a.json)")
    fetch.add_argument("--refresh", action="store_true")
    sub.add_parser("check")
    sub.add_parser("catalog")
    verify = sub.add_parser("verify")
    verify.add_argument("keys", nargs="+", help="qe:id, qc:id, tz:id (tanzil.net) or an alquran.cloud id")
    verify.add_argument("--dir", required=True, help="where the downloaded text goes (outside the repository)")
    verify.add_argument("--script", required=True, choices=sorted(SCRIPTS), help="script of the edition")
    verify.add_argument("--bundle", help="tz: only: also write the source as a bundled .tsvgz to this path")
    publish = sub.add_parser("publish")
    publish.add_argument("--repo", required=True, help="owner/name of the GitHub repository whose release is the mirror")
    publish.add_argument("--all", action="store_true", help="also the editions still waiting for approval")
    publish.add_argument("--yes", action="store_true", help="really publish (without it: a dry run)")
    args = parser.parse_args()
    {"fetch": cmd_fetch, "check": cmd_check, "catalog": cmd_catalog, "verify": cmd_verify, "publish": cmd_publish}[args.command](args)


if __name__ == "__main__":
    main()
