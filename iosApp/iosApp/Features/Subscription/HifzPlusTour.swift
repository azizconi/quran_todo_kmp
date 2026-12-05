import ComposeApp
import AVFoundation
import SwiftUI

// MARK: - The Hifz+ showcase (owner 2026-12-03: "not a template: show the best of the app")
//
// What the Hifz+ banner opens before the paywall: full-screen stories in the manner of Telegram Premium's showcase (owner 2026-12-03,
// with its video as the reference): a soft gradient per page, a centred title on top, and a big iPhone with the real app on it standing
// up from under the words past the bottom edge, the place that matters lifted out of it as a card. Russian: each feature page is one
// rendered recording (tg.py); other languages: the drawn `Pen` demos in the same iPhone. The pages turn by themselves like stories; a tap on the
// right goes on, on the left back, a long press holds. The white «Получить Hifz+» stays on every page and opens the paywall at once.
// Promises follow IOS_PRO_PLAN §6.6: listens and marks skipped / changed words; never vowels, tajweed or "like a teacher".

/// The navy and gold of the Hifz+ banner, as theme tokens, so the demo scenes draw in it without knowing.
enum PlusLapis {
    static let deep = Color(argb: 0xFF050D20)
    static let base = Color(argb: 0xFF0B1B3B)
    static let lift = Color(argb: 0xFF1B3466)
    static let gold = Color(argb: 0xFFDDB76A)
    static let goldLight = Color(argb: 0xFFF2D9A0)
    static let ivory = Color(argb: 0xFFFAF7F1)
    /// The near-black of the stories.
    static let ink = Color(argb: 0xFF07080C)
    static let navyInk = Color(argb: 0xFF1A2A6C)

    static let goldFill = LinearGradient(colors: [goldLight, gold, Color(argb: 0xFFB48A3E)], startPoint: .topLeading, endPoint: .bottomTrailing)

    static let theme: QhTheme = {
        var c = QhColors.resolve(dark: true, palette: .forest)
        c.bg = base
        c.bgGrouped = base
        c.surface = Color(argb: 0xFF13264D)
        c.surfaceMuted = Color(argb: 0xFF1A3060)
        c.surfaceStrong = Color(argb: 0xFF223A70)
        c.hairline = Color(argb: 0xFF2A4478)
        c.ink = ivory
        c.inkSecondary = Color(argb: 0xBFFAF7F1)
        c.inkTertiary = Color(argb: 0x80FAF7F1)
        c.primary = gold
        c.onPrimary = base
        c.primaryContainer = Color(argb: 0xFF2C4680)
        c.onPrimaryContainer = goldLight
        c.gold = gold
        c.goldContainer = Color(argb: 0x38DDB76A)
        c.isDark = true
        return QhTheme(colors: c, palette: .forest)
    }()
}

struct HifzPlusTour: View {
    /// «Получить Hifz+»: the tour closes and the paywall opens.
    let onGetPlus: () -> Void

    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    @Environment(\.qhReduceMotion) private var reduced
    @State private var page = 0
    /// How far the current page is (0...1): the filled part of its segment.
    @State private var progress: Double = 0
    @State private var held = false

    private static let pageSeconds: Double = 5.5

    /// Pages 1–4 as real recordings of the app (Russian interface, so for Russian only; other languages keep the drawn scenes).
    /// Not tied to «reduce motion»: a short silent recording the person opened is the content of the page, not decoration
    /// (with reduce motion on the old frozen drawing made it look as if the video never started).
    private var clips: Bool { copy.language == .ru }

    private func clip(_ page: Int) -> PlusTourClip? { clips ? PlusTourClip.of(page) : nil }

    /// A page with a recording stays as long as the recording: it is the point of the page.
    private func seconds(_ page: Int) -> Double {
        guard let clip = clip(page) else { return Self.pageSeconds }
        return clip.seconds + 0.4
    }

    var body: some View {
        let t = PlusTourCopy.of(copy.language)
        let count = t.pages.count
        ZStack {
            backdrop(count: count)
            VStack(spacing: 0) {
                topBar(count: count, close: t.close)
                    .padding(.horizontal, QhSpacing.x4)
                    .padding(.top, QhSpacing.x2)
                ZStack {
                    pageView(t, index: page)
                        .id(page)
                        .transition(.asymmetric(insertion: .opacity.combined(with: .offset(y: 24)), removal: .opacity))
                    tapZones(count: count)
                }
                .frame(maxHeight: .infinity)
            }
            .overlay(alignment: .bottom) { actions(t, count: count) }
        }
        .environment(\.qh, PlusLapis.theme)
        .preferredColorScheme(.dark)
        .trackCover(AnalyticsScreens.shared.PLUS_TOUR)
        // The clock of the page: it fills the segment and turns the page; holding or the last page stop it.
        .task(id: "\(page)-\(held)") {
            guard !held, page < count - 1 else { return }
            let step = 0.05
            while !Task.isCancelled {
                try? await Task.sleep(for: .seconds(step))
                guard !Task.isCancelled else { return }
                progress += step / seconds(page)
                if progress >= 1 { go(to: page + 1, count: count); return }
            }
        }
    }

    // MARK: Parts

    private func topBar(count: Int, close: String) -> some View {
        HStack(spacing: QhSpacing.x3) {
            HStack(spacing: 4) {
                ForEach(0..<count, id: \.self) { i in
                    GeometryReader { geo in
                        let fill: Double = i < page ? 1 : (i == page ? (page == count - 1 ? 1 : progress) : 0)
                        ZStack(alignment: .leading) {
                            Capsule().fill(.white.opacity(0.3))
                            Capsule().fill(.white).frame(width: geo.size.width * fill)
                        }
                    }
                    .frame(height: 3)
                }
            }
            .accessibilityHidden(true)
            Button { Track.tap("plus_tour_close"); dismiss() } label: {
                Image(systemName: "xmark")
                    .font(.system(size: 13, weight: .bold))
                    .foregroundStyle(.white)
                    .frame(width: 32, height: 32)
                    .background(.white.opacity(0.18), in: Circle())
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .accessibilityLabel(close)
        }
    }

    /// Behind everything: the page's gradient; on a page with a recording, the recording itself (it is the whole screen: the
    /// gradient, the iPhone and the cards lifted out of it, made by docs/redesign/banners/tour_videos/tg.py). Without a recording
    /// (other languages) the drawn demo plays in the same big iPhone, at the same place.
    private func backdrop(count: Int) -> some View {
        ZStack {
            PlusPageColor.gradient(page, count: count)
                .animation(reduced ? nil : .easeInOut(duration: 0.45), value: page)
            if let clip = clip(page) {
                // The recording is the whole 402 x 874 screen: on a wider window it keeps that shape in the middle (the gradient shows around).
                GeometryReader { geo in
                    let w = min(geo.size.width, geo.size.height * 402 / 874)
                    LoopingVideo(url: clip.url, playing: !held)
                        .frame(width: w, height: w * 874 / 402)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
                    .id(page)
                    .transition(.opacity)
            } else if page > 0, page < count - 1 {
                // the place of the phone in the recordings: 346 pt wide, its top 300 pt down, on a 402 x 874 screen
                ShowcasePhoneStage { scene(page) }
                .id(page)
                .transition(.opacity.combined(with: .offset(y: 40)))
            }
        }
        .ignoresSafeArea()
        .accessibilityHidden(true)
    }

    /// The words on top, centred; under them the mark (first page), the list (last page) or nothing: the iPhone is behind.
    @ViewBuilder private func pageView(_ t: PlusTourCopy, index: Int) -> some View {
        let item = t.pages[index]
        VStack(spacing: QhSpacing.x5) {
            words(item, index: index, t)
                .padding(.horizontal, QhSpacing.x5)
            Group {
                if index == 0 {
                    PlusMark(size: 150).padding(.bottom, 110)
                } else if index == t.pages.count - 1 {
                    benefits(t)
                        .padding(.horizontal, QhSpacing.x5)
                        .frame(maxHeight: .infinity, alignment: .top)
                } else {
                    Color.clear
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .qhReadableWidth(QhAdaptive.panel)
        .accessibilityElement(children: .combine)
    }

    private func words(_ item: PlusTourCopy.Page, index: Int, _ t: PlusTourCopy) -> some View {
        VStack(spacing: 6) {
            PlusLabel(index: index, count: t.pages.count)
            Text(item.title)
                .font(.custom("Manrope-ExtraBold", size: 28, relativeTo: .largeTitle))
                .tracking(-0.9)
                .lineSpacing(-3)
                .foregroundStyle(.white)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)
            Text(item.line)
                .font(.custom("Manrope-Medium", size: 15, relativeTo: .body))
                .foregroundStyle(.white.opacity(0.85))
                .fixedSize(horizontal: false, vertical: true)
            if let note = item.note {
                Text(note)
                    .font(.custom("Manrope-Medium", size: 13, relativeTo: .footnote))
                    .foregroundStyle(.white.opacity(0.6))
            }
        }
        .multilineTextAlignment(.center)
        .frame(maxWidth: .infinity)
        .shadow(color: .black.opacity(0.12), radius: 8, y: 2)
    }

    @ViewBuilder private func scene(_ index: Int) -> some View {
        switch index {
        case 1: demo(4600, 0.66) { $0.featureMemoryMode() }
        case 2: demo(4600, 0.70) { $0.plusMistakes() }
        case 3: demo(4600, 0.74) { $0.plusVoiceLesson() }
        default: demo(4600, 0.52) { $0.plusLevels() }
        }
    }

    private func demo(_ ms: Int, _ poster: F, _ scene: @escaping (Pen) -> Void) -> some View {
        DemoPicture(durationMs: ms, posterT: poster, active: true, label: "", bare: true, scene: scene)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .accessibilityHidden(true)
    }

    /// The last page: the four things of the pages again, each with its sign.
    private func benefits(_ t: PlusTourCopy) -> some View {
        let signs = ["waveform", "text.badge.xmark", "graduationcap.fill", "eye.slash.fill"]
        return VStack(spacing: QhSpacing.x2) {
            ForEach(Array(t.pages.dropFirst().dropLast().enumerated()), id: \.offset) { i, item in
                HStack(spacing: QhSpacing.x3) {
                    Image(systemName: signs[i % signs.count])
                        .font(.system(size: 17, weight: .semibold))
                        .foregroundStyle(PlusPageColor.ofFeature(i))
                        .frame(width: 42, height: 42)
                        .background(.white, in: RoundedRectangle(cornerRadius: 13, style: .continuous))
                    Text(item.title)
                        .font(.custom("Manrope-Bold", size: 16, relativeTo: .body))
                        .foregroundStyle(.white)
                    Spacer(minLength: 0)
                }
                .padding(QhSpacing.x2)
                .background(.white.opacity(0.12), in: RoundedRectangle(cornerRadius: 20, style: .continuous))
            }
        }
    }

    /// The button floats over the bottom of the picture, on a fade of the page colour.
    private func actions(_ t: PlusTourCopy, count: Int) -> some View {
        let tint = PlusPageColor.bottom(page, count: count)
        return VStack(spacing: QhSpacing.x1) {
            Button {
                Track.tap("plus_tour_get_\(page)")
                onGetPlus()
            } label: {
                Text(t.cta)
                    .font(.custom("Manrope-ExtraBold", size: 17, relativeTo: .body))
                    .foregroundStyle(tint)
                    .frame(maxWidth: .infinity, minHeight: 56)
                    .background(.white, in: Capsule())
                    .shadow(color: .black.opacity(0.18), radius: 14, y: 6)
            }
            .buttonStyle(ShowcasePressStyle())
            if page == count - 1 {
                Button(t.notNow) { Track.tap("plus_tour_not_now"); dismiss() }
                    .font(.custom("Manrope-SemiBold", size: 16, relativeTo: .body))
                    .foregroundStyle(.white.opacity(0.75))
                    .frame(minHeight: 44)
            }
        }
        .padding(.horizontal, QhSpacing.x5)
        .qhReadableWidth(QhAdaptive.panel)
        .padding(.top, 44)
        .padding(.bottom, QhSpacing.x3)
        .background(alignment: .bottom) {
            LinearGradient(stops: [.init(color: tint.opacity(0), location: 0), .init(color: tint.opacity(0.9), location: 0.45),
                                   .init(color: tint, location: 1)], startPoint: .top, endPoint: .bottom)
                .ignoresSafeArea(edges: .bottom)
                .animation(reduced ? nil : .easeInOut(duration: 0.45), value: page)
        }
    }

    /// Left third back, the rest forward; a long press holds the page.
    private func tapZones(count: Int) -> some View {
        HStack(spacing: 0) {
            Color.clear.contentShape(Rectangle())
                .frame(maxWidth: .infinity)
                .onTapGesture { go(to: page - 1, count: count) }
            Color.clear.contentShape(Rectangle())
                .frame(maxWidth: .infinity)
                .frame(maxWidth: .infinity)
                .onTapGesture { go(to: page + 1, count: count) }
        }
        .simultaneousGesture(
            LongPressGesture(minimumDuration: 0.25)
                .onChanged { _ in held = true }
                .onEnded { _ in held = false }
        )
        .accessibilityHidden(true)
    }

    private func go(to target: Int, count: Int) {
        guard target >= 0, target < count, target != page else { return }
        QhHaptics.shared.perform(.segment)
        progress = 0
        if reduced { page = target } else { withAnimation(.spring(duration: 0.45, bounce: 0.12)) { page = target } }
    }
}

// MARK: - Pieces

/// The colours of each page, top to bottom (the app's colours, ShowcasePalette); the recordings are drawn on the same ones (tg.py PAGES).
enum PlusPageColor {
    private static let intro = ShowcasePalette.lapis
    private static let features: [[Color]] = ShowcasePalette.cycle // по памяти, ошибки (never red: the marked words are red), урок, уровни

    private static func stops(_ page: Int, count: Int) -> [Color] {
        page == 0 || page == count - 1 ? intro : features[(page - 1) % features.count]
    }

    /// The colour of a feature's sign in the list of the last page.
    static func ofFeature(_ i: Int) -> Color { features[i % features.count][1] }

    /// The colour at the bottom of the page: the fade under the button and the words on it.
    static func bottom(_ page: Int, count: Int) -> Color { stops(page, count: count)[2] }

    static func gradient(_ page: Int, count: Int) -> some View { ShowcaseGradient(colors: stops(page, count: count)) }
}

/// The small label over a title: «HIFZ+» and, on the feature pages, which one of four.
private struct PlusLabel: View {
    let index: Int
    let count: Int

    var body: some View {
        HStack(spacing: 8) {
            Text("HIFZ+")
                .font(.custom("Manrope-ExtraBold", size: 12, relativeTo: .caption))
                .tracking(1.6)
                .foregroundStyle(.white)
                .padding(.horizontal, 9)
                .padding(.vertical, 4)
                .background(.white.opacity(0.2), in: Capsule())
            if index > 0, index < count - 1 {
                Text("\(index) / \(count - 2)")
                    .font(.custom("Manrope-Bold", size: 12, relativeTo: .caption))
                    .monospacedDigit()
                    .foregroundStyle(.white.opacity(0.65))
            }
        }
        .padding(.bottom, 2)
    }
}

/// The Hifz+ sign: a gold squircle with «حفظ» and a small «+», a soft breathing glow behind. Plain, like an app icon.
struct PlusMark: View {
    var size: CGFloat = 132
    @Environment(\.qhReduceMotion) private var reduced
    @State private var shown = false

    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 30.0, paused: reduced)) { timeline in
            let breathe = reduced ? 1 : 1 + 0.06 * sin(timeline.date.timeIntervalSinceReferenceDate * 1.6)
            ZStack {
                RoundedRectangle(cornerRadius: size * 0.28, style: .continuous)
                    .fill(PlusLapis.gold.opacity(0.5))
                    .frame(width: size, height: size)
                    .blur(radius: size * 0.35)
                    .scaleEffect(breathe)
                RoundedRectangle(cornerRadius: size * 0.28, style: .continuous)
                    .fill(LinearGradient(colors: [PlusLapis.goldLight, PlusLapis.gold], startPoint: .top, endPoint: .bottom))
                    .frame(width: size, height: size)
                    .overlay(
                        RoundedRectangle(cornerRadius: size * 0.28, style: .continuous)
                            .strokeBorder(.white.opacity(0.35), lineWidth: 1)
                    )
                Text("حفظ")
                    .font(.custom("AmiriQuran-Regular", size: size * 0.34))
                    .foregroundStyle(PlusLapis.ink)
                    .offset(y: -size * 0.03)
                Image(systemName: "plus")
                    .font(.system(size: size * 0.13, weight: .heavy))
                    .foregroundStyle(PlusLapis.navyInk)
                    .frame(width: size * 0.3, height: size * 0.3)
                    .background(.white, in: Circle())
                    .offset(x: size * 0.46, y: -size * 0.46)
            }
            .frame(width: size * 1.3, height: size * 1.3)
            .scaleEffect(shown ? 1 : 0.85)
            .opacity(shown ? 1 : 0)
        }
        .accessibilityHidden(true)
        .onAppear {
            if reduced { shown = true } else { withAnimation(.spring(duration: 0.8, bounce: 0.3)) { shown = true } }
        }
    }
}

// MARK: - Words

struct PlusTourCopy {
    /// [lead] in ivory, then [accent] in gold: the title of a page.
    struct Page {
        let lead: String
        let accent: String
        let line: String
        var note: String? = nil
        var title: String { lead + " " + accent }
    }
    let pages: [Page]
    let cta: String
    let notNow: String
    let close: String

    @MainActor
    static func of(_ language: AppLanguage) -> PlusTourCopy {
        switch language {
        case .ru: return ru
        case .tg: return tg
        case .uz: return uz
        case .tr: return tr
        default: return en
        }
    }

    private static let ru = PlusTourCopy(pages: [
        Page(lead: "Получите больше", accent: "от хифза", line: "Приложение слушает, как вы читаете наизусть, и помогает работать над ошибками."),
        Page(lead: "Читайте наизусть —", accent: "приложение слушает", line: "Аят открывается, когда вы его прочитали. Без лимита.",
             note: "Огласовки и таджвид не проверяет."),
        Page(lead: "Ошибки", accent: "на виду", line: "Пропуски и замены отмечены. Повторяйте только трудные места."),
        Page(lead: "Урок, который", accent: "слушает", line: "Вспомните отрывок вслух — приложение предложит оценку."),
        Page(lead: "Скрывайте", accent: "больше", line: "Первые буквы или пустая страница — когда будете готовы."),
        Page(lead: "Всё для хифза", accent: "каждый день", line: "Hifz+ работает на этом телефоне. Голос не покидает его."),
    ], cta: "Получить Hifz+", notNow: "Не сейчас", close: "Закрыть")

    private static let en = PlusTourCopy(pages: [
        Page(lead: "Get more", accent: "from your hifz", line: "The app listens as you recite from memory and helps you work on your mistakes."),
        Page(lead: "Recite from memory —", accent: "the app listens", line: "An ayah opens once you have read it. No limits.",
             note: "It does not check vowels or tajweed."),
        Page(lead: "Mistakes", accent: "in plain sight", line: "Skipped and changed words are marked. Repeat only the hard places."),
        Page(lead: "A lesson that", accent: "listens", line: "Recall the passage aloud — the app suggests your grade."),
        Page(lead: "Hide", accent: "more", line: "First letters or an empty page — when you are ready."),
        Page(lead: "Everything for", accent: "your daily hifz", line: "Hifz+ works on this phone. Your voice never leaves it."),
    ], cta: "Get Hifz+", notNow: "Not now", close: "Close")

    private static let tg = PlusTourCopy(pages: [
        Page(lead: "Аз ҳифз", accent: "бештар гиред", line: "Барнома ҳангоми аз ёд хондан гӯш медиҳад ва дар кор бо хатоҳо кӯмак мекунад."),
        Page(lead: "Аз ёд хонед —", accent: "барнома гӯш медиҳад", line: "Оят пас аз хондани шумо кушода мешавад. Бе маҳдудият.",
             note: "Ҳаракот ва таҷвидро намесанҷад."),
        Page(lead: "Хатоҳо", accent: "намоён", line: "Калимаҳои партофта ва ивазшуда қайд мешаванд. Танҳо ҷойҳои душворро такрор кунед."),
        Page(lead: "Дарсе, ки", accent: "гӯш медиҳад", line: "Порчаро бо овоз ба ёд оред — барнома баҳо пешниҳод мекунад."),
        Page(lead: "Бештар", accent: "пинҳон кунед", line: "Ҳарфҳои аввал ё саҳифаи холӣ — вақте ки омода бошед."),
        Page(lead: "Ҳама чиз", accent: "барои ҳифзи ҳаррӯза", line: "Hifz+ дар ҳамин телефон кор мекунад. Овоз аз он берун намеравад."),
    ], cta: "Hifz+ гиред", notNow: "Ҳоло не", close: "Пӯшидан")

    private static let uz = PlusTourCopy(pages: [
        Page(lead: "Hifzdan", accent: "ko‘proq oling", line: "Ilova yoddan o‘qishingizni tinglaydi va xatolar ustida ishlashga yordam beradi."),
        Page(lead: "Yoddan o‘qing —", accent: "ilova tinglaydi", line: "Oyat siz o‘qiganingizdan keyin ochiladi. Cheklovsiz.",
             note: "Harakat va tajvidni tekshirmaydi."),
        Page(lead: "Xatolar", accent: "ko‘z oldingizda", line: "Tushib qolgan va almashgan so‘zlar belgilanadi. Faqat qiyin joylarni takrorlang."),
        Page(lead: "Tinglaydigan", accent: "dars", line: "Parchani ovoz chiqarib eslang — ilova baho taklif qiladi."),
        Page(lead: "Ko‘proq", accent: "yashiring", line: "Birinchi harflar yoki bo‘sh sahifa — tayyor bo‘lganingizda."),
        Page(lead: "Har kungi hifz uchun", accent: "hammasi", line: "Hifz+ shu telefonda ishlaydi. Ovozingiz undan chiqmaydi."),
    ], cta: "Hifz+ olish", notNow: "Hozir emas", close: "Yopish")

    private static let tr = PlusTourCopy(pages: [
        Page(lead: "Hıfzınızdan", accent: "daha fazlasını alın", line: "Uygulama ezberden okuyuşunuzu dinler ve hatalarınız üzerinde çalışmanıza yardım eder."),
        Page(lead: "Ezberden okuyun —", accent: "uygulama dinler", line: "Ayet, siz okuduktan sonra açılır. Sınırsız.",
             note: "Harekeleri ve tecvidi kontrol etmez."),
        Page(lead: "Hatalar", accent: "göz önünde", line: "Atlanan ve değişen kelimeler işaretlenir. Sadece zor yerleri tekrarlayın."),
        Page(lead: "Dinleyen", accent: "ders", line: "Bölümü sesli hatırlayın — uygulama notunuzu önerir."),
        Page(lead: "Daha fazlasını", accent: "gizleyin", line: "İlk harfler ya da boş sayfa — hazır olduğunuzda."),
        Page(lead: "Günlük hıfz için", accent: "her şey", line: "Hifz+ bu telefonda çalışır. Sesiniz telefondan çıkmaz."),
    ], cta: "Hifz+ alın", notNow: "Şimdi değil", close: "Kapat")
}

// MARK: - Recordings of the app

/// Short screen recordings of the real app (simulator, the app's own recognition fed with a recitation of Mishary Alafasy; in the
/// «ошибки» one a word was cut out of ayah 1:4, and the app marked it). Gold rings show the taps; the camera goes to the place.
/// Made by the script in docs/redesign/banners/tour_videos/cut.py.
enum PlusTourClip: String {
    case memory = "plus_memory", mistakes = "plus_mistakes", voice = "plus_voice", levels = "plus_levels"

    static func of(_ page: Int) -> PlusTourClip? {
        switch page {
        case 1: .memory
        case 2: .mistakes
        case 3: .voice
        case 4: .levels
        default: nil
        }
    }

    var seconds: Double {
        switch self {
        case .memory: 10.3
        case .mistakes: 9.5
        case .voice: 7.7
        case .levels: 10.5
        }
    }

    var url: URL? { Bundle.main.url(forResource: rawValue, withExtension: "mp4") }
}
