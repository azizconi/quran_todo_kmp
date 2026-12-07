# False mistake on «الضّالّين» (1:7) in "From memory" - notes (2026-12-07)

## Cause
Not the ticks, not the thresholds, not the last-word-opens change. 1:7 is one 13 s ayah without a pause, and the madd of
«الضالين» lasts 2.7 s (feed 42.9-45.6 s). `LiveFollower` finishes the open tail by force every 4 s, cutting at the quietest moment
of the last second - inside the madd - and heard the piece after the cut ON ITS OWN. A model that starts inside a sound writes an onset
sign that is not there («قَ»/«ءَ» before the ā goes on; probe: the piece from 44.5 s gives "قَا ... ل ِ ۦ ن"). That sign lands inside the
word, its loss goes over 5 and `finish()` marks it Replaced ("not exact"); live the word never opens. Where the cut falls depends on the
tick times, hence 2 of 3 runs. Offline (real model through scripts/voice_model_server.py + FatihaTickScheduleEvalTest) the old chain gave
a mistake in the final judgement on 18 of 22 schedules (all regular 0.25 phases, 0.5, 1.0, 8 of 12 irregular, the 3 gap ones).
The same audio heard in one piece (no cut) is clean (loss 0.0).

## Fix (LiveFollower, shared)
A piece that starts at a forced cut is heard with 1 s of the audio before it, a piece that ends at one with 0.5 s after it
(`hearRange`); the rows of the extra audio are dropped (rows are 20 ms, the cut is a whole number of rows), so every frame is kept once.
`compactAudio` keeps the last second of finished audio. Only for hearings that give log-probs; real silences are cut as before.
No threshold changed. Cost: about 1.5 s more audio per model call while a sound is longer than 4 s without a pause.

## Results (real model, Fatiha feed_001.f32 and Al-Ikhlas feed_112.f32)
- Tick schedules (stop rule of VoiceSession, then finish): 50 of 50 clean (5 regular 0.25 phases, 0.5, 1.0, 40 irregular 0.25-1.5 s,
  gaps of 3/5/8 s before the end). Without the stop rule: clean too. Ikhlas: 50 of 50 clean.
- Damage eval (own, on the real audio: word replaced / word put in / word taken out, 3 schedules; `voice_eval_real.py --damage` has no
  data here): before: extra 27/27, missed 29/30, replaced 30/30, false errors elsewhere 83 of 2412 words;
  after: extra 27/27, missed 30/30, replaced 30/30, false errors elsewhere 0 of 2412. Ikhlas: 12/12, 15/15, 15/15, 0 false, same before and after.
- Unit tests: `:composeApp:testAndroidHostTest` 3094 tests, 0 failures (new: FatihaEndingGoldenTest, real log-probs in
  androidHostTest/resources/voice/golden). `:composeApp:compileAndroidMain` ok. iOS Debug build ok (fresh derived data).
- iOS simulator runs: NOT done - the simulator access request for the control tool was not answered, so no taps were possible.

## Tools
scripts/voice_model_server.py (onnx behind a pipe, cached) + FatihaTickScheduleEvalTest (off unless QH_PYTHON, QH_MODEL, QH_FEED set;
tests `schedules`, `damage` with QH_DAMAGE=1, `lastWordProbe`). Gradle needs `--rerun` as env vars are not task inputs.
