import ComposeApp
import SwiftUI

/// The khatm card under the row "Check" of the Lesson tab (`KhatmCards.kt`): the card when there is a plan, and the quiet row "Khatm"
/// when there is none. Ramadan has its own entries on the Lesson tab (the season card and the row of the season).
struct KhatmHomeCards: View {
    @Environment(Copy.self) private var copy
    @Environment(AppEnvironment.self) private var env
    @Environment(\.qh) private var qh
    @LazyModel private var model = KhatmModel()
    let onOpenKhatm: () -> Void
    let onOpenKhatmPicker: () -> Void
    let onOpenMushaf: (Int) -> Void

    var body: some View {
        let ui = model.ui.value
        VStack(spacing: QhSpacing.x3) {
            if ui.loaded {
                if let state = ui.state {
                    KhatmCard(info: KhatmDayInfo(state: state, today: Int(ui.today)), readPage: ui.readPage.map { Int($0.int32Value) },
                              onOpen: onOpenKhatm, onNewTarget: onOpenKhatmPicker, onRead: onOpenMushaf,
                              onMarkRead: { Track.tap("khatm_mark_read"); model.vm.markPortionRead() })
                        .transition(.opacity.combined(with: .scale(scale: 0.98)))
                }
                // The card of Ramadan is the season card now (Features/Season/SeasonHomeCard.swift): it opens the Ramadan section.
                if ui.state == nil {
                    ReadingPlanEntry(label: copy.khatm.screenTitle, action: onOpenKhatm)
                }
            }
        }
        .animation(QhMotion.reduced ? nil : QhMotion.gentle, value: ui.state != nil)
        .task { model.bind(toaster: env.toaster, copy: copy) }
    }
}

/// "Khatm" with no plan yet: a card (not a bare link) with the book in a ring, at least 48pt tall.
private struct ReadingPlanEntry: View {
    @Environment(\.qh) private var qh
    let label: String
    let action: () -> Void

    var body: some View {
        QhCard(padding: QhSpacing.x3, onTap: action) {
            HStack(spacing: QhSpacing.x3) {
                KhatmRing(fraction: 0, icon: "book")
                Text(label).qhText({ $0.title2 }).multilineTextAlignment(.leading)
                Spacer(minLength: 0)
                Image(systemName: "chevron.right").font(.system(size: 12, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary)
                    .accessibilityHidden(true)
            }
            .frame(minHeight: QhSpacing.minTouch)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
        .accessibilityAddTraits(.isButton)
    }
}

/// A small ring of the plan's progress with an icon in the middle.
struct KhatmRing: View {
    @Environment(\.qh) private var qh
    let fraction: Double
    var icon = "book"

    var body: some View {
        ZStack {
            Circle().stroke(qh.colors.hairline, lineWidth: 5)
            Circle().trim(from: 0, to: max(min(fraction, 1), 0.0001))
                .stroke(qh.colors.primary, style: StrokeStyle(lineWidth: 5, lineCap: .round))
                .rotationEffect(.degrees(-90))
            Image(systemName: icon).qhIcon(16, weight: .semibold).foregroundStyle(qh.colors.primary)
        }
        .frame(width: 44, height: 44)
        .accessibilityHidden(true)
    }
}

/// "Khatm: today pages 121-140 · ~25 min", the bar of the whole plan, "Read" and "Mark as read".
struct KhatmCard: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    let info: KhatmDayInfo
    let readPage: Int?
    let onOpen: () -> Void
    let onNewTarget: () -> Void
    let onRead: (Int) -> Void
    let onMarkRead: () -> Void

    var body: some View {
        let c = copy.khatm
        let headline = info.headline(c)
        let progress = info.progress(c)
        QhCard(padding: QhSpacing.x3, onTap: onOpen) {
            VStack(alignment: .leading, spacing: QhSpacing.x3) {
                HStack(alignment: .top, spacing: QhSpacing.x3) {
                    KhatmRing(fraction: info.fraction)
                    VStack(alignment: .leading, spacing: 0) {
                        Text(headline).qhText({ $0.title2 }).fixedSize(horizontal: false, vertical: true)
                        Text(progress).qhText({ $0.callout }, color: { $0.inkSecondary }).qhTabular()
                            .fixedSize(horizontal: false, vertical: true)
                        if !info.complete {
                            let left = max(0, Int(info.state.plan.totalPages) - Int(KhatmMath.shared.pagesRead(state: info.state)))
                            Text(copy.language.pick(ru: "Осталось \(left) стр.", en: "\(left) pages left", tg: "\(left) саҳ. монд",
                                                    uz: "\(left) bet qoldi", tr: "\(left) sayfa kaldı"))
                                .qhText({ $0.callout }, color: { $0.inkSecondary }).qhTabular()
                        }
                    }
                    Spacer(minLength: 0)
                }
                QhLinearProgress(progress: info.fraction)
                switch onEnum(of: info.status) {
                case let .overdue(over):
                    HStack(spacing: QhSpacing.x2) {
                        QhButton(c.readButton, variant: .tonal, size: .m, icon: "book", fullWidth: true) { onRead(Int(over.nextPage)) }
                        QhButton(c.newTarget, variant: .tonal, size: .m, icon: "pencil", fullWidth: true, action: onNewTarget)
                    }
                case let .pending(pending):
                    // The person read on to the end of today's portion in the pages: ask softly, never decide.
                    if KhatmMath.shared.portionReachedBy(state: info.state, today: Int32(info.today), readPage: readPage.map { KotlinInt(int: Int32($0)) }) {
                        HStack(spacing: QhSpacing.x3) {
                            Text(c.reachedPrompt).qhText({ $0.callout })
                            QhButton(c.reachedConfirm, variant: .tonal, size: .s, icon: "checkmark", action: onMarkRead)
                        }
                    }
                    HStack(spacing: QhSpacing.x2) {
                        QhButton(c.readButton, variant: .tonal, size: .m, icon: "book", fullWidth: true) { onRead(Int(pending.portion.firstPage)) }
                        QhButton(c.markReadButton, variant: .tonal, size: .m, icon: "checkmark", fullWidth: true, action: onMarkRead)
                    }
                default: EmptyView()
                }
            }
        }
        .accessibilityElement(children: .contain)
    }
}
