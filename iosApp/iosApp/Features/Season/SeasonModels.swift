import ComposeApp
import Observation
import SwiftUI

/// The Kotlin `SeasonCardViewModel` (the card of the season on the Lesson tab): the card of the day and its dismissal.
@MainActor
@Observable
final class SeasonCardModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.seasonCard() }
    let ui: FlowState<SeasonCardUi>
    var vm: SeasonCardViewModel { holder.vm }

    init() { ui = FlowState(holder.vm.ui) }
}

/// The Kotlin `RamadanViewModel` (hub, last ten nights, summary, khatm by prayers) and the surah names of the language of the app.
@MainActor
@Observable
final class RamadanModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.ramadan() }
    let ui: FlowState<RamadanUi>
    private(set) var surahNames: [String] = []
    var vm: RamadanViewModel { holder.vm }

    init() { ui = FlowState(holder.vm.ui) }

    func loadNames(_ language: AppLanguage) async {
        if let names = try? await IosUi.shared.seasonNames.list(language: language) { surahNames = names }
    }

    func name(_ surah: Int) -> String {
        surahNames.indices.contains(surah - 1) ? surahNames[surah - 1] : "№ \(surah)"
    }
}

/// "04:55" for the minutes after midnight, as the khatm by prayers writes prayer times.
func seasonClock(_ minuteOfDay: Int) -> String {
    String(format: "%02d:%02d", minuteOfDay / 60, minuteOfDay % 60)
}

/// A Hifz+ screen for people without Hifz+: the same text everywhere, one button to the paywall.
struct SeasonPlusGate<Content: View>: View {
    @Environment(Copy.self) private var copy
    @State private var showPaywall = false
    private var store: HifzPlusStore { HifzPlusStore.shared }
    /// What the screen gives, under "Included in Hifz+".
    var about: String? = nil
    @ViewBuilder var content: () -> Content

    var body: some View {
        if store.isPlus {
            content()
        } else {
            QhCard(style: .hero, padding: QhSpacing.cardLarge) {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    Text(copy.season.plusBadge).qhText({ $0.overline }, color: { $0.primary })
                    Text(copy.season.needPlus).qhText({ $0.title2 })
                    if let about {
                        Text(about).qhText({ $0.body }, color: { $0.inkSecondary })
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    QhButton(copy.season.plusBadge, size: .m, fullWidth: true) { showPaywall = true }
                }
            }
            .fullScreenCover(isPresented: $showPaywall) { PaywallView() }
            // A quiet preview of what opens, so the screen is not empty; it cannot be used without Hifz+.
            VStack(alignment: .leading, spacing: QhSpacing.x3) { content() }
                .disabled(true)
                .opacity(0.45)
                .allowsHitTesting(false)
                .accessibilityHidden(true)
        }
    }
}
