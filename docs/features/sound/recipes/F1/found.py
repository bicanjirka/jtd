"""Cuts, loops and levels the found recordings: audition/.venv/Scripts/python -I recipes/F1/found.py [start of an id]... [--again]

The sources lie in audition/found/ (found.md has their pages, licences and doubts); the firework shots are files of the zip
on their page, unpacked into opengameart/25-cc0-bang-sfx/. Writes audition/set1/F1/r1/, manifest.json and ledger
lines. A file that exists is never replaced by a different one, unless --again is given.
"""
import argparse
import subprocess
import sys
from pathlib import Path

import numpy as np

sys.dont_write_bytecode = True
SOUND = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(SOUND / "recipes"))
import kernel  # noqa: E402
import render  # noqa: E402
import sounds  # noqa: E402
from E2.towers import MORTAR_BLAST  # noqa: E402

FOUND = SOUND / "audition" / "found"
PACKAGE = SOUND / "audition" / "set1" / "F1"
ROUND = 1

# file, page, licence as stated there, author
VANCOUVER = ("archive-aporee/Vancouver_Thunder_2013-09-05.mp3", "https://archive.org/details/Vancouver_Thunder_September-5-2013",
             "CC0 1.0 Universal", "Lee Rosevere")
PARK = "https://www.nps.gov/romo/learn/photosmultimedia/sounds-ambient-soundscapes.htm"
PARK_LICENCE = "Public domain (National Park Service; credit asked for where appropriate)"
HOLLOWELL = ("nps/romo-Thunderstorm-HollowellPark.mp3", f"{PARK} (romo-Thunderstorm-HollowellPark.mp3)", PARK_LICENCE,
             "J. Job, National Park Service")
GEM_LAKE = ("nps/romo-Wind-GemLake.mp3", f"{PARK} (romo-Wind-GemLake.mp3)", PARK_LICENCE, "J. Job, National Park Service")
PATIO = ("archive-aporee/Portland_rain_stone_patio.flac", "https://archive.org/details/aporee_71321_83209",
         "Public Domain Mark 1.0, weaker than CC0", "jmfosterpdx")
PURSUIT = ("opengameart/determined_pursuit_loop.wav",
           "https://opengameart.org/content/determined-pursuit-epic-orchestra-loop", "CC0", "Emma_MA")
# A record whose sources are not all CC0 is for the comparison only.
UNSHIPPED = "LICENCE is not CC0: replace it, or credit it if the owner allows credits, before anything ships"


def firework(name):
    return (f"opengameart/25-cc0-bang-sfx/{name}.ogg", "https://opengameart.org/content/25-cc0-bang-firework-sfx",
            "CC0", "rubberduck")


def cut(source, start, end, fade_in, fade_out):
    """Seconds of the source from its start; the fades lie inside the cut and are seconds of the result."""
    return dict(source=source, start=start, end=end, fade_in=fade_in, fade_out=fade_out)


# `above` and `below` are cutoffs in Hz, 12 and 24 dB an octave; `middle`: what lies under it is one signal for both sides, 24 dB
# an octave, and `side` is the gain in dB of what differs between them; `tone`: gain in dB at the centre of each octave;
# `speed`: the tape run slower, so lower and longer. `debris` lays that layer of the coded sound under each cut, as loud
# against the cut as it is against the coded sound's other layers. A loop is `loop` seconds long and uses `cross` seconds more
# of its source, which fade out over its first ones. `dips` take narrow bands down where they stand out: (from, to) in seconds
# of the source, Hz, dB, and the centre over the width. `notes` go into the record's flags.
CUES = [
    dict(id="boss.thunder.clap", heard="r", kind="one-shot", level=("peak", -3), channels=1, above=25,
         cuts=[cut(VANCOUVER, 29.79, 35.79, 0.005, 2.0)],
         listen_for="The front of the clap and its weight against the other version, on speakers too; whether the roll ends or is "
                    "cut off; and whether anything but thunder is in it, such as rain or a street."),
    dict(id="amb.thunder.far", heard="r", kind="one-shot", level=("peak", -14), channels=2, above=25, below=450, middle=200,
         cuts=[cut(HOLLOWELL, 1376.5, 1391.5, 0.5, 2.0), cut(HOLLOWELL, 429.0, 445.0, 0.5, 2.0),
               cut(HOLLOWELL, 1050.3, 1064.5, 0.5, 2.0)],
         notes=["ONE RECORDING: takes 1, 2 and 3 are all from romo-Thunderstorm-HollowellPark.mp3, at 1376.5, 429 and 1050.3 s",
                "THREE TAKES of the four asked for: the fourth was ended by its fade, and no stretch of the two park recordings falls "
                "30 dB before its cut",
                "QUIET: at the thunder's peak level the takes come to -36.9, -33.9 and -30.4 LUFS integrated, and a pair matched in "
                "loudness plays near -37: no fault, turn the volume up"],
         listen_for="Whether each is far away and rolls off by itself, against the other version; what is left of it on the laptop. "
                    "Birds stood above the thunder in the recording and are filtered away: whether any is left."),
    dict(id="amb.rain", heard="always", kind="loop", level="ambience", channels=2, above=25, middle=200, loop=20.0, cross=4.0,
         tone={63: 2, 125: -1, 250: -3, 500: -3, 1000: -4.5, 2000: 0, 4000: 2, 8000: -2, 16000: -12},
         cuts=[cut(PATIO, 17.0, None, 0, 0)],
         listen_for="Rain on stone against the other version: how near the drips from the trees are, whether one of them marks each "
                    "round, and the join."),
    dict(id="amb.wind", heard="always", kind="loop", level="ambience", channels=2, above=150, middle=200, side=-5, loop=30.0,
         cross=4.0, cuts=[cut(GEM_LAKE, 216.0, None, 0, 0)],
         dips=[((0, 300), 650, -1.5, 5), ((0, 300), 1473, -1, 5), ((219.5, 226), 198, -9, 7), ((232.5, 236.5), 202, -2, 7),
               ((243.5, 247), 287, -2, 5)],
         listen_for="How the gusts come and go against the other version: here they are the recording's own. Whether it is wind over "
                    "bare rock or in trees, any bird or water in it, whether a faint tone is left in it, whether one "
                    "gust marks each round, and the join."),
    dict(id="tw.mortar.blast", heard="f", kind="one-shot", level=("L200", -20), channels=1, above=25, speed=0.5,
         tone={63: 6, 125: 3, 250: 0}, debris=MORTAR_BLAST,
         # The shots of the set with one report each: the others hold a second one or are too spiky for the level.
         cuts=[cut(firework(name), start, start + 0.6 * 0.5, 0.002, 0.5) for name, start in
               (("cannon_02", 0.004), ("bang_07", 0.025), ("bang_06", 0.011), ("fw_06", 0.009))],
         listen_for="The weight of the blast against the other version, on speakers too. A firework's report, slowed to about half "
                    "its speed, with the coded version's falling stones under it: whether the two are one event, and whether "
                    "anything says firework."),
    dict(id="mus.ref.boss", heard="reference", kind="loop", level=("I", -18), channels=2, above=None, loop=None,
         cuts=[cut(PURSUIT, 0.0, None, 0, 0)], category="reference",
         listen_for="A finished piece by a person, beside the boss music being written: not a rival and not for the game. How "
                    "large and how finished each is."),
]
# The reason for a flag left standing, by the start of the flag.
STANDING = {
    ("amb.thunder.far", "LATE"): "a roll that swells out of silence has no moment to be late for",
    ("amb.thunder.far", "LONG"): "its brief asks for 14 to 20 s",
    ("amb.thunder.far", "FAINT"): "thunder is levelled by its peak, not by loudness",
    ("amb.thunder.far", "SOFTER"): "levelled by its peak, and one crest of it stands higher over the roll",
    ("amb.wind", "PULSE"): "the gusts' own: cut a second or two shorter or longer, the loop shows another rate, 0.27 to 0.36 Hz",
    ("amb.rain", "SHORT"): "the sketch length of the coded one; the source is long enough for the final bed",
    ("mus.ref.boss", "CLIPPED"): "flat tops of the author's own file, kept as published",
}


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("wanted", nargs="*", default=[""])
    options.add_argument("--again", action="store_true")
    options = options.parse_args()
    (PACKAGE / f"r{ROUND}").mkdir(parents=True, exist_ok=True)
    for cue in CUES:
        if any(cue["id"].startswith(word) for word in options.wanted):
            make(cue, options.again)


def make(cue, again):
    looped = cue["kind"] == "loop"
    measure, target = kernel.LEVELS[cue["level"]] if isinstance(cue["level"], str) else cue["level"]
    takes, over = [], 0.0
    for piece in cue["cuts"]:
        x = looped_cut(cue, piece) if looped else faded_cut(cue, piece)
        x = with_debris(x, cue["debris"], len(takes)) if "debris" in cue else x
        x = x * kernel.amplitude(target - kernel.level_of(x, measure, looped))
        over = max(over, 20 * np.log10(sounds.true_peak(x, looped)) - kernel.CEILING)
        takes.append(x)
    names = []
    for number, x in enumerate(takes, 1):
        ending = f".{number}.wav" if len(takes) > 1 else ".wav"
        names.append(PACKAGE / f"r{ROUND}" / (cue["id"] + ending))
        render.save(names[-1], x * kernel.amplitude(-over), not again)

    kind = "music" if cue["id"].startswith("mus.") else "ambience" if looped else "rare"
    measured = [sounds.measure(str(name), kind, kernel.RATE) for name in names]
    sounds.flag_siblings(measured)
    levels = [kernel.level_of(m["x"], measure, looped) for m in measured]
    for m in measured:
        print(sounds.line(m))
    print(f"    {cue['id']}: {measure} {min(levels):.2f} to {max(levels):.2f}, target {target:g}")
    flags = [f"{m['name']}: {explained(flag, cue)}" for m in measured for flag in m["flags"]]
    if over > 0.05:
        flags.append(explained(f"HELD {over:.1f} dB under its target by the true-peak ceiling", cue))
    flags += cue.get("notes", [])
    sources = [piece["source"] for piece in cue["cuts"]]
    if not all(source[2].startswith("CC0") for source in sources):
        flags.append(UNSHIPPED)
    if "debris" in cue:
        sources = [(source[0], f"{source[1]} (slowed); its debris is coded: recipes/E2/towers.py",
                    f"{source[2]}; the debris Apache-2.0", f"{source[3]}; the debris jTD") for source in sources]
    joined = lambda field: "; ".join(dict.fromkeys(source[field] for source in sources))
    render.record(PACKAGE, {
        "id": cue["id"], "package": "F1", "round": ROUND,
        "category": cue.get("category") or render.CATEGORIES[cue["id"].split(".")[0]], "heard": cue["heard"],
        "kind": cue["kind"], "way": "found", "files": [name.relative_to(PACKAGE).as_posix() for name in names],
        "seconds": round(max(m["seconds"] for m in measured), 3), "level": round(sum(levels) / len(levels), 1),
        "measure": measure, "true_peak": round(max(m["true_peak"] for m in measured), 1),
        "source": joined(1), "licence": joined(2), "author": joined(3), "listen_for": cue["listen_for"], "flags": flags})
    for name, source in zip(names, sources):
        enter(name, source)


def decoded(source, channels, start, seconds, speed=1.0):
    """A stretch of the file at the kernel's rate; two channels fold to one at half their sum."""
    path = FOUND / source[0]
    info = sounds.soundfile.info(str(path))
    # After the slowing, so counted in the result's seconds.
    stretch = ["-ss", str(start / speed), "-t", str(seconds / speed)] if seconds else []
    slowed = ["-af", f"asetrate={round(info.samplerate * speed)}"] if speed != 1 else []
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), *slowed, *stretch, "-ar", str(kernel.RATE), "-f", "f32le", "-"],
                         capture_output=True, check=True).stdout
    x = np.frombuffer(raw, np.float32).reshape(-1, info.channels).astype(float)
    return x.mean(axis=1, keepdims=True) if channels == 1 else np.repeat(x, 2, axis=1) if info.channels == 1 else x


def stretch(cue, piece, seconds=None):
    """From the piece's start, filtered; the filters settle on the second before it."""
    lead, speed = min(1.0, piece["start"]), cue.get("speed", 1.0)
    x = decoded(piece["source"], cue["channels"], piece["start"] - lead, seconds and seconds + lead, speed)
    x = kernel.filtered(x, "above", cue["above"], 0.7, False) if cue["above"] else x
    x = steep(x, "below", cue["below"]) if "below" in cue else x
    for span, hz, gain, q in cue.get("dips", ()):
        now = piece["start"] - lead + np.arange(len(x)) / kernel.RATE
        way = np.sin(np.pi / 2 * np.clip(np.minimum(now - span[0], span[1] - now) / 0.5, 0, 1)) ** 2
        x = x - (1 - kernel.amplitude(gain)) * way[:, None] * kernel.filtered(x, "around", hz, q, False)
    if "middle" in cue:
        side = steep((x[:, :1] - x[:, 1:]) / 2, "above", cue["middle"]) * kernel.amplitude(cue.get("side", 0))
        x = x.mean(axis=1, keepdims=True) + side * [1, -1]
    return x[round(lead / speed * kernel.RATE):].copy()


def steep(x, kind, cutoff):
    return kernel.filtered(kernel.filtered(x, kind, cutoff, 0.7, False), kind, cutoff, 0.7, False)


def toned(x, gains, wrap):
    """The gains run straight between the octaves, on a scale of octaves; the phase stays."""
    n = len(x) if wrap else len(x) + kernel.RATE
    octaves = np.log2(np.maximum(np.fft.rfftfreq(n, 1 / kernel.RATE), 1))
    response = kernel.amplitude(np.interp(octaves, np.log2(list(gains)), list(gains.values())))
    return np.fft.irfft(np.fft.rfft(x, n, axis=0) * response[:, None], n, axis=0)[:len(x)]


def with_debris(x, coded, variant):
    x = np.pad(x, ((0, round(coded["seconds"] * kernel.RATE) - len(x)), (0, 0)))
    # The drive brings whatever it gets to one peak, so the two would lose their levels against each other.
    layers, undriven = coded["steps"][0], dict(coded, drive=0)
    debris, rest = (kernel.mixed(undriven, [part for part in layers if (part["name"] == "debris") == chosen], variant, len(x), False)
                    for chosen in (True, False))
    return kernel.closed(x * kernel.loudest(rest) / kernel.loudest(x) + debris, 0.05)


def faded_cut(cue, piece):
    x = stretch(cue, piece, piece["end"] - piece["start"])
    x = toned(x, cue["tone"], False) if "tone" in cue else x
    for seconds, side in ((piece["fade_in"], x), (piece["fade_out"], x[::-1])):
        size = round(seconds * kernel.RATE)
        side[:size] *= (np.sin(np.pi / 2 * np.arange(size) / size) ** 2)[:, None]
    return kernel.closed(x, 0.02)


def looped_cut(cue, piece):
    """The loop's last sample is followed by the one that followed it in the recording: the join lies inside the crossfade."""
    if not cue["loop"]:
        return stretch(cue, piece)
    size, cross = round(cue["loop"] * kernel.RATE), round(cue["cross"] * kernel.RATE)
    whole = stretch(cue, piece, cue["loop"] + cue["cross"] + 0.1)[:size + cross]
    way = (np.pi / 2 * np.arange(cross) / cross)[:, None]
    out = whole[:size].copy()
    out[:cross] = out[:cross] * np.sin(way) + whole[size:] * np.cos(way)
    return toned(out, cue["tone"], True) if "tone" in cue else out


def explained(flag, cue):
    reason = next((why for (id, word), why in STANDING.items() if id == cue["id"] and flag.startswith(word)), None)
    if not reason:
        print(f"    !! NO REASON GIVEN in STANDING for: {flag}")
    return f"{flag}: {reason or 'no reason given'}"


def enter(name, source):
    ledger = SOUND / "ledger.md"
    line = f"| `{name.relative_to(SOUND / 'audition').as_posix()}` | {source[1]} | {source[2]} | {source[3]} |\n"
    text = ledger.read_text(encoding="utf-8")
    if line not in text:
        with ledger.open("a", encoding="utf-8", newline="\n") as out:
            out.write(("" if text.endswith("\n") else "\n") + line)


if __name__ == "__main__":
    main()
