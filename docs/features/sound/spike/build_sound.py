"""Part 6, from docs/features/sound:
audition/.venv/Scripts/python spike/build_sound.py compare     ui.build by kernel.py and by BuildSound.java, over many seeds each
audition/.venv/Scripts/python spike/build_sound.py times [skip...]   how long kernel.py takes over every recipe but those
whose id starts so; writes no file
"""
import importlib.util
import sys
import time
from pathlib import Path

import numpy as np

sys.dont_write_bytecode = True
sys.path[:0] = ["recipes", "tools"]
import kernel  # noqa: E402
import sounds  # noqa: E402

EDGES = (40, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)


def recipes():
    for path in sorted(Path("recipes").glob("E*/*.py")):
        module = importlib.util.module_from_spec(importlib.util.spec_from_file_location(path.stem, path))
        module.__spec__.loader.exec_module(module)
        yield from module.SOUNDS


def row(x):
    """Length in ms, L200, true peak, then the level of each band against the whole, dB."""
    power, hz = np.abs(np.fft.rfft(x[:, 0])) ** 2, np.fft.rfftfreq(len(x), 1 / kernel.RATE)
    bands = [10 * np.log10(power[(hz >= low) & (hz < high)].sum() / power.sum()) for low, high in zip(EDGES, EDGES[1:])]
    return [len(x) / 44.1, sounds.loudness(x, kernel.RATE, False)[0], 20 * np.log10(sounds.true_peak(x, False)), *bands]


def compare():
    spec = next(spec for spec in recipes() if spec["id"] == "ui.build")
    count = len(list(Path("audition/spike/build").glob("build.*.wav")))
    mine = np.array([row(sounds.load(f"audition/spike/build/build.{i}.wav")[0]) for i in range(count)])
    theirs = np.array([row(kernel.family(dict(spec, id=f"ui.build#{i}", variants=1))[0][0][""]) for i in range(count)])
    # The kernel keeps one space for the whole set, the Java files each have their own: the same freedom here.
    own, freed = kernel.rng, []
    for i in range(count):
        kernel.rng = lambda *names: own(*names, i) if names[0] == "space" else own(*names)
        freed.append(row(kernel.family(dict(spec, id=f"ui.build#{i}", variants=1))[0][0][""]))
    kernel.rng, freed = own, np.array(freed)
    shipped = row(sounds.load("audition/set1/E2/r1/ui.build.1.wav")[0])
    print(f"{count} seeds each | the round's file | kernel.py mean (sd) | kernel.py, a space a seed | Java mean (sd)")
    names = ["length ms", "L200 LUFS", "true peak dBTP", *(f"{low}-{high} Hz dB" for low, high in zip(EDGES, EDGES[1:]))]
    for name, one, a, c, b in zip(names, shipped, theirs.T, freed.T, mine.T):
        print(f"{name} | {one:.1f} | {a.mean():.1f} ({a.std():.1f}) | {c.mean():.1f} ({c.std():.1f}) | {b.mean():.1f} ({b.std():.1f})")


def times():
    total = length = 0
    for spec in recipes():
        if spec["id"].startswith(tuple(sys.argv[2:])):
            continue
        start = time.perf_counter()
        takes, _ = kernel.family(spec)
        took = time.perf_counter() - start
        seconds = sum(len(x) for take in takes for x in take.values()) / kernel.RATE
        total, length = total + took, length + seconds
        print(f"{spec['id']} {spec['version'] or ''}: {len(takes)} takes, {seconds:.1f} s of sound, {took * 1000:.0f} ms", flush=True)
    print(f"all: {length:.0f} s of sound in {total:.1f} s")


{"compare": compare, "times": times}[sys.argv[1]]()
