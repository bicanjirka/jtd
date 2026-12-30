"""The Storm Ridge's music, lifted: `ridge_c2.py` note for note, clearer and deeper. The owner likes it as it is, calm, with much cello, so nothing beats here.

WHAT WAS MEASURED IN THE SHIPPED LOOP, and what is done about it
  Three parts shared the range from 45 to 160 Hz: the floor, the cello section and the plucked string. Now the floor leads
  under 90 Hz, and the other two keep only their own lowest notes there.
  The section lay thick under the solo between 160 and 800 Hz. Now it is nearly a decibel thinner there.
  Between 2 and 5 kHz the loop lay 20 dB under the whole for its first 24 bars. Now both solo cellos and the plucked string are brighter there.
  Everything stood at much the same distance. Now the solo is near and nearly dry, the second cello and the plucked string sit farther to the right, their echoes cross, and the pad is far.
"""

from recipes.M1 import ridge_c2 as shipped
from recipes.music.lift import dip, echoed, lifted, publish_bed
from recipes.music.review import report
from recipes.music.score import asked

WAS = {part.name: part for part in shipped.PARTS}
CHANGES = {
    'solo cello': dict(level=-24.4, space=-11.5, tone={'highpass': 62, 'shelves': ((1800, 2.5),)}),
    'second cello': dict(voice=echoed(WAS['second cello'], 1.5, 0.3), pan=0.42, space=-6, level=-28.3, tone={'highpass': 100, 'shelves': ((1800, 1.5),)}),
    'cello section': dict(pan=0.0, space=-7, tone={'highpass': 70, 'shelves': dip(240, 900, 2.5)}),
    'pad': dict(space=-4, tone={'highpass': 210}),
    'floor': dict(level=-34, tone={'highpass': 30}),
    'plucked': dict(level=-33, voice=echoed(WAS['plucked'], 1.5, 0.22, 3), pan=0.34, space=-9, tone={'highpass': 60, 'shelves': ((1500, 3),)}),
    'glass': dict(pan=-0.5, level=-40),
}
SCORE = lifted(shipped.SCORE, CHANGES, master={'highpass': 24, 'shelves': ((3000, 1.5),)})

if __name__ == '__main__':
    take = asked('M1')
    report(SCORE)
    if take:
        publish_bed(SCORE, take, 'recipes/M1/ridge_lift.py', 'The kept music, clearer and deeper: is it still as calm, and is the cello nearer or only louder?')
