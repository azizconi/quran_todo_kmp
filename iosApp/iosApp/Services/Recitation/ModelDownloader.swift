import CryptoKit
import Foundation
import Observation

/// Downloads the phoneme model (23 MB) with a background `URLSession`, so the transfer goes on when the app is left, the screen is
/// locked or the system ends the app, and is picked up again at the next launch (the session is created at launch, see
/// `ServicesBootstrap.register`). One task at a time, marked with `taskDescription = "voice-model"`: a second request attaches to the
/// running task instead of starting another. A failed transfer keeps its resume data and the next try continues from there.
///
/// Everything runs on the main queue (the session's delegate queue is the main queue), so the state is plain main-actor state.
/// Nothing cancels the task on `scenePhase`.
@MainActor
@Observable
final class ModelDownloader: NSObject, URLSessionDownloadDelegate {
    static let shared = ModelDownloader()

    /// The identifier of the session: the bundle id plus a suffix, distinct from `BackgroundFetch.IDENTIFIER` of the shared layer.
    nonisolated static let identifier = "tj.app.quran-todo.voice-model"
    private nonisolated static let taskTag = "voice-model"
    /// Sanity window of the file size (the model is about 24 MB).
    private nonisolated static let sizeRange: ClosedRange<Int64> = 18_000_000 ... 45_000_000
    private static let maxAutomaticRetries = 3

    /// 0...1 while a transfer runs (the real share of the reattached task after a relaunch), nil otherwise.
    private(set) var progress: Double?
    /// True from the first byte to the end of the check.
    private(set) var isRunning = false
    private(set) var lastError: Error?

    @ObservationIgnored private var _session: URLSession?
    @ObservationIgnored private var waiters: [CheckedContinuation<URL, Error>] = []
    @ObservationIgnored private var starting = false
    @ObservationIgnored private var retries = 0
    @ObservationIgnored private var usedResumeData = false
    @ObservationIgnored private var finishedWithResult = false
    @ObservationIgnored private var backgroundCompletion: (() -> Void)?
    @ObservationIgnored private var lastPublished = -1.0

    private var session: URLSession {
        if let _session { return _session }
        let configuration = URLSessionConfiguration.background(withIdentifier: Self.identifier)
        configuration.sessionSendsLaunchEvents = true
        configuration.isDiscretionary = false
        configuration.allowsCellularAccess = true
        configuration.waitsForConnectivity = true
        configuration.timeoutIntervalForResource = 24 * 3600
        let created = URLSession(configuration: configuration, delegate: self, delegateQueue: .main)
        _session = created
        return created
    }

    // MARK: Launch and system events

    /// Creates the session (so the delegate gets the events of an earlier process) and attaches to a transfer that is already running.
    func activate() {
        guard RecitationModel.available() == nil else { return }
        let session = session
        session.getAllTasks { tasks in
            Task { @MainActor in
                if let task = Self.ours(in: tasks) { self.attach(to: task) }
            }
        }
    }

    /// `handleEventsForBackgroundURLSession` of our identifier: the handler is called when the session has delivered its events.
    func setBackgroundCompletion(_ handler: @escaping () -> Void) {
        backgroundCompletion = handler
        _ = session
    }

    nonisolated func urlSessionDidFinishEvents(forBackgroundURLSession session: URLSession) {
        MainActor.assumeIsolated {
            let handler = backgroundCompletion
            backgroundCompletion = nil
            handler?()
        }
    }

    // MARK: Asking for the model

    /// The model file: at once when it is on the phone, else after the download (started now, or the running one). Throws when it fails.
    func ensure() async throws -> URL {
        if let url = RecitationModel.available() { return url }
        return try await withCheckedThrowingContinuation { continuation in
            waiters.append(continuation)
            startIfNeeded()
        }
    }

    private func startIfNeeded() {
        guard !isRunning, !starting else { return }
        starting = true
        lastError = nil
        retries = 0
        setProgress(0)
        isRunning = true
        session.getAllTasks { tasks in
            Task { @MainActor in
                self.starting = false
                if let task = Self.ours(in: tasks) {
                    self.attach(to: task)
                } else {
                    self.startTask(resume: true)
                }
            }
        }
    }

    private nonisolated static func ours(in tasks: [URLSessionTask]) -> URLSessionDownloadTask? {
        tasks.compactMap { $0 as? URLSessionDownloadTask }
            .first { $0.taskDescription == taskTag && ($0.state == .running || $0.state == .suspended) }
    }

    private func attach(to task: URLSessionDownloadTask) {
        isRunning = true
        finishedWithResult = false
        let expected = task.countOfBytesExpectedToReceive > 0 ? task.countOfBytesExpectedToReceive : Int64(RecitationModel.megabytes) * 1_048_576
        setProgress(min(0.99, Double(task.countOfBytesReceived) / Double(expected)))
        if task.state == .suspended { task.resume() }
    }

    private func startTask(resume: Bool) {
        let session = session
        finishedWithResult = false
        let task: URLSessionDownloadTask
        if resume, let data = Self.savedResumeData() {
            task = session.downloadTask(withResumeData: data)
            usedResumeData = true
        } else {
            task = session.downloadTask(with: RecitationModel.url)
            usedResumeData = false
        }
        task.taskDescription = Self.taskTag
        isRunning = true
        task.resume()
    }

    // MARK: Delegate

    nonisolated func urlSession(_ session: URLSession, downloadTask: URLSessionDownloadTask, didWriteData bytesWritten: Int64,
                                totalBytesWritten: Int64, totalBytesExpectedToWrite: Int64) {
        MainActor.assumeIsolated {
            // The size can be unknown behind the redirect to the CDN: use the known size of the model then.
            let total = totalBytesExpectedToWrite > 0 ? totalBytesExpectedToWrite : Int64(RecitationModel.megabytes) * 1_048_576
            setProgress(min(0.99, Double(totalBytesWritten) / Double(total)))
        }
    }

    /// The temporary file is deleted when this returns: it is checked and moved here, synchronously.
    nonisolated func urlSession(_ session: URLSession, downloadTask: URLSessionDownloadTask, didFinishDownloadingTo location: URL) {
        MainActor.assumeIsolated {
            finishedWithResult = true
            do {
                let code = (downloadTask.response as? HTTPURLResponse)?.statusCode ?? 0
                guard code == 200 else { throw RecitationModel.Failure.http(code) }
                let size = (try FileManager.default.attributesOfItem(atPath: location.path)[.size] as? NSNumber)?.int64Value ?? 0
                guard Self.sizeRange.contains(size) else { throw RecitationModel.Failure.size(size) }
                let hash = try Self.sha256(of: location)
                guard hash == RecitationModel.sha256 else { throw RecitationModel.Failure.checksum(hash) }
                let target = RecitationModel.downloadedURL
                try FileManager.default.createDirectory(at: target.deletingLastPathComponent(), withIntermediateDirectories: true)
                try? FileManager.default.removeItem(at: target)
                try FileManager.default.moveItem(at: location, to: target)
                // Not part of the user's backup: it can be downloaded again.
                var values = URLResourceValues()
                values.isExcludedFromBackup = true
                var out = target
                do { try out.setResourceValues(values) } catch { NSLog("RECITATION model: could not exclude from backup: \(error)") }
                Self.clearResumeData()
                succeed(target)
            } catch {
                Self.clearResumeData()
                fail(error)
            }
        }
    }

    nonisolated func urlSession(_ session: URLSession, task: URLSessionTask, didCompleteWithError error: Error?) {
        guard let error else { return }
        MainActor.assumeIsolated {
            guard task.taskDescription == Self.taskTag, !finishedWithResult else { return }
            let ns = error as NSError
            let resume = ns.userInfo[NSURLSessionDownloadTaskResumeData] as? Data
            NSLog("RECITATION model download error: \(ns.domain) \(ns.code), resume data \(resume?.count ?? 0) bytes")
            if let resume { Self.save(resumeData: resume) }
            if usedResumeData, resume == nil {
                // The resume data was refused (the signed link of the CDN ran out, the file changed): start again from the beginning.
                Self.clearResumeData()
                startTask(resume: false)
                return
            }
            if ns.code == NSURLErrorCancelled && resume == nil { fail(error); return }
            retries += 1
            if retries <= Self.maxAutomaticRetries {
                Task { @MainActor in
                    try? await Task.sleep(for: .seconds(Double(retries) * 2))
                    self.startTask(resume: true)
                }
            } else {
                fail(error)
            }
        }
    }

    // MARK: Result

    private func succeed(_ url: URL) {
        isRunning = false
        progress = nil
        lastPublished = -1
        lastError = nil
        let pending = waiters
        waiters = []
        pending.forEach { $0.resume(returning: url) }
    }

    private func fail(_ error: Error) {
        isRunning = false
        progress = nil
        lastPublished = -1
        lastError = error
        let pending = waiters
        waiters = []
        pending.forEach { $0.resume(throwing: error) }
    }

    private func setProgress(_ value: Double) {
        // One update per percent is enough for the screen.
        guard value - lastPublished >= 0.01 || value == 0 else { return }
        lastPublished = value
        progress = value
    }

    // MARK: Files

    private nonisolated static func sha256(of file: URL) throws -> String {
        let handle = try FileHandle(forReadingFrom: file)
        defer { try? handle.close() }
        var hasher = SHA256()
        while let chunk = try handle.read(upToCount: 1_048_576), !chunk.isEmpty { hasher.update(data: chunk) }
        return hasher.finalize().map { String(format: "%02x", $0) }.joined()
    }

    private nonisolated static var resumeFile: URL {
        RecitationModel.downloadedURL.deletingLastPathComponent().appendingPathComponent("model.resume")
    }

    private nonisolated static func savedResumeData() -> Data? { try? Data(contentsOf: resumeFile) }

    private nonisolated static func save(resumeData: Data) {
        try? FileManager.default.createDirectory(at: resumeFile.deletingLastPathComponent(), withIntermediateDirectories: true)
        try? resumeData.write(to: resumeFile, options: .atomic)
    }

    private nonisolated static func clearResumeData() { try? FileManager.default.removeItem(at: resumeFile) }
}
