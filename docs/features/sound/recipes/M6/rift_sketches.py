"""Three sketches for the calm music of The Rift, heard while the player builds: downtempo and electronic, with the air of psychill. Each is one
stem, whole alone and as loud as the other levels' beds. They begin on D, on which the menu's way out ends.

WHAT THE PLACE GIVES
  A dark violet floor with hairline cracks, and a tear in its middle that lanes come out of and go back into: what goes in comes out again at the start.
  Its spell, the Breach: the floor shatters all at once, what stood there is drawn down the middle, new crust grows from the rim inward, and
  the taken climb out where their lanes begin. So does each loop: near its end the floor opens under the beat, all of it is drawn down, and it begins again.

WHAT THEY SHARE
  The line of the Monolith's `home` (`monolith_sketches.py`), much slower: D A E, two fifths up, then down by D and B to A. All level long it is
  heard as the place's own, and in the fight it is the stone's.

THE THREE
  deep     75 BPM, 24 bars, half the pace of `home`. Piano alone has the line, with long echoes, over one deep tone that sings its overtones. A slow beat and a
           quiet acid line come and go. No cello.
  orbit    90 BPM, 30 bars. Five notes go round and round in sixteenths, as five stones turn round the Monolith, so the figure never sits on the beat twice
           the same way. A warm bass, a slow beat; the cello has the line, far off.
  calls    60 BPM, 16 bars. The emptiest: a call out of the tear, and a breath later a low cello answers. No beat, only a muffled pulse in sixteenths that opens and shuts.
"""

from recipes.M5.night_sketches import Echoing, drum, last_of
from recipes.M6.monolith_sketches import RISES, Ground, pumped, riffs, tuned
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, line, pitch
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, Score, asked, publish

LOUDNESS = -24.6
PIANO = (0, 0)
SECOND = 'G4:3 F4:1 | E4:2 D4:2 | B3:3 D4:1 | A3:4 | C4:2 E4:2 | G4:3 E4:1 | D4:4~ | D4:4'
SLOW = ['a... .... .... ..0.', 'a... .... ..0. ....']
SNAP = ['.... .... a... ....', '.... .... a... ...0']
LAZY_HAT = ['..0. ..a. ..0. ..a0', '..0. ..a. .00. ..a.']


def opens(bar, bars):
    """The floor opens: a hit, a tone that falls a long way, and wind that is drawn in until the loop begins again."""
    at = (bar - 1) * 4
    return [
        Part('floor falls in', 'bed', made.zap(top=900, ms=2600, fall_ms=800), [Note(at, 6, pitch('D2'), 0.7)], -35, space=-4, pitched=False),
        Part('drawn in', 'bed', made.sweep(200, 3200, hollow=0.7), [Note(at, bars * 4, 60, 0.6)], -37, space=-6, pitched=False),
        Part('deep hit', 'bed', made.boom(ring=2.6, drop=0.8, knock=0.2), [Note(0, 4, pitch('D2'), 0.7), Note(at, 4, pitch('D2'), 0.8)], -33, space=-6, tone={'highpass': 30}, pitched=False),
    ]


def tone(bars, rounds, level=-31):
    return Part('singing tone', 'bed', made.overtones(rounds=rounds, without=(5, 10, 11, 13, 15)), [Note(0, bars * 4, pitch('D2'), 0.6)], level, space=-6, tone={'highpass': 40}, figure=True)


# ---------------------------------------------------------------- deep
D = Ground([(10, 'D F A C E', 'D2 A2', 'F3 A3 D4'), (2, 'C E G D F', 'C2 G2', 'E3 G3 D4'), (2, 'G B D A F', 'G1 D2', 'G3 B3 D4'), (2, 'F A C E G D', 'F2 C3', 'F3 A3 C4'), (2, 'G B D A F', 'G1 D2', 'G3 B3 D4'), (6, 'D A E F', 'D2 A2', 'F3 A3 E4')])
D_TUNE = last_of([line('mf ' + RISES, 3), line('mf ' + SECOND, 11), line('p D4:1 A4:3 | r:4 | mp D4:1 A4:1 E5:2~ | E5:4', 19)])
D_WHISPER = {'a': ". . . . D3' . A3~ G3 A3 . C4'~ A3 . G3 E3 .", 'b': ". . . . . . D3' . E3~ F3 A3 . C4' A3 G3 D3", 'C': ". . . . C3' . G3~ E3 G3 . D4'~ C4 . G3 E3 .", 'G': ". . . . G3' . B3~ A3 B3 . D4'~ B3 . A3 G3 ."}
DEEP = [
    tone(24, 4), *opens(22, 3),
    Part('piano', 'bed', Echoing(*PIANO, beats=0.75, keep=0.55, wet=0.42), tuned(D_TUNE + [Note(n.start, n.length, n.pitch - 12, n.velocity * 0.7) for n in D_TUNE if n.start % 4 == 0 and n.pitch in (pitch('D4'), pitch('A4'))], ((1, 0.9), (11, 1), (19, 0.85), (24, 0.8))), -25, pan=-0.05, space=-6, tone={'highpass': 90}, lead=True),
    Part('pad', 'bed', made.shaped(made.pad(bright=820, attack=2.0, release=2.4, cents=8, drift=0.6), pumped(9, 20, 0.45)), tuned(D.pad(1, 24), ((1, 0.6), (5, 0.9), (11, 1.1), (19, 1), (22, 0.7), (25, 0.6))), -28.5, space=-6, tone={'highpass': 150}),
    Part('warm bass', 'bed', made.pulse(shut=130, wide=420, close_ms=260, release=0.14, cents=2), D.steps(7, 21, ['0... ..0. .... ..0.', '0... ..0. ..1. ....'], D.low, gate=1.8, velocity=0.6), -26, space=None, tone={'highpass': 34}, figure=True),
    Part('kick', 'bed', made.boom(ring=0.34, drop=1.4, knock=0.2), D.steps(9, 21, SLOW, drum('A1', 24), velocity=0.55), -29, space=-22, tone={'highpass': 36}, pitched=False),
    Part('snap', 'bed', made.seeds(low=900, high=5200, ms=70), D.steps(9, 21, SNAP, drum('D3', 24), velocity=0.5), -36, pan=0.1, space=-5, pitched=False),
    Part('hats', 'bed', made.hat(), tuned(D.steps(11, 21, LAZY_HAT, drum('D3', 24), velocity=0.4), ((11, 0.6), (15, 1), (21, 0.8))), -42, pan=0.28, space=-12, pitched=False),
    Part('acid', 'bed', made.Acid(((1, 0.1), (11, 0.1), (17, 0.5), (19, 0.62), (22, 0.1), (25, 0.1)), q=7.5, beats=0.75, wet=0.5, keep=0.55), riffs(11, 'C C G G a b G G a b a', D_WHISPER, 0.5), -31, pan=0.2, space=-7, tone={'highpass': 130}, figure=True),
]

# ---------------------------------------------------------------- orbit
O = Ground([(8, 'D F A E C B', 'D2 A2', 'F3 A3 C4'), (4, 'Bb D F A E C', 'Bb1 F2', 'D3 F3 D4'), (4, 'C E G D A', 'C2 G2', 'E3 G3 D4'), (4, 'D F A E C B', 'D2 A2', 'F3 A3 C4'), (2, 'Bb D F A E C', 'Bb1 F2', 'D3 F3 D4'), (2, 'C E G D A', 'C2 G2', 'E3 G3 D4'), (6, 'D F A E C B', 'D2 A2', 'F3 A3 E4')])
STONES = {'D': 'D4 A4 E4 C5 F4', 'Bb': 'D4 A4 F4 C5 E4', 'C': 'D4 G4 E4 C5 A4'}


def orbit():
    """Five notes in sixteenths without an end; one of them, another each round, stands out."""
    notes = []
    for i in range(30 * 16):
        root = O.chords[i // 16 + 1][0][1].split()[0]
        stone = i % 5
        notes.append(Note(i / 4, 0.4, pitch(STONES[root].split()[stone]), 0.4 + (0.2 if stone == 0 else 0.1 if stone == (i // 5) % 5 else 0)))
    return notes


O_TUNE = last_of([line('mp ' + RISES.replace('B3:2 | A3:4', 'C4:2 | A3:4'), 5), line('mf G4:3 E4:1 | D4:4 | r:2 E4:2 | G4:3 E4:1', 13), line('mf ' + RISES.replace('B3:2 | A3:4', 'C4:2 | A3:4').replace('F4:1 E4:1 D4:2 | E4:4', 'F4:1 E4:1 D4:2 | E4:4~') + ' | E4:2 D4:2 | D4:4', 17)])
ORBIT = [
    *opens(27, 4),
    Part('five stones', 'bed', Echoing(*PIANO, beats=0.75, keep=0.4, wet=0.22), tuned(orbit(), ((1, 1), (4, 1), (6, 0.86), (26, 0.94), (28, 1), (31, 1))), -27, pan=-0.22, space=-7, tone={'highpass': 160, 'lowpass': 4200}, figure=True),
    Part('cello', 'bed', Echoing(17, 42, ((1, 0.6), (5, 0.62), (9, 0.8), (13, 0.75), (17, 0.82), (22, 0.92), (26, 0.55), (31, 0.6)), wet=0.36), O_TUNE, -25.5, pan=0.12, space=-5, lean_ms=-80, tone={'highpass': 60}, lead=True),
    Part('pad', 'bed', made.shaped(made.pad(bright=760, attack=1.6, release=2.2, cents=8, drift=0.6), pumped(9, 26, 0.45)), tuned(O.pad(1, 30), ((1, 0.7), (9, 1), (17, 1.15), (27, 0.9), (31, 0.7))), -29, space=-6, tone={'highpass': 150}),
    Part('warm bass', 'bed', made.pulse(shut=130, wide=520, close_ms=200, release=0.1, cents=2), O.steps(5, 26, ['0... ..0. ..0. ....', '0... ..0. ..0. ..1.'], O.low, gate=1.5, velocity=0.6), -26, space=None, tone={'highpass': 34}, figure=True),
    Part('kick', 'bed', made.boom(ring=0.32, drop=1.4, knock=0.2), O.steps(9, 26, ['a... .... ..0. ....', 'a... ...0 ..0. ....'], drum('A1', 30), velocity=0.55), -29, space=-22, tone={'highpass': 36}, pitched=False),
    Part('snap', 'bed', made.seeds(low=900, high=5200, ms=70), O.steps(9, 26, ['.... a... .... a...'], drum('D3', 30), velocity=0.45), -37, pan=0.1, space=-5, pitched=False),
    Part('hats', 'bed', made.hat(), O.steps(13, 26, ['..a. ..a. ..a. ..a.'], drum('D3', 30), velocity=0.4), -42, pan=0.28, space=-12, pitched=False),
]

# ---------------------------------------------------------------- calls
C = Ground([(4, 'D A E F C', 'D2 A2', 'A3 C4 E4'), (2, 'Bb D F A E', 'Bb1 F2', 'D3 A3 F4'), (2, 'C G D E A', 'C2 G2', 'G3 D4 E4'), (4, 'D A E F C', 'D2 A2', 'A3 C4 E4'), (2, 'G B D A F', 'G1 D2', 'G3 B3 D4'), (2, 'D A E F', 'D2 A2', 'A3 D4 E4')])
CALL = line("""mp A4:1 E5:2 r:1 | r:4 | A4:1 E5:2 r:1 | r:4 | A4:1 F5:2 r:1 | r:4 | G4:1 D5:2 r:1 | r:4 |
               mf A4:1 E5:2 r:1 | r:4 | A4:1 E5:2 r:1 | r:4 | B4:1 D5:2 r:1 | r:4 | mp A4:1 E5:2 r:1 | r:4""")
ANSWER = line("""r:4 | mp D2:1 A2:3 | r:4 | mf D2:1 A2:1 E3:2 | r:4 | F3:2 D3:2 | r:4 | E3:1 D3:1 G2:2 |
                 r:4 | mf D3:1 A3:3 | r:4 | D3:1 A3:1 E4:2 | r:3 F4:1 | D4:2 B3:2 | r:4 | mp A3:2 D3:2""")
CALLS = [
    tone(16, 3, -32), *opens(15, 2),
    Part('call', 'bed', made.glass(attack=0.5, release=2.4), CALL, -28, pan=-0.3, space=-2, tone={'highpass': 200}, lead=True),
    Part('call on the piano', 'bed', Echoing(*PIANO, beats=0.75, keep=0.6, wet=0.5), CALL, -28, pan=-0.2, space=-4, tone={'highpass': 200}, doubles=('call',)),
    Part('answer', 'bed', Echoing(17, 42, ((1, 0.75), (9, 0.85), (13, 0.92), (17, 0.75)), wet=0.25), ANSWER, -25, pan=0.12, space=-6, lean_ms=-90, tone={'highpass': 50}, lead=True),
    Part('pad', 'bed', made.pad(bright=700, attack=2.2, release=2.8, cents=8, drift=0.7), tuned(C.pad(1, 16), ((1, 0.8), (9, 1.05), (15, 0.8), (17, 0.8))), -28, space=-5, tone={'highpass': 130}),
    Part('muffled pulse', 'bed', made.Acid(((1, 0), (5, 0.12), (8, 0.3), (9, 0.18), (13, 0.42), (15, 0.12), (17, 0)), shut=130, wide=1300, q=4.5, beats=0.75, wet=0.35), C.steps(1, 14, ['0.00 2.00 0.02 0.00'], C.low, gate=0.7, velocity=0.5) + C.steps(15, 16, ['0.0. 0... 0... ....'], C.low, gate=0.7, velocity=0.4), -30,
         space=-10, tone={'highpass': 45}, figure=True),
]


def sketch(number, bpm, plan, parts, claims, answers):
    return Score(id=f'mus.rift.sketch.{number}', clock=Clock(bpm=bpm, bars=plan.bars), key='D minor', stems=('bed',), chords=plan.chords, parts=parts, space={'seconds': 3.6, 'dark_hz': 1700}, loudness=LOUDNESS, seed=9850 + number,
                 claims=claims, answers=answers)


FIFTHS = (7, 7)
SHARED = {'outside': 'a figure that keeps to its own notes while the harmony turns under it', 'muddy': 'one low note answered over another, both soft', 'rubs': 'a beat or less, on the way to the next note'}
SCORES = {
    'deep': sketch(1, 75, D, DEEP, [('the line begins with two fifths, in bars 3 and 7 or later', lambda s: 3 in motif(D_TUNE, FIFTHS)), ('no cello', lambda s: not [p for p in s.parts if 'cello' in p.name])], SHARED),
    'orbit': sketch(2, 90, O, ORBIT, [('the five notes come round whole at the seam', lambda s: len(ORBIT[3].notes) % 5 == 0), ('the line begins with two fifths, twice', lambda s: motif(O_TUNE, FIFTHS) == [5, 17])], SHARED),
    'calls': sketch(3, 60, C, CALLS, [('an answer begins in the bar after each call', lambda s: all(any(int(a.start // 4) in (int(c.start // 4) + 1, int(c.start // 4)) for a in ANSWER) for c in CALL)), ('no beat', lambda s: not [p for p in s.parts if p.name in ('kick', 'snap', 'hats')])], SHARED),
}
LISTEN_FOR = {
    'deep': 'Piano with long echoes, no cello, a slow beat that comes and goes. Is this the other world?',
    'orbit': 'Five notes that circle against the beat, with a far cello. Does it carry you along, or does it nag while you build?',
    'calls': 'A call and a low answer, no beat. Is it too empty, or does it leave room?',
}

STANDING = {'calls': {'SEAM CHANGE': 'the wind is drawn in up to the seam, and the loop begins with a hit and the first call: the floor that opens, as meant'}}

if __name__ == '__main__':
    take = asked('M6')
    for key, score in SCORES.items():
        report(score)
        if take:
            publish(score, take, {'bed': {'category': 'music', 'source': 'recipes/M6/rift_sketches.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)', 'listen_for': LISTEN_FOR[key], 'standing': STANDING.get(key)}}, mixes=[])
