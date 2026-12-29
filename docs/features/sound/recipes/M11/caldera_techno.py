"""The Caldera's fight anew, as dark, hypnotic, industrial techno: no tune, no change of chord, no cello, and an acid line only as a shadow near the end.

    JTD_AUDITION=... python -m recipes.M11.caldera_techno [draft | <round>] [--again]

What the genre asks for, from the guides named in `docs/features/sound/bosses.md`, and what is done for it here:

- One note, moved by filter, loudness and length and never by melody. The figure stays on G; its half step up comes once in four bars.
- Loops of unequal length over a straight kick: 16 steps for the figure, 12 for the tom, 14 for the metal, 7 for the far tone, 20 for the clicks. They meet anew in every bar.
- The bass is made of the kick: its tail through a dark room, low-passed, driven, out of the way at each kick and back in sixteenths between them. Kick and bass share one root, 49 Hz.
- Slow sweeps over whole phases, loudness that climbs over eight bars, and few layers, each with its own place.

The whole track always sounds: a player who hardly ever freezes her hears it for most of the fight with her crust shut, so `base` has to carry it alone. Her crust moves one layer only,
the figure: `shut` has it as from inside the mountain, foggy and under water, `open` as it is. The filters have no phase, so that the two lie on each other sample by sample, and one takes the
other's place unheard.

  undertow      The bass is the kick's own rumble. Fewer things, farther apart.
  machine hall  A driven bass runs between the kicks. More iron, harder drums.
"""

from dataclasses import replace

import numpy as np

from recipes.music import circle
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.instruments import Line, hertz
from recipes.music.notation import Note, pitch
from recipes.music.review import report
from recipes.music.score import Once, Part, Score, asked, publish

LOUDNESS = -17.0
COMES, WALKS, STRAINS, BURSTS, RAGES, PEAKS = (1, 4), (5, 20), 21, 22, (23, 42), (31, 42)
FALLS, ENDS, BARS = 43, 47, 51
ROOT = 'G1'
WALKING, RAGING, PEAKING = 0.82, 0.92, 1.12
"""How hard all is struck before she erupts, after it, and in the last bars before she falls."""
SWING = 0.02
"""Of a beat, by which every second sixteenth of the hats comes late: 54 per cent."""


def beat(bar):
    return (bar - 1) * 4


def loop(span, length, steps, note, late=None):
    """A loop of `length` sixteenths that goes on round from the first bar of `span` to its last, whatever the bar lines say. `steps` gives each struck step its loudness, or its
    loudness, its note and its length in sixteenths. The whole climbs over eight bars and then falls back."""
    notes = []
    for k in range((span[1] + 1 - span[0]) * 16):
        if k % length in steps:
            told = steps[k % length]
            loud, name, long = told if isinstance(told, tuple) else (told, note, 0.5)
            climb = 0.86 + 0.14 * min(1, (k / 16 % 8) / 6) if k / 16 % 8 < 7 else 0.88
            notes.append(Note(beat(span[0]) + k / 4 + (late or {}).get(k % length, 0), long / 4, pitch(name), loud * climb))
    return notes


# --- filters without phase, and a chain for a whole line


def softened(x, rate, below=None, above=None, order=4):
    """`x` with what is over `below` or under `above` taken away, and nothing moved in time."""
    f = np.fft.rfftfreq(len(x), 1 / rate)
    level = np.ones(len(f))
    if below:
        level /= np.sqrt(1 + (f / below) ** (2 * order))
    if above:
        level *= 1 - 1 / np.sqrt(1 + (f / above) ** (2 * order))
    return np.fft.irfft(np.fft.rfft(x, axis=0) * (level if x.ndim == 1 else level[:, None]), n=len(x), axis=0)


def swept(x, clock, curve):
    """A low pass whose cutoff follows `curve`, points of (bar, hertz)."""
    bars, cutoffs = zip(*curve)
    if len(set(cutoffs)) == 1:
        return softened(x, clock.rate, below=cutoffs[0], order=2)
    want = np.interp(np.arange(len(x)) / clock.beat / 4 + 1, bars, np.log2(cutoffs))
    stands = np.linspace(want.min(), want.max(), 7)
    where = (want - stands[0]) / (stands[1] - stands[0])
    return sum(softened(x, clock.rate, below=2**at, order=2) * np.clip(1 - np.abs(where - k), 0, 1) for k, at in enumerate(stands))


def aside(clock, kicks, deep, back):
    """A gain that is down by `deep` at each kick and comes back within `back` beats."""
    since = np.full(clock.length, 99.0)
    for note in kicks:
        a = clock.at(note.start)
        n = min(clock.length - a, clock.beat)
        since[a : a + n] = np.arange(n) / clock.beat
    lead = int(0.004 * clock.rate)
    rise = np.clip(since / back, 0, 1)
    gain = 1 - deep * (0.5 + 0.5 * np.cos(np.pi * rise))
    soft = np.hanning(lead * 2) / np.hanning(lead * 2).sum()
    return np.convolve(np.pad(gain, lead, 'edge'), soft, 'same')[lead:-lead]


class Chain(Line):
    """`hit` for every note, and then the whole line through one box: driven, filtered along `opens`, repeated ever darker, and stepping aside for `kicks`."""

    def __init__(self, hit, drive=0.0, opens=None, echo=None, kicks=(), deep=0.3, back=0.45, seed=1):
        self.hit, self.drive, self.opens, self.echo, self.kicks, self.deep, self.back, self.seed = hit, drive, opens, echo, kicks, deep, back, seed

    def line(self, notes, clock):
        dry = np.zeros((clock.length, 1))
        for i, note in enumerate(notes):
            circle.lay(dry, clock.at(note.start), self.hit(note, clock, np.random.default_rng([self.seed, i]))[:, None])
        x = dry[:, 0]
        if self.drive:
            x = np.tanh(self.drive * x / np.quantile(np.abs(x[x != 0]), 0.995))
        if self.opens:
            x = swept(x, clock, self.opens)
        both = np.stack([x, x], axis=1)
        if self.echo:
            beats, keep, wet = self.echo
            late = x
            for k in range(1, 8):
                late = softened(np.roll(late, clock.at(beats)), clock.rate, below=3200 / k**0.7, above=160, order=1)
                both += late[:, None] * ((1.0, 0.45) if k % 2 else (0.45, 1.0)) * wet * keep ** (k - 1)
        if self.kicks:
            both *= aside(clock, self.kicks, self.deep, self.back)[:, None]
        return both


# --- what is struck


def kick(drive=2.6, ring=0.075, click=0.22, grit=0.2):
    """A drum machine's bass drum: a sine that falls onto its root in two steps, a fast one for the blow and a slow one for the chest, and is driven till it is nearly square."""

    def hit(note, clock, rng):
        t = np.arange(int(max(0.44, ring * 6) * clock.rate)) / clock.rate
        f = hertz(note.pitch) * (1 + 1.0 * np.exp(-t / 0.03) + 4.2 * np.exp(-t / 0.006))
        turn = 2 * np.pi * np.cumsum(f) / clock.rate
        falls = np.exp(-np.maximum(0, t - 0.055) / ring)
        body = np.tanh(drive * np.sin(turn) * falls) / np.tanh(drive)
        rough = softened(np.tanh(9 * np.sin(turn)) * falls**2, clock.rate, below=1400, above=180, order=2)
        beater = made._noise(clock, rng, 0.05, 1300, 4600)
        body = body + grit * rough
        body[: len(beater)] += click * 3 * beater[: len(body)] * np.exp(-np.arange(len(beater)) / clock.rate / 0.0035)
        return made._release(made._onset(body * note.velocity, clock, 0.8), clock, t[-1] - 0.06, 0.12)

    return hit


def in_step(f, since, clock):
    """The phase of a low tone `since` samples after a kick. It starts anew with each beat, where it is silent, at the angle that agrees with the kick's own tail: a beat holds no whole number
    of its cycles, and a tone that ran on would help one kick and cancel the next."""
    return 2 * np.pi * (f * since / clock.rate + 0.705)


class Rumble(Line):
    """What the kick leaves behind it. Its tail goes through a dark room and a low pass, a sine on the root gives the tail its note, and both are driven together, so that a small
    speaker too has something of it. `gallop` is how loud each sixteenth after the kick is. The room is drawn after as many kicks as `room_after` says, or after all:
    a longer piece has the same room as a shorter one by naming how many that one has."""

    def __init__(self, gallop=(0.0, 0.6, 1.0, 0.8), dark=150, drive=5.0, seconds=1.7, tuned=0.8, room_after=None):
        self.gallop, self.dark, self.drive, self.seconds, self.tuned, self.room_after = gallop, dark, drive, seconds, tuned, room_after

    def line(self, notes, clock):
        n, rng, spare = clock.length, np.random.default_rng(43), np.random.default_rng(44)
        dry, held = np.zeros((n, 1)), np.zeros(n)
        blow = kick(click=0, grit=0)
        for i, note in enumerate(notes):
            circle.lay(dry, clock.at(note.start), blow(note, clock, rng if i < (self.room_after or len(notes)) else spare)[:, None])
            held[clock.at(note.start) : clock.at(note.start + 1)] = note.velocity
        t = np.arange(int(self.seconds * 1.2 * clock.rate)) / clock.rate
        room = np.zeros(n)
        room[: len(t)] = rng.standard_normal(len(t)) * np.exp(-6.91 * t / self.seconds)
        tail = np.fft.irfft(np.fft.rfft(dry[:, 0]) * np.fft.rfft(room), n=n)
        tail = softened(tail, clock.rate, below=self.dark, above=34)
        tail /= np.sqrt((tail[held > 0] ** 2).mean())
        root = in_step(hertz(notes[0].pitch), np.arange(n) % clock.beat, clock)
        sixteenth = np.arange(n) / clock.beat * 4
        steps = np.array(self.gallop)[(sixteenth % 4).astype(int)]
        shape = np.sin(np.pi * np.clip((sixteenth % 1) * 1.02, 0, 1)) ** 0.5
        beaten = np.where(held > 0, steps * (0.35 + 0.65 * shape), 1.0)
        soft = np.hanning(int(0.012 * clock.rate))
        beaten = np.convolve(beaten, soft / soft.sum(), 'same')
        gate = np.convolve(held, soft / soft.sum(), 'same')
        x = (0.55 * tail + self.tuned * 1.3 * gate * np.sin(root)) * beaten
        x = softened(np.tanh(self.drive * x) / np.tanh(self.drive), clock.rate, below=900, order=2)
        x *= aside(clock, notes, 1.0, 0.3)
        return np.stack([x, x], axis=1)


def tone(ratio=1.5, index=5.2, ms=125, sub=0.3):
    """The figure's voice: one sine that shakes another and lets go of it, short and dull or long and rough by how hard it is struck."""

    def hit(note, clock, rng):
        t = np.arange(int(0.5 * clock.rate)) / clock.rate
        long = ms / 1000 * (0.6 + 0.8 * note.velocity)
        f = hertz(note.pitch) * (1 + 0.012 * np.exp(-t / 0.02) * (note.velocity > 0.85))
        turn = 2 * np.pi * np.cumsum(f) / clock.rate
        rough = index * note.velocity**1.4 * np.exp(-t / (long * 0.55))
        sound = np.sin(turn + rough * np.sin(ratio * turn)) + sub * np.sin(turn / 2)
        return made._release(made._onset(sound * np.exp(-t / long) * note.velocity, clock, 2.5), clock, 0.3, 0.15)

    return hit


def bass(ms=85):
    """A saw on the root that is gone before the next step, and in step with the rumble under it."""

    def hit(note, clock, rng):
        t = np.arange(int(0.3 * clock.rate)) / clock.rate
        f = hertz(note.pitch)
        cutoff = 110 + 520 * note.velocity**2 * np.exp(-t / 0.045)
        levels = [1 / k / np.sqrt(1 + (k * f / cutoff) ** 4) for k in range(1, 24)]
        sound = made._harmonics(in_step(f, clock.at(note.start % 1) + np.arange(len(t)), clock), levels)
        return made._release(made._onset(sound * note.velocity, clock, 4), clock, ms / 1000, 0.07)

    return hit


def tom():
    def hit(note, clock, rng):
        t = np.arange(int(0.34 * clock.rate)) / clock.rate
        f = hertz(note.pitch) * (1 + 0.35 * np.exp(-t / 0.025))
        turn = 2 * np.pi * np.cumsum(f) / clock.rate
        return made._release(made._onset((np.sin(turn) + 0.4 * np.sin(1.59 * turn)) * np.exp(-t / 0.07) * note.velocity, clock, 2), clock, 0.25, 0.08)

    return hit


def iron(ring=0.11, modes=(1, 1.47, 2.09, 2.56, 3.39, 4.08)):
    """A girder struck with a hammer, low and short: its modes agree on nothing."""

    def hit(note, clock, rng):
        t = np.arange(int(ring * 7 * clock.rate)) / clock.rate
        f = hertz(note.pitch)
        sound = sum(np.sin(2 * np.pi * f * m * t + rng.uniform(0, 6.28)) * np.exp(-t / (ring / m**0.6)) / (1 + 0.3 * k) for k, m in enumerate(modes))
        blow = made._noise(clock, rng, 0.03, 400, 2600)
        sound[: len(blow)] += 1.6 * blow * np.exp(-np.arange(len(blow)) / clock.rate / 0.006)
        return made._release(made._onset(sound * note.velocity**1.2, clock, 1), clock, ring * 5, 0.1)

    return hit


def hiss(ms, low, high, tick=0.0):
    """A hat or a ride: breath, and for a ride (`tick`) a bed of partials that agree on nothing."""

    def hit(note, clock, rng):
        t = np.arange(int(ms * 5 / 1000 * clock.rate)) / clock.rate
        sound = made._noise(clock, rng, len(t) / clock.rate + 0.01, low, high)[: len(t)] * 3
        if tick:
            sound += tick * softened(np.sign(sum(np.sin(2 * np.pi * f * t + p) for p, f in enumerate((811, 1187, 1531, 2083, 2689)))), clock.rate, above=low, below=high, order=2)
        return made._release(made._onset(sound * np.exp(-t / (ms / 1000)) * note.velocity**1.3, clock, 0.7), clock, ms * 4 / 1000, 0.03)

    return hit


def clap():
    def hit(note, clock, rng):
        t = np.arange(int(0.3 * clock.rate)) / clock.rate
        hands = sum(np.where(t >= at, np.exp(-(t - at) / long), 0) for at, long in ((0, 0.004), (0.011, 0.004), (0.021, 0.004), (0.031, 0.055)))
        return made._release(made._onset(made._noise(clock, rng, 0.32, 650, 2600)[: len(t)] * 3 * hands * note.velocity, clock, 0.7), clock, 0.2, 0.08)

    return hit


class Drone(Line):
    """Two saws a hair apart behind a filter that breathes once in eleven bars; `sinks` is a curve of (bar, semitones). For a loop of `round_in` bars both the breath and the saws
    are moved by the little that lets them come round in it."""

    def __init__(self, loud, sinks=((1, 0),), low=260, high=620, kicks=(), round_in=None):
        self.loud, self.sinks, self.low, self.high, self.kicks, self.round_in = loud, sinks, low, high, kicks, round_in

    def tuned(self, f, clock):
        return f if self.round_in is None else np.round(f * (long := self.round_in * 4 * clock.beat / clock.rate)) / long

    def line(self, notes, clock):
        n = clock.length
        bar = np.arange(n) / clock.beat / 4 + 1
        sink = np.interp(bar, *zip(*self.sinks))
        both = np.zeros((n, 2))
        for note in notes:
            f = hertz(note.pitch) * 2 ** (sink / 12)
            for side in (0, 1):
                for cents, share in ((-4, (1.0, 0.6)), (4, (0.6, 1.0))):
                    both[:, side] += share[side] * made._harmonics(2 * np.pi * np.cumsum(self.tuned(f * 2 ** (cents / 1200), clock)) / clock.rate, [1 / k for k in range(1, 14)])
        breath = 0.5 - 0.5 * np.cos(2 * np.pi * bar / (11 if self.round_in is None else self.round_in / round(self.round_in / 11)))
        dull, clear = (softened(both, clock.rate, below=c, order=2) for c in (self.low, self.high))
        gain = 10 ** (np.interp(bar, *zip(*self.loud)) / 20)
        return (dull * (1 - breath)[:, None] + clear * breath[:, None]) * (gain * aside(clock, self.kicks, 0.35, 0.5))[:, None]


class Siren(Line):
    """The mountain as a ship's horn: a low note, shaken ever rougher, that bends upward while she strains, and falls as she breaks."""

    def line(self, notes, clock):
        out = np.zeros((clock.length, 1))
        for note in notes:
            n = clock.at(note.length)
            share = np.arange(n) / n
            up = note.velocity < 0.8
            f = hertz(note.pitch) * 2 ** ((3 * share**2 if up else -5 * share**1.5) / 12)
            turn = 2 * np.pi * np.cumsum(f) / clock.rate
            rough = 1 + 4 * share**2 if up else 5 * (1 - share) ** 1.5
            loud = share**1.2 * np.clip((1 - share) / 0.03, 0, 1) if up else np.minimum(1, share / 0.004) * (1 - share) ** 1.6
            circle.lay(out, clock.at(note.start), (np.tanh(1.8 * np.sin(turn + rough * np.sin(1.003 * turn) + 0.5 * np.sin(0.5 * turn))) * loud)[:, None])
        return np.repeat(out, 2, axis=1)


# --- the piece

FOUR = {0: 1.0, 4: 0.96, 8: 1.0, 12: 0.96}
KICKS = loop((1, 4), 16, {0: 0.8, 4: 0.76, 8: 0.8, 12: 0.76}, ROOT) + loop(WALKS, 16, FOUR, ROOT) + loop(RAGES, 16, FOUR, ROOT)
KICKS = [Note(n.start, n.length, n.pitch, 1.0 if n.start >= beat(PEAKS[0]) else 0.9 if n.start >= beat(23) else 0.72 if n.start >= beat(5) else 0.6) for n in KICKS]
LATE = {3: 0.014, 10: -0.011}
FIGURE = {0: (0.8, 'G3', 0.5), 3: (0.6, 'G3', 0.5), 6: (0.98, 'G2', 0.5), 10: (0.48, 'G3', 0.25), 13: (0.74, 'G3', 0.5)}
FIGURE_OF_FOUR = {k + 16 * bar: (told if (k, bar) != (13, 3) else (0.8, 'Ab3', 0.5)) for bar in range(4) for k, told in FIGURE.items()}
DRIVEN = {0: (0.74, 'G2', 0.5), 2: (0.5, 'G2', 0.25), 3: (0.9, 'G3', 0.5), 6: (0.96, 'G2', 0.5), 9: (0.6, 'G2', 0.25), 11: (0.82, 'G3', 0.5), 14: (0.7, 'G2', 0.5)}
DRIVEN_OF_FOUR = {k + 16 * bar: (told if (k, bar) != (11, 3) else (0.85, 'Ab3', 0.5)) for bar in range(4) for k, told in DRIVEN.items()}
LOOSE = dict(enumerate((0.34, 0.5, 0.0, 0.42, 0.34, 0.56, 0.0, 0.42)))
THREES = dict(enumerate((0.7, 0.3, 0.4) * 4))
"""The running hats of the one and of the other, whose accents go against the kick."""
SWUNG = {k: SWING for k in range(1, 32, 2)}


UNDER_WATER = ((1, 300), (5, 330), (20, 400), (23, 430), (42, 520), (47, 500))
"""How far the figure's filter is open while her crust is shut."""


def drowned(curve, rounds=0.75, deep=0.22, last=BARS):
    """`curve` with the slow sway of deep water: up and down by `deep` octaves, once in `rounds` bars."""
    bars = np.arange(1, last + 1, 1 / 32)
    level = np.interp(bars, *zip(*[(b, np.log2(hz)) for b, hz in curve]))
    return tuple(zip(bars, 2 ** (level + deep * np.sin(2 * np.pi * bars / rounds))))


def both(spans, *told, **more):
    return [replace(n, velocity=n.velocity * (PEAKING if n.start >= beat(PEAKS[0]) else RAGING if n.start >= beat(RAGES[0]) else WALKING)) for span in spans for n in loop(span, *told, **more)]


def techno(figure, ratio, bass_level, rumble, iron_level, iron_steps, clap_level, claps, running, tom_level, far, kick_level, drive):
    all_ = (WALKS, RAGES)
    beaten = KICKS + [Note(beat(FALLS), 1, pitch(ROOT), 1.0)]
    riff = loop((3, 4), 64, figure, 'G3', LATE) + both(all_, 64, figure, 'G3', late=LATE)
    offbeats = {2: 0.8, 6: 0.88, 10: 0.8, 14: 0.92}
    side = {'kicks': KICKS}
    voice = {'drive': 1.5, 'echo': (0.75, 0.55, 0.3), **side}
    parts = [
        Part('kick', 'base', Chain(kick(drive), opens=((1, 260), (4.9, 700), (5, 2200), (20.9, 3000), (22.9, 3000), (23, 5200), (43, 5200), (51, 900))), beaten, kick_level, space=None, pitched=False),
        Part('rumble', 'base', Rumble(**rumble), beaten, bass_level, space=None, pitched=False),
        Part('drone', 'base', Drone(((1, -4), (5, -8), (20, -5), (21.9, 2), (22, -2), (24, -8), (42, -4), (43, 0), (46.5, -14), (47.8, -60), (51, -90)), ((1, 0), (43, 0), (47, -7), (51, -7)), kicks=KICKS), [Note(0, BARS * 4, pitch('G2'), 0.6)], -31, space=-8),
        Part('tom', 'base', Chain(tom(), drive=1.2, opens=((1, 700), (20, 1100), (23, 1500), (42, 1500)), **side), both(all_, 12, {0: 0.5, 3: 0.72, 6: 0.6, 9: 0.8}, 'G2'), tom_level, pan=-0.2, space=-14, pitched=False),
        Part('figure under water', 'shut', Chain(tone(ratio), opens=drowned(UNDER_WATER), **voice), riff, -20.5, pan=0.05, space=-3, figure=True),
        Part('figure', 'open', Chain(tone(ratio), opens=((1, 400), (5, 1900), (20, 3400), (23, 3000), (36, 4600), (42, 5200), (47, 900)), **voice), riff, -16.5, pan=0.05, space=-11, figure=True, doubles=('figure under water',)),
        Part('iron', 'base', Chain(iron(), drive=1.9, opens=((1, 900), (9, 1200), (20, 2400), (23, 2600), (42, 3400), (51, 3400)), **side), both(all_, 14, iron_steps, 'G3'), iron_level + 1.5, pan=0.3, space=-6, pitched=False),
        Part('claps', 'base', Chain(clap(), drive=1.3, opens=((1, 1400), (13, 1700), (20, 3200), (23, 6000), (51, 6000))), both(((13, 20), RAGES), 16, claps, 'G3'), clap_level + 2.5, space=-6, pitched=False),
        Part('open hats', 'base', Chain(hiss(62, 3300, 9200), drive=1.4, opens=((1, 3000), (9, 3600), (16, 8000), (23, 9500), (51, 9500))), both(((9, 20), RAGES), 16, offbeats, 'G3'), -29, pan=0.08, space=-20, pitched=False),
        Part('running hats', 'base', Chain(hiss(17, 4000, 9000), **side), both(all_, len(running), running, 'G3', late=SWUNG), -34, pan=-0.25, space=-20, pitched=False),
        Part('ride', 'base', Chain(hiss(150, 2600, 7600, tick=0.5), drive=1.3, **side), loop(PEAKS, 4, {0: 0.66, 2: 0.94}, 'G3'), -29.5, pan=0.2, space=-16, pitched=False),
        Part('far tone', 'base', Chain(tone(2.01, 1.2, 70, 0), opens=((1, 700), (20, 1400), (23, 1500), (42, 2400), (51, 1200)), echo=(1.25, 0.6, 0.5), **side), both(((17, 20), (27, 42)), 7, far, 'D4'), -34, pan=-0.4, space=-3, figure=True),
        Part('clicks', 'base', Chain(iron(0.018, (1, 1.83, 2.9)), opens=((1, 1800), (20, 4200), (51, 4200)), **side), both(all_, 20, {1: 0.5, 5: 0.8, 7: 0.45, 11: 0.7, 14: 0.55, 18: 0.75}, 'C5', late=SWUNG), -36, pan=-0.45, space=-10, pitched=False),
        Part('acid, a shadow', 'base', made.Acid(((1, 0.1), (31, 0.12), (42, 0.42), (51, 0.2)), shut=140, wide=1500, q=5.5, ms=130, drive=2.2, wet=0.4), loop(PEAKS, 16, {1: (0.5, 'G2', 0.6), 4: (0.6, 'G2', 1), 5: (0.8, 'Ab2', 0.6), 9: (0.5, 'G2', 0.6), 15: (0.62, 'G3', 0.5)}, 'G2'), -30, pan=-0.1, space=-10, figure=True),
        Part('siren', 'base', Siren(), [Note(beat(3), 7, pitch('G2'), 0.3), Note(beat(STRAINS), 3.5, pitch('G2'), 0.7), Note(beat(BURSTS), 3.8, pitch('G2'), 0.95)], -22.5, space=-5, tone={'highpass': 60, 'lowpass': 2600}, pitched=False),
        Part('pressure', 'base', made.sweep(160, 3400, band=520), [Note(beat(STRAINS), 3.5, 60, 1), Note(beat(4), 4, 60, 0.3)], -26, space=-9, tone={'lowpass': 6000}, pitched=False),
        Part('blow', 'base', Chain(kick(4.0, 0.42, 0.5, 0.5)), [Note(beat(BURSTS), 4, pitch(ROOT), 1.0), Note(beat(FALLS), 4, pitch(ROOT), 0.8)], -13.5, space=-7, pitched=False),
        Part('fire', 'base', Chain(hiss(520, 260, 3800), drive=1.5), [Note(beat(BURSTS), 4, 60, 1), Note(beat(FALLS), 4, 60, 0.45)], -23, space=-6, pitched=False),
    ]
    if drive > 3:
        between = both(all_, 20, {k: (0.95 if k % 4 == 2 else 0.72, name, 0.8) for k, name in ((1, 'G1'), (2, 'G1'), (3, 'G1'), (5, 'G1'), (6, 'G1'), (7, 'Ab1'), (9, 'G1'), (10, 'G1'), (11, 'G1'), (13, 'G1'), (14, 'G1'), (15, 'G1'), (17, 'G1'), (18, 'G1'), (19, 'G1'))}, ROOT)
        parts.append(Part('running bass', 'base', Chain(bass(), drive=2.4, opens=((1, 260), (5, 300), (20, 480), (23, 620), (42, 900), (51, 900)), kicks=KICKS, deep=0.5, back=0.3), between, bass_level + 3, space=None, figure=True, pitched=False))
    return parts


FAR = {0: (0.8, 'D4', 0.4), 4: (0.5, 'D4', 0.3)}
UNDERTOW = techno(FIGURE_OF_FOUR, 1.5, -20.5, {}, -31, {5: 0.8, 11: 0.5}, -31, {4: 0.8, 12: 0.86}, LOOSE, -29, FAR, -18, 2.6)
MACHINE_HALL = techno(DRIVEN_OF_FOUR, 2.5, -23.5, {'gallop': (0.0, 0.7, 0.8, 0.7), 'dark': 120, 'drive': 4.0}, -27.5, {2: 0.7, 5: 0.9, 12: 0.6}, -28.5, {4: 0.86, 11: 0.4, 12: 0.9, 15: 0.5}, THREES, -31, FAR, -17.5, 3.6)


def of(score, name, span=(1, BARS)):
    return [n for p in score.parts if p.name == name for n in p.notes if beat(span[0]) <= n.start < beat(span[1] + 1)]


CLAIMS = [
    ('the figure is the same under water and above', lambda s: of(s, 'figure') == of(s, 'figure under water')),
    ('her crust moves one layer and no more', lambda s: [p.name for p in s.parts if p.stem != 'base'] == ['figure under water', 'figure']),
    ('the kick is straight while she walks and rages', lambda s: all({beat(a) + k for k in range(4 * (z + 1 - a))} == {n.start for n in of(s, 'kick', (a, z))} for a, z in (WALKS, RAGES))),
    ('no kick while she strains', lambda s: not of(s, 'kick', (STRAINS, BURSTS))),
    ('one root, and only its neighbours and its fifth beside it', lambda s: {n.pitch % 12 for p in s.parts if p.pitched for n in p.notes} <= {7, 8, 2}),
    ('the acid is no more than a shadow', lambda s: all(p.level <= -29 for p in s.parts if p.name.startswith('acid'))),
]
ANSWERS = {'rubs': 'the half step over the root is all the darkness there is', 'outside': 'the same half step', 'parallels': 'one figure in two colours', 'muddy': 'one root in octaves', 'still': 'no chord ever changes: the genre'}
CHORDS = {bar: [(0, 'G Bb D')] for bar in range(1, BARS + 1)}


def sketch(number, parts, loudness=LOUDNESS):
    return Score(id=f'mus.caldera.sketch.{number}', clock=Clock(bpm=135, bars=BARS), key='G, one note', stems=('base', 'shut', 'open'), chords=CHORDS, parts=parts, space={'seconds': 2.4, 'dark_hz': 900}, loudness=loudness, seed=11430 + number,
                 claims=CLAIMS, answers=ANSWERS, once=Once(beat(ENDS + 1), fade=4))


SCORES = {'undertow': sketch(4, UNDERTOW), 'hall': sketch(5, MACHINE_HALL, LOUDNESS - 0.7)}
LISTEN_FOR = {'undertow': 'Is this techno, and is the bass heavy enough?', 'hall': 'Does the running bass drive her better than the rumble alone?'}
STANDING = {'FAINT': 'the one layer her crust moves, which is never heard without the base', 'CLICK': 'a kick, while nothing else covers it', 'LATE': 'a stem that begins later than the piece'}

if __name__ == '__main__':
    import os

    take, only = asked('M11'), os.environ.get('ONLY', '').split()
    for key, score in SCORES.items():
        if only and key not in only:
            continue
        report(score)
        if take:
            told = {'category': 'music', 'source': 'recipes/M11/caldera_techno.py', 'licence': 'PolyForm-Noncommercial-1.0.0', 'listen_for': LISTEN_FOR[key], 'standing': STANDING}
            publish(score, take, {stem: told for stem in score.stems}, mixes=[])
