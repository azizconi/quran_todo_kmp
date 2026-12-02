# UX26-E: the Settings tab as a Form, «Текст и шрифт», «Возможности» (wave 1, both platforms)

Read first:
- `docs/redesign/tasks/UX26-RULES.md`;
- `docs/redesign/UX26_DESIGN_RULES.md`, especially §1, §5 and §6;
- §3 of `docs/redesign/UX26_PLAN.md`, its «Настройки» part of §4, and its «Скрытые функции».

The research justifies Settings as a tab for this audience only under three conditions:
1. it is called «Настройки»;
2. every task setting also lives at its task: «Aa» in the reader, the reciter in the player, the translation in the reader menu;
3. its first rows are what these people come for, text size and language, not the paid tier or the catalog.

## What is already in place

Packages A, B and C are merged, plus the base commit.
- **Settings tab:** `MainTab.Settings` and the Settings tab with its own stack. `push(.settings)` switches tab.
- **Placeholder routes:** `.features` and `.textSize` show `ComingSoon`. Replace those two lines in `Router.swift` `screen()` (marked `// UX26-E`); that is your only allowed edit there.
- **Text prefs:** `UiPrefs.uiTextStep`, and `featureIntrosSeen` / `resetFeatureIntros`.
  - `ReadingSizes`: Arabic 22…70, default 32; translation 13…40, default 18. The base commit raised these.
  - The iOS `ReadingPrefs` limits come from `ReadingSizes`.
- **Catalog and links:** `FeatureCatalog`, `FeaturesCopy`, `DeepLink.build`.
- **B's pieces:** `ReadingPreview`, `QhTips.requestReset()`, the `.qhTextSize` root (wired to `uiTextStep`).
- **Android:** `combinedFontScale` caps the Android scale at 2× (base commit).

## You own

- iOS:
  - `iosApp/iosApp/Features/Settings/**` and `Features/Subscription/HifzPlusSettingsSection.swift`;
  - `Services/Sync/ICloudSettingsSection.swift`;
  - the reminder and season settings sections, wherever they live (`Features/Reminder/**` settings views);
  - new `Features/Settings/TextSizeScreen.swift` and `Features/Settings/FeaturesScreen.swift`.
- Copy: `SettingsCopy.kt`, `TransferCopy.kt`, `SyncCopy.kt`, `TrustCopy.kt`, `TrustCopyIos.kt`, `ReminderCopy.kt`, `DownloadsCopy.kt`.
- Android:
  - `ui/settings/**`, including A's placeholder `TextSizeScreen.kt`;
  - `ui/features/**`, A's placeholder;
  - the `ui/reminder/**` settings section;
  - `ui/season/SeasonSection.kt`.

## Tasks

### 1. Settings as a Form (iOS)

Rebuild `SettingsScreen` as a system `Form` at the Settings tab root with a large title. Use system rows: `Toggle`, `NavigationLink`, `Picker`, `LabeledContent`, and small icon tiles where they help scanning.

Sections, in this order:

1. **Текст и язык** (no section title needed if it reads better).
   - **«Текст и шрифт»** → `TextSizeScreen`. The row shows a one-line summary of the current values, e.g. «Арабский 32 · Перевод 18 · Текст: как в системе».
   - **«Язык»:** the app language.
   - **«Перевод смыслов»:** the edition, the same choice the reader menu offers.
2. **Hifz+** (as today), right after the first section, never above it.
3. **Чтение и звук:** «Чтец», and the existing reading switches that belong here. Each label says what happens when it is on (§4 of the design rules).
4. **Напоминания:** daily and seasonal reminders, plus «Календарь» (the Hijri offset), so it stays findable.
5. **Оформление:**
   - «Тема»: `Picker` System / Light / Dark;
   - «Палитра»: the swatches as a row;
   - «Вибрация»;
   - «Меньше анимации».
6. **Данные:** «Загрузки», «Мои заметки», «Резервная копия», «Синхронизация iCloud» (Hifz+).
7. **Помощь:**
   - «Возможности» → `FeaturesScreen`, with the subtitle «Все функции и где их найти»;
   - «Как устроен урок» (the LESSON intro sheet);
   - «Показать подсказки снова».
8. **Конфиденциальность и источники:** «Политика», «Источники».
   - Do NOT add an analytics toggle on iOS. iOS has no Firebase (`AppTelemetry.ios.kt` is a no-op), so a toggle would be a lie. Note it in the report.
9. **О приложении:** the version (once) and «Оценить» (`appStoreId` "6797550498", GAP-4).

Then:

- **Remove the «Заучивание» section.** The Lesson tab's «Мой план» row is always visible now (package D). List where each of its rows went.
- **Sheets.** The language, translation, reciter and backup sheets become `NavigationStack` + `Form` sheets with «Отменить» / «Готово», or pushed screens if that is more native.
- **Behaviour.** Keep all existing behaviour and telemetry calls.
- **No caps.** No `.fixedSize` and no truncation at AX5. Rows stack their value under the label at accessibility sizes (`LabeledContent` does it).

### 2. «Текст и шрифт» (iOS `TextSizeScreen`, Android `TextSizeScreen.kt`)

This replaces the «Арабский шрифт» `TypographySheet`; delete the sheet and its entry.

- **A pinned live preview at the top.** On iOS, `ReadingPreview` in a `safeAreaInset(edge: .top)`, or a section header that stays visible while the sliders scroll. It shows:
  - a UI sample line;
  - Arabic 1:2 in the chosen face and size, with the Arabic line spacing the reader uses;
  - its translation in the person's current edition at the chosen size, offline from the bundled QuranEnc data. Find how the reader loads a translation for one ayah. The text must stay unaltered; footnote marks are only styled.
- **«Текст приложения».** A slider or stepper over `uiTextStep` 0…5.
  - 0 is labelled «Как в системе»; the others «Крупнее 1…5», or a visual A→A scale with accessibility values.
  - Footnote on iOS: «Также можно изменить размер текста в Настройках iPhone → Экран и яркость → Размер текста». On Android, the system font size path.
- **«Арабский».** The size slider over `ReadingSizes` (22…70) with visible «−» / «+» buttons at both ends, the font chips as today, and a «Сбросить» button back to 32.
- **«Перевод».** The size slider (13…40) with «−» / «+» and «Сбросить» back to 18.
- **Quick presets on top of the sliders.** Three big buttons, «Обычный», «Крупный» and «Очень крупный», set all three values at once:

  | Preset | Text step | Arabic | Translation |
  |---|---|---|---|
  | Обычный | 0 | 32 | 18 |
  | Крупный | 2 | 40 | 22 |
  | Очень крупный | 4 | 52 | 28 |

  Put the mapping in shared Kotlin (`ui/settings/TextPresets.kt`, with a test), so package I's onboarding step and Android use the same values.
- **The reader link.** The reader's «Aa» sheet (package F) and Android's (package J) link here through `Route.textSize` / `DeepLinkKind.SETTINGS_TEXT`; nothing else is needed from you.
- **Android** gets the same screen in place of the placeholder. The Android settings preview card (`ReaderPreviewCard.kt`) shows the translation too.

### 3. «Возможности» (iOS `FeaturesScreen`, Android `ui/features/FeaturesScreen.kt`)

The catalog is a fallback index: every feature must also have its own entry where the need arises (packages D, F, G, H and I place those).

- **Layout.** A `List` grouped by `FeatureSection`, built from `FeatureCatalog.forIos()` / `forAndroid()`.
  - Each row has an SF Symbol (Material icons on Android), the title, and the one-line text. Never star symbols.
  - Badges: «Hifz+» on iOS where `iosPlus`; «1 раз в день бесплатно» for VOICE_CHECK and RECITE_ALOUD.
- **Tap.** A tap opens the detail as B's `FeatureIntroSheet` with the 3 steps and a «Где найти» line, plus «Открыть», which navigates by the feature's `DeepLinkTarget`:
  - iOS: `router.open(url:)` with `DeepLink.build`;
  - Android: the parser A wired.

  Features without a link show only the explanation and the «Где найти» line, e.g. «На экране суры — кнопка «Проверьте себя»». Add `whereToFind(id)` to `FeaturesCopy` if A didn't (it is A's file, but A is merged; the smallest addition is fine; report it).
- **Search.** Add a search field (`.searchable`) with the prompt «Например: размер текста, хатм». Search matches titles, one-liners and simple synonyms in each language («шрифт» finds «Текст и шрифт»). Put the synonyms in your Copy file.
- **Reset.** «Показать подсказки снова» calls `UiPrefs.resetFeatureIntros()`, plus `QhTips.requestReset()` on iOS.

### 4. Android Settings parity

- Use the same section order on Android, without Hifz+.
- Remove «Заучивание» there too, after confirming the Lesson tab's «Мой план» row is always visible.
- Android keeps its analytics opt-out under «Конфиденциальность».
- Package J adds a «Звук при выключенном экране» row under «Чтение и звук» later. Leave room for it; don't build it.

## Done when

- The common build/test command passes, with a test for the presets.
- The iOS build passes.
- The report includes:
  - the screens' structure;
  - which translation source the preview uses, and confirmation that the preview text equals the bundled text for 1:2;
  - the removed «Заучивание» entry and where each of its rows went;
  - the four questions for Settings, «Текст и шрифт» and «Возможности».
