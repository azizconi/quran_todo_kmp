import ComposeApp

/// Temporary local stand-ins for `TodayCopy` members the Kotlin side adds in parallel. At merge the `pending_` names are swapped for the real
/// ones (`meaningProgress`, `makePlan`, `lessonCardTitle`, `goalsRowSummary`, `tabsPreviewCaption`) and this file is deleted.
extension TodayCopy {
    func pending_meaningProgress(seen: Int32, target: Int32) -> String { "Просмотрено \(seen) из \(target) аятов" }
    var pending_makePlan: String { "Составить план" }
    var pending_lessonCardTitle: String { "Урок на сегодня" }
    func pending_goalsRowSummary(goals: String, todayFirst: Bool, todayVisible: Bool) -> String {
        todayVisible ? "\(goals) · \(todayFirst ? "Сегодня первой" : "Коран первой")" : goals
    }
    var pending_tabsPreviewCaption: String { "Так будет выглядеть нижняя панель" }
}
