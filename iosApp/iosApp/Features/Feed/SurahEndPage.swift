import ComposeApp
import SwiftUI

/// «Конец суры» (mockup ScrollEnd): the chip «✓ Аль-Фатиха прочитана», the NEXT surah in calligraphy between two gold lines,
/// «Следующая сура · Аль-Бакара · 286 аятов», the offer to mark the khatm when there is one, and at the foot the peek «Листайте дальше · 2:1»
/// with the first ayah of the next surah. Scrolling on goes on with the next surah; «Слушать» there starts it.
struct ScrollSurahEndPage: View {
    let readLine: String
    /// The next surah: its Arabic name, its name and the line «Аль-Бакара · 286 аятов»; nil after Al-Nas.
    let nextArabic: String?
    let nextLine: String?
    let nextLabel: String
    let peekTitle: String?
    let peekText: String?
    let khatmTitle: String?
    let onKhatm: () -> Void
    /// The page has come to rest: its parts arrive.
    var arrived: Bool = true
    let onNext: () -> Void
    let topInset: CGFloat
    let bottomInset: CGFloat

    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced

    var body: some View {
        let drift: CGFloat = reduced ? 0 : 24
        return ZStack(alignment: .bottom) {
            VStack(spacing: QhSpacing.x2) {
                HStack(spacing: QhSpacing.x2) {
                    Image(systemName: "checkmark").qhIcon(12, weight: .bold).accessibilityHidden(true)
                    Text(readLine).qhText({ $0.label })
                }
                .foregroundStyle(qh.colors.onPrimaryContainer)
                .padding(.horizontal, QhSpacing.x3).padding(.vertical, 5)
                .background(qh.colors.primaryContainer, in: Capsule())
                .accessibilityAddTraits(.isHeader)
                if let nextLine {
                    Button(action: onNext) {
                        VStack(spacing: QhSpacing.x1) {
                            HStack(spacing: 14) {
                                Rectangle().fill(qh.colors.gold).frame(width: 48, height: 1)
                                if let nextArabic, !nextArabic.isEmpty {
                                    Text(nextArabic)
                                        .font(.custom(QhQuranFace.ruqaa.postScriptName, fixedSize: 48))
                                        .foregroundStyle(qh.colors.ink)
                                        .environment(\.layoutDirection, .rightToLeft)
                                        .lineLimit(1).minimumScaleFactor(0.4)
                                        .accessibilityHidden(true)
                                }
                                Rectangle().fill(qh.colors.gold).frame(width: 48, height: 1)
                            }
                            .padding(.top, QhSpacing.x6)
                            Text(nextLabel).qhText({ $0.label }, color: { $0.inkSecondary })
                            Text(nextLine).qhText({ $0.title1 }).multilineTextAlignment(.center)
                        }
                        .scrollTransition(axis: .vertical) { view, phase in view.offset(y: phase.value * drift) }
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                }
                if let khatmTitle {
                    QhButton(khatmTitle, variant: .tonal, size: .m, icon: "checkmark.circle", action: onKhatm).padding(.top, QhSpacing.x4)
                }
            }
            .feedArrive(arrived, index: 0)
            .padding(.horizontal, QhSpacing.screen)
            .padding(.top, topInset).padding(.bottom, bottomInset + (peekText == nil ? 0 : 104))
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            if let peekTitle, let peekText {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    Rectangle().fill(qh.colors.hairline).frame(height: 1)
                    Text("\u{2193} \(peekTitle)").qhText({ $0.label }, color: { $0.primary })
                    Text(peekText).qhText({ $0.body }, color: { $0.inkSecondary }).lineLimit(2)
                }
                .frame(maxWidth: .infinity, maxHeight: 100, alignment: .top)
                .clipped()
                .mask(LinearGradient(colors: [.black, .black.opacity(0.5), .clear], startPoint: .top, endPoint: .bottom))
                .padding(.horizontal, QhSpacing.screen)
                .padding(.bottom, bottomInset)
                .feedArrive(arrived, index: 2)
                .accessibilityHidden(true)
            }
        }
        .accessibilityElement(children: .contain)
    }
}
