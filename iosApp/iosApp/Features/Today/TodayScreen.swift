import ComposeApp
import SwiftUI

/// The root of the Today tab (phase 2): the large title, the date line, the goal strip, the cards in the person's order,
/// the season card, with an edit mode (wiggle, "-", reorder, "+ Add a card", the switch of the tab). The shell wraps it
/// in its own `NavigationStack`; every navigation goes through `TodayActions`.
struct TodayScreen: View {
    let actions: TodayActions
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize
    @Environment(\.qhLayout) private var layout
    @LazyModel private var model = TodayModel()
    /// The one `HomeModel` of the app (created by `MainTabs`).
    @Environment(HomeModel.self) private var home
    @LazyModel private var season = SeasonCardModel()
    @LazyModel private var banner = BannerModel()
    /// The surah names in the app language, for the lines of the plan.
    @State private var names: [String] = []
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
        Group {
            // Wide windows lay the cards out in columns; the edit mode (reorder, wiggle) stays the list.
            if layout.isWide && ui.loaded && !ui.empty && !ui.editing { wideBody(ui).background(qh.colors.bg.ignoresSafeArea()) } else { list(ui).qhListBackground() }
        }
        .onChange(of: goalMetToday, initial: true) { _, met in
            if met && !ayahNotifOffer {
                ayahNotifOffer = IosAyahNotif.shared.shouldOffer(justFinished: true, onboardingDone: true, lessonReminderAskedToday: false)
            }
        }
        .task(id: BannerModel.bindKey(copy.language)) { banner.bind(copy.language) }
        .task(id: copy.language) {
            if let list = try? await IosUi.shared.seasonNames.list(language: copy.language) { names = list }
        }
        // The mockup draws its own header: the date row with "Edit" (and "+" in the edit mode), then the large title.
        .toolbar(.hidden, for: .navigationBar)
        .sheet(isPresented: $goalsOpen) { GoalsSheet(model: model, actions: actions) { goalsOpen = false } }
        .sheet(isPresented: $addOpen) { AddCardSheet(model: model, actions: actions) { addOpen = false } }
        .qhSheet(isPresented: $listenOpen, detents: [.large]) { ListenOldSheet(onDismiss: { Track.tap("today_dismiss"); listenOpen = false }) }
        .alert(copy.pause.resumeTitle, isPresented: $confirmResume) {
            Button(copy.pause.resumeConfirm) { Track.tap("today_resume_confirm"); home.resumePlan() }
            Button(copy.pause.cancel, role: .cancel) { Track.tap("today_cancel");}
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
        .onAppear { QhHaptics.shared.prepare(); model.vm.setLanguage(next: copy.language) }
        // The ayah of the day and "Browse the meanings" read the translation of the current language, not a cached one.
        .onChange(of: copy.language) { _, language in model.vm.setLanguage(next: language) }
        .onDisappear {
            undo = nil
            if model.ui.value.editing { model.vm.finishEditing() }
        }
    }

    // MARK: List

    /// The cards the plan, the hero and the fixed place of the ayah replace outside the edit mode.
    private static let replacedCards: Set<TodayCardId> = [.lesson, .continue, .review, .dayAyah]

    private var stepText: DayStepText { DayStepText(copy: copy, names: names) }

    private func list(_ ui: TodayUi_) -> some View {
        let cards = Array(ui.cards)
        let editing = ui.editing
        let others = cards.filter { !Self.replacedCards.contains($0) }
        return List {
            if !ui.loaded {
                Skeleton(shape: qh.shapes.lgShape).frame(height: 120).row()
            } else {
                header(ui).row(top: QhSpacing.x2, bottom: QhSpacing.x2)
                if editing {
                    if !ui.strip.rings.isEmpty {
                        EditCollapsedRow(title: copy.today.stripRowTitle, subtitle: copy.today.stripRowHint, icon: "circle.dashed", tile: .soft)
                            .padding(.leading, 6).padding(.top, 6)
                            .row(bottom: QhSpacing.x3)
                            .moveDisabled(true)
                    }
                    if ui.empty { emptyState.row(bottom: QhSpacing.x3) }
                    ForEach(Array(cards.enumerated()), id: \.element) { index, card in
                        cardRow(card, index: index, ui: ui)
                            .padding(.leading, 6).padding(.top, 6)
                            .row(top: 0, bottom: QhSpacing.x2)
                            .transition(.move(edge: .trailing).combined(with: .opacity))
                    }
                    .onMove { source, destination in Track.gesture("drag", "today_reorder"); move(source, destination) }
                    editRows(ui)
                } else {
                    heroBlock(ui).row(bottom: QhSpacing.x4)
                    if ui.plan.allDone, cards.contains(.dayAyah) { ayahBlock(ui, cards).row(bottom: QhSpacing.x3) }
                    planBlock(ui).row(bottom: QhSpacing.x3)
                    weekBlock(ui).row(bottom: QhSpacing.x3)
                    if !ui.plan.allDone, cards.contains(.dayAyah) { ayahBlock(ui, cards).row(bottom: QhSpacing.x3) }
                    if ui.empty { emptyState.row(bottom: QhSpacing.x3) }
                    // «Khatm» and «My plan» side by side stand as a pair of half-width cards (the mockup).
                    ForEach(pairedGroups(others), id: \.[0]) { group in
                        Group {
                            if group.count == 2 {
                                HStack(alignment: .top, spacing: QhSpacing.x3) {
                                    ForEach(group, id: \.self) { card in
                                        cardRow(card, index: cards.firstIndex(of: card) ?? 0, ui: ui).frame(maxWidth: .infinity, maxHeight: .infinity)
                                    }
                                }
                                .fixedSize(horizontal: false, vertical: true)
                            } else {
                                cardRow(group[0], index: cards.firstIndex(of: group[0]) ?? 0, ui: ui)
                            }
                        }
                        .row(top: 0, bottom: QhSpacing.x3)
                        .moveDisabled(true)
                        .transition(.move(edge: .trailing).combined(with: .opacity))
                    }
                    if ayahNotifOffer {
                        QhCard { AyahNotifOfferCard { withQhAnimation(QhMotion.snappy) { ayahNotifOffer = false } } }
                            .row(bottom: QhSpacing.x3)
                            .transition(.opacity)
                    }
                    BannerCarousel(model: banner, place: "today", onOpen: actions.openLink, height: Self.bannerHeight).row(bottom: QhSpacing.x3)
                }
            }
        }
        .listStyle(.plain)
        .environment(\.defaultMinListRowHeight, 1)
        .environment(\.editMode, .constant(editing ? .active : .inactive))
        .qhAnimation(QhMotion.snappy, value: cards)
        .qhAnimation(QhMotion.snappy, value: editing)
        .qhAnimation(QhMotion.snappy, value: ui.plan.allDone)
    }

    private static let bannerHeight: CGFloat = 116

    // MARK: The day

    private func heroBlock(_ ui: TodayUi_) -> some View {
        TodayHero(plan: ui.plan, text: stepText, continueItem: home.ui.value.continueItem, onStep: openStep, onContinue: continueReading)
    }

    @ViewBuilder private func planBlock(_ ui: TodayUi_) -> some View {
        let hasSeason = season.ui.value.card != nil
        if !ui.plan.steps.isEmpty || hasSeason {
            DayPlanCard(plan: ui.plan, text: stepText, hasSeason: hasSeason, onStep: openStep, onGoals: { openGoals() }) {
                seasonCard(asRow: true)
            }
        }
    }

    @ViewBuilder private func weekBlock(_ ui: TodayUi_) -> some View {
        if !ui.plan.week.days.isEmpty { WeekCard(week: ui.plan.week) }
    }

    @ViewBuilder private func ayahBlock(_ ui: TodayUi_, _ cards: [TodayCardId]) -> some View {
        cardRow(.dayAyah, index: cards.firstIndex(of: .dayAyah) ?? 0, ui: ui)
    }

    /// The action of a step: the lesson, the reader at the last place, the meanings, or the plan to make.
    private func openStep(_ step: DayStepUi) {
        switch step.kind {
        case .theNew, .review: actions.openLesson(reduced ? nil : QhZoomID.lesson)
        case .read: continueReading()
        case .meaning: actions.openFeed(0, 0)
        case .makePlan: actions.openPlan()
        }
    }

    private func continueReading() {
        if let item = home.ui.value.continueItem { actions.openReader(item, reduced ? nil : QhZoomID.continueReading) }
    }

    // MARK: Wide windows

    /// The small cards that stand two by two on a wide window.
    private static let smallCards: Set<TodayCardId> = [.khatm, .plan, .progress, .notes, .mySurahs]

    /// Landscape: the day (header, «Сейчас», the plan) on the left; the week, the ayah, the other cards and the banners on the right.
    /// Portrait: one column at the adaptive width. In both, the small cards go in pairs.
    private func wideBody(_ ui: TodayUi_) -> some View {
        let cards = Array(ui.cards)
        let landscape = layout == .landscape
        let others = cards.filter { !Self.replacedCards.contains($0) }
        let showAyah = cards.contains(.dayAyah)
        let ayahFirst = ui.plan.allDone && showAyah
        return ScrollView {
            Group {
                if landscape {
                    HStack(alignment: .top, spacing: QhSpacing.x6) {
                        VStack(spacing: QhSpacing.x3) {
                            header(ui)
                            heroBlock(ui)
                            if ayahFirst { ayahBlock(ui, cards) }
                            planBlock(ui)
                        }
                        .fixedSize(horizontal: false, vertical: true)
                        .frame(maxWidth: .infinity)
                        VStack(spacing: QhSpacing.x3) {
                            weekBlock(ui)
                            if showAyah && !ayahFirst { ayahBlock(ui, cards) }
                            wideGroups(others, all: cards, ui: ui)
                            wideBottom
                        }
                        .fixedSize(horizontal: false, vertical: true)
                        .frame(width: 460)
                    }
                    .frame(maxWidth: 1180)
                } else {
                    VStack(spacing: QhSpacing.x3) {
                        header(ui)
                        heroBlock(ui)
                        if ayahFirst { ayahBlock(ui, cards) }
                        planBlock(ui)
                        weekBlock(ui)
                        if showAyah && !ayahFirst { ayahBlock(ui, cards) }
                        wideGroups(others, all: cards, ui: ui)
                        wideBottom
                    }
                    .frame(maxWidth: QhAdaptive.content)
                }
            }
            .frame(maxWidth: .infinity)
            .padding(.horizontal, QhSpacing.screen)
            .padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x6)
        }
        // `qhNavigationStyle` caps lists at 640 pt with content margins; the wide body sets its own columns, so no margins here
        // (else the landscape columns shared 640 pt and the lesson card broke letter by letter).
        .contentMargins(.horizontal, 0, for: .scrollContent)
        .scrollContentBackground(.hidden)
        .safeAreaInset(edge: .bottom, spacing: 0) {
            if let undo {
                UndoBar(message: copy.today.cardRemoved(title: copy.today.cardTitle(card: undo.card)), actionTitle: copy.today.undo) { restore(undo) }
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
    }

    @ViewBuilder private var wideBottom: some View {
        if ayahNotifOffer {
            QhCard { AyahNotifOfferCard { withQhAnimation(QhMotion.snappy) { ayahNotifOffer = false } } }
        }
        BannerCarousel(model: banner, place: "today", onOpen: actions.openLink, height: Self.bannerHeight)
    }

    @ViewBuilder private func wideGroups(_ cards: [TodayCardId], all: [TodayCardId], ui: TodayUi_) -> some View {
        ForEach(wideGroupsOf(cards), id: \.[0]) { group in
            if group.count == 2 {
                HStack(alignment: .top, spacing: QhSpacing.x3) {
                    ForEach(group, id: \.self) { card in
                        cardRow(card, index: all.firstIndex(of: card) ?? 0, ui: ui).frame(maxWidth: .infinity, maxHeight: .infinity)
                    }
                }
                .fixedSize(horizontal: false, vertical: true)
            } else {
                cardRow(group[0], index: all.firstIndex(of: group[0]) ?? 0, ui: ui)
            }
        }
    }

    /// Neighbouring small cards form pairs; the rest stand alone.
    private func wideGroupsOf(_ cards: [TodayCardId]) -> [[TodayCardId]] {
        var result: [[TodayCardId]] = []
        var i = 0
        while i < cards.count {
            if i + 1 < cards.count, Self.smallCards.contains(cards[i]), Self.smallCards.contains(cards[i + 1]) {
                result.append([cards[i], cards[i + 1]])
                i += 2
            } else {
                result.append([cards[i]])
                i += 1
            }
        }
        return result
    }

    private func header(_ ui: TodayUi_) -> some View {
        // From AX1 the date and the menu stand one under the other so neither is cut: the date wraps.
        let stacked = typeSize.isAccessibilitySize
        let layout = stacked
            ? AnyLayout(VStackLayout(alignment: .leading, spacing: QhSpacing.x1))
            : AnyLayout(HStackLayout(alignment: .center, spacing: QhSpacing.x2))
        return VStack(alignment: .leading, spacing: 0) {
            layout {
                if ui.editing {
                    Button { Track.tap("today_add_open"); addOpen = true } label: {
                        Image(systemName: "plus").font(.system(size: 18, weight: .semibold)).foregroundStyle(qh.colors.ink)
                            .frame(width: 44, height: 44)
                            .background(.thinMaterial, in: Circle())
                            .overlay(Circle().strokeBorder(qh.colors.hairline, lineWidth: 0.5))
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(copy.today.addCard)
                } else if let date = ui.date {
                    // From AX1 the date is short: the weekday and the day of the month, without the name of the month.
                    Text(typeSize.isAccessibilitySize ? "\(copy.today.weekdayName(weekday: date.weekday)) · \(date.hijri.day)"
                         : copy.today.dateLine(weekday: date.weekday, hijri: date.hijri))
                        .qhText({ $0.callout }, color: { $0.inkSecondary })
                        .lineLimit(typeSize.isAccessibilitySize ? nil : 1)
                        .minimumScaleFactor(typeSize.isAccessibilitySize ? 1 : 0.85)
                        .fixedSize(horizontal: false, vertical: true)
                }
                if !stacked { Spacer(minLength: QhSpacing.x2) }
                if ui.editing {
                    Button { Track.tap("today_toggle_editing"); toggleEditing(ui) } label: {
                        Text(copy.today.done)
                            .font(.system(size: 17, weight: .bold))
                            .foregroundStyle(qh.colors.primary)
                            .frame(minHeight: 44)
                            .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                } else if ui.loaded {
                    moreMenu(ui)
                }
            }
            .frame(minHeight: 44)
            HStack(alignment: .center, spacing: QhSpacing.x2) {
                Text(copy.today.title).qhText({ $0.display })
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .fixedSize(horizontal: false, vertical: true)
                    .accessibilityAddTraits(.isHeader)
                if !typeSize.isAccessibilitySize { HorizonArch(phase: ui.horizon) }
            }
        }
    }

    /// The round «⋯» of the header: «Изменить экран» and «Мои цели».
    private func moreMenu(_ ui: TodayUi_) -> some View {
        Menu {
            if !ui.empty {
                Button { Track.tap("today_more_edit"); startEditing() } label: { Label(copy.today.moreEdit, systemImage: "pencil") }
            }
            Button { Track.tap("today_more_goals"); openGoals() } label: { Label(copy.today.moreGoals, systemImage: "target") }
        } label: {
            Image(systemName: "ellipsis").font(.system(size: 17, weight: .semibold)).foregroundStyle(qh.colors.ink)
                .frame(width: 40, height: 40)
                .background(qh.colors.surface, in: Circle())
                .overlay(Circle().strokeBorder(qh.colors.hairline, lineWidth: 1))
                .frame(minWidth: 44, minHeight: 44)
                .contentShape(Rectangle())
        }
        .accessibilityLabel(copy.today.moreDescription)
    }

    /// Adjacent «Khatm» and «My plan» stand together as one pair; every other card is a group of one.
    private func pairedGroups(_ cards: [TodayCardId]) -> [[TodayCardId]] {
        var result: [[TodayCardId]] = []
        var i = 0
        while i < cards.count {
            let a = cards[i]
            if i + 1 < cards.count, (a == .khatm && cards[i + 1] == .plan) || (a == .plan && cards[i + 1] == .khatm) {
                result.append([a, cards[i + 1]])
                i += 2
            } else {
                result.append([a])
                i += 1
            }
        }
        return result
    }

    /// The caption of a collapsed row of the edit mode: the place, the lesson line or the hint of the card.
    private func editCaption(_ card: TodayCardId, _ ui: TodayUi_) -> String {
        switch card {
        case .continue:
            if let item = home.ui.value.continueItem { return item.isFresh ? item.name : "\(item.name) · \(item.surah):\(item.ayah)" }
        case .lesson:
            if let lesson = home.ui.value.lesson, LessonRowCard.fits(lesson),
               let line = lesson.lines.first(where: { $0.kind == .theNew }) ?? lesson.lines.first {
                return copy.today.lessonLine(place: copy.today.lessonPlace(surahName: line.surahName, start: line.startAyah, end: line.endAyah),
                                             minutes: lesson.minutes)
            }
        case .meaningFeed:
            return copy.today.meaningToday(count: ui.goals.ayahs)
        default: break
        }
        return copy.today.cardHint(card: card)
    }

    // MARK: Cards

    private func cardRow(_ card: TodayCardId, index: Int, ui: TodayUi_) -> some View {
        let title = copy.today.cardTitle(card: card)
        let editing = ui.editing
        return TodayEditChrome(editing: editing, index: index, removeLabel: copy.today.removeCardDescription(title: title),
                               title: title, subtitle: editCaption(card, ui), icon: TodayCardStyle.icon(card),
                               tile: card == .continue ? .solid : (card == .khatm ? .gold : .soft),
                               onRemove: { Track.tap("today_remove"); remove(card, place: TodayPlace.edit) }) {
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

    /// The card of the season; `asRow`: the last row of the plan of the day.
    @ViewBuilder private func seasonCard(asRow: Bool) -> some View {
        let open: () -> Void = {
            if let card = season.ui.value.card { actions.openSeason(card) }
        }
        SeasonHomeCard(onOpenRamadan: { Track.tap("today_open_ramadan"); open() }, onOpenNights: { Track.tap("today_open_nights"); open() }, onOpenSummary: { Track.tap("today_open_summary"); open() }, onOpenLesson: { Track.tap("today_open_lesson"); open() }, onOpenReader: { _, _ in Track.tap("today_open_reader"); open() }, asPlanRow: asRow)
    }

    // MARK: Edit mode

    @ViewBuilder private func editRows(_ ui: TodayUi_) -> some View {
        QhButton(copy.today.addCard, variant: .tonal, size: .l, fullWidth: true, haptic: .tick) { Track.tap("today_add_card"); addOpen = true }
            .moveDisabled(true)
            .qhTransition(.scale(scale: 0.92).combined(with: .opacity))
            .row(top: QhSpacing.x2, bottom: QhSpacing.x3)
        Toggle(isOn: Track.bind(Binding(
            get: { ui.tabs.todayVisible },
            set: { setTabVisible($0, place: TodayPlace.edit) },
        ), "today_binding")) {
            Text(copy.today.showTabToggle).qhText({ $0.body })
        }
        .tint(qh.colors.primary)
        .padding(.horizontal, QhSpacing.card)
        .frame(minHeight: 52)
        .background(qh.colors.surface, in: MockCard.shape)
        .moveDisabled(true)
        .qhTransition(.scale(scale: 0.92).combined(with: .opacity))
        .row(bottom: QhSpacing.x2)
        Text(copy.today.showTabCaption).qhText({ $0.label }, color: { $0.inkTertiary }).fontWeight(.regular)
            .padding(.horizontal, QhSpacing.card)
            .frame(maxWidth: .infinity, alignment: .leading)
            .moveDisabled(true)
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
            QhStateView(screen: .today, kind: .empty, onAction: { Track.tap("today_add_open_2"); addOpen = true })
            Button { Track.tap("today_set_tab_visible"); setTabVisible(false, place: TodayPlace.empty) } label: { Text(copy.today.emptyHide).frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch) }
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
                    Button { Track.tap("today_on_edit"); onEdit() } label: { Label(c.editScreen, systemImage: "pencil") }
                    Menu {
                        Button { Track.tap("today_on_up"); onUp() } label: { Label(c.moveUp, systemImage: "arrow.up") }.disabled(first)
                        Button { Track.tap("today_on_down"); onDown() } label: { Label(c.moveDown, systemImage: "arrow.down") }.disabled(last)
                        Button { Track.tap("today_on_first"); onFirst() } label: { Label(c.moveFirst, systemImage: "arrow.up.to.line") }.disabled(first)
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
