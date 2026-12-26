"""Lays the Keeper's music under his fight, as the game would play it, with time turned back in the music.

    JTD_AUDITION=... python -m recipes.M3.keeper_in_his_fight <repo> <take folder> <out folder>

It needs `target/sound/KeeperUnderFire.wav` and its list (`td.SoundPreview scene=KeeperUnderFire`), and that run's own output as
`target/fire.log`. The fight is the game's mix; the music is laid under it here, by the rules of `td.sound.mix`: the master at
-6 dB, and 8 dB off while a sound calls that the player should not miss.

WHILE TIME TURNS BACK all of the music runs backward from where it is, at its own pitch and speed, and goes on forward from where
that brought it. The Keeper's own gesture is over it then, so the music gives way by less.
EVERY PHASE BEGINS IN STEP, and the turn of time before it is what makes that possible. Where the turn begins, the music jumps to the
nearest place from which, running backward, it comes to a bar line just as the turn ends: at most half a bar, and hidden by the
flip. So the beat runs through the turn into the first kick of the next phase.
There it is cut to the next.
AS HE FALLS it fades for as long as the game stands still, and gives way to nothing, for that would be heard as a cut: half of it is
left as he bursts, and it is gone with the hand that sweeps the hours out.

It is written a second time as `.alone`: the same music at the same level, without the fight and without giving way to it.
"""

import re
import subprocess
import sys
from pathlib import Path

import numpy as np
import soundfile

from tools import sounds

RATE = 44_100
BAR = 3 * RATE
MASTER, DUCKED, DUCKED_IN_TURN = -6, -8, -3
STATES = ('walk', 'stand', 'turned')
JOIN = round(0.03 * RATE)


def gain(db):
    return 10 ** (db / 20)


def read_fight(repo):
    """The standstills as (from, to), when he came to each phase, and the standstill of his fall."""
    still, turns, phase, killed = None, [], {}, None
    for text in (repo / 'target/fire.log').read_text(encoding='utf-8', errors='replace').splitlines():
        if not (found := re.match(r'\s*(\d+\.\d+)  tick \d+\s+(.*)', text)):
            continue
        at, told = float(found[1]), found[2].strip()
        if told == 'the game stands still':
            still = at
        elif told == 'the game goes on':
            turns.append((still, at))
        elif number := re.match(r'KEEPER \d+ in phase (\d)', told):
            phase.setdefault(int(number[1]), at)
        elif re.match(r'KEEPER \d+ is KILLED', told):
            killed = at
    fall = next(t for t in turns if t[0] >= killed)
    return [t for t in turns if t[0] < killed], phase, fall


def calls(repo, length):
    """Where a sound is played that music gives way to."""
    rules = (repo / 'src/main/java/td/sound/mix/CueRules.java').read_text(encoding='utf-8')
    calling = {name.lower().replace('_', '.') for name in re.findall(r'row\(Cue\.(\w+), (?:always|announced)\(\)', rules)}
    called = np.zeros(length, bool)
    for text in (repo / 'target/sound/KeeperUnderFire.cues.tsv').read_text(encoding='utf-8').splitlines()[1:]:
        _, frame, cue, _, came = text.split('\t')[:5]
        if cue in calling and came == 'played':
            file = next(iter(sorted((repo / 'src/main/resources/sound').glob(f'{cue}.1.*'))))
            called[int(frame) : int(frame) + round(soundfile.info(file).duration * RATE)] = True
    return called


def glide(target, down, up, start):
    """Follows `target` at so many units a sample downward and upward, looked at every 5 ms."""
    step = RATE // 200
    points = target[::step]
    now, out = start, np.empty(len(points))
    for i, wanted in enumerate(points):
        now = max(wanted, now - down * step) if wanted < now else min(wanted, now + up * step)
        out[i] = now
    return np.interp(np.arange(len(target)), np.arange(len(points)) * step, out)


def switch(on, seconds):
    """1 where it is on and 0 where not, and so long between the two."""
    return glide(on.astype(float), 1 / (seconds * RATE), 1 / (seconds * RATE), float(on[0]))


def positions(length, begins, turns, stand, last, loop):
    """Where in the loop each sample is taken from, and whether time is turned back there."""
    step = np.ones(length)
    back = np.zeros(length, bool)
    for start, end in turns:
        back[start:end] = True
    step[back] = -1
    at = np.cumsum(step) - np.cumsum(step)[begins]
    # Each jump is made where time begins to turn, so that what is heard as it goes on again is in step.
    for change in (stand, last):
        begins_to_turn = next(start for start, end in turns if end == change)
        meets = at[change - 1] - 1
        at[begins_to_turn:] += round(meets / BAR) * BAR - meets
    at[last:] -= at[last]
    return at.astype(np.int64) % loop, back


def mix(repo, take, out):
    fight, rate = soundfile.read(repo / 'target/sound/KeeperUnderFire.wav', always_2d=True)
    assert rate == RATE
    length = len(fight)
    seconds, phase, fall = read_fight(repo)
    turns = [(round(a * RATE), round(b * RATE)) for a, b in seconds]
    begins, (falls, gone) = round(phase[0] * RATE), (round(t * RATE) for t in fall)
    stand, last = (next(end for (_, end) in turns if end > phase[n] * RATE) for n in (1, 2))
    stems = {name: soundfile.read(take / f'mus.keeper.{name}.wav')[0] for name in STATES}
    loop = len(stems['walk'])
    at, back = positions(length, begins, turns, stand, last, loop)
    now = np.arange(length)
    lowest = np.where(back, gain(DUCKED_IN_TURN), np.where(calls(repo, length), gain(DUCKED), 1.0))
    lowest[falls:] = lowest[falls - 1]
    duck = glide(lowest, (1 - gain(DUCKED)) / (0.02 * RATE), (1 - gain(DUCKED)) / (0.5 * RATE), 1.0)
    fades = np.cos(np.clip((now - falls) / (gone - falls), 0, 1) * np.pi / 2) ** 2
    lives = switch(now >= begins, 0.06) * fades
    for start, end in turns:
        print(f'  turn at {start / RATE:.2f} s for {(end - start) / RATE:.2f} s: {(end - start) * 2 / BAR:.3f} bars behind'
              + (', and he stands' if end == stand else ', and the last begins' if end == last else ''))
    print(f'  he falls at {falls / RATE:.2f} s: {[round(20 * np.log10(fades[falls + round(t * RATE)] + 1e-6)) for t in (0.9, 1.8, 2.7, 3.3, 3.59)]} dB after 0.9, 1.8, 2.7, 3.3 and 3.59 s')
    music = np.zeros((length, 2))
    ramp = np.sin(np.linspace(0, np.pi / 2, JOIN))[:, None]
    spans = list(zip(STATES, (0, stand, last), (stand, last, length)))
    for i, (state, start, end) in enumerate(spans):
        music[start:end] = stems[state][at[start:end]]
        if i:
            # What sounded before runs on as it ran, backward, under the first of what begins.
            before = (at[start - 1] - np.arange(1, JOIN + 1)) % loop
            music[start : start + JOIN] = music[start : start + JOIN] * ramp + stems[STATES[i - 1]][before] * ramp[::-1]
    glass = next(start for start, end in turns if end == last)
    for jump, state in ((next(start for start, end in turns if end == stand), 'walk'), (glass, 'stand')):
        before = (at[jump - 1] - np.arange(1, JOIN + 1)) % loop
        music[jump : jump + JOIN] = music[jump : jump + JOIN] * ramp**2 + stems[state][before] * (1 - ramp**2)
    alone = music * (lives * gain(MASTER))[:, None]
    under = alone * duck[:, None]
    whole = fight + under
    for state, a, b in (('walk', begins, stand), ('stand', stand, last), ('turned', last, falls)):
        print(f'  {state}: the music {sounds.loudness(alone[a:b], RATE, True)[1]:.1f} LUFS, beside the fight {level(under[a:b]) - level(fight[a:b]):+.1f} dB')
    flips = [t for turn in turns for t in turn] + [stand + JOIN, last + JOIN]
    steps = np.abs(np.diff(alone, axis=0)).max(axis=1)
    print(f'  peak {np.abs(whole).max():.2f}, largest step at a flip or a join {max(steps[f - 3 : f + 3].max() for f in flips):.4f}, '
          f'1 in 1000 steps by {np.percentile(steps[begins:falls], 99.9):.4f}')
    out.mkdir(parents=True, exist_ok=True)
    for name, sound in (('keeper', whole), ('keeper.alone', alone)):
        soundfile.write(out / f'{name}.wav', sound / max(1, np.abs(sound).max() / 0.97), RATE, subtype='PCM_16')
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', out / f'{name}.wav', '-b:a', '160k', out / f'{name}.mp3'], check=True)


def level(sound):
    return 10 * np.log10((sound**2).mean() + 1e-12)


if __name__ == '__main__':
    mix(*map(Path, sys.argv[1:4]))
