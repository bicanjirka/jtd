"""Lays out films of looks: <films>/<KIND>/000.png, 001.png, ... painted at 100/3 frames a second.

films.py sheet <films> <out.png> [moments=10] [tile=190]       a row a kind, evenly picked moments
films.py compare <old> <new> <out.gif> [speed=1] [tile=200]    old above new, every kind starting together, real time
"""
import glob
import os
import sys

from PIL import Image, ImageDraw

BACK = (0x2A, 0x24, 0x1E)
LABEL = (170, 170, 170)


def kinds(films):
    return sorted(d for d in os.listdir(films) if os.path.isdir(os.path.join(films, d)))


def film(films, kind, tile):
    files = sorted(glob.glob(os.path.join(films, kind, "*.png")))
    return [Image.open(f).convert("RGB").resize((tile, tile), Image.LANCZOS) for f in files]


def sheet(films, out, moments=10, tile=190):
    moments, tile = int(moments), int(tile)
    rows = kinds(films)
    image = Image.new("RGB", (tile * moments, tile * len(rows)), BACK)
    pen = ImageDraw.Draw(image)
    for r, kind in enumerate(rows):
        frames = film(films, kind, tile)
        for c in range(moments):
            i = round(c * (len(frames) - 1) / max(1, moments - 1))
            image.paste(frames[i], (c * tile, r * tile))
            pen.text((c * tile + 3, r * tile + 3), f"{kind if c == 0 else ''} {i * 0.03:.2f}", fill=LABEL)
    image.save(out)


def compare(old, new, out, speed=1, tile=200):
    speed, tile = float(speed), int(tile)
    columns = kinds(new)
    reels = [{k: film(d, k, tile) if os.path.isdir(os.path.join(d, k)) else [] for k in columns} for d in (old, new)]
    longest = max(len(f) for reel in reels for f in reel.values())
    frames = []
    for i in range(int(longest / speed) + 8):
        image = Image.new("RGB", (tile * len(columns), tile * 2 + 16), BACK)
        pen = ImageDraw.Draw(image)
        for c, kind in enumerate(columns):
            pen.text((c * tile + 6, 2), kind, fill=LABEL)
            for r, reel in enumerate(reels):
                at = int(i * speed)
                if at < len(reel[kind]):
                    image.paste(reel[kind][at], (c * tile, 16 + r * tile))
        frames.append(image)
    picked = [frames[min(len(frames) - 1, q * len(frames) // 9 + 1)] for q in range(8)]
    tones = Image.new("RGB", (picked[0].width, picked[0].height * 8))
    for q, image in enumerate(picked):
        tones.paste(image, (0, q * image.height))
    palette = tones.quantize(255)
    frames = [f.quantize(palette=palette, dither=0) for f in frames]
    frames[0].save(out, save_all=True, append_images=frames[1:], duration=30, loop=0)


if __name__ == "__main__":
    {"sheet": sheet, "compare": compare}[sys.argv[1]](*sys.argv[2:])
