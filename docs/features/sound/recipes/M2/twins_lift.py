"""The storm's twins, lifted: round 1 (`twins.py`) with the slowed `fury` of round 2 (`twins_r2.py`), note for note. The owner found it very good but for the one layer that was too fast,
so nothing here is faster or new but one drawn cymbal: what is won is room. Every stem has the same master, and the four of the fight one gain, since the game adds them up.

WHAT WAS MEASURED IN THE SHIPPED LOOPS, and what is done about it
  Eight parts lay on each other under 160 Hz, and before a stroke of the low drum the pulse and the floor were the loudest there. Now the drum has its strokes and the floor what is
  between them: it is shut as each stroke falls and closes again before the next (`between`), the basses with it, and a hand stills the drum itself (`let_go`). The pulse, the tuba, the low
  sawtooth, the knock and the skins are thinned there.
  The tune of the thunder twin stood 1 dB under the rest when all play, that of the lightning twin 7 to 8 dB. The held strings and the choir now leave the range from 400 Hz to 1 kHz, the
  brass above has its weight over the trombones, and the trombones and the violins are nearer and drier.
  Nothing stepped aside for the drum. Now the beds do by much, the riffs by less, the tunes by a little.
  The base has sides nearly as loud as its middle, and keeps them. The violins and the held strings now stand in one place each (`narrowed`).
  The loop's highest sample was in bar 15, where the knock, the falls, the pulse and the low sawtooth meet. The knock, the pulse and the sawtooth are thinned under it.
New to hear: the held strings swell from 5 to 8 and from 13 to 15, and a drawn cymbal leads into 9 and back into 1. Bar 14 keeps its beat of silence: the echoes of the struck bar are shut there.
The intro and the end are lifted the same way and as loud as they were: the owner liked the whole piece.
"""

from dataclasses import dataclass

import numpy as np

from recipes.M2 import twins as shipped
from recipes.M2 import twins_r2 as slowed
from recipes.music import instruments as made
from recipes.music.lift import LICENCE, along, dip, lifted, together
from recipes.music.notation import line
from recipes.music.review import report
from recipes.music.sampler import Sampled
from recipes.music.score import Part, asked, aside, pcm, publish

MASTER = {'highpass': 26, 'shelves': ((2500, 1.0),)}


@dataclass(frozen=True)
class Narrowed(Sampled):
    """A sampled part whose sides are `sides` as loud as they were recorded, so that a section of players stands in one place."""

    sides: float = 0.5

    def play(self, notes, clock):
        sound = super().play(notes, clock)
        middle, side = sound.mean(axis=1), (sound[:, 0] - sound[:, 1]) / 2 * self.sides
        return np.stack([middle + side, middle - side], axis=1)


def narrowed(part, sides):
    return Narrowed(part.voice.bank, part.voice.program, part.voice.curve, sides=sides)


def between(hits, beats, shut, closes=0.3, opens=0.16):
    """The gain of what sounds between the strokes of `hits`: shut as each falls, open once it has spoken, and closed again over the last `closes` beats before the next. `shut` is what is taken away."""
    starts = np.array(sorted({hit.start for hit in hits}))
    starts = np.concatenate([[starts[-1] - beats], starts, [starts[0] + beats]])

    def gain(at):
        last = np.clip(np.searchsorted(starts, at + 1e-9, 'right') - 1, 0, len(starts) - 2)
        since, until = at - starts[last], starts[last + 1] - at
        opened = np.clip(since / opens, 0, 1) * np.clip(until / closes, 0, 1)
        return 1 - shut * (1 - np.sin(np.pi / 2 * opened) ** 2)

    return gain


def let_go(hits, beats, closes=0.3, left=0.12):
    """The gain of a drum that a hand stills over the last `closes` beats before its next stroke, down to `left`."""
    starts = np.array(sorted({hit.start for hit in hits}))
    starts = np.append(starts, starts[0] + beats)
    return lambda at: left + (1 - left) * np.sin(np.pi / 2 * np.clip((starts[np.searchsorted(starts, at + 1e-9, 'right').clip(0, len(starts) - 1)] - at) / closes, 0, 1)) ** 2


def of(score, name):
    return next(part for part in score.parts if part.name == name)


def drummed(score):
    """How each kind of part of a score makes room for its low drum: {how: gain}."""
    drum, beats = of(score, 'low drum').notes, score.clock.beats
    return {'low': between(drum, beats, 0.8), 'bed': aside(drum, 0.6, 0.4, beats), 'riff': aside(drum, 0.32, 0.22, beats), 'tune': aside(drum, 0.12, 0.2, beats)}


FIGHT_ROOM = drummed(slowed.SCORE)
LOW, BED, RIFF, TUNE = (FIGHT_ROOM[how] for how in ('low', 'bed', 'riff', 'tune'))
STILLED = let_go(of(slowed.SCORE, 'low drum').notes, slowed.SCORE.clock.beats)

CHANGES = {
    # the low end
    'floor': dict(level=-25, gain=LOW, tone={'highpass': 28}),
    'basses': dict(gain=LOW, tone={'highpass': 48}),
    'low drum': dict(level=-24.4, space=-20, gain=STILLED, tone={'highpass': 40}),
    'knock': dict(level=-31, space=-18, tone={'highpass': 85}),
    'mid drum': dict(pan=-0.3, tone={'highpass': 105}),
    'pulse': dict(gain=RIFF, tone={'highpass': 105}),
    'tuba': dict(gain=TUNE, tone={'highpass': 82}),
    'low saw': dict(gain=RIFF, tone={'highpass': 100, 'shelves': ((400, 4),)}),
    'falls': dict(voice=made.boom(ring=0.72, knock=1.1), level=-27.4, space=-15),
    'great drum': dict(tone={'highpass': 34}, space=-15),
    'rushing drum': dict(pan=0.35, tone={'highpass': 125}),
    # the ground over it
    'held strings': dict(voice=narrowed(of(shipped.FIGHT, 'held strings'), 0.65), space=-7, gain=together(BED, along((1, 0), (4.5, 0), (6, 1.5), (8.5, 1.5), (9, 0), (13, 0), (15, 1.5), (16.5, 1), (17, 0))), tone={'highpass': 190, 'shelves': dip(350, 1100, 2)}),
    'short cellos': dict(gain=RIFF, tone={'highpass': 110}),
    'short violas': dict(gain=RIFF, tone={'highpass': 200}),
    # the Thunder
    'trombones': dict(level=-22.5, space=-13, gain=TUNE, tone={'highpass': 100, 'shelves': ((800, 2.5),)}),
    'horns': dict(pan=-0.4, space=-5, gain=TUNE, tone={'highpass': 130}),
    # the Lightning
    'violins': dict(voice=narrowed(of(shipped.FIGHT, 'violins'), 0.5), level=-23.8, pan=-0.1, space=-13, gain=TUNE, tone={'highpass': 300, 'shelves': ((2500, 4),)}),
    'thin saw': dict(voice=made.pulse(shut=1500, wide=5200, close_ms=170, release=0.12, cents=5), pan=0.12),
    'bar': dict(voice=made.echoing(made.struck((1, 2.76, 5.4), (1, 0.3, 0.12), ring=0.8, mallet=0.12, mallet_hz=(1200, 5000)), beats=1, times=2, keep=0.5, wet=0.25), level=-30.5, gain=along((1, 0), (14.7, 0), (14.76, -30), (14.98, -30), (15, 0), (17, 0))),
    'sparks': dict(gain=RIFF, pan=0.42),
    # both and more
    'high brass': dict(level=-22.3, gain=TUNE, tone={'highpass': 300, 'shelves': ((350, -1), (700, 1.5), (2200, 1.5))}),
    'high violins': dict(level=-29.5, pan=0.4, space=-7, gain=BED, tone={'highpass': 300}),
    'choir': dict(level=-29.7, gain=BED, tone={'highpass': 260, 'lowpass': 5000, 'shelves': dip(400, 1200, 2)}),
    'race': dict(gain=RIFF),
}
DRAWN = Part('drawn cymbal', 'base', Sampled(0, 119), line('r:4 | ' * 7 + 'mf r:2.34 C4:1.66 | ' + 'r:4 | ' * 7 + 'f r:2.34 C4:1.66'), -37, pan=-0.15, space=-12, pitched=False)
FIGHT = lifted(slowed.SCORE, CHANGES, more=[DRAWN], master=MASTER, loudness=-17.7)


def at_the_edges(score, own, loudness):
    """The intro or the end as the fight is: its parts stand where those of the same name do, and make room for its own drum."""
    room = drummed(score)
    drum = {'low drum': dict(level=of(score, 'low drum').level + 1.5, space=-18, gain=let_go(of(score, 'low drum').notes, score.clock.beats)), 'knock': dict(space=-18, tone={'highpass': 110}), 'floor': dict(level=of(score, 'floor').level + 1.5, gain=room['low'], tone={'highpass': 28})}
    shared = {
        'low saw': dict(gain=room['riff'], tone={'highpass': 90, 'shelves': ((400, 4),)}),
        'held strings': dict(voice=narrowed(of(score, 'held strings'), 0.65), gain=room['bed'], tone=CHANGES['held strings']['tone']),
        'trombones': dict(space=-13, gain=room['tune'], tone=CHANGES['trombones']['tone']),
        'violins': dict(voice=narrowed(of(score, 'violins'), 0.6), gain=room['tune'], tone={'highpass': 260, 'shelves': ((2500, 2.5),)}),
    }
    changes = drum | shared
    changes = {name: changes.get(name, {}) | own.get(name, {}) for name in {*changes, *own}}
    return lifted(score, changes, master=MASTER, loudness=loudness)


INTRO = at_the_edges(shipped.INTRO, {
    'horns': dict(level=-23, space=-10, tone={'highpass': 120, 'shelves': ((900, 2),)}),
    'pulse': dict(gain=drummed(shipped.INTRO)['riff'], tone={'highpass': 95}),
}, -19)
END = at_the_edges(shipped.END, {
    'high brass': dict(level=-23.3, tone={'highpass': 260, 'shelves': ((700, 1.5),)}),
    'horns': dict(pan=-0.4, space=-6, tone={'highpass': 120}),
    'violins': dict(level=-27.5),
    'choir': dict(gain=drummed(shipped.END)['bed'], tone=CHANGES['choir']['tone']),
}, -18)
HOLD = lifted(shipped.HOLD, {}, master=MASTER)

SCORES = {'fight': FIGHT, 'intro': INTRO, 'hold': HOLD, 'end': END}

LISTEN_FOR = {
    'intro': 'The kept intro, clearer: does it still turn dark in its second bar and throw you into the fight?',
    'base': 'The ground under both voices, never heard alone: do the drum strokes stand clear of the bass?',
    'thunder': 'Over the base: is the low tune easier to follow, and as heavy as before?',
    'lightning': 'Over the base: does it stand nearer without growing sharp? With the Thunder: do you hear both tunes?',
    'hold': 'The one tone under the count, as it was.',
    'fury': 'With all the others: can you still hear both twins under it, and is the slowed figure still slow enough?',
    'end': 'The kept end, clearer: does it still close the fight?',
}

if __name__ == '__main__':
    take = asked('M2')
    for score in SCORES.values():
        report(score)
    if take:
        about = {'source': 'recipes/M2/twins_lift.py', 'licence': LICENCE}
        sounds = {}
        for score in (INTRO, FIGHT, HOLD, END):
            records = {stem: about | {'listen_for': LISTEN_FOR[stem], 'standing': shipped.STANDING.get(stem)} for stem in score.stems}
            sounds |= publish(score, take, records, shipped.MIXES if score is FIGHT else ())[0]
        previews = {'preview/mus.twins.fight-through.wav': pcm(shipped.fight_through(sounds, FIGHT.clock), 2)}
        for voice in ('thunder', 'lightning'):
            previews[f'preview/mus.twins.count-hold+{voice}.wav'] = pcm(np.concatenate([sounds['hold']] * 2) + shipped.QUIETLY * sounds[voice], 1)
        take.save(previews, FIGHT.clock.rate)
