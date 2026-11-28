import ComposeApp
import SwiftUI

/// The two big buttons of the Quran tab and the line of the one shared place under them (stage 3, the Swift twin of the Android
/// `ScrollEntryButtons`): «Читать» (the reader at the place, text or pages by the person's mode) and «Листать» (the scroll screen at the
/// same place), then «Аль-Бакара · 255». The line is hidden until something was read.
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
            // From AX1 the two buttons stack, each the full width: side by side they break "Read" and "Scroll" in the middle of a word.
            let layout = typeSize.isAccessibilitySize ? AnyLayout(VStackLayout(spacing: QhSpacing.x3)) : AnyLayout(HStackLayout(spacing: QhSpacing.x3))
            layout {
                QhButton(t.quranRead, variant: .primary, size: .l, fullWidth: true, action: onRead)
                QhButton(t.quranScroll, variant: .tonal, size: .l, fullWidth: true, action: onScroll)
            }
            if let item, !item.isFresh {
                Text(t.quranContinue(name: item.name, ayah: item.ayah))
                    .qhText({ $0.callout }, color: { $0.inkSecondary })
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                    .padding(.horizontal, QhSpacing.x1)
            }
        }
    }
}
