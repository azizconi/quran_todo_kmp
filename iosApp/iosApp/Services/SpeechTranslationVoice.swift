import AVFoundation
import ComposeApp
import Foundation

/// «После аята читать перевод» on iOS: the system voice of the phone (`AVSpeechSynthesizer`, on the device) reads the translation of an ayah
/// exactly as it is stored. The shared layer (`IosTranslationVoice`) calls it through the callback protocol `IosSpeechBackend`; it is
/// registered once in `ServicesBootstrap.register()`. One reading at a time; `stop()` cuts the reading short and answers `false`.
final class SpeechTranslationVoice: NSObject, IosSpeechBackend, AVSpeechSynthesizerDelegate {
    static let shared = SpeechTranslationVoice()

    private let synthesizer = AVSpeechSynthesizer()
    private var onDone: ((Bool) -> Void)?
    /// The utterance whose end is awaited: a late callback of an earlier, stopped one must not end the next reading.
    private var awaited: ObjectIdentifier?

    private override init() {
        super.init()
        synthesizer.delegate = self
    }

    /// A voice that speaks the language (BCP-47 tag: ru, en, tg, uz, tr), the best one the phone has; nil when there is none (Tajik usually).
    private func voice(for tag: String) -> AVSpeechSynthesisVoice? {
        let prefix = tag.lowercased()
        return AVSpeechSynthesisVoice.speechVoices()
            .filter { $0.language.lowercased().hasPrefix(prefix) }
            .max { $0.quality.rawValue < $1.quality.rawValue }
    }

    func available(languageTag: String) -> Bool { voice(for: languageTag) != nil }

    func speak(text: String, languageTag: String, onDone: @escaping (KotlinBoolean) -> Void) {
        DispatchQueue.main.async { [self] in
            stopNow()
            guard let voice = voice(for: languageTag) else { onDone(KotlinBoolean(bool: false)); return }
            // The voice goes on with the screen locked and next to the recitation of the app.
            try? AVAudioSession.sharedInstance().setCategory(.playback, mode: .spokenAudio, options: [])
            try? AVAudioSession.sharedInstance().setActive(true)
            let utterance = AVSpeechUtterance(string: text)
            utterance.voice = voice
            self.onDone = { ok in onDone(KotlinBoolean(bool: ok)) }
            awaited = ObjectIdentifier(utterance)
            synthesizer.speak(utterance)
        }
    }

    func stop() {
        DispatchQueue.main.async { [self] in stopNow() }
    }

    private func stopNow() {
        if synthesizer.isSpeaking { synthesizer.stopSpeaking(at: .immediate) }
        finish(false)
    }

    private func finish(_ ok: Bool) {
        guard let done = onDone else { return }
        onDone = nil
        awaited = nil
        done(ok)
    }

    func speechSynthesizer(_ synthesizer: AVSpeechSynthesizer, didFinish utterance: AVSpeechUtterance) {
        let id = ObjectIdentifier(utterance)
        DispatchQueue.main.async { [self] in if awaited == id { finish(true) } }
    }

    func speechSynthesizer(_ synthesizer: AVSpeechSynthesizer, didCancel utterance: AVSpeechUtterance) {
        let id = ObjectIdentifier(utterance)
        DispatchQueue.main.async { [self] in if awaited == id { finish(false) } }
    }
}
