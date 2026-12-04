"""Screen clips: the real app's screen, for the big iPhone of the onboarding pages and feature intros (ShowcasePhone + ShowcaseVideo).

The full 402 x 874 screen of a simulator recording (the clock written as 9:41), its taps as big soft light circles (Telegram-like),
and optional cards lifted in place (a part of the screen drawn bigger, inside the screen). Output 804 x 1748 H.264, no audio.

  python3 screen.py NAME          # one clip from CLIPS
  python3 screen.py               # all

Each clip: (source recording, [(start, end, speed)], [(t_in, t_out, (x0, y0, x1, y1) points, scale)]); times of cards are output
times. Sources: rec.sh start/stop NAME (NAME.mp4, NAME.start, NAME.touches).
"""
import subprocess, sys, math
from PIL import Image, ImageDraw, ImageFilter, ImageFont

S = "/private/tmp/claude-501/-Users-azizjon--claude-spares-spare-EFaLF4/28d0fe5b-f998-4d03-8516-4205ada9903e/scratchpad/rec"
FF = "/opt/homebrew/bin/ffmpeg"
SW, SH = 1206, 2622
OW, OH, FPS = 804, 1748, 30
K = OW / 402
FONT = "/System/Library/Fonts/SFNS.ttf"


def smooth(a):
    a = max(0.0, min(1.0, a))
    return a * a * (3 - 2 * a)


def spring(a):
    a = max(0.0, min(1.0, a))
    return 1 - math.exp(-6 * a) * math.cos(9 * a) if a < 1 else 1.0


def taps_of(name):
    start = float(open(f"{S}/{name}.start").read())
    out = []
    for line in open(f"{S}/{name}.touches"):
        ts, x, y, phase = line.split()
        if phase == "began":
            out.append((float(ts) - start, float(x), float(y)))
    return out


def clean_status(frame):
    d = ImageDraw.Draw(frame)
    paper = frame.getpixel((12 * 3, 30 * 3))
    d.rectangle((20 * 3, 14 * 3, 118 * 3, 50 * 3), fill=paper)
    f = ImageFont.truetype(FONT, 17 * 3)
    f.set_variation_by_name("Semibold")
    ink = (0, 0, 0) if sum(paper) > 380 else (255, 255, 255)
    d.text((74 * 3, 32 * 3), "9:41", font=f, fill=ink, anchor="mm")


def make(name, src, segments, cards=(), taps=None):
    """`taps`: (source time, x, y) when the recording has no touch log (the app was started without -qhShowTouches)."""
    plan, t_out = [], 0.0
    for a, b, speed in segments:
        n = int(round((b - a) / speed * FPS))
        for i in range(n):
            plan.append((t_out + i / FPS, a + i / FPS * speed))
        t_out += n / FPS
    tap_out = []
    for ts, x, y in (taps if taps is not None else taps_of(src)):
        if any(a <= ts < b for a, b, _ in segments):
            for to, tsrc in plan:
                if tsrc >= ts:
                    tap_out.append((to, x, y))
                    break
    dec = subprocess.Popen([FF, "-v", "error", "-i", f"{S}/{src}.mp4", "-vf", f"fps={FPS}", "-f", "rawvideo", "-pix_fmt", "rgb24", "-"],
                           stdout=subprocess.PIPE)
    enc = subprocess.Popen([FF, "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{OW}x{OH}", "-r", str(FPS), "-i", "-",
                            "-c:v", "libx264", "-preset", "slow", "-crf", "24", "-pix_fmt", "yuv420p", "-profile:v", "high",
                            "-movflags", "+faststart", "-an", f"{S}/out3/{name}.mp4"], stdin=subprocess.PIPE)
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
        clean_status(app)
        canvas = app.resize((OW, OH), Image.BICUBIC).convert("RGBA")
        live = []
        for card_spec in cards:
            t0, t1, rect, scale = card_spec[:4]
            target = card_spec[4] if len(card_spec) > 4 else None  # (x, y) centre to fly to: the feature intro shows the top half only
            if not (t0 <= to < t1):
                continue
            a_in, a_out = (to - t0) / 0.35, (t1 - to) / 0.25
            pop = spring(a_in)
            alpha = min(smooth(a_in * 1.6), smooth(a_out))
            x0, y0, x1, y1 = rect
            s = 1 + (scale - 1) * pop
            w, h = (x1 - x0) * s, (y1 - y0) * s
            cx = min(max((x0 + x1) / 2, 6 + w / 2), 396 - w / 2)
            cy = (y0 + y1) / 2
            if target:
                cx = cx + (min(max(target[0], 6 + w / 2), 396 - w / 2) - cx) * pop
                cy = cy + (target[1] - cy) * pop
            card = app.crop((int(x0 * 3), int(y0 * 3), int(x1 * 3), int(y1 * 3))).resize((int(w * K), int(h * K)), Image.BICUBIC)
            m = Image.new("L", card.size, 0)
            ImageDraw.Draw(m).rounded_rectangle((0, 0, card.width - 1, card.height - 1), radius=int(14 * K), fill=int(255 * alpha))
            sh = Image.new("RGBA", (card.width + 120, card.height + 120), (0, 0, 0, 0))
            ImageDraw.Draw(sh).rounded_rectangle((60, 72, 60 + card.width, 72 + card.height), radius=int(14 * K),
                                                 fill=(15, 10, 50, int(110 * alpha)))
            sh = sh.filter(ImageFilter.GaussianBlur(20))
            px, py = int((cx - w / 2) * K), int((cy - h / 2) * K)
            canvas.alpha_composite(sh, (px - 60, py - 60))
            canvas.paste(card.convert("RGBA"), (px, py), m)
            live.append((rect, cx, cy, s, w, h))
        layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
        d = ImageDraw.Draw(layer)
        for tt, x, y in tap_out:
            age = to - tt
            if not (0 <= age < 0.75):
                continue
            fx, fy, s = x, y, 1.0
            for rect, cx, cy, cs, w, h in live:
                x0, y0, x1, y1 = rect
                if x0 <= x <= x1 and y0 <= y <= y1:
                    fx, fy, s = cx - w / 2 + (x - x0) * cs, cy - h / 2 + (y - y0) * cs, cs
            k = age / 0.75
            rr = (30 + 24 * smooth(k)) * s
            a = 1 - smooth(k)
            d.ellipse(((fx - rr) * K, (fy - rr) * K, (fx + rr) * K, (fy + rr) * K), fill=(110, 150, 255, int(80 * a)),
                      outline=(90, 120, 230, int(220 * a)), width=int(3 * K))
        canvas.alpha_composite(layer)
        enc.stdin.write(canvas.convert("RGB").tobytes())
    enc.stdin.close()
    enc.wait()
    dec.kill()
    print(name, f"{len(plan) / FPS:.1f}s")


CLIPS = {
    # update welcome: the three tabs (Today, Settings, back to the Quran)
    "demo_tabs": ("tabs", [(0.5, 3.6, 1), (5.8, 8.8, 1), (11.3, 14.5, 1)]),
    # update welcome: Today (the banners turn, a scroll)
    "demo_today": ("today", [(0.3, 13.5, 1.4)]),
    # update welcome: the lesson's listening (play, the word lit walks)
    "demo_listen": ("listen", [(0.4, 10.8, 1)]),
    # feature intros (the phone shows the top ~360 pt: what happens lower is lifted up as a card)
    "demo_meanings": ("meanings", [(1.8, 6.4, 1), (10.9, 14.6, 1)]),
    "demo_tafsir": ("tafsir", [(0.5, 3.0, 1), (5.4, 9.6, 1)]),
    # play (the word lit walks), the player: speed, repeat, the reciter
    "demo_reciters": ("reciters", [(3.2, 7.6, 1.3), (9.0, 11.0, 1), (14.8, 16.6, 1), (18.2, 20.0, 1), (24.0, 28.9, 1)],
                      [(5.3, 7.15, (10, 680, 392, 815), 1.0, (201, 300)), (8.7, 9.8, (10, 730, 392, 775), 1.08, (201, 300)),
                       (11.6, 14.15, (10, 560, 392, 700), 1.0, (201, 320))]),
    # tajweed off -> Aa -> Font and theme -> on -> the colours come
    "demo_tajweed": ("tajweed", [(18.5, 21.0, 1), (24.0, 26.0, 1), (28.2, 29.2, 1), (30.0, 33.55, 1), (33.55, 33.6, 0.03)],
                     [(1.9, 2.8, (10, 698, 392, 738), 1.06, (201, 300)), (4.5, 5.95, (10, 488, 392, 532), 1.1, (201, 300)),
                      (6.0, 6.9, (10, 776, 392, 818), 1.0, (201, 300))],
                     [(19.7, 306, 86), (24.15, 200, 717), (28.5, 331, 510), (30.2, 200, 797)]),
    # styles: dark, paper, emerald, Arabic only (the row of styles lifted into the visible top)
    "demo_wallpaper": ("wallpaper", [(0.4, 2.8, 1), (5.0, 7.2, 1), (9.5, 12.2, 1)],
                       [(0.1, 7.4, (8, 598, 396, 686), 1.0, (201, 410))]),
    # two questions: show, "told apart" / "knew" (the buttons at the bottom lifted when pressed)
    "demo_quiz": ("quiz", [(0.4, 2.6, 1), (5.0, 6.6, 1), (8.5, 10.6, 1), (13.2, 14.2, 1), (14.2, 14.24, 0.03)],
                  [(0.15, 1.3, (10, 776, 392, 830), 1.0, (201, 420)), (2.25, 3.25, (10, 776, 392, 830), 1.0, (201, 420)),
                   (3.85, 4.85, (10, 776, 392, 830), 1.0, (201, 420)), (5.95, 6.95, (10, 776, 392, 830), 1.0, (201, 420))]),
    # what I learn (juz), the pace wheel, finish by a date
    "demo_plan": ("plan", [(3.3, 5.4, 1), (7.9, 9.4, 1), (11.4, 13.4, 1), (18.3, 20.6, 1), (24.2, 25.6, 1), (25.55, 25.6, 0.03)]),
    # what the imam recited (to 2:286), save the night
    "demo_tarawih": ("tarawih", [(0.6, 2.2, 1), (5.4, 6.9, 1), (12.2, 13.6, 1), (15.8, 19.0, 1), (19.0, 19.05, 0.03)]),
    # the tour's recording: the menu, «По памяти», ayahs open as read (the bar at the bottom lifted)
    "demo_memory_mode": ("memory", [(1.2, 5.6, 1), (5.6, 21.0, 3.2)],
                         [(4.6, 9.2, (14, 688, 388, 772), 1.0, (201, 405))]),
    # the lesson's recall: hints (first letter, first word), read aloud, "I remember" (the controls lifted when pressed)
    "demo_lesson": ("lesson", [(1.4, 9.5, 1.3), (13.6, 24.2, 1.6)],
                    [(0.1, 1.45, (10, 680, 392, 812), 1.0, (201, 395)), (4.6, 5.95, (10, 680, 392, 812), 1.0, (201, 395)),
                     (6.25, 7.5, (10, 680, 392, 812), 1.0, (201, 395)), (11.9, 12.85, (10, 680, 392, 812), 1.0, (201, 395))]),
    "demo_report": ("report", [(1.0, 4.0, 1), (9.8, 12.0, 1), (16.2, 19.0, 1), (20.7, 23.1, 1), (23.1, 23.15, 0.03)],
                    [(9.75, 12.0, (10, 515, 392, 595), 1.12, (201, 300))]),
    # «Читать за чтецом»: the menu, then the lit ayah walks with the voice (the listening bar lifted for a moment)
    "demo_follow": ("follow", [(1.0, 6.5, 1), (16.5, 41.5, 1.5), (41.5, 41.55, 0.03)],
                    [(6.0, 8.6, (12, 690, 390, 832), 1.0, (201, 400))]),
}

if __name__ == "__main__":
    import os
    os.makedirs(f"{S}/out3", exist_ok=True)
    for name in (sys.argv[1:] or CLIPS):
        make(name, *CLIPS[name])
