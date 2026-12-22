"""The signals of a wave, the lives and the level's end. Pitched ones take their notes from D Dorian and never vary in pitch."""
from kernel import MALLET, layer, noise, note, sound, strike, tone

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

SOUNDS = [LIFE_LOST]
