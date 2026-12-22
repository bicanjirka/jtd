"""Sound on a circle: a buffer as long as the loop, whose end runs on into its start.

What rings past the end lands at the start, and filters and the space work on the whole circle at once, so a loop has
no seam to repair. Everything here is linear: the stems of a set add up to its mix.
"""

import numpy as np
from scipy import signal


def lay(buffer, start, sound):
    length = len(buffer)
    start %= length
    while len(sound):
        fits = min(len(sound), length - start)
        buffer[start : start + fits] += sound[:fits]
        sound, start = sound[fits:], 0


def pan(position):
    """Equal power, -1 left to 1 right, 1.0 a side in the middle."""
    angle = (position + 1) * np.pi / 4
    return np.sqrt(2) * np.cos(angle), np.sqrt(2) * np.sin(angle)


def _shaped(buffer, response):
    spectrum = np.fft.rfft(buffer, axis=0)
    return np.fft.irfft(spectrum * response, n=len(buffer), axis=0)


def equalize(buffer, rate, highpass=None, lowpass=None, shelves=()):
    """`shelves` are (frequency, dB): from there up, by so much."""
    freq = np.fft.rfftfreq(len(buffer), 1 / rate)
    response = np.ones(len(freq), dtype=complex)
    for cutoff, kind in ((highpass, 'highpass'), (lowpass, 'lowpass')):
        if cutoff:
            sos = signal.butter(2, cutoff, kind, fs=rate, output='sos')
            response *= signal.sosfreqz(sos, freq, fs=rate)[1]
    for frequency, gain in shelves:
        a = 10 ** (gain / 20)
        ratio = 1j * freq / frequency
        response *= (1 + a * ratio) / (1 + ratio)
    return _shaped(buffer, response[:, None])


def space(rate, seconds, dark_hz, seed, delay_ms=18.0):
    """An impulse response written as noise that dies away, its highs first: distance without a room's echoes."""
    rng = np.random.default_rng(seed)
    n = int(seconds * 1.3 * rate)
    t = np.arange(n) / rate
    noise = rng.standard_normal((n, 2))
    tail = np.zeros((n, 2))
    edges = [90, 250, 700, 1800, 4500, 11000]
    for low, high in zip(edges, edges[1:]):
        band = signal.sosfilt(signal.butter(2, (low, high), 'bandpass', fs=rate, output='sos'), noise, axis=0)
        decay = seconds / (1 + (np.sqrt(low * high) / dark_hz) ** 1.2)
        tail += band * np.exp(-6.91 * t / decay)[:, None]
    tail *= np.minimum(1, t / 0.03)[:, None] ** 0.5
    tail /= np.sqrt((tail**2).sum(axis=0).mean())
    return np.concatenate([np.zeros((int(delay_ms * rate / 1000), 2)), tail])


def reverberate(buffer, impulse):
    """The wet sound alone, fed more by the middle than by the sides."""
    padded = np.zeros_like(buffer)
    padded[: len(impulse)] = impulse
    send = buffer.mean(axis=1, keepdims=True) * 0.6 + buffer * 0.4
    return np.fft.irfft(np.fft.rfft(send, axis=0) * np.fft.rfft(padded, axis=0), n=len(buffer), axis=0)


def centre_lows(buffer, rate, below_hz=140):
    side = (buffer[:, 0] - buffer[:, 1]) / 2
    middle = (buffer[:, 0] + buffer[:, 1]) / 2
    side = equalize(side[:, None], rate, highpass=below_hz)[:, 0]
    return np.stack([middle + side, middle - side], axis=1)
