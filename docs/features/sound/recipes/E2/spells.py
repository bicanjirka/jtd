"""The towers' spells."""
from kernel import grains, impulse, layer, noise, sound

# Dry, and nothing under 150 Hz: a rolling boom would be the twin's.
THUNDERSTRIKE = sound(
    "sp.thunderstrike",
    layer("snap", impulse(1100), hold=0.001, fall=0.01, gain=-4),
    layer("crack", noise("pink"), above=300, below=[(0, 9000), (0.12, 2500)], attack=0.001, hold=0.02, fall=0.2, gain=0, drive=6),
    layer("again", noise("pink"), at=0.085, above=500, below=[(0, 7000), (0.1, 2500)], attack=0.001, hold=0.008, fall=0.11, gain=-5,
          drive=4),
    layer("last", noise("pink"), at=0.21, above=600, below=5000, attack=0.001, hold=0.005, fall=0.09, gain=-10, drive=4),
    layer("sparks", grains([(0, 700), (0.15, 380), (0.5, 90), (0.8, 40)], hz=(1200, 6000), fall=(0.002, 0.012), spread=22), at=0.01,
          fall=1.5, gain=-5),
    layer("body", noise("pink"), above=150, below=600, attack=0.001, hold=0.03, fall=0.18, gain=-3, drive=5),
    heard="n", level="signal", seconds=0.95, variants=3, air=-20, drive=6, vary=dict(gain=2, time=14, colour=18),
    listen_for="Lightning onto one enemy, a dry crack that strikes again and crackles out: whether it is electric, and never "
               "taken for the boss's thunder.")

SOUNDS = [THUNDERSTRIKE]
