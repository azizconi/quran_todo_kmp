import SwiftUI

/// The zoom of a page of the mushaf as buttons (UX26-F): «−», the level («2×», a tap on it goes back to 1×) and «+». A pinch and a
/// double tap do the same; a gesture is never the only way. It is a small glass control at the bottom edge (navigation layer), and a
/// material below iOS 26.
struct MushafZoomControl: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let zoom: CGFloat
    let onOut: () -> Void
    let onIn: () -> Void
    let onReset: () -> Void

    var body: some View {
        let rv = copy.readerVoice
        HStack(spacing: 0) {
            button("minus", label: rv.zoomOut, enabled: zoom > 1.01, action: onOut)
            Button(action: onReset) {
                Text("\(zoom, specifier: "%g")\u{00D7}").qhText({ $0.callout.weight("SemiBold") }).monospacedDigit()
                    .frame(minWidth: 52, minHeight: QhSpacing.minTouch)
            }
            .buttonStyle(.plain)
            .disabled(zoom <= 1.01)
            .accessibilityLabel(rv.zoomReset)
            .accessibilityValue("\(zoom, specifier: "%g")\u{00D7}")
            button("plus", label: rv.zoomIn, enabled: zoom < 3.99, action: onIn)
        }
        .padding(.horizontal, QhSpacing.x1)
        .qhGlass(in: Capsule(), interactive: true)
        .overlay { Capsule().stroke(qh.colors.hairline, lineWidth: 0.5) }
        .accessibilityElement(children: .contain)
    }

    private func button(_ icon: String, label: String, enabled: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: icon).qhIcon(17, weight: .semibold)
                .foregroundStyle(enabled ? qh.colors.ink : qh.colors.inkTertiary)
                .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityLabel(label)
    }
}
