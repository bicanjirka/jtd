"""The moments of the twins' fight, in the order they follow each other. Pitched parts are on D and A, under music in D minor."""
from kernel import MALLET, grains, layer, noise, note, sequence, sound, strike, tone, version

# Octaves after recorded near claps: loudest at 125 to 500 Hz, 1 kHz 6 to 13 dB under that, 4 kHz near 27.
CLAP = {32: -16, 63: -9, 125: 0, 250: 0, 500: -3, 1000: -9, 2000: -18, 4000: -26, 8000: -38}

# One cloud of bursts from first to last, ever darker: no crack laid on top of a rumble. It comes in surges as uneven as a
# recorded clap's, and all but the lows follow the same ones.
THUNDER_CLAP = sound(
    "boss.thunder.clap",
    layer("tear", grains([(0, 60), (0.05, 170), (0.13, 25), (0.3, 100), (0.37, 20), (0.47, 90), (0.68, 50), (0.85, 8), (1.2, 30),
                          (1.35, 5), (1.75, 14), (2, 3), (3.6, 0)], hz=(130, 1500), fall=(0.05, 0.4), spread=18, rise=0.004),
          below=[(0, 6000), (0.5, 3500), (1.3, 1100), (3.5, 350)], fall=8, gain=0),
    layer("mass", noise(CLAP), level=[(0, -14), (0.06, 0), (0.14, -6), (0.24, -13), (0.32, -2), (0.4, -11), (0.48, 0), (0.7, -2),
                                      (0.86, -10), (1.05, -15), (1.2, -6), (1.45, -16), (1.75, -8), (2, -19), (2.5, -14), (3.2, -26),
                                      (4.4, -34), (5.6, -60)], gain=0),
    layer("low", grains([(0, 14), (0.5, 7), (1.5, 3), (3.5, 1), (4.2, 0)], hz=(35, 90), fall=(0.4, 2), spread=14, rise=0.03),
          below=150, fall=9, gain=-7),
    heard="r", level=("peak", -3), seconds=6.0, space="thunder", air=-15, drive=3,
    standing={"LOUD": "meant as the level's loudest sound, and set by its peak like all thunder"},
    listen_for="One huge clap right above, then its roll: whether it is one event and not a crack with a rumble beside it, on "
               "headphones and on the laptop.")

THUNDER_CLAP_HEAVIER = version(
    THUNDER_CLAP, "heavier", low=dict(gain=0), air=-10,
    listen_for="The same clap with 7 dB more under 150 Hz and a longer roll: whether the weight helps on headphones, and whether "
               "the clap loses its edge.")

TWIN_FALLS = sound(
    "boss.twin.falls",
    layer("crack", noise("pink"), above=500, below=[(0, 6000), (0.08, 1500)], fall=0.09, gain=-7),
    layer("hit", noise(CLAP), below=[(0, 3000), (0.5, 250)], attack=0.003, hold=0.05, fall=0.7, gain=0, drive=4),
    layer("stone", strike(110, hard=0.5), attack=0.002, hold=0.02, fall=0.3, gain=-9),
    layer("low", noise("brown"), above=45, below=110, attack=0.004, hold=0.08, fall=0.7, gain=-3, drive=6),
    # Rises out of the hit, so that it is a tone left hanging and not a drum.
    layer("left", tone(note("D3"), "triangle"), at=0.12, attack=0.25, hold=0.2, fall=2.9, below=400, gain=-17),
    layer("drops", grains([(0, 45), (0.5, 14), (1.3, 5), (2, 0)], hz=(1100, 3200), fall=(0.01, 0.035), spread=14), at=0.15, fall=6,
          gain=-18),
    heard="r", level="big", seconds=2.5, air=-17, drive=3,
    listen_for="A hit, then everything is gone: the last drops of the rain stop and a low D is left. Whether the silence "
               "after it is felt, and whether the hit is heavy without being a drum.")


def pulse(i):
    """Every pulse has the same two notes; from the first to the tenth it is shorter, harder and brighter."""
    way = i / 9
    return [
        layer("tick", noise("pink"), above=900, below=2500 + 3000 * way, fall=0.03 - 0.012 * way, gain=-24 + 13 * way),
        layer("wood", strike(note("D3"), MALLET, hard=0.3 + 0.35 * way), attack=0.002, fall=0.5 - 0.22 * way, gain=-2 + 2 * way),
        layer("tone", tone(note("D3"), "saw"), below=350 + 1250 * way, attack=0.012 - 0.008 * way, hold=0.05, fall=0.42 - 0.24 * way,
              gain=-3),
        layer("low", tone(note("D2")), above=45, attack=0.008 - 0.004 * way, hold=0.05, fall=0.4 - 0.2 * way, gain=-2, drive=5)]


BOND_COUNT = sequence(
    "boss.bond.count", [pulse(i) for i in range(10)],
    heard="r", level="big", seconds=0.6, air=-18, drive=2, trim=[round(-7 + 7 * i / 9, 2) for i in range(10)],
    listen_for="All ten in order, a second apart: whether each is a step tighter than the last, whether the tenth makes you "
               "hurry, and that none of them tells how it ends.")

REBORN = sound(
    "boss.reborn",
    layer("crack", noise("pink"), above=700, below=7000, fall=0.07, gain=-7),
    layer("hit", noise(CLAP), below=[(0, 4500), (0.4, 500)], attack=0.002, hold=0.05, fall=0.6, gain=0, drive=4),
    layer("low", tone(note("D2")), attack=0.004, hold=0.12, fall=0.7, gain=-5, drive=6),
    layer("rise", noise("pink"), at=0.1, around=[(0, 250), (1.6, 2200), (2.4, 3200)], q=0.8,
          level=[(0, -24), (1.5, 0), (1.8, -3), (2.7, -60)], gain=-13),
    layer("call", tone([(0, note("D3")), (0.5, note("D3")), (1.5, note("D4")), (2.7, note("D4"))], "saw", voices=(-7, 6)), at=0.1,
          below=[(0, 300), (1.5, 2400), (2.7, 900)], level=[(0, -20), (1.5, 0), (1.9, -4), (2.7, -60)], gain=-11),
    layer("fifth", tone(note("A3"), "saw", voices=(-5, 7)), at=0.6, below=[(0, 300), (1.0, 1800), (2.2, 700)],
          level=[(0, -30), (1.0, 0), (1.4, -4), (2.2, -60)], gain=-15),
    heard="r", level="big", seconds=3.0, air=-15, drive=3,
    listen_for="A strike at once, then something rising to D while the music returns: whether it says stronger and not only "
               "again, and whether the rise leaves room for the music.")

SOUNDS = [THUNDER_CLAP, THUNDER_CLAP_HEAVIER, TWIN_FALLS, BOND_COUNT, REBORN]
