import ComposeApp
import SwiftUI

enum TodayCardStyle {
    /// The SF Symbol of a card (the sheet "Add a card" and the link cards). No star shapes.
    static func icon(_ card: TodayCardId) -> String {
        switch card {
        case .continue: return "book"
        case .khatm: return "calendar"
        case .meaningFeed: return "text.quote"
        case .dayAyah: return "text.book.closed"
        case .lesson: return "graduationcap"
        case .plan: return "flag"
        case .review: return "arrow.triangle.2.circlepath"
        case .progress: return "chart.bar"
        case .notes: return "note.text"
        case .mySurahs: return "list.bullet.rectangle"
        case .listen: return "headphones"
        }
    }
}

/// The content of one card of the screen. Every tap goes through `TodayActions`.
struct TodayCardContent: View {
    let card: TodayCardId
    let ui: TodayUi_
    let home: HomeModel
    let actions: TodayActions
    @Binding var listenOpen: Bool
    @Binding var confirmResume: Bool

    @Environment(Copy.self) private var copy
    @Environment(Router.self) private var router
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced

    var body: some View {
        switch card {
        case .continue: continueCard
        case .lesson: lessonCard
        case .khatm:
            KhatmHalfCard(ui: ui, onOpen: { Track.tap("today_open"); actions.openKhatm() })
        case .plan:
            PlanHalfCard(row: home.ui.value.planRow, onOpen: { Track.tap("today_open_2"); actions.openPlan() })
        case .review: reviewCard
        case .progress:
            link(card, subtitle: copy.today.cardHint(card: card), action: actions.openProgress)
        case .notes:
            link(card, subtitle: copy.today.cardHint(card: card), action: actions.openNotes)
        case .meaningFeed:
            // Opens «Листать» at the one shared place (surah 0 = continue there).
            MeaningFeedCard(ui: ui) { actions.openFeed(0, 0) }
        case .mySurahs:
            link(card, subtitle: copy.today.mySurahsSummary(learning: ui.mySurahs.learning, learned: ui.mySurahs.learned), action: actions.openMySurahs)
        case .listen: listenCard
        case .dayAyah: dayAyahCard
        }
    }

    // MARK: Review (phase 4)

    /// «Повторение»: before the lesson it says what is left to repeat and opens the lesson; after it, «Послушать старое» and, with hard
    /// ayahs, «Трудные аяты».
    @ViewBuilder private var reviewCard: some View {
        let review = ui.review
        let summary = review.passages > 0
            ? copy.today.reviewSummary(passages: review.passages, minutes: review.minutes)
            : copy.today.reviewNothing
        if !review.lessonDone {
            link(.review, subtitle: summary) { actions.openLesson(nil) }
        } else {
            QhCard(padding: QhSpacing.card) {
                VStack(alignment: .leading, spacing: 0) {
                    AdaptiveIconRow {
                        Image(systemName: TodayCardStyle.icon(.review)).qhIcon(20, weight: .semibold, relativeTo: .title3)
                            .foregroundStyle(qh.colors.primary).frame(minWidth: 28, alignment: .leading).accessibilityHidden(true)
                    } content: {
                        VStack(alignment: .leading, spacing: 0) {
                            Text(copy.today.cardTitle(card: .review)).qhText({ $0.title2 }).multilineTextAlignment(.leading)
                                .fixedSize(horizontal: false, vertical: true)
                            Text(summary).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.leading)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                    } trailing: { EmptyView() }
                    .padding(.vertical, QhSpacing.x2)
                    .frame(minHeight: QhSpacing.minTouch)
                    .accessibilityElement(children: .combine)
                    Divider()
                    linkAction("headphones", copy.today.reviewListenOld) { Track.tap("today_review_listen_old"); actions.openListenOld() }
                    if review.hasHard {
                        Divider()
                        linkAction("exclamationmark.triangle", copy.today.reviewHard) { Track.tap("today_review_hard"); actions.openHardDrill() }
                    }
                }
            }
        }
    }

    private func linkAction(_ icon: String, _ title: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            AdaptiveIconRow {
                Image(systemName: icon).qhIcon(18, weight: .semibold, relativeTo: .body).foregroundStyle(qh.colors.primary)
                    .frame(minWidth: 28, alignment: .leading).accessibilityHidden(true)
            } content: {
                Text(title).qhText({ $0.callout }, color: { $0.primary }).multilineTextAlignment(.leading)
                    .fixedSize(horizontal: false, vertical: true)
            } trailing: {
                Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold, relativeTo: .footnote)
                    .foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
            }
            .frame(minHeight: QhSpacing.minTouch)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(.isButton)
    }

    // MARK: Listen (phase 4)

    /// «Слушать»: "Listen from · Al-Baqarah 255" (or "Playing · ..."), play / pause on the one player of the app.
    @ViewBuilder private var listenCard: some View {
        let place = ui.listenPlace
        let player = home.player.value
        let sameSurah = player.map { $0.surah == Int32(place.surah) } ?? false
        let playing = player?.isPlaying ?? false
        let placeName = listenPlaceName(place)
        let line = playing
            ? copy.today.listenPlaying(place: player.map { "\($0.name) \($0.ayah)" } ?? placeName)
            : copy.today.listenFrom(place: placeName)
        QhCard(padding: QhSpacing.card) {
            Button { Track.tap("today_line");
                QhHaptics.shared.perform(.tick)
                if sameSurah || playing { home.togglePlayer() } else { home.listen(surah: Int(place.surah), readAyah: Int(place.ayah)) }
            } label: {
                AdaptiveIconRow(keepTrailing: true) {
                    Image(systemName: TodayCardStyle.icon(.listen)).qhIcon(20, weight: .semibold, relativeTo: .title3)
                        .foregroundStyle(qh.colors.primary).frame(minWidth: 28, alignment: .leading).accessibilityHidden(true)
                } content: {
                    VStack(alignment: .leading, spacing: 0) {
                        Text(copy.today.cardTitle(card: .listen)).qhText({ $0.title2 }).multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)
                        Text(line).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                } trailing: {
                    Image(systemName: playing ? "pause.circle.fill" : "play.circle.fill").qhIcon(32, weight: .regular, relativeTo: .title)
                        .foregroundStyle(qh.colors.primary)
                        .contentTransition(reduced ? .identity : .symbolEffect(.replace))
                        .accessibilityHidden(true)
                }
                .padding(.vertical, QhSpacing.x2)
                .frame(minHeight: QhSpacing.minTouch)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("\(copy.today.cardTitle(card: .listen)). \(line)")
            .accessibilityValue(playing ? copy.today.listenPause : copy.today.listenPlay)
            .accessibilityAddTraits(.isButton)
        }
    }

    /// "Al-Baqarah 255": the name comes from the Continue item when it is the same surah, else the number.
    private func listenPlaceName(_ place: ListenPlace_) -> String {
        if let item = home.ui.value.continueItem, item.surah == Int32(place.surah) { return "\(item.name) \(place.ayah)" }
        return "\(place.surah):\(place.ayah)"
    }

    // MARK: Ayah of the day (phase 4)

    /// «Аят дня» (TODAY_V2_PLAN §5): gold label, the place, the Arabic, the translation, «Слушать», «Тафсир» and the share icon.
    @ViewBuilder private var dayAyahCard: some View {
        let ref = ui.dayAyah
        let open = { actions.openDayAyah(Int(ref.surah), Int(ref.ayah)) }
        if let text = ui.dayAyahText {
            let name = home.ui.value.rows.first(where: { $0.number == ref.surah })?.name ?? "\u{2116} \(ref.surah)"
            DayAyahCard(surah: Int(ref.surah), ayah: Int(ref.ayah), surahName: name, text: text, onOpen: { Track.tap("today_open_3"); open() },
                        onListen: { Track.tap("today_day_ayah_listen"); home.listen(surah: Int(ref.surah), readAyah: Int(ref.ayah)) },
                        onTafsir: { Track.tap("today_day_ayah_tafsir"); open() })
        } else {
            link(.dayAyah, subtitle: "\(ref.surah):\(ref.ayah) · \(copy.today.cardHint(card: .dayAyah))", action: open)
        }
    }

    private func link(_ card: TodayCardId, subtitle: String, action: @escaping () -> Void) -> some View {
        QhCard(padding: QhSpacing.card) {
            LessonLinkRow(icon: TodayCardStyle.icon(card), title: copy.today.cardTitle(card: card), subtitle: subtitle, action: action)
        }
    }

    // MARK: Lesson (motion #2)

    @ViewBuilder private var lessonCard: some View {
        if let lesson = home.ui.value.lesson, LessonRowCard.fits(lesson) {
            LessonRowCard(card: lesson) { router.openLesson(zoomSource: reduced ? nil : QhZoomID.lesson) }
                .qhZoomSource(QhZoomID.lesson)
        } else if let lesson = home.ui.value.lesson {
            QhCard(padding: QhSpacing.card) {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    LessonCardView(card: lesson, home: home, listenOpen: $listenOpen, confirmResume: $confirmResume,
                                   zoomSourceID: QhZoomID.lessonCard)
                }
            }
            .qhZoomSource(QhZoomID.lessonCard)
        } else {
            Skeleton(shape: qh.shapes.lgShape).frame(height: 196)
        }
    }

    // MARK: Continue (motion #1)

    /// The same hero as the Quran tab (`ContinueRowView`): overline, Arabic surah name, page and ayah line, chevron and "Listen", plus
    /// the ayah where the person stopped (as on Android).
    @ViewBuilder private var continueCard: some View {
        if let item = home.ui.value.continueItem {
            ContinueGreenCard(item: item, arabic: ui.continueArabic) {
                actions.openReader(item, reduced ? nil : QhZoomID.continueReading)
            }
            .qhZoomSource(QhZoomID.continueReading)
        } else {
            Skeleton(shape: qh.shapes.lgShape).frame(height: 150)
        }
    }

    private func isPlaying(_ surah: Int32) -> Bool {
        guard let player = home.player.value else { return false }
        return player.surah == surah && player.isPlaying
    }
}

/// Edit-mode look of a card (mockup, motion #7): the card collapses into one row (tile, name, caption; the system handle is at the
/// right edge), wiggles by +-0.6 degrees (0.26 s and 0.30 s, each row with its own start) or, under Reduce Motion, gets a stroke frame;
/// a dark "-" at the top left removes it. The row does not react to taps while editing.
struct TodayEditChrome<Content: View>: View {
    let editing: Bool
    let index: Int
    let removeLabel: String
    let title: String
    let subtitle: String
    let icon: String
    let tile: EditTile
    let onRemove: (() -> Void)?
    @ViewBuilder var content: () -> Content

    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @State private var tilt = false
    @State private var visible = false

    var body: some View {
        let amplitude = 0.6
        Group {
            if editing {
                EditCollapsedRow(title: title, subtitle: subtitle, icon: icon, tile: tile)
            } else {
                content()
            }
        }
        .overlay {
            if editing && reduced {
                RoundedRectangle(cornerRadius: 22, style: .continuous)
                    .strokeBorder(qh.colors.primary.opacity(0.6), style: StrokeStyle(lineWidth: 2, dash: [6, 4]))
                    .allowsHitTesting(false)
            }
        }
        .overlay(alignment: .topLeading) {
            if editing, let onRemove {
                Button(action: onRemove) {
                    Image(systemName: "minus").font(.system(size: 12, weight: .bold)).foregroundStyle(qh.colors.bg)
                        .frame(width: 24, height: 24)
                        .background(qh.colors.ink, in: Circle())
                        .overlay(Circle().strokeBorder(qh.colors.bg, lineWidth: 2))
                        .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .offset(x: -18, y: -18)
                .accessibilityLabel(removeLabel)
                .transition(.scale.combined(with: .opacity))
            }
        }
        .rotationEffect(.degrees(editing && !reduced ? (tilt ? amplitude : -amplitude) : 0))
        // The wiggle repeats forever, so it runs only for a card that is on the screen (a lazy row that scrolls away stops it).
        .onAppear { visible = true }
        .onDisappear { visible = false }
        .onChange(of: editing && visible && !reduced, initial: true) { _, now in
            if now {
                let delay = Double(index % 5) * 0.06
                let period = index % 2 == 0 ? 0.26 : 0.30
                withAnimation(.easeInOut(duration: period).repeatForever(autoreverses: true).delay(delay)) { tilt = true }
            } else {
                withAnimation(nil) { tilt = false }
            }
        }
    }
}

/// The ayah of the day as the mockup draws it. The Arabic is never cut with an ellipsis.
struct DayAyahCard: View {
    let surah: Int
    let ayah: Int
    let surahName: String
    let text: DayAyahText
    let onOpen: () -> Void
    let onListen: () -> Void
    let onTafsir: () -> Void

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        let face = ReadingPrefs.shared.face
        let reference = "\(surahName) \u{00B7} \(surah):\(ayah)"
        let share = [text.arabic, text.translation, reference].compactMap { $0 }.joined(separator: "\n\n")
        MockSurface(padding: EdgeInsets(top: 16, leading: 18, bottom: 12, trailing: 18)) {
            Button(action: onOpen) {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    HStack(alignment: .firstTextBaseline) {
                        Text(copy.today.cardTitle(card: .dayAyah)).qhText({ $0.label }, color: { $0.gold })
                            .fontWeight(.bold).textCase(.uppercase).tracking(0.6)
                            .fixedSize(horizontal: false, vertical: true).accessibilityAddTraits(.isHeader)
                        Spacer(minLength: QhSpacing.x2)
                        Text(reference).qhText({ $0.callout }, color: { $0.inkSecondary }).qhTabular()
                    }
                    Text(QuranGlyphs.prepare(text.arabic, face: face))
                        .qhArabic(qh.type.quranBody(face, size: 26), color: qh.colors.ink)
                        .multilineTextAlignment(.leading)
                        .fixedSize(horizontal: false, vertical: true)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .environment(\.layoutDirection, .rightToLeft)
                    if let translation = text.translation {
                        WithCommentary(text: translation) {
                            Text($0).qhText({ $0.body }, color: { $0.inkSecondary })
                                .lineLimit(3)
                                .translationAlignment($0)
                        }
                    }
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            HStack(spacing: QhSpacing.x2) {
                pill(copy.feed.listen, icon: "play.fill", action: onListen)
                pill(copy.tafsir.title, icon: "text.book.closed", action: onTafsir)
                Spacer(minLength: 0)
                ShareLink(item: share) {
                    Image(systemName: "square.and.arrow.up").qhIcon(17, weight: .semibold, relativeTo: .body).foregroundStyle(qh.colors.primary)
                        .frame(width: 44, height: 44)
                }
                .trackTap("today_day_ayah_share")
                .accessibilityLabel(copy.feed.share)
            }
            .padding(.top, QhSpacing.x3)
        }
    }

    private func pill(_ title: String, icon: String, action: @escaping () -> Void) -> some View {
        Button(action: { QhHaptics.shared.perform(.tick); action() }) {
            HStack(spacing: 6) {
                Image(systemName: icon).qhIcon(13, weight: .semibold, relativeTo: .footnote).accessibilityHidden(true)
                Text(title).qhText({ $0.callout }, color: { $0.primary }).fontWeight(.semibold).lineLimit(1)
            }
            .foregroundStyle(qh.colors.primary)
            .padding(.horizontal, 14).frame(minHeight: 40)
            .background(qh.colors.primaryContainer, in: Capsule())
        }
        .buttonStyle(.plain)
    }
}
