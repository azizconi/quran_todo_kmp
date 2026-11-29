import ComposeApp
import SwiftUI

/// The ids of the two cards of the Quran tab as zoom sources (mockup MotionZoom): the card zooms into the screen it opens.
enum QhQuranZoom {
    static let read = "zoom.quran.read"
    static let scroll = "zoom.quran.scroll"
}

/// The two action cards of the Quran tab and the «Продолжить · …» line under them (the Swift twin of the Android `ScrollEntryButtons`):
/// «Читать» as the filled green card (the reader at the place, text or pages by the person's mode) and «Листать» as the white one (the
/// scroll screen at the same place). Both are exactly the same width and height. The continue line is hidden until something was read.
struct ScrollEntryButtons: View {
    /// The place the person stopped at (`HomeUi.continueItem`: the one reading place of the three ways to read); nil while loading.
    let item: ContinueUi?
    let onRead: () -> Void
    let onScroll: () -> Void

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        let t = copy.reading
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            // From AX1 the two cards stack, each the full width: side by side they break the words in the middle. Side by side they
            // share the height of the taller one (the row is as tall as its tallest card and both cards fill it).
            if typeSize.isAccessibilitySize {
                VStack(spacing: QhSpacing.x3) {
                    card(icon: "book", title: t.quranRead, line: t.quranReadSub, filled: true, zoom: QhQuranZoom.read, action: onRead)
                    card(icon: "rectangle.stack", title: t.quranScroll, line: t.quranScrollSub, filled: false, zoom: QhQuranZoom.scroll, action: onScroll)
                }
            } else {
                HStack(spacing: QhSpacing.x3) {
                    card(icon: "book", title: t.quranRead, line: t.quranReadSub, filled: true, zoom: QhQuranZoom.read, action: onRead)
                    card(icon: "rectangle.stack", title: t.quranScroll, line: t.quranScrollSub, filled: false, zoom: QhQuranZoom.scroll, action: onScroll)
                }
                .fixedSize(horizontal: false, vertical: true)
            }
            if let item, !item.isFresh {
                Button(action: onRead) {
                    HStack(spacing: QhSpacing.x1) {
                        (Text("\(copy.home.continueLabel) \u{00B7} ").foregroundStyle(qh.colors.inkSecondary)
                         + Text("\(item.name) \(item.surah):\(item.ayah)").fontWeight(.semibold).foregroundStyle(qh.colors.ink))
                            .qhText({ $0.callout })
                            .multilineTextAlignment(.leading)
                        Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold).foregroundStyle(qh.colors.inkTertiary)
                            .accessibilityHidden(true)
                        Spacer(minLength: 0)
                    }
                    .padding(.horizontal, QhSpacing.x1)
                    .frame(minHeight: QhSpacing.minTouch)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .disabled(!item.canOpen)
            }
        }
    }

    @Environment(\.colorScheme) private var scheme

    /// One card: an icon on top, the way and what it opens at the foot. The filled one is green with white text; the other is white.
    private func card(icon: String, title: String, line: String, filled: Bool, zoom: String, action: @escaping () -> Void) -> some View {
        let shape = RoundedRectangle(cornerRadius: 26, style: .continuous)
        let titleColor: Color = filled ? qh.colors.onPrimary : qh.colors.ink
        let lineColor: Color = filled ? qh.colors.onPrimary.opacity(0.88) : (scheme == .dark ? qh.colors.inkSecondary : Color(red: 0x4E / 255, green: 0x5A / 255, blue: 0x55 / 255))
        let fill: Color = filled ? qh.colors.primary : (scheme == .dark ? qh.colors.surface : .white)
        return VStack(alignment: .leading, spacing: QhSpacing.x2) {
                Image(systemName: icon).qhIcon(26, weight: .semibold)
                    .foregroundStyle(filled ? qh.colors.onPrimary : qh.colors.primary).accessibilityHidden(true)
                Spacer(minLength: 0)
                Text(title).qhText({ $0.title2 }, color: { _ in titleColor })
                Text(line).qhText({ $0.label }, color: { _ in lineColor }).multilineTextAlignment(.leading)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
        .frame(minHeight: 112 - 28)
        .padding(.horizontal, QhSpacing.x4).padding(.vertical, 14)
        .background(fill, in: shape)
        .contentShape(shape)
        .pressable(scale: 0.97, shape: shape, highlight: !filled, action: action)
        .qhZoomSource(zoom)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(title). \(line)")
        .accessibilityAddTraits(.isButton)
    }
}
