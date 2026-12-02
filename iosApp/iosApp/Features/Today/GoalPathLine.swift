import ComposeApp
import SwiftUI

/// Where an edit was made, for the `source` of the analytics events (phase 4).
enum TodayPlace {
    static let edit = "edit"
    static let menu = "menu"
    static let sheet = "sheet"
    static let empty = "empty"
    static let myGoals = "my_goals"
    static let goalsSheet = "goals_sheet"
    static let tip = "tip"
}

/// A link a path line may bring: the reading plan (no khatm yet) or "My plan" (no plan yet).
enum GoalPathLink {
    case makeKhatm
    case makePlan
}

struct GoalPathText {
    let line: String
    let link: GoalPathLink?
}

extension Copy {
    /// The way of [goal] as one line, from the `GoalPathUi` the Kotlin view model computed. nil while the path is not there yet.
    func pathText(goal: Goal, ui: TodayUi_) -> GoalPathText? {
        guard let path = ui.paths[goal] else { return nil }
        let t = today
        switch onEnum(of: path) {
        case let .khatm(p):
            return GoalPathText(line: t.pathKhatm(pagesLeft: p.pagesLeft, daysLeft: p.daysLeft), link: nil)
        case let .wholeQuran(p):
            return GoalPathText(line: t.pathWholeQuran(daysAtPace: p.daysAtPace, pagesPerDay: ui.goals.pages), link: .makeKhatm)
        case let .meaning(p):
            return GoalPathText(line: t.pathMeaning(percent: p.percent), link: nil)
        case let .memorize(p):
            let day = (p.finishEpochDay ?? p.targetEpochDay).map { plan.dateLabel(epochDay: $0.int32Value, today: ui.today) }
            return GoalPathText(line: t.pathMemorize(covered: p.covered, total: p.total, date: day), link: nil)
        case .noPlan:
            return GoalPathText(line: t.pathNoPlan, link: .makePlan)
        }
    }

    /// "Read: 2 p." / "Meaning: 5 ayahs" / "Learn: 6 min" of the current measure.
    func measureText(goal: Goal, ui: TodayUi_) -> String {
        let value: Int32
        switch goal {
        case .read: value = ui.goals.pages
        case .meaning: value = ui.goals.ayahs
        case .memorize: value = ui.memorize.minutes
        }
        return today.measureLine(goal: goal, value: value)
    }
}
