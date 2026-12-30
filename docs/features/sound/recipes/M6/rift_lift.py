"""The Rift's music, lifted: `rift_calls.py` note for note, clearer and deeper. The owner wants it dark, deep and slow, so what is won is room and weight, and no more brightness than the
cello needs to be a cello.

WHAT WAS MEASURED IN THE SHIPPED LOOP, and what is done about it
  Six parts shared the range under 160 Hz: the singing tone, the double bass, the muffled pulse, the pad, the cello and its section. Now the pad gives way
  there where the cello is alone, the cello's section all the time, and the double bass is a little stronger.
  In bars 17 to 24, where the cello is alone at last, it stood 5 dB less over the rest than before. Now its section and the pad leave it room there.
  The call and its piano came from the same side. Now one is on each side of the tear, and the piano's echoes cross it.
"""

from recipes.M5.night_sketches import Echoing
from recipes.M6 import rift_calls as shipped
from recipes.music.lift import along, dip, lifted, publish_bed
from recipes.music.review import report
from recipes.music.score import asked

WAS = {part.name: part for part in shipped.PARTS}
CHANGES = {
    'singing tone': dict(level=WAS['singing tone'].level + 0.8),
    'call': dict(level=-29, pan=-0.5, space=-1),
    'call on the piano': dict(voice=Echoing(*shipped.PIANO, beats=0.75, keep=0.6, wet=0.5), level=-28.8, pan=0.36, space=-3, tone={'highpass': 190, 'lowpass': 3600}),
    'cello': dict(level=-23, space=-9, tone={'highpass': 62, 'shelves': ((900, 2.5),)}),
    'cello section': dict(level=-29.5, space=-4, tone={'highpass': 110, 'shelves': dip(200, 800, 2)}),
    'double bass': dict(level=-28.3, tone={'highpass': 28}),
    'dark pad': dict(space=-3, tone={'highpass': 140, 'shelves': dip(170, 500, 1.5)}, gain=along((1, 0), (16, 0), (17, -2.5), (24, -2.5), (25, 0), (33, 0))),
    'muffled pulse': dict(level=-31.5, space=-8, tone={'highpass': 48}),
}
SCORE = lifted(shipped.SCORE, CHANGES, master={'highpass': 24, 'shelves': ((1100, 1.5),)})

if __name__ == '__main__':
    take = asked('M6')
    report(SCORE)
    if take:
        publish_bed(SCORE, take, 'recipes/M6/rift_lift.py', 'The kept music, clearer and deeper: is it still as dark, and does the cello stand freer in the middle?',
                    {'SEAM CHANGE': 'the wind is drawn in up to the seam, and the loop begins with a hit and the first call: the floor that opens, as meant'})
