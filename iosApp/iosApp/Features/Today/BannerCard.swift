import ComposeApp
import SwiftUI

/// The Kotlin `BannerViewModel`: the banners of the carousel (PROMO_BANNERS_PLAN).
@MainActor
@Observable
final class BannerModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.banner() }
    let ui: FlowState<BannerUi>
    var vm: BannerViewModel { holder.vm }

    init() { ui = FlowState(holder.vm.ui) }

    /// The interface language and the Hifz+ state; the key changes when either does.
    func bind(_ language: AppLanguage) {
        vm.bind(language: BannerCopy.shared.code(language: language), hasPlus: HifzPlusStore.shared.isPlus)
    }

    static func bindKey(_ language: AppLanguage) -> String { "\(language.name)-\(HifzPlusStore.shared.isPlus)" }
}

/// The carousel of banners (PROMO_BANNERS_PLAN, owner 2026-12-03): at the very top of Today and of the Quran tab. Every page has the
/// same 2:1 frame: a photo banner fills it, a banner without a photo is drawn as a card in it (an icon of the app, never an image from
/// the network). A tap opens the link and the banner stays; there is no cross (owner 2026-12-03). More than one banner: dots under it
/// and a turn to the next page while nobody touches it.
struct BannerCarousel: View {
    /// Owned by the screen, which binds the language and Hifz+ ([BannerModel.bind]) on a view that is always there.
    let model: BannerModel
    /// `today` or `quran`: the screen, in the tap analytics.
    let place: String
    /// Opens the banner's link: `quranhifz://…` through the router, `https://` in the browser.
    let onOpen: (URL) -> Void
    /// A fixed height (Today, TODAY_V2_PLAN §7) instead of the 2:1 frame; a banner without a photo is then drawn as one row.
    var height: CGFloat? = nil
    @State private var page: String?
    /// A banner whose feature intro is open: its link opens when the intro closes with «Начать».
    @State private var intro: BannerIntro?
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduceMotion

    var body: some View {
        let banners = Array(model.ui.value.banners)
        if !banners.isEmpty {
            let ids = banners.map(\.banner.id)
            let current = page.flatMap { ids.contains($0) ? $0 : nil } ?? ids[0]
            VStack(spacing: QhSpacing.x2) {
                TabView(selection: Binding(get: { current }, set: { page = $0 })) {
                    ForEach(banners, id: \.banner.id) { choice in
                        BannerPage(choice: choice, compact: height != nil, onOpen: { open(choice) })
                            .tag(choice.banner.id)
                    }
                }
                .tabViewStyle(.page(indexDisplayMode: .never))
                .modifier(BannerFrame(height: height))
                if banners.count > 1 {
                    HStack(spacing: 6) {
                        ForEach(ids, id: \.self) { id in
                            Capsule()
                                .fill(id == current ? qh.colors.primary : qh.colors.inkTertiary.opacity(0.35))
                                .frame(width: id == current ? 16 : 6, height: 6)
                        }
                    }
                    .animation(QhMotion.snappy, value: current)
                    .accessibilityHidden(true)
                }
            }
            // The page on screen counts as shown (once a day per banner).
            .task(id: current) { model.vm.shown(id: current) }
            // The next page after a pause; any turn (a swipe too) starts the pause again.
            .task(id: "\(current)-\(ids.count)-\(reduceMotion)") {
                guard ids.count > 1, !reduceMotion else { return }
                try? await Task.sleep(for: .seconds(3.5))
                guard !Task.isCancelled, let index = ids.firstIndex(of: current) else { return }
                withAnimation(QhMotion.snappy) { page = ids[(index + 1) % ids.count] }
            }
            .fullScreenCover(isPresented: Binding(get: { tour != nil }, set: { if !$0 { tour = nil } }), onDismiss: {
                // «Получить Hifz+» in the showcase: now the paywall.
                if tourBuy, let url = startedTour { tourBuy = false; startedTour = nil; onOpen(url) }
            }) {
                HifzPlusTour { tourBuy = true; startedTour = tour; tour = nil }
            }
            .fullScreenCover(item: $intro, onDismiss: {
                // «Начать» closed the intro: now the feature itself.
                if let url = startedIntro { startedIntro = nil; onOpen(url) }
            }) { item in
                let words = copy.featureWords
                FeatureIntroSheet(
                    icon: "lightbulb", title: words.title(id: item.id), oneLine: words.oneLine(id: item.id), steps: words.steps(id: item.id),
                    startLabel: words.start, note: words.note(id: item.id), hero: item.photo,
                    demo: FeatureDemo.Companion.shared.of(id: item.id)
                ) {
                    Track.tap("\(place)_banner_intro_start")
                    QhFeatureIntroStore.prefs.markSeen(item.id.key)
                    startedIntro = item.url
                    intro = nil
                }
            }
        }
    }

    @State private var startedIntro: URL?
    /// The Hifz+ showcase a paywall banner opens first; its «Получить Hifz+» opens the paywall when it has closed.
    @State private var tour: URL?
    @State private var tourBuy = false
    @State private var startedTour: URL?

    /// A tap: the feature intro first when the banner has one this person has not seen ([BannerChoice.intro]), then the link.
    private func open(_ choice: BannerChoice) {
        Track.tap("\(place)_banner_open")
        guard let tapped = model.vm.tapped(id: choice.banner.id), let url = URL(string: tapped.link) else { return }
        if tapped.target?.kind == .paywall, HifzPlusStore.shared.isAvailable, !HifzPlusStore.shared.isPlus {
            tour = url
        } else if let id = tapped.intro, !QhFeatureIntroStore.prefs.isSeen(id.key) {
            intro = BannerIntro(id: id, url: url, photo: tapped.imagePath.flatMap { BannerPhotos.image($0) })
        } else {
            onOpen(url)
        }
    }

    /// The icon of a banner's `art`; an unknown key gets the lamp. No star shapes (owner rule).
    static func symbol(_ art: String?) -> String {
        switch art {
        case "memory_mode": return "mic"
        case "tarawih", "ramadan": return "moon"
        case "wallpaper": return "photo"
        case "khatm": return "book"
        case "drill", "quiz": return "graduationcap"
        case "tafsir": return "text.book.closed"
        case "listen": return "headphones"
        case "hifz_plus": return "plus.circle"
        case "news": return "info.circle"
        default: return "lightbulb"
        }
    }
}

/// The feature intro a banner opens before its feature.
struct BannerIntro: Identifiable {
    let id: FeatureId
    let url: URL
    let photo: UIImage?
}

/// One page of the carousel: the photo (or the card of a banner without a photo) in the 2:1 frame. The whole page is the button.
private struct BannerFrame: ViewModifier {
    let height: CGFloat?
    func body(content: Content) -> some View {
        if let height { content.frame(height: height) } else { content.aspectRatio(2, contentMode: .fit) }
    }
}

private struct BannerPage: View {
    let choice: BannerChoice
    var compact = false
    let onOpen: () -> Void
    @Environment(\.qh) private var qh

    var body: some View {
        let photo = choice.imagePath.flatMap { BannerPhotos.image($0) }
        Button(action: onOpen) {
            Color.clear
                .overlay {
                    if let photo {
                        Image(uiImage: photo).resizable().scaledToFill()
                    } else {
                        card
                    }
                }
                .clipped()
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(photo != nil ? choice.label : [choice.text.title, choice.text.body, choice.text.button].filter { !$0.isEmpty }.joined(separator: ". "))
        .accessibilityAddTraits(.isButton)
        .background(qh.colors.surface)
        .clipShape(MockCard.shape)
    }

    /// A banner without a photo: the icon on top, the title, a line and the button words at the bottom.
    @ViewBuilder private var card: some View {
        if compact { compactCard } else { fullCard }
    }

    /// The low frame of Today: the icon at the left, the title, the line and the button words at the right.
    private var compactCard: some View {
        HStack(alignment: .center, spacing: QhSpacing.x3) {
            Image(systemName: BannerCarousel.symbol(choice.banner.art))
                .qhIcon(20, weight: .semibold, relativeTo: .title3)
                .foregroundStyle(qh.colors.primary)
                .frame(width: 44, height: 44)
                .background(qh.colors.primary.opacity(0.12), in: Circle())
            VStack(alignment: .leading, spacing: 2) {
                Text(choice.text.title).qhText({ $0.title2 }).lineLimit(2)
                if !choice.text.body.isEmpty {
                    Text(choice.text.body).qhText({ $0.callout }, color: { $0.inkSecondary }).lineLimit(2)
                }
                if !choice.text.button.isEmpty {
                    HStack(spacing: 2) {
                        Text(choice.text.button).qhText({ $0.callout }, color: { $0.primary }).fontWeight(.semibold)
                        Image(systemName: "chevron.forward").qhIcon(12, weight: .semibold, relativeTo: .footnote).foregroundStyle(qh.colors.primary)
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .frame(maxHeight: .infinity)
        .padding(.horizontal, QhSpacing.card)
    }

    private var fullCard: some View {
        VStack(alignment: .leading, spacing: QhSpacing.x1) {
            Image(systemName: BannerCarousel.symbol(choice.banner.art))
                .qhIcon(20, weight: .semibold, relativeTo: .title3)
                .foregroundStyle(qh.colors.primary)
                .frame(width: 40, height: 40)
                .background(qh.colors.primary.opacity(0.12), in: Circle())
            Spacer(minLength: 0)
            Text(choice.text.title).qhText({ $0.title2 }).lineLimit(2)
            if !choice.text.body.isEmpty {
                Text(choice.text.body).qhText({ $0.callout }, color: { $0.inkSecondary }).lineLimit(2)
            }
            if !choice.text.button.isEmpty {
                HStack(spacing: 2) {
                    Text(choice.text.button).qhText({ $0.callout }, color: { $0.primary }).fontWeight(.semibold)
                    Image(systemName: "chevron.forward").qhIcon(12, weight: .semibold, relativeTo: .footnote).foregroundStyle(qh.colors.primary)
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
        .padding(QhSpacing.card)
    }
}

/// The decoded photos of the banners, by file path (one or two photos: a tiny cache, never cleared while the app runs).
@MainActor
enum BannerPhotos {
    private static var cache: [String: UIImage] = [:]

    static func image(_ path: String) -> UIImage? {
        if let hit = cache[path] { return hit }
        guard let image = UIImage(contentsOfFile: path) else { return nil }
        cache[path] = image
        return image
    }
}
