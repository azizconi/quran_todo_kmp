import ComposeApp
import SwiftUI

/// Step 5 (phase 4): «Ваш экран готов». A read-only preview of the Today the goals give (the rings at zero and the first cards) or of the
/// Quran tab with its strip while Today is off, the tab bar, the «Показывать вкладку «Сегодня»» switch and a caption. The one button of the
/// first action lives in the footer of `OnboardingView`.
struct ScreenReadyStep: View {
    let model: OnboardingModel
    let ui: OnboardingUi
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize

    private var spring: Animation { reduced ? .easeInOut(duration: QhMotion.short) : QhMotion.snappy }

    var body: some View {
        let c = copy.onboarding
        // The Today subtitle points at the mini screen, which is hidden at accessibility sizes: the bar-only subtitle then.
        let subtitle = ui.todayVisible ? (typeSize.isAccessibilitySize ? c.screenSubtitleNoPreview : c.screenSubtitle) : c.screenSubtitleQuran
        StepColumn(title: c.screenTitle, subtitle: subtitle) {
            if !typeSize.isAccessibilitySize {
                miniScreen
            }
            TabBarPreview(tabs: ui.preview.tabs)
            AdaptiveToggleRow(title: c.screenTodayToggle, isOn: Binding(get: { ui.todayVisible }, set: setVisible))
            .padding(.horizontal, QhSpacing.card)
            .background(qh.colors.surface, in: qh.shapes.lgShape)
            Text(c.screenFooter).qhText({ $0.callout }, color: { $0.inkSecondary })
        }
        .qhAnimation(spring, value: ui.todayVisible)
    }

    private func setVisible(_ value: Bool) {
        QhHaptics.shared.perform(.tick)
        withQhAnimation(spring) { model.vm.setTodayVisible(value: value) }
    }

    // MARK: The small screen

    @ViewBuilder private var miniScreen: some View {
        ScreenPreviewPanel(preview: ui.preview, todayVisible: ui.todayVisible)
    }
}

/// The little Today the goals give (the rings at zero and the first cards) or, with Today off, the Quran tab with its strip. Read only.
/// Shared by the last step of the first run and the welcome after an update.
struct ScreenPreviewPanel: View {
    let preview: ScreenPreviewUi
    let todayVisible: Bool
    /// The title of the first card when it differs from the card's name (the welcome: «Начать с Аль-Фатихи» without a reading place).
    var firstCardTitle: String? = nil
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            if todayVisible {
                GoalStripView(strip: GoalStripUi(rings: preview.rings, allDone: false, welcomeBack: false),
                              allDoneCelebrated: true, onCelebrated: {}, onTap: {})
                    .allowsHitTesting(false)
                    .accessibilityRemoveTraits(.isButton)
                ForEach(Array(preview.cards), id: \.self) { card in
                    cardRow(TodayCardStyle.icon(card), (card.key == "continue" ? firstCardTitle : nil) ?? copy.today.cardTitle(card: card))
                }
            } else {
                Text(copy.tabs.tabQuran).qhText({ $0.title2 }).accessibilityAddTraits(.isHeader)
                ForEach(Array(preview.quranStrip.enumerated()), id: \.offset) { _, row in
                    if case .lesson(let lesson) = onEnum(of: row) {
                        cardRow("graduationcap", lesson.done ? copy.today.quranStripLessonDone : copy.today.quranStripLesson(minutes: lesson.minutes))
                    }
                }
                // The first thing on the Quran tab of a new reader (nothing is read yet).
                cardRow("book", copy.home.startWithFatiha)
            }
        }
        .id(todayVisible)
        .transition(.opacity)
        .accessibilityElement(children: .contain)
    }

    private func cardRow(_ icon: String, _ title: String) -> some View {
        HStack(spacing: QhSpacing.x3) {
            Image(systemName: icon).qhIcon(18, weight: .semibold, relativeTo: .body)
                .foregroundStyle(qh.colors.primary).frame(width: 28).accessibilityHidden(true)
            Text(title).qhText({ $0.body }).frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(QhSpacing.card)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(qh.colors.surface, in: qh.shapes.mdShape)
        .accessibilityElement(children: .combine)
    }
}
