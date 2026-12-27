"""The main theme's track with a new way in and a new melody, to the owner's own plan, after four melodies in the old places (`melody_sketches.py`) said nothing to them.

THE PLAN, theirs, at 105 BPM
   1- 3  0:00  A cello alone and deep, the theme's second voice. The bow lies lightly on the string at first, and within two seconds with its whole weight:
               quiet by how it is played, in tone as in loudness, not by a fade.
   4- 7  0:07  With the first squelch and the bass line the cello goes high and says the main melody: four bars, whole, over by
   8     0:16  the second squelch. A second cello has gone on with the deep voice under it.
   9-16  0:18  The melody goes on over the moving bass, both cellos.
  17-56        The track's form as it was: the acid says the melody, 0:37; cello and acid together, 0:55; the climax at half the pace, 1:31; settling, back into the deep voice.

WHAT STAYS note for note: bass line, kick, hand, hats, every acid riff, and the harmony of the second half and the climax. What moves with the melody: the pads
of the bars that have it. They hardly changed chord there; now they go home at the end of each four bars, as a tune one is to remember needs.

THE THREE MELODIES, each home on D by its fourth bar
  ladder  Three quick steps down and a long high note; again, and again, and the long note is one step higher each time: A, B flat, C, D. Then it falls home.
  answer  A question of five notes round A, an answer from the top; the question a step higher, the answer home.
  octave  The cello leaps a whole octave and sings its way down; again a step on.
"""

from dataclasses import dataclass, replace

from recipes.M2.sketches import chords
from recipes.M5.menu_theme import BARS, HOME, SCORE, T
from recipes.M5.night_sketches import NOTES, Echoing, last_of
from recipes.M5.riff_sketches import octaves
from recipes.music.notation import Note, held, line, pitch, swell
from recipes.music.review import report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, asked, publish

OLD = {p.name: p for p in SCORE.parts}
HOOK, SPOKEN = (4, 17, 25, 29), ((17, 20), (25, 32))


@dataclass(frozen=True)
class Melody:
    """At the pitch it sounds. `hook` is the main melody, `again` its second time in a row, `slow` the climax's at twice the tempo it has there."""

    hook: str
    again: str
    goes_on: str
    slow: str
    deep: str
    pads: str
    chords: str


INTO = 'mf D2:4 | A2:3 G2:1 | F2:2 E2:2'
INTO_PADS, INTO_CHORDS = 'F3,A3,D4:4 | F3,A3,C4:4 | F3,Bb3,D4:2 G3,C4,E4:2', 'D F A | F A C G | Bb D F; 2 C E G'
OVER_TO = 'mp D2:2 F2:1 E2:1'
UNDER = 'mf D2:3 C2:1 | F2:3 D2:1 | G2:3 E2:1 | A2:4 | F2:3 G2:1 | G2:4 | F2:2 D2:2 | A2:2 G2:1 E2:1'
UNDER_THE_CLIMAX = 'f F2:4 | G2:4 | D2:4 | G2:4 | F2:4 | G2:4 | A2:4 | A2:4'
BACK_TO_THE_START = 'mp F2:3 G2:1 | G2:4 | F2:2 D2:2 | A2:2 G2:1 E2:1 | D2:4~ | D2:4~ | D2:4 | A2:2 G2:1 E2:1'

MELODIES = {
    'ladder': Melody(
        hook='f F4:.5 E4:.5 D4:1 A4:2 | F4:.5 E4:.5 D4:1 Bb4:2 | F4:.5 E4:.5 D4:1 C5:2 | D5:1 C5:.5 A4:.5 D4:2',
        again='f F4:.5 E4:.5 D4:1 A4:2 | F4:.5 E4:.5 D4:1 Bb4:2 | F4:.5 E4:.5 D4:1 C5:2 | D5:1 C5:.5 A4:.5 E4:2',
        goes_on="""f F4:.5 E4:.5 D4:1 A4:2 | F4:.5 E4:.5 D4:1 Bb4:2 | G4:.5 F4:.5 E4:1 C5:2 | C5:.5 D5:.5 E5:3 |
                   F5:1.5 E5:.5 D5:2 | mf E5:1.5 D5:.5 C5:2 | D5:1 C5:.5 A4:.5 D4:2 | mp E4:3 r:1""",
        slow='f F4:.5 E4:.5 D4:1 A4:2 | F4:.5 E4:.5 D4:1 B4:2 | F4:.5 E4:.5 D4:1 C5:2 | D5:1 C5:.5 A4:.5 D4:2',
        deep='mp D2:3 E2:1 | F2:3 G2:1 | A2:3 G2:1 | F2:1 E2:1 D2:2', pads='F3,A3,D4:4 | F3,Bb3,D4:4 | F3,A3,C4:4 | F3,A3,D4:4', chords='D F A | Bb D F | F A C | D F A C'),
    'answer': Melody(
        hook='f A4:1.5 F4:.5 G4:.5 A4:1.5 | D5:1.5 C5:.5 A4:2 | Bb4:1.5 G4:.5 A4:.5 Bb4:1.5 | A4:1 F4:.5 E4:.5 D4:2',
        again='f A4:1.5 F4:.5 G4:.5 A4:1.5 | D5:1.5 C5:.5 A4:2 | Bb4:1.5 G4:.5 A4:.5 Bb4:1.5 | A4:1 F4:.5 G4:.5 A4:2',
        goes_on="""f D5:1.5 C5:.5 A4:2 | Bb4:1.5 A4:.5 F4:2 | G4:1.5 E4:.5 F4:.5 G4:1.5 | C5:1 A4:2 r:1 |
                   D5:1.5 Bb4:.5 C5:.5 D5:1.5 | F5:.5 E5:1 D5:.5 C5:2 | mf A4:1 F4:.5 E4:.5 D4:2 | mp E4:3 r:1""",
        slow='f A4:1.5 F4:.5 G4:.5 A4:1.5 | D5:1.5 B4:.5 A4:2 | Bb4:1.5 F4:.5 A4:.5 C5:1.5 | A4:1 F4:.5 E4:.5 D4:2',
        deep='mp D2:3 E2:1 | F2:4 | G2:3 G2:1 | A2:2 D2:2', pads='F3,A3,D4:4 | A3,C4,F4:4 | G3,Bb3,D4:4 | G3,A3,E4:2 F3,A3,D4:2', chords='D F A | F A C D | G Bb D | A E G; 2 D F A'),
    'octave': Melody(
        hook='f D4:1 D5:1.5 C5:.5 A4:1 | Bb4:1.5 A4:.5 F4:2 | C4:1 C5:1.5 A4:.5 G4:1 | A4:1 F4:.5 E4:.5 D4:2',
        again='f D4:1 D5:1.5 C5:.5 A4:1 | Bb4:1.5 A4:.5 F4:2 | C4:1 C5:1.5 A4:.5 G4:1 | A4:1 G4:.5 F4:.5 E4:2',
        goes_on="""f F4:1 A4:1.5 G4:.5 F4:1 | D4:1 Bb4:1.5 A4:.5 F4:1 | E4:1 C5:1.5 A4:.5 G4:1 | A4:3 r:1 |
                   D4:1 D5:1.5 C5:.5 Bb4:1 | E4:1 E5:1.5 D5:.5 C5:1 | mf A4:1 F4:.5 E4:.5 D4:2 | mp E4:3 r:1""",
        slow='f D4:1 D5:1.5 C5:.5 A4:1 | B4:1.5 A4:.5 G4:2 | F4:1 C5:1.5 A4:.5 G4:1 | A4:1 F4:.5 E4:.5 D4:2',
        deep='mp D2:3 F2:1 | F2:3 D2:1 | E2:2 C2:2 | A2:2 D2:2', pads='F3,A3,D4:4 | F3,Bb3,D4:4 | G3,C4,E4:4 | G3,A3,E4:2 F3,A3,D4:2', chords='D F A C | Bb D F | C E G A | A E G; 2 D F A'),
}


def at(bar, text, stretched=1):
    return [replace(n, start=(bar - 1) * 4 + n.start * stretched, length=n.length * stretched) for n in line(text)]


def between(notes, *spans):
    return [n for n in notes if any((a - 1) * 4 <= n.start < b * 4 for a, b in spans)]


def but(notes, *spans):
    return [n for n in notes if not between([n], *spans)]


def struck(notes, loud, steps='x.xx.xx.x.xx.xx.'):
    """The melody on the acid line, an octave down, as `riff_sketches.says` has it: each note again and again in sixteenths, the last sliding into the next."""
    beaten = []
    for n in notes:
        count = round(n.length * 4)
        for i in range(count):
            place = round(n.start * 4) + i
            if i in (0, count - 1) or steps[place % 16] == 'x':
                beaten.append(Note(n.start + i / 4, 0.25 if i == count - 1 else 0.16, n.pitch - 12, loud + (0.25 if i == 0 or place % 16 in (6, 12) else 0)))
    return beaten


# How much weight lies on the bow. The soundfont's cello answers with its colour as well as with its loudness.
DEEP = ((1, 0.2), (1.2, 0.34), (1.6, 0.76), (1.85, 0.95), (2, 0.9), (2.5, 1), (3.8, 0.9), (4, 0.58), (7.8, 0.58), (8.2, 0.82), (8.9, 0.86), (9, 0.72), (16.9, 0.72), (25, 0.72), (41, 0.92), (48.9, 0.95), (49, 0.7), (52.9, 0.5), (53, 0.6), (56, 0.42), (57, 0.2))
HIGH = ((1, 0.8), (4, 0.92), (5, 0.95), (6.5, 1), (7.5, 0.88), (8, 0.7), (9, 0.86), (12, 0.92), (13, 1), (14.9, 0.86), (16, 0.66), (24, 0.8), (25, 0.94), (27.5, 1), (28.6, 0.84), (29, 0.95), (31.5, 1), (33, 0.92), (37, 1), (40, 0.8), (41, 1), (48, 0.92), (49, 0.76),
        (52, 0.62), (53, 0.62), (54, 0.74), (55.5, 0.7), (56.4, 0.6), (57, 0.5))


def pads(m):
    """The track's own chords, but for the bars that lead in and those that have the melody: there the melody's."""
    new = [n for start, text in ((1, INTO_PADS), *((bar, m.pads) for bar in HOOK)) for n in at(start, text)]
    old = [Note((b - 1) * 4, 4, p, 0.5) for b in range(1, BARS + 1) for p in T.high[b][:3]]
    return held(last_of([[replace(n, velocity=0.5) for n in new], but(old, (1, 7), *SPOKEN)]))


def parts(m):
    first, second, third, slow = at(4, m.hook), at(25, m.hook), at(29, m.again), at(41, m.slow, 2)
    goes_on = at(9, m.goes_on) + at(33, m.goes_on)
    settles = [replace(n, start=n.start + 144, pitch=n.pitch - 12) for n in between(at(9, m.goes_on), (13, 16))]
    deep = last_of([at(bar, text) for bar, text in ((1, INTO), (4, m.deep), (8, OVER_TO), (9, UNDER), (25, m.deep), (29, m.deep), (33, UNDER), (41, UNDER_THE_CLIMAX), (49, BACK_TO_THE_START))])
    cut_up = [replace(n, velocity=0.66) for start in {n.start for n in at(17, m.pads)} for n in sorted((n for n in at(17, m.pads) if n.start == start), key=lambda n: n.pitch)[:2]]
    now = {
        'cello': {'voice': Echoing(17, 42, HIGH, wet=0.3), 'notes': last_of([first, goes_on, second, third, slow, settles, HOME]), 'level': -21.5},
        'cello section': {'voice': Sampled(41, 49, ((1, 0.5), (25, 0.9), (32.9, 0.8), (41, 0.98), (47, 0.95), (49, 0.5))), 'notes': last_of([second, third, slow])},
        'high strings': {'voice': Sampled(21, 49, ((1, 0.4), (4, 0.4), (7.9, 0.5), (9, 0.6), (13, 0.8), (16, 0.6), (25, 0.7), (33, 0.8), (37, 0.95), (40, 0.86), (41, 0.98), (48, 0.9), (49, 0.5), (57, 0.4))),
                         'notes': last_of([first, goes_on, second, third, octaves(slow)]), 'level': -27},
        'pad': {'notes': swell(pads(m), ((1, 0.45), (2, 0.75), (4, 0.95), (5, 0.75), (9, 0.85), (17, 0.55), (24, 0.8), (33, 1), (41, 1.1), (49, 0.95), (53, 1.1), (56, 0.9), (57, 0.45)))},
        'deep hit': {'notes': [Note(12, 4, pitch('D2'), 0.6), *but(OLD['deep hit'].notes, (1, 1))]},
        'low strings': {'voice': Sampled(51, 49, ((1, 0.05), (50, 0.3), (53, 0.72), (56, 0.4), (57, 0.05))), 'notes': [replace(n, length=n.length - 1) for n in OLD['low strings'].notes if n.start]},
        'acid': {'notes': last_of([but(OLD['acid'].notes, *SPOKEN), struck(at(17, m.hook), 0.6), struck(second + third, 0.58)])},
        'chopped cello': {'notes': last_of([cut_up, but(OLD['chopped cello'].notes, (17, 20))])},
    }
    low = Part('deep cello', 'bed', Echoing(17, 42, DEEP, wet=0.14), deep, -22.5, pan=-0.1, space=-8, lean_ms=-60, tone={'highpass': 45}, lead=True)
    return [replace(p, **now.get(p.name, {})) for p in SCORE.parts] + [low]


def harmony(m):
    under = dict(SCORE.chords)
    for start, text in ((1, INTO_CHORDS), *((bar, m.chords) for bar in HOOK)):
        under |= {start + i: chord for i, chord in enumerate(chords(text).values())}
    return under


def of(score, name):
    return next(p.notes for p in score.parts if p.name == name)


def track_is_kept(score):
    whole = all(of(score, name) == OLD[name].notes for name in ('rolling bass', 'kick', 'hand', 'hats', 'wind', 'voices'))
    return whole and but(of(score, 'acid'), *SPOKEN) == but(OLD['acid'].notes, *SPOKEN)


def melody_in_its_place(score):
    """High cello silent before bar 4, home on D before bar 8, silent there."""
    notes = of(score, 'cello')
    first = [n for n in notes if n.start < 32]
    return first[0].start == 12 and first[-1].pitch == pitch('D4') and first[-1].end == 28


CLAIMS = [
    NOTES,
    ('bass line, drums and acid riffs are the shipped ones, note for note', track_is_kept),
    ('a deep cello begins alone; the melody comes at bar 4, 0:07, and is home before the second squelch at bar 8, 0:16', melody_in_its_place),
    ('the deep voice goes on under the melody', lambda s: {int(n.start // 4) + 1 for n in of(s, 'deep cello')} >= set(range(1, 17))),
    ('no beat in the first four bars', lambda s: not between(of(s, 'kick') + of(s, 'hand') + of(s, 'hats'), (1, 4))),
]
SCORES = {key: replace(SCORE, id=f'mus.menu.entrance.{i}', parts=parts(m), chords=harmony(m), claims=CLAIMS) for i, (key, m) in enumerate(MELODIES.items(), 1)}

if __name__ == '__main__':
    import os

    take, only = asked('M5'), os.environ.get('ONLY', '').split()
    for key, score in SCORES.items():
        if only and key not in only:
            continue
        report(score)
        if take:
            publish(score, take, {'bed': {'category': 'music', 'source': 'recipes/M5/entrance_sketches.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)',
                                          'listen_for': 'Does the deep start draw in, and is the melody from 0:07 to 0:16 the one of the game?',
                                          'standing': {'SEAM HOLE': 'it begins with a light bow, softer than anything else in it'}}})
