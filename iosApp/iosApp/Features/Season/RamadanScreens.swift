import ComposeApp
import SwiftUI

/// The Ramadan hub (`quranhifz://ramadan`): the day of the month, the juz of the day with "Listen" and "Read", the khatm of the month,
/// and the entries to the last ten nights and the khatm by prayers (Hifz+) and to the summary (free).
struct RamadanHubScreen: View {
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy
    @Environment(AppEnvironment.self) private var env
    @Environment(\.qh) private var qh
    @LazyModel private var model = RamadanModel()
    @LazyModel private var khatm = KhatmModel()

    var body: some View {
        let ui = model.ui.value
        let c = copy.season
        let k = copy.khatm
        ScrollView {
            VStack(spacing: QhSpacing.section) {
                if ui.loaded {
                    let headline: String = {
                        switch ui.phase {
                        case .during: return c.hubDay(day: ui.day)
                        case .before: return c.hubBefore(days: ui.daysUntil)
                        case .after: return c.hubAfter
                        default: return c.hubOutside
                        }
                    }()
                    QhCard(style: .hero, padding: QhSpacing.cardLarge) {
                        VStack(alignment: .leading, spacing: QhSpacing.x2) {
                            Text(headline).qhText({ $0.title1 })
                            // Out of the month: what can be done now, and the first step.
                            switch ui.phase {
                            case .before: Text(c.hubPrepare).qhText({ $0.callout }, color: { $0.inkSecondary })
                            case .after: Text(c.hubEnded).qhText({ $0.callout }, color: { $0.inkSecondary })
                            case .outside:
                                Text(c.hubFar).qhText({ $0.callout }, color: { $0.inkSecondary })
                                if ui.khatm == nil {
                                    QhButton(c.startKhatm, size: .m, fullWidth: true) { Track.tap("season_start_khatm"); router.push(.khatm(pickTarget: false)) }
                                        .padding(.top, QhSpacing.x2)
                                }
                            default: EmptyView()
                            }
                            if ui.phase == .during {
                                Text(c.hubDaysLeft(days: ui.daysLeft)).qhText({ $0.callout }, color: { $0.inkSecondary })
                                Text(k.juzTitle(juz: ui.juz)).qhText({ $0.title2 }).padding(.top, QhSpacing.x2)
                                HStack(spacing: QhSpacing.x2) {
                                    QhButton(k.listenJuz, size: .m, icon: "headphones", fullWidth: true) { Track.tap("season_listen_juz"); khatm.vm.listenJuz(juz: ui.juz) }
                                    QhButton(k.readJuz, variant: .tonal, size: .m, icon: "book", fullWidth: true) { Track.tap("season_read_juz");
                                        router.push(.mushaf(page: Int(RamadanCalendar.shared.firstPageOfJuz(juz: ui.juz)), ayahKey: nil))
                                    }
                                }
                            }
                        }
                    }
                    if ui.phase == .during || ui.phase == .before {
                        khatmCard(ui, k, c)
                    }
                    if SeasonWindows.tarawihIsOpen() {
                        // All of Tarawih is free, listening to the imam included.
                        entry(c.tarawihTitle, c.tarawihRowSubtitle) { Track.tap("ramadan_tarawih"); router.showTarawih = true }
                    }
                    // The sections stay reachable all year: out of the month each opens with a clear state of its own.
                    entry(c.nightsRow, c.nightsRowBody) { router.push(.ramadanNights) }
                    entry(c.prayersRow, c.prayersRowBody) { router.push(.khatmByPrayers) }
                    if ui.summaryReady {
                        entry(c.summaryRow, c.summaryRowBody) { router.push(.ramadanSummary) }
                    }
                } else {
                    Skeleton(shape: qh.shapes.lgShape).frame(height: 200)
                }
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.top, QhSpacing.x2)
            .padding(.bottom, QhSpacing.x8)
        }
        .qhListColumn()
        .background(qh.colors.bg)
        .navigationTitle(c.hubTitle)
        .navigationBarTitleDisplayMode(.large)
        .qhNavigationStyle()
        .featureHowItWorks(.ramadan, icon: "moon")
        .task { khatm.bind(toaster: env.toaster, copy: copy) }
    }

    @ViewBuilder
    private func khatmCard(_ ui: RamadanUi, _ k: KhatmCopy, _ c: SeasonUiCopy) -> some View {
        if let state = ui.khatm {
            QhCard(onTap: { Track.tap("season_open_khatm"); router.push(.khatm(pickTarget: false)) }) {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    Text(k.title).qhText({ $0.title2 })
                    Text(k.progress(read: KhatmMath.shared.pagesRead(state: state), total: state.plan.totalPages))
                        .qhText({ $0.callout }, color: { $0.inkSecondary }).qhTabular()
                    QhLinearProgress(progress: Double(KhatmMath.shared.fraction(state: state)))
                }
            }
        } else {
            QhCard {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    Text(k.title).qhText({ $0.title2 })
                    QhButton(c.monthPlan, size: .m, fullWidth: true) { Track.tap("season_month_plan"); khatm.vm.createMonthPlan() }
                    Text(k.monthPlanHint).qhText({ $0.callout }, color: { $0.inkSecondary })
                }
            }
        }
    }

    private func entry(_ title: String, _ body: String, action: @escaping () -> Void) -> some View {
        QhCard(onTap: action) {
            VStack(alignment: .leading, spacing: QhSpacing.x1) {
                HStack {
                    Text(title).qhText({ $0.title2 })
                    Spacer(minLength: QhSpacing.x2)
                }
                Text(body).qhText({ $0.callout }, color: { $0.inkSecondary })
            }
        }
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
    }
}

/// The last ten nights (`quranhifz://ramadan/nights`, Hifz+): a reading and two prayers of the Quran for each night, opened in the reader.
struct RamadanNightsScreen: View {
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @LazyModel private var model = RamadanModel()

    var body: some View {
        let ui = model.ui.value
        let c = copy.season
        ScrollView {
            VStack(spacing: QhSpacing.x3) {
                if !ui.loaded {
                    Skeleton(shape: qh.shapes.lgShape).frame(height: 200)
                } else if ui.phase != .during || ui.nights.isEmpty {
                    // Out of Ramadan: how long to wait and what the screen will be.
                    OffSeasonCard(headline: c.offSeasonHeadline(phase: ui.phase, daysUntil: ui.daysUntil), message: c.nightsOff,
                                  prepare: ui.phase == .before ? c.hubPrepare : nil)
                } else {
                    SeasonPlusGate(about: c.nightsRowBody) {
                        ForEach(ui.nights, id: \.night) { night in
                            nightCard(night, c)
                        }
                    }
                }
            }
            .frame(maxWidth: .infinity)
            .padding(.horizontal, QhSpacing.screen)
            .padding(.top, QhSpacing.x2)
            .padding(.bottom, QhSpacing.x8)
        }
        .qhListColumn()
        .background(qh.colors.bg)
        .navigationTitle(c.nightsTitle)
        // The long title («Последние десять ночей») does not fit a large title on a phone: the inline one stays whole.
        .navigationBarTitleDisplayMode(.inline)
        .qhNavigationStyle()
        .featureHowItWorks(.tenNights, icon: "moon")
        .task(id: copy.language) { await model.loadNames(copy.language) }
    }

    private func nightCard(_ night: NightUi, _ c: SeasonUiCopy) -> some View {
        QhCard(style: night.tonight ? .hero : .standard) {
            VStack(alignment: .leading, spacing: QhSpacing.x1) {
                HStack {
                    Text(c.nightLabel(n: night.night)).qhText({ $0.title2 })
                    Spacer(minLength: QhSpacing.x2)
                    if night.tonight {
                        Text(c.tonight).qhText({ $0.overline }, color: { $0.primary })
                    } else if night.pack.isOdd {
                        Text(c.oddNight).qhText({ $0.overline }, color: { $0.gold })
                    }
                }
                ForEach(Array(night.pack.items.enumerated()), id: \.offset) { _, item in
                    Button { Track.tap("season_open_reader"); router.openReader(Int(item.surah), ayah: Int(item.startAyah), origin: "nights") } label: {
                        HStack(spacing: QhSpacing.x3) {
                            Text(item.kind == .read ? c.kindRead : c.kindDua)
                                .qhText({ $0.overline }, color: { $0.inkSecondary })
                                .frame(maxWidth: .infinity, alignment: .leading)
                            Text(rangeLabel(item)).qhText({ $0.body })
                                .frame(maxWidth: .infinity, alignment: .leading)
                        }
                        .frame(minHeight: QhSpacing.minTouch)
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                }
                QhButton(night.done ? c.markDoneUndo : c.markDone, variant: night.done ? .tonal : .text, size: .m,
                         icon: "checkmark", fullWidth: true) { Track.tap("season_toggle_night"); model.vm.toggleNight(night: night.night) }
                    .padding(.top, QhSpacing.x2)
            }
        }
    }

    private func rangeLabel(_ item: NightItem) -> String {
        let name = model.name(Int(item.surah))
        return item.startAyah >= item.endAyah ? "\(name) \(item.startAyah)" : "\(name) \(item.startAyah)–\(item.endAyah)"
    }
}

/// The khatm by prayers (`quranhifz://ramadan` > "Khatm by prayers", Hifz+): the pages after each prayer until the end of Ramadan.
struct KhatmByPrayersScreen: View {
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy
    @Environment(AppEnvironment.self) private var env
    @Environment(\.qh) private var qh
    @LazyModel private var model = RamadanModel()
    @LazyModel private var khatm = KhatmModel()
    @State private var pickingCity = false

    var body: some View {
        let ui = model.ui.value
        let c = copy.season
        let k = copy.khatm
        ScrollView {
            VStack(alignment: .leading, spacing: QhSpacing.x3) {
                if ui.loaded && ui.phase != .during {
                    // Out of Ramadan: how long to wait and what the screen will be; the city can be chosen ahead of time.
                    OffSeasonCard(headline: c.offSeasonHeadline(phase: ui.phase, daysUntil: ui.daysUntil), message: c.prayersOff,
                                  prepare: ui.phase == .before ? c.prayersPrepare : nil)
                }
                SeasonPlusGate(about: c.prayersRowBody) {
                    if ui.loaded {
                        QhCard {
                            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                                Text(c.cityTitle).qhText({ $0.label }, color: { $0.inkSecondary })
                                QhButton(ui.city?.name(language: copy.language) ?? c.chooseCity, variant: .tonal, size: .m, fullWidth: true) { Track.tap("season_picking_city");
                                    pickingCity = true
                                }
                                Text(c.cityHint).qhText({ $0.callout }, color: { $0.inkSecondary })
                            }
                        }
                        if ui.phase == .during {
                            QhSectionHeader(c.prayersChoose)
                            HStack(spacing: QhSpacing.x2) {
                                ForEach(KhatmByPrayersPlanner.shared.FIVE_PRAYERS, id: \.self) { prayer in
                                    let selected = ui.prayers.contains(prayer)
                                    QhChip(label: c.prayerName(prayer: prayer), selected: selected) { Track.tap("season_set_prayers");
                                        var next = ui.prayers.filter { $0 != prayer }
                                        if !selected { next.append(prayer) }
                                        model.vm.setPrayers(prayers: next)
                                    }
                                }
                            }
                            planBody(ui, c, k)
                        }
                    } else {
                        Skeleton(shape: qh.shapes.lgShape).frame(height: 200)
                    }
                }
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.top, QhSpacing.x2)
            .padding(.bottom, QhSpacing.x8)
        }
        .qhListColumn()
        .background(qh.colors.bg)
        .navigationTitle(c.prayersTitle)
        .navigationBarTitleDisplayMode(.large)
        .qhNavigationStyle()
        .featureHowItWorks(.khatmPrayers, icon: "clock")
        // The first screen depends on the prayer times and a city, so the intro opens by itself the first time.
        .task { khatm.bind(toaster: env.toaster, copy: copy) }
        .sheet(isPresented: $pickingCity) {
            NavigationStack {
                List(PrayerCities.shared.all, id: \.id) { city in
                    Button { Track.tap("season_set_city");
                        model.vm.setCity(id: city.id)
                        pickingCity = false
                    } label: {
                        HStack {
                            Text(city.name(language: copy.language)).foregroundStyle(qh.colors.ink)
                            Spacer()
                            if city.id == model.ui.value.city?.id { Image(systemName: "checkmark").foregroundStyle(qh.colors.primary) }
                        }
                    }
                }
                .qhListBackground()
                .navigationTitle(c.cityTitle)
                .navigationBarTitleDisplayMode(.inline)
            }
            .presentationDetents([.medium, .large])
            .trackDismiss()
        }
    }

    @ViewBuilder
    private func planBody(_ ui: RamadanUi, _ c: SeasonUiCopy, _ k: KhatmCopy) -> some View {
        if ui.city == nil {
            Text(c.pickCityFirst).qhText({ $0.body }, color: { $0.inkSecondary })
        } else if let plan = ui.prayersPlan {
            QhCard(style: .hero) {
                VStack(alignment: .leading, spacing: QhSpacing.x1) {
                    Text(c.pagesLeft(pages: plan.pagesLeft, days: plan.daysLeft)).qhText({ $0.title2 })
                    Text(c.perPrayer(pages: plan.pagesPerSlot)).qhText({ $0.callout }, color: { $0.inkSecondary })
                }
            }
            QhSectionHeader(plan.isTomorrow ? c.tomorrowTitle : c.todayTitle)
            ForEach(Array(plan.slots.enumerated()), id: \.offset) { index, slot in
                QhCard(style: index == 0 ? .hero : .standard, onTap: { Track.tap("season_open_mushaf"); router.push(.mushaf(page: Int(slot.startPage), ayahKey: nil)) }) {
                    VStack(alignment: .leading, spacing: QhSpacing.x2) {
                        HStack {
                            VStack(alignment: .leading, spacing: 0) {
                                Text(c.prayerName(prayer: slot.prayer)).qhText({ $0.title2 })
                                Text(seasonClock(Int(slot.minuteOfDay))).qhText({ $0.callout }, color: { $0.inkSecondary }).qhTabular()
                            }
                            Spacer(minLength: QhSpacing.x2)
                            Text(k.pages(first: slot.startPage, last: slot.endPage)).qhText({ $0.body })
                        }
                        if index == 0 && ui.khatm != nil {
                            QhButton(c.slotDone, variant: .tonal, size: .m, icon: "checkmark", fullWidth: true) { Track.tap("season_slot_done");
                                khatm.vm.markUpTo(page: slot.endPage)
                            }
                        }
                    }
                }
            }
            if ui.khatm == nil {
                Text(c.needKhatm).qhText({ $0.callout }, color: { $0.inkSecondary })
                QhButton(c.monthPlan, size: .m, fullWidth: true) { Track.tap("season_month_plan_2"); khatm.vm.createMonthPlan() }
            }
        } else {
            Text(c.allRead).qhText({ $0.title2 })
        }
    }
}

/// "Ramadan in review" (free): what was read and learned in the month, and a text to share (with a small caption when asked).
struct RamadanSummaryScreen: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @LazyModel private var model = RamadanModel()

    var body: some View {
        let ui = model.ui.value
        let c = copy.season
        ScrollView {
            VStack(alignment: .leading, spacing: QhSpacing.x3) {
                if !ui.loaded {
                    Skeleton(shape: qh.shapes.lgShape).frame(height: 200)
                } else if let summary = ui.summary, !summary.isEmpty {
                    QhCard(style: .hero, padding: QhSpacing.cardLarge) {
                        VStack(alignment: .leading, spacing: QhSpacing.x2) {
                            if summary.khatmComplete { Text(c.khatmDone).qhText({ $0.title1 }, color: { $0.primary }) }
                            line(c.rowPages, Int(summary.pagesRead))
                            line(c.rowReadDays, Int(summary.readDays))
                            line(c.rowLessonDays, Int(summary.lessonDays))
                            line(c.rowAyahs, Int(summary.newAyahs))
                        }
                    }
                    QhCard(padding: 0) {
                        QhSwitchRow(title: c.captionToggle, isOn: Track.bind(Binding(
                            get: { ui.captionOn },
                            set: { model.vm.setSummaryCaption(value: $0) }), "season_caption_toggle"))
                    }
                    ShareLink(item: c.shareText(summary: summary, caption: ui.captionOn)) {
                        Label(c.share, systemImage: "square.and.arrow.up")
                            .qhText({ $0.title2 }, color: { $0.onPrimary })
                            .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch)
                            .background(qh.colors.primary, in: qh.shapes.lgShape)
                    }.trackTap("season_share")
                } else {
                    // Before the month there is nothing yet; in the month the review comes near its end; after it, no marks were made.
                    let line: String = {
                        switch ui.phase {
                        case .during: return c.summaryEmpty
                        case .after: return c.summaryNone
                        default: return c.summaryWait
                        }
                    }()
                    Text(line).qhText({ $0.body }, color: { $0.inkSecondary })
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal, QhSpacing.screen)
            .padding(.top, QhSpacing.x2)
            .padding(.bottom, QhSpacing.x8)
        }
        .qhListColumn()
        .background(qh.colors.bg)
        .navigationTitle(c.summaryTitle)
        .navigationBarTitleDisplayMode(.large)
        .qhNavigationStyle()
        .featureHowItWorks(.ramadanSummary, icon: "chart.bar")
        // The summary of Ramadan is a happy moment for the store's rate card (`ReviewRules` decides).
        .task(id: ui.summary != nil) { if ui.summary != nil { ReviewHook.moment(.ramadanSummary, after: 3) } }
    }

    @ViewBuilder
    private func line(_ label: String, _ value: Int) -> some View {
        if value > 0 {
            HStack {
                Text(label).qhText({ $0.body }, color: { $0.inkSecondary })
                Spacer(minLength: QhSpacing.x2)
                Text("\(value)").qhText({ $0.title2 }).qhTabular()
            }
        }
    }
}

/// "Ramadan in N days" (or that it is not the month), what the screen will be, and what can be prepared now.
private struct OffSeasonCard: View {
    let headline: String
    let message: String
    var prepare: String?

    var body: some View {
        QhCard(style: .hero, padding: QhSpacing.cardLarge) {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                Text(headline).qhText({ $0.title1 })
                Text(message).qhText({ $0.callout }, color: { $0.inkSecondary })
                if let prepare {
                    Text(prepare).qhText({ $0.callout }, color: { $0.inkSecondary })
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .accessibilityElement(children: .combine)
    }
}
