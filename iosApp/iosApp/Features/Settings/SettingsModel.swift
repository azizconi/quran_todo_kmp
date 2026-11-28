import ComposeApp
import Observation
import SwiftUI

/// The Kotlin `SettingsViewModel` with its flows as observable values, and the pieces of the settings screen that live in Swift:
/// the reading font and size (stored through `IosTransferApply`), the reminder (switch + time) and the backup events.
@MainActor
@Observable
final class SettingsModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.settings() }
    @ObservationIgnored private var events: FlowEvents<SettingsEvent>?
    @ObservationIgnored private var pendingTask: FlowEvents<BackupSettings?>?

    let reader: FlowState<SurahReaderPreferences>
    let keepScreenOn: FlowState<KotlinBoolean>
    let haptics: FlowState<KotlinBoolean>
    let reduceMotion: FlowState<KotlinBoolean>
    /// The consent for usage statistics (`UiPrefs.analyticsEnabled`, off by default).
    let analyticsEnabled: FlowState<KotlinBoolean>
    let lastExportAt: FlowState<KotlinLong?>
    let importPrompt: FlowState<ImportPrompt?>
    let busy: FlowState<KotlinBoolean>
    let reciter: FlowState<Reciter>
    let reminderEnabled: FlowState<KotlinBoolean>
    let reminderMinute: FlowState<KotlinInt>
    let reminderDays: FlowState<KotlinInt>
    let hijriOffset: FlowState<KotlinInt>
    /// The text size step of the app (`UiPrefs.uiTextStep`, 0...5).
    let uiTextStep: FlowState<KotlinInt>

    /// The reading font (`ReadingFontStyle.storageValue`) and size, not observable in Kotlin: kept here and written through.
    var fontStorage: String { ReadingPrefs.shared.styleStorage }
    var fontSize: Int { ReadingPrefs.shared.size }

    /// Notification permission is denied in the system while the reminder is on (the "blocked" note).
    var notificationsBlocked = false

    var vm: SettingsViewModel { holder.vm }

    init() {
        let vm = holder.vm
        let prefs = IosUi.shared.uiPrefs
        reader = FlowState(vm.readerPreferences)
        keepScreenOn = FlowState(vm.keepScreenOn)
        haptics = FlowState(vm.hapticsEnabled)
        reduceMotion = FlowState(vm.reduceMotion)
        analyticsEnabled = FlowState(vm.analyticsEnabled)
        lastExportAt = FlowState(vm.lastExportAt)
        importPrompt = FlowState(vm.importPrompt)
        busy = FlowState(vm.transferBusy)
        reciter = FlowState(prefs.reciter)
        reminderEnabled = FlowState(prefs.reminderEnabled)
        reminderMinute = FlowState(prefs.reminderMinuteOfDay)
        reminderDays = FlowState(prefs.reminderDays)
        hijriOffset = FlowState(prefs.hijriOffset)
        uiTextStep = FlowState(prefs.uiTextStep)
    }

    /// Toasts for the backup events, the share sheet for "Send a copy", and the settings of an imported file. Call once from the screen.
    func bind(env: AppEnvironment, onShare: @escaping (String, String) -> Void) {
        guard events == nil else { return }
        let toaster = env.toaster
        let copy = env.copy
        events = FlowEvents(vm.events) { event in
            let transfer = copy.s7Settings.transfer
            switch onEnum(of: event) {
            case .exportSaved: toaster.show(transfer.exportSaved, kind: .success)
            case .exportFailed: toaster.show(transfer.exportFailed, kind: .error)
            case let .shareReady(ready): onShare(ready.location, ready.fileName)
            case let .importRejected(rejected):
                let text: String
                switch rejected.problem.ordinal {
                case 0: text = transfer.importNotBackup
                case 1: text = transfer.importNewer
                case 2: text = transfer.importCorrupt
                case 3: text = transfer.importOutOfRange
                default: text = transfer.importUnreadable
                }
                toaster.show(text, kind: .error)
            case .importDone: toaster.show(transfer.importDone, kind: .success)
            case .importFailed: toaster.show(transfer.importFailed, kind: .error)
            }
        }
        pendingTask = FlowEvents(vm.pendingSettings) { [weak self] pending in
            guard let self, let pending else { return }
            self.applyImported(pending, env: env)
        }
    }

    private func applyImported(_ settings: BackupSettings, env: AppEnvironment) {
        IosTransferApply.shared.apply(
            settings: settings, viewModel: vm,
            setLanguage: { env.setLanguage($0) },
            setThemeMode: { mode in env.setThemeMode(mode == .dark ? .dark : .light) },
            setPalette: { palette in
                switch palette {
                case .sand: env.setPalette(.sand)
                case .ocean: env.setPalette(.ocean)
                default: env.setPalette(.forest)
                }
            }
        )
        // "System" comes last in the file's order; the reveal above already ran for light / dark.
        if settings.themeFollowsSystem?.boolValue == true { env.setThemeMode(.system, reveal: false) }
        ReadingPrefs.shared.reload()
        vm.consumePendingSettings()
    }

    // MARK: Reading font

    func setFont(_ storage: String) {
        ReadingPrefs.shared.setStyle(storage: storage)
    }

    func setFontSize(_ size: Int) {
        ReadingPrefs.shared.setSize(size)
    }

    // MARK: Text and font

    func setUiTextStep(_ step: Int) { IosUi.shared.uiPrefs.setUiTextStep(value: Int32(step)) }

    /// A quick choice: the app text step and both reading sizes at once (`TextPresets`, the same values as Android).
    func apply(preset: TextPreset) {
        setUiTextStep(Int(preset.uiStep))
        ReadingPrefs.shared.setSize(Int(preset.arabic))
        ReadingPrefs.shared.setTranslationSize(Int(preset.translation))
    }

    // MARK: Reader preferences

    func setShowTranslation(_ on: Bool) { IosTransferApply.shared.setShowTranslation(viewModel: vm, value: on) }
    func setHighlight(_ on: Bool) { IosTransferApply.shared.setHighlightPlayingAyah(viewModel: vm, value: on) }
    func setAutoplay(_ on: Bool) { IosTransferApply.shared.setAutoplayOnOpen(viewModel: vm, value: on) }

    // MARK: Hijri correction

    func setHijriOffset(_ offset: Int) { vm.setHijriOffset(value: Int32(offset)) }

    // MARK: Reminder

    /// Turns the reminder on after the notification permission is granted (asked now); returns false (switch stays off) on refusal.
    func setReminder(_ on: Bool) async -> Bool {
        if !on {
            vm.setReminderEnabled(value: false)
            return true
        }
        let granted = await NotificationPermission.request()
        notificationsBlocked = !granted
        if granted { vm.setReminderEnabled(value: true) }
        return granted
    }

    /// Bit 0 Monday .. bit 6 Sunday; the last day cannot be switched off.
    func toggleReminderDay(_ index: Int) {
        let mask = Int(reminderDays.value.int32Value) ^ (1 << index)
        vm.setReminderDays(mask: Int32(mask))
    }

    func setReminderMinute(_ minute: Int) { vm.setReminderMinuteOfDay(value: Int32(minute)) }

    func refreshNotificationStatus() async {
        let denied = await NotificationPermission.status() == .denied
        notificationsBlocked = reminderEnabled.value.boolValue && denied
    }
}
