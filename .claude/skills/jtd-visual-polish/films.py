"""Lays out films of looks: <films>/<KIND>/000.png, 001.png, ... painted at 100/3 frames a second.
A kind filmed with several seeds has a folder per seed, <KIND>-s<seed>.

films.py frames <films> <out.png> [kinds=A,B] [from=0] [to=end] [tile=260]   consecutive frames, wrapped; out-1.png, ... past one picture
films.py sheet <films> <out.png> [kinds=A,B] [moments=8] [at=0.1,0.3] [tile=190]   a row a kind, evenly picked moments or the times at=
films.py compare <old> <new> <out.gif> [kinds=A,B] [speed=1] [tile=200]        old above new, every kind starting together, real time
films.py motion <films> [kinds=A,B] [jump=4]                                  per-frame change as text: jumps, pops and a sudden end
films.py tile <out.png> <picture or glob>... [crop=x,y,w,h] [zoom=1] [labels=a,b] [columns=6]   single pictures side by side
films.py clean <job>                                                          deletes all but .md and .txt under <job>, which must hold a journal.md

kinds= matches a folder by its start, so CRYO takes CRYO-s1, CRYO-s2, ...
"""
import glob
import math
import os
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFont, ImageStat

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
    """The picture fitted into a square tile, its aspect kept."""
    image = Image.open(path).convert("RGB")
    scale = tile / max(image.width, image.height)
    image = image.resize((max(1, round(image.width * scale)), max(1, round(image.height * scale))), Image.LANCZOS)
    square = Image.new("RGB", (tile, tile), BACK)
    square.paste(image, ((tile - image.width) // 2, (tile - image.height) // 2))
    return square


def change(a, b, size=(44, 52)):
    """How much two frames differ: summed over the pixels of both made small. tower_sheets.py reads it too."""
    small_a, small_b = a.convert("RGB").resize(size), b.convert("RGB").resize(size)
    return sum(ImageStat.Stat(ImageChops.difference(small_a, small_b)).sum)


def motion(films, kinds_=None, jump=4):
    """Per kind: a bar of the change between frames, then each frame whose change stands out of the film's usual one.
    It picks where to look; it never clears a film."""
    jump = float(jump)
    levels = " .:-=+*#%@"
    for kind in kinds(films, kinds_):
        files = frame_files(films, kind)
        if len(files) < 3:
            print(f"{kind}: {len(files)} frames, too few")
            continue
        first = Image.open(files[0])
        size = (64, max(1, round(64 * first.height / first.width)))
        pictures = [Image.open(f) for f in files]
        steps = [change(a, b, size) / (size[0] * size[1] * 3) for a, b in zip(pictures, pictures[1:])]
        usual = sorted(steps)[len(steps) // 2]
        top = max(steps) or 1
        bar = "".join(levels[min(len(levels) - 1, round(step / top * (len(levels) - 1)))] for step in steps)
        print(f"{kind}: {len(files)} frames, usual change {usual:.2f}, most {top:.2f} (of 255 a pixel)")
        print(f"  |{bar}|")
        floor = max(usual * jump, 0.5)
        for i, step in enumerate(steps):
            if step >= floor:
                after = steps[i + 1:]
                still = after and max(after) < max(usual, 0.05) * 0.5
                what = "then still: a sudden end or a swap into rest" if still else "a jump: a pop, swap or step"
                print(f"  frames {i}-{i + 1} ({(i + 1) * SECONDS_A_FRAME:.2f}s): {step:.2f}, {step / max(usual, 0.01):.0f}x usual, {what}")


def tile(out, *pictures, crop=None, zoom=1, labels=None, columns=6):
    """Single pictures side by side at their own aspect, each cropped and zoomed alike, labelled by name or labels=."""
    zoom, columns = float(zoom), int(columns)
    files = [f for p in pictures for f in (sorted(glob.glob(p)) if any(c in p for c in "*?[") else [p])]
    names = labels.split(",") if labels else [os.path.splitext(os.path.basename(f))[0] for f in files]
    box = tuple(int(v) for v in crop.split(",")) if crop else None
    images = []
    for f in files:
        image = Image.open(f).convert("RGB")
        if box:
            image = image.crop((box[0], box[1], box[0] + box[2], box[1] + box[3]))
        if zoom != 1:
            image = image.resize((round(image.width * zoom), round(image.height * zoom)),
                                 Image.NEAREST if zoom > 1 else Image.LANCZOS)
        images.append(image)
    wide, high = max(i.width for i in images), max(i.height for i in images) + 16
    columns = min(columns, len(images), max(1, WIDEST // wide))
    rows = math.ceil(len(images) / columns)
    sheet_ = Image.new("RGB", (wide * columns, high * rows), BACK)
    pen = ImageDraw.Draw(sheet_)
    for n, image in enumerate(images):
        x, y = (n % columns) * wide, (n // columns) * high
        pen.text((x + 3, y + 2), names[n] if n < len(names) else "", fill=LABEL)
        sheet_.paste(image, (x, y + 16))
    sheet_.save(out)
    print(out, sheet_.size)


def rows(out, titled, wide=WIDEST, scale=1):
    """Pictures at their own size in titled rows, {@code titled} of (title, [(label, picture), ...]), each row wrapped at
    {@code wide}; its text and gaps {@code scale} times as large. families.py lays its sheets with it."""
    gap, text = 4 * scale, 14 * scale
    font = ImageFont.load_default(11 * scale)
    placed, y = [], 0
    for title, cells in titled:
        placed.append((title, 2 * scale, y + 6 * scale, None))
        y += text + 8 * scale
        x = high = 0
        for label, picture in cells:
            image = Image.open(picture).convert("RGB")
            if x and x + image.width > wide:
                x, y, high = 0, y + text + high + gap, 0
            placed.append((label, x, y, image))
            x, high = x + image.width + gap, max(high, image.height)
        y += text + high + gap
    sheet_ = Image.new("RGB", (wide, y), BACK)
    pen = ImageDraw.Draw(sheet_)
    for words, x, y, image in placed:
        pen.text((x + 2 * scale, y), words, fill=LABEL if image else (255, 220, 140), font=font)
        if image:
            sheet_.paste(image, (x, y + text))
    sheet_.save(out)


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
    call({"frames": frames, "sheet": sheet, "compare": compare, "motion": motion, "tile": tile, "clean": clean}[sys.argv[1]],
         sys.argv[2:])
