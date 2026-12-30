"""The main theme "Rise and Acid", lifted: `rise_and_acid.py` note for note, clearer, and pulsing. The owner likes the track as it is, its cello first of all sounds, deep and never over the
acid, its acid heard, its bass heard and felt.

WHAT WAS MEASURED IN THE SHIPPED LOOP, and what is done about it
  Between two notes of the rolling bass there were only some 20 ms of silence, filled by the space round it. Now there are some 50 ms, and no space.
  Pad, strings, horns and voices stood still over the kick. Now they do, as do the cellos and the acid, the cello that leads least of all.
  In the climax the cello stood 1 dB over all the rest, as strings, horns and voices say its melody with it in its own range. Now they stand to its sides, a little thinner in that range, and it is nearer.
  Hardly anything but the hats lay over 2 kHz. Now the cello, the acid and the bass's upper tones reach farther up.
"""

from dataclasses import replace

from recipes.M5 import rise_and_acid as shipped
from recipes.music.lift import dip, lifted, publish_bed, shortened
from recipes.music.review import report
from recipes.music.score import asked, aside

WAS = {part.name: part for part in shipped.SCORE.parts}
BEATS = shipped.END
DRUMS = ('kick', 'hand', 'hats')


def aside_by(deep):
    return aside(WAS['kick'].notes, deep, back=0.25, beats=BEATS)


CHANGES = {
    'rolling bass': dict(notes=shortened(WAS['rolling bass'].notes, 0.72), level=-22.7, space=None, tone={'highpass': 32}),
    'bass body': dict(notes=shortened(WAS['bass body'].notes, 0.66), level=-25.5, tone={'highpass': 95, 'shelves': ((600, 3),)}),
    'kick': dict(level=-25.5, tone={'highpass': 32}),
    'hats': dict(level=-38, pan=0.32),
    'cello': dict(level=-21.8, space=-10, tone={'highpass': 105, 'shelves': ((1500, 2.5),)}, gain=aside_by(0.08)),
    'acid': dict(level=-24.4, pan=-0.2, tone={'highpass': 130, 'shelves': ((2500, 1.5),)}, gain=aside_by(0.2)),
    'second cello': dict(level=-28, pan=-0.26, tone={'highpass': 130}, gain=aside_by(0.15)),
    'cello section': dict(pan=-0.24, tone={'highpass': 130, 'shelves': dip(220, 1100, 2)}, gain=aside_by(0.25)),
    'high strings': dict(pan=-0.34, space=-4, tone={'highpass': 240, 'shelves': dip(350, 1300, 3)}, gain=aside_by(0.35)),
    'voices': dict(pan=0.12, space=-2, tone={'highpass': 200, 'lowpass': 6000}, gain=aside_by(0.4)),
    'pad': dict(space=-4, tone={'highpass': 210, 'shelves': dip(300, 900, 2)}, gain=aside_by(0.6)),
    'chopped cello': dict(level=-27.3, pan=0.34, gain=aside_by(0.2)),
    'pulsing cellos': dict(pan=0.36, tone={'highpass': 140, 'lowpass': 1800}, gain=aside_by(0.35)),
    'horns': dict(pan=0.3, space=-4, tone={'highpass': 150, 'lowpass': 1500, 'shelves': dip(300, 900, 1.5)}, gain=aside_by(0.3)),
    'deep cello': dict(level=-23.9),
    'low swell': dict(tone={'highpass': 110, 'lowpass': 700}, gain=aside_by(0.3)),
}
KEPT = [claim for claim in shipped.SCORE.claims if not claim[0].startswith(('bass line and drums', 'the acid sounds'))]
"""Both hold a part's sound as well as its notes; the notes are proven for every part at once, and here for the drums."""
MASTER = {'highpass': 24, 'shelves': ((3000, 1),)}
SCORE = lifted(replace(shipped.SCORE, claims=[*KEPT, ('the drums are the shipped ones, stroke for stroke', lambda s: all(p.notes == WAS[p.name].notes for p in s.parts if p.name in DRUMS))]), CHANGES, master=MASTER)
OUT = lifted(shipped.OUT, {'cello': dict(tone={'highpass': 60, 'shelves': ((1500, 2.5),)}), 'acid': dict(pan=-0.2, tone={'highpass': 130, 'shelves': ((2500, 1.5),)}), 'pad': dict(space=-4)}, master=MASTER)
SCORES = {'theme': SCORE, 'out': OUT}

if __name__ == '__main__':
    take = asked('M5')
    for score, question in ((SCORE, 'The kept theme, clearer: is the cello still the first sound and the deep one, and is the bass a line now?'), (OUT, 'Out of the theme into a level: is it still one piece of music?')):
        report(score)
        if take:
            publish_bed(score, take, 'recipes/M5/theme_lift.py', question, {'SEAM HOLE': 'it dies away before it begins again, so that the cello is the first sound'} if score is SCORE else None)
