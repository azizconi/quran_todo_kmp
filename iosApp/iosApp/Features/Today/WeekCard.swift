import ComposeApp
import SwiftUI

/// «Неделя»: the streak and seven circles for the last seven days ending today (TODAY_V2_PLAN §4).
struct WeekCard: View {
    let week: WeekUi

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        let c = copy.today
        let streak = Int32(week.streak)
        let days = Array(week.days)
        VStack(alignment: .leading, spacing: QhSpacing.x3) {
            HStack(alignment: .firstTextBaseline) {
                Text(streak > 0 ? c.streakDays(days: streak) : c.weekTitle).qhText({ $0.title2 }).fixedSize(horizontal: false, vertical: true)
                    .accessibilityAddTraits(.isHeader)
                Spacer(minLength: QhSpacing.x2)
                if streak > 0 { Text(c.weekTitle).qhText({ $0.callout }, color: { $0.inkSecondary }) }
            }
            HStack(spacing: 0) {
                ForEach(Array(days.enumerated()), id: \.offset) { _, day in
                    WeekDot(day: day).frame(maxWidth: .infinity)
                }
            }
        }
        .padding(EdgeInsets(top: 14, leading: 16, bottom: 14, trailing: 16))
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(qh.colors.surface, in: MockCard.shape)
        .accessibilityElement(children: .contain)
    }
}

private struct WeekDot: View {
    let day: WeekDayUi
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @State private var shown: Double = 0

    var body: some View {
        let fraction = Double(day.fraction)
        VStack(spacing: 6) {
            ZStack {
                if day.done {
                    Circle().fill(qh.colors.primary)
                    Image(systemName: "checkmark").font(.system(size: 13, weight: .bold)).foregroundStyle(qh.colors.onPrimary)
                } else if day.isToday {
                    if fraction > 0 {
                        Circle().strokeBorder(qh.colors.surfaceMuted, lineWidth: 3)
                        Circle().trim(from: 0, to: shown).rotation(.degrees(-90))
                            .stroke(qh.colors.primary, style: StrokeStyle(lineWidth: 3, lineCap: .round)).padding(1.5)
                    } else {
                        Circle().strokeBorder(qh.colors.inkTertiary.opacity(0.6), style: StrokeStyle(lineWidth: 2, dash: [3, 3]))
                    }
                } else {
                    Circle().fill(qh.colors.surfaceMuted)
                }
            }
            .frame(width: 32, height: 32)
            Text(copy.today.weekdayInitial(weekday: Int32(day.weekday)))
                .font(.system(size: 12, weight: day.isToday ? .bold : .regular))
                .foregroundStyle(day.isToday ? qh.colors.primary : qh.colors.inkSecondary)
        }
        .onAppear { withQhAnimation(QhMotion.gentle) { shown = fraction } }
        .onChange(of: day.fraction) { _, now in withQhAnimation(QhMotion.snappy) { shown = Double(now) } }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.today.weekDayDescription(weekday: Int32(day.weekday), done: day.done, today: day.isToday))
    }
}
