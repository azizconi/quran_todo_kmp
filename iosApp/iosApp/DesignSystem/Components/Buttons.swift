import SwiftUI

/// Looks of `QhButton`.
enum QhButtonVariant {
    /// Solid `primary` (`.borderedProminent`).
    case primary
    /// A tinted fill (`.bordered`).
    case tonal
    /// Text only (`.borderless`).
    case text
    /// Solid `danger` (prominent with a red tint), for destructive actions.
    case danger
}

/// Sizes of `QhButton`: they map to the system `controlSize`. The touch target is always at least 44pt.
enum QhButtonSize {
    case l, m, s

    var controlSize: ControlSize {
        switch self {
        case .l: return .large
        case .m: return .regular
        case .s: return .small
        }
    }
}

/// A button on top of the system styles (UX26): `.borderedProminent` (primary, danger), `.bordered` (tonal), `.borderless` (text),
/// a capsule shape and the system `controlSize`. In a `QhBottomBar` (`qhInBar`) it uses the glass styles on iOS 26.
/// `icon` (an SF Symbol name) goes on the left; `loading` swaps the content for a spinner (the button keeps its size and ignores presses).
struct QhButton: View {
    @Environment(\.qh) private var qh
    @Environment(\.isEnabled) private var isEnabled
    @Environment(\.qhInBar) private var inBar

    let title: String
    var variant: QhButtonVariant = .primary
    var size: QhButtonSize = .l
    var icon: String?
    var loading = false
    /// Fills the width it is offered instead of hugging the content.
    var fullWidth = false
    /// Silent by default (plan 3 §5.3); pass `.tick` only for a meaningful action such as starting the lesson.
    var haptic: QhHapticKind?
    let action: () -> Void

    init(_ title: String, variant: QhButtonVariant = .primary, size: QhButtonSize = .l, icon: String? = nil,
         loading: Bool = false, fullWidth: Bool = false, haptic: QhHapticKind? = nil, action: @escaping () -> Void) {
        self.fullWidth = fullWidth
        self.haptic = haptic
        self.title = title
        self.variant = variant
        self.size = size
        self.icon = icon
        self.loading = loading
        self.action = action
    }

    private var textStyle: QhTextStyle {
        switch size {
        case .l: return qh.type.title2
        case .m: return qh.type.callout.weight("SemiBold")
        case .s: return qh.type.label
        }
    }

    /// Only the regular size needs a floor so its touch target reaches 44 pt; large and small are the system heights.
    private var labelMinHeight: CGFloat? {
        size == .m && variant != .text ? 30 : nil
    }

    private var tint: Color { variant == .danger ? qh.colors.danger : qh.colors.primary }

    /// The label colour on a solid fill; `nil` leaves the system colour (tonal, text, disabled).
    private var onSolid: Color? {
        guard isEnabled else { return nil }
        switch variant {
        case .primary: return qh.colors.onPrimary
        case .danger: return qh.colors.onDanger
        case .tonal, .text: return nil
        }
    }

    private var label: some View {
        ZStack {
            HStack(spacing: QhSpacing.x2) {
                if let icon {
                    Image(systemName: icon).qhIcon(15, weight: .semibold, relativeTo: .body).foregroundStyle(onSolid ?? tint).accessibilityHidden(true)
                }
                Text(title)
                    .qhText({ _ in textStyle }, color: { _ in onSolid ?? tint })
                    .multilineTextAlignment(.center)
            }
            .opacity(loading ? 0 : 1)
            if loading { ProgressView().controlSize(.small).tint(onSolid ?? tint) }
        }
        // A filled capsule is never taller than wide: a one-word label («Да») otherwise makes a narrow vertical pill.
        // The height comes from the system `controlSize` (large ≈ 50 pt, regular ≈ 44 pt with this label minimum): an own
        // minimum height on top of the system padding made 70+ pt buttons, far taller than the HIG controls.
        .frame(minWidth: variant == .text ? nil : QhSpacing.minTouch + 16, maxWidth: fullWidth ? .infinity : nil,
               minHeight: labelMinHeight)
    }

    var body: some View {
        let button = Button {
            guard !loading else { return }
            if let haptic { QhHaptics.shared.perform(haptic) }
            action()
        } label: { label }
        .controlSize(size.controlSize)
        .buttonBorderShape(.capsule)
        .tint(tint)
        .accessibilityLabel(title)
        .accessibilityValue(loading ? "…" : "")

        styled(button)
    }

    @ViewBuilder private func styled<B: View>(_ button: B) -> some View {
        if #available(iOS 26.0, *), inBar {
            switch variant {
            case .primary, .danger: button.buttonStyle(.glassProminent)
            case .tonal: button.buttonStyle(.glass)
            case .text: button.buttonStyle(.borderless)
            }
        } else {
            switch variant {
            case .primary, .danger: button.buttonStyle(.borderedProminent)
            case .tonal: button.buttonStyle(QhTonalButtonStyle(fill: qh.colors.primaryContainer, labelPadding: size == .l ? 14 : 8))
            case .text: button.buttonStyle(.borderless)
            }
        }
    }
}

/// The tonal button of the mockup: a capsule in `primaryContainer` (one tint everywhere, not the system's tint at 15%).
private struct QhTonalButtonStyle: ButtonStyle {
    @Environment(\.isEnabled) private var isEnabled
    let fill: Color
    let labelPadding: CGFloat

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .padding(.horizontal, 16).padding(.vertical, labelPadding)
            .background(fill.opacity(isEnabled ? 1 : 0.5), in: Capsule())
            .opacity(configuration.isPressed ? 0.7 : 1)
    }
}

/// A 44pt-or-larger icon button on the system styles (UX26): `.bordered` + circle when `filled`, `.borderless` otherwise.
/// The icon scales with Dynamic Type. Pass an accessibility label.
struct QhIconButton: View {
    @Environment(\.qh) private var qh
    @Environment(\.isEnabled) private var isEnabled
    @Environment(\.qhInBar) private var inBar

    let icon: String
    let label: String
    var filled = true
    var tint: Color?
    var iconSize: CGFloat = QhSpacing.iconBar - 4
    let action: () -> Void

    var body: some View {
        let button = Button {
            action()
        } label: {
            Label(label, systemImage: icon)
                .labelStyle(.iconOnly)
                .qhIcon(iconSize, weight: .semibold)
                .frame(minWidth: QhSpacing.minTouch - 4, minHeight: QhSpacing.minTouch - 4)
        }
        .tint(tint ?? qh.colors.ink)
        .foregroundStyle(isEnabled ? (tint ?? qh.colors.ink) : qh.colors.inkTertiary)
        .accessibilityLabel(label)
        styled(button)
    }

    @ViewBuilder private func styled<B: View>(_ button: B) -> some View {
        if filled {
            if #available(iOS 26.0, *), inBar {
                button.buttonStyle(.glass).buttonBorderShape(.circle)
            } else {
                button.buttonStyle(.bordered).buttonBorderShape(.circle)
            }
        } else {
            button.buttonStyle(.borderless)
        }
    }
}

/// A toolbar action with a caption under the icon.
@available(*, deprecated, message: "UX26: use a toolbar `Button` with a `Label` (or `QhIconButton`)")
struct QhIconLabelButton: View {
    @Environment(\.qh) private var qh
    let icon: String
    let label: String
    var tint: Color?
    let action: () -> Void

    var body: some View {
        VStack(spacing: 2) {
            Image(systemName: icon).qhIcon(18, weight: .semibold)
            Text(label).qhText({ $0.label.sized(10.5) }, color: { c in tint ?? c.inkSecondary }).lineLimit(2).minimumScaleFactor(0.8).multilineTextAlignment(.center)
        }
        .foregroundStyle(tint ?? qh.colors.ink)
        .frame(minWidth: QhSpacing.minTouch, minHeight: QhSpacing.minTouch)
        .pressable(shape: RoundedRectangle(cornerRadius: 12, style: .continuous), action: action)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
        .accessibilityAddTraits(.isButton)
    }
}

/// Three pulsing dots; static under Reduce Motion.
struct DotSpinner: View {
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.scenePhase) private var scenePhase
    let color: Color
    @State private var on = false
    @State private var running = false

    var body: some View {
        HStack(spacing: 4) {
            ForEach(0..<3, id: \.self) { i in
                Circle().fill(color).frame(width: 6, height: 6)
                    .opacity(reduced ? 0.7 : (on ? 1 : 0.3))
                    .scaleEffect(reduced ? 0.85 : (on ? 1 : 0.7))
                    .animation(reduced || !running ? nil : .linear(duration: 0.45).repeatForever(autoreverses: true).delay(Double(i) * 0.15), value: on)
            }
        }
        // Pulses only while on the screen and the app is in front.
        .onAppear { running = scenePhase == .active; on = running }
        .onDisappear { running = false; on = false }
        .onChange(of: scenePhase) { _, now in running = now == .active; on = running }
        .accessibilityHidden(true)
    }
}

#Preview("Buttons light") { ButtonsPreview().qhPreviewTheme() }
#Preview("Buttons dark") { ButtonsPreview().qhPreviewTheme(dark: true) }

private struct ButtonsPreview: View {
    var body: some View {
        VStack(spacing: 12) {
            QhButton("Continue", icon: "play.fill") {}
            QhButton("Tonal", variant: .tonal, size: .m) {}
            QhButton("Text", variant: .text, size: .s) {}
            QhButton("Delete", variant: .danger, size: .m) {}
            QhButton("Loading", loading: true) {}
            QhButton("Disabled", size: .m) {}.disabled(true)
            HStack {
                QhIconButton(icon: "gearshape", label: "Settings") {}
                QhIconButton(icon: "magnifyingglass", label: "Search", filled: false) {}
            }
        }
        .padding()
    }
}
