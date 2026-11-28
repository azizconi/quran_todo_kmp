import ComposeApp
import Observation
import SwiftUI

@MainActor
@Observable
final class BookmarksModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.bookmarks() }
    let ui: FlowState<BookmarksUi>
    var vm: BookmarksViewModel { holder.vm }

    init() {
        ui = FlowState(holder.vm.ui)
        holder.vm.setLanguage(value: IosUi.shared.language.value)
    }
}

/// «Закладки» (stage 3, `Dest.Bookmarks`, `quranhifz://bookmarks`): the bookmarked ayahs, newest first. Each row is «Аль-Бакара · 2:255» with
/// the translation under it, two lines at most on screen (the data is whole). A tap opens the reader at the ayah (through the entry point
/// that knows the mode «Страницы»); a swipe (or the context menu) removes it and offers «Отменить» for ten seconds (the Kotlin model
/// keeps the removed bookmark for that long and closes the offer by itself).
struct BookmarksScreen: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(Router.self) private var router
    @State private var model = BookmarksModel()

    var body: some View {
        let t = copy.reading
        let ui = model.ui.value
        ZStack(alignment: .bottom) {
            if ui.rows.isEmpty && !ui.canUndo {
                ContentUnavailableView {
                    // The screen title already says «Закладки»: only the picture here, the words are in the description.
                    Image(systemName: "bookmark").font(.system(size: 44)).foregroundStyle(.secondary).accessibilityHidden(true)
                } description: {
                    Text(t.bookmarksEmpty)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                List {
                    ForEach(ui.rows, id: \.reference) { row in
                        rowView(row)
                            .listRowInsets(EdgeInsets(top: QhSpacing.x3, leading: QhSpacing.screen, bottom: QhSpacing.x3, trailing: QhSpacing.screen))
                            .listRowBackground(Color.clear)
                            .listRowSeparatorTint(qh.colors.hairline)
                            .swipeActions(edge: .trailing, allowsFullSwipe: true) {
                                Button(role: .destructive) { remove(row) } label: { Label(t.bookmarkRemoved, systemImage: "trash") }
                            }
                            .contextMenu {
                                Button(role: .destructive) { remove(row) } label: { Label(t.bookmarkRemoved, systemImage: "trash") }
                            }
                    }
                }
                .listStyle(.plain)
                .scrollContentBackground(.hidden)
                .contentMargins(.bottom, 80, for: .scrollContent)
            }
            if ui.canUndo {
                undoBar(t)
                    .padding(.horizontal, QhSpacing.screen).padding(.bottom, QhSpacing.x4)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .qhAnimation(QhMotion.snappy, value: ui.canUndo)
        .background(qh.colors.bg)
        .navigationTitle(t.bookmarksTitle)
        .navigationBarTitleDisplayMode(.large)
        .qhNavigationStyle()
        .onChange(of: copy.language, initial: true) { _, language in model.vm.setLanguage(value: language) }
        .onChange(of: ui.canUndo) { _, on in
            if on { AccessibilityNotification.Announcement(t.bookmarkRemoved).post() }
        }
    }

    private func rowView(_ row: BookmarkRow) -> some View {
        Button {
            router.openReadingPlace(Int(row.surah), Int(row.ayah))
        } label: {
            VStack(alignment: .leading, spacing: QhSpacing.x1) {
                HStack(spacing: QhSpacing.x2) {
                    Image(systemName: "bookmark.fill").qhIcon(14).foregroundStyle(qh.colors.gold).accessibilityHidden(true)
                    Text("\(row.surahName) · \(row.reference)").qhText({ $0.title2 }).qhSingleLine()
                    Spacer(minLength: 0)
                    Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold).foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
                }
                if let preview = row.preview, !preview.isEmpty {
                    // Two lines on screen; the text itself is never shortened.
                    Text(preview).qhText({ $0.body }, color: { $0.inkSecondary }).lineLimit(2).multilineTextAlignment(.leading)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .frame(minHeight: QhSpacing.minTouch)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
    }

    private func remove(_ row: BookmarkRow) {
        QhHaptics.shared.perform(.longPress)
        model.vm.remove(surah: row.surah, ayah: row.ayah)
    }

    private func undoBar(_ t: ReadingCopy) -> some View {
        HStack {
            Text(t.bookmarkRemoved).qhText({ $0.callout }, color: { $0.bg }).padding(.vertical, QhSpacing.x3)
            Spacer(minLength: 0)
            Button { model.vm.undo() } label: {
                Text(t.undo).qhText({ $0.label }, color: { $0.gold }).padding(.horizontal, QhSpacing.x3).frame(minHeight: QhSpacing.minTouch)
            }
        }
        .padding(.leading, QhSpacing.x4).padding(.trailing, QhSpacing.x2)
        .background(qh.colors.ink, in: RoundedRectangle(cornerRadius: QhSpacing.x4, style: .continuous))
        .accessibilityElement(children: .combine)
    }
}
