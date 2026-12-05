import AVFoundation
import Foundation

/// Microphone capture for the recitation engine (IOS_PRO_PLAN 6.4, step 1): `AVAudioSession` `.playAndRecord` / `.measurement`
/// (no automatic gain), `AVAudioEngine` with a 4096-frame tap at the native rate, `AVAudioConverter` to 16 kHz mono floats. The tap
/// callback only converts and hands the samples over; nothing is computed on the audio thread. Nothing is written to disk and nothing
/// leaves the phone. Interruptions (a call, Siri) and a route change stop the capture and report it through `onEvent`.
final class RecitationAudioCapture {
    /// `interrupted`: the system took the microphone (a call, Siri). `routeChanged`: headphones came or went. `failed`: the conversion
    /// of the samples keeps failing, or the engine cannot be restarted. `silent`: no samples for 3 s, also after one restart.
    enum Event { case interrupted, routeChanged, failed(String), silent }

    /// Called with chunks of 16 kHz mono samples, on the audio thread's converter queue (keep it short: copy and return).
    var onSamples: (([Float]) -> Void)?
    var onEvent: ((Event) -> Void)?

    private let engine = AVAudioEngine()
    private var observers: [NSObjectProtocol] = []
    private(set) var running = false
    private let sampleLock = NSLock()
    private var lastSampleAt = Date()
    private var restartedForSilence = false
    private var convertFailures = 0
    private var watchdog: Timer?
    static let sampleRate: Double = 16_000

    static func requestPermission() async -> Bool {
        await withCheckedContinuation { continuation in
            AVAudioApplication.requestRecordPermission { continuation.resume(returning: $0) }
        }
    }

    func start() throws {
        guard !running else { return }
        #if DEBUG
        if startFromFile() { return }
        #endif
        let session = AVAudioSession.sharedInstance()
        try session.setCategory(.playAndRecord, mode: .measurement, options: [.defaultToSpeaker, .allowBluetooth])
        try session.setActive(true)
        try startEngine()
        running = true
        markSample()
        restartedForSilence = false
        convertFailures = 0
        let timer = Timer(timeInterval: 1, repeats: true) { [weak self] _ in self?.checkSamples() }
        RunLoop.main.add(timer, forMode: .common)
        watchdog = timer
        let center = NotificationCenter.default
        observers = [
            // The engine stops by itself when the hardware format changes (Bluetooth profile switch, sample rate): start it again.
            center.addObserver(forName: .AVAudioEngineConfigurationChange, object: engine, queue: .main) { [weak self] _ in
                self?.restartEngine(reason: "configuration change")
            },
            center.addObserver(forName: AVAudioSession.interruptionNotification, object: nil, queue: .main) { [weak self] note in
                let raw = note.userInfo?[AVAudioSessionInterruptionTypeKey] as? UInt
                if raw == AVAudioSession.InterruptionType.began.rawValue { self?.stop(); self?.onEvent?(.interrupted) }
            },
            center.addObserver(forName: AVAudioSession.routeChangeNotification, object: nil, queue: .main) { [weak self] note in
                // The rate changes with the headphones: the engine is recreated by the caller.
                let raw = note.userInfo?[AVAudioSessionRouteChangeReasonKey] as? UInt
                if raw == AVAudioSession.RouteChangeReason.oldDeviceUnavailable.rawValue
                    || raw == AVAudioSession.RouteChangeReason.newDeviceAvailable.rawValue {
                    self?.stop(); self?.onEvent?(.routeChanged)
                }
            },
        ]
    }

    func stop() {
        guard running else { return }
        #if DEBUG
        if let feeder { feeder.cancel(); self.feeder = nil; running = false; return }
        #endif
        watchdog?.invalidate()
        watchdog = nil
        engine.inputNode.removeTap(onBus: 0)
        engine.stop()
        running = false
        observers.forEach(NotificationCenter.default.removeObserver)
        observers = []
        let session = AVAudioSession.sharedInstance()
        try? session.setActive(false, options: .notifyOthersOnDeactivation)
        // Give the category back to the Quran player: it was playAndRecord / measurement (quieter, no AirPlay) while listening.
        try? session.setCategory(.playback, mode: .default, options: [])
    }

    /// Installs the tap and starts the engine with the input format of this moment.
    private func startEngine() throws {
        let input = engine.inputNode
        let format = input.outputFormat(forBus: 0)
        // `installTap` raises an Objective-C exception (not a Swift error: the app aborts) for a format without a rate or channels. That is
        // what the input node reports while the session is not recording (another category took it, a route is gone, a call): refuse here.
        guard format.sampleRate > 0, format.channelCount > 0 else {
            throw NSError(domain: "Recitation", code: 2, userInfo: [NSLocalizedDescriptionKey: "the microphone has no input format (\(format))"])
        }
        guard let target = AVAudioFormat(commonFormat: .pcmFormatFloat32, sampleRate: Self.sampleRate, channels: 1, interleaved: false),
              let converter = AVAudioConverter(from: format, to: target) else {
            throw NSError(domain: "Recitation", code: 1, userInfo: [NSLocalizedDescriptionKey: "no audio converter for \(format)"])
        }
        input.installTap(onBus: 0, bufferSize: 4096, format: format) { [weak self] buffer, _ in
            self?.convert(buffer, with: converter, to: target)
        }
        engine.prepare()
        try engine.start()
    }

    private func restartEngine(reason: String) {
        guard running else { return }
        NSLog("RECITATION capture restart: \(reason)")
        engine.inputNode.removeTap(onBus: 0)
        engine.stop()
        do {
            // Something else (the player, a sheet that plays an ayah) may have changed the category since: take the microphone back first.
            let session = AVAudioSession.sharedInstance()
            try session.setCategory(.playAndRecord, mode: .measurement, options: [.defaultToSpeaker, .allowBluetooth])
            try session.setActive(true)
            try startEngine()
            markSample()
        } catch {
            NSLog("RECITATION capture restart failed: \(error)")
            onEvent?(.failed(error.localizedDescription))
        }
    }

    private func markSample() {
        sampleLock.lock(); lastSampleAt = Date(); sampleLock.unlock()
    }

    /// No samples for 3 s while the engine says it runs (a dead route): restart once, then tell the owner.
    private func checkSamples() {
        guard running else { return }
        sampleLock.lock()
        let quiet = Date().timeIntervalSince(lastSampleAt)
        let already = restartedForSilence
        if quiet >= 3 { restartedForSilence = true }
        sampleLock.unlock()
        guard quiet >= 3 else { return }
        if already {
            onEvent?(.silent)
        } else {
            restartEngine(reason: "no samples for 3 s")
        }
    }

    private func convert(_ buffer: AVAudioPCMBuffer, with converter: AVAudioConverter, to target: AVAudioFormat) {
        let ratio = target.sampleRate / buffer.format.sampleRate
        let capacity = AVAudioFrameCount(Double(buffer.frameLength) * ratio) + 16
        guard let out = AVAudioPCMBuffer(pcmFormat: target, frameCapacity: capacity) else { return }
        var supplied = false
        var error: NSError?
        converter.convert(to: out, error: &error) { _, status in
            if supplied { status.pointee = .noDataNow; return nil }
            supplied = true
            status.pointee = .haveData
            return buffer
        }
        if let error {
            // One bad buffer is not an interruption: only a run of them is a failure.
            sampleLock.lock(); convertFailures += 1; let count = convertFailures; sampleLock.unlock()
            if count == 5 { onEvent?(.failed(error.localizedDescription)) }
            return
        }
        guard out.frameLength > 0, let channel = out.floatChannelData?[0] else { return }
        sampleLock.lock(); convertFailures = 0; lastSampleAt = Date(); restartedForSilence = false; sampleLock.unlock()
        onSamples?(Array(UnsafeBufferPointer(start: channel, count: Int(out.frameLength))))
    }

    #if DEBUG
    private var feeder: DispatchSourceTimer?
    nonisolated(unsafe) private static var fileResume: [String: Int] = [:]

    /// DEBUG demo videos (the Hifz+ showcase): `-qhVoiceFile /path/x.f32` feeds raw 16 kHz mono float32 samples (made with
    /// `ffmpeg -i in.mp3 -ac 1 -ar 16000 -f f32le x.f32`) in real time instead of the microphone, then silence. Never in a release build.
    private func startFromFile() -> Bool {
        guard let path = UserDefaults.standard.string(forKey: "qhVoiceFile"),
              let data = FileManager.default.contents(atPath: path) else { return false }
        let samples: [Float] = data.withUnsafeBytes { Array($0.bindMemory(to: Float.self)) }
        let chunk = Int(Self.sampleRate / 10)
        // A new start goes on with the next ayah after the one the last start reached (one ayah per start in the lesson): the
        // file has runs of exact zeros between ayahs, so skip to the end of the next such run.
        var at = 0
        if let last = Self.fileResume[path], last > 0 {
            var zeros = 0
            at = last
            while at < samples.count, zeros < 4000 { zeros = samples[at] == 0 ? zeros + 1 : 0; at += 1 }
            while at < samples.count, samples[at] == 0 { at += 1 }
        }
        let timer = DispatchSource.makeTimerSource(queue: DispatchQueue(label: "qh.voicefile"))
        timer.schedule(deadline: .now() + 0.1, repeating: 0.1)
        timer.setEventHandler { [weak self] in
            let piece: [Float]
            if at < samples.count {
                piece = Array(samples[at..<min(at + chunk, samples.count)])
                at += chunk
                Self.fileResume[path] = at
            } else {
                piece = [Float](repeating: 0, count: chunk)
            }
            self?.onSamples?(piece)
        }
        feeder = timer
        running = true
        timer.resume()
        return true
    }
    #endif
}
