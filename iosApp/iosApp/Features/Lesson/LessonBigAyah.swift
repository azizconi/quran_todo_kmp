import ComposeApp
import SwiftUI

/// The ayah that is heard (or the first of the part), drawn big on the quiet side of the lesson in a wide window (listening and reading of
/// a new passage). It uses the same text views as the passage list, so the face, the size setting, the tajweed colours and the word wash
/// of the voice are the same; only the size is larger. The translation is under it while the chip is on.
struct LessonBigAyah: View {
    let ayah: AyahEntity
    let playing: Bool
    let translation: String?
    @Environment(\.qh) private var qh

    /// The lesson size of the reader's setting, enlarged for a big pane (at most 56).
    private var size: CGFloat { min(LessonArabic.lessonSize * 1.55, 56) }

    var body: some View {
        let prefs = ReadingPrefs.shared
        let plain = ayah.display
        let shown = prefs.tajweed ? (TajweedService.shared.tajweedDisplay(for: plain) ?? plain) : plain
        GeometryReader { geo in
        ScrollView {
            VStack(spacing: QhSpacing.x4) {
                AyahNumberRing(number: Int(ayah.numberInSurah), size: 36)
                if playing {
                    FollowedQuranText(ayah: shown, face: LessonArabic.face, size: size, tajweed: prefs.tajweed, playing: true,
                                      tappable: false, anchoredWord: nil) { _, _ in }
                } else {
                    QuranText(ayah: shown, face: LessonArabic.face, readingSize: size, showTajweed: prefs.tajweed)
                        .equatable()
                }
                if let translation, !translation.isEmpty {
                    WithCommentary(text: translation) {
                        Text($0).qhText({ $0.body.sized(LessonArabic.translationSize + 2) }, color: { $0.inkSecondary })
                            .translationAlignment($0)
                    }
                    .frame(maxWidth: 560)
                }
            }
            .frame(maxWidth: 720)
            .frame(maxWidth: .infinity)
            // Under the number in the middle, not against the right edge of a wide pane.
            .environment(\.quranTextCentered, true)
            .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x6)
            .frame(minHeight: geo.size.height)
        }
        .scrollBounceBehavior(.basedOnSize)
        }
        .accessibilityElement(children: .combine)
        .id(ayah.number)
    }
}
