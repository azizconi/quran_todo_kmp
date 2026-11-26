import ComposeApp
import Observation
import SwiftUI

/// "Recite aloud" of the lesson's Recall (IOS_PRO_PLAN 7.3, Hifz+): the microphone checks the ayah being recalled against its phonetic
/// script (`VoiceSession`), the words open in the text as they are said, and at the end the ayah is revealed with the wrong words in red
/// and a suggested answer. The answer itself is still the person's tap; the mistakes follow the existing "Hard" answer into the hard
/// places. One check belongs to one ayah of the session (`position`); a new position drops it.
@MainActor
@Observable
final class LessonVoice {
    let session = VoiceSession()
    private(set) var summary: RecallVoiceSummary?
    /// The words that were found wrong by the final check (kept to colour the revealed text).
    private(set) var finalFlagged: Set<Int> = []
    private(set) var position: Int?
    private(set) var inSurah: Int?
    @ObservationIgnored private var wordCount = 0

    /// The check ended and the ayah can be revealed.
    var isFinished: Bool { session.phase == .finished }

    func begin(surah: Int, inSurah: Int, position: Int, wordCount: Int) {
        reset()
        self.position = position
        self.inSurah = inSurah
        self.wordCount = wordCount
        session.stopsWhenDone = true
        Task {
            await session.start { engine in engine.scripts.ayah(surah: Int32(surah), ayah: Int32(inSurah)) ?? [] }
            if session.phase == .failed, session.words.isEmpty { /* no text: the failed state says so */ }
        }
    }

    /// Stops the microphone and judges; fills `summary` and `finalFlagged`.
    func finish() async {
        await session.stop()
        guard session.phase == .finished, let result = session.result else { return }
        let verdicts = result.judgement.verdicts
        var flagged = Set<Int>()
        for (index, verdict) in verdicts.enumerated() where verdict != .correct { flagged.insert(index) }
        finalFlagged = session.words.count == wordCount ? flagged : []
        summary = RecallVoiceSummary(missed: Int(result.judgement.missed), replaced: Int(result.judgement.replaced),
                                     extra: result.judgement.extras.count)
    }

    func cancel() {
        session.cancel()
        summary = nil
        finalFlagged = []
    }

    func reset() {
        cancel()
        position = nil
        inSurah = nil
    }

    /// The words to open and to flag in the text of the ayah being checked.
    var overlay: RecallVoiceOverlay? {
        guard let inSurah, session.words.count == wordCount, wordCount > 0 else { return nil }
        switch session.phase {
        case .listening, .interrupted:
            var flagged = Set<Int>()
            for (index, mark) in session.marks.enumerated() where mark == .missed || mark == .replaced { flagged.insert(index) }
            return RecallVoiceOverlay(inSurah: inSurah, revealed: Set(0 ..< min(session.shown, wordCount)), flagged: flagged)
        case .finished:
            return RecallVoiceOverlay(inSurah: inSurah, revealed: Set(0 ..< wordCount), flagged: finalFlagged)
        default:
            return nil
        }
    }

    /// The state of the bar.
    func phase(locked: Bool) -> RecallVoice.Phase {
        switch session.phase {
        case .idle: return locked ? .locked : .available
        case .preparing: return .preparing(VoiceEngineHost.shared.downloadProgress)
        case .listening: return .listening
        case .finishing: return .finishing
        case .finished: return .finished
        case .permissionDenied: return .denied
        case .interrupted: return .interrupted
        case .failed: return .failed
        }
    }
}

/// The sheet before the first listening: what the recognition is, that the voice stays on the phone, and the one-time model download.
struct VoiceIntroSheet: View {
    @Environment(\.qh) private var qh
    let copy: VoiceCopy
    let needsDownload: Bool
    let onContinue: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: QhSpacing.x3) {
            Image(systemName: "mic.fill").font(.system(size: 28, weight: .semibold)).foregroundStyle(qh.colors.primary)
                .padding(.top, QhSpacing.x4)
            Text(copy.introTitle).qhText({ $0.title1 })
            Text(copy.introBody).qhText({ $0.body }, color: { $0.inkSecondary })
            if needsDownload {
                Text(copy.introDownload(megabytes: RecitationModel.megabytes)).qhText({ $0.callout }, color: { $0.inkSecondary })
            }
            Spacer(minLength: QhSpacing.x2)
            QhButton(copy.introContinue, size: .l, fullWidth: true, action: onContinue)
        }
        .padding(.horizontal, QhSpacing.screen)
        .padding(.bottom, QhSpacing.x4)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(qh.colors.bg.ignoresSafeArea())
        .presentationDetents([.medium])
        .presentationDragIndicator(.visible)
    }
}

enum VoiceIntro {
    private static let key = "qh.voice.introSeen"
    static var seen: Bool { UserDefaults.standard.bool(forKey: key) }
    static func markSeen() { UserDefaults.standard.set(true, forKey: key) }
}
