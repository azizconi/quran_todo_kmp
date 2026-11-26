import ComposeApp
import Foundation

/// The iCloud key-value store (1 MB in all) as the shared `SyncKeyValueStore`. Reads and writes are local and cheap; the system uploads in
/// its own time and tells us about changes of other devices with `didChangeExternallyNotification`.
final class ICloudKeyValueStore: NSObject, SyncKeyValueStore {
    private let store = NSUbiquitousKeyValueStore.default

    func get(key: String) -> String? { store.string(forKey: key) }
    func put(key: String, value: String) { store.set(value, forKey: key) }
    func remove(key: String) { store.removeObject(forKey: key) }

    /// Asks the system to upload / fetch soon. False when the app has no iCloud key-value entitlement or iCloud is off.
    @discardableResult func flush() -> Bool { store.synchronize() }
}

/// The record of the last sync kept on this phone only (what both sides held, and when it ended).
final class LocalSyncStore: NSObject, SyncKeyValueStore {
    private let defaults = UserDefaults.standard
    private func name(_ key: String) -> String { "qh.sync.local." + key }

    func get(key: String) -> String? { defaults.string(forKey: name(key)) }
    func put(key: String, value: String) { defaults.set(value, forKey: name(key)) }
    func remove(key: String) { defaults.removeObject(forKey: name(key)) }
}
