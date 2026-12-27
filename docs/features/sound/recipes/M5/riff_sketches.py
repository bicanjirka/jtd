"""Four sketches for the game's main theme, after four that built up slowly (`night_sketches.py`). The owner
wants a theme that catches in its first seconds, since a player soon clicks on a level: a majestic start with the riff itself, as the theme of Ori
and the Blind Forest has, where only the layers build up. A psychill bass throughout, acid riffs, perhaps in the tune too, no bubbles, and a way
into the levels' music.

WHAT ALL FOUR DO
  The kept tune begins on the first beat, cello and strings in octaves over a deep hit, with the bass line of `pulse` already running. What builds
  up is only what goes on around it. The acid line answers in the tune's first long note, about ten seconds in, and later plays the tune itself. Its main
  riff is the tune's first two bars in one: D A G A B A E. No drops and no bubbles.
  They stay on D and in the modes of both finished levels, and both of those begin on a D: a click cuts nothing that has to be resolved.

THE FOUR
  rise    100 BPM, 40 bars. The cello's piece: acid answers it, takes the tune over in the middle, then both play together.
  acid    105 BPM, 40 bars. A duet: the acid riff is there from the first second, under the cello. The middle trips into threes, which the owner
          liked in `bubbles`.
  surge   120 BPM, 48 bars: twice the pace of both levels, so that every second beat is one of theirs. A slow beat at first, and from the
          middle on a straight one that makes it twice as fast.
  herald  108 BPM, 40 bars. The owner named the main title of Deus Ex as another good theme. What can be learned from it without taking a note: its
          line has one sharp rhythm and says it again at once, and a drum marches under it. So here the kept tune's first seven notes stand in a
          rhythm of their own, long, short, long, twice within nine seconds, the second time climbing on. Its second half is as it was.
"""

import re
from dataclasses import replace

from recipes.M5.night_sketches import ANSWERS, NOTES, Chopped, Echoing, Plan, drum, last_of, said
from recipes.M5.theme_sketches import MOTIF, TUNE
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, line, pitch, swell
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Once, Part, Score, asked, publish

LOUDNESS = -21.6

# Acid, a bar each: a note, ' for an accent, ~ for a slide into the next. Twelve steps are a bar in threes.
RIFFS = {
    'tune': "D3' . A3~ A3 . A3 G3~ A3 B3' . B3~ A3 . E3' . .",
    'home': "D3' . D3 D3~ D4 . A3' . D3 . C4~ A3 G3' . A3 .",
    'low': "D3 D3' . F3~ E3 . D3 . C3' . D3 . A3~ G3 E3 .",
    'fill': "D3 . D3' E3~ F3 G3~ A3 . C4' A3~ G3 . E3 D3' C3 D3",
    'reply': ". . . . D3' . A3~ G3 A3 . B3'~ D4 . A3~ G3 E3",
    'close': "D3' . A3~ A3 . G3 A3~ G3 E3' . G3~ E3 . D3~ C3 D3",
    'Bb': "Bb2' . Bb2 D3~ F3 . D3' . A3~ F3 . D3 F3' . D3 .",
    'C': "C3' . C3 E3~ G3 . E3' . D4~ C4 . G3 E3' . G3 .",
    'A': "A2' . A2 C3~ E3 . A3' . G3~ E3 . D3 C3' . E3 .",
    'three': "D3' . A3 A3~ G3 . A3' . B3~ A3 . E3",
    'three2': "D3' . D4~ C4 A3 . G3' . A3~ G3 E3 .",
    'three3': "D3' D3 A3~ G3' A3 B3~ D4' A3 G3~ E3' D3 C3",
}
SECOND_HALF = 'home Bb C A Bb C tune A'


def riffs(first, names, loud=0.6):
    """The named bars of acid from bar `first` on; `.` is a silent one."""
    notes = []
    for bar, name in enumerate(names.split(), first):
        steps = RIFFS[name].split() if name != '.' else []
        for i, step in enumerate(steps):
            if step != '.':
                size = 4 / len(steps)
                length = size if '~' in step else size * 0.62
                notes.append(Note((bar - 1) * 4 + i * size, length, pitch(re.sub("['~]", '', step)), loud + (0.25 if "'" in step else 0)))
    return notes


def says(first, last, at, up=-12, loud=0.6, steps='x.xx.xx.x.xx.xx.', tune=TUNE):
    """The tune's bars on the acid line: each note struck again and again in sixteenths, the last sliding into the next."""
    notes = []
    for n in said(first, last, at, up, tune):
        count = round(n.length * 4)
        for i in range(count):
            place = round(n.start * 4) + i
            if i == 0 or i == count - 1 or steps[place % 16] == 'x':
                notes.append(Note(n.start + i / 4, 0.25 if i == count - 1 else 0.16, n.pitch, loud + (0.25 if i == 0 or place % 16 in (6, 12) else 0)))
    return notes


def octaves(notes, up=12):
    return [replace(n, pitch=n.pitch + up) for n in notes]


ROLL = ['.000 .000 .000 .000', '.000 .000 .000 .002']
FOUR = ['a... 0... a... 0...']
HALF = ['a... .... ..0. ....', 'a... ...0 ..0. ....']
BACK = ['.... a... .... a...', '.... a... .... a..0']
HATS = ['..a. ..a. ..a. ..a0', '..a. 0.a. ..a. ..a.']


def cello(tune, curve):
    return Part('cello', 'bed', Echoing(17, 42, curve, wet=0.3), tune, -22.5, pan=0.05, space=-8, lean_ms=-80, tone={'highpass': 60}, lead=True)


def strings(tune, curve, level):
    return Part('high strings', 'bed', Sampled(21, 49, curve), octaves(tune), level, pan=-0.12, space=-6, lean_ms=-130, tone={'highpass': 200}, doubles=('cello',))


def section(*starts):
    """The first line again on many cellos, so that it stands large at once."""
    return Part('cello section', 'bed', Sampled(41, 49, tuple(p for at in starts for p in ((at, 0.92), (at + 2, 0.9), (at + 3.5, 0.55), (at + 4, 0.5)))), last_of([said(1, 4, at) for at in starts]), -26, pan=-0.05, space=-7, lean_ms=-140, tone={'highpass': 60}, doubles=('cello',))


def bass(plan, curve, level=-24.5, wide=1500):
    return Part('rolling bass', 'bed', made.acid(95, wide, q=2.2, ms=85, release=0.03, drive=1.2), swell(plan.steps(1, plan.bars, ROLL, plan.low, gate=0.8, velocity=0.62), curve), level, space=-24,
                tone={'highpass': 38}, figure=True)


def hits(plan, bars):
    return Part('deep hit', 'bed', made.boom(ring=2.6, drop=0.9, knock=0.3), [Note((b - 1) * 4, 4, plan.low[b][0], 0.9) for b in bars], -30, space=-6, tone={'highpass': 30}, pitched=False)


def drums(plan, kick, back, hats):
    bars, on = plan.bars, lambda spans, written, name, loud: sorted((n for a, b, l in spans for n in plan.steps(a, b, written, drum(name, bars), velocity=loud * l)), key=lambda n: n.start)
    return [
        Part('kick', 'bed', made.boom(ring=0.26, drop=1.9, knock=0.3), sorted((n for a, b, w in kick for n in plan.steps(a, b, w, drum('A1', bars), velocity=0.66)), key=lambda n: n.start), -26, space=-26,
             tone={'highpass': 36}, pitched=False),
        Part('hand', 'bed', made.skin(ring=0.2, slap=0.9), on(back, BACK, 'D3', 0.45), -32, space=-7, tone={'highpass': 170}, pitched=False),
        Part('hats', 'bed', made.hat(), on(hats, HATS, 'D3', 0.42), -38.5, pan=0.25, space=-14, pitched=False),
    ]


def pads(plan, curve, level=-30):
    return Part('pad', 'bed', made.pad(bright=950, attack=0.5, release=1.6, cents=8, drift=0.6), swell(plan.pad(1, plan.bars), curve), level, space=-6, tone={'highpass': 170})


def wind(*spans):
    return Part('wind', 'bed', made.sweep(260, 5200, hollow=0.8), [Note((bar - 1) * 4, bars * 4, 60, loud) for bar, bars, loud in spans], -37, space=-6, pitched=False)


SONG = '1 2 3 4 5 6 7 8  9 10 11 12 13 14 15 16'
# ---------------------------------------------------------------- rise
R = Plan(f'{SONG}  1 2 3 4 5 6 7 8  {SONG}')
R_TUNE = last_of([said(1, 16, 1), said(1, 8, 25), said(9, 16, 33)])
SWELL = ((1, 1), (3, 0.96), (4, 0.7), (5, 0.94), (7, 0.94), (8, 0.62), (9, 0.84), (13, 0.96), (16, 0.7), (24, 0.9), (25, 1), (28, 0.72), (31, 0.94), (32, 0.7), (37, 1), (40, 0.8), (41, 1))
RISE = [
    hits(R, (1, 9, 17, 25, 33)),
    cello(R_TUNE, SWELL),
    section(1, 25),
    strings(last_of([said(1, 4, 1), said(9, 16, 9), said(1, 8, 25), said(9, 16, 33)]), ((1, 0.95), (4, 0.6), (9, 0.6), (13, 0.8), (17, 0.7), (24, 0.8), (25, 0.95), (33, 0.8), (37, 0.95), (41, 0.95)), -25.5),
    bass(R, ((1, 0.8), (5, 0.9), (9, 1), (41, 1))),
    pads(R, ((1, 0.9), (5, 0.7), (9, 0.9), (17, 0.5), (25, 0.8), (33, 1), (41, 0.9))),
    *drums(R, [(5, 16, FOUR), (17, 18, HALF), (19, 23, FOUR), (25, 40, FOUR)], [(9, 16, 1), (19, 23, 1), (25, 40, 1)], [(7, 16, 0.85), (21, 40, 1)]),
    Part('acid', 'bed', made.Acid(((1, 0.42), (5, 0.55), (9, 0.3), (16, 0.55), (17, 0.3), (23, 0.85), (25, 0.45), (33, 0.5), (39, 0.9), (41, 0.5)), decibels=((1, 0), (16.8, 0), (17, 3.5), (24.8, 3.5), (25, 0), (41, 0))),
         riffs(4, 'reply') + riffs(8, 'fill') + riffs(12, 'A', 0.5) + riffs(16, 'reply') + says(1, 8, 17) + riffs(28, 'reply') + riffs(32, 'fill') + riffs(33, SECOND_HALF, 0.55), -26.5, pan=-0.12, space=-12,
         tone={'highpass': 110}, figure=True),
    Part('chopped cello', 'bed', Chopped(17, 42, ((1, 0.6), (17, 0.6), (24, 0.9), (25, 0.6), (41, 0.6))), [Note((b - 1) * 4, 4, p, 0.66) for b in range(17, 25) for p in R.high[b][:2]], -28.5, pan=0.2, space=-8, tone={'highpass': 90}, figure=True),
    wind((7, 2, 0.5), (15, 2, 0.6), (23, 2, 0.8), (39, 2, 0.6)),
]

# ---------------------------------------------------------------- acid
A = Plan(f'{SONG}  1 1 1 1 1 1 1 1  1 2 3 4 5 6 7 8  9 10 11 12 13 14 15 16')
ACID = [
    hits(A, (1, 9, 17, 25, 33)),
    cello(R_TUNE, SWELL),
    section(1, 25),
    strings(last_of([said(1, 4, 1), said(9, 16, 9), said(9, 16, 33)]), ((1, 0.95), (4, 0.6), (9, 0.6), (13, 0.8), (17, 0.6), (33, 0.8), (37, 0.95), (41, 0.95)), -26.5),
    bass(A, ((1, 0.8), (5, 0.9), (9, 1), (17, 0.85), (25, 1), (41, 1))),
    pads(A, ((1, 0.8), (9, 0.8), (17, 0.4), (25, 0.8), (33, 1), (41, 0.8)), -31),
    *drums(A, [(3, 16, FOUR), (17, 23, FOUR), (25, 40, FOUR)], [(9, 16, 1), (25, 40, 1)], [(5, 16, 0.85), (25, 40, 1)]),
    Part('hand drum in threes', 'bed', made.skin(ring=0.3, glide=0.5, slap=0.5), A.steps(17, 24, ['a.0 .0. a.0 .00', 'a.0 .0. a00 a00'], drum('A2', 40), velocity=0.52, grid=12), -30, pan=0.12, space=-10, tone={'highpass': 70}, pitched=False),
    Part('acid', 'bed', made.Acid(((1, 0.34), (5, 0.42), (8, 0.62), (9, 0.36), (16, 0.6), (17, 0.35), (24, 0.95), (25, 0.45), (33, 0.55), (39, 0.92), (41, 0.4)), q=9, decibels=((1, 0), (16.8, 0), (17, 3), (24.8, 3), (25, 1), (32.8, 1), (33, 0), (41, 0))),
         riffs(1, 'tune home tune reply tune home tune fill', 0.55) + riffs(9, SECOND_HALF, 0.55) + riffs(17, 'three three2 three three3 three three2 three3 three3', 0.62) + says(1, 8, 25, loud=0.58) + riffs(33, SECOND_HALF, 0.6),
         -25.5, pan=-0.12, space=-13, tone={'highpass': 110}, figure=True),
    wind((7, 2, 0.5), (15, 2, 0.6), (21, 4, 0.8), (39, 2, 0.6)),
]

# ---------------------------------------------------------------- surge
S = Plan(f'{SONG}  1 2 3 4 5 6 7 8  1 1 1 1 1 1 1 1  {SONG}')
S_TUNE = last_of([said(1, 16, 1), said(1, 16, 33)])
S_SWELL = ((1, 1), (3, 0.96), (4, 0.7), (5, 0.94), (8, 0.62), (9, 0.84), (13, 0.96), (16, 0.7), (32, 0.9), (33, 1), (36, 0.72), (39, 0.94), (41, 0.9), (45, 1), (48, 0.8), (49, 1))
SURGE = [
    hits(S, (1, 9, 17, 25, 33, 41)),
    cello(S_TUNE, S_SWELL),
    section(1, 33),
    strings(last_of([said(1, 16, 1), said(1, 16, 33)]), ((1, 0.95), (4, 0.6), (9, 0.65), (13, 0.85), (17, 0.6), (32, 0.8), (33, 0.95), (45, 0.98), (49, 0.95)), -25.5),
    bass(S, ((1, 0.78), (9, 0.9), (17, 1), (49, 1)), -25, 1300),
    pads(S, ((1, 1), (17, 0.6), (25, 0.5), (33, 0.9), (41, 1), (49, 1)), -29.5),
    *drums(S, [(1, 16, HALF), (17, 24, FOUR), (25, 28, HALF), (29, 31, FOUR), (33, 48, FOUR)], [(5, 16, 0.8), (17, 24, 1), (33, 48, 1)], [(9, 24, 0.85), (29, 48, 1)]),
    Part('voices', 'bed', Sampled(17, 52, ((1, 0.5), (9, 0.6), (17, 0.4), (33, 0.7), (45, 0.9), (49, 0.5))), S.pad(1, 16, 0.55) + S.pad(33, 48, 0.6), -31, space=-4, lean_ms=-170, tone={'highpass': 160, 'lowpass': 5000}, doubles=('pad',)),
    Part('acid', 'bed', made.Acid(((1, 0.45), (9, 0.3), (17, 0.32), (24, 0.8), (25, 0.3), (32, 0.98), (33, 0.42), (41, 0.55), (47, 0.95), (49, 0.45)), q=8.5, ms=170, decibels=((1, 0), (16.8, 0), (17, 3.5), (32.8, 3.5), (33, 0), (49, 0))),
         riffs(4, 'reply') + riffs(8, 'fill') + riffs(16, 'reply') + says(1, 8, 17) + riffs(25, 'tune home tune low tune home fill fill', 0.62) + riffs(36, 'reply') + riffs(40, 'fill') + riffs(41, SECOND_HALF, 0.55), -26.5, pan=-0.12,
         space=-12, tone={'highpass': 110}, figure=True),
    wind((7, 2, 0.45), (15, 2, 0.6), (29, 4, 0.85), (47, 2, 0.6)),
]


# ---------------------------------------------------------------- herald
CALL = line("""mf D4:1.5 A4:1 G4:.5 A4:1 | B4:1.5 A4:.5 E4:2 | D4:1.5 A4:1 G4:.5 A4:1 | C5:1.5 B4:.5 A4:2 |
    F4:1.5 E4:1 D4:.5 C4:1 | E4:3 r:1 | G4:1.5 F4:1 E4:.5 D4:1 | E4:3 r:1""")
CALLED = '1 2 1 6 3 4 7 8'
H = Plan(f'{CALLED}  9 10 11 12 13 14 15 16  {CALLED}  {CALLED}  9 10 11 12 13 14 15 16')


def called(bar):
    return [replace(n, start=n.start + (bar - 1) * 4, pitch=n.pitch - 12) for n in CALL]


def struck(notes, loud=0.6):
    """The line on the acid machine, struck in sixteenths as in `says`."""
    beaten = []
    for n in notes:
        count = round(n.length * 4)
        for i in range(count):
            place = round(n.start * 4) + i
            if i in (0, count - 1) or place % 4 != 1:
                beaten.append(Note(n.start + i / 4, 0.25 if i == count - 1 else 0.16, n.pitch, loud + (0.25 if i == 0 else 0)))
    return beaten


H_TUNE = last_of([called(1), said(9, 16, 9), called(25), said(9, 16, 33)])
MARCH = ['a... ..0. a... 0.0.', 'a... ..0. a... ..00']
HERALD = [
    hits(H, (1, 9, 17, 25, 33)),
    cello(H_TUNE, SWELL),
    Part('cello section', 'bed', Sampled(41, 49, ((1, 0.95), (8, 0.7), (9, 0.5), (24, 0.8), (25, 0.95), (32, 0.7), (33, 0.5), (40, 0.8), (41, 0.95))), last_of([called(1), called(25)]), -25.5, pan=-0.05, space=-7, lean_ms=-140,
         tone={'highpass': 60}, doubles=('cello',)),
    strings(last_of([called(1), said(9, 16, 9), called(25), said(9, 16, 33)]), ((1, 0.85), (3, 0.95), (5, 0.7), (9, 0.6), (13, 0.8), (17, 0.7), (24, 0.8), (25, 0.95), (33, 0.8), (37, 0.95), (41, 0.85)), -26),
    bass(H, ((1, 0.8), (5, 0.9), (9, 1), (41, 1))),
    pads(H, ((1, 0.9), (5, 0.7), (9, 0.9), (17, 0.5), (25, 0.8), (33, 1), (41, 0.9))),
    Part('marching drum', 'bed', Sampled(0, 116), sorted(H.steps(1, 16, MARCH, drum('A1', 40), velocity=0.5) + H.steps(25, 40, MARCH, drum('A1', 40), velocity=0.58), key=lambda n: n.start), -29, space=-10,
         tone={'highpass': 45}, pitched=False),
    *drums(H, [(5, 16, FOUR), (17, 23, FOUR), (25, 40, FOUR)], [(9, 23, 1), (25, 40, 1)], [(5, 16, 0.85), (17, 23, 1), (25, 40, 1)]),
    Part('acid', 'bed', made.Acid(((1, 0.42), (6, 0.6), (9, 0.3), (16, 0.6), (17, 0.28), (23.5, 0.95), (25, 0.45), (33, 0.5), (39, 0.92), (41, 0.45)), decibels=((1, 0), (16.8, 0), (17, 3.5), (24.8, 3.5), (25, 0), (41, 0))),
         riffs(6, 'reply') + riffs(8, 'fill') + riffs(12, 'A', 0.5) + riffs(16, 'fill') + struck(called(17)) + riffs(30, 'reply') + riffs(32, 'fill') + riffs(33, SECOND_HALF, 0.55), -26.5, pan=-0.12, space=-12,
         tone={'highpass': 110}, figure=True),
    wind((7, 2, 0.5), (15, 2, 0.6), (23, 2, 0.85), (39, 2, 0.6)),
]


def at_once(score):
    tune = next(p.notes for p in score.parts if p.lead)
    return tune[0].start == 0 and [(n.start, n.pitch + 12) for n in tune[: len(TUNE)]] == [(n.start, n.pitch) for n in TUNE] and motif(tune, MOTIF)[0] == 1


def twice_at_once(score):
    tune = next(p.notes for p in score.parts if p.lead)
    return tune[0].start == 0 and motif(tune, MOTIF)[0] == 1 and [n.pitch for n in tune[:4]] == [n.pitch for n in tune[7:11]] and tune[7].start == 8


def answers_soon(score):
    return min(n.start for p in score.parts if p.name == 'acid' for n in p.notes) * 60 / score.clock.bpm < 12


AT_ONCE = ('the cello says the kept tune from the first beat on, whole', at_once)
TWICE = ('the cello says its first line twice at once, from the first beat on', twice_at_once)
REST = [NOTES, ('the bass line runs in every bar', lambda s: {int(n.start // 4) for p in s.parts if p.name == 'rolling bass' for n in p.notes} == set(range(s.clock.bars))),
        ('the acid line is heard within twelve seconds', answers_soon)]


def sketch(number, bpm, plan, parts, claim=AT_ONCE):
    return Score(id=f'mus.menu.riff.{number}', clock=Clock(bpm=bpm, bars=plan.bars), key='D', stems=('bed',), chords=plan.chords, parts=parts,
                 space={'seconds': 2.8, 'dark_hz': 2400}, loudness=LOUDNESS, seed=9700 + number,
                 claims=[claim, *REST], answers=ANSWERS | {'outside': 'the acid line keeps to its own riff over the pad, as such a machine does, and slides through what lies between'})


SCORES = {'rise': sketch(1, 100, R, RISE), 'acid': sketch(2, 105, A, ACID), 'surge': sketch(3, 120, S, SURGE), 'herald': sketch(4, 108, H, HERALD, TWICE)}


def bridge(number, bpm):
    """What leads out of the theme, from the beat after the click: one bar at the theme's pace, on whose end the level's own music begins. The
    beat falls silent at once, the acid line closes on its way down, and the cello's last note, E, is taken up by the D both levels begin on. Its
    hit and its held D ring on under the level's first bars. It stands no louder than the theme and the level do in their bars beside it."""
    plan = Plan('1 1 1 1 1 1 1 1 1')
    parts = [
        Part('cello', 'bed', Echoing(17, 42, ((1, 0.85), (1.5, 0.95), (2, 0.5), (10, 0.5)), wet=0.4), [Note(0, 1, pitch('A3'), 0.7), Note(1, 1, pitch('G3'), 0.66), Note(2, 2, pitch('E3'), 0.62)], -23, pan=0.05, space=-5,
             lean_ms=-60, tone={'highpass': 60}, lead=True),
        Part('deep hit', 'bed', made.boom(ring=2.6, drop=0.9, knock=0.3), [Note(0, 4, pitch('D2'), 0.9)], -27, space=-5, tone={'highpass': 30}, pitched=False),
        Part('acid', 'bed', made.Acid(((1, 0.62), (2, 0), (10, 0)), decibels=((1, 0), (2, -9), (10, -9)), wet=0.42), riffs(1, 'close'), -29, pan=-0.12, space=-9, tone={'highpass': 110}, figure=True),
        Part('pad', 'bed', made.pad(bright=700, attack=0.8, release=3.5, cents=7), [Note(0, 7, pitch(p), 0.6) for p in ('D3', 'A3', 'E4')], -30, space=-5, tone={'highpass': 110}, figure=True),
        Part('wind', 'bed', made.sweep(300, 3800, hollow=0.7), [Note(0, 4, 60, 0.6)], -33, space=-5, pitched=False),
    ]
    return Score(id=f'mus.menu.riff.{number}.out', clock=Clock(bpm=bpm, bars=9), key='D', stems=('bed',), chords=plan.chords, parts=parts, space={'seconds': 3.4, 'dark_hz': 2200}, loudness=LOUDNESS - 4,
                 seed=9720 + number, claims=[NOTES], answers=ANSWERS, once=Once(beats=20, fade=6))


LISTEN_FOR = {
    'rise': 'Does the first line catch at once? Is the acid that takes the tune over at 0:38 the theme still?',
    'acid': 'The acid riff runs under the cello from the start: a duet, or a fight? Do the threes at 0:37 get faster as you liked?',
    'herald': 'The same notes in a sharper rhythm, said twice at once: does it stick better than the other three, and is it still your melody?',
    'surge': 'The fastest and the largest. Is it majestic, or too much for a menu?',
}

if __name__ == '__main__':
    import os

    take, only = asked('M5'), os.environ.get('ONLY', '').split()
    for key, score in SCORES.items():
        if only and key not in only:
            continue
        report(score)
        if take:
            publish(score, take, {'bed': {'category': 'music', 'source': 'recipes/M5/riff_sketches.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)',
                                          'listen_for': LISTEN_FOR[key]}})
        out = bridge(int(score.id[-1]), score.clock.bpm)
        report(out)
        if take:
            publish(out, take, {'bed': {'category': 'music', 'source': 'recipes/M5/riff_sketches.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)',
                                        'listen_for': 'Out of the theme into a level: is it one piece of music?'}})
