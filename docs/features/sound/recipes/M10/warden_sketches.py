"""Two sketches for the Warden's fight, which ends The Amber Hive: drum and bass, which the owner chose, once liquid and once neuro. Each is one piece
that goes once through her whole fight, so that both can be judged as a fight and not as a loop.

WHY DRUM AND BASS
It is felt at 84 or at 168 beats, so she can walk at the one and run at the other, twice as fast, while the clock stands. Its bass is sawtooths that beat
against each other: here it is the hum of her wings. Its many small drums are the brood round one slow queen.

WHAT BOTH DO, 168 BPM
  The drums are of the hive: a lump of resin that cracks for the snare, skins, seeds; no machine's kit. The Queen's Song (`queens_song.py`) is hers at last:
  its call as she walks, in pieces while she lies sealed, and whole, all sixteen bars at half its pace, as she runs.

  bars   1-4   she comes         21-27  sealed: 10 seconds, a heart    36-37  the game stands still    70-75  she falls
         5-20  walks, half time  28-35  walks, more of her brood       38-69  runs, full time

THE TWO
  liquid  Warm and sad: rolling low bass, wide chords, lumps of amber that go round in sixes, a viola that sings. The song keeps its bright sixth (D Dorian).
  neuro   Dark and hard: the buzz of the bass talks, rough sounds answer it from side to side, the wings themselves sing. The song has fallen
          to Phrygian: B is B flat, E is E flat.
"""

from dataclasses import dataclass, replace

import numpy as np

from recipes.M5.night_sketches import Echoing, drum, echo
from recipes.M6.monolith_sketches import Ground, riffs, tuned
from recipes.M8.queens_song import CALL, REFRAIN, SONG, sung
from recipes.M8.swarm_sketches import cells
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, held, line, pitch
from recipes.music.review import motif, report
from recipes.music.sampler import LEAD_IN, Sampled
from recipes.music.score import Once, Part, Score, asked, publish

LOUDNESS = -19.1
COMES, WALKS, SEALED, AGAIN, TURNS, RUNS, FALLS = (1, 4), (5, 20), (21, 27), (28, 35), (36, 37), (38, 69), (70, 75)
SECOND_HALF = RUNS[0] + 16
BARS = 79
VIOLA, TROMBONES, FLUTE, STRINGS, FAST_CELLI, BOWS = (17, 41), (17, 57), (17, 73), (17, 49), (41, 48), (21, 44)


def beat(bar):
    return (bar - 1) * 4


def aside(hits, deep=0.6, back=0.3):
    """Steps aside for each of `hits` and is back after some `back` beats."""
    at = np.array(sorted(hit.start for hit in hits))

    def gain(beats):
        last = np.searchsorted(at, beats, 'right') - 1
        since = np.where(last >= 0, beats - at[np.maximum(last, 0)], 99)
        return 1 - deep * np.exp(-since / back)

    return gain


@dataclass(frozen=True)
class Under(Echoing):
    """A sampled part with echoes that steps aside for the drums."""

    gain: object = None

    def play(self, notes, clock):
        sound = super().play(notes, clock)
        soft = np.hanning(int(0.01 * clock.rate))
        return sound * np.convolve(self.gain(np.arange(len(sound)) / clock.beat - LEAD_IN), soft / soft.sum(), 'same')[:, None]


def legato(notes, most, gap=0.06):
    """Each note held until just before the next, at most `most` beats."""
    notes = sorted(notes, key=lambda n: n.start)
    return [replace(n, length=min(most, after.start - n.start - gap if after else most)) for n, after in zip(notes, [*notes[1:], None])]


def silenced(notes):
    """Nothing low rings on into the amber, the standstill or the fall."""
    ends = [beat(bar) - 0.1 for bar in (SEALED[0], TURNS[0], FALLS[0])]
    return [replace(n, length=min([n.length, *(end - n.start for end in ends if n.start < end)])) for n in notes]


def together(*lines):
    return sorted((n for notes in lines for n in notes), key=lambda n: (n.start, n.pitch))


def loud(notes, factor):
    return [replace(n, velocity=min(1.0, n.velocity * factor)) for n in notes]


def lower(notes, least='D1'):
    """An octave down, where that is not under `least`."""
    return [replace(n, pitch=n.pitch - 12 if n.pitch - 12 >= pitch(least) else n.pitch) for n in notes]


def roll(at, steps, first=0.3, last=0.8, note='G3'):
    return [Note(at + k / 4, 0.2, pitch(note), first + (last - first) * k / max(1, steps - 1)) for k in range(steps)]


# The drums, sixteen steps a bar. As she walks a bar is half of what is felt as one; as she runs it is one.
STEPS_SLOW = ['a... .... .... ....', 'a... .... .... ..0.', 'a... .... .... ....', 'a... ..0. .... ....']
BACK_SLOW = ['.... .... a... ....']
STEPS_FAST = ['a... .... ..a. ....', 'a... .... ..a. ....', 'a... .... ..a. ....', 'a... ..0. ..a. ....']
STEPS_WILD = ['a... .... ..a. ....', 'a.0. .... ..a. ....', 'a... .... .0a. ....', 'a... ..a. ..a. ..0.']
BACK_FAST = ['.... a... .... a...']
GHOSTS_SLOW = ['.... ...0 .... ..0.', '...0 .... .... .0..']
GHOSTS_FAST = ['.... ...0 .0.. ...0', '..0. ...0 .0.. ....', '.... ...0 .0.. ..00', '..0. .0.. .0.. .0.0']
"""Soft strokes between the loud ones, which make two strokes a bar into a break."""


class Drums:
    """What is struck, and where. `wild` breaks the pattern up in the second half of her run."""

    def __init__(self, ground, wild):
        on, low, mid = ground.steps, drum('A1', BARS), drum('G3', BARS)
        z = RUNS[1]
        self.kick = together(on(*WALKS, STEPS_SLOW, low, velocity=0.62), on(*AGAIN, STEPS_SLOW, low, velocity=0.66), on(RUNS[0], SECOND_HALF - 2, STEPS_FAST, low, velocity=0.66),
                             on(SECOND_HALF - 1, SECOND_HALF - 1, ['a... .... .... ....'], low, velocity=0.66), on(SECOND_HALF, z, STEPS_WILD if wild else STEPS_FAST, low, velocity=0.68), [Note(beat(FALLS[0]), 1, pitch('A1'), 0.9)])
        self.back = together(on(WALKS[0] + 2, WALKS[1], BACK_SLOW, mid, velocity=0.55), on(*AGAIN, BACK_SLOW, mid, velocity=0.62), on(RUNS[0], SECOND_HALF - 2, BACK_FAST, mid, velocity=0.66), on(SECOND_HALF, z, BACK_FAST, mid, velocity=0.7),
                             roll(beat(TURNS[1]) + 1, 12), roll(beat(SECOND_HALF - 1) + 2, 8, 0.4, 0.75))
        self.ghosts = together(on(WALKS[0] + 8, WALKS[1], GHOSTS_SLOW, mid, velocity=0.24), on(*AGAIN, GHOSTS_FAST, mid, velocity=0.26), on(*RUNS, GHOSTS_FAST, mid, velocity=0.3))
        self.skins = together(on(*WALKS, ['.... ..0. ...1 ....', '..0. .... .... 1.0.'], drum('D3', BARS), velocity=0.42), on(*AGAIN, ['..0. .01. ...1 ..0.', '..0. ..1. .0.. 1.01'], drum('D3', BARS), velocity=0.44),
                              on(*RUNS, ['..0. ..1. ...0 ..1.', '..0. .1.. ..0. .0.1'], drum('D3', BARS), velocity=0.42))
        self.seeds = together(on(WALKS[0] + 4, WALKS[1], ['0... a... 0... a.0.'], mid, velocity=0.36), on(*AGAIN, ['0.0. a.0. 0.0. a.00'], mid, velocity=0.4), on(*RUNS, ['0.a. 0.a. 0.a0 0.a.'], mid, velocity=0.44))
        self.hats = together(on(*AGAIN, ['..0. ..0. ..0. ..0.'], mid, velocity=0.4), on(*RUNS, ['..a. ..a. ..a. ..a.'], mid, velocity=0.4))
        self.splashes = [Note(beat(bar), 4, 60, v) for bar, v in ((WALKS[0], 0.5), (AGAIN[0], 0.7), (RUNS[0], 0.95), (RUNS[0] + 8, 0.55), (SECOND_HALF, 0.95), (SECOND_HALF + 8, 0.6), (FALLS[0], 0.9))]
        self.hits = together([n for n in self.kick if n.velocity > 0.5], [n for n in self.back if n.velocity > 0.6])

    def parts(self, crack, kick, top, dust):
        return [
            Part('kick', 'fight', made.boom(ring=0.24, drop=2.1, knock=0.5), self.kick, kick, space=None, tone={'highpass': 36}, pitched=False),
            Part('resin crack', 'fight', made.crack(high=dust, dry=0.6), self.back, crack, space=-15, tone={'highpass': 120}, pitched=False),
            Part('soft cracks', 'fight', made.crack(ring=0.09, dry=0.6, ms=60, high=dust - 1500, flakes=2), self.ghosts, crack - 12, pan=-0.12, space=-14, tone={'highpass': 200}, pitched=False),
            Part('skins', 'fight', made.skin(ring=0.2, slap=0.7), self.skins, crack - 9, pan=0.22, space=-12, tone={'highpass': 120}, pitched=False),
            Part('seeds', 'fight', made.seeds(low=3400, high=7200, ms=42), self.seeds, top, pan=0.3, space=-18, pitched=False),
            Part('hats', 'fight', made.hat(ms=70, low=4800, high=9500), self.hats, top - 1, pan=-0.2, space=-18, pitched=False),
            Part('splash', 'fight', made.hat(ms=1500, low=1600, high=7000), self.splashes, -33.5, space=-8, pitched=False),
            Part('heart', 'fight', made.boom(ring=0.4, drop=0.7, knock=0.12), [Note(beat(SEALED[0]) + 4 * k + s, 1, pitch('A1'), v) for k in range(7) for s, v in ((0, 0.75), (0.75, 0.5))], -27, space=-14, tone={'highpass': 32, 'lowpass': 500}, pitched=False),
            Part('gulps', 'fight', made.honey(ms=420, sinks=6, closes=4, after=0.25), [Note(beat(SEALED[0]) + 4 * k + 2, 1, pitch(p), 0.5 + 0.05 * k) for k, p in enumerate(('D3', 'F3', 'D3', 'G3', 'F3', 'A3', 'C4'))], -31, pan=-0.15, space=-6,
                 tone={'highpass': 90, 'lowpass': 1600}, pitched=False),
            Part('riser', 'fight', made.sweep(140, 3200, hollow=0.8), [Note(beat(b), n, 60, v) for b, n, v in ((3, 8, 0.5), (SEALED[1] - 1, 8, 0.7), (TURNS[0], 8, 0.9), (SECOND_HALF - 2, 8, 0.45))], -31.5, space=-8, pitched=False),
            Part('deep hit', 'fight', made.boom(ring=2.4, drop=0.9, knock=0.3), [Note(beat(b), 5, pitch('D2'), v) for b, v in ((WALKS[0], 0.8), (SEALED[0], 1), (TURNS[0], 0.8), (RUNS[0], 0.7), (FALLS[0], 1))], -28, space=-7, tone={'highpass': 28}, pitched=False),
            Part('floor falls in', 'fight', made.zap(top=800, ms=1600, fall_ms=480), [Note(beat(b), 4, pitch('D2'), v) for b, v in ((SEALED[0], 0.8), (FALLS[0], 0.8))], -32, space=-5, pitched=False),
        ]


def wings(names, high, last):
    """Her hum: all of it as she comes and while she lies sealed, only its `high` notes where the bass runs under it; as she falls it goes voice by voice, the ones in `last` last."""
    spans = [(1, 4), (5, 12), (13, 20), (21, 27), (28, 37), (38, 45), (46, 53), (54, 61), (62, 69)]
    notes = [Note(beat(a), (z + 1 - a) * 4, pitch(p), 0.55) for a, z in spans for p in (names if (a, z) in (COMES, SEALED) else high)]
    return together(notes, [Note(beat(FALLS[0]), 4 + 4 * k, pitch(p), 0.6) for k, p in enumerate(last)])


HUMS = ((1, 0.7), (4, 1.1), (5, 0.7), (20, 0.75), (21, 1.35), (27.9, 1.35), (28, 0.8), (35.9, 0.85), (36, 1.3), (37.9, 1.3), (38, 0.75), (69, 0.8), (70, 1.3), (80, 1.2))

# liquid ---------------------------------------------------------------------------------------------------------------

DM, DM_TOP, G9, AM, FM, CM, CADD, DM6 = (('D F A C E', 'D1 A1', 'F3 C4 E4'), ('D F A C E G', 'D1 A1', 'A3 C4 F4'), ('G B D F A', 'G1 D2', 'G3 B3 F4'), ('A C E G D', 'A1 E2', 'G3 C4 E4'), ('F A C E G', 'F1 C2', 'A3 C4 E4'),
                                         ('C E G B D', 'C2 G2', 'G3 B3 E4'), ('C E G D A F', 'C2 G2', 'G3 D4 E4'), ('D F A B', 'D1 A1', 'A3 B3 F4'))
VERSE = [DM, DM_TOP, CADD, AM, DM, FM, G9, AM]
REFRAIN_UNDER = [G9, FM, CADD, AM, DM_TOP, AM, DM, DM_TOP]
RISE = [AM, FM, CADD, G9, DM6, AM, G9, AM]
L_LAST = [('D F A C', 'D1 A1', 'F3 A3 D4'), ('G B D C', 'G1 D2', 'G3 D4'), ('F A C', 'F1 C2', 'F3 C4'), ('A C E G', 'A1 E2', 'G3 C4 E4')] + [('D A F', 'D1 A1', 'A3 D4')] * 6
L = Ground([(1, *row) for row in [DM, DM, FM, CADD] + VERSE * 2 + [DM, DM, FM, FM, G9, AM, AM] + REFRAIN_UNDER + [DM_TOP, AM] + VERSE + REFRAIN_UNDER + RISE + REFRAIN_UNDER + L_LAST])
L_DRUMS = Drums(L, wild=False)
L_ASIDE = aside(L_DRUMS.hits, 0.5, 0.35)
SUNG_LOW = [*sung(SONG, 1, 2, 5, up=-12, slower=2), *sung(SONG, 3, 4, 13, up=-12, slower=2), *sung(SONG, 5, 8, 28, up=-12, slower=2)]
CALLED = line('ff D4:1 F4:1 G4:1 A4:1~ | A4:3 r:1', TURNS[0])
SUNG = [*sung(SONG, 1, 8, RUNS[0], up=-12, slower=2), *sung(SONG, 9, 16, SECOND_HALF, slower=2)]
L_FALL = line('mf D4:2 C4:2 | B3:2 C4:2 | A3:4~ | A3:1 G3:1 E3:2 | D3:4~ | D3:3 r:1', FALLS[0])
L_VIOLA = together(loud(SUNG_LOW, 0.9), CALLED, SUNG, L_FALL)
L_BASS = tuned(silenced(together(legato(L.steps(*WALKS, ['0... .... .... ..0.', '0... .... ..1. ....'], L.low, velocity=0.62), 2.6), legato(L.steps(*AGAIN, ['0... ..0. .... ..0.', '0... ..0. ..1. ..2.'], L.low, velocity=0.66), 1.4),
                  legato(L.steps(*RUNS, ['0... ..0. ..0. ..0.', '0... ..0. ..1. ..0.', '0... ..0. ..0. .0..', '0..0 ..0. ..1. 2.1.'], L.low, velocity=0.66), 1.2))), ((1, 0.72), (20, 0.78), (28, 0.86), (35, 0.92), (38, 1), (80, 1)))
PIECES = line('mp D4:2 F4:2 | r:4 | G4:2 A4:2~ | A4:2 r:2 | D5:1 C5:1 B4:2 | C5:1 A4:3~ | A4:2 r:2', SEALED[0])
LIQUID = [
    *L_DRUMS.parts(crack=-19, kick=-20.5, top=-32, dust=5200),
    Part('low bass', 'fight', made.Reese(((1, 0.25), (80, 0.25)), cents=(0,), shut=90, wide=220, drive=1.0, body=0.6, gain=aside(L_DRUMS.hits, 0.7, 0.22), glide=0.02), L_BASS, -19.5, space=None, tone={'highpass': 28}, figure=True),
    Part('rolling bass', 'fight', made.Reese(((1, 0.1), (5, 0.15), (20, 0.4), (28, 0.35), (35, 0.6), (38, 0.45), (53, 0.65), (54, 0.6), (69, 0.8), (80, 0.8)), cents=(-9, 10), shut=170, wide=1300, drive=1.0, gain=aside(L_DRUMS.hits, 0.65, 0.25)),
         [replace(n, pitch=n.pitch + 12) for n in L_BASS], -23, space=-22, tone={'highpass': 70}, figure=True, doubles=('low bass',)),
    Part('wings', 'fight', made.shaped(made.hum(wings=11, bright=1000, attack=0.7, release=1.4), aside(L_DRUMS.hits, 0.35, 0.4)), tuned(wings(('A3', 'D3'), ('A3', 'D4'), ('D4', 'F3', 'A3', 'D3')), HUMS), -28, space=-8, tone={'highpass': 110, 'lowpass': 2400}, figure=True),
    Part('chords', 'fight', made.shaped(made.pad(bright=950, attack=0.35, release=1.2, cents=8, drift=0.6), L_ASIDE), tuned(L.pad(1, FALLS[0] + 3), ((1, 0.5), (5, 0.7), (20, 0.9), (21, 0.6), (27, 0.9), (28, 0.9), (36, 0.8), (38, 1), (54, 1.15), (69, 1.2), (70, 0.9), (74, 0.5))), -26.5,
         space=-7, tone={'highpass': 170}),
    Part('amber lumps', 'fight', made.echoing(made.resin(ring=0.9, attack_ms=7), beats=0.75, keep=0.45, wet=0.35), tuned(cells(L, 9, 12, (0, 3)) + cells(L, 17, 20, (0, 3)) + cells(L, *AGAIN, (0, 3)) + cells(L, *RUNS, (0, 3)) + PIECES,
         ((9, 0.8), (21, 1.1), (27, 1.1), (28, 0.8), (38, 0.85), (54, 1), (70, 1))), -26.5, pan=-0.25, space=-9, tone={'highpass': 180, 'lowpass': 4200}, figure=True),
    Part('viola', 'fight', Under(*VIOLA, ((1, 0.7), (5, 0.62), (28, 0.72), (35, 0.8), (36, 0.95), (38, 0.75), (53, 0.85), (54, 0.88), (61, 0.98), (69, 0.95), (70, 0.75), (75, 0.4), (80, 0.4)), beats=1.5, keep=0.45, wet=0.26, gain=aside(L_DRUMS.hits, 0.15, 0.3)),
         L_VIOLA, -20.5, pan=0.06, space=-8, lean_ms=-60, tone={'lowpass': 6500}, lead=True),
    Part('flute', 'fight', Echoing(*FLUTE, ((1, 0.7), (54, 0.7), (61, 0.85), (69, 0.75), (80, 0.6)), beats=0.75, keep=0.45, wet=0.3), sung(SONG, 9, 16, SECOND_HALF, slower=2), -28, pan=-0.2, space=-6, lean_ms=-40, tone={'lowpass': 5000}, doubles=('viola',)),
    Part('strings', 'fight', Sampled(*STRINGS, ((1, 0.5), (54, 0.55), (61, 0.8), (69, 0.85), (70, 0.6), (80, 0.4))), held([Note(beat(b), 4, p + 12, 0.6) for b in range(SECOND_HALF, RUNS[1] + 1) for p in L.high[b]]), -28.5, pan=0.15, space=-7, lean_ms=-120,
         tone={'highpass': 220, 'lowpass': 5000}, doubles=('chords',)),
]

# neuro ----------------------------------------------------------------------------------------------------------------

DARKER = {pitch('B4'): -1, pitch('E4'): -1, pitch('E5'): -1}
DARK = [replace(n, pitch=n.pitch + DARKER.get(n.pitch, 0)) for n in SONG]
DARK_REFRAIN = (-2, -2, 2, -3)
"""D C B flat C A."""
D_, D_OPEN, C_, G_, BB, EB, F_ = (('D F A C', 'D2 A2', 'A3 D4 F4'), ('D A F', 'D2 A2', 'A3 D4 A4'), ('C Eb G', 'C2 G2', 'G3 C4 Eb4'), ('G Bb D', 'G1 D2', 'G3 Bb3 D4'), ('Bb D F C', 'Bb1 F2', 'F3 Bb3 D4'), ('Eb G Bb', 'Eb2 Bb2', 'G3 Bb3 Eb4'), ('F A C', 'F1 C2', 'F3 A3 C4'))
D_VERSE = [D_, D_, C_, C_, D_, F_, G_, D_]
D_REFRAIN = [BB, F_, C_, C_, D_, EB, D_, D_]
D_RISE = [D_, BB, C_, G_, D_, F_, G_, D_]
N = Ground([(1, *row) for row in [D_, D_, EB, D_] + [D_, D_, D_, EB] * 4 + [D_, D_, BB, BB, EB, EB, D_] + D_REFRAIN + [D_, D_] + D_VERSE + D_REFRAIN + D_RISE + D_REFRAIN + [D_] * 10])
N_DRUMS = Drums(N, wild=True)
N_HARD = aside(N_DRUMS.hits, 0.8, 0.18)
RIFFS = {  # all on D; each bar is moved to its own root
    'w': "D2' . . . . . D2~ Eb2 D2 . . . . . D2 .", 'x': "D2' . . D2~ F2~ Eb2 D2 . . . D2 . . . C2 .", 'y': "D2' . . . . . D2~ Eb2 D2 . . D2 . D2 . .", 'z': "Eb2' . . Eb2~ D2 . . . . . D2' D2' . D2 . .",
    'a': "D2' . D2 . . D2 D2 . D2' . D2~ Eb2 . D2 D2 .", 'b': "D2' . D2 . . D2 D2 . D2 . D2' . D2~ F2~ Eb2 D2", 'c': "D2' . . D2 . D2 D2 . D2' . D2~ Ab2~ G2 . D2 .", 'd': "D2' . D2 D2 . D2 . D2 D2' D2 . D2 D2' . D2' .",
}
TALKING = {'w': '1112 3454 3221 1111', 'x': '1123 5431 1122 3331', 'y': '1112 3455 4321 2312', 'z': '5543 2111 1234 5111', 'a': '1131 1531 1141 3511', 'b': '1131 1531 1151 3542', 'c': '1112 4531 1124 5531', 'd': '1515 2525 1535 5151'}


PHRYGIAN = [0, 1, 3, 5, 7, 8, 10]


def moved_to_root(first, names):
    """Riffs written on D, each bar moved by steps of the mode to its own root, the one nearest to D2. On another root than D the A flat is an A."""
    notes = []
    for bar, name in enumerate(names.split(), first):
        steps = PHRYGIAN.index((N.low[bar][0] - pitch('D2')) % 12)
        steps -= 7 if steps > 3 else 0
        for n in riffs(bar, name, RIFFS, 0.6, 0.8):
            if steps:
                octave, tone = divmod(n.pitch + (n.pitch == pitch('Ab2')) - pitch('D2'), 12)
                higher, step = divmod(PHRYGIAN.index(tone) + steps, 7)
                n = replace(n, pitch=pitch('D2') + 12 * (octave + higher) + PHRYGIAN[step])
            notes.append(n)
    return notes


SAID = {WALKS[0]: 'w x w z w x y z w x w z w x y z', AGAIN[0]: 'a b w c a b y d', RUNS[0]: 'a b a c a b a d a b a c a b w d a b c d a b c d a b c d a b c d'}
MOUTH = np.concatenate([[(int(c) - 1) / 4 for c in TALKING[names[bar]].replace(' ', '')] for bar in range(1, BARS + 1) for names in [{first + k: name for first, said in SAID.items() for k, name in enumerate(said.split())} | {b: 'w' for b in range(1, BARS + 1) if not any(first <= b < first + len(said.split()) for first, said in SAID.items())}]])
N_BASS = tuned(silenced([n for first, names in SAID.items() for n in moved_to_root(first, names)]), ((1, 0.72), (20, 0.8), (28, 0.84), (35, 0.9), (38, 0.92), (53, 0.94), (54, 1.04), (80, 1.04)))


def talks(beats):
    return MOUTH[(np.floor(beats * 4) % len(MOUTH)).astype(int)]


N_LOW = [*sung(DARK, 1, 2, 5, up=-12, slower=2), *sung(DARK, 3, 4, 13, up=-12, slower=2), *sung(DARK, 5, 8, 28, up=-12, slower=2)]
N_SUNG = [*sung(DARK, 1, 8, RUNS[0], up=-12, slower=2), *sung(DARK, 9, 16, SECOND_HALF, slower=2)]
N_FALL = line('mf D4:2 C4:2 | Bb3:2 C4:2 | A3:4~ | A3:1 G3:1 Eb3:2 | D3:4~ | D3:3 r:1', FALLS[0])
N_WINGS = together(loud(CALLED, 0.62), N_SUNG, loud(N_FALL, 0.7))
N_PIECES = line('mp D4:2 F4:2 | r:4 | G4:2 A4:2~ | A4:2 r:2 | D5:1 C5:1 Bb4:2 | C5:1 A4:3~ | A4:2 r:2', SEALED[0])
BEASTS = {b: [pitch(p) for p in ('D2', 'Eb2', 'Ab2', 'A2', 'D3', 'Eb3')] for b in range(1, BARS + 1)}
ANSWERING = ['.... .... .... ....', '.... .... .... ..4.', '.... .... .... ....', '...3 .... .... .5.4']
SWARMS = [n for a, z in (AGAIN, RUNS) for b in range(a, z + 1) for k in range(0, 16) if ((b - a) * 16 + k) % 3 != 1 for n in [Note(beat(b) + k / 4, 0.17, [N.low[b][0], N.low[b][1], N.low[b][0] + 12][((b - a) * 16 + k) % 6 // 2] , 0.72 if ((b - a) * 16 + k) % 6 == 0 else 0.55)]]
NEURO = [
    *N_DRUMS.parts(crack=-18.5, kick=-19.5, top=-31.5, dust=5400),
    Part('low bass', 'fight', made.Reese(((1, 0.25), (80, 0.25)), cents=(0,), shut=90, wide=220, drive=1.3, body=0.6, gain=N_HARD, glide=0.02), lower(N_BASS), -21.5, space=None, tone={'highpass': 28}, figure=True),
    Part('talking bass', 'fight', made.Reese(((1, 0.3), (5, 0.35), (20, 0.65), (28, 0.6), (35, 0.8), (38, 0.7), (53, 0.85), (54, 0.8), (69, 1), (80, 1)), cents=(-17, 0, 16), shut=300, wide=2600, drive=2.2, talks=talks, vowel=3.2, body=0.7, gain=N_HARD), N_BASS, -21.5,
         space=-20, tone={'highpass': 55, 'lowpass': 5200}, figure=True, doubles=('low bass',)),
    Part('wings', 'fight', made.shaped(made.hum(wings=12, bright=900, apart=34, unrest=0.75, attack=0.7, release=1.4), aside(N_DRUMS.hits, 0.45, 0.4)), tuned(wings(('A3', 'D3'), ('F4', 'C4'), ('A3', 'D4', 'F3', 'D3')), HUMS), -28.5, space=-8, tone={'highpass': 110, 'lowpass': 2400}, figure=True),
    Part('dark chords', 'fight', made.shaped(made.pad(bright=600, attack=0.5, release=1.2, cents=10, drift=0.7), aside(N_DRUMS.hits, 0.6, 0.35)), tuned(N.pad(1, FALLS[0] + 3), ((1, 0.7), (21, 0.9), (28, 0.9), (38, 0.9), (54, 1.2), (69, 1.2), (70, 0.9), (74, 0.5))), -29.5,
         space=-7, tone={'highpass': 160}),
    Part('beast', 'fight', made.growl(ratio=1.41, index=7, ms=200, bend=-5), tuned(echo(N.steps(*WALKS, ANSWERING, BEASTS, velocity=0.5) + N.steps(*AGAIN, ANSWERING, BEASTS, velocity=0.55) + N.steps(*RUNS, ANSWERING, BEASTS, velocity=0.6), BARS, later=(0, 0.75, 1.5), loud=(1, 0.5, 0.25)), ((1, 1),)), -28,
         pan=-0.55, space=-8, tone={'highpass': 90}, pitched=False),
    Part('driving cellos', 'fight', Under(*FAST_CELLI, ((1, 0.9), (28, 0.7), (38, 0.85), (54, 0.95), (80, 0.95)), wet=0, times=1, gain=aside(N_DRUMS.hits, 0.4, 0.25)), SWARMS, -27, pan=0.3, space=-14, lean_ms=-35, tone={'highpass': 110}, figure=True),
    Part('trombones', 'fight', Sampled(*TROMBONES, ((1, 0.6), (5, 0.6), (20, 0.75), (28, 0.8), (35, 0.95), (80, 0.6))), N_LOW + [replace(n, pitch=n.pitch - 12) for n in CALLED], -22.5, pan=-0.08, space=-7, lean_ms=-60, tone={'highpass': 60, 'lowpass': 3200}, lead=True),
    Part('amber lumps', 'fight', made.echoing(made.resin(ring=1.1), beats=0.75, keep=0.5, wet=0.4), N_PIECES, -31, pan=-0.25, space=-6, tone={'highpass': 180, 'lowpass': 3600}, figure=True),
    Part('singing wings', 'fight', made.echoing(made.hum(wings=7, bright=2300, apart=13, attack=0.05, release=0.3, unrest=0.25), beats=1.5, times=3, keep=0.4, wet=0.24), N_WINGS, -17.5, pan=0.05, space=-9, tone={'highpass': 140, 'lowpass': 5000}, lead=True),
    Part('wings an octave down', 'fight', made.hum(wings=6, bright=1500, apart=13, attack=0.05, release=0.3, unrest=0.25), sung(DARK, 9, 16, SECOND_HALF, up=-12, slower=2), -21.5, space=-10, tone={'highpass': 120, 'lowpass': 3500}, doubles=('singing wings',)),
    Part('trembling bows', 'fight', Sampled(*BOWS, ((1, 0.6), (4, 0.8), (5, 0.4), (21, 0.4), (27, 0.75), (28, 0.45), (54, 0.55), (61, 0.8), (69, 0.9), (80, 0.4))), held([Note(beat(b), 4, p + 12, 0.6) for a, z in (COMES, SEALED, TURNS, (SECOND_HALF, RUNS[1])) for b in range(a, z + 1) for p in N.high[b][1:]]), -30, pan=0.2, space=-6,
         lean_ms=-90, tone={'highpass': 220, 'lowpass': 5000}, doubles=('dark chords',)),
]


def of(score, name, span=(1, BARS)):
    return [n for p in score.parts if p.name == name for n in p.notes if beat(span[0]) <= n.start < beat(span[1] + 1)]


def felt(score, span):
    """How many loud cracks a bar, in the bars of `span` that have them."""
    counts = [sum(n.velocity > 0.6 for n in of(score, 'resin crack', (b, b))) for b in range(span[0], span[1] + 1)]
    return max(set(counts), key=counts.count)


CLAIMS = [
    ('one crack a bar as she walks and two as she runs: twice as fast', lambda s: [felt(s, AGAIN), felt(s, RUNS)] == [1, 2]),
    ('nothing is struck but the heart while she lies sealed', lambda s: not any(of(s, name, SEALED) for name in ('kick', 'resin crack', 'soft cracks', 'skins', 'seeds', 'hats', 'low bass'))),
    ('she lies sealed for ten seconds', lambda s: abs((SEALED[1] + 1 - SEALED[0]) * 4 * 60 / s.clock.bpm - 10) < 1e-9),
    ('nothing is struck after the fall', lambda s: not [n for name in ('kick', 'resin crack', 'skins', 'seeds', 'hats') for n in of(s, name) if n.start > beat(FALLS[0])]),
]


def sketch(number, key, ground, parts, claims, answers):
    return Score(id=f'mus.warden.sketch.{number}', clock=Clock(bpm=168, bars=BARS), key=key, stems=('fight',), chords=ground.chords, parts=parts, space={'seconds': 2.4, 'dark_hz': 1500}, loudness=LOUDNESS, seed=9990 + number,
                 claims=[*CLAIMS, *claims], answers=answers, once=Once(beat(FALLS[1] + 1), fade=4))


ANSWERS = {
    'rubs': 'chords with sevenths and ninths, and a hum that stays under them: neighbours touch in a soft held sound', 'outside': 'the hum, the sixes and the riffs keep to their own notes while the chords go by',
    'parallels': 'layers of one held sound, whose shape moves as a whole', 'muddy': 'the hum on D3 over the bass, soft and thin below'}
SCORES = {
    'liquid': sketch(1, 'D Dorian', L, LIQUID, [('its refrain is sung twice as she runs, and once more as she falls', lambda s: motif(L_VIOLA, REFRAIN) == [28, 46, 62, 70]), ('its call opens the walk and the run', lambda s: {5, 38} <= set(motif(L_VIOLA, CALL)))], ANSWERS),
    'neuro': sketch(2, 'D Phrygian', N, NEURO, [('its refrain is sung twice as she runs, and once more as she falls', lambda s: motif(N_WINGS, DARK_REFRAIN) == [46, 62, 70]), ('no B and no E is left in it', lambda s: not any(n.pitch % 12 in (4, 11) for p in s.parts if p.pitched for n in p.notes))],
                    ANSWERS | {'rubs': 'E flat over D is the darkness of this one'}),
}
LISTEN_FOR = {
    'liquid': 'Liquid. She comes, walks at half time, lies sealed from 0:29 to 0:39, walks on, and runs from 0:53. Is she grave enough, and does the run lift off?',
    'neuro': 'Neuro. The same fight, and the bass talks. Is it her buzz, or a machine? Is it too harsh for a hive of wax and wood?',
}
STANDING = {'CLICK': 'the kick, a struck skin, while nothing else covers it', 'LATE': 'she comes out of nothing: the hum swells'}

if __name__ == '__main__':
    import os

    take, only = asked('M10'), os.environ.get('ONLY', '').split()
    for key, score in SCORES.items():
        if only and key not in only:
            continue
        report(score)
        if take:
            publish(score, take, {'fight': {'category': 'music', 'source': 'recipes/M10/warden_sketches.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)',
                                            'listen_for': LISTEN_FOR[key], 'standing': STANDING}}, mixes=[])
