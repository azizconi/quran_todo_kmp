import Charts
import ComposeApp
import SwiftUI

/// The week as a Swift Charts bar chart: one stacked bar per day, the ayahs repeated at the bottom and the new ones on top, in two tones.
/// A day with no study is a short neutral grey stub (never red). A tap, or a finger dragged along the bars, picks a day and its numbers
/// are written under the chart (`chartXSelection`); VoiceOver reads the whole week as one value. Above it: "5 days in a row".
struct ActivitySectionRows: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    let activity: ActivityUi
    let streakDays: Int

    var body: some View {
        if streakDays > 0 {
            HStack(spacing: QhSpacing.x2) {
                Image(systemName: "flame.fill").qhIcon(16).foregroundStyle(qh.colors.gold).accessibilityHidden(true)
                Text(copy.progress.streakLine(n: Int32(streakDays))).qhText({ $0.title2 })
            }
            .accessibilityElement(children: .combine)
        }
        ActivityChart(days: activity.days)
        HStack(spacing: QhSpacing.x4) {
            LegendDot(color: qh.colors.primary, label: copy.progress.activityNew)
            LegendDot(color: reviewedTone(qh.colors.gold), label: copy.progress.activityReviewed)
        }
        listened
        if activity.isEmpty {
            Text(copy.progress.activityEmpty).qhText({ $0.callout }, color: { $0.inkSecondary })
        }
    }

    /// "Listened: 3 passages" ("Listen to the old"): a line of its own under the legend, not part of the bars and not a repetition.
    @ViewBuilder private var listened: some View {
        let count = activity.listenedToday > 0 ? Int(activity.listenedToday) : Int(activity.totalListened)
        if count > 0 {
            HStack(spacing: QhSpacing.x2) {
                Image(systemName: "headphones").qhIcon(13).foregroundStyle(qh.colors.inkSecondary).accessibilityHidden(true)
                Text(copy.listen.progressListened(count: Int32(count))).qhText({ $0.callout }, color: { $0.inkSecondary })
            }
        }
    }
}

/// The tone of the repeated ayahs, a little softer than the new ones so the stack reads as two parts.
func reviewedTone(_ gold: Color) -> Color { gold.opacity(0.7) }

private struct LegendDot: View {
    @Environment(\.qh) private var qh
    let color: Color
    let label: String
    var body: some View {
        HStack(spacing: QhSpacing.x2) {
            Circle().fill(color).frame(width: 10, height: 10).accessibilityHidden(true)
            Text(label).qhText({ $0.callout }, color: { $0.inkSecondary })
        }
    }
}

private struct BarSlice: Identifiable {
    let id: String
    let day: String
    let value: Int
    let color: Color
}

private struct ActivityChart: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    let days: [ActivityDayUi]
    @State private var chosen: String?

    private func key(_ day: ActivityDayUi) -> String { "\(day.epochDay)" }

    var body: some View {
        let count = days.count
        // The y axis always starts at 0 and reaches at least 4: with no study all week the stubs would otherwise fill the chart and read
        // as seven full days.
        let peak = Double(max(days.map { Int($0.total) }.max() ?? 0, 4))
        let stub = peak * 0.04
        let marks: [BarSlice] = days.flatMap { day -> [BarSlice] in
            if day.total == 0 {
                return [BarSlice(id: "\(key(day))-none", day: key(day), value: 0, color: qh.colors.hairline)]
            }
            return [
                BarSlice(id: "\(key(day))-r", day: key(day), value: Int(day.reviewed), color: reviewedTone(qh.colors.gold)),
                BarSlice(id: "\(key(day))-n", day: key(day), value: Int(day.learned), color: qh.colors.primary),
            ]
        }
        let labelled: [String] = days.enumerated().compactMap { index, day in
            index % 2 == 0 || index == count - 1 ? key(day) : nil
        }
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            Chart {
                ForEach(marks) { mark in
                    BarMark(x: .value("day", mark.day), y: .value("count", mark.value == 0 ? stub : Double(mark.value)), width: .ratio(0.62))
                        .foregroundStyle(mark.color)
                        .cornerRadius(3)
                }
                if let chosen {
                    RuleMark(x: .value("day", chosen)).foregroundStyle(qh.colors.inkTertiary.opacity(0.5)).lineStyle(StrokeStyle(lineWidth: 1))
                }
            }
            .chartXSelection(value: $chosen)
            .chartYScale(domain: 0...peak)
            .chartYAxis(.hidden)
            .chartXAxis {
                AxisMarks(values: labelled) { value in
                    AxisValueLabel {
                        if let text = value.as(String.self), let day = days.first(where: { key($0) == text }) {
                            // A date under every bar, today's in the accent colour: «Сегодня» does not fit under a bar («Сег…»).
                            Text(label(day, today: false))
                                .qhText({ $0.label }, color: { day.epochDay == days.last?.epochDay ? $0.primary : $0.inkSecondary })
                        }
                    }
                }
            }
            .frame(height: 150)
            .accessibilityHidden(true)
            Text(chosenText ?? " ").qhText({ $0.callout }, color: { $0.inkSecondary }).frame(minHeight: 22, alignment: .leading)
                .accessibilityHidden(true)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.progress.activityTitle)
        .accessibilityValue(days.enumerated().map { "\(label($1, today: $0 == count - 1)): \(value($1))" }.joined(separator: ". "))
        .task(id: chosen) {
            guard chosen != nil else { return }
            try? await Task.sleep(for: .seconds(4.5))
            if !Task.isCancelled { chosen = nil }
        }
    }

    private var chosenText: String? {
        guard let chosen, let index = days.firstIndex(where: { key($0) == chosen }) else { return nil }
        let day = days[index]
        return "\(label(day, today: index == days.count - 1)) · \(value(day).replacingOccurrences(of: "\n", with: " · "))"
    }

    private func label(_ day: ActivityDayUi, today: Bool) -> String {
        if today { return copy.progress.today }
        let date = Date(timeIntervalSince1970: TimeInterval(day.epochDay) * 86_400)
        var calendar = Calendar(identifier: .gregorian); calendar.timeZone = TimeZone(identifier: "UTC") ?? .gmt
        let c = calendar.dateComponents([.day, .month], from: date)
        return copy.progress.date(day: Int32(c.day ?? 1), month: Int32(c.month ?? 1))
    }

    /// "New 3 · Reviewed 5", and on a line of its own "Listened: 2 passages" when the day has any (never part of the bar).
    private func value(_ day: ActivityDayUi) -> String {
        let p = copy.progress
        if day.listened <= 0 { return p.activityValue(learned: day.learned, reviewed: day.reviewed) }
        let study = day.total == 0 ? nil : p.activityValue(learned: day.learned, reviewed: day.reviewed)
        return [study, copy.listen.progressListened(count: day.listened)].compactMap { $0 }.joined(separator: "\n")
    }
}

// MARK: - Hard spots

/// «Трудные места»: the only entry to the drill. The rows say what they are («Аяты, где вы чаще ошибались»), each surah has a chip for
/// every hard ayah (a chip opens the reader there), and the action is «Тренировать». Without hard ayahs a calm line says so.
struct HardSpotsRows: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    let spots: [HardSpotUi]
    let onOpenAyah: (Int, Int) -> Void
    let onTrain: () -> Void
    @State private var expanded = false

    private let collapsedRows = 5

    var body: some View {
        let p = copy.progress
        if spots.isEmpty {
            VStack(alignment: .leading, spacing: 2) {
                Text(p.hardNoneTitle).qhText({ $0.title2 })
                Text(p.hardNoneBody).qhText({ $0.callout }, color: { $0.inkSecondary })
            }
        } else {
            let visible = expanded ? spots : Array(spots.prefix(collapsedRows))
            ForEach(visible, id: \.surah) { spot in
                HardSpotRow(spot: spot, onOpenAyah: onOpenAyah)
            }
            if spots.count > collapsedRows {
                Button { Track.tap("progress_toggle_expanded"); withQhAnimation(QhMotion.gentle) { expanded.toggle() } } label: {
                    Label(expanded ? p.hardLess : p.hardMore(n: Int32(spots.count - collapsedRows)),
                          systemImage: expanded ? "chevron.up" : "chevron.down")
                }
                .frame(minHeight: QhSpacing.minTouch)
            }
            QhButton(copy.drillCopy.tileTrain, fullWidth: true, action: onTrain)
        }
    }
}

private struct HardSpotRow: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    let spot: HardSpotUi
    let onOpenAyah: (Int, Int) -> Void
    private let maxChips = 12

    var body: some View {
        let p = copy.progress
        let ayahs = spot.ayahs.map { Int(truncating: $0) }
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            HStack(spacing: QhSpacing.x3) {
                SurahNumberBadge(number: Int(spot.surah), status: .notStarted)
                VStack(alignment: .leading, spacing: 0) {
                    Text(spot.name).qhText({ $0.title2 })
                    Text(p.hardCount(n: Int32(ayahs.count))).qhText({ $0.callout }, color: { $0.inkSecondary })
                }
            }
            ChipFlowLayout(spacing: QhSpacing.x2) {
                ForEach(Array(ayahs.prefix(maxChips)), id: \.self) { ayah in
                    QhChip(label: "\(ayah)", selected: false) { onOpenAyah(Int(spot.surah), ayah) }
                        .accessibilityLabel(p.hardAyahDescription(name: spot.name, ayah: Int32(ayah)))
                }
                if ayahs.count > maxChips {
                    Text("+\(ayahs.count - maxChips)").qhText({ $0.label }, color: { $0.inkSecondary })
                        .padding(.horizontal, QhSpacing.x2).padding(.vertical, QhSpacing.x2)
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.vertical, QhSpacing.x1)
    }
}

/// Wraps its children onto as many lines as they need.
struct ChipFlowLayout: Layout {
    var spacing: CGFloat = 8
    var lineSpacing: CGFloat = 0

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        arrange(width: proposal.width ?? .infinity, subviews: subviews).size
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        let result = arrange(width: bounds.width, subviews: subviews)
        for (i, origin) in result.origins.enumerated() {
            subviews[i].place(at: CGPoint(x: bounds.minX + origin.x, y: bounds.minY + origin.y), proposal: .unspecified)
        }
    }

    private func arrange(width: CGFloat, subviews: Subviews) -> (size: CGSize, origins: [CGPoint]) {
        var origins: [CGPoint] = []
        var x: CGFloat = 0, y: CGFloat = 0, rowHeight: CGFloat = 0, maxX: CGFloat = 0
        for s in subviews {
            let size = s.sizeThatFits(.unspecified)
            if x > 0, x + size.width > width { x = 0; y += rowHeight + lineSpacing; rowHeight = 0 }
            origins.append(CGPoint(x: x, y: y))
            x += size.width + spacing
            rowHeight = max(rowHeight, size.height)
            maxX = max(maxX, x - spacing)
        }
        return (CGSize(width: maxX, height: y + rowHeight), origins)
    }
}
