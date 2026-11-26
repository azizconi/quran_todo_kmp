# Источники данных по платформам (пакет G, волна 2)

Один переключатель: `DataSources.profile` (`composeApp/.../sources/SourceProfile.kt`). Android не трогает его: профиль «Open», всё как раньше. iOS при старте (`IosSources.configure`, первая строка `QuranHifzApp.init`) ставит «Licensed».

| Что | Android (бесплатный) | iOS (подписка) |
|---|---|---|
| Аудио аятов | cdn.islamic.network, verses.quran.com, зеркала quranicaudio | **verses.quran.com** (Quran Foundation); ключ не нужен. Чтецы, которых QF держит на зеркалах quranicaudio (аль-Хусари, ат-Таблави, аль-Хусари «Муаллим»), на iOS не предлагаются |
| Тайминги слов | api.quran.com | **Content API Quran Foundation** (OAuth2 client credentials) |
| Значения слов | api.quran.com | то же |
| Таджвид цветом | api.alquran.cloud `quran-tajweed` (скачивание) | **cpfair/quran-tajweed**, CC BY 4.0, встроено в приложение (`files/tajweed/cpfair-v1.tsv`), без сети |
| Загружаемые переводы | alquran.cloud (Tanzil), QuranEnc, quran.com | **только QuranEnc** (источник и версия показываются) |
| Подпись у плеера | нет | «Quran Foundation · имя чтеца» |

## Без ключей Quran Foundation

Ключи: `QF_CLIENT_ID`, `QF_CLIENT_SECRET`, `QF_ENV` (пусто = боевая среда, `prelive` = тестовая, там только суры 1 и 2) в локальном `iosApp/Configuration/Secrets.xcconfig` (в репозиторий не попадает; шаблон — `Secrets.example.xcconfig`). Значения попадают в `Info.plist` (`QFClientId`, `QFClientSecret`, `QFEnvironment`).

- **Release без ключей:** звук играет (verses.quran.com), подсветка слов и значения слов выключены (переключатель значений слов скрыт), таджвид и переводы работают.
- **Debug без ключей:** то же, но подсветка слов и значения слов берутся с api.quran.com, а недоступные чтецы остаются в списке (старые источники) — чтобы разрабатывать.
- **С ключами:** тайминги и значения слов идут через `apis.quran.foundation` (токен на час, кэш, один повтор на 401; сначала scope `content`, при `invalid_scope` — `content.quran.read content.audio.read`).

## Таджвид cpfair

`scripts/fetch_tajweed_cpfair.sh` скачивает ТОЛЬКО с официального репозитория cpfair (коммит 496f71c; JSON данных и приложенный к README файл `quran-uthmani.txt` — текст Tanzil апреля 2017, на него ссылаются смещения), проверяет SHA-256, строит `cpfair-v1.tsv` тестом `CpfairTajweedBuild` и проверяет, что 99,5 % правил ложатся на встроенный текст (получилось 99,998 %). Дальше приложение переносит правила на рисуемый текст тем же `TajweedAlignment`, что и для старой разметки.
