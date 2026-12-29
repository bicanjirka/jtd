"""Three pieces for the second half of The Amber Hive, the Swarming: the queen is awake, the village stands empty, and what is alive now is the comb.
Each is one stem, whole alone and as long as it would play, so that the one the owner chooses is finished.

WHAT THEY SHARE
Psychill at its calm end: held chords, long echoes, wood that is struck and plucked, and a slow beat that is there for a part of the piece only. All three
are carried by a hum of many wings on the notes that bees do hum, about A3, instead of a synthesizer's pad alone. No cello and no acid line leads.
What is left of the Queen's Song (`queens_song.py`) comes over it far slower than the tavern sang it: its call, D F G A, and its refrain, D C B C A.
A cell of the comb has six sides, so the plucked figure goes round in sixes under a beat of four, and only every third bar begins as the first did.

THE THREE, one direction each
  comb    The hive at work. A kalimba's sixes come out of the hum, a slow beat and a warm bass join them for the middle, a pan flute remembers
          the song. 84 BPM, 44 bars, 16 of them with the beat.
  amber   The queen breathes, one breath in two bars. Pads, rubbed glass and a slow figure, the slowest of the three, close to the pace of The Last Hour; a double heartbeat
          and a hand drum only in its middle. 63 BPM, 32 bars.
  flight  The swarm on the wing, the quickest. A soft bass that rolls in sixteenths, bows that tremble, a kalimba and a flute that has the whole refrain;
          for eight bars nothing but wings. 98 BPM, 48 bars, 16 of them with the beat.
"""

import numpy as np

from recipes.M4.hour_sketches import LOUDNESS
from recipes.M5.night_sketches import Echoing
from recipes.M6.monolith_sketches import Ground, tuned
from recipes.M8.queens_song import CALL, REFRAIN
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, held, line, pitch
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, Score, asked, publish

KALIMBA, MARIMBA, HARP = (0, 108), (0, 12), (0, 46)
PAN_FLUTE, SHAKUHACHI, FLUTE, VOICES, BOWS = (17, 75), (17, 77), (17, 73), (17, 53), (21, 44)
SIDES = (0, 3, 1, 4, 2, 5)


def cells(ground, first, last, sides, velocity=0.5, gate=2):
    """The notes of a bar's chord in two octaves, one to a sixteenth, round and round in sixes; `sides` says which of the six sound."""
    notes = []
    for step in range((last - first + 1) * 16):
        side = step % 6
        if side in sides:
            at = (first - 1) * 4 + step / 4
            chord = ground.high[int(at // 4) + 1][:3]
            notes.append(Note(at, gate / 4, [*chord, *(p + 12 for p in chord)][SIDES[side]], velocity + (0.12 if side == 0 else 0)))
    return notes


def drums(name, bars):
    return {bar: [pitch(name), pitch(name) + 5, pitch(name) + 12] for bar in range(1, bars + 1)}


def humming(bars, *names, every=8):
    """Voices that are taken anew every so many bars, no two at once."""
    return [Note((first * 4 + k * 2) % (bars * 4), every * 4, pitch(p), 0.6) for k, p in enumerate(names) for first in range(0, bars, every)]


def breath(beats_a_breath, least):
    return lambda beats: least + (1 - least) * (0.5 - 0.5 * np.cos(2 * np.pi * beats / beats_a_breath)) ** 1.3


# comb -----------------------------------------------------------------------------------------------------------------

DORIAN, OPEN, WARM, BRIGHT = (('D F A C E G', 'D2 A2', 'A3 C4 E4'), ('A C E G D', 'A1 E2', 'G3 C4 E4'), ('F A C E G', 'F1 C2', 'A3 C4 G4'), ('G B D A F', 'G1 D2', 'A3 B3 D4'))
UNDER_F = ('D F A C G', 'D2 A2', 'A3 C4 F4')
"""Where the call comes to its F, no E is held under it."""
C = Ground([(8, *DORIAN), (4, *UNDER_F), (2, *WARM), (2, *BRIGHT), (2, *DORIAN), (2, *OPEN), (2, *WARM), (2, *BRIGHT), (2, *DORIAN), (2, *OPEN), (2, *BRIGHT), (2, *WARM), (2, *DORIAN), (2, *UNDER_F), (2, *WARM), (2, *OPEN), (4, *DORIAN)])
C_FLUTE = line("""r:4 | r:4 | r:4 | r:4 | r:4 | r:4 | r:4 | r:4 | p D4:1.5 F4:1 G4:1.5 | A4:3 r:1 | r:4 | r:4 | mp D5:1 C5:.5 B4:.5 C5:1 A4:1~ | A4:2 r:2 | r:4 | r:4 |
                  r:4 | r:4 | r:4 | r:4 | mp D4:1 F4:.5 G4:.5 A4:2~ | A4:1 G4:1 E4:2 | r:4 | r:4 | mf A4:1.5 B4:.5 C5:1 D5:1 | E5:2 D5:1 C5:1 | A4:3 r:1 | r:2 G4:1 A4:1 | B4:2 A4:2~ | A4:2 r:2 | mp D5:1 C5:.5 B4:.5 C5:1 A4:1~ | A4:2 r:2 |
                  r:4 | r:4 | p D4:1.5 F4:1 G4:1.5 | A4:3 r:1 | r:4 | r:4 | G4:2 E4:2 | D4:3 r:1 | r:4 | r:4 | r:4 | r:4""")
COMB = [
    Part('wings', 'bed', made.hum(), tuned(humming(40, 'A3', 'D3', 'D4') + [Note(160, 16, pitch(p), 0.55) for p in ('A3', 'D3')], ((1, 0.8), (7, 1), (13, 0.6), (17, 0.55), (32, 0.6), (35, 1.1), (41, 0.8), (45, 0.8))), -29, space=-8,
         tone={'highpass': 110, 'lowpass': 2600}, figure=True),
    Part('kalimba', 'bed', Echoing(*KALIMBA, beats=0.75, keep=0.45, wet=0.35), tuned(cells(C, 3, 8, (0, 3)) + cells(C, 9, 16, (0, 2, 3)) + cells(C, 17, 32, (0, 2, 3, 5)) + cells(C, 33, 38, (0, 3)) + cells(C, 39, 43, (0,)),
         ((3, 0.6), (9, 0.8), (17, 0.9), (25, 1), (33, 0.8), (43, 0.6))), -27.5, pan=-0.22, space=-9, figure=True),
    Part('marimba', 'bed', Sampled(*MARIMBA), C.steps(21, 32, ['..0. .... ..1. ....', '..0. .... ..1. .2..'], C.high, gate=2, velocity=0.42), -33, pan=0.35, space=-8, tone={'lowpass': 3000}, figure=True),
    Part('pad', 'bed', made.pad(bright=720, attack=2.2, release=2.6, cents=7, drift=0.6), tuned(C.pad(1, 44), ((1, 0.8), (13, 1), (25, 1.1), (33, 1), (41, 0.8), (45, 0.8))), -30, space=-7, lean_ms=-200, tone={'highpass': 150}),
    Part('pan flute', 'bed', Echoing(*PAN_FLUTE, ((1, 0.6), (9, 0.6), (21, 0.72), (26, 0.9), (31, 0.66), (45, 0.6)), beats=1.5, keep=0.5, wet=0.32), C_FLUTE, -26.5, pan=0.14, space=-5, lean_ms=-50, tone={'lowpass': 4500}, lead=True),
    Part('warm bass', 'bed', made.pulse(shut=125, wide=300, close_ms=380, release=0.2, cents=3), C.steps(13, 16, ['0... .... .... ....'], C.low, gate=10, velocity=0.45)
         + C.steps(17, 32, ['0... ...0 .... 2...', '0... ...0 ..1. ....'], C.low, gate=2.6, velocity=0.55), -25, space=None, tone={'highpass': 32}, figure=True),
    Part('kick', 'bed', made.boom(ring=0.36, drop=1.1, knock=0.2), tuned(C.steps(17, 32, ['a... .... ..0. ....', 'a... .... ..0. ...0'], drums('A1', 44), velocity=0.5), ((17, 0.7), (21, 1), (32, 0.9), (33, 0.9))), -27.5, space=-20,
         tone={'highpass': 36}, pitched=False),
    Part('hand drum', 'bed', made.skin(ring=0.24, slap=0.7), tuned(C.steps(19, 32, ['.... a... .... a..0', '.... a..0 .... a...'], drums('D3', 44), velocity=0.4), ((19, 0.7), (25, 1), (33, 0.8))), -32, pan=0.1, space=-7,
         tone={'highpass': 150}, pitched=False),
    Part('seeds', 'bed', made.seeds(), tuned(C.steps(15, 34, ['0.a. 0.a0 0.a. 0.a.'], drums('D3', 44), velocity=0.36), ((15, 0.4), (21, 1), (32, 0.9), (35, 0.3))), -37.5, pan=0.34, space=-13, pitched=False),
]

# amber ----------------------------------------------------------------------------------------------------------------

FLAT = ('Bb D F A C', 'Bb1 F2', 'A3 D4 F4')
A = Ground([(4, *UNDER_F), (2, *FLAT), (2, 'A C E G D', 'A1 E2', 'G3 D4 E4'), (2, *DORIAN), (2, *FLAT), (2, *WARM), (2, 'C E G D A', 'C2 G2', 'G3 D4 E4'), (2, *UNDER_F), (2, *FLAT), (2, *WARM), (2, 'A C E G D', 'A1 E2', 'G3 D4 E4'),
            (4, *DORIAN), (2, *FLAT), (2, 'A C E G D', 'A1 E2', 'G3 D4 E4')])
A_GLASS = line("""r:4 | r:4 | p D4:4 | F4:4 | G4:4 | A4:4~ | A4:2 r:2 | r:4 | mp D5:2 C5:1 D5:1 | C5:2 A4:2~ | A4:4 | r:4 | r:4 | r:4 | r:4 | r:4 |
                  r:4 | r:4 | r:4 | r:4 | mp D4:2 F4:2 | G4:2 A4:2~ | A4:4~ | A4:1 r:3 | r:4 | p D5:4 | C5:4 | A4:4~ | A4:2 r:2 | r:4 | r:4 | r:4""")
A_BREATHED = line("""r:4 | r:4 | r:4 | r:4 | r:4 | r:4 | r:2 G4:1 E4:1 | D4:3 r:1 | r:4 | r:4 | r:4 | r:2 F4:1 G4:1 | mp A4:3 G4:1 | A4:1 C5:2 A4:1 | G4:3 E4:1 | D4:3 r:1 |
                     D4:1 F4:1 G4:1 A4:1~ | A4:2 r:2 | mf D5:1.5 C5:.5 D5:1 C5:1 | A4:3 r:1 | r:4 | r:4 | r:2 G4:1 A4:1 | E4:3 r:1 | r:4 | r:4 | r:4 | r:4 | p r:2 F4:2 | D4:3 r:1 | r:4 | r:4""")
AMBER = [
    Part('her breath', 'bed', made.shaped(made.pad(bright=820, attack=1.6, release=2.4, cents=6, drift=0.5), breath(8, 0.45)), A.pad(1, 32), -26.5, space=-7, lean_ms=-200, tone={'highpass': 130}),
    Part('wings', 'bed', made.shaped(made.hum(wings=11, bright=800), breath(8, 0.35)), tuned(humming(32, 'A3', 'D3'), ((1, 1), (9, 0.8), (17, 1), (25, 1.1), (33, 1))), -31, space=-7, tone={'highpass': 110, 'lowpass': 2000}, figure=True),
    Part('floor', 'bed', made.pad(bright=230, attack=1.4, release=2.0, cents=3, tilt=1.1), held([Note((b - 1) * 4, 4, A.low[b][0], 0.5) for b in range(1, 33)]), -32, space=None, lean_ms=-150, tone={'highpass': 34}),
    Part('rubbed glass', 'bed', made.glass(attack=0.7, release=2.2), A_GLASS, -28, pan=-0.2, space=-4, lean_ms=-120, tone={'lowpass': 4000}, lead=True),
    Part('shakuhachi', 'bed', Echoing(*SHAKUHACHI, ((1, 0.6), (13, 0.7), (19, 0.85), (24, 0.6), (33, 0.6)), beats=1, keep=0.5, wet=0.34), A_BREATHED, -28, pan=0.2, space=-4, lean_ms=-60, tone={'lowpass': 4200}, lead=True),
    Part('slow figure', 'bed', made.plucked(ring=2.4, bright=1400, damp=1.0), tuned(cells(A, 1, 32, (0,), velocity=0.44, gate=5), ((1, 0.8), (13, 1), (25, 0.85), (33, 0.8))), -30.5, pan=-0.3, space=-5, figure=True),
    Part('heart', 'bed', made.boom(ring=0.42, drop=0.9, knock=0.18), tuned(A.steps(13, 24, ['0.0. .... .... ....'], drums('A1', 32), velocity=0.55), ((13, 0.5), (16, 1), (24, 0.8), (25, 0.5))), -29, space=-18, tone={'highpass': 36}, pitched=False),
    Part('deep bass', 'bed', made.pulse(shut=115, wide=240, close_ms=500, release=0.3, cents=2), A.steps(13, 24, ['0... .... ..0. 2...', '0... .... ..1. ....'], A.low, gate=3.4, velocity=0.5), -27.5, space=None, tone={'highpass': 32}, figure=True),
    Part('hand drum', 'bed', made.skin(ring=0.3, slap=0.6), tuned(A.steps(13, 24, ['.... .... a... ..0.', '.... .... a... ...0'], drums('D3', 32), velocity=0.4), ((13, 0.6), (17, 1), (25, 0.7))), -32.5, pan=0.1, space=-5, tone={'highpass': 140},
         pitched=False),
    Part('seeds', 'bed', made.seeds(), tuned(A.steps(15, 24, ['0.0. a.0. 0.0. a.00'], drums('D3', 32), velocity=0.32), ((15, 0.4), (18, 1), (25, 0.5))), -41, pan=0.34, space=-10, pitched=False),
]

# flight ---------------------------------------------------------------------------------------------------------------

F = Ground([(4, *DORIAN), (4, *UNDER_F), (4, *UNDER_F), (2, *WARM), (2, *OPEN), (4, *DORIAN), (2, *WARM), (2, *BRIGHT), (2, 'D F A C E B', 'D2 A2', 'A3 C4 E4'), (2, 'C E G A D B F', 'C2 G2', 'G3 C4 E4'), (2, *WARM), (2, *BRIGHT), (4, *UNDER_F), (2, *WARM), (2, *OPEN),
            (1, *UNDER_F), (7, *DORIAN)])
F_FLUTE = line("""r:4 | r:4 | r:4 | r:4 | p D4:2 F4:1 G4:1 | A4:3 r:1 | r:4 | r:4 | r:4 | r:4 | mp D4:1 F4:.5 G4:.5 A4:2~ | A4:1 r:3 | r:2 C5:1 G4:1 | A4:3 r:1 | r:4 | r:4 |
                  r:4 | r:4 | r:4 | r:2 G4:1 A4:1 | mf C5:2 A4:2 | G4:1 A4:2 r:1 | B4:2 G4:1 A4:1~ | A4:2 r:2 | D5:1 C5:.5 B4:.5 C5:1 A4:1 | G4:.5 A4:.5 G4:.5 F4:.5 E4:2 | D5:1 C5:.5 B4:.5 C5:1 A4:1 | G4:3 r:1 | A4:1.5 B4:.5 C5:2 | A4:3 r:1 | B4:1 A4:1 G4:2 | A4:3 r:1 |
                  r:4 | r:4 | p D4:2 F4:1 G4:1 | A4:3 r:1 | r:4 | r:4 | r:4 | r:4 | mp D4:1 F4:.5 G4:.5 A4:2~ | A4:1 G4:1 E4:1 D4:1~ | D4:2 r:2 | r:4 | r:4 | r:4 | r:4 | r:4""")
ROLL = ['.000 .000 .000 .000', '.000 .000 .000 .002']
FLIGHT = [
    Part('rolling bass', 'bed', made.acid(95, 900, q=1.6, ms=90, release=0.03, drive=1.1), tuned(F.steps(17, 32, ROLL, F.low, gate=0.8, velocity=0.6),
         ((17, 0.35), (21, 0.8), (25, 1), (31, 0.9), (33, 0.4))), -29, space=-22, tone={'highpass': 36}, figure=True),
    Part('wings', 'bed', made.hum(wings=12, apart=34, unrest=0.75), tuned(humming(48, 'A3', 'D4', 'D3'), ((1, 0.9), (9, 0.6), (17, 0.5), (32, 0.55), (34, 1.1), (39, 1.1), (42, 0.6), (49, 0.9))), -29, space=-8,
         tone={'highpass': 120, 'lowpass': 3000}, figure=True),
    Part('trembling bows', 'bed', Sampled(*BOWS, ((1, 0.35), (5, 0.5), (9, 0.35), (21, 0.4), (29, 0.6), (33, 0.5), (36, 0.65), (41, 0.4), (49, 0.35))), F.pad(1, 48), -34, pan=0.2, space=-6, lean_ms=-90, tone={'highpass': 200, 'lowpass': 4500}),
    Part('kalimba', 'bed', Echoing(*KALIMBA, beats=0.75, keep=0.5, wet=0.4), tuned(cells(F, 1, 8, (0,)) + cells(F, 9, 20, (0, 2, 3)) + cells(F, 21, 32, (0, 2, 3, 5)) + cells(F, 33, 40, (0,)) + cells(F, 41, 46, (0, 3)),
         ((1, 0.7), (9, 0.85), (25, 1), (33, 0.75), (47, 0.65))), -28.5, pan=-0.25, space=-9, figure=True),
    Part('pad', 'bed', made.pad(bright=800, attack=1.8, release=2.2, cents=8, drift=0.6), tuned(F.pad(1, 48), ((1, 0.7), (17, 0.9), (29, 1.1), (37, 1), (49, 0.7))), -31, space=-7, lean_ms=-180, tone={'highpass': 160}),
    Part('flute', 'bed', Echoing(*FLUTE, ((1, 0.6), (17, 0.66), (25, 0.85), (32, 0.7), (35, 0.6), (49, 0.6)), beats=0.75, keep=0.5, wet=0.3), F_FLUTE, -27, pan=0.1, space=-6, lean_ms=-40, tone={'lowpass': 5000}, lead=True),
    Part('voices', 'bed', Sampled(*VOICES, ((1, 0.3), (24, 0.3), (29, 0.6), (33, 0.45), (38, 0.6), (41, 0.3), (49, 0.3))), F.pad(25, 40), -33, pan=-0.1, space=-5, lean_ms=-140, tone={'highpass': 160, 'lowpass': 3200}, doubles=('pad',)),
    Part('kick', 'bed', made.boom(ring=0.28, drop=1.5, knock=0.22), tuned(F.steps(17, 32, ['a... .... a... ....', 'a... .... a... ..0.'], drums('A1', 48), velocity=0.5), ((17, 0.7), (21, 0.95), (33, 1))), -27.5, space=-22, tone={'highpass': 36}, pitched=False),
    Part('hand drum', 'bed', made.skin(ring=0.2, slap=0.8), tuned(F.steps(19, 32, ['.... a..0 .... a...', '.... a... ..0. a.0.'], drums('D3', 48), velocity=0.4), ((19, 0.7), (25, 1), (33, 0.8))), -32, pan=0.1, space=-7, tone={'highpass': 150}, pitched=False),
    Part('seeds', 'bed', made.seeds(), tuned(F.steps(17, 34, ['0.a. 0.a. 0.a. 0.a0'], drums('D3', 48), velocity=0.36), ((17, 0.4), (21, 0.9), (32, 1), (35, 0.3))),
         -37.5, pan=0.32, space=-13, pitched=False),
]

# flight, as the owner wants it: its dry clicking is to be liquid as honey, warm as amber, and quieter ---------------------------------------

FALLING = {bar: [p + 12 for p in chord[:3]] for bar, chord in F.high.items()}
THICK = {bar: [p - 12 for p in chord[:3]] for bar, chord in F.high.items()}


def without(*names):
    return [part for part in FLIGHT if part.name not in names]


DRIPPING = [
    Part('thick drops', 'bed', made.honey(ms=260, sinks=5, closes=3, after=0.2), tuned(F.steps(19, 32, ['.... 0... .... ..1.', '.... 2... ...0 ....'], THICK, velocity=0.5), ((19, 0.7), (25, 1), (33, 0.8))), -37, pan=0.1, space=-6,
         tone={'highpass': 110, 'lowpass': 1500}, pitched=False),
    Part('small drops', 'bed', made.honey(ms=150), tuned(F.steps(17, 34, ['..0. .... .1.. ....', '.... ..2. .... 0...', '.0.. .... .... .2..'], FALLING, velocity=0.42), ((17, 0.5), (21, 0.9), (32, 1), (35, 0.4))), -37.5, pan=0.34, space=-6,
         tone={'highpass': 200, 'lowpass': 2400}, pitched=False),
]
"""The hand drum and the seeds go; the rest of the piece is as it was."""
HONEY = [*without('hand drum', 'seeds'), *DRIPPING]
SIXES = next(part for part in FLIGHT if part.name == 'kalimba')
"""The kalimba's sixes too, whose tines click at every note: the same notes on lumps of amber, quieter, with the same echoes."""
RESIN = [*without('hand drum', 'seeds', 'kalimba'), *DRIPPING, Part('amber lumps', 'bed', made.echoing(made.resin(), beats=0.75, keep=0.5, wet=0.4), SIXES.notes, -31, pan=-0.25, space=-9, tone={'highpass': 180, 'lowpass': 3600}, figure=True)]

SCALE = ('only the notes of D Dorian, and B flat where there is no B', lambda s: all(n.pitch % 12 in {0, 2, 4, 5, 7, 9, 10, 11} for p in s.parts if p.pitched for n in p.notes)
         and not any({10, 11} <= {n.pitch % 12 for p in s.parts if p.pitched for n in p.notes if n.start < b * 4 and n.end > b * 4 - 4} for b in range(1, s.clock.bars + 1)))
ANSWERS = {
    'rubs': 'chords with sevenths and ninths under a slow tune: neighbours touch in a soft pad, as they do in the calm music of the other levels',
    'outside': 'the hum, which stays on its notes while the chords go by, or the sixes of the figure',
    'parallels': 'layers of one held sound, whose shape moves as a whole',
    'muddy': 'the hum on D3 over the bass, soft and thin below',
}


def beaten(bars, by='kick'):
    """In how many bars the drum `by` is heard at all."""
    return lambda s: sum(any(p.name == by and int(n.start // 4) == b for p in s.parts for n in p.notes) for b in range(s.clock.bars)) == bars


def sketch(number, bpm, ground, parts, claims, luck=None):
    return Score(id=f'mus.swarm.sketch.{number}', clock=Clock(bpm=bpm, bars=ground.bars), key='D Dorian', stems=('bed',), chords=ground.chords, parts=parts,
                 space={'seconds': 3.4, 'dark_hz': 1700}, loudness=LOUDNESS, seed=9950 + (luck or number), claims=[SCALE, *claims], answers=ANSWERS)


SCORES = {
    'comb': sketch(1, 84, C, COMB, [("the song's call is remembered three times", lambda s: motif(C_FLUTE, CALL) == [9, 21, 35]), ('its refrain twice', lambda s: motif(C_FLUTE, REFRAIN) == [13, 31]), ('a beat in 16 bars of 44', beaten(16))]),
    'amber': sketch(2, 63, A, AMBER, [('the glass says the call, a bar to a note', lambda s: motif(A_GLASS, CALL) == [3, 21]), ('the heart beats in 12 bars of 32', beaten(12, 'heart'))]),
    'flight': sketch(3, 98, F, FLIGHT, [('the flute has the refrain twice', lambda s: motif(F_FLUTE, REFRAIN) == [25, 27]), ('a beat in 16 bars of 48', beaten(16))]),
    'honey': sketch(4, 98, F, HONEY, [('a beat in 16 bars of 48', beaten(16))], luck=3),
    'resin': sketch(5, 98, F, RESIN, [('a beat in 16 bars of 48', beaten(16))], luck=3),
}
LISTEN_FOR = {
    'comb': "The hive at work: a kalimba in sixes over a hum, a slow beat for the middle third, the tavern's song on a far pan flute. Is it alive, and is it calm?",
    'amber': 'Meant as the queen breathing, with a heartbeat and a hand drum only in the middle. Beside the music of The Last Hour: are they kin? Is it calm or too empty?',
    'flight': 'Meant as the swarm on the wing: a rolling bass for a third of it, trembling bows, a flute. Is it lively, or too much to build by? Does the bass lead?',
    'honey': 'Flight again, its hand drum and its seeds turned into thick drops, quieter. Was it these that clicked?',
    'resin': 'The same, and the kalimba that runs through nearly all of it is now soft lumps of amber, quieter too. Is it still the piece you chose?',
}

if __name__ == '__main__':
    import os

    take, only = asked('M8'), os.environ.get('ONLY', '').split()
    for key, score in SCORES.items():
        if only and key not in only:
            continue
        report(score)
        if take:
            publish(score, take, {'bed': {'category': 'music', 'source': 'recipes/M8/swarm_sketches.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)',
                                          'listen_for': LISTEN_FOR[key]}}, mixes=[])
