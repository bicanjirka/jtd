"""The Siege's music, lifted: `hearth` of `siege_sketches.py` note for note, clearer. It stays a tavern: plucked, blown and rubbed instruments and hides, no cello, no pad, nothing electronic.

WHAT WAS MEASURED IN THE SHIPPED LOOP, and what is done about it
  With the room full, in bars 21 to 36, the recorder that sings the tune stood no more than even with all the rest: the fiddle's second voice and the lute covered it. Now both step
  back while it sings, and the fiddle comes forward again where the tune is its own. The recorder grows as the room fills, or the room would come in without a step.
  The small drum rang on into the plucked bass. Now it is shorter, with more slap to its stroke, and the bass has the range under 100 Hz alone, but for the drum's own stroke.
  The players sat close together in the middle. Now the recorder is near, and the others sit round it.
"""

from recipes.M8 import siege_sketches as sketched
from recipes.music import instruments as made
from recipes.music.lift import along, dip, lifted, publish_bed
from recipes.music.review import report
from recipes.music.score import asked

FULL = (21, 36)
CHANGES = {
    'lute': dict(pan=-0.36, tone={'highpass': 95, 'shelves': dip(330, 1000, 2)}, gain=along((1, 0), (FULL[0], 0), (FULL[0] + 0.5, -2), (FULL[1], -2), (FULL[1] + 1, 0), (49, 0))),
    'lute alone': dict(tone={'highpass': 42, 'shelves': ((1800, 2),)}),
    'recorder': dict(level=-23.6, pan=0.05, space=-11, tone={'highpass': 200, 'lowpass': 8000}, gain=along((1, -1.5), (19.5, -1.5), (20.5, 0), (49, 0))),
    'fiddle': dict(level=-27.9, pan=0.4, tone={'highpass': 170, 'lowpass': 6500}, gain=along((1, -1.5), (20.75, -1.5), (21, -4.5), (36.75, -4.5), (37, -1.5), (49, -1.5))),
    'hurdy-gurdy': dict(pan=-0.12, space=-6, tone={'highpass': 160, 'lowpass': 3200}),
    'plucked bass': dict(level=-27.2, tone={'highpass': 38, 'shelves': ((500, 2),)}),
    'small drum': dict(level=-33, voice=made.skin(ring=0.22, slap=0.6), tone={'highpass': 85}),
    'tambourine': dict(pan=0.5, tone={'lowpass': 11000}),
    'mandolin': dict(pan=-0.55, tone={'highpass': 220}),
}
SCORE = lifted(sketched.SCORES['hearth'], CHANGES, master={'highpass': 30, 'shelves': ((3500, 1.5),)})

if __name__ == '__main__':
    take = asked('M8')
    report(SCORE)
    if take:
        publish_bed(SCORE, take, 'recipes/M8/siege_lift.py', 'The kept music, clearer: is the tune easier to follow while all play, and is it still one room?')
