# Встроенная раскладка мусхафа: лицензия (2026-11-30)

Задача: чтобы режим «Страницы» работал сразу после установки, без интернета. Статус: **остановлено до решения владельца**. В приложение
пока ничего не вшито.

## Что нужно для рисования (проверено по коду)

- iOS (`MushafLayout.swift`) и Android (`PageLayout.kt`) рисуют слова встроенным текстом (`quran-uthmani.tsv`) шрифтом для чтения.
  Заголовки сур и басмалу они тоже рисуют этим шрифтом. Шрифт страницы KFGQPC V1 (`p{N}.ttf`) нужен только как запасной вариант
  для аята, у которого число слов в раскладке не совпало с текстом.
- Такой аят во всём Коране один: 37:130. В тексте «إِلْ يَاسِينَ» два слова, у quran.com одно. Остальные 6235 аятов совпадают,
  проверено на всех 604 страницах. Этот аят можно решить в коде: склеить два слова в одно. Шрифт тогда не нужен.
- Значит, нужна только раскладка, то есть сколько слов на какой строке. Компактный файл весит 61,6 КБ (сжатый в APK и IPA около 14 КБ, измерено на всех 604 страницах). Скрипт уже есть:
  `tools/mushaf_layout/build_mushaf_layout.py`. Он скачивает 604 ответа в свой кэш, всё проверяет и пишет
  `files/quran/mushaf_layout.txt`. Файл пока не создан.
- Если бы понадобились шрифты страниц, это 604 файла по 100–155 КБ, всего около 60–70 МБ. Для этой цели они не нужны.

## Лицензия: что сказано в источниках

**1. Quran Foundation (quran.com API), откуда сейчас берётся раскладка.** Условия для разработчиков:
https://api-docs.quran.foundation/legal/developer-terms/ (обновлены 2026-11-20).

- «Content» — это всё, что возвращает API, в том числе метаданные. Значит, `line_number` и `page_number` сюда входят.
- Хранить контент дольше недели запрещено. Исключения: путь Content Sync, файлы шрифтов и изображения мусхафа, аудио.
- Офлайн-копия разрешена только через Content Sync, с пересинхронизацией не реже раза в 7 дней. Content Sync прямо не разрешает
  «prepackaged database or build-time bundle».
- Распространять «raw API data» запрещено.
- **Вывод: вшить раскладку, взятую из API, условия запрещают.**
- Шрифты и изображения мусхафа можно вшить при четырёх условиях:
  - получены через их API или CDN;
  - есть действующий аккаунт Developer Console;
  - Quran Foundation указана в доступном месте;
  - шрифты распространяются только внутри приложения.
- Побочный вывод: сегодняшний кэш страниц на 48 МБ и «закреплённые» страницы в загрузках хранятся дольше недели. Это тоже
  расходится с новыми условиями.

**2. QUL (Tarteel), там та же раскладка «KFGQPC V1 layout (1405H print)».**

- Страница раскладки: https://qul.tarteel.ai/resources/mushaf-layout/15. На вкладке лицензии написано, что сведений об авторских
  правах на этот ресурс у них нет.
- Шрифт QPC V1 (https://qul.tarteel.ai/resources/font/238): на вкладке лицензии то же самое.
- FAQ (https://qul.tarteel.ai/faq) разрешает коммерческое использование вообще, но просит смотреть лицензию каждого ресурса.
  Лицензия MIT на GitHub касается кода, не данных.
- **Вывод: лицензия не ясна.**

**3. KFGQPC (Комплекс короля Фахда).** Официальные страницы с условиями сейчас отдают 404. Вторичные источники противоречат
друг другу:

- https://phabricator.wikimedia.org/T301871: бесплатное копирование и использование, в том числе коммерческое;
- https://scancode-licensedb.aboutcode.org/kfgqpc-uthmanic-script-hafs.LICENSE: без письменного разрешения нельзя воспроизводить
  и изменять.

Отдельных условий на данные раскладки нет. Прецедент: quran_android распространяется по GPL, данные там по лицензиям авторов,
чаще CC BY-NC-ND.

## Варианты для владельца

1. **Запросить письменное разрешение.** У Quran Foundation (developers@quran.com / Developer Console) или у KFGQPC на встроенную
   раскладку V1. После ответа: запустить скрипт, вшить 61,6 КБ, убрать загрузку страниц из «Загрузок».
2. **Content Sync от Quran Foundation.** Это законный путь: офлайн-копия при первом запуске и обновление раз в 7 дней. Но
   интернет при первом запуске всё равно нужен один раз, а в приложение данные не встроены.
3. **Оставить как есть,** то есть брать из сети и кэшировать. Тогда кэш стоит привести к правилу «не дольше недели».

## Решение владельца (2026-11-30)

Владелец выбрал первый вариант, просить письменное разрешение, и параллельно второй (Content Sync). Вопрос о раскладке добавлен в готовые черновики писем:
`RIGHTS_LETTERS.md`, §1 (Quran Foundation) и §3 (Комплекс короля Фахда). Отправляет владелец. Пока ответа нет, раскладка не
вшивается, и мусхаф, как раньше, берёт страницы из сети. Когда придёт разрешение:

1. Сохранить ответ рядом с письмами.
2. ~~Решить 37:130 в коде~~: сделано, `MushafViewModel.LayoutJoins`. Скрипт учитывает то же исключение и проходит на всех 604 страницах.
3. Запустить `tools/mushaf_layout/build_mushaf_layout.py`.
4. Перевести провайдер на встроенный файл, убрать из «Загрузок» страницы мусхафа и их строки на 5 языках.
5. Указать источник на экране «Источники».

### Content Sync: что нужно от владельца

Content Sync выдаёт данные только по токену OAuth client_credentials. Сделать его прямо в приложении нельзя, это сказано в
документации QF (https://api-docs.quran.foundation/docs/quickstart/): мобильное приложение не должно хранить client secret, а новое
мобильное приложение вообще не получает scope content. Поэтому нужно:

1. Аккаунт Developer Console со scope content (или `content.quran.read`).
2. Свой небольшой сервер-посредник, который хранит секрет и выдаёт приложению токен. В коде для него уже оставлено место:
   `TODO(token proxy)` в `QuranHifzApp.swift`.

Раскладка приходит снимком `GET /content/api/v4/resources/snapshots/mushafs/{id}`. Обновлять её нужно раз в 7 дней через
`resources/sync`. Без связи приложение может и дальше показывать последнюю копию, это прямо разрешено условиями.

---

## Письмо о встроенной раскладке (черновик, отправляет владелец)

Оба письма в одном тексте; их можно отправить отдельно, это тот же вопрос, что в `RIGHTS_LETTERS.md` §1 и §3. Перед отправкой
вписать имя и почту вместо `[...]` и сверить адреса на сайтах.

**Кому:**
- Quran Foundation: через Developer Console или developers@quran.com (адрес сверить на api-docs.quran.foundation).
- Комплекс короля Фахда: info@qurancomplex.gov.sa (сверить на qurancomplex.gov.sa).

### English

**Subject:** Permission to include the Madinah Mushaf line layout (about 62 KB) in a Quran memorization app

Assalamu alaykum,

I am the developer of Quran Hifz, an app that helps people memorize the Quran. The Android app is free. On iOS, reading and
memorizing are free, and an optional subscription adds extras such as voice recitation checking.

The app shows the 604 pages of the Madinah Mushaf (King Fahd Complex, Hafs, 1405H print, 15 lines). Today it downloads each page
the first time it is opened, so a new user needs the internet before the pages work. We would like the pages to work right after
installation, offline.

For that we would like to include only the line layout in the app: for every ayah, how many words it has and on which line of
which page each word stands. This is one text file of about 62 KB. It contains no Quran text, no glyph codes and no fonts. The
words are drawn from the Uthmani text the app already ships, unchanged. We never edit the Quran text.

The file would be used only inside the app: not offered as a separate download, not served through any API of ours, and not
published in a public repository. We would credit you on the app's Sources screen with the wording you prefer.

Could you please let us know in writing whether we may include this layout in the app, on both Android and iOS (including the
version with a subscription)? If you prefer another way, for example a specific file or release you publish, we will follow it.

Thank you,
[Name]
Quran Hifz — [e-mail]

### Русский (для владельца; по смыслу то же, что английский текст)

**Тема:** Разрешение включить в приложение для заучивания Корана раскладку строк Мединского мусхафа (около 62 КБ)

Ассаляму алейкум,

я разработчик Quran Hifz, приложения, которое помогает заучивать Коран. На Android приложение бесплатное. На iOS чтение и
заучивание тоже бесплатны, а необязательная подписка добавляет дополнительные функции, например проверку чтения голосом.

Приложение показывает 604 страницы Мединского мусхафа (Комплекс короля Фахда, хафс, издание 1405 г. х., 15 строк). Сейчас каждая
страница скачивается при первом открытии, поэтому новому пользователю сначала нужен интернет. Мы хотим, чтобы страницы работали
сразу после установки и без сети.

Для этого мы хотим включить в приложение только раскладку строк: для каждого аята — сколько в нём слов и на какой строке какой
страницы стоит каждое слово. Это один текстовый файл, около 62 КБ. В нём нет ни текста Корана, ни кодов глифов, ни шрифтов. Слова
рисуются из уже встроенного османского текста, без изменений. Текст Корана мы никогда не меняем.

Файл используется только внутри приложения: его нельзя скачать отдельно, он не раздаётся через наш API и не лежит в открытом
репозитории. Авторство укажем на экране «Источники» в той форме, которую вы предпочтёте.

Пожалуйста, сообщите письменно, можем ли мы включить эту раскладку в приложение на Android и iOS, в том числе в версию с подпиской.
Если вы предпочитаете другой способ, например определённый файл или выпуск, который вы публикуете, мы будем следовать ему.

Спасибо,
[Имя]
Quran Hifz — [почта]
