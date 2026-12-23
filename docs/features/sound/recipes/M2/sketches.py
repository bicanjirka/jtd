"""Eight tunes for the storm's twins, eight bars each at 120 BPM: a piano says the tune, a plucked string the bass.

THE PLAN
What every sketch must do: be a tune one can sing back after two hearings, breathe at bar 4, keep its highest note for one place in the
second half, close on D, and hold something slow for the Thunder and something quick for the Lightning.

The level's motif is D A G A B A E in the lengths 1 2 .5 .5 2.5 .5 1. From the nearest to it to the farthest:
  1 dark     The motif itself with B flat for B. Its first note climbs D, D, F, A.
  2 fall     The motif upside down: each statement falls a fifth where the level's rose one, and each starts higher than
             the last, A C D F. Turned over again it is the level's motif: the twins as mirror images.
  3 split    The motif broken in two registers: its fifth low and slow, its run-up high and quick, in turns.
  4 call     Only the run-up, three steps to a long note that leans on the one below; from 5 the long
             note climbs, E flat, F, G.
  5 riff     The motif squeezed into one bar of eighths, 3+3+2, over a bass that moves.
  6 hammer   Free of it: one note struck over and over while the bass walks down an octave under it.
  7 arch     Free of it: long notes in two wide waves, thirds and fourths, hardly a run.
  8 zigzag   Free of it: leaps between two lines, the upper falling D C B flat A, the lower standing still.

RANKING: fall, dark, split, call, arch, zigzag, hammer, riff. `fall` is first because it has one rhythm, said three times
and broken the fourth; a range of an eleventh; statements that start on A, C, D, F, so the high point at 7 is prepared from
bar 1; chords that pull on by fifths; and held notes long enough for a second voice, which is its own mirror image. `riff`
and `hammer` are last as tunes: their life is in the bass, so they serve better as a layer under another.
"""

from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import line, name, pitch
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import SET, Once, Part, Score, cut, integrated, record, render, write

TUNES = {
    'dark': (
        """mf D4:1 A4:2 G4:.5 A4:.5  | Bb4:2.5 A4:.5 E4:1        | D4:1 A4:2 Bb4:.5 A4:.5     | C5:2.5 Bb4:.5 G4:.5 r:.5 |
           f F4:1 C5:2 Bb4:.5 C5:.5  | D5:2.5 C5:.5 G4:1         | Bb4:1 F5:2 E5:.5 D5:.5     | E5:.5 D5:.5 C#5:1 mf D5:2""",
        'D2:2 D2:2 | G2:3 A2:1 | D2:2 F2:2 | C2:2 E2:2 | F2:2 A2:2 | Bb2:3 C3:1 | Bb2:2 G2:2 | A2:2 D2:2',
        'D F A | G Bb D; 3 A C# E G | D F A | C E G Bb | F A C | Bb D F; 3 C E G | Bb D F; 2 G Bb D | A C# E G; 2 D F A',
    ),
    'fall': (
        """mf A4:1 D4:2 E4:.5 D4:.5  | C4:2.5 D4:.5 G4:1         | C5:1 F4:2 G4:.5 F4:.5      | E4:2.5 F4:.5 Bb4:.5 r:.5 |
           f D5:1 G4:2 A4:.5 G4:.5   | F4:2.5 G4:.5 C5:1         | F5:1 Bb4:2 C5:.5 D5:.5     | E5:1 C#5:1 mf D5:2""",
        'D2:2 D2:2 | C2:2 E2:2 | F2:2 F2:2 | C2:3 D2:1 | G2:2 G2:2 | F2:2 A2:2 | Bb2:2 Bb2:2 | A2:2 D2:2',
        'D F A | C E G Bb | F A C | C E G Bb; 3 G Bb D | G Bb D | F A C Eb | Bb D F | A C# E G; 2 D F A',
    ),
    'split': (
        """mf D4:1 A4:1.5 r:.5 G5:.25 A5:.25 Bb5:.5 | Bb4:1 F4:1.5 r:.5 F5:.25 G5:.25 A5:.5 |
           G4:1 Bb4:1.5 r:.5 E5:.25 F5:.25 G5:.5    | A4:1 E4:1.5 r:.5 C#5:.25 D5:.25 E5:.25 r:.25 |
           f D4:.5 A4:.5 G5:.25 A5:.25 Bb5:.5 F4:.5 C5:.5 A5:.25 Bb5:.25 C6:.5 | G4:.5 D5:.5 Bb5:.25 C6:.25 D6:2 r:.5 |
           A4:1 E5:1 G5:.25 F5:.25 E5:.5 C#5:.5 E5:.5 | mf D5:1 A4:.5 r:.5 D4:2""",
        'D2:2 D2:2 | Bb1:2 D2:2 | C2:2 E2:2 | A1:2 C#2:2 | D2:2 F2:2 | G2:2 Bb2:2 | A2:2 A1:2 | D2:2 D2:2',
        'D F A; 3 G Bb D | Bb D F | C E G Bb | A C# E G | D F A; 2 F A C | G Bb D | A C# E G | D F A',
    ),
    'call': (
        """mf G4:.5 A4:.5 Bb4:2 A4:1 | G4:.5 A4:.5 D5:2 C5:1     | A4:.5 Bb4:.5 C5:2 Bb4:1    | D4:.5 E4:.5 G4:2 E4:.5 r:.5 |
           f C5:.5 D5:.5 Eb5:2 D5:1  | D5:.5 E5:.5 F5:2 E5:1     | E5:.5 F5:.5 G5:2 C#5:1     | mf D5:.5 E5:.5 D5:3""",
        'D2:2 F2:2 | Bb2:2 F2:2 | G2:2 G2:2 | A2:2 A2:2 | C2:3 G2:1 | D2:3 C2:1 | A2:2 A2:2 | D2:4',
        'D F A | Bb D F; 3 F A C | G Bb D | A C# E G | C Eb G; 3 G Bb D | D F A; 3 C E G | A C# E G | D F A',
    ),
    'riff': (
        """mf D4:.5 A4:1 G4:.5 A4:.5 Bb4:.5 A4:.5 E4:.5 | D4:.5 A4:1 G4:.5 A4:.5 C5:.5 A4:.5 E4:.5 |
           D4:.5 Bb4:1 A4:.5 Bb4:.5 C5:.5 Bb4:.5 F4:.5  | E4:.5 C5:1 Bb4:.5 C5:.5 D5:.5 C5:.5 r:.5 |
           f F4:.5 C5:1 Bb4:.5 C5:.5 D5:.5 C5:.5 G4:.5  | G4:.5 D5:1 C5:.5 D5:.5 Eb5:.5 D5:.5 A4:.5 |
           A4:.5 E5:1 D5:.5 E5:.5 F5:.5 E5:.5 C#5:.5    | mf D5:1.5 A4:.5 D4:2""",
        'D2:1.5 D2:1.5 D2:1 | F2:1.5 F2:1.5 F2:1 | Bb1:1.5 Bb1:1.5 Bb1:1 | C2:1.5 C2:1.5 E2:1 | F2:1.5 F2:1.5 A2:1 | '
        'G2:1.5 G2:1.5 Bb2:1 | A2:1.5 A2:1.5 A2:1 | D2:2 D2:2',
        'D F A | F A C D | Bb D F | C E G Bb | F A C | G Bb D | A C# E G | D F A',
    ),
    'hammer': (
        """mf A4:.5 A4:.5 A4:.5 A4:.5 Bb4:1 A4:1        | A4:.5 A4:.5 A4:.5 A4:.5 C5:1 A4:1 |
           A4:.5 A4:.5 A4:.5 A4:.5 D5:1 A4:1           | A4:.5 A4:.5 A4:.5 A4:.5 E5:1 C#5:.5 r:.5 |
           f D5:.5 D5:.5 D5:.5 D5:.5 Eb5:1 D5:1         | D5:.5 D5:.5 D5:.5 D5:.5 F5:1 D5:1 |
           D5:.5 D5:.5 D5:.5 Bb4:.5 C#5:1.5 A4:.5     | mf D5:.5 D5:.5 D5:.5 D5:.5 D5:2""",
        'D3:2 D3:2 | C3:2 C3:2 | Bb2:2 Bb2:2 | A2:2 A2:2 | G2:2 G2:2 | F2:2 F2:2 | E2:2 A2:2 | D2:2 D2:2',
        'D F A | A C E | Bb D F A | A C# E | G Bb D | D F A | E G Bb D; 2 A C# E G | D F A',
    ),
    'arch': (
        """mf D4:2 F4:1 A4:1         | Bb4:3 A4:1                | C5:2 A4:1 F4:1             | G4:3 E4:.5 r:.5 |
           f F4:2 A4:1 D5:1          | F5:3 E5:1                 | D5:2 Bb4:1 G4:1            | A4:1 C#5:1 mf D5:2""",
        'D2:4 | G2:3 F2:1 | F2:4 | C2:4 | D2:4 | Bb2:4 | G2:4 | A2:2 D2:2',
        'D F A | G Bb D; 3 F A C | F A C | C E G | D F A | Bb D F; 3 C E G | G Bb D | A C# E G; 2 D F A',
    ),
    'zigzag': (
        """mf D5:.75 D4:.75 D5:.5 C5:.75 D4:.75 C5:.5    | Bb4:.75 D4:.75 Bb4:.5 A4:2 |
           D5:.75 D4:.75 D5:.5 C5:.75 D4:.75 C5:.5     | Bb4:.75 D4:.75 Bb4:.5 C#5:1.5 r:.5 |
           f F5:.75 F4:.75 F5:.5 E5:.75 F4:.75 E5:.5    | D5:.75 F4:.75 D5:.5 C5:2 |
           G5:.75 G4:.75 G5:.5 E5:.75 G4:.75 C#5:.5    | mf D5:.75 D4:.75 A4:.5 D5:2""",
        'D2:1.5 D2:.5 A2:1.5 A2:.5 | G2:2 D2:2 | D2:1.5 D2:.5 F2:1.5 F2:.5 | G2:2 A2:2 | Bb2:1.5 Bb2:.5 F2:1.5 F2:.5 | '
        'Bb2:2 F2:2 | E2:1.5 E2:.5 A2:1.5 A2:.5 | D2:2 D2:2',
        'D F A; 2 A C E D | G Bb D; 2 D F A | D F A; 2 F A C D | G Bb D; 2 A C# E | Bb D F; 2 F A C E | Bb D F; 2 F A C | '
        'E G Bb; 2 A C# E G | D F A',
    ),
}

LISTEN_FOR = {
    'dark': "The level's own tune with one note darkened, its first note climbing three times. Do you know it again from the level?",
    'fall': "The level's tune upside down: it falls where that one rises, and each fall starts higher than the last. Can you sing it back?",
    'split': 'One tune in two halves: a slow low one asks, a quick high one answers. Is it one tune or two scraps?',
    'call': 'A call of three steps up to a long note, eight times. Does the repeating press forward or tire?',
    'riff': "The level's tune squeezed into one bar and driven round while the bass moves. Is it a tune or only an engine?",
    'hammer': 'One note struck over and over while the bass walks down under it. Is it stubborn or dull?',
    'arch': 'Long notes in two wide waves. Has it enough danger for a fight?',
    'zigzag': 'Leaps between a falling upper line and a lower one that stands still, on an uneven beat. Does it stay in the ear?',
}

LOUD = ('dark', 'fall', 'split', 'call', 'arch')
REASON = 'limits for an effect; this is eight bars of music at the level of the fight, whose last piano note dies away'


def chords(text):
    """`D F A; 2 G Bb D`: the bar's chord, and from beat 2 another."""
    bars = {}
    for number, bar in enumerate(text.split('|'), 1):
        first, *later = (span.strip() for span in bar.split(';'))
        bars[number] = [(0, first)] + [(float(span.split(' ', 1)[0]), span.split(' ', 1)[1]) for span in later]
    return bars


def peak_bars(notes):
    top = max(n.pitch for n in notes)
    return {int(n.start // 4) + 1 for n in notes if n.pitch == top}


def lands_on_d(notes):
    return notes[-1].pitch % 12 == 2 and notes[-1].start + notes[-1].length == 32


def sketch(number, key):
    tune, bass, harmony = TUNES[key]
    notes = line(tune)
    claims = [
        (f'{key}: its top note, {name(max(n.pitch for n in notes))}, is in one bar of the second half', lambda s: len(peak_bars(notes)) == 1 and min(peak_bars(notes)) > 4),
        (f'{key}: it breathes at the end of bar 4', lambda s: not any(n.start < 15.75 < n.end for n in notes)),
        (f'{key}: it closes on D', lambda s: lands_on_d(notes)),
    ]
    if key == 'fall':
        claims.append(('fall: the motif upside down at 1, 3 and 5', lambda s: motif(notes, (-7, 2, -2, -2, 2, 5)) == [1, 5] and motif(notes, (-7, 2, -2)) == [1, 3, 5]))
    return Score(
        id=f'mus.twins.sketch.{number}',
        clock=Clock(bpm=120, bars=12),
        key='D minor',
        stems=('tune',),
        chords=chords(harmony) | {bar: [(0, 'D F A')] for bar in range(9, 13)},
        parts=[
            Part('tune', 'tune', Sampled(0, 0), notes, -20, space=-15, lead=True),
            Part('bass', 'tune', made.plucked(ring=2.8, bright=900, point=0.28, damp=0.4), line(bass), -24, space=-22,
                 tone={'highpass': 38}),
        ],
        space={'seconds': 1.6, 'dark_hz': 1500},
        loudness=-18,
        seed=9100 + number,
        claims=claims,
        answers={},
        once=Once(beats=34, fade=1.5),
    )


SCORES = {key: sketch(number, key) for number, key in enumerate(TUNES, 1)}

if __name__ == '__main__':
    import sys

    entries = []
    for key, score in SCORES.items():
        report(score)
        if len(sys.argv) > 1:
            sound = cut(render(score)[0]['tune'], score)
            file = f'r{sys.argv[1]}/{score.id}.wav'
            write(SET / 'M2' / file, sound, score.clock.rate, score.seed)
            entries.append({
                'id': score.id, 'package': 'M2', 'round': int(sys.argv[1]), 'category': 'sketch', 'heard': 'r', 'kind': 'one-shot',
                'way': 'score', 'files': [file], 'seconds': round(len(sound) / score.clock.rate, 3),
                'level': round(float(integrated(sound, score.clock.rate)), 1), 'source': 'recipes/M2/sketches.py',
                'licence': 'Apache-2.0; its piano MIT (MuseScore_General)', 'author': 'jTD', 'listen_for': LISTEN_FOR[key],
                'flags': [f'IDLE, LONG, RINGS{", LOUD" if key in LOUD else ""}: {REASON}'],
            })
    if entries:
        record(SET / 'M2/manifest.json', entries)
