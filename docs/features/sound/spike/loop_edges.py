"""The seam of every decoded loop beside its master's, by sounds.py. And: does a loop encoded with a second of itself on both sides, and cut to its length after decoding, join better?
From docs/features/sound: audition/.venv/Scripts/python spike/loop_edges.py"""
import subprocess
import sys
from pathlib import Path

import numpy as np
import soundfile

sys.path.insert(0, "tools")
import sounds  # noqa: E402

FOLDER = Path("audition/spike/encoded")
LEAD = 44100

for name in ("mus.ridge.B.danger", "mus.twins.base"):
    x, rate = soundfile.read(FOLDER / f"{name}.wav", dtype="int16")
    long = FOLDER / f"{name}.long.wav"
    soundfile.write(long, np.concatenate([x[-LEAD:], x, x[:LEAD]]), rate, subtype="PCM_16")
    packed = FOLDER / f"{name}.long.oga"
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", long, "-c:a", "libvorbis", "-q:a", "5", "-f", "ogg", packed], check=True)
    y = np.round(soundfile.read(packed)[0] * 32768)[LEAD:LEAD + len(x)]
    plain = np.round(soundfile.read(FOLDER / f"{name}.ogg")[0] * 32768)[:len(x)]
    for way, got in (("master", x.astype(float)), ("as it is", plain), ("with lead", y)):
        print(name, way, "step at the join", got[0] - got[-1], "error RMS in 256 frames before, after:",
              np.round([np.sqrt(np.mean((got[part] - x[part]) ** 2)) for part in (slice(-256, None), slice(0, 256))], 1))

for path in sorted(FOLDER.glob("mus.*.java.wav")):
    name = path.name.removesuffix(".java.wav")
    for way, file in (("master", FOLDER / f"{name}.wav"), ("java", path)):
        x, rate = sounds.load(str(file))
        seam = sounds.seam_numbers(x, rate)
        flags = sounds.seam_flags({"seam": seam, "kind": "music", "x": x, "name": name})
        print(f"{name} {way}: {sounds.seam_text(seam)}; largest step {seam['step'] * 32768:.0f}; {'; '.join(flags) or 'no seam flag'}", flush=True)
