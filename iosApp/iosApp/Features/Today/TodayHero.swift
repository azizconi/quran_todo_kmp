import ComposeApp
import SwiftUI

/// The words of one step of the day (TODAY_V2_PLAN): title, subtitle and button. Shared by the hero and the rows of the plan.
@MainActor
struct DayStepText {
    let copy: Copy
    /// The surah names in the app language; empty until loaded.
    let names: [String]

    func name(_ surah: Int) -> String { names.indices.contains(surah - 1) ? names[surah - 1] : "№ \(surah)" }

    func title(_ step: DayStepUi) -> String {
        let c = copy.today
        switch step.kind {
        case .theNew: return c.stepTitleNew
        case .review: return c.stepTitleReview
        case .read: return c.stepTitleRead(pages: max(step.target, 1))
        case .meaning: return c.stepTitleMeaning(ayahs: max(step.target, 1))
        case .makePlan: return c.stepTitleMakePlan
        }
    }

    /// The line under the title; `done` rows say «готово».
    func subtitle(_ step: DayStepUi, inRow: Bool) -> String {
        let c = copy.today
        if step.done { return c.stepDoneWord }
        switch step.kind {
        case .theNew:
            let place = surahPlace(step)
            // The hero shows the minutes in its label row: the line under the title is the place only.
            if !inRow { return place }
            return c.stepSubtitleNew(place: place, minutes: step.minutes)
        case .review:
            return c.stepSubtitleReview(passages: max(step.target - step.current, 1), minutes: step.minutes)
        case .read:
            if inRow && step.current > 0 { return c.stepProgress(current: step.current, target: step.target) }
            let surah = Int(step.surah?.int32Value ?? 1)
            return c.stepSubtitleReadFrom(surahName: name(surah), surah: Int32(surah), ayah: Int32(step.startAyah?.int32Value ?? 1))
        case .meaning:
            return c.stepSubtitleMeaning(current: step.current, target: step.target)
        case .makePlan:
            return c.stepSubtitleMakePlan
        }
    }

    func button(_ step: DayStepUi) -> String {
        let c = copy.today
        switch step.kind {
        case .theNew: return c.buttonStartLesson
        case .review: return c.buttonRepeat
        case .read: return c.buttonContinueReading
        case .meaning: return c.buttonMeaningNext
        case .makePlan: return c.buttonMakePlan
        }
    }

    /// The name of the step for analytics: `today_hero_<kind>`.
    func key(_ step: DayStepUi) -> String {
        switch step.kind {
        case .theNew: return "new"
        case .review: return "review"
        case .read: return "read"
        case .meaning: return "meaning"
        case .makePlan: return "make_plan"
        }
    }

    private func surahPlace(_ step: DayStepUi) -> String {
        guard let surah = step.surah?.int32Value else { return "" }
        let start = step.startAyah?.int32Value ?? 1
        return copy.today.lessonPlace(surahName: name(Int(surah)), start: start, end: step.endAyah?.int32Value ?? start)
    }
}

/// «Сейчас»: the one big card of Today with the next step of the plan, the finished day, or «Продолжить» (TODAY_V2_PLAN §2).
struct TodayHero: View {
    let plan: DayPlanUi
    let text: DayStepText
    /// «Продолжить»: the place the person stopped at, for the title of the card without a plan.
    let continueItem: ContinueUi?
    let onStep: (DayStepUi) -> Void
    let onContinue: () -> Void

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced

    var body: some View {
        let hero = plan.hero
        let key = "\(String(describing: hero.mode))-\(hero.index)-\(hero.step.map { String(describing: $0.kind) } ?? "")"
        content(hero)
        .id(key)
        .transition(reduced ? .opacity : .opacity.combined(with: .offset(y: 10)))
        .qhAnimation(QhMotion.snappy, value: key)
    }

    @ViewBuilder private func content(_ hero: DayHeroUi) -> some View {
        if hero.mode == .allDone {
            doneCard
        } else if hero.mode == .continue {
            green(label: copy.today.heroContinueLabel, minutes: nil, title: copy.today.heroContinueTitle, subtitle: continueLine(hero),
                  progress: nil, arabic: hero.arabic, button: copy.today.buttonRead, a11y: nil, action: { Track.tap("today_hero_continue"); onContinue() })
        } else if let step = hero.step {
            stepCard(hero, step)
        }
    }

    // MARK: Step

    private func stepCard(_ hero: DayHeroUi, _ step: DayStepUi) -> some View {
        let c = copy.today
        let label = hero.index >= hero.count ? c.heroLastStep : c.heroLabel(index: hero.index, count: hero.count)
        let showProgress = (step.kind == .read || step.kind == .meaning) && step.target > 0
        return green(label: label, minutes: step.minutes > 0 ? c.heroMinutes(minutes: step.minutes) : nil, title: text.title(step),
                     subtitle: text.subtitle(step, inRow: false), progress: showProgress ? Double(step.fraction) : nil,
                     arabic: step.kind == .makePlan ? nil : hero.arabic, button: text.button(step), a11y: nil) {
            Track.tap("today_hero_\(text.key(step))"); onStep(step)
        }
    }

    private func continueLine(_ hero: DayHeroUi) -> String {
        if let item = continueItem { return item.isFresh ? item.name : "\(item.name) · \(item.surah):\(item.ayah)" }
        return "\(text.name(Int(hero.surah))) · \(hero.surah):\(hero.ayah)"
    }

    // MARK: Green card

    private func green(label: String, minutes: String?, title: String, subtitle: String, progress: Double?, arabic: String?, button: String,
                       a11y: String?, action: @escaping () -> Void) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            VStack(alignment: .leading, spacing: 0) {
                HStack(alignment: .firstTextBaseline, spacing: QhSpacing.x2) {
                    Text(label).qhText({ $0.label }, color: { _ in qh.colors.onHeroLabel }).fontWeight(.semibold)
                        .fixedSize(horizontal: false, vertical: true)
                    Spacer(minLength: QhSpacing.x2)
                    if let minutes { Text(minutes).qhText({ $0.label }, color: { _ in qh.colors.onHeroLabel }).fontWeight(.semibold) }
                }
                Text(title).qhText({ $0.title1 }, color: { _ in qh.colors.onHero }).font(.system(size: 24, weight: .bold))
                    .fixedSize(horizontal: false, vertical: true).padding(.top, 6)
                    .accessibilityAddTraits(.isHeader)
                Text(subtitle).qhText({ $0.body }, color: { _ in qh.colors.onHeroSoft })
                    .fixedSize(horizontal: false, vertical: true).padding(.top, 2)
                if let progress {
                    HeroProgress(fraction: progress).padding(.top, 12)
                }
                if let arabic, !arabic.isEmpty {
                    let face = ReadingPrefs.shared.face
                    Text(QuranGlyphs.prepare(arabic, face: face))
                        .qhArabic(qh.type.quranBody(face, size: 32), color: qh.colors.onHero)
                        .lineLimit(1)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .clipped()
                        .environment(\.layoutDirection, .rightToLeft)
                        .padding(.top, 14)
                }
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel([label, minutes, title, subtitle].compactMap { $0 }.joined(separator: ". "))
            Button(action: { QhHaptics.shared.perform(.tick); action() }) {
                Text(button).qhText({ $0.title2 }, color: { _ in Color(argb: 0xFF16201C) }).fontWeight(.semibold)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity, minHeight: 50)
                    .padding(.horizontal, QhSpacing.x4)
                    .background(qh.colors.heroButton, in: Capsule())
                    .contentShape(Capsule())
            }
            .buttonStyle(QhHeroPressStyle())
            .padding(.top, 18)
        }
        .padding(EdgeInsets(top: 18, leading: 20, bottom: 20, trailing: 20))
        .frame(maxWidth: .infinity, alignment: .leading)
        .background {
            ZStack(alignment: .topTrailing) {
                RoundedRectangle(cornerRadius: 28, style: .continuous).fill(qh.colors.hero)
                HeroArchLines().stroke(Color.white.opacity(0.10), lineWidth: 2).frame(width: 78, height: 96).offset(x: -10, y: 10)
            }
            .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))
        }
        .qhZoomSourceIf(zoomID)
    }

    /// The lesson cover and the reader zoom out of the card.
    private var zoomID: String? {
        guard !reduced else { return nil }
        switch plan.hero.mode {
        case .step:
            switch plan.hero.step?.kind {
            case .theNew, .review: return QhZoomID.lesson
            case .read: return QhZoomID.continueReading
            default: return nil
            }
        default: return QhZoomID.continueReading
        }
    }

    // MARK: All done

    private var doneCard: some View {
        let c = copy.today
        let line = plan.steps.filter { $0.done }.map { text.title($0) }.joined(separator: ", ")
        let streak = Int(plan.week.streak)
        return VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: QhSpacing.x3) {
                ZStack {
                    ArchShape().fill(qh.colors.primary).frame(width: 40, height: 49)
                    Image(systemName: "checkmark").font(.system(size: 17, weight: .bold)).foregroundStyle(qh.colors.onPrimary).offset(y: 5)
                }
                .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 2) {
                    Text(c.dayDoneTitle).qhText({ $0.title1 }, color: { $0.onPrimaryContainer }).font(.system(size: 24, weight: .bold))
                        .fixedSize(horizontal: false, vertical: true).accessibilityAddTraits(.isHeader)
                    if !line.isEmpty {
                        Text(line).qhText({ $0.body }, color: { $0.onPrimaryContainer }).opacity(0.85).fixedSize(horizontal: false, vertical: true)
                    }
                }
                Spacer(minLength: 0)
            }
            if streak > 0 {
                Text(c.streakDays(days: Int32(streak))).qhText({ $0.label }, color: { $0.primary }).fontWeight(.semibold)
                    .padding(.horizontal, 12).frame(minHeight: 30)
                    .background(qh.colors.surface, in: Capsule())
                    .padding(.top, 12)
            }
            Button(action: { Track.tap("today_hero_done"); QhHaptics.shared.perform(.tick); onContinue() }) {
                Text(c.buttonReadMore).qhText({ $0.title2 }, color: { $0.onPrimary }).fontWeight(.semibold)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity, minHeight: 50)
                    .padding(.horizontal, QhSpacing.x4)
                    .background(qh.colors.primary, in: Capsule())
                    .contentShape(Capsule())
            }
            .buttonStyle(QhHeroPressStyle())
            .padding(.top, 16)
        }
        .padding(EdgeInsets(top: 18, leading: 20, bottom: 20, trailing: 20))
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(qh.colors.primaryContainer, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
        .qhZoomSourceIf(reduced ? nil : QhZoomID.continueReading)
    }
}

/// The thin gold bar of the hero: gold on white at 18 %.
private struct HeroProgress: View {
    let fraction: Double
    @Environment(\.qh) private var qh

    var body: some View {
        GeometryReader { proxy in
            ZStack(alignment: .leading) {
                Capsule().fill(Color.white.opacity(0.18))
                Capsule().fill(Color(argb: 0xFFDDB76A)).frame(width: max(6, proxy.size.width * min(max(fraction, 0), 1)))
            }
        }
        .frame(height: 6)
        .accessibilityHidden(true)
    }
}

/// A faint double arch in the corner of the hero (line art, no stars).
private struct HeroArchLines: Shape {
    func path(in rect: CGRect) -> Path {
        var path = ArchShape().path(in: rect)
        path.addPath(ArchShape().path(in: rect.insetBy(dx: rect.width * 0.14, dy: rect.height * 0.14).offsetBy(dx: 0, dy: rect.height * 0.14)))
        return path
    }
}

private struct QhHeroPressStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.opacity(configuration.isPressed ? 0.8 : 1).scaleEffect(configuration.isPressed ? 0.985 : 1)
            .animation(.easeOut(duration: 0.12), value: configuration.isPressed)
    }
}

extension View {
    /// `qhZoomSource` for an id that may be absent (reduced motion).
    @ViewBuilder func qhZoomSourceIf(_ id: String?) -> some View {
        if let id { qhZoomSource(id) } else { self }
    }
}
