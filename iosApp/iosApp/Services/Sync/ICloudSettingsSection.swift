import ComposeApp
import SwiftUI

/// The iCloud block of Settings (Hifz+): the sync switch with its status and the restore from iCloud Drive. The copy to iCloud Drive is a
/// row of the backup sheet ([ICloudDriveCopyRow]), not a block of its own.
/// Without Hifz+ the rows open the paywall; without iCloud (not signed in, or no entitlement at run time) a calm note is shown and
/// nothing is changed. The plain file export / import below stays free for everyone.
struct ICloudSettingsSection: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.toaster) private var toaster
    let model: SettingsModel

    @State private var showPaywall = false
    @State private var showRestore = false
    @State private var note: String?

    private var center: SyncCenter { SyncCenter.shared }
    private var plus: Bool { HifzPlusStore.shared.isPlus }

    var body: some View {
        let t = SyncCopyKt.syncCopy(language: copy.language)
        SettingsSection(title: t.sectionTitle, footnote: note) {
            QhSwitchRow(title: t.syncTitle, isOn: switchBinding(t), description: statusLine(t), icon: "icloud",
                        iconTint: qh.colors.primary)
            QhNavRow(title: t.restoreTitle, icon: "icloud.and.arrow.down",
                     iconTint: qh.colors.primary) {
                guard requirePlus() else { return }
                center.refreshAvailability()
                guard center.availability != .signedOut else { note = t.signedOut; return }
                note = nil
                showRestore = true
            }
        }
        .fullScreenCover(isPresented: $showPaywall) { PaywallView() }
        .sheet(isPresented: $showRestore) { ICloudRestoreSheet(model: model, copy: t) }
        .onChange(of: center.receivedCount) { _, _ in toaster.show(t.received, kind: .success) }
        .onChange(of: center.problem) { _, problem in
            switch problem {
            case .newerFormat: note = t.newerFormat
            case .tooLarge: note = t.tooLarge
            case nil: break
            }
        }
        .task { center.refreshAvailability() }
    }

    // MARK: Pieces

    private func switchBinding(_ t: SyncCopy) -> Binding<Bool> {
        Binding(
            get: { plus && center.isEnabled },
            set: { on in
                if on {
                    guard requirePlus() else { return }
                    center.refreshAvailability()
                    switch center.availability {
                    case .ready:
                        note = nil
                        center.setEnabled(true)
                    case .signedOut: note = t.signedOut
                    case .unavailable: note = t.unavailable
                    }
                } else {
                    note = nil
                    center.setEnabled(false)
                }
            }
        )
    }

    /// Opens the paywall and returns false when Hifz+ is not active.
    private func requirePlus() -> Bool {
        if plus { return true }
        showPaywall = true
        return false
    }

    private func statusLine(_ t: SyncCopy) -> String {
        guard plus else { return t.needsPlus }
        guard center.isEnabled else { return t.statusOff }
        if center.isSyncing { return t.statusSyncing }
        guard let last = center.lastSyncAt else { return t.statusNever }
        return t.statusLast(date: last.formatted(date: .abbreviated, time: .shortened))
    }

}

/// «Копия в iCloud Drive» as a row of the backup sheet (Hifz+): saves a copy there. Without Hifz+ it opens the paywall; without iCloud a
/// calm note replaces the line under the title and nothing is changed.
struct ICloudDriveCopyRow: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.toaster) private var toaster

    @State private var showPaywall = false
    @State private var savingCopy = false
    @State private var note: String?
    @State private var lastCopy: Date? = ICloudDrive.lastBackup

    private var center: SyncCenter { SyncCenter.shared }
    private var plus: Bool { HifzPlusStore.shared.isPlus }

    var body: some View {
        let t = SyncCopyKt.syncCopy(language: copy.language)
        QhNavRow(title: t.driveTitle, description: note ?? driveLine(t), icon: "icloud.and.arrow.up", iconTint: qh.colors.primary) {
            guard plus else { showPaywall = true; return }
            Task { await saveCopy(t) }
        }
        .disabled(savingCopy)
        .fullScreenCover(isPresented: $showPaywall) { PaywallView() }
    }

    private func driveLine(_ t: SyncCopy) -> String {
        guard plus else { return t.needsPlus }
        guard let lastCopy else { return t.driveDescription }
        return t.driveLast(date: lastCopy.formatted(date: .abbreviated, time: .shortened))
    }

    private func saveCopy(_ t: SyncCopy) async {
        savingCopy = true
        defer { savingCopy = false }
        center.refreshAvailability()
        guard center.availability != .signedOut else { note = t.signedOut; return }
        if await center.saveDriveCopy() {
            note = nil
            lastCopy = ICloudDrive.lastBackup
            toaster.show(t.driveSaved, kind: .success)
        } else {
            note = t.unavailable
            toaster.show(t.driveFailed, kind: .error)
        }
    }
}

/// The copies in iCloud Drive; a tap hands one to the same "Restore from a file" confirmation as the file import.
private struct ICloudRestoreSheet: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.qh) private var qh
    @Environment(\.toaster) private var toaster
    let model: SettingsModel
    let copy: SyncCopy

    @State private var items: [ICloudDrive.Backup]?
    @State private var opening: String?

    var body: some View {
        NavigationStack {
            Group {
                if let items {
                    if items.isEmpty {
                        Text(copy.restoreEmpty).qhText({ $0.body }, color: { $0.inkSecondary }).padding(QhSpacing.x4)
                    } else {
                        List(items) { item in
                            Button { Track.tap("icloud_restore_item"); Task { await open(item) } } label: {
                                HStack {
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(item.date == .distantPast ? item.name : item.date.formatted(date: .long, time: .shortened))
                                        Text(item.name).font(.caption).foregroundStyle(qh.colors.inkSecondary)
                                    }
                                    Spacer()
                                    if opening == item.name { ProgressView() }
                                }
                            }
                            .disabled(opening != nil)
                        }
                    }
                } else {
                    ProgressView()
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .navigationTitle(copy.restoreSheetTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(copy.cancel) { Track.tap("icloud_restore_cancel"); dismiss() } }
            }
        }
        .task { items = await ICloudDrive.list() }
    }

    private func open(_ item: ICloudDrive.Backup) async {
        opening = item.name
        defer { opening = nil }
        guard let location = await ICloudDrive.stage(item) else {
            toaster.show(copy.restoreFailed, kind: .error)
            return
        }
        dismiss()
        model.vm.importFrom(location: location)
    }
}
