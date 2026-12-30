"""What lifting a kept piece shares (`MUSIC.md` beside the skill): the piece stands as it was but for what is named, and a claim proves that its tune does."""

from dataclasses import replace

import numpy as np

from recipes.M5.night_sketches import Echoing

from .score import publish

LICENCE = 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)'
KEPT = 'every pitch still sounds where it did, in every part'


def lifted(was, changes, more=(), gone=(), **about):
    """The score `was` with each part that `changes` names altered as told there, {name: {field: value}}, without those of `gone` and with `more` beside them."""
    if unknown := {*changes, *gone} - {part.name for part in was.parts}:
        raise ValueError(f'no part of {was.id}: {sorted(unknown)}')
    parts = [replace(part, **changes.get(part.name, {})) for part in was.parts if part.name not in gone]
    return replace(was, parts=[*parts, *more], claims=[*was.claims, (KEPT, lambda score: same_tune(was, score))], **about)


def same_tune(was, now):
    """Whether every part that has pitches has them all, at their times. How long and how loud a note is may have changed: that is the sound's."""
    told = lambda score: {part.name: [(round(n.start, 4), n.pitch) for n in part.notes] for part in score.parts if part.pitched}
    before, after = told(was), told(now)
    return all(after.get(name) == notes for name, notes in before.items())


def shortened(notes, by):
    """The same notes, each only `by` of its length: air before the next one."""
    return [replace(n, length=n.length * by) for n in notes]


def echoed(part, beats, wet, times=4):
    """The sampled voice of `part` with echoes that cross from side to side."""
    voice = part.voice
    return Echoing(voice.bank, voice.program, voice.curve, beats=beats, times=times, wet=wet)


def along(*points):
    """A gain that follows (bar, dB) points, straight between them."""
    bars, levels = zip(*points)
    return lambda beats: 10 ** (np.interp(beats / 4 + 1, bars, levels) / 20)


def together(*gains):
    return lambda beats: np.prod([gain(beats) for gain in gains], axis=0)


def dip(low, high, by):
    """The shelves that take `by` dB out of the range between two frequencies."""
    return (low, -by), (high, by)


def publish_bed(score, take, source, listen_for, standing=None):
    """A level's music, one stem, whole alone."""
    publish(score, take, {'bed': {'category': 'music', 'source': source, 'licence': LICENCE, 'listen_for': listen_for, 'standing': standing}}, mixes=[])
