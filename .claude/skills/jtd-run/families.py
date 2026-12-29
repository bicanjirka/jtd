"""One sheet of every polished family at one scale, the benchmark (the Mortar's blasts) in its first row: a family is
judged against all that shipped, not against its neighbours alone (skill jtd-visual-polish).

families.py <out dir> [floor=<level index>] [only=<text>,<text>]

Writes families-1x.png and families-2x.png, and each row alone as rows/<row>-1x.png and -2x.png, which is what an agent
reads: the whole at 2x is for a person. One floor for all, the darkest level's unless floor= names one. only= renders the
rows whose title holds a text, and leaves the whole sheets as they are.

Run it from the root of a compiled worktree, after jtd-run's Build. Its last lines name what could not be filmed: a
cell stays away when a command of its scene was refused, most often a node or an enemy since renamed. A scene plays the
same every time; when a change moves its moment, change the ticks before it here.
"""
import os
import re
import subprocess
import sys
import time
from concurrent.futures import ThreadPoolExecutor

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "jtd-visual-polish"))
import films  # noqa: E402
import tower_sheets  # noqa: E402

ZOOMS = (1, 2)
WIDE, HIGH, GAP = 192, 144, 4
SHEET = 8 * (WIDE + GAP)
PROCESSES = 6
HIVE = 0  # The Amber Hive among the levels, as PreviewBoard's "levels" counts them.
# A round of its first act with a crowd well up the comb; its first three lines are the round before anyone is there.
SIEGE = ("jump 5", "wave", "tick 200", "script 12 walker 3 knight 2 golem 6 walker", "tick 1130")


class Cell:
    """One picture: {@code lines} bring the scene to its moment, each on a stage of its own."""

    def __init__(self, label, lines, crop=(32, 0), span=1, high=HIGH):
        self.label, self.lines = label, lines
        self.crop = f"crop {crop[0]} {crop[1]} {span * WIDE + (span - 1) * GAP} {high}"


def tower(kind, x, y, tier, nodes=()):
    return [f"place {kind} {x} {y}", f"tier {x} {y} {tier}"] + [f"upgrade {x} {y} {node}" for node in nodes]


def shot(label, kind, tier, nodes, ticks, foe="golem elite", many=1, at=4.5, warm=30, bars=False, cast=None, aim=None,
         extra=(), stage=(9, 5), stand=(2, 1), **cell):
    """A tower beside the lane at enemies that stand still, {@code ticks} after it warmed up, filled its bars or cast."""
    lines = [f"stage {stage[0]} {stage[1]}"] + tower(kind, *stand, tier, nodes)
    lines += [f"put {foe} at={at + 0.8 * i} side={0.5 * (i % 2)}" for i in range(many)]
    lines += ["selfcast off"] if cast or aim else []
    lines += [*extra, "credits 0", "unselect", f"tick {warm}"]
    lines += [f"ready {stand[0]} {stand[1]}"] if bars or cast or aim else []
    lines += [f"cast {kind} {cast}"] if cast else []
    lines += [f"tick {ticks}"]
    lines += [f"aim {kind.upper()} {aim}"] if aim else []
    return Cell(label, lines, **cell)


def standing(label, ticks, *lines, stage=(9, 5), **cell):
    return Cell(label, [f"stage {stage[0]} {stage[1]}", *lines, f"tick {ticks}"], **cell)


def level_spell(label, spell, ticks, *lines, at="4.5 2.5"):
    """A level's own spell cast at board cells {@code at}, or only aimed there when {@code ticks} is None."""
    moment = [f"aim level.{spell} {at}"] + ([] if ticks is None else ["cast", f"tick {ticks}"])
    return Cell(label, ["stage 9 5", "selfcast off", *lines, "tick 10", *moment])


def hive_spell(label, spell, at, ticks, crop, span=1, out=("jump 13", "wave", "tick 860")):
    """One of the hive's spells on its own ground, which they need: cast at board cells {@code at} with a round {@code out}."""
    return Cell(label, [f"level {HIVE}", "selfcast off", "lives 1000", *out, f"aim level.{spell} {at}", "cast", f"tick {ticks}"],
                crop=crop, span=span)


def body(label, kind, picks):
    """Its five tiers in a row, and its picks, each at its tier, in a row under them."""
    lines = ["stage 8 9"]
    for tier in range(5):
        lines += tower(kind, 1 + tier, 1, tier)
    for i, (tier, nodes) in enumerate(picks):
        lines += tower(kind, 1 + i, 3, tier, nodes)
    return Cell(label, lines + ["tick 60", "credits 0", "unselect", "tick 2"], crop=(16, 0))


def boss(label, name, ticks, hurt=(), last=None):
    lines = ["stage 11 9", f"put {name} boss at=5", "tick 30"]
    for share in hurt:
        lines += [f"hurt {share}", "tick 6"]
    lines += [last] if last else []
    # The dark sweeps in only over a board already painted without it.
    return Cell(label, [lines[0], lines[1], "crop 80 72 192 144", "render {scratch}", *lines[2:], f"tick {ticks}"], crop=(80, 72))


def in_file(*effects, foe="golem elite"):
    """A file of enemies standing still, each under one of {@code effects}."""
    return [f"put {foe} at={1.2 + 1.15 * i}" for i in range(len(effects))] + [f"effect {e} on={i}" for i, e in enumerate(effects)]


def zones(*kinds):
    return [f"zone {kind} {1 + 2 * i} 1 0.9 400" for i, kind in enumerate(kinds)]


ROWS = [
    ("Benchmark: the Mortar's blasts", [
        shot("normal", "mortar", 1, [], 62),
        shot("heavy", "mortar", 2, ["Heavy Rack"], 140),
        shot("napalm", "mortar", 1, ["Napalm"], 109, warm=330),
        shot("tar", "mortar", 1, ["Tar Shell"], 110, warm=330),
        shot("cryo", "mortar", 1, ["Cryo"], 110, warm=330),
        shot("shrapnel", "mortar", 2, ["Shrapnel", "Heavy Rack"], 140),
        shot("concussion", "mortar", 2, ["Concussion", "Heavy Rack"], 140),
        shot("flare", "mortar", 4, ["Fire for Effect"], 210, warm=330),
        shot("nuke", "mortar", 4, ["Fusion", "Air Strike"], 40, stage=(15, 11), stand=(2, 2), at=7, cast="5 5 10 5", span=2, high=256,
             crop=(32, 48)),
    ]),
    ("The Mortar's shells, the aftershock and the Air Strike", [
        shot("shell in flight", "mortar", 1, [], 50),
        shot("aftershock: the rift", "mortar", 2, ["Aftershock"], 80),
        shot("aftershock: the burst", "mortar", 2, ["Aftershock"], 12),
        shot("Air Strike: the plane", "mortar", 4, ["Napalm", "Heavy Rack", "Air Strike"], 9, many=3, at=3.5, warm=20, cast="3 2 7 2"),
        shot("Air Strike: it lands", "mortar", 4, ["Napalm", "Heavy Rack", "Air Strike"], 19, many=3, at=3.5, warm=20, cast="3 2 7 2"),
    ]),
    ("The Sniper", [
        shot("plain", "sniper", 0, [], 27),
        shot("Silver Round", "sniper", 2, ["Fourth Shot", "Silver Round"], 122),
        shot("Hollow Point", "sniper", 2, ["Fourth Shot", "Hollow Point"], 122),
        shot("Heavy Rounds", "sniper", 3, ["Heavy Rounds"], 21),
        shot("Long Shot", "sniper", 4, ["Long Shot"], 44, bars=True, many=3, at=3),
        shot("Executioner on its prey", "sniper", 4, ["Killing Spree", "Executioner"], 21, extra=["hurt 9"]),
        shot("a dodge", "sniper", 0, [], 77, foe="courier champion"),
    ]),
    ("The Burst, the Stormcaller and the Hexer", [
        shot("Burst: stone", "burst", 0, [], 60, many=2, at=3.2),
        shot("Burst: hit", "burst", 0, [], 64, many=2, at=3.2),
        shot("Arc", "burst", 2, ["Stormcaller", "Arc", "Chain Lightning"], 19, many=3, at=3.2),
        shot("Shockwave", "burst", 3, ["Stormcaller", "Shockwave"], 4, many=3, at=3.5, bars=True),
        shot("Thunderstrike", "burst", 3, ["Stormcaller", "Thunderstrike"], 10, many=2, at=3.2, bars=True),
        shot("Storm Cloud", "burst", 4, ["Stormcaller", "Storm Cloud"], 51, many=3, at=3.2, bars=True),
        shot("Hexer: hit", "burst", 1, ["Hexer"], 22, many=2, at=3.2),
        shot("Doom's bite", "burst", 1, ["Hexer", "Hex of Doom"], 118, many=2, at=3.2, bars=True),
        shot("Blight Cloud", "burst", 2, ["Hexer", "Hex of Blight", "Blight Cloud"], 22, many=2, at=3.2),
        shot("Backlash", "burst", 3, ["Hexer", "Hex of Backlash"], 4, many=2, at=3.2, bars=True),
        shot("Effigy", "burst", 4, ["Hexer", "Effigy"], 14, many=2, at=3.2, bars=True),
    ]),
    ("The Scorcher: its fires, its captives and what they do", [
        shot("oil", "scorcher", 1, [], 8, at=3),
        shot("Blue Flame", "scorcher", 4, ["Core", "Blue Flame"], 27, at=3),
        shot("Daemon's Blood", "scorcher", 2, ["Daemon's Blood"], 44, at=3),
        shot("Dragon's Breath", "scorcher", 2, ["Dragon's Breath"], 37, at=3),
        shot("Yeti's Breath", "scorcher", 2, ["Yeti's Breath"], 47, at=3),
        shot("two fires merged", "scorcher", 2, ["Daemon's Blood"], 40, at=3.5, extra=tower("scorcher", 3, 3, 2, ["Yeti's Breath"])),
        shot("the Daemon loose", "scorcher", 4, ["Daemon's Blood", "Unchained"], 40, many=2, at=3, bars=True),
        shot("the Dragon loose", "scorcher", 4, ["Dragon's Breath", "Unchained"], 12, many=2, at=3, bars=True),
        shot("the Yeti loose", "scorcher", 4, ["Yeti's Breath", "Unchained"], 62, many=2, at=3, bars=True),
        shot("Scorched Earth", "scorcher", 4, ["Dragon's Breath", "Terror", "Scorched Earth"], 192, many=2, at=3),
        shot("its flight", "scorcher", 4, ["Dragon's Breath", "Terror", "Scorched Earth", "Unchained"], 40, many=2, at=3, bars=True),
        shot("Possession", "scorcher", 4, ["Daemon's Blood", "Torment", "Possession"], 82, foe="walker", many=4, at=2.6, warm=0),
        shot("Shatter", "scorcher", 4, ["Yeti's Breath", "Cold Snap", "Shatter"], 76, foe="walker", many=4, at=2.6, warm=0),
    ]),
    ("The Aerie: missiles, ice and the Ice Shockwave", [
        shot("frost missile", "aerie", 1, [], 10, warm=0),
        shot("Ruby", "aerie", 2, ["Ruby"], 18, warm=0),
        shot("Shade", "aerie", 2, ["Shade"], 20, warm=0),
        shot("Release", "aerie", 2, ["Release"], 18, many=3, warm=0),
        shot("Ice Wake", "aerie", 3, ["Ruby", "Ice Wake"], 60, many=2),
        shot("Moonstone", "aerie", 4, ["Ruby", "Moonstone"], 34, many=2, warm=0),
        shot("Ice Shockwave", "aerie", 4, ["Ruby", "Bloodstone"], 22, many=3, at=3, cast="2 1"),
        standing("the three ices", 20, *in_file("freeze ice=frost", "freeze ice=ruby", "freeze ice=shade")),
        standing("ice breaking", 11, *in_file("freeze 10 ice=frost", "freeze 10 ice=ruby", "freeze 10 ice=shade", foe="walker elite")),
    ]),
    ("The Beacon and the Obelisk, and their spells", [
        shot("Beacon's light", "beacon", 1, [], 40, many=2, at=3.2),
        shot("Spotlight", "beacon", 1, ["Spotlight"], 60, many=2, at=3.2, extra=("click 0",)),
        shot("Watchman", "beacon", 4, ["Watchman"], 60, many=2, at=3.2, extra=tower("sniper", 4, 1, 1)),
        shot("Lightfall", "beacon", 4, ["Lightfall"], 40, many=3, at=5, cast="5 2"),
        shot("Rune of Stillness", "obelisk", 2, ["Rune of Stillness"], 40, at=3.2),
        shot("Knell", "obelisk", 4, ["Rune of Stillness", "Sundial", "Knell"], 74, many=2, at=2.4),
        shot("Menhir", "obelisk", 4, ["Menhir"], 40, many=2, at=5, cast="5 2"),
    ]),
    ("The signs on enemies, and the crowd", [
        standing("burn, poison, heal, chill, daze", 12, *in_file("burn", "poison", "heal", "chill", "dazed")),
        standing("five marks: vulnerable to doom", 12, *in_file("vulnerable", "sundered", "exposed", "priority", "doom")),
        standing("shield, hexes, sprint, hidden", 12, *in_file("shield", "blight", "backlash", "sprinting", "invisible")),
        Cell("a crowd: bars, belts, badges", [
            "stage 14 5", "script 5 soldier armored walker elite regenerating knight 6 swarm 4 mite champion fast skirmisher "
            "5 veteran walker",
            "tick 240", "effect burn on=2", "effect chill on=4", "tick 6"], crop=(0, 8), span=2),
    ]),
    ("The grounds: towers' and enemies'", [
        standing("burning, tar, frost", 20, *zones("burning_ground", "tar", "frost_ground"), crop=(16, 0)),
        standing("fallout, healing, hardening", 20, *zones("fallout", "healing_ground", "hardening_ground"), crop=(16, 0)),
        standing("rain, haste, ward mine", 20, *zones("rain", "haste_ground", "ward_mine"), crop=(16, 0)),
        standing("parcel, blinding, jamming", 20, *zones("parcel", "blinding_field", "jamming_field"), crop=(16, 0)),
    ]),
    ("What enemies do", [
        standing("the nurse heals", 82, "put wardenNurse elite at=4", "hurt 60"),
        standing("the raincloud's rain", 74, "put raincloud elite at=4", "hurt 60"),
        standing("the Timekeeper casts", 66, "put timekeeper elite at=4", "put walker at=3", "put knight at=5", "hurt 60"),
        standing("the Herald's reach", 10, "put herald elite at=4", "hurt 60"),
        standing("the Knight raises a shield", 74, "put knight elite at=4", "hurt 60"),
        standing("hidden", 28, "put ghost champion at=4"),
        standing("sprinting", 12, "put runner elite at=1 speed=1", "put runner at=2.2 speed=1", "effect sprinting"),
    ]),
    ("Four bosses' bodies, and each boss's light", [
        boss("Talos", "talos", 30),
        boss("the Thunder", "thunder", 30),
        boss("the Lightning", "lightning", 30),
        boss("the Minotaur", "minotaur", 30),
        boss("the Warden", "warden", 30),
        boss("the Landslide", "golem", 30, (70,)),
        boss("the Caldera", "magma", 30, (40,)),
        boss("the Haunting", "ghost", 30, (60,)),
        boss("the Vigil", "templar", 30, (60, 30)),
        boss("the Long Winter", "yeti", 30, (60, 30)),
        boss("the Blackout", "relay", 30),
        boss("the Citadel", "juggernaut", 30, (70, 40)),
        boss("the Grandmaster", "knight", 30),
        boss("the Pilgrimage", "walker", 30),
        boss("the Monolith", "monolith", 30, (60, 30)),
        boss("the Keeper of Hours", "keeperOfHours", 30, (60, 30)),
        boss("the Untouchable", "skirmisher", 30, (60, 30)),
        boss("Regrowth", "salamander", 30, (60, 30)),
        boss("the Last Lap", "runner", 30, (60, 30)),
        boss("the Immaculate", "mender", 30, (60, 30)),
        boss("the Iron Colossus", "ironColossus", 30),
        boss("a fall: the Long Winter", "yeti", 42, last="kill"),
        boss("a fall: Talos", "talos", 10, last="kill"),
        boss("a fall: the Warden", "warden", 34, last="kill"),
    ]),
    ("The player's spells in hand, and the Rift's", [
        shot("aim: Air Strike", "mortar", 4, ["Air Strike"], 2, many=3, at=3.5, aim="3 2.5 6.5 2.5"),
        shot("aim: Long Shot", "sniper", 4, ["Long Shot"], 2, many=3, at=4.5, aim="6 2.5"),
        shot("aim: Dragon's Flight", "scorcher", 4, ["Dragon's Breath", "Unchained"], 2, many=3, at=3.5, aim="6 4"),
        shot("aim: Effigy", "burst", 4, ["Hexer", "Effigy"], 2, many=3, at=4.5, aim="5 2.5"),
        shot("aim: Lightfall", "beacon", 4, ["Lightfall"], 2, many=3, at=5, aim="5 2.5"),
        shot("aim: Menhir", "obelisk", 4, ["Menhir"], 2, many=2, at=5, aim="5 2.5"),
        level_spell("aim: Breach", "breach", None, "put golem elite at=4", "put walker at=5"),
        level_spell("Morale on an enemy", "morale", 30, "put golem elite at=4", at="4.5 2.5"),
        level_spell("Morale on a tower", "morale", 30, *tower("sniper", 4, 1, 1), "put golem elite at=6", at="4.5 1.5"),
        level_spell("Breach: the floor opens", "breach", 6, "put golem elite at=4", "put walker at=5"),
        level_spell("Breach: the crust grows", "breach", 34, "put golem elite at=4", "put walker at=5"),
        level_spell("Breach: they climb back", "breach", 46, "put golem elite at=4", "put walker at=5"),
    ]),
    ("The Amber Hive's own spells", [
        hive_spell("Amber lies", "amber", "3.6 2.6", 12, (80, 40), out=SIEGE[:3]),
        hive_spell("Amber, nearly gone", "amber", "3.6 2.6", 88, (80, 40), out=SIEGE[:3]),
        hive_spell("Honey Wall", "honey", "3 3", 15, (0, 90), span=2, out=SIEGE),
        hive_spell("Archers shoot", "archers", "15.5 5.5", 40, (400, 60)),
        hive_spell("Pond Splash: the crown", "splash", "3 3", 5, (240, 150), span=2),
        hive_spell("Pond Splash: who is wet", "splash", "3 3", 60, (400, 60)),
    ]),
    ("The towers: tiers 0 to IV, their picks under them", [
        body("Sniper", "sniper", [(3, ["Heavy Rounds"]), (3, ["Killing Spree"]), (4, ["Headhunter"]), (4, ["Long Shot"])]),
        body("Burst, Stormcaller, Hexer", "burst", [(1, ["Stormcaller", "Arc"]), (3, ["Stormcaller", "Thunderstrike"]),
                                                    (4, ["Stormcaller", "Storm Cloud"]), (1, ["Hexer", "Hex of Doom"]),
                                                    (4, ["Hexer", "Effigy"])]),
        body("Mortar", "mortar", [(1, ["Napalm"]), (2, ["Heavy Rack"]), (3, ["Barrage"]), (4, ["Fusion"]), (4, ["Air Strike"])]),
        body("Scorcher", "scorcher", [(2, ["Daemon's Blood"]), (2, ["Dragon's Breath"]), (2, ["Yeti's Breath"]), (4, ["Blue Flame"]),
                                      (4, ["Daemon's Blood", "Unchained"])]),
        body("Aerie", "aerie", [(2, ["Ruby"]), (2, ["Shade"]), (4, ["Ruby", "Moonstone"]), (4, ["Ruby", "Bloodstone"])]),
        body("Obelisk", "obelisk", [(1, ["Sundial"]), (2, ["Rune of Stillness"]), (2, ["Rune of Ages"]), (2, ["Rune of Shadow"]),
                                    (4, ["Menhir"])]),
        body("Beacon", "beacon", [(1, ["Spotlight"]), (3, ["Sanctuary"]), (4, ["Watchman"]), (4, ["Lightfall"])]),
    ]),
]
ENEMIES = "The enemies, each as Grunt and Champion"


def java(name, *args, lines=()):
    return subprocess.run(["java", "-Djava.awt.headless=true", "-cp", tower_sheets.classpath(), name, *args],
                          input="\n".join([*lines, "quit", ""]), text=True, capture_output=True, encoding="utf-8")


def darkest():
    """The level whose floor is the darkest."""
    levels = re.findall(r"(\d+): .*, floor #(..)(..)(..)", java("PreviewBoard", lines=["levels"]).stdout)
    return min(levels, key=lambda level: 0.2126 * int(level[1], 16) + 0.7152 * int(level[2], 16) + 0.0722 * int(level[3], 16))[0]


class Filming:

    def __init__(self, out, floor):
        self.raw, self.floor, self.missing = os.path.join(out, "raw").replace("\\", "/"), floor, []
        os.makedirs(self.raw, exist_ok=True)

    def file(self, row, n, zoom):
        return f"{self.raw}/{slug(ROWS[row][0])}-{n:02d}-{zoom}x.png"

    def film(self, cells):
        """Films {@code cells} of (row, place in it), one after another in one game."""
        lines = []
        for row, n in cells:
            cell = ROWS[row][1][n]
            for zoom in ZOOMS:
                if os.path.exists(self.file(row, n, zoom)):
                    os.remove(self.file(row, n, zoom))
            scratch = f"{self.raw}/scratch-{row}-{n}.png"
            lines += [f"say {row} {n}", "crop off", "follow off", "aim off", "selfcast on"]
            lines += [line.replace("{scratch}", scratch) + (f" floor={self.floor}" if line.startswith("stage") else "")
                      for line in cell.lines]
            lines.append(cell.crop)
            for zoom in ZOOMS:
                lines += [f"zoom {zoom}", f"render {self.file(row, n, zoom)}"]
            lines.append("zoom 1")
        done = java("PreviewBoard", lines=lines)
        refused, scene = {}, None
        for line in done.stdout.splitlines():
            if line.startswith("SAID "):
                scene = tuple(int(word) for word in line.split()[1:])
            elif line.startswith(("ERROR", "FAILED")):
                refused.setdefault(scene, line)
        for row, n in cells:
            if (row, n) in refused:
                self.missing.append((row, n, refused[row, n]))
            elif not os.path.exists(self.file(row, n, ZOOMS[-1])):
                self.missing.append((row, n, done.stderr.strip()[-300:] or "no picture"))

    def enemies(self):
        """The line-up for the whole sheets, and for each zoom one as wide as a row's own file."""
        for zoom in ZOOMS:
            os.makedirs(self.line_ups(zoom), exist_ok=True)
            done = java("EnemyRosterSheets", self.line_ups(zoom), "all", f"floor={self.floor}", f"line-up={SHEET // zoom}")
            if done.returncode:
                print(f"NOT FILMED: {ENEMIES}: {done.stderr.strip()[-300:]}")
                return False
        return True

    def line_ups(self, zoom):
        """The folder of the line-up whose picture at {@code zoom} is a row's file wide; the whole sheets take the first."""
        return self.raw if zoom == 1 else f"{self.raw}/line-up-{zoom}"


def slug(title):
    return re.sub(r"[^a-z0-9]+", "-", title.split(":")[0].lower()).strip("-")


def main(out, floor=None, only=None):
    began = time.time()
    if not os.path.exists("target/runtime-classpath.txt"):
        sys.exit("no target/runtime-classpath.txt here: run it from the root of a compiled worktree (jtd-run, Build)")
    texts = only.lower().split(",") if only else [""]
    chosen = [r for r, (title, _) in enumerate(ROWS) if any(text in title.lower() for text in texts)]
    with_enemies = any(text in ENEMIES.lower() for text in texts)
    floor = floor or darkest()
    filming = Filming(out, floor)
    os.makedirs(os.path.join(out, "rows"), exist_ok=True)
    cells = [(r, n) for r in chosen for n in range(len(ROWS[r][1]))]
    with ThreadPoolExecutor(PROCESSES + 1) as pool:
        line_up = pool.submit(filming.enemies) if with_enemies else None
        list(pool.map(filming.film, [part for part in (cells[i::PROCESSES] for i in range(PROCESSES)) if part]))
        with_enemies = with_enemies and line_up.result()
    lost = {(row, n) for row, n, _ in filming.missing}
    for zoom in ZOOMS:
        laid = [(ROWS[r][0], [(ROWS[r][1][n].label, filming.file(r, n, zoom)) for n in range(len(ROWS[r][1])) if (r, n) not in lost])
                for r in chosen]
        laid = [(title, row) for title, row in laid if row]
        for title, row in laid:
            films.rows(os.path.join(out, "rows", f"{slug(title)}-{zoom}x.png"), [(title, row)], SHEET, zoom)
        if with_enemies:
            films.rows(os.path.join(out, "rows", f"{slug(ENEMIES)}-{zoom}x.png"),
                       [(ENEMIES, [("", f"{filming.line_ups(zoom)}/line-up-{zoom}x.png")])], SHEET, zoom)
            laid.append((ENEMIES, [("", f"{filming.raw}/line-up-{zoom}x.png")]))
        if not only:
            films.rows(whole := os.path.join(out, f"families-{zoom}x.png"), laid, SHEET * zoom, zoom)
            print(whole)
    print(f"floor of level {floor}, {time.time() - began:.0f} s")
    for row, n, why in sorted(filming.missing):
        print(f"NOT FILMED: {ROWS[row][0]}, {ROWS[row][1][n].label}: {why}")


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    main(*[a for a in sys.argv[1:] if "=" not in a], **dict(a.split("=", 1) for a in sys.argv[1:] if "=" in a))
