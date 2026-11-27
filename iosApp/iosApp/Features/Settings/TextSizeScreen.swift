import ComposeApp
import SwiftUI

/// «Текст и шрифт» (UX26): one place for the size of the text of the app, of the Arabic and of the translation, with a live preview
/// pinned to the top (1:2 of Al-Fatiha in the chosen face and sizes, its translation in the person's edition from the bundled QuranEnc
/// files, offline). Three quick choices set all three sizes at once. Also reached from «Aa» in the reader (`Route.textSize`).
struct TextSizeScreen: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.dynamicTypeSize) private var dynamicType
    @State private var model = SettingsModel()
    @State private var translation: String?
    @State private var previewHeight: CGFloat = 0
    private var reading: ReadingPrefs { ReadingPrefs.shared }

    var body: some View {
        let f = copy.s7Settings.form
        let edition = TranslationChoiceModel.shared.edition(for: copy.language)
        Form {
            presets(f)
            appText(f)
            arabic(f)
            translationSize(f)
        }
        .qhSettingsForm()
        .navigationTitle(f.textAndFont)
        .navigationBarTitleDisplayMode(.inline)
        .safeAreaInset(edge: .top, spacing: 0) { pinnedPreview(f) }
        .task(id: edition.key) {
            translation = try? await ReadingPreviewSource.shared.translation(language: copy.language)
        }
    }

    // MARK: Preview

    /// The preview stays visible while the sliders scroll. It is as tall as its text (measured, so a short ayah leaves no empty band);
    /// when it would take too much of the screen (Arabic 70 + translation 40 at a large Dynamic Type), it scrolls inside its own frame
    /// instead of cutting the text.
    private func pinnedPreview(_ f: SettingsFormCopy) -> some View {
        ScrollView {
            preview(f).onGeometryChange(for: CGFloat.self) { $0.size.height } action: { previewHeight = $0 }
        }
        .scrollBounceBehavior(.basedOnSize)
        .frame(height: previewHeight > 0 ? min(previewHeight, 320) : 180)
        .padding(.horizontal, QhSpacing.screen)
        .padding(.vertical, QhSpacing.x2)
        .background(.bar)
    }

    private func preview(_ f: SettingsFormCopy) -> some View {
        ReadingPreview(uiSample: f.previewUiSample, arabic: ReadingPreviewSource.shared.ARABIC, face: reading.face,
                       arabicSize: CGFloat(reading.size), translation: translation, translationSize: CGFloat(reading.translationSize))
    }

    // MARK: Presets

    private func presets(_ f: SettingsFormCopy) -> some View {
        let step = Int32(truncating: model.uiTextStep.value)
        let current = TextPresets.shared.match(uiStep: step, arabic: Int32(reading.size), translation: Int32(reading.translationSize))
        let layout = dynamicType.isAccessibilitySize ? AnyLayout(VStackLayout(spacing: QhSpacing.x2)) : AnyLayout(HStackLayout(spacing: QhSpacing.x2))
        return Section(f.presetsTitle) {
            layout {
                ForEach(TextPresets.shared.all, id: \.id) { preset in
                    presetButton(preset, name: f.presetName(id: preset.id), selected: current?.id == preset.id)
                }
            }
            .listRowInsets(EdgeInsets(top: QhSpacing.x2, leading: QhSpacing.x3, bottom: QhSpacing.x2, trailing: QhSpacing.x3))
        }
    }

    private func presetButton(_ preset: TextPreset, name: String, selected: Bool) -> some View {
        Button {
            QhHaptics.shared.perform(.segment)
            model.apply(preset: preset)
        } label: {
            Text(name)
                .qhText({ $0.title2 }, color: { selected ? $0.onPrimary : $0.ink })
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity, minHeight: 56)
                .padding(.horizontal, QhSpacing.x2)
                .background(selected ? qh.colors.primary : qh.colors.primaryContainer, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
        }
        .buttonStyle(.borderless)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }

    // MARK: Text of the app

    private func appText(_ f: SettingsFormCopy) -> some View {
        let step = Int(truncating: model.uiTextStep.value)
        let max = Int(UiPrefsKt.UI_TEXT_STEP_MAX)
        return Section {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                Text(f.stepLabel(step: Int32(step))).qhText({ $0.title2 }, color: { $0.primary })
                sizeStepper(value: Binding(get: { Double(step) }, set: { model.setUiTextStep(Int($0.rounded())) }),
                            range: 0...Double(max), step: 1, label: f.appTextTitle, valueText: f.stepLabel(step: Int32(step)),
                            smaller: f.smaller, larger: f.larger)
            }
        } header: {
            Text(f.appTextTitle).textCase(nil)
        } footer: {
            Text(f.systemFootnoteIos)
        }
    }

    // MARK: Arabic

    private func arabic(_ f: SettingsFormCopy) -> some View {
        Section {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                Text("\(reading.size)").qhText({ $0.title2 }, color: { $0.primary }).contentTransition(.numericText(value: Double(reading.size)))
                sizeStepper(value: Binding(get: { Double(reading.size) }, set: { reading.setSize(Int($0.rounded())) }),
                            range: Double(ReadingPrefs.minSize)...Double(ReadingPrefs.maxSize), step: 1, label: f.arabicTitle,
                            valueText: "\(reading.size)", smaller: f.smaller, larger: f.larger)
            }
            fonts(f)
            resetButton(f) { reading.setSize(ReadingPrefs.defaultSize) }
        } header: {
            Text(f.arabicTitle).textCase(nil)
        }
    }

    private func fonts(_ f: SettingsFormCopy) -> some View {
        let current = reading.styleStorage
        return VStack(alignment: .leading, spacing: QhSpacing.x2) {
            Text(f.fontTitle).qhText({ $0.body })
            ScrollView(.horizontal) {
                HStack(spacing: QhSpacing.x3) {
                    ForEach(ReadingFontChoice.all) { choice in fontChip(choice, selected: choice.storage == current) }
                }
                .padding(.vertical, 2)
            }
            .scrollIndicators(.hidden)
        }
    }

    private func fontChip(_ choice: ReadingFontChoice, selected: Bool) -> some View {
        Button {
            QhHaptics.shared.perform(.segment)
            reading.setStyle(storage: choice.storage)
        } label: {
            VStack(spacing: QhSpacing.x2) {
                Text("بِسْمِ").font(choice.font(size: 30)).foregroundStyle(qh.colors.ink)
                    .environment(\.layoutDirection, .rightToLeft).frame(height: 56)
                Text(choice.name).qhText({ $0.label }, color: { selected ? $0.primary : $0.inkSecondary })
            }
            .frame(width: 104).padding(.vertical, QhSpacing.x3)
            .background(selected ? qh.colors.primaryContainer : qh.colors.surfaceMuted, in: qh.shapes.mdShape)
            .overlay(qh.shapes.mdShape.strokeBorder(selected ? qh.colors.primary : .clear, lineWidth: 2))
            .overlay(alignment: .topTrailing) {
                if selected {
                    Image(systemName: "checkmark.circle.fill").foregroundStyle(qh.colors.primary).padding(6).accessibilityHidden(true)
                }
            }
        }
        .buttonStyle(.borderless)
        .accessibilityLabel(choice.name)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }

    // MARK: Translation

    private func translationSize(_ f: SettingsFormCopy) -> some View {
        Section {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                Text("\(reading.translationSize)").qhText({ $0.title2 }, color: { $0.primary })
                    .contentTransition(.numericText(value: Double(reading.translationSize)))
                sizeStepper(value: Binding(get: { Double(reading.translationSize) }, set: { reading.setTranslationSize(Int($0.rounded())) }),
                            range: Double(ReadingPrefs.minTranslationSize)...Double(ReadingPrefs.maxTranslationSize), step: 1,
                            label: f.translationTitle, valueText: "\(reading.translationSize)", smaller: f.smaller, larger: f.larger)
            }
            resetButton(f) { reading.setTranslationSize(Int(ReadingSizes.shared.TRANSLATION_DEFAULT)) }
        } header: {
            Text(f.translationTitle).textCase(nil)
        }
    }

    // MARK: Pieces

    /// A slider with a visible «−» at the left end and «+» at the right (a thumb is not the only way to change it, and both are 44 pt).
    private func sizeStepper(value: Binding<Double>, range: ClosedRange<Double>, step: Double, label: String, valueText: String,
                             smaller: String, larger: String) -> some View {
        HStack(spacing: QhSpacing.x1) {
            stepButton("minus", label: smaller, enabled: value.wrappedValue > range.lowerBound) {
                value.wrappedValue = max(range.lowerBound, value.wrappedValue - step)
            }
            QhSlider(value: value, range: range, step: step)
                .accessibilityLabel(label)
                .accessibilityValue(valueText)
            stepButton("plus", label: larger, enabled: value.wrappedValue < range.upperBound) {
                value.wrappedValue = min(range.upperBound, value.wrappedValue + step)
            }
        }
    }

    private func stepButton(_ symbol: String, label: String, enabled: Bool, action: @escaping () -> Void) -> some View {
        Button {
            QhHaptics.shared.perform(.step)
            action()
        } label: {
            Image(systemName: symbol).qhIcon(17, weight: .semibold, relativeTo: .body)
                .foregroundStyle(enabled ? qh.colors.ink : qh.colors.inkTertiary)
                .frame(width: 44, height: 44)
                .background(Circle().fill(qh.colors.surfaceStrong))
        }
        .buttonStyle(.borderless)
        .disabled(!enabled)
        .accessibilityLabel(label)
    }

    private func resetButton(_ f: SettingsFormCopy, action: @escaping () -> Void) -> some View {
        Button {
            QhHaptics.shared.perform(.tick)
            action()
        } label: {
            Text(f.reset).qhText({ $0.body }, color: { $0.primary }).frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
        }
        .buttonStyle(.borderless)
    }
}
