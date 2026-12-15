#!/usr/bin/env python3
"""Draws publish/icon-512.png and icon-400.png (original art: a brass horn on a dark red field). Needs Pillow.
Run: python3 tools/gen_icon.py"""
import math, pathlib
from PIL import Image, ImageDraw, ImageFilter

OUT = pathlib.Path(__file__).resolve().parent.parent / "publish"

def draw(size):
    s = size * 2  # supersample
    img = Image.new("RGB", (s, s))
    px = img.load()
    for y in range(s):
        for x in range(s):
            d = math.hypot(x - s * 0.5, y - s * 0.45) / (s * 0.75)
            k = min(1.0, d)
            px[x, y] = (int(120 - 60 * k), int(28 - 14 * k), int(30 - 14 * k))
    g = ImageDraw.Draw(img)
    # horn: swept curve from a small mouthpiece (upper right) to a wide bell (lower left)
    pts = []
    n = 60
    for i in range(n + 1):
        t = i / n
        x = s * (0.80 - 0.62 * t)
        y = s * (0.22 + 0.58 * t * t + 0.10 * t)
        r = s * (0.025 + 0.15 * t ** 2.2)
        pts.append((x, y, r))
    for (x, y, r) in pts:
        g.ellipse([x - r, y - r, x + r, y + r], fill=(214, 168, 78))
    for (x, y, r) in pts:   # highlight along the top edge
        g.ellipse([x - r * 0.55 - r * 0.2, y - r * 0.55 - r * 0.25, x + r * 0.15 - r * 0.2, y + r * 0.15 - r * 0.25], fill=(244, 222, 150))
    x, y, r = pts[-1]       # dark bell mouth
    g.ellipse([x - r * 0.62, y - r * 0.62, x + r * 0.62, y + r * 0.62], fill=(60, 30, 20))
    for t in (0.25, 0.5):   # two red bands
        x, y, r = pts[int(n * t)]
        g.ellipse([x - r * 1.02, y - r * 1.02, x + r * 1.02, y + r * 1.02], outline=(170, 40, 40), width=max(2, int(s * 0.012)))
    # three sound arcs
    for k, a in enumerate((0.28, 0.40, 0.52)):
        g.arc([s * (0.80 - a * 0.1) - s * a * 0.55, s * 0.22 - s * a * 0.55, s * (0.80 - a * 0.1) + s * a * 0.55, s * 0.22 + s * a * 0.55],
              start=-60, end=20, fill=(240, 235, 220), width=max(3, int(s * 0.014)))
    return img.filter(ImageFilter.GaussianBlur(0.6)).resize((size, size), Image.LANCZOS)

OUT.mkdir(exist_ok=True)
draw(512).save(OUT / "icon-512.png")
draw(400).save(OUT / "icon-400.png")
print("wrote", OUT)
