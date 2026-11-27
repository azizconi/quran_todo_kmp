import SwiftUI

/// One step of the type scale: a system text style (SF Pro, Dynamic Type) with a weight. `sized(_:)` gives a fixed base size that still scales with
/// Dynamic Type (a `@ScaledMetric` in the modifier). UX26: the interface font is the system font; Arabic faces are separate (`QhArabicStyle`).
struct QhTextStyle: Equatable {
    /// Base size at the default Dynamic Type size.
    let size: CGFloat
    let lineHeight: CGFloat
    let weight: Font.Weight
    let tracking: CGFloat
    /// The system text style the size scales relative to (and the font itself, unless `custom`).
    let relativeTo: Font.TextStyle
    /// True after `sized(_:)`: the font is `.system(size:)` scaled by a metric instead of the text style.
    var custom = false

    /// The font at the default size; `QhTextModifier` swaps in the scaled size for `custom` steps.
    var font: Font { custom ? .system(size: size, weight: weight) : .system(relativeTo, weight: weight) }
    /// Extra leading to reach `lineHeight` at the base size.
    var leading: CGFloat { max(0, lineHeight - size * 1.2) }

    /// The same step in another weight ("Regular", "Medium", "SemiBold", "Bold", "ExtraBold").
    func weight(_ name: String) -> QhTextStyle {
        var w: Font.Weight
        switch name {
        case "Regular": w = .regular
        case "Medium": w = .medium
        case "SemiBold": w = .semibold
        case "Bold": w = .bold
        case "ExtraBold": w = .heavy
        default: w = weight
        }
        return QhTextStyle(size: size, lineHeight: lineHeight, weight: w, tracking: tracking, relativeTo: relativeTo, custom: custom)
    }
    /// The same step at another base size (keeps the line height ratio); it still scales with Dynamic Type.
    func sized(_ newSize: CGFloat) -> QhTextStyle {
        QhTextStyle(size: newSize, lineHeight: lineHeight * newSize / size, weight: weight, tracking: tracking, relativeTo: relativeTo, custom: true)
    }
}

/// The text scale mapped to SF Pro text styles (UX26: bases are larger than the old Manrope scale). Arabic faces are factories because they
/// depend on the chosen Quran font.
struct QhTypography: Equatable {
    /// largeTitle 34, bold: large screen title.
    var display = QhTypography.ui(34, 41, .bold, 0, .largeTitle)
    /// title 28, bold: hero heading, session summary.
    var headline = QhTypography.ui(28, 34, .bold, 0, .title)
    /// title2 22, bold: surah name on a card, sheet titles.
    var title1 = QhTypography.ui(22, 28, .bold, 0, .title2)
    /// headline 17, semibold: surah name in a row, settings items.
    var title2 = QhTypography.ui(17, 22, .semibold, 0, .headline)
    /// body 17, regular: translation, descriptions.
    var body = QhTypography.ui(17, 24, .regular, 0, .body)
    /// callout 16, medium: captions, metadata.
    var callout = QhTypography.ui(16, 22, .medium, 0, .callout)
    /// subheadline 15, semibold: chips, segments, small buttons.
    var label = QhTypography.ui(15, 20, .semibold, 0, .subheadline)
    /// caption 12, bold, tracking 0.6: section overlines (pass the text through `.uppercased()`).
    var overline = QhTypography.ui(12, 16, .bold, 0.6, .caption)

    private static func ui(_ size: CGFloat, _ lh: CGFloat, _ weight: Font.Weight, _ tracking: CGFloat, _ rel: Font.TextStyle) -> QhTextStyle {
        QhTextStyle(size: size, lineHeight: lh, weight: weight, tracking: tracking, relativeTo: rel)
    }

    /// Arabic surah name in the reader header: 30-34pt, line height 1.6x.
    func quranHeader(_ face: QhQuranFace, size: CGFloat = 32) -> QhArabicStyle { QhArabicStyle(face: face, size: size, lineFactor: 1.6) }
    /// Ayah text: `size` is `readingFontSize` (22-40), line height 1.85x.
    func quranBody(_ face: QhQuranFace, size: CGFloat = 28) -> QhArabicStyle { QhArabicStyle(face: face, size: size, lineFactor: 1.85) }
    /// Arabic surah name in lists: 19pt, line height 1.4x.
    func quranInline(_ face: QhQuranFace, size: CGFloat = 19) -> QhArabicStyle { QhArabicStyle(face: face, size: size, lineFactor: 1.4) }
}

/// Quran faces bundled with the app (UIAppFonts).
enum QhQuranFace: String, CaseIterable, Identifiable {
    case amiri, madinah, scheherazade, lateef, naskh, nastaliq, ruqaa
    var id: String { rawValue }

    var postScriptName: String {
        switch self {
        case .amiri: return "AmiriQuran-Regular"
        case .madinah: return "KFGQPCHafsEx1UthmanicScript-Reg"
        case .scheherazade: return "ScheherazadeNew-Regular"
        case .lateef: return "Lateef-Regular"
        case .naskh: return "NotoNaskhArabic-Regular"
        case .nastaliq: return "NotoNastaliqUrdu-Regular"
        case .ruqaa: return "ArefRuqaaInk-Regular"
        }
    }
}

/// An Arabic text style: face, size and the line height factor (the Arabic faces have tall ascenders and vowel marks).
struct QhArabicStyle: Equatable {
    let face: QhQuranFace
    let size: CGFloat
    let lineFactor: CGFloat

    var font: Font { .custom(face.postScriptName, size: size, relativeTo: .body) }
    var leading: CGFloat { size * (lineFactor - 1.2) }
}

/// The reading size at which the fixed Arabic sizes of the sheets and cards were drawn.
let qhArabicBaseReadingSize = 28

/// `base` (the size drawn for the default reading size of 28) scaled by the reader's Arabic size setting, factor kept between 0.85 and 1.3.
func scaledArabicSize(_ base: CGFloat, readingFontSize: Int) -> CGFloat {
    let factor = min(max(CGFloat(readingFontSize) / CGFloat(qhArabicBaseReadingSize), 0.85), 1.3)
    return base * factor
}

// MARK: - View modifiers

private struct QhTextModifier: ViewModifier {
    let style: QhTextStyle
    let color: Color?
    @ScaledMetric private var leading: CGFloat
    @ScaledMetric private var scaledSize: CGFloat

    init(style: QhTextStyle, color: Color?) {
        self.style = style
        self.color = color
        _leading = ScaledMetric(wrappedValue: style.leading, relativeTo: style.relativeTo)
        _scaledSize = ScaledMetric(wrappedValue: style.size, relativeTo: style.relativeTo)
    }

    func body(content: Content) -> some View {
        content
            .font(style.custom ? .system(size: scaledSize, weight: style.weight) : style.font)
            .tracking(style.tracking)
            .lineSpacing(leading)
            .foregroundStyle(color ?? Color.primary)
    }
}

private struct QhThemedTextModifier: ViewModifier {
    @Environment(\.qh) private var qh
    let pick: (QhTypography) -> QhTextStyle
    let color: ((QhColors) -> Color)?

    func body(content: Content) -> some View {
        content.modifier(QhTextModifier(style: pick(qh.type), color: color?(qh.colors) ?? qh.colors.ink))
    }
}

private struct QhArabicModifier: ViewModifier {
    @Environment(\.qh) private var qh
    let style: QhArabicStyle
    let color: Color?
    @ScaledMetric private var leading: CGFloat

    init(style: QhArabicStyle, color: Color?) {
        self.style = style
        self.color = color
        _leading = ScaledMetric(wrappedValue: style.leading, relativeTo: .body)
    }

    func body(content: Content) -> some View {
        content
            .font(style.font)
            .lineSpacing(leading)
            .foregroundStyle(color ?? qh.colors.ink)
    }
}

extension View {
    /// Applies a step of the scale (font, tracking, leading, Dynamic Type) and a colour from the theme (`ink` by default).
    func qhText(_ pick: @escaping (QhTypography) -> QhTextStyle, color: ((QhColors) -> Color)? = nil) -> some View {
        modifier(QhThemedTextModifier(pick: pick, color: color))
    }

    /// Arabic text with a Quran face, its leading and the `ink` colour.
    func qhArabic(_ style: QhArabicStyle, color: Color? = nil) -> some View {
        modifier(QhArabicModifier(style: style, color: color))
    }

    /// Tabular digits: counters, timers and ayah numbers do not jitter.
    func qhTabular() -> some View { monospacedDigit() }
}

// MARK: - Icons

private struct QhIconModifier: ViewModifier {
    let weight: Font.Weight
    @ScaledMetric private var scaled: CGFloat

    init(size: CGFloat, weight: Font.Weight, relativeTo: Font.TextStyle) {
        self.weight = weight
        _scaled = ScaledMetric(wrappedValue: size, relativeTo: relativeTo)
    }

    func body(content: Content) -> some View { content.font(.system(size: scaled, weight: weight)) }
}

extension View {
    /// An icon font that scales with Dynamic Type (`@ScaledMetric`-backed `.font(.system(size:weight:))`). UX26: use it instead of `.font(.system(size:))`.
    func qhIcon(_ size: CGFloat, weight: Font.Weight = .semibold, relativeTo: Font.TextStyle = .body) -> some View {
        modifier(QhIconModifier(size: size, weight: weight, relativeTo: relativeTo))
    }
}
