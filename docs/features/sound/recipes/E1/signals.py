"""The signals of a wave, the lives and the level's end. Pitched ones take their notes from D Dorian and never vary in pitch."""
from kernel import MALLET, grains, layer, noise, note, sound, strike, tone

LIFE_LOST = sound(
    "sig.life.lost",
    layer("knock", noise("brown"), above=120, below=700, attack=0.003, fall=0.08, gain=-7),
    layer("first", tone(note("F3"), "saw"), below=480, attack=0.008, hold=0.06, fall=0.4, gain=-1),
    layer("second", tone(note("D3"), "saw"), at=0.17, below=420, attack=0.01, hold=0.12, fall=0.7, gain=0),
    layer("wood", strike(note("D3"), MALLET, hard=0.3), at=0.17, attack=0.002, fall=0.3, gain=-9),
    layer("under", tone(note("D2")), at=0.17, attack=0.012, hold=0.1, fall=0.5, gain=-7),
    heard="n", level="signal", seconds=0.8, variants=3, air=-18, drive=3,
    vary=dict(gain=2, time=8, colour=20),
    listen_for="Two low notes falling, F to D: whether it is known at once for a loss in the middle of a wave, and never harsh.")

HORN = dict(shape="saw", voices=(-5, 4))

WAVE_START = sound(
    "sig.wave.start",
    layer("one", tone(note("D4"), **HORN), below=[(0, 700), (0.05, 1500), (0.2, 900)], attack=0.012, hold=0.07, fall=0.3, gain=-4),
    layer("two", tone(note("G4"), **HORN), at=0.14, below=[(0, 800), (0.05, 1800), (0.2, 1000)], attack=0.012, hold=0.07, fall=0.3,
          gain=-3),
    layer("three", tone(note("A4"), **HORN), at=0.28, below=[(0, 800), (0.18, 2400), (0.7, 900)], attack=0.018, hold=0.24, fall=0.6,
          gain=0),
    layer("under", tone(note("D3"), "triangle"), at=0.28, attack=0.03, hold=0.2, fall=0.6, gain=-7),
    # The towers wake in a ripple under the last note.
    layer("wake", grains([(0, 14), (0.5, 26), (0.6, 0)], hz=(700, 2600), fall=(0.015, 0.05), spread=10), at=0.2, fall=1.6, gain=-15),
    heard="r", level="signal", seconds=1.15, variants=2, air=-17, drive=2, vary=dict(gain=2, time=7, colour=25),
    listen_for="Three notes rising, D, G, A, the last one held: whether it calls without alarming, and whether it can be "
               "heard twenty times in a level.")

SOUNDS = [LIFE_LOST, WAVE_START]
