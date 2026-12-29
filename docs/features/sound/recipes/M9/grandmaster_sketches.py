"""Three sketches for the Grandmaster's fight, D minor at 100 BPM, where a bar is as long as the game stands still for his last phase, 2.4 s.

THE THEME
  The village's Queen's Song (`../M8/queens_song.py`) begins D F G A. He marches on the queen, and his theme is that call upside down: D Bb A G. In four bars
  it falls by a twelfth, turns and ends open. As he comes back "having learned how you fight" it stands the right way up: D F G A.

THE FORM, the same in all three and in the film they are laid under (`GrandmasterInStep` of the preview)
  bars   1-4   he comes, alone: the theme              24-26  he is back: the theme the other way up
         5-16  his Knights: four voices come in,       27     the game stands still; he breaks out at its third beat
               a bar apart, and go one by one          28-31  his last phase, until he leaves in the middle of 31
         17-19 the shield is broken: he alone          32-35  he is away again
         20-23 he is away, three Knights run           36-38  he is back for the last time;  39-43  he falls: the theme stops a note short of its end
  A voice is a Knight: it sounds while that Knight lives. The cello is the king, and is silent while he is off the board.

THE THREE
  fugue    Strict counterpoint. The theme's four bars fit over each other on any chord, so the voices that enter a bar apart are at every moment in all four of
           them, and each bar the theme's head begins in another voice. A slow march under it; the last phase has a full beat, a rolling bass and an acid line.
  bare     The same notes with as little as will carry them: plucked voices, one low stroke a bar, no beat before the last phase.
  machine  No counterpoint but a calculation: cold slow techno on one chord. Each Knight is a track that goes round in a number of steps of its own, 3, 5, 7 and 11, and the king
           is a dark acid line, which has the theme's four notes for its riff.
"""

from dataclasses import replace

from recipes.M2.sketches import chords
from recipes.M5.night_sketches import Echoing, Plan, drum, last_of
from recipes.M6.monolith_sketches import tuned
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, held, line, pitch
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Once, Part, Score, asked, publish

LOUDNESS = -20.0
COMES, GUARDED, BARE, AWAY, LEARNED, STILL, LAST, AWAY_AGAIN, BACK = (1, 4), (5, 16), (17, 19), (20, 23), (24, 26), 27, (28, 31), (32, 35), (36, 38)
FALLS, ENDS, BARS = 39, 43, 47
LEAVES = 30 * 4 + 2


def beat(bar):
    return (bar - 1) * 4


# ---------------------------------------------------------------- the harmony, and the theme as steps of each chord's scale
SCALES = {'D': (0, 2, 3, 5, 7, 8, 10), 'Bb': (0, 2, 4, 5, 7, 9, 11), 'G': (0, 2, 3, 5, 7, 8, 10), 'A': (0, 1, 4, 5, 7, 8, 10), 'F': (0, 2, 4, 5, 7, 9, 10), 'Eb': (0, 2, 4, 6, 7, 9, 11)}
TONES = {'D': 'D F A', 'Bb': 'Bb D F A', 'G': 'G Bb D F', 'A': 'A C# E G', 'F': 'F A C Eb', 'Eb': 'Eb G Bb D'}
ROOT = {'D': 'D2', 'Bb': 'Bb1', 'G': 'G1', 'A': 'A1', 'F': 'F1', 'Eb': 'Eb2'}
ROOTS = ('D Bb G A  D F Eb A  D Bb G A  D Bb G A  D Bb A  D F Eb A  D Bb G  A  D Bb G A  D F Eb A  D Bb A' + '  D' * 9).split()

HEAD = ((0, 1.5, 8), (1.5, 0.5, 6), (2, 1.5, 5), (3.5, 0.5, 4))
SINKS = ((0, 1, 5), (1, 1, 4), (2, 1, 3), (3, 0.5, 2), (3.5, 0.5, 1))
TURNS = tuple((i / 2, 0.5, degree) for i, degree in enumerate((3, 2, 1, 2, 3, 4, 5, 6)))
LEAPS = ((0.5, 0.5, 5), (1, 0.5, 8), (2.5, 0.5, 5), (3, 0.5, 7))
THEME = (HEAD, SINKS, TURNS, LEAPS)
CHASE = ((0, 0.75, 8), (0.75, 0.25, 6), (1, 0.75, 5), (1.75, 0.25, 4), (2, 0.5, 3), (2.5, 0.5, 1), (3, 1, 5))


def step(bar, degree, octave=0):
    root = ROOTS[bar - 1]
    higher, tone = divmod(degree - 1, 7)
    return pitch(ROOT[root]) + 12 * (higher + octave) + SCALES[root][tone]


def placed(bar, figure, centre, lowest=0):
    """How many octaves up `figure` lies so that it is nearest to `centre`, no note of it under `lowest`."""
    mean = sum(step(bar, degree) for _, _, degree in figure) / len(figure)
    octave = round((centre - mean) / 12)
    while min(step(bar, degree, octave) for _, _, degree in figure) < lowest:
        octave += 1
    return octave


def voice(first, last, enters, centre, loud=0.6, short=0.86, lowest=0):
    """One voice of the round from bar `first` to `last`, whose theme began in bar `enters`."""
    notes = []
    for bar in range(first, last + 1):
        figure = THEME[(bar - enters) % 4]
        octave = placed(bar, figure, centre, lowest)
        accent = 0.14 if figure is HEAD else 0
        notes += [Note(beat(bar) + at, length * short, step(bar, degree, octave), loud + accent * (at == 0)) for at, length, degree in figure]
    return notes


def chased(first, last, late, centre, loud=0.62):
    """The theme's head at twice its pace, begun `late` beats into every bar: the voices run into each other."""
    notes = []
    for bar in range(first, last + 1):
        for at, length, degree in CHASE:
            start = beat(bar) + late + at
            if start < beat(last + 1):
                under = int(start // 4) + 1
                notes.append(Note(start, length * 0.85, step(under, degree, placed(under, HEAD, centre)), loud + 0.14 * (at == 0)))
    return notes


class Board(Plan):
    """What `Plan` gives, on this fight's harmony."""

    def __init__(self):
        self.bars = BARS
        self.chords = chords(' | '.join(TONES[root] for root in ROOTS))
        self.low = {b: [step(b, 1), step(b, 5) - (12 if step(b, 5) > pitch('Bb2') else 0), step(b, 1, 1), step(b, 5)] for b in range(1, BARS + 1)}
        self.high = {b: [step(b, d, placed(b, ((0, 1, 1), (0, 1, 3), (0, 1, 5)), 57)) for d in (1, 3, 5)] for b in range(1, BARS + 1)}


G = Board()
# How long each Knight's voice lasts: the four of his guard, then those he sends.
GUARD_UNTIL, SENT_UNTIL, SENT_AGAIN_UNTIL = (12, 13, 14, 16), (21, 22, 23), (33, 32, 34, 35)
CENTRES = (78, 64, 58, 53)
VOICES = [last_of([voice(5 + i, GUARD_UNTIL[i], 5 + i, centre),
                   chased(AWAY[0], SENT_UNTIL[i], i, centre) if i < 3 else [],
                   chased(AWAY_AGAIN[0], SENT_AGAIN_UNTIL[i], i, centre, 0.7)]) for i, centre in enumerate(CENTRES)]
NAMES = ('Knight ahead on the left', 'Knight ahead on the right', 'Knight behind on the left', 'Knight behind on the right')
SIDES = (-0.62, 0.62, -0.3, 0.3)

# ---------------------------------------------------------------- the king's cello
ALONE = 'D4:1.5 Bb3:.5 A3:1.5 G3:.5 | F3:1 Eb3:1 D3:1 C3:.5 Bb2:.5'
TURN = 'Bb2:.5 A2:.5 G2:.5 A2:.5 Bb2:.5 C3:.5 D3:.5 Eb3:.5'
KING = last_of([line(f'mf {ALONE} | {TURN} | C#3:1.5 E3:.5 A2:1.5 r:.5'),
                line(f'f {ALONE} | C#3:1.5 E3:.5 A2:1.5 r:.5', BARE[0]),
                line('f D3:1 F3:.5 G3:.5 A3:2 | Bb3:1 C4:1 D4:1 Eb4:.5 F4:.5 | D4:.5 Eb4:.5 D4:.5 C4:.5 Bb3:.5 A3:.5 G3:.5 F3:.5 | mp E3:2 ff A3:1.5 C#4:.5', LEARNED[0]),
                line(f'ff {ALONE} | {TURN} | C#3:1.5 E3:.5 r:2', LAST[0]),
                line(f'ff {ALONE} | C#3:.5 E3:.5 A3:.5 Bb3:.5 C#4:.5 D4:.5 E4:1', BACK[0])])
STOPS = line('mp D3:2 Bb2:1 A2:1 | G2:3 r:1 | p D2:4~ | D2:4 | r:4', FALLS)
GROUND = [Note(beat(b) + at, 1.9, step(b, degree, 1) if step(b, degree, 1) < pitch('F3') else step(b, degree), 0.5) for b in range(5, 17) for at, degree in ((0, 1), (2, 5))]
MIRROR = line('f D2:1 F2:.5 G2:.5 A2:2 | Bb2:1 C3:1 D3:1 Eb3:.5 F3:.5 | A2:.5 G2:.5 E2:.5 D2:.5 C#2:1 A2:1', BACK[0])
CELLO = ((1, 0.7), (2, 0.84), (4.8, 0.76), (5, 0.44), (16.9, 0.48), (17, 0.84), (20, 0.8), (24, 0.82), (26.9, 0.88), (27, 0.46), (27.4, 0.5), (27.5, 0.86), (28, 0.84), (38.9, 0.88), (39, 0.74), (41, 0.5), (44, 0.3), (48, 0.3))


def king(level, notes, wet=0.24, curve=CELLO):
    return Part('cello', 'fight', Echoing(17, 42, curve, wet=wet), last_of([KING, STOPS, *notes]), level, pan=0.03, space=-8, lean_ms=-75, tone={'highpass': 50}, lead=True)


def many(level, notes):
    return Part('low cellos', 'fight', Sampled(41, 49, ((1, 0.9), (48, 0.9))), last_of(notes), level, pan=-0.1, space=-9, lean_ms=-140, tone={'highpass': 48}, doubles=('cello',))


def darkness(level, bright=520):
    """It gathers in the standstill until he breaks out."""
    notes = held([Note(beat(b), 4, p, 0.5) for b in range(3, ENDS + 1) for p in G.high[b]])
    return Part('dark pad', 'fight', made.pad(bright=bright, attack=1.2, release=2.0, cents=9, drift=0.7), tuned(notes, ((1, 0.6), (5, 0.8), (17, 0.7), (24, 0.9), (27, 0.9), (27.5, 1.2), (28, 1), (39, 0.9), (43, 0.4))), level, space=-5, tone={'highpass': 115}, figure=True)


def knights(level, sound, tone, space=-11, lean=0):
    return [Part(name, 'fight', sound(i), VOICES[i], level + (0.5 if i == 0 else 0), pan=SIDES[i], space=space, lean_ms=lean, tone=tone, doubles=NAMES) for i, name in enumerate(NAMES)]


def strikes(at, level=-28, rooted=False):
    return Part('deep hit', 'fight', made.boom(ring=2.6, drop=0.8, knock=0.2), [Note(start, 5, step(int(start // 4) + 1, 1) if rooted else pitch('D2'), loud) for start, loud in at], level, space=-6, tone={'highpass': 28}, pitched=False)


BREAKS_OUT = beat(STILL) + 2
FOUR, ROLL = ['a... a... a... a...'], ['..00 ..00 ..00 ..00', '..00 ..00 ..00 ..01']
FULL = (LAST, AWAY_AGAIN, BACK)
BASS_VOICE = made.acid(88, 1700, q=1.8, ms=110, rise_ms=5, release=0.04, drive=1.8)


def beats(march):
    """The last phase's beat, the same in the fugue and, thinner, in the bare one; before it `march` if there is one."""
    on, kick, high = G.steps, drum('A1', BARS), drum('D3', BARS)
    roll = [Note(BREAKS_OUT + s, 0.25, pitch('A1'), v) for s, v in ((0, 0.6), (1, 0.44), (1.25, 0.5), (1.5, 0.56), (1.75, 0.62))]
    kicks, steps = [n for span in FULL for n in on(*span, FOUR, kick, velocity=0.62)] + roll, []
    if march:
        kicks += on(3, 4, ['a... .... a... ....'], kick, velocity=0.36) + on(5, 26, ['a... .... a... ....', 'a... .... a... ..0.'], kick, velocity=0.52)
        steps = on(5, 16, ['.... a... .... a...', '.... a... .... a.00'], high, velocity=0.4) + on(*AWAY, ['..0. a.0. ..0. a.00'], high, velocity=0.44) + on(*LEARNED, ['.... a... .... a.00'], high, velocity=0.44)
    steps += [n for span in FULL for n in on(*span, ['.... a... .... a...', '.... a... .... a.0.'], high, velocity=0.56)]
    hats = [n for span in FULL for n in on(*span, ['..a. ..a. ..a. ..a.'], high, velocity=0.42)]
    return [
        Part('kick', 'fight', made.boom(ring=0.4, drop=1.6, knock=0.35), sorted(kicks, key=lambda n: n.start), -22, space=-26, tone={'highpass': 35, 'lowpass': 3200}, pitched=False),
        Part('march', 'fight', made.seeds(low=260, high=1900, ms=130), sorted(steps, key=lambda n: n.start), -30, pan=0.06, space=-7, tone={'highpass': 130}, pitched=False),
        Part('off hat', 'fight', made.hat(ms=55, low=5000, high=10000), hats, -36, pan=0.16, space=-16, pitched=False),
        Part('breath', 'fight', made.sweep(200, 1800, hollow=0.9), [Note(beat(b), n, 60, v) for b, n, v in ((4, 4, 0.4), (19, 4, 0.5), (STILL, 2, 0.8), (35, 4, 0.7), (38, 4, 0.7))], -33, space=-5, pitched=False),
    ]


# Sixteenths on the theme's own head, as steps of the chord: a note, ' for an accent, ~ for a slide into the next.
GRIND = "8' . 1 8~ 6 . 5 . 4' . 5 . 3~ 2 1 ."
GRIND_UP = "1' . 1 3~ 4 . 5 . 5' . 8 . 6~ 5 1 ."
SEEPS = "1 . . . . . 5~ 6 . . 5 . . . 1 ."


def acid_steps(first, last, order, octave=0, loud=0.6):
    notes = []
    for bar in range(first, last + 1):
        for i, token in enumerate(order[(bar - first) % len(order)].split()):
            if token != '.':
                notes.append(Note(beat(bar) + i / 4, 0.25 if '~' in token else 0.16, step(bar, int(token.strip("'~")), octave), loud + (0.2 if "'" in token else 0)))
    return notes


ACID = acid_steps(*AWAY, [SEEPS], 0, 0.5) + acid_steps(*LEARNED, [GRIND_UP], 0, 0.54) + acid_steps(*LAST, [GRIND], 0) + acid_steps(*AWAY_AGAIN, [GRIND, SEEPS], 0) + acid_steps(*BACK, [GRIND, GRIND_UP], 1)
KNOB = ((1, 0.1), (20, 0.12), (23.9, 0.3), (24, 0.25), (27, 0.4), (28, 0.4), (31.9, 0.6), (32, 0.35), (35.9, 0.7), (36, 0.6), (38.9, 0.95), (39, 0.1), (48, 0.1))


def acid(level, notes):
    return Part('acid', 'fight', made.Acid(KNOB, shut=120, wide=1800, q=9, ms=220, drive=2.0, wet=0.3), sorted(notes, key=lambda n: n.start), level, pan=-0.16, space=-11, tone={'highpass': 95, 'lowpass': 4600}, figure=True)


# ---------------------------------------------------------------- fugue
UNDER = G.steps(5, 19, ['0... ..0. 0... ....', '0... ..0. 0... ..1.'], G.low, gate=1.8, velocity=0.62) + G.steps(*AWAY, ROLL, G.low, gate=0.84, velocity=0.6) \
    + G.steps(*LEARNED, ['0... ..0. 0... ..0.'], G.low, gate=1.8, velocity=0.64) + [n for span in FULL for n in G.steps(*span, ROLL, G.low, gate=0.84, velocity=0.6)]
FOLLOWS = voice(29, 30, 29, 45, 0.7, 0.96, 36) + [n for n in voice(31, 31, 29, 45, 0.7, 0.96, 36) if n.start < LEAVES]
FUGUE = [
    *beats(march=True), darkness(-31), king(-19, [GROUND]), many(-24, [FOLLOWS, MIRROR]), acid(-26, ACID),
    *knights(-21.5, lambda i: Sampled((31, 31, 41, 41)[i], 48, ((1, 0.8), (17, 0.8), (32, 0.95), (48, 0.95))), {'highpass': 110}, lean=-35),
    Part('bass', 'fight', BASS_VOICE, sorted(UNDER, key=lambda n: n.start), -22, space=None, tone={'highpass': 32}, figure=True),
    strikes([(beat(5), 0.5), (beat(20), 0.6), (BREAKS_OUT, 1), (beat(28), 0.6), (beat(36), 0.7), (beat(41), 0.7)]),
]

# ---------------------------------------------------------------- bare
STROKES = [(beat(b), 0.5) for b in range(5, 27)] + [(BREAKS_OUT, 0.56), (beat(36), 0.7), (beat(41), 0.7)]
ONE_NOTE = G.steps(5, 26, ['0... .... .... ....'], G.low, gate=9, velocity=0.6) + [n for span in FULL for n in G.steps(*span, ['0... ..0. ..0. ....', '0... ..0. ..0. ..1.'], G.low, gate=1.8, velocity=0.62)]
# While he is on the board he is heard, if only by one note a bar.
STAYS = [Note(beat(b), 3.8, step(b, 1, 1) if step(b, 1, 1) < pitch('D3') else step(b, 1), 0.42) for b in range(5, 17)]
SPARE = [replace(p, notes=[n for n in p.notes if p.name != 'march' or n.start % 4 == 3 or n.start % 4 == 1], level=p.level - (3 if p.name == 'off hat' else 1)) for p in beats(march=False)]
BARE_ONE = [
    *SPARE, darkness(-32), king(-17.5, [STAYS], wet=0.32, curve=((1, 0.6), (2, 0.74), (4.8, 0.66), (5, 0.32), (16.9, 0.36), *CELLO[5:])), many(-26, [MIRROR]), acid(-28, [n for n in ACID if n.start >= beat(LAST[0])]),
    *knights(-23, lambda i: Sampled((30, 30, 40, 40)[i], 45), {'highpass': 100}, space=-6),
    Part('bass', 'fight', made.pulse(shut=120, wide=420, close_ms=380, release=0.2, cents=2), sorted(ONE_NOTE, key=lambda n: n.start), -24, space=None, tone={'highpass': 32}, figure=True),
    strikes(STROKES, -26.5, rooted=True),
]

# ---------------------------------------------------------------- machine
COLD = 'D F A Bb G C Eb'
ENGINE = Board()
ENGINE.chords = chords(' | '.join([COLD] * BARS))
ENGINE.low = {b: [pitch(p) for p in ('D2', 'A1', 'D3', 'Eb2')] for b in range(1, BARS + 1)}
RIFF = ["D2' . D2 . . . Bb1 . A1' . . . G1 . . .", "D2' . D2 . . . Bb1 . A1' . . A1 G1 . Eb2~ D2"]
RIFF_UP = ["D2' . D2 . . . F2 . G2' . . . A2 . . .", "D2' . D2 . . . F2 . G2' . . G2 A2 . Bb2~ A2"]
RIFF_FAST = ["D2' D2 D3 D2 Bb2' D2 A2 D2 G2' D2 D2 A2~ Bb2 A2 G2 .", "D2' D2 D3 D2 Bb2' D2 A2 D2 G2' D2 Eb2 D2 D3' C3 Bb2 A2"]


def typed(first, last, order, loud=0.62):
    notes = []
    for bar in range(first, last + 1):
        for i, token in enumerate(order[(bar - first) % len(order)].split()):
            if token != '.':
                notes.append(Note(beat(bar) + i / 4, 0.25 if '~' in token else 0.17, pitch(token.strip("'~")), loud + (0.2 if "'" in token else 0)))
    return notes


def track(first, last, cycle, loud=0.6):
    """Goes round in as many sixteenths as `cycle` has steps, whatever the bar does."""
    steps, begins = cycle.split(), beat(first)
    return [Note(begins + s / 4, 0.16, pitch(steps[s % len(steps)]), loud + (0.12 if s % len(steps) == 0 else 0)) for s in range((last + 1 - first) * 16) if steps[s % len(steps)] != '.']


TRACKS = ('D5 . .', 'A4 . . F4 .', 'D4 . . Bb4 . A4 .', 'G3 . . A3 . . . Eb3 . D3 .')
RUNS = ('D5 . A4', 'A4 . F4 . D5', 'D4 . Bb4 A4 . G4 .', 'G3 . A3 . Eb3 . D3 . F3 . D3')
TICKING = [last_of([track(5 + i, GUARD_UNTIL[i], TRACKS[i]), track(AWAY[0], SENT_UNTIL[i], RUNS[i]) if i < 3 else [], track(AWAY_AGAIN[0], SENT_AGAIN_UNTIL[i], RUNS[i], 0.68)]) for i in range(4)]
KING_RIFF = typed(1, 4, RIFF, 0.5) + typed(5, 19, RIFF) + typed(*LEARNED, RIFF_UP) + [n for n in typed(*LAST, RIFF_FAST, 0.56) if n.start < LEAVES] + typed(*BACK, RIFF_FAST)
KING_RIFF += [Note(beat(FALLS) + at, length, pitch(p), loud) for at, length, p, loud in ((0, 1, 'D2', 0.7), (2, 1, 'Bb1', 0.6), (4, 1, 'A1', 0.5), (6.5, 1.5, 'G1', 0.42))]
FAR = last_of([line('p D3:4~ | D3:4 | Eb3:4 | D3:4'), line('mp D3:4~ | D3:4 | Eb3:4', BARE[0]), line('mf D3:1 F3:.5 G3:.5 A3:2~ | A3:4 | Bb3:4 | mf A3:2 ff A3:1.5 C4:.5', LEARNED[0]),
               line('f D4:1.5 Bb3:.5 A3:1.5 G3:.5 | F3:4 | D4:1.5 Bb3:.5 A3:1.5 G3:.5 | Eb3:2 r:2', LAST[0]), line('ff D4:1.5 Bb3:.5 A3:1.5 G3:.5 | F3:4 | D3:1 F3:.5 G3:.5 A3:2', BACK[0]), line('r:4 | r:4 | p D2:4~ | D2:4 | r:4', FALLS)])


def machine_beats():
    on, kick, high = ENGINE.steps, drum('A1', BARS), drum('D3', BARS)
    roll = [Note(BREAKS_OUT + s, 0.25, pitch('A1'), v) for s, v in ((0, 0.7), (1, 0.5), (1.5, 0.56), (1.75, 0.62))]
    kicks = on(3, 26, FOUR, kick, velocity=0.6) + roll + [n for span in FULL for n in on(*span, FOUR, kick, velocity=0.64)]
    hats = on(9, 26, ['..0. ..0. ..0. ..0.'], high, velocity=0.38) + [n for span in FULL for n in on(*span, ['..a. ..a. ..a. ..a.'], high, velocity=0.46)]
    claps = on(*AWAY, ['.... a... .... a...'], high, velocity=0.42) + [n for span in FULL for n in on(*span, ['.... a... .... a...'], high, velocity=0.6)]
    runs = [n for span in FULL for n in on(*span, ['0.00 0.00 0.00 0.00'], high, velocity=0.42)]
    return [
        Part('kick', 'fight', made.boom(ring=0.32, drop=2.0, knock=0.45), sorted(kicks, key=lambda n: n.start), -21, space=None, tone={'highpass': 36}, pitched=False),
        Part('off hat', 'fight', made.hat(ms=50, low=5200, high=10500), hats, -34, pan=0.12, space=-18, pitched=False),
        Part('running hat', 'fight', made.hat(ms=20, low=6800, high=11500), runs, -37, pan=-0.24, space=-20, pitched=False),
        Part('clap', 'fight', made.seeds(low=500, high=3400, ms=80), claps, -30, space=-8, pitched=False),
        Part('breath', 'fight', made.sweep(160, 2200, hollow=0.95), [Note(beat(b), n, 60, v) for b, n, v in ((3, 8, 0.5), (19, 4, 0.5), (STILL, 2, 0.9), (35, 4, 0.7), (38, 4, 0.7))], -33, space=-6, pitched=False),
    ]


MACHINE = [
    *machine_beats(),
    Part('king', 'fight', made.Acid(((1, 0.05), (4.9, 0.2), (5, 0.12), (17, 0.3), (24, 0.35), (27, 0.5), (28, 0.5), (38.9, 0.95), (39, 0.3), (41, 0.02), (48, 0.02)), shut=105, wide=1700, q=9.5, ms=210, drive=2.3, wet=0.24), sorted(KING_RIFF, key=lambda n: n.start), -21,
         pan=0.0, space=-14, tone={'highpass': 45, 'lowpass': 4600}, figure=True),
    Part('sub', 'fight', made.pulse(shut=90, wide=160, close_ms=300, release=0.08, cents=1), ENGINE.steps(5, 26, ['..0. ..0. ..0. ..0.'], ENGINE.low, gate=1.5, velocity=0.6) + [n for span in FULL for n in ENGINE.steps(*span, ROLL, {b: [low[0], low[3]] for b, low in ENGINE.low.items()}, gate=0.85, velocity=0.6)], -24,
         space=None, tone={'highpass': 32}, figure=True),
    *[Part(name, 'fight', made.pulse(shut=(420, 360, 300, 260)[i], wide=(1500, 1300, 1200, 1000)[i], close_ms=70, release=0.05, cents=6), TICKING[i], -22.5, pan=SIDES[i], space=-9, tone={'highpass': 150, 'lowpass': 4800}, figure=True) for i, name in enumerate(NAMES)],
    Part('cello', 'fight', Echoing(17, 42, CELLO, wet=0.3), FAR, -23, pan=0.03, space=-6, lean_ms=-80, tone={'highpass': 55}, lead=True),
    Part('dark pad', 'fight', made.pad(bright=420, attack=1.5, release=2.0, cents=11, drift=0.8), tuned(held([Note(beat(b), 4, pitch(p), 0.5) for b in range(1, ENDS + 1) for p in ('D3', 'A3')]), ((1, 1), (27, 1), (44, 0.8))), -32, space=-5, tone={'highpass': 110}, figure=True),
    strikes([(beat(20), 0.6), (BREAKS_OUT, 1), (beat(28), 0.6), (beat(36), 0.7), (beat(41), 0.8)]),
]


# ---------------------------------------------------------------- the plan against the notes
def of(score, name, first=1, last=BARS):
    return [n for p in score.parts if p.name == name for n in p.notes if beat(first) <= n.start < beat(last + 1)]


def alive(score, bar):
    return sum(bool(of(score, name, bar, bar)) for name in NAMES)


CLAIMS = [
    ('the voices of the guard come in a bar apart and go as the Knights fall', lambda s: [alive(s, b) for b in range(4, 18)] == [0, 1, 2, 3, 4, 4, 4, 4, 4, 3, 2, 1, 1, 0]),
    ('no Knight is heard while none is on the board', lambda s: not [b for b in (*range(1, 5), *range(17, 20), *range(24, 32), *range(36, BARS + 1)) if alive(s, b)]),
    ('no cello while he is off the board', lambda s: not [n for name in ('cello', 'low cellos') for n in of(s, name) if beat(AWAY[0]) <= n.start < beat(LEARNED[0]) or LEAVES <= n.start < beat(BACK[0])]),
    ('nothing drums as the game stands still, until he breaks out, nor after his fall', lambda s: not [n for n in of(s, 'kick') if beat(STILL) <= n.start < BREAKS_OUT or n.start >= beat(FALLS)]),
    ('he comes back with the call the right way up', lambda s: LEARNED[0] in motif(of(s, 'cello'), (3, 2, 2))),
]
STRICT = [('his theme opens his first, his bare, his last phase and his last return', lambda s: [b for b in motif([n for n in of(s, 'cello')], (-4, -1, -2)) if b < FALLS] == [1, 17, 28, 36]),
          ('in the full round the theme begins in another voice every bar', lambda s: all(len({n.pitch % 12 for name in NAMES for n in of(s, name, b, b) if n.start == beat(b)} & {step(b, 1) % 12}) == 1 for b in range(5, 13))),
          ('his theme stops a note short: its F never comes', lambda s: [n.pitch for n in of(s, 'cello', FALLS)] == [pitch(p) for p in ('D3', 'Bb2', 'A2', 'G2', 'D2')])]
ANSWERS = {'outside': 'figures that keep to their own steps, and the notes the theme leans on', 'rubs': 'a passing note of the round against a held one, half a beat', 'parallels': 'a voice that says what the king says, and the king doubled', 'muddy': 'low cellos over the bass: the depth that is asked for'}


def sketch(number, parts, harmony, claims, answers, loudness=LOUDNESS):
    return Score(id=f'mus.grandmaster.sketch.{number}', clock=Clock(bpm=100, bars=BARS), key='D minor', stems=('fight',), chords=harmony, parts=parts, space={'seconds': 3.0, 'dark_hz': 1700}, loudness=loudness,
                 seed=10_100 + number, claims=claims, answers=ANSWERS | answers, once=Once(beats=ENDS * 4, fade=6))


SCORES = {'fugue': sketch(1, FUGUE, G.chords, CLAIMS + STRICT, {}), 'bare': sketch(2, BARE_ONE, G.chords, CLAIMS + STRICT, {}),
          'machine': sketch(3, MACHINE, ENGINE.chords, CLAIMS, {'rubs': 'E flat over D is the cold colour of it', 'parallels': 'tracks, not voices'})}
LISTEN_FOR = {
    'fugue': 'Four voices for four Knights: is it heard that one is gone, and does it stay clear as all four play?',
    'bare': 'The same notes, plucked and nearly without a beat: is he more of a king so, or is too little left?',
    'machine': 'A machine that calculates instead of a king with an Order: does it fit him better than the counterpoint?',
}

if __name__ == '__main__':
    take = asked('M9')
    for key, score in SCORES.items():
        report(score)
        if take:
            publish(score, take, {'fight': {'category': 'music', 'source': 'recipes/M9/grandmaster_sketches.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)', 'listen_for': LISTEN_FOR[key]}}, mixes=[])
