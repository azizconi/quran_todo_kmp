import ComposeApp
import SwiftUI

/// Step 3 (mockup «How much a day?»): one white card per chosen goal with its tile, its name, the value in green and a segmented control of
/// three or four amounts (pages 1/2/4/10, ayahs 3/5/10, minutes 3/6/12). Under them «What do you already know?» (Memorize only; it opens
/// the list of known surahs in a sheet) and the note «This is a guide, not a promise». The old menu «What to learn» is gone: the list starts
/// with Juz Amma and is changed in «My plan».
struct MeasuresStep: View {
    @Environment(\.showcase) private var sc
    let model: OnboardingModel
    let ui: OnboardingUi
    @Environment(Copy.self) private var copy
    @State private var knownOpen = false

    private static let order: [Goal] = todayGoalOrder

    var body: some View {
        let c = copy.onboarding
        StepColumn(title: c.measuresTitle, subtitle: c.measuresSubtitle) {
            ForEach(Self.order.filter { ui.goals.contains($0) }, id: \.self) { goal in
                MeasureCardView(goal: goal, value: value(goal), onStep: { up in Track.tap("onboarding_step");
                    QhHaptics.shared.perform(.step)
                    model.vm.stepMeasure(goal: goal, up: up)
                })
            }
            if ui.goals.contains(.memorize) {
                Button { Track.tap("onboarding_known_open"); knownOpen = true } label: {
                    HStack(spacing: QhSpacing.x2) {
                        Text(c.knownTitle).font(.custom("Manrope-Bold", size: 16, relativeTo: .body)).foregroundStyle(sc.fg)
                            .multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
                        Spacer(minLength: QhSpacing.x2)
                        Text(ui.selection.known.isEmpty ? c.knownNone : c.knownCount(count: Int32(ui.selection.known.count)))
                            .font(.custom("Manrope-Medium", size: 15, relativeTo: .body)).foregroundStyle(sc.fg.opacity(0.8))
                            .multilineTextAlignment(.trailing)
                    }
                    .padding(.horizontal, 16)
                    .frame(maxWidth: .infinity, minHeight: 56, alignment: .leading)
                    .onboardingCard(radius: 20)
                    .contentShape(Rectangle())
                }
                .buttonStyle(ShowcasePressStyle())
                .accessibilityAddTraits(.isButton)
            }
            Text(c.measuresNote).font(.custom("Manrope-Medium", size: 13, relativeTo: .footnote)).foregroundStyle(sc.fg.opacity(0.65))
                .multilineTextAlignment(.center).frame(maxWidth: .infinity).padding(.horizontal, QhSpacing.x2)
        }
        // A full page like the rest of the onboarding (owner 2026-12-03: no bottom sheets in it).
        .fullScreenCover(isPresented: $knownOpen) {
            NavigationStack {
                KnownStep(model: model, ui: ui)
                    // the page has its own big title: no second one in the bar; «Готово» in the page's words colour
                    .navigationBarTitleDisplayMode(.inline)
                    .toolbar {
                        ToolbarItem(placement: .topBarTrailing) {
                            Button { Track.tap("onboarding_done"); knownOpen = false } label: {
                                Text(copy.today.done).font(.custom("Manrope-ExtraBold", size: 16, relativeTo: .body)).foregroundStyle(sc.fg)
                            }
                        }
                    }
                    .toolbarBackground(.hidden, for: .navigationBar)
                    .background { ShowcasePageBackground() }
            }
            .toolbarColorScheme(sc.scheme, for: .navigationBar)
            .preferredColorScheme(sc.scheme)
            .environment(\.onboardingBottomInset, QhSpacing.x4)
            .trackDismiss()
        }
    }

    private func value(_ goal: Goal) -> Int32 {
        switch goal {
        case .read: return ui.pages
        case .meaning: return ui.ayahs
        case .memorize: return ui.minutes
        }
    }
}

/// One measure card: tile, name, the amount and a row of the usual amounts (white pills; the chosen one solid white). The row picks the
/// amount nearest to the saved value; a tap steps along the shared scale until it reaches the amount.
private struct MeasureCardView: View {
    @Environment(\.showcase) private var sc
    let goal: Goal
    let value: Int32
    let onStep: (Bool) -> Void
    @Environment(Copy.self) private var copy
    @Environment(\.onboardingTint) private var tint

    var body: some View {
        let c = copy.onboarding
        let (name, icon, line, segments): (String, String, String, [Int32]) = {
            switch goal {
            case .read: return (c.measureReadLabel, "book", c.measureRead(pages: value), c.measureSegmentsRead.map { $0.int32Value })
            case .meaning: return (c.measureMeaningLabel, "text.quote", c.measureMeaning(ayahs: value), c.measureSegmentsMeaning.map { $0.int32Value })
            default: return (c.measureMemorizeLabel, "graduationcap", c.measureMemorize(minutes: value), c.measureSegmentsMemorize.map { $0.int32Value })
            }
        }()
        let amount = line.hasPrefix("\(name): ") ? String(line.dropFirst(name.count + 2)) : line
        let nearest = segments.indices.min(by: { abs(segments[$0] - value) < abs(segments[$1] - value) }) ?? 0
        VStack(spacing: 12) {
            HStack(spacing: 12) {
                Image(systemName: icon).qhIcon(18, weight: .semibold, relativeTo: .body).foregroundStyle(tint)
                    .frame(width: 36, height: 36).background(sc.solid, in: RoundedRectangle(cornerRadius: 11, style: .continuous))
                    .accessibilityHidden(true)
                Text(name).font(.custom("Manrope-ExtraBold", size: 17, relativeTo: .title3)).foregroundStyle(sc.fg)
                    .multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
                Spacer(minLength: 0)
                Text(amount).font(.custom("Manrope-ExtraBold", size: 17, relativeTo: .title3)).foregroundStyle(sc.fg)
                    .multilineTextAlignment(.trailing)
                    .contentTransition(.numericText(value: Double(value)))
                    .qhAnimation(QhMotion.snappy, value: value)
            }
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 64), spacing: 8)], spacing: 8) {
                ForEach(Array(segments.enumerated()), id: \.offset) { index, amount in
                    let chosen = index == nearest
                    Button {
                        guard index != nearest else { return }
                        Track.tap("onboarding_selection")
                        QhHaptics.shared.perform(.segment)
                        moveTo(segments[index])
                    } label: {
                        Text(String(amount)).font(.custom("Manrope-ExtraBold", size: 16, relativeTo: .body))
                            .foregroundStyle(chosen ? tint : sc.fg)
                            .frame(maxWidth: .infinity, minHeight: 44)
                            .background(chosen ? sc.solid : sc.glass(0.16), in: Capsule())
                            .contentShape(Capsule())
                    }
                    .buttonStyle(ShowcasePressStyle())
                    .accessibilityAddTraits(chosen ? [.isSelected] : [])
                }
            }
            .accessibilityElement(children: .contain)
            .accessibilityLabel(name)
        }
        .padding(EdgeInsets(top: 14, leading: 16, bottom: 14, trailing: 16))
        .frame(maxWidth: .infinity)
        .onboardingCard(radius: 20)
    }

    /// Steps along the scale of the goal until [target] is reached.
    private func moveTo(_ target: Int32) {
        let steps = GoalMeasure.shared.steps(goal: goal).map { $0.int32Value }
        guard let b = steps.firstIndex(of: target) else { return }
        let a = steps.lastIndex(where: { $0 <= value }) ?? 0
        let up = b > a || (b == a && value < target)
        let count = max(abs(b - a), steps[a] != value ? 1 : 0)
        for _ in 0..<count { onStep(up) }
    }
}

/// One measure of a goal: its sentence («≈ 3 страницы в день») with a stepper over the shared scale (`GoalMeasure`), or the two large
/// buttons at accessibility sizes. A scale end turns its button off. Shared by the first run and the welcome after an update.
struct MeasureStepperRow: View {
    let goal: Goal
    let value: Int32
    let label: String
    /// `true` for «+», `false` for «−».
    let onStep: (Bool) -> Void
    var body: some View {
        let atTop = GoalMeasure.shared.atTop(goal: goal, value: value)
        let atBottom = GoalMeasure.shared.atBottom(goal: goal, value: value)
        QhStepper(accessibilityLabel: label, onUp: atTop ? nil : { onStep(true) }, onDown: atBottom ? nil : { onStep(false) }) {
            Text(label)
                .qhText({ $0.title2 })
                .contentTransition(.numericText(value: Double(value)))
                .qhAnimation(QhMotion.snappy, value: value)
        }
    }
}
