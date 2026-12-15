#!/usr/bin/env python3
"""Draws the two 16x16 item textures (officer_horn, boatswain_whistle) with the standard library only.
Original pixel art, no third-party art. Run: python3 tools/gen_textures.py"""
import struct, zlib, pathlib

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/tradewind_war_horns/textures/item"

def png(path, px, w=16, h=16):
    raw = b"".join(b"\x00" + bytes(sum((list(px.get((x, y), (0, 0, 0, 0))) for x in range(w)), [])) for y in range(h))
    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))

def horn(body, dark, light, band):
    px = {}
    # a curved horn: wide bell at lower left rising to a mouthpiece at upper right
    pts = [(2, 12), (3, 12), (4, 11), (5, 10), (6, 9), (7, 8), (8, 7), (9, 6), (10, 5), (11, 4), (12, 3)]
    for i, (x, y) in enumerate(pts):
        r = max(0, 3 - i // 3)
        for dx in range(-r, r + 1):
            for dy in range(-r, r + 1):
                if dx * dx + dy * dy <= r * r + 1:
                    px[(x + dx, y + dy)] = body
    for (x, y), c in list(px.items()):
        if (x + 1, y + 1) not in px: px[(x, y)] = dark
        elif (x - 1, y - 1) not in px: px[(x, y)] = light
    for (x, y) in [(5, 10), (6, 10), (5, 9), (6, 8), (7, 9)]:
        if (x, y) in px: px[(x, y)] = band
    return {k: v + (255,) if len(v) == 3 else v for k, v in px.items()}

OUT.mkdir(parents=True, exist_ok=True)
png(OUT / "officer_horn.png", horn((200, 160, 90), (120, 85, 40), (240, 215, 150), (170, 40, 40)))
png(OUT / "boatswain_whistle.png", horn((170, 175, 185), (90, 95, 110), (225, 228, 235), (60, 70, 90)))
print("wrote", OUT)
