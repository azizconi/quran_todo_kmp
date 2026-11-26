import ComposeApp
import Observation
import SwiftUI

/// "Taraweeh with me" (R3, docs/redesign/RAMADAN_AND_FEATURES_PLAN.md 2.2). Free: mark by hand what the imam read tonight (from an ayah
/// to an ayah), the nights add up, and a night can be added to the khatm over the mushaf. Hifz+ (beta, behind a switch): the
/// microphone follows the imam over the mushaf and fills the night by itself, to be checked and saved. Deep link: `quranhifz://tarawih`.
struct TarawihScreen: View {
    @Environment(Copy.self) private var copy
    @Environment(AppEnvironment.self) private var env
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @State private var model = TarawihModel()
    @State private var from: GoToPlace = GoToPlace(surah: 1, ayah: 1)
    @State private var to: GoToPlace = GoToPlace(surah: 1, ayah: 1)
    @State private var picking: Picking?
    @State private var listening = false
    @State private var showPaywall = false
    @State private var showIntro = false
    @State private var fromListening = false
    @AppStorage("qh.tarawih.listenBeta") private var listenBeta = false

    private enum Picking: Identifiable { case from, to; var id: Int { self == .from ? 0 : 1 } }
    private var store: HifzPlusStore { HifzPlusStore.shared }
    private var log: TarawihLog { TarawihLog.shared }

    var body: some View {
        let t = VoiceCopy.of(copy.language)
        ScrollView {
            VStack(alignment: .leading, spacing: QhSpacing.section) {
                header(t)
                markCard(t)
                nightsCard(t)
                listenCard(t)
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.top, QhSpacing.x2)
            .padding(.bottom, QhSpacing.x8)
        }
        .background(qh.colors.bg)
        .navigationTitle(t.tarawihTitle)
        .navigationBarTitleDisplayMode(.large)
        .qhNavigationStyle()
        .task { model.bind(toaster: env.toaster, copy: copy); preset() }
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
            }
        }
        .fullScreenCover(isPresented: $listening) {
            TarawihListeningView(listener: model.listener, copy: t, names: model.names, language: copy.language) { found in
                listening = false
                if let found {
                    from = GoToPlace(surah: found.from.surah, ayah: found.from.ayah)
                    to = GoToPlace(surah: found.to.surah, ayah: found.to.ayah)
                    fromListening = true
                }
            }
        }
        .fullScreenCover(isPresented: $showPaywall) { PaywallView() }
        .sheet(isPresented: $showIntro) {
            VoiceIntroSheet(copy: t, needsDownload: !VoiceEngineHost.shared.modelIsOnPhone) {
                VoiceIntro.markSeen()
                showIntro = false
                listening = true
            }
        }
    }

    // MARK: Parts

    private func header(_ t: VoiceCopy) -> some View {
        VStack(alignment: .leading, spacing: QhSpacing.x1) {
            Text(t.tarawihOverline).qhText({ $0.label }, color: { $0.gold })
            Text(t.tarawihLead).qhText({ $0.body }, color: { $0.inkSecondary })
        }
    }

    private func markCard(_ t: VoiceCopy) -> some View {
        QhCard {
            VStack(alignment: .leading, spacing: QhSpacing.x3) {
                if fromListening {
                    Text(t.tarawihAfterTitle).qhText({ $0.title2 })
                    Text(t.tarawihAfterBody).qhText({ $0.callout }, color: { $0.inkSecondary })
                } else {
                    Text(t.tarawihManualTitle).qhText({ $0.title2 })
                }
                placeRow(t.tarawihFrom, from) { picking = .from }
                placeRow(t.tarawihTo, to) { picking = .to }
                let pages = max(1, TarawihLog.page((to.surah, to.ayah)) - TarawihLog.page((from.surah, from.ayah)) + 1)
                Text(t.summary(range: rangeText, pages: pages)).qhText({ $0.callout }, color: { $0.inkSecondary })
                QhButton(fromListening ? t.tarawihUseThis : t.tarawihSave, size: .l, icon: "checkmark", fullWidth: true) { saveNight() }
                Text(t.tarawihFeedsKhatm).qhText({ $0.label }, color: { $0.inkSecondary })
            }
        }
    }

    private var rangeText: String {
        from.surah == to.surah ? (from.ayah == to.ayah ? "\(from.surah):\(from.ayah)" : "\(from.surah):\(from.ayah)–\(to.ayah)")
                               : "\(from.surah):\(from.ayah)–\(to.surah):\(to.ayah)"
    }

    private func placeRow(_ label: String, _ place: GoToPlace, action: @escaping () -> Void) -> some View {
        HStack {
            Text(label).qhText({ $0.callout }, color: { $0.inkSecondary })
            Spacer(minLength: QhSpacing.x2)
            Text("\(model.name(place.surah)) · \(place.ayah)").qhText({ $0.title2 }).lineLimit(1)
            Image(systemName: "chevron.right").font(.system(size: 12, weight: .semibold)).foregroundStyle(qh.colors.inkSecondary)
        }
        .padding(.horizontal, QhSpacing.x3)
        .frame(minHeight: QhSpacing.minTouch)
        .background(qh.colors.surfaceMuted, in: qh.shapes.mdShape)
        .pressable(shape: qh.shapes.mdShape, action: action)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(label): \(model.name(place.surah)), \(place.ayah)")
        .accessibilityAddTraits(.isButton)
    }

    private func nightsCard(_ t: VoiceCopy) -> some View {
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            QhSectionHeader(t.tarawihNights).padding(.horizontal, QhSpacing.x1)
            if log.nights.isEmpty {
                Text(t.tarawihNoNights).qhText({ $0.callout }, color: { $0.inkSecondary }).padding(.horizontal, QhSpacing.x1)
            } else {
                let ordered = Array(log.nights.reversed().enumerated())
                ForEach(Array(ordered.reversed()), id: \.element.id) { index, night in
                    nightRow(t, night, number: index + 1)
                }
            }
        }
    }

    private func nightRow(_ t: VoiceCopy, _ night: TarawihNight, number: Int) -> some View {
        let plan = model.khatm.ui.value.state
        return QhCard {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                HStack {
                    Text(t.night(number)).qhText({ $0.title2 })
                    if night.source == "voice" {
                        Image(systemName: "mic").font(.system(size: 12, weight: .semibold)).foregroundStyle(qh.colors.inkSecondary)
                            .accessibilityHidden(true)
                    }
                    Spacer(minLength: 0)
                }
                Text(t.summary(range: night.range, pages: night.pages)).qhText({ $0.callout }, color: { $0.inkSecondary })
                HStack(spacing: QhSpacing.x2) {
                    if plan != nil {
                        QhButton(t.tarawihMarkKhatm, variant: .tonal, size: .m, icon: "book") { model.khatm.vm.markUpTo(page: Int32(night.lastPage)) }
                    } else {
                        Text(t.tarawihNoKhatm).qhText({ $0.label }, color: { $0.inkSecondary })
                    }
                    Spacer(minLength: 0)
                    Text(t.tarawihDelete).qhText({ $0.label }, color: { $0.due })
                        .padding(.horizontal, QhSpacing.x2)
                        .frame(minHeight: QhSpacing.minTouch)
                        .pressable(shape: Capsule()) { log.delete(day: night.day) }
                        .accessibilityLabel(t.tarawihDelete)
                }
            }
        }
    }

    private func listenCard(_ t: VoiceCopy) -> some View {
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            QhSectionHeader(t.tarawihListenTitle).padding(.horizontal, QhSpacing.x1)
            QhCard {
                VStack(alignment: .leading, spacing: QhSpacing.x3) {
                    Toggle(isOn: $listenBeta) {
                        VStack(alignment: .leading, spacing: 2) {
                            HStack(spacing: QhSpacing.x1) {
                                Text(t.tarawihBetaSwitch).qhText({ $0.title2 })
                                Text(t.tarawihBeta).qhText({ $0.label }, color: { $0.gold })
                            }
                            Text(t.tarawihBetaSwitchNote).qhText({ $0.label }, color: { $0.inkSecondary })
                        }
                    }
                    if listenBeta {
                        Text(t.tarawihListenBody).qhText({ $0.callout }, color: { $0.inkSecondary })
                        Text(t.tarawihBetaNote).qhText({ $0.label }, color: { $0.inkSecondary })
                        QhButton(t.tarawihListenStart + (store.isPlus ? "" : " · " + t.plusBadge), size: .l, icon: store.isPlus ? "mic" : "lock",
                                 fullWidth: true) { startListening(t) }
                        Text(t.tarawihScreenOn).qhText({ $0.label }, color: { $0.inkSecondary })
                    }
                }
            }
        }
    }

    // MARK: Actions

    /// The night starts where the last one ended; the first time, where the person last read.
    private func preset() {
        guard !fromListening else { return }
        if let next = log.continuation {
            from = GoToPlace(surah: next.surah, ayah: next.ayah)
        } else if let last = IosUi.shared.uiPrefs.lastReadPosition.value, last.surah >= 1 {
            from = GoToPlace(surah: Int(last.surah), ayah: Int(truncating: last.ayahInSurah ?? 1))
        }
        to = from
    }

    private func saveNight() {
        let today = Int(model.khatm.ui.value.today)
        let day = today > 0 ? today : Int(Date().timeIntervalSince1970 / 86_400)
        log.save(day: day, from: (from.surah, from.ayah), to: (to.surah, to.ayah), source: fromListening ? "voice" : "manual")
        QhHaptics.shared.perform(.success)
        env.toaster.show(VoiceCopy.of(copy.language).tarawihSavedToast, kind: .success)
        fromListening = false
        if let next = log.continuation { from = GoToPlace(surah: next.surah, ayah: next.ayah); to = from }
    }

    private func startListening(_ t: VoiceCopy) {
        // The engine of "Listen to the imam" is a Hifz+ feature: without it the button opens the paywall.
        guard store.isPlus else { showPaywall = true; return }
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

    func bind(toaster: Toaster, copy: Copy) {
        guard !bound else { return }
        bound = true
        khatm.bind(toaster: toaster, copy: copy)
    }

    func name(_ surah: Int) -> String { names.value[KotlinInt(int: Int32(surah))]?.transliteration ?? "\(surah)" }
    func arabic(_ surah: Int) -> String { names.value[KotlinInt(int: Int32(surah))]?.arabic ?? "" }

    func rows() -> [GoToSurahRow] {
        (1...114).map { GoToSurahRow(number: $0, name: name($0), alternatives: [], arabic: arabic($0)) }
    }
}

/// The screen while the app listens to the imam: dark, big, quiet. The place being read is large; the ayahs reached so far are counted.
private struct TarawihListeningView: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let listener: TarawihListener
    let copy: VoiceCopy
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
                QhButton(copy.tarawihListenStop, size: .l, icon: "checkmark", fullWidth: true) { onClose(listener.end()) }
                Text(copy.tarawihScreenOn).qhText({ $0.label }, color: { _ in .white.opacity(0.6) })
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.bottom, QhSpacing.x4)
        }
        .environment(\.colorScheme, .dark)
        .task {
            if listener.phase == .idle, let start = listener.pending { await listener.begin(surah: start.surah, ayah: start.ayah) }
        }
        .onDisappear { if listener.isBusy { listener.end() } }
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
            Text(copy.tarawihListening).qhText({ $0.callout }, color: { _ in white.opacity(0.8) })
            if let current = listener.current {
                let name = names.value[KotlinInt(int: Int32(current.surah))]
                Text(name?.arabic ?? "").font(.system(size: 44)).foregroundStyle(white).multilineTextAlignment(.center)
                Text(copy.place(surah: name?.transliteration ?? "\(current.surah)", ayah: current.ayah))
                    .qhText({ $0.headline }, color: { _ in white }).multilineTextAlignment(.center)
            }
            if let last = listener.lastDone, let start = listener.start {
                Text(copy.readSoFar(rangeText(start, last))).qhText({ $0.callout }, color: { _ in white.opacity(0.8) })
            }
        case .interrupted:
            Text(copy.interrupted).qhText({ $0.callout }, color: { _ in white.opacity(0.8) }).multilineTextAlignment(.center)
        case .denied:
            Text(copy.deniedTitle).qhText({ $0.title2 }, color: { _ in white })
            Text(copy.deniedBody).qhText({ $0.callout }, color: { _ in white.opacity(0.8) }).multilineTextAlignment(.center)
            QhButton(copy.openSettings, variant: .tonal, size: .m, icon: "gearshape") {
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
