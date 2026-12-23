"""Instruments written as code: each turns one note into sound, `(note, clock, rng) -> samples` from its onset on.

`mono` sounds are placed by the part's pan; an instrument that returns two columns brings its own width.
"""

import numpy as np
from scipy import signal


def hertz(pitch):
    return 440 * 2 ** ((pitch - 69) / 12)


def _time(seconds, clock):
    return np.arange(int(seconds * clock.rate)) / clock.rate


def _onset(sound, clock, ms):
    n = max(2, int(ms * clock.rate / 1000))
    sound[:n] *= 0.5 - 0.5 * np.cos(np.pi * np.arange(n) / n)
    return sound


def _release(sound, clock, held, seconds):
    """Lets go after `held` seconds and dies away in `seconds`."""
    t = np.arange(len(sound)) / clock.rate
    sound = sound * np.exp(-6.91 * np.maximum(0, t - held) / seconds)
    fade = min(len(sound), int(0.01 * clock.rate))
    sound[-fade:] *= np.linspace(1, 0, fade)
    return sound


def _noise(clock, rng, seconds, low, high):
    n = int(seconds * clock.rate)
    raw = rng.standard_normal(n + 2048)
    return signal.sosfilt(signal.butter(2, (low, high), 'bandpass', fs=clock.rate, output='sos'), raw)[2048:]


def _harmonics(theta, levels):
    """The sum of level(n) * sin(n * theta): powers of one turning point, far cheaper than a sine for each."""
    turn = np.exp(1j * theta)
    point, sound = turn.copy(), np.zeros(len(theta))
    for level in levels:
        sound += level * point.imag
        point *= turn
    return sound


def _wander(clock, rng, n, seconds):
    """A smooth curve round zero with random targets: movement that never cycles."""
    points = max(4, int(n / clock.rate / seconds) + 4)
    knots = rng.uniform(-1, 1, points)
    return np.interp(np.linspace(0, points - 1, n), np.arange(points), signal.savgol_filter(knots, 3, 1))


def struck(ratios, weights, ring, mallet=0.05, mallet_hz=(500, 2500), click_ms=1.5):
    """A bar struck with a mallet. `ring` is the time to 60 dB at A3; higher notes and higher partials ring shorter."""

    def play(note, clock, rng):
        f = hertz(note.pitch) * 2 ** (rng.uniform(-2, 2) / 1200)
        seconds = ring * (220 / f) ** 0.55
        t = _time(min(seconds * 1.1, 3.5), clock)
        sound = np.zeros(len(t))
        for i, (ratio, weight) in enumerate(zip(ratios, weights)):
            if f * ratio < clock.rate * 0.42:
                level = weight * note.velocity ** (0.8 * i)
                sound += level * np.sin(2 * np.pi * f * ratio * t) * np.exp(-6.91 * t * ratio**0.75 / seconds)
        knock = _noise(clock, rng, 0.03, *mallet_hz)
        knock *= np.exp(-np.arange(len(knock)) / clock.rate / 0.005)
        sound[: len(knock)] += mallet * note.velocity * knock * 4
        return _release(_onset(sound * note.velocity**1.3, clock, click_ms), clock, seconds, 0.2)

    return play


def plucked(ring, bright, point=0.18, stiff=0.00012, damp=0.35, click=0.02):
    """A string plucked at `point` of its length. `bright` is where its spectrum starts to fall, at full velocity."""

    def play(note, clock, rng):
        f = hertz(note.pitch) * 2 ** (rng.uniform(-1.5, 1.5) / 1200)
        seconds = ring * (220 / f) ** 0.4
        held = note.length * 60 / clock.bpm
        t = _time(min(seconds, held + damp * 2.5), clock)
        sound = np.zeros(len(t))
        top = bright * (0.35 + 0.65 * note.velocity)
        for n in range(1, 40):
            partial = n * f * np.sqrt(1 + stiff * n * n)
            if partial > min(9000, clock.rate * 0.42):
                break
            level = abs(np.sin(np.pi * n * point)) / n**1.1 / np.sqrt(1 + (partial / top) ** 4)
            fall = 6.91 * (1 + 0.012 * n * n + partial / 3500) / seconds
            lives = t[: int(9.2 / fall * clock.rate)]
            beat = 2 ** (0.5 / 1200)
            wave = np.sin(2 * np.pi * partial * lives) + 0.4 * np.sin(2 * np.pi * partial * beat * lives)
            sound[: len(lives)] += level * np.exp(-fall * lives) * wave
        finger = _noise(clock, rng, 0.02, 300, 2200)
        sound[: len(finger)] += click * finger * np.exp(-np.arange(len(finger)) / clock.rate / 0.004) * 4
        return _release(_onset(sound * note.velocity**1.2, clock, 2.5), clock, held, damp)

    return play


def pad(bright, attack=0.7, release=1.3, cents=5.0, tilt=1.35, drift=0.35):
    """A held voice of four slightly apart players, two a side, whose brightness wanders."""

    def play(note, clock, rng):
        f = hertz(note.pitch)
        held = note.length * 60 / clock.bpm
        t = _time(held + release, clock)
        sound = np.zeros((len(t), 2))
        breath = _wander(clock, rng, len(t), 2.7)
        for player in range(4):
            own = f * 2 ** ((player - 1.5) / 1.5 * cents / 1200)
            sway = np.cumsum(_wander(clock, rng, len(t), 0.9)) / clock.rate * own * 0.0012
            levels = [
                n**-tilt / np.sqrt(1 + (n * f / bright) ** 4) * (1 + drift * breath * min(1, n / 5))
                for n in range(1, min(24, int(bright * 4 / f) + 1))
            ]
            sound[:, player % 2] += _harmonics(2 * np.pi * (own * t + sway + rng.uniform()), levels)
        rise = np.sin(np.minimum(1, t / attack) * np.pi / 2) ** 2
        fall = np.cos(np.clip((t - held) / release, 0, 1) * np.pi / 2) ** 2
        return sound * (rise * fall)[:, None] * note.velocity * 0.5

    return play


def still(bright, tilt=1.35, drift=0.4, sway=0.8):
    """One tone that neither starts nor ends: for a note as long as its loop, whose end is its start. Only one player, so
    nothing beats; its colour wanders, a little apart on the two sides, while its level stands."""

    def play(note, clock, rng):
        n = clock.at(note.length)
        turn = 2 * np.pi * np.arange(n) / n

        def wander():
            return sum(rng.uniform(-1, 1) * np.sin(k * turn + rng.uniform(0, 2 * np.pi)) for k in range(1, 6)) / 2

        cycles = round(hertz(note.pitch) * n / clock.rate)
        theta = cycles * turn + sway * wander()
        partials = [k for k in range(1, 24) if k * hertz(note.pitch) < bright * 4]
        middle, sound = [wander() for _ in partials], np.zeros((n, 2))
        for side in (0, 1):
            levels = [
                k**-tilt / np.sqrt(1 + (k * hertz(note.pitch) / bright) ** 4) * (1 + drift * (m + 0.5 * wander()) * (k > 1))
                for k, m in zip(partials, middle)
            ]
            whole = np.sqrt(sum(level**2 for level in levels))
            sound[:, side] = sum(level * np.sin(k * theta) for k, level in zip(partials, levels)) / whole
        return sound * note.velocity * 0.5

    return play


def glass(attack=0.22, release=0.9, air=0.02):
    """A rubbed glass: nearly a pure tone, a slow trembling that comes late, a little air."""

    def play(note, clock, rng):
        f = hertz(note.pitch)
        held = note.length * 60 / clock.bpm
        t = _time(held + release, clock)
        rate = 4.7 + rng.uniform(-0.3, 0.3)
        depth = 0.0035 * np.clip((t - 0.35) / 0.8, 0, 1)
        sound = np.zeros((len(t), 2))
        for side, apart in ((0, -2.5), (1, 2.5)):
            own = f * 2 ** (apart / 1200)
            phase = 2 * np.pi * own * (t - depth / (2 * np.pi * rate) * np.cos(2 * np.pi * rate * t))
            for n, level in ((1, 1.0), (2, 0.3 * note.velocity), (3, 0.14 * note.velocity), (4, 0.05)):
                sound[:, side] += level * np.sin(n * phase)
            sound[:, side] += air * 6 * _noise(clock, rng, len(t) / clock.rate + 0.01, f * 0.9, f * 1.1)[: len(t)]
        rise = np.sin(np.minimum(1, t / attack) * np.pi / 2) ** 2
        fall = np.exp(-6.91 * np.maximum(0, t - held) / release)
        end = np.clip((held + release - t) / 0.05, 0, 1)
        return sound * (rise * fall * end)[:, None] * note.velocity

    return play


def seeds(low=3800, high=7800, ms=55):
    """A shaken handful of seeds: two grains, the second the louder."""

    def play(note, clock, rng):
        n = int(ms * 2.2 * clock.rate / 1000)
        t = np.arange(n) / clock.rate
        noise = _noise(clock, rng, n / clock.rate + 0.01, low * rng.uniform(0.92, 1.08), high)[:n]
        grain = lambda at, fall: np.where(t >= at, np.exp(-(t - at) / fall), 0) * np.clip((t - at) / 0.003, 0, 1)
        shape = 0.45 * grain(0, ms / 5000) + grain(ms * 0.35 / 1000, ms / 3500)
        return _release(noise * shape * note.velocity**1.4, clock, n / clock.rate, 1)

    return play


def skin(ring=0.45, glide=0.22, slap=0.5, slap_hz=(250, 1600), modes=(1, 1.59, 2.14, 2.65)):
    """A frame drum. The slap is its part that small speakers play."""

    def play(note, clock, rng):
        f = hertz(note.pitch) * 2 ** (rng.uniform(-12, 12) / 1200)
        t = _time(ring * 1.6, clock)
        bend = np.cumsum(1 + glide * note.velocity * np.exp(-t / 0.025)) / clock.rate
        sound = np.zeros(len(t))
        for i, mode in enumerate(modes):
            sound += 0.55**i * np.sin(2 * np.pi * f * mode * bend) * np.exp(-6.91 * t * mode / ring)
        hit = _noise(clock, rng, 0.09, *slap_hz)
        hit *= np.exp(-np.arange(len(hit)) / clock.rate / 0.014)
        hit = hit[: len(sound)]
        sound[: len(hit)] += slap * 2.2 * note.velocity**0.6 * hit
        return _release(_onset(sound * note.velocity**1.3, clock, 1.2), clock, ring * 1.3, 0.2)

    return play


def pulse(shut=260, wide=1700, close_ms=110, release=0.09, cents=7.0):
    """A synthesizer's sawtooth whose filter snaps open and shuts; velocity decides how far it opens."""

    def play(note, clock, rng):
        f = hertz(note.pitch)
        held = note.length * 60 / clock.bpm
        t = _time(held + release * 2, clock)
        cutoff = shut + (wide * note.velocity**1.5) * np.exp(-t / (close_ms / 1000))
        sound = np.zeros((len(t), 2))
        for side, apart in ((0, -cents), (1, cents)):
            own = f * 2 ** (apart / 1200)
            levels = [
                1 / (n * (1 + (n * f / cutoff) ** 4) ** 0.5) for n in range(1, min(40, int((shut + wide) * 3 / f) + 1))
            ]
            sound[:, side] = _harmonics(2 * np.pi * own * t, levels)
        return np.stack(
            [_release(_onset(sound[:, i] * note.velocity, clock, 4), clock, held, release) for i in (0, 1)], axis=1
        )

    return play


def boom(ring=0.7, drop=0.6, knock=0.35):
    """A dry low hit for the start of a phrase: a falling sine for the floor, a knock for a small speaker."""

    def play(note, clock, rng):
        f = hertz(note.pitch)
        t = _time(ring * 1.5, clock)
        phase = np.cumsum(1 + drop * np.exp(-t / 0.03)) / clock.rate * f
        sound = np.sin(2 * np.pi * phase) * np.exp(-6.91 * t / ring)
        sound += 0.3 * np.sin(4 * np.pi * phase + 0.4) * np.exp(-6.91 * t / (ring * 0.45))
        hit = _noise(clock, rng, 0.12, 180, 900) * np.exp(-_time(0.12, clock) / 0.022)
        sound[: len(hit)] += knock * 3 * hit
        return _release(_onset(np.tanh(1.4 * sound) * note.velocity**1.2, clock, 2), clock, ring * 1.2, 0.2)

    return play
