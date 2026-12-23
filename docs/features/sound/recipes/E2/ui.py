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

TIER = sound(
    "ui.tier",
    layer("thunk", strike(190, hard=0.3), attack=0.002, hold=0.005, fall=0.17, gain=-4),
    layer("one", tone(note("D5"), "triangle"), at=0.05, attack=0.008, hold=0.04, fall=0.3, gain=-4),
    layer("two", tone(note("A5"), "triangle"), at=0.15, attack=0.008, hold=0.04, fall=0.34, gain=-3),
    layer("three", tone(note("D6"), "triangle"), at=0.25, attack=0.01, hold=0.1, fall=0.55, gain=0),
    layer("glow", strike(note("D6"), MALLET, hard=0.35), at=0.25, attack=0.002, fall=0.5, gain=-7),
    layer("under", tone(note("D4"), "saw"), at=0.25, below=1400, attack=0.03, hold=0.1, fall=0.5, gain=-8),
    heard="r", level="act", seconds=0.8, air=-18, drive=2,
    listen_for="After ui.upgrade: is it the same kind of event, only larger and rarer?")

SELL = sound(
    "ui.sell",
    layer("one", tone(note("A5"), "triangle"), attack=0.008, hold=0.03, fall=0.2, gain=-3),
    layer("two", tone(note("D5"), "triangle"), at=0.11, attack=0.008, hold=0.05, fall=0.28, gain=0),
    layer("wood", strike(note("D5"), MALLET, hard=0.3), at=0.11, attack=0.002, fall=0.22, gain=-8),
    layer("crumbs", grains([(0, 90), (0.2, 30)], hz=(500, 1900), fall=(0.006, 0.022), spread=16), at=0.12, fall=0.35, gain=-15),
    heard="n", level="act", seconds=0.4, variants=2, air=-18, drive=2, vary=dict(gain=2, time=9, colour=20),
    listen_for="After ui.upgrade: is it the way back? Is it neutral, not a loss?")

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
