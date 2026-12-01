import ComposeApp
import SwiftUI

// MARK: - Page 2: text size

/// Page 2 (onboarding v2): the text size, on its own. A live ayah (1:2, its translation in the chosen language) and a three-stop dial
/// (Normal, Large, Extra large). Drag the thumb or tap a stop; or pinch the ayah. Every stop gives a tick and sets the app text step and
/// both reading sizes at once (the shared `TextPresets`), so the ayah and the page grow under the finger. While the dial or a pinch holds
/// the finger, `onHold(true)` keeps the page swipe of `OnboardingView` out of it.
struct TextSizeStep: View {
    let language: AppLanguage
    var onHold: (Bool) -> Void = { _ in }
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @State private var translation: String?
    @State private var index = 0
    @State private var pinchBase: CGFloat = 1
    private var reading: ReadingPrefs { ReadingPrefs.shared }

    var body: some View {
        let c = copy.onboarding
        let f = copy.s7Settings.form
        let edition = TranslationChoiceModel.shared.edition(for: language)
        // The ayah grows with the size, so it scrolls in its own area; the dial stays put under the finger at the bottom.
        VStack(spacing: 0) {
            Text(c.textTitle).qhText({ $0.display }).multilineTextAlignment(.center).accessibilityAddTraits(.isHeader)
                .padding(.bottom, QhSpacing.x2)
            Text(c.textHint).qhText({ $0.body }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
                .padding(.bottom, QhSpacing.x4)
            ScrollView {
                ReadingPreview(uiSample: f.previewUiSample, arabic: ReadingPreviewSource.shared.ARABIC, face: reading.face,
                               arabicSize: CGFloat(reading.size), translation: translation,
                               translationSize: CGFloat(reading.translationSize))
                    .qhAnimation(QhMotion.gentle, value: index)
                    .simultaneousGesture(pinch)
            }
            .scrollIndicators(.hidden)
            .scrollBounceBehavior(.basedOnSize)
            .padding(.bottom, QhSpacing.x4)
            SizeDial(index: index, labels: TextPresets.shared.all.map { f.presetName(id: $0.id) },
                     onChoose: choose, onHold: onHold)
        }
        .padding(.horizontal, QhSpacing.screen)
        .padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x4)
        .onAppear { index = currentIndex() }
        .task(id: edition.key) {
            translation = try? await ReadingPreviewSource.shared.translation(language: language)
        }
    }

    /// Two fingers: every 18% of scale change is one stop up (apart) or down (together).
    private var pinch: some Gesture {
        MagnifyGesture()
            .onChanged { value in
                onHold(true)
                let ratio = value.magnification / pinchBase
                if ratio > 1.18 {
                    choose(index + 1)
                    pinchBase = value.magnification
                } else if ratio < 0.82 {
                    choose(index - 1)
                    pinchBase = value.magnification
                }
            }
            .onEnded { _ in
                pinchBase = 1
                onHold(false)
            }
    }

    /// The stop of the saved values; values tuned by hand in an earlier run sit on the nearest stop by the Arabic size.
    private func currentIndex() -> Int {
        let presets = TextPresets.shared.all
        let step = Int32(truncating: IosUi.shared.uiPrefs.uiTextStep.value)
        if let match = TextPresets.shared.match(uiStep: step, arabic: Int32(reading.size), translation: Int32(reading.translationSize)),
           let i = presets.firstIndex(where: { $0.id == match.id }) {
            return i
        }
        return presets.indices.min(by: { abs(Int(presets[$0].arabic) - reading.size) < abs(Int(presets[$1].arabic) - reading.size) }) ?? 0
    }

    private func choose(_ target: Int) {
        let presets = TextPresets.shared.all
        let clamped = min(max(target, 0), presets.count - 1)
        guard clamped != index || TextPresets.shared.match(
            uiStep: Int32(truncating: IosUi.shared.uiPrefs.uiTextStep.value),
            arabic: Int32(reading.size), translation: Int32(reading.translationSize)) == nil else { return }
        let preset = presets[clamped]
        QhHaptics.shared.perform(.tick)
        IosUi.shared.uiPrefs.setUiTextStep(value: Int32(preset.uiStep))
        reading.setSize(Int(preset.arabic))
        reading.setTranslationSize(Int(preset.translation))
        index = clamped
    }
}

/// The size dial: a small «A» and a large «A» at the ends of a track with three stops, the stop names under it. The thumb follows the
/// finger and springs to the nearest stop; crossing a stop chooses it. A tap on the track or a name jumps there.
private struct SizeDial: View {
    let index: Int
    let labels: [String]
    let onChoose: (Int) -> Void
    let onHold: (Bool) -> Void
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @State private var dragX: CGFloat?

    private let thumb: CGFloat = 32

    var body: some View {
        let stops = labels.count
        VStack(spacing: QhSpacing.x2) {
            HStack(spacing: QhSpacing.x2) {
                Text("A").font(.system(size: 15, weight: .semibold)).foregroundStyle(qh.colors.inkSecondary).frame(width: 24)
                GeometryReader { geo in
                    let travel = max(geo.size.width - thumb, 1)
                    let stopX = { (i: Int) -> CGFloat in travel * CGFloat(i) / CGFloat(stops - 1) }
                    let x = dragX ?? stopX(index)
                    let nearest = { (x: CGFloat) -> Int in min(max(Int((x / travel * CGFloat(stops - 1)).rounded()), 0), stops - 1) }
                    ZStack(alignment: .leading) {
                        Capsule().fill(qh.colors.surfaceStrong).frame(height: 6).padding(.horizontal, thumb / 2)
                        Capsule().fill(qh.colors.primary).frame(width: max(x, 0), height: 6).padding(.leading, thumb / 2)
                        ForEach(0..<stops, id: \.self) { i in
                            Circle().fill(i <= index ? qh.colors.primary : qh.colors.inkTertiary)
                                .frame(width: 10, height: 10)
                                .offset(x: stopX(i) + thumb / 2 - 5)
                        }
                        Circle().fill(qh.colors.surface)
                            .overlay { Circle().fill(qh.colors.primary).frame(width: 12, height: 12) }
                            .frame(width: thumb, height: thumb)
                            .shadow(color: .black.opacity(0.18), radius: 4, y: 2)
                            .scaleEffect(dragX == nil ? 1 : 1.12)
                            .offset(x: x)
                    }
                    .frame(maxHeight: .infinity)
                    .contentShape(Rectangle())
                    .highPriorityGesture(
                        DragGesture(minimumDistance: 0)
                            .onChanged { value in
                                if dragX == nil { onHold(true) }
                                let next = min(max(value.location.x - thumb / 2, 0), travel)
                                dragX = next
                                let stop = nearest(next)
                                if stop != index { onChoose(stop) }
                            }
                            .onEnded { value in
                                let stop = nearest(min(max(value.location.x - thumb / 2, 0), travel))
                                if stop != index { onChoose(stop) }
                                withAnimation(reduced ? nil : QhMotion.bouncy) { dragX = nil }
                                onHold(false)
                            }
                    )
                    .animation(reduced ? nil : QhMotion.bouncy, value: index)
                }
                .frame(height: 48)
                Text("A").font(.system(size: 26, weight: .semibold)).foregroundStyle(qh.colors.ink).frame(width: 28)
            }
            HStack(spacing: 0) {
                ForEach(Array(labels.enumerated()), id: \.offset) { i, label in
                    let chosen = i == index
                    Text(label)
                        .qhText({ chosen ? $0.callout.weight("SemiBold") : $0.callout }, color: { chosen ? $0.primary : $0.inkSecondary })
                        .multilineTextAlignment(i == 0 ? .leading : (i == stops - 1 ? .trailing : .center))
                        .frame(maxWidth: .infinity, alignment: i == 0 ? .leading : (i == stops - 1 ? .trailing : .center))
                        .padding(.vertical, QhSpacing.x2)
                        .contentShape(Rectangle())
                        .onTapGesture { onChoose(i) }
                }
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityValue(labels[index])
        .accessibilityAdjustableAction { direction in
            switch direction {
            case .increment: onChoose(index + 1)
            case .decrement: onChoose(index - 1)
            @unknown default: break
            }
        }
    }
}
