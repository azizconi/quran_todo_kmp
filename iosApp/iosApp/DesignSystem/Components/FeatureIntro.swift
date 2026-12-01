import ComposeApp
import SwiftUI

/// A one-time "how it works" sheet for a feature (UX26): an SF Symbol in a tinted circle, a title, one line, up to three numbered steps,
/// a prominent start button and an optional text button. Generic: it takes strings and closures only.
struct FeatureIntroSheet: View {
    @Environment(\.qh) private var qh
    let icon: String
    let title: String
    let oneLine: String
    let steps: [String]
    let startLabel: String
    /// One quiet line under the steps (the lesson: the app does not replace a teacher).
    var note: String?
    var secondaryLabel: String?
    var onSecondary: (() -> Void)?
    let onStart: () -> Void

    init(icon: String, title: String, oneLine: String, steps: [String], startLabel: String, note: String? = nil, secondaryLabel: String? = nil,
         onSecondary: (() -> Void)? = nil, onStart: @escaping () -> Void) {
        self.icon = icon
        self.title = title
        self.oneLine = oneLine
        self.steps = steps
        self.startLabel = startLabel
        self.note = note
        self.secondaryLabel = secondaryLabel
        self.onSecondary = onSecondary
        self.onStart = onStart
    }

    var body: some View {
        ScrollView {
            VStack(spacing: QhSpacing.x5) {
                Image(systemName: icon)
                    .qhIcon(30, weight: .semibold, relativeTo: .title)
                    .foregroundStyle(qh.colors.primary)
                    .frame(width: 72, height: 72)
                    .background(qh.colors.primaryContainer, in: Circle())
                    .accessibilityHidden(true)
                VStack(spacing: QhSpacing.x2) {
                    Text(title).qhText({ $0.title1 }).multilineTextAlignment(.center).accessibilityAddTraits(.isHeader)
                    Text(oneLine).qhText({ $0.body }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
                }
                VStack(alignment: .leading, spacing: QhSpacing.x4) {
                    ForEach(Array(steps.prefix(3).enumerated()), id: \.offset) { index, step in
                        HStack(alignment: .firstTextBaseline, spacing: QhSpacing.x3) {
                            Text("\(index + 1)")
                                .qhText({ $0.label }, color: { $0.onPrimary })
                                .frame(width: 28, height: 28)
                                .background(qh.colors.primary, in: Circle())
                                .accessibilityHidden(true)
                            Text(step).qhText({ $0.body }).frame(maxWidth: .infinity, alignment: .leading)
                        }
                        .accessibilityElement(children: .combine)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                if let note {
                    Text(note).qhText({ $0.callout }, color: { $0.inkSecondary }).frame(maxWidth: .infinity, alignment: .leading)
                }
                VStack(spacing: QhSpacing.x2) {
                    QhButton(startLabel, fullWidth: true, action: onStart)
                    if let secondaryLabel, let onSecondary {
                        QhButton(secondaryLabel, variant: .text, size: .m, fullWidth: true, action: onSecondary)
                    }
                }
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.vertical, QhSpacing.x6)
        }
        .presentationDetents([.medium, .large])
        .trackDismiss()
        .presentationDragIndicator(.visible)
    }
}

/// Where the "intro seen" flags live. `UserDefaults` by default; the app wires `UiPrefs.isFeatureIntroSeen` / `markFeatureIntroSeen`
/// by passing its own closures.
struct QhFeatureIntroStore {
    var isSeen: (String) -> Bool
    var markSeen: (String) -> Void

    static let userDefaults = QhFeatureIntroStore(
        isSeen: { UserDefaults.standard.bool(forKey: "qh_feature_intro_seen_\($0)") },
        markSeen: { UserDefaults.standard.set(true, forKey: "qh_feature_intro_seen_\($0)") }
    )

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
            .sheet(isPresented: $shown, onDismiss: { store.markSeen(id) }, content: sheet)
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
        sheet(isPresented: isPresented, content: content)
    }
}

#Preview("FeatureIntro light") { introPreview.qhPreviewTheme() }
#Preview("FeatureIntro dark") { introPreview.qhPreviewTheme(dark: true) }

private var introPreview: some View {
    FeatureIntroSheet(icon: "waveform", title: "Speak the ayah", oneLine: "Recite and the app listens.",
                      steps: ["Tap the microphone", "Recite the ayah", "See what to fix"], startLabel: "Start",
                      secondaryLabel: "Not now", onSecondary: {}, onStart: {})
}
