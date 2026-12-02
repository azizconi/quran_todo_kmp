import ComposeApp
import SwiftUI

// MARK: - Page 1: language

/// Page 1 (onboarding v2): the language. The bismillah on a faint lattice, the name, one line, and equal tiles in two columns: the popular
/// languages first (owner 2026-12-01: no tile bigger than the others, Tajik among the popular), then every other language the app has a
/// translation in (shared `OnboardingLanguages`). A tap applies the language at once (every text crossfades), with a tick, a spring bump
/// and a check that pops in; a language without an interface keeps English and downloads its translation (a spinner on the tile; without
/// network a line says so). The text size is the next page.
struct LanguageStep: View {
    let language: AppLanguage
    let onSelect: (AppLanguage) -> Void
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @State private var busy: String?
    @State private var offline = false

    private static let popular = OnboardingLanguages.shared.popular(deviceTags: Locale.preferredLanguages)
    private static let others = OnboardingLanguages.shared.others(deviceTags: Locale.preferredLanguages)

    /// The tile shown as chosen; reading the English edition keeps the view in step with the translation store.
    private var chosen: String {
        _ = TranslationChoiceModel.shared.edition(for: .en).key
        return OnboardingLanguages.shared.chosenCode(app: language, store: TranslationChoice.shared.store)
    }

    var body: some View {
        let c = copy.onboarding
        let chosen = chosen
        ScrollView {
            VStack(spacing: 0) {
                ZStack {
                    ArabesqueLattice(alpha: 0.09)
                    LinearGradient(stops: [.init(color: qh.colors.bg, location: 0), .init(color: .clear, location: 0.35),
                                           .init(color: .clear, location: 0.65), .init(color: qh.colors.bg, location: 1)],
                                   startPoint: .top, endPoint: .bottom)
                    VStack(spacing: QhSpacing.x2) {
                        CalligraphyText(Calligraphy.bismillah, size: 84, revealDuration: 1.6)
                            .frame(height: 100)
                        Text("Quran Hifz").qhText({ $0.display }).accessibilityAddTraits(.isHeader)
                        Text(c.welcomeSubtitle).qhText({ $0.body }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
                            .contentTransition(.opacity)
                    }
                    .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x3).padding(.bottom, QhSpacing.x4)
                }
                .clipped()

                Text(c.chooseLanguage).qhText({ $0.headline }).multilineTextAlignment(.center)
                    .contentTransition(.opacity)
                    .padding(.horizontal, QhSpacing.screen).padding(.bottom, QhSpacing.x3)

                grid(Self.popular, chosen: chosen)

                if offline {
                    Text(c.languageNeedsInternet).qhText({ $0.callout }, color: { $0.danger }).multilineTextAlignment(.center)
                        .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x3)
                        .transition(.opacity)
                }

                if !Self.others.isEmpty {
                    VStack(alignment: .leading, spacing: QhSpacing.x1) {
                        Text(c.otherLanguages).qhText({ $0.title2 }).accessibilityAddTraits(.isHeader)
                            .contentTransition(.opacity)
                        Text(c.otherLanguagesHint).qhText({ $0.callout }, color: { $0.inkSecondary })
                            .contentTransition(.opacity)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x5).padding(.bottom, QhSpacing.x3)
                    grid(Self.others, chosen: chosen)
                }

                Text(c.chooseLanguageHint).qhText({ $0.callout }, color: { $0.inkTertiary }).multilineTextAlignment(.center)
                    .contentTransition(.opacity)
                    .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x3)
            }
        }
        .scrollIndicators(.hidden)
        .qhAnimation(.easeInOut(duration: QhMotion.medium), value: language)
    }

    private func grid(_ options: [OnboardingLanguages.Option], chosen: String) -> some View {
        VStack(spacing: 10) {
            ForEach(Array(stride(from: 0, to: options.count, by: 2)), id: \.self) { i in
                HStack(spacing: 10) {
                    tile(options[i], chosen: chosen)
                    if i + 1 < options.count {
                        tile(options[i + 1], chosen: chosen)
                    } else {
                        Color.clear.frame(maxWidth: .infinity)
                    }
                }
            }
        }
        .padding(.horizontal, QhSpacing.screen)
    }

    private func tile(_ option: OnboardingLanguages.Option, chosen: String) -> some View {
        LanguageTile(name: option.name, monogram: option.monogram, selected: option.code == chosen, loading: busy == option.code) {
            tap(option)
        }
    }

    private func tap(_ option: OnboardingLanguages.Option) {
        guard busy == nil else { return }
        offline = false
        if option.needsDownload { busy = option.code }
        Task { @MainActor in
            let ok = (try? await OnboardingLanguages.shared.chooseWithPreview(option: option, setInterface: { onSelect($0) }))?.boolValue ?? false
            withAnimation { offline = !ok }
            busy = nil
        }
    }
}

/// One language: a monogram disc and the native name. Selected, the tile tints to `primaryContainer` with a primary outline, the disc turns
/// solid, a check pops in and the tile gives a small spring bump.
struct LanguageTile: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let name: String
    let monogram: String
    let selected: Bool
    var loading: Bool = false
    let action: () -> Void
    @ScaledMetric(relativeTo: .body) private var disc: CGFloat = 36
    @State private var bump: CGFloat = 1

    var body: some View {
        let shape = qh.shapes.lgShape
        let badge = Text(monogram).qhText({ $0.callout.weight("Bold") }, color: { selected ? $0.onPrimary : $0.ink })
            .lineLimit(1).minimumScaleFactor(0.5)
            .frame(width: disc, height: disc)
            .background(selected ? qh.colors.primary : qh.colors.surfaceMuted, in: Circle())
        let label = Text(name).qhText({ $0.body.weight("Medium") }, color: { selected ? $0.onPrimaryContainer : $0.ink })
            .lineLimit(2).minimumScaleFactor(0.85)
        ZStack(alignment: .trailing) {
            HStack(spacing: QhSpacing.x2) { badge; label; Spacer(minLength: selected || loading ? 32 : QhSpacing.x2) }
                .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
                .padding(.vertical, QhSpacing.x2).padding(.leading, QhSpacing.x3)
            if loading {
                ProgressView().controlSize(.small).tint(qh.colors.primary).padding(.trailing, QhSpacing.x3)
            } else if selected {
                Image(systemName: "checkmark").font(.system(size: 11, weight: .bold)).foregroundStyle(qh.colors.onPrimary)
                    .frame(width: 24, height: 24).background(qh.colors.primary, in: Circle())
                    .padding(.trailing, QhSpacing.x3)
                    .transition(.scale(scale: 0.2).combined(with: .opacity))
            }
        }
        .background(selected ? qh.colors.primaryContainer : qh.colors.surface, in: shape)
        .overlay { shape.strokeBorder(selected ? qh.colors.primary : qh.colors.hairline, lineWidth: selected ? 2 : 1) }
        .scaleEffect(bump)
        .pressable(haptic: .segment, scale: 0.96, shape: shape, highlight: false, action: action)
        .qhAnimation(QhMotion.bouncy, value: selected)
        .onChange(of: selected) { _, now in
            guard now, !reduced else { return }
            bump = 0.95
            withAnimation(QhMotion.bouncy) { bump = 1 }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(name)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }
}
