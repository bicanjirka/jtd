"""The Haunting's fight, lifted: `haunting.py` note for note, clearer and deeper. What the owner chose stays: while it is fought and while its Shades walk there is no stroke and no acid,
one long bass note a bar and a musical box a little out of tune, and what is far stays far. Nothing new beats or runs there.

WHAT WAS MEASURED IN THE SHIPPED PIECES, and what is done about it
  While the Shades walk, hardly anything lay over 2 kHz. Now the plucked ones, the lamp and the musical box have their upper tones, and echoes that cross.
  The long bass note had hardly a tone that a small speaker plays. Now it has some, and it still closes in the middle of the bar.
  In the last phase two basses lay an octave apart on each other and the low end fell by only 10 dB between two notes. Now the lower one leaves its octave to the other, each note is over
  before the next, and the pad, the driving and low cellos and the acid step aside for the heart.
  There the driving cellos and the acid stood where the lament is. Now each has its side, and leaves it the middle.
  The Shades' phase was too quiet for the scale of MUSIC.md. Now it is 1.2 dB louder, still under the phases round it, since the boss is away: his return and the last phase are to arrive.
  The room is that of the bare version for all seven pieces, and it answers the first notes sooner; so the cello of the intro steps back after its first bar, for the four bars to grow about as they did.

One score makes all seven pieces the game has, those of the bare version and those both versions share.
"""

from dataclasses import replace

import numpy as np

from recipes.M6.monolith import each_pass
from recipes.M7 import haunting as shipped
from recipes.M7.haunting import GRAVES, HOOD, LOOPS, MANY, PASS, STEMS, VEIL, beat, of, stem
from recipes.music import circle
from recipes.music import instruments as made
from recipes.music.lift import LICENCE, along, dip, lifted
from recipes.music.review import report
from recipes.music.score import asked, aside, enter, pcm, render

BARE_IDS = ('veil', 'many')
WAS = {part.name: part for part in shipped.BARE.parts}
STROKES = [n for n in shipped.FIGHT.parts[1].notes if beat(GRAVES[0]) <= n.start < beat(MANY[0])] + WAS['stroke'].notes
PLAYED = replace(shipped.BARE, id=shipped.FIGHT.id, parts=[replace(p, notes=sorted(STROKES, key=lambda n: n.start)) if p.name == 'stroke' else p for p in shipped.BARE.parts])
"""What the game has: the bare phases, and the strokes as the graves open."""


# ---------------------------------------------------------------- voices
def before_the_hood(calm, driven):
    """One part, two ways to play it: `calm` until its last phase begins, `driven` from there on."""
    return lambda note, clock, rng: (calm if note.start < beat(HOOD[0]) else driven)(note, clock, rng)


def louder(voice, by):
    return lambda note, clock, rng: voice(note, clock, rng) * by


def long_note(loud, over=0.5, attack_ms=22, close_ms=170):
    """A bass note that is begun and closed cleanly. Its lowest tone weighs the same at every pitch; `over` is how much stands over it, for a small speaker, and that dims as the note goes on."""

    def play(note, clock, rng):
        f, held = made.hertz(note.pitch), note.length * 60 / clock.bpm
        t = np.arange(int(held * clock.rate)) / clock.rate
        sound = np.sin(2 * np.pi * f * t)
        for k in range(2, int(1100 / f) + 1):
            # Each partial has a phase of its own: all begun together they would stand up as a spike.
            sound += over / k**0.75 / np.sqrt(1 + (k * f / 520) ** 4) * np.exp(-t * k / 5) * np.sin(2 * np.pi * k * f * t + 0.3 * np.pi * k * (k - 1))
        rise = np.sin(np.minimum(1, t * 1000 / attack_ms) * np.pi / 2) ** 2
        close = np.sin(np.clip((held - t) * 1000 / close_ms, 0, 1) * np.pi / 2) ** 2
        return sound * rise * close * note.velocity * loud

    return play


def closed(voice, ms):
    """`voice` over before its note is: the silence between two notes is what lets each be heard."""

    def play(note, clock, rng):
        n = clock.at(note.length)
        sound = voice(note, clock, rng)[:n]
        return sound * np.sin(np.clip((n - 1 - np.arange(len(sound))) / clock.at(0, ms), 0, 1) * np.pi / 2) ** 2

    return play


def across(voice, pan, beats=0.75, times=4, keep=0.5, wet=0.3):
    """`voice` at `pan`, and its echoes on the other side and back in turn, each darker than the last. Its part stands in the middle."""

    def play(note, clock, rng):
        dry, step = voice(note, clock, rng), clock.at(beats)
        out = np.zeros((len(dry) + step * times, 2))
        out[: len(dry)] += dry[:, None] * circle.pan(pan)
        late = dry
        for k in range(1, times + 1):
            soft = np.hanning(6 + 5 * k)
            late = np.convolve(late, soft / soft.sum(), 'same')
            out[k * step : k * step + len(late)] += late[:, None] * circle.pan(pan * (-1) ** k) * wet * keep ** (k - 1)
        return out

    return play


# ---------------------------------------------------------------- what moves
HITS = [n for n in WAS['heart'].notes if beat(HOOD[0]) <= n.start < beat(HOOD[1] + 1)]
"""Only the heart of the last phase moves the others: before it nothing new may pulse."""


def steps_aside(deep):
    return aside(HITS, deep)


swells = lambda *phases: along(*each_pass(phases))

ONES = {f'one on the {side}': dict(voice=across(made.plucked(ring=1.6, bright=2100, damp=0.5, click=0.012), pan, beats=2.25, times=1, wet=0.22), pan=0, level=-29, tone={'highpass': 190, 'lowpass': 4800, 'shelves': ((900, 2),)}) for side, (_, pan) in shipped.SIDES.items()}
CHANGES = {
    'heart': dict(voice=before_the_hood(made.boom(ring=0.5, drop=1.2, knock=0.3), louder(made.boom(ring=0.36, drop=1.4, knock=0.34), 1.1)), level=-21, space=-26),
    'stroke': dict(level=-28.5, space=-5, tone={'shelves': ((900, 2),)}),
    'bass': dict(voice=before_the_hood(long_note(0.52, over=0.65), louder(closed(made.acid(80, 1500, q=1.7, ms=150, rise_ms=6, release=0.05, drive=1.9), 40), 1.12)), level=-18, tone={'highpass': 30, 'shelves': ((250, -1.2),)}),
    'bass below': dict(voice=closed(made.acid(60, 420, q=1.1, ms=190, rise_ms=6, release=0.05, drive=1.9), 40), level=-31, tone={'highpass': 120}),
    'dark pad': dict(tone={'highpass': 105, 'shelves': dip(200, 520, 1)}, gain=steps_aside(0.6)),
    'cello': dict(level=-18.2, gain=along((1, 0), (2, -4), (3, -2.5), (3.9, 0.5), (4.9, 0.5), (5, 0)), tone={'highpass': 50, 'shelves': ((900, 1.2),)}),
    'low cellos': dict(tone={'highpass': 62}, gain=steps_aside(0.25)),
    'driving cellos': dict(level=-25.3, pan=0.38, tone={'highpass': 125, 'shelves': (*dip(200, 700, 3), (1400, 3.5))}, gain=steps_aside(0.35)),
    'acid': dict(level=-25.3, pan=-0.38, tone={'highpass': 180, 'lowpass': 5200, 'shelves': dip(350, 1100, 2)}, gain=steps_aside(0.35)),
    'lamp': dict(level=-32, tone={'highpass': 230, 'lowpass': 5000, 'shelves': ((900, 3),)}),
    'shiver': dict(tone={'highpass': 200, 'lowpass': 4200}),
    'sung after it': dict(tone={'highpass': 220, 'lowpass': 4500}),
    'musical box': dict(voice=across(made.struck(ratios=(1, 5.42, 9.1), weights=(1, 0.26, 0.11), ring=2.4, mallet=0.03), 0.3), pan=0, level=-28.5, tone={'highpass': 280, 'lowpass': 9000, 'shelves': ((1800, 2),)}, gain=swells((VEIL, ((0, 0), (7.5, 0), (8.5, 2), (15, 2), (15.9, 0))), (MANY, ((0, 1.5), (15.9, 1.5))))),
    'running whispers': dict(level=-34.5, voice=made.hat(ms=24, low=5200, high=12000), gain=steps_aside(0.3)),
    'whispers': dict(level=-35, voice=made.hat(ms=80, low=4200, high=11500)),
    **ONES,
}


def as_played(score):
    """Every pitch of each of the seven pieces, against the score that piece was cut from."""
    told = lambda source, name, span: sorted((round(n.start, 4), n.pitch) for n in of(source, name, span))
    return all(told(score, part.name, STEMS[piece]) == told(source, part.name, STEMS[piece])
               for piece in STEMS for source in [shipped.BARE if piece in BARE_IDS else shipped.FIGHT] for part in source.parts if part.pitched and part.name in {p.name for p in score.parts})


SCORE = lifted(PLAYED, CHANGES, master={'highpass': 26, 'shelves': ((2600, 1.5),)})
SCORE = replace(SCORE, claims=[*SCORE.claims, ('each piece has the notes of the one it replaces', as_played)])
SCORES = {'fight': SCORE}
TRIM = {'intro': 1.1, 'veil': 0.6, 'graves': 0.9, 'many': 1.7, 'wakes': 0.8, 'hood': 0.4, 'end': 0.5}
"""What each piece is turned up by, dB: they follow each other, and never sound at once."""


def piece(whole, name):
    return stem(whole, name) * 10 ** (TRIM[name] / 20)


CUT = {'CUT TAIL': 'it leads over: the next phase begins on the beat where it ends'}
STANDING = {'intro': CUT, 'graves': CUT, 'wakes': CUT, 'veil': {'SEAM CHANGE': 'the written rest at the end of the lament, then its first note over the deep hit'}}
SETS = {name: shipped.BARE.id if name in BARE_IDS else SCORE.id for name in STEMS}


def register(take, name):
    (first, last), loops = STEMS[name], name in LOOPS
    enter(take, SCORE, f'{SETS[name]}.{name}', {
        'category': 'music', 'set': SETS[name], 'stem': name, 'bars': PASS if loops else last + 1 - first, 'bpm': SCORE.clock.bpm, 'key': SCORE.key, 'source': 'recipes/M7/haunting_lift.py', 'licence': LICENCE,
        'listen_for': shipped.LISTEN_FOR[name], 'kind': 'loop' if loops else 'one-shot', 'heard': 'always' if loops else 'r', 'standing': STANDING.get(name)})


if __name__ == '__main__':
    take = asked('M7')
    report(SCORE)
    if take:
        whole = render(SCORE)[0]['fight']
        take.save({f'{SETS[name]}.{name}.wav': pcm(piece(whole, name), [SCORE.seed, i]) for i, name in enumerate(STEMS)}, SCORE.clock.rate)
        for name in STEMS:
            register(take, name)
