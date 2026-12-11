"""Builds the language pages of quranhifz.net from index.html (the English page, the source) and assets/i18n/<lang>.json.

  python3 _tools/build_pages.py        (run from the site root, after any change to index.html or a translation file)

Texts: every visible string in index.html carries data-i="key" (its content, may hold <strong>/<small>); alt and aria-label
attributes carry data-i-alt="key" / data-i-aria="key". English lives in the markup and is exported to assets/i18n/en.json
(plus meta_title and meta_desc, kept below), the source for translators. assets/i18n/<lang>.json is a flat {key: text};
a missing key falls back to English and is printed.

- index.html (English, the root) gets its SEO head block, the redirect to the visitor's language, the language lists;
- <code>/index.html for every other language: texts written into the markup (search engines and link previews read them),
  html lang/dir, title, description, canonical, hreflang, Open Graph; paths one level up;
- sitemap.xml and robots.txt.
"""
import datetime, html, json, os, re, sys

SITE = "https://quranhifz.net/"
LANGS = [("en", "English"), ("ar", "العربية"), ("tr", "Türkçe"), ("fa", "فارسی"), ("ru", "Русский"), ("fr", "Français"),
         ("ms", "Bahasa Melayu"), ("uz", "Oʻzbekcha"), ("sw", "Kiswahili"), ("de", "Deutsch"), ("zh", "中文"), ("tg", "Тоҷикӣ"),
         ("bs", "Bosanski"), ("pt", "Português"), ("ta", "தமிழ்"), ("uk", "Українська"), ("vi", "Tiếng Việt"), ("ja", "日本語")]
CODES = [c for c, _ in LANGS]
RTL = {"ar", "fa"}
OG_LOCALE = {"en": "en_US", "ar": "ar_AR", "tr": "tr_TR", "fa": "fa_IR", "ru": "ru_RU", "fr": "fr_FR", "ms": "ms_MY", "uz": "uz_UZ",
             "sw": "sw_KE", "de": "de_DE", "zh": "zh_CN", "tg": "tg_TJ", "bs": "bs_BA", "pt": "pt_BR", "ta": "ta_IN", "uk": "uk_UA",
             "vi": "vi_VN", "ja": "ja_JP"}
RU_DOCS = {"ru", "tg", "uz"}  # these languages have Russian-language privacy and support pages
META_EN = {"meta_title": "Quran Memorization App for iPhone & Android | Quran Hifz",
           "meta_desc": "Quran Hifz is a hifz app for iPhone and Android: memorize the Quran with one lesson a day, recite from memory by voice and read each ayah's meaning."}

os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
e = lambda s: html.escape(s, quote=True)

src = open("index.html", encoding="utf-8").read()
# strip the generated parts: they are rebuilt below
src = re.sub(r"<!--seo-->.*?<!--/seo-->", "<!--seo-->\n<!--/seo-->", src, flags=re.S)
src = re.sub(r"\n?<script>/\* the visitor's language.*?</script>", "", src, flags=re.S)  # old copies of the redirect
src = re.sub(r"<!--langmenu-->.*?<!--/langmenu-->", "<!--langmenu--><!--/langmenu-->", src, flags=re.S)
src = re.sub(r"<!--langfoot-->.*?<!--/langfoot-->", "<!--langfoot--><!--/langfoot-->", src, flags=re.S)
src = re.sub(r'<html [^>]*>', '<html lang="en" dir="ltr" data-base="">', src, count=1)

TEXT = re.compile(r'(<(\w+)\b[^>]*?\sdata-i="([^"]+)"[^>]*>)(.*?)(</\2>)', re.S)
EN = dict(META_EN)
for m in TEXT.finditer(src):
    EN[m.group(3)] = m.group(4)
for m in re.finditer(r'<[^>]*\sdata-i-(alt|aria)="([^"]+)"[^>]*>', src):
    a = "alt" if m.group(1) == "alt" else "aria-label"
    v = re.search(r'\s' + a + r'="([^"]*)"', m.group(0))
    EN[m.group(2)] = html.unescape(v.group(1)) if v else ""
os.makedirs("assets/i18n", exist_ok=True)
json.dump(EN, open("assets/i18n/en.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
open("assets/i18n/en.json", "a").write("\n")


def load(c):
    p = f"assets/i18n/{c}.json"
    return json.load(open(p, encoding="utf-8")) if os.path.exists(p) else {}


def url(c):
    return SITE if c == "en" else f"{SITE}{c}/"


def safe_html(s):
    """text with only <strong> and <small> allowed"""
    s = html.escape(s, quote=False)
    return re.sub(r"&lt;(/?)(strong|small)&gt;", r"<\1\2>", s)


STORE_IOS = "https://apps.apple.com/app/id6797550498"
STORE_PLAY = "https://play.google.com/store/apps/details?id=tj.app.quran_todo"
INSTAGRAM = "https://www.instagram.com/quran_hifz.app/"
LASTMOD = datetime.date.today().isoformat()


def plain(s):
    return html.unescape(re.sub(r"<[^>]+>", "", s)).strip()


def jsonld(c, T):
    page = url(c)
    alt = ["Quran Hifz", "QuranHifz"] + (["Коран Хифз"] if c == "ru" else [])
    app = lambda name, os_, store: {"@type": ["MobileApplication", "SoftwareApplication"], "@id": f"{SITE}#app-{name}",
        "name": "Quran Hifz", "operatingSystem": os_, "applicationCategory": "EducationalApplication", "url": store,
        "downloadUrl": store, "description": T["meta_desc"], "inLanguage": c, "image": SITE + "assets/icon.png",
        "offers": {"@type": "Offer", "price": "0", "priceCurrency": "USD"}, "publisher": {"@id": SITE + "#org"}}
    faq = [{"@type": "Question", "name": plain(T[f"q_{i}"]),
            "acceptedAnswer": {"@type": "Answer", "text": plain(T[f"a_{i}"])}} for i in range(1, 7)]
    graph = [
        {"@type": "WebSite", "@id": SITE + "#website", "name": "Quran Hifz", "alternateName": alt, "url": SITE, "inLanguage": c,
         "publisher": {"@id": SITE + "#org"}},
        {"@type": "Organization", "@id": SITE + "#org", "name": "Quran Hifz", "url": SITE,
         "logo": {"@type": "ImageObject", "url": SITE + "assets/icon.png", "width": 512, "height": 512},
         "sameAs": [INSTAGRAM, STORE_IOS, STORE_PLAY]},
        {"@type": "WebPage", "@id": page + "#webpage", "url": page, "name": T["meta_title"], "description": T["meta_desc"],
         "inLanguage": c, "isPartOf": {"@id": SITE + "#website"}, "about": {"@id": SITE + "#app-ios"},
         "primaryImageOfPage": {"@type": "ImageObject", "url": f"{SITE}assets/og/{c}.jpg", "width": 1200, "height": 630}},
        app("ios", "iOS", STORE_IOS), app("android", "Android", STORE_PLAY),
        {"@type": "FAQPage", "@id": page + "#faq", "inLanguage": c, "mainEntity": faq},
    ]
    return json.dumps({"@context": "https://schema.org", "@graph": graph}, ensure_ascii=False, indent=1).replace("</", "<\\/")


def seo(c, T):
    title, desc = T["meta_title"], T["meta_desc"]
    img = f"{SITE}assets/og/{c}.jpg"
    alts = "\n".join(f'<link rel="alternate" hreflang="{x}" href="{url(x)}">' for x in CODES)
    others = "\n".join(f'<meta property="og:locale:alternate" content="{OG_LOCALE[x]}">' for x in CODES if x != c)
    return f"""<!--seo-->
<title>{e(title)}</title>
<meta name="description" content="{e(desc)}">
<meta name="robots" content="index,follow,max-image-preview:large">
<link rel="canonical" href="{url(c)}">
{alts}
<link rel="alternate" hreflang="x-default" href="{SITE}">
<meta name="apple-itunes-app" content="app-id=6797550498">
<meta property="og:type" content="website">
<meta property="og:site_name" content="Quran Hifz">
<meta property="og:url" content="{url(c)}">
<meta property="og:title" content="{e(T.get("og_title") or title)}">
<meta property="og:description" content="{e(T.get("og_desc") or desc)}">
<meta property="og:image" content="{img}">
<meta property="og:image:width" content="1200">
<meta property="og:image:height" content="630">
<meta property="og:image:alt" content="{e(title)}">
<meta property="og:locale" content="{OG_LOCALE[c]}">
{others}
<meta name="twitter:card" content="summary_large_image">
<meta name="twitter:title" content="{e(T.get("og_title") or title)}">
<meta name="twitter:description" content="{e(T.get("og_desc") or desc)}">
<meta name="twitter:image" content="{img}">
<meta name="twitter:image:alt" content="{e(title)}">
<script type="application/ld+json">
{jsonld(c, T)}
</script>
<!--/seo-->"""


REDIRECT = """
<script>/* the visitor's language: ?lang= > saved choice > device language; English stays here */
(function () {
  var C = %s, l = null;
  try {
    var q = new URLSearchParams(location.search).get("lang"), s = localStorage.getItem("qh_lang");
    if (C.indexOf(q) >= 0) l = q; else if (C.indexOf(s) >= 0) l = s;
    else {
      var a = navigator.languages && navigator.languages.length ? navigator.languages : [navigator.language || "en"];
      for (var i = 0; i < a.length && !l; i++) {
        var p = String(a[i]).toLowerCase().split("-")[0];
        p = { az: "tr", prs: "fa", id: "ms", be: "ru", kk: "ru", ky: "ru" }[p] || p;
        if (C.indexOf(p) >= 0) l = p;
      }
    }
  } catch (e) {}
  if (l && l !== "en") location.replace(l + "/" + location.hash);
})();</script>""" % json.dumps(CODES)

missing = {}


def page(c):
    T = dict(EN)
    tr = load(c) if c != "en" else {}
    miss = [k for k in EN if not tr.get(k)] if c != "en" else []
    if c != "en":
        T.update({k: v for k, v in tr.items() if v and k in EN})
        missing[c] = miss
    p = src
    if c != "en":
        def text(m):
            k = m.group(3)
            return m.group(1) + safe_html(T[k]) + m.group(5)
        p = TEXT.sub(text, p)

        def attr(m):
            tag = m.group(0)
            for kind, a in (("alt", "alt"), ("aria", "aria-label")):
                mm = re.search(r'\sdata-i-%s="([^"]+)"' % kind, tag)
                if mm:
                    tag = re.sub(r'(\s%s=")[^"]*(")' % a, lambda x: x.group(1) + e(T[mm.group(1)]) + x.group(2), tag, count=1)
            return tag
        p = re.sub(r'<[^>]*\sdata-i-(?:alt|aria)="[^"]+"[^>]*>', attr, p)
        p = p.replace('<html lang="en" dir="ltr" data-base="">', f'<html lang="{c}" dir="{"rtl" if c in RTL else "ltr"}" data-base="../">')
        if c in RU_DOCS:
            p = p.replace('href="support/"', 'href="support/ru.html"').replace('href="privacy/"', 'href="privacy/ru.html"')
        p = re.sub(r'((?:href|src|poster)=")(assets/|support/|privacy/|app/)', r"\1../\2", p)
    pre = "" if c == "en" else "../"
    def item(c2, n):
        h = pre + (c2 + "/" if c2 != "en" else "") or "./"
        return f'<li role="none"><a role="menuitem" href="{h}" lang="{c2}"' + (' dir="rtl"' if c2 in RTL else "") + (' aria-current="true"' if c2 == c else "") + f">{n}</a></li>"
    menu = "".join(item(c2, n) for c2, n in LANGS)
    foot = "".join(f'<li><a href="{pre + (c2 + "/" if c2 != "en" else "")}" lang="{c2}">{n}</a></li>'.replace('href=""', 'href="./"') for c2, n in LANGS)
    p = p.replace("<!--langmenu--><!--/langmenu-->", f"<!--langmenu-->{menu}<!--/langmenu-->")
    p = p.replace("<!--langfoot--><!--/langfoot-->", f"<!--langfoot-->{foot}<!--/langfoot-->")
    p = p.replace('<span>English</span></button>', f'<span>{dict(LANGS)[c]}</span></button>')
    head = seo(c, T)
    if c == "en":
        head = head.replace("<!--/seo-->", REDIRECT.strip("\n") + "\n<!--/seo-->")
    p = p.replace("<!--seo-->\n<!--/seo-->", head, 1)
    return p


for c in CODES:
    out = "index.html" if c == "en" else f"{c}/index.html"
    if c != "en":
        os.makedirs(c, exist_ok=True)
    open(out, "w", encoding="utf-8").write(page(c))

alts = "".join(f'\n    <xhtml:link rel="alternate" hreflang="{x}" href="{url(x)}"/>' for x in CODES)
sm = ['<?xml version="1.0" encoding="UTF-8"?>',
      '<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9" xmlns:xhtml="http://www.w3.org/1999/xhtml">']
for c in CODES:
    sm.append(f"  <url>\n    <loc>{url(c)}</loc>\n    <lastmod>{LASTMOD}</lastmod>{alts}\n    <xhtml:link rel=\"alternate\" hreflang=\"x-default\" href=\"{SITE}\"/>\n  </url>")
for extra in ("support/", "privacy/", "support/ru.html", "privacy/ru.html"):
    if os.path.exists(extra if extra.endswith("html") else extra + "index.html"):
        sm.append(f"  <url>\n    <loc>{SITE}{extra}</loc>\n    <lastmod>{LASTMOD}</lastmod>\n  </url>")
sm.append("</urlset>\n")
open("sitemap.xml", "w").write("\n".join(sm))
open("robots.txt", "w").write(f"User-agent: *\nAllow: /\n\nSitemap: {SITE}sitemap.xml\n")

print(f"pages: {len(CODES)}, keys: {len(EN)}")
for c in CODES[1:]:
    m = missing.get(c, [])
    print(f"  {c}: {'no file, all in English' if len(m) == len(EN) else ('complete' if not m else 'missing ' + str(len(m)) + ': ' + ', '.join(m))}")
