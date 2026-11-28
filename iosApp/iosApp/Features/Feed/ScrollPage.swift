import ComposeApp
import SwiftUI

/// One page of «Листать»: one ayah. The translation is big and in the middle, the Arabic above it is smaller and muted (it can be turned
/// off), «2:255» is under it, and at the foot of the page the first lines of the next ayah look out (40 pt), so it is clear that there is
/// more. The Arabic lags a little behind the page while it scrolls (motion 13). The text of the translation is shown as stored: a short
/// ayah sits in the middle, a long one scrolls inside its page, nothing is cut.
struct ScrollAyahPage: View {
    let ayah: FeedAyah?
    let next: FeedAyah?
    let showArabic: Bool
    let arabicSize: CGFloat
    let translationSize: CGFloat
    let face: QhQuranFace
    let failed: Bool
    let copy: FeedCopy
    /// Raised once for the first-time bounce of the peek.
    let bounceTrigger: Int
    let topInset: CGFloat
    let bottomInset: CGFloat
    /// How far above the foot of the page the peek of the next ayah sits (over the bottom bar).
    let peekBottom: CGFloat
    let onRetry: () -> Void

    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced

    var body: some View {
        ZStack {
            if let ayah {
                ViewThatFits(in: .vertical) {
                    content(ayah)
                    ScrollView { content(ayah).padding(.vertical, QhSpacing.x4) }
                }
                .padding(.top, topInset)
                .padding(.bottom, bottomInset)
            } else if failed {
                VStack(spacing: QhSpacing.x2) {
                    Text(copy.loadFailed).qhText({ $0.body }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
                    Button(copy.retry, action: onRetry).qhText({ $0.callout }, color: { $0.primary }).frame(minHeight: QhSpacing.minTouch)
                }
            }
        }
        .padding(.horizontal, QhSpacing.screen)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .overlay(alignment: .bottom) { peek.padding(.horizontal, QhSpacing.screen + QhSpacing.x4).padding(.bottom, peekBottom) }
    }

    private func content(_ ayah: FeedAyah) -> some View {
        let drift: CGFloat = reduced ? 0 : 24
        return VStack(spacing: 0) {
            if showArabic {
                Text(QuranGlyphs.prepare(ayah.arabic, face: face))
                    .qhArabic(qh.type.quranBody(face, size: arabicSize), color: qh.colors.inkSecondary)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                    .scrollTransition(axis: .vertical) { view, phase in
                        // Depth: the Arabic drifts a little against the page while it scrolls (motion 13).
                        view.offset(y: phase.value * drift)
                    }
            }
            Text(ayah.translation.map { Self.marked($0, size: translationSize) } ?? AttributedString(copy.noTranslation))
                .qhText({ $0.body.sized(translationSize) }, color: { ayah.translation != nil ? $0.ink : $0.inkTertiary })
                .lineSpacing(translationSize * 0.3)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)
                .padding(.top, showArabic ? QhSpacing.x6 : 0)
            Text(ayah.reference).qhText({ $0.label }, color: { $0.inkTertiary }).qhTabular().padding(.top, QhSpacing.x4)
        }
        .accessibilityElement(children: .combine)
    }

    /// The start of the next ayah, faded out at the bottom. At the end of a surah it is the end page that follows: nothing to show.
    @ViewBuilder private var peek: some View {
        if let text = next?.translation {
            let preview = Text(Self.marked(text, size: 15))
                .font(.system(size: 15))
                .foregroundStyle(qh.colors.inkTertiary)
                .multilineTextAlignment(.center)
                .lineLimit(2)
                .frame(maxWidth: .infinity, maxHeight: 40, alignment: .top)
                .clipped()
                .mask(LinearGradient(colors: [.black, .black.opacity(0)], startPoint: .top, endPoint: .bottom))
                .scrollTransition(axis: .vertical) { view, phase in view.opacity(phase.isIdentity ? 1 : 0) }
                .accessibilityHidden(true)
            if reduced {
                preview
            } else {
                PhaseAnimator([0, -24, 0], trigger: bounceTrigger) { offset in
                    preview.offset(y: CGFloat(offset))
                } animation: { _ in QhMotion.bouncy }
            }
        }
    }

    /// The QuranEnc footnote marks (`[2]`) drawn small and raised, as in the reader; the characters of the text stay as they are.
    static func marked(_ text: String, size: CGFloat) -> AttributedString {
        guard text.contains("[") else { return AttributedString(text) }
        let scaled = UIFontMetrics(forTextStyle: .body).scaledValue(for: size)
        var out = AttributedString()
        for segment in TranslationFootnotes.shared.split(text: text) {
            if let marker = segment as? TranslationSegmentMarker {
                var mark = AttributedString(marker.raw)
                mark.baselineOffset = scaled * 0.35
                mark.font = .system(size: scaled * 0.55, weight: .semibold)
                out += mark
            } else if let plain = segment as? TranslationSegmentPlain {
                out += AttributedString(plain.text)
            }
        }
        return out
    }
}
