"""Asks questions about a score, never gives it marks. Each question gets a change or a written reason in the score's
`answers`, keyed by the question's name; what has neither is printed as OPEN.

The questions follow the score review of owoevan-dev/music-skill (MIT): sustained minor seconds and ninths, notes
outside the chord that no step resolves, parallel fifths and octaves, muddy low intervals, how often chords change, a
melody that never restates itself.
"""

from itertools import combinations

from .clock import BEATS_PER_BAR
from .notation import name

PITCH_CLASS = {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}
LOW_LIMITS = {1: 52, 2: 51, 3: 48, 4: 46, 5: 46, 6: 47, 7: 34, 8: 43, 9: 41, 10: 41, 11: 41}


def place(beat):
    return f'{int(beat // BEATS_PER_BAR) + 1}.{beat % BEATS_PER_BAR + 1:g}'


def _tones(text):
    return {PITCH_CLASS[c] for c in text.split('/')[0].split()}


def chord_at(score, beat):
    spans = score.chords[int(beat // BEATS_PER_BAR) + 1]
    return _tones([tones for start, tones in spans if start <= beat % BEATS_PER_BAR + 1e-6][-1])


def _pitched(score):
    return [p for p in score.parts if p.pitched]


def rubs(score):
    notes = sorted(((n, p.name) for p in _pitched(score) for n in p.notes), key=lambda x: x[0].start)
    found = []
    for i, (a, part) in enumerate(notes):
        for b, other in notes[i + 1 :]:
            if b.start >= a.end:
                break
            overlap = min(a.end, b.end) - b.start
            if abs(a.pitch - b.pitch) in (1, 13) and overlap >= 0.5 and max(a.length, b.length) >= 0.75:
                found.append(f'{place(b.start)} {part} {name(a.pitch)} / {other} {name(b.pitch)} for {overlap:g}')
    return found


def outside(score):
    found = []
    for p in _pitched(score):
        chordal = len({n.start for n in p.notes}) < len(p.notes)
        for i, n in enumerate(p.notes):
            tones = chord_at(score, n.start)
            if n.length < 0.99 and n.start % 1 or n.pitch % 12 in tones:
                continue
            end = n.end
            after = []
            for m in p.notes[i + 1 :]:
                if m.start - end > 1:
                    break
                if m.pitch == n.pitch:
                    end = m.end
                elif m.start >= end - 0.01:
                    after.append(m)
            if not any(0 < abs(m.pitch - n.pitch) <= 2 for m in (after if chordal else after[:1])):
                found.append(f'{place(n.start)} {p.name} {name(n.pitch)} for {n.length:g}')
    return found


def _outer(part, top):
    """The highest or lowest pitch that sounds at each onset of the part, and when it ends."""
    line = {}
    for start in {n.start for n in part.notes}:
        sounding = [(n.pitch if top else -n.pitch, n.end) for n in part.notes if n.start <= start + 1e-6 < n.end]
        height, end = max(sounding)
        line[start] = (abs(height), end)
    return line


def parallels(score):
    lines = [(p, end, _outer(p, top)) for p in _pitched(score) if not p.figure for end, top in ((' top', True), (' low', False))]
    lines = [x for i, x in enumerate(lines) if not i % 2 or x[2] != lines[i - 1][2]]
    found = []
    for (p, a, one), (q, b, two) in combinations(lines, 2):
        if p is q or p.name in q.doubles or q.name in p.doubles:
            continue
        shared = sorted(one.keys() & two.keys())
        for s, e in zip(shared, shared[1:]):
            if any(s < x < e for x in one.keys() | two.keys()):
                continue
            if e - min(one[s][1], two[s][1]) > 0.5:
                continue
            (a1, _), (b1, _), (a2, _), (b2, _) = one[s], two[s], one[e], two[e]
            apart = abs(a1 - b1) % 12
            if (a2 - a1) * (b2 - b1) > 0 and apart == abs(a2 - b2) % 12 and apart in (0, 7):
                kind = 'fifths' if apart else 'octaves'
                found.append(f'{place(s)}-{place(e)} {kind} {p.name}{a} and {q.name}{b}')
    return found


def muddy(score):
    notes = [(n, p.name) for p in _pitched(score) for n in p.notes if n.pitch < 60]
    found = set()
    for (a, part), (b, other) in combinations(notes, 2):
        low, gap = min(a.pitch, b.pitch), abs(a.pitch - b.pitch)
        overlap = min(a.end, b.end) - max(a.start, b.start)
        if overlap >= 0.5 and low < LOW_LIMITS.get(gap, 0):
            found.add(f'{place(max(a.start, b.start))} {name(low)} + {gap} ({part}, {other})')
    return sorted(found, key=lambda t: [float(x) for x in t.split()[0].split('.', 1)])


def melody(score):
    lines = []
    for p in score.parts:
        if not p.lead:
            continue
        shapes, restated = {}, 0
        for bar in range(1, score.clock.bars + 1):
            own = [n for n in p.notes if n.start // BEATS_PER_BAR + 1 == bar]
            shape = tuple((n.start % BEATS_PER_BAR, n.length) for n in own)
            if len(own) > 1:
                restated += shape in shapes
                shapes[shape] = bar
        leaps = [abs(b.pitch - a.pitch) for a, b in zip(p.notes, p.notes[1:])]
        run, longest = 0, 0
        for a, b in zip(p.notes, p.notes[1:]):
            run = run + a.length if b.start - a.end < 0.25 else 0
            longest = max(longest, run)
        top = max(n.pitch for n in p.notes)
        lines.append(
            f'{p.name}: {len(p.notes)} notes, {len(shapes)} rhythms a bar, {restated} bars restate one; '
            f'steps {sum(x <= 2 for x in leaps)}, leaps over a third {sum(x > 4 for x in leaps)}; '
            f'longest run without a rest {longest:g} beats; '
            f'top {name(top)} at {", ".join(place(n.start) for n in p.notes if n.pitch == top)}'
        )
    return lines


def motif(notes, intervals, lengths=None):
    """The bars where a line states a shape of semitones between its notes, and optionally its lengths."""
    found = []
    for i in range(len(notes) - len(intervals)):
        window = notes[i : i + len(intervals) + 1]
        steps = [b.pitch - a.pitch for a, b in zip(window, window[1:])]
        if steps == list(intervals) and (lengths is None or [n.length for n in window] == list(lengths)):
            found.append(int(window[0].start // BEATS_PER_BAR) + 1)
    return found


def density(score):
    rows = []
    for stem in score.stems:
        counts = [0] * score.clock.bars
        for p in score.parts:
            if p.stem == stem:
                for start in {n.start for n in p.notes}:
                    counts[int(start // BEATS_PER_BAR)] += 1
        rows.append(f'{stem:7}' + ' '.join(f'{c:2}' for c in counts))
    return rows


def report(score):
    print(f'== {score.id}: questions')
    changes = sum(len(spans) for spans in score.chords.values())
    print(f'chords: {changes} in {score.clock.bars} bars')
    print(*melody(score), sep='\n')
    print('onsets a bar', *density(score), sep='\n')
    for question, ask in (('rubs', rubs), ('outside', outside), ('parallels', parallels), ('muddy', muddy)):
        found = ask(score)
        answer = score.answers.get(question, 'OPEN') if found else 'none'
        print(f'{question}: {len(found)} -> {answer}')
        for item in found:
            print('   ', item)
    print('== the plan against the notes')
    for claim, kept in score.claims:
        print('  yes ' if kept(score) else '  NO  ', claim)
