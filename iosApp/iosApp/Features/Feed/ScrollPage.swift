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
    /// The page has come to rest on the screen: its parts play their arrival (Arabic, translation, reference).
    var arrived: Bool = true
    let copy: FeedCopy
    /// Raised once for the first-time bounce of the peek.
    let bounceTrigger: Int
    let topInset: CGFloat
    let bottomInset: CGFloat
    /// How far above the foot of the page the peek of the next ayah sits (over the bottom bar).
    let peekBottom: CGFloat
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
            } else if failed {
                // The shared error state of the app: the generic words and the button «Ещё раз».
                QhStateView(screen: .general, kind: .error, onAction: onRetry)
            } else {
                // The ayah is not here yet: nothing for 300 ms, then lines of ayahs, "Loading…" after 5 s.
                QhLoadingGate(loading: true, skeleton: { AyahSkeleton(lines: 4, label: appCopy.state.loadingSlow) }) { EmptyView() }
            }
        }
        .padding(.horizontal, QhSpacing.screen)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .overlay(alignment: .bottom) {
            Group {
                if !long || atBottom { peek } else { continuesArrow }
            }
            .animation(reduced ? nil : .easeOut(duration: 0.2), value: atBottom)
            .feedArrive(arrived, index: 2)
            .padding(.horizontal, QhSpacing.screen + QhSpacing.x4).padding(.bottom, peekBottom)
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

    /// While a long ayah goes on below, a small arrow instead of the peek of the next one.
    private var continuesArrow: some View {
        Image(systemName: "chevron.down")
            .font(.system(size: 16, weight: .semibold))
            .foregroundStyle(qh.colors.inkSecondary)
            .frame(maxWidth: .infinity, minHeight: 40, alignment: .center)
            .accessibilityLabel(continuesLabel)
    }

    private func content(_ ayah: FeedAyah) -> some View {
        let drift: CGFloat = reduced ? 0 : 24
        return VStack(spacing: 0) {
            if showArabic {
                Text(QuranGlyphs.prepare(ayah.arabic, face: face))
                    .qhArabic(qh.type.quranBody(face, size: arabicSize), color: qh.colors.inkSecondary)
                    .multilineTextAlignment(.center)
                    .dynamicTypeSize(...DynamicTypeSize.xxxLarge)
                    .frame(maxWidth: .infinity)
                    // Read aloud with the voice of the app's language it would be gibberish; the translation is the screen's text.
                    .accessibilityHidden(true)
                    .feedArrive(arrived, index: 0)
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
                .feedArrive(arrived, index: 1)
            Text(ayah.reference).qhText({ $0.label }, color: { $0.inkSecondary }).qhTabular().padding(.top, QhSpacing.x4)
                .feedArrive(arrived, index: 2)
        }
        // Depth while the page goes (mockup MotionScroll): the text softens a little (small view, no layout change).
        .scrollTransition(axis: .vertical) { view, phase in
            view.blur(radius: reduced ? 0 : abs(phase.value) * 4)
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
