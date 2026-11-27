import ComposeApp
import SwiftUI

/// The "Lesson" tab (UX26-D): a system large title over an inset-grouped `List`. The first section is the day (`LessonCardView`: the three
/// blocks with ranges and minutes, ONE main button); then «My plan» (always there), «Test» when it is ready, the khatm card, the season
/// card with the entries of Ramadan, and «How the lesson works». No gear (Settings is a tab), no long press, no custom header.
struct LessonTabView: View {
    let home: HomeModel
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @State private var listenOpen = false
    @State private var confirmResume = false
    @State private var introOpen = false
    @State private var season = SeasonCardModel()

    var body: some View {
        let ui = home.ui.value
        List {
            switch ui.phase {
            case .error:
                Section {
                    QhEmptyState(title: copy.home.loadErrorTitle, message: copy.home.loadErrorBody, actionLabel: copy.home.retry) { home.retry() }
                        .frame(minHeight: 360)
                        .listRowBackground(Color.clear)
                }
            default:
                if let card = ui.lesson {
                    Section {
                        LessonCardView(card: card, home: home, listenOpen: $listenOpen, confirmResume: $confirmResume)
                    }
                    Section {
                        PlanRowView(row: ui.planRow) { router.push(.plan) }
                        if ui.quizReady {
                            QuizRowView { router.push(.quiz) }
                        }
                    }
                    Section {
                        KhatmHomeCards(onOpenKhatm: { router.push(.khatm(pickTarget: false)) },
                                       onOpenKhatmPicker: { router.push(.khatm(pickTarget: true)) },
                                       onOpenMushaf: { router.push(.mushaf(page: $0, ayahKey: nil)) })
                            .cardRow()
                        SeasonHomeCard(onOpenRamadan: { router.push(.ramadan) },
                                       onOpenNights: { router.push(.ramadanNights) },
                                       onOpenSummary: { router.push(.ramadanSummary) },
                                       onOpenLesson: { router.openLesson() },
                                       onOpenReader: { router.openReader($0, ayah: $1, origin: "season") })
                            .cardRow()
                        if let entry = seasonEntry() {
                            SeasonEntryRow(entry: entry) {
                                switch entry {
                                case .hub: router.push(.ramadan)
                                case .summary: router.push(.ramadanSummary)
                                }
                            }
                        }
                    }
                    Section {
                        LessonLinkRow(icon: "questionmark.circle", title: copy.lessonCard.howItWorks, subtitle: nil) { introOpen = true }
                    }
                } else {
                    Section {
                        Skeleton(shape: qh.shapes.lgShape).frame(height: 196).listRowBackground(Color.clear)
                    }
                }
            }
        }
        .listStyle(.insetGrouped)
        .scrollContentBackground(.hidden)
        .background(qh.colors.bg.ignoresSafeArea())
        .environment(\.defaultMinListRowHeight, 1)
        .navigationTitle(copy.tabs.tabLesson)
        .navigationBarTitleDisplayMode(.large)
        .miniPlayerInset(home)
        .qhSheet(isPresented: $listenOpen, detents: [.large]) { ListenOldSheet(onDismiss: { listenOpen = false }) }
        .alert(copy.pause.resumeTitle, isPresented: $confirmResume) {
            Button(copy.pause.resumeConfirm) { home.resumePlan() }
            Button(copy.pause.cancel, role: .cancel) {}
        } message: {
            Text(copy.pause.resumeBody)
        }
        .sheet(isPresented: $introOpen) {
            let f = copy.lessonFeaturesCopy
            FeatureIntroSheet(icon: "graduationcap", title: f.title(id: .lesson), oneLine: f.oneLine(id: .lesson), steps: f.steps(id: .lesson),
                              startLabel: f.gotIt) { introOpen = false }
        }
    }

    // MARK: The windows of Ramadan

    /// The row of the season that the card of the day may not show (it is dismissible): the hub in Ramadan, «Ramadan in N days» in
    /// Shaaban, «Ramadan in review» for the month of Shawwal that follows the Eid. The entries are placed here; their screens are the
    /// package that builds the off-season states.
    private func seasonEntry() -> SeasonEntry? {
        let shown = season.ui.value.card?.kind
        let seasons = IosUi.shared.seasonCalendar.seasonsOn(epochDay: Int32(LessonToday.epochDay), localTime: nil)
        for item in seasons {
            if let ramadan = item as? SeasonRamadan, shown != .ramadan, shown != .lastTen {
                return .hub(SeasonCard(kind: .ramadan, number: ramadan.day, action: .openRamadan, surah: 0, ayah: 0, days: 0))
            }
            if let shaaban = item as? SeasonShaaban, shown != .ramadanSoon {
                return .hub(SeasonCard(kind: .ramadanSoon, number: shaaban.daysToRamadan, action: .openRamadan, surah: 0, ayah: 0, days: 0))
            }
            if item is SeasonShawwal { return .summary }
        }
        return nil
    }
}

private enum SeasonEntry {
    case hub(SeasonCard)
    case summary
}

private struct SeasonEntryRow: View {
    @Environment(Copy.self) private var copy
    let entry: SeasonEntry
    let action: () -> Void

    var body: some View {
        switch entry {
        case let .hub(card):
            LessonLinkRow(icon: "moon", title: copy.season.cardTitle(card: card), subtitle: copy.season.cardBody(card: card), action: action)
        case .summary:
            LessonLinkRow(icon: "chart.bar", title: copy.season.summaryRow, subtitle: copy.season.summaryRowBody, action: action)
        }
    }
}

private extension View {
    /// A row that is a card of its own (it draws its own background): no inset, no row background.
    func cardRow() -> some View {
        listRowInsets(EdgeInsets()).listRowBackground(Color.clear).listRowSeparator(.hidden)
    }
}

/// A row of the list that opens something: an icon, a title, an optional line under it and the system chevron. At least 48 high; at
/// accessibility sizes the text simply wraps.
struct LessonLinkRow: View {
    @Environment(\.qh) private var qh
    let icon: String
    let title: String
    let subtitle: String?
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: QhSpacing.x3) {
                Image(systemName: icon).qhIcon(20, weight: .semibold, relativeTo: .title3).foregroundStyle(qh.colors.primary)
                    .frame(width: 28).accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 0) {
                    Text(title).qhText({ $0.title2 }).multilineTextAlignment(.leading)
                    if let subtitle, !subtitle.isEmpty {
                        Text(subtitle).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.leading)
                    }
                }
                Spacer(minLength: QhSpacing.x2)
                Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold, relativeTo: .footnote)
                    .foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
            }
            .padding(.vertical, QhSpacing.x2)
            .frame(minHeight: QhSpacing.minTouch)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(subtitle.map { "\(title). \($0)" } ?? title)
        .accessibilityAddTraits(.isButton)
    }
}

/// «My plan»: always there. With a plan that runs it says «Juz Amma · covered 10 of 564 · finish ~2 March»; otherwise it is the way in.
struct PlanRowView: View {
    @Environment(Copy.self) private var copy
    let row: PlanRowUi?
    let onTap: () -> Void

    var body: some View {
        let text: String? = row.map { row in
            let finish = row.finishEpochDay.map { copy.plan.dateLabel(epochDay: Int32(truncating: $0), today: row.today) }
            return copy.tabs.planRow(name: copy.progress.scopeName(scope: row.scope), covered: row.covered, total: row.total, finish: finish)
        }
        LessonLinkRow(icon: "flag", title: copy.home.myPlan, subtitle: text, action: onTap)
    }
}

/// «Test · 5 questions on what you know»: under the plan, available while the plan is paused too.
struct QuizRowView: View {
    @Environment(Copy.self) private var copy
    let onTap: () -> Void

    var body: some View {
        LessonLinkRow(icon: "checklist", title: copy.quiz.title, subtitle: copy.quiz.entrySubtitle(questions: 5), action: onTap)
    }
}
