import CoreText
import Foundation

/// Text preparation for the Quran faces, shared by the reader, the wallpapers and the widgets: the Madinah face has no usable glyph
/// for U+06DF (small high rounded zero), which would show as a dotted circle, so there it is drawn as the sukun (U+0652) that stands for
/// it in the same text.
enum QuranGlyphs {
    static func prepare(_ text: String, face: QhQuranFace) -> String {
        face == .madinah ? text.replacingOccurrences(of: "\u{06DF}", with: "\u{0652}") : text
    }

    /// The Arabic characters of [text] that the font [postScriptName] cannot draw (they would show as a dotted circle or a box).
    static func missing(in text: String, postScriptName: String) -> Set<UInt32> {
        let font = CTFontCreateWithName(postScriptName as CFString, 20, nil)
        var out = Set<UInt32>()
        for scalar in Set(text.unicodeScalars) where scalar.value > 0x7F && !scalar.properties.isWhitespace {
            var chars = [UniChar](repeating: 0, count: 2)
            let length = scalar.utf16.count
            for (i, unit) in scalar.utf16.enumerated() { chars[i] = unit }
            var glyphs = [CGGlyph](repeating: 0, count: 2)
            if !CTFontGetGlyphsForCharacters(font, chars, &glyphs, length) || glyphs[0] == 0 { out.insert(scalar.value) }
        }
        return out
    }
}
