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

/// «Слушать с аята N» of the reader and the pages (stage 3): a glass button that starts the sound from the ayah on the reading line.
/// While the sound is on it turns into the mini player (play/pause, the live ayah number, next, close); a tap on the text opens
/// `PlayerSheet` with a zoom out of the mini player (motion 18). The button and the mini player are glass capsules, so the swap is
/// one shape changing its content.
struct ListenDock: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.qhReduceMotion) private var reduced
    let surah: Int
    let currentAyah: Int
    /// The idle play button goes away with the bar while the person reads down; the mini player stays.
    var hideIdle = false
    @State private var model = PlayerStateModel()
    @State private var showSheet = false
    @Namespace private var namespace

    var body: some View {
        let mini = model.mini.value
        ZStack {
            if let mini {
                PlayerMiniBar(
                    player: mini, progress: model.progressValue, namespace: namespace,
                    onToggle: { Track.tap("player_toggle"); model.vm.toggle() }, onNext: { Track.tap("player_next"); model.vm.next() }, onStop: { Track.tap("player_stop"); model.vm.stop() },
                    onOpen: { Track.tap("player_open"); showSheet = true }
                )
                .transition(reduced ? .opacity : .scale(scale: 0.92).combined(with: .opacity))
            } else {
                listenButton
                    .frame(maxWidth: .infinity, alignment: .trailing)
                    .opacity(hideIdle ? 0 : 1)
                    .offset(y: hideIdle ? 24 : 0)
                    .allowsHitTesting(!hideIdle)
                    .accessibilityHidden(hideIdle)
                    .animation(reduced ? .easeOut(duration: 0.15) : QhMotion.snappy, value: hideIdle)
                    .transition(reduced ? .opacity : .scale(scale: 0.92).combined(with: .opacity))
            }
        }
        .frame(maxWidth: 560)
        .animation(reduced ? .easeOut(duration: 0.15) : QhMotion.bounds, value: mini != nil)
        .padding(.horizontal, QhSpacing.x4)
        .frame(maxWidth: .infinity)
        .playerSheet(isPresented: $showSheet, namespace: namespace)
    }

    private var listenButton: some View {
        let label = copy.reading.listenFrom(ayah: Int32(currentAyah))
        return Button { Track.tap("player_listen_from");
            model.vm.listenFrom(surah: Int32(surah), ayah: Int32(currentAyah))
        } label: {
            Image(systemName: "play.fill").qhIcon(18, weight: .bold, relativeTo: .body)
                .foregroundStyle(qh.colors.ink)
                .frame(width: 52, height: 52)
                .qhGlass(in: Circle(), interactive: true)
                .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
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
            .frame(maxWidth: .infinity, minHeight: typeSize.isAccessibilitySize ? 88 : 60)
            .qhGlass(in: Capsule(), interactive: false)
            .matchedTransitionSource(id: PlayerZoom.id, in: namespace)
            .contentShape(Capsule())
    }
}

enum PlayerZoom { static let id = "player" }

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
