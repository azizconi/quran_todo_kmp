import SwiftUI

/// «Конец суры»: the page after the last ayah of a surah. The name of the surah in calligraphy, «Следующая: Аль-Имран» under it, and the
/// offer to mark the khatm when there is one. Scrolling on goes on with the next surah; «Слушать» there starts it.
struct ScrollSurahEndPage: View {
    let arabicName: String
    let surahName: String
    let nextLine: String?
    let khatmTitle: String?
    let onKhatm: () -> Void
    let topInset: CGFloat
    let bottomInset: CGFloat

    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.qhReduceMotion) private var reduced

    var body: some View {
        let drift: CGFloat = reduced ? 0 : 24
        return VStack(spacing: QhSpacing.x4) {
            Text(copy.reading.surahEndTitle).qhText({ $0.callout }, color: { $0.inkSecondary })
            Group {
                if arabicName.isEmpty {
                    Text(surahName).qhText({ $0.title1 })
                } else {
                    Text(arabicName)
                        .font(.custom(QhQuranFace.ruqaa.postScriptName, fixedSize: 52))
                        .foregroundStyle(qh.colors.gold)
                        .environment(\.layoutDirection, .rightToLeft)
                        .lineLimit(1).minimumScaleFactor(0.4)
                        .accessibilityHidden(true)
                    Text(surahName).qhText({ $0.callout }, color: { $0.inkSecondary })
                }
            }
            .multilineTextAlignment(.center)
            .scrollTransition(axis: .vertical) { view, phase in view.offset(y: phase.value * drift) }
            if let nextLine {
                Text(nextLine).qhText({ $0.title2 }, color: { $0.primary }).multilineTextAlignment(.center).padding(.top, QhSpacing.x4)
            }
            if let khatmTitle {
                QhButton(khatmTitle, variant: .tonal, size: .m, icon: "checkmark.circle", action: onKhatm).padding(.top, QhSpacing.x2)
            }
        }
        .padding(.horizontal, QhSpacing.screen)
        .padding(.top, topInset).padding(.bottom, bottomInset)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .accessibilityElement(children: .contain)
    }
}
