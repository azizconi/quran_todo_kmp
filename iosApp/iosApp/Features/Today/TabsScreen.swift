import ComposeApp
import SwiftUI

/// «Tabs» (mockup): the preview of the bar at the top («This is how it looks at the bottom»), one row per tab with a switch (the Quran is
/// always on, the Settings are always last), «First tab» with the caption, and «Reset». It is pushed from «My goals and screen».
struct TabsScreen: View {
    let model: TodayModel
    let actions: TodayActions

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        let ui = model.ui.value
        let tabs = ui.tabs
        let first: TabId = tabs.launchTab()
        // Today and the Quran can swap places; a hidden Today stays at the top of the list with its switch off.
        let rows: [TabId] = (tabs.todayVisible && !tabs.todayFirst) ? [.quran, .today, .settings] : [.today, .quran, .settings]
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                TabBarPreview(tabs: tabs, caption: copy.today.tabsPreviewBelow)
                    .padding(.vertical, 22)
                VStack(spacing: 0) {
                    ForEach(Array(rows.enumerated()), id: \.element) { index, tab in
                        if index > 0 { Divider().padding(.leading, QhSpacing.card) }
                        row(tab, tabs: tabs)
                    }
                }
                .background(qh.colors.surface, in: MockCard.shape)
                .padding(.top, 4)
                HStack {
                    Text(copy.today.firstTab).qhText({ $0.body })
                    Spacer(minLength: QhSpacing.x2)
                    Text(name(first)).qhText({ $0.body }, color: { $0.inkSecondary })
                }
                .padding(.horizontal, 16)
                .frame(maxWidth: .infinity, minHeight: 54)
                .background(qh.colors.surface, in: MockCard.shape)
                .padding(.top, 16)
                .accessibilityElement(children: .combine)
                Text(copy.today.tabsFirstCaption).qhText({ $0.label }, color: { $0.inkTertiary }).fontWeight(.regular)
                    .padding(.horizontal, 16).padding(.top, 8)
                Button {
                    QhHaptics.shared.perform(.tick)
                    withQhAnimation(QhMotion.snappy) {
                        model.vm.setTodayTabFirst(first: true)
                        model.vm.setTodayTabVisible(visible: true, source: TodayPlace.myGoals)
                    }
                    actions.todayTabVisibleChanged(true)
                } label: {
                    Text(copy.today.tabsReset).qhText({ $0.body }, color: { $0.primary }).fontWeight(.semibold)
                        .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .padding(.top, 18)
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.bottom, QhSpacing.x6)
        }
        .qhListBackground()
        .navigationTitle(copy.today.tabsSection)
        .navigationBarTitleDisplayMode(.inline)
    }

    @ViewBuilder private func row(_ tab: TabId, tabs: TabConfig) -> some View {
        let locked = tab != .today
        let on = tab != .today || tabs.todayVisible
        let movable = tab != .settings && tabs.todayVisible
        HStack(spacing: 8) {
            // The handle: a tap moves Today to the other side of the Quran (only two tabs move); the locked ones leave the slot empty.
            Group {
                if movable {
                    Button {
                        QhHaptics.shared.perform(.segment)
                        withQhAnimation(QhMotion.snappy) { model.vm.setTodayTabFirst(first: !tabs.todayFirst) }
                    } label: {
                        Image(systemName: "line.3.horizontal").font(.system(size: 15, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary)
                            .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch).contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel("\(copy.today.move): \(name(tab))")
                } else {
                    Color.clear.frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                }
            }
            Image(systemName: icon(tab)).qhIcon(16, weight: .semibold, relativeTo: .body).foregroundStyle(qh.colors.primary)
                .frame(width: 30, height: 30).background(qh.colors.primaryContainer, in: RoundedRectangle(cornerRadius: 8, style: .continuous))
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 0) {
                Text(name(tab)).qhText({ $0.body }).multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
                Text(hint(tab)).qhText({ $0.label }, color: { $0.inkSecondary }).fontWeight(.regular)
                    .multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
            }
            Spacer(minLength: QhSpacing.x2)
            Toggle("", isOn: Binding(get: { on }, set: { visible in
                QhHaptics.shared.perform(.tick)
                withQhAnimation(QhMotion.snappy) { model.vm.setTodayTabVisible(visible: visible, source: TodayPlace.myGoals) }
                actions.todayTabVisibleChanged(visible)
            }))
            .labelsHidden().tint(qh.colors.primary).disabled(locked)
            .accessibilityLabel(name(tab))
        }
        .padding(.leading, 8).padding(.trailing, 16).padding(.vertical, 8)
        .frame(minHeight: 66)
    }

    private func icon(_ tab: TabId) -> String {
        switch tab {
        case .today: return "calendar"
        case .quran: return "book"
        case .settings: return "gearshape"
        }
    }

    private func name(_ tab: TabId) -> String {
        switch tab {
        case .today: return copy.tabs.tabToday
        case .quran: return copy.tabs.tabQuran
        case .settings: return copy.tabs.tabSettings
        }
    }

    private func hint(_ tab: TabId) -> String {
        switch tab {
        case .today: return copy.today.tabTodayHint
        case .quran: return copy.today.tabQuranHint
        case .settings: return copy.today.tabSettingsHint
        }
    }
}
