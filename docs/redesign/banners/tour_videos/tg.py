"""Hifz+ tour pages as Telegram-style showcase videos (owner 2026-12-03, after the Telegram Premium reference).

A whole page is one full-screen video, 402 x 874 points (the iPhone screen) at 1080 x 2348: a soft vertical gradient of the page's
colours, a big iPhone (the full recording of the real app on its screen) standing from under the title and going on past the bottom
edge, and «callouts»: the place that matters is lifted out of the phone as a bigger card, in place or pulled up into view when it
sits low on the screen (under the button of the tour). Taps are big soft light circles. The app draws the title and the button over
it. Sources: simulator recordings of the app (rec/*.mp4) and their touch logs; segments (start, end, speed) as in cut.py.
"""
import subprocess, sys, math
from PIL import Image, ImageDraw, ImageFilter, ImageFont

S = "/private/tmp/claude-501/-Users-azizjon--claude-spares-spare-EFaLF4/28d0fe5b-f998-4d03-8516-4205ada9903e/scratchpad/rec"
FF = "/opt/homebrew/bin/ffmpeg"
SW, SH = 1206, 2622                # source pixels (3x of 402 x 874)
FW, FH, FPS = 1080, 2348, 30       # output
K = FW / 402                       # output pixels per frame point
PH_TOP = 300                       # phone's outer top, frame points
PH_W = 346                         # phone's outer width
BEZEL = 8
SCR_W = PH_W - 2 * BEZEL           # screen width, points
SC = SCR_W / 402                   # app points -> frame points on the screen
SCR_X = (402 - SCR_W) / 2
SCR_Y = PH_TOP + BEZEL
FONT = "/System/Library/Fonts/SFNS.ttf"

PAGES = {  # top, middle, bottom of the gradient (ShowcasePalette.cycle: the app's forest, ocean, gold, clay)
    "memory": [(0x0A, 0x58, 0x43), (0x0E, 0x6B, 0x52), (0x2D, 0x8A, 0x6B)],
    "mistakes": [(0x12, 0x4F, 0x60), (0x1A, 0x65, 0x79), (0x2C, 0x81, 0x96)],
    "voice": [(0x7E, 0x5B, 0x1D), (0x9A, 0x71, 0x28), (0xB5, 0x8A, 0x3E)],
    "levels": [(0x8E, 0x3F, 0x27), (0xB4, 0x57, 0x3A), (0xC9, 0x71, 0x4F)],
}


def smooth(a):
    a = max(0.0, min(1.0, a))
    return a * a * (3 - 2 * a)


def spring(a):
    """0 -> 1 with a little overshoot (a pop)."""
    a = max(0.0, min(1.0, a))
    return 1 - math.exp(-6 * a) * math.cos(9 * a) if a < 1 else 1.0


def gradient(cols):
    strip = Image.new("RGB", (1, 3))
    for i, c in enumerate(cols):
        strip.putpixel((0, i), c)
    g = strip.resize((FW, FH), Image.BICUBIC)
    # a soft light from the top left, the warm paper of the app (ShowcasePalette.glow)
    glow = Image.new("L", (FW, FH), 0)
    ImageDraw.Draw(glow).ellipse((-FW * 0.4, -FH * 0.15, FW * 0.7, FH * 0.35), fill=48)
    glow = glow.filter(ImageFilter.GaussianBlur(160))
    return Image.composite(Image.new("RGB", (FW, FH), (0xF3, 0xE7, 0xCA)), g, glow)


def rounded_mask(w, h, r):
    m = Image.new("L", (int(w), int(h)), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, int(w) - 1, int(h) - 1), radius=int(r), fill=255)
    return m


def phone_layer():
    """The body: black bezel with a dark rim, drawn once; the screen is pasted into it each frame."""
    h = FH - PH_TOP * K + 200
    body = Image.new("RGBA", (int(PH_W * K) + 60, int(h)), (0, 0, 0, 0))
    d = ImageDraw.Draw(body)
    r = 58 * K
    d.rounded_rectangle((30, 0, 30 + PH_W * K, h + 400), radius=r, fill=(52, 54, 60, 255))
    d.rounded_rectangle((30 + 2.2 * K, 2.2 * K, 30 + PH_W * K - 2.2 * K, h + 400), radius=r - 2.2 * K, fill=(8, 8, 10, 255))
    # side buttons
    for y, hh in ((120, 24), (170, 44), (225, 44)):
        d.rounded_rectangle((30 - 3 * K, y * K, 30 + 1, (y + hh) * K), radius=2 * K, fill=(52, 54, 60, 255))
    d.rounded_rectangle((30 + PH_W * K - 1, 190 * K, 30 + PH_W * K + 3 * K, 262 * K), radius=2 * K, fill=(52, 54, 60, 255))
    return body  # no shadow behind the phone (owner 2026-12-03)


def clean_status(frame, paper):
    """The recording's clock says the real time: write 9:41 over it, as on every phone picture."""
    d = ImageDraw.Draw(frame)
    d.rectangle((20 * 3, 14 * 3, 118 * 3, 50 * 3), fill=paper)
    f = ImageFont.truetype(FONT, 17 * 3)
    f.set_variation_by_name("Semibold")
    d.text((74 * 3, 32 * 3), "9:41", font=f, fill=(0, 0, 0), anchor="mm")


def taps_of(name):
    start = float(open(f"{S}/{name}.start").read())
    out = []
    for line in open(f"{S}/{name}.touches"):
        ts, x, y, phase = line.split()
        if phase == "began":
            out.append((float(ts) - start, float(x), float(y)))
    return out


def to_frame(x, y):
    return SCR_X + x * SC, SCR_Y + y * SC


def make(name, src, segments, callouts, cols):
    plan, t_out = [], 0.0
    for a, b, speed in segments:
        n = int(round((b - a) / speed * FPS))
        for i in range(n):
            plan.append((t_out + i / FPS, a + i / FPS * speed))
        t_out += n / FPS
    tap_out = []
    for ts, x, y in taps_of(src):
        if any(a <= ts < b for a, b, _ in segments):
            for to, tsrc in plan:
                if tsrc >= ts:
                    tap_out.append((to, x, y))
                    break

    bg = gradient(cols).convert("RGBA")
    body = phone_layer()
    scr_px = (int(SCR_W * K), int(874 * SC * K))
    scr_mask = rounded_mask(scr_px[0], scr_px[1], 50 * K)

    dec = subprocess.Popen([FF, "-v", "error", "-i", f"{S}/{src}.mp4", "-vf", f"fps={FPS}", "-f", "rawvideo", "-pix_fmt", "rgb24", "-"],
                           stdout=subprocess.PIPE)
    enc = subprocess.Popen([FF, "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{FW}x{FH}", "-r", str(FPS), "-i", "-",
                            "-c:v", "libx264", "-preset", "slow", "-crf", "25", "-pix_fmt", "yuv420p", "-profile:v", "high",
                            "-movflags", "+faststart", "-an", f"{S}/out2/plus_{name}.mp4"], stdin=subprocess.PIPE)
    size = SW * SH * 3
    src_i, raw = -1, None
    for to, tsrc in plan:
        want = int(tsrc * FPS)
        while src_i < want:
            r = dec.stdout.read(size)
            if len(r) < size:
                break
            raw, src_i = r, src_i + 1
        app = Image.frombytes("RGB", (SW, SH), raw)
        paper = app.getpixel((12, 100))
        clean_status(app, paper)
        canvas = bg.copy()
        canvas.alpha_composite(body, (int(SCR_X * K - BEZEL * K - 30), int(PH_TOP * K)))
        screen = app.resize(scr_px, Image.BICUBIC)
        canvas.paste(screen, (int(SCR_X * K), int(SCR_Y * K)), scr_mask)
        taps = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
        d = ImageDraw.Draw(taps)

        # callouts: (t_in, t_out, (x0, y0, x1, y1) app points, scale, target centre in frame points or None = in place)
        live = []
        for t0, t1, rect, scale, target in callouts:
            if not (t0 <= to < t1):
                continue
            a_in = (to - t0) / 0.35
            a_out = (t1 - to) / 0.25
            pop = spring(a_in)
            alpha = min(smooth(a_in * 1.6), smooth(a_out))
            x0, y0, x1, y1 = rect
            home = to_frame((x0 + x1) / 2, (y0 + y1) / 2)
            goal = target or home
            cx = home[0] + (goal[0] - home[0]) * pop
            cy = home[1] + (goal[1] - home[1]) * pop
            s = SC * (1 + (scale - 1) * pop)        # frame points per app point
            w, h = (x1 - x0) * s, (y1 - y0) * s
            cx = min(max(cx, 8 + w / 2), 394 - w / 2)   # a lifted card may leave the phone but never the screen
            card = app.crop((int(x0 * 3), int(y0 * 3), int(x1 * 3), int(y1 * 3))).resize((int(w * K), int(h * K)), Image.BICUBIC)
            card = card.convert("RGBA")
            m = rounded_mask(card.width, card.height, 16 * K)
            m = m.point(lambda v: int(v * alpha))
            sh = Image.new("RGBA", (card.width + 160, card.height + 160), (0, 0, 0, 0))
            ImageDraw.Draw(sh).rounded_rectangle((80, 96, 80 + card.width, 96 + card.height), radius=16 * K,
                                                 fill=(15, 10, 50, int(120 * alpha)))
            sh = sh.filter(ImageFilter.GaussianBlur(28))
            px, py = int((cx - w / 2) * K), int((cy - h / 2) * K)
            canvas.alpha_composite(sh, (px - 80, py - 80))
            canvas.paste(card, (px, py), m)
            live.append((rect, cx, cy, s, w, h))

        for tt, x, y in tap_out:
            age = to - tt
            if not (0 <= age < 0.75):
                continue
            fx, fy = to_frame(x, y)
            s = SC
            for rect, cx, cy, cs, w, h in live:  # a tap inside a lifted card is drawn on the card
                x0, y0, x1, y1 = rect
                if x0 <= x <= x1 and y0 <= y <= y1:
                    fx, fy, s = cx - w / 2 + (x - x0) * cs, cy - h / 2 + (y - y0) * cs, cs
            k = age / 0.75
            rr = (26 + 22 * smooth(k)) * s / SC
            a = 1 - smooth(k)
            d.ellipse(((fx - rr) * K, (fy - rr) * K, (fx + rr) * K, (fy + rr) * K), fill=(120, 160, 255, int(70 * a)),
                      outline=(255, 255, 255, int(230 * a)), width=int(3 * K))
        canvas.alpha_composite(taps)
        enc.stdin.write(canvas.convert("RGB").tobytes())
    enc.stdin.close()
    enc.wait()
    dec.kill()
    print(name, f"{len(plan) / FPS:.1f}s")


BAR_UP = (201, 672)   # where a low card is pulled up to: above the tour's button
CLIPS = {
    # «По памяти»: the mic menu (lifted in place while it is tapped), then the page opening as it is recited, and the bar
    # under it (pulled up) saying which ayah and that the last one had no mistakes.
    "memory": ("memory", [(1.2, 5.6, 1.0), (5.6, 21.0, 2.6)], [
        (1.0, 2.0, (196, 52, 398, 165), 1.25, None),
        (2.0, 3.5, (196, 52, 398, 332), 1.2, None),
        (6.2, 10.3, (14, 688, 388, 772), 1.04, BAR_UP),
    ]),
    # Mistakes: ayah 4 read without «يوم»; the row with the word marked is lifted, then the bar naming it.
    "mistakes": ("memory", [(22.4, 29.4, 1.0), (29.4, 29.5, 0.04)], [  # the last 0.1 s held 2.5 s: the bar says it
        (4.5, 9.5, (18, 330, 396, 385), 1.32, None),
        (4.9, 9.5, (14, 688, 388, 772), 1.04, (201, 672)),
    ]),
    # Voice lesson: the buttons (pulled up) and the tap on «Прочитать вслух», the listening card, then ayah 2 opening.
    "voice": ("lesson", [(28.1, 29.5, 1.0), (29.5, 31.4, 0.55), (31.4, 34.2, 1.0)], [
        (0.0, 0.95, (14, 680, 388, 832), 1.0, (201, 640)),
        (0.95, 4.9, (14, 596, 388, 832), 1.0, (201, 625)),
        (4.9, 7.6, (150, 345, 398, 425), 1.35, None),
    ]),
    # Hint levels: the hint button (pulled up) and the ayah row (lifted) by turns: first letter, first word, then by voice.
    "levels": ("levels", [(1.3, 4.4, 1.0), (8.9, 11.9, 1.0), (12.0, 18.6, 1.5)], [
        (0.0, 1.0, (14, 682, 388, 830), 1.0, BAR_UP),
        (1.0, 3.1, (90, 420, 398, 495), 1.3, None),
        (3.1, 4.1, (14, 682, 388, 830), 1.0, BAR_UP),
        (4.1, 6.1, (90, 420, 398, 495), 1.3, None),
        (6.1, 7.3, (14, 682, 388, 830), 1.0, BAR_UP),
        (7.3, 10.5, (90, 420, 398, 495), 1.3, None),
    ]),
}

if __name__ == "__main__":
    import os
    os.makedirs(f"{S}/out2", exist_ok=True)
    for name in (sys.argv[1:] or CLIPS):
        src, segs, calls = CLIPS[name]
        make(name, src, segs, calls, PAGES[name])
