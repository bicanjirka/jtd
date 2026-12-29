"""The Queen's Song: the one tune both halves of The Amber Hive are made of.

The village sings it in its tavern while the queen sleeps in her amber (`siege_sketches.py`). When she wakes the village is empty, and the hive
hums what is left of it, a line at a time and far slower (`swarm_sketches.py`).

THE TUNE, D Dorian, sixteen bars, in the shape of a song that a room can join in: a verse, a rise, and the refrain that ends both.
   1- 4  The call: D F G A, the four notes the hive will remember; its answer; the call again, one step farther up, to the bright B of the mode.
   5- 8  The refrain: down from the high D by steps, and home.
   9-12  The rise, to E, the one top note.
  13-16  The refrain again.
"""

from dataclasses import replace

from recipes.M6.monolith_sketches import Ground
from recipes.music.notation import line, pitch

CALL = (3, 2, 2)
"""D F G A, in semitones."""
REFRAIN = (-2, -1, 1, -3)
"""D C B C A."""

CHORDS = """D F A C G | C E G F | D F A C G | G B D; 2 A C E | D F A C; 2 F A C | C E G A | D F A G; 2 A C E G | D F A |
            A C E; 2 F A C D | C E G D; 2 G B D | F A C; 2 A C E | G B D; 2 A C E | D F A C; 2 F A C | C E G A | D F A G; 2 A C E G | D F A"""
SONG = line("""mf D4:1 F4:.5 G4:.5 A4:1 A4:1 | G4:.5 F4:.5 E4:.5 F4:.5 G4:1 C4:1 | D4:1 F4:.5 G4:.5 A4:1 C5:1 | B4:1 G4:1 A4:1.5 r:.5 |
               D5:1 C5:.5 B4:.5 C5:1 A4:1 | G4:.5 A4:.5 G4:.5 F4:.5 E4:1 C4:.75 r:.25 | D4:1 F4:.5 G4:.5 A4:.5 G4:.5 E4:1 | D4:3 r:1 |
               A4:1.5 B4:.5 C5:1 D5:1 | E5:1 D5:.5 C5:.5 B4:1 G4:1 | A4:1.5 B4:.5 C5:1 A4:1 | B4:1 G4:1 A4:1.5 r:.5 |
               D5:1 C5:.5 B4:.5 C5:1 A4:1 | G4:.5 A4:.5 G4:.5 F4:.5 E4:1 C4:.75 r:.25 | D4:1 F4:.5 G4:.5 A4:.5 G4:.5 E4:1 | D4:3 r:1""")

# Two roots and two fifths a bar for the bass, and the notes a plucked figure turns over.
ROOTS = 'D2 A2 | C2 G2 | D2 A2 | G2 A2 | D2 F2 | C2 G2 | D2 A2 | D2 A2 | A2 F2 | C2 G2 | F2 A2 | G2 A2 | D2 F2 | C2 G2 | D2 A2 | D2 A2'
FIGURES = """D3 A3 D4 F4 | G3 C4 E4 G4 | D3 A3 D4 F4 | G3 B3 E4 G4 | D3 A3 F4 A4 | G3 C4 E4 G4 | D3 A3 C4 E4 | D3 A3 D4 F4 |
             A3 C4 E4 A4 | G3 C4 D4 G4 | A3 C4 E4 A4 | G3 B3 E4 G4 | D3 A3 F4 A4 | G3 C4 E4 G4 | D3 A3 C4 E4 | D3 A3 D4 F4"""

SCALE = [0, 2, 3, 5, 7, 9, 10]
"""D Dorian above D."""


def eighths(text):
    """A line in twelve eighths a bar, four beats of three."""
    return line(' '.join(token if ':' not in token else f'{token.split(":")[0]}:{float(token.split(":")[1]) / 3!r}' for token in text.replace('|', ' | ').split()))


def second(tune, chords_of, loud=0.85, lowest=55):
    """The second voice, under `tune`: a third below it where it only passes, and where it rests the note of the chord that lies best below it, so
    that a phrase ends on its chord and not on the mode's third. Nothing lies under `lowest`, a fiddle's open string: a tune that low is doubled there."""
    under = []
    for n in tune:
        spans = chords_of[int(n.start // 4) + 1]
        tones = {pitch(tone + '4') % 12 for tone in [text for at, text in spans if at <= n.start % 4 + 1e-6][-1].split()[:3]}
        rests = n.length >= 0.9 or abs(n.start % 1) < 1e-6 and n.length > 0.6
        below = next((n.pitch - gap for gap in (3, 4, 9, 8, 5, 7) if (n.pitch - gap) % 12 in tones and n.pitch - gap >= lowest), None) if rests else None
        passing = by_steps(n.pitch, -2)
        under.append(replace(n, pitch=below or (passing if passing >= lowest else n.pitch), velocity=n.velocity * loud))
    return under


def by_steps(height, steps):
    """A pitch moved by so many steps of the mode."""
    octave, tone = divmod(height - pitch('D4'), 12)
    higher, step = divmod(SCALE.index(tone) + steps, 7)
    return pitch('D4') + 12 * (octave + higher) + SCALE[step]


def sung(tune, first, last, at, up=0, loud=1.0, slower=1):
    """The bars `first` to `last` of `tune` from bar `at` on, `slower` times as slow."""
    return [replace(n, start=(at - 1) * 4 + (n.start - (first - 1) * 4) * slower, length=n.length * slower, pitch=n.pitch + up, velocity=n.velocity * loud)
            for n in tune if (first - 1) * 4 <= n.start < last * 4]


def breathing(notes, every, rest=0.5):
    """`notes` for one who blows: whoever sounds into the end of each `every` beats lets go `rest` beats before it."""
    ends = [(n.start // every + 1) * every for n in notes]
    return [replace(n, length=end - rest - n.start) if n.end > end - rest and n.start < end - rest else n for n, end in zip(notes, ends)]


def bars_of(text):
    return [bar.strip() for bar in text.replace('\n', ' ').split('|')]


class Setting(Ground):
    """A piece that goes through the song's own bars, in the order given: under each stand its harmony, two roots and two fifths, and a figure's notes."""

    def __init__(self, order):
        harmony, roots, figures = bars_of(CHORDS), bars_of(ROOTS), bars_of(FIGURES)
        super().__init__([(1, harmony[bar - 1], roots[bar - 1], figures[bar - 1]) for bar in order])
