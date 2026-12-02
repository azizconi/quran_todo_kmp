#!/usr/bin/env python3
"""ASO stage 2 (docs/redesign/ASO_PLAN.md §3.2, §4.3): store texts in languages the app UI does not have yet.

Source of truth for the texts below. Writes:
  app_store/<locale>/{name,subtitle,keywords,promotional_text,description}.txt  (ar-SA, en-GB, es-MX, fr-FR, id, ms)
  listing/<lang>.md  (Google Play: ar, es-419, fr-FR, id, ms)
Then run listing/check_listing.py. Every text says honestly which languages the app itself has.
Owner decision 2026-12-02: yes to these languages; no native reader, so a model reviews them (see ASO_PLAN.md).
"""
from pathlib import Path

HERE = Path(__file__).resolve().parent
TERMS = "https://www.apple.com/legal/internet-services/itunes/dev/stdeula/"
PRIVACY = "https://azizconi.github.io/quran_todo_kmp/privacy/"

# ---------------------------------------------------------------- Arabic
AR_BODY = """Quran Hifz يساعدك على حفظ القرآن الكريم خطوة بخطوة. كل يوم درس جاهز: حفظ جديد، ومراجعة القريب، ومراجعة البعيد. افتح المصحف، وشغّل «من الذاكرة» (From memory)، واقرأ غيبًا بصوتك: تظهر الآيات التي تلوتَها، وتُعلَّم الأخطاء.

لكل من يسعى إلى حفظ القرآن، ولطلاب التحفيظ والحلقات، ولمن يحفظ جزء عمّ مع أبنائه، ولمن يثبّت حفظه بالمراجعة.

درس حفظ كل يوم
• الجديد: مقطع قصير لليوم.
• القريب: مقاطع الأسابيع الأخيرة بعد 1 و3 و7 و14 و30 يومًا.
• البعيد: يُراجَع ما حفظته بالتناوب صفحةً صفحة.
يسير الدرس في مقاطع من 2–3 آيات: استمع، ثم اقرأ، ثم تذكّر. الآيات التي أخطأت فيها تعود حتى تثبت.

التسميع بالصوت
• «من الذاكرة»: صفحة من المصحف والآيات مخفية؛ اقرأ غيبًا فتظهر الآية الصحيحة ويُعلَّم الخطأ.
• «تابع قراءتي» (Follow my reading): اقرأ من المصحف فيتبع التظليل والصفحات صوتك.
• يقارن التطبيق الكلمات، ولا يتحقق من أحكام التجويد ولا من الحركات.
• يُعالَج صوتك على الجهاز ولا يُحفظ.

خطة تناسبك
جزء عمّ، أو جزء تبارك، أو القرآن كاملًا، أو سور تختارها. حدّد عدد الآيات في اليوم أو تاريخ الختم، وسيُظهر لك التطبيق متى تنتهي. والسور التي تحفظها تدخل المراجعة مباشرة.

اقرأ واستمع
• صفحات المصحف كما في المصحف المطبوع (604 صفحات).
• قرّاء منهم مشاري العفاسي والسديس والشريم وعبد الباسط والمنشاوي.
• تُظلَّل الكلمة أثناء التلاوة، مع تكرار المقطع.
• التجويد بالألوان.
• ترجمة معاني القرآن بـ24 لغة.

رمضان والختمة
• ختمة في 30 ليلة أو إلى تاريخ تختاره.
• «التراويح معي»: سجّل ما قرأه الإمام.

التقدم وتقرير للمعلّم
خريطة القرآن، والتقدم حسب الأجزاء، وسلسلة الأيام المتتالية، وتقرير لمعلّمك أو شيخك: صورة أو PDF أو نص.

لغات واجهة التطبيق: الإنجليزية والروسية والتركية والطاجيكية والأوزبكية؛ الواجهة بالعربية غير متوفرة بعد. نص القرآن الكريم بالعربية كاملًا داخل التطبيق ويعمل دون إنترنت.

Quran Hifz لا يغني عن المعلّم: التطبيق ينظّم الجدول، وقد يخطئ في التحقق."""

AR_SUB = f"""

اشتراك Hifz+
الدرس والقراءة والمصحف والاستماع والختمة ورمضان و«تابع قراءتي» وتقرير المعلّم تعمل دون اشتراك. يرفع Hifz+ الحدّ اليومي للتسميع بالصوت (دون اشتراك: تسميع واحد في اليوم)، ويضيف خطوة «تذكّر» بالصوت في الدرس، وسجلّ الأخطاء، والمراجعة الذكية.
السنة: 59.99 دولارًا (تجربة 7 أيام)، الشهر: 9.99 دولارًا، مدى الحياة: 149.99 دولارًا؛ قد يختلف السعر في بلدك. يُخصم المبلغ من Apple ID عند التأكيد، ويتجدد الاشتراك تلقائيًا ما لم يُوقَف التجديد قبل 24 ساعة على الأقل من نهاية الفترة؛ تُدار الاشتراكات من إعدادات Apple ID.
الشروط: {TERMS}
الخصوصية: {PRIVACY}"""

# ---------------------------------------------------------------- French
FR_BODY = """Quran Hifz vous aide à apprendre le Coran par cœur, étape par étape. Chaque jour, une leçon est prête : nouveau passage, révision récente et révision ancienne. Ouvrez le mushaf, activez « De mémoire » (From memory) et récitez à voix haute : les versets récités s'affichent, les erreurs sont marquées.

Pour celles et ceux qui veulent devenir hafiz, mémorisent le Juz Amma ou d'autres sourates du Saint Coran, apprennent avec un professeur ou reviennent au Coran.

UNE LEÇON DE HIFZ CHAQUE JOUR
• Nouveau : un court passage pour aujourd'hui.
• Récent : les passages des dernières semaines, après 1, 3, 7, 14 et 30 jours.
• Révision : ce que vous savez revient en boucle, page par page du mushaf.
La leçon avance par 2 à 3 versets : écoutez, lisez, rappelez-vous. Les versets mal récités reviennent jusqu'à ce qu'ils soient maîtrisés.

À VOIX HAUTE
• « De mémoire » : une page du mushaf aux versets masqués. Récitez : le verset juste s'affiche, l'erreur est marquée.
• « Suivre ma lecture » (Follow my reading) : lisez le texte, le surlignage et les pages suivent votre voix.
• L'application compare les mots, pas le tajwid ni les voyelles.
• Votre voix est traitée sur l'appareil et n'est pas enregistrée.

UN PLAN À VOTRE RYTHME
Juz Amma, Juz Tabarak, tout le Coran ou vos propres sourates. Fixez un nombre de versets par jour ou une date de fin, et voyez quand vous terminerez. Les sourates déjà connues passent directement en révision.

LIRE ET ÉCOUTER
• Les pages du mushaf comme dans le Coran imprimé (604 pages).
• Des récitateurs dont Mishary Alafasy, Soudais, Shuraym, Abdul Basit et Minshawi.
• Le mot est surligné pendant la récitation ; répétition d'un passage.
• Le tajwid en couleurs.
• La traduction du sens du Coran en 24 langues, dont le français.

RAMADAN ET KHATM
• Un khatm du Coran en 30 nuits ou pour une date choisie.
• « Tarawih avec moi » : notez ce que l'imam a lu.

PROGRÈS ET RAPPORT POUR VOTRE PROFESSEUR
Carte du Coran, progrès par juz, jours d'affilée et un rapport pour votre professeur : image, PDF ou texte.

Langues de l'application : anglais, russe, turc, tadjik et ouzbek ; l'interface n'est pas encore en français. Le texte arabe du Coran est intégré et fonctionne hors ligne.

Quran Hifz ne remplace pas un professeur : l'application tient le calendrier, et ses vérifications peuvent se tromper."""

FR_SUB = f"""

HIFZ+ (ABONNEMENT)
La leçon, la lecture, le mushaf, l'écoute, le khatm, le Ramadan, « Suivre ma lecture » et le rapport fonctionnent sans abonnement. Hifz+ lève la limite quotidienne des vérifications à voix haute (sans abonnement : une par jour) et ajoute l'étape « Se rappeler » à voix haute, l'historique des erreurs et la révision intelligente.
Année : 59,99 $ (essai de 7 jours), mois : 9,99 $, à vie : 149,99 $ ; le prix peut varier selon votre pays. Le paiement est prélevé sur votre compte Apple à la confirmation. L'abonnement se renouvelle automatiquement sauf si le renouvellement est désactivé au moins 24 heures avant la fin de la période ; gérez-le dans les réglages de votre compte Apple.
Conditions : {TERMS}
Confidentialité : {PRIVACY}"""

# ---------------------------------------------------------------- Spanish
ES_BODY = """Quran Hifz te ayuda a memorizar el Corán paso a paso. Cada día tienes una lección lista: pasaje nuevo, repaso reciente y repaso de lo aprendido. Abre el mushaf, activa «De memoria» (From memory) y recita en voz alta: las aleyas recitadas aparecen y los errores se marcan.

Para quien quiere llegar a ser hafiz, memoriza el Juz Amma u otras suras del Sagrado Corán, estudia con un maestro o vuelve al Corán.

UNA LECCIÓN DE HIFZ CADA DÍA
• Nuevo: un pasaje corto para hoy.
• Reciente: los pasajes de las últimas semanas, después de 1, 3, 7, 14 y 30 días.
• Repaso: lo que ya sabes vuelve en ciclo, por páginas del mushaf.
La lección avanza de 2 a 3 aleyas: escucha, lee, recuerda. Las aleyas con error vuelven hasta que se fijan.

EN VOZ ALTA
• «De memoria»: una página del mushaf con las aleyas ocultas. Recita: la aleya correcta aparece y el error se marca.
• «Seguir mi lectura» (Follow my reading): lee el texto: el resaltado y las páginas siguen tu voz.
• La app compara palabras, no el tajwid ni las vocales.
• Tu voz se procesa en el dispositivo y no se guarda.

UN PLAN A TU MEDIDA
Juz Amma, Juz Tabarak, todo el Corán o tus propias suras. Elige cuántas aleyas al día o una fecha final y mira cuándo terminarás. Las suras que ya sabes pasan directamente al repaso.

LEE Y ESCUCHA
• Páginas del mushaf como en el Corán impreso (604 páginas).
• Recitadores como Mishary Alafasy, Sudais, Shuraym, Abdul Basit y Minshawi.
• La palabra se resalta durante la recitación; repetición de un pasaje.
• Tajwid en colores.
• Traducción del significado del Corán a 24 idiomas (aún no al español).

RAMADÁN Y JATM
• Un jatm (khatm) del Corán en 30 noches o para una fecha.
• «Tarawih conmigo»: marca lo que leyó el imam.

PROGRESO E INFORME PARA TU MAESTRO
Mapa del Corán, progreso por juz, días seguidos y un informe para tu maestro: imagen, PDF o texto.

Idiomas de la app: inglés, ruso, turco, tayiko y uzbeko; la interfaz aún no está en español. El texto árabe del Corán está incluido y funciona sin internet.

Quran Hifz no reemplaza a un maestro: la app lleva el calendario y sus comprobaciones pueden equivocarse."""

ES_SUB = f"""

HIFZ+ (SUSCRIPCIÓN)
La lección, la lectura, el mushaf, la escucha, el jatm, Ramadán, «Seguir mi lectura» y el informe funcionan sin suscripción. Hifz+ quita el límite diario de comprobaciones en voz alta (sin suscripción: una al día) y añade el paso «Recordar» en voz alta, el historial de errores y el repaso inteligente.
Año: 59.99 US$ (prueba de 7 días), mes: 9.99 US$, de por vida: 149.99 US$; el precio en tu país puede variar. El pago se carga a tu cuenta de Apple al confirmar. La suscripción se renueva automáticamente salvo que desactives la renovación al menos 24 horas antes del final del período; adminístrala en la configuración de tu cuenta de Apple.
Términos: {TERMS}
Privacidad: {PRIVACY}"""

# ---------------------------------------------------------------- Indonesian
ID_BODY = """Quran Hifz membantu Anda menghafal Al-Quran langkah demi langkah. Setiap hari ada satu pelajaran: hafalan baru, murojaah dekat, dan murojaah jauh. Buka mushaf, aktifkan «Dari hafalan» (From memory), lalu baca dengan suara keras: ayat yang Anda baca terbuka, kesalahan ditandai.

Untuk santri tahfidz, siapa pun yang ingin menjadi hafiz Al-Quran, orang tua yang menghafal Juz Amma bersama anak, dan yang menjaga hafalan dengan murojaah.

PELAJARAN HAFALAN SETIAP HARI
• Baru: potongan pendek untuk hari ini.
• Dekat: hafalan beberapa minggu terakhir, setelah 1, 3, 7, 14, dan 30 hari.
• Murojaah: hafalan lama diulang bergiliran per halaman mushaf.
Pelajaran berjalan per 2–3 ayat: dengar, baca, ingat. Ayat yang salah kembali lagi sampai melekat.

SETORAN DENGAN SUARA
• «Dari hafalan»: halaman mushaf dengan ayat tertutup. Baca dari hafalan: ayat yang benar terbuka, kesalahan ditandai.
• «Ikuti bacaan saya» (Follow my reading): baca dari teks, sorotan dan halaman mengikuti suara Anda.
• Aplikasi membandingkan kata, bukan tajwid atau harakat.
• Suara Anda diproses di perangkat dan tidak disimpan.

RENCANA SESUAI ANDA
Juz Amma (juz 30), Juz Tabarak, seluruh Al-Quran, atau surat pilihan Anda. Atur jumlah ayat per hari atau tanggal khatam, dan lihat kapan Anda selesai. Surat yang sudah hafal langsung masuk murojaah.

BACA DAN DENGARKAN
• Halaman mushaf seperti Al-Quran cetak (604 halaman).
• Qari antara lain Mishary Alafasy, Sudais, Shuraym, Abdul Basit, dan Minshawi.
• Kata disorot saat qari membaca; ulangi potongan ayat.
• Tajwid berwarna.
• Terjemahan makna Al-Quran dalam 24 bahasa (bahasa Indonesia belum tersedia).

RAMADHAN DAN KHATAM
• Khatam Al-Quran dalam 30 malam atau sampai tanggal pilihan.
• «Tarawih bersama saya»: tandai yang dibaca imam.

PROGRES DAN LAPORAN UNTUK USTADZ
Peta Al-Quran, progres per juz, hari berturut-turut, dan laporan untuk ustadz Anda: gambar, PDF, atau teks.

Bahasa aplikasi: Inggris, Rusia, Turki, Tajik, dan Uzbek; antarmuka belum tersedia dalam bahasa Indonesia. Teks Arab Al-Quran sudah ada di dalam aplikasi dan bisa dipakai tanpa internet.

Quran Hifz tidak menggantikan guru: aplikasi mengatur jadwal, dan pemeriksaannya bisa keliru."""

ID_SUB = f"""

HIFZ+ (LANGGANAN)
Pelajaran, membaca, mushaf, mendengarkan, khatam, Ramadhan, «Ikuti bacaan saya», dan laporan bisa dipakai tanpa langganan. Hifz+ menghapus batas harian pemeriksaan suara (tanpa langganan: satu kali sehari) dan menambahkan langkah «Ingat» dengan suara, riwayat kesalahan, serta murojaah pintar.
Tahunan: US$59,99 (uji coba 7 hari), bulanan: US$9,99, seumur hidup: US$149,99; harga di negara Anda bisa berbeda. Pembayaran ditagih ke Akun Apple saat konfirmasi. Langganan diperpanjang otomatis kecuali perpanjangan dimatikan paling lambat 24 jam sebelum periode berakhir; kelola di pengaturan Akun Apple.
Ketentuan: {TERMS}
Privasi: {PRIVACY}"""

# ---------------------------------------------------------------- Malay
MS_BODY = """Quran Hifz membantu anda menghafaz Al-Quran langkah demi langkah. Setiap hari ada satu pelajaran: hafazan baharu, ulangan terkini dan murajaah. Buka mushaf, hidupkan «Dari ingatan» (From memory) dan baca dengan suara: ayat yang dibaca terbuka, kesilapan ditandakan.

Untuk pelajar tahfiz, sesiapa yang ingin menjadi hafiz Al-Quran, ibu bapa yang menghafaz Juz Amma bersama anak, dan yang menjaga hafazan dengan murajaah.

PELAJARAN HAFAZAN SETIAP HARI
• Baharu: petikan pendek untuk hari ini.
• Terkini: hafazan beberapa minggu lepas, selepas 1, 3, 7, 14 dan 30 hari.
• Murajaah: yang sudah dihafaz berulang mengikut halaman mushaf.
Pelajaran berjalan 2–3 ayat sekali: dengar, baca, ingat. Ayat yang silap kembali sehingga melekat.

TASMIK DENGAN SUARA
• «Dari ingatan»: halaman mushaf dengan ayat tersembunyi. Baca dari ingatan: ayat yang betul terbuka, kesilapan ditandakan.
• «Ikut bacaan saya» (Follow my reading): baca teks, sorotan dan halaman mengikut suara anda.
• Aplikasi membandingkan perkataan, bukan tajwid atau baris.
• Suara anda diproses pada peranti dan tidak disimpan.

RANCANGAN IKUT KEMAMPUAN ANDA
Juz Amma, Juz Tabarak, seluruh Al-Quran atau surah pilihan anda. Tetapkan bilangan ayat sehari atau tarikh khatam, dan lihat bila anda akan selesai. Surah yang sudah dihafaz terus masuk murajaah.

BACA DAN DENGAR
• Halaman mushaf seperti Al-Quran bercetak (604 halaman).
• Qari termasuk Mishary Alafasy, Sudais, Shuraym, Abdul Basit dan Minshawi.
• Perkataan disorot semasa bacaan; ulang petikan.
• Tajwid berwarna.
• Terjemahan makna Al-Quran dalam 24 bahasa, termasuk bahasa Melayu.

RAMADAN DAN KHATAM
• Khatam Al-Quran dalam 30 malam atau mengikut tarikh pilihan.
• «Tarawih bersama saya»: tandakan apa yang dibaca imam.

KEMAJUAN DAN LAPORAN UNTUK USTAZ
Peta Al-Quran, kemajuan mengikut juz, hari berturut-turut dan laporan untuk ustaz anda: gambar, PDF atau teks.

Bahasa aplikasi: Inggeris, Rusia, Turki, Tajik dan Uzbek; antara muka belum tersedia dalam bahasa Melayu. Teks Arab Al-Quran ada di dalam aplikasi dan boleh digunakan tanpa internet.

Quran Hifz tidak menggantikan guru: aplikasi menyusun jadual, dan semakannya boleh tersilap."""

MS_SUB = f"""

HIFZ+ (LANGGANAN)
Pelajaran, bacaan, mushaf, mendengar, khatam, Ramadan, «Ikut bacaan saya» dan laporan berfungsi tanpa langganan. Hifz+ menghapuskan had harian semakan suara (tanpa langganan: satu kali sehari) dan menambah langkah «Ingat» dengan suara, rekod kesilapan dan murajaah pintar.
Tahunan: US$59.99 (percubaan 7 hari), bulanan: US$9.99, seumur hidup: US$149.99; harga di negara anda mungkin berbeza. Bayaran dicaj kepada Akaun Apple semasa pengesahan. Langganan diperbaharui secara automatik melainkan pembaharuan dimatikan sekurang-kurangnya 24 jam sebelum tempoh tamat; urus dalam tetapan Akaun Apple.
Terma: {TERMS}
Privasi: {PRIVACY}"""

APP_STORE = {
    "ar-SA": dict(
        name="حفظ القرآن الكريم - Quran Hifz",
        subtitle="تحفيظ ومراجعة وتسميع بالصوت",
        keywords="قران,قرآن,مصحف,تجويد,جزء عم,تلاوة,سورة,آية,ختمة,تفسير,حافظ,مراجعة,تسميع,قراء,تراويح,ورد",
        promotional_text="درس حفظ كل يوم: جديد ومراجعة. اقرأ من المصحف غيبًا بصوتك، فتظهر الآيات الصحيحة وتُعلَّم الأخطاء. صوتك يُعالَج على الجهاز ولا يُحفظ.",
        description=AR_BODY + AR_SUB,
    ),
    "fr-FR": dict(
        name="Quran Hifz: Apprendre le Coran",
        subtitle="Mémoriser, tajwid et mushaf",
        keywords="par coeur,sourate,verset,hafiz,juz amma,recitateur,ramadan,tarawih,khatm,arabe,islam,musulman",
        promotional_text="Une leçon de hifz par jour et le mushaf « De mémoire » : récitez à voix haute, les versets lus s'affichent, les erreurs sont marquées. Votre voix reste sur l'appareil.",
        description=FR_BODY + FR_SUB,
    ),
    "es-MX": dict(
        name="Quran Hifz: Memorizar Corán",
        subtitle="Hafiz, tajwid y mushaf",
        keywords="tarawih,aprender,islam,musulman,sura,aleya,juz amma,recitador,ramadan,tafsir,de memoria,arabe",
        promotional_text="Una lección de hifz cada día y el mushaf «De memoria»: recita en voz alta, las aleyas leídas aparecen y los errores se marcan. Tu voz se procesa en el dispositivo.",
        description=ES_BODY + ES_SUB,
    ),
    "id": dict(
        name="Quran Hifz: Hafalan Al Quran",
        subtitle="Tahfidz, murojaah, tajwid",
        keywords="alquran,qur'an,mushaf,juz amma,juz 30,surat,ayat,mengaji,setoran,hafiz,tarawih,khatam,ramadhan,islam",
        promotional_text="Satu pelajaran hafalan setiap hari dan mushaf «Dari hafalan»: baca dengan suara, ayat yang benar terbuka, kesalahan ditandai. Suara Anda diproses di perangkat.",
        description=ID_BODY + ID_SUB,
    ),
    "ms": dict(
        name="Quran Hifz: Hafazan Al-Quran",
        subtitle="Tahfiz, murajaah dan tajwid",
        keywords="alquran,mushaf,juz amma,surah,ayat,mengaji,tasmik,hafiz,tarawih,khatam,ramadan,bacaan,islam,muslim",
        promotional_text="Satu pelajaran hafazan setiap hari dan mushaf «Dari ingatan»: baca dengan suara, ayat yang betul terbuka, kesilapan ditandakan. Suara anda diproses pada peranti.",
        description=MS_BODY + MS_SUB,
    ),
}

# en-GB is the default locale of most storefronts with many Muslims (Türkiye, Gulf, Egypt, Indonesia, Malaysia, Pakistan, India,
# Uzbekistan, Tajikistan, Kazakhstan) and an extra one in Russia, France, Germany, Mexico. Without it those storefronts fall back to
# en-US, so en-GB keeps the core English terms and adds the Central Asian spellings (Uzbekistan/Tajikistan/Kazakhstan index only en-GB).
EN_GB_KEYWORDS = "koran,коран,куръон,qur'on,quron,surah,ayah,juz amma,hifdh,memorise,tarawih,khatm,tafsir,islam,muslim"

PLAY = {
    "ar": ("العربية (ar)", "حفظ القرآن الكريم - Quran Hifz",
           "حفظ القرآن الكريم: درس يومي، تسميع بالصوت، مصحف، تجويد، قرّاء", AR_BODY,
           "التسميع «من الذاكرة» على صفحات المصحف\n• درس كل يوم: جديد وقريب وبعيد\n• ختمة في 30 ليلة و«التراويح معي»\n• تقرير للمعلّم"),
    "fr-FR": ("français (fr-FR)", "Quran Hifz: Apprendre le Coran",
              "Apprendre le Coran par cœur : leçon de hifz, récitation vocale, mushaf, tajwid", FR_BODY,
              "« De mémoire » à voix haute sur les pages du mushaf\n• Une leçon chaque jour : nouveau, récent, révision\n• Khatm en 30 nuits et « Tarawih avec moi »\n• Rapport pour votre professeur"),
    "es-419": ("español (es-419)", "Quran Hifz: Memorizar Corán",
               "Memoriza el Corán: lección de hifz, recitación en voz alta, mushaf, tajwid", ES_BODY,
               "«De memoria» en voz alta sobre las páginas del mushaf\n• Una lección cada día: nuevo, reciente, repaso\n• Jatm en 30 noches y «Tarawih conmigo»\n• Informe para tu maestro"),
    "id": ("Bahasa Indonesia (id)", "Quran Hifz: Hafalan Al Quran",
           "Hafalan Al-Quran: pelajaran harian, setoran dengan suara, mushaf, tajwid, qari", ID_BODY,
           "«Dari hafalan» dengan suara di halaman mushaf\n• Pelajaran setiap hari: baru, dekat, murojaah\n• Khatam 30 malam dan «Tarawih bersama saya»\n• Laporan untuk ustadz"),
    "ms": ("Bahasa Melayu (ms)", "Quran Hifz: Hafazan Al-Quran",
           "Hafazan Al-Quran: pelajaran harian, tasmik dengan suara, mushaf, tajwid, qari", MS_BODY,
           "«Dari ingatan» dengan suara pada halaman mushaf\n• Pelajaran setiap hari: baharu, terkini, murajaah\n• Khatam 30 malam dan «Tarawih bersama saya»\n• Laporan untuk ustaz"),
}

REVIEW_NOTE = ("> NEEDS NATIVE-SPEAKER REVIEW. Written for ASO stage 2 (docs/redesign/ASO_PLAN.md); checked by a model, "
               "not yet by a native reader. The app UI is not in this language: the text says so.")


def main():
    for loc, fields in APP_STORE.items():
        d = HERE / "app_store" / loc
        d.mkdir(parents=True, exist_ok=True)
        for key, value in fields.items():
            (d / f"{key}.txt").write_text(value + ("\n" if key == "name" else ""), encoding="utf-8")
    gb = HERE / "app_store" / "en-GB"
    gb.mkdir(exist_ok=True)
    us = HERE / "app_store" / "en-US"
    for f in ("name.txt", "subtitle.txt", "promotional_text.txt", "description.txt"):
        (gb / f).write_text((us / f).read_text(encoding="utf-8"), encoding="utf-8")
    (gb / "keywords.txt").write_text(EN_GB_KEYWORDS, encoding="utf-8")
    for lang, (label, title, short, body, whats_new) in PLAY.items():
        text = (f"# Google Play listing: {label}\n\n{REVIEW_NOTE}\n\n"
                f"Limits: title 30, short description 80, full description 4000, what's new 500. Checked by `check_listing.py`.\n\n"
                f"## Title\n{title}\n\n## Short description\n{short}\n\n## Full description\n{body}\n\n## What's new\n{whats_new}\n")
        (HERE / "listing" / f"{lang}.md").write_text(text, encoding="utf-8")
    print("written")


if __name__ == "__main__":
    main()
