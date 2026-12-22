"""A score and its rendering: parts of notes, each in one stem, become stems of one length that add up to the mix."""

import json
import zlib
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass, field
from pathlib import Path

import numpy as np
import soundfile

from tools import sounds

from . import circle
from .clock import Clock
from .sampler import LEAD_IN, Sampled

SET = Path(__file__).resolve().parents[2] / 'audition/set1'
HEADROOM = 0.8


@dataclass(frozen=True)
class Part:
    """`level` is how loud the part is alone, in LUFS against the other parts; `space` the reverberation in dB under it. A `figure`
    is a pattern of chord notes, not a voice that leads; `doubles` names the parts it colours in octaves on purpose."""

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


def integrated(sound, rate):
    return sounds.loudness(sound, rate, True)[1]


def play(part, score, impulse):
    clock = score.clock
    buffer = np.zeros((clock.length, 2))
    if isinstance(part.voice, Sampled):
        circle.lay(buffer, clock.at(-LEAD_IN, part.lean_ms), part.voice.play(part.notes, clock))
        left, right = circle.pan(part.pan)
        buffer *= (left, right)
    else:
        left, right = circle.pan(part.pan)
        for i, note in enumerate(part.notes):
            rng = np.random.default_rng([score.seed, zlib.crc32(part.name.encode()), i])
            sound = part.voice(note, clock, rng)
            sound = (sound if sound.ndim == 2 else sound[:, None]) * (left, right)
            circle.lay(buffer, clock.at(note.start, part.lean_ms), sound)
    if part.tone:
        buffer = circle.equalize(buffer, clock.rate, **part.tone)
    if part.space is not None:
        wet = circle.reverberate(buffer, impulse)
        wet *= np.sqrt((buffer**2).mean() / (wet**2).mean()) * 10 ** (part.space / 20)
        buffer = buffer + wet
    return buffer * 10 ** ((part.level - integrated(buffer, clock.rate)) / 20)


def render(score):
    """Each stem's sound, at one gain that gives the whole set its loudness."""
    impulse = circle.space(score.clock.rate, seed=score.seed, **score.space)
    with ThreadPoolExecutor(max_workers=6) as threads:
        alone = dict(zip([p.name for p in score.parts], threads.map(lambda p: play(p, score, impulse), score.parts)))
    stems = {name: sum(alone[p.name] for p in score.parts if p.stem == name) for name in score.stems}
    stems = {name: circle.centre_lows(sound, score.clock.rate) for name, sound in stems.items()}
    whole = sum(stems.values())
    gain = 10 ** ((score.loudness - integrated(whole, score.clock.rate)) / 20)
    peak = np.abs(whole).max() * gain
    if peak > HEADROOM:
        raise RuntimeError(f'the whole set peaks at {peak:.2f}: rebalance a part, a limiter would break the sum')
    return {name: sound * gain for name, sound in stems.items()}, {n: s * gain for n, s in alone.items()}


def write(path, sound, rate, seed):
    path.parent.mkdir(parents=True, exist_ok=True)
    rng = np.random.default_rng(seed)
    dither = rng.random(sound.shape) - rng.random(sound.shape)
    soundfile.write(path, np.round(sound * 32767 + dither).astype(np.int16), rate, subtype='PCM_16')


def publish(score, package, number, records):
    """Writes the stems and the mixes the game can play; `records` adds what the manifest says of each stem."""
    folder = SET / package
    stems, alone = render(score)
    rate = score.clock.rate
    entries = []
    for i, (stem, sound) in enumerate(stems.items()):
        file = f'r{number}/{score.id}.{stem}.wav'
        write(folder / file, sound, rate, [score.seed, i])
        entry = {'id': f'{score.id}.{stem}', 'package': package, 'round': number, 'category': 'music'}
        entry |= {'heard': 'always', 'kind': 'loop', 'way': 'score', 'files': [file]}
        entry |= {'seconds': round(score.clock.length / rate, 3)}
        entry |= {'level': round(float(integrated(sound, rate)), 1)}
        entry |= {'set': score.id, 'stem': stem, 'bars': score.clock.bars, 'bpm': score.clock.bpm, 'key': score.key}
        entries.append(entry | {'author': 'jTD'} | records[stem])
    names = list(stems)
    for count in range(1, len(names) + 1):
        mix = sum(stems[n] for n in names[:count])
        write(folder / f'r{number}/preview/{score.id}.{count}-{"+".join(names[:count])}.wav', mix, rate, [score.seed, 9])
    _record(folder / 'manifest.json', entries)
    return stems, alone


def _record(path, entries):
    kept = json.loads(path.read_text(encoding='utf-8')) if path.exists() else []
    ours = {(e['id'], e['round']) for e in entries}
    kept = [e for e in kept if (e['id'], e['round']) not in ours] + entries
    rows = ',\n '.join(json.dumps(e, ensure_ascii=False) for e in sorted(kept, key=lambda e: (e['round'], e['id'])))
    path.write_text(f'[{rows}]\n', encoding='utf-8')
