import AVFoundation
import Foundation

/// How one reading of a translation ended.
enum FeedSpeechResult { case done, stopped, voiceMissing, failed }

/// "Listen to the translation": the system voice of the phone (AVSpeechSynthesizer, on the device) reads the translation of one ayah.
/// One reading at a time; `speak` returns when it ended, was stopped, or could not start.
@MainActor
final class FeedSpeech: NSObject, AVSpeechSynthesizerDelegate {
    private let synthesizer = AVSpeechSynthesizer()
    private var continuation: CheckedContinuation<FeedSpeechResult, Never>?
    /// The utterance whose end is awaited: a late callback of an earlier, stopped one must not end the next reading.
    private var awaited: ObjectIdentifier?

    override init() {
        super.init()
        synthesizer.delegate = self
    }

    /// The BCP-47 tag the voice is looked up by, for a language of the translation (the Kotlin `AppLanguage` name: RU, EN, TG, UZ, TR).
    static func tag(of language: String) -> String {
        switch language.uppercased() {
        case "RU": return "ru"
        case "TG": return "tg"
        case "UZ": return "uz"
        case "TR": return "tr"
        default: return "en"
        }
    }

    /// A voice that speaks the language, or nil when the phone has none (Tajik usually has none).
    static func voice(for tag: String) -> AVSpeechSynthesisVoice? {
        let voices = AVSpeechSynthesisVoice.speechVoices().filter { $0.language.lowercased().hasPrefix(tag.lowercased()) }
        return voices.max { $0.quality.rawValue < $1.quality.rawValue }
    }

    func speak(_ text: String, languageTag: String) async -> FeedSpeechResult {
        stop()
        guard let voice = Self.voice(for: languageTag) else { return .voiceMissing }
        // The voice goes on with the screen locked and next to the other audio of the app.
        try? AVAudioSession.sharedInstance().setCategory(.playback, mode: .spokenAudio, options: [])
        try? AVAudioSession.sharedInstance().setActive(true)
        let utterance = AVSpeechUtterance(string: text)
        utterance.voice = voice
        return await withCheckedContinuation { continuation in
            self.continuation = continuation
            self.awaited = ObjectIdentifier(utterance)
            synthesizer.speak(utterance)
        }
    }

    func stop() {
        if synthesizer.isSpeaking { synthesizer.stopSpeaking(at: .immediate) }
        finish(.stopped)
    }

    private func finish(_ result: FeedSpeechResult) {
        guard let continuation else { return }
        self.continuation = nil
        awaited = nil
        continuation.resume(returning: result)
    }

    nonisolated func speechSynthesizer(_ synthesizer: AVSpeechSynthesizer, didFinish utterance: AVSpeechUtterance) {
        let id = ObjectIdentifier(utterance)
        Task { @MainActor in if self.awaited == id { self.finish(.done) } }
    }

    nonisolated func speechSynthesizer(_ synthesizer: AVSpeechSynthesizer, didCancel utterance: AVSpeechUtterance) {
        let id = ObjectIdentifier(utterance)
        Task { @MainActor in if self.awaited == id { self.finish(.stopped) } }
    }
}
