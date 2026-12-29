"""Three pieces for the first half of The Amber Hive, the Siege: a village's evening in its tavern while the Order marches past the door. Each is
one stem, whole alone and as long as it would play, so that the one the owner chooses is finished.

WHAT THEY SHARE
The Queen's Song (`queens_song.py`), D Dorian, sung whole; plucked, blown and rubbed instruments of a tavern and no others: no cello, no pad, nothing
electronic. The player builds under it, so each opens and closes with one or two instruments and only its middle is a full room.

THE THREE, one direction each
  hearth  The room itself. A lute by the fire, a recorder sings, a fiddle takes the rise, then both with a small drum and a tambourine; the
          lute tells the refrain once more alone. 100 BPM, 48 bars.
  round   The dance. The same song in a dance's three eighths, over a dulcimer and a hurdy-gurdy whose string buzzes on the beat; a whistle, a
          fiddle, hands and feet. 98 BPM, 48 bars.
  watch   The late hour, for those who sit up. The song at half its pace, an ocarina and a harp over a rubbed drone, men humming low; and
          under the second verse, far off, the Order's drum. 72 BPM, 40 bars.
"""

from recipes.M4.hour_sketches import LOUDNESS
from recipes.M6.monolith_sketches import Ground, tuned
from recipes.M8.queens_song import CALL, REFRAIN, SONG, Setting, breathing, eighths, second, sung
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, held, line, pitch
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, Score, asked, publish

LUTE, MANDOLIN, HARP, DULCIMER, PLUCKED_BASS, KIT = (0, 24), (16, 25), (0, 46), (0, 15), (0, 32), (128, 0)
RECORDER, FIDDLE, WHISTLE, OCARINA, MEN = (17, 74), (17, 110), (17, 78), (17, 79), (17, 53)
TAMBOURINE = pitch('F#3')


def struck(note, bars):
    return {bar: [note, note + 5, note + 12] for bar in range(1, bars + 1)}


def phrased(low, high, bars):
    """A player who breathes: each four bars swell to their third and sink."""
    points = []
    for first in range(1, bars + 1, 4):
        points += [(first, low), (first + 2.2, high), (first + 3.7, low * 0.85)]
    return tuple([*points, (bars + 1, low)])


def drone(bars, *names, loud=0.6):
    """Taken anew every eight bars, which a loop needs and a wheel does too."""
    return [Note(first * 4, 32, pitch(p), loud) for first in range(0, bars, 8) for p in names]


# hearth ---------------------------------------------------------------------------------------------------------------

VERSE, RISE = [*range(1, 9)], [*range(9, 17)]
H = Setting([8, 6, 7, 8, *VERSE, *RISE, *VERSE, *RISE, *range(9, 17), *range(5, 9)])
H_SONG = sung(SONG, 1, 8, 5) + sung(SONG, 1, 8, 21) + sung(SONG, 9, 16, 29)
H_FIDDLE = sung(SONG, 9, 16, 13) + second(sung(SONG, 1, 8, 21), H.chords) + second(sung(SONG, 9, 16, 29), H.chords)
H_LUTE = ['0.2. 1.3. 2.1. 3.2.', '0.2. 1.3. 2.1. ....']
H_BEAT = ['a... ..1. ..0. 1...', 'a... ..1. ..0. 1.1.']
HEARTH = [
    Part('lute', 'bed', Sampled(*LUTE), tuned(H.steps(1, 36, H_LUTE, H.high, gate=3, velocity=0.5) + H.steps(45, 48, ['0.1. 2.1. 3.1. 2...', '0.2. 1.2. 3.2. 1...'], H.high, gate=3, velocity=0.46),
         ((1, 0.9), (5, 0.8), (13, 0.85), (29, 1), (36, 0.9), (45, 0.8), (49, 0.9))), -27, pan=-0.24, space=-11, lean_ms=-6, figure=True),
    Part('lute alone', 'bed', Sampled(*LUTE), sung(SONG, 9, 16, 37, loud=0.9)
         + H.steps(37, 44, ['0... .... 1... ....'], H.low, gate=8, velocity=0.42), -24, pan=-0.16, space=-10, lean_ms=-6),
    Part('recorder', 'bed', Sampled(*RECORDER, phrased(0.62, 0.86, 48)), H_SONG, -25, pan=0.12, space=-9, lean_ms=-30, tone={'lowpass': 6500}, lead=True),
    Part('fiddle', 'bed', Sampled(*FIDDLE, phrased(0.5, 0.78, 48)), H_FIDDLE, -27, pan=0.28, space=-9, lean_ms=-40, tone={'lowpass': 5500}, lead=True, doubles=('recorder',)),
    Part('hurdy-gurdy', 'bed', made.wheel(), tuned(drone(48, 'D3', 'A3'), ((1, 0.5), (5, 0.7), (21, 1), (36, 1), (41, 0.5), (49, 0.5))), -36, pan=-0.05, space=-9,
         tone={'highpass': 110, 'lowpass': 3200}, figure=True),
    Part('plucked bass', 'bed', Sampled(*PLUCKED_BASS), H.steps(13, 36, ['0... .... 1... ....', '0... .... 1... ..1.'], H.low, gate=4, velocity=0.55), -28, space=-16, lean_ms=-8,
         tone={'highpass': 42}, figure=True),
    Part('small drum', 'bed', made.skin(ring=0.3, slap=0.45), tuned(H.steps(17, 36, H_BEAT, struck(pitch('G2'), 48), velocity=0.46), ((17, 0.7), (21, 0.9), (29, 1), (37, 0.8))), -32,
         pan=0.08, space=-10, tone={'highpass': 75}, pitched=False),
    Part('tambourine', 'bed', Sampled(*KIT), H.steps(21, 36, ['.... 0... .... 0...', '.... 0... .... 0.00'], struck(TAMBOURINE, 48), velocity=0.36), -40, pan=0.34, space=-10,
         tone={'lowpass': 8500}, pitched=False),
    Part('mandolin', 'bed', Sampled(*MANDOLIN), H.steps(29, 36, ['..2. .3.. ..2. .3..', '..2. .3.. 2.3. 1.2.'], H.high, gate=1.4, velocity=0.42), -33, pan=-0.4, space=-10, figure=True),
]

# round ----------------------------------------------------------------------------------------------------------------

DANCE = eighths("""mf D4:3 F4:2 G4:1 A4:3 A4:3 | G4:2 F4:1 E4:2 F4:1 G4:3 C4:3 | D4:3 F4:2 G4:1 A4:3 C5:3 | B4:3 G4:3 A4:5 r:1 |
                   D5:3 C5:2 B4:1 C5:3 A4:3 | G4:2 A4:1 G4:2 F4:1 E4:3 C4:3 | D4:3 F4:2 G4:1 A4:2 G4:1 E4:3 | D4:9 r:3 |
                   A4:3 A4:2 B4:1 C5:3 D5:3 | E5:3 D5:2 C5:1 B4:3 G4:3 | A4:3 A4:2 B4:1 C5:3 A4:3 | B4:3 G4:3 A4:5 r:1 |
                   D5:3 C5:2 B4:1 C5:3 A4:3 | G4:2 A4:1 G4:2 F4:1 E4:3 C4:3 | D4:3 F4:2 G4:1 A4:2 G4:1 E4:3 | D4:9 r:3""")
R = Setting([8, 8, 7, 8, *VERSE, *RISE, 8, 6, 7, 8, *VERSE, *RISE, *range(13, 17), 8, 6, 7, 8])
TURNS = ['0.1 2.3 2.1 3.2', '0.1 2.3 2.1 2..']
HANDS = ['... 0.. ... 0..', '... 0.. ... 0.0']
STEPS = ['a.. ..1 0.. 1..', 'a.. ..1 0.. 1.1']
ROUND = [
    Part('dulcimer', 'bed', Sampled(*DULCIMER), tuned(R.steps(1, 48, TURNS, R.high, gate=2, velocity=0.46, grid=12), ((1, 0.7), (5, 0.8), (13, 0.9), (21, 0.65), (25, 0.9), (33, 1), (41, 0.85), (45, 0.7), (49, 0.7))),
         -28, pan=0.3, space=-10, tone={'lowpass': 6000}, figure=True),
    Part('hurdy-gurdy', 'bed', made.wheel(bright=2200), tuned(drone(48, 'D3', 'A3'), ((1, 0.8), (21, 1), (25, 0.8), (49, 0.8))), -36, pan=-0.1, space=-10, tone={'highpass': 110, 'lowpass': 3000}, figure=True),
    Part('buzzing string', 'bed', made.wheel(bright=4200, rosin=0.12, attack=0.015, release=0.05), R.steps(5, 40, ['0.. 0.0 0.. 0.0'], struck(pitch('D4'), 48), gate=0.7, velocity=0.45, grid=12), -41, pan=-0.1,
         space=-12, tone={'highpass': 300, 'lowpass': 4200}, figure=True),
    Part('low whistle', 'bed', Sampled(*WHISTLE, phrased(0.55, 0.76, 48)), sung(DANCE, 1, 8, 5) + sung(DANCE, 1, 8, 25) + sung(DANCE, 9, 16, 33), -26, pan=-0.2, space=-8, lean_ms=-25, tone={'lowpass': 5200}, lead=True),
    Part('fiddle', 'bed', Sampled(*FIDDLE, phrased(0.55, 0.82, 48)), sung(DANCE, 9, 16, 13) + second(sung(DANCE, 1, 8, 25), R.chords) + second(sung(DANCE, 9, 16, 33), R.chords) + sung(DANCE, 13, 16, 41, loud=0.9), -26.5,
         pan=0.16, space=-9, lean_ms=-35, tone={'lowpass': 5500}, lead=True, doubles=('low whistle',)),
    Part('plucked bass', 'bed', Sampled(*PLUCKED_BASS), R.steps(9, 44, ['0.. ... 1.. ...', '0.. ... 1.. ..1'], R.low, gate=3, velocity=0.55, grid=12), -28, space=-16, lean_ms=-8, tone={'highpass': 42}, figure=True),
    Part('small drum', 'bed', made.skin(ring=0.28, slap=0.5), tuned(R.steps(9, 40, STEPS, struck(pitch('G2'), 48), velocity=0.46, grid=12), ((9, 0.7), (13, 0.9), (21, 1.05), (25, 0.9), (33, 1), (41, 0.8))), -31, pan=0.05,
         space=-10, tone={'highpass': 75}, pitched=False),
    Part('feet', 'bed', made.boom(ring=0.2, drop=0.5, knock=0.6), R.steps(21, 40, ['0.. ... 0.. ...'], struck(pitch('D2'), 48), velocity=0.4, grid=12), -34, space=-10, tone={'highpass': 50}, pitched=False),
    Part('hands', 'bed', made.skin(ring=0.05, slap=2.6, slap_hz=(700, 2400)), R.steps(21, 24, HANDS, struck(pitch('A4'), 48), velocity=0.4, grid=12) + R.steps(33, 40, HANDS, struck(pitch('A4'), 48), velocity=0.36, grid=12), -38,
         pan=-0.3, space=-7, tone={'highpass': 400}, pitched=False),
    Part('tambourine', 'bed', Sampled(*KIT), R.steps(25, 40, ['0.. 0.0 0.. 0.0'], struck(TAMBOURINE, 48), velocity=0.32, grid=12), -41, pan=0.4, space=-10, tone={'lowpass': 8500}, pitched=False),
]

# watch ----------------------------------------------------------------------------------------------------------------

W = Ground([(4, 'D F A E', 'D2 A2', 'D3 A3 E4 F4'), (1, 'D F A C G', 'D2 A2', 'D3 A3 D4 F4'), (1, 'D F A', 'D2 A2', 'D3 A3 F4 A4'), (1, 'C E G F', 'C2 G2', 'C3 G3 C4 E4'), (1, 'C E G', 'C2 G2', 'C3 G3 D4 E4'),
            (1, 'D F A C G', 'D2 A2', 'D3 A3 D4 F4'), (1, 'F A C', 'F2 C3', 'F3 A3 C4 F4'), (1, 'G B D', 'G2 D3', 'G3 B3 D4 G4'), (1, 'A C E', 'A2 E3', 'A3 C4 E4 A4'),
            (1, 'D F A C B', 'D2 A2', 'D3 A3 D4 F4'), (1, 'F A C', 'F2 C3', 'F3 A3 C4 F4'), (1, 'C E G A F', 'C2 G2', 'C3 G3 C4 E4'), (1, 'C E G', 'C2 G2', 'C3 G3 D4 E4'),
            (1, 'D F A G', 'D2 A2', 'D3 A3 D4 F4'), (1, 'A C E G', 'A2 E3', 'A3 C4 E4 G4'), (2, 'D F A', 'D2 A2', 'D3 A3 D4 F4'),
            (1, 'A C E B', 'A2 E3', 'A3 C4 E4 A4'), (1, 'F A C D', 'F2 C3', 'F3 A3 C4 F4'), (1, 'C E G D', 'C2 G2', 'C3 G3 C4 E4'), (1, 'G B D', 'G2 D3', 'G3 B3 D4 G4'),
            (1, 'F A C B', 'F2 C3', 'F3 A3 C4 F4'), (1, 'A C E', 'A2 E3', 'A3 C4 E4 A4'), (1, 'G B D', 'G2 D3', 'G3 B3 D4 G4'), (1, 'A C E', 'A2 E3', 'A3 C4 E4 A4'),
            (1, 'D F A C B', 'D2 A2', 'D3 A3 D4 F4'), (1, 'F A C', 'F2 C3', 'F3 A3 C4 F4'), (1, 'C E G A F', 'C2 G2', 'C3 G3 C4 E4'), (1, 'C E G', 'C2 G2', 'C3 G3 D4 E4'),
            (1, 'D F A G', 'D2 A2', 'D3 A3 D4 F4'), (1, 'A C E G', 'A2 E3', 'A3 C4 E4 G4'), (2, 'D F A', 'D2 A2', 'D3 A3 D4 F4'), (4, 'D F A E', 'D2 A2', 'D3 A3 E4 F4')])
W_MEN = held(line(' | '.join(['r:4'] * 12) + """ | p D3,A3:4 | F3,A3:4 | E3,G3:4 | E3,G3:4 | D3,F3:4 | E3,A3:4 | D3,A3:4 | D3,A3:3 r:1 |
                  mp E3,A3:4 | F3,A3:4 | E3,G3:4 | D3,G3:4 | F3,A3:4 | E3,A3:4 | D3,G3:4 | E3,A3:3 r:1 | D3,A3:4 | F3,A3:4 | E3,G3:4 | E3,G3:4 | D3,F3:4 | E3,A3:4 | p D3,A3:4 | D3,A3:3 r:1 |
                  r:4 | r:4 | r:4 | r:4"""))
MARCH = ['a... ..0. a... ....', 'a... ..0. a... 0.0.']
WATCH = [
    Part('harp', 'bed', Sampled(*HARP), tuned(W.steps(1, 40, ['0... 1... 2... 3...', '0... 2... 1... ....'], W.high, gate=5, velocity=0.46), ((1, 0.8), (5, 0.85), (21, 1), (33, 0.9), (41, 0.8))), -28, pan=-0.24, space=-8,
         lean_ms=-6, figure=True),
    Part('ocarina', 'bed', Sampled(*OCARINA, phrased(0.55, 0.8, 40)), breathing(sung(SONG, 1, 8, 5, slower=2), 16), -25.5, pan=0.1, space=-6, lean_ms=-40, tone={'lowpass': 5000}, lead=True),
    Part('recorder', 'bed', Sampled(*RECORDER, phrased(0.55, 0.8, 40)), breathing(sung(SONG, 9, 16, 21, slower=2), 16), -25.5, pan=0.1, space=-6, lean_ms=-40, tone={'lowpass': 5500}, lead=True),
    Part('low fiddle', 'bed', Sampled(*FIDDLE, phrased(0.4, 0.62, 40)), second(sung(SONG, 13, 16, 29, slower=2), W.chords), -31, pan=0.3, space=-6, lean_ms=-50, tone={'lowpass': 4200}),
    Part('men humming', 'bed', Sampled(*MEN, ((1, 0.4), (13, 0.4), (17, 0.6), (21, 0.55), (29, 0.8), (35, 0.6), (37, 0.4), (41, 0.4))), W_MEN, -30, pan=-0.08, space=-6, lean_ms=-140, tone={'highpass': 90, 'lowpass': 2600}),
    Part('hurdy-gurdy', 'bed', made.wheel(bright=1500, turns=1.2, rosin=0.03, attack=1.2, release=1.4), tuned(drone(40, 'D3', 'A3'), ((1, 1), (21, 0.8), (33, 1), (41, 1))), -35, pan=0, space=-7, tone={'highpass': 100, 'lowpass': 2200}, figure=True),
    Part("the Order's drum", 'bed', made.skin(ring=0.55, slap=0.2, glide=0.12), tuned(W.steps(19, 36, MARCH, struck(pitch('D2'), 40), velocity=0.5), ((19, 0.15), (24, 0.6), (30, 1), (34, 0.6), (37, 0.15))), -32, pan=0.35, space=-1,
         tone={'highpass': 45, 'lowpass': 900}, pitched=False),
]

MODE = ('only the notes of D Dorian', lambda s: all(n.pitch % 12 in {0, 2, 4, 5, 7, 9, 11} for p in s.parts if p.pitched for n in p.notes))
ANSWERS = {
    'rubs': 'a drone on D and A under a tune that walks by steps, as a hurdy-gurdy has it',
    'outside': 'the drone, or a figure that rings on',
    'parallels': 'the second voice goes in thirds and sixths with the tune, and the lute strikes the bass with it, as players of a tavern do',
    'muddy': 'open fifths of the drone and of the lute\'s low strings, soft',
}


def sketch(number, bpm, ground, parts, claims, space):
    return Score(id=f'mus.siege.sketch.{number}', clock=Clock(bpm=bpm, bars=ground.bars), key='D Dorian', stems=('bed',), chords=ground.chords, parts=parts,
                 space=space, loudness=LOUDNESS, seed=9900 + number, claims=[MODE, *claims], answers=ANSWERS)


ROOM = {'seconds': 1.5, 'dark_hz': 2400}
SCORES = {
    'hearth': sketch(1, 100, H, HEARTH, [("the hive's four notes open each verse", lambda s: motif(H_SONG, CALL) and motif(H_SONG, CALL)[0] == 5), ('the recorder sings the refrain in each verse and in the full room',
        lambda s: motif(H_SONG, REFRAIN) == [9, 25, 33])], ROOM),
    'round': sketch(2, 98, R, ROUND, [('no bar is without the dulcimer', lambda s: len({int(n.start // 4) for n in ROUND[0].notes}) == 48)], ROOM),
    'watch': sketch(3, 72, W, WATCH, [('the drum is far off, and gone before the piece comes round', lambda s: max(n.end for n in WATCH[-1].notes) <= 36 * 4)], {'seconds': 2.4, 'dark_hz': 1700}),
}
LISTEN_FOR = {
    'hearth': 'A tavern room: lute, recorder, fiddle, a small drum. Is it the village on this map, and is it calm enough to build by for an hour?',
    'round': 'The same song as a dance in threes, with hurdy-gurdy, dulcimer, hands and feet. Is it lively or restless?',
    'watch': "The song at half its pace, late in the night, and the Order's drum far off from 1:00 on. Is it still a tavern, and is the drum heard as the army?",
}

if __name__ == '__main__':
    import os

    take, only = asked('M8'), os.environ.get('ONLY', '').split()
    for key, score in SCORES.items():
        if only and key not in only:
            continue
        report(score)
        if take:
            publish(score, take, {'bed': {'category': 'music', 'source': 'recipes/M8/siege_sketches.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)',
                                          'listen_for': LISTEN_FOR[key]}}, mixes=[])
