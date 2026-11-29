import ComposeApp
import SwiftUI

/// The root of the Today tab (phase 2): the large title, the date line, the goal strip, the cards in the person's order,
/// the season card and the one-time tip, with an edit mode (wiggle, "-", reorder, "+ Add a card", the switch of the tab). The shell wraps it
/// in its own `NavigationStack`; every navigation goes through `TodayActions`.
struct TodayScreen: View {
    let actions: TodayActions
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize
    @LazyModel private var model = TodayModel()
    /// The one `HomeModel` of the app (created by `MainTabs`).
    @Environment(HomeModel.self) private var home
    @LazyModel private var season = SeasonCardModel()
    @State private var goalsOpen = false
    @State private var addOpen = false
    @State private var listenOpen = false
    @State private var confirmResume = false
    /// The card just removed, to bring it back from the bar «Карточка убрана · Отменить».
    @State private var undo: RemovedCard?
    /// The one offer of the ayah notifications (AYAH_NOTIFICATIONS_PLAN §4, §9.2): right after a goal of the day is met.
    @State private var ayahNotifOffer = false

    init(actions: TodayActions) {
        self.actions = actions
    }

    var body: some View {
        let ui = model.ui.value
        list(ui)
        .qhListBackground()
        .navigationTitle(copy.today.title)
        .navigationBarTitleDisplayMode(.large)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                if ui.loaded && !ui.empty {
                    Button(ui.editing ? copy.today.done : copy.today.editScreen) { toggleEditing(ui) }
                }
            }
        }
        .sheet(isPresented: $goalsOpen) { GoalsSheet(model: model, actions: actions) { goalsOpen = false } }
        .sheet(isPresented: $addOpen) { AddCardSheet(model: model, actions: actions) { addOpen = false } }
        .qhSheet(isPresented: $listenOpen, detents: [.large]) { ListenOldSheet(onDismiss: { listenOpen = false }) }
        .alert(copy.pause.resumeTitle, isPresented: $confirmResume) {
            Button(copy.pause.resumeConfirm) { home.resumePlan() }
            Button(copy.pause.cancel, role: .cancel) {}
        } message: {
            Text(copy.pause.resumeBody)
        }
        .onChange(of: ui.empty) { _, empty in
            if empty && model.ui.value.editing { model.vm.finishEditing() }
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            if let undo {
                UndoBar(message: copy.today.cardRemoved(title: copy.today.cardTitle(card: undo.card)), actionTitle: copy.today.undo) { restore(undo) }
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .onAppear { QhHaptics.shared.prepare() }
        .onDisappear {
            undo = nil
            if model.ui.value.editing { model.vm.finishEditing() }
        }
    }

    // MARK: List

    private func list(_ ui: TodayUi_) -> some View {
        let cards = Array(ui.cards)
        let editing = ui.editing
        return List {
            if !ui.loaded {
                Skeleton(shape: qh.shapes.lgShape).frame(height: 120).row()
            } else {
                header(ui).row(top: 0, bottom: QhSpacing.x2)
                if !ui.strip.rings.isEmpty {
                    GoalStripView(strip: ui.strip, allDoneCelebrated: ui.allDoneCelebrated,
                                  onCelebrated: { model.vm.markAllDoneCelebrated() }, onTap: { openGoals() })
                        .disabled(editing)
                        .row(bottom: QhSpacing.x3)
                } else {
                    Button { openGoals() } label: {
                        Text(copy.today.myGoalsTitle).qhText({ $0.title2 }, color: { $0.primary })
                            .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch, alignment: .leading)
                    }
                    .buttonStyle(.plain).row()
                }
                if ui.empty { emptyState.row(bottom: QhSpacing.x3) }
                ForEach(Array(cards.enumerated()), id: \.element) { index, card in
                    cardRow(card, index: index, ui: ui)
                        .row(top: editing ? QhSpacing.x3 : 0, bottom: QhSpacing.x3)
                        .moveDisabled(!editing)
                        .transition(.move(edge: .trailing).combined(with: .opacity))
                }
                .onMove { source, destination in move(source, destination) }
                if !editing {
                    if ayahNotifOffer {
                        QhCard { AyahNotifOfferCard { withQhAnimation(QhMotion.snappy) { ayahNotifOffer = false } } }
                            .row(bottom: QhSpacing.x3)
                            .transition(.opacity)
                    }
                    seasonCard.row(bottom: QhSpacing.x3)
                    if ui.tipVisible {
                        TodayTipRow(visible: ui.tipVisible) { model.vm.dismissTip() }.row(bottom: QhSpacing.x3)
                    }
                } else {
                    editRows(ui)
                }
            }
        }
        .listStyle(.plain)
        .environment(\.defaultMinListRowHeight, 1)
        .onChange(of: goalMetToday, initial: true) { _, met in
            if met && !ayahNotifOffer {
                ayahNotifOffer = IosAyahNotif.shared.shouldOffer(justFinished: true, onboardingDone: true, lessonReminderAskedToday: false)
            }
        }
        .environment(\.editMode, .constant(editing ? .active : .inactive))
        .qhAnimation(QhMotion.snappy, value: cards)
        .qhAnimation(QhMotion.snappy, value: editing)
    }

    private func header(_ ui: TodayUi_) -> some View {
        Group {
            if let date = ui.date {
                // From AX1 the date is short: the weekday and the day of the month, without the name of the month.
                Text(typeSize.isAccessibilitySize ? "\(copy.today.weekdayName(weekday: date.weekday)) · \(date.hijri.day)"
                     : copy.today.dateLine(weekday: date.weekday, hijri: date.hijri))
                    .qhText({ $0.callout }, color: { $0.inkSecondary })
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .fixedSize(horizontal: false, vertical: true)
                    .accessibilityAddTraits(.isHeader)
            }
        }
    }

    // MARK: Cards

    private func cardRow(_ card: TodayCardId, index: Int, ui: TodayUi_) -> some View {
        let title = copy.today.cardTitle(card: card)
        let editing = ui.editing
        return TodayEditChrome(editing: editing, index: index, removeLabel: copy.today.removeCardDescription(title: title),
                               onRemove: { remove(card, place: TodayPlace.edit) }) {
            TodayCardContent(card: card, ui: ui, home: home, actions: cardActions, listenOpen: $listenOpen, confirmResume: $confirmResume)
        }
        .modifier(CardMenu(editing: editing, title: title, first: index == 0, last: index == ui.cards.count - 1,
                           onEdit: { startEditing() }, onRemove: { remove(card, place: TodayPlace.menu) },
                           onUp: { move { model.vm.moveCardUp(id: card, source: TodayPlace.menu) } },
                           onDown: { move { model.vm.moveCardDown(id: card, source: TodayPlace.menu) } },
                           onFirst: { move { model.vm.moveCardFirst(id: card, source: TodayPlace.menu) } }))
    }

    /// The actions of the cards: the review card opens the sheet "Listen to the old" that this screen owns.
    private var cardActions: TodayActions {
        var a = actions
        a.openListenOld = { listenOpen = true }
        return a
    }

    private var goalMetToday: Bool {
        model.ui.value.strip.rings.contains { $0.satisfied && $0.current > 0 }
    }

    @ViewBuilder private var seasonCard: some View {
        let open: () -> Void = {
            if let card = season.ui.value.card { actions.openSeason(card) }
        }
        SeasonHomeCard(onOpenRamadan: open, onOpenNights: open, onOpenSummary: open, onOpenLesson: open, onOpenReader: { _, _ in open() })
    }

    // MARK: Edit mode

    @ViewBuilder private func editRows(_ ui: TodayUi_) -> some View {
        Button { addOpen = true } label: {
            Label(copy.today.addCard, systemImage: "plus")
                .qhText({ $0.title2 }, color: { $0.primary })
                .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch, alignment: .leading)
                .padding(.horizontal, QhSpacing.card)
                .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .moveDisabled(true)
        .qhTransition(.scale(scale: 0.92).combined(with: .opacity))
        .row(bottom: QhSpacing.x3)
        Toggle(isOn: Binding(
            get: { ui.tabs.todayVisible },
            set: { setTabVisible($0, place: TodayPlace.edit) },
        )) {
            Text(copy.today.showTabToggle).qhText({ $0.title2 })
        }
        .tint(qh.colors.primary)
        .padding(.horizontal, QhSpacing.card)
        .frame(minHeight: QhSpacing.minTouch)
        .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        .moveDisabled(true)
        .qhTransition(.scale(scale: 0.92).combined(with: .opacity))
        .row(bottom: QhSpacing.x3)
    }

    private func openGoals() {
        QhHaptics.shared.perform(.tick)
        goalsOpen = true
    }

    private func toggleEditing(_ ui: TodayUi_) {
        if !ui.editing { QhHaptics.shared.perform(.tick) }
        model.vm.toggleEditing()
    }

    private func startEditing() {
        QhHaptics.shared.perform(.tick)
        model.vm.startEditing()
    }

    /// The bar offers «Отменить» for ten seconds, or until the next action with VoiceOver; the one bar of the screen (movement no. 29).
    private func remove(_ card: TodayCardId, place: String) {
        QhHaptics.shared.perform(.tick)
        UndoTelemetry.deleted(.card, source: place)
        let cards = Array(model.ui.value.cards)
        let removed = RemovedCard(card: card, index: cards.firstIndex(of: card) ?? max(cards.count - 1, 0), count: cards.count, place: place)
        withQhAnimation(QhMotion.snappy) {
            model.vm.removeCard(id: card, source: place)
            undo = removed
        }
        AccessibilityNotification.Announcement(copy.today.cardRemoved(title: copy.today.cardTitle(card: card))).post()
        guard !UIAccessibility.isVoiceOverRunning else { return }
        Task { @MainActor in
            try? await Task.sleep(for: .seconds(10))
            if undo?.id == removed.id { withQhAnimation(QhMotion.snappy) { undo = nil } }
        }
    }

    /// Puts the card back where it was (shared `restoreCard`).
    private func restore(_ removed: RemovedCard) {
        QhHaptics.shared.perform(.tick)
        UndoTelemetry.restored(.card)
        withQhAnimation(QhMotion.snappy) {
            model.vm.restoreCard(card: removed.card, index: Int32(removed.index), source: removed.place)
            undo = nil
        }
    }

    /// A move from the menu (and VoiceOver): the step haptic (motion 8), the list animates.
    private func move(_ change: () -> Void) {
        QhHaptics.shared.perform(.step)
        withQhAnimation(QhMotion.snappy) { change() }
    }

    /// `onMove` gives the destination before the removal; the view model wants the final index.
    private func move(_ source: IndexSet, _ destination: Int) {
        guard let from = source.first else { return }
        let to = destination > from ? destination - 1 : destination
        // The drop of a dragged card (motion 8): one step haptic, as the card settles.
        QhHaptics.shared.perform(.step)
        model.vm.moveCard(from: Int32(from), to: Int32(to), source: TodayPlace.edit)
    }

    private func setTabVisible(_ visible: Bool, place: String) {
        QhHaptics.shared.perform(.tick)
        model.vm.setTodayTabVisible(visible: visible, source: place)
        actions.todayTabVisibleChanged(visible)
    }

    // MARK: Empty state

    private var emptyState: some View {
        VStack(spacing: QhSpacing.x3) {
            // A symbol, never a drawing, on an empty Today (decision 5): "Only reading is here. Add what you need".
            QhStateView(screen: .today, kind: .empty, onAction: { addOpen = true })
            Button { setTabVisible(false, place: TodayPlace.empty) } label: { Text(copy.today.emptyHide).frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch) }
                .buttonStyle(.bordered).tint(qh.colors.primary)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, QhSpacing.x4)
    }
}

// MARK: - Helpers

/// A card taken off the screen, with where it stood, for «Отменить».
struct RemovedCard: Equatable {
    let id = UUID()
    let card: TodayCardId
    let index: Int
    /// The number of cards before the removal.
    let count: Int
    let place: String
}

/// The long-press menu of a card with a preview (outside the edit mode) and the same actions for VoiceOver.
private struct CardMenu: ViewModifier {
    let editing: Bool
    let title: String
    let first: Bool
    let last: Bool
    let onEdit: () -> Void
    let onRemove: () -> Void
    let onUp: () -> Void
    let onDown: () -> Void
    let onFirst: () -> Void
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    func body(content: Content) -> some View {
        let c = copy.today
        Group {
            if editing {
                content
            } else {
                content.contextMenu {
                    Button { onEdit() } label: { Label(c.editScreen, systemImage: "pencil") }
                    Menu {
                        Button { onUp() } label: { Label(c.moveUp, systemImage: "arrow.up") }.disabled(first)
                        Button { onDown() } label: { Label(c.moveDown, systemImage: "arrow.down") }.disabled(last)
                        Button { onFirst() } label: { Label(c.moveFirst, systemImage: "arrow.up.to.line") }.disabled(first)
                    } label: { Label(c.move, systemImage: "arrow.up.arrow.down") }
                    Button(role: .destructive) { onRemove() } label: { Label(c.removeCard, systemImage: "minus.circle") }
                }
            }
        }
        .accessibilityAction(named: Text(c.editScreen), onEdit)
        .accessibilityAction(named: Text(c.removeCard), onRemove)
        .accessibilityAction(named: Text("\(c.move): \(c.moveUp)"), onUp)
        .accessibilityAction(named: Text("\(c.move): \(c.moveDown)"), onDown)
        .accessibilityAction(named: Text("\(c.move): \(c.moveFirst)"), onFirst)
    }
}

extension View {
    /// A row of the Today list that draws its own surface: screen-wide insets, no separator, no row background.
    func row(top: CGFloat = 0, bottom: CGFloat = 0) -> some View {
        listRowInsets(EdgeInsets(top: top, leading: QhSpacing.screen, bottom: bottom, trailing: QhSpacing.screen))
            .listRowBackground(Color.clear)
            .listRowSeparator(.hidden)
    }
}
