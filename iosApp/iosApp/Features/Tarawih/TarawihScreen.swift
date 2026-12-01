import ComposeApp
import Observation
import SwiftUI

/// "Taraweeh with me" (R3, docs/redesign/RAMADAN_AND_FEATURES_PLAN.md 2.2; UX26-I: a native `Form`). The first line says what it is. Free:
/// mark by hand what the imam read tonight (from an ayah to an ayah), the nights add up, and a night can be added to the khatm over the
/// mushaf. Free as well: «Слушать имама», shown straight away with the label «Бета» and its honest note; the microphone follows the imam over the
/// mushaf and fills the night by itself, to be checked and saved. Deep link: `quranhifz://tarawih`. The first time the person opens it, the
/// intro of the feature rises (it depends on the imam's reading, which a screen cannot explain by itself).
struct TarawihScreen: View {
    @Environment(Copy.self) private var copy
    @Environment(AppEnvironment.self) private var env
    @Environment(\.qh) private var qh
    @LazyModel private var model = TarawihModel()
    @State private var from: GoToPlace = GoToPlace(surah: 1, ayah: 1)
    @State private var to: GoToPlace = GoToPlace(surah: 1, ayah: 1)
    @State private var picking: Picking?
    @State private var listening = false
    @State private var showIntro = false
    @State private var fromListening = false
    @LazyModel private var ramadan = RamadanModel()
    /// The range was set from the log, the night of Ramadan or by hand, so a late load does not move it again.
    @State private var presetDone = false
    /// The night just deleted, for the one bar of "Undo" of the screen (movement no. 29); it is kept on the phone, so undo saves it again.
    @State private var removedNight: TarawihNight?

    private enum Picking: Identifiable { case from, to; var id: Int { self == .from ? 0 : 1 } }
    private var log: TarawihLog { TarawihLog.shared }

    var body: some View {
        let t = VoiceCopy.of(copy.language)
        let s = copy.season
        Form {
            markSection(s)
            nightsSection(s)
            listenSection(s)
        }
        .qhSettingsForm()
        .navigationTitle(s.tarawihTitle)
        .navigationBarTitleDisplayMode(.inline)
        .featureHowItWorks(.tarawih, icon: "moon")
        .qhUndoBar(message: removedNight == nil ? nil : copy.state.undoRemoved(kind: .tarawihNight), actionTitle: copy.state.undo) {
            guard let night = removedNight else { return }
            UndoTelemetry.restored(.tarawihNight)
            withQhAnimation(QhMotion.snappy) {
                log.save(day: night.day, from: (night.fromSurah, night.fromAyah), to: (night.toSurah, night.toAyah), source: night.source)
                removedNight = nil
            }
        }
        .task(id: removedNight?.day) {
            // Ten seconds; with VoiceOver the bar stays until the next action.
            guard removedNight != nil, !UIAccessibility.isVoiceOverRunning else { return }
            guard (try? await Task.sleep(for: .seconds(10))) != nil else { return }
            withQhAnimation(QhMotion.snappy) { removedNight = nil }
        }
        .task { model.bind(toaster: env.toaster, copy: copy); preset() }
        .onChange(of: ramadan.ui.value.loaded) { preset() }
        .sheet(item: $picking) { which in
            GoToSheetContent(surahs: model.rows(), currentSurah: (which == .from ? from : to).surah) { surah, ayah in
                let place = GoToPlace(surah: surah, ayah: ayah)
                if which == .from {
                    from = place
                    if (to.surah, to.ayah) < (from.surah, from.ayah) { to = place }
                } else {
                    to = (place.surah, place.ayah) < (from.surah, from.ayah) ? from : place
                }
                fromListening = false
                presetDone = true
            }
        }
        .fullScreenCover(isPresented: $listening) {
            TarawihListeningView(listener: model.listener, copy: t, season: s, names: model.names, language: copy.language) { found in
                listening = false
                if let found {
                    from = GoToPlace(surah: found.from.surah, ayah: found.from.ayah)
                    to = GoToPlace(surah: found.to.surah, ayah: found.to.ayah)
                    fromListening = true
                }
            }
        }
        .sheet(isPresented: $showIntro) {
            VoiceIntroSheet(copy: t, needsDownload: !VoiceEngineHost.shared.modelIsOnPhone) {
                VoiceIntro.markSeen()
                showIntro = false
                listening = true
            }
        }
    }

    // MARK: Parts

    private func markSection(_ s: SeasonUiCopy) -> some View {
        let pages = max(1, TarawihLog.page((to.surah, to.ayah)) - TarawihLog.page((from.surah, from.ayah)) + 1)
        return Section {
            placeRow(s.tarawihFrom, from) { Track.tap("tarawih_pick_from"); picking = .from }
            placeRow(s.tarawihTo, to) { Track.tap("tarawih_pick_to"); picking = .to }
            Text(s.tarawihSummary(range: rangeText, pages: Int32(pages))).qhText({ $0.callout }, color: { $0.inkSecondary })
            QhButton(fromListening ? s.tarawihUseThis : s.tarawihSave, size: .l, icon: "checkmark", fullWidth: true) { Track.tap("tarawih_save_night"); saveNight() }
                .listRowInsets(EdgeInsets(top: QhSpacing.x2, leading: QhSpacing.x3, bottom: QhSpacing.x2, trailing: QhSpacing.x3))
        } header: {
            Text(fromListening ? s.tarawihAfterTitle : s.tarawihManualTitle).textCase(nil)
        } footer: {
            Text(fromListening ? s.tarawihAfterBody : s.tarawihFeedsKhatm)
        }.qhRows()
    }

    private var rangeText: String {
        from.surah == to.surah ? (from.ayah == to.ayah ? "\(from.surah):\(from.ayah)" : "\(from.surah):\(from.ayah)–\(to.ayah)")
                               : "\(from.surah):\(from.ayah)–\(to.surah):\(to.ayah)"
    }

    private func placeRow(_ label: String, _ place: GoToPlace, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            LabeledContent(label) {
                HStack(spacing: QhSpacing.x1) {
                    Text("\(model.name(place.surah)) · \(place.ayah)").qhText({ $0.title2 })
                    Image(systemName: "chevron.right").font(.system(size: 12, weight: .semibold)).foregroundStyle(qh.colors.inkSecondary)
                        .accessibilityHidden(true)
                }
            }
            .frame(minHeight: QhSpacing.minTouch)
        }
        .buttonStyle(.plain)
        .accessibilityLabel("\(label): \(model.name(place.surah)), \(place.ayah)")
    }

    private func nightsSection(_ s: SeasonUiCopy) -> some View {
        Section {
            if log.nights.isEmpty {
                // The empty state teaches: what to do after the prayer, and the button above does it.
                Text(s.tarawihNoNights).qhText({ $0.callout }, color: { $0.inkSecondary })
            } else {
                let ordered = Array(log.nights.reversed().enumerated())
                ForEach(Array(ordered.reversed()), id: \.element.id) { index, night in
                    nightRow(s, night, number: index + 1)
                        .transition(.move(edge: .trailing).combined(with: .opacity))
                }
            }
        } header: {
            Text(s.tarawihNights).textCase(nil)
        }.qhRows()
    }

    private func nightRow(_ s: SeasonUiCopy, _ night: TarawihNight, number: Int) -> some View {
        let plan = model.khatm.ui.value.state
        return VStack(alignment: .leading, spacing: QhSpacing.x2) {
            HStack {
                Text(s.tarawihNight(n: Int32(number))).qhText({ $0.title2 })
                if night.source == "voice" {
                    Image(systemName: "mic").font(.system(size: 12, weight: .semibold)).foregroundStyle(qh.colors.inkSecondary)
                        .accessibilityHidden(true)
                }
                Spacer(minLength: 0)
            }
            Text(s.tarawihSummary(range: night.range, pages: Int32(night.pages))).qhText({ $0.callout }, color: { $0.inkSecondary })
            if plan == nil { Text(s.tarawihNoKhatm).qhText({ $0.label }, color: { $0.inkSecondary }) }
            ViewThatFits(in: .horizontal) {
                HStack(spacing: QhSpacing.x2) { nightButtons(s, night, hasPlan: plan != nil) }
                VStack(alignment: .leading, spacing: QhSpacing.x1) { nightButtons(s, night, hasPlan: plan != nil) }
            }
        }
        .padding(.vertical, QhSpacing.x1)
    }

    @ViewBuilder
    private func nightButtons(_ s: SeasonUiCopy, _ night: TarawihNight, hasPlan: Bool) -> some View {
        if hasPlan {
            Button { Track.tap("tarawih_mark_up_to"); model.khatm.vm.markUpTo(page: Int32(night.lastPage)) } label: {
                Label(s.tarawihMarkKhatm, systemImage: "book").frame(minHeight: QhSpacing.minTouch)
            }
            .buttonStyle(.borderless)
        }
        Button(role: .destructive) { Track.tap("tarawih_delete_night"); deleteNight(night) } label: {
            Label(s.tarawihDelete, systemImage: "trash").frame(minHeight: QhSpacing.minTouch)
        }
        .buttonStyle(.borderless)
    }

    /// «Слушать имама» is shown straight away (no hidden switch), with its label «Бета» and the honest note. Free: all of Ramadan is.
    private func listenSection(_ s: SeasonUiCopy) -> some View {
        Section {
            Text(s.tarawihListenBody).qhText({ $0.callout }, color: { $0.inkSecondary })
            QhButton(s.tarawihListenStart, size: .l, icon: "mic", fullWidth: true) { Track.tap("tarawih_listen_start"); startListening() }
                .listRowInsets(EdgeInsets(top: QhSpacing.x2, leading: QhSpacing.x3, bottom: QhSpacing.x2, trailing: QhSpacing.x3))
        } header: {
            HStack(spacing: QhSpacing.x2) {
                Text(s.tarawihListenTitle)
                Text(s.tarawihBeta).qhText({ $0.overline }, color: { $0.gold })
            }
            .textCase(nil)
        } footer: {
            VStack(alignment: .leading, spacing: QhSpacing.x1) {
                Text(s.tarawihBetaNote)
                Text(s.tarawihScreenOn)
            }
        }.qhRows()
    }

    // MARK: Actions

    private func deleteNight(_ night: TarawihNight) {
        QhHaptics.shared.perform(.tick)
        UndoTelemetry.deleted(.tarawihNight, source: "edit")
        withQhAnimation(QhMotion.snappy) {
            log.delete(day: night.day)
            removedNight = night
        }
    }

    /// The night starts where the last one ended; otherwise, in Ramadan, it is the juz of tonight; otherwise where the person last
    /// read. Called again once the Ramadan state has loaded.
    private func preset() {
        guard !fromListening, !presetDone else { return }
        if let next = log.continuation {
            from = GoToPlace(surah: next.surah, ayah: next.ayah)
            to = Self.endOfJuzStartingAt(from) ?? from
            presetDone = true
            return
        }
        let ramadanUi = ramadan.ui.value
        if ramadanUi.loaded, let juz = Self.juzOfTonight(ramadanUi, hour: Calendar.current.component(.hour, from: Date())) {
            let range = JuzIndex.shared.range(juz: Int32(juz))
            from = GoToPlace(surah: Int(range.startSurah), ayah: Int(range.startAyah))
            to = GoToPlace(surah: Int(range.endSurah), ayah: Int(range.endAyah))
            presetDone = true
            return
        }
        if let last = IosUi.shared.uiPrefs.lastReadPosition.value, last.surah >= 1 {
            from = GoToPlace(surah: Int(last.surah), ayah: Int(truncating: last.ayahInSurah ?? 1))
        }
        to = from
        if ramadanUi.loaded { presetDone = true }
    }

    /// One juz a night: the first tarawih is on the eve of 1 Ramadan (juz 1), so from midday of day N it is night N + 1. Nil outside
    /// Ramadan and after the 30th night.
    static func juzOfTonight(_ ui: RamadanUi, hour: Int) -> Int? {
        switch ui.phase {
        case .before: return ui.daysUntil == 1 && hour >= 12 ? 1 : nil
        case .during:
            let night = Int(ui.day) + (hour >= 12 ? 1 : 0)
            return night <= 30 ? night : nil
        default: return nil
        }
    }

    /// The last ayah of the juz when [place] is the first ayah of a juz (a night that ended on a juz boundary goes on with the next).
    static func endOfJuzStartingAt(_ place: GoToPlace) -> GoToPlace? {
        let juz = JuzIndex.shared.juzOf(surah: Int32(place.surah), ayah: Int32(place.ayah))
        let range = JuzIndex.shared.range(juz: juz)
        guard Int(range.startSurah) == place.surah, Int(range.startAyah) == place.ayah else { return nil }
        return GoToPlace(surah: Int(range.endSurah), ayah: Int(range.endAyah))
    }

    private func saveNight() {
        let today = Int(model.khatm.ui.value.today)
        let day = today > 0 ? today : Int(Date().timeIntervalSince1970 / 86_400)
        log.save(day: day, from: (from.surah, from.ayah), to: (to.surah, to.ayah), source: fromListening ? "voice" : "manual")
        QhHaptics.shared.perform(.success)
        env.toaster.show(copy.season.tarawihSavedToast, kind: .success)
        fromListening = false
        if let next = log.continuation { from = GoToPlace(surah: next.surah, ayah: next.ayah); to = Self.endOfJuzStartingAt(from) ?? from }
    }

    private func startListening() {
        model.listener.prepare(surah: from.surah, ayah: from.ayah)
        guard VoiceIntro.seen else { showIntro = true; return }
        listening = true
    }
}

/// A place in the Quran for the pickers.
struct GoToPlace: Equatable {
    var surah: Int
    var ayah: Int
}

@MainActor
@Observable
final class TarawihModel {
    @ObservationIgnored private var bound = false
    let names = FlowState(IosUi.shared.surahViewModel.chapterNames)
    let khatm = KhatmModel()
    let listener = TarawihListener()

    /// The names in the app language ("Аль-Фатиха" in Russian), as the season screens show them; empty until loaded.
    private(set) var localNames: [String] = []

    func bind(toaster: Toaster, copy: Copy) {
        guard !bound else { return }
        bound = true
        khatm.bind(toaster: toaster, copy: copy)
        let language = copy.language
        Task { @MainActor in
            if let list = try? await IosUi.shared.seasonNames.list(language: language) { localNames = list }
        }
    }

    func name(_ surah: Int) -> String {
        if localNames.indices.contains(surah - 1) { return localNames[surah - 1] }
        return names.value[KotlinInt(int: Int32(surah))]?.transliteration ?? "\(surah)"
    }
    func arabic(_ surah: Int) -> String { names.value[KotlinInt(int: Int32(surah))]?.arabic ?? "" }

    func rows() -> [GoToSurahRow] {
        (1...114).map { GoToSurahRow(number: $0, name: name($0), alternatives: [], arabic: arabic($0)) }
    }
}

/// The screen while the app listens to the imam: dark, big, quiet. The place being read is large; the ayahs reached so far are counted.
private struct TarawihListeningView: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.scenePhase) private var scenePhase
    let listener: TarawihListener
    let copy: VoiceCopy
    let season: SeasonUiCopy
    let names: FlowState<[KotlinInt: ChapterNameModel]>
    let language: AppLanguage
    let onClose: (((from: (surah: Int, ayah: Int), to: (surah: Int, ayah: Int))?) -> Void)

    var body: some View {
        let c = qh.colors
        ZStack {
            Color.black.ignoresSafeArea()
            VStack(spacing: QhSpacing.x4) {
                Spacer()
                content
                Spacer()
                QhButton(season.tarawihListenStop, size: .l, icon: "checkmark", fullWidth: true) { onClose(listener.end()) }
                Text(season.tarawihScreenOn).qhText({ $0.label }, color: { _ in .white.opacity(0.6) })
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.bottom, QhSpacing.x4)
        }
        .environment(\.colorScheme, .dark)
        .task {
            if listener.phase == .idle, let start = listener.pending { await listener.begin(surah: start.surah, ayah: start.ayah) }
        }
        .onDisappear { if listener.isBusy { listener.end() } }
        // The microphone never listens when the app is not in front: the night so far goes back to the screen to be checked.
        .onChange(of: scenePhase) { _, phase in if phase != .active, listener.isBusy { onClose(listener.end()) } }
        .tint(c.primary)
    }

    @ViewBuilder
    private var content: some View {
        let white = Color.white
        switch listener.phase {
        case .idle, .preparing:
            ProgressView().tint(white)
            Text(VoiceEngineHost.shared.downloadProgress.map { copy.downloading(Int(($0 * 100).rounded())) } ?? copy.preparing)
                .qhText({ $0.callout }, color: { _ in white.opacity(0.8) })
        case .listening:
            Image(systemName: "mic.fill").font(.system(size: 28, weight: .semibold)).foregroundStyle(white.opacity(0.9))
                .scaleEffect(reduced ? 1 : 1 + CGFloat(listener.level) * 0.3)
                .animation(reduced ? nil : .easeOut(duration: 0.18), value: listener.level)
            Text(listener.locating ? copy.locating : season.tarawihListening).qhText({ $0.callout }, color: { _ in white.opacity(0.8) })
            if !listener.locating, let current = listener.current {
                let name = names.value[KotlinInt(int: Int32(current.surah))]
                Text(name?.arabic ?? "").font(.system(size: 44)).foregroundStyle(white).multilineTextAlignment(.center)
                Text(season.tarawihPlace(surah: name?.transliteration ?? "\(current.surah)", ayah: Int32(current.ayah)))
                    .qhText({ $0.headline }, color: { _ in white }).multilineTextAlignment(.center)
            }
            if !listener.locating, let last = listener.lastDone, let start = listener.start {
                Text(season.tarawihReadSoFar(range: rangeText(start, last))).qhText({ $0.callout }, color: { _ in white.opacity(0.8) })
            }
        case .interrupted:
            Text(copy.interrupted).qhText({ $0.callout }, color: { _ in white.opacity(0.8) }).multilineTextAlignment(.center)
        case .denied:
            Text(copy.deniedTitle).qhText({ $0.title2 }, color: { _ in white })
            Text(copy.deniedBody).qhText({ $0.callout }, color: { _ in white.opacity(0.8) }).multilineTextAlignment(.center)
            QhButton(copy.openSettings, variant: .tonal, size: .m, icon: "gearshape") { Track.tap("tarawih_open_settings");
                if let url = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(url) }
            }
        case .failed:
            Text(copy.failed).qhText({ $0.callout }, color: { _ in white.opacity(0.8) }).multilineTextAlignment(.center)
        }
    }

    private func rangeText(_ a: (surah: Int, ayah: Int), _ b: (surah: Int, ayah: Int)) -> String {
        a.surah == b.surah ? (a.ayah == b.ayah ? "\(a.surah):\(a.ayah)" : "\(a.surah):\(a.ayah)–\(b.ayah)") : "\(a.surah):\(a.ayah)–\(b.surah):\(b.ayah)"
    }
}
