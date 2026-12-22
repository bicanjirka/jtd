"""The Storm Ridge, direction C: a hybrid score. Strings, horns and drums from MuseScore_General, a synthesizer's pulse,
its low floor and the drums' knock from code.

THE PLAN
Identity: the mountain itself. Horns say the motif at half its speed, one note to a breath, over strings that hardly
move; weight comes from low notes that wait, not from loudness. A sawtooth pulse is the storm's motor.

The motif is the one of direction B, seven notes, D A G A B A E. Here it comes slow first, over four bars:
   D4:2 A4:4 G4:1 A4:1 | B4:5 A4:1 E4:2      and at its own speed, D4:1 A4:2 G4:.5 A4:.5 | B4:2.5 A4:.5 E4:1,
in the cellos at 11 and in horns and violins at 25. Its run-up, two steps to a held note, is the horns' call.

Form, 32 bars:
   1- 8  A   The slow motif over a D that stays; said again with C on top, which leans on G and falls to B.
   9-16  A'  The cellos take over and sing the motif at speed, an octave under; the horns only hold. It ends on A minor
             through a leaning F.
  17-24  B   The reduction. Strings alone, thin; the horns call four times, each a step higher: G, A, B, C. From 21 the
             bass will not leave A: everything waits for D.
  25-32  C   The high point, bars 25 to 28: home at last. The motif at full speed in horns and violins an octave apart,
             the basses down to D1, their lowest note, drums on all their strokes; the line climbs on F to D5 over C.
             Means: the pedal released, the range opened both ways, the first tutti, the motif at its true speed.
             29 to 32 walk down and leave the strings on C over D, a step from the start.

It differs from B's plan on purpose: B surprises with a chord and climbs, C withholds and comes home.

Stems: `bed` has strings, horns, the low floor and plucked basses on one and three. `pulse` adds the synthesizer in
sixteenths, short cellos and a soft drum. `danger` adds violins above the horns, low brass, big dry drums (no rolls:
a roll would be taken for thunder) and violins that repeat the half step E F.
"""

from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import held, line, patterns, pitch, pools, swell
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, Score, publish

CHORDS = """D F A | D E A | G B D | A C E | D F A | D F A C | F A C | G B D |
            F A C | C E G | D F A | G B D | F A C | E G B D | A C E | A C E |
            F A C E | C E G | D F A C | A C E | F A C | E G B | F A C | A C E |
            D F A | G B D | F A C | C E G | D F A | A C E | D F A | C E G"""

HORNS = """
    mp D4:2 A4:2~ | A4:2 G4:1 A4:1 | mf B4:4~ | B4:1 mp A4:1 E4:1.5 r:.5 | mp D4:2 A4:2~ | A4:2 G4:1 A4:1 | mf C5:4~ | C5:1 mp B4:1 G4:1 r:1 |
    p r:4 | r:2 G4:2 | A4:4 | G4:3 r:1 | A4:4 | B4:4 | A4:3 r:1 | r:4 |
    p r:2 E4:1 F4:1 | G4:3 r:1 | r:2 F4:1 G4:1 | mp A4:3 r:1 | r:2 G4:1 A4:1 | B4:3 r:1 | mf r:2 A4:1 B4:1 | C5:3 r:1 |
    f D4:1 A4:2 G4:.5 A4:.5 | B4:2.5 A4:.5 E4:1 | F4:1 C5:2 B4:.5 C5:.5 | D5:2.5 C5:.5 G4:.5 r:.5 |
    mf A4:1.5 G4:.5 F4:2 | mp E4:3 r:1 | p D4:3 r:1 | r:4
"""

CELLOS = """
    p D3:4 | D3:2 E3:2 | G3:4 | A3:4 | D3:4 | F3:4 | A3:4 | G3:2 D3:2 |
    mp A3:2 C4:1 D4:1 | mf E4:2.5 mp D4:.5 C4:.5 r:.5 | mf D3:1 A3:2 G3:.5 A3:.5 | B3:2.5 A3:.5 E3:1 | F3:1 C4:2 B3:.5 C4:.5 | D4:2.5 C4:.5 G3:.5 r:.5 | A3:1 E4:2 D4:.5 E4:.5 | F4:2.5 E4:.5 mp B3:1 |
    p F3:4 | G3:4 | F3:4 | C3:4 | F3:4 | mp G3:4 | A3:4 | A3:3 r:1 |
    mf F3:2 A3:2 | D3:4 | F3:4 | G3:4 | mp D3:4 | E3:4 | p D3:4 | G3:4
"""

UPPER = """
    p A3,F4:4 | A3,E4:4 | D4,G4:4 | C4,E4:4 | A3,F4:4 | A3,C4:4 | C4,F4:4 | D4,G4:4 |
    C4,F4:4 | C4,G4:4 | D4,F4:4 | D4,G4:4 | C4,F4:4 | E4,G4:4 | C4,E4:4 | A3:4 |
    pp A3,C4:4 | C4,E4:4 | A3,D4:4 | C4,E4:4 | p C4,F4:4 | B3,E4:4 | mp C4,F4:4 | C4,E4:4 |
    mf A3,D4,F4:4 | B3,D4,G4:4 | C4,F4,A4:4 | C4,E4,G4:4 | mp A3,D4,F4:4 | p A3,C4:4 | F3,A3,D4:4 | E3,G3,C4:4
"""

BASSES = """
    p D2:4~ | D2:4 | B1:4 | C2:4 | D2:4~ | D2:4 | F2:4 | G1:4 |
    mp F2:4 | E2:4 | D2:4 | B1:4 | F1:4 | E2:4 | A1:4 | A1:4 |
    p F2:4 | C2:4 | D2:4 | A1:4 | A1:4~ | A1:4~ | A1:4~ | A1:3 r:1 |
    mf D1:4 | G1:4 | F1:4 | C2:4 | mp D2:4 | A1:4 | p D2:4 | D2:4
"""

HEART = """
    mf D2:1 r:1 D3:1 r:1 | D2:1 r:1 A2:1 r:1 | B1:1 r:1 B2:1 r:1 | C2:1 r:1 C3:1 r:1 |
       D2:1 r:1 D3:1 r:1 | D2:1 r:1 D3:1 r:1 | F2:1 r:1 C3:1 r:1 | G1:1 r:1 G2:1 r:1 |
       F2:1 r:1 C3:1 r:1 | E2:1 r:1 E3:1 r:1 | D2:1 r:1 D3:1 r:1 | B1:1 r:1 B2:1 r:1 |
       F2:1 r:1 C3:1 r:1 | E2:1 r:1 E3:1 r:1 | A1:1 r:1 A2:1 r:1 | A1:1 r:1 A2:1 r:1 |
    mp F2:1 r:3 | C2:1 r:3 | D2:1 r:3 | A1:1 r:3 | A1:1 r:1 A1:1 r:1 | A1:1 r:1 A1:1 r:1 | mp A1:1 r:1 A1:1 A1:1 | mf A1:1 A1:1 A1:1 r:1 |
    f  D2:1 r:1 D3:1 r:1 | G1:1 r:1 G2:1 r:1 | F2:1 r:1 C3:1 r:1 | C2:1 r:1 C3:1 r:1 |
    mp D2:1 r:1 D3:1 r:1 | A1:1 r:1 A2:1 r:1 | D2:1 r:3 | D2:1 r:3
"""

VIOLINS = """
    p F5:4 | D5:4 | D5:2 G5:2 | A5:2 E5:2 | F5:4 | mp D5:2 A5:2~ | A5:3 F5:1 | D5:3 r:1 |
    mp A5:3 F5:1 | E5:4 | F5:2 A5:2 | G5:2 B5:2 | F5:2 A5:2 | G5:2 E5:2 | A5:4~ | A5:3 r:1 |
    pp r:2 C5:2 | E5:4 | r:2 D5:2 | C5:4 | p C5:2 F5:2 | mp G5:2 E5:2 | mf A5:2 F5:2 | A5:3 r:1 |
    f D5:1 A5:2 G5:.5 A5:.5 | B5:2.5 A5:.5 E5:1 | F5:1 C6:2 B5:.5 C6:.5 | D6:2.5 C6:.5 G5:1 |
    mf F5:2 A5:2 | mp C6:2 A5:2 | p D5:4 | E5:4
"""

LOW_BRASS = """
    r:4 | r:4 | p B2,G3:3 r:1 | r:4 | r:4 | r:4 | mp F2,C3:3 r:1 | G2,D3:3 r:1 |
    mp F2,C3:1 r:3 | E3,G3:1 r:3 | D2,D3:1 r:1.5 D2,D3:1.5 | B2,G3:1 r:3 | F2,C3:1 r:3 | E2,B2:1 r:3 | A2,E3:1 r:1.5 A2,E3:1.5 | A2,A3:3 r:1 |
    r:4 | r:4 | r:4 | r:4 | p A2,F3:3 r:1 | A2,G3:3 r:1 | mp A2,F3:3 r:1 | mf A2,E3:3 r:1 |
    f D2,D3,A3:3 r:1 | G2,G3,B3:3 r:1 | F2,C3,A3:3 r:1 | C3,G3,C4:3 r:1 | mf D2,D3:2 r:2 | mp A2,E3:2 r:2 | r:4 | r:4
"""

MOTOR_NOTES = """
    D2 A2 D3 E3 | D2 A2 D3 E3 | B1 G2 B2 D3 | C2 G2 A2 E3 | D2 A2 D3 E3 | D2 A2 C3 D3 | F2 C3 F3 G3 | G1 D2 G2 A2 |
    F2 C3 F3 G3 | E2 G2 C3 D3 | D2 A2 D3 F3 | B1 G2 B2 D3 | F1 C2 F2 G2 | E2 B2 D3 G3 | A1 E2 A2 B2 | A1 E2 A2 C3 |
    F2 C3 F3 G3 | C2 G2 C3 D3 | D2 A2 D3 F3 | A1 E2 A2 B2 | A1 F2 A2 C3 | A1 E2 G2 B2 | A1 F2 A2 C3 | A1 E2 A2 C3 |
    D2 A2 D3 F3 | G1 D2 G2 B2 | F2 C3 F3 A3 | C2 G2 C3 E3 | D2 A2 D3 F3 | A1 E2 A2 C3 | D2 A2 D3 E3 | D2 G2 C3 E3
"""
MOTOR = {
    'a': 'a.0a .0a. 0a.1 .a00',
    'b': 'a.0a .0b. 0a.1 .c10',
    'c': 'a00a 00b0 0a01 0c10',
    'd': 'a... 0... 0... 0...',
    'e': 'a.0. 0.0. a.0. 0.1.',
    'f': 'a00c 00d0 0c0a 0d01',
}
BOWED_NOTES = """
    D3 F3 A3 | D3 E3 A3 | D3 G3 B3 | C3 E3 A3 | D3 F3 A3 | D3 F3 C4 | C3 F3 A3 | D3 G3 B3 |
    C3 F3 A3 | C3 E3 G3 | D3 F3 A3 | D3 G3 B3 | C3 F3 A3 | D3 G3 B3 | C3 E3 A3 | C3 E3 A3 |
    C3 F3 A3 | C3 E3 G3 | D3 F3 A3 | C3 E3 A3 | C3 F3 A3 | E3 G3 B3 | C3 F3 A3 | C3 E3 A3 |
    D3 F3 A3 | D3 G3 B3 | C3 F3 A3 | C3 E3 G3 | D3 F3 A3 | C3 E3 A3 | D3 F3 A3 | C3 E3 G3
"""
BOWED = {
    'a': 'a.0. b.0. 0.b. c.b.',
    'b': 'a.0. 1.a. 0.b. 0.0.',
    'c': 'a.00 b.0. a.0b .0c.',
    'd': 'a... .... a... ....',
    'e': 'a.00 b.00 c.00 b.11',
}
SOFT_DRUM = {
    'a': 'a... ..0. ..0. ....',
    'b': 'a... ..0. a... 0.0.',
    'c': 'a..0 ..a. ..0. a.0.',
    'd': 'a... .... .... ....',
}
BIG_DRUM = {
    'a': 'a... ..b. ..1. ....',
    'b': 'a... ..b. ..1. b.11',
    'c': 'a..1 ..b. a.1. b.1.',
    'd': 'a... .... .... ....',
    'e': 'a.1. b.1. a.1. bbbb',
    'f': 'a..b ..a. .1b. a.bb',
    'g': 'a..b ..a. b.b. abbb',
}
WORRY = {
    'a': '0.0. 1.0. 0.0. 1.0.',
    'b': '0000 1.0. 0000 1.0.',
    'c': '.... 0.1. 0... ....',
    'd': '0010 0010 0010 0110',
}

half_step = {bar: [pitch('E5'), pitch('F5')] for bar in range(1, 33)}
half_step |= {bar: [pitch('B4'), pitch('C5')] for bar in (3, 4, 8, 10, 12, 14, 18, 22, 26, 28, 32)}
hide = {bar: [pitch('D3'), pitch('A3')] for bar in range(1, 33)}
stroke = {bar: [pitch('A1'), pitch('E2')] for bar in range(1, 33)}

ARC = ((1, 0.92), (8, 1.0), (9, 0.98), (16, 1.04), (17, 0.92), (21, 0.96), (24.9, 1.1), (25, 1.08), (28.9, 1.06), (29, 0.95), (33, 0.9))
BREATH = ((1, 0.55), (3, 0.72), (4.8, 0.55), (5, 0.55), (7, 0.76), (8.8, 0.58), (10, 0.74), (12, 0.66), (14.5, 0.8),
          (16.9, 0.6), (17, 0.54), (20, 0.58), (24.8, 0.74), (25, 0.79), (28.5, 0.8), (30, 0.68), (32, 0.55), (33, 0.55))
CALL = ((1, 0.5), (3, 0.74), (4.9, 0.55), (5, 0.52), (7, 0.8), (8.8, 0.55), (10, 0.5), (14, 0.62), (16, 0.5), (17.5, 0.58),
        (20, 0.66), (22, 0.72), (24.2, 0.76), (25, 0.82), (28.3, 0.86), (29, 0.76), (31, 0.55), (33, 0.5))

PARTS = [
    Part('basses', 'bed', Sampled(51, 49, BREATH), held(line(BASSES)), -30, space=-16, lean_ms=-180, tone={'highpass': 32}),
    Part('cellos', 'bed', Sampled(41, 48, BREATH), line(CELLOS), -28, pan=0.22, space=-11, lean_ms=-55),
    Part('upper strings', 'bed', Sampled(31, 49, BREATH), held(line(UPPER)), -29.5, pan=-0.25, space=-9, lean_ms=-140),
    Part('horns', 'bed', Sampled(17, 60, CALL), line(HORNS), -26, pan=-0.12, space=-7, lean_ms=-45, lead=True,
         tone={'highpass': 90}),
    Part('floor', 'bed', made.pad(bright=240, attack=0.9, release=1.5, cents=4, tilt=1.1), swell(held(line(BASSES)), ARC),
         -33, space=-20, lean_ms=-120, tone={'highpass': 32}, doubles=('basses',)),
    Part('heart', 'bed', Sampled(50, 45), swell(line(HEART), ARC), -28.5, space=-13, lean_ms=-8, tone={'highpass': 38}, figure=True),
    Part('motor', 'pulse', made.pulse(shut=320, wide=5200, close_ms=150),
         swell(patterns('a a b a a b a b  b c b c b c c b  d d e e e a a c  f c f c b a a e', MOTOR, pools(MOTOR_NOTES), gate=0.8), ARC),
         -29.5, space=-17, tone={'highpass': 45, 'shelves': ((450, 6),)}, figure=True),
    Part('short cellos', 'pulse', Sampled(41, 48, ((1, 0.8), (33, 0.8))),
         swell(patterns('b a b a b a a c  a c a c a c c b  d d d b b a c e  e c e c a b b b', BOWED, pools(BOWED_NOTES), gate=0.6,
                        velocity=0.55), ARC), -31, pan=0.3, space=-12, lean_ms=-35, figure=True),
    Part('soft drum', 'pulse', Sampled(0, 116), swell(patterns('a a a b a a a b  a c a c a c b c  d d d a a b b c  c c c c b a a a',
                                                              SOFT_DRUM, hide, velocity=0.42), ARC), -31, space=-13, tone={'highpass': 85}, pitched=False),
    Part('violins', 'danger', Sampled(21, 48, CALL), line(VIOLINS), -29.5, pan=-0.3, space=-8, lean_ms=-55, doubles=('horns',)),
    Part('low brass', 'danger', Sampled(17, 57, CALL), line(LOW_BRASS), -31, pan=0.2, space=-10, lean_ms=-40, tone={'highpass': 60},
         doubles=('basses', 'floor')),
    Part('worry', 'danger', Sampled(26, 48, ((1, 0.75), (33, 0.75))),
         swell(patterns('a a a a a b a b  b a b a b b b a  c c c c a a b b  d d d d a a a a', WORRY, half_step, gate=0.6,
                        velocity=0.5), ARC), -34, pan=0.35, space=-10, lean_ms=-35, figure=True),
    Part('big drum', 'danger', Sampled(0, 117), swell(patterns('a a a b a b a c  a c a c a c b e  d d d d a b c e  f f f g b a a a',
                                                              BIG_DRUM, stroke, velocity=0.6), ARC), -30, space=-14, pitched=False),
    Part('knock', 'danger', made.boom(knock=1.0), swell(line(
        'mf A1:4 | r:4 | A1:4 | r:4 | A1:4 | r:4 | A1:4 | r:4 | A1:4 | r:4 | A1:4 | r:4 | A1:4 | r:4 | A1:4 | r:4 |'
        'r:4 | r:4 | r:4 | r:4 | A1:4 | r:4 | A1:4 | A1:2 A1:2 | f A1:2.5 A1:1.5 | A1:2.5 A1:1.5 | A1:2.5 A1:1.5 | A1:2.5 A1:1.5 |'
        'mf A1:4 | A1:4 | r:4 | r:4'), ARC), -31, space=-15, tone={'highpass': 40}, pitched=False),
]

MOTIF = (7, -2, 2, 2, -2, -5)
SLOW = (2, 4, 1, 1, 5, 1)
FAST = (1, 2, 0.5, 0.5, 2.5, 0.5)
by_name = {p.name: p for p in PARTS}
horns, cellos, violins, basses = (by_name[n].notes for n in ('horns', 'cellos', 'violins', 'basses'))


def bars_of(notes, wanted):
    return {int(n.start // 4) + 1 for n in notes if n.pitch == wanted}


def states(notes, lengths):
    return [bar for bar in motif(notes, MOTIF) if bar in motif(notes, MOTIF[:5], lengths)]


SCORE = Score(
    id='mus.ridge.C',
    clock=Clock(bpm=90, bars=32),
    key='D Dorian',
    stems=('bed', 'pulse', 'danger'),
    chords={bar: [(0, tones)] for bar, tones in enumerate((c.strip() for c in CHORDS.split('|')), 1)},
    parts=PARTS,
    space={'seconds': 2.6, 'dark_hz': 1300},
    loudness=-22,
    seed=9002,
    claims=[
        ('the horns state the motif slowly at 1 and at its own speed at 25', lambda s: states(horns, SLOW) == [1] and states(horns, FAST) == [25]),
        ('the cellos state it at its own speed at 11', lambda s: states(cellos, FAST) == [11]),
        ('the violins double the horns an octave up at 25', lambda s: states(violins, FAST) == [25]),
        ('the calls rise G A B C at 18, 20, 22, 24', lambda s: [max(n.pitch for n in horns if n.start // 4 + 1 == b) for b in (18, 20, 22, 24)]
         == [pitch(p) for p in ('G4', 'A4', 'B4', 'C5')]),
        ('the horns have their only D5 in bar 28, the violins their only D6', lambda s: bars_of(horns, pitch('D5')) == bars_of(violins, pitch('D6')) == {28}),
        ('the basses touch D1 only in bar 25', lambda s: bars_of(basses, pitch('D1')) == {25} and min(n.pitch for n in basses) == pitch('D1')),
        ('the bass holds A from 21 to 24', lambda s: {n.pitch for n in basses if 80 <= n.start < 96} | {n.pitch for n in basses if n.start == 76} == {pitch('A1')}),
        ('only the notes of D Dorian', lambda s: all(n.pitch % 12 in {0, 2, 4, 5, 7, 9, 11} for p in s.parts for n in p.notes)),
    ],
    answers={
        'rubs': 'half a beat of the cellos passing under a held C',
        'outside': 'in bar 16 the B is the open end of the motif, answered by the F of the next bar; in 22 and 32 the low '
        'note is a pedal, A waiting for D and D already home; the worry figure is the half step itself and falls back',
    },
)

LISTEN_FOR = {
    'bed': 'Alone, as while building: do the horns and strings pass as players or as an old keyboard, and is it calm enough?',
    'pulse': 'Over the bed, as in a wave: does the synthesizer drive the strings on, or do the two live in different worlds?',
    'danger': 'Over both: do the drums stay drums and never sound like thunder, and does bar 25 (at 64 s) arrive?',
}

FLAGS = {
    'pulse': ['FAINT -28.9 LUFS: never played alone, and the whole set is at -22 as asked'],
    'danger': ['FAINT -28.4 LUFS: never played alone, and the whole set is at -22 as asked'],
}

if __name__ == '__main__':
    import sys

    report(SCORE)
    if len(sys.argv) > 1:
        source = {'source': 'recipes/M1/ridge_c.py', 'licence': 'Apache-2.0; its sampled instruments MIT (MuseScore_General)'}
        publish(SCORE, 'M1', int(sys.argv[1]), {s: source | {'listen_for': LISTEN_FOR[s], 'flags': FLAGS.get(s, [])} for s in SCORE.stems})
