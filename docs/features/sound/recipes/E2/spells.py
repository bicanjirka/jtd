"""The towers' spells."""
from kernel import MALLET, arc, grains, impulse, layer, noise, note, sound, strike, tone, version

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

# The kept tw.sniper.shot grown: the same order, a clear front and the weight a moment after it, each longer and lower. The tail is
# air that darkens and sinks without a surge: a roll would be thunder, which is the boss's.
LONGSHOT = sound(
    "sp.longshot.shot",
    layer("snap", impulse(850), hold=0.001, fall=0.012, gain=5),
    layer("crack", noise("pink"), above=300, below=[(0, 6000), (0.03, 2600), (0.12, 900)], attack=0.0006, hold=0.01, fall=0.1, gain=4, drive=6),
    layer("punch", tone([(0, 175), (0.07, 70), (0.5, 44)]), at=0.006, attack=0.003, hold=0.08, fall=0.62, gain=1, drive=9),
    layer("body", noise("pink"), around=[(0, 340), (0.25, 140)], q=0.8, below=1000, at=0.006, attack=0.003, hold=0.05, fall=0.5, gain=-1, drive=6),
    layer("air", noise("pink"), above=130, below=[(0, 2200), (0.5, 700), (1.4, 260)], at=0.02, attack=0.02,
          level=[(0, 0), (0.25, -7), (0.7, -18), (1.1, -31), (1.45, -60)], gain=-6),
    heard="r", level="signal", seconds=1.48, variants=2, air=-14, drive=4, vary=dict(pitch=60, gain=1.5, time=8, colour=14),
    listen_for="After tw.sniper.shot: is it the same rifle, grown huge? Is it one hit, and does its tail stay a shot's and never thunder?")

LONGSHOT_ECHO = version(sound(
    "sp.longshot.shot", *LONGSHOT["steps"][0],
    layer("ridge", noise("pink"), above=160, below=[(0, 950), (0.3, 420)], at=0.36, attack=0.012, hold=0.03, fall=0.55, gain=-6),
    layer("ridge2", noise("pink"), above=140, below=[(0, 600), (0.3, 300)], at=0.67, attack=0.02, hold=0.03, fall=0.6, gain=-12),
    heard="r", level="signal", seconds=1.48, variants=2, air=-14, drive=4, vary=dict(pitch=60, gain=1.5, time=8, colour=14),
    listen_for="Against the first take, which has no echo: do two echoes off the ridge make it reach farther, or is it no longer one hit?"),
    "echo")

# The ready sound's cord and doll, larger: the cord creaks quicker and higher as it tightens, the knot closes, and only then the whisper.
EFFIGY = sound(
    "sp.effigy",
    layer("cord", grains([(0, 45), (0.3, 120), (0.5, 260), (0.52, 0)], hz=(330, 900), fall=(0.006, 0.018), spread=8), below=[(0, 900), (0.5, 2000)],
          level=[(0, -8), (0.3, -4), (0.5, 0), (0.54, -60)], attack=0.004, gain=-5),
    layer("strain", tone([(0, note("D3")), (0.5, note("A3"))], "saw"), below=[(0, 350), (0.5, 1100)],
          level=[(0, -12), (0.3, -6), (0.5, 0), (0.54, -60)], attack=0.02, gain=-9),
    layer("knot", strike(note("D4"), MALLET, hard=0.4), at=0.55, attack=0.002, hold=0.004, fall=0.26, gain=2),
    layer("bound", tone([(0, 185), (0.06, 88)]), at=0.55, attack=0.003, hold=0.02, fall=0.26, gain=2, drive=7),
    layer("root", tone(note("D4"), "triangle"), at=0.57, attack=0.03, hold=0.06, fall=0.58, gain=-7),
    layer("third", tone(note("F4"), "triangle"), at=0.59, attack=0.04, hold=0.06, fall=0.56, gain=-6),
    layer("whisper", noise("pink"), at=0.57, around=[(0, 1250), (0.55, 480)], q=3,
          level=[(0, -26), (0.08, -16), (0.2, 0), (0.27, -9), (0.35, -2), (0.6, -60)], attack=0.02, gain=-5),
    heard="r", level="signal", seconds=1.19, variants=2, air=-17, drive=2, vary=dict(gain=1.5, time=1.5, colour=16),
    listen_for="Is a cord pulled tight round something, and then a whisper? After ui.spell.ready.effigy: the same doll, now bound?")

# It lands at once, as the cast does. Then the ready sound's growl opens over the pouring, which sinks and narrows into the one it rides.
SOULHUNT = sound(
    "sp.soulhunt",
    layer("skull", strike(165, hard=0.4), attack=0.002, hold=0.005, fall=0.16, gain=-2),
    layer("land", tone([(0, 180), (0.07, 72)]), attack=0.003, hold=0.03, fall=0.32, gain=1, drive=8),
    layer("dirt", noise("pink"), around=[(0, 520), (0.1, 230)], q=0.8, below=1400, attack=0.003, hold=0.015, fall=0.2, gain=-3, drive=3),
    layer("growl", tone([(0, 88), (0.25, 124), (0.9, 66)], fm=(0.5, [(0, 1.2), (0.25, 3.8), (0.9, 1.2)])), at=0.1, above=80,
          below=[(0, 450), (0.25, 1500), (0.9, 380)], level=[(0, -16), (0.2, 0), (0.5, -3), (0.98, -60)], attack=0.02, gain=-2, drive=7),
    layer("pour", noise("pink"), at=0.12, around=[(0, 1300), (0.35, 850), (0.95, 260)], q=1.3,
          level=[(0, -16), (0.18, 0), (0.6, -4), (1.0, -60)], attack=0.02, gain=-4),
    layer("embers", grains([(0, 40), (0.2, 140), (0.6, 30), (0.68, 0)], hz=(500, 1800), fall=(0.004, 0.014), spread=14), at=0.15, below=2400,
          fall=1.8, gain=-13),
    heard="r", level="signal", seconds=1.18, variants=2, air=-17, drive=4, vary=dict(pitch=90, gain=1.5, time=6, colour=16),
    listen_for="Does something heavy land and then pour itself into one enemy? Is it a daemon, or only a gust of fire?")

# Uneven gusts, each above the last. It is at its fullest as the game starts the roar, before this file ends,
# and falls only then: a fall that is over sooner leaves a hole, as the roar takes a moment to rise.
GROWS = [(0, -15), (0.35, -8), (0.6, -13), (1.05, -5), (1.3, -9), (1.8, -4), (2.05, -8), (2.55, -1.5), (2.7, -4), (3.0, 0), (3.03, -38),
         (3.05, -60)]
WHITEOUT = sound(
    "sp.whiteout",
    layer("wind", noise("pink"), around=[(0, 420), (0.35, 720), (0.6, 520), (1.05, 950), (1.3, 700), (1.8, 1250), (2.05, 950), (2.9, 1700)],
          q=0.8, level=GROWS, attack=0.02, gain=0),
    layer("deep", noise("brown"), above=90, below=[(0, 200), (2.9, 420)],
          level=[(0, -20), (1.0, -11), (2.0, -5), (3.0, 0), (3.03, -38), (3.05, -60)],
          attack=0.03, gain=-4, drive=3),
    layer("snow", grains([(0, 60), (1.5, 420), (3.0, 1300), (3.05, 0)], hz=(1400, 4200), fall=(0.004, 0.014), spread=16), below=5500,
          level=[(0, -20), (1.5, -8), (3.0, 0), (3.03, -38), (3.05, -60)], attack=0.02, gain=-9),
    layer("cold", tone([(0, note("D5")), (2.9, note("D5"))], fm=(1.414, [(0, 0.1), (2.9, 0.7)])),
          level=[(0, -40), (0.9, -14), (1.4, -18), (2.3, -4), (3.0, 0), (3.03, -38), (3.05, -60)], attack=0.05, gain=-17),
    heard="r", level="signal", seconds=3.1, air=-22, drive=2,
    standing={"CUT SHORT": "what the fade cuts is the echo of the fall, which lies more than 20 dB under the roar that has begun by then"},
    listen_for="Over amb.wind: is it a storm of its own that grows for three seconds? With sp.whiteout.roar at its end: does it lead into it?")

# tw.aerie.hit first, then its frost running outward: it thins and darkens as the ring leaves, and the glimmer opens note by note.
ICESHOCKWAVE = sound(
    "sp.iceshockwave",
    layer("thump", tone([(0, 230), (0.07, 82)]), attack=0.003, hold=0.03, fall=0.34, gain=1, drive=7),
    layer("snow", grains([(0, 1000), (0.09, 600), (0.2, 0)], hz=(500, 2400), fall=(0.005, 0.018), spread=14), below=2800, attack=0.003,
          fall=0.26, gain=0),
    layer("ring", noise("pink"), at=0.05, around=[(0, 420), (0.45, 1300), (1.7, 480)], q=1.1,
          level=[(0, -20), (0.45, 0), (0.85, -5), (1.3, -16), (1.85, -60)], attack=0.03, gain=-5),
    layer("creep", grains([(0, 60), (0.4, 300), (0.8, 180), (1.5, 25), (1.6, 0)], hz=(900, 3200), fall=(0.004, 0.014), spread=20),
          at=0.08, below=[(0, 3400), (1.7, 1300)], attack=0.35, fall=3.2, gain=-1),
    layer("glimmer", tone([(0, note("D5") * 1.02), (0.08, note("D5"))], fm=(1.414, [(0, 0.9), (0.5, 0.15)])), at=0.03, attack=0.03, hold=0.12,
          fall=1.2, gain=-11.5),
    layer("fifth", tone(note("A5")), at=0.17, attack=0.05, hold=0.1, fall=1.3, gain=-6),
    layer("ninth", tone(note("E6")), at=0.34, attack=0.07, hold=0.1, fall=1.2, gain=-10),
    heard="r", level="signal", seconds=1.95, variants=2, air=-15, drive=3, vary=dict(gain=1.5, time=6, colour=18),
    listen_for="After tw.aerie.hit: is it that frost, spreading over the whole board? Does it freeze, or only glitter?")

ICESHOCKWAVE_BARE = version(
    ICESHOCKWAVE, "bare", glimmer=None, fifth=None, ninth=None,
    listen_for="Against the first take, which has notes in its frost, where this has none: which one is the Aerie's magic?")

# The brand's breath and its falling third, from the Hexer's throw and hit, sinking in three waves onto those it curses.
HEX = sound(
    "sp.hex",
    layer("whisper", noise("pink"), around=[(0, 1050), (0.25, 780), (0.7, 380)], q=2.8,
          level=[(0, -14), (0.07, 0), (0.135, -18), (0.21, -1), (0.28, -18), (0.36, -2), (0.74, -60)], attack=0.012, gain=1),
    layer("breath", noise("pink"), above=1100, below=2600,
          level=[(0, -14), (0.05, 0), (0.12, -14), (0.19, -2), (0.27, -15), (0.35, -5), (0.55, -60)], attack=0.012, gain=-12),
    layer("ghost", tone([(0, note("A4")), (0.16, note("A4")), (0.34, note("F4")), (0.6, note("D4"))]), at=0.02, attack=0.04,
          level=[(0, -8), (0.2, 0), (0.36, -2), (0.72, -60)], gain=-8),
    layer("hollow", tone([(0, note("F3")), (0.35, note("D3"))], "triangle"), attack=0.04, level=[(0, -12), (0.33, 0), (0.75, -60)], gain=-7),
    layer("settle", tone([(0, 165), (0.08, 90)]), at=0.35, attack=0.012, hold=0.02, fall=0.3, gain=-3, drive=6),
    heard="n", level="signal", seconds=0.79, variants=3, air=-17, drive=2, vary=dict(gain=1.5, time=5, colour=14),
    listen_for="After tw.burst.throw.hexer and tw.burst.soul: is it the same curse, larger? Does it settle on them, or fly off?")

SOUNDS = [THUNDERSTRIKE, LIGHTFALL, LONGSHOT, LONGSHOT_ECHO, EFFIGY, SOULHUNT, WHITEOUT, ICESHOCKWAVE, ICESHOCKWAVE_BARE, HEX]
