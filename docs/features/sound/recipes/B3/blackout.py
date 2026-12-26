"""The Blackout, a lighthouse on iron legs that took the player's light: the hum of the mains, relays, lamp glass, shutters, iron. The mains
hum on D, and a lamp that is lit adds its own note of the same chord to it: what is lost at the entrance comes back at the end. Never an
arc that snaps: where something shorts it buzzes at the mains' own beat."""
from kernel import CHIME, arc, grains, layer, noise, note, sequence, sound, strike, tone
from model import part, shot

D2, A2, D3, F3, A3, D4, F4 = (note(name) for name in ("D2", "A2", "D3", "F3", "A3", "D4", "F4"))
IRON = (1, 1.52, 2.21, 2.9, 3.7, 4.6)

FOLDS = ("TrackType: SFX. A tall iron tower buckles and folds up, thick metal bends with a long low groan and creak. Close dry recording, heavy "
         "and deep.")
LAMP = ("TrackType: SFX. A big thick glass lamp globe drops and breaks on a stone floor, one dull heavy crash of thick glass. Close dry recording, "
        "short, fast decay.")


def hum(name, level, gain, at=0.0, below=900, root=D3):
    """The mains: a buzz with its own octave under it. `level` and `root` are its ways over time."""
    under = [(time, hz / 2) for time, hz in root] if isinstance(root, list) else root / 2
    return [layer(f"{name} buzz", tone(root, "saw"), at=at, above=90, below=below, level=level, attack=0.01, gain=gain, drive=4),
            layer(f"{name} body", tone(under, "triangle"), at=at, below=500, level=level, attack=0.01, gain=gain - 2, drive=5)]


def relay(name, at, gain=0.0):
    """A big relay drops: the coil lets go, the contact lands on its iron and rebounds once."""
    return [layer(f"{name} contact", noise("pink"), at=at, above=500, below=2800, attack=0.0015, fall=0.03, gain=gain),
            layer(f"{name} iron", strike(430, IRON, hard=0.5), at=at, below=2400, attack=0.0015, fall=0.11, gain=gain - 2),
            layer(f"{name} case", tone([(0, 210), (0.04, 130)]), at=at + 0.002, attack=0.003, hold=0.012, fall=0.15, gain=gain - 2, drive=5),
            layer(f"{name} rebound", noise("pink"), at=at + 0.034, above=600, below=2400, attack=0.0015, fall=0.022, gain=gain - 8)]


def lamp(name, at, hz, gain=0.0, seconds=1.0):
    """A lamp comes on: its relay, the filament that takes, and its glass, which sounds once with the body of the mains under it."""
    return [layer(f"{name} click", noise("pink"), at=at, above=500, below=2400, attack=0.0015, fall=0.03, gain=gain - 5),
            layer(f"{name} glass", strike(hz * 2, CHIME, hard=0.25), at=at + 0.01, below=2600, attack=0.006, fall=0.5 * seconds, gain=gain - 5),
            layer(f"{name} light", tone(hz, "saw"), at=at + 0.01, above=120, below=[(0, 400), (0.12, 1500), (seconds, 600)], attack=0.05, hold=0.1 * seconds,
                  fall=seconds, gain=gain)]


def foot(name, at, gain=0.0):
    """An iron leg is set down: short, damped, and hollow for a moment."""
    return [layer(f"{name} iron", strike(D3 * 1.03, IRON, hard=0.5, damp=0.7), at=at, below=1500, attack=0.002, hold=0.015, fall=0.42, gain=gain, drive=2),
            layer(f"{name} weight", tone([(0, 120), (0.08, 62)]), at=at + 0.002, attack=0.004, hold=0.04, fall=0.5, gain=gain - 1, drive=6),
            layer(f"{name} plate", noise("pink"), at=at, above=250, below=[(0, 2200), (0.1, 800)], attack=0.002, fall=0.14, gain=gain - 4)]


def shutter(name, at, gain):
    """Iron slats that turn on one rod."""
    return layer(f"{name} slats", arc([(0, 34), (0.16, 62)], hz=(350, 800), fall=(0.006, 0.014), jitter=0.12, miss=0, spread=5), at=at, below=2400, hold=0.1,
                 fall=0.1, gain=gain, drive=3)


ARRIVE = sound(
    "boss.blackout.arrive",
    *hum("mains", [(0, -3), (0.12, 0), (0.3, -2), (0.49, -9), (0.5, -60)], -4, root=[(0, D3), (0.14, D3), (0.5, note("A2"))]),
    layer("fifth", tone([(0, A3), (0.14, A3), (0.5, note("E3"))], "saw"), below=1100, level=[(0, -3), (0.12, 0), (0.49, -10), (0.5, -60)], attack=0.01, gain=-8),
    *relay("main", 0.5, 0),
    *relay("second", 0.68, -4), *relay("third", 0.83, -7), *relay("last", 1.04, -10),
    *foot("step", 1.4, 5), *foot("next step", 2.35, 1),
    layer("creak", strike(D3 * 0.76, IRON, hard=0.3), at=1.9, below=900, attack=0.12, fall=0.5, gain=-14),
    heard="r", level="big", seconds=3.4, air=-17, drive=3,
    listen_for="Does the power go out: a hum that begins at once, sinks and is cut, relays that drop one after another? Do iron feet then step in the silence?")

SIGNAL = sound(
    "boss.blackout.signal",
    shutter("open", 0.0, 0),
    layer("lamp", tone([(0, D3), (0.2, D3), (1.2, A3)], "saw"), above=120, below=[(0, 350), (0.2, 600), (1.2, 2000)], level=[(0, -34), (0.15, -16), (1.0, -2), (1.2, 0)], gain=2,
          drive=3),
    layer("mains", tone([(0, D2), (0.2, D2), (1.2, A2)], "triangle"), below=600, level=[(0, -34), (0.15, -14), (1.0, -2), (1.2, 0)], gain=0, drive=5),
    layer("glass", noise("pink"), around=[(0, 500), (1.2, 1300)], q=1.2, below=2600, level=[(0, -34), (0.2, -20), (1.2, 0)], gain=-10),
    heard="f", level=("L200", -22), loop=1.2, air=None,
    standing={"SEAM CLICK": "a wind-up of 1 s, stopped before its end: the wrap is never heard", "SEAM CHANGE": "as the wrap is never heard",
              "SEAM HOLE": "as the wrap is never heard", "PULSE": "the slats of the shutter, once", "SHORT": "its row gives the length",
              "LONE BAND": "the lamp's own note"},
    listen_for="A shutter opens and a lamp calls, stronger all the way: do you hear that you can still stop it? Does it tire every four seconds?")


def sent(tune, steady=0.0):
    """The lamp flashes, and its message runs off down the lines. `tune` is what this lamp says: (at, Hz, dB, seconds) of each pulse."""
    return [layer("flash", noise("pink"), above=350, below=[(0, 2600), (0.06, 900)], attack=0.002, fall=0.09, gain=-4),
            layer("contact", strike(430, IRON, hard=0.5), below=2200, attack=0.0015, fall=0.08, gain=-6),
            layer("runs", noise("pink"), at=0.03, around=[(0, 1300), (0.4, 380)], q=1.1, below=2200, attack=0.01, hold=0.05, fall=0.45, gain=-13),
            *[part for i, (at, hz, gain, seconds) in enumerate(tune) for part in (
                layer(f"pulse {i}", tone(hz, "saw"), at=at, above=120, below=[(0, 1900), (seconds, 500)], attack=0.006 + steady, hold=seconds * 0.15, fall=seconds, gain=gain),
                layer(f"body {i}", tone(hz / 2, "triangle"), at=at, below=600, attack=0.006 + steady, hold=seconds * 0.15, fall=seconds, gain=gain - 2, drive=4))]]


SENT = sequence(
    "boss.blackout.sent",
    [sent([(0, D3, -1, 0.25), (0.13, A3, 0, 0.45)]),  # lift: up a fifth
     sent([(0, F3, -1, 0.5), (0.05, A3, -3, 0.5)], 0.03),  # heal: one soft swell
     sent([(0, D3, 0, 0.5), (0, A2, 0, 0.5)]),  # shield: low, both at once and firm
     sent([(0, D3, -2, 0.12), (0.085, D3, -1, 0.12), (0.17, A3, 0, 0.26)]),  # sprint: three quick ones, and two more takes of them
     sent([(0, D3, -1, 0.12), (0.075, A3, -2, 0.12), (0.16, A3, 0, 0.26)]),
     sent([(0, A2, -1, 0.12), (0.09, D3, -1, 0.12), (0.165, A3, 0, 0.26)])],
    heard="f", level="few", seconds=0.59, air=-20, drive=3, trim=[0, 0, 0, -4, -4, -4],
    standing={"LONG": "its row gives the length",
              "SOFTER": "the sprint is heard every two seconds to the end of the fight, so its takes lie 4 dB under the other lamps'",
              "LOUDER": "the sprint's three takes lie 4 dB lower on purpose"},
    listen_for="Lift, heal, shield, and three takes of the sprint: can you learn to know them, and are two pulses told from three under fire? Is it a message down a wire, and never lightning? Does "
               "the sprint tire every two seconds?")

CUT = sound(
    "boss.blackout.cut",
    layer("short", arc([(0, 73), (0.1, 73), (0.2, 36), (0.6, 14)], hz=(260, 900), fall=(0.004, 0.012), jitter=0.12, miss=0.1, spread=9), above=180, below=[(0, 2600), (0.5, 1200)],
          hold=0.08, fall=0.62, gain=0, drive=5),
    layer("lamp", tone([(0, A3), (0.07, A3), (0.4, note("A2"))], "saw"), above=110, below=[(0, 1300), (0.4, 300)], attack=0.003, hold=0.03, fall=0.42, gain=-3, drive=3),
    layer("glass", strike(D4 * 1.5, CHIME, hard=0.2), at=0.004, below=1800, attack=0.003, fall=0.14, gain=-9),
    *relay("drops", 0.36, -1),
    heard="n", level="signal", seconds=0.75, variants=2, air=-20, drive=2, vary=dict(pitch=120, gain=2, time=10, colour=15),
    listen_for="The lamp shorts and nothing was sent: is it your reward? Is it the mains that spit, not the twins' lightning, and is any of it too sharp?")


def torn(name, at, hz, gain=0.0, creak=0.3):
    """An iron arm tears off its tower: the iron that gives and groans, the snap, and its weight."""
    return [layer(f"{name} tears", strike(hz, IRON, hard=0.75, damp=0.6), at=at, below=2400, attack=0.002, hold=0.03, fall=0.55, gain=gain, drive=5),
            layer(f"{name} snap", noise("pink"), at=at, above=350, below=[(0, 4000), (0.1, 1200)], attack=0.002, fall=0.22, gain=gain - 1, drive=2),
            layer(f"{name} weight", tone([(0, 125), (0.09, 60)]), at=at, attack=0.004, hold=0.06, fall=0.5, gain=gain, drive=7),
            layer(f"{name} groans", arc([(0, 62), (creak, 24)], hz=(hz * 1.6, hz * 4.2), fall=(0.012, 0.035), jitter=0.2, miss=0.05, spread=7), at=at + 0.03, below=1700,
                  hold=creak * 0.4, fall=creak, gain=gain - 5, drive=4)]


LAMPS = sequence(
    "boss.blackout.lamp",
    [[*torn("arm", 0, D3 * 1.06), *foot("lands", 0.42, -6), *lamp("first", 0.62, D3, -7, 1.0), *lamp("second", 0.84, A3, -8, 0.9), *lamp("third", 1.03, D4, -9, 0.7)],
     [*torn("arm", 0, D3 * 0.82, 0, 0.42), *foot("lands", 0.33, -5), *foot("rolls", 0.47, -11),
      *lamp("first", 0.55, A3, -7, 1.1), *lamp("second", 0.72, D4, -9, 0.95), *lamp("third", 1.0, F3, -7, 0.75), *lamp("fourth", 1.2, F4, -10, 0.55)]],
    heard="r", level="big", seconds=1.75, air=-17, drive=3,
    listen_for="Two arms in order, the second with a lamp more: an iron arm tears off, and lamps come back on one by one. Is it a loss for the machine and "
               "light for you? Is it iron that tears?")


LAST = sound(
    "boss.blackout.last",
    shutter("jams", 0.02, -13),
    *hum("strains", [(0, -20), (0.6, -8), (1.14, 0), (1.19, -60)], -8, below=[(0, 300), (1.18, 1800)], root=[(0, D3), (0.5, D3), (1.18, F3)]),
    layer("rattle", arc([(0, 9), (1.15, 30)], hz=(260, 700), fall=(0.01, 0.03), jitter=0.4, miss=0.1, spread=8), below=1600, level=[(0, -20), (1.12, 0), (1.18, -60)], gain=-14),
    layer("tears", strike(D3 * 0.94, IRON, hard=0.75, damp=0.6), at=1.2, below=2400, attack=0.002, hold=0.03, fall=0.7, gain=2, drive=5),
    layer("snap", noise("pink"), at=1.2, above=350, below=[(0, 4200), (0.1, 1300)], attack=0.002, fall=0.26, gain=1, drive=2),
    layer("weight", tone([(0, 130), (0.1, 58)]), at=1.2, attack=0.004, hold=0.08, fall=0.7, gain=1, drive=7),
    *lamp("first", 1.48, D3, -7, 0.85), *lamp("second", 1.66, A3, -8, 0.7), *lamp("third", 1.82, D4, -9, 0.55),
    heard="r", level="big", seconds=2.4, air=-17, drive=3,
    listen_for="The board stands still: does the machine strain, lose its third arm half way, and do more lamps come back on? Is it iron, and no lightning?")

FALL = shot(
    "boss.blackout.fall", FOLDS, 0.95, heard="r", level="big", rendered=3, unlined=True, reach=0.3, attack=0.004, fade=0.25, below=2200, drive=3, seeds=(3,),
    parts=[part("glass", LAMP, 0.9, at=0.79, over=2, rendered=3, seeds=(2,), reach=0.015, fade=0.6, below=3200)],
    added=sound("boss.blackout.fall.lights",
                *foot("buckles", 0, -6), *foot("down", 0.8, 2),
                *lamp("first", 1.2, D3, -7, 1.6), *lamp("second", 1.42, A3, -8, 1.5), *lamp("third", 1.62, D4, -9, 1.4), *lamp("fourth", 1.8, F4, -9, 1.3),
                *hum("every light", [(0, -30), (0.9, -3), (1.4, 0), (1.9, -9), (2.65, -60)], -5, at=1.15, below=[(0, 500), (1.3, 2000), (2.6, 700)]),
                layer("fifth", tone(A3, "saw"), at=1.3, below=[(0, 500), (1.2, 2000), (2.4, 700)], level=[(0, -30), (0.8, -3), (1.25, 0), (1.8, -9), (2.5, -60)], gain=-8),
                layer("octave", tone(D4, "saw"), at=1.5, below=[(0, 700), (1.0, 2400), (2.2, 800)], level=[(0, -30), (0.7, -3), (1.1, 0), (1.6, -9), (2.3, -60)], gain=-10),
                heard="r", level="big", seconds=3.9, air=-17, drive=2),
    adds="its iron as it gives and lands, and the hum of every light on D and A", over=3,
    listen_for="Iron folds up, its lamp breaks, and then the hum of every light comes back: does it end brighter than it began?")

SOUNDS = [ARRIVE, SIGNAL, SENT, CUT, LAMPS, LAST]
CUES = [FALL]
