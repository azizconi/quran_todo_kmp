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
    @LazyModel private var model = BookmarksModel()

    var body: some View {
        let t = copy.reading
        let ui = model.ui.value
        Group {
            // Empty at once, also while the undo window is open: the bar sits above the state.
            if ui.rows.isEmpty {
                QhStateView(screen: .bookmarks, kind: .empty, onAction: { Track.tap("bookmarks_open_reader"); router.openReader(1, ayah: 1, origin: "search") })
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                List {
                    ForEach(ui.rows, id: \.reference) { row in
                        rowView(row)
                            .listRowInsets(EdgeInsets(top: QhSpacing.x3, leading: QhSpacing.screen, bottom: QhSpacing.x3, trailing: QhSpacing.screen))
                            .listRowBackground(Color.clear)
                            .listRowSeparatorTint(qh.colors.hairline)
                            .transition(.move(edge: .trailing).combined(with: .opacity))
                            .swipeActions(edge: .trailing, allowsFullSwipe: true) {
                                Button(role: .destructive) { Track.tap("bookmarks_remove"); remove(row) } label: { Label(t.deleteBookmark, systemImage: "trash") }
                            }
                            .contextMenu {
                                Button(role: .destructive) { Track.tap("bookmarks_remove_2"); remove(row) } label: { Label(t.deleteBookmark, systemImage: "trash") }
                            }
                    }
                }
                .listStyle(.plain)
                .scrollContentBackground(.hidden)
                .contentMargins(.bottom, 80, for: .scrollContent)
                .qhAnimation(QhMotion.snappy, value: ui.rows.count)
            }
        }
        // One bar of "Undo" for the screen (movement no. 29); the Kotlin model keeps the removed bookmark for the window.
        .qhUndoBar(message: ui.canUndo ? copy.state.undoRemoved(kind: .bookmark) : nil, actionTitle: copy.state.undo) {
            UndoTelemetry.restored(.bookmark)
            model.vm.undo()
        }
        .background(qh.colors.bg)
        .navigationTitle(t.bookmarksTitle)
        .navigationBarTitleDisplayMode(.large)
        .qhNavigationStyle()
        .onChange(of: copy.language, initial: true) { _, language in model.vm.setLanguage(value: language) }
    }

    private func rowView(_ row: BookmarkRow) -> some View {
        Button { Track.tap("bookmarks_open_reading_place");
            router.openReadingPlace(Int(row.surah), Int(row.ayah), withTranslation: true)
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
        QhHaptics.shared.perform(.tick)
        UndoTelemetry.deleted(.bookmark, source: "edit")
        model.vm.remove(surah: row.surah, ayah: row.ayah)
    }
}
