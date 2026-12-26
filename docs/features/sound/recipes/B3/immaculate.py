"""The Immaculate, a healer of white porcelain that never strikes: glazed porcelain, short and dry; clear water; petals; the slow beat of
large soft wings. No bell and no shard: its porcelain is a thick bowl, duller than glass, and stops at once."""
from kernel import grains, layer, noise, note, sound, strike, tone
from model import part, shot

BOWL = (1, 1.52, 2.18, 2.74, 3.61)
D3, F3, A3, D4, F4, A4, D5 = (note(name) for name in ("D3", "F3", "A3", "D4", "F4", "A4", "D5"))

WINGS = ("TrackType: SFX. One long soft rush of air through large feathers, it swells slowly and fades away again, like a big fan of feathers "
         "drawn through the air. Close dry recording, breathy, smooth and quiet.")
WATER = ("TrackType: SFX. A little clear water is poured from a jug over a porcelain bowl and trickles off. Close dry recording, soft, short, fast decay.")
PETALS = ("TrackType: SFX. Many large soft flower petals rustle and swirl together in a gentle draught of air. Close dry recording, quiet, soft.")
BURST = ("TrackType: SFX. A huge thick porcelain vase bursts apart, one deep dull ceramic crash and heavy pieces scatter on the floor. Close dry "
         "recording, short.")
RAIN = ("TrackType: SFX. Countless soft petals and light feathers rain down on the ground for a long time, a gentle dense patter that slowly thins "
        "out. Close dry recording, quiet.")


def tap(name, at, gain=0.0, hz=D4, fall=0.15):
    """One soft dry tap on a glazed bowl."""
    return [layer(f"{name} glaze", strike(hz * 1.02, BOWL, hard=0.48, damp=0.9), at=at, above=200, below=3000, attack=0.002, hold=0.004, fall=fall, gain=gain),
            layer(f"{name} bowl", tone([(0, hz * 0.56), (0.05, hz * 0.5)]), at=at + 0.002, attack=0.004, hold=0.012, fall=fall * 1.3, gain=gain - 3, drive=3),
            layer(f"{name} touch", noise("pink"), at=at, above=500, below=2200, attack=0.002, fall=0.02, gain=gain - 9)]


def wing(name, at, gain, seconds=0.9, high=620):
    """One slow beat of a large soft wing: air, with the feathers in it."""
    way = [(0, -30), (seconds * 0.4, 0), (seconds * 0.6, -4), (seconds, -60)]
    return [layer(f"{name} air", noise("pink"), at=at, around=[(0, 210), (seconds * 0.42, high), (seconds, 240)], q=0.8, below=1700, level=way, attack=0.02, gain=gain),
            layer(f"{name} feathers", grains([(0, 30), (seconds * 0.45, 110), (seconds, 20)], hz=(500, 1500), fall=(0.02, 0.06), spread=10, rise=0.008), at=at,
                  below=1900, level=way, attack=0.03, gain=gain - 8)]


def petals(name, at, gain, times, hzs):
    """Petals of porcelain, one after another, each a small dull touch of glaze on glaze."""
    return [part for i, after in enumerate(times) for part in tap(f"{name} {i + 1}", at + after, gain - 0.6 * i, hzs[i % len(hzs)], 0.1)]


def gold(name, at, gain, hzs, seconds, swell=0.12):
    """What mends it: a warm held sound with no stroke in it."""
    return [layer(f"{name} gold {i + 1}", tone(hz, "triangle"), at=at + 0.04 * i, below=1600, attack=swell, hold=seconds * 0.2, fall=seconds, gain=gain - 2 * i)
            for i, hz in enumerate(hzs)]


ARRIVE = shot(
    "boss.immaculate.arrive", WINGS, 3.1, heard="r", level="big", rendered=5, unlined=True, reach=1.0, attack=0.02, fade=0.5, above=150, below=2200, seeds=(3,),
    added=sound("boss.immaculate.arrive.tap", *wing("unfolds", 0, -7, 1.9, 480), *tap("bowl", 0.9, 0, D4, 0.3), *gold("calm", 1.0, -17, (A3, D4), 1.7, 0.3),
                heard="r", level="big", seconds=3.0, air=-17),
    adds="the air under the wings, one tap on a glazed bowl and a soft A and D that stay after it", over=5,
    listen_for="Something pure comes and does not notice you: do you hear large wings open once and one dry tap on porcelain? Is the calm of it a threat?")

WASH = shot(
    "boss.immaculate.wash", WATER, 0.8, heard="f", level="many", rendered=3, unlined=True, reach=0.06, attack=0.008, fade=0.6, below=3400, seeds=(1, 2, 3), standing={"LONG": "its row gives the length"},
    added=sound("boss.immaculate.wash.petal", *tap("petal", 0.03, 0, A3, 0.12),
                layer("falls", noise("pink"), at=0.18, around=[(0, 900), (0.35, 420)], q=1.0, below=1800, attack=0.06, hold=0.05, fall=0.35, gain=-8),
                heard="f", level="many", seconds=0.6, air=-20),
    adds="a soft touch of glaze and a petal that sinks", over=-5,
    listen_for="Clear water over porcelain, every four seconds: is it the calm beat of this fight, and does it tire? Beside heals: is it told at once?")

# Everything in it climbs, and it is cut where the crack closes: no major third and no bright top, or it would be good news.
DRAWS = sound(
    "boss.immaculate.draws",
    *[layer(f"water {i + 1}", grains([(0, 50), (0.35, 75), (end, last)], hz=(low, low * 1.5), fall=(0.03, 0.08), spread=9, tonal=0.8, rise=0.004), at=0.2 * i, below=2600,
            level=[(0, -60), (0.012, -3), (0.18, 0), (end, -12 if last == 0 else 0), (end + 0.01, -60)], attack=0.02, gain=(-9, -8, -5, -1)[i])
      for i, (low, end, last) in enumerate(((330, 0.7, 0), (470, 0.6, 0), (680, 0.5, 0), (940, 0.59, 75)))],
    layer("rises", noise("pink"), around=[(0, 260), (1.0, 1500), (1.2, 1500)], q=1.2, below=2600, level=[(0, -9), (0.3, -8), (1.0, 0), (1.2, 0)], gain=-2),
    layer("draws", tone([(0, D3), (0.3, D3), (1.0, F3 * 2), (1.2, F3 * 2)], "triangle"), above=100, below=1500, level=[(0, -7), (0.3, -7), (1.0, 0), (1.2, 0)], gain=1, drive=3),
    # Its height lies under the crack of heals by as much as when the two were one sound.
    heard="f", level=("L200", -16), loop=1.2, air=None, drive=2,
    standing={name: "a wind-up: it is cut at its height, before it could come round" for name in ("SEAM CLICK", "SEAM CHANGE")},
    listen_for="Heard from the moment the lotus folds shut: does water rise with the rings, and do you know that you still have a moment to stop it?")

HEALS = sound(
    "boss.immaculate.heals",
    *tap("whole", 0, 3, D4, 0.22), *tap("and sealed", 0.08, -1, F4, 0.18),
    *gold("stays", 0.01, -7, (D3, F3), 0.45, 0.03),
    heard="f", level="signal", seconds=0.68, variants=2, air=-19, drive=2, vary=dict(pitch=0, gain=2, time=5, colour=10),
    standing={"LOUD": "its row gives the level: the one the player must notice"},
    listen_for="Right after boss.immaculate.draws: does the crack close in the moment the heal lands? Is it heard as your mistake, and never as good news?")

OPENS = sound(
    "boss.immaculate.opens",
    *tap("ring", 0, 3, D3 * 1.5, 0.2), layer("ring low", tone([(0, 130), (0.05, 88)]), attack=0.004, hold=0.02, fall=0.16, gain=-4, drive=5),
    *petals("petal", 0.09, 2, (0, 0.075, 0.155, 0.24, 0.33, 0.43, 0.54), (A3, D4, F4, A4)),
    *wing("arms", 0.12, 1, 1.4, 760),
    *gold("ring", 0.3, -17, (A3, F4), 0.8, 0.25),
    heard="r", level="big", seconds=1.75, air=-17, drive=2,
    listen_for="Another ring of petals and another pair of arms open: is it larger and purer than before, and is it porcelain and feathers, or a soft organ chord?")

LAST = sound(
    "boss.immaculate.last",
    *[part for i, (at, gain) in enumerate(((0, -13), (0.3, -14), (0.52, -14), (0.7, -13), (0.84, -13), (0.95, -12), (1.04, -12)))
      for part in tap(f"closes {i + 1}", at, gain, (A4, F4, D4, A3)[i % 4], 0.1)],
    layer("draws in", noise("pink"), around=[(0, 700), (1.15, 260)], q=0.9, below=1600, level=[(0, -24), (0.7, -5), (1.08, 0), (1.17, -60)], attack=0.03, gain=-11),
    layer("held", tone(D3, "triangle"), below=700, level=[(0, -24), (1.05, 0), (1.17, -60)], attack=0.03, gain=-13),
    *tap("open", 1.2, 4, D3 * 1.5, 0.45), layer("open low", tone([(0, 125), (0.09, D3 / 2)]), at=1.2, attack=0.004, hold=0.08, fall=0.8, gain=3, drive=7),
    *petals("all", 1.26, -1, (0, 0.05, 0.1, 0.155, 0.21, 0.27, 0.34, 0.42, 0.51), (A3, D4, F4, A4, D5)),
    *wing("all arms", 1.2, -7, 1.1, 760),
    *gold("all", 1.21, -2, (D3, A3, D4, F4), 1.0, 0.12),
    heard="r", level="big", seconds=2.4, air=-17, drive=3,
    listen_for="The board stands still: do all its petals close and then all of them open, for good? Is the closing heard at all? Is it the same thing as opens, only larger and in gold?")

FALL = shot(
    "boss.immaculate.fall", PETALS, 0.95, heard="r", level="big", rendered=4, unlined=True, reach=0.8, attack=0.01, fade=0.08, below=2400, seeds=(2,),
    parts=[part("bursts", BURST, 0.62, at=0.89, over=11, rendered=3, seeds=(2,), reach=0.015, fade=0.6, below=3000),
           part("rains", RAIN, 3.9, at=1.0, over=4, rendered=6, seeds=(2,), reach=0.5, attack=1.5, fade=0.4, above=150, below=2800)],
    added=sound("boss.immaculate.fall.home",
                *tap("struck", 0, -9, A3, 0.15),
                layer("home", noise("pink"), around=[(0, 420), (0.86, 1300)], q=0.9, below=2200, level=[(0, -20), (0.8, 0), (0.88, -60)], attack=0.01, gain=-10),
                layer("bowl", strike(D3, BOWL, hard=0.6), at=0.9, below=2400, attack=0.002, hold=0.02, fall=0.5, gain=2, drive=4),
                layer("low", tone([(0, 125), (0.1, D3 / 2)]), at=0.9, attack=0.004, hold=0.08, fall=0.9, gain=1, drive=7),
                layer("patter", grains([(0, 70), (0.5, 45), (1.5, 22), (2.8, 8), (3.4, 2)], hz=(380, 1500), fall=(0.02, 0.06), spread=12, rise=0.006), at=1.05, below=2000,
                      level=[(0, -12), (0.3, 0), (1.5, -5), (3.4, -16), (3.5, -60)], attack=0.05, gain=-9),
                *gold("lets go", 1.0, -13, (A3, D3), 2.4, 0.3),
                *[part for i, (at, gain, hz) in enumerate(((1.5, -12, D4), (1.95, -14, A3), (2.6, -16, F4), (3.4, -19, D4))) for part in tap(f"petal {i + 1}", at, gain, hz, 0.1)],
                heard="r", level="big", seconds=4.6, air=-16, drive=2),
    adds="the draught that brings them home, the bowl's own burst at 0.9 s, a fifth that lets go, and petals that patter ever more thinly", over=11,
    listen_for="Every petal comes home, the porcelain bursts into petals, and they rain for a long while: is it petals more than shards? Is it gentle at its end?")

SOUNDS = [DRAWS, HEALS, OPENS, LAST]
CUES = [ARRIVE, WASH, FALL]
