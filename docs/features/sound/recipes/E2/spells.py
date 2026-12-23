"""The towers' spells."""
from kernel import arc, grains, impulse, layer, noise, note, sound, tone

# The owner on round 1, one burst of noise with crackle under it: "does not sound like electricity spark at all". Now the snaps
# of a discharge carry it: a buzz that slows into a sputter. Nothing under 200 Hz: a rolling boom would be the twin's.
THUNDERSTRIKE = sound(
    "sp.thunderstrike",
    layer("snap", impulse(1500), hold=0.001, fall=0.008, gain=-7),
    layer("strike", noise("pink"), above=500, below=[(0, 8000), (0.05, 3000)], attack=0.0008, hold=0.006, fall=0.08, gain=-3, drive=6),
    layer("zap", arc([(0, 300), (0.12, 150), (0.35, 95), (0.6, 60)], hz=(450, 2000), fall=(0.003, 0.009), spread=8), above=300, below=5500,
          level=[(0, 0), (0.12, -5), (0.2, -2), (0.35, -9), (0.45, -5), (0.75, -60)], gain=0, drive=9),
    layer("buzz", tone([(0, 230), (0.1, 118), (0.5, 96)], "saw"), above=450, below=[(0, 4000), (0.4, 1500)], hold=0.03, fall=0.55, gain=-7,
          drive=5),
    layer("spits", arc([(0, 40), (0.6, 16)], hz=(1000, 3000), fall=(0.003, 0.010), jitter=0.9, miss=0.2, spread=12), at=0.3, above=600,
          below=6000, fall=1.2, gain=-9, drive=4),
    heard="n", level="signal", seconds=0.95, variants=3, air=-22, drive=9, vary=dict(pitch=120, gain=2, time=16, colour=18),
    listen_for="Is it an electric spark now? Against the other version: which one is electricity? Is it too sharp?")

LIGHTFALL = sound(
    "sp.lightfall",
    layer("open", noise("pink"), around=[(0, 600), (0.3, 2600), (1.1, 1200)], q=0.8, level=[(0, -26), (0.28, 0), (0.45, -5), (1.15, -60)],
          gain=-6),
    layer("root", tone(note("D4"), "saw"), below=[(0, 500), (0.3, 3200), (1.1, 700)], attack=0.12, hold=0.14, fall=1.0, gain=-4),
    layer("fifth", tone(note("A4"), "triangle"), at=0.05, attack=0.13, hold=0.12, fall=0.95, gain=-3),
    layer("top", tone(note("D5"), "triangle"), at=0.11, attack=0.15, hold=0.1, fall=0.95, gain=0),
    layer("high", tone(note("A5"), "triangle"), at=0.15, attack=0.14, hold=0.08, fall=0.9, gain=-2),
    layer("ninth", tone(note("E6")), at=0.19, attack=0.13, hold=0.06, fall=0.8, gain=-9),
    layer("motes", grains([(0, 10), (0.3, 60), (0.9, 12), (1.1, 0)], hz=(1800, 4500), fall=(0.01, 0.04), spread=16), at=0.1, fall=2.2,
          gain=-18),
    heard="r", level="signal", seconds=1.2, variants=2, air=-15, vary=dict(gain=2, time=5, colour=22),
    listen_for="Does light open over a place, softly? Does its chord sit in the music?")

SOUNDS = [THUNDERSTRIKE, LIGHTFALL]
