import SwiftUI
import UIKit

/// The zoom of the page in view, done the way Photos does it: a `UIScrollView` that zooms around the fingers, pans with momentum, bounces
/// at the edges and at 1x / 4x, and hands a swipe at the edge over to the pager. The screen talks to the scroll view of the page in view
/// through this object (the «−» / «+» buttons and the double tap).
@MainActor
final class MushafZoomBridge {
    weak var scrollView: UIScrollView?

    /// Sets the zoom of the page in view (1...4).
    func set(_ scale: CGFloat, animated: Bool = true) {
        guard let sv = scrollView else { return }
        sv.setZoomScale(min(max(scale, sv.minimumZoomScale), sv.maximumZoomScale), animated: animated && !QhMotion.reduced)
    }

    /// A double tap at `point` of the page: 2.5x around it, or back to 1x when it is already zoomed.
    func toggle(at point: CGPoint) {
        guard let sv = scrollView else { return }
        if sv.zoomScale > sv.minimumZoomScale + 0.01 {
            sv.setZoomScale(sv.minimumZoomScale, animated: !QhMotion.reduced)
            return
        }
        let scale: CGFloat = 2.5
        let size = CGSize(width: sv.bounds.width / scale, height: sv.bounds.height / scale)
        sv.zoom(to: CGRect(x: point.x - size.width / 2, y: point.y - size.height / 2, width: size.width, height: size.height),
                animated: !QhMotion.reduced)
    }
}

/// One page of the mushaf inside its own zooming scroll view. The SwiftUI page is hosted as it is (its taps and long presses still land
/// on the right word: the scroll view only scales it); `onZoom` reports the zoom when a gesture or an animation ends.
struct MushafZoomHost<Content: View>: UIViewRepresentable {
    let content: Content
    let isCurrent: Bool
    let bridge: MushafZoomBridge
    let onZoom: (CGFloat) -> Void

    func makeUIView(context: Context) -> ZoomScrollView {
        let sv = ZoomScrollView()
        sv.minimumZoomScale = 1
        sv.maximumZoomScale = 4
        sv.bouncesZoom = true
        sv.alwaysBounceHorizontal = false
        sv.alwaysBounceVertical = false
        sv.showsHorizontalScrollIndicator = false
        sv.showsVerticalScrollIndicator = false
        sv.contentInsetAdjustmentBehavior = .never
        sv.decelerationRate = .normal
        sv.backgroundColor = .clear
        sv.delegate = context.coordinator
        let host = UIHostingController(rootView: content)
        host.view.backgroundColor = .clear
        host.safeAreaRegions = []
        sv.page = host.view
        sv.addSubview(host.view)
        context.coordinator.host = host
        return sv
    }

    func updateUIView(_ sv: ZoomScrollView, context: Context) {
        context.coordinator.parent = self
        context.coordinator.host?.rootView = content
        if isCurrent {
            bridge.scrollView = sv
        } else if sv.zoomScale != 1 {
            // A page that left the screen comes back at 1x, as in Photos.
            sv.setZoomScale(1, animated: false)
        }
    }

    func makeCoordinator() -> Coordinator { Coordinator(self) }

    final class Coordinator: NSObject, UIScrollViewDelegate {
        var parent: MushafZoomHost
        var host: UIHostingController<Content>?
        init(_ parent: MushafZoomHost) { self.parent = parent }

        func viewForZooming(in scrollView: UIScrollView) -> UIView? { host?.view }
        func scrollViewDidEndZooming(_ scrollView: UIScrollView, with view: UIView?, atScale scale: CGFloat) {
            if parent.isCurrent { parent.onZoom(scale) }
        }
    }
}

/// Keeps the hosted page the size of the scroll view at 1x (and on a new size, such as a rotation).
final class ZoomScrollView: UIScrollView {
    weak var page: UIView?
    private var laidOut = CGSize.zero

    override func layoutSubviews() {
        super.layoutSubviews()
        guard let page, bounds.size != laidOut, bounds.width > 0 else { return }
        laidOut = bounds.size
        zoomScale = 1
        page.frame = CGRect(origin: .zero, size: bounds.size)
        contentSize = bounds.size
    }
}
