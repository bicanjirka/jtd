"""Music as text.

A line is bars split by `|`; a bar is tokens `pitch:beats`, a chord joins pitches with commas, `r` is a rest, a `~`
after the length ties to the next token of that pitch. A dynamic (pp p mp mf f ff) holds until the next one.

    mp D4:1 A4:2 G4:.5 A4:.5 | B4:2.5 A4:.5 E4:1

A pattern is sixteen steps, `.` a rest and a digit an index into the bar's pool of pitches; an accent is written with
the letter instead (a is an accented 0, b an accented 1). Spaces are for the eye.
"""

from dataclasses import dataclass, replace

from .clock import BEATS_PER_BAR

DYNAMICS = {'pp': 0.28, 'p': 0.4, 'mp': 0.52, 'mf': 0.66, 'f': 0.8, 'ff': 0.94}
STEPS = 16
_NAMES = {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}


@dataclass(frozen=True)
class Note:
    start: float
    length: float
    pitch: int
    velocity: float

    @property
    def end(self):
        return self.start + self.length


def pitch(name):
    step, rest = name[0], name[1:]
    shift = rest.count('#') - rest.count('b')
    return 12 * (int(rest.strip('#b')) + 1) + _NAMES[step] + shift


def name(number):
    return ('C', 'C#', 'D', 'Eb', 'E', 'F', 'F#', 'G', 'G#', 'A', 'Bb', 'B')[number % 12] + str(number // 12 - 1)


def line(text, first_bar=1):
    notes, tied, velocity = [], {}, DYNAMICS['mp']
    for number, bar in enumerate(text.strip().strip('|').split('|'), first_bar):
        at = (number - 1) * BEATS_PER_BAR
        for token in bar.split():
            if token in DYNAMICS:
                velocity = DYNAMICS[token]
                continue
            pitches, length = token.split(':')
            ties = length.endswith('~')
            length = float(length.rstrip('~'))
            held, tied = tied, {}
            for p in [] if pitches == 'r' else map(pitch, pitches.split(',')):
                if p in held:
                    index = held[p]
                    notes[index] = replace(notes[index], length=notes[index].length + length)
                else:
                    index = len(notes)
                    notes.append(Note(at, length, p, velocity))
                if ties:
                    tied[p] = index
            at += length
        if abs(at - number * BEATS_PER_BAR) > 1e-6:
            raise ValueError(f'bar {number} is {at - (number - 1) * BEATS_PER_BAR} beats long: {bar.strip()}')
    return notes


def pools(text, first_bar=1):
    """Bar number to its pitches, from low to high."""
    return {n: [pitch(p) for p in bar.split()] for n, bar in enumerate(text.strip().strip('|').split('|'), first_bar)}


def patterns(order, written, pool, gate=1.0, velocity=0.5, accent=0.16):
    """One pattern a bar: `order` names them (`.` is a silent bar), `written` holds their steps."""
    notes = []
    names = order.split()
    for bar, key in enumerate(names, 1):
        if key == '.':
            continue
        steps = written[key].replace(' ', '')
        if len(steps) != STEPS:
            raise ValueError(f'pattern {key} has {len(steps)} steps')
        for i, c in enumerate(steps):
            if c == '.':
                continue
            index, loud = (ord(c) - ord('a'), accent) if c.isalpha() else (int(c), 0.0)
            start = (bar - 1) * BEATS_PER_BAR + i * BEATS_PER_BAR / STEPS
            notes.append(Note(start, gate * BEATS_PER_BAR / STEPS, pool[bar][index], velocity + loud))
    return notes


def swell(notes, points):
    """Scales velocities by a curve of (bar, factor) points, straight between them."""

    def factor(beat):
        bar = beat / BEATS_PER_BAR + 1
        for (b0, f0), (b1, f1) in zip(points, points[1:]):
            if b0 <= bar <= b1:
                return f0 + (f1 - f0) * (bar - b0) / (b1 - b0)
        return points[-1][1] if bar > points[-1][0] else points[0][1]

    return [replace(n, velocity=max(0.05, min(1.0, n.velocity * factor(n.start)))) for n in notes]


def held(notes):
    """Joins a pitch that ends where it starts again: a voice that stays does not breathe at the bar line."""
    joined = []
    for n in sorted(notes, key=lambda n: (n.pitch, n.start)):
        if joined and joined[-1].pitch == n.pitch and abs(joined[-1].end - n.start) < 1e-6:
            joined[-1] = replace(joined[-1], length=joined[-1].length + n.length)
        else:
            joined.append(n)
    return sorted(joined, key=lambda n: (n.start, n.pitch))
