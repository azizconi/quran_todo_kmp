import ComposeApp
import SwiftUI
import UniformTypeIdentifiers

/// The five sub-screens of Settings (the sixth, «My goals and screen», is the Today feature's `MyGoalsScreen`).
enum SettingsPage: String, Hashable {
    case reading, look, reminders, data, about
}

/// The tile colours of the settings (Settings.dc.html): the hub row and every row of the page it opens share one colour.
enum SettingsTiles {
    static let goals = Color(argb: 0xFF0E6B52)
    static let reading = Color(argb: 0xFF3F7F9A)
    static let look = Color(argb: 0xFF5B6660)
    static let reminders = Color(argb: 0xFF6A7F3A)
    static let data = Color(argb: 0xFF7B6A58)
    static let about = Color(argb: 0xFF2F4A42)
    static let features = Color(argb: 0xFFA97B2C)

    static func color(for page: SettingsPage) -> Color {
        switch page {
        case .reading: return reading
        case .look: return look
        case .reminders: return reminders
        case .data: return data
        case .about: return about
        }
    }
}

/// One sub-screen of Settings: a pushed `Form` with the rows of its theme. Language, theme and palette go through `AppEnvironment`
/// (the whole UI follows at once, theme and palette with the circular reveal); everything else through the Kotlin `SettingsViewModel`.
///
/// Where the old rows went: Reading and translation = translation edition, «Show translation», reciter, highlight, keep screen on,
/// autoplay. Text and look = text size and font screen, language, theme, palette, vibration, less motion. Reminders = lesson reminder,
/// ayah notification, seasonal reminders, Hijri correction. Data and backup = downloads, notes, backup, iCloud (Hifz+), usage statistics
/// (hidden while Firebase is not linked). About = how the lesson works, sources, privacy policy, rate, version.
struct SettingsPageScreen: View {
    let page: SettingsPage
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(Router.self) private var router
    @Environment(\.toaster) private var toaster
    @State private var model = SettingsModel()
    @State private var sheet: SettingsSheetKind?
    @State private var backupAction: BackupAction?
    @State private var exportIntent: ExportIntent = .share
    @State private var showImporter = false
    @State private var audioBytes: Int64?
    private var env: AppEnvironment { AppEnvironment.shared }

    var body: some View {
        let s = copy.s7Settings
        let f = s.form
        let transfer = s.transfer
        Form {
            switch page {
            case .reading: readingAndTranslation(s, f)
            case .look: textAndLook(s, f)
            case .reminders: reminders(f)
            case .data: dataAndBackup(s, transfer)
            case .about: about(s, f)
            }
        }
        .qhSettingsForm()
        .environment(\.qhRowTile, SettingsTiles.color(for: page))
        .navigationTitle(title)
        .navigationBarTitleDisplayMode(.inline)
        .task {
            model.bind(env: env) { location, name in present(location: location, name: name) }
            await model.refreshNotificationStatus()
            if page == .data { audioBytes = IosTransferApply.shared.audioBytes() }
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

    private var title: String {
        let words = SettingsRootCopy.of(copy.language)
        switch page {
        case .reading: return words.reading
        case .look: return words.textLook
        case .reminders: return words.reminders
        case .data: return words.data
        case .about: return words.about
        }
    }

    // MARK: Pages

    /// Reading and translation: the translation edition and whether it shows, the reciter and what happens while it plays.
    private func readingAndTranslation(_ s: SettingsCopy, _ f: SettingsFormCopy) -> some View {
        let edition = TranslationChoiceModel.shared.edition(for: copy.language)
        return Group {
            SettingsSection(title: f.translationEdition) {
                // The edition name is long («Центр «Рувад»»), so it is the row's second line, not a trailing value that wraps under the icon.
                QhNavRow(title: f.translationEdition, description: edition.name.of(language: copy.language),
                         icon: "character.book.closed", iconTint: qh.colors.gold) { sheet = .translation }
                QhSwitchRow(title: s.translation, isOn: readerBinding(\.showTranslation, model.setShowTranslation),
                            description: s.translationDescription, icon: "text.alignleft", iconTint: qh.colors.primary)
            }
            SettingsSection(title: f.sectionReadingSound) {
                QhValueRow(title: s.reciter, value: model.reciter.value.shortName(language: env.language),
                           icon: "waveform", iconTint: qh.colors.gold) { sheet = .reciter }
                QhSwitchRow(title: s.highlightAyah, isOn: readerBinding(\.highlightPlayingAyah, model.setHighlight),
                            description: s.highlightAyahDescription, icon: "highlighter", iconTint: qh.colors.gold)
                QhSwitchRow(title: s.keepScreenOn,
                            isOn: Binding(get: { model.keepScreenOn.value.boolValue }, set: { model.vm.setKeepScreenOn(value: $0) }),
                            description: s.keepScreenOnDescription, icon: "eye", iconTint: qh.colors.learned)
                QhSwitchRow(title: s.autoplay, isOn: readerBinding(\.autoplayOnOpen, model.setAutoplay),
                            description: s.autoplayDescription, icon: "play.circle", iconTint: qh.colors.primary)
            }
        }
    }

    /// Text and look: the text size and font screen, the language, the theme, the palette, vibration, less motion.
    private func textAndLook(_ s: SettingsCopy, _ f: SettingsFormCopy) -> some View {
        let reading = ReadingPrefs.shared
        return Group {
            SettingsSection(title: "") {
                QhNavRow(title: f.textAndFont,
                         description: f.summary(arabic: Int32(reading.size), translation: Int32(reading.translationSize),
                                                step: model.uiTextStep.value.int32Value),
                         icon: "textformat.size", iconTint: qh.colors.due) { router.push(.textSize) }
                QhValueRow(title: s.language, value: env.language.nativeLabel, icon: "globe", iconTint: qh.colors.primary) {
                    sheet = .language
                }
            }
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
                QhSwitchRow(title: s.haptics, isOn: hapticsBinding, description: s.hapticsDescription,
                            icon: "iphone.radiowaves.left.and.right", iconTint: qh.colors.primary)
            }
        }
    }

    /// Reminders: the daily lesson reminder, the ayah notification, the seasonal reminders, the Hijri correction.
    private func reminders(_ f: SettingsFormCopy) -> some View {
        Group {
            ReminderSection(model: model)
            AyahNotifSection()
            SeasonSettingsSection()
            SettingsSection(title: f.calendar) { HijriOffsetRow(model: model) }
        }
    }

    /// Data and backup: downloads, notes, the backup file, iCloud (Hifz+, only where the store exists), usage statistics.
    private func dataAndBackup(_ s: SettingsCopy, _ transfer: TransferCopy) -> some View {
        let trust = copy.trust
        return Group {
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
            // iCloud sync is a Hifz+ feature: hidden while Hifz+ is not available (a Release build without a store key).
            if HifzPlusStore.shared.isAvailable { ICloudSettingsSection(model: model) }
            // The consent for usage statistics (off until the person agrees). Nothing to switch while the Firebase package is not linked:
            // the backend is a no-op, so the toggle would promise nothing.
            if FirebaseTelemetryBackend.isLinked {
                SettingsSection(title: copy.s7Settings.form.sectionPrivacySources) {
                    QhSwitchRow(title: trust.analyticsTitle, isOn: analyticsBinding, description: copy.consent.body,
                                icon: "chart.bar", iconTint: qh.colors.learned)
                }
            }
        }
    }

    /// About: how the lesson works, the sources, the privacy policy, the rating, the version.
    private func about(_ s: SettingsCopy, _ f: SettingsFormCopy) -> some View {
        let trust = copy.trust
        return Group {
            SettingsSection(title: f.sectionHelp) {
                QhNavRow(title: f.lessonHowRow, icon: "graduationcap", iconTint: qh.colors.gold) { sheet = .lessonIntro }
            }
            SettingsSection(title: f.sectionPrivacySources) {
                QhNavRow(title: s.privacyPolicy, description: trust.privacyRowDescription, icon: "hand.raised", iconTint: qh.colors.gold) {
                    router.push(.privacy)
                }
                QhNavRow(title: trust.sourcesRowTitle, description: trust.sourcesRowDescription, icon: "books.vertical",
                         iconTint: qh.colors.primary) { router.push(.sources) }
            }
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
    }

    /// «Как устроен урок»: the intro of the lesson (the same words as the intros of the features), opened by hand, never on its own.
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

    private var analyticsBinding: Binding<Bool> {
        Binding(get: { model.analyticsEnabled.value.boolValue }, set: { model.vm.setAnalyticsEnabled(value: $0) })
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

/// "Save to a file": the system's document picker in export mode over the temporary copy (the file is copied where the person chooses).
@MainActor
enum FileExportPicker {
    static func present(url: URL) {
        guard let root = ShareSheet.topViewController() else { return }
        let picker = UIDocumentPickerViewController(forExporting: [url], asCopy: true)
        root.present(picker, animated: true)
    }
}
