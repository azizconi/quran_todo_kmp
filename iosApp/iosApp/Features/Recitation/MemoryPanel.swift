import ComposeApp
import SwiftUI

/// The bottom panel of «По памяти»: the voice pulse, which ayah is read now, the result of the ayah that opened last (no mistakes, or
/// the words that were missed or not exact), and at the end of the passage its result with «Дальше» / «Ещё раз» / «Готово».
struct MemoryPanel: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(Copy.self) private var copy
    let recital: MemoryRecital
    /// Starts the next passage (the same end type) from the ayah after this one; nil at the end of the Quran.
    var onContinue: (() -> Void)?
    /// Plays one ayah with a mistake (only when the session is done).
    var onListen: ((AyahRef) -> Void)?
    /// Starts a new session over only the hard ayahs (Hifz+).
    var onRepeat: (([AyahRef]) -> Void)?
    /// Folds the panel into the floating mic (while it listens).
    var onCollapse: (() -> Void)?

    var body: some View {
        let rv = copy.readerVoice
        let voice = VoiceCopy.of(copy.language)
        QhBottomBar {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                content(rv, voice)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .qhAnimation(QhMotion.gentle, value: recital.state)
        .qhAnimation(QhMotion.gentle, value: recital.lastRevealed)
        .accessibilityElement(children: .contain)
    }

    @ViewBuilder private func content(_ rv: ReaderVoiceCopy, _ voice: VoiceCopy) -> some View {
        switch recital.state {
        case .idle:
            EmptyView()
        case .preparing:
            HStack(spacing: QhSpacing.x2) {
                ProgressView()
                Text(VoiceEngineHost.shared.downloadProgress.map { voice.downloading(Int(($0 * 100).rounded())) } ?? voice.preparing)
                    .qhText({ $0.callout }, color: { $0.inkSecondary })
                Spacer(minLength: 0)
                veilMenu(rv)
            }
            stopButton(rv)
        case .listening, .interrupted:
            HStack(spacing: QhSpacing.x3) {
                pulse
                VStack(alignment: .leading, spacing: 2) {
                    Text(recital.listeningTitle(rv))
                        .qhText({ $0.title2 }).contentTransition(.numericText())
                    if recital.state == .interrupted {
                        Text(voice.interrupted).qhText({ $0.label }, color: { $0.inkSecondary })
                    } else if let last = recital.lastRevealed {
                        resultLine(last, rv).transition(.opacity)
                    }
                }
                Spacer(minLength: 0)
                veilMenu(rv)
            }
            .accessibilityElement(children: .contain)
            HStack(spacing: QhSpacing.x2) {
                stopButton(rv)
                if recital.state == .interrupted {
                    QhButton(rv.resumeAction, variant: .tonal, size: .l, icon: "mic") { Track.tap("memory_resume"); recital.resume() }.fixedSize()
                }
                if let onCollapse, recital.state == .listening {
                    Button { Track.tap("memory_collapse"); onCollapse() } label: {
                        Image(systemName: "chevron.down").qhIcon(18).foregroundStyle(qh.colors.inkSecondary)
                            .frame(minWidth: QhSpacing.minTouch, minHeight: QhSpacing.minTouch)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(rv.collapse)
                }
                // «Подсказка» comes after a quiet moment and goes when the next word is heard.
                if recital.hintReady, recital.state == .listening {
                    QhButton(rv.memoryHint, variant: .tonal, size: .l, icon: "lightbulb") { Track.tap("memory_hint"); recital.hint() }
                        .fixedSize()
                        .transition(.opacity)
                }
            }
            .qhAnimation(QhMotion.gentle, value: recital.hintReady)
        case .micDenied:
            Text(voice.deniedTitle).qhText({ $0.title2 })
            Text(voice.deniedBody).qhText({ $0.callout }, color: { $0.inkSecondary })
            QhButton(voice.openSettings, size: .l, icon: "gearshape", fullWidth: true) { Track.tap("recitation_open_settings");
                if let url = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(url) }
            }
            stopButton(rv)
        case .failed:
            Text(voice.failed).qhText({ $0.callout }, color: { $0.inkSecondary })
            QhButton(rv.againAction, size: .l, icon: "arrow.counterclockwise", fullWidth: true) { Track.tap("recitation_again_action"); recital.again() }
            stopButton(rv)
        case .checking:
            HStack(spacing: QhSpacing.x2) {
                ProgressView()
                Text(rv.memoryChecking).qhText({ $0.callout }, color: { $0.inkSecondary })
            }
        case .done:
            done(rv, voice)
        }
    }

    @ViewBuilder private func done(_ rv: ReaderVoiceCopy, _ voice: VoiceCopy) -> some View {
        let count = recital.mistakeCount
        let hints = recital.hintCount
        HStack(spacing: QhSpacing.x2) {
            HStack(spacing: QhSpacing.x2) {
                Image(systemName: count == 0 ? "checkmark.circle.fill" : "exclamationmark.circle.fill").qhIcon(22)
                    .foregroundStyle(count == 0 ? qh.colors.primary : qh.colors.due).accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 2) {
                    Text(rv.memoryDone).qhText({ $0.title2 })
                    Text(summary(count: count, hints: hints, rv)).qhText({ $0.callout }, color: { $0.inkSecondary })
                }
            }
            .accessibilityElement(children: .combine)
            Spacer(minLength: 0)
            veilMenu(rv)
        }
        // The ayahs with mistakes or hints, at most three lines (the page shows the rest in red and gold); the ones with a mistake can be heard.
        let hard = recital.items.filter { !recital.mistakes($0.ref).isEmpty || !recital.hints($0).isEmpty }
        ForEach(hard.prefix(3), id: \.ref) { item in
            HStack(alignment: .firstTextBaseline, spacing: QhSpacing.x2) {
                resultLine(item.ref, rv)
                Spacer(minLength: 0)
                if !recital.mistakes(item.ref).isEmpty, let onListen {
                    Button { onListen(item.ref) } label: {
                        Label(rv.memoryListen, systemImage: "speaker.wave.2")
                            .qhText({ $0.label.weight("SemiBold") }, color: { $0.primary })
                            .padding(.vertical, 8).contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                }
            }
        }
        // Where the result went (nothing when it was not written).
        if let saved = recital.savedAs {
            Label(saved == .review ? rv.memorySavedLesson : rv.memorySaved, systemImage: "checkmark")
                .qhText({ $0.label }, color: { $0.inkSecondary })
                .accessibilityElement(children: .combine)
        }
        let hardRefs = recital.hardAyahs
        let canContinue = onContinue != nil && recital.next != nil
        let hasHard = !hardRefs.isEmpty && onRepeat != nil
        if hasHard, let onRepeat {
            let locked = !HifzPlusStore.shared.isPlus
            QhButton(rv.memoryRepeatPattern.replacingOccurrences(of: "{n}", with: "\(hardRefs.count)"), size: .l,
                     icon: locked ? "lock" : "arrow.triangle.2.circlepath", fullWidth: true) {
                Track.tap("memory_repeat_hard"); onRepeat(hardRefs)
            }
        }
        if let onContinue, canContinue, !hasHard {
            QhButton(rv.memoryContinue, size: .l, icon: "chevron.forward", fullWidth: true) { Track.tap("recitation_memory_continue"); onContinue() }
        }
        HStack(spacing: QhSpacing.x2) {
            if let onContinue, canContinue, hasHard {
                QhButton(rv.memoryContinue, variant: .tonal, size: .m, fullWidth: true) { Track.tap("recitation_memory_continue"); onContinue() }
            }
            QhButton(rv.againAction, variant: .tonal, size: .m, fullWidth: true) { Track.tap("recitation_again_action_2"); recital.again() }
            QhButton(voice.done, variant: .tonal, size: .m, fullWidth: true) { Track.tap("recitation_done"); recital.stop() }
        }
    }

    /// "No mistakes" / "Mistakes: 3", and "Hints: 2" when there were hints.
    private func summary(count: Int, hints: Int, _ rv: ReaderVoiceCopy) -> String {
        var parts = [count == 0 ? rv.pageClean : rv.pageMistakes(count: Int32(count))]
        if hints > 0 { parts.append(rv.memoryHintsPattern.replacingOccurrences(of: "{n}", with: "\(hints)")) }
        return parts.joined(separator: " · ")
    }

    /// «Как скрыть»: the level of the veil; the Plus ones show a lock without Hifz+ and open the paywall.
    private func veilMenu(_ rv: ReaderVoiceCopy) -> some View {
        let plus = HifzPlusStore.shared.isPlus
        func item(_ level: MemoryVeil, _ title: String, _ track: String) -> some View {
            let locked = level.isPlus && !plus
            return Button { Track.tap(track); recital.chooseVeil(level) } label: {
                Label(title, systemImage: locked ? "lock" : recital.veil == level ? "checkmark" : "circle")
            }
        }
        return Menu {
            Section(rv.memoryVeilTitle) {
                item(.outline, rv.memoryVeilOutline, "memory_veil_outline")
                item(.firstLetters, rv.memoryVeilLetters, "memory_veil_letters")
                item(.blank, rv.memoryVeilBlank, "memory_veil_blank")
            }
        } label: {
            Image(systemName: "eye").qhIcon(17).foregroundStyle(qh.colors.primary)
                .frame(width: 44, height: 44).background(qh.colors.primaryContainer.opacity(0.6), in: Circle())
        }
        .accessibilityLabel(rv.memoryVeilTitle)
    }

    /// "Ayah 4 — no mistakes", or "Ayah 4: missed «…» · not exact «…» · hinted «…»".
    private func resultLine(_ ref: AyahRef, _ rv: ReaderVoiceCopy) -> some View {
        let wrong = recital.mistakes(ref)
        let hinted = recital.hints(ref).sorted()
        let item = recital.items.first { $0.ref == ref }
        let text: String
        if wrong.isEmpty, hinted.isEmpty {
            text = label(ref, rv.memoryClean)
        } else if let texts = item?.texts, !texts.isEmpty {
            func named(_ words: [Int]) -> String {
                words.prefix(3).map { texts.indices.contains($0) ? "«\(texts[$0])»" : "" }.filter { !$0.isEmpty }.joined(separator: " ")
            }
            let missed = wrong.filter(\.missed).map(\.word), other = wrong.filter { !$0.missed }.map(\.word)
            var parts: [String] = []
            if !missed.isEmpty { parts.append("\(rv.memoryMissed) \(named(missed))") }
            if !other.isEmpty { parts.append("\(rv.memoryNotExact) \(named(other))") }
            if !hinted.isEmpty { parts.append("\(rv.memoryHinted) \(named(hinted))") }
            // "Ayah 4: mistakes" gives the head "Ayah 4" (each language puts the number in its own place).
            let head = label(ref, rv.memoryMistakes).components(separatedBy: ":").first ?? ""
            text = head + ": " + parts.joined(separator: " · ")
        } else if wrong.isEmpty {
            text = (label(ref, rv.memoryMistakes).components(separatedBy: ":").first ?? "") + ": " + rv.memoryHinted
        } else {
            text = label(ref, rv.memoryMistakes)
        }
        let bad = !wrong.isEmpty
        let clean = wrong.isEmpty && hinted.isEmpty
        return HStack(alignment: .firstTextBaseline, spacing: 6) {
            Image(systemName: clean ? "checkmark" : bad ? "exclamationmark" : "lightbulb").font(.system(size: 12, weight: .bold))
                .foregroundStyle(clean ? qh.colors.primary : bad ? qh.colors.due : qh.colors.gold).accessibilityHidden(true)
            Text(text).qhText({ $0.label }, color: { clean ? $0.inkSecondary : bad ? $0.due : $0.gold }).lineLimit(2)
        }
    }

    /// A line of the panel for an ayah: "Ayah 4", or "Ayah 2:4" when the passage spans surahs. The strings take a number, so a marker
    /// number stands in for it and is replaced by the label.
    private func label(_ ref: AyahRef, _ make: (Int32) -> String) -> String {
        guard recital.spansSurahs else { return make(Int32(ref.ayah)) }
        let marker: Int32 = 987_654_321
        return make(marker).replacingOccurrences(of: String(marker), with: "\(ref.surah):\(ref.ayah)")
    }

    private var pulse: some View {
        let c = qh.colors
        let halo = reduced ? 0 : CGFloat(recital.level)
        return ZStack {
            Circle().fill(c.primaryContainer).frame(width: 52, height: 52).scaleEffect(1 + halo * 0.35).opacity(0.6)
            Circle().fill(c.primary).frame(width: 44, height: 44)
            Image(systemName: "eye.slash").qhIcon(17).foregroundStyle(c.onPrimary)
        }
        .frame(width: 60, height: 60)
        .animation(reduced ? nil : .easeOut(duration: 0.18), value: recital.level)
        .accessibilityHidden(true)
    }

    private func stopButton(_ rv: ReaderVoiceCopy) -> some View {
        QhButton(rv.stop, variant: .tonal, size: .l, icon: "stop.fill", fullWidth: true) { Track.tap("recitation_stop"); recital.stop() }
    }
}

/// The sheets in front of «По памяти»: the first-time intro and the limit of the free check (then the paywall); and the bookkeeping of
/// the session's phase (the free check is spent when the first word is heard, a haptic when an ayah opens).
struct MemoryRecitalHost: ViewModifier {
    @Environment(Copy.self) private var copy
    let recital: MemoryRecital
    @State private var showPaywall = false

    func body(content: Content) -> some View {
        content
            .onChange(of: recital.session.phase) { _, phase in recital.phaseChanged(phase) }
            .onChange(of: recital.lastRevealed) { _, _ in recital.revealedChanged() }
            .onChange(of: recital.session.shown) { _, _ in recital.wordsChanged() }
            .sheet(isPresented: Binding(get: { recital.prompt == .intro }, set: { if !$0, recital.prompt == .intro { recital.promptDismissed() } })) {
                VoiceIntroSheet(copy: VoiceCopy.of(copy.language), lead: copy.readerVoice.memoryIntro,
                                needsDownload: !VoiceEngineHost.shared.modelIsOnPhone) { recital.introContinued() }
            }
            .hifzPlusLimitSheet(isPresented: Binding(get: { recital.prompt == .limit }, set: { if !$0, recital.prompt == .limit { recital.promptDismissed() } }),
                                showPaywall: $showPaywall)
            .fullScreenCover(isPresented: Binding(get: { showPaywall || recital.paywall }, set: { if !$0 { showPaywall = false; recital.paywall = false } })) { PaywallView() }
    }
}

extension View {
    func memoryRecitalHost(_ recital: MemoryRecital) -> some View { modifier(MemoryRecitalHost(recital: recital)) }
}
