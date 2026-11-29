import SwiftUI
import UIKit

/// The picture of a wallpaper: 430 x 932 points, drawn at scale 3 it is 1290 x 2796 pixels. No logo, only the name «Quran Hifz» small at the bottom. The top third stays empty (the clock
/// of the lock screen sits there). The only ornaments are a thin frame and soft colour fields: no stars, no number rings.
struct WallpaperCard: View {
    static let size = CGSize(width: 430, height: 932)
    static let scale: CGFloat = 3

    let style: WallpaperStyle
    let content: WallpaperContent
    let face: QhQuranFace
    /// "Quran" in the language of the app ("Коран"); the dark style prints it in capitals before the reference.
    let quranLabel: String

    private var palette: Palette { Palette.of(style) }
    private var translation: String? {
        // QuranEnc text is never changed: the footnote marks [n] stay, drawn smaller and paler (`translationText`).
        content.translation.flatMap { $0.isEmpty ? nil : $0 }
    }

    var body: some View {
        ZStack {
            background
            VStack(spacing: 0) {
                Color.clear.frame(height: Self.size.height * 0.34)
                column
                    .padding(.horizontal, style == .emerald ? 52 : 40)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: style == .arabicOnly ? .center : .top)
                Color.clear.frame(height: 88)
            }
        }
        .overlay(alignment: .bottom) {
            // A modest signature (the name of the app, no logo, no ornament) so a shared picture can be traced back.
            Text(verbatim: "Quran Hifz").font(ui("SemiBold", 11)).tracking(1.6).foregroundStyle(palette.tertiary).padding(.bottom, 44)
        }
        .frame(width: Self.size.width, height: Self.size.height)
        .clipped()
    }

    // MARK: Background

    @ViewBuilder
    private var background: some View {
        switch style {
        case .dark: Color.black
        case .paper: palette.bg
        case .emerald:
            ZStack {
                palette.bg
                RoundedRectangle(cornerRadius: 44, style: .continuous)
                    .strokeBorder(palette.accent.opacity(0.75), lineWidth: 1)
                    .padding(22)
                RoundedRectangle(cornerRadius: 34, style: .continuous)
                    .strokeBorder(palette.accent.opacity(0.28), lineWidth: 0.6)
                    .padding(30)
            }
        case .arabicOnly:
            LinearGradient(colors: [Color(hex: 0x101714), Color(hex: 0x0A0F0D)], startPoint: .top, endPoint: .bottom)
        case .blur:
            ZStack {
                LinearGradient(colors: [Color(hex: 0x14463F), Color(hex: 0x1D2F5E)], startPoint: .topLeading, endPoint: .bottomTrailing)
                Circle().fill(Color(hex: 0x38B48B)).frame(width: 380, height: 380).blur(radius: 90).offset(x: -150, y: -260)
                Circle().fill(Color(hex: 0xE3B866)).frame(width: 300, height: 300).blur(radius: 100).offset(x: 170, y: 40)
                Circle().fill(Color(hex: 0x5B7BE0)).frame(width: 420, height: 420).blur(radius: 110).offset(x: -90, y: 330)
                Color.black.opacity(0.18)
            }
        case .minimal: Color.white
        }
    }

    // MARK: Text

    private var column: some View {
        let ref = content.reference(dash: "-")
        let length = content.arabic.count
        return VStack(spacing: 0) {
            switch style {
            case .dark:
                arabic(size: fitted(30, length), lineGap: 12).padding(.bottom, 26)
                if let t = translation { translationText(t, "Medium", 12.5, uppercased: true).tracking(1.3).lineSpacing(4)
                    .multilineTextAlignment(.center).foregroundStyle(palette.secondary).lineLimit(translationLines(t)).minimumScaleFactor(0.5) }
                Text("\(quranLabel.uppercased()) \(ref)").font(ui("SemiBold", 11)).tracking(2.2).foregroundStyle(palette.tertiary).padding(.top, 26)
            case .paper:
                arabic(size: fitted(42, length), lineGap: 16).padding(.bottom, 24)
                if let t = translation { translationText(t, "Regular", 16).lineSpacing(5).multilineTextAlignment(.center)
                    .foregroundStyle(palette.secondary).minimumScaleFactor(0.6) }
                Text(ref).font(ui("SemiBold", 12)).tracking(1.4).foregroundStyle(palette.tertiary).padding(.top, 22)
            case .emerald:
                arabic(size: fitted(38, length), lineGap: 14).padding(.bottom, 24)
                if let t = translation { translationText(t, "Regular", 15).lineSpacing(5).multilineTextAlignment(.center)
                    .foregroundStyle(palette.secondary).minimumScaleFactor(0.6) }
                Text("\(quranLabel) \(ref)").font(ui("SemiBold", 12)).tracking(1.4).foregroundStyle(palette.accent.opacity(0.85)).padding(.top, 22)
            case .arabicOnly:
                Spacer(minLength: 0)
                arabic(size: fitted(56, length, floor: 0.4), lineGap: 20)
                Text(ref).font(ui("SemiBold", 11)).tracking(2).foregroundStyle(palette.tertiary).padding(.top, 30)
                Spacer(minLength: 0)
            case .blur:
                arabic(size: fitted(38, length), lineGap: 14).padding(.bottom, 24)
                if let t = translation { translationText(t, "Medium", 16).lineSpacing(5).multilineTextAlignment(.center)
                    .foregroundStyle(palette.secondary).minimumScaleFactor(0.6) }
                Text("\(quranLabel) \(ref)").font(ui("SemiBold", 12)).tracking(1.4).foregroundStyle(palette.tertiary).padding(.top, 22)
            case .minimal:
                arabic(size: fitted(32, length), lineGap: 12, alignment: .trailing).padding(.bottom, 26)
                if let t = translation { translationText(t, "Regular", 15).lineSpacing(6).multilineTextAlignment(.leading)
                    .foregroundStyle(palette.secondary).frame(maxWidth: .infinity, alignment: .leading).minimumScaleFactor(0.6) }
                Text("\(quranLabel) \(ref)").font(ui("Medium", 11)).tracking(1.2).foregroundStyle(palette.tertiary)
                    .frame(maxWidth: .infinity, alignment: .leading).padding(.top, 18)
            }
        }
    }

    private func arabic(size: CGFloat, lineGap: CGFloat, alignment: Alignment = .center) -> some View {
        Text(QuranGlyphs.prepare(content.arabic, face: face))
            .font(.custom(face.postScriptName, fixedSize: size))
            .lineSpacing(lineGap)
            .multilineTextAlignment(alignment == .trailing ? .trailing : .center)
            .foregroundStyle(palette.arabic)
            .minimumScaleFactor(0.5)
            .frame(maxWidth: .infinity, alignment: alignment)
            .environment(\.layoutDirection, .rightToLeft)
    }

    /// The translation with its footnote marks kept: each mark is raised, smaller (70 %) and paler than the text around it.
    private func translationText(_ text: String, _ weight: String, _ size: CGFloat, uppercased: Bool = false) -> Text {
        WallpaperContent.footnoteRuns(text).reduce(Text("")) { result, run in
            if run.isMark {
                return result + Text(run.text).font(ui(weight, size * 0.7)).foregroundStyle(palette.tertiary).baselineOffset(size * 0.3)
            }
            return result + Text(uppercased ? run.text.uppercased() : run.text).font(ui(weight, size))
        }
    }

    private func ui(_ weight: String, _ size: CGFloat) -> Font { .custom("Manrope-\(weight)", fixedSize: size) }

    /// The Dark style sets its translation in two lines; a longer text gets as many lines as it needs, never an ellipsis.
    private func translationLines(_ text: String) -> Int? { text.count <= 96 ? 2 : nil }

    /// Arabic size by the length of the text: a short ayah is drawn large, a long one shrinks so the picture stays calm.
    private func fitted(_ base: CGFloat, _ length: Int, floor: CGFloat = 0.45) -> CGFloat {
        let factor = length <= 60 ? 1 : max(floor, 60.0 / Double(length) + 0.25)
        return base * min(1, CGFloat(factor))
    }

    // MARK: Colours

    struct Palette {
        let bg, arabic, secondary, tertiary, accent: Color

        static func of(_ style: WallpaperStyle) -> Palette {
            switch style {
            case .dark:
                return Palette(bg: .black, arabic: .white, secondary: .white.opacity(0.72), tertiary: .white.opacity(0.42), accent: .white)
            case .paper:
                return Palette(bg: Color(hex: 0xF6F3EC), arabic: Color(hex: 0x1B1A17), secondary: Color(hex: 0x3F3C36),
                               tertiary: Color(hex: 0x8A8478), accent: Color(hex: 0x8C6A1E))
            case .emerald:
                return Palette(bg: Color(hex: 0x0E3B30), arabic: Color(hex: 0xE3C278), secondary: Color(hex: 0xE3C278).opacity(0.78),
                               tertiary: Color(hex: 0xE3C278).opacity(0.6), accent: Color(hex: 0xD6B25E))
            case .arabicOnly:
                return Palette(bg: Color(hex: 0x101714), arabic: Color(hex: 0xF1EBDC), secondary: Color(hex: 0xF1EBDC).opacity(0.7),
                               tertiary: Color(hex: 0xF1EBDC).opacity(0.45), accent: Color(hex: 0xE3C278))
            case .blur:
                return Palette(bg: Color(hex: 0x14463F), arabic: .white, secondary: .white.opacity(0.92), tertiary: .white.opacity(0.7), accent: .white)
            case .minimal:
                return Palette(bg: .white, arabic: Color(hex: 0x5C5C5C), secondary: Color(hex: 0x8C8C8C), tertiary: Color(hex: 0xB0B0B0),
                               accent: Color(hex: 0xB0B0B0))
            }
        }
    }
}

extension Color {
    init(hex: UInt32) {
        self.init(.sRGB, red: Double((hex >> 16) & 0xFF) / 255, green: Double((hex >> 8) & 0xFF) / 255, blue: Double(hex & 0xFF) / 255, opacity: 1)
    }
}

/// Renders the picture and keeps the last file for the share sheet.
enum WallpaperRenderer {
    /// 1290 x 2796 pixels, opaque.
    @MainActor
    static func image(style: WallpaperStyle, content: WallpaperContent, face: QhQuranFace, quranLabel: String) -> UIImage? {
        let renderer = ImageRenderer(content: WallpaperCard(style: style, content: content, face: face, quranLabel: quranLabel))
        renderer.scale = WallpaperCard.scale
        renderer.isOpaque = true
        return renderer.uiImage
    }

    private static var folder: URL { FileManager.default.temporaryDirectory.appendingPathComponent("wallpaper", isDirectory: true) }

    /// The PNG in the temp folder (the share sheet needs a file with a name); the previous files are removed.
    @MainActor
    static func writePNG(_ image: UIImage, name: String) -> URL? {
        try? FileManager.default.removeItem(at: folder)
        try? FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        guard let data = image.pngData() else { return nil }
        let url = folder.appendingPathComponent("\(name).png")
        do { try data.write(to: url) } catch { return nil }
        return url
    }
}
