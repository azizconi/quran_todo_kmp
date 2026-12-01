import ComposeApp
import SwiftUI

/// The lesson of the day on the Lesson tab (`LessonCard.kt`, UX26-D): the day as a short finite list. The three blocks of today each on a
/// row with a concrete range and minutes («New · Al-Mulk 1–5 · ≈6 min»), a finished block keeps its check, ONE main button named by the
/// action («Start the lesson», then «Continue: Recent»), and under it «Short on time? Short lesson: New and Old». When the day is done the
/// button goes and the card says «That's all for today» with one line about tomorrow. With no plan it invites to make one, with a finished
/// plan it offers a new one, with a paused plan it says until when and offers «Continue now». No long press, no scheduler counts.
///
/// It is the content of the first `Section` of the tab's `List`.
struct LessonCardView: View {
    let card: LessonCardUi
    let home: HomeModel
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    /// The sheet of "Listen to the old" and the question of "Continue now" belong to the tab's list (a card of several rows cannot own them).
    @Binding var listenOpen: Bool
    @Binding var confirmResume: Bool
    /// The zoom source of the card's body (phase 2: the lesson cover zooms out of the card on Today). The card of Today passes its id, the
    /// "Memorize" screen passes nil so two cards never share one source.
    var zoomSourceID: String? = nil

    var body: some View {
        Group {
            switch card.state {
            case .paused: pausedCard
            case .noPlan:
                if card.quietInvite {
                    PlanInvitation(icon: "graduationcap", title: nil, message: copy.lessonCard.quietInvite, action: copy.home.lessonMakePlan,
                                   primary: false) { router.push(.plan) }
                } else {
                    PlanInvitation(icon: "graduationcap", title: copy.home.lessonInviteTitle, message: copy.home.lessonInviteBody,
                                   action: copy.home.lessonMakePlan, primary: true) { router.push(.plan) }
                }
            case .planFinished:
                PlanInvitation(icon: "leaf", title: copy.home.lessonPlanFinished, message: copy.home.lessonPlanFinishedBody,
                               action: copy.home.lessonNewPlan, primary: true) { router.push(.plan) }
            default:
                lessonBody
            }
        }
    }

    // MARK: Paused

    /// "Plan paused until 11 November", when the lessons return, and "Continue now" (which asks to confirm: it moves the calendar back).
    /// A tap on the card opens "My plan" (where the pause is extended).
    private var pausedCard: some View {
        let until = Int(card.pausedUntilEpochDay)
        return PlanInvitation(icon: "pause.fill", title: copy.pause.cardTitle(untilDate: copy.day(until)),
                              message: copy.pause.cardBody(resumeDate: copy.day(until + 1)), action: copy.pause.resumeNow, primary: true,
                              onCardTap: { Track.tap("home_card_tap"); router.push(.plan) }) { confirmResume = true }
    }

    // MARK: Start / Continue / Done

    @ViewBuilder
    private var lessonBody: some View {
        let cc = copy.lessonCard
        let lc = copy.lessonCopy
        let done = card.state == .done
        if let day = card.day {
            // The header: how big the day is, and the calm line when it starts with review.
            VStack(alignment: .leading, spacing: QhSpacing.x1) {
                if !done {
                    Text(cc.header(steps: Int32(day.blocks.count), minutes: Int32(day.totalMinutes)))
                        .qhText({ $0.title2 })
                        .accessibilityAddTraits(.isHeader)
                    if day.reviewFirst && !day.started && day.blocks.contains(where: { $0.block != .theNew }) {
                        // After a break (or while review is behind) the day starts with review; one calm line says so.
                        Text(card.state == .returning ? copy.welcomeBack.returnLine : cc.reviewFirstLine)
                            .qhText({ $0.callout }, color: { $0.inkSecondary })
                    }
                } else {
                    HStack(spacing: QhSpacing.x2) {
                        Image(systemName: "checkmark.circle.fill").qhIcon(20, weight: .semibold, relativeTo: .title3)
                            .foregroundStyle(qh.colors.learned).accessibilityHidden(true)
                        Text(lc.allDone).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
                    }
                    if let tomorrow = card.tomorrow {
                        Text(lc.tomorrow(newRange: tomorrowRange(tomorrow), dueCount: tomorrow.dueCount))
                            .qhText({ $0.body }, color: { $0.inkSecondary })
                    }
                }
            }
            .padding(.vertical, QhSpacing.x1)
            ForEach(Array(day.blocks.enumerated()), id: \.offset) { _, block in
                BlockRow(block: block, isNext: !done && block.block == day.next)
            }
            if card.catchingUp {
                Text(lc.catchingUp).qhText({ $0.callout }, color: { $0.inkSecondary })
            }
            if let until = card.lighterUntilEpochDay {
                Text(copy.welcomeBack.lighterLine(date: copy.day(Int(truncating: until))))
                    .qhText({ $0.callout }, color: { $0.inkSecondary })
            }
            if day.shortActive && !done {
                VStack(alignment: .leading, spacing: 0) {
                    Text(cc.shortLessonOn).qhText({ $0.callout }, color: { $0.inkSecondary })
                    QhButton(cc.fullLesson, variant: .text, size: .m) { Track.tap("home_full_lesson"); LessonToday.setShortLesson(false) }
                }
            }
            actions(day: day, done: done)
        }
    }

    @ViewBuilder
    private func actions(day: LessonDayUi, done: Bool) -> some View {
        let cc = copy.lessonCard
        let lc = copy.lessonCopy
        if done {
            // «Lesson done» is a status, not a button; the summary is a quiet link under it.
            QhButton(cc.lessonSummary, variant: .text, size: .m, fullWidth: true) { Track.tap("home_lesson_summary"); router.openLesson(zoomSource: reduced ? nil : zoomSourceID) }
        } else {
            let label = day.started ? day.next.map { cc.continueBlock(block: $0.name(lc)) } ?? cc.startLesson : cc.startLesson
            QhButton(label, icon: "play.fill", fullWidth: true, haptic: .tick) { Track.tap("home_open_lesson"); router.openLesson(zoomSource: reduced ? nil : zoomSourceID) }
            if day.shortAvailable && !day.started {
                QhButton(cc.shortLesson(blocks: day.shortBlocks.map { $0.name(lc) }), variant: .text, size: .m, fullWidth: true) { Track.tap("home_set_short_lesson");
                    LessonToday.setShortLesson(true)
                    router.openLesson(zoomSource: reduced ? nil : zoomSourceID)
                }
            }
        }
        if let old = card.oldListen {
            let listening = home.listening.value
            QhButton(listening.map { copy.listen.oldPlaying(position: $0.position, total: $0.total) } ?? copy.listen.oldButton(minutes: old.minutes),
                     variant: .text, size: .m, icon: "headphones", fullWidth: true) { Track.tap("home_listen_open"); listenOpen = true }
        }
    }

    /// "Al-Mulk 6-10" for the line about tomorrow; nil when there is nothing new tomorrow.
    private func tomorrowRange(_ tomorrow: LessonTomorrowUi) -> String? {
        guard tomorrow.hasNew else { return nil }
        return HomeCopyKt.passageRangeLabel(surahName: tomorrow.surahName, start: tomorrow.startAyah, end: tomorrow.endAyah)
    }
}

/// «New · Al-Mulk 1–5 · ≈6 min»: a check dot (empty until the block is done), the name of the block and under it the range and the minutes.
/// The next block is a little stronger. The whole row reads as one sentence to VoiceOver.
private struct BlockRow: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    let block: LessonDayBlock
    let isNext: Bool

    var body: some View {
        let name = block.block.name(copy.lessonCopy)
        let detail = Self.detail(block, copy: copy)
        HStack(alignment: .top, spacing: QhSpacing.x3) {
            CheckDot(done: block.done)
                .padding(.top, 2)
            VStack(alignment: .leading, spacing: 0) {
                Text(name).qhText({ $0.title2 }, color: { block.done ? $0.inkSecondary : $0.ink })
                Text(detail).qhText({ $0.callout }, color: { $0.inkSecondary })
            }
            Spacer(minLength: 0)
        }
        .padding(.vertical, QhSpacing.x1)
        .frame(minHeight: QhSpacing.minTouch, alignment: .leading)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(name) · \(detail)")
        .accessibilityValue(block.done ? copy.lessonCopy.done : "")
        .accessibilityAddTraits(isNext ? .isSelected : [])
    }

    /// «Al-Mulk 1–5 · ≈6 min»; for the Old block only the name of the surah (the portion is not one range).
    static func detail(_ block: LessonDayBlock, copy: Copy) -> String {
        let range = block.block == .old
            ? block.surahName
            : HomeCopyKt.passageRangeLabel(surahName: block.surahName, start: block.startAyah, end: block.endAyah)
        let more = block.moreSurahs > 0 ? " +\(block.moreSurahs)" : ""
        return "\(range)\(more) · \(copy.lessonCard.minutes(n: block.minutes))"
    }
}

/// A 22pt circle: empty until the block is done, then solid with a check that pops in (shape and fill, not only colour).
private struct CheckDot: View {
    @Environment(\.qh) private var qh
    let done: Bool

    var body: some View {
        ZStack {
            Circle().fill(done ? qh.colors.learned : .clear)
            Circle().strokeBorder(done ? qh.colors.learned : qh.colors.inkTertiary, lineWidth: 1.5)
            Image(systemName: "checkmark").qhIcon(11, weight: .heavy, relativeTo: .footnote).foregroundStyle(qh.colors.onLearned)
                .scaleEffect(done ? 1 : 0.3).opacity(done ? 1 : 0)
        }
        .frame(width: 22, height: 22)
        .qhAnimation(QhMotion.bouncy, value: done)
        .accessibilityHidden(true)
    }
}

/// The invitation to make a plan, the "plan complete" card and the paused card: an icon, a title, a line and one button.
private struct PlanInvitation: View {
    @Environment(\.qh) private var qh
    let icon: String
    let title: String?
    let message: String
    let action: String
    var primary = true
    var onCardTap: (() -> Void)?
    let onAction: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: QhSpacing.x3) {
            HStack(alignment: .top, spacing: QhSpacing.x3) {
                Image(systemName: icon).qhIcon(22, weight: .semibold, relativeTo: .title3).foregroundStyle(qh.colors.gold)
                    .frame(width: 44, height: 44).background(qh.colors.goldContainer, in: Circle())
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: QhSpacing.x1) {
                    if let title { Text(title).qhText({ $0.title1 }) }
                    Text(message).qhText({ $0.callout }, color: { $0.inkSecondary })
                }
            }
            .contentShape(Rectangle())
            .onTapGesture { Track.tap("home_on_card_tap"); onCardTap?() }
            QhButton(action, variant: primary ? .primary : .tonal, fullWidth: true, action: onAction)
        }
        .padding(.vertical, QhSpacing.x1)
    }
}
