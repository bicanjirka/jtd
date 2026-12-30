"""The Grandmaster's fight, lifted: `grandmaster.py` note for note, bar for bar and file for file. It stays a cold, slow techno that calculates: the king a dark acid line, a cello far off, each
Knight a track that goes round in its own number of steps.

WHAT WAS MEASURED IN THE SHIPPED FILES, as the game sums them, and what is done about it
  He is never heard beside the Knights he sent: he is off the board until the last of them has ended. The fullest state is therefore the last phase with five Knights and without him, at
  -16.9 LUFS, over the scale of MUSIC.md. Now it is about -17.8, and what a Knight adds when he joins, and the steps from phase to phase, are kept as near as that allows.
  The tracks never fall in step: a few beats of a long fight, against four guards or five he sent, reach -0.6 dBTP, which the game's own master, 6 dB down, has room for.
  The tracks lay over each other in range. Now each has a place from left to right, a highpass, a brightness and an echo of its own, on the other side and back, late by a number of its own steps, so
  that the first falls where he mostly rests.
  Without Knights all over 300 Hz stood in the middle, the sides 14 dB under it, and it was dull. Now the acid and the hats have two sides and are more open.
  Nothing stepped aside for the kick. Now the acid, the cello, the hats, the pad and the Knights do.
  The acid stood where the cello is. Now it gives way between 250 and 900 Hz, and a highpass takes 1 to 3 dB from its lowest notes.
"""

from concurrent.futures import ProcessPoolExecutor
from dataclasses import replace

import numpy as np

from recipes.M9 import grandmaster as shipped
from recipes.M9.grandmaster import KNIGHTS, LEADS, LISTEN_FOR, LOOPS, ONCE, beat, length_of, loop, once, pass_of, passes
from recipes.music import circle
from recipes.music import instruments as made
from recipes.music.lift import LICENCE, dip, lifted
from recipes.music.notation import Note
from recipes.music.review import report
from recipes.music.score import aside, asked, enter, mastered, pcm, play

MASTER = {'highpass': 26}
PARTS = {part.name: part for part in shipped.FIGHT.parts}
KICKS = PARTS['kick'].notes


def steps_aside(deep):
    return aside(KICKS, deep)


# ---------------------------------------------------------------- two sides for what stood in the middle
class Sided(made.Line):
    """A line whose sound over `above` has two sides: they are that sound itself some milliseconds late, turned round between left and right, so that the middle stays as it was."""

    def __init__(self, inner, above=600, wide=0.62, late=((7, 0.7), (13, -0.5), (23, 0.4))):
        self.inner, self.above, self.wide, self.late = inner, above, wide, late

    def line(self, notes, clock):
        sound = self.inner.line(notes, clock)
        middle = circle.equalize(sound.mean(axis=1, keepdims=True), clock.rate, highpass=self.above)[:, 0]
        side = self.wide * sum(loud * np.roll(middle, round(ms * clock.rate / 1000)) for ms, loud in self.late)
        return sound + np.stack([side, -side], axis=1)


def sided(voice, wide=0.6):
    """A hat of two grains of noise, one in the middle and one between the sides."""

    def play_both(note, clock, rng):
        middle, side = voice(note, clock, rng), wide * voice(note, clock, rng)
        return np.stack([middle + side, middle - side], axis=1)

    return play_both


# ---------------------------------------------------------------- the king and the ground
def riff(name, level, bright=2600, top=1500, highpass=62):
    was = PARTS[name].voice
    return {name: dict(voice=Sided(made.Acid(was.knob, shut=was.shut, wide=bright, q=was.q, ms=was.ms, drive=was.drive, wet=0.24)), level=level, gain=steps_aside(0.25),
                       tone={'highpass': highpass, 'lowpass': 7500, 'shelves': (*dip(250, 900, 4), (top, 3))})}


def cello(name, level, highpass=100):
    return {name: dict(level=level, gain=steps_aside(0.12), tone={'highpass': highpass, 'shelves': ((900, 2.5),)})}


CHANGES = {
    'kick': dict(level=-25.3),
    'off hat': dict(voice=sided(made.hat(ms=55, low=5000, high=11500)), level=-35.9, gain=steps_aside(0.3)),
    'running hat': dict(voice=sided(made.hat(ms=22, low=6500, high=12500)), level=-39.7, pan=-0.4, gain=steps_aside(0.3)),
    'clap': dict(voice=sided(made.seeds(low=500, high=4200, ms=80), 0.45), level=-33.9),
    'breath': dict(level=-36.4),
    'deep hit': dict(level=-30.1),
    'sub': dict(level=-27.8),
    'dark pad': dict(voice=made.pad(bright=480, attack=1.5, release=2.0, cents=12, drift=0.8), level=-36.7, tone={'highpass': 135, 'shelves': dip(260, 1000, 2)}, gain=steps_aside(0.6)),
    **riff('riff, as he comes', -27.1), **riff('riff, behind his shield', -25.3), **riff('riff, bare', -27.4), **riff('riff, having learned', -27.0),
    **riff('riff, over the whole board', -24.4, top=1200), **riff('riff, as he falls', -24.1, bright=1900, highpass=45),
    **cello('cello, as he comes', -28.1), **cello('cello, bare', -27.2, 85), **cello('cello, having learned', -26.8), **cello('cello, as the shield breaks', -29.0, 85),
    **cello('cello, as he gathers', -29.7), **cello('cello, as he lies still', -37.0, 50), **cello('cello, over the whole board', -26.9),
}

# ---------------------------------------------------------------- the Knights: a place, a range and an echo each
BEATS = [Note(b, 0.25, 60, 1) for b in range(shipped.TRACKED.clock.beats)]
HALVES = [Note(b / 2, 0.25, 60, 1) for b in range(2 * shipped.TRACKED.clock.beats)]
PLACES = {
    # name: (pan, level, shut, wide, the tone, how many sixteenths late its echo is)
    'guard1': (0.34, -28.0, 260, 1500, {'highpass': 130, 'lowpass': 4500, 'shelves': ((900, 2),)}, 10),
    'guard2': (-0.38, -28.6, 300, 1700, {'highpass': 230, 'lowpass': 5500, 'shelves': ((1100, 2),)}, 6),
    'guard3': (0.66, -27.7, 380, 2100, {'highpass': 300, 'lowpass': 6500, 'shelves': ((1500, 2),)}, 4),
    'guard4': (-0.68, -28.0, 460, 2600, {'highpass': 480, 'lowpass': 7500, 'shelves': ((2200, 2),)}, 5),
    'run1': (-0.38, -28.0, 300, 1700, {'highpass': 230, 'lowpass': 5500, 'shelves': ((1100, 2),)}, 6),
    'run2': (0.66, -28.7, 380, 2100, {'highpass': 300, 'lowpass': 6500, 'shelves': ((1500, 2),)}, 6),
    'run3': (-0.68, -30.1, 460, 2600, {'highpass': 400, 'lowpass': 7500, 'shelves': ((2200, 2),)}, 4),
    'run4': (0.5, -27.4, 260, 1700, {'highpass': 170, 'lowpass': 5000, 'shelves': ((700, 4),)}, 3),
    'run5': (0.0, -29.9, 420, 3000, {'highpass': 480, 'lowpass': 8000, 'shelves': ((2600, 3),)}, 4),
}
SOFT = {'FAINT': 'one track of many, which the game adds to the ground and to the others: their sum is what is mastered'}
ECHOES = ((1, -11.5), (2, -17.5))


def moves(name):
    """How a Knight steps aside. The file of one that goes round in seven is ten beats and a half long, so it steps aside for every half beat: in its second round the whole ones lie elsewhere."""
    return aside(BEATS, 0.35) if length_of(name) % 4 == 0 else aside(HALVES, 0.25, back=0.14)


def knight(name):
    pan, level, shut, wide, tone, _ = PLACES[name]
    return dict(voice=made.pulse(shut=shut, wide=wide, close_ms=70, release=0.05, cents=7), pan=pan, level=level, tone=tone, gain=moves(name), space=-10)


def answers(name):
    """The echoes of a Knight, over on the other side and back again, late by so many of his own steps that they fall where he rests."""
    pan, level, shut, wide, tone, late = PLACES[name]
    was = next(part for part in shipped.TRACKED.parts if part.name == name)
    for times, softer in ECHOES:
        side = (-pan or 0.6) if times == 1 else (pan or -0.6)
        yield replace(was, name=f'{name}, echo {times}', notes=[replace(n, start=n.start + times * late / 4) for n in was.notes], voice=made.pulse(shut=shut * 0.9, wide=wide * 0.7 ** times, close_ms=60, release=0.05, cents=7),
                      pan=side, level=level + softer, tone=tone, gain=moves(name), space=-6, doubles=(name,))


SCORES = {
    'fight': lifted(shipped.FIGHT, CHANGES, master=MASTER),
    'tracks': lifted(shipped.TRACKED, {name: knight(name) for name in KNIGHTS} | {shipped.CLAP: dict(voice=sided(made.seeds(low=500, high=4200, ms=80), 0.45), level=-35.2)},
                     more=[echo for name in KNIGHTS for echo in answers(name)], chords=shipped.FIGHT.chords, master=MASTER),
}


# ---------------------------------------------------------------- the files, cut as they were
def played(key, name):
    """One part, in a process of its own: none depends on another."""
    score = SCORES[key]
    return play({p.name: p for p in score.parts}[name], score, circle.space(score.clock.rate, seed=score.seed, **score.space)).astype(np.float32)


def stems_of(key, alone):
    """Each stem from its parts `alone`. Nothing is levelled as a whole: the game adds a track for each Knight alive."""
    score = SCORES[key]
    return mastered({name: circle.centre_lows(sum(alone[p.name] for p in score.parts if p.stem == name), score.clock.rate) for name in score.stems}, score)


def files(fight, tracks):
    """Every file's sound and how many beats it lasts."""
    clock = shipped.FIGHT.clock
    cut = {name: (once(fight['ground'], clock, first, last, 6 if name == 'end' else 0), (last + 1 - first) * 4) for name, (first, last) in ONCE.items()}
    cut |= {name: (loop(fight[stem], clock, beat(passes(span)[1]), beat(span[1] + 1)), pass_of(span) * 4) for name, (stem, span) in LOOPS.items()}
    cut |= {name: (loop(tracks[name], clock, length_of(name) / 4, length_of(name) / 2), length_of(name) / 4) for name in KNIGHTS}
    return cut | {'hunt': (loop(tracks['hunt'], clock, 8, 16), 8)}


def rendered():
    stems = []
    with ProcessPoolExecutor(max_workers=4) as workers:
        for key, score in SCORES.items():
            names = [p.name for p in score.parts]
            stems.append(stems_of(key, dict(zip(names, workers.map(played, [key] * len(names), names)))))
    return files(*stems)


if __name__ == '__main__':
    take = asked('M9')
    for key in SCORES:
        report(SCORES[key])
    if take:
        score, sounds = SCORES['fight'], rendered()
        take.save({f'{score.id}.{name}.wav': pcm(sound, [score.seed, i]) for i, (name, (sound, _)) in enumerate(sounds.items())}, score.clock.rate)
        for name, (_, beats) in sounds.items():
            told = {'category': 'music', 'set': score.id, 'stem': name, 'bars': beats / 4, 'bpm': score.clock.bpm, 'key': score.key, 'source': 'recipes/M9/grandmaster_lift.py',
                    'licence': LICENCE.split(';')[0] if name in KNIGHTS or name in ('hunt', 'guarded', 'hunted', 'last') else LICENCE,
                    'listen_for': LISTEN_FOR[name], 'kind': 'one-shot' if name in ONCE else 'loop', 'heard': 'r' if name in ONCE else 'always'}
            enter(take, score, f'{score.id}.{name}', told | ({'standing': LEADS} if name in ('intro', 'breaks', 'gathers') else {'standing': SOFT} if name in KNIGHTS or name == 'hunt' else {}))
