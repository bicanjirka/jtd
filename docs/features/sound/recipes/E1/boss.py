"""The moments of the twins' fight, in the order they follow each other. Pitched parts are on D and A, under music in D minor."""
from kernel import MALLET, arc, grains, layer, noise, note, sequence, sound, strike, tone, version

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
    listen_for="On headphones, then on the laptop: is it one event, or a crack with a rumble beside it? Is it near, and huge enough "
               "for the level's loudest moment?")

THUNDER_CLAP_HEAVIER = version(
    THUNDER_CLAP, "heavier", low=dict(gain=0), air=-10,
    listen_for="Against the first take, on headphones and on the laptop: does more weight in the lows help, or does the clap lose "
               "its edge?")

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
    listen_for="To its very end: is it felt that everything is gone, the rain too? Is the hit heavy, or is it a drum?")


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
    listen_for="All ten in order, a second apart: is each a step tighter than the last? Does the tenth make you hurry? Does any of "
               "them tell how it ends?")

REBORN = sound(
    "boss.reborn",
    layer("crack", noise("pink"), above=700, below=7000, fall=0.07, gain=-7),
    layer("hit", noise(CLAP), below=[(0, 4500), (0.4, 500)], attack=0.002, hold=0.05, fall=0.6, gain=0, drive=4),
    layer("low", tone(note("D2")), attack=0.004, hold=0.12, fall=0.7, gain=-5, drive=6),
    layer("rise", noise("pink"), at=0.1, around=[(0, 250), (1.6, 2200), (2.4, 3200)], q=0.8,
          level=[(0, -24), (1.5, 0), (1.8, -3), (2.7, -60)], gain=-13),
    layer("call", tone([(0, note("D3")), (0.5, note("D3")), (1.5, note("D4")), (2.7, note("D4"))], "saw"), at=0.1,
          below=[(0, 300), (1.5, 2400), (2.7, 900)], level=[(0, -20), (1.5, 0), (1.9, -4), (2.7, -60)], gain=-11),
    layer("fifth", tone(note("A3"), "saw"), at=0.6, below=[(0, 300), (1.0, 1800), (2.2, 700)],
          level=[(0, -30), (1.0, 0), (1.4, -4), (2.2, -60)], gain=-15),
    heard="r", level="big", seconds=3.0, air=-15, drive=3,
    listen_for="With the music returning under it: does it say stronger, or only again? Do strike and rise belong together? Does the "
               "rise leave room for the music?")

# Kin to sp.thunderstrike, but it moves: the snaps run faster and higher, then break up.
SPRINT = sound(
    "boss.lightning.sprint",
    layer("zip", arc([(0, 70), (0.16, 420), (0.24, 160), (0.4, 50)], hz=(450, 1800), fall=(0.002, 0.007), jitter=0.2, miss=0.08, spread=8), above=[(0, 300), (0.17, 900)],
          below=5500, level=[(0, -16), (0.15, 0), (0.2, -4), (0.44, -60)], gain=0, drive=8),
    layer("run", tone([(0, 150), (0.17, 620), (0.25, 480)], "saw"), above=350, below=[(0, 1200), (0.17, 4200), (0.3, 1500)],
          level=[(0, -18), (0.15, 0), (0.18, -6), (0.3, -60)], attack=0.004, gain=-8),
    layer("rush", noise("pink"), around=[(0, 500), (0.17, 2000), (0.35, 900)], q=0.8, level=[(0, -20), (0.15, 0), (0.34, -60)],
          attack=0.004, gain=-7),
    layer("spits", arc(45, hz=(1000, 2600), fall=(0.003, 0.009), jitter=0.8, miss=0.2, spread=10), at=0.2, above=600, below=5500,
          fall=0.42, gain=-9, drive=4),
    heard="f", level=("L200", -20), seconds=0.48, variants=3, air=-22, drive=8, vary=dict(pitch=120, gain=2, time=12, colour=20),
    listen_for="Is it quick and electric, and told from the towers' thunderstrike? Does it tire when the twin sprints often?")

# First the slow one, then the quick one over it. The swell is surges like far thunder's, not a held note. The owner on round 2:
# "high pitch zigg sound in it is unpleasant". That was the quick one: snaps that ran up to a buzz, and a noise that swept up
# with them. Now it is a few soft flashes low down, on no beat and with no sweep.
ARRIVE = sound(
    "boss.arrive",
    layer("swell", grains([(0, 14), (1.6, 14), (2.6, 9), (3.8, 0)], hz=(35, 95), fall=(0.3, 1.3), spread=14, rise=0.05), below=190,
          level=[(0, -9), (1.5, -5), (2.1, 0), (2.7, -6), (3.8, -60)], attack=0.02, gain=0),
    layer("growl", grains([(0, 20), (1.6, 22), (2.6, 12), (3.8, 0)], hz=(200, 560), fall=(0.12, 0.7), spread=16, rise=0.03), above=200,
          below=[(0, 350), (2.1, 900), (3.8, 300)], level=[(0, -9), (1.5, -5), (2.1, 0), (2.7, -7), (3.8, -60)], attack=0.02, gain=-3),
    layer("flash", noise("pink"), at=1.95, above=180, below=[(0, 1500), (0.25, 500)], attack=0.004, hold=0.03, fall=0.5, gain=-3, drive=3),
    layer("flash2", noise("pink"), at=2.2, above=220, below=[(0, 1700), (0.2, 600)], attack=0.004, hold=0.015, fall=0.4, gain=-6, drive=3),
    layer("flicker", grains([(0, 10), (0.4, 22), (1.2, 6), (1.5, 0)], hz=(300, 1000), fall=(0.03, 0.12), spread=12, rise=0.004), at=1.6,
          below=1500, fall=3.5, gain=-7),
    heard="r", level="big", seconds=3.9, air=-16, drive=3,
    listen_for="Is the unpleasant high sound gone? Is the quick twin still heard to follow the slow one in, now as soft flashes?")

# What every boss but the twins shares. None of the three has thunder's surges, which are the twins', nor a tune of its own: a boss may be
# of stone, iron, amber or shade. What makes them one family is the low stroke on D and the dull skin noise over it.
COME = sound(
    "boss.come",
    layer("stroke", tone([(0, 118), (0.09, note("D2"))]), attack=0.004, hold=0.08, fall=1.1, gain=0, drive=7),
    layer("skin", noise("pink"), around=[(0, 520), (0.2, 240)], q=0.7, below=1600, attack=0.003, hold=0.02, fall=0.4, gain=1, drive=3),
    layer("answer", tone([(0, 104), (0.09, note("D2"))]), at=0.75, attack=0.005, hold=0.1, fall=1.5, gain=1, drive=7),
    layer("skin2", noise("pink"), at=0.75, around=[(0, 640), (0.25, 260)], q=0.7, below=1900, attack=0.003, hold=0.03, fall=0.5, gain=3, drive=3),
    layer("call", tone(note("D3"), "saw"), at=0.8, below=[(0, 260), (0.5, 1100), (1.9, 300)], level=[(0, -24), (0.45, 0), (0.9, -4), (2.0, -60)],
          gain=-3, drive=2),
    layer("fifth", tone(note("A2"), "saw"), at=0.8, below=[(0, 260), (0.6, 800), (1.9, 260)], level=[(0, -24), (0.55, 0), (1.0, -4), (2.0, -60)],
          gain=-4),
    heard="r", level="big", seconds=2.9, air=-16, drive=3,
    listen_for="Something great steps onto the board: two heavy steps, then its call. Does it fit any boss, of stone, iron or shade? Is it told "
               "from boss.arrive, which is the twins' own?")

COME_STEPS = version(
    COME, "steps", call=None, fifth=None,
    listen_for="Against the first take, which calls after its two steps: only the steps. Which one is a boss?")

# The board stands still for 2.4 s and the boss breaks out half way: so it draws in for 1.2 s and bursts at that moment.
PHASE = sound(
    "boss.phase",
    layer("draw", noise("pink"), around=[(0, 240), (1.17, 1500)], q=1.0, below=3200, level=[(0, -26), (0.6, -10), (1.14, 0), (1.19, -60)],
          attack=0.03, gain=-16),
    layer("strain", tone([(0, note("D2")), (0.5, note("D2")), (1.18, note("A2"))], "saw"), below=[(0, 200), (1.17, 1000)],
          level=[(0, -20), (1.14, 0), (1.19, -60)], attack=0.03, gain=-11, drive=3),
    layer("crack", noise("pink"), at=1.2, above=500, below=[(0, 6000), (0.12, 1800)], fall=0.3, gain=1),
    layer("burst", noise(CLAP), at=1.2, below=[(0, 4500), (0.5, 420)], attack=0.003, hold=0.07, fall=0.8, gain=2, drive=5),
    layer("low", tone([(0, 125), (0.1, note("D2"))]), at=1.2, attack=0.004, hold=0.12, fall=0.9, gain=-1, drive=7),
    layer("shards", grains([(0, 70), (0.3, 30), (0.9, 5), (1.1, 0)], hz=(420, 1800), fall=(0.01, 0.05), spread=16), at=1.24, below=2600, fall=3.0,
          gain=-7),
    heard="r", level="big", seconds=2.4, air=-17, drive=3,
    listen_for="The board stands still: is a breath drawn, and does the boss then burst out? In the game the burst falls on the moment it is seen.")

# The blow first: the body may be gone before the tail is.
DOWN = sound(
    "boss.down",
    layer("crack", noise("pink"), above=450, below=[(0, 5200), (0.08, 1400)], fall=0.1, gain=-7),
    layer("blow", noise(CLAP), below=[(0, 3000), (0.6, 220)], attack=0.003, hold=0.06, fall=0.8, gain=0, drive=4),
    layer("low", tone([(0, 130), (0.12, note("D2")), (1.4, note("A1"))]), attack=0.004, hold=0.15, fall=1.7, gain=-1, drive=7),
    layer("sinks", tone([(0, note("D3")), (0.35, note("D3")), (1.6, note("A2"))], "saw"), at=0.12, below=[(0, 900), (1.6, 200)],
          level=[(0, -14), (0.15, 0), (0.7, -5), (1.9, -60)], gain=-9),
    layer("falls", grains([(0, 40), (0.35, 55), (0.9, 20), (1.7, 3), (1.9, 0)], hz=(180, 900), fall=(0.03, 0.16), spread=16, rise=0.004), at=0.18,
          below=1500, fall=4.5, gain=-6),
    layer("ground", noise("brown"), at=0.62, above=45, below=170, attack=0.012, hold=0.06, fall=0.8, gain=-3, drive=6),
    heard="r", level="big", seconds=2.8, air=-15, drive=3,
    listen_for="Is this the end of something far greater than en.death.big, the blow first and the falling after it? Does it fit every boss?")

SOUNDS = [THUNDER_CLAP, THUNDER_CLAP_HEAVIER, TWIN_FALLS, BOND_COUNT, REBORN, SPRINT, ARRIVE, COME, COME_STEPS, PHASE, DOWN]
