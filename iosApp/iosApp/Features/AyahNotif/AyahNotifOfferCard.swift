import ComposeApp
import SwiftUI

/// The one offer of the ayah notifications (plan §4, §9.2; Android `AyahNotifOfferCard`). Show it only when
/// `IosAyahNotif.shared.shouldOffer(...)` is true; `onDone` hides it. "Turn on" asks the permission and turns the notifications on with
/// the defaults (3 times a week, morning); "Not now" never asks again.
struct AyahNotifOfferCard: View {
    @Environment(Copy.self) private var copy
    let onDone: () -> Void

    var body: some View {
        let c = IosAyahNotif.shared.words(language: copy.language)
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            Text(c.offerTitle).qhText({ $0.title2 }, color: { $0.ink })
            Text(c.offerBody).qhText({ $0.callout }, color: { $0.inkSecondary })
            HStack(spacing: QhSpacing.x2) {
                QhButton(c.offerYes, variant: .primary, size: .s) { Track.tap("ayah_notif_offer_yes");
                    Task {
                        let granted = await NotificationPermission.request()
                        IosAyahNotif.shared.answerOffer(yes: granted)
                        onDone()
                    }
                }
                QhButton(c.offerNo, variant: .text, size: .s) { Track.tap("ayah_notif_offer_no");
                    IosAyahNotif.shared.answerOffer(yes: false)
                    onDone()
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .onAppear { IosAyahNotif.shared.offerShown() }
    }
}
