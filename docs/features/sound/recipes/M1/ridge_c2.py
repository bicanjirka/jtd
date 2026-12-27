"""The Storm Ridge, direction C, round 2: one calm stem round a solo cello. Cellos and plucked strings from
MuseScore_General; the pad, the low floor and the glass from code.

THE PLAN
Why anew: the owner asked for more cello and more calm, and hears the level's music in calm moments only. So this is one stem
that is whole alone, with nothing in it that waits for a layer: no horns, no drums.

Identity: one player on a ridge after rain. The cello says the level's motif, D A G A B A E, so slowly that each phrase is
a breath, and then is silent for as long as a breath takes. The lengths are round 1's slow form (2 4 1 1 5 1), at 60 BPM
instead of 90. Under it a second cello answers in the rests, a cello section holds open fifths, and a plucked string marks
every second beat, softly.

Form, 32 bars at 60 BPM (128 s), a chord every two bars, so the harmony moves once in eight seconds:
   1- 8  A   The motif over D and G. The answer climbs a sixth to C and walks down.
   9-16  A'  A higher sigh, D to G, and a rise to E that stays open.
  17-24  B   The solo goes down to its low G; the second cello rises over it and leads. The plucking thins to one a bar.
  25-32  C   The high point: the motif an octave up, its B the only top note (bar 27). It walks down over F and A minor and
             leaves a rest, from which bar 1 follows.

The motif stays D's; only the notes of D Dorian, so signals and the twins' intro still fit.
"""

from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import held, line, pitch
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, Score, asked, publish

HARMONY = """D F A E | G B D A | F A C E | A C E G | D F A C | G B D A | C E G B | A C E G |
             F A C E | C E G D | G B D A | A C E D | D F A E | G B D A | F A C G | A C E B"""

SOLO = """
    mp D3:2 A3:2~ | A3:2 G3:1 A3:1 | mf B3:4~ | B3:1 mp A3:1 E3:2~ | E3:2 r:2 | r:4 | p E3:2 mp C4:2~ | C4:2 B3:1 A3:1 |
    p G3:1 A3:3~ | A3:2 r:2 | mp r:2 D4:2 | B3:3 A3:1 | p G3:4~ | G3:2 r:2 | mp A3:1 C4:1 E4:2~ | E4:2 D4:1 C4:1 |
    p A3:4~ | A3:2 r:2 | r:2 G2:2 | E3:3 D3:1 | D3:4~ | D3:1 r:3 | r:1 E3:1 mp A3:2~ | A3:2 r:2 |
    mf D4:2 A4:2~ | A4:2 G4:1 A4:1 | B4:4~ | B4:1 A4:1 mp E4:2 | F4:2 E4:1 D4:1 | p C4:3 r:1 | r:1 A3:1 C4:1 B3:1 | A3:3 r:1
"""
ANSWER = """
    r:4 | r:4 | r:4 | r:4 | r:4 | p r:1 A3:1 C4:2 | r:4 | r:4 |
    r:4 | r:2 F3:2 | D3:4 | r:4 | r:4 | r:2 E3:2 | r:4 | r:4 |
    r:4 | r:2 A3:1 C4:1 | mp D4:4~ | D4:2 C4:2 | B3:4 | r:1 A3:1 B3:2 | C4:4~ | C4:2 p B3:1 A3:1 |
    r:4 | r:4 | r:2 G3:2~ | G3:3 r:1 | r:4 | r:1 F3:1 A3:2 | p E3:4 | r:4
"""
SECTION = """
    p D2,A2,F3:8 | G2,D3,G3:8 | F2,C3,A3:8 | A2,E3,G3:8 | D2,A2,F3:8 | G2,D3,G3:8 | C2,G2,E3:8 | A2,E3,A3:8 |
    F2,C3,E3:8 | C2,G2,E3:8 | G2,D3,G3:8 | A2,E3,G3:8 | mp D2,A2,F3:8 | G2,D3,B3:8 | F2,C3,A3:8 | p A2,E3,A3:8
"""
PAD = """
    p A3,E4:8 | A3,D4:8 | A3,E4:8 | E4,G4:8 | C4,F4:8 | B3,D4:8 | B3,E4:8 | C4,G4:8 |
    C4,E4:8 | D4,G4:8 | B3,D4:8 | A3,E4:8 | A3,F4:8 | A3,D4:8 | G3,C4:8 | A3,E4:8
"""
FLOOR = "p D2:8 | G1:8 | F1:8 | A1:8 | D2:8 | G1:8 | C2:8 | A1:8 | F1:8 | C2:8 | G1:8 | A1:8 | D2:8 | G1:8 | F1:8 | A1:8"
PLUCKED = """
    p D2:2 A2:2 | D2:2 A2:2 | G2:2 D3:2 | G2:2 D3:2 | F2:2 C3:2 | F2:2 C3:2 | A2:2 E3:2 | A2:4 |
    D2:2 A2:2 | D2:2 A2:2 | G2:2 D3:2 | G2:2 D3:2 | C2:2 G2:2 | C2:2 G2:2 | A2:2 E3:2 | A2:4 |
    F2:4 | F2:4 | C2:4 | C2:4 | G2:4 | G2:4 | A2:4 | r:4 |
    mp D2:2 A2:2 | D2:2 A2:2 | G2:2 D3:2 | G2:2 D3:2 | p F2:2 C3:2 | F2:2 C3:2 | A2:2 E3:2 | A2:4
"""
GLASS = """
    r:4 | r:4 | r:4 | r:4 | r:4 | p r:1 E5:3 | r:4 | r:4 | r:4 | r:3 A5:1 | r:4 | r:4 | r:4 | r:3 G5:1 | r:4 | r:4 |
    r:4 | r:3 C5:1 | r:4 | r:4 | r:4 | r:2 D5:2 | r:4 | r:3 E5:1 | r:4 | r:4 | r:4 | r:4 | r:4 | r:3 A5:1 | r:4 | r:3 E5:1
"""


def two_bars(text):
    """A line whose tokens between two strokes fill two bars, as one bar and its tie into the next."""
    halves = []
    for pair in text.strip().split('|'):
        words = pair.split()
        first = [w.replace(':8', ':4~') for w in words]
        halves += [' '.join(first), ' '.join(w.replace(':8', ':4') for w in words if ':' in w)]
    return line(' | '.join(halves))


BREATH = ((1, 0.55), (2, 0.72), (3, 0.82), (5, 0.6), (5.5, 0.5), (7, 0.55), (8, 0.72), (9, 0.55), (10, 0.62), (10.5, 0.5), (11.5, 0.7),
          (13, 0.6), (14.5, 0.48), (15.5, 0.74), (17, 0.6), (18.5, 0.45), (20, 0.66), (22, 0.5), (23.5, 0.66), (24.5, 0.5),
          (25.5, 0.78), (27.5, 0.9), (29, 0.74), (30.7, 0.55), (31.5, 0.62), (32.75, 0.42), (33, 0.55))
UNDER = ((1, 0.5), (3, 0.62), (5, 0.5), (8, 0.6), (9, 0.5), (15, 0.62), (17, 0.5), (24.5, 0.5), (27, 0.7), (30, 0.56), (33, 0.5))
SECOND = ((1, 0.5), (6, 0.58), (11, 0.55), (18, 0.5), (19.5, 0.74), (22, 0.62), (23.5, 0.72), (25, 0.5), (28, 0.6), (33, 0.5))

PARTS = [
    Part('solo cello', 'bed', Sampled(17, 42, BREATH), line(SOLO), -25, pan=-0.08, space=-9, lean_ms=-60, lead=True, tone={'highpass': 55}),
    Part('second cello', 'bed', Sampled(17, 42, SECOND), line(ANSWER), -30, pan=0.3, space=-7, lean_ms=-60, tone={'highpass': 55}),
    Part('cello section', 'bed', Sampled(41, 49, UNDER), held(two_bars(SECTION)), -29.5, pan=0.1, space=-9, lean_ms=-160,
         tone={'highpass': 45}, doubles=('floor', 'plucked')),
    Part('pad', 'bed', made.pad(bright=620, attack=2.2, release=2.8, cents=5), held(two_bars(PAD)), -34, space=-6, lean_ms=-300,
         tone={'highpass': 150}),
    Part('floor', 'bed', made.pad(bright=230, attack=1.4, release=2.0, cents=3, tilt=1.1), held(two_bars(FLOOR)), -35, space=None, lean_ms=-150,
         tone={'highpass': 32}, doubles=('cello section', 'plucked')),
    Part('plucked', 'bed', Sampled(40, 45), line(PLUCKED), -32.5, pan=0.2, space=-8, lean_ms=-8, tone={'highpass': 45}, figure=True),
    Part('glass', 'bed', made.glass(attack=0.5, release=2.4), line(GLASS), -41, pan=-0.35, space=-3, tone={'highpass': 300}, figure=True),
]

MOTIF = (7, -2, 2, 2, -2, -5)
SLOW = (2, 4, 1, 1, 5, 1)
solo = PARTS[0].notes

SCORE = Score(
    id='mus.ridge.C',
    clock=Clock(bpm=60, bars=32),
    key='D Dorian',
    stems=('bed',),
    chords={bar: [(0, tones)] for bar, tones in enumerate((c.strip() for c in HARMONY.split('|') for _ in (0, 1)), 1)},
    parts=PARTS,
    space={'seconds': 3.4, 'dark_hz': 1400},
    loudness=-24.6,
    seed=9012,
    claims=[
        ('the solo states the motif at 1 and an octave up at 25, both slowly', lambda s: [b for b in motif(solo, MOTIF) if b in motif(solo, MOTIF[:5], SLOW)] == [1, 25]),
        ('B4 is its only top note, in bar 27', lambda s: [n.start for n in solo if n.pitch == max(m.pitch for m in solo)] == [104] and max(n.pitch for n in solo) == pitch('B4')),
        ('its lowest note is G2 in bar 19', lambda s: [n.start for n in solo if n.pitch == min(m.pitch for m in solo)] == [74] and min(n.pitch for n in solo) == pitch('G2')),
        ('no note of the solo is shorter than a second', lambda s: min(n.length for n in solo) >= 1),
        ('only the notes of D Dorian', lambda s: all(n.pitch % 12 in {0, 2, 4, 5, 7, 9, 11} for p in s.parts for n in p.notes)),
    ],
    answers={
        'outside': "the motif's open end: E over G, which waits through the bar and is taken up as the seventh of F",
        'parallels': 'the pad is a colour of the cello section, not a voice: chords in root position move their fifths with the bass',
        'muddy': 'two cellos a fourth apart on the first note, and a held E or D stepping past the same section chord, as the tune passes',
    },
)

LISTEN_FOR = {
    'bed': 'Alone, as between waves: is this calm enough now, is it enough cello, and does the cello pass as a player? Is anything still too busy?',
}

if __name__ == '__main__':
    take = asked('M1')
    report(SCORE)
    if take:
        source = {'source': 'recipes/M1/ridge_c2.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)'}
        publish(SCORE, take, {'bed': source | {'listen_for': LISTEN_FOR['bed']}})
