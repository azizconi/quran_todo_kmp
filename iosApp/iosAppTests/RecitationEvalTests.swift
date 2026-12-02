import ComposeApp
import XCTest
@testable import Quran_Hifz

/// The evaluation of the recitation engine on real recordings (IOS_PRO_PLAN M2). It needs the model (not in git) and recordings (not in
/// git); without them the test is skipped. Environment (set as `TEST_RUNNER_QH_EVAL_*` when running `xcodebuild test`):
/// - `QH_EVAL_AUDIO`: a folder with `manifest.tsv` (`name<TAB>surah<TAB>firstAyah<TAB>lastAyah` per line) and `<name>.wav`;
/// - `QH_EVAL_OUT`: where the traces (`<name>.trace.tsv`) go; the model is found in `~/Library/Caches/quran-hifz/voice/`.
/// A trace is the first line = the words of the passage, then one line per tick of the live check (`LiveFollower`): tick number, audio
/// seconds, tick milliseconds, the heard script; the last line is `final`. `composeApp/src/androidUnitTest/resources/voice/` keeps
/// traces that the Kotlin tests replay (`TraceReplay`), so the thresholds are tuned without the model.
final class RecitationEvalTests: XCTestCase {
    private var env: [String: String] { ProcessInfo.processInfo.environment }

    private func modelPath() throws -> String {
        let home = env["SIMULATOR_HOST_HOME"] ?? NSHomeDirectory()
        let candidates = [env["QH_EVAL_MODEL"], home + "/Library/Caches/quran-hifz/voice/tajweed-v2-int8.onnx", RecitationModel.available()?.path]
        guard let path = candidates.compactMap({ $0 }).first(where: { FileManager.default.fileExists(atPath: $0) }) else {
            throw XCTSkip("no model file")
        }
        return path
    }

    func testRecordPassages() throws {
        guard let dir = env["QH_EVAL_AUDIO"] else { throw XCTSkip("QH_EVAL_AUDIO is not set") }
        let out = URL(fileURLWithPath: env["QH_EVAL_OUT"] ?? NSTemporaryDirectory())
        try FileManager.default.createDirectory(at: out, withIntermediateDirectories: true)
        let engine = try RecitationEngine(modelPath: try modelPath())
        let manifest = try String(contentsOfFile: dir + "/manifest.tsv", encoding: .utf8)
        for line in manifest.split(separator: "\n") {
            let f = line.split(separator: "\t").map(String.init)
            guard f.count >= 4, let surah = Int32(f[1]), let first = Int32(f[2]), let last = Int32(f[3]) else { continue }
            let words = (first...last).flatMap { engine.scripts.ayah(surah: surah, ayah: $0) ?? [] }
            let samples = try RecitationEngine.readAudio(URL(fileURLWithPath: dir + "/" + f[0] + ".wav"))
            let follower = LiveFollower(hearing: engine.hearing, words: words)
            var lines = [words.joined(separator: " ")]
            var index = 0
            while index < samples.count {
                let end = min(samples.count, index + 16_000)
                RecitationEngine.push(Array(samples[index..<end]), into: follower)
                let state = follower.tick()
                lines.append("\(state.ticks)\t\(String(format: "%.1f", state.audioSeconds))\t\(state.tickMillis)\t\(state.heard)")
                index = end
            }
            let final = follower.finish()
            lines.append("final\t\(String(format: "%.1f", final.audioSeconds))\t0\t\(final.heard)")
            try lines.joined(separator: "\n").write(to: out.appendingPathComponent(f[0] + ".trace.tsv"), atomically: true, encoding: .utf8)
            NSLog("EVAL %@ words %d ticks %d median %lld p95 %lld", f[0], words.count, follower.latency.count, follower.latency.median(), follower.latency.p95())
        }
    }

    /// "Taraweeh with me": the rolling follower on one long recording (`QH_EVAL_TARAWIH` is a folder of WAVs, `QH_EVAL_TARAWIH_START` is
    /// `surah:ayah`). One line per tick: tick, audio seconds, tick ms, `surah:ayah` being read, ayahs done, windows slid, words reached.
    func testRecordTarawihSession() throws {
        guard let dir = env["QH_EVAL_TARAWIH"] else { throw XCTSkip("QH_EVAL_TARAWIH is not set") }
        let start = (env["QH_EVAL_TARAWIH_START"] ?? "1:1").split(separator: ":").compactMap { Int32($0) }
        let out = URL(fileURLWithPath: env["QH_EVAL_OUT"] ?? NSTemporaryDirectory())
        try FileManager.default.createDirectory(at: out, withIntermediateDirectories: true)
        let engine = try RecitationEngine(modelPath: try modelPath())
        let files = try FileManager.default.contentsOfDirectory(atPath: dir).filter { $0.hasSuffix(".wav") }.sorted()
        for file in files {
            let samples = try RecitationEngine.readAudio(URL(fileURLWithPath: dir + "/" + file))
            let follower = SessionFollower(hearing: engine.hearing, scripts: engine.scripts, startSurah: start[0], startAyah: start[1],
                                           windowWords: SessionFollower.companion.WindowWords, rollWords: SessionFollower.companion.RollWords)
            var lines: [String] = []
            var index = 0
            var tick = 0
            while index < samples.count {
                let end = min(samples.count, index + 16_000)
                tick += 1
                let chunk = Array(samples[index..<end])
                chunk.withUnsafeBufferPointer { buffer in
                    IosRecitationNative.shared.push(session: follower, pointer: UnsafeMutablePointer(mutating: buffer.baseAddress!), count: Int32(buffer.count))
                }
                let state = follower.tick()
                lines.append("\(tick)\t\(String(format: "%.1f", Double(end) / 16_000))\t\(state.live.tickMillis)\t\(state.surah):\(state.ayah)\t\(state.ayahsDone)\t\(state.rolls)\t\(state.words)")
                index = end
            }
            try lines.joined(separator: "\n").write(to: out.appendingPathComponent(file + ".session.tsv"), atomically: true, encoding: .utf8)
            NSLog("EVALT %@ ticks %lld median %lld p95 %lld max %lld", file, follower.latency.count, follower.latency.median(), follower.latency.p95(), follower.latency.max())
        }
    }
}
