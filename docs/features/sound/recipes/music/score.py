"""A score and its rendering: parts of notes, each in one stem, become stems of one length that add up to the mix."""

import argparse
import zlib
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass, field

import numpy as np

from tools import sounds  # puts tools/ on the path
from records import Take

from . import circle
from .clock import BEATS_PER_BAR, Clock
from .instruments import Line
from .sampler import LEAD_IN, Sampled

HEADROOM = 0.8
STILL = 0.001


@dataclass(frozen=True)
class Once:
    """A piece that is played once: its file ends after `beats`, faded over the last `fade` of them. The score's clock
    holds spare bars after that, so that what still rings there never comes round to the start."""

    beats: float
    fade: float = 0.02


@dataclass(frozen=True)
class Part:
    """`level` is how loud the part is alone, in LUFS against the other parts; `space` the reverberation in dB under it. A `figure`
    is a pattern of chord notes, not a voice that leads; `doubles` names the parts it colours in octaves on purpose. `gain` takes beats of the
    piece and gives a factor each, whatever plays the part: how it steps aside (`aside`), or comes forward."""

    name: str
    stem: str
    voice: object
    notes: list
    level: float
    pan: float = 0.0
    space: float | None = -12.0
    lean_ms: float = 0.0
    tone: dict = field(default_factory=dict)
    lead: bool = False
    pitched: bool = True
    figure: bool = False
    doubles: tuple = ()
    gain: object = None


@dataclass(frozen=True)
class Score:
    id: str
    clock: Clock
    key: str
    stems: tuple
    chords: dict
    parts: list
    space: dict
    loudness: float
    seed: int
    claims: list
    answers: dict
    once: Once | None = None
    master: dict = field(default_factory=dict)
    """The tone of every stem alike, as `equalize` takes it. It is linear, so the stems still add up to the mix."""


def cut(sound, score):
    """The file of a piece that is played once. An early attack at the first beat lies at the circle's end and is dropped."""
    clock, once = score.clock, score.once
    spare = np.abs(sound[-clock.beat : -clock.beat // 2]).max()
    if spare > STILL:
        raise RuntimeError(f'{score.id} still rings at {spare:.4f} where its clock ends: give it more spare bars')
    sound = sound[: clock.at(once.beats)].copy()
    opening, fade = clock.rate // 1000, clock.at(once.fade)
    sound[:opening] *= np.linspace(0, 1, opening)[:, None]
    sound[-fade:] *= np.cos(np.linspace(0, np.pi / 2, fade))[:, None] ** 2
    return sound


def integrated(sound, rate):
    return sounds.loudness(sound, rate, True)[1]


def aside(hits, deep, back=0.22, beats=None):
    """The gain of what steps aside for each of `hits`, by `deep` for the loudest, and is `back` after about so many beats. `beats` is how long the circle
    is: what a hit near its end still holds down lies at its start."""
    loudest = max(hit.velocity for hit in hits)
    struck = {}
    for hit in hits:
        struck[hit.start] = max(struck.get(hit.start, 0), hit.velocity / loudest)
    if beats:
        struck |= {start - beats: loud for start, loud in struck.items()}
    starts = np.array(sorted(struck))
    depths = deep * np.array([struck[start] for start in starts])

    def gain(at):
        last = np.searchsorted(starts, at + 1e-9, 'right') - 1
        held = np.where(last >= 0, depths[last] * np.exp(-np.maximum(at - starts[last], 0) / back), 0)
        return 1 - held

    return gain


def moved_by(gain, clock):
    """`gain` over the whole circle, a factor a sample, with no corner that would click."""
    soft = np.hanning(int(0.008 * clock.rate))
    factor = gain(np.arange(clock.length) / clock.beat)
    return np.convolve(np.pad(factor, len(soft), 'wrap'), soft / soft.sum(), 'same')[len(soft) : -len(soft)]


def play(part, score, impulse):
    clock = score.clock
    buffer = np.zeros((clock.length, 2))
    if isinstance(part.voice, Sampled):
        circle.lay(buffer, clock.at(-LEAD_IN, part.lean_ms), part.voice.play(part.notes, clock))
        left, right = circle.pan(part.pan)
        buffer *= (left, right)
    elif isinstance(part.voice, Line):
        circle.lay(buffer, clock.at(0, part.lean_ms), part.voice.line(part.notes, clock) * circle.pan(part.pan))
    else:
        left, right = circle.pan(part.pan)
        for i, note in enumerate(part.notes):
            rng = np.random.default_rng([score.seed, zlib.crc32(part.name.encode()), i])
            sound = part.voice(note, clock, rng)
            sound = (sound if sound.ndim == 2 else sound[:, None]) * (left, right)
            circle.lay(buffer, clock.at(note.start, part.lean_ms), sound)
    if part.gain:
        buffer *= moved_by(part.gain, clock)[:, None]
    if part.tone:
        buffer = circle.equalize(buffer, clock.rate, **part.tone)
    if part.space is not None:
        wet = circle.reverberate(buffer, impulse)
        wet *= np.sqrt((buffer**2).mean() / (wet**2).mean()) * 10 ** (part.space / 20)
        buffer = buffer + wet
    return buffer * 10 ** ((part.level - integrated(buffer, clock.rate)) / 20)


def mastered(stems, score):
    return {name: circle.equalize(sound, score.clock.rate, **score.master) if score.master else sound for name, sound in stems.items()}


def render(score):
    """Each stem's sound, at one gain that gives the whole set its loudness."""
    impulse = circle.space(score.clock.rate, seed=score.seed, **score.space)
    with ThreadPoolExecutor(max_workers=6) as threads:
        alone = dict(zip([p.name for p in score.parts], threads.map(lambda p: play(p, score, impulse), score.parts)))
    stems = {name: sum(alone[p.name] for p in score.parts if p.stem == name) for name in score.stems}
    stems = {name: circle.centre_lows(sound, score.clock.rate) for name, sound in stems.items()}
    stems = mastered(stems, score)
    whole = sum(stems.values())
    gain = 10 ** ((score.loudness - integrated(whole, score.clock.rate)) / 20)
    peak = np.abs(whole).max() * gain
    if peak > HEADROOM:
        raise RuntimeError(f'the whole set peaks at {peak:.2f}: rebalance a part, a limiter would break the sum')
    return {name: sound * gain for name, sound in stems.items()}, {n: s * gain for n, s in alone.items()}


def pcm(sound, seed):
    """16 bits with dither; a sample past full scale would come back with the other sign."""
    rng = np.random.default_rng(seed)
    dither = rng.random(sound.shape) - rng.random(sound.shape)
    dithered = np.round(sound * 32767 + dither)
    if np.abs(dithered).max() >= 32767:
        raise RuntimeError(f'a sample reaches full scale: {np.abs(sound).max():.3f}')
    return dithered.astype(np.int16)


def asked(package):
    """The take that a score's command line asks for, None for its questions alone."""
    options = argparse.ArgumentParser()
    options.add_argument('take', nargs='?', help="draft, or a round's number; without it nothing is rendered")
    options.add_argument('--again', action='store_true', help='replace a round that the owner has not been given')
    options = options.parse_args()
    return options.take and Take(package, None if options.take == 'draft' else int(options.take), options.again)


def publish(score, take, records, mixes=None):
    """Writes the stems and the `mixes` of them the game can play, by default each stem over those before it; `records`
    adds what the manifest says of each stem, with the reasons for its flags as `standing`."""
    stems, alone = render(score)
    if score.once:
        stems = {name: cut(sound, score) for name, sound in stems.items()}
    files = {f'{score.id}.{stem}.wav': pcm(sound, [score.seed, i]) for i, (stem, sound) in enumerate(stems.items())}
    names = list(stems)
    for count, mix in enumerate([names[:n] for n in range(1, len(names) + 1)] if mixes is None else mixes, 1):
        files[f'preview/{score.id}.{count}-{"+".join(mix)}.wav'] = pcm(sum(stems[n] for n in mix), [score.seed, 9])
    take.save(files, score.clock.rate)
    bars = score.once.beats / BEATS_PER_BAR if score.once else score.clock.bars
    for stem in stems:
        told = {'category': 'music', 'set': score.id, 'stem': stem, 'bars': bars, 'bpm': score.clock.bpm, 'key': score.key}
        enter(take, score, f'{score.id}.{stem}', told | records[stem])
    return stems, alone


def enter(take, score, name, told):
    """The record of one written file."""
    heard, kind = ('r', 'one-shot') if score.once else ('always', 'loop')
    entry = {'id': name, 'heard': heard, 'kind': kind, 'way': 'score', 'files': [f'{name}.wav'], 'author': 'jTD'} | told
    standing = entry.pop('standing', None)
    take.record(entry, standing)
