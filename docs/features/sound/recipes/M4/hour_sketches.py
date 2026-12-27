"""Four sketches for the calm music of The Last Hour, D minor, 16 bars each: what is heard while the player builds. Each is one stem,
whole alone, as the Ridge's `bed` is, and as loud.

WHAT THEY SHARE
The key and the first turn of the Keeper's tune (`recipes/M3/keeper_sketches.py`, `sand`): A D F, and down again by D and C to B flat.
So his fight is meant to come back to what was heard all level long. None has a clock's tick, a bell or a burst of sand, which are
his own sounds, nor a beat at full strength, which is his stand.

THE FOUR, one direction each
  memory  His own song before he comes: far cello, pads, rubbed glass and a few notes of the turning figure. No beat. 60 BPM.
  alone   Bowed strings only. A solo cello climbs from its low A to F4, where the tune's first turn is said whole, and a second one
          answers in its rests. 60 BPM.
  grains  A harp's falling figure that loses one note with each bar, eight notes, then seven, down to one: the glass runs out, and is
          turned, twice. As it thins the cello comes in. 60 BPM.
  drift   Slow and electronic, with a soft beat at half time, a warm bass that comes late and an echoing plucked figure; the cello
          says little. It leans to F major, the brightest of the four. 80 BPM, his tempo.
"""

from recipes.M2.sketches import chords
from recipes.M3.keeper_sketches import waves
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, held, line, patterns, pitch, pools
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, Score, asked, publish

BARS = 16
LOUDNESS = -24.6
"""The Ridge's bed has the same: only the direction is to be compared."""
TURN = (5, 3, -3, -2, -2)
"""A D F D C B flat, in semitones."""


def twice(text):
    """A chord every two bars."""
    return ' | '.join(bar.strip() for bar in text.split('|') for _ in (0, 1))


def pair(text):
    """Tokens of two bars between two strokes, as one bar tied into the next."""
    out = []
    for bar in text.split('|'):
        out += [bar.strip().replace(':8', ':4~'), bar.strip().replace(':8', ':4')]
    return line(' | '.join(out))


# memory ---------------------------------------------------------------------------------------------------------------

M_CHORDS = twice('D F A C E | Bb D F A | G Bb D F A | A C E G D | D F A C E | Bb D F A | G Bb D F A | A C E G D')
M_TUNE = line("""p r:4 | mp A3:2 D4:2 | F4:4~ | F4:1 D4:2 C4:1 | Bb3:4~ | Bb3:2 r:2 | p r:2 G3:2 | A3:3 r:1 |
                 mp D4:4~ | D4:2 E4:2 | mf F4:3 A4:1 | mp G4:2 F4:2 | D4:4~ | D4:2 Bb3:2 | p A3:2 G3:2 | E3:3 r:1""")
M_PAD = held(pair('p F3,A3,C4,E4:8 | F3,A3,D4:8 | F3,Bb3,D4:8 | E3,G3,C4:8 | F3,A3,C4,E4:8 | F3,A3,D4:8 | F3,Bb3,D4:8 | E3,G3,C4:8'))
M_LOW = held(pair('p D2:8 | Bb1:8 | G1:8 | A1:8 | D2:8 | Bb1:8 | G1:8 | A1:8'))
M_FIGURE = pools(twice('D4 A4 C5 E5 | D4 F4 A4 D5 | D4 F4 Bb4 D5 | E4 G4 A4 C5 | D4 A4 C5 E5 | D4 F4 A4 D5 | D4 F4 Bb4 D5 | E4 G4 A4 C5'))

MEMORY = [
    Part('cello', 'bed', Sampled(17, 42, waves(0.55, 0.85, 4)), M_TUNE, -25, pan=0.08, space=-5, lean_ms=-80, tone={'highpass': 60}, lead=True),
    Part('pad', 'bed', made.pad(bright=760, attack=2.0, release=2.4, cents=5), M_PAD, -28, space=-7, lean_ms=-250, tone={'highpass': 130}),
    Part('floor', 'bed', made.pad(bright=230, attack=1.4, release=2.0, cents=3, tilt=1.1), M_LOW, -33, space=None, lean_ms=-150, tone={'highpass': 34}),
    Part('rubbed glass', 'bed', made.glass(attack=1.4, release=2.0), held(pair('p A4:8 | A4:8 | Bb4:8 | G4:8 | A4:8 | A4:8 | Bb4:8 | G4:8')), -35, pan=-0.3,
         space=-5, lean_ms=-200),
    Part('turning figure', 'bed', made.plucked(ring=2.4, bright=1300, damp=1.0), patterns('a b a b a b a . a b a b a b a .', {
        'a': '0... 1... 2... 3...', 'b': '2... 1... .... ....'}, M_FIGURE, gate=3, velocity=0.42), -31.5, pan=-0.22, space=-5, figure=True),
]

# alone ----------------------------------------------------------------------------------------------------------------

A_CHORDS = twice('D F A E | Bb D F A | F A C G | C E G D | G Bb D A | D F A E | Bb D F C | A C E G')
A_SOLO = line("""mp A2:1 D3:3~ | D3:1 F3:3 | D3:4~ | D3:1 r:3 | r:1 C3:1 F3:2~ | F3:1 A3:2 G3:1 | G3:4~ | G3:2 r:2 |
                 r:1 G3:1 Bb3:2~ | Bb3:1 D4:2 Bb3:1 | A3:4~ | A3:2 r:1 A3:1 | mf D4:1 F4:3~ | F4:1 D4:1 C4:1 Bb3:1 | mp A3:4~ | A3:1 r:3""")
A_ANSWER = line("""r:4 | r:4 | r:4 | p r:1 Bb3:1 A3:1 F3:1 | A3:4~ | A3:2 r:2 | r:4 | r:2 E3:1 G3:1 |
                   D3:4~ | D3:2 r:2 | r:4 | r:2 F3:2 | Bb3:4~ | Bb3:1 r:3 | r:4 | r:1 C4:1 A3:1 G3:1""")
A_SECTION = held(pair('p D2,A2,F3:8 | Bb1,F2,D3:8 | F2,C3,A3:8 | C2,G2,E3:8 | G2,D3,Bb3:8 | D2,A2,F3:8 | Bb1,F2,D3:8 | A1,E3,C4:8'))
A_HIGH = held(pair('p A3,E4:8 | F3,D4:8 | A3,C4:8 | G3,D4:8 | Bb3,D4:8 | A3,E4:8 | F3,C4:8 | G3,E4:8'))

ALONE = [
    Part('solo cello', 'bed', Sampled(17, 42, waves(0.6, 0.9, 4)), A_SOLO, -24.5, pan=-0.08, space=-9, lean_ms=-60, tone={'highpass': 50}, lead=True),
    Part('second cello', 'bed', Sampled(17, 42, waves(0.5, 0.66, 4)), A_ANSWER, -29.5, pan=0.3, space=-7, lean_ms=-60, tone={'highpass': 55}),
    Part('low strings', 'bed', Sampled(41, 49, waves(0.48, 0.64, 4)), A_SECTION, -29.5, pan=0.1, space=-9, lean_ms=-160, tone={'highpass': 38}),
    Part('violas', 'bed', Sampled(31, 49, waves(0.4, 0.56, 4)), A_HIGH, -32.5, pan=-0.25, space=-7, lean_ms=-160, tone={'highpass': 150}),
]

# grains ---------------------------------------------------------------------------------------------------------------

G_CHORDS = ' | '.join(['D F A E | C E G D | Bb D F A | A C E G | G Bb D F | F A C E | Bb D F A | A C E G'] * 2)
G_FALL = ' | '.join(["""A5 F5 D5 A4 F4 D4 A3 F3 | G5 E5 D5 C5 G4 E4 D4 C4 | F5 D5 A4 F4 D4 A3 F3 D3 | E5 C5 G4 E4 C4 A3 G3 E3 |
                       D5 Bb4 F4 D4 Bb3 G3 F3 D3 | C5 A4 E4 C4 A3 F3 E3 C3 | D5 A4 F4 D4 Bb3 F3 D3 Bb2 | E5 C5 G4 E4 C4 A3 E3 A2"""] * 2)
G_CELLO = line("""p r:4 | r:4 | r:4 | r:4 | mp r:2 D4:2 | C4:4 | Bb3:2 F3:2 | A3:3 r:1 |
                  r:4 | r:4 | r:1 A3:1 D4:2 | E4:4 | mf F4:2 D4:2 | C4:4 | mp D4:4 | A3:3 r:1""")
G_PAD = held(line(' | '.join(['p F3,A3:4 | G3,C4:4 | A3,D4:4 | C4,E4:4 | G3,Bb3:4 | A3,E4:4 | F3,D4:4 | G3,C4:4'] * 2)))
G_BASS = line(' | '.join(['p D2:4 | C2:4 | Bb1:4 | A1:4 | G1:4 | F1:4 | Bb1:4 | A1:4'] * 2))


def falling(text, start_velocity=0.56):
    """Bar by bar one grain fewer, from eight to one, and again; each a little softer than the one before it."""
    notes = []
    for bar, row in enumerate(text.split('|')):
        grains = row.split()[: 8 - bar % 8]
        notes += [Note(bar * 4 + i / 2, 1.5, pitch(p), start_velocity - 0.025 * i) for i, p in enumerate(grains)]
    return notes


GRAINS = [
    Part('harp', 'bed', Sampled(0, 46), falling(G_FALL), -26, pan=-0.2, space=-7, lean_ms=-6, figure=True),
    Part('its glass', 'bed', made.glass(attack=0.4, release=2.2), [Note(n.start, 2, n.pitch + 12, 0.4) for n in falling(G_FALL) if n.start % 4 == 0 and n.start // 4 % 2 == 0],
         -39, pan=0.3, space=-3, tone={'highpass': 300}, figure=True, doubles=('harp',)),
    Part('cello', 'bed', Sampled(17, 42, waves(0.6, 0.88, 8)), G_CELLO, -25, pan=0.1, space=-7, lean_ms=-70, tone={'highpass': 55}, lead=True),
    Part('pad', 'bed', made.pad(bright=620, attack=1.6, release=2.2, cents=5), G_PAD, -31, space=-6, lean_ms=-250, tone={'highpass': 140}),
    Part('low strings', 'bed', Sampled(51, 49, waves(0.42, 0.58, 4)), G_BASS, -31, space=-12, lean_ms=-170, tone={'highpass': 34}),
]

# drift ----------------------------------------------------------------------------------------------------------------

D_CHORDS = twice('D F A C E | Bb D F A C | F A C G E | C E G D | D F A C E | Bb D F A C | F A C G E | C E G D')
D_LOW = pools(twice('D2 A2 D3 | Bb1 F2 Bb2 | F1 C2 F2 | C2 G2 C3 | D2 A2 D3 | Bb1 F2 Bb2 | F1 C2 F2 | C2 G2 C3'))
D_PICK = pools(twice('A4 C5 E5 | F4 A4 D5 | G4 A4 C5 | G4 C5 D5 | A4 C5 E5 | F4 A4 D5 | G4 A4 C5 | G4 C5 D5'))
D_PAD = held(pair('p F3,A3,C4,E4:8 | F3,A3,D4:8 | F3,A3,C4,G4:8 | E3,G3,D4:8 | F3,A3,C4,E4:8 | F3,A3,D4:8 | F3,A3,C4,G4:8 | E3,G3,C4:8'))
D_CELLO = line("""p r:4 | r:4 | r:4 | r:2 F3:2 | mp A3:4~ | A3:2 C4:2 | G3:4~ | G3:2 r:2 |
                  r:4 | r:2 A3:2 | mp D4:2 F4:2~ | F4:1 D4:2 C4:1 | A3:4~ | A3:2 G3:2 | p E3:4~ | E3:3 r:1""")
D_DRUM = {bar: [pitch('A1'), pitch('D2')] for bar in range(1, BARS + 1)}
ECHOES = ((0, 1.0), (0.75, 0.5), (1.5, 0.27))


def echoed(notes):
    return sorted((Note((n.start + later) % (BARS * 4), n.length, n.pitch, n.velocity * loud) for n in notes for later, loud in ECHOES), key=lambda n: (n.start, n.pitch))


DRIFT = [
    Part('cello', 'bed', Sampled(17, 42, waves(0.55, 0.82, 4)), D_CELLO, -26, pan=0.1, space=-5, lean_ms=-80, tone={'highpass': 60}, lead=True),
    Part('pad', 'bed', made.pad(bright=850, attack=1.4, release=1.8, cents=6), D_PAD, -27.5, space=-8, lean_ms=-200, tone={'highpass': 130}),
    Part('warm bass', 'bed', made.pulse(shut=150, wide=380, close_ms=320, release=0.2, cents=3), patterns('a b ' * 8, {
        'a': 'a... ..0. .... ....', 'b': '.... ..0. a... 1...'}, D_LOW, gate=3.2, velocity=0.5), -27, space=None, tone={'highpass': 34}, figure=True),
    Part('soft kick', 'bed', made.boom(ring=0.45, knock=0.2), patterns('a ' * 16, {'a': 'a... .... .... ..0.'}, D_DRUM, velocity=0.5), -30, space=-20,
         tone={'highpass': 38}, pitched=False),
    Part('soft hand', 'bed', made.skin(ring=0.3, slap=0.7), patterns('a ' * 16, {'a': '.... .... 1... ....'}, D_DRUM, velocity=0.42), -35, pan=0.08, space=-7,
         tone={'highpass': 120}, pitched=False),
    Part('echoing figure', 'bed', made.plucked(ring=1.7, bright=1500, damp=0.6), echoed(patterns('a b ' * 8, {'a': '0... ..1. ..2. ....', 'b': '.... 2... ..1. ....'}, D_PICK,
         gate=2, velocity=0.46)), -30, pan=-0.28, space=-7, figure=True),
]


def sketch(number, bpm, harmony, parts, claims, answers):
    return Score(id=f'mus.hour.sketch.{number}', clock=Clock(bpm=bpm, bars=BARS), key='D minor', stems=('bed',), chords=chords(harmony), parts=parts,
                 space={'seconds': 3.4, 'dark_hz': 1400}, loudness=LOUDNESS, seed=9400 + number, claims=claims, answers=answers)


FEW_NOTES = ('only the notes of D minor', lambda s: all(n.pitch % 12 in {0, 2, 4, 5, 7, 9, 10} for p in s.parts for n in p.notes))
SCORES = {
    'memory': sketch(1, 60, M_CHORDS, MEMORY, [FEW_NOTES, ("the tune's first turn is said in bar 2", lambda s: motif(M_TUNE, TURN) == [2])], {}),
    'alone': sketch(2, 60, A_CHORDS, ALONE, [FEW_NOTES, ("the tune's first turn is said at its top, from bar 12", lambda s: motif(A_SOLO, TURN) == [12])], {
        'parallels': 'the violas are the upper half of the low strings\' chord, not a voice of their own',
        'muddy': 'one beat, as the solo climbs through the chord from its lowest note'}),
    'grains': sketch(3, 60, G_CHORDS, GRAINS, [FEW_NOTES, ('the harp plays 8, 7 and so on to 1 note a bar, twice',
        lambda s: [sum(int(n.start // 4) == bar for n in GRAINS[0].notes) for bar in range(BARS)] == [*range(8, 0, -1)] * 2)], {}),
    'drift': sketch(4, 80, D_CHORDS, DRIFT, [FEW_NOTES, ("the tune's first turn is in the cello from bar 10, and falls on to A", lambda s: motif(D_CELLO, TURN[:4]) == [10])], {}),
}
LISTEN_FOR = {
    'memory': 'His own song before he comes, without a beat. Is it calm enough to build by, and is it too much his?',
    'alone': 'Cellos and low strings only. Is it enough for the place, or does it need the glass and the pads?',
    'grains': 'A falling figure that loses a note with each bar, then begins anew. Does it say sand running out, or does it wear off?',
    'drift': 'Slow and electronic, with a soft beat. Is a beat welcome while you build?',
}

STANDING = {'drift': {'SEAM CHANGE': 'the beat and the bass begin anew after a bar that ends without them, as in every second bar'}}

if __name__ == '__main__':
    take = asked('M4')
    for key, score in SCORES.items():
        report(score)
        if take:
            publish(score, take, {'bed': {'category': 'music', 'source': 'recipes/M4/hour_sketches.py',
                                         'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)', 'listen_for': LISTEN_FOR[key], 'standing': STANDING.get(key)}}, mixes=[])
