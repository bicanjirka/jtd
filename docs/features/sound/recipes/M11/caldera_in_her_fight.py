"""Lays each of the Caldera's sketches under the film of her fight, as the game would play it, before the game can.

    JTD_AUDITION=... python -m recipes.M11.caldera_in_her_fight <repo> <take folder> <out folder> [<sketch number>...]

It needs `.wav`, `.film.mp4` and `.cues.tsv` in `target/sound` of two runs of `td.SoundPreview`: `scene=CalderaInStep film name=step`, and `scene=CalderaSeldomFrozen film name=seldom`
for a player who hardly ever freezes her. The files of the second are called `seldom.<number>`, and there is no `alone` of it. The first bar begins as she comes on the
board. `base` always sounds; from each `boss.caldera.opens` to its `shuts`, and while the game stands still, `open` sounds, else `shut`. The rest goes by the rules
of `td.sound.mix`: the master at -6 dB, and 8 dB off while a sound calls that the player should not miss. Hers are left out of that, as the game does it now too:
the music would step back at the very moment it is to break out. `alone` is the same music without the fight, giving way to nothing.
"""

import re
import subprocess
import sys
from pathlib import Path

import numpy as np
import soundfile
from scipy import signal

from recipes.M3.keeper_in_his_fight import DUCKED, MASTER, RATE, gain, glide
from recipes.music.score import integrated

OPENS_IN, SHUTS_IN = 0.03, 0.08
"""Seconds in which the one stem gives way to the other."""


def heard(repo, film):
    for text in (repo / f'target/sound/{film}.cues.tsv').read_text(encoding='utf-8').splitlines()[1:]:
        _, frame, cue, _, came = text.split('\t')[:5]
        if came == 'played':
            yield int(frame), cue


def calls(repo, film, length):
    """Where a sound of somebody else's is played that music gives way to."""
    rules = (repo / 'src/main/java/td/sound/mix/CueRules.java').read_text(encoding='utf-8')
    calling = {name.lower().replace('_', '.') for name in re.findall(r'row\(Cue\.(\w+), (?:always|announced)\(\)', rules)}
    called = np.zeros(length, bool)
    for frame, cue in heard(repo, film):
        if cue in calling and not cue.startswith('boss.caldera.'):
            file = next(iter(sorted((repo / 'src/main/resources/sound').glob(f'{cue}.1.*'))))
            called[frame : frame + round(soundfile.info(file).duration * RATE)] = True
    return called


def crust(repo, film, length):
    """Where she stands open, and when she comes, erupts and falls."""
    at = {cue.removeprefix('boss.caldera.'): frame for frame, cue in heard(repo, film) if cue.startswith('boss.caldera.')}
    opened, since = np.zeros(length, bool), None
    for frame, cue in heard(repo, film):
        if cue == 'boss.caldera.opens':
            since = frame
        elif cue in ('boss.caldera.shuts', 'boss.caldera.fall') and since is not None:
            opened[since:frame], since = True, None
        elif cue == 'boss.caldera.lava' and since is not None:
            # She has thrown the cold off, and the pause is over a moment later.
            opened[since : frame + round(1.9 * RATE)], since = True, None
    return opened, at


def mix(repo, take, out, number, film):
    fight, rate = soundfile.read(repo / f'target/sound/{film}.wav', always_2d=True)
    assert rate == RATE
    opened, at = crust(repo, film, len(fight))
    comes = at['arrive']
    stems = {}
    for name in ('base', 'shut', 'open'):
        sound = soundfile.read(take / f'mus.caldera.sketch.{number}.{name}.wav', always_2d=True)[0][: len(fight) - comes]
        stems[name] = np.zeros_like(fight)
        stems[name][comes : comes + len(sound)] = sound
    share = glide(opened.astype(float), 1 / (SHUTS_IN * RATE), 1 / (OPENS_IN * RATE), 0.0)[:, None]
    music = (stems['base'] + stems['shut'] * (1 - share) + stems['open'] * share) * gain(MASTER)
    called = calls(repo, film, len(fight))
    duck = glide(np.where(called, gain(DUCKED), 1.0), (1 - gain(DUCKED)) / (0.02 * RATE), (1 - gain(DUCKED)) / (0.5 * RATE), 1.0)
    whole = fight + music * duck[:, None]
    tell(number, fight, music, whole, opened, at, called)
    out.mkdir(parents=True, exist_ok=True)
    for name, sound in (('fight', whole), ('alone', music)) if film == 'step' else ((film, whole),):
        file = out / f'{name}.{number}.wav'
        soundfile.write(file, sound / max(1, np.abs(sound).max() / 0.97), RATE, subtype='PCM_16')
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', repo / f'target/sound/{film}.film.mp4', '-i', file, '-map', '0:v', '-map', '1:a', '-map_metadata', '-1', '-c:v', 'copy', '-c:a', 'aac', '-b:a', '192k', '-shortest',
                        '-movflags', '+faststart', out / f'{name}.{number}.mp4'], check=True)


EDGES = (20, 45, 65, 90, 140, 250, 500, 1000, 2000, 4000, 8000, 16000)


def tell(number, fight, music, whole, opened, at, called):
    """How the music changes with her crust, and how it stands beside the fight."""
    n = np.arange(len(fight)) / RATE
    come, erupt, falls = at['arrive'] / RATE, at['lava'] / RATE, at['fall'] / RATE
    walk, rage = (n >= come + 14.2) & (n < erupt - 2), (n >= erupt + 1.9) & (n < falls)
    print(f'{number}: music {integrated(music[at["arrive"] : at["fall"]], RATE):.1f} LUFS, {integrated(music[at["arrive"] : at["fall"]], RATE) - integrated(fight[at["arrive"] : at["fall"]], RATE):+.1f} dB beside the fight, given way for {called.mean():.0%}, peak {np.abs(whole).max():.2f}, alone {np.abs(music).max():.2f}')
    print(f'{"":14}   dB ' + ' '.join(f'{e:>6}' for e in EDGES[:-1]))
    for name, where in (('walks shut', walk & ~opened), ('walks open', walk & opened), ('rages shut', rage & ~opened), ('rages open', rage & opened), ('strains', (n >= erupt - 1.75) & (n < erupt - 0.05)), ('bursts', (n >= erupt) & (n < erupt + 1.75))):
        f, p = signal.welch(music[where].mean(axis=1), RATE, nperseg=8192)
        total = p.sum()
        print(f'{name:14}{10 * np.log10((music[where] ** 2).mean() + 1e-12):6.1f} ' + ' '.join(f'{10 * np.log10(p[(f >= a) & (f < b)].sum() / total + 1e-9):6.1f}' for a, b in zip(EDGES, EDGES[1:])))


if __name__ == '__main__':
    for each in sys.argv[4:] or ('4', '5'):
        for film in ('step', 'seldom'):
            mix(*map(Path, sys.argv[1:4]), each, film)
