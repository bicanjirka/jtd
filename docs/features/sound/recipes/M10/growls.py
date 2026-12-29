"""The Warden's voice in her music: a bass of nineteen words. Each is made as such a bass is made on a record: sawtooths a little apart, bent, filtered by a
mouth that moves, bent again and filtered again, and then pressed until its grain comes forward. What lies under 80 Hz is left out: a clean tone, `Sub`, has that place.

A riff is written as words: `yG1*3!` is the word y on G1, three sixteenths long and loud; `.` is a rest, `.*4` four of them; `|` ends a bar."""

import re
from dataclasses import dataclass, replace
from functools import lru_cache

import numpy as np
from scipy import signal

from recipes.music.force import clipped, hill, moving, squashed
from recipes.music.instruments import Line, hertz
from recipes.music.notation import Note, pitch

FINE = 4


@dataclass(frozen=True)
class Word:
    """Curves are (part of the note 0..1, value) points. `mouth` is where the first peak of the spectrum stands, in Hz, `second` how far above it the second,
    `notches` where holes stand; `lid` a lowpass; `bend` semitones; `metal` how deep a second oscillator at `ratio` turns the first; `buzz` is (beats a second or
    beats a sixteenth if negative, depth): the strokes of her wings. `minor` cuts the fifth partial, a major third over the note, which a deep word has loud. For the words of her run: `loud` is how loud it stays,
    `noise` how much breath is in it, `smear` through how many all-passes it goes, whose late lows make a snap of its beginning, and `stages` how often it is pressed."""

    mouth: tuple = ((0, 500), (1, 500))
    second: float = 2.9
    open: float = 3.0
    notches: tuple = ()
    lid: tuple = ((0, 6000), (1, 6000))
    bend: tuple = ((0, 0), (1, 0))
    metal: tuple = ((0, 0), (1, 0))
    ratio: float = 1.5
    cents: tuple = (-13, 0, 12)
    buzz: tuple = (0, 0)
    drive: float = 2.2
    up: int = 12
    low: bool = True
    minor: bool = False
    loud: tuple = ((0, 1), (1, 1))
    noise: float = 0
    smear: int = 0
    stages: int = 1
    release_ms: float = 14


WORDS = {
    'r': Word(mouth=((0, 330), (0.5, 620), (1, 380)), open=2.0, notches=((0, 700), (0.5, 1500), (1, 850)), lid=((0, 2600), (1, 1700)), cents=(-17, -4, 6, 18)),
    'y': Word(mouth=((0, 300), (0.45, 900), (1, 300)), open=5.0, lid=((0, 1900), (0.45, 5200), (1, 1300)), metal=((0, 0.5), (0.45, 1.6), (1, 0.4)), ratio=1.0),
    'o': Word(mouth=((0, 1500), (0.7, 420), (1, 320)), open=5.0, lid=((0, 8000), (1, 1300)), metal=((0, 2.2), (1, 0.3)), ratio=2.0),
    's': Word(mouth=((0, 1100), (0.4, 480), (1, 400)), open=2.5, lid=((0, 9000), (0.5, 1500), (1, 500)), metal=((0, 3.0), (0.5, 0.4), (1, 0)), ratio=1.41, bend=((0, 7), (0.12, 0), (1, 0))),
    't': Word(mouth=((0, 350), (0.35, 680), (1, 210)), open=3.5, notches=((0, 1300), (1, 450)), lid=((0, 2940), (1, 1510)), metal=((0, 1.0), (0.4, 4.2), (1, 1.6)), ratio=1.5, bend=((0, 5), (0.15, 0), (0.7, 0), (1, -4)), drive=3.0, up=0),
    'm': Word(mouth=((0, 650), (1, 190)), open=4.0, lid=((0, 2730), (1, 1470)), metal=((0, 1.7), (1, 0.7)), ratio=1.0, buzz=(-1.5, 0.95), up=0),
    'b': Word(mouth=((0, 450), (0.5, 650), (1, 420)), open=3.0, notches=((0, 1100), (1, 1600)), lid=((0, 7000), (1, 4600)), metal=((0, 1.4), (1, 1.4)), ratio=0.5, buzz=(43, 0.85), cents=(-24, -9, 8, 26), drive=2.6),
    'd': Word(mouth=((0, 650), (1, 130)), open=4.0, notches=((0, 1150), (1, 250)), lid=((0, 3150), (1, 380)), metal=((0, 1.6), (1, 0.3)), ratio=1.5, bend=((0, 0), (0.3, 0), (1, -12)), up=0),
    'k': Word(mouth=((0, 700), (0.6, 1700), (1, 900)), open=4.0, lid=((0, 7000), (1, 5000)), metal=((0, 1.0), (0.6, 4.5), (1, 2.0)), ratio=2.41, bend=((0, -5), (0.25, 0), (0.8, 0), (1, -5)), buzz=(31, 0.5), up=0, low=False),
    'g': Word(mouth=((0, 120), (0.35, 270), (1, 140)), second=2.6, open=3.2, notches=((0, 400), (0.5, 640), (1, 360)), lid=((0, 830), (0.35, 1000), (1, 350)), metal=((0, 1.6), (0.35, 2.2), (1, 0.8)), ratio=0.5, buzz=(27, 0.6), cents=(-19, -6, 7, 21), drive=3.0, up=0, minor=True),
    'w': Word(mouth=((0, 110), (0.17, 400), (0.33, 110), (0.5, 360), (0.67, 110), (0.83, 300), (1, 100)), open=4.5, lid=((0, 300), (0.17, 1040), (0.33, 300), (0.5, 910), (0.67, 280), (0.83, 740), (1, 220)), metal=((0, 1.4), (1, 1.4)), ratio=1.0, drive=3.0, up=0, minor=True),
    'x': Word(mouth=((0, 170), (0.3, 580), (1, 150)), open=3.5, notches=((0, 960), (1, 300)), lid=((0, 1390), (0.3, 1820), (1, 480)), metal=((0, 1.2), (0.35, 6.0), (1, 1.5)), ratio=1.41, bend=((0, 1), (0.1, 0), (0.7, 0), (1, -3)), drive=3.4, up=0),
    'z': Word(mouth=((0, 400), (0.4, 170), (1, 120)), open=2.5, lid=((0, 1390), (0.5, 350), (1, 150)), metal=((0, 2.2), (0.5, 0.4), (1, 0)), ratio=1.41, bend=((0, 5), (0.12, 0), (1, 0)), up=0, minor=True),
    'q': Word(mouth=((0, 450), (0.3, 210), (1, 130)), second=3.1, lid=((0, 2730), (0.35, 1010), (1, 340)), metal=((0, 2.0), (0.3, 0.7), (1, 0.3)), ratio=1.0, cents=(-22, -8, 9, 24), drive=3.2, up=0, minor=True, loud=((0, 1), (0.6, 0.8), (1, 0.5)), noise=0.3, smear=10, stages=2),
    'p': Word(mouth=((0, 950), (0.5, 400), (1, 250)), lid=((0, 3780), (0.5, 1260), (1, 500)), metal=((0, 3.2), (0.4, 0.7), (1, 0.0)), ratio=1.41, bend=((0, 7), (0.18, 0), (1, 0)), drive=3.0, loud=((0, 1), (0.35, 0.6), (1, 0.12)), noise=0.2, smear=8, stages=2, up=0),
    'v': Word(mouth=((0, 190), (0.4, 640), (1, 210)), second=1.9, open=5.0, lid=((0, 800), (0.4, 1600), (1, 420)), metal=((0, 0.8), (1, 0.8)), ratio=1.0, drive=3.0, loud=((0, 1), (0.7, 0.9), (1, 0.4)), noise=0.15, smear=6, stages=2, up=0),
    'h': Word(mouth=((0, 240), (0.49, 240), (0.5, 520), (1, 450)), second=2.4, open=4.5, notches=((0, 400), (0.49, 400), (0.5, 950), (1, 750)), lid=((0, 2180), (1, 1760)), metal=((0, 1.6), (0.49, 1.6), (0.5, 2.6), (1, 2.0)), ratio=0.5, buzz=(49, 0.8), cents=(-24, -9, 8, 26), drive=3.4, noise=0.35, smear=8, stages=2, up=0),
    'c': Word(mouth=((0, 720), (1, 260)), open=4.0, lid=((0, 1900), (1, 800)), metal=((0, 2.0), (1, 1.2)), ratio=1.41, buzz=(-2, 1.0), drive=3.2, up=0, minor=True, loud=((0, 1), (1, 0.7)), noise=0.5, smear=4, stages=2),
    'n': Word(mouth=((0, 190), (0.24, 190), (0.25, 380), (0.49, 380), (0.5, 160), (0.74, 160), (0.75, 550), (1, 450)), open=3.5, notches=((0, 250), (0.5, 750), (1, 300)), lid=((0, 1430), (0.49, 1430), (0.5, 840), (0.74, 840), (0.75, 1760), (1, 1050)), metal=((0, 1.2), (1, 1.2)), ratio=0.5,
              cents=(-26, -11, 0, 10, 27), drive=3.0, up=0, minor=True, noise=0.3, smear=6, stages=2),
}
"""r rolls, y opens and shuts, o shuts, s is short, t tears, m is cut small, b buzzes as wings do, d dives, k snarls. An octave deeper, for her walk: g growls, w sways open and shut, x tears, z is short.
What she runs on is cut short, and most of it holds one colour or jumps: q is the hit, p a blip, v snaps open, h howls, c rattles, n steps through four colours."""


def said(first_bar, text, loud=0.8, louder=1.0):
    """The notes of a riff in words, one tuple (word, note) each."""
    words = []
    for bar, written in enumerate(text.split('|'), first_bar):
        step = 0
        for token in written.split():
            word, note, steps, accent = re.fullmatch(r'(\.|[a-z])([A-G][b#]?\d)?(?:\*(\d+))?(!?)', token).groups()
            steps = int(steps or 1)
            if word != '.':
                words.append((word, Note((bar - 1) * 4 + step / 4, steps / 4, pitch(note), louder if accent else loud)))
            step += steps
        if step != 16:
            raise ValueError(f'bar {bar} has {step} sixteenths: {written.strip()}')
    return words


def _curve(points, part):
    at, values = zip(*points)
    return np.exp(np.interp(part, at, np.log(values))) if min(values) > 0 else np.interp(part, at, values)


def _saw(turns, step):
    """A sawtooth without the corner that would fold back; `turns` counts its rounds."""
    x = turns % 1
    sound = 2 * x - 1
    early, late = x < step, x > 1 - step
    a, b = x / step, (x - 1) / step
    return sound - np.where(early, 2 * a - a * a - 1, 0) - np.where(late, b * b + 2 * b + 1, 0)


def _smeared(sound, rate, times, hz=170, q=0.6):
    """Through `times` all-passes at `hz`: nothing gets louder, but the highs come first and the lows a little after."""
    turn = 2 * np.pi * hz / rate
    a = np.sin(turn) / 2 / q
    section = np.array([1 - a, -2 * np.cos(turn), 1 + a, 1 + a, -2 * np.cos(turn), 1 - a]) / (1 + a)
    return signal.sosfilt(np.tile(section, (times, 1)), sound, axis=0)


@lru_cache(maxsize=None)
def spoken(word, height, seconds, sixteenth, rate, opened):
    """One word, alone, at an even loudness. `opened` of 0..1 brightens it, so that a riff that stays the same can still grow."""
    w, fine = WORDS[word], rate * FINE
    held = int(seconds * fine)
    n = held + int(w.release_ms / 1000 * 3 * fine)
    t = np.arange(n) / fine
    part = np.minimum(1, t / seconds)
    f = hertz(height + w.up) * 2 ** (_curve(w.bend, part) / 12)
    turns = np.cumsum(f) / fine
    breath = w.noise * np.random.default_rng(height).standard_normal(n)
    metal = _curve(w.metal, part) * (0.7 + 0.6 * opened) * np.sin(2 * np.pi * w.ratio * turns)
    sides = []
    for side in (-1, 1):
        # The two sides differ a little above the bass and not at all in it.
        raw = sum(_saw(turns * 2 ** (c / 1200) + 0.13 * k + 0.16 * metal, f / fine * 1.6) for k, c in enumerate(w.cents)) / len(w.cents) ** 0.5 + breath
        wide = 1 + 0.05 * side

        def mouth(hz, at, strength=1.0, floor=0.35):
            u = np.clip(at / seconds, 0, 1)
            centre = _curve(w.mouth, u) * wide * (0.9 + 0.25 * opened)
            shape = floor + strength * w.open * (hill(hz, centre, 0.33) + 0.75 * hill(hz, centre * w.second, 0.28))
            for k in range(3 if w.notches else 0):
                shape = shape * (1 - 0.92 * hill(hz, _curve(w.notches, u) * 1.75**k * wide, 0.16))
            lid = _curve(w.lid, u) * (0.75 + 0.6 * opened)
            return shape / np.sqrt(1 + (hz / lid) ** 6)

        bent = np.tanh(w.drive * moving(np.tanh(1.4 * raw), fine, mouth, 512 * FINE))
        sides.append(moving(bent, fine, lambda hz, at: mouth(hz, at, 0.4, 0.8) * (hz > 60), 512 * FINE))
    sound = np.stack(sides, axis=1)
    if w.buzz[1]:
        speed = w.buzz[0] if w.buzz[0] > 0 else -w.buzz[0] / sixteenth
        stroke = 0.5 + 0.5 * np.cos(2 * np.pi * speed * t)
        sound *= (1 - w.buzz[1] * (1 - np.clip(1.6 * stroke, 0, 1)))[:, None]
    sound = signal.resample_poly(sound, 1, FINE, axis=0)
    sound = signal.sosfiltfilt(signal.butter(3, 80, 'highpass', fs=rate, output='sos'), sound, axis=0)
    sound *= 0.35 / np.sqrt((sound**2).mean())
    for _ in range(w.stages):
        sound = clipped(squashed(sound, rate), 1.3)
        sound *= 0.35 / np.sqrt((sound**2).mean()) if w.stages > 1 else 1
    if w.smear:
        # The snap stands up as a spike, which is rounded off again.
        sound = clipped(_smeared(sound, rate, w.smear), 1.0)
    if w.minor:
        sound = signal.filtfilt(*signal.iirnotch(5 * hertz(height + w.up), 9, rate), sound, axis=0)
    t = np.arange(len(sound)) / rate
    sound *= _curve(w.loud, np.minimum(1, t / seconds))[:, None]
    sound *= (np.minimum(1, t / 0.002) * np.where(t < seconds, 1, np.exp(-(t - seconds) / (w.release_ms / 1000 / 2.3))))[:, None]
    sound[-60:] *= np.linspace(1, 0, 60)[:, None]
    return sound / np.sqrt((sound[: int(seconds * rate)] ** 2).mean()) * 0.2


def voice(word, opened=((1, 0.5), (2, 0.5))):
    """The word as an instrument; `opened` is a curve of (bar, 0..1) points, read once a bar."""

    def play(note, clock, rng):
        bar = int(note.start // 4) + 1
        sixteenth = clock.beat / 4 / clock.rate
        # A twentieth of the note is left silent: a word ends before the next begins.
        long = note.length * 4 * sixteenth - min(0.012, sixteenth * 0.12)
        return spoken(word, note.pitch, round(long, 5), sixteenth, clock.rate, round(float(np.interp(bar, *zip(*opened))), 1)) * note.velocity**1.3

    return play


class Sub(Line):
    """The clean tone under the words, one voice in the middle, whose turning never breaks: a note begins where the last one stood. It bends with a word that dives."""

    def __init__(self, warm=1.5, highest='E2'):
        self.warm, self.highest = warm, pitch(highest)

    def line(self, notes, clock):
        n = clock.length
        height, level = np.full(n, float(notes[0].pitch)), np.zeros(n)
        for note, after in zip(notes, [*notes[1:], None]):
            a, z = clock.at(note.start), clock.at(after.start) if after else n
            height[a:z] = note.pitch
            slides = after is not None and after.start <= note.end + 1e-6
            level[a : z if slides else min(z, clock.at(note.end) - clock.rate // 125)] = note.velocity
        slow = np.hanning(int(0.012 * clock.rate))
        slow /= slow.sum()
        height, level = (signal.fftconvolve(np.pad(x, len(slow), 'edge'), slow, 'same')[len(slow) : -len(slow)] for x in (height, level))
        tone = np.sin(2 * np.pi * np.cumsum(hertz(height)) / clock.rate)
        sound = np.tanh(self.warm * tone) / np.tanh(self.warm) * np.maximum(0, level)
        return np.stack([sound, sound], axis=1)


def lows(words, highest='E2'):
    """The notes of the sub under the words, each held for a sixteenth into the rest after it, those of a dive cut into falling steps that its smoothing joins."""
    top, notes = pitch(highest), []
    after = [note.start for word, note in words[1:]] + [np.inf]
    for (word, note), then in zip(words, after):
        if not WORDS[word].low:
            continue
        note = replace(note, pitch=note.pitch - 12 * max(0, -((top - note.pitch) // 12)))
        if word != 'd':
            notes.append(replace(note, length=min(note.length + 0.25, then - note.start)))
            continue
        steps = max(1, round(note.length * 16))
        for k in range(steps):
            bend = float(_curve(WORDS['d'].bend, (k + 0.5) / steps))
            notes.append(replace(note, start=note.start + k / 16, length=1 / 16, pitch=max(note.pitch + bend, pitch('C1'))))
    return notes
