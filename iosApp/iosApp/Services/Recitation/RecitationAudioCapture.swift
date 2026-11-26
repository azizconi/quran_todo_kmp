import AVFoundation
import Foundation

/// Microphone capture for the recitation engine (IOS_PRO_PLAN 6.4, step 1): `AVAudioSession` `.playAndRecord` / `.measurement`
/// (no automatic gain), `AVAudioEngine` with a 4096-frame tap at the native rate, `AVAudioConverter` to 16 kHz mono floats. The tap
/// callback only converts and hands the samples over; nothing is computed on the audio thread. Nothing is written to disk and nothing
/// leaves the phone. Interruptions (a call, Siri) and a route change stop the capture and report it through `onEvent`.
final class RecitationAudioCapture {
    enum Event { case interrupted, routeChanged, failed(String) }

    /// Called with chunks of 16 kHz mono samples, on the audio thread's converter queue (keep it short: copy and return).
    var onSamples: (([Float]) -> Void)?
    var onEvent: ((Event) -> Void)?

    private let engine = AVAudioEngine()
    private var observers: [NSObjectProtocol] = []
    private(set) var running = false
    static let sampleRate: Double = 16_000

    static func requestPermission() async -> Bool {
        await withCheckedContinuation { continuation in
            AVAudioApplication.requestRecordPermission { continuation.resume(returning: $0) }
        }
    }

    static var permissionGranted: Bool { AVAudioApplication.shared.recordPermission == .granted }

    func start() throws {
        guard !running else { return }
        let session = AVAudioSession.sharedInstance()
        try session.setCategory(.playAndRecord, mode: .measurement, options: [.defaultToSpeaker, .allowBluetooth])
        try session.setActive(true)
        let input = engine.inputNode
        let format = input.outputFormat(forBus: 0)
        guard let target = AVAudioFormat(commonFormat: .pcmFormatFloat32, sampleRate: Self.sampleRate, channels: 1, interleaved: false),
              let converter = AVAudioConverter(from: format, to: target) else {
            throw NSError(domain: "Recitation", code: 1, userInfo: [NSLocalizedDescriptionKey: "no audio converter for \(format)"])
        }
        input.installTap(onBus: 0, bufferSize: 4096, format: format) { [weak self] buffer, _ in
            self?.convert(buffer, with: converter, to: target)
        }
        engine.prepare()
        try engine.start()
        running = true
        let center = NotificationCenter.default
        observers = [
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
        engine.inputNode.removeTap(onBus: 0)
        engine.stop()
        running = false
        observers.forEach(NotificationCenter.default.removeObserver)
        observers = []
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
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
        if let error { onEvent?(.failed(error.localizedDescription)); return }
        guard out.frameLength > 0, let channel = out.floatChannelData?[0] else { return }
        onSamples?(Array(UnsafeBufferPointer(start: channel, count: Int(out.frameLength))))
    }
}
