import SwiftUI

// UX26 environment flags and the glass helper shared by the components.

private struct QhInBarKey: EnvironmentKey { static let defaultValue = false }
private struct QhInListKey: EnvironmentKey { static let defaultValue = false }
private struct QhRowTileKey: EnvironmentKey { static let defaultValue: Color? = nil }

extension EnvironmentValues {
    /// True inside `QhBottomBar`: `QhButton` uses the glass styles on iOS 26.
    var qhInBar: Bool {
        get { self[QhInBarKey.self] }
        set { self[QhInBarKey.self] = newValue }
    }

    /// The colour every icon tile of a settings page takes (one colour per page, as the hub row that opens it); nil = each row's own.
    var qhRowTile: Color? {
        get { self[QhRowTileKey.self] }
        set { self[QhRowTileKey.self] = newValue }
    }

    /// True for content placed in a `List`/`Form` row: `QhCard` draws no background or padding (the row provides it).
    var qhInList: Bool {
        get { self[QhInListKey.self] }
        set { self[QhInListKey.self] = newValue }
    }
}

private struct QhGlassModifier: ViewModifier {
    let shape: AnyShape
    let interactive: Bool

    func body(content: Content) -> some View {
        if #available(iOS 26.0, *) {
            content.glassEffect(interactive ? .regular.interactive() : .regular, in: shape)
        } else {
            content.background(.regularMaterial, in: shape)
        }
    }
}

extension View {
    /// Liquid Glass on iOS 26 (`glassEffect`), a `.regularMaterial` fill below.
    func qhGlass<S: Shape>(in shape: S, interactive: Bool = false) -> some View {
        modifier(QhGlassModifier(shape: AnyShape(shape), interactive: interactive))
    }

    /// Marks the content as sitting in a `List`/`Form` row (see `qhInList`).
    func qhInList(_ value: Bool = true) -> some View { environment(\.qhInList, value) }
}
