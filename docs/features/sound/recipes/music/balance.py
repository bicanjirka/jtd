"""Balances a score in seconds, by figures: every part is rendered once and kept, and only its level is applied anew.

    python -m recipes.music.balance <module> [<key>] <first bar>-<last bar>[,...] [--against <wav>@<bar>] [--over <part>[+<part>]]

from docs/features/sound, such as `python -m recipes.music.balance recipes.M6.monolith_lift night 77-92 --over "driving cellos"`. The module holds the score as
SCORES[key], or as its one Score. A part is rendered anew only where its notes, its voice or its space changed. It writes the whole piece to audition/kept/ and prints
for the named bars:

  weights   how far each part lies under the whole, band by band: what fills a band, what covers what, where mud stands
  a beat    the level through one beat in 32 steps, under its loudest: deep valleys are what pulses, a flat row is a blur
  peaks     the highest samples and the parts that make them: what costs the headroom
  against   the bands beside another file, from its bar on, dB: what a new version lost or won, the two stretches brought to one loudness
  over      how far the named parts stand over all the rest, in their four clearest third octaves: whether the tune is still heard

Nothing here says that it sounds good. A round is still rendered by the score's own command.
"""

import argparse
import hashlib
import importlib
import os
import subprocess
import sys
import time
import types
from concurrent.futures import ThreadPoolExecutor
from dataclasses import fields, is_dataclass, replace

import numpy as np
import soundfile
from scipy import signal

from . import circle
from .sampler import AUDITION
from .score import Score, integrated, mastered, play

KEPT = AUDITION / 'kept'
AT_ONCE = 4
LEVEL = -20
"""What a kept part is as loud as, in LUFS."""
BANDS = ((30, 45), (45, 90), (90, 160), (160, 350), (350, 800), (800, 2000), (2000, 5000), (5000, 16000))
BEAT_BANDS = {'sub': (30, 130), 'bass mids': (130, 700), 'mids': (700, 3000), 'top': (4000, 14000)}
STEPS = 32


def told(x, seen=()):
    """All that decides how `x` sounds, as text: a function by its code and what it closes over, anything else by what it holds."""
    if isinstance(x, types.FunctionType):
        if id(x) in seen:
            return x.__qualname__
        seen = (*seen, id(x))
        named = [x.__globals__[n] for n in x.__code__.co_names if n in x.__globals__ and not isinstance(x.__globals__[n], types.ModuleType)]
        constants = [told_code(c) if isinstance(c, types.CodeType) else repr(c) for c in x.__code__.co_consts]
        return repr((x.__code__.co_code, constants, [told(c.cell_contents, seen) for c in x.__closure__ or ()], told(x.__defaults__, seen), [told(n, seen) for n in named]))
    if isinstance(x, np.ndarray):
        return hashlib.md5(x.tobytes()).hexdigest()
    if isinstance(x, (list, tuple)):
        return '[' + ','.join(told(y, seen) for y in x) + ']'
    if isinstance(x, dict):
        return '{' + ','.join(f'{k}:{told(v, seen)}' for k, v in x.items()) + '}'
    if isinstance(x, type):
        return x.__qualname__ + ''.join(told(x.__dict__[n], seen) for n in ('play', 'line') if n in x.__dict__)
    if is_dataclass(x):
        return told(type(x), seen) + told([getattr(x, f.name) for f in fields(x)], seen)
    if hasattr(x, '__dict__') and not callable(x):
        return told(type(x), seen) + told(vars(x), seen)
    return getattr(x, '__qualname__', repr(x))


def told_code(code):
    return repr((code.co_code, code.co_names, [told_code(c) if isinstance(c, types.CodeType) else repr(c) for c in code.co_consts]))


def kept(part, score):
    said = told(replace(part, level=0, stem='')) + told(score.space) + f'{score.seed} {score.clock}'
    return KEPT / f"{part.name.replace(' ', '-')}-{hashlib.md5(said.encode()).hexdigest()[:12]}.npy"


def keep(part, score):
    file = kept(part, score)
    if not file.exists():
        sound = play(replace(part, level=LEVEL), score, circle.space(score.clock.rate, seed=score.seed, **score.space))
        half = file.with_suffix(f'.{os.getpid()}.npy')
        np.save(half, sound.astype(np.float32))
        half.replace(file)


def keep_all(score, asked):
    """Each part that is missing in a process of its own, a few at a time and at low priority."""
    KEPT.mkdir(parents=True, exist_ok=True)
    todo, running = [i for i, part in enumerate(score.parts) if not kept(part, score).exists()], []
    print(f'{len(todo)} of {len(score.parts)} parts to render')
    while todo or running:
        if any(process.poll() for process in running):
            sys.exit('a part could not be rendered: see above')
        running = [process for process in running if process.poll() is None]
        while todo and len(running) < AT_ONCE:
            command = [sys.executable, '-m', 'recipes.music.balance', *asked, '--part', str(todo.pop())]
            running.append(subprocess.Popen(command, creationflags=getattr(subprocess, 'BELOW_NORMAL_PRIORITY_CLASS', 0)))
        time.sleep(0.2)


def bands(sound, rate, edges=BANDS):
    f, power = signal.welch(sound.mean(axis=1), rate, nperseg=8192)
    return np.array([10 * np.log10(power[(f >= low) & (f < high)].sum() * f[1] + 1e-14) for low, high in edges])


def through_a_beat(sound, rate, beat, low, high):
    heard = signal.sosfiltfilt(signal.butter(3, (low, high), 'bandpass', fs=rate, output='sos'), sound.mean(axis=1))
    step = beat // STEPS
    beats = heard[: len(heard) // beat * beat].reshape(-1, beat)[:, : step * STEPS]
    level = np.sqrt((beats.reshape(len(beats), STEPS, step) ** 2).mean(axis=2)).mean(axis=0)
    return 20 * np.log10(level / level.max() + 1e-6)


def thirds(sound, rate):
    f, _, spectrum = signal.stft(sound.mean(axis=1), rate, nperseg=4096, noverlap=3072)
    centres = [100 * 2 ** (i / 3) for i in range(17)]
    return np.array([(np.abs(spectrum[(f >= c / 2 ** (1 / 6)) & (f < c * 2 ** (1 / 6))]) ** 2).sum(axis=0) for c in centres])


def over(own, rest, rate):
    mine, others = thirds(own, rate), thirds(rest, rate)
    sounding = mine.sum(axis=0) > mine.sum(axis=0).max() * 0.01
    stands = 10 * np.log10((mine[:, sounding] + 1e-15) / (others[:, sounding] + 1e-15))
    return float(np.median(np.sort(stands, axis=0)[-4:].mean(axis=0)))


def find(module, key):
    if key:
        return module.SCORES[key]
    return next(value for value in vars(module).values() if isinstance(value, Score))


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument('module')
    options.add_argument('key', nargs='?')
    options.add_argument('bars')
    options.add_argument('--against')
    options.add_argument('--over')
    options.add_argument('--part', type=int, help=argparse.SUPPRESS)
    options = options.parse_args()
    score = find(importlib.import_module(options.module), options.key)
    if options.part is not None:
        return keep(score.parts[options.part], score)

    asked = [options.module, *([options.key] if options.key else []), options.bars]
    keep_all(score, asked)
    clock, rate = score.clock, score.clock.rate
    # Each part gets the master's tone as the whole does, or the rest under a tune would hold what the master adds to that tune.
    with ThreadPoolExecutor(AT_ONCE) as threads:
        alone = dict(zip([part.name for part in score.parts], threads.map(lambda part: mastered({'': np.load(kept(part, score), mmap_mode='r')}, score)[''].astype(np.float32), score.parts)))
    gains = {part.name: np.float32(10 ** ((part.level - LEVEL) / 20)) for part in score.parts}
    whole = circle.centre_lows(sum(alone[name] * gains[name] for name in alone), rate)
    gain = 10 ** ((score.loudness - integrated(whole, rate)) / 20)
    whole *= gain
    file = KEPT / f'{score.id}.wav'
    soundfile.write(file, np.clip(whole, -1, 1), rate, subtype='PCM_16')
    print(f'{file}: highest sample {np.abs(whole).max():.2f}')

    for span in options.bars.split(','):
        first, last = map(int, span.split('-'))
        a, b = clock.at((first - 1) * 4), clock.at(last * 4)
        mix, parts = whole[a:b], {name: alone[name][a:b] * gains[name] * gain for name in alone}
        print(f'\n== bars {span}, dB under the whole in each band')
        print(' ' * 22, *(f'{low:>6}' for low, _ in BANDS))
        level = bands(mix, rate)
        print('the whole, its level'.ljust(22), *(f'{x:6.0f}' for x in level))
        for name, sound in parts.items():
            under = bands(sound, rate) - level
            if under.max() > -14:
                print(name.ljust(22), *(f'{x:6.0f}' if x > -20 else '     .' for x in under))
        print(f'through a beat, {STEPS} steps, dB under its loudest')
        for name, edges in BEAT_BANDS.items():
            print(name.ljust(10), *(f'{x:4.0f}' for x in through_a_beat(mix, rate, clock.beat, *edges)))
        print('its highest samples')
        loud = np.abs(mix).max(axis=1)
        for i in sorted({int(i) // clock.beat: int(i) for i in np.argsort(loud)[-2000:]}.values(), key=lambda i: -loud[i])[:4]:
            side = int(np.abs(mix[i]).argmax())
            by = sorted(((sound[i, side], name) for name, sound in parts.items()), key=lambda x: -abs(x[0]))[:5]
            print(f'  bar {(a + i) / clock.beat / 4 + 1:.2f}: {mix[i, side]:.2f} =', ', '.join(f'{name} {x:.2f}' for x, name in by))
        if options.over:
            named = options.over.split('+')
            own = sum(parts[name] for name in named)
            print(f'{options.over} over the rest: {over(own, mix - own, rate):+.1f} dB')
        if options.against:
            path, _, bar = options.against.rpartition('@')
            other, _ = soundfile.read(path, always_2d=True)
            start = clock.at((int(bar) - 1) * 4)
            other = other[start : start + b - a]
            louder = integrated(mix, rate) - integrated(other, rate)
            print(f'against {path} from bar {bar}, both equally loud:', ' '.join(f'{low}-{high}:{x:+.1f}' for (low, high), x in zip(BANDS, level - bands(other, rate) - louder)))


if __name__ == '__main__':
    main()
