"""Two dark sketches for the Monolith's fight, after `monolith_sketches.py`, whose pace and growing bass the owner kept and whose Goa colour and singing cello
they did not: the level feels deep and dark, and its boss's psytrance is to be forest or dark psytrance, or dark night full-on.

WHAT BOTH DO, at 150 BPM, where the standstill as its core opens is six beats
  The bass has one sixteenth between two kicks, then two, then three, an octave lower than it lay. Nothing turns to major.
  The cello plays low riffs alone, made of the level's own (`rift_calls.py`): D A B flat A, and E flat that falls to D. It has a whole melody only as the stone
  changes, for four bars each time: the beat goes, the cello speaks, a roll leads back in.

  bars   1-4   it comes          13-16  it breaks: melody       25-28  it opens: melody       43-47  it falls
         5-12  one sixteenth     17-24  two                     29-42  three

THE TWO
  forest  Hardly a chord. Rough, sinking sounds that answer each other from side to side, a throat that sings under it all, stone that groans; the cello's riff is sparse.
          The harmony is D and the notes a half step over it, with A flat as it opens.
  night   Straighter and harder: many low cellos bow the riff in sixteenths, a dark acid line grinds beside them, hats and claps drive.
"""

from dataclasses import dataclass, replace

import numpy as np

from recipes.M5.night_sketches import Echoing, drum, echo, last_of
from recipes.M6.monolith_sketches import BASS, CLAP, FOUR, OFF_HAT, RUN_HAT, Ground, pumped, riffs, tuned
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, line, pitch
from recipes.music.review import motif, report
from recipes.music.sampler import LEAD_IN, Sampled
from recipes.music.score import Once, Part, Score, asked, publish

LOUDNESS = -19.4
WHOLE, BREAKS, BROKEN, OPENS, OPEN = (5, 12), (13, 16), (17, 24), (25, 28), (29, 42)
FALLS, ENDS, BARS = 43, 47, 51


def beat(bar):
    return (bar - 1) * 4


@dataclass(frozen=True)
class Aside(Echoing):
    """An echoing sampled part that steps aside for each kick."""

    deep: float = 0.6
    spans: tuple = (WHOLE, BROKEN, OPEN)

    def play(self, notes, clock):
        sound = super().play(notes, clock)
        beats = np.arange(len(sound)) / clock.beat - LEAD_IN
        gain = np.minimum.reduce([pumped(*span, self.deep)(beats) for span in self.spans])
        soft = np.hanning(int(0.008 * clock.rate))
        return sound * np.convolve(gain, soft / soft.sum(), 'same')[:, None]


def everywhere(voice, deep=0.7, spans=(WHOLE, BROKEN, OPEN)):
    gains = [pumped(*span, deep) for span in spans]
    return made.shaped(voice, lambda beats: np.minimum.reduce([gain(beats) for gain in gains]))


LOW = 'D1 A1'
G = Ground([(12, 'D A Eb Bb F', LOW, 'D3 A3'), (2, 'D F A Bb', LOW, 'D3 F3 A3'), (1, 'F Bb Eb D', 'Bb1 F1', 'F3 Bb3'), (1, 'D A Eb', LOW, 'D3 A3'), (6, 'D A Eb Bb F', LOW, 'D3 F3 A3'), (2, 'Eb Bb G D A', 'Eb1 Bb1', 'Eb3 Bb3'),
            (1, 'D A F', LOW, 'D3 A3 D4'), (1, 'Eb G Bb D', 'Eb1 Bb1', 'Eb3 Bb3'), (1, 'Bb F A D', 'Bb1 F1', 'F3 Bb3'), (1, 'D Eb A', LOW, 'D3 A3'),
            (4, 'D A Eb Ab F Bb', LOW, 'D3 Ab3 D4'), (2, 'Eb Bb G D A', 'Eb1 Bb1', 'Eb3 Bb3'), (2, 'D A Eb Ab F Bb', LOW, 'D3 Ab3 D4'), (2, 'C G Eb Bb D', 'C1 G1', 'C3 G3 Eb4'), (2, 'Eb Bb G D A', 'Eb1 Bb1', 'Eb3 Bb3'), (2, 'D A Eb Ab F Bb', LOW, 'D3 Ab3 D4'),
            (9, 'D A Eb F', LOW, 'D3 A3')])

# The melodies, which only the changes have.
FIRST = line('f D3:2 A3:2 | Bb3:3 A3:1 | F3:2 Eb3:2 | D3:4', BREAKS[0])
SECOND = line('ff A3:2 D4:2 | Eb4:3 D4:1 | Bb3:2 A3:1 F3:1 | Eb3:2 D3:2', OPENS[0])
COMES = line('mf D2:4~ | D2:3 r:1 | D2:1 A2:1 Bb2:2~ | Bb2:1 A2:1 D2:1.5 r:.5')
FALL = line('mf Eb2:4~ | Eb2:2.75 D2:1.25~ | p D2:4~ | D2:4 | r:4', FALLS)
MELODY = ((1, 0.8), (4.7, 0.95), (5, 0.86), (12.9, 0.92), (13, 0.9), (14.4, 1), (17, 0.88), (24.9, 0.95), (25, 0.84), (26.5, 0.92), (28, 0.86), (29, 0.97), (42.9, 1), (43, 0.95), (44.5, 0.8), (47, 0.4), (52, 0.4))


def drums(clap, hats):
    on, kick, high = G.steps, drum('A1', BARS), drum('D3', BARS)
    roll = lambda bar, first=0: [Note(beat(bar) + first + s, 0.25, pitch('A1'), v) for s, v in ((0, 0.46), (0.5, 0.5), (1, 0.54), (1.25, 0.58), (1.5, 0.62)) ]
    kicks = roll(4, 2) + on(5, 11, FOUR, kick, velocity=0.72) + on(12, 12, ['a... a... a... ....'], kick, velocity=0.72) + on(15, 15, ['0... .... 0... ....'], kick, velocity=0.5) + roll(16, 2) + on(17, 24, FOUR, kick, velocity=0.7)
    kicks += on(27, 27, ['0... .... 0... ....'], kick, velocity=0.5) + on(28, 28, ['0... 0... .... ....'], kick, velocity=0.5) + roll(28, 2) + on(*OPEN, FOUR, kick, velocity=0.68)
    return [
        Part('kick', 'fight', made.boom(ring=0.28, drop=2.4, knock=0.5), sorted(kicks, key=lambda n: n.start), -21.5, space=None, tone={'highpass': 36}, pitched=False),
        Part('off hat', 'fight', made.hat(ms=60, low=5200, high=10500), on(9, 12, OFF_HAT, high, velocity=0.36) + on(*BROKEN, OFF_HAT, high, velocity=0.44) + on(*OPEN, OFF_HAT, high, velocity=0.5), hats, pan=0.12, space=-20, pitched=False),
        Part('running hat', 'fight', made.hat(ms=22, low=6800, high=11500), on(21, 24, RUN_HAT, high, velocity=0.36) + on(*OPEN, RUN_HAT, high, velocity=0.46), hats - 5.5, pan=-0.25, space=-20, pitched=False),
        Part('clap', 'fight', made.seeds(low=500, high=3600, ms=85), on(*BROKEN, CLAP, high, velocity=0.55) + on(*OPEN, CLAP, high, velocity=0.7), clap, space=-8, pitched=False),
        Part('dark crash', 'fight', made.hat(ms=1700, low=1500, high=7000), [Note(beat(b), 4, 60, v) for b, v in ((5, 0.6), (17, 0.75), (29, 0.95), (37, 0.6))], -34, space=-7, pitched=False),
        Part('riser', 'fight', made.sweep(120, 2600, hollow=0.9), [Note(beat(b), n, 60, v) for b, n, v in ((3, 8, 0.6), (15, 8, 0.6), (26, 12, 0.85), (FALLS, 6.75, 0.9))], -31.5, space=-8, pitched=False),
        Part('deep hit', 'fight', made.boom(ring=2.6, drop=0.9, knock=0.3), [Note(at, 5, pitch('D2'), v) for at, v in ((3.25, 0.9), (beat(13), 0.9), (beat(25), 1), (beat(29), 0.7), (beat(FALLS) + 6.75, 1))], -27.5, space=-7, tone={'highpass': 28}, pitched=False),
        Part('floor falls in', 'fight', made.zap(top=900, ms=1700, fall_ms=520), [Note(beat(b), 4, pitch('D2'), v) for b, v in ((13, 0.5), (25, 0.9), (FALLS, 0.7))], -32, space=-5, pitched=False),
    ]


def bass(level=-21.5):
    notes = [n for span, key, loud in ((WHOLE, 'whole', 0.78), (BROKEN, 'broken', 0.68), (OPEN, 'open', 0.67)) for n in G.steps(*span, BASS[key], G.low, gate=0.82, velocity=loud)]
    return Part('bass', 'fight', made.acid(95, 3600, q=2.4, ms=78, rise_ms=3, release=0.02, drive=2.0), notes, level, space=None, tone={'highpass': 30}, figure=True)


def throat(level):
    return Part('throat', 'fight', everywhere(made.overtones(rounds=9, low=4, high=12, without=(5, 10, 11, 13, 15)), 0.5), [Note(0, BARS * 4, pitch('D2'), 0.6)], level, space=-8, tone={'highpass': 70}, figure=True)


def until_the_end(part):
    """What lasts through the whole circle is let go with the fall."""
    gone = lambda beats: np.interp(beats, [beat(FALLS) + 6, beat(FALLS) + 18], [1, 0])
    return replace(part, voice=made.shaped(part.voice, gone))


def cello(notes, level):
    return Part('cello', 'fight', Aside(17, 42, MELODY, wet=0.22, deep=0.45), last_of([COMES, FIRST, SECOND, FALL, *notes]), level, pan=0.04, space=-9, lean_ms=-65, tone={'highpass': 50}, lead=True)


def many(notes=()):
    """Many cellos under the melody, an octave down, so that it stands large and stays deep."""
    under = [replace(n, pitch=n.pitch - 12) for n in FIRST + SECOND]
    return Part('low cellos', 'fight', Sampled(41, 49, ((1, 0.9), (13, 0.85), (25, 0.88), (28.9, 0.88), (29, 0.95), (51, 0.9))), last_of([under, notes]), -25.5, pan=-0.12, space=-8, lean_ms=-140, tone={'highpass': 55}, doubles=('cello',))


def darkness(level, bright=480):
    return Part('dark pad', 'fight', everywhere(made.pad(bright=bright, attack=0.8, release=1.6, cents=9, drift=0.7), 0.65), tuned(G.pad(1, 46), ((1, 0.8), (5, 0.7), (13, 1.3), (17, 0.9), (25, 1.15), (29, 1), (43, 1.1), (47, 0.5))), level, space=-6, tone={'highpass': 110}, figure=True)


# ---------------------------------------------------------------- forest
SPARSE = line('mf D2:1.5 A2:.5 r:2 | r:4 | D2:1.5 A2:.5 Bb2:1 A2:1 | r:4 | D2:1.5 A2:.5 r:2 | r:4 | Eb2:1.5 D2:.5 r:2 | D2:3 r:1', WHOLE[0])
CLOSER = line('f D2:1.5 A2:.5 Bb2:1 A2:1 | r:2 Eb2:1 D2:1 | D2:1.5 A2:.5 Bb2:1 A2:1 | D2:3 r:1 | D2:1.5 A2:.5 Bb2:1 A2:1 | r:2 F2:1 Eb2:1 | Eb2:1.5 Bb2:.5 A2:1 F2:1 | Eb2:2 D2:2', BROKEN[0])
SWARM = line("""ff D2:1 D2:.5 A2:.5 Bb2:1 A2:1 | D2:1 D2:.5 Ab2:.5 A2:2 | D2:1 D2:.5 A2:.5 Bb2:1 A2:1 | Eb2:1 D2:3 | Eb2:1 Eb2:.5 Bb2:.5 A2:1 F2:1 | Eb2:2 D2:2 | D2:1 D2:.5 A2:.5 Bb2:1 A2:1 |
                D2:1 D2:.5 Ab2:.5 A2:2 | C2:1 C2:.5 G2:.5 Bb2:1 G2:1 | C2:2 D2:2 | Eb2:1 Eb2:.5 Bb2:.5 A2:1 F2:1 | Eb2:2 D2:2 | D2:1 D2:.5 A2:.5 Bb2:1 A2:1 | Eb2:1 D2:3""", OPEN[0])
BEASTS = {b: [pitch(p) for p in ('D2', 'Eb2', 'Ab2', 'A2', 'D3', 'Eb3')] for b in range(1, BARS + 1)}


def beasts(written, spans, loud):
    return tuned([n for a, b, v in spans for n in echo(G.steps(a, b, written, BEASTS, velocity=loud * v), BARS, later=(0, 0.75, 1.5), loud=(1, 0.5, 0.25))], ((1, 1),))


FOREST = [
    *drums(-28.5, -29.5), bass(), until_the_end(throat(-28)), darkness(-29.5), cello([SPARSE, CLOSER, SWARM], -18.5), many(SWARM),
    Part('beast on the left', 'fight', made.growl(ratio=1.41, index=7, ms=190, bend=-5), beasts(['.... ..0. .... ....', '.... .... ...3 ....', '.... ..2. .... .1..', '.... .... .... ....'], ((9, 12, 0.7), (17, 24, 0.9), (29, 42, 1)), 0.6), -28.5, pan=-0.6, space=-9, tone={'highpass': 90}, pitched=False),
    Part('beast on the right', 'fight', made.growl(ratio=2.76, index=5, ms=130, bend=-7), beasts(['.... .... .... ..4.', '...5 .... .... ....', '.... .... ..4. ....', '.... ...3 .... .0..'], ((17, 24, 0.8), (29, 42, 1)), 0.6), -30, pan=0.6, space=-9, tone={'highpass': 120}, pitched=False),
    Part('swarm', 'fight', made.growl(ratio=0.5, index=9, ms=75, bend=-2), tuned(G.steps(33, 42, ['.0.0 .1.0 .0.3 .2.0', '.0.0 .3.0 .1.0 .0.2'], BEASTS, velocity=0.5), ((33, 0.6), (37, 1), (42, 1.2))), -31, pan=0.25, space=-12, tone={'highpass': 150}, pitched=False),
    Part('stone groans', 'fight', made.growl(ratio=1.41, index=4, bend=-3, wobble=1), [Note(beat(b), n, pitch(p), v) for b, n, p, v in ((3, 7, 'D2', 0.6), (11, 6, 'Eb2', 0.5), (19, 6, 'D2', 0.6), (23, 6, 'Eb2', 0.7), (33, 7, 'Eb2', 0.7), (39, 7, 'Eb2', 0.8))], -27.5, pan=-0.25, space=-6, tone={'highpass': 60, 'lowpass': 1600}, pitched=False),
]

# ---------------------------------------------------------------- night
BOWED = {
    'a': "D2' . D2 D2 A2' . D2 D2 Bb2' . A2 D2 A2' . D2 .", 'b': "D2' . D2 D2 A2' . D2 D2 Eb2' . Eb2 D2 D2' . D2 .", 'c': "D2' . D2 D2 F2' . D2 D2 Ab2' . A2 D2 Bb2' . A2 .",
    'E': "Eb2' . Eb2 Eb2 Bb2' . Eb2 Eb2 A2' . F2 Eb2 F2' . Eb2 .", 'C': "C2' . C2 C2 G2' . C2 C2 Bb2' . G2 C2 G2' . C2 .", '-': "D2' . . . A2' . . . Bb2' . A2 . D2' . . .", '=': "D2' . . . A2' . . . Eb2' . . . D2' . . .",
}
GRIND = {
    'a': "D2 . D2' D3~ D2 . D2 . Eb2' . D2 . A2~ Bb2 A2 .", 'b': ". D2 D2' . F2~ A2 . D2 . C3' . D3~ Eb3 D3 A2 F2", 'c': "D2' D2 A2 D2 Ab2' D2 A2 D2 Bb2' D2 A2 D2 Eb2' D2 F2 D2", 'd': "D3' D2 C3 D2 Bb2' D2 A2 D2 Ab2' D2 A2~ D3 D2' Eb2 F2 A2",
    'E': "Eb2' Eb2 F2 Eb2 Bb2' Eb2 A2 Eb2 D3' Eb2 Bb2 F2 Eb3' D3 Bb2 F2", 'C': "C2' C2 G2 C2 Eb3' C2 D3 C2 C3' C2 G2 Eb2 D3' C3 G2 Eb2",
}
STABS = tuned(echo([Note(hit.start, 0.4, p, hit.velocity) for hit in G.steps(*OPEN, ['.... .... ..0. ....', '...0 .... .... ....'], G.low, velocity=0.6) for p in G.high[int(hit.start // 4) + 1]], BARS,
                   later=(0, 0.75, 1.5), loud=(1, 0.5, 0.25)), ((1, 1),))
NIGHT = [
    *drums(-28, -29), bass(-21.5), until_the_end(throat(-33)), darkness(-31, 620), cello([], -17.5), many(),
    Part('driving cellos', 'fight', Sampled(41, 48, ((1, 0.95), (51, 0.95))), riffs(WHOLE[0], '- - - = - - - =', BOWED, 0.62, 1.6) + riffs(BROKEN[0], 'a b a b a c E E', BOWED, 0.68, 0.9) + riffs(OPEN[0], 'a c a b E E a c C C E E a c', BOWED, 0.74, 0.9), -17, pan=0.2,
         space=-14, lean_ms=-35, tone={'highpass': 60, 'shelves': ((900, 2),)}, figure=True),
    Part('grinding acid', 'fight', made.Acid(((1, 0.1), (17, 0.12), (24.9, 0.5), (29, 0.4), (36, 0.6), (42.9, 0.85), (43, 0.2)), shut=120, wide=1700, q=9.5, decibels=((1, -4), (17, -4), (24, -2), (29, -3), (42, -1.5)), beats=0.75, wet=0.26, drive=2.4),
         riffs(BROKEN[0], '. a . b a b E E', GRIND, 0.6) + riffs(OPEN[0], 'c d c a E E c d C C E E c d', GRIND, 0.62), -23.5, pan=-0.18, space=-13, tone={'highpass': 90, 'lowpass': 4500}, figure=True),
    Part('dark stab', 'fight', made.pulse(shut=260, wide=1500, close_ms=120, release=0.1, cents=11), STABS, -30, pan=0.35, space=-7, tone={'highpass': 150}, figure=True),
    Part('beast', 'fight', made.growl(ratio=1.41, index=7, ms=190, bend=-5), beasts(['.... .... .... ....', '.... .... ...3 ....', '.... .... .... ....', '.... .... .... .1..'], ((17, 24, 0.8), (29, 42, 1)), 0.6), -28, pan=-0.6, space=-8, tone={'highpass': 90}, pitched=False),
]


def of(score, name):
    return [n for p in score.parts if p.name == name for n in p.notes]


def within(notes, span):
    return [n for n in notes if beat(span[0]) <= n.start < beat(span[1]) + 4]


def a_beat(score, span):
    return {sum(int(n.start) == b for n in of(score, 'bass')) for b in range(beat(span[0]), beat(span[1]) + 4)}


CLAIMS = [
    ('the bass has one sixteenth a beat, then two, then three', lambda s: [a_beat(s, span) for span in (WHOLE, BROKEN, OPEN)] == [{1}, {2}, {3}]),
    ('no bass note falls on a kick', lambda s: not {n.start for n in of(s, 'bass')} & {n.start for n in of(s, 'kick')}),
    ('in the phases no cello is over B flat 2', lambda s: all(n.pitch <= pitch('Bb2') for name in ('cello', 'low cellos', 'driving cellos') for span in (WHOLE, BROKEN, OPEN) for n in within(of(s, name), span))),
    ('no kick in the six beats of the standstill, nor after the fall', lambda s: not [n for n in of(s, 'kick') if 0 <= n.start - beat(OPENS[0]) < 6 or n.start >= beat(FALLS)]),
    ("the level's riff, D A B flat, opens the fight and both melodies hold its half step", lambda s: motif(COMES, (7, 1)) == [3] and motif(FIRST, (7, 1)) == [BREAKS[0]]),
]


def sketch(number, parts):
    return Score(id=f'mus.monolith.dark.{number}', clock=Clock(bpm=150, bars=BARS), key='D', stems=('fight',), chords=G.chords, parts=parts, space={'seconds': 2.6, 'dark_hz': 1300}, loudness=LOUDNESS, seed=9870 + number, claims=CLAIMS,
                 answers={'outside': 'riffs that keep to their own notes', 'rubs': 'the half steps over D and A are the darkness that is asked for', 'parallels': 'lines doubled to stand larger', 'muddy': 'low cellos over the throat: the depth that is asked for'},
                 once=Once(beats=ENDS * 4, fade=6))


SCORES = {'forest': sketch(1, FOREST), 'night': sketch(2, NIGHT)}
LISTEN_FOR = {'forest': 'Sparse, rough, hardly a chord. Is this the forest you mean, and is the cello heard enough?', 'night': 'Low cellos drive with a grinding acid line. Dark enough, or still too much of a song?'}

if __name__ == '__main__':
    take = asked('M6')
    for key, score in SCORES.items():
        report(score)
        if take:
            publish(score, take, {'fight': {'category': 'music', 'source': 'recipes/M6/monolith_dark.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)', 'listen_for': LISTEN_FOR[key]}}, mixes=[])
