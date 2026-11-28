package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/** One row of the first step: a short title and one line under it. */
@Immutable
class UpdateChangeLine(val title: String, val body: String)

/**
 * The words of the welcome for people who updated (phase 5, A): four steps. The names of the goals and the measures come from
 * [OnboardingCopy] (the same steps are reused); the consent line is [ConsentCopy]. The Tajik, Uzbek and Turkish lines are to be checked
 * by native speakers.
 */
@Immutable
class UpdateWelcomeCopy(
    // Step 1: what changed
    val changesTitle: String,
    val changesLines: List<UpdateChangeLine>,
    // Step 2: goals and measures
    val goalsTitle: String,
    val goalsHint: String,
    /** Shown when "Memorize" is turned off: the cards go away, the plan stays. */
    val keepPlanNote: String,
    // Step 3: the screen
    val screenTitle: String,
    val mainTabLabel: String,
    val tabToday: String,
    val tabQuran: String,
    val showToday: String,
    // Step 4: ready
    val readyTitle: String,
    val readyHint: String,
    /** Pattern with `{name}`: "The translation is now “…”". */
    private val translationNowFormat: String,
    /** Pattern with `{name}`: the button "Keep “…”". */
    private val keepPreviousFormat: String,
    // Buttons
    val next: String,
    val done: String,
    /** "Keep as it is": on every step; closing the welcome means the same. */
    val keepAsIs: String,
    private val stepOfFormat: String,
) {
    fun translationNow(name: String): String = translationNowFormat.replace("{name}", name)

    fun keepPrevious(name: String): String = keepPreviousFormat.replace("{name}", name)

    /** What a screen reader says for the progress: "Step 2 of 4". */
    fun stepOf(step: Int, total: Int): String = stepOfFormat.replace("{n}", step.toString()).replace("{total}", total.toString())
}

@Composable
fun rememberUpdateWelcomeCopy(language: AppLanguage = LocalAppLanguage.current): UpdateWelcomeCopy =
    remember(language) { updateWelcomeCopy(language) }

fun updateWelcomeCopy(language: AppLanguage): UpdateWelcomeCopy = when (language) {
    AppLanguage.RU -> UpdateWelcomeCopy(
        changesTitle = "Что изменилось",
        changesLines = listOf(
            UpdateChangeLine("Три вкладки", "Сегодня, Коран и Настройки: всё нужное под рукой"),
            UpdateChangeLine("«Сегодня» — ваш экран", "Карточки, которые вы выбираете сами"),
            UpdateChangeLine("«Листать»", "Аяты с переводом подряд, одним движением"),
        ),
        goalsTitle = "Что вы делаете с Кораном?",
        goalsHint = "Мы заполнили это по тому, как вы пользовались приложением. Измените, если нужно.",
        keepPlanNote = "Если снять «Учить», карточки заучивания уйдут, а ваш план останется.",
        screenTitle = "Ваш экран",
        mainTabLabel = "Главная вкладка",
        tabToday = "Сегодня",
        tabQuran = "Коран",
        showToday = "Показывать «Сегодня»",
        readyTitle = "Всё готово",
        readyHint = "Вот как будет выглядеть ваш экран.",
        translationNowFormat = "Перевод теперь: «{name}»",
        keepPreviousFormat = "Оставить «{name}»",
        next = "Дальше",
        done = "Готово",
        keepAsIs = "Оставить как есть",
        stepOfFormat = "Шаг {n} из {total}",
    )

    AppLanguage.EN -> UpdateWelcomeCopy(
        changesTitle = "What’s changed",
        changesLines = listOf(
            UpdateChangeLine("Three tabs", "Today, the Quran and Settings: everything within reach"),
            UpdateChangeLine("“Today” is your screen", "Cards that you choose yourself"),
            UpdateChangeLine("“Scroll”", "Ayahs with translation, one after another"),
        ),
        goalsTitle = "What do you do with the Quran?",
        goalsHint = "We filled this in from the way you used the app. Change it if you like.",
        keepPlanNote = "If you turn off “Memorize”, its cards go away and your plan stays.",
        screenTitle = "Your screen",
        mainTabLabel = "Main tab",
        tabToday = "Today",
        tabQuran = "Quran",
        showToday = "Show “Today”",
        readyTitle = "All set",
        readyHint = "This is how your screen will look.",
        translationNowFormat = "The translation is now “{name}”",
        keepPreviousFormat = "Keep “{name}”",
        next = "Next",
        done = "Done",
        keepAsIs = "Keep as it is",
        stepOfFormat = "Step {n} of {total}",
    )

    AppLanguage.TG -> UpdateWelcomeCopy(
        changesTitle = "Чӣ тағйир ёфт",
        changesLines = listOf(
            UpdateChangeLine("Се варақ", "Имрӯз, Қуръон ва Танзимот: ҳама чиз дар дасти шумо"),
            UpdateChangeLine("«Имрӯз» — экрани шумо", "Кортҳое, ки худатон интихоб мекунед"),
            UpdateChangeLine("«Варақ задан»", "Оятҳо бо тарҷума пай дар пай"),
        ),
        goalsTitle = "Бо Қуръон чӣ кор мекунед?",
        goalsHint = "Мо инро аз рӯи тарзи истифодаи шумо пур кардем. Агар лозим бошад, тағйир диҳед.",
        keepPlanNote = "Агар «Аз ёд кардан»-ро хомӯш кунед, кортҳои он нест мешаванд, аммо нақшаи шумо мемонад.",
        screenTitle = "Экрани шумо",
        mainTabLabel = "Варақи асосӣ",
        tabToday = "Имрӯз",
        tabQuran = "Қуръон",
        showToday = "Нишон додани «Имрӯз»",
        readyTitle = "Ҳама тайёр аст",
        readyHint = "Экрани шумо чунин мешавад.",
        translationNowFormat = "Акнун тарҷума: «{name}»",
        keepPreviousFormat = "Нигоҳ доштани «{name}»",
        next = "Давом",
        done = "Тайёр",
        keepAsIs = "Монданаш ҳамин тавр",
        stepOfFormat = "Қадами {n} аз {total}",
    )

    AppLanguage.UZ -> UpdateWelcomeCopy(
        changesTitle = "Nima o‘zgardi",
        changesLines = listOf(
            UpdateChangeLine("Uchta bo‘lim", "Bugun, Qur’on va Sozlamalar: hammasi qo‘l ostida"),
            UpdateChangeLine("«Bugun» — sizning ekraningiz", "O‘zingiz tanlaydigan kartochkalar"),
            UpdateChangeLine("«Varaqlash»", "Oyatlar tarjimasi bilan ketma-ket"),
        ),
        goalsTitle = "Qur’on bilan nima qilasiz?",
        goalsHint = "Buni ilovadan qanday foydalanganingizga qarab to‘ldirdik. Kerak bo‘lsa, o‘zgartiring.",
        keepPlanNote = "«Yodlash»ni o‘chirsangiz, uning kartochkalari yo‘qoladi, rejangiz esa qoladi.",
        screenTitle = "Sizning ekraningiz",
        mainTabLabel = "Asosiy bo‘lim",
        tabToday = "Bugun",
        tabQuran = "Qur’on",
        showToday = "«Bugun»ni ko‘rsatish",
        readyTitle = "Hammasi tayyor",
        readyHint = "Ekraningiz shunday ko‘rinadi.",
        translationNowFormat = "Endi tarjima: «{name}»",
        keepPreviousFormat = "«{name}»ni qoldirish",
        next = "Keyingisi",
        done = "Tayyor",
        keepAsIs = "Shundayligicha qoldirish",
        stepOfFormat = "{n}-qadam, jami {total}",
    )

    AppLanguage.TR -> UpdateWelcomeCopy(
        changesTitle = "Neler değişti",
        changesLines = listOf(
            UpdateChangeLine("Üç sekme", "Bugün, Kur’an ve Ayarlar: her şey elinizin altında"),
            UpdateChangeLine("«Bugün» sizin ekranınız", "Kendinizin seçtiği kartlar"),
            UpdateChangeLine("«Kaydır»", "Ayetler mealiyle art arda"),
        ),
        goalsTitle = "Kur’an ile ne yapıyorsunuz?",
        goalsHint = "Bunu uygulamayı nasıl kullandığınıza göre doldurduk. İsterseniz değiştirin.",
        keepPlanNote = "«Ezberle»yi kapatırsanız kartları kalkar, planınız kalır.",
        screenTitle = "Ekranınız",
        mainTabLabel = "Ana sekme",
        tabToday = "Bugün",
        tabQuran = "Kur’an",
        showToday = "«Bugün»ü göster",
        readyTitle = "Hepsi hazır",
        readyHint = "Ekranınız böyle görünecek.",
        translationNowFormat = "Meal artık «{name}»",
        keepPreviousFormat = "«{name}» kalsın",
        next = "İleri",
        done = "Bitti",
        keepAsIs = "Olduğu gibi bırak",
        stepOfFormat = "Adım {n} / {total}",
    )
}
