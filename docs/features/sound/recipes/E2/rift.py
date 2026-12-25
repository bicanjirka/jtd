"""The two spells a level gives and no tower casts: Morale, which breaks an enemy's will or lifts a tower's, and the Breach, which opens the ground."""
from kernel import grains, layer, noise, note, sound, strike, tone

# One spell with two faces, so one sound that says neither harm nor help: a drum and a held open fifth, as a banner raised.
MORALE = sound(
    "sp.morale",
    layer("drum", tone([(0, 190), (0.07, note("D3") * 0.6)]), attack=0.003, hold=0.03, fall=0.4, gain=0, drive=7),
    layer("skin", noise("pink"), around=[(0, 760), (0.1, 330)], q=0.8, below=1900, attack=0.002, hold=0.012, fall=0.18, gain=-3, drive=3),
    layer("horn", tone(note("D4"), "saw"), at=0.06, below=[(0, 420), (0.22, 1700), (1.0, 500)], level=[(0, -20), (0.16, 0), (0.45, -4), (1.05, -60)],
          attack=0.02, gain=-3),
    layer("fifth", tone(note("A4"), "saw"), at=0.14, below=[(0, 420), (0.25, 1800), (0.95, 500)], level=[(0, -20), (0.18, 0), (0.42, -4), (0.95, -60)],
          attack=0.02, gain=-6),
    layer("under", tone(note("A3"), "triangle"), at=0.06, attack=0.05, hold=0.12, fall=0.9, gain=-6),
    layer("cloth", noise("pink"), at=0.05, around=[(0, 500), (0.2, 1300), (0.6, 600)], q=0.9, level=[(0, -20), (0.14, 0), (0.24, -6), (0.33, -2), (0.7, -60)],
          attack=0.01, gain=-9),
    heard="r", level="signal", seconds=1.15, variants=2, air=-17, drive=2, vary=dict(gain=1.5, time=4, colour=14),
    listen_for="A drum and a short horn: is it a will that is moved, an enemy's or your tower's? Does it fit both?")

# It opens, it pulls, it shuts. The pull runs down, away from the player, and nothing lands at its end.
BREACH = sound(
    "sp.breach",
    layer("split", strike(105, hard=0.6), attack=0.002, hold=0.01, fall=0.3, gain=-2),
    layer("rend", grains([(0, 160), (0.12, 260), (0.4, 60), (0.6, 0)], hz=(260, 1500), fall=(0.01, 0.06), spread=15), below=2600, fall=1.4, gain=-1, drive=3),
    layer("ground", noise("brown"), above=50, below=[(0, 260), (0.9, 110)], attack=0.004, hold=0.15, fall=1.2, gain=-1, drive=6),
    layer("pull", noise("pink"), at=0.18, around=[(0, 1250), (0.95, 170)], q=2.2, level=[(0, -24), (0.3, 0), (0.7, -3), (1.1, -60)], attack=0.03, gain=-2),
    layer("deep", tone([(0, note("D3")), (0.9, note("D2") * 0.94)], "triangle"), at=0.2, level=[(0, -20), (0.35, 0), (0.75, -4), (1.1, -60)], attack=0.03,
          gain=-3, drive=3),
    heard="r", level="signal", seconds=1.38, variants=2, air=-16, drive=3, vary=dict(pitch=70, gain=1.5, time=4, colour=16),
    listen_for="Does the ground tear open and pull something down into it? Is it told from sp.menhir.end, where a stone breaks up?")

# The same way, turned round and small: up from below, and out.
BACK = sound(
    "sp.breach.return",
    layer("rise", noise("pink"), around=[(0, 190), (0.3, 900), (0.42, 620)], q=2.0, level=[(0, -22), (0.27, 0), (0.33, -5), (0.52, -60)], attack=0.02, gain=0),
    layer("deep", tone([(0, note("D2")), (0.3, note("D3"))], "triangle"), level=[(0, -20), (0.27, 0), (0.34, -6), (0.5, -60)], attack=0.02, gain=-2, drive=3),
    layer("out", tone([(0, 170), (0.05, 100)]), at=0.3, attack=0.004, hold=0.015, fall=0.2, gain=0, drive=6),
    layer("soil", grains([(0, 180), (0.1, 60), (0.24, 0)], hz=(320, 1300), fall=(0.006, 0.022), spread=14), at=0.3, below=1900, fall=0.7, gain=-7),
    heard="r", level="signal", seconds=0.62, variants=2, air=-18, drive=2, vary=dict(pitch=80, gain=1.5, time=5, colour=16),
    listen_for="After sp.breach: do they come up again out of the same ground? It is a warning, since they walk on: is it heard as one?")

SOUNDS = [MORALE, BREACH, BACK]
