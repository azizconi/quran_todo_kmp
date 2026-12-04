import SwiftUI

/// The top of the reader (the mockup Reader): the back button, the title and «Aa» and «⋯» as round glass buttons over a gradient that
/// takes the page colour, so the text goes up under them. The title is the surah name in the middle with «Джуз 3 · стр. 42» under it;
/// a tap on it opens «Перейти». «⋯» is a `Menu` given by the screen.
struct ReaderGlassBar<More: View>: View {
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize
    @Environment(\.qhReaderPane) private var pane

    /// The height of the row of buttons plus a little air; the list starts below it.
    static var rowHeight: CGFloat { QhSpacing.minTouch + 8 }

    let title: String
    let place: String?
    let backLabel: String
    let appearanceLabel: String
    let goToHint: String
    let onBack: () -> Void
    let onGoTo: () -> Void
    let onAppearance: () -> Void
    let more: More

    init(title: String, place: String?, backLabel: String, appearanceLabel: String, goToHint: String,
         onBack: @escaping () -> Void, onGoTo: @escaping () -> Void, onAppearance: @escaping () -> Void, @ViewBuilder more: () -> More) {
        self.title = title; self.place = place; self.backLabel = backLabel; self.appearanceLabel = appearanceLabel; self.goToHint = goToHint
        self.onBack = onBack; self.onGoTo = onGoTo; self.onAppearance = onAppearance; self.more = more()
    }

    var body: some View {
        HStack(spacing: QhSpacing.x2) {
            // In the detail pane of the Quran tab «back» is the surah list: a button that slides it in (portrait), or nothing (the list is beside).
            if pane == .landscape {
                Color.clear.frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch).accessibilityHidden(true)
            } else {
                Button(action: onBack) {
                    glass { Image(systemName: pane == .portrait ? "sidebar.leading" : "chevron.backward").qhIcon(17, weight: .semibold).foregroundStyle(qh.colors.ink) }
                }
                .buttonStyle(.plain)
                .accessibilityLabel(backLabel)
            }
            Button(action: onGoTo) {
                VStack(spacing: 0) {
                    Text(title).qhText({ $0.title2 }).multilineTextAlignment(.center)
                    if let place { Text(place).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.center) }
                }
                .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityElement(children: .combine)
            .accessibilityLabel(place.map { "\(title), \($0)" } ?? title)
            .accessibilityHint(goToHint)
            .accessibilityAddTraits([.isButton, .isHeader])
            Button(action: onAppearance) { glass { Text("Aa").font(.custom("Manrope-Bold", size: 17)).foregroundStyle(qh.colors.ink) } }
                .buttonStyle(.plain)
                .accessibilityLabel(appearanceLabel)
            more
        }
        .padding(.horizontal, QhSpacing.x4)
        .padding(.bottom, 4)
        .background(alignment: .top) {
            LinearGradient(stops: [.init(color: qh.colors.readerBg, location: 0.55), .init(color: qh.colors.readerBg.opacity(0), location: 1)],
                           startPoint: .top, endPoint: .bottom)
                .padding(.bottom, -28)
                .ignoresSafeArea(edges: .top)
                .allowsHitTesting(false)
        }
        // The buttons stop growing at the first accessibility size; the title is free to wrap.
        .dynamicTypeSize(...DynamicTypeSize.accessibility2)
    }

    private func glass<Content: View>(@ViewBuilder _ content: () -> Content) -> some View {
        content()
            .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
            .qhGlass(in: Circle(), interactive: true)
            .contentShape(Circle())
    }
}
