import ComposeApp
import SwiftUI

/// "Recall" of a card, new or repeated (`LessonRecall.kt`): the hidden passage, ayah by ayah, with its controls in one bar pinned to the
/// bottom. The step row, the surah and the hint scroll with the ayahs. There is one grading: after the last ayah the grade of the passage
/// is the one the answers give and the bar shows it with "Change" (the grade sheet, for a manual choice) and "Next", which writes it.
/// Nothing opens by itself, and nothing is timed.
struct RecallStage: View {
    let model: LessonModel
    let work: LessonUiWorking
    @Environment(Copy.self) private var copy
    @State private var host = RecallHostBridge(copy: .en)
    @State private var gradeOpen = false
    @State private var override: RecallResult?
    @State private var voice = LessonVoice()
    @State private var showPaywall = false
    @State private var showIntro = false
    private var store: HifzPlusStore { HifzPlusStore.shared }
    private var allowance: VoiceAllowance { IosUi.shared.voiceAllowance }
    private var today: Int64 { Int64(LessonToday.epochDay) }

    var body: some View {
        let c = copy.lessonCopy
        let key = work.card.key
        let kSession = work.progress.recall
        let session = kSession.map { HifzSession($0) }
        let hint = HifzHintMode(model.hintMode.value)
        let listening = model.listeningCurrent.value.boolValue
        let saving = model.isSaving.value.boolValue
        let result: RecallResult? = session.flatMap { s in
            s.finished ? (override ?? RecallResult(grade: s.suggestedGrade, hard: s.hardAyahs)) : nil
        }
        let review = work.card as? LessonCardReview
        let stage = review?.item.stage
        let returnDays: Int? = result.flatMap { ComposeApp.RecallGrading.shared.returnDays(stage: stage, grade: $0.grade.kotlin) }.map { Int(truncating: $0) }
        let range = work.card.range
        let title = "\(model.surahTitle(Int(range.surah), language: copy.language)) · \(c.range(start: range.startAyah, end: range.endAyah))"
        let hard = Set((review?.item.hardAyahs ?? []).map { Int(truncating: $0) })
        let displays = model.displays(for: work)
        let voiceCopy = VoiceCopy.of(copy.language)
        let recallVoice = makeVoice(voiceCopy, session: session, displays: displays, surah: Int(range.surah))
        // Before the person starts: the free limit is said, never after.
        let voiceNote: String? = recallVoice == nil || store.isPlus ? nil : (allowance.canUse(today: today) ? c.voiceFreePerDay : c.voiceUsedUp)
        let header = AnyView(
            VStack(alignment: .leading, spacing: 0) {
                if work.card is LessonCardNew { StepRow(model: model, work: work) }
                PassageHeader(model: model, work: work, overline: review.map { ReviewCard.overline($0, copy: copy) })
                PhaseHint(model: model, text: c.recallStepHint, showsChip: false)
            }
        )
        Group {
            if session != nil {
                RecallPassage(host: host, ayahs: displays, face: LessonArabic.face, readingSize: LessonArabic.lessonSize,
                              hard: hard, compact: true, voice: voice.overlay, header: header) { Color.clear.frame(height: QhSpacing.x2) }
                    .safeAreaInset(edge: .bottom, spacing: 0) {
                        RecallBottomBar(
                            host: host, result: result, returnDays: returnDays,
                            onChange: { gradeOpen = true },
                            nextLabel: c.next,
                            onNext: { if let result { model.vm.submit(card: work.card, grade: result.grade.kotlin, hard: Set(result.hard.map { KotlinInt(int: Int32($0)) })) } },
                            saving: saving,
                            voice: recallVoice,
                            voiceNote: voiceNote
                        )
                    }
            } else {
                PassageLoading()
            }
        }
        .onAppear { configure(host, key: key) }
        .onChange(of: copy.language, initial: true) { _, _ in host.copy = RecallCopy(copy.hifzKotlinCopy, hints: copy.hintsCopy) }
        .onChange(of: session, initial: true) { _, next in host.apply(session: next) }
        .onChange(of: hint, initial: true) { _, next in host.hintMode = next }
        .onChange(of: listening, initial: true) { _, next in host.listening = next }
        // A new ayah of the session, or the ayah opened by hand, ends the voice check of the one before.
        .onChange(of: session?.index) { _, _ in voice.reset() }
        .onChange(of: session?.revealed) { _, revealed in
            if revealed == true, !voice.isFinished, voice.session.isBusy { voice.cancel() }
            if revealed == false, voice.isFinished { voice.reset() }
        }
        .onChange(of: voice.session.phase) { _, phase in
            // The check is over: open the ayah, the wrong words are red and the answer is suggested above the two buttons.
            if phase == .finished, session?.revealed == false { host.reveal() }
        }
        .onDisappear { voice.reset() }
        .fullScreenCover(isPresented: $showPaywall) { PaywallView() }
        .sheet(isPresented: $showIntro) {
            VoiceIntroSheet(copy: voiceCopy, needsDownload: !VoiceEngineHost.shared.modelIsOnPhone) {
                VoiceIntro.markSeen()
                showIntro = false
                beginVoice(session: session, displays: displays, surah: Int(range.surah))
            }
        }
        .recallGradeSheet(isPresented: Binding(get: { gradeOpen && (session?.finished ?? false) }, set: { gradeOpen = $0 }),
                          session: session ?? HifzSession(surah: Int(range.surah), items: []), title: title,
                          copy: host.copy, busy: saving, initial: result) { grade, hardAyahs in
            override = RecallResult(grade: grade, hard: hardAyahs)
        }
    }

    private func makeVoice(_ t: VoiceCopy, session: HifzSession?, displays: [QuranAyahDisplay], surah: Int) -> RecallVoice? {
        guard session != nil else { return nil }
        // Without Hifz+ the free check of the day counts (`VoiceAllowance`); the button is locked only when it is used up.
        let locked = !store.isPlus && !allowance.canUse(today: today)
        let engine = voice.session
        var control = RecallVoice(phase: voice.phase(locked: locked), copy: t)
        control.shown = engine.shown
        control.total = engine.words.count
        control.level = engine.level
        control.summary = voice.summary
        control.onStart = { startVoice(session: session, displays: displays, surah: surah) }
        control.onStop = { Task { await voice.finish() } }
        control.onCancel = { voice.cancel() }
        control.onOpenSettings = {
            if let url = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(url) }
        }
        return control
    }

    private func startVoice(session: HifzSession?, displays: [QuranAyahDisplay], surah: Int) {
        guard session?.current != nil else { return }
        // Recite aloud: Hifz+ without a limit, one free check a day without it; when that is used up the button opens the paywall.
        guard store.isPlus || allowance.canUse(today: today) else { showPaywall = true; return }
        guard VoiceIntro.seen else { showIntro = true; return }
        beginVoice(session: session, displays: displays, surah: surah)
    }

    private func beginVoice(session: HifzSession?, displays: [QuranAyahDisplay], surah: Int) {
        guard let session, let current = session.current else { return }
        if !store.isPlus { allowance.use(today: today) }
        // The recitation of the ayah being recalled replaces the reciter's audio.
        if host.listening { host.toggleListen() }
        let words = displays.first { $0.ayah == current.inSurah }?.wordCount ?? 0
        voice.begin(surah: surah, inSurah: current.inSurah, position: session.index, wordCount: words)
    }

    @MainActor
    private func configure(_ host: RecallHostBridge, key: String) {
        let model = model
        host.onSetHint = { model.vm.setHintMode(mode: $0.kotlin) }
        host.wordsOf = { inSurah in
            model.currentWork?.ayahs.first { Int($0.numberInSurah) == inSurah }?.display.wordTexts
        }
        host.onReveal = { model.vm.reveal(key: key) }
        host.onMark = { mark, position in model.vm.mark(key: key, mark: mark.kotlin, position: Int32(position)) }
        host.onMarkEarly = { mark, position in model.vm.markEarly(key: key, mark: mark.kotlin, position: Int32(position)) }
        host.onHideMore = { position in
            guard let work = model.currentWork, let item = work.progress.recall?.items[safe: position],
                  let count = work.ayahs.first(where: { Int($0.numberInSurah) == Int(item.inSurah) })?.display.wordCount else { return }
            model.vm.hideMore(key: key, position: Int32(position), wordCount: Int32(count))
        }
        host.onPeekWord = { position, word in model.vm.peekWord(key: key, position: Int32(position), word: Int32(word)) }
        host.onPeekAyah = { position in model.vm.peekAyah(key: key, position: Int32(position)) }
        host.onToggleListen = {
            guard let work = model.currentWork, let current = work.progress.recall?.current else { return }
            model.vm.toggleListenAyah(work: work, inSurah: current.inSurah)
        }
    }
}

extension LessonModel {
    /// The working card now (the closures of a host outlive the render that made them).
    var currentWork: LessonUiWorking? {
        if case let .working(work) = onEnum(of: ui.value) { return work }
        return nil
    }
}
