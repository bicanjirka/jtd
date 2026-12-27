"""The Last Hour's calm music, D minor, 60 BPM, 32 bars (128 s): the sketch `memory` (`hour_sketches.py`), which the owner chose, grown
to the length of the Ridge's. One stem, whole alone, heard near while the player builds and far back in a wave.

THE PLAN
   1-16  A   The sketch, note for note: the Keeper's tune, slower than he brings it, a far cello over pads and rubbed glass.
  17-24  B   The reduction. The cello goes down under the pad, to its low A, and says four notes; the glass leads, a step lower
             with each chord, D C B flat A. The turning figure gives way to single notes.
  25-32  C   Bars 9 to 16 with their tune and chords in the opposite order, as the Keeper will turn his song over at the end. It goes
             home by the way it came, and its last note is held into the rest from which bar 1 follows.
The high point, A4, is touched once on the way there and once on the way back.
"""

from dataclasses import replace

from recipes.M2.sketches import chords
from recipes.M3.keeper_sketches import waves
from recipes.M4.hour_sketches import FEW_NOTES, LOUDNESS, M_FIGURE, M_TUNE, MEMORY, TURN, pair, twice
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import held, line, patterns, pitch, pools
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, Score, asked, publish

BARS = 32
CHORDS = twice("""D F A C E | Bb D F A | G Bb D F A | A C E G D | D F A C E | Bb D F A | G Bb D F A | A C E G D |
                  Bb D F A | F A C E G | G Bb D F | D F A C E | A C E G D | G Bb D F A | Bb D F A | D F A C E""")
LOW = line('p r:4 | r:2 D3:2 | C3:4~ | C3:2 r:2 | r:2 Bb2:2 | D3:4 | A2:4~ | A2:2 r:2', first_bar=17)
BACK = sorted((replace(n, start=96 + 64 - n.end) for n in M_TUNE if n.start >= 32), key=lambda n: n.start)
TUNE = M_TUNE + LOW + BACK
PAD = held(pair("""p F3,A3,C4,E4:8 | F3,A3,D4:8 | F3,Bb3,D4:8 | E3,G3,C4:8 | F3,A3,C4,E4:8 | F3,A3,D4:8 | F3,Bb3,D4:8 | E3,G3,C4:8 |
                   D3,F3,A3:8 | E3,A3,C4:8 | D3,G3,Bb3:8 | F3,A3,C4:8 | E3,G3,C4:8 | F3,Bb3,D4:8 | F3,A3,D4:8 | F3,A3,C4,E4:8"""))
FLOOR = held(pair('p D2:8 | Bb1:8 | G1:8 | A1:8 | D2:8 | Bb1:8 | G1:8 | A1:8 | Bb1:8 | F1:8 | G1:8 | D2:8 | A1:8 | G1:8 | Bb1:8 | D2:8'))
GLASS = held(pair('p A4:8 | A4:8 | Bb4:8 | G4:8 | A4:8 | A4:8 | Bb4:8 | G4:8 | mp D5:8 | C5:8 | Bb4:8 | A4:8 | p G4:8 | Bb4:8 | A4:8 | A4:8'))
FIGURE = M_FIGURE | pools(twice('D4 F4 A4 D5 | C4 F4 A4 C5 | D4 F4 Bb4 D5 | D4 F4 A4 C5 | E4 G4 A4 C5 | D4 F4 Bb4 D5 | D4 F4 A4 D5 | D4 A4 C5 E5'), first_bar=17)
WAYS = {'a': '0... 1... 2... 3...', 'b': '2... 1... .... ....', 'c': '.... .... 3... ....', 'd': '3... 2... 1... 0...'}

sketched = {p.name: p for p in MEMORY}


def grown(name, notes, **changes):
    return replace(sketched[name], notes=notes, **changes)


PARTS = [
    grown('cello', TUNE, voice=Sampled(17, 42, tuple((4 * i + 1 + j * 2, (0.55, 0.85)[j]) for i in range(8) for j in (0, 1)) + ((33, 0.55),))),
    grown('pad', PAD),
    grown('floor', FLOOR),
    grown('rubbed glass', GLASS, doubles=('pad',)),
    grown('turning figure', patterns('a b a b a b a . a b a b a b a . c . c . c . c . b d b d b d b .', WAYS, FIGURE, gate=3, velocity=0.42)),
]

SCORE = Score(
    id='mus.hour', clock=Clock(bpm=60, bars=BARS), key='D minor', stems=('bed',), chords=chords(CHORDS), parts=PARTS,
    space={'seconds': 3.4, 'dark_hz': 1400}, loudness=LOUDNESS, seed=9411,
    claims=[
        FEW_NOTES,
        ('its first half is the sketch, note for note', lambda s: [n for n in TUNE if n.start < 64] == M_TUNE),
        ("the tune's first turn is said in bar 2 alone", lambda s: motif(TUNE, TURN) == [2]),
        ('its lowest note is A2, in bar 23', lambda s: [n.start for n in TUNE if n.pitch == min(m.pitch for m in TUNE)] == [88] and min(n.pitch for n in TUNE) == pitch('A2')),
        ('A4 is its top, once on the way there and once back', lambda s: [n.pitch for n in TUNE].count(pitch('A4')) == 2 and max(n.pitch for n in TUNE) == pitch('A4')),
    ],
    answers={})

if __name__ == '__main__':
    take = asked('M4')
    report(SCORE)
    if take:
        publish(SCORE, take, {'bed': {'category': 'music', 'source': 'recipes/M4/hour.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)',
                                     'listen_for': 'The sketch you chose, grown to two minutes. Is the quiet middle still the same piece, and does the way back lead into the start?'}})
