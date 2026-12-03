import ComposeApp
import SwiftUI

/// The Kotlin `BannerViewModel`: the one banner of Today (PROMO_BANNERS_PLAN).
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

/// The banner of a feature, an offer or news under the season card: an icon of the app, the title, one line, one button, the cross.
/// The text comes from `banners.json`; the icon is always one of ours (`art`), never an image from the network.
struct BannerCard: View {
    /// Owned by the screen, which binds the language and Hifz+ ([BannerModel.bind]) on a view that is always there: an empty card
    /// has no view to run a task on.
    let model: BannerModel
    /// Opens the banner's link: `quranhifz://…` through the router, `https://` in the browser.
    let onOpen: (URL) -> Void
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        if let choice = model.ui.value.choice {
            Group {
                if choice.hasPhoto {
                    BannerPhotoCard(choice: choice, showText: true, onOpen: open, onDismiss: { Track.tap("banner_dismiss"); model.vm.dismiss() })
                } else {
                    card(choice)
                }
            }
            .task(id: choice.banner.id) { model.vm.shown() }
        }
    }

    private func card(_ choice: BannerChoice) -> some View {
        QhCard {
            HStack(alignment: .top, spacing: QhSpacing.x3) {
                Image(systemName: Self.symbol(choice.banner.art))
                    .qhIcon(20, weight: .semibold, relativeTo: .title3)
                    .foregroundStyle(qh.colors.primary)
                    .frame(width: 40, height: 40)
                    .background(qh.colors.primary.opacity(0.12), in: Circle())
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: QhSpacing.x1) {
                    Text(choice.text.title).qhText({ $0.title2 }).fixedSize(horizontal: false, vertical: true)
                    if !choice.text.body.isEmpty {
                        Text(choice.text.body).qhText({ $0.callout }, color: { $0.inkSecondary }).fixedSize(horizontal: false, vertical: true)
                    }
                    QhButton(choice.text.button, variant: .tonal, size: .m, haptic: .tick) { Track.tap("banner_open"); open() }
                        .padding(.top, QhSpacing.x2)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Button { Track.tap("banner_dismiss"); model.vm.dismiss() } label: {
                    Image(systemName: "xmark").font(.system(size: 14, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary)
                        .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(BannerCopy.shared.hide(language: copy.language))
                .padding(.top, -QhSpacing.x2)
                .padding(.trailing, -QhSpacing.x2)
            }
        }
        .accessibilityElement(children: .contain)
    }

    private func open() {
        guard let choice = model.vm.tapped(), let url = URL(string: choice.link) else { return }
        onOpen(url)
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

/// The banner as one thin row over the surah list, while the Today tab is hidden: the icon, the title, a chevron, the cross. The whole
/// row is the button. The same banner, rules and memory as `BannerCard`.
struct BannerStrip: View {
    let model: BannerModel
    let onOpen: (URL) -> Void
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        if let choice = model.ui.value.choice {
            Group {
                if choice.hasPhoto {
                    // A photo banner keeps its photo here too, without the words under it.
                    BannerPhotoCard(choice: choice, showText: false, onOpen: { Track.tap("quran_banner_open"); open() },
                                    onDismiss: { Track.tap("quran_banner_dismiss"); model.vm.dismiss() })
                } else {
                    row(choice)
                }
            }
            .task(id: choice.banner.id) { model.vm.shown() }
        }
    }

    private func row(_ choice: BannerChoice) -> some View {
            QhCard {
                HStack(spacing: QhSpacing.x2) {
                    Button { Track.tap("quran_banner_open"); open() } label: {
                        HStack(spacing: QhSpacing.x3) {
                            Image(systemName: BannerCard.symbol(choice.banner.art))
                                .qhIcon(16, weight: .semibold, relativeTo: .callout)
                                .foregroundStyle(qh.colors.primary)
                                .frame(width: 32, height: 32)
                                .background(qh.colors.primary.opacity(0.12), in: Circle())
                                .accessibilityHidden(true)
                            Text(choice.text.title).qhText({ $0.callout }).fontWeight(.semibold)
                                .lineLimit(2).multilineTextAlignment(.leading)
                            Spacer(minLength: 0)
                            Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold, relativeTo: .footnote)
                                .foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
                        }
                        .frame(minHeight: QhSpacing.minTouch)
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel("\(choice.text.title). \(choice.text.button)")
                    Button { Track.tap("quran_banner_dismiss"); model.vm.dismiss() } label: {
                        Image(systemName: "xmark").font(.system(size: 14, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary)
                            .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(BannerCopy.shared.hide(language: copy.language))
                }
            }
    }

    private func open() {
        guard let choice = model.vm.tapped(), let url = URL(string: choice.link) else { return }
        onOpen(url)
    }
}

/// A photo banner: the photo (its own width / height, so nothing jumps), the cross on it, and under it the title, a line and the button
/// when the file has them. The photo itself opens the link too. The photo is a file on the device (downloaded before the banner shows).
struct BannerPhotoCard: View {
    let choice: BannerChoice
    let showText: Bool
    let onOpen: () -> Void
    let onDismiss: () -> Void
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        let text = choice.text
        let words = showText && !text.title.isEmpty
        VStack(alignment: .leading, spacing: 0) {
            Button(action: onOpen) {
                Color.clear
                    .aspectRatio(CGFloat(max(choice.banner.imageRatio, 0.5)), contentMode: .fit)
                    .overlay {
                        if let path = choice.imagePath, let image = BannerPhotos.image(path) {
                            Image(uiImage: image).resizable().scaledToFill()
                        } else {
                            qh.colors.surface
                        }
                    }
                    .clipped()
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(choice.label)
            .accessibilityAddTraits(.isButton)
            if words {
                VStack(alignment: .leading, spacing: QhSpacing.x1) {
                    Text(text.title).qhText({ $0.title2 }).fixedSize(horizontal: false, vertical: true)
                    if !text.body.isEmpty {
                        Text(text.body).qhText({ $0.callout }, color: { $0.inkSecondary }).fixedSize(horizontal: false, vertical: true)
                    }
                    if !text.button.isEmpty {
                        QhButton(text.button, variant: .tonal, size: .m, haptic: .tick) { Track.tap("banner_open"); onOpen() }
                            .padding(.top, QhSpacing.x2)
                    }
                }
                .padding(QhSpacing.card)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .background(qh.colors.surface)
        .clipShape(MockCard.shape)
        .overlay(alignment: .topTrailing) {
            Button(action: onDismiss) {
                Image(systemName: "xmark").font(.system(size: 13, weight: .bold)).foregroundStyle(.white)
                    .frame(width: 30, height: 30)
                    .background(.black.opacity(0.45), in: Circle())
                    .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(BannerCopy.shared.hide(language: copy.language))
            .padding(QhSpacing.x1)
        }
        .accessibilityElement(children: .contain)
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
