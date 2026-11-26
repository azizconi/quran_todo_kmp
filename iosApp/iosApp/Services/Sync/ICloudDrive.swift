import ComposeApp
import Foundation

/// «Копия в iCloud Drive»: one backup file (the same JSON as "Save a copy") in the Documents folder of the app's ubiquity container.
/// Nothing here runs unless the person turned it on and has Hifz+; iCloud being off just returns nil / an empty list.
enum ICloudDrive {
    static let containerID = "iCloud.tj.app.quran-todo"
    private static let keepCount = 7
    private static let lastKey = "qh.icloud.drive.last"

    struct Backup: Identifiable, Equatable {
        let url: URL
        let name: String
        let date: Date
        var id: String { name }
    }

    /// The date of the last copy this phone wrote.
    static var lastBackup: Date? { UserDefaults.standard.object(forKey: lastKey) as? Date }

    /// `Documents` of the ubiquity container, created when missing. Resolved off the main thread (the first call can take a moment).
    private static func documents() async -> URL? {
        await Task.detached(priority: .utility) {
            guard let root = FileManager.default.url(forUbiquityContainerIdentifier: containerID) else { return nil }
            let docs = root.appendingPathComponent("Documents", isDirectory: true)
            try? FileManager.default.createDirectory(at: docs, withIntermediateDirectories: true)
            return docs
        }.value
    }

    /// Writes [text] as [fileName] (the same day overwrites) and keeps the newest few files. False when iCloud Drive is not reachable.
    static func save(text: String, fileName: String) async -> Bool {
        guard let docs = await documents() else { return false }
        let ok: Bool = await Task.detached(priority: .utility) {
            let target = docs.appendingPathComponent(fileName)
            var failed = false
            var coordinationError: NSError?
            NSFileCoordinator(filePresenter: nil).coordinate(writingItemAt: target, options: .forReplacing, error: &coordinationError) { url in
                do { try text.write(to: url, atomically: true, encoding: .utf8) } catch { failed = true }
            }
            if coordinationError != nil || failed { return false }
            prune(in: docs)
            return true
        }.value
        if ok { UserDefaults.standard.set(Date(), forKey: lastKey) }
        return ok
    }

    /// The copies in iCloud Drive, newest first. A file that is not downloaded yet (a `.name.icloud` placeholder) is listed under its real name.
    static func list() async -> [Backup] {
        guard let docs = await documents() else { return [] }
        return await Task.detached(priority: .utility) { entries(in: docs) }.value
    }

    /// Copies [copy] to `tmp/transfer-in/` (downloading it first when needed) and returns the `file://` location for `SettingsViewModel.importFrom`.
    static func stage(_ copy: Backup) async -> String? {
        await Task.detached(priority: .userInitiated) {
            let folder = FileManager.default.temporaryDirectory.appendingPathComponent("transfer-in", isDirectory: true)
            try? FileManager.default.removeItem(at: folder)
            do { try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true) } catch { return nil }
            let target = folder.appendingPathComponent(copy.name)
            var result: String?
            var coordinationError: NSError?
            // A coordinated read waits for the download of an evicted file.
            NSFileCoordinator(filePresenter: nil).coordinate(readingItemAt: copy.url, options: [], error: &coordinationError) { url in
                if (try? FileManager.default.copyItem(at: url, to: target)) != nil { result = target.absoluteString }
            }
            return coordinationError == nil ? result : nil
        }.value
    }

    // MARK: Files

    private static func entries(in docs: URL) -> [Backup] {
        let names = (try? FileManager.default.contentsOfDirectory(atPath: docs.path)) ?? []
        var copies: [Backup] = []
        for raw in names {
            var name = raw
            if name.hasPrefix("."), name.hasSuffix(".icloud") { name = String(name.dropFirst().dropLast(".icloud".count)) }
            guard name.hasPrefix("quran-hifz-"), name.hasSuffix(".json") else { continue }
            let url = docs.appendingPathComponent(name)
            let placeholder = docs.appendingPathComponent(raw)
            let values = try? placeholder.resourceValues(forKeys: [.contentModificationDateKey])
            copies.append(Backup(url: url, name: name, date: values?.contentModificationDate ?? .distantPast))
        }
        return copies.sorted { $0.name > $1.name }
    }

    private static func prune(in docs: URL) {
        let all = entries(in: docs)
        guard all.count > keepCount else { return }
        for old in all.dropFirst(keepCount) {
            var error: NSError?
            NSFileCoordinator(filePresenter: nil).coordinate(writingItemAt: old.url, options: .forDeleting, error: &error) { url in
                try? FileManager.default.removeItem(at: url)
            }
        }
    }
}
