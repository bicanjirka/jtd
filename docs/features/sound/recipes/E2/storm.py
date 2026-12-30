"""The Stormcaller's lightning: an Arc that runs on, and a Storm Cloud that is one storm for as long as it stands."""
from kernel import arc, grains, layer, noise, sound, tone, wander

# The owner on round 51: too buzzy, unnatural, too high and not smooth. So no tone and no sparks: a few claps of soft noise that run into each
# other, their octaves after a recorded near thunder, loudest at 250 to 500 Hz and 18 dB down at 2 kHz.
NEAR = {63: -14, 125: -8, 250: 0, 500: 0, 1000: -7, 2000: -18, 4000: -29, 8000: -42}
ARC = sound(
    "tw.burst.arc",
    layer("crack", noise(NEAR), below=[(0, 3200), (0.12, 1400), (0.6, 500)], attack=0.004, hold=0.02, fall=0.6, gain=0, drive=2),
    layer("roll", grains([(0, 40), (0.15, 26), (0.45, 10), (0.7, 0)], hz=(170, 620), fall=(0.06, 0.25), spread=16, rise=0.008), below=1500, attack=0.004, hold=0.08,
          fall=0.9, gain=-7, drive=2),
    layer("rush", noise("pink"), around=[(0, 1100), (0.15, 700), (0.6, 320)], q=0.8, attack=0.012, hold=0.05, fall=0.8, gain=-8),
    heard="m", level="many", trim=-2, seconds=0.75, variants=4, air=-15, vary=dict(gain=1.5, time=8, colour=12),
    standing={"LONG": "a longer, smoother one was ordered, and the game starts it four times a second at the most"},
    listen_for="Meant as a small smooth stroke of thunder. Of the three: which one is the Stormcaller's lightning?")

# When a stroke falls inside the storm, and how strong, in dB. As the loop is as long as the spell, no cloud plays one twice.
# None falls in the first second: the loop's end is made over it, and the cast is heard there.
STROKES = ((1.35, 0), (2.7, -4), (4.4, -1), (5.3, -8), (6.75, 0), (7.2, -5), (9.0, -2), (10.45, -7), (11.1, 0), (12.7, -4), (13.75, -2))


def struck(rise, shape):
    """Level points of every stroke: `shape` is (seconds after it falls, dB)."""
    points = [(0, -60)]
    for at, loud in STROKES:
        # The one before still sounds as the next begins: it is cut where that one rises.
        points = [point for point in points if point[0] < at - rise] + [(at - rise, max(-60, points[-1][1] if points[-1][0] > at - 0.3 else -60))]
        points += [(at + after, level + loud) for after, level in shape]
    return points + [(15.2, -60)]


# The owner on round 51: no sound for each bolt, but one intense storm, a thunder that never stops with its lightning inside it.
CLOUD = sound(
    "loop.stormcloud",
    layer("rolls", grains(9, hz=(40, 105), fall=(0.3, 1.7), spread=16, rise=0.04), above=45, below=230, level=wander(-4, 0, (0.4, 2.2), "surge"), gain=3, drive=6),
    layer("body", noise({63: -8, 125: -1, 250: 0, 500: -3, 1000: -10, 2000: -20, 4000: -32}), level=wander(-5, 0, (0.17, 1.1)), gain=1, drive=3),
    layer("near", grains(16, hz=(170, 620), fall=(0.12, 0.9), spread=18, rise=0.02), above=150, below=900, level=wander(-5, 0, (0.4, 2.2), "surge"), gain=0, drive=3),
    layer("rips", noise("pink"), above=260, below=2600, level=struck(0.006, ((0, 0), (0.05, -5), (0.09, -12), (0.14, -4), (0.3, -16), (0.7, -32), (1.1, -60))), gain=1, drive=4),
    layer("forks", arc(wander(70, 150, (0.1, 0.5)), hz=(400, 1300), fall=(0.006, 0.02), jitter=0.7, spread=12), above=300, below=2400,
          level=struck(0.004, ((0, 0), (0.12, -3), (0.35, -12), (0.6, -28), (0.8, -60))), gain=-6, drive=3),
    layer("claps", noise({63: -4, 125: 0, 250: -1, 500: -6, 1000: -16, 2000: -28}), level=struck(0.02, ((0.04, 0), (0.3, -5), (0.5, -2), (1.0, -14), (1.5, -60))),
          gain=3, drive=5),
    layer("static", arc(wander(24, 34, (0.7, 2.9)), hz=(300, 1000), fall=(0.01, 0.03), jitter=0.8, miss=0.3, spread=11), above=250, below=1800,
          level=wander(-5, 0, (0.5, 2.9)), gain=-16, drive=2),
    heard="r", level=("I", -24), loop=15.2, air=None,
    end=(1.8, [layer("rolls off", grains([(0, 14), (0.7, 7), (1.6, 0)], hz=(40, 110), fall=(0.3, 1.2), spread=14, rise=0.04), above=45, below=230, attack=0.02, hold=0.3,
                     fall=2.2, gain=6, drive=4),
               layer("dies", noise({63: -8, 125: -1, 250: 0, 500: -4, 1000: -12, 2000: -24}), attack=0.03, hold=0.2, fall=1.9, gain=3)]),
    listen_for="Meant as one intense storm: a thunder that never stops, with lightning in it. Against the other version: which one is the storm?")

SOUNDS = [ARC, CLOUD]
