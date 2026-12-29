"""What makes loud music dense: clipping, compression, filters that move, and a group of parts that goes through them as one."""

from types import SimpleNamespace

import numpy as np
from scipy import signal

from . import circle
from .instruments import Line
from .score import play


def decibels(factor):
    return 20 * np.log10(np.maximum(factor, 1e-6))


def clipped(sound, drive=1.0, over=4):
    """Rounds off what goes past 1, at `over` times the rate, since a clipped sound has overtones that would fold back."""
    fine = signal.resample_poly(sound * drive, over, 1, axis=0)
    return signal.resample_poly(np.tanh(fine), 1, over, axis=0)[: len(sound)]


def pressed(sound, rate, over_db, ratio, attack_ms=8, release_ms=90, under_db=None, lift=0.0):
    """Turns down what is louder than `over_db`; with `under_db` it lifts what is softer, by `lift` of the distance and at most 12 dB."""
    hop = 32
    mono = np.abs(sound).max(axis=1) if sound.ndim == 2 else np.abs(sound)
    peaks = np.pad(mono, (0, -len(mono) % hop)).reshape(-1, hop).max(axis=1)
    up, down = (np.exp(-hop / rate / (ms / 1000)) for ms in (attack_ms, release_ms))
    level, levels = 0.0, np.empty(len(peaks))
    for i, peak in enumerate(peaks.tolist()):
        level = peak + (level - peak) * (up if peak > level else down)
        levels[i] = level
    levels = decibels(levels)
    gain = -np.maximum(0, levels - over_db) * (1 - 1 / ratio)
    if under_db is not None:
        gain += np.where(levels > -65, np.clip((under_db - levels) * lift, 0, 12), 0)
    smooth = np.interp(np.arange(len(mono)), np.arange(len(gain)) * hop + hop / 2, 10 ** (gain / 20))
    return sound * (smooth[:, None] if sound.ndim == 2 else smooth)


def split(sound, rate, *at):
    """Bands that add up to the sound."""
    bands, rest = [], sound
    for hz in at:
        low = signal.sosfiltfilt(signal.butter(2, hz, fs=rate, output='sos'), rest, axis=0)
        bands.append(low)
        rest = rest - low
    return [*bands, rest]


def squashed(sound, rate, over=(-20, -22, -26), under=(-34, -36, -40), lift=0.45, depth=1.0):
    """Three bands, each held between two levels: what is soft in a sound comes forward, which gives a bass its grain."""
    bands = split(sound, rate, 260, 2400)
    pressed_bands = [pressed(band, rate, o, 4, 4, 60, u, lift) for band, o, u in zip(bands, over, under)]
    return sound * (1 - depth) + sum(pressed_bands) * depth


def moving(sound, rate, response, size=1024):
    """A filter that moves: `response(hz, seconds)` gives the factor for every frequency at every moment."""
    hop = size // 4
    shape = np.sqrt(signal.get_window('hann', size))
    padded = np.pad(sound, (size, size + -len(sound) % hop))
    frames = np.lib.stride_tricks.sliding_window_view(padded, size)[::hop] * shape
    seconds = ((np.arange(len(frames)) + 0.5) * hop - size) / rate + size / 2 / rate
    hz = np.fft.rfftfreq(size, 1 / rate)
    turned = np.fft.irfft(np.fft.rfft(frames, axis=1) * response(hz[None, :], seconds[:, None]), size, axis=1) * shape
    out = np.zeros(len(padded))
    for k in range(4):
        part = turned[k::4].ravel()
        out[k * hop : k * hop + len(part)] += part
    return out[size : size + len(sound)] / 2


def hill(hz, centre, octaves):
    """1 at `centre`, falling to both sides over so many octaves."""
    return np.exp(-((np.log2(np.maximum(hz, 1) / centre) / octaves) ** 2))


class Bus(Line):
    """Parts that go through `chain(sound, clock)` as one, as the drums of a record do. Their levels are against each other; the bus has its own in the score."""

    def __init__(self, parts, chain, seed, space=None):
        self.parts, self.chain, self.seed, self.space = parts, chain, seed, space or {'seconds': 0.5, 'dark_hz': 4200}

    def notes(self):
        return sorted((n for part in self.parts for n in part.notes), key=lambda n: (n.start, n.pitch))

    def line(self, notes, clock):
        score = SimpleNamespace(clock=clock, seed=self.seed)
        impulse = circle.space(clock.rate, seed=self.seed, **self.space)
        return self.chain(sum(play(part, score, impulse) for part in self.parts), clock)
