import ComposeApp
import SwiftUI

// "Check yourself by voice" in the reader's check mode (UX26-F): the microphone for the ayah being recalled, the gate (Hifz+ or one
// free check a day) and the dialogs it needs. Nothing is recorded and nothing is sent: the voice is processed on the phone.

/// The local epoch day (days since 1970-01-01 in the person's calendar), what `VoiceAllowance` counts in.
enum VoiceDay {
    static var today: Int64 {
        let now = Date()
        let offset = TimeInterval(TimeZone.current.secondsFromGMT(for: now))
        return Int64(((now.timeIntervalSince1970 + offset) / 86_400).rounded(.down))
    }
}

/// The free check of the day (one a day without Hifz+; IOS_PRO_PLAN §4, APP_SPEC §10). One door for every voice check, so the rule is in
/// one place: a check is spent when the first word is heard (`spend`), not when the microphone opens, and «Следить за чтением» never spends
/// it (it is free and unlimited).
@MainActor
enum VoiceLimit {
    private static var allowance: VoiceAllowance { IosUi.shared.voiceAllowance }

    /// The check of today may still be spent.
    static var canUse: Bool {
        #if DEBUG
        if lifted { return true }
        #endif
        return allowance.canUse(today: VoiceDay.today)
    }

    /// Spends today's check (nothing with Hifz+, nothing when the limit is lifted for QA).
    static func spend() {
        #if DEBUG
        if lifted { return }
        #endif
        allowance.use(today: VoiceDay.today)
    }

    #if DEBUG
    /// DEBUG QA and screenshots: `-qhVoiceUnlimited YES` lifts the limit (like `-qhPaywall` and `-qhDemoState`); the counter is not touched.
    static let lifted = UserDefaults.standard.bool(forKey: "qhVoiceUnlimited")
    #endif
}

extension ReaderRecall {
    private var plus: Bool { HifzPlusStore.shared.isPlus }

    /// The mic of the check controls under the ayah being recalled. Without Hifz+ it says first: "One check today, no subscription".
    func recallVoice(rv: ReaderVoiceCopy, copy: VoiceCopy) -> RecallVoice? {
        // No store, no Hifz+ entry point (the free daily check is part of it).
        guard HifzPlusStore.shared.isAvailable else { return nil }
        let locked = !plus && !VoiceLimit.canUse
        let engine = voice.session
        var control = RecallVoice(phase: voice.phase(locked: locked), copy: copy)
        control.shown = engine.shown
        control.total = engine.words.count
        control.level = engine.level
        control.summary = voice.summary
        control.note = plus ? nil : rv.freePerDay
        control.redWordHint = rv.redWordHint
        control.onStart = { [weak self] in self?.startVoice() }
        control.onStop = { [weak self] in guard let self else { return }; Task { await self.voice.finish() } }
        control.onCancel = { [weak self] in self?.voice.cancel() }
        control.onOpenSettings = {
            if let url = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(url) }
        }
        return control
    }

    /// The gate: Hifz+ or the free check of the day; the first time the sheet about privacy and the model comes first.
    func startVoice() {
        guard session?.current != nil else { return }
        if !plus, !VoiceLimit.canUse { voicePrompt = .paywall; return }
        guard VoiceIntro.seen else { voicePrompt = .intro; return }
        beginVoice()
    }

    /// After the intro, or at once when it was seen.
    func beginVoice() {
        guard let session, let current = session.current else { return }
        voicePrompt = nil
        // The recitation of the ayah being recalled replaces the reciter's audio.
        if listening { toggleListen() }
        let words = model.displays.first { $0.ayah == current.inSurah }?.wordCount ?? 0
        voiceCounted = false
        redWord = nil
        voice.begin(surah: model.number, inSurah: current.inSurah, position: session.index, wordCount: words)
    }

    /// The free check of the day is spent when the first word is heard (`voiceHeard`): a refused microphone, a model that is still
    /// downloading or a start that hears nothing do not cost it.
    func voiceHeard(_ shown: Int) {
        guard shown > 0, !voiceCounted else { return }
        voiceCounted = true
        if !plus { VoiceLimit.spend() }
    }

    func voicePhaseChanged(_ phase: VoiceSession.Phase) {
        switch phase {
        case .finished:
            // The check is over: open the ayah, the wrong words are red and the answer is suggested above the two buttons.
            if session?.revealed == false { reveal() }
        default:
            break
        }
    }

    /// "I read it right": the false mistake goes away and does not count.
    func clearRedWord() {
        guard let word = redWord else { return }
        redWord = nil
        voice.clear(word: word)
    }
}

/// The sheets and dialogs of the voice check: the first-time intro, the explanation of the limit before the paywall, the dialog of a red word.
struct ReaderVoiceHost: ViewModifier {
    @Environment(Copy.self) private var copy
    let recall: ReaderRecall?
    @State private var showPaywall = false

    func body(content: Content) -> some View {
        let rv = copy.readerVoice
        let voiceCopy = VoiceCopy.of(copy.language)
        content
            .onChange(of: recall?.voice.session.phase) { _, phase in
                if let phase { recall?.voicePhaseChanged(phase) }
            }
            .onChange(of: recall?.voice.session.shown) { _, shown in
                if let shown { recall?.voiceHeard(shown) }
            }
            .sheet(isPresented: Binding(get: { recall?.voicePrompt == .intro }, set: { if !$0, recall?.voicePrompt == .intro { recall?.voicePrompt = nil } })) {
                VoiceIntroSheet(copy: voiceCopy, lead: nil, needsDownload: !VoiceEngineHost.shared.modelIsOnPhone) {
                    VoiceIntro.markSeen()
                    recall?.beginVoice()
                }
            }
            // The daily check is used up: the explanation is a sheet of the app, not a system alert; «Подробнее о Hifz+» leads to the paywall.
            .hifzPlusLimitSheet(isPresented: Binding(get: { recall?.voicePrompt == .paywall },
                                                     set: { if !$0, recall?.voicePrompt == .paywall { recall?.voicePrompt = nil } }),
                                showPaywall: $showPaywall)
            .onChange(of: recall?.voicePrompt) { _, prompt in
                if prompt == .learnMore { recall?.voicePrompt = nil; showPaywall = true }
            }
            .fullScreenCover(isPresented: $showPaywall) { PaywallView() }
            .confirmationDialog(rv.markCorrect, isPresented: Binding(get: { recall?.redWord != nil }, set: { if !$0 { recall?.redWord = nil } }),
                                titleVisibility: .hidden) {
                Button(rv.markCorrect) { Track.tap("reader_mark_correct"); recall?.clearRedWord() }
                Button(voiceCopy.cancel, role: .cancel) { Track.tap("reader_cancel"); recall?.redWord = nil }
            }
    }
}

extension View {
    func readerVoiceHost(_ recall: ReaderRecall?) -> some View { modifier(ReaderVoiceHost(recall: recall)) }
}
