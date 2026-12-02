import ComposeApp
import SwiftUI

/// The picker «Перейти» of «Листать» (mockup ScrollPicker): a search field («Сура или номер, например 2:255»), the chips «Начало суры /
/// Где остановились / Аят дня», two wheels «Сура | Аят», the line «Аль-Бакара · 286 аятов · джуз 3» and the button «Листать с 2:255».
/// The rules (limits, juz, the day's ayah, the search) are `FeedPicker` of the shared layer.
struct ScrollPickerSheet: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    let surahNames: [FeedSurahName]
    let resumeIndex: Int?
    let onGo: (Int, Int) -> Void

    @State private var surah: Int
    @State private var ayah: Int
    @State private var query = ""

    init(surahNames: [FeedSurahName], currentSurah: Int, currentAyah: Int, resumeIndex: Int?, onGo: @escaping (Int, Int) -> Void) {
        self.surahNames = surahNames
        self.resumeIndex = resumeIndex
        self.onGo = onGo
        _surah = State(initialValue: min(max(currentSurah, 1), 114))
        _ayah = State(initialValue: Int(FeedPicker.shared.clampAyah(surah: Int32(currentSurah), ayah: Int32(currentAyah))))
    }

    private func nameOf(_ number: Int) -> String {
        surahNames.first { Int($0.number) == number }?.name ?? "\u{2116} \(number)"
    }

    private var ayahCount: Int { Int(FeedPicker.shared.ayahCount(surah: Int32(surah))) }
    private var place: PickerTarget? { FeedPicker.shared.placeOf(resumeIndex: resumeIndex.map { KotlinInt(int: Int32($0)) }) }

    private func set(_ target: PickerTarget) {
        surah = Int(target.surah)
        ayah = Int(FeedPicker.shared.clampAyah(surah: target.surah, ayah: target.ayah))
    }

    var body: some View {
        let t = copy.feed
        let g = copy.goTo
        VStack(spacing: QhSpacing.x3) {
            ZStack {
                Text(g.title).qhText({ $0.title2 }).accessibilityAddTraits(.isHeader)
                HStack {
                    Spacer()
                    Button { Track.tap("feed_close"); dismiss() } label: {
                        Image(systemName: "xmark").qhIcon(15, weight: .semibold).foregroundStyle(qh.colors.ink)
                            .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                            .qhGlass(in: Circle(), interactive: true)
                            .contentShape(Circle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(t.close)
                }
            }
            .padding(.top, QhSpacing.x2)
            searchField(t, g)
            chips(t)
            wheels(g)
            Text(t.goInfo(name: nameOf(surah), count: HomeCopyKt.ayahCountLabel(n: Int32(ayahCount), language: copy.language),
                          juz: FeedPicker.shared.juzOf(surah: Int32(surah), ayah: Int32(ayah))))
                .qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
            QhButton(t.goButton(reference: "\(surah):\(ayah)"), size: .l, fullWidth: true) { Track.tap("feed_on_go");
                onGo(surah, ayah)
                dismiss()
            }
        }
        .padding(.horizontal, QhSpacing.x4).padding(.bottom, QhSpacing.x3)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .presentationDetents([.height(660), .large])
        .trackDismiss()
        .presentationDragIndicator(.visible)
        .presentationCornerRadius(38)
        .presentationBackground(qh.colors.surface)
    }

    private func searchField(_ t: FeedCopy, _ g: GoToCopy) -> some View {
        HStack(spacing: QhSpacing.x2) {
            Image(systemName: "magnifyingglass").foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
            TextField(t.goSearchHint, text: $query)
                .textInputAutocapitalization(.never).autocorrectionDisabled()
                .submitLabel(.search)
                .onChange(of: query) { _, value in
                    if let target = FeedPicker.shared.resolve(query: value, names: surahNames) { set(target) }
                }
            if !query.isEmpty {
                Button { Track.tap("feed_query"); query = "" } label: { Image(systemName: "xmark.circle.fill").foregroundStyle(qh.colors.inkTertiary) }
                    .buttonStyle(.plain).accessibilityLabel(g.clearSearch)
            }
        }
        .padding(.horizontal, 14)
        .frame(minHeight: QhSpacing.minTouch)
        .background(qh.colors.surfaceMuted, in: Capsule())
    }

    private func chips(_ t: FeedCopy) -> some View {
        LazyVGrid(columns: [GridItem(.adaptive(minimum: 96), spacing: QhSpacing.x2, alignment: .leading)], alignment: .leading, spacing: QhSpacing.x2) {
            chip(t.chipStart, enabled: true) { set(FeedPicker.shared.startOf(surah: Int32(surah))) }
            chip(t.chipPlace, enabled: place != nil) { if let place { set(place) } }
            chip(t.chipDay, enabled: true) { set(FeedPicker.shared.dayAyah()) }
        }
    }

    private func chip(_ title: String, enabled: Bool, action: @escaping () -> Void) -> some View {
        Button { Track.tap("feed_tap");
            QhHaptics.shared.perform(.segment)
            withQhAnimation(QhMotion.snappy, action)
        } label: {
            Text(title).qhText({ $0.callout.weight("SemiBold") }, color: { _ in enabled ? qh.colors.primary : qh.colors.inkTertiary })
                .multilineTextAlignment(.center)
                .padding(.horizontal, 14).padding(.vertical, 8)
                .frame(minHeight: QhSpacing.minTouch - 8)
                .background(enabled ? qh.colors.primaryContainer : qh.colors.surfaceMuted, in: Capsule())
                .frame(minHeight: QhSpacing.minTouch)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }

    private func wheels(_ g: GoToCopy) -> some View {
        VStack(spacing: 0) {
            HStack {
                Text(g.surah).frame(maxWidth: .infinity, alignment: .leading)
                Text(g.ayah).frame(width: 96)
            }
            .qhText({ $0.label }, color: { $0.inkSecondary })
            .padding(.horizontal, 6)
            HStack(spacing: 10) {
                Picker(g.surah, selection: Track.bind(Binding(get: { surah }, set: { value in
                    surah = value
                    ayah = Int(FeedPicker.shared.clampAyah(surah: Int32(value), ayah: Int32(ayah)))
                }), "feed_surah")) {
                    ForEach(1...114, id: \.self) { number in
                        Text("\(number)  \(nameOf(number))").tag(number)
                    }
                }
                .pickerStyle(.wheel)
                Picker(g.ayah, selection: Track.bind($ayah, "feed_ayah")) {
                    ForEach(1...max(ayahCount, 1), id: \.self) { Text("\($0)").tag($0) }
                }
                .pickerStyle(.wheel)
                .frame(width: 96)
                // A surah with another number of ayahs builds its own wheel.
                .id(surah)
            }
            .frame(height: 220)
        }
    }
}
