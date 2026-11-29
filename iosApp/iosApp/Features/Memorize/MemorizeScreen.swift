import ComposeApp
import SwiftUI

/// «Заучивание» (phase 2, `Route.memorize`): the lesson world as a pushed screen over the home tab. A system large title over an
/// inset-grouped `List`: the day (`LessonCardView`, no zoom source: the zoom belongs to the Today card), «Мой план», «Тест» when it is
/// ready, «Как устроен урок», and «Прогресс ›» that pushes the Progress screen. The reading plan and the season card live on Today.
/// Order of the mockup: the lesson, the goal card with its bar, then «Мой план», «Мои суры», «Повторение», «Трудные места», «Тест», «Прогресс».
struct MemorizeScreen: View {
    @Environment(HomeModel.self) private var home
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @State private var listenOpen = false
    @State private var confirmResume = false
    @State private var introOpen = false

    var body: some View {
        let ui = home.ui.value
        List {
            switch ui.phase {
            case .error:
                Section {
                    QhStateView(screen: .general, kind: .error, onAction: { home.retry() })
                        .frame(minHeight: 360)
                        .listRowBackground(Color.clear)
                }
            default:
                if let card = ui.lesson {
                    Section {
                        if card.state == .noPlan && !card.quietInvite {
                            // No plan and nothing to repeat: the one invitation of the state catalogue (a drawing, one button).
                            QhStateView(screen: .memorize, kind: .empty, onAction: { router.push(.plan) })
                                .frame(minHeight: 320).listRowBackground(Color.clear)
                        } else {
                            LessonCardView(card: card, home: home, listenOpen: $listenOpen, confirmResume: $confirmResume)
                        }
                    }
                    if let row = ui.planRow {
                        Section { GoalCardView(row: row) }
                    }
                    // The list of the screen, in the order of the mockup. «Повторение» opens the sheet «Слушать старое».
                    Section {
                        PlanRowView(row: nil) { router.push(.plan) }
                        LessonLinkRow(icon: "books.vertical", title: copy.today.mySurahsTitle, subtitle: nil) { router.push(.mySurahs) }
                        LessonLinkRow(icon: "repeat", title: copy.today.cardTitle(card: .review), subtitle: copy.lessonCard.reviewRowHint) {
                            listenOpen = true
                        }
                        LessonLinkRow(icon: "exclamationmark.circle", title: copy.progress.hardTitle, subtitle: nil) { router.push(.hardDrill) }
                        if ui.quizReady {
                            QuizRowView { router.push(.quiz) }
                        }
                        LessonLinkRow(icon: "chart.bar", title: copy.progress.title, subtitle: nil) { router.push(.progress) }
                    }
                    // «Как устроен урок»: asked for, never shown by itself; the caption says the order of the lesson.
                    Section {
                        VStack(spacing: QhSpacing.x1) {
                            Button { introOpen = true } label: {
                                Text(copy.lessonCard.howItWorks).qhText({ $0.callout }, color: { $0.primary })
                                    .multilineTextAlignment(.center).frame(minHeight: QhSpacing.minTouch)
                            }
                            .buttonStyle(.plain)
                            Text(copy.lessonCard.howItWorksCaption).qhText({ $0.label }, color: { $0.inkTertiary })
                                .multilineTextAlignment(.center)
                        }
                        .frame(maxWidth: .infinity)
                        .listRowBackground(Color.clear)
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
        .navigationTitle(copy.today.memorizeTitle)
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
            AdaptiveIconRow {
                Image(systemName: icon).qhIcon(20, weight: .semibold, relativeTo: .title3).foregroundStyle(qh.colors.primary)
                    .frame(minWidth: 28, alignment: .leading).accessibilityHidden(true)
            } content: {
                VStack(alignment: .leading, spacing: 0) {
                    Text(title).qhText({ $0.title2 }).multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
                    if let subtitle, !subtitle.isEmpty {
                        Text(subtitle).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
            } trailing: {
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

/// «My plan»: always there. With a plan that runs it says «Juz Amma · covered 10 of 564»; otherwise it is the way in.
struct PlanRowView: View {
    @Environment(Copy.self) private var copy
    let row: PlanRowUi?
    let onTap: () -> Void

    var body: some View {
        let text: String? = row.map { row in
            // The end date of the plan lives in «My plan» (the pace card), not on the row.
            return copy.tabs.planRow(name: copy.progress.scopeName(scope: row.scope), covered: row.covered, total: row.total, finish: nil)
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

/// The goal of the plan under the lesson: its name, the bar of what is covered and «41 из 564 аятов» (the same numbers as «Мой план»).
struct GoalCardView: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    let row: PlanRowUi

    var body: some View {
        let name = copy.progress.scopeName(scope: row.scope)
        let share = HomeCopyKt.ayahShareLabel(covered: row.covered, total: row.total, language: copy.language)
        let fraction = row.total > 0 ? min(max(Double(row.covered) / Double(row.total), 0), 1) : 0
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            Text(name).qhText({ $0.title2 }).fixedSize(horizontal: false, vertical: true)
            QhLinearProgress(progress: fraction, height: 8, color: qh.colors.gold)
            Text(share).qhText({ $0.callout }, color: { $0.inkSecondary }).fixedSize(horizontal: false, vertical: true)
        }
        .padding(.vertical, QhSpacing.x2)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(name). \(share)")
    }
}
