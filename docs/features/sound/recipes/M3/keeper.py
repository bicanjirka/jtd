"""The Keeper of Hours: the music of the fight at the end of The Last Hour, D minor, 80 BPM, grown from the sketch `sand`
(`keeper_sketches.py`), which the owner chose with all of it running backward while time turns back.

THE PLAN
One song in three states, 16 bars each and all of one length. Each is a whole mix and a stem of its own, and only one is heard at
a time. The stand is mastered to the loudness of the walk: the owner wants it intense in its music and not in its volume, so there
the song makes room for the beat. The last is louder by 2 dB: 3 were too much for the owner.

  he walks    `walk`: the sketch as it was chosen.
  he stands   `stand`. He is shut in a stasis and half out of reach, while a horde pours out of the crossing. So two
              speeds at once: the song goes on over it as slow as before, and under it a techno beat runs at 120. That is no other
              tempo: a bar of the song lasts 3 s, which is six beats at 120, so a kick falls on every half second and one with
              every bar line. Its low end never rests: a hard kick, and a rumble that rolls between two of them. Over it a
              bass line in sixteenths whose bite comes round every third step and so never sits on the beat, a stab with its
              echoes, and hats. At the end of each eight bars the last kick is left out, and the next falls the harder. The
              stasis is a high fifth that never moves, rubbed glass without a beginning or an end. The cello is no longer far
              off: a second one says the tune an octave up and near, and short bows drive the chord in the beat's sixteenths.
  the last    `turned`. The glass has turned over, and every lane with it. So has the song: its bars come in the
              opposite order and the tune is read from its last note to its first. The slow beat is back, with a second under
              it and with voices. As he turns time back here the music runs backward, and so the tune goes the right way round.

The slow beat falls silent under the fast one, for the two would trip.
Every phase begins with a cut on a bar line that the turn of time before it leads to; `keeper_in_his_fight.py` says how. The owner
heard the changes mixed as a DJ would too, with filters and a roll, and with the fast beat running on into the last: the cuts were better.
The stems leave out what they must not hide: nothing of the stand is a tick, a bell or a burst of sand, which are his own sounds.
"""

from dataclasses import replace

from recipes.M2.sketches import chords
from recipes.M3.keeper_sketches import BARS, BEATS, CLOCK, DRUM, S_CHORDS, S_LOW, S_PAD, S_TUNE, S_TURN, SAND, raised, waves
from recipes.music import instruments as made
from recipes.music.notation import Note, held, line, pitch, pools
from recipes.music.review import report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, Score, asked, publish

LOUDNESS = {'walk': -20.4, 'stand': -20.4, 'turned': -18.4}
FAST = 24
"""Sixteenths at 120 BPM in one bar of the song."""

by_name = {p.name: p for p in SAND}


def fast(order, written, pool, gate=1.0, velocity=0.5, accent=0.16):
    """`patterns` on the fast grid: a bar of the song is six beats of four."""
    notes = []
    for bar, key in enumerate(order.split()):
        steps = written[key].replace(' ', '')
        if len(steps) != FAST:
            raise ValueError(f'pattern {key} has {len(steps)} steps')
        for i, c in enumerate(steps):
            if c != '.':
                index, loud = (ord(c) - ord('a'), accent) if c.isalpha() else (int(c), 0.0)
                notes.append(Note(bar * 4 + i / 6, gate / 6, pool[bar + 1][index], velocity + loud))
    return notes


def raised_pool(pool):
    return {bar: [n + 12 for n in notes] for bar, notes in pool.items()}


def turned(notes):
    return sorted((replace(n, start=BEATS - n.end) for n in notes), key=lambda n: (n.start, n.pitch))


def turned_bars(pool):
    return {bar: pool[BARS + 1 - bar] for bar in pool}


def moved(name, stem, **changes):
    return replace(by_name[name], stem=stem, **changes)


# he walks: the sketch, its layers parted into what goes on and what gives way -----------------------------------------

SONG = ('cello', 'pad', 'rubbed glass', 'turning figure')
WALK = [moved(name, 'walk') for name in (*SONG, 'low pulse', 'kick', 'clap of sand')]

# he stands ------------------------------------------------------------------------------------------------------------

FLOOR = {'a': 'a... a... a... a... a... a...', 'z': 'a... a... a... a... a... ....'}
RUMBLE = {'a': '.0a0 .0a0 .0a0 .0a0 .0a0 .0a0'}
BITE = {'a': 'a00a 00a0 0a00 a00a 00a0 0b00', 'b': 'a00a 00a0 0a00 a00b 00a0 0b0b'}
CLAP = {'a': '.... a... .... a... .... a...', 'z': '.... a... .... a... .... a0aa'}
OPEN = {'a': '..a. ..a. ..a. ..a. ..a. ..a.'}
SHUT = {'a': '00.0 00.0 00.0 00.0 00.0 00.0'}
BOWS = {'a': 'a010 a020 a010 a020 a010 a020', 'b': 'a010 a020 a010 a030 a020 a032'}
STAB = {'a': '...a .... .... ..a. .... ....'}
ECHOES = ((0, 1.0), (3, 0.62), (6, 0.4))
"""How many sixteenths after a stab it is heard again, and how loud: echoes that go against the beat, as the bite does."""
S_BOWS = pools(' | '.join(['D3 A3 C4 E4 | D3 A3 C4 E4 | D3 F3 Bb3 D4 | D3 F3 Bb3 D4 | D3 G3 Bb3 D4 | D3 G3 Bb3 D4 | E3 G3 A3 D4 | E3 G3 A3 C4'] * 2))
AB = 'a a a b ' * 4
EIGHTS = ('a ' * 7 + 'z ') * 2


def stabs():
    notes = []
    for index in range(1, 4):
        for hit in fast('a ' * 16, STAB, S_BOWS, velocity=0.6):
            chord = S_BOWS[int(hit.start // 4) + 1]
            for later, loud in ECHOES:
                notes.append(Note(hit.start + later / 6, 0.8 / 6, chord[index] + 12, (hit.velocity) * loud))
    return sorted(notes, key=lambda n: (n.start, n.pitch))


STAND = [moved(name, 'stand') for name in SONG] + [
    Part('floor kick', 'stand', made.boom(ring=0.36, drop=2.2, knock=1.0), fast(EIGHTS, FLOOR, DRUM, velocity=0.82), -20.5, space=None,
         tone={'highpass': 38}, pitched=False),
    Part('rumble', 'stand', made.pulse(shut=95, wide=120, close_ms=60, release=0.05, cents=3), fast('a ' * 16, RUMBLE, S_LOW, gate=0.9, velocity=0.6),
         -26, space=-14, tone={'highpass': 38}, figure=True),
    Part('biting bass', 'stand', made.pulse(shut=240, wide=3400, close_ms=75, release=0.04, cents=5), fast(AB, BITE, raised_pool(S_LOW), gate=0.8, velocity=0.5, accent=0.38),
         -25, pan=-0.08, space=-20, tone={'highpass': 85}, figure=True),
    Part('clap', 'stand', made.seeds(low=900, high=5200, ms=95), fast(EIGHTS, CLAP, DRUM, velocity=0.75), -29.5, pan=-0.05, space=-8, pitched=False),
    Part('open hat', 'stand', made.seeds(low=5200, high=11000, ms=95), fast('a ' * 16, OPEN, DRUM, velocity=0.5), -31.5, pan=0.12, space=-18, lean_ms=4, pitched=False),
    Part('shut hat', 'stand', made.seeds(low=6500, high=12000, ms=26), fast('a ' * 16, SHUT, DRUM, velocity=0.42), -37, pan=-0.2, space=None, lean_ms=4, pitched=False),
    Part('stab', 'stand', made.pulse(shut=420, wide=2600, close_ms=90, release=0.12, cents=9), stabs(), -29.5, pan=0.18, space=-7,
         tone={'highpass': 220}, figure=True),
    Part('driving cellos', 'stand', Sampled(41, 48, ((1, 0.92), (17, 0.92))), fast(AB, BOWS, S_BOWS, gate=1.0, velocity=0.66), -24.5, pan=0.3, space=-14,
         lean_ms=-35, tone={'highpass': 110, 'shelves': ((1800, 3),)}, figure=True),
    Part('near cello', 'stand', Sampled(17, 42, waves(0.86, 1.0)), raised(S_TUNE, 12), -21.5, pan=-0.12, space=-10, lean_ms=-65,
         tone={'highpass': 110, 'shelves': ((1500, 3),)}, lead=True, doubles=('cello',)),
    Part('stasis', 'stand', made.still(bright=1500), [Note(0, BEATS, pitch('A5'), 0.5), Note(0, BEATS, pitch('D5'), 0.6)], -33, space=-6),
]

# the last: the glass has turned -----------------------------------------------------------------------------------------

T_CHORDS = ' | '.join(S_CHORDS.split(' | ')[::-1])
T_TUNE = turned(S_TUNE)
T_PAD = turned(S_PAD)


def on(name, pool=None, stem='turned', **changes):
    """A layer of the sketch over the turned bars: a figure keeps its shape and takes the notes of the bar it is now in."""
    part = by_name[name]
    if pool is None:
        return replace(part, stem=stem, notes=turned(part.notes), **changes)
    there = turned_bars(pool)
    notes = [replace(n, pitch=there[int(n.start // 4) + 1][pool[int(n.start // 4) + 1].index(n.pitch)]) for n in part.notes]
    return replace(part, stem=stem, notes=notes, **changes)


TURNED = [
    replace(on('cello'), name='turned cello', level=-23),
    replace(on('high cellos'), name='turned high cellos', doubles=('turned cello',)),
    replace(on('pad'), name='turned pad'),
    replace(on('voices'), name='turned voices', doubles=('turned pad',), level=-25.5),
    replace(on('rubbed glass'), name='turned glass'),
    replace(on('turning figure', S_TURN), name='turned figure'),
    replace(on('second figure', S_TURN), name='turned second figure'),
    replace(on('low pulse', S_LOW), name='turned low pulse'),
    replace(on('kick'), name='turned kick', notes=by_name['kick'].notes),
    replace(on('clap of sand'), name='turned clap', notes=by_name['clap of sand'].notes),
    replace(on('running sand'), name='turned sand', notes=by_name['running sand'].notes),
    replace(on('second beat'), name='turned beat', notes=by_name['second beat'].notes),
]


def state(stem, parts, harmony, **more):
    return Score(id='mus.keeper', clock=CLOCK, key='D minor', stems=(stem,), chords=chords(harmony), parts=parts,
                 space={'seconds': 2.6, 'dark_hz': 1300}, loudness=LOUDNESS[stem], seed=9302, answers={}, **more)


KICKS = [n.start for part in STAND if part.name == 'floor kick' for n in part.notes]
FIRST = state('walk', WALK, S_CHORDS, claims=[])
STOOD = state('stand', STAND, S_CHORDS, claims=[
    ('a kick falls with every bar line of the song, and every half second but the last of eight bars',
     lambda s: [round(k * 1.5) for k in KICKS] == [i for i in range(BARS * 6) if i % 48 != 47] and set(range(0, BEATS, 4)) <= set(KICKS))])
LAST = state('turned', TURNED, T_CHORDS, claims=[
    ('turned over again, its tune is the song\'s', lambda s: [(n.start, n.pitch) for n in turned(T_TUNE)] == [(n.start, n.pitch) for n in S_TUNE]),
    ('it ends at home, on D minor', lambda s: s.chords[BARS][0][1] == 'D F A C E')])

if __name__ == '__main__':
    take = asked('M3')
    for score, told in (
            (FIRST, 'The sketch as you chose it.'),
            (STOOD, 'The song goes on as slow as it was, and under it a techno beat with a driven cello. Intense, and no louder than before?'),
            (LAST, 'The song with its bars and its tune in the opposite order. Is it still his song?')):
        report(score)
        if take:
            each = {'category': 'music', 'source': 'recipes/M3/keeper.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)', 'listen_for': told}
            publish(score, take, {stem: each for stem in score.stems}, mixes=[])
