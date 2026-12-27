"""Two sketches for the Monolith's fight at The Rift: fast full-on psytrance with a cello, original music in that manner. The owner named a
track of U-Recken's as the direction; no figure and no note of it was at hand here, and none is taken.

WHAT THE FIGHT GIVES
  It walks alone, and unhurt it is home in 68 s. So each sketch is one whole fight, 67 or 69 s to its fall, and no part has time to wait for its good bars.
  A stone with a light in it: at each break more of it is seen, and more stones turn round it. Its light is a chord on D, and only its fall closes it.
  At its last break the game stands still for 2.4 s, and its gate opens at 1.2 s. At 150 BPM those are six beats and three.

HOW EACH PHASE IS STRONGER, the same in both, by what plays and by no more than some 2 dB
             bass between two kicks    cello                        and
  whole      one sixteenth, late       low                          kick, a hat off the beat
  broken     two                       an octave up                 clap, running hats, the acid line
  open       all three                 another octave up, doubled   voices, the acid line wide open, and the harmony that has stood on D moves at last
  The fall stops all of it but the light: it is drawn in for six beats, shut with one hit, and closes on D.

THE TWO
  home    150 BPM. The cello sings: D A E, the light's own notes, a line that climbs and is left open. D minor with a bright sixth, and D major as it opens.
  runes   140 BPM. Many cellos drive: a riff in sixteenths over D with E flat and F sharp, as Goa trance has it. One cello answers it from far below at first, and sings over it as it opens.
"""

import re

import numpy as np

from recipes.M2.sketches import chords
from recipes.M5.night_sketches import Echoing, Plan, drum, last_of
from recipes.M5.riff_sketches import octaves
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, held, line, pitch, swell
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Once, Part, Score, asked, publish

LOUDNESS = -19.4
LEADS_IN, END, SPARE = 4, 5, 4
BASS = {'whole': ['..0. ..0. ..0. ..0.'], 'broken': ['..00 ..00 ..00 ..00', '..00 ..00 ..00 ..01'], 'open': ['.000 .000 .000 .000', '.000 .000 .000 .012']}
FOUR = ['a... a... a... a...']
LAST_BAR = ['a... a... a... ....']
CLAP = ['.... a... .... a...']
OFF_HAT = ['..a. ..a. ..a. ..a.']
RUN_HAT = ['0.00 0.00 0.00 0.00']


class Ground(Plan):
    """The harmony of a sketch: each row is how many bars, the chord, the bass's two notes and the pad's."""

    def __init__(self, rows):
        bars = [row[1:] for row in rows for _ in range(row[0])]
        self.bars = len(bars)
        self.chords = chords(' | '.join(chord for chord, _, _ in bars))
        self.low = {b: [pitch(p) for p in low.split()] for b, (_, low, _) in enumerate(bars, 1)}
        self.low = {b: [*low, low[0] + 12, low[1] + 12] for b, low in self.low.items()}
        self.high = {b: [pitch(p) for p in high.split()] for b, (_, _, high) in enumerate(bars, 1)}

    def pad(self, first, last, loud=0.5):
        return held([Note((b - 1) * 4, 4, p, loud) for b in range(first, last + 1) for p in self.high[b]])


def riffs(first, names, written, loud=0.6, gate=0.62):
    """The named bars in sixteenths from bar `first` on: a note, ' for an accent, ~ for a slide into the next; `.` is a silent bar."""
    notes = []
    for bar, name in enumerate(names.split(), first):
        for i, step in enumerate(written[name].split() if name != '.' else []):
            if step != '.':
                notes.append(Note((bar - 1) * 4 + i / 4, 0.25 if '~' in step else 0.25 * gate, pitch(re.sub("['~]", '', step)), loud + (0.25 if "'" in step else 0)))
    return notes


def pumped(first, last, deep=0.75):
    """Steps aside for each kick from bar `first` to bar `last`."""

    def gain(beats):
        inside = (beats >= (first - 1) * 4) & (beats < last * 4)
        return 1 - deep * inside * np.exp(-(beats % 1) / 0.22)

    return gain


def gated(steps):
    on = np.array([{'x': 1.0, '-': 0.35, '.': 0.04}[c] for c in steps.replace(' ', '')])
    return lambda beats: on[(np.floor(beats * 4) % len(on)).astype(int)]


def tuned(notes, points):
    return swell(sorted(notes, key=lambda n: (n.start, n.pitch)), points)


class Fight:
    """The bars of a fight: each phase as (its first, its last)."""

    def __init__(self, whole, broken, opened):
        self.whole = (LEADS_IN + 1, LEADS_IN + whole)
        self.broken = (self.whole[1] + 1, self.whole[1] + broken)
        self.turn = (self.broken[1] + 1, self.broken[1] + 2)
        self.open = (self.turn[1] + 1, self.turn[1] + opened)
        self.falls = self.open[1] + 1
        self.ends = self.open[1] + END
        self.bars = self.ends + SPARE

    def beat(self, bar):
        return (bar - 1) * 4

    def drums(self, plan):
        (a, b), (c, d), (t, u), (e, f) = self.whole, self.broken, self.turn, self.open
        kick, high = drum('A1', self.bars), drum('D3', self.bars)
        on = plan.steps
        roll = [Note(self.beat(a) - 4 + s, 0.25, pitch('A1'), v) for s, v in ((0, 0.5), (1, 0.55), (2, 0.6), (2.5, 0.64), (3, 0.7), (3.25, 0.74))]
        roll += [Note(self.beat(u) + 2 + s / 4, 0.25, pitch('A1'), 0.5 + 0.06 * s) for s in range(6)]
        kicks = on(a, b - 1, FOUR, kick, velocity=0.72) + on(b, b, LAST_BAR, kick, velocity=0.72) + on(c, d, FOUR, kick, velocity=0.69) + on(e, f, FOUR, kick, velocity=0.67)
        return [
            Part('kick', 'fight', made.boom(ring=0.28, drop=2.4, knock=0.55), sorted(kicks + roll, key=lambda n: n.start), -21.5, space=None, tone={'highpass': 38}, pitched=False),
            Part('off hat', 'fight', made.hat(ms=75, low=6000), tuned(on(a, b, OFF_HAT, high, velocity=0.4) + on(c, d, OFF_HAT, high, velocity=0.44) + on(e, f, OFF_HAT, high, velocity=0.5), ((1, 1),)), -30, pan=0.12, space=-20, pitched=False),
            Part('running hat', 'fight', made.hat(ms=26, low=7500), tuned(on(c, d, RUN_HAT, high, velocity=0.4) + on(e, f, RUN_HAT, high, velocity=0.46), ((1, 1),)), -35.5, pan=-0.25, space=-20, pitched=False),
            Part('clap', 'fight', made.seeds(low=900, high=6500, ms=80), on(c, d, CLAP, high, velocity=0.62) + on(e, f, CLAP, high, velocity=0.72), -29.5, space=-9, pitched=False),
            Part('crash', 'fight', made.hat(ms=1500, low=3200), [Note(self.beat(bar), 4, 60, loud) for bar, loud in ((a, 0.6), (c, 0.75), (e, 0.9), (e + 8, 0.6))], -34, space=-8, pitched=False),
            Part('riser', 'fight', made.sweep(240, 6500, hollow=0.8), [Note(self.beat(3), 8, 60, 0.6), Note(self.beat(d), 4, 60, 0.35), Note(self.beat(t), 8, 60, 0.8), Note(self.beat(self.falls), 6.75, 60, 0.9)], -32, space=-9, pitched=False),
            Part('deep hit', 'fight', made.boom(ring=2.4, drop=0.9, knock=0.35), [Note(3.25, 4, pitch('D2'), 0.9), Note(self.beat(c), 4, pitch('D2'), 0.8), Note(self.beat(t), 4, pitch('D2'), 0.9),
                 Note(self.beat(self.falls) + 6.75, 6, pitch('D2'), 1)], -29, space=-7, tone={'highpass': 30}, pitched=False),
            Part('floor falls in', 'fight', made.zap(top=1500, ms=1500, fall_ms=420), [Note(self.beat(t), 4, pitch('D2'), 0.8), Note(self.beat(self.falls), 4, pitch('D2'), 0.6)], -33, space=-6, pitched=False),
        ]

    def zaps(self, plan):
        (c, d), (e, f) = self.broken, self.open
        written = ['.... .... .... ..0.', '.... .... .... ....', '.... ...0 .... ....', '.... .... .... 0.1.']
        return Part('zaps', 'fight', made.zap(), plan.steps(c, d, written, plan.high, velocity=0.5) + plan.steps(e, f, written, plan.high, velocity=0.6), -36, pan=0.4, space=-7, pitched=False)

    def bass(self, plan, level=-22):
        notes = [n for span, key, loud in ((self.whole, 'whole', 0.76), (self.broken, 'broken', 0.66), (self.open, 'open', 0.59))
                 for n in plan.steps(*span, BASS[key], plan.low, gate=0.78, velocity=loud)]
        return Part('bass', 'fight', made.acid(105, 1900, q=1.9, ms=62, rise_ms=3, release=0.018, drive=1.5), sorted(notes, key=lambda n: n.start), level, space=None, tone={'highpass': 36}, figure=True)

    def light(self, notes_at_turn):
        """The light's own chord, D and A, then E, then B, then F sharp: a note more each time it opens; at the fall it is drawn in and closes."""
        first, turn, falls = self.beat(1), self.beat(self.turn[0]), self.beat(self.falls)
        notes = [Note(first, 16, pitch('D3'), 0.6), Note(first + 3.25, 12.75, pitch('A3'), 0.5)]
        notes += [Note(turn + i * 0.75, 8 - i * 0.75, pitch(p), 0.6) for i, p in enumerate(notes_at_turn)]
        notes += [Note(falls, 6.75, pitch(p), 0.6) for p in notes_at_turn] + [Note(falls + 6.75, 9, pitch(p), 0.55) for p in ('D3', 'A3', 'D4')]
        return Part('light', 'fight', made.pad(bright=1500, attack=0.35, release=1.2, cents=8, drift=0.5), notes, -27.5, space=-5, tone={'highpass': 120}, figure=True)

    def claims(self):
        def notes(score, name, span):
            return [n for p in score.parts if p.name == name for n in p.notes if self.beat(span[0]) <= n.start < self.beat(span[1]) + 4]

        def a_beat(score, span):
            return {sum(int(n.start) == beat for n in notes(score, 'bass', span)) for beat in range(self.beat(span[0]), self.beat(span[1]) + 4)}

        return [
            ('the bass has one sixteenth a beat, then two, then three', lambda s: [a_beat(s, span) for span in (self.whole, self.broken, self.open)] == [{1}, {2}, {3}]),
            ('no bass note falls on a kick', lambda s: not {n.start for n in notes(s, 'bass', (1, self.bars))} & {n.start for n in notes(s, 'kick', (self.whole[0], self.falls))}),
            ('the solo cello is higher in every phase', lambda s: (tops := [max((n.pitch for n in notes(s, 'cello', span)), default=0) for span in (self.whole, self.broken, self.open)]) == sorted(set(tops))),
            ('nothing drums while the game stands still for six beats, nor after the fall', lambda s: not [n for n in notes(s, 'kick', (1, self.bars)) if 0 <= n.start - self.beat(self.turn[0]) < 6 or n.start >= self.beat(self.falls)]),
        ]


# ---------------------------------------------------------------- home
H = Fight(8, 12, 16)
OPEN_CHORDS = [(2, 'B D F# A E', 'B1 F#2', 'F#3 B3 D4'), (2, 'G B D E F#', 'G1 D2', 'G3 B3 D4'), (2, 'D F# A B E', 'D2 A2', 'F#3 A3 D4'), (2, 'A C# E B D', 'A1 E2', 'E3 A3 C#4')]
HG = Ground([(4, 'D A E F', 'D2 A2', 'D3 A3'), (8, 'D F A E C', 'D2 A2', 'F3 A3 E4'), (8, 'D F A E C', 'D2 A2', 'F3 A3 D4'), (2, 'C E G D F', 'C2 G2', 'E3 G3 D4'), (2, 'G B D A F', 'G1 D2', 'G3 B3 D4'),
             (2, 'D A E B F#', 'D2 A2', 'D3 A3 E4 B4'), *OPEN_CHORDS, *OPEN_CHORDS[:2], (2, 'A C# E B D', 'A1 E2', 'E3 A3 C#4'), (2, 'D F# A B E', 'D2 A2', 'F#3 A3 D4'), (9, 'D A E B F#', 'D2 A2', 'D3 A3 D4')])
RISES = """D3:2 A3:2 | E4:4~ | E4:1 D4:1 B3:2 | A3:4 | D3:2 A3:2 | F4:4~ | F4:1 E4:1 D4:2 | E4:4"""
H_LOW = [Note(n.start, n.length, n.pitch - 12, n.velocity) for n in line('mf ' + RISES, H.whole[0])]
H_TWO = line('f ' + RISES + ' | G4:3 F4:1 | E4:2 D4:2 | B3:3 D4:1 | A3:4', H.broken[0])
H_THREE = line("""ff D4:2 A4:2 | F#5:3 E5:1 | D5:4~ | D5:2 B4:2 | A4:3 B4:1 | D5:2 F#5:2 | E5:4~ | E5:4 |
                  D4:2 A4:2 | F#5:3 A5:1 | G5:3 F#5:1 | D5:2 E5:2 | E5:2 C#5:2 | A4:2 C#5:2 | D5:4~ | D5:4""", H.open[0])
H_IN = line('mp D2:4~ | D2:4 | mf A2:4~ | A2:3 r:1')
H_TURN = line('f E4:4~ | E4:2 F#4:1.5 r:.5', H.turn[0])
H_END = line('mf E4:4~ | E4:2.75 D3:1.25~ | p D3:4~ | D3:4 | r:4', H.falls)
H_ACID = {
    'a': "D3' . D3 D3~ E3 . A3' . D3 . C4~ B3 A3' . E3 .", 'b': "D3 D3' . A3~ D4 . D3 . E3' . D3 . A3~ B3 A3 .", 'c': "D3' . D3 E3~ F3 . A3' . E4~ D4 B3 . A3' E3 D3 .", 'd': "D3 . D3' E3~ F3 G3~ A3 . C4' A3~ B3 . D4 E4' D4 A3",
    'C': "C3' . C3 E3~ G3 . D4' . C4~ G3 E3 . G3' . D3 .", 'G': "G2' . G2 B2~ D3 . B3' . A3~ G3 D3 . B2' . D3 .", 'B': "B2' . B2 D3~ F#3 . B3' F#3 D4~ B3 F#3 . A3' F#3 D3 B2",
    'D': "D3' . D3 F#3~ A3 . D4' A3 E4~ D4 A3 . F#4' D4 A3 D3", 'A': "A2' . A2 C#3~ E3 . A3' E3 B3~ A3 E3 . C#4' A3 E3 A2", 'E': "G2' . G2 B2~ D3 . G3' D3 B3~ G3 D3 . F#4' E4 D4 B3",
}
HOME = [
    *H.drums(HG), H.zaps(HG), H.bass(HG), H.light(('D3', 'A3', 'E4', 'B4', 'F#5')),
    Part('cello', 'fight', Echoing(17, 42, ((1, 0.7), (4, 0.95), (4.7, 0.6), (5, 0.95), (6, 0.9), (8, 0.7), (9, 0.95), (12, 0.8), (13, 1), (16, 0.75), (17, 1), (20, 0.8), (21, 1), (24, 0.8), (25, 0.8), (26.5, 1), (27, 1), (34, 0.86), (35, 1), (43, 1), (44.5, 0.75), (47, 0.4), (51, 0.4)), wet=0.24),
         last_of([H_IN, H_LOW, H_TWO, H_TURN, H_THREE, H_END]), -18.5, pan=0.05, space=-10, lean_ms=-70, tone={'highpass': 55}, lead=True),
    Part('cello section', 'fight', Sampled(41, 49, ((1, 0.9), (27, 0.95), (43, 0.95))), octaves(H_THREE, -12), -23.5, pan=-0.15, space=-8, lean_ms=-140, tone={'highpass': 80}, doubles=('cello',)),
    Part('high strings', 'fight', Sampled(21, 49, ((1, 0.6), (21, 0.6), (24, 0.8), (27, 0.92), (43, 0.92))), H_THREE, -25, pan=-0.2, space=-7, lean_ms=-130, tone={'highpass': 250}, doubles=('cello', 'cello section')),
    Part('voices', 'fight', Sampled(17, 52, ((1, 0.7), (27, 0.75), (35, 0.95), (43, 0.9))), HG.pad(*H.open, 0.6), -28, space=-6, lean_ms=-170, tone={'highpass': 180, 'lowpass': 6000}, doubles=('cut pad',), figure=True),
    Part('cut pad', 'fight', made.shaped(made.pad(bright=1700, attack=0.05, release=0.2, cents=9), gated('x.x- x.xx .xx. x-x.')), HG.pad(13, 18, 0.45) + HG.pad(19, 24, 0.6) + HG.pad(*H.open, 0.62), -28.5, space=-9, tone={'highpass': 220}, figure=True),
    Part('acid', 'fight', made.Acid(((1, 0.2), (13, 0.18), (20, 0.5), (24.9, 0.85), (27, 0.6), (34, 0.8), (42.9, 1), (43, 0.4)), q=9, decibels=((1, -3), (13, -3), (18.9, -2), (19, 0), (24.9, 2.5), (27, -3), (42, -1)), beats=0.75, wet=0.3),
         riffs(H.broken[0], 'a b a d a b c d C C G G', H_ACID, 0.58) + riffs(H.open[0], 'B B E E D D A A B B E E A A D D', H_ACID, 0.62), -24, pan=-0.12, space=-13, tone={'highpass': 150}, figure=True),
]

# ---------------------------------------------------------------- runes
R = Fight(8, 12, 14)
RG = Ground([(4, 'D A Eb F#', 'D2 A2', 'D3 A3'), (8, 'D F# A Eb G C Bb', 'D2 A2', 'F#3 A3 D4'), (8, 'D F# A Eb G C Bb', 'D2 A2', 'F#3 A3 D4'), (2, 'Eb G Bb D F# A C', 'Eb2 Bb2', 'G3 Bb3 Eb4'), (2, 'C Eb G D F# A Bb', 'C2 G2', 'G3 C4 Eb4'),
             (2, 'D A Eb F# C', 'D2 A2', 'D3 A3 Eb4 C5'), (2, 'D F# A Eb G C Bb', 'D2 A2', 'F#3 A3 D4'), (2, 'G Bb D F# A C Eb', 'G1 D2', 'G3 Bb3 D4'), (2, 'Eb G Bb D F# A C', 'Eb2 Bb2', 'G3 Bb3 Eb4'), (2, 'D F# A Eb G C Bb', 'D2 A2', 'F#3 A3 D4'),
             (2, 'G Bb D F# A C Eb', 'G1 D2', 'G3 Bb3 D4'), (2, 'C Eb G D F# A Bb', 'C2 G2', 'G3 C4 Eb4'), (2, 'D F# A Eb G C Bb', 'D2 A2', 'F#3 A3 D4'), (9, 'D A Eb F#', 'D2 A2', 'D3 A3 D4')])
BOWED = {
    'a': "D3' . D3 D3 Eb3' . D3 D3 F#3' . Eb3 D3 C3' . D3 .", 'b': "D3' . D3 D3 Eb3' . D3 D3 G3' . F#3 Eb3 D3' . C3 .", 'c': "A3' . A3 A3 Bb3' . A3 G3 F#3' . G3 F#3 Eb3' . D3 .",
    'd': "D3' . D3 Eb3 F#3' . G3 A3 Bb3' . A3 G3 F#3' . Eb3 .", 'E': "Eb3' . Eb3 Eb3 G3' . Eb3 Eb3 Bb3' . G3 Eb3 D3' . Eb3 .", 'C': "C3' . C3 C3 Eb3' . C3 C3 G3' . Eb3 D3 C3' . D3 .",
    'G': "G3' . G3 G3 Bb3' . G3 G3 D4' . Bb3 A3 G3' . F#3 .",
}
R_ACID = {
    'a': "D3 . D3' D4~ C4 . D3 . Eb3' . D3 . A3~ Bb3 A3 .", 'b': ". D3 D3' . F#3~ A3 . D3 . C4' . D4~ Eb4 D4 A3 F#3", 'c': "D3' D3 A3 D3 Bb3' D3 A3 D3 G3' D3 F#3 D3 Eb3' D3 C3 D3", 'd': "D4' D3 C4 D3 Bb3' D3 A3 D3 C4' D3 Eb4~ D4 D3' F#3 A3 C4",
    'E': "Eb3' Eb3 G3 Eb3 Bb3' Eb3 G3 Eb3 D4' Eb3 Bb3 G3 Eb4' D4 Bb3 G3", 'C': "C3' C3 G3 C3 Eb4' C3 D4 C3 C4' C3 G3 Eb3 D4' C4 G3 Eb3", 'G': "G2' G2 D3 G2 Bb3' G2 A3 G2 G3' G2 D3 Bb2 D4' Bb3 G3 D3",
}
R_IN = line('mp D2:4~ | D2:4 | mf Eb2:4 | D2:3 r:1')
R_LOW = line('mf r:4 | r:4 | D3:3 Eb3:1 | F#3:4 | r:4 | r:4 | G3:2 F#3:1 Eb3:1 | D3:4', R.whole[0])
R_TWO = line('f D4:3 C4:1 | A3:4 | r:4 | Bb3:2 A3:1 F#3:1 | D4:3 Eb4:1 | F#4:4 | G4:2 F#4:1 Eb4:1 | D4:4 | Eb4:3 G4:1 | Bb4:2 G4:2 | G4:3 Eb4:1 | C4:4', R.broken[0])
R_THREE = line("""ff A4:3 Bb4:1 | A4:2 F#4:2 | G4:3 A4:1 | Bb4:2 D5:2 | Eb5:3 D5:1 | Bb4:4 | A4:2 G4:1 F#4:1 | A4:4 |
                  D5:3 Eb5:1 | D5:2 Bb4:2 | C5:3 D5:1 | Eb5:2 G5:2 | F#5:4~ | F#5:4""", R.open[0])
R_TURN = line('f Eb4:4~ | Eb4:2 F#4:1.5 r:.5', R.turn[0])
R_END = line('mf F#4:4~ | F#4:2.75 D3:1.25~ | p D3:4~ | D3:4 | r:4', R.falls)
DRIVEN = riffs(R.whole[0], 'a b a b a b c d', BOWED, 0.66, 0.9) + riffs(R.broken[0], 'a b c d a b c d E E C C', BOWED, 0.7, 0.9) + riffs(R.open[0], 'a c G G E E a d G G C C a d', BOWED, 0.62, 0.9)
RUNES = [
    *R.drums(RG), R.zaps(RG), R.bass(RG), R.light(('D3', 'A3', 'Eb4', 'F#4')),
    Part('driving cellos', 'fight', Sampled(41, 48, ((1, 0.95), (45, 0.95))), DRIVEN, -21, pan=0.22, space=-15, lean_ms=-35, tone={'highpass': 95, 'shelves': ((1700, 4),)}, figure=True),
    Part('high cellos', 'fight', Sampled(31, 48, ((1, 0.95), (45, 0.95))), [n for n in octaves(DRIVEN) if n.start >= R.beat(R.open[0])], -25, pan=-0.25, space=-13, lean_ms=-35, tone={'highpass': 200}, figure=True, doubles=('driving cellos',)),
    Part('cello', 'fight', Echoing(17, 42, ((1, 0.68), (4.7, 0.84), (5, 0.76), (13, 0.84), (24.9, 0.88), (25, 0.8), (26.5, 0.96), (27, 1), (41, 1), (42.5, 0.75), (45, 0.4), (49, 0.4)), wet=0.28), last_of([R_IN, R_LOW, R_TWO, R_TURN, R_THREE, R_END]), -18, pan=0.02,
         space=-9, lean_ms=-70, tone={'highpass': 55}, lead=True),
    Part('high strings', 'fight', Sampled(21, 49, ((1, 0.6), (27, 0.9), (41, 0.9))), R_THREE, -26, pan=-0.2, space=-7, lean_ms=-130, tone={'highpass': 250}, doubles=('cello',)),
    Part('voices', 'fight', Sampled(17, 52, ((1, 0.7), (27, 0.8), (35, 0.95), (41, 0.9))), RG.pad(*R.open, 0.6), -29, space=-6, lean_ms=-170, tone={'highpass': 180, 'lowpass': 6000}, doubles=('cut pad',), figure=True),
    Part('cut pad', 'fight', made.shaped(made.pad(bright=1500, attack=0.05, release=0.2, cents=9), gated('x.x. x.xx x.x. x.x-')), RG.pad(*R.broken, 0.45) + RG.pad(*R.open, 0.6), -30, space=-9, tone={'highpass': 220}, figure=True),
    Part('acid', 'fight', made.Acid(((1, 0.2), (13, 0.2), (20, 0.6), (24.9, 0.9), (27, 0.62), (34, 0.85), (40.9, 1), (41, 0.4)), q=9.5, decibels=((1, -4), (13, -4), (24, -2), (27, -2.5), (40, 0)), beats=0.75, wet=0.3),
         riffs(R.broken[0], '. a . b a b a d E E C C', R_ACID, 0.6) + riffs(R.open[0], 'c d G G E E c d G G C C c d', R_ACID, 0.62), -23.5, pan=-0.15, space=-13, tone={'highpass': 150}, figure=True),
]

ANSWERS = {'outside': 'the acid line and the bowed riff keep to their own figure over D, and slide through what lies between',
           'parallels': 'octaves are meant: a line doubled to stand larger', 'muddy': 'low for one held note under another, as the stone speaks'}


def sketch(number, bpm, fight, plan, parts, answers):
    return Score(id=f'mus.monolith.sketch.{number}', clock=Clock(bpm=bpm, bars=fight.bars), key='D', stems=('fight',), chords=plan.chords, parts=parts, space={'seconds': 2.4, 'dark_hz': 2200}, loudness=LOUDNESS,
                 seed=9800 + number, claims=fight.claims(), answers=ANSWERS | answers, once=Once(beats=fight.ends * 4, fade=6))


SCORES = {'home': (sketch(1, 150, H, HG, HOME, {'rubs': 'one beat, on the way from F to E'}), H), 'runes': (sketch(2, 140, R, RG, RUNES, {'rubs': 'the E flat over D is the colour of the mode: two beats at the most, but where the light opens, and there it is meant'}), R)}
LISTEN_FOR = {
    'home': 'The cello sings over the beat and climbs an octave with each break. Does each phase feel stronger, and does the last one open?',
    'runes': 'Many cellos play the riff itself, darker and more driving. Is it better for a stone than a song?',
}

if __name__ == '__main__':
    take = asked('M6')
    for key, (score, _) in SCORES.items():
        report(score)
        if take:
            publish(score, take, {'fight': {'category': 'music', 'source': 'recipes/M6/monolith_sketches.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)', 'listen_for': LISTEN_FOR[key]}}, mixes=[])
