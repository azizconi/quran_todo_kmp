import ComposeApp
import SwiftUI

/// The Hifz+ paywall: one screen, no scrolling at the default text size, prices on screen at once. Calm tone, no urgency.
struct PaywallView: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    @State private var selected: PlanKind = .year
    @State private var notificationsDenied = false
    private var store: HifzPlusStore { HifzPlusStore.shared }

    var body: some View {
        let t = HifzPlusCopy.of(copy.language)
        let pending = store.isLive && !store.isLoaded
        let shown = pending ? PaywallOffers.placeholder(ramadan: false) : store.offers
        ZStack {
            qh.colors.bg.ignoresSafeArea()
            // Always a scroll view: ViewThatFits could pick the bare column and clip the Terms/Privacy links
            // (iPhone app on iPad, large text). Fills the height so it looks unscrolled when it fits.
            GeometryReader { geo in
                ScrollView {
                    column(t, shown, pending: pending)
                        .frame(minHeight: geo.size.height)
                }
                .qhListColumn()
                .scrollBounceBehavior(.basedOnSize)
            }
        }
        .trackCover(AnalyticsScreens.shared.PAYWALL)
        .onAppear { store.language = copy.language; store.start() }
        .task { notificationsDenied = await TrialReminder.remindersDenied() }
        // Bought or restored: the paywall has done its job. "Restored" needs no alert when the screen closes.
        .onChange(of: store.isPlus) { _, plus in
            guard plus else { return }
            if store.message == .restoredOk { store.message = nil }
            dismiss()
        }
        .alert(alertTitle(t), isPresented: alertBinding) {
            alertButtons(t)
        } message: {
            if let text = alertText(t) { Text(text) }
        }
    }

    // MARK: Layout

    private func column(_ t: HifzPlusCopy, _ offers: PaywallOffers, pending: Bool) -> some View {
        VStack(spacing: 0) {
            topRow(t)
            Spacer(minLength: QhSpacing.x2)
            mark.padding(.bottom, QhSpacing.x3)
            if offers.isRamadan {
                Text(t.ramadanOverline).qhText({ $0.label }, color: { $0.gold })
                    .padding(.bottom, QhSpacing.x1)
            }
            Text(t.title).qhText({ $0.headline }).multilineTextAlignment(.center)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)
            Spacer(minLength: QhSpacing.x3)
            benefits(t, ramadan: offers.isRamadan)
            Spacer(minLength: QhSpacing.x4)
            cards(t, offers).redacted(reason: pending ? .placeholder : [])
            lifetimeLine(t, offers.lifetime).padding(.top, QhSpacing.x2).redacted(reason: pending ? .placeholder : [])
            Spacer(minLength: QhSpacing.x4)
            cta(t, offers)
            Text(selected == .lifetime ? " " : (notificationsDenied ? " " : t.reassurance))
                .qhText({ $0.label }, color: { $0.inkSecondary })
                .multilineTextAlignment(.center)
                .padding(.top, QhSpacing.x2)
                .opacity(offers.offer(selected)?.trialDays != nil ? 1 : 0)
            legal(t, offers).padding(.top, QhSpacing.x2)
            links(t).padding(.top, QhSpacing.x1)
        }
        .padding(.horizontal, QhSpacing.screen)
        .padding(.bottom, QhSpacing.x2)
        .frame(maxWidth: .infinity)
    }

    private func topRow(_ t: HifzPlusCopy) -> some View {
        HStack {
            Button { Track.tap("subscription_restore"); Task { await store.restore() } } label: {
                Text(t.restore).qhText({ $0.callout }, color: { $0.primary })
                    .frame(minHeight: QhSpacing.minTouch)
            }
            .disabled(store.busy)
            Spacer()
            Button { Track.tap("subscription_close"); dismiss() } label: {
                Image(systemName: "xmark").font(.system(size: 15, weight: .semibold))
                    .foregroundStyle(qh.colors.inkSecondary)
                    .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
            }
            .accessibilityLabel(t.close)
        }
        .padding(.top, QhSpacing.x1)
    }

    /// The mark: «حفظ» in a thin circle with a small plus. Calligraphy and a circle only.
    private var mark: some View {
        ZStack {
            Circle().strokeBorder(qh.colors.primary, lineWidth: 1)
            Text("حفظ").font(.custom("AmiriQuran-Regular", size: 26)).foregroundStyle(qh.colors.primary).offset(y: -2)
        }
        .frame(width: 56, height: 56)
        .overlay(alignment: .topTrailing) {
            Image(systemName: "plus").font(.system(size: 9, weight: .bold))
                .foregroundStyle(qh.colors.onPrimary)
                .frame(width: 18, height: 18)
                .background(qh.colors.primary, in: Circle())
                .overlay(Circle().strokeBorder(qh.colors.bg, lineWidth: 2))
                .offset(x: 4, y: -2)
        }
        .accessibilityHidden(true)
    }

    private func benefits(_ t: HifzPlusCopy, ramadan: Bool) -> some View {
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            benefit(t.benefit1)
            benefit(t.benefit2)
            if ramadan { benefit(t.benefit3Ramadan) }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func benefit(_ text: String) -> some View {
        HStack(alignment: .firstTextBaseline, spacing: QhSpacing.x3) {
            Image(systemName: "checkmark").font(.system(size: 12, weight: .bold)).foregroundStyle(qh.colors.primary)
            Text(text).qhText({ $0.callout }).fixedSize(horizontal: false, vertical: true)
        }
        .accessibilityElement(children: .combine)
    }

    // MARK: Plans

    private func cards(_ t: HifzPlusCopy, _ offers: PaywallOffers) -> some View {
        VStack(spacing: QhSpacing.x2) {
            let compact = offers.visiblePlans.count > 2
            ForEach(offers.visiblePlans) { kind in
                switch kind {
                case .year:
                    if let year = offers.year {
                        yearCard(t, year, regular: year.isPayUpFront ? (price: year.renewalPrice, priceText: year.renewalPriceText) : nil)
                    }
                case .trialYear:
                    if let offer = offers.trialYear { trialYearCard(t, offer, compact: compact) }
                case .month:
                    if let month = offers.month { monthCard(t, month, compact: compact) }
                case .lifetime:
                    EmptyView()
                }
            }
        }
    }

    private func yearCard(_ t: HifzPlusCopy, _ year: PlanOffer, regular: (price: Decimal, priceText: String)?) -> some View {
        let isOn = selected == .year
        return planFrame(isOn: isOn, name: t.yearName,
                         subtitle: t.yearSubtitle(perMonth: year.perMonthText ?? ""),
                         price: year.priceText, big: true, chip: regular.flatMap { r in
                             PaywallPricing.discountPercent(regular: r.price, price: year.price).map { "−\($0)%" }
                         }, struck: regular?.priceText) { selected = .year }
    }

    private func monthCard(_ t: HifzPlusCopy, _ month: PlanOffer, compact: Bool) -> some View {
        planFrame(isOn: selected == .month, name: t.monthName, subtitle: nil, price: month.priceText, big: false,
                  chip: nil, struck: nil, compact: compact) { selected = .month }
    }

    /// The year with the free trial (Ramadan offering): its full price, no word about cost in the title.
    private func trialYearCard(_ t: HifzPlusCopy, _ offer: PlanOffer, compact: Bool) -> some View {
        let name = offer.trialDays.map { t.trialYearName($0) } ?? t.yearName
        return planFrame(isOn: selected == .trialYear, name: name, subtitle: nil, price: offer.priceText, big: false,
                         chip: nil, struck: nil, compact: compact) { selected = .trialYear }
    }

    private func planFrame(isOn: Bool, name: String, subtitle: String?, price: String, big: Bool, chip: String?, struck: String?, compact: Bool = false,
                           tap: @escaping () -> Void) -> some View {
        HStack(spacing: QhSpacing.x3) {
            Image(systemName: isOn ? "checkmark.circle.fill" : "circle")
                .font(.system(size: 22))
                .foregroundStyle(isOn ? qh.colors.primary : qh.colors.inkTertiary)
            VStack(alignment: .leading, spacing: 2) {
                HStack(spacing: QhSpacing.x2) {
                    Text(name).qhText({ $0.title2 })
                    if let chip {
                        Text(chip).qhText({ $0.label }, color: { $0.onPrimary })
                            .padding(.horizontal, 8).padding(.vertical, 2)
                            .background(qh.colors.primary, in: Capsule())
                    }
                }
                if let subtitle {
                    Text(subtitle).qhText({ $0.label }, color: { $0.inkSecondary })
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            Spacer(minLength: QhSpacing.x2)
            VStack(alignment: .trailing, spacing: 0) {
                if let struck {
                    Text(struck).qhText({ $0.label }, color: { $0.inkSecondary }).strikethrough()
                }
                Text(price).qhText({ big ? $0.headline : $0.title2 }).multilineTextAlignment(.trailing).fixedSize(horizontal: false, vertical: true)
            }
        }
        .padding(.horizontal, QhSpacing.card).padding(.vertical, big ? QhSpacing.x3 : (compact ? QhSpacing.x1 + 2 : QhSpacing.x2 + 2))
        .frame(minHeight: big ? 72 : (compact ? 48 : 56))
        .background(isOn ? qh.colors.primaryContainer : qh.colors.surface, in: qh.shapes.mdShape)
        .overlay(qh.shapes.mdShape.strokeBorder(isOn ? qh.colors.primary : qh.colors.hairline, lineWidth: isOn ? 1.5 : 1))
        .pressable(haptic: .segment, shape: qh.shapes.mdShape, action: { Track.tap("subscription_tap"); tap() })
        .animation(QhMotion.reduced ? nil : QhMotion.snappy, value: isOn)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(isOn ? [.isButton, .isSelected] : .isButton)
    }

    private func lifetimeLine(_ t: HifzPlusCopy, _ lifetime: PlanOffer?) -> some View {
        Group {
            if let lifetime {
                Button { Track.tap("subscription_selected_lifetime"); selected = .lifetime } label: {
                    Text(t.lifetimeLine(lifetime.priceText))
                        .qhText({ $0.label }, color: { selected == .lifetime ? $0.primary : $0.inkSecondary })
                        .underline(selected != .lifetime)
                        .frame(minHeight: QhSpacing.minTouch)
                }
            }
        }
    }

    // MARK: Action and fine print

    private func cta(_ t: HifzPlusCopy, _ offers: PaywallOffers) -> some View {
        let title: String
        switch selected {
        case .year, .trialYear:
            title = offers.offer(selected)?.trialDays.map { t.tryDays($0) } ?? t.continueLabel
        case .month:
            title = t.continueLabel
        case .lifetime:
            title = t.buyLifetime(offers.lifetime?.priceText ?? "")
        }
        let unavailable = store.isLive && store.isLoaded && offers.offer(selected) == nil
        return QhButton(title, loading: store.busy, fullWidth: true) { Track.tap("subscription_purchase");
            Task { if await store.purchase(selected) { dismiss() } }
        }
        .disabled(unavailable)
    }

    private func legal(_ t: HifzPlusCopy, _ offers: PaywallOffers) -> some View {
        let text: String
        switch selected {
        case .year, .trialYear: text = offers.offer(selected).map { t.legalYear($0) } ?? ""
        case .month: text = t.legalMonth(offers.month?.priceText ?? "")
        case .lifetime: text = t.lifetimeLegal(offers.lifetime?.priceText ?? "")
        }
        return Text(text).qhText({ $0.label }, color: { $0.inkSecondary })
            .multilineTextAlignment(.center)
            .fixedSize(horizontal: false, vertical: true)
    }

    private func links(_ t: HifzPlusCopy) -> some View {
        HStack(spacing: QhSpacing.x2) {
            link(t.terms) { Track.tap("paywall_terms"); _ = SettingsLinks.open(PaywallLinks.terms) }
            dot
            link(t.privacy) { Track.tap("paywall_privacy"); _ = SettingsLinks.open(SettingsLinks.privacyPolicy(copy.language)) }
            dot
            link(t.code) { Track.tap("paywall_code"); store.redeemCode() }
        }
    }

    private var dot: some View { Text("·").qhText({ $0.label }, color: { $0.inkSecondary }) }

    private func link(_ title: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title).qhText({ $0.label }, color: { $0.primary }).frame(minHeight: QhSpacing.minTouch)
        }
    }

    // MARK: Messages

    private var alertBinding: Binding<Bool> {
        Binding(get: { store.message != nil }, set: { if !$0 { store.message = nil } })
    }

    private func alertTitle(_ t: HifzPlusCopy) -> String {
        switch store.message {
        case .lifetimeWhileSubscribed: return t.lifetimeNoteTitle
        case .pendingApproval: return t.pendingApproval
        default: return "Hifz+"
        }
    }

    private func alertText(_ t: HifzPlusCopy) -> String? {
        switch store.message {
        case .unavailable: return t.unavailable
        case .purchaseFailed: return t.purchaseFailed
        case .pendingApproval: return t.pendingApprovalNote
        case .restoredNothing: return t.restoredNothing
        case .restoredOk: return t.restoredOk
        case .lifetimeWhileSubscribed: return t.lifetimeNoteBody
        case nil: return nil
        }
    }

    @ViewBuilder
    private func alertButtons(_ t: HifzPlusCopy) -> some View {
        if store.message == .lifetimeWhileSubscribed {
            Button(t.openAppleSettings) { Track.tap("subscription_open_apple_settings"); _ = SettingsLinks.open(HifzPlusStore.manageURL) }
            Button(t.buyAnyway) { Track.tap("subscription_buy_anyway"); Task { if await store.purchase(.lifetime, force: true) { dismiss() } } }
            Button(t.cancel, role: .cancel) { Track.tap("subscription_cancel");}
        } else {
            Button(t.ok, role: .cancel) { Track.tap("subscription_ok");}
        }
    }
}

enum PaywallLinks {
    /// Apple's standard license agreement for apps sold with auto-renewable subscriptions.
    static let terms = URL(string: "https://www.apple.com/legal/internet-services/itunes/dev/stdeula/")
}
