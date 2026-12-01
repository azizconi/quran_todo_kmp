import ComposeApp
import Observation
import SwiftUI

/// The mini player above the tab bar on the three tab roots: a pill with the play button (ringed by the progress of the ayah), the surah,
/// the live ayah number (`.numericText()`), next and a close button. Slides up with a spring when audio starts, down when it stops; drag
/// it down to stop; a tap opens `PlayerSheet` with a zoom out of the pill (stage 3, motion 18). It reads the Kotlin `PlayerViewModel`
/// (the one mini player of the app); `home` is kept for the call sites. The progress is read only inside the play button.
struct MiniPlayerSlot: View {
    let home: HomeModel
    @Environment(\.qhReduceMotion) private var reduced
    @State private var model = PlayerStateModel()
    @State private var held: MiniPlayerUi?

    var body: some View {
        let player = model.mini.value
        ZStack {
            if let shown = player ?? held, player != nil {
                MiniPlayerPill(player: shown, progress: model.progressValue,
                               onToggle: { Track.tap("shell_toggle"); model.vm.toggle() }, onStop: { Track.tap("shell_stop"); model.vm.stop() })
                    .padding(.horizontal, QhSpacing.x4).padding(.bottom, 8).padding(.top, 4)
                    .transition(reduced ? .opacity : .move(edge: .bottom).combined(with: .opacity))
            }
        }
        .animation(reduced ? .easeOut(duration: 0.15) : QhMotion.bounds, value: player != nil)
        .onChange(of: player) { _, now in if let now { held = now } }
    }
}

/// The pill itself: shared by the tab roots (`MiniPlayerSlot`) and the mushaf pages. It owns the presentation of `PlayerSheet`.
struct MiniPlayerPill: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize
    let player: MiniPlayerUi
    let progress: CGFloat
    let onToggle: () -> Void
    let onStop: () -> Void
    @State private var drag: CGFloat = 0
    @State private var showSheet = false
    @State private var actions = PlayerStateModel()
    @Namespace private var namespace

    var body: some View {
        let height: CGFloat = typeSize.isAccessibilitySize ? 96 : 64
        PlayerMiniContent(player: player, progress: progress, onToggle: onToggle, onNext: { Track.tap("shell_next"); actions.vm.next() }, onStop: onStop,
                          onOpen: { Track.tap("shell_open"); showSheet = true })
            .frame(maxWidth: 560, minHeight: height)
            .playerCapsule()
            .matchedTransitionSource(id: PlayerZoom.id, in: namespace)
            .contentShape(Capsule())
            .offset(y: drag)
            .gesture(
                DragGesture(minimumDistance: 8)
                    .onChanged { drag = max($0.translation.height, 0) }
                    .onEnded { v in
                        if v.translation.height > 56 || v.predictedEndTranslation.height > 200 {
                            Track.gesture("swipe_down", "mini_player")
                            onStop()
                            drag = 0
                        } else {
                            withAnimation(reduced ? nil : QhMotion.snappy) { drag = 0 }
                        }
                    }
            )
            .accessibilityElement(children: .contain)
            .playerSheet(isPresented: $showSheet, namespace: namespace)
    }
}

/// Play / pause in a 36 pt disc inside a ring that fills as the ayah plays.
struct MiniPlayButton: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(Copy.self) private var copy
    let player: MiniPlayerUi
    let progress: CGFloat
    let onToggle: () -> Void
    @State private var smooth: CGFloat = 0

    var body: some View {
        let label = player.isPlaying ? copy.home.pause : copy.home.play
        ZStack {
            Circle().stroke(qh.colors.primary.opacity(0.14), lineWidth: 3)
            Circle().trim(from: 0, to: smooth).stroke(qh.colors.primary, style: StrokeStyle(lineWidth: 3, lineCap: .round)).rotationEffect(.degrees(-90))
            Circle().fill(qh.colors.primary).padding(6)
            Group {
                if player.hasError {
                    Image(systemName: "exclamationmark").font(.system(size: 16, weight: .bold))
                } else if player.isPreparing {
                    DotSpinner(color: qh.colors.onPrimary)
                } else {
                    // The triangle's weight sits left of its box: nudged right it looks centred in the disc.
                    Image(systemName: player.isPlaying ? "pause.fill" : "play.fill").font(.system(size: 17, weight: .bold))
                        .offset(x: player.isPlaying ? 0 : 1.5)
                        .contentTransition(reduced ? .identity : .symbolEffect(.replace))
                }
            }
            .foregroundStyle(qh.colors.onPrimary)
        }
        .frame(width: 50, height: 50)
        .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
        .contentShape(Circle())
        .pressable(haptic: .tick, shape: Circle(), highlight: false) { onToggle() }
        .animation(reduced ? nil : QhMotion.snappy, value: player.isPlaying)
        .onChange(of: progress) { old, now in
            if reduced || now < old { smooth = now } else { withAnimation(.linear(duration: 0.2)) { smooth = now } }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
        .accessibilityAddTraits(.isButton)
    }
}

/// Screens with their own player (the reader's dock, the mushaf's pill) hide the tab bar accessory while they are on screen; on iOS 26
/// the accessory stays visible over a hidden tab bar, so there would be two players.
@MainActor
@Observable
final class MiniPlayerGate {
    static let shared = MiniPlayerGate()
    var ownDocks = 0
}

extension View {
    /// This screen draws its own player: the tab bar accessory steps aside while it is shown.
    func ownsMiniPlayer() -> some View {
        onAppear { MiniPlayerGate.shared.ownDocks += 1 }
            .onDisappear { MiniPlayerGate.shared.ownDocks = max(0, MiniPlayerGate.shared.ownDocks - 1) }
    }

    /// Puts the mini player slot above the tab bar. Apply to the ROOT view of each tab (not to pushed screens: they have their own dock).
    /// On iOS 26 the player lives in the tab bar accessory (`miniPlayerAccessory`), so the inset is not drawn there.
    @ViewBuilder
    func miniPlayerInset(_ home: HomeModel) -> some View {
        if #available(iOS 26.1, *) {
            self
        } else {
            safeAreaInset(edge: .bottom, spacing: 0) { MiniPlayerSlot(home: home) }
        }
    }

    /// iOS 26: the mini player in the tab bar accessory (shown only while something plays). Below 26 nothing changes (`miniPlayerInset`).
    @ViewBuilder
    func miniPlayerAccessory(_ home: HomeModel) -> some View {
        if #available(iOS 26.1, *) {
            modifier(MiniPlayerAccessoryModifier())
        } else {
            self
        }
    }
}

/// The tab bar accessory (iOS 26): the system draws the glass and the tab bar folds it inline when the bar shrinks; the sheet of the
/// player is presented from the tab view itself and zooms out of the accessory.
@available(iOS 26.1, *)
private struct MiniPlayerAccessoryModifier: ViewModifier {
    @State private var model = PlayerStateModel()
    @State private var showSheet = false
    @Namespace private var namespace

    func body(content: Content) -> some View {
        content
            .tabViewBottomAccessory(isEnabled: model.mini.value != nil && MiniPlayerGate.shared.ownDocks == 0) {
                MiniPlayerAccessory(model: model, namespace: namespace) { showSheet = true }
            }
            .playerSheet(isPresented: $showSheet, namespace: namespace)
    }
}

/// The content of the tab bar accessory (iOS 26): play/pause, the surah and the live ayah, next, close. The system draws the glass; a
/// tap on the text opens the sheet of the player.
@available(iOS 26.1, *)
struct MiniPlayerAccessory: View {
    let model: PlayerStateModel
    let namespace: Namespace.ID
    let onOpen: () -> Void
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.tabViewBottomAccessoryPlacement) private var placement

    var body: some View {
        if let player = model.mini.value {
            let h = copy.home
            HStack(spacing: 0) {
                MiniPlayButton(player: player, progress: model.progressValue, onToggle: { Track.tap("shell_toggle_2"); model.vm.toggle() })
                Button(action: onOpen) {
                    VStack(alignment: .leading, spacing: 0) {
                        Text(player.name).font(.subheadline.weight(.semibold)).foregroundStyle(qh.colors.ink).lineLimit(1)
                        if placement != .inline {
                            Text(player.hasError ? h.audioError : h.playerSub(ayah: player.ayah, speed: player.speed))
                                .font(.caption).foregroundStyle(player.hasError ? qh.colors.danger : qh.colors.inkSecondary).lineLimit(1)
                                .contentTransition(reduced ? .identity : .numericText())
                                .animation(reduced ? nil : QhMotion.snappy, value: player.ayah)
                        }
                    }
                    .padding(.horizontal, QhSpacing.x2)
                    .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch, alignment: .leading)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel("\(player.name), \(h.playerSub(ayah: player.ayah, speed: player.speed))")
                .accessibilityHint(h.openPlayer)
                if placement != .inline {
                    Button { Track.tap("shell_next_2"); model.vm.next() } label: {
                        Image(systemName: "forward.fill").font(.system(size: 15, weight: .semibold)).foregroundStyle(qh.colors.ink)
                            .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(copy.reader.next)
                }
                Button { Track.tap("shell_stop_2"); model.vm.stop() } label: {
                    Image(systemName: "xmark").font(.system(size: 14, weight: .semibold)).foregroundStyle(qh.colors.inkSecondary)
                        .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(h.stop)
            }
            .padding(.horizontal, QhSpacing.x1)
            .matchedTransitionSource(id: PlayerZoom.id, in: namespace)
        }
    }
}
