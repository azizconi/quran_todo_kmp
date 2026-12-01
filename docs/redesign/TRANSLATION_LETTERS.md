# Письма о правах на переводы (черновики)

Черновики двух писем из [TRANSLATION_LICENSES.md](TRANSLATION_LICENSES.md), раздел «Письма, которые стоит отправить». Отправляет владелец. Перед отправкой:

- вставьте своё имя и адрес почты вместо `[...]`;
- адреса возьмите из разделов «Contact» на сайтах quranenc.com и tanzil.net — здесь они не указаны, чтобы не ошибиться;
- если подписку Pro на iOS решили не делать, абзацы о ней можно убрать.

Ответы сохраните рядом с этим файлом (или перескажите в TRANSLATION_LICENSES.md): от них зависит, можно ли запускать Pro ([IOS_PRO_PLAN.md](IOS_PRO_PLAN.md)).

---

## 1. QuranEnc

**Тема:** Permission to bundle QuranEnc translations in a Quran memorization app

Assalamu alaykum,

I am the developer of Quran Hifz, an app that helps people memorize the Quran (Android and iOS). The app shows translations next to the Arabic text, and we would like to include several QuranEnc translations inside the app so that users can read them without an internet connection:

- english_saheeh (Saheeh International, Noor International Center edition)
- russian_rwwad
- turkish_rwwad
- tajik_arifi
- uzbek_sadiq

We follow the conditions published on your site:

1. The text is stored and shown exactly as published, including footnote markers; footnotes are shown in full.
2. QuranEnc.com is named as the source next to each translation.
3. The version number is shown where QuranEnc lists one.
4. The translation details are kept with the text.
5. We will forward any user remarks about a translation to you.
6. The app checks QuranEnc for new versions and updates the text.
7. No advertising is shown in the app.

The Android app is free. For iOS we plan an optional paid subscription for voice features (checking recitation from memory and tracking mistakes). The translations themselves would stay available to every user, with or without the subscription.

Your conditions do not mention commercial use, so we would like to confirm: may we bundle and show these translations in an app that offers such a subscription, as long as we keep all seven conditions? If you have any further requirements (wording of the attribution, a link, a notice in the app), we will gladly add them.

Thank you for your work on these translations.

[Имя]
Developer, Quran Hifz
[e-mail]

---

## 1a. QuranEnc — общее письмо (30.11.2026, заменяет §1 и дополнение из `RIGHTS_LETTERS.md` §2)

Решения владельца 30.11.2026:
- волна A и волна B из [MORE_LANGUAGES_PLAN.md](MORE_LANGUAGES_PLAN.md): после проверки репутации, текста, ИИ-чтения и решения об изданиях «Руввад» осталось 30 языков и 31 изданий ([TRANSLATION_QUALITY_WAVE_A.md](TRANSLATION_QUALITY_WAVE_A.md), [TRANSLATION_QUALITY_WAVE_B.md](TRANSLATION_QUALITY_WAVE_B.md));
- файлы раздаём со своего зеркала.

**Отправлено 01.12.2026** через форму https://quranenc.com/en/home/contact_us (имя Azizjon, ответ придёт на gmail владельца); сервер ответил «Done». Ответ сохранить здесь.

Если письмо §1 уже ушло, отправьте это ответом в той же переписке. Ошибки из конца письма можно дополнительно оставить через форму замечаний под аятом на quranenc.com.

Как найдены ошибки: скрипт `scripts/translations/build_mirror.py check` по тексту, скачанному с QuranEnc 30.11.2026; каждый пример из раздела «Text that does not match its ayah» сверен вручную. Пересылать нужно всё письмо целиком: ошибки в изданиях, которых нет в списке, — тоже им на пользу.

**Тема:** Quran Hifz app: permission to bundle and mirror QuranEnc translations (30 more languages), and text remarks

Assalamu alaykum,

I am the developer of Quran Hifz, an app that helps people memorize the Quran (Android and iOS). The app shows a translation of the meanings under each ayah. Today five QuranEnc editions are built into the app: english_saheeh, russian_rwwad, turkish_shahin, tajik_arifi and uzbek_sadiq.

We would now like to add translations in 30 more languages, all from QuranEnc. Users would download the edition of their language once, inside the app. We chose these editions after checking who translated and reviewed them and after an automated check of every ayah:

- Arabic (short tafsir): arabic_mokhtasar, arabic_moyassar
- Bengali: bengali_zakaria
- Hindi: hindi_omari
- Persian: persian_ih
- Dari: dari_badkhashani
- Malay: malay_basumayyah
- Swahili: swahili_barawani
- French: french_hameedullah
- Bosnian: bosnian_korkut
- Albanian: albanian_nahi
- Amharic: amharic_sadiq
- Yoruba: yoruba_mikail
- Malayalam: malayalam_kunhi
- Tamil: tamil_omar
- German: german_bubenheim
- Portuguese: portuguese_nasr
- Dutch: dutch_center
- Romanian: romanian_project
- Ukrainian: ukrainian_yakubovych
- Chinese: chinese_suliman
- Japanese: japanese_saeedsato
- Vietnamese: vietnamese_hassan
- Khmer: khmer_cambodia
- Telugu: telugu_muhammad
- Kannada: kannada_hamza
- Assamese: assamese_rafeeq
- Akan (Asante): asante_harun
- Kinyarwanda: kinyarwanda_assoc
- Chichewa: chichewa_betala
- Yao: yaw_silika

We would also like to offer Indonesian, Uyghur, Somali, Shona, Spanish, Kazakh, Korean, Georgian, Lithuanian, Macedonian, Croatian, Gujarati, Marathi, Nepali and Sinhala, but every edition we found in these languages has one of the problems listed at the end of this letter. We will add them as soon as the texts are corrected.

**How we use the texts.** We follow the conditions published on your site:

1. The text is stored and shown exactly as published, including footnote markers; footnotes are shown in full. We never edit the text.
2. QuranEnc.com is named as the source next to each translation, with the translator's name.
3. The version number is shown where QuranEnc lists one.
4. The translation details are kept with the text.
5. User remarks about a translation are forwarded to you.
6. The app checks QuranEnc for new versions every week and updates the text.
7. No advertising is shown in the app.

**Our own mirror.** To keep downloads fast and reliable (one file per edition instead of 114 requests), we would like to serve the files from our own server. Each file is made from your published text without any change, and carries the QuranEnc key, the version and a checksum. When you publish a new version, the mirror is updated, and the app falls back to quranenc.com if the mirror is unavailable. Is this acceptable to you?

**Commercial use.** The Android app is free. On iOS there is an optional paid subscription for extra features (recitation checking by voice). The translations themselves are available to every user, with or without the subscription. Your conditions do not mention commercial use, so we would like to confirm that this is acceptable.

**Questions.**

1. Are any of the editions above drafts for evaluation that should not be offered yet?
2. Who reviewed tajik_arifi and russian_rwwad? We would like to name the reviewers or the reviewing body in the app.
3. Who translated and who reviewed amharic_sadiq, yoruba_mikail, tamil_omar, hindi_omari, dutch_center, japanese_saeedsato and vietnamese_hassan? We could not find this anywhere outside QuranEnc.
4. How do kazakh_altai and kazakh_altai_assoc differ? kazakh_altai_assoc is served by the API but is not listed on the home page. Is it a current edition you recommend?
5. In December 2019 the Muslim Association of Malawi asked to stop distributing its Chichewa translation until a revision was finished. Is chichewa_betala the revised text?
6. Several editions are not in the list of /api/v1/translations/list, although their text is served: ukrainian_yakubovych, vietnamese_hassan, chichewa_betala, yaw_silika. Are they published under the same conditions?
7. Is there a QuranEnc translation in Turkmen, Tatar, Bashkir or Chechen that is not yet listed on the site?

**Remarks on the texts.** While checking the editions we noticed the following. We have not changed anything in our copies.

*Text that does not match its ayah (the most serious):*

- 19:58 names Israil (Ya'qub), but these editions have Ismail: spanish_montada_latin, spanish_montada_eu, georgian_rwwad, khmer_rwwad, maguindanao_rwwad.
- croatian_rwwad, 2:127: Ismail's name is spelled "Išmaie" (elsewhere in the surah "Išmael").
- kazakh_altai: 14:3 has the text of 14:2; 14:42 starts with "(41)"; 114:2 and 114:3 have the same text ("Адамдардың иесіне"), although the Arabic differs (malik / ilah).
- korean_hamid: 7:79 has the text of 7:78; 78:1 has the text of 77:50; 40:45 and 40:46 have the same text (that of 40:46).
- chinese_makin: 9:114 has the text of 9:113.
- circassian_rwwad: 4:148 is empty.
- korean_rwwad: 14:1 is empty, and surahs 14–35 have no text.
- indonesian_affairs, 2:135: the negation is missing. The text says that Ibrahim was one of those who associate partners with God ("dan dia termasuk golongan orang yang mempersekutukan Tuhan"); the Arabic says he was not (وما كان من المشركين).
- thai_complex, 2:132: "อย่ายอมตาม" ("do not yield") where the Arabic says "do not die" (فلا تموتن).
- shona_institute, 19:58: the first part of the ayah (the prophets from the descendants of Adam, of those carried with Nuh, of Ibrahim and Israil) is missing.
- uyghur_saleh: 113:2–113:5 each contain the whole of Surah al-Falaq, and 114:2–114:6 the whole of Surah an-Nas, instead of their own ayah.
- somali_yacob, 1:1: the text is in English ("In the name of Allāh [1], the Most Compassionate, the Most Merciful.").
- bengali_zakaria, 2:139: "for you your deeds" is missing, and a stray "আমল" follows "আমাদের জন্য আমাদের আমল।".

*The ayah number written inside the text:*

- In every ayah: pashto_zakaria ("1-1 …"), spanish_garcia, lithuanian_rwwad, macedonian_group, gujarati_omari, marathi_ansari, nepali_central, afar_hamza, dagbani_ghatubo, iranun_sarro, indonesian_sabiq, french_montada, tamil_baqavi, kurmanji_ismail. In an app that already shows the number, it appears twice.
- In single ayahs:
  - ukrainian_yakubovych: 2:279, 3:77, 3:95, 3:195, 4:16, 4:114, 4:130, 7:30, 7:34, 11:120, 12:41, 16:36;
  - serbian_rwwad: 30:1, 31:1;
  - vietnamese_hassan: 6:12 (starts with "4.");
  - sinhalese_mahir: 7:54;
  - uyghur_saleh: 36:56, and "(1)" … "(126)" at the end of ayahs;
  - swahili_barawani: "[124]" … at the end of ayahs, e.g. 2:124–2:141;
  - bengali_zakaria: 2:1, 2:2, 49:2;
  - kannada_bashir: 98:3;
  - russian_rwwad: 56:86 ("86. —");
  - tajik_khawaja: several ayahs ("125. …").

*Letters of another alphabet inside words.*

Visible on screen:
- kannada_bashir: Latin letters in 867 ayahs (e.g. 2:17), and 54 ayahs repeat the previous one (e.g. 6:14, 14:40, 15:79);
- sinhalese_mahir: Latin letters in 38 ayahs (e.g. 2:43 "zසකාත්", 2:83, 2:110);
- kannada_hamza: 25:9 ("F");
- hindi_omari: a Latin "l" in place of the full stop in 6:162, 26:68, 26:104, 39:30;
- amharic_sadiq: 8:65 ("biኖሩ"), 11:41.

Look-alike letters: invisible on screen, but they break search.
- kazakh_altai: Latin letters in Cyrillic words, 2:155, 2:158, 2:159, 2:161, 2:164, 4:116–4:120;
- kyrgyz_hakimov: Latin "C/c" in Cyrillic words, 2:151, 3:146, 3:154, 4:78, 4:81, 9:67, 9:90, 9:92, 11:12, 20:121, 36:58, 71:11, 76:14;
- serbian_rwwad: a Latin "a", 2:164, 3:1, 3:145, 4:74, 10:22, 23:42, 28:62, 39:44, 51:9, 67:7, 92:7, 92:10, 97:4, 100:9, 105:1;
- ukrainian_yakubovych: a Latin "c" in "Іcі", 2:87, 2:136, 2:253, 3:84, 4:163;
- greek_rwwad: Latin letters in 37 ayahs, e.g. 2:180, 2:187, 2:194, 3:15;
- swedish_rwwad: a Greek "Ᾱ" in "'Ᾱd", 7:74, 11:59, 11:60, 14:9, 22:42, 25:38, 26:123, 29:38;
- asante_harun: the Greek letters "ͻ" and "ε" in place of the Akan letters "ɔ" and "ɛ" throughout;
- moore_rwwad: the Greek "ε" in place of "ɛ" throughout, and "ɭ" in place of "I" in names ("ɭbrɑɑhɩɩm");
- bengali_zakaria: 9:24;
- oromo_ababor: 7:152, 11:113.

*Other:*

- bengali_zakaria, 18:32: markup in the text.
- chinese_suliman, 19:58: the sajdah sign "۩" is inside the text.
- dutch_center, 112:3: "verwerkt" (processed) where "verwekt" (begotten) is meant: "Hij heeft niet verwerkt, noch is Hij verwekt."
- portuguese_nasr, 2:139: the last clause, a statement in the Arabic, ends with a question mark ("e para com Ele somos sinceros?").
- sinhalese_mahir: 2:162 and 4:10 repeat the previous ayah.
- uzbek_sadiq: 37:137 and 37:138 have the same text.
- tajik_khawaja: the Uzbek letter "ў" is used where Tajik has "ӯ" (for example, "сўи", "мўъминон").

If you have any further requirements (wording of the attribution, a link, a notice in the app), we will gladly add them.

Jazakum Allahu khayran for your work on these translations.

[Имя]
Developer, Quran Hifz
[e-mail]

---

## 2. Tanzil

**Тема:** Use of Tanzil translations in an app with an optional subscription

Assalamu alaykum,

I am the developer of Quran Hifz, an app that helps people memorize the Quran (Android and iOS). The app lets users download and read translations that come from tanzil.net through the alquran.cloud API. The list of editions is below.

Your translations page says that the translations are for non-commercial use only. The Android app is free and has no advertising. For iOS we plan an optional paid subscription for voice features (checking recitation from memory and tracking mistakes). The translations would not be part of the subscription: every user could read them for free.

We would like to ask:

1. May we keep showing these translations in the iOS app once it offers such a subscription?
2. May we include some of them inside the app so that they work without an internet connection?
3. If permission must come from each translator or publisher, could you tell us whom to contact for the editions below?

The app credits Tanzil on its Sources screen, and we will add the link to tanzil.net/trans that your terms ask for. If the answer is no, we will remove Tanzil translations from the app version that has a subscription.

Editions used (alquran.cloud identifiers):

- English: en.sahih, en.yusufali, en.pickthall, en.hilali, en.itani, en.asad
- Russian: ru.kuliev, ru.abuadel, ru.muntahab, ru.osmanov, ru.porokhova, ru.krachkovsky, ru.sablukov
- Turkish: tr.diyanet, tr.yazir, tr.vakfi, tr.ates, tr.bulac, tr.golpinarli, tr.ozturk, tr.yildirim, tr.yuksel
- Tajik: tg.ayati

Thank you for the Tanzil project.

[Имя]
Developer, Quran Hifz
[e-mail]
