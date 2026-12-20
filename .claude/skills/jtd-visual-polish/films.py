"""Lays out films of looks: <films>/<KIND>/000.png, 001.png, ... painted at 100/3 frames a second.
A kind filmed with several seeds has a folder per seed, <KIND>-s<seed>.

films.py frames <films> <out.png> [kinds=A,B] [from=0] [to=end] [tile=260]   consecutive frames, wrapped; out-1.png, ... past one picture
films.py sheet <films> <out.png> [kinds=A,B] [moments=8] [at=0.1,0.3] [tile=190]   a row a kind, evenly picked moments or the times at=
films.py compare <old> <new> <out.gif> [kinds=A,B] [speed=1] [tile=200]        old above new, every kind starting together, real time
films.py clean <job>                                                          deletes all but .md and .txt under <job>, which must hold a journal.md

kinds= matches a folder by its start, so CRYO takes CRYO-s1, CRYO-s2, ...
"""
import glob
import math
import os
import sys

from PIL import Image, ImageDraw

BACK = (0x2A, 0x24, 0x1E)
LABEL = (170, 170, 170)
SECONDS_A_FRAME = 0.03
WIDEST = 1560


def kinds(films, wanted=None):
    found = sorted(d for d in os.listdir(films) if os.path.isdir(os.path.join(films, d)))
    if not wanted:
        return found
    starts = wanted.split(",")
    return [d for d in found if any(d.startswith(s) for s in starts)]


def frame_files(films, kind):
    return sorted(glob.glob(os.path.join(films, kind, "*.png")))


def load(path, tile):
    return Image.open(path).convert("RGB").resize((tile, tile), Image.LANCZOS)


def frames(films, out, kinds_=None, start=0, end=None, tile=260):
    tile, start = int(tile), int(start)
    per_row = max(1, WIDEST // tile)
    rows_a_picture = max(1, WIDEST // tile)
    cells = []
    for kind in kinds(films, kinds_):
        files = frame_files(films, kind)
        stop = len(files) if end is None else min(len(files), int(end) + 1)
        cells += [(kind, i, files[i]) for i in range(start, stop)]
    pictures = math.ceil(len(cells) / (per_row * rows_a_picture))
    stem, suffix = os.path.splitext(out)
    for p in range(pictures):
        part = cells[p * per_row * rows_a_picture:(p + 1) * per_row * rows_a_picture]
        rows = math.ceil(len(part) / per_row)
        image = Image.new("RGB", (tile * min(per_row, len(part)), tile * rows), BACK)
        pen = ImageDraw.Draw(image)
        for n, (kind, i, path) in enumerate(part):
            x, y = (n % per_row) * tile, (n // per_row) * tile
            image.paste(load(path, tile), (x, y))
            pen.text((x + 3, y + 3), f"{kind} {i * SECONDS_A_FRAME:.2f}", fill=LABEL)
        image.save(out if pictures == 1 else f"{stem}-{p + 1}{suffix}")


def sheet(films, out, kinds_=None, moments=8, at=None, tile=190):
    tile = int(tile)
    rows = kinds(films, kinds_)
    times = [float(t) for t in at.split(",")] if at else None
    columns = len(times) if times else int(moments)
    image = Image.new("RGB", (tile * columns, tile * len(rows)), BACK)
    pen = ImageDraw.Draw(image)
    for r, kind in enumerate(rows):
        files = frame_files(films, kind)
        for c in range(columns):
            if times:
                i = min(len(files) - 1, round(times[c] / SECONDS_A_FRAME))
            else:
                i = round(c * (len(files) - 1) / max(1, columns - 1))
            image.paste(load(files[i], tile), (c * tile, r * tile))
            pen.text((c * tile + 3, r * tile + 3), f"{kind if c == 0 else ''} {i * SECONDS_A_FRAME:.2f}", fill=LABEL)
    image.save(out)


def compare(old, new, out, kinds_=None, speed=1, tile=200):
    speed, tile = float(speed), int(tile)
    columns = kinds(new, kinds_)
    reels = [{k: [load(f, tile) for f in frame_files(d, k)] if os.path.isdir(os.path.join(d, k)) else [] for k in columns}
             for d in (old, new)]
    longest = max(len(f) for reel in reels for f in reel.values())
    pictures = []
    for i in range(int(longest / speed) + 8):
        image = Image.new("RGB", (tile * len(columns), tile * 2 + 16), BACK)
        pen = ImageDraw.Draw(image)
        for c, kind in enumerate(columns):
            pen.text((c * tile + 6, 2), kind, fill=LABEL)
            for r, reel in enumerate(reels):
                at = int(i * speed)
                if at < len(reel[kind]):
                    image.paste(reel[kind][at], (c * tile, 16 + r * tile))
        pictures.append(image)
    picked = [pictures[min(len(pictures) - 1, q * len(pictures) // 9 + 1)] for q in range(8)]
    tones = Image.new("RGB", (picked[0].width, picked[0].height * 8))
    for q, image in enumerate(picked):
        tones.paste(image, (0, q * image.height))
    palette = tones.quantize(255)
    pictures = [p.quantize(palette=palette, dither=0) for p in pictures]
    pictures[0].save(out, save_all=True, append_images=pictures[1:], duration=30, loop=0)


def clean(job):
    if not os.path.isfile(os.path.join(job, "journal.md")):
        sys.exit(f"{job} holds no journal.md: not a polish job folder, nothing deleted")
    freed = 0
    # A worktree in the job folder (before/, work/) is git's to remove, never this.
    worktrees = [os.path.join(job, d) for d in os.listdir(job) if os.path.exists(os.path.join(job, d, ".git"))]
    if worktrees:
        sys.exit(f"{job} still holds the worktrees {worktrees}: remove them with git worktree remove first, nothing deleted")
    for folder, _, files in os.walk(job, topdown=False):
        for f in files:
            if not f.endswith((".md", ".txt")):
                path = os.path.join(folder, f)
                freed += os.path.getsize(path)
                os.remove(path)
        if folder != job and not os.listdir(folder):
            os.rmdir(folder)
    print(f"freed {freed / 1e6:.1f} MB; kept the .md and .txt files of {job}")


def call(command, args):
    positional = [a for a in args if "=" not in a]
    named = dict(a.split("=", 1) for a in args if "=" in a)
    renamed = {"kinds": "kinds_", "from": "start", "to": "end"}
    command(*positional, **{renamed.get(k, k): v for k, v in named.items()})


if __name__ == "__main__":
    call({"frames": frames, "sheet": sheet, "compare": compare, "clean": clean}[sys.argv[1]], sys.argv[2:])
