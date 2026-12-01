import ComposeApp
import SwiftUI

/// The bottom panel of «По памяти»: the voice pulse, which ayah is read now, the result of the ayah that opened last (no mistakes, or
/// the words that were missed or not exact), and at the end of the page its result with «Следующая страница» / «Ещё раз» / «Готово».
struct MemoryPanel: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(Copy.self) private var copy
    let recital: MemoryRecital
    /// Turns to the next page and starts there (nil on the last page).
    var onNextPage: (() -> Void)?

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
            }
            stopButton(rv)
        case .listening, .interrupted:
            HStack(spacing: QhSpacing.x3) {
                pulse
                VStack(alignment: .leading, spacing: 2) {
                    Text(recital.current.map { rv.memoryListening(ayah: Int32($0.ref.ayah)) } ?? rv.memoryMode)
                        .qhText({ $0.title2 }).contentTransition(.numericText())
                    if recital.state == .interrupted {
                        Text(voice.interrupted).qhText({ $0.label }, color: { $0.inkSecondary })
                    } else if let last = recital.lastRevealed {
                        resultLine(last, rv).transition(.opacity)
                    }
                }
                Spacer(minLength: 0)
            }
            .accessibilityElement(children: .combine)
            stopButton(rv)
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
        case .pageDone:
            pageDone(rv, voice)
        }
    }

    @ViewBuilder private func pageDone(_ rv: ReaderVoiceCopy, _ voice: VoiceCopy) -> some View {
        let count = recital.mistakeCount
        HStack(spacing: QhSpacing.x2) {
            Image(systemName: count == 0 ? "checkmark.circle.fill" : "exclamationmark.circle.fill").qhIcon(22)
                .foregroundStyle(count == 0 ? qh.colors.primary : qh.colors.due).accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(rv.pageDone).qhText({ $0.title2 })
                Text(count == 0 ? rv.pageClean : rv.pageMistakes(count: Int32(count))).qhText({ $0.callout }, color: { $0.inkSecondary })
            }
        }
        .accessibilityElement(children: .combine)
        // The ayahs with mistakes, at most three lines (the page shows the rest in red).
        let wrong = recital.items.filter { !recital.mistakes($0.ref).isEmpty }
        ForEach(wrong.prefix(3), id: \.ref) { item in resultLine(item.ref, rv) }
        if let onNextPage {
            QhButton(rv.nextPageAction, size: .l, icon: "chevron.forward", fullWidth: true, action: onNextPage)
        }
        HStack(spacing: QhSpacing.x2) {
            QhButton(rv.againAction, variant: .tonal, size: .m, fullWidth: true) { Track.tap("recitation_again_action_2"); recital.again() }
            QhButton(voice.done, variant: .tonal, size: .m, fullWidth: true) { Track.tap("recitation_done"); recital.stop() }
        }
    }

    /// "Ayah 4 — no mistakes", or "Ayah 4: missed «…» · not exact «…»".
    private func resultLine(_ ref: AyahRef, _ rv: ReaderVoiceCopy) -> some View {
        let wrong = recital.mistakes(ref)
        let item = recital.items.first { $0.ref == ref }
        let text: String
        if wrong.isEmpty {
            text = rv.memoryClean(ayah: Int32(ref.ayah))
        } else if let texts = item?.texts, !texts.isEmpty {
            func named(_ list: [MemoryRecital.Mistake]) -> String {
                list.prefix(3).map { texts.indices.contains($0.word) ? "«\(texts[$0.word])»" : "" }.filter { !$0.isEmpty }.joined(separator: " ")
            }
            let missed = wrong.filter(\.missed), other = wrong.filter { !$0.missed }
            var parts: [String] = []
            if !missed.isEmpty { parts.append("\(rv.memoryMissed) \(named(missed))") }
            if !other.isEmpty { parts.append("\(rv.memoryNotExact) \(named(other))") }
            // "Ayah 4: mistakes" gives the head "Ayah 4" (each language puts the number in its own place).
            let head = rv.memoryMistakes(ayah: Int32(ref.ayah)).components(separatedBy: ":").first ?? ""
            text = head + ": " + parts.joined(separator: " · ")
        } else {
            text = rv.memoryMistakes(ayah: Int32(ref.ayah))
        }
        return HStack(alignment: .firstTextBaseline, spacing: 6) {
            Image(systemName: wrong.isEmpty ? "checkmark" : "exclamationmark").font(.system(size: 12, weight: .bold))
                .foregroundStyle(wrong.isEmpty ? qh.colors.primary : qh.colors.due).accessibilityHidden(true)
            Text(text).qhText({ $0.label }, color: { wrong.isEmpty ? $0.inkSecondary : $0.due }).lineLimit(2)
        }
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
/// the session's phase (the free check is spent when the microphone is on, a haptic when an ayah opens).
struct MemoryRecitalHost: ViewModifier {
    @Environment(Copy.self) private var copy
    let recital: MemoryRecital
    @State private var showPaywall = false

    func body(content: Content) -> some View {
        content
            .onChange(of: recital.session.phase) { _, phase in recital.phaseChanged(phase) }
            .onChange(of: recital.lastRevealed) { _, _ in recital.revealedChanged() }
            .sheet(isPresented: Binding(get: { recital.prompt == .intro }, set: { if !$0, recital.prompt == .intro { recital.promptDismissed() } })) {
                VoiceIntroSheet(copy: VoiceCopy.of(copy.language), lead: copy.readerVoice.memoryIntro,
                                needsDownload: !VoiceEngineHost.shared.modelIsOnPhone) { recital.introContinued() }
            }
            .hifzPlusLimitSheet(isPresented: Binding(get: { recital.prompt == .limit }, set: { if !$0, recital.prompt == .limit { recital.promptDismissed() } }),
                                showPaywall: $showPaywall)
            .fullScreenCover(isPresented: $showPaywall) { PaywallView() }
    }
}

extension View {
    func memoryRecitalHost(_ recital: MemoryRecital) -> some View { modifier(MemoryRecitalHost(recital: recital)) }
}
