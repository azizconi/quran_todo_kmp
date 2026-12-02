# Translation audio generator

Pre-generates one MP3 per ayah of the Quran translations bundled in Quran Hifz
(QuranEnc editions) with ElevenLabs, checks it, and packs it for free static hosting.
Python 3.8+, standard library only. `ffprobe` (optional) is used for durations.

## How it works

1. Reads the bundled `qe_*.tsvgz` files (`surah<TAB>ayah<TAB>text<TAB>footnotes?`) from
   `composeApp/src/commonMain/composeResources/files/translations/`. The files are never changed.
2. **Cleaning** (speech only; displayed text is untouched): footnote marks `[1]` are removed,
   editorial insertions like `[Твой]` are spoken without brackets, spaces before punctuation fixed.
3. **Lexicon** (`lexicon_<lang>.json`): ordered `[regex, replacement]` respelling rules (for example
   stress marks U+0301 in Russian) applied only to the text sent to TTS. The Russian list is
   a first draft that a native speaker must review.
4. One request per ayah. `previous_text` / `next_text` (neighbouring ayahs of the same surah) are
   sent for models that support them (`eleven_multilingual_v2`); `eleven_v3` does not take them. If the
   API answers 400/422 to a request with context, it is retried once without it and context is turned off
   for the rest of the run.
5. Files are written as `<out>/<lang>/<voiceslug>/<SSS><AAA>.mp3` (everyayah style, `001001.mp3`).
   `voiceslug` is the first 8 characters of the voice id, lowercased (override with `"voice_slug"` in
   config). Existing non-empty files are skipped, so every run resumes where the last stopped.

## Layout

```
config.json          editions: file, voice_id, model_id, language_code, voice_settings, lexicon
lexicon_*.json       respelling rules (ru has a draft, others empty)
generate.py          estimate | generate | manifest | pack | check | export_texts
test_generate.py     unit tests (no network)
upload_github.sh     publish dist/ as a GitHub Release (needs --yes)
worker/              optional Cloudflare Worker: generate on first request, cache forever
```

`tg` (Tajik) uses `eleven_v3` without `language_code`. The `uz`, `tr`, `en` voice ids are `TODO_*`
placeholders; `generate` refuses to run until they are set. The `speed` setting is omitted for v3.
Output format defaults to `mp3_44100_64` (about 8 KB per second); change `output_format` in config or pass
`--output-format`.

## Commands

The API key comes only from the environment and is never printed or stored:

```
export ELEVENLABS_API_KEY=...            # not needed for estimate / dry-run / manifest / pack / check
python3 tools/translation_audio/generate.py estimate --lang ru [--surahs 1,112-114]
python3 tools/translation_audio/generate.py generate --lang ru --surahs 1,112-114 --out out --budget-chars 2000 [--dry-run]
python3 tools/translation_audio/generate.py check    --lang ru --dir out --surahs 1,112-114
python3 tools/translation_audio/generate.py manifest --lang ru --dir out
python3 tools/translation_audio/generate.py pack     --lang ru --dir out
python3 tools/translation_audio/generate.py export_texts --lang ru --out out   # for the Worker
python3 -m unittest tools/translation_audio/test_generate.py
```

`generate` prints a line per ayah (`file ayah chars bytes seconds`), retries 429/5xx/network errors with
exponential backoff (honours `Retry-After`, 5 attempts), stops at the first non-retryable error, and stops
before an ayah that would exceed `--budget-chars` (billed characters = text after cleaning and lexicon).
Writes are atomic (`.part` then rename).

## Costs

Estimated at $0.08 per 1,000 characters (config `price_per_1k_chars`); `estimate` also names the plan
whose included characters cover the run. Run `estimate` for current numbers: full Russian is about 784k
chars (about $63), full Tajik about 961k chars (about $77), a typical language needs 25% extra for retakes.
Plan prices and quotas are in `generate.py` (`PLANS`); verify them at elevenlabs.io/pricing/api.
The free tier is non-commercial and has no library voices over the API, so use a paid plan for real output.

## QA

`check` verifies that every expected ayah exists, none is zero-byte, and that seconds-per-character
(bytes if no `ffprobe`) is within 0.4x to 2.5x of the median; flags usually mean skipped or repeated words.
Ayahs under 20 characters (e.g. disjoined letters) are not ratio-tested (`--min-chars`). It writes
`qa_report.json` and exits 2 if anything is flagged. Then do an ASR round trip and native review as in
`docs/redesign/research/TRANSLATION_VOICE_RESEARCH.md` (section on QA). `manifest.json` stores a sha256 of the
exact text sent per ayah (`text_sha256`) so changed texts can be found and regenerated (delete the mp3, rerun).

## Hosting

- **GitHub Releases (free)**: `pack`, then `./upload_github.sh <owner/repo> <tag> --dist out/dist --yes`.
  One stored zip per surah (mp3 does not compress) plus `index-<lang>-<voice>.json` with sizes and sha256.
- **Cloudflare R2**: free tier 10 GB storage, 10M reads per month, free egress. Upload the `.mp3` files under
  `audio/<lang>/<voice>/`. Use a custom domain, not `r2.dev`.
- **Hugging Face dataset**: free alternative for public files; push the same folder layout.

### Optional Worker (generate on first request)

`worker/worker.js` serves `GET /tr/<lang>/<voice>/<SSS><AAA>.mp3` from R2 with
`cache-control: public, max-age=31536000, immutable` and range support. On a miss it returns 404, unless
the variable `ALLOW_GENERATE=1` is set: then it generates that one ayah with the server-side secret, stores
it in R2 and returns it. Lang, voice, surah and ayah are checked against an allow-list (languages in the
code, ayah counts in the code, voices and text from `texts/<lang>.json` in R2); clients never send text.
Per-IP limit: `RATE_LIMIT_PER_MIN` generations per minute (in-memory per isolate, so best effort; add a
Cloudflare rate-limit rule for a hard cap). Upstream errors are never forwarded, and the key never leaves the Worker.

```
python3 generate.py export_texts --lang ru --out out            # out/texts/ru.json
cp worker/wrangler.toml.example worker/wrangler.toml            # edit bucket name
cd worker && npx wrangler r2 object put quran-translation-audio/texts/ru.json --file ../out/texts/ru.json
npx wrangler secret put ELEVENLABS_API_KEY
npx wrangler deploy
```

Keep `ALLOW_GENERATE` at `0` after the pilot, or anyone who finds the URL can spend your characters
(bounded only by the allow-list and the rate limit).

## Licensing

QuranEnc translations are free for non-commercial use under their terms. **Get QuranEnc's written
permission before publishing any audio publicly** (release assets, R2, Worker, or inside the app).
ElevenLabs output may be used commercially only on a paid plan; keep invoices and record the voice ids.
Prefer premade or Voice Design voices over Voice Library voices of third parties.
