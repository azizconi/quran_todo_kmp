/* Landing texts. English lives in index.html (read at start-up); the other app languages are here.
   Terms follow docs/redesign/GLOSSARY.md. tr / tg / uz: working version, needs a native read. */
window.QH_LANGS = [
  { code: "en", name: "English" },
  { code: "ru", name: "Русский", cyr: true },
  { code: "tr", name: "Türkçe" },
  { code: "tg", name: "Тоҷикӣ", cyr: true },
  { code: "uz", name: "Oʻzbekcha" }
];

window.QH_H1 = {
  en: ["The", "Quran", "by", "heart.", "<em class='s'>One lesson a day.</em>"],
  ru: ["Коран", "наизусть.", "<em class='s'>По уроку в день.</em>"],
  tr: ["Kur’an’ı", "ezberleyin.", "<em class='s'>Her gün bir ders.</em>"],
  tg: ["Қуръон", "аз ёд.", "<em class='s'>Ҳар рӯз як дарс.</em>"],
  uz: ["Qur’onni", "yod oling.", "<em class='s'>Har kuni bitta dars.</em>"]
};

window.QH_LS = {
  en: { t: "From memory · ayah ", bad: "Ayah 3: not exact «" },
  ru: { t: "По памяти · аят ", bad: "Аят 3: неточно «" },
  tr: { t: "Ezberden · ayet ", bad: "Ayet 3: tam değil «" },
  tg: { t: "Аз ёд · ояти ", bad: "Ояти 3: нодуруст «" },
  uz: { t: "Yoddan · oyat ", bad: "3-oyat: aniq emas «" }
};

window.QH_GAL = {
  en: [["01_today","Today","Your lesson in one card"],["02_memory","From memory","Words open by voice"],["03_review","My plan","Pace and finish date"],["04_follow","Follow my reading","The highlight follows you"],["05_listen","Listen and repeat","Echo with the reciter"],["13_feed","Ayah by ayah","An ayah and its meaning"],["09_report","Report","For your teacher"],["10_daily","Wallpaper","An ayah on your screen"]],
  ru: [["01_today","Сегодня","Урок в одной карточке"],["02_memory","По памяти","Слова открываются голосом"],["03_review","Мой план","Темп и дата завершения"],["04_follow","Следить за чтением","Подсветка идёт за вами"],["05_listen","Слушать и повторять","Эхо с чтецом"],["13_feed","Аят за аятом","Аят и его смысл"],["09_report","Отчёт","Для устаза"],["10_daily","Обои","Аят на вашем экране"]],
  tr: [["01_today","Bugün","Dersiniz tek kartta"],["02_memory","Ezberden","Kelimeler sesle açılır"],["03_review","Planım","Hız ve bitiş tarihi"],["04_follow","Okumayı izle","Vurgu sizi takip eder"],["05_listen","Dinle ve tekrarla","Kâriyle yankı"],["13_feed","Ayet ayet","Ayet ve meali"],["09_report","Rapor","Hocanız için"],["10_daily","Duvar kağıdı","Ekranınızda bir ayet"]],
  tg: [["01_today","Имрӯз","Дарс дар як корт"],["02_memory","Аз ёд","Калимаҳо бо овоз кушода мешаванд"],["03_review","Нақшаи ман","Суръат ва санаи хатм"],["04_follow","Пайравӣ аз хондан","Равшанӣ аз паи шумо"],["05_listen","Гӯш кардан ва такрор","Акси садо бо қорӣ"],["13_feed","Оят ба оят","Оят ва маънои он"],["09_report","Ҳисобот","Барои устод"],["10_daily","Замина","Оят дар экрани шумо"]],
  uz: [["01_today","Bugun","Dars bitta kartochkada"],["02_memory","Yoddan","So‘zlar ovoz bilan ochiladi"],["03_review","Rejam","Sur’at va tugatish sanasi"],["04_follow","O‘qishni kuzatish","Belgi sizga ergashadi"],["05_listen","Tinglash va takrorlash","Qori bilan aks-sado"],["13_feed","Oyatma-oyat","Oyat va uning ma’nosi"],["09_report","Hisobot","Ustoz uchun"],["10_daily","Fon rasmi","Ekraningizda oyat"]]
};

window.QH_T = {
 ru: {
  n1:"Метод",n2:"По памяти",n3:"Возможности",n4:"Экраны",nav_cta:"Скачать",
  pill:"Урок готов каждое утро",lead:"Новое, недавнее и повторение — так, как хифз учили всегда. Читайте по памяти голосом, и выученное останется с вами.",
  dl_on:"Загрузите в",get_on:"Доступно в",
  pop1:"Урок на сегодня",pop1s:"≈15 мин",b_new:"Новое",b_rec:"Недавнее",b_rev:"Повторение",pop2:"Аль-Ихлас",pop2s:"4 аята · по памяти",remember:"Помню",
  k_blocks:"Сабак · Сабки · Манзиль",h_b1:"Три части.",h_b2:"Ничего не забудется.",
  s_blocks:"Урок устроен так, как хифз учили всегда: немного нового, последние недели ещё раз и выученное раньше — по кругу.",
  b1t:"Сабак",b1h:"Новое",b1p:"Короткий отрывок на сегодня. Слушайте, читайте и вспоминайте частями по 2–3 аята.",
  b2t:"Сабки",b2h:"Недавнее",b2p:"Отрывки последних недель возвращаются через 1, 3, 7, 14 и 30 дней.",dd:"день",ds:"дней",
  b3t:"Манзиль",b3h:"Повторение",b3p:"То, что вы знаете хорошо, идёт по кругу по страницам мусхафа — ничего не теряется.",juz:"джузов по кругу",
  k_mem:"По памяти",h_m1:"Читайте вслух.",h_m2:"Слова открываются голосом.",
  s_mem:"Страница мусхафа со скрытыми аятами. Читайте по памяти: верное слово открывается, ошибка отмечается и ждёт вас.",
  pm1b:"Следить за чтением.",pm1:"Читайте по тексту — подсветка и страницы идут за голосом.",
  pm2b:"Проверьте себя голосом.",pm2:"Пропущенные, заменённые и лишние слова отмечаются.",
  pm3b:"Прямо на телефоне.",pm3:"Голос обрабатывается на устройстве и не сохраняется.",
  mem_note:"Приложение сравнивает слова, а не таджвид и огласовки. Оно не заменяет учителя.",
  s1k:"Сегодня",s1a:"Откройте приложение.",s1b:"Урок уже готов.",s1p:"Одна карточка: что учить, что повторить и сколько это займёт. Напоминание приходит в ваше время и молчит, если урок сделан.",
  s2k:"План",s2a:"План под вас.",s2b:"С датой завершения.",s2p:"Джуз Амма, Джуз Табарак, весь Коран или свои суры. Задайте темп в аятах в день или дату — и увидите, когда закончите.",
  s3k:"Слушать",s3a:"Слушайте чтеца.",s3b:"Затем ваша очередь.",s3p:"Каждое слово подсвечивается, пока его читают. Режим эха: чтец читает, затем вы. Повторяйте отрывок сколько нужно.",
  s4k:"Мусхаф",s4a:"Как в печатном Коране.",s4b:"Страницы листаются сами.",s4p:"604 страницы мусхафа печатными шрифтами, таджвид в цвете или крупный текст. Читайте вслух — подсветка идёт за голосом.",
  s5k:"Смысл",s5a:"Смысл каждого аята.",s5b:"На вашем языке.",s5p:"Переводы смыслов на 24 языка из проверенных источников и тафсир: ас-Саади, Ибн Касир (сокращённый), аль-Мухтасар, аль-Муяссар.",
  s6k:"Отчёт",s6a:"Отчёт устазу.",s6b:"Одним касанием.",s6p:"Что выучено, что повторено и где трудно. Отправьте картинкой, PDF или текстом.",
  s7k:"Каждый день",s7a:"Аят каждый день.",s7b:"На вашем экране.",s7p:"Обои, виджет или тихое уведомление с аятом — Коран перед глазами весь день.",
  st1:"страницы мусхафа",st2:"аятов, арабский текст внутри",st3:"языка переводов",st4:"языков приложения",
  k_gal:"Внутри приложения",h_g1:"Спокойные экраны.",h_g2:"Ничего лишнего.",
  k_more:"И ещё",h_mo1:"Всё для хифза.",h_mo2:"В одном спокойном приложении.",
  c1h:"Рамадан: таравих и хатм",c1p:"Хатм за 30 ночей одним касанием, джуз на каждую ночь и журнал таравиха.",
  c8h:"Известные чтецы",c8p:"Алафаси, Судайс, Шурайм, Абдульбасит, Миншави и другие.",
  c2h:"Тесты",c2p:"Продолжите аят, назовите следующий, расставьте по порядку, различайте похожие аяты.",
  c3h:"Прогресс",c3p:"Дней подряд, карта всего Корана и прогресс по джузам.",
  c4h:"Таджвид в цвете",c4p:"Правила видны цветом прямо на странице, с легендой.",
  c7h:"На вашем языке и без интернета",c7p:"Приложение говорит на пяти языках. Арабский текст уже внутри; аудио и переводы можно скачать заранее.",
  c6h:"Виджеты и напоминания",c6p:"Урок и дни подряд на главном экране. Напоминание в ваше время — и тишина, если урок сделан.",
  k_get:"Начните сегодня",h_get1:"Первый урок —",h_get2:"в одном касании.",s_get:"Выберите, что учить, а расписание возьмёт на себя приложение.",
  qr1:"Вы за компьютером?",qr2:"Наведите камеру телефона.",f_support:"Поддержка",f_privacy:"Конфиденциальность"
 },
 tr: {
  n1:"Yöntem",n2:"Ezberden",n3:"Özellikler",n4:"Ekranlar",nav_cta:"İndir",
  pill:"Ders her sabah hazır",lead:"Yeni, yakın zamanda ve tekrar — hafızlık her zaman böyle öğretildi. Sesli olarak ezberden okuyun; öğrendikleriniz sizinle kalsın.",
  dl_on:"Şuradan indirin:",get_on:"Hemen edinin:",
  pop1:"Bugünkü ders",pop1s:"≈15 dk",b_new:"Yeni",b_rec:"Yakın zamanda",b_rev:"Tekrar",pop2:"İhlâs",pop2s:"4 ayet · ezberden",remember:"Hatırlıyorum",
  k_blocks:"Sebak · Sebkî · Menzil",h_b1:"Üç bölüm.",h_b2:"Hiçbir şey unutulmaz.",
  s_blocks:"Ders, hafızlığın her zaman öğretildiği gibi kurulur: biraz yeni, son haftalar bir kez daha ve daha önce öğrenilenler bir döngüde.",
  b1t:"Sebak",b1h:"Yeni",b1p:"Bugün için kısa bir bölüm. Dinleyin, okuyun, sonra 2–3 ayetlik parçalar halinde hatırlayın.",
  b2t:"Sebkî",b2h:"Yakın zamanda",b2p:"Son haftaların bölümleri 1, 3, 7, 14 ve 30 gün sonra geri gelir.",dd:"gün",ds:"gün",
  b3t:"Menzil",b3h:"Tekrar",b3p:"İyi bildikleriniz mushaf sayfalarına göre döngüde döner; hiçbir şey kaybolmaz.",juz:"cüz döngüde",
  k_mem:"Ezberden",h_m1:"Sesli okuyun.",h_m2:"Kelimeler sesinizle açılır.",
  s_mem:"Ayetleri gizlenmiş bir mushaf sayfası. Ezberden okuyun: doğru kelime açılır, hata işaretlenir ve sizi bekler.",
  pm1b:"Okumayı izle.",pm1:"Metinden okuyun: vurgu ve sayfalar sesinizi takip eder.",
  pm2b:"Kendinizi sesle sınayın.",pm2:"Atlanan, değiştirilen ve fazla kelimeler işaretlenir.",
  pm3b:"Telefonunuzda.",pm3:"Sesiniz cihazda işlenir ve kaydedilmez.",
  mem_note:"Uygulama kelimeleri karşılaştırır; tecvidi ve harekeleri değil. Bir hocanın yerini tutmaz.",
  s1k:"Bugün",s1a:"Uygulamayı açın.",s1b:"Dersiniz hazır.",s1p:"Tek bir kart: ne öğreneceğiniz, neyi tekrar edeceğiniz ve ne kadar süreceği. Hatırlatma sizin saatinizde gelir; ders bittiyse sessiz kalır.",
  s2k:"Plan",s2a:"Size uygun bir plan.",s2b:"Bitiş tarihiyle.",s2p:"Amme cüzü, Tebâreke cüzü, Kur’an’ın tamamı ya da kendi sureleriniz. Günde kaç ayet ya da bir tarih belirleyin, ne zaman bitireceğinizi görün.",
  s3k:"Dinle",s3a:"Kâriyi dinleyin.",s3b:"Sonra sıra sizde.",s3p:"Her kelime okunurken vurgulanır. Yankı modu: kâri okur, sonra siz. Bir bölümü istediğiniz kadar tekrarlayın.",
  s4k:"Mushaf",s4a:"Basılı Kur’an gibi.",s4b:"Sayfalar siz okudukça çevrilir.",s4p:"Basılı yazı tipleriyle 604 mushaf sayfası, renkli tecvit ya da büyük, net metin. Sesli okuyun; vurgu sesinizi takip eder.",
  s5k:"Meal",s5a:"Her ayetin anlamı.",s5b:"Kendi dilinizde.",s5p:"Güvenilir kaynaklardan 24 dilde meal ve tefsir: es-Sa’dî, İbn Kesîr (muhtasar), el-Muhtasar, el-Müyesser.",
  s6k:"Rapor",s6a:"Hocanız için rapor.",s6b:"Tek dokunuşla.",s6p:"Ne öğrendiniz, neyi tekrar ettiniz ve nerede zorlanıyorsunuz. Resim, PDF ya da metin olarak gönderin.",
  s7k:"Her gün",s7a:"Her gün bir ayet.",s7b:"Ekranınızda.",s7p:"Duvar kağıdı, widget ya da sessiz bir bildirimle bir ayet — Kur’an gün boyu gözünüzün önünde.",
  st1:"mushaf sayfası",st2:"ayet, Arapça metin içinde",st3:"meal dili",st4:"uygulama dili",
  k_gal:"Uygulamanın içi",h_g1:"Sakin ekranlar.",h_g2:"Fazlası yok.",
  k_more:"Ve dahası",h_mo1:"Hafızlık için her şey.",h_mo2:"Tek bir sakin uygulamada.",
  c1h:"Ramazan: teravih ve hatim",c1p:"Tek dokunuşla 30 gecelik hatim, her gece için bir cüz ve teravih kaydı.",
  c8h:"Ünlü kâriler",c8p:"Afasy, Sudeys, Şureym, Abdulbasıt, Minşâvî ve diğerleri.",
  c2h:"Testler",c2p:"Ayeti tamamlayın, sonrakini bulun, ayetleri sıraya koyun, benzer ayetleri ayırt edin.",
  c3h:"İlerleme",c3p:"Üst üste günler, tüm Kur’an haritası ve cüzlere göre ilerleme.",
  c4h:"Renkli tecvit",c4p:"Kurallar sayfada renkle, açıklamasıyla gösterilir.",
  c7h:"Kendi dilinizde, internetsiz",c7p:"Uygulama beş dilde. Arapça metin içinde; ses ve mealler önceden indirilebilir.",
  c6h:"Widget’lar ve hatırlatmalar",c6p:"Bugünkü ders ve üst üste günler ana ekranda. Hatırlatma sizin saatinizde; ders bittiyse sessiz.",
  k_get:"Bugün başlayın",h_get1:"İlk dersiniz",h_get2:"bir dokunuş uzakta.",s_get:"Ne öğreneceğinizi seçin, programı uygulama tutsun.",
  qr1:"Bilgisayarda mısınız?",qr2:"Telefonunuzun kamerasıyla okutun.",f_support:"Destek",f_privacy:"Gizlilik"
 },
 tg: {
  n1:"Усул",n2:"Аз ёд",n3:"Имкониятҳо",n4:"Экранҳо",nav_cta:"Боргирӣ",
  pill:"Дарс ҳар саҳар тайёр аст",lead:"Нав, нав ёдгирифта ва такрор — ҳамон тавре ки ҳифзро ҳамеша меомӯзонданд. Бо овоз аз ёд хонед, ва омӯхтаҳоятон бо шумо мемонанд.",
  dl_on:"Боргирӣ аз",get_on:"Дастрас дар",
  pop1:"Дарси имрӯз",pop1s:"≈15 дақ",b_new:"Нав",b_rec:"Нав ёдгирифта",b_rev:"Такрор",pop2:"Ихлос",pop2s:"4 оят · аз ёд",remember:"Дар ёд дорам",
  k_blocks:"Сабақ · Сабқӣ · Манзил",h_b1:"Се қисм.",h_b2:"Ҳеҷ чиз фаромӯш намешавад.",
  s_blocks:"Дарс ҳамон тавр сохта шудааст, ки ҳифзро ҳамеша меомӯзонданд: каме нав, ҳафтаҳои охир бори дигар ва омӯхтаҳои пештара давр ба давр.",
  b1t:"Сабақ",b1h:"Нав",b1p:"Порчаи кӯтоҳ барои имрӯз. Гӯш кунед, хонед ва қисм-қисм, 2–3 оят ба ёд оред.",
  b2t:"Сабқӣ",b2h:"Нав ёдгирифта",b2p:"Порчаҳои ҳафтаҳои охир пас аз 1, 3, 7, 14 ва 30 рӯз бармегарданд.",dd:"рӯз",ds:"рӯз",
  b3t:"Манзил",b3h:"Такрор",b3p:"Он чи хуб медонед, аз рӯи саҳифаҳои мусҳаф давр мезанад — ҳеҷ чиз гум намешавад.",juz:"ҷузъ давр ба давр",
  k_mem:"Аз ёд",h_m1:"Бо овоз хонед.",h_m2:"Калимаҳо бо овози шумо кушода мешаванд.",
  s_mem:"Саҳифаи мусҳаф бо оятҳои пинҳон. Аз ёд хонед: калимаи дуруст кушода мешавад, хато қайд мешавад ва шуморо интизор мешавад.",
  pm1b:"Пайравӣ аз хондан.",pm1:"Аз матн хонед — равшанӣ ва саҳифаҳо аз паи овози шумо мераванд.",
  pm2b:"Худро бо овоз санҷед.",pm2:"Калимаҳои партофта, ивазшуда ва зиёдатӣ қайд мешаванд.",
  pm3b:"Дар худи телефон.",pm3:"Овози шумо дар дастгоҳ коркард мешавад ва нигоҳ дошта намешавад.",
  mem_note:"Барнома калимаҳоро муқоиса мекунад, на таҷвид ва ҳаракатҳоро. Он ҷои устодро намегирад.",
  s1k:"Имрӯз",s1a:"Барномаро кушоед.",s1b:"Дарс аллакай тайёр аст.",s1p:"Як корт: чиро омӯхтан, чиро такрор кардан ва чӣ қадар вақт мегирад. Ёдраскунӣ дар вақти шумо меояд ва агар дарс анҷом бошад, хомӯш мемонад.",
  s2k:"Нақша",s2a:"Нақша барои шумо.",s2b:"Бо санаи анҷом.",s2p:"Ҷузъи Амма, Ҷузъи Табарак, тамоми Қуръон ё сураҳои худатон. Суръатро бо шумораи оят дар рӯз ё сана муқаррар кунед ва бинед, ки кай тамом мекунед.",
  s3k:"Гӯш кардан",s3a:"Қориро гӯш кунед.",s3b:"Баъд навбати шумо.",s3p:"Ҳар калима ҳангоми хондан равшан мешавад. Ҳолати акси садо: қорӣ мехонад, баъд шумо. Порчаро чанд бор ки лозим бошад такрор кунед.",
  s4k:"Мусҳаф",s4a:"Мисли Қуръони чопӣ.",s4b:"Саҳифаҳо худ варақ мехӯранд.",s4p:"604 саҳифаи мусҳаф бо хатҳои чопӣ, таҷвиди рангин ё матни калон. Бо овоз хонед — равшанӣ аз паи овози шумо меравад.",
  s5k:"Маъно",s5a:"Маънои ҳар оят.",s5b:"Ба забони шумо.",s5p:"Тарҷумаи маъноҳо ба 24 забон аз манбаъҳои боэътимод ва тафсир: ас-Саъдӣ, Ибни Касир (мухтасар), ал-Мухтасар, ал-Муяссар.",
  s6k:"Ҳисобот",s6a:"Ҳисобот барои устод.",s6b:"Бо як ламс.",s6p:"Чиро омӯхтед, чиро такрор кардед ва дар куҷо душвор аст. Ҳамчун расм, PDF ё матн фиристед.",
  s7k:"Ҳар рӯз",s7a:"Ҳар рӯз як оят.",s7b:"Дар экрани шумо.",s7p:"Замина, виҷет ё огоҳиномаи ором бо оят — Қуръон тамоми рӯз пеши чашми шумост.",
  st1:"саҳифаи мусҳаф",st2:"оят, матни арабӣ дар дохил",st3:"забони тарҷума",st4:"забони барнома",
  k_gal:"Дохили барнома",h_g1:"Экранҳои ором.",h_g2:"Ҳеҷ чизи зиёдатӣ.",
  k_more:"Ва боз",h_mo1:"Ҳама чиз барои ҳифз.",h_mo2:"Дар як барномаи ором.",
  c1h:"Рамазон: таровеҳ ва хатм",c1p:"Хатм дар 30 шаб бо як ламс, як ҷузъ барои ҳар шаб ва дафтари таровеҳ.",
  c8h:"Қориёни машҳур",c8p:"Алафосӣ, Судайс, Шурайм, Абдулбосит, Миншовӣ ва дигарон.",
  c2h:"Тестҳо",c2p:"Оятро давом диҳед, ояти навбатиро гӯед, оятҳоро бо тартиб гузоред, оятҳои шабеҳро фарқ кунед.",
  c3h:"Пешрафт",c3p:"Рӯзҳо пайи ҳам, харитаи тамоми Қуръон ва пешрафт аз рӯи ҷузъҳо.",
  c4h:"Таҷвиди рангин",c4p:"Қоидаҳо дар саҳифа бо ранг нишон дода мешаванд, бо шарҳ.",
  c7h:"Ба забони шумо ва бе интернет",c7p:"Барнома бо панҷ забон аст. Матни арабӣ дар дохил аст; аудио ва тарҷумаҳоро пешакӣ боргирӣ кардан мумкин.",
  c6h:"Виҷетҳо ва ёдраскуниҳо",c6p:"Дарси имрӯз ва рӯзҳо пайи ҳам дар экрани асосӣ. Ёдраскунӣ дар вақти шумо — ва хомӯшӣ, агар дарс анҷом бошад.",
  k_get:"Имрӯз оғоз кунед",h_get1:"Дарси аввалатон —",h_get2:"дар як ламс.",s_get:"Интихоб кунед, ки чиро омӯзед, ва ҷадвалро барнома нигоҳ медорад.",
  qr1:"Дар назди компютер ҳастед?",qr2:"Бо камераи телефон скан кунед.",f_support:"Дастгирӣ",f_privacy:"Махфият"
 },
 uz: {
  n1:"Usul",n2:"Yoddan",n3:"Imkoniyatlar",n4:"Ekranlar",nav_cta:"Yuklab olish",
  pill:"Dars har tong tayyor",lead:"Yangi, yaqinda va takror — hifz doim shunday o‘rgatilgan. Ovoz chiqarib yoddan o‘qing, o‘rganganlaringiz siz bilan qoladi.",
  dl_on:"Yuklab oling:",get_on:"Mavjud:",
  pop1:"Bugungi dars",pop1s:"≈15 daq",b_new:"Yangi",b_rec:"Yaqinda",b_rev:"Takror",pop2:"Ixlos",pop2s:"4 oyat · yoddan",remember:"Esimda",
  k_blocks:"Sabaq · Sabqiy · Manzil",h_b1:"Uch qism.",h_b2:"Hech narsa unutilmaydi.",
  s_blocks:"Dars hifz doim o‘rgatilgandek tuzilgan: ozgina yangi, oxirgi haftalar yana bir bor va avval o‘rganilganlar aylanada.",
  b1t:"Sabaq",b1h:"Yangi",b1p:"Bugun uchun qisqa parcha. Tinglang, o‘qing, so‘ng 2–3 oyatlik qismlarda eslang.",
  b2t:"Sabqiy",b2h:"Yaqinda",b2p:"Oxirgi haftalardagi parchalar 1, 3, 7, 14 va 30 kundan keyin qaytadi.",dd:"kun",ds:"kun",
  b3t:"Manzil",b3h:"Takror",b3p:"Yaxshi biladiganlaringiz mus’haf sahifalari bo‘yicha aylanada takrorlanadi — hech narsa yo‘qolmaydi.",juz:"pora aylanada",
  k_mem:"Yoddan",h_m1:"Ovoz chiqarib o‘qing.",h_m2:"So‘zlar ovozingiz bilan ochiladi.",
  s_mem:"Oyatlari yashirilgan mus’haf sahifasi. Yoddan o‘qing: to‘g‘ri so‘z ochiladi, xato belgilanadi va sizni kutadi.",
  pm1b:"O‘qishni kuzatish.",pm1:"Matndan o‘qing — belgi va sahifalar ovozingizga ergashadi.",
  pm2b:"O‘zingizni ovoz bilan tekshiring.",pm2:"Tushib qolgan, almashgan va ortiqcha so‘zlar belgilanadi.",
  pm3b:"Telefoningizda.",pm3:"Ovozingiz qurilmada qayta ishlanadi va saqlanmaydi.",
  mem_note:"Ilova so‘zlarni solishtiradi, tajvid va harakatlarni emas. U ustozning o‘rnini bosmaydi.",
  s1k:"Bugun",s1a:"Ilovani oching.",s1b:"Dars allaqachon tayyor.",s1p:"Bitta kartochka: nimani o‘rganish, nimani takrorlash va qancha vaqt ketishi. Eslatma siz tanlagan vaqtda keladi, dars bajarilgan bo‘lsa jim turadi.",
  s2k:"Reja",s2a:"Sizga mos reja.",s2b:"Tugatish sanasi bilan.",s2p:"Amma porasi, Tabarak porasi, butun Qur’on yoki o‘z suralaringiz. Kuniga oyatlar sonini yoki sanani belgilang va qachon tugatishingizni ko‘ring.",
  s3k:"Tinglash",s3a:"Qorini tinglang.",s3b:"So‘ng navbat sizda.",s3p:"Har bir so‘z o‘qilayotganda ajratib ko‘rsatiladi. Aks-sado rejimi: qori o‘qiydi, keyin siz. Parchani kerakli marta takrorlang.",
  s4k:"Mus’haf",s4a:"Bosma Qur’on kabi.",s4b:"Sahifalar o‘zi varaqlanadi.",s4p:"Bosma shriftlarda 604 mus’haf sahifasi, rangli tajvid yoki katta, aniq matn. Ovoz chiqarib o‘qing — belgi ovozingizga ergashadi.",
  s5k:"Ma’no",s5a:"Har bir oyatning ma’nosi.",s5b:"O‘z tilingizda.",s5p:"Ishonchli manbalardan 24 tilda ma’nolar tarjimasi va tafsir: as-Sa’diy, Ibn Kasir (qisqartirilgan), al-Muxtasar, al-Muyassar.",
  s6k:"Hisobot",s6a:"Ustoz uchun hisobot.",s6b:"Bir bosishda.",s6p:"Nimani o‘rgandingiz, nimani takrorladingiz va qayerda qiyin. Rasm, PDF yoki matn sifatida yuboring.",
  s7k:"Har kuni",s7a:"Har kuni bitta oyat.",s7b:"Ekraningizda.",s7p:"Fon rasmi, vidjet yoki sokin bildirishnoma orqali oyat — Qur’on kun bo‘yi ko‘z oldingizda.",
  st1:"mus’haf sahifasi",st2:"oyat, arabcha matn ichida",st3:"tarjima tili",st4:"ilova tili",
  k_gal:"Ilova ichida",h_g1:"Sokin ekranlar.",h_g2:"Ortiqcha hech narsa.",
  k_more:"Yana",h_mo1:"Hifz uchun hammasi.",h_mo2:"Bitta sokin ilovada.",
  c1h:"Ramazon: taroveh va xatm",c1p:"Bir bosishda 30 kechalik xatm, har kecha uchun bir pora va taroveh daftari.",
  c8h:"Mashhur qorilar",c8p:"Alafasiy, Sudays, Shuraym, Abdulbosit, Minshoviy va boshqalar.",
  c2h:"Testlar",c2p:"Oyatni davom ettiring, keyingisini toping, oyatlarni tartiblang, o‘xshash oyatlarni farqlang.",
  c3h:"Natijalar",c3p:"Ketma-ket kunlar, butun Qur’on xaritasi va poralar bo‘yicha natija.",
  c4h:"Rangli tajvid",c4p:"Qoidalar sahifada rang bilan, izohi bilan ko‘rsatiladi.",
  c7h:"O‘z tilingizda va internetsiz",c7p:"Ilova besh tilda. Arabcha matn ichida; audio va tarjimalarni oldindan yuklab olish mumkin.",
  c6h:"Vidjetlar va eslatmalar",c6p:"Bugungi dars va ketma-ket kunlar bosh ekranda. Eslatma siz tanlagan vaqtda — dars bajarilgan bo‘lsa, jimlik.",
  k_get:"Bugun boshlang",h_get1:"Birinchi darsingiz",h_get2:"bir bosishda.",s_get:"Nimani o‘rganishni tanlang, jadvalni ilova o‘zi yuritadi.",
  qr1:"Kompyuterdamisiz?",qr2:"Telefon kamerasi bilan skanerlang.",f_support:"Yordam",f_privacy:"Maxfiylik"
 }
};

/* v5 (Tarteel-like page): new keys. tr / tg / uz: working version, needs a native read. */
Object.assign(window.QH_T.ru, {
  lead2: "Листайте мусхаф, читайте по памяти голосом и понимайте смысл каждого аята.",
  dl_btn: "Скачать Quran Hifz", strip: "Что умеет Quran Hifz", faq: "Частые вопросы",
  q1: "Как работает «По памяти»?", q2: "Мой голос записывается?", q3: "Откуда переводы смыслов?", q4: "Работает без интернета?",
  photo: "Фото"
});
Object.assign(window.QH_T.tr, {
  lead2: "Mushafın sayfalarını çevirin, ezberden sesli okuyun ve her ayetin mealini anlayın.",
  dl_btn: "Quran Hifz’ı indirin", strip: "Quran Hifz neler yapar", faq: "Sık sorulan sorular",
  q1: "“Ezberden” nasıl çalışır?", q2: "Sesim kaydediliyor mu?", q3: "Mealler nereden geliyor?", q4: "İnternetsiz çalışır mı?",
  photo: "Fotoğraflar"
});
Object.assign(window.QH_T.tg, {
  lead2: "Мусҳафро варақ занед, аз ёд бо овоз хонед ва маънои ҳар оятро фаҳмед.",
  dl_btn: "Quran Hifz-ро боргирӣ кунед", strip: "Quran Hifz чӣ кор карда метавонад", faq: "Саволҳои маъмул",
  q1: "«Аз ёд» чӣ тавр кор мекунад?", q2: "Овози ман сабт мешавад?", q3: "Тарҷумаи маъноҳо аз куҷоянд?", q4: "Бе интернет кор мекунад?",
  photo: "Аксҳо"
});
Object.assign(window.QH_T.uz, {
  lead2: "Mus’haf sahifalarini varaqlang, yoddan ovoz chiqarib o‘qing va har bir oyatning ma’nosini tushuning.",
  dl_btn: "Quran Hifz’ni yuklab oling", strip: "Quran Hifz nimalar qila oladi", faq: "Ko‘p beriladigan savollar",
  q1: "“Yoddan” qanday ishlaydi?", q2: "Ovozim yozib olinadimi?", q3: "Ma’nolar tarjimalari qayerdan olingan?", q4: "Internetsiz ishlaydimi?",
  photo: "Suratlar"
});
