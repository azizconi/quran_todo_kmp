import ComposeApp
import Foundation

#if canImport(OnnxRuntimeC)
import OnnxRuntimeC

/// The phoneme model on the phone: ONNX Runtime (official Microsoft build, C API), CPU execution provider (IOS_PRO_PLAN 6.3).
/// Takes the finished log-mel of the shared `PhonemeHearing`, runs `tajweed-v2-int8.onnx` and decodes the CTC output greedily
/// (blank = class 0, repeats removed), as the Android prototype does. `hear` blocks: call it off the main thread (the shared
/// `LiveFollower` is driven from a background queue).
final class OnnxHearing: NSObject, Hearing {
    struct OrtError: Error, CustomStringConvertible { let description: String }

    private let api: OrtApi
    private var env: OpaquePointer?
    private var session: OpaquePointer?
    private var memoryInfo: OpaquePointer?
    private let lock = NSLock()
    private var failures = 0

    init(modelPath: String, threads: Int = min(2, max(1, ProcessInfo.processInfo.activeProcessorCount))) throws {
        guard let base = OrtGetApiBase(), let apiPointer = base.pointee.GetApi(UInt32(ORT_API_VERSION)) else {
            throw OrtError(description: "ONNX Runtime API \(ORT_API_VERSION) is not available")
        }
        api = apiPointer.pointee
        super.init()
        try check(api.CreateEnv(ORT_LOGGING_LEVEL_WARNING, "quran-hifz", &env))
        var options: OpaquePointer?
        try check(api.CreateSessionOptions(&options))
        defer { api.ReleaseSessionOptions(options) }
        try check(api.SetIntraOpNumThreads(options, Int32(threads)))
        try check(api.SetSessionGraphOptimizationLevel(options, ORT_ENABLE_EXTENDED))
        try check(api.CreateSession(env, modelPath, options, &session))
        try check(api.CreateCpuMemoryInfo(OrtArenaAllocator, OrtMemTypeDefault, &memoryInfo))
    }

    deinit {
        if let memoryInfo { api.ReleaseMemoryInfo(memoryInfo) }
        if let session { api.ReleaseSession(session) }
        if let env { api.ReleaseEnv(env) }
    }

    func hear(mel: KotlinFloatArray, frames: Int32) -> String {
        lock.lock(); defer { lock.unlock() }
        do {
            let script = try run(mel: mel, frames: Int(frames))
            failures = 0
            return script
        } catch {
            // Not a silent empty answer: the loop that owns the microphone listens for this and ends in its `failed` state.
            NSLog("RECITATION hear failed: \(error)")
            failures += 1
            if failures == 2 { NotificationCenter.default.post(name: .recitationHearingFailed, object: nil, userInfo: ["error": "\(error)"]) }
            return ""
        }
    }

    private func check(_ status: OpaquePointer?) throws {
        guard let status else { return }
        let message = api.GetErrorMessage(status).map { String(cString: $0) } ?? "unknown error"
        api.ReleaseStatus(status)
        throw OrtError(description: message)
    }

    private func run(mel: KotlinFloatArray, frames: Int) throws -> String {
        let count = Self.mels * frames
        var melValues = [Float](repeating: 0, count: count)
        // One bridge call for the whole mel, not one per value.
        melValues.withUnsafeMutableBufferPointer { buffer in
            IosRecitationNative.shared.doCopyFloats(array: mel, pointer: buffer.baseAddress!, count: Int32(count))
        }
        var riwaya: [Int64] = [0]
        var melShape: [Int64] = [1, Int64(Self.mels), Int64(frames)]
        var riwayaShape: [Int64] = [1]

        var melTensor: OpaquePointer?
        var riwayaTensor: OpaquePointer?
        defer {
            if let melTensor { api.ReleaseValue(melTensor) }
            if let riwayaTensor { api.ReleaseValue(riwayaTensor) }
        }
        try melValues.withUnsafeMutableBytes { raw in
            try check(api.CreateTensorWithDataAsOrtValue(
                memoryInfo, raw.baseAddress, raw.count, &melShape, melShape.count, ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT, &melTensor))
        }
        try riwaya.withUnsafeMutableBytes { raw in
            try check(api.CreateTensorWithDataAsOrtValue(
                memoryInfo, raw.baseAddress, raw.count, &riwayaShape, riwayaShape.count, ONNX_TENSOR_ELEMENT_DATA_TYPE_INT64, &riwayaTensor))
        }

        var output: OpaquePointer?
        defer { if let output { api.ReleaseValue(output) } }
        try Self.inputNames.withUnsafeBufferPointer { inNames in
            try Self.outputNames.withUnsafeBufferPointer { outNames in
                var inputs: [OpaquePointer?] = [melTensor, riwayaTensor]
                try inputs.withUnsafeMutableBufferPointer { inputValues in
                    try check(api.Run(session, nil, inNames.baseAddress, inputValues.baseAddress, 2, outNames.baseAddress, 1, &output))
                }
            }
        }
        guard let output else { throw OrtError(description: "the model gave no output") }

        var info: OpaquePointer?
        try check(api.GetTensorTypeAndShape(output, &info))
        defer { api.ReleaseTensorTypeAndShapeInfo(info) }
        var rank = 0
        try check(api.GetDimensionsCount(info, &rank))
        guard rank == 3 else { throw OrtError(description: "output rank \(rank), expected 3") }
        var dims = [Int64](repeating: 0, count: rank)
        try check(api.GetDimensions(info, &dims, rank))
        let steps = Int(dims[1]), classes = Int(dims[2])
        guard steps > 0, classes > 1 else { throw OrtError(description: "output shape \(steps) x \(classes)") }

        var data: UnsafeMutableRawPointer?
        try check(api.GetTensorMutableData(output, &data))
        guard let data else { throw OrtError(description: "no output data") }
        let values = data.bindMemory(to: Float.self, capacity: steps * classes)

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

    private static let inputNames: [UnsafePointer<CChar>?] = [UnsafePointer(strdup("mel")), UnsafePointer(strdup("riwaya"))]
    private static let outputNames: [UnsafePointer<CChar>?] = [UnsafePointer(strdup("logprobs"))]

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
