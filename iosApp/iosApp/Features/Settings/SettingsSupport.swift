import ComposeApp
import SwiftUI
import UIKit

// Copy accessors, links and small helpers of the S7 screens (settings, downloads, about). `Copy` keeps its own cache private, so
// these have their own, per language.

@MainActor
private enum S7CopyCache {
    static var store: [String: Any] = [:]
    static func get<T>(_ copy: Copy, _ key: String, _ make: () -> T) -> T {
        let full = "\(copy.language.name)/\(key)"
        if let hit = store[full] as? T { return hit }
        let value = make()
        store[full] = value
        return value
    }
}

extension Copy {
    var s7Settings: SettingsCopy { S7CopyCache.get(self, "settings") { IosCopy.shared.settingsCopy() } }
    var s7Audio: AudioCopy { S7CopyCache.get(self, "audio") { IosCopy.shared.audioCopy() } }
    var s7Downloads: DownloadsCopy { S7CopyCache.get(self, "downloads") { IosCopy.shared.downloadsCopy() } }
    var s7Pages: PagesCopy { S7CopyCache.get(self, "pages") { IosCopy.shared.pagesCopy() } }
    var s7Translation: TranslationCopy { S7CopyCache.get(self, "translation") { IosCopy.shared.translationCopy() } }
    var s7Widget: WidgetCopy { S7CopyCache.get(self, "widget") { IosCopy.shared.widgetCopy() } }
    var s7Features: FeaturesCopy { S7CopyCache.get(self, "features") { IosCopy.shared.featuresCopy() } }
}

/// Where things live outside the app: the privacy policy, the contact address, the store listing.
enum SettingsLinks {
    private static let policyBase = "https://azizconi.github.io/quran_todo_kmp/privacy"
    /// The developer's contact address for privacy questions (same as Android `ContactEmail`).
    static let contactEmail: String? = "azizconi1@gmail.com"
    /// The App Store id of the app (GAP-4); while empty the rate row is hidden.
    static let appStoreId = "6797550498"

    /// Russian for ru / tg / uz, English for en / tr (same rule as Android).
    static func privacyPolicy(_ language: AppLanguage) -> URL? {
        switch language {
        case .ru, .tg, .uz: return URL(string: "\(policyBase)/ru.html")
        default: return URL(string: "\(policyBase)/")
        }
    }

    static var mailto: URL? { contactEmail.flatMap { URL(string: "mailto:\($0)") } }

    static var reviewURL: URL? {
        appStoreId.isEmpty ? nil : URL(string: "itms-apps://itunes.apple.com/app/id\(appStoreId)?action=write-review")
    }

    /// "2.0.0 (12)" from the bundle.
    static var versionLabel: String {
        let info = Bundle.main.infoDictionary
        let short = info?["CFBundleShortVersionString"] as? String ?? ""
        let build = info?["CFBundleVersion"] as? String ?? ""
        if short.isEmpty { return "" }
        return build.isEmpty ? short : "\(short) (\(build))"
    }

    @MainActor
    @discardableResult
    static func open(_ url: URL?) -> Bool {
        guard let url else { return false }
        UIApplication.shared.open(url)
        return true
    }
}

/// iOS shows the system rating alert at most 3 times in 365 days and silently ignores further requests.
/// We count our own requests so the rate row never becomes a button that does nothing.
enum ReviewPromptBudget {
    private static let key = "settings.reviewPromptDates"
    private static let limit = 3
    private static let window: TimeInterval = 365 * 24 * 60 * 60

    /// True (and the request is counted) while the yearly budget is not spent.
    static func take(now: Date = Date()) -> Bool {
        let defaults = UserDefaults.standard
        let recent = (defaults.array(forKey: key) as? [Double] ?? [])
            .filter { now.timeIntervalSince1970 - $0 < window }
        guard recent.count < limit else {
            defaults.set(recent, forKey: key)
            return false
        }
        defaults.set(recent + [now.timeIntervalSince1970], forKey: key)
        return true
    }
}

/// The name of an app language in itself ("Русский", "Тоҷикӣ", "O‘zbekcha", "English", "Türkçe").
extension AppLanguage {
    var nativeLabel: String {
        switch self {
        case .ru: return "Русский"
        case .tg: return "Тоҷикӣ"
        case .uz: return "O‘zbekcha"
        case .en: return "English"
        case .tr: return "Türkçe"
        default: return name
        }
    }
}

/// A system `Section` of the settings `Form`: `SettingsSection(title: "Appearance") { row; row }`, with an optional footnote. An empty
/// `title` draws no header. The headers keep the case they are written in (capitals of Cyrillic are hard to read).
struct SettingsSection<Content: View>: View {
    @Environment(\.qh) private var qh
    let title: String
    var footnote: String?
    @ViewBuilder var content: () -> Content

    var body: some View {
        Section {
            // The rows know they sit in a `Form` (the flag is set here, not on the `Form`: sheets opened from the rows must not inherit it).
            content().qhInList()
                .listRowBackground(qh.colors.surface)
                .listRowSeparatorTint(qh.colors.hairline)
        } header: {
            if !title.isEmpty { Text(title).textCase(nil).foregroundStyle(qh.colors.inkSecondary) }
        } footer: {
            if let footnote { Text(footnote) }
        }
    }
}

/// The look of the settings-like screens (UX26): the system grouped `Form` with the bar glass of iOS 26. Put the rows inside
/// `Group { ... }.qhInList()` (not on the `Form` itself: a sheet opened from it would inherit the flag).
extension View {
    @ViewBuilder
    func qhSettingsForm() -> some View {
        if #available(iOS 26.0, *) {
            toolbarBackgroundVisibility(.hidden, for: .navigationBar).qhListBackground(grouped: true)
        } else {
            qhListBackground(grouped: true)
        }
    }
}
