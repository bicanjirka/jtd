"""The struck half of the Warden's music: a drum kit that was recorded, stroke by stroke and at many strengths, and laid out here as a break is played.

The recordings are Big Rusty Drums by Karoryfer Samples, CC0 1.0, https://github.com/sfzinstruments/karoryfer.big-rusty-drums; the strokes used lie in
`audition/drums/big-rusty/`, in the folders they have there."""

import re
from functools import lru_cache

import numpy as np
import soundfile
from scipy import signal

from recipes.music.sampler import AUDITION

FOLDER = AUDITION / 'drums/big-rusty/Samples'


@lru_cache(maxsize=None)
def strokes(folder):
    """The files of one stroke at one microphone, softest first: a list of takes for each strength."""
    levels = {}
    for file in sorted((FOLDER / folder).glob('*.flac')):
        strength = re.search(r'vl(\d+)', file.name)
        levels.setdefault(int(strength[1]) if strength else 1, []).append(file)
    if not levels:
        raise RuntimeError(f'no strokes in {FOLDER / folder}')
    return [levels[k] for k in sorted(levels)]


@lru_cache(maxsize=None)
def recorded(file, semitones):
    sound, rate = soundfile.read(file, always_2d=True)
    if rate != 44_100:
        raise RuntimeError(f'{file} is at {rate} Hz')
    if semitones:
        up, down = (1000, round(1000 * 2 ** (semitones / 12)))
        sound = signal.resample_poly(sound, up, down, axis=0)
    return sound[:, [0, 0]] if sound.shape[1] == 1 else sound


def struck(microphones, ms, semitones=0, fade_ms=40, power=1.2, least=0.0, backwards=False, same=False):
    """A drum of the kit. `microphones` is a list of (folder, factor); a note's velocity picks how hard it was struck, from `least` up, and how loud it is.
    With `same` one stroke is used for all, so that every one hits alike."""

    def play(note, clock, rng):
        takes = [strokes(folder) for folder, _ in microphones]
        which = 0 if same else rng.integers(0, 1000)
        length = clock.rate * ms // 1000
        out = np.zeros((length, 2))
        for levels, (_, factor) in zip(takes, microphones):
            files = levels[round((least + (1 - least) * note.velocity) * (len(levels) - 1))]
            sound = recorded(files[which % len(files)], semitones)[:length]
            out[: len(sound)] += sound * factor
        fade = clock.rate * fade_ms // 1000
        out[-fade:] *= np.cos(np.linspace(0, np.pi / 2, fade))[:, None] ** 2
        out *= note.velocity**power / np.abs(out).max()
        return out[::-1].copy() if backwards else out

    return play


def thump(top, base, falls_ms, ring_ms, click=0.0):
    """The weight under a struck drum: a tone that falls from `top` to `base` Hz."""

    def play(note, clock, rng):
        t = np.arange(int(clock.rate * ring_ms / 1000 * 1.6)) / clock.rate
        turn = 2 * np.pi * np.cumsum(base + (top - base) * np.exp(-t / (falls_ms / 1000))) / clock.rate
        sound = np.sin(turn) * np.exp(-3.5 * (t / (ring_ms / 1000)) ** 1.6)
        sound += click * np.exp(-t / 0.0015) * rng.standard_normal(len(t))
        sound[: clock.rate // 1000] *= np.linspace(0, 1, clock.rate // 1000)
        sound[-300:] *= np.linspace(1, 0, 300)
        return sound * note.velocity**1.1

    return play


def burst(low, high, ms):
    """The hiss of a snare's wires."""

    def play(note, clock, rng):
        n = int(clock.rate * ms / 1000 * 3)
        noise = signal.sosfilt(signal.butter(2, [low, high], 'bandpass', fs=clock.rate, output='sos'), rng.standard_normal((n, 2)), axis=0)
        t = np.arange(n) / clock.rate
        noise = 0.6 * noise.mean(axis=1, keepdims=True) + 0.4 * noise
        shape = np.minimum(1, t / 0.001) * np.exp(-t / (ms / 1000)) * np.linspace(1, 0, n) ** 0.3
        return noise * shape[:, None] * note.velocity**1.3

    return play


def chirp(base=50, ring_ms=125, drive=2.2, click=0.25):
    """The kick of neurofunk: one tone that falls from the top of hearing to `base` Hz, so that a single stroke is heard on every speaker. It draws nothing at random."""

    def play(note, clock, rng):
        t = np.arange(int(clock.rate * ring_ms / 1000)) / clock.rate
        hz = base + 95 * np.exp(-t / 0.038) + 420 * np.exp(-t / 0.011) + 5200 * np.exp(-t / 0.0021)
        tone = np.sin(2 * np.pi * np.cumsum(hz) / clock.rate) * np.exp(-1.1 * t / (ring_ms / 1000))
        tick = signal.sosfilt(signal.butter(2, (2500, 11000), 'bandpass', fs=clock.rate, output='sos'), np.random.default_rng(3).standard_normal(len(t)) * np.exp(-t / 0.0022))
        sound = np.tanh(drive * tone) / np.tanh(drive) + click * tick
        sound *= np.cos(np.clip(t / t[-1] * 2.2 - 1.2, 0, 1) * np.pi / 2) ** 2
        sound[:20] *= np.linspace(0, 1, 20)
        return sound * note.velocity**1.1

    return play


def snap(base=200, ring_ms=62, wires_ms=105, wires=0.75):
    """The snare of neurofunk: a tone that drops onto `base` Hz with its overtone and falls away from it again, and wires that speak at once and are gone. The same each time."""

    def play(note, clock, rng):
        t = np.arange(int(clock.rate * 0.26)) / clock.rate
        turn = 2 * np.pi * np.cumsum(base * (1 - 0.3 * np.clip((t - 0.045) / 0.09, 0, 1)) + 150 * np.exp(-t / 0.010) + 900 * np.exp(-t / 0.002)) / clock.rate
        tone = np.tanh(1.8 * (np.sin(turn) + 0.35 * np.sin(1.72 * turn))) * np.exp(-((t / (ring_ms / 1000)) ** 1.5))
        noise = np.random.default_rng(5).standard_normal((len(t), 2)) @ np.array([[0.85, 0.15], [0.15, 0.85]])
        noise = signal.sosfilt(signal.butter(2, (1100, 12500), 'bandpass', fs=clock.rate, output='sos'), noise, axis=0)
        noise *= (0.9 * np.exp(-t / 0.007) + 0.55 * np.exp(-((t / (wires_ms / 1000)) ** 2)))[:, None]
        sound = tone[:, None] + wires * np.tanh(1.5 * noise)
        sound[:12] *= np.linspace(0, 1, 12)[:, None]
        return sound * np.linspace(1, 0, len(t))[:, None] ** 0.4 * note.velocity**1.1

    return play
