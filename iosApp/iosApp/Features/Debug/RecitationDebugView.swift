#if DEBUG
import ComposeApp
import SwiftUI

/// The lab of the recitation engine (Движок-1, M0+M1; debug only, no design): follows a chosen surah live from the microphone or from a
/// WAV file, shows the recognized position, the latency of every tick (median / p95, the numbers of gate G1) and runs the WAV -> JSON
/// bench for `scripts/voice_eval_hisn.py`. Nothing is recorded to disk, nothing is sent anywhere.
///
/// Launch arguments (simulator): `-qhVoiceLab YES` shows this screen instead of the app; `-qhVoiceSurah 1` the surah;
/// `-qhVoiceWav /path/a.wav` follows that file at once; `-qhVoiceBench /dir` runs the bench of the WAVs in /dir (output
/// `/dir/hisn_heard.json`) and logs `BENCH ...` lines.
@MainActor
@Observable
final class RecitationLab {
    var status = "idle"
    var surah = 1
    var words: [String] = []
    var shown = 0
    var verdicts: [WordVerdict] = []
    var heard = ""
    var last = (tick: 0, mel: 0, model: 0, follow: 0)
    var median = 0
    var p95 = 0
    var maxTick = 0
    var ticks = 0
    var audioSeconds = 0.0
    var finalLine = ""
    var wavPath = ""
    var benchDir = ""
    var benchLine = ""
    var running = false
    var modelProgress: Double?

    private var engine: RecitationEngine?
    private var follower: LiveFollower?
    private let queue = DispatchQueue(label: "recitation.lab", qos: .userInitiated)
    private let capture = RecitationAudioCapture()
    private var loop: Task<Void, Never>?

    func ensureEngine() async throws -> RecitationEngine {
        if let engine { return engine }
        if RecitationModel.available() == nil {
            status = "downloading model (\(RecitationModel.megabytes) MB)"
            _ = try await RecitationModel.download { [weak self] value in Task { @MainActor in self?.modelProgress = value } }
            modelProgress = nil
        }
        guard let path = RecitationModel.available()?.path else { throw RecitationModel.Failure.noModel }
        status = "loading model"
        let loaded = try await Task.detached { try RecitationEngine(modelPath: path) }.value
        engine = loaded
        status = "ready"
        return loaded
    }

    private func begin() async throws -> LiveFollower {
        let engine = try await ensureEngine()
        let follower = engine.follower(surah: surah)
        self.follower = follower
        words = engine.scripts.surahWords(surah: Int32(surah))
        shown = 0; verdicts = []; heard = ""; ticks = 0; median = 0; p95 = 0; maxTick = 0; finalLine = ""; audioSeconds = 0
        return follower
    }

    // MARK: Microphone

    func startMic() async {
        do {
            guard await RecitationAudioCapture.requestPermission() else { status = "microphone permission denied"; return }
            let follower = try await begin()
            capture.onSamples = { [queue] samples in queue.async { RecitationEngine.push(samples, into: follower) } }
            capture.onEvent = { [weak self] event in Task { @MainActor in self?.status = "capture event: \(event)"; self?.stopMic() } }
            try capture.start()
            running = true
            status = "listening"
            startLoop(follower)
        } catch { status = "error: \(error.localizedDescription)" }
    }

    func stopMic() {
        guard running else { return }
        capture.stop()
        running = false
        loop?.cancel()
        finish()
    }

    // MARK: WAV

    /// Follows a file the way the microphone would deliver it: 1 s of audio, then one tick; no waiting, so it runs faster than real time.
    func followWav() async {
        do {
            let follower = try await begin()
            let samples = try RecitationEngine.readAudio(URL(fileURLWithPath: wavPath))
            running = true
            status = "following \(URL(fileURLWithPath: wavPath).lastPathComponent)"
            let second = 16_000
            var index = 0
            while index < samples.count, running {
                let end = min(samples.count, index + second)
                let chunk = Array(samples[index..<end])
                let state = await withCheckedContinuation { (continuation: CheckedContinuation<LiveState, Never>) in
                    queue.async {
                        RecitationEngine.push(chunk, into: follower)
                        continuation.resume(returning: follower.tick())
                    }
                }
                apply(state, latency: follower.latency)
                index = end
            }
            running = false
            finish()
        } catch { status = "error: \(error.localizedDescription)"; running = false }
    }

    // MARK: Bench

    func runBench() async {
        do {
            let engine = try await ensureEngine()
            let directory = URL(fileURLWithPath: benchDir)
            status = "bench running"
            let line = try await Task.detached { try engine.bench(directory: directory, output: directory.appendingPathComponent("hisn_heard.json")) }.value
            benchLine = line
            NSLog("BENCH DONE %@", line)
            status = "bench done"
        } catch { benchLine = "error: \(error.localizedDescription)"; NSLog("BENCH FAILED %@", "\(error)"); status = "bench failed" }
    }

    // MARK: Loop

    private func startLoop(_ follower: LiveFollower) {
        loop = Task { [weak self, queue] in
            while !Task.isCancelled {
                let started = ContinuousClock.now
                let state = await withCheckedContinuation { (continuation: CheckedContinuation<LiveState, Never>) in
                    queue.async { continuation.resume(returning: follower.tick()) }
                }
                self?.apply(state, latency: follower.latency)
                let spent = ContinuousClock.now - started
                try? await Task.sleep(for: max(.zero, .seconds(1) - spent))
            }
        }
    }

    private func apply(_ state: LiveState, latency: LatencyStats) {
        shown = Int(state.shown)
        verdicts = state.verdicts
        heard = state.heard
        last = (Int(state.tickMillis), Int(state.melMillis), Int(state.modelMillis), Int(state.followMillis))
        ticks = Int(state.ticks)
        audioSeconds = state.audioSeconds
        median = Int(latency.median()); p95 = Int(latency.p95()); maxTick = Int(latency.max())
    }

    private func finish() {
        guard let follower else { return }
        let state = follower
        Task {
            let result = await withCheckedContinuation { (continuation: CheckedContinuation<FinalState, Never>) in
                queue.async { continuation.resume(returning: state.finish()) }
            }
            let verdicts = result.judgement.verdicts
            let wrong = verdicts.filter { $0 != .correct }.count
            finalLine = "final: \(verdicts.count) words, \(wrong) marked, \(result.judgement.extras.count) extras; mel \(result.melMillis) ms, model \(result.modelMillis) ms, judge \(result.judgeMillis) ms for \(String(format: "%.1f", result.audioSeconds)) s"
            NSLog("LAB FINAL %@ | shown %d/%d | tick median %d p95 %d max %d ms (%d ticks)", finalLine, shown, words.count, median, p95, maxTick, ticks)
            status = "stopped"
        }
    }
}

struct RecitationDebugView: View {
    @State private var lab = RecitationLab()
    private let args = UserDefaults.standard

    var body: some View {
        NavigationStack {
            List {
                Section("Status") {
                    Text(lab.status).font(.footnote.monospaced()).accessibilityIdentifier("labStatus")
                    if let progress = lab.modelProgress { ProgressView(value: max(0, progress)) }
                    if RecitationModel.available() == nil { Text("model is not on the phone yet: it is downloaded at the first start (\(RecitationModel.megabytes) MB)").font(.caption) }
                }
                Section("Follow") {
                    Stepper("Surah \(lab.surah)", value: $lab.surah, in: 1...114).disabled(lab.running)
                    HStack {
                        Button(lab.running ? "Stop" : "Start microphone") { Task { lab.running ? lab.stopMic() : await lab.startMic() } }
                    }
                    TextField("WAV path", text: $lab.wavPath).textInputAutocapitalization(.never).autocorrectionDisabled().font(.footnote.monospaced())
                    Button("Follow WAV") { Task { await lab.followWav() } }.disabled(lab.running || lab.wavPath.isEmpty)
                }
                Section("Position: \(lab.shown) / \(lab.words.count) words") {
                    Text(positionText).environment(\.layoutDirection, .rightToLeft).font(.title3).frame(maxWidth: .infinity, alignment: .trailing)
                    Text(lab.heard).font(.caption.monospaced()).environment(\.layoutDirection, .rightToLeft).lineLimit(3)
                    if !lab.finalLine.isEmpty { Text(lab.finalLine).font(.caption) }
                }
                Section("Latency per tick (ms): gate G1 is median < 300, p95 < 600") {
                    Text("median \(lab.median)   p95 \(lab.p95)   max \(lab.maxTick)   ticks \(lab.ticks)")
                        .font(.footnote.monospaced()).accessibilityIdentifier("labLatency")
                    Text("last: total \(lab.last.tick) = mel \(lab.last.mel) + model \(lab.last.model) + follow \(lab.last.follow); audio \(String(format: "%.1f", lab.audioSeconds)) s")
                        .font(.footnote.monospaced())
                }
                Section("Bench: folder of WAVs -> hisn_heard.json") {
                    TextField("folder", text: $lab.benchDir).textInputAutocapitalization(.never).autocorrectionDisabled().font(.footnote.monospaced())
                    Button("Run bench") { Task { await lab.runBench() } }.disabled(lab.running || lab.benchDir.isEmpty)
                    if !lab.benchLine.isEmpty { Text(lab.benchLine).font(.caption) }
                }
            }
            .navigationTitle("Recitation lab")
            .navigationBarTitleDisplayMode(.inline)
        }
        .task { await autoRun() }
    }

    private var positionText: AttributedString {
        var out = AttributedString()
        for (index, word) in lab.words.enumerated() {
            var piece = AttributedString(word + " ")
            if index < lab.shown {
                let verdict = index < lab.verdicts.count ? lab.verdicts[index] : .correct
                piece.foregroundColor = verdict == .correct ? .green : (verdict == .missed ? .orange : .red)
            } else {
                piece.foregroundColor = .secondary
            }
            out += piece
        }
        return out
    }

    private func autoRun() async {
        if let surah = args.object(forKey: "qhVoiceSurah") as? Int { lab.surah = surah }
        if let dir = args.string(forKey: "qhVoiceBench") { lab.benchDir = dir; await lab.runBench() }
        if let wav = args.string(forKey: "qhVoiceWav") { lab.wavPath = wav; await lab.followWav() }
    }
}
#endif
