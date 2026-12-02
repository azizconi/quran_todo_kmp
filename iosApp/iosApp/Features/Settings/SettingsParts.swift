import ComposeApp
import SwiftUI
import UIKit

// MARK: - Palette swatches

/// The three palettes painted with their real tokens; the selected one pops with a ring and a check. Changing it plays the reveal.
struct PaletteSwatches: View {
    @Environment(\.qh) private var qh
    let selected: QhThemePalette
    let labels: [String]
    let onSelect: (QhThemePalette) -> Void

    var body: some View {
        HStack(alignment: .top, spacing: QhSpacing.x3) {
            ForEach(Array(QhThemePalette.allCases.enumerated()), id: \.element) { index, palette in
                swatch(palette, label: labels[safe: index] ?? palette.rawValue)
            }
        }
    }

    private func swatch(_ palette: QhThemePalette, label: String) -> some View {
        let colors = QhColors.resolve(dark: qh.isDark, palette: palette)
        let isSelected = palette == selected
        return VStack(spacing: 6) {
            ZStack {
                Circle().fill(colors.bg)
                // Half the disc in the primary, a gold dot: the palette in one glance.
                Circle().fill(colors.primary).mask(
                    Rectangle().frame(width: 28, height: 56).offset(x: 14)
                )
                Circle().fill(colors.gold).frame(width: 14, height: 14).offset(x: -14, y: 14)
            }
            .frame(width: 56, height: 56)
            .clipShape(Circle())
            .overlay(Circle().strokeBorder(qh.colors.hairline, lineWidth: 1))
            .padding(4)
            .overlay(Circle().strokeBorder(qh.colors.primary, lineWidth: 2).opacity(isSelected ? 1 : 0))
            .overlay(alignment: .bottomTrailing) {
                if isSelected {
                    Image(systemName: "checkmark").qhIcon(10, weight: .bold, relativeTo: .caption)
                        .foregroundStyle(qh.colors.onPrimary)
                        .frame(width: 20, height: 20)
                        .background(qh.colors.primary, in: Circle())
                        .overlay(Circle().strokeBorder(qh.colors.surface, lineWidth: 2))
                        .transition(.scale(scale: 0.3).combined(with: .opacity))
                }
            }
            .scaleEffect(isSelected ? 1.04 : 1)
        }
        .frame(maxWidth: .infinity, minHeight: 44)
        .contentShape(Rectangle())
        .onTapGesture { Track.tap("settings_tap");
            guard !isSelected else { return }
            QhHaptics.shared.perform(.segment)
            withQhAnimation(QhMotion.bouncy) { onSelect(palette) }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
        .accessibilityAddTraits(isSelected ? [.isButton, .isSelected] : .isButton)
    }
}

// MARK: - Reading fonts

/// The seven reading fonts of Kotlin `ReadingFontStyle` with the face to draw them in.
struct ReadingFontChoice: Identifiable, Hashable {
    let storage: String
    let name: String
    let family: String?
    let postScript: String?
    var id: String { storage }

    /// A usable font name (a face that is not registered falls back to the system's Arabic face).
    func font(size: CGFloat) -> Font {
        if let postScript, UIFont(name: postScript, size: size) != nil { return .custom(postScript, size: size) }
        if let family, let first = UIFont.fontNames(forFamilyName: family).first { return .custom(first, size: size) }
        return .system(size: size)
    }

    static let all: [ReadingFontChoice] = [
        .init(storage: "madinah_mushaf", name: "Madinah", family: nil, postScript: "KFGQPCHafsEx1UthmanicScript-Reg"),
        .init(storage: "amiri_quran", name: "Amiri", family: nil, postScript: "AmiriQuran-Regular"),
        .init(storage: "scheherazade_new", name: "Scheherazade", family: nil, postScript: "ScheherazadeNew-Regular"),
        .init(storage: "noto_naskh_arabic", name: "Naskh", family: nil, postScript: "NotoNaskhArabic-Regular"),
        .init(storage: "lateef", name: "Lateef", family: nil, postScript: "Lateef-Regular"),
        .init(storage: "noto_nastaliq_urdu", name: "Nastaliq", family: nil, postScript: "NotoNastaliqUrdu-Regular"),
        .init(storage: "aref_ruqaa_ink", name: "Ruqaa", family: "Aref Ruqaa Ink", postScript: nil),
    ]
}

func fontShortName(_ storage: String) -> String {
    ReadingFontChoice.all.first { $0.storage == storage }?.name ?? "Madinah"
}

// MARK: - Language sheet

/// The app language: a `Form` in a sheet. A choice applies at once (the whole UI follows), so the only button is "Done".
struct LanguageSheet: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.dismiss) private var dismiss
    private var env: AppEnvironment { AppEnvironment.shared }

    var body: some View {
        NavigationStack {
            Form {
                Group {
                    Section {
                        ForEach(Array(AppLanguage.allCases), id: \.self) { language in
                            let selected = language == env.language
                            Button { Track.tap("settings_set_language");
                                QhHaptics.shared.perform(.segment)
                                env.setLanguage(language)
                            } label: {
                                HStack(spacing: QhSpacing.x3) {
                                    Text(language.nativeLabel).qhText({ $0.body })
                                    Spacer(minLength: QhSpacing.x2)
                                    if selected {
                                        Image(systemName: "checkmark").foregroundStyle(qh.colors.primary).accessibilityHidden(true)
                                    }
                                }
                                .frame(minHeight: 44)
                                .contentShape(Rectangle())
                            }
                            .buttonStyle(.plain)
                            .accessibilityLabel(language.nativeLabel)
                            .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
                        }
                    }.qhRows()
                }
                .qhInList()
            }
            .qhSettingsForm()
            .navigationTitle(copy.s7Settings.languageSheetTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) { Button(copy.s7Settings.native.done) { Track.tap("settings_done"); dismiss() }.fontWeight(.semibold) }
            }
        }
        .presentationDetents([.medium, .large])
        .trackDismiss()
        .presentationDragIndicator(.visible)
    }
}

// MARK: - Backup sheet

struct BackupSheet: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.dismiss) private var dismiss
    let choose: (BackupAction) -> Void

    var body: some View {
        let t = copy.s7Settings.transfer
        NavigationStack {
            Form {
                Group {
                    Section(footer: Text(copy.transferFootnote)) {
                        QhNavRow(title: t.saveTitle, icon: "square.and.arrow.down", iconTint: qh.colors.primary) { Track.tap("settings_save_title");
                            choose(.save); dismiss()
                        }
                        QhNavRow(title: t.shareTitle, icon: "square.and.arrow.up", iconTint: qh.colors.gold) { Track.tap("settings_share_title");
                            choose(.share); dismiss()
                        }
                        QhNavRow(title: t.restoreTitle, description: t.restoreDescription, icon: "doc.badge.arrow.up", iconTint: qh.colors.danger) { Track.tap("settings_restore_title");
                            choose(.restore); dismiss()
                        }
                        // The copy in iCloud Drive (Hifz+) is a row of this sheet, not a block of Settings of its own.
                        if HifzPlusStore.shared.isAvailable { ICloudDriveCopyRow() }
                    }.qhRows()
                }
                .qhInList()
            }
            .qhSettingsForm()
            .navigationTitle(t.backupTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(t.cancel) { Track.tap("settings_cancel"); dismiss() } }
            }
        }
        .presentationDetents([.medium, .large])
        .trackDismiss()
        .presentationDragIndicator(.visible)
    }
}

// MARK: - Reciter sheet

/// The reciters in three groups with a sample button (Surah 112:1 on the app's one player); the chosen one has a check. A choice
/// applies at once and the sheet stays open to compare, so the only button is "Done".
struct ReciterSheet: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.dismiss) private var dismiss
    @Environment(\.toaster) private var toaster
    let model: SettingsModel
    @State private var preview = FlowState(IosUi.shared.reciterPreview.state)
    @State private var failures: FlowEvents<KotlinUnit>?
    private var env: AppEnvironment { AppEnvironment.shared }

    var body: some View {
        let audio = copy.s7Audio
        NavigationStack {
            Form {
                Group {
                    ForEach([ReciterGroup.teaching, .murattal, .mujawwad], id: \.self) { group in
                        Section {
                            ForEach(Reciters.shared.inGroup(group: group), id: \.id) { reciter in row(reciter, audio: audio) }
                        } header: {
                            Text(audio.groupTitle(group: group)).textCase(nil)
                        } footer: {
                            if group == .teaching { Text(audio.groupTeachingHint) }
                        }.qhRows()
                    }
                }
                .qhInList()
            }
            .qhSettingsForm()
            .navigationTitle(audio.reciterSheetTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) { Button(copy.s7Settings.native.done) { Track.tap("settings_done_2"); dismiss() }.fontWeight(.semibold) }
            }
        }
        .presentationDetents([.large])
        .trackDismiss()
        .presentationDragIndicator(.visible)
        .onAppear {
            failures = FlowEvents(IosUi.shared.reciterPreview.failures) { _ in toaster.show(audio.sampleFailed, kind: .error) }
        }
        .onDisappear { IosUi.shared.reciterPreview.stop() }
    }

    private func row(_ reciter: Reciter, audio: AudioCopy) -> some View {
        let selected = model.reciter.value.id == reciter.id
        let state = sampleState(reciter)
        return HStack(spacing: QhSpacing.x2) {
            Button { Track.tap("settings_checkmark");
                QhHaptics.shared.perform(.segment)
                withQhAnimation(QhMotion.snappy) { model.vm.setReciter(value: reciter) }
            } label: {
                HStack(spacing: QhSpacing.x3) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(reciter.name(language: env.language)).qhText({ $0.body })
                        Text(audio.styleOf(reciter: reciter)).qhText({ $0.label.weight("Regular") }, color: { $0.inkSecondary })
                    }
                    Spacer(minLength: QhSpacing.x2)
                    if selected {
                        Image(systemName: "checkmark").foregroundStyle(qh.colors.primary).accessibilityHidden(true)
                    }
                }
                .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
                .contentShape(Rectangle())
            }
            .buttonStyle(.borderless)
            .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
            Button { Track.tap("settings_toggle");
                QhHaptics.shared.perform(.tick)
                IosUi.shared.reciterPreview.toggle(reciter: reciter)
            } label: {
                ZStack {
                    Circle().fill(state == .idle ? qh.colors.surfaceStrong : qh.colors.primary)
                    switch state {
                    case .idle: Image(systemName: "play.fill").foregroundStyle(qh.colors.ink)
                    case .loading: DotSpinner(color: qh.colors.onPrimary)
                    case .playing: Image(systemName: "stop.fill").foregroundStyle(qh.colors.onPrimary)
                    }
                }
                .qhIcon(14, weight: .bold, relativeTo: .body)
                .frame(width: 44, height: 44)
            }
            .buttonStyle(.borderless)
            .accessibilityLabel(state == .playing ? audio.stopSample : audio.playSample)
        }
    }

    private enum Sample { case idle, loading, playing }

    private func sampleState(_ reciter: Reciter) -> Sample {
        switch onEnum(of: preview.value) {
        case .idle: return .idle
        case let .loading(l): return l.reciterId == reciter.id ? .loading : .idle
        case let .playing(p): return p.reciterId == reciter.id ? .playing : .idle
        }
    }
}
