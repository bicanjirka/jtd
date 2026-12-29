"""Holds every state of the music, as the game sums it, against one scale: python docs/features/sound/tools/mastering.py [--takes <folder>] [<name>...]

A fight's stems are files of their own, and the game adds up those of the state it is in: no measurement of one file tells how loud the fight is, nor how near to full scale it comes. This
adds them as `MusicSets` does and prints a line a state. It measures what ships, or in place of it what lies in `--takes`, a round's folder; a name picks the sets that begin so.

  LUFS     the whole state, integrated
  dBTP     its true peak, at four times the rate; of stems that never fall in step over four rounds of the longest, where a few beats may pass the limit: the recipe says why they may
  sides    how far the sides lie under the middle over 300 Hz, dB
  valley   how far 30 to 130 Hz falls within a beat, at its lowest: a driving bass that closes between its notes falls by 14 dB and more; music without a beat hardly falls
  bands    each band's share, dB under the whole

A line ends with what is out of the scale (MUSIC.md, "Mastering"). Nothing here says that it sounds good.
"""

import argparse
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from scipy import signal

import sounds
from records import SOUND

SHIPPED = SOUND.parents[2] / "src/main/resources/sound"
BANDS = ((20, 40), (40, 90), (90, 160), (160, 350), (350, 800), (800, 2000), (2000, 5000), (5000, 9000), (9000, 16000))
LOUDEST, QUIETEST, PEAK, PLACE, APART = -17.4, -22.0, -1.5, -24.6, 0.3
STEPS = 32


def crowd(first, count, of="run"):
    return [f"{of}{i}" for i in range(first, first + count)]


# What stands together in each state that the game can come to, by the beats a minute of its drum. A stem is a name, or a name and the decibels the game adds.
STATES = {
    "menu.theme": (105, {"bed": ["bed"]}),
    "ridge": (60, {"bed": ["bed"]}),
    "hour": (60, {"bed": ["bed"]}),
    "rift": (60, {"bed": ["bed"]}),
    "siege": (100, {"bed": ["bed"]}),
    "swarm": (98, {"bed": ["bed"]}),
    "twins": (120, {"thunder alone": ["base", "thunder"], "lightning alone": ["base", "lightning"], "both": ["base", "thunder", "lightning"], "harder": ["base", "thunder", "lightning", "fury"]}),
    "keeper": (80, {"walks": ["walk"], "stands": ["stand"], "turned": ["turned"]}),
    "monolith": (150, {"whole": ["whole"], "broken": ["broken"], "open": ["open"]}),
    "haunting": (100, {"veiled": ["veil"], "many": ["many"], "hood": ["hood"]}),
    "grandmaster": (100, {
        "guarded by four": ["guarded", *crowd(1, 4, "guard")], "guarded by none": ["guarded"], "bare": ["hunted", "bare"], "away, three sent": ["hunted", "hunt", *crowd(1, 3)], "away, one left": ["hunted", "hunt", "run1"],
        "back": ["hunted", "learned"], "last": ["last", "king"], "last, five sent": ["last", *crowd(1, 4), ("run5", 3)]}),  # He is off the board until all he sent have ended.
    "warden": (168, {"walks": ["walks"], "sealed": ["sealed"], "walks again": ["again"], "runs": ["runs"]}),  # Out of the scale as the owner kept it: a track from near stillness to hard bass.
    "caldera": (135, {"walks, shut": ["walks.base", "walks.shut"], "walks, open": ["walks.base", "walks.open"], "rages, shut": ["rages.base", "rages.shut"], "rages, open": ["rages.base", "rages.open"]}),
}


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("names", nargs="*")
    options.add_argument("--takes", type=Path)
    options = options.parse_args()
    wanted = [(name, state) for name, (_, states) in STATES.items() for state in states if not options.names or name.startswith(tuple(options.names))]
    if not wanted:
        sys.exit(f"no set of music begins so: {options.names}")
    print(f"{'state':32}{'LUFS':>6}{'dBTP':>7}{'sides':>7}{'valley':>8} |" + "".join(f"{low:>6}" for low, _ in BANDS))
    with ProcessPoolExecutor(6) as processes:
        for line in processes.map(measured, wanted, [options.takes] * len(wanted)):
            print(line)


def measured(asked, takes):
    name, state = asked
    tempo, states = STATES[name]
    heard, rate = added([stem if isinstance(stem, tuple) else (stem, 0) for stem in states[state]], name, takes)
    loud, peak = sounds.loudness(heard, rate, True)[1], decibels(np.abs(signal.resample_poly(heard, 4, 1, axis=0)).max())
    power = np.abs(np.fft.rfft(heard, axis=0)) ** 2
    hertz = np.fft.rfftfreq(len(heard), 1 / rate)
    shares = [decibels(power[(hertz >= low) & (hertz < high)].sum() / power.sum(), 10) for low, high in BANDS]
    said = out_of_scale(name, loud, peak)
    return f"{name + ', ' + state:32}{loud:6.1f}{peak:7.1f}{sides(heard, rate):7.1f}{valley(heard, rate, tempo):8.0f} |" + "".join(f"{share:6.0f}" for share in shares) + (f"  {said}" if said else "")


def out_of_scale(name, loud, peak):
    place = len(STATES[name][1]) == 1 and name != "menu.theme"
    checks = (
        ("TOO LOUD", loud > (PLACE + APART if place else LOUDEST)),
        ("TOO QUIET", loud < (PLACE - APART if place else QUIETEST)),
        ("NO HEADROOM", peak > PEAK),
    )
    return ", ".join(told for told, holds in checks if holds)


def added(stems, name, takes):
    """The stems of one state, each going round in its own length until the longest is over, four times over when they do not end together."""
    loaded = [(sounds.load(file(name, stem, takes)), 10 ** (gain / 20)) for stem, gain in stems]
    rate, length = loaded[0][0][1], max(len(sound) for (sound, _), _ in loaded)
    length *= 1 if all(length % len(sound) == 0 for (sound, _), _ in loaded) else 4
    return sum(np.resize(sound, (length, 2)) * gain for (sound, _), gain in loaded), rate


def file(name, stem, takes):
    """A take may be called by its version too, such as mus.siege.sketch.1.bed: what ships has lost that."""
    found = sorted(takes.glob(f"mus.{name}.{stem}.wav")) or sorted(takes.glob(f"mus.{name}.*{stem}.wav")) if takes else []
    if len(found) > 1:
        sys.exit(f"which take is it: {[path.name for path in found]}")
    return str(found[0] if found else SHIPPED / f"mus.{name}.{stem}.1.ogg")


def sides(heard, rate):
    over = signal.sosfilt(signal.butter(4, 300, "highpass", fs=rate, output="sos"), heard, axis=0)
    left, right = over.T
    return decibels(((left - right) ** 2).sum() / ((left + right) ** 2).sum(), 10)


def valley(heard, rate, tempo):
    low = signal.sosfiltfilt(signal.butter(3, (30, 130), "bandpass", fs=rate, output="sos"), heard.mean(axis=1))
    beat = rate * 60 / tempo
    starts = (np.arange(int(len(low) / beat) * STEPS) * beat / STEPS).astype(int)
    power = np.add.reduceat(low**2, starts)[: len(starts) - 1]
    steps = np.append(power, power[-1]).reshape(-1, STEPS).mean(axis=0)
    return -decibels(steps.min() / steps.max(), 10)


def decibels(ratio, by=20):
    return by * np.log10(ratio + 1e-12)


if __name__ == "__main__":
    main()
