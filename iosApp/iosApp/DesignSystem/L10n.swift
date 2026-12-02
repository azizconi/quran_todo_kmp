import ComposeApp

/// A short string in the five app languages, for the copy that only iOS has (the shared text lives in Kotlin).
extension AppLanguage {
    func pick(ru: String, en: String, tg: String, uz: String, tr: String) -> String {
        switch self {
        case .ru: return ru
        case .tg: return tg
        case .uz: return uz
        case .tr: return tr
        default: return en
        }
    }
}
