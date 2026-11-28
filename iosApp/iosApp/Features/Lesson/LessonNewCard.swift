import ComposeApp
import SwiftUI

/// The new passage: "Listen", "Read", "Recall" (`LessonNewCard.kt`). The steps are visible at the top of the scroll as one row
/// "Listen › Read › Recall" (each is a button that jumps to it); everything else (the surah, the hint, the ayahs) scrolls with it, and
/// the one bottom bar holds the controls. The result is written when the passage is graded at the end of "Recall".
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
                default: RecallStage(model: model, work: work)
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

// MARK: - The steps, the surah, the hint (the top of the scroll)

/// "Listen › Read › Recall" on one line: the step now is bold and tinted, the steps before it carry a check, and every step is a button
/// that jumps to it. At accessibility sizes the steps go one under the other.
struct StepRow: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    let model: LessonModel
    let work: LessonUiWorking

    var body: some View {
        let c = copy.lessonCopy
        let phases: [CardPhase] = [.listen, .read, .recall]
        let names = [c.phaseListen, c.phaseRead, c.phaseRecall]
        let current = phases.firstIndex(of: work.progress.phase) ?? 0
        ViewThatFits(in: .horizontal) {
            HStack(spacing: QhSpacing.x1) {
                ForEach(Array(phases.enumerated()), id: \.offset) { index, phase in
                    if index > 0 {
                        Image(systemName: "chevron.forward").qhIcon(11, weight: .bold, relativeTo: .footnote)
                            .foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
                    }
                    step(index: index, phase: phase, name: names[index], current: current)
                }
                Spacer(minLength: 0)
            }
            VStack(alignment: .leading, spacing: 0) {
                ForEach(Array(phases.enumerated()), id: \.offset) { index, phase in
                    step(index: index, phase: phase, name: names[index], current: current)
                }
            }
        }
        .padding(.horizontal, QhSpacing.screen)
        .padding(.top, QhSpacing.x1)
        .accessibilityElement(children: .contain)
        .accessibilityLabel(c.stepsLabel)
    }

    private func step(index: Int, phase: CardPhase, name: String, current: Int) -> some View {
        let isCurrent = index == current
        let done = index < current
        return Button {
            QhHaptics.shared.perform(.segment)
            model.vm.goTo(work: work, phase: phase)
        } label: {
            HStack(spacing: 4) {
                if done {
                    Image(systemName: "checkmark").qhIcon(12, weight: .bold, relativeTo: .footnote).foregroundStyle(qh.colors.learned)
                }
                Text(name).qhText({ $0.title2 }, color: { isCurrent ? $0.primary : ($0.ink) })
                    .fontWeight(isCurrent ? .bold : .regular)
                    .multilineTextAlignment(.leading)
            }
            .padding(.horizontal, QhSpacing.x2)
            .frame(minHeight: QhSpacing.minTouch)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isCurrent ? [.isSelected] : [])
        .accessibilityLabel(done ? "\(name), ✓" : name)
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
        let c = copy.lessonCopy
        HStack(alignment: .center) {
            VStack(alignment: .leading, spacing: 0) {
                if let overline { Text(overline.uppercased()).qhText({ $0.overline }, color: { $0.gold }) }
                Text(title).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
                Text("\(c.range(start: range.startAyah, end: range.endAyah)) · \(c.ayahCount(count: range.ayahCount))")
                    .qhText({ $0.callout }, color: { $0.inkSecondary })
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

/// The one line of what to do in this step, in plain words, and the "Translation" chip.
struct PhaseHint: View {
    @Environment(Copy.self) private var copy
    @Environment(\.dynamicTypeSize) private var typeSize
    let model: LessonModel
    let text: String
    var showsChip = true

    var body: some View {
        let on = model.translationOn.value.boolValue
        // At accessibility sizes the chip goes under the line instead of squeezing it.
        let layout = typeSize.isAccessibilitySize
            ? AnyLayout(VStackLayout(alignment: .leading, spacing: QhSpacing.x2))
            : AnyLayout(HStackLayout(alignment: .firstTextBaseline, spacing: QhSpacing.x3))
        layout {
            Text(text).qhText({ $0.callout }, color: { $0.inkSecondary })
                .frame(maxWidth: .infinity, alignment: .leading)
            if showsChip {
                QhChip(label: copy.lessonListenCopy.translationChip, selected: on) { model.vm.setTranslationOn(on: !on) }
            }
        }
        .padding(.horizontal, QhSpacing.screen)
        .padding(.bottom, QhSpacing.x1)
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
    let passageRepeats = FlowState(IosUi.shared.uiPrefs.lessonPassageRepeats)
    let echo = FlowState(IosUi.shared.uiPrefs.lessonEcho)
}

private struct ListenPhase: View {
    let model: LessonModel
    let work: LessonUiWorking
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize
    @State private var prefs = LessonListenPrefs()

    var body: some View {
        let c = copy.lessonCopy
        let audio = model.audioState.value
        let progress = model.listenProgress.value
        let running = progress.flatMap { $0.done ? nil : $0 }
        let ayahRepeats = Int(truncating: prefs.ayahRepeats.value)
        let passageRepeats = Int(truncating: prefs.passageRepeats.value)
        let line = running?.place.map { $0.label(copy: copy.lessonListenCopy) } ?? c.listenHint(ayahRepeats: Int32(ayahRepeats), passageRepeats: Int32(passageRepeats))
        PassageScroll(model: model, work: work, current: audio.active ? audio.ayah.map { Int(truncating: $0) } : nil,
                      playing: audio.playing, onTap: nil) {
            StepRow(model: model, work: work)
            PassageHeader(model: model, work: work, overline: nil)
            PhaseHint(model: model, text: c.listenStepHint)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            QhBottomBar {
                VStack(spacing: QhSpacing.x2) {
                    ListenStatusLine(text: line, yourTurn: copy.listen.yourTurn, secondsShort: copy.listen.secondsShort,
                                     remaining: Int(audio.silenceSeconds), active: audio.yourTurn)
                    ListenBar(fraction: running.map { Double($0.fraction) } ?? 0)
                    controls(c: c, audio: audio)
                }
            }
        }
        // The whole sequence has played to its end by itself: on to "Read" (leaving, pausing or restarting never gets here).
        .onChange(of: progress?.done == true) { _, finished in if finished { model.vm.onListenFinished(work: work) } }
    }

    @ViewBuilder
    private func controls(c: LessonCopy, audio: RecallAudioState) -> some View {
        let replay = QhBarAction(icon: "arrow.counterclockwise", label: c.listenReplay, iconOnly: typeSize.isAccessibilitySize) {
            model.vm.replayListen(work: work)
        }
        let play = ZStack {
            EchoRing(remaining: Int(audio.silenceSeconds), total: Int(audio.silenceTotalSeconds), active: audio.yourTurn)
            PlayButton(size: 56, playing: audio.playing, label: audio.playing ? c.listenPause : c.listenPlay) { model.vm.toggleListen(work: work) }
        }
        .frame(width: 64, height: 64)
        let next = QhButton(c.next, size: .l, fullWidth: true) { model.vm.next(work: work) }
        if typeSize.isAccessibilitySize {
            VStack(spacing: QhSpacing.x2) {
                next
                HStack(spacing: QhSpacing.x3) { replay; play }
            }
        } else {
            HStack(spacing: QhSpacing.x2) {
                replay
                play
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
        let ayahOptions = Array(1...5), passageOptions = Array(1...4)
        let ayahRepeats = Int(truncating: prefs.ayahRepeats.value), passageRepeats = Int(truncating: prefs.passageRepeats.value)
        NavigationStack {
            Form {
                Section(c.ayahRepeatsLabel) {
                    Picker(c.ayahRepeatsLabel, selection: Binding(
                        get: { ayahRepeats },
                        set: { IosUi.shared.uiPrefs.setLessonAyahRepeats(value: Int32($0)) })) {
                        ForEach(ayahOptions, id: \.self) { Text("\($0)").tag($0) }
                    }
                    .pickerStyle(.segmented)
                    .labelsHidden()
                }
                Section {
                    Picker(c.passageRepeatsLabel, selection: Binding(
                        get: { passageRepeats },
                        set: { IosUi.shared.uiPrefs.setLessonPassageRepeats(value: Int32($0)) })) {
                        ForEach(passageOptions, id: \.self) { Text("\($0)").tag($0) }
                    }
                    .pickerStyle(.segmented)
                    .labelsHidden()
                } header: {
                    Text(c.passageRepeatsLabel)
                } footer: {
                    Text(c.listenHint(ayahRepeats: Int32(ayahRepeats), passageRepeats: Int32(passageRepeats)))
                }
                Section {
                    Toggle(l.echoSwitch, isOn: Binding(get: { prefs.echo.value.boolValue }, set: { IosUi.shared.uiPrefs.setLessonEcho(value: $0) }))
                } footer: {
                    Text(l.echoSwitchHint)
                }
            }
            .qhListBackground()
            .navigationTitle(c.settingsTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) { Button(c.done) { dismiss() } }
            }
        }
        .presentationDetents([.medium, .large])
    }
}

// MARK: - Read

private struct ReadPhase: View {
    let model: LessonModel
    let work: LessonUiWorking
    @Environment(Copy.self) private var copy
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        let c = copy.lessonCopy
        let audio = model.audioState.value
        PassageScroll(model: model, work: work, current: audio.active ? audio.ayah.map { Int(truncating: $0) } : nil, playing: audio.playing,
                      onTap: { model.vm.toggleListenAyah(work: work, inSurah: Int32($0)) }) {
            StepRow(model: model, work: work)
            PassageHeader(model: model, work: work, overline: nil)
            PhaseHint(model: model, text: c.readHint)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            QhBottomBar {
                let pause = QhBarAction(icon: "pause.fill", label: c.listenPause, iconOnly: typeSize.isAccessibilitySize) { model.vm.stopAudio() }
                let next = QhButton(c.next, size: .l, fullWidth: true) { model.vm.next(work: work) }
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

/// A thin linear bar over the whole listening sequence; follows the sequence over 250 ms. It is only a track while nothing plays.
private struct ListenBar: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let fraction: Double

    var body: some View {
        let shown = min(max(fraction, 0), 1)
        GeometryReader { geo in
            ZStack(alignment: .leading) {
                Capsule().fill(qh.colors.surfaceMuted)
                Capsule().fill(qh.colors.primary).frame(width: geo.size.width * shown)
            }
        }
        .frame(height: 4)
        .animation(reduced ? nil : .easeOut(duration: 0.25), value: shown)
        .accessibilityElement(children: .ignore)
        .accessibilityValue(Text("\(Int(shown * 100)) %"))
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

    var body: some View {
        let on = model.translationOn.value.boolValue
        let map = model.translations.value
        let surah = Int(work.card.range.surah)
        let missing = on && Int(truncating: model.translationFailedSurah.value ?? -1) == surah && map.isEmpty
        let ayahs = work.ayahs
        let links = work.linkAyahs
        ScrollViewReader { proxy in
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
            .onChange(of: current) { _, ayah in
                guard let ayah else { return }
                if reduced { proxy.scrollTo(ayah, anchor: .center) } else { withAnimation(QhMotion.gentle) { proxy.scrollTo(ayah, anchor: .center) } }
            }
        }
        // The translation is loaded when the chip is on, the card changes or the language does (the reader's rule: once per surah).
        .task(id: surah) { if ReadingPrefs.shared.tajweed { TajweedService.shared.prepare(surah: surah) } }
        .task(id: TranslationKey(on: on, surah: surah, count: ayahs.count, language: copy.language.name)) {
            if on { model.vm.ensureTranslations(work: work, language: copy.language, force: false) }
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
                    Text(translation).qhText({ $0.body.sized(LessonArabic.translationSize) }, color: { $0.inkSecondary })
                        .frame(maxWidth: .infinity, alignment: .leading)
                } else if translationMissing {
                    HStack(spacing: 0) {
                        Text("\(copy.readerCopy.translationNotLoaded) · ").qhText({ $0.callout }, color: { $0.inkSecondary })
                        Button(action: retry) {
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
