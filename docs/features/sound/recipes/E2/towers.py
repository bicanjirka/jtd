"""The towers' shots and hits."""
from kernel import grains, impulse, layer, noise, note, sound, strike, tone, version, wander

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

THROW = sound(
    "tw.burst.throw",
    layer("whoosh", noise("pink"), around=[(0, 450), (0.07, 1300), (0.17, 600)], q=0.9,
          level=[(0, -22), (0.06, 0), (0.09, -3), (0.17, -60)], attack=0.004, gain=0),
    layer("air", noise("pink"), above=1500, below=5000, level=[(0, -26), (0.065, 0), (0.13, -60)], attack=0.004, gain=-11),
    layer("hand", noise("brown"), above=150, below=500, attack=0.003, fall=0.07, gain=-9),
    heard="m", level="many", seconds=0.2, variants=4, air=-22, vary=dict(pitch=100, gain=2, time=8, colour=22),
    listen_for="With tw.burst.splash after it: do throw and splash make one stone? Does it stay out of the way with many at once?")

# The owner on round 1: "deeper sound".
SNIPER = sound(
    "tw.sniper.shot",
    layer("snap", impulse(800), hold=0.001, fall=0.01, gain=-6),
    layer("crack", noise("pink"), above=300, below=[(0, 3800), (0.03, 1200)], attack=0.001, hold=0.004, fall=0.06, gain=-3, drive=4),
    layer("body", noise("pink"), around=[(0, 380), (0.07, 190)], q=0.8, below=1800, attack=0.0015, hold=0.022, fall=0.16, gain=0, drive=6),
    layer("low", tone([(0, 125), (0.09, 72)]), attack=0.003, hold=0.015, fall=0.17, gain=-3, drive=6),
    layer("air", noise("pink"), above=200, below=[(0, 1800), (0.3, 450)], at=0.012, attack=0.01, fall=0.5, gain=-17),
    heard="f", level="few", seconds=0.39, variants=4, air=-16, drive=6, vary=dict(pitch=70, gain=1.5, time=12, colour=18),
    listen_for="Against round 1: is it deep enough, and still one aimed shot and no blast? Is it told from the Mortar's launch?")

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

# The kept blast, its heavier take, grown: two fused shells land as one, then the ground lights up and goes on burning.
NUKE = sound(
    "tw.mortar.nuke",
    layer("front", noise(BLAST), attack=0.002, hold=0.05, fall=0.45, gain=0, drive=6),
    layer("second", noise(BLAST), at=0.09, below=1800, attack=0.004, hold=0.07, fall=0.7, gain=-2, drive=6),
    layer("low", noise("brown"), above=40, below=110, attack=0.005, hold=0.18, fall=1.6, gain=1, drive=7),
    layer("cloud", noise(BLAST), at=0.06, below=[(0, 1600), (0.8, 420), (2.2, 180)], attack=0.05, hold=0.25, fall=2.4, gain=-6),
    layer("flash", noise("pink"), at=0.12, around=[(0, 500), (0.35, 1700), (1.3, 600)], q=0.8,
          level=[(0, -24), (0.3, 0), (0.5, -3), (1.6, -60)], gain=-13),
    layer("debris", grains([(0, 20), (0.2, 110), (0.8, 50), (1.8, 8), (2.3, 0)], hz=(300, 1800), fall=(0.015, 0.07), spread=18),
          below=1500, at=0.15, fall=4.0, gain=-11),
    heard="r", level="big", seconds=2.8, air=-13, drive=4,
    listen_for="After a few of the Mortar's kept blasts: is it plainly the greater one? Is it taken for the boss's thunder? Is the "
               "flash over the board heard in it?")

AERIE_HIT = sound(
    "tw.aerie.hit",
    layer("pop", tone([(0, 330), (0.035, 170)], "triangle"), attack=0.003, hold=0.008, fall=0.1, gain=0, drive=4),
    layer("puff", noise("pink"), around=[(0, 620), (0.08, 340)], q=0.8, below=1800, attack=0.003, hold=0.008, fall=0.12, gain=-4),
    layer("tick", noise("pink"), above=700, below=2600, attack=0.002, fall=0.014, gain=-14),
    heard="m", level="many", trim=-2, seconds=0.19, variants=4, air=-20, drive=3, vary=dict(pitch=140, gain=2, time=14, colour=20),
    listen_for="Beside en.death.small: is the hit told from the death? With tw.aerie.launch before it: one missile?")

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

SOUNDS = [SPLASH, THROW, SNIPER, MORTAR_LAUNCH, MORTAR_BLAST, MORTAR_BLAST_HEAVIER, NUKE, AERIE_HIT, OBELISK]
