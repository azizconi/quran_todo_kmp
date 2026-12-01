import ComposeApp
import SwiftUI

// MARK: - Page 1: language

/// Page 1 (onboarding v2): only the language of the app. The bismillah on a faint lattice, the name, one line, and five big tiles: the
/// phone's language as a wide tile on top, the other four in a 2x2 grid. A tap applies the language at once (every text crossfades), with
/// a selection tick, a spring bump and a check that pops in. When the phone speaks another language the catalog has an edition in, the
/// translation card slides up under the tiles. The text size is the next page.
struct LanguageStep: View {
    let language: AppLanguage
    let onSelect: (AppLanguage) -> Void
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    /// The phone's language first, then Русский and Тоҷикӣ, then the rest.
    private static var order: [AppLanguage] {
        var result: [AppLanguage] = []
        let code = Locale.preferredLanguages.first.flatMap { Locale(identifier: $0).language.languageCode?.identifier }
        var device: AppLanguage?
        switch code {
        case "ru": device = .ru
        case "tg": device = .tg
        case "uz": device = .uz
        case "tr": device = .tr
        case "en": device = .en
        default: device = nil
        }
        for option in [device, .ru, .tg, .en, .uz, .tr] {
            if let option, !result.contains(option) { result.append(option) }
        }
        return result
    }

    var body: some View {
        let c = copy.onboarding
        let order = Self.order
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

                VStack(spacing: 10) {
                    if let first = order.first {
                        LanguageTile(language: first, selected: first == language, wide: true) { onSelect(first) }
                    }
                    let rest = Array(order.dropFirst())
                    ForEach(Array(stride(from: 0, to: rest.count, by: 2)), id: \.self) { i in
                        HStack(spacing: 10) {
                            LanguageTile(language: rest[i], selected: rest[i] == language, wide: false) { onSelect(rest[i]) }
                            if i + 1 < rest.count {
                                LanguageTile(language: rest[i + 1], selected: rest[i + 1] == language, wide: false) { onSelect(rest[i + 1]) }
                            } else {
                                Color.clear.frame(maxWidth: .infinity)
                            }
                        }
                    }
                }
                .padding(.horizontal, QhSpacing.screen)

                TranslationOfferRow(language: language)
                    .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x3)

                Text(c.chooseLanguageHint).qhText({ $0.callout }, color: { $0.inkTertiary }).multilineTextAlignment(.center)
                    .contentTransition(.opacity)
                    .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x3)
            }
        }
        .scrollIndicators(.hidden)
        .qhAnimation(.easeInOut(duration: QhMotion.medium), value: language)
    }
}

/// One language: a monogram disc and the native name. Selected, the tile tints to `primaryContainer` with a primary outline, the disc turns
/// solid, a check pops in and the tile gives a small spring bump.
struct LanguageTile: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let language: AppLanguage
    let selected: Bool
    let wide: Bool
    let action: () -> Void
    @ScaledMetric(relativeTo: .title2) private var disc: CGFloat = 42
    @State private var bump: CGFloat = 1

    private var nativeName: String {
        switch language {
        case .ru: return "Русский"
        case .en: return "English"
        case .tg: return "Тоҷикӣ"
        case .uz: return "O‘zbek"
        case .tr: return "Türkçe"
        }
    }
    private var monogram: String {
        switch language {
        case .ru: return "Ру"
        case .en: return "En"
        case .tg: return "Тҷ"
        case .uz: return "Uz"
        case .tr: return "Tr"
        }
    }

    var body: some View {
        let shape = qh.shapes.lgShape
        let size = wide ? disc + 6 : disc
        let badge = Text(monogram).qhText({ $0.title2.weight("Bold") }, color: { selected ? $0.onPrimary : $0.ink })
            .lineLimit(1).minimumScaleFactor(0.5)
            .frame(width: size, height: size)
            .background(selected ? qh.colors.primary : qh.colors.surfaceMuted, in: Circle())
        let name = Text(nativeName).qhText({ $0.title2 }, color: { selected ? $0.onPrimaryContainer : $0.ink }).qhSingleLine()
        ZStack(alignment: wide ? .trailing : .topTrailing) {
            Group {
                if wide {
                    HStack(spacing: QhSpacing.x3) { badge; name; Spacer(minLength: 36) }
                        .frame(maxWidth: .infinity, minHeight: 52, alignment: .leading)
                } else {
                    VStack(alignment: .leading, spacing: QhSpacing.x3) { badge; name }
                        .frame(maxWidth: .infinity, minHeight: 72, alignment: .bottomLeading)
                }
            }
            .padding(QhSpacing.x4)
            if selected {
                Image(systemName: "checkmark").font(.system(size: 13, weight: .bold)).foregroundStyle(qh.colors.onPrimary)
                    .frame(width: 28, height: 28).background(qh.colors.primary, in: Circle())
                    .padding(QhSpacing.x3)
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
        .accessibilityLabel(nativeName)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }
}
