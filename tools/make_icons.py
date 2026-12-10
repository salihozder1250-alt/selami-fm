"""Builds the launcher icons (red square, cream Anton "S") from the Anton font."""
import os
from PIL import Image, ImageDraw, ImageFont

BASE = "app/src/main/res/"
FONT = BASE + "font/anton.ttf"
RED, CREAM, INK = (200, 32, 47, 255), (241, 230, 210, 255), (27, 21, 18, 255)


def glyph(img, cx, cy, h):
    d = ImageDraw.Draw(img)
    f = ImageFont.truetype(FONT, int(h))
    bb = d.textbbox((0, 0), "S", font=f, anchor="lt")
    x = cx - (bb[2] - bb[0]) / 2 - bb[0]
    y = cy - (bb[3] - bb[1]) / 2 - bb[1]
    off = max(1, int(h * 0.045))
    d.text((x + off, y + off), "S", font=f, fill=INK)
    d.text((x, y), "S", font=f, fill=CREAM)


for name, scale in {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}.items():
    folder = BASE + f"mipmap-{name}/"
    os.makedirs(folder, exist_ok=True)
    fg = int(108 * scale)
    im = Image.new("RGBA", (fg, fg), (0, 0, 0, 0))
    glyph(im, fg / 2, fg / 2, fg * 0.42)
    im.save(folder + "ic_launcher_foreground.png")
    size = int(48 * scale)
    big = size * 4
    im = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    ImageDraw.Draw(im).rounded_rectangle((0, 0, big - 1, big - 1), radius=int(big * 0.22), fill=RED)
    glyph(im, big / 2, big / 2, big * 0.62)
    im.resize((size, size), Image.LANCZOS).save(folder + "ic_launcher.png")
print("icons ok")
