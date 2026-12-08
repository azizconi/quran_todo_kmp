import AppIntents
import SwiftUI
import WidgetKit

// MARK: - The "Listen" button

/// The button "Listen" of the widget "Continue reading" (interactive widget, iOS 17).
///
/// Why not `AudioPlaybackIntent`: that kind of intent runs inside the app's process and so must be compiled into the app target; this
/// extension is the only place the intent lives, and a widget extension has no audio session of its own. So the intent leaves a note in
/// the App Group ("start surah N from ayah M") and opens the app (`openAppWhenRun`); the app finds the note when it becomes active and
/// starts the surah on its mini player (`ListenHandoff` of the app). The same path works if the intent runs in the app.
struct ListenLastSurahIntent: AppIntent {
    static var title: LocalizedStringResource = "Listen"
    static var description = IntentDescription("Starts the surah where you stopped reading.")
    static var openAppWhenRun: Bool = true

    @Parameter(title: "Surah") var surah: Int
    @Parameter(title: "Ayah") var ayah: Int

    init() {}
    init(surah: Int, ayah: Int) {
        self.surah = surah
        self.ayah = ayah
    }

    func perform() async throws -> some IntentResult {
        UserDefaults(suiteName: ReadingSnapshot.appGroup)?
            .set(["surah": surah, "ayah": ayah, "at": Date().timeIntervalSince1970], forKey: "listen_request")
        return .result()
    }
}

// MARK: - Continue reading

struct ContinueEntry: TimelineEntry {
    let date: Date
    let snapshot: ReadingSnapshot
}

struct ContinueProvider: TimelineProvider {
    func placeholder(in context: Context) -> ContinueEntry { ContinueEntry(date: .now, snapshot: .sample) }

    func getSnapshot(in context: Context, completion: @escaping (ContinueEntry) -> Void) {
        completion(ContinueEntry(date: .now, snapshot: context.isPreview ? .sample : (ReadingSnapshot.load() ?? .sample)))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<ContinueEntry>) -> Void) {
        let snapshot = ReadingSnapshot.load() ?? .sample
        completion(Timeline(entries: [ContinueEntry(date: .now, snapshot: snapshot)], policy: .after(.now.addingTimeInterval(3600 * 6))))
    }
}

struct ContinueWidgetEntryView: View {
    @Environment(\.widgetFamily) private var family
    @Environment(\.colorScheme) private var scheme
    let entry: ContinueEntry

    var body: some View {
        let palette = WidgetPalette.of(entry.snapshot.palette, dark: scheme == .dark)
        ContinueWidgetView(snapshot: entry.snapshot, family: family, palette: palette)
            .containerBackground(for: .widget) {
                if family == .accessoryRectangular || family == .accessoryCircular || family == .accessoryInline {
                    Color.clear
                } else {
                    LinearGradient(colors: [palette.primaryContainer, palette.surface], startPoint: .topLeading, endPoint: .bottomTrailing)
                }
            }
            .widgetURL(link)
    }

    private var link: URL? {
        if let last = entry.snapshot.last { return URL(string: "quranhifz://reader/\(last.surah)/\(last.ayah)?w=reading") }
        return URL(string: "quranhifz://reader/1/1?w=reading")
    }
}

/// The face of "Continue reading" for every family; pure SwiftUI so it can be previewed outside the extension.
struct ContinueWidgetView: View {
    let snapshot: ReadingSnapshot
    let family: WidgetFamily
    let palette: WidgetPalette

    private var last: ReadingSnapshot.Last? { snapshot.last }
    private var title: String { last?.surahName ?? snapshot.labels.startReading }
    private var place: String? { last.map { "\($0.ayahWord) \($0.ayah) / \($0.ayahCount)" } }
    private var progress: Double {
        guard let last, last.ayahCount > 0 else { return 0 }
        return min(max(Double(last.ayah) / Double(last.ayahCount), 0), 1)
    }

    var body: some View {
        switch family {
        case .accessoryRectangular: rectangular
        case .accessoryCircular: circular
        case .accessoryInline: Text("\(title)\(place.map { " · \($0)" } ?? "")")
        case .systemMedium: medium
        default: small
        }
    }

    private var small: some View {
        VStack(alignment: .leading, spacing: 3) {
            Text(snapshot.labels.continue).font(.system(size: 11, weight: .bold, design: .rounded)).foregroundStyle(palette.primary).lineLimit(1)
            Text(title).font(.system(size: 19, weight: .bold, design: .rounded)).foregroundStyle(palette.ink).lineLimit(2).minimumScaleFactor(0.75)
            if let place { Text(place).font(.system(size: 12, weight: .medium)).foregroundStyle(palette.inkSecondary).lineLimit(1) }
            ProgressBar(value: progress, palette: palette).padding(.top, 4)
            Spacer(minLength: 0)
            listenButton(compact: true)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .padding(14)
    }

    private var medium: some View {
        HStack(alignment: .center, spacing: 12) {
            VStack(alignment: .leading, spacing: 4) {
                Text(snapshot.labels.continue).font(.system(size: 12, weight: .bold, design: .rounded)).foregroundStyle(palette.primary).lineLimit(1)
                Text(title).font(.system(size: 24, weight: .bold, design: .rounded)).foregroundStyle(palette.ink).lineLimit(2).minimumScaleFactor(0.75)
                if let place { Text(place).font(.system(size: 14, weight: .medium)).foregroundStyle(palette.inkSecondary).lineLimit(1) }
                ProgressBar(value: progress, palette: palette).padding(.top, 6)
            }
            Spacer(minLength: 0)
            listenButton(compact: false)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
        .padding(16)
    }

    @ViewBuilder
    private func listenButton(compact: Bool) -> some View {
        if let last {
            Button(intent: ListenLastSurahIntent(surah: last.surah, ayah: last.ayah)) {
                HStack(spacing: 5) {
                    Image(systemName: "play.fill").font(.system(size: 11, weight: .bold))
                    Text(snapshot.labels.listen).font(.system(size: compact ? 13 : 15, weight: .bold)).lineLimit(1).minimumScaleFactor(0.8)
                }
                .foregroundStyle(palette.onPrimary)
                .padding(.horizontal, compact ? 12 : 16).padding(.vertical, compact ? 7 : 10)
                .background(palette.primary, in: Capsule())
            }
            .buttonStyle(.plain)
        }
    }

    private var rectangular: some View {
        VStack(alignment: .leading, spacing: 1) {
            Text(snapshot.labels.continue).font(.system(size: 12, weight: .bold)).lineLimit(1).widgetAccentable()
            Text(title).font(.system(size: 15, weight: .semibold)).lineLimit(1)
            if let place { Text(place).font(.system(size: 12)).opacity(0.8).lineLimit(1) }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var circular: some View {
        Gauge(value: progress) {
            Image(systemName: "book.closed.fill")
        } currentValueLabel: {
            Text("\(last?.ayah ?? 1)").font(.system(size: 14, weight: .bold)).minimumScaleFactor(0.6)
        }
        .gaugeStyle(.accessoryCircular)
    }
}

private struct ProgressBar: View {
    let value: Double
    let palette: WidgetPalette

    var body: some View {
        GeometryReader { proxy in
            ZStack(alignment: .leading) {
                Capsule().fill(palette.primary.opacity(0.16))
                Capsule().fill(palette.primary).frame(width: max(4, proxy.size.width * value))
            }
        }
        .frame(height: 4)
    }
}

struct ContinueWidget: Widget {
    let kind = "ContinueWidget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: ContinueProvider()) { entry in
            ContinueWidgetEntryView(entry: entry)
        }
        .configurationDisplayName("Continue reading")
        .description("Where you stopped, and a button to listen.")
        .supportedFamilies([.systemSmall, .systemMedium, .accessoryRectangular, .accessoryCircular, .accessoryInline])
        .contentMarginsDisabled()
    }
}

// MARK: - Ayah of the day

struct AyahEntry: TimelineEntry {
    let date: Date
    let snapshot: ReadingSnapshot
    let day: ReadingSnapshot.Day?
}

struct AyahProvider: TimelineProvider {
    func placeholder(in context: Context) -> AyahEntry { AyahEntry(date: .now, snapshot: .sample, day: ReadingSnapshot.sample.days.first) }

    func getSnapshot(in context: Context, completion: @escaping (AyahEntry) -> Void) {
        let snapshot: ReadingSnapshot = context.isPreview ? .sample : (ReadingSnapshot.load() ?? .sample)
        completion(AyahEntry(date: .now, snapshot: snapshot, day: snapshot.day(ReadingSnapshot.epochDay(of: .now))))
    }

    /// One entry for now and one for each following day the app has written (the ayah changes at midnight without the app running).
    func getTimeline(in context: Context, completion: @escaping (Timeline<AyahEntry>) -> Void) {
        let snapshot = ReadingSnapshot.load() ?? .sample
        let today = ReadingSnapshot.epochDay(of: .now)
        var entries = [AyahEntry(date: .now, snapshot: snapshot, day: snapshot.day(today))]
        for day in snapshot.days where day.epochDay > today {
            entries.append(AyahEntry(date: ReadingSnapshot.midnight(ofEpochDay: day.epochDay), snapshot: snapshot, day: day))
        }
        completion(Timeline(entries: entries, policy: .atEnd))
    }
}

struct AyahWidgetEntryView: View {
    @Environment(\.widgetFamily) private var family
    @Environment(\.colorScheme) private var scheme
    let entry: AyahEntry

    /// The medium and the lock-screen rectangle show the translation, so their tap opens the reader with it (the small one is Arabic
    /// only, the inline one is the reference). The framework is not linked here, so the query is written out.
    private func showsTranslation(_ day: ReadingSnapshot.Day) -> Bool {
        (family == .systemMedium || family == .accessoryRectangular) && !(day.translation ?? "").isEmpty
    }

    var body: some View {
        let palette = WidgetPalette.of(entry.snapshot.palette, dark: scheme == .dark)
        AyahWidgetView(snapshot: entry.snapshot, day: entry.day, family: family, palette: palette)
            .containerBackground(for: .widget) {
                if family == .accessoryRectangular || family == .accessoryInline { Color.clear } else { palette.surface }
            }
            .widgetURL(entry.day.flatMap { URL(string: "quranhifz://reader/\($0.surah)/\($0.ayah)?w=ayah" + (showsTranslation($0) ? "&view=translation" : "")) })
    }
}

/// The face of "Ayah of the day": Arabic in the face of the reader, the translation of the person's choice and the reference.
struct AyahWidgetView: View {
    let snapshot: ReadingSnapshot
    let day: ReadingSnapshot.Day?
    let family: WidgetFamily
    let palette: WidgetPalette

    private var reference: String { day.map { "\($0.surahName) \($0.surah):\($0.ayah)" } ?? "" }

    var body: some View {
        switch family {
        case .accessoryRectangular: rectangular
        case .accessoryInline: Text(reference)
        case .systemMedium: medium
        default: small
        }
    }

    private func arabic(_ size: CGFloat, lines: Int) -> some View {
        Text(day?.arabic ?? "")
            .font(.custom(snapshot.arabicFontName, fixedSize: size))
            .foregroundStyle(palette.ink)
            .lineLimit(lines).minimumScaleFactor(0.5)
            .multilineTextAlignment(.center)
            .environment(\.layoutDirection, .rightToLeft)
    }

    private var small: some View {
        VStack(spacing: 6) {
            Text(snapshot.labels.ayahOfDay).font(.system(size: 11, weight: .bold, design: .rounded)).foregroundStyle(palette.primary).lineLimit(1)
            Spacer(minLength: 0)
            arabic(21, lines: 4)
            Spacer(minLength: 0)
            Text(reference).font(.system(size: 11, weight: .semibold)).foregroundStyle(palette.gold).lineLimit(1).minimumScaleFactor(0.8)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .padding(14)
    }

    private var medium: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                Text(snapshot.labels.ayahOfDay).font(.system(size: 12, weight: .bold, design: .rounded)).foregroundStyle(palette.primary).lineLimit(1)
                Spacer()
                Text(reference).font(.system(size: 12, weight: .semibold)).foregroundStyle(palette.gold).lineLimit(1).minimumScaleFactor(0.8)
            }
            Spacer(minLength: 0)
            arabic(24, lines: 3).frame(maxWidth: .infinity)
            if let translation = day?.translation {
                FootnotedWidgetText.make(translation, size: 13, mark: palette.inkSecondary.opacity(0.6)).font(.system(size: 13)).foregroundStyle(palette.inkSecondary).lineLimit(3).minimumScaleFactor(0.85)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            Spacer(minLength: 0)
        }
        .padding(16)
    }

    private var rectangular: some View {
        VStack(alignment: .leading, spacing: 1) {
            Text(reference).font(.system(size: 12, weight: .bold)).lineLimit(1).widgetAccentable()
            if let translation = day?.translation {
                FootnotedWidgetText.make(translation, size: 12, mark: Color.secondary).font(.system(size: 12)).lineLimit(3).minimumScaleFactor(0.8)
            } else {
                Text(day?.arabic ?? "").font(.custom(snapshot.arabicFontName, fixedSize: 15)).lineLimit(2)
                    .environment(\.layoutDirection, .rightToLeft).frame(maxWidth: .infinity, alignment: .trailing)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

struct AyahOfDayWidget: Widget {
    let kind = "AyahOfDayWidget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: AyahProvider()) { entry in
            AyahWidgetEntryView(entry: entry)
        }
        .configurationDisplayName("Ayah of the day")
        .description("A new ayah every day, in Arabic with your translation.")
        .supportedFamilies([.systemSmall, .systemMedium, .accessoryRectangular, .accessoryInline])
        .contentMarginsDisabled()
    }
}

#Preview("Continue small", as: .systemSmall) { ContinueWidget() } timeline: { ContinueEntry(date: .now, snapshot: .sample) }
#Preview("Continue medium", as: .systemMedium) { ContinueWidget() } timeline: { ContinueEntry(date: .now, snapshot: .sample) }
#Preview("Ayah small", as: .systemSmall) { AyahOfDayWidget() } timeline: { AyahEntry(date: .now, snapshot: .sample, day: ReadingSnapshot.sample.days.first) }
#Preview("Ayah medium", as: .systemMedium) { AyahOfDayWidget() } timeline: { AyahEntry(date: .now, snapshot: .sample, day: ReadingSnapshot.sample.days.first) }

/// A translation with the footnote marks of QuranEnc (`[2]`, `[2011]`) kept: the text is never cut, the marks are only drawn smaller,
/// raised and paler. The runs put together are the text, letter for letter (a bracket that is not a number stays as it is).
enum FootnotedWidgetText {
    static func make(_ text: String, size: CGFloat, mark: Color) -> Text {
        var result = Text("")
        var plain = ""
        var index = text.startIndex
        func flush() {
            if !plain.isEmpty { result = result + Text(plain); plain = "" }
        }
        while index < text.endIndex {
            if text[index] == "[", let close = text[index...].firstIndex(of: "]") {
                let digits = text[text.index(after: index)..<close]
                if (1...5).contains(digits.count), digits.allSatisfy(\.isASCII), digits.allSatisfy(\.isNumber) {
                    flush()
                    result = result + Text(String(text[index...close]))
                        .font(.system(size: size * 0.7)).baselineOffset(size * 0.25).foregroundColor(mark)
                    index = text.index(after: close)
                    continue
                }
            }
            plain.append(text[index])
            index = text.index(after: index)
        }
        flush()
        return result
    }
}
