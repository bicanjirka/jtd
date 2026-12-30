"""The Keeper's three states, lifted: `keeper.py` note for note, clearer and with a pulse. It stays what the owner chose: the slow song over a low pulse, a techno beat of 120 BPM under his stand,
and the song turned over at the last; the stand is as loud as the walk, the last 2 dB louder.

WHAT WAS MEASURED IN THE SHIPPED LOOPS, and what is done about it
  In the last state a big drum had a third of its power at 20 to 40 Hz, which a small speaker does not play. Now 8% of it lies there; and it falls 2 ms later, or its
  filter would turn it against the low pulse.
  In the stand the level of the bass fell by only 4 to 5 dB between two notes. Now it is some 10 dB, no more, since the owner likes it to roll, and all but
  the kick, the clap and the hats makes room for the kick.
  The low cello, the driving cellos and the stab lay on the near cello, as the voices and the high cellos lay on the tune of the last. Now they leave it the range from 0.4 to 1.5 kHz, or stand
  at the sides, and the tune is in the middle and nearer.
  The kick and the low pulse landed on each other and made the highest samples of the walk. Now the pulse begins under the kick and comes up after it, and the peak is 1.4 dB lower.
  The turning figure stood still. Now its echoes cross from side to side in the beat of its state, and in each state a layer or two comes forward through every eight bars.
"""

from recipes.M3 import keeper as shipped
from recipes.music import instruments as made
from recipes.music.lift import LICENCE, along, dip, lifted, shortened, together
from recipes.music.review import report
from recipes.music.score import aside, asked, publish

MASTER = {'highpass': 26, 'shelves': ((1200, 1.8),)}
STATES = {'walk': shipped.FIRST, 'stand': shipped.STOOD, 'turned': shipped.LAST}


def hits(state, *names):
    return [n for part in STATES[state].parts if part.name in names for n in part.notes]


def steps_back(state, back, *drums):
    """How a part of that state steps aside for its drums, by the depth it is given."""
    struck = hits(state, *drums)
    return lambda deep: aside(struck, deep, back=back, beats=shipped.BEATS)


def figure(beats, wet):
    """The turning figure with echoes that cross from side to side in the state's own tempo."""
    return made.echoing(made.plucked(ring=1.6, bright=1700, damp=0.4), beats=beats, times=4, keep=0.5, wet=wet)


FOR_WALK = steps_back('walk', 0.3, 'kick')
FOR_STAND = steps_back('stand', 0.16, 'floor kick')
FOR_TURNED = steps_back('turned', 0.3, 'turned kick', 'turned beat')

GROWS = along((1, -1.5), (8, 0.5), (9, -0.5), (16, 1.5), (17, -1.5))
"""How a layer comes forward in each eight bars, further in the second, and is back where it was at the seam."""
BREATHES = along((1, 0), (4, -2), (8, 1), (12, -2), (16, 1), (17, 0))
"""How the glass of the walk and the voices of the last go away and come back."""


def shorter(name, by):
    """The notes of a bass of the stand, with a little air before the next begins."""
    return shortened(hits('stand', name), by)


WALK = {
    'cello': dict(level=-23, pan=0.05, space=-6.5, tone={'highpass': 100, 'shelves': ((1400, 1.5),)}),
    'pad': dict(level=-26.8, tone={'highpass': 135, 'shelves': dip(330, 1300, 2)}, gain=FOR_WALK(0.45)),
    'rubbed glass': dict(pan=-0.45, space=-4, gain=BREATHES),
    'turning figure': dict(voice=figure(0.75, 0.3), level=-28.8, pan=-0.35, space=-9, tone={'highpass': 200, 'lowpass': 3500}, gain=together(FOR_WALK(0.2), GROWS)),
    'low pulse': dict(gain=aside(hits('walk', 'kick'), 0.3, back=0.1, beats=shipped.BEATS)),
    'clap of sand': dict(level=-32.8, space=-10),
}
STAND = {
    'cello': dict(level=-25.5, pan=0.25, space=-3, tone={'highpass': 110, 'shelves': dip(400, 1500, 3)}, gain=FOR_STAND(0.5)),
    'pad': dict(level=-28, tone={'highpass': 150, 'shelves': dip(330, 1300, 2)}, gain=FOR_STAND(0.75)),
    'rubbed glass': dict(pan=-0.45, space=-4, gain=FOR_STAND(0.5)),
    'turning figure': dict(voice=figure(2 / 3, 0.35), level=-29, pan=-0.45, space=-9, tone={'highpass': 220}, gain=FOR_STAND(0.45)),
    'floor kick': dict(voice=made.boom(ring=0.3, drop=2.2, knock=1.0), level=-19.9),
    'rumble': dict(voice=made.pulse(shut=95, wide=120, close_ms=60, release=0.05, cents=2), notes=shorter('rumble', 0.95), level=-25.4, gain=FOR_STAND(0.8)),
    'biting bass': dict(voice=made.pulse(shut=240, wide=3400, close_ms=75, release=0.03, cents=5), notes=shorter('biting bass', 0.92), tone={'highpass': 95, 'shelves': ((1200, 2),)},
                        gain=together(FOR_STAND(0.4), GROWS)),
    'open hat': dict(level=-31, gain=GROWS),
    'shut hat': dict(level=-36, pan=-0.35),
    'stab': dict(level=-30, pan=0.5, tone={'highpass': 260, 'shelves': dip(600, 1500, 2)}, gain=FOR_STAND(0.4)),
    'driving cellos': dict(level=-25.3, pan=0.42, tone={'highpass': 130, 'shelves': (*dip(420, 1500, 3), (2200, 2))}, gain=FOR_STAND(0.45)),
    'near cello': dict(level=-20.2, pan=-0.05, space=-12, tone={'highpass': 150, 'shelves': ((1500, 3),)}, gain=FOR_STAND(0.12)),
    'stasis': dict(gain=FOR_STAND(0.4)),
}
TURNED = {
    'turned cello': dict(level=-21.8, pan=0.03, space=-7, tone={'highpass': 100, 'shelves': ((1100, 3),)}),
    'turned high cellos': dict(level=-26.5, pan=-0.35, space=-5, tone={'highpass': 220, 'shelves': ((1300, -0.5),)}),
    'turned pad': dict(tone={'highpass': 140, 'shelves': dip(330, 1300, 2)}, gain=FOR_TURNED(0.5)),
    'turned voices': dict(level=-26.5, pan=0.2, tone={'highpass': 200, 'lowpass': 5000, 'shelves': dip(420, 1300, 2)}, gain=together(FOR_TURNED(0.35), BREATHES)),
    'turned glass': dict(pan=-0.45),
    'turned figure': dict(voice=figure(0.75, 0.32), level=-28.6, pan=-0.35, space=-9, tone={'highpass': 200}, gain=FOR_TURNED(0.4)),
    'turned second figure': dict(level=-30.5, pan=0.45, tone={'highpass': 220}, gain=together(FOR_TURNED(0.3), GROWS)),
    'turned low pulse': dict(level=-24.6, gain=aside(hits('turned', 'turned kick', 'turned beat'), 0.45, back=0.1, beats=shipped.BEATS)),
    'turned beat': dict(level=-25.5, lean_ms=2, tone={'highpass': 80, 'shelves': ((65, 9), (95, -7.5), (900, 7))}),
    'turned clap': dict(level=-32),
    'turned sand': dict(level=-34),
}
SCORES = {key: lifted(STATES[key], changes, master=MASTER) for key, changes in (('walk', WALK), ('stand', STAND), ('turned', TURNED))}
LISTEN_FOR = {
    'walk': 'The walk as you chose it, clearer: is the cello still far off, and easier to follow?',
    'stand': 'The techno beat, its bass rolling a little lighter. Is it still as intense, and no louder than the walk?',
    'turned': 'The last state without its lowest rumble. Does it still weigh as much, and is the tune easier to follow?',
}

if __name__ == '__main__':
    take = asked('M3')
    for key, score in SCORES.items():
        report(score)
        if take:
            publish(score, take, {key: {'category': 'music', 'source': 'recipes/M3/keeper_lift.py', 'licence': LICENCE, 'listen_for': LISTEN_FOR[key]}}, mixes=[])
