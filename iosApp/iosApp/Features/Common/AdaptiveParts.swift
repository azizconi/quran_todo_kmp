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

/// A bottom bar «Карточка убрана · Отменить» (as the notes screen has).
struct UndoBar: View {
    let message: String
    let actionTitle: String
    let onUndo: () -> Void
    @Environment(\.qh) private var qh

    var body: some View {
        HStack(spacing: QhSpacing.x2) {
            Text(message).qhText({ $0.callout }, color: { $0.bg }).fixedSize(horizontal: false, vertical: true)
                .padding(.vertical, QhSpacing.x3)
            Spacer(minLength: 0)
            Button(action: onUndo) {
                Text(actionTitle).qhText({ $0.label }, color: { $0.gold })
                    .padding(.horizontal, QhSpacing.x3).frame(minHeight: QhSpacing.minTouch)
            }
            .buttonStyle(.plain)
        }
        .padding(.leading, QhSpacing.x4).padding(.trailing, QhSpacing.x2)
        .background(qh.colors.ink, in: RoundedRectangle(cornerRadius: QhSpacing.x4, style: .continuous))
        .padding(.horizontal, QhSpacing.screen).padding(.bottom, QhSpacing.x2)
        .accessibilityElement(children: .contain)
    }
}

/// Swift-side strings the shared copy does not have yet (the Kotlin side adds its own; replace these when it lands).
extension Copy {
    var cardRemoved: String {
        switch language {
        case .ru: return "Карточка убрана"
        case .en: return "Card removed"
        case .tg: return "Корт бардошта шуд"
        case .uz: return "Karta olib tashlandi"
        case .tr: return "Kart kaldırıldı"
        }
    }
}
