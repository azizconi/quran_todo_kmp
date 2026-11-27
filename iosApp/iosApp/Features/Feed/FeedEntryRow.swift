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

/// The «Смыслы: аят за аятом» card of the Quran tab. A placeholder from the UX26 base commit: package G builds the real card
/// («Продолжить · <place>» and «Выбрать суру»), package H places `FeedEntryCard()` on the Quran tab. Keep the init argument-free.
struct FeedEntryCard: View {
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy

    var body: some View {
        FeedEntryRow(text: copy.feed.entry, action: { router.feed = FeedRequest(surah: nil, ayah: nil) })
    }
}
