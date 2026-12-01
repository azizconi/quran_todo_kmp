import ComposeApp
import SwiftUI

/// The scrubber along the surah (stage 3, motion 16): a thumb at the right edge, at least 44 pt wide, that follows the reading and moves it
/// when it is dragged. While it is held a bubble beside it says «Аят · стр. · джуз» (it springs in), every new ayah ticks (selection) and the
/// start of a juz ticks stronger. The track is drawn only while held, with a mark where each juz starts. Only the thumb takes touches, so
/// the text under the edge keeps its taps.
struct SurahScrubberView: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(Copy.self) private var copy
    let surah: Int
    let ayahCount: Int
    /// The ayah on the reading line, 1-based.
    let current: Int
    let topInset: CGFloat
    let bottomInset: CGFloat
    let onBegin: () -> Void
    let onScrub: (Int) -> Void
    /// (the ayah where the drag began, the ayah where it ended)
    let onEnd: (Int, Int) -> Void

    @State private var dragging = false
    @State private var held = 1
    @State private var startedAt = 1
    @State private var lastTick = Date.distantPast

    private let thumbWidth: CGFloat = 44
    private let thumbHeight: CGFloat = 56

    var body: some View {
        GeometryReader { geo in
            let trackTop = topInset + thumbHeight / 2
            let trackHeight = max(geo.size.height - bottomInset - trackTop - thumbHeight / 2, 1)
            let shown = dragging ? held : current
            let fraction = CGFloat(SurahScrubber.shared.fractionOf(ayah: Int32(shown), ayahCount: Int32(ayahCount)))
            let y = trackTop + fraction * trackHeight
            ZStack(alignment: .topLeading) {
                if dragging { track(top: trackTop, height: trackHeight, width: geo.size.width) }
                if dragging {
                    bubble(shown)
                        .position(x: geo.size.width - thumbWidth - 80, y: y)
                        .transition(bubbleTransition)
                }
                thumb
                    .position(x: geo.size.width - thumbWidth / 2, y: y)
                    .gesture(DragGesture(minimumDistance: 0, coordinateSpace: .named("scrubber"))
                        .onChanged { value in drag(to: value.location.y, top: trackTop, height: trackHeight) }
                        .onEnded { _ in Track.gesture("drag", "reader_scrubber"); finish() })
            }
            .coordinateSpace(name: "scrubber")
            .animation(reduced ? .easeOut(duration: 0.15) : QhMotion.snappy, value: dragging)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.goTo.title)
        .accessibilityValue(copy.reading.scrubBubble(bubble: SurahScrubber.shared.bubble(surah: Int32(surah), ayah: Int32(current))))
        .accessibilityAdjustableAction { direction in
            let next = direction == .increment ? min(current + 1, ayahCount) : max(current - 1, 1)
            guard next != current else { return }
            onScrub(next)
        }
    }

    private var bubbleTransition: AnyTransition {
        reduced ? .opacity : .scale(scale: 0.9, anchor: .trailing).combined(with: .opacity)
    }

    private var thumb: some View {
        Capsule()
            .fill(dragging ? qh.colors.primary : qh.colors.inkTertiary.opacity(0.55))
            .frame(width: dragging ? 6 : 4, height: dragging ? 40 : 32)
            .frame(width: thumbWidth, height: thumbHeight, alignment: .trailing)
            .padding(.trailing, 0)
            .contentShape(Rectangle())
    }

    private func track(top: CGFloat, height: CGFloat, width: CGFloat) -> some View {
        let marks = SurahScrubber.shared.juzMarks(surah: Int32(surah)).map { CGFloat(truncating: $0) }
        return ZStack(alignment: .topTrailing) {
            Capsule().fill(qh.colors.hairline).frame(width: 2, height: height)
            ForEach(Array(marks.enumerated()), id: \.offset) { _, mark in
                Capsule().fill(qh.colors.inkTertiary).frame(width: 10, height: 2).offset(y: mark * height - 1)
            }
        }
        .frame(width: 10, height: height, alignment: .topTrailing)
        .position(x: width - 5, y: top + height / 2)
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }

    private func bubble(_ ayah: Int) -> some View {
        let text = copy.reading.scrubBubble(bubble: SurahScrubber.shared.bubble(surah: Int32(surah), ayah: Int32(ayah)))
        return Text(text).qhText({ $0.label }, color: { $0.onPrimary }).lineLimit(1)
            .padding(.horizontal, 12).frame(minHeight: 36)
            .background(qh.colors.primary, in: Capsule())
            .qhSoftShadow()
            .fixedSize()
            .allowsHitTesting(false)
            .accessibilityHidden(true)
    }

    private func drag(to y: CGFloat, top: CGFloat, height: CGFloat) {
        if !dragging {
            dragging = true
            held = current
            startedAt = current
            QhHaptics.shared.prepare()
            onBegin()
        }
        let fraction = Float(min(max((y - top) / height, 0), 1))
        let ayah = Int(SurahScrubber.shared.ayahAt(fraction: fraction, ayahCount: Int32(ayahCount)))
        guard ayah != held else { return }
        let kind = SurahScrubber.shared.tick(surah: Int32(surah), previousAyah: Int32(held), nextAyah: Int32(ayah))
        held = ayah
        let now = Date()
        if now.timeIntervalSince(lastTick) * 1000 >= Double(SurahScrubber.shared.TICK_MIN_INTERVAL_MS) || kind == .juz {
            lastTick = now
            QhHaptics.shared.perform(kind == .juz ? .tick : .step)
        }
        onScrub(ayah)
    }

    private func finish() {
        guard dragging else { return }
        let from = startedAt, to = held
        dragging = false
        onEnd(from, to)
    }
}
