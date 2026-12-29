"""The Warden's fight as neurofunk, made anew after the owner heard the first sketches (`warden_sketches.py`): neuro is the way, and it sounded half done.

WHAT WAS WRONG, by measuring five neurofunk and dark drum and bass tracks that are free to share, against the first sketch
  their drop is 5 to 10 dB louder than what comes before, and the low end is gone just before it   the sketch's: 1 dB
  their bass says the same two bars again and again and turns at the fourth and the eighth         the sketch's wandered all the time
  their lowest tone has one narrow place, mostly 45 to 65 Hz                                       the sketch's lay on D and filled 140 to 250 Hz with mud
  their drums and their bass are each pressed into one body                                        the sketch's were single sounds side by side

WHAT THE OWNER SAID OF ROUND 41: her walks were too positive and too high; darker and deeper; the tavern's melody in it is very good. So the scale is now the
darkest on G, whose only major chord is the one on A flat, the song lies a fifth lower, and her walk has words an octave deeper, whose major overtone is cut.

WHAT THE OWNER SAID OF ROUND 44: the half-time beginning, like neuro dubstep, works and stays; the cello keeps the theme, in low tones; purer bass, a crystal clear
sound, more energy, proper neurofunk.

WHAT WAS MEASURED IN ITS RUN, against four free tracks nearer to the style (Mefjus and CHE, Kaiza, Soulstorm, Tekan) and the clearest of the first five
  between two hits theirs fall by 20 to 30 dB from 250 Hz to 4 kHz, and a hit rises as fast        ours by 11 to 17: pads, wings and slow filters filled every gap
  their kick is one tone that falls from the top to 60 Hz, three to five times a bar, off the beat  ours was a short knock, two or three times
  their sounds begin and end as if cut, and each holds a colour of its own                          ours were long arcs of one filter
  all under 500 Hz stands in the middle                                                             ours was wide

WHAT THE OWNER SAID OF ROUND 46: a good track; the high sounds of her walks lower; low, dark and energetic. So there the growl's notes from C2 up lie an octave lower, its mouths and
lids open less far, the chords lie an octave lower and the cello is darker. The bass, the kick and the snare were deep enough: everything an octave lower was turned down as a plan, before it was heard.

WHAT THE OWNER SAID OF ROUND 47: one sound of the run is still too high, neuro is low and dark. It was the words of the run: written on G1, they were spoken an octave higher and rang at
1100 Hz, the last of them at 1800. They now speak on the note itself, with mouths and lids half as open and less metal, and what is left of them over 1100 Hz is softer.

WHAT IT IS NOW, 168 BPM, G Phrygian, in which the Queen's Song lies on G itself: G F E flat F D
  drums   a kick and a snare that are the same each time (`kit.py`), over strokes of a recorded kit played as a break, with her resin crack and seeds.
  bass    as she walks, words that growl and sway (`growls.py`); as she runs, short ones with silence between them; under both a clean tone that holds.
  song    low cellos and nothing else. As she walks the bass itself sings her call, the cello with it.

  bars  1-4    she comes: the hum, the break from far off, one word
        5-20   she walks, at half time; the first eight bars growl round G, in the second the growl sings her call
        21-27  she lies sealed, 10 seconds: a heart, pieces of the song
        28-35  she walks, more of her brood
        36-37  the game stands still: her call, a roll that doubles, no low end, and a silence
        38-45  she runs: the riff          46-53  the same riff, and the refrain
        54-61  other words, and the rise   62-69  both riffs, and the refrain
        70-75  she falls
"""

from dataclasses import replace

import numpy as np

from recipes.M5.night_sketches import drum
from recipes.M6.monolith_sketches import Ground, tuned
from recipes.M8.queens_song import CALL, sung
from recipes.M10 import growls, kit
from recipes.M10.warden_sketches import (AGAIN, BARS, COMES, DARK, DARK_REFRAIN, FALLS, RUNS, SEALED, TURNS, WALKS, Under, aside, beat, loud, together)
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.force import Bus, clipped, hill, pressed, split
from recipes.music.notation import Note, held, line, pitch
from recipes.music.review import motif, report
from recipes.music.sampler import Sampled
from recipes.music.score import Once, Part, Score, asked, publish

SEED = 9993
SECOND = RUNS[0] + 8
"""Where the refrain joins the riff."""
OTHER = RUNS[0] + 16
LAST = RUNS[0] + 24

# The harmony. The bass stays on G where it can; the chords move over it.
GM, G5, AB, CM, FM = ('G Bb D F', 'G1 D2', 'G3 Bb3 D4'), ('G D', 'G1 D2', 'D3 G3 D4'), ('Ab C Eb', 'Ab1 Eb2', 'Ab3 C4'), ('C Eb G', 'C2 G2', 'G3 C4'), ('F Ab C', 'F1 C2', 'F3 C4')
REFRAIN_UNDER = [CM, GM, GM, FM, GM, AB, GM, GM]
RISE = [GM, FM, AB, CM, GM, GM, CM, GM]
GROUND = Ground([(1, *row) for row in [G5, G5, AB, G5] + [G5, G5, G5, AB] * 2 + [GM, G5, CM, CM, GM, GM, CM, G5] + [GM, G5, CM, G5, CM, GM, G5] + [G5, G5, G5, AB, GM, G5, CM, G5] + [GM, G5] + [GM] * 8 + REFRAIN_UNDER + RISE + REFRAIN_UNDER
                 + [CM, CM, GM, AB, GM, GM, GM, GM, GM, GM]])

# The words. A bar of the run leaves its snares, the steps 4 and 12, mostly free.
# As she walks the bass lies an octave deeper: first it circles round G and its dark neighbour A flat, then it growls the call of the song itself, at half its pace.
W, X, Y, Z = 'gG1*6! .*4 gG1*2 zAb1*3 .', 'wG1*7! .*5 zF1*3 .', 'gG1*6! .*4 xDb2*4 .*2', 'dDb2*8! .*8'
SINGS = ('gG1*7! . gBb1*4 gC2*4', 'wD2*8! wD2*6 .*2', 'gC2*4! gBb1*4 gAb1*4 gBb1*4', 'gC2*7! . zF1*6 .*2', 'gG1*7! . gBb1*4 gC2*4', 'wD2*8! gF2*6 .*2', 'gEb2*7! . gC2*7 .', 'xD2*8! .*8')
N, NN = 'gG1*4! .*2 zG1 .*3 zAb1*2 zG1*2 .*2', 'gG1*4! .*2 zG1 .*3 xDb2*4 .*2'
# She runs on short words with silence between them. Bars 1 to 3 of a riff come again as 5 to 7; the fourth and the eighth turn.
A, B = 'qG1*2! . pG1 .*2 vG1 vG1 . hG1*2! .*2 cAb1 qG1 .', 'qG1*2! . pG1 .*2 nG1*4! . pF1 .*2 dAb1*2!'
A4, B8 = 'qG1*2! . pG1 .*2 vG1 vG1 . hAb1*2! .*2 cG1*3!', 'qG1*2! . pG1 .*2 cG1*2! .*2 dD2*4! .*2'
C, D = 'hG1*2! . hG1 .*2 nG1*2! . vG1*2 .*2 pAb1 pG1 .', 'hG1*2! . hG1 .*2 nG1*2! . tDb2*2! .*2 cG1*3'
D4 = 'hG1*2! . hG1 .*2 mG1*4! .*3 dAb1*3!'
CUT, CUT_C, ENDS = 'qG1*2! . pG1 .*2 vG1 vG1 .*8', 'hG1*2! . hG1 .*2 mG1*2! .*8', 'qG1*2! . pG1 .*2 vG1 vG1 dD2*8!'
WORDS = [word for first, bars in ((3, ('xG1*8 .*8',)), (WALKS[0], (W, X, W, Y, W, X, W, Z, *SINGS)), (AGAIN[0], (N, X, N, NN, *SINGS[:3], SINGS[-1])), (RUNS[0], (A, B, A, A4, A, B, A, B8, A, B, A, A4, A, B, A, CUT, C, D, C, D4, C, D, C, CUT_C, A, D, A, D4, A, D, A, ENDS)))
         for word in growls.said(first, '|'.join(bars))]
OPENS = ((1, 0.1), (5, 0.1), (12, 0.2), (13, 0.3), (20, 0.5), (28, 0.3), (35, 0.6), (38, 0.4), (45, 0.6), (46, 0.5), (53, 0.8), (54, 0.6), (61, 0.8), (62, 0.7), (69, 0.9), (80, 0.9))
GROWLED = [(w, replace(n, pitch=n.pitch - 12) if n.start < beat(RUNS[0]) and n.pitch >= pitch('C2') else n) for w, n in WORDS]
"""As she walks no growl lies over B1: the high notes of the call are growled an octave lower, while the clean tone under them stays where it was."""


# Under them one clean tone, which holds where the words are short.
LOW_A, LOW_B, LOW_A4, LOW_B8 = 'rG1*15 .', 'rG1*11 rF1*3 dAb1*2', 'rG1*9 rAb1*4 rG1*3', 'rG1*10 dD2*4 .*2'
LOW_C, LOW_D, LOW_D4, LOW_CUT, LOW_ENDS = 'rG1*13 rAb1*3', 'rG1*10 rDb2*3 rG1*3', 'rG1*13 dAb1*3', 'rG1*8 .*8', 'rG1*8 dD2*8'
HELD_LOW = growls.said(RUNS[0], '|'.join((LOW_A, LOW_B, LOW_A, LOW_A4, LOW_A, LOW_B, LOW_A, LOW_B8, LOW_A, LOW_B, LOW_A, LOW_A4, LOW_A, LOW_B, LOW_A, LOW_CUT, LOW_C, LOW_D, LOW_C, LOW_D4, LOW_C, LOW_D, LOW_C, LOW_CUT,
                                          LOW_A, LOW_D, LOW_A, LOW_D4, LOW_A, LOW_D, LOW_A, LOW_ENDS)), loud=0.95)


def spoken(words, only):
    return [note for word, note in words if word == only]


# The drums, sixteen steps a bar. ----------------------------------------------------------------------------------------
ON = GROUND.steps


def struck(first, last, patterns, velocity, height='G3'):
    return ON(first, last, patterns, drum(height, BARS), velocity=velocity)


def rolling(at, beats, first, last, per_beat=4):
    n = round(beats * per_beat)
    return [Note(at + k / per_beat, 1 / per_beat, pitch('G3'), first + (last - first) * k / max(1, n - 1)) for k in range(n)]


def without(notes, *spans):
    return [n for n in notes if not any(a <= n.start < z for a, z in spans)]


LAST_BEATS = [(beat(bar) + 2, beat(bar) + 4) for bar in (WALKS[1], AGAIN[1], SECOND + 7, LAST - 1)]
"""The half bars where everything stops before something new."""
FAST = ['a... ...a ..a. ....', 'a..0 ...a ..a. ...0']
FAST_OTHER = ['a..0 ...a .a.. ...0', 'a..0 ...a .a.0 ...a']
KICK = without(together(struck(*WALKS, ['a... .... .... ..0.', 'a... ..0. .... ....'], 0.7), struck(*AGAIN, ['a... .... ..0. ..0.', 'a... ..a. .... .0..'], 0.72), struck(RUNS[0], OTHER - 1, FAST, 0.78), struck(OTHER, RUNS[1], FAST_OTHER, 0.8)), *LAST_BEATS)
SNARE = without(together(struck(*WALKS, ['.... .... a... ....'], 0.78), struck(*AGAIN, ['.... .... a... ....'], 0.8), struck(*RUNS, ['.... a... .... a...'], 0.84)), *LAST_BEATS)
FILLS = together(rolling(beat(RUNS[0] + 3) + 3.5, 0.5, 0.35, 0.55), rolling(beat(SECOND - 1) + 3, 1, 0.35, 0.7), rolling(beat(SECOND + 3) + 3.5, 0.5, 0.35, 0.55), rolling(beat(OTHER + 3) + 3.25, 0.75, 0.35, 0.6),
                 rolling(beat(LAST - 1) + 3, 1, 0.4, 0.8, 6), rolling(beat(LAST + 3) + 3.25, 0.75, 0.35, 0.6), rolling(beat(RUNS[1]) + 3, 1, 0.4, 0.75, 6))
BUILD = together(rolling(beat(TURNS[0]), 4, 0.3, 0.45, 2), rolling(beat(TURNS[1]), 2, 0.42, 0.62, 4), rolling(beat(TURNS[1]) + 2, 1, 0.55, 0.85, 8))
"""It doubles, and doubles again, and the last beat before she runs is silent."""
TOMS = without(together(struck(WALKS[0], WALKS[0] + 7, ['.... .... .... ....', '.... .... .... ..0.', '.... .... .... ....', '.... .... .... 0.00'], 0.6), struck(WALKS[0] + 8, WALKS[1], ['.... ..0. .... ....', '.... .... ..0. 0.0.'], 0.62),
                         struck(*AGAIN, ['.... ..0. .... .0..', '.... ..0. ..0. 0.00'], 0.66)), *LAST_BEATS)
"""The lowest drum of the kit, which only her walk has."""
GHOSTS = without(together(struck(WALKS[0] + 8, WALKS[1], ['.... .... ...0 ....', '...0 .... .... ..0.'], 0.32), struck(*AGAIN, ['..0. ..0. ...0 .0.0', '...0 .0.. .0.. 0.00'], 0.36), struck(*RUNS, ['.... ...0 .0.. ...0', '..0. ...0 .0.. ..0.'], 0.4)), *LAST_BEATS)
SOFT_KICKS = []
CLOSED = without(together(struck(WALKS[0], WALKS[0] + 7, ['.... 0... .... 0...'], 0.32), struck(WALKS[0] + 8, WALKS[1], ['..0. 0... ..0. 0...'], 0.34), struck(*AGAIN, ['0.0. a.0. 0.0. a.00'], 0.38), struck(*RUNS, ['0.a0 ..a0 0.a0 ..a.', '0.a0 .0a. 0.a0 .0a0'], 0.62)), *LAST_BEATS)
OPEN = without(together(struck(SECOND, RUNS[1], ['..a. ..a. ..a. ..a.'], 0.55)), *LAST_BEATS)
RIDE = without(together(struck(OTHER, LAST - 1, ['a... a... a... a...'], 0.5), struck(LAST, RUNS[1], ['a.0. a.0. a.0. a.0.'], 0.62)), *LAST_BEATS)
SHAKER = without(together(struck(*RUNS, ['00a0 00a0 00a0 00a0'], 0.45)), *LAST_BEATS)
LEFT = without(struck(*RUNS, ['..a. ..0. ..a. ..0.', '..a. ..0. ..a. ..00'], 0.6), *LAST_BEATS)
RIGHT = without(struck(*RUNS, ['0..0 .0.a 0..0 .0.a', '0..0 .0.a 0..a .0.0'], 0.5), *LAST_BEATS)
"""Two machine hats, one a side: loud and soft in turn, so that the sixteenths lean forward."""
CRASH = [Note(beat(bar), 6, 60, v) for bar, v in ((WALKS[0], 0.7), (WALKS[0] + 8, 0.6), (AGAIN[0], 0.8), (RUNS[0], 1), (SECOND, 0.8), (OTHER, 1), (LAST, 0.9), (FALLS[0], 1))]
CHINA = without(together(struck(LAST, RUNS[1], ['.... .... .... ..a.', '.... .... .... ....'], 0.7), struck(OTHER, LAST - 1, ['.... .... .... ....', '.... ..a. .... ....'], 0.6)), *LAST_BEATS)
STACK = without(together(struck(SECOND, RUNS[1], ['...a .... .... ....', '.... .... ...a ....'], 0.5)), *LAST_BEATS)
BACKWARDS = [Note(beat(bar) - 3, 3, 60, v) for bar, v in ((WALKS[0], 0.8), (AGAIN[0], 0.8), (SECOND, 0.8), (OTHER, 0.9), (LAST, 0.7))]
"""A crash that runs backwards into the bar; none before the run, which has its silence."""
HITS = together([n for n in KICK if n.velocity > 0.6], SNARE)
KICKS_ONLY = aside(KICK, 0.9, 0.14)
FOR_HITS = aside(HITS, 0.85, 0.1)
FOR_CELLO = aside(HITS, 0.3, 0.12)
FOR_CHORDS = aside(HITS, 0.55, 0.4)

LOUD = ((1, -2), (4, -1.6), (5, -1.6), (20, -1.4), (28, -1.8), (35, -1.8), (36, -3), (37.7, -1), (38, 1.2), (45.9, 1.3), (46, 1.7), (53, 1.8), (54, 2.3), (61.9, 2.3), (62, 2.8), (69, 3), (80, 3))


def risen(sound, clock, points=LOUD):
    """The bus over the piece, in decibels: bars that follow each other within a hair jump."""
    bars = np.arange(len(sound)) / clock.beat / 4 + 1
    return sound * 10 ** (np.interp(bars, *zip(*points)) / 20)[:, None]


def ducked(sound, clock, gain):
    slow = np.hanning(int(0.008 * clock.rate))
    curve = np.convolve(np.pad(gain(np.arange(len(sound)) / clock.beat), len(slow), 'edge'), slow / slow.sum(), 'same')[len(slow) : -len(slow)]
    return sound * curve[:, None]


GAP = (beat(TURNS[1]) + 3, beat(RUNS[0]))
"""The beat before the run: silence."""


def with_the_gap(sound, clock):
    """Echoes and tails too are cut off for the silence before the run."""
    beats = np.arange(len(sound)) / clock.beat
    return sound * np.interp(beats, (GAP[0] - 0.06, GAP[0], GAP[1] - 0.02, GAP[1]), (1, 0, 0, 1))[:, None]


def narrowed(sound, width):
    middle = sound.mean(axis=1, keepdims=True)
    return middle + (sound - middle) * width


def dipped(sound, clock, decibels, hz=340, octaves=0.5):
    """Room at `hz`, where the words, the drums and the cello would all stand."""
    heard = np.fft.rfft(sound, axis=0)
    f = np.fft.rfftfreq(len(sound), 1 / clock.rate)
    return np.fft.irfft(heard * 10 ** (-decibels * hill(f, hz, octaves) / 20)[:, None], len(sound), axis=0)


def as_a_break(sound, clock):
    """A break is one recording: pressed hard, its low end left to the drums on top."""
    sound = sound / np.abs(sound).max()
    return clipped(pressed(sound, clock.rate, -18, 4, 4, 30), 2.6)


def as_drums(sound, clock):
    sound = sound / np.percentile(np.abs(sound).max(axis=1), 99.9)
    crushed = pressed(sound, clock.rate, -26, 6, 3, 45) * 2.8
    return with_the_gap(risen(dipped(narrowed(clipped(0.95 * sound + 0.16 * crushed, 1.7), 0.5), clock, 3), clock), clock)


def as_bass(sound, clock):
    """Everything over the sub: pressed together, clipped, and out of the way of the drums."""
    sound = sound / np.percentile(np.abs(sound).max(axis=1), 99.5)
    sound = clipped(pressed(sound, clock.rate, -9, 3, 5, 80), 1.5)
    low, middle, high = split(sound, clock.rate, 280, 1100)
    # Where the cello sings, the words leave it its place and speak over it.
    bars = np.arange(len(sound)) / clock.beat / 4 + 1
    room = [np.interp(bars, (SECOND - 0.05, SECOND, FALLS[0]), (1, least, least))[:, None] for least in (0.4, 0.64)]
    as_she_runs = (bars >= RUNS[0] - 0.5)[:, None]
    whole = 0.62 * room[0] * narrowed(low, 0) + 0.8 * room[1] * narrowed(middle, 0.3) + np.where(as_she_runs, 0.6, 0.5) * narrowed(high, 0.5)
    whole = np.where(as_she_runs, np.where((bars < SECOND)[:, None], 0.75, 1) * dipped(whole, clock, 5), 0.52 * whole)
    return risen(ducked(whole, clock, FOR_HITS), clock)


SNARE_TOP = [('snare_14/rimshot/top', 0.9), ('snare_14/rimshot/btm', 0.8), ('snare_14/rimshot/oh', 1.3)]
SOFT = [('snare_14/center/top', 0.7), ('snare_14/center/btm', 0.9), ('snare_14/center/oh', 1.4)]
BREAK = Bus([
    Part('played ghosts', 'fight', kit.struck(SOFT, 95, 2, fade_ms=45, power=0.9), together(GHOSTS, [replace(n, velocity=n.velocity * 0.75) for n in SNARE]), -20, pan=0.05, space=None, lean_ms=3),
    Part('played kicks', 'fight', kit.struck([('kick_24/kick/kick', 0.6), ('kick_24/kick/oh', 1.3)], 160, 3, power=0.9), together(SOFT_KICKS, KICK), -21, space=None),
    Part('played hats', 'fight', kit.struck([('hihat_14/tc/oh', 1)], 52, 3, fade_ms=26, least=0.4, power=1), CLOSED, -20, pan=-0.2, space=None, lean_ms=5),
    Part('played open hats', 'fight', kit.struck([('hihat_14/ho/oh', 1)], 105, 2, fade_ms=45, power=1), OPEN, -23.5, pan=-0.2, space=None, lean_ms=2),
], as_a_break, SEED + 1)
DRUMS = Bus([
    Part('kick', 'fight', kit.chirp(), KICK, -13.5, space=None),
    Part('kick wood', 'fight', kit.struck([('kick_24/kick/kick', 1), ('kick_24/kick/oh', 0.6)], 90, 5, fade_ms=50, least=0.8, same=True), KICK, -25, space=None, tone={'highpass': 240}),
    Part('snare', 'fight', kit.snap(), SNARE, -15, space=-20, tone={'highpass': 120}),
    Part('snare skin', 'fight', kit.struck(SNARE_TOP, 150, 1, fade_ms=70, least=0.8, same=True), SNARE, -21, space=None, tone={'highpass': 300}),
    Part('resin crack', 'fight', made.crack(high=6800, dry=0.7, flakes=7), SNARE, -26, space=-16, tone={'highpass': 700}),
    Part('snare in the hall', 'fight', kit.burst(300, 2400, 170), [n for n in SNARE if n.start < beat(RUNS[0])], -24.5, space=-1),
    Part('low tom', 'fight', kit.struck([('tom_22/center/cl', 1), ('tom_22/center/oh', 0.9)], 420, -3, fade_ms=200, least=0.5), TOMS, -21.5, space=-9, tone={'lowpass': 2600}),
    Part('rolls', 'fight', kit.struck(SOFT, 120, 3, least=0.25), together(FILLS, BUILD), -21, space=-14, tone={'highpass': 160}),
    Part('break', 'fight', BREAK, BREAK.notes(), -22, space=None, tone={'highpass': 210}),
    Part('ride', 'fight', kit.struck([('ride_22/rd/oh', 0.7), ('ride_22/bl/oh', 0.8)], 170, 2, fade_ms=110, power=1), RIDE, -30, pan=0.25, space=None, tone={'highpass': 900}),
    Part('seeds', 'fight', made.seeds(low=6200, high=13500, ms=22), SHAKER, -29.5, pan=0.35, space=None, lean_ms=4),
    Part('left hat', 'fight', made.hat(ms=24, low=6000, high=14000), LEFT, -28.5, pan=-0.4, space=None, lean_ms=2),
    Part('right hat', 'fight', made.hat(ms=19, low=7000, high=15000), RIGHT, -30.5, pan=0.4, space=None, lean_ms=4),
    Part('crash', 'fight', kit.struck([('crash_17/cr/oh', 1)], 2300, 1, fade_ms=1500, power=1), CRASH, -31.5, space=-14, tone={'highpass': 320}),
    Part('china', 'fight', kit.struck([('china_18/cn/oh', 1)], 420, 3, fade_ms=250, power=1), CHINA, -33, pan=-0.35, space=-16, tone={'highpass': 500}),
    Part('stack', 'fight', kit.struck([('stack_3_layer/mid/oh', 1)], 240, 4, fade_ms=120, power=1), STACK, -31, pan=0.4, space=-16, tone={'highpass': 600}),
    Part('backwards', 'fight', kit.struck([('crash_17/cr/oh', 1)], 1050, 2, fade_ms=700, power=1, backwards=True), BACKWARDS, -30, space=-12, tone={'highpass': 400}),
], as_drums, SEED + 2)
PANS = {'k': -0.35, 'm': 0.12, 't': -0.1}
VOICE = Bus([Part(f'word {w}', 'fight', growls.voice(w, OPENS), spoken(GROWLED, w), {'q': -14.5, 'c': -22.5}.get(w, -20), pan=PANS.get(w, 0), space=-9 if w == 'k' else None) for w in growls.WORDS if spoken(WORDS, w)], as_bass, SEED + 3)


class Deep(growls.Sub):
    """The sub, out of the way of the kick."""

    def line(self, notes, clock):
        return risen(ducked(super().line(notes, clock), clock, KICKS_ONLY), clock)


def deep(note):
    """As she walks, a high note of the call has the bar's root under it instead of itself, so that the floor stays low."""
    bar = int(note.start // 4) + 1
    return replace(note, pitch=GROUND.low[bar][0]) if bar < RUNS[0] and note.pitch >= pitch('D2') else note


SUB_NOTES = growls.lows([(w, deep(n)) for w, n in [*[x for x in WORDS if beat(WALKS[0]) <= x[1].start < beat(RUNS[0])], *HELD_LOW]])

# What is held and sung. --------------------------------------------------------------------------------------------------
DEEPER = -7
"""The song lies a fifth lower than the hive sings it, on G itself, with A flat for its darkest note."""
CALLED = line('ff G2:1 Bb2:.5 C3:.5 D3:2~ | D3:2 r:2', TURNS[0])
WALKED = [n for first in (WALKS[0] + 8, AGAIN[0] + 4) for n in sung(DARK, 1, 4, first, up=DEEPER - 12, slower=2) if n.start < beat(first + (7 if first < AGAIN[0] else 3))]
RUN_SONG = sung(DARK, 5, 16, SECOND, up=DEEPER - 12, slower=2)
FALL_SONG = line('mf G3:2 F3:2 | Eb3:2 F3:2 | D3:4~ | D3:1 C3:1 Ab2:2 | G2:4~ | G2:3 r:1', FALLS[0])
PIECES = line('mp G3:2 Bb3:2 | r:4 | C4:2 D4:2~ | D4:2 r:2 | G4:1 F4:1 Eb4:2 | F4:1 D4:3~ | D4:2 r:2', SEALED[0])
SPANS = [COMES, (5, 12), (13, 20), SEALED, (28, 35), TURNS]
HUM = together([Note(beat(a), (z + 1 - a) * 4, pitch(p), 0.55) for a, z in SPANS for p in (('G2', 'D3') if (a, z) in (COMES, SEALED, TURNS) else ('D3',))], [Note(beat(FALLS[0]), 4 + 4 * k, pitch(p), 0.6) for k, p in enumerate(('Bb3', 'D3', 'G3', 'G2'))])
HUM_LOUD = ((1, 0.95), (4.9, 1.5), (5, 0.45), (20, 0.5), (21, 1.35), (27.9, 1.5), (28, 0.5), (35.9, 0.6), (36, 1.0), (37.7, 1.7), (38, 0.8), (69, 0.9), (70, 1.3), (80, 1.2))
HEART = [Note(beat(SEALED[0]) + 4 * k + s, 1, pitch('G1'), v) for k in range(7) for s, v in ((0, 0.8), (0.75, 0.5))]


def under(notes):
    return [replace(n, pitch=n.pitch - 12) for n in notes]


CELLO_LOUD = ((1, 0.6), (13, 0.6), (20, 0.68), (28, 0.72), (35, 0.76), (36, 0.95), (46, 0.85), (53, 0.95), (54, 0.88), (61, 1), (69, 1), (70, 0.8), (76, 0.5))

SPACE = {'seconds': 1.9, 'dark_hz': 2200}
HELD = [
    Part('hum', 'fight', made.shaped(made.hum(wings=12, bright=750, apart=30, unrest=0.7, attack=0.5, release=0.9), FOR_CHORDS), tuned(HUM, HUM_LOUD), -31, space=-8, tone={'highpass': 80, 'lowpass': 2400}, figure=True),
    Part('dark chords', 'fight', made.shaped(made.pad(bright=600, attack=0.25, release=0.8, cents=11, drift=0.7), FOR_CHORDS), tuned(GROUND.pad(*COMES) + under(GROUND.pad(*WALKS)) + GROUND.pad(*SEALED) + under(GROUND.pad(*AGAIN)) + GROUND.pad(*TURNS) + GROUND.pad(FALLS[0], FALLS[0] + 3),
         ((1, 0.95), (5, 0.6), (13, 0.6), (20.9, 0.65), (21, 0.8), (27.9, 0.8), (28, 0.55), (36, 0.7), (70, 0.9), (74, 0.5))), -30.5, space=-7, tone={'highpass': 130}),
    Part('walking cello', 'fight', Under(17, 42, CELLO_LOUD, beats=1.5, wet=0.16, times=2, keep=0.4, gain=FOR_CELLO), WALKED, -21.5, pan=0.03, space=-12, lean_ms=-65, tone={'highpass': 85, 'lowpass': 2400}, doubles=('cello',)),
    Part('cello', 'fight', Under(17, 42, CELLO_LOUD, beats=1.5, wet=0.16, times=2, keep=0.4, gain=FOR_CELLO), together(CALLED, RUN_SONG, loud(FALL_SONG, 0.9)), -17.7, pan=0.03, space=-12, lean_ms=-65, tone={'highpass': 85, 'lowpass': 7000, 'shelves': ((1100, 4),)}, lead=True),
    Part('amber lumps', 'fight', made.echoing(made.resin(ring=1.1), beats=0.75, keep=0.5, wet=0.4), PIECES, -32, pan=-0.25, space=-6, tone={'highpass': 180, 'lowpass': 4200}, figure=True),
    Part('trembling bows', 'fight', Sampled(21, 44, ((1, 0.6), (4, 0.85), (5, 0.4), (21, 0.4), (27.9, 0.85), (28, 0.45), (36, 0.5), (37.7, 1), (54, 0.55), (61, 0.8), (69, 0.95), (80, 0.4))),
         held([Note(beat(b), 4 if b != TURNS[1] else 3, p + 12, 0.6) for a, z in (COMES, SEALED, TURNS) for b in range(a, z + 1) for p in GROUND.high[b][1:]]), -33, pan=0.2, space=-7, lean_ms=-90, tone={'highpass': 300, 'lowpass': 7000}, doubles=('dark chords',)),
    Part('gulps', 'fight', made.honey(ms=420, sinks=6, closes=4, after=0.25), [Note(beat(SEALED[0]) + 4 * k + 2, 1, pitch(p), 0.5 + 0.05 * k) for k, p in enumerate(('D3', 'F3', 'D3', 'G3', 'F3', 'Bb3', 'C4'))], -33, pan=-0.15, space=-6, tone={'highpass': 90, 'lowpass': 1600},
         pitched=False),
    Part('riser', 'fight', made.sweep(110, 4200, hollow=0.7), [Note(beat(b), n, 60, v) for b, n, v in ((3, 8, 0.4), (SEALED[1] - 1, 8, 0.6), (TURNS[0], 7, 1), (OTHER - 2, 8, 0.35), (LAST - 2, 8, 0.35))], -33, space=-10, pitched=False),
    Part('floor falls in', 'fight', made.zap(top=900, ms=1500, fall_ms=420), [Note(beat(b), 4, pitch('D2'), v) for b, v in ((SEALED[0], 0.8), (FALLS[0], 0.9))], -31, space=-6, pitched=False),
]
MUSIC = Bus(HELD, with_the_gap, SEED + 4, SPACE)
PARTS = [
    Part('drums', 'fight', DRUMS, DRUMS.notes(), -17, space=None, pitched=False),
    Part('sub', 'fight', Deep(), SUB_NOTES, -19.5, space=None, tone={'highpass': 28}, figure=True, pitched=False),
    Part('bass', 'fight', VOICE, VOICE.notes(), -20.7, space=-24, figure=True, pitched=False),
    Part('heart', 'fight', made.boom(ring=0.4, drop=0.7, knock=0.12), HEART, -28, space=-14, tone={'highpass': 32, 'lowpass': 500}, pitched=False),
    Part('impact', 'fight', made.boom(ring=1.5, drop=1.4, knock=0.4), [Note(beat(b), 5, pitch('G1'), v) for b, v in ((WALKS[0], 0.8), (SEALED[0], 0.9), (TURNS[0], 0.7), (RUNS[0], 1), (OTHER, 0.8), (FALLS[0], 1), (FALLS[0] + 4, 0.55))], -27, space=-9, tone={'highpass': 28}, pitched=False),
    Part('music', 'fight', MUSIC, MUSIC.notes(), -22, space=None, pitched=False),
]


def words_of(first, last):
    return [(w, round(n.start - beat(first), 3), n.pitch) for w, n in WORDS if beat(first) <= n.start < beat(last + 1)]


def struck_in(span):
    return [n for notes in (KICK, SNARE, TOMS, GHOSTS, CLOSED, SHAKER, FILLS, BUILD, RIDE, OPEN) for n in notes if beat(span[0]) <= n.start < beat(span[1] + 1)]


def cracks(span):
    counts = [sum(beat(b) <= n.start < beat(b + 1) for n in SNARE) for b in range(span[0], span[1] + 1)]
    return max(set(counts), key=counts.count)


CLAIMS = [
    ('one crack a bar as she walks and two as she runs: twice as fast', lambda s: [cracks(WALKS), cracks(AGAIN), cracks(RUNS)] == [1, 1, 2]),
    ('nothing is struck but the heart while she lies sealed, and nothing after the fall', lambda s: not struck_in(SEALED) and not struck_in(FALLS)),
    ('she lies sealed for ten seconds', lambda s: abs((SEALED[1] + 1 - SEALED[0]) * 4 * 60 / s.clock.bpm - 10) < 1e-9),
    ('the riff stays: its bars 1 to 3 come again as 5 to 7, in each eight bars of the run', lambda s: all(words_of(a, a + 2) == words_of(a + 4, a + 6) for a in (RUNS[0], SECOND, OTHER))),
    ('no low end and no drum in the last beat before the run', lambda s: not [n for n in [*SUB_NOTES, *struck_in(TURNS)] if beat(TURNS[1]) + 3 <= n.start < beat(RUNS[0])]),
    ('its refrain is sung twice as she runs, and once more as she falls', lambda s: [b for b in motif(together(RUN_SONG, FALL_SONG), DARK_REFRAIN)] == [SECOND, LAST, FALLS[0]]),
    ('nothing sounds in the gap', lambda s: with_the_gap(np.ones((s.clock.length, 2)), s.clock)[s.clock.at(GAP[0]) : s.clock.at(GAP[1]) - 400].max() == 0),
    ('its call stands before the run', lambda s: TURNS[0] in motif(CALLED, CALL)),
    ('it is in the darkest mode on G: no A, no B, no E', lambda s: not any(n.pitch % 12 in (4, 9, 11) for p in HELD if p.pitched for n in p.notes)),
]
SCORE = Score(id='mus.warden.sketch.3', clock=Clock(bpm=168, bars=BARS), key='G minor', stems=('fight',), chords=GROUND.chords, parts=PARTS, space=SPACE, loudness=-19.1, seed=SEED, claims=CLAIMS,
              answers={'rubs': 'A flat over the hum on G and D: the darkness of this one', 'outside': 'the hum and the bass stay on their notes while the chords go by', 'parallels': 'layers of one held sound, whose shape moves as a whole', 'muddy': 'the hum, soft and thin below'},
              once=Once(beat(FALLS[1] + 1), fade=4))
LISTEN_FOR = 'The growling words of her run are new, from 0:53 to 1:39: an octave lower and much less bright. Is this the sound that was too high, is it low and dark enough, and does the run keep its energy?'
STANDING = {'CLICK': 'a drum, clipped on purpose', 'LATE': 'she comes out of nothing: the hum swells'}

if __name__ == '__main__':
    take = asked('M10')
    report(replace(SCORE, parts=[*PARTS, *HELD]))
    if take:
        publish(SCORE, take, {'fight': {'category': 'music', 'source': 'recipes/M10/warden_neuro.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General), its drum recordings CC0 1.0 (Big Rusty Drums, Karoryfer Samples)',
                                        'listen_for': LISTEN_FOR, 'standing': STANDING}}, mixes=[])
