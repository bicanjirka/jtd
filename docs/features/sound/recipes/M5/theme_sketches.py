"""Four sketches for the game's main theme, heard in the menu: D, 16 bars each, one tune in four settings. The owner asked for a
main theme that flows into each level's own music.

THE TUNE, the same in all four, so that only the setting is compared
   1- 4  The Ridge's motif as its first round had it, D A G A B A E, and a walk down that stays open.
   5- 8  The motif again, up to C this time.
   9-12  The Keeper's turn, A D F and down by D and C to B flat, then a step higher.
  13-16  The high F held and walked down; the motif's first notes once more, open on E, from which bar 1 follows.
So the game's own tune is what both levels' music was cut from, and either can follow it. B is natural over G and flat over B flat.

THE FOUR
  tale     A story begins: a solo cello over a harp's figure and low strings, violins with it from bar 9. 72 BPM.
  night    Downtempo and electronic: a soft beat at half time, a warm late bass, an echoing plucked figure; the cello far off. 80 BPM.
  banner   Walls and towers: horns say the tune over short cellos and drums, strings and voices join them from bar 9. 98 BPM.
  toys     The small beings with faces: a kalimba and plucked strings, a clarinet says the tune, a cello answers. 100 BPM.
"""

from dataclasses import replace

from recipes.M2.sketches import chords
from recipes.M3.keeper_sketches import waves
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, held, line, patterns, pitch, pools
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, Score, asked, publish

BARS = 16
LOUDNESS = -21.6
"""Three over a level's calm music: nothing else plays in the menu but what a card's place adds."""
MOTIF = (7, -2, 2, 2, -2, -5)
TURN = (5, 3, -3, -2, -2)

CHORDS = """D F A C E G | G B D A E | F A C E D | A C E G | D F A C E G | F A C E B | C E G D F | A C E G D |
            D F A C E | Bb D F A C | C E G D B | A C E G D | Bb D F A C E | C E G D B | D F A C E G | A C E G D"""
TUNE = line("""mf D4:1 A4:2 G4:.5 A4:.5 | B4:2.5 A4:.5 E4:1 | F4:1.5 E4:.5 D4:1 C4:1 | mp E4:3 r:1 |
               mf D4:1 A4:2 G4:.5 A4:.5 | C5:2.5 B4:.5 A4:1 | G4:1.5 F4:.5 E4:1 D4:1 | mp E4:3 r:1 |
               mf A4:1 D5:1 F5:2 | D5:1 C5:1 Bb4:2 | G4:1 C5:1 E5:2 | D5:1 C5:1 A4:1 r:1 |
               f F5:2.5 E5:.5 D5:1 | mf E5:2 D5:1 C5:1 | mp D4:1 A4:2 G4:1 | E4:3 r:1""")
CHORD_NOTES = pools("""A3 D4 F4 A4 | B3 D4 G4 B4 | A3 C4 F4 A4 | G3 C4 E4 A4 | A3 D4 F4 A4 | A3 E4 A4 C5 | G3 C4 E4 G4 | A3 C4 E4 G4 |
                       A3 D4 F4 A4 | Bb3 D4 D5 F5 | G3 C4 E4 G4 | A3 C4 G4 C5 | Bb3 D4 F4 A4 | G3 C4 E4 G4 | A3 D4 F4 A4 | A3 C4 E4 G4""")
ROOTS = 'D2 G1 F1 A1 D2 F1 C2 A1 D2 Bb1 C2 A1 Bb1 C2 D2 A1'.split()
BASS = held(line(' | '.join(f'mp {r}:4' for r in ROOTS)))
FIFTHS = pools(' | '.join(f'{r} {f}' for r, f in zip(ROOTS, 'A2 D2 C2 E2 A2 C2 G2 E2 A2 F2 G2 E2 F2 G2 A2 E2'.split())))
MIDDLE = held(line("""mp F3,A3,D4:4 | G3,B3,E4:4 | A3,C4:4 | A3,C4,G4:4 | F3,A3,D4:4 | F3,A3:4 | G3,C4:4 | G3,A3,E4:4 |
                      F3,A3,D4:4 | F3,Bb3,D4:4 | E3,G3,C4:4 | G3,A3,E4:4 | Bb3,D4:4 | G3,C4,E4:4 | F3,A3,D4:4 | E3,A3,C4:4"""))
DRUM = {bar: [pitch('A1'), pitch('D2')] for bar in range(1, BARS + 1)}


def moved(notes, semitones, first=1, last=BARS, loud=1.0):
    return [replace(n, pitch=n.pitch + semitones, velocity=n.velocity * loud) for n in notes if (first - 1) * 4 <= n.start < last * 4]


def echoed(notes, later=(0, 0.75, 1.5), loud=(1, 0.5, 0.27)):
    return sorted((Note((n.start + s) % (BARS * 4), n.length, n.pitch, n.velocity * v) for n in notes for s, v in zip(later, loud)), key=lambda n: (n.start, n.pitch))


GROWS = ((1, 0.55), (5, 0.66), (9, 0.74), (13, 0.95), (15, 0.7), (17, 0.55))

TALE = [
    Part('solo cello', 'bed', Sampled(17, 42, ((1, 0.7), (4, 0.62), (5, 0.72), (8, 0.66), (9, 0.78), (13, 0.98), (15, 0.74), (17, 0.7))), moved(TUNE, -12), -23.5, pan=-0.06,
         space=-9, lean_ms=-60, tone={'highpass': 55}, lead=True),
    Part('harp', 'bed', Sampled(0, 46), patterns('a b a c a b a c d b d c d b a c', {'a': '0.1. 2.3. 2.1. 2.1.', 'b': '0.1. 2.3. 2.1. ....', 'c': '0.1. 2.1. 0... ....',
         'd': '0.2. 1.3. 2.3. 1.2.'}, CHORD_NOTES, gate=3, velocity=0.46), -28, pan=0.25, space=-8, lean_ms=-6, figure=True),
    Part('low strings', 'bed', Sampled(41, 49, GROWS), MIDDLE, -29, pan=0.12, space=-9, lean_ms=-160, tone={'highpass': 90}),
    Part('basses', 'bed', Sampled(51, 49, GROWS), BASS, -29.5, space=-14, lean_ms=-170, tone={'highpass': 34}),
    Part('violins', 'bed', Sampled(21, 49, ((1, 0.5), (9, 0.6), (13, 0.92), (15, 0.6), (17, 0.5))), moved(TUNE, 0, 9, 14), -28, pan=-0.28, space=-6, lean_ms=-150, doubles=('solo cello',)),
    Part('glass', 'bed', made.glass(attack=0.6, release=2.2), line('r:4 | r:4 | r:4 | r:2 A5:2 | r:4 | r:4 | r:4 | r:2 G5:2 | r:4 | r:4 | r:4 | r:2 E5:2 | r:4 | r:4 | r:4 | r:2 A5:2'),
         -40, pan=-0.35, space=-3, tone={'highpass': 300}, figure=True),
]

NIGHT = [
    Part('cello', 'bed', Sampled(17, 42, waves(0.6, 0.9, 4)), moved(TUNE, -12), -25, pan=0.08, space=-5, lean_ms=-80, tone={'highpass': 60}, lead=True),
    Part('pad', 'bed', made.pad(bright=880, attack=0.9, release=1.2, cents=6), MIDDLE, -27, space=-8, lean_ms=-150, tone={'highpass': 130}),
    Part('warm bass', 'bed', made.pulse(shut=150, wide=420, close_ms=300, release=0.16, cents=3), patterns('a b ' * 8, {'a': 'a... ..0. .... 0...', 'b': 'a... ..0. ..1. ....'},
         FIFTHS, gate=2.6, velocity=0.5), -25.5, space=None, tone={'highpass': 36}, figure=True),
    Part('kick', 'bed', made.boom(ring=0.4, knock=0.35), patterns('a b ' * 8, {'a': 'a... .... ..0. ....', 'b': 'a... .... ..0. ..0.'}, DRUM, velocity=0.6), -27, space=-20,
         tone={'highpass': 38}, pitched=False),
    Part('hand', 'bed', made.skin(ring=0.24, slap=0.8), patterns('a ' * 16, {'a': '.... a... .... a...'}, DRUM, velocity=0.5), -31, pan=0.06, space=-9, tone={'highpass': 150}, pitched=False),
    Part('seeds', 'bed', made.seeds(), patterns('a ' * 16, {'a': '0.a. 0.a. 0.a. 0.a0'}, DRUM, velocity=0.42), -37, pan=0.32, space=-16, pitched=False),
    Part('echoing figure', 'bed', made.plucked(ring=1.5, bright=1700, damp=0.55), echoed(patterns('a b ' * 8, {'a': '1... ..2. ..3. ....', 'b': '.... 3... ..2. ....'}, CHORD_NOTES, gate=2,
         velocity=0.48)), -29, pan=-0.28, space=-7, figure=True),
    Part('rubbed glass', 'bed', made.glass(attack=0.7, release=1.4), held(line('p A4:4 | B4:4 | C5:4 | C5:4 | A4:4 | A4:4 | G4:4 | A4:4 | A4:4 | D5:4 | G4:4 | A4:4 | D5:4 | G4:4 | A4:4 | A4:4')),
         -35, pan=0.3, space=-5, figure=True),
]

RISES = ((1, 0.68), (5, 0.76), (9, 0.84), (13, 0.98), (15, 0.8), (17, 0.68))
BANNER = [
    Part('horns', 'bed', Sampled(17, 60, RISES), moved(TUNE, -12), -23, pan=-0.12, space=-8, lean_ms=-45, tone={'shelves': ((1800, 3),)}, lead=True),
    Part('short cellos', 'bed', Sampled(41, 48, ((1, 0.8), (17, 0.8))), patterns('a a a b ' * 4, {'a': 'a.0. 0.1. 0.0. 1.0.', 'b': 'a.0. 0.1. a.1. 0...'}, pools(' | '.join(
        f'{r[:-1]}{int(r[-1]) + 1} {f[:-1]}{int(f[-1]) + 1}' for r, f in zip(ROOTS, 'A2 D2 C2 E2 A2 C2 G2 E2 A2 F2 G2 E2 F2 G2 A2 E2'.split()))), gate=0.8, velocity=0.6), -26.5,
         pan=0.26, space=-13, lean_ms=-20, tone={'highpass': 70}, figure=True),
    Part('basses', 'bed', Sampled(51, 48, RISES), BASS, -28, space=-15, lean_ms=-70, tone={'highpass': 36}),
    Part('strings', 'bed', Sampled(31, 49, RISES), MIDDLE, -29.5, pan=-0.24, space=-9, lean_ms=-140),
    Part('violins', 'bed', Sampled(21, 48, RISES), moved(TUNE, 0, 9, 14), -26.5, pan=-0.2, space=-8, lean_ms=-55, doubles=('horns',)),
    Part('voices', 'bed', Sampled(17, 52, RISES), [n for n in MIDDLE if 32 <= n.start < 56], -29.5, space=-4, lean_ms=-170, doubles=('strings',), tone={'highpass': 180, 'lowpass': 5000}),
    Part('low drum', 'bed', Sampled(0, 116), patterns('a a a b a a a c d a d b d d a b', {'a': 'a... .... 0... ....', 'b': 'a... ..0. a... 0.0.', 'c': 'a... .... ..0. a.a.', 'd': 'a... ..0. 0... ..0.'},
         DRUM, velocity=0.62), -26, space=-13, tone={'highpass': 38}, pitched=False),
    Part('mid drum', 'bed', Sampled(0, 117), patterns('. . . a . . . a b b b a b b . a', {'a': '.... .... 1.1. 1.a.', 'b': '..1. .... ..1. 1...'}, {b: [pitch('D2'), pitch('A2')] for b in DRUM},
         velocity=0.5), -31, pan=0.2, space=-11, pitched=False),
]

TOYS = [
    Part('clarinet', 'bed', Sampled(17, 71, waves(0.6, 0.86, 4)), [n for n in TUNE if n.start < 32 or n.start >= 48], -25, pan=-0.16, space=-9, lean_ms=-40, lead=True),
    Part('answering cello', 'bed', Sampled(17, 42, waves(0.62, 0.88, 4)), moved(TUNE, -12, 9, 12), -25, pan=0.18, space=-9, lean_ms=-60, tone={'highpass': 60}),
    Part('kalimba', 'bed', Sampled(0, 108), patterns('a b a c ' * 4, {'a': '0.2. 3.2. 1.2. 3...', 'b': '0.2. 3.2. 1... 2...', 'c': '0.2. 3... 2.1. ....'}, CHORD_NOTES, gate=2, velocity=0.56), -26,
         pan=0.24, space=-10, figure=True),
    Part('plucked basses', 'bed', Sampled(50, 45), patterns('a a a b ' * 4, {'a': 'a... .... 1... ....', 'b': 'a... .... 1... 0...'}, FIFTHS, gate=2, velocity=0.62), -26, space=-12, lean_ms=-8,
         tone={'highpass': 38}, figure=True),
    Part('plucked violas', 'bed', Sampled(30, 45), patterns('a ' * 16, {'a': '.... 1... .... 1...'}, {b: p[:3] for b, p in CHORD_NOTES.items()}, gate=2, velocity=0.5), -30, pan=-0.3, space=-9, figure=True),
    Part('soft strings', 'bed', Sampled(31, 49, waves(0.42, 0.6, 8)), MIDDLE, -32, pan=-0.1, space=-8, lean_ms=-150),
    Part('wood', 'bed', Sampled(0, 115), patterns('a a a b ' * 4, {'a': '.... ..0. .... ....', 'b': '.... ..0. .... 0.0.'}, {b: [pitch('A4')] for b in DRUM}, velocity=0.4), -36, pan=0.36, space=-9, pitched=False),
]

NOTES = ('only the notes of D Dorian, and B flat', lambda s: all(n.pitch % 12 in {0, 2, 4, 5, 7, 9, 10, 11} for p in s.parts if p.pitched for n in p.notes))
SAYS = ('the tune says the Ridge\'s motif from bar 1 and the Keeper\'s turn from bar 9', lambda s: motif(TUNE, MOTIF) == [1] and motif(TUNE, TURN) == [9])


def sketch(number, bpm, parts, answers):
    return Score(id=f'mus.menu.sketch.{number}', clock=Clock(bpm=bpm, bars=BARS), key='D', stems=('bed',), chords=chords(CHORDS), parts=parts,
                 space={'seconds': 2.8, 'dark_hz': 1800}, loudness=LOUDNESS, seed=9500 + number, claims=[NOTES, SAYS], answers=answers)


SCORES = {'tale': sketch(1, 72, TALE, {}), 'night': sketch(2, 80, NIGHT, {'outside': 'an echo of the chord before, half a beat into the next'}), 'banner': sketch(3, 98, BANNER, {}), 'toys': sketch(4, 100, TOYS, {})}
LISTEN_FOR = {
    'tale': 'A cello tells it over a harp. Does it say that something begins, or is it too quiet for a main theme?',
    'night': 'The slow electronic one. Is it the game, or only its evening?',
    'banner': 'Horns and drums, the largest of the four. Is it a tower defence, or too much for a menu?',
    'toys': 'Small and light, for the beings with faces. Does it fit levels as serious as these?',
}

if __name__ == '__main__':
    take = asked('M5')
    for key, score in SCORES.items():
        report(score)
        if take:
            publish(score, take, {'bed': {'category': 'music', 'source': 'recipes/M5/theme_sketches.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)',
                                          'listen_for': LISTEN_FOR[key]}})
