"""Keeps the takes of every round safe outside this checkout: python docs/features/sound/tools/takes.py pack | unpack

audition/set1/ is in no commit of the game. audition/takes/ is a clone of the private repository jtd-sound, which holds the rounds
as FLAC, without loss, beside their manifests; not the drafts nor the model's raw renders, which the recipes make again.
pack brings the clone in step with set1, for a commit and a push there. unpack writes into set1 what is missing, and never over
a take that differs: exit code 1 names it.
"""
import shutil
import sys
from concurrent.futures import ThreadPoolExecutor

import numpy as np
import soundfile

from records import AUDITION, SET, SOUND

TAKES = AUDITION / "takes"


def main():
    if sys.argv[1:] not in (["pack"], ["unpack"]):
        sys.exit(__doc__)
    if not (TAKES / ".git").exists():
        sys.exit(f"{TAKES} is no clone: git clone git@github.com:bicanjirka/jtd-sound.git {TAKES}")
    sys.exit(pack() if sys.argv[1] == "pack" else unpack())


def pack():
    waves = {path.relative_to(SET).with_suffix(".flac"): path for path in SET.glob("*/r[0-9]*/**/*.wav")}
    if not waves:
        sys.exit(f"{SET} holds no takes: unpack is the other way")
    written = sum(each(lambda name: put(waves[name], TAKES / name, "FLAC"), waves))
    gone = [path for path in TAKES.glob("*/r[0-9]*/**/*.flac") if path.relative_to(TAKES) not in waves]
    for path in gone:
        path.unlink()
    for path in {SET / name.parts[0] / "manifest.json" for name in waves}:
        shutil.copyfile(path, TAKES / path.relative_to(SET))
    print(f"{len(waves)} takes, {written} of them new or changed, {len(gone)} gone, in {TAKES}")
    return 0


def unpack():
    packed = {path.relative_to(TAKES).with_suffix(".wav"): path for path in TAKES.glob("*/r[0-9]*/**/*.flac")}
    kept = [name for name in packed if (SET / name).exists()]
    other = [name for name, same in zip(kept, each(lambda name: alike(packed[name], SET / name), kept)) if not same]
    each(lambda name: put(packed[name], SET / name, "WAV"), packed.keys() - set(kept))
    for path in TAKES.glob("*/manifest.json"):
        target = SET / path.relative_to(TAKES)
        if not target.exists():
            shutil.copyfile(path, target)
        elif target.read_bytes() != path.read_bytes():
            other.append(path.relative_to(TAKES))
    print(f"{len(packed)} takes, {len(packed) - len(kept)} of them written into {SET}")
    for name in other:
        print("LEFT AS IT IS, another in jtd-sound:", name.as_posix())
    return 1 if other else 0


def each(act, names):
    with ThreadPoolExecutor(4) as threads:
        return list(threads.map(act, names))


def alike(one, other):
    (a, rate), (b, other_rate) = soundfile.read(one, dtype="int16"), soundfile.read(other, dtype="int16")
    return rate == other_rate and np.array_equal(a, b)


def put(source, target, form):
    """Writes `source` as `target` and reads it back; False where that sound is there already."""
    if soundfile.info(source).subtype != "PCM_16":
        sys.exit(f"{source} is not 16 bit, so nothing may round it")
    if target.exists() and alike(source, target):
        return False
    target.parent.mkdir(parents=True, exist_ok=True)
    samples, rate = soundfile.read(source, dtype="int16")
    soundfile.write(target, samples, rate, subtype="PCM_16", format=form)
    if not alike(source, target):
        sys.exit(f"{target} is not the sound of {source}")
    return True


if __name__ == "__main__":
    main()
