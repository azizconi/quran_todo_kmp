import ComposeApp
import Observation
import SwiftUI

/// The Kotlin `MySurahsViewModel` with its state flow as an observable value.
@MainActor
@Observable
final class MySurahsModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.mySurahs() }
    let ui: FlowState<MySurahsUi>
    var vm: MySurahsViewModel { holder.vm }

    init() {
        ui = FlowState(holder.vm.ui)
        holder.vm.setLanguage(next: IosUi.shared.language.value)
    }
}

/// «Мои суры» (phase 4, `Route.mySurahs`, `quranhifz://memorize/surahs`): a native list in two sections, «Учу» and «Выучено», each row a surah
/// with "12 of 40 ayahs". A tap opens the reader at the surah. Nothing is written here.
struct MySurahsScreen: View {
    @Environment(Router.self) private var router
    @Environment(HomeModel.self) private var home
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize
    @State private var model = MySurahsModel()

    var body: some View {
        let ui = model.ui.value
        Group {
            if !ui.loaded {
                ProgressView().frame(maxWidth: .infinity, maxHeight: .infinity)
            } else if ui.isEmpty {
                ContentUnavailableView {
                    Label(copy.today.mySurahsTitle, systemImage: TodayCardStyle.icon(.mySurahs))
                } description: {
                    Text(copy.today.mySurahsEmpty)
                } actions: {
                    Button(copy.today.makePlan) { router.push(.plan) }
                        .buttonStyle(.borderedProminent).tint(qh.colors.primary)
                }
            } else {
                List {
                    section(copy.today.mySurahsLearning, Array(ui.learning))
                    section(copy.today.mySurahsLearned, Array(ui.learned))
                }
                .listStyle(.insetGrouped)
                .scrollContentBackground(.hidden)
            }
        }
        .background(qh.colors.bg.ignoresSafeArea())
        .navigationTitle(copy.today.mySurahsTitle)
        .navigationBarTitleDisplayMode(.large)
        .miniPlayerInset(home)
        .onChange(of: copy.language) { _, language in model.vm.setLanguage(next: language) }
    }

    @ViewBuilder private func section(_ title: String, _ rows: [MySurahRow]) -> some View {
        if !rows.isEmpty {
            Section {
                ForEach(rows, id: \.surah) { row in
                    Button { router.openReader(Int(row.surah), origin: "my_surahs") } label: {
                        HStack(spacing: QhSpacing.x3) {
                            VStack(alignment: .leading, spacing: 2) {
                                Text("\(row.surah). \(row.name)").qhText({ $0.title2 }).multilineTextAlignment(.leading)
                                    .fixedSize(horizontal: false, vertical: true)
                                Text(copy.today.mySurahRow(covered: row.covered, total: row.total))
                                    .qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.leading)
                                    .fixedSize(horizontal: false, vertical: true)
                            }
                            Spacer(minLength: QhSpacing.x2)
                            if !typeSize.isAccessibilitySize {
                                Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold, relativeTo: .footnote)
                                    .foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
                            }
                        }
                        .frame(minHeight: QhSpacing.minTouch)
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityElement(children: .ignore)
                    .accessibilityLabel("\(row.name). \(copy.today.mySurahRow(covered: row.covered, total: row.total))")
                    .accessibilityAddTraits(.isButton)
                }
            } header: {
                Text(title)
            }
        }
    }
}
