import ComposeApp
import XCTest
@testable import Quran_Hifz

/// The parts of the recitation engine that need no model: the mel against the reference of faster-whisper (M0 "mel matches the
/// reference" on iOS), the WAV reader, the phonetic script and the shared `LiveFollower` driven through the Swift/Kotlin bridge.
final class RecitationEngineTests: XCTestCase {
    private func resource(_ name: String, _ ext: String) throws -> URL {
        let bundle = Bundle(for: Self.self)
        return try XCTUnwrap(bundle.url(forResource: name, withExtension: ext) ?? Bundle.main.url(forResource: name, withExtension: ext))
    }

    func testMelMatchesTheReference() throws {
        let samples = try RecitationEngine.readAudio(resource("mel_case", "wav"))
        XCTAssertEqual(samples.count, 48_000)
        let expectedBytes = try Data(contentsOf: resource("mel_case", "bin"))
        let expected = expectedBytes.withUnsafeBytes { Array($0.bindMemory(to: Float.self)) }

        // What the engine does around LogMel: 0.4 s of zeros at both ends, an even number of frames.
        let pad = 6400
        let padded = [Float](repeating: 0, count: pad) + samples + [Float](repeating: 0, count: pad)
        let mel = LogMel(filters: try RecitationEngine.melFilters())
        let all = mel.compute(samples: RecitationEngine.kotlinFloats(padded))
        let total = Int(mel.frameCount(sampleCount: Int32(padded.count)))
        let frames = min(total / 2 * 2, 3000)
        XCTAssertEqual(frames, 380)
        XCTAssertEqual(expected.count, 80 * frames)
        var worst: Float = 0
        for row in 0..<80 {
            for column in 0..<frames {
                let value = all.get(index: Int32(row * total + column))
                worst = max(worst, abs(value - expected[row * frames + column]))
            }
        }
        XCTAssertLessThan(worst, 1e-3, "max abs diff \(worst)")
    }

    func testPhoneticScriptOfFatiha() throws {
        let scripts = try RecitationEngine.loadScripts()
        XCTAssertEqual(scripts.ayahs(surah: 1).count, 7)
        XCTAssertEqual(scripts.ayah(surah: 1, ayah: 1)?.count, 4)
        XCTAssertGreaterThan(scripts.surahWords(surah: 114).count, 10)
    }

    /// A model that hears one word per 40 frames of the audio, from the first word of the surah.
    private final class FakeHearing: NSObject, Hearing {
        let words: [String]
        init(words: [String]) { self.words = words }
        func hear(mel: KotlinFloatArray, frames: Int32) -> String {
            let count = max(0, min(words.count, (Int(frames) - 80) / 40))
            return words.prefix(count).joined()
        }
    }

    func testLiveFollowerThroughTheBridge() throws {
        let scripts = try RecitationEngine.loadScripts()
        let words = scripts.surahWords(surah: 112)
        XCTAssertEqual(words.count, 15)
        let hearing = PhonemeHearing(hearing: FakeHearing(words: words), mel: LogMel(filters: try RecitationEngine.melFilters()))
        let follower = LiveFollower(hearing: hearing, words: words)
        let tone = (0..<16_000).map { Float(0.4 * sin(2 * Double.pi * 220 * Double($0) / 16_000)) }
        var previous: Int32 = 0
        for _ in 0..<9 {
            RecitationEngine.push(tone, into: follower)
            let state = follower.tick()
            XCTAssertGreaterThanOrEqual(state.shown, previous)
            previous = state.shown
        }
        XCTAssertGreaterThan(previous, 0)
        XCTAssertEqual(follower.latency.count, 9)
        let final = follower.finish()
        XCTAssertEqual(final.judgement.verdicts.count, words.count)
    }
}
