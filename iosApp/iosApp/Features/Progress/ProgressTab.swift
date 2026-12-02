import ComposeApp
import Observation
import SwiftUI

/// The Kotlin `ProgressViewModel` of the Progress tab with its state as an observable value.
@MainActor
@Observable
final class ProgressModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.progress() }
    let ui: FlowState<ProgressUi>
    var vm: ProgressViewModel { holder.vm }

    init() {
        ui = FlowState(holder.vm.ui)
        holder.vm.setLanguage(value: IosUi.shared.language.value)
    }
}

/// The Progress screen (UX26-H): a system large title over an inset grouped list. Sections, top to bottom: the ring with the
/// plan line and two small numbers, «Мой план», the week («N дней подряд» above a Swift Charts bar chart), «Трудные места» (the only entry
/// to the drill), the map (collapsed, with a Суры/Джузы switch), the report for the teacher, the weakest surah, and after Ramadan its
/// summary. No share icon in the bar and no «Подробно» row (the old analytics screen is gone; its old link opens this screen). With nothing
/// learned yet it invites to make a plan instead.
struct ProgressRoot: View {
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.scenePhase) private var scenePhase
    @LazyModel private var model = ProgressModel()
    @LazyModel private var ramadan = RamadanModel()
    #if DEBUG
    // DEBUG screenshots: `-qhDemoState report` opens the report sheet at once.
    @State private var reportOpen = DemoState.isOn(.report)
    #else
    @State private var reportOpen = false
    #endif

    var body: some View {
        let ui = model.ui.value
        let p = copy.progress
        Form {
            switch ui.phase {
            case .loading: loading
            case .empty: empty(ui)
            default: content(ui)
            }
        }
        .qhSettingsForm()
        .navigationTitle(p.title)
        .navigationBarTitleDisplayMode(.large)
        .onAppear { model.vm.onResume() }
        .onChange(of: scenePhase) { _, phase in if phase == .active { model.vm.onResume() } }
        .onChange(of: copy.language) { _, language in model.vm.setLanguage(value: language) }
        .qhSheet(isPresented: $reportOpen, detents: [.large]) {
            ReportSheet(model: model, today: Int(ui.today)) { reportOpen = false }
        }
    }

    @ViewBuilder private var loading: some View {
        Section {
            Skeleton(shape: qh.shapes.lgShape).frame(height: 220)
            Skeleton(shape: qh.shapes.lgShape).frame(height: 120)
        }.qhRows()
        .accessibilityHidden(true)
    }

    /// Nothing learned yet: the empty ring is the picture, with an invitation to make a plan (or to open the one that exists).
    @ViewBuilder private func empty(_ ui: ProgressUi) -> some View {
        let p = copy.progress
        let action = ui.plan.status == .noPlan ? p.emptyAction : nil as String?
        Section {
            // A drawing of the horizon above the invitation (the catalogue: PROGRESS, empty); a person without a plan is sent to make one.
            QhStateView(screen: .progress, kind: .empty, actionLabel: action, onAction: { Track.tap("progress_action");
                if ui.plan.status == .noPlan { router.push(.plan) } else { router.openLesson() }
            })
            .frame(maxWidth: .infinity)
            .padding(.vertical, QhSpacing.x4)
        }.qhRows()
    }

    @ViewBuilder
    private func content(_ ui: ProgressUi) -> some View {
        let p = copy.progress
        let afterRamadan = ramadan.ui.value.phase == .after && ramadan.ui.value.summaryReady
        // 1. The ring.
        SettingsSection(title: "") {
            RingHeroContent(hero: ui.hero, plan: ui.plan, today: ui.today)
            // 2. «Мой план ›»
            QhNavRow(title: copy.home.myPlan, icon: "calendar", iconTint: qh.colors.gold) { Track.tap("progress_my_plan"); router.push(.plan) }
        }
        // 3. The week.
        SettingsSection(title: p.activityTitle) {
            ActivitySectionRows(activity: ProgressBuilder.shared.week(activity: ui.activity), streakDays: Int(ui.tiles.streakDays))
        }
        // 4. The hard places: the only entry to the drill.
        Section {
            HardSpotsRows(spots: ui.hard,
                          onOpenAyah: { surah, ayah in Track.tap("progress_open_ayah"); router.openReader(surah, ayah: ayah, origin: "map") },
                          onTrain: { Track.tap("progress_train"); router.push(.hardDrill) })
        } header: {
            Text(p.hardTitle).textCase(nil)
        } footer: {
            Text(p.hardBody)
        }.qhRows()
        // 5. The map, collapsed.
        Section {
            QuranMapRows(cells: ui.cells, juz: ui.juz,
                         onOpenSurah: { Track.tap("progress_open_surah"); router.openReader($0, origin: "map") },
                         onOpenJuz: { juz in Track.tap("progress_open_juz");
                             router.openReader(Int(juz.startSurah), ayah: juz.startAyah > 1 ? Int(juz.startAyah) : nil, origin: "map")
                         })
        }.qhRows()
        // 6. The report for the teacher: the only report entry. 8. After Ramadan: its summary.
        SettingsSection(title: "") {
            QhNavRow(title: p.reportAction, description: p.reportRowBody, icon: "square.and.arrow.up", iconTint: qh.colors.primary) { Track.tap("progress_report_action"); reportOpen = true }
            if afterRamadan {
                QhNavRow(title: p.ramadanSummary, description: p.ramadanSummaryBody, icon: "moon", iconTint: qh.colors.gold) { Track.tap("progress_ramadan_summary");
                    router.push(.ramadanSummary)
                }
            }
        }
        // 7. The weakest surah, one line, when there is data.
        if let weak = ui.weakest {
            Section {
                Text(p.weakest(name: weak.name, percent: weak.percent)).qhText({ $0.callout }, color: { $0.inkSecondary })
            }.qhRows()
        }
    }
}
