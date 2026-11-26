import CryptoKit
import Foundation

/// The phoneme model of the recitation engine: Hisnlabs/tajweed-v2 (Apache-2.0), int8 ONNX, 23 MB (IOS_PRO_PLAN 6.2).
///
/// The file is not in git (it is too big for the repo history and is not needed by Android). Where it comes from, in this order:
/// 1. `tajweed-v2-int8.onnx` inside the app bundle (drop it into `Services/Recitation/Resources/` to bundle it for a release, plan 6.3);
/// 2. `Application Support/voice/tajweed-v2-int8.onnx`, put there by `download` on first use (SHA-256 checked).
enum RecitationModel {
    static let fileName = "tajweed-v2-int8.onnx"
    static let url = URL(string: "https://huggingface.co/Hisnlabs/tajweed-v2/resolve/main/onnx/model-int8.onnx")!
    static let sha256 = "79cca1a2fc7ef81e325a3071a5f26cfec69203ef2c63177549065cdc1022c373"
    static let megabytes = 23

    enum Failure: Error, LocalizedError {
        case http(Int), checksum(String), noModel
        var errorDescription: String? {
            switch self {
            case .http(let code): return "model download: HTTP \(code)"
            case .checksum(let hash): return "model download: SHA-256 mismatch \(hash)"
            case .noModel: return "no model file (bundle or Application Support)"
            }
        }
    }

    static var downloadedURL: URL {
        let base = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        return base.appendingPathComponent("voice", isDirectory: true).appendingPathComponent(fileName)
    }

    /// The file to load, or nil when there is none yet.
    static func available() -> URL? {
        if let bundled = Bundle.main.url(forResource: "tajweed-v2-int8", withExtension: "onnx") { return bundled }
        let file = downloadedURL
        return FileManager.default.fileExists(atPath: file.path) ? file : nil
    }

    /// Downloads the model to Application Support, checks its SHA-256, moves it into place. Progress is 0...1 (-1: unknown size).
    static func download(progress: @escaping @Sendable (Double) -> Void) async throws -> URL {
        let target = downloadedURL
        try FileManager.default.createDirectory(at: target.deletingLastPathComponent(), withIntermediateDirectories: true)
        let (bytes, response) = try await URLSession.shared.bytes(from: url)
        if let http = response as? HTTPURLResponse, http.statusCode != 200 { throw Failure.http(http.statusCode) }
        let total = response.expectedContentLength
        let part = target.appendingPathExtension("part")
        FileManager.default.createFile(atPath: part.path, contents: nil)
        let handle = try FileHandle(forWritingTo: part)
        defer { try? handle.close(); try? FileManager.default.removeItem(at: part) }
        var hasher = SHA256()
        var buffer = Data(capacity: 64 * 1024)
        var done: Int64 = 0
        for try await byte in bytes {
            buffer.append(byte)
            if buffer.count >= 64 * 1024 {
                hasher.update(data: buffer)
                try handle.write(contentsOf: buffer)
                done += Int64(buffer.count)
                buffer.removeAll(keepingCapacity: true)
                progress(total > 0 ? Double(done) / Double(total) : -1)
            }
        }
        if !buffer.isEmpty {
            hasher.update(data: buffer)
            try handle.write(contentsOf: buffer)
        }
        let hash = hasher.finalize().map { String(format: "%02x", $0) }.joined()
        guard hash == sha256 else { throw Failure.checksum(hash) }
        try handle.close()
        try? FileManager.default.removeItem(at: target)
        try FileManager.default.moveItem(at: part, to: target)
        // Not part of the user's backup: it can be downloaded again.
        var values = URLResourceValues()
        values.isExcludedFromBackup = true
        var out = target
        try? out.setResourceValues(values)
        progress(1)
        return target
    }
}
