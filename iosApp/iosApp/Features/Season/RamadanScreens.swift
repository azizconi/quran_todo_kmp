import ComposeApp
import SwiftUI

/// The Ramadan hub (`quranhifz://ramadan`): the day of the month, the juz of the day with "Listen" and "Read", the khatm of the month,
/// and the entries to the last ten nights and the khatm by prayers (Hifz+) and to the summary (free).
struct RamadanHubScreen: View {
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy
    @Environment(AppEnvironment.self) private var env
    @Environment(\.qh) private var qh
    @State private var model = RamadanModel()
    @State private var khatm = KhatmModel()
    @State private var showPaywall = false
    private var store: HifzPlusStore { HifzPlusStore.shared }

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
                            Text(c.hubTitle.uppercased()).qhText({ $0.overline }, color: { $0.primary })
                            Text(headline).qhText({ $0.title1 })
                            if ui.phase == .during {
                                Text(c.hubDaysLeft(days: ui.daysLeft)).qhText({ $0.callout }, color: { $0.inkSecondary })
                                Text(k.juzTitle(juz: ui.juz)).qhText({ $0.title2 }).padding(.top, QhSpacing.x2)
                                HStack(spacing: QhSpacing.x2) {
                                    QhButton(k.listenJuz, size: .m, icon: "headphones", fullWidth: true) { khatm.vm.listenJuz(juz: ui.juz) }
                                    QhButton(k.readJuz, variant: .tonal, size: .m, icon: "book", fullWidth: true) {
                                        router.push(.mushaf(page: Int(RamadanCalendar.shared.firstPageOfJuz(juz: ui.juz)), ayahKey: nil))
                                    }
                                }
                            }
                        }
                    }
                    if ui.phase == .during || ui.phase == .before {
                        khatmCard(ui, k, c)
                    }
                    if ui.phase == .during || ui.phase == .before {
                        // Manual marking is free; listening to the imam inside is Hifz+ (TarawihScreen gates it).
                        let t = VoiceCopy.of(copy.language)
                        entry(t.tarawihTitle, t.tarawihRowSubtitle, plus: false) { router.showTarawih = true }
                    }
                    if ui.phase != .outside {
                        entry(c.nightsRow, c.nightsRowBody, plus: true) { gated { router.push(.ramadanNights) } }
                        entry(c.prayersRow, c.prayersRowBody, plus: true) { gated { router.push(.khatmByPrayers) } }
                    }
                    if ui.summaryReady {
                        entry(c.summaryRow, c.summaryRowBody, plus: false) { router.push(.ramadanSummary) }
                    }
                } else {
                    Skeleton(shape: qh.shapes.lgShape).frame(height: 200)
                }
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.top, QhSpacing.x2)
            .padding(.bottom, QhSpacing.x8)
        }
        .background(qh.colors.bg)
        .navigationTitle(c.hubTitle)
        .navigationBarTitleDisplayMode(.large)
        .qhNavigationStyle()
        .task { khatm.bind(toaster: env.toaster, copy: copy) }
        .fullScreenCover(isPresented: $showPaywall) { PaywallView() }
    }

    private func gated(_ action: () -> Void) {
        if store.isPlus { action() } else { showPaywall = true }
    }

    @ViewBuilder
    private func khatmCard(_ ui: RamadanUi, _ k: KhatmCopy, _ c: SeasonUiCopy) -> some View {
        if let state = ui.khatm {
            QhCard(onTap: { router.push(.khatm(pickTarget: false)) }) {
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
                    QhButton(c.monthPlan, size: .m, fullWidth: true) { khatm.vm.createMonthPlan() }
                    Text(k.monthPlanHint).qhText({ $0.callout }, color: { $0.inkSecondary })
                }
            }
        }
    }

    private func entry(_ title: String, _ body: String, plus: Bool, action: @escaping () -> Void) -> some View {
        QhCard(onTap: action) {
            VStack(alignment: .leading, spacing: QhSpacing.x1) {
                HStack {
                    Text(title).qhText({ $0.title2 })
                    Spacer(minLength: QhSpacing.x2)
                    if plus && !store.isPlus {
                        Text(copy.season.plusBadge).qhText({ $0.overline }, color: { $0.primary })
                    }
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
    @State private var model = RamadanModel()

    var body: some View {
        let ui = model.ui.value
        let c = copy.season
        ScrollView {
            VStack(spacing: QhSpacing.x3) {
                SeasonPlusGate(about: c.nightsRowBody) {
                    if !ui.loaded {
                        Skeleton(shape: qh.shapes.lgShape).frame(height: 200)
                    } else if ui.nights.isEmpty {
                        Text(c.nightsEmpty).qhText({ $0.body }, color: { $0.inkSecondary })
                    } else {
                        ForEach(ui.nights, id: \.night) { night in
                            nightCard(night, c)
                        }
                    }
                }
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.top, QhSpacing.x2)
            .padding(.bottom, QhSpacing.x8)
        }
        .background(qh.colors.bg)
        .navigationTitle(c.nightsTitle)
        .navigationBarTitleDisplayMode(.large)
        .qhNavigationStyle()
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
                    Button { router.openReader(Int(item.surah), ayah: Int(item.startAyah), origin: "nights") } label: {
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
                         icon: "checkmark", fullWidth: true) { model.vm.toggleNight(night: night.night) }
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
    @State private var model = RamadanModel()
    @State private var khatm = KhatmModel()
    @State private var pickingCity = false

    var body: some View {
        let ui = model.ui.value
        let c = copy.season
        let k = copy.khatm
        ScrollView {
            VStack(alignment: .leading, spacing: QhSpacing.x3) {
                SeasonPlusGate(about: c.prayersRowBody) {
                    if ui.loaded {
                        QhCard {
                            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                                Text(c.cityTitle.uppercased()).qhText({ $0.overline }, color: { $0.inkSecondary })
                                QhButton(ui.city?.name(language: copy.language) ?? c.chooseCity, variant: .tonal, size: .m, fullWidth: true) {
                                    pickingCity = true
                                }
                                Text(c.cityHint).qhText({ $0.callout }, color: { $0.inkSecondary })
                            }
                        }
                        QhSectionHeader(c.prayersChoose)
                        HStack(spacing: QhSpacing.x2) {
                            ForEach(KhatmByPrayersPlanner.shared.FIVE_PRAYERS, id: \.self) { prayer in
                                let selected = ui.prayers.contains(prayer)
                                QhChip(label: c.prayerName(prayer: prayer), selected: selected) {
                                    var next = ui.prayers.filter { $0 != prayer }
                                    if !selected { next.append(prayer) }
                                    model.vm.setPrayers(prayers: next)
                                }
                            }
                        }
                        planBody(ui, c, k)
                    } else {
                        Skeleton(shape: qh.shapes.lgShape).frame(height: 200)
                    }
                }
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.top, QhSpacing.x2)
            .padding(.bottom, QhSpacing.x8)
        }
        .background(qh.colors.bg)
        .navigationTitle(c.prayersTitle)
        .navigationBarTitleDisplayMode(.large)
        .qhNavigationStyle()
        .task { khatm.bind(toaster: env.toaster, copy: copy) }
        .sheet(isPresented: $pickingCity) {
            NavigationStack {
                List(PrayerCities.shared.all, id: \.id) { city in
                    Button {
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
                .navigationTitle(c.cityTitle)
                .navigationBarTitleDisplayMode(.inline)
            }
            .presentationDetents([.medium, .large])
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
                QhCard(style: index == 0 ? .hero : .standard, onTap: { router.push(.mushaf(page: Int(slot.startPage), ayahKey: nil)) }) {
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
                            QhButton(c.slotDone, variant: .tonal, size: .m, icon: "checkmark", fullWidth: true) {
                                khatm.vm.markUpTo(page: slot.endPage)
                            }
                        }
                    }
                }
            }
            if ui.khatm == nil {
                Text(c.needKhatm).qhText({ $0.callout }, color: { $0.inkSecondary })
                QhButton(c.monthPlan, size: .m, fullWidth: true) { khatm.vm.createMonthPlan() }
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
    @State private var model = RamadanModel()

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
                        QhSwitchRow(title: c.captionToggle, isOn: Binding(
                            get: { ui.captionOn },
                            set: { model.vm.setSummaryCaption(value: $0) }))
                    }
                    ShareLink(item: c.shareText(summary: summary, caption: ui.captionOn)) {
                        Label(c.share, systemImage: "square.and.arrow.up")
                            .qhText({ $0.title2 }, color: { $0.onPrimary })
                            .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch)
                            .background(qh.colors.primary, in: qh.shapes.lgShape)
                    }
                } else {
                    Text(c.summaryEmpty).qhText({ $0.body }, color: { $0.inkSecondary })
                }
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.top, QhSpacing.x2)
            .padding(.bottom, QhSpacing.x8)
        }
        .background(qh.colors.bg)
        .navigationTitle(c.summaryTitle)
        .navigationBarTitleDisplayMode(.large)
        .qhNavigationStyle()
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
