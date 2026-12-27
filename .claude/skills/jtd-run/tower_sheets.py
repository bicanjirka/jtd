"""Pictures of one tower from the game itself, for polishing it (skill jtd-visual-polish-of-tower). Any tower: its nodes
come from its own tree.

tower_sheets.py <TOWER> <out dir> [sheets=tiers,nodes,states,fire,block] [old=<worktree>] [level=5] [at=13,3] [only=<text>]

tiers   tiers 0 to IV and every pick at its tier: large, at true size, and squinted
nodes   every node alone, beside the tower of its tier without it
states  idle, awake, a tier waiting, jammed, blinded, lit and sheltered by a Beacon, and the fullest sets one tree allows
fire    frame by frame round the busiest moment of a fight: tier 0, every pick, the fullest sets with their spells ready
block   a dense block in a fight, at 2x, true size and squinted, and block.gif

old=    a compiled worktree of the commit before the work: its tower above today's, on every sheet but nodes
only=   the tiles, or rows of fire, whose name holds the text, for a look at one fault
at=     a cell with free cells around it, beside the path

Run it from the root of the worktree under work, after jtd-run's Build. A sheet that says FAILED names a node that could
not be bought there.
"""
import os
import re
import subprocess
import sys
import time

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageSequence, ImageStat

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "jtd-visual-polish"))
import films  # noqa: E402  the frame difference, shared with the polish films

HERE = os.path.dirname(os.path.abspath(__file__))
BACK = (24, 25, 28)
LABEL = (225, 225, 230)
CELL = 32
WIDEST = 1560
ROMAN = ["0", "I", "II", "III", "IV"]
# Long enough for walkers to come into a short reach before the film starts, and for a slow tower to fire in it.
APPROACH_TICKS = 230
FIRE_TICKS = 200
FIRE_FRAMES = 20
# The change between two small frames, summed over their pixels, below which a tower only breathes.
STILL = 3000


def classpath(root="."):
    """The classes of the worktree at {@code root} under this worktree's tools and libraries, wherever the tools were built to."""
    with open("target/runtime-classpath.txt", encoding="utf-8") as f:
        libraries = f.read().strip()
    return os.pathsep.join([os.path.join(root, "target", "classes"), os.path.join("target", "tools"), HERE, libraries])


class Scenes:
    """Builds the preview's command list and runs it, with the classes of one worktree."""

    def __init__(self, root, out, tag, level, at, tower):
        self.out, self.tag, self.level, self.at, self.tower = out, tag, level, at, tower
        self.classpath = classpath(root)
        self.lines = []
        self.board = None

    def file(self, name, suffix=".png"):
        return os.path.join(self.out, "raw", f"{self.tag}-{name}{suffix}").replace("\\", "/")

    def tower_at(self, x, y, tier, nodes):
        self.lines += [f"place {self.tower} {x} {y}", f"tier {x} {y} {tier}"]
        self.lines += [f"upgrade {x} {y} {node}" for node in nodes]

    def start(self):
        self.lines += [f"level {self.level}", "credits 99999", "lives 100000", "crop off", "squint off", "zoom 1"]

    def crop(self, cells_wide, cells_high):
        x, y = self.at
        w, h = round(cells_wide * CELL), round(cells_high * CELL)
        left = min(max(0, x * CELL + CELL // 2 - w // 2), self.board[0] - w)
        top = min(max(0, y * CELL + CELL // 2 - h * 5 // 8), self.board[1] - h)
        self.lines.append(f"crop {left} {top} {w} {h}")

    def still(self, name, tier, nodes=(), before=(), after=()):
        """One tower alone. {@code before} runs before it is placed, {@code after} once it has settled, with nothing to spend."""
        self.start()
        self.lines += before
        self.tower_at(*self.at, tier, nodes)
        self.lines += ["tick 60", "credits 0", "unselect", "tick 2", *after]
        self.crop(1.9, 2.2)
        self.lines += ["zoom 6", f"render {self.file(name)}", "zoom 1", f"render {self.file(name + '-1x')}"]

    def run(self):
        done = subprocess.run(["java", "-Djava.awt.headless=true", "-cp", self.classpath, "PreviewBoard"],
                              input="\n".join(self.lines + ["quit", ""]), text=True, capture_output=True, encoding="utf-8")
        self.lines = []
        for line in dict.fromkeys(done.stdout.splitlines()):
            if line.startswith(("ERROR", "FAILED")):
                print(f"{self.tag}: {line}")
        if done.returncode:
            sys.exit(done.stderr[-2000:])
        return done.stdout


class Node:
    def __init__(self, line):
        _, tier, self.name, cluster, needs = line.split("|")
        self.tier = int(tier)
        self.cluster = None if cluster == "-" else cluster
        self.needs = [] if needs == "-" else needs.split(",")


def nodes_of(scenes):
    scenes.start()
    scenes.tower_at(*scenes.at, 0, [])
    scenes.lines.append("nodes {} {}".format(*scenes.at))
    said = scenes.run()
    board = re.search(r"board (\d+)x(\d+)", said)
    return [Node(line) for line in said.splitlines() if line.startswith("NODE|")], (int(board[1]), int(board[2]))


def fullest(nodes):
    """Sets that between them hold every pick, each with all that can be bought beside it."""
    clusters = {}
    for node in nodes:
        if node.cluster:
            clusters.setdefault((node.tier, node.cluster), []).append(node.name)
    sets = []
    for i in range(max([len(members) for members in clusters.values()] or [1])):
        picked = {members[i % len(members)] for members in clusters.values()}
        held = []
        for node in sorted(nodes, key=lambda n: n.tier):
            if (not node.cluster or node.name in picked) and all(need in held for need in node.needs):
                held.append(node.name)
        sets.append((f"fullest {i + 1}: " + ", ".join(n.name for n in nodes if n.name in picked and n.name in held), held))
    return sets


def load(path):
    return Image.open(path).convert("RGB")


def alike(a, b):
    """Whether two runs of frames show the same: every frame, but for a palette's rounding."""
    return len(a) == len(b) and all(max(ImageStat.Stat(ImageChops.difference(x, y)).mean) < 0.15 for x, y in zip(a, b))


def tiles(rows, out, side=190, true_size=False):
    """A row per scene set, wrapped: (caption, picture, true size picture)."""
    per_row = WIDEST // side
    high = side * 22 // 19
    step = high + 18 + (80 if true_size else 0)
    lines = [row[i:i + per_row] for row in rows for i in range(0, len(row), per_row)]
    image = Image.new("RGB", (side * max(len(line) for line in lines), step * len(lines)), BACK)
    pen = ImageDraw.Draw(image)
    for r, line in enumerate(lines):
        for c, (caption, picture, small) in enumerate(line):
            x, y = c * side, r * step
            pen.text((x + 3, y + 3), caption[:side // 6], fill=LABEL)
            image.paste(load(picture).resize((side - 4, high - 4), Image.LANCZOS), (x, y + 18))
            if true_size:
                own = load(small)
                image.paste(own, (x, y + 18 + high))
                image.paste(own.convert("L").filter(ImageFilter.GaussianBlur(2)), (x + own.width + 4, y + 18 + high))
    image.save(out)
    print(out, image.size)


class Sheets:

    def __init__(self, sides, out, nodes, only):
        self.sides, self.out, self.nodes, self.only = sides, out, nodes, only

    def wanted(self, scenes):
        return [scene for scene in scenes if not self.only or self.only.lower() in scene[0].lower()]

    def stills(self, name, rows, sides, true_size=False):
        """{@code rows} of (caption, tier, nodes, before, after), painted by each side, its rows one above the other."""
        rows = [row for row in (self.wanted(row) for row in rows) if row]
        laid = []
        for side in sides:
            for r, row in enumerate(rows):
                for c, (_, tier, nodes, before, after) in enumerate(row):
                    side.still(f"{name}{r}-{c}", tier, nodes, before, after)
            side.run()
        for r, row in enumerate(rows):
            for side in sides:
                laid.append([((side.tag + ": " if len(sides) > 1 else "") + scene[0], side.file(f"{name}{r}-{c}"),
                              side.file(f"{name}{r}-{c}-1x")) for c, scene in enumerate(row)])
        if laid:
            tiles(laid, os.path.join(self.out, name + ".png"), true_size=true_size)

    def picks(self):
        return [(node.name, node.tier, [*node.needs, node.name]) for node in self.nodes if node.cluster]

    def tiers(self):
        rows = [[("tier " + ROMAN[t], t, [], [], []) for t in range(5)],
                [(name, tier, nodes, [], []) for name, tier, nodes in self.picks()]]
        self.stills("tiers", rows, self.sides, true_size=True)

    def nodes_alone(self):
        rows = []
        for tier in range(5):
            row = [(f"tier {ROMAN[tier]}, none", tier, [], [], [])]
            for node in self.nodes:
                if node.tier != tier:
                    continue
                if node.needs:
                    row.append((f"({', '.join(node.needs)})", tier, node.needs, [], []))
                row.append((node.name, tier, [*node.needs, node.name], [], []))
            rows.append(row)
        self.stills("nodes", rows, self.sides[-1:])
        if not self.only:
            self.name_unseen(rows)

    def name_unseen(self, rows):
        """Says which nodes leave the standing tower as it is without them: the inventory's first candidates."""
        side, unseen = self.sides[-1], []
        for r, row in enumerate(rows):
            pictures = [load(side.file(f"nodes{r}-{c}")) for c in range(len(row))]
            for c in range(1, len(row)):
                without = c - 1 if row[c - 1][0].startswith("(") else 0
                if not row[c][0].startswith("(") and alike([pictures[without]], [pictures[c]]):
                    unseen.append(row[c][0])
        print("no change on the standing tower:", ", ".join(unseen) or "none")

    def states(self):
        x, y = self.sides[0].at
        full = fullest(self.nodes)
        most = full[0][1]
        wave = ["wave", "tick 30"]
        beacon = [f"place BEACON {x - 1} {y}"]
        row = [("idle", 2, [], [], []), ("awake", 2, [], [], wave), ("a tier waiting", 2, [], [], ["credits 9000", "tick 30"]),
               ("jammed", 4, most, [], [*wave, f"zone jamming_field {x} {y} 1.5 400", "tick 12"]),
               ("blinded", 4, most, [], [*wave, f"zone blinding_field {x} {y} 1.5 400", "tick 12"]),
               ("lit by a Beacon", 4, most, beacon, wave),
               ("sheltered by one", 4, most, [*beacon, f"tier {x - 1} {y} 3", f"upgrade {x - 1} {y} Sanctuary"], wave)]
        held = [("spells full: " + name, 4, nodes, [], [*wave, f"ready {x} {y}", "tick 2"]) for name, nodes in full]
        self.stills("states", [row, [(name, 4, nodes, [], wave) for name, nodes in full], held], self.sides, true_size=True)

    def fire(self):
        x, y = self.sides[0].at
        rows = self.wanted([("tier 0", 0, [])] + self.picks() + [(name, 4, nodes) for name, nodes in fullest(self.nodes)])
        for side in self.sides:
            for r, (_, tier, nodes) in enumerate(rows):
                side.start()
                side.tower_at(x, y, tier, nodes)
                side.lines += ["tick 60", "credits 0", "unselect", "wave", "script 20 walker", f"tick {APPROACH_TICKS}", "script 20 walker",
                               f"ready {x} {y}"]
                side.crop(2.2, 2.6)
                side.lines += ["zoom 4", f"record {side.file(f'fire{r}', '.gif')} {FIRE_TICKS} 1"]
            side.run()
        strips = []
        for r, (name, _, _) in enumerate(rows):
            row = []
            for side in self.sides:
                frames = [f.convert("RGB") for f in ImageSequence.Iterator(Image.open(side.file(f"fire{r}", ".gif")))]
                first = busiest(frames)
                if first is None:
                    print(f"{side.tag}: {name} never moved in {FIRE_TICKS} ticks: no strip")
                    continue
                row.append((f"{side.tag}: {name}, from tick {first}", frames[first:first + FIRE_FRAMES]))
            same = next((shown for shown, strip in strips if len(self.sides) == 1 and row and alike(strip, row[0][1])), None)
            if same:
                print(f"{name} fires as [{same}]: left out")
            else:
                strips += row
        wide = WIDEST // (FIRE_FRAMES // 2)
        for p in range(0, len(strips), 4):
            part = strips[p:p + 4]
            high = wide * 26 // 22
            image = Image.new("RGB", (wide * (FIRE_FRAMES // 2), (2 * high + 18) * len(part)), BACK)
            pen = ImageDraw.Draw(image)
            for s, (caption, frames) in enumerate(part):
                top = s * (2 * high + 18)
                pen.text((3, top + 3), caption, fill=LABEL)
                for i, frame in enumerate(frames):
                    place = (i % (FIRE_FRAMES // 2) * wide, top + 18 + i // (FIRE_FRAMES // 2) * high)
                    image.paste(frame.resize((wide - 2, high - 2), Image.LANCZOS), place)
            out = os.path.join(self.out, f"fire-{p // 4 + 1}.png")
            image.save(out)
            print(out, image.size)

    def block(self):
        x, y = self.sides[0].at
        full = [nodes for _, nodes in fullest(self.nodes)]
        built = [(x - 2, y, 0, []), (x - 1, y, 1, []), (x, y, 2, []), (x + 1, y, 3, [])]
        built += [(x - 1 + i, y + 1, 4, full[i % len(full)]) for i in range(3)]
        for side in self.sides:
            side.start()
            for tower in built:
                side.tower_at(*tower)
            side.lines += ["tick 60", "credits 0", "unselect", "wave", "script 14 walker", "tick 60", "script 14 knight", "tick 20"]
            side.crop(10, 6.2)
            side.lines += ["zoom 2", f"record {side.file('block', '.gif')} 70 2", f"render {side.file('block')}", "zoom 1",
                           f"render {side.file('block-1x')}", "squint", f"render {side.file('block-squint')}"]
            side.run()
        pictures = [(load(s.file("block")), load(s.file("block-1x")), load(s.file("block-squint"))) for s in self.sides]
        wide, high = pictures[0][0].size
        image = Image.new("RGB", (wide * len(pictures) + 8, high + high // 2 + 8), BACK)
        for i, (large, true, squint) in enumerate(pictures):
            image.paste(large, (i * (wide + 8), 0))
            image.paste(true, (i * (wide + 8), high + 8))
            image.paste(squint, (i * (wide + 8) + wide // 2, high + 8))
        image.save(os.path.join(self.out, "block.png"))
        reels = [[f.convert("RGB") for f in ImageSequence.Iterator(Image.open(s.file("block", ".gif")))] for s in self.sides]
        joined = []
        for frames in zip(*reels):
            both = Image.new("RGB", (wide * len(frames) + 8, high), BACK)
            for i, frame in enumerate(frames):
                both.paste(frame, (i * (wide + 8), 0))
            joined.append(both)
        joined[0].save(os.path.join(self.out, "block.gif"), save_all=True, append_images=joined[1:], duration=25, loop=0)
        print(os.path.join(self.out, "block.png"), image.size, "and block.gif")


def busiest(frames):
    """Where to start a strip so that it holds the fastest change: the shot, with what led to it. None for a still film."""
    steps = [0] + [films.change(a, b) for a, b in zip(frames, frames[1:])]
    at = max(range(len(steps)), key=steps.__getitem__)
    if steps[at] < STILL:
        return None
    return max(0, min(at - FIRE_FRAMES // 3, len(frames) - FIRE_FRAMES))


def main(tower, out, sheets="tiers,nodes,states,fire,block", old=None, level="5", at="13,3", only=None):
    os.makedirs(os.path.join(out, "raw"), exist_ok=True)
    cell = tuple(int(n) for n in at.split(","))
    new = Scenes(".", out, "new", int(level), cell, tower.upper())
    sides = ([Scenes(old, out, "old", int(level), cell, tower.upper())] if old else []) + [new]
    nodes, board = nodes_of(new)
    for side in sides:
        side.board = board
    made = Sheets(sides, out, nodes, only)
    calls = {"tiers": made.tiers, "nodes": made.nodes_alone, "states": made.states, "fire": made.fire, "block": made.block}
    for sheet in sheets.split(","):
        began = time.time()
        calls[sheet]()
        print(f"{sheet}: {time.time() - began:.0f} s")


if __name__ == "__main__":
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    main(*[a for a in sys.argv[1:] if "=" not in a], **dict(a.split("=", 1) for a in sys.argv[1:] if "=" in a))
