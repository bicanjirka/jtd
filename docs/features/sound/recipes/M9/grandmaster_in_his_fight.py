"""Lays each of the Grandmaster's sketches under the film of his fight, as the game would play it, before the game can.

    JTD_AUDITION=... python -m recipes.M9.grandmaster_in_his_fight <repo> <take folder> <out folder> [<sketch number>...]

It needs `target/sound/step.wav`, `.film.mp4` and `.cues.tsv` of `td.SoundPreview scene=GrandmasterInStep film name=step`, played with the level's own
music silenced (a silent `mus.siege.bed.1.wav` and `mus.swarm.bed.1.wav` in the folder that `-Djtd.sound.folder` names). The first bar begins as he comes on the board; the music is mixed by the rules of `td.sound.mix`: the master at -6 dB, and 8 dB off while a
sound calls that the player should not miss. `alone` is the same music at the same level without the fight, giving way to nothing.
"""

import re
import subprocess
import sys
from pathlib import Path

import numpy as np
import soundfile

from recipes.M3.keeper_in_his_fight import DUCKED, MASTER, RATE, gain, glide, level


def calls(repo, length):
    """Where a sound is played that music gives way to, and when he comes."""
    rules = (repo / 'src/main/java/td/sound/mix/CueRules.java').read_text(encoding='utf-8')
    calling = {name.lower().replace('_', '.') for name in re.findall(r'row\(Cue\.(\w+), (?:always|announced)\(\)', rules)}
    called, comes = np.zeros(length, bool), None
    for text in (repo / 'target/sound/step.cues.tsv').read_text(encoding='utf-8').splitlines()[1:]:
        _, frame, cue, _, came = text.split('\t')[:5]
        if cue == 'boss.king.arrive':
            comes = int(frame)
        if cue in calling and came == 'played':
            file = next(iter(sorted((repo / 'src/main/resources/sound').glob(f'{cue}.1.*'))))
            called[int(frame) : int(frame) + round(soundfile.info(file).duration * RATE)] = True
    return called, comes


def mix(repo, take, out, number):
    fight, rate = soundfile.read(repo / 'target/sound/step.wav', always_2d=True)
    assert rate == RATE
    called, comes = calls(repo, len(fight))
    sketch = soundfile.read(take / f'mus.grandmaster.sketch.{number}.fight.wav', always_2d=True)[0][: len(fight) - comes]
    music = np.zeros_like(fight)
    music[comes : comes + len(sketch)] = sketch * gain(MASTER)
    duck = glide(np.where(called, gain(DUCKED), 1.0), (1 - gain(DUCKED)) / (0.02 * RATE), (1 - gain(DUCKED)) / (0.5 * RATE), 1.0)
    whole = fight + music * duck[:, None]
    played = slice(comes, comes + len(sketch))
    print(f'  {number}: given way to a sound for {called[played].mean():.0%} of the fight, the music {level(music[played]) - level(fight[played]):+.1f} dB beside it, peak {np.abs(whole).max():.2f}')
    out.mkdir(parents=True, exist_ok=True)
    for name, sound in (('fight', whole), ('alone', music)):
        heard = out / f'{name}.{number}.wav'
        soundfile.write(heard, sound / max(1, np.abs(sound).max() / 0.97), RATE, subtype='PCM_16')
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', repo / 'target/sound/step.film.mp4', '-i', heard, '-map', '0:v', '-map', '1:a', '-map_metadata', '-1', '-c:v', 'copy', '-c:a', 'aac', '-b:a', '160k', '-shortest',
                        '-movflags', '+faststart', out / f'{name}.{number}.mp4'], check=True)
        heard.unlink()


if __name__ == '__main__':
    for each in sys.argv[4:] or ('1', '2', '3'):
        mix(*map(Path, sys.argv[1:4]), each)
