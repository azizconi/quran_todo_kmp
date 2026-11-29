import ComposeApp

/// Words of the lesson screens that are iOS only (5 languages).
enum LessonText {
    /// The translation chip of the lesson: says what a tap does.
    static func translationChip(_ language: AppLanguage, on: Bool) -> String {
        on ? language.pick(ru: "Перевод: скрыть", en: "Translation: hide", tg: "Тарҷума: пинҳон", uz: "Tarjima: yashirish", tr: "Çeviri: gizle")
           : language.pick(ru: "Перевод: показать", en: "Translation: show", tg: "Тарҷума: нишон", uz: "Tarjima: ko‘rsatish", tr: "Çeviri: göster")
    }

    /// «Repeats per part: 3 / 5 / 10» in «My plan».
    static func repeatsPerPart(_ language: AppLanguage) -> String {
        language.pick(ru: "Повторов на часть", en: "Repeats per part", tg: "Такрор барои як қисм", uz: "Har bir qism uchun takror", tr: "Bölüm başına tekrar")
    }
}
