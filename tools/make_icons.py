"""Builds the launcher icons from the Anton font: a Yeşilçam poster sunburst,
a black 45 record with a gold label, and a cream "S" over it."""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

BASE = "app/src/main/res/"
FONT = BASE + "font/anton.ttf"
RED = (200, 32, 47, 255)
RAY = (176, 24, 38, 255)
INK = (27, 21, 18, 255)
GROOVE = (70, 58, 52, 255)
GOLD = (232, 176, 74, 255)
CREAM = (241, 230, 210, 255)
SS = 4  # draw large, then shrink for smooth edges


def sunburst(size):
    im = Image.new("RGBA", (size, size), RED)
    d = ImageDraw.Draw(im)
    c = size / 2
    r = size * 0.75
    rays = 24
    for i in range(0, rays, 2):
        a0 = 2 * math.pi * i / rays
        a1 = 2 * math.pi * (i + 1) / rays
        d.polygon([(c, c), (c + r * math.cos(a0), c + r * math.sin(a0)), (c + r * math.cos(a1), c + r * math.sin(a1))], fill=RAY)
    return im


def record(img, cx, cy, r, mono=False):
    d = ImageDraw.Draw(img)
    w = max(1, int(r * 0.03))
    if mono:
        d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=(0, 0, 0, 255), width=int(r * 0.14))
        return
    # a gold rim so the black record stands off the red
    d.ellipse((cx - r * 1.05, cy - r * 1.05, cx + r * 1.05, cy + r * 1.05), fill=GOLD)
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=INK)
    for f in (0.9, 0.8, 0.7, 0.6):
        d.ellipse((cx - r * f, cy - r * f, cx + r * f, cy + r * f), outline=GROOVE, width=w)
    lr = r * 0.42
    d.ellipse((cx - lr, cy - lr, cx + lr, cy + lr), fill=GOLD)
    # a shine across the grooves
    d.arc((cx - r * 0.85, cy - r * 0.85, cx + r * 0.85, cy + r * 0.85), 200, 250, fill=(120, 105, 95, 255), width=w * 2)


def letter(img, cx, cy, h, mono=False):
    d = ImageDraw.Draw(img)
    f = ImageFont.truetype(FONT, int(h))
    bb = d.textbbox((0, 0), "S", font=f, anchor="lt")
    x = cx - (bb[2] - bb[0]) / 2 - bb[0]
    y = cy - (bb[3] - bb[1]) / 2 - bb[1]
    if mono:
        d.text((x, y), "S", font=f, fill=(0, 0, 0, 255), anchor="lt")
        return
    stroke = max(2, int(h * 0.035))
    off = int(h * 0.05)
    d.text((x + off, y + off), "S", font=f, fill=INK, stroke_width=stroke, stroke_fill=INK, anchor="lt")
    d.text((x, y), "S", font=f, fill=CREAM, stroke_width=stroke, stroke_fill=INK, anchor="lt")


def foreground(px, mono=False, ss=SS):
    """Adaptive-icon foreground: 108 units, art kept inside the 66-unit safe circle."""
    big = px * ss
    im = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    u = big / 108
    record(im, big / 2, big / 2, 29 * u, mono)
    letter(im, big / 2, big / 2, 38 * u, mono)
    return im.resize((px, px), Image.LANCZOS)


def legacy(px):
    big = px * SS
    bg = sunburst(big)
    mask = Image.new("L", (big, big), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, big - 1, big - 1), radius=int(big * 0.22), fill=255)
    # the visible part of an adaptive icon is the middle 72 of its 108 units
    fg = foreground(int(big * 108 / 72), ss=1)
    m = (fg.size[0] - big) // 2
    bg.alpha_composite(fg.crop((m, m, m + big, m + big)))
    out = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    out.paste(bg, (0, 0), mask)
    return out.resize((px, px), Image.LANCZOS)


def main(base=BASE):
    for name, scale in {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}.items():
        folder = base + f"mipmap-{name}/"
        os.makedirs(folder, exist_ok=True)
        fg = int(108 * scale)
        foreground(fg).save(folder + "ic_launcher_foreground.png")
        foreground(fg, mono=True).save(folder + "ic_launcher_monochrome.png")
        sunburst(fg).save(folder + "ic_launcher_background.png")
        legacy(int(48 * scale)).save(folder + "ic_launcher.png")
    print("icons ok")


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "preview":
        legacy(512).save(sys.argv[2])
    else:
        main()
