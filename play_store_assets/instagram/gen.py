# gen.py: Instagram posts + highlight stories in the onboarding (ShowcaseKit) look, rendered with headless Chrome.
import json, os, shutil, subprocess, sys
from pathlib import Path
D = Path(__file__).parent; REPO = Path.home() / "projects/quran_todo_kmp"
RAW = REPO / "play_store_assets/capture/raw_v4/ios/phone/en"
SHOT = D.parent / "shot.mjs"
(D / "html").mkdir(exist_ok=True); (D / "out").mkdir(exist_ok=True)
shutil.copy(REPO / "iosApp/iosApp/Fonts/manrope_variable.ttf", D / "html/manrope.ttf")
shutil.copy(REPO / "iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png", D / "html/icon.png")
for f in RAW.glob("*.png"): shutil.copy(f, D / "html" / f.name)
for f in (D.parent / "cap/en").glob("*.png"): shutil.copy(f, D / "html" / ("c_" + f.name))
for l in ("en", "ru", "tr", "uz", "tg"): shutil.copy(RAW.parent / l / "13_feed.png", D / "html" / f"feed_{l}.png")

PAL = {"forest": ("#0a5843", "#0e6b52", "#2d8a6b"), "ocean": ("#124f60", "#1a6579", "#2c8196"),
       "gold": ("#7e5b1d", "#9a7128", "#b58a3e"), "clay": ("#8e3f27", "#b4573a", "#c9714f")}

THEME = os.environ.get("THEME", "grad")
TH = {"paper": dict(bg="#f6f4ec", fg="#16201c", sub="#0e6b52", glow="none"),
      "night": dict(bg="radial-gradient(circle at 50% 0%,#14513f,#0d1311 70%)", fg="#f4f1ea", sub="#ddb76a", glow="none"),
      "emerald": dict(bg="linear-gradient(180deg,#0e6b52,#0a5843)", fg="#ffffff", sub="#f3e7ca", glow="none"),
      "white": dict(bg="#ffffff", fg="#0d0d0c", sub="#5b5b57", glow="none")}
CSS = """@font-face{font-family:M;src:url(manrope.ttf)}
*{margin:0;padding:0;box-sizing:border-box}
body{width:%(W)dpx;height:%(H)dpx;overflow:hidden;font-family:M,sans-serif;color:%(fg)s;position:relative;
 background:%(bg)s;display:flex;flex-direction:column;align-items:center;padding-top:%(TOP)dpx}
body::before{content:"";position:absolute;inset:0;background:%(glow)s}
.t{position:relative;text-align:center;padding:0 56px}
h1{font-weight:800;font-size:%(FS)dpx;line-height:1.04;letter-spacing:-.03em}
p{font-weight:600;font-size:%(LS)dpx;line-height:1.22;color:%(sub)s;margin-top:%(GAP)dpx;letter-spacing:-.01em}
.ph{position:relative;flex:none;margin-top:%(PG)dpx;width:%(PW)dpx;height:%(PH)dpx;background:#08080a;
 padding:%(BZ)fpx %(BZ)fpx 0;border-radius:%(R1)fpx %(R1)fpx 0 0;
 box-shadow:inset 0 0 0 %(RIM)fpx #34363c,0 30px 80px rgba(0,0,0,.35),0 8px 24px rgba(0,0,0,.25)}
.scr{height:100%%;border-radius:%(R2)fpx %(R2)fpx 0 0;overflow:hidden;background:#f6f4ec;position:relative}
.scr img{width:100%%;display:block;position:absolute;left:0;top:var(--y,0)}
.zoom{position:absolute;left:60px;right:60px;border:2px solid rgba(22,32,28,.08);border-radius:44px;overflow:hidden;background:#f6f4ec;
 box-shadow:0 30px 80px rgba(0,0,0,.35);height:%(ZH)dpx}
.zoom img{position:absolute;width:var(--zw);left:var(--zx);top:var(--zy)}
.cta{position:absolute;left:0;right:0;top:%(CT)dpx;text-align:center}
.cta .t p{color:%(sub)s}
.cta img{width:%(IC)dpx;height:%(IC)dpx;border-radius:22.5%%;box-shadow:0 24px 70px rgba(0,0,0,.35)}
.pill{display:inline-block;margin-top:36px;padding:22px 44px;border-radius:999px;background:#fff;color:%(c2)s;font-weight:800;font-size:%(PS)dpx}
.brand{position:absolute;left:0;right:0;bottom:46px;text-align:center;font-weight:700;font-size:28px;opacity:.7}
.lg{font-size:%(LS2)dpx;font-weight:500;margin-top:30px}
"""

def page(name, W, H, pal, title, line, img=None, kind="phone", y=0, zoom=None, extra=""):
    c1, c2, c3 = PAL[pal]
    story = H > 1500
    PW = 800 if story else 720
    th = TH.get(THEME) or dict(bg=f"linear-gradient(180deg,{c1},{c2} 50%,{c3})", fg="#fff", sub="rgba(255,255,255,.88)",
        glow="radial-gradient(circle at 15% 4%,rgba(243,231,202,.26),rgba(243,231,202,0) 60%)")
    v = dict(W=W, H=H, c1=c1, c2=c2, c3=c3, TOP=270 if story else 76, FS=118 if story else 100, LS=56 if story else 48,
             LS2=40, GAP=22, PG=70 if story else 54, PW=PW, PT=640 if story else 370, PH=H, **th, BZ=PW * 8 / 346, R1=PW * 58 / 346, R2=PW * 50 / 346,
             RIM=PW * 2.2 / 346, ZH=560, CT=560 if story else 380, IC=300 if story else 260, PS=36)
    body = f'<div class="t"><h1>{title}</h1>' + (f"<p>{line}</p>" if line else "") + "</div>"
    if kind == "phone":
        body += f'<div class="ph"><div class="scr"><img src="{img}" style="--y:{y}px"></div></div>'
    elif kind == "zoom":
        for (zw, zx, zy, top, h) in zoom:
            body += f'<div class="zoom" style="top:{top}px;height:{h}px"><img src="{img}" style="--zw:{zw}px;--zx:{zx}px;--zy:{zy}px"></div>'
    elif kind == "multi":
        n = len(img); mw = 580 if story else 500; gap = 370 if story else 330
        body += f'<div style="position:relative;flex:none;width:100%;height:900px;margin-top:{v["PG"]}px">'
        order = sorted(range(n), key=lambda i: -abs(i - (n - 1) / 2))
        for i in order:
            off = (i - (n - 1) / 2) * gap; sc = 1 - abs(i - (n - 1) / 2) * 0.1; mid = abs(i - (n - 1) / 2) < .6
            body += (f'<div class="ph" style="position:absolute;left:calc(50% - {mw/2}px);top:0;width:{mw}px;height:{mw*2.17}px;margin:0;'
                     f'border-radius:{mw*58/346}px;padding:{mw*8/346}px;transform:translateX({off}px) scale({sc});transform-origin:50% 0;'
                     f'z-index:{10-int(abs(i-(n-1)/2)*2)}"><div class="scr" style="border-radius:{mw*50/346}px"><img src="{img[i]}"></div></div>')
        body += "</div>"
    elif kind == "cta":
        body = (f'<div class="cta"><img src="icon.png"><div class="t" style="position:static;margin-top:70px">'
                f'<h1>{title}</h1><p>{line}</p></div>{extra}</div>')
    elif kind == "cover":
        body = f'<div class="cta" style="top:{H//2-170}px"><div style="font-size:300px;line-height:340px;font-weight:800">{title}</div></div>'
    html = f'<!doctype html><html><head><meta charset="utf-8"><style>{CSS % v}</style></head><body>{body}</body></html>'
    (D / "html" / f"{name}_{THEME}.html").write_text(html)
    return name, W, H

P, S = (1080, 1350), (1080, 1920)
jobs = [
    # n1: the mushaf
    page("n1_1", *P, "clay", "Like the printed mushaf.", "Every page as in print.", "c_06_mushaf.png"),
    page("n1_2", *P, "clay", "Tajweed in colour.", "Each rule has its own colour.", "c_06_mushaf_b.png", y=-120),
    page("n1_3", *P, "clay", "Listen from any ayah.", "A reciter reads, you follow.", "c_06_mushaf_b.png", y=-560),
    # n2: scroll like a feed, many languages
    page("n2_1", *P, "ocean", "Scroll the Quran.", "One ayah per screen, like a feed.", "feed_en.png"),
    page("n2_2", *P, "ocean", "In your language.", "English, Russian, Turkish, Uzbek and more.", ["feed_ru.png", "feed_en.png", "feed_tr.png"], kind="multi"),
    page("n2_3", *P, "ocean", "Reviewed translations.", "From QuranEnc and official bodies.", "c_07_meaning_b.png"),
    page("sl_lang", *S, "ocean", "In your language.", "Reviewed translations and tafsir.", ["feed_ru.png", "feed_en.png", "feed_tr.png"], kind="multi"),
    # n3: voice
    page("n3_1", *P, "forest", "Read aloud.<br>The app listens.", "The highlight follows your voice.", "c_04_follow.png"),
    page("n3_2", *P, "forest", "Recite from memory.", "Each correct word opens.", "02_memory.png"),
    page("n3_3", *P, "forest", "A mistake is marked.", "And waits for you to fix it.", "02_memory.png", kind="zoom",
         zoom=[(1100, -70, -900, 420, 540), (1300, -20, -2335, 1010, 190)]),
    page("n3_4", *P, "forest", "Your voice stays<br>on the phone.", "Processed on the device.<br>Never saved.",
         kind="cta", extra='<p class="lg" style="padding:0 90px;opacity:.7">The app compares words, not tajweed. It does not replace a teacher.</p>'),
]
only = sys.argv[1:]
for name, W, H in jobs:
    if only and name not in only: continue
    url = (D / "html" / f"{name}_{THEME}.html").as_uri(); (D / "out" / THEME).mkdir(exist_ok=True)
    subprocess.run(["node", str(SHOT), url, str(D / "out" / THEME / f"{name}.png"), str(W), str(H), "0"], check=True)
    print("ok", name)
