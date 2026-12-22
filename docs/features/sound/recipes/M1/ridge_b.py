"""The Storm Ridge, direction B: a small patterned ensemble. No sample file: every sound is computed.

THE PLAN
Identity: rain that has found a rhythm. Two mallets drip into each other's gaps over soft held voices, and a plucked
string says one short tune, open and a little lonely. Nothing in it is grand; what grows is how many drops fall.

The motif, seven notes, D A G A B A E:   D4:1 A4:2 G4:.5 A4:.5 | B4:2.5 A4:.5 E4:1
  A fifth up and held; a step down and back as a run-up; the step past it to B, the note that makes D minor Dorian and
  the longest of the seven; then it falls to E and stays open. Its first five notes are enough to know it. For the
  boss: B flat in place of B turns it to D minor; upside down it is D G A G F G C; its run-up G A B alone is a call.

Form, 32 bars, sixteen of them the tune said twice:
   1- 8  A   The motif over D minor and G, said again with a C on top, then its run-up carried down by steps; it stops
             open on B over G.
   9-16  A'  The motif again, then a fourth of the way up on F and G; the highest note so far is D5. It lands on A minor
             through a leaning F.
  17-24  B   The reduction. The motif turned upside down and low, one mallet only; from 21 the run-up climbs F G A,
             G A B, A B C, D while the bass walks down against it, A G F E, and everything stops for a
             beat and a half.
  25-32  C   The high point, bars 25 to 28: the motif lifted a fourth onto G major where D minor was due, then a step
             higher still, to an F5 that leans on a C chord and falls to E. Means: the bass on its lowest note, all
             sixteen steps filled, the first E5 and F5 of the piece, the chord nobody expected. 29 to 32 let go of it
             step by step and C major hands back to D minor.

Stems: `bed` has the held voices, the bass on one and three and the tune, so it is whole alone. `pulse` adds the two
mallets, seeds and a bass that fills between. `danger` adds a rubbed glass above the tune, moving against it, a drum,
and a high mallet that worries the half step E F.
"""

from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import held, line, patterns, pitch, pools, swell
from recipes.music.review import motif, report
from recipes.music.score import Part, Score, publish

CHORDS = """D F A | G B D | D F A C | C E G | F A C | C E G | A C E | G B D |
            D F A | G B D | F A C | C E G | D F A C | E G B D | A C E | A C E |
            F A C D | C E G | A C E G | G B D F | F A C | G B D | F A C E | E G A D |
            G B D | A C E G | A C E | C E G | F A C | E G B D | D F A | C E G"""

TUNE = """
    mp D4:1 A4:2 G4:.5 A4:.5  | mf B4:2.5 mp A4:.5 E4:1    | D4:1 A4:2 G4:.5 A4:.5     | mf C5:2 mp B4:.5 G4:.5 r:1 |
    A4:1.5 G4:.5 F4:1 G4:.5 A4:.5 | p G4:1.5 F4:.5 E4:1 r:1 | mp E4:1 A4:2 G4:.5 A4:.5 | B4:2 r:2            |
    mp D4:1 A4:2 G4:.5 A4:.5  | mf B4:2.5 mp A4:.5 E4:1    | F4:1 C5:2 B4:.5 C5:.5     | mf D5:2 C5:.5 mp G4:.5 r:1 |
    D5:1.5 C5:.5 A4:1 B4:.5 C5:.5 | B4:1.5 A4:.5 G4:1 A4:.5 B4:.5 | A4:1 E4:2 D4:.5 E4:.5 | F4:1 E4:2 r:1           |
    p A4:1 D4:2 E4:.5 D4:.5   | C4:2.5 D4:.5 G4:1         | G4:1 C4:2 D4:.5 C4:.5     | B3:2.5 C4:.5 F4:1         |
    p F4:1 G4:.5 A4:.5 r:2    | mp G4:1 A4:.5 B4:.5 r:2   | A4:1 B4:.5 C5:.5 r:1 B4:.5 C5:.5 | mf D5:2.5 r:1.5       |
    mf G4:1 D5:2 C5:.5 D5:.5   | E5:2.5 D5:.5 A4:1         | A4:1 E5:2 D5:.5 E5:.5   | f F5:2.5 mf E5:.5 B4:.5 r:.5      |
    mp A4:1.5 G4:.5 F4:1 G4:.5 A4:.5 | B4:2.5 A4:.5 E4:.5 r:.5 | p D4:1 A4:3               | G4:1 E4:2 r:1
"""

VOICES = """
    mp A3,D4,F4:4 | B3,D4,G4:4 | A3,C4,F4:4 | G3,C4,D4:2 G3,C4,E4:2 | A3,C4,F4:4 | C4,E4,G4:4 | C4,E4,A4:4 | B3,D4,G4:4 |
    A3,D4,F4:4 | B3,D4,G4:4 | C4,F4,A4:4 | C4,E4,G4:4 | A3,D4,F4:4 | G3,B3,E4:4 | A3,C4,E4:4 | A3,C4,D4:1 A3,C4,E4:3 |
    p A3,C4:4 | G3,C4,E4:4 | G3,C4,E4:4 | D4,G4:4 | A3,C4,F4:4 | mp B3,D4,G4:4 | C4,E4,A4:4 | D4,G4,A4:3 r:1 |
    mf B3,D4,G4:4 | A3,C4,E4,G4:4 | C4,E4,A4:4 | G3,C4,F4:2.5 G3,C4,E4:1.5 | mp A3,C4,F4:4 | G3,D4,G4:4 | A3,D4,F4:4 | p G3,C4,E4:4
"""

BASS = """
    mp D2:2 D2:2 | D2:2 G2:2 | D2:2 A2:2 | E2:2 C2:2 | F2:2 A2:2 | C2:2 G2:2 | A2:2 E2:2 | B1:2 G2:2 |
    D2:2 D2:2 | B1:2 D2:2 | F2:2 C2:2 | E2:2 G2:2 | D2:2 A2:2 | E2:2 E2:2 | A1:2 E2:2 | A2:2 G2:2 |
    p F2:4 | E2:4 | A2:4 | G2:4 | A2:2 F2:2 | mp G2:2 D2:2 | F2:2 C2:2 | E2:2.5 r:1.5 |
    mf G1:2 G2:2 | C2:2 E2:2 | A1:2 A2:2 | C2:2 G2:2 | mp F2:2 C2:2 | E2:2 B1:2 | D2:2 A2:2 | p E2:2 C2:2
"""

DROPS = """
    D4 F4 A4 D5 E5 | D4 G4 B4 D5 E5 | D4 F4 A4 C5 D5 | C4 E4 G4 C5 D5 |
    C4 F4 A4 C5 D5 | C4 E4 G4 C5 D5 | C4 E4 A4 C5 D5 | B3 D4 G4 B4 D5 |
    D4 F4 A4 D5 E5 | D4 G4 B4 D5 E5 | C4 F4 A4 C5 D5 | C4 E4 G4 C5 D5 |
    D4 F4 A4 C5 D5 | B3 E4 G4 B4 D5 | C4 E4 A4 C5 D5 | C4 E4 A4 C5 D5 |
    C4 F4 A4 C5 D5 | C4 E4 G4 C5 D5 | C4 E4 A4 C5 D5 | B3 D4 G4 B4 D5 |
    C4 F4 A4 C5 D5 | D4 G4 B4 D5 E5 | C4 E4 A4 C5 D5 | D4 G4 A4 D5 E5 |
    D4 G4 B4 D5 E5 | C4 E4 A4 C5 G5 | C4 E4 A4 C5 E5 | C4 G4 C5 D5 E5 |
    C4 F4 A4 C5 D5 | B3 E4 G4 B4 D5 | D4 F4 A4 D5 E5 | C4 E4 G4 C5 D5
"""

LOW_MALLET = {
    'a': 'a..2 ..b. .2.. b...',
    'b': 'a..2 ..b. .3.. c.1.',
    'c': 'a..2 ..b. .2.4 ..c.',
    'd': 'a..1 ..c. .1.2 ..b2',
    'e': 'a... ..2. .... 1...',
    'f': 'a... ..c. ..1. 2...',
    'g': 'a.1. b..2 ..b. c.2.',
    'h': 'a..2 .... .... ....',
    'i': 'a.12 b.31 c.24 b.32',
    'j': 'a.12 c.31 b.42 d.21',
}
HIGH_MALLET = {
    'a': '.... 3... .... ..4.',
    'b': '..3. .... .4.. ..3.',
    'c': '..3. .d.. ..4. .3..',
    'd': '.4.. d..3 ..e. .3..',
    'e': '..4. .3.. d... 4..3',
    'f': '.... .... ..3. ....',
    'g': '.4.. .3.e ..3. .4.3',
    'h': '.e.4 .3.. .d.3 .4.3',
}
SEEDS = {
    'a': '.... 0... .... 0.0.',
    'b': '..0. 0... ..0. a.0.',
    'c': '0.00 a.0. 0.00 a.00',
    'd': '.... .... .... a...',
}
FILL_BASS = {
    'a': '...a ..0. .... ....',
    'b': '...a ..0. ...0 ..1.',
    'c': '...0 ..a. ...0 0.1.',
    'd': '..0a ..0. ..00 ..a1',
}
DRUM = {
    'a': 'a... ..0. ..1. ....',
    'b': 'a... ..a. ..1. 1.0.',
    'c': 'a..0 ..a. ..b. 0.1.',
    'd': 'a... .... ..0. ....',
    'e': '0.0. 1.0. a.1. bbbb',
    'f': 'a..a ..b. a.0. b.11',
    'g': 'a.0. b.0. a... ....',
}
WORRY = {
    'a': '..01 0... ..01 0...',
    'b': '.... ..01 0... ....',
    'c': '0.01 0.01 0.01 0.1.',
    'd': '0101 0.01 0101 0.11',
}

GLASS = """
    p F5:3 E5:1   | D5:4        | F5:4         | G5:3 r:1     | F5:2 C5:2    | E5:2 G5:2    | E5:3 D5:1    | D5:2 G5:2      |
    mp A5:3 F5:1  | G5:4        | F5:2 A5:2    | G5:2 E5:2    | F5:3 D5:1    | G5:2 E5:2    | E5:2 A5:2    | A5:3 r:1      |
    p r:2 C5:2    | E5:3 r:1    | r:2 E5:2     | D5:3 r:1     | C5:2 F5:2    | D5:2 G5:2    | mp E5:2 A5:2 | A5:2.5 r:1.5  |
    mf B5:3 D5:1   | G5:2 C6:2   | C6:4         | C6:2.5 G5:1.5| mp F5:2 A5:2 | E5:3 G5:1    | A5:2 F5:2    | p E5:3 r:1
"""

drops = pools(DROPS)
floor = {bar: [p[0], p[0] + 12] for bar, p in pools(
    'D2 | D2 | D2 | C2 | F2 | C2 | A2 | G2 | D2 | B1 | F2 | E2 | D2 | E2 | A1 | A2 |'
    'F2 | E2 | A2 | G2 | A2 | G2 | F2 | E2 | G1 | C2 | A1 | C2 | F2 | E2 | D2 | E2').items()}
half_step = {bar: [pitch('E5'), pitch('F5')] for bar in range(1, 33)}
half_step |= {bar: [pitch('B4'), pitch('C5')] for bar in (4, 8, 12, 14, 18, 20, 22, 25, 30, 32)}
hide = {bar: [pitch('A1'), pitch('D2')] for bar in range(1, 33)}

ARC = ((1, 0.88), (8, 0.95), (9, 0.93), (16, 1.0), (17, 0.82), (21, 0.88), (24.7, 0.95), (25, 1.0), (28.9, 1.0), (29, 0.92), (33, 0.85))

PARTS = [
    Part('voices', 'bed', made.pad(bright=900), swell(held(line(VOICES)), ARC), -29.5, space=-9, lean_ms=-140,
         tone={'highpass': 130}),
    Part('bass', 'bed', made.plucked(ring=2.6, bright=650, point=0.3, damp=0.5), swell(line(BASS), ARC), -30, space=-20,
         tone={'highpass': 38}),
    Part('string', 'bed', made.plucked(ring=4.2, bright=3400, damp=0.9), swell(line(TUNE), ARC), -26, pan=0.08,
         space=-10, lead=True),
    Part('low mallet', 'pulse', made.struck((1, 3.93, 9.4), (1, 0.32, 0.1), ring=1.1, mallet=0.08),
         swell(patterns('a b a c a b d c  a c b d a c b h  e f e f g b g h  i j i j c b f e', LOW_MALLET, drops), ARC), -29.5,
         pan=-0.42, space=-13, figure=True),
    Part('high mallet', 'pulse', made.struck((1, 2.76, 5.4), (1, 0.28, 0.1), ring=0.55, mallet=0.1, mallet_hz=(900, 3800)),
         swell(patterns('a b a c b c b d  c d c e d c e f  . a . b c d g f  h g h g d c b a', HIGH_MALLET, drops), ARC), -32.5,
         pan=0.45, space=-11, tone={'lowpass': 9000}, figure=True),
    Part('seeds', 'pulse', made.seeds(),
         swell(patterns('a a a b a b b b  b b b c b b b d  . a . a a b c .  c c c c b b a a', SEEDS, drops), ARC), -39,
         pan=0.25, space=-14, lean_ms=4, pitched=False),
    Part('filling bass', 'pulse', made.plucked(ring=1.2, bright=900, point=0.24, damp=0.12),
         swell(patterns('a a a b a b a b  b b b c b b c .  . . . a a b c .  d d d d b b a a', FILL_BASS, floor, gate=0.9), ARC),
         -30.5, space=-22, tone={'highpass': 45}, figure=True),
    Part('glass', 'danger', made.glass(), swell(line(GLASS), ARC), -31.5, pan=-0.1, space=-8, lean_ms=-60),
    Part('drum', 'danger', made.skin(slap=1.1),
         swell(patterns('a b a b a b c b  c b c b c b c g  d d d d a b c e  f c f c b b a a', DRUM, hide), ARC), -29,
         space=-15, pitched=False),
    Part('worry', 'danger', made.struck((1, 2.76, 5.4), (1, 0.4, 0.16), ring=0.5, mallet=0.1, mallet_hz=(1200, 4500)),
         swell(patterns('a a a b a a b a  a c a c a c a b  b b b b a c c .  d d d d a a b b', WORRY, half_step, velocity=0.42),
               ARC), -35, pan=-0.3, space=-10, figure=True),
]

MOTIF = (7, -2, 2, 2, -2, -5)
bass, tune, glass = (next(p.notes for p in PARTS if p.name == name) for name in ('bass', 'string', 'glass'))


def top_bar(notes):
    return int(max(notes, key=lambda n: n.pitch).start // 4) + 1


SCORE = Score(
    id='mus.ridge.B',
    clock=Clock(bpm=90, bars=32),
    key='D Dorian',
    stems=('bed', 'pulse', 'danger'),
    chords={bar: [(0, tones)] for bar, tones in enumerate((c.strip() for c in CHORDS.split('|')), 1)},
    parts=PARTS,
    space={'seconds': 2.0, 'dark_hz': 1500},
    loudness=-22,
    seed=9001,
    claims=[
        ('the tune states the motif at 1, 9 and, lifted a fourth onto G, at 25', lambda s: motif(tune, MOTIF) == [1, 9, 25]),
        ('its first six notes come again a step higher at 27', lambda s: motif(tune, (7, -2, 2, 1, -1)) == [27]),
        ('the tune has its only top note in bar 28', lambda s: top_bar(tune) == 28),
        ('no E5 or F5 in the tune before bar 25', lambda s: max(n.pitch for n in tune if n.start < 96) == pitch('D5')),
        ('the glass has its top in bars 26 to 28 only', lambda s: {int(n.start // 4) + 1 for n in glass if n.pitch == pitch('C6')} == {26, 27, 28}),
        ('the lowest note of all is the G1 of bar 25', lambda s: [int(n.start // 4) + 1 for n in bass if n.pitch == min(m.pitch for m in bass)] == [25]),
        ('only the notes of D Dorian', lambda s: all(n.pitch % 12 in {0, 2, 4, 5, 7, 9, 11} for p in s.parts for n in p.notes)),
    ],
    answers={
        'rubs': 'both are half a beat of the tune stepping past a held voice; the plucked note has faded by then',
        'outside': 'the worry figure is the half step itself and falls back each time; in bar 4 the B is the C stepping '
        'down to G by way of its neighbour; in bar 7 the glass is early with the D of bar 8',
        'parallels': 'bar 28 is one line on two sounds: the voices lean and fall with the tune at the high point',
    },
)

LISTEN_FOR = {
    'bed': 'Alone, as while building: does the plucked tune stay welcome on the third round, and does it sound whole?',
    'pulse': 'Over the bed, as in a wave: do the two mallets drip like rain on stone, or do they tick like a machine?',
    'danger': 'Over both: does the glass and the drum press, and is bar 25 (at 64 s) the moment it all leads to?',
}

FLAGS = {'danger': ['FAINT -28.4 LUFS: never played alone, and the whole set is at -22 as asked']}

if __name__ == '__main__':
    import sys

    report(SCORE)
    if len(sys.argv) > 1:
        records = {s: {'source': 'recipes/M1/ridge_b.py', 'licence': 'Apache-2.0', 'listen_for': LISTEN_FOR[s], 'flags': FLAGS.get(s, [])}
                   for s in SCORE.stems}
        publish(SCORE, 'M1', int(sys.argv[1]), records)
