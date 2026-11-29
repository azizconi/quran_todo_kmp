import SwiftUI

/// The system segmented `Picker` over index-based options (UX26). Falls back to a menu picker when there are more than 5 options or
/// the text is at an accessibility size (a segmented control truncates there). `icons` is kept for source compatibility and is not
/// drawn: the system segmented control shows either text or an image, and the label is the more useful of the two. Plays the segment haptic.
struct QhSegmentedControl: View {
    @Environment(\.dynamicTypeSize) private var typeSize
    let options: [String]
    @Binding var selection: Int
    var icons: [String?]?

    /// The track is the token `surfaceMuted` (#ECE7DD; dark #1A2420) and the picked segment the card colour, not the system grey.
    private static let styled: Void = {
        func dynamic(_ light: UInt32, _ dark: UInt32) -> UIColor {
            UIColor { $0.userInterfaceStyle == .dark ? UIColor(Color(argb: dark)) : UIColor(Color(argb: light)) }
        }
        let bar = UISegmentedControl.appearance()
        bar.backgroundColor = dynamic(0xFFECE7DD, 0xFF1A2420)
        bar.selectedSegmentTintColor = dynamic(0xFFFFFFFF, 0xFF141C19)
    }()

    private var usesMenu: Bool { options.count > 5 || typeSize.isAccessibilitySize }

    var body: some View {
        _ = Self.styled
        return Group {
            if usesMenu { picker.pickerStyle(.menu).frame(maxWidth: .infinity, alignment: .leading) } else { picker.pickerStyle(.segmented) }
        }
        .onChange(of: selection) { _, _ in QhHaptics.shared.perform(.segment) }
    }

    private var picker: some View {
        Picker("", selection: $selection) {
            ForEach(Array(options.enumerated()), id: \.offset) { index, label in
                Text(label).tag(index)
            }
        }
        .labelsHidden()
    }
}

extension Array {
    subscript(safe index: Int) -> Element? { indices.contains(index) ? self[index] : nil }
}

#Preview("Segmented light") { SegmentedPreview().qhPreviewTheme() }
#Preview("Segmented dark") { SegmentedPreview().qhPreviewTheme(dark: true) }

private struct SegmentedPreview: View {
    @State private var a = 0
    @State private var b = 1
    var body: some View {
        VStack(spacing: 20) {
            QhSegmentedControl(options: ["System", "Light", "Dark"], selection: $a)
            QhSegmentedControl(options: ["Day", "Week", "Month"], selection: $b, icons: ["sun.max", "calendar", "calendar.badge.clock"])
        }
        .padding()
    }
}
