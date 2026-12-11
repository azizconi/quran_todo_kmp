import ComposeApp
import SwiftUI

/// Step 5 (phase 4): «Ваш экран готов». A read-only preview of the Today the goals give (the rings at zero and the first cards) or of the
/// Quran tab with its strip while Today is off, the tab bar, the «Показывать вкладку «Сегодня»» switch and a caption. The one button of the
/// first action lives in the footer of `OnboardingView`.
struct ScreenReadyStep: View {
    @Environment(\.showcase) private var sc
    let model: OnboardingModel
    let ui: OnboardingUi
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize
    @Environment(\.onboardingBottomInset) private var inset

    private var spring: Animation { reduced ? .easeInOut(duration: QhMotion.short) : QhMotion.snappy }

    var body: some View {
        let c = copy.onboarding
        // The Today subtitle points at the mini screen, which is hidden at accessibility sizes: the bar-only subtitle then.
        let subtitle = ui.todayVisible ? (typeSize.isAccessibilitySize ? c.screenSubtitleNoPreview : c.screenSubtitle) : c.screenSubtitleQuran
        let toggle = AdaptiveToggleRow(title: c.screenTodayToggle, isOn: Track.bind(Binding(get: { ui.todayVisible }, set: setVisible), "onboarding_screen_today_toggle"))
            .environment(\.qh, QhTheme.resolve(dark: sc.dark, palette: qh.palette, chrome: true))
            .padding(.horizontal, QhSpacing.card)
            .onboardingCard(radius: 20)
        let footer = Text(c.screenFooter).font(.custom("Manrope-Medium", size: 13, relativeTo: .footnote)).foregroundStyle(sc.fg.opacity(0.65))
            .multilineTextAlignment(.center)
        Group {
            if typeSize.isAccessibilitySize {
                StepColumn(title: c.screenTitle, subtitle: subtitle) {
                    TabBarPreview(tabs: ui.preview.tabs)
                        .environment(\.qh, onboardingPhoneTheme(qh))
                        .padding(QhSpacing.x2)
                        .background(Color(argb: 0xFFF6F4EC), in: RoundedRectangle(cornerRadius: 20, style: .continuous))
                    toggle
                    footer
                }
            } else {
                // The words and the switch on top; the mini screen stands in the big iPhone under them, past the button.
                VStack(spacing: 0) {
                    ShowcaseWords(title: c.screenTitle, line: subtitle)
                        .padding(.horizontal, QhSpacing.x2).padding(.bottom, QhSpacing.x3)
                    toggle.padding(.bottom, QhSpacing.x2)
                    footer.padding(.bottom, QhSpacing.x3)
                    GeometryReader { geo in
                        ShowcasePhone {
                            ScreenPreviewPanel(preview: ui.preview, todayVisible: ui.todayVisible, lessonMinutes: Int(ui.minutes), phone: true)
                                .environment(\.qh, onboardingPhoneTheme(qh))
                        }
                        .frame(width: min(346, geo.size.width - 8), height: geo.size.height + 60)
                        .frame(maxWidth: .infinity, alignment: .top)
                    }
                    .clipped()
                }
                .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x3)
            }
        }
        .qhAnimation(spring, value: ui.todayVisible)
    }

    private func setVisible(_ value: Bool) {
        QhHaptics.shared.perform(.tick)
        withQhAnimation(spring) { model.vm.setTodayVisible(value: value) }
    }
}

/// The screen in a small frame (216x363, radius 26, drawn at phone size and scaled by 0.55): the title, the rings at zero, the green
/// «Continue» card, the lesson and the glass tab bar; with Today off, the Quran tab with its lesson row. A picture: nothing in it is
/// clickable. Shared by the last step of the first run and the welcome after an update.
struct ScreenPreviewPanel: View {
    let preview: ScreenPreviewUi
    let todayVisible: Bool
    /// The title of the first card when it differs from the card's name (the welcome: «Начать с Аль-Фатихи» without a reading place).
    var firstCardTitle: String? = nil
    /// The minutes of the first lesson, the value of the lesson row (0: none).
    var lessonMinutes = 0
    /// On the screen of the big iPhone: no frame of its own, drawn at phone width and scaled to the width it is given; its bottom bar
    /// stands above the button area.
    var phone = false
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.onboardingBottomInset) private var inset

    var body: some View {
        if phone { onPhone } else { framed }
    }

    private var onPhone: some View {
        GeometryReader { geo in
            let scale = geo.size.width / 390
            // The visible part of the phone ends at the button area; the bar goes up to it.
            let visible = max(geo.size.height - inset - 60, 200)
            miniContent
                .frame(width: 390, height: visible / scale, alignment: .topLeading)
                .scaleEffect(scale, anchor: .topLeading)
                .frame(width: geo.size.width, height: visible, alignment: .topLeading)
                .id(todayVisible)
                .transition(.opacity)
        }
        .background(qh.colors.bg)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.onboarding.screenTitle)
    }

    private var framed: some View {
        let frame = MockCard.shape
        return ZStack(alignment: .topLeading) {
            miniContent
                .frame(width: 390, height: 660, alignment: .topLeading)
                .scaleEffect(0.55, anchor: .topLeading)
                .id(todayVisible)
                .transition(.opacity)
        }
        .frame(width: 216, height: 363, alignment: .topLeading)
        .background(qh.colors.bg)
        .clipShape(frame)
        .overlay(frame.strokeBorder(qh.colors.hairline, lineWidth: 1))
        .shadow(color: Color.black.opacity(0.12), radius: 16, y: 8)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.onboarding.screenTitle)
    }

    private var miniContent: some View {
        let cardTitle = firstCardTitle ?? copy.today.cardTitle(card: .continue)
        return ZStack(alignment: .bottom) {
            VStack(alignment: .leading, spacing: 12) {
                if todayVisible {
                    Text(copy.today.title).qhText({ $0.display }).padding(.leading, 8).padding(.bottom, 8)
                    if !preview.rings.isEmpty {
                        GoalStripView(strip: GoalStripUi(rings: preview.rings, allDone: false, welcomeBack: false),
                                      allDoneCelebrated: true, onCelebrated: { Track.tap("onboarding_celebrated");}, onTap: { Track.tap("onboarding_tap");})
                    }
                    MockSurface(color: qh.colors.primary, padding: EdgeInsets(top: 16, leading: 20, bottom: 16, trailing: 20)) {
                        Text(cardTitle).font(.system(size: 20, weight: .semibold)).foregroundStyle(qh.colors.onPrimary)
                        Text(copy.today.continueFresh).font(.system(size: 15)).foregroundStyle(qh.colors.onPrimary.opacity(0.9))
                    }
                    MockSurface {
                        Text(copy.today.lessonCardTitle).qhText({ $0.label }, color: { $0.gold })
                        if lessonMinutes > 0 {
                            Text(copy.today.minutesShort(minutes: Int32(lessonMinutes))).qhText({ $0.callout }, color: { $0.inkSecondary })
                        }
                    }
                } else {
                    Text(copy.tabs.tabQuran).qhText({ $0.display }).padding(.leading, 8).padding(.bottom, 8)
                    ForEach(Array(preview.quranStrip.enumerated()), id: \.offset) { _, row in
                        if case .lesson(let lesson) = onEnum(of: row) {
                            MockSurface {
                                Text(lesson.done ? copy.today.quranStripLessonDone : copy.today.quranStripLesson(minutes: lesson.minutes))
                                    .qhText({ $0.title2 })
                            }
                        }
                    }
                }
            }
            .padding(.horizontal, 16).padding(.top, phone ? 18 : 60)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            glassBar
                .padding(.horizontal, 22).padding(.bottom, 26)
        }
        // The picture does not follow Dynamic Type: it is a scaled screen.
        .environment(\.dynamicTypeSize, .large)
    }

    /// The tab bar of the mini screen: a glass capsule, the first tab picked out.
    private var glassBar: some View {
        let order = Array(preview.tabs.order())
        return HStack(spacing: 0) {
            ForEach(Array(order.enumerated()), id: \.offset) { index, tab in
                Text(name(tab)).font(.system(size: 10, weight: .semibold))
                    .foregroundStyle(index == 0 ? qh.colors.primary : qh.colors.inkSecondary)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(index == 0 ? qh.colors.primary.opacity(0.12) : Color.clear, in: RoundedRectangle(cornerRadius: 24, style: .continuous))
                    .padding(4)
            }
        }
        .frame(height: 62)
        .background(.regularMaterial, in: Capsule())
        .overlay(Capsule().strokeBorder(qh.colors.hairline, lineWidth: 0.5))
    }

    private func name(_ tab: TabId) -> String {
        switch tab {
        case .today: return copy.tabs.tabToday
        case .quran: return copy.tabs.tabQuran
        case .settings: return copy.tabs.tabSettings
        }
    }
}
