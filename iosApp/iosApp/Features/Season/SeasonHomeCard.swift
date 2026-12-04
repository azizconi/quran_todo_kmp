import ComposeApp
import SwiftUI

/// The card of the season under the lesson (`SeasonHomeCard.kt`): one quiet row at a time chosen by the date (the whole row is the button), and a close button
/// that hides it until tomorrow. The card of a khatm goal (the ten days, the Hijri year) makes the plan through `KhatmViewModel.create`.
struct SeasonHomeCard: View {
    @Environment(Copy.self) private var copy
    @Environment(AppEnvironment.self) private var env
    @Environment(\.qh) private var qh
    @LazyModel private var model = SeasonCardModel()
    @LazyModel private var khatm = KhatmModel()
    let onOpenRamadan: () -> Void
    let onOpenNights: () -> Void
    /// «Итоги Рамадана» (the card of Eid al-Fitr).
    var onOpenSummary: () -> Void = {}
    let onOpenLesson: () -> Void
    let onOpenReader: (Int, Int) -> Void
    /// The last row of the plan of the day on Today (TODAY_V2_PLAN §3): a gold arch tile, the title, «По желанию», the chevron.
    var asPlanRow = false

    var body: some View {
        if let card = model.ui.value.card, asPlanRow {
            planRow(card)
                .task(id: card.id) { model.vm.track(event: "season_card_shown") }
                .task { khatm.bind(toaster: env.toaster, copy: copy) }
        } else if let card = model.ui.value.card {
            let c = copy.season
            let title = c.cardTitle(card: card)
            let body = c.cardBody(card: card)
            let tappable = c.cardAction(card: card) != nil
            QhCard(style: festive(card) ? .hero : .standard) {
                // One quiet row: the title and the line under it, a chevron; the whole row opens the place (no second button).
                HStack(alignment: .center, spacing: QhSpacing.x2) {
                    Button { Track.tap("season_act"); act(card) } label: {
                        HStack(alignment: .center, spacing: QhSpacing.x2) {
                            VStack(alignment: .leading, spacing: QhSpacing.x1) {
                                Text(title).qhText({ $0.title2 }).multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
                                Text(body).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.leading)
                                    .fixedSize(horizontal: false, vertical: true)
                            }
                            Spacer(minLength: 0)
                            if tappable {
                                Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold, relativeTo: .footnote)
                                    .foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
                            }
                        }
                        .frame(minHeight: QhSpacing.minTouch)
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .disabled(!tappable)
                    .accessibilityElement(children: .combine)
                    .accessibilityAddTraits(tappable ? .isButton : [])
                    Button { Track.tap("season_dismiss"); model.vm.dismiss() } label: {
                        Image(systemName: "xmark").font(.system(size: 14, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary)
                            .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(c.dismiss)
                }
            }
            .accessibilityElement(children: .contain)
            .task(id: card.id) { model.vm.track(event: "season_card_shown") }
            .task { khatm.bind(toaster: env.toaster, copy: copy) }
        }
    }

    private func planRow(_ card: SeasonCard) -> some View {
        let c = copy.season
        let title = c.cardTitle(card: card)
        let line = "\(c.cardBody(card: card)) · \(copy.today.stepOptional)"
        let tappable = c.cardAction(card: card) != nil
        return HStack(alignment: .center, spacing: 0) {
            Button { Track.tap("today_season_row"); act(card) } label: {
                HStack(alignment: .center, spacing: 14) {
                    ZStack {
                        RoundedRectangle(cornerRadius: 9, style: .continuous).fill(qh.colors.goldContainer)
                        ArchShape().stroke(qh.colors.gold, lineWidth: 1.6).frame(width: 13, height: 16)
                    }
                    .frame(width: 28, height: 28)
                    .accessibilityHidden(true)
                    VStack(alignment: .leading, spacing: 1) {
                        Text(title).qhText({ $0.title2 }).multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
                        Text(line).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.leading)
                    }
                    .padding(.vertical, 10)
                    Spacer(minLength: 0)
                    if tappable {
                        Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold, relativeTo: .footnote)
                            .foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
                    }
                }
                .frame(minHeight: 64)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .disabled(!tappable)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("\(title). \(line)")
            .accessibilityAddTraits(tappable ? .isButton : [])
            Button { Track.tap("season_dismiss"); model.vm.dismiss() } label: {
                Image(systemName: "xmark").font(.system(size: 13, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary)
                    .frame(width: 36, height: QhSpacing.minTouch)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(c.dismiss)
        }
    }

    private func act(_ card: SeasonCard) {
        model.vm.track(event: "season_card_action")
        switch card.action {
        case .openRamadan: onOpenRamadan()
        case .openNights: onOpenNights()
        case .openSummary: onOpenSummary()
        case .openLesson: onOpenLesson()
        case .openReader: onOpenReader(Int(card.surah), Int(card.ayah))
        case .createKhatm: khatm.vm.create(days: KotlinInt(int: card.days), targetEpochDay: nil, fromPage: 1)
        default: break
        }
    }

    private func festive(_ card: SeasonCard) -> Bool {
        switch card.kind {
        case .eidFitr, .eidAdha, .arafah, .ramadan, .lastTen, .ramadanSoon: return true
        default: return false
        }
    }
}
