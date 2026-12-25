"""What lasts: a spell being aimed, a tower's stream and shadow, the ground's zones and the states of either side.

Two families, told apart by what they are made of. What holds the player's towers has no note and stays dull: the jam is broken
into pieces, the blind is whole. What helps the enemies is their own voice (en.call: a saw in a small round mouth) held on F."""
import numpy as np

from kernel import arc, grains, layer, noise, note, rng, sound, tone, version, wander


def flutter(name, seconds, rate, low, high=0.0, stray=0.4, open=0.5):
    """Points of a level that beats about `rate` times a second from `high` down to `low` and ends as it began. Each beat is up to
    `stray` longer or shorter than the middle one, as a share of it."""
    chance, count = rng("flutter", name), round(seconds * rate)
    edges = np.concatenate([[0], np.cumsum(chance.uniform(1 - stray, 1 + stray, count))])
    edges *= seconds / edges[-1]
    points = []
    for here, there in zip(edges, edges[1:]):
        points += [(here, low), (here + (there - here) * open * 0.6, high - chance.uniform(0, 4)), (here + (there - here) * open, high - 4)]
    return [*points, (seconds, low)]


def held(name, spread=0.004, hold=(0.4, 1.6)):
    """A note that is carried and not switched on: its pitch strays by a few cents."""
    return wander(note(name) * (1 - spread), note(name) * (1 + spread), hold)


# One rise over its two seconds, let go in the last tenth: the shot that follows at once finds nothing over it.
AIM = sound(
    "sp.longshot.aim",
    layer("breath", noise("pink"), around=[(0, 420), (1.85, 1250), (2, 420)], q=1.6, below=2600,
          level=[(0, -17), (0.5, -10), (1.3, -5), (1.86, 0), (2, -17)], gain=0),
    layer("strain", tone([(0, note("D3")), (1.86, note("A3")), (2, note("D3"))], "triangle"),
          level=[(0, -20), (0.8, -9), (1.86, 0), (1.95, -20), (2, -20)], gain=-6),
    layer("cord", grains([(0, 14), (1.2, 40), (1.85, 110), (1.9, 0), (2, 0)], hz=(420, 1100), fall=(0.006, 0.016), spread=10), below=1700,
          gain=-11),
    heard="r", level="loop", loop=2.0, air=-20,
    listen_for="Just before sp.longshot.shot: is a breath held and does it tighten? Does it stop in time for the shot?")

# Three rises, each a third of the loop behind the last and silent where it starts again: together they never stop rising.
def rising(name, late):
    bell = [(0, -60), (0.5, -7), (1, 0), (1.5, -7), (2, -60)]
    return [layer(f"breath{name}", noise("pink"), around=[(0, 300), (2, 1500)], q=1.6, below=2600, at=late, level=bell, gain=0),
            layer(f"strain{name}", tone([(0, note("D3")), (2, note("D4"))], "triangle"), at=late, level=bell, gain=-6)]


AIM_ENDLESS = version(sound(
    "sp.longshot.aim", *rising("1", 0.0), *rising("2", 2 / 3), *rising("3", 4 / 3),
    heard="r", level="loop", loop=2.0, air=-20,
    listen_for="Against the first take, which rises once and lets go: this one rises without an end. Which one is an aim?"), "endless")

# The flame's stream with its warmth taken out: less under 200 Hz, a cold band over it, and a push twice a second.
PULSE = [(0.5 * i + at, db) for i in range(8) for at, db in ((0, -7), (0.09, 0), (0.22, -1.5), (0.42, -7))] + [(4.0, -7)]
FROST = sound(
    "loop.scorcher.frost",
    layer("stream", noise("pink"), above=110, below=wander(420, 700, (0.2, 0.9)), level=PULSE, gain=0),
    layer("cold", noise("pink"), around=wander(1300, 2100, (0.2, 0.8)), q=1.1, below=3600, level=PULSE, gain=-5),
    layer("rush", noise("pink"), above=200, below=1500, level=wander(-5, 2, (0.1, 0.7)), gain=-7),
    layer("rime", grains(wander(30, 110, (0.2, 0.9)), hz=(1500, 3600), fall=(0.004, 0.012), spread=16), below=4200, gain=-15),
    heard="f", level="loop", loop=4.0, air=-20,
    start=(0.6, [layer("gasp", noise("pink"), around=[(0, 500), (0.12, 1900), (0.4, 1100)], q=0.9, below=3600,
                       level=[(0, -30), (0.09, 0), (0.2, -8), (0.55, -60)], attack=0.006, gain=7)]),
    end=(0.8, [layer("settle", grains([(0, 160), (0.3, 60), (0.6, 0)], hz=(1400, 3200), fall=(0.004, 0.012), spread=16), below=3800,
                     fall=1.0, gain=-8)]),
    standing={"PULSE": "its row asks for a stream that pulses twice a second"},
    listen_for="Beside tw.scorcher.flame: the same tower, now cold? Does its pulse push, or does it tire after a minute?")

# One turn a loop: the shadow is near once, at its middle, and far where the loop joins.
def turn(far, near=0):
    return [(0, far), (1.2, far + (near - far) * 0.3), (2.5, near), (3.8, far + (near - far) * 0.3), (5, far)]


SUNDIAL = sound(
    "loop.sundial",
    layer("stone", noise("pink"), above=90, around=[(0, 150), (2.5, 420), (5, 150)], q=1.0, level=turn(-6), gain=0),
    layer("shade", tone(held("A2"), "triangle"), level=turn(-5), gain=-3),
    layer("sand", grains([(0, 30), (2.5, 130), (5, 30)], hz=(350, 1100), fall=(0.006, 0.02), spread=16), below=1300, level=turn(-7),
          gain=-13),
    heard="n", level="loop", loop=5.0, air=-20,
    listen_for="Is something large turning slowly, once each time round? Over tw.obelisk.field, the same stone's: one tower, or a muddle?")

ZONE_FROST = sound(
    "loop.zone.frost",
    layer("shimmer", grains(wander(70, 170, (0.3, 1.4)), hz=(1700, 3600), fall=(0.01, 0.04), spread=18, tonal=0.25, rise=0.004), above=900, below=4200,
          gain=0),
    layer("glaze", noise("pink"), above=900, around=wander(1700, 2700, (0.5, 1.8)), q=2.0, below=4200, level=wander(-7, 1, (0.4, 1.7)), gain=-3),
    layer("light", tone(held("A5", 0.006, (0.2, 0.9))), level=wander(-14, 0, (0.3, 1.2)), gain=-20),
    layer("light2", tone(held("E6", 0.006, (0.2, 0.9))), level=wander(-14, 0, (0.3, 1.0)), gain=-22),
    heard="n", level="loop", loop=6.3, air=-18,
    standing={"LONE BAND": "874 Hz is the light, a quiet A5 that is meant, 22 dB under the whole; 245 and 491 Hz are chance, 42 dB and more under it: "
                           "no layer has a tone there, and plain noise of this length raises the flag in 12 of 60 draws"},
    listen_for="Is it ice lying there, thin and cold? Under amb.rain: is it told from the rain? Is it ever sharp?")

# E and F, a half step apart and each straying on its own, rub without a beat that comes round. What is under them is a square, as
# it has no partial on E3 that would beat with the first. The rub's pitch has a name of its own for another draw: at this length
# the first one held it at one distance for so long that the two did beat.
FALLOUT = sound(
    "loop.zone.fallout",
    layer("sick", tone(wander(note("E3") * 0.975, note("E3") * 1.012, (0.35, 1.3)), "triangle"), level=wander(-4, 1, (0.6, 2.6)), gain=0),
    layer("rub", tone(wander(note("F3") * 0.985, note("F3") * 1.03, (0.4, 1.7), "rub"), "triangle"), level=wander(-7, 1, (0.6, 2.4)), gain=-3),
    layer("under", tone(wander(note("E2") * 0.98, note("E2") * 1.01, (0.5, 1.6)), "square"), below=wander(160, 420, (0.6, 2.3)), gain=-7),
    layer("seep", noise("pink"), around=wander(330, 800, (0.4, 1.7)), q=2.0, level=wander(-7, 0, (0.3, 1.2)), gain=-6),
    heard="n", level="loop", loop=7.3, air=-20,
    listen_for="Is it ground that makes one unwell, low and wavering? Does it clash with the music more than a sick thing should?")

def surges(name, seconds, count, low, high, stray=0.3, uneven=0.0, ratio=False):
    """Points of `count` waves in `seconds`, each up to `stray` longer or shorter than the middle one and reaching up to `uneven` of the
    way less high (a list says how much less for each wave), that end as they began. Calls of one name move together: a level in dB, or with `ratio` a cutoff in Hz."""
    chance = rng("surges", name)
    edges = np.concatenate([[0], np.cumsum(chance.uniform(1 - stray, 1 + stray, count))]) * seconds
    edges /= edges[-1] / seconds
    into, back = (np.log, np.exp) if ratio else (float, float)
    points = []
    for wave, (here, there) in enumerate(zip(edges, edges[1:])):
        less, crest = chance.random(), chance.uniform(0.35, 0.5)
        top = 1 - (uneven[wave] if isinstance(uneven, list) else uneven * less)
        for i in range(10):
            way = i / 10
            risen = way / crest if way < crest else (1 - way) / (1 - crest)
            points.append((float(here + way * (there - here)), float(back(into(low) + (into(high) - into(low)) * top * (0.5 - 0.5 * np.cos(np.pi * risen))))))
    return [*points, (float(seconds), float(low))]


JAM_SCHEME = "Do your towers struggle under it, as under boss.thunder.rumble? Is there a wave of power in it? Can it stay while the jammer is near?"

# The owner on the first, which stuttered six times a second: "more power weavy sound, keep one jam sound scheme". The same static and
# buzz, now carried by one long wave after another, each of which opens as it swells and has a weight under it. No
# space on either jam: its three echoes colour steady noise at fixed bands (310, 493, 583 Hz), which LONE BAND then names.
JAM = sound(
    "loop.jam",
    layer("static", noise("pink"), above=160, below=surges("hold", 6, 5, 330, 1500, stray=0.4, uneven=0.3, ratio=True), level=surges("hold", 6, 5, -15, 0, stray=0.4, uneven=0.3),
          gain=-2),
    layer("buzz", arc(wander(48, 80, (0.2, 0.8)), hz=(160, 520), fall=(0.005, 0.014), jitter=0.25, spread=6), above=110,
          below=surges("hold", 6, 5, 260, 1000, stray=0.4, uneven=0.3, ratio=True), level=surges("hold", 6, 5, -17, 0, stray=0.4, uneven=0.3), gain=0, drive=11),
    layer("weight", noise("brown"), above=75, below=210, level=surges("hold", 6, 5, -13, 0, stray=0.4, uneven=0.3), gain=-1, drive=5),
    layer("floor", noise("brown"), above=120, below=300, level=wander(-3, 1, (0.4, 1.4)), gain=-12),
    heard="n", level="loop", loop=6.0, air=None, listen_for=JAM_SCHEME)

# The growl of boss.thunder.rumble as its render measures: no crack, no note, one octave's hill falling 6 to 10 dB an octave, and slow
# surges. Here from code, two thirds of an octave higher, and with a little of the first jam's buzz inside. The surges stand level with
# each other: one that stood out would come round with the loop. The first draws the strongest noise, so its wave is the lower one.
def power(low):
    return surges("power", 6, 5, low, 0, stray=0.5, uneven=[0.08, 0, 0, 0, 0])


JAM_GROWL = version(sound(
    "loop.jam",
    layer("growl", noise({63: -11, 125: -2, 250: 0, 500: -6, 1000: -15, 2000: -26, 4000: -40}), level=power(-22),
          gain=0, drive=4),
    layer("surge", grains(wander(9, 26, (0.4, 1.3)), hz=(110, 420), fall=(0.12, 0.45), spread=12, rise=0.03), below=700,
          level=power(-12), gain=-2, drive=3),
    layer("roll", noise("brown"), above=70, below=170, level=wander(-14, 2, (0.2, 0.7)), gain=-4),
    layer("buzz", arc(wander(60, 110, (0.1, 0.6)), hz=(220, 700), fall=(0.004, 0.01), jitter=0.4, spread=8), above=180, below=900,
          level=power(-18), gain=-9, drive=6),
    heard="n", level="loop", loop=6.0, air=None, listen_for=JAM_SCHEME), "growl")

BLIND = sound(
    "loop.blind",
    layer("veil", noise("pink"), above=130, below=wander(330, 470, (0.7, 2.2)), level=wander(-2, 1, (0.7, 2.2)), gain=0),
    layer("cloth", noise("pink"), around=wander(240, 360, (0.6, 1.8)), q=1.6, level=wander(-3, 1, (0.6, 2)), gain=-4),
    layer("press", noise("brown"), above=70, below=160, level=wander(-3, 1, (0.6, 2)), gain=-5),
    heard="n", level="loop", loop=6.7, air=None,
    standing={"LONE BAND": "chance, 23 dB under the whole: no layer has a tone there, and plain noise of this length raises the flag in 11 of 60 draws"},
    listen_for="Is it a cloth over the towers' eyes, or only more wind? Beside loop.jam: two troubles, or one?")

BLIND_HOLLOW = version(
    BLIND, "hollow", cloth=dict(q=9.0, gain=3), veil=dict(gain=-4),
    listen_for="Against the first take: the same veil with a hollow in it. Is it now told from amb.wind, or has it become a tone?")


def mouth(name, pitch, *, low=430, high=780, **values):
    """The enemies' voice, carried."""
    return layer(name, tone(held(pitch), "saw"), around=wander(low, high, (0.4, 1.6)), q=1.1, below=1700, **values)


# The owner on the first: "too sharp sound, the aura sound is good but put more ezo spirit mend into it". The sharpness lay in the upper
# partials of the voice, which its mouth lifted at 430 to 780 Hz: the tone is now carried by what has few. What mends comes from
# loop.zone.heal, its A and C; the spirit is the falling ghost of tw.burst.soul and sp.hex, slowed until it only drifts.
def drift(name, late, long):
    """A ghost that comes up on A, sinks to F and is gone, once a loop."""
    return layer(name, tone([(0, note("A4")), (long * 0.4, note("A4")), (long * 0.75, note("F4")), (long, note("F4"))]), at=late,
                 level=[(0, -60), (long * 0.25, -4), (long * 0.45, 0), (long * 0.75, -5), (long, -60)], gain=-5)


AURA = sound(
    "loop.enemy.aura",
    mouth("voice", "F3", low=300, high=430, level=wander(-4, 1, (0.6, 2)), gain=-4) | dict(below=700),
    layer("chest", tone(held("F3"), "triangle"), level=wander(-3, 1, (0.6, 2)), gain=0),
    layer("third", tone(held("D4")), level=wander(-14, 0, (0.7, 2.3)), gain=-8),
    layer("mend", tone(held("A3"), "triangle"), level=wander(-10, 0, (0.8, 2.4)), gain=-8),
    layer("mend2", tone(held("C4")), level=wander(-10, 0, (0.8, 2.2)), gain=-10),
    drift("ghost", 0.4, 3.0), drift("ghost2", 3.3, 3.9),
    layer("breath", noise("pink"), around=wander(420, 760, (0.5, 1.9)), q=2.2, below=1100, level=wander(-9, 0, (0.5, 1.8)), gain=-13),
    heard="n", level="loop", loop=7.0, air=-13,
    listen_for="Is the sharpness gone, and is it still the same tone? Beside loop.zone.heal: does a spirit mend here too, but carried and steadier?")

# Two swells of unlike length and height, so that it breathes and does not beat.
SWELL = [(0, -9), (1.17, 0), (1.8, -1), (2.86, -9), (3.82, -2.5), (4.35, -3), (5.3, -9)]
HEAL = sound(
    "loop.zone.heal",
    mouth("voice", "F3", low=380, high=620, level=SWELL, gain=-4),
    layer("root", tone(held("F3"), "triangle"), level=SWELL, gain=0),
    layer("warm", tone(held("A3"), "triangle"), level=SWELL, gain=-3),
    layer("fifth", tone(held("C4")), level=SWELL, gain=-5),
    layer("top", tone(held("F4")), level=wander(-15, 0, (0.5, 1.6)), gain=-12),
    layer("breath", noise("pink"), around=wander(400, 700, (0.5, 1.7)), q=0.9, level=SWELL, gain=-13),
    heard="n", level="loop", loop=5.3, air=-15,
    listen_for="Is it warm, and is it theirs and not yours? Is it told from loop.enemy.aura, which is one tone that does not swell?")

HASTE = sound(
    "loop.zone.haste",
    mouth("voice", "F4", low=700, high=1150, level=flutter("haste", 4.3, 11, -13, stray=0.55), gain=1),
    layer("wings", noise("pink"), above=350, around=wander(900, 1600, (0.2, 0.9)), q=1.0, below=3000, level=flutter("haste", 4.3, 11, -15, stray=0.55), gain=0),
    layer("air", noise("pink"), above=300, below=1800, level=wander(-5, 1, (0.3, 1.2)), gain=-10),
    heard="n", level="loop", loop=4.3, air=-20,
    standing={"PULSE": "its row asks for a quick flutter; each beat is up to 55 % longer or shorter than the middle one"},
    listen_for="Is it light and quick, as small wings? Is it told from loop.jam, which is broken too but dull? Does it tire?")

# The owner on sp.iceshockwave, which was over in two seconds while its ring grew for seven: it starts well, wants to
# sound for as long as the ring grows, and is too like the eagles. So its thump and snow begin it, its swept noise, which is
# what the eagles' wings are made of too, is gone, and what goes on is ice that cracks as it spreads: many small, a few great.
CREEPS = [(0, -4), (0.7, 0), (1.5, -5), (2.3, -1), (3.0, -6), (3.9, 0), (4.6, -5), (5.7, -4)]
ICE_RING = sound(
    "loop.iceshockwave",
    layer("creep", grains(wander(90, 240, (0.2, 0.8)), hz=(900, 3400), fall=(0.004, 0.016), spread=18), above=600, below=4200, level=CREEPS, gain=0),
    layer("cracks", grains(wander(5, 13, (0.3, 1.0)), hz=(320, 1100), fall=(0.03, 0.12), spread=12), below=2200, gain=1, drive=4),
    layer("groan", tone(wander(82, 128, (0.3, 1.1)), fm=(0.5, wander(1.2, 3.2, (0.3, 0.9)))), above=70, below=wander(260, 620, (0.4, 1.2)),
          level=wander(-10, 0, (0.4, 1.3)), gain=-5, drive=4),
    layer("frozen", noise("pink"), above=700, below=2600, level=CREEPS, gain=-12),
    heard="r", level=("I", -24), loop=5.7, air=None,
    start=(1.0, [layer("thump", tone([(0, 230), (0.07, 82)]), attack=0.003, hold=0.03, fall=0.34, gain=14, drive=7),
                 layer("snow", grains([(0, 1000), (0.09, 600), (0.2, 0)], hz=(500, 2400), fall=(0.005, 0.018), spread=14), below=2800, attack=0.003,
                       fall=0.26, gain=13),
                 layer("first", grains([(0, 90), (0.25, 40), (0.7, 8), (0.8, 0)], hz=(420, 1500), fall=(0.02, 0.09), spread=12), at=0.06, below=2600,
                       fall=2.0, gain=9, drive=3)]),
    end=(0.95, [layer("last", grains([(0, 260), (0.3, 90), (0.8, 14), (1.0, 0)], hz=(900, 3000), fall=(0.004, 0.016), spread=16), below=[(0, 3600), (1, 1500)],
                     fall=2.2, gain=2),
               layer("sets", grains([(0, 14), (0.3, 5), (0.5, 0)], hz=(300, 900), fall=(0.04, 0.14), spread=8), below=1600, fall=1.6, gain=1)]),
    listen_for="The start, then the loop for as long as the ring grows, then the end: does ice spread over the whole board? Is it now told from "
               "sp.eagles? Does the loop hold for seven seconds without tiring?")

# The owner on tw.burst.backlash: it must be easy on the ear in numbers, so quieter, less pronounced and
# drawn out, with a start and an end of its own. The kind note that turns now does so once, as
# it starts; what goes on is the sour pair low down, breathing; as it ends the note comes to rest on D.
SOURS = [(0, -3), (0.9, 0), (1.9, -2.5), (2.8, -0.5), (3.7, -3.5), (4.7, -3)]
BACKLASH_LASTS = sound(
    "loop.backlash",
    layer("sour", tone(held("F3", 0.005, (0.3, 1.1)), "triangle"), level=SOURS, attack=0.0, gain=0),
    layer("rub", tone(wander(note("E3") * 0.985, note("E3") * 1.012, (0.4, 1.3))), level=wander(-14, -2, (0.5, 1.6)), gain=-5),
    layer("breath", noise("pink"), around=wander(420, 800, (0.4, 1.3)), q=1.6, below=1500, level=SOURS, gain=-3),
    layer("gnaws", grains(wander(8, 24, (0.3, 0.9)), hz=(260, 800), fall=(0.02, 0.07), spread=14, rise=0.006), below=1300, gain=-9),
    heard="n", level=("I", -31), loop=4.7, air=None,
    start=(0.42, [layer("kind", tone([(0, note("A4")), (0.1, note("A4")), (0.2, note("F4"))], "triangle"), attack=0.02,
                        level=[(0, -5), (0.1, 0), (0.2, -2), (0.4, -60)], gain=4),
                  layer("turns", noise("pink"), at=0.12, around=[(0, 900), (0.15, 420)], q=1.0, attack=0.012, hold=0.02, fall=0.3, gain=0)]),
    end=(0.6, [layer("rests", tone([(0, note("F3")), (0.12, note("F3")), (0.3, note("D3"))], "triangle"), attack=0.03, level=[(0, -4), (0.2, 0), (0.58, -60)],
                     gain=3),
               layer("lets", noise("pink"), around=[(0, 620), (0.4, 300)], q=1.2, attack=0.02, fall=0.6, gain=-3)]),
    listen_for="The start, the loop, the end: a kindness that turns, gnaws on for a while and lets go. Is it quiet enough to stand for half a minute?")

BACKLASH_LASTS_ONE = version(
    BACKLASH_LASTS, "one", rub=None,
    listen_for="The other take holds two notes, this one holds one. Which of them could go on for half a minute under a wave, and is still a kindness "
               "that has turned?")

SOUNDS = [AIM, AIM_ENDLESS, FROST, SUNDIAL, ZONE_FROST, FALLOUT, JAM, JAM_GROWL, BLIND, BLIND_HOLLOW, AURA, HEAL, HASTE, ICE_RING, BACKLASH_LASTS, BACKLASH_LASTS_ONE]
