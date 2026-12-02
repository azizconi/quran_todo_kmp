import SwiftUI

// The voice check of the recall ("Recite aloud", Hifz+): what the screen that owns it (the lesson) hands to the recall components. The
// components draw; the owner (`LessonVoice`) runs the microphone and the engine.

/// What the voice check of the ayah being recalled shows in the text: the words the reciter has said (open) and the words the final
/// check found wrong (flagged, in the "due" colour).
struct RecallVoiceOverlay: Equatable {
    var inSurah: Int
    var revealed: Set<Int> = []
    var flagged: Set<Int> = []
}

/// The summary of a finished check of one ayah.
struct RecallVoiceSummary: Equatable {
    var missed: Int
    var replaced: Int
    var extra: Int
    var errors: Int { missed + replaced + extra }
    /// The answer the check suggests: "Hard" with a mistake, "I remember" without (the person still taps it).
    var suggestsHard: Bool { errors > 0 }
}

/// What the bar of the recall shows of the voice check, and the calls it makes.
struct RecallVoice {
    enum Phase: Equatable {
        /// The microphone button is on offer.
        case available
        /// The same, but Hifz+ is needed: the button carries the Hifz+ mark and opens the paywall.
        case locked
        /// The model downloads (progress 0...1) or loads.
        case preparing(Double?)
        case listening
        case finishing
        case finished
        case denied
        case failed
        case interrupted
    }

    var phase: Phase
    var shown = 0
    var total = 0
    var level: Float = 0
    var summary: RecallVoiceSummary?
    var copy: VoiceCopy
    /// A line under the mic button before it starts ("1 a day is free"): the limit is told first, not after the person has read.
    var note: String?
    /// What to do about a red word: "Tap a red word you read right" (after the check).
    var redWordHint: String?
    var onStart: () -> Void = {}
    var onStop: () -> Void = {}
    var onCancel: () -> Void = {}
    var onOpenSettings: () -> Void = {}

    /// The voice bar takes the place of "Reveal" while it listens (and while it says why it cannot).
    var takesOver: Bool {
        switch phase {
        case .available, .locked, .finished: return false
        default: return true
        }
    }
}

/// The bar of the voice check: one clear state at a time (preparing, listening, finishing, or what went wrong).
struct RecallVoiceBar: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let voice: RecallVoice

    var body: some View {
        let t = voice.copy
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            switch voice.phase {
            case let .preparing(progress):
                HStack(spacing: QhSpacing.x2) {
                    ProgressView()
                    Text(progress.map { t.downloading(Int(($0 * 100).rounded())) } ?? t.preparing)
                        .qhText({ $0.callout }, color: { $0.inkSecondary })
                }
                cancelButton(t)
            case .listening:
                listening(t)
            case .finishing:
                HStack(spacing: QhSpacing.x2) {
                    ProgressView()
                    Text(t.checking).qhText({ $0.callout }, color: { $0.inkSecondary })
                }
            case .denied:
                Text(t.deniedTitle).qhText({ $0.title2 })
                Text(t.deniedBody).qhText({ $0.callout }, color: { $0.inkSecondary })
                QhButton(t.openSettings, size: .l, icon: "gearshape", fullWidth: true, action: { Track.tap("common_open_settings"); voice.onOpenSettings() })
                cancelButton(t)
            case .failed:
                Text(t.failed).qhText({ $0.callout }, color: { $0.inkSecondary })
                QhButton(t.tryAgain, size: .l, icon: "arrow.clockwise", fullWidth: true, action: { Track.tap("common_try_again"); voice.onStart() })
                cancelButton(t)
            case .interrupted:
                Text(t.interrupted).qhText({ $0.callout }, color: { $0.inkSecondary })
                QhButton(t.done, size: .l, icon: "checkmark", fullWidth: true, action: { Track.tap("common_done"); voice.onStop() })
                cancelButton(t)
            default:
                EmptyView()
            }
        }
        .accessibilityElement(children: .contain)
    }

    private func listening(_ t: VoiceCopy) -> some View {
        let done = voice.total > 0 && voice.shown >= voice.total
        return VStack(alignment: .leading, spacing: QhSpacing.x2) {
            HStack(spacing: QhSpacing.x3) {
                pulse
                VStack(alignment: .leading, spacing: 2) {
                    Text(done ? t.heardAll : t.listening).qhText({ $0.title2 })
                    Text(t.wordsReached(voice.shown, of: voice.total)).qhText({ $0.callout }, color: { $0.inkSecondary })
                        .contentTransition(.numericText())
                }
                Spacer(minLength: 0)
            }
            .accessibilityElement(children: .combine)
            .accessibilityLabel("\(t.listening) \(t.wordsReached(voice.shown, of: voice.total))")
            if voice.shown == 0 {
                Text(t.listeningHint).qhText({ $0.label }, color: { $0.inkSecondary })
            }
            QhButton(t.done, size: .l, icon: "checkmark", fullWidth: true, action: { Track.tap("common_done_2"); voice.onStop() })
            cancelButton(t)
        }
    }

    /// The "I hear you" mark: a round mic whose halo follows the loudness of the voice (still with reduced motion).
    private var pulse: some View {
        let c = qh.colors
        let halo = reduced ? 0 : CGFloat(voice.level)
        return ZStack {
            Circle().fill(c.primaryContainer).frame(width: 52, height: 52)
                .scaleEffect(1 + halo * 0.35)
                .opacity(0.6)
            Circle().fill(c.primary).frame(width: 44, height: 44)
            Image(systemName: "mic.fill").font(.system(size: 18, weight: .semibold)).foregroundStyle(c.onPrimary)
        }
        .frame(width: 60, height: 60)
        .animation(reduced ? nil : .easeOut(duration: 0.18), value: voice.level)
        .accessibilityHidden(true)
    }

    private func cancelButton(_ t: VoiceCopy) -> some View {
        Text(t.cancel)
            .qhText({ $0.label }, color: { $0.primary })
            .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch)
            .pressable(shape: Capsule(), action: { Track.tap("common_on_cancel"); voice.onCancel() })
            .accessibilityLabel(t.cancel)
    }
}

/// The line the finished voice check puts above the answers: what it heard and what it suggests.
struct RecallVoiceSummaryLine: View {
    @Environment(\.qh) private var qh
    let summary: RecallVoiceSummary
    let voice: VoiceCopy
    let recall: RecallCopy
    /// Under the line, when words are red: tap one you read right to clear it.
    var redWordHint: String?

    var body: some View {
        let answer = summary.suggestsHard ? recall.hardMark : recall.remembered
        let c = qh.colors
        VStack(alignment: .leading, spacing: 2) {
            HStack(spacing: 6) {
                Image(systemName: summary.suggestsHard ? "exclamationmark.circle" : "checkmark.circle")
                    .foregroundStyle(summary.suggestsHard ? c.due : c.primary)
                Text(summary.suggestsHard
                     ? voice.mistakes(missed: summary.missed, replaced: summary.replaced, extra: summary.extra)
                     : voice.resultClean(answer))
                    .qhText({ $0.callout })
            }
            if summary.suggestsHard {
                Text(voice.suggestion(answer)).qhText({ $0.label }, color: { $0.inkSecondary })
            }
            if let redWordHint, summary.errors > 0 {
                Text(redWordHint).qhText({ $0.label }, color: { $0.inkSecondary })
            }
        }
        .accessibilityElement(children: .combine)
    }
}
