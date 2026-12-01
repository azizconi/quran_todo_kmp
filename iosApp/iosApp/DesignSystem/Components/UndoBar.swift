import SwiftUI

/// The one bar of "Undo" of a screen (phase 5, decision 10): «Карточка убрана · Отменить», ink on the bottom edge. It is shown while a
/// removal can still be taken back (the window itself, 10 seconds or until the next action with VoiceOver, belongs to the shared
/// `PendingUndo`); put it in an `if` with `.transition(.move(edge: .bottom).combined(with: .opacity))` and animate the change.
struct UndoBar: View {
    let message: String
    let actionTitle: String
    let onUndo: () -> Void
    @Environment(\.qh) private var qh

    var body: some View {
        HStack(spacing: QhSpacing.x2) {
            Text(message).qhText({ $0.callout }, color: { $0.bg }).fixedSize(horizontal: false, vertical: true)
                .padding(.vertical, QhSpacing.x3)
            Spacer(minLength: 0)
            Button(action: { Track.tap("undo_bar_undo"); onUndo() }) {
                Text(actionTitle).qhText({ $0.label }, color: { $0.gold })
                    .padding(.horizontal, QhSpacing.x3).frame(minHeight: QhSpacing.minTouch)
            }
            .buttonStyle(.plain)
        }
        .padding(.leading, QhSpacing.x4).padding(.trailing, QhSpacing.x2)
        .background(qh.colors.ink, in: RoundedRectangle(cornerRadius: QhSpacing.x4, style: .continuous))
        .padding(.horizontal, QhSpacing.screen).padding(.bottom, QhSpacing.x2)
        .accessibilityElement(children: .contain)
    }
}

#Preview("Undo light") { UndoBar(message: "Закладка удалена", actionTitle: "Отменить") {}.qhPreviewTheme() }
#Preview("Undo dark") { UndoBar(message: "Закладка удалена", actionTitle: "Отменить") {}.qhPreviewTheme(dark: true) }
