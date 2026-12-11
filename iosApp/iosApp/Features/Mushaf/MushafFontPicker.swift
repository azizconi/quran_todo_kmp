import ComposeApp
import SwiftUI

/// The first-open choice of the printed font of the mushaf (owner 2026-12-05): a card per font with the same real sample (the first lines
/// of Al-Fatihah) drawn in that font, a switch for the full width and «Готово». The pick is a draft until «Готово»; closing the sheet keeps
/// what the person had, and the sheet is not offered again (`UiPrefs.markMushafPickerShown`).
struct MushafFontPickerSheet: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    @State private var picked: MushafFontChoice = MushafFontPickerSheet.current()
    @State private var wide = IosUi.shared.uiPrefs.mushafFullWidth.value.boolValue

    /// The card of the saved choice.
    static func current() -> MushafFontChoice {
        let prefs = IosUi.shared.uiPrefs
        let edition = prefs.mushafEdition.value
        let compact = prefs.mushafCompact.value.boolValue
        return MushafFontChoice.allCases.first { $0.edition == edition && $0.compact == (compact && edition == .v2) } ?? .v1
    }

    var body: some View {
        let rv = copy.readerVoice
        ScrollView {
            VStack(alignment: .leading, spacing: QhSpacing.x4) {
                Text(rv.mushafPickerTitle).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
                MushafFontCards(selected: picked) { picked = $0 }
                QhCard(padding: 0) {
                    QhSwitchRow(title: rv.mushafFullWidth, isOn: Binding(get: { wide }, set: { Track.tap("mushaf_full_width"); wide = $0 }))
                }
            }
            .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x5).padding(.bottom, QhSpacing.x8)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            QhButton(rv.mushafPickerDone, fullWidth: true) {
                Track.tap("mushaf_font_picker_done")
                let prefs = IosUi.shared.uiPrefs
                prefs.setMushafChoice(choice: picked)
                prefs.setMushafFullWidth(value: wide)
                dismiss()
            }
            .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x3)
            .background(qh.colors.surface)
        }
        .qhSheetStyle([.large])
    }
}

/// One card per `MushafFontChoice`: the sample, the name and a short caption. `onPick` runs after the tap `mushaf_font_<key>` is logged.
struct MushafFontCards: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let selected: MushafFontChoice
    let onPick: (MushafFontChoice) -> Void

    private func name(_ value: MushafFontChoice) -> String {
        let rv = copy.readerVoice
        switch value {
        case .v1: return rv.mushafFontV1
        case .v2: return rv.mushafFontV2
        case .v2Compact: return rv.mushafFontV2Compact
        case .tajweed: return rv.mushafFontTajweed
        }
    }

    private func caption(_ value: MushafFontChoice) -> String {
        let rv = copy.readerVoice
        switch value {
        case .v1: return rv.mushafCaptionV1
        case .v2: return rv.mushafCaptionV2
        case .v2Compact: return rv.mushafCaptionV2Compact
        case .tajweed: return rv.mushafCaptionTajweed
        }
    }

    var body: some View {
        VStack(spacing: QhSpacing.x2) {
            ForEach(Array(MushafFontChoice.allCases.enumerated()), id: \.offset) { _, value in
                let on = value == selected
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    MushafFontSample(choice: value)
                    HStack(spacing: QhSpacing.x2) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(name(value)).qhText({ $0.title2 }).lineLimit(2)
                            Text(caption(value)).qhText({ $0.callout }, color: { $0.inkSecondary })
                        }
                        Spacer(minLength: 0)
                        if on {
                            Image(systemName: "checkmark").font(.system(size: 15, weight: .bold)).foregroundStyle(qh.colors.primary)
                                .accessibilityHidden(true)
                        }
                    }
                }
                .padding(QhSpacing.x3)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 22, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: 22, style: .continuous)
                        .strokeBorder(on ? qh.colors.primary : qh.colors.hairline, lineWidth: on ? 2 : 1)
                )
                .contentShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
                .pressable(shape: RoundedRectangle(cornerRadius: 22, style: .continuous)) {
                    guard value != selected else { return }
                    Track.tap("mushaf_font_\(value.key)")
                    QhHaptics.shared.perform(.segment)
                    onPick(value)
                }
                .accessibilityElement(children: .combine)
                .accessibilityAddTraits(on ? [.isButton, .isSelected] : .isButton)
            }
        }
    }
}

/// The first three lines of Al-Fatihah in the page font of `choice`, on light paper (the colour fonts draw their light palette). A quiet
/// placeholder stands in while the font comes (a few kB, downloaded once); offline and never fetched, it stays.
struct MushafFontSample: View {
    let choice: MushafFontChoice
    @State private var data: MushafPageData?
    @State private var width: CGFloat = 300
    private let lines = 3
    private let paper = Color(red: 0.984, green: 0.965, blue: 0.918)
    private let ink = Color(red: 0.118, green: 0.106, blue: 0.086)

    var body: some View {
        // Page 1 has lines up to 11.1 em wide; the compact print draws its glyphs as much larger as its narrower margin allows.
        let unit = min((width - 20) / 12.4, 30)
        let size = choice.compact ? unit * MushafLayout.compactGain() : unit
        let lineHeight = unit * 1.9
        ZStack {
            if let data {
                VStack(spacing: 0) {
                    ForEach(Array(wordLines(data).prefix(lines).enumerated()), id: \.offset) { _, words in
                        HStack(spacing: size * 0.2) {
                            ForEach(Array(words.enumerated()), id: \.offset) { _, glyph in
                                Text(glyph).font(.custom(data.fontName, fixedSize: size)).foregroundStyle(ink).lineLimit(1)
                            }
                        }
                        .environment(\.layoutDirection, .rightToLeft)
                        .frame(height: lineHeight)
                    }
                }
            } else {
                VStack(spacing: lineHeight - 14) {
                    ForEach(0..<lines, id: \.self) { _ in
                        Capsule().fill(ink.opacity(0.08)).frame(width: (width - 20) * 0.8, height: 14)
                    }
                }
            }
        }
        .frame(maxWidth: .infinity)
        .frame(height: lineHeight * CGFloat(lines) + 24)
        .background(paper, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { width = $0 }
        .environment(\.layoutDirection, .leftToRight)
        .task(id: choice.edition.key) {
            // A fresh install has no font yet: it is downloaded on the first try, so a failed one (no network yet, a slow start) is tried again
            // a few times instead of leaving the grey placeholder for good.
            for attempt in 0..<6 {
                if let sample = await MushafPageService.shared.sample(choice.edition) { data = sample; return }
                try? await Task.sleep(for: .seconds(1.5 * Double(attempt + 1)))
                if Task.isCancelled { return }
            }
        }
        .accessibilityHidden(true)
    }

    private func wordLines(_ data: MushafPageData) -> [[String]] {
        data.page.lines.compactMap { line in
            if case .words(let w) = onEnum(of: line) { return w.words.map { $0.glyph } }
            return nil
        }
    }
}
