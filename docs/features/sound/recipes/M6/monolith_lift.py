"""The Monolith's fight, lifted: the shipped track (`monolith.py`) with every tune, riff, bar and the bass that grows by sixteenths as they are, under a new low end,
a new groove and a second plane of sound behind it. The owner wants it to pulse, with a bass line that rolls, crystal clear, as dark night full-on is at its best,
with the depth of forest psytrance.

WHAT WAS MEASURED IN THE SHIPPED LOOPS, and what is done about it
  Between two notes of the bass its level fell by only 5 to 8 dB: they ran into each other. Now a note closes before the next begins (`made.roller`).
  The kick had hardly anything over 4 kHz and rang on under the first note of the bass. Now it clicks, lands at once and is gone (`made.punch`).
  All over 1 kHz lay 22 to 31 dB under the whole, and nearly in the middle. Now the hats are open, the bass has a bite, and both have two sides.
  The cellos and the acid line stood still while the pad pumped. Now all but the kick and the bass step aside for the kick.

WHERE IT COMES FROM. Guides to the style (myloops.net, psytrance-blueprint.com, psytranceguide.com, melodigging.com, the KVR forum's threads on basslines and dark FM leads; read on
2026-12-29) agree on: a kick on every beat and short, equal bass notes between, each begun at the same point of its wave and over before the
next; a filter that snaps shut in some 40 ms; the low end in the middle and clean, only what lies over it driven; the kick's tail out of the bass's way; a change every four to
eight bars. Night full-on: short, twisted phrases in minor, driving bass and lead in front, small things round them. Forest: calls and swarms from all sides, few breaks.

THE TWO, which share all but their last parts. The owner chose the first: `python -m recipes.M6.monolith_night` cuts it into the game's stems.
  1  night    a twisted lead calls and answers in sixteenths, the acid line stands in front
  2  forest   no lead: rough voices call each other through the dark, a swarm grows, wood knocks; the acid line stands a step back
"""

from dataclasses import replace

import numpy as np

from recipes.M5.night_sketches import drum, echo
from recipes.M6 import monolith as shipped
from recipes.M6.monolith import BREAKS, BROKEN, FALLS, OPEN, OPENS, PASS, PHASES, WHOLE, BARS, G, beat, each_pass, passes
from recipes.M6.monolith_dark import Aside, everywhere
from recipes.M6.monolith_sketches import FOUR, pumped, riffs
from recipes.music import instruments as made
from recipes.music.notation import Note, pitch
from recipes.music.review import report
from recipes.music.score import Part, asked, enter, pcm, render

LOUDNESS = shipped.LOUDNESS
WAS = {part.name: part for part in shipped.PARTS}


def ducks(deep):
    """The gain of what steps aside for each kick."""
    gains = [pumped(*span, deep) for span in PHASES]
    return lambda beats: np.minimum.reduce([gain(beats) for gain in gains])


# ---------------------------------------------------------------- the bass
STEP = {'0': 0, '1': 1, '2': 2, '3': 3, '6': 6, '7': 7, 'a': 10, 'c': 12}
"""Half steps over the root of the bar."""
LINE = {
    WHOLE: ['..0. ..0. ..0. ..0.', '..0. ..0. ..0. ..0.', '..0. ..0. ..0. ..0.', '..0. ..0. ..0. ..c.', '..0. ..0. ..0. ..0.', '..0. ..0. ..0. ..0.', '..0. ..0. ..0. ..0.', '..0. ..0. ..3. ..1.',
            '..0. ..0. ..0. ..0.', '..0. ..0. ..0. ..0.', '..0. ..0. ..0. ..0.', '..0. ..0. ..0. ..c.', '..0. ..0. ..0. ..0.', '..0. ..0. ..0. ..0.', '..0. ..0. ..0. ..c.', '..0. ..c. ..3. ..1.'],
    BROKEN: ['..00 ..00 ..00 ..00', '..00 ..00 ..00 ..0c', '..00 ..00 ..00 ..00', '..00 ..0c ..00 ..31', '..00 ..00 ..00 ..00', '..00 ..0c ..03 ..31', '..00 ..00 ..00 ..0c', '..00 ..0c ..77 ..c7',
             '..00 ..00 ..00 ..00', '..00 ..00 ..00 ..0c', '..00 ..00 ..00 ..00', '..00 ..0c ..00 ..31', '..00 ..00 ..0c ..00', '..00 ..0c ..03 ..31', '..00 ..0c ..00 ..0c', '..0c ..07 ..77 ..c7'],
    OPEN: ['.000 .000 .000 .000', '.000 .000 .000 .00c', '.000 .000 .000 .000', '.000 .00c .003 .331', '.000 .000 .000 .00c', '.000 .00c .000 .c77', '.000 .000 .000 .000', '.000 .0c0 .331 .110',
           '.000 .000 .000 .00c', '.000 .00c .000 .023', '.000 .000 .000 .00c', '.000 .00c .007 .c7c', '.000 .000 .000 .000', '.000 .00c .000 .0c0', '.000 .000 .00c .00c', '.00c .031 .c0a .67a'],
}
LOUD = {WHOLE: 0.84, BROKEN: 0.78, OPEN: 0.78}


def bass_notes():
    """Within a beat each sixteenth is a little louder than the one before, so that the line leans into the next kick."""
    notes = []
    for span, bars in LINE.items():
        for a in passes(span):
            for bar, written in enumerate(bars, a):
                for i, c in enumerate(written.replace(' ', '')):
                    if c != '.':
                        notes.append(Note(beat(bar) + i / 4, 0.25 * 0.93, G.low[bar][0] + STEP[c], LOUD[span] * (0.9, 0.93, 1, 1.07)[i % 4]))
    return notes


BASS = bass_notes()
OPENING = each_pass(((WHOLE, ((0, 0.05), (8, 0.2), (15.9, 0.35))), (BROKEN, ((0, 0.25), (4, 0.4), (8, 0.3), (15.9, 0.65))), (OPEN, ((0, 0.45), (4, 0.7), (8, 0.55), (12, 0.8), (15.9, 1)))))
opens = lambda beats: np.interp(beats / 4 + 1, *zip(*OPENING))
TALK = (0.1, 0.35, 0.7, 0.5, 0.1, 0.8, 0.4, 0.95, 0.1, 0.3, 0.9, 0.55, 0.1, 0.65, 0.25, 1.0)


# ---------------------------------------------------------------- the groove


def hand(first, last, steps):
    """A closed hat's four sixteenths of each beat: `x` loud, `-` soft."""
    return [Note(beat(bar) + i / 4, 0.25, 60, {'x': 0.4, '-': 0.225}[steps[i % 4]]) for bar in range(first, last + 1) for i in range(16) if steps[i % 4] != '.']


def grooves():
    on, kick, high, hide = G.steps, drum('A1', BARS), drum('D3', BARS), drum('D2', BARS)
    roll = lambda bar: [Note(beat(bar) + 2 + s, 0.25, pitch('A1'), v) for s, v in ((0, 0.5), (0.5, 0.55), (1, 0.6), (1.25, 0.64), (1.5, 0.68))]
    kicks = roll(4) + on(39, 39, ['0... .... 0... ....'], kick, velocity=0.55) + roll(40) + on(75, 75, ['0... .... 0... ....'], kick, velocity=0.55) + on(76, 76, ['0... 0... .... ....'], kick, velocity=0.55) + roll(76)
    opened, left, right, snares, hides, fills, crashes, winds = [], [], [], [], [], [], [], []
    for span in PHASES:
        for a in passes(span):
            half, z = a + 8, a + PASS - 1
            kicks += on(a, z - 1, FOUR, kick, velocity=0.74) + on(z, z, shipped.LAST_KICK_OUT, kick, velocity=0.74)
            loud = {WHOLE: 0.5, BROKEN: 0.62, OPEN: 0.7}[span]
            opened += on(a if span != WHOLE else a + 4, z, ['..a. ..a. ..a. ..a.'], high, velocity=loud)
            if span != WHOLE:
                # Soft on the kick and before the open hat, loud with it and after it: that leans into the next beat.
                left += hand(a, z, '-.x.')
                right += hand(a, z, '.-.x')
                snares += on(a, z - 1, ['.... a... .... a...'], high, velocity=loud) + on(z, z, ['.... a... .... a.00'], high, velocity=loud)
            from_bar = {WHOLE: half, BROKEN: a, OPEN: a}[span]
            hides += on(from_bar, z, ['...1 ..0. .1.. ..0.', '...1 ..0. .1.0 .2..', '...1 ..0. .1.. ..0.', '.2.1 ..0. .1.0 .21.'], hide, velocity=0.42 if span == WHOLE else 0.55)
            # A fill in triplets as the pass comes to its end, over the beat the kick leaves out, and a short one in its middle.
            fills += [Note(beat(z) + 3 + i / 6, 0.15, pitch(p), 0.5 + 0.07 * i) for i, p in enumerate(('D3', 'D3', 'A2', 'A2', 'F2', 'D2'))]
            fills += [Note(beat(half - 1) + 3.5 + i / 6, 0.15, pitch(p), 0.55 + 0.08 * i) for i, p in enumerate(('A2', 'F2', 'D2'))]
            crashes += [Note(beat(a), 4, 60, {WHOLE: 0.6, BROKEN: 0.78, OPEN: 0.92}[span]), Note(beat(half), 4, 60, 0.55)]
            winds += [Note(beat(half) - 4, 4, 60, 0.45), Note(beat(z), 4, 60, 0.6)]
    # The game turns on a beat, where the kick of the phase it leaves is cut off: a crash stands over that.
    crashes += [Note(beat(BREAKS[0]), 4, 60, 0.7), Note(beat(OPENS[0]), 4, 60, 0.85)]
    begin = [(5, 0.9), (41, 0.9), (77, 1)]
    return [
        Part('kick', 'fight', made.punch(), sorted(kicks, key=lambda n: n.start), -17.7, space=None, tone={'highpass': 28}, pitched=False),
        Part('open hat', 'fight', made.hat(ms=105, low=5600, high=12500), opened, -28.3, pan=0.1, space=-17, pitched=False),
        Part('left hat', 'fight', made.hat(ms=26, low=7200, high=15000), left, -34, pan=-0.5, space=-18, pitched=False),
        Part('right hat', 'fight', made.hat(ms=21, low=8200, high=15500), right, -36, pan=0.5, space=-18, pitched=False),
        Part('clap', 'fight', made.seeds(low=500, high=3600, ms=85), snares, -28, space=-9, pitched=False),
        Part('snare', 'fight', made.hat(ms=95, low=1700, high=9500), snares, -30, pan=-0.05, space=-10, pitched=False),
        Part('hides', 'fight', made.skin(ring=0.17, glide=0.3, slap=0.55, slap_hz=(400, 2600)), hides, -31, pan=-0.38, space=-11, tone={'highpass': 150}, pitched=False),
        Part('fills', 'fight', made.skin(ring=0.24, glide=0.35, slap=0.6, slap_hz=(400, 3000)), fills, -31, pan=0.3, space=-8, tone={'highpass': 110}, pitched=False),
        Part('dark crash', 'fight', made.hat(ms=1900, low=1700, high=11000), crashes, -32.5, space=-7, pitched=False),
        Part('wind', 'fight', made.sweep(500, 7500, hollow=0.8), winds, -36, space=-9, pitched=False),
        Part('begins', 'fight', made.boom(ring=1.5, drop=2.2, knock=0.2), [Note(beat(b), 4, pitch('D1'), v) for b, v in begin], -34, space=-14, tone={'highpass': 28}, pitched=False),
        WAS['riser'], WAS['deep hit'], WAS['floor falls in'],
    ]


# ---------------------------------------------------------------- what leads over to a drop: the acid line runs up under the end of each melody
RUN_UP = {'u': "D2 D2 D2' D2 D2 D2 D2' D2 D2 D2 Eb2' D2 D2 Eb2 F2' Eb2", 'v': "D2' D2 Eb2 D2 F2' D2 Eb2 D2 A2' D2 Bb2 A2 C3' Bb2 D3' Eb3"}
RUNS = [n for turn in (BREAKS, OPENS) for n in riffs(turn[1] - 1, 'u v', RUN_UP, 0.5)]
KNOB = ((1, 0.1), (39, 0.02), (40.95, 0.75), (75, 0.02), (76.95, 0.9))


def acid(level):
    """The shipped line, note for note, brighter and in front of the cellos, and stepping aside for the kick."""
    was = WAS['grinding acid'].voice
    inner = made.Acid(sorted((*[k for k in each_pass(((WHOLE, ((0, 0.1),)), (BROKEN, ((0, 0.16), (8, 0.34), (15, 0.62))), (OPEN, ((0, 0.45), (8, 0.68), (15, 0.95)))))], *KNOB[1:])), shut=130, wide=2300, q=10.5, beats=0.75, wet=0.3, drive=2.5,
                      decibels=sorted((*was.decibels, (38.9, -7), (40.9, -7), (74.9, -5.5), (76.9, -5.5))))
    return replace(WAS['grinding acid'], voice=made.Ducked(inner, ducks(0.42)), notes=sorted(WAS['grinding acid'].notes + RUNS, key=lambda n: n.start), level=level, space=-14, tone={'highpass': 190, 'lowpass': 8500})


def cellos():
    drive = WAS['driving cellos']
    return [WAS['cello'], WAS['low cellos'], replace(drive, voice=Aside(41, 48, drive.voice.curve, wet=0, deep=0.35, spans=PHASES), level=-21.5, space=-15, tone={'highpass': 125, 'shelves': ((1100, 4),)})]


SHARED = [
    *grooves(), *cellos(),
    Part('bass', 'fight', made.roller(), BASS, -16.7, space=None, tone={'highpass': 26}, figure=True),
    Part('bass bite', 'fight', made.bite(opens, TALK), [replace(n, pitch=n.pitch + 12) for n in BASS], -28.5, space=None, tone={'highpass': 330}, figure=True, doubles=('bass',)),
    replace(WAS['throat'], voice=made.shaped(everywhere(made.overtones(rounds=22, low=4, high=12, without=(5, 10, 11, 13, 15)), 0.7, PHASES), shipped.until_the_end), tone={'highpass': 140}),
    replace(WAS['dark pad'], voice=everywhere(made.pad(bright=900, attack=0.8, release=1.6, cents=12, drift=0.8), 0.8, PHASES), level=-31, tone={'highpass': 240}),
    replace(WAS['dark stab'], voice=made.pulse(shut=300, wide=2600, close_ms=110, release=0.1, cents=13), tone={'highpass': 220}),
]

# ---------------------------------------------------------------- night
CALL = {
    'a': "D4' . D4 Eb4' . D4 . A3' . . Bb3 A3 . F3' . .", 'b': ". . D4' . Eb4 D4' . C4 . A3' . Bb3 . . A3' .", 'c': "D4' . D4 F4' . Eb4 . D4' . . Ab3 A3' . C4 Bb3' .",
    'E': "Eb4' . Eb4 F4' . Eb4 . Bb3' . . C4 Bb3 . G3' . .", 'C': "C4' . C4 D4' . C4 . G3' . . Bb3 G3 . Eb3' . .", 'z': "D4' D4 Eb4' D4 F4' Eb4 D4' C4 A3' Bb3 A3' F3 Eb3' F3 Eb3' D3",
}
ANSWERS = {
    'left': {WHOLE: '. . . a . . . b . . . a . . b .', BROKEN: '. a . b . . . . . a . b . c . .', OPEN: 'a . b . E . a . C . E . a . a z'},
    'right': {OPEN: '. a . c . E . b . C . E . c . .'},
}
"""Which call stands in which bar. A phase may last only some seven bars, so each has its first call by its second bar, the first phase by its fourth."""
FAR = {WHOLE: 0.33, BROKEN: 0.42, OPEN: 0.6}


def lead(side):
    notes = [n for span, names in ANSWERS[side].items() for a in passes(span) for n in riffs(a, names, CALL, FAR[span])]
    return sorted(echo(notes, BARS, later=(0, 0.75, 1.5, 2.25), loud=(1, 0.42, 0.22, 0.1)), key=lambda n: n.start)


NIGHT = [
    *SHARED, acid(-23.8), WAS['beast'],
    Part('lead calls', 'fight', made.shaped(made.growl(ratio=2, index=4.5, ms=150, bend=-0.4, drive=2.0), ducks(0.4)), lead('left'), -25, pan=-0.35, space=-10, tone={'highpass': 260, 'lowpass': 7000}, figure=True),
    Part('lead answers', 'fight', made.shaped(made.growl(ratio=3, index=3.2, ms=120, bend=-0.6, drive=2.0), ducks(0.4)), lead('right'), -26.5, pan=0.4, space=-10, tone={'highpass': 260, 'lowpass': 7000}, figure=True),
]

# ---------------------------------------------------------------- forest
WILD = {b: [pitch(p) for p in ('D3', 'Eb3', 'F3', 'Ab3', 'A3', 'Bb3', 'D4', 'Eb4')] for b in range(1, BARS + 1)}
SWARMS = ['0.10 .2.1 0.31 .1.4', '.1.0 2.01 .3.1 0.15', '0.10 .4.1 0.13 .1.6', '.1.5 2.41 .3.6 4137']


def wild(written, spans, loud, later=(0, 0.75, 1.5), fade=(1, 0.45, 0.22)):
    return sorted(echo([replace(n, velocity=n.velocity * v) for a, b, v in spans for n in G.steps(a, b, written, WILD, velocity=loud)], BARS, later=later, loud=fade), key=lambda n: n.start)


def of_each(span, first, last, loud):
    return [(a + first, a + last, loud) for a in passes(span)]


FOREST = [
    *SHARED, acid(-25.5), WAS['beast'],
    Part('calls from the left', 'fight', made.shaped(made.growl(ratio=1.41, index=6, ms=150, bend=-3, drive=2.0), ducks(0.4)), wild(['.... .... .0.. ....', '.... .... .... ....', '.... ..3. .1.. ....', '.... .... .... ....'], of_each(WHOLE, 2, 15, 0.55) + of_each(BROKEN, 0, 15, 0.8) + of_each(OPEN, 0, 15, 1), 0.62),
         -28, pan=-0.75, space=-7, tone={'highpass': 220, 'lowpass': 7000}, pitched=False),
    Part('calls from the right', 'fight', made.shaped(made.growl(ratio=2.76, index=4.5, ms=110, bend=-9, drive=2.0), ducks(0.4)), wild(['.... .... .... ....', '.... .... ..4. 2...', '.... .... .... ....', '...6 .... .4.. ..1.'], of_each(WHOLE, 2, 15, 0.55) + of_each(BROKEN, 0, 15, 0.8) + of_each(OPEN, 0, 15, 1), 0.62),
         -29, pan=0.75, space=-7, tone={'highpass': 260, 'lowpass': 8000}, pitched=False),
    Part('swarm', 'fight', made.shaped(made.growl(ratio=0.5, index=7, ms=62, bend=-1, drive=2.0), ducks(0.5)), wild(SWARMS, of_each(BROKEN, 12, 15, 0.7) + of_each(OPEN, 4, 7, 0.75) + of_each(OPEN, 8, 15, 1), 0.55, later=(0, 0.75), fade=(1, 0.35)),
         -28, pan=0.22, space=-12, tone={'highpass': 300, 'lowpass': 7500}, pitched=False),
    Part('wood', 'fight', made.struck((1, 2.57, 4.9), (0.6, 0.5, 0.3), 0.06, mallet=0.8, mallet_hz=(700, 3600)), sorted(echo([n for span in (BROKEN, OPEN) for n in G.steps(*span, ['.... ..0. ...0 ....', '.0.. .... ..0. ...0'], drum('D4', BARS), velocity=0.6)], BARS, later=(0, 0.75), loud=(1, 0.4)), key=lambda n: n.start),
         -33, pan=0.45, space=-9, tone={'highpass': 300}, pitched=False),
    Part('creaks far off', 'fight', made.growl(ratio=1.41, index=3.5, bend=-3, wobble=1), [Note(beat(a + at), 6, pitch(p), v) for span, loud in ((WHOLE, 0.6), (BROKEN, 0.8), (OPEN, 0.9)) for a in passes(span) for at, p, v in ((3, 'D2', loud), (10, 'A2', loud))],
         -33, pan=-0.3, space=-2, tone={'highpass': 160, 'lowpass': 2600}, pitched=False),
]


def same_tune(score):
    """The cellos have the shipped notes, all of them and nothing else, and the acid line has all of its own."""
    now = {part.name: part.notes for part in score.parts}
    return all(now[name] == WAS[name].notes for name in ('cello', 'low cellos', 'driving cellos')) and set(WAS['grinding acid'].notes) <= set(now['grinding acid'])


def lifted(number, parts):
    return replace(shipped.FIGHT, id=f'mus.monolith.lift.{number}', parts=parts, space={'seconds': 2.4, 'dark_hz': 2000}, seed=9880, claims=[*shipped.CLAIMS, ('the tune is the shipped one, note for note', same_tune)])


SCORES = {'night': lifted(1, NIGHT), 'forest': lifted(2, FOREST)}
LISTEN_FOR = {'night': 'A twisted lead calls and answers, the acid in front.', 'forest': 'No lead: rough calls from both sides, a swarm, wood; the acid a step back.'}

if __name__ == '__main__':
    take = asked('M6')
    for key, score in SCORES.items():
        report(score)
        if take:
            whole = render(score)[0]['fight']
            # A whole fight as the game joins it, each phase once.
            sound = np.concatenate([shipped.stem(whole, name) for name in shipped.STEMS])
            take.save({f'{score.id}.fight.wav': pcm(sound, [score.seed, 0])}, score.clock.rate)
            enter(take, score, f'{score.id}.fight', {'category': 'music', 'set': score.id, 'stem': 'fight', 'bars': len(sound) // score.clock.beat // 4, 'bpm': score.clock.bpm, 'key': score.key, 'source': 'recipes/M6/monolith_lift.py',
                  'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)', 'listen_for': LISTEN_FOR[key], 'kind': 'one-shot', 'heard': 'r'})
