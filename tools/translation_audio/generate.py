#!/usr/bin/env python3
"""Pre-generate per-ayah audio of the bundled Quran translations with ElevenLabs.

Standard library only (Python 3.8+). See README.md.

The API key is read ONLY from the environment variable ELEVENLABS_API_KEY and is
never printed, logged or written anywhere.
"""
from __future__ import annotations

import argparse
import gzip
import hashlib
import json
import os
import re
import shutil
import statistics
import subprocess
import sys
import time
import urllib.error
import urllib.request
import zipfile
from datetime import datetime, timezone
from pathlib import Path

HERE = Path(__file__).resolve().parent
API_URL = "https://api.elevenlabs.io/v1/text-to-speech/{voice_id}"
KEY_ENV = "ELEVENLABS_API_KEY"

# Ayah count per surah (1..114), standard Hafs numbering used by the bundled files.
AYAH_COUNTS = [
    7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
    112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85,
    54, 53, 89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
    14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42,
    29, 19, 36, 25, 22, 17, 19, 26, 30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11,
    11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6,
]

# ElevenLabs API plans (monthly price USD, included characters). Verify against
# https://elevenlabs.io/pricing/api before buying; these are the values from the
# project research (2026-11).
PLANS = [
    ("Free (non-commercial, no library voices)", 0, 10_000),
    ("Starter", 6, 75_000),
    ("Creator", 22, 275_000),
    ("Pro", 99, 1_238_000),
    ("Scale", 299, 3_738_000),
    ("Business", 990, 12_375_000),
]

MAX_ATTEMPTS = 5
# Models that accept previous_text / next_text. eleven_v3 does not (400/422).
CONTEXT_MODELS = {"eleven_multilingual_v2", "eleven_turbo_v2_5", "eleven_turbo_v2", "eleven_flash_v2_5"}


# ----------------------------------------------------------------- text

_FOOTNOTE_RE = re.compile(r"\s*\[\s*\d+\s*\]")
_BRACKET_RE = re.compile(r"\[([^\[\]]*)\]")
_SPACE_BEFORE_PUNCT_RE = re.compile(r"\s+([,.;:!?…»)])")
_WS_RE = re.compile(r"\s+")


def clean_text(text: str) -> str:
    """Text for speech: drop footnote marks like [1], unwrap [insertions], tidy spaces."""
    t = _FOOTNOTE_RE.sub("", text)
    t = _BRACKET_RE.sub(r"\1", t)
    t = t.replace("[", "").replace("]", "")
    t = _SPACE_BEFORE_PUNCT_RE.sub(r"\1", t)
    return _WS_RE.sub(" ", t).strip()


def load_lexicon(path: Path) -> list:
    """Ordered [(compiled_regex, replacement)]. Strings in the list are comments."""
    if not path.exists():
        return []
    rules = []
    for entry in json.loads(path.read_text(encoding="utf-8")):
        if isinstance(entry, str):
            continue
        pattern, replacement = entry[0], entry[1]
        rules.append((re.compile(pattern), replacement))
    return rules


def apply_lexicon(text: str, rules: list) -> str:
    for rx, repl in rules:
        text = rx.sub(repl, text)
    return text


def tts_text(text: str, rules: list) -> str:
    return apply_lexicon(clean_text(text), rules)


# ----------------------------------------------------------------- args / config

def parse_surahs(spec) -> list:
    """'1,112-114' -> [1, 112, 113, 114]; None/'' -> all 114."""
    if not spec:
        return list(range(1, 115))
    out = set()
    for part in str(spec).split(","):
        part = part.strip()
        if not part:
            continue
        m = re.fullmatch(r"(\d+)(?:-(\d+))?", part)
        if not m:
            raise ValueError("bad surah spec: %r" % part)
        a = int(m.group(1))
        b = int(m.group(2)) if m.group(2) else a
        if a > b or a < 1 or b > 114:
            raise ValueError("surah range out of bounds: %r" % part)
        out.update(range(a, b + 1))
    return sorted(out)


def ayah_filename(surah: int, ayah: int) -> str:
    return "%03d%03d.mp3" % (surah, ayah)


def voice_slug(cfg: dict) -> str:
    return (cfg.get("voice_slug") or cfg["voice_id"][:8]).lower()


def load_config(path=None) -> dict:
    return json.loads(Path(path or HERE / "config.json").read_text(encoding="utf-8"))


def edition_cfg(config: dict, lang: str) -> dict:
    eds = config["editions"]
    if lang not in eds:
        raise SystemExit("unknown --lang %r (have: %s)" % (lang, ", ".join(sorted(eds))))
    return eds[lang]


def load_edition(config: dict, lang: str, translations_dir=None):
    """Returns (cfg, {(surah, ayah): raw_text}, lexicon_rules)."""
    cfg = edition_cfg(config, lang)
    tdir = Path(translations_dir) if translations_dir else (HERE / config.get("translations_dir", "")).resolve()
    texts = {}
    with gzip.open(tdir / cfg["file"], "rt", encoding="utf-8") as fh:
        for line in fh:
            parts = line.rstrip("\n").split("\t")
            if len(parts) < 3 or not parts[0].isdigit():
                continue
            texts[(int(parts[0]), int(parts[1]))] = parts[2]
    rules = load_lexicon(HERE / cfg["lexicon"]) if cfg.get("lexicon") else []
    return cfg, texts, rules


def ayahs_of(surahs: list, texts: dict) -> list:
    return [(s, a) for s in surahs for a in range(1, AYAH_COUNTS[s - 1] + 1) if (s, a) in texts]


def neighbours(texts_tts: dict, s: int, a: int):
    """Previous/next ayah text (within the same surah only), or None."""
    return texts_tts.get((s, a - 1)), texts_tts.get((s, a + 1))


# ----------------------------------------------------------------- ElevenLabs

class ApiError(Exception):
    def __init__(self, status, body=""):
        super().__init__("HTTP %s: %s" % (status, body[:300]))
        self.status = status
        self.body = body


def http_post(url: str, headers: dict, payload: dict, timeout=120):
    """POST JSON, return (status, body_bytes). Raises ApiError on HTTP errors."""
    data = json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(url, data=data, headers=headers, method="POST")
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return resp.status, resp.read()
    except urllib.error.HTTPError as e:
        body = e.read().decode("utf-8", "replace") if e.fp else ""
        err = ApiError(e.code, body)
        err.retry_after = e.headers.get("Retry-After") if e.headers else None
        raise err
    except (urllib.error.URLError, TimeoutError, ConnectionError) as e:
        raise ApiError(0, "network: %s" % e)


def build_payload(cfg: dict, text: str, prev_text, next_text, use_context: bool) -> dict:
    p = {"text": text, "model_id": cfg["model_id"]}
    if cfg.get("language_code"):
        p["language_code"] = cfg["language_code"]
    if cfg.get("voice_settings"):
        p["voice_settings"] = cfg["voice_settings"]
    if use_context:
        if prev_text:
            p["previous_text"] = prev_text
        if next_text:
            p["next_text"] = next_text
    return p


def synthesize(cfg, output_format, api_key, text, prev_text, next_text, state,
               post=None, sleep=time.sleep):
    """Return mp3 bytes. state['context'] is flipped off if the API rejects context."""
    post = post or http_post
    url = API_URL.format(voice_id=cfg["voice_id"]) + "?output_format=" + output_format
    headers = {"xi-api-key": api_key, "Content-Type": "application/json", "Accept": "audio/mpeg"}
    attempt = 0
    while True:
        attempt += 1
        payload = build_payload(cfg, text, prev_text, next_text, state["context"])
        try:
            _status, body = post(url, headers, payload)
            if not body:
                raise ApiError(200, "empty body")
            return body
        except ApiError as e:
            if e.status in (400, 422) and state["context"] and (prev_text or next_text):
                # Model may not support previous_text/next_text: retry once without them.
                state["context"] = False
                print("  note: API rejected context fields (%s); continuing without them" % e.status,
                      file=sys.stderr)
                continue
            retryable = e.status in (0, 429) or 500 <= e.status < 600
            if not retryable or attempt >= MAX_ATTEMPTS:
                raise
            wait = 2 ** attempt
            ra = getattr(e, "retry_after", None)
            if ra and str(ra).isdigit():
                wait = max(wait, int(ra))
            print("  retry %d/%d in %ds (%s)" % (attempt, MAX_ATTEMPTS - 1, wait, e.status), file=sys.stderr)
            sleep(wait)


# ----------------------------------------------------------------- helpers

def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as fh:
        for chunk in iter(lambda: fh.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def probe_duration(path: Path):
    if not shutil.which("ffprobe"):
        return None
    try:
        r = subprocess.run(
            ["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "default=nw=1:nk=1", str(path)],
            capture_output=True, text=True, timeout=30)
        return round(float(r.stdout.strip()), 3)
    except Exception:
        return None


def price_per_1k(config):
    return float(config.get("price_per_1k_chars", 0.08))


def plan_advice(chars: int) -> str:
    for name, price, included in PLANS:
        if chars <= included:
            return "%s ($%d/month, %s chars included) covers it" % (name, price, format(included, ","))
    name, price, included = PLANS[-1]
    extra = chars - included
    return "larger than the biggest plan (%s, %s chars); ~%s extra chars as overage" % (
        name, format(included, ","), format(extra, ","))


# ----------------------------------------------------------------- commands

def cmd_estimate(args):
    config = load_config(args.config)
    cfg, texts, rules = load_edition(config, args.lang, args.translations_dir)
    surahs = parse_surahs(args.surahs)
    ayahs = ayahs_of(surahs, texts)
    cleaned = sum(len(clean_text(texts[k])) for k in ayahs)
    sent = sum(len(tts_text(texts[k], rules)) for k in ayahs)
    price = price_per_1k(config)
    print("edition:        %s (%s), voice %s, model %s" % (args.lang, cfg["file"], cfg["voice_id"], cfg["model_id"]))
    print("surahs:         %s" % (args.surahs or "all 114"))
    print("ayahs:          %s" % format(len(ayahs), ","))
    print("chars (clean):  %s" % format(cleaned, ","))
    print("chars (to TTS): %s (after lexicon; this is what is billed)" % format(sent, ","))
    print("cost:           $%.2f at $%.2f/1k chars" % (sent / 1000.0 * price, price))
    print("with 25%% retakes: $%.2f" % (sent / 1000.0 * price * 1.25))
    print("plan:           %s" % plan_advice(sent))
    return 0


def cmd_generate(args):
    config = load_config(args.config)
    cfg, texts, rules = load_edition(config, args.lang, args.translations_dir)
    output_format = args.output_format or config.get("output_format", "mp3_44100_64")
    surahs = parse_surahs(args.surahs)
    ayahs = ayahs_of(surahs, texts)
    out = Path(args.out) / args.lang / voice_slug(cfg)
    tts = {k: tts_text(v, rules) for k, v in texts.items()}

    api_key = None
    if not args.dry_run:
        if str(cfg["voice_id"]).startswith("TODO"):
            raise SystemExit("voice_id for %r is still a TODO placeholder in config.json" % args.lang)
        api_key = os.environ.get(KEY_ENV)
        if not api_key:
            raise SystemExit("set %s in the environment (it is never printed or stored)" % KEY_ENV)

    state = {"context": cfg["model_id"] in CONTEXT_MODELS}
    used = made = skipped = 0
    stopped = False
    for s, a in ayahs:
        path = out / ayah_filename(s, a)
        if path.exists() and path.stat().st_size > 0:
            skipped += 1
            continue
        text = tts[(s, a)]
        chars = len(text)
        if args.budget_chars is not None and used + chars > args.budget_chars:
            print("budget guard: next ayah %d:%d needs %d chars, %d of %d used; stopping" % (
                s, a, chars, used, args.budget_chars))
            stopped = True
            break
        if args.dry_run:
            print("[dry-run] %s %d:%d %d chars" % (path.relative_to(Path(args.out)), s, a, chars))
            used += chars
            made += 1
            continue
        prev_text, next_text = neighbours(tts, s, a)
        t0 = time.time()
        try:
            audio = synthesize(cfg, output_format, api_key, text, prev_text, next_text, state)
        except ApiError as e:
            print("FAILED %d:%d: %s" % (s, a, e), file=sys.stderr)
            return 1
        path.parent.mkdir(parents=True, exist_ok=True)
        tmp = path.with_suffix(".part")
        tmp.write_bytes(audio)
        os.replace(tmp, path)
        used += chars
        made += 1
        print("%s %d:%d chars=%d bytes=%d seconds=%.1f" % (path.name, s, a, chars, len(audio), time.time() - t0))
    print("done: %d %s, %d already present, %s chars%s" % (
        made, "planned" if args.dry_run else "generated", skipped, format(used, ","),
        " (stopped by budget)" if stopped else ""))
    return 0


def _present_files(base: Path):
    return sorted(p for p in base.glob("[0-9]" * 6 + ".mp3") if p.is_file())


def cmd_manifest(args):
    config = load_config(args.config)
    cfg, texts, rules = load_edition(config, args.lang, args.translations_dir)
    base = Path(args.dir) / args.lang / voice_slug(cfg)
    ayahs, per_surah = {}, {}
    for p in _present_files(base):
        s, a = int(p.stem[:3]), int(p.stem[3:])
        size = p.stat().st_size
        dur = probe_duration(p)
        txt = tts_text(texts[(s, a)], rules) if (s, a) in texts else None
        item = {"file": p.name, "bytes": size, "sha256": sha256_file(p), "duration": dur,
                "chars": len(txt) if txt is not None else None,
                "text_sha256": hashlib.sha256(txt.encode("utf-8")).hexdigest() if txt is not None else None}
        ayahs["%d:%d" % (s, a)] = item
        t = per_surah.setdefault("%03d" % s, {"ayahs": 0, "bytes": 0, "duration": 0.0})
        t["ayahs"] += 1
        t["bytes"] += size
        t["duration"] = round(t["duration"] + (dur or 0.0), 3)
    manifest = {
        "edition": cfg["file"], "lang": args.lang, "voice_id": cfg["voice_id"], "voice": voice_slug(cfg),
        "model_id": cfg["model_id"], "language_code": cfg.get("language_code"),
        "voice_settings": cfg.get("voice_settings"),
        "output_format": config.get("output_format"),
        "generated_at": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "ayahs": ayahs,
        "surahs": per_surah,
        "totals": {"ayahs": len(ayahs), "bytes": sum(v["bytes"] for v in ayahs.values()),
                   "duration": round(sum(v["duration"] or 0.0 for v in ayahs.values()), 3),
                   "chars": sum(v["chars"] or 0 for v in ayahs.values())},
    }
    base.mkdir(parents=True, exist_ok=True)
    (base / "manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=1), encoding="utf-8")
    print("wrote %s (%d ayahs, %d bytes)" % (base / "manifest.json", len(ayahs), manifest["totals"]["bytes"]))
    return 0


def cmd_pack(args):
    config = load_config(args.config)
    cfg = edition_cfg(config, args.lang)
    slug = voice_slug(cfg)
    base = Path(args.dir) / args.lang / slug
    dist = Path(args.dir) / "dist"
    dist.mkdir(parents=True, exist_ok=True)
    manifest_path = base / "manifest.json"
    mani = json.loads(manifest_path.read_text(encoding="utf-8")) if manifest_path.exists() else {"ayahs": {}}
    by_surah = {}
    for p in _present_files(base):
        by_surah.setdefault(int(p.stem[:3]), []).append(p)
    entries = []
    for s, files in sorted(by_surah.items()):
        name = "%s-%s-%03d.zip" % (args.lang, slug, s)
        meta = {"lang": args.lang, "voice": slug, "surah": s, "ayahs": {}}
        for p in files:
            key = "%d:%d" % (s, int(p.stem[3:]))
            m = mani["ayahs"].get(key, {})
            meta["ayahs"][key] = {"file": p.name, "bytes": p.stat().st_size,
                                  "sha256": m.get("sha256") or sha256_file(p), "duration": m.get("duration")}
        zpath = dist / name
        with zipfile.ZipFile(zpath, "w", zipfile.ZIP_STORED) as zf:
            for p in files:
                zi = zipfile.ZipInfo(p.name, date_time=(2026, 1, 1, 0, 0, 0))
                zi.compress_type = zipfile.ZIP_STORED
                zf.writestr(zi, p.read_bytes())
            zi = zipfile.ZipInfo("%03d.json" % s, date_time=(2026, 1, 1, 0, 0, 0))
            zi.compress_type = zipfile.ZIP_STORED
            zf.writestr(zi, json.dumps(meta, ensure_ascii=False, indent=1))
        entries.append({"surah": s, "file": name, "ayahs": len(files),
                        "bytes": zpath.stat().st_size, "sha256": sha256_file(zpath)})
    index = {"lang": args.lang, "voice": slug, "voice_id": cfg["voice_id"], "model_id": cfg["model_id"],
             "generated_at": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"), "zips": entries,
             "totals": {"zips": len(entries), "bytes": sum(e["bytes"] for e in entries)}}
    ipath = dist / ("index-%s-%s.json" % (args.lang, slug))
    ipath.write_text(json.dumps(index, ensure_ascii=False, indent=1), encoding="utf-8")
    print("packed %d zips into %s; index %s" % (len(entries), dist, ipath.name))
    return 0


def cmd_check(args):
    config = load_config(args.config)
    cfg, texts, rules = load_edition(config, args.lang, args.translations_dir)
    base = Path(args.dir) / args.lang / voice_slug(cfg)
    surahs = parse_surahs(args.surahs)
    mani_path = base / "manifest.json"
    mani = json.loads(mani_path.read_text(encoding="utf-8")).get("ayahs", {}) if mani_path.exists() else {}
    missing, empty, rows = [], [], []
    for s, a in ayahs_of(surahs, texts):
        p = base / ayah_filename(s, a)
        if not p.exists():
            missing.append("%d:%d" % (s, a))
            continue
        size = p.stat().st_size
        if size == 0:
            empty.append("%d:%d" % (s, a))
            continue
        chars = len(tts_text(texts[(s, a)], rules))
        dur = (mani.get("%d:%d" % (s, a)) or {}).get("duration") or probe_duration(p)
        basis = "seconds"
        if dur is None:
            # No ffprobe/manifest duration: fall back to bytes, which is proportional at constant bitrate.
            dur, basis = float(size), "bytes"
        rows.append({"ayah": "%d:%d" % (s, a), "chars": chars, "value": dur, "basis": basis,
                     "ratio": dur / max(chars, 1)})
    outliers = []
    median = None
    if rows:
        median = statistics.median(r["ratio"] for r in rows if r["chars"] >= args.min_chars) \
            if any(r["chars"] >= args.min_chars for r in rows) else statistics.median(r["ratio"] for r in rows)
        for r in rows:
            if r["chars"] < args.min_chars:
                continue  # very short ayahs (e.g. letters) have naturally odd ratios
            x = r["ratio"] / median
            if x > 2.5 or x < 0.4:
                outliers.append({"ayah": r["ayah"], "chars": r["chars"], "value": round(r["value"], 2),
                                 "basis": r["basis"], "vs_median": round(x, 2),
                                 "hint": "too long: repeated or added words?" if x > 2.5 else "too short: skipped words?"})
    report = {"lang": args.lang, "voice": voice_slug(cfg), "checked": len(rows),
              "missing": missing, "zero_byte": empty, "median_ratio": median, "outliers": outliers,
              "ok": not missing and not empty and not outliers}
    base.mkdir(parents=True, exist_ok=True)
    (base / "qa_report.json").write_text(json.dumps(report, ensure_ascii=False, indent=1), encoding="utf-8")
    print("checked %d files: %d missing, %d zero-byte, %d duration outliers" % (
        len(rows), len(missing), len(empty), len(outliers)))
    for o in outliers[:50]:
        print("  %s chars=%d %s=%s x%.2f median  %s" % (o["ayah"], o["chars"], o["basis"], o["value"], o["vs_median"], o["hint"]))
    if missing:
        print("  missing (first 20): %s" % ", ".join(missing[:20]))
    print("report: %s" % (base / "qa_report.json"))
    return 0 if report["ok"] else 2


def cmd_export_texts(args):
    """Cleaned TTS texts + voice params as one JSON, for the optional Cloudflare Worker."""
    config = load_config(args.config)
    cfg, texts, rules = load_edition(config, args.lang, args.translations_dir)
    surahs = {}
    for s in range(1, 115):
        surahs[str(s)] = [tts_text(texts[(s, a)], rules) for a in range(1, AYAH_COUNTS[s - 1] + 1) if (s, a) in texts]
    data = {"lang": args.lang, "edition": cfg["file"],
            "voices": {voice_slug(cfg): {"voice_id": cfg["voice_id"], "model_id": cfg["model_id"],
                                         "language_code": cfg.get("language_code"),
                                         "voice_settings": cfg.get("voice_settings"),
                                         "context": cfg["model_id"] in CONTEXT_MODELS}},
            "output_format": config.get("output_format", "mp3_44100_64"),
            "surahs": surahs}
    out = Path(args.out) / "texts" / ("%s.json" % args.lang)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(data, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print("wrote %s (%d bytes); upload to the R2 bucket as texts/%s.json" % (out, out.stat().st_size, args.lang))
    return 0


# ----------------------------------------------------------------- main

def build_parser():
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--config", help="path to config.json (default: next to this script)")
    ap.add_argument("--translations-dir", help="override the folder with the qe_*.tsvgz files")
    sub = ap.add_subparsers(dest="cmd", required=True)

    def common(p, dir_arg=None):
        p.add_argument("--lang", required=True)
        p.add_argument("--surahs", help="e.g. 1,112-114 (default: all)")
        if dir_arg == "out":
            p.add_argument("--out", default="out", help="output root (default: ./out)")
        elif dir_arg == "dir":
            p.add_argument("--dir", default="out", help="output root used by generate (default: ./out)")
        return p

    common(sub.add_parser("estimate", help="count characters and cost")).set_defaults(fn=cmd_estimate)
    g = common(sub.add_parser("generate", help="synthesize missing ayahs"), "out")
    g.add_argument("--budget-chars", type=int, help="stop before exceeding this many billed characters")
    g.add_argument("--dry-run", action="store_true", help="list what would be generated; no key, no network")
    g.add_argument("--output-format", help="override config output_format, e.g. mp3_44100_128")
    g.set_defaults(fn=cmd_generate)
    common(sub.add_parser("manifest", help="write manifest.json"), "dir").set_defaults(fn=cmd_manifest)
    common(sub.add_parser("pack", help="one stored zip per surah + index"), "dir").set_defaults(fn=cmd_pack)
    c = common(sub.add_parser("check", help="QA report"), "dir")
    c.add_argument("--min-chars", type=int, default=20, help="ignore shorter ayahs for the ratio test")
    c.set_defaults(fn=cmd_check)
    common(sub.add_parser("export_texts", help="cleaned texts JSON for the Worker"), "out").set_defaults(fn=cmd_export_texts)
    return ap


def main(argv=None):
    args = build_parser().parse_args(argv)
    try:
        return args.fn(args)
    except ValueError as e:
        raise SystemExit(str(e))


if __name__ == "__main__":
    sys.exit(main())
