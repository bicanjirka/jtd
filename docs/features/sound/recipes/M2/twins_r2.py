"""The storm's twins, round 2: `fury` with its fastest figure at half the speed; every other stem is round 1's (`twins.py`).

The owner heard a layer that is too fast in the fight and could not say which. Counted in the score, the figure with the
most notes a second is `race`, a thin sawtooth in sixteenths in the middle register, 8 a second in most bars. Here it plays
eighths, the same chord notes on the same beats, so the gallop under it is the drum's alone. It is a first guess: the pulse of
`base` runs nearly as fast (7.3 a second), lower and through the whole fight.

The set keeps round 1's gain, so the new `fury` lies over the old stems as the old one did.
"""

from dataclasses import replace

import numpy as np

from recipes.M2.twins import FIGHT, FURY, RACE_NOTES, arc
from recipes.music.notation import patterns, pools
from recipes.music.score import asked, enter, pcm, render

STEM = 'fury'
SLOWED = {'a': 'a.1. b.1. a.1. b.2.', 'b': 'a.1. b.1. a... ....', 'c': 'a.2. b.2. a.2. b.2.'}
ORDER = 'a a a a a a a a  a a a a a b c c'
HALF_THE_NOTES_DB = -3

race = next(p for p in FURY if p.name == 'race')
slowed = replace(race, notes=arc(patterns(ORDER, SLOWED, pools(RACE_NOTES), gate=0.8, velocity=0.55)), level=race.level + HALF_THE_NOTES_DB)
SCORE = replace(FIGHT, parts=[slowed if p is race else p for p in FIGHT.parts])


def a_second(notes, score):
    return len({n.start for n in notes}) * score.clock.bpm / 60 / score.clock.beats


def of_stem(score):
    return [n for p in score.parts if p.stem == STEM for n in p.notes]


if __name__ == '__main__':
    take = asked('M2')
    for score, own in ((FIGHT, race), (SCORE, slowed)):
        print(f'race {a_second(own.notes, score):.2f} notes a second, all of {STEM} {a_second(of_stem(score), score):.2f} onsets')
    if take:
        first, now = render(FIGHT)[0], render(SCORE)[0]
        # The other stems are the same sound, so their ratio is the gain between the two renderings.
        gain = np.sqrt((first['base'] ** 2).sum() / (now['base'] ** 2).sum())
        fury = now[STEM] * gain
        name = f'{SCORE.id}.{STEM}'
        whole = sum(first[s] for s in FIGHT.stems if s != STEM) + fury
        take.save({f'{name}.wav': pcm(fury, [SCORE.seed, FIGHT.stems.index(STEM)]),
                   'preview/mus.twins.all-with-slowed-fury.wav': pcm(whole, [SCORE.seed, 9])}, SCORE.clock.rate)
        print(f'gain against its own rendering {20 * np.log10(gain):+.2f} dB; the whole set peaks at {np.abs(whole).max():.2f}')
        enter(take, SCORE, name, {
            'category': 'music', 'set': SCORE.id, 'stem': STEM, 'bars': SCORE.clock.bars, 'bpm': SCORE.clock.bpm, 'key': SCORE.key,
            'source': 'recipes/M2/twins_r2.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)',
            'listen_for': 'The thin fast synthesizer figure now runs at half its speed. Against round 1: is this the layer that was too fast, and does the fight still grow?'})
