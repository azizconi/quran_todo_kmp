import AVFoundation
import ComposeApp
import Foundation

extension Notification.Name {
    /// Posted (from the engine queue) when the phoneme model failed twice in a row: the microphone loop ends in its `failed` state.
    static let recitationHearingFailed = Notification.Name("RecitationHearingFailed")
}

/// The recitation engine on iOS (IOS_PRO_PLAN 6.7): glues the shared Kotlin logic (`LogMel`, `PhonemeHearing`, `LiveFollower`,
/// `RecitationBench` in `common/voice/`) to ONNX Runtime (`OnnxHearing`) and the microphone (`RecitationAudioCapture`).
/// No UI and no gating here; the debug screen and the bench are in `Features/Debug/`.
final class RecitationEngine {
    enum Failure: Error, LocalizedError {
        case noRuntime, noResource(String), badWav(String)
        var errorDescription: String? {
            switch self {
            case .noRuntime: return "ONNX Runtime is not linked into this build (run scripts/fetch_onnxruntime_ios.sh)"
            case .noResource(let name): return "missing resource \(name)"
            case .badWav(let why): return "wav: \(why)"
            }
        }
    }

    let hearing: PhonemeHearing
    let scripts: PhoneticScripts
    private let model: Hearing

    /// Loads the mel filters and the phonetic script from the bundle and the model from `RecitationModel.available()`.
    init(modelPath: String) throws {
        #if canImport(OnnxRuntimeC)
        model = try OnnxHearing(modelPath: modelPath)
        #else
        throw Failure.noRuntime
        #endif
        scripts = try Self.loadScripts()
        hearing = PhonemeHearing(hearing: model, mel: LogMel(filters: try Self.melFilters()))
    }

    /// The Whisper mel filter bank (80 x 201 floats, little-endian) from the bundle.
    static func melFilters() throws -> KotlinFloatArray {
        guard let url = Bundle.main.url(forResource: "mel-80", withExtension: "bin") else { throw Failure.noResource("mel-80.bin") }
        let bytes = try Data(contentsOf: url)
        return bytes.withUnsafeBytes { raw in kotlinFloats(Array(raw.bindMemory(to: Float.self))) }
    }

    /// The phonetic script of the Quran from the bundle.
    static func loadScripts() throws -> PhoneticScripts {
        guard let url = Bundle.main.url(forResource: "quran-phonetics", withExtension: "tsv") else {
            throw Failure.noResource("quran-phonetics.tsv")
        }
        return PhoneticScripts.Companion.shared.parse(text: try String(contentsOf: url, encoding: .utf8))
    }

    /// A live follower over the whole [surah] (phonetic words of its ayahs in order).
    func follower(surah: Int) -> LiveFollower {
        LiveFollower(hearing: hearing, words: scripts.surahWords(surah: Int32(surah)))
    }

    /// A Kotlin float array with a copy of [values] (one bridge call).
    static func kotlinFloats(_ values: [Float]) -> KotlinFloatArray {
        values.withUnsafeBufferPointer { buffer in
            guard let base = buffer.baseAddress else { return KotlinFloatArray(size: 0) }
            return IosRecitationNative.shared.floatsFrom(pointer: UnsafeMutablePointer(mutating: base), count: Int32(buffer.count))
        }
    }

    /// Hands [samples] to [follower] without a bridge call per value.
    static func push(_ samples: [Float], into follower: LiveFollower) {
        samples.withUnsafeBufferPointer { buffer in
            guard let base = buffer.baseAddress, !buffer.isEmpty else { return }
            IosRecitationNative.shared.push(follower: follower, pointer: UnsafeMutablePointer(mutating: base), count: Int32(buffer.count))
        }
    }

    /// A WAV (or any file AVFoundation reads) as 16 kHz mono floats.
    static func readAudio(_ url: URL) throws -> [Float] {
        let file = try AVAudioFile(forReading: url)
        guard let target = AVAudioFormat(commonFormat: .pcmFormatFloat32, sampleRate: 16_000, channels: 1, interleaved: false) else {
            throw Failure.badWav("no target format")
        }
        let frames = AVAudioFrameCount(file.length)
        guard let source = AVAudioPCMBuffer(pcmFormat: file.processingFormat, frameCapacity: frames) else { throw Failure.badWav("buffer") }
        try file.read(into: source)
        if file.processingFormat.sampleRate == 16_000, file.processingFormat.channelCount == 1, let channel = source.floatChannelData?[0] {
            return Array(UnsafeBufferPointer(start: channel, count: Int(source.frameLength)))
        }
        guard let converter = AVAudioConverter(from: file.processingFormat, to: target) else { throw Failure.badWav("no converter") }
        let capacity = AVAudioFrameCount(Double(frames) * 16_000 / file.processingFormat.sampleRate) + 64
        guard let out = AVAudioPCMBuffer(pcmFormat: target, frameCapacity: capacity) else { throw Failure.badWav("buffer") }
        var supplied = false
        var error: NSError?
        converter.convert(to: out, error: &error) { _, status in
            if supplied { status.pointee = .endOfStream; return nil }
            supplied = true
            status.pointee = .haveData
            return source
        }
        if let error { throw error }
        guard let channel = out.floatChannelData?[0] else { throw Failure.badWav("no samples") }
        return Array(UnsafeBufferPointer(start: channel, count: Int(out.frameLength)))
    }

    /// The bench: every `*.wav` of [directory] (the file name without `.wav` is the passage id) -> `hisn_heard.json` for
    /// `scripts/voice_eval_hisn.py score`. Returns the JSON and a summary of the speed.
    func bench(directory: URL, output: URL) throws -> String {
        let files = try FileManager.default.contentsOfDirectory(at: directory, includeHiddenFiles: false)
            .filter { $0.pathExtension.lowercased() == "wav" }
            .sorted { $0.lastPathComponent < $1.lastPathComponent }
        var entries: [String: BenchEntry] = [:]
        var order: [String] = []
        var audio = 0.0, wall = 0.0
        for file in files {
            let samples = try Self.readAudio(file)
            let kotlin = Self.kotlinFloats(samples)
            let entry = RecitationBench.shared.hear(hearing: hearing, pcm: kotlin)
            let id = file.deletingPathExtension().lastPathComponent
            entries[id] = entry
            order.append(id)
            audio += entry.audioSeconds; wall += entry.wallSeconds
            NSLog("BENCH %@ audio %.1fs wall %.2fs (x%.3f) pieces %d", id, entry.audioSeconds, entry.wallSeconds, entry.wallSeconds / max(entry.audioSeconds, 0.001), entry.chunks)
        }
        let json = RecitationBench.shared.toJson(entries: entries)
        try json.write(to: output, atomically: true, encoding: .utf8)
        return String(format: "%d files, %.1f s of audio in %.2f s (%.3f s per second of audio) -> %@", files.count, audio, wall, wall / max(audio, 0.001), output.path)
    }
}

private extension FileManager {
    func contentsOfDirectory(at url: URL, includeHiddenFiles: Bool) throws -> [URL] {
        try contentsOfDirectory(at: url, includingPropertiesForKeys: nil, options: includeHiddenFiles ? [] : [.skipsHiddenFiles])
    }
}
