"""The towers' shots and hits."""
from kernel import arc, grains, impulse, layer, noise, note, sound, strike, tone, version, wander

# The owner on round 1: "deeper sound, or make it quieter". It is both: an octave lower and 2 dB down.
SPLASH = sound(
    "tw.burst.splash",
    layer("crack", noise("pink"), above=500, below=2200, attack=0.002, fall=0.016, gain=-13),
    layer("body", noise("pink"), around=[(0, 520), (0.1, 290)], q=0.8, below=1500, attack=0.003, hold=0.01, fall=0.16, gain=0),
    layer("stone", strike(225, hard=0.4), attack=0.003, hold=0.01, fall=0.13, gain=-5),
    layer("low", tone(98), attack=0.004, hold=0.015, fall=0.15, gain=-3, drive=6),
    layer("chips", grains([(0, 160), (0.18, 30)], hz=(600, 1900), fall=(0.007, 0.022), spread=16), below=2500, at=0.025, fall=0.24,
          gain=-14),
    heard="m", level="many", trim=-2, seconds=0.25, variants=5, air=-20, drive=4,
    vary=dict(pitch=120, gain=2, time=18, colour=18),
    listen_for="Against round 1: is it deep enough now, and is it still a stone that breaks? Do eight in a row tire?")

# The owner dropped round 1's throw, then asked for every tower to have a shot and a hit. An octave and more lower than that one,
# without its air, and 6 dB down: it is heard with every stone.
def throw(id, *more, **values):
    return sound(
        id,
        layer("whoosh", noise("pink"), around=[(0, 190), (0.08, 430), (0.18, 220)], q=0.8, below=900,
              level=[(0, -20), (0.07, 0), (0.1, -3), (0.19, -60)], attack=0.008, gain=0),
        layer("hand", noise("brown"), above=110, below=300, attack=0.006, fall=0.08, gain=-6),
        *more,
        heard="m", level=("L200", -30), seconds=0.235, variants=4, air=-22, vary=dict(gain=2, time=8, colour=20), **values)


THROW = throw("tw.burst.throw", listen_for="Is it soft enough to stay, many at once? With tw.burst.splash after it: one stone?")

THROW_STORMCALLER = throw(
    "tw.burst.throw.stormcaller",
    layer("static", arc([(0, 60), (0.09, 130), (0.18, 60)], hz=(350, 1000), fall=(0.003, 0.008), jitter=0.6, spread=10), above=280, below=1800,
          level=[(0, -14), (0.08, 0), (0.19, -60)], attack=0.004, gain=-6, drive=3),
    listen_for="Against tw.burst.throw: is there a little electricity on the stone, and no more than that?")

THROW_HEXER = throw(
    "tw.burst.throw.hexer",
    layer("whisper", noise("pink"), around=[(0, 900), (0.18, 480)], q=3, level=[(0, -14), (0.07, 0), (0.19, -60)], attack=0.012, gain=-8),
    layer("hollow", tone([(0, note("F3")), (0.18, note("D3"))], "triangle"), level=[(0, -14), (0.07, 0), (0.19, -60)], attack=0.012, gain=-5),
    listen_for="Against tw.burst.throw: is there something cursed on the stone, and no more than that?")

# Round 2's shot, not in SOUNDS: the owner heard a very good hit that armour absorbs in it, and no shot. Kept for such a cue.
SNIPER_ABSORBED = sound(
    "tw.sniper.shot",
    layer("snap", impulse(800), hold=0.001, fall=0.01, gain=-6),
    layer("crack", noise("pink"), above=300, below=[(0, 3800), (0.03, 1200)], attack=0.001, hold=0.004, fall=0.06, gain=-3, drive=4),
    layer("body", noise("pink"), around=[(0, 380), (0.07, 190)], q=0.8, below=1800, attack=0.0015, hold=0.022, fall=0.16, gain=0, drive=6),
    layer("low", tone([(0, 125), (0.09, 72)]), attack=0.003, hold=0.015, fall=0.17, gain=-3, drive=6),
    layer("air", noise("pink"), above=200, below=[(0, 1800), (0.3, 450)], at=0.012, attack=0.01, fall=0.5, gain=-17),
    heard="f", level="few", seconds=0.39, variants=4, air=-16, drive=6, vary=dict(pitch=70, gain=1.5, time=12, colour=18),
    listen_for="Against round 1: is it deep enough, and still one aimed shot and no blast? Is it told from the Mortar's launch?")

# The owner on round 2: "it does not evoke hit"; on round 1: "deeper sound". So a clear front, then the weight a moment after it.
SNIPER = sound(
    "tw.sniper.shot",
    layer("snap", impulse(1100), hold=0.001, fall=0.01, gain=1),
    layer("crack", noise("pink"), above=350, below=[(0, 5500), (0.02, 2200), (0.06, 900)], attack=0.0006, hold=0.006, fall=0.05, gain=2, drive=5),
    layer("punch", tone([(0, 190), (0.05, 82), (0.2, 60)]), at=0.006, attack=0.003, hold=0.035, fall=0.24, gain=0, drive=7),
    layer("body", noise("pink"), around=[(0, 300), (0.1, 150)], q=0.8, below=900, at=0.006, attack=0.003, hold=0.02, fall=0.2, gain=-3, drive=5),
    layer("air", noise("pink"), above=150, below=[(0, 1500), (0.3, 350)], at=0.02, attack=0.015, fall=0.55, gain=-16),
    heard="f", level="few", seconds=0.39, variants=4, air=-17, drive=4, vary=dict(pitch=70, gain=1.5, time=12, colour=16),
    listen_for="Is it a shot now, a crack and then its weight, and deep enough? Is its front ever too sharp, eight in a row?")

# Octaves after recorded blasts: loudest at 125 to 500 Hz, 2 kHz about 12 dB under. They fall 10 dB in a tenth of a second.
BLAST = {32: -20, 63: -10, 125: -2, 250: 0, 500: -2, 1000: -7, 2000: -11, 4000: -16, 8000: -24}

MORTAR_BLAST = sound(
    "tw.mortar.blast",
    layer("front", noise(BLAST), attack=0.002, hold=0.03, fall=0.3, gain=0, drive=6),
    layer("cloud", noise(BLAST), at=0.03, below=[(0, 1500), (0.5, 300)], attack=0.02, hold=0.05, fall=0.95, gain=-8),
    layer("low", noise("brown"), above=45, below=120, attack=0.004, hold=0.06, fall=0.5, gain=-3, drive=6),
    layer("debris", grains([(0, 20), (0.12, 110), (0.35, 60), (0.75, 15)], hz=(350, 2400), fall=(0.012, 0.06), spread=18), at=0.08,
          fall=2.0, gain=-9),
    heard="f", level=("L200", -20), seconds=0.89, variants=4, air=-14, drive=4, vary=dict(pitch=80, gain=2, time=12, colour=18),
    listen_for="Is it a blast, or a drum? Do the falling stones belong to it? What is left of it on the laptop?",
    standing={"LONG": "its brief gives the towers' heaviest sound up to 0.9 s; whether two together turn to mud is asked of the ear"})

MORTAR_BLAST_HEAVIER = version(
    MORTAR_BLAST, "heavier", low=dict(gain=1, fall=0.8), cloud=dict(gain=-5), debris=dict(below=1300),
    listen_for="Against the first take: does it weigh more? Does it turn to mud when two fall together?")

# What is new among the towers' sounds lies 2 dB under its class: deeper and quieter was asked for three times in round 1.
MORTAR_LAUNCH = sound(
    "tw.mortar.launch",
    layer("thump", tone([(0, 150), (0.08, 82)]), attack=0.004, hold=0.02, fall=0.2, gain=0, drive=7),
    layer("tube", noise("pink"), around=[(0, 330), (0.12, 260)], q=2.2, attack=0.004, hold=0.02, fall=0.2, gain=-3),
    layer("mouth", noise("pink"), above=300, below=1300, at=0.012, attack=0.012, hold=0.01, fall=0.16, gain=-12),
    heard="f", level="few", trim=-2, seconds=0.29, variants=3, air=-18, drive=3, vary=dict(pitch=80, gain=1.5, time=12, colour=18),
    listen_for="With tw.mortar.blast after it: does the shell leave a hollow tube? Is it lighter than the blast?")

# The kept blast, its heavier take, grown: two fused shells land as one, then the ground lights up and goes on burning. The owner
# on round 2: 0.2 s of complete silence first, "the moment of peace", and a "stronger beginning inspired by real nuke blast":
# a shock front, the pull back behind it, the same shock thrown back by the ground, and only then the roar.
NUKE = sound(
    "tw.mortar.nuke",
    layer("shock", impulse(95), hold=0.012, fall=0.03, gain=4, drive=8),
    layer("crack", noise("pink"), above=250, below=[(0, 3800), (0.05, 1100)], attack=0.0006, hold=0.02, fall=0.13, gain=1, drive=7),
    layer("front", noise(BLAST), attack=0.001, hold=0.06, fall=0.5, gain=2, drive=7),
    layer("drop", tone([(0, 105), (0.12, 52), (0.9, 34)]), at=0.002, attack=0.003, hold=0.14, fall=1.3, gain=3, drive=8),
    layer("second", noise(BLAST), at=0.11, below=1700, attack=0.002, hold=0.07, fall=0.7, gain=0, drive=6),
    layer("low", noise("brown"), above=38, below=110, attack=0.003, hold=0.25, fall=1.8, gain=1, drive=7),
    layer("cloud", noise(BLAST), at=0.12, below=[(0, 1400), (0.8, 420), (2.2, 170)], attack=0.12, hold=0.35, fall=2.4, gain=-5),
    layer("debris", grains([(0, 20), (0.2, 90), (0.8, 45), (1.8, 8), (2.3, 0)], hz=(250, 1400), fall=(0.015, 0.07), spread=18),
          below=1300, at=0.3, fall=4.0, gain=-13),
    heard="r", level="big", trim=2, lead=0.2, seconds=2.78, air=-13, drive=5,
    standing={"LATE": "the owner asked for 0.2 s of complete silence before the blast; the game's mix holds everything else down with it"},
    listen_for="Is the silence before it felt, and does the blast's beginning now overwhelm? Beside the Thunderclap: are the two "
               "told apart?")

# The owner on round 2: "should sound more freezing and magical, arcane, mysterious", like a mage's frostbolt. Players' words for
# that: the liked one a soft "frosty packed snow", a hit that lands; the disliked one shattering glass. So packed snow over a
# muffled thump, frost creeping on, and a glimmer on D, A and E with no third, bent a little by a second sine.
AERIE_HIT = sound(
    "tw.aerie.hit",
    layer("thump", tone([(0, 260), (0.05, 105)]), attack=0.003, hold=0.012, fall=0.13, gain=0, drive=5),
    layer("snow", grains([(0, 900), (0.05, 500), (0.09, 0)], hz=(600, 2400), fall=(0.004, 0.014), spread=14), below=2800, attack=0.003,
          fall=0.2, gain=-3),
    layer("creep", grains([(0, 40), (0.05, 170), (0.22, 30), (0.3, 0)], hz=(1200, 3000), fall=(0.003, 0.009), spread=16), at=0.05, below=3400,
          fall=0.6, gain=-17),
    layer("glimmer", tone([(0, note("D5") * 1.02), (0.06, note("D5"))], fm=(1.414, [(0, 0.9), (0.2, 0.1)])), at=0.015, attack=0.02, hold=0.03,
          fall=0.33, gain=-9),
    layer("fifth", tone(note("A5")), at=0.03, attack=0.025, hold=0.02, fall=0.32, gain=-13),
    layer("ninth", tone(note("E6")), at=0.05, attack=0.03, hold=0.02, fall=0.28, gain=-17),
    layer("breath", noise("pink"), around=[(0, 1500), (0.2, 600)], q=0.9, at=0.01, attack=0.03, fall=0.3, gain=-15),
    heard="m", level="many", trim=-2, seconds=0.32, variants=4, air=-18, drive=2, vary=dict(gain=2.5, time=14, colour=18),
    listen_for="Is it frost and magic now? Against the other version: which one freezes? Does its glimmer tire at many a second?")

# One voice a note: detuned ones would beat in a cycle.
OBELISK = sound(
    "tw.obelisk.field",
    layer("hum", tone(wander(note("D2") * 0.997, note("D2") * 1.003, (0.6, 2)), "saw"), below=wander(170, 330, (0.5, 1.8)),
          level=wander(-2, 1, (0.5, 1.8)), gain=0),
    layer("upper", tone(wander(note("D3") * 0.997, note("D3") * 1.003, (0.5, 1.7)), "triangle"), level=wander(-8, 0, (0.5, 1.6)), gain=-9),
    layer("fifth", tone(wander(note("A3") * 0.997, note("A3") * 1.003, (0.5, 1.5))), level=wander(-12, 0, (0.4, 1.5)), gain=-14),
    layer("breath", noise("pink"), above=180, below=wander(400, 1100, (0.4, 1.6), "breath"), level=wander(-6, 0, (0.4, 1.6), "breath"),
          gain=-13),
    heard="f", level="loop", trim=-2, loop=6.0, air=-20,
    standing={"LONE BAND": "the field is a hum on D, and that is meant"},
    listen_for="Under a wave: is it barely there, on the laptop too? Does its hum clash with the music? Is the join heard?")

# Kin to the shot, from far: the bullet goes into something soft. It is no shot's echo, so nothing in it cracks.
SNIPER_HIT = sound(
    "tw.sniper.hit",
    layer("tap", noise("pink"), above=300, below=1500, attack=0.002, fall=0.018, gain=-6),
    layer("thud", tone([(0, 210), (0.05, 105)]), attack=0.003, hold=0.01, fall=0.13, gain=0, drive=5),
    layer("body", noise("pink"), around=[(0, 420), (0.08, 230)], q=0.8, below=1100, attack=0.003, hold=0.01, fall=0.14, gain=-2),
    heard="f", level="few", trim=-4, seconds=0.19, variants=4, air=-20, drive=3, vary=dict(pitch=110, gain=2, time=14, colour=18),
    listen_for="A moment after tw.sniper.shot: does the shot now land? Is it out of the way?")

# The Stormcaller's hit: lightning from enemy to enemy, as the kept thunderstrike's crackle, small and low.
ARC = sound(
    "tw.burst.arc",
    layer("zap", arc([(0, 210), (0.08, 120), (0.2, 60)], hz=(350, 1300), fall=(0.003, 0.008), jitter=0.4, spread=8), above=260, below=2400,
          level=[(0, -3), (0.015, 0), (0.09, -7), (0.13, -4), (0.23, -60)], attack=0.003, gain=0, drive=7),
    layer("buzz", tone([(0, 150), (0.08, 92)], "saw"), above=200, below=[(0, 1500), (0.15, 600)], attack=0.003, hold=0.015, fall=0.18, gain=-5, drive=4),
    layer("low", tone([(0, 150), (0.05, 95)]), attack=0.003, hold=0.01, fall=0.13, gain=-3, drive=4),
    heard="m", level="many", trim=-2, seconds=0.24, variants=4, air=-22, drive=5, vary=dict(pitch=120, gain=2, time=14, colour=18),
    listen_for="With tw.burst.splash under it: is the Stormcaller's hit electric, and soft enough to come often?")

# The Hexer's hit: the brand bursts and a breath leaves, falling to a minor third over D.
SOUL = sound(
    "tw.burst.soul",
    layer("burst", noise("pink"), around=[(0, 480), (0.1, 240)], q=0.8, below=1300, attack=0.004, hold=0.012, fall=0.15, gain=-1),
    layer("low", tone([(0, 170), (0.06, 88)]), attack=0.004, hold=0.012, fall=0.15, gain=-2, drive=5),
    layer("ghost", tone([(0, note("A4")), (0.14, note("F4"))]), at=0.02, attack=0.02, hold=0.03, fall=0.2, gain=-6),
    layer("breath", noise("pink"), at=0.015, around=[(0, 1200), (0.2, 520)], q=2.5, attack=0.02, hold=0.02, fall=0.2, gain=-9),
    heard="m", level="many", trim=-2, seconds=0.25, variants=4, air=-19, drive=2, vary=dict(gain=2, time=14, colour=18),
    listen_for="With tw.burst.splash under it: does a soul leave? Is it told from en.death.small, which often comes with it?")

SOUNDS = [SPLASH, THROW, THROW_STORMCALLER, THROW_HEXER, ARC, SOUL, SNIPER, SNIPER_HIT, MORTAR_LAUNCH, MORTAR_BLAST, MORTAR_BLAST_HEAVIER,
          NUKE, AERIE_HIT, OBELISK]
