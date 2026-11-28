import ComposeApp
import SwiftUI

/// The khatm card under the row "Check" of the Lesson tab (`KhatmCards.kt`): the card when there is a plan, and the quiet row "Khatm"
/// when there is none. Ramadan has its own entries on the Lesson tab (the season card and the row of the season).
struct KhatmHomeCards: View {
    @Environment(Copy.self) private var copy
    @Environment(AppEnvironment.self) private var env
    @Environment(\.qh) private var qh
    @State private var model = KhatmModel()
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
                              onMarkRead: { model.vm.markPortionRead() })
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

/// "Khatm" as one quiet row of text with the book icon: no card, at least 48pt tall.
private struct ReadingPlanEntry: View {
    @Environment(\.qh) private var qh
    let label: String
    let action: () -> Void

    var body: some View {
        HStack(spacing: QhSpacing.x2) {
            Image(systemName: "book").font(.system(size: 16, weight: .medium)).foregroundStyle(qh.colors.inkSecondary)
            Text(label).qhText({ $0.callout }, color: { $0.inkSecondary }).qhSingleLine()
            Spacer(minLength: 0)
            Image(systemName: "chevron.right").font(.system(size: 12, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary)
        }
        .padding(.horizontal, QhSpacing.x2)
        .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch)
        .pressable(scale: 0.99, shape: qh.shapes.mdShape, action: action)
        .accessibilityLabel(label)
        .accessibilityAddTraits(.isButton)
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
                    QhIconTile(icon: "book", tint: qh.colors.primary)
                    VStack(alignment: .leading, spacing: 0) {
                        Text(headline).qhText({ $0.title2 }).lineLimit(2).fixedSize(horizontal: false, vertical: true)
                        Text(progress).qhText({ $0.callout }, color: { $0.inkSecondary }).lineLimit(2).qhTabular()
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    Spacer(minLength: 0)
                }
                QhLinearProgress(progress: info.fraction)
                switch onEnum(of: info.status) {
                case let .overdue(over):
                    HStack(spacing: QhSpacing.x2) {
                        QhButton(c.readButton, size: .m, icon: "book", fullWidth: true) { onRead(Int(over.nextPage)) }
                        QhButton(c.newTarget, variant: .tonal, size: .m, icon: "pencil", fullWidth: true, action: onNewTarget)
                    }
                case let .pending(pending):
                    // The person read on to the end of today's portion in the pages: ask softly, never decide.
                    if KhatmMath.shared.portionReachedBy(state: info.state, today: Int32(info.today), readPage: readPage.map { KotlinInt(int: Int32($0)) }) {
                        HStack(spacing: QhSpacing.x3) {
                            Text(c.reachedPrompt).qhText({ $0.callout })
                            QhButton(c.reachedConfirm, size: .s, icon: "checkmark", action: onMarkRead)
                        }
                    }
                    HStack(spacing: QhSpacing.x2) {
                        QhButton(c.readButton, size: .m, icon: "book", fullWidth: true) { onRead(Int(pending.portion.firstPage)) }
                        QhButton(c.markReadButton, variant: .tonal, size: .m, icon: "checkmark", fullWidth: true, action: onMarkRead)
                    }
                default: EmptyView()
                }
            }
        }
        .accessibilityElement(children: .contain)
    }
}
