"""The Grandmaster's fight: a machine that calculates. D minor, 100 BPM, where the game's standstill as his last phase begins, 2.4 s, is one bar.

Made from the sketch `machine` of `grandmaster_sketches.py`, with its riffs, its sounds and its balance; that file tells the theme.

  stem      bars     heard
  intro     1-4      he comes, alone
  guarded   5-36     behind his great shield: his riff over the beat
  breaks    37       the shield is broken: the riff stops, the beat only leads over
  hunted    38-53    the beat of the second phase, whoever is on the board
  bare      38-53    the king over it, until he first left the board: his riff, his theme's long notes far off
  learned   38-53    the king over it, each time he is back: riff and cello the right way up
  gathers   54       the game stands still; he breaks out at its third beat
  last      55-86    the beat of the last phase
  king      55-86    the king over it
  end       87-91    he falls: the riff runs down and stops a note short

  guard1-4  a Knight of his guard each, run1-5 one of those he sends. A track goes round in 3, 5, 7, 11 or 13 sixteenths and its file is as long as some rounds of it, so that no two
            ever fall in step, however long the fight is. The track of a higher number is gone sooner: `1` is the last that lives.
  hunt      the clap, while any Knight runs in his place

Each loop is written twice and the second time is the file, as in `../M6/monolith.py`.
"""

from concurrent.futures import ProcessPoolExecutor

import numpy as np

from recipes.M5.night_sketches import Echoing, Plan, drum, last_of
from recipes.M6.monolith import JOIN
from recipes.M6.monolith_sketches import tuned
from recipes.M9.grandmaster_sketches import FOUR, RIFF, RIFF_FAST, RIFF_UP, ROLL, RUNS, TRACKS, beat, typed
from recipes.M2.sketches import chords
from recipes.music import circle
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, held, line, pitch
from recipes.music.review import motif, report
from recipes.music.score import Part, Score, asked, enter, pcm, play

GUARDED, BREAKS, HUNTED, GATHERS, LAST = (5, 36), 37, (38, 53), 54, (55, 86)
FALLS, ENDS, BARS = 87, 91, 95
# The bars of each file, and the stem of the score it is cut from.
ONCE = {'intro': (1, 4), 'breaks': (BREAKS, BREAKS), 'gathers': (GATHERS, GATHERS), 'end': (FALLS, ENDS)}
LOOPS = {'guarded': ('ground', GUARDED), 'hunted': ('ground', HUNTED), 'bare': ('bare', HUNTED), 'learned': ('learned', HUNTED), 'last': ('ground', LAST), 'king': ('king', LAST)}


def pass_of(span):
    return (span[1] + 1 - span[0]) // 2


def passes(span):
    return span[0], span[0] + pass_of(span)


def twice(span, write):
    """What `write` makes of the first bar of each pass of `span`."""
    return [n for first in passes(span) for n in write(first)]


def curve(span, points):
    """(bar of the pass from 0, value) points for both passes, the last value held up to the next."""
    return tuple((first + bar, value) for first in passes(span) for bar, value in (*points, (pass_of(span) - 0.05, points[-1][1])))


COLD = 'D F A Bb G C Eb'


class Cold(Plan):
    """One chord all the way, the bass on its root, its fifth and the note above."""

    def __init__(self):
        self.bars = BARS
        self.chords = chords(' | '.join([COLD] * BARS))
        self.low = {b: [pitch(p) for p in ('D2', 'A1', 'D3', 'Eb2')] for b in range(1, BARS + 1)}
        self.high = {b: [pitch(p) for p in ('D3', 'A3')] for b in range(1, BARS + 1)}


G = Cold()
ROLLED = {b: [low[0], low[3]] for b, low in G.low.items()}
BREAKS_OUT = beat(GATHERS) + 2


# ---------------------------------------------------------------- the beat
def drums():
    on, kick, high = G.steps, drum('A1', BARS), drum('D3', BARS)
    # The shield falls apart over the first two beats of its bar, and is to be heard.
    leads = [Note(beat(BREAKS) + s, 0.25, pitch('A1'), v) for s, v in ((2, 0.5), (3, 0.56), (3.5, 0.6))]
    roll = [Note(BREAKS_OUT + s, 0.25, pitch('A1'), v) for s, v in ((0, 0.7), (1, 0.5), (1.5, 0.56), (1.75, 0.62))]
    kicks = on(3, 4, FOUR, kick, velocity=0.42) + on(*GUARDED, FOUR, kick, velocity=0.6) + leads + on(*HUNTED, FOUR, kick, velocity=0.6) + roll + on(*LAST, FOUR, kick, velocity=0.64)
    hats = [n for first in passes(GUARDED) for n in on(first + 4, first + 15, ['..0. ..0. ..0. ..0.'], high, velocity=0.38)] + on(*HUNTED, ['..0. ..0. ..0. ..0.'], high, velocity=0.38) + on(*LAST, ['..a. ..a. ..a. ..a.'], high, velocity=0.46)
    breaths = [(3, 8, 0.5), (BREAKS, 4, 0.6), (GATHERS, 2, 0.9)] + [(b, 4, 0.36) for b in (first + 15 for first in passes(GUARDED))] + [(first + bar, 4, 0.6) for first in passes(LAST) for bar in (7, 15)]
    return [
        Part('kick', 'ground', made.boom(ring=0.32, drop=2.0, knock=0.45), sorted(kicks, key=lambda n: n.start), -25.0, space=None, tone={'highpass': 36}, pitched=False),
        Part('off hat', 'ground', made.hat(ms=50, low=5200, high=10500), hats, -37.7, pan=0.12, space=-18, pitched=False),
        Part('running hat', 'ground', made.hat(ms=20, low=6800, high=11500), on(*LAST, ['0.00 0.00 0.00 0.00'], high, velocity=0.42), -41.5, pan=-0.24, space=-20, pitched=False),
        Part('clap', 'ground', made.seeds(low=500, high=3400, ms=80), on(*LAST, ['.... a... .... a...'], high, velocity=0.6), -34.0, space=-8, pitched=False),
        Part('breath', 'ground', made.sweep(160, 2200, hollow=0.95), [Note(beat(b), n, 60, v) for b, n, v in sorted(breaths)], -37.5, space=-6, pitched=False),
        Part('deep hit', 'ground', made.boom(ring=2.6, drop=0.8, knock=0.2), [Note(at, 5, pitch('D2'), v) for at, v in ((BREAKS_OUT, 1), (beat(FALLS + 2), 0.8))], -30.9, space=-6, tone={'highpass': 28}, pitched=False),
        Part('sub', 'ground', made.pulse(shut=90, wide=160, close_ms=300, release=0.08, cents=1),
             G.steps(*GUARDED, ['..0. ..0. ..0. ..0.'], G.low, gate=1.5, velocity=0.6) + G.steps(*HUNTED, ['..0. ..0. ..0. ..0.'], G.low, gate=1.5, velocity=0.6) + G.steps(*LAST, ROLL, ROLLED, gate=0.85, velocity=0.6), -27.9,
             space=None, tone={'highpass': 32}, figure=True),
        Part('dark pad', 'ground', made.pad(bright=420, attack=1.5, release=2.0, cents=11, drift=0.8), tuned(held([Note(beat(b), 4, p, 0.5) for b in range(1, ENDS + 1) for p in G.high[b]]), ((1, 1), (FALLS, 1), (ENDS + 1, 0.8))), -36.5,
             space=-5, tone={'highpass': 110}, figure=True),
    ]


# ---------------------------------------------------------------- the king: his riff, and his cello far off
RUNS_DOWN = [Note(beat(FALLS) + at, length, pitch(p), loud) for at, length, p, loud in ((0, 1, 'D2', 0.7), (2, 1, 'Bb1', 0.6), (4, 1, 'A1', 0.5), (6.5, 1.5, 'G1', 0.42))]
COMES = line('p D3:4~ | D3:4 | Eb3:4 | D3:4')
LOOKS_ON = line('mp D3:4~ | D3:4 | Eb3:4 | D3:4 | A2:4~ | A2:4 | Bb2:4 | A2:4')
CALLS = line('mf D3:1 F3:.5 G3:.5 A3:2~ | A3:4 | Bb3:4 | A3:2 G3:2 | D3:1 F3:.5 G3:.5 A3:2~ | A3:2 C4:2 | Bb3:4 | f A3:4')
HOLDS = line('mf A2:3 Bb2:1', BREAKS)
STEPS_UP = line('mf A3:2 ff A3:1.5 C4:.5', GATHERS)
RULES = line("""f D4:1.5 Bb3:.5 A3:1.5 G3:.5 | F3:4 | D4:1.5 Bb3:.5 A3:1.5 G3:.5 | Eb3:4 | D3:1 F3:.5 G3:.5 A3:2~ | A3:4 | Bb3:4 | A3:4 |
                ff D4:1.5 Bb3:.5 A3:1.5 G3:.5 | F3:4 | D3:1 F3:.5 G3:.5 A3:2~ | A3:2 C4:2 | D4:1.5 Bb3:.5 A3:1.5 G3:.5 | F3:4 | Eb3:4 | D3:4""")
LIES_STILL = line('p D2:4~ | D2:4', FALLS + 2)
KEEPS = ((0, 0.12), (8, 0.3), (15, 0.12))
HUNTS, STANDS_UP, PRESSES = ((0, 0.3), (4, 0.36), (7.9, 0.3)), ((0, 0.35), (4, 0.42), (7.9, 0.35)), ((0, 0.5), (8, 0.7), (14, 0.95), (15.9, 0.55))


def moved(notes, first):
    return [Note(n.start + beat(first), n.length, n.pitch, n.velocity) for n in notes]


def riff(stem, where, notes, knob, level):
    return Part(f'riff, {where}', stem, made.Acid(knob, shut=105, wide=1700, q=9.5, ms=210, drive=2.3, wet=0.24), sorted(notes, key=lambda n: n.start), level, space=-14, tone={'highpass': 45, 'lowpass': 4600}, figure=True)


def cello(stem, where, notes, loud, level):
    return Part(f'cello, {where}', stem, Echoing(17, 42, ((1, loud), (BARS + 1, loud)), wet=0.3), notes, level, pan=0.03, space=-6, lean_ms=-80, tone={'highpass': 55}, lead=True)


KING = [
    riff('ground', 'as he comes', typed(1, 4, RIFF, 0.5), ((1, 0.05), (4.9, 0.2), (BARS + 1, 0.2)), -27.0),
    riff('ground', 'behind his shield', twice(GUARDED, lambda first: typed(first, first + 15, RIFF)), curve(GUARDED, KEEPS), -26.5),
    riff('bare', 'bare', twice(HUNTED, lambda first: typed(first, first + 7, RIFF)), curve(HUNTED, HUNTS), -27.2),
    riff('learned', 'having learned', twice(HUNTED, lambda first: typed(first, first + 7, RIFF_UP)), curve(HUNTED, STANDS_UP), -26.0),
    riff('king', 'over the whole board', twice(LAST, lambda first: typed(first, first + 15, RIFF_FAST, 0.6)), curve(LAST, PRESSES), -23.0),
    riff('ground', 'as he falls', RUNS_DOWN, ((1, 0.3), (FALLS, 0.3), (FALLS + 2, 0.02), (BARS + 1, 0.02)), -24.1),
    cello('ground', 'as he comes', COMES, 0.76, -28.0),
    cello('bare', 'bare', twice(HUNTED, lambda first: moved(LOOKS_ON, first)), 0.82, -27.5),
    cello('learned', 'having learned', twice(HUNTED, lambda first: moved(CALLS, first)), 0.82, -26.8),
    cello('ground', 'as the shield breaks', HOLDS, 0.8, -29.0),
    cello('ground', 'as he gathers', STEPS_UP, 0.86, -29.7),
    cello('king', 'over the whole board', twice(LAST, lambda first: moved(RULES, first)), 0.86, -26.4),
    cello('ground', 'as he lies still', LIES_STILL, 0.6, -38.0),
]


def of(score, name, first=1, last=BARS):
    return [n for p in score.parts if p.name.startswith(name) for n in p.notes if beat(first) <= n.start < beat(last + 1)]


CLAIMS = [
    ('nothing beats as the game stands still, until he breaks out, nor after his fall', lambda s: not [n for n in of(s, 'kick') if beat(GATHERS) <= n.start < BREAKS_OUT or n.start >= beat(FALLS)]),
    ('the beat goes on alone while he is off the board', lambda s: not [p for p in s.parts if p.stem == 'ground' and p.name.startswith(('riff', 'cello')) and any(beat(a) <= n.start < beat(b + 1) for a, b in (HUNTED, LAST) for n in p.notes)]),
    ('he comes back with the call the right way up', lambda s: motif(of(s, 'cello, having learned'), (3, 2, 2)) == [first + bar for first in passes(HUNTED) for bar in (0, 4)]),
    ('his theme opens both halves of the last phase', lambda s: {first + bar for first in passes(LAST) for bar in (0, 8)} <= set(motif(of(s, 'cello, over the whole board'), (-4, -1, -2)))),
    ('his riff stops a note short: its F never comes', lambda s: [n.pitch for n in RUNS_DOWN] == [pitch(p) for p in ('D2', 'Bb1', 'A1', 'G1')]),
]
FIGHT = Score(id='mus.grandmaster', clock=Clock(bpm=100, bars=BARS), key='D minor', stems=('ground', 'bare', 'learned', 'king'), chords=G.chords, parts=drums() + KING, space={'seconds': 3.0, 'dark_hz': 1700}, loudness=-20, seed=10_200,
              claims=CLAIMS, answers={'rubs': 'E flat over D is the cold colour of it, and two ways of the king that are never heard together', 'outside': 'one chord, and the notes his theme leans on', 'parallels': 'two ways of the king that are never heard together',
                                      'muddy': 'the cello leans on the held D and A from half a step off, as in the kept sketch'})

# ---------------------------------------------------------------- the Knights: how many sixteenths a track goes round in, and how many rounds its file holds
HIGH_ONE = 'D5 . C5 . . Bb4 . A4 . . G4 . .'
ROUNDS = {3: 16, 5: 8, 7: 6, 11: 4, 13: 4}
GUARD, RUN = TRACKS[::-1], (RUNS[2], RUNS[1], RUNS[0], RUNS[3], HIGH_ONE)
KNIGHTS = {**{f'guard{i}': (cycle, 4 - i, level) for i, (cycle, level) in enumerate(zip(GUARD, (-27.3, -27.3, -26.8, -27.8)), 1)},
           **{f'run{i}': (cycle, tone, level) for i, (cycle, tone, level) in enumerate(zip(RUN, (2, 1, 0, 3, 0), (-26.1, -27.0, -28.0, -25.3, -27.5)), 1)}}
PANS = {'guard1': 0.3, 'guard2': -0.3, 'guard3': 0.62, 'guard4': -0.62, 'run1': -0.3, 'run2': 0.62, 'run3': -0.62, 'run4': 0.3, 'run5': 0.0}
CLAP = 'clap, while they run'


def length_of(name):
    """The file's, in sixteenths."""
    steps = len(KNIGHTS[name][0].split())
    return steps * ROUNDS[steps]


def goes_round(name):
    cycle, tone, level = KNIGHTS[name]
    steps = cycle.split()
    notes = [Note(s / 4, 0.16, pitch(steps[s % len(steps)]), 0.62 + (0.12 if s % len(steps) == 0 else 0)) for s in range(3 * length_of(name)) if steps[s % len(steps)] != '.']
    return Part(name, name, made.pulse(shut=(420, 360, 300, 260)[tone], wide=(1500, 1300, 1200, 1000)[tone], close_ms=70, release=0.05, cents=6), notes, level, pan=PANS[name], space=-9, tone={'highpass': 150, 'lowpass': 4800}, figure=True)


CLAPS = Plan.steps(G, 1, 6, ['.... a... .... a...'], drum('D3', BARS), velocity=0.42)
TRACKED = Score(id='mus.grandmaster', clock=Clock(bpm=100, bars=14), key='D minor', stems=(*KNIGHTS, 'hunt'), chords={}, space=FIGHT.space, loudness=-20, seed=10_300, claims=[], answers={},
                parts=[goes_round(name) for name in KNIGHTS] + [Part(CLAP, 'hunt', made.seeds(low=500, high=3400, ms=80), CLAPS, -37.0, space=-8, pitched=False)])


# ---------------------------------------------------------------- the files
def played(seed, name):
    """One part of the score of `seed`, in a process of its own: none depends on another."""
    score = {s.seed: s for s in (FIGHT, TRACKED)}[seed]
    impulse = circle.space(score.clock.rate, seed=score.seed, **score.space)
    return play({p.name: p for p in score.parts}[name], score, impulse).astype(np.float32)


def sounded(score):
    """Each stem, and each part alone. The levels of the parts are those of the kept sketch, so nothing is levelled again as a whole."""
    names = [p.name for p in score.parts]
    with ProcessPoolExecutor(max_workers=6) as workers:
        alone = dict(zip(names, workers.map(played, [score.seed] * len(names), names)))
    return {name: circle.centre_lows(sum(alone[p.name] for p in score.parts if p.stem == name), score.clock.rate) for name in score.stems}, alone


def once(sound, clock, first, last, fade):
    cut = sound[clock.at(beat(first)) : clock.at(beat(last + 1))].copy()
    opening, fades = clock.rate // 1000, clock.at(fade) if fade else clock.rate // 200
    cut[:opening] *= np.linspace(0, 1, opening)[:, None]
    cut[-fades:] *= np.cos(np.linspace(0, np.pi / 2, fades))[:, None] ** 2
    return cut


def loop(sound, clock, start, end):
    """From beat `start` to beat `end`, its end going over into what stood before its start."""
    a, b, join = clock.at(start), clock.at(end), round(JOIN * clock.rate)
    cut, over = sound[a:b].copy(), np.linspace(0, 1, join)[:, None]
    cut[-join:] = cut[-join:] * (1 - over) + sound[a - join : a] * over
    return cut


def files():
    """Every file's sound, how many beats it lasts, and the parts alone as they are in the whole piece."""
    (stems, alone), (tracks, _) = sounded(FIGHT), sounded(TRACKED)
    clock, made_of = FIGHT.clock, {}
    for name, (first, last) in ONCE.items():
        made_of[name] = once(stems['ground'], clock, first, last, 6 if name == 'end' else 0), (last + 1 - first) * 4
    for name, (stem, span) in LOOPS.items():
        made_of[name] = loop(stems[stem], clock, beat(passes(span)[1]), beat(span[1] + 1)), pass_of(span) * 4
    for name in KNIGHTS:
        made_of[name] = loop(tracks[name], TRACKED.clock, length_of(name) / 4, length_of(name) / 2), length_of(name) / 4
    made_of['hunt'] = loop(tracks['hunt'], TRACKED.clock, 8, 16), 8
    return made_of, alone


LISTEN_FOR = {
    'intro': 'He comes, alone.', 'guarded': 'Behind his shield: can it go round for a minute?', 'breaks': 'The shield breaks: is one bar without his riff enough to tell it?', 'hunted': 'The beat of the second phase.',
    'bare': 'He stands bare.', 'learned': 'He is back, having learned: is it heard that it goes up now?', 'gathers': 'He gathers the whole board.', 'last': 'The beat of the last phase.', 'king': 'The king in his last phase.',
    'end': 'He falls.', 'hunt': 'The clap while Knights run for him.'} | {name: 'One Knight: is it heard that he is gone?' for name in KNIGHTS}
LEADS = {'CUT TAIL': 'it leads over: what follows begins on the beat where it ends'}

if __name__ == '__main__':
    take = asked('M9')
    report(FIGHT)
    if take:
        sounds, _ = files()
        take.save({f'{FIGHT.id}.{name}.wav': pcm(sound, [FIGHT.seed, i]) for i, (name, (sound, _)) in enumerate(sounds.items())}, FIGHT.clock.rate)
        for name, (_, beats) in sounds.items():
            told = {'category': 'music', 'set': FIGHT.id, 'stem': name, 'bars': beats / 4, 'bpm': FIGHT.clock.bpm, 'key': FIGHT.key, 'source': 'recipes/M9/grandmaster.py',
                    'licence': 'PolyForm-Noncommercial-1.0.0' if name in KNIGHTS or name in ('hunt', 'guarded', 'breaks', 'hunted', 'last') else 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)',
                    'listen_for': LISTEN_FOR[name], 'kind': 'one-shot' if name in ONCE else 'loop', 'heard': 'r' if name in ONCE else 'always'}
            enter(take, FIGHT, f'{FIGHT.id}.{name}', told | ({'standing': LEADS} if name in ('intro', 'breaks', 'gathers') else {'standing': {'FAINT': 'a clap alone, as soft over the beat as in the kept sketch'}} if name == 'hunt' else {}))
