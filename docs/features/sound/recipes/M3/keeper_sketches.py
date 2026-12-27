"""Three sketches for the Keeper of Hours, D minor at 80 BPM, 16 bars each (48 s): whole small settings, not bare tunes, since
what is asked of them is how they bear his fight and run backward.

WHY 80 BPM
A turn of time lasts 1.5 s. The music runs backward that long and then goes on from there, so it is 3 s behind where it would
have been: one bar at 80 BPM, to the sample. Whenever the turn begins, the beat after it falls where it would have fallen. The
long turn, 4.5 s, costs three bars the same way. Only the glass (4.8 s) does not fit, and there the last part begins anew.

WHY FOUR STEMS
  held, held2      bowed and sung: every note swells and falls again, so that it has much the same shape from either end
  struck, struck2  plucked and beaten: from behind, each is a swell that breaks off; they can fall silent while time turns
  The first of each is the whole fight's. `struck2` comes as he stands, `held2` as the glass has turned.

THE THREE
  mirror  A cello alone over low strings. Bars 9 to 16 are bars 1 to 8 read backward, tune, bass and chords: it climbs from D3 to
          F4 and goes home by the same steps. All that was given is taken back.
  sand    Slow and electronic: a low pulse, a half-time beat, a plucked figure that turns round on itself, wide pads, and the
          cello far off in long notes.
  wheels  A ground of four bars, D C B flat A, that never changes, and a round over it: the violas say what the cello said four
          bars before. Wood, a music box, plucked basses: wheels of a clock, of different size, that all fit.
"""

from dataclasses import replace

from recipes.M2.sketches import chords
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import held, line, patterns, pitch, pools
from recipes.music.review import report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, Score, asked, publish

BARS = 16
BEATS = BARS * 4
CLOCK = Clock(bpm=80, bars=BARS)
STEMS = ('held', 'struck', 'struck2', 'held2')
DRUM = {bar: [pitch('A1'), pitch('D2')] for bar in range(1, BARS + 1)}
TOM = {bar: [pitch('A2'), pitch('D3')] for bar in range(1, BARS + 1)}


def waves(low, high, bars=2):
    """Loudness that rises and falls evenly every `bars`: the same curve from either end."""
    points = [(1 + bars * i / 2, high if i % 2 else low) for i in range(BARS * 2 // bars + 1)]
    return tuple(points)


def mirrored(notes, beats=BEATS):
    """The notes, and after them the same read backward, up to `beats`."""
    return sorted(notes + [replace(n, start=beats - n.end) for n in notes], key=lambda n: (n.start, n.pitch))


def there_and_back(text):
    bars = [bar.strip() for bar in text.split('|')]
    return ' | '.join(bars + bars[::-1])


def raised(notes, by):
    return [replace(n, pitch=n.pitch + by) for n in notes]


# mirror ---------------------------------------------------------------------------------------------------------------

M_CHORDS = there_and_back('D F A | G Bb D | Bb D F | A C E | F A C | G Bb D | D F A | A C# E')
M_TUNE = mirrored(line('mf D3:3 A3:1 | G3:2 A3:2 | Bb3:3 A3:1 | E3:3 A3:1 | F3:1 C4:3 | Bb3:2 C4:2 | f D4:3 E4:1 | F4:1 E4:3'))
M_BASS = held(mirrored(line('mf D2:4 | G2:4 | Bb1:4 | A1:4 | F2:4 | G2:4 | D2:4 | A1:4')))
M_INNER = held(mirrored(line('mp F3,A3,D4:4 | D3,G3,D4:4 | D3,F3,D4:4 | E3,A3,C4:4 | A3,C4,F4:4 | G3,Bb3,D4:4 | F3,A3,D4:4 | E3,A3,C#4:4')))
M_POOL = pools(there_and_back('D2 A2 D3 | G2 D3 G3 | Bb1 F2 Bb2 | A1 E2 A2 | F2 C3 F3 | G2 D3 G3 | D2 A2 D3 | A1 E2 A2'))
M_RUN = pools(there_and_back('D3 F3 A3 D4 | G3 Bb3 D4 G4 | F3 Bb3 D4 F4 | E3 A3 C4 E4 | F3 A3 C4 F4 | G3 Bb3 D4 G4 | F3 A3 D4 F4 | E3 A3 C#4 E4'))

MIRROR = [
    Part('cello', 'held', Sampled(17, 42, waves(0.7, 0.98)), M_TUNE, -22, pan=0.08, space=-9, lean_ms=-70, tone={'highpass': 55},
         lead=True, doubles=('violins',)),
    Part('low strings', 'held', Sampled(51, 49, waves(0.55, 0.8)), M_BASS, -27, space=-13, lean_ms=-120, tone={'highpass': 34}),
    Part('violas', 'held', Sampled(31, 49, waves(0.45, 0.72)), M_INNER, -29.5, pan=-0.25, space=-8, lean_ms=-140, tone={'highpass': 150}),
    Part('plucked basses', 'struck', Sampled(50, 45), patterns('a ' * 16, {'a': 'a... ..0. 1... 2...'}, M_POOL, velocity=0.62), -27, pan=0.1,
         space=-13, lean_ms=-12, tone={'highpass': 36}, figure=True),
    Part('harp', 'struck', Sampled(0, 46), patterns('a b ' * 8, {'a': '0... ..1. 2... 3...', 'b': '0... ..1. 3... 2...'}, M_RUN, velocity=0.55), -29, pan=-0.3,
         space=-10, lean_ms=-6, figure=True),
    Part('heart', 'struck', made.skin(ring=0.6, slap=0.35), patterns('a ' * 16, {'a': 'a... .... .... ..0.'}, DRUM, velocity=0.55), -29,
         space=-12, tone={'highpass': 40}, pitched=False),
    Part('plucked cellos', 'struck2', Sampled(40, 45), patterns('a ' * 16, {'a': 'a.1. 2.3. 2.1. 3.1.'}, M_RUN, velocity=0.6), -27, pan=0.3,
         space=-13, lean_ms=-10, figure=True),
    Part('great drum', 'struck2', Sampled(0, 116), patterns('a b ' * 8, {'a': 'a... .... ..0. ....', 'b': 'a... ..0. a... ..0.'}, DRUM, velocity=0.7),
         -26.5, space=-12, tone={'highpass': 40}, pitched=False),
    Part('violins', 'held2', Sampled(21, 49, waves(0.7, 0.98)), raised(M_TUNE, 12), -25, pan=-0.2, space=-8, lean_ms=-120, doubles=('cello',)),
    Part('horns', 'held2', Sampled(17, 60, waves(0.5, 0.8, 4)), raised(M_BASS, 12), -27, pan=-0.12, space=-8, lean_ms=-60,
         tone={'highpass': 70}, doubles=('low strings',)),
]

# sand -----------------------------------------------------------------------------------------------------------------

S_CHORDS = ' | '.join(['D F A C E | D F A C E | Bb D F A | Bb D F A | G Bb D F A | G Bb D F A | A C E G D | A C E G D'] * 2)
S_TUNE = line("""mp A3:4~ | A3:2 D4:2 | mf F4:4 | D4:3 C4:1 | Bb3:4~ | Bb3:2 F3:2 | G3:4 | A3:3 r:1 |
                 mp D4:4~ | D4:2 E4:2 | mf F4:3 A4:1 | G4:2 F4:2 | D4:4~ | D4:2 Bb3:2 | A3:2 G3:2 | E3:3 r:1""")
S_PAD = held(line(' | '.join(['mp F3,A3,C4,E4:4 | F3,A3,C4,E4:4 | F3,A3,D4:4 | F3,A3,D4:4 | F3,Bb3,D4:4 | F3,Bb3,D4:4 | E3,G3,C4,D4:4 | E3,G3,C4:4'] * 2)))
S_LOW = pools(' | '.join(['D2 A2 | D2 A2 | Bb1 F2 | Bb1 F2 | G1 D2 | G1 D2 | A1 E2 | A1 E2'] * 2))
S_TURN = pools(' | '.join(['D4 A4 C5 E5 | D4 A4 C5 E5 | D4 F4 A4 D5 | D4 F4 A4 D5 | D4 F4 Bb4 D5 | D4 F4 Bb4 D5 | E4 G4 C5 D5 | E4 G4 A4 C5'] * 2))

SAND = [
    Part('cello', 'held', Sampled(17, 42, waves(0.62, 0.95)), S_TUNE, -23.5, pan=0.1, space=-5, lean_ms=-80, tone={'highpass': 60}, lead=True),
    Part('pad', 'held', made.pad(bright=900, attack=1.1, release=1.1, cents=5), S_PAD, -26.5, space=-9, tone={'highpass': 130}),
    Part('rubbed glass', 'held', made.glass(attack=0.8, release=0.8), held(line(' | '.join(
        ['p A4:4~ | A4:4 | p A4:4~ | A4:4 | p Bb4:4~ | Bb4:4 | p G4:4~ | G4:4'] * 2))), -33, pan=-0.3, space=-6),
    Part('low pulse', 'struck', made.pulse(shut=170, wide=700, close_ms=220, release=0.12, cents=3),
         patterns('a b ' * 8, {'a': 'a..0 ..0. a... ..0.', 'b': 'a..0 ..0. a... 1.0.'}, S_LOW, gate=1.4, velocity=0.6), -25.5, space=None,
         tone={'highpass': 34}, figure=True),
    Part('kick', 'struck', made.boom(ring=0.42, knock=0.5), patterns('a b ' * 8, {'a': 'a... ..0. .... ....', 'b': 'a... ..0. ...0 ....'}, DRUM, velocity=0.7),
         -26, space=-24, tone={'highpass': 38}, pitched=False),
    Part('clap of sand', 'struck', made.seeds(low=1300, high=5200, ms=120), patterns('a ' * 16, {'a': '.... .... a... ....'}, DRUM, velocity=0.7),
         -33, pan=0.05, space=-9, pitched=False),
    Part('turning figure', 'struck', made.plucked(ring=1.6, bright=1700, damp=0.5), patterns('a b ' * 8, {'a': '0.1. 2.3. 2.1. 0...', 'b': '..1. 2.3. 2.1. ....'}, S_TURN, velocity=0.5),
         -28.5, pan=-0.28, space=-7, figure=True),
    Part('running sand', 'struck2', made.seeds(), patterns('a ' * 16, {'a': '0.a0 0.a0 0.a0 0.a0'}, DRUM, velocity=0.45), -35, pan=0.35, space=-16,
         lean_ms=4, pitched=False),
    Part('second beat', 'struck2', Sampled(0, 116), patterns('a b ' * 8, {'a': 'a... ..0. a... ....', 'b': 'a... ..0. a.0. ..0.'}, DRUM, velocity=0.66), -26,
         space=-13, tone={'highpass': 42}, pitched=False),
    Part('second figure', 'struck2', made.pulse(shut=350, wide=2300, close_ms=130), patterns('a ' * 16, {'a': '1.0. 1.2. 1.0. 2.1.'}, S_TURN, gate=0.8, velocity=0.5),
         -31, pan=0.3, space=-12, tone={'highpass': 180}, figure=True),
    Part('voices', 'held2', Sampled(17, 52, waves(0.5, 0.85, 4)), S_PAD, -26.5, space=-4, lean_ms=-170, tone={'highpass': 160, 'lowpass': 5000}, doubles=('pad',)),
    Part('high cellos', 'held2', Sampled(41, 49, waves(0.6, 0.95)), raised(S_TUNE, 12), -25, pan=-0.15, space=-7, lean_ms=-130, doubles=('cello',)),
]

# wheels ---------------------------------------------------------------------------------------------------------------

W_CHORDS = ' | '.join(['D F A | C E G | Bb D F | A C# E'] * 4)
LOW = 'D3:2 F3:2 | E3:3 G3:1 | F3:2 D3:2 | E3:2 C#3:2'
MIDDLE = 'A3:3 D4:1 | C4:2 G3:2 | Bb3:3 D4:1 | C#4:3 r:1'
QUICK = 'F4:1 E4:.5 D4:.5 A3:2 | E4:1 D4:.5 C4:.5 G3:2 | D4:1 C4:.5 Bb3:.5 F4:2 | E4:1 F4:.5 E4:.5 C#4:2'
HIGH = 'A4:3 F4:1 | G4:2 E4:2 | F4:3 D4:1 | E4:3 r:1'
W_FIRST = line(' | '.join(['mf ' + LOW, MIDDLE, QUICK, 'f ' + HIGH]))
W_SECOND = line(' | '.join(['mf ' + HIGH, LOW, MIDDLE, QUICK]))
W_GROUND = pools(' | '.join(['D2 A2 D3 | C2 G2 C3 | Bb1 F2 Bb2 | A1 E2 A2'] * 4))
W_BOX = pools(' | '.join(['D5 F5 A5 | C5 E5 G5 | Bb4 D5 F5 | A4 C#5 E5'] * 4))
W_WOOD = {bar: [pitch('E5'), pitch('B4')] for bar in range(1, BARS + 1)}
W_ENGINE = pools(' | '.join(['D3 A3 D4 F4 | C3 G3 C4 E4 | Bb2 F3 Bb3 D4 | A2 E3 A3 C#4'] * 4))

WHEELS = [
    Part('cello', 'held', Sampled(17, 42, waves(0.72, 0.98)), W_FIRST, -22, pan=0.18, space=-10, lean_ms=-65, tone={'highpass': 55}, lead=True),
    Part('violas', 'held', Sampled(17, 41, waves(0.62, 0.88)), W_SECOND, -25, pan=-0.25, space=-9, lean_ms=-65, tone={'highpass': 90}),
    Part('low strings', 'held', Sampled(51, 49, waves(0.5, 0.76)), line(' | '.join(['mf D2:4 | C2:4 | Bb1:4 | A1:4'] * 4)), -28, space=-13, lean_ms=-120,
         tone={'highpass': 34}, doubles=('plucked basses',)),
    Part('plucked basses', 'struck', Sampled(50, 45), patterns('a ' * 16, {'a': 'a... ..1. ..2. ..1.'}, W_GROUND, velocity=0.62), -26.5, space=-14, lean_ms=-12,
         tone={'highpass': 36}, figure=True),
    Part('wood', 'struck', made.struck((1, 2.6, 4.9), (1, 0.35, 0.15), ring=0.12, mallet=0.3, mallet_hz=(900, 4200)),
         patterns('a ' * 16, {'a': 'a..0 ..1. a..0 ..1.'}, W_WOOD, velocity=0.5), -33, pan=0.3, space=-14, pitched=False),
    Part('music box', 'struck', Sampled(0, 10), patterns('a b ' * 8, {'a': 'a..1 ..2. 1... ....', 'b': 'a..1 ..2. 1..0 ..1.'}, W_BOX, velocity=0.5), -30, pan=-0.3,
         space=-8, lean_ms=-3, figure=True),
    Part('short cellos', 'struck2', Sampled(41, 48, ((1, 0.85), (17, 0.85))), patterns('a b ' * 8, {'a': 'a.0. 1.0. 2.0. 1.0.', 'b': 'a.0. 1.0. 2.0. 3.1.'}, W_ENGINE, gate=1.3, velocity=0.6),
         -26, pan=0.28, space=-13, lean_ms=-35, figure=True),
    Part('great drum', 'struck2', Sampled(0, 116), patterns('a a a b ' * 4, {'a': 'a..0 ..0. ....  ....', 'b': 'a..0 ..0. a..0 ..0.'}, DRUM, velocity=0.7), -26.5,
         space=-12, tone={'highpass': 40}, pitched=False),
    Part('mid drum', 'struck2', Sampled(0, 117), patterns('a ' * 16, {'a': '.... .... 1..0 ..0.'}, TOM, velocity=0.5), -30, pan=-0.2, space=-12,
         tone={'highpass': 70}, pitched=False),
    Part('violins', 'held2', Sampled(21, 49, waves(0.7, 0.98)), raised(W_FIRST, 12), -25, pan=-0.12, space=-8, lean_ms=-120, doubles=('cello',)),
    Part('horns', 'held2', Sampled(17, 60, waves(0.55, 0.85, 4)), line(' | '.join(['mf F3:4 | E3:4 | D3:4 | E3:4'] * 4)), -27.5, pan=0.1, space=-8,
         lean_ms=-60, tone={'highpass': 80}),
]


def sketch(number, name, harmony, parts, answers, claims=()):
    return Score(id=f'mus.keeper.sketch.{number}', clock=CLOCK, key='D minor', stems=STEMS, chords=chords(harmony), parts=parts,
                 space={'seconds': 2.6, 'dark_hz': 1300}, loudness=-18, seed=9300 + number, answers=answers,
                 claims=[(f'{name}: {told}', kept) for told, kept in claims])


def backward(notes):
    return sorted((round(BEATS - n.end, 6), n.length, n.pitch) for n in notes)


SCORES = {
    'mirror': sketch(1, 'mirror', M_CHORDS, MIRROR, {
        'rubs': 'one beat at each side of the middle: the tune leans on F over the held E and falls to it, or rises from it',
        'outside': 'the A is the step between B flat and the next bar; from behind it is the step before it'}, [
        ('tune, bass and chords are the same read backward',
         lambda s: all(backward(p) == sorted((round(n.start, 6), n.length, n.pitch) for n in p) for p in (M_TUNE, M_BASS, M_INNER)))]),
    'sand': sketch(2, 'sand', S_CHORDS, SAND, {}),
    'wheels': sketch(3, 'wheels', W_CHORDS, WHEELS, {'rubs': 'half a beat of a quick turn round the E'}, [
        ('the violas say what the cello said four bars before',
         lambda s: sorted(((n.start + 16) % BEATS, n.pitch) for n in W_FIRST) == sorted((n.start, n.pitch) for n in W_SECOND))]),
}
LISTEN_FOR = {
    'mirror': 'A cello alone, whose way back is its way there. Is it calm and heavy enough for one who comes to collect?',
    'sand': 'Slow and electronic, the cello far off. Is there enough danger in it for a last fight?',
    'wheels': 'A round over a bass that never changes, with wood and a music box. Do the wheels press on, or do they tire?',
}

STANDING = {
    'mirror.struck2': {'standing': {'CLIPPED': 'the file peaks at -10 dB: four like samples at the top of one drum stroke'}},
    'sand.struck': {'standing': {'SEAM HOLE': 'the beat rests before each bar line, the loop\'s too'}},
    'wheels.held': {'standing': {'SEAM HOLE': 'cello and violas breathe on the last beat of every fourth bar'}},
}

if __name__ == '__main__':
    take = asked('M3')
    for key, score in SCORES.items():
        report(score)
        if take:
            told = {'category': 'music', 'source': 'recipes/M3/keeper_sketches.py',
                    'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)', 'listen_for': LISTEN_FOR[key]}
            publish(score, take, {stem: told | STANDING.get(f'{key}.{stem}', {}) for stem in STEMS}, mixes=[('held', 'struck'), ('held', 'struck', 'struck2'), STEMS])
