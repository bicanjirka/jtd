"""The player's actions. Pitched ones take their notes from D Dorian and never vary in pitch."""
from kernel import CHIME, MALLET, grains, layer, noise, note, sound, strike, tone

# The owner on round 1's thunk: "make sound like a shovel digging into the ground". The blade goes in, the earth gives, crumbs
# fall back. That takes longer than the brief's 0.3 s.
BUILD = sound(
    "ui.build",
    layer("grit", grains([(0, 500), (0.1, 1100), (0.2, 300)], hz=(500, 3200), fall=(0.003, 0.012), spread=20), below=3600,
          level=[(0, -20), (0.07, -4), (0.115, 0), (0.16, -9), (0.24, -60)], attack=0.004, gain=0),
    layer("blade", noise("pink"), around=[(0, 1300), (0.12, 2300)], q=1.4, level=[(0, -22), (0.1, 0), (0.13, -8), (0.18, -60)],
          attack=0.004, gain=-8),
    layer("earth", noise("pink"), at=0.085, above=80, below=[(0, 700), (0.12, 260)], attack=0.012, hold=0.025, fall=0.2, gain=0, drive=4),
    layer("crumbs", grains([(0, 60), (0.06, 150), (0.25, 25)], hz=(350, 1800), fall=(0.006, 0.025), spread=16), below=2400, at=0.2,
          fall=0.5, gain=-9),
    heard="n", level="act", seconds=0.5, variants=3, air=-20, drive=2,
    vary=dict(gain=2, time=14, colour=18),
    listen_for="Is it a shovel going into the ground, or only a scrape? Against the other version: which of the two digs?")

# The owner on round 2: "just two tones, shorter". A fourth up to D, each tone struck once.
TIER = sound(
    "ui.tier",
    layer("one", tone(note("A4"), "triangle"), attack=0.006, hold=0.03, fall=0.2, gain=-3),
    layer("wood", strike(note("A4"), MALLET, hard=0.3), attack=0.002, fall=0.16, gain=-8),
    layer("two", tone(note("D5"), "triangle"), at=0.11, attack=0.006, hold=0.05, fall=0.31, gain=0),
    layer("wood2", strike(note("D5"), MALLET, hard=0.3), at=0.11, attack=0.002, fall=0.26, gain=-6),
    heard="r", level="act", seconds=0.42, air=-18, drive=2,
    listen_for="Two tones and no more: is it short enough? After ui.upgrade: is it still the larger event?")

# The owner on round 2: "deeper sound, cash back sound, coins in the sack". Coins slide in, muffled by the cloth, and the sack
# comes down in the hand. No tones: a coin's partials are in no simple ratio.
COIN = (1, 1.58, 2.24, 2.92)


def coin(name, at, hz, gain):
    return layer(name, strike(hz, COIN, hard=0.55, damp=0.7), at=at, attack=0.0015, fall=0.11, below=2600, gain=gain)


SELL = sound(
    "ui.sell",
    coin("coin1", 0, 890, -7), coin("coin2", 0.045, 1130, -4), coin("coin3", 0.075, 760, -3), coin("coin4", 0.125, 980, -2),
    coin("coin5", 0.16, 690, -3), coin("coin6", 0.215, 840, -7),
    layer("slide", grains([(0, 120), (0.12, 260), (0.2, 60)], hz=(500, 1700), fall=(0.005, 0.02), spread=16), below=2200, fall=0.5, gain=-9),
    layer("sack", noise("pink"), at=0.14, above=90, below=[(0, 650), (0.1, 260)], attack=0.006, hold=0.02, fall=0.2, gain=-1, drive=3),
    layer("weight", tone([(0, 135), (0.07, 88)]), at=0.142, attack=0.005, hold=0.02, fall=0.2, gain=-1, drive=6),
    heard="n", level="act", seconds=0.45, variants=2, air=-20, drive=2, vary=dict(pitch=60, gain=2.5, time=12, colour=16),
    listen_for="Are they coins that drop into a sack, and is it deep enough? Against the other version: which one pays you back?")

REFUSE = sound(
    "ui.refuse",
    layer("first", strike(165, hard=0.25), attack=0.003, hold=0.004, fall=0.1, gain=-1),
    layer("again", strike(150, hard=0.25), at=0.1, attack=0.003, hold=0.006, fall=0.12, gain=0),
    layer("pad", noise("pink"), above=200, below=800, attack=0.003, fall=0.05, gain=-9),
    layer("pad2", noise("pink"), at=0.1, above=200, below=750, attack=0.003, fall=0.055, gain=-9),
    heard="n", level="act", trim=-2, seconds=0.25, variants=2, air=-22, drive=3, vary=dict(pitch=60, gain=1.5, time=8, colour=18),
    listen_for="Does it say no without scolding? Are two taps heard, not one?")

SPELL_READY = sound(
    "ui.spell.ready",
    layer("chime", tone(note("D5")), attack=0.006, hold=0.03, fall=0.6, gain=0),
    layer("shine", strike(note("D5"), CHIME, hard=0.25, damp=1.2), attack=0.003, fall=0.5, gain=-8),
    layer("fifth", tone(note("A5")), at=0.05, attack=0.01, hold=0.02, fall=0.42, gain=-10),
    layer("under", tone(note("D4"), "triangle"), attack=0.012, hold=0.03, fall=0.5, gain=-7),
    heard="n", level="act", trim=-2, seconds=0.5, air=-18,
    listen_for="In a wave: is it noticed without calling away from the board? Does it sit in the music?")

SOUNDS = [BUILD, TIER, SELL, REFUSE, SPELL_READY]
