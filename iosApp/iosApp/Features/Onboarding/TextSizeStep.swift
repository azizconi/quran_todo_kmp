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
    @Environment(\.onboardingBottomInset) private var inset
    @State private var translation: String?
    @State private var index = 0
    @State private var pinchBase: CGFloat = 1
    @Environment(\.dynamicTypeSize) private var typeSize
    /// The text size the page opened with: the dial keeps it, so its names do not grow and break while the finger moves the size.
    @State private var dialType: DynamicTypeSize?
    private var reading: ReadingPrefs { ReadingPrefs.shared }

    var body: some View {
        let c = copy.onboarding
        let f = copy.s7Settings.form
        let edition = TranslationChoiceModel.shared.edition(for: language)
        // The ayah grows with the size, so it scrolls in its own place on the iPhone's screen; the dial stays put under the finger at the bottom.
        let words = ShowcaseWords(title: c.textTitle, line: c.textHint)
        let dial = SizeDial(index: index, stops: TextPresets.shared.ladder.count,
                            anchors: Dictionary(uniqueKeysWithValues: TextPresets.shared.ladderAnchors.map { (Int(truncating: $0.key), f.presetName(id: $0.value)) }),
                            onChoose: choose, onHold: onHold)
            .environment(\.dynamicTypeSize, dialType ?? typeSize)
        VStack(spacing: 0) {
            if typeSize.isAccessibilitySize {
                ScrollView {
                    VStack(spacing: QhSpacing.x3) {
                        words
                        phone(edge: 14).frame(height: 360)
                    }
                }
                .scrollIndicators(.hidden)
            } else {
                words.padding(.bottom, QhSpacing.x4)
                phone(edge: 14).frame(maxHeight: .infinity)
            }
            // Nine fine steps (owner 2026-12-01: three are not enough); Normal, Large and Extra large are steps 2, 4 and 6.
            dial.padding(.top, QhSpacing.x2)
        }
        .padding(.horizontal, QhSpacing.screen)
        .padding(.top, QhSpacing.x3).padding(.bottom, max(inset, QhSpacing.x4))
        .onAppear {
            index = currentIndex()
            if dialType == nil { dialType = typeSize }
        }
        .task(id: edition.key) {
            translation = try? await ReadingPreviewSource.shared.translation(language: language)
        }
    }

    /// The ayah on the big iPhone: its screen scrolls inside; the bottom of the phone fades into the page.
    private func phone(edge: CGFloat) -> some View {
        let f = copy.s7Settings.form
        return GeometryReader { geo in
            ShowcasePhone {
                ScrollView {
                    ReadingPreview(uiSample: f.previewUiSample, arabic: ReadingPreviewSource.shared.ARABIC, face: reading.face,
                                   arabicSize: CGFloat(reading.size), translation: translation,
                                   translationSize: CGFloat(reading.translationSize))
                        .qhAnimation(QhMotion.gentle, value: index)
                        .simultaneousGesture(pinch)
                        .padding(.horizontal, edge).padding(.top, 6).padding(.bottom, 40)
                }
                .scrollIndicators(.hidden)
                .scrollBounceBehavior(.basedOnSize)
                .environment(\.qh, onboardingPhoneTheme(qh))
            }
            .frame(width: min(346, geo.size.width - 16), height: geo.size.height)
            .frame(maxWidth: .infinity)
            .mask(LinearGradient(stops: [.init(color: .black, location: 0), .init(color: .black, location: 0.86),
                                         .init(color: .clear, location: 1)], startPoint: .top, endPoint: .bottom))
        }
    }

    /// Two fingers: every 18% of scale change is one stop up (apart) or down (together).
    private var pinch: some Gesture {
        MagnifyGesture()
            .onChanged { value in
                onHold(true)
                let ratio = value.magnification / pinchBase
                if ratio > 1.18 {
                    Track.gesture("pinch_out", "onboarding_text_size")
                    choose(index + 1)
                    pinchBase = value.magnification
                } else if ratio < 0.82 {
                    Track.gesture("pinch_in", "onboarding_text_size")
                    choose(index - 1)
                    pinchBase = value.magnification
                }
            }
            .onEnded { _ in
                pinchBase = 1
                onHold(false)
            }
    }

    /// The step of the saved values on the nine-step ladder; sizes tuned in the settings sit on the nearest step by the Arabic size.
    private func currentIndex() -> Int {
        Int(TextPresets.shared.ladderIndex(uiStep: Int32(truncating: IosUi.shared.uiPrefs.uiTextStep.value),
                                           arabic: Int32(reading.size), translation: Int32(reading.translationSize)))
    }

    private func choose(_ target: Int) {
        let ladder = TextPresets.shared.ladder
        let clamped = min(max(target, 0), ladder.count - 1)
        let preset = ladder[clamped]
        guard Int32(truncating: IosUi.shared.uiPrefs.uiTextStep.value) != preset.uiStep || Int32(reading.size) != preset.arabic
            || Int32(reading.translationSize) != preset.translation else { return }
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
    @Environment(\.showcase) private var sc
    let index: Int
    let stops: Int
    /// The names of the named steps (2, 4, 6), shown under their own stops.
    let anchors: [Int: String]
    let onChoose: (Int) -> Void
    let onHold: (Bool) -> Void
    @Environment(\.onboardingTint) private var tint
    @Environment(\.qhReduceMotion) private var reduced
    @State private var dragX: CGFloat?
    @ScaledMetric(relativeTo: .callout) private var labelRow: CGFloat = 56

    private let thumb: CGFloat = 32

    var body: some View {
        VStack(spacing: QhSpacing.x2) {
            HStack(spacing: QhSpacing.x2) {
                Text("A").font(.system(size: 15, weight: .semibold)).foregroundStyle(sc.fg.opacity(0.75)).frame(width: 24)
                GeometryReader { geo in
                    let travel = max(geo.size.width - thumb, 1)
                    let stopX = { (i: Int) -> CGFloat in travel * CGFloat(i) / CGFloat(stops - 1) }
                    let x = dragX ?? stopX(index)
                    let nearest = { (x: CGFloat) -> Int in min(max(Int((x / travel * CGFloat(stops - 1)).rounded()), 0), stops - 1) }
                    ZStack(alignment: .leading) {
                        Capsule().fill(sc.glass(0.28)).frame(height: 6).padding(.horizontal, thumb / 2)
                        Capsule().fill(sc.solid).frame(width: max(x, 0), height: 6).padding(.leading, thumb / 2)
                        ForEach(0..<stops, id: \.self) { i in
                            let dot: CGFloat = anchors[i] == nil ? 6 : 10
                            Circle().fill(i <= index ? sc.solid : sc.glass(0.45))
                                .frame(width: dot, height: dot)
                                .offset(x: stopX(i) + thumb / 2 - dot / 2)
                        }
                        Circle().fill(sc.solid)
                            .overlay { Circle().fill(tint).frame(width: 12, height: 12) }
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
                Text("A").font(.system(size: 26, weight: .semibold)).foregroundStyle(sc.fg).frame(width: 28)
            }
            // The names stand under their own stops; a tap on a name jumps there.
            GeometryReader { geo in
                let start = 24 + QhSpacing.x2 + thumb / 2
                let end = geo.size.width - (28 + QhSpacing.x2 + thumb / 2)
                ForEach(anchors.keys.sorted(), id: \.self) { i in
                    let chosen = i == index
                    Text(anchors[i] ?? "")
                        .font(.custom(chosen ? "Manrope-ExtraBold" : "Manrope-Medium", size: 14, relativeTo: .callout))
                        .foregroundStyle(chosen ? sc.fg : sc.fg.opacity(0.75))
                        .multilineTextAlignment(.center)
                        // One word stays on one line (it shrinks a little instead of breaking); two words may take two lines.
                        .lineLimit((anchors[i] ?? "").contains(" ") ? 2 : 1).minimumScaleFactor(0.7)
                        .frame(width: (end - start) * 2 / CGFloat(stops - 1) - 4)
                        .padding(.vertical, QhSpacing.x2)
                        .contentShape(Rectangle())
                        .onTapGesture { Track.tap("onboarding_on_choose"); onChoose(i) }
                        .position(x: start + (end - start) * CGFloat(i) / CGFloat(stops - 1), y: labelRow / 2)
                }
            }
            .frame(height: labelRow)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityValue(anchors[index] ?? "\(index + 1) / \(stops)")
        .accessibilityAdjustableAction { direction in
            switch direction {
            case .increment: onChoose(index + 1)
            case .decrement: onChoose(index - 1)
            @unknown default: break
            }
        }
    }
}
