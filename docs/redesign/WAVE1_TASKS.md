# Волна 1 — задачи (начата 25.11.2026)

Источник: `APP_ROADMAP_2027.md` §2 (F1–F8), §3 (цены, приняты 25.11), §4 (R1–R9). Сверено с `IOS_PRO_TASKS.md` и `IOS_WAVE1_PLAN.md` (2.0.1), чтобы не делать одно дважды.

## Сопоставление

| Дорожная карта | Существующая задача | Что делаем |
|---|---|---|
| R1 подписка | T0.1 основа + paywall из `RAMADAN_AND_FEATURES_PLAN` §3 | Пакет A |
| F6, F7 | часть R1 | Пакет A |
| F1, F3, F8 | T1.9 чистка, часть пакетов 2.0.1 | Пакет B |
| F2 аналитика Android | — | Пакет B |
| F4 удалить `presentation/**` | T1.9 | после пакета B, отдельно (M) |
| R4 хатм по намазам | — | Пакет C (движок времени), экран позже |
| R2 голос | T1.8 движок-1 (M0+M1) | после пакета A (ONNX в SPM) |
| R3, R5, R6, R7, R8, R9 | — | пакеты второй очереди |
| T0.1 Firebase | отменено (b552b01) | не делаем, решение §8 п. 4 |

## Первая очередь (агенты в worktree, без доступа к аккаунтам владельца)

- **A. Основа iOS + paywall.** RevenueCat `purchases-ios` через SPM, `Secrets.xcconfig` (в `.gitignore`, пример `Secrets.example.xcconfig`), цель `iosAppTests`, `Entitlements`-сервис (`hifz_plus`), paywall на один экран (год по умолчанию с пробой 7 дней, месяц, навсегда; полная цена крупнее «≈ в месяц»; «Восстановить»; Условия и Конфиденциальность), «Навсегда» при активной подписке — подсказка отменить подписку. Без ключа — тестовый режим RevenueCat Test Store. Только этот пакет правит `project.pbxproj`.
- **B. Честность и чистка.** F1 удалить `CloudSyncStorage`/`ProgressSnapshot` (все платформы) и вызовы; F2 `analytics_enabled` по умолчанию `false` на Android + шаг согласия в онбординге; F3 убрать `everyOther`/`progressive` из выбора iOS (старые значения читаются как «первые буквы»); F8 отладочные экраны только в Debug, «Back» без перевода в онбординге iOS.
- **C. Время намазов.** `adhan-kotlin` (`com.batoulapps.adhan:adhan2`, MIT) в `commonMain`, сервис `PrayerTimes` (методы расчёта, мазхаб для асра, местное время), план хатма по намазам (страниц после каждого намаза до Ида), тесты в `commonTest`.

## Правила для всех пакетов

- Ветка от `redesign/android` (сначала `git rebase redesign/android`), коммиты в своей ветке, **не сливать** до метки `ios-2.0.0` владельцем.
- Сборка: `./gradlew :composeApp:assembleDebug`, для iOS `xcodebuild` с DerivedData вне репозитория; не больше одного симулятора на агента, по завершении выключить и удалить.
- Тексты на 5 языках (ru, en, tg, uz, tr), без «бесплатно, без рекламы», без звёзд в графике.

## Владелец (блокирует запуск, не разработку)

1. `git tag ios-2.0.0 2ba79d1` — до слияния любого пакета.
2. App Store Connect: продукты `hifz_plus_annual`, `hifz_plus_monthly`, `hifz_plus_lifetime`, `annual_ramadan`, группа подписок, цены по §3.1, Семейный доступ только для «Навсегда».
3. RevenueCat: проект, ключ App Store, In-App Purchase Key (.p8), entitlement `hifz_plus`, offering `default` и `ramadan`.
4. Ключ RevenueCat — в локальный `iosApp/Configuration/Secrets.xcconfig`, не в репозиторий.

## Статус

- 25.11: первая очередь готова в ветках — A `worktree-agent-ac58bcb3f77bff2bf` (9b5ee0d, 4875917), B `worktree-agent-aff9b44f27587e0fd` (38a3ada), C `worktree-agent-a8834410683d6289d` (e87f39c; adhan2 0.0.5 из-за kotlinx-datetime 0.6.1).
- 25.11: вторая очередь запущена — D движок голоса M0+M1 (от A, добавляет ONNX в pbxproj), E удаление `presentation/**` (от B), F обои + виджеты (от A).
- Хвосты: локальное напоминание за 2 дня до конца пробы; проверка покупки с ключом RevenueCat; сверка времени намазов с местным расписанием; переводы tg/uz/tr носителям.
- 26.11: E готов — `worktree-agent-a89af5bbf1d29ca84` (701eee9, −12.2k строк; при слиянии убрать пути `presentation` из `NoStarIconsTest`). D и F прерваны концом сессии, продолжены.

## Решения владельца 26.11 (по рекомендации) → третья очередь

- Аналитика по согласию на обеих платформах (Android — пакет B; на iOS сейчас заглушка, при подключении — только с согласия).
- iCloud-синхронизация (R8) — Hifz+; экспорт/импорт файлом — бесплатно.
- Платная iOS-сборка, источники данных:
  - G. Аудио и тайминги слов → Quran Foundation (verses.quran.com), с указанием Quran Foundation и чтеца.
  - H. Таджвид → cpfair/quran-tajweed (CC BY 4.0, по встроенному тексту Tanzil).
  - I. Загружаемые переводы на iOS — только QuranEnc (переводы Tanzil через alquran.cloud — некоммерческие).
- iPad — в 2.3. Порядок P1 для 2.2: привычки, поиск, синхронизация, виджет/Siri, лента и обои.

## R5 «Рамадан»: требования In-App Events (26.11)

- Ссылки в `Router.swift`: `quranhifz://ramadan` → раздел «Рамадан», `quranhifz://ramadan/nights` → «Последние десять ночей»; пока экрана нет — переход на `quranhifz://khatm`.
- Номинация на подборку (`play_store_assets/app_store/ramadan_2027/TEXTS.md`) обещает: план на Рамадан с хатмом за 30 ночей, таравих по мусхафу, наборы для последних десяти ночей. Риск к 25.01: «таравих по мусхафу» (R3) зависит от движка голоса, который ждёт ONNX Runtime; если R3 не успевает — убрать из текста. Ручная отметка прочитанного в таравих (бесплатная часть R3) от движка не зависит.

## 26.11: слияние и ONNX Runtime

- Волна 1 (A–F) и мусхаф (8b50c3a) слиты в локальную `redesign/android` (e15b1c1), не запушено. Android: 2066 тестов зелёные; iOS: 25 тестов зелёные.
- ONNX Runtime: официальный NuGet `Microsoft.ML.OnnxRuntime` 1.32.0 (184 391 411 байт, SHA-512 сверен с каталогом NuGet), кэш `~/Library/Caches/quran-hifz/onnxruntime/1.32.0`, xcframework в `iosApp/Vendor/OnnxRuntimeC/` (gitignored), `scripts/fetch_onnxruntime_ios.sh`; `OnnxHearing` на C API (6ebfdf4).
- Симулятор, Аль-Фатиха (Алафаси, 51,9 с): стенд 0,54 с, живое слежение 29/29 слов, такт медиана 122 мс, p95 256 мс. Одна ложная отметка («الدين») — настройка порогов в M2. G1 — на iPhone владельца.
- Хвосты: экран «Источники» — добавить ONNX Runtime (MIT), Hisnlabs (Apache-2.0), RevenueCat (MIT); Release-сборка с ORT не проверялась; CI/новая машина должны запустить скрипт перед сборкой.
