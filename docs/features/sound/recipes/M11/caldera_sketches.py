"""Three sketches for the Caldera's fight on Iron Crossing: industrial acid techno, which the owner chose, D Phrygian, 135 BPM.

WHY TECHNO
Only the cold opens her crust, for two to four seconds at a time and never on a bar line. No tune can answer that, but a filter can: techno is one figure that
goes round while its colour opens and shuts. So each sketch is three stems that run in step from her coming to her fall, and what the game does with her crust
decides which of them is heard.

  base   the mountain: kick, a rumble that swells between two kicks, slabs of basalt where a kit has its clap, low cellos. Always.
  shut   the acid line behind stone: the same notes as below, the filter all but closed. While the crust is shut.
  open   the acid line bare, with all that is bright. While it stands open; it takes the place of `shut` at once, for both have one oscillator.
  After the eruption `shut` never closes wholly again, as her crust does not.

THE FORM
  bars   1-4   she comes, one slow step a bar       21     the game stands still: the mountain strains    23-27  she is stunned: the cello's one phrase
         5-20  her walk                             22     it bursts on the bar line                      28-42  the open furnace;   43-47  she goes cold

THE THREE
  press      Straight and hard: four kicks, slabs on two and four, a five-stroke tumble of stones, as her own crust falls open in `boss.caldera.opens`.
  tectonic   Half as fast in the feet: kicks that limp, one great slab a bar, cellos that grind. The four kicks break out only while she is open, and for good, though they stumble, once she has erupted.
  hypnotic   Rounder and leaner, few slabs: two acid lines that go round in different lengths, so that the two meet anew in every bar.
"""

from dataclasses import replace

import numpy as np

from recipes.M5.night_sketches import Echoing, drum, last_of
from recipes.M6.monolith_sketches import CLAP, FOUR, OFF_HAT, Ground, pumped, riffs, tuned
from recipes.music import instruments as made
from recipes.music.clock import Clock
from recipes.music.notation import Note, line, pitch
from recipes.music.review import motif, report
from recipes.music.sampler import LEAD_IN, Sampled
from recipes.music.score import Once, Part, Score, asked, publish

LOUDNESS = -19.0
"""Of all three stems at once, which the game never plays: what is heard is measured in the fight."""
COMES, WALKS, STRAINS, BURSTS, STUNNED, BARE = (1, 4), (5, 20), 21, 22, (23, 27), (28, 42)
RAGES = (STUNNED[0], BARE[1])
FALLS, ENDS, BARS = 43, 47, 51


def beat(bar):
    return (bar - 1) * 4


def between(beats, first, last):
    return (beats >= beat(first)) & (beats < beat(last + 1))


def beside_the_kick(deep=0.6):
    """Steps aside for each kick of the straight beat."""
    gains = [pumped(*span, deep) for span in (WALKS, RAGES)]
    return lambda beats: np.minimum.reduce([gain(beats) for gain in gains])


def slab(ring=0.16, dust=(260, 2600), dry=0.9, drive=2.2):
    """A plate of basalt that comes down: thick and dead, two low modes that die at once and the crunch of its face. No ring, no metal."""

    def play(note, clock, rng):
        f = made.hertz(note.pitch) * 2 ** (rng.uniform(-30, 30) / 1200)
        t = np.arange(int(0.42 * clock.rate)) / clock.rate
        bend = np.cumsum(1 + 0.5 * np.exp(-t / 0.014)) / clock.rate
        body = sum(level * np.sin(2 * np.pi * f * mode * bend) * np.exp(-6.91 * t * mode**0.7 / ring) for mode, level in ((1, 1.0), (1.47, 0.7), (2.33, 0.35)))
        face = made._noise(clock, rng, len(t) / clock.rate + 0.01, *dust)[: len(t)]
        crumbs = np.exp(-t / 0.03) + sum(rng.uniform(0.15, 0.4) * np.where(t >= at, np.exp(-(t - at) / 0.007), 0) for at in rng.uniform(0.012, 0.09, 4))
        sound = np.tanh(drive * (body + dry * 2.2 * face * crumbs)) / np.tanh(drive)
        return made._release(made._onset(sound * note.velocity**1.3, clock, 1.2), clock, 0.3, 0.12)

    return play


def rumble(gain, dark=135):
    """What a kick leaves in a mountain: a low roar on the note, half tone and half noise, that swells until the next kick. It leans on its second partial, for few speakers
    play the first."""

    def play(note, clock, rng):
        n = clock.at(note.length)
        t = np.arange(n) / clock.rate
        f = made.hertz(note.pitch)
        shake = 1 + 0.004 * made._wander(clock, rng, n, 0.6)
        phase = 2 * np.pi * np.cumsum(f * shake) / clock.rate
        roar = made._noise(clock, rng, n / clock.rate + 0.01, 38, dark)[:n]
        sound = np.tanh(1.2 * (0.42 * np.sin(phase) + np.sin(2 * phase + 0.3) + 0.4 * np.sin(3 * phase) + 0.16 * np.sin(4 * phase) + 2.6 * roar))
        return made._release(made._onset(sound * note.velocity, clock, 12), clock, n / clock.rate - 0.03, 0.03)

    return made.shaped(play, gain)


def rolling(beats):
    """The way of the rumble in a beat: gone under the kick, there by the second sixteenth, fullest just before the next."""
    return 0.02 + 0.98 * np.clip((beats % 1 - 0.13) / 0.32, 0, 1) ** 0.8


# What it stands on -----------------------------------------------------------------------------------------------------
D_, EB, BB, C_, AB = (('D A Eb F Bb C', 'D1 A1', 'D3 A3'), ('Eb Bb F G D', 'Eb1 Bb1', 'Eb3 Bb3'), ('Bb F D A Eb', 'Bb1 F1', 'F3 Bb3'), ('C G Eb Bb D', 'C1 G1', 'G3 C4'), ('D Ab Eb F A', 'D1 A1', 'D3 Ab3'))
G = Ground([(1, *row) for row in [D_] * 4 + [D_] * 7 + [EB] + [D_] * 3 + [AB] + [D_, D_, D_, EB] + [D_, D_] + [D_, D_, BB, C_, D_] + [D_, D_, EB, D_, D_, AB, C_, EB, D_, D_, EB, D_, BB, C_, D_] + [D_] * 9])

ACID = {
    'a': "D2' . D2 D3~ D2 . Eb2' . D2 . D2 F2~ Eb2' . D2 C2", 'b': "D2' . D2 D3~ D2 . Ab2' . A2~ Ab2 D2 . Eb2' . D2 .", 'c': "D2' D2 . D3~ Eb3 D3 . D2 F2' . D2 D2 C2' . D2 Eb2",
    'd': "D2' D2 D3 D2 Eb3'~ D3 D2 D2 C3' D2 D2 A2~ Bb2' D2 A2 F2", 'e': "Eb2' . Eb2 Eb3~ Eb2 . F2' . Eb2 . Eb2 Bb2~ F2' . Eb2 D2", 'f': "Bb1' . Bb1 Bb2~ Bb1 . F2' . Bb1 . D2 F2~ A2' . Bb1 .",
    'h': "D2' . D3 D2 . D2 Eb2' . D2 D3~ D2 . F2' . D2 .",
    'g': "C2' . C2 C3~ C2 . Eb2' . C2 . C2 G2~ Eb2' . C2 D2",
}


def riff(walked, raged):
    return riffs(3, f'{walked[0]} {walked[0]}', ACID, 0.5, 0.7) + riffs(WALKS[0], walked, ACID, 0.58, 0.7) + riffs(RAGES[0], raged, ACID, 0.62, 0.75)


PRESSED = riff('a a a b a a a e a c c b a c a e', 'd c f g d d c e d d b g e c d e d f g d')
GROUND = riff('a a a b a a a e a c c b a c a e', 'c d f g c b c e c b b g e b c e c f g b')
TURNING = riff('h h h h h h h e h h h b h h h e', 'h d f g h h d e h d b g e h d e h f g h')

BEHIND_STONE = ((1, 0.0), (5, 0.0), (20, 0.08), (52, 0.0))
AJAR = ((1, 0.2), (23, 0.3), (28, 0.25), (42.9, 0.36), (52, 0.2))
"""Once she has erupted."""
NOT_YET = ((1, -80), (22.5, -80), (22.6, 0), (52, 0))
"""It plays the whole riff unheard until then: its oscillator must stand where that of the bare one does."""
LAID_BARE = ((1, 0.6), (5, 0.72), (20, 0.82), (21, 0.85), (23, 0.92), (42.9, 1), (43, 0.8), (52, 0.8))

# The cello: the mountain itself, low and slow, and one phrase as she stands stunned.
STEP = 'mf D2:3 r:1 | D2:3 r:1 | D2:3 Eb2:1 | D2:3 r:1'
STRAIN = 'mf D2:1 Eb2:1 F2:1 Ab2:.5 r:.5 |  ff A2:3 r:1'
PHRASE = 'ff D3:2 Eb3:2 | A3:3 F3:1 | Bb3:2 A3:1 F3:1 | G3:2 Eb3:2 | D3:4'
COLD = 'mf Eb2:3 D2:1~ | D2:4 | p Eb2:2 D2:2~ | D2:4 | r:4'
SAID = last_of([line(STEP), line(STRAIN, STRAINS), line(PHRASE, STUNNED[0]), line(COLD, FALLS)])
DYNAMICS = ((1, 0.62), (4.8, 0.85), (5, 0.58), (20.9, 0.72), (21, 0.8), (21.9, 1), (22, 1), (23, 0.98), (25, 1), (27.9, 0.95), (28, 0.8), (42.9, 0.95), (43, 0.85), (45, 0.55), (47, 0.3), (52, 0.3))
GROAN = line('mp D2:4~ | D2:3 r:1 | r:4 | Eb2:2 D2:2 | D2:4~ | D2:3 r:1 | r:4 | Eb2:4 | D2:4~ | D2:3 r:1 | r:4 | Ab2:2 A2:2 | mf D2:4~ | D2:3 r:1 | D2:4 | Eb2:4', WALKS[0])
SAWN = {'a': "D2' . D2 D2 D2 . Eb2' . D2 . D2 D2 F2' . Eb2 .", 'b': "D2' . D2 D2 A2' . D2 . Ab2' . A2 D2 F2' . Eb2 .", 'e': "Eb2' . Eb2 Eb2 Eb2 . F2' . Eb2 . Eb2 Eb2 Bb2' . F2 .", 'g': "C2' . C2 C2 C2 . Eb2' . C2 . C2 C2 G2' . Eb2 .",
        'f': "Bb1' . Bb1 Bb1 Bb1 . D2' . Bb1 . Bb1 Bb1 F2' . D2 ."}
SAWS = riffs(BARE[0], 'a b e a a b g e a b e a f g a', SAWN, 0.62, 0.9)

LIMPS = ['a... ..0. .... ....', 'a... .... ..0. ....', 'a... ..0. .... ....', 'a... .... ..0. ..0.']
ONE_SLAB = ['.... .... a... ....']
STUMBLES = ['a... a..0 a... a...', 'a... a... a.0. a...']
SPARSE = ['.... .... .... ....', '.... .... .... a..0']
HEAVED = ['.... .... a... ....', '.... .... a... ..0.', '.... .... a... ....', '...0 .... a... 0...']
TUMBLE = ['.... .... .... ....', '.... .... .... ....', '.... .... .... ....', '.... .... ...0 0000']
"""Five strokes on five sixteenths, 111 ms apart: so the plates come down in `boss.caldera.opens`."""
CLICKS = ['0..0 ..0. .0.. 0..0', '..0. .0.. 0..0 ..0.', '.0.. 0..0 ..0. .0..']
"""One in three sixteenths, so it comes round in three bars."""


def drums(straight, raging, slabs, clicks, hard, kick=-19.5, bare=0):
    """Three times over: behind stone as she walks, whole while she stands stunned, and then ajar, with what is bright in `open`."""
    on, low, mid, high = G.steps, drum('A1', BARS), drum('D3', BARS), drum('A3', BARS)
    placed = CLAP if straight else ONE_SLAB
    beaten = FOUR if straight else STUMBLES
    steps = [Note(beat(b), 1, pitch('A1'), v) for b, v in ((1, 0.8), (2, 0.6), (3, 0.7), (4, 0.7))]
    walked = on(WALKS[0], WALKS[1] - 1, FOUR, low, velocity=0.7) + on(WALKS[1], WALKS[1], ['a... a... a... ....'], low, velocity=0.7) if straight else on(*WALKS, LIMPS, low, velocity=0.7)
    deep_kicks = steps + walked
    kicks, late_kicks = on(*STUNNED, FOUR, low, velocity=0.74) + [Note(beat(FALLS), 1, pitch('A1'), 0.9)], on(*BARE, beaten, low, velocity=0.76)
    deep_plates = on(WALKS[0] + (4 if straight else 0), WALKS[1], placed, mid, velocity=0.56)
    plates, late_plates = on(*STUNNED, CLAP, mid, velocity=0.68), on(*BARE, raging, mid, velocity=0.68)
    fell = on(*WALKS, TUMBLE, high, velocity=0.44) + on(*BARE, TUMBLE[1:] + TUMBLE[:1], high, velocity=0.55)
    plates = plates + [Note(beat(FALLS) + at, 0.5, pitch(p), v) for at, p, v in ((1.5, 'A2', 0.6), (4, 'D3', 0.5), (7, 'G2', 0.45), (11.5, 'A2', 0.3))]
    ticks = slab(ring=0.03, dust=(900, 3800), dry=1.6)
    parts = [
        Part('kick behind stone', 'base', made.boom(ring=0.26, drop=1.9, knock=0.12), deep_kicks, kick - 2.5, space=None, tone={'highpass': 36, 'lowpass': 700}, pitched=False),
        Part('slabs behind stone', 'base', slab(dust=(180, 700), dry=0.5), deep_plates, slabs - 1.5, space=-13, tone={'highpass': 80, 'lowpass': 900}, pitched=False),
        Part('kick laid bare', 'open', slab(ring=0.03, dust=(700, 4000), dry=1.3), [replace(n, pitch=n.pitch + 24) for n in deep_kicks + late_kicks if n.start >= beat(WALKS[0])], slabs + bare - 9 + 4 * hard, space=None, tone={'highpass': 400}, pitched=False),
        Part('slabs laid bare', 'open', slab(dust=(500, 4200), dry=1.5), deep_plates + late_plates, slabs + bare + 0.5, space=-13, tone={'highpass': 350}, pitched=False),
        Part('kick ajar', 'base', made.boom(ring=0.26, drop=2.7, knock=hard), late_kicks, kick + 0.5, space=None, tone={'highpass': 36, 'lowpass': 1300}, pitched=False),
        Part('slabs ajar', 'base', slab(), late_plates, slabs - 0.5, space=-13, tone={'highpass': 90, 'lowpass': 1400}, pitched=False),
        Part('kick', 'base', made.boom(ring=0.26, drop=2.7, knock=hard), kicks, kick, space=None, tone={'highpass': 36}, pitched=False),
        Part('rumble', 'base', rumble(rolling), [Note(beat(a), (z + 1 - a) * 4, pitch('D1') + 12 * up, v) for a, z, v in ((3, 4, 0.4), (5, 12, 0.6), (13, 20, 0.68), (23, 32, 1), (33, 42, 1)) for up in (0,)], -21.5, space=None, tone={'highpass': 32, 'lowpass': 260}, pitched=False),
        Part('slabs', 'base', slab(), plates, slabs, space=-13, tone={'highpass': 90}, pitched=False),
        Part('tumbling stones', 'base', slab(ring=0.09, dust=(420, 3400)), fell, slabs - 6, pan=0.22, space=-12, tone={'highpass': 150}, pitched=False),
        Part('stone clicks', 'base', ticks, on(WALKS[0] + 4, WALKS[1], CLICKS, high, velocity=0.24) + on(*STUNNED, CLICKS, high, velocity=0.42) + on(*BARE, CLICKS, high, velocity=0.25), clicks, pan=-0.35, space=-15, tone={'highpass': 500}, pitched=False),
        Part('clicks laid bare', 'open', ticks, on(*BARE, CLICKS, high, velocity=0.42), clicks + 1, pan=-0.35, space=-15, tone={'highpass': 500}, pitched=False),
        Part('riser', 'base', made.sweep(90, 2200, hollow=0.8), [Note(beat(3), 8, 60, 0.35), Note(beat(STRAINS), 3.5, 60, 1), Note(beat(BURSTS) + 2, 2, 60, 0.45)], -25.5, space=-8, pitched=False),
        Part('deep hit', 'base', made.boom(ring=2.6, drop=1.1, knock=0.4), [Note(beat(b), 5, pitch('D2'), v) for b, v in ((1, 0.55), (WALKS[0], 0.5), (BURSTS, 1), (RAGES[0], 0.6), (FALLS, 0.55))], -21.5, space=-7, tone={'highpass': 28}, pitched=False),
        Part('the mountain groans', 'base', made.growl(ratio=1.41, index=3.5, bend=5, wobble=0.5), [Note(beat(STRAINS), 3.4, pitch('D2'), 0.9), Note(beat(3), 7, pitch('D2'), 0.35)], -24, pan=-0.15, space=-8, tone={'highpass': 60, 'lowpass': 1800}, pitched=False),
        Part('blast', 'base', Sampled(17, 57, ((1, 0.95), (22, 1), (22.8, 0.55), (23, 0.5), (52, 0.5))), [Note(beat(BURSTS), 3.2, pitch(p), 1.0) for p in ('D2', 'A2', 'D3', 'Eb3')], -16.5, space=-6, lean_ms=-50, tone={'highpass': 60, 'lowpass': 4200}, figure=True),
        Part('fire', 'base', made.shaped(made.hat(ms=2400, low=500, high=5000), lambda beats: np.ones(len(beats))), [Note(beat(BURSTS), 4, 60, 1)], -27.5, space=-7, pitched=False),
        Part('floor falls in', 'base', made.zap(top=700, ms=1800, fall_ms=520), [Note(beat(b), 4, pitch('D2'), v) for b, v in ((BURSTS, 0.9), (FALLS, 0.6))], -32, space=-5, pitched=False),
        Part('sparks', 'open', made.hat(ms=70, low=3600, high=9000), on(*WALKS, OFF_HAT, mid, velocity=0.5) + on(*RAGES, OFF_HAT, mid, velocity=0.6), -32, pan=0.15, space=-18, pitched=False),
        Part('running sparks', 'open', made.hat(ms=24, low=4800, high=10500), on(*WALKS, ['0.00 0.00 0.00 0.00'], mid, velocity=0.42) + on(*RAGES, ['0.00 0.00 0.00 0.00'], mid, velocity=0.54), -36, pan=-0.22, space=-18, pitched=False),
    ]
    if not straight:
        gaps = on(*WALKS, ['.... a... a... a...'], low, velocity=0.62)
        parts.append(Part('kicks that break out', 'open', made.boom(ring=0.26, drop=2.7, knock=hard), gaps, kick - 3, space=None, tone={'highpass': 36}, pitched=False))
    return parts


def acid(level, riff, more=None, beats=0.75, q=9.5, wide=2600):
    """One line in two colours: `shut` and `open` have the same notes and the same oscillator, so the one can take the other's place within a note."""
    how = {'shut': 110, 'wide': wide, 'q': q, 'beats': beats, 'drive': 2.6}

    def colours(name, notes, loud, pan):
        walks = [n for n in notes if n.start < beat(STRAINS)]
        return [
            Part(f'{name} behind stone', 'shut', made.Acid(BEHIND_STONE, wet=0.12, **how), walks, loud - 4.5, pan=pan, space=-16, tone={'highpass': 60, 'lowpass': 800}, figure=True),
            Part(f'{name} ajar', 'shut', made.Acid(AJAR, wet=0.15, decibels=NOT_YET, **how), notes, loud - 5, pan=pan, space=-16, tone={'highpass': 60, 'lowpass': 1700}, figure=True),
            Part(f'{name} laid bare', 'open', made.Acid(LAID_BARE, wet=0.3, **how), notes, loud + 2, pan=pan, space=-13, tone={'highpass': 80, 'lowpass': 7000}, figure=True, doubles=(f'{name} behind stone', f'{name} ajar')),
        ]

    return colours('acid', riff, level, -0.05) + (colours('second acid', more, level - 3.5, 0.35) if more else [])


def mountain(cello, saws=None, groan=None, heat=-30):
    """The bowed part of it, and the heat: a wide dark chord that is heard only while she stands open."""
    aside = beside_the_kick(0.55)
    said = SAID + (GROAN if groan is None else groan)
    parts = [
        Part('cello', 'base', Echoing(17, 42, DYNAMICS, beats=1.5, keep=0.4, wet=0.2), sorted(said, key=lambda n: n.start), cello, pan=0.04, space=-9, lean_ms=-65, tone={'highpass': 50}, lead=True),
        Part('low cellos', 'base', Sampled(41, 49, DYNAMICS), sorted([replace(n, pitch=n.pitch - 12) for n in line(PHRASE, STUNNED[0]) + line(STRAIN, STRAINS)], key=lambda n: n.start), cello - 5, pan=-0.12, space=-8, lean_ms=-140, tone={'highpass': 55}, doubles=('cello',)),
        Part('heat', 'open', made.shaped(made.pad(bright=900, attack=0.05, release=0.4, cents=11, drift=0.7), aside), tuned([Note(beat(b), 4, p, 0.6) for a, z in (WALKS, RAGES) for b in range(a, z + 1) for p in G.high[b]], ((1, 1),)), heat, space=-7, tone={'highpass': 150}, figure=True),
    ]
    if saws:
        parts.append(Part('sawing cellos', 'base', Sampled(41, 48, ((1, 0.95), (51, 0.95))), SAWS, saws, pan=0.24, space=-14, lean_ms=-35, tone={'highpass': 80, 'lowpass': 1500}, figure=True))
    return parts


FIFTHS = {pitch('Bb3'): 'Bb3', pitch('Ab3'): 'Ab3'}
FIVES = [Note(at, 0.2, pitch(p), 0.72 if k % 5 == 0 else 0.5) for a, z in ((9, 20), RAGES) for k, at in enumerate(np.arange(beat(a), beat(z + 1), 0.75)) for p in (('D3', 'Eb3', 'D3', FIFTHS.get(G.high[int(at // 4) + 1][1], 'A3'), 'F3')[k % 5],)]
"""Five notes, each three sixteenths long: it comes round in 15 sixteenths where the first line takes 16."""
GRINDS = line('mf D2:4 | Eb2:2 D2:2 | D2:4 | F2:1 Eb2:1 D2:2 | D2:4 | Eb2:2 D2:2 | D2:4 | Eb2:4 | D2:4 | Eb2:2 D2:2 | F2:1 Eb2:1 D2:2 | Ab2:2 A2:2 | f D2:4 | Eb2:2 D2:2 | D2:2 F2:2 | Eb2:4', WALKS[0])

PRESS = [*drums(True, CLAP, -23, -33, 0.75, bare=-2), *acid(-21, PRESSED), *mountain(-20.5, saws=-27, heat=-28.5)]
TECTONIC = [*drums(False, HEAVED, -21, -34, 0.6, bare=-3), *acid(-21.5, GROUND), *mountain(-20, saws=-25, groan=GRINDS, heat=-28.5)]
HYPNOTIC = [*drums(True, SPARSE, -27, -32, 0.4), *acid(-21, TURNING, FIVES), *mountain(-19.5, heat=-27)]


def of(score, name, span=(1, BARS)):
    return [n for p in score.parts if p.name == name for n in p.notes if beat(span[0]) <= n.start < beat(span[1] + 1)]


CLAIMS = [
    ('shut and open have the same notes', lambda s: of(s, 'acid ajar') == of(s, 'acid laid bare') and of(s, 'acid behind stone') == of(s, 'acid laid bare', (1, WALKS[1]))),
    ('nothing is struck while the mountain strains', lambda s: not any(of(s, name, (STRAINS, STRAINS)) for name in ('kick', 'kick ajar', 'slabs', 'slabs ajar', 'tumbling stones', 'stone clicks', 'rumble'))),
    ('the burst has one low blow, on the bar line', lambda s: [n.start for n in of(s, 'deep hit', (BURSTS, BURSTS))] == [beat(BURSTS)]),
    ('the four kicks are there in every bar once she has erupted', lambda s: {beat(RAGES[0]) + k for k in range(4 * (RAGES[1] + 1 - RAGES[0]))} <= {n.start for n in of(s, 'kick') + of(s, 'kick ajar')}),
    ('the cello has its phrase once', lambda s: motif(of(s, 'cello'), (1, 6, -4)) == [STUNNED[0]]),
    ('no E and no B: it is Phrygian', lambda s: not any(n.pitch % 12 in (4, 11) for p in s.parts if p.pitched for n in p.notes)),
]
ANSWERS = {'rubs': 'E flat over D is the darkness of it', 'outside': 'the riffs keep to their own figure over the ground', 'parallels': 'one line in two colours, and low strings that double it', 'muddy': 'the cello an octave over the low cellos, on purpose'}


def sketch(number, parts, loudness=LOUDNESS):
    return Score(id=f'mus.caldera.sketch.{number}', clock=Clock(bpm=135, bars=BARS), key='D Phrygian', stems=('base', 'shut', 'open'), chords=G.chords, parts=parts, space={'seconds': 2.0, 'dark_hz': 1400}, loudness=loudness, seed=11410 + number,
                 claims=CLAIMS, answers=ANSWERS, once=Once(beat(ENDS + 1), fade=4))


SCORES = {'press': sketch(1, PRESS), 'tectonic': sketch(2, TECTONIC, LOUDNESS - 0.2), 'hypnotic': sketch(3, HYPNOTIC, LOUDNESS + 0.3)}
LISTEN_FOR = {
    'press': 'Straight and hard. Does the acid line break out as her crust opens, and is it shut in again as it slams?',
    'tectonic': 'It limps until she is open. Is she heavier this way, or does it drag?',
    'hypnotic': 'Two acid lines, few stones. Is it still a mountain, or a night in a club?',
}
STANDING = {'FAINT': 'the line behind stone alone, which is never heard without the base', 'CLICK': 'a kick or a slab, while nothing else covers it', 'LATE': 'the riser swells before the first beat'}

if __name__ == '__main__':
    import os

    take, only = asked('M11'), os.environ.get('ONLY', '').split()
    for key, score in SCORES.items():
        if only and key not in only:
            continue
        report(score)
        if take:
            told = {'category': 'music', 'source': 'recipes/M11/caldera_sketches.py', 'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General)', 'listen_for': LISTEN_FOR[key], 'standing': STANDING}
            publish(score, take, {stem: told for stem in score.stems}, mixes=[])
