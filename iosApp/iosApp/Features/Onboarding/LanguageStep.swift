import ComposeApp
import SwiftUI

// MARK: - Page 1: language

/// Page 1 (onboarding v2): the language. The bismillah on a faint lattice, the name, one line, and equal tiles in two columns: the popular
/// languages first (owner 2026-12-01: no tile bigger than the others, Tajik among the popular), then every other language the app has a
/// translation in (shared `OnboardingLanguages`). A tap applies the language at once (every text crossfades), with a tick, a spring bump
/// and a check that pops in; a language without an interface keeps English and downloads its translation (a spinner on the tile; without
/// network a line says so). The text size is the next page.
struct LanguageStep: View {
    @Environment(\.showcase) private var sc
    let language: AppLanguage
    let onSelect: (AppLanguage) -> Void
    @Environment(Copy.self) private var copy
    @Environment(\.onboardingBottomInset) private var inset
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
                VStack(spacing: QhSpacing.x2) {
                    CalligraphyText(Calligraphy.bismillah, size: 84, color: sc.solid, revealDuration: 1.6)
                        .frame(height: 100)
                        .accessibilityHidden(true)
                    ShowcaseWords(title: "Quran Hifz", line: c.welcomeSubtitle)
                        .contentTransition(.opacity)
                }
                .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x3).padding(.bottom, QhSpacing.x5)

                Text(c.chooseLanguage).font(.custom("Manrope-ExtraBold", size: 20, relativeTo: .title3)).foregroundStyle(sc.fg)
                    .multilineTextAlignment(.center)
                    .contentTransition(.opacity)
                    .padding(.horizontal, QhSpacing.screen).padding(.bottom, QhSpacing.x3)

                grid(Self.popular, chosen: chosen)

                if offline {
                    Text(c.languageNeedsInternet).font(.custom("Manrope-Bold", size: 14, relativeTo: .callout)).foregroundStyle(sc.fg)
                        .multilineTextAlignment(.center)
                        .padding(.horizontal, QhSpacing.x3).padding(.vertical, QhSpacing.x2)
                        .background(.black.opacity(0.22), in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                        .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x3)
                        .transition(.opacity)
                }

                if !Self.others.isEmpty {
                    VStack(alignment: .leading, spacing: QhSpacing.x1) {
                        Text(c.otherLanguages).font(.custom("Manrope-ExtraBold", size: 20, relativeTo: .title3)).foregroundStyle(sc.fg)
                            .accessibilityAddTraits(.isHeader)
                            .contentTransition(.opacity)
                        Text(c.otherLanguagesHint).font(.custom("Manrope-Medium", size: 14, relativeTo: .callout)).foregroundStyle(sc.fg.opacity(0.8))
                            .contentTransition(.opacity)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x5).padding(.bottom, QhSpacing.x3)
                    grid(Self.others, chosen: chosen)
                }

                Text(c.chooseLanguageHint).font(.custom("Manrope-Medium", size: 13, relativeTo: .footnote)).foregroundStyle(sc.fg.opacity(0.65))
                    .multilineTextAlignment(.center)
                    .contentTransition(.opacity)
                    .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x3)
            }
        }
        .qhListColumn()
        .scrollIndicators(.hidden)
        .contentMargins(.bottom, inset, for: .scrollContent)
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

/// One language: a monogram disc and the native name on a glass card. Selected, the card turns solid, its words and check
/// take the page colour, a check pops in and the tile gives a small spring bump.
struct LanguageTile: View {
    @Environment(\.showcase) private var sc
    @Environment(\.onboardingTint) private var tint
    @Environment(\.qhReduceMotion) private var reduced
    let name: String
    let monogram: String
    let selected: Bool
    var loading: Bool = false
    let action: () -> Void
    @ScaledMetric(relativeTo: .body) private var disc: CGFloat = 36
    @State private var bump: CGFloat = 1

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 18, style: .continuous)
        let badge = Text(monogram).font(.custom("Manrope-ExtraBold", size: 14, relativeTo: .callout))
            .foregroundStyle(selected ? sc.solid : sc.fg)
            .lineLimit(1).minimumScaleFactor(0.5)
            .frame(width: disc, height: disc)
            .background(selected ? tint : sc.glass(0.22), in: Circle())
        let label = Text(name).font(.custom("Manrope-Bold", size: 16, relativeTo: .body)).foregroundStyle(selected ? tint : sc.fg)
            .lineLimit(2).minimumScaleFactor(0.85)
        ZStack(alignment: .trailing) {
            HStack(spacing: QhSpacing.x2) { badge; label; Spacer(minLength: selected || loading ? 32 : QhSpacing.x2) }
                .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
                .padding(.vertical, QhSpacing.x2).padding(.leading, QhSpacing.x3)
            if loading {
                ProgressView().controlSize(.small).tint(selected ? tint : sc.fg).padding(.trailing, QhSpacing.x3)
            } else if selected {
                Image(systemName: "checkmark").font(.system(size: 11, weight: .bold)).foregroundStyle(sc.solid)
                    .frame(width: 24, height: 24).background(tint, in: Circle())
                    .padding(.trailing, QhSpacing.x3)
                    .transition(.scale(scale: 0.2).combined(with: .opacity))
            }
        }
        .onboardingCard(selected: selected, radius: 18)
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
