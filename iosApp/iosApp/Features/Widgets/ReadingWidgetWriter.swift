import ComposeApp
import Foundation
import WidgetKit

/// Words the reading widgets show, in the language of the app (the widget has no copy of its own: it prints what is written here).
struct ReadingWidgetCopy {
    let continueTitle: String
    let listen: String
    let ayahOfDay: String
    let ayahWord: String
    let startReading: String

    static func of(_ language: AppLanguage) -> ReadingWidgetCopy {
        switch language {
        case .ru: return ReadingWidgetCopy(continueTitle: "Продолжить чтение", listen: "Слушать", ayahOfDay: "Аят дня", ayahWord: "аят", startReading: "Начать с Аль-Фатихи")
        case .tg: return ReadingWidgetCopy(continueTitle: "Давом додани хониш", listen: "Шунидан", ayahOfDay: "Оятӣ рӯз", ayahWord: "оят", startReading: "Аз Ал-Фотиҳа оғоз кунед")
        case .uz: return ReadingWidgetCopy(continueTitle: "O‘qishni davom ettirish", listen: "Tinglash", ayahOfDay: "Kun oyati", ayahWord: "oyat", startReading: "Fotiha surasidan boshlang")
        case .tr: return ReadingWidgetCopy(continueTitle: "Okumaya devam et", listen: "Dinle", ayahOfDay: "Günün ayeti", ayahWord: "ayet", startReading: "Fâtiha ile başla")
        default: return ReadingWidgetCopy(continueTitle: "Continue reading", listen: "Listen", ayahOfDay: "Ayah of the day", ayahWord: "ayah", startReading: "Start with Al-Fatihah")
        }
    }
}

/// Writes `reading_widget.json` into the App Group for the widgets "Continue reading" and "Ayah of the day": the place where the person
/// stopped, and the ayah of each of the next days with its Arabic text and the chosen translation (a widget has no database). Called when
/// the app goes to the background or comes back, and when the language changes.
@MainActor
enum ReadingWidgetWriter {
    nonisolated static let appGroup = "group.tj.app.quran-todo"
    static let fileName = "reading_widget.json"
    /// The days ahead that are written; a widget that is not refreshed for longer shows the last day it knows.
    static let daysAhead = 14

    private static var running: Task<Void, Never>?
    private static var daysKey: String?
    private static var days: [[String: Any]] = []

    static func refresh(language: AppLanguage) {
        running?.cancel()
        running = Task { await write(language: language) }
    }

    static func languageCode(_ language: AppLanguage) -> String {
        switch language {
        case .ru: return "ru"
        case .tg: return "tg"
        case .uz: return "uz"
        case .tr: return "tr"
        default: return "en"
        }
    }

    private static func write(language: AppLanguage) async {
        guard let folder = FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: appGroup) else { return }
        let copy = ReadingWidgetCopy.of(language)
        let names = (try? await IosAyahBridge.shared.surahNames(language: language)) ?? []
        guard !Task.isCancelled else { return }
        func name(_ surah: Int) -> String { names.indices.contains(surah - 1) ? names[surah - 1] : "№ \(surah)" }

        var json: [String: Any] = [
            "version": 1,
            "language": languageCode(language),
            "palette": (ThemeStorage.shared.getSavedThemePalette()?.name ?? "FOREST").lowercased(),
            "face": ReadingPrefs.shared.face.rawValue,
            "updatedAt": Date().timeIntervalSince1970,
            "labels": ["continue": copy.continueTitle, "listen": copy.listen, "ayahOfDay": copy.ayahOfDay, "startReading": copy.startReading],
        ]
        if let last = IosUi.shared.uiPrefs.lastReadPosition.value {
            let surah = Int(last.surah)
            let ayah = last.ayahInSurah.map { Int(truncating: $0) } ?? 1
            json["last"] = ["surah": surah, "ayah": ayah, "surahName": name(surah),
                            "ayahCount": Int(QuranMeta.shared.ayahCount(surah: Int32(surah))), "ayahWord": copy.ayahWord] as [String: Any]
        }

        // The texts of the next days change only with the day, the language or the chosen translation.
        let today = DayAyah.epochDay()
        let edition = TranslationChoice.shared.selection.editionFor(language: language).key
        let key = "\(languageCode(language))|\(edition)|\(today)"
        if key != daysKey || days.isEmpty {
            var written: [[String: Any]] = []
            for offset in 0..<daysAhead {
                let day = today + offset
                let ref = DayAyah.pick(epochDay: day)
                let texts = (try? await IosAyahBridge.shared.texts(surah: Int32(ref.surah), from: Int32(ref.ayah), to: Int32(ref.ayah), language: language)) ?? []
                guard let text = texts.first, !Task.isCancelled else { continue }
                var entry: [String: Any] = ["epochDay": day, "surah": ref.surah, "ayah": ref.ayah, "surahName": name(ref.surah), "arabic": QuranGlyphs.prepare(text.arabic, face: ReadingPrefs.shared.face)]
                if let translation = text.translation { entry["translation"] = WallpaperContent.withoutFootnoteMarks(translation) }
                written.append(entry)
            }
            guard !Task.isCancelled else { return }
            if !written.isEmpty { days = written; daysKey = key }
        }
        json["days"] = days

        guard let data = try? JSONSerialization.data(withJSONObject: json) else { return }
        let target = folder.appendingPathComponent(fileName)
        let temporary = folder.appendingPathComponent(fileName + ".tmp")
        do {
            try data.write(to: temporary, options: .atomic)
            _ = try FileManager.default.replaceItemAt(target, withItemAt: temporary)
        } catch {
            try? data.write(to: target, options: .atomic)
        }
        WidgetCenter.shared.reloadTimelines(ofKind: "ContinueWidget")
        WidgetCenter.shared.reloadTimelines(ofKind: "AyahOfDayWidget")
    }
}

/// The "Listen" button of the widget cannot start the player itself (a widget extension has no audio session): it leaves a note in the
/// App Group and opens the app, which picks the note up when it becomes active and starts the surah on the mini player.
enum ListenHandoff {
    static let key = "listen_request"
    /// A note older than this is a leftover and is ignored.
    static let freshSeconds: TimeInterval = 120

    /// The surah and ayah to start, once; nil when there is none or it is old.
    static func take(now: Date = .now, defaults: UserDefaults? = UserDefaults(suiteName: ReadingWidgetWriter.appGroup)) -> ListenRequest? {
        guard let defaults, let note = defaults.dictionary(forKey: key) else { return nil }
        defaults.removeObject(forKey: key)
        return parse(note, now: now)
    }

    static func parse(_ note: [String: Any], now: Date) -> ListenRequest? {
        guard let surah = note["surah"] as? Int, (1...114).contains(surah), let at = note["at"] as? Double,
              now.timeIntervalSince1970 - at <= freshSeconds, now.timeIntervalSince1970 - at >= -5 else { return nil }
        return ListenRequest(surah: surah, ayah: max(note["ayah"] as? Int ?? 1, 1))
    }
}
