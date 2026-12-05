import ComposeApp
import Foundation

/// A page of the mushaf ready to draw: the Kotlin layout (`MushafPage`) and the PostScript name of its registered font, the font of
/// which print it is (`edition`; a colour font, the tajweed one, is drawn in the palette of the theme: [fontName(dark:)]).
struct MushafPageData {
    let page: MushafPage
    let fontName: String
    var fontPath: String = ""
    var edition: MushafEdition = .v1

    /// The font to draw with: the registered one, or the copy in the dark palette of a colour font in the dark.
    func fontName(dark: Bool) -> String {
        let palette = Int(edition.palette(dark: dark))
        guard palette != 0, !fontPath.isEmpty else { return fontName }
        return MushafFonts.name(path: fontPath, palette: palette) ?? fontName
    }

    func with(fontName name: String) -> MushafPageData {
        MushafPageData(page: page, fontName: name, fontPath: fontPath, edition: edition)
    }
}

/// The pages come from the shared `MushafPageProvider` (memory, pinned copy, cache, network; S2); the font file it returns is registered
/// with CoreText by `MushafFonts`.
actor MushafPageService {
    static let shared = MushafPageService()

    func load(_ page: Int, force: Bool = false) async -> MushafPageData? {
        guard let loaded = try? await IosReaderBridge.shared.mushafPages.load(page: Int32(page), force: force) else { return nil }
        guard let name = MushafFonts.register(path: loaded.fontPath) else { return nil }
        return MushafPageData(page: loaded.page, fontName: name, fontPath: loaded.fontPath, edition: loaded.edition)
    }

    /// Page 1 in `edition`, whatever edition is chosen: the sample of the font picker. Nil while it cannot be had.
    func sample(_ edition: MushafEdition) async -> MushafPageData? {
        guard let loaded = try? await IosReaderBridge.shared.mushafPages.sample(edition: edition) else { return nil }
        guard let name = MushafFonts.register(path: loaded.fontPath) else { return nil }
        return MushafPageData(page: loaded.page, fontName: name, fontPath: loaded.fontPath, edition: loaded.edition)
    }

    func prefetch(_ pages: [Int]) async {
        _ = try? await IosReaderBridge.shared.mushafPages.prefetch(pages: pages.filter { (1...604).contains($0) }.map { KotlinInt(int: Int32($0)) })
    }
}
