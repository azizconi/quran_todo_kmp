import ComposeApp
import SwiftUI

/// "Recall" of a card (`LessonRecall.kt`, phase 6): a part of a new passage, "All together", or a repetition. The text is hidden and ONE
/// ayah is in focus: the one being recalled is large, the ones answered are small above it, the ones to come are not on screen.
///
/// - The bottom bar holds «Hint» (every tap opens the next step of the ladder for THIS ayah: the first letter, the first word, the sound,
///   the ayah; motion 23) and two equal answers, «With a mistake» (tonal) on the left and «I remember» (filled) on the right, never
///   swapped (motions 24 and 25). The voice check ("Recite aloud") stays.
/// - After the last ayah: a Recall that is not graded (a part of a longer passage) goes on with one button; a graded one (a repetition,
///   the only part, "All together") shows the result row: «You remember every ayah» / «With a mistake: 2 of 6», when it comes back, the one-tap «Hard», «Change» and «Next».
/// - The link ayah (the last of the part before) is shown dimmed above the first ayah; it is not graded.
struct LessonRecallStage: View {
    let model: LessonModel
    let work: LessonUiWorking
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize
    @Environment(\.scenePhase) private var scenePhase
    @State private var voiceTapped = false
    /// The free check of the day was spent for this voice check (at its first heard word).
    @State private var voiceSpent = false
    @State private var rc = RecallCopy.en
    @State private var markedHard = false
    @State private var rating: PassageRating?
    @State private var shake = 0
    @State private var answering = false
    @State private var voice = LessonVoice()
    @State private var showPaywall = false
    @State private var showLimit = false
    @State private var showIntro = false
    private var store: HifzPlusStore { HifzPlusStore.shared }

    var body: some View {
        let range = work.card.range
        let displays = model.displays(for: work)
        let voiceCopy = VoiceCopy.of(copy.language)
        Group {
            if let session = work.progress.recall {
                content(session: session, displays: displays, voiceCopy: voiceCopy, surah: Int(range.surah))
            } else {
                PassageLoading()
            }
        }
        .onChange(of: copy.language, initial: true) { _, _ in rc = RecallCopy(copy.hifzKotlinCopy, hints: copy.hintsCopy) }
        // «Hard» starts ON when half of the ayahs or more had a mistake (the grade is FORGOT), OFF otherwise; the person can switch it.
        .onChange(of: work.progress.recall.map { PassageResults.shared.hardByDefault(session: $0) } ?? false, initial: true) { _, on in
            markedHard = on
        }
        // A new ayah of the session ends the voice check of the one before.
        .onChange(of: work.progress.recall?.index) { _, _ in voice.reset() }
        .onDisappear { voice.reset() }
        // The free check of the day is spent when the first word is heard, not when the button is tapped (nothing heard: nothing spent).
        .onChange(of: voice.session.shown) { _, shown in
            guard shown > 0, !voiceSpent else { return }
            voiceSpent = true
            if !store.isPlus { VoiceLimit.spend() }
        }
        // The microphone never listens in the background.
        .onChange(of: scenePhase) { _, phase in if phase != .active { voice.reset() } }
        .fullScreenCover(isPresented: $showPaywall) { PaywallView() }
        // The daily check is used up: an explanation in the app first, then the paywall.
        .hifzPlusLimitSheet(isPresented: $showLimit, showPaywall: $showPaywall)
        .sheet(isPresented: $showIntro) {
            VoiceIntroSheet(copy: voiceCopy, needsDownload: !VoiceEngineHost.shared.modelIsOnPhone) {
                VoiceIntro.markSeen()
                showIntro = false
                if let session = work.progress.recall { beginVoice(session: session, displays: displays, surah: Int(range.surah)) }
            }
        }
    }

    // MARK: Layout

    @ViewBuilder
    private func content(session: ComposeApp.HifzSession, displays: [QuranAyahDisplay], voiceCopy: VoiceCopy, surah: Int) -> some View {
        let l = copy.lessonListenCopy
        let c = copy.lessonCopy
        let review = work.card as? LessonCardReview
        let index = Int(session.index)
        let current = session.current
        let isWhole = work.progress.phase == .whole
        let done = Array(session.items.prefix(index))
        let recallVoice = makeVoice(voiceCopy, session: session, displays: displays, surah: surah)
        let overlay = voice.overlay
        VStack(spacing: 0) {
            // Pinned under the bar: a segment per ayah and the counter «Аят 2 из 6», whose number rolls when the next ayah comes.
            AyahProgressStrip(session: session, label: l.ayahOf(place: Int32(min(index + 1, session.items.count)), ayahs: Int32(session.items.count)))
            focusScroll(session: session, displays: displays, voiceCopy: voiceCopy, surah: surah, recallVoice: recallVoice, overlay: overlay,
                        review: review, isWhole: isWhole, done: done, current: current, index: index, l: l, c: c)
        }
    }

    @ViewBuilder
    private func focusScroll(session: ComposeApp.HifzSession, displays: [QuranAyahDisplay], voiceCopy: VoiceCopy, surah: Int,
                             recallVoice: RecallVoice?, overlay: RecallVoiceOverlay?, review: LessonCardReview?, isWhole: Bool,
                             done: [ComposeApp.HifzItem], current: ComposeApp.HifzItem?, index: Int, l: LessonListenCopy, c: LessonCopy) -> some View {
        ScrollViewReader { proxy in
            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    if work.card is LessonCardNew { StepRow(work: work) }
                    PassageHeader(model: model, work: work, overline: review.map { ReviewCard.overline($0, copy: copy) })
                    // «Text is hidden» goes when every ayah is answered: nothing is hidden any more.
                    if !session.finished { PhaseHint(model: model, text: isWhole ? l.wholeHint : c.recallStepHint) }
                    if let link = work.linkAyah { linkRow(link, label: l.linkAyah(ayah: link.numberInSurah)) }
                    ForEach(done, id: \.inSurah) { item in
                        if let display = displays.first(where: { $0.ayah == Int(item.inSurah) }) {
                            DoneRow(ayah: display, mark: item.mark.map { AyahMark($0) }, justMarked: Int(item.inSurah) == done.last.map { Int($0.inSurah) },
                                    rc: rc)
                                .transition(.opacity)
                        }
                    }
                    if let current, let display = displays.first(where: { $0.ayah == Int(current.inSurah) }) {
                        FocusAyah(ayah: display, level: Int(current.hint), hiddenLabel: rc.hiddenText,
                                  place: l.ayahOf(place: Int32(index + 1), ayahs: Int32(session.items.count)),
                                  voice: overlay?.inSurah == display.ayah ? overlay : nil, shake: shake,
                                  onFlaggedWord: { Track.tap("lesson_flagged_word"); voice.clear(word: $0) })
                            .id("focus-\(index)")
                            .transition(reduced ? .opacity : .push(from: .bottom))
                    }
                    // «Hifz+ без замков» under the first ayah, before the check has started, for a person who does not have Hifz+ yet.
                    if HifzPlusModule.isRelevant, index == 0, !session.revealed, !session.finished, voice.session.phase == .idle {
                        HifzPlusModule(freeCheckLeft: VoiceLimit.canUse,
                                       checkNow: { voiceTapped = true; startVoice(session: session, displays: displays, surah: surah) },
                                       learnMore: { showPaywall = true })
                            .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x3)
                    }
                    Color.clear.frame(height: QhSpacing.x4).id("end")
                }
                .animation(reduced ? .easeOut(duration: QhMotion.short) : QhMotion.gentle, value: index)
            }
            .qhListColumn()
            .scrollDismissesKeyboard(.immediately)
            .task(id: index) {
                try? await Task.sleep(for: reduced ? .zero : .milliseconds(160))
                let target: AnyHashable = session.finished ? "end" : "focus-\(index)"
                if reduced { proxy.scrollTo(target, anchor: .center) } else { withAnimation(QhMotion.gentle) { proxy.scrollTo(target, anchor: .center) } }
            }
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            QhBottomBar {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    if session.finished {
                        if work.recallIsGraded {
                            resultBar(session: session)
                        } else {
                            if work.partRedoPending {
                                Text(l.redoHint).qhText({ $0.callout }, color: { $0.inkSecondary })
                            }
                            QhButton(work.partRedoPending ? l.redoButton : c.next, fullWidth: true) { Track.tap("lesson_next_chunk"); model.vm.nextChunk(work: work) }
                        }
                    } else if let recallVoice, recallVoice.takesOver {
                        RecallVoiceBar(voice: recallVoice)
                    } else if let current {
                        answerBar(session: session, item: current, voice: recallVoice, voiceCopy: voiceCopy, displays: displays, surah: surah)
                    }
                }
            }
        }
    }

    private func linkRow(_ link: AyahEntity, label: String) -> some View {
        VStack(alignment: .leading, spacing: QhSpacing.x1) {
            Text(label).qhText({ $0.label }, color: { $0.inkSecondary })
            QuranText(ayah: link.display, face: LessonArabic.face, readingSize: max(LessonArabic.size - 6, 18), showTajweed: false).equatable()
        }
        .opacity(0.6)
        .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x2)
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
    }

    // MARK: The bar: hint and the two answers

    @ViewBuilder
    private func answerBar(session: ComposeApp.HifzSession, item: ComposeApp.HifzItem, voice recallVoice: RecallVoice?, voiceCopy: VoiceCopy,
                           displays: [QuranAyahDisplay], surah: Int) -> some View {
        let l = copy.lessonListenCopy
        let level = Int(item.hint)
        let next = HintLadder.shared.nextLevel(level: Int32(level)).map { Int(truncating: $0) }
        let nextName = next.flatMap { HintLadder.shared.stepAt(level: Int32($0)) }.map { l.hintStepName(step: $0) }
        let suggestsHard = item.suggestsHard
        let stacked = typeSize >= .accessibility3
        let compact = typeSize.isAccessibilitySize
        let finished = recallVoice?.phase == .finished
        let voiceNote: String? = recallVoice == nil || store.isPlus ? nil
            : (VoiceLimit.canUse ? copy.lessonCopy.voiceFreePerDay : copy.lessonCopy.voiceUsedUp)
        // After the voice check: what it heard and the answer it suggests (the person still taps it).
        if let recallVoice, let summary = recallVoice.summary {
            RecallVoiceSummaryLine(summary: summary, voice: recallVoice.copy, recall: rc, redWordHint: recallVoice.redWordHint)
        }
        if suggestsHard {
            Text(l.hintsTaken(count: Int32(item.peeks))).qhText({ $0.label }, color: { $0.inkSecondary })
        }
        if recallVoice != nil, let voiceNote, level == 0, !finished, voiceTapped {
            Text(voiceNote).qhText({ $0.label }, color: { $0.inkSecondary })
        }
        HStack(spacing: QhSpacing.x2) {
            if let nextName, !finished {
                QhButton("\(l.hintButton) · \(nextName)", variant: .tonal, size: .m, icon: "lightbulb", fullWidth: true) { Track.tap("lesson_hint");
                    hint(item)
                }
                .disabled(answering)
            }
            if let recallVoice, !stacked {
                QhBarAction(icon: "mic", label: recallVoice.copy.reciteAloud, badge: recallVoice.phase == .locked ? recallVoice.copy.plusBadge : nil,
                            iconOnly: compact) { recallVoice.onStart() }
                    .frame(maxWidth: compact ? 64 : 110)
            }
        }
        if let recallVoice, stacked {
            QhBarAction(icon: "mic", label: recallVoice.copy.reciteAloud, badge: recallVoice.phase == .locked ? recallVoice.copy.plusBadge : nil,
                        iconOnly: false) { recallVoice.onStart() }
        }
        // The colours never swap: «With a mistake» is the tonal one on the left (above «I remember» when stacked), «I remember» the filled one.
        let remembered = QhButton(l.markRemembered, variant: .primary, size: .l, fullWidth: true) { Track.tap("lesson_mark_remembered"); answer(item, remembered: true) }
        let mistake = QhButton(l.markMistake, variant: .tonal, size: .l, fullWidth: true) { Track.tap("lesson_mark_mistake"); answer(item, remembered: false) }
        if stacked {
            VStack(spacing: QhSpacing.x2) { remembered; mistake }.disabled(answering)
        } else {
            HStack(spacing: QhSpacing.x2) { mistake; remembered }.disabled(answering)
        }
    }

    private func hint(_ item: ComposeApp.HifzItem) {
        guard let step = model.vm.hintStep(key: work.card.key, ayah: item.inSurah) else { return }
        QhHaptics.shared.perform(.tick)
        // The sound of the ayah is the third step: it plays once.
        if step == .audio { model.vm.toggleListenAyah(work: work, inSurah: item.inSurah) }
    }

    /// «I remember»: the ayah goes up and the next one comes (success). «With a mistake»: the ayah shakes first (no haptic, nothing with
    /// Reduce Motion) and then goes the same way.
    private func answer(_ item: ComposeApp.HifzItem, remembered: Bool) {
        guard !answering else { return }
        let key = work.card.key
        if remembered {
            QhHaptics.shared.perform(.success)
            model.vm.markAyah(key: key, ayah: item.inSurah, remembered: true)
            return
        }
        QhHaptics.shared.perform(.reject)
        if reduced {
            model.vm.markAyah(key: key, ayah: item.inSurah, remembered: false)
            return
        }
        answering = true
        shake += 1
        Task {
            try? await Task.sleep(for: .milliseconds(300))
            model.vm.markAyah(key: key, ayah: item.inSurah, remembered: false)
            answering = false
        }
    }

    // MARK: The bar: the result

    @ViewBuilder
    private func resultBar(session: ComposeApp.HifzSession) -> some View {
        let c = copy.lessonCopy
        let l = copy.lessonListenCopy
        let saving = model.isSaving.value.boolValue
        let result = PassageResults.shared.of(session: session, rating: rating)
        let review = work.card as? LessonCardReview
        let days: Int? = result.flatMap { ComposeApp.RecallGrading.shared.returnDays(stage: review?.item.stage, grade: $0.grade) }.map { Int(truncating: $0) }
        VStack(alignment: .leading, spacing: 0) {
            // Line 1: what the answers say («You remember every ayah» / «With a mistake: 2 of 6»); line 2: when it comes back.
            if let result {
                Text(l.resultLine(result: result, total: Int32(session.items.count))).qhText({ $0.title2 })
            }
            if let days { Text(l.returnLine(days: Int32(days))).qhText({ $0.callout }, color: { $0.inkSecondary }) }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
        ViewThatFits(in: .horizontal) {
            HStack(spacing: QhSpacing.x2) { hardToggle(l); changeMenu(l) }
            VStack(alignment: .leading, spacing: QhSpacing.x1) { hardToggle(l); changeMenu(l) }
        }
        QhButton(c.next, loading: saving, fullWidth: true) { Track.tap("lesson_next");
            model.vm.finishRecall(work: work, rating: rating, markHard: markedHard)
        }
        .disabled(saving)
    }

    /// «Hard»: one tap marks the whole passage, it comes first next time; a second tap takes the mark off.
    private func hardToggle(_ l: LessonListenCopy) -> some View {
        // Off: tonal with an empty flag; on: filled with a check (not colour alone).
        QhButton(markedHard ? l.markedHard : l.markHard, variant: markedHard ? .primary : .tonal, size: .m, icon: markedHard ? "checkmark" : "flag") { Track.tap("lesson_tap");
            QhHaptics.shared.perform(.segment)
            withQhAnimation(QhMotion.snappy) { markedHard.toggle() }
        }
        .accessibilityAddTraits(markedHard ? .isSelected : [])
    }

    /// «Change»: the two ways to say it for the whole passage.
    private func changeMenu(_ l: LessonListenCopy) -> some View {
        Menu {
            option(l.changeRememberedAll, value: .allRemembered)
            option(l.changeWasHard, value: .wasHard)
        } label: {
            Text(rc.change).qhText({ $0.callout.weight("SemiBold") }, color: { $0.primary })
                .padding(.horizontal, QhSpacing.x3)
                .frame(minHeight: QhSpacing.minTouch)
                .contentShape(Rectangle())
        }
    }

    @ViewBuilder
    private func option(_ title: String, value: PassageRating) -> some View {
        Button { Track.tap("lesson_rating");
            rating = rating == value ? nil : value
        } label: {
            if rating == value { Label(title, systemImage: "checkmark") } else { Text(title) }
        }
    }

    // MARK: The voice check ("Recite aloud")

    private func makeVoice(_ t: VoiceCopy, session: ComposeApp.HifzSession, displays: [QuranAyahDisplay], surah: Int) -> RecallVoice? {
        guard !session.finished, store.isAvailable else { return nil }
        // Without Hifz+ the free check of the day counts (`VoiceAllowance`); the button is locked only when it is used up.
        let locked = !store.isPlus && !VoiceLimit.canUse
        let engine = voice.session
        var control = RecallVoice(phase: voice.phase(locked: locked), copy: t)
        control.shown = engine.shown
        control.total = engine.words.count
        control.level = engine.level
        control.summary = voice.summary
        control.onStart = { voiceTapped = true; startVoice(session: session, displays: displays, surah: surah) }
        control.onStop = { Task { await voice.finish() } }
        control.onCancel = { voice.cancel() }
        control.onOpenSettings = {
            if let url = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(url) }
        }
        return control
    }

    private func startVoice(session: ComposeApp.HifzSession, displays: [QuranAyahDisplay], surah: Int) {
        guard session.current != nil else { return }
        // Recite aloud: Hifz+ without a limit, one free check a day without it; when that is used up the button opens the paywall.
        guard store.isPlus || VoiceLimit.canUse else { showLimit = true; return }
        guard VoiceIntro.seen else { showIntro = true; return }
        beginVoice(session: session, displays: displays, surah: surah)
    }

    private func beginVoice(session: ComposeApp.HifzSession, displays: [QuranAyahDisplay], surah: Int) {
        guard let current = session.current else { return }
        voiceSpent = false
        // The recitation of the ayah being recalled replaces the reciter's audio.
        model.vm.stopAudio()
        let words = displays.first { $0.ayah == Int(current.inSurah) }?.wordCount ?? 0
        voice.begin(surah: surah, inSurah: Int(current.inSurah), position: Int(session.index), wordCount: words)
    }
}


// MARK: - The progress strip

/// One segment per ayah (filled as the ayahs are answered: green «I remember», gold «With a mistake»; the one in focus has an outline)
/// and the counter «Ayah 2 of 6». The number rolls (`numericText`); with Reduce Motion it is replaced without moving.
private struct AyahProgressStrip: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let session: ComposeApp.HifzSession
    let label: String

    var body: some View {
        let count = session.items.count
        let index = Int(session.index)
        if count > 0 {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                HStack(spacing: 3) {
                    ForEach(0..<count, id: \.self) { position in segment(position, index: index, count: count) }
                }
                .accessibilityHidden(true)
                Text(label).qhText({ $0.label }, color: { $0.inkSecondary })
                    .contentTransition(reduced ? .identity : .numericText())
                    .animation(reduced ? nil : QhMotion.gentle, value: label)
            }
            .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x1)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private func segment(_ position: Int, index: Int, count: Int) -> some View {
        let answered = position < index
        let mistake = answered && position < session.items.count && session.items[position].mark == ComposeApp.AyahMark.hard
        let fill: Color = mistake ? qh.colors.gold : (answered ? qh.colors.learned : qh.colors.surfaceMuted)
        return Capsule().fill(fill)
            .frame(height: count > 24 ? 4 : 6)
            .overlay { if position == index { Capsule().stroke(qh.colors.primary, lineWidth: 1) } }
            .animation(reduced ? nil : QhMotion.gentle, value: answered)
    }
}

// MARK: - The ayah in focus

/// The ayah being recalled, large. Its words stay behind a blur except the ones the hint ladder opened (the first word from the second step,
/// everything at the last); the first step draws the first letter above the text. A step that opens blurs in over 250 ms (motion 23; a
/// plain fade with Reduce Motion). The voice check opens the words as they are said and colours the wrong ones.
private struct FocusAyah: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced

    let ayah: QuranAyahDisplay
    let level: Int
    let hiddenLabel: String
    /// «Ayah 2 of 6»: only for VoiceOver here; the visible counter is the strip under the bar.
    let place: String
    var voice: RecallVoiceOverlay?
    let shake: Int
    var onFlaggedWord: (Int) -> Void = { _ in }

    @State private var hidden: CGFloat
    @State private var keep: Set<Int>

    init(ayah: QuranAyahDisplay, level: Int, hiddenLabel: String, place: String, voice: RecallVoiceOverlay?, shake: Int,
         onFlaggedWord: @escaping (Int) -> Void) {
        self.ayah = ayah
        self.level = level
        self.hiddenLabel = hiddenLabel
        self.place = place
        self.voice = voice
        self.shake = shake
        self.onFlaggedWord = onFlaggedWord
        _hidden = State(initialValue: Self.goal(level))
        _keep = State(initialValue: Self.keepSet(level, wordCount: ayah.wordCount))
    }

    private static func goal(_ level: Int) -> CGFloat { HintLadder.shared.shows(level: Int32(level)) ? 0 : 1 }

    private static func keepSet(_ level: Int, wordCount: Int) -> Set<Int> {
        Set(HintLadder.shared.shownWords(level: Int32(level), wordCount: Int32(wordCount)).map { Int(truncating: $0) })
    }

    /// The ayah in focus is `RecallFocus.SCALE` (1.25) times the Arabic text of the lesson, capped by the largest reading size (shared rule).
    private var size: CGFloat {
        let base = LessonArabic.lessonSize
        return base * CGFloat(RecallFocus.shared.scaleFor(readingSize: Int32(base.rounded())))
    }

    var body: some View {
        let veil = QuranVeil(hidden: hidden, shown: keep.union(voice?.revealed ?? []), letters: false, peeked: [], coveredAlpha: 0.6)
        let flagged = voice?.flagged ?? []
        let letter: String? = level == 1 ? HintLadder.shared.firstLetter(words: ayah.wordTexts) : nil
        let covered = keep.count < ayah.wordCount && voice == nil
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            HStack(alignment: .top, spacing: QhSpacing.x3) {
                AyahNumberRing(number: ayah.ayah, size: 40).padding(.top, QhSpacing.x2)
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                if let letter {
                    Text(verbatim: letter).qhArabic(qh.type.quranInline(LessonArabic.face, size: size), color: qh.colors.primary)
                        // the frame too is right-to-left, so the letter stands at the start of the ayah (the right edge)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .environment(\.layoutDirection, .rightToLeft)
                        .transition(.modifier(active: BlurIn(radius: 8, opacity: 0), identity: BlurIn(radius: 0, opacity: 1)))
                }
                QuranText(ayah: ayah, face: LessonArabic.face, readingSize: size, showTajweed: false, flaggedWords: flagged, veil: veil,
                          onWordTap: flagged.isEmpty ? nil : { word in if flagged.contains(word) { onFlaggedWord(word) } })
                    .equatable()
                }
            }
        }
        .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x4)
        .frame(maxWidth: .infinity, alignment: .leading)
        .keyframeAnimator(initialValue: CGFloat(0), trigger: shake) { content, x in
            content.offset(x: x)
        } keyframes: { _ in
            KeyframeTrack {
                LinearKeyframe(-6, duration: 0.06)
                LinearKeyframe(6, duration: 0.09)
                LinearKeyframe(-4, duration: 0.09)
                LinearKeyframe(0, duration: 0.06)
            }
        }
        .animation(reduced ? .easeOut(duration: 0.15) : .easeOut(duration: 0.25), value: level)
        .modifier(HiddenText(hidden: covered, label: "\(place). \(hiddenLabel)"))
        .onChange(of: level) { _, new in
            if reduced {
                keep = Self.keepSet(new, wordCount: ayah.wordCount)
                hidden = Self.goal(new)
            } else {
                // A word that opens blurs in (14 -> 0 pt over 250 ms); the last step melts the veil of the whole ayah.
                withAnimation(.easeOut(duration: 0.25)) {
                    keep = Self.keepSet(new, wordCount: ayah.wordCount)
                    hidden = Self.goal(new)
                }
            }
        }
    }
}

/// Blur and opacity as a transition (the hint letter coming in).
private struct BlurIn: ViewModifier {
    let radius: CGFloat
    let opacity: Double
    func body(content: Content) -> some View { content.blur(radius: radius).opacity(opacity) }
}

private struct HiddenText: ViewModifier {
    let hidden: Bool
    let label: String
    func body(content: Content) -> some View {
        if hidden {
            content.accessibilityElement(children: .ignore).accessibilityLabel(Text(label))
        } else {
            content
        }
    }
}

// MARK: - An answered ayah

/// An ayah that was answered: small, dimmed, with its number ring carrying the mark of the answer.
private struct DoneRow: View {
    @Environment(\.qh) private var qh
    let ayah: QuranAyahDisplay
    let mark: AyahMark?
    let justMarked: Bool
    let rc: RecallCopy

    var body: some View {
        let state = HifzRowState(phase: .done, revealed: false, mark: mark, justMarked: justMarked, hintMode: .none)
        HStack(alignment: .top, spacing: QhSpacing.x3) {
            HifzNumberRing(number: ayah.ayah, state: state, copy: rc, showLabel: false)
                .padding(.top, QhSpacing.x1)
            QuranText(ayah: ayah, face: LessonArabic.face, readingSize: max(LessonArabic.size - 6, 18), showTajweed: false).equatable()
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x2)
        .opacity(0.6)
        .accessibilityElement(children: .combine)
        .accessibilityValue(Text(mark.map { rc.answered($0) } ?? ""))
    }
}
