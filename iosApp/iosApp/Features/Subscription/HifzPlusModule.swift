import ComposeApp
import SwiftUI

/// «Hifz+ без замков» (mockup PlusModule): the block next to the voice check. A gold «Hifz+» label, what the check does in three short
/// lines, «Сегодня одна проверка — без подписки» while the free check of the day is still there, «Проверить сейчас» and «Подробнее о Hifz+».
/// Nothing is shut: the check works now, the block only says what Hifz+ adds. iOS only; shown where Hifz+ exists
/// (`HifzPlusStore.shared.isAvailable`) and the person does not have it yet. One filled button per screen belongs to the screen, so
/// «Проверить сейчас» is the tonal one. The words are the shared `ReaderVoiceCopy`.
struct HifzPlusModule: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.dynamicTypeSize) private var typeSize
    /// The free check of the day has not been used yet.
    let freeCheckLeft: Bool
    let checkNow: () -> Void
    let learnMore: () -> Void

    /// Whether the block is for this person on this build: Hifz+ exists and is not active.
    static var isRelevant: Bool { HifzPlusStore.shared.isAvailable && !HifzPlusStore.shared.isPlus }

    var body: some View {
        let rv = copy.readerVoice
        VStack(alignment: .leading, spacing: QhSpacing.x3) {
            HStack(alignment: .firstTextBaseline, spacing: QhSpacing.x2) {
                label
                Text(rv.plusTitle).qhText({ $0.headline }).fixedSize(horizontal: false, vertical: true)
            }
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                benefit("waveform", rv.plusBenefit1Title, rv.plusBenefit1Body)
                benefit("scope", rv.plusBenefit2Title, rv.plusBenefit2Body)
                benefit("arrow.counterclockwise", rv.plusBenefit3Title, rv.plusBenefit3Body)
            }
            if freeCheckLeft {
                Text(rv.freePerDay).qhText({ $0.label }, color: { $0.gold }).fixedSize(horizontal: false, vertical: true)
            }
            QhButton(rv.plusCheckNow, variant: .tonal, size: .m, icon: "mic", fullWidth: true, action: { Track.tap("subscription_plus_check_now"); checkNow() })
            QhButton(rv.plusLearnMore, variant: .text, size: .m, fullWidth: true, action: { Track.tap("subscription_plus_learn_more"); learnMore() })
        }
        .padding(QhSpacing.card)
        .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 20, style: .continuous).strokeBorder(qh.colors.gold.opacity(0.45), lineWidth: 1))
        .accessibilityElement(children: .contain)
    }

    private var label: some View {
        Text("Hifz+").qhText({ $0.label }, color: { _ in qh.isDark ? Color.black.opacity(0.8) : Color.white })
            .padding(.horizontal, QhSpacing.x2).padding(.vertical, 2)
            .background(qh.colors.gold, in: Capsule())
            .accessibilityLabel("Hifz+")
    }

    private func benefit(_ icon: String, _ title: String, _ body: String) -> some View {
        HStack(alignment: .top, spacing: QhSpacing.x3) {
            Image(systemName: icon).qhIcon(16, weight: .semibold, relativeTo: .body).foregroundStyle(qh.colors.gold)
                .frame(width: 24, alignment: .center).accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 0) {
                Text(title).qhText({ $0.body }).fixedSize(horizontal: false, vertical: true)
                Text(body).qhText({ $0.callout }, color: { $0.inkSecondary }).fixedSize(horizontal: false, vertical: true)
            }
        }
        .accessibilityElement(children: .combine)
    }
}

/// The explanation in the app, before the paywall, once the free check of the day is used: what happened, when the next one comes, and
/// where Hifz+ leads. Not a system alert. «Подробнее о Hifz+» is the one filled button; «Не сейчас» is quiet.
struct HifzPlusLimitSheet: View {
    @Environment(Copy.self) private var copy
    let onLearnMore: () -> Void
    let onNotNow: () -> Void

    var body: some View {
        let rv = copy.readerVoice
        VStack(alignment: .leading, spacing: QhSpacing.x3) {
            Text(rv.limitTitle).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
            Text(rv.limitBody).qhText({ $0.body }, color: { $0.inkSecondary }).fixedSize(horizontal: false, vertical: true)
            QhButton(rv.plusLearnMore, fullWidth: true, action: onLearnMore).padding(.top, QhSpacing.x2)
            QhButton(rv.limitNotNow, variant: .text, size: .m, fullWidth: true, action: onNotNow)
        }
        .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x5)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .qhSheetStyle([.medium, .large])
    }
}

/// Presents [HifzPlusLimitSheet]; «Подробнее о Hifz+» closes it and then opens the paywall (a cover cannot open while a sheet leaves).
private struct HifzPlusLimitHost: ViewModifier {
    @Binding var isPresented: Bool
    @Binding var showPaywall: Bool
    @State private var openPaywallAfter = false

    func body(content: Content) -> some View {
        content.sheet(isPresented: $isPresented, onDismiss: {
            if openPaywallAfter {
                openPaywallAfter = false
                showPaywall = true
            }
        }) {
            HifzPlusLimitSheet(onLearnMore: { Track.tap("subscription_learn_more"); openPaywallAfter = true; isPresented = false }, onNotNow: { Track.tap("subscription_not_now"); isPresented = false })
        }
    }
}

extension View {
    /// The in-app explanation of the daily limit of the voice check; its «Подробнее о Hifz+» sets [showPaywall] when the sheet is gone.
    func hifzPlusLimitSheet(isPresented: Binding<Bool>, showPaywall: Binding<Bool>) -> some View {
        modifier(HifzPlusLimitHost(isPresented: isPresented, showPaywall: showPaywall))
    }
}
