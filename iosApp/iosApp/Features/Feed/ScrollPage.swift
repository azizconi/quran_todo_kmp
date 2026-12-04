import ComposeApp
import SwiftUI

/// The side margin of the text, the same on the left and the right (owner 2026-12-01: the text stands in the middle of the screen and must
/// be wide enough to read). On the right it keeps the scale line (24) and a gap free; the left takes the same, so the text is centred.
/// The actions stand in a row at the bottom, not at the sides, so the text gets the width: 36 pt each side.
enum ScrollLayout {
    static let sideInset: CGFloat = 36
}

/// One page of «Листать»: one ayah. The translation is big and in the middle, the Arabic above it is smaller and muted (it can be turned
/// off). The page fills the screen: nothing of the next ayah looks out. Under the text: the ayah ring and the surah, so the ayah is always named. The text of the translation is shown as stored: a short
/// ayah sits in the middle, a long one scrolls inside its page, nothing is cut.
struct ScrollAyahPage: View {
    let ayah: FeedAyah?
    let showArabic: Bool
    let arabicSize: CGFloat
    let translationSize: CGFloat
    let face: QhQuranFace
    let failed: Bool
    let copy: FeedCopy
    let topInset: CGFloat
    let bottomInset: CGFloat
    let onRetry: () -> Void
    /// The accessibility label of the small arrow under a long ayah: «Аят продолжается».
    let continuesLabel: String
    /// A drag that ends past the end of a long ayah turns the page (the inner scroll would keep the swipe otherwise).
    let onStepNext: () -> Void
    let onStepPrevious: () -> Void

    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(Copy.self) private var appCopy
    /// The ayah does not fit the page and scrolls inside it.
    @State private var long = false
    @State private var atTop = true
    @State private var atBottom = false
    @State private var topPull: CGFloat = 0
    @State private var bottomPull: CGFloat = 0

    private struct Metrics: Equatable { var offset: CGFloat; var content: CGFloat; var container: CGFloat }
    private static let fadeEdge: CGFloat = 24
    private static let stepPull: CGFloat = 48

    var body: some View {
        ZStack {
            if let ayah {
                ViewThatFits(in: .vertical) {
                    content(ayah)
                    longBody(ayah)
                }
                .padding(.top, topInset)
                .padding(.bottom, bottomInset)
                // A page reused for another ayah (a jump from the scale) measures afresh; without this the long state of the old ayah
                // stayed, and the label under a short ayah sat in the faded edge with the arrow still shown.
                .id(ayah.reference)
            } else if failed {
                // The shared error state of the app: the generic words and the button «Ещё раз».
                QhStateView(screen: .general, kind: .error, onAction: onRetry)
            } else {
                // The ayah is not here yet: nothing for 300 ms, then lines of ayahs, "Loading…" after 5 s.
                QhLoadingGate(loading: true, skeleton: { AyahSkeleton(lines: 4, label: appCopy.state.loadingSlow) }) { EmptyView() }
            }
        }
        .padding(.horizontal, ScrollLayout.sideInset)
        .frame(maxWidth: QhAdaptive.reading, maxHeight: .infinity)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .overlay(alignment: .bottom) {
            // While a long ayah goes on below, a small arrow stands at the foot.
            // It stands in the gap between the text and the row of buttons, not on the last (faded) line.
            if long && !atBottom { continuesArrow.padding(.bottom, max(bottomInset - 22, 0)) }
        }
    }

    /// A long ayah: it scrolls inside its page, with a visible indicator and the edges that go on faded; a swipe that ends past the
    /// end turns the page.
    private func longBody(_ ayah: FeedAyah) -> some View {
        let edge = Self.fadeEdge
        return ScrollView {
            content(ayah).padding(.vertical, QhSpacing.x4)
        }
        .scrollIndicators(.visible)
        .scrollIndicatorsFlash(onAppear: true)
        .onScrollGeometryChange(for: Metrics.self) { g in
            Metrics(offset: g.contentOffset.y + g.contentInsets.top, content: g.contentSize.height, container: g.containerSize.height)
        } action: { _, m in
            atTop = m.offset <= 4
            atBottom = m.offset + m.container >= m.content - 8
            topPull = max(topPull, -m.offset)
            bottomPull = max(bottomPull, m.offset + m.container - m.content)
        }
        .onScrollPhaseChange { old, new in
            if new == .interacting {
                topPull = 0
                bottomPull = 0
            } else if old == .interacting {
                if bottomPull > Self.stepPull, atBottom { onStepNext() } else if topPull > Self.stepPull, atTop { onStepPrevious() }
                topPull = 0
                bottomPull = 0
            }
        }
        .mask {
            VStack(spacing: 0) {
                LinearGradient(colors: [.black.opacity(atTop ? 1 : 0), .black], startPoint: .top, endPoint: .bottom).frame(height: edge)
                Rectangle().fill(.black)
                LinearGradient(colors: [.black, .black.opacity(atBottom ? 1 : 0)], startPoint: .top, endPoint: .bottom).frame(height: edge)
            }
        }
        .onAppear {
            long = true
            atTop = true
            atBottom = false
        }
        .onDisappear { long = false }
    }

    /// While a long ayah goes on below, a small arrow.
    private var continuesArrow: some View {
        Image(systemName: "chevron.down")
            .font(.system(size: 16, weight: .semibold))
            .foregroundStyle(qh.colors.inkSecondary)
            .frame(maxWidth: .infinity, minHeight: 24, alignment: .center)
            .accessibilityLabel(continuesLabel)
    }

    private func content(_ ayah: FeedAyah) -> some View {
        VStack(spacing: 0) {
            if showArabic {
                Text(QuranGlyphs.prepare(ayah.arabic, face: face))
                    .qhArabic(qh.type.quranBody(face, size: arabicSize), color: qh.colors.inkSecondary)
                    .multilineTextAlignment(.center)
                    .dynamicTypeSize(...DynamicTypeSize.xxxLarge)
                    .frame(maxWidth: .infinity)
                    // Read aloud with the voice of the app's language it would be gibberish; the translation is the screen's text.
                    .accessibilityHidden(true)
            }
            Text(ayah.translation.map { Self.marked($0, size: translationSize) } ?? AttributedString(copy.noTranslation))
                .qhText({ $0.body.sized(translationSize) }, color: { ayah.translation != nil ? $0.ink : $0.inkTertiary })
                .lineSpacing(translationSize * 0.3)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)
                .padding(.top, showArabic ? QhSpacing.x6 : 0)
            // Which ayah this is, always on the page (the top pill hides with the chrome): «Аль-Фатиха · 1:4», the surah, its number and
            // the ayah.
            Text("\(ayah.surahName) \u{00B7} \(ayah.reference)")
                .qhText({ $0.callout.weight("SemiBold") }, color: { $0.inkSecondary })
                .multilineTextAlignment(.center)
                .padding(.top, QhSpacing.x5)
        }
        .accessibilityElement(children: .combine)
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
