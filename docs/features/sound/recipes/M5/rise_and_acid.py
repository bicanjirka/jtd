"""The game's main theme, "Rise and Acid", as it ships: the version `wide` of `octave.py`, which the owner chose, with what they asked for before it went into the game.

THE START  The first sound is the cello. The theme goes round, so what still rang at its end lay over its beginning, and the pad's last chord was louder there than the first
           note. Now the last bar dies away within itself: the cello lets its E go, the pad ends sooner, the wind that led round is gone, and the pad comes in after the first note, not with it.
THE BASS   The line's strength is at its lowest tone, 58 to 73 Hz, where nothing covers it; its second tone, which small speakers play, was under the cellos. It is doubled an
           octave up, as the Monolith's is, but brighter, so that a laptop plays it too, and every string part leaves free what lies under its own notes. The second cello keeps its depth where it is alone.
           The whole is louder by what the bass adds, so that all the rest is as loud as the owner heard it.
"""

from dataclasses import replace

from recipes.M5.entrance_sketches import between, but, of
from recipes.M5.menu_theme import BARS
from recipes.M5.night_sketches import Echoing
from recipes.M5.octave import CLAIMS, SCORES, SECOND
from recipes.music import instruments as made
from recipes.music.notation import pitch
from recipes.music.review import report
from recipes.music.score import Part, asked, publish

WIDE = SCORES['wide']
ALONE = (1, 3)
END = BARS * 4
FIRST_BOW = ((1, 0.36), (1.15, 0.46), (1.5, 0.76), (1.85, 0.95), (2, 0.9), (2.5, 1), (3.8, 0.9), (4, 0.6), (57, 0.6))
UNDER_B_FLAT = (10, 34)
LEAVE_FREE = {'cello': 105, 'cello section': 110, 'horns': 120, 'chopped cello': 130, 'pulsing cellos': 130, 'low swell': 95}


def ended(notes, last):
    """No note sounds past beat `last`."""
    return [replace(n, length=min(n.length, last - n.start)) for n in notes if n.start < last]


def cleared(pad):
    """The pad's A goes to B flat where the melody has that, a half step over it."""
    for bar in UNDER_B_FLAT:
        start = (bar - 1) * 4
        held_over = next(n for n in pad if n.pitch == pitch('A3') and n.start < start < n.end)
        pad = [n for n in pad if n is not held_over] + [replace(held_over, length=start - held_over.start), replace(held_over, start=start, length=held_over.end - start, pitch=pitch('Bb3'))]
    return sorted(pad, key=lambda n: (n.start, n.pitch))


def parts():
    kept = {p.name: p for p in WIDE.parts}
    deep, bass, pad, wind = kept['deep cello'], kept['rolling bass'], kept['pad'], kept['wind']
    changed = {
        'cello': {'notes': ended(kept['cello'].notes, END - 3)},
        'pad': {'notes': ended([replace(n, start=2, length=n.end - 2) if n.start < 2 else n for n in cleared(pad.notes)], END - 4)},
        'low strings': {'notes': ended(kept['low strings'].notes, END - 4)},
        'wind': {'notes': [n for n in wind.notes if n.end < END]},
        'deep cello': {'notes': between(deep.notes, ALONE), 'voice': Echoing(17, 42, FIRST_BOW, wet=0.14), 'level': -24.6, 'lean_ms': 0},
        'rolling bass': {'level': bass.level + 1},
    }
    for name, hertz in LEAVE_FREE.items():
        changed[name] = changed.get(name, {}) | {'tone': kept[name].tone | {'highpass': hertz}}
    second = replace(deep, name='second cello', notes=ended(but(deep.notes, ALONE), END - 4), voice=Echoing(17, 42, SECOND, wet=0.14), level=-29, tone={'highpass': 120})
    body = Part('bass body', 'bed', made.acid(95, 1500, q=1.4, ms=130, rise_ms=4, release=0.02, drive=2.8), [replace(n, pitch=n.pitch + 12, length=n.length * 1.1) for n in bass.notes], -26, space=None,
                tone={'highpass': 80}, figure=True, doubles=('rolling bass',))
    return [replace(p, **changed.get(p.name, {})) for p in WIDE.parts] + [second, body]


FIRST_SOUNDS = [
    ('nothing but the cello begins in the first two beats', lambda s: {p.name for p in s.parts for n in p.notes if n.start < 2} == {'deep cello'}),
    ('no note sounds in the last three beats, for the theme to begin out of silence', lambda s: max(n.end for p in s.parts for n in p.notes) <= END - 3),
    ('the bass line is doubled whole', lambda s: [(n.start, n.pitch + 12) for n in of(s, 'rolling bass')] == [(n.start, n.pitch) for n in of(s, 'bass body')]),
]
KEPT = [(told if not told.startswith('bass line') else 'bass line and drums are those of the first theme, note for note',
         check if not told.startswith('bass line') else lambda s: all(of(s, n) == of(WIDE, n) for n in ('rolling bass', 'kick', 'hand', 'hats', 'acid'))) for told, check in CLAIMS]
SCORE = replace(WIDE, id='mus.menu.theme', parts=parts(), claims=KEPT + FIRST_SOUNDS, loudness=WIDE.loudness + 1.2)
OUT = replace(SCORES['out'], id='mus.menu.theme.out')

if __name__ == '__main__':
    take = asked('M5')
    for score, question in ((SCORE, 'Is the cello the first sound, and is the bass line heard under it all?'), (OUT, 'Out of the theme into a level: is it one piece of music?')):
        report(score)
        if take:
            publish(score, take, {'bed': {'category': 'music', 'source': 'recipes/M5/rise_and_acid.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)', 'listen_for': question,
                                          'standing': {'SEAM HOLE': 'it dies away before it begins again, so that the cello is the first sound'}}})
