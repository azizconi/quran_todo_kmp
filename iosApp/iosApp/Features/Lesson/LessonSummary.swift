import ComposeApp
import SwiftUI

/// The end of the lesson (`LessonSummary.kt`, phase 6): the title («An-Nas 1-6 learned», or «Lesson done» when nothing new was learned), when
/// the passages come back, a thin gold line drawn over the three numbers (ayahs today, minutes, days in a row; motion 26: the line draws in
/// 0.8 s and the digits roll), then one primary «Read the meaning of these ayahs» (only when a new passage was learned), the quiet line about
/// the prayer and «Done». «Train the hard ones» and «Test» live in the «...» menu. The calm celebration plays only when the lesson was
/// closed in this visit. The reminder ask stays: this is the moment of need.
struct LessonSummaryView: View {
    let model: LessonModel
    let summary: LessonUiSummary
    @Environment(Copy.self) private var copy
    @Environment(Router.self) private var router
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize
    @State private var burst = 0
    @State private var celebrated = false
    @State private var quizReady = false
    @State private var finishedSurah: Int?
    @State private var shown = false
    @State private var line: CGFloat = 0
    @State private var rolled = false

    var body: some View {
        let extras = copy.summaryExtrasCopy
        let ui = summary.summary
        let title = ui?.learnedTitle ?? extras.lessonDone
        let meaning = ui?.meaningTarget
        let hardCount = Int(truncating: model.hardCount.value)
        let language = copy.language
        let done = summary.steps.reduce(0) { $0 + Int($1.done) }
        VStack(spacing: 0) {
            ScrollView {
                VStack(spacing: QhSpacing.x4) {
                    if hardCount > 0 || quizReady {
                        HStack {
                            Spacer(minLength: 0)
                            moreMenu(hardCount: hardCount, label: extras.moreActions)
                        }
                    }
                    ZStack {
                        CelebrationBurst(trigger: burst, radius: 150)
                        Text(title).qhText({ $0.headline }).multilineTextAlignment(.center)
                            .accessibilityAddTraits(.isHeader)
                    }
                    .scaleEffect(shown || reduced ? 1 : 0.94).opacity(shown || reduced ? 1 : 0)
                    if let next = ui?.nextReviewLine {
                        Text(next).qhText({ $0.body }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
                            .opacity(shown || reduced ? 1 : 0)
                    }
                    if let counts = ui?.countsLine {
                        Text(counts).qhText({ $0.title2 }, color: { $0.primary }).multilineTextAlignment(.center)
                            .opacity(shown || reduced ? 1 : 0)
                    }
                    if let surah = finishedSurah {
                        Text(extras.surahComplete(name: model.surahTitle(surah, language: language)))
                            .qhText({ $0.title1 }).multilineTextAlignment(.center).frame(maxWidth: .infinity)
                            .transition(.opacity.combined(with: .scale(scale: 0.96)))
                    }
                    if let ui {
                        VStack(spacing: QhSpacing.x4) {
                            GoldLine().trim(from: 0, to: line)
                                .stroke(qh.colors.gold, style: StrokeStyle(lineWidth: 2, lineCap: .round))
                                .frame(height: 2)
                                .accessibilityHidden(true)
                            numbers(ui: ui, extras: extras)
                        }
                        .padding(.top, QhSpacing.x2)
                    }
                    ReminderAskCard()
                }
                .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x6).padding(.bottom, QhSpacing.x3)
            }
            .qhListColumn()
            .scrollBounceBehavior(.basedOnSize)
            QhBottomBarLike {
                let doneFirst = ui?.doneIsPrimary ?? true
                if let meaning, !doneFirst {
                    QhButton(extras.readMeaning, fullWidth: true) { Track.tap("lesson_read_meaning"); openMeaning(meaning) }
                }
                if let salah = ui?.salahLine {
                    Text(salah).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
                        .frame(maxWidth: .infinity)
                }
                QhButton(extras.doneButton, variant: (meaning == nil || doneFirst) ? .primary : .tonal, fullWidth: true) { Track.tap("lesson_done_button"); router.closeLesson() }
                if let meaning, doneFirst {
                    QhButton(extras.readMeaning, variant: .tonal, fullWidth: true) { Track.tap("lesson_read_meaning_2"); openMeaning(meaning) }
                }
            }
        }
        .task {
            withAnimation(reduced ? nil : QhMotion.enter(QhMotion.long)) { shown = true }
            // Motion 26: the gold line draws over 0.8 s, then the digits roll up to their numbers.
            if reduced {
                line = 1
                rolled = true
            } else {
                withAnimation(.easeInOut(duration: 0.8)) { line = 1 }
                try? await Task.sleep(for: .milliseconds(600))
                withAnimation(QhMotion.gentle) { rolled = true }
            }
        }
        .task { for await ready in IosLessonBridge.shared.quizReady() { quizReady = ready.boolValue } }
        .task(id: done) {
            for await surah in IosLessonBridge.shared.finishedSurah(plan: summary.plan) {
                withQhAnimation(QhMotion.gentle) { finishedSurah = surah.map { Int(truncating: $0) } }
            }
        }
        .task(id: done) {
            // A small burst follows when the lesson was closed just now.
            try? await Task.sleep(for: .milliseconds(500))
            if summary.closedNow && !celebrated {
                celebrated = true
                burst += 1
            }
        }
    }

    // MARK: The three numbers

    @ViewBuilder
    private func numbers(ui: LessonSummaryUi, extras: SummaryExtrasCopy) -> some View {
        let ayahs = Int(ui.ayahsToday), minutes = Int(ui.minutesToday), days = Int(ui.streakDays)
        // «Learned: 3 · Repeated: 6» is its own line above when the shared summary has it; the big number is then not repeated.
        let items: [(Int, String)] = (ui.countsLine != nil ? [] : [(ayahs, extras.ayahsTodayLabel(n: Int32(ayahs)))]) + [
            (minutes, extras.minutesLabel(n: Int32(minutes))),
            (days, extras.streakLabel(n: Int32(days))),
        ]
        ViewThatFits(in: .horizontal) {
            HStack(alignment: .top, spacing: QhSpacing.x3) {
                ForEach(Array(items.enumerated()), id: \.offset) { _, item in stat(item.0, item.1) }
            }
            VStack(spacing: QhSpacing.x3) {
                ForEach(Array(items.enumerated()), id: \.offset) { _, item in stat(item.0, item.1) }
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(items.map { "\($0.0) \($0.1)" }.joined(separator: ", "))
    }

    private func stat(_ value: Int, _ label: String) -> some View {
        VStack(spacing: QhSpacing.x1) {
            Text("\(rolled ? value : 0)")
                .qhText({ $0.display }, color: { $0.primary })
                .qhTabular()
                .contentTransition(reduced ? .identity : .numericText(value: Double(rolled ? value : 0)))
            Text(label).qhText({ $0.label }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity)
    }

    // MARK: Actions

    private func moreMenu(hardCount: Int, label: String) -> some View {
        Menu {
            if hardCount > 0 {
                Button { Track.tap("lesson_open_hard_drill"); router.push(.hardDrill) } label: {
                    Label(copy.drillCopy.train(count: Int32(hardCount)), systemImage: "arrow.triangle.2.circlepath")
                }
            }
            if quizReady {
                Button { Track.tap("lesson_open_quiz"); router.push(.quiz) } label: {
                    Label(copy.quiz.lessonButton(questions: Int32(QuizBuilder.shared.DEFAULT_COUNT)), systemImage: "checklist")
                }
            }
        } label: {
            Image(systemName: "ellipsis.circle").qhIcon(22, weight: .regular)
                .foregroundStyle(qh.colors.primary)
                .frame(minWidth: QhSpacing.minTouch, minHeight: QhSpacing.minTouch)
                .contentShape(Rectangle())
        }
        .accessibilityLabel(label)
    }

    /// «Meaning of these ayahs»: «Листать» (the scroll screen with the translation) at the first new ayah, like Android. The lesson closes
    /// first and the cover opens once its dismissal has settled; the saved reader view is not touched.
    private func openMeaning(_ target: MeaningTarget) {
        QhHaptics.shared.perform(.tick)
        router.closeLesson()
        Task { @MainActor in
            try? await Task.sleep(for: .milliseconds(450))
            router.openScroll(surah: Int(target.surah), ayah: Int(target.ayah))
        }
    }
}

/// The straight line the summary draws in gold (a `Shape`, so `trim` can draw it).
private struct GoldLine: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        path.move(to: CGPoint(x: rect.minX, y: rect.midY))
        path.addLine(to: CGPoint(x: rect.maxX, y: rect.midY))
        return path
    }
}

/// The bottom of the summary: the buttons in a column, without the glass bar (there is nothing to scroll under them).
private struct QhBottomBarLike<Content: View>: View {
    @ViewBuilder let content: () -> Content

    var body: some View {
        VStack(spacing: QhSpacing.x2) { content() }
            .padding(.horizontal, QhSpacing.screen).padding(.bottom, QhSpacing.x3)
    }
}
