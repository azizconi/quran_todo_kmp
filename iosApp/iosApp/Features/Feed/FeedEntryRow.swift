import SwiftUI

/// The quiet row of the Quran tab that opens the translation feed: one line, no subtitle.
struct FeedEntryRow: View {
    let text: String
    let action: () -> Void
    @Environment(\.qh) private var qh

    var body: some View {
        Button(action: action) {
            HStack(spacing: QhSpacing.x3) {
                Image(systemName: "text.quote").font(.system(size: 18)).foregroundStyle(qh.colors.primary)
                    .frame(width: 36, height: 36).background(qh.colors.primaryContainer, in: RoundedRectangle(cornerRadius: 10))
                Text(text).qhText({ $0.title2 }).lineLimit(2).frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: "chevron.forward").font(.system(size: 14, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary)
            }
            .padding(.horizontal, QhSpacing.card).padding(.vertical, QhSpacing.x3)
            .background(qh.colors.surface, in: qh.shapes.mdShape)
            .overlay(qh.shapes.mdShape.stroke(qh.colors.hairline, lineWidth: 1))
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
    }
}

/// The «Смыслы: аят за аятом» card of the Quran tab (package H places `FeedEntryCard()` in its `List`). It names the content, says in one
/// plain line what it is, and has two actions that say where they start: «Продолжить · Аль-Бакара, 2:255» (or «Начать · Аль-Фатиха» on a
/// first use) and «Выбрать суру» (the picker comes first). The place is the saved place of the feed itself, never the reader's.
/// System look: plain content for a list row, no background of its own. Keep the init argument-free.
struct FeedEntryCard: View {
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy
    @State private var model = FeedModel()

    var body: some View {
        let t = copy.feed
        let ui = model.ui.value
        VStack(alignment: .leading, spacing: QhSpacing.x3) {
            Text(t.title).qhText({ $0.title2 }).accessibilityAddTraits(.isHeader)
            Text(t.summary).qhText({ $0.body }, color: { $0.inkSecondary })
            // Tonal and text, not a filled button: the tab's one primary action is «Продолжить» reading (design rules §2).
            QhButton(ui.primaryLabel(language: copy.language), variant: .tonal, size: .m, fullWidth: true) {
                router.feed = FeedRequest(surah: nil, ayah: nil)
            }
            QhButton(t.pickSurah, variant: .text, size: .m, fullWidth: true) {
                router.feed = FeedRequest(surah: nil, ayah: nil, pick: true)
            }
        }
        .padding(.vertical, QhSpacing.x2)
        .onAppear {
            model.vm.loadNames(value: copy.language)
            model.vm.refreshStart()
        }
        .onChange(of: copy.language) { _, language in model.vm.loadNames(value: language) }
        // Back from the feed the saved place may have moved.
        .onChange(of: router.feed == nil) { _, _ in model.vm.refreshStart() }
    }
}
