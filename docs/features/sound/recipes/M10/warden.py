"""The Warden's fight as the game plays it: the track of `warden_neuro.py` that the owner kept, cut where the fight may turn.

    JTD_AUDITION=... python -m recipes.M10.warden [draft | <round>] [--again]

A phase lasts for as long as the fight stays in it, so each comes round. Nothing is composed anew: every bar is the kept track's own, sample for sample, but for `breaks`.

  file     bars                    heard
  intro    1-4                     she comes
  walks    5-20                    until her first seal, on and on
  sealed   21-27, then 22-27       while she lies sealed, 10 seconds at the game's normal speed, from its first note each time. At a faster speed it is left sooner. What follows the seven bars is
                                   heard only where the game is a moment late, or paused: its opening blow must not come then
  again    28-35, then 13-20       between her seals. The second eight bars are her first walk's, so that it does not come round every eleven seconds
  breaks   36-37, two beats less   the game stands still before her frenzy: 2.4 seconds, of which six beats are 2.14 and the beat the music waits for is 0.18 on average
  runs     38-69                   her frenzy, on and on
  end      70-75                   she falls

HOW A LOOP COMES ROUND. Where the kept track goes on to something new it has just stopped, so there it can be cut. The last beats of a walk, but for a sixteenth in which its bass ends, are those that led into it in the track, with
the crash that runs backwards into its first bar; the last beat of the run is the silence before the run. So each loop begins again as it began.
"""

from concurrent.futures import ProcessPoolExecutor
from dataclasses import replace

import numpy as np

from recipes.M10.warden_neuro import AGAIN, COMES, FALLS, GAP, RUNS, SCORE, SEALED, STANDING, TURNS, WALKS, beat
from recipes.music.force import Bus
from recipes.music.review import report
from recipes.music.score import asked, enter, pcm, render

ID = 'mus.warden'
SHORTER = 2
"""How many beats her standstill has less than in the track."""
JOIN_MS, OPENING_MS = 40, 1
LEADS_IN = 1.75
"""How many of the beats before a walk stand at its end: its own bass holds until then."""

FROM, TO = beat(TURNS[0]), beat(TURNS[1] + 1)
LOOPS = {
    'walks': ((beat(WALKS[0]), beat(WALKS[1] + 1) - LEADS_IN), (beat(WALKS[0]) - LEADS_IN, beat(WALKS[0]))),
    'sealed': ((beat(SEALED[0]), beat(SEALED[1] + 1)), (beat(SEALED[0] + 1), beat(SEALED[1] + 1))),
    'again': ((beat(AGAIN[0]), beat(AGAIN[1] + 1)), (beat(WALKS[0] + 8), beat(WALKS[1] + 1) - LEADS_IN), (beat(AGAIN[0]) - LEADS_IN, beat(AGAIN[0]))),
    'runs': ((beat(RUNS[0]), beat(RUNS[1] + 1) - 1), GAP),
}
"""The stretches of the track that each loop is made of, in beats."""
ONCE = {'intro': (beat(COMES[0]), beat(COMES[1] + 1), 0.01), 'breaks': (FROM + SHORTER, TO, 0.01), 'end': (beat(FALLS[0]), beat(FALLS[1] + 1), 4)}
"""What is heard once: its stretch, and over how many beats it fades."""


def sooner(part):
    """`part` with a shorter standstill: her call and the blow under it come later in it, and of all else the beginning is left out."""
    if isinstance(part.voice, Bus):
        inside = Bus([sooner(p) for p in part.voice.parts], part.voice.chain, part.voice.seed, part.voice.space)
        return replace(part, voice=inside, notes=inside.notes())
    begins = FROM + SHORTER
    notes = []
    for note in part.notes:
        ends = note.start + note.length
        if not FROM <= note.start < TO:
            notes.append(note)
        elif part.name in ('cello', 'impact'):
            notes.append(replace(note, start=note.start + SHORTER, length=min(note.length, GAP[0] - note.start - SHORTER)))
        elif ends > begins:
            start = max(note.start, begins)
            notes.append(replace(note, start=start, length=ends - start))
    return replace(part, notes=notes)


SOONER = replace(SCORE, parts=[sooner(p) for p in SCORE.parts])


def whole(which):
    return render({'kept': SCORE, 'sooner': SOONER}[which])[0]['fight']


def joined(sound, stretches, clock):
    """The stretches one after another, and round again: each goes over into what stands before the next one in the track, so nothing jumps."""
    join = clock.at(0, JOIN_MS)
    over = np.linspace(0, 1, join)[:, None]
    pieces = []
    for (start, end), (following, _) in zip(stretches, stretches[1:] + stretches[:1]):
        piece = sound[clock.at(start) : clock.at(end)].copy()
        if following != end:
            piece[-join:] = piece[-join:] * (1 - over) + sound[clock.at(following) - join : clock.at(following)] * over
        pieces.append(piece)
    return np.concatenate(pieces)


def once(sound, start, end, fade, clock):
    sound = sound[clock.at(start) : clock.at(end)].copy()
    opening, fade = clock.at(0, OPENING_MS), clock.at(fade)
    sound[:opening] *= np.linspace(0, 1, opening)[:, None]
    sound[-fade:] *= np.cos(np.linspace(0, np.pi / 2, fade))[:, None] ** 2
    return sound


def files(kept, shorter, clock):
    cut = {name: joined(kept, stretches, clock) for name, stretches in LOOPS.items()}
    return cut | {name: once(shorter if name == 'breaks' else kept, *told, clock) for name, told in ONCE.items()}


def bars(name):
    return sum(z - a for a, z in LOOPS[name]) / 4 if name in LOOPS else (ONCE[name][1] - ONCE[name][0]) / 4


CLAIMS = [
    ('each loop has whole bars', lambda: [bars(name) for name in ('walks', 'sealed', 'again', 'runs')] == [16, 13, 16, 32]),
    ('the first stretch of her sealed music lasts as long as her seal', lambda: abs((LOOPS['sealed'][0][1] - LOOPS['sealed'][0][0]) * 60 / SCORE.clock.bpm - 10) < 1e-9),
    ('six beats of standstill, the last of them silent', lambda: bars('breaks') * 4 == 6 and TO - GAP[0] == 1),
]
LISTEN_FOR = {
    'intro': 'She comes.', 'walks': 'Does it come round after 23 seconds without a jolt?', 'sealed': 'She lies sealed.', 'again': 'Between her seals: do its second eight bars, her first walk again, follow well?',
    'breaks': 'The standstill before her frenzy, two beats shorter than you heard it.', 'runs': 'After 46 seconds one silent beat, and the riff begins anew.', 'end': 'She falls.'}
LEADS_OVER = {'intro': 'she walks on the beat where it ends', 'breaks': 'it ends in the silence before the run'}

if __name__ == '__main__':
    take = asked('M10')
    report(SOONER)
    failed = [told for told, holds in CLAIMS if not holds()]
    if failed:
        raise SystemExit(f'does not hold: {failed}')
    if take:
        with ProcessPoolExecutor(2) as beside:
            kept, shorter = beside.map(whole, ('kept', 'sooner'))
        cut = files(kept, shorter, SCORE.clock)
        take.save({f'{ID}.{name}.wav': pcm(sound, [SCORE.seed, i]) for i, (name, sound) in enumerate(cut.items())}, SCORE.clock.rate)
        for name in cut:
            told = {'category': 'music', 'set': ID, 'stem': name, 'bars': bars(name), 'bpm': SCORE.clock.bpm, 'key': SCORE.key, 'source': 'recipes/M10/warden.py',
                    'licence': 'PolyForm-Noncommercial-1.0.0; its sampled instruments MIT (MuseScore_General), its drum recordings CC0 1.0 (Big Rusty Drums, Karoryfer Samples)', 'listen_for': LISTEN_FOR[name],
                    'kind': 'loop' if name in LOOPS else 'one-shot', 'heard': 'always' if name in LOOPS else 'r', 'standing': STANDING | ({'CUT TAIL': LEADS_OVER[name]} if name in LEADS_OVER else {})}
            enter(take, SCORE, f'{ID}.{name}', told)
