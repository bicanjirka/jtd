"""The enemies: small beings with faces, so soft and never gory."""
from kernel import grains, layer, noise, note, sound, strike, tone, version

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

# The kept puff, and what was one runs apart: small pops, each higher, fainter and later than the one before.
SPLIT = sound(
    "en.split",
    layer("puff", noise("pink"), around=[(0, 850), (0.1, 420)], q=0.8, attack=0.006, hold=0.02, fall=0.12, gain=0),
    layer("pop", tone([(0, 330), (0.05, 230)], "triangle"), attack=0.004, hold=0.008, fall=0.09, gain=-5),
    layer("pop2", tone([(0, 430), (0.04, 330)], "triangle"), at=0.07, attack=0.004, hold=0.006, fall=0.075, gain=-3),
    layer("pop3", tone([(0, 540), (0.04, 420)], "triangle"), at=0.12, attack=0.004, hold=0.005, fall=0.07, gain=-5),
    layer("pop4", tone([(0, 650), (0.04, 520)], "triangle"), at=0.165, attack=0.004, hold=0.004, fall=0.05, gain=-7),
    layer("patter", grains([(0, 40), (0.06, 130), (0.17, 0)], hz=(500, 1700), fall=(0.008, 0.02), spread=12), at=0.03, below=2400,
          level=[(0, -8), (0.05, 0), (0.19, -60)], gain=-6),
    heard="f", level="few", seconds=0.29, variants=4, air=-23, drive=4, vary=dict(pitch=150, gain=2, time=9, colour=20),
    listen_for="Together with en.death.small: does one become several? Are they small beings, and no pebbles?")

# A falling minor third, as a child calls a name, in a small round voice; the heroes' calls (sig.*) rise.
CALL = sound(
    "en.call",
    layer("voice", tone([(0, note("E4")), (0.03, note("F4")), (0.17, note("F4")), (0.21, note("D4")), (0.5, note("D4") * 0.985)], "saw"),
          around=[(0, 480), (0.06, 800), (0.17, 620), (0.24, 760), (0.5, 420)], q=1.1, below=1900,
          level=[(0, -14), (0.04, -1), (0.14, -4), (0.185, -13), (0.24, 0), (0.36, -5), (0.51, -60)], attack=0.012, gain=0),
    layer("chest", tone([(0, note("E3")), (0.03, note("F3")), (0.17, note("F3")), (0.21, note("D3")), (0.5, note("D3"))], "triangle"),
          level=[(0, -14), (0.04, -1), (0.14, -4), (0.185, -13), (0.24, 0), (0.36, -5), (0.51, -60)], attack=0.012, gain=-6),
    layer("breath", noise("pink"), around=[(0, 900), (0.5, 600)], q=0.9, level=[(0, -8), (0.05, 0), (0.18, -14), (0.24, -2), (0.5, -60)],
          attack=0.01, gain=-14),
    heard="n", level="few", seconds=0.56, variants=3, air=-15, drive=2, vary=dict(gain=2, time=6, colour=16),
    listen_for="Does a small enemy call the others? Is it told from sig.wave.start, which is the towers' side?")

CALL_LOWER = version(
    CALL, "lower",
    voice=dict(source=tone([(0, note("A3")), (0.03, note("C4")), (0.17, note("C4")), (0.21, note("A3")), (0.5, note("A3") * 0.985)], "saw"),
               around=[(0, 340), (0.06, 560), (0.17, 430), (0.24, 520), (0.5, 300)], below=1300),
    chest=dict(source=tone([(0, note("A2")), (0.03, note("C3")), (0.17, note("C3")), (0.21, note("A2")), (0.5, note("A2"))], "triangle"), gain=-4),
    listen_for="Against the first take: the same call a fourth lower and darker. Is it still a cute being, or is it now a threat?")

# Air alone: with no tone and no weight it says that nothing was hit.
DODGE = sound(
    "en.dodge",
    layer("whiff", noise("pink"), around=[(0, 620), (0.055, 1450), (0.16, 800)], q=1.1, below=3200,
          level=[(0, -20), (0.05, 0), (0.08, -5), (0.17, -60)], attack=0.008, gain=0),
    layer("cloth", noise("pink"), around=[(0, 380), (0.06, 620), (0.16, 400)], q=0.9, level=[(0, -18), (0.055, 0), (0.16, -60)], attack=0.008,
          gain=-6),
    heard="f", level="few", seconds=0.19, variants=4, air=-22, vary=dict(gain=2, time=10, colour=20),
    listen_for="A moment after tw.sniper.shot: did it miss? Is it told from tw.burst.throw, and soft enough to come often?")

# The owner on the first, a crack with a shell and its pieces: "shield is power energy layer around an enemy so breaking it should not
# sound like from the nature, make it more spiritual". So nothing cracks and nothing falls. The field is a bent tone that sinks and
# falters as it loses its hold, its power goes out as one soft breath, and what is left are the ghost of tw.burst.soul and motes of light.
LETS_GO = [(0, 0), (0.045, -2), (0.07, -13), (0.095, -7), (0.125, -10), (0.15, -20), (0.18, -13), (0.26, -26), (0.38, -60)]
SHIELD_BREAK = sound(
    "en.shield.break",
    layer("field", tone([(0, note("A4")), (0.05, note("A4")), (0.2, note("D4")), (0.4, note("D4"))], fm=(1.414, [(0, 2.6), (0.12, 1.2), (0.3, 0.2)])),
          below=[(0, 3600), (0.3, 1200)], level=LETS_GO, attack=0.02, gain=0),
    layer("hum", tone([(0, note("D3")), (0.38, note("D3") * 0.94)], "saw"), above=120, below=[(0, 1300), (0.25, 350)], level=LETS_GO, attack=0.02,
          gain=-5),
    layer("breath", noise("pink"), around=[(0, 520), (0.06, 1500), (0.35, 480)], q=1.5, level=[(0, -20), (0.055, 0), (0.12, -7), (0.36, -60)],
          attack=0.01, gain=-6),
    layer("ghost", tone([(0, note("A5")), (0.12, note("A5")), (0.3, note("F5"))]), at=0.05, attack=0.045, hold=0.04, fall=0.32, gain=-7),
    layer("ghost2", tone(note("D5"), "triangle"), at=0.035, attack=0.05, hold=0.05, fall=0.32, gain=-6),
    layer("motes", grains([(0, 40), (0.08, 150), (0.24, 40), (0.3, 0)], hz=(1500, 3600), fall=(0.012, 0.035), spread=14, tonal=0.3, rise=0.004),
          at=0.05, below=4200, fall=0.6, gain=-15),
    heard="f", level="few", seconds=0.39, variants=4, air=-16, vary=dict(gain=2.5, time=10, colour=20),
    listen_for="Is it a layer of power that lets go, and no thing that breaks? Is it of the spirits, beside tw.burst.soul and sp.hex?")

# It rises a fifth in the key, low, and beats quicker as it comes: the warning is in the beat, since a zip upward was called unpleasant.
CAST_LEVEL = [point for at, high in ((0, -19), (0.12, -15), (0.22, -12), (0.3, -8), (0.36, -5), (0.405, 0))
              for point in ((at, high - 14), (at + 0.02, high))] + [(0.44, -3), (0.485, -60)]

CAST = sound(
    "en.cast",
    layer("wind", tone([(0, note("D3")), (0.45, note("A3")), (0.57, note("A3"))], "saw"), below=[(0, 380), (0.45, 1300), (0.57, 700)],
          level=CAST_LEVEL, attack=0.01, gain=0),
    layer("over", tone([(0, note("D4")), (0.45, note("A4")), (0.57, note("A4"))], "triangle"), level=CAST_LEVEL, attack=0.01, gain=-6),
    layer("air", noise("pink"), around=[(0, 350), (0.45, 1100), (0.57, 700)], q=1.2, level=[(0, -22), (0.42, 0), (0.485, -60)], attack=0.02,
          gain=-13),
    heard="f", level="few", seconds=0.58, variants=3, air=-22, drive=2, vary=dict(gain=2, time=2, colour=18),
    standing={"LONG": "its brief gives the wind-up up to 0.6 s"},
    listen_for="Is it a warning that something is coming, soft enough for every few seconds? Is its rise ever unpleasant?")

# Air is drawn away upward and opens as it goes, where the dodge's shuts again; what it leaves is one small round touch that stands still. The
# touch is on F and C, breathed on: on D and A it lay among the player's ready spells.
UNVEIL = sound(
    "en.unveil",
    layer("cover", noise("pink"), around=[(0, 330), (0.13, 900), (0.26, 1250)], q=0.8, below=2600, level=[(0, -16), (0.04, -5), (0.09, 0), (0.145, -15), (0.24, -60)],
          attack=0.015, gain=-4.2),
    layer("touch", tone(note("F4"), fm=(2, [(0, 0.5), (0.08, 0.1)])), at=0.16, attack=0.006, hold=0.012, fall=0.2, below=2200, gain=1),
    layer("breathed", noise({220: -60, 440: -24, 498: -3, 523: 0, 549: -3, 622: -24, 1250: -75}), at=0.158, attack=0.012, hold=0.02, fall=0.2, gain=-3),
    layer("stands", tone(note("F3"), "triangle"), at=0.16, attack=0.008, hold=0.015, fall=0.2, below=1200, gain=-3),
    heard="f", level="few", seconds=0.39, variants=3, air=-20, vary=dict(gain=0.7, time=5, colour=10),
    listen_for="An enemy that was hidden can be seen: does it say there it is, and no more? Beside en.dodge and boss.haunting.back: is it told from both? Is it an enemy's, and "
               "none of the player's ready spells? Does it bear a small crowd?")

SOUNDS = [DEATH_SMALL, GALE_GUST, SPLIT, CALL, CALL_LOWER, DODGE, SHIELD_BREAK, CAST, UNVEIL]
