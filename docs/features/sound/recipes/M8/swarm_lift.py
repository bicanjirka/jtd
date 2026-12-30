"""The Swarm's music, lifted: `resin` of `swarm_sketches.py` note for note, clearer and deeper. It stays organic, liquid as honey, with nothing in it that clicks.

WHAT WAS MEASURED IN THE SHIPPED LOOP, and what is done about it
  The rolling bass left only some 20 ms of silence between two of its notes. Now each is a little shorter, but no more than that: the line is to flow.
  In the sixteen bars that have a beat, wings, pad, bows and voices stood still while the kick and the bass moved. Now they step aside for the kick, and the flute and the lumps by a little.
  Wings and pad lay in the same range as the flute's low notes. Now the flute is nearer and brighter than they are.
  Hardly anything lay over 2 kHz. Now the flute and the bows are brighter there.
"""

from recipes.M8 import swarm_sketches as sketched
from recipes.music.lift import dip, lifted, publish_bed, shortened
from recipes.music.review import report
from recipes.music.score import asked, aside

PARTS = {part.name: part for part in sketched.SCORES['resin'].parts}
KICKS = PARTS['kick'].notes
BEATS = 48 * 4


def aside_by(deep):
    return aside(KICKS, deep, back=0.3, beats=BEATS)


CHANGES = {
    'rolling bass': dict(notes=shortened(PARTS['rolling bass'].notes, 0.88), space=None, level=-28.4, tone={'highpass': 32}),
    'wings': dict(space=-6, tone={'highpass': 118, 'lowpass': 3400, 'shelves': dip(260, 900, 2)}, gain=aside_by(0.4)),
    'trembling bows': dict(pan=0.4, tone={'highpass': 230, 'lowpass': 5500}, gain=aside_by(0.4)),
    'pad': dict(space=-5, tone={'highpass': 200, 'shelves': dip(300, 900, 2)}, gain=aside_by(0.5)),
    'flute': dict(level=-26, space=-9, tone={'highpass': 180, 'lowpass': 6500, 'shelves': ((1300, 2),)}, gain=aside_by(0.12)),
    'voices': dict(pan=-0.3, space=-3, tone={'highpass': 190, 'lowpass': 3800}, gain=aside_by(0.4)),
    'kick': dict(tone={'highpass': 32}),
    'amber lumps': dict(pan=-0.35, tone={'highpass': 200, 'lowpass': 4200}, gain=aside_by(0.25)),
}
SCORE = lifted(sketched.SCORES['resin'], CHANGES, master={'highpass': 26, 'shelves': ((2500, 1.5),)})

if __name__ == '__main__':
    take = asked('M8')
    report(SCORE)
    if take:
        publish_bed(SCORE, take, 'recipes/M8/swarm_lift.py', 'The kept music, clearer and deeper: is it still as soft and liquid, and does the flute stand freer?')
