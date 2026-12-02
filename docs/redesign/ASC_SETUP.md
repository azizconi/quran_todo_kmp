# Подписка Hifz+: что нажать в App Store Connect и RevenueCat (26.11.2026)

Всё, что ниже, требует входа в ваш аккаунт Apple, принятия соглашений или банковских данных, поэтому делаете вы. Значения уже выбраны и согласованы (`APP_IMPROVEMENT_PLAN.md` §3–4, §9; `WAVE1_TASKS.md`). Идентификаторы совпадают с тем, что ждёт код волны 1 — не меняйте их.

Займёт около полутора часов. Срок — **до 10 декабря**, чтобы 14-го отправить сборку.

## Шаг 1. Соглашения и комиссия (15 минут)

1. App Store Connect → **Business** (Agreements, Tax, and Banking) → **Paid Apps** — принять соглашение, заполнить банк и налоговую форму. Без этого продавать нельзя.
2. **Программа малого бизнеса** (комиссия 15% вместо 30%): https://developer.apple.com/app-store/small-business-program/ → Enroll. Подать до первой продажи.
3. **CarPlay** (необязательно сейчас, но одобрение долгое): https://developer.apple.com/contact/carplay/ → тип «Audio». Текст для поля описания:

   > Quran Hifz is a Quran memorization and listening app. It plays recitations surah by surah with repeat and pause settings, and continues the user's current lesson. We would like a CarPlay audio app with a list of surahs and recent lessons and the Now Playing screen.

## Шаг 2. Продукты в App Store Connect (40 минут)

Приложение → **Monetization → Subscriptions**.

1. Создать **группу подписок**: Reference Name `Hifz+`. Отображаемое имя группы во всех 5 языках — `Hifz+`.
2. В группе создать три подписки:

| Product ID | Reference Name | Срок | Цена (база — США) | Вводное предложение | Семейный доступ |
|---|---|---|---|---|---|
| `hifz_plus_annual` | Hifz+ Annual | 1 год | $59.99 | Free Trial, 7 дней, все страны, без даты окончания | **выключен** |
| `hifz_plus_monthly` | Hifz+ Monthly | 1 месяц | $9.99 | нет | **выключен** |
| `annual_ramadan` | Hifz+ Annual Ramadan | 1 год | $59.99 | Pay Up Front, 1 год, $35.99, все страны, без даты окончания (показывается только в Рамадан через RevenueCat) | **выключен** |

3. **Monetization → In-App Purchases** → Non-Consumable:

| Product ID | Reference Name | Цена | Семейный доступ |
|---|---|---|---|
| `hifz_plus_lifetime` | Hifz+ Lifetime | $149.99 | **включить** (выключить потом нельзя — это и задумано) |

4. **Цены по странам.** У каждого продукта: Subscription Prices (или Price Schedule) → после выбора цены США открыть список стран и **вручную** поставить эти (ближайшая ступень Apple):

| Страна | Год | Месяц | Навсегда | Рамадан (вводная цена `annual_ramadan`) |
|---|---|---|---|---|
| Турция | ₺1 499,99 | ₺199,99 | ₺3 999,99 | ₺899,99 |
| Казахстан | 14 990 ₸ | 2 490 ₸ | 39 990 ₸ | 8 990 ₸ |
| Узбекистан, Таджикистан, Кыргызстан, Азербайджан, Туркменистан | $24.99 | $3.99 | $69.99 | $14.99 |
| Египет | EGP 1 299,99 | EGP 199,99 | EGP 3 499,99 | EGP 799,99 |
| Индонезия | Rp 399 000 | Rp 59 000 | Rp 999 000 | Rp 239 000 |
| Пакистан | Rs 5 900 | Rs 899 | Rs 14 900 | Rs 3 500 |
| Россия | 2 490 ₽ | 399 ₽ | 6 990 ₽ | 1 490 ₽ |

   Базовая цена `annual_ramadan` в этих странах — как у `hifz_plus_annual`. Остальные страны оставить как Apple посчитал автоматически.

5. **Локализация** каждого продукта (Display Name ≤ 35, Description ≤ 55 символов):

| Язык | Год | Месяц | Навсегда | Рамадан | Описание (одно для всех) |
|---|---|---|---|---|---|
| Русский | Hifz+ · год | Hifz+ · месяц | Hifz+ · навсегда | Hifz+ · год Рамадана | Проверка голосом и всё для заучивания |
| English | Hifz+ · Year | Hifz+ · Month | Hifz+ · Lifetime | Hifz+ · Ramadan Year | Voice checking and tools for memorizing |
| Türkçe | Hifz+ · Yıllık | Hifz+ · Aylık | Hifz+ · Ömür boyu | Hifz+ · Ramazan yılı | Sesli kontrol ve ezber araçları |
| Oʻzbek | Hifz+ · yillik | Hifz+ · oylik | Hifz+ · umrbod | Hifz+ · Ramazon yili | Ovozli tekshiruv va yodlash vositalari |
| Тоҷикӣ | Hifz+ · солона | Hifz+ · моҳона | Hifz+ · абадӣ | Hifz+ · соли Рамазон | Санҷиш бо овоз ва асбобҳои ҳифз |

6. **Скриншот для проверки** у каждого продукта (Review Information) — снимок страницы покупки. Его сделаю из сборки волны 1 и положу в `play_store_assets/app_store/iap/`; загрузите при отправке сборки.

## Шаг 3. Ключ для покупок (5 минут)

App Store Connect → **Users and Access → Integrations → In-App Purchase** → Generate. Скачать `.p8` (скачивается один раз), записать **Key ID** и **Issuer ID**. Файл никому не пересылать в чате и не класть в репозиторий.

## Шаг 4. RevenueCat (25 минут)

1. https://app.revenuecat.com → New Project `Quran Hifz` → Add App → **App Store**, Bundle ID `tj.app.quran-todo`.
2. В настройках приложения загрузить `.p8`, ввести Key ID и Issuer ID. Там же скопировать URL **App Store Server Notifications** и вставить его в App Store Connect → приложение → App Information → App Store Server Notifications (Production и Sandbox, версия 2).
3. **Products** → Import → выбрать все четыре.
4. **Entitlements** → New → identifier `hifz_plus` → прикрепить все четыре продукта.
5. **Offerings:**
   - `default` (сделать текущим): пакеты Annual → `hifz_plus_annual`, Monthly → `hifz_plus_monthly`, Lifetime → `hifz_plus_lifetime`.
   - `ramadan`: Annual → `annual_ramadan`, Monthly → `hifz_plus_monthly`, Lifetime → `hifz_plus_lifetime`, и custom-пакет `annual_trial` → `hifz_plus_annual`.
6. **Показ в Рамадан:** если в тарифе RevenueCat есть Targeting — правило «Offering `ramadan`» с 1 февраля 2027 00:00 UTC до 12 марта 2027 23:59 UTC. Если нет — 1 февраля вручную сделать `ramadan` текущим, 12 марта вернуть `default`.
7. **API Keys** → скопировать **публичный** ключ App Store (начинается с `appl_`). Вставить в свой локальный файл `iosApp/Configuration/Secrets.xcconfig` строкой `REVENUECAT_API_KEY = appl_…` (файл не попадает в git). Мне ключ не присылайте — достаточно сказать «ключ на месте».

## Шаг 5. В январе (я напомню)

- Промокод `RAMADAN2027`: Subscriptions → `annual_ramadan` → Offer Codes → Custom Code, для новых и бывших подписчиков, до 25 000 активаций, срок до 12 марта.
- Промо-предложение для тех, кто пробовал и не купил: `hifz_plus_annual` → Promotional Offers → Pay Up Front, 1 год, $35.99 (идентификатор `ramadan_returning`).
- События App Store и страницы по языкам — тексты подготовлю к 11 января.

## Письма

Тексты — `RIGHTS_LETTERS.md`. Отправить сейчас 1–3 (Quran Foundation, QuranEnc, Комплекс короля Фахда), вставив имя и почту.

## Когда готово

Напишите «App Store Connect готов» — проверю в коде, что идентификаторы и offering совпадают, и соберу тестовую покупку в песочнице StoreKit.

## RevenueCat status (2026-12-02)
- Project «Quran Hifz» (54f22895), App Store app app549286d6d9, bundle tj.app.quran-todo, IAP key 6UMBLZAVHQ (shared with the team's other apps), credentials valid.
- Products: hifz_plus_annual, hifz_plus_monthly, annual_ramadan, hifz_plus_lifetime; all four attached to entitlement `hifz_plus` (Hifz+).
- Offering `default` (current): $rc_annual→hifz_plus_annual, $rc_monthly→hifz_plus_monthly, $rc_lifetime→hifz_plus_lifetime.
- Offering `ramadan`: $rc_annual→annual_ramadan, custom `annual_trial`→hifz_plus_annual, $rc_monthly, $rc_lifetime.
- Owner, open: (1) Apple Server Notification URL (app settings → Reveal asks the RevenueCat password) → App Store Connect → App Information → App Store Server Notifications, production + sandbox, version 2; (2) public SDK key `appl_…` (API keys) → `iosApp/Configuration/Secrets.xcconfig` as `REVENUECAT_API_KEY = appl_…`; (3) confirm the e-mail of the RevenueCat account.
- Metadata `returning_offer` is not set on `ramadan` (the promotional offer `ramadan_returning` is not created in App Store Connect yet).
- Prices 2026-12-02: affordability ladder applied to all 175 territories (World Bank income groups: HIC ≥ $40k GNI 1.0, other HIC 0.75, UMC 0.55, LMC 0.40, LIC 0.30; owner prices kept for TUR KAZ UZB TJK KGZ AZE TKM EGY IDN PAK RUS). Ramadan Pay Up Front intro recreated where the price changed; lifetime has 175 manual prices. All 3 subscriptions and the lifetime IAP are READY_TO_SUBMIT. Spot check: RUS 2490/399 ₽, TUR ₺1499.99/₺199.99, IND ₹2499/399, NGA ₦39900/6900, DEU €69.99/9.99. Bucket map: scratchpad ppp/plan.json (not in the repo).
