import ComposeApp
import SwiftUI

/// A one-time "how it works" full page for a feature (UX26), in the showcase look (ShowcaseKit): the gradient of the theme, the picture
/// on top (the demo in a big iPhone, or a photo, or an SF Symbol), a title, one line, up to three numbered steps, the start button
/// and an optional text button. Generic: it takes strings and closures only.
struct FeatureIntroSheet: View {
    let icon: String
    let title: String
    let oneLine: String
    let steps: [String]
    let startLabel: String
    /// One quiet line under the steps (the lesson: the app does not replace a teacher).
    var note: String?
    var secondaryLabel: String?
    var onSecondary: (() -> Void)?
    /// A picture on top instead of the icon (a banner's photo, PROMO_BANNERS_PLAN), when there is no demo.
    var hero: UIImage?
    /// The looping demo on top (the owner, 2026-12-03: an intro shows the feature). Wins over `hero` and the icon.
    var demo: FeatureDemo?
    let onStart: () -> Void

    init(icon: String, title: String, oneLine: String, steps: [String], startLabel: String, note: String? = nil, secondaryLabel: String? = nil,
         onSecondary: (() -> Void)? = nil, hero: UIImage? = nil, demo: FeatureDemo? = nil, onStart: @escaping () -> Void) {
        self.icon = icon
        self.title = title
        self.oneLine = oneLine
        self.steps = steps
        self.startLabel = startLabel
        self.note = note
        self.secondaryLabel = secondaryLabel
        self.onSecondary = onSecondary
        self.hero = hero
        self.demo = demo
        self.onStart = onStart
    }

    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy: Copy?
    @Environment(\.showcase) private var style

    var body: some View {
        ScrollView {
            VStack(spacing: QhSpacing.x5) {
                top
                ShowcaseWords(title: title, line: oneLine, note: note)
                    .padding(.horizontal, QhSpacing.x2)
                stepsList
            }
            .padding(.horizontal, QhSpacing.x4)
            .qhReadableWidth(QhAdaptive.panel)
            .padding(.top, demo == nil && hero == nil ? QhSpacing.x8 * 2 : QhSpacing.x8)
            .padding(.bottom, QhSpacing.x4)
        }
        .scrollBounceBehavior(.basedOnSize)
        .safeAreaInset(edge: .bottom, spacing: 0) {
            VStack(spacing: QhSpacing.x1) {
                ShowcaseButton(title: startLabel, action: onStart)
                if let secondaryLabel, let onSecondary {
                    Button(action: onSecondary) {
                        Text(secondaryLabel)
                            .font(.custom("Manrope-SemiBold", size: 16, relativeTo: .body))
                            .foregroundStyle(style.fg.opacity(0.75))
                            .frame(maxWidth: .infinity, minHeight: 44)
                    }
                    .buttonStyle(ShowcasePressStyle())
                }
            }
            .padding(.horizontal, QhSpacing.x4)
            .qhReadableWidth(QhAdaptive.panel)
            .padding(.top, QhSpacing.x5)
            .padding(.bottom, QhSpacing.x2)
            .background(ShowcaseBottomFade())
        }
        .overlay(alignment: .topTrailing) {
            // A full page (owner 2026-12-03: intros are not bottom sheets): the cross closes it without starting.
            Button { Track.tap("feature_intro_close"); dismiss() } label: {
                Image(systemName: "xmark")
                    .font(.system(size: 15, weight: .bold))
                    .foregroundStyle(style.fg)
                    .frame(width: 36, height: 36)
                    .background(style.glass(0.18), in: Circle())
                    .frame(width: 44, height: 44)
            }
            .buttonStyle(ShowcasePressStyle())
            .padding(.trailing, QhSpacing.x2)
            .accessibilityLabel(copy?.a11y.sheetClose ?? "Close")
        }
        .background { ShowcasePageBackground() }
        .preferredColorScheme(style.scheme)
        .trackDismiss()
    }

    @ViewBuilder private var top: some View {
        if let demo {
            // The phone is 78% of the page's width, 360 pt high, and goes on below: its bottom is cut and faded into the gradient.
            GeometryReader { geo in
                Group {
                    if let clip = ShowcaseClips.name(demo.feature.key, language: copy?.language) {
                        // The real app, recorded (screen.py), with its own 9:41 and island.
                        ShowcasePhone(statusBar: false) { ShowcaseScreenVideo(name: clip) }
                    } else {
                        ShowcasePhone {
                            DemoPicture(durationMs: Int(demo.durationMs), posterT: F(demo.posterT), active: true, label: title, bare: true,
                                        scene: Pen.scene(for: demo))
                        }
                    }
                }
                .frame(width: min(geo.size.width * 0.78, 360 * 346 / 402 * 0.9), height: 360)
                .overlay(alignment: .bottom) {
                    LinearGradient(colors: [style.page[1].opacity(0), style.page[1]], startPoint: .top, endPoint: .bottom)
                        .frame(height: 96)
                }
                .clipped()
                .frame(maxWidth: .infinity)
            }
            .frame(height: 360)
            .padding(.horizontal, -QhSpacing.x4)
            .accessibilityHidden(true)
        } else if let hero {
            Image(uiImage: hero).resizable().aspectRatio(2, contentMode: .fit)
                .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
                .accessibilityHidden(true)
        } else {
            Image(systemName: icon)
                .qhIcon(30, weight: .semibold, relativeTo: .title)
                .foregroundStyle(style.onSolid)
                .frame(width: 72, height: 72)
                .background(style.solid, in: Circle())
                .accessibilityHidden(true)
        }
    }

    /// The steps: each one a row on a quiet card, a number in a small solid disc.
    private var stepsList: some View {
        let shown = Array(steps.prefix(3).enumerated())
        return VStack(spacing: QhSpacing.x2) {
            ForEach(shown, id: \.offset) { index, step in
                HStack(alignment: .center, spacing: QhSpacing.x3) {
                    Text("\(index + 1)")
                        .font(.custom("Manrope-ExtraBold", size: 14, relativeTo: .subheadline))
                        .foregroundStyle(style.onSolid)
                        .frame(width: 28, height: 28)
                        .background(style.solid, in: Circle())
                        .accessibilityHidden(true)
                    Text(step)
                        .font(.custom("Manrope-Medium", size: 16, relativeTo: .body))
                        .foregroundStyle(style.fg)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .padding(.horizontal, QhSpacing.x4)
                .padding(.vertical, QhSpacing.x3)
                .background(style.glass(0.14), in: RoundedRectangle(cornerRadius: 18, style: .continuous))
                .accessibilityElement(children: .combine)
            }
        }
    }
}

/// Where the "intro seen" flags live. `UserDefaults` by default; the app wires `UiPrefs.isFeatureIntroSeen` / `markFeatureIntroSeen`
/// by passing its own closures.
struct QhFeatureIntroStore {
    var isSeen: (String) -> Bool
    var markSeen: (String) -> Void

    /// The shared `UiPrefs` flags (UX26-A), reset by «Показать подсказки снова» on both platforms.
    static let prefs = QhFeatureIntroStore(
        isSeen: { IosUi.shared.uiPrefs.isFeatureIntroSeen(id: $0) },
        markSeen: { IosUi.shared.uiPrefs.markFeatureIntroSeen(id: $0) }
    )
}

private struct FeatureIntroOnce<Sheet: View>: ViewModifier {
    let id: String
    let store: QhFeatureIntroStore
    let sheet: () -> Sheet
    @State private var shown = false
    @State private var checked = false

    func body(content: Content) -> some View {
        content
            .task {
                guard !checked else { return }
                checked = true
                if !store.isSeen(id) { shown = true }
            }
            .fullScreenCover(isPresented: $shown, onDismiss: { store.markSeen(id) }, content: sheet)
    }
}

extension View {
    /// Shows `content` (a `FeatureIntroSheet`) the first time this view appears, then marks `id` as seen when it is dismissed.
    /// Pass the shared flags as `store` (`UiPrefs.isFeatureIntroSeen(id:)` / `markFeatureIntroSeen(id:)`) once they exist.
    func qhFeatureIntro<Sheet: View>(id: String, store: QhFeatureIntroStore = .prefs,
                                     @ViewBuilder content: @escaping () -> Sheet) -> some View {
        modifier(FeatureIntroOnce(id: id, store: store, sheet: content))
    }

    /// Shows the intro on demand (a "?" button), without the seen flag.
    func qhFeatureIntro<Sheet: View>(isPresented: Binding<Bool>, @ViewBuilder content: @escaping () -> Sheet) -> some View {
        fullScreenCover(isPresented: isPresented, content: content)
    }
}

#Preview("FeatureIntro light") { introPreview.qhPreviewTheme() }
#Preview("FeatureIntro dark") { introPreview.qhPreviewTheme(dark: true) }

private var introPreview: some View {
    FeatureIntroSheet(icon: "waveform", title: "Speak the ayah", oneLine: "Recite and the app listens.",
                      steps: ["Tap the microphone", "Recite the ayah", "See what to fix"], startLabel: "Start",
                      secondaryLabel: "Not now", onSecondary: {}, onStart: {})
}
