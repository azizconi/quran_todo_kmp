import ComposeApp
import Foundation

#if canImport(OnnxRuntimeC)
import OnnxRuntimeC

/// The phoneme model on the phone: ONNX Runtime (official Microsoft build, C API), CPU execution provider (IOS_PRO_PLAN 6.3).
/// Takes the finished log-mel of the shared `PhonemeHearing`, runs `tajweed-v2-int8.onnx` and gives its log-probabilities
/// (`logProbs`, for the shared forced alignment) or the greedy script made from them (`hear`), as Android does. Both block: call
/// them off the main thread (the shared `LiveFollower` is driven from a background queue).
final class OnnxHearing: NSObject, ProbHearing {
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
        let probs = logProbs(mel: mel, frames: frames)
        return PhonemeClasses.shared.greedy(logProbs: probs, steps: probs.size / PhonemeClasses.shared.Count)
    }

    func logProbs(mel: KotlinFloatArray, frames: Int32) -> KotlinFloatArray {
        lock.lock(); defer { lock.unlock() }
        do {
            let probs = try run(mel: mel, frames: Int(frames))
            failures = 0
            return probs
        } catch {
            // Not a silent empty answer: the loop that owns the microphone listens for this and ends in its `failed` state.
            NSLog("RECITATION hear failed: \(error)")
            failures += 1
            if failures == 2 { NotificationCenter.default.post(name: .recitationHearingFailed, object: nil, userInfo: ["error": "\(error)"]) }
            return KotlinFloatArray(size: 0)
        }
    }

    private func check(_ status: OpaquePointer?) throws {
        guard let status else { return }
        let message = api.GetErrorMessage(status).map { String(cString: $0) } ?? "unknown error"
        api.ReleaseStatus(status)
        throw OrtError(description: message)
    }

    private func run(mel: KotlinFloatArray, frames: Int) throws -> KotlinFloatArray {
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
        guard steps > 0, classes == Int(PhonemeClasses.shared.Count) else { throw OrtError(description: "output shape \(steps) x \(classes)") }

        var data: UnsafeMutableRawPointer?
        try check(api.GetTensorMutableData(output, &data))
        guard let data else { throw OrtError(description: "no output data") }
        let values = data.bindMemory(to: Float.self, capacity: steps * classes)
        // One bridge call for the whole output, not one per value.
        return IosRecitationNative.shared.floatsFrom(pointer: values, count: Int32(steps * classes))
    }

    private static let inputNames: [UnsafePointer<CChar>?] = [UnsafePointer(strdup("mel")), UnsafePointer(strdup("riwaya"))]
    private static let outputNames: [UnsafePointer<CChar>?] = [UnsafePointer(strdup("logprobs"))]

    private static let mels = 80
}
#endif
