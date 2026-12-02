import Foundation

/// The phoneme model of the recitation engine: Hisnlabs/tajweed-v2 (Apache-2.0), int8 ONNX, 23 MB (IOS_PRO_PLAN 6.2).
///
/// The file is not in git (it is too big for the repo history and is not needed by Android). Where it comes from, in this order:
/// 1. `tajweed-v2-int8.onnx` inside the app bundle (drop it into `Services/Recitation/Resources/` to bundle it for a release, plan 6.3);
/// 2. `Application Support/voice/tajweed-v2-int8.onnx`, put there by `ModelDownloader` on first use (SHA-256 checked).
enum RecitationModel {
    static let fileName = "tajweed-v2-int8.onnx"
    static let url = URL(string: "https://huggingface.co/Hisnlabs/tajweed-v2/resolve/main/onnx/model-int8.onnx")!
    static let sha256 = "79cca1a2fc7ef81e325a3071a5f26cfec69203ef2c63177549065cdc1022c373"
    static let megabytes = 23

    enum Failure: Error, LocalizedError {
        case http(Int), size(Int64), checksum(String), noModel
        var errorDescription: String? {
            switch self {
            case .http(let code): return "model download: HTTP \(code)"
            case .size(let bytes): return "model download: unexpected size \(bytes) bytes"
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

    /// Deletes the downloaded file (a bad or unreadable model heals by downloading again). The bundled copy is never touched.
    static func removeDownloaded() {
        try? FileManager.default.removeItem(at: downloadedURL)
    }

    /// The model file, downloaded first when it is not on the phone: a background `URLSession` (`ModelDownloader`) that goes on when the
    /// app is left or locked and resumes where it stopped. Progress is 0...1.
    static func download(progress: @escaping @Sendable (Double) -> Void) async throws -> URL {
        let watcher = Task { @MainActor in
            while !Task.isCancelled {
                if let value = ModelDownloader.shared.progress { progress(value) }
                try? await Task.sleep(for: .milliseconds(300))
            }
        }
        defer { watcher.cancel() }
        let url = try await ModelDownloader.shared.ensure()
        progress(1)
        return url
    }
}
