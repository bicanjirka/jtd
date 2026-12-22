"""The towers' shots and hits."""
from kernel import grains, layer, noise, sound, strike, tone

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

SOUNDS = [SPLASH]
