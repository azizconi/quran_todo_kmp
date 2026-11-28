import SwiftUI

/// The labelled actions under the surah header (UX26-F): «Слушать», «Следить за чтением», «Проверьте себя», «Страницы». Every app-specific
/// action is an icon with a word, as system bordered buttons; the row scrolls sideways at large text sizes and scrolls away with the
/// content. The same entries are in the «⋯» menu of the bar, so they stay reachable after the strip is gone.
struct ReaderActionStrip: View {
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    /// Audio of this surah is playing: the first button pauses.
    let playing: Bool
    let onListen: () -> Void
    let onFollow: () -> Void
    let onCheck: () -> Void
    let onPages: () -> Void

    var body: some View {
        let rv = copy.readerVoice
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: QhSpacing.x2) {
                action(playing ? "pause.fill" : "play.fill", playing ? copy.reader.pause : rv.listenAction, { QhHaptics.shared.perform(.tick); onListen() })
                action("mic", rv.follow, onFollow)
                action("eye", rv.checkYourself, onCheck)
                action("book.pages", rv.pagesAction, onPages)
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.vertical, QhSpacing.x1)
        }
        .padding(.horizontal, -QhSpacing.screen)
    }

    private func action(_ icon: String, _ label: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Label(label, systemImage: icon).qhText({ $0.label }, color: { $0.primary })
                .contentTransition(reduced ? .identity : .symbolEffect(.replace))
        }
        .buttonStyle(.bordered)
        .controlSize(.large)
        .tint(qh.colors.primary)
        .frame(minHeight: QhSpacing.minTouch)
    }
}
