# Translation voice research: a natural voice for "listen to the translation"

Date: 2026-11-27. Scope: research only. No code changed, nothing committed, no paid API called.
Today the app reads the translation with the phone's system voice: `iosApp/iosApp/Features/Feed/FeedSpeech.swift` (AVSpeechSynthesizer, best installed voice) and `composeApp/src/androidMain/kotlin/tj/app/quran_todo/ui/feed/FeedSpeaker.kt` (Android TextToSpeech). The owner says it sounds bad. Tajik usually has no system voice at all (`voiceMissing`).

## Summary table

Measured from the bundled files in `composeApp/src/commonMain/composeResources/files/translations/` (gzip TSV, 6,236 ayahs each). "Chars" is the translation text with footnote markers `[n]` removed and the footnote column dropped. Bracketed explanatory insertions (for example the Tajik `[Парвардигоро]`) are part of the translation and are counted. Duration assumes an unhurried reading pace of about 850 characters per minute (about 14 chars/s; the Russian count of 131,933 words at 140 wpm gives the same 15.7 h).

| Language (edition) | Chars (no footnotes) | Audio, approx. | AAC 48 kbps mono | Opus 32 kbps | Al-Baqarah (longest surah) | ElevenLabs v3 ($0.08/1k) | Azure neural ($15/M) / HD ($22/M) | Google Chirp 3 HD ($30/M) | Best vendor voice available | Human recording of this exact edition |
|---|---|---|---|---|---|---|---|---|---|---|
| English (`english_saheeh`, Saheeh Intl) | 871,381 | 17.1 h | 369 MB | 246 MB | 81 min, 29 MB | $70 | $13 / $19 | $26 | ElevenLabs v3/v4, Azure Dragon HD, Chirp 3 HD | Partly: everyayah "Sahih Intl, Ibrahim Walk" (edition may differ) |
| Russian (`russian_rwwad`) | 783,109 | 15.4 h | 332 MB | 221 MB | 72 min, 26 MB | $63 | $12 / $17 | $24 | ElevenLabs v3/v4, Azure MAI-Voice-2 (Masha, Lev), Chirp 3 HD, Yandex | No (Kuliev audio exists, different text) |
| Tajik (`tajik_arifi`) | 987,497 | 19.4 h | 418 MB | 279 MB | 96 min, 35 MB | $79 | not offered | not offered | **Only ElevenLabs v3/v4** among big clouds; open: Silero v5 CIS Base (MIT), Chatterbox Tajik fine-tune (MIT) | No |
| Turkish (`turkish_rwwad`) | 797,173 | 15.6 h | 338 MB | 225 MB | 73 min, 26 MB | $64 | $12 / $18 | $24 | ElevenLabs v3/v4, Azure MAI-Voice-2 (Elif, Aydın), Chirp 3 HD | No (Diyanet meal audio exists, different text) |
| Uzbek (`uzbek_sadiq`, Cyrillic) | 772,329 | 15.1 h | 327 MB | 218 MB | 67 min, 24 MB | $62 | $12 (standard only, Latin input) | not offered | ElevenLabs v3/v4; Azure uz-UZ Madina/Sardor (older standard neural); Yandex; Silero (MIT) | No |
| **Total** | **4,211,489** | **82.6 h** | **1.78 GB** | **1.19 GB** | | **$337** (+retakes ~$420) | ~$63 | ~$74 (ru/tr/en only) | | |

**Recommendation in one line:** pre-generate per-ayah audio once with ElevenLabs (Eleven v3, or v4 if its per-character price is the same) for all five languages after a small blind bake-off against Azure HD and Google Chirp 3 HD; host on Cloudflare R2 (free egress) as per-ayah `.m4a` files that reuse the existing everyayah-style download runner; verify every ayah by an automatic speech-recognition round trip plus native-speaker spot checks; ask QuranEnc for written permission first. Budget about **$500–1,200 one-off** (generation ~$420, bake-off ~$20, native reviewers ~$250–750) and **~$0–5/month** hosting. Keep the improved system voice as the free/offline fallback. Details and alternatives below.

---

## 1. Pre-generated neural audio: vendors

### 1.1 ElevenLabs

- **Models and languages** ([models doc](https://elevenlabs.io/docs/overview/models)):
  - `eleven_v3`: 70+ languages, **includes ru, en, tr, uz and tg**. 5,000 chars per request (longest ayah here is 1,831 chars, Tajik, so one ayah = one request).
  - `eleven_multilingual_v2` (29 languages) and `eleven_flash_v2_5`: ru, en, tr yes; **no Uzbek, no Tajik**.
  - Eleven v4 family (`eleven_v4`, `eleven_v4_turbo`): 90+ languages, **uz and tg listed**; 100,000 chars per request; served through the Text to Dialogue API. Price class not stated on the models page, verify before choosing it.
  - Tajik landing page: [elevenlabs.io/text-to-speech/tajik](https://elevenlabs.io/text-to-speech/tajik).
- **Price** ([API pricing](https://elevenlabs.io/pricing/api)): every tier works out at **$0.08 per 1,000 chars for Multilingual v2 / v3** and $0.04 per 1,000 for Flash/Turbo. Tiers: Starter $6 (75k chars), Creator $22 (275k), Pro $99 (1.238M), Scale $299 (3.738M), Business $990 (12.375M). Free tier: 10k chars, non-commercial, no Voice Library voices over the API.
  - All 5 languages, one pass: 4.21M chars x $0.08 = **$337**. With ~25% retakes: **~$420**. Practical path: one month of Scale ($299, 3.74M) plus overage, then cancel.
  - Only ru/en/tr on Flash would be $98, but Flash quality is lower and it lacks uz/tg.
- **Commercial rights** ([terms of use](https://elevenlabs.io/terms-of-use)): free users are non-commercial; paid subscribers may use the services commercially; downloadable output may be used outside the services, subject to the Terms and the Prohibited Use Policy; "as between you and ElevenLabs" the user retains rights in Input and Output. Storing generated files and shipping them in an app is the normal use case for a paid plan. Generate everything while subscribed, keep invoices. Third-party summary (not authoritative): [terms.law](https://terms.law/ai-output-rights/elevenlabs/).
  - Voice choice matters: a Voice Library voice belongs to its creator (shared under ElevenLabs' library terms); a premade voice or a voice made with Voice Design avoids depending on a third party's voice. Prefer premade or Voice Design voices, one per language, and record the voice IDs.
- **Quality notes:** v3 is the most natural and expressive but is less deterministic (pacing and timbre can drift between requests, occasional skipped or repeated words). This is why every ayah needs the automatic check in section 6. Russian and English are its strongest; Uzbek and Tajik must be judged by native listeners in the bake-off.

### 1.2 Microsoft Azure AI Speech

- **Voices** ([language support](https://learn.microsoft.com/en-us/azure/ai-services/speech-service/language-support?tabs=tts)):
  - ru-RU: Svetlana, Dmitry, Dariya (standard neural); **Masha and Lev (Neural HD, MAI-Voice-2 and MAI-Voice-2-Flash)** with styles such as `reflective` and `serious`.
  - tr-TR: Emel, Ahmet (standard); **Elif and Aydın (Neural HD MAI-Voice-2)**.
  - uz-UZ: Madina, Sardor (standard neural only). Locale is "Uzbek (Latin)": the Cyrillic `uzbek_sadiq` text would have to be transliterated to Latin for the TTS input (display stays unchanged).
  - en-US: many Dragon HD voices (Ava, Andrew, Emma, Brian, Davis...) and MultilingualNeural voices.
  - **Tajik: no voice** (Tajik appears only in speech-to-text tables).
- **Price** (Azure retail price API, `prices.azure.com`, East US, queried 2026-11-27; the [pricing page](https://azure.microsoft.com/en-us/pricing/details/speech/) renders placeholders): Neural TTS **$15 per 1M chars**, Neural HD **$22 per 1M**, free F0 0.5M chars/month. Long-audio batch API is $100/M (not needed: one request per ayah).
  - ru+tr+en on HD: 2.45M x $22 = **$54**; Uzbek standard neural: $12. Tajik impossible.
- **Rights:** under Microsoft's Product Terms the customer owns the synthesized output; Azure is a standard source for app audio. Microsoft also asks that synthetic voices be disclosed to listeners.
- **Pronunciation:** full SSML, `<phoneme alphabet="ipa">`, `<sub alias>`, and custom lexicons (`<lexicon uri>` with a PLS file). Check per voice: HD/MAI voices may not honour every SSML element.

### 1.3 Google Cloud Text-to-Speech

- **Chirp 3 HD** ([doc](https://docs.cloud.google.com/text-to-speech/docs/chirp3-hd)): ru-RU, tr-TR, en-US/en-GB yes; **no uz, no tg**. GA. SSML `<phoneme>` (sync requests only) and `custom_pronunciations` (IPA / X-SAMPA), both labelled Preview.
- **Price** ([pricing](https://cloud.google.com/text-to-speech/pricing)): Chirp 3 HD **$30 per 1M** (first 1M chars/month free), Neural2/WaveNet $16 and $4, Studio $160. ru+tr+en: 2.45M → $74, or ~$44 after the free million.
- **Gemini TTS** ([doc](https://docs.cloud.google.com/text-to-speech/docs/gemini-tts)): Russian and Turkish GA, no Uzbek/Tajik. Billed per token (e.g. Gemini 2.5 Pro TTS: $1/M text tokens + $20/M audio tokens; Gemini 3.8 Flash TTS preview $9/M audio tokens until 2026-12-31, then $18). At ~25 audio tokens per second, ru+tr+en (~48 h) is roughly $40–90. Very natural, steerable by prompt, but no documented pronunciation lexicon and output capped at ~655 s per request (fine per ayah). Worth including in the bake-off for ru/tr/en.

### 1.4 Amazon Polly

- [Voices](https://docs.aws.amazon.com/polly/latest/dg/available-voices.html): Russian only Tatyana/Maxim **standard** (old concatenative quality); Turkish Burcu neural, Filiz standard; no uz/tg. [Pricing](https://aws.amazon.com/polly/pricing/): standard $4/M, neural $16/M, generative $30/M, long-form $100/M.
- **Not recommended**: Russian quality is the weakest of all options.

### 1.5 Yandex SpeechKit

- [Voices](https://aistudio.yandex.ru/docs/en/speechkit/tts/voices): Russian (many voices: alexander, kirill, anton, marina, dasha, julia...), **Uzbek and Kazakh supported**, English, German, Hebrew; **no Turkish, no Tajik**.
- [Pricing](https://yandex.cloud/en/docs/speechkit/pricing): API v1 about ₽1,320 per 1M chars (~$11/M ex-VAT); API v3 ₽0.16 per request (billed per 250-char unit beyond defaults). Russian + Uzbek would cost roughly $15–30 total.
- Very good Russian stress handling (`+` before the stressed vowel, phoneme markup). Billing currency depends on the contracting entity; paying from outside Russia/Kazakhstan can be awkward. A strong candidate only if Russian is judged better than ElevenLabs/Azure in the bake-off.

### 1.6 OpenAI TTS

- [Guide](https://developers.openai.com/api/docs/guides/text-to-speech): `gpt-4o-mini-tts`, `tts-1`, `tts-1-hd`; languages follow Whisper, "optimized for English"; Russian and Turkish listed, **Uzbek and Tajik not**. **All three are deprecated and shut down on 2027-01-06.** Usage policy requires telling listeners the voice is AI-generated. Roughly $0.015 per minute (~$45 for ru+tr+en).
- **Not recommended**: weaker non-English accent, deprecation, no uz/tg.

### 1.7 Open models (self-run, no per-character cost)

| Model | Languages relevant here | Licence | Notes |
|---|---|---|---|
| [Silero](https://github.com/snakers4/silero-models) v5 **CIS Base** | **ru, tg, uz** (also kk, ky, tt...) | **MIT** | The only commercially usable open model found that covers Tajik and Uzbek. Light, CPU-friendly, accent stress models. Older v3/v4/v5_ru and v5 CIS Ext are CC BY-NC (non-commercial) — use only v5 CIS Base. Quality: clear but less natural than ElevenLabs; a real fallback for Tajik. |
| [Chatterbox Multilingual](https://huggingface.co/ResembleAI/chatterbox) (Resemble AI) | ru, tr, en (23 langs; no uz/tg) | MIT | Zero-shot voice cloning; every output carries an imperceptible Perth watermark. Needs GPU. |
| [Chatterbox Tajik fine-tune](https://huggingface.co/Tohirju/chatterbox-mtl-tajik) | tg (Cyrillic) | MIT (data CC-BY-4.0, attribution) | Gated download (manual approval). Reported WER 10.7% on FLEURS-tg round trip: usable only with strict per-ayah ASR checking. Related: [CosyVoice3 Central Asian](https://huggingface.co/Tohirju/cosyvoice3-central-asian), [Orpheus Tajik early](https://huggingface.co/re-skill/orpheus-tj-early) (check licences). |
| [MMS-TTS Tajik](https://huggingface.co/facebook/mms-tts-tgk) (Meta) | tg (and uzb) | **CC-BY-NC 4.0** | Non-commercial: not allowed for an app with a subscription. |
| XTTS v2 (Coqui) | ru, tr, en | Coqui Public Model License (non-commercial); Coqui closed, no commercial licence obtainable | Not usable. |
| F5-TTS | en, zh (community ru) | weights CC-BY-NC | Not usable. |
| Piper | ru, tr, en voices; no uz/tg | engine GPL (piper1), voice licences vary per voice | Robotic compared with cloud HD; on-device option only. |

## 2. Hosting and delivery

- **Volume:** ~31,200 per-ayah files (6,236 x 5), **1.2 GB as Opus 32 kbps or 1.8 GB as AAC 48 kbps mono**; plus ~5% for silence padding and container overhead.
- **Format:** AAC-LC 48 kbps mono (or HE-AAC v1 32–40 kbps) in `.m4a` plays natively in AVPlayer/AVQueuePlayer and ExoPlayer/Media3. Opus is smaller but needs CAF on iOS (Ogg Opus support on iOS is version-dependent); not worth the risk. MP3 64 kbps mono (28.8 MB/h, ~2.4 GB) would match the existing everyayah pipeline exactly if simplicity wins.
- **Layout:** mirror the everyayah naming the app already uses for Arabic (`mirrors.quranicaudio.com/everyayah/<Reciter>/SSSAAA.mp3`, see `composeApp/src/commonMain/kotlin/tj/app/quran_todo/common/audio/Reciter.kt` and the downloads runner), e.g. `https://audio.<domain>/tr/<edition>/<quranenc-version>/SSSAAA.m4a`, plus `manifest.json` per edition (version, voice id, per-file duration and sha256). Per-ayah files make sync trivial: play Arabic ayah N, then translation ayah N, in one queue; no timing files are needed. Optional per-surah zip for "download all" to cut request counts.
- **Cloudflare R2** ([pricing](https://developers.cloudflare.com/r2/pricing/)): $0.015/GB-month, **10 GB storage free, 10M Class B reads/month free, egress free**. 1.8 GB → $0. One full-language download is ~6,236 reads, so ~1,600 full downloads per month fit in the free tier; beyond that $0.36 per million reads. Use a custom domain (the `r2.dev` URL is rate-limited and not for production). **Recommended.**
- **Bunny** ([storage](https://bunny.net/pricing/storage/)): $0.01/GB storage, CDN from $0.002–0.01/GB, $1 minimum/month. Good second choice or mirror; egress is cheap but not zero (2.5 TB/month of downloads ≈ $12–25).
- **GitHub Releases:** free but 2 GB per asset, no CDN guarantees, and GitHub discourages use as a download CDN. Acceptable only as a backup of the source masters (keep the lossless WAV/FLAC masters somewhere durable as well: they are the expensive part).
- **Caching:** download per surah on demand, keep forever, verify sha256, evict by LRU only if the user asks; re-download only files whose hash changed after a QuranEnc version update.

## 3. Existing human recordings (and the text-mismatch problem)

The displayed text must be exactly what is heard. A recording of a different translation cannot be played under the QuranEnc text.

- **QuranEnc's own audio** ([quranenc.com/en/audio](https://quranenc.com/en/audio)): 13 human audio translations "supervised by the Islamic Content Association", player at `quranenc.com/en/audio/player/{key}`, developer data at `d.quranenc.com/data/audio/{key}`. **English is `english_rwwad`, not `english_saheeh`**; there is **no Russian, Tajik, Uzbek or Turkish**. Option: add the `english_rwwad` text edition and offer it as the "with human audio" English edition (needs QuranEnc's permission for the audio and a check of per-ayah granularity).
- **everyayah** ([list](https://everyayah.com/recitations_ayat.html)): `English/Sahih_Intnl_Ibrahim_Walk_192kbps/` (Saheeh International, per ayah). Same translation family as `english_saheeh`, but Saheeh International was revised over the years; the recording likely follows an older edition, so it must be diffed ayah by ayah before use, and rights (Saheeh International / Al-Muntada and the reader) are unclear. Other folders: Persian, Urdu, Bosnian, Azerbaijani; none for ru/tr/uz/tg.
- **Russian:** Kuliev translation audio exists in apps and archives (for example the Alafasy + Kuliev sets on [my.mail.ru](https://my.mail.ru/community/studykoran/audio)); different text from Rwwad and unclear rights. Not usable.
- **Turkish:** Diyanet "Kur'an-ı Kerim Meali" audio, surah-level, e.g. via [Audible podcast](https://www.audible.com.au/podcast/Kuran-Kerim-Meali/B0BYXV5RS8); Diyanet meal text, not Rwwad. Not usable.
- **Uzbek / Tajik:** no per-ayah human recording of `uzbek_sadiq` or `tajik_arifi` was found.

Conclusion: human audio is possible only for English (and only by switching to `english_rwwad` or after diffing the Ibrahim Walk set). For the other four languages, synthetic audio is the only way to have exact text-audio match.

## 4. On-device improvements (free tier / fallback)

**iOS**
- iOS 16+ has downloadable **Enhanced** and **Premium** voices (each 100+ MB). Once the user downloads one, `AVSpeechSynthesisVoice.speechVoices()` returns it and `FeedSpeech.voice(for:)` already picks the highest `quality`. Russian has enhanced voices (e.g. Milena, Yuri), Turkish (e.g. Yelda), English has Premium voices (e.g. Ava, Zoe); **no Uzbek or Tajik voice** exists.
- **Siri voices are not exposed** to third-party apps through AVSpeechSynthesizer.
- There is **no API to list not-yet-downloaded voices or to trigger a download**, and **no public deep link** to the voice settings ([forum 758460](https://developer.apple.com/forums/thread/758460), [forum 787779](https://developer.apple.com/forums/thread/787779)). `App-Prefs:` URLs are private and risk App Review rejection; `UIApplication.openSettingsURLString` opens only the app's own settings. The best the app can do: detect that only a `.default`-quality voice is installed and show a short instruction ("Settings → Accessibility → Spoken Content (Read & Speak) → Voices → Russian → Milena (Enhanced)").
- Known regressions: voices disappearing after iOS upgrades ([forum 735893](https://developer.apple.com/forums/thread/735893)) and iOS 26 ignoring user-selected voices ([forum 804648](https://developer.apple.com/forums/thread/804648)).
- **Personal Voice** (iOS 17): the user's own cloned voice, needs explicit authorization, English and a few languages. Not a narrator voice; not suitable.

**Android**
- Speech Services by Google offers ru, tr, en voices; pick a `Voice` with `QUALITY_VERY_HIGH` and, when online, a voice with `isNetworkConnectionRequired == true` (noticeably better). Uzbek and Tajik availability in Google TTS could not be confirmed; check on a device. Samsung devices ship Samsung TTS by default.
- An offline neural fallback is possible (Silero v5 CIS Base or Piper through ONNX runtime / sherpa-onnx), at ~50–100 MB per voice. Only worth it if pre-generated audio is not done.

The on-device voice stays as the fallback when audio is not downloaded and the user is offline.

## 5. Licensing

- **QuranEnc re-publishing terms** (shown on each translation page, e.g. [russian_rwwad](https://quranenc.com/en/browse/russian_rwwad)): no modification, addition or deletion; clear reference to QuranEnc.com as publisher and source; mention the version number; keep the transcript information; notify QuranEnc of notes on the translation; update to the latest version; no inappropriate advertisements. They speak of "contents of the translations" and **do not mention audio**. An audio rendition is a new derivative format; reading the exact text is arguably not an alteration, but this is not stated. **Ask in writing first** ([contact](https://quranenc.com/en/home/contact_us)).
- **Saheeh International**: QuranEnc republishes it with permission; its copyright belongs to its publisher. Ask QuranEnc whether their permission covers audio or whether the publisher must be asked too.
- **Permission letter (outline)** to QuranEnc (and, for English, the Saheeh International publisher):
  1. App: Quran Hifz (Android free; iOS with optional subscription), store links.
  2. Editions and versions: `russian_rwwad`, `english_saheeh` 1.1.2, `tajik_arifi`, `uzbek_sadiq`, `turkish_rwwad` (exact versions from `translations/index.json`).
  3. What: a per-ayah audio rendition of the translation text, read verbatim by a synthetic (AI) voice; footnotes not read; no words added, removed or changed. Explain any TTS-input-only normalisation (Latin transliteration for Uzbek, stress marks, expanding letters such as "Alif Lam Mim") that does not change the displayed text.
  4. Quality control: automatic check that every ayah is read word for word, native-speaker review, and a promise to fix reported errors quickly.
  5. Attribution shown with the audio: "Translation: <translator>, QuranEnc.com, version X. Audio: synthetic voice by Quran Hifz." Clear AI-voice label.
  6. Updates: regenerate changed ayahs when QuranEnc publishes a new version.
  7. Distribution: hosted by the app, downloadable inside the app only; offer the files to QuranEnc for free if they want them.
  8. Whether the audio may be part of a paid tier on iOS (ask explicitly).
  9. Ask in the same letter about using QuranEnc's human `english_rwwad` audio.

## 6. Pronunciation and QA

**Hard words** (build one term list per language, ~150–300 entries):
- Russian: Алла́х / Алла́ху, су́ра, ая́т, Муха́ммад, Ибраги́м, Му́са, Иса́, Ну́х, Лу́т, Ху́д, Сали́х, Шуа́йб, Зуль-Карна́йн, Иблис, джинны, Ка́ба, Мекка, Медина, закя́т, намаз, ихрам; hyphenated "аль-"; the disjointed letters (Алиф Лям Мим).
- English: strip diacritics for TTS input (Allāh → Allah, Raḥmān → Rahman, Sūrah → Surah) or use aliases; Arabic names (Ibraheem, Moses/Mūsā).
- Turkish: circumflex vowels (Rahmân, Rahîm), "Bismillâhirrahmânirrahîm".
- Uzbek: Cyrillic ў, қ, ғ, ҳ; vendors with Latin-only Uzbek need transliteration (o', q, g', h).
- Tajik: ҷ, ҳ, ӣ, ӯ, қ, ғ; Аллоҳ таоло.

**Per vendor:**
- ElevenLabs ([controls](https://elevenlabs.io/docs/best-practices/prompting/controls)): pronunciation dictionaries (PLS/TXT) with **alias** rules (respelling); **phoneme** rules only for `eleven_flash_v2`; Eleven v4 reads inline IPA in slashes; v3 has no `<break>` (use punctuation). Russian stress via combining acute accent (U+0301) in the TTS input usually works; test.
- Azure: SSML `<phoneme>` IPA/SAPI, `<sub>`, custom lexicon file; rich control.
- Google Chirp 3 HD: `custom_pronunciations` IPA / X-SAMPA (Preview), `<phoneme>` in sync SSML.
- Yandex: `+` stress marks and phoneme markup; best native Russian stress.
- Gemini TTS / OpenAI: no lexicon; only prompt instructions.

**QA pipeline (per ayah, automatic, then human):**
1. Generate from the exact QuranEnc text (footnote markers removed, footnotes not read); store text hash with each file.
2. Loudness-normalise (e.g. −18 LUFS mono speech), trim silence to ~250 ms lead/tail, encode.
3. **ASR round trip**: transcribe each file (ElevenLabs Scribe, Azure or Google STT, or Whisper large; Tajik/Uzbek ASR exists at ElevenLabs Scribe, AssemblyAI, Gladia) and compute word error rate against the source; flag WER above a threshold, length/duration outliers, and any missing first/last word; regenerate flagged ayahs (budgeted as the 25% retakes).
4. **Native-speaker review** per language: Al-Fatiha, Ayat al-Kursi 2:255, the longest ayah 2:282, all of juz 30, every ayah containing a term from the list, and a random 2% sample (~125 ayahs); a simple sheet: ayah, issue (mispronounced / wrong stress / skipped word / bad tone), timestamp. Budget roughly 4–8 hours per language.
5. An in-app "report a pronunciation problem" action on the translation audio, feeding a fix-and-regenerate list.

## 7. Recommendation

1. **Bake-off first (~$20, one week):** 15 fixed ayahs per language (1:1–7, 2:255, 2:282, 12:4, 19:16, 112, a prophet-names ayah, a muqatta'at ayah). Generate on ElevenLabs v3 (and v4 if priced the same), Azure HD (ru, tr, en) / Azure standard (uz), Google Chirp 3 HD and Gemini TTS (ru, tr, en), Yandex (ru, uz), Silero v5 CIS Base (tg, uz). Blind-rate with 2–3 native listeners per language. Use only paid or free-trial accounts whose terms allow it.
2. **Default plan (expected winner): ElevenLabs v3/v4 for all five languages.** One vendor, one workflow, the only major vendor with Tajik. Cost ~$337 per pass, **~$420 with retakes**, one month on Scale.
   - Budget hybrid if the bake-off ties: Azure HD for ru/tr/en (~$54) + ElevenLabs for uz/tg (~$141 + retakes) ≈ **$200–250**.
3. **Fallbacks per language:**
   - Tajik: ElevenLabs v3/v4 → Silero v5 CIS Base (MIT) → Chatterbox Tajik fine-tune (MIT, gated) → no translation audio (never read Tajik with a Russian voice).
   - Uzbek: ElevenLabs → Azure Madina/Sardor (Latin transliteration of the input) → Yandex → Silero v5 CIS Base.
   - Russian: ElevenLabs → Azure Masha/Lev HD → Yandex → Chirp 3 HD.
   - Turkish: ElevenLabs → Azure Elif/Aydın HD → Chirp 3 HD.
   - English: ElevenLabs → Azure Dragon HD / Chirp 3 HD; or human `english_rwwad` audio from QuranEnc if permitted.
4. **Delivery:** per-ayah AAC `.m4a` on Cloudflare R2 with a custom domain, manifest per edition, downloads through the existing downloads runner; keep FLAC masters in a second place.
5. **Fit with monetisation:** hosting is effectively free (R2 egress $0), so the recurring cost does not force a paywall.
   - **Android (fully free):** neural translation audio free for everyone, as the plan already says.
   - **iOS:** keep "translation audio" as a Hifz+ feature as planned (the neural audio is the Hifz+ value), and keep the system voice free for everyone, with the "download an Enhanced voice" hint. Owner decision: whether to make the neural audio free on iOS too, for parity with Android.
   - Label the audio as a synthetic voice everywhere it plays.
6. **Order of work:** permission letter to QuranEnc → bake-off → term lists → generate one language (Russian) end to end with QA → ship behind a flag → the other four.

Total one-off budget: generation ~$420 + bake-off ~$20 + native review ~$250–750 → **~$700–1,200** (≈$500 with the hybrid). Recurring: ~$0–5 per month.

## Open points to verify before spending

- Eleven v4 per-character price, GA status, and whether pronunciation dictionaries work with v3/v4.
- Real Uzbek/Tajik quality of every vendor (only native listeners can judge).
- Whether Azure MAI-Voice-2 HD voices bill at the $22/M Neural HD rate and which SSML elements they accept.
- Uzbek/Tajik voices in Google TTS on Android devices.
- QuranEnc's answer on audio, iOS paid tier, and `english_rwwad` audio.
