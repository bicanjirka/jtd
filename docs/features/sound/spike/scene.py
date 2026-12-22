"""Writes the busy wave out as a plain script, mixes it in numpy and compares: from docs/features/sound,
audition/.venv/Scripts/python spike/scene.py script            writes audition/spike/busy-wave.tsv
audition/.venv/Scripts/python spike/scene.py compare            mixes the script and compares it with the Java mix

Lines of the script: loop, number, file, gain | ramp, frame, loop number, target, frames | once, frame, file, gain, pan, rate.
The events, their variants, the limits and the stand-ins are those of catalogue/engine.js; pans are this script's own.
"""
import json
import math
import sys
from pathlib import Path

import numpy as np
import soundfile

RATE, SECONDS, GRID = 44100, 60, 1024
OUT, SET = Path("audition/spike"), Path("audition/set1")
SCRIPT = OUT / "busy-wave.tsv"


def seeded(seed):
    """engine.js's own generator, in 32-bit arithmetic."""
    mask = 0xFFFFFFFF
    mul = lambda a, b: a * b & mask
    while True:
        seed = seed + 0x6D2B79F5 & mask
        t = mul(seed ^ seed >> 15, 1 | seed)
        t = (t + mul(t ^ t >> 7, 61 | t) & mask) ^ t
        yield ((t ^ t >> 14) & mask) / 4294967296


def written_out(scene):
    source, events = seeded(scene["seed"]), []
    random = lambda: next(source)

    def add(rule, at):
        events.append(dict(id=rule["id"], stand_in=rule.get("stand_in"), at=at, pick=random(), pitch=random() * 2 - 1))
        for after in rule.get("then", ()):
            events.append(dict(id=after["id"], stand_in=None, at=at + after["after"], pick=random(), pitch=random() * 2 - 1))

    for rule in scene["effects"]:
        start, end = rule.get("from", 0), rule.get("to", scene["seconds"])
        for at in rule.get("at", ()):
            add(rule, at)
        at = start
        while "every" in rule and at < end:
            add(rule, at)
            at += rule["every"] * (1 + (random() * 2 - 1) * rule["jitter"])
        at = start
        while "per_second" in rule and at < end:
            add(rule, at)
            low, high = rule["per_second"]
            at += -math.log(1 - random()) / (low + (high - low) * (at - start) / (end - start))
    return sorted((e for e in events if e["at"] < scene["seconds"]), key=lambda e: e["at"])


def script():
    data = json.loads(Path("catalogue/data/scenes.json").read_text(encoding="utf-8"))
    scene, files = data["scenes"][0], {}
    for package in ("E1", "E2"):
        for record in json.loads((SET / package / "manifest.json").read_text(encoding="utf-8")):
            files.setdefault(record["id"], [f"{package}/{name}" for name in record["files"]])
    lines = [("loop", 0, "M1/r1/mus.ridge.B.bed.wav", 1), ("loop", 1, "M1/r1/mus.ridge.B.pulse.wav", 0),
             ("loop", 2, "M1/r1/mus.ridge.B.danger.wav", 0), ("loop", 3, files["amb.rain"][0], 1), ("loop", 4, files["amb.wind"][0], 1)]
    grid = lambda seconds: round(seconds * RATE / GRID) * GRID
    bar = round(240 / 90 * RATE)
    timed = [("ramp", grid(0.3), 1, 1, bar), ("ramp", grid(27.3), 2, 1, bar)]
    timed += [("once", round(at * RATE), files["amb.thunder.far"][i], 1, 0, 1) for i, at in enumerate((5.0, 31.0))]
    places, refused, missing = np.random.default_rng(1), 0, set()
    for lap in range(SECONDS // scene["seconds"]):
        last, playing = {}, {}
        for event in written_out(scene):
            name = event["id"] if event["id"] in files else event["stand_in"]
            if name not in files:
                missing.add(event["id"])
                continue
            at, takes = event["at"] + lap * scene["seconds"], files[name]
            sounding = playing[name] = [v for v in playing.get(name, []) if v[1] > at]
            if len(sounding) >= data["limits"]["voices"] or any(at - v[0] < data["limits"]["gap_ms"] / 1000 for v in sounding):
                refused += 1
                continue
            before = last.get(name, -1)
            free = len(takes) - 1 if 0 <= before and len(takes) > 1 else len(takes)
            index = int(event["pick"] * free)
            index += free < len(takes) and index >= before
            last[name] = index
            rate = 2 ** (event["pitch"] * 30 / 1200)
            pan = 0 if name.startswith(("ui.", "sig.")) else round(float(places.uniform(-0.6, 0.6)), 3)
            gain = round(1 / math.sqrt(len(sounding) + 1), 6)
            sounding.append((at, at + soundfile.info(SET / takes[index]).duration / rate))
            timed.append(("once", round(at * RATE), takes[index], gain, pan, round(rate, 6)))
    OUT.mkdir(parents=True, exist_ok=True)
    timed.sort(key=lambda line: line[1])
    SCRIPT.write_text("".join("\t".join(map(str, line)) + "\n" for line in lines + timed), encoding="utf-8", newline="\n")
    print(f"{len(lines)} loops, {sum(line[0] == 'once' for line in timed)} one-shots, {refused} refused by the limits; "
          f"not made yet and silent: {', '.join(sorted(missing))}")


def mixed(music="ridge.B", without=()):
    """The script in float64, every rate taken as 1."""
    total, loops, sounds = SECONDS * RATE, {}, {}
    out = np.zeros((total, 2))
    load = lambda name: sounds.setdefault(name, soundfile.read(SET / name, dtype="int16", always_2d=True)[0] / 32768)
    for kind, *line in (line.split("\t") for line in SCRIPT.read_text(encoding="utf-8").splitlines()):
        line = [cell.replace("ridge.B", music) for cell in line]
        if any(word in cell for word in without for cell in line):
            continue
        if kind == "loop":
            loops[line[0]] = (load(line[1]), np.full(total, float(line[2])))
        elif kind == "ramp":
            if line[1] not in loops:
                continue
            at, frames, gain = int(line[0]), int(line[3]), loops[line[1]][1]
            start, end = gain[at], float(line[2])
            way = np.minimum(1, np.arange(total - at) / frames)
            gain[at:] = start + (end - start) * way
        else:
            at, x, gain, pan = int(line[0]), load(line[1]), float(line[2]), float(line[3])
            angle = (pan + 1) * math.pi / 4
            part = x[:total - at] * gain * math.sqrt(2) * np.array([math.cos(angle), math.sin(angle)])
            out[at:at + len(part)] += part
    for x, gain in loops.values():
        out += np.take(x, np.arange(total), axis=0, mode="wrap") * gain[:, None]
    return out


def compare():
    exact = mixed()
    for master, name in ((1.0, "plain"), (0.5, "half")):
        got = soundfile.read(OUT / f"busy-wave.{name}.wav", dtype="int16")[0].astype(int)
        mine = np.clip(np.floor(exact * master * 32768 + 0.5), -32768, 32767).astype(int)
        off = np.abs(got - mine)
        print(f"master {master}: largest difference {off.max()} of 32768, {np.mean(off > 0) * 100:.3f}% of samples differ; "
              f"samples over full scale {int(np.sum(np.abs(exact * master) > 1))} of {exact.size}, "
              f"peak {20 * np.log10(np.abs(exact * master).max()):+.2f} dBFS")
        soundfile.write(OUT / f"busy-wave.{name}.numpy.wav", mine.astype(np.int16), RATE, subtype="PCM_16")
    for what, x in (("as scripted", exact), ("music C for B", mixed("ridge.C")), ("no far thunder", mixed(without=["thunder.far"])),
                    ("effects alone", mixed(without=["mus.", "amb."])), ("music alone", mixed(without=["E1/", "E2/"]))):
        top = np.abs(x).max(axis=1)
        over = lambda db: np.mean(top > 10 ** (db / 20)) * 100
        print(f"{what}: peak {20 * np.log10(top.max()):+.2f} dBFS at {top.argmax() / RATE:.2f} s; frames over 0 dBFS {over(0):.4f}%, "
              f"over -3 {over(-3):.4f}%, over -6 {over(-6):.4f}%")


{"script": script, "compare": compare}[sys.argv[1]]()
