# Low vision, older adults, and the readability of Arabic Quran text on phones

Evidence labels used below:
- **[Standard]**: normative standard (WCAG 2.2 success criteria).
- **[Platform]**: Apple or Google platform guideline (not law, but App Review and design norm).
- **[Research]**: peer-reviewed or academic study.
- **[Practitioner]**: typographer, font vendor, or engineering documentation.
- **[User feedback]**: feature boards, app store listings, reviews.
- **[Opinion]**: blogs, tutoring sites, consumer health articles.

Unit note: WCAG "pt" is a typographic point (1 pt = 0.353 mm). iOS "pt" and Android "dp/sp" are logical units, about 0.16 mm on a phone. A study that reports "18 pt" on a phone does not mean 18 iOS pt. Where possible, compare by visual angle (see the older-adults section).

---

## 1. Standards and platform rules: WCAG 2.2, Apple, Android (contrast, resize, reflow, spacing, targets)

### Takeaway
The hard rules are as follows. Text contrast must be at least 4.5:1 (AA) and should be 7:1 (AAA) for long reading. Text must resize to 200% with no loss of content, and Apple asks for at least 200%; iOS Body reaches about 312% at AX5. Content must reflow at 320 CSS px. Gestures need single-pointer alternatives. Touch targets: 44×44 pt on iOS, 48×48 dp on Android, and 24×24 CSS px is the WCAG AA floor. No standard defines a "large text" size or a text-spacing value for Arabic. WCAG gives CJK equivalents only, and its text-spacing criterion exempts scripts that do not use a property. This matters for Arabic letter-spacing.

### Cited Findings

**WCAG 2.2 contrast [Standard]**
- 1.4.3 Contrast (Minimum), AA: text needs "a contrast ratio of at least 4.5:1". Large-scale text needs at least 3:1. — [WCAG 2.2](https://www.w3.org/TR/WCAG22/)
- 1.4.6 Contrast (Enhanced), AAA: text needs "at least 7:1". Large-scale text needs at least 4.5:1. — [WCAG 2.2](https://www.w3.org/TR/WCAG22/)
- "Large scale" is defined as "at least 18 point or 14 point bold", or the equivalent size for CJK fonts. A note says that for many mainstream fonts, 14 pt and 18 pt are roughly 1.2 em and 1.5 em. Another note says the 18/14 pt values come from standard large-print sizes for Roman text. **No equivalent is given for Arabic.** — [WCAG 2.2 glossary](https://www.w3.org/TR/WCAG22/)
- 1.4.11 Non-text Contrast, AA: UI components and graphical objects need at least 3:1 against adjacent colors. This applies to icons, focus rings, ayah markers used as controls, and progress bars. — [WCAG 2.2](https://www.w3.org/TR/WCAG22/)

**WCAG 2.2 resize, reflow, spacing [Standard]**
- 1.4.4 Resize Text, AA: text "can be resized without assistive technology up to 200 percent without loss of content or functionality". — [WCAG 2.2](https://www.w3.org/TR/WCAG22/)
- 1.4.10 Reflow, AA: no two-dimensional scrolling for vertically scrolling content "at a width equivalent to 320 CSS pixels". Horizontally scrolling content has a 256 CSS px height counterpart. Content "which require[s] two-dimensional layout for usage or meaning" is exempt. — [WCAG 2.2](https://www.w3.org/TR/WCAG22/)
- 1.4.12 Text Spacing, AA: no loss of content when the user sets line height to at least 1.5× the font size, paragraph spacing to at least 2×, letter spacing to at least 0.12×, and word spacing to at least 0.16×. **Exception:** "Human languages and scripts that do not make use of one or more of these text style properties" can conform using only the properties that exist for them. — [Understanding 1.4.12](https://www.w3.org/WAI/WCAG22/Understanding/text-spacing.html)
- 1.4.8 Visual Presentation, AAA: a mechanism must be available for the following. Width is no more than 80 characters (40 for CJK). "Line spacing (leading) is at least space-and-a-half within paragraphs". Paragraph spacing is at least 1.5× the line spacing. Text is not justified (aligned to both the left and right margins). The user can select foreground and background colors. Text resizes to 200% without horizontal scrolling. — [WCAG 2.2](https://www.w3.org/TR/WCAG22/)
- 1.3.4 Orientation, AA: content must "not restrict its view and operation to a single display orientation" unless the orientation is essential. — [WCAG 2.2](https://www.w3.org/TR/WCAG22/)

**WCAG 2.2 pointer and target rules [Standard]**
- 2.5.1 Pointer Gestures, A: all functionality that uses multipoint or path-based gestures must be operable with a single pointer. Pinch-zoom on a mushaf page therefore needs a one-finger or button alternative. — [WCAG 2.2](https://www.w3.org/TR/WCAG22/)
- 2.5.7 Dragging Movements, AA: anything done by dragging must be achievable "by a single pointer without dragging", unless dragging is essential. — [WCAG 2.2](https://www.w3.org/TR/WCAG22/)
- 2.5.8 Target Size (Minimum), AA: targets must be at least 24×24 CSS px. Exceptions: spacing (a 24 px circle around each undersized target must not intersect another), an equivalent control, inline targets, user-agent controls, and essential presentation. — [WCAG 2.2](https://www.w3.org/TR/WCAG22/)
- 2.5.5 Target Size (Enhanced), AAA: at least 44×44 CSS px, with similar exceptions. — [WCAG 2.2](https://www.w3.org/TR/WCAG22/)

**Apple HIG [Platform]**
- Control size on iOS/iPadOS: default 44×44 pt, minimum 28×28 pt. watchOS: 44 default, 28 minimum. visionOS: 60 default. — [Apple HIG Accessibility](https://developer.apple.com/design/human-interface-guidelines/accessibility)
- Spacing between controls: "add about 12 points of padding around elements that include a bezel". For elements without a bezel, "about 24 points of padding works well around the element's visible edges". — [Apple HIG Accessibility](https://developer.apple.com/design/human-interface-guidelines/accessibility)
- Text size on iOS/iPadOS: default 17 pt, minimum 11 pt. visionOS: 17 / 12. watchOS: 16 / 12. — [Apple HIG Accessibility](https://developer.apple.com/design/human-interface-guidelines/accessibility); [Apple HIG Typography](https://developer.apple.com/design/human-interface-guidelines/typography)
- Enlargement: "Ideally, give people the option to enlarge text by at least 200 percent (or 140 percent in watchOS apps)", either through Dynamic Type or custom UI. — [Apple HIG Accessibility](https://developer.apple.com/design/human-interface-guidelines/accessibility)
- Apple's contrast table: text up to 17 pt needs 4.5:1; text of 18 pt or more needs 3:1; bold text needs 3:1. If the default colors fall short, the app must provide a higher-contrast scheme when Increase Contrast is on. Check contrast "in both light and dark appearances". — [Apple HIG Accessibility](https://developer.apple.com/design/human-interface-guidelines/accessibility)
- Dynamic Type sizes in pt (size/leading). Body: xSmall 14/19, Large (default) 17/22, xxxLarge 23/29, AX1 28/34, AX3 40/48, AX5 53/62. Headline matches Body, but Semibold. Footnote: 13/18 default, 44/52 at AX5. Caption 2: 11/13 default, 40/48 at AX5. Large Title: 34/41 default, 60/70 at AX5. Title 1: 28/34 default, 58/68 at AX5. — [Apple HIG Typography](https://developer.apple.com/design/human-interface-guidelines/typography)
- Weights: "In general, avoid light font weights." Use Regular, Medium, Semibold, or Bold. With a thin custom font, "aim for larger than the recommended sizes". System fonts respond to Bold Text; "If you use a custom font, make sure it implements the same behaviors." — [Apple HIG Typography](https://developer.apple.com/design/human-interface-guidelines/typography)
- Gestures: use the simplest gesture and avoid custom multi-finger gestures. "if you use a swipe gesture to dismiss a view, also make a button available". — [Apple HIG Accessibility](https://developer.apple.com/design/human-interface-guidelines/accessibility)
- Reduce Motion: reduce automatic and repetitive animations, including zooming and scaling. Replace x/y/z transitions with fades. — [Apple HIG Accessibility](https://developer.apple.com/design/human-interface-guidelines/accessibility)

**Android [Platform]**
- Touch target: "at least 48dp×48dp. Larger is even better." Compose Material components enforce this minimum, but custom elements must set it themselves. — [Android: Make apps more accessible](https://developer.android.com/guide/topics/ui/accessibility/apps)
- Contrast: 4.5:1 for text smaller than 18sp, or bold and smaller than 14sp. 3:1 for all other text. — [Android: Make apps more accessible](https://developer.android.com/guide/topics/ui/accessibility/apps)
- Android 14: "the system supports font scaling up to 200%". A nonlinear curve means "large text doesn't scale at the same rate as smaller text". Developers should still "perform UI testing with the maximum font size enabled (200%)". — [Android 14 features](https://developer.android.com/about/versions/14/features)
- Android 14 also says: do not use sp for padding, because "4sp + 20sp might not equal 24sp". Define `lineHeight` in sp, or "it doesn't scale and looks cramped". Do not compute sizes from `fontScale` or `scaledDensity`; use `TypedValue.applyDimension()` and `deriveDimension()`. — [Android 14 features](https://developer.android.com/about/versions/14/features)
- Flutter enabled nonlinear scaling after v3.14 and recommends `TextScaler` over `textScaleFactor`. This is relevant to KMP and Compose Multiplatform text scaling on Android. — [Flutter migration guide](https://docs.flutter.dev/release/breaking-changes/android-14-nonlinear-text-scaling-migration)

### Inferences
- iOS Body text goes from 17 pt to 53 pt at AX5, about 3.1×. Footnote and Caption grow even more (Caption 2 goes from 11 to 40, about 3.6×), while titles grow less (Large Title goes from 34 to 60, about 1.8×). Apple's Dynamic Type is therefore compressive like Android 14's curve: small text grows most. A Quran text style tied to Dynamic Type should follow a similar curve rather than a linear multiplier, or the largest settings will produce one or two words per line.
- Apple's leading ratio falls at large sizes: Body is 22/17 = 1.29× at default and 62/53 = 1.17× at AX5. That is fine for Latin, but it would clip or collide with fully vowelled Arabic. Quranic text needs its own line height (see section 4), not the system text-style leading.
- WCAG's 1.4.12 exception and the W3C Arabic layout note (section 4) support not applying letter-spacing to Arabic. Testing for 1.4.12 should apply line height, paragraph spacing, and word spacing only.
- AAA 1.4.8 asks that text not be justified, at least as an option. Mushaf text is traditionally fully justified. A reflowable reading mode can satisfy this by offering start-aligned (ragged) text, while the fixed mushaf page could plausibly fall under "essential" presentation. This is our reading of the criterion, not W3C guidance.
- The 1.4.10 exemption for "two-dimensional layout for usage or meaning" plausibly covers a fixed mushaf page, where page position carries meaning for memorization. A reflowable mode is still needed to meet the spirit of 1.4.4 and 1.4.10 for low-vision users. This is also an interpretation.
- In practice, Quran text in tajweed colors is text, so 1.4.3 and 1.4.6 apply to each tajweed color against the page background. At large sizes, the AA floor is 3:1 and the AAA floor is 4.5:1.

### Gaps
- Apple's HIG text on Bold Text, Larger Accessibility Sizes, and Reduce Transparency was not fully retrieved. The fetched page was truncated, and only the general rule "custom fonts must implement the same behaviors" was captured.
- I did not find an official source for Android's maximum font scale before Android 14. It is often reported as 130% on Pixel, but this is unverified. I also did not find the exact list of Android 14 scale steps.
- No standard defines an Arabic equivalent of the WCAG "large text" threshold.

---

## 2. Research on older adults using smartphones (font size, targets, labels, gestures, choices)

### Takeaway
Older adults read more slowly, make more errors, and struggle with small, light-colored text and small targets. Studies converge on reading text at about 14–18 "pt" equivalent on tablets and phones, with interactive labels larger still (22 pt buttons in one study). Bigger is not always better: reading speed falls again at very large sizes. Unlabeled icons and hidden gestures are a documented barrier; in one study only about half of novice older adults used the standard gesture for a task unprompted. Tap targets of 14 mm or more (about 88 dp) performed best in one research line, well above the 48 dp and 44 pt platform minimums.

### Cited Findings
- **[Research] NN/g (Kane, 2019)** studied 123 participants aged 65+ across three rounds (2001, 2013, 2018–19), in the US, Canada, Australia, Germany, and Japan. The oldest was 89, and the latest round mostly recruited people aged 70+. Between ages 25 and 60, people's ability to use websites "declines by 0.8% per year". "Interface text on mobile apps was often too small and lightly colored for older adults to read comfortably." Small buttons, dropdowns, and links are hard to tap. "Older users make more mistakes than younger users do." For error handling, "simplicity is even more important than usual". The full report has 87 guidelines (paywalled). People in their 40s already need "somewhat larger font sizes". — [NN/g: Usability for Older Adults](https://www.nngroup.com/articles/usability-for-senior-citizens/)
- **[Standard-adjacent] W3C WAI** lists age-related changes that affect use. Vision: "reduced contrast sensitivity, color perception, and near-focus". Dexterity: reduced "dexterity and fine motor control". Cognition: "reduced short-term memory, difficulty concentrating, and being easily distracted". — [W3C WAI: Older Users](https://www.w3.org/WAI/older-users/)
- **[Research] Systematic review, Frontiers in Psychology 2022** ("How to design font size for older adults: a systematic literature review with a mobile device"; 12 studies, older samples aged about 55–89, average near 70):
  - Chatrangsan & Petrie (2019, W4A), ages 62–84: tested 14, 16, and 18 pt and suggested 18 pt. The review's text on this result is garbled. — [PMC9376262](https://pmc.ncbi.nlm.nih.gov/articles/PMC9376262/)
  - Yeh (2015), ages 65+: 14 pt (42 arcmin) for reading on a 9.7-inch tablet at 40 cm. Older adults found 14 pt challenging in rapid text-message reading, with 39.87% correct versus 87.74% for younger adults at 0.4 s exposure. — [PMC9376262](https://pmc.ncbi.nlm.nih.gov/articles/PMC9376262/)
  - Yeh (2020): 22 pt (66 arcmin) at 40 cm; "a top positioned button with a font size of 22 points optimized the performance of older participants". — [PMC9376262](https://pmc.ncbi.nlm.nih.gov/articles/PMC9376262/)
  - Lege et al. (2013), ages 60–89: 18 pt recommended for Japanese e-book reading (tested 8, 10.5, and 18 pt). — [PMC9376262](https://pmc.ncbi.nlm.nih.gov/articles/PMC9376262/)
  - Hou et al. (2020), Chinese text on an iPhone 6, ages 57–79: preferred sizes differed by task. Information search: 14 px (10.5 pt). Intensive reading: 17 px (13 pt). News, novels, and manuals: 17–20 px. Larger sizes were rated unsatisfactory. The review's px and pt figures do not fully reconcile. — [PMC9376262](https://pmc.ncbi.nlm.nih.gov/articles/PMC9376262/)
  - Legge & Bigelow (2011), as cited: reading speed falls sharply below a critical print size of about 0.15–0.3° (9–18 arcmin), and falls less sharply above about 1–3°. "Bigger may not always mean better font sizes for older adults." Conversion at 40 cm: visual angle (°) ≈ 0.05 × pt. — [PMC9376262](https://pmc.ncbi.nlm.nih.gov/articles/PMC9376262/)
  - Spacing: Hou et al. found that older adults preferred 0.5–1.0 pt extra spacing. The review mentions upper bounds for comfort of about +0.7 pt word spacing and 1.2× line spacing, but the attribution is ambiguous. Wang et al. (2009) found that more inter-character and inter-line spacing improved performance. — [PMC9376262](https://pmc.ncbi.nlm.nih.gov/articles/PMC9376262/)
  - Fujikake et al. (2007): higher-contrast displays gave higher readability, and readability fell significantly as characters got smaller. Ko et al. (2014): glare did not significantly change readability but changed viewing distance. — [PMC9376262](https://pmc.ncbi.nlm.nih.gov/articles/PMC9376262/)
- **[Research] Leitão & Silva (2012, PLoP)** tested touch target size and spacing for tap and swipe with 40 older adults from daycare centers. The result was two design patterns; the numeric values sit in the PDF, which I could not parse. — [MURAL 6045](https://mural.maynoothuniversity.ie/6045)
- **[Research] Silva, Leitão & Kerwin (2017)**, as summarized in search results (full text not read): performance was best with targets "larger than 14mm for tap gestures and larger than 17.5mm for swipe gestures". Spacing between adjacent targets had no significant effect. — [da Silva et al. 2017, MURAL](https://mural.maynoothuniversity.ie/11919/1/daSilva_Investigating_EPCGI_2017.pdf)
- **[Research] Leitão & Silva (2013, HCI'13 Mobile Accessibility workshop)**, on gesture discoverability for novice older adults: only 52% of participants would use the standard gesture for a common task. The authors then tested whether gestures could be taught. — [MURAL 6032](https://mural.maynoothuniversity.ie/6032)
- **[Research] Leung et al. (2011, UBC):** older adults had more trouble with existing mobile icons. Interpretability improved when icons were semantically closer to their function and **when icons were labelled**. — [Leung et al. 2011](https://www.cs.ubc.ca/labs/edapt/papers/leung2011.pdf)
- **[Research]** A study of the LINE app argues that implicit cues, such as unlabeled icons or gestures, hinder usability when not paired with explicit signifiers. — [ScholarSpace, Univ. of Hawaii](https://scholarspace.manoa.hawaii.edu/server/api/core/bitstreams/1b269ca2-1747-4548-b2e0-06e5640b03fa/content)

### Inferences
- **Converting study sizes to phone units.** At 40 cm, 0.05° per typographic pt means 14 pt ≈ 0.7° and 18 pt ≈ 0.9° for the em. On a 326 ppi @2x iPhone, one iOS pt is 1/163 inch ≈ 0.156 mm; on 460 ppi @3x devices it is about 0.166 mm. So 17 iOS pt ≈ 2.7–2.8 mm ≈ 7.5–8 typographic pt, or about 0.4° at 40 cm. These are my own geometric calculations. The study recommendations of 14–18 "pt", if they mean typographic points at 40 cm, correspond to roughly 30–40 iOS pt or dp. If they mean device software points, they correspond to 14–18 pt. The review does not settle which. A safe reading is that older users need at least the iOS xxxLarge to AX1 range (23–28 pt body) for comfortable reading.
- **Targets.** 14 mm ≈ 88 dp, or about 85–90 iOS pt (calculated at 0.159 mm/dp). Platform minimums of 48 dp ≈ 7.6 mm and 44 pt ≈ 7 mm are floors, not targets, for an older audience. Primary actions (play/pause, next/previous page, "mark as done") could use 56–64 dp, with the most frequent actions larger.
- **Labels and gestures.** Pair every icon with a visible text label. Never make swipe, long-press, or pinch the only path to a function; also offer a visible button (Apple HIG and WCAG 2.5.1). Teach any remaining gestures with a one-time coach mark.
- **Fewer choices.** NN/g's stress on simplicity for error handling, together with the WAI note on short-term memory and distraction, supports progressive disclosure: put basic reading settings (size, theme, mushaf or flowing) up front and advanced ones behind "More". This is an inference, not a measured result.

### Gaps
- I found no AARP publication with numeric font or target guidance. NN/g's numbers (success rates, time on task, recommended font sizes) are in a paywalled report that was not accessed.
- The exact numbers in Leitão & Silva 2012 could not be read, because the PDF could not be parsed here. Jin et al.'s often-cited 19.05 mm tap target for older adults appeared only as a secondary citation in search results and was not verified.
- I found no direct study of the "fewer choices" claim, such as menu breadth for older adults on mobile.
- No CHI or ASSETS paper was located specifically on Quran or religious-reading apps for older adults.

---

## 3. Layout at accessibility text sizes (stacking, no truncation)

### Takeaway
Platform guidance is explicit. Minimize truncation as text grows. Show as much text at the largest accessibility size as at the largest standard size. Reduce columns, stack text above secondary items, and keep the information hierarchy. Never hard-code heights or sp-based padding on Android, and test at the maximum (200% on Android 14, AX5 on iOS).

### Cited Findings
- **[Platform]** "Keep text truncation to a minimum as font size increases." "Aim to display as much useful text at the largest accessibility font size as you do at the largest standard font size. Avoid truncating text in scrollable regions unless people can open a separate view to read the rest of the content." — [Apple HIG Typography](https://developer.apple.com/design/human-interface-guidelines/typography)
- **[Platform]** "Consider adjusting your layout at large font sizes." "Reduce the number of columns when the font size increases." "Consider using a stacked layout where text appears above secondary items." "Maintain a consistent information hierarchy regardless of the current font size." — [Apple HIG Typography](https://developer.apple.com/design/human-interface-guidelines/typography)
- **[Platform]** On leading: "more space between lines (loose leading) can make it easier for people to keep their place while moving from one line to the next" in long passages. "If you need to display three or more lines of text, avoid tight leading even in areas where height is limited." — [Apple HIG Typography](https://developer.apple.com/design/human-interface-guidelines/typography)
- **[Platform]** Android: use sp for text and line height, do not use sp for padding, and test at 200%. Nonlinear scaling exists to mitigate "text being cut off". — [Android 14 features](https://developer.android.com/about/versions/14/features)
- **[Standard]** WCAG 1.4.10 forbids two-dimensional scrolling at 320 CSS px width, and 1.4.4 forbids loss of content at 200%. — [WCAG 2.2](https://www.w3.org/TR/WCAG22/)

### Inferences
- Rows like "Surah name | juz | progress | button" should switch from horizontal to vertical stacks above a size threshold, such as iOS AX1 or Android fontScale ≥ 1.5. Buttons should go full-width under the text.
- Tab bars and bottom navigation labels should wrap or move to an icon-plus-label list rather than ellipsize. iOS's large-content viewer (long-press on a tab bar item) is a fallback, not a substitute.
- The Quran text in flowing mode should have its own size control in addition to following the system setting. Many users want a very large Quran text and normal-sized UI chrome; see the separate-font-controls request in section 6.

### Gaps
- I found no quantitative study of truncation or stacking thresholds with older adults. The guidance is platform design rules, not research.

---

## 4. Arabic readability on screens: size, diacritics (tashkeel), line height, justification

### Takeaway
At the same nominal size, Arabic looks smaller than Latin; practitioners compensate by about 1.3× (for example, 13 pt Arabic next to 10 pt Latin). The few screen studies, mostly unvowelled text or children, find errors climb at small sizes (up to 45.9% at size 10), and they recommend 16–18 pt for on-screen Arabic. Full diacritization adds a measurable but small reading cost attributed to visual crowding. That argues for more size and vertical space for fully vowelled Quranic text. For simulated low vision, intermediate line spacing (about 2.0–2.5 "lines" in word-processor terms) gave the best Arabic reading rates, while tighter and looser spacing were worse. Arabic must not be letter-spaced. Justification should use kashida or tatweel or alternate glyph widths, not wide inter-word gaps.

### Cited Findings

**Size and legibility [Research]**
- **Abubaker & Lu (2012)**, screen reading by Arabic-speaking children aged 9–12. Fonts: Arabic Traditional and Simplified Arabic. Sizes: 10, 14, 16, 18. Size 10 produced the most errors, up to 45.9%. Sizes 14 and 16 were judged readable, and **18 was recommended for online reading**. Font type did not significantly influence reading. — [Univ. of Huddersfield repository](https://eprints.hud.ac.uk/id/eprint/16427/); [ResearchGate record](https://www.researchgate.net/publication/241779072_The_Optimum_Font_Size_and_Type_for_Students_Aged_9-12_Reading_Arabic_Characters_on_Screen_A_Case_Study)
- **PDA study (2012):** 13-point Simplified Arabic was better than other font and size combinations for reading comprehension and discomfort. — [ResearchGate: Legibility and readability of Arabic fonts on PDAs](https://www.researchgate.net/publication/309747273_Legibility_and_readability_of_Arabic_fonts_on_Personal_Digital_Assistants_PDAs)
- A review of Arabic website usability notes conflicting evidence on whether Arabic font type affects reading speed. It argues that Arabic vowel and diacritical marks are a reason to need larger sizes. — [Towards Usability Guidelines for Arabic Websites, arXiv](https://arxiv.org/pdf/2011.02933)
- **Alotaibi (2007), Clin Exp Optom 90(3):203–6:** 100 normally sighted volunteers read Arabic sentences with and without simulated cataract, in Times New Roman and Courier at N8, N10, and N12. Performance improved as print size grew, and N12 Times New Roman was best for both conditions. — [SDL index record](https://sindex.sdl.edu.sa/esploro/outputs/journalArticle/The-effect-of-font-size-and/9950064208331)

**Line spacing [Research]**
- **Alotaibi (2017), Global Journal of Health Science 9(8):** 225 normally sighted young adults (mean age 23.7) read Arabic with and without simulated cataract (acuity reduced to 20/60) at 25 cm. Font: Times New Roman N12, black on white. Six line spacings were tested: single, 1.5, 2.0, 2.5, 3.0, 4.0, which the paper equates to 0.5, 0.8, 1.1, 1.4, 1.7, and 2.0 cm. Line spacing had **no significant effect for normal vision**, but a significant effect under simulated impairment (p<0.0001). **Intermediate spacings (2.0 and 2.5) gave the best rates**, and smaller or larger spacing slowed reading (p<0.001). The paper states an optimum of "0.8 to 1.1 cm". By the paper's own mapping, that is 1.5–2.0 spacing, an internal inconsistency with "2.0 and 2.5". — [IDEAS/RePEc abstract](https://ideas.repec.org/a/ibn/gjhsjl/v9y2017i8p84.html)

**Diacritics [Research]**
- **Hermena, Drieghe, Hellmuth & Liversedge (2015), JEP: Human Perception and Performance**, eye tracking. Without disambiguating diacritics, readers defaulted to the active-verb parse and showed garden-path effects. With **full diacritization**, readers "incurred only a small cost, likely due to increased visual crowding", and "did not extensively process the (mostly superfluous) diacritics". — [White Rose eprint](https://eprints.whiterose.ac.uk/99470/)
- **Hermena, Liversedge & Drieghe (2016):** diacritics are processed parafoveally, and their presence induced an expectation of the subordinate (less common) meaning of homographs. — [Northumbria research portal](https://researchportal.northumbria.ac.uk/en/publications/parafoveal-processing-of-arabic-diacritical-marks/)
- **Hermena et al. (2021), PLoS ONE:** three experiments on whether disambiguating diacritics change word frequency, length, and predictability effects in Arabic reading. — [DOAJ record](https://doaj.org/article/ae5aa097184b4873b705f14ccf06300d)

**Why Arabic needs more size and vertical space [Practitioner]**
- "Arabic ascenders and descenders extend much further than those of the Latin script." — [W3C Arabic & Persian Layout Requirements (alreq)](https://www.w3.org/TR/alreq/)
- Material Design groups Arabic with the "tall" scripts (also Hindi, Thai, Vietnamese) that need extra line height. This comes from the search summary; the page itself did not render for direct quotation. — [Material Design: Language support](https://m2.material.io/design/typography/language-support.html)
- Most Arabic fonts are "designed smaller compared to Latin". Firefox's fix was a larger default size for Arabic and Persian, keyed to the language attribute. — [Mozilla bug 1351813](https://bugzilla.mozilla.org/show_bug.cgi?id=1351813)
- An Arabic font must fit its long extenders into the body size, so the core letter bodies come out smaller than Latin x-height at the same point size. — [Alex Strick: Why are Arabic fonts so small?](https://alexstrick.com/personal/2017-03-12-why-are-arabic-fonts-so-small.html)
- A typesetter's working practice: main text in 10 pt Minion with Scheherazade Arabic at 13 pt, a 1.3× ratio. — [XeTeX mailing list](https://tug.org/pipermail/xetex/2009-August/013797.html)
- Edo Smitshuijzen: the zone that "determines its readability foremost" lies between the Latin x-height and the Arabic loop height. Matching these heights is the basis for size parity between scripts. — [Smitshuijzen, Multiple Baselines (khtt.net)](https://khtt.net/fa/id/1562)
- Stacked diacritics from one line can overlap the line above in some Arabic fonts when leading is insufficient. — [LibreOffice bug 152358](https://www.libreoffice.org/bugzilla/show_bug.cgi?id=152358)
- Google Fonts: the Win ascent/descent values prevent clipping, the Typo values control line height, and vertical metrics should stay fixed once a family is onboarded. — [Google Fonts guide: vertical metrics](https://googlefonts.github.io/gf-guide/metrics.html)
- Google reviewed its Arabic catalog for diacritic placement issues. — [Google Design: Modernizing Arabic typography](https://design.google/library/modernizing-arabic-typography-type-design/)

**Justification and letter-spacing [Practitioner]**
- Inter-word spacing is the "same mechanism widely used when justifying Latin scripts". It has a minimum width, and used alone it causes "rivers" and uneven color. Kashida, which lengthens joins, is more flexible and affects color less, but "excessive use of kashida or applying very long kashidas results in uneven color". Tatweel is a fixed-width character suited to constrained environments. W3C recommends combining methods. — [W3C alreq §7.2](https://www.w3.org/TR/alreq/)
- "Moving two joined characters closer to or further from each other creates undesirable results." Stretching Arabic does "not correspond to letter-spacing in non-cursive scripts". — [W3C alreq §4.3.7.1, §7.3](https://www.w3.org/TR/alreq/)

### Inferences
- **Size parity rule.** Treat Arabic as needing about 1.25–1.4× the Latin size for equal apparent size. If an app's Latin body is 17 pt, comparable Arabic body text is about 21–24 pt. Fully vowelled Quranic text needs more still because of crowding, so a default Quran size of about 26–30 iOS pt or sp on phones is a reasonable starting point. This combines the 1.3× practice, the 16–18 pt study recommendations, and the crowding finding; it was not tested directly.
- **Line height for vowelled Quranic text.** Baseline-to-baseline distance should be well above WCAG's 1.5× minimum. In Alotaibi (2017), the optimum of 0.8–1.1 cm at N12 (about 4.2 mm em) is roughly 1.9–2.6× the font size, and that was for unvowelled Times New Roman Arabic. For Uthmani text with stacked marks (shadda plus vowel, small high letters, pause marks), roughly 1.9–2.2× the font size is a defensible default in flowing mode. It must be verified per font so that no marks clip or touch the line above.
- **Low vision is where spacing matters.** Alotaibi found no effect of spacing for normal vision but a strong effect under simulated impairment. Defaults tuned on young developers will hide the problem. Test with blur or acuity-reduction goggles, or with older users.
- **Justification at large sizes.** At large sizes a phone line holds only a few Quranic words, so inter-word justification creates huge gaps. In flowing mode, use start-aligned (ragged) text, or kashida-only justification provided by the font's shaping. Never use letter-spacing. Keep the justified look for the fixed mushaf page, where the font and layout were designed for it.
- **Diacritics should not be removed from Quran text**, for religious and orthographic reasons. The crowding cost therefore has to be paid with size and line height, not by simplifying.

### Gaps
- I found **no peer-reviewed study of fully vowelled Quranic (Uthmani) text legibility on phone screens**, and no study testing older Arabic readers on phones. The Arabic screen studies use children (Abubaker & Lu), PDAs, or print with simulated cataract and young adults (Alotaibi).
- I found no empirical comparison of kashida versus inter-word justification for Arabic reading speed or comfort; only typographic guidance (W3C alreq) was found.
- A blog claims that a University of Jordan study found Arabic is read "20% faster at 16 points or larger". No citation was found, so the claim is unverified and excluded. — ([source blog](https://codeguru.ae/blog/fonts-and-readability-best-arabic-script-for-the-web/))
- No standard numeric line-height for Arabic was found from Google Fonts or Material beyond "tall scripts need more".

---

## 5. Uthmani and Quran fonts, and minimum Quranic text sizes on phones

### Takeaway
Two rendering families dominate. The first is the King Fahd Complex (KFGQPC) mushaf glyph fonts, QCF/QPC V1 and V2, with 604 per-page fonts where each glyph is a whole word. These are pixel-faithful to the printed Madani mushaf but fixed in layout. The second is Unicode Uthmani fonts (KFGQPC Uthmanic Hafs, Amiri Quran) that can reflow at any size. Scheherazade New is a simplified Naskh suited to clarity at small sizes, not a Uthmani mushaf look. No standard or study sets a minimum Quranic text size on phones, so it must be derived from the general Arabic and older-adult evidence.

### Cited Findings
- **[Practitioner] KFGQPC Uthmanic Script Hafs** was built by the King Fahd Glorious Qur'an Printing Complex in the Uthmanic script and is Unicode-based. Its designers studied "problems and errors discovered in the common Arabic computer fonts". It handles hamza placement and dropped letters as in Uthmanic mushafs. The Complex says it is free of charge, but the license states that KFGQPC "retains full title and ownership", so check the terms for commercial use. — [KFGQPC Font Introduction](https://fonts.qurancomplex.gov.sa/wp02/en/?p=19); [KFGQPC license text](https://scancode-licensedb.aboutcode.org/kfgqpc-uthmanic-script-hafs.LICENSE)
- **[Practitioner] QCF V2 / QPC V2:** the Quran Foundation docs recommend it for "pixel-perfect Mushaf" rendering. It needs per-page font loading (`code_v2` plus `page_number`), and they recommend a Unicode font for verse-end markers. — [Quran Foundation API docs: font rendering](https://api-docs.quran.foundation/docs/tutorials/fonts/font-rendering/)
- "A total of 604 separate fonts are used—each corresponding to one page of the Madinah Mushaf". In the glyph-based fonts, a character represents a whole word. — [QUL: QPC V2 font](https://qul.tarteel.ai/resources/font/249); [QUL: glyph-based fonts](https://qul.tarteel.ai/docs/glyph-based)
- A community QCF4 package reduces the 604 files of QCF1/QCF2 to 47. — [quran-qcf4 README](https://cdn.jsdelivr.net/npm/quran-qcf4@1.1.0/README.md)
- **[Practitioner] Amiri Quran** (Khaled Hosny): the Quran companion of the Amiri Naskh family. Recent releases align Quranic small letters with current Unicode recommendations and drop characters that had been misused as Quranic symbols. No line-spacing documentation was found. — [Amiri NEWS](https://tug.ctan.org/fonts/amiri/NEWS.md)
- **[Practitioner] Scheherazade New (SIL)** is "designed in a style similar to traditional typefaces such as Monotype Naskh". It is a simplified style "often preferred for clarity, especially in non-Arabic languages", but it "may not be considered appropriate" where more elaborate calligraphy is preferred. It covers nearly all of Unicode Arabic in the BMP, with weights Regular, Medium, SemiBold, and Bold. — [SIL Scheherazade](https://software.sil.org/scheherazade/)
- **[Practitioner] Thomas Milo (DecoType)** built a web Quran that avoids conventional fonts, because with fonts letters can change or disappear between computers. He has argued that Unicode needs "Arabic Inline Characters" for Qur'anic and classical orthography. — [The National: The web and the word of God](https://www.thenationalnews.com/business/technology/the-web-and-the-word-of-god-1.632208); [Unicode L2/14-109](https://www.unicode.org/L2/L2014/14109-inline-chars.pdf)
- **[User feedback]** Tarteel lets users "increase or decrease the font" from its Adaptive mode settings, and offers Tajweed colors in the mushaf. — [Tarteel: Layout options](https://support.tarteel.ai/en/articles/12414375-layout-options)

### Inferences
- **Mushaf mode uses page glyph fonts** (QPC V2 for the 1421 Madani layout, V1 for 1405). Size is set by fitting the page to the screen. Enlarging must be zoom-and-pan, because the line breaks are fixed.
- **Flowing mode uses a Unicode Uthmani font** (KFGQPC Uthmanic Hafs, or Amiri Quran as an OFL alternative), sized by the user. The UI can use a clarity-optimized Naskh or sans font for Arabic labels.
- **Proposed minimums (inference):** Quranic text in flowing mode should never go below about 20 iOS pt or sp, and the default should be about 26–30. The maximum should reach at least 2× the default, and preferably about 3× (matching iOS Body at AX5), with the line-height rule from section 4. Thin or light weights should be avoided (Apple HIG). A heavier weight or Bold Text variant helps low vision, but Uthmani fonts rarely ship bold weights. That is a real constraint to check per font.

### Gaps
- No legibility study compares KFGQPC Uthmanic Hafs, Amiri Quran, Scheherazade New, or Noto Naskh Arabic at small sizes. Nothing was found on Noto Nastaliq for Quran use; Nastaliq is generally not a Quran mushaf style, but no source was retrieved for that.
- Titus Nemeth's writing (e.g., *Arabic Type-Making in the Machine Age*) was not retrieved, so no findings are cited from him.
- No source was found on Bold or heavier Uthmani weights for low vision.
- No published "minimum Quranic font size for phones" from any app vendor, typographer, or religious authority was found.

---

## 6. Mushaf page vs flowing text; how apps implement it; landscape

### Takeaway
People value the fixed 15-line Madani page because verse position on the page (top, middle, or bottom; right or left page) becomes part of memorization. This is widely held among hifz teachers but has no controlled evidence. On phones the full page is too small for many users. Quran.com mobile users have said so publicly and use landscape rotation as the only way to enlarge. The common pattern is two modes: a fixed mushaf page that zooms and rotates, and a reflowable or verse-by-verse mode with free font size. User feedback asks for landscape mushaf reading, pinch-zoom, a two-page spread on tablets, keeping position on rotation, and separate size controls for Arabic and translation.

### Cited Findings

**Why the fixed page [Opinion / practitioner, no controlled studies]**
- The 15-line mushaf is called the traditional choice for page-based hifz, because each page usually ends at an ayah end. One guide says it creates "a reliable grid for your brain to map". Learners remember a verse's position on the page. — [QuranSheikh: Choose the right mushaf for hifdh](https://www.quransheikh.com/choose-the-right-mushaf-for-hifdh/); [QuranSheikh: Whole-page technique](https://www.quransheikh.com/whole-page-quran-memorization-technique/)
- The same guides warn against switching editions, because verse positions shift between layouts. One claim, that changing print or size "destroys" visual memory, is promotional and unsupported. — [QuranSheikh](https://www.quransheikh.com/choose-the-right-mushaf-for-hifdh/)
- An Indonesian journal article argues that a color-blocked mushaf works as a spatial "visual map" for memorizers. It supports spatial memory in general, not plain layout consistency. — [Quranika journal](https://quranika.journal.unida.gontor.ac.id/index.php/quranika/article/download/4/121/412)
- A user asking for a landscape two-page view on tablets says it is important for memorization because huffaz know whether a verse is on the right or left page. — [GTAF feedback: Dual page mode in landscape](https://feedback.gtaf.org/quran/p/dual-page-mode-in-landscape-for-tablets-desktop-foldables)

**How apps implement modes [User feedback / vendor docs]**
- **Tarteel** offers four 15-line mushaf layouts. Madani 1405, 1421, and 1441 each have 604 pages; in the 1441 edition, "Surahs do not start at the end of a page, and lines do not start with ayah markers". IndoPak (Naskh) has 610 pages. Users are told to choose "the edition you recite and memorize from". Font size is adjusted in Adaptive mode. — [Tarteel: Layout options](https://support.tarteel.ai/en/articles/12414375-layout-options)
- **Quran.com (web)** offers Arabic, Translation, and Word-by-Word views and a Verse-by-Verse reading tab. Scripts: Uthmani, IndoPak, Tajweed. Users can "increase or decrease the size of both the Arabic text and translations". — [Quran.com: Build your personalized Quran experience](https://quran.com/explore/build-your-personalized-quran-experience)
- Quran.com "Reading" mode already offers 15- and 16-line IndoPak mushaf options, and a user requests a 13-line one. — [Quran.com feedback: 13-line IndoPak](https://feedback.quran.com/feature-requests/p/13-line-indopak-mushaf)
- **Quran.com mobile app** (feedback post, 15 Apr 2023, 53 votes): the app has no way to zoom or change font size. Rotating to landscape is the only way to enlarge, described as unnatural and uncomfortable. "Many mushaf full page styles" are too small to read on a phone. — [Quran.com feedback: Bring web features to the mobile app](https://feedback.quran.com/mobile-app/p/bring-the-web-interface-and-features-of-qurancom-to-the-mobile-app)
- **Greentech (GTAF) Al Quran:** a user reports that zoom stopped working for Arabic in reading mode after an update, while translation still zoomed. — [GTAF: Unable to zoom in reading mode](https://feedback.gtaf.org/board/p/unable-to-zoom-in-reading-mode). Another request asks for a large-font mushaf for big displays. — [GTAF: Optimized mushaf for big display](https://feedback.gtaf.org/board/p/optimized-mushaf-for-big-display). Users have also asked for independent font-size controls for Arabic, translation, tafsir, and notes, because one slider changed all of them. This is attributed via search summary; the post was not opened. — [GTAF feedback](https://feedback.gtaf.org/quran/p/reporting-two-bugs)
- **Quran Hafs by KFGQPC** (iOS) lets users "interactively zoom pages during portrait and landscape viewing up to 4x". — [App Store: Quran Hafs by KFGQPC](https://apps.apple.com/app/id1616321992)
- Quran Explorer advertises pinch-zoom font sizing with mushaf-matching page numbers. — [App Store: Quran Explorer](https://apps.apple.com/my/app/quran-explorer/id451133186). QuranMem shows one page in portrait and two in landscape. — [App Store: QuranMem](https://apps.apple.com/us/app/quranmem/id421890227). Mus'haf (iPhone) supports both orientations. — [App Store: Mus'haf](https://apps.apple.com/us/app/id328962407)

**Landscape [User feedback]**
- Sadiq (GTAF) users asked for landscape rotation in mushaf view because portrait text is hard to read on small devices, and the team marked it in progress. This is from the search summary; the direct post URL returned 404 when fetched. — [GTAF Sadiq feedback board](https://feedback.gtaf.org/sadiq); [related post](https://feedback.gtaf.org/board/p/sadiq-quran-mushaf-landscape-view)
- Landscape bugs users report: rotating loses the current position or jumps to the top of the page. — [GTAF: iOS loses position on rotation](https://feedback.gtaf.org/quran/p/ios-loses-current-position-when-screen-rotated-from-portrait-to-landscape-or-vic). The UI breaks or zooms out after page changes in landscape. — [GTAF: Issue with landscape mode](https://feedback.gtaf.org/quran/p/issue-with-landscaping-mode)
- **[Standard]** WCAG 1.3.4 forbids locking to one orientation unless that orientation is essential. — [WCAG 2.2](https://www.w3.org/TR/WCAG22/)

### Inferences
- **Two modes are needed for this audience, with clear names and an always-visible switch.**
  - *Mushaf (page)* mode: the fixed 15-line page in the user's edition. Allow zoom up to about 3–4×, with pan. Provide + and − buttons and double-tap as single-pointer alternatives (WCAG 2.5.1). Page-turn buttons should exist in addition to swipe.
  - *Reading (flowing)* mode: reflowable Unicode Uthmani text with an independent Arabic size, line height per section 4, and start-aligned text at large sizes. It should show the mushaf page number and line so the user can still anchor positions.
- **Landscape mushaf:** on a phone, fit the page to the width, let the user scroll vertically within the page, and turn pages with horizontal swipes or buttons. Persist the scroll position and the current ayah across rotation; that is the main bug users report. On tablets and foldables, show two pages (right and left) in landscape to preserve right/left page memory. User demand is clear from the feature boards. Usage share is unknown (see Gaps).
- **Separate size controls** for Arabic, translation, and UI follow from the GTAF requests and from the different needs of Arabic (section 4).
- **Hifz consistency:** keep the same edition and lines in mushaf mode, and never re-paginate it at large sizes. Otherwise the "position memory" users rely on is broken. The flowing mode is the place for large sizes.

### Gaps
- No Reddit threads were retrieved; the searches returned feature boards and app listings instead.
- I found no published usage data on how often users read the mushaf in landscape, and no study of whether page-position memory is measurably better with a fixed layout.
- Ayah and Quran Majeed reading-mode implementations were not verified from their own documentation.
- How the official Quran.com Android app currently behaves in landscape (scroll within page) was not verified.
- I could not estimate glyph size on a fitted 15-line page per device with sources. It should be measured on target devices: line height in pt at fit-width, compared with the 26–30 pt flowing default.

---

## 7. Dark mode, sepia or paper backgrounds, and glare for older eyes

### Takeaway
Controlled studies favor positive polarity (dark text on a light background) for legibility at all ages, including older adults, and older adults show higher cognitive load with dark mode in bright surroundings. Background tints (white, buff or sepia, pale blue) did not change older readers' performance in tablet studies, though sepia or off-white is well liked. Dark mode should be an option rather than the default for long reading. Halation (light text glowing on black, worse with astigmatism) is widely reported, but the sources are mostly consumer articles, and dark-gray backgrounds are the usual mitigation.

### Cited Findings
- **[Research] Piepenbrock, Mayr, Mund & Buchner (2013), Ergonomics:** a visual acuity test and a proofreading task showed a positive polarity advantage for both younger and older adults. The authors had expected it might shrink or reverse with age, and it did not. The effect is attributed to display luminance: brighter displays mean smaller pupils and a sharper retinal image. Dark characters on a light background "are strongly recommended independent of observer's age". — [Ergonomics 2013, doi 10.1080/00140139.2013.790485](https://informahealthcare.com/doi/abs/10.1080/00140139.2013.790485)
- **[Research] "Dark mode vogue" (2023), Ergonomics:** older adults use positive polarity to avoid mental fatigue, while younger adults use negative polarity in dim environments for aesthetic reasons. Negative polarity elicited higher cognitive load for older adults in a bright environment. This is from the search summary; the abstract page could not be fetched. — [PubMed 36533999](https://pubmed.ncbi.nlm.nih.gov/36533999/)
- **[Research] Chatrangsan & Petrie (2019):** older and younger readers in the UK and Thailand read on tablets with five text and background pairs, including sepia on buff. Older readers were slower. "The colour combinations had no significant effects on performance measures". The authors recommend "black text on a pale background, either white, buff or pale blue" for both age groups. — [SciTePress 2019](https://scitepress.org/Papers/2019/77378/)
- **[Research] Kamollimsakul (PhD thesis, York):** black on white and sepia on off-white were the preferred combinations. This is a preference result, not a performance one. — [White Rose eTheses](https://etheses.whiterose.ac.uk/id/eprint/9027/1/Thesis_Sorachai_Kamollimsakul_CS.pdf)
- **[Research, poster]** People with reading difficulties or dyslexia consistently preferred a cream background; others showed no preference. — [Open University of Israel, Chais 2026](https://www.openu.ac.il/chais_2026/244/)
- **[Research]** A light green background improved reading performance and lowered visual fatigue compared with white, but only in university students. — [Frontiers in Psychology 2025](https://www.frontiersin.org/journals/psychology/articles/10.3389/fpsyg.2025.1627013/pdf)
- **[Research]** Higher display contrast improved readability (Fujikake et al. 2007). Glare did not significantly change readability but changed viewing distance (Ko et al. 2014). Both are via the systematic review. — [PMC9376262](https://pmc.ncbi.nlm.nih.gov/articles/PMC9376262/)
- **[Opinion / consumer health]** Light text on dark backgrounds can show halation, a glow or bleed around letters, especially for people with astigmatism or myopia. Dark gray rather than pure black backgrounds may reduce it, and dark mode suits dim rooms better than long reading in bright settings. — [All About Vision](https://www.allaboutvision.com/digital-eye-strain/is-dark-mode-better-for-eyes/); [BOIA](https://www.boia.org/blog/dark-mode-can-improve-text-readability-but-not-for-everyone)
- **[Platform]** Check contrast in both light and dark appearances, and support Increase Contrast with a higher-contrast scheme. — [Apple HIG Accessibility](https://developer.apple.com/design/human-interface-guidelines/accessibility)

### Inferences
- **Default theme for long Quran reading:** light paper (white or warm off-white or sepia) with near-black text. The Quran text should reach at least 7:1, which near-black on cream easily does. Offer dark mode as an option, following the system setting if the user chooses. Use a dark-gray background (not #000) with off-white text, and keep it at least 7:1. Test tajweed colors separately in each theme, because saturated colors that pass on cream often fail on dark gray, or the reverse.
- With Increase Contrast (iOS) or high-contrast text (Android) on, switch to pure black text on a lighter paper, darken secondary text, and thicken markers and lines.
- Night reading such as tahajjud, in a dim room, is the main legitimate case for dark mode for older users. A warm low-brightness "night paper" theme is another option. This is an inference; no study of it was found.

### Gaps
- No primary optometry study was found that quantifies halation in older adults or with astigmatism on phone dark mode. The claims rest on consumer articles.
- No study tests sepia or cream specifically for older adults reading Arabic or Quran text.
- The full results of "Dark mode vogue" (ages, N, effect sizes) were not retrieved.
