#!/usr/bin/env python3
"""Store screenshots v4 (App Store 6.9/6.5, Play phone/tablet7/tablet10, Play feature graphic), two concepts.

    python3 screens_v4/build_v4.py --style A --formats phone,appstore69 --placeholders      -> screens_v4/out/A/...
    python3 screens_v4/build_v4.py --concept --placeholders                                 -> screens_v4/concepts/
    python3 screens_v4/build_v4.py --style B --publish --langs ru                           -> final folders (contract)
    python3 screens_v4/build_v4.py --style A --check                                        -> pixel sizes of every output

Style A "v3+" : dark #050E0C, one accent glow per screen, big benefit headline (line 2 in the accent), faint Thuluth
                calligraphy mark, modern phone frame with the pop card lifted out of it.
Style B "light": ivory, deep green text, no device frame (screen cut out with a big radius), ogee lattice, soft shadows.
Screens 01 and 02 are one panorama: one wide canvas (shared background and one crossing element), split at the seam.

Input : capture/raw_v4/<platform>/<device>/<lang>/<id>.png (+ boxes.json, fractions), storyboard.json for default boxes,
        --placeholders maps missing captures to old ones (storyboard.json "placeholders").
        copy/<lang>.json for the texts. Arabic only from the PNGs of brand_v3 (PIL cannot shape Arabic).
No stars of any kind: ornaments are calligraphy, circles/rings and the ogee lattice.
Everything is drawn at 2x and scaled down.
"""
from __future__ import annotations

import argparse
import json
import math
import sys
from functools import lru_cache
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent                       # play_store_assets
RAW4 = ROOT / "capture" / "raw_v4"
BRAND = ROOT / "brand_v3"
S = 2

FONT_HEAVY = "/Library/Fonts/SF-Pro-Display-Heavy.otf"
FONT_BOLD = "/Library/Fonts/SF-Pro-Display-Bold.otf"
FONT_SEMI = "/Library/Fonts/SF-Pro-Display-Semibold.otf"

LOCALES = {"ru": "ru-RU", "en": "en-US", "tg": "tg", "uz": "uz", "tr": "tr-TR"}
SB = json.loads((HERE / "storyboard.json").read_text(encoding="utf-8"))

# ---------------------------------------------------------------- palettes
A_BG = (5, 14, 12)
A_TEXT = (244, 247, 245)
# accent: (colour, glow 1, glow 2)
A_PAL = {
    "emerald": ((61, 220, 151), (16, 120, 90), (30, 70, 160)),
    "gold": ((242, 193, 78), (150, 96, 20), (20, 110, 90)),
    "cyan": ((76, 200, 222), (14, 98, 130), (70, 50, 150)),
    "violet": ((172, 148, 255), (80, 52, 170), (20, 110, 110)),
    "sky": ((96, 160, 255), (30, 70, 180), (16, 120, 90)),
    "amber": ((255, 170, 80), (160, 80, 20), (110, 40, 120)),
}
B_IVORY, B_IVORY2 = (250, 247, 241), (243, 239, 231)
B_TEXT = (15, 61, 46)
B_GREEN = (16, 120, 90)
B_GOLD = (176, 120, 34)

# formats: size, store, platform folder, device folder, frame
FORMATS = {
    "phone": dict(size=(1080, 1920), store="play", platform="android", device="phone", frame="android"),
    "tablet7": dict(size=(1200, 1920), store="play", platform="android", device="tablet", frame="tablet"),
    "tablet10": dict(size=(1600, 2560), store="play", platform="android", device="tablet", frame="tablet"),
    "appstore69": dict(size=(1320, 2868), store="appstore", platform="ios", device="phone", frame="iphone"),
    "appstore65": dict(size=(1242, 2688), store="appstore", platform="ios", device="phone", frame="iphone", derived="appstore69"),
}
# frame geometry as fractions of the device width: bezel, rim, corner radius
FRAMES = {
    "android": dict(bezel=0.017, rim=0.005, R=0.125),
    "iphone": dict(bezel=0.012, rim=0.008, R=0.148),
    "tablet": dict(bezel=0.022, rim=0.005, R=0.045),
}


def P(v):
    return int(round(v * S))


@lru_cache(maxsize=None)
def font(path, px):
    return ImageFont.truetype(path, max(1, int(round(px * S))))


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def tw(text, f):
    return ImageDraw.Draw(Image.new("L", (1, 1))).textlength(text, font=f)


# ---------------------------------------------------------------- drawing helpers
def add_blob(img, cx, cy, r, color, alpha):
    """Soft radial glow pasted onto an opaque RGBA canvas (coordinates in S-pixels)."""
    d = int(2 * r)
    if d < 4:
        return
    g = Image.radial_gradient("L").resize((d, d), Image.Resampling.BILINEAR)
    m = g.point(lambda v: int(alpha * (1 - min(1.0, v / 181)) ** 2))
    img.paste(Image.new("RGBA", (d, d), color + (255,)), (int(cx - r), int(cy - r)), m)


def vgradient(size, top, bottom):
    g = Image.linear_gradient("L").resize(size)
    return Image.composite(Image.new("RGB", size, bottom), Image.new("RGB", size, top), g).convert("RGBA")


def rounded(img, radius):
    m = Image.new("L", img.size, 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, img.size[0] - 1, img.size[1] - 1), radius=radius, fill=255)
    out = img.convert("RGBA")
    out.putalpha(m)
    return out


def shadow(size, radius, blur, color, alpha, spread=0):
    pad = int(blur * 3 + spread)
    sh = Image.new("RGBA", (size[0] + 2 * pad, size[1] + 2 * pad), color + (0,))
    ImageDraw.Draw(sh).rounded_rectangle((pad - spread, pad - spread, pad + size[0] + spread, pad + size[1] + spread),
                                         radius=radius + spread, fill=color + (alpha,))
    return sh.filter(ImageFilter.GaussianBlur(blur)), pad


def overlay(img, layer, x, y):
    img.alpha_composite(layer, (int(x), int(y))) if x >= 0 and y >= 0 else _overlay_clip(img, layer, int(x), int(y))


def _overlay_clip(img, layer, x, y):
    sx, sy = max(0, -x), max(0, -y)
    if sx >= layer.width or sy >= layer.height:
        return
    img.alpha_composite(layer.crop((sx, sy, layer.width, layer.height)), (x + sx, y + sy))


@lru_cache(maxsize=None)
def _cal_alpha():
    return Image.open(BRAND / "cal-thuluth.png").convert("RGBA").split()[3]


def draw_mark(img, cx, cy, width, rot, c_top, c_bot, opacity):
    """Calligraphy mark (rendered PNG, white on alpha) tinted with a vertical gradient. Sizes in S-pixels."""
    a = _cal_alpha()
    h = int(width * a.height / a.width)
    a = a.resize((int(width), h), Image.Resampling.LANCZOS).point(lambda v: int(v * opacity))
    rgb = vgradient(a.size, c_top, c_bot).convert("RGB")
    layer = rgb.convert("RGBA")
    layer.putalpha(a)
    if rot:
        layer = layer.rotate(rot, resample=Image.Resampling.BICUBIC, expand=True)
    overlay(img, layer, cx - layer.width // 2, cy - layer.height // 2)


def lattice(img, color, alpha, cell, fade=True):
    """Ogee lattice (pointed S-curved diamonds). Pure curves, no stars. Sizes in S-pixels."""
    W, H = img.size
    a, b = cell / 2, cell * 0.68
    pts = []
    for i in range(25):
        t = i / 24
        p0, c1, c2, p3 = (0, -1), (0.12, -0.5), (0.88, -0.5), (1, 0)
        x = (1 - t) ** 3 * p0[0] + 3 * (1 - t) ** 2 * t * c1[0] + 3 * (1 - t) * t * t * c2[0] + t ** 3 * p3[0]
        y = (1 - t) ** 3 * p0[1] + 3 * (1 - t) ** 2 * t * c1[1] + 3 * (1 - t) * t * t * c2[1] + t ** 3 * p3[1]
        pts.append((x, y))
    L = Image.new("L", (W, H), 0)
    d = ImageDraw.Draw(L)
    lw = max(2, int(S * 1.6))
    rows = int(H / b) + 3
    cols = int(W / (2 * a)) + 3
    for j in range(-1, rows):
        for i in range(-1, cols):
            cx = i * 2 * a + (a if j % 2 else 0)
            cy = j * b
            for sx, sy in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
                d.line([(cx + sx * x * a, cy + sy * y * b) for x, y in pts], fill=255, width=lw)
    L = L.point(lambda v: int(v * alpha))
    if fade:   # stronger low on the canvas, almost gone behind the headline
        g = Image.linear_gradient("L").resize((W, H)).point(lambda v: int(70 + v * 0.7))
        from PIL import ImageChops
        L = ImageChops.multiply(L, g)
    img.paste(Image.new("RGBA", (W, H), color + (255,)), (0, 0), L)


def ring(img, cx, cy, r, width, color, alpha):
    layer = Image.new("RGBA", img.size, color + (0,))
    ImageDraw.Draw(layer).ellipse((cx - r, cy - r, cx + r, cy + r), outline=color + (alpha,), width=int(width))
    img.alpha_composite(layer)


def glow_curve(img, pts, width, c1, c2, alpha, blur):
    """Ribbon along a polyline with a horizontal colour gradient and a soft glow. S-pixels."""
    W, H = img.size
    m = Image.new("L", (W, H), 0)
    d = ImageDraw.Draw(m)
    d.line(pts, fill=255, width=int(width), joint="curve")
    glow = m.filter(ImageFilter.GaussianBlur(blur)).point(lambda v: int(v * alpha * 0.8))
    g = Image.linear_gradient("L").rotate(90, expand=True).resize((W, H))
    col = Image.composite(Image.new("RGB", (W, H), c2), Image.new("RGB", (W, H), c1), g.transpose(Image.FLIP_LEFT_RIGHT))
    img.paste(col.convert("RGBA"), (0, 0), glow)
    img.paste(col.convert("RGBA"), (0, 0), m.point(lambda v: int(v * alpha)))


# ---------------------------------------------------------------- backgrounds
def background(st, size, anchors, pair, W1, accents_b):
    """size: S-pixels of the whole canvas; anchors: [(x offset, accent key)] (S-pixels); W1: one screen width (S-pixels)."""
    Wt, H = size
    if st == "A":
        img = Image.new("RGBA", size, A_BG + (255,))
        for xo, acc in anchors:
            c, ga, gb = A_PAL[acc]
            add_blob(img, xo - 0.10 * W1, 0.80 * H, 0.95 * W1, ga, 255)
            add_blob(img, xo + 1.05 * W1, 0.96 * H, 0.90 * W1, gb, 235)
            add_blob(img, xo + 0.85 * W1, 0.02 * H, 0.62 * W1, ga, 70)
        if pair:
            c1, c2 = A_PAL[anchors[0][1]][0], A_PAL[anchors[1][1]][0]
            draw_mark(img, W1, int(0.30 * H), int(2.3 * W1), 6, lerp(c1, c2, 0.5), A_BG, 0.30)
            H1 = H
            pts = []
            for i in range(41):
                t = i / 40
                x = t * Wt
                y = H1 * (0.97 - 0.34 * t + 0.06 * math.sin(t * math.pi * 2.0) - 0.10 * math.sin(t * math.pi))
                pts.append((x, y))
            glow_curve(img, pts, P(8), c1, c2, 1.0, P(30))
        else:
            c = A_PAL[anchors[0][1]][0]
            draw_mark(img, int(0.66 * W1), int(0.17 * H), int(1.25 * W1), -6, lerp(c, A_BG, 0.1), A_BG, 0.26)
        top = Image.linear_gradient("L").resize((Wt, int(0.34 * H))).point(lambda v: int((255 - v) * 0.5))
        sh = Image.new("RGBA", top.size, A_BG + (255,))
        sh.putalpha(top)
        img.alpha_composite(sh, (0, 0))
        return img
    # light
    img = vgradient(size, B_IVORY, B_IVORY2)
    for xo, acc in anchors:
        col = B_GOLD if acc == "gold" else B_GREEN
        add_blob(img, xo + 0.5 * W1, 0.80 * H, 0.95 * W1, col, 46)
        add_blob(img, xo + 0.1 * W1, 0.05 * H, 0.60 * W1, col, 26)
    lattice(img, B_GREEN, 0.20, P(150), fade=True)
    if pair:
        ring(img, W1, int(0.47 * H), int(0.62 * W1), P(4), B_GOLD, 170)
        ring(img, W1, int(0.47 * H), int(0.70 * W1), P(2), B_GREEN, 130)
        draw_mark(img, W1, int(0.47 * H), int(1.15 * W1), 0, B_GREEN, (12, 80, 60), 0.10)
    else:
        draw_mark(img, int(0.66 * W1), int(0.17 * H), int(1.25 * W1), -6, B_GREEN, (12, 80, 60), 0.06)
    return img


# ---------------------------------------------------------------- headline, chip
def wrap_balanced(text, f, max_w, max_lines=2):
    """Lines of `text` for font f: one line if it fits, else the two-line split with the narrowest widest line
    (a break after a dash is preferred). An explicit \n in the copy wins."""
    if "\n" in text:
        return text.split("\n")
    limit = max_w * S
    if tw(text, f) <= limit:
        return [text]
    words = text.split()
    best = None
    for k in range(1, len(words)):
        a, b = " ".join(words[:k]), " ".join(words[k:])
        m = max(tw(a, f), tw(b, f))
        if a.endswith(("—", "-", ",")):
            m *= 0.9
        if max(tw(a, f), tw(b, f)) <= limit and (best is None or m < best[0]):
            best = (m, [a, b])
    return best[1] if best else wrap(text, f, max_w)


def fit_l1(texts, max_w, hmax, hmin):
    """Largest common size of the huge word: every l1 fits in <= 2 lines (room left for the dot), no hyphenation."""
    size = hmax
    while size > hmin:
        f = font(FONT_HEAVY, size)
        room = max_w - size * 0.34
        ok = True
        for t in texts:
            ls = wrap_balanced(t, f, room)
            if len(ls) > 2 or max(tw(x, f) for x in ls) > room * S:
                ok = False
                break
        if ok:
            break
        size -= 2
    return size


def fit_sub(lines, max_w, hmax, hmin, max_lines=2):
    size = hmax
    while size > hmin:
        f = font(FONT_BOLD, size)
        if all(len(wrap_balanced(t, f, max_w)) <= max_lines for t in lines):
            break
        size -= 1
    return size


def block_end(n1, n2, h1, h2, top):
    return top + 0.74 * h1 + (n1 - 1) * 0.96 * h1 + 0.20 * h1 + 0.80 * h2 + (n2 - 1) * 1.16 * h2 + 0.22 * h2


def draw_headline(img, xo, st, accent, l1, l2, h1, h2, margin, top):
    """l1: list of lines of the huge word (Heavy) + a coloured dot; l2: list of benefit lines in the accent colour."""
    d = ImageDraw.Draw(img)
    f1, f2 = font(FONT_HEAVY, h1), font(FONT_BOLD, h2)
    if st == "A":
        c1, c2, dot = A_TEXT, lerp(A_PAL[accent][0], A_TEXT, 0.08), A_PAL[accent][0]
    else:
        c1, c2 = B_TEXT, B_GOLD if accent == "gold" else B_GREEN
        dot = c2
    x = P(xo) + P(margin)
    b = top + 0.74 * h1
    for k, ln in enumerate(l1):
        d.text((x, P(b + k * 0.96 * h1)), ln, font=f1, fill=c1, anchor="ls")
    bl = b + (len(l1) - 1) * 0.96 * h1
    r = h1 * 0.115
    xe = x + tw(l1[-1], f1) + P(r * 0.55)
    d.ellipse((xe, P(bl - 2 * r), xe + P(2 * r), P(bl)), fill=dot)
    y = bl + 0.20 * h1 + 0.80 * h2
    for k, ln in enumerate(l2):
        d.text((x, P(y + k * 1.16 * h2)), ln, font=f2, fill=c2, anchor="ls")


def draw_chip(img, xo, st, accent, text, margin, y, h):
    if not text:
        return
    d = ImageDraw.Draw(img)
    f = font(FONT_SEMI, h * 0.50)
    pad = h * 0.45
    dot = h * 0.17
    w = tw(text, f) / S + 2 * pad + dot * 2 + h * 0.22
    x0, y0 = P(xo) + P(margin), P(y)
    box = (x0, y0, x0 + P(w), y0 + P(h))
    if st == "A":
        c = A_PAL[accent][0]
        d.rounded_rectangle(box, radius=P(h / 2), fill=lerp(A_BG, c, 0.16) + (255,), outline=c + (255,), width=P(1.6))
        tc, dc = lerp(c, A_TEXT, 0.35), c
    else:
        c = B_GOLD if accent == "gold" else B_GREEN
        d.rounded_rectangle(box, radius=P(h / 2), fill=(255, 255, 255, 255), outline=lerp(c, B_IVORY, 0.45) + (255,), width=P(1.6))
        tc, dc = B_TEXT, c
    cx, cy, r = x0 + P(pad + dot), y0 + P(h / 2), P(dot)
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=dc)
    d.text((cx + r + P(h * 0.22), cy), text, font=f, fill=tc, anchor="lm")


# ---------------------------------------------------------------- device + pop card
def build_device(st, shot, dw, frame, kind, island):
    """Returns (RGBA body at S-pixels, screen offset, scale raw->S-px). dw in S-pixels."""
    if st == "A":
        fr = FRAMES[frame]
        off = int(dw * (fr["bezel"] + fr["rim"]))
        R = int(dw * fr["R"])
        rim = int(dw * fr["rim"])
    else:
        off, rim = 0, 0
        R = int(dw * (0.036 if frame == "tablet" else 0.085))
    sw = dw - 2 * off
    scale = sw / shot.width
    sh = int(shot.height * scale)
    dh = sh + 2 * off
    body = Image.new("RGBA", (dw, dh), (0, 0, 0, 0))
    bd = ImageDraw.Draw(body)
    if st == "A":
        iph = frame == "iphone"
        m = Image.new("L", (dw, dh), 0)
        ImageDraw.Draw(m).rounded_rectangle((0, 0, dw - 1, dh - 1), radius=R, fill=255)
        g = Image.linear_gradient("L").resize((dw, dh)).point(lambda v: 150 + int(70 * abs(v / 255 - 0.3)))
        base = (176, 176, 182) if iph else (150, 154, 152)
        tintc = Image.merge("RGBA", tuple(g.point(lambda v, c=c: min(255, int(v * c / 160))) for c in base) + (Image.new("L", (dw, dh), 255),))
        body.paste(tintc, (0, 0), m)
        bd.rounded_rectangle((rim, rim, dw - 1 - rim, dh - 1 - rim), radius=R - rim, fill=(8, 10, 10, 255))
        bd.rounded_rectangle((rim + 1, rim + 1, dw - 2 - rim, dh - 2 - rim), radius=R - rim - 1, outline=(70, 76, 74, 255), width=1)
    screen = rounded(shot.resize((sw, sh), Image.Resampling.LANCZOS), R - off)
    body.alpha_composite(screen, (off, off))
    if st == "A":
        if frame == "android":
            cx, cy, cr = dw // 2, off + int(34 * scale), int(dw * 0.0185)
            bd.ellipse((cx - cr, cy - cr, cx + cr, cy + cr), fill=(6, 6, 8, 255))
            bd.ellipse((cx - cr // 2.4, cy - cr // 2.4, cx + cr // 2.4, cy + cr // 2.4), fill=(26, 30, 46, 255))
        elif frame == "iphone" and island:
            iw, ih = int(sw * 0.31), int(sw * 0.088)
            cx, cy = dw // 2, off + int(sw * 0.027) + ih // 2
            bd.rounded_rectangle((cx - iw // 2, cy - ih // 2, cx + iw // 2, cy + ih // 2), radius=ih // 2, fill=(0, 0, 0, 255))
        elif frame == "tablet":
            cr = int(dw * 0.004)
            bd.ellipse((dw // 2 - cr, off // 2 - cr, dw // 2 + cr, off // 2 + cr), fill=(30, 34, 40, 255))
    else:
        bd.rounded_rectangle((0, 0, dw - 1, dh - 1), radius=R, outline=(15, 61, 46, 40), width=max(1, S))
    return body, off, scale, R


def place_device(img, st, accent, body, x, y, R):
    dw, dh = body.size
    if st == "A":
        c = A_PAL[accent][0]
        g, pad = shadow((dw, dh), R, P(80), c, 120, spread=P(6))
        overlay(img, g, x - pad, y - pad + P(10))
        s, pad = shadow((dw, dh), R, P(46), (0, 0, 0), 200)
        overlay(img, s, x - pad, y - pad + P(30))
        # side buttons
    else:
        s, pad = shadow((dw, dh), R, P(70), (22, 60, 46), 85)
        overlay(img, s, x - pad + P(34), y - pad + P(70))
        s, pad = shadow((dw, dh), R, P(14), (22, 60, 46), 70)
        overlay(img, s, x - pad + P(4), y - pad + P(12))
    overlay(img, body, x, y)


def pop_card(img, st, accent, crop, pw, tilt, cx, cy, W1, xmin, xmax, top_min, bot_max):
    """Lays the cropped region (enlarged to pw S-px) over the canvas, centre (cx, cy) in canvas S-px, clamped to its screen."""
    ph = int(crop.height * pw / crop.width)
    Rc = int(pw * 0.042)
    card = rounded(crop.resize((pw, ph), Image.Resampling.LANCZOS), Rc)
    cd = ImageDraw.Draw(card)
    if st == "A":
        cd.rounded_rectangle((0, 0, pw - 1, ph - 1), radius=Rc, outline=(255, 255, 255, 70), width=P(1.5))
    else:
        cd.rounded_rectangle((0, 0, pw - 1, ph - 1), radius=Rc, outline=(15, 61, 46, 46), width=P(1.5))
    layers = []
    if st == "A":
        c = A_PAL[accent][0]
        g, pad = shadow((pw, ph), Rc, P(60), c, 110, spread=P(4))
        layers.append((g, pad, P(8)))
        s, pad = shadow((pw, ph), Rc, P(44), (0, 0, 0), 205)
        layers.append((s, pad, P(26)))
    else:
        s, pad = shadow((pw, ph), Rc, P(64), (22, 60, 46), 100)
        layers.append((s, pad, P(46)))
        s, pad = shadow((pw, ph), Rc, P(12), (22, 60, 46), 70)
        layers.append((s, pad, P(10)))
    pad = layers[0][1]
    lay = Image.new("RGBA", (pw + 2 * pad, ph + 2 * pad), (0, 0, 0, 0))
    for im, p, dy in layers:
        lay.alpha_composite(im, (pad - p, pad - p + dy))
    lay.alpha_composite(card, (pad, pad))
    if tilt:
        lay = lay.rotate(tilt, resample=Image.Resampling.BICUBIC, expand=True)
    # clamp: stay inside this screen (allow 3% bleed), below the chip row, above the bottom margin
    half_w = (pw * math.cos(math.radians(abs(tilt))) + ph * math.sin(math.radians(abs(tilt)))) / 2
    cx = min(max(cx, xmin + half_w - 0.03 * W1), xmax - half_w + 0.03 * W1)
    half_h = (ph * math.cos(math.radians(abs(tilt))) + pw * math.sin(math.radians(abs(tilt)))) / 2
    cy = min(max(cy, P(top_min) + half_h), P(bot_max) - half_h)
    overlay(img, lay, cx - lay.width // 2, cy - lay.height // 2)


# ---------------------------------------------------------------- one screen (foreground)
def draw_screen(img, xo, st, spec, pops):
    """xo: left of this screen on the canvas, final px. The pop card is queued in `pops` (drawn after every device).
    The phone sits at the same place on every screen (spec['ref_top'] = the tallest headline block of the set)."""
    W, H = spec["W"], spec["H"]
    shot = spec["shot"]
    accent = spec["accent"]
    h1, h2 = spec["h1"], spec["h2"]
    land = shot.width > shot.height
    margin = round(0.056 * W)
    top_pad = 0.045 * H
    end = block_end(len(spec["l1"]), len(spec["l2"]), h1, h2, top_pad)
    own_top = end + 0.022 * H
    min_top = spec["ref_top"]
    aspect = shot.height / shot.width
    if land:
        dw = round(0.90 * W)
        dev_h = dw * aspect + 2 * 0.027 * dw
        top = min_top + max(0.0, (H - min_top - dev_h) * 0.62)
    else:
        fmin = 0.74 if spec["frame"] != "tablet" else 0.70
        need = (H - min_top) / 0.90 / aspect
        dw = round(min(max(need, fmin * W), 0.90 * W))
        dev_h = dw * aspect * 1.03
        top = max(min_top, H - 0.90 * dev_h)
    shift = 0.38 * (top - own_top)
    draw_headline(img, xo, st, accent, spec["l1"], spec["l2"], h1, h2, margin, top_pad + shift)
    body, off, scale, R = build_device(st, shot, P(dw), spec["frame"], "land" if land else "port", spec["island"])
    dx = P(xo) + (P(W) - body.width) // 2
    dy = P(top)
    place_device(img, st, accent, body, dx, dy, R)
    box = spec["box"]
    if box:
        x0, y0, x1, y1 = box[0] * shot.width, box[1] * shot.height, box[2] * shot.width, box[3] * shot.height
        crop = shot.crop((round(x0), round(y0), round(x1), round(y1)))
        pw = int(min(0.94 * P(W), crop.width * scale * 1.34, spec["maxh"] * P(H) * crop.width / crop.height))
        ccx = dx + off + (box[0] + box[2]) / 2 * shot.width * scale
        ccy = dy + off + (box[1] + box[3]) / 2 * shot.height * scale
        pops.append(lambda: pop_card(img, st, accent, crop, pw, spec["tilt"], ccx, ccy, P(W), P(xo), P(xo + W),
                                     top_pad + shift + (end - top_pad) + 0.01 * H, H - 0.03 * H))


# ---------------------------------------------------------------- inputs
LAST_PLATFORM = "android"


def load_raw(fmt, lang, sid, placeholders):
    """Returns (PIL image, box fractions, is_placeholder) or None. Boxes of storyboard.json (checked by eye) win over boxes.json.
    Fallbacks: ios/<device> -> android/<device> -> android/phone; then (only with --placeholders) the old captures."""
    f = FORMATS[fmt]
    alias = SB["screens"][sid].get("raw", sid)
    cands = [(f["platform"], f["device"])]
    if f["platform"] == "ios":
        cands.append(("android", "phone"))
    if f["device"] == "tablet":
        cands.append(("android", "phone"))
    for plat, dev in cands:
        d = RAW4 / plat / dev / lang
        for name in (alias, sid):
            p = d / f"{name}.png"
            if p.exists():
                bj = json.loads((d / "boxes.json").read_text()) if (d / "boxes.json").exists() else {}
                # iOS: the boxes of the iOS capture; Android: the storyboard boxes (checked by eye) win over the driver's
                if plat == "ios":
                    box = SB.get("boxes_ios", {}).get(sid) or bj.get(name) or bj.get(sid) or SB["boxes"].get(sid)
                else:
                    box = SB["boxes"].get(sid) or bj.get(name) or bj.get(sid)
                global LAST_PLATFORM
                LAST_PLATFORM = plat
                return Image.open(p).convert("RGB"), box, False
    if placeholders:
        ph = SB["placeholders"][sid]
        return Image.open(ROOT / ph["src"]).convert("RGB"), ph["box"], True
    print("MISSING", sid, fmt)
    return None


def load_copy(lang):
    p = HERE / "copy" / f"{lang}.json"
    if not p.exists():
        print(f"no copy/{lang}.json, using ru")
        p = HERE / "copy" / "ru.json"
    return json.loads(p.read_text(encoding="utf-8"))


def accent_for(st, sid):
    a = SB["screens"][sid]["accent"]
    if st == "A":
        return a
    return "gold" if SB["order"].index(sid) % 2 else "emerald"


def render_set(st, fmt, lang, ids, placeholders):
    """Renders `ids` for one format; returns {id: final-size PIL image}. Panorama pair is one wide canvas split at the seam."""
    f = FORMATS[fmt]
    W, H = f["size"]
    copy = load_copy(lang)
    margin = round(0.056 * W)
    l1s = [copy["screens"][k]["l1"] for k in SB["order"]]
    l2s = [copy["screens"][k]["l2"] for k in SB["order"]]
    h1 = fit_l1(l1s, W - 2 * margin, 0.19 * W, 0.08 * W)
    h2 = fit_sub(l2s, W - 2 * margin, 0.056 * W, 0.04 * W)
    f1, f2 = font(FONT_HEAVY, h1), font(FONT_BOLD, h2)

    def lines_of(sid):
        c = copy["screens"][sid]
        return wrap_balanced(c["l1"], f1, W - 2 * margin - h1 * 0.34), wrap_balanced(c["l2"], f2, W - 2 * margin)

    ref_top = max(block_end(len(lines_of(k)[0]), len(lines_of(k)[1]), h1, h2, 0.045 * H) for k in SB["order"]) + 0.022 * H
    pano = [s for s in SB["panorama"] if s in ids]
    groups = [pano] if len(pano) == 2 else []
    groups += [[s] for s in ids if s not in pano or len(pano) < 2]
    out = {}
    for g in groups:
        specs = []
        for sid in g:
            raw = load_raw(fmt, lang, sid, placeholders)
            if raw is None:
                continue
            shot, box, isph = raw
            l1, l2 = lines_of(sid)
            specs.append(dict(W=W, H=H, shot=shot, box=box, accent=accent_for(st, sid), h1=h1, h2=h2, l1=l1, l2=l2,
                              ref_top=ref_top, maxh=SB["screens"][sid].get("maxh", 0.42),
                              tilt=SB["screens"][sid]["tilt"], frame=f["frame"], island=isph, sid=sid))
        if not specs:
            continue
        n = len(specs)
        img = background(st, (P(W) * n, P(H)), [(P(W) * i, sp["accent"]) for i, sp in enumerate(specs)], n == 2, P(W), None)
        pops = []
        for i, sp in enumerate(specs):
            draw_screen(img, W * i, st, sp, pops)
        for job in pops:
            job()
        for i, sp in enumerate(specs):
            part = img.crop((P(W) * i, 0, P(W) * (i + 1), P(H))).resize((W, H), Image.Resampling.LANCZOS).convert("RGB")
            out[sp["sid"]] = part
    return out


def to_65(im):
    k = 1242 / im.width
    return im.resize((1242, round(im.height * k)), Image.Resampling.LANCZOS).crop((0, 0, 1242, 2688))


# ---------------------------------------------------------------- feature graphic
def split_title(t):
    for sep in (" — ", " - ", " – "):
        if sep in t:
            a, b = t.split(sep, 1)
            return a, b
    return t, ""


def wrap(text, f, max_w):
    words, lines, cur = text.split(), [], ""
    for w_ in words:
        t = (cur + " " + w_).strip()
        if tw(t, f) <= max_w * S or not cur:
            cur = t
        else:
            lines.append(cur)
            cur = w_
    if cur:
        lines.append(cur)
    return lines


def render_banner(st, lang, placeholders):
    """Feature graphic 1024x500: brand word + tagline + one line on the left; on the right a phone with the frozen
    'По памяти' screen and a large crop of its panel."""
    BW, BH = 1024, 500
    copy = load_copy(lang)
    raw = load_raw("phone", lang, "02_memory", placeholders)
    if raw is None:
        return None
    shot, box, isph = raw
    bn = copy["banner"]
    size = (P(BW), P(BH))
    if st == "A":
        c, ga, gb = A_PAL["emerald"]
        img = Image.new("RGBA", size, A_BG + (255,))
        add_blob(img, P(-30), P(560), P(560), ga, 255)
        add_blob(img, P(1040), P(300), P(520), A_PAL["sky"][1], 235)
        add_blob(img, P(720), P(560), P(380), lerp(ga, gb, 0.5), 140)
        draw_mark(img, P(560), P(150), P(620), -8, lerp(c, A_BG, 0.1), A_BG, 0.26)
        tcol, scol = A_TEXT, lerp(c, A_TEXT, 0.08)
    else:
        img = vgradient(size, B_IVORY, B_IVORY2)
        add_blob(img, P(150), P(520), P(460), B_GREEN, 46)
        add_blob(img, P(980), P(60), P(380), B_GOLD, 40)
        lattice(img, B_GREEN, 0.20, P(120), fade=False)
        draw_mark(img, P(560), P(150), P(620), -8, B_GREEN, (12, 80, 60), 0.09)
        tcol, scol = B_TEXT, B_GREEN
    d = ImageDraw.Draw(img)
    word = bn.get("title", "")
    x, mw = 56, 440
    hs = 170
    while tw(word, font(FONT_HEAVY, hs)) > (mw - 46) * S:
        hs -= 4
    tag = bn.get("tag", "")
    ts = 40
    while ts > 32 and tw(tag, font(FONT_BOLD, ts)) > 452 * S:
        ts -= 1
    lines_t = wrap(tag, font(FONT_BOLD, ts), 452)
    subf = font(FONT_SEMI, 25)
    sub = wrap(bn.get("sub", ""), subf, 390)
    block = hs * 0.74 + 22 + len(lines_t) * ts * 1.14 + 20 + len(sub) * 25 * 1.3
    y = (BH - block) / 2
    base = y + hs * 0.74
    wf = font(FONT_HEAVY, hs)
    d.text((P(x), P(base)), word, font=wf, fill=tcol, anchor="ls")
    r = hs * 0.115
    xe = P(x) + tw(word, wf) + P(r * 0.5)
    d.ellipse((xe, P(base - 2 * r), xe + P(2 * r), P(base)), fill=A_PAL["emerald"][0] if st == "A" else B_GOLD)
    ty = base + 22 + ts * 0.85
    for k, ln in enumerate(lines_t):
        d.text((P(x), P(ty + k * ts * 1.14)), ln, font=font(FONT_BOLD, ts), fill=tcol, anchor="ls")
    sy = ty + (len(lines_t) - 1) * ts * 1.14 + 20 + 25
    for k, ln in enumerate(sub):
        d.text((P(x), P(sy + k * 25 * 1.3)), ln, font=subf, fill=scol, anchor="ls")
    pdw = 340
    body, off, scale, R = build_device(st, shot, P(pdw), "android", "port", isph)
    lay = Image.new("RGBA", (body.width + P(300), body.height + P(300)), (0, 0, 0, 0))
    place_device(lay, st, "emerald", body, P(150), P(150), R)
    lay = lay.rotate(4, resample=Image.Resampling.BICUBIC, expand=True)
    overlay(img, lay, P(840) - lay.width // 2, P(40) - P(150))
    cb = bn.get("crop") or [0.02, 0.765, 0.98, 0.975]
    crop = shot.crop((round(cb[0] * shot.width), round(cb[1] * shot.height), round(cb[2] * shot.width), round(cb[3] * shot.height)))
    pop_card(img, st, "emerald", crop, P(450), -3, P(762), P(352), P(BW), 0, P(BW), 0, BH)
    return img.resize((BW, BH), Image.Resampling.LANCZOS).convert("RGB")


# ---------------------------------------------------------------- outputs
def out_path(base, fmt, lang, pos, sid):
    short = sid.split("_", 1)[1]
    loc = LOCALES[lang]
    if fmt in ("phone", "tablet7", "tablet10"):
        w, h = FORMATS[fmt]["size"]
        return base / "localized" / loc / fmt / f"{pos:02d}-{short}-{w}x{h}.png"
    label = "6.9" if fmt == "appstore69" else "6.5"
    return base / "app_store_screenshots" / lang / label / f"{pos:02d}-{short}.png"


def banner_path(base, lang):
    return base / "localized" / LOCALES[lang] / "feature-graphic-1024x500.png"


def play_ids(last):
    return list(SB["play_order"])


def run(st, formats, langs, base, placeholders, last, only=None):
    if st == "v3":
        return run_v3(formats, langs, base, placeholders, last, only)
    written = []
    for lang in langs:
        for fmt in formats:
            if fmt == "banner":
                im = render_banner(st, lang, placeholders)
                if im is not None:
                    p = banner_path(base, lang)
                    p.parent.mkdir(parents=True, exist_ok=True)
                    im.save(p, optimize=True)
                    written.append((p, im.size, (1024, 500)))
                    print("wrote", p)
                continue
            f = FORMATS[fmt]
            ids = SB["order"] if f["store"] == "appstore" else play_ids(last)
            if f["store"] == "play":
                ids = [s for s in ids if SB["screens"][s]["android"]]
            full = list(ids)
            if only:
                ids = [s for s in ids if s in only]
            src = f.get("derived", fmt)
            res = render_set(st, src, lang, ids, placeholders)
            for sid, im in res.items():
                if fmt == "appstore65":
                    im = to_65(im)
                pos = full.index(sid) + 1
                p = out_path(base, fmt, lang, pos, sid)
                p.parent.mkdir(parents=True, exist_ok=True)
                im.save(p, optimize=True)
                written.append((p, im.size, tuple(f["size"])))
                print("wrote", p)
    return written


def check(base, langs, formats):
    bad = 0
    n = 0
    for p in sorted(base.rglob("*.png")):
        rel = str(p.relative_to(base))
        if rel.startswith(("localized", "app_store_screenshots")):
            exp = None
            if "feature-graphic" in rel:
                exp = (1024, 500)
            elif "/phone/" in rel:
                exp = (1080, 1920)
            elif "/tablet7/" in rel:
                exp = (1200, 1920)
            elif "/tablet10/" in rel:
                exp = (1600, 2560)
            elif "/6.9/" in rel:
                exp = (1320, 2868)
            elif "/6.5/" in rel:
                exp = (1242, 2688)
            if exp:
                n += 1
                got = Image.open(p).size
                if got != exp:
                    bad += 1
                    print("BAD", rel, got, "expected", exp)
    for d in sorted(base.rglob("*")):
        if d.is_dir() and d.name in ("phone", "tablet7", "tablet10", "6.9", "6.5"):
            want = len(SB["play_order"]) if d.name in ("phone", "tablet7", "tablet10") else len(SB["appstore_order"])
            have = len(list(d.glob("*.png")))
            if have != want:
                print(f"COUNT {d.relative_to(base)}: {have} files, expected {want}")
                bad += 1
    print(f"checked {n} files, {bad} wrong")
    return bad == 0


# ---------------------------------------------------------------- concept sheet
def label_img(text, w, h, st):
    im = Image.new("RGB", (w, h), (20, 22, 22) if st == "A" else (236, 232, 222))
    d = ImageDraw.Draw(im)
    d.text((40, h // 2), text, font=ImageFont.truetype(FONT_BOLD, 54), fill=(240, 240, 240) if st == "A" else B_TEXT, anchor="lm")
    return im


def concepts(placeholders):
    ids = ["01_today", "02_memory", "03_review"]
    rows = []
    for st in ("A", "B"):
        d = HERE / "concepts" / st
        d.mkdir(parents=True, exist_ok=True)
        aps = render_set(st, "appstore69", "ru", ids, placeholders)
        pls = render_set(st, "phone", "ru", ids, placeholders)
        ban = render_banner(st, "ru", placeholders)
        for sid in ids:
            aps[sid].save(d / f"appstore-{sid}.png", optimize=True)
            pls[sid].save(d / f"play-{sid}.png", optimize=True)
        ban.save(d / "banner-1024x500.png", optimize=True)
        rows.append((st, aps, pls, ban))
    H1 = 900
    gap, seam_gap = 60, 0
    names = {"A": "A  v3+  dark", "B": "B  light"}
    parts = []
    for st, aps, pls, ban in rows:
        def strip(imgs):
            ims = [im.resize((round(im.width * H1 / im.height), H1), Image.Resampling.LANCZOS) for im in imgs]
            w = sum(i.width for i in ims) + gap
            s = Image.new("RGB", (w, H1), (255, 255, 255))
            x = 0
            for k, i in enumerate(ims):
                s.paste(i, (x, 0))
                x += i.width + (gap if k == 1 else 0)
            return s
        a, p_ = strip([aps[i] for i in ids]), strip([pls[i] for i in ids])
        bw = 1024
        total_w = a.width + 100 + p_.width
        row = Image.new("RGB", (total_w, H1 + 640 + 120), (255, 255, 255) if st == "B" else (30, 32, 32))
        row.paste(label_img(names[st] + "   App Store 6.9 (left) / Google Play phone (right)", total_w, 120, st), (0, 0))
        row.paste(a, (0, 120))
        row.paste(p_, (a.width + 100, 120))
        ban2 = ban.resize((1024 + 200, round(500 * (1224 / 1024))), Image.Resampling.LANCZOS)
        row.paste(ban2.resize((1148, 560)), (40, H1 + 120 + 40))
        parts.append(row)
    sheet = Image.new("RGB", (max(p.width for p in parts), sum(p.height for p in parts) + 20), (120, 120, 120))
    y = 0
    for p in parts:
        sheet.paste(p, (0, y))
        y += p.height + 20
    sheet.save(HERE / "concepts" / "sheet-ru.png", optimize=True)
    print("wrote concepts/sheet-ru.png", sheet.size)


# ---------------------------------------------------------------- style v3: exactly the v3 look (screens_v3 + app_store + brand_v3)
# Nothing is redrawn: draw_title / background / device / pop_card come from build_v3, the iPhone frame from build_app_store
# and the banner from build_brand. Only the content (captures, boxes, copy) is new.
sys.path.insert(0, str(ROOT / "screens_v3"))
sys.path.insert(0, str(ROOT / "app_store_screenshots"))
sys.path.insert(0, str(ROOT / "brand_v3"))
import build_v3 as B3  # noqa: E402
import snap_block  # noqa: E402

_KEYS = ("W", "H", "MARGIN", "HEAD_TOP", "HEAD_MAX", "HEAD_MIN", "SUB_SIZE_MAX", "SUB_SIZE_MIN", "DEV_W", "DEV_GAP",
         "DEV_TOP_MIN", "BEZEL", "RIM", "DEV_R", "POP_W", "device")
_PLAY = {k: getattr(B3, k) for k in _KEYS}
import build_app_store as AS  # noqa: E402,F401  (sets the iPhone values on build_v3 at import)
_IOS = {k: getattr(B3, k) for k in _KEYS}
import build_brand as BR  # noqa: E402

V3_ACCENTS = ["emerald", "gold", "cyan", "rose", "violet", "sky", "lime", "amber"]


def v3_mode(mode):
    for k, v in (_PLAY if mode == "play" else _IOS).items():
        setattr(B3, k, v)


def v3_text(c, key, store):
    v = c[key]
    store = "appstore" if store in ("ios", "appstore") else "play"    # v3_render passes its mode ("play" | "ios")
    return v.get(store, v.get("play")) if isinstance(v, dict) else v


FAILURES = []
V3_FLAT = True    # owner: no shadow / halo under the pop card, and no duplicated "source" content behind it (--card-shadow turns it off)


def dominant(im):
    """The screen's background colour: the most frequent colour of the capture."""
    t = im.resize((72, 144))
    return max(t.getcolors(72 * 144))[1]


def snapped(shot, sid, box, label):
    """(px rect, radius, colour around the block) of the pop block: snapped to the real UI block when the storyboard has a
    `snap` spec for this screen and platform, else the rough box."""
    spec = SB.get("snap", {}).get(sid, {}).get(LAST_PLATFORM)
    if spec and V3_FLAT:
        x0, y0, x1, y1, r, around = snap_block.snap(shot, spec, f"{label}/{LAST_PLATFORM}/{sid}")
        return (x0, y0, x1, y1), r, around
    if not box:
        return None, 0, None
    px = (round(box[0] * shot.width), round(box[1] * shot.height), round(box[2] * shot.width), round(box[3] * shot.height))
    return px, 0, dominant(shot)


def lift_out(shot, px, color=None):
    """The capture with the source rectangle of the pop card painted over in the screen background (the card is lifted out)."""
    out = shot.copy()
    ImageDraw.Draw(out).rectangle((px[0], px[1], px[2] - 1, px[3] - 1), fill=color or dominant(shot))
    return out


def flat_card(img, shot, px, tilt, cx, cy, pw, S_, rounded, R):
    """The pop card without shadow or halo: only a hairline edge so a light card on a light screen still reads as a card."""
    crop = shot.crop(px)
    ph = int(crop.height * pw / crop.width)
    card = rounded(crop.resize((pw, ph), Image.Resampling.LANCZOS), R)
    ImageDraw.Draw(card).rounded_rectangle((0, 0, pw - 1, ph - 1), radius=R, outline=(0, 0, 0, 64), width=max(2, S_))
    if tilt:
        card = card.rotate(tilt, resample=Image.Resampling.BICUBIC, expand=True)
    img.alpha_composite(card, (int(cx - card.width // 2), int(cy - card.height // 2)))


def v3_render(mode, lang, sid, accent, copy, placeholders, fmt=None):
    fmt = fmt or ("phone" if mode == "play" else "appstore69")
    raw = load_raw(fmt, lang, sid, placeholders)
    if raw is None:
        return None
    shot, box, _ = raw
    v3_mode(mode)
    canvas = FORMATS[fmt]["size"] if fmt in ("tablet7", "tablet10") else None
    if canvas:    # the v3 composition on a design canvas 1080 wide with the tablet aspect, scaled up at the end (no upscale blur: 2x canvas)
        B3.H = round(1080 * canvas[1] / canvas[0])
    S3 = B3.S
    c = copy["screens"][sid]
    img = B3.background(accent)
    tb = B3.draw_title(img, c["word"], v3_text(c, "sub1", mode), v3_text(c, "sub2", mode), accent, None)
    px, rad, around = snapped(shot, sid, box, f"{lang}")
    sx, sy, scale = B3.device(img, lift_out(shot, px, around) if (V3_FLAT and px) else shot, max(tb + B3.DEV_GAP * S3, B3.DEV_TOP_MIN * S3))
    if px:
        cw, ch = px[2] - px[0], px[3] - px[1]
        # a very tall box would grow off the canvas: narrow the card so that it is at most 55 % of the canvas high
        B3.POP_W = min(_PLAY["POP_W"] if mode == "play" else _IOS["POP_W"], int(0.55 * B3.H * cw / ch))
        ph = ch * B3.POP_W * S3 / cw
        mid = (px[1] + px[3]) / 2 * scale
        cy = sy + mid
        lo, hi = tb + 28 * S3 + ph / 2, B3.H * S3 - 34 * S3 - ph / 2     # the card stays below the title and inside the canvas
        cy2 = max(min(cy, hi), lo) if lo <= hi else lo
        if V3_FLAT:
            flat_card(img, shot, px, SB["screens"][sid]["tilt"], B3.W * S3 // 2, cy2, B3.POP_W * S3, S3, B3.rounded,
                      round(min(rad, 0.045 * shot.width) * B3.POP_W * S3 / cw) if rad >= 10 else 40 * S3)
        else:
            B3.pop_card(img, shot, px, SB["screens"][sid]["tilt"], (sx, int(sy + (cy2 - cy))), scale)
        B3.POP_W = _PLAY["POP_W"] if mode == "play" else _IOS["POP_W"]
    return img.resize(canvas or (B3.W, B3.H), Image.Resampling.LANCZOS).convert("RGB")


def v3_banner(lang, placeholders):
    """The current feature graphic composition (build_brand.banner_lesson) with the new Today capture."""
    sid = "13_feed" if (RAW4 / "android" / "phone" / lang / "13_feed.png").exists() else "01_today"   # until the feed capture exists
    raw = load_raw("phone", lang, sid, placeholders)
    if raw is None:
        return None
    shot, box, _ = raw
    bn = load_copy(lang).get("banner", {})
    if bn.get("title"):
        BR.WORD[lang] = bn["title"]
        BR.SUB[lang] = (bn["tag"], bn["sub"])
    img = BR.banner_bg("emerald")
    BR.banner_title(img, lang, "emerald")
    box = SB.get("banner_box_feed", box) if sid == "13_feed" else SB.get("banner_box", box)
    px, _r, around = snapped(shot, sid, box, f"{lang}/banner")
    BR.place_device(img, lift_out(shot, px, around) if V3_FLAT else shot, 800, 46, 290)
    if V3_FLAT:
        flat_card(img, shot, px, -2.0, 790 * BR.S, 248 * BR.S, 360 * BR.S, BR.S, BR.rounded, 22 * BR.S)
    else:
        BR.place_card(img, shot, px, 790, 248, 360, -2.0)
    return img.resize((1024, 500), Image.Resampling.LANCZOS).convert("RGB")


def run_v3(formats, langs, base, placeholders, last, only=None):
    written = {}
    for lang in langs:
        copy = load_copy(lang)
        for fmt in formats:
            if fmt == "banner":
                try:
                    im = v3_banner(lang, placeholders)
                except RuntimeError as e:
                    print("FAILED", lang, fmt, e)
                    FAILURES.append((lang, fmt, "banner", str(e)))
                    im = None
                if im is not None:
                    p = banner_path(base, lang)
                    p.parent.mkdir(parents=True, exist_ok=True)
                    im.save(p, optimize=True)
                    written.setdefault(p.parent, set()).add(p.name)
                    print("wrote", p)
                continue
            if fmt not in ("phone", "tablet7", "tablet10", "appstore69", "appstore65"):
                print("style v3 has no", fmt)
                continue
            play = fmt in ("phone", "tablet7", "tablet10")
            ids = play_ids(last) if play else SB["appstore_order"]
            if play:
                ids = [x for x in ids if SB["screens"][x]["android"]]
            full = list(ids)
            if only:
                ids = [x for x in ids if x in only]
            for sid in ids:
                if sid not in copy["screens"]:
                    print(f"copy/{lang}.json has no {sid}, skipped")
                    continue
                pos = full.index(sid) + 1
                accent = V3_ACCENTS[(pos - 1) % 8]
                src = "appstore69" if fmt == "appstore65" else fmt
                try:
                    im = v3_render("play" if play else "ios", lang, sid, accent, copy, placeholders, src)
                except RuntimeError as e:
                    print("FAILED", lang, fmt, sid, e)
                    FAILURES.append((lang, fmt, sid, str(e)))
                    continue
                if im is None:
                    continue
                if fmt == "appstore65":
                    im = to_65(im)
                p = out_path(base, fmt, lang, pos, sid)
                p.parent.mkdir(parents=True, exist_ok=True)
                im.save(p, optimize=True)
                written.setdefault(p.parent, set()).add(p.name)
                print("wrote", p)
    if base == ROOT and not only:     # published: a folder holds exactly the new set (older v3 files are removed)
        for d, names in written.items():
            for old in d.glob("*.png"):
                if old.name not in names:
                    old.unlink()
                    print("removed", old.relative_to(ROOT))


def v3_sheet(placeholders):
    """Contact sheet of the whole ru set: Play 8, tablet7 and tablet10 thumbnails, App Store 10 and the banner."""
    tmp = HERE / "out" / "v3"
    run_v3(["phone", "tablet7", "tablet10", "appstore69", "banner"], ["ru"], tmp, placeholders, None)
    L = tmp / "localized" / "ru-RU"
    play = sorted((L / "phone").glob("*.png"))
    t7 = sorted((L / "tablet7").glob("*.png"))
    t10 = sorted((L / "tablet10").glob("*.png"))
    store = sorted((tmp / "app_store_screenshots" / "ru" / "6.9").glob("*.png"))
    ban = Image.open(banner_path(tmp, "ru"))
    pw, sw, tw_ = 405, 330, 300
    ph, sh, th = 720, round(2868 * 330 / 1320), round(1920 * 300 / 1200)
    W = max(4 * pw, 5 * sw, 1024, 8 * tw_)
    H = 2 * ph + 2 * sh + 2 * th + 500 + 90
    sheet = Image.new("RGB", (W, H), (30, 32, 32))

    def put(files, w, h, per_row, y0):
        for i, f in enumerate(files):
            sheet.paste(Image.open(f).resize((w, h), Image.Resampling.LANCZOS), ((i % per_row) * w, y0 + (i // per_row) * h))
    put(play, pw, ph, 4, 0)
    y = 2 * ph + 10
    put(store, sw, sh, 5, y)
    y += 2 * sh + 10
    put(t7, tw_, th, 8, y)
    y += th + 6
    put(t10, tw_, th, 8, y)
    y += th + 14
    sheet.paste(ban, (0, y))
    out = HERE / "concepts" / "v3-sheet-ru.png"
    sheet.save(out, optimize=True)
    print("wrote", out, sheet.size)


def v3_review(lang):
    """screens_v4/review-<lang>.png from out/v3: Play phone shots, App Store 6.9 shots and the banner of one language."""
    tmp = HERE / "out" / "v3"
    play = sorted((tmp / "localized" / LOCALES[lang] / "phone").glob("*.png"))
    store = sorted((tmp / "app_store_screenshots" / lang / "6.9").glob("*.png"))
    ban = Image.open(banner_path(tmp, lang))
    pw, ph = 360, 640
    sw, sh = 300, round(2868 * 300 / 1320)
    W = max(4 * pw, 5 * sw + 0, 1024)
    sheet = Image.new("RGB", (W, 2 * ph + 2 * sh + 500 + 40), (30, 32, 32))
    for i, f in enumerate(play):
        sheet.paste(Image.open(f).resize((pw, ph), Image.Resampling.LANCZOS), ((i % 4) * pw, (i // 4) * ph))
    y = 2 * ph + 10
    for i, f in enumerate(store):
        sheet.paste(Image.open(f).resize((sw, sh), Image.Resampling.LANCZOS), ((i % 4) * sw, y + (i // 4) * sh))
    sheet.paste(ban, (0, y + 2 * sh + 10))
    out = HERE / f"review-{lang}.png"
    sheet.save(out, optimize=True)
    print("wrote", out, sheet.size)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--style", choices=["v3", "A", "B"], default="v3")
    ap.add_argument("--formats", default="phone,tablet7,tablet10,appstore69,appstore65,banner")
    ap.add_argument("--langs", default="ru")
    ap.add_argument("--ids", nargs="*", help="only these storyboard ids")
    ap.add_argument("--placeholders", action="store_true")
    ap.add_argument("--publish", action="store_true", help="write into the contract folders instead of screens_v4/out/<style>")
    ap.add_argument("--concept", action="store_true", help="v3: contact sheet concepts/v3-sheet-ru.png")
    ap.add_argument("--concept-ab", action="store_true", help="the old A/B concept sheet")
    ap.add_argument("--review", action="store_true", help="v3: review-<lang>.png contact sheets from out/v3 (render first)")
    ap.add_argument("--check", action="store_true")
    ap.add_argument("--card-shadow", action="store_true", help="v3: the old shadow under the pop card and the source content behind it")
    ap.add_argument("--play-last", default=None, help="unused: the Play order is storyboard.json play_order")
    ap.add_argument("--play-order", default=None, help="comma list of ids: a Play order other than storyboard.json (A/B variants)")
    ap.add_argument("--out", default=None, help="base folder for the outputs (localized/... under it), e.g. play_store_assets/ab_tests/memory_first")
    a = ap.parse_args()
    global V3_FLAT
    V3_FLAT = not a.card_shadow
    if a.review:
        for lg in a.langs.split(","):
            v3_review(lg)
        return
    if a.concept:
        v3_sheet(a.placeholders)
        return
    if a.concept_ab:
        concepts(False)
        return
    base = ROOT if a.publish else HERE / "out" / a.style
    if a.out:
        base = Path(a.out).resolve()
    if a.play_order:
        order = a.play_order.split(",")
        unknown = [s for s in order if s not in SB["screens"]]
        if unknown or sorted(order) != sorted(SB["play_order"]):
            sys.exit(f"--play-order must be a permutation of {SB['play_order']} (unknown: {unknown})")
        SB["play_order"] = order
    langs = a.langs.split(",")
    formats = a.formats.split(",")
    if a.check:
        sys.exit(0 if check(base, langs, formats) else 1)
    run(a.style, formats, langs, base, a.placeholders, a.play_last, a.ids)
    check(base, langs, formats)
    if FAILURES:
        print(f"{len(FAILURES)} shots FAILED:")
        for f in FAILURES:
            print("  ", *f)
        sys.exit(1)


if __name__ == "__main__":
    main()
