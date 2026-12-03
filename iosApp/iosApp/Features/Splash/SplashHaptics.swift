import CoreHaptics
import UIKit

/// The splash haptics: one Core Haptics pattern (UIKit generators as the fallback). The engine is created after the first frame.
@MainActor
final class SplashHaptics {
    private struct Tick { let ms: Double; let intensity: Float; let sharpness: Float }

    private var engine: CHHapticEngine?
    private var player: CHHapticPatternPlayer?
    private var work: [DispatchWorkItem] = []
    private var cancelled = false
    private let soft = UIImpactFeedbackGenerator(style: .soft)
    private let medium = UIImpactFeedbackGenerator(style: .medium)

    private var allowed: Bool { QhHaptics.shared.enabled && !UIAccessibility.isReduceMotionEnabled }

    private static let full: [Tick] = [
        Tick(ms: 450, intensity: 0.3, sharpness: 0.4), Tick(ms: 600, intensity: 0.3, sharpness: 0.4),
        Tick(ms: 750, intensity: 0.3, sharpness: 0.4), Tick(ms: 900, intensity: 0.3, sharpness: 0.4),
        Tick(ms: 1480, intensity: 0.4, sharpness: 0.5), Tick(ms: 1620, intensity: 0.7, sharpness: 0.3),
    ]

    /// Plays the events from `fromMs` of the full timeline on (0 = all, 1000 = after a skip). Call after the first frame.
    func start(variant: SplashVariant, fromMs: Double = 0) {
        guard allowed, variant != .still else { return }
        cancelled = false
        let events: [Tick] = variant == .short
            ? [Tick(ms: 300, intensity: 0.3, sharpness: 0.4)]
            : Self.full.filter { $0.ms >= fromMs }
        let flight = variant == .full && fromMs <= 1000
        if CHHapticEngine.capabilitiesForHardware().supportsHaptics, startEngine(events: events, flight: flight, fromMs: fromMs) { return }
        fallback(events: events, fromMs: fromMs)
    }

    func cancel() {
        cancelled = true
        work.forEach { $0.cancel() }
        work = []
        try? player?.stop(atTime: CHHapticTimeImmediate)
        engine?.stop()
        player = nil
        engine = nil
    }

    private func startEngine(events: [Tick], flight: Bool, fromMs: Double) -> Bool {
        do {
            let engine = try CHHapticEngine()
            engine.isAutoShutdownEnabled = true
            engine.resetHandler = { [weak engine] in try? engine?.start() }
            try engine.start()
            var chEvents = events.map { tick in
                CHHapticEvent(eventType: .hapticTransient, parameters: [
                    CHHapticEventParameter(parameterID: .hapticIntensity, value: tick.intensity),
                    CHHapticEventParameter(parameterID: .hapticSharpness, value: tick.sharpness),
                ], relativeTime: (tick.ms - fromMs) / 1000)
            }
            var curves: [CHHapticParameterCurve] = []
            if flight {
                let at = (1000 - fromMs) / 1000
                chEvents.append(CHHapticEvent(eventType: .hapticContinuous, parameters: [
                    CHHapticEventParameter(parameterID: .hapticIntensity, value: 1),
                    CHHapticEventParameter(parameterID: .hapticSharpness, value: 0.2),
                ], relativeTime: at, duration: 0.6))
                curves.append(CHHapticParameterCurve(parameterID: .hapticIntensityControl, controlPoints: [
                    .init(relativeTime: 0, value: 0.1), .init(relativeTime: 0.6, value: 0.4),
                ], relativeTime: at))
            }
            guard !chEvents.isEmpty else { return false }
            let pattern = try CHHapticPattern(events: chEvents, parameterCurves: curves)
            let player = try engine.makePlayer(with: pattern)
            try player.start(atTime: CHHapticTimeImmediate)
            self.engine = engine
            self.player = player
            return true
        } catch {
            return false
        }
    }

    /// UIKit generators: soft ticks, medium for the "inside" event, nothing for the continuous part.
    private func fallback(events: [Tick], fromMs: Double) {
        soft.prepare()
        medium.prepare()
        for tick in events {
            let item = DispatchWorkItem { [weak self] in
                guard let self, !self.cancelled else { return }
                if tick.ms == 1620 { self.medium.impactOccurred() } else { self.soft.impactOccurred(intensity: CGFloat(tick.intensity + 0.2)) }
            }
            work.append(item)
            DispatchQueue.main.asyncAfter(deadline: .now() + (tick.ms - fromMs) / 1000, execute: item)
        }
    }
}
