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
    /// The intro sheet was answered with «Continue»: the listening view opens once the sheet is gone (presenting a full-screen cover
    /// while a sheet is still closing is dropped by SwiftUI, so the first «Listen» used to land back on the form).
    @State private var listenAfterIntro = false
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
                } else {
                    env.toaster.show(s.tarawihNotHeard, kind: .info)
                }
            }
        }
        .sheet(isPresented: $showIntro, onDismiss: {
            guard listenAfterIntro else { return }
            listenAfterIntro = false
            listening = true
        }) {
            VoiceIntroSheet(copy: t, bodyText: s.tarawihIntroBody, needsDownload: !VoiceEngineHost.shared.modelIsOnPhone) {
                VoiceIntro.markSeen()
                listenAfterIntro = true
                showIntro = false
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
                    // The night of Ramadan when the evening is one; otherwise (Shaaban, Eid) the count of the log.
                    nightRow(s, night, number: Self.ramadanNight(evening: night.day) ?? index + 1)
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
        // The night to plan: tonight's, or the next one when tonight's is already saved (in the morning, before noon).
        let evening = log.latest?.day == tonightEvening ? tonightEvening + 1 : tonightEvening
        let tonight = Self.ramadanNight(evening: evening)
        if let next = log.continuation {
            from = GoToPlace(surah: next.surah, ayah: next.ayah)
            to = Self.plannedEnd(from, night: tonight)
            presetDone = true
            return
        }
        let ramadanUi = ramadan.ui.value
        if let tonight {
            let start = TarawihNights.shared.plannedStart(night: Int32(tonight))
            from = GoToPlace(surah: Int(truncating: start.first!), ayah: Int(truncating: start.second!))
            to = Self.plannedEnd(from, night: tonight)
            presetDone = true
            return
        }
        if let last = IosUi.shared.uiPrefs.lastReadPosition.value, last.surah >= 1 {
            from = GoToPlace(surah: Int(last.surah), ayah: Int(truncating: last.ayahInSurah ?? 1))
        }
        to = from
        if ramadanUi.loaded { presetDone = true }
    }

    /// The evening tonight's prayer belongs to (`TarawihNights`: from noon to noon), over the plan's day (a debug build may move it).
    private var tonightEvening: Int {
        let today = Int(model.khatm.ui.value.today)
        let day = today > 0 ? today : Int(Date().timeIntervalSince1970 / 86_400)
        let now = Calendar.current.dateComponents([.hour, .minute], from: Date())
        return Int(TarawihNights.shared.eveningOf(epochDay: Int32(day), minuteOfDay: Int32((now.hour ?? 0) * 60 + (now.minute ?? 0))))
    }

    /// The night of Ramadan of [evening] (1...30), nil when that evening is not a night of Ramadan.
    static func ramadanNight(evening: Int) -> Int? {
        TarawihNights.shared.night(calendar: IosUi.shared.seasonCalendar, evening: Int32(evening)).map { Int(truncating: $0) }
    }

    /// Where a night that starts at [place] most likely ends: the end of the juz of [night], or of the juz the start is in.
    static func plannedEnd(_ place: GoToPlace, night: Int?) -> GoToPlace {
        let end = TarawihNights.shared.plannedEnd(fromSurah: Int32(place.surah), fromAyah: Int32(place.ayah),
                                                  night: night.map { KotlinInt(int: Int32($0)) })
        return GoToPlace(surah: Int(truncating: end.first!), ayah: Int(truncating: end.second!))
    }

    private func saveNight() {
        // Keyed by the evening, so a night saved after midnight stays the night of the evening before.
        let day = tonightEvening
        log.save(day: day, from: (from.surah, from.ayah), to: (to.surah, to.ayah), source: fromListening ? "voice" : "manual")
        QhHaptics.shared.perform(.success)
        env.toaster.show(copy.season.tarawihSavedToast, kind: .success)
        fromListening = false
        if let next = log.continuation {
            // The next night: the one after this evening's.
            from = GoToPlace(surah: next.surah, ayah: next.ayah)
            to = Self.plannedEnd(from, night: Self.ramadanNight(evening: day + 1))
        }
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
    /// Still looking for the place after a while: a hint on what helps (closer to the imam, a louder broadcast).
    @State private var slowToFind = false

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
            .qhReadableWidth(QhAdaptive.content)
        }
        .environment(\.colorScheme, .dark)
        .task {
            if listener.phase == .idle, let start = listener.pending { await listener.begin(surah: start.surah, ayah: start.ayah) }
        }
        .onDisappear { if listener.isBusy { listener.end() } }
        .task(id: listener.locating) {
            slowToFind = false
            guard listener.locating, (try? await Task.sleep(for: .seconds(Self.hintAfterSeconds))) != nil else { return }
            slowToFind = listener.locating
        }
        // The microphone never listens when the app is not in front: the night so far goes back to the screen to be checked. Only on
        // `.background`: the system's microphone prompt (and Control Center) make the scene `.inactive`, and closing then sent the
        // first «Listen» straight back to the form.
        .onChange(of: scenePhase) { _, phase in if phase == .background, listener.isBusy { onClose(listener.end()) } }
        .tint(c.primary)
    }

    static let hintAfterSeconds = 15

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
            Text(listener.locating ? season.tarawihLocating : season.tarawihListening).qhText({ $0.callout }, color: { _ in white.opacity(0.8) })
            if listener.locating, slowToFind {
                Text(season.tarawihLocatingHint).qhText({ $0.callout }, color: { _ in white.opacity(0.7) }).multilineTextAlignment(.center)
            }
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
