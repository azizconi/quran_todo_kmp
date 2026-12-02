import SwiftUI

extension View {
    /// A system sheet (UX26): the content sits in a `NavigationStack` with an optional inline `title` and a close button in the
    /// confirmation slot (`Button(role: .close)` on iOS 26, an `xmark` button labelled from the shared a11y copy below). No custom fill or
    /// corner radius, so the system sheet background (glass on iOS 26) shows. System detents and grabber. Content keeps the 20pt screen inset.
    func qhSheet<SheetContent: View>(
        isPresented: Binding<Bool>,
        title: String? = nil,
        detents: Set<PresentationDetent> = [.medium, .large],
        onDismiss: (() -> Void)? = nil,
        file: String = #fileID,
        @ViewBuilder content: @escaping () -> SheetContent
    ) -> some View {
        sheet(isPresented: isPresented, onDismiss: onDismiss) {
            QhSheetBody(title: title, dismiss: { isPresented.wrappedValue = false }, content: content())
                .presentationDetents(detents)
                .presentationDragIndicator(.visible)
                .trackDismiss(file: file)
        }
    }
}

private struct QhSheetBody<Content: View>: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy: Copy?
    let title: String?
    let dismiss: () -> Void
    let content: Content

    var body: some View {
        NavigationStack {
            content
                .padding(.horizontal, QhSpacing.screen)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
                .navigationTitle(title ?? "")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .confirmationAction) { closeButton }
                }
        }
        .presentationBackground(qh.colors.surface)
    }

    @ViewBuilder private var closeButton: some View {
        if #available(iOS 26.0, *) {
            Button(role: .close) { Track.tap("sheet_close"); dismiss() }
        } else {
            Button { Track.tap("sheet_close"); dismiss() } label: {
                Label(copy?.a11y.sheetClose ?? "Close", systemImage: "xmark").labelStyle(.iconOnly)
            }
        }
    }
}

/// Title row of a sheet: a `title1` title, an optional subtitle and an optional close button.
@available(*, deprecated, message: "UX26: use `qhSheet(title:)` (navigation title and the system close button)")
struct QhSheetHeader: View {
    @Environment(\.qh) private var qh
    let title: String
    var subtitle: String?
    var closeLabel: String?
    var onClose: (() -> Void)?

    var body: some View {
        HStack(alignment: .top, spacing: QhSpacing.x3) {
            VStack(alignment: .leading, spacing: 2) {
                Text(title).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
                if let subtitle {
                    Text(subtitle).qhText({ $0.callout }, color: { $0.inkSecondary })
                }
            }
            Spacer(minLength: 0)
            if let onClose {
                QhIconButton(icon: "xmark", label: closeLabel ?? "Close", action: onClose)
            }
        }
        .padding(.bottom, QhSpacing.x3)
    }
}

#Preview("Sheet light") { SheetPreview().qhPreviewTheme() }
#Preview("Sheet dark") { SheetPreview().qhPreviewTheme(dark: true) }

private struct SheetPreview: View {
    @State private var show = true
    var body: some View {
        Color.clear.qhSheet(isPresented: $show, title: "Go to ayah", detents: [.medium]) {
            VStack(alignment: .leading) {
                Text("Al-Baqarah").qhText({ $0.callout }, color: { $0.inkSecondary })
                QhButton("Open", size: .m) {}
            }
        }
    }
}
