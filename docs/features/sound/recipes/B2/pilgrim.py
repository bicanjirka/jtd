"""The Pilgrimage: one small warm handbell on a staff, lanterns that knock, a heavy wooden shrine, many feet."""
from kernel import MALLET, grains, layer, noise, rng, sound, strike, tone, version
from model import bed, loop, part, shot

STAFF = ("TrackType: SFX. A thick wooden walking staff is set down once on a hard dirt road, one dull low wooden knock with a little gravel. "
         "Close dry outdoor recording, short.")
LANTERNS = ("TrackType: SFX. Old glass lanterns hanging from a wooden beam sway and knock softly against each other, dull thick glass, tin and "
            "creaking wood. Close dry recording, quiet, slow, warm.")
SHRINE = ("TrackType: SFX. A big heavy wooden chest is dropped on the ground, one deep hollow wooden crash, its thick boards rattle once. Close "
          "dry outdoor recording, low, powerful, short.")
CROWD = ("TrackType: SFX. A large crowd of people runs along a dirt road, a dense mass of hundreds of running footsteps on dry earth, steady and "
         "continuous. Outdoor recording, low, dark.")

BELL = 392  # G4, a fourth over the key's D, which is where the player's ready spells ring
BRONZE = (1, 2.03, 2.91, 4.4)  # a small thick bell: warm, and its top soon gone


def knock(name, at=0.0, gain=0.0):
    """The clapper and the staff's wood, which are heard before the bell."""
    return [layer(f"{name} wood", strike(205, MALLET, hard=0.4), at=at, attack=0.002, hold=0.006, fall=0.13, below=1700, gain=gain - 2),
            layer(f"{name} clapper", noise("pink"), at=at, around=820, q=0.8, below=2300, attack=0.002, hold=0.004, fall=0.05, gain=gain - 4)]


def ring(name, hz=BELL, at=0.0, gain=0.0, fall=0.85, below=2300):
    """The bell itself: a hum with a body an octave under it, no bright top."""
    return [layer(f"{name} bell", strike(hz, BRONZE, hard=0.34, damp=0.8), at=at, attack=0.005, hold=0.01, fall=fall, below=below, gain=gain),
            layer(f"{name} body", tone(hz / 2, "triangle"), at=at, attack=0.008, hold=0.02, fall=fall * 0.6, gain=gain - 8)]


def lantern(name, at, gain, hz=520):
    """Thick lantern glass that is touched."""
    return layer(name, strike(hz, (1, 1.71, 2.55), hard=0.3), at=at, attack=0.002, fall=0.12, below=1800, gain=gain)


def weight(name, at=0.0, gain=0.0, fall=0.5):
    return layer(name, tone([(0, 130), (0.07, 76)]), at=at, attack=0.004, hold=0.04, fall=fall, gain=gain, drive=6)


ARRIVE = shot(
    "boss.pilgrim.arrive", LANTERNS, 3.3, heard="r", level="big", rendered=5, of="boss.pilgrim.lanterns", unlined=True, reach=0.35, fade=0.45,
    attack=0.1, below=2600, drive=9, seeds=(1,),
    parts=[part("staff", STAFF, 0.8, at=0.6, over=9, rendered=3, seeds=(1,), reach=0.01, fade=0.6, of="boss.pilgrim.staff", below=3500),
           part("staff again", STAFF, 0.8, at=2.05, over=0, rendered=3, seeds=(2,), reach=0.01, fade=0.6, of="boss.pilgrim.staff", below=2600)],
    added=sound(
        "boss.pilgrim.arrive.code",
        weight("staff's weight", 0.6, gain=0, fall=0.45), *knock("staff", 0.6, -2),
        layer("road", noise("pink"), around=[(0, 240), (0.58, 460)], q=0.8, below=1200, level=[(0, -24), (0.3, -8), (0.56, 0), (0.9, -14), (1.6, -60)], attack=0.05,
              gain=-14), lantern("sways", 0.29, -17, 430), lantern("sways back", 0.45, -14, 480), *ring("stirs", at=0.72, gain=-10, fall=0.7, below=1500),
        layer("boot", noise("pink"), at=1.32, around=330, q=0.8, below=900, attack=0.01, hold=0.04, fall=0.25, gain=-11),
        weight("staff's weight again", 2.05, gain=-6, fall=0.4), *ring("stirs again", at=2.16, gain=-15, fall=0.7, below=1400),
        heard="r", level="big", seconds=3.2, air=-15),
    adds="the staff's weight at 0.6 s and softer at 2.05 s, and a bell that only stirs on it", over=7,
    listen_for="One staff, a bell that hangs from it, lanterns that knock: is it somebody very old, walking alone, in no doubt?")

MARCH = sound(
    "boss.pilgrim.march",
    *knock("stroke", 0, 0), *ring("stroke", at=0.012, gain=0, fall=2.2), *ring("under", BELL / 2, at=0.012, gain=-5, fall=1.8),
    weight("staff", 0, gain=-2, fall=0.45),
    # Far behind, where the lane begins, it is heard: the same bell with no knock, dull and late.
    *ring("answer", at=1.05, gain=-13, fall=1.5, below=760), *ring("answer again", at=1.27, gain=-18, fall=1.3, below=600),
    layer("road", noise("pink"), at=1.1, around=[(0, 240), (1.4, 420)], q=0.8, below=900, level=[(0, -30), (0.9, 0), (1.8, -60)], attack=0.1, gain=-16),
    heard="r", level="big", seconds=2.98, air=-14, drive=2,
    listen_for="One stroke that is meant, and far behind it the same bell again: is it a small bell with a purpose? Is it heard that somebody answers?")

ONCE = dict(heard="f", level="many", seconds=0.88, variants=6, vary=dict(pitch=28, gain=3, time=8, colour=18), air=-17,
            standing={"LONG": "its row gives the bell 0.9 s", "SPED COPY": "one small bell at six strokes, which differ by their knock and colour"})
TOLL = sound(
    "boss.pilgrim.toll",
    *knock("toll", 0, 0), *ring("toll", at=0.022, gain=-2, fall=0.8, below=1900),
    lantern("lantern", 0.13, -17), **ONCE,
    listen_for="All six in a row, 1.75 s apart, then 0.85 s apart: does it answer and not alarm? Could you hear it a hundred times? Is it told from the "
               "chime of a ready spell?")

TOLL_WOOD = version(
    TOLL, "wood", **{"toll bell": dict(gain=-8, fall=0.55), "toll body": dict(gain=-16), "toll wood": dict(gain=0, above=205), "toll clapper": dict(gain=0)},
    standing=dict(ONCE["standing"], RINGS="the bell that hangs on the staff: its one note is what is left after the knock, a quarter of a second at the most"),
    listen_for="Against the first take, a bell on a staff: here it is more staff than bell. Which one can you hear for a minute without tiring?")

ELITES = sound(
    "boss.pilgrim.elites",
    *knock("stroke", 0, 0), *ring("deep", BELL / 2, at=0.012, gain=0, fall=1.9, below=1500), *ring("small", at=0.012, gain=-7, fall=1.3),
    weight("staff", 0, gain=0, fall=0.5),
    *knock("second", 0.34, -5), *ring("second deep", BELL / 2 * 0.985, at=0.352, gain=-3, fall=1.7, below=1300), weight("second staff", 0.34, gain=-4, fall=0.4),
    heard="r", level="big", seconds=2.35, air=-15, drive=3,
    listen_for="Beside boss.pilgrim.toll and boss.pilgrim.march: the same bell, deeper and doubled? Still a handbell, or a church's?")

BARE = sound(
    "boss.pilgrim.bare",
    layer("pinch", noise("pink"), around=[(0, 900), (0.07, 420)], q=0.9, below=2200, attack=0.003, hold=0.012, fall=0.14, gain=-1),
    layer("smoke", noise("pink"), at=0.05, around=[(0, 700), (0.5, 330)], q=1.1, level=[(0, -8), (0.05, 0), (0.6, -60)], attack=0.02, gain=-9),
    *knock("dead", 0.42, 0), weight("staff", 0.42, gain=-2, fall=0.4),
    layer("dead bell", strike(BELL * 0.944, BRONZE, hard=0.3), at=0.425, attack=0.003, fall=0.13, below=1500, gain=-6),
    layer("hangs", strike(BELL * 0.93, BRONZE, hard=0.2), at=0.78, attack=0.003, fall=0.15, below=1200, gain=-13), lantern("empty lantern", 0.98, -13, 430),
    heard="r", level="signal", seconds=1.5, air=-18, drive=3,
    standing={"RINGS": "the bell as it is struck and does not ring on: a tenth of a second is all it has"},
    listen_for="A flame is pinched out, and then the bell is struck and does not ring: do you know that you can hurt it now?")

LAST = shot(
    "boss.pilgrim.last", LANTERNS, 0.95, heard="r", level="big", rendered=5, of="boss.pilgrim.lanterns", unlined=True, reach=0.9, fade=0.15, attack=0.06,
    below=2600, drive=4, seeds=(2,),
    parts=[part("shrine", SHRINE, 0.62, at=1.2, over=9, rendered=3, seeds=(1,), reach=0.01, fade=0.5, below=3800)],
    added=sound(
        "boss.pilgrim.last.code",
        layer("lean", grains([(0, 14), (0.7, 26), (1.12, 60), (1.18, 0)], hz=(170, 520), fall=(0.015, 0.05), spread=10), below=1000,
              level=[(0, -14), (1.1, 0), (1.18, -60)], gain=-9),
        layer("breath of the crowd", noise("pink"), around=[(0, 220), (1.16, 520)], q=0.8, below=1200, level=[(0, -26), (1.12, 0), (1.18, -60)],
              attack=0.03, gain=-10),
        weight("burden", 1.2, gain=1, fall=0.8), layer("wood", strike(118, MALLET, hard=0.45), at=1.2, attack=0.002, fall=0.35, below=1300, gain=-1),
        *ring("shaken", at=1.24, gain=-8, fall=0.9, below=1700),
        layer("hood", noise("pink"), at=1.42, around=[(0, 380), (0.2, 720), (0.6, 300)], q=0.8, below=1700, level=[(0, -20), (0.16, 0), (0.6, -60)],
              attack=0.02, gain=-10),
        heard="r", level="big", seconds=2.38, air=-16, drive=2),
    adds="wood that leans, the burden's weight at 1.2 s, the bell that is shaken by it and the hood's cloth", over=8,
    listen_for="A shrine of wood that is let fall at 1.2 s: is the walk over? Beside boss.minotaur.last: no chain and no beast?")


def swinging():
    """The bell on a staff that runs: strokes at no beat, some of them doubled."""
    chance = rng("boss.pilgrim.runs", "swing")
    for i, at in enumerate((0.21, 0.74, 1.0, 1.66, 2.31, 2.55, 3.2, 3.92, 4.13, 4.77, 5.46, 5.71)):
        gain = chance.uniform(-7, 0)
        yield from (*knock(f"swing {i}", at, gain - 1), *ring(f"swing {i}", BELL * chance.uniform(0.985, 1.015), at=at + 0.01, gain=gain, fall=0.6, below=1700))


def runners(i, seed, turned):
    return bed(f"runners {i}", CROWD, 6.2, over=(0, 0, -1, -1)[i], above=130, cross=1.2, seeds=(seed,), of="boss.pilgrim.runs", below=(2200, 1500, 1100, 1500)[i],
               tamed=(0.05, 5), turned=turned)


RUNS = loop(
    "boss.pilgrim.runs", CROWD, 6.2, heard="r", level="loop", cross=1.2, unlined=True, seeds=(1,), above=130, below=2200, tamed=(0.05, 5),
    # However many the words asked for, a render held one runner: so five runs lie over each other, each begun elsewhere.
    parts=[runners(i, seed, turned) for i, (seed, turned) in enumerate(((2, 0.7), (3, 1.9), (4, 3.1), (5, 4.6)))],
    added=sound("boss.pilgrim.runs.code", *swinging(),
                layer("many more", grains(48, hz=(170, 620), fall=(0.03, 0.08), spread=14, rise=0.003), below=1100, gain=-6), heard="r", level="loop", loop=6.2, air=-18),
    adds="the bell, swung by the run twelve times a round at no beat, and a low patter of more feet", over=3,
    standing={"PULSE": "feet that run: the steps of five runners, 7 a second",
              "LONE BAND": "96 Hz, under the high-pass at 130 Hz: under 200 Hz lie 6% of the energy"},
    listen_for="Many feet and a bell that nobody rings: do you hear the bell in it, and is it the same three strokes each round?")

FALL = shot(
    "boss.pilgrim.fall", CROWD, 0.17, heard="r", level="big", rendered=10, of="boss.pilgrim.runs", unlined=True, reach=0.08, fade=0.35, attack=0.01,
    below=2000, drive=4, seeds=(1,),
    parts=[part("falls", SHRINE, 0.7, at=0.1, over=2, rendered=3, seeds=(2,), reach=0.01, fade=0.6, of="boss.pilgrim.last.shrine", below=2200),
           part("lanterns", LANTERNS, 2.6, at=0.9, over=-9, rendered=5, seeds=(3,), reach=0.4, fade=0.6, attack=0.3, of="boss.pilgrim.lanterns",
                below=1800)],
    added=sound(
        "boss.pilgrim.fall.code",
        layer("all the feet", grains([(0, 90), (0.08, 40), (0.1, 0)], hz=(200, 700), fall=(0.02, 0.05), spread=8), below=1300, fall=2, gain=-5),
        weight("ground", 0.1, gain=0, fall=0.6), *knock("bell down", 0.1, 0),
        layer("dead bell", strike(BELL * 0.944, BRONZE, hard=0.32), at=0.1, attack=0.002, fall=0.2, below=1600, gain=-1),
        layer("rolls", strike(BELL * 0.93, BRONZE, hard=0.2), at=0.47, attack=0.003, fall=0.13, below=1200, gain=-12),
        # The lanterns go up: warm, low, each a little higher and softer than the one before.
        *[layer(f"rises {i}", tone([(0, hz * 0.97), (1.0, hz)], "triangle"), at=at, level=[(0, -30), (0.5, 0), (0.9, -5), (1.9, -60)], attack=0.05,
                below=900, gain=gain)
          for i, (at, hz, gain) in enumerate(((0.8, 146.8, -10), (1.3, 220, -12), (1.9, 293.7, -15), (2.6, 440, -21)))],
        layer("air", noise("pink"), at=0.7, around=[(0, 260), (3.4, 620)], q=0.8, below=1100, level=[(0, -24), (1.2, 0), (3.6, -60)], attack=0.2, gain=-15),
        heard="r", level="big", seconds=4.7, air=-14, drive=2),
    adds="the bell that strikes the ground at 0.1 s and does not ring, and four warm notes on D and A that rise", over=5,
    standing={"RINGS": "the lanterns that rise, soft notes that are meant to stay"},
    listen_for="The feet stop, the bell is down and does not ring on, and lanterns rise: is it sorrow and not victory?")

SOUNDS = [MARCH, TOLL, TOLL_WOOD, ELITES, BARE]
CUES = [ARRIVE, LAST, RUNS, FALL]
