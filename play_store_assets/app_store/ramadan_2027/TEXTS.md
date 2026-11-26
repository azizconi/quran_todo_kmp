# App Store к Рамадану 2027: тексты
Подготовлено 26.11.2026. Языки страницы в App Store сейчас: русский, английский, турецкий — тексты для них. Узбекский и таджикский — только для постов (их, по моим данным, нет среди языков App Store; если появятся — дополню).
Правила, которые соблюдены: лимиты Apple проверены скриптом; нет «бесплатно / без рекламы» и звёзд; тон спокойный, без «последний шанс». Даты Рамадана — по расчёту (1 Рамадана ≈ 8 февраля 2027); если начало сдвинется по луне, сдвиньте даты событий на день.
## Сроки

| Когда | Что | Где в App Store Connect |
|---|---|---|
| до 11 января (крайний 18-го) | Заявка на продвижение (§4) | Featuring Nominations |
| до 18 января | Событие 1 и страницы §2 на проверку | In-App Events; Custom Product Pages |
| 24 января | Событие 1 начинает показываться | автоматически по дате |
| 25 января | Сборка Рамадана с новыми ключевыми словами §3 | версия приложения |
| до 13 февраля | Событие 2 на проверку | In-App Events |
| 20 февраля | Событие 2 начинает показываться | автоматически |
| 13 марта | Вернуть обычный рекламный текст и ключевые слова | версия / Promotional Text |

## 1. События в App Store (In-App Events)

Лимиты: название 30, короткое описание 50, полное 120 символов. Событие длится не больше 31 дня; показывать заранее можно за 14 дней. Нужны картинки: карточка 1920×1080 и страница 1080×1920 — сделаю из макетов, когда будет готов экран Рамадана.

### Событие 1: План хифза на Рамадан
- Тип (badge): Special Event
- Идентификатор (Reference Name): `ramadan_plan`
- Начало: 7 февраля 2027, конец: 9 марта 2027; показывать с 24 января 2027
- Ссылка в приложение: `quranhifz://ramadan (пока нет — добавить в сборку Рамадана; запасная: quranhifz://khatm)`
- Доступ: без покупки (Apple не покажет отметку о покупке)
- Цель: привлечь новых и вернуть ушедших

| Язык | Название | Короткое описание | Полное описание |
|---|---|---|---|
| ru | План хифза на Рамадан (21) | Урок каждый день и хатм за месяц (32) | Выберите, сколько учить и читать в день. Урок готов, повторение приходит вовремя, хатм разбит на 30 ночей. (106) |
| en-US | Ramadan Hifz Plan (17) | A daily lesson and a khatm in one month (39) | Choose how much to memorize and read daily. Your lesson is ready, review comes on time, the khatm spans 30 nights. (114) |
| tr | Ramazan Hıfz Planı (18) | Her gün bir ders, bir ayda hatim (32) | Her gün ne kadar ezberleyip okuyacağınızı seçin. Ders hazır, tekrar zamanında gelir, hatim 30 geceye bölünür. (109) |

### Событие 2: Последние десять ночей
- Тип (badge): Special Event
- Идентификатор (Reference Name): `last_ten_nights`
- Начало: 27 февраля 2027, конец: 9 марта 2027; показывать с 20 февраля 2027
- Ссылка в приложение: `quranhifz://ramadan/nights (пока нет; запасная: quranhifz://ramadan)`
- Доступ: Hifz+ (Apple покажет, что нужна покупка)
- Цель: привлечь новых и вернуть ушедших

| Язык | Название | Короткое описание | Полное описание |
|---|---|---|---|
| ru | Последние десять ночей (22) | Аяты для ночей поиска Ляйлят аль-Кадр (37) | На каждую из десяти ночей — короткая подборка аятов с переводом и чтением. Слушайте, читайте, учите наизусть. (109) |
| en-US | The Last Ten Nights (19) | Ayahs for the nights of Laylat al-Qadr (38) | For each of the last ten nights, a short set of ayahs with translation and recitation. Listen, read, memorize. (110) |
| tr | Son On Gece (11) | Kadir Gecesi arayışı için ayetler (33) | Son on gecenin her biri için meal ve tilavetle kısa bir ayet seçkisi. Dinleyin, okuyun, ezberleyin. (99) |

## 2. Отдельные страницы в App Store (Custom Product Pages)

До 70 страниц, проверяются без обновления приложения. У каждой — свой рекламный текст (до 170), порядок и подписи скриншотов, ключевые слова, по которым она заменяет обычную страницу в поиске. Подписи скриншотов — для картинок, которые я сделаю из макетов.

### Рамадан (`ramadan`)

Когда: с 24 января по 12 марта 2027; ссылка — из рекламы и постов о Рамадане.

| Язык | Рекламный текст | Ключевые слова страницы |
|---|---|---|
| ru | Рамадан с Кораном: урок хифза каждый день, хатм за 30 ночей, таравих по мусхафу и подборки на последние десять ночей. Работает без интернета. (141) | рамадан, хатм, таравих |
| en-US | Ramadan with the Quran: a hifz lesson every day, a khatm over 30 nights, taraweeh on the mushaf and sets for the last ten nights. Works offline. (144) | ramadan, khatm, taraweeh |
| tr | Kur’an’la Ramazan: her gün hıfz dersi, 30 gecede hatim, mushaftan teravih ve son on gece için seçkiler. İnternetsiz çalışır. (124) | ramazan, hatim, teravih |

Подписи скриншотов по порядку:

| Язык | 1 | 2 | 3 | 4 | 5 |
|---|---|---|---|---|---|
| ru | План на Рамадан | Хатм за 30 ночей | Таравих по мусхафу | Урок готов каждый день | Последние десять ночей |
| en-US | Your Ramadan plan | A khatm in 30 nights | Taraweeh on the mushaf | A lesson ready every day | The last ten nights |
| tr | Ramazan planınız | 30 gecede hatim | Mushaftan teravih | Her gün hazır ders | Son on gece |

### Джуз Амма для начинающих (`juz_amma`)

Когда: постоянно; для запросов про короткие суры и детей.

| Язык | Рекламный текст | Ключевые слова страницы |
|---|---|---|
| ru | Начните с Джуз Амма: короткие суры по несколько аятов в день, чтец рядом, повторение само приходит в нужный день. (113) | джуз амма, сура, заучивание |
| en-US | Start with Juz Amma: short surahs a few ayahs a day, a reciter beside you, and review that comes on the right day. (114) | juz amma, memorize |
| tr | Amme cüzüyle başlayın: kısa sureler, günde birkaç ayet, yanınızda bir kâri ve tam zamanında gelen tekrar. (105) | amme cüzü, ezber, sure |

Подписи скриншотов по порядку:

| Язык | 1 | 2 | 3 | 4 |
|---|---|---|---|---|
| ru | Джуз Амма шаг за шагом | Послушайте и повторите | Повторение в нужный день | Прогресс по сурам |
| en-US | Juz Amma step by step | Listen and repeat | Review on the right day | Progress by surah |
| tr | Adım adım Amme cüzü | Dinleyin ve tekrarlayın | Tam zamanında tekrar | Sure sure ilerleme |

### Повторение для хафизов (`review`)

Когда: постоянно; для запросов про муразаа и манзиль.

| Язык | Рекламный текст | Ключевые слова страницы |
|---|---|---|
| ru | Для тех, кто уже знает наизусть: круг повторения манзиль, проверка себя по странице мусхафа и список трудных аятов. (115) | повторение, хафиз, мусхаф |
| en-US | For those who already know by heart: a manzil review circle, self-checks on the mushaf page and a list of your hard ayahs. (122) | murajaah, manzil, hafiz |
| tr | Ezberi olanlar için: menzil tekrar döngüsü, mushaf sayfasında kendini sınama ve zor ayetler listesi. (100) | tekrar, hafızlık, mushaf |

Подписи скриншотов по порядку:

| Язык | 1 | 2 | 3 | 4 |
|---|---|---|---|---|
| ru | Круг повторения | Проверьте себя по мусхафу | Трудные аяты | Отчёт для устаза |
| en-US | Your review circle | Check yourself on the mushaf | Your hard ayahs | A report for your teacher |
| tr | Tekrar döngüsü | Mushafta kendinizi sınayın | Zor ayetler | Hocanız için rapor |

## 3. Ключевые слова и рекламный текст на сезон

Ключевые слова меняются только с новой версией — положить в сборку Рамадана (25 января) и вернуть прежние после Ид. Рекламный текст меняется в любой момент. Все ключевые слова страниц §2 входят в этот список.

| Язык | keywords.txt на сезон (≤100) | Рекламный текст на сезон (≤170) |
|---|---|---|
| ru | `хифз,заучивание,хафиз,рамадан,хатм,таравих,мусхаф,джуз амма,повторение,таджвид,чтец,сура,аят` (92) | Рамадан с Кораном: урок хифза каждый день, хатм за 30 ночей, таравих по мусхафу. Работает без интернета. (104) |
| en-US | `memorize,hafiz,ramadan,khatm,taraweeh,tajweed,mushaf,juz amma,murajaah,manzil,koran,reciter` (91) | Ramadan with the Quran: a hifz lesson every day, a khatm over 30 nights, taraweeh on the mushaf. Works offline. (111) |
| tr | `hafızlık,ezber,ramazan,hatim,teravih,tecvid,mushaf,amme cüzü,tekrar,kâri,sure,ayet,kuran` (88) | Kur’an’la Ramazan: her gün hıfz dersi, 30 gecede hatim, mushaftan teravih. İnternetsiz çalışır. (95) |

## 4. Заявка на продвижение (Featuring Nomination)

App Store Connect → Featuring Nominations → Create. Подать до 11 января (крайний срок — за 3 недели до 8 февраля, то есть 18 января). Редакторы читают по-английски; прямо упомянуть языки и доступность — Apple учитывает их при отборе.

- **Тип:** New Content (если к этому времени вышла подписка и голосовая проверка — App Enhancements).
- **Дата публикации:** 25 января 2027 (сборка Рамадана); привязать событие 1.
- **Регионы:** Turkey, Kazakhstan, Uzbekistan, Kyrgyzstan, Tajikistan, Azerbaijan, Russia, United States, United Kingdom, Germany, France.

**Описание (вставить в поле description):**

> Quran Hifz helps Muslims memorize the Quran a little every day, built on the traditional sabaq, sabqi and manzil method: a ready daily lesson, review that comes back on the right day, and a self-check on the mushaf page. For Ramadan 2027 it adds a Ramadan plan — a daily hifz lesson together with a khatm split across 30 nights, taraweeh following on the mushaf, and short sets of ayahs for the last ten nights. Reading and lessons work offline, no account is needed, and the app is localized into Russian, English, Turkish, Uzbek and Tajik — languages most Quran apps leave out. The reader supports Dynamic Type and VoiceOver, and the mushaf has a focus mode that hides every control.

**Почему сейчас (поле «why now» / notes):**

> Ramadan begins around February 8, 2027, when Quran reading and memorization peak. The Ramadan plan and the "Ramadan Hifz Plan" In-App Event go live on January 25, two weeks ahead.

Перед отправкой проверить, что всё сказанное есть в сборке: экран Рамадана, хатм на 30 ночей, таравих по мусхафу, подборки десяти ночей. Если чего-то нет — убрать из текста.

## 5. Посты с промокодом (Telegram, Instagram, мечети)

С 1 февраля, когда в App Store включены `annual_ramadan` и промокод `RAMADAN2027`. Ссылку погашения промокода App Store Connect даёт на странице кода — вставить в конец поста.

| Язык | Текст |
|---|---|
| ru | Рамадан с Quran Hifz: урок хифза каждый день и хатм за 30 ночей. Hifz+ на первый год со скидкой 40% до Ид — промокод RAMADAN2027. |
| en | Ramadan with Quran Hifz: a hifz lesson every day and a khatm over 30 nights. Hifz+ for the first year at 40% off until Eid — code RAMADAN2027. |
| tr | Quran Hifz ile Ramazan: her gün hıfz dersi ve 30 gecede hatim. Hifz+ ilk yıl Bayram’a kadar %40 indirimli — kod RAMADAN2027. |
| uz | Quran Hifz bilan Ramazon: har kuni hifz darsi va 30 kechada xatm. Hifz+ birinchi yil hayitgacha 40% chegirma bilan — RAMADAN2027 promokodi. |
| tg | Рамазон бо Quran Hifz: ҳар рӯз дарси ҳифз ва хатм дар 30 шаб. Hifz+ соли аввал то Ид бо 40% тахфиф — рамзи RAMADAN2027. |

Промокод работает только в App Store (iPhone). Для Android — тот же пост без строки о Hifz+: там всё и так доступно.

## 6. Что нужно от сборки Рамадана

- Ссылки `quranhifz://ramadan` (экран Рамадана) и `quranhifz://ramadan/nights` (последние десять ночей) — без них Apple не примет события.
- Скриншоты для §2 — сделаю из сборки на симуляторе (6,9″ и 6,5″).
- Картинки событий 1920×1080 и 1080×1920 — сделаю из макетов Ramadan-Hub и «Последние десять ночей».
