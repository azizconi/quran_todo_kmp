import ComposeApp
import SwiftUI

/// Phase 4 designer fixes: parts that rebuild themselves at accessibility Dynamic Type sizes instead of breaking words.

/// A switch with its title. At accessibility sizes the title sits above the switch, so it wraps on whole words in the full width.
struct AdaptiveToggleRow: View {
    let title: String
    @Binding var isOn: Bool
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        if typeSize.isAccessibilitySize {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                Text(title).qhText({ $0.title2 }).fixedSize(horizontal: false, vertical: true)
                Toggle(title, isOn: $isOn).labelsHidden().tint(qh.colors.primary)
            }
            .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch, alignment: .leading)
            .padding(.vertical, QhSpacing.x2)
            .accessibilityElement(children: .combine)
        } else {
            Toggle(isOn: $isOn) { Text(title).qhText({ $0.title2 }) }
                .tint(qh.colors.primary)
                .frame(minHeight: QhSpacing.minTouch)
        }
    }
}

/// «−» and «+» as two large buttons (56 pt, growing with Dynamic Type) for the accessibility sizes, where the system stepper stays small.
/// A nil closure is the end of the scale: that button is off. VoiceOver gets one adjustable element.
struct LargeStepButtons: View {
    let label: String
    let onUp: (() -> Void)?
    let onDown: (() -> Void)?
    @Environment(\.qh) private var qh
    @ScaledMetric(relativeTo: .title2) private var side: CGFloat = 56

    var body: some View {
        HStack(spacing: QhSpacing.x4) {
            button("minus", onDown)
            button("plus", onUp)
            Spacer(minLength: 0)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
        .accessibilityAdjustableAction { direction in
            switch direction {
            case .increment: onUp?()
            case .decrement: onDown?()
            @unknown default: break
            }
        }
    }

    private func button(_ symbol: String, _ action: (() -> Void)?) -> some View {
        Button { action?() } label: {
            Image(systemName: symbol).qhIcon(24, weight: .semibold, relativeTo: .title2)
                .foregroundStyle(action == nil ? qh.colors.inkTertiary : qh.colors.primary)
                .frame(width: side, height: side)
                .background(action == nil ? qh.colors.surfaceMuted : qh.colors.primaryContainer, in: Circle())
        }
        .buttonStyle(.plain)
        .disabled(action == nil)
    }
}

/// A row «icon · text · trailing mark». At accessibility sizes the icon (and the trailing mark when [keepTrailing]) sit above the text,
/// which then has the full width and wraps on whole words; a chevron ([keepTrailing] false) is dropped there, the whole row is the button.
struct AdaptiveIconRow<Leading: View, Content: View, Trailing: View>: View {
    var keepTrailing = false
    var spacing: CGFloat = QhSpacing.x3
    @ViewBuilder var leading: () -> Leading
    @ViewBuilder var content: () -> Content
    @ViewBuilder var trailing: () -> Trailing
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        if typeSize.isAccessibilitySize {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                HStack(spacing: spacing) {
                    leading()
                    if keepTrailing {
                        Spacer(minLength: 0)
                        trailing()
                    }
                }
                content().frame(maxWidth: .infinity, alignment: .leading)
            }
        } else {
            HStack(spacing: spacing) {
                leading()
                content()
                Spacer(minLength: QhSpacing.x2)
                trailing()
            }
        }
    }
}

// MARK: - Phase 5: states from the catalogue, the symbol of a state, telemetry of "Undo"

/// An SF Symbol above a state title (search, an empty Today, errors of reading: no drawing there, decision 5). 44 pt up to AX2, 28 pt at
/// AX3 and AX4, hidden at AX5, like the drawings. Decoration for VoiceOver (the title is the header).
struct QhStateSymbol: View {
    let name: String
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        if typeSize >= .accessibility5 {
            EmptyView()
        } else {
            Image(systemName: name)
                .qhIcon(typeSize >= .accessibility3 ? 28 : 44, weight: .light)
                .foregroundStyle(qh.colors.inkSecondary)
                .accessibilityHidden(true)
        }
    }
}

struct QhSecondaryAction {
    let run: () -> Void
    init(_ run: @escaping () -> Void) { self.run = run }
}

/// One state of a screen from the shared catalogue (`StateCatalog`) with its words (`copy.state`): the drawing or the symbol the catalogue
/// names, the title (a header for VoiceOver), the quiet line and the button. [title] and [message] replace the catalogue words when the
/// state has a format ("Nothing found for “…”"); [onAction] and [onSecondary] are what the buttons do, a nil one hides its button.
struct QhStateView: View {
    let screen: StateScreen
    let kind: StateKind
    var title: String?
    var message: String?
    /// Replaces the label of the button of the catalogue (a screen whose button does something else in a variant of the state).
    var actionLabel: String?
    var onAction: (() -> Void)?
    /// Not a bare closure on purpose: a trailing closure must bind to `onAction` (Swift 5 matched it to the last closure parameter, which hid
    /// the main button of 12 states). Wrap it: `onSecondary: QhSecondaryAction(open)`.
    var onSecondary: QhSecondaryAction?
    @Environment(Copy.self) private var copy

    var body: some View {
        let text = copy.state.text(screen: screen, kind: kind)
        let spec = StateCatalog.shared.spec(screen: screen, kind: kind)
        let heading = title ?? text?.title ?? ""
        let line = (message ?? text?.message).flatMap { $0.isEmpty ? nil : $0 }
        let action = onAction == nil ? nil : (actionLabel ?? text?.action)
        let second = onSecondary == nil ? nil : text?.secondaryAction
        if let ink = spec?.ink {
            QhEmptyState(title: heading, message: line, actionLabel: action, onAction: onAction, secondaryLabel: second, onSecondary: onSecondary?.run) {
                InkIllustration(ink)
            }
        } else if let symbol = spec?.symbol {
            QhEmptyState(title: heading, message: line, actionLabel: action, onAction: onAction, secondaryLabel: second, onSecondary: onSecondary?.run) {
                QhStateSymbol(name: symbol)
            }
        } else {
            QhEmptyState(title: heading, message: line, actionLabel: action, onAction: onAction, secondaryLabel: second, onSecondary: onSecondary?.run) {
                EmptyView()
            }
        }
    }
}

/// `item_deleted` / `item_restored` of phase 5 (decision 8). The iOS telemetry may be a no-op; the call goes through it all the same.
enum UndoTelemetry {
    static func deleted(_ kind: UndoKind, source: String = "edit") {
        AppTelemetry.shared.logEvent(name: "item_deleted", params: ["kind": kind.analyticsName, "source": source])
    }

    static func restored(_ kind: UndoKind) {
        AppTelemetry.shared.logEvent(name: "item_restored", params: ["kind": kind.analyticsName, "source": "undo"])
    }
}

extension View {
    /// The one bar of "Undo" of a screen (movement no. 29): it slides in from the bottom with a fade. Driven by one `message` (nil: no
    /// bar). The tick of haptic comes from the call that removes the row.
    func qhUndoBar(message: String?, actionTitle: String, onUndo: @escaping () -> Void) -> some View {
        modifier(QhUndoBarModifier(message: message, actionTitle: actionTitle, onUndo: onUndo))
    }
}

private struct QhUndoBarModifier: ViewModifier {
    let message: String?
    let actionTitle: String
    let onUndo: () -> Void

    func body(content: Content) -> some View {
        content
            .overlay(alignment: .bottom) {
                if let message {
                    UndoBar(message: message, actionTitle: actionTitle, onUndo: onUndo)
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                        .onAppear { AccessibilityNotification.Announcement(message).post() }
                }
            }
            .qhAnimation(QhMotion.snappy, value: message)
    }
}
