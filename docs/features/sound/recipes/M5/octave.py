"""The main theme with the melody `octave` of `entrance_sketches.py`, which the owner chose, an octave deeper, where the old tune lay, and the acid line written round
it. The owner's wishes: the first squelch at 0:07 is to be heard and to belong to the melody, which begins just before it; nothing in the acid may come from the old tune; the
cello is as loud as it was in the shipped theme; large and slow as film music is, with Hans Zimmer named for it.

WHAT WAS WRONG BEFORE, measured: the high cello and the second one under it stood in the acid's own range, and the acid was 3 to 4 dB further under them than in the shipped theme.

THE MELODY, one breath at 105 BPM
  D lifts to the D above just before the bar, and that D is held: into it the acid speaks. Then it falls, C, A, B flat, A, F. The same from C. Then home, D, before the
  second squelch. The leap grows as the piece goes on: a third, a sixth, an octave.

THE ACID keeps its sound, its steps, slides and accents, its places and its way of opening. Its notes are new wherever they were the old tune's: it says the new melody in bars 17
to 20 alone and in 25 to 32 with the cello; the riff made of the old tune's first bars is made of the new one's; the squelch at 0:07 takes up the cello's leap and falls with it.
What was chords and steps only stays. With the old tune its B goes too: the whole theme has B flat, as the desert and the rift have.

THE TWO
  plain  The melody, the deep voice and the track.
  wide   With what makes film music large: low cellos that pulse on one note and grow, and horns and a low swell that join as the climax holds its long notes.
"""

from dataclasses import replace

from recipes.M2.sketches import chords
from recipes.M5.entrance_sketches import DEEP, INTO, INTO_CHORDS, INTO_PADS, at, between, but, of, struck
from recipes.M5.menu_theme import BARS, HOME, SCORE, T
from recipes.M5.night_sketches import NOTES, Echoing, last_of
from recipes.M5.riff_sketches import bridge, octaves
from recipes.music.notation import Note, held, pitch, swell
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, asked, publish

OLD = {p.name: p for p in SCORE.parts}
GOES_ON = """r:3 mf D3:1 | A3:2 G3:.5 F3:.5 D3:1 | Bb3:2 A3:.5 F3:.5 C3:1 | C4:2 A3:1 G3:1 | A3:3 D3:1 |
             f D4:2 C4:.5 Bb3:.5 G3:1 | E4:2 D4:.5 C4:.5 G3:1 | mf A3:1 F3:.5 E3:.5 D3:2 | mp E3:3 r:1"""
ONCE = """r:3 mf D3:1 | f D4:3 C4:.5 A3:.5 | Bb3:1.5 A3:.5 F3:1 C3:1 | C4:3 A3:.5 G3:.5 | A3:1 F3:.5 E3:.5 D3:2"""
TWICE = ONCE.replace('D3:2', 'D3:2 |') + """ D4:3 C4:.5 A3:.5 | Bb3:1.5 A3:.5 F3:1 C3:1 | D4:2 C4:1 A3:1 | G3:1 E3:2 D3:1"""
CLIMAX = """r:2 mf D3:2 | f D4:4~ | D4:2 C4:1 A3:1 | Bb3:3 A3:1 | G3:3 A3:1 | F4:4 | E4:3 C4:1 | D4:3 A3:1 | D3:4"""
PADS = 'F3,A3,D4:4 | F3,Bb3,D4:4 | G3,C4,E4:4 | G3,A3,E4:2 F3,A3,D4:2'
PAD_CHORDS = 'D F A C G | Bb D F | C E G A | A E G; 2 D F A'
PADS_AGAIN, CHORDS_AGAIN = 'F3,A3,D4:4 | F3,Bb3,D4:4 | G3,C4,E4:4 | G3,C4,E4:4', 'D F A C | Bb D F | C E G A D | C E G D'
MINOR, HOME_CHORD = 'G3,Bb3,D4:4', 'F3,A3,D4:4'
CHANGED = ((1, INTO_PADS, INTO_CHORDS), (4, PADS, PAD_CHORDS), (17, PADS, PAD_CHORDS), (22, MINOR, 'G Bb D A F'), (25, PADS, PAD_CHORDS), (29, PADS_AGAIN, CHORDS_AGAIN), (43, MINOR, 'G Bb D A'), (44, MINOR, 'G Bb D A'), (47, HOME_CHORD, 'D F A C Bb'), (54, MINOR, 'G Bb D A C'))
"""Bar, pads and chord where the harmony follows the new melody."""
UNDER_FIRST = 'mp D2:4 | F2:3 D2:1 | E2:2 C2:2 | A2:2 D2:2 | D2:2 F2:1 E2:1'
UNDER = 'mp D2:3 C2:1 | F2:3 D2:1 | G2:3 E2:1 | A2:4 | F2:3 G2:1 | G2:4 | F2:2 D2:2 | A2:2 G2:1 E2:1'
UNDER_ACID = 'mp D2:4 | F2:3 D2:1 | E2:2 C2:2 | A2:2 D2:2 | D2:4 | F2:3 D2:1 | G2:4 | C2:4'
UNDER_CLIMAX = 'f F2:4 | G2:4 | D2:4 | G2:4 | F2:4 | G2:4 | A2:4 | D2:4'
BACK = 'mp F2:3 G2:1 | G2:4 | F2:2 D2:2 | A2:2 G2:1 E2:1 | D2:4~ | D2:4~ | D2:4 | A2:2 G2:1 E2:1'

# Bow weight. In each bar in which the acid answers, the held note is let go under it and taken up again.
LEAD = ((1, 0.6), (3.75, 0.66), (4, 0.86), (4.15, 0.72), (4.35, 0.46), (4.8, 0.48), (5, 0.8), (5.6, 0.7), (6, 0.88), (6.9, 0.8), (7.2, 0.82), (7.9, 0.6), (8, 0.4), (8.7, 0.55), (9, 0.76), (10, 0.82), (11, 0.88), (12, 0.8), (12.3, 0.52), (12.7, 0.56), (13, 0.9), (14, 0.97),
        (15, 0.84), (16, 0.62), (16.3, 0.42), (17, 0.4), (24.7, 0.6), (25, 0.84), (25.6, 0.66), (26, 0.78), (27, 0.86), (27.6, 0.68), (28, 0.74), (29, 0.86), (29.6, 0.68), (30, 0.8), (31, 0.86), (32, 0.62), (33, 0.8), (35, 0.88), (36.3, 0.66), (37, 0.96), (38, 1), (39.5, 0.84), (40, 0.7),
        (41, 0.84), (43, 0.8), (44.5, 0.76), (45, 0.9), (47, 0.86), (48.5, 0.74), (49, 0.78), (50, 0.84), (52, 0.6), (53, 0.6), (54, 0.74), (55.5, 0.72), (56.4, 0.6), (57, 0.5))
SECOND = (*[p for p in DEEP if p[0] <= 3.8], (4, 0.52), (4.3, 0.4), (4.9, 0.42), (5, 0.55), (7.9, 0.52), (8, 0.46), (9, 0.6), (13, 0.66), (16, 0.52), (17, 0.5), (25, 0.55), (33, 0.62), (41, 0.88), (48, 0.84), (49, 0.62), (53, 0.58), (56, 0.4), (57, 0.2))


def bars_changed():
    return tuple((bar, bar + text.count('|')) for bar, text, _ in CHANGED)


def pads():
    old = [Note((b - 1) * 4, 4, p, 0.5) for b in range(1, BARS + 1) for p in T.high[b][:3]]
    return held(last_of([[replace(n, velocity=0.5) for bar, text, _ in CHANGED for n in at(bar, text)], but(old, *bars_changed())]))


def on_chords(first, last, loud, voices=3):
    """A part that holds the chords, on the new ones."""
    every = pads_by_bar()
    return held([Note((b - 1) * 4 + start, length, p, loud) for b in range(first, last + 1) for start, length, chord in every[b] for p in chord[:voices]])


def pads_by_bar():
    every = {b: [(0, 4, T.high[b][:3])] for b in range(1, BARS + 1)}
    for bar, text, _ in CHANGED:
        for i, written in enumerate(text.split('|')):
            spans, start = [], 0
            for token in written.split():
                notes, length = token.split(':')
                spans.append((start, float(length), [pitch(p) for p in notes.split(',')]))
                start += float(length)
            every[bar + i] = spans
    return every


def melody():
    settles = [replace(n, start=n.start + 144) for n in between(at(8, GOES_ON), (13, 16))]
    second = [replace(n, length=2) if n.start == 156 else n for n in at(32, GOES_ON) if n.start >= 128]
    return last_of([at(3, ONCE), at(8, GOES_ON), at(24, TWICE), second, at(40, CLIMAX), settles, HOME])


CELLO = melody()
DEEPLY = last_of([at(bar, text) for bar, text in ((1, INTO), (4, UNDER_FIRST), (9, UNDER), (25, UNDER_ACID), (33, UNDER), (41, UNDER_CLIMAX), (49, BACK))])
WIDE_SPANS = ((9, 11), (13, 15), (33, 48))


def pulse():
    """Eighths on the bass's own notes, an octave over it, never where the acid answers alone."""
    return [Note((b - 1) * 4 + i / 2, 0.36, T.low[b][2 if i != 7 else 3], 0.6 + 0.2 * (i in (0, 3, 6))) for a, z in WIDE_SPANS for b in range(a, z + 1) for i in range(8)]


# The riffs of `riff_sketches.RIFFS` that were the old tune, step for step on the notes of the new one.
RIFFS = {
    'tune': "D3' . D4~ D4 . C4 A3~ A3 Bb3' . Bb3~ A3 . F3' . .",
    'reply': ". . . . D3' . A3~ C4 D4 . D4'~ C4 . A3~ G3 F3",
    'close': "D3' . D4~ D4 . C4 A3~ G3 F3' . G3~ E3 . D3~ C3 D3",
}


def acid():
    new = lambda bar, name, loud: [replace(n, start=n.start + (bar - 1) * 4) for n in riff(RIFFS[name], loud)]
    says = struck(octaves(last_of([between(CELLO, (24, 32))])), 0.58)
    alone = struck(octaves([replace(n, start=n.start + 48) for n in at(4, ONCE) if n.start >= 16]), 0.6)
    taken = ((4, 4), (16, 21), (23, 23), (25, 32), (39, 39), (43, 43), (47, 47), (55, 55))
    return last_of([but(OLD['acid'].notes, *taken), alone, [n for n in says if n.start >= 96], new(4, 'reply', 0.6), new(16, 'reply', 0.6), new(21, 'tune', 0.6), new(23, 'tune', 0.6), new(39, 'tune', 0.6), new(43, 'tune', 0.64),
                    new(47, 'tune', 0.64), new(55, 'close', 0.46)])


def riff(written, loud):
    """One bar in sixteenths: ' is an accent, ~ a slide into the next."""
    return [Note(i / 4, 0.25 if '~' in step else 0.155, pitch(step.strip("'~")), loud + (0.25 if "'" in step else 0)) for i, step in enumerate(written.split()) if step != '.']


ACID = acid()


def parts(wide):
    now = {
        'cello': {'voice': Echoing(17, 42, LEAD, wet=0.3), 'notes': CELLO, 'level': -22.6},
        'cello section': {'voice': Sampled(41, 49, ((1, 0.5), (24.7, 0.6), (25, 0.72), (32.9, 0.6), (40.5, 0.8), (41, 0.95), (47, 0.95), (49, 0.5))), 'notes': between(CELLO, (25, 28)) + between(CELLO, (41, 48)), 'level': -27.5},
        'high strings': {'voice': Sampled(21, 49, ((1, 0.4), (9, 0.5), (13, 0.8), (16, 0.6), (33, 0.7), (37, 0.95), (40, 0.8), (41, 0.95), (48, 0.86), (49, 0.5))), 'notes': octaves(between(CELLO, (13, 15)) + between(CELLO, (37, 39)) + between(CELLO, (41, 48))), 'level': -29},
        'pad': {'notes': swell(pads(), ((1, 0.45), (2, 0.75), (4, 0.8), (5, 0.75), (9, 0.85), (17, 0.55), (24, 0.8), (33, 1), (41, 1.1), (49, 0.95), (53, 1.1), (56, 0.9), (57, 0.45)))},
        'acid': {'notes': ACID},
        'chopped cello': {'notes': on_chords(17, 24, 0.66, 2)},
        'voices': {'notes': on_chords(39, 50, 0.6)},
        'deep hit': {'notes': [Note(12, 4, pitch('D2'), 0.6), *but(OLD['deep hit'].notes, (1, 1))]},
        'low strings': {'voice': Sampled(51, 49, ((1, 0.05), (50, 0.3), (53, 0.72), (56, 0.4), (57, 0.05))), 'notes': [replace(n, length=n.length - 1) for n in OLD['low strings'].notes if n.start]},
    }
    more = [Part('deep cello', 'bed', Echoing(17, 42, SECOND, wet=0.14), DEEPLY, -27.5, pan=-0.1, space=-8, lean_ms=-60, tone={'highpass': 45}, lead=True)]
    if wide:
        more += [
            Part('pulsing cellos', 'bed', Sampled(41, 48, ((1, 0.5), (9, 0.5), (13, 0.66), (16, 0.5), (33, 0.6), (40, 0.85), (41, 0.9), (48, 1))), pulse(), -33.5, pan=0.18, space=-10, lean_ms=-25, tone={'highpass': 60, 'lowpass': 1400}, figure=True),
            Part('horns', 'bed', Sampled(17, 60, ((1, 0.5), (40.4, 0.4), (42, 0.72), (44, 0.7), (45, 0.86), (47, 0.95), (48.4, 0.7), (49, 0.4))), between(CELLO, (41, 48)), -30, pan=-0.16, space=-5, lean_ms=-60, tone={'highpass': 90, 'lowpass': 1500}, doubles=('cello',)),
            Part('low swell', 'bed', Sampled(17, 57, ((1, 0.2), (40, 0.1), (40.9, 0.5), (41.4, 0.62), (43, 0.4), (44.8, 0.6), (45.4, 0.85), (47, 0.6), (48.8, 0.3), (49, 0.1))), at(41, 'mf F2:4 | G2:4 | D2:4~ | D2:4 | F2:4 | G2:4 | D2:4~ | D2:4'), -30, pan=0.1, space=-6, lean_ms=-80, tone={'highpass': 45, 'lowpass': 700}, figure=True),
        ]
    return [replace(p, **now.get(p.name, {})) for p in SCORE.parts] + more


def harmony():
    under = dict(SCORE.chords)
    for bar, _, text in CHANGED:
        under |= {bar + i: chord for i, chord in enumerate(chords(text).values())}
    return under


CLAIMS = [
    NOTES,
    ('bass line, drums and wind are the shipped ones, note for note', lambda s: all(of(s, n) == OLD[n].notes for n in ('rolling bass', 'kick', 'hand', 'hats', 'wind'))),
    ('the acid sounds and opens as it did, in the same bars', lambda s: replace(OLD['acid'], notes=ACID) == next(p for p in s.parts if p.name == 'acid') and {n.start // 4 for n in ACID} == {n.start // 4 for n in OLD['acid'].notes}),
    ("the old tune's first notes, D A G A B, are nowhere, and no B is", lambda s: not any(motif(p.notes, (7, -2, 2, 2)) for p in s.parts if p.pitched) and not any(n.pitch % 12 == 11 for p in s.parts if p.pitched for n in p.notes)),
    ('the melody begins on the last beat before the first squelch\'s bar and is home before the second', lambda s: CELLO[0].start == 11 and [n for n in CELLO if n.start < 28][-1].pitch == pitch('D3') and not between(CELLO, (8, 8))[0].start < 31),
    ('the cello lies where it lay: no lower than C3 and no higher than F4', lambda s: min(n.pitch for n in CELLO) == pitch('C3') and max(n.pitch for n in CELLO) == pitch('F4') == max(n.pitch for n in OLD['cello'].notes)),
    ('its highest note comes once, in the climax', lambda s: [int(n.start // 4) + 1 for n in CELLO if n.pitch == pitch('F4')] == [45]),
]
SCORES = {key: replace(SCORE, id=f'mus.menu.octave.{i}', parts=parts(key == 'wide'), chords=harmony(), claims=CLAIMS) for i, key in enumerate(('plain', 'wide'), 1)}

WAY_OUT = bridge(5, 105)
SCORES['out'] = replace(WAY_OUT, id='mus.menu.octave.out', parts=[replace(p, notes=riff(RIFFS['close'], 0.6)) if p.name == 'acid' else p for p in WAY_OUT.parts])


def against_acid(first=1, last=BARS, least=0.24):
    """Where the cello and an acid note stand a half step or a ninth apart, and for how long: the tests of one voice against the other."""
    found = []
    for a in ACID:
        for c in CELLO:
            both = min(a.end, c.end) - max(a.start, c.start)
            if both >= least and abs(a.pitch - c.pitch) in (1, 11, 13) and first <= a.start // 4 + 1 <= last:
                found.append((round(a.start / 4 + 1, 2), a.pitch, c.pitch, round(both, 2)))
    return found


if __name__ == '__main__':
    import os

    print('half steps between cello and acid, bar, notes, beats:', against_acid())
    take, only = asked('M5'), os.environ.get('ONLY', '').split()
    for key, score in SCORES.items():
        if only and key not in only:
            continue
        report(score)
        if take:
            publish(score, take, {'bed': {'category': 'music', 'source': 'recipes/M5/octave.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)',
                                          'listen_for': 'Is the first squelch heard, and does it answer the melody?',
                                          'standing': {'SEAM HOLE': 'it begins with a light bow, softer than anything else in it'}}})
