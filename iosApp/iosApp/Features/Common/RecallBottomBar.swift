import SwiftUI

/// The controls of the lesson's "Recall", in one bottom bar (`RecallBottomBar.kt`, UX26-D), so the answer is always where the thumb is:
///
/// - the ayah is hidden (the text is hidden by default): ONE row «Hint», «Listen», «Recite aloud» and the prominent «Show». At
///   accessibility sizes the row wraps to two: the prominent button on top, the other three as labelled icons under it;
/// - the ayah is shown: the two answers «I remember» / «I slipped»;
/// - every ayah is answered: the result row (when the passage comes back, «Change») and the button `nextLabel`.
///
/// Use it as `.safeAreaInset(edge: .bottom) { RecallBottomBar(...) }`. `result` is the grade about to be written (nil while ayahs are
/// left); `returnDays` says when the passage comes back (nil: leave it out). `onChange` opens the grade sheet, `onNext` writes the grade
/// and goes on; `saving` holds the button. `voiceNote` is said next to «Recite aloud» before the person starts («1 free check a day»).
struct RecallBottomBar: View {
    let host: any RecallActions
    var result: RecallResult?
    var returnDays: Int?
    var onChange: () -> Void = {}
    var nextLabel = ""
    var onNext: () -> Void = {}
    var saving = false
    /// The voice check ("Recite aloud"); nil where the screen has none.
    var voice: RecallVoice?
    /// The limit of the free voice check, said before it is used: «1 free check a day».
    var voiceNote: String?

    var body: some View {
        QhBottomBar {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                if let session = host.session {
                    if let result {
                        ResultBar(host: host, result: result, returnDays: returnDays, onChange: onChange, nextLabel: nextLabel,
                                  onNext: onNext, saving: saving)
                    } else if let voice, voice.takesOver {
                        RecallVoiceBar(voice: voice)
                    } else if session.revealed {
                        AnswerBar(host: host, session: session, voice: voice)
                    } else {
                        HiddenBar(host: host, session: session, voice: voice, voiceNote: voiceNote)
                    }
                }
            }
        }
        .qhAnimation(QhMotion.gentle, value: host.session?.revealed)
        .qhAnimation(QhMotion.gentle, value: result == nil)
    }
}

// MARK: - Every ayah answered

private struct ResultBar: View {
    @Environment(\.qh) private var qh
    let host: any RecallActions
    let result: RecallResult
    let returnDays: Int?
    let onChange: () -> Void
    let nextLabel: String
    let onNext: () -> Void
    let saving: Bool

    var body: some View {
        let copy = host.copy
        HStack(alignment: .center, spacing: QhSpacing.x2) {
            VStack(alignment: .leading, spacing: 0) {
                // The main line is when the passage comes back; the grade is the smaller one under it.
                if let returnDays {
                    Text(copy.returns(days: returnDays)).qhText({ $0.title2 })
                }
                Text(copy.result(result.grade)).qhText({ $0.callout }, color: { $0.inkSecondary })
            }
            Spacer(minLength: 0)
            QhButton(copy.change, variant: .text, size: .m, action: onChange)
        }
        QhButton(nextLabel, loading: saving, fullWidth: true, action: onNext)
            .disabled(saving)
    }
}

// MARK: - The ayah is revealed

private struct AnswerBar: View {
    let host: any RecallActions
    let session: HifzSession
    var voice: RecallVoice?

    var body: some View {
        let copy = host.copy
        if let item = session.current {
            if let voice, let summary = voice.summary {
                RecallVoiceSummaryLine(summary: summary, voice: voice.copy, recall: copy)
            } else {
                QhInlineHint(id: "lesson_grade", text: copy.lessonGradeHint, dismissLabel: copy.dismiss)
            }
            if item.suggestsHard {
                Text(copy.peeked(item.peeks)).qhText({ $0.label }, color: { $0.inkSecondary })
            }
            AnswerPills(host: host, item: item, position: session.index, early: false, voiceHard: voice?.summary?.suggestsHard)
        }
    }
}

// MARK: - The ayah is hidden

private struct HiddenBar: View {
    @Environment(\.dynamicTypeSize) private var typeSize
    let host: any RecallActions
    let session: HifzSession
    var voice: RecallVoice?
    var voiceNote: String?
    @State private var hintOpen = false

    var body: some View {
        let copy = host.copy
        let item = session.current
        let words = item.flatMap { host.words(inSurah: $0.inSurah) }
        let compact = typeSize.isAccessibilitySize
        let hint = QhBarAction(icon: "lightbulb", label: copy.hintTitle, iconOnly: compact) { hintOpen = true }
        let listen = QhBarAction(icon: host.listening ? "pause.fill" : "headphones", label: host.listening ? copy.listenPause : copy.listen,
                                 iconOnly: compact) { host.toggleListen() }
        let show = QhButton(copy.reveal, size: .l, icon: "eye", fullWidth: compact) { host.reveal() }
        if let item, item.suggestsHard {
            Text(copy.peeked(item.peeks)).qhText({ $0.label }, color: { $0.inkSecondary })
        }
        if voice != nil, let voiceNote {
            Text(voiceNote).qhText({ $0.label }, color: { $0.inkSecondary })
        }
        if compact {
            // Accessibility sizes: the main button on top, the others as labelled icons under it.
            show
            HStack(spacing: QhSpacing.x2) {
                hint
                listen
                if let voice { voiceAction(voice, iconOnly: true) }
            }
        } else {
            HStack(spacing: QhSpacing.x2) {
                hint
                listen
                if let voice { voiceAction(voice, iconOnly: false) }
                show
            }
        }
        Color.clear.frame(height: 0).qhHintSheet(isPresented: $hintOpen, host: host, ayahWords: words)
    }

    private func voiceAction(_ voice: RecallVoice, iconOnly: Bool) -> QhBarAction {
        QhBarAction(icon: "mic", label: voice.copy.reciteAloud, badge: voice.phase == .locked ? voice.copy.plusBadge : nil, iconOnly: iconOnly) {
            voice.onStart()
        }
    }
}

/// A quiet action of a bottom bar: the icon over a short name, at least 56 high, on the system button styles (glass inside a
/// `QhBottomBar` on iOS 26). `iconOnly` (accessibility sizes) keeps the name for VoiceOver only.
struct QhBarAction: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhInBar) private var inBar
    let icon: String
    let label: String
    var badge: String?
    var iconOnly = false
    let action: () -> Void

    var body: some View {
        let button = Button {
            QhHaptics.shared.perform(.segment)
            action()
        } label: {
            VStack(spacing: 2) {
                Image(systemName: icon).qhIcon(17, weight: .semibold)
                if !iconOnly {
                    Text(label).qhText({ $0.label }, color: { _ in qh.colors.primary }).lineLimit(2).multilineTextAlignment(.center)
                    if let badge {
                        Text(badge).qhText({ $0.label }, color: { $0.gold }).lineLimit(1)
                    }
                }
            }
            .frame(maxWidth: .infinity, minHeight: 56)
        }
        .tint(qh.colors.primary)
        .buttonBorderShape(.roundedRectangle(radius: 16))
        .accessibilityLabel(badge.map { "\(label), \($0)" } ?? label)
        if #available(iOS 26.0, *), inBar {
            button.buttonStyle(.glass)
        } else {
            button.buttonStyle(.bordered)
        }
    }
}
