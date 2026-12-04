import ComposeApp
import Observation
import SwiftUI

/// The voice check of one ayah ("Recite aloud" of the lesson's Recall, and "Check yourself by voice" in the reader's check mode,
/// IOS_PRO_PLAN 7.3): the microphone checks the ayah being recalled against its phonetic script (`VoiceSession`), the words open in
/// the text as they are said, and at the end the ayah is revealed with the wrong words in red and a suggested answer. The answer itself
/// is still the person's tap; the mistakes follow the existing "Hard" answer into the hard places. One check belongs to one ayah of the
/// session (`position`); a new position drops it. A red word that is a false mistake is cleared by one tap (`clear`), and then it does
/// not count.
@MainActor
@Observable
final class VoiceCheck {
    let session = VoiceSession()
    private(set) var summary: RecallVoiceSummary?
    /// The words that were found wrong by the final check (kept to colour the revealed text), less the ones the person cleared.
    private(set) var finalFlagged: Set<Int> = []
    private(set) var position: Int?
    private(set) var inSurah: Int?
    @ObservationIgnored private var wordCount = 0
    @ObservationIgnored private var verdicts: [WordVerdict] = []
    @ObservationIgnored private var extras = 0
    @ObservationIgnored private var cleared: Set<Int> = []

    /// The check ended and the ayah can be revealed.
    var isFinished: Bool { session.phase == .finished }

    func begin(surah: Int, inSurah: Int, position: Int, wordCount: Int) {
        reset()
        self.position = position
        self.inSurah = inSurah
        self.wordCount = wordCount
        session.stopsWhenDone = true
        #if DEBUG
        // DEBUG screenshots: `-qhDemoState check` shows 60 % of the ayah's words said, one of them wrong, and nothing listens.
        if DemoState.isOn(.check), wordCount > 0 {
            let shown = max(1, wordCount * 3 / 5)
            var marks = [LiveMark](repeating: .correct, count: shown)
            if shown > 2 { marks[shown / 2] = .replaced }
            session.debugFreeze(words: Array(repeating: "x", count: wordCount), shown: shown, marks: marks)
            return
        }
        #endif
        Task {
            await session.start { engine in engine.scripts.ayah(surah: Int32(surah), ayah: Int32(inSurah)) ?? [] }
            if session.phase == .failed, session.words.isEmpty { /* no text: the failed state says so */ }
        }
    }

    /// Stops the microphone and judges; fills `summary` and `finalFlagged`.
    func finish() async {
        await session.stop()
        guard session.phase == .finished, let result = session.result else { return }
        verdicts = result.judgement.verdicts
        extras = result.judgement.extras.count
        cleared = []
        rebuild()
    }

    /// "I read it right": the red word `index` is a false mistake; it turns plain and is not counted.
    func clear(word index: Int) {
        guard finalFlagged.contains(index) else { return }
        cleared.insert(index)
        rebuild()
    }

    private func rebuild() {
        var flagged = Set<Int>()
        var missed = 0, replaced = 0
        for (index, verdict) in verdicts.enumerated() where verdict != .correct && !cleared.contains(index) {
            flagged.insert(index)
            if verdict == .missed { missed += 1 } else if verdict == .replaced { replaced += 1 }
        }
        finalFlagged = session.words.count == wordCount ? flagged : []
        summary = RecallVoiceSummary(missed: missed, replaced: replaced, extra: extras)
    }

    func cancel() {
        session.cancel()
        summary = nil
        finalFlagged = []
        verdicts = []
        cleared = []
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

/// The name the lesson uses (the type moved to the Recitation feature in UX26-F).
typealias LessonVoice = VoiceCheck

/// The sheet before the first listening: what the recognition is, that the voice stays on the phone, and the one-time model download.
struct VoiceIntroSheet: View {
    @Environment(\.qh) private var qh
    let copy: VoiceCopy
    /// One line before the explanation: what this feature does ("Follow my reading": you read, the highlight follows).
    var lead: String?
    /// Replaces the general explanation, which speaks to the reader ("listens while you recite"), e.g. for «Listen to the imam».
    var bodyText: String? = nil
    let needsDownload: Bool
    let onContinue: () -> Void

    var body: some View {
        ScrollView {
          VStack(alignment: .leading, spacing: QhSpacing.x3) {
            Image(systemName: "mic.fill").qhIcon(28).foregroundStyle(qh.colors.primary)
                .padding(.top, QhSpacing.x4)
            Text(copy.introTitle).qhText({ $0.title1 })
            if let lead { Text(lead).qhText({ $0.body }) }
            // Never cut with "…" (it was, in the medium detent): the lines grow, the sheet scrolls.
            Text(bodyText ?? copy.introBody).qhText({ $0.body }, color: { $0.inkSecondary })
                .fixedSize(horizontal: false, vertical: true)
            if needsDownload {
                Text(copy.introDownload(megabytes: RecitationModel.megabytes)).qhText({ $0.callout }, color: { $0.inkSecondary })
            }
            Spacer(minLength: QhSpacing.x2)
            QhButton(copy.introContinue, size: .l, fullWidth: true, action: onContinue)
          }
          .padding(.horizontal, QhSpacing.screen)
          .padding(.bottom, QhSpacing.x4)
          .frame(maxWidth: .infinity, alignment: .leading)
        }
        .qhListColumn()
        .background(qh.colors.bg.ignoresSafeArea())
        .presentationDetents([.medium, .large])
        .trackDismiss()
        .presentationDragIndicator(.visible)
    }
}

enum VoiceIntro {
    private static let key = "qh.voice.introSeen"
    static var seen: Bool { UserDefaults.standard.bool(forKey: key) }
    static func markSeen() { UserDefaults.standard.set(true, forKey: key) }
}
