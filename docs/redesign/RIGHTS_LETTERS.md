# Письма о правах на данные (черновики, 26.11.2026)

Решение владельца 26.11.2026 (`APP_IMPROVEMENT_PLAN.md` §9, `APP_ROADMAP_2027.md` §8): письма готовлю я, отправляет владелец. Основание — `APP_IMPROVEMENT_PLAN.md` §2 и `APP_ROADMAP_2027.md` §7.

Перед отправкой:
- вставьте своё имя и адрес почты вместо `[...]`;
- адреса сверьте с разделом «Contact» на сайте каждого адресата — здесь указан только тот, что нашли в исследовании;
- ответы сохраните рядом с этим файлом: от них зависит, что можно включать в платную версию iOS.

Порядок отправки: 1 → 2 → 3 сейчас; 4 — только если оставляем alquran.cloud; 5 — когда дойдём до слово-за-словом.

| # | Кому | Зачем | Срочно |
|---|---|---|---|
| 1 | Quran Foundation | доступ к API: аудио, тайминги слов, значения слов в платном приложении; раскладка страниц мусхафа в приложении (`MUSHAF_LAYOUT_LICENSE.md`) | да — нужно до сборки с подпиской |
| 2 | QuranEnc | общее письмо `TRANSLATION_LETTERS.md` §1a (30.11.2026): 25 языков, своё зеркало, подписка, ошибки; заменяет §1 и дополнение ниже | да |
| 3 | Комплекс короля Фахда | шрифт и текст мусхафа без изменений в платном приложении; раскладка страниц мусхафа в приложении | да |
| 4 | alquran.cloud / islamic.network | только если решим не уходить с их аудио и таджвида | нет |
| 5 | Quran Academy | русское слово-за-словом | позже (P2) |

---

## 1. Quran Foundation

**Куда:** заявка на production-доступ через портал разработчиков (api-docs.quran.foundation) и письмо в их поддержку.

**Тема:** Production API access for a Quran memorization app with a subscription (iOS) and a free Android app

Assalamu alaykum,

I am the developer of Quran Hifz, an app that helps people memorize the Quran. It is free on Android. On iOS the core reading and memorization features are free, and an optional subscription ("Hifz+") adds voice recitation checking and other extras.

We would like to use the Quran Foundation API under your Developer Terms for:

1. Recitation audio from verses.quran.com, streamed in the app and downloaded by the user for offline listening, stored only in the app's private storage.
2. Word timing segments, to highlight the current word during playback.
3. Word-by-word meanings (English, Turkish), shown when the user taps a word.

We will credit Quran Foundation and the reciter next to the audio and on the app's Sources screen, we will not rehost the files or ship them inside the app, and we will follow the Content Sync rules for offline copies.

Could you please:
- grant production access for this use;
- confirm that a download started by the user (for example, "download this surah") counts as permitted offline use;
- tell us the exact attribution wording you prefer.

One more request, about the mushaf page layout. The app shows the 604 pages of the Madinah Mushaf (KFGQPC V1, 15 lines). Today it fetches each page from `verses/by_page` the first time it is opened, so a new user needs the internet before the pages work. We would like to ship only the line layout inside the app: for every ayah, how many words it has and which line each word is on. That is one text file of about 60 KB. It holds no Quran text, no glyph codes and no fonts. The words are drawn from the Uthmani text the app already ships, and nothing else is taken from the API. The file would only be used inside the app: no API of ours, no separate download, no public repository. We would credit Quran Foundation on the Sources screen.

Your Developer Terms say that Content Sync does not cover a build-time bundle. Could you please allow this one bundled file in writing, or tell us the way you prefer?

The app has no ads and no user accounts.

Thank you,
[Имя]
Quran Hifz — [адрес почты]

---

## 2. QuranEnc — дополнение к письму из `TRANSLATION_LETTERS.md` §1

Добавить в конец того письма перед подписью:

> We also plan to offer these QuranEnc editions for download inside the app, shown exactly as published with the source and version: kazakh_altai, kyrgyz_hakimov, indonesian_sabiq, urdu_junagarhi, azeri_musayev, and the Arabic tafsir arabic_mokhtasar. On iOS the app has an optional subscription for extra features (voice checking); translations themselves are available to every user. Please confirm this use is acceptable, and let us know if any of these editions is marked as a draft for evaluation and should not be offered yet.

---

## 3. Комплекс короля Фахда

**Куда:** info@qurancomplex.gov.sa (сверить на qurancomplex.gov.sa).

**Тема:** Use of the KFGQPC Uthmanic Hafs font and Madinah Mushaf text in a Quran memorization app

Assalamu alaykum,

I am the developer of Quran Hifz, a Quran memorization app for Android (free) and iOS (free with an optional subscription for extra features such as voice recitation checking).

The app displays the Quran with the KFGQPC Uthmanic Script Hafs font and the Madinah Mushaf page fonts, unmodified and not subset, and credits the King Fahd Glorious Quran Printing Complex on its Sources screen. The previous licence page on dm.qurancomplex.gov.sa allowed use in software; that page is no longer available.

Could you please confirm that we may continue to embed these fonts and the Mushaf text, unmodified, in the app, including the iOS version with a subscription? If you require specific attribution wording, we will use it.

We would also like to include the line layout of the 1405H Madinah Mushaf (15 lines, 604 pages) in the app, so that the pages open without the internet. The layout is only which word of each ayah stands on which line of which page. The words would be drawn from the Uthmani text, unchanged. May we include this layout in the app, with credit to the Complex?

Thank you,
[Имя]
Quran Hifz — [адрес почты]

---

## 4. alquran.cloud / islamic.network (только если остаёмся на их аудио и таджвиде)

**Куда:** раздел Contact на alquran.cloud.

**Тема:** Use of cdn.islamic.network audio and the quran-tajweed edition in an app with a subscription

Assalamu alaykum,

Quran Hifz (Android free; iOS free with an optional subscription for extra features) currently streams recitations from cdn.islamic.network and reads the quran-tajweed edition from api.alquran.cloud, with credit on the Sources screen. Your terms say recitations remain the reciters' copyright. Before we launch the subscription, could you tell us whether this use is acceptable for the reciters we use ([список из `Reciter.kt`]), and whether the quran-tajweed edition may be used in such an app?

Thank you,
[Имя]
Quran Hifz — [адрес почты]

---

## 5. Quran Academy (позже)

**Куда:** раздел Contact на quranacademy.org.

**Тема:** Russian word-by-word translation in a Quran memorization app

Assalamu alaykum,

Quran Hifz is a Quran memorization app (Android free; iOS free with an optional subscription). We would like to show your Russian word-by-word translation when a user taps a word, stored offline in the app and credited to Quran Academy with a link. Would you allow this use, and on what conditions?

Thank you,
[Имя]
Quran Hifz — [адрес почты]
