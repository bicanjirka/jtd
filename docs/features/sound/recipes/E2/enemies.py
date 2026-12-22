"""The enemies: small beings with faces, so soft and never gory."""
from kernel import layer, noise, sound, tone

DEATH_SMALL = sound(
    "en.death.small",
    layer("puff", noise("pink"), around=[(0, 850), (0.12, 380)], q=0.8, attack=0.008, hold=0.03, fall=0.15, gain=0),
    layer("pop", tone([(0, 330), (0.05, 230)], "triangle"), attack=0.004, hold=0.008, fall=0.09, gain=-7),
    layer("breath", noise("pink"), at=0.015, above=1200, below=3200, attack=0.02, fall=0.15, gain=-15),
    heard="m", level="many", seconds=0.2, variants=5, air=-20, drive=5, vary=dict(pitch=180, gain=2, time=12, colour=22),
    listen_for="A soft puff as a small one goes: whether it is light and a little funny rather than sad, and whether eight in a "
               "row melt together.")

SOUNDS = [DEATH_SMALL]
