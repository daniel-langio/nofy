#!/usr/bin/env python3
"""Draws the geyser textures: the pool on the ground and the water jet that rises during an eruption.

  python3 tools/sprites/make-geyser.py

Writes assets/sprites/prototypes/geyser/{pool,jet,jet-idle}.png. Outputs are committed - CI has no
Pillow. The pool is 128x128 and fills a square entity of twice the geyser's radius; the jet is a
strip of 4 frames of 96x144 whose bottom edge sits on the geyser's centre.
"""
import math
import os

from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "assets", "sprites", "prototypes", "geyser")
SS = 4  # supersampling for smooth edges


def smooth(draw_fn, size):
    img = Image.new("RGBA", (size[0] * SS, size[1] * SS), (0, 0, 0, 0))
    draw_fn(ImageDraw.Draw(img), SS)
    return img.resize(size, Image.LANCZOS)


def pool(d, s):
    rings = [
        (64, (24, 70, 150, 255)),
        (60, (40, 110, 200, 255)),
        (46, (70, 150, 225, 255)),
        (30, (120, 195, 240, 255)),
        (14, (200, 235, 250, 255)),
    ]
    for radius, color in rings:
        d.ellipse([(64 - radius) * s, (64 - radius) * s, (64 + radius) * s, (64 + radius) * s], fill=color)
    d.ellipse([4 * s, 4 * s, 124 * s, 124 * s], outline=(210, 235, 250, 255), width=2 * s)


def jet_frame(index):
    rise = (0.35, 0.65, 0.9, 1.0)[index]
    height = int(130 * rise)

    def draw(d, s):
        top = 144 - height
        for y in range(top, 144):
            t = (y - top) / max(1, height)
            half = 8 + 20 * t  # widens towards the base
            shade = int(235 - 70 * t)
            d.rectangle(
                [(48 - half) * s, y * s, (48 + half) * s, (y + 1) * s],
                fill=(shade - 40, shade, 255, 235),
            )
        d.ellipse([(48 - 20) * s, (top - 6) * s, (48 + 20) * s, (top + 10) * s], fill=(245, 252, 255, 255))
        for k in range(5):
            angle = math.radians(200 + k * 35)
            px = 48 + math.cos(angle) * (24 + 4 * index)
            py = top + 6 - math.sin(angle) * (10 + 6 * index)
            d.ellipse([(px - 3) * s, (py - 3) * s, (px + 3) * s, (py + 3) * s], fill=(235, 248, 255, 230))

    return smooth(draw, (96, 144))


os.makedirs(OUT, exist_ok=True)
smooth(pool, (128, 128)).save(os.path.join(OUT, "pool.png"))
sheet = Image.new("RGBA", (96 * 4, 144), (0, 0, 0, 0))
for i in range(4):
    sheet.paste(jet_frame(i), (96 * i, 0))
sheet.save(os.path.join(OUT, "jet.png"))
Image.new("RGBA", (96, 144), (0, 0, 0, 0)).save(os.path.join(OUT, "jet-idle.png"))
