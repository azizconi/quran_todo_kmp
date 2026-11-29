package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * UX26-F: the labelled actions of the reader, the mushaf zoom, the repeat state of the player, and the two voice features of the
 * reader ("Follow my reading" and "Check yourself by voice"). Shared with Android (package J). The texts with a value use `{n}` and
 * `{total}`.
 *
 * Voice is processed on the phone and never recorded or sent; the info line is the honest one of IOS_PRO_PLAN 6.6. The Tajik, Uzbek and
 * Turkish wording should be checked by a native speaker; Turkish says "döngü" for the audio loop ("tekrar" is the hifz review).
 */
@Immutable
data class ReaderVoiceCopy(
    // The labelled strip under the surah header and the same entries in the "..." menu
    val listenAction: String,
    val follow: String,
    /** The short label of the mushaf toolbar. */
    val followShort: String,
    val checkYourself: String,
    val pagesAction: String,
    val textAction: String,
    val feedFromPlace: String,
    val feedFromAyah: String,
    /** With the ellipsis: it opens a sheet. */
    val goToAyahMenu: String,
    // "Aa"
    val textAndFont: String,
    val arabicText: String,
    val smaller: String,
    val larger: String,
    // Player
    val repeatPattern: String,
    // Follow my reading
    val followIntro: String,
    val listeningPattern: String,
    val stop: String,
    val louder: String,
    val surahDone: String,
    val nextSurahAction: String,
    val followInfo: String,
    val followInfoLabel: String,
    /** The button of the panel after a call or a change of headphones took the microphone. */
    val resumeAction: String,
    // Check yourself by voice
    val markCorrect: String,
    /** Under the summary of a check with red words. */
    val redWordHint: String,
    val freePerDay: String,
    val paywallReason: String,
    // Mushaf zoom
    val zoomIn: String,
    val zoomOut: String,
    val zoomReset: String,
) {
    /** "Repeat 3 of 10". */
    fun repeatState(n: Int, total: Int): String = repeatPattern.replace("{n}", n.toString()).replace("{total}", total.toString())

    /** "Listening · ayah 255". */
    fun listening(ayah: Int): String = listeningPattern.replace("{n}", ayah.toString())
}

@Composable
fun rememberReaderVoiceCopy(language: AppLanguage = LocalAppLanguage.current): ReaderVoiceCopy =
    remember(language) { readerVoiceCopy(language) }

fun readerVoiceCopy(language: AppLanguage): ReaderVoiceCopy = when (language) {
    AppLanguage.RU -> ReaderVoiceCopy(
        listenAction = "Слушать", follow = "Следить за чтением", followShort = "Следить", checkYourself = "Проверьте себя",
        pagesAction = "Страницы", textAction = "Текст",
        feedFromPlace = "Смыслы с этого места", feedFromAyah = "Смыслы с этого аята", goToAyahMenu = "Перейти к аяту…",
        textAndFont = "Текст и шрифт…", arabicText = "Арабский текст", smaller = "Меньше", larger = "Больше",
        repeatPattern = "Повтор {n} из {total}",
        followIntro = "Вы читаете вслух, а подсветка идёт за вашим голосом.",
        listeningPattern = "Слушаю · аят {n}", stop = "Стоп", louder = "Не слышно? Читайте громче и ближе к телефону",
        surahDone = "Сура прочитана", nextSurahAction = "Следующая сура",
        followInfo = "Сверяет слова, а не таджвид. Лучше в тихой комнате. Не заменяет учителя.", followInfoLabel = "Как это работает",
        resumeAction = "Продолжить",
        redWordHint = "Слово красное, но вы прочитали его верно? Нажмите на него.",
        markCorrect = "Я прочитал верно", freePerDay = "1 раз в день бесплатно",
        paywallReason = "Проверьте себя голосом — 1 раз в день бесплатно",
        zoomIn = "Увеличить", zoomOut = "Уменьшить", zoomReset = "Вернуть масштаб",
    )
    AppLanguage.EN -> ReaderVoiceCopy(
        listenAction = "Listen", follow = "Follow my reading", followShort = "Follow", checkYourself = "Check yourself",
        pagesAction = "Pages", textAction = "Text",
        feedFromPlace = "Meanings from here", feedFromAyah = "Meanings from this ayah", goToAyahMenu = "Go to ayah…",
        textAndFont = "Text and font…", arabicText = "Arabic text", smaller = "Smaller", larger = "Larger",
        repeatPattern = "Repeat {n} of {total}",
        followIntro = "You read aloud and the highlight follows your voice.",
        listeningPattern = "Listening · ayah {n}", stop = "Stop", louder = "Can't hear you? Read louder and closer to the phone",
        surahDone = "Surah finished", nextSurahAction = "Next surah",
        followInfo = "It matches words, not tajweed. Best in a quiet room. It does not replace a teacher.", followInfoLabel = "How it works",
        resumeAction = "Continue",
        redWordHint = "A word is red but you read it right? Tap it.",
        markCorrect = "I read it right", freePerDay = "1 a day is free",
        paywallReason = "Check yourself by voice — 1 a day is free",
        zoomIn = "Zoom in", zoomOut = "Zoom out", zoomReset = "Reset zoom",
    )
    AppLanguage.TG -> ReaderVoiceCopy(
        listenAction = "Шунидан", follow = "Пайравӣ аз хондан", followShort = "Пайравӣ", checkYourself = "Худро санҷед",
        pagesAction = "Саҳифаҳо", textAction = "Матн",
        feedFromPlace = "Маъноҳо аз ин ҷо", feedFromAyah = "Маъноҳо аз ин оят", goToAyahMenu = "Гузариш ба оят…",
        textAndFont = "Матн ва ҳарфҳо…", arabicText = "Матни арабӣ", smaller = "Хурдтар", larger = "Калонтар",
        repeatPattern = "Такрор {n} аз {total}",
        followIntro = "Шумо бо овози баланд мехонед ва равшангардонӣ аз паси овози шумо меравад.",
        listeningPattern = "Гӯш мекунам · оят {n}", stop = "Қатъ", louder = "Садо намеояд? Баландтар ва наздиктар ба телефон хонед",
        surahDone = "Сура хонда шуд", nextSurahAction = "Сураи навбатӣ",
        followInfo = "Калимаҳоро муқоиса мекунад, на таҷвидро. Дар ҳуҷраи ором беҳтар аст. Муаллимро иваз намекунад.",
        followInfoLabel = "Чӣ тавр кор мекунад",
        resumeAction = "Давом додан",
        redWordHint = "Калима сурх аст, аммо шумо онро дуруст хондед? Онро пахш кунед.",
        markCorrect = "Ман дуруст хондам", freePerDay = "Рӯзе 1 бор ройгон",
        paywallReason = "Худро бо овоз санҷед — рӯзе 1 бор ройгон",
        zoomIn = "Калон кардан", zoomOut = "Хурд кардан", zoomReset = "Баргардонидани андоза",
    )
    AppLanguage.UZ -> ReaderVoiceCopy(
        listenAction = "Tinglash", follow = "O‘qishni kuzatish", followShort = "Kuzatish", checkYourself = "O‘zingizni tekshiring",
        pagesAction = "Sahifalar", textAction = "Matn",
        feedFromPlace = "Ma’nolar shu joydan", feedFromAyah = "Ma’nolar shu oyatdan", goToAyahMenu = "Oyatga o‘tish…",
        textAndFont = "Matn va shrift…", arabicText = "Arabcha matn", smaller = "Kichikroq", larger = "Kattaroq",
        repeatPattern = "Takror {n} / {total}",
        followIntro = "Siz ovoz chiqarib o‘qiysiz, ajratib ko‘rsatish ovozingiz ortidan boradi.",
        listeningPattern = "Tinglayapman · {n}-oyat", stop = "To‘xtatish", louder = "Eshitilmayaptimi? Balandroq va telefonga yaqinroq o‘qing",
        surahDone = "Sura o‘qib bo‘lindi", nextSurahAction = "Keyingi sura",
        followInfo = "So‘zlarni solishtiradi, tajvidni emas. Sokin xonada yaxshiroq. Ustozning o‘rnini bosmaydi.",
        followInfoLabel = "Qanday ishlaydi",
        resumeAction = "Davom etish",
        redWordHint = "So‘z qizil, lekin to‘g‘ri o‘qidingizmi? Uni bosing.",
        markCorrect = "To‘g‘ri o‘qidim", freePerDay = "Kuniga 1 marta bepul",
        paywallReason = "O‘zingizni ovoz bilan tekshiring — kuniga 1 marta bepul",
        zoomIn = "Kattalashtirish", zoomOut = "Kichraytirish", zoomReset = "Masshtabni qaytarish",
    )
    AppLanguage.TR -> ReaderVoiceCopy(
        listenAction = "Dinle", follow = "Okumayı izle", followShort = "İzle", checkYourself = "Kendinizi sınayın",
        pagesAction = "Sayfalar", textAction = "Metin",
        feedFromPlace = "Meâller buradan", feedFromAyah = "Meâller bu ayetten", goToAyahMenu = "Ayete git…",
        textAndFont = "Metin ve yazı tipi…", arabicText = "Arapça metin", smaller = "Daha küçük", larger = "Daha büyük",
        repeatPattern = "Döngü {n} / {total}",
        followIntro = "Siz sesli okursunuz, vurgu sesinizi izler.",
        listeningPattern = "Dinliyorum · ayet {n}", stop = "Durdur", louder = "Sesiniz duyulmuyor mu? Daha yüksek sesle ve telefona yakın okuyun",
        surahDone = "Sure okundu", nextSurahAction = "Sonraki sure",
        followInfo = "Kelimeleri karşılaştırır, tecvidi değil. Sessiz odada daha iyi. Hocanın yerini tutmaz.",
        followInfoLabel = "Nasıl çalışır",
        resumeAction = "Devam et",
        redWordHint = "Kelime kırmızı ama doğru okudunuz mu? Dokunun.",
        markCorrect = "Doğru okudum", freePerDay = "Günde 1 kez ücretsiz",
        paywallReason = "Kendinizi sesle sınayın — günde 1 kez ücretsiz",
        zoomIn = "Yakınlaştır", zoomOut = "Uzaklaştır", zoomReset = "Yakınlaştırmayı sıfırla",
    )
}
