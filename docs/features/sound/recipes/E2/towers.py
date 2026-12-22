"""The towers' shots and hits."""
from kernel import grains, impulse, layer, noise, sound, strike, tone, version

SPLASH = sound(
    "tw.burst.splash",
    layer("crack", noise("pink"), above=1000, below=5000, fall=0.014, gain=-8),
    layer("body", noise("pink"), around=[(0, 1000), (0.1, 550)], q=0.8, attack=0.002, hold=0.008, fall=0.15, gain=0),
    layer("stone", strike(410, hard=0.6), attack=0.002, hold=0.008, fall=0.12, gain=-5),
    layer("low", tone(150), attack=0.003, hold=0.01, fall=0.12, gain=-6, drive=6),
    layer("chips", grains([(0, 220), (0.18, 40)], hz=(1300, 4200), fall=(0.005, 0.018), spread=16), at=0.02, fall=0.26,
          gain=-10),
    heard="m", level="many", seconds=0.25, variants=5, air=-18, drive=4,
    vary=dict(pitch=120, gain=2, time=18, colour=18),
    listen_for="A stone breaking on rock, small and dry; whether the last chips can be told from the rain, and whether "
               "eight in a row tire.")

THROW = sound(
    "tw.burst.throw",
    layer("whoosh", noise("pink"), around=[(0, 450), (0.07, 1300), (0.17, 600)], q=0.9,
          level=[(0, -22), (0.06, 0), (0.09, -3), (0.17, -60)], attack=0.004, gain=0),
    layer("air", noise("pink"), above=1500, below=5000, level=[(0, -26), (0.065, 0), (0.13, -60)], attack=0.004, gain=-11),
    layer("hand", noise("brown"), above=150, below=500, attack=0.003, fall=0.07, gain=-9),
    heard="m", level="many", seconds=0.2, variants=4, air=-22, vary=dict(pitch=100, gain=2, time=8, colour=22),
    listen_for="A stone leaving a hand, a short whoosh: whether it stays out of the way with many at once, and pairs with the "
               "stone's splash.")

SNIPER = sound(
    "tw.sniper.shot",
    layer("snap", impulse(1500), hold=0.001, fall=0.01, gain=-3),
    layer("crack", noise("pink"), above=600, below=[(0, 8000), (0.03, 2500)], attack=0.0008, hold=0.004, fall=0.06, gain=0, drive=5),
    layer("body", noise("pink"), around=[(0, 700), (0.06, 320)], q=0.8, attack=0.001, hold=0.018, fall=0.12, gain=0, drive=6),
    layer("air", noise("pink"), above=350, below=[(0, 3000), (0.3, 700)], at=0.012, attack=0.01, fall=0.5, gain=-17),
    heard="f", level="few", seconds=0.39, variants=4, air=-14, drive=8, vary=dict(pitch=70, gain=1.5, time=12, colour=18),
    listen_for="One dry crack and a breath of air after it: whether it is a single aimed shot, and whether its edge tires.")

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
    listen_for="A low blast and stones falling after it: whether it is a blast and not a drum, whether the stones belong to it, "
               "and what is left of it on the laptop.")

MORTAR_BLAST_HEAVIER = version(
    MORTAR_BLAST, "heavier", low=dict(gain=1, fall=0.8), cloud=dict(gain=-5), debris=dict(below=1300),
    listen_for="The same blast with a longer, stronger low part and duller stones: whether it weighs more, and whether it "
               "muddies when two fall together.")

SOUNDS = [SPLASH, THROW, SNIPER, MORTAR_BLAST, MORTAR_BLAST_HEAVIER]
