import ComposeApp
import SwiftUI

/// The Hifz+ block of Settings: status (opens the paywall), restore, manage, redeem a code, the App User ID for support.
struct HifzPlusSettingsSection: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.toaster) private var toaster
    @State private var showPaywall = false
    private var store: HifzPlusStore { HifzPlusStore.shared }

    var body: some View {
        let t = HifzPlusCopy.of(copy.language)
        SettingsSection(title: t.settingsSection) {
            QhNavRow(title: "Hifz+", description: status(t), icon: "plus.circle", iconTint: qh.colors.gold) {
                showPaywall = true
            }
            QhNavRow(title: t.restorePurchases, icon: "arrow.clockwise", iconTint: qh.colors.primary) {
                Task { await store.restore() }
            }
            // Nothing to manage without a subscription; the row would only push «Чтение и звук» further down.
            if store.isPlus {
                QhNavRow(title: t.manage, icon: "creditcard", iconTint: qh.colors.primary) {
                    _ = SettingsLinks.open(HifzPlusStore.manageURL)
                }
            }
            QhNavRow(title: t.redeem, icon: "ticket", iconTint: qh.colors.gold) { store.redeemCode() }
            if let id = store.appUserID {
                QhValueRow(title: t.userID, value: String(id.suffix(8)), icon: "number", iconTint: qh.colors.inkSecondary) {
                    UIPasteboard.general.string = id
                    toaster.show(t.userIDCopied, kind: .success)
                }
            }
        }
        .task {
            store.language = copy.language
            store.start()
            #if DEBUG
            // QA and screenshots: `-qhPaywall YES` opens the paywall as soon as Settings shows.
            if UserDefaults.standard.bool(forKey: "qhPaywall") { showPaywall = true }
            #endif
        }
        .fullScreenCover(isPresented: $showPaywall) { PaywallView() }
        .alert("Hifz+", isPresented: Binding(get: { store.message != nil && !showPaywall }, set: { if !$0 { store.message = nil } })) {
            Button(t.ok, role: .cancel) {}
        } message: {
            Text(text(for: store.message, t))
        }
    }

    private func status(_ t: HifzPlusCopy) -> String {
        guard store.isPlus else { return t.rowInactive }
        if let end = store.expiresAt {
            return t.rowActive + " · " + t.until(end.formatted(date: .abbreviated, time: .omitted))
        }
        return t.rowActive + " · " + t.lifetimeStatus
    }

    private func text(for message: HifzPlusMessage?, _ t: HifzPlusCopy) -> String {
        switch message {
        case .restoredNothing: return t.restoredNothing
        case .restoredOk: return t.restoredOk
        case .purchaseFailed: return t.purchaseFailed
        default: return t.unavailable
        }
    }
}
