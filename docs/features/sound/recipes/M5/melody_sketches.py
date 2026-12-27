"""Four new melodies for the main theme, "Rise and Acid" (`menu_theme.py`). The owner keeps the track and finds its tune the weak part, so nothing else
moves: bass, drums, pads, chords and every acid riff are the shipped ones note for note. A melody stands where the old one did: on the cello
and the strings, on the acid line in bars 17 to 20 and 25 to 32, and at half its pace in the climax, fitted to the chords there.

WHAT WAS WEAK IN THE OLD ONE, read from its notes: no bar of its first line comes back within that line, so nothing is learned by the second hearing; it leaps once and
then circles round A; three of its four lines stop on the same E. Each new one has one small figure of its own, says it again at once, changed, and has
its highest note once, in bars 12 to 14.

THE FOUR
  sixths  A wide leap up and a step back, three times, each from a step higher; the last line comes down again by the same figure. Low and warm.
  reach   The fewest notes. It falls from A to D and rises, and each time it gets a third further: E, G, B, high D.
  drive   A riff rather than a song: five notes in a pushed rhythm, long, long, short, against the straight beat. The peak is the same riff an octave up.
  fall    It begins high and comes down in three steps of one figure; the middle goes to the cello's deep notes.
"""

from dataclasses import replace

from recipes.M5.menu_theme import HOME, SCORE
from recipes.M5.night_sketches import NOTES, last_of, said
from recipes.M5.riff_sketches import octaves, says
from recipes.music.notation import line
from recipes.music.review import report
from recipes.music.score import asked, publish

MELODIES = {
    'sixths': """mf A3:1 F4:2 E4:1 | B3:1 G4:2 E4:1 | C4:1 A4:2 G4:1 | mp E4:3 r:1 |
                 mf A3:1 F4:2 E4:1 | B3:1 G4:2 A4:1 | D4:1 C5:2 A4:1 | mp G4:3 r:1 |
                 mf C5:1.5 A4:.5 D5:2 | C5:1.5 Bb4:.5 F4:2 | E4:1.5 G4:.5 C5:2 | G4:1 A4:2 r:1 |
                 f A4:1 F5:2 E5:1 | G4:1 E5:2 D5:1 | mf F4:1 D5:2 C5:1 | mp A4:1 E4:2 r:1""",
    'reach': """mf A4:3 D4:1 | E4:4 | A4:3 D4:1 | mp G4:3 r:1 |
                mf A4:3 D4:1 | B4:4 | A4:3 D4:1 | D5:3 r:1 |
                mf D5:3 C5:1 | A4:3 F4:1 | G4:3 C5:1 | E5:3 r:1 |
                f F5:3 D5:1 | E5:3 C5:1 | mf D5:2 A4:1 D4:1 | mp E4:3 r:1""",
    'drive': """mf D4:1.5 F4:1.5 E4:1 | G4:1.5 D4:2.5 | D4:1.5 F4:1.5 E4:1 | C5:1.5 A4:1.5 r:1 |
                mf D4:1.5 F4:1.5 E4:1 | G4:1.5 B4:2.5 | C5:1.5 A4:1.5 G4:1 | mp A4:3 r:1 |
                mf D5:1.5 C5:1.5 A4:1 | F4:1.5 D4:2.5 | G4:1.5 C5:1.5 D5:1 | E5:1.5 C5:1.5 r:1 |
                f D5:1.5 F5:1.5 E5:1 | G5:1.5 E5:2.5 | mf D5:1.5 C5:1.5 A4:1 | mp G4:1.5 E4:1.5 r:1""",
    'fall': """mf D5:2.5 A4:.5 C5:1 | B4:2.5 G4:.5 A4:1 | A4:2.5 E4:.5 G4:1 | mp E4:3 r:1 |
               mf D5:2.5 A4:.5 C5:1 | B4:2.5 G4:.5 B4:1 | D5:2 C5:1 D5:1 | mp E5:3 r:1 |
               mf D4:2.5 F4:.5 E4:1 | F4:2.5 D4:.5 C4:1 | E4:2.5 G4:.5 C5:1 | A4:3 r:1 |
               f F5:2.5 D5:.5 E5:1 | E5:2.5 C5:.5 D5:1 | mf D5:2.5 A4:.5 C5:1 | mp A4:1 E4:2 r:1""",
}
CLIMAX = {
    'sixths': 'f A3:.5 F4:1.5 E4:2 | B3:.5 G4:1.5 E4:2 | D4:.5 Bb4:1.5 A4:2 | G4:3 r:1',
    'reach': 'f A4:3 D4:1 | E4:4 | D5:3 D4:1 | G4:3 r:1',
    'drive': 'f D4:1 F4:1 E4:2 | G4:1.5 D4:2.5 | D4:1 F4:1 E4:2 | C5:1.5 A4:1.5 r:1',
    'fall': 'f D5:2.5 A4:.5 C5:1 | B4:2.5 G4:.5 A4:1 | F5:2.5 D5:.5 E5:1 | E5:3 r:1',
}
"""The first line as the climax says it at half its pace: two chords pass under each of its bars there, and its long notes stand on both."""
SPOKEN = ((17, 20), (25, 32))
"""The bars in which the acid line says the melody."""


def spoken(note):
    return any((a - 1) * 4 <= note.start < b * 4 for a, b in SPOKEN)


def sung(tune, climax):
    """The parts that say the melody, each where the shipped theme has it."""

    def bars(first, last, at):
        return said(first, last, at, tune=tune)

    slow = [replace(n, start=160 + n.start * 2, length=n.length * 2) for n in said(1, 4, 1, tune=climax)]
    acid = next(p.notes for p in SCORE.parts if p.name == 'acid')
    return {
        'cello': last_of([bars(1, 16, 1), bars(1, 16, 25), slow, bars(13, 16, 49), HOME]),
        'cello section': last_of([bars(1, 4, 1), bars(1, 4, 25), slow]),
        'high strings': octaves(last_of([bars(1, 8, 1), bars(9, 16, 9), bars(9, 16, 33), slow])),
        'acid': last_of([[n for n in acid if not spoken(n)], says(1, 4, 17, tune=tune), says(1, 8, 25, loud=0.58, tune=tune)]),
    }


def track_is_kept(score):
    old = {p.name: p for p in SCORE.parts}
    melody = {'cello', 'cello section', 'high strings'}
    return all(replace(p, notes=[]) == replace(old[p.name], notes=[]) and (p.name in melody or [n for n in p.notes if p.name != 'acid' or not spoken(n)]
               == [n for n in old[p.name].notes if p.name != 'acid' or not spoken(n)]) for p in score.parts)


def peaks_once(tune):
    top = max(n.pitch for n in tune)
    return [int(n.start // 4) + 1 for n in tune if n.pitch == top]


def sketch(number, text, climax):
    tune = line(text)
    notes = sung(tune, line(climax))
    return replace(SCORE, id=f'mus.menu.melody.{number}', parts=[replace(p, notes=notes.get(p.name, p.notes)) for p in SCORE.parts], claims=[
        NOTES,
        ('all but the melody is the shipped theme, note for note', track_is_kept),
        ('it begins on the first beat', lambda s: tune[0].start == 0),
        ('its highest note comes once, in bars 12 to 14', lambda s: len(peaks_once(tune)) == 1 and 12 <= peaks_once(tune)[0] <= 14),
    ])


SCORES = {key: sketch(i, text, CLIMAX[key]) for i, (key, text) in enumerate(MELODIES.items(), 1)}
LISTEN_FOR = 'The same track with another melody: is it this one that stays in the head?'

if __name__ == '__main__':
    import os

    take, only = asked('M5'), os.environ.get('ONLY', '').split()
    for key, score in SCORES.items():
        if only and key not in only:
            continue
        report(score)
        if take:
            publish(score, take, {'bed': {'category': 'music', 'source': 'recipes/M5/melody_sketches.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)', 'listen_for': LISTEN_FOR}})
