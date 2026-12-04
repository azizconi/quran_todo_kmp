#if DEBUG
import UIKit

/// DEBUG demo videos (the Hifz+ showcase): `-qhShowTouches YES` draws a gold ring where a finger touches (the simulator's recording shows
/// no touches) and writes every touch to `Documents/qh_touches.log` as `epochSeconds x y began|moved|ended` in points, so the video
/// script can zoom to the place of a tap. `-qhTouchRings NO` keeps the log but draws no rings (the video script draws its own).
/// Watches the touches without taking them. Never in a release build.
enum TouchShow {
    private static var attached = Set<ObjectIdentifier>()

    @MainActor
    static func attachIfAsked() {
        guard UserDefaults.standard.bool(forKey: "qhShowTouches") else { return }
        if attached.isEmpty { try? FileManager.default.removeItem(at: logURL) }
        for scene in UIApplication.shared.connectedScenes {
            guard let windows = (scene as? UIWindowScene)?.windows else { continue }
            for window in windows where !attached.contains(ObjectIdentifier(window)) {
                attached.insert(ObjectIdentifier(window))
                let watcher = TouchWatcher(target: nil, action: nil)
                watcher.cancelsTouchesInView = false
                watcher.delaysTouchesBegan = false
                watcher.delaysTouchesEnded = false
                watcher.delegate = TouchWatcher.alwaysTogether
                window.addGestureRecognizer(watcher)
            }
        }
    }

    /// The gold rings on the screen; off with `-qhTouchRings NO`.
    static var rings: Bool { UserDefaults.standard.object(forKey: "qhTouchRings") == nil || UserDefaults.standard.bool(forKey: "qhTouchRings") }

    static let logURL: URL = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0].appendingPathComponent("qh_touches.log")

    static func log(_ phase: String, _ point: CGPoint) {
        let line = String(format: "%.3f %.1f %.1f %@\n", Date().timeIntervalSince1970, point.x, point.y, phase)
        if let handle = try? FileHandle(forWritingTo: logURL) {
            handle.seekToEndOfFile()
            handle.write(Data(line.utf8))
            try? handle.close()
        } else {
            try? Data(line.utf8).write(to: logURL)
        }
    }
}

/// Sees every touch of its window and never recognizes, so nothing else is disturbed.
private final class TouchWatcher: UIGestureRecognizer {
    final class Together: NSObject, UIGestureRecognizerDelegate {
        func gestureRecognizer(_ g: UIGestureRecognizer, shouldRecognizeSimultaneouslyWith other: UIGestureRecognizer) -> Bool { true }
    }
    static let alwaysTogether = Together()
    private var rings: [ObjectIdentifier: UIView] = [:]

    override func touchesBegan(_ touches: Set<UITouch>, with event: UIEvent) {
        guard let window = view as? UIWindow else { return }
        for touch in touches {
            let point = touch.location(in: window)
            TouchShow.log("began", point)
            guard TouchShow.rings else { continue }
            let ring = UIView(frame: CGRect(x: 0, y: 0, width: 54, height: 54))
            ring.center = point
            ring.isUserInteractionEnabled = false
            ring.layer.cornerRadius = 27
            ring.layer.borderWidth = 3
            ring.layer.borderColor = UIColor(red: 0.87, green: 0.72, blue: 0.42, alpha: 1).cgColor
            ring.backgroundColor = UIColor(red: 0.87, green: 0.72, blue: 0.42, alpha: 0.35)
            ring.layer.zPosition = 10_000
            ring.transform = CGAffineTransform(scaleX: 0.6, y: 0.6)
            window.addSubview(ring)
            UIView.animate(withDuration: 0.15) { ring.transform = .identity }
            rings[ObjectIdentifier(touch)] = ring
        }
    }

    override func touchesMoved(_ touches: Set<UITouch>, with event: UIEvent) {
        guard let window = view as? UIWindow else { return }
        for touch in touches {
            let point = touch.location(in: window)
            rings[ObjectIdentifier(touch)]?.center = point
        }
    }

    override func touchesEnded(_ touches: Set<UITouch>, with event: UIEvent) { finish(touches) }
    override func touchesCancelled(_ touches: Set<UITouch>, with event: UIEvent) { finish(touches) }

    private func finish(_ touches: Set<UITouch>) {
        guard let window = view as? UIWindow else { return }
        for touch in touches {
            TouchShow.log("ended", touch.location(in: window))
            guard let ring = rings.removeValue(forKey: ObjectIdentifier(touch)) else { continue }
            window.bringSubviewToFront(ring)
            UIView.animate(withDuration: 0.45, animations: {
                ring.transform = CGAffineTransform(scaleX: 1.7, y: 1.7)
                ring.alpha = 0
            }, completion: { _ in ring.removeFromSuperview() })
        }
        if state == .possible, rings.isEmpty { reset() }
    }
}
#endif
