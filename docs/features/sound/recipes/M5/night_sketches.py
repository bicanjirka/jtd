"""Four more sketches for the game's main theme. The owner kept the tune of `theme_sketches.py` and chose the direction of its `night`,
which started too full; `tale` was too medieval. Wanted: minimal electronic music, downtempo, the cello with the tune, and a surprise
from psychill or psytrance.

WHAT ALL FOUR DO
  They begin with next to nothing and let one thing in at a time; the cello comes after the first quarter at the latest, and there it is
  heard almost alone. Each ends as empty as it began, so that the piece can come round. The tune is the kept one, note for note, on the
  cello; it is no more in one key a chord a bar, as folk music is, but over a D that hardly moves, under wide chords with sevenths and ninths.

THE FOUR
  drift     The emptiest. One deep tone that sings its own overtones, drops with long echoes, the cello; a beat at half time only for
            the tune's second half. The surprise: a squelch answers the cello, then takes over from it. 80 BPM, 32 bars.
  pulse     The slow relative of psytrance. A muffled bass runs from far off and opens over half a minute, with a kick under it later.
            The surprise: all stops, and the cello comes back cut into sixteenths. 100 BPM, 40 bars.
  breath    A cello alone, whose held notes pile up into a chord; the electronics grow out of them. The surprise: the chord begins to
            stutter and to sing. As slow as both finished levels. 60 BPM, 24 bars.
  bubbles   The playful one: drops in a pattern, a hand drum, a plucked bass. The surprise: the beat trips into threes for four bars
            under a squelch and runs on as if nothing had been. 90 BPM, 36 bars.
"""

from dataclasses import dataclass, replace

import numpy as np

from recipes.M2.sketches import chords
from recipes.M5.theme_sketches import MOTIF, TUNE, TURN
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, held, line, pitch, swell
from recipes.music.review import motif, report
from recipes.music.sampler import LEAD_IN, Sampled
from recipes.music.score import Part, Score, asked, publish

LOUDNESS = -21.6

# What stands under each of the tune's 16 bars.
CHORDS = [c.strip() for c in """D F A C E G|D E G B A|D F A C E G|D G A C E|D F A C E G|D E G B A C|D G A C E F|D G A C E|
    D F A C E|Bb D F A C G|C D E G A|A C D E G|Bb D F A C E|C D E G A|D F A C E G|A D E G C""".replace('\n', '').split('|')]
PADS = [c.strip() for c in """F3,C4,E4|G3,B3,D4|A3,C4,E4|G3,C4,E4|F3,C4,E4|G3,B3,E4|G3,A3,D4|G3,C4,E4|
    F3,A3,C4|F3,A3,D4|G3,D4,E4|G3,C4,E4|F3,Bb3,D4|G3,C4,E4|F3,C4,E4|G3,D4,E4""".replace('\n', '').split('|')]
ROOTS = 'D2 D2 D2 D2 D2 D2 D2 D2 D2 Bb1 C2 A1 Bb1 C2 D2 A1'.split()
FIFTHS = 'A2 A2 A2 A2 A2 A2 A2 A2 A2 F2 G2 E2 F2 G2 A2 E2'.split()


@dataclass(frozen=True)
class Echoing(Sampled):
    """A sampled part with echoes that cross from side to side, each darker than the last."""

    beats: float = 0.75
    times: int = 5
    keep: float = 0.5
    wet: float = 0.5

    def play(self, notes, clock):
        dry = super().play(notes, clock)
        step = clock.at(self.beats)
        out = np.concatenate([dry, np.zeros((step * self.times, 2))])
        late = dry.mean(axis=1)
        for k in range(1, self.times + 1):
            late = np.convolve(late, np.hanning(6 + 5 * k) / np.hanning(6 + 5 * k).sum(), 'same')
            side = (0.85, 0.35) if k % 2 else (0.35, 0.85)
            out[k * step : k * step + len(late)] += late[:, None] * side * self.wet * self.keep ** (k - 1)
        return out


@dataclass(frozen=True)
class Chopped(Sampled):
    """A sampled part cut by a gate in sixteenths: `x` lets it through, `-` half, `.` shuts it."""

    gate: str = 'x.x-x.-x.x-.x.x-'

    def play(self, notes, clock):
        sound = super().play(notes, clock)
        step = ((np.arange(len(sound)) / clock.beat - LEAD_IN) * 4) % len(self.gate)
        opened = np.array([{'x': 1.0, '-': 0.4, '.': 0.02}[c] for c in self.gate])[step.astype(int)]
        soft = np.hanning(int(0.012 * clock.rate))
        return sound * np.convolve(opened, soft / soft.sum(), 'same')[:, None]


class Plan:
    """Which bar of the tune's harmony stands in each bar of a sketch, and what is written on it."""

    def __init__(self, bars):
        self.under = [int(b) - 1 for b in bars.split()]
        self.bars = len(self.under)
        self.chords = chords(' | '.join(CHORDS[i] for i in self.under))
        self.low = {b: [pitch(ROOTS[i]), pitch(FIFTHS[i]), pitch(ROOTS[i]) + 12, pitch(FIFTHS[i]) + 12] for b, i in enumerate(self.under, 1)}
        self.high = {b: [pitch(p) for p in PADS[i].split(',')] + [pitch(p) + 12 for p in PADS[i].split(',')] for b, i in enumerate(self.under, 1)}

    def pad(self, first, last, loud=0.5):
        return held([Note((b - 1) * 4, 4, p, loud) for b in range(first, last + 1) for p in self.high[b][:3]])

    def steps(self, first, last, written, pool, gate=1.0, velocity=0.5, grid=16):
        """`written` holds the bars that are repeated from `first` to `last`, each `grid` steps; a digit is a note of the pool, `a` to `f`
        the same with an accent, `.` a rest."""
        notes = []
        for bar in range(first, last + 1):
            for i, c in enumerate(written[(bar - first) % len(written)].replace(' ', '')):
                if c != '.':
                    loud, index = (0.18, ord(c) - 97) if c.isalpha() else (0, int(c))
                    notes.append(Note((bar - 1) * 4 + i * 4 / grid, gate * 4 / grid, pool[bar][index], velocity + loud))
        return notes


def said(first, last, at, up=-12, tune=TUNE):
    """The tune's bars `first` to `last`, from bar `at` on."""
    return [replace(n, start=n.start + (at - first) * 4, pitch=n.pitch + up) for n in tune if (first - 1) * 4 <= n.start < last * 4]


def echo(notes, bars, later=(0, 0.75, 1.5, 2.25, 3), loud=(1, 0.55, 0.32, 0.18, 0.1)):
    return sorted((Note((n.start + s) % (bars * 4), n.length, n.pitch, n.velocity * v) for n in notes for s, v in zip(later, loud)), key=lambda n: (n.start, n.pitch))


def drum(name, bars):
    return {b: [pitch(name), pitch(name) + 5, pitch(name) + 12] for b in range(1, bars + 1)}


def drone(bars, name='D2'):
    return [Note(0, bars * 4, pitch(name), 0.6)]


def last_of(tune_parts):
    return sorted((n for part in tune_parts for n in part), key=lambda n: n.start)


# ---------------------------------------------------------------- drift
D = Plan('1 1 1 1 1 2 1 2  1 2 3 4 5 6 7 8  9 10 11 12 13 14 15 16  1 2 1 2 1 1 1 1')
D_TUNE = last_of([said(1, 8, 9), said(9, 16, 17)])
DRIFT = [
    Part('singing tone', 'bed', made.overtones(rounds=4), drone(32), -31, space=-6, tone={'highpass': 40}, figure=True),
    Part('drops', 'bed', made.bubble(ms=130), echo(D.steps(1, 8, ['.... .... ..3. ....', '.... .... .... ....', '.... 4... .... ....', '.... .... ..5. ..3.'], D.high, velocity=0.5)
         + D.steps(9, 32, ['.... .... ..5. ....', '.... .... .... ....'], D.high, velocity=0.4), 32), -36, pan=-0.35, space=-4, figure=True),
    Part('pad', 'bed', made.pad(bright=700, attack=2.2, release=2.6, cents=8, drift=0.6), swell(D.pad(5, 30), ((5, 0.3), (9, 0.55), (17, 0.8), (22, 1), (27, 0.7), (31, 0.2))), -30,
         space=-6, tone={'highpass': 150}),
    Part('cello', 'bed', Echoing(17, 42, ((1, 0.6), (9, 0.6), (13, 0.76), (16, 0.6), (17, 0.76), (21, 0.96), (24, 0.6), (33, 0.6)), wet=0.36), D_TUNE, -23.5, pan=0.05, space=-7,
         lean_ms=-80, tone={'highpass': 60}, lead=True),
    Part('deep bass', 'bed', made.pulse(shut=110, wide=260, close_ms=420, release=0.25, cents=2), D.steps(13, 16, ['0... .... .... ....'], D.low, gate=10, velocity=0.5)
         + D.steps(17, 28, ['0... ..0. .... 0...', '0... ..0. ..1. ....'], D.low, gate=2.4, velocity=0.6), -26, space=None, tone={'highpass': 34}, figure=True),
    Part('kick', 'bed', made.boom(ring=0.34, drop=1.4, knock=0.22), D.steps(17, 28, ['a... .... ..0. ....', 'a... .... ..0. ..0.'], drum('A1', 32), velocity=0.55), -28, space=-22,
         tone={'highpass': 36}, pitched=False),
    Part('hand', 'bed', made.skin(ring=0.2, slap=0.8), D.steps(19, 28, ['.... a... .... a...'], drum('D3', 32), velocity=0.42), -34, pan=0.08, space=-6, tone={'highpass': 170}, pitched=False),
    Part('hats', 'bed', made.hat(), D.steps(21, 28, ['..0. ..0. ..a. ..00'], drum('D3', 32), velocity=0.4), -41, pan=0.3, space=-12, pitched=False),
    Part('squelch', 'bed', made.acid(170, 3600, q=8, ms=260), echo(
         D.steps(20, 20, ['.... .... .... 2.33'], D.low, gate=0.9, velocity=0.55) + D.steps(24, 24, ['.... .... 2.3. 2332'], D.low, gate=0.9, velocity=0.62)
         + swell(D.steps(25, 28, ['2.2. 3..2 .2.3 ..2.', '2..2 .3.. 2.3. 32..'], D.low, gate=0.9, velocity=0.7), ((25, 1), (28, 0.75), (29, 0.4))), 32, loud=(1, 0.42, 0.24, 0.12, 0.06)),
         -31, pan=-0.22, space=-8, tone={'highpass': 120}, figure=True),
    Part('wind', 'bed', made.sweep(300, 4200, hollow=0.7), [Note(14 * 4, 8, 60, 0.5), Note(22 * 4, 8, 60, 0.6), Note(28 * 4, 6, 60, 0.35)], -38, space=-6, pitched=False),
]

# ---------------------------------------------------------------- pulse
P = Plan('1 1 1 1 1 2 1 2  1 2 3 4 5 6 7 8  1 1 1 1  9 10 11 12 13 14 15 16  1 2 1 2 9 10 11 12  1 1 1 1')
ROLL = ['.000 .000 .000 .000', '.000 .000 .000 .002']
PULSE = [
    Part('rolling bass', 'bed', made.acid(95, 1500, q=2.2, ms=85, release=0.03, drive=1.2), swell(P.steps(1, 16, ROLL, P.low, gate=0.8, velocity=0.62) + P.steps(21, 40, ROLL, P.low, gate=0.8, velocity=0.62),
         ((1, 0.22), (5, 0.42), (9, 0.62), (17, 0.9), (21, 0.9), (29, 1), (36, 0.95), (38, 0.5), (41, 0.22))), -26, space=-24, tone={'highpass': 38}, figure=True),
    Part('kick', 'bed', made.boom(ring=0.26, drop=1.9, knock=0.3), swell(P.steps(9, 16, ['a... 0... a... 0...'], drum('A1', 40), velocity=0.6) + P.steps(21, 36, ['a... 0... a... 0...'], drum('A1', 40), velocity=0.68),
         ((9, 0.6), (13, 0.85), (17, 1), (41, 1))), -26.5, space=-26, tone={'highpass': 36}, pitched=False),
    Part('singing tone', 'bed', made.overtones(rounds=5, low=5, high=14), drone(40), -34, space=-6, tone={'highpass': 60}, figure=True),
    Part('pad', 'bed', made.pad(bright=900, attack=1.8, release=2.2, cents=8, drift=0.6), swell(P.pad(9, 38), ((9, 0.35), (17, 0.8), (21, 0.7), (29, 1), (36, 0.7), (39, 0.2))), -31, space=-6, tone={'highpass': 170}),
    Part('cello', 'bed', Echoing(17, 42, ((1, 0.6), (9, 0.62), (13, 0.8), (16, 0.62), (21, 0.78), (25, 0.98), (28, 0.66), (33, 0.6), (41, 0.6)), wet=0.34), last_of([said(1, 8, 9), said(9, 16, 21)]), -23.5,
         pan=0.05, space=-7, lean_ms=-80, tone={'highpass': 60}, lead=True),
    Part('chopped cello', 'bed', Chopped(17, 42, ((1, 0.7), (17, 0.55), (20, 0.95), (29, 0.6), (36, 0.7), (41, 0.6))), line(' | '.join(['r:4'] * 16 + ['mf D3,A3:4 | D3,B3:4 | D3,A3:4 | E3,A3:4'] + ['r:4'] * 20)),
         -26, pan=-0.1, space=-7, tone={'highpass': 70}, figure=True),
    Part('hats', 'bed', made.hat(), swell(P.steps(13, 16, ['..0. ..0. ..0. ..0.'], drum('D3', 40), velocity=0.42) + P.steps(21, 36, ['..a. ..a. ..a. ..a0', '..a. 0.a. ..a. ..a.'], drum('D3', 40), velocity=0.42),
         ((13, 0.6), (17, 0.8), (21, 0.8), (29, 1), (37, 0.8))), -40, pan=0.25, space=-14, pitched=False),
    Part('hand', 'bed', made.skin(ring=0.18, slap=0.9), P.steps(23, 36, ['.... a... .... a...'], drum('D3', 40), velocity=0.42), -34, space=-7, tone={'highpass': 170}, pitched=False),
    Part('squelch', 'bed', made.acid(190, 4300, q=9, ms=230), echo(swell(P.steps(29, 36, ['2..3 ..2. .3.2 ..3.', '2.2. 3.32 ..2. 3...', '..2. .3.. 2.23 ..3.', '3... 2.3. 2323 2323'], P.low, gate=0.9, velocity=0.62),
         ((29, 0.7), (32, 1), (36, 1), (37, 0.6))) + P.steps(24, 24, ['.... .... .... 2.33'], P.low, gate=0.9, velocity=0.5), 40, loud=(1, 0.4, 0.22, 0.1, 0.05)), -30, pan=-0.2, space=-9,
         tone={'highpass': 130}, figure=True),
    Part('wind', 'bed', made.sweep(260, 5200, hollow=0.8), [Note(12 * 4, 16, 60, 0.45), Note(18 * 4, 8, 60, 0.7), Note(34 * 4, 8, 60, 0.4)], -37, space=-6, pitched=False),
]

# ---------------------------------------------------------------- breath
B = Plan('1 1 1 1  1 2 3 4 5 6 7 8  9 10 11 12 13 14 15 16  1 2 1 1')


def bows(text):
    return held(line(text))


BREATH = [
    Part('first bow', 'bed', Sampled(17, 42, ((1, 0.2), (2, 0.5), (5, 0.42), (13, 0.5), (18, 0.62), (22, 0.42), (24, 0.24), (25, 0.2))), bows(' | '.join(['mp D3:4'] * 24)),
         -30, pan=-0.3, space=-5, lean_ms=-120, tone={'highpass': 60}, figure=True),
    Part('second bow', 'bed', Sampled(17, 42, ((1, 0.1), (2, 0.1), (3, 0.42), (5, 0.4), (13, 0.5), (18, 0.6), (22, 0.4), (24, 0.12), (25, 0.1))), bows(' | '.join(['r:4'] * 2 + ['mp A3:4'] * 20 + ['r:4'] * 2)),
         -32, pan=0.3, space=-5, lean_ms=-120, tone={'highpass': 90}, figure=True),
    Part('cello', 'bed', Echoing(17, 42, ((1, 0.6), (5, 0.62), (9, 0.8), (12, 0.6), (13, 0.76), (17, 0.98), (20, 0.62), (25, 0.6)), beats=1, wet=0.4), last_of([said(1, 8, 5), said(9, 16, 13)]), -23.5, pan=0.04, space=-6,
         lean_ms=-80, tone={'highpass': 60}, lead=True),
    Part('singing tone', 'bed', made.overtones(rounds=3, low=4, high=12), drone(24), -35, space=-5, tone={'highpass': 60}, figure=True),
    Part('pad', 'bed', made.pad(bright=720, attack=2.4, release=3, cents=9, drift=0.7), swell(B.pad(9, 22), ((9, 0.3), (13, 0.7), (18, 1), (21, 0.6), (23, 0.2))), -30, space=-5, tone={'highpass': 150}),
    Part('heart', 'bed', made.boom(ring=0.42, drop=1.1, knock=0.18), swell(B.steps(9, 20, ['a..0 .... .... ....', 'a..0 .... ..0. ....'], drum('A1', 24), velocity=0.55), ((9, 0.6), (13, 0.95), (25, 1))), -28, space=-18,
         tone={'highpass': 36}, pitched=False),
    Part('deep bass', 'bed', made.pulse(shut=110, wide=300, close_ms=500, release=0.3, cents=2), B.steps(13, 20, ['0... .... ..0. 0...', '0... ...0 .... 1...'], B.low, gate=3, velocity=0.6), -26.5, space=None,
         tone={'highpass': 34}, figure=True),
    Part('hand', 'bed', made.skin(ring=0.22, slap=0.8), B.steps(13, 20, ['.... .... a... ....', '.... .... a... ...0'], drum('D3', 24), velocity=0.42), -33, pan=-0.06, space=-4, tone={'highpass': 170}, pitched=False),
    Part('seeds', 'bed', made.seeds(), B.steps(15, 20, ['0.0. a.0. 0.0. a.00'], drum('D3', 24), velocity=0.36), -41, pan=0.34, space=-12, pitched=False),
    Part('stuttering bow', 'bed', Chopped(17, 42, ((1, 0.5), (17, 0.5), (20, 0.9), (21, 0.95), (23, 0.5), (25, 0.5)), gate='x.-x.x-.x.xx.-x.'), line(' | '.join(['r:4'] * 16 + ['mf F3,D4:4 | G3,E4:4 | A3,D4:4 | G3,E4:4 | A3,D4:4 | G3,B3:4']
         + ['r:4'] * 2)), -29, pan=-0.2, space=-6, tone={'highpass': 110}, figure=True),
    Part('squelch', 'bed', made.acid(160, 3000, q=8, ms=330), echo(B.steps(16, 16, ['.... .... .... 2.3.'], B.low, gate=0.95, velocity=0.5) + B.steps(20, 22, ['.... .... ..2. 3.23', '2..3 ..2. .3.. 2...', '..3. ..2. .... ....'], B.low,
         gate=0.95, velocity=0.62), 24, loud=(1, 0.45, 0.26, 0.14, 0.07)), -33, pan=0.24, space=-7, tone={'highpass': 120}, figure=True),
    Part('wind', 'bed', made.sweep(240, 3600, hollow=0.7), [Note(10 * 4, 8, 60, 0.45), Note(18 * 4, 8, 60, 0.6)], -38, space=-5, pitched=False),
]

# ---------------------------------------------------------------- bubbles
U = Plan('1 1 1 1 1 2 1 2  1 2 3 4 5 6 7 8  1 2 1 2  9 10 11 12 13 14 15 16  1 2 1 2 1 1 1 1')
DRIP = ['0... ..4. ..3. ....', '.... 5... ..3. ..4.']
THREES = ['a.0 .0. a.0 .00', 'a.0 .0. a00 a00']
BUBBLES = [
    Part('drops', 'bed', made.bubble(ms=95, up=2.2), echo(swell(U.steps(1, 16, DRIP, U.high, velocity=0.5) + U.steps(21, 36, DRIP, U.high, velocity=0.46), ((1, 0.7), (9, 0.85), (17, 1), (29, 1), (37, 0.7))), 36,
         loud=(1, 0.42, 0.2, 0.1, 0.05)), -30, pan=-0.25, space=-7, figure=True),
    Part('seeds', 'bed', made.seeds(), U.steps(5, 16, ['..0. ..a. ..0. ..a0'], drum('D3', 36), velocity=0.4) + U.steps(21, 32, ['0.a. 0.a. 0.a. 0.a0'], drum('D3', 36), velocity=0.4), -39, pan=0.33, space=-14, pitched=False),
    Part('singing tone', 'bed', made.overtones(rounds=4, low=5, high=13), drone(36), -35, space=-6, tone={'highpass': 60}, figure=True),
    Part('plucked bass', 'bed', Sampled(0, 32), U.steps(9, 16, ['0... .... ..0. ....', '0... .... ..1. ..0.'], U.low, gate=2, velocity=0.58) + U.steps(21, 32, ['0..0 ..0. ..2. 0...', '0..0 ..0. 1... 0.2.'], U.low, gate=1.4, velocity=0.62),
         -26.5, space=-18, tone={'highpass': 38}, figure=True),
    Part('cello', 'bed', Echoing(17, 42, ((1, 0.6), (9, 0.62), (13, 0.8), (16, 0.6), (21, 0.78), (25, 0.98), (28, 0.62), (37, 0.6)), wet=0.34), last_of([said(1, 8, 9), said(9, 16, 21)]), -23.5, pan=0.05, space=-8, lean_ms=-80,
         tone={'highpass': 60}, lead=True),
    Part('pad', 'bed', made.pad(bright=760, attack=1.8, release=2.2, cents=8, drift=0.6), swell(U.pad(11, 32), ((11, 0.3), (17, 0.8), (21, 0.7), (26, 1), (33, 0.3))), -31.5, space=-6, tone={'highpass': 160}),
    Part('hand drum', 'bed', made.skin(ring=0.3, glide=0.5, slap=0.5), U.steps(13, 16, ['a... ..1. ...0 ..1.', 'a... ..1. .0.. 1.1.'], drum('A2', 36), velocity=0.46) + U.steps(17, 20, THREES, drum('A2', 36), velocity=0.5, grid=12)
         + U.steps(21, 32, ['a..1 ..1. .0.1 ..1.', 'a..1 ..1. 10.1 1.11'], drum('A2', 36), velocity=0.48), -30, pan=0.1, space=-11, tone={'highpass': 70}, pitched=False),
    Part('kick', 'bed', made.boom(ring=0.3, drop=1.5, knock=0.22), U.steps(17, 20, ['a... .... 0... ....'], drum('A1', 36), velocity=0.55) + U.steps(21, 32, ['a... .... ..0. ....', 'a... .... ..0. ..0.'], drum('A1', 36), velocity=0.58), -28,
         space=-22, tone={'highpass': 36}, pitched=False),
    Part('squelch', 'bed', made.acid(180, 4000, q=8, ms=210), echo(swell(U.steps(17, 20, ['2.3 .2. 3.2 .3.', '23. 2.3 .23 232'], U.low, gate=0.9, velocity=0.64, grid=12), ((17, 0.7), (20, 1), (21, 1)))
         + U.steps(28, 28, ['.... .... 2.3. 2332'], U.low, gate=0.9, velocity=0.6) + U.steps(29, 32, ['2... ..3. .... ....', '.... ..2. 3.32 ....'], U.low, gate=0.9, velocity=0.56), 36, later=(0, 2 / 3, 4 / 3, 2, 8 / 3),
         loud=(1, 0.42, 0.24, 0.12, 0.06)), -30.5, pan=-0.2, space=-9, tone={'highpass': 120}, figure=True),
    Part('wind', 'bed', made.sweep(280, 4600, hollow=0.8), [Note(14 * 4, 8, 60, 0.5), Note(19 * 4, 4, 60, 0.6)], -38, space=-6, pitched=False),
]

NOTES = ('only the notes of D Dorian, and B flat', lambda s: all(n.pitch % 12 in {0, 2, 4, 5, 7, 9, 10, 11} for p in s.parts if p.pitched for n in p.notes))


def whole(score):
    tune = next(p.notes for p in score.parts if p.lead)
    return [n.pitch + 12 for n in tune] == [n.pitch for n in TUNE] and len(motif(tune, MOTIF)) >= 1 and len(motif(tune, TURN)) == 1


def sparse(score):
    return max(sum(1 for p in score.parts if any(n.start < bar * 4 and n.end > (bar - 1) * 4 for n in p.notes)) for bar in (1, 2)) <= 3


SAYS = [NOTES, ('the cello says the kept tune, note for note and whole', whole), ('no more than three things sound in the first two bars', sparse)]
ANSWERS = {
    'rubs': 'chords with sevenths and ninths under a tune that walks by steps: a passing note touches its neighbour in a soft pad, as in the music the owner named',
    'outside': 'an echo that reaches into the next chord, or a tone of the drone, which never moves',
    'parallels': 'one instrument in layers, or a pad whose shape moves as a whole, as a synthesizer\'s does: no voices are led here',
    'muddy': 'a held D under the cello\'s own low notes, soft',
}


def sketch(number, bpm, plan, parts):
    return Score(id=f'mus.menu.night.{number}', clock=Clock(bpm=bpm, bars=plan.bars), key='D', stems=('bed',), chords=plan.chords, parts=parts,
                 space={'seconds': 3.4, 'dark_hz': 2200}, loudness=LOUDNESS, seed=9600 + number, claims=SAYS, answers=ANSWERS)


SCORES = {'drift': sketch(1, 80, D, DRIFT), 'pulse': sketch(2, 100, P, PULSE), 'breath': sketch(3, 60, B, BREATH), 'bubbles': sketch(4, 90, U, BUBBLES)}
LISTEN_FOR = {
    'drift': 'The emptiest. Is it calm or is it only empty? Does the squelch at 1:00 surprise or disturb?',
    'pulse': 'A slow relative of psytrance. Does the bass that opens over half a minute build up, and is the chopped cello at 0:38 a surprise?',
    'breath': 'A cello alone at first, at the pace of the two finished levels. Is it a main theme, or too slow for one?',
    'bubbles': 'The playful one. Do the drops fit the game, and does the beat that trips into threes at 0:43 amuse or annoy?',
}

if __name__ == '__main__':
    import os

    take, only = asked('M5'), os.environ.get('ONLY', '').split()
    for key, score in SCORES.items():
        if only and key not in only:
            continue
        report(score)
        if take:
            publish(score, take, {'bed': {'category': 'music', 'source': 'recipes/M5/night_sketches.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)',
                                          'listen_for': LISTEN_FOR[key]}})
