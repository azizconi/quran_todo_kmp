# M1: mutashabihat prototype v2 (hand-written part; `eval.py` appends the generated tables below)

Run: `python3 proto.py` (families, ~9 s), `python3 rules.py [n]` (variant rules, ~1 s), `python3 eval.py` (this report, ~15 s), `python3 eval.py sweep` (parameter sweep, ~2.5 min, run in background),
`python3 skeleton_study.py` (writes `skeleton_merges.txt`). Python 3 standard library only. Gold data: `gold.py` (Waqar144 CC0 txt files, parsed as data,
nothing from that repo is executed; it is evaluation only and does not ship; commit 7b259fc73669701695df1e9902215972255a18ee, 2453 directed pairs =
1428 distinct unordered pairs, 43 of them with multi-ayah sides) and `scratchpad/gold/sakhawi.json` if present.

## What changed in the prototype (design section 6)

1. **ORDER for crossing substitutions.** Two unaligned identical words that cross (A..B against B..A, 2:48 / 2:123 شفاعة..عدل) are one ORDER op, even if short.
   A word omitted on one side and added on the other (28:20 / 36:20 رجل) is also ORDER, not OMIT + ADD.
2. **One readable change region.** Adjacent SUBST / OMIT / ADD / LETTER columns are one region, written `[member words <- reference words]`,
   `[+added]`, `[-omitted]`, moved words `{word}`. Regions whose two sides are the same letters (لكيلا / لكي لا, فيما / في ما) are not differences at all.
3. **Rasm-only differences are exact matches** (skeleton rule below).
4. **Soft key**: only و/ف, then ب/ل, then ال are stripped. No internal letter is touched (so كتب / كتاب, قال / قل never become LETTER).
5. **Nesting**: a kept pair-span that is much longer than the family that covers it (member span < 60 percent of the pair-span) is not covered, so it gets
   its own family; `link_extensions` then marks it `extends` the shorter family (2:57 / 7:160: the whole sentence extends "كلوا من طيبات ما رزقناكم").
   `prune_dominated` drops a fragment family that another family with at least as many members already contains.
6. **Bug found and fixed in the prototype**: family members needed >= 4 exact words (`MEMBER_MIN_EXACT`), so every kept 3-word pair was silently lost
   (179 kept Waqar pairs were not in any family). And long pair-spans were swallowed by big formula components. Now every kept pair-span is in a family
   (`rescue_pairs`: re-run of the family builder on uncovered pairs, then 2-member families).
7. Confusability now counts content letters (words with document frequency <= 200) instead of all letters, and has a gentler size curve.

## M1b: fork points and variant rules (2026-12-10, review follow-up)

### 1. Fork points (proto.py: `extend_ends`, `add_forks`, render functions)
- **Neighbour words.** For every family member the words right before (up to 2) and right after (up to 3) its span, inside the same ayah, are read.
  If the span touches the ayah edge the neighbouring ayah's first / last word is stored as `ctx` and printed as `∎ (ctx: word)`; it is never matched.
- **Rule for a fork.** A member that stops short of the consensus is compared with the consensus words that follow (or precede) its span; members that reach
  the consensus end are compared with each other by the first neighbour word (compared through the soft key, so a pure و/ف/ب/ل/ال difference is not a fork;
  the majority group is the reference, a tie goes to the group with a word, then to the earlier ayah). Ayah end against a continuing word is a fork too.
  Display: `⟨own | reference⟩` (the member's divergent words, then the reference words); members of the reference group show `⟨own⟩`.
  Example: `84:10  [واما <- فاما] من اوتي كتابه ⟨وراء ظهره | بيمينه فيقول⟩`.
- **Conjunction before the span is a LETTER op, not a fork** (`extend_ends`): when the word just outside an aligned span has the same soft key as the consensus word
  (فاما / واما, وهل / هل), the span is extended by a LETTER column; a standalone `ثم` just before such a column joins the same region
  (82:17 `وما ادريك` / 82:18 `[ثم ما <- وما] ادريك`). This also applies at the right end. 117 former IDENTICAL families become NEAR this way.
- **Kinds.** IDENTICAL = same words and the same neighbours on both sides (a true refrain); FORK = same words, the neighbours differ (new); NEAR = a difference
  inside the phrase (forks are listed on its members too). Members are tagged `FORK_AFTER` / `FORK_BEFORE` when they diverge; a partial member (`part i-j`)
  with diverging neighbours is no longer printed as `=`.
- **Confusability** for FORK: factor 0.95 (IDENTICAL 0.45), everything else unchanged. So the old thresholds (conf 30) mean something else for FORK:
  old IDENTICAL conf >= 30 corresponds to FORK conf >= ~60, which is what the display filter uses (`DISPLAY_FORK_CONF`).

| | before | after |
|---|---|---|
| families | 3672 | 3663 (IDENTICAL 2551 -> 87, FORK 0 -> 2345, NEAR 1121 -> 1231) |
| former IDENTICAL families that are now FORK / still IDENTICAL / NEAR (LETTER extension) | | 2337 / 87 / 117 |
| new families without a match before (spans moved by the extension) | | 16 (8 FORK, 8 NEAR) |
| reference sets | 30/30 | 30/30 |
| Waqar144 recall, any family | 85.9 percent (1226) | 85.9 percent (1226) |
| Waqar144 recall, <= 15 members | 84.2 percent | 84.2 percent |
| Waqar144 recall, display filter | 71.6 percent (1023; 1802 families) | 76.1 percent (1086; 1982 families), FORK shown from conf 60 |
| Sakhawi found by families | 20 of 30 | 20 of 30 |

(Pair-spans and member ayahs are unchanged, so recall can only move through the filter.) FORK display cut-offs on the recall: conf 30: 82.4 percent (3402 families),
40: 81.2 (2938), 50: 79.1 (2382), 60: 76.1 (1982).

### 2. Variant rules (rules.py, a separate layer, not families)
- **Core**: 2-4 words compared through a soft key (leading و/ف, then ب/ل, then ال removed; الله, الذي, الذين, التي ... keep their ال, otherwise الله = له and الذي = ذي),
  in >= 4 ayahs (one place per ayah, <= 120). One inserted stock word between two core words is allowed (ولا باليوم الءاخر against واليوم الءاخر).
  Cores of stock words only (soft df >= 250), cores with fewer than 5 letters, and cores with too many particles (soft df >= 500, الله excepted; a 2-word core must have two real words)
  are dropped.
- **Variants** are read on one axis: `form` (hard words of the core span: prefix, article, inserted word), or, if all places have the same form, `after` / `before`
  (the most frequent neighbour word, at >= 2 places and >= 20 percent of them, is present or not: خالدين فيها ابدا x11 / without x29).
- **Emission**: >= 2 variants and the minority variants together <= 40 percent of the places. No member cap (largest 90 ayahs, 35 rules above 25 ayahs).
  A rule whose ayahs (>= 80 percent) lie inside a bigger accepted rule that shares a core word is dropped. Optional second tier `RELAX_N=8` (off by default):
  sets of >= 8 places pass with a plain majority (> 50 percent).
- **Result at the 40 percent limit**: 934 rules, 3734 ayahs. Sakhawi, rule found = one on-topic rule (core words inside the gold phrase or the reverse, rule not larger
  than 3 x gold ayahs + 2) contains every gold ayah, artifact ayahs of S24 (15:32 has another wording) and S30 (70:24-25 spans two ayahs) removed:
  by rules 5 of 30 (S02 S04 S13 S14 S23); by families or rules **22 of 30** (families 20). Of the 10 families-PARTIAL sets the rule layer finds **S04** (22 of 22 places,
  `واليوم الءاخر` x22, `باليوم` x2 ولا-form, `وباليوم` x1, `اليوم` x1) and **S23** (40 of 40 places, خالدين فيها [no ابدا] x29 / ابدا x11).
- **Not found, and why**: S15 سوف تعلمون (فسوف x6 of 11 = 54.5 percent majority, minority 45.5 percent), S22 الفوز العظيم (before-word وذلك x6 / none x7), S12 بغير حق (9 / 5 / 3): all are
  real rules but no majority of 60 percent. The plurality tier or a limit of 50 percent finds all three (8 of 30 found by rules; limit 50 percent adds 278 rules, mostly 2 : 2 splits
  of 4 places, so it is not the default). S20 غفور حليم / حليما غفورا (order and suffix), S18 and S26 (word and suffix substitutions) are outside the variant definition;
  S24 (artifact ayah) and S30 (artifact) are not rules of >= 4 ayahs.
- Precision: 20 random rules read one by one, 17 genuine, 3 stock (اتخذ الله, ربه قل, يهدي به). The first run of the layer (without the ال protection and the particle rule) had
  8 of 20 junk rules (الله / له and الذي / ذي merged, stock bigrams with a gap); those two rules were added because of that sample.

### 3. Precision after the change (read one by one, labels in `precision_labels.json`)
- **FORK**, 40 random (pool 2339): 36 genuine, 4 stock (يقولون هل, يريد الءاخره, وهم مهتدون, لا تقتلوا; confusability 34-54). Noise 10 percent at any confusability, 11 percent from 30,
  **0 percent from 60 (only 10 of the 40 reach 60, so the estimate is weak)**. Most of the 36 are the classic same start / different continuation (هاذه الشجره, اعمل صالحا, ام كنتم شهداء اذ).
- **NEAR**, 40 random (pool 1207): 36 genuine, 4 stock; noise 10 percent at any confusability (was 6 percent on 100), 5 percent from 30, 0 from 40. The NEAR pool grew by the 117
  former IDENTICAL families that now have a LETTER region; the sample is smaller than before (40 against 100), so the estimate is rougher.
- **IDENTICAL**, 20 random (pool 87, true refrains): 15 genuine, 5 stock, all under confusability 30; 0 percent from 30.

## The word comparison form (skeleton rule)

`proto.normalize_word`: marks dropped, أ إ آ ٱ -> ا, ى -> ي, ة -> ه, ؤ ئ -> ء, plus:
- **dagger alef U+0670 becomes a real alef**, except on a final alef maqsura (`عَلَىٰ` == `عَلَى`, `ٱلْهُدَىٰ` == `ٱلْهُدَى`). So 6:135 عامل == 39:39 عَٰمِل.
  As a side effect words that the old form wrongly joined are now apart: عمل / عامل, ملك / مالك, خلق / خالق, التي / الاتي, قل / قال (قَٰلَ), 158 old forms.
- **small waw / small yeh inside a word** (U+06E5, U+06E6 followed by a letter) become و / ي: إِبْرَٰهِۦمَ == إِبْرَٰهِيمَ, ٱلنَّبِيِّۦنَ == ٱلنَّبِيِّينَ,
  دَاوُۥدَ, ٱلْغَاوُۥنَ. At the end of a word (لَهُۥ, بِهِۦ) they are only a vowel mark and are dropped.
- **Rejected**: removing every non-initial alef merges 1254 groups of different words (كتب = كتاب, من = منا, ان = انا, قال = قل = قالا, علي = عاليا ...),
  top 60 listed in `skeleton_merges.txt` section 3. No و/ي folding beyond the small marks: nothing in the data needs it.
- **Validation** (`skeleton_merges.txt`): section 1 lists all 57 groups of Uthmani spellings that are now one word although the old form kept them apart
  (1228 word occurrences). Read through: every one is the same word spelled with a full letter in one verse and a dagger / small letter in another
  (كتاب / كِتَٰب, الرياح / الرِّيَٰح, سماوات / سَمَٰوَٰت, ابراهيم, قال / قَٰلَ ...). No pair of different words is in it.
  Section 2 lists the 162 old forms that are now split. After the fix 0 change regions in any family are rasm-only
  (`same-letter change regions leaked into ops: 0` below).

## Waqar144 misses: manual reading of the 40-sample (seed 5), all 202 misses at the final setting

| class | in sample | meaning |
|---|---|---|
| no / one shared word, meaning-level or same story | 16 | 3, 4, 8, 10, 11, 13, 16, 17, 19, 27, 28, 30, 32, 36, 38, 39. Parallel structure, different words (ينفعهم ولا يضرهم / نفعا ولا ضرا, the Yusuf brothers). Unreachable lexically. |
| scattered or inflected words, no long contiguous run | 8 | 1, 5, 6, 9, 18, 31, 33, 35. Shared words separated by gaps or differing in a prefix / suffix (يسرون / تسرون, عليكم / عليهم, واصبر / فاصبر). Needs soft or stem matching, not tried. |
| two or three stock words | 9 | 14, 15, 20, 21, 23, 25, 29, 34, 37 (قال الملا, في سبيل الله, الحياة الدنيا, صراطا مستقيما). Only reachable by showing stock phrases. |
| 3-4 word formula over the df limit | 7 | 2, 7, 12, 22, 24, 26, 40 (وإذا تتلى آياتنا, ومن أظلم ممن, لله ما في السماوات, ولقد أرسلنا من قبلك df 28). The df limit knob (+0.4 percent per step). |
| bug | 0 | none left |

Over all 202 misses the automatic split is: 91 with at most 1 shared word, 67 with 2 words, 41 formula, 3 below the letter floor.
**Ceiling**: 93.1 percent of gold pairs share >= 2 aligned words and 84.2 percent share >= 3; the 7 percent with no overlap are meaning-level and cannot be
found by any lexical method. We are at 85.9 percent, above the >= 3 level because rare 2-word phrases (df <= 3) are kept too; the remaining 7 percent between 85.9 and 93.1 are stock 2-word overlaps.

## Noise (precision) of the M1 run before the fork change (the current samples are in M1b section 3)

100 random NEAR families (<= 15 members) and 40 random IDENTICAL families, read one by one (labels in `precision_labels.json`):
- NEAR: 94 genuine, 6 stock phrases (confusability 11, 13, 17, 27, 56, 84), 0 wrong. Noise 6 percent at any confusability, 2 percent from 30.
- IDENTICAL: 31 genuine, 9 stock ("ان تكونوا", "كانوا يعبدون", "وهم ينظرون", "من المهتدين" ...), all with confusability <= 25. Noise 22 percent at any
  confusability, 0 percent from 30 (14 of 40 reach 30).
- **Proposed display filter**: at most 15 members, NEAR at any confusability, IDENTICAL only from confusability 30. Noise about 4 percent (weighted), recall 71.6 percent.
  Showing everything gives 85.9 percent recall at about 17 percent noise (weighted over the two samples). The trade-off is a product choice (M2), not a bug.

## Remaining problems

- Recall is 85.9 percent only without a display filter; at the strict filter 71.6 percent. The weak families are short phrases (2-3 words); a hafiz view may
  want them, a "similar ayahs" sheet should not.
- 3663 families (was 1142): many are 2-member fragments. An ayah can sit in 5-10 families (long ayahs with several phrases, plus nested ones).
  Before M3 the UI needs a rule for showing the best 1-3 families per ayah (confusability, then nesting depth).
- Families above 25 members are cut (BIG); the big Sakhawi sets are handled by the variant rule layer (خالدين فيها ابدا: 40 places in one rule), not by families.
- Fork points: a pure conjunction difference at the far end of a full-length member (member and reference both reach the consensus end and the next words differ only by و/ف)
  is hidden, not shown as a LETTER op (no anchor in the consensus). The `ctx` word of the next ayah is shown only when the span ends at the ayah edge.
  The `∎ (ctx: ...)` marks on reference-group members are visual noise on many lines; the UI should show only the divergent member's words.
- FORK is 64 percent of all families (2345 of 3663); at the display filter (<= 15 members, conf >= 60) 1982 families remain with all kinds. Short 2-word FORKs (يقولون هل, لا تقتلوا) are the noise;
  they sit under conf 55.
- Variant rules: 934 rules is a lot for a screen; many are 4-6 place rules. The UI would list only rules whose core touches the current surah / juz. Three real rules (S12, S15, S22)
  stay under the 40 percent limit (plurality tier / 50 percent finds them). Rules whose variants are different words (جاءتهم رسلنا / رسلهم, غفور حليم / حليما غفورا) are not covered.
- The parameter sweep table (`sweep_results.txt`) dates from before the fork change; `python3 eval.py sweep` re-creates it (~2.5 min).
- Stem / inflection matching (يسرون / تسرون) is not implemented; the 8 "scattered" misses and part of the 67 two-word misses would be reachable.
- Judgement of stock vs genuine is mine and lenient for the famous short sets (والله لا يهدي القوم الظالمين, ان في ذلك لآيات): a hafiz should read the 140 again (M2).
