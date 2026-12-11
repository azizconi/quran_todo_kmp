import ComposeApp
import SwiftUI

/// The ONE sheet of the player for the mini player over the tabs, the reader and «Листать» (stage 3): the ayah that sounds with the
/// transport, then speed, repeat (ayah / passage / N times), the sleep timer, the reciter, «После аята читать перевод» and «Открыть в
/// чтении». Every control is a method of the Kotlin `PlayerViewModel`; nothing is stored here. It closes by itself when the sound is
/// stopped. The zoom out of the mini player is set by `playerSheet(isPresented:namespace:)`.
struct PlayerSheet: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    @Environment(Router.self) private var router
    private var model: PlayerStateModel { .shared }
    @State private var reciterOpen = false
    /// Opens tall: at the medium height the sleep timer row was cut off at the bottom (the rest is a scroll away).
    @State private var detent: PresentationDetent = .large

    var body: some View {
        NavigationStack {
            ScrollView {
                if let sheet = model.sheet.value {
                    VStack(alignment: .leading, spacing: QhSpacing.x6) {
                        PlayerHeader(sheet: sheet, model: model)
                        PlayerSpeed(sheet: sheet, model: model)
                        PlayerRepeat(sheet: sheet, model: model)
                        PlayerSleep(sheet: sheet, model: model)
                        PlayerVoice(sheet: sheet, model: model, reciterOpen: $reciterOpen)
                        QhButton(copy.reading.openInReader, variant: .tonal, size: .m, icon: "book", fullWidth: true) { Track.tap("player_open_in_reader");
                            openReader(sheet)
                        }
                    }
                    .padding(.horizontal, QhSpacing.screen)
                    .padding(.vertical, QhSpacing.x4)
                }
            }
            .contentMargins(.bottom, QhSpacing.x6, for: .scrollContent)
            .scrollBounceBehavior(.basedOnSize)
            .navigationTitle(copy.listen.nowPlayingLabel)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .topBarTrailing) { closeButton } }
        }
        .presentationDetents([.medium, .large], selection: $detent)
        .trackDismiss()
        .presentationDragIndicator(.visible)
        .onAppear { model.vm.onSheetOpened() }
        // The sound was stopped (the close button of the mini player, the sleep timer): there is nothing left to control.
        .onChange(of: model.sheet.value == nil) { _, gone in if gone { dismiss() } }
        .sheet(isPresented: $reciterOpen) { PlayerReciterSheet(model: model) }
    }

    @ViewBuilder private var closeButton: some View {
        if #available(iOS 26.0, *) {
            Button(role: .close) { Track.tap("player_close"); dismiss() }
        } else {
            Button { Track.tap("player_close_2"); dismiss() } label: {
                Label(copy.a11y.sheetClose, systemImage: "xmark").labelStyle(.iconOnly)
            }
        }
    }

    private func openReader(_ sheet: PlayerSheetUi) {
        let surah = Int(sheet.surah), ayah = Int(sheet.ayah)
        dismiss()
        // The sheet goes away first; the reader opens over the screen that was under it.
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.4) { router.openReader(surah, ayah: ayah, origin: "player") }
    }
}

// MARK: - The ayah and the transport

private struct PlayerHeader: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(Copy.self) private var copy
    let sheet: PlayerSheetUi
    let model: PlayerStateModel

    var body: some View {
        let r = copy.reader
        VStack(spacing: QhSpacing.x4) {
            VStack(spacing: 2) {
                Text(sheet.surahName).qhText({ $0.title1 }).multilineTextAlignment(.center)
                Text("\(r.ayah) \(sheet.ayah) \(r.ofWord) \(sheet.total)")
                    .qhText({ $0.callout }, color: { $0.inkSecondary })
                    .contentTransition(reduced ? .identity : .numericText())
                    .animation(reduced ? nil : QhMotion.snappy, value: sheet.ayah)
                if let progress = sheet.repeatProgress {
                    Text("\(copy.reading.playerRepeat) \(progress.done) / \(progress.total)")
                        .qhText({ $0.label }, color: { $0.primary })
                        .contentTransition(reduced ? .identity : .numericText())
                        .animation(reduced ? nil : QhMotion.snappy, value: progress.done)
                }
            }
            .frame(maxWidth: .infinity)
            .accessibilityElement(children: .combine)
            HStack(spacing: QhSpacing.x8) {
                transport("backward.fill", r.previous) { model.vm.previous() }
                playButton(r)
                transport("forward.fill", r.next) { model.vm.next() }
            }
            .frame(maxWidth: .infinity)
        }
    }

    private func transport(_ symbol: String, _ label: String, _ run: @escaping () -> Void) -> some View {
        Image(systemName: symbol).qhIcon(22, weight: .semibold, relativeTo: .title)
            .foregroundStyle(qh.colors.ink)
            .frame(width: 56, height: 56)
            .pressable(shape: Circle(), highlight: true, action: { Track.tap("player_run"); run() })
            .accessibilityLabel(label)
    }

    private func playButton(_ r: ReaderCopy) -> some View {
        ZStack {
            Circle().fill(qh.colors.primary)
            if sheet.error {
                Image(systemName: "exclamationmark").qhIcon(28, weight: .bold, relativeTo: .title).foregroundStyle(qh.colors.onPrimary)
            } else if sheet.preparing {
                DotSpinner(color: qh.colors.onPrimary)
            } else {
                Image(systemName: sheet.playing ? "pause.fill" : "play.fill")
                    .qhIcon(28, weight: .bold, relativeTo: .title)
                    .foregroundStyle(qh.colors.onPrimary)
                    .contentTransition(reduced ? .identity : .symbolEffect(.replace))
            }
        }
        .frame(width: 72, height: 72)
        .pressable(haptic: .tick, shape: Circle(), highlight: false) { Track.tap("player_toggle_vm"); model.vm.toggle() }
        .animation(reduced ? nil : QhMotion.snappy, value: sheet.playing)
        .accessibilityLabel(sheet.playing ? r.pause : r.play)
    }
}

// MARK: - Speed

private struct PlayerSpeed: View {
    @Environment(Copy.self) private var copy
    let sheet: PlayerSheetUi
    let model: PlayerStateModel

    var body: some View {
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            QhSectionHeader(copy.reading.playerSpeed)
            WrapLayout(spacing: QhSpacing.x2, lineSpacing: QhSpacing.x1) {
                ForEach([Float(0.75), 1, 1.25, 1.5, 2], id: \.self) { speed in
                    QhChip(label: speedText(speed), selected: abs(sheet.speed - speed) < 0.01) { Track.tap("player_set_speed"); model.vm.setSpeed(speed: speed) }
                }
            }
        }
    }
}

// MARK: - Repeat: ayah / passage / N times

private struct PlayerRepeat: View {
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(Copy.self) private var copy
    let sheet: PlayerSheetUi
    let model: PlayerStateModel
    @State private var chosen = 0
    @State private var from = 1
    @State private var to = 1
    @State private var count = 3

    private static let modes: [RepeatMode] = [RepeatMode.none, RepeatMode.ayah, RepeatMode.passage]
    private static let counts = [1, 3, 5, -1]

    private var derivedIndex: Int { Self.modes.firstIndex(of: sheet.repeatMode) ?? 0 }

    var body: some View {
        let r = copy.reading
        let t = copy.playerRepeat
        VStack(alignment: .leading, spacing: QhSpacing.x3) {
            QhSectionHeader(r.playerRepeat)
            QhSegmentedControl(
                options: [t.modeNone, r.repeatAyah, r.repeatPassage],
                selection: Track.bind(Binding(get: { chosen }, set: { chosen = $0; model.vm.selectRepeat(mode: Self.modes[$0]) }), "player_binding")
            )
            switch chosen {
            case 1:
                WrapLayout(spacing: QhSpacing.x2, lineSpacing: QhSpacing.x1) {
                    ForEach(Self.counts, id: \.self) { n in
                        QhChip(label: timesText(n), selected: Int(sheet.ayahRepeat) == n) { Track.tap("player_set_ayah_repeat"); model.vm.setAyahRepeat(count: Int32(n)) }
                    }
                }
            case 2:
                passage()
            default:
                EmptyView()
            }
        }
        .onAppear { sync() }
        .onChange(of: derivedIndex) { _, now in if now != 0 { chosen = now } else if chosen != 2 { chosen = 0 } }
        .onChange(of: sheet.ayah) { _, _ in if sheet.passage == nil { seedRange() } }
        .qhAnimation(QhMotion.gentle, value: chosen)
    }

    @ViewBuilder private func passage() -> some View {
        let reader = copy.reader
        let total = max(Int(sheet.total), 1)
        let applied = sheet.passage.map { Int($0.first) == from && Int($0.last) == max(to, from) } ?? false
        HStack(spacing: QhSpacing.x6) {
            AyahWheel(label: reader.fromAyah, minimum: 1, maximum: total, value: Binding(get: { from }, set: { from = $0; if to < $0 { to = $0 } }))
            AyahWheel(label: reader.toAyah, minimum: from, maximum: total, value: Binding(get: { max(to, from) }, set: { to = $0 }))
        }
        Text("\(reader.ayah) \(from)\u{2013}\(max(to, from))").qhText({ $0.title2 }, color: { $0.primary }).frame(maxWidth: .infinity)
        WrapLayout(spacing: QhSpacing.x2, lineSpacing: QhSpacing.x1) {
            ForEach(Self.counts, id: \.self) { n in
                QhChip(label: timesText(n), selected: count == n) { Track.tap("player_count"); count = n }
            }
        }
        QhButton(applied ? reader.stopRepeat : reader.startRepeat, variant: applied ? .tonal : .primary, size: .m, fullWidth: true) { Track.tap("player_tap");
            if applied {
                model.vm.selectRepeat(mode: RepeatMode.none)
                chosen = 0
            } else {
                model.vm.setPassage(from: Int32(from), to: Int32(max(to, from)), count: Int32(count))
            }
        }
    }

    private func timesText(_ n: Int) -> String { n < 0 ? "\u{221E}" : copy.reading.repeatTimes(count: Int32(n)) }

    private func sync() {
        chosen = derivedIndex
        if let range = sheet.passage {
            from = Int(range.first); to = Int(range.last)
        } else {
            seedRange()
        }
    }

    private func seedRange() {
        from = min(max(Int(sheet.ayah), 1), max(Int(sheet.total), 1))
        to = from
    }
}

// MARK: - Sleep timer

private struct PlayerSleep: View {
    @Environment(Copy.self) private var copy
    let sheet: PlayerSheetUi
    let model: PlayerStateModel

    var body: some View {
        let r = copy.reader
        let timer = sheet.sleep
        let current: Int = timer is SleepTimerOff ? 0 : (timer is SleepTimerEndOfSurah ? -1 : Int((timer as? SleepTimerMinutes)?.minutes ?? 0))
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            QhSectionHeader(copy.reading.sleepTimer)
            WrapLayout(spacing: QhSpacing.x2, lineSpacing: QhSpacing.x1) {
                ForEach([(0, r.sleepOff), (-1, r.sleepEndOfSurah), (15, r.sleepMinutes(minutes: 15)), (30, r.sleepMinutes(minutes: 30))], id: \.0) { option in
                    QhChip(label: option.1, selected: option.0 == current) { Track.tap("player_tap_2");
                        switch option.0 {
                        case 0: model.vm.setSleep(timer: SleepTimerOff.shared)
                        case -1: model.vm.setSleep(timer: SleepTimerEndOfSurah.shared)
                        default: model.vm.setSleep(timer: SleepTimerMinutes(minutes: Int32(option.0)))
                        }
                    }
                }
            }
            if timer is SleepTimerMinutes {
                Text(r.sleepLeft(time: audioTimeText(Int(sheet.sleepRemainingSeconds))))
                    .qhText({ $0.callout }, color: { $0.inkSecondary }).monospacedDigit()
            }
        }
    }
}

// MARK: - Reciter and the voice of the translation

private struct PlayerVoice: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let sheet: PlayerSheetUi
    let model: PlayerStateModel
    @Binding var reciterOpen: Bool

    var body: some View {
        let r = copy.reading
        QhCard(padding: 0) {
            QhValueRow(title: r.reciter, value: sheet.reciterName, icon: "person.wave.2.fill", iconTint: qh.colors.gold) { Track.tap("player_reciter"); reciterOpen = true }
            QhRowDivider()
            QhSwitchRow(
                title: r.readTranslationAfter,
                isOn: Track.bind(Binding(
                    get: { sheet.readTranslation && !sheet.voiceMissing },
                    set: { model.vm.setReadTranslation(on: $0) }
                ), "player_read_translation_after"),
                description: sheet.voiceMissing ? r.voiceMissing : nil,
                icon: "text.bubble.fill", iconTint: qh.colors.gold
            )
            .disabled(sheet.voiceMissing)
        }
    }
}

/// The reciters: the same choice as in the settings (`UiPrefs.setReciter`); it applies to the next ayah that sounds.
private struct PlayerReciterSheet: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    let model: PlayerStateModel

    var body: some View {
        let current = model.sheet.value?.reciterName
        NavigationStack {
            ScrollView {
                VStack(spacing: 0) {
                    ForEach(Reciters.shared.all, id: \.id) { reciter in
                        let name = reciter.name(language: copy.language)
                        HStack {
                            Text(name).qhText({ $0.title2 })
                            Spacer()
                            if name == current { Image(systemName: "checkmark").foregroundStyle(qh.colors.primary).fontWeight(.bold) }
                        }
                        .padding(.horizontal, QhSpacing.screen).frame(minHeight: 56)
                        .pressable(haptic: .segment) { Track.tap("player_set_reciter"); model.vm.setReciter(id: reciter.id) }
                        .accessibilityAddTraits(name == current ? .isSelected : [])
                    }
                }
            }
            .navigationTitle(copy.reading.reciter)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    if #available(iOS 26.0, *) {
                        Button(role: .close) { Track.tap("player_close_3"); dismiss() }
                    } else {
                        Button { Track.tap("player_close_4"); dismiss() } label: { Label(copy.a11y.sheetClose, systemImage: "xmark").labelStyle(.iconOnly) }
                    }
                }
            }
        }
        .presentationDetents([.medium, .large])
        .trackDismiss()
        .presentationDragIndicator(.visible)
    }
}
