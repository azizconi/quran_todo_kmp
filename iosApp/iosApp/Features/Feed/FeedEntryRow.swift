import ComposeApp
import SwiftUI

/// The two action cards of the Quran tab and the «Продолжить · …» row under them (the Swift twin of the Android `ScrollEntryButtons`):
/// «Читать» (the reader at the place, text or pages by the person's mode) and «Листать» (the scroll screen at the same place). Each card
/// has an icon, its name and one line of what it is; they are two equal actions, not a switch. The continue row is hidden until
/// something was read.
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
        let language = copy.language
        VStack(alignment: .leading, spacing: QhSpacing.x3) {
            // From AX1 the two cards stack, each the full width: side by side they break the words in the middle.
            let layout = typeSize.isAccessibilitySize ? AnyLayout(VStackLayout(spacing: QhSpacing.x3)) : AnyLayout(HStackLayout(alignment: .top, spacing: QhSpacing.x3))
            layout {
                card(icon: "book", title: t.quranRead,
                     line: language.pick(ru: "Текст и страницы", en: "Text and pages", tg: "Матн ва саҳифаҳо", uz: "Matn va sahifalar", tr: "Metin ve sayfalar"),
                     action: onRead)
                card(icon: "rectangle.stack", title: t.quranScroll,
                     line: language.pick(ru: "Аят за аятом, с переводом", en: "Ayah by ayah, with meaning", tg: "Оят ба оят, бо тарҷума",
                                         uz: "Oyat-oyat, tarjima bilan", tr: "Ayet ayet, mealiyle"),
                     action: onScroll)
            }
            if let item, !item.isFresh {
                Button(action: onRead) {
                    HStack(spacing: QhSpacing.x2) {
                        Text("\(copy.home.continueLabel) · \(item.name) \(item.surah):\(item.ayah)")
                            .qhText({ $0.callout.weight("SemiBold") }, color: { $0.primary })
                            .multilineTextAlignment(.leading)
                            .frame(maxWidth: .infinity, alignment: .leading)
                        Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold).foregroundStyle(qh.colors.inkTertiary)
                            .accessibilityHidden(true)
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

    private func card(icon: String, title: String, line: String, action: @escaping () -> Void) -> some View {
        QhCard(padding: QhSpacing.card, onTap: action) {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                Image(systemName: icon).qhIcon(24, weight: .semibold).foregroundStyle(qh.colors.primary).accessibilityHidden(true)
                Text(title).qhText({ $0.title2 })
                Text(line).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.leading)
            }
            .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch, alignment: .leading)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(title). \(line)")
        .accessibilityAddTraits(.isButton)
    }
}
