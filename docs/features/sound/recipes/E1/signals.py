"""The signals of a wave, the lives and the level's end. Pitched ones take their notes from D Dorian and never vary in pitch."""
from kernel import CHIME, MALLET, grains, layer, noise, note, sound, strike, tone

LIFE_LOST = sound(
    "sig.life.lost",
    layer("knock", noise("brown"), above=120, below=700, attack=0.003, fall=0.08, gain=-7),
    layer("first", tone(note("F3"), "saw"), below=480, attack=0.008, hold=0.06, fall=0.4, gain=-1),
    layer("second", tone(note("D3"), "saw"), at=0.17, below=420, attack=0.01, hold=0.12, fall=0.7, gain=0),
    layer("wood", strike(note("D3"), MALLET, hard=0.3), at=0.17, attack=0.002, fall=0.3, gain=-9),
    layer("under", tone(note("D2")), at=0.17, attack=0.012, hold=0.1, fall=0.5, gain=-7),
    heard="n", level="signal", seconds=0.8, variants=3, air=-18, drive=3,
    vary=dict(gain=2, time=8, colour=20),
    listen_for="In the middle of a wave: is it known at once for a loss, on the laptop too? Is it ever harsh?")

WAVE_START = sound(
    "sig.wave.start",
    layer("one", tone(note("D4"), "saw"), below=[(0, 700), (0.05, 1500), (0.2, 900)], attack=0.012, hold=0.07, fall=0.3, gain=-4),
    layer("two", tone(note("G4"), "saw"), at=0.14, below=[(0, 800), (0.05, 1800), (0.2, 1000)], attack=0.012, hold=0.07, fall=0.3,
          gain=-3),
    layer("three", tone(note("A4"), "saw"), at=0.28, below=[(0, 800), (0.18, 2400), (0.7, 900)], attack=0.018, hold=0.24, fall=0.6,
          gain=0),
    layer("under", tone(note("D3"), "triangle"), at=0.28, attack=0.03, hold=0.2, fall=0.6, gain=-7),
    # The towers wake in a ripple under the last note.
    layer("wake", grains([(0, 14), (0.5, 26), (0.6, 0)], hz=(700, 2600), fall=(0.015, 0.05), spread=10), at=0.2, fall=1.6, gain=-15),
    heard="r", level="signal", seconds=1.15, variants=2, air=-17, drive=2, vary=dict(gain=2, time=7, colour=25),
    listen_for="Both variants after each other: do they state the same call? Does it call or alarm? Can it be heard twenty times "
               "in a level?")

# The call's three notes turned back, slower at the end, and darker.
WAVE_CLEAR = sound(
    "sig.wave.clear",
    layer("one", tone(note("A4"), "saw"), below=[(0, 800), (0.05, 1700), (0.2, 800)], attack=0.014, hold=0.07, fall=0.3, gain=-3),
    layer("two", tone(note("G4"), "saw"), at=0.16, below=[(0, 700), (0.05, 1500), (0.2, 700)], attack=0.014, hold=0.07, fall=0.32, gain=-3),
    layer("three", tone(note("D4"), "saw"), at=0.34, below=[(0, 600), (0.1, 1300), (0.7, 450)], attack=0.02, hold=0.2, fall=0.75, gain=0),
    layer("under", tone(note("D3"), "triangle"), at=0.34, attack=0.04, hold=0.2, fall=0.75, gain=-5),
    heard="r", level="signal", trim=-1, seconds=1.2, air=-16, drive=2,
    listen_for="After sig.wave.start: is it the answer to that call? Does it settle?")

BONUS = sound(
    "sig.bonus",
    layer("one", strike(note("D5"), MALLET, hard=0.4), attack=0.002, hold=0.004, fall=0.22, gain=-3),
    layer("two", strike(note("A5"), MALLET, hard=0.45), at=0.085, attack=0.002, hold=0.004, fall=0.36, gain=0),
    layer("ring", tone(note("A5"), "triangle"), at=0.085, attack=0.006, hold=0.03, fall=0.4, gain=-5),
    layer("shine", strike(note("D6"), CHIME, hard=0.2), at=0.09, attack=0.002, fall=0.22, gain=-15),
    heard="r", level="signal", trim=-3, seconds=0.49, air=-18,
    listen_for="Right after sig.wave.clear: do the two go together? Is it small enough?")

# sig.life.lost, then what it leaves hanging: a second over the root that does not come down.
LIFE_LAST = sound(
    "sig.life.last",
    layer("knock", noise("brown"), above=120, below=700, attack=0.003, fall=0.09, gain=-7),
    layer("first", tone(note("F3"), "saw"), below=520, attack=0.008, hold=0.07, fall=0.42, gain=-1),
    layer("second", tone(note("D3"), "saw"), at=0.2, below=480, attack=0.01, hold=0.14, fall=0.8, gain=0),
    layer("under", tone(note("D2")), at=0.2, attack=0.012, hold=0.16, fall=0.8, gain=-5, drive=4),
    layer("knock2", noise("brown"), at=0.62, above=120, below=600, attack=0.003, fall=0.09, gain=-8),
    layer("third", tone(note("D3"), "saw"), at=0.62, below=520, attack=0.01, hold=0.14, fall=0.85, gain=-1),
    layer("under2", tone(note("D2")), at=0.62, attack=0.012, hold=0.14, fall=0.8, gain=-6, drive=4),
    layer("hang", tone(note("E4"), "triangle"), at=0.62, attack=0.05, hold=0.2, fall=0.75, gain=-6),
    heard="r", level="signal", seconds=1.6, air=-17, drive=3,
    listen_for="After sig.life.lost: is it more than another loss, a warning? Is it ever an alarm?")

DEFEAT = sound(
    "sig.defeat",
    layer("one", tone([(0, note("A3")), (0.55, note("A3"))], "saw"), below=[(0, 350), (0.15, 1100), (0.6, 500)], attack=0.05, hold=0.3,
          fall=0.6, gain=-2),
    layer("two", tone(note("G3"), "saw"), at=0.55, below=[(0, 350), (0.15, 1000), (0.6, 450)], attack=0.05, hold=0.3, fall=0.6, gain=-2),
    layer("three", tone(note("F3"), "saw"), at=1.1, below=[(0, 350), (0.15, 900), (0.7, 400)], attack=0.05, hold=0.35, fall=0.7, gain=-1),
    layer("four", tone(note("E3"), "saw"), at=1.75, below=[(0, 320), (0.25, 850), (1.8, 260)], attack=0.08, hold=0.5, fall=1.7, gain=0),
    layer("bass", tone(note("D2"), "saw"), below=260, attack=0.08, hold=1.2, fall=0.9, gain=-4),
    layer("bass2", tone(note("A2"), "saw"), at=1.75, below=300, attack=0.1, hold=0.5, fall=1.6, gain=-5),
    layer("air", noise("pink"), at=1.7, above=250, below=[(0, 1200), (1.8, 300)], attack=0.3, hold=0.2, fall=1.6, gain=-20),
    heard="r", level="big", trim=-1, seconds=3.9, air=-14, drive=2,
    listen_for="Is it a loss without a scolding? Is it left open at its end? Beside sig.victory: do both belong to one game?")

SOUNDS = [LIFE_LOST, WAVE_START, WAVE_CLEAR, BONUS, LIFE_LAST, DEFEAT]
