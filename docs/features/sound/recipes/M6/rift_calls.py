"""The Rift's calm music, D minor, 60 BPM, 32 bars, grown from the sketch `calls` (`rift_sketches.py`), which the owner chose for its low cello and
wants dark and deep, as all music of this level.

  bars  1-16  The sketch as it was planned: a call out of the tear, and in the bar after it the cello answers. The calls lie an octave lower than they did, and
              no answer rises over E3. A double bass goes an octave under the cello.
  bars 17-24  The tear is silent and the cello goes on alone, at its longest and lowest, while the muffled pulse opens under it.
  bars 25-32  Call and answer again, darker by an E flat; then the floor opens, all of it is drawn down, and it begins anew.

THE RIFF that the Monolith's fight is made of (`monolith_dark.py`) is said here first, slowly: D A, up a half step to B flat, and back; and E flat that falls to D.
"""

from dataclasses import replace

import numpy as np

from recipes.M5.night_sketches import Echoing
from recipes.M6.monolith_sketches import Ground, tuned
from recipes.M6.rift_sketches import LOUDNESS, PIANO, opens, tone
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import line
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, Score, asked, publish

HOME = ('D A E F C', 'D2 A2', 'A2 C3 E3')
G = Ground([(4, *HOME), (2, 'Bb D F A E', 'Bb1 F2', 'Bb2 D3 A3'), (2, 'C G D Eb Bb', 'C2 G2', 'G2 C3 D3'), (4, 'D A Bb F E G', 'D2 A2', 'A2 D3 F3'), (2, 'Eb Bb F G', 'Eb2 Bb2', 'Bb2 Eb3 Bb3'), (2, 'D A E F Bb', 'D2 A2', 'A2 D3 F3'),
            (2, 'D A F Bb G', 'D2 A2', 'A2 D3 F3'), (1, 'F A C Eb', 'F2 C3', 'A2 C3 Eb3'), (1, *HOME), (2, 'D A F C Bb', 'D2 A2', 'A2 D3 F3'), (1, 'F A D C', 'F2 C3', 'A2 D3 F3'), (1, 'Eb Bb G D', 'Eb2 Bb2', 'Bb2 Eb3 Bb3'),
            (4, *HOME), (2, 'Eb Bb F G', 'Eb2 Bb2', 'Bb2 Eb3 Bb3'), (2, 'D A Bb E', 'D2 A2', 'A2 D3 E3')])
CALL = line("""mp A3:1 E4:2 r:1 | r:4 | A3:1 E4:2 r:1 | r:4 | A3:1 F4:2 r:1 | r:4 | G3:1 D4:2 r:1 | r:4 | mf A3:1 F4:2 r:1 | r:4 | A3:1 E4:2 r:1 | r:4 | Bb3:1 F4:2 r:1 | r:4 | mp A3:1 E4:2 r:1 | r:4 |
               r:4 | r:4 | r:4 | r:4 | r:4 | r:4 | r:4 | r:4 | mf A3:1 E4:2 r:1 | r:4 | A3:1 E4:2 r:1 | r:4 | Bb3:1 F4:2 r:1 | r:4 | p A3:1 E4:2 r:1 | r:4""")
CELLO = line("""r:4 | mp D2:1 A2:3 | r:4 | mf D2:1 A2:1 E3:2 | r:4 | F2:2 D2:2 | r:4 | Eb2:1 D2:1 C2:2 | r:4 | D2:1 A2:1 Bb2:2~ | Bb2:1 A2:3 | r:1 D2:3 | r:3 Eb2:1 | Bb2:2 G2:2 | r:4 | Bb2:1 A2:1 D2:2 |
                f D2:2 A2:2 | Bb2:3 A2:1 | F2:2 Eb2:2 | D2:4 | D2:2 A2:2 | C3:3 Bb2:1 | A2:2 F2:2 | Eb2:4 | mf D2:3 r:1 | D2:1 A2:3 | r:4 | D2:1 A2:1 Bb2:1 A2:1 | r:4 | Eb2:2 G2:2 | mp Eb2:1 D2:3~ | D2:3 r:1""")
CURVE = ((1, 0.78), (9, 0.86), (15, 0.8), (17, 0.92), (18, 1), (20.5, 0.8), (21, 0.94), (22.5, 1), (25, 0.82), (30, 0.9), (32, 0.72), (33, 0.78))
PULSE = ['0.00 2.00 0.02 0.00', '0.00 2.00 0.01 0.0.']
DEEP = tone(32, 5, -33)


def steps_aside(beats):
    """The deep tone gives way where the cello and the pad stand a half step over it, or the two would beat."""
    return np.interp(beats, *zip(*[(0, 1), (47, 1), (49, 0.2), (55, 0.2), (57, 1), (91, 1), (93, 0.2), (95, 0.2), (97, 1), (111, 1), (113, 0.2), (119, 0.2), (121, 1), (128, 1)]))


PARTS = [
    replace(DEEP, voice=made.shaped(DEEP.voice, steps_aside)), *opens(31, 2),
    Part('call', 'bed', made.glass(attack=0.5, release=2.4), CALL, -30, pan=-0.3, space=-2, tone={'highpass': 150, 'lowpass': 2600}, lead=True),
    Part('call on the piano', 'bed', Echoing(*PIANO, beats=0.75, keep=0.6, wet=0.5), CALL, -30, pan=-0.2, space=-4, tone={'highpass': 150, 'lowpass': 3200}, doubles=('call',)),
    Part('cello', 'bed', Echoing(17, 42, CURVE, wet=0.22), CELLO, -23.5, pan=0.06, space=-7, lean_ms=-90, tone={'highpass': 48}, lead=True),
    Part('cello section', 'bed', Sampled(41, 49, ((1, 0.4), (16, 0.4), (17, 0.8), (24, 0.85), (25.5, 0.5), (33, 0.4))), [n for n in CELLO if 64 <= n.start < 96], -28.5, pan=-0.15, space=-6, lean_ms=-160, tone={'highpass': 55}, doubles=('cello', 'double bass')),
    Part('double bass', 'bed', Sampled(17, 43, CURVE), [replace(n, pitch=n.pitch - 12) for n in CELLO if n.length >= 2], -30, pan=0, space=-12, lean_ms=-110, tone={'highpass': 30}, doubles=('cello', 'cello section'), figure=True),
    Part('dark pad', 'bed', made.pad(bright=430, attack=2.2, release=2.8, cents=8, drift=0.7), tuned(G.pad(1, 32), ((1, 0.8), (9, 1), (17, 1.15), (25, 1), (31, 0.7), (33, 0.8))), -30, space=-5, tone={'highpass': 90}),
    Part('muffled pulse', 'bed', made.Acid(((1, 0), (5, 0.1), (8, 0.24), (9, 0.14), (15, 0.3), (17, 0.24), (24, 0.5), (25.5, 0.2), (29, 0.3), (31, 0.05), (33, 0)), shut=120, wide=1200, q=4.5, beats=0.75, wet=0.35),
         G.steps(1, 30, PULSE, G.low, gate=0.7, velocity=0.5) + G.steps(31, 32, ['0.0. 0... 0... ....'], G.low, gate=0.7, velocity=0.4), -32.5, space=-10, tone={'highpass': 45}, figure=True),
    Part('stone groans', 'bed', made.growl(ratio=1.41, index=3.2, bend=-3, wobble=3), [replace(CELLO[0], start=(b - 1) * 4 + 2, length=5, pitch=p, velocity=0.6) for b, p in ((7, 38), (15, 39), (23, 38), (30, 39))], -38, pan=0.3, space=-2, tone={'highpass': 60, 'lowpass': 900}, pitched=False),
]
RIFF = (7, 1)
SCORE = Score(id='mus.rift.calls', clock=Clock(bpm=60, bars=32), key='D minor', stems=('bed',), chords=G.chords, parts=PARTS, space={'seconds': 3.8, 'dark_hz': 1100}, loudness=LOUDNESS, seed=9861, claims=[
    ('no note of the cello is over E3', lambda s: max(n.pitch for n in CELLO) <= 52), ('the riff, D A B flat, is said in bars 10, 17 and 28', lambda s: motif(CELLO, RIFF) == [10, 17, 28]),
    ('no beat', lambda s: not [p for p in s.parts if p.name in ('kick', 'snap', 'hats')])],
    answers={'muddy': 'the depth is what is asked for: one low note under another, both soft or doubled on purpose', 'outside': 'a figure that keeps to its own notes', 'rubs': 'B flat over A is the riff, and E flat over the deep D its shadow', 'parallels': 'one held fifth, as the pad is'})

if __name__ == '__main__':
    take = asked('M6')
    report(SCORE)
    if take:
        publish(SCORE, take, {'bed': {'category': 'music', 'source': 'recipes/M6/rift_calls.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)',
                                      'listen_for': 'Calls, longer and darker, with the low cello in front. Is it deep enough, and does the middle carry on well?',
                                      'standing': {'SEAM CHANGE': 'the wind is drawn in up to the seam, and the loop begins with a hit and the first call: the floor that opens, as meant'}}}, mixes=[])
