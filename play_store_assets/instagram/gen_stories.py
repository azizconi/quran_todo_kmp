# gen.py: Instagram posts + highlight stories in the onboarding (ShowcaseKit) look, rendered with headless Chrome.
import json, os, shutil, subprocess, sys
from pathlib import Path
D = Path(__file__).parent; REPO = Path.home() / "projects/quran_todo_kmp"
RAW = REPO / "play_store_assets/capture/raw_v4/ios/phone/en"
SHOT = D.parent / "shot.mjs"
(D / "html").mkdir(exist_ok=True); (D / "out").mkdir(exist_ok=True)
shutil.copy(REPO / "iosApp/iosApp/Fonts/manrope_variable.ttf", D / "html/manrope.ttf")
shutil.copy(REPO / "iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png", D / "html/icon.png")
CAP = D.parent / "cap/en"
for f in RAW.glob("*.png"): shutil.copy(f, D / "html" / f.name)
for f in CAP.glob("*.png"): shutil.copy(f, D / "html" / f.name)
for l in ("ru", "tr", "uz"): shutil.copy(RAW.parent / l / "13_feed.png", D / "html" / f"feed_{l}.png")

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
    elif kind == "fan":
        body += '<div style="position:absolute;left:0;top:0;width:%dpx;height:%dpx">' % (W, H)
        for (src, w, cx, top, rot, z) in img:
            bz = w * 8 / 346
            body += (f'<div class="ph" style="position:absolute;margin:0;left:{cx - w/2}px;top:{top}px;width:{w}px;height:{H - top + 200}px;'
                     f'padding:{bz}px {bz}px 0;border-radius:{w*58/346}px {w*58/346}px 0 0;z-index:{z};transform:rotate({rot}deg);transform-origin:50% 100%;'
                     f'box-shadow:inset 0 0 0 {w*2.2/346}px #34363c,0 20px 60px rgba(0,0,0,.35)">'
                     f'<div class="scr" style="border-radius:{w*50/346}px {w*50/346}px 0 0"><img src="{src}"></div></div>')
        body += "</div>"
    elif kind == "cta":
        body = (f'<div class="cta"><img src="icon.png"><div class="t" style="position:static;margin-top:70px">'
                f'<h1>{title}</h1><p>{line}</p></div>{extra}</div>')
    elif kind == "cover":
        body = f'<div class="cta" style="top:{H//2-170}px"><div style="font-size:300px;line-height:340px;font-weight:800">{title}</div></div>'
    html = f'<!doctype html><html><head><meta charset="utf-8"><style>{CSS % v}</style></head><body>{body}</body></html>'
    (D / "html" / f"{name}_{THEME}.html").write_text(html)
    return name, W, H

S = (1080, 1920)
jobs = [
    page("s_mushaf", *S, "clay", "Like the printed mushaf.", "Every page as in print.", "06_mushaf.png"),
    page("s_feed", *S, "forest", "Scroll the Quran.", "One ayah per screen, like a feed.", "13_feed.png"),
    page("s_lang", *S, "gold", "In your language.", "Reviewed translations and tafsir.",
         [("feed_ru.png", 430, 205, 740, -3, 1), ("feed_tr.png", 430, 875, 740, 3, 1), ("13_feed.png", 500, 540, 620, 0, 2)], kind="fan"),
    page("s_voice", *S, "ocean", "Read aloud.<br>The app listens.", "The highlight follows your voice.", "04_follow.png"),
    page("s_app", *S, "forest", "Quran Hifz", "On iPhone and Android.<br>Link in bio.", kind="cta"),
]
only = sys.argv[1:]
for name, W, H in jobs:
    if only and name not in only: continue
    url = (D / "html" / f"{name}_{THEME}.html").as_uri(); (D / "out" / THEME).mkdir(exist_ok=True)
    subprocess.run(["node", str(SHOT), url, str(D / "out" / THEME / f"{name}.png"), str(W), str(H), "0"], check=True)
    print("ok", name)
