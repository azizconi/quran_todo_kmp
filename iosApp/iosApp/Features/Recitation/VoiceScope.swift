import ComposeApp
import Foundation

/// How far a voice session goes (the same four choices for «Текст виден» and «По памяти»): this page, the end of the surah, the end of
/// the juz, or until the person stops it (over the surahs and pages).
enum VoiceScope: String, CaseIterable {
    case page, surah, juz, untilStop

    /// The end of a passage of «По памяти» (it has no open end).
    var memoryEnd: MemoryEnd? {
        switch self {
        case .page: return .page
        case .surah: return .surah
        case .juz: return .juz
        case .untilStop: return nil
        }
    }

    func title(_ rv: ReaderVoiceCopy) -> String {
        switch self {
        case .page: return rv.memoryEndPage
        case .surah: return rv.memoryEndSurah
        case .juz: return rv.memoryEndJuz
        case .untilStop: return rv.untilStop
        }
    }
}

/// The word the voice is on: its index in the ayah's phonetic words, out of `of` words.
struct FollowWord: Equatable {
    let ref: AyahRef
    let index: Int
    let of: Int
}

/// A voice session the screen can ask to stop.
@MainActor
protocol VoiceStoppable: AnyObject {
    var voiceActive: Bool { get }
    func stopVoice()
}

/// One voice session at a time: a session that starts stops the others (instead of every screen keeping its own list of who stops whom).
@MainActor
enum VoiceExclusive {
    private final class Weak {
        weak var value: (any VoiceStoppable)?
        init(_ v: any VoiceStoppable) { value = v }
    }
    private static var sessions: [Weak] = []

    static func register(_ session: any VoiceStoppable) {
        sessions.removeAll { $0.value == nil }
        sessions.append(Weak(session))
    }

    static func claim(_ owner: any VoiceStoppable) {
        for box in sessions {
            if let other = box.value, other !== owner, other.voiceActive { other.stopVoice() }
        }
    }
}

extension ReadAlong: VoiceStoppable {
    var voiceActive: Bool { isActive }
    func stopVoice() { stop() }
}

extension MemoryRecital: VoiceStoppable {
    var voiceActive: Bool { isOn }
    func stopVoice() { stop() }
}
