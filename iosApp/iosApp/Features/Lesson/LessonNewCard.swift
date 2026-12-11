import ComposeApp
import SwiftUI

/// The new passage, part by part (`LessonNewCard.kt`, phase 6): every part of 2-3 ayahs goes "Listen", "Read" (three repeats) and
/// "Recall"; a passage of several parts ends with "All together" (graded). The steps are visible at the top of the scroll as one row with
/// an underline that slides under the current step (motion 22); everything else (the surah, the hint, the ayahs) scrolls with it, and the
/// one bottom bar holds the controls. Only the ayahs of the current part are on screen, "All together" shows the whole passage.
struct NewPassageCard: View {
    let model: LessonModel
    let work: LessonUiWorking

    var body: some View {
        let phase = work.progress.phase
        ZStack {
            if work.ayahs.isEmpty {
                PassageLoading()
            } else {
                switch phase {
                case .listen: ListenPhase(model: model, work: work)
                case .read: ReadPhase(model: model, work: work)
                // Recall of a part and "All together" are different screens: the state of one never leaks into the other.
                default: LessonRecallStage(model: model, work: work).id("\(phase.ordinal)-\(work.progress.chunk)")
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

extension LessonUiWorking {
    /// The ayahs of the card that are on screen now: the part of a new passage in "Listen", "Read" and "Recall", everything in "All
    /// together" and in a repetition.
    var shownAyahs: [AyahEntity] {
        guard card is LessonCardNew, progress.phase != .whole, let chunk else { return ayahs }
        let part = ayahs.filter { Int($0.numberInSurah) >= Int(chunk.startAyah) && Int($0.numberInSurah) <= Int(chunk.endAyah) }
        return part.isEmpty ? ayahs : part
    }
}

// MARK: - The steps, the surah, the hint (the top of the scroll)

/// "Listen · Read · Recall" (and "All together" when the passage has parts) on one line with "Part 2 of 3" under it. The current step is
/// bold and tinted with a gold-free underline of the brand colour that slides to the next step when it changes (`matchedGeometryEffect`,
/// motion 22: a tick, nothing with Reduce Motion). The row only shows where the person is; the title menu jumps. At accessibility sizes
/// the steps go one under the other.
struct StepRow: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Namespace private var underline
    let work: LessonUiWorking

    private var onWhole: Bool { work.progress.phase == .whole }

    /// "All together" is a step of the last part's row and of the whole passage only (not of the parts before).
    private var showsWhole: Bool { work.hasWhole && (onWhole || work.chunkIndex >= work.chunks.count - 1) }

    private var current: Int {
        switch work.progress.phase {
        case .listen: return 0
        case .read: return 1
        case .recall: return 2
        case .whole: return showsWhole ? 3 : 2
        default: return 0
        }
    }

    var body: some View {
        let l = copy.lessonListenCopy
        let names = [l.stepListen, l.stepRead, l.stepRecall] + (showsWhole ? [l.stepWhole] : [])
        VStack(alignment: .leading, spacing: QhSpacing.x1) {
            ViewThatFits(in: .horizontal) {
                HStack(alignment: .top, spacing: QhSpacing.x2) {
                    ForEach(Array(names.enumerated()), id: \.offset) { index, name in
                        cell(index: index, name: name)
                    }
                }
                VStack(alignment: .leading, spacing: QhSpacing.x1) {
                    ForEach(Array(names.enumerated()), id: \.offset) { index, name in
                        cell(index: index, name: name)
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, QhSpacing.screen)
        .padding(.top, QhSpacing.x2)
        .animation(reduced ? nil : QhMotion.bounds, value: current)
        .onChange(of: current) { _, _ in QhHaptics.shared.perform(.tick) }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.lessonCopy.stepsLabel)
        .accessibilityValue(Text(names[min(current, names.count - 1)]))
    }

    /// A step that is behind carries a check (not colour alone); the current one is bold with the underline.
    private func cell(index: Int, name: String) -> some View {
        let isCurrent = index == current
        let isDone = index < current
        return VStack(alignment: .leading, spacing: 4) {
            HStack(spacing: 4) {
                if isDone { Image(systemName: "checkmark").qhIcon(12, weight: .bold, relativeTo: .callout).foregroundStyle(qh.colors.learned) }
                Text(name).qhText({ $0.callout }, color: { isCurrent ? $0.primary : $0.inkSecondary })
                    .fontWeight(isCurrent ? .bold : .regular)
                    .lineLimit(1)
            }
            ZStack {
                Capsule().fill(Color.clear).frame(height: 3)
                if isCurrent {
                    Capsule().fill(qh.colors.primary).frame(height: 3).matchedGeometryEffect(id: "step", in: underline)
                }
            }
        }
        .fixedSize(horizontal: true, vertical: false)
    }
}

/// The surah and the range of the card: the name, the Arabic name on the other side, "Ayahs 1-5 · 5 ayahs". It scrolls with the ayahs.
struct PassageHeader: View {
    let model: LessonModel
    let work: LessonUiWorking
    let overline: String?
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        let range = work.card.range
        let title = model.surahTitle(Int(range.surah), language: copy.language)
        let arabic = model.surahArabic(Int(range.surah))
        HStack(alignment: .center) {
            VStack(alignment: .leading, spacing: 0) {
                if let overline { Text(overline).qhText({ $0.label }, color: { $0.inkSecondary }) }
                Text(title).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
                // "Ayahs 1–3" is not said (the rings show the numbers); a passage of several parts still names the part.
                if work.chunks.count > 1 && work.progress.phase != .whole {
                    Text(LessonDays.shared.rangeLine(copy: copy.lessonCopy, listenCopy: copy.lessonListenCopy, range: range, chunks: work.chunks,
                                                     chunkIndex: Int32(work.chunkIndex), onWhole: false))
                        .qhText({ $0.callout }, color: { $0.inkSecondary })
                }
            }
            Spacer(minLength: QhSpacing.x3)
            if !arabic.isEmpty {
                Text(verbatim: QuranGlyphs.prepare(arabic, face: LessonArabic.face)).qhArabic(qh.type.quranInline(LessonArabic.face, size: 26), color: qh.colors.primary)
                    .environment(\.layoutDirection, .rightToLeft)
                    .accessibilityHidden(true)
            }
        }
        .padding(.horizontal, QhSpacing.screen)
        .padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x2)
    }
}

/// The one line of what to do in this step, in plain words: only in the person's first lesson (the Translation switch lives in the «...» menu).
struct PhaseHint: View {
    let model: LessonModel
    let text: String

    var body: some View {
        if model.isFirstLesson.value.boolValue {
            Text(text).qhText({ $0.callout }, color: { $0.inkSecondary })
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, QhSpacing.screen)
                .padding(.bottom, QhSpacing.x1)
        }
    }
}

struct PassageLoading: View {
    var body: some View {
        VStack(alignment: .leading, spacing: QhSpacing.x4) {
            Skeleton().frame(width: 300, height: 70)
            Skeleton().frame(width: 300, height: 70)
            Spacer(minLength: 0)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x4)
    }
}

// MARK: - Listen

/// The prefs the Listen settings sheet edits (`UiPrefs`), as observable values.
@MainActor
@Observable
final class LessonListenPrefs {
    let ayahRepeats = FlowState(IosUi.shared.uiPrefs.lessonAyahRepeats)
    let echo = FlowState(IosUi.shared.uiPrefs.lessonEcho)
}

private struct ListenPhase: View {
    let model: LessonModel
    let work: LessonUiWorking
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize
    @State private var prefs = LessonListenPrefs()
    /// "Next" turns into the main button once this part was played (the play button used, or the sound ran through).
    @State private var played = false

    /// The audio state of the screen; DEBUG screenshots: `-qhDemoState echo` freezes the echo "your turn" picture.
    private static func shown(_ audio: RecallAudioState) -> RecallAudioState {
        #if DEBUG
        if DemoState.isOn(.echo) { return DemoState.echoAudio }
        #endif
        return audio
    }

    var body: some View {
        let c = copy.lessonCopy
        let audio = Self.shown(model.audioState.value)
        let progress = model.listenProgress.value
        let running = progress.flatMap { $0.done ? nil : $0 }
        let ayahRepeats = Int(truncating: prefs.ayahRepeats.value)
        // Where the listening is, always: "Ayah 2 of 6 · repeat 1 of 3" (before it starts, the first ayah).
        // ONE counter («Ayah 1 of 3 · 2 more times»); the top of the screen says only «≈N min».
        let l = copy.lessonListenCopy
        let line: String = {
            if let place = running?.place {
                switch onEnum(of: place) {
                case let .ayah(a): return l.ayahProgressLeft(ayah: a.ayah, ayahs: a.ayahs, left: max(0, a.repeats - a.repeat))
                case .passage: return place.label(copy: l)
                }
            }
            return l.ayahProgressLeft(ayah: 1, ayahs: Int32(work.shownAyahs.count), left: Int32(max(0, ayahRepeats - 1)))
        }()
        PassageScroll(model: model, work: work, current: audio.active ? audio.ayah.map { Int(truncating: $0) } : nil,
                      playing: audio.playing, onTap: nil) {
            StepRow(work: work)
            PassageHeader(model: model, work: work, overline: nil)
            PhaseHint(model: model, text: c.listenStepHint)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            QhBottomBar {
                VStack(spacing: QhSpacing.x2) {
                    ListenStatusLine(text: line, yourTurn: copy.listen.yourTurn, secondsShort: copy.listen.secondsShort,
                                     remaining: Int(audio.silenceSeconds), active: audio.yourTurn)
                    controls(c: c, audio: audio)
                }
            }
        }
        // The whole sequence has played to its end by itself: on to "Read" (leaving, pausing or restarting never gets here).
        .onChange(of: progress?.done == true) { _, finished in
            if finished {
                played = true
                model.vm.onListenFinished(work: work)
            }
        }
        .onChange(of: audio.playing) { _, playing in if playing { played = true } }
        // The sound failed (no network, not downloaded): «Next» is the main button, the part is read by the text.
        .onChange(of: audio.hasError) { _, failed in if failed { played = true } }
        .onChange(of: work.chunkIndex) { _, _ in played = false }
    }

    /// Play with the echo ring on its own line, then «Restart» (icon and text in one row, a standard button) and «Next» in one row (one
    /// under the other at accessibility sizes). «Next» is the filled main button, «Restart» the tonal one.
    @ViewBuilder
    private func controls(c: LessonCopy, audio: RecallAudioState) -> some View {
        let restart = QhButton(c.listenReplay, variant: .tonal, size: .l, icon: "arrow.counterclockwise", fullWidth: true) { Track.tap("lesson_listen_replay");
            QhHaptics.shared.perform(.segment)
            model.vm.replayListen(work: work)
        }
        let play = ZStack {
            EchoRing(remaining: Int(audio.silenceSeconds), total: Int(audio.silenceTotalSeconds), active: audio.yourTurn)
            PlayButton(size: 56, playing: audio.playing, label: audio.playing ? c.listenPause : c.listenPlay) {
                played = true
                model.vm.toggleListen(work: work)
            }
        }
        .frame(width: 64, height: 64)
        .frame(maxWidth: .infinity)
        let next = QhButton(c.next, size: .l, fullWidth: true) { Track.tap("lesson_next"); model.vm.next(work: work) }
        play
        if typeSize.isAccessibilitySize {
            VStack(spacing: QhSpacing.x2) {
                next
                restart
            }
        } else {
            HStack(spacing: QhSpacing.x2) {
                restart
                next
            }
        }
    }
}

/// Where the listening is: "Ayah 2 of 6 · repeat 1 of 3" always, and "Your turn · 3 s" beside it while the echo silence runs.
private struct ListenStatusLine: View {
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize
    let text: String
    let yourTurn: String
    let secondsShort: String
    let remaining: Int
    let active: Bool

    var body: some View {
        let turn = active && remaining > 0
        let layout = typeSize.isAccessibilitySize
            ? AnyLayout(VStackLayout(alignment: .leading, spacing: 2))
            : AnyLayout(HStackLayout(alignment: .firstTextBaseline, spacing: QhSpacing.x2))
        layout {
            Text(text).qhText({ $0.callout }, color: { $0.inkSecondary }).contentTransition(.opacity)
            if !typeSize.isAccessibilitySize { Spacer(minLength: 0) }
            if turn {
                Text("\(yourTurn) · \(remaining) \(secondsShort)").qhText({ $0.callout }, color: { $0.primary })
                    .transition(.opacity)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .qhAnimation(QhMotion.snappy, value: turn)
        .accessibilityElement(children: .combine)
    }
}

struct PlayButton: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @ScaledMetric(relativeTo: .title) private var scale: CGFloat = 1
    var size: CGFloat = 64
    let playing: Bool
    let label: String
    let action: () -> Void

    var body: some View {
        let d = size * min(scale, 1.6)
        Image(systemName: playing ? "pause.fill" : "play.fill")
            .qhIcon(size * 0.45, weight: .bold, relativeTo: .title)
            .contentTransition(reduced ? .identity : .symbolEffect(.replace))
            .foregroundStyle(qh.colors.onPrimary)
            .frame(width: d, height: d)
            .background(qh.colors.primary, in: Circle())
            .pressable(haptic: .tick, shape: Circle(), highlight: false, action: action)
            .qhAnimation(QhMotion.snappy, value: playing)
            .accessibilityLabel(label)
            .accessibilityAddTraits(.isButton)
    }
}

struct RoundAction: View {
    @Environment(\.qh) private var qh
    let icon: String
    let label: String
    let action: () -> Void

    var body: some View {
        Image(systemName: icon)
            .qhIcon(QhSpacing.iconBar - 3, weight: .semibold)
            .foregroundStyle(qh.colors.ink)
            .frame(minWidth: QhSpacing.minTouch, minHeight: QhSpacing.minTouch)
            .background(qh.colors.surfaceMuted, in: Circle())
            .pressable(shape: Circle(), highlight: false, action: action)
            .accessibilityLabel(label)
            .accessibilityAddTraits(.isButton)
    }
}

/// How many times every ayah and the whole passage sound in "Listen", and the echo ("I repeat after the reciter"): a `Form` in a sheet,
/// opened from «Listening settings» of the "⋯" menu.
struct ListenSettingsSheet: View {
    @Environment(Copy.self) private var copy
    @Environment(\.dismiss) private var dismiss
    let prefs: LessonListenPrefs

    var body: some View {
        let c = copy.lessonCopy
        let l = copy.listen
        let ayahOptions = Array(1...5)
        let ayahRepeats = Int(truncating: prefs.ayahRepeats.value)
        NavigationStack {
            Form {
                Section {
                    Picker(c.ayahRepeatsLabel, selection: Track.bind(Binding(
                        get: { ayahRepeats },
                        set: { IosUi.shared.uiPrefs.setLessonAyahRepeats(value: Int32($0)) }), "lesson_ayah_repeats_label")) {
                        ForEach(ayahOptions, id: \.self) { Text("\($0)").tag($0) }
                    }
                    .pickerStyle(.segmented)
                    .labelsHidden()
                } header: {
                    Text(c.ayahRepeatsLabel)
                } footer: {
                    Text(c.listenHint(ayahRepeats: Int32(ayahRepeats)))
                }
                Section {
                    Toggle(l.echoSwitch, isOn: Track.bind(Binding(get: { prefs.echo.value.boolValue }, set: { IosUi.shared.uiPrefs.setLessonEcho(value: $0) }), "lesson_echo_switch"))
                } footer: {
                    Text(l.echoSwitchHint)
                }
            }
            .qhListBackground()
            .navigationTitle(c.settingsTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) { Button(c.done) { Track.tap("lesson_done"); dismiss() } }
            }
        }
        .presentationDetents([.medium, .large])
        .trackDismiss()
    }
}

// MARK: - Read

private struct ReadPhase: View {
    let model: LessonModel
    let work: LessonUiWorking
    @Environment(Copy.self) private var copy
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        let c = copy.lessonCopy
        let audio = model.audioState.value
        PassageScroll(model: model, work: work, current: audio.active ? audio.ayah.map { Int(truncating: $0) } : nil, playing: audio.playing,
                      onTap: { Track.tap("lesson_toggle_listen_ayah"); model.vm.toggleListenAyah(work: work, inSurah: Int32($0)) }) {
            StepRow(work: work)
            PassageHeader(model: model, work: work, overline: nil)
            PhaseHint(model: model, text: c.readHint)
            Text(copy.lessonListenCopy.readRepeat(repeat: Int32(work.progress.repeat), repeats: Int32(work.readRepeats)))
                .qhText({ $0.title2 }, color: { $0.primary })
                .contentTransition(reduced ? .identity : .numericText())
                .animation(reduced ? nil : QhMotion.gentle, value: work.progress.repeat)
                .padding(.horizontal, QhSpacing.screen).padding(.bottom, QhSpacing.x1)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            QhBottomBar {
                let pause = QhBarAction(icon: "pause.fill", label: c.listenPause, iconOnly: typeSize.isAccessibilitySize) { model.vm.stopAudio() }
                let next = QhButton(c.next, size: .l, fullWidth: true) { Track.tap("lesson_next_2"); model.vm.next(work: work) }
                if typeSize.isAccessibilitySize {
                    VStack(spacing: QhSpacing.x2) {
                        next
                        if audio.active { pause }
                    }
                } else {
                    HStack(spacing: QhSpacing.x2) {
                        if audio.active { pause.frame(maxWidth: 110) }
                        next
                    }
                }
            }
        }
    }
}

// MARK: - The passage list

/// The passage as the reader shows it: a number ring with the number, the Arabic text. Everything above the ayahs (`header`: the step row, the
/// surah, the hint) scrolls with them. `current` is the ayah being heard (a wash and a gold bar, and the list scrolls it into the
/// middle); a tap on an ayah calls `onTap` when it is given. The translation under every ayah while the chip is on, with the reader's
/// "Not loaded - Retry" first when the load failed. The last ayahs of the previous passage come first, dimmed, under their own title
/// ("Link with the last lesson"): they are not graded and not part of the progress.
struct PassageScroll<Header: View>: View {
    let model: LessonModel
    let work: LessonUiWorking
    let current: Int?
    var playing = false
    let onTap: ((Int) -> Void)?
    @ViewBuilder var header: () -> Header
    @Environment(Copy.self) private var copy
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.qh) private var qh
    @Environment(\.qhLayout) private var layout

    var body: some View {
        let on = model.translationOn.value.boolValue
        let map = model.translations.value
        let surah = Int(work.card.range.surah)
        let missing = on && Int(truncating: model.translationFailedSurah.value ?? -1) == surah && map.isEmpty
        let ayahs = work.shownAyahs
        let links = work.linkAyahs
        let list = ScrollViewReader { proxy in
            ScrollView {
                LazyVStack(alignment: .leading, spacing: 0) {
                    header()
                    if !links.isEmpty {
                        Text(copy.lessonCopy.linkTitle).qhText({ $0.label }, color: { $0.inkSecondary })
                            .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x2)
                            .accessibilityAddTraits(.isHeader)
                        ForEach(links, id: \.number) { ayah in
                            PassageRow(ayah: ayah, marked: Int(ayah.numberInSurah) == current, playing: playing, onTap: onTap, dimmed: true,
                                       translation: on ? map[KotlinInt(int: ayah.number)] : nil, translationMissing: false) {}
                                .id(Int(ayah.numberInSurah))
                        }
                        Rectangle().fill(qh.colors.hairline).frame(height: 1).padding(.horizontal, QhSpacing.screen)
                    }
                    ForEach(Array(ayahs.enumerated()), id: \.element.number) { index, ayah in
                        PassageRow(ayah: ayah, marked: Int(ayah.numberInSurah) == current, playing: playing, onTap: onTap, dimmed: false,
                                   translation: on ? map[KotlinInt(int: ayah.number)] : nil,
                                   translationMissing: missing && index == 0) {
                            model.vm.ensureTranslations(work: work, language: copy.language, force: true)
                        }
                        .id(Int(ayah.numberInSurah))
                    }
                }
                .padding(.bottom, QhSpacing.x4)
            }
            .qhListColumn()
            .onChange(of: current) { _, ayah in
                guard let ayah else { return }
                if reduced { proxy.scrollTo(ayah, anchor: .center) } else { withAnimation(QhMotion.gentle) { proxy.scrollTo(ayah, anchor: .center) } }
            }
        }
        return Group {
            if layout.isWide {
                wide(list: list, big: ayahs.first { Int($0.numberInSurah) == current } ?? ayahs.first, playing: playing, map: map, on: on)
            } else {
                list
            }
        }
        // The translation is loaded when the chip is on, the card changes or the language does (the reader's rule: once per surah).
        .task(id: surah) { if ReadingPrefs.shared.tajweed { TajweedService.shared.prepare(surah: surah) } }
        .task(id: TranslationKey(on: on, surah: surah, count: ayahs.count, language: copy.language.name)) {
            if on { model.vm.ensureTranslations(work: work, language: copy.language, force: false) }
        }
    }

    /// Wide windows: the ayah that is heard (or the first of the part) big, and the passage list with the steps beside it (landscape) or in
    /// a rounded panel under it (portrait). The same views in both, so a rotation keeps their state.
    @ViewBuilder
    private func wide(list: some View, big: AyahEntity?, playing: Bool, map: [KotlinInt: String], on: Bool) -> some View {
        let landscape = layout == .landscape
        let shell = landscape ? AnyLayout(HStackLayout(spacing: 0)) : AnyLayout(VStackLayout(spacing: 0))
        shell {
            Group {
                if let big {
                    LessonBigAyah(ayah: big, playing: playing, translation: on ? map[KotlinInt(int: big.number)] : nil)
                } else {
                    Color.clear
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            list
                .frame(maxWidth: landscape ? 460 : .infinity, maxHeight: .infinity)
                .background(landscape ? qh.colors.bg : qh.colors.surface, in: UnevenRoundedRectangle(topLeadingRadius: 28, topTrailingRadius: 28))
                .padding(.top, landscape ? 0 : QhSpacing.x2)
        }
    }

    private struct TranslationKey: Equatable { let on: Bool; let surah: Int; let count: Int; let language: String }
}

private struct PassageRow: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let ayah: AyahEntity
    let marked: Bool
    let playing: Bool
    let onTap: ((Int) -> Void)?
    let dimmed: Bool
    let translation: String?
    let translationMissing: Bool
    let retry: () -> Void

    /// The ayah that sounds gets the word wash (the word being recited); every ayah gets the tajweed colours when the setting is on and
    /// the markup is ready (the same `QuranText` as the reader).
    @ViewBuilder private func arabic(number: Int) -> some View {
        let prefs = ReadingPrefs.shared
        let plain = ayah.display
        let shown = prefs.tajweed ? (TajweedService.shared.tajweedDisplay(for: plain) ?? plain) : plain
        if marked {
            FollowedQuranText(ayah: shown, face: LessonArabic.face, size: LessonArabic.lessonSize, tajweed: prefs.tajweed, playing: playing,
                              tappable: false, anchoredWord: nil) { _, _ in }
        } else {
            QuranText(ayah: shown, face: LessonArabic.face, readingSize: LessonArabic.lessonSize, showTajweed: prefs.tajweed)
                .equatable()
        }
    }

    var body: some View {
        let number = Int(ayah.numberInSurah)
        let row = HStack(alignment: .top, spacing: QhSpacing.x3) {
            AyahNumberRing(number: number, size: 30).padding(.top, QhSpacing.x2)
            VStack(alignment: .leading, spacing: QhSpacing.x1) {
                arabic(number: number)
                if let translation, !translation.isEmpty {
                    // The size of the translation is the reader's setting; it still follows Dynamic Type.
                    WithCommentary(text: translation) {
                        Text($0).qhText({ $0.body.sized(LessonArabic.translationSize) }, color: { $0.inkSecondary })
                            .translationAlignment($0)
                    }
                } else if translationMissing {
                    HStack(spacing: 0) {
                        Text("\(copy.readerCopy.translationNotLoaded) · ").qhText({ $0.callout }, color: { $0.inkSecondary })
                        Button(action: { Track.tap("lesson_retry"); retry() }) {
                            Text(copy.readerCopy.retry).qhText({ $0.callout }, color: { $0.primary })
                                .frame(minHeight: QhSpacing.minTouch)
                        }
                        .buttonStyle(.plain)
                    }
                }
            }
        }
        .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x2)
        .frame(minHeight: QhSpacing.minTouch)
        .opacity(dimmed && !marked ? 0.6 : 1)
        .background { Highlight(marked: marked) }
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(marked ? .isSelected : [])
        if let onTap {
            row.pressable(scale: 0.995, action: { onTap(number) })
        } else {
            row
        }
    }
}

/// The wash and the gold bar of the ayah being heard: both fade in 200 ms, the bar grows from its middle.
private struct Highlight: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let marked: Bool

    var body: some View {
        ZStack(alignment: .leading) {
            qh.colors.readerHighlight.opacity(marked ? 1 : 0)
            Capsule().fill(qh.colors.gold).frame(width: 3).scaleEffect(y: marked ? 1 : 0.01).opacity(marked ? 1 : 0).padding(.vertical, 2)
        }
        .animation(reduced ? nil : .easeOut(duration: 0.2), value: marked)
    }
}
