"""Cuts the Hifz+ showcase clips out of the simulator recordings.

Each clip: segments of a source recording (start, end, speed), a camera path (output time -> centre x, y and crop height, in
points of the 402x874 screen), and the taps from the app's touch log drawn as an expanding gold ring. Output 1080x1558 H.264.
"""
import subprocess, sys
from PIL import Image, ImageDraw

S = "/private/tmp/claude-501/-Users-azizjon--claude-spares-spare-EFaLF4/28d0fe5b-f998-4d03-8516-4205ada9903e/scratchpad/rec"
FF = "/opt/homebrew/bin/ffmpeg"
SW, SH, SCALE = 1206, 2622, 3.0        # source pixels, pixels per point
OW, OH, FPS = 1080, 1558, 30
ASPECT = OW / OH
GOLD = (221, 183, 106)


def smooth(a):
    return a * a * (3 - 2 * a)


def camera(keys, t):
    if t <= keys[0][0]:
        return keys[0][1:]
    for (t0, *a), (t1, *b) in zip(keys, keys[1:]):
        if t <= t1:
            k = smooth((t - t0) / (t1 - t0)) if t1 > t0 else 1
            return tuple(x + (y - x) * k for x, y in zip(a, b))
    return keys[-1][1:]


def taps_of(name):
    start = float(open(f"{S}/{name}.start").read())
    out = []
    for line in open(f"{S}/{name}.touches"):
        ts, x, y, phase = line.split()
        if phase == "began":
            out.append((float(ts) - start, float(x), float(y)))
    return out


def make(name, src, segments, keys, ring_scale=1.0):
    # output frame -> source time
    plan = []
    t_out = 0.0
    for a, b, speed in segments:
        n = int(round((b - a) / speed * FPS))
        for i in range(n):
            plan.append((t_out + i / FPS, a + i / FPS * speed))
        t_out += n / FPS
    taps = taps_of(src)
    # a tap shows at the output time its source time maps to (first output frame at or after it)
    tap_out = []
    for ts, x, y in taps:
        if not any(a <= ts < b for a, b, _ in segments):
            continue
        for to, tsrc in plan:
            if tsrc >= ts:
                tap_out.append((to, x, y))
                break

    dec = subprocess.Popen([FF, "-v", "error", "-i", f"{S}/{src}.mp4", "-vf", f"fps={FPS}", "-f", "rawvideo",
                            "-pix_fmt", "rgb24", "-"], stdout=subprocess.PIPE)
    enc = subprocess.Popen([FF, "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{OW}x{OH}",
                            "-r", str(FPS), "-i", "-", "-c:v", "libx264", "-preset", "slow", "-crf", "24",
                            "-pix_fmt", "yuv420p", "-profile:v", "high", "-movflags", "+faststart", "-an",
                            f"{S}/out/{name}.mp4"], stdin=subprocess.PIPE)
    size = SW * SH * 3
    src_i, frame = -1, None
    for to, tsrc in plan:
        want = int(tsrc * FPS)
        while src_i < want:
            raw = dec.stdout.read(size)
            if len(raw) < size:
                break
            frame, src_i = raw, src_i + 1
        img = Image.frombytes("RGB", (SW, SH), frame)
        cx, cy, h = camera(keys, to)
        w = h * ASPECT
        x0 = min(max(cx - w / 2, 0), 402 - w)
        y0 = min(max(cy - h / 2, 0), 874 - h)
        box = tuple(int(round(v * SCALE)) for v in (x0, y0, x0 + w, y0 + h))
        crop = img.crop(box)
        d = ImageDraw.Draw(crop, "RGBA")
        for tt, x, y in tap_out:
            age = to - tt
            if 0 <= age < 0.7:
                k = age / 0.7
                px, py = (x - x0) * SCALE, (y - y0) * SCALE
                r = (22 + 34 * smooth(k)) * SCALE * ring_scale
                a = int(255 * (1 - k))
                d.ellipse((px - r, py - r, px + r, py + r), outline=GOLD + (a,), width=int(4 * SCALE))
                if age < 0.25:
                    rd = 16 * SCALE * ring_scale
                    d.ellipse((px - rd, py - rd, px + rd, py + rd), fill=GOLD + (int(140 * (1 - age / 0.25)),))
        enc.stdin.write(crop.resize((OW, OH), Image.LANCZOS).tobytes())
    enc.stdin.close()
    enc.wait()
    dec.kill()
    print(name, f"{len(plan) / FPS:.1f}s")


FULL = 580  # a full-width crop: 402 x 580 points
R = 402     # a centre x this far right pins the crop to the right edge: Arabic lines start there
CLIPS = {
    # «По памяти»: the three taps at the top, then the hidden page opens word by word as the recitation goes (sped up).
    "plus_memory": ("memory", [(1.2, 5.6, 1.0), (5.6, 21.0, 2.6)],
                    [(0.0, 201, 344, FULL), (3.6, 201, 344, FULL), (4.8, 201, 470, FULL), (10.4, 201, 470, FULL)]),
    # Mistakes: ayah 4 without «يوم». Only the text while the ayah is read, then in to the word marked in colour, then down to
    # the bar that names it (the bar is kept out of the picture before: it says «без ошибок» for a moment first).
    "plus_mistakes": ("memory", [(22.4, 29.25, 1.0)],
                      [(0.0, R, 300, 440), (4.4, R, 300, 440), (5.1, 150, 360, 300), (5.7, 150, 360, 300),
                       (6.2, 201, 735, 330), (6.9, 201, 735, 330)]),
    # Voice lesson: «Прочитать вслух», the app listens, the hidden ayah opens (slowed down where it opens), then closer.
    "plus_voice": ("lesson", [(28.1, 29.5, 1.0), (29.5, 31.4, 0.55), (31.4, 33.6, 1.0)],
                   [(0.0, 201, 550, FULL), (4.4, 201, 550, FULL), (5.3, R, 330, 400), (7.2, R, 330, 400)]),
    # Hint levels: first letter, first word, then the voice opens the rest (the waits in between cut out).
    "plus_levels": ("levels", [(1.3, 4.4, 1.0), (8.9, 11.9, 1.0), (12.0, 18.6, 1.5)],
                    [(0.0, 201, 550, FULL), (9.2, 201, 550, FULL), (10.3, R, 440, 470), (10.5, R, 440, 470)]),
}

if __name__ == "__main__":
    import os
    os.makedirs(f"{S}/out", exist_ok=True)
    for name in (sys.argv[1:] or CLIPS):
        src, segs, keys = CLIPS[name]
        make(name, src, segs, keys)
