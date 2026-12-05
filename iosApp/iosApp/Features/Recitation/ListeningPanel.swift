import ComposeApp
import SwiftUI

/// The bottom panel of "Follow my reading" (UX26-F): it replaces the player dock while the voice is on. It shows the level of the voice
/// (the "I hear you" pulse), what is being read, «Стоп», and what to do when something is wrong: the model is downloading, the
/// microphone was taken, it is not allowed, or the surah is done. After six seconds without a new word it says to read louder. The
/// (i) button tells the honest line: words, not tajweed; a quiet room; not a teacher.
///
/// Use it as `.safeAreaInset(edge: .bottom) { ListeningPanel(...) }`; it sits in a `QhBottomBar`.
struct ListeningPanel: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(Copy.self) private var copy
    let readAlong: ReadAlong
    /// The next surah, when there is one (nil on the last surah).
    var onNextSurah: (() -> Void)?
    @State private var info = false

    var body: some View {
        let rv = copy.readerVoice
        let voice = VoiceCopy.of(copy.language)
        QhBottomBar {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                content(rv, voice)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .qhAnimation(QhMotion.gentle, value: readAlong.state)
        .qhAnimation(QhMotion.gentle, value: readAlong.quiet)
        .qhAnimation(QhMotion.gentle, value: readAlong.locating)
        .qhAnimation(QhMotion.gentle, value: readAlong.fellBack)
        .accessibilityElement(children: .contain)
        .alert(rv.followInfoLabel, isPresented: $info) {
            Button(voice.done, role: .cancel) { Track.tap("recitation_done");}
        } message: {
            Text(rv.followInfo)
        }
    }

    @ViewBuilder private func content(_ rv: ReaderVoiceCopy, _ voice: VoiceCopy) -> some View {
        switch readAlong.state {
        case .idle:
            EmptyView()
        case .preparing:
            HStack(spacing: QhSpacing.x2) {
                ProgressView()
                Text(VoiceEngineHost.shared.downloadProgress.map { voice.downloading(Int(($0 * 100).rounded())) } ?? voice.preparing)
                    .qhText({ $0.callout }, color: { $0.inkSecondary })
            }
            stopButton(rv)
        case .listening:
            listening(rv, voice)
        case .interrupted:
            Text(voice.interrupted).qhText({ $0.callout }, color: { $0.inkSecondary })
            QhButton(rv.resumeAction, size: .l, icon: "mic", fullWidth: true) { Track.tap("recitation_resume_action"); readAlong.resume() }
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
            stopButton(rv)
        case .surahDone:
            HStack(spacing: QhSpacing.x2) {
                Image(systemName: "checkmark.circle.fill").qhIcon(22).foregroundStyle(qh.colors.primary).accessibilityHidden(true)
                Text(readAlong.scope == .surah ? rv.surahDone : rv.memoryDone).qhText({ $0.title2 })
            }
            if let onNextSurah, readAlong.scope == .surah {
                QhButton(rv.nextSurahAction, size: .l, icon: "chevron.forward", fullWidth: true, action: onNextSurah)
            }
            QhButton(voice.done, variant: .tonal, size: .l, fullWidth: true) { Track.tap("recitation_done_2"); readAlong.stop() }
        }
    }

    private func listening(_ rv: ReaderVoiceCopy, _ voice: VoiceCopy) -> some View {
        // While the app works out where the person is reading it says so (short words), then it names the ayah.
        let title = readAlong.locating ? voice.locating : rv.listening(ayah: Int32(readAlong.ayah))
        return VStack(alignment: .leading, spacing: QhSpacing.x2) {
            HStack(spacing: QhSpacing.x3) {
                pulse
                VStack(alignment: .leading, spacing: 2) {
                    Text(title).qhText({ $0.title2 }).contentTransition(.numericText())
                    if let hint = readAlong.hint(rv) {
                        Text(hint).qhText({ $0.label }, color: { $0.inkSecondary }).transition(.opacity)
                    }
                }
                Spacer(minLength: 0)
                infoButton(rv)
            }
            .accessibilityElement(children: .combine)
            .accessibilityLabel(title)
            stopButton(rv)
        }
    }

    /// The "I hear you" mark: a round mic whose halo follows the loudness of the voice (still with reduced motion).
    private var pulse: some View {
        let c = qh.colors
        let halo = reduced ? 0 : CGFloat(readAlong.level)
        return ZStack {
            Circle().fill(c.primaryContainer).frame(width: 52, height: 52).scaleEffect(1 + halo * 0.35).opacity(0.6)
            Circle().fill(c.primary).frame(width: 44, height: 44)
            Image(systemName: "mic.fill").qhIcon(18).foregroundStyle(c.onPrimary)
        }
        .frame(width: 60, height: 60)
        .animation(reduced ? nil : .easeOut(duration: 0.18), value: readAlong.level)
        .accessibilityHidden(true)
    }

    private func infoButton(_ rv: ReaderVoiceCopy) -> some View {
        Button { Track.tap("recitation_info"); info = true } label: {
            Image(systemName: "info.circle").qhIcon(20).foregroundStyle(qh.colors.inkSecondary)
                .frame(minWidth: QhSpacing.minTouch, minHeight: QhSpacing.minTouch)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(rv.followInfoLabel)
    }

    private func stopButton(_ rv: ReaderVoiceCopy) -> some View {
        QhButton(rv.stop, variant: .tonal, size: .l, icon: "stop.fill", fullWidth: true) { Track.tap("recitation_stop"); readAlong.stop() }
    }
}

/// The sheet before the first reading along (what it does, the privacy line, the model download), once, from every entry.
struct ReadAlongHost: ViewModifier {
    @Environment(Copy.self) private var copy
    let readAlong: ReadAlong

    func body(content: Content) -> some View {
        content.sheet(isPresented: Binding(get: { readAlong.introPending }, set: { if !$0 { readAlong.introDismissed() } })) {
            VoiceIntroSheet(copy: VoiceCopy.of(copy.language), lead: copy.readerVoice.followIntro,
                            needsDownload: !VoiceEngineHost.shared.modelIsOnPhone) { readAlong.introContinued() }
        }
    }
}

extension View {
    func readAlongHost(_ readAlong: ReadAlong) -> some View { modifier(ReadAlongHost(readAlong: readAlong)) }
}
