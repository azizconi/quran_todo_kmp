import ComposeApp
import SwiftUI

/// The Hifz+ card at the very top of Settings (the owner's design: the paid benefits are seen first, never hidden in a list). Without
/// Hifz+ it shows what is paid and opens the paywall (which has «Restore» and «Code»); with Hifz+ it says «active», offers the
/// benefits as quick actions and opens the Hifz+ screen (status, manage, restore, code, support ID). Hidden when the store is
/// not available: no card, no fake prices.
struct HifzPlusSettingsSection: View {
    @Environment(Copy.self) private var copy
    @State private var showPaywall = false
    @State private var showScreen = false
    private var store: HifzPlusStore { HifzPlusStore.shared }

    var body: some View {
        Group {
            if store.isAvailable {
                Section {
                    HifzPlusCard(
                        isPlus: store.isPlus,
                        statusLine: store.expiresAt.map { HifzPlusCopy.of(copy.language).until($0.formatted(date: .abbreviated, time: .omitted)) },
                        open: { if store.isPlus { showScreen = true } else { showPaywall = true } }
                    )
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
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
        .sheet(isPresented: $showScreen) { HifzPlusScreen() }
    }
}

enum HifzPlusStatus {
    @MainActor
    static func line(_ store: HifzPlusStore, _ t: HifzPlusCopy) -> String {
        guard store.isPlus else { return t.rowInactive }
        if let end = store.expiresAt {
            return t.rowActive + " · " + t.until(end.formatted(date: .abbreviated, time: .omitted))
        }
        return t.rowActive + " · " + t.lifetimeStatus
    }

    @MainActor
    static func text(for message: HifzPlusMessage?, _ t: HifzPlusCopy) -> String {
        switch message {
        case .restoredNothing: return t.restoredNothing
        case .restoredOk: return t.restoredOk
        case .purchaseFailed: return t.purchaseFailed
        case .pendingApproval: return t.pendingApproval + ". " + t.pendingApprovalNote
        default: return t.unavailable
        }
    }
}

/// The Hifz+ screen of a subscriber: status, manage, restore purchases, enter a code, the support ID.
struct HifzPlusScreen: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    @Environment(\.toaster) private var toaster
    private var store: HifzPlusStore { HifzPlusStore.shared }

    var body: some View {
        let t = HifzPlusCopy.of(copy.language)
        NavigationStack {
            Form {
                SettingsSection(title: "") {
                    if store.isPlus {
                        QhNavRow(title: t.manage, icon: "creditcard", iconTint: qh.colors.primary) { Track.tap("subscription_manage");
                            _ = SettingsLinks.open(HifzPlusStore.manageURL)
                        }
                    }
                    QhNavRow(title: t.restorePurchases, icon: "arrow.clockwise", iconTint: qh.colors.primary) { Track.tap("subscription_restore_purchases");
                        Task { await store.restore() }
                    }
                    .disabled(store.busy)
                    QhNavRow(title: t.redeem, icon: "ticket", iconTint: qh.colors.gold) { Track.tap("subscription_redeem"); store.redeemCode() }
                    if let id = store.appUserID {
                        QhValueRow(title: t.userID, value: String(id.suffix(8)), icon: "number", iconTint: qh.colors.inkSecondary) { Track.tap("subscription_user_id");
                            UIPasteboard.general.string = id
                            toaster.show(t.userIDCopied, kind: .success)
                        }
                    }
                }
            }
            .qhSettingsForm()
            .navigationTitle("Hifz+")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) { Button(t.close) { Track.tap("subscription_close"); dismiss() } }
            }
        }
        .alert("Hifz+", isPresented: Binding(get: { store.message != nil }, set: { if !$0 { store.message = nil } })) {
            Button(t.ok, role: .cancel) { Track.tap("subscription_ok");}
        } message: {
            Text(HifzPlusStatus.text(for: store.message, t))
        }
    }
}
