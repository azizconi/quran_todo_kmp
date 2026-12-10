import ComposeApp
import Observation
import SwiftUI

private func qhStatus(_ status: SurahTodoStatus?) -> QhStatus {
    switch status {
    case .some(.learning): return .learning
    case .some(.learned): return .learned
    default: return .notStarted
    }
}

/// "Meaning · N ayahs".
@MainActor private func subtitle(_ translated: String, _ ayahCount: Int32, _ copy: Copy) -> String {
    [translated, copy.home.ayahCount(n: ayahCount)].filter { !$0.isEmpty }.joined(separator: " · ")
}

/// What a screen reader says about the status of a row.
@MainActor private func stateText(_ status: SurahTodoStatus?, _ fraction: Float, _ copy: Copy) -> String {
    switch status {
    case .none: return copy.home.statusNotStarted
    case .some(.learned): return copy.home.statusLearned
    case .some(.learning):
        let percent = Int((fraction * 100).rounded())
        return percent <= 0 ? copy.home.statusLearning : copy.home.learningPercentPattern.replacingOccurrences(of: "{n}", with: String(percent))
    }
}

// MARK: - Lesson strip

/// What the strip needs to know: whether the Today tab is hidden and which goals are on. The Today view model is only made once Today
/// is hidden (the strip is the only reader of it here).
@MainActor
@Observable
private final class QuranStripModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.today() }
    let prefs = FlowState(IosUi.shared.todayPrefs.settings)
    private(set) var today: FlowState<TodayUi_>?

    func ensureToday() {
        if today == nil { today = FlowState(holder.vm.ui) }
    }
}

/// The thin «Урок на сегодня · 6 мин» row on top of the Quran tab, shown only while the Today tab is hidden and the goal Memorize is on
/// (rows from `QuranStrip`; the «Продолжить» row is the card under it). It opens the lesson; when the day is done it says
/// «готово» and opens «Заучивание».
struct QuranStripSection: View {
    let ui: HomeUi
    @LazyModel private var model = QuranStripModel()
    /// The banner carousel at the top of the tab (PROMO_BANNERS_PLAN).
    @LazyModel private var banner = BannerModel()
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy

    var body: some View {
        let hidden = !model.prefs.value.todayVisible
        // A VStack with a zero-height anchor, not a Group: an empty Group has no view to run `.task` on, so the Today model would
        // never be made and the strip would never appear.
        VStack(spacing: 0) {
            Color.clear.frame(height: 0)
            // The banners at the top of the tab (owner 2026-12-03).
            BannerCarousel(model: banner, place: "quran", onOpen: router.openBannerLink)
                .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x2)
            if hidden, let today = model.today?.value {
                let rows = QuranStrip.shared.of(continueItem: ui.continueItem, lessonCard: ui.lesson, goals: today.goals.enabled, todayVisible: false)
                ForEach(Array(rows.enumerated()), id: \.offset) { _, row in
                    if case let .lesson(lesson) = onEnum(of: row) {
                        LessonStripView(minutes: Int(lesson.minutes), done: lesson.done)
                            .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x2)
                    }
                }
            }
        }
        .task(id: hidden) { if hidden { model.ensureToday() } }
        .task(id: BannerModel.bindKey(copy.language)) { banner.bind(copy.language) }
    }
}

struct LessonStripView: View {
    let minutes: Int
    let done: Bool
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        let text = done ? copy.today.quranStripLessonDone : copy.today.quranStripLesson(minutes: Int32(minutes))
        QhCard(padding: 0, onTap: { Track.tap("home_tap");
            if done { router.push(.memorize, in: router.homeTab) } else { router.openLesson(zoomSource: QhZoomID.lessonStrip) }
        }) {
            HStack(spacing: QhSpacing.x2) {
                if done {
                    Image(systemName: "checkmark").qhIcon(14, weight: .bold).foregroundStyle(qh.colors.learned).accessibilityHidden(true)
                }
                Text(text).qhText({ $0.title2 }, color: { done ? $0.inkSecondary : $0.ink })
                    .frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: "chevron.forward").qhIcon(14, weight: .semibold).foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
            }
            .padding(.horizontal, QhSpacing.card).padding(.vertical, QhSpacing.x3)
            .frame(minHeight: QhSpacing.minTouch)
        }
        .qhZoomSource(QhZoomID.lessonStrip)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(text)
        .accessibilityAddTraits(.isButton)
    }
}

// MARK: - Continue

/// «Продолжить · Аль-Бакара 2:255» with the mushaf page under it: the row that returns the person to the place they stopped at. One tap on
/// the card opens the reader there; «Слушать» under it plays from there. For a person who never read anything it says where to start.
struct ContinueRowView: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize
    let item: ContinueUi
    let playing: Bool
    /// The ayah where the person stopped, in the reading face (Today shows it; the Quran tab does not).
    var arabicLine: String? = nil
    let onRead: () -> Void
    let onListen: () -> Void

    var body: some View {
        let position = item.isFresh
            ? [item.translatedName, copy.home.ayahCount(n: item.ayahCount)].filter { !$0.isEmpty }.joined(separator: " · ")
            : copy.home.ayahOf(ayah: item.ayah, total: item.ayahCount)
        let secondLine = item.isFresh || item.page <= 0 ? position : "\(copy.home.mushafPage(n: item.page)) · \(position)"
        // «Продолжить» is the overline and the place is the title, so the title never breaks after a dangling «Продолжить ·».
        let overline = item.isFresh ? copy.home.startWithFatiha : copy.home.continueLabel
        let title = item.isFresh ? item.name : "\(item.name) \(item.surah):\(item.ayah)"
        QhCard(style: .hero, padding: QhSpacing.cardLarge) {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                Button(action: onRead) {
                    // At accessibility sizes the Arabic name goes under the texts (full width) and the chevron is dropped.
                    let texts = VStack(alignment: .leading, spacing: QhSpacing.x1) {
                        Text(overline).qhText({ $0.label }, color: { $0.primary })
                            .fixedSize(horizontal: false, vertical: true)
                        Text(title).qhText({ $0.headline }).multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
                        Text(secondLine).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    let arabicName = Text(item.arabicName).qhArabic(qh.type.quranHeader(.amiri, size: 30), color: qh.colors.primary)
                    if typeSize.isAccessibilitySize {
                        VStack(alignment: .leading, spacing: QhSpacing.x2) {
                            texts.frame(maxWidth: .infinity, alignment: .leading)
                            if !item.arabicName.isEmpty { arabicName.fixedSize(horizontal: false, vertical: true) }
                        }
                        .contentShape(Rectangle())
                    } else {
                        HStack(alignment: .top, spacing: QhSpacing.x3) {
                            texts
                            Spacer(minLength: QhSpacing.x2)
                            if !item.arabicName.isEmpty { arabicName.fixedSize() }
                            Image(systemName: "chevron.forward").qhIcon(14, weight: .semibold).foregroundStyle(qh.colors.inkTertiary)
                                .padding(.top, QhSpacing.x1).accessibilityHidden(true)
                        }
                        .contentShape(Rectangle())
                    }
                }
                .buttonStyle(.plain)
                .disabled(!item.canOpen)
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(item.isFresh ? "\(title). \(secondLine)"
                                    : "\(copy.home.continuePlace(surahName: item.name, surah: item.surah, ayah: item.ayah)). \(secondLine)")
                .accessibilityAddTraits(.isButton)
                if let arabicLine, !item.isFresh {
                    let face = ReadingPrefs.shared.face
                    Button(action: onRead) {
                        Text(QuranGlyphs.prepare(arabicLine, face: face))
                            .qhArabic(qh.type.quranBody(face, size: 24), color: qh.colors.ink)
                            .multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)
                            // Under the right-to-left environment `.leading` is the right edge, where an Arabic line starts.
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .environment(\.layoutDirection, .rightToLeft)
                    }
                    .buttonStyle(.plain)
                    .disabled(!item.canOpen)
                }
                if !item.isFresh {
                    QhLinearProgress(progress: Double(item.progress), trackColor: qh.colors.surface.opacity(0.7))
                        .padding(.top, QhSpacing.x1)
                        .accessibilityHidden(true)
                }
                QhButton(playing ? copy.home.pause : copy.home.listen, variant: .tonal, size: .m,
                         icon: playing ? "waveform" : "headphones", fullWidth: true, action: onListen)
                    .padding(.top, QhSpacing.x3)
                    .accessibilityValue(playing ? copy.home.pause : "")
            }
        }
    }
}

// MARK: - Rows

/// The actions of a surah row. A swipe and a long press (context menu) offer the same set; VoiceOver has them as an action.
struct SurahActions {
    let listen: () -> Void
    let togglePin: () -> Void
    let setStatus: (SurahTarget) -> Void
    let openSheet: () -> Void
    /// "Similar places" of the surah; nil when it has none.
    var openSimilar: (() -> Void)?
}

/// The items of the context menu of a surah row.
struct SurahActionItems: View {
    @Environment(Copy.self) private var copy
    let row: SurahRowUi
    let actions: SurahActions

    var body: some View {
        let current = SurahStatusChange.shared.targetOf(status: SurahHifzStatus.from(row.status))
        Button(action: { Track.tap("home_listen"); actions.listen() }) { Label(copy.home.listenSurah, systemImage: "headphones") }
            .disabled(!row.canOpen)
        Button(action: { Track.tap("home_toggle_pin"); actions.togglePin() }) {
            Label(row.isPinned ? copy.home.unpin : copy.home.pin, systemImage: row.isPinned ? "pin.slash" : "pin")
        }
        if current != .learning {
            Button { Track.tap("home_set_status"); actions.setStatus(.learning) } label: { Label(copy.home.sheetLearning, systemImage: "circle.lefthalf.filled") }
        }
        if current != .known {
            Button { Track.tap("home_set_status_2"); actions.setStatus(.known) } label: { Label(copy.home.sheetKnown, systemImage: "checkmark.circle") }
        }
        if current != .notStarted {
            Button { Track.tap("home_set_status_3"); actions.setStatus(.notStarted) } label: { Label(copy.home.statusNotStarted, systemImage: "circle") }
        }
        if let openSimilar = actions.openSimilar {
            Button(action: { Track.tap("home_open_similar"); openSimilar() }) { Label(copy.similar.studyEntryTitle, systemImage: "circle.on.circle") }
        }
        Button(action: { Track.tap("home_open_sheet"); actions.openSheet() }) { Label(copy.home.sheetStatus, systemImage: "slider.horizontal.3") }
    }
}

struct SurahRowView: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    let row: SurahRowUi
    let celebrate: Int
    let actions: SurahActions
    let onOpen: () -> Void
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        let sub = subtitle(row.translatedName, row.ayahCount, copy)
        let stacked = typeSize.isAccessibilitySize
        HStack(spacing: 0) {
            // From AX1 the row is laid out in two lines: the badge and the name on top, the Arabic name under them (the columns side by side
            // take the width and break the Latin name in the middle of a word).
            let layout = stacked ? AnyLayout(VStackLayout(alignment: .leading, spacing: QhSpacing.x2)) : AnyLayout(HStackLayout(spacing: 14))
            layout {
              HStack(spacing: 14) {
                ZStack {
                    SurahNumberBadge(number: Int(row.number), status: qhStatus(row.status), learnedFraction: Double(row.learnedFraction), size: 40)
                    if celebrate != 0 { CelebrationBurst(trigger: celebrate, radius: 44, haptic: nil) }
                }
                .frame(width: 40, height: 40)
                VStack(alignment: .leading, spacing: 2) {
                    let nameLayout = stacked ? AnyLayout(VStackLayout(alignment: .leading, spacing: 4)) : AnyLayout(HStackLayout(spacing: 6))
                    nameLayout {
                        Text(row.name).qhText({ $0.title2 }).fixedSize(horizontal: false, vertical: true)
                        statusMark
                        if row.isPinned {
                            Image(systemName: "pin.fill").qhIcon(12, weight: .regular).foregroundStyle(qh.colors.gold)
                        }
                        if row.inPlan {
                            Text(copy.home.inPlan).qhText({ $0.label }, color: { $0.gold })
                                .padding(.horizontal, 8).padding(.vertical, 2)
                                .background(qh.colors.goldContainer, in: qh.shapes.full)
                        }
                    }
                    if !sub.isEmpty {
                        Text(sub).qhText({ $0.callout }, color: { $0.inkSecondary })
                    }
                }
                if !stacked { Spacer(minLength: QhSpacing.x2) }
              }
                if !row.arabicName.isEmpty {
                    Text(row.arabicName).qhArabic(qh.type.quranInline(.amiri), color: qh.colors.primary).lineLimit(stacked ? nil : 1)
                        .frame(maxWidth: stacked ? .infinity : nil, alignment: .leading)
                        .padding(.leading, stacked ? 40 + 14 : 0)
                }
            }
            .padding(.leading, QhSpacing.screen)
            .padding(.trailing, QhSpacing.screen)
            .padding(.vertical, QhSpacing.x3)
            .frame(maxWidth: .infinity, alignment: .leading)
            .contentShape(Rectangle())
            .pressable(scale: 0.985, action: onOpen)
            .disabled(!row.canOpen)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel([row.name, sub, row.isPinned ? copy.home.pinned : "", row.inPlan ? copy.home.inPlan : ""]
                .filter { !$0.isEmpty }.joined(separator: ", "))
            .accessibilityValue(stateText(row.status, row.learnedFraction, copy))
            .accessibilityHint(copy.home.open)
            .accessibilityAddTraits(.isButton)
            .accessibilityAction(named: Text(copy.home.sheetStatus)) { actions.openSheet() }
        }
    }

    /// The text mark after the name (mockup Quran): «✓ выучено» in green, «• учу» in amber; nothing for a surah not started.
    @ViewBuilder private var statusMark: some View {
        switch row.status {
        case .some(.learned):
            Text("\u{2713} \(copy.home.statusLearned.lowercased())").qhText({ $0.label }, color: { $0.learned })
        case .some(.learning):
            Text("\u{2022} \(copy.home.statusLearning.lowercased())").qhText({ $0.label }, color: { $0.learning })
        default:
            EmptyView()
        }
    }
}

struct JuzRowView: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    let row: JuzRowUi
    let onOpen: () -> Void
    let openSheet: () -> Void

    var body: some View {
        HStack(spacing: 14) {
            SurahNumberBadge(number: Int(row.juz), status: qhStatus(row.status), learnedFraction: Double(row.fraction), size: 40)
            VStack(alignment: .leading, spacing: 2) {
                // «Джуз 1» first, as on Android: the row must read as a juz, not as a surah range.
                Text(copy.known.juzFullTitle(juz: row.juz)).qhText({ $0.title2 }).fixedSize(horizontal: false, vertical: true)
                Text(row.subtitle).qhText({ $0.callout }, color: { $0.inkSecondary }).fixedSize(horizontal: false, vertical: true)
            }
            Spacer(minLength: QhSpacing.x2)
            if !row.arabicName.isEmpty {
                Text(row.arabicName).qhArabic(qh.type.quranInline(.amiri), color: qh.colors.primary).lineLimit(1)
            }
        }
        .padding(.horizontal, QhSpacing.screen)
        .padding(.vertical, QhSpacing.x3)
        .frame(maxWidth: .infinity, alignment: .leading)
        .pressable(scale: 0.985, action: onOpen)
        .disabled(!row.canOpen)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(copy.known.juzFullTitle(juz: row.juz)), \(row.subtitle)")
        .accessibilityAddTraits(.isButton)
        .accessibilityAction(named: Text(copy.known.juzStatus)) { openSheet() }
    }
}

/// The items of the context menu of a juz row (the sheet of the juz, «Знаю наизусть», «Читать»); VoiceOver has the sheet as an action.
struct JuzActionItems: View {
    @Environment(Copy.self) private var copy
    let row: JuzRowUi
    let openSheet: () -> Void

    var body: some View {
        // The menu's header names the juz («Джуз 1 · Алиф Лям Мим»), so it is clear that «Знаю наизусть» marks the whole juz (the range is in the row's preview).
        Section(copy.known.juzFullTitle(juz: row.juz)) {
            if row.coveredCount < row.ayahCount {
                Button {
                    Track.tap("juz_menu_known"); KnownMark.success()
                    IosUi.shared.known.markJuz(juz: row.juz, from: AnalyticsValues.shared.KNOWN_FROM_JUZ_SHEET)
                } label: { Label(copy.known.knownTitle, systemImage: "checkmark.circle") }
            }
            Button { Track.tap("juz_menu_sheet"); openSheet() } label: { Label(copy.known.juzStatus, systemImage: "slider.horizontal.3") }
        }
    }
}

/// "Al-Baqarah, ayah 255 - Open" for a query like `2:255`.
struct SmartResultCard: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    let result: SmartResultUi
    let onOpen: () -> Void

    var body: some View {
        QhCard(padding: QhSpacing.card, onTap: onOpen) {
            HStack(spacing: QhSpacing.x3) {
                SurahNumberBadge(number: Int(result.row.number), status: qhStatus(result.row.status),
                                 learnedFraction: Double(result.row.learnedFraction), size: 40)
                Text(copy.home.smartTitle(name: result.row.name, ayah: result.ayah)).qhText({ $0.title2 }).lineLimit(2)
                Spacer(minLength: QhSpacing.x2)
                Text(copy.home.smartOpen).qhText({ $0.callout.weight("SemiBold") }, color: { $0.primary })
                Image(systemName: "chevron.right").qhIcon(13, weight: .semibold).foregroundStyle(qh.colors.primary)
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(copy.home.smartTitle(name: result.row.name, ayah: result.ayah)), \(copy.home.smartOpen)")
        .accessibilityAddTraits(.isButton)
    }
}

/// "No result" / "no surah with this status".
struct ListEmptyState: View {
    @Environment(Copy.self) private var copy
    let searching: Bool
    let filter: SurahFilter
    /// What was typed and how to clear it: the search state names the query and has a "Clear" button.
    var query = ""
    var onClear: (() -> Void)?

    var body: some View {
        if searching {
            // A symbol, never a drawing, in search (decision 5).
            let q = query.trimmingCharacters(in: .whitespaces)
            QhStateView(screen: .search, kind: .empty, title: q.isEmpty ? nil : copy.state.searchEmpty(query: q), onAction: onClear)
        } else {
            filterEmpty
        }
    }

    private var filterEmpty: some View {
        let title: String
        let body: String
        if filter == .learning {
            (title, body) = (copy.home.emptyLearningTitle, copy.home.emptyLearningBody)
        } else {
            (title, body) = (copy.home.emptyLearnedTitle, copy.home.emptyLearnedBody)
        }
        return QhEmptyState(title: title, message: body)
    }
}
