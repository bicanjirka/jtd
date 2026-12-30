"""The Last Hour's music, lifted: `hour.py` note for note, clearer and deeper. It is kept as it is, slow, with nothing that beats.

WHAT WAS MEASURED IN THE SHIPPED LOOP, and what is done about it
  All over 2 kHz was the cello's alone, 21 dB and more under the whole. Now it is brighter there and a little nearer.
  Pad and cello stood in the same range, 160 to 350 Hz. Now the pad is half a decibel thinner there, and the cello is nearer.
  The turning figure was as near as the cello and stood in one place. Now it answers from side to side with echoes, and the glass, which leads the
  middle, stands on the other side with more of the room to itself.
"""

from recipes.M4 import hour as shipped
from recipes.music import instruments as made
from recipes.music.lift import dip, lifted, publish_bed
from recipes.music.review import report
from recipes.music.score import asked

WAS = {part.name: part for part in shipped.PARTS}
CHANGES = {
    'cello': dict(level=-24.4, space=-8, tone={'highpass': 68, 'shelves': ((1800, 2.5),)}),
    'pad': dict(space=-5, tone={'highpass': 165, 'shelves': dip(190, 520, 2.5)}),
    'floor': dict(level=-32.5, tone={'highpass': 30}),
    'rubbed glass': dict(level=-34, pan=-0.5, space=-3),
    'turning figure': dict(voice=made.echoing(WAS['turning figure'].voice, beats=1.5, times=3, keep=0.5, wet=0.28), pan=0.26, space=-7, tone={'highpass': 200}),
}
SCORE = lifted(shipped.SCORE, CHANGES, master={'highpass': 24, 'shelves': ((3000, 1.5),)})

if __name__ == '__main__':
    take = asked('M4')
    report(SCORE)
    if take:
        publish_bed(SCORE, take, 'recipes/M4/hour_lift.py', 'The kept music, clearer and deeper: is it still as quiet, and is the middle more open?')
