"""The enemies: small beings with faces, so soft and never gory."""
from kernel import layer, noise, sound, tone

DEATH_SMALL = sound(
    "en.death.small",
    layer("puff", noise("pink"), around=[(0, 850), (0.12, 380)], q=0.8, attack=0.008, hold=0.03, fall=0.15, gain=0),
    layer("pop", tone([(0, 330), (0.05, 230)], "triangle"), attack=0.004, hold=0.008, fall=0.09, gain=-7),
    layer("breath", noise("pink"), at=0.015, above=1200, below=3200, attack=0.02, fall=0.15, gain=-15),
    heard="m", level="many", seconds=0.2, variants=5, air=-20, drive=5, vary=dict(pitch=180, gain=2, time=12, colour=22),
    listen_for="Is it soft, and light or sad? Do eight in a row melt together, or tire?")

# Its band opens as it swells, as the gusts of the wind loop do.
GALE_GUST = sound(
    "en.gale.gust",
    layer("push", noise("pink"), around=[(0, 300), (0.14, 950), (0.45, 330)], q=0.7,
          level=[(0, -24), (0.1, -7), (0.14, 0), (0.18, -6), (0.26, -9), (0.47, -60)], attack=0.006, gain=0),
    layer("edge", noise("pink"), above=900, below=[(0, 1200), (0.14, 3200), (0.4, 1000)],
          level=[(0, -30), (0.14, 0), (0.22, -8), (0.4, -60)], attack=0.006, gain=-10),
    layer("weight", noise("brown"), above=90, below=260, at=0.03, attack=0.07, hold=0.03, fall=0.3, gain=-7),
    heard="f", level="few", seconds=0.49, variants=3, air=-20, vary=dict(gain=2, time=4, colour=24),
    standing={"EARLIER": "all three swell alike within 4% of their time; the highest crest of a noise falls by chance",
              "LATER": "all three swell alike within 4% of their time; the highest crest of a noise falls by chance"},
    listen_for="Over amb.wind: is it a shove of its own, or lost in the bed? Is it a spirit's push and no whoosh of a weapon?")

SOUNDS = [DEATH_SMALL, GALE_GUST]
