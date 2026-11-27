import SwiftUI
import Observation
import UIKit

/// The tokens of the active theme, read with `@Environment(\.qh)`.
struct QhTheme: Equatable {
    var colors: QhColors
    var type = QhTypography()
    var shapes = QhShapes()
    var palette: QhThemePalette = .forest
    var isDark: Bool { colors.isDark }

    static let `default` = QhTheme(colors: .resolve(dark: false, palette: .forest, chrome: true))
    /// `chrome` = system backgrounds and labels (the app); false = the full paper palette (reading surfaces, swatches, exports).
    static func resolve(dark: Bool, palette: QhThemePalette, chrome: Bool = false) -> QhTheme {
        QhTheme(colors: .resolve(dark: dark, palette: palette, chrome: chrome), palette: palette)
    }
}

private struct QhThemeKey: EnvironmentKey { static let defaultValue = QhTheme.default }
private struct QhReduceMotionKey: EnvironmentKey { static let defaultValue = false }

extension EnvironmentValues {
    var qh: QhTheme {
        get { self[QhThemeKey.self] }
        set { self[QhThemeKey.self] = newValue }
    }

    /// True when the system "Reduce Motion" or the in-app "fewer animations" toggle is on.
    var qhReduceMotion: Bool {
        get { self[QhReduceMotionKey.self] }
        set { self[QhReduceMotionKey.self] = newValue }
    }
}

/// Theme mode, palette and the in-app toggles. Later they come from the shared preferences (`UiPrefs`); for now defaults.
@Observable
final class ThemeSettings {
    static let shared = ThemeSettings()

    var mode: QhThemeMode = .system
    /// The in-app text size step (0 = as the system, 1...5 = larger).
    var textStep = 0
    var palette: QhThemePalette = .forest
    /// The in-app "fewer animations" toggle.
    var reducedMotion = false
    /// The in-app haptics toggle.
    var hapticsEnabled = true {
        didSet { QhHaptics.shared.enabled = hapticsEnabled }
    }

    var preferredColorScheme: ColorScheme? {
        switch mode {
        case .system: return nil
        case .light: return .light
        case .dark: return .dark
        }
    }
}

/// Root of the new UI: provides the tokens, reduced motion and the colour scheme. Wrap the whole app (and every preview) in it.
struct QhThemeRoot<Content: View>: View {
    @Bindable var settings: ThemeSettings
    private var system = SystemScheme.shared
    @Environment(\.accessibilityReduceMotion) private var systemReduceMotion
    private let content: Content

    init(settings: ThemeSettings = .shared, @ViewBuilder content: () -> Content) {
        self.settings = settings
        self.content = content()
    }

    private var dark: Bool {
        switch settings.mode {
        case .system: return system.isDark
        case .light: return false
        case .dark: return true
        }
    }

    var body: some View {
        let theme = QhTheme.resolve(dark: dark, palette: settings.palette, chrome: true)
        content
            .onAppear { system.attach() }
            .environment(\.qh, theme)
            .environment(\.qhReduceMotion, systemReduceMotion || settings.reducedMotion)
            .tint(theme.colors.primary)
            .foregroundStyle(theme.colors.ink)
            .preferredColorScheme(settings.preferredColorScheme)
            // The step comes from UiPrefs.uiTextStep (AppEnvironment).
            .qhTextSize(step: settings.textStep)
    }
}

/// Reading surfaces (the reader, the mushaf, lesson passages, the feed page) keep the paper and the ink of the palette; everything
/// else is system chrome.
private struct QhReadingSurface: ViewModifier {
    @Environment(\.qh) private var qh
    func body(content: Content) -> some View {
        let paper = QhTheme.resolve(dark: qh.isDark, palette: qh.palette, chrome: false)
        content
            .environment(\.qh, paper)
            .foregroundStyle(paper.colors.ink)
    }
}

extension View {
    /// Sets `\.qh` back to the full paper palette for this subtree (UX26).
    func qhReadingSurface() -> some View { modifier(QhReadingSurface()) }
}

/// The page background of a reading surface. Use it inside a subtree that already has `.qhReadingSurface()`; it reads the paper `bg`
/// from there (a screen that reads `\.qh` in its own struct would get the chrome colour).
struct QhPaperBackground: View {
    @Environment(\.qh) private var qh
    var body: some View { qh.colors.bg.ignoresSafeArea() }
}

private struct QhTextSizeModifier: ViewModifier {
    @Environment(\.dynamicTypeSize) private var system
    let step: Int
    func body(content: Content) -> some View {
        content.dynamicTypeSize(Self.shifted(system, by: step))
    }

    static func shifted(_ size: DynamicTypeSize, by step: Int) -> DynamicTypeSize {
        guard step > 0 else { return size }
        let all = DynamicTypeSize.allCases
        guard let i = all.firstIndex(of: size) else { return size }
        return all[min(i + step, all.count - 1)]
    }
}

extension View {
    /// The in-app text size step on top of the system Dynamic Type: the system size moved up by `step` sizes, capped at
    /// `.accessibility5`. UIKit-hosted views read the trait collection and do not see the step.
    func qhTextSize(step: Int) -> some View { modifier(QhTextSizeModifier(step: step)) }
}

extension View {
    /// Previews and screens: the theme root with default settings, optionally forced dark.
    func qhPreviewTheme(dark: Bool = false, palette: QhThemePalette = .forest) -> some View {
        let settings = ThemeSettings()
        settings.mode = dark ? .dark : .light
        settings.palette = palette
        return QhThemeRoot(settings: settings) {
            self.background(QhTheme.resolve(dark: dark, palette: palette, chrome: true).colors.bg)
        }
    }
}

/// The colour scheme of the DEVICE, independent of what the app forces with `preferredColorScheme`. Reading `@Environment(\.colorScheme)`
/// at the root returned the forced scheme, so going from "dark" back to "system" kept the dark tokens until something else
/// invalidated the view. This reads the window scene's traits (the override sits on the window, below the scene) and observes changes.
@MainActor
@Observable
final class SystemScheme {
    static let shared = SystemScheme()

    private(set) var isDark: Bool = SystemScheme.read()
    @ObservationIgnored private var registration: UITraitChangeRegistration?
    @ObservationIgnored private weak var scene: UIWindowScene?

    private static var activeScene: UIWindowScene? {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        return scenes.first { $0.activationState == .foregroundActive } ?? scenes.first
    }

    private static func read() -> Bool {
        let style = activeScene?.traitCollection.userInterfaceStyle ?? UIScreen.main.traitCollection.userInterfaceStyle
        return style == .dark
    }

    /// Call when a window exists (the root's `onAppear`); safe to call again.
    func attach() {
        isDark = Self.read()
        guard let found = Self.activeScene, found !== scene else { return }
        scene = found
        registration = found.registerForTraitChanges([UITraitUserInterfaceStyle.self]) { (scene: UIWindowScene, _) in
            let dark = scene.traitCollection.userInterfaceStyle == .dark
            Task { @MainActor in SystemScheme.shared.isDark = dark }
        }
    }
}
