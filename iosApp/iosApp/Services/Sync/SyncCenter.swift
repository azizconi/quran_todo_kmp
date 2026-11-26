import ComposeApp
import Observation
import SwiftUI
import UIKit

/// iCloud sync of the progress, the khatm and the settings (task M, Hifz+).
///
/// The merge itself is the shared `SyncEngine` (rules in `sync/SyncMerge.kt`); this class decides WHEN it runs and whether it may:
/// the person turned it on, Hifz+ is active, and iCloud is reachable. If any of these is not true nothing is read or written.
///
/// Triggers: the app going to the background and coming back, `NSUbiquitousKeyValueStore.didChangeExternallyNotification` (another
/// device wrote), and a few seconds after the progress or the khatm changed (a lesson, a khatm portion).
@MainActor
@Observable
final class SyncCenter {
    static let shared = SyncCenter()

    enum Availability { case ready, signedOut, unavailable }
    enum Problem { case newerFormat, tooLarge }

    /// The switch. Stored on this phone.
    private(set) var isEnabled = UserDefaults.standard.bool(forKey: "qh.icloud.sync")
    private(set) var isSyncing = false
    private(set) var lastSyncAt: Date?
    private(set) var availability: Availability = .ready
    private(set) var problem: Problem?
    /// Bumped when data came from iCloud; the settings screen shows a toast for it.
    private(set) var receivedCount = 0

    @ObservationIgnored private let remote = ICloudKeyValueStore()
    @ObservationIgnored private let local = LocalSyncStore()
    @ObservationIgnored private var cachedEngine: SyncEngine?
    @ObservationIgnored private var started = false
    @ObservationIgnored private var changesTask: Task<Void, Never>?
    @ObservationIgnored private var settingsVM: SettingsViewModel?

    private init() {}

    /// Hifz+ is on and the person wants the sync.
    var isActive: Bool { isEnabled && HifzPlusStore.shared.isPlus }

    // MARK: Lifecycle

    /// Once, at launch (`ServicesBootstrap.register`). Starts nothing heavy while the switch is off.
    func start() {
        guard !started else { return }
        started = true
        let nc = NotificationCenter.default
        nc.addObserver(forName: NSUbiquitousKeyValueStore.didChangeExternallyNotification, object: nil, queue: .main) { [weak self] note in
            let reason = note.userInfo?[NSUbiquitousKeyValueStoreChangeReasonKey] as? Int
            Task { @MainActor in
                if reason == NSUbiquitousKeyValueStoreQuotaViolationChange { self?.problem = .tooLarge }
                await self?.sync()
            }
        }
        nc.addObserver(forName: UIApplication.willEnterForegroundNotification, object: nil, queue: .main) { [weak self] _ in
            Task { @MainActor in await self?.sync() }
        }
        nc.addObserver(forName: UIApplication.didEnterBackgroundNotification, object: nil, queue: .main) { [weak self] _ in
            Task { @MainActor in await self?.syncInBackground() }
        }
        refreshAvailability()
        if let at = engine().lastSyncAt() { lastSyncAt = Date(timeIntervalSince1970: Double(at.int64Value) / 1000) }
        if isEnabled { remote.flush() }
        watchProgress()
        Task { await sync() }
    }

    func setEnabled(_ on: Bool) {
        guard on != isEnabled else { return }
        isEnabled = on
        UserDefaults.standard.set(on, forKey: "qh.icloud.sync")
        problem = nil
        if on {
            refreshAvailability()
            guard availability == .ready else { return }
            // A phone that switches sync on is a newcomer: what iCloud already holds comes first (see `SyncMerge.localVersion`).
            engine().forgetLocalRecord()
            lastSyncAt = nil
            watchProgress()
            Task { await sync() }
        } else {
            changesTask?.cancel()
            changesTask = nil
        }
    }

    /// Not signed in to iCloud / the app has no iCloud right now.
    func refreshAvailability() {
        if FileManager.default.ubiquityIdentityToken == nil {
            availability = .signedOut
        } else if !remote.flush() {
            availability = .unavailable
        } else {
            availability = .ready
        }
    }

    // MARK: Sync

    /// Merges with iCloud now. Does nothing when sync is off, Hifz+ is not active or iCloud is not reachable.
    @discardableResult
    func sync() async -> Bool {
        guard isActive, !isSyncing else { return false }
        refreshAvailability()
        guard availability == .ready else { return false }
        isSyncing = true
        defer { isSyncing = false }
        do {
            let report = try await engine().sync()
            if report.remoteTooNew {
                problem = .newerFormat
                return false
            }
            problem = report.tooLarge ? .tooLarge : nil
            lastSyncAt = Date(timeIntervalSince1970: Double(report.at) / 1000)
            if report.pushed { remote.flush() }
            var received = report.dataChanged
            if let settings = report.settingsToApply {
                apply(settings)
                received = true
            }
            if received { receivedCount += 1 }
            return true
        } catch {
            return false
        }
    }

    private func syncInBackground() async {
        guard isActive else { return }
        var task = UIBackgroundTaskIdentifier.invalid
        task = UIApplication.shared.beginBackgroundTask(withName: "icloud-sync") {
            UIApplication.shared.endBackgroundTask(task)
        }
        await sync()
        if task != .invalid { UIApplication.shared.endBackgroundTask(task) }
    }

    /// A few seconds after the progress or the khatm changed.
    private func watchProgress() {
        guard isEnabled, changesTask == nil else { return }
        let flow = IosSync.shared.changes(engine: engine())
        changesTask = Task { [weak self] in
            do {
                for try await _ in flow {
                    guard let self, !Task.isCancelled else { return }
                    await self.sync()
                }
            } catch {}
        }
    }

    // MARK: Settings from the other phone

    /// The settings of the other phone go in through the same setters as "Restore from a file" (language and theme redraw the whole UI).
    private func apply(_ settings: BackupSettings) {
        let env = AppEnvironment.shared
        let vm = settingsVM ?? IosUi.shared.settings()
        settingsVM = vm
        IosTransferApply.shared.apply(
            settings: settings, viewModel: vm,
            setLanguage: { env.setLanguage($0) },
            setThemeMode: { mode in env.setThemeMode(mode == .dark ? .dark : .light) },
            setPalette: { palette in
                switch palette {
                case .sand: env.setPalette(.sand)
                case .ocean: env.setPalette(.ocean)
                default: env.setPalette(.forest)
                }
            }
        )
        if settings.themeFollowsSystem?.boolValue == true { env.setThemeMode(.system, reveal: false) }
        ReadingPrefs.shared.reload()
    }

    private func engine() -> SyncEngine {
        if let cachedEngine { return cachedEngine }
        let info = Bundle.main.infoDictionary
        let version = "\(info?["CFBundleShortVersionString"] as? String ?? "?") (\(info?["CFBundleVersion"] as? String ?? "?"))"
        let made = IosSync.shared.engine(remote: remote, local: local, appVersion: version)
        cachedEngine = made
        return made
    }

    // MARK: iCloud Drive copy

    /// Writes the one-file copy to iCloud Drive. False when iCloud Drive is not reachable.
    func saveDriveCopy() async -> Bool {
        guard HifzPlusStore.shared.isPlus else { return false }
        refreshAvailability()
        guard availability != .signedOut else { return false }
        do {
            let made = try await engine().makeBackup()
            return await ICloudDrive.save(text: made.text, fileName: made.fileName)
        } catch {
            return false
        }
    }
}
