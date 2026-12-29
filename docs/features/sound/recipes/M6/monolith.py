"""The Monolith's fight as it was up to round 26: its tunes, its bars and its stems still hold, its sound is that of `monolith_lift.py` now.

It is grown from the sketch `night` (`monolith_dark.py`), which the owner chose, with quieter cellos.

It is written as one long piece and cut into the stems the game plays, so all of it stands at one gain: what comes once is cut as it
stands. A phase lasts for as long as the fight stays in it, so its sixteen bars are written twice, and the second time is the loop:
under its beginning its own end still rings.

  stem    bars       heard
  intro   1-4        it comes
  whole   5-36       until it breaks: one sixteenth of bass between two kicks
  breaks  37-40      as it breaks: the beat goes, the cello has its melody
  broken  41-72      two
  opens   73-76      as it opens: no kick for six beats; the game stands still for all four bars
  open    77-108     three
  end     109-113    it falls

The low end, as the owner wants the bass to be felt. A bass note is three swings of its lowest tone, 37 Hz, which few speakers play, so it is doubled an octave
up, round and dark. The kick falls slowly enough to reach its own tone, 55 Hz, and rings there. The cellos and the acid line leave free what lies under them.
"""

from dataclasses import replace

import numpy as np

from recipes.M5.night_sketches import drum, echo
from recipes.M6 import monolith_dark as dark
from recipes.M6.monolith_dark import BOWED, GRIND, LOW, Aside, everywhere
from recipes.M6.monolith_sketches import BASS, CLAP, FOUR, OFF_HAT, RUN_HAT, Ground, riffs, tuned
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, pitch
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, Score, asked, enter, pcm, render

PASS = 16
WHOLE, BREAKS, BROKEN, OPENS, OPEN = (5, 36), (37, 40), (41, 72), (73, 76), (77, 108)
FALLS, ENDS, BARS = 109, 113, 117
PHASES = (WHOLE, BROKEN, OPEN)
STEMS = {'intro': (1, 4), 'whole': WHOLE, 'breaks': BREAKS, 'broken': BROKEN, 'opens': OPENS, 'open': OPEN, 'end': (FALLS, ENDS)}
LOUDNESS = -19.1
JOIN = 0.04
"""Seconds over which a loop's end goes over into what stood before its beginning."""


def beat(bar):
    return (bar - 1) * 4


def passes(span):
    return span[0], span[0] + PASS


def moved(notes, bars):
    return [replace(n, start=n.start + bars * 4) for n in notes]


COMES = dark.COMES
FIRST = moved(dark.FIRST, BREAKS[0] - dark.BREAKS[0])
SECOND = moved(dark.SECOND, OPENS[0] - dark.OPENS[0])
FALL = moved(dark.FALL, FALLS - dark.FALLS)

STILL = (1, 'D A Eb Bb F', LOW, 'D3 A3')
DEEP = (1, 'D A Eb Bb F', LOW, 'D3 F3 A3')
SPLIT = (1, 'D A Eb Ab F Bb', LOW, 'D3 Ab3 D4')
OVER = (1, 'Eb Bb G D A F', 'Eb1 Bb1', 'Eb3 Bb3')
UNDER = (1, 'C G Eb Bb D', 'C1 G1', 'C3 G3 Eb4')
G = Ground([STILL] * 4 + [STILL] * 32 + [(2, 'D F A Bb', LOW, 'D3 F3 A3'), (1, 'F Bb Eb D', 'Bb1 F1', 'F3 Bb3'), (1, 'D A Eb', LOW, 'D3 A3')]
           + ([DEEP] * 6 + [OVER] * 2) * 4 + [(1, 'D A F', LOW, 'D3 A3 D4'), (1, 'Eb G Bb D', 'Eb1 Bb1', 'Eb3 Bb3'), (1, 'Bb F A D', 'Bb1 F1', 'F3 Bb3'), (1, 'D Eb A', LOW, 'D3 A3')]
           + ([SPLIT] * 4 + [OVER] * 2 + [SPLIT] * 2 + [UNDER] * 2 + [OVER] * 2 + [SPLIT] * 4) * 2 + [(9, 'D A Eb F', LOW, 'D3 A3')])

MELODY = ((1, 0.8), (4.7, 0.95), (5, 0.86), (36.9, 0.92), (37, 0.9), (38.4, 1), (41, 0.88), (72.9, 0.95), (73, 0.84), (74.5, 0.92), (76, 0.86), (77, 0.97), (108.9, 1), (109, 0.95), (110.5, 0.8), (113, 0.4), (118, 0.4))
LAST_KICK_OUT = ['a... a... a... ....']


def drums(clap, hats):
    on, kick, high = G.steps, drum('A1', BARS), drum('D3', BARS)
    roll = lambda bar: [Note(beat(bar) + 2 + s, 0.25, pitch('A1'), v) for s, v in ((0, 0.46), (0.5, 0.5), (1, 0.54), (1.25, 0.58), (1.5, 0.62))]
    kicks = roll(4) + on(39, 39, ['0... .... 0... ....'], kick, velocity=0.5) + roll(40) + on(75, 75, ['0... .... 0... ....'], kick, velocity=0.5) + on(76, 76, ['0... 0... .... ....'], kick, velocity=0.5) + roll(76)
    off, running, claps, crashes = [], [], [], []
    for span, kicked, hat, run, clapped, crash in ((WHOLE, 0.72, 0.36, 0, 0, 0.6), (BROKEN, 0.7, 0.44, 0.36, 0.55, 0.75), (OPEN, 0.68, 0.5, 0.46, 0.7, 0.9)):
        for a in passes(span):
            z = a + PASS - 1
            kicks += on(a, z - 1, FOUR, kick, velocity=kicked) + on(z, z, LAST_KICK_OUT, kick, velocity=kicked)
            off += on(a if clapped else a + 4, z, OFF_HAT, high, velocity=hat)
            running += on(a if span is OPEN else a + 4, z, RUN_HAT, high, velocity=run) if run else []
            claps += on(a, z, CLAP, high, velocity=clapped) if clapped else []
            crashes += [Note(beat(a), 4, 60, crash)] + ([Note(beat(a + 8), 4, 60, 0.6)] if span is OPEN else [])
    return [
        Part('kick', 'fight', made.boom(ring=0.42, drop=1.4, knock=0.5), sorted(kicks, key=lambda n: n.start), -20, space=None, tone={'highpass': 36}, pitched=False),
        Part('off hat', 'fight', made.hat(ms=60, low=5200, high=10500), off, hats, pan=0.12, space=-20, pitched=False),
        Part('running hat', 'fight', made.hat(ms=22, low=6800, high=11500), running, hats - 5.5, pan=-0.25, space=-20, pitched=False),
        Part('clap', 'fight', made.seeds(low=500, high=3600, ms=85), claps, clap, space=-8, pitched=False),
        Part('dark crash', 'fight', made.hat(ms=1700, low=1500, high=7000), crashes, -34, space=-7, pitched=False),
        Part('riser', 'fight', made.sweep(120, 2600, hollow=0.9), [Note(beat(b), n, 60, v) for b, n, v in ((3, 8, 0.6), (39, 8, 0.6), (74, 12, 0.85), (FALLS, 6.75, 0.9))], -31.5, space=-8, pitched=False),
        Part('deep hit', 'fight', made.boom(ring=2.6, drop=0.9, knock=0.3), [Note(at, 5, pitch('D2'), v) for at, v in ((3.25, 0.9), (beat(BREAKS[0]), 0.9), (beat(OPENS[0]), 1), (beat(FALLS) + 6.75, 1))], -27.5, space=-7, tone={'highpass': 28}, pitched=False),
        Part('floor falls in', 'fight', made.zap(top=900, ms=1700, fall_ms=520), [Note(beat(b), 4, pitch('D2'), v) for b, v in ((BREAKS[0], 0.5), (OPENS[0], 0.9), (FALLS, 0.7))], -32, space=-5, pitched=False),
    ]


def until_the_end(beats):
    """What lasts through the whole circle is let go with the fall."""
    return np.interp(beats, [beat(FALLS) + 6, beat(FALLS) + 18], [1, 0])


def each_pass(points):
    """A curve of (bar of the pass from 0, value) points for both passes of each phase, held at its last value up to the next."""
    return tuple((a + bar, value) for span, curve in points for a in passes(span) for bar, value in (*curve, (PASS - 0.05, curve[-1][1])))


def driven(first, names):
    return [n for a in passes(first) for n in riffs(a, names, BOWED, *{WHOLE: (0.62, 1.6), BROKEN: (0.68, 0.9), OPEN: (0.74, 0.9)}[first])]


def ground(span, names, loud):
    return [n for a in passes(span) for n in riffs(a, names, GRIND, loud)]


BEASTS = {b: [pitch(p) for p in ('D2', 'Eb2', 'Ab2', 'A2', 'D3', 'Eb3')] for b in range(1, BARS + 1)}
GROWLS = ['.... .... .... ....', '.... .... ...3 ....', '.... .... .... ....', '.... .... .... .1..']
STABS = [Note(hit.start, 0.4, p, hit.velocity) for hit in G.steps(*OPEN, ['.... .... ..0. ....', '...0 .... .... ....'], G.low, velocity=0.6) for p in G.high[int(hit.start // 4) + 1]]
BASS_NOTES = [n for span, key, loud in ((WHOLE, 'whole', 0.78), (BROKEN, 'broken', 0.68), (OPEN, 'open', 0.67)) for n in G.steps(*span, BASS[key], G.low, gate=0.82, velocity=loud)]
THRICE = {'later': (0, 0.75, 1.5), 'loud': (1, 0.5, 0.25)}

PARTS = [
    *drums(-28, -29),
    Part('bass', 'fight', made.acid(95, 3600, q=2.4, ms=78, rise_ms=3, release=0.02, drive=2.0), BASS_NOTES, -21, space=None, tone={'highpass': 30}, figure=True),
    Part('throat', 'fight', made.shaped(everywhere(made.overtones(rounds=22, low=4, high=12, without=(5, 10, 11, 13, 15)), 0.5, PHASES), until_the_end), [Note(0, BARS * 4, pitch('D2'), 0.6)], -33, space=-8, tone={'highpass': 70}, figure=True),
    Part('dark pad', 'fight', everywhere(made.pad(bright=620, attack=0.8, release=1.6, cents=9, drift=0.7), 0.65, PHASES),
         tuned(G.pad(1, FALLS + 3), ((1, 0.8), (4.9, 0.8), (5, 0.9), (36.9, 0.9), (37, 1.3), (40.9, 1.3), (41, 1), (72.9, 1), (73, 1.15), (76.9, 1.15), (77, 1.05), (109, 1.1), (113, 0.5))), -31, space=-6, tone={'highpass': 110}, figure=True),
    Part('cello', 'fight', Aside(17, 42, MELODY, wet=0.22, deep=0.45, spans=PHASES), sorted([*COMES, *FIRST, *SECOND, *FALL], key=lambda n: n.start), -19.5, pan=0.04, space=-9, lean_ms=-65, tone={'highpass': 50}, lead=True),
    Part('low cellos', 'fight', Sampled(41, 49, ((1, 0.9), (118, 0.9))), [replace(n, pitch=n.pitch - 12) for n in FIRST + SECOND], -27.5, pan=-0.12, space=-8, lean_ms=-140, tone={'highpass': 55}, doubles=('cello',)),
    Part('driving cellos', 'fight', Sampled(41, 48, ((1, 0.95), (118, 0.95))),
         driven(WHOLE, '- - - = - - - = - - - = - = - =') + driven(BROKEN, 'a b a b a c E E a c a b a b E E') + driven(OPEN, 'a c a b E E a c C C E E a c a b'), -22, pan=0.2, space=-14, lean_ms=-35, tone={'highpass': 95, 'shelves': ((900, 2),)}, figure=True),
    Part('grinding acid', 'fight', made.Acid(each_pass(((WHOLE, ((0, 0.1),)), (BROKEN, ((0, 0.12), (15, 0.5))), (OPEN, ((0, 0.4), (8, 0.6), (15, 0.85))))), shut=120, wide=1700, q=9.5, beats=0.75, wet=0.26, drive=2.4,
         decibels=each_pass(((WHOLE, ((0, -4),)), (BROKEN, ((0, -4), (15, -2))), (OPEN, ((0, -3), (15, -1.5)))))),
         ground(BROKEN, '. a . b a b E E . a c b a b E E', 0.6) + ground(OPEN, 'c d c a E E c d C C E E c d c d', 0.62), -24.5, pan=-0.18, space=-13, tone={'highpass': 130, 'lowpass': 4500}, figure=True),
    Part('dark stab', 'fight', made.pulse(shut=260, wide=1500, close_ms=120, release=0.1, cents=11), tuned(echo(STABS, BARS, **THRICE), ((1, 1),)), -30, pan=0.35, space=-7, tone={'highpass': 150}, figure=True),
    Part('beast', 'fight', made.growl(ratio=1.41, index=7, ms=190, bend=-5), tuned(echo(G.steps(*BROKEN, GROWLS, BEASTS, velocity=0.48) + G.steps(*OPEN, GROWLS, BEASTS, velocity=0.6), BARS, **THRICE), ((1, 1),)), -28, pan=-0.6, space=-8, tone={'highpass': 90}, pitched=False),
    Part('bass body', 'fight', made.acid(95, 430, q=1.3, ms=150, rise_ms=4, release=0.016, drive=2.2), [replace(n, pitch=n.pitch + 12, length=n.length * 1.1) for n in BASS_NOTES], -18.5, space=None, tone={'highpass': 45}, figure=True, doubles=('bass',)),
]


def of(score, name, span=(1, BARS)):
    return [n for p in score.parts if p.name == name for n in p.notes if beat(span[0]) <= n.start < beat(span[1]) + 4]


def a_beat(score, span):
    return {sum(int(n.start) == b for n in of(score, 'bass')) for b in range(beat(span[0]), beat(span[1]) + 4)}


def goes_round(score):
    """Whether both passes of each phase have the same notes, bar for bar."""
    for p in score.parts:
        for a, b in (passes(span) for span in PHASES):
            one, two = ([(round(n.start - beat(bar), 4), n.pitch) for n in p.notes if beat(bar) <= n.start < beat(bar + PASS) and n.length <= 4] for bar in (a, b))
            # What echoes out of the phase before is in the first pass alone.
            if [n for n in one if n[0] >= 4] != [n for n in two if n[0] >= 4]:
                return False
    return True


CLAIMS = [
    ('the bass has one sixteenth a beat, then two, then three', lambda s: [a_beat(s, span) for span in PHASES] == [{1}, {2}, {3}]),
    ('no bass note falls on a kick', lambda s: not {n.start for n in of(s, 'bass')} & {n.start for n in of(s, 'kick')}),
    ('in the phases no cello is over B flat 2', lambda s: all(n.pitch <= pitch('Bb2') for name in ('cello', 'low cellos', 'driving cellos') for span in PHASES for n in of(s, name, span))),
    ('no kick in the first six beats as it opens, nor after the fall', lambda s: not [n for n in of(s, 'kick') if 0 <= n.start - beat(OPENS[0]) < 6 or n.start >= beat(FALLS)]),
    ("the level's riff, D A B flat, opens the fight, and the first melody holds its half step", lambda s: motif(COMES, (7, 1)) == [3] and motif(FIRST, (7, 1)) == [BREAKS[0]]),
    ('each phase goes round: its sixteen bars are the same twice', goes_round),
]

FIGHT = Score(id='mus.monolith', clock=Clock(bpm=150, bars=BARS), key='D', stems=('fight',), chords=G.chords, parts=PARTS, space={'seconds': 2.6, 'dark_hz': 1300}, loudness=LOUDNESS, seed=9872, claims=CLAIMS,
              answers={'outside': 'riffs that keep to their own notes', 'rubs': 'the half steps over D and A are the darkness that is asked for', 'parallels': 'lines doubled to stand larger', 'muddy': 'low cellos over the throat: the depth that is asked for'})


def stem(whole, name):
    """What the game plays of the whole piece as `name`."""
    clock, (first, last) = FIGHT.clock, STEMS[name]
    if name in ('whole', 'broken', 'open'):
        a, b, join = clock.at(beat(first + PASS)), clock.at(beat(last + 1)), clock.at(0, JOIN * 1000)
        sound, over = whole[a:b].copy(), np.linspace(0, 1, join)[:, None]
        sound[-join:] = sound[-join:] * (1 - over) + whole[a - join : a] * over
        return sound
    sound = whole[clock.at(beat(first)) : clock.at(beat(last + 1))].copy()
    opening, fade = clock.rate // 1000, clock.at(6) if name == 'end' else clock.rate // 200
    sound[:opening] *= np.linspace(0, 1, opening)[:, None]
    sound[-fade:] *= np.cos(np.linspace(0, np.pi / 2, fade))[:, None] ** 2
    return sound


LISTEN_FOR = {
    'intro': 'It comes: the cello has the riff of the level.', 'whole': 'One sixteenth of bass between two kicks.', 'breaks': 'It breaks, and the cello has its first melody.', 'broken': 'Two sixteenths.',
    'opens': 'It opens, and the cello has its second melody.', 'open': 'Three sixteenths. Is the bass felt, and do the cellos still drive?', 'end': 'It falls.'}

def publish_stems(score, take, source):
    """Writes the stems the game plays of a version of the fight."""
    whole = render(score)[0]['fight']
    take.save({f'mus.monolith.{name}.wav': pcm(stem(whole, name), [score.seed, i]) for i, name in enumerate(STEMS)}, score.clock.rate)
    for name, (first, last) in STEMS.items():
        loops = name in ('whole', 'broken', 'open')
        told = {'category': 'music', 'set': 'mus.monolith', 'stem': name, 'bars': PASS if loops else last + 1 - first, 'bpm': score.clock.bpm, 'key': score.key, 'source': source,
                'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)', 'listen_for': LISTEN_FOR[name], 'kind': 'loop' if loops else 'one-shot', 'heard': 'always' if loops else 'r'}
        if name in ('intro', 'breaks', 'opens'):
            told['standing'] = {'CUT TAIL': 'it leads over: the next phase begins on the beat where it ends'}
        enter(take, score, f'mus.monolith.{name}', told)


if __name__ == '__main__':
    take = asked('M6')
    report(FIGHT)
    if take:
        publish_stems(FIGHT, take, 'recipes/M6/monolith.py')
