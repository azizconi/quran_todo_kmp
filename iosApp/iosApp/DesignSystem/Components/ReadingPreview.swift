import ComposeApp
import SwiftUI

/// A live preview of the reading settings (UX26): a UI sample line, an ayah in the chosen face and size, and its translation at its size.
/// Sits on a reading surface (paper and ink). Footnote marks `[N]` are only styled (small and raised), never changed.
struct ReadingPreview: View {
    let uiSample: String
    let arabic: String
    let face: QhQuranFace
    let arabicSize: CGFloat
    let translation: String?
    let translationSize: CGFloat

    var body: some View {
        Paper(uiSample: uiSample, arabic: arabic, face: face, arabicSize: arabicSize, translation: translation, translationSize: translationSize)
            .qhReadingSurface()
    }

    /// Reads `\.qh` after `qhReadingSurface()` has put the paper palette in place.
    private struct Paper: View {
        @Environment(\.qh) private var qh
        let uiSample: String
        let arabic: String
        let face: QhQuranFace
        let arabicSize: CGFloat
        let translation: String?
        let translationSize: CGFloat

        var body: some View {
            VStack(alignment: .leading, spacing: QhSpacing.x4) {
                Text(QuranGlyphs.prepare(arabic, face: face))
                    .qhArabic(QhTypography().quranBody(face, size: arabicSize))
                    .multilineTextAlignment(.trailing)
                    .environment(\.layoutDirection, .rightToLeft)
                    .frame(maxWidth: .infinity, alignment: .trailing)
                if let translation {
                    Translation(text: translation, size: translationSize)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(QhSpacing.card)
            .background(qh.colors.readerBg, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
            .accessibilityElement(children: .combine)
        }
    }

    private struct Translation: View {
        @Environment(\.qh) private var qh
        let text: String
        let size: CGFloat

        private var attributed: AttributedString {
            var out = AttributedString()
            for segment in TranslationFootnotes.shared.split(text: text) {
                if let marker = segment as? TranslationSegmentMarker {
                    var mark = AttributedString(marker.raw)
                    mark.baselineOffset = size * 0.35
                    mark.font = .system(size: size * 0.7, weight: .semibold)
                    mark.foregroundColor = qh.colors.primary
                    out += mark
                } else if let plain = segment as? TranslationSegmentPlain {
                    out += AttributedString(plain.text)
                }
            }
            return out
        }

        var body: some View {
            Text(attributed).qhText({ $0.body.sized(size) }, color: { $0.inkSecondary })
                .translationAlignment(text)
        }
    }
}

#Preview("ReadingPreview light") { previewBody.qhPreviewTheme() }
#Preview("ReadingPreview dark") { previewBody.qhPreviewTheme(dark: true) }

private var previewBody: some View {
    ReadingPreview(uiSample: "Text size", arabic: "ذَٰلِكَ ٱلْكِتَـٰبُ لَا رَيْبَ ۛ فِيهِ", face: .amiri, arabicSize: 32,
                   translation: "This is the Book[1] about which there is no doubt.", translationSize: 18)
        .padding()
}
