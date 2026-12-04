import ComposeApp
import SwiftUI

/// One repetition of the Recent or Old block ("2 of 5"): first the card of the passage with "listen first", then "Recall". Grading it
/// writes the repetition and the lesson moves to the next card (`LessonReviewCard.kt`).
struct ReviewCard: View {
    let model: LessonModel
    let work: LessonUiWorking
    let card: LessonCardReview
    @Environment(Copy.self) private var copy

    var body: some View {
        if work.progress.phase == .recall {
            // The surah, its range and "Recent · 2 of 5" scroll with the ayahs (RecallStage draws them).
            LessonRecallStage(model: model, work: work).frame(maxWidth: .infinity, maxHeight: .infinity)
        } else {
            ReviewIntro(model: model, work: work, card: card)
        }
    }

    /// The title of the card from the card model: «Recent · 2 of 5», «Yesterday's · 1 of 2», «Old · p. 562–563 · 2 of 5».
    static func overline(_ card: LessonCardReview, copy: Copy) -> String {
        let c = copy.lessonCopy
        let item = card.item
        var parts: [String] = []
        if card.block == .old {
            parts.append(c.stepOld)
            if let first = item.firstPage {
                let last = item.lastPage ?? first
                parts.append(copy.lessonCard.pages(pages: first.intValue == last.intValue ? [first] : [first, last]))
            }
        } else {
            parts.append(item.yesterday ? copy.lessonCard.yesterdayTitle : c.stepRecent)
        }
        // «1 of 1» says nothing: the place shows only when there are several repetitions.
        if card.total > 1 { parts.append(c.stepProgress(done: card.position, total: card.total)) }
        return parts.joined(separator: " · ")
    }
}

private struct ReviewIntro: View {
    let model: LessonModel
    let work: LessonUiWorking
    let card: LessonCardReview
    @Environment(Copy.self) private var copy
    @Environment(Router.self) private var router
    @Environment(\.qh) private var qh

    var body: some View {
        let c = copy.lessonCopy
        let range = card.range
        let title = model.surahTitle(Int(range.surah), language: copy.language)
        let arabic = model.surahArabic(Int(range.surah))
        let audio = model.audioState.value
        let item = card.item
        let listened = card.block == .old && model.listenedToday.value.contains(KotlinLong(value: item.passageId))
        ScrollView {
            VStack(spacing: QhSpacing.x5) {
                QhCard(style: .hero, padding: QhSpacing.cardLarge) {
                    VStack(spacing: 0) {
                        // Sentence case, no tracking, the secondary ink (gold on the mint card is under 4.5:1).
                        Text(ReviewCard.overline(card, copy: copy)).qhText({ $0.label }, color: { $0.inkSecondary })
                            .frame(maxWidth: .infinity, alignment: .leading)
                        if !arabic.isEmpty {
                            Text(verbatim: QuranGlyphs.prepare(arabic, face: LessonArabic.face))
                                .qhArabic(qh.type.quranHeader(LessonArabic.face, size: scaledArabicSize(38, readingFontSize: Int(LessonArabic.size))),
                                          color: qh.colors.primary)
                                .environment(\.layoutDirection, .rightToLeft)
                                .padding(.top, QhSpacing.x4)
                                .accessibilityHidden(true)
                        }
                        Text(title).qhText({ $0.headline }).multilineTextAlignment(.center)
                            .padding(.top, QhSpacing.x2).accessibilityAddTraits(.isHeader)
                        Text(c.range(start: range.startAyah, end: range.endAyah))
                            .qhText({ $0.body }, color: { $0.inkSecondary })
                        if listened {
                            // Listening is a help: the card is still to be recalled, it only says the passage was heard today.
                            Text(copy.listen.listenedBadge).qhText({ $0.callout }, color: { $0.learned }).padding(.top, QhSpacing.x3)
                        }
                        // No count of overdue days here (UX26-D: never "you missed N days"); the hard ayahs are a quiet note, not an alarm.
                        if !item.hardAyahs.isEmpty {
                            Text(c.hardCount(count: Int32(item.hardAyahs.count))).qhText({ $0.callout }, color: { $0.inkSecondary })
                                .padding(.top, QhSpacing.x3)
                        }
                    }
                    .frame(maxWidth: .infinity)
                    .multilineTextAlignment(.center)
                }
            }
            .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x4).padding(.bottom, QhSpacing.x3)
        }
        .qhListColumn()
        .scrollBounceBehavior(.basedOnSize)
        .safeAreaInset(edge: .bottom, spacing: 0) {
            QhBottomBar {
                VStack(spacing: QhSpacing.x2) {
                    QhButton(audio.playing ? c.listenPause : c.listenFirst, variant: .tonal, size: .m,
                             icon: audio.playing ? "pause.fill" : "headphones", fullWidth: true) { Track.tap("lesson_toggle_listen_once"); model.vm.toggleListenOnce(work: work) }
                    // Voice from memory on exactly this passage (where the voice is offered); the result counts as this repetition.
                    if HifzPlusStore.shared.isAvailable {
                        QhButton(copy.readerVoice.memoryMode, variant: .tonal, size: .m, icon: "eye.slash", fullWidth: true) {
                            Track.tap("lesson_memory_start"); startMemory(range)
                        }
                    }
                    QhButton(c.startRecall, fullWidth: true) { Track.tap("lesson_start_recall"); model.vm.next(work: work) }
                }
            }
        }
    }

    /// Opens the pages on the passage's first ayah; the session on its exact range starts there (the free-per-day gate is that of the menu).
    private func startMemory(_ range: AyahRange) {
        let from = AyahRef(Int(range.surah), Int(range.startAyah))
        let last = AyahRef(Int(range.surah), Int(range.endAyah))
        router.pendingMemory = MemoryLaunch(from: from, last: last)
        router.push(.mushaf(page: MemoryRecital.page(of: from), ayahKey: nil))
    }
}
