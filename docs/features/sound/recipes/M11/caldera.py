"""The Caldera's fight as the game plays it, grown from the sketch `hall` of `caldera_techno.py`, which the owner kept, and cut into loops.

    JTD_AUDITION=... python -m recipes.M11.caldera [draft | <round>] [--again]

A phase lasts for as long as the fight stays in it, so what the sketch builds up once has to come round. Each phase is a loop of 32 bars, nearly a minute: its first bars are the sketch's own,
bar for bar, and what follows takes the same layers away and brings them back, one after another, down to how the loop begins.

  stem    bars     heard
  intro   1-4      she comes: the figure from far under water
  walks   5-36     until she erupts. Open hats from the loop's fifth bar, claps from its ninth, neither from the seventeenth; the hats are back at the 21st, the claps at the 25th. The claps
                   go two bars before the end, the hats with it
  erupts  41-42    as she erupts: no kick for two bars, which is what the game stands still for. A bar more, in which it rings out under what follows
  rages   44-75    after it. From the loop's ninth bar all is there: the ride, and the acid as a shadow. From the 21st they are gone, for two bars the open hats and claps too, and from the
                   25th they are back until two bars before the end
  end     80-83    she falls

`walks` and `rages` are three files each, with the same sound at the same place: `base` always plays, and beside it `shut` or `open`, the figure from inside the mountain or in the clear,
as her crust is. Before she walks, and while she erupts and falls, there is no choice between them.

It is all written as one long piece, so that it stands at one gain. The first four bars of a loop are written once more after its end: there the end still rings under them, and there the loop
goes round. Every part stands as loud as in the sketch, measured over the bars that both have.
"""

from concurrent.futures import ProcessPoolExecutor
from copy import copy
from dataclasses import replace

import numpy as np

from recipes.M11 import caldera_techno as kept
from recipes.M11.caldera_techno import DRIVEN_OF_FOUR, FAR, FOUR, LATE, PEAKING, RAGING, ROOT, STANDING, SWUNG, THREES, UNDER_WATER, WALKING, beat, drowned, loop
from recipes.music import circle
from recipes.music.clock import Clock
from recipes.music.notation import Note, pitch
from recipes.music.review import report
from recipes.music.score import Score, asked, enter, pcm, render

SKETCH = kept.SCORES['hall']
ROUND, AGAIN = 32, 4
"""How many bars a loop has, and how many of them are written once more after its end."""
WALKS, STRAINS, BURSTS, RAGES = (5, 36), 41, 42, (44, 75)
FALLS, ENDS, BARS = 80, 84, 88
JOIN = 0.04
"""Seconds over which the bars that are written once more go over into what follows them in the loop itself."""

# Which bar of the sketch a bar of this piece stands at, for every curve of the sketch: points of (bar here, bar there).
JOURNEY = ((1, 1), (5, 5), (20.9, 20.9), (25, 14), (33, 20), (36.98, 5), (37, 5), (41, 9), (41.0625, 21), (43, 23), (43.98, 23.9), (44, 23), (63.9, 42.9), (68, 36), (74, 42), (75.98, 23), (76, 23), (80, 27), (80.0625, 43), (88, 51))
THE_SAME = (((1, 20), (1, 20)), ((41, 42), (21, 22)), ((44, 63), (23, 42)), ((80, 83), (43, 46)))
"""The bars here that are the sketch's, and which of its bars they are."""


def there(curve):
    """A curve of the sketch, points of (bar, value), for the bars of this piece."""
    bars = np.arange(1, BARS + 1, 1 / 16)
    return tuple(zip(bars, np.interp(np.interp(bars, *zip(*JOURNEY)), *zip(*curve))))


def spans(phase, *within):
    """`within` the loop of `phase`, its first bar being 1, and once more for the bars that are written again."""
    first = phase[0] - 1
    again = [(a, min(z, AGAIN)) for a, z in within if a <= AGAIN]
    return [(first + a, first + z) for a, z in within] + [(first + ROUND + a, first + ROUND + z) for a, z in again]


ALL = ((1, ROUND),)
IN_FULL = ((9, 20), (25, 30))
"""The bars of her rage that have the ride and the acid, and are struck hardest."""
FULL = spans(RAGES, *IN_FULL)


def within(bar, places):
    return any(a <= bar < z + 1 for a, z in places)


def struck(places, *told, **more):
    """What the sketch's `both` does: a loop over each of `places`, struck as hard as the fight stands there."""
    hard = lambda at: WALKING if at < beat(STRAINS) else PEAKING if within(at / 4 + 1, FULL) else RAGING
    return [replace(n, velocity=n.velocity * hard(n.start)) for place in places for n in loop(place, *told, **more)]


def moved(name):
    """The notes that the sketch has once in the piece, at their places here."""
    bars = {1: 1, 3: 3, 4: 4, kept.STRAINS: STRAINS, kept.BURSTS: BURSTS, kept.FALLS: FALLS}
    return [replace(n, start=n.start + (bars[int(n.start // 4) + 1] - int(n.start // 4) - 1) * 4) for n in next(p.notes for p in SKETCH.parts if p.name == name)]


WHOLE = spans(WALKS, *ALL) + spans(RAGES, *ALL)
KICKS = [replace(n, velocity=0.6) for n in loop((1, 4), 16, {0: 0.8, 4: 0.76, 8: 0.8, 12: 0.76}, ROOT)]
KICKS += [replace(n, velocity=0.72 if n.start < beat(STRAINS) else 1.0 if within(n.start / 4 + 1, FULL) else 0.9) for span in WHOLE for n in loop(span, 16, FOUR, ROOT)]
BEATEN = [*KICKS, Note(beat(FALLS), 1, pitch(ROOT), 1.0)]
RIFF = loop((3, 4), 64, DRIVEN_OF_FOUR, 'G3', LATE) + struck(WHOLE, 64, DRIVEN_OF_FOUR, 'G3', late=LATE)


NOTES = {
    'kick': BEATEN, 'rumble': BEATEN, 'drone': [Note(0, BARS * 4, pitch('G2'), 0.6)], 'figure under water': RIFF, 'figure': RIFF,
    'tom': struck(WHOLE, 12, {0: 0.5, 3: 0.72, 6: 0.6, 9: 0.8}, 'G2'),
    'iron': struck(WHOLE, 14, {2: 0.7, 5: 0.9, 12: 0.6}, 'G3'),
    'claps': struck(spans(WALKS, (9, 16), (25, 30)) + spans(RAGES, (1, 20), (23, ROUND)), 16, {4: 0.86, 11: 0.4, 12: 0.9, 15: 0.5}, 'G3'),
    'open hats': struck(spans(WALKS, (5, 16), (21, ROUND)) + spans(RAGES, (1, 20), (23, ROUND)), 16, {2: 0.8, 6: 0.88, 10: 0.8, 14: 0.92}, 'G3'),
    'running hats': struck(WHOLE, len(THREES), THREES, 'G3', late=SWUNG),
    'ride': [n for span in FULL for n in loop(span, 4, {0: 0.66, 2: 0.94}, 'G3')],
    'far tone': struck(spans(WALKS, (13, 24)) + spans(RAGES, (5, 28)), 7, FAR, 'D4'),
    'clicks': struck(WHOLE, 20, {1: 0.5, 5: 0.8, 7: 0.45, 11: 0.7, 14: 0.55, 18: 0.75}, 'C5', late=SWUNG),
    'acid, a shadow': [n for span in FULL for n in loop(span, 16, {1: (0.5, 'G2', 0.6), 4: (0.6, 'G2', 1), 5: (0.8, 'Ab2', 0.6), 9: (0.5, 'G2', 0.6), 15: (0.62, 'G3', 0.5)}, 'G2')],
    'running bass': struck(WHOLE, 20, {k: (0.95 if k % 4 == 2 else 0.72, 'Ab1' if k == 7 else 'G1', 0.8) for k in range(20) if k % 4}, ROOT),
}


def here(voice, name):
    """A voice of the sketch with its curves and its kicks where they are in this piece."""
    voice = copy(voice)
    for curve in ('opens', 'loud', 'sinks', 'knob'):
        if getattr(voice, curve, None):
            setattr(voice, curve, there(getattr(voice, curve)))
    if name == 'figure under water':
        voice.opens = drowned(there(UNDER_WATER), rounds=ROUND / 43, last=BARS)
    if name == 'drone':
        voice.round_in = ROUND
    if name == 'rumble':
        voice.room_after = next(len(p.notes) for p in SKETCH.parts if p.name == name)
    if getattr(voice, 'kicks', None):
        voice.kicks = KICKS
    return voice


PARTS = [replace(p, notes=NOTES[p.name] if p.name in NOTES else moved(p.name), voice=here(p.voice, p.name)) for p in SKETCH.parts]


def of(score, name, span):
    return [(round(n.start - beat(span[0]), 4), n.pitch, round(n.velocity, 4)) for p in score.parts if p.name == name for n in p.notes if beat(span[0]) <= n.start < beat(span[1] + 1) and n.length <= 8]


CLAIMS = [
    ("the sketch's bars are the sketch's, note for note", lambda s: all(of(s, p.name, new) == of(SKETCH, p.name, old) for p in s.parts for new, old in THE_SAME)),
    ('each loop goes round: what is written once more is how it begins', lambda s: all(of(s, p.name, (a, a + AGAIN - 1)) == of(s, p.name, (a + ROUND, a + ROUND + AGAIN - 1)) for p in s.parts for a, _ in (WALKS, RAGES))),
    ('her crust moves one layer and no more', lambda s: [p.name for p in s.parts if p.stem != 'base'] == ['figure under water', 'figure']),
    ('a kick on every beat of both loops, and none while she erupts', lambda s: all({k for k, *_ in of(s, 'kick', span)} == set(range(4 * ROUND)) for span in (WALKS, RAGES)) and not of(s, 'kick', (STRAINS, BURSTS + 1))),
]
FIGHT = Score(id='mus.caldera', clock=Clock(bpm=135, bars=BARS), key=SKETCH.key, stems=SKETCH.stems, chords={bar: [(0, 'G Bb D')] for bar in range(1, BARS + 1)}, parts=PARTS, space=SKETCH.space, loudness=SKETCH.loudness, seed=SKETCH.seed,
              claims=CLAIMS, answers=kept.ANSWERS)


def loud(sound, clock, which):
    """How loud `sound` is over the bars that both have, by where they stand here (0) or in the sketch (1)."""
    return np.sqrt(np.mean([(sound[clock.at(beat(bars[which][0])) : clock.at(beat(bars[which][1] + 1))] ** 2).sum() for bars in THE_SAME]))


def as_the_sketch_has_them():
    return {name: loud(sound, SKETCH.clock, 1) for name, sound in render(SKETCH)[1].items()}


def as_loud_as_kept():
    """Every stem of the piece, each part as loud as the sketch has it over the bars they share."""
    with ProcessPoolExecutor(max_workers=1) as beside:
        wanted = beside.submit(as_the_sketch_has_them)
        parts = render(FIGHT)[1]
        wanted = wanted.result()
    stems = {}
    for part in FIGHT.parts:
        sound = parts.pop(part.name)
        gain = wanted[part.name] / loud(sound, FIGHT.clock, 0)
        print(f'  {part.name:20} {20 * np.log10(gain):+5.2f} dB to stand as in the sketch')
        stems[part.stem] = stems.get(part.stem, 0) + sound * gain
    return {name: circle.centre_lows(sound, FIGHT.clock.rate) for name, sound in stems.items()}


def looped(sound, span):
    """From the bars written once more to those that follow them in the loop itself."""
    clock = FIGHT.clock
    end, after, join = clock.at(beat(span[1] + 1)), clock.at(beat(span[0] + AGAIN)), clock.at(0, JOIN * 1000)
    head, over = sound[end : end + AGAIN * 4 * clock.beat].copy(), np.linspace(0, 1, join)[:, None]
    head[-join:] = head[-join:] * (1 - over) + sound[after - join : after] * over
    return np.concatenate([head, sound[after:end]])


def once(sound, span, fade):
    clock = FIGHT.clock
    sound = sound[clock.at(beat(span[0])) : clock.at(beat(span[1] + 1))].copy()
    opening, fade = clock.rate // 1000, clock.at(fade)
    sound[:opening] *= np.linspace(0, 1, opening)[:, None]
    sound[-fade:] *= np.cos(np.linspace(0, np.pi / 2, fade))[:, None] ** 2
    return sound


def files(stems):
    """What the game plays, and how many bars each has."""
    shut, opened = stems['base'] + stems['shut'], stems['base'] + stems['open']
    cut = {'intro': (once(shut, (1, 4), 0.01), 4), 'erupts': (once(opened, (STRAINS, BURSTS + 1), 2), 3), 'end': (once(shut, (FALLS, ENDS - 1), 6), 4)}
    return cut | {f'{phase}.{stem}': (looped(stems[stem], span), ROUND) for phase, span in (('walks', WALKS), ('rages', RAGES)) for stem in FIGHT.stems}


LISTEN_FOR = {
    'intro': 'She comes.', 'erupts': 'She strains and bursts: does it carry the standstill?', 'end': 'She falls.', 'walks.base': 'Does it stay alive for a player who hardly ever opens her?', 'walks.shut': 'The figure from inside the mountain.',
    'walks.open': 'The figure in the clear.', 'rages.base': 'Is it harder than before she erupted?', 'rages.shut': 'The same, as she rages.', 'rages.open': 'The same, as she rages.'}

if __name__ == '__main__':
    take = asked('M11')
    report(FIGHT)
    if take:
        cut = files(as_loud_as_kept())
        take.save({f'{FIGHT.id}.{name}.wav': pcm(sound, [FIGHT.seed, i]) for i, (name, (sound, _)) in enumerate(cut.items())}, FIGHT.clock.rate)
        for name, (_, bars) in cut.items():
            told = {'category': 'music', 'set': FIGHT.id, 'stem': name, 'bars': bars, 'bpm': FIGHT.clock.bpm, 'key': FIGHT.key, 'source': 'recipes/M11/caldera.py', 'licence': 'PolyForm-Noncommercial-1.0.0', 'listen_for': LISTEN_FOR[name],
                    'kind': 'loop' if bars == ROUND else 'one-shot', 'heard': 'always' if bars == ROUND else 'r', 'standing': STANDING | ({'CUT TAIL': 'it leads over: she walks on the beat where it ends'} if name == 'intro' else {})}
            enter(take, FIGHT, f'{FIGHT.id}.{name}', told)
