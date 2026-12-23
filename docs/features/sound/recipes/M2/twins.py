"""The storm's twins: the music of the fight at the end of The Storm Ridge, D minor, 120 BPM. Horns, trombones, strings,
choir and drums from MuseScore_General; the synthesizer's pulse, the bars, the low floor and the booms from code.

THE PLAN
Identity: one motif and its mirror image. The level's tune, D A G A B A E, rises a fifth and stays open. Here B becomes
B flat, and the twins divide it: the Thunder has it upside down, A D E D C D G, so that it falls where the level's rose;
the Lightning has it the right way up at twice that speed. Said together over one chord the two exchange A and D, so
they fit by themselves. The tune is sketch 2 (`sketches.py`).

How a player tells the voices apart:
               the Thunder                                the Lightning
  shape        falls a fifth, waits                       leaps up a fifth, darts round it
  speed        quarters and halves, the tune as sketched  sixteenths and eighths, the motif in one bar
  register     B flat 2 to F4, its falls an octave under  B flat 4 to E flat 6
  sound        trombones, horns, a low sawtooth, booms    violins, a struck bar, a thin sawtooth, seeds
  Between them, F#4 to A4, both leave a gap; `fury` fills it.

Form, 16 bars, a chord a bar, so the harmony never waits:
   1- 8  A   The Thunder leads. Its tune starts on A, C, D, F, each fall higher than the last, over D minor, C7, F, C7,
             G minor, F7, B flat, A7: chords that pull on by fifths. The Lightning speaks only while the Thunder holds a
             note: in these eight bars no note of the one starts with a note of the other.
   9-16  B   A7 does not go home but to B flat. The Lightning leads: its motif once a bar, a step higher each time, as the
             motif's last note is always the next chord's root; the bass climbs with it, B flat C D E F G. The Thunder
             falls under it in halves. In 14 the climb stops and for one beat nothing at all is struck.
  15-16      THE HIGH POINT: E flat major, a chord not heard before and foreign to the key. The twins move in one rhythm for the only
             time, in contrary motion, the Lightning up to its only E flat 6, the Thunder down a fifth onto E flat, the
             bass on E flat 1, the lowest note of all; the drums leave their uneven beat for four even strokes. E flat
             and D fall to C sharp over A7, which leads back to bar 1. The level's own music never leaves the white notes.

Large by: five octaves between the outer voices at 15; low drums of few strokes and never a roll, which could be taken
for thunder; a chord that changes every bar; gaps, so that what comes after them has room.

One world with the level's music: the motif at its own pitches, the horns, the sawtooth pulse (direction C) and the
struck bars and seeds (direction B); nearly the same space.

Stems. `base`: held strings that climb in tenths with the bass from 11 to 14, short cellos and violas that turn the
motif into an engine, the pulse, the 3+3+2 of the drums; no tune, but a shape of its own. `thunder` and `lightning`: the
voices, each with its own percussion, so that a fallen twin takes its share of the beat with it. `fury`: in A brass and
violins say the Thunder's tune an octave higher, so it stands in three octaves; in B the brass has the level's motif
whole, in 11 and 12 at its own pitches with B flat; a far choir, a galloping mid drum, cymbals. `hold`: one A in the gap
between the voices, neither major nor minor nor home; the count's pulses put D under it. `intro`: the horns say the
level's tune as the level has it, but its B comes as B flat; the trombones answer with the mirror; the run-up climbs to
C sharp and a beat of silence. `end`: the level's own tune over B flat, G, C, D; its B natural is back over the G, and
the last chord is a bare fifth that any D of the victory can follow.

To grow past a minute: A B, then C, eight bars where the twins trade speeds over a D that stays, and A B again with the
Lightning's part of A given to the horns.
"""

import numpy as np

from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import held, line, patterns, pitch, pools, swell
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import SET, Once, Part, Score, publish, write
from recipes.M2.sketches import chords

SPACE = {'seconds': 2.4, 'dark_hz': 1350}
HARMONY = """D F A | C E G Bb | F A C | C E G Bb; 3 G Bb D | G Bb D | F A C Eb | Bb D F | A C# E G |
             Bb D F | C E G | D F A | C E G Bb | F A C | G Bb D | Eb G Bb | A C# E G"""

THUNDER = """
    f A3:1 D3:2 E3:.5 D3:.5 | C3:2.5 D3:.5 G3:1 | C4:1 F3:2 G3:.5 F3:.5  | E3:2.5 F3:.5 Bb3:.5 r:.5 |
      D4:1 G3:2 A3:.5 G3:.5 | F3:2.5 G3:.5 C4:1 | F4:1 Bb3:2 C4:.5 D4:.5 | E4:2.5 D4:.5 C#4:.5 r:.5 |
    mf F3:2 Bb2:2 | G3:2 C3:2 | A3:2 D3:1.5 r:.5 | E3:2 G3:.5 A3:.5 Bb3:1 | f C4:2 F3:2 | D4:1 G3:2 r:1 |
    ff Bb3:1 Eb3:2 F3:.5 Eb3:.5 | f G3:2.5 F3:.5 E3:1
"""
WEIGHT = """
    f A2:1 D2:3 | C2:3 r:1 | C3:1 F2:3 | E2:2 C2:1 r:1 | D3:1 G2:3 | F2:3 C3:1 | F3:1 Bb2:2 r:1 | E3:3 r:1 |
    mf F2:2 Bb1:2 | G2:2 C2:2 | A2:2 D2:1.5 r:.5 | E2:2 r:2 | f C3:2 F2:2 | D3:1 G2:2 r:1 | ff Bb2:1 Eb2:3 | f A2:4
"""
LIGHTNING = """
    mf r:1.25 D5:.25 A5:1 G5:.25 A5:.25 r:1  | f r:.5 Bb5:1 A5:.25 E5:.5 r:1.75 |
    mf r:1.25 C5:.25 F5:1 E5:.25 F5:.25 r:1  | f r:.5 G5:1 F5:.25 C5:.5 r:1.75  |
    mf r:1.25 D5:.25 G5:1 F5:.25 G5:.25 r:1  | f r:.5 A5:1 G5:.25 C5:.5 r:1.75  |
    mf r:1.25 F5:.25 Bb5:1 A5:.25 Bb5:.25 r:1 | f r:.5 C#6:1 A5:.25 E5:.5 r:1.75 |
    mf Bb4:.5 F5:1 Eb5:.25 F5:.25 G5:1.25 F5:.25 C5:.5 | C5:.5 G5:1 F5:.25 G5:.25 A5:1.25 G5:.25 D5:.5 |
    f D5:.5 A5:1 G5:.25 A5:.25 Bb5:1.25 A5:.25 E5:.5   | E5:.5 C6:1 Bb5:.25 C6:.25 r:2 |
    f F5:.5 C6:1 Bb5:.25 C6:.25 D6:1.25 C6:.25 G5:.5   | G5:.5 D6:1 C6:.25 D6:.25 r:2 |
    ff Bb5:1 Eb6:2 D6:.5 Eb6:.5 | C#6:2.5 D6:.5 A5:1
"""

STRINGS = """
    mf A3,D4,F4:4 | Bb3,E4,G4:4 | A3,C4,F4:4 | Bb3,C4,G4:3 Bb3,D4,G4:1 | Bb3,D4,G4:4 | C4,Eb4,A4:4 | D4,F4,Bb4:4 | C#4,E4,G4:4 |
    D4,F4,Bb4:4 | C4,E4,G4:4 | A3,D4,F4:4 | G3,C4,G4:4 | C4,F4,A4:4 | Bb3,D4,G4,Bb4:3 r:1 | Bb3,G4,Bb4,Eb5:4 | A3,E4,A4,C#5:4
"""
BASS = """
    f D2:3 D2:1 | C2:3 E2:1 | F2:3 F2:1 | E2:2 C2:1 D2:1 | G1:3 G1:1 | F2:3 F2:1 | Bb1:3 D2:1 | A1:3 A1:1 |
    mf Bb1:3 Bb1:1 | C2:3 C2:1 | D2:3 D2:1 | E2:3 E2:1 | f F2:3 F2:1 | G2:3 r:1 | ff Eb2:3 Eb2:1 | f A1:3 A1:1
"""
FLOOR = """
    mf D2:4 | C2:3 E2:1 | F1:4 | E2:2 C2:1 D2:1 | G1:4 | F1:4 | Bb1:3 D2:1 | A1:4 | Bb1:4 | C2:4 | D2:4 | E2:4 | F2:4 | G1:3 r:1 | Eb1:4 | A1:4
"""
BOWED_NOTES = """
    D3 E3 G3 A3 Bb3 | C3 D3 F3 G3 Bb3 | F3 G3 Bb3 C4 D4 | C3 D3 F3 G3 Bb3 | G3 A3 C4 D4 Eb4 | F3 G3 Bb3 C4 Eb4 |
    Bb2 C3 Eb3 F3 G3 | A2 Bb2 D3 E3 G3 | Bb2 C3 Eb3 F3 G3 | C3 D3 F3 G3 A3 | D3 E3 G3 A3 Bb3 | E3 F3 F3 G3 C4 |
    F3 G3 Bb3 C4 D4 | G3 A3 C4 D4 Eb4 | Eb3 F3 G3 Bb3 C4 | A2 Bb2 D3 E3 G3
"""
BOWED = {
    'a': 'a.0. d.0. 2.d. 4.3.',
    'b': 'a.0. d.0. 2.d. 4.31',
    'c': 'a.00 3.0. a.2. d...',
    'd': 'a.00 d.00 a... ....',
    'e': 'a.a. d.d. e.e. d.d.',
    'f': 'a.00 d.00 c.33 e.31',
    'g': '.... d.0. ..d. 4.3.',
    'h': '.... d.0. c.33 e.31',
}
PULSE_NOTES = """
    D2 A2 D3 F3 | C2 G2 C3 E3 | F2 C3 F3 A3 | C2 G2 C3 E3 | G2 D3 G3 Bb3 | F2 C3 F3 A3 | Bb1 F2 Bb2 D3 | A1 E2 A2 C#3 |
    Bb1 F2 Bb2 D3 | C2 G2 C3 E3 | D2 A2 D3 F3 | E2 G2 C3 E3 | F2 C3 F3 A3 | G2 D3 G3 Bb3 | Eb2 Bb2 Eb3 G3 | A1 E2 A2 C#3
"""
PULSE = {
    'a': 'a00a 00a0 0010 a020',
    'b': 'a00a 00a0 0010 b231',
    'c': 'a.0. 0.0. a.0. 0.0.',
    'd': 'a00a 00a0 a.0. ....',
    'e': 'a0b0 c0b0 a0b0 c0d0',
}
LOW_DRUM = {
    'a': 'a... ..a. .... a...',
    'b': 'a... ..a. .... a.0.',
    'c': 'a... .... .... 0...',
    'd': 'a... ..a. a... ....',
    'e': 'a... a... a... a...',
    'f': 'a... a... a... a.a.',
    'g': 'a... ..0. .... 0...',
}
MID_DRUM = {
    'a': '..0. 0... ..1. ..00',
    'b': '..0. 0... ..1. 0.1b',
    'c': '.... ..0. .... ..0.',
    'd': '..0. 0... .... ....',
    'e': '..0. ..0. ..0. ..0.',
    'f': '..0. ..0. ..0. 11bb',
}
SPARK_NOTES = """
    A4 D5 F5 A5 | G4 C5 E5 G5 | A4 C5 F5 A5 | G4 C5 E5 G5 | G4 Bb4 D5 G5 | A4 C5 Eb5 A5 | Bb4 D5 F5 Bb5 | A4 C#5 E5 A5 |
    Bb4 D5 F5 Bb5 | G4 C5 E5 G5 | A4 D5 F5 A5 | C5 E5 G5 Bb5 | C5 F5 A5 C6 | D5 G5 Bb5 D6 | Eb5 G5 Bb5 Eb6 | C#5 E5 A5 C#6
"""
SPARKS = {
    'a': '.... .213 a213 ....',
    'b': '..31 2031 20.. ....',
    'c': 'a213 0213 a213 0213',
    'd': 'a213 0213 .... ....',
    'e': 'd213 d213 d213 d213',
}
SEEDS = {'a': '.... .0a0 .0a0 ....', 'b': '..a0 .0a0 .0.. ....', 'c': 'a.00 a.00 a.00 a.00', 'd': 'a.00 a.00 .... ....'}

RACE_NOTES = """
    F4 A4 D5 | G4 Bb4 C5 | F4 A4 C5 | G4 Bb4 C5 | G4 Bb4 D5 | F4 A4 C5 | F4 Bb4 D5 | G4 A4 C#5 |
    F4 Bb4 D5 | G4 C5 E5 | F4 A4 D5 | G4 Bb4 C5 | F4 A4 C5 | G4 Bb4 D5 | G4 Bb4 Eb5 | G4 A4 C#5
"""
RACE = {'a': 'a010 b010 a010 b210', 'b': 'a010 b010 a... ....', 'c': 'a2a2 b2b2 a2a2 b2b2'}
HIGH_TUNE = """
    f A4:1 D4:2 E4:.5 D4:.5 | C4:2.5 D4:.5 G4:1 | C5:1 F4:2 G4:.5 F4:.5  | E4:2.5 F4:.5 Bb4:.5 r:.5 |
      D5:1 G4:2 A4:.5 G4:.5 | F4:2.5 G4:.5 C5:1 | F5:1 Bb4:2 C5:.5 D5:.5 | E5:2.5 D5:.5 C#5:.5 r:.5 |
    mf Bb3:1 F4:2 Eb4:.5 F4:.5 | G4:2.5 F4:.5 C4:1 | f D4:1 A4:2 G4:.5 A4:.5 | Bb4:2.5 A4:.5 E4:.5 r:.5 |
    f F4:1 C5:2 Bb4:.5 C5:.5 | D5:2 C5:.5 D5:.5 r:1 | ff Bb4:1 Eb5:2 D5:.5 Eb5:.5 | C#5:2.5 D5:.5 A4:1
"""
RUSH = {
    'a': '0.00 1.0. 0.00 1.01',
    'b': '0.00 1.0. .... ....',
    'c': '0.00 b.0. 0.00 b.11',
}

BARS = range(1, 17)
skins = {bar: [pitch('A1'), pitch('D2')] for bar in BARS}
toms = {bar: [pitch('A2'), pitch('E3')] for bar in BARS}
high_pools = {bar: [p + 12 for p in pool] for bar, pool in pools(BOWED_NOTES).items()}
small = {bar: [pitch('E3'), pitch('B3')] for bar in BARS}

ARC = ((1, 1.0), (8.9, 1.04), (9, 0.84), (12, 0.93), (14.9, 1.02), (15, 1.07), (16.9, 1.05), (17, 1.0))
BREATH = ((1, 0.7), (4.9, 0.74), (8.9, 0.8), (9, 0.62), (12, 0.7), (14.7, 0.82), (15, 0.9), (16.5, 0.84), (17, 0.7))
FALLS = ((1, 0.84), (4.7, 0.84), (5, 0.86), (8.8, 0.92), (9, 0.72), (12, 0.78), (14.7, 0.88), (15, 0.98), (16.9, 0.9), (17, 0.84))
DARTS = ((1, 0.8), (8.9, 0.88), (9, 0.74), (14.7, 0.92), (15, 0.98), (16.9, 0.9), (17, 0.8))


def arc(notes):
    return swell(notes, ARC)


BASE = [
    Part('held strings', 'base', Sampled(31, 49, BREATH), held(line(STRINGS)), -28.5, pan=-0.22, space=-9, lean_ms=-140,
         tone={'highpass': 150}),
    Part('short cellos', 'base', Sampled(41, 48, ((1, 0.85), (17, 0.85))),
         arc(patterns('a a a b a a a f  c c a d a d e f', BOWED, pools(BOWED_NOTES), gate=0.75, velocity=0.6)), -26, pan=0.26,
         space=-14, lean_ms=-35, figure=True),
    Part('short violas', 'base', Sampled(31, 48, ((1, 0.85), (17, 0.85))),
         arc(patterns('g g g g g g g h  . . g g g d e h', BOWED, high_pools, gate=0.7, velocity=0.6)), -30.5, pan=-0.35, space=-13,
         lean_ms=-35, figure=True),
    Part('pulse', 'base', made.pulse(shut=300, wide=4200, close_ms=120),
         arc(patterns('a a a b a a a b  c c a b a d e e', PULSE, pools(PULSE_NOTES), gate=0.8, velocity=0.55)), -27.5, space=-20,
         tone={'highpass': 48}, figure=True),
    Part('basses', 'base', Sampled(51, 48, BREATH), held(line(BASS)), -27, space=-18, lean_ms=-70, tone={'highpass': 36},
         doubles=('floor',)),
    Part('floor', 'base', made.pad(bright=210, attack=0.08, release=0.35, cents=3, tilt=1.0), arc(held(line(FLOOR))), -28.5,
         space=None, tone={'highpass': 30}, doubles=('basses',)),
    Part('low drum', 'base', Sampled(0, 116), arc(patterns('a a a b a a a b  c g a b a d e f', LOW_DRUM, skins, velocity=0.68)),
         -27, space=-14, tone={'highpass': 45}, pitched=False),
    Part('knock', 'base', made.boom(ring=0.4, knock=1.3), arc(patterns('a a a b a a a b  c g a b a d e f', LOW_DRUM, skins, velocity=0.6)),
         -30, space=-16, tone={'highpass': 60}, pitched=False),
    Part('mid drum', 'base', Sampled(0, 117), arc(patterns('a a a b a a a b  c c a b a d e f', MID_DRUM, toms, velocity=0.5)), -31,
         pan=-0.2, space=-12, tone={'highpass': 70}, pitched=False),
]

SAME = ('horns', 'low saw', 'trombones', 'basses', 'floor', 'tuba', 'high brass', 'high violins', 'violins', 'thin saw', 'bar')
VOICES = [
    Part('trombones', 'thunder', Sampled(17, 57, FALLS), line(THUNDER), -24, pan=0.12, space=-10, lean_ms=-40,
         tone={'highpass': 70}, lead=True, doubles=SAME),
    Part('horns', 'thunder', Sampled(17, 60, FALLS), line(THUNDER), -27, pan=-0.18, space=-8, lean_ms=-45,
         tone={'highpass': 90}, doubles=SAME),
    Part('tuba', 'thunder', Sampled(17, 58, FALLS), line(WEIGHT), -28.5, space=-14, lean_ms=-35, tone={'highpass': 40},
         doubles=SAME),
    Part('low saw', 'thunder', made.pulse(shut=420, wide=1500, close_ms=350, release=0.16), line(WEIGHT), -29.5, space=-18,
         tone={'highpass': 45, 'shelves': ((400, 4),)}, doubles=SAME),
    Part('falls', 'thunder', made.boom(ring=0.9, knock=1.1), line("""
         f r:1 A1:3 | A1:4 | r:1 A1:3 | A1:4 | r:1 A1:3 | A1:4 | r:1 A1:3 | A1:4 |
         mf r:2 A1:2 | r:2 A1:2 | r:2 A1:2 | r:4 | f r:2 A1:2 | r:1 A1:2 r:1 | mf A1:1 A1:3 | f A1:4"""), -28, space=-13,
         tone={'highpass': 36}, pitched=False),

    Part('violins', 'lightning', Sampled(21, 48, DARTS), line(LIGHTNING), -25.5, pan=-0.2, space=-10, lean_ms=-55, lead=True,
         tone={'shelves': ((2500, 4),)},
         doubles=SAME),
    Part('thin saw', 'lightning', made.pulse(shut=1500, wide=5200, close_ms=170, release=0.12, cents=9), line(LIGHTNING), -30.5, pan=0.15,
         space=-13, tone={'highpass': 350, 'lowpass': 9000}, doubles=SAME),
    Part('bar', 'lightning', made.struck((1, 2.76, 5.4), (1, 0.3, 0.12), ring=0.8, mallet=0.12, mallet_hz=(1200, 5000)), line(LIGHTNING),
         -31, pan=0.15, space=-12, doubles=SAME),
    Part('sparks', 'lightning', made.struck((1, 2.76, 5.4), (1, 0.28, 0.1), ring=0.45, mallet=0.1, mallet_hz=(1200, 5000)),
         arc(patterns('a b a b a b a b  c c c d c d e c', SPARKS, pools(SPARK_NOTES), velocity=0.5)), -31.5, pan=0.42, space=-13,
         figure=True),
    Part('seeds', 'lightning', made.seeds(), arc(patterns('a b a b a b a b  c c c d c d c c', SEEDS, skins, velocity=0.5)), -36,
         pan=-0.35, space=-15, lean_ms=4, pitched=False),
]

FURY = [
    Part('high brass', 'fury', Sampled(17, 61, FALLS), line(HIGH_TUNE), -24, pan=-0.05, space=-10, lean_ms=-40, tone={'highpass': 150, 'shelves': ((2200, 4),)},
         lead=True, doubles=SAME),
    Part('high violins', 'fury', Sampled(26, 48, DARTS), line(HIGH_TUNE), -27.5, pan=0.3, space=-9, lean_ms=-60,
         doubles=SAME),
    Part('choir', 'fury', Sampled(17, 52, BREATH), held(line(STRINGS)), -28.5, space=-4, lean_ms=-170, doubles=('held strings',), tone={'highpass': 180, 'lowpass': 5000}),
    Part('race', 'fury', made.pulse(shut=900, wide=5200, close_ms=90, cents=10),
         arc(patterns('a a a a a a a a  a a a a a b c c', RACE, pools(RACE_NOTES), gate=0.8, velocity=0.55)), -31, pan=-0.4,
         space=-15, tone={'highpass': 250}, figure=True),
    Part('rushing drum', 'fury', Sampled(0, 117), arc(patterns('a a a a a a a a  a a a a a b c c', RUSH, small, velocity=0.5)), -30,
         pan=0.25, space=-12, tone={'highpass': 90}, pitched=False),
    Part('great drum', 'fury', Sampled(8, 116), line("""
         ff F2:4 | mf F2:4 | f F2:4 | mf F2:4 | f F2:4 | mf F2:4 | f F2:4 | f F2:2 F2:2 |
         ff F2:4 | mf F2:4 | f F2:4 | F2:4 | F2:4 | F2:3 r:1 | ff F2:1 F2:1 F2:1 F2:1 | F2:1 F2:1 F2:1 F2:1"""), -28.5, space=-12,
         tone={'highpass': 34}, pitched=False),
    Part('cymbals', 'fury', Sampled(128, 48), line("""
         f B3:4 | r:4 | r:4 | r:4 | mf A3:4 | r:4 | r:4 | r:4 | f B3:4 | r:4 | r:4 | r:4 | mf A3:4 | r:4 | ff B3:4 | f A3:4"""),
         -29, space=-12, lean_ms=-10, pitched=False),
]

by_name = {p.name: p for p in BASE + VOICES + FURY}
low, high, brass, floor = (by_name[n].notes for n in ('trombones', 'violins', 'high brass', 'floor'))
MOTIF = (7, -2, 2, 2, -2, -5)
DARK = (7, -2, 2, 1, -1, -5)
MIRROR = (-7, 2, -2, -2, 2, 5)
WHOLE = (1, 2, 0.5, 0.5, 2.5, 0.5)
HALVED = (0.5, 1, 0.25, 0.25, 1.25, 0.25)


def bars_of(notes, wanted):
    return {int(n.start // 4) + 1 for n in notes if n.pitch == wanted}


def starts(notes, first, last):
    return {n.start for n in notes if 4 * (first - 1) <= n.start < 4 * last}


def both(shape, lengths, notes):
    return [bar for bar in motif(notes, shape) if bar in motif(notes, shape[:5], lengths[:6])]


def struck_at(score, beat):
    return [p.name for p in score.parts if any(beat - 0.01 <= n.start < beat + 0.99 for n in p.notes)]


FIGHT = Score(
    id='mus.twins',
    clock=Clock(bpm=120, bars=16),
    key='D minor',
    stems=('base', 'thunder', 'lightning', 'fury'),
    chords=chords(HARMONY),
    parts=BASE + VOICES + FURY,
    space=SPACE,
    loudness=-18,
    seed=9200,
    claims=[
        ('the Thunder has the mirror at the speed of the sketch at 1 and 5', lambda s: both(MIRROR, WHOLE, low) == [1, 5]),
        ('the Lightning has the motif at twice that speed at 9, 10, 11 and 13', lambda s: both(MOTIF, HALVED, high) == [9, 10, 13] and both(DARK, HALVED, high) == [11]),
        ("the brass has the level's motif at its own speed at 9 and, at its own pitches, at 11",
         lambda s: both(MOTIF, WHOLE, brass) == [9] and both(DARK, WHOLE, brass) == [11] and {n.pitch for n in brass if n.start == 40} == {pitch('D4')}),
        ('no note of one twin starts with a note of the other in 1 to 8', lambda s: not starts(low, 1, 8) & starts(high, 1, 8)),
        ('the twins move in one rhythm in 15 and 16', lambda s: starts(low, 15, 16) == starts(high, 15, 16)),
        ('nothing is struck in the last beat of 14', lambda s: not struck_at(s, 55)),
        ('E flat 6 is the only top note, in bar 15', lambda s: bars_of(high, pitch('Eb6')) == {15} and max(n.pitch for p in s.parts if p.pitched for n in p.notes) == pitch('Eb6')),
        ('E flat 1 is the lowest note, in bar 15 only', lambda s: bars_of(floor, min(n.pitch for p in s.parts if p.pitched for n in p.notes)) == {15}),
        ('the Thunder stays under F#4, the Lightning over A4', lambda s: max(n.pitch for n in low) <= pitch('F4') and min(n.pitch for n in high) >= pitch('Bb4')),
    ],
    answers={
        'rubs': 'each is half a beat of a tune stepping past a held chord; only in 11 it is a whole beat, the Lightning leaning on B flat '
        'over the A of the same motif at half its speed, and it falls to that A',
    },
)

INTRO = Score(
    id='mus.twins',
    clock=Clock(bpm=120, bars=8),
    key='D minor',
    stems=('intro',),
    chords=chords('D F A | G Bb D; 3 A C# E G | G Bb D; 2 F A C | Bb D F C; 2 A C# E G | D F A | D F A | D F A | D F A'),
    parts=[
        Part('horns', 'intro', Sampled(17, 60, ((1, 0.8), (2.6, 0.9), (3, 0.8), (4.7, 0.96), (9, 0.8))), line(
            'f D4:1 A4:2 G4:.5 A4:.5 | Bb4:2.5 A4:.5 E4:1 | G4:.5 A4:.5 Bb4:1 A4:.5 Bb4:.5 C5:1 | Bb4:.5 C5:.5 D5:1 C#5:1 r:1'), -24,
             pan=-0.12, space=-8, lean_ms=-45, tone={'highpass': 90}, lead=True, doubles=('violins',)),
        Part('violins', 'intro', Sampled(21, 48, ((1, 0.7), (3, 0.75), (4.7, 0.96), (9, 0.7))), line(
            'r:4 | r:4 | mf G4:.5 A4:.5 Bb4:1 A4:.5 Bb4:.5 C5:1 | f Bb4:.5 C5:.5 D5:1 C#5:1 r:1'), -29, pan=0.25, space=-9, lean_ms=-55),
        Part('trombones', 'intro', Sampled(17, 57, ((1, 0.86), (3, 0.76), (4.7, 0.94), (9, 0.8))), line(
            'f A3:1 D3:2.5 r:.5 | r:3 A3:1 | mf Bb3:2 A3:2 | f D3:2 C#3:1 r:1'), -26, pan=0.12, space=-10, lean_ms=-40, tone={'highpass': 70},
             doubles=('low saw',)),
        Part('low saw', 'intro', made.pulse(shut=420, wide=1500, close_ms=350, release=0.16), line(
            'f A2:1 D2:2.5 r:.5 | r:3 A2:1 | mf G2:2 A2:2 | f Bb1:2 A1:1 r:1'), -30, space=-18, tone={'highpass': 45, 'shelves': ((400, 4),)},
             doubles=('floor',)),
        Part('floor', 'intro', made.pad(bright=210, attack=0.08, release=0.35, cents=3, tilt=1.0), held(line(
            'f D2:4 | D2:3 A1:1 | G1:2 A1:2 | Bb1:2 A1:1 r:1')), -30, space=None, tone={'highpass': 30}, doubles=('low saw',)),
        Part('held strings', 'intro', Sampled(31, 49, ((1, 0.55), (3, 0.7), (4.7, 0.95), (9, 0.6))), held(line(
            'mf A3,D4,F4:4 | G3,D4:3 G3,C#4:1 | Bb3,D4,G4:2 C4,F4:2 | Bb3,D4,F4:2 C#4,E4,G4:1 r:1')), -30, pan=-0.22, space=-9, lean_ms=-140,
             tone={'highpass': 150}),
        Part('pulse', 'intro', made.pulse(shut=300, wide=4200, close_ms=120), swell(patterns('a c a b', {
            'a': 'a0a0 a0a0 b1b1 b1b1', 'b': 'a0a0 a0a0 b1b1 ....', 'c': 'a0a0 a0a0 a0a0 b1b1'},
            pools('D2 D2 | D2 A1 | G2 F2 | Bb2 A2'), gate=0.8, velocity=0.5),
            ((1, 0.6), (4.7, 1.15), (9, 1))), -29, space=-20, tone={'highpass': 48}, figure=True),
        Part('low drum', 'intro', Sampled(0, 116), patterns('a a b c', {'a': 'a... .... .... ....', 'b': 'a... ..a. a... ..a.',
            'c': 'a... a... a... ....'}, skins, velocity=0.68), -27, space=-13, tone={'highpass': 34}, pitched=False),
        Part('knock', 'intro', made.boom(ring=0.8, knock=1.2), patterns('a a b c', {'a': 'a... .... .... ....', 'b': 'a... ..a. a... ..a.',
            'c': 'a... a... a... ....'}, skins, velocity=0.68), -28.5, space=-14, tone={'highpass': 40}, pitched=False),
        Part('sparks', 'intro', made.struck((1, 2.76, 5.4), (1, 0.28, 0.1), ring=0.45, mallet=0.1, mallet_hz=(1200, 5000)), patterns(
            '. a . b', {'a': '.... .213 a213 ....', 'b': 'a213 a213 e657 ....'},
            pools('A4 D5 F5 A5 | G4 Bb4 D5 G5 | A4 C5 F5 A5 | Bb4 D5 F5 Bb5 A4 C#5 E5 A5'),
            velocity=0.5), -32, pan=0.42, space=-12, figure=True),
        Part('drawn cymbal', 'intro', Sampled(0, 119), line('r:4 | r:4 | r:4 | mf r:2.34 C4:1.66'), -33, space=-14, pitched=False),
    ],
    space=SPACE,
    loudness=-19,
    seed=9201,
    claims=[
        ("the horns say the level's motif with its B as B flat", lambda s: both(DARK, WHOLE, s.parts[0].notes) == [1]),
        ('nothing is struck in the last beat but the drawn cymbal', lambda s: struck_at(s, 15) in ([], ['drawn cymbal'])),
    ],
    answers={'rubs': 'half a beat of the run-up stepping past a held chord'},
    once=Once(beats=16),
)

HOLD = Score(
    id='mus.twins',
    clock=Clock(bpm=120, bars=8),
    key='D minor',
    stems=('hold',),
    chords=chords(' | '.join(['A'] * 8)),
    parts=[
        Part('still tone', 'hold', made.still(bright=1500), line(' | '.join(['A4:4~'] * 8)), -34, space=-6),
    ],
    space=SPACE,
    loudness=-38,
    seed=9202,
    claims=[('one note alone, as long as the loop', lambda s: [(n.pitch, n.length) for p in s.parts for n in p.notes] == [(pitch('A4'), 32)])],
    answers={},
)

END = Score(
    id='mus.twins',
    clock=Clock(bpm=120, bars=9),
    key='D minor',
    stems=('end',),
    chords=chords('Bb D F A | G B D; 2 C E G | D A | D A | D A | D A | D A | D A | D A'),
    parts=[
        Part('high brass', 'end', Sampled(17, 61, ((1, 0.86), (3, 0.96), (3.9, 0.7), (10, 0.6))), line(
            'f D4:1 A4:2 G4:.5 A4:.5 | B4:2 C5:1 E5:1 | ff D5:3.5 r:.5'), -25, pan=-0.05, space=-9, lean_ms=-40, tone={'highpass': 150},
             lead=True, doubles=('horns', 'violins')),
        Part('horns', 'end', Sampled(17, 60, ((1, 0.84), (3, 0.94), (3.9, 0.7), (10, 0.6))), line(
            'f D4:1 A4:2 G4:.5 A4:.5 | B4:2 C5:1 E5:1 | ff D4,A4:3.5 r:.5'), -26, pan=-0.2, space=-7, lean_ms=-45, tone={'highpass': 90},
             doubles=('violins',)),
        Part('violins', 'end', Sampled(21, 48, ((1, 0.84), (3, 0.95), (3.9, 0.7), (10, 0.6))), line(
            'f D5:1 A5:2 G5:.5 A5:.5 | B5:2 C6:1 E6:1 | ff D6:3.5 r:.5'), -28, pan=0.25, space=-8, lean_ms=-55),
        Part('trombones', 'end', Sampled(17, 57, ((1, 0.88), (3, 0.98), (3.9, 0.7), (10, 0.6))), line(
            'f D3:4 | D3:2 E3:2 | ff A3:1 D3:2.5 r:.5'), -26, pan=0.12, space=-10, lean_ms=-40, tone={'highpass': 70},
             doubles=('low saw',)),
        Part('low saw', 'end', made.pulse(shut=420, wide=1500, close_ms=500, release=0.3), line(
            'f Bb1:4 | G1:2 C2:2 | ff A2:1 D2:2.5 r:.5'), -29.5, space=-16, tone={'highpass': 40, 'shelves': ((400, 4),)}, doubles=('floor',)),
        Part('floor', 'end', made.pad(bright=210, attack=0.08, release=0.9, cents=3, tilt=1.0), line(
            'f Bb1:4 | G1:2 C2:2 | ff D2:3.5 r:.5'), -29.5, space=None, tone={'highpass': 30}, doubles=('low saw',)),
        Part('held strings', 'end', Sampled(31, 49, ((1, 0.8), (3, 0.92), (3.9, 0.7), (10, 0.6))), line(
            'f Bb3,D4,F4:4 | B3,D4,G4:2 G4,C5,E5:2 | ff A3,D4,A4,D5:3.5 r:.5'), -28, pan=-0.22, space=-8, lean_ms=-140, tone={'highpass': 150}),
        Part('choir', 'end', Sampled(17, 52, ((1, 0.8), (3, 0.95), (3.9, 0.7), (10, 0.6))), line(
            'f Bb3,D4,F4:4 | B3,D4,G4:2 G4,C5,E5:2 | ff A3,D4,A4,D5:3.5 r:.5'), -29.5, space=-4, lean_ms=-170, doubles=('held strings',), tone={'highpass': 180, 'lowpass': 5000}),
        Part('low drum', 'end', Sampled(0, 116), line('ff A1:4 | A1:2 A1:1 A1:1 | A1:1 A1:3'), -26, space=-12, tone={'highpass': 34}, pitched=False),
        Part('knock', 'end', made.boom(ring=1.0, knock=1.2), line('ff A1:4 | A1:2 A1:1 A1:1 | A1:1 A1:3'), -27.5, space=-12,
             tone={'highpass': 36}, pitched=False),
        Part('cymbals', 'end', Sampled(128, 48), line('f B3:4 | r:4 | ff B3:4'), -33, space=-12, lean_ms=-10, pitched=False),
    ],
    space=SPACE,
    loudness=-18,
    seed=9203,
    claims=[
        ('the bass comes home over B flat, G, C, D', lambda s: [n.pitch for n in s.parts[5].notes] == [pitch(p) for p in ('Bb1', 'G1', 'C2', 'D2')]),
        ("the tune has the level's B natural again", lambda s: s.parts[0].notes[4].pitch == pitch('B4')),
        ('the last chord is D and A alone', lambda s: {n.pitch % 12 for p in s.parts if p.pitched for n in p.notes if n.start >= 8} == {2, 9}),
    ],
    answers={},
    once=Once(beats=16, fade=3),
)

MIXES = [('base',), ('base', 'thunder'), ('base', 'lightning'), ('base', 'thunder', 'lightning'), ('base', 'thunder', 'lightning', 'fury')]
QUIETLY = 10 ** (-12 / 20)

LISTEN_FOR = {
    'intro': "Does the level's tune turn dark in its second bar, and does the last beat of silence throw you into the fight or trip you?",
    'base': 'The ground under both voices; the game never plays it alone. Heard alone, does it hold and press forward?',
    'thunder': 'Over the base: is the slow low tune heavy and can you hum it after two rounds, or do the brass sound like a keyboard?',
    'lightning': 'Over the base: does it dart and stay bright, or does it grate? With the Thunder: do the two answer each other?',
    'hold': 'Does the one tone keep you waiting without telling which way the fight will end?',
    'fury': 'With all the others: does the fight grow larger or only louder and fuller? Is the bar 28 seconds in the moment it all leads to?',
    'end': "Does it close the fight, and do you hear the level's own tune come back bright?",
}
FLAGS = {
    'hold': ['FAINT -38 LUFS: near silence is what it is for, and the standing twin, 12 dB down, must stay over it',
             'SQUASHED: a steady tone has no peaks to lose; the limit is for whole mixes'],
    'intro': ['CUT TAIL: it ends on the bar line where the base begins, whose first bar already holds the ring of the same chord'],
    'end': ['IDLE: the last chord dies away inside its fourth bar, and the victory signal waits for the bar line'],
}


def fight_through(sounds, clock):
    """The states one after the other, as a fight that the Thunder leaves and comes back to, joined without the
    fades the game makes."""
    bars = lambda n: clock.at(4 * n)
    voices = sounds['base'] + sounds['thunder'] + sounds['lightning']
    count = np.concatenate([sounds['hold']] * 2)[: bars(5)] + QUIETLY * sounds['lightning'][: bars(5)]
    return np.concatenate([sounds['intro'], voices, count, np.roll(voices + sounds['fury'], -bars(5), axis=0)[: bars(11)], sounds['end']])


if __name__ == '__main__':
    import sys

    for score in (INTRO, FIGHT, HOLD, END):
        report(score)
    if len(sys.argv) > 1:
        source = {'source': 'recipes/M2/twins.py', 'licence': 'Apache-2.0; its sampled instruments MIT (MuseScore_General)'}
        sounds = {}
        for score in (INTRO, FIGHT, HOLD, END):
            records = {s: source | {'listen_for': LISTEN_FOR[s], 'flags': FLAGS.get(s, [])} for s in score.stems}
            sounds |= publish(score, 'M2', int(sys.argv[1]), records, MIXES if score is FIGHT else ())[0]
        rate, preview = FIGHT.clock.rate, SET / f'M2/r{sys.argv[1]}/preview'
        for voice in ('thunder', 'lightning'):
            quiet = np.concatenate([sounds['hold']] * 2) + QUIETLY * sounds[voice]
            write(preview / f'mus.twins.count-hold+{voice}.wav', quiet, rate, 1)
        write(preview / 'mus.twins.fight-through.wav', fight_through(sounds, FIGHT.clock), rate, 2)
