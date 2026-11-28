import ComposeApp
import SwiftUI

/// One of the nine line drawings of the app (phase 5, decision 2), from the one shared source (`InkLibrary`): the lines are drawn
/// one after another in 0.8 s with `Shape.trim`, the gold one last, then the pale green fills appear in 0.2 s (movement no. 28), once
/// per appearance. Under Reduce Motion the picture fades in over 150 ms instead. The colours are the role tokens of `qh.colors`.
///
/// The size follows Dynamic Type: up to AX2 the full size (160 pt on the long side), AX3 and AX4 64 pt, AX5 nothing at all (the text
/// and the button get the room). The picture is decoration unless `label` is given.
///
/// ```swift
/// InkIllustration(.lantern)
/// QhEmptyState(title: "...", ink: .bookRibbon)
/// ```
struct InkIllustration: View {
    let id: InkId
    var label: String?
    /// `false` draws the finished picture at once (a catalogue, a preview).
    var animate: Bool
    /// Forces a size instead of following Dynamic Type.
    var size: InkSize?

    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize
    @State private var time: Double
    @State private var alpha: Double
    @State private var played = false

    init(_ id: InkId, label: String? = nil, animate: Bool = true, size: InkSize? = nil) {
        self.id = id
        self.label = label
        self.animate = animate
        self.size = size
        _time = State(initialValue: animate ? 0 : InkModel.model(for: id).totalMs)
        _alpha = State(initialValue: animate ? 0 : 1)
    }

    var body: some View {
        let model = InkModel.model(for: id)
        let resolved = size ?? Self.size(for: typeSize)
        if resolved == .hidden {
            EmptyView()
        } else {
            let extent = InkMotion.shared.extent(drawing: model.drawing, size: resolved)
            InkCanvas(model: model, time: time, alpha: alpha)
                .frame(width: CGFloat(extent.width), height: CGFloat(extent.height))
                .accessibilityHidden(label == nil)
                .accessibilityLabel(label ?? "")
                .onAppear { play(model) }
        }
    }

    /// The size at a Dynamic Type size (the shared rule: `InkMotion.sizeForAccessibilityLevel`).
    static func size(for type: DynamicTypeSize) -> InkSize {
        let level: Int32
        switch type {
        case .accessibility1: level = 1
        case .accessibility2: level = 2
        case .accessibility3: level = 3
        case .accessibility4: level = 4
        case .accessibility5: level = 5
        default: level = 0
        }
        return InkMotion.shared.sizeForAccessibilityLevel(level: level)
    }

    private func play(_ model: InkModel) {
        guard animate, !played else { return }
        played = true
        if reduced {
            time = model.totalMs
            alpha = 0
            withAnimation(.easeOut(duration: Double(InkMotion.shared.REDUCED_FADE_MS) / 1000)) { alpha = 1 }
        } else {
            alpha = 1
            time = 0
            withAnimation(.linear(duration: model.totalMs / 1000)) { time = model.totalMs }
        }
    }
}

// MARK: - The model: the strokes as SwiftUI values, built once per drawing

/// The segments of a drawing as SwiftUI `Path`s with their timing. Building a path from the Kotlin arrays crosses the bridge once per
/// number, so every drawing is built once and kept.
final class InkModel {
    struct Stroke {
        let role: InkRole
        let path: Path
        let width: CGFloat
        let alpha: Double
        let isFill: Bool
        let startMs: Double
        let durationMs: Double
    }

    let drawing: InkDrawing
    let width: CGFloat
    let height: CGFloat
    let strokes: [Stroke]
    let totalMs: Double
    let fillStartMs: Double
    let fillMs: Double

    private static var cache: [String: InkModel] = [:]

    static func model(for id: InkId) -> InkModel {
        if let hit = cache[id.name] { return hit }
        let made = InkModel(id: id)
        cache[id.name] = made
        return made
    }

    private init(id: InkId) {
        let drawing = InkLibrary.shared.drawing(id: id)
        let schedule = InkMotion.shared.schedule(drawing: drawing)
        var built: [Stroke] = []
        for (index, stroke) in drawing.strokes.enumerated() {
            let timing = schedule.timingOf(strokeIndex: Int32(index))
            built.append(
                Stroke(
                    role: stroke.role,
                    path: InkModel.path(from: stroke.segments),
                    width: CGFloat(stroke.widthPt),
                    alpha: Double(stroke.alpha),
                    isFill: stroke.role == .greenFill || stroke.role == .paper,
                    startMs: Double(timing?.startMs ?? 0),
                    durationMs: Double(timing?.durationMs ?? 1)
                )
            )
        }
        self.drawing = drawing
        self.width = CGFloat(drawing.width)
        self.height = CGFloat(drawing.height)
        self.strokes = built
        self.fillStartMs = Double(schedule.fillStartMs)
        self.fillMs = Double(schedule.fillMs)
        self.totalMs = Double(schedule.totalMs)
    }

    /// 0 = move (2 numbers), 1 = line (2), 2 = cubic (6), 3 = close (0): the contract of `InkSegments`.
    private static func path(from segments: InkSegments) -> Path {
        var path = Path()
        var at: Int32 = 0
        func point() -> CGPoint {
            let p = CGPoint(x: CGFloat(segments.points.get(index: at)), y: CGFloat(segments.points.get(index: at + 1)))
            at += 2
            return p
        }
        for i in 0..<segments.commands.size {
            switch segments.commands.get(index: i) {
            case 0: path.move(to: point())
            case 1: path.addLine(to: point())
            case 2:
                let c1 = point(), c2 = point(), end = point()
                path.addCurve(to: end, control1: c1, control2: c2)
            default: path.closeSubpath()
            }
        }
        return path
    }
}

// MARK: - Drawing

/// A stroke path in the units of the drawing, scaled to the frame it is given (the line width stays in points).
private struct InkShape: Shape {
    let path: Path
    let width: CGFloat
    let height: CGFloat

    func path(in rect: CGRect) -> Path {
        path.applying(CGAffineTransform(scaleX: rect.width / width, y: rect.height / height))
    }
}

/// The picture at one moment (`time` in milliseconds of the drawing). It is `Animatable`, so SwiftUI evaluates `body` for every frame
/// of `withAnimation` and each stroke is trimmed to the part that is drawn by then.
private struct InkCanvas: View, Animatable {
    let model: InkModel
    var time: Double
    var alpha: Double
    @Environment(\.qh) private var qh

    var animatableData: AnimatablePair<Double, Double> {
        get { AnimatablePair(time, alpha) }
        set { time = newValue.first; alpha = newValue.second }
    }

    var body: some View {
        ZStack {
            ForEach(Array(model.strokes.enumerated()), id: \.offset) { _, stroke in
                layer(stroke)
            }
        }
        .compositingGroup()
    }

    @ViewBuilder
    private func layer(_ stroke: InkModel.Stroke) -> some View {
        let shape = InkShape(path: stroke.path, width: model.width, height: model.height)
        let color = Self.color(of: stroke.role, qh.colors).opacity(stroke.alpha * alpha)
        if stroke.role == .paper {
            shape.fill(color)
        } else if stroke.isFill {
            // The green area comes after the lines: it fades in during the last 200 ms.
            let t = min(1, max(0, (time - model.fillStartMs) / model.fillMs))
            shape.fill(color).opacity(t)
        } else {
            let fraction = min(1, max(0, (time - stroke.startMs) / stroke.durationMs))
            if fraction > 0 {
                shape.trim(from: 0, to: fraction)
                    .stroke(color, style: StrokeStyle(lineWidth: stroke.width, lineCap: .round, lineJoin: .round))
            }
        }
    }

    private static func color(of role: InkRole, _ colors: QhColors) -> Color {
        switch role {
        case .ink: return colors.ink
        case .inkSoft: return colors.inkSecondary
        case .gold: return colors.gold
        case .greenFill: return colors.primaryContainer
        case .paper: return colors.bg
        }
    }
}

#Preview("Ink light") { InkPreview().qhPreviewTheme() }
#Preview("Ink dark") { InkPreview().qhPreviewTheme(dark: true) }

private struct InkPreview: View {
    var body: some View {
        ScrollView {
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 150))], spacing: 16) {
                ForEach(Array(InkId.allCases), id: \.name) { id in
                    VStack { InkIllustration(id, animate: false); Text(id.catalogCode).font(.caption) }
                }
            }.padding()
        }
    }
}
