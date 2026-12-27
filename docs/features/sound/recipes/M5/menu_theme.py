"""The first version of the game's main theme; what ships is `rise_and_acid.py`, which has another melody over this track. As the owner asked for it after round 19: `rise` for its smooth way in, and what `acid` does from 0:55 for its energy.
No threes. It starts small and without a beat, unfolds without a break, has one climax and settles into its own beginning.

THE PLAN, 105 BPM, the pace of `acid`, so that its part keeps its drive; 56 bars, 128 s, as long as a level's music
   1- 8  0:00  The kept tune's first half, as `rise` opens. No beat at first: cello, strings, a low held D. The bass line comes in with bar 3, a soft
               kick with bar 5. The acid answers in the tune's two long notes.
   9-16  0:18  The second half, the beat grown whole.
  17-24  0:37  The acid takes the tune over for its first line, then turns it into a riff that opens bar by bar. The beat never stops, but for
               the last half bar before
  25-40  0:55  what the owner likes of `acid`, bars 25 to 40 note for note: cello and acid say the tune together, then the acid runs under its second half.
  41-48  1:31  The climax: the first line at half its pace, on everything that can sing, while the acid runs through it at twice the pace. Under it a bass that
               moves, B flat, C, D, where the first half only ever stood on D.
  49-56  1:50  The tune's last line again, softer. The beat goes, then the bass; the acid shuts. The cello closes with A, G, E, as it does on the way into a level (`bridge`),
               and that E falls to the D of bar 1.
"""

from dataclasses import replace

from recipes.M5.night_sketches import ANSWERS, NOTES, Chopped, Echoing, Plan, drum, last_of, said
from recipes.M5.riff_sketches import ACID, AT_ONCE, BACK, FOUR, HATS, LOUDNESS, ROLL, bridge, octaves, riffs, says, wind
from recipes.M5.theme_sketches import MOTIF
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, held, pitch, swell
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, Score, asked, publish

SONG = '1 2 3 4 5 6 7 8  9 10 11 12 13 14 15 16'
T = Plan(f'{SONG}  1 2 3 4 1 2 1 16  {SONG}  10 11 2 2 13 14 4 16  13 14 15 16 1 2 4 16')
BARS = T.bars

# The rolling bass where `acid` does not say how it goes: the octave and the fifth come up now and then, or it would tire in a menu.
TURNS = ['.000 .000 .000 .002', '.000 .002 .000 .000', '.000 .000 .000 .020', '.000 .002 .000 .012']


def slow(at):
    """The first line at half its pace: eight bars from bar `at` on."""
    return [replace(n, start=(at - 1) * 4 + n.start * 2, length=n.length * 2) for n in said(1, 4, 1)]


def grown(notes, *points):
    return swell(sorted(notes, key=lambda n: (n.start, n.pitch)), points)


HOME = [Note(208, 6, pitch('A3'), 0.62), Note(214, 2, pitch('G3'), 0.58), Note(216, 8, pitch('E3'), 0.62)]
TUNE = last_of([said(1, 16, 1), said(1, 16, 25), slow(41), said(13, 16, 49), HOME])
CURVE = ((1, 0.92), (3, 0.94), (4, 0.68), (5, 0.9), (7, 0.92), (8, 0.62), (9, 0.84), (13, 0.94), (16, 0.7), (24, 0.8), (25, 1), (28, 0.72), (31, 0.94), (32, 0.7), (37, 1), (40, 0.84), (41, 1), (48, 0.9),
         (49, 0.86), (52, 0.66), (53, 0.62), (54, 0.74), (55.5, 0.74), (56.4, 0.8), (57, 0.86))
KICK = drum('A1', BARS)
PARTS = [
    Part('deep hit', 'bed', made.boom(ring=2.6, drop=0.9, knock=0.3), [Note((b - 1) * 4, 4, T.low[b][0], loud) for b, loud in ((1, 0.6), (9, 0.7), (17, 0.7), (25, 0.9), (33, 0.8), (41, 1), (45, 0.8), (49, 0.7))], -30, space=-6,
         tone={'highpass': 30}, pitched=False),
    Part('cello', 'bed', Echoing(17, 42, CURVE, wet=0.3), TUNE, -22.5, pan=0.05, space=-8, lean_ms=-80, tone={'highpass': 60}, lead=True),
    Part('cello section', 'bed', Sampled(41, 49, ((1, 0.86), (3, 0.84), (4.5, 0.5), (5, 0.4), (25, 0.92), (27, 0.9), (28.5, 0.55), (41, 0.98), (47, 0.95), (49, 0.5))), last_of([said(1, 4, 1), said(1, 4, 25), slow(41)]), -25.5,
         pan=-0.05, space=-7, lean_ms=-140, tone={'highpass': 60}, doubles=('cello',)),
    Part('high strings', 'bed', Sampled(21, 49, ((1, 0.85), (4, 0.58), (5, 0.66), (8, 0.5), (9, 0.6), (13, 0.8), (16, 0.6), (25, 0.7), (33, 0.8), (37, 0.95), (40, 0.86), (41, 0.98), (48, 0.9), (49, 0.5), (57, 0.5))),
         octaves(last_of([said(1, 8, 1), said(9, 16, 9), said(9, 16, 33), slow(41)])), -26, pan=-0.12, space=-6, lean_ms=-130, tone={'highpass': 200}, doubles=('cello',)),
    Part('voices', 'bed', Sampled(17, 52, ((1, 0.4), (37, 0.4), (41, 0.85), (47, 0.9), (49, 0.5), (57, 0.4))), T.pad(39, 50, 0.6), -32, space=-4, lean_ms=-170, tone={'highpass': 160, 'lowpass': 5000}, doubles=('pad',)),
    Part('low strings', 'bed', Sampled(51, 49, ((1, 0.72), (4, 0.6), (5.5, 0.3), (6, 0.3), (50, 0.3), (53, 0.72), (57, 0.72))), [Note(0, 20, pitch('D2'), 0.6), Note(196, 28, pitch('D2'), 0.6)], -31, space=-9, lean_ms=-160,
         tone={'highpass': 34}, figure=True),
    Part('rolling bass', 'bed', made.acid(95, 1500, q=2.2, ms=85, release=0.03, drive=1.2),
         grown([n for a, b, w in ((3, 16, ROLL), (17, 24, TURNS), (25, 40, ROLL), (41, 54, TURNS)) for n in T.steps(a, b, w, T.low, gate=0.8, velocity=0.62)], (3, 0.55), (4.9, 0.7), (5, 0.88), (9, 0.97), (17, 0.92), (24.9, 1.05), (25, 1), (41, 1.06), (49, 0.95), (52, 0.75), (54.9, 0.4)), -24.5, space=-24, tone={'highpass': 38}, figure=True),
    Part('pad', 'bed', made.pad(bright=950, attack=0.5, release=1.6, cents=8, drift=0.6), grown(T.pad(1, BARS), (1, 0.95), (5, 0.75), (9, 0.85), (17, 0.55), (24, 0.8), (33, 1), (41, 1.1), (49, 0.95), (53, 1.15), (56, 1.2), (57, 1.3)), -30.5, space=-6,
         tone={'highpass': 170}),
    Part('kick', 'bed', made.boom(ring=0.26, drop=1.9, knock=0.3),
         grown(T.steps(5, 23, FOUR, KICK, velocity=0.66) + T.steps(24, 24, ['a... 0... .... ....'], KICK, velocity=0.66) + T.steps(25, 39, FOUR, KICK, velocity=0.66) + T.steps(40, 40, ['a... 0... a... 0.00'], KICK, velocity=0.66)
               + T.steps(41, 51, FOUR, KICK, velocity=0.66) + T.steps(52, 52, ['a... .... .... ....'], KICK, velocity=0.66), (5, 0.78), (9, 0.92), (17, 0.92), (24, 1.04), (25, 1), (41, 1.05), (49, 0.9), (52, 0.7)), -26, space=-26, tone={'highpass': 36},
         pitched=False),
    Part('hand', 'bed', made.skin(ring=0.2, slap=0.9), grown(T.steps(9, 23, BACK, drum('D3', BARS), velocity=0.45) + T.steps(25, 50, BACK, drum('D3', BARS), velocity=0.45), (9, 0.7), (13, 0.9), (25, 1), (41, 1.1), (49, 0.8)), -32,
         space=-7, tone={'highpass': 170}, pitched=False),
    Part('hats', 'bed', made.hat(), grown(T.steps(11, 51, HATS, drum('D3', BARS), velocity=0.42), (11, 0.45), (17, 0.8), (25, 1), (41, 1.15), (49, 0.8), (52, 0.4)), -38.5, pan=0.25, space=-14, pitched=False),
    Part('acid', 'bed',
         made.Acid(((1, 0.42), (5, 0.5), (9, 0.3), (16, 0.5), (17, 0.3), (21, 0.42), (24.5, 0.82), (25, 0.45), (33, 0.55), (39, 0.9), (41, 0.6), (47, 0.98), (49, 0.62), (53, 0.3), (57, 0.2)), q=8.6,
                   decibels=((1, -1), (16.8, -1), (17, 3), (20, 3), (24.8, 5), (25, 1), (32.8, 1), (33, 0), (40, 0), (41, 1.5), (48, 1.5), (49, 0), (53, -4), (57, -7))),
         riffs(4, 'reply') + riffs(8, 'fill') + riffs(12, 'A', 0.5) + riffs(16, 'reply') + says(1, 4, 17) + riffs(21, 'tune home tune fill', 0.6) + says(1, 8, 25, loud=0.58) + riffs(33, 'home Bb C A Bb C tune A', 0.6)
         + riffs(41, 'Bb C tune fill Bb C tune fill', 0.64) + riffs(49, 'Bb C home A', 0.52) + riffs(53, 'home . close .', 0.46), -25.5, pan=-0.12, space=-12.5, tone={'highpass': 110}, figure=True),
    Part('chopped cello', 'bed', Chopped(17, 42, ((1, 0.5), (17, 0.5), (21, 0.7), (24, 1), (25, 0.5), (57, 0.5))), [Note((b - 1) * 4, 4, p, 0.66) for b in range(17, 25) for p in T.high[b][:2]], -28.5, pan=0.2, space=-8,
         tone={'highpass': 90}, figure=True),
    wind((7, 2, 0.4), (15, 2, 0.5), (22, 3, 0.8), (38, 3, 0.9), (51, 2, 0.4), (55, 2, 0.55)),
]


def bars_of(score, name, first, last):
    notes = next(p.notes for p in score.parts if p.name == name)
    return [(round(n.start, 3), round(n.length, 3), n.pitch) for n in notes if (first - 1) * 4 <= n.start < last * 4]


LIKED = Score('', None, '', (), {}, ACID, {}, 0, 0, [], {})
CLAIMS = [
    NOTES, AT_ONCE,
    ('no beat in the first four bars and the last four', lambda s: not any(bars_of(s, part, *span) for part in ('kick', 'hand', 'hats') for span in ((1, 4), (53, BARS)))),
    ('bars 25 to 40 are those of the sketch `acid`, cello, acid and bass note for note', lambda s: all(bars_of(s, p, 25, 40) == bars_of(LIKED, p, 25, 40) for p in ('cello', 'acid', 'rolling bass'))),
    ('nothing falls in threes', lambda s: all(abs(n.start * 4 - round(n.start * 4)) < 1e-6 for p in s.parts for n in p.notes)),
    ('the bass line runs from bar 3 to bar 54 without a gap', lambda s: {int(n.start // 4) + 1 for p in s.parts if p.name == 'rolling bass' for n in p.notes} == set(range(3, 55))),
    ('the climax says the first line at half its pace', lambda s: [p for _, _, p in bars_of(s, 'cello', 41, 48)] == [p for _, _, p in bars_of(s, 'cello', 1, 4)]),
]
SCORE = Score(id='mus.menu.theme', clock=Clock(bpm=105, bars=BARS), key='D', stems=('bed',), chords=T.chords, parts=PARTS, space={'seconds': 2.8, 'dark_hz': 2400}, loudness=LOUDNESS, seed=9705, claims=CLAIMS,
              answers=ANSWERS | {'outside': 'the acid line keeps to its own riff over the pad, as such a machine does, and slides through what lies between'})
OUT = replace(bridge(5, 105), id='mus.menu.theme.out')

if __name__ == '__main__':
    take = asked('M5')
    for score, question in ((SCORE, 'Does it unfold in one line from the quiet start to the climax, and does the end lead back into the start?'), (OUT, 'Out of the theme into a level: is it one piece of music?')):
        report(score)
        if take:
            publish(score, take, {'bed': {'category': 'music', 'source': 'recipes/M5/menu_theme.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)', 'listen_for': question}})
