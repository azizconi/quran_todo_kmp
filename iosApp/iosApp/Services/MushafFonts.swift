import CoreText
import SwiftUI
import UIKit

/// The per-page fonts of the mushaf (KFGQPC, one font file per page): the shared store gives the path of the file
/// (`LoadedPage.fontPath`); this registers it with CoreText for the process and gives the font.
///
/// `MushafFonts.font(path:size:)` returns nil when the file is not a font (the screen then shows its "page not loaded" placeholder).
enum MushafFonts {
    private static var names: [String: String] = [:]
    private static let lock = NSLock()

    /// The PostScript name of the font in the file at [path], registered for this process (once per path).
    static func register(path: String) -> String? {
        lock.lock()
        defer { lock.unlock() }
        if let known = names[path] { return known }
        let url = URL(fileURLWithPath: path) as CFURL
        guard let descriptors = CTFontManagerCreateFontDescriptorsFromURL(url) as? [CTFontDescriptor],
              let descriptor = descriptors.first,
              let name = CTFontDescriptorCopyAttribute(descriptor, kCTFontNameAttribute) as? String else { return nil }
        var error: Unmanaged<CFError>?
        // Already registered (another page of the same file, a second start of the screen) is not a failure.
        if !CTFontManagerRegisterFontsForURL(url, .process, &error) {
            let code = error.map { CFErrorGetCode($0.takeRetainedValue()) }
            // 105: kCTFontManagerErrorAlreadyRegistered.
            if code != 105 { return nil }
        }
        names[path] = name
        return name
    }

    static func uiFont(path: String, size: CGFloat) -> UIFont? {
        register(path: path).flatMap { UIFont(name: $0, size: size) }
    }

    /// The fonts in another palette, made in memory (never registered: they have the PostScript name of the file), by their keys.
    private static var keyed: [String: CTFontDescriptor] = [:]

    /// The name (or the key) of the page font at `path` drawn in `palette` (a colour font, the tajweed one: 1 is its dark palette).
    /// Palette 0 is the registered file; another palette is a copy in memory whose first palette is that one ([selectPalette]).
    static func name(path: String, palette: Int) -> String? {
        if palette == 0 { return register(path: path) }
        let key = "mushaf-palette:\(palette):\(path)"
        lock.lock()
        defer { lock.unlock() }
        if keyed[key] != nil { return key }
        guard let data = FileManager.default.contents(atPath: path),
              let patched = selectPalette(data, palette),
              let descriptor = CTFontManagerCreateFontDescriptorFromData(patched as CFData) else { return nil }
        keyed[key] = descriptor
        return key
    }

    /// The font for a name from [name(path:palette:)] or [register(path:)], or any registered font name.
    static func uiFont(name: String, size: CGFloat) -> UIFont? {
        lock.lock()
        let descriptor = keyed[name]
        lock.unlock()
        if let descriptor { return CTFontCreateWithFontDescriptor(descriptor, size, nil) as UIFont }
        return UIFont(name: name, size: size)
    }

    /// A copy of the font whose palette 0 is palette `index` of its `CPAL` table: the 2-byte index of the first palette's colours is
    /// set to that of `index`; nothing else changes (Kotlin `MushafFontPalette.select` does the same for Android).
    static func selectPalette(_ font: Data, _ index: Int) -> Data? {
        if index == 0 { return font }
        var b = [UInt8](font)
        guard index > 0, b.count >= 12 else { return nil }
        func u16(_ i: Int) -> Int { Int(b[i]) << 8 | Int(b[i + 1]) }
        func u32(_ i: Int) -> Int { Int(b[i]) << 24 | Int(b[i + 1]) << 16 | Int(b[i + 2]) << 8 | Int(b[i + 3]) }
        for table in 0..<u16(4) {
            let record = 12 + 16 * table
            guard record + 16 <= b.count else { return nil }
            guard b[record] == 0x43, b[record + 1] == 0x50, b[record + 2] == 0x41, b[record + 3] == 0x4C else { continue }
            let cpal = u32(record + 8)
            guard cpal + 12 <= b.count else { return nil }
            let palettes = u16(cpal + 4)
            guard index < palettes, cpal + 12 + 2 * palettes <= b.count else { return nil }
            b[cpal + 12] = b[cpal + 12 + 2 * index]
            b[cpal + 13] = b[cpal + 13 + 2 * index]
            return Data(b)
        }
        return nil
    }

    static func font(path: String, size: CGFloat) -> Font? {
        register(path: path).map { Font.custom($0, fixedSize: size) }
    }
}
