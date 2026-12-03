"""Builds the language pages of the landing from index.html (the English page, the source) and assets/i18n.js.

  python3 _tools/build_pages.py        (run from the site root, after any change to index.html or i18n.js)

- index.html (English, the root) gets its SEO head block and the redirect to the visitor's language;
- <code>/index.html for every other language: the texts written into the markup (search engines and link previews read them),
  html lang/dir, title, description, canonical, hreflang, Open Graph; paths one level up;
- sitemap.xml and robots.txt.
"""
import html, json, re, subprocess, sys

SITE = "https://azizconi.github.io/quran_todo_kmp/"
OG_LOCALE = {"en": "en_US", "ar": "ar_AR", "tr": "tr_TR", "fa": "fa_IR", "ru": "ru_RU", "fr": "fr_FR", "ms": "ms_MY", "uz": "uz_UZ",
             "sw": "sw_KE", "de": "de_DE", "zh": "zh_CN", "tg": "tg_TJ", "bs": "bs_BA", "pt": "pt_BR", "ta": "ta_IN", "uk": "uk_UA",
             "vi": "vi_VN", "ja": "ja_JP"}

data = json.loads(subprocess.check_output(["node", "-e", """
global.window = {}; eval(require('fs').readFileSync('assets/i18n.js', 'utf8'));
console.log(JSON.stringify({langs: window.QH_LANGS, t: window.QH_T, h1: window.QH_H1}));"""]))
LANGS = [l["code"] for l in data["langs"]]
RTL = {l["code"] for l in data["langs"] if l.get("rtl")}

src = open("index.html", encoding="utf-8").read()
src = re.sub(r"\n?<!--seo-->.*?<!--/seo-->", "", src, flags=re.S)
src = re.sub(r'<html lang="[^"]*"( dir="[^"]*")?>', '<html lang="en">', src)
src = re.sub(r"\n?<script>window\.QH_FIXED[^<]*</script>", "", src)

# English texts from the markup
EN = {m.group(1): html.unescape(m.group(2)) for m in re.finditer(r'data-i="([^"]+)"[^>]*>([^<]*)<', src)}


def url(c):
    return SITE if c == "en" else f"{SITE}{c}/"


def h1_html(c):
    h = data["h1"][c]
    gap = "<wbr>" if c in ("zh", "ja") else " "
    return gap.join(h[:-1]) + gap + h[-1].replace(" class='s'", "")


def plain(s):
    return re.sub(r"<[^>]+>", "", s).replace("​", "")


def text(c, k):
    t = (data["t"].get(c) or {}).get(k)
    return t if t else EN.get(k, "")


def seo(c):
    title = "Quran Hifz — " + plain(h1_html(c).replace("<wbr>", "" if c in ("zh", "ja") else " "))
    desc = text(c, "lead2")
    e = lambda s: html.escape(s, quote=True)
    img = f"{SITE}assets/og/{c}.jpg"
    alts = "\n".join(f'<link rel="alternate" hreflang="{x}" href="{url(x)}">' for x in LANGS)
    return f"""<!--seo-->
<title>{e(title)}</title>
<meta name="description" content="{e(desc)}">
<link rel="canonical" href="{url(c)}">
{alts}
<link rel="alternate" hreflang="x-default" href="{SITE}">
<meta property="og:type" content="website">
<meta property="og:site_name" content="Quran Hifz">
<meta property="og:url" content="{url(c)}">
<meta property="og:title" content="{e(title)}">
<meta property="og:description" content="{e(desc)}">
<meta property="og:image" content="{img}">
<meta property="og:image:width" content="1200">
<meta property="og:image:height" content="630">
<meta property="og:locale" content="{OG_LOCALE.get(c, 'en_US')}">
<meta name="twitter:card" content="summary_large_image">
<meta name="twitter:image" content="{img}">
<!--/seo-->"""


# the head's old fixed tags are replaced by the block
src = re.sub(r"<title>.*?</title>\n", "", src)
src = re.sub(r'<meta (name="description"|property="og:[a-z:]+"|name="twitter:[a-z:]+") content="[^"]*">\n', "", src)
src = re.sub(r'<link rel="(canonical|alternate)"[^>]*>\n', "", src)

REDIRECT = """<!--seo-->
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
})();</script>
<!--/seo-->""" % json.dumps(LANGS)


def page(c):
    p = src
    if c != "en":
        p = p.replace('<html lang="en">', f'<html lang="{c}" dir="{"rtl" if c in RTL else "ltr"}">')
        p = re.sub(r'data-i="([^"]+)"([^>]*)>([^<]*)<', lambda m: f'data-i="{m.group(1)}"{m.group(2)}>{html.escape(text(c, m.group(1)), quote=False)}<', p)
        p = re.sub(r'((?:href|src|srcset)=")(assets/|support/|privacy/|app/)', r"\1../\2", p)
        p = p.replace('<script src="../assets/i18n.js">', f'<script>window.QH_FIXED="{c}"</script>\n<script src="../assets/i18n.js">')
    p = re.sub(r'<h1 id="h1">.*?</h1>', f'<h1 id="h1">{h1_html(c)}</h1>', p, flags=re.S)
    head = seo(c) + ("\n" + REDIRECT if c == "en" else "")
    p = p.replace('<meta name="viewport"', head + '\n<meta name="viewport"', 1)
    return p


import os
for c in LANGS:
    out = "index.html" if c == "en" else f"{c}/index.html"
    if c != "en":
        os.makedirs(c, exist_ok=True)
    open(out, "w", encoding="utf-8").write(page(c))

alts = lambda: "".join(f'\n    <xhtml:link rel="alternate" hreflang="{x}" href="{url(x)}"/>' for x in LANGS)
sm = ['<?xml version="1.0" encoding="UTF-8"?>',
      '<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9" xmlns:xhtml="http://www.w3.org/1999/xhtml">']
for c in LANGS:
    sm.append(f"  <url>\n    <loc>{url(c)}</loc>{alts()}\n    <xhtml:link rel=\"alternate\" hreflang=\"x-default\" href=\"{SITE}\"/>\n  </url>")
sm.append("</urlset>\n")
open("sitemap.xml", "w").write("\n".join(sm))
open("robots.txt", "w").write(f"User-agent: *\nAllow: /\n\nSitemap: {SITE}sitemap.xml\n")
print("pages:", len(LANGS))
