"""Snap a pop-card box to the exact rectangle of one UI block in a capture (Pillow only, no numpy).

The storyboard gives, per screen and platform, a rough box and a seed point that lies on the block's own fill colour
(left padding of a card, not on text). The block rectangle is then found in the pixels, so it stays exact when texts change
length (other languages):

  card : flood along rows/columns from the seed while the pixel keeps the seed's fill colour; the outermost extent over many
         rows/columns wins (text inside the card only stops some of the scans). One seed = one card.
  cards: several seeds, the union of their rectangles (the three answer cards of the quiz).
  gap  : the block sits inside a bigger card (rows of a list, a section of the report). Left/right come from the card
         around the seed (inset by `inset` px), top/bottom are moved to the nearest blank row of that card, so no line is cut.
  ink  : no card at all (the Arabic text of the feed): bounding box of the non-background pixels inside the rough box, plus
         an even padding.

snap(shot, spec, label) -> (x0, y0, x1, y1, radius, fill) in capture pixels; `fill` is the colour around the block (to paint
over its source). Raises RuntimeError when the result is not plausible.
"""
from __future__ import annotations

TOL = 4


def _close(a, b, tol):
    return abs(a[0] - b[0]) <= tol and abs(a[1] - b[1]) <= tol and abs(a[2] - b[2]) <= tol


def _scan(px, x, y, dx, dy, fill, tol, limit):
    """Last coordinate (x or y) reached from (x, y) in direction (dx, dy) while the colour stays `fill` (2 misses tolerated)."""
    cx, cy = x, y
    miss = 0
    last = (x, y)
    for _ in range(limit):
        nx, ny = cx + dx, cy + dy
        if not (0 <= nx < px.size[0] and 0 <= ny < px.size[1]):
            break
        if _close(px.im[nx, ny], fill, tol):
            miss = 0
            last = (nx, ny)
        else:
            miss += 1
            if miss >= 5:
                break
        cx, cy = nx, ny
    return last


class _Px:
    def __init__(self, im):
        self.im = im.load()
        self.size = im.size


def _card(px, W, H, seed, box, tol, label):
    sx, sy = round(seed[0] * W), round(seed[1] * H)
    fill = px.im[sx, sy]
    bx0, by0, bx1, by1 = round(box[0] * W), round(box[1] * H), round(box[2] * W), round(box[3] * H)
    rows = [by0 + (by1 - by0) * k // 12 for k in range(1, 12)] + [sy]
    cols = [sx, W - sx] + [bx0 + (bx1 - bx0) * k // 24 for k in range(2, 23)]
    left = right = sx
    for y in rows:
        if not _close(px.im[sx, y], fill, tol):
            continue
        left = min(left, _scan(px, sx, y, -1, 0, fill, tol, W)[0])
        right = max(right, _scan(px, sx, y, 1, 0, fill, tol, W)[0])
    top = bottom = sy
    for x in cols:
        if not (0 <= x < W) or not _close(px.im[x, sy], fill, tol):
            continue
        top = min(top, _scan(px, x, sy, 0, -1, fill, tol, H)[1])
        bottom = max(bottom, _scan(px, x, sy, 0, 1, fill, tol, H)[1])
    return left, top, right + 1, bottom + 1, fill


def _radius(px, rect, fill, tol):
    """Corner radius: the first fill pixel on the second row of the card, counted from its left edge."""
    x0, y0, x1, y1 = rect
    for dy in (2, 3):
        for x in range(x0, min(x0 + 140, x1)):
            if _close(px.im[x, min(y0 + dy, px.size[1] - 1)], fill, tol):
                return max(0, x - x0) + 2
    return 0


def _blank_rows(px, x0, x1, y0, y1, fill, tol):
    out = {}
    for y in range(y0, y1):
        ok = True
        for x in range(x0, x1, 2):
            if not _close(px.im[x, y], fill, tol):
                ok = False
                break
        out[y] = ok
    return out


def snap(shot, spec, label):
    W, H = shot.size
    px = _Px(shot.convert("RGB"))
    mode = spec["mode"]
    tol = spec.get("tol", TOL)
    box = spec["box"]
    area = (box[2] - box[0]) * W * (box[3] - box[1]) * H
    radius = 0
    if mode == "card":
        x0, y0, x1, y1, fill = _card(px, W, H, spec["seed"], box, tol, label)
        grow = spec.get("grow", 0)
        x0, y0, x1, y1 = x0 - grow, y0 - grow, x1 + grow, y1 + grow
        radius = _radius(px, (x0 + grow, y0 + grow, x1 - grow, y1 - grow), fill, tol) + grow
        around = px.im[max(0, x0 - 6), (y0 + y1) // 2]
    elif mode == "cards":
        rects = []
        first_fill = px.im[round(spec["cards"][0]["seed"][0] * W), round(spec["cards"][0]["seed"][1] * H)]
        for sub in spec["cards"]:
            sp = px.im[round(sub["seed"][0] * W), round(sub["seed"][1] * H)]
            if not _close(sp, first_fill, tol):
                print(f"snap {label}: seed {sub['seed']} is not on the card colour, skipped")
                continue
            r = _card(px, W, H, sub["seed"], sub["box"], tol, label)
            rects.append(r)
        fill = rects[0][4]
        grow = spec.get("grow", 0)
        x0 = min(r[0] for r in rects) - grow
        y0 = min(r[1] for r in rects) - grow
        x1 = max(r[2] for r in rects) + grow
        y1 = max(r[3] for r in rects) + grow
        radius = _radius(px, (rects[0][0], rects[0][1], rects[0][2], rects[0][3]), fill, tol) + grow
        around = px.im[max(0, x0 - 6), (y0 + y1) // 2]
    elif mode == "stack":
        # a stack of cards of one colour (the quiz answers): runs of the card colour down one column near the left edge;
        # the number of cards differs per language, so no fixed seeds
        fill = tuple(spec["fill"])
        cx = round(spec["x"] * W)
        ys0, ys1 = round(box[1] * H), round(box[3] * H)
        runs, start, gap = [], None, 0
        for y in range(ys0, ys1):
            if _close(px.im[cx, y], fill, tol):
                if start is None:
                    start = y
                gap = 0
            elif start is not None:
                gap += 1
                if gap > 4:
                    runs.append((start, y - gap))
                    start = None
        if start is not None:
            runs.append((start, ys1 - 1))
        runs = [r for r in runs if r[1] - r[0] > 0.04 * H]
        if not runs:
            raise RuntimeError(f"{label}: no card of colour {fill} down x={spec['x']}")
        rects = [_card(px, W, H, (spec["x"], (r[0] + r[1]) / 2 / H), [box[0], r[0] / H, box[2], r[1] / H], tol, label) for r in runs]
        grow = spec.get("grow", 0)
        x0 = min(r[0] for r in rects) - grow
        y0 = min(r[1] for r in rects) - grow
        x1 = max(r[2] for r in rects) + grow
        y1 = max(r[3] for r in rects) + grow
        radius = _radius(px, (rects[0][0], rects[0][1], rects[0][2], rects[0][3]), fill, tol) + grow
        around = px.im[max(0, x0 - 6), (y0 + y1) // 2]
        print(f"snap {label}: {len(runs)} cards in the stack")
    elif mode == "gap":
        cx0, cy0, cx1, cy1, fill = _card(px, W, H, spec["seed"], spec.get("card_box", box), tol, label)
        inset = spec.get("inset", 14)
        x0, x1 = cx0 + inset, cx1 - inset
        by0, by1 = round(box[1] * H), round(box[3] * H)
        win = spec.get("gap_window", 70)
        blank = _blank_rows(px, x0, x1, max(cy0, by0 - win), min(cy1, by1 + win), fill, tol)

        def nearest(y, prefer_inside):
            c = [yy for yy, ok in blank.items() if ok]
            if not c:
                raise RuntimeError(f"{label}: no blank row near y={y}")
            return min(c, key=lambda yy: abs(yy - y))
        # pad: keep a few blank rows of the block's own margin
        y0 = nearest(by0, True) + spec.get("lead", 0)
        y1 = nearest(by1, False)
        radius = 0
        around = fill
    elif mode == "ink":
        bg = px.im[max(1, round(0.5 * W)), round((box[1] * H + box[3] * H) / 2)] if "bg" not in spec else tuple(spec["bg"])
        # the background colour: the most frequent colour of the rough box
        crop = shot.crop((round(box[0] * W), round(box[1] * H), round(box[2] * W), round(box[3] * H)))
        bg = max(crop.convert("RGB").getcolors(crop.width * crop.height))[1]
        xl, xr = round(spec.get("x_range", [0.0, 1.0])[0] * W), round(spec.get("x_range", [0.0, 1.0])[1] * W)
        by0, by1 = round(box[1] * H), round(box[3] * H)
        minx = miny = 10 ** 9
        maxx = maxy = -1
        if spec.get("first_block"):
            # the first block of text rows in a wide band (the position of the Arabic differs per language): rows with at
            # least `min_row` of the width in ink are text rows; rows closer than `gap` of the height belong to one block
            need = spec.get("min_row", 0.04) * W
            rows = []
            for y in range(by0, by1):
                n = 0
                for x in range(xl, xr, 2):
                    if not _close(px.im[x, y], bg, 14):
                        n += 2
                if n >= need:
                    rows.append(y)
            if not rows:
                raise RuntimeError(f"{label}: no text rows in {box}")
            end = rows[0]
            for y in rows:
                if y - end > spec.get("gap", 0.03) * H:
                    break
                end = y
            by0, by1 = rows[0], end + 1
            spec = dict(spec, _fb=True)
        for y in range(by0, by1):
            for x in range(xl, xr, 1):
                if not _close(px.im[x, y], bg, 14):
                    minx, maxx = min(minx, x), max(maxx, x)
                    miny, maxy = min(miny, y), max(maxy, y)
        if maxx < 0:
            raise RuntimeError(f"{label}: no ink found in {box}")
        pad = round(spec.get("pad", 0.03) * W)
        x0, x1, y0, y1 = minx - pad, maxx + pad, miny - pad, maxy + pad
        fill = bg
        around = bg
        radius = round(0.03 * W)
    else:
        raise RuntimeError(f"{label}: unknown snap mode {mode}")
    if "y_max" in spec:
        y1 = min(y1, round(spec["y_max"] * H))
    if "y_min" in spec:
        y0 = max(y0, round(spec["y_min"] * H))
    x0, y0, x1, y1 = max(0, x0), max(0, y0), min(W, x1), min(H, y1)
    w, h = x1 - x0, y1 - y0
    ratio = 1.0 if spec.get("_fb") else (w * h) / area
    ok = w > 0.12 * W and h > 0.02 * H and 0.25 <= ratio <= 3.0
    print(f"snap {label}: {mode} rect=({x0},{y0},{x1},{y1}) {w}x{h} r={radius} fill={fill} ratio={ratio:.2f}" + ("" if ok else "  UNSURE"))
    if not ok:
        raise RuntimeError(f"snap {label}: unsure result {x0, y0, x1, y1} for rough box {box} (area ratio {ratio:.2f})")
    return x0, y0, x1, y1, radius, around
