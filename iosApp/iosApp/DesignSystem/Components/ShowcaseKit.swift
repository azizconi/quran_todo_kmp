import AVFoundation
import ComposeApp
import SwiftUI

// MARK: - Showcase kit (owner 2026-12-03: "the style of Telegram Premium's showcase")
//
// The look of the Hifz+ tour, for every full-screen onboarding-like flow: a soft vertical gradient per page with a light from the top
// left, a centred white title (Manrope ExtraBold) and one line on top, a big iPhone with the app on it standing up from under the words
// past the bottom edge, and one white capsule button whose words take the page's bottom colour. See HifzPlusTour.swift for the full use.

/// The gradients of the pages: top, middle, bottom. Owner 2026-12-03: the app's own colours (not Telegram's): the emerald brand, the
/// sea of the ocean palette, the gold of the ornament, the terracotta of "time to review", the night green and the Hifz+ lapis. Tour
/// recordings are rendered on the same ones (docs/redesign/banners/tour_videos/tg.py).
enum ShowcasePalette {
    private static func c(_ v: UInt32) -> Color { Color(argb: 0xFF00_0000 | v) }
    /// First and last pages: the night green of the app.
    static let night = [c(0x0B2F26), c(0x0F4535), c(0x175E49)]
    /// The Hifz+ tour's first page: lapis, the colour of Hifz+.
    static let lapis = [c(0x0B1B3B), c(0x13264D), c(0x1F3A70)]
    static let forest = [c(0x0A5843), c(0x0E6B52), c(0x2D8A6B)]
    static let ocean = [c(0x124F60), c(0x1A6579), c(0x2C8196)]
    static let gold = [c(0x7E5B1D), c(0x9A7128), c(0xB58A3E)]
    static let clay = [c(0x8E3F27), c(0xB4573A), c(0xC9714F)]
    /// The light from the top left: the warm paper of the app.
    static let glow = Color(argb: 0xFFF3E7CA)
    /// In this order the pages of a flow take them, so that two pages side by side never share a colour.
    static let cycle = [forest, ocean, gold, clay]
}

/// The colours of a showcase page (onboarding, the update welcome, feature intros) from the person's theme (owner 2026-12-03: "the
/// background by the app's themes", light and dark). Light: the paper of the palette with the ink of the app and the brand for the
/// button and the chosen items. Dark: a deep gradient of the palette with white words and white buttons. The roles:
/// `fg` words and icons, `solid` the button and a chosen item's fill, `onSolid` the words on it, `glass(o)` the fill of the rest.
/// The Hifz+ tour keeps its own lapis (its pages are rendered videos): it uses `ShowcaseGradient(colors:)` and `ShowcasePalette`.
struct ShowcaseStyle {
    let dark: Bool
    /// The page's gradient: top, middle, bottom.
    let page: [Color]
    let fg: Color
    let solid: Color
    let onSolid: Color
    private let brand: Color

    /// The fill of an item that is not chosen, a track, a dot: `o` is its strength on a dark page.
    func glass(_ o: Double) -> Color { dark ? .white.opacity(o) : brand.opacity(o * 0.5) }
    /// The light from the top left.
    var glow: Color { dark ? ShowcasePalette.glow.opacity(0.18) : .white.opacity(0.7) }
    var scheme: ColorScheme { dark ? .dark : .light }

    static func of(_ qh: QhTheme) -> ShowcaseStyle {
        func c(_ v: UInt32) -> Color { Color(argb: 0xFF00_0000 | v) }
        let (brand, light, deep): (UInt32, [UInt32], [UInt32]) = {
            switch qh.palette {
            case .forest: return (0x0E6B52, [0xFAF7F1, 0xF3EFE7, 0xE2EFE8], [0x0B2F26, 0x0F4535, 0x175E49])
            case .sand: return (0x8C6A1E, [0xF9F5EA, 0xF4ECDA, 0xEEDFB8], [0x33250A, 0x523C12, 0x75561C])
            case .ocean: return (0x1A6579, [0xF5F8F8, 0xECF2F3, 0xD3E9EF], [0x0B2C36, 0x103F4D, 0x175A6C])
            }
        }()
        let dark = qh.isDark
        return ShowcaseStyle(dark: dark, page: (dark ? deep : light).map(c), fg: dark ? .white : c(0x16201C),
                             solid: dark ? .white : c(brand), onSolid: dark ? c(brand) : .white, brand: c(brand))
    }
}

private struct ShowcaseOverrideKey: EnvironmentKey { static let defaultValue: ShowcaseStyle? = nil }

extension EnvironmentValues {
    /// The showcase colours of the active theme (`ShowcaseStyle.of(qh)`), or the ones a flow fixed for its subtree.
    var showcase: ShowcaseStyle { showcaseOverride ?? ShowcaseStyle.of(qh) }
    /// Set by a flow that changes `\.qh` under it (the update welcome's glass theme), so its pages keep the person's theme.
    var showcaseOverride: ShowcaseStyle? {
        get { self[ShowcaseOverrideKey.self] }
        set { self[ShowcaseOverrideKey.self] = newValue }
    }
}

/// The page's background from the theme, full screen.
struct ShowcasePageBackground: View {
    @Environment(\.showcase) private var style
    var body: some View { ShowcaseGradient(colors: style.page, glow: style.glow) }
}

/// The page's gradient, full screen (it ignores the safe area itself).
struct ShowcaseGradient: View {
    let colors: [Color]
    var glow = ShowcasePalette.glow.opacity(0.18)

    var body: some View {
        LinearGradient(colors: colors, startPoint: .top, endPoint: .bottom)
            .overlay(
                RadialGradient(colors: [glow, .clear], center: UnitPoint(x: 0.15, y: 0.05), startRadius: 0, endRadius: 420)
            )
            .ignoresSafeArea()
    }
}

/// Title (centred, Manrope ExtraBold 28, the page's `fg`) and one line under it; an optional quiet note.
struct ShowcaseWords: View {
    @Environment(\.showcase) private var style
    let title: String
    var line: String? = nil
    var note: String? = nil

    var body: some View {
        VStack(spacing: 6) {
            Text(title)
                .font(.custom("Manrope-ExtraBold", size: 28, relativeTo: .largeTitle))
                .tracking(-0.9)
                .lineSpacing(-3)
                .foregroundStyle(style.fg)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)
            if let line {
                Text(line)
                    .font(.custom("Manrope-Medium", size: 15, relativeTo: .body))
                    .foregroundStyle(style.fg.opacity(0.85))
                    .fixedSize(horizontal: false, vertical: true)
            }
            if let note {
                Text(note)
                    .font(.custom("Manrope-Medium", size: 13, relativeTo: .footnote))
                    .foregroundStyle(style.fg.opacity(0.6))
            }
        }
        .multilineTextAlignment(.center)
        .frame(maxWidth: .infinity)
        .shadow(color: .black.opacity(style.dark ? 0.12 : 0), radius: 8, y: 2)
    }
}

/// The main button: a 56 pt capsule of the page's `solid` (white on a dark page, the brand on a light one), its words `onSolid`.
struct ShowcaseButton: View {
    @Environment(\.showcase) private var style
    let title: String
    var enabled = true
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(.custom("Manrope-ExtraBold", size: 17, relativeTo: .body))
                .foregroundStyle(style.onSolid)
                .frame(maxWidth: .infinity, minHeight: 56)
                .background(style.solid.opacity(enabled ? 1 : 0.55), in: Capsule())
                .shadow(color: .black.opacity(style.dark ? 0.18 : 0.1), radius: 14, y: 6)
        }
        .buttonStyle(ShowcasePressStyle())
        .disabled(!enabled)
    }
}

struct ShowcasePressStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 0.97 : 1)
            .opacity(configuration.isPressed ? 0.9 : 1)
            .animation(.spring(duration: 0.2), value: configuration.isPressed)
    }
}

/// The fade of the page's bottom colour that the button stands on (put it behind the button area, it reaches the bottom edge).
struct ShowcaseBottomFade: View {
    @Environment(\.showcase) private var style
    var color: Color? = nil

    var body: some View {
        let color = color ?? style.page[2]
        return LinearGradient(stops: [.init(color: color.opacity(0), location: 0), .init(color: color.opacity(0.92), location: 0.35),
                                      .init(color: color, location: 0.6), .init(color: color, location: 1)], startPoint: .top, endPoint: .bottom)
            .ignoresSafeArea(edges: .bottom)
    }
}

/// The big iPhone at its place on the screen: 346/402 of the width, its top at 300/874 of the full-screen height (as in the tour's
/// recordings), going on past the bottom edge. Put it in a full-screen layer (it ignores the safe area); the words go above it.
struct ShowcasePhoneStage<Content: View>: View {
    /// Where the top of the phone is, as a part of the screen's height (0.343 = the tour's 300/874).
    var top: CGFloat = 300.0 / 874
    /// Off for a screen recording (it has its own 9:41 and island).
    var statusBar = true
    @ViewBuilder let content: () -> Content

    var body: some View {
        GeometryReader { geo in
            // A phone-shaped screen of 402 : 874 fitted in the window: on an iPhone that is the whole window; on an iPad the phone
            // keeps its aspect and sits in the middle instead of stretching.
            let w = min(geo.size.width, geo.size.height * 402 / 874)
            let screenH = w * 874 / 402
            let originY = (geo.size.height - screenH) / 2
            let h = screenH * (1 - top) + 60
            ShowcasePhone(statusBar: statusBar, content: content)
                .frame(width: w * 346 / 402, height: h)
                .position(x: geo.size.width / 2, y: originY + screenH * top + h / 2)
        }
        .ignoresSafeArea()
        .accessibilityHidden(true)
    }
}

/// A real-looking iPhone (black bezel, dark rim, the island and 9:41) with `content` on its light screen; it has no bottom: it is
/// meant to go past the bottom edge of the screen. Sized by its frame width (346 pt = the tour's).
struct ShowcasePhone<Content: View>: View {
    var paper = Color(argb: 0xFFF6F4EC)
    /// Off for a screen recording, which has its own status bar (9:41) and island.
    var statusBar = true
    @ViewBuilder let content: () -> Content

    var body: some View {
        GeometryReader { geo in
            let k = geo.size.width / 346
            let bezel = 8 * k
            VStack(spacing: 0) {
                if statusBar { bar(k) }
                content()
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            }
            .background(paper)
            .environment(\.colorScheme, .light)
            .clipShape(UnevenRoundedRectangle(topLeadingRadius: 50 * k, topTrailingRadius: 50 * k, style: .continuous))
            .padding([.horizontal, .top], bezel)
            .background(
                UnevenRoundedRectangle(topLeadingRadius: 58 * k, topTrailingRadius: 58 * k, style: .continuous)
                    .fill(Color(argb: 0xFF08080A))
                    .overlay(
                        UnevenRoundedRectangle(topLeadingRadius: 58 * k, topTrailingRadius: 58 * k, style: .continuous)
                            .strokeBorder(Color(argb: 0xFF34363C), lineWidth: 2.2 * k)
                    )
            )
        }
    }

    private func bar(_ k: CGFloat) -> some View {
        ZStack {
            Capsule().fill(.black).frame(width: 118 * k, height: 34 * k)
            HStack {
                Text(verbatim: "9:41").font(.system(size: 15 * k, weight: .semibold)).frame(width: 100 * k)
                Spacer()
                HStack(spacing: 4 * k) {
                    Image(systemName: "cellularbars")
                    Image(systemName: "wifi")
                    Image(systemName: "battery.100")
                }
                .font(.system(size: 12 * k, weight: .semibold))
                .frame(width: 100 * k)
            }
        }
        .foregroundStyle(.black)
        .frame(height: 50 * k)
    }
}

/// A screen recording of the real app (docs/redesign/banners/tour_videos/screen.py: 804 x 1748, the whole 402 x 874 screen, 9:41,
/// taps drawn) for a `ShowcasePhone(statusBar: false)`: as wide as the phone's screen, from its top, cut by its bottom.
struct ShowcaseScreenVideo: View {
    let name: String
    var playing = true

    var body: some View {
        GeometryReader { geo in
            LoopingVideo(url: Bundle.main.url(forResource: name, withExtension: "mp4"), playing: playing)
                .frame(width: geo.size.width, height: geo.size.width * 874 / 402)
        }
        .clipped()
        .accessibilityHidden(true)
    }
}

/// The recordings of the real app for the demos (owner 2026-12-03: "the illustrations from the real app, as in the Hifz+ tour").
/// They are recorded in Russian; another language keeps the drawn demo (`DemoPicture`) until its own recordings exist.
enum ShowcaseClips {
    /// The bundled screen clip of a demo (`demo_<key>.mp4`), or nil: draw the demo.
    static func name(_ key: String, language: AppLanguage?) -> String? {
        guard language == .ru else { return nil }
        let name = "demo_\(key)"
        return Bundle.main.url(forResource: name, withExtension: "mp4") == nil ? nil : name
    }
}

/// A silent looping video (AVPlayerLooper), aspect fill; `playing` pauses it.
struct LoopingVideo: UIViewRepresentable {
    let url: URL?
    let playing: Bool

    func makeUIView(context: Context) -> PlayerView {
        let view = PlayerView()
        guard let url else { return view }
        let item = AVPlayerItem(url: url)
        let player = AVQueuePlayer()
        player.isMuted = true
        player.preventsDisplaySleepDuringVideoPlayback = false
        context.coordinator.looper = AVPlayerLooper(player: player, templateItem: item)
        view.playerLayer.player = player
        view.playerLayer.videoGravity = .resizeAspectFill
        if playing { player.play() }
        return view
    }

    func updateUIView(_ view: PlayerView, context: Context) {
        guard let player = view.playerLayer.player else { return }
        if playing { player.play() } else { player.pause() }
    }

    static func dismantleUIView(_ view: PlayerView, coordinator: Coordinator) {
        view.playerLayer.player?.pause()
        coordinator.looper?.disableLooping()
    }

    func makeCoordinator() -> Coordinator { Coordinator() }

    final class Coordinator { var looper: AVPlayerLooper? }

    final class PlayerView: UIView {
        override class var layerClass: AnyClass { AVPlayerLayer.self }
        var playerLayer: AVPlayerLayer { layer as! AVPlayerLayer }
    }
}
