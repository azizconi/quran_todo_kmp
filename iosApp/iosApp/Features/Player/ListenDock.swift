import ComposeApp
import Observation
import SwiftUI

/// The Kotlin `PlayerViewModel`: the one mini player and the one sheet of the player, for every screen of the app (stage 3).
@MainActor
@Observable
final class PlayerStateModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.player() }
    let mini: FlowState<MiniPlayerUi?>
    let sheet: FlowState<PlayerSheetUi?>
    /// How far the ayah that sounds has got, 0...1 (read only inside the play button, so the clock redraws nothing else).
    let progress: FlowState<KotlinFloat>
    var vm: PlayerViewModel { holder.vm }

    init() {
        mini = FlowState(holder.vm.mini)
        sheet = FlowState(holder.vm.sheet)
        progress = FlowState(holder.vm.progress)
    }

    var progressValue: CGFloat { CGFloat(truncating: progress.value) }
}

/// «Слушать с аята N» of the reader: a centred primary capsule (▶ and the words) that starts the sound from the ayah on the reading line.
/// When the sound starts the same capsule widens into the mini player (play/pause, the live ayah number, next, close) — one shape
/// (`MorphCapsule`), never two cross-fading — and narrows back when it stops. A tap on the text opens `PlayerSheet` with a zoom out of
/// the mini player (motion 18). The dock keeps one height in both forms, so the text above it never moves.
struct ListenDock: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize
    let surah: Int
    let currentAyah: Int
    /// The idle play button goes away with the bar while the person reads down; the mini player stays.
    var hideIdle = false
    @State private var model = PlayerStateModel()
    @State private var showSheet = false
    /// The last mini player shown: it stays drawn while the capsule narrows after the sound stops.
    @State private var held: MiniPlayerUi?
    @State private var expanded = false
    @State private var width: CGFloat = 360
    @State private var labelWidth: CGFloat = 200
    @Namespace private var namespace

    private var barHeight: CGFloat { typeSize.isAccessibilitySize ? 96 : 64 }
    private var buttonHeight: CGFloat { typeSize.isAccessibilitySize ? 64 : 52 }

    var body: some View {
        let mini = model.mini.value
        let label = copy.reading.listenFrom(ayah: Int32(currentAyah))
        let wideWidth = min(width, 560)
        let smallWidth = min(labelWidth + 44, wideWidth)
        let idleHidden = hideIdle && !expanded
        MorphCapsule(expanded: expanded,
                     small: CGSize(width: smallWidth, height: buttonHeight),
                     wide: CGSize(width: wideWidth, height: barHeight),
                     smallFill: qh.colors.primary, wideFill: qh.colors.surface, wideStroke: qh.colors.hairline) {
            buttonLabel(label)
                .contentShape(Capsule())
                .onTapGesture { start() }
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(label)
                .accessibilityAddTraits(.isButton)
                .accessibilityAction { start() }
        } wideContent: {
            if let shown = mini ?? held {
                PlayerMiniContent(player: shown, progress: model.progressValue,
                                  onToggle: { Track.tap("player_toggle"); model.vm.toggle() }, onNext: { Track.tap("player_next"); model.vm.next() },
                                  onStop: { Track.tap("player_stop"); model.vm.stop() },
                                  onOpen: { Track.tap("player_open"); showSheet = true })
            }
        }
        .matchedTransitionSource(id: PlayerZoom.id, in: namespace)
        .opacity(idleHidden ? 0 : 1)
        .offset(y: idleHidden ? 24 : 0)
        .allowsHitTesting(!idleHidden)
        .accessibilityHidden(idleHidden)
        .animation(reduced ? .easeOut(duration: 0.15) : QhMotion.snappy, value: idleHidden)
        // The words measured once at their own width, so the button hugs them.
        .background(alignment: .center) {
            buttonLabel(label).fixedSize().hidden()
                .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { labelWidth = $0 }
        }
        .frame(maxWidth: .infinity, minHeight: barHeight)
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { width = max($0 - 2 * QhSpacing.x4, 120) }
        .onAppear { held = mini; expanded = mini != nil }
        .onChange(of: mini) { _, now in
            if let now { held = now }
            guard (now != nil) != expanded else { return }
            withAnimation(reduced ? .easeOut(duration: 0.15) : QhMotion.morph) { expanded = now != nil }
        }
        .playerSheet(isPresented: $showSheet, namespace: namespace)
    }

    private func buttonLabel(_ label: String) -> some View {
        HStack(spacing: QhSpacing.x2) {
            Image(systemName: "play.fill").font(.system(size: 15, weight: .bold))
            Text(label).font(.custom("Manrope-SemiBold", size: 16)).lineLimit(1)
        }
        .foregroundStyle(qh.colors.onPrimary)
        .padding(.horizontal, 2)
    }

    private func start() {
        Track.tap("player_listen_from")
        QhHaptics.shared.perform(.tick)
        model.vm.listenFrom(surah: Int32(surah), ayah: Int32(currentAyah))
    }
}

// MARK: - The mini player

/// The content of every mini player: play/pause in a progress ring (motion 19), the surah and the live ayah number
/// (`.numericText()`), next and close. A tap on the text opens the sheet of the player.
struct PlayerMiniContent: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(Copy.self) private var copy
    let player: MiniPlayerUi
    let progress: CGFloat
    let onToggle: () -> Void
    let onNext: () -> Void
    let onStop: () -> Void
    let onOpen: () -> Void

    var body: some View {
        let h = copy.home
        HStack(spacing: 0) {
            MiniPlayButton(player: player, progress: progress, onToggle: onToggle)
            Button(action: onOpen) {
                VStack(alignment: .leading, spacing: 0) {
                    Text(player.name).font(.custom("Manrope-SemiBold", size: 15)).foregroundStyle(qh.colors.ink).lineLimit(1)
                    Text(player.hasError ? h.audioError : h.playerSub(ayah: player.ayah, speed: player.speed))
                        .qhText({ $0.callout }, color: { player.hasError ? $0.danger : $0.inkSecondary })
                        .contentTransition(reduced ? .identity : .numericText())
                        .animation(reduced ? nil : QhMotion.snappy, value: player.ayah)
                        .lineLimit(1)
                }
                .padding(.horizontal, QhSpacing.x3)
                .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch, alignment: .leading)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel("\(player.name), \(h.playerSub(ayah: player.ayah, speed: player.speed))")
            .accessibilityHint(h.openPlayer)
            Button(action: onNext) {
                Image(systemName: "forward.fill").qhIcon(16, weight: .semibold, relativeTo: .body).foregroundStyle(qh.colors.ink)
                    .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch).contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(copy.reader.next)
            Button(action: onStop) {
                Image(systemName: "xmark").qhIcon(14, weight: .semibold, relativeTo: .body).foregroundStyle(qh.colors.inkSecondary)
                    .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch).contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(h.stop)
        }
        .padding(.leading, QhSpacing.x2).padding(.trailing, QhSpacing.x1)
    }
}

/// The mini player of the reader dock: `PlayerMiniContent` on a glass capsule, the source of the zoom into `PlayerSheet`.
struct PlayerMiniBar: View {
    @Environment(\.dynamicTypeSize) private var typeSize
    let player: MiniPlayerUi
    let progress: CGFloat
    let namespace: Namespace.ID
    let onToggle: () -> Void
    let onNext: () -> Void
    let onStop: () -> Void
    let onOpen: () -> Void

    var body: some View {
        PlayerMiniContent(player: player, progress: progress, onToggle: onToggle, onNext: onNext, onStop: onStop, onOpen: onOpen)
            .frame(maxWidth: .infinity, minHeight: typeSize.isAccessibilitySize ? 96 : 64)
            .playerCapsule()
            .matchedTransitionSource(id: PlayerZoom.id, in: namespace)
            .contentShape(Capsule())
    }
}

enum PlayerZoom { static let id = "player" }

extension View {
    /// The one look of every mini player (reader, mushaf, above the tabs): a surface capsule with a hairline and a soft shadow.
    func playerCapsule() -> some View { modifier(PlayerCapsuleStyle()) }
}

private struct PlayerCapsuleStyle: ViewModifier {
    @Environment(\.qh) private var qh
    func body(content: Content) -> some View {
        content
            .background(qh.colors.surface, in: Capsule())
            .overlay { Capsule().stroke(qh.colors.hairline, lineWidth: 1) }
            .qhSoftShadow()
    }
}

extension View {
    /// Presents `PlayerSheet`; on iOS 18+ it zooms out of the view marked `matchedTransitionSource(id: PlayerZoom.id, in: namespace)`
    /// (motion 18), a plain sheet under Reduce Motion.
    func playerSheet(isPresented: Binding<Bool>, namespace: Namespace.ID) -> some View {
        modifier(PlayerSheetPresenter(isPresented: isPresented, namespace: namespace))
    }
}

private struct PlayerSheetPresenter: ViewModifier {
    @Environment(\.qhReduceMotion) private var reduced
    @Binding var isPresented: Bool
    let namespace: Namespace.ID

    func body(content: Content) -> some View {
        content.sheet(isPresented: $isPresented) {
            if reduced {
                PlayerSheet()
            } else {
                PlayerSheet().navigationTransition(.zoom(sourceID: PlayerZoom.id, in: namespace))
            }
        }
    }
}
