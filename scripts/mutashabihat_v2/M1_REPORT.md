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


# Generated tables (python3 eval.py)

Parameters: `{'SEED_DF': 40, 'BI_MIN_LETTERS': 7, 'BI_MAX_DF': 6, 'MATCH': 3, 'SOFT': 1, 'MISM': -2, 'GAP': -2, 'KEEP_EXACT': 4, 'KEEP_EXACT_LOW': 3, 'KEEP_IDENT_LOW': 0.6, 'KEEP_COVER_LOW': 0.0, 'FORMULA_DF': {2: 6, 3: 6, 4: 10, 5: 12}, 'FORMULA_DF_LONG': 40, 'MERGE_MIN_RATIO': 0.35, 'MERGE_MIN_WORDS': 7, 'COVER_FRAC': 0.3, 'MAX_CANDS': 20, 'MIN_LETTERS': 10, 'MIN_LETTERS_LOW': 10, 'MIN_LETTERS_NEAR': 10, 'NEAR_IDENT': 0.75, 'FIT_MIN': 0.6, 'FORMULA_MIN_EXACT': 5, 'FORMULA_MAX_OPS': 2, 'FORMULA_MIN_IDENT': 0.8, 'OVERLAP': 0.5, 'BIG': 25, 'SPLIT_MIN_IDENT': 0.7, 'SPLIT_LEVELS': ((0.8, 5), (0.85, 7), (0.9, 9), (0.95, 12), (1.0, 16), (1.0, 24)), 'MEMBER_MIN_EXACT': 2, 'ORDER_SLACK': 3, 'SOFT_PREP': True, 'TWO_MAX_DF': 3, 'TWO_MIN_LETTERS': 8, 'CONTENT_DF': 200, 'CONTENT_FULL': 24, 'EXT_RATIO': 0.6, 'DOM_COVER': 0.8}`

## Parameter sweep (table is from before the FORK change; re-run python3 eval.py sweep to refresh it; python3 eval.py sweep; refs = of 30, W-all = Waqar recall any family, W-near = NEAR only, W-disp = any kind <= 15 members, disp = families of the old display filter conf>=30 <= 15 members)
```
config                                          refs  fams   W-all  W-near  W-disp  ayahs   disp     rt
R0 prototype params (letters 18/16/15, cover .6) 29/30  1323   63.5%   42.0%   62.9%   2493   1190   4.9s
R1 R0 + family member min 3 words              29/30  1328   64.5%   43.4%   64.1%   2538   1181   5.0s
R2 R1 + cover rule off                         29/30  1461   66.4%   44.4%   66.0%   2694   1294   5.2s
R3 letters 15/13/12                            30/30  2093   76.8%   49.4%   76.4%   3420   1592   6.3s
R4 letters 12/11/11                            30/30  2527   80.9%   51.8%   80.5%   3783   1683   7.1s
R5 letters 10/10/10                            30/30  2722   82.4%   52.8%   82.0%   3902   1717   7.4s
R6 R5 + formula df 3:10 4:16 5:20              30/30  2837   83.0%   53.2%   81.9%   3957   1731   8.2s
R7 R5 + seeds bigram df<=10, letters>=6        30/30  2731   82.4%   52.8%   82.0%   3902   1726   8.4s
R8 R5 + two-word rare (df<=2), member min 2    30/30  3445   84.8%   54.3%   82.6%   4378   1736   8.3s
R9 FINAL = R5 + two-word rare (df<=3), member min 2 30/30  3672   85.9%   54.8%   84.2%   4513   1746   9.0s
R10 FINAL, two-word df<=6                      30/30  3844   87.5%   55.3%   85.9%   4671   1702  10.1s
R11 FINAL, soft key without ب/ل prefixes       30/30  3669   85.9%   54.6%   84.2%   4513   1738   9.3s
R12 FINAL, keep exact >=3 (no 4-word rule)     30/30  3672   85.9%   54.8%   84.2%   4513   1746   9.1s
R13 FINAL, letters 14/14/14                    30/30  3020   78.3%   49.2%   77.8%   4120   1547   6.7s
R14 FINAL, formula df 3:10 4:16 5:20           30/30  3850   86.3%   55.7%   85.5%   4548   1786   9.5s
```
## a) Reference sets (30)
```
FOUND   2:35 / 7:19              fam #93 (n=2, NEAR)
      2:35    =                      | اسكن انت وزوجك الجنه وكلا منها رغدا حيث شءتما ولا تقربا هاذه الشجره فتكونا من الظالمين
      7:19    SUBST                  | اسكن انت وزوجك الجنه [فكلا من <- ? ? ?] حيث شءتما ولا تقربا هاذه الشجره فتكونا من الظالمين
FOUND   2:58 / 7:161             fam #138 (n=3, FORK)
      2:58    =                      | الباب سجدا ⟨وقولوا حطه نغفر⟩
      7:161   FORK_AFTER             | الباب سجدا ⟨نغفر لكم خطياتكم | وقولوا حطه نغفر⟩
FOUND   2:49 / 7:141 / 14:6      fam #121 (n=3, NEAR)
      2:49    =                      | ⟨∎ (ctx: ينصرون)⟩ واذ نجيناكم من ءال فرعون يسومونكم سوء العذاب يذبحون ابناءكم ويستحيون نساءكم وفي ذالكم بلاء من ربكم عظيم
      7:141   SUBST                  | ⟨∎ (ctx: العالمين)⟩ واذ [انجيناكم <- ?] من ءال فرعون يسومونكم سوء العذاب [يقتلون <- ?] ابناءكم ويستحيون نساءكم وفي ذالكم بلاء من ربكم عظيم
      14:6    FORK_BEFORE,LETTER     | ⟨اذ انجياكم | واذ نجيناكم⟩ من ءال فرعون يسومونكم سوء العذاب [ويذبحون <- ?] ابناءكم ويستحيون نساءكم وفي ذالكم بلاء من ربكم عظيم
FOUND   2:173 / 16:115 / 6:145   fam #438 (n=3, NEAR)
      2:173   ADD,OMIT,SUBST         | ⟨∎ (ctx: تعبدون)⟩ انما حرم عليكم الميته والدم ولحم الخنزير وما اهل [+به] لغير الله [-?] فمن اضطر غير باغ ولا عاد [فلا اثم عليه ان <- ?] الله غفور رحيم
      6:145   FORK_BEFORE,SUBST      | ⟨او فسقا | الخنزير وما⟩ اهل لغير الله به فمن اضطر غير باغ ولا عاد فان [ربك <- ?] غفور رحيم
      16:115  =                      | ⟨∎ (ctx: تعبدون)⟩ انما حرم عليكم الميته والدم ولحم الخنزير وما اهل لغير الله به فمن اضطر غير باغ ولا عاد فان الله غفور رحيم
FOUND   2:62 / 5:69              fam #100 (n=13, NEAR)
      2:62    =                      | ⟨صالحا فلهم⟩ اجرهم عند ربهم ولا خوف عليهم ولا هم يحزنون ⟨∎ (ctx: واذ)⟩
      5:69    FORK_BEFORE,LETTER     | ⟨وعمل صالحا | عند ربهم⟩ [فلا <- ?] خوف عليهم ولا هم يحزنون ⟨∎ (ctx: لقد)⟩
FOUND   3:126 / 8:10             fam #944 (n=3, FORK)
      3:126   =                      | ⟨به وما⟩ النصر الا ⟨من عند الله⟩
      8:10    =                      | ⟨قلوبكم وما⟩ النصر الا ⟨من عند الله⟩
FOUND   2:136 / 3:84             fam #7 (n=7, NEAR)
      2:136   FORK_AFTER             | ⟨قولوا⟩ ءامنا بالله وما انزل الينا وما انزل ⟨الي ابراهيم واسماعيل | من⟩
      3:84    FORK_AFTER,FORK_BEFORE,SUBST | ⟨قل | قولوا⟩ ءامنا بالله وما انزل [علينا <- ?] وما انزل ⟨علي ابراهيم واسماعيل | من⟩
FOUND   2:61 / 3:112             fam #147 (n=4, NEAR)
      2:61    LETTER                 | ⟨بانهم كانوا⟩ يكفرون بايات الله ويقتلون النبيين بغير [الحق <- ?] ⟨ذالك بما عصوا⟩
      3:112   SUBST                  | ⟨بانهم كانوا⟩ يكفرون بايات الله ويقتلون [الانبياء <- ?] بغير حق ⟨ذالك بما عصوا⟩
FOUND   2:120 / 2:145            fam #315 (n=4, NEAR)
      2:120   OMIT,SUBST             | ⟨هو الهدي⟩ ولءن اتبعت اهواءهم [-?] بعد [الذي <- ?] جاءك من العلم ⟨ما لك من⟩
      2:145   FORK_AFTER,FORK_BEFORE | ⟨قبله بعض | هو الهدي⟩ ولءن اتبعت اهواءهم من بعد ما جاءك من العلم ⟨انك اذا لمن | ما لك من⟩
FOUND   3:62 / 38:65             fam #655 (n=20, FORK)
      3:62    FORK_AFTER,FORK_BEFORE | ⟨وما من | لا⟩ الاه الا ⟨الله وان الله | هو الحي القيوم⟩
      38:65   FORK_AFTER,FORK_BEFORE | ⟨وما من | لا⟩ الاه الا ⟨الله الواحد القهار | هو الحي القيوم⟩
FOUND   3:11 / 8:52              fam #759 (n=5, FORK)
      3:11    =                      | ⟨ءال فرعون⟩ والذين من قبلهم ⟨كذبوا باياتنا فاخذهم⟩
      8:52    FORK_AFTER             | ⟨ءال فرعون⟩ والذين من قبلهم ⟨كفروا بايات الله | كذبوا باياتنا فاخذهم⟩
FOUND   2:57 / 7:160             fam #133 (n=6, NEAR)
      2:57    FORK_BEFORE            | ⟨المن والسلوي | الذين ءامنوا⟩ كلوا من طيبات ما رزقناكم ⟨وما ظلمونا ولاكن⟩
      7:160   FORK_BEFORE            | ⟨المن والسلوي | الذين ءامنوا⟩ كلوا من طيبات ما رزقناكم ⟨وما ظلمونا ولاكن⟩
FOUND   5:6 / 4:43               fam #714 (n=3, NEAR)
      4:43    =                      | ⟨حتي تغتسلوا⟩ وان كنتم مرضي او علي سفر ⟨او جاء احد⟩
      5:6     FORK_BEFORE            | ⟨جنبا فاطهروا | حتي تغتسلوا⟩ وان كنتم مرضي او علي سفر ⟨او جاء احد⟩
FOUND   14:35 / 2:126            fam #328 (n=10, NEAR)
      2:126   FORK_AFTER             | واذ قال ابراهيم ⟨رب اجعل هاذا | لابيه⟩
      14:35   FORK_AFTER             | واذ قال ابراهيم ⟨رب اجعل هاذا | لابيه⟩
FOUND   6:151 / 17:31            fam #1766 (n=2, NEAR)
      6:151   =                      | ⟨وبالوالدين احسانا⟩ ولا تقتلوا اولادكم من املاق نحن ⟨نرزقكم واياهم ولا⟩
      17:31   FORK_AFTER,FORK_BEFORE,SUBST | ⟨∎ (ctx: بصيرا) | وبالوالدين احسانا⟩ ولا تقتلوا اولادكم [خشيه <- ?] املاق نحن ⟨نرزقهم واياكم ان | نرزقكم واياهم ولا⟩
FOUND   7:80 / 27:54             fam #1911 (n=3, FORK)
      7:80    =                      | ولوطا اذ قال لقومه اتاتون الفاحشه ⟨ما سبقكم بها⟩
      27:54   FORK_AFTER             | ولوطا اذ قال لقومه اتاتون الفاحشه ⟨وانتم تبصرون | ما سبقكم بها⟩
FOUND   11:84 / 7:85             fam #1318 (n=6, NEAR)
      7:85    FORK_BEFORE,OMIT       | ⟨فاوفوا الكيل | المكيال⟩ والميزان [-?] ولا ⟨تبخسوا الناس اشياءهم⟩
      11:84   FORK_AFTER             | ⟨ولا تنقصوا⟩ المكيال والميزان ⟨اني ارياكم بخير | بالقسط ولا⟩
FOUND   7:59 / 11:50             fam #1873 (n=9, NEAR)
      7:59    FORK_AFTER,FORK_BEFORE,LETTER | ⟨الي قومه | اخاهم هودا⟩ [فقال <- ?] ياقوم اعبدوا الله ما لكم من الاه غيره ⟨اني اخاف عليكم | افلا تتقون⟩
      11:50   FORK_AFTER             | ⟨∎ (ctx: للمتقين)⟩ والي عاد اخاهم هودا قال ياقوم اعبدوا الله ما لكم من الاه غيره ⟨ان انتم الا | افلا تتقون⟩
FOUND   10:61 / 34:3             fam #741 (n=11, NEAR)
      10:61   FORK_AFTER,FORK_BEFORE,SUBST | ⟨مثقال ذره | عليه شيء⟩ في [الارض <- ?] ولا في ⟨السماء ولا اصغر | الارض⟩
      34:3    FORK_BEFORE            | ⟨مثقال ذره | عليه شيء⟩ في السماوات ولا في الارض ⟨ولا اصغر من⟩
FOUND   2:40 / 2:47              fam #105 (n=3, FORK)
      2:40    FORK_AFTER             | يابني اسراءيل اذكروا نعمتي التي انعمت عليكم ⟨واوفوا بعهدي اوف | واني فضلتكم علي⟩
      2:47    =                      | يابني اسراءيل اذكروا نعمتي التي انعمت عليكم واني فضلتكم علي العالمين ⟨∎ (ctx: واتقوا)⟩
FOUND   7:73 / 11:61             fam #1483 (n=8, FORK)
      7:73    FORK_BEFORE            | ⟨قال ياقوم | ان⟩ اعبدوا الله ⟨ما لكم من⟩
      11:61   FORK_BEFORE            | ⟨قال ياقوم | ان⟩ اعبدوا الله ⟨ما لكم من⟩
FOUND   28:20 / 36:20            fam #3225 (n=2, NEAR)
      28:20   =                      | وجاء رجل من اقصا المدينه يسعي قال ⟨ياموسي ان الملا⟩
      36:20   FORK_AFTER,ORDER       | وجاء من اقصا المدينه {رجل} يسعي قال ⟨ياقوم اتبعوا المرسلين | ياموسي ان الملا⟩
FOUND   3:40 / 3:47              fam #827 (n=6, NEAR)
      3:40    SUBST                  | ⟨وامراتي عاقر⟩ قال كذالك الله [يفعل <- ?] ما يشاء ⟨∎ (ctx: قال)⟩
      3:47    FORK_AFTER,FORK_BEFORE | ⟨يمسسني بشر | وامراتي عاقر⟩ قال كذالك الله يخلق ما يشاء ⟨اذا قضي امرا | ∎⟩
FOUND   6:95 / 3:27              fam #801 (n=4, NEAR)
      3:27    FORK_BEFORE,SUBST      | ⟨اليل وتخرج | يخرج⟩ الحي من الميت [وتخرج <- ?] الميت من الحي ⟨وترزق من تشاء⟩
      6:95    FORK_AFTER,SUBST       | ⟨الحب والنوي⟩ يخرج الحي من الميت [ومخرج <- ?] الميت من الحي ⟨ذالكم الله فاني | وترزق من تشاء⟩
FOUND   2:48 / 2:123             fam #117 (n=14, FORK)
      2:48    FORK_BEFORE            | ⟨منها عدل | عنهم العذاب⟩ ولا هم ينصرون ⟨∎ (ctx: واذ)⟩
      2:123   FORK_BEFORE            | ⟨تنفعها شفاعه | عنهم العذاب⟩ ولا هم ينصرون ⟨∎ (ctx: واذ)⟩
FOUND   7:12 / 38:76             fam #1811 (n=2, FORK)
      7:12    =                      | ⟨اذ امرتك⟩ قال انا خير منه خلقتني من نار وخلقته من طين
      38:76   FORK_BEFORE            | ⟨∎ (ctx: العالين) | اذ امرتك⟩ قال انا خير منه خلقتني من نار وخلقته من طين
FOUND   11:39 / 39:40            fam #2385 (n=3, FORK)
      11:39   =                      | ⟨فسوف⟩ تعلمون من ياتيه عذاب يخزيه ويحل عليه عذاب مقيم ⟨∎ (ctx: حتي)⟩
      39:40   FORK_BEFORE            | ⟨∎ (ctx: تعلمون) | تعلمون⟩ من ياتيه عذاب يخزيه ويحل عليه عذاب مقيم ⟨∎ (ctx: انا)⟩
FOUND   11:93 / 39:39            fam #1735 (n=4, FORK)
      11:93   =                      | ⟨وياقوم⟩ اعملوا علي مكانتكم ⟨اني عامل سوف⟩
      39:39   =                      | ⟨قل ياقوم⟩ اعملوا علي مكانتكم ⟨اني عامل فسوف⟩
FOUND   6:135 / 39:39            fam #1735 (n=4, FORK)
      6:135   =                      | ⟨قل ياقوم⟩ اعملوا علي مكانتكم ⟨اني عامل فسوف⟩
      39:39   =                      | ⟨قل ياقوم⟩ اعملوا علي مكانتكم ⟨اني عامل فسوف⟩
FOUND   11:93 / 6:135            fam #1735 (n=4, FORK)
      6:135   =                      | ⟨قل ياقوم⟩ اعملوا علي مكانتكم ⟨اني عامل فسوف⟩
      11:93   =                      | ⟨وياقوم⟩ اعملوا علي مكانتكم ⟨اني عامل سوف⟩
reference sets found: 30 of 30
```
## b) Stats
```
candidates 30942, kept pair-spans 12011, families 3663, runtime 8.6s
kinds: {'FORK': 2345, 'NEAR': 1231, 'IDENTICAL': 87}
sub-families (extends another family): 313
FORK families: 2345 (members with a diverging neighbour: 4419 of 6692 members)
members with FORK_AFTER: 6065, FORK_BEFORE: 6264 (all kinds, divergent only)
kind before -> after (matched by first ayah + consensus; 'new' = no such family before): IDENTICAL->FORK 2337, IDENTICAL->IDENTICAL 87, IDENTICAL->NEAR 117, NEAR->NEAR 1106, new->FORK 8, new->NEAR 8
members distribution (16 = 16+): 2:1929, 3:821, 4:323, 5:176, 6:114, 7:77, 8:57, 9:41, 10:35, 11:25, 12:8, 13:10, 14:11, 15:6, 16:30
max family size 25
ayahs in any family: 4513; in NEAR families: 2648
  NEAR with confusability >= 30: 1141 families, 2468 ayahs
  NEAR with confusability >= 40: 1074 families, 2373 ayahs
  NEAR with confusability >= 60: 830 families, 1924 ayahs
  NEAR with confusability >= 80: 532 families, 1301 ayahs
display set (display filter: <=15 members, NEAR any conf, IDENTICAL conf>=30, FORK conf>=60): 1982 families, 3452 ayahs
same-letter (spelling / word-division) change regions leaked into ops: 0; suppressed: 2
```
## c) Waqar144 recall
```
Gold: 1428 distinct unordered pairs (Waqar144). Found = both sides linked by one family (multi-ayah side: any of its ayahs).
filter                              conf0 conf30 conf40 conf60 conf80
any kind                            85.9%  79.8%  76.9%  63.0%  43.6%   (1226/1139/1098/900/623 of 1428)
any kind, family size<=15           84.2%  79.6%  76.9%  63.0%  43.6%   (1202/1136/1098/900/623 of 1428)
NEAR only                           59.7%  54.3%  52.9%  43.9%  30.4%   (852/776/756/627/434 of 1428)
NEAR only, family size<=15          57.6%  54.1%  52.9%  43.9%  30.4%   (822/772/756/627/434 of 1428)
PROPOSED DISPLAY FILTER (<=15 members; NEAR any conf, IDENTICAL / FORK conf>=60): 1982 families, recall 76.1% (1086 of 1428)
```
## d) Sakhawi gold
```
FOUND   S01      رجزا من السماء                 fam #142 n=3 3/3 ayahs
FOUND   S02      هذه القريه فكلوا منها حيث      fam #139 n=2 2/2 ayahs
FOUND   S03      فاتوا بسوره                    fam #51 n=3 2/2 ayahs
PARTIAL S04      بالله باليوم الءاخر            fam #589 n=14 11/22 ayahs
FOUND   S05      ما انزل الله بها من سلطن       fam #1899 n=3 3/3 ayahs
FOUND   S06      وما انزل                       fam #7 n=7 3/3 ayahs
FOUND   S07      ابناءكم ويستحيون نساءكم        fam #121 n=3 3/3 ayahs
FOUND   S08      ولا يءخذ منها عدل              fam #118 n=2 2/2 ayahs
FOUND   S09      للطاءفين والركع السجود         fam #325 n=2 2/2 ayahs
FOUND   S10      والنصري                        fam #155 n=3 3/3 ayahs
FOUND   S11      الا ابليس ابي                  fam #90 n=7 3/3 ayahs
PARTIAL S12      النبين بغير حق                 fam #147 n=4 4/5 ayahs
FOUND   S13      سيروا في الارض انظروا كيف      fam #955 n=14 4/4 ayahs
FOUND   S14      يسيروا في الارض                fam #955 n=14 7/7 ayahs
PARTIAL S15      سوف تعلمون                     fam #1735 n=4 3/11 ayahs
FOUND   S16      تعجبك امولهم                   fam #2161 n=2 2/2 ayahs
FOUND   S17      كل نفس ما كسبت                 fam #706 n=8 4/4 ayahs
PARTIAL S18      يعلم ما تبدون وما تكتمون       fam #87 n=3 3/3 ayahs
FOUND   S19      خلق كل شيء                     fam #1688 n=4 4/4 ayahs
PARTIAL S20      غفور حليم                      fam #584 n=3 2/6 ayahs
FOUND   S21      لا يشكرون                      fam #622 n=16 5/5 ayahs
PARTIAL S22      الفوز العظيم                   fam #54 n=24 6/13 ayahs
PARTIAL S23      خلدين فيها ابدا                fam #54 n=24 16/40 ayahs
PARTIAL S24      ما منعك                        fam #2635 n=2 2/3 ayahs
FOUND   S25      رجل المدينه يسعي               fam #3225 n=2 2/2 ayahs
PARTIAL S26      جاءتهم رسلنا                   fam #1937 n=9 6/8 ayahs
FOUND   S27      لو شاء الله                    fam #180 n=8 2/2 ayahs
FOUND   S28      جواب قومه الا ان قالوا         fam #1917 n=4 4/4 ayahs
FOUND   S29      حتي يلقوا يومهم                fam #3495 n=4 3/3 ayahs
PARTIAL S30      للساءل والمحروم                fam #3538 n=2 2/3 ayahs
Sakhawi rules found: 20 of 30
```
## d2) Variant rules (rules.py, not families)
```
variant rules: 944 (cores of 2-4 words, >= 4 ayahs, >= 2 variants, minority <= 40%); places in rules: 3834 ayahs
rules by number of ayahs (decade, 60 = 60+): 0:693, 10:178, 20:45, 30:12, 40:6, 50:3, 60:7
largest rule: 90 ayahs; rules with > 25 ayahs (would not fit a family): 42

status  id       phrase                     family best rule (ayahs of the gold set inside it / gold ayahs)
-       S01      رجزا من السماء             FOUND  
RULE    S02      هذه القريه فكلوا منها حيث  FOUND  R877 core 'فكلوا منها' 2/2 ayahs (rule has 4)
-       S03      فاتوا بسوره                FOUND  
RULE    S04      بالله باليوم الءاخر        -      R42 core 'واليوم الءاخر' 22/22 ayahs (rule has 26)
-       S05      ما انزل الله بها من سلطن   FOUND  
-       S06      وما انزل                   FOUND  
-       S07      ابناءكم ويستحيون نساءكم    FOUND  
-       S08      ولا يءخذ منها عدل          FOUND  
-       S09      للطاءفين والركع السجود     FOUND  
-       S10      والنصري                    FOUND  
-       S11      الا ابليس ابي              FOUND  
RULE    S12      النبين بغير حق             -      R101 core 'بغير الحق' 5/5 ayahs (rule has 17)
RULE    S13      سيروا في الارض انظروا كيف  FOUND  R444 core 'سيروا في الارض' 4/4 ayahs (rule has 6)
RULE    S14      يسيروا في الارض            FOUND  R369 core 'يسيروا في الارض' 7/7 ayahs (rule has 7)
RULE    S15      سوف تعلمون                 -      R207 core 'فسوف تعلمون' 11/11 ayahs (rule has 11)
-       S16      تعجبك امولهم               FOUND  
-       S17      كل نفس ما كسبت             FOUND  
-       S18      يعلم ما تبدون وما تكتمون   -      
-       S19      خلق كل شيء                 FOUND  
-       S20      غفور حليم                  -      
-       S21      لا يشكرون                  FOUND  
RULE    S22      الفوز العظيم               -      R152 core 'الفوز العظيم' 13/13 ayahs (rule has 13)
RULE    S23      خلدين فيها ابدا            -      R16 core 'خالدين فيها' 40/40 ayahs (rule has 40)
-       S24      ما منعك                    -      
-       S25      رجل المدينه يسعي           FOUND  
-       S26      جاءتهم رسلنا               -      
-       S27      لو شاء الله                FOUND  
-       S28      جواب قومه الا ان قالوا     FOUND  
-       S29      حتي يلقوا يومهم            FOUND  
-       S30      للساءل والمحروم            -      
Sakhawi found by the rule layer: 8 of 30 (artifact ayahs removed for S24, S30: 8)
Sakhawi found by a family OR a rule: 25 of 30 (families alone: 20)

Sensitivity of the minority limit (share of places outside the majority variant):
<= 40%: 944 rules, Sakhawi found by the rule layer 8: S02 S04 S12 S13 S14 S15 S22 S23
<=40% + plurality tier (sets of >= 8 places with a majority > 50%): 944 rules, Sakhawi found by the rule layer 8: S02 S04 S12 S13 S14 S15 S22 S23
<= 45%: 967 rules, Sakhawi found by the rule layer 8: S02 S04 S12 S13 S14 S15 S22 S23
<= 50%: 1212 rules, Sakhawi found by the rule layer 8: S02 S04 S12 S13 S14 S15 S22 S23
<= 55%: 1216 rules, Sakhawi found by the rule layer 8: S02 S04 S12 S13 S14 S15 S22 S23
```
## d3) Variant rule examples and precision sample
```
Sakhawi-like rules (picked by core text; a Sakhawi set that is not a rule at the 40% limit is absent):
R207  core: فسوف تعلمون   (11 ayahs, majority 6, exceptions 5; axis form)
   * فسوف تعلمون                        x6   6:135 7:123 11:39 16:55 30:34 39:39
     سوف تعلمون                         x3   11:93 102:3 102:4
     فلسوف تعلمون                       x1   26:49
     وسوف تعلمون                        x1   6:67
R16  core: خالدين فيها   (40 ayahs, majority 29, exceptions 11; axis after ابدا)
   * خالدين فيها [no ابدا]              x29  2:162 3:15 3:88 3:136 3:198 4:13 5:85 6:128 9:68 9:72 ..+19
     خالدين فيها ابدا                   x11  4:57 4:122 4:169 5:119 9:22 9:100 33:65 64:9 65:11 72:23 ..+1
R42  core: واليوم الءاخر   (26 ayahs, majority 22, exceptions 4; axis form)
   * واليوم الءاخر                      x22  2:62 2:126 2:177 2:228 2:232 2:264 3:114 4:39 4:59 4:136 ..+12
     باليوم الءاخر                      x2   4:38 9:29
     اليوم الءاخر                       x1   29:36
     وباليوم الءاخر                     x1   2:8
R152  core: الفوز العظيم   (13 ayahs, majority 7, exceptions 6; axis before وذالك)
   * [no وذالك] الفوز العظيم            x7   9:72 9:111 10:64 37:60 40:9 44:57 57:12
     وذالك الفوز العظيم                 x6   4:13 5:119 9:89 9:100 61:12 64:9
R101  core: بغير الحق   (17 ayahs, majority 9, exceptions 8; axis form)
   * بغير الحق                          x9   2:61 7:33 7:146 10:23 28:39 40:75 41:15 42:42 46:20
     بغير حق                            x5   3:21 3:112 3:181 4:155 22:40
     غير الحق                           x3   3:154 5:77 6:93

Sets that fail the 40% limit but have a plurality (only with RELAX_N=8, not in the default list):
R207  core: فسوف تعلمون   (11 ayahs, majority 6, exceptions 5; axis form)
   * فسوف تعلمون                        x6   6:135 7:123 11:39 16:55 30:34 39:39
     سوف تعلمون                         x3   11:93 102:3 102:4
     فلسوف تعلمون                       x1   26:49
     وسوف تعلمون                        x1   6:67
R152  core: الفوز العظيم   (13 ayahs, majority 7, exceptions 6; axis before وذالك)
   * [no وذالك] الفوز العظيم            x7   9:72 9:111 10:64 37:60 40:9 44:57 57:12
     وذالك الفوز العظيم                 x6   4:13 5:119 9:89 9:100 61:12 64:9
R101  core: بغير الحق   (17 ayahs, majority 9, exceptions 8; axis form)
   * بغير الحق                          x9   2:61 7:33 7:146 10:23 28:39 40:75 41:15 42:42 46:20
     بغير حق                            x5   3:21 3:112 3:181 4:155 22:40
     غير الحق                           x3   3:154 5:77 6:93

20 random rules (seed 3), judged by reading: genuine 0, stock 0, wrong 0, unjudged 20
[unjudged] R244  core: نعمت الله   (10 ayahs, majority 8, exceptions 2; axis form)
   * نعمت الله                          x8   2:231 3:103 5:11 14:28 14:34 16:83 16:114 35:3
     بنعمت الله                         x1   31:31
     وبنعمت الله                        x1   16:72
[unjudged] R607  core: الم اقل   (5 ayahs, majority 3, exceptions 2; axis after لكم)
   * الم اقل لكم                        x3   2:33 12:96 68:28
     الم اقل [no لكم]                   x2   18:72 18:75
[unjudged] R558  core: فهم لا يءمنون   (5 ayahs, majority 4, exceptions 1; axis form)
   * فهم لا يءمنون                      x4   6:12 6:20 8:55 36:7
     وهم لا يءمنون                      x1   19:39
[unjudged] R134  core: ذكر الله   (14 ayahs, majority 10, exceptions 4; axis form)
   * ذكر الله                           x10  5:91 8:2 22:35 24:37 39:22 39:23 39:45 58:19 ..+2
     بذكر الله                          x1   13:28
     لذكر الله                          x1   57:16
     وذكر الله                          x1   33:21
     ولذكر الله                         x1   29:45
[unjudged] R379  core: الله مثلا   (7 ayahs, majority 5, exceptions 2; axis after للذين)
   * الله مثلا [no للذين]               x5   14:24 16:75 16:76 16:112 39:29
     الله مثلا للذين                    x2   66:10 66:11
[unjudged] R938  core: يدخلون الجنه   (4 ayahs, majority 3, exceptions 1; axis before فاولاءك)
   * فاولاءك يدخلون الجنه               x3   4:124 19:60 40:40
     [no فاولاءك] يدخلون الجنه          x1   7:40
[unjudged] R619  core: انكم اذا   (5 ayahs, majority 4, exceptions 1; axis form)
   * انكم اذا                           x4   4:140 7:90 23:34 23:35
     وانكم اذا                          x1   26:42
[unjudged] R486  core: حتي حين   (6 ayahs, majority 4, exceptions 2; axis before عنهم)
   * [no عنهم] حتي حين                  x4   12:35 23:25 23:54 51:43
     عنهم حتي حين                       x2   37:174 37:178
[unjudged] R641  core: ربهم جنات   (5 ayahs, majority 3, exceptions 2; axis form)
   * ربهم جنات                          x3   3:15 68:34 98:8
     ربهم لهم جنات                      x1   3:198
     ربهم وجنات                         x1   3:136
[unjudged] R595  core: الذكر والانثي   (5 ayahs, majority 3, exceptions 2; axis form)
   * الذكر والانثي                      x3   53:45 75:39 92:3
     الذكر وله الانثي                   x1   53:21
     ذكر وانثي                          x1   49:13
[unjudged] R68  core: اصحاب النار   (20 ayahs, majority 11, exceptions 9; axis before اولاءك)
   * اولاءك اصحاب النار                 x11  2:39 2:81 2:217 2:257 2:275 3:116 7:36 10:27 ..+3
     [no اولاءك] اصحاب النار            x9   5:29 7:44 7:47 7:50 39:8 40:6 40:43 59:20 ..+1
[unjudged] R621  core: انهم هم   (5 ayahs, majority 4, exceptions 1; axis form)
   * انهم هم                            x4   2:12 2:13 23:111 58:18
     انهم كانوا هم                      x1   53:52
[unjudged] R14  core: العزيز الحكيم   (42 ayahs, majority 29, exceptions 13; axis form)
   * العزيز الحكيم                      x29  2:129 3:6 3:18 3:62 3:126 5:118 14:4 16:60 ..+21
     عزيز حكيم                          x13  2:209 2:220 2:228 2:240 2:260 5:38 8:10 8:49 ..+5
[unjudged] R931  core: وهاذا كتاب   (4 ayahs, majority 3, exceptions 1; axis form)
   * وهاذا كتاب                         x3   6:92 6:155 46:12
     هاذا الكتاب                        x1   18:49
[unjudged] R858  core: طبع الله   (4 ayahs, majority 3, exceptions 1; axis form)
   * طبع الله                           x3   4:155 16:108 47:16
     وطبع الله                          x1   9:93
[unjudged] R481  core: به قبل   (6 ayahs, majority 4, exceptions 2; axis form)
   * به قبل                             x4   4:159 7:123 27:39 27:40
     به من قبل                          x2   10:74 34:53
[unjudged] R266  core: الله مع   (9 ayahs, majority 7, exceptions 2; axis form)
   * الله مع                            x7   2:153 2:194 8:19 8:46 9:36 9:123 16:128
     الله والله مع                      x2   2:249 8:66
[unjudged] R565  core: مما رزقكم الله   (5 ayahs, majority 3, exceptions 2; axis after حلالا)
   * مما رزقكم الله [no حلالا]          x3   6:142 7:50 36:47
     مما رزقكم الله حلالا               x2   5:88 16:114
[unjudged] R240  core: كانوا يفترون   (10 ayahs, majority 8, exceptions 2; axis before ما)
   * ما كانوا يفترون                    x8   3:24 6:24 7:53 10:30 11:21 16:87 28:75 46:28
     [no ما] كانوا يفترون               x2   6:138 29:13
[unjudged] R197  core: اجرا عظيما   (11 ayahs, majority 9, exceptions 2; axis form)
   * اجرا عظيما                         x9   4:40 4:67 4:74 4:95 4:114 4:146 4:162 33:29 ..+1
     واجرا عظيما                        x2   33:35 48:29

First 10 rules by size:
R1  core: كل شيء   (90 ayahs, majority 85, exceptions 5; axis form)
   * كل شيء                             x85  2:20 2:106 2:109 2:148 2:259 2:284 ..+79
     وكل شيء                            x5   13:8 17:12 36:12 54:52 78:29
R2  core: ياايها الذين ءامنوا   (89 ayahs, majority 62, exceptions 27; axis after لا)
   * ياايها الذين ءامنوا [no لا]        x62  2:153 2:172 2:178 2:183 2:208 2:254 ..+56
     ياايها الذين ءامنوا لا             x27  2:104 2:264 3:118 3:130 3:156 4:19 ..+21
R3  core: دون الله   (71 ayahs, majority 70, exceptions 1; axis before من)
   * من دون الله                        x70  2:23 2:107 2:165 3:64 3:79 4:119 ..+64
     [no من] دون الله                   x1   37:86
R4  core: يوم القيامه   (70 ayahs, majority 60, exceptions 10; axis form)
   * يوم القيامه                        x60  2:113 2:174 2:212 3:55 3:77 3:161 ..+54
     ويوم القيامه                       x8   2:85 4:159 11:60 11:99 28:41 28:42 ..+2
     بيوم القيامه                       x1   75:1
     ليوم القيامه                       x1   21:47
R5  core: سبيل الله   (65 ayahs, majority 42, exceptions 23; axis before في)
   * في سبيل الله                       x42  2:154 2:190 2:195 2:218 2:244 2:246 ..+36
     [no في] سبيل الله                  x23  2:217 3:99 4:160 4:167 6:116 7:45 ..+17
R6  core: الحيواه الدنيا   (61 ayahs, majority 58, exceptions 3; axis form)
   * الحيواه الدنيا                     x58  2:85 2:86 2:204 2:212 3:14 3:117 ..+52
     بالحيواه الدنيا                    x3   9:38 10:7 13:26
R7  core: عند الله   (61 ayahs, majority 58, exceptions 3; axis form)
   * عند الله                           x58  2:79 2:80 2:89 2:94 2:101 2:103 ..+52
     فعند الله                          x2   4:94 4:134
     وعند الله                          x1   14:46
R8  core: غفور رحيم   (56 ayahs, majority 42, exceptions 14; axis form)
   * غفور رحيم                          x42  2:173 2:182 2:192 2:199 2:218 2:226 ..+36
     الغفور الرحيم                      x7   10:107 12:98 15:49 28:16 39:53 42:5 ..+1
     لغفور رحيم                         x7   6:165 7:153 7:167 11:41 16:18 16:110 ..+1
R9  core: واتقوا الله   (54 ayahs, majority 29, exceptions 25; axis form)
   * واتقوا الله                        x29  2:189 2:194 2:196 2:203 2:223 2:231 ..+23
     فاتقوا الله                        x16  3:50 3:123 5:100 8:1 11:78 26:108 ..+10
     اتقوا الله                         x9   2:278 3:102 4:131 5:35 5:112 9:119 ..+3
R10  core: وعملوا الصالحات   (52 ayahs, majority 50, exceptions 2; axis before ءامنوا)
   * ءامنوا وعملوا الصالحات             x50  2:25 2:82 2:277 3:57 4:57 4:122 ..+44
     [no ءامنوا] وعملوا الصالحات        x2   11:11 24:55
```
## e) Waqar144 misses
```
Missed gold pairs (any family kind, no filter): 202 of 1428
Auto classes of the misses (exact = shared words of the best local alignment):
  no lexical overlap (<=1 shared word)         91
  too_short (2 words)                          67
  formula                                      41
  letters                                       3

40 sampled misses (seed 5): text of both ayahs (normalized words), shared words, auto class
 1. 29:18 | 35:25   exact=4  [formula] 3
      29:18: وان تكذبوا فقد كذب امم من قبلكم وما علي الرسول الا البلاغ المبين
      35:25: وان يكذبوك فقد كذب الذين من قبلهم جاءتهم رسلهم بالبينات وبالزبر وبالكتاب المنير
      shared: وان فقد كذب من
 2. 10:15 | 31:7   exact=3  [formula] 8
      10:15: واذا تتلي عليهم ءاياتنا بينات قال الذين لا يرجون لقاءنا اءت بقرءان غير هاذا او بدله قل ما يكون لي ان ابدله من تلقاء نفسي ان اتبع الا ما يوحي الي اني اخاف ان عصيت ربي عذاب يوم عظيم
      31:7: واذا تتلي عليه ءاياتنا ولي مستكبرا كان لم يسمعها كان في اذنيه وقرا فبشره بعذاب اليم
      shared: واذا تتلي ءاياتنا
 3. 52:24 | 56:19   exact=0  [no lexical overlap (<=1 shared word)] None
      52:24: ويطوف عليهم غلمان لهم كانهم لءلء مكنون
      56:19: لا يصدعون عنها ولا ينزفون
 4. 12:22 | 12:69   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.11)
      12:22: ولما بلغ اشده ءاتيناه حكما وعلما وكذالك نجزي المحسنين
      12:69: ولما دخلوا علي يوسف ءاوي اليه اخاه قال اني انا اخوك فلا تبتءس بما كانوا يعملون
 5. 37:53 | 17:98   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.14)
      37:53: اءذا متنا وكنا ترابا وعظاما اءنا لمدينون
      17:98: ذالك جزاءهم بانهم كفروا باياتنا وقالوا اءذا كنا عظاما ورفاتا اءنا لمبعوثون خلقا جديدا
 6. 64:4 | 11:5   exact=5  [formula] 12
      64:4: يعلم ما في السماوات والارض ويعلم ما تسرون وما تعلنون والله عليم بذات الصدور
      11:5: الا انهم يثنون صدورهم ليستخفوا منه الا حين يستغشون ثيابهم يعلم ما يسرون وما يعلنون انه عليم بذات الصدور
      shared: ما وما عليم بذات الصدور
 7. 31:7 | 34:43   exact=3  [formula] 8
      31:7: واذا تتلي عليه ءاياتنا ولي مستكبرا كان لم يسمعها كان في اذنيه وقرا فبشره بعذاب اليم
      34:43: واذا تتلي عليهم ءاياتنا بينات قالوا ما هاذا الا رجل يريد ان يصدكم عما كان يعبد ءاباءكم وقالوا ما هاذا الا افك مفتري وقال الذين كفروا للحق لما جاءهم ان هاذا الا سحر مبين
      shared: واذا تتلي ءاياتنا
 8. 25:55 | 34:42   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.07)
      25:55: ويعبدون من دون الله ما لا ينفعهم ولا يضرهم وكان الكافر علي ربه ظهيرا
      34:42: فاليوم لا يملك بعضكم لبعض نفعا ولا ضرا ونقول للذين ظلموا ذوقوا عذاب النار التي كنتم بها تكذبون
 9. 2:151 | 3:164   exact=2  [too_short (2 words)] (2, 1.0, 0.12)
      2:151: كما ارسلنا فيكم رسولا منكم يتلوا عليكم ءاياتنا ويزكيكم ويعلمكم الكتاب والحكمه ويعلمكم ما لم تكونوا تعلمون
      3:164: لقد من الله علي المءمنين اذ بعث فيهم رسولا من انفسهم يتلوا عليهم ءاياته ويزكيهم ويعلمهم الكتاب والحكمه وان كانوا من قبل لفي ضلال مبين
      shared: الكتاب والحكمه
10. 20:16 | 28:87   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.1)
      20:16: فلا يصدنك عنها من لا يءمن بها واتبع هوياه فتردي
      28:87: ولا يصدنك عن ءايات الله بعد اذ انزلت اليك وادع الي ربك ولا تكونن من المشركين
11. 9:96 | 9:74   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.07)
      9:96: يحلفون لكم لترضوا عنهم فان ترضوا عنهم فان الله لا يرضي عن القوم الفاسقين
      9:74: يحلفون بالله ما قالوا ولقد قالوا كلمه الكفر وكفروا بعد اسلامهم وهموا بما لم ينالوا وما نقموا الا ان اغنياهم الله ورسوله من فضله فان يتوبوا يك خيرا لهم وان يتولوا يعذبهم الله عذابا اليما في الدنيا والءاخره وما لهم في الارض من ولي ولا نصير
12. 57:1 | 64:1   exact=4  [formula] 11
      57:1: سبح لله ما في السماوات والارض وهو العزيز الحكيم
      64:1: يسبح لله ما في السماوات وما في الارض له الملك وله الحمد وهو علي كل شيء قدير
      shared: لله ما في السماوات
13. 3:66 | 3:119   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.05)
      3:66: هاانتم هاءلاء حاججتم فيما لكم به علم فلم تحاجون فيما ليس لكم به علم والله يعلم وانتم لا تعلمون
      3:119: هاانتم اولاء تحبونهم ولا يحبونكم وتءمنون بالكتاب كله واذا لقوكم قالوا ءامنا واذا خلوا عضوا عليكم الانامل من الغيظ قل موتوا بغيظكم ان الله عليم بذات الصدور
14. 7:88 | 7:109   exact=2  [too_short (2 words)] (2, 1.0, 0.22)
      7:88: قال الملا الذين استكبروا من قومه لنخرجنك ياشعيب والذين ءامنوا معك من قريتنا او لتعودن في ملتنا قال اولو كنا كارهين
      7:109: قال الملا من قوم فرعون ان هاذا لساحر عليم
      shared: قال الملا
15. 6:136 | 6:100   exact=2  [too_short (2 words)] (2, 1.0, 0.13)
      6:136: وجعلوا لله مما ذرا من الحرث والانعام نصيبا فقالوا هاذا لله بزعمهم وهاذا لشركاءنا فما كان لشركاءهم فلا يصل الي الله وما كان لله فهو يصل الي شركاءهم ساء ما يحكمون
      6:100: وجعلوا لله شركاء الجن وخلقهم وخرقوا له بنين وبنات بغير علم سبحانه وتعالي عما يصفون
      shared: وجعلوا لله
16. 12:59 | 12:69   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.06)
      12:59: ولما جهزهم بجهازهم قال اءتوني باخ لكم من ابيكم الا ترون اني اوفي الكيل وانا خير المنزلين
      12:69: ولما دخلوا علي يوسف ءاوي اليه اخاه قال اني انا اخوك فلا تبتءس بما كانوا يعملون
17. 20:89 | 6:71   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.08)
      20:89: افلا يرون الا يرجع اليهم قولا ولا يملك لهم ضرا ولا نفعا
      6:71: قل اندعوا من دون الله ما لا ينفعنا ولا يضرنا ونرد علي اعقابنا بعد اذ هديانا الله كالذي استهوته الشياطين في الارض حيران له اصحاب يدعونه الي الهدي اءتنا قل ان هدي الله هو الهدي وامرنا لنسلم لرب العالمين
18. 52:48 | 68:48   exact=2  [too_short (2 words)] (2, 1.0, 0.2)
      52:48: واصبر لحكم ربك فانك باعيننا وسبح بحمد ربك حين تقوم
      68:48: فاصبر لحكم ربك ولا تكن كصاحب الحوت اذ نادي وهو مكظوم
      shared: لحكم ربك
19. 12:67 | 39:38   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.04)
      12:67: وقال يابني لا تدخلوا من باب واحد وادخلوا من ابواب متفرقه وما اغني عنكم من الله من شيء ان الحكم الا لله عليه توكلت وعليه فليتوكل المتوكلون
      39:38: ولءن سالتهم من خلق السماوات والارض ليقولن الله قل افرءيتم ما تدعون من دون الله ان ارادني الله بضر هل هن كاشفات ضره او ارادني برحمه هل هن ممسكات رحمته قل حسبي الله عليه يتوكل المتوكلون
20. 26:119 | 7:72   exact=2  [too_short (2 words)] (2, 0.67, 0.5)
      26:119: فانجيناه ومن معه في الفلك المشحون
      7:72: فانجيناه والذين معه برحمه منا وقطعنا دابر الذين كذبوا باياتنا وما كانوا مءمنين
      shared: فانجيناه معه
21. 6:71 | 13:16   exact=2  [too_short (2 words)] (2, 1.0, 0.08)
      6:71: قل اندعوا من دون الله ما لا ينفعنا ولا يضرنا ونرد علي اعقابنا بعد اذ هديانا الله كالذي استهوته الشياطين في الارض حيران له اصحاب يدعونه الي الهدي اءتنا قل ان هدي الله هو الهدي وامرنا لنسلم لرب العالمين
      13:16: قل من رب السماوات والارض قل الله قل افاتخذتم من دونه اولياء لا يملكون لانفسهم نفعا ولا ضرا قل هل يستوي الاعمي والبصير ام هل تستوي الظلمات والنور ام جعلوا لله شركاء خلقوا كخلقه فتشابه الخلق عليهم قل الله خالق كل شيء وهو الواحد القهار
      shared: قل من
22. 27:8 | 28:30   exact=3  [formula] 7
      27:8: فلما جاءها نودي ان بورك من في النار ومن حولها وسبحان الله رب العالمين
      28:30: فلما اتياها نودي من شاطء الواد الايمن في البقعه المباركه من الشجره ان ياموسي اني انا الله رب العالمين
      shared: الله رب العالمين
23. 48:2 | 48:20   exact=2  [too_short (2 words)] (2, 1.0, 0.13)
      48:2: ليغفر لك الله ما تقدم من ذنبك وما تاخر ويتم نعمته عليك ويهديك صراطا مستقيما
      48:20: وعدكم الله مغانم كثيره تاخذونها فعجل لكم هاذه وكف ايدي الناس عنكم ولتكون ءايه للمءمنين ويهديكم صراطا مستقيما
      shared: صراطا مستقيما
24. 2:114 | 6:93   exact=3  [formula] 9
      2:114: ومن اظلم ممن منع مساجد الله ان يذكر فيها اسمه وسعي في خرابها اولاءك ما كان لهم ان يدخلوها الا خاءفين لهم في الدنيا خزي ولهم في الءاخره عذاب عظيم
      6:93: ومن اظلم ممن افتري علي الله كذبا او قال اوحي الي ولم يوح اليه شيء ومن قال سانزل مثل ما انزل الله ولو تري اذ الظالمون في غمرات الموت والملاءكه باسطوا ايديهم اخرجوا انفسكم اليوم تجزون عذاب الهون بما كنتم تقولون علي الله غير الحق وكنتم عن ءاياته تستكبرون
      shared: ومن اظلم ممن
25. 9:41 | 9:81   exact=3  [formula] 42
      9:41: انفروا خفافا وثقالا وجاهدوا باموالكم وانفسكم في سبيل الله ذالكم خير لكم ان كنتم تعلمون
      9:81: فرح المخلفون بمقعدهم خلاف رسول الله وكرهوا ان يجاهدوا باموالهم وانفسهم في سبيل الله وقالوا لا تنفروا في الحر قل نار جهنم اشد حرا لو كانوا يفقهون
      shared: في سبيل الله
26. 13:38 | 30:47   exact=4  [formula] 28
      13:38: ولقد ارسلنا رسلا من قبلك وجعلنا لهم ازواجا وذريه وما كان لرسول ان ياتي بايه الا باذن الله لكل اجل كتاب
      30:47: ولقد ارسلنا من قبلك رسلا الي قومهم فجاءوهم بالبينات فانتقمنا من الذين اجرموا وكان حقا علينا نصر المءمنين
      shared: ولقد ارسلنا من قبلك
27. 10:49 | 21:66   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.09)
      10:49: قل لا املك لنفسي ضرا ولا نفعا الا ما شاء الله لكل امه اجل اذا جاء اجلهم فلا يستخرون ساعه ولا يستقدمون
      21:66: قال افتعبدون من دون الله ما لا ينفعكم شيا ولا يضركم
28. 7:188 | 20:89   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.08)
      7:188: قل لا املك لنفسي نفعا ولا ضرا الا ما شاء الله ولو كنت اعلم الغيب لاستكثرت من الخير وما مسني السوء ان انا الا نذير وبشير لقوم يءمنون
      20:89: افلا يرون الا يرجع اليهم قولا ولا يملك لهم ضرا ولا نفعا
29. 12:73 | 12:95   exact=2  [too_short (2 words)] (2, 1.0, 0.33)
      12:73: قالوا تالله لقد علمتم ما جءنا لنفسد في الارض وما كنا سارقين
      12:95: قالوا تالله انك لفي ضلالك القديم
      shared: قالوا تالله
30. 52:20 | 56:16   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.33)
      52:20: متكين علي سرر مصفوفه وزوجناهم بحور عين
      56:16: متكين عليها متقابلين
31. 3:184 | 35:25   exact=5  [formula] 3
      3:184: فان كذبوك فقد كذب رسل من قبلك جاءو بالبينات والزبر والكتاب المنير
      35:25: وان يكذبوك فقد كذب الذين من قبلهم جاءتهم رسلهم بالبينات وبالزبر وبالكتاب المنير
      shared: فقد كذب من بالبينات المنير
32. 7:64 | 7:83   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.14)
      7:64: فكذبوه فانجيناه والذين معه في الفلك واغرقنا الذين كذبوا باياتنا انهم كانوا قوما عمين
      7:83: فانجيناه واهله الا امراته كانت من الغابرين
33. 29:18 | 35:4   exact=2  [too_short (2 words)] (2, 0.67, 0.27)
      29:18: وان تكذبوا فقد كذب امم من قبلكم وما علي الرسول الا البلاغ المبين
      35:4: وان يكذبوك فقد كذبت رسل من قبلك والي الله ترجع الامور
      shared: وان فقد
34. 33:37 | 33:50   exact=2  [too_short (2 words)] (2, 1.0, 0.06)
      33:37: واذ تقول للذي انعم الله عليه وانعمت عليه امسك عليك زوجك واتق الله وتخفي في نفسك ما الله مبديه وتخشي الناس والله احق ان تخشياه فلما قضي زيد منها وطرا زوجناكها لكي لا يكون علي المءمنين حرج في ازواج ادعياءهم اذا قضوا منهن وطرا وكان امر الله مفعولا
      33:50: ياايها النبي انا احللنا لك ازواجك الاتي ءاتيت اجورهن وما ملكت يمينك مما افاء الله عليك وبنات عمك وبنات عماتك وبنات خالك وبنات خالاتك الاتي هاجرن معك وامراه مءمنه ان وهبت نفسها للنبي ان اراد النبي ان يستنكحها خالصه لك من دون المءمنين قد علمنا ما فرضنا عليهم في ازواجهم وما ملكت ايمانهم لكيلا يكون عليك حرج وكان الله غفورا رحيما
      shared: وكان الله
35. 17:49 | 37:16   exact=2  [too_short (2 words)] (2, 1.0, 0.29)
      17:49: وقالوا اءذا كنا عظاما ورفاتا اءنا لمبعوثون خلقا جديدا
      37:16: اءذا متنا وكنا ترابا وعظاما اءنا لمبعوثون
      shared: اءنا لمبعوثون
36. 7:46 | 7:48   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.07)
      7:46: وبينهما حجاب وعلي الاعراف رجال يعرفون كلا بسيمياهم ونادوا اصحاب الجنه ان سلام عليكم لم يدخلوها وهم يطمعون
      7:48: ونادي اصحاب الاعراف رجالا يعرفونهم بسيمياهم قالوا ما اغني عنكم جمعكم وما كنتم تستكبرون
37. 7:51 | 29:64   exact=2  [too_short (2 words)] (2, 1.0, 0.13)
      7:51: الذين اتخذوا دينهم لهوا ولعبا وغرتهم الحيواه الدنيا فاليوم ننسياهم كما نسوا لقاء يومهم هاذا وما كانوا باياتنا يجحدون
      29:64: وما هاذه الحيواه الدنيا الا لهو ولعب وان الدار الءاخره لهي الحيوان لو كانوا يعلمون
      shared: الحيواه الدنيا
38. 2:3 | 27:3   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.12)
      2:3: الذين يءمنون بالغيب ويقيمون الصلواه ومما رزقناهم ينفقون
      27:3: الذين يقيمون الصلواه ويءتون الزكواه وهم بالءاخره هم يوقنون
39. 2:3 | 31:4   exact=1  [no lexical overlap (<=1 shared word)] (1, 1.0, 0.12)
      2:3: الذين يءمنون بالغيب ويقيمون الصلواه ومما رزقناهم ينفقون
      31:4: الذين يقيمون الصلواه ويءتون الزكواه وهم بالءاخره هم يوقنون
40. 9:5 | 22:41   exact=3  [formula] 12
      9:5: فاذا انسلخ الاشهر الحرم فاقتلوا المشركين حيث وجدتموهم وخذوهم واحصروهم واقعدوا لهم كل مرصد فان تابوا واقاموا الصلواه وءاتوا الزكواه فخلوا سبيلهم ان الله غفور رحيم
      22:41: الذين ان مكناهم في الارض اقاموا الصلواه وءاتوا الزكواه وامروا بالمعروف ونهوا عن المنكر ولله عاقبه الامور
      shared: الصلواه وءاتوا الزكواه
```
## f) Precision sample
```
NEAR families with <= 15 members: pool 1207; random sample 40 (seed 2025), judged by reading the Arabic
  confusability cut-off:    c>=0   c>=30   c>=40   c>=60
  shown                      40      38      34      28
  genuine                    36      36      34      28
  stock                       4       2       0       0
  wrong                       0       0       0       0
  unjudged                    0       0       0       0
  noise (stock+wrong)/shown:  10.0%    5.3%    0.0%    0.0%
  [stock, c=17] #220 NEAR n=10 conf=18  consensus: الله يهدي من
         majority form x4 of 10
         continued by sub-families #1652
         2:90    FORK_AFTER,FORK_BEFORE,OMIT ⟨ان ينزل | هدياهم ولاكن⟩ الله [-يهدي] من ⟨فضله علي من | يشاء الي صراط⟩
         2:142   FORK_BEFORE            ⟨المشرق والمغرب | الله⟩ يهدي من ⟨يشاء الي صراط⟩  (part 1-3 of 3)
         2:213   FORK_BEFORE,LETTER     ⟨الحق باذنه | هدياهم ولاكن⟩ [والله <- الله] يهدي من ⟨يشاء الي صراط⟩
         ... +7 more
  [stock, c=8] #246 NEAR n=7 conf=9  consensus: من الله ما
         majority form x4 of 7
         2:102   ADD,FORK_AFTER,FORK_BEFORE ⟨الا باذن | من⟩ الله [+ويتعلمون] ما ⟨يضرهم ولا ينفعهم | لا ينفعنا ولا⟩  (part 1-3 of 3)
         6:71    ADD,FORK_BEFORE        ⟨قل اندعوا | ويعبدون⟩ من [+دون] الله ما ⟨لا ينفعنا ولا⟩
         6:108   ADD,FORK_AFTER,FORK_BEFORE ⟨الذين يدعون | ويعبدون⟩ من [+دون] الله ⟨فيسبوا الله عدوا | ما⟩  (part 0-2 of 3)
         ... +4 more
  [stock, c=36] #153 NEAR n=4 conf=36  consensus: مما تنبت الارض ومن
         majority form x3 of 4
         2:61    LETTER                 ⟨يخرج لنا⟩ مما تنبت الارض [من <- ومن] ⟨بقلها وقثاءها وفومها⟩
         19:40   FORK_AFTER,FORK_BEFORE ⟨نحن نرث | مما تنبت⟩ الارض ومن ⟨عليها والينا يرجعون | بقلها وقثاءها وفومها⟩  (part 2-4 of 4)
         23:84   FORK_AFTER,FORK_BEFORE ⟨قل لمن | مما تنبت⟩ الارض ومن ⟨فيها ان كنتم | بقلها وقثاءها وفومها⟩  (part 2-4 of 4)
         ... +1 more
  [stock, c=32] #1126 NEAR n=3 conf=32  consensus: ولا علي انفسكم ان
         majority form x2 of 3
         4:29    SUBST                  ⟨تراض منكم⟩ ولا [تقتلوا <- علي] انفسكم ان ⟨الله كان بكم⟩
         10:23   FORK_AFTER,FORK_BEFORE ⟨انما بغيكم | ولا⟩ علي انفسكم ⟨متاع الحيواه الدنيا | ان⟩  (part 1-3 of 4)
         24:61   FORK_AFTER,FORK_BEFORE ⟨المريض حرج | تراض منكم⟩ ولا علي انفسكم ان ⟨تاكلوا من بيوتكم | الله كان بكم⟩
IDENTICAL families with <= 15 members: pool 87; random sample 20 (seed 78), judged by reading the Arabic
  confusability cut-off:    c>=0   c>=30   c>=40   c>=60
  shown                      20      10       7       0
  genuine                    15      10       7       0
  stock                       5       0       0       0
  wrong                       0       0       0       0
  unjudged                    0       0       0       0
  noise (stock+wrong)/shown:  25.0%    0.0%    0.0%    0.0%
  [stock, c=25] #2404 IDENTICAL n=2 conf=25  consensus: القوي العزيز
         11:66   =                      القوي العزيز
         42:19   =                      القوي العزيز
  [stock, c=21] #1489 IDENTICAL n=3 conf=21  consensus: عنها معرضين
         6:4     =                      عنها معرضين
         15:81   =                      عنها معرضين
         36:46   =                      عنها معرضين
  [stock, c=19] #3088 IDENTICAL n=3 conf=20  consensus: بها تكذبون
         23:105  =                      بها تكذبون
         34:42   =                      بها تكذبون
         52:14   =                      بها تكذبون
  [stock, c=29] #240 IDENTICAL n=2 conf=29  consensus: وبشري للمءمنين
         2:97    =                      وبشري للمءمنين
         27:2    =                      وبشري للمءمنين
  [stock, c=19] #3608 IDENTICAL n=2 conf=20  consensus: في جنه عاليه
         69:22   =                      في جنه عاليه
         88:10   =                      في جنه عاليه
FORK families with <= 15 members: pool 2339; random sample 40 (seed 31), judged by reading the Arabic
  confusability cut-off:    c>=0   c>=30   c>=40   c>=60
  shown                      40      36      33      10
  genuine                    36      32      30      10
  stock                       4       4       3       0
  wrong                       0       0       0       0
  unjudged                    0       0       0       0
  noise (stock+wrong)/shown:  10.0%   11.1%    9.1%    0.0%
  [stock, c=41] #987 FORK n=2 conf=42  consensus: يقولون هل
         3:154   =                      ⟨ظن الجاهليه⟩ يقولون هل ⟨لنا من الامر⟩
         42:44   FORK_AFTER,FORK_BEFORE ⟨راوا العذاب | ظن الجاهليه⟩ يقولون هل ⟨الي مرد من | لنا من الامر⟩
  [stock, c=53] #978 FORK n=2 conf=54  consensus: يريد الءاخره
         3:152   =                      ⟨ومنكم من⟩ يريد الءاخره ⟨ثم صرفكم عنهم⟩
         8:67    FORK_AFTER,FORK_BEFORE ⟨الدنيا والله | ومنكم من⟩ يريد الءاخره ⟨والله عزيز حكيم | ثم صرفكم عنهم⟩
  [stock, c=45] #1645 FORK n=2 conf=46  consensus: وهم مهتدون
         6:82    =                      ⟨لهم الامن⟩ وهم مهتدون
         36:21   FORK_BEFORE            ⟨يسلكم اجرا | لهم الامن⟩ وهم مهتدون
  [stock, c=34] #1460 FORK n=2 conf=34  consensus: لا تقتلوا
         5:95    =                      ⟨الذين ءامنوا⟩ لا تقتلوا ⟨الصيد وانتم حرم⟩
         12:10   FORK_AFTER,FORK_BEFORE ⟨قاءل منهم | الذين ءامنوا⟩ لا تقتلوا ⟨يوسف والقوه في | الصيد وانتم حرم⟩
```
## g) Juz 1 and Juz 30, inside
```

### Juz 1 (inside): 58 families, top 30 by confusability
#26 FORK n=3 conf=100  consensus: واذا لقوا الذين ءامنوا قالوا ءامنا واذا خلوا
   2:14    =                      ⟨∎ (ctx: يعلمون)⟩ واذا لقوا الذين ءامنوا قالوا ءامنا واذا خلوا ⟨الي شياطينهم قالوا⟩
   2:76    FORK_AFTER             ⟨∎ (ctx: يعلمون)⟩ واذا لقوا الذين ءامنوا قالوا ءامنا واذا ⟨خلا بعضهم الي | خلوا⟩  (part 0-7 of 8)
#28 NEAR n=4 conf=100  consensus: اولاءك الذين اشتروا الحيواه الدنيا بالءاخره
   majority form x3 of 4
   2:16    FORK_AFTER             ⟨∎ (ctx: يعمهون)⟩ اولاءك الذين اشتروا ⟨الضلاله بالهدي فما | الحيواه الدنيا بالءاخره⟩  (part 0-3 of 6)
   2:86    =                      ⟨∎ (ctx: تعملون)⟩ اولاءك الذين اشتروا الحيواه الدنيا بالءاخره ⟨فلا يخفف عنهم⟩
#98 NEAR n=4 conf=100  consensus: فتاب عليكم انه هو التواب الرحيم
   majority form x3 of 4
   2:37    SUBST                  ⟨ربه كلمات⟩ فتاب [عليه <- عليكم] انه هو التواب الرحيم
   2:54    FORK_BEFORE            ⟨عند بارءكم | ربه كلمات⟩ فتاب عليكم انه هو التواب الرحيم
#105 FORK n=3 conf=100  consensus: يابني اسراءيل اذكروا نعمتي التي انعمت عليكم واني فضلتكم علي العالمين
   2:40    FORK_AFTER             يابني اسراءيل اذكروا نعمتي التي انعمت عليكم ⟨واوفوا بعهدي اوف | واني فضلتكم علي⟩  (part 0-7 of 11)
   2:47    =                      يابني اسراءيل اذكروا نعمتي التي انعمت عليكم واني فضلتكم علي العالمين ⟨∎ (ctx: واتقوا)⟩
   2:122   =                      يابني اسراءيل اذكروا نعمتي التي انعمت عليكم واني فضلتكم علي العالمين ⟨∎ (ctx: واتقوا)⟩
#118 NEAR n=2 conf=100  consensus: واتقوا يوما لا تجزي نفس عن نفس شيا ولا يقبل منها شفاعه ولا يءخذ منها عدل ولا هم ينصرون
   majority form x1 of 2
   extends family #117,#119 (a longer phrase shared by 2 of its members)
   2:48    =                      واتقوا يوما لا تجزي نفس عن نفس شيا ولا يقبل منها شفاعه ولا يءخذ منها عدل ولا هم ينصرون
   2:123   ORDER,SUBST            واتقوا يوما لا تجزي نفس عن نفس شيا ولا يقبل منها {عدل} ولا [تنفعها <- يءخذ منها] {شفاعه} ولا هم ينصرون
#125 FORK n=2 conf=100  consensus: ثم اتخذتم العجل من بعده وانتم ظالمون
   2:51    =                      ⟨اربعين ليله⟩ ثم اتخذتم العجل من بعده وانتم ظالمون
   2:92    FORK_BEFORE            ⟨موسي بالبينات | اربعين ليله⟩ ثم اتخذتم العجل من بعده وانتم ظالمون
#158 NEAR n=5 conf=100  consensus: من ءامن منهم بالله واليوم الءاخر
   majority form x4 of 5
   continued by sub-families #156
   2:62    OMIT                   ⟨والنصاري والصابين⟩ من ءامن [-منهم] بالله واليوم الءاخر ⟨وعمل صالحا فلهم⟩
   2:126   FORK_AFTER,FORK_BEFORE ⟨من الثمرات | والنصاري والصابين⟩ من ءامن منهم بالله واليوم الءاخر ⟨قال ومن كفر | وعمل صالحا فلهم⟩
#162 FORK n=2 conf=100  consensus: واذ اخذنا ميثاقكم ورفعنا فوقكم الطور خذوا ما ءاتيناكم بقوه
   extends family #161 (a longer phrase shared by 2 of its members)
   2:63    =                      واذ اخذنا ميثاقكم ورفعنا فوقكم الطور خذوا ما ءاتيناكم بقوه ⟨واذكروا ما فيه⟩
   2:93    FORK_AFTER             واذ اخذنا ميثاقكم ورفعنا فوقكم الطور خذوا ما ءاتيناكم بقوه ⟨واسمعوا قالوا سمعنا | واذكروا ما فيه⟩
#172 NEAR n=4 conf=100  consensus: قالوا ادع لنا ربك يبين لنا ما هي قال انه يقول انها بقره
   majority form x3 of 4
   2:68    =                      ⟨∎ (ctx: الجاهلين)⟩ قالوا ادع لنا ربك يبين لنا ما هي قال انه يقول انها بقره ⟨لا فارض ولا⟩
   2:69    FORK_AFTER,SUBST       ⟨∎ (ctx: تءمرون)⟩ قالوا ادع لنا ربك يبين لنا ما [لونها <- هي] قال انه يقول انها بقره ⟨صفراء فاقع لونها | لا فارض ولا⟩
   2:70    FORK_AFTER             ⟨∎ (ctx: الناظرين)⟩ قالوا ادع لنا ربك يبين لنا ما هي ⟨ان البقر تشابه | قال انه يقول⟩  (part 0-8 of 13)
   2:71    FORK_BEFORE            ⟨∎ (ctx: لمهتدون) | ما هي⟩ قال انه يقول انها بقره ⟨لا ذلول تثير⟩  (part 8-13 of 13)
#213 NEAR n=2 conf=100  consensus: ولما جاءهم كتاب من عند الله مصدق لما معهم
   majority form x1 of 2
   extends family #215 (a longer phrase shared by 2 of its members)
   2:89    =                      ولما جاءهم كتاب من عند الله مصدق لما معهم ⟨وكانوا من قبل⟩
   2:101   FORK_AFTER,SUBST       ولما جاءهم [رسول <- كتاب] من عند الله مصدق لما معهم ⟨نبذ فريق من | وكانوا من قبل⟩
#270 NEAR n=4 conf=100  consensus: ان الله له ملك السماوات والارض وما لكم من دون الله من ولي ولا نصير
   majority form x2 of 4
   extends family #263 (a longer phrase shared by 4 of its members)
   2:107   =                      ⟨الم تعلم⟩ ان الله له ملك السماوات والارض وما لكم من دون الله من ولي ولا نصير ⟨∎ (ctx: ام)⟩
   2:120   FORK_BEFORE,OMIT       ⟨ما لك | وما لكم⟩ من [-دون] الله من ولي ولا نصير ⟨∎ (ctx: الذين)⟩  (part 8-15 of 15)
#295 NEAR n=2 conf=100  consensus: كذالك قال الذين لا يعلمون مثل قولهم
   majority form x1 of 2
   2:113   =                      ⟨يتلون الكتاب⟩ كذالك قال الذين لا يعلمون مثل قولهم ⟨فالله يحكم بينهم⟩
   2:118   FORK_AFTER,FORK_BEFORE,SUBST ⟨تاتينا ءايه | يتلون الكتاب⟩ كذالك قال الذين [من قبلهم <- لا يعلمون] مثل قولهم ⟨تشابهت قلوبهم قد | فالله يحكم بينهم⟩
#323 FORK n=5 conf=98  consensus: الي ابراهيم واسماعيل واسحاق ويعقوب والاسباط
   continued by sub-families #355
   2:125   FORK_AFTER             ⟨مصلي وعهدنا⟩ الي ابراهيم واسماعيل ⟨ان طهرا بيتي | واسحاق ويعقوب والاسباط⟩  (part 0-3 of 6)
   2:136   FORK_BEFORE            ⟨وما انزل | مصلي وعهدنا⟩ الي ابراهيم واسماعيل واسحاق ويعقوب والاسباط ⟨وما اوتي موسي⟩
   2:140   FORK_AFTER,FORK_BEFORE ⟨تقولون ان | الي⟩ ابراهيم واسماعيل واسحاق ويعقوب والاسباط ⟨كانوا هودا او | وما اوتي موسي⟩  (part 1-6 of 6)
#23 NEAR n=2 conf=92  consensus: الا انهم هم المفسدون ولاكن لا
   majority form x1 of 2
   2:12    FORK_BEFORE            ⟨∎ (ctx: مصلحون) | ءامن السفهاء⟩ الا انهم هم المفسدون ولاكن لا ⟨يشعرون⟩
   2:13    FORK_AFTER,SUBST       ⟨ءامن السفهاء⟩ الا انهم هم [السفهاء <- المفسدون] ولاكن لا ⟨يعلمون | يشعرون⟩
#345 NEAR n=7 conf=86  consensus: ابراهيم واسماعيل واسحاق ويعقوب
   majority form x5 of 7
   continued by sub-families #355
   2:133   FORK_AFTER,FORK_BEFORE ⟨والاه ءاباءك | انزل الي⟩ ابراهيم واسماعيل واسحاق ⟨الاها واحدا ونحن | ويعقوب⟩  (part 0-3 of 4)
   2:136   =                      ⟨انزل الي⟩ ابراهيم واسماعيل واسحاق ويعقوب ⟨والاسباط وما اوتي⟩
   2:140   FORK_BEFORE            ⟨تقولون ان | انزل الي⟩ ابراهيم واسماعيل واسحاق ويعقوب ⟨والاسباط كانوا هودا⟩
#171 NEAR n=5 conf=84  consensus: قالوا ياموسي ادع لنا ربك بما عهد عندك
   majority form x3 of 5
   2:68    FORK_AFTER,OMIT        ⟨∎ (ctx: الجاهلين)⟩ قالوا [-ياموسي] ادع لنا ربك ⟨يبين لنا ما | بما عهد عندك⟩  (part 0-5 of 8)
   2:69    FORK_AFTER,OMIT        ⟨∎ (ctx: تءمرون)⟩ قالوا [-ياموسي] ادع لنا ربك ⟨يبين لنا ما | بما عهد عندك⟩  (part 0-5 of 8)
   2:70    FORK_AFTER,OMIT        ⟨∎ (ctx: الناظرين)⟩ قالوا [-ياموسي] ادع لنا ربك ⟨يبين لنا ما | بما عهد عندك⟩  (part 0-5 of 8)
#7 NEAR n=7 conf=83  consensus: ءامنا بالله وما انزل الينا وما انزل من
   majority form x3 of 7
   continued by sub-families #355
   2:4     FORK_BEFORE,SUBST      ⟨يءمنون بما | بالله وما⟩ انزل [اليك <- الينا] وما انزل من ⟨قبلك وبالءاخره هم⟩  (part 3-8 of 8)
   2:136   FORK_AFTER             ⟨قولوا⟩ ءامنا بالله وما انزل الينا وما انزل ⟨الي ابراهيم واسماعيل | من⟩  (part 0-7 of 8)
#288 NEAR n=3 conf=83  consensus: هودا او نصاري تهتدوا قل
   majority form x2 of 3
   2:111   FORK_AFTER             ⟨من كان⟩ هودا او نصاري ⟨تلك امانيهم قل | تهتدوا قل⟩  (part 0-3 of 5)
   2:135   FORK_BEFORE            ⟨وقالوا كونوا | من كان⟩ هودا او نصاري تهتدوا قل ⟨بل مله ابراهيم⟩
   2:140   FORK_AFTER,FORK_BEFORE,OMIT ⟨والاسباط كانوا | من كان⟩ هودا او نصاري [-تهتدوا] قل ⟨ءانتم اعلم ام | بل مله ابراهيم⟩
#111 NEAR n=9 conf=79  consensus: فاقيموا الصلواه وءاتوا الزكواه
   majority form x6 of 9
   continued by sub-families #281
   2:43    FORK_AFTER,LETTER      ⟨∎ (ctx: تعلمون)⟩ [واقيموا <- فاقيموا] الصلواه وءاتوا الزكواه ⟨واركعوا مع الراكعين | واطيعوا الرسول لعلكم⟩
   2:83    FORK_AFTER,FORK_BEFORE,LETTER ⟨للناس حسنا | ∎⟩ [واقيموا <- فاقيموا] الصلواه وءاتوا الزكواه ⟨ثم توليتم الا | واطيعوا الرسول لعلكم⟩
   2:110   FORK_AFTER,LETTER      ⟨∎ (ctx: قدير)⟩ [واقيموا <- فاقيموا] الصلواه وءاتوا الزكواه ⟨وما تقدموا لانفسكم | واطيعوا الرسول لعلكم⟩
#130 FORK n=2 conf=79  consensus: واذ قلتم ياموسي لن
   2:55    =                      واذ قلتم ياموسي لن ⟨نءمن لك حتي⟩
   2:61    FORK_AFTER             واذ قلتم ياموسي لن ⟨نصبر علي طعام | نءمن لك حتي⟩
#161 FORK n=3 conf=79  consensus: واذ اخذنا ميثاقكم
   continued by sub-families #162
   2:63    =                      واذ اخذنا ميثاقكم ⟨ورفعنا فوقكم الطور⟩
   2:84    FORK_AFTER             واذ اخذنا ميثاقكم ⟨لا تسفكون دماءكم | ورفعنا فوقكم الطور⟩
   2:93    =                      واذ اخذنا ميثاقكم ⟨ورفعنا فوقكم الطور⟩
#103 NEAR n=9 conf=73  consensus: اولاءك اصحاب النار هم فيها خالدون
   majority form x5 of 9
   continued by sub-families #193
   2:39    =                      ⟨وكذبوا باياتنا⟩ اولاءك اصحاب النار هم فيها خالدون
   2:82    FORK_BEFORE,SUBST      ⟨وعملوا الصالحات | وكذبوا باياتنا⟩ اولاءك اصحاب [الجنه <- النار] هم فيها خالدون
#349 FORK n=4 conf=68  consensus: تسلون عما كانوا يعملون
   continued by sub-families #347
   2:134   =                      ⟨كسبتم ولا⟩ تسلون عما كانوا يعملون ⟨∎ (ctx: وقالوا)⟩
   2:141   =                      ⟨كسبتم ولا⟩ تسلون عما كانوا يعملون ⟨∎ (ctx: سيقول)⟩
#348 NEAR n=3 conf=64  consensus: لها ما كسبت ولكم ما
   majority form x2 of 3
   continued by sub-families #347
   2:134   =                      ⟨قد خلت⟩ لها ما كسبت ولكم ما ⟨كسبتم ولا تسلون⟩
   2:141   =                      ⟨قد خلت⟩ لها ما كسبت ولكم ما ⟨كسبتم ولا تسلون⟩
#123 FORK n=3 conf=61  consensus: وانتم تنظرون
   2:50    =                      ⟨ءال فرعون⟩ وانتم تنظرون
   2:55    FORK_BEFORE            ⟨فاخذتكم الصاعقه | ءال فرعون⟩ وانتم تنظرون
#119 FORK n=3 conf=56  consensus: واتقوا يوما
   continued by sub-families #118
   2:48    =                      واتقوا يوما ⟨لا تجزي نفس⟩
   2:123   =                      واتقوا يوما ⟨لا تجزي نفس⟩
#347 IDENTICAL n=2 conf=56  consensus: تلك امه قد خلت لها ما كسبت ولكم ما كسبتم ولا تسلون عما كانوا يعملون
   extends family #348,#349 (a longer phrase shared by 2 of its members)
   2:134   =                      تلك امه قد خلت لها ما كسبت ولكم ما كسبتم ولا تسلون عما كانوا يعملون
   2:141   =                      تلك امه قد خلت لها ما كسبت ولكم ما كسبتم ولا تسلون عما كانوا يعملون
#261 FORK n=12 conf=54  consensus: الم تعلم ان الله له ملك السماوات والارض
   2:106   FORK_AFTER,FORK_BEFORE ⟨او مثلها | ∎⟩ الم تعلم ان الله ⟨علي كل شيء | له ملك السماوات⟩  (part 0-4 of 8)
   2:107   =                      ⟨∎ (ctx: قدير)⟩ الم تعلم ان الله له ملك السماوات والارض ⟨وما لكم من⟩
#226 NEAR n=9 conf=52  consensus: مصدقا لما بين يديه
   majority form x8 of 9
   continued by sub-families #734,#1391
   2:91    FORK_AFTER             ⟨وهو الحق⟩ مصدقا لما ⟨معهم قل فلم | بين يديه⟩  (part 0-2 of 4)
   2:97    FORK_AFTER,FORK_BEFORE ⟨باذن الله | وهو الحق⟩ مصدقا لما بين يديه ⟨وهدي وبشري للمءمنين | من التورياه وءاتيناه⟩
#215 FORK n=3 conf=52  consensus: ولما جاءهم
   continued by sub-families #213
   2:89    =                      ولما جاءهم ⟨كتاب من عند⟩
   2:101   FORK_AFTER             ولما جاءهم ⟨رسول من عند | كتاب من عند⟩

### Juz 30 (inside): 47 families, top 30 by confusability
#2783 NEAR n=5 conf=100  consensus: فاما من اوتي كتابه بيمينه فيقول
   majority form x2 of 5
   84:7    FORK_AFTER             ⟨∎ (ctx: فملاقيه)⟩ فاما من اوتي كتابه بيمينه ⟨∎ (ctx: فسوف) | فيقول⟩  (part 0-5 of 6)
   84:10   FORK_AFTER,LETTER      ⟨∎ (ctx: مسرورا)⟩ [واما <- فاما] من اوتي كتابه ⟨وراء ظهره | بيمينه فيقول⟩  (part 0-4 of 6)
#3660 NEAR n=2 conf=100  consensus: يعمل مثقال ذره خيرا يره
   majority form x1 of 2
   99:7    =                      يعمل مثقال ذره خيرا يره
   99:8    SUBST                  يعمل مثقال ذره [شرا <- خيرا] يره
#3640 NEAR n=2 conf=92  consensus: فان الجحيم هي الماوي
   majority form x1 of 2
   79:39   =                      فان الجحيم هي الماوي
   79:41   SUBST                  فان [الجنه <- الجحيم] هي الماوي
#3645 NEAR n=4 conf=92  consensus: كلا ان كتاب الابرار لفي
   majority form x2 of 4
   82:13   FORK_BEFORE,OMIT       ⟨∎ (ctx: تفعلون) | كلا⟩ ان [-كتاب] الابرار لفي ⟨نعيم⟩  (part 1-5 of 5)
   83:7    FORK_AFTER,SUBST       ⟨∎ (ctx: العالمين)⟩ كلا ان كتاب [الفجار <- الابرار] لفي ⟨سجين | نعيم⟩
   83:18   FORK_AFTER             ⟨∎ (ctx: تكذبون)⟩ كلا ان كتاب الابرار لفي ⟨عليين | نعيم⟩
   83:22   FORK_BEFORE,OMIT       ⟨∎ (ctx: المقربون) | كلا⟩ ان [-كتاب] الابرار لفي ⟨نعيم⟩  (part 1-5 of 5)
#1321 NEAR n=7 conf=75  consensus: ان الذين ءامنوا وعملوا الصالحات لهم اجر غير ممنون
   majority form x6 of 7
   continued by sub-families #2249
   84:25   FORK_BEFORE            ⟨الا | ان⟩ الذين ءامنوا وعملوا الصالحات لهم اجر غير ممنون ⟨∎⟩  (part 1-9 of 9)
   85:11   FORK_AFTER             ⟨∎ (ctx: الحريق)⟩ ان الذين ءامنوا وعملوا الصالحات لهم ⟨جنات تجري من | اجر غير ممنون⟩  (part 0-6 of 9)
   95:6    FORK_BEFORE,LETTER     ⟨الا | ان⟩ الذين ءامنوا وعملوا الصالحات [فلهم <- لهم] اجر غير ممنون ⟨∎ (ctx: فما)⟩  (part 1-9 of 9)
#3655 FORK n=2 conf=69  consensus: لقد خلقنا الانسان في
   90:4    =                      لقد خلقنا الانسان في ⟨كبد⟩
   95:4    FORK_AFTER             لقد خلقنا الانسان في ⟨احسن تقويم | كبد⟩
#1320 NEAR n=10 conf=66  consensus: الله يدخل الذين ءامنوا وعملوا الصالحات جنات
   majority form x8 of 10
   continued by sub-families #2249
   84:25   FORK_AFTER,FORK_BEFORE ⟨الا | الله يدخل⟩ الذين ءامنوا وعملوا الصالحات ⟨لهم اجر غير | جنات⟩  (part 2-6 of 7)
   85:11   ADD,FORK_BEFORE        ⟨ان | الله يدخل⟩ الذين ءامنوا وعملوا الصالحات [+لهم] جنات ⟨تجري من تحتها⟩  (part 2-7 of 7)
   95:6    FORK_AFTER,FORK_BEFORE ⟨الا | الله يدخل⟩ الذين ءامنوا وعملوا الصالحات ⟨فلهم اجر غير | جنات⟩  (part 2-6 of 7)
#3662 FORK n=2 conf=65  consensus: كلا سوف تعلمون
   102:3   FORK_BEFORE            ⟨∎ (ctx: المقابر) | ثم⟩ كلا سوف تعلمون
   102:4   =                      ⟨ثم⟩ كلا سوف تعلمون
#3633 NEAR n=3 conf=64  consensus: وما ادرياك ما يوم الدين
   majority form x2 of 3
   82:17   =                      وما ادرياك ما يوم الدين ⟨∎ (ctx: ثم)⟩
   82:18   SUBST                  [ثم ما <- وما] ادرياك ما يوم الدين ⟨∎ (ctx: يوم)⟩
#2911 NEAR n=6 conf=63  consensus: وهل اتياك حديث موسي
   majority form x4 of 6
   79:15   LETTER                 [هل <- وهل] اتياك حديث موسي ⟨∎ (ctx: اذ)⟩
   85:17   FORK_AFTER,LETTER      [هل <- وهل] اتياك حديث ⟨الجنود | موسي⟩  (part 0-3 of 4)
   88:1    FORK_AFTER,LETTER      [هل <- وهل] اتياك حديث ⟨الغاشيه | موسي⟩  (part 0-3 of 4)
#3609 NEAR n=3 conf=62  consensus: ولا يحض علي طعام المسكين
   majority form x2 of 3
   89:18   SUBST                  ولا [تحاضون <- يحض] علي طعام المسكين
   107:3   =                      ولا يحض علي طعام المسكين
#3641 FORK n=2 conf=61  consensus: فلينظر الانسان
   80:24   =                      فلينظر الانسان ⟨الي طعامه⟩
   86:5    FORK_AFTER             فلينظر الانسان ⟨مم خلق | الي طعامه⟩
#3644 FORK n=2 conf=61  consensus: ياايها الانسان
   82:6    =                      ياايها الانسان ⟨ما غرك بربك⟩
   84:6    FORK_AFTER             ياايها الانسان ⟨انك كادح الي | ما غرك بربك⟩
#1461 FORK n=3 conf=59  consensus: متاعا لكم ولانعامكم
   79:33   =                      ⟨∎ (ctx: ارسياها)⟩ متاعا لكم ولانعامكم ⟨∎ (ctx: فاذا)⟩
   80:32   =                      ⟨∎ (ctx: وابا)⟩ متاعا لكم ولانعامكم ⟨∎ (ctx: فاذا)⟩
#3639 FORK n=2 conf=58  consensus: يتذكر الانسان
   79:35   =                      ⟨يوم⟩ يتذكر الانسان ⟨ما سعي⟩
   89:23   FORK_AFTER,FORK_BEFORE ⟨بجهنم يومءذ | يوم⟩ يتذكر الانسان ⟨واني له الذكري | ما سعي⟩
#3637 FORK n=2 conf=56  consensus: كلا سيعلمون
   78:4    FORK_BEFORE            ⟨∎ (ctx: مختلفون) | ثم⟩ كلا سيعلمون
   78:5    =                      ⟨ثم⟩ كلا سيعلمون
#3650 FORK n=2 conf=56  consensus: اهله مسرورا
   84:9    =                      ⟨وينقلب الي⟩ اهله مسرورا
   84:13   FORK_BEFORE            ⟨كان في | وينقلب الي⟩ اهله مسرورا
#3654 FORK n=2 conf=56  consensus: بهاذا البلد
   90:1    =                      ⟨لا اقسم⟩ بهاذا البلد
   90:2    FORK_BEFORE            ⟨وانت حل | لا اقسم⟩ بهاذا البلد
#259 NEAR n=8 conf=54  consensus: الذين كفروا من اهل الكتاب من
   majority form x6 of 8
   98:1    FORK_AFTER,FORK_BEFORE ⟨لم يكن | ما يود⟩ الذين كفروا من اهل الكتاب ⟨والمشركين منفكين حتي | من⟩  (part 0-5 of 6)
   98:6    FORK_AFTER,FORK_BEFORE ⟨ان | ما يود⟩ الذين كفروا من اهل الكتاب ⟨والمشركين في نار | من⟩  (part 0-5 of 6)
#3652 FORK n=2 conf=54  consensus: الم تر كيف فعل ربك
   89:6    =                      الم تر كيف فعل ربك ⟨بعاد⟩
   105:1   FORK_AFTER             الم تر كيف فعل ربك ⟨باصحاب الفيل | بعاد⟩
#3182 FORK n=5 conf=53  consensus: الا الذين ءامنوا وعملوا الصالحات
   84:25   =                      ⟨∎ (ctx: اليم)⟩ الا الذين ءامنوا وعملوا الصالحات ⟨لهم اجر غير⟩
   95:6    =                      ⟨∎ (ctx: سافلين)⟩ الا الذين ءامنوا وعملوا الصالحات ⟨فلهم اجر غير⟩
   103:3   FORK_AFTER             ⟨∎ (ctx: خسر)⟩ الا الذين ءامنوا وعملوا الصالحات ⟨وتواصوا بالحق وتواصوا | لهم اجر غير⟩
#2426 FORK n=3 conf=52  consensus: سوف تعلمون
   102:3   =                      ⟨كلا⟩ سوف تعلمون ⟨∎ (ctx: ثم)⟩
   102:4   =                      ⟨ثم كلا⟩ سوف تعلمون ⟨∎ (ctx: كلا)⟩
#3659 FORK n=3 conf=52  consensus: ليله القدر
   97:1    =                      ⟨انزلناه في⟩ ليله القدر ⟨∎ (ctx: وما)⟩
   97:2    FORK_BEFORE            ⟨ادرياك ما | انزلناه في⟩ ليله القدر ⟨∎ (ctx: ليله)⟩
   97:3    FORK_AFTER,FORK_BEFORE ⟨∎ (ctx: القدر) | انزلناه في⟩ ليله القدر ⟨خير من الف | ∎⟩
#3642 FORK n=2 conf=50  consensus: واذا البحار
   81:6    =                      واذا البحار ⟨سجرت⟩
   82:3    FORK_AFTER             واذا البحار ⟨فجرت | سجرت⟩
#3646 FORK n=2 conf=46  consensus: الفجار لفي
   82:14   =                      ⟨وان⟩ الفجار لفي ⟨جحيم⟩
   83:7    FORK_AFTER,FORK_BEFORE ⟨ان كتاب | وان⟩ الفجار لفي ⟨سجين | جحيم⟩
#3536 FORK n=3 conf=45  consensus: والسماء ذات
   85:1    FORK_AFTER             والسماء ذات ⟨البروج | الحبك⟩
   86:11   FORK_AFTER             والسماء ذات ⟨الرجع | الحبك⟩
#3653 FORK n=2 conf=43  consensus: اذا ما ابتلياه
   89:15   =                      ⟨فاما الانسان⟩ اذا ما ابتلياه ⟨ربه فاكرمه ونعمه⟩
   89:16   FORK_AFTER,FORK_BEFORE ⟨واما | فاما الانسان⟩ اذا ما ابتلياه ⟨فقدر عليه رزقه | ربه فاكرمه ونعمه⟩
#3661 FORK n=2 conf=43  consensus: ما القارعه
   101:2   FORK_BEFORE            ⟨∎ (ctx: القارعه) | وما ادرياك⟩ ما القارعه
   101:3   =                      ⟨وما ادرياك⟩ ما القارعه
#3638 FORK n=2 conf=42  consensus: فاذا جاءت
   79:34   =                      فاذا جاءت ⟨الطامه الكبري⟩
   80:33   FORK_AFTER             فاذا جاءت ⟨الصاخه | الطامه الكبري⟩
#3656 FORK n=2 conf=38  consensus: والنهار اذا
   91:3    =                      والنهار اذا ⟨جلياها⟩
   92:2    FORK_AFTER             والنهار اذا ⟨تجلي | جلياها⟩
```
