import ComposeApp
import Foundation

#if canImport(OnnxRuntimeBindings)
import OnnxRuntimeBindings

/// The phoneme model on the phone: ONNX Runtime, CPU execution provider (IOS_PRO_PLAN 6.3). Takes the finished log-mel of the shared
/// `PhonemeHearing`, runs `tajweed-v2-int8.onnx` and decodes the CTC output greedily (blank = class 0, repeats removed), as the
/// Android prototype does. `hear` blocks: call it off the main thread (the shared `LiveFollower` is driven from a background queue).
final class OnnxHearing: NSObject, Hearing {
    private let env: ORTEnv
    private let session: ORTSession
    private let lock = NSLock()

    init(modelPath: String, threads: Int = min(4, max(1, ProcessInfo.processInfo.activeProcessorCount))) throws {
        env = try ORTEnv(loggingLevel: .warning)
        let options = try ORTSessionOptions()
        try options.setIntraOpNumThreads(Int32(threads))
        session = try ORTSession(env: env, modelPath: modelPath, sessionOptions: options)
        super.init()
    }

    func hear(mel: KotlinFloatArray, frames: Int32) -> String {
        lock.lock(); defer { lock.unlock() }
        do { return try run(mel: mel, frames: Int(frames)) } catch {
            NSLog("RECITATION hear failed: \(error)")
            return ""
        }
    }

    private func run(mel: KotlinFloatArray, frames: Int) throws -> String {
        let count = Self.mels * frames
        let melData = NSMutableData(length: count * MemoryLayout<Float>.size)!
        let pointer = melData.mutableBytes.bindMemory(to: Float.self, capacity: count)
        // One bridge call for the whole mel, not one per value.
        IosRecitationNative.shared.copyFloats(array: mel, pointer: pointer, count: Int32(count))
        let melTensor = try ORTValue(tensorData: melData, elementType: .float, shape: [1, NSNumber(value: Self.mels), NSNumber(value: frames)])
        var riwaya: Int64 = 0
        let riwayaData = NSMutableData(bytes: &riwaya, length: MemoryLayout<Int64>.size)
        let riwayaTensor = try ORTValue(tensorData: riwayaData, elementType: .int64, shape: [1])
        let outputs = try session.run(
            withInputs: ["mel": melTensor, "riwaya": riwayaTensor], outputNames: ["logprobs"], runOptions: nil)
        guard let logprobs = outputs["logprobs"] else { return "" }
        let shape = try logprobs.tensorTypeAndShapeInfo().shape
        guard shape.count == 3 else { return "" }
        let steps = shape[1].intValue, classes = shape[2].intValue
        let data = try logprobs.tensorData() as Data
        return data.withUnsafeBytes { raw -> String in
            let values = raw.bindMemory(to: Float.self)
            var out = String.UnicodeScalarView()
            var previous = 0
            for t in 0..<steps {
                let row = t * classes
                var best = 0
                var bestValue = values[row]
                for c in 1..<classes where values[row + c] > bestValue {
                    bestValue = values[row + c]
                    best = c
                }
                if best != 0, best != previous, best <= Self.phonemes.count { out.append(Self.phonemes[best - 1]) }
                previous = best
            }
            return String(out)
        }
    }

    private static let mels = 80

    /// The 42 signs of the model in the order of its config.json (output class i is `phonemes[i - 1]`, class 0 is the CTC blank).
    private static let phonemes: [Unicode.Scalar] = [
        0x0621, 0x0628, 0x062A, 0x062B, 0x062C, 0x062D, 0x062E, 0x062F, 0x0630, 0x0631, 0x0632, 0x0633, 0x0634, 0x0635,
        0x0636, 0x0637, 0x0638, 0x0639, 0x063A, 0x0641, 0x0642, 0x0643, 0x0644, 0x0645, 0x0646, 0x0647, 0x0648, 0x064A,
        0x0627,
        0x06E6, 0x06E5, 0x064E, 0x064F, 0x0650, 0x06EA, 0x0640, 0x0672, 0x0687, 0x06BA, 0x06FE, 0x06DC, 0x0619,
    ].map { Unicode.Scalar($0)! }
}
#endif
