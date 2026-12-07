# Lag after the fix, From memory with a file feed (2026-12-07)

Same feed (`feed_112_1-4_lag.f32`), iPhone 17 simulator, Debug, fresh derived data, launch `-qhVoiceUnlimited YES -qhVoiceFile`, page 604, 112:1 > "По памяти отсюда" > "До конца суры", a fresh launch per run.
Word ends from `word_times_scribe.json`. Times in seconds after the feed start (the app's own audio clock, logged by a DEBUG `QHLAG` line in `VoiceSession.ticked`).

## What was measured
- **Before, engine only** (original code, `QHLAG` log, 2 runs): a word is decided at the first run after it ends: median 0.33 s, max 0.90 s. A run costs only 20-70 ms (mel 10-40, model 10-20, aligner 1-13), so compute is not the delay; the run period (0.5 s) and the 0.4 s minimum of new audio are.
- **Before, on screen** (LAG.md, video): median 1.5 s, max 2.4 s after the word ends. The gap to the engine figure (about 1.2 s) is the screen: a blur-to-sharp fade of 0.55 s ease-in-out (its first half is barely visible) plus the 0.3 s tone fade. (An intermediate build with only the shorter fade measured 0.57 s median on screen.)
- **After**: engine (2 runs, log) and screen (run 1, video 30 fps, 25 % of the fade, +-0.1 s). Run 2 has no video.

## Per word: end lag in seconds (word opens minus word end)
| Word | Ends at | Before, engine | After, engine (run 1 / run 2) | After, on screen (run 1) |
|---|---|---|---|---|
| 112:1 qul | 0.48 | 0.52 | 0.14 / 0.04 | 0.31 |
| 112:1 huwa | 0.84 | 0.66 | 0.29 / 0.39 | 0.48 |
| 112:1 Allahu | 1.80 | 0.20 | 0.35 / 0.24 | 0.59 |
| 112:1 ahad | 2.66 | 0.44 | 0.09 / 0.18 | 0.29 |
| 112:2 Allahu | 4.81 | 0.90 | 0.74 / 0.93 | 0.98 |
| 112:2 as-samad | 5.87 | 0.33 | 0.28 / 0.08 | 0.48 |
| 112:3 lam | 7.40 | 0.40 | 0.05 / 0.16 | 0.19 |
| 112:3 yalid | 8.06 | 0.24 | 0.08 / 0.28 | 0.33 |
| 112:3 wa-lam | 8.76 | 0.04 | -0.01 / 0.09 | 0.19 |
| 112:3 yulad | 9.72 | 0.08 | 0.04 / 0.14 | 0.27 |
| 112:4 walam | 11.49 | -0.10 | 0.05 / -0.05 | 0.30 |
| 112:4 yakun | 12.03 | 0.37 | 0.12 / 0.21 | 0.29 |
| 112:4 lahu | 12.67 | 0.33 | 0.49 / 0.28 | 0.68 |
| 112:4 kufuwan | 13.83 | 0.17 | 0.33 / 0.24 | 0.56 |
| 112:4 ahad | 14.81 | never | 0.13 / 0.23 | 0.34 |

Median / max: before engine 0.33 / 0.90; before on screen 1.5 / 2.4 (LAG.md); after engine 0.17 / 0.93; after on screen 0.33 / 0.98.
The one slow word (112:2 Allahu, 0.74-0.93 s) is the same in every run: a long elongated word whose last sign the model writes late.

## Last word and summary
Before: the model writes 112:4 ahad but never writes the closing pause sign of the word when only silence follows (the heard script ends with the letters of ahad for 5 s of feed). The live alignment counted a word as read only after that sign or once the next word began, so the last word never opened. Not a file artifact: it needs only silence after the last word, which a quiet room gives too.
After: 112:4 ahad opens 0.1-0.2 s after it ends, the session stops by itself two runs later and the summary shows "Отрывок прочитан / Без ошибок" (last frame of run 1).
A 10 s all-zero feed in the same flow opened nothing (panel stayed on "аят 1").

## Changes
1. `ForcedAligner` `closeOnStop` (used by `WindowAligner` only when the window ends the passage): the last word counts as read once its last real sign is through, without the closing pause sign.
2. `LiveFollower.MinNewSamples` 0.4 s to 0.2 s and the voice-check tick 500 ms to 250 ms (iOS `MicLoop.normalInterval` set by `VoiceSession`; Android `VoiceSession.TickNormal`). Read-along and Tarawih stay at 500 ms.
3. Word fade 0.55 s to 0.2 s ease-out (iOS `MushafPageView`, Android `PageCanvas`); iOS progress rounding epsilon.
