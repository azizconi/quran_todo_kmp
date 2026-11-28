import ComposeApp
import SwiftUI
import UniformTypeIdentifiers

/// The Settings tab (UX26): a system `Form` with a large title. Its first rows are what people come for, the text size and the language;
/// Hifz+ follows, then reading and sound, reminders, the look, data, help, privacy and the app itself. Every task setting also lives at
/// its task («Aa» in the reader, the reciter in the player, the translation in the reader menu); this is the second path.
///
/// Language, theme, palette go through `AppEnvironment` (the whole UI follows at once, theme and palette with the circular reveal);
/// everything else through the Kotlin `SettingsViewModel`.
struct SettingsScreen: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(Router.self) private var router
    @Environment(\.toaster) private var toaster
    @State private var model = SettingsModel()
    @State private var todayModel = TodayModel()
    @State private var sheet: SettingsSheetKind?
    @State private var backupAction: BackupAction?
    @State private var exportIntent: ExportIntent = .share
    @State private var showImporter = false
    @State private var audioBytes: Int64?
    private var env: AppEnvironment { AppEnvironment.shared }

    var body: some View {
        let s = copy.s7Settings
        let f = s.form
        let trust = copy.trust
        let transfer = s.transfer
        Form {
            textAndLanguage(s, f)
            HifzPlusSettingsSection()
            readingAndSound(s, f)
            ReminderSection(model: model)
            SeasonSettingsSection()
            SettingsSection(title: f.calendar) { HijriOffsetRow(model: model) }
            look(s, f)
            SettingsSection(title: s.sectionData, footnote: copy.transferFootnote) {
                QhValueRow(title: copy.s7Downloads.title, value: audioBytes.map { copy.s7Downloads.sizeLabel(bytes: $0) } ?? "…",
                           icon: "arrow.down.circle", iconTint: qh.colors.primary) {
                    router.push(.downloads)
                }
                QhNavRow(title: copy.analyticsCopy.notesRowTitle, description: copy.analyticsCopy.notesRowBody,
                         icon: "note.text", iconTint: qh.colors.gold) {
                    router.push(.notes)
                }
                QhNavRow(title: transfer.backupTitle, description: lastBackupLine(transfer),
                         icon: "square.and.arrow.down", iconTint: qh.colors.primary) { sheet = .backup }
                    .disabled(model.busy.value.boolValue)
            }
            ICloudSettingsSection(model: model)
            help(s, f)
            // iOS has no analytics SDK (AppTelemetry is a no-op here), so there is no analytics switch: it would be a lie.
            SettingsSection(title: f.sectionPrivacySources) {
                QhNavRow(title: s.privacyPolicy, description: trust.privacyRowDescription, icon: "hand.raised", iconTint: qh.colors.gold) {
                    router.push(.privacy)
                }
                QhNavRow(title: trust.sourcesRowTitle, description: trust.sourcesRowDescription, icon: "books.vertical",
                         iconTint: qh.colors.primary) { router.push(.sources) }
            }
            about(s)
        }
        .qhSettingsForm()
        .navigationTitle(s.native.settingsTitle)
        .navigationBarTitleDisplayMode(.large)
        .task {
            model.bind(env: env) { location, name in present(location: location, name: name) }
            await model.refreshNotificationStatus()
            audioBytes = IosTransferApply.shared.audioBytes()
        }
        .onAppear { QhHaptics.shared.prepare() }
        .sheet(item: $sheet, onDismiss: runBackupAction) { kind in
            switch kind {
            case .language: LanguageSheet()
            case .translation: TranslationEditionSheet()
            case .reciter: ReciterSheet(model: model)
            case .backup: BackupSheet { backupAction = $0 }
            case .lessonIntro: lessonIntro
            }
        }
        .fileImporter(isPresented: $showImporter, allowedContentTypes: [.json, .plainText, .data]) { result in
            guard case let .success(url) = result else { return }
            if let location = TransferAccess.stage(url) {
                model.vm.importFrom(location: location)
            } else {
                toaster.show(transfer.importUnreadable, kind: .error)
            }
        }
        .alert(transfer.importDialogTitle, isPresented: importBinding, presenting: model.importPrompt.value) { prompt in
            Button(transfer.replace, role: .destructive) { model.vm.confirmReplace() }
            Button(transfer.cancel, role: .cancel) {}
        } message: { prompt in
            Text(transfer.importMessage(preview: prompt.preview, zone: .companion.currentSystemDefault()))
        }
    }

    // MARK: Sections

    /// "Memorize, Read" and where the Today tab stands, for the row «My goals and screen».
    private var goalsSummary: String {
        let ui = todayModel.ui.value
        let names = todayGoalOrder.filter { ui.goals.has(goal: $0) }.map { copy.today.goalName(goal: $0) }.joined(separator: ", ")
        return copy.today.pending_goalsRowSummary(goals: names, todayFirst: ui.tabs.todayFirst, todayVisible: ui.tabs.todayVisible)
    }

    /// 1. What people come for: the text size and the language. The row says the current values in one line.
    private func textAndLanguage(_ s: SettingsCopy, _ f: SettingsFormCopy) -> some View {
        let reading = ReadingPrefs.shared
        let edition = TranslationChoiceModel.shared.edition(for: copy.language)
        return SettingsSection(title: "") {
            QhNavRow(title: copy.today.myGoalsScreenTitle, description: goalsSummary, icon: "target", iconTint: qh.colors.primary) {
                router.push(.myGoals)
            }
            QhNavRow(title: f.textAndFont,
                     description: f.summary(arabic: Int32(reading.size), translation: Int32(reading.translationSize),
                                            step: model.uiTextStep.value.int32Value),
                     icon: "textformat.size", iconTint: qh.colors.due) { router.push(.textSize) }
            QhValueRow(title: s.language, value: env.language.nativeLabel, icon: "globe", iconTint: qh.colors.primary) {
                sheet = .language
            }
            // The edition name is long («Центр «Руввод»»), so it is the row's second line, not a trailing value that wraps under the icon.
            QhNavRow(title: f.translationEdition, description: edition.name.of(language: copy.language),
                     icon: "character.book.closed", iconTint: qh.colors.gold) { sheet = .translation }
        }
    }

    /// 3. Reading and sound. Each label says what happens when the switch is on.
    private func readingAndSound(_ s: SettingsCopy, _ f: SettingsFormCopy) -> some View {
        SettingsSection(title: f.sectionReadingSound) {
            QhValueRow(title: s.reciter, value: model.reciter.value.shortName(language: env.language),
                       icon: "waveform", iconTint: qh.colors.gold) { sheet = .reciter }
            QhSwitchRow(title: s.translation, isOn: readerBinding(\.showTranslation, model.setShowTranslation),
                        description: s.translationDescription, icon: "character.book.closed", iconTint: qh.colors.primary)
            QhSwitchRow(title: s.highlightAyah, isOn: readerBinding(\.highlightPlayingAyah, model.setHighlight),
                        description: s.highlightAyahDescription, icon: "highlighter", iconTint: qh.colors.gold)
            QhSwitchRow(title: s.keepScreenOn,
                        isOn: Binding(get: { model.keepScreenOn.value.boolValue }, set: { model.vm.setKeepScreenOn(value: $0) }),
                        description: s.keepScreenOnDescription, icon: "eye", iconTint: qh.colors.learned)
            QhSwitchRow(title: s.autoplay, isOn: readerBinding(\.autoplayOnOpen, model.setAutoplay),
                        description: s.autoplayDescription, icon: "play.circle", iconTint: qh.colors.primary)
        }
    }

    /// 5. The look: theme (a picker), palette (a row of swatches), vibration, less motion.
    private func look(_ s: SettingsCopy, _ f: SettingsFormCopy) -> some View {
        SettingsSection(title: f.sectionLook) {
            Picker(selection: themeBinding) {
                Text(s.themeSystem).tag(ThemeChoice.system)
                Text(s.themeLight).tag(ThemeChoice.light)
                Text(s.themeDark).tag(ThemeChoice.dark)
            } label: {
                HStack(spacing: QhSpacing.x3) {
                    QhIconTile(icon: "circle.lefthalf.filled", tint: qh.colors.gold)
                    Text(s.theme).qhText({ $0.body })
                }
            }
            .pickerStyle(.menu)
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                Text(s.palette).qhText({ $0.body })
                PaletteSwatches(selected: env.theme.palette, labels: [s.paletteForest, s.paletteSand, s.paletteOcean]) { palette in
                    env.setPalette(palette)
                    IosTransferApply.shared.refreshWidget()
                }
            }
            QhSwitchRow(title: s.haptics, isOn: hapticsBinding, description: s.hapticsDescription, icon: "iphone.radiowaves.left.and.right",
                        iconTint: qh.colors.primary)
            QhSwitchRow(title: s.reduceMotion, isOn: reduceMotionBinding, description: s.reduceMotionDescription,
                        icon: "figure.walk.motion", iconTint: qh.colors.gold)
        }
    }

    /// 7. Help: the catalog, the lesson in three steps, the tips again.
    private func help(_ s: SettingsCopy, _ f: SettingsFormCopy) -> some View {
        SettingsSection(title: f.sectionHelp) {
            QhNavRow(title: f.featuresRow, description: f.featuresRowSubtitle, icon: "square.grid.2x2", iconTint: qh.colors.primary) {
                router.push(.features)
            }
            QhNavRow(title: f.lessonHowRow, icon: "graduationcap", iconTint: qh.colors.gold) { sheet = .lessonIntro }
            QhNavRow(title: s.showTipsAgain, description: s.showTipsAgainDescription, icon: "lightbulb", iconTint: qh.colors.gold) {
                SettingsTips.showAgain()
                toaster.show(s.tipsWillShowAgain, kind: .success)
            }
        }
    }

    /// 9. About: the version once, and the rating.
    private func about(_ s: SettingsCopy) -> some View {
        SettingsSection(title: s.sectionAbout) {
            if !SettingsLinks.versionLabel.isEmpty {
                QhValueRow(title: s.version, value: SettingsLinks.versionLabel, icon: "info.circle", iconTint: qh.colors.primary)
            }
            // No dead button: the rate row appears once the app has an App Store id (SettingsLinks.appStoreId).
            if let review = SettingsLinks.reviewURL {
                QhNavRow(title: s.rateApp, description: s.rateAppDescription, icon: "hand.thumbsup", iconTint: qh.colors.gold) {
                    if !SettingsLinks.open(review) { toaster.show(s.storeUnavailable, kind: .error) }
                }
            }
        }
    }

    /// «Как устроен урок»: the intro of the lesson (the same words as the catalog), opened by hand, never on its own.
    private var lessonIntro: some View {
        let features = copy.s7Features
        return FeatureIntroSheet(icon: "graduationcap", title: features.title(id: .lesson), oneLine: features.oneLine(id: .lesson),
                                 steps: features.steps(id: .lesson), startLabel: features.gotIt) { sheet = nil }
    }

    // MARK: Bindings

    private enum ThemeChoice: Hashable { case system, light, dark }

    private var themeBinding: Binding<ThemeChoice> {
        Binding(
            get: {
                switch env.theme.mode {
                case .light: return .light
                case .dark: return .dark
                case .system: return .system
                }
            },
            set: { choice in
                switch choice {
                case .light: env.setThemeMode(.light)
                case .dark: env.setThemeMode(.dark)
                case .system: env.setThemeMode(.system)
                }
            }
        )
    }

    private var hapticsBinding: Binding<Bool> {
        Binding(get: { model.haptics.value.boolValue }, set: { on in
            env.setHaptics(on)
            // The theme's own haptics are still off at this moment: let the person feel the new state.
            if on { UINotificationFeedbackGenerator().notificationOccurred(.success) }
        })
    }

    private var reduceMotionBinding: Binding<Bool> {
        Binding(get: { model.reduceMotion.value.boolValue }, set: { env.setReduceMotion($0) })
    }

    private func readerBinding(_ keyPath: KeyPath<SurahReaderPreferences, Bool>, _ set: @escaping (Bool) -> Void) -> Binding<Bool> {
        Binding(get: { model.reader.value[keyPath: keyPath] }, set: set)
    }

    private var importBinding: Binding<Bool> {
        Binding(get: { model.importPrompt.value != nil }, set: { if !$0 { model.vm.dismissImportPrompt() } })
    }

    // MARK: Backup

    private func lastBackupLine(_ transfer: TransferCopy) -> String {
        guard let at = model.lastExportAt.value else { return transfer.backupDescription }
        return transfer.lastBackupLabel(epochMillis: at.int64Value, nowMillis: Int64(Date().timeIntervalSince1970 * 1000),
                                        zone: .companion.currentSystemDefault())
    }

    /// The sheet is gone: run what the person chose in it (the system pickers need the screen, not the sheet, in front).
    private func runBackupAction() {
        guard let action = backupAction else { return }
        backupAction = nil
        switch action {
        case .save: exportIntent = .save; model.vm.exportForShare()
        case .share: exportIntent = .share; model.vm.exportForShare()
        case .restore: showImporter = true
        }
    }

    @MainActor
    private func present(location: String, name: String) {
        guard let url = TransferAccess.url(of: location) else { return }
        switch exportIntent {
        case .share: ShareSheet.present(items: [url])
        case .save: FileExportPicker.present(url: url)
        }
    }
}

enum SettingsSheetKind: String, Identifiable {
    case language, translation, reciter, backup, lessonIntro
    var id: String { rawValue }
}

enum BackupAction { case save, share, restore }
private enum ExportIntent { case save, share }

/// «Показать подсказки снова»: the inline hints, the TipKit tips (reset at the next launch) and the first-visit intros of the features.
@MainActor
enum SettingsTips {
    static func showAgain() {
        HintFlags.shared.resetAll()
        IosUi.shared.uiPrefs.resetFeatureIntros()
        QhTips.requestReset()
    }
}

/// "Save to a file": the system's document picker in export mode over the temporary copy (the file is copied where the person chooses).
@MainActor
enum FileExportPicker {
    static func present(url: URL) {
        guard let root = ShareSheet.topViewController() else { return }
        let picker = UIDocumentPickerViewController(forExporting: [url], asCopy: true)
        root.present(picker, animated: true)
    }
}
