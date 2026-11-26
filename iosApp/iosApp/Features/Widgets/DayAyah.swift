import Foundation

/// The "Ayah of the day": one ayah per calendar day, the same for everyone on that day, chosen from a short list of single ayahs that fit
/// a widget (short and medium, widely known, calm in tone). Deterministic: the day number alone decides, so the app and the widget agree
/// and a day can be computed ahead of time (the app writes the next two weeks into the App Group).
enum DayAyah {
    struct Ref: Equatable, Hashable {
        let surah: Int
        let ayah: Int
    }

    static let refs: [Ref] = [
        (1, 5), (1, 6), (2, 45), (2, 152), (2, 153), (2, 186), (2, 201), (3, 8), (3, 139), (3, 173),
        (3, 200), (4, 28), (6, 162), (7, 56), (7, 199), (8, 46), (9, 51), (10, 62), (13, 28), (14, 7),
        (14, 40), (15, 99), (16, 128), (17, 9), (17, 80), (18, 10), (18, 46), (20, 25), (20, 114), (23, 118),
        (25, 74), (28, 24), (29, 69), (33, 41), (35, 10), (36, 58), (39, 10), (39, 53), (40, 60), (41, 34),
        (42, 43), (47, 7), (49, 10), (49, 13), (50, 16), (51, 56), (54, 17), (55, 13), (64, 11), (65, 3),
        (67, 2), (73, 4), (76, 9), (87, 14), (91, 9), (93, 3), (93, 5), (94, 5), (94, 6), (94, 7), (103, 3), (112, 1),
    ].map { Ref(surah: $0.0, ayah: $0.1) }

    /// Coprime with `refs.count`: consecutive days jump across the list, and every ayah comes once before any repeats.
    static let stride = 11

    /// The ayah of [epochDay] (days since 1 January 1970 of the person's calendar day).
    static func pick(epochDay: Int) -> Ref {
        let n = refs.count
        let day = ((epochDay % n) + n) % n
        return refs[(day * stride) % n]
    }

    /// The day number of [date] in [calendar]: the calendar day on the wall of the person, counted from 1970-01-01.
    static func epochDay(of date: Date = .now, calendar: Calendar = .current) -> Int {
        let parts = calendar.dateComponents([.year, .month, .day], from: date)
        var utc = Calendar(identifier: .gregorian)
        utc.timeZone = TimeZone(identifier: "UTC") ?? .gmt
        let midnight = utc.date(from: parts) ?? date
        return Int((midnight.timeIntervalSince1970 / 86_400).rounded(.down))
    }

    /// The local midnight that starts [epochDay].
    static func start(ofEpochDay epochDay: Int, calendar: Calendar = .current) -> Date {
        var utc = Calendar(identifier: .gregorian)
        utc.timeZone = TimeZone(identifier: "UTC") ?? .gmt
        let parts = utc.dateComponents([.year, .month, .day], from: Date(timeIntervalSince1970: TimeInterval(epochDay) * 86_400))
        return calendar.date(from: parts) ?? Date(timeIntervalSince1970: TimeInterval(epochDay) * 86_400)
    }
}
