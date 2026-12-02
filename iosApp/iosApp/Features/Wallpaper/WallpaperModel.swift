import ComposeApp
import Observation
import Photos
import SwiftUI
import UIKit

/// Where the screen "Wallpaper" starts: the ayah of the sheet it was opened from (or of a link `quranhifz://wallpaper/94/5`).
struct WallpaperRequest: Identifiable, Equatable {
    let id = UUID()
    var surah: Int
    var ayah: Int
}

/// State of the wallpaper screen: the chosen range, the text of it, the style and the saving.
@MainActor
@Observable
final class WallpaperModel {
    var surah: Int
    var from: Int
    var to: Int
    #if DEBUG
    // DEBUG screenshots: `-qhWallpaperStyle paper` starts on that style.
    var style: WallpaperStyle = UserDefaults.standard.string(forKey: "qhWallpaperStyle").flatMap(WallpaperStyle.init(rawValue:)) ?? .dark
    #else
    var style: WallpaperStyle = .dark
    #endif
    private(set) var content: WallpaperContent?
    private(set) var failed = false
    private(set) var surahNames: [String] = []
    private(set) var busy = false

    @ObservationIgnored private var loadTask: Task<Void, Never>?

    init(surah: Int, ayah: Int) {
        let safe = min(max(surah, 1), 114)
        self.surah = safe
        let count = Int(QuranMeta.shared.ayahCount(surah: Int32(safe)))
        let first = min(max(ayah, 1), max(count, 1))
        from = first
        to = first
        #if DEBUG
        // DEBUG screenshots: `-qhWallpaperTo 6` makes the range first...6 (94:5-6).
        if let last = UserDefaults.standard.string(forKey: "qhWallpaperTo").flatMap(Int.init) { to = min(max(last, first), count) }
        #endif
    }

    func ayahCount(of surah: Int) -> Int { max(Int(QuranMeta.shared.ayahCount(surah: Int32(surah))), 1) }

    /// The row "Ayah · 94:5–6".
    var reference: String { WallpaperContent(surah: surah, from: from, to: to, arabic: "", translation: nil).reference() }

    func name(of surah: Int) -> String {
        surahNames.indices.contains(surah - 1) ? surahNames[surah - 1] : "№ \(surah)"
    }

    /// Picks another surah or range: `to` stays inside [from, from + 7] and the surah.
    func choose(surah newSurah: Int, from newFrom: Int, to newTo: Int, language: AppLanguage) {
        let count = ayahCount(of: newSurah)
        surah = newSurah
        from = min(max(newFrom, 1), count)
        to = min(max(newTo, from), min(count, from + WallpaperContent.maxAyahs - 1))
        reload(language: language)
    }

    func start(language: AppLanguage) {
        reload(language: language)
        guard surahNames.isEmpty else { return }
        Task {
            let names = (try? await IosAyahBridge.shared.surahNames(language: language)) ?? []
            self.surahNames = names
        }
    }

    func reload(language: AppLanguage) {
        loadTask?.cancel()
        let (s, a, b) = (surah, from, to)
        loadTask = Task { [weak self] in
            let texts = (try? await IosAyahBridge.shared.texts(surah: Int32(s), from: Int32(a), to: Int32(b), language: language)) ?? []
            guard !Task.isCancelled, let self else { return }
            guard !texts.isEmpty else { self.failed = true; return }
            self.failed = false
            let translations = texts.compactMap(\.translation)
            self.content = WallpaperContent(
                surah: s, from: a, to: b,
                arabic: texts.map(\.arabic).joined(separator: " "),
                translation: translations.isEmpty ? nil : translations.joined(separator: " "))
        }
    }

    // MARK: Output

    private func image(face: QhQuranFace, quranLabel: String) -> UIImage? {
        guard let content else { return nil }
        return WallpaperRenderer.image(style: style, content: content, face: face, quranLabel: quranLabel)
    }

    enum SaveResult { case saved, denied, failed }

    func save(face: QhQuranFace, quranLabel: String) async -> SaveResult {
        guard let image = image(face: face, quranLabel: quranLabel), let data = image.pngData() else { return .failed }
        busy = true
        defer { busy = false }
        var status = PHPhotoLibrary.authorizationStatus(for: .addOnly)
        if status == .notDetermined { status = await PHPhotoLibrary.requestAuthorization(for: .addOnly) }
        guard status == .authorized || status == .limited else { return .denied }
        do {
            try await PHPhotoLibrary.shared().performChanges {
                let request = PHAssetCreationRequest.forAsset()
                request.addResource(with: .photo, data: data, options: nil)
            }
            return .saved
        } catch {
            return .failed
        }
    }

    /// A PNG file named like "quran-hifz-94-5-6.png" for the share sheet.
    func shareFile(face: QhQuranFace, quranLabel: String) -> URL? {
        guard let image = image(face: face, quranLabel: quranLabel) else { return nil }
        return WallpaperRenderer.writePNG(image, name: "quran-hifz-" + reference.replacingOccurrences(of: ":", with: "-").replacingOccurrences(of: "\u{2013}", with: "-"))
    }
}
