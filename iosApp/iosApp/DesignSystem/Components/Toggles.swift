import SwiftUI

/// The iOS Settings style tile: a 28pt continuous rounded square filled with `tint`, an SF Symbol inside. Leading icon of settings rows.
struct QhIconTile: View {
    @Environment(\.qh) private var qh
    let icon: String
    var tint: Color?
    @ScaledMetric(relativeTo: .body) private var side: CGFloat = 28

    var body: some View {
        let color = tint ?? qh.colors.primary
        Image(systemName: icon)
            .qhIcon(14, weight: .semibold, relativeTo: .body)
            .foregroundStyle(qh.isDark ? Color.black.opacity(0.75) : Color.white)
            .frame(width: side, height: side)
            .background(color, in: RoundedRectangle(cornerRadius: side * 0.23, style: .continuous))
            .accessibilityHidden(true)
    }
}

/// Hairline between rows of one group inside a `QhCard(padding: 0)`. `startIndent` aligns it with the text after the icon tile.
/// Not needed in a `List`/`Form`: the system draws its own separators.
struct QhRowDivider: View {
    @Environment(\.qh) private var qh
    var startIndent: CGFloat = 56

    var body: some View {
        Rectangle().fill(qh.colors.hairline).frame(height: 1 / UIScreen.main.scale).padding(.leading, startIndent)
    }
}

/// The text block of a settings row: a body title and a smaller secondary description.
private struct RowText: View {
    @Environment(\.isEnabled) private var isEnabled
    let title: String
    var description: String?

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title).qhText({ $0.body }, color: { isEnabled ? $0.ink : $0.inkTertiary })
            if let description {
                Text(description).qhText({ $0.label.weight("Regular") }, color: { $0.inkSecondary })
            }
        }
    }
}

/// The leading icon plus the text block. At accessibility text sizes the icon goes above the text (as in the system Settings), so the
/// text gets the full width and words never break in the middle.
private struct RowLabel: View {
    @Environment(\.qh) private var qh
    @Environment(\.isEnabled) private var isEnabled
    @Environment(\.dynamicTypeSize) private var dynamicType
    let title: String
    var description: String?
    var icon: String?
    var iconTint: Color?

    var body: some View {
        let layout = dynamicType.isAccessibilitySize
            ? AnyLayout(VStackLayout(alignment: .leading, spacing: QhSpacing.x2))
            : AnyLayout(HStackLayout(spacing: QhSpacing.x3))
        layout {
            if let icon { QhIconTile(icon: icon, tint: isEnabled ? iconTint : qh.colors.inkTertiary) }
            RowText(title: title, description: description)
        }
    }
}

/// Row padding: inside a `List`/`Form` (`qhInList`) the row provides it; in a card the row pads itself.
private struct QhSettingsRowFrame: ViewModifier {
    @Environment(\.qhInList) private var inList
    func body(content: Content) -> some View {
        if inList {
            content.frame(maxWidth: .infinity, alignment: .leading).contentShape(Rectangle())
        } else {
            content
                .padding(.horizontal, QhSpacing.card)
                .padding(.vertical, QhSpacing.x3)
                .frame(maxWidth: .infinity, minHeight: 52, alignment: .leading)
                .contentShape(Rectangle())
        }
    }
}

/// A settings row with a system `Toggle`. In a card the whole row toggles (with the segment haptic); in a `List`/`Form` it is a normal row.
/// Put several rows in a `QhCard(padding: 0)` separated by `QhRowDivider`.
struct QhSwitchRow: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhInList) private var inList
    let title: String
    @Binding var isOn: Bool
    var description: String?
    var icon: String?
    var iconTint: Color?

    var body: some View {
        let toggle = Toggle(isOn: $isOn) {
            RowLabel(title: title, description: description, icon: icon, iconTint: iconTint)
        }
        .tint(qh.colors.primary)
        Group {
            if inList {
                toggle
            } else {
                toggle.toggleStyle(WholeRowSwitchStyle())
            }
        }
        .modifier(QhSettingsRowFrame())
        .onChange(of: isOn) { _, _ in QhHaptics.shared.perform(.segment) }
    }
}

/// A system switch whose label area toggles it too (cards have no row to tap, unlike `List`).
private struct WholeRowSwitchStyle: ToggleStyle {
    func makeBody(configuration: Configuration) -> some View {
        HStack(spacing: QhSpacing.x2) {
            configuration.label
            Spacer(minLength: QhSpacing.x2)
            Toggle("", isOn: configuration.$isOn).labelsHidden().toggleStyle(.switch)
        }
        .contentShape(Rectangle())
        .onTapGesture { configuration.isOn.toggle() }
        .accessibilityElement(children: .combine)
    }
}

/// A settings row that opens something: a `Button` with a trailing chevron, the look of a navigation row in a `Form`.
struct QhNavRow: View {
    @Environment(\.qh) private var qh
    let title: String
    var description: String?
    var icon: String?
    var iconTint: Color?
    let action: () -> Void

    var body: some View {
        HStack(spacing: QhSpacing.x2) {
            RowLabel(title: title, description: description, icon: icon, iconTint: iconTint)
            Spacer(minLength: QhSpacing.x2)
            Image(systemName: "chevron.right").qhIcon(13, weight: .semibold, relativeTo: .footnote).foregroundStyle(qh.colors.inkTertiary)
                .accessibilityHidden(true)
        }
        .modifier(QhSettingsRowFrame())
        .pressable(scale: 0.99, action: action)
        .accessibilityElement(children: .combine)
    }
}

/// A settings row that shows a `value` on the right (`LabeledContent`); with `action` it is a button with a chevron.
struct QhValueRow: View {
    @Environment(\.qh) private var qh
    let title: String
    let value: String
    var description: String?
    var icon: String?
    var iconTint: Color?
    var action: (() -> Void)?

    var body: some View {
        let row = LabeledContent {
            HStack(spacing: QhSpacing.x1) {
                Text(value).qhText({ $0.body }, color: { $0.inkSecondary })
                if action != nil {
                    Image(systemName: "chevron.right").qhIcon(13, weight: .semibold, relativeTo: .footnote)
                        .foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
                }
            }
        } label: {
            RowLabel(title: title, description: description, icon: icon, iconTint: iconTint)
        }
        .modifier(QhSettingsRowFrame())
        if let action {
            row.pressable(scale: 0.99, action: action).accessibilityElement(children: .combine)
        } else {
            row.accessibilityElement(children: .combine)
        }
    }
}

/// The system slider in our colours that plays the step haptic whenever the value crosses a step.
/// With `step` > 0 every discrete value is a step; a continuous slider ticks every 5% of its range.
struct QhSlider: View {
    @Environment(\.qh) private var qh
    @Binding var value: Double
    var range: ClosedRange<Double> = 0...1
    var step: Double?
    var onEditingChanged: (Bool) -> Void = { _ in }
    @State private var lastStep = Int.min

    private func stepOf(_ v: Double) -> Int {
        let span = range.upperBound - range.lowerBound
        guard span > 0 else { return 0 }
        let divisions = step.map { span / $0 } ?? 20
        return Int((((v - range.lowerBound) / span) * divisions).rounded())
    }

    var body: some View {
        Group {
            if let step {
                Slider(value: $value, in: range, step: step, onEditingChanged: onEditingChanged)
            } else {
                Slider(value: $value, in: range, onEditingChanged: onEditingChanged)
            }
        }
        .tint(qh.colors.primary)
        .onChange(of: value) { _, new in
            let s = stepOf(new)
            if lastStep != Int.min && s != lastStep { QhHaptics.shared.perform(.step) }
            lastStep = s
        }
        .onAppear { lastStep = stepOf(value) }
    }
}

#Preview("Toggles light") { TogglesPreview().qhPreviewTheme() }
#Preview("Toggles dark") { TogglesPreview().qhPreviewTheme(dark: true) }

private struct TogglesPreview: View {
    @State private var on = true
    @State private var v = 28.0
    var body: some View {
        VStack(spacing: 16) {
            QhCard(padding: 0) {
                QhSwitchRow(title: "Reminders", isOn: $on, description: "Every day at 08:00", icon: "bell")
                QhRowDivider()
                QhNavRow(title: "Theme", icon: "paintpalette") {}
                QhRowDivider()
                QhValueRow(title: "Language", value: "English", icon: "globe") {}
            }
            QhSlider(value: $v, range: 22...40, step: 1)
        }
        .padding()
    }
}
