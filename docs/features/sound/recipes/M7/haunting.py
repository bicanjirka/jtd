"""The Haunting's fight: a lament. D minor, 100 BPM, where the game's standstill as a phase begins, 2.4 s, is one bar.

Under all of it lies one bass that sinks by half steps from D to A, the old figure of mourning, eight bars long and never changed. What stands on it tells whose
moment it is. The boss is the low cello: it is heard while the boss is there itself, and only then.

  stem    bars       heard
  intro   1-4        it comes: the cello alone, then the heart
  veil    5-36       it is fought: the cello has its lament over a heart that limps, at half time
  graves  37-38      it dies away and the graves open: the cello lets go, the heart beats on
  many    39-70      its Shades walk: the same bass and the same heart, no cello; its tune in small pieces, from every side, each voice too soon or too late
  wakes   71-72      it is back: the beat stops for the standstill, the cloth tears at its third beat, the lament stands up in octaves
  hood    73-104     its last phase: the lament on all cellos over driven sixteenths, an acid line, the beat at full time
  end     105-109    it falls: the bass comes home to D, and small lights go out one by one

Each phase's sixteen bars are written twice and the second time is the loop, as in `../M6/monolith.py`. The far, muffled sound of it while the boss is unseen is the
game's, not the score's.

`BARE` is the second version of the first two phases, and the one the game has: no acid, no stroke, one bass note a bar, and a musical box that has the lament from memory, a step behind
and a little out of tune.
"""

from dataclasses import replace

import numpy as np

from recipes.M5.night_sketches import Echoing, drum, echo, last_of
from recipes.M6.monolith import JOIN, each_pass, moved
from recipes.M6.monolith_sketches import Ground, riffs, tuned
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, line, pitch
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, Score, asked, enter, pcm, render

PASS = 16
VEIL, GRAVES, MANY, WAKES, HOOD = (5, 36), (37, 38), (39, 70), (71, 72), (73, 104)
FALLS, ENDS, BARS = 105, 109, 113
STEMS = {'intro': (1, 4), 'veil': VEIL, 'graves': GRAVES, 'many': MANY, 'wakes': WAKES, 'hood': HOOD, 'end': (FALLS, ENDS)}
LOOPS = ('veil', 'many', 'hood')
LOUDNESS = -20.0


def beat(bar):
    return (bar - 1) * 4


def passes(span):
    return span[0], span[0] + PASS


def twice(span, notes):
    """`notes`, written from bar 1 on, in both passes of `span`."""
    return [n for a in passes(span) for n in moved(notes, a - 1)]


LAMENT = [(1, 'D F A Bb', 'D2 A1', 'D3 F3 A3'), (1, 'C# E A D G', 'C#2 A1', 'C#3 E3 A3'), (1, 'C F A D G', 'C2 F1', 'C3 F3 A3'), (1, 'B D F Ab', 'B1 F1', 'B2 D3 Ab3'),
          (1, 'Bb D F G', 'Bb1 F1', 'Bb2 D3 F3'), (1, 'G Bb D F', 'G1 D2', 'Bb2 D3 G3'), (1, 'A D E C#', 'A1 E2', 'A2 D3 E3'), (1, 'A C# E D Bb', 'A1 E2', 'A2 C#3 E3')]
DEATH = (1, 'D A F', 'D2 A1', 'D3 A3')
G = Ground([LAMENT[0], LAMENT[1], LAMENT[4], LAMENT[7]] + LAMENT * 4 + [DEATH, LAMENT[7]] + LAMENT * 4 + [DEATH, LAMENT[7]] + LAMENT * 4 + [LAMENT[7], *[DEATH] * 8])

COMES = line('p D3:3 F3:1 | mp E3:4 | mf D3:2 F3:1 D3:1 | C#3:3 r:1')
SONG = line("""mf D3:3 F3:1 | E3:3 C#3:1 | F3:2 C3:2 | D3:2 B2:2 | Bb2:1 D3:2 F3:1 | G3:2 F3:1 D3:1 | E3:3 D3:1 | C#3:2 A2:2 |
               f A3:3 Bb3:1 | A3:2 G3:1 E3:1 | F3:3 A3:1 | Ab3:2 F3:1 D3:1 | G3:1 F3:3 | mf D3:2 Bb2:2 | A2:2 C#3:1 E3:1 | D3:2 C#3:1 r:1""")
LETS_GO = line('f A3:2 F3:1 D3:1 | mp C#3:2 A2:1 r:1', GRAVES[0])
SPEAKS = line('ff D3:2 F3:2 | E3:2 C#3:1.5 r:.5', WAKES[0])
FALL = line('f F3:2 E3:2 | D3:4~ | mf D3:2 A2:2 | p D2:4~ | D2:4', FALLS)
CELLO_CURVE = ((1, 0.55), (3, 0.84), (4.9, 0.9), (5, 0.84), (13, 0.97), (18, 0.84), (21, 0.84), (29, 0.97), (34, 0.84), (36.9, 0.84), (37, 0.95), (39, 0.4), (70, 0.5), (71, 0.95), (72, 1), (73, 0.95), (104.9, 1), (105, 0.98), (107, 0.7), (109.5, 0.35), (114, 0.35))

HEART, STROKE = ['a..0 .... .... ....'], ['.... .... a... ....']
UNDER = ['..0. .00. ..0. .00.', '..0. .00. ..0. .01.']
RUSH_HEART, RUSH_STROKE, RUSH = ['a..0 .... a..0 ....'], ['.... a... .... a...'], ['..0. 0000 ..0. 0000', '..0. 0000 ..0. 0010']


def drums():
    on, kick, high = G.steps, drum('A1', BARS), drum('D3', BARS)
    roll = [Note(beat(WAKES[1]) + s, 0.25, pitch('A1'), v) for s, v in ((1, 0.36), (2, 0.44), (2.5, 0.5), (3, 0.56), (3.25, 0.62), (3.5, 0.68))]
    # A step into the phase that follows: without it the last beat before the cut is all but empty.
    roll += [Note(beat(b) + s, 0.25, pitch('A1'), v) for b in (4, GRAVES[1]) for s, v in ((2.5, 0.3), (3, 0.42), (3.5, 0.54))]
    kicks = on(3, 4, HEART, kick, velocity=0.42) + on(*VEIL, HEART, kick, velocity=0.66) + on(*GRAVES, HEART, kick, velocity=0.5) + on(*MANY, HEART, kick, velocity=0.66) + roll + on(*HOOD, RUSH_HEART, kick, velocity=0.64)
    strokes = on(*VEIL, STROKE, high, velocity=0.46) + on(*GRAVES, STROKE, high, velocity=0.4) + on(*MANY, STROKE, high, velocity=0.46) + on(*HOOD, RUSH_STROKE, high, velocity=0.62)
    whispers = on(*VEIL, ['.... ..0. .... ..0.'], high, velocity=0.34) + on(*MANY, ['.... ..0. .... ..0.'], high, velocity=0.34) + on(*HOOD, ['..a. ..a. ..a. ..a.'], high, velocity=0.42)
    breaths = [(3, 8, 0.5), (GRAVES[0], 8, 0.8), (72, 4, 0.9)] + [(b, 4, 0.34) for span in (VEIL, MANY) for a in passes(span) for b in (a + 7, a + 15)] + [(b, 4, 0.6) for a in passes(HOOD) for b in (a + 7, a + 15)]
    hits = [(beat(GRAVES[0]), 0.8), (beat(WAKES[0]) + 2, 1), (beat(FALLS), 0.9)] + [(beat(a), 0.5) for span in (VEIL, HOOD) for a in passes(span)]
    return [
        Part('heart', 'fight', made.boom(ring=0.5, drop=1.2, knock=0.3), sorted(kicks, key=lambda n: n.start), -22, space=-24, tone={'highpass': 34, 'lowpass': 2600}, pitched=False),
        Part('stroke', 'fight', made.seeds(low=260, high=1900, ms=150), strokes, -30, pan=0.08, space=-3, pitched=False),
        Part('whispers', 'fight', made.hat(ms=70, low=4200, high=8800), whispers, -37, pan=-0.22, space=-8, pitched=False),
        Part('running whispers', 'fight', made.hat(ms=24, low=6000, high=10500), on(*HOOD, ['0.00 0.00 0.00 0.00'], high, velocity=0.42), -36.5, pan=0.28, space=-18, pitched=False),
        Part('breath', 'fight', made.sweep(220, 1500, hollow=0.95), [Note(beat(b), n, 60, v) for b, n, v in sorted(breaths)], -33, space=-4, pitched=False),
        Part('deep hit', 'fight', made.boom(ring=2.8, drop=0.8, knock=0.2), [Note(at, 5, pitch('D2'), v) for at, v in sorted(hits)], -28, space=-5, tone={'highpass': 28}, pitched=False),
        Part('floor falls in', 'fight', made.zap(top=700, ms=1900, fall_ms=600), [Note(beat(GRAVES[0]), 4, pitch('D2'), 0.5), Note(beat(WAKES[0]) + 2, 4, pitch('D2'), 0.9), Note(beat(FALLS), 4, pitch('D2'), 0.6)], -33, space=-4, pitched=False),
    ]


SUNK = {b: [low[0] - 12, low[1] - 12 if low[1] - 12 >= pitch('A0') else low[1]] for b, low in G.low.items()}
BASS = G.steps(*VEIL, UNDER, G.low, gate=0.9, velocity=0.72) + G.steps(*MANY, UNDER, G.low, gate=0.9, velocity=0.72) + G.steps(*HOOD, RUSH, G.low, gate=0.84, velocity=0.62)
GRIND = {
    'D': "D2' . D2 D3~ C#3 . A2 . F2' . A2 . D3~ Eb3 D3 .", 'c': "C#2' . C#2 E3~ C#3 . A2 . E2' . A2 . C#3~ D3 C#3 .", 'C': "C2' . C2 F3~ C3 . A2 . F2' . A2 . C3~ D3 C3 .",
    'B': "B1' . B1 F3~ D3 . Ab2 . F2' . B2 . D3~ Eb3 D3 .", 'b': "Bb1' . Bb1 D3~ Bb2 . F2 . Bb2' . F2 . D3~ Eb3 D3 .", 'G': "G1' . G1 D3~ Bb2 . G2 . Bb2' . G2 . D3~ Eb3 D3 .",
    'A': "A1' . A1 E3~ D3 . A2 . E2' . A2 . D3~ E3 D3 .", 'a': "A1' . A1 E3~ C#3 . A2 . Bb2' A2 C#3 . E3~ F3 E3 C#3",
}
SEEPS = {'D': "D2 . . . . . . A2~ Bb2 . . . A2 . . .", 'c': "C#2 . . . . . . A2~ G2 . . . E2 . . .", 'C': "C2 . . . . . . A2~ G2 . . . F2 . . .", 'B': "B1 . . . . . . Ab2~ F2 . . . D2 . . .",
         'b': "Bb1 . . . . . . F2~ G2 . . . F2 . . .", 'G': "G1 . . . . . . D2~ F2 . . . D2 . . .", 'A': "A1 . . . . . . E2~ F2 . . . E2 . . .", 'a': "A1 . . . . . . E2~ F2 . E2 . C#2 . . ."}
ONCE = 'D c C B b G A a'
ACID = [n for a in passes(VEIL) for n in riffs(a + 8, ONCE, SEEPS, 0.5)] + [n for a in passes(HOOD) for n in riffs(a, f'{ONCE} {ONCE}', GRIND, 0.6)]
DRIVE = {b: [G.low[b][0], *G.high[b]] for b in G.low}
DRIVEN = G.steps(*HOOD, ['a.00 b.00 c.00 b.0.', 'a.00 c.00 d.00 c.b.'], DRIVE, gate=0.92, velocity=0.66)

# What the many have of the lament: its first four notes, cut up. No side comes in when another does.
UP = {b: [p + 12 for p in high] for b, high in G.high.items()}
REST = '.... .... .... ....'
SIDES = {
    'left': (['0..1 ..2. .... ....', REST, '..2. .1.. 0... ....', '.... .... ...0 ..1.'] * 2 + [REST, '.... ..1. .0.. 2...', '..0. .... .... ....', REST, '2..1 ..0. ..1. ....', REST, '.... ..2. .... 1...', '0... .... .... ....'], -0.7),
    'right': (['.... .... ..0. .1..', '2... .... .... ....', '.... .... .... 2..1', '0... .... .... ....'] * 2 + ['..1. .0.. .... ....', REST, '.... ...2 ..1. ....', '..0. ..1. .2.. ....', REST, '.... .... 0..1 ..2.', REST, '.... .... ..1. ....'], 0.7),
    'behind': ([REST, '..0. .2.. 1... ....', REST, '..2. ..1. .... ....'] * 2 + ['.... .... ..2. ...1', '0... .... .... ....', REST, '.... .... .... ..0.', '.... .... ...2 ....', '..1. .0.. .... ....', '.... .... ..0. .1..', REST], 0.1)}
LAMP = line('p A4:4~ | A4:4~ | A4:4 | Ab4:4 | F4:4 | G4:4 | E4:4~ | E4:4 | F4:4 | E4:4 | F4:4~ | F4:4 | D4:4~ | D4:4~ | D4:4 | C#4:4')


def in_its_chord(notes):
    """Those that belong to the bar they sound in: an echo carried over the bar line may not."""
    return [n for n in notes if n.pitch % 12 in {p % 12 for p in G.low[int(n.start // 4) + 1] + G.high[int(n.start // 4) + 1]}]


AFTER = [Note(beat(bar) + 2.5, 1.5, n.pitch + 12, 0.42) for bar in range(1, PASS + 1, 2) for n in SONG if n.start == beat(bar)]
LIGHTS = [Note(beat(FALLS) + 6 + at, 2.5, pitch(p), v) for at, p, v in ((0, 'D4', 0.6), (1.5, 'F4', 0.54), (3, 'A4', 0.48), (5, 'D5', 0.42), (7.5, 'A4', 0.3))]

PARTS = [
    *drums(),
    Part('bass', 'fight', made.acid(80, 1500, q=1.7, ms=150, rise_ms=6, release=0.05, drive=1.9), BASS, -21, space=None, tone={'highpass': 30}, figure=True),
    Part('bass below', 'fight', made.acid(60, 300, q=1.1, ms=190, rise_ms=6, release=0.05, drive=1.6), G.steps(*HOOD, RUSH, SUNK, gate=0.95, velocity=0.58), -25, space=None, tone={'highpass': 28}, figure=True, doubles=('bass',)),
    Part('dark pad', 'fight', made.pad(bright=520, attack=1.4, release=2.2, cents=10, drift=0.8), tuned(G.pad(1, ENDS), ((1, 0.7), (4.9, 0.8), (5, 0.8), (36.9, 0.8), (37, 1.1), (39, 0.95), (70.9, 0.95), (71, 1.2), (73, 1.05), (105, 1.1), (109, 0.5))), -30.5, space=-4, tone={'highpass': 105}, figure=True),
    Part('cello', 'fight', Echoing(17, 42, CELLO_CURVE, wet=0.26), last_of([COMES, twice(VEIL, SONG), LETS_GO, SPEAKS, twice(HOOD, SONG), FALL]), -20, pan=0.05, space=-6, lean_ms=-80, tone={'highpass': 50}, lead=True),
    Part('low cellos', 'fight', Sampled(41, 49, ((1, 0.95), (114, 0.95))), [Note(n.start, n.length, n.pitch - 12, min(1, n.velocity + 0.1)) for n in last_of([SPEAKS, twice(HOOD, SONG), FALL[:3]])], -25, pan=-0.14, space=-7, lean_ms=-150, tone={'highpass': 48}, doubles=('cello',)),
    Part('driving cellos', 'fight', Sampled(41, 48, ((1, 0.95), (114, 0.95))), DRIVEN, -25.5, pan=0.24, space=-12, lean_ms=-35, tone={'highpass': 70, 'shelves': ((900, 2),)}, figure=True),
    Part('acid', 'fight', made.Acid(each_pass((((5, 36), ((0, 0.02), (8, 0.05), (15, 0.2))), (HOOD, ((0, 0.3), (8, 0.5), (15, 0.8))))), shut=110, wide=1700, q=9, ms=230, beats=0.75, wet=0.34, drive=2.1,
         decibels=each_pass((((5, 36), ((0, -7), (15, -5))), (HOOD, ((0, -3), (15, -2)))))), sorted(ACID, key=lambda n: n.start), -25.5, pan=-0.2, space=-9, tone={'highpass': 90, 'lowpass': 4200}, figure=True),
    Part('sung after it', 'fight', made.glass(attack=0.5, release=2.2, air=0.035), twice(VEIL, AFTER), -33.5, pan=-0.5, space=0, tone={'highpass': 200, 'lowpass': 2800}, doubles=('cello',)),
    Part('lamp', 'fight', made.glass(attack=1.6, release=2.0, air=0.03), twice(MANY, LAMP) + LIGHTS, -33, pan=0.12, space=-1, tone={'highpass': 220, 'lowpass': 3200}, figure=True),
    *[Part(f'one on the {side}', 'fight', made.plucked(ring=1.6, bright=1500, damp=0.5, click=0.01), in_its_chord(echo(G.steps(*MANY, written, UP, gate=2.2, velocity=0.5), BARS, later=(0, 0.75, 1.5), loud=(1, 0.42, 0.2))), -30, pan=pan, space=-3, tone={'highpass': 170, 'lowpass': 3600}, figure=True)
      for side, (written, pan) in SIDES.items()],
    Part('shiver', 'fight', Sampled(0, 44), [Note(n.start, n.length, n.pitch, 0.4) for n in G.pad(*MANY, 0.4)], -31.5, pan=-0.1, space=-4, lean_ms=-120, tone={'highpass': 130, 'lowpass': 2600}, figure=True),
]


def of(score, name, span=(1, BARS)):
    return [n for p in score.parts if p.name == name for n in p.notes if beat(span[0]) <= n.start < beat(span[1]) + 4]


def shape(notes, first):
    return [(round(n.start - beat(first), 4), n.pitch) for n in notes]


def sinks(score):
    """Whether the bass of every phase begins its bars on D, C sharp, C, B, B flat, G, A, A."""
    wanted = [pitch(p) for p in ('D2', 'C#2', 'C2', 'B1', 'Bb1', 'G1', 'A1', 'A1')] * 2
    return all([of(score, 'bass', (a + i, a + i))[0].pitch for i in range(PASS)] == wanted for span in (VEIL, MANY, HOOD) for a in passes(span))


CLAIMS = [
    ('the bass sinks from D to A in every phase', sinks),
    ('while the Shades walk, the heart and the bass are those of the first phase, note for note', lambda s: all(shape(of(s, name, VEIL), VEIL[0]) == shape(of(s, name, MANY), MANY[0]) for name in ('heart', 'bass', 'stroke'))),
    ('no cello while it is away', lambda s: not [n for name in ('cello', 'low cellos', 'driving cellos') for n in of(s, name, MANY)]),
    ('no bass note falls on the heart', lambda s: not {n.start for n in of(s, 'bass')} & {n.start for n in of(s, 'heart')}),
    ('nothing beats in the standstill as it is back, nor after its fall', lambda s: not [n for n in of(s, 'heart') if 0 <= n.start - beat(WAKES[0]) < 4 or n.start >= beat(FALLS)]),
    ('the lament opens the fight, both phases it is there in, and its return', lambda s: motif(of(s, 'cello'), (3, -1, -3)) == [5, 21, 71, 73, 89]),
    ('the cello stays between D2 and B flat 3', lambda s: all(pitch('D2') <= n.pitch <= pitch('Bb3') for n in of(s, 'cello'))),
]

FIGHT = Score(id='mus.haunting', clock=Clock(bpm=100, bars=BARS), key='D minor', stems=('fight',), chords=G.chords, parts=PARTS, space={'seconds': 4.4, 'dark_hz': 1300}, loudness=LOUDNESS, seed=9900, claims=CLAIMS,
              answers={'outside': 'figures that keep to their own notes', 'rubs': 'the half steps of the sinking bass, and the lament that leans on them before it gives way, are the mourning', 'parallels': 'lines doubled to stand larger, and an echo that repeats the cello', 'muddy': 'low cellos over the bass: the depth that is asked for'})


BOX = [Note(n.start + 0.5, 0.5, n.pitch + 24 - 0.18, 0.62 - 0.1 * (i % 3)) for i, n in enumerate(SONG) if n.start % 4 in (0, 3)]
WALKED = [Note(beat(b) + at, 0.5, UP[b][i] + 12 - 0.18, v) for b in range(MANY[0], MANY[1] + 1) for at, i, v in ((0.5, 0, 0.5), (1.5, 1, 0.42), (3.5, 2, 0.36))[: 3 - b % 2]]
LEFT_OUT, SPANS = {'stroke', 'whispers', 'acid'}, (VEIL, GRAVES, MANY)


def bare(part):
    """`part` as the bare version has it: the last phase, which only the other version's files hold, stays."""
    calm = [n for n in part.notes if any(beat(a) <= n.start < beat(b + 1) for a, b in SPANS)]
    rest = [n for n in part.notes if n not in calm]
    if part.name in LEFT_OUT:
        return replace(part, notes=rest)
    if part.name == 'bass':
        first = {int(n.start // 4): n for n in reversed(calm)}
        return replace(part, notes=sorted(rest + [replace(n, length=2.2, velocity=0.8) for n in first.values()], key=lambda n: n.start))
    return part


BARE = replace(FIGHT, id='mus.haunting.bare', loudness=LOUDNESS - 0.5, seed=9950, claims=[c for c in CLAIMS if 'stroke' not in c[0]], parts=[bare(p) for p in PARTS] + [
    Part('musical box', 'fight', made.struck(ratios=(1, 5.42, 9.1), weights=(1, 0.22, 0.08), ring=2.4, mallet=0.03), sorted(twice(VEIL, BOX) + WALKED, key=lambda n: n.start), -29.5, pan=0.3, space=1, tone={'highpass': 260, 'lowpass': 5200}, figure=True)])


def stem(whole, name):
    """What the game plays of the whole piece as `name`."""
    clock, (first, last) = FIGHT.clock, STEMS[name]
    if name in LOOPS:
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
    'intro': 'It comes.', 'veil': 'The first phase: is it gloomy and haunted, and can it go round for two minutes?', 'graves': 'It dies away and the graves open.',
    'many': 'Its Shades walk: the same beat, but nobody is there. Does it fit what is on the board?', 'wakes': 'It is back.', 'hood': 'The last phase: is it fuller and harder than the first?', 'end': 'It falls.'}

if __name__ == '__main__':
    take = asked('M7')
    for score, stems in ((FIGHT, tuple(STEMS)), (BARE, ('veil', 'many'))):
        report(score)
        if not take:
            continue
        whole = render(score)[0]['fight']
        take.save({f'{score.id}.{name}.wav': pcm(stem(whole, name), [score.seed, i]) for i, name in enumerate(stems)}, score.clock.rate)
        for name in stems:
            first, last = STEMS[name]
            loops = name in LOOPS
            told = {'category': 'music', 'set': score.id, 'stem': name, 'bars': PASS if loops else last + 1 - first, 'bpm': FIGHT.clock.bpm, 'key': FIGHT.key, 'source': 'recipes/M7/haunting.py',
                    'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)', 'listen_for': LISTEN_FOR[name], 'kind': 'loop' if loops else 'one-shot', 'heard': 'always' if loops else 'r'}
            if name in ('intro', 'graves', 'wakes'):
                told['standing'] = {'CUT TAIL': 'it leads over: the next phase begins on the beat where it ends'}
            if name == 'veil':
                told['standing'] = {'SEAM HOLE': 'the written rest at the end of the lament'}
            enter(take, score, f'{score.id}.{name}', told)
