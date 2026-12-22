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

FOUND = SOUND / "audition" / "found"
PACKAGE = SOUND / "audition" / "set1" / "F1"
ROUND = 1

# file, page, licence as stated there, author
VANCOUVER = ("archive-aporee/Vancouver_Thunder_2013-09-05.mp3", "https://archive.org/details/Vancouver_Thunder_September-5-2013",
             "CC0 1.0 Universal", "Lee Rosevere")
FINLAND = ("commons/Tonitrus.ogg", "https://commons.wikimedia.org/wiki/File:Tonitrus.ogg",
           "Public domain, released by its author", "Mysid")
CANYON = ("nps/romo-Thunderstorm-BlackCanyonTrail.mp3",
          "https://www.nps.gov/romo/learn/photosmultimedia/sounds-ambient-soundscapes.htm",
          "Public domain (National Park Service; credit asked for where appropriate)", "J. Job, National Park Service")
GEM_LAKE = ("nps/romo-Wind-GemLake.mp3", *CANYON[1:])
PATIO = ("archive-aporee/Portland_rain_stone_patio.flac", "https://archive.org/details/aporee_71321_83209",
         "Public Domain Mark 1.0, weaker than CC0: replace before anything ships", "jmfosterpdx")
PURSUIT = ("opengameart/determined_pursuit_loop.wav",
           "https://opengameart.org/content/determined-pursuit-epic-orchestra-loop", "CC0", "Emma_MA")


def firework(name):
    return (f"opengameart/25-cc0-bang-sfx/{name}.ogg", "https://opengameart.org/content/25-cc0-bang-firework-sfx",
            "CC0", "rubberduck")


def cut(source, start, end, fade_in, fade_out):
    """Seconds of the source from its start; the fades lie inside the cut."""
    return dict(source=source, start=start, end=end, fade_in=fade_in, fade_out=fade_out)


# `above` is a high-pass in Hz, 12 dB an octave. A loop is `loop` seconds long and uses `cross` seconds more of its source, which
# fade out over its first ones.
CUES = [
    dict(id="boss.thunder.clap", heard="r", kind="one-shot", level=("peak", -3), channels=1, above=25,
         cuts=[cut(VANCOUVER, 29.59, 35.5, 0.01, 2.0)],
         listen_for="The front of the clap and its weight against the other version, on speakers too; whether the roll ends or is "
                    "cut off; and whether anything but thunder is in it, such as rain or a street."),
    dict(id="amb.thunder.far", heard="r", kind="one-shot", level=("peak", -14), channels=2, above=25,
         cuts=[cut(FINLAND, 8.5, 28.0, 2.0, 5.0), cut(CANYON, 1579.0, 1596.5, 0.5, 4.0),
               cut(CANYON, 238.4, 257.8, 0.5, 2.5), cut(CANYON, 514.7, 532.0, 0.4, 4.0)],
         listen_for="Whether each is far away and rolls off by itself, against the other version; variant 1 starts inside a roll; in "
                    "variants 2 to 4 a small stream runs underneath, and birds or insects are possible."),
    dict(id="amb.rain", heard="always", kind="loop", level="ambience", channels=2, above=25, loop=47.0, cross=4.0,
         cuts=[cut(PATIO, 126.0, None, 0, 0)],
         listen_for="Rain on stone against the other version: how near the drips from the trees are, whether one of them marks each "
                    "round, and the join."),
    dict(id="amb.wind", heard="always", kind="loop", level="ambience", channels=2, above=80, loop=53.0, cross=4.0,
         cuts=[cut(GEM_LAKE, 121.0, None, 0, 0)],
         listen_for="How the gusts come and go against the other version: here they are the recording's own. Whether it is wind over "
                    "bare rock or in trees, any bird or water in it, whether one gust marks each round, and the join."),
    dict(id="tw.mortar.blast", heard="f", kind="one-shot", level=("L200", -20), channels=1, above=25,
         # Cannons 3 and 5 are too spiky to reach the level under the ceiling: a bang of the same set stands in.
         cuts=[cut(firework(name), start, start + 0.88, 0.002, 0.25) for name, start in
               (("cannon_01", 0.075), ("cannon_02", 0.002), ("cannon_04", 0.012), ("bang_01", 0.008))],
         listen_for="The weight of the blast against the other version, on speakers too. These are firework shots: no debris "
                    "falls in them. Check for a whistle or crackle that says firework."),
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
    ("amb.thunder.far", "BASS ONLY"): "far thunder lies under 120 Hz by the palette; not equalised, so that the owner judges the "
                                      "recording as it is",
    ("amb.thunder.far", "DULLER"): "another place and distance than the other three",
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
    sources = [piece["source"] for piece in cue["cuts"]]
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


def decoded(source, channels, start, seconds):
    """A stretch of the file at the kernel's rate; two channels fold to one at half their sum."""
    path = FOUND / source[0]
    held = sounds.soundfile.info(str(path)).channels
    stretch = ["-ss", str(start), "-t", str(seconds)] if seconds else []
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), *stretch, "-ar", str(kernel.RATE), "-f", "f32le", "-"],
                         capture_output=True, check=True).stdout
    x = np.frombuffer(raw, np.float32).reshape(-1, held).astype(float)
    return x.mean(axis=1, keepdims=True) if channels == 1 else np.repeat(x, 2, axis=1) if held == 1 else x


def stretch(cue, piece, seconds=None):
    """From the piece's start, high-passed; the filter settles on the second before it."""
    lead = min(1.0, piece["start"])
    x = decoded(piece["source"], cue["channels"], piece["start"] - lead, seconds and seconds + lead)
    x = kernel.filtered(x, "above", cue["above"], 0.7, False) if cue["above"] else x
    return x[round(lead * kernel.RATE):].copy()


def faded_cut(cue, piece):
    x = stretch(cue, piece, piece["end"] - piece["start"])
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
    return out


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
