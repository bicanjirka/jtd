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


def hum(wings=9, bright=1100, apart=26, attack=1.6, release=2.2, unrest=0.55):
    """A pitch hummed by many wings at once: each a little off it and never still, now nearer and now farther. `apart` is how far they stray, in cents."""

    def play(note, clock, rng):
        f = hertz(note.pitch)
        held = note.length * 60 / clock.bpm
        t = _time(held + release, clock)
        sound = np.zeros((len(t), 2))
        for _ in range(wings):
            stray = apart * (0.45 * rng.uniform(-1, 1) + 0.55 * _wander(clock, rng, len(t), 1.3))
            near = 1 + unrest * _wander(clock, rng, len(t), 1.9)
            theta = 2 * np.pi * (np.cumsum(f * 2 ** (stray / 1200)) / clock.rate + rng.uniform())
            levels = [n**-1.0 / np.sqrt(1 + (n * f / bright) ** 4) * (1 + 0.5 * (n % 2)) for n in range(1, min(16, int(bright * 3.5 / f) + 1) + 1)]
            side = np.pi / 4 * (1 + rng.uniform(-0.8, 0.8))
            sound += (_harmonics(theta, levels) * near)[:, None] * (np.cos(side), np.sin(side))
        rise = np.sin(np.minimum(1, t / attack) * np.pi / 2) ** 2
        fall = np.cos(np.clip((t - held) / release, 0, 1) * np.pi / 2) ** 2
        return sound * (rise * fall)[:, None] * note.velocity / np.sqrt(wings)

    return play


def wheel(bright=2600, turns=1.7, rosin=0.05, attack=0.12, release=0.18, body=((420, 0.9), (1050, 0.7), (2300, 0.5))):
    """A string rubbed by a wheel that is cranked by hand: a drone that never takes a breath, uneven by a little with every turn."""

    def play(note, clock, rng):
        f = hertz(note.pitch)
        held = note.length * 60 / clock.bpm
        t = _time(held + release, clock)
        cranked = np.cumsum(turns * (1 + 0.12 * _wander(clock, rng, len(t), 1.5))) / clock.rate
        uneven = np.sin(2 * np.pi * cranked)
        theta = 2 * np.pi * (f * t + 0.012 * uneven * f / 220)
        levels = []
        for n in range(1, min(34, int(7000 / f)) + 1):
            stands = 0.35 + sum(gain * np.exp(-((np.log2(n * f / centre) / 0.45) ** 2)) for centre, gain in body)
            levels.append(stands / n**0.85 / np.sqrt(1 + (n * f / bright) ** 4) * (1 + 0.1 * uneven * min(1, n / 6)))
        sound = _harmonics(theta, levels)
        sound += rosin * 4 * _noise(clock, rng, len(t) / clock.rate + 0.01, 900, 3800)[: len(t)] * (1 + 0.6 * uneven)
        rise = np.sin(np.minimum(1, t / attack) * np.pi / 2) ** 2
        return _release(sound * rise * note.velocity * 0.6, clock, held, release)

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


def punch(tail=0.07, gone=0.15, click=0.2, drive=1.7):
    """The kick of psytrance: a click that falls through the middle in a few milliseconds, a body that lands on its pitch at once, and a tail that is
    `gone` before the bass has its say. It draws nothing at random, so every one is the same to the sample and leaves the bass the same room."""

    def play(note, clock, rng):
        t = _time(gone + 0.01, clock)
        f = hertz(note.pitch)
        phase = 2 * np.pi * np.cumsum(f + 175 * np.exp(-t / 0.013) + 2600 * np.exp(-t / 0.0016)) / clock.rate
        body = np.sin(phase) * np.exp(-t / tail)
        tick = signal.sosfilt(signal.butter(2, (1500, 8000), 'bandpass', fs=clock.rate, output='sos'), np.random.default_rng(1).standard_normal(len(t)) * np.exp(-t / 0.0016))
        sound = np.tanh(drive * body) / np.tanh(drive) + click * tick
        return _onset(sound * np.cos(np.clip((t - gone * 0.55) / (gone * 0.45), 0, 1) * np.pi / 2) ** 2 * note.velocity**1.2, clock, 0.3)

    return play


def roller(shut=120, wide=1900, snap_ms=30, q=1.5, floor=1.0, body=1.4, drive=2.2, daylight_ms=34):
    """The rolling bass of psytrance, a sawtooth whose filter snaps shut: what lies under 160 Hz stays a clean tone, what lies over it is driven. Every note begins
    at the same point of its wave, so all of them hit alike, and closes over its last `daylight_ms`, so that there is air before the next. `floor` is its tone
    under 50 Hz and `body` the one between 50 and 100 Hz, so that a high note weighs no more than a low one."""

    def play(note, clock, rng):
        f = hertz(note.pitch)
        held = note.length * 60 / clock.bpm
        t = _time(held, clock)
        cutoff = shut + wide * note.velocity * (0.72 * np.exp(-t / (snap_ms / 1000)) + 0.28 * np.exp(-t / (snap_ms / 250)))
        theta, low, high = 2 * np.pi * f * t, np.zeros(len(t)), np.zeros(len(t))
        for k in range(1, min(70, int(6500 / f)) + 1):
            ratio = k * f / cutoff
            partial = np.sin(k * theta) / k / np.sqrt((1 - ratio**2) ** 2 + (ratio / q) ** 2) / np.sqrt(1 + ratio**2)
            if k * f < 160:
                low += partial * (floor if k * f < 50 else body * k if k * f < 100 else 1.5)
            else:
                high += partial
        sound = low + np.tanh(drive * high) / drive * 1.6
        close = np.cos(np.clip((t - held + daylight_ms / 1000) / (daylight_ms / 1000), 0, 1) * np.pi / 2) ** 2
        return _onset(sound * close * note.velocity, clock, 1.6)

    return play


def bite(opens, talk=(0.2, 0.5, 0.3, 0.8), snap_ms=24, vowel=3.0, drive=1.5, spread=0.6):
    """The upper half of a rolling bass, which a small speaker plays: short, with a peak that stands elsewhere on each sixteenth of `talk`, as a mouth that
    moves, a little apart on the two sides. `opens` takes a beat of the piece and says from 0 to 1 how bright it is there. Its wave starts downward, so that its peaks
    fall between those of the `roller` under it."""

    def play(note, clock, rng):
        f, bright = hertz(note.pitch), float(opens(note.start))
        t = _time(min(note.length * 60 / clock.bpm, 0.085), clock)
        cutoff = 260 + (900 + 4200 * bright) * note.velocity * np.exp(-t / (snap_ms / 1000 * (1 + 0.6 * bright)))
        said = 420 * 2 ** (1.9 * talk[int(round(note.start * 4)) % len(talk)] + 0.5 * bright)
        sound = np.zeros((len(t), 2))
        for side, apart in ((0, 0.95), (1, 1.06)):
            for k in range(1, min(90, int(6500 / f)) + 1):
                level = (1 + vowel * np.exp(-((np.log2(k * f / said / apart) / 0.28) ** 2))) / k**0.8 / np.sqrt(1 + (k * f / cutoff) ** 6)
                # Partials that all begin together stand up once a cycle as a spike, which is heard as a crackle.
                sound[:, side] -= level * np.sin(2 * np.pi * k * f * t + spread * np.pi * k * (k - 1) / 24)
            sound[:, side] = np.tanh(drive * sound[:, side]) * np.minimum(1, t / 0.0015)
        close = np.cos(np.clip((t - t[-1] + 0.022) / 0.022, 0, 1) * np.pi / 2) ** 2
        return sound * close[:, None] * note.velocity

    return play


def acid(shut, wide, q=7.0, ms=240, rise_ms=14, release=0.07, drive=1.6):
    """A sawtooth through a filter that rings where it stands, and stands ever lower as the note goes on: a squelch.
    Velocity decides how far up it starts between `shut` and `wide`."""

    def play(note, clock, rng):
        f = hertz(note.pitch)
        held = note.length * 60 / clock.bpm
        t = _time(held + release * 2, clock)
        open_ = (1 - np.exp(-t / (rise_ms / 1000))) * np.exp(-t / (ms / 1000)) * note.velocity
        cutoff = shut * (wide / shut) ** open_
        levels = []
        for n in range(1, min(64, int(min(9000, wide * 2.5) / f)) + 1):
            ratio = n * f / cutoff
            levels.append(1 / n / np.sqrt((1 - ratio**2) ** 2 + (ratio / q) ** 2) / np.sqrt(1 + ratio**2))
        sound = np.tanh(drive * _harmonics(2 * np.pi * f * t, levels) / q**0.5) * note.velocity
        return _release(_onset(sound, clock, 3), clock, held, release)

    return play


def overtones(low=4, high=13, rounds=3, narrow=0.8, strong=1.6, without=()):
    """One deep tone that sings its own overtones, one after the other, as a throat does. For a note as long as its loop, whose
    end is its start: the song goes up and down `rounds` times in it. `without` names partials it leaves out: the fifth is a major third."""

    def play(note, clock, rng):
        n = clock.at(note.length)
        turn = 2 * np.pi * np.arange(n) / n
        theta = round(hertz(note.pitch) * n / clock.rate) * turn
        sound = np.zeros((n, 2))
        for side, apart in ((0, 0.0), (1, 0.5)):
            wave = 0.72 * np.sin(rounds * turn - np.pi / 2 + apart) + 0.28 * np.sin((2 * rounds + 1) * turn + apart * 2)
            sung = low + (high - low) * (0.5 + 0.5 * wave)
            levels = [k**-1.25 * 0.5 + strong * np.exp(-(((k - sung) / narrow) ** 2)) * k**-0.75 if k not in without else 0 for k in range(1, high + 4)]
            sound[:, side] = _harmonics(theta, levels)
        return sound * note.velocity * 0.4

    return play


def bubble(ms=110, up=2.6):
    """A drop in water: a tone that runs up as it dies."""

    def play(note, clock, rng):
        f = hertz(note.pitch) * 2 ** (rng.uniform(-25, 25) / 1200)
        t = _time(ms * 1.6 / 1000, clock)
        share = t / (ms / 1000)
        phase = np.cumsum(f * (1 + up * share**1.6)) / clock.rate
        sound = np.sin(2 * np.pi * phase) + 0.15 * np.sin(4 * np.pi * phase)
        return _release(_onset(sound * np.exp(-3.4 * share) * note.velocity**1.2, clock, 3), clock, ms * 1.4 / 1000, 0.1)

    return play


def honey(ms=190, sinks=4.0, closes=5.0, after=0.35):
    """A thick drop that falls into its own kind: it swells instead of striking, sinks by `sinks` semitones onto its note and closes by `closes`
    as it dies, and a smaller one an octave up, `after` as loud, comes off its thread behind it. There is no noise in it, so nothing clicks."""

    def one(note, clock, rng, ms, by):
        t = _time(ms * 1.7 / 1000, clock)
        share = t / (ms / 1000)
        bend = sinks * np.exp(-share * 9) + closes * np.clip(share - 0.45, 0, None) ** 1.7
        theta = 2 * np.pi * np.cumsum(hertz(note.pitch + by + rng.uniform(-0.05, 0.05)) * 2 ** ((bend - bend.min()) / 12)) / clock.rate
        sound = np.sin(theta) + 0.18 * np.sin(2 * theta) + 0.04 * np.sin(3 * theta)
        return _release(_onset(sound * np.exp(-3.6 * share), clock, 14), clock, ms * 1.4 / 1000, 0.1)

    def play(note, clock, rng):
        first = one(note, clock, rng, ms, 0)
        small = after * one(note, clock, rng, ms * 0.6, 12)
        late = int(ms * rng.uniform(0.55, 0.85) / 1000 * clock.rate)
        sound = np.zeros(max(len(first), late + len(small)))
        sound[: len(first)] += first
        sound[late : late + len(small)] += small
        return sound * note.velocity**1.2

    return play


def resin(ring=1.3, attack_ms=16, slides=0.5, sways=5.0):
    """A warm lump of amber that a finger lets go of: round, with hardly an overtone; it slides up onto its pitch by `slides` semitones
    and sways a little as it rings, as something half liquid does."""

    def play(note, clock, rng):
        f = hertz(note.pitch) * 2 ** (rng.uniform(-3, 3) / 1200)
        seconds = ring * (220 / f) ** 0.4
        t = _time(seconds * 1.1, clock)
        bend = -slides * np.exp(-t / 0.03) + 0.06 * np.sin(2 * np.pi * sways * t + rng.uniform(0, 6)) * np.clip(t / 0.25, 0, 1)
        theta = 2 * np.pi * np.cumsum(f * 2 ** (bend / 12)) / clock.rate
        sound = sum(level * np.sin(n * theta) * np.exp(-6.91 * t * n**1.3 / seconds) for n, level in ((1, 1.0), (2, 0.3 * note.velocity), (3, 0.08 * note.velocity)))
        return _release(_onset(sound * note.velocity**1.2, clock, attack_ms), clock, seconds, 0.2)

    return play


def sweep(low, high, band=420, hollow=0.0):
    """Wind that runs from `low` to `high` over the length of its note and is gone with its end; `hollow` adds a comb that turns in it."""

    def play(note, clock, rng):
        seconds = note.length * 60 / clock.bpm
        t = _time(seconds, clock)
        share = t / seconds
        centre = low * (high / low) ** share
        sound = np.zeros((len(t), 2))
        for side in (0, 1):
            slow = signal.sosfilt(signal.butter(2, band, fs=clock.rate, output='sos'), rng.standard_normal((2, len(t))), axis=1)
            wind = slow[0] * np.cos(2 * np.pi * np.cumsum(centre) / clock.rate) - slow[1] * np.sin(2 * np.pi * np.cumsum(centre) / clock.rate)
            late = (clock.rate * 0.004 * (1 + 0.7 * np.sin(2 * np.pi * (share * 2 + side / 4)))).astype(int)
            sound[:, side] = wind + hollow * wind[np.maximum(0, np.arange(len(t)) - late)]
        shape = np.sin(np.pi / 2 * share) ** 2 * np.clip((1 - share) / 0.06, 0, 1)
        return sound * shape[:, None] * note.velocity * 4

    return play


def hat(ms=38, low=6500, high=12500):
    """A closed hat: a breath of noise at the very top."""

    def play(note, clock, rng):
        t = _time(ms * 3 / 1000, clock)
        sound = _noise(clock, rng, ms * 3 / 1000 + 0.01, low, high)[: len(t)] * np.exp(-t / (ms / 3000))
        return _release(_onset(sound * note.velocity**1.3 * 3, clock, 0.8), clock, ms * 2.5 / 1000, 0.05)

    return play


def zap(top=3800, ms=170, fall_ms=28):
    """A tone that drops out of the sky onto its own pitch: the laser of psytrance."""

    def play(note, clock, rng):
        t = _time(ms * 1.6 / 1000, clock)
        low = hertz(note.pitch)
        phase = np.cumsum(low + (top - low) * np.exp(-t / (fall_ms / 1000))) / clock.rate
        sound = np.sin(2 * np.pi * phase) + 0.3 * np.sin(4 * np.pi * phase)
        return _release(_onset(sound * np.exp(-4 * t / (ms / 1000)) * note.velocity, clock, 1.5), clock, ms * 1.3 / 1000, 0.1)

    return play


def growl(ratio=1.41, index=6.0, ms=170, bend=-4, wobble=0.0, drive=1.6):
    """One sine that shakes another by `ratio` of its pitch: a rough, dark sound that clears and sinks by `bend` semitones as it dies.
    With a `wobble`, in beats, it is held for its note, and its roughness comes and goes."""

    def play(note, clock, rng):
        held = note.length * 60 / clock.bpm if wobble else ms / 1000
        t = _time(held * 1.5 if not wobble else held + 0.4, clock)
        share = t / held
        phase = 2 * np.pi * np.cumsum(hertz(note.pitch) * 2 ** (bend * np.minimum(share, 1.5) / 12)) / clock.rate
        if wobble:
            rough = 0.25 + 0.75 * (0.5 - 0.5 * np.cos(2 * np.pi * t * clock.bpm / 60 / wobble)) ** 1.5
            level = np.minimum(1, t / 0.03)
        else:
            rough, level = np.exp(-3.2 * share), np.exp(-3.6 * share)
        sound = np.tanh(drive * np.sin(phase + index * (0.4 + 0.6 * note.velocity) * rough * np.sin(ratio * phase)))
        return _release(_onset(sound * level * note.velocity, clock, 3), clock, held, 0.12)

    return play


def crack(ring=0.17, body=1.0, dry=0.8, low=900, high=7200, ms=120, flakes=5):
    """A lump of dry resin that is struck and breaks: a short low body that small speakers still play, a burst of dust, and a few flakes that
    come off within a twentieth of a second. It stands where a drum kit has its snare."""

    def play(note, clock, rng):
        f = hertz(note.pitch) * 2 ** (rng.uniform(-15, 15) / 1200)
        t = _time(max(ring * 1.6, ms * 3 / 1000), clock)
        bend = np.cumsum(1 + 0.55 * np.exp(-t / 0.011)) / clock.rate
        sound = body * sum(level * np.sin(2 * np.pi * f * mode * bend) * np.exp(-6.91 * t * mode**0.8 / ring) for mode, level in ((1, 1.0), (1.79, 0.55), (2.6, 0.2)))
        dust = _noise(clock, rng, len(t) / clock.rate + 0.01, low, high)[: len(t)]
        shape = np.exp(-t / (ms / 3000))
        for _ in range(flakes):
            at = rng.uniform(0.006, 0.05)
            shape = shape + rng.uniform(0.2, 0.5) * np.where(t >= at, np.exp(-(t - at) / 0.004), 0)
        sound = np.tanh(1.3 * (sound + dry * 2.4 * note.velocity**0.5 * dust * shape))
        return _release(_onset(sound * note.velocity**1.3, clock, 1.0), clock, len(t) / clock.rate * 0.8, 0.2)

    return play


def shaped(voice, gain):
    """`voice` under a gain that follows the beat and not the note: `gain` takes beats of the piece and gives a factor each."""

    def play(note, clock, rng):
        sound = voice(note, clock, rng)
        factor = gain(note.start + np.arange(len(sound)) / clock.beat)
        soft = np.hanning(int(0.008 * clock.rate))
        factor = np.convolve(np.pad(factor, len(soft), 'edge'), soft / soft.sum(), 'same')[len(soft) : -len(soft)]
        return sound * (factor if sound.ndim == 1 else factor[:, None])

    return play


def echoing(voice, beats=0.75, times=5, keep=0.5, wet=0.5):
    """`voice` with echoes that cross from side to side, each darker than the last."""

    def play(note, clock, rng):
        dry = voice(note, clock, rng)
        step = clock.at(beats)
        out = np.zeros((len(dry) + step * times, 2))
        out[: len(dry)] += dry if dry.ndim == 2 else dry[:, None]
        late = dry if dry.ndim == 1 else dry.mean(axis=1)
        for k in range(1, times + 1):
            soft = np.hanning(6 + 5 * k)
            late = np.convolve(late, soft / soft.sum(), 'same')
            side = (0.85, 0.35) if k % 2 else (0.35, 0.85)
            out[k * step : k * step + len(late)] += late[:, None] * side * wet * keep ** (k - 1)
        return out

    return play


class Line:
    """An instrument that plays a whole line at once, since how it plays a note depends on the one before."""

    def line(self, notes, clock):
        """The line on the circle, from its first beat."""
        raise NotImplementedError


class Ducked(Line):
    """A line under a gain that takes beats of the piece."""

    def __init__(self, inner, gain):
        self.inner, self.gain = inner, gain

    def line(self, notes, clock):
        sound = self.inner.line(notes, clock)
        soft = np.hanning(int(0.008 * clock.rate))
        gain = self.gain(np.arange(len(sound)) / clock.beat)
        return sound * np.convolve(np.pad(gain, len(soft), 'wrap'), soft / soft.sum(), 'same')[len(soft) : -len(soft), None]


class Acid(Line):
    """One sawtooth through a ringing filter, played as a small bass machine is: a note that reaches the next slides into it and does not
    start anew, a loud one opens the filter further and lets it ring more, and `knob`, a curve of (bar, 0..1) points, opens it over the piece, and `decibels`, a curve too, brings the line forward.
    Its echoes cross from side to side, each darker."""

    def __init__(self, knob, shut=150, wide=2100, q=8.0, ms=190, drive=1.7, beats=0.75, wet=0.32, keep=0.45, accent=0.7, decibels=((1, 0),)):
        self.knob, self.shut, self.wide, self.q, self.ms = knob, shut, wide, q, ms
        self.drive, self.beats, self.wet, self.keep, self.accent, self.decibels = drive, beats, wet, keep, accent, decibels

    def line(self, notes, clock):
        n = clock.length
        notes = sorted(notes, key=lambda note: note.start)
        pitch, since = np.zeros(n, np.float32), np.full(n, 9, np.float32)
        loud, gate = np.zeros(n, np.float32), np.zeros(n, np.float32)
        slid, last = False, None
        for note, after in zip(notes, [*notes[1:], None]):
            a, slides = clock.at(note.start), after is not None and after.start <= note.end + 1e-6
            # Its pitch and its filter go on until the next note: they are still heard as it closes.
            b, closes = clock.at(after.start) if after else n, clock.at(note.end)
            t = np.arange(b - a, dtype=np.float32) / clock.rate
            pitch[a:b] = note.pitch + ((last - note.pitch) * np.exp(-t / 0.022) if slid else 0)
            since[a:b] = t + (since[a - 1] if slid else 0)
            loud[a:b] = note.velocity
            gate[a : b if slides else closes] = 1
            slid, last = slides, note.pitch
        pitch[: clock.at(notes[0].start)] = notes[0].pitch
        size = int(0.007 * clock.rate)
        soft = np.hanning(size) / np.hanning(size).sum()
        loud = np.convolve(loud, soft, 'same')
        gate = np.roll(np.convolve(gate, soft, 'same'), size // 2)
        f = 440 * 2 ** ((pitch - 69) / 12)
        phase = 2 * np.pi * np.cumsum(f.astype(np.float64) / clock.rate)
        bar = np.arange(n) / clock.beat / 4 + 1
        opened, forward = (np.interp(bar, *zip(*curve)) for curve in (self.knob, self.decibels))
        struck = loud > self.accent
        fall = np.where(struck, self.ms * 0.62, self.ms) / 1000
        push = np.where(struck, 2.7, 1.7) * np.exp(-since / fall) * (1 - np.exp(-since / 0.004))
        cutoff = np.log2(self.shut) + opened * np.log2(self.wide / self.shut) + push
        # A filter that jumps is a click: where an accent slides into a soft note, both what it opens to and how it rings must glide.
        short = np.hanning(int(0.006 * clock.rate))
        cutoff, ring = (signal.fftconvolve(np.pad(x, len(short), 'wrap'), short / short.sum(), 'same')[len(short) : -len(short)]
                        for x in (cutoff, self.q * np.where(struck, 1.35, 1)))
        cutoff = np.minimum(2**cutoff, 7500)
        sound, size = np.zeros(n), 1 << 16
        for a in range(0, n, size):
            part = slice(a, a + size)
            if not gate[part].any():
                continue
            turn = np.exp(1j * phase[part]).astype(np.complex64)
            point, own, cut, q = turn.copy(), f[part], cutoff[part].astype(np.float32), ring[part].astype(np.float32)
            out = np.zeros(len(turn), np.float32)
            for k in range(1, int(min(11000, cut.max() * 3.5) / own.min()) + 1):
                ratio = k * own / cut
                level = 1 / k / np.sqrt((1 - ratio**2) ** 2 + (ratio / q) ** 2) / np.sqrt(1 + ratio**2)
                out += level * np.clip((11000 - k * own) / 1500, 0, 1) * point.imag
                point *= turn
            sound[part] = out
        sound = np.tanh(self.drive * sound / self.q**0.5) * gate * (0.45 + 0.55 * loud) * 10 ** (forward / 20)
        both = np.stack([sound, sound], axis=1)
        late = sound
        for k in range(1, 6):
            late = np.roll(late, clock.at(self.beats))
            late = signal.sosfiltfilt(signal.butter(1, 5200 / k, fs=clock.rate, output='sos'), late)
            both += late[:, None] * ((0.9, 0.3) if k % 2 else (0.3, 0.9)) * self.wet * self.keep ** (k - 1)
        return both


class Reese(Line):
    """The bass of drum and bass: sawtooths a little apart that beat against each other, slowly down low and as a buzz higher up, as many wings do.
    `cents` places each of them. `knob`, a curve of (bar, 0..1) points, opens the filter from `shut` to `wide` over the piece. `talks` gives a height
    of 0..1 for beats of the piece: there two peaks stand in the spectrum, as in a mouth that moves, `vowel` strong. `gain` takes beats as well.
    A note that reaches the next slides into it."""

    def __init__(self, knob, cents=(-11, 0, 12), shut=130, wide=1800, drive=1.2, talks=None, vowel=2.5, gain=None, glide=0.03, body=0.0):
        self.knob, self.cents, self.shut, self.wide, self.drive = knob, cents, shut, wide, drive
        self.talks, self.vowel, self.gain, self.glide, self.body = talks, vowel, gain, glide, body

    def line(self, notes, clock):
        n, rate = clock.length, clock.rate
        notes = sorted(notes, key=lambda note: note.start)
        height, level = np.zeros(n), np.zeros(n)
        slid, last = False, None
        for note, after in zip(notes, [*notes[1:], None]):
            a, z = clock.at(note.start), clock.at(after.start) if after else n
            slides = after is not None and after.start <= note.end + 1e-6
            t = np.arange(z - a) / rate
            height[a:z] = note.pitch + ((last - note.pitch) * np.exp(-t / self.glide) if slid else 0)
            level[a : z if slides else min(z, clock.at(note.end))] = note.velocity
            slid, last = slides, note.pitch
        height[: clock.at(notes[0].start)] = notes[0].pitch
        soft = np.hanning(int(0.009 * rate))
        level = np.maximum(0, signal.fftconvolve(level, soft / soft.sum(), 'same'))
        beats = np.arange(n) / clock.beat
        f = 440 * 2 ** ((height - 69) / 12)
        cutoff = self.shut * (self.wide / self.shut) ** np.interp(beats / 4 + 1, *zip(*self.knob))
        glides = np.hanning(int(0.03 * rate))
        peak = None if self.talks is None else 260 * 2 ** (2.4 * signal.fftconvolve(self.talks(beats), glides / glides.sum(), 'same'))
        phases = [2 * np.pi * np.cumsum(f * 2 ** (apart / 1200) / rate) + k * 2.1 for k, apart in enumerate(self.cents)]
        sides = np.linspace(-0.75, 0.75, len(phases)) if len(phases) > 1 else [0.0]
        sides = [np.array((np.cos((s + 1) * np.pi / 4), np.sin((s + 1) * np.pi / 4)), np.float32) for s in sides]
        sound, size = np.zeros((n, 2)), 1 << 16
        for a in range(0, n, size):
            part = slice(a, a + size)
            if level[part].max() < 1e-4:
                continue
            own, cut = f[part].astype(np.float32), cutoff[part].astype(np.float32)
            turns = [np.exp(1j * phase[part]).astype(np.complex64) for phase in phases]
            points = [turn.copy() for turn in turns]
            out = np.zeros((len(own), 2), np.float32)
            for k in range(1, int(min(9000, cut.max() * 3.5) / own.min()) + 1):
                tone = k * own
                loud = 1 / k / np.sqrt(1 + (tone / cut) ** 4)
                if k == 1:
                    loud = loud * (1 + self.body)
                if peak is not None:
                    for centre, strong in ((peak[part], 1.0), (peak[part] * 3.1, 0.75)):
                        ratio = tone / centre.astype(np.float32)
                        loud = loud * (1 + self.vowel * strong / (1 + (3.2 * (ratio - 1 / ratio)) ** 2))
                loud = loud * np.clip((9000 - tone) / 1500, 0, 1)
                for point, turn, side in zip(points, turns, sides):
                    out += (loud * point.imag)[:, None] * side
                    point *= turn
            sound[part] = out
        sound = np.tanh(self.drive * sound / len(phases) ** 0.5) * level[:, None]
        if self.gain is None:
            return sound
        # A gain that drops within one sample is a click at every drum.
        slow = np.hanning(int(0.01 * rate))
        return sound * signal.fftconvolve(np.pad(self.gain(beats), len(slow), 'edge'), slow / slow.sum(), 'same')[len(slow) : -len(slow), None]
