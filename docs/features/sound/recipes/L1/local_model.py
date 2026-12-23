"""Renders prompts with Stable Audio 3 Small SFX on the processor: audition/.venv/Scripts/python -I recipes/L1/local_model.py [start of an id]...

The model's own output is kept in audition/set1/L1/raw/, one file for each prompt, seed, length and number of steps, and is
rendered only where it is missing (renders.jsonl there has the time and memory of each). From it the sounds are cut, looped
and levelled into r<N>/ with their records in manifest.json and their ledger lines. --cut stops where a render is missing;
--repeat renders again what raw/ holds, says whether each wave is the same and writes nothing.

Beside tools/requirements.txt the venv needs torch 2.7.1+cpu, torchaudio 2.7.1+cpu (from https://download.pytorch.org/whl/cpu),
transformers 5.27.1, safetensors 0.8.0, einops 0.8.2 and einops-exts 0.0.4. The model lies in audition/models/sa3-small-sfx/ and
its code, a clone of https://github.com/Stability-AI/stable-audio-3, in audition/src/stable-audio-3/. Nothing is fetched here.
"""
import argparse
import ctypes
import hashlib
import json
import os
import sys
import threading
import time
from ctypes import wintypes
from pathlib import Path

sys.dont_write_bytecode = True
SOUND = Path(__file__).resolve().parents[2]
AUDITION = SOUND / "audition"
CODE = AUDITION / "src" / "stable-audio-3"
MODEL = AUDITION / "models" / "sa3-small-sfx"
RAW = AUDITION / "set1" / "L1" / "raw"
THREADS = 7  # half the cores; another number of threads may round the wave differently
os.environ |= {"HF_HOME": str(AUDITION / "hf"), "HF_HUB_OFFLINE": "1", "OMP_NUM_THREADS": str(THREADS), "TOKENIZERS_PARALLELISM": "false"}
sys.path[:0] = [str(SOUND / "recipes"), str(CODE)]

import numpy as np  # noqa: E402
import soundfile  # noqa: E402

import kernel  # noqa: E402
import records  # noqa: E402
import render  # noqa: E402
import sounds  # noqa: E402

NAME = "Stable Audio 3 Small SFX (stabilityai/stable-audio-3-small-sfx)"
LICENCE = ("Output of a model under the Stability AI Community License, which leaves outputs to their maker (4.c.iii) and forbids "
           "using them to create or improve a foundational generative AI model (4.b)")
STEPS = 8  # what the model was post-trained for
SEEDS = (1, 2, 3)
BROKEN = 2.0  # a render with a higher peak, times full scale, is marked as a failed one: the rest stayed under 1.7


def shot(id, prompt, most, *, heard, level, rendered, reach=0.05, fade=0.4, channels=1, **more):
    """At most `most` seconds, from the start of the render's loudest event: where it last lay 30 dB under its loudest, `reach`
    seconds before that at the most. The last `fade` of the length, as a share, fades out. `rendered` is the length asked of
    the model, in whole seconds: asked for a broken second under 2 s it often gave waves 5 to 30 times over full scale."""
    return dict(id=id, prompt=prompt, most=most, heard=heard, level=level, rendered=rendered, reach=reach, fade=fade,
                channels=channels, **more)


def loop(id, prompt, seconds, *, heard, level, cross, channels=1, **more):
    """`seconds` long; `cross` seconds more fade out over its start. The render's first and last second are left out."""
    return dict(id=id, prompt=prompt, loop=seconds, heard=heard, level=level, rendered=seconds + cross + 2, cross=cross,
                channels=channels, **more)


# A prompt names the source, what it does and for how long, and the recording, as the model's prompt guide asks, with the tag
# that guide gives for effects. The model takes no "not": what must be absent is left unsaid or put as its opposite.
CUES = [
    loop("amb.rain", "TrackType: SFX. Steady rain falling on bare rock on an open mountain ridge, dense even drops on wet stone, "
         "continuous and calm. Outdoor field recording, dark and soft, stereo ambience.",
         20, heard="always", level="ambience", cross=4, channels=2,
         listen_for="Rain on rock against the other versions: whether it is rain at all or a hiss, and the join."),
    loop("amb.wind", "TrackType: SFX. Wind blowing over a bare mountain ridge, broad low gusts that slowly come and go, airy and "
         "dark. Outdoor field recording, stereo ambience.",
         30, heard="always", level="ambience", cross=4, channels=2,
         listen_for="How the gusts come and go against the other versions, any howl in it, and the join."),
    shot("amb.thunder.far", "TrackType: SFX. Distant thunder rolling away over the mountains, one long low irregular rumble that "
         "slowly fades into silence. Deep and soft, very far away, outdoor field recording.",
         18, heard="r", level=("peak", -14), rendered=18, reach=6, fade=0.12, channels=2,
         listen_for="Whether each is far away and rolls off by itself, against the other versions; what is left of it on the laptop."),
    shot("boss.thunder.clap", "TrackType: SFX. One huge thunderclap very close by, a sudden violent crack followed by a heavy deep "
         "boom and a long dark rolling tail. Outdoor field recording, powerful.",
         6, heard="r", level=("peak", -3), rendered=8, reach=0.03, fade=0.35,
         listen_for="The front of the clap and its weight against the other versions, on speakers too; whether the roll ends or is cut off."),
    shot("tw.mortar.blast", "TrackType: SFX. A mortar shell exploding on stony ground, a short low heavy blast followed by small "
         "falling stones and debris. Close outdoor recording, dry, fast decay.",
         0.89, heard="f", level=("L200", -20), rendered=3,
         listen_for="The weight of the blast against the other versions, on speakers too; whether falling stones are heard in it."),
    loop("boss.thunder.rumble", "TrackType: SFX. Continuous low thunder rumble, a deep growling roar that never stops, dark and heavy "
         "and irregular. Outdoor storm, close.",
         8, heard="r", level=("peak", -16), cross=2,
         listen_for="Whether it growls under everything without a crack of its own, what is left of it on the laptop, and the join."),
    shot("en.death.big", "TrackType: SFX. A big soft creature vanishes in a puff, a full round muffled poof with a little low weight. "
         "Cartoon game sound effect, dry, short, fast decay.",
         0.49, heard="f", level="few", rendered=3,
         listen_for="Whether something strong is gone with it, softly, and nothing gory is in it."),
    loop("tw.scorcher.flame", "TrackType: SFX. A flamethrower burning in a steady continuous stream, a roaring jet of fire with a "
         "breathy hiss. Close dry outdoor recording, constant.",
         4, heard="f", level="loop", cross=1,
         notes=["LOOP ONLY: the lighting and the dying away that the brief asks for are not made yet"],
         listen_for="A stream of fire or only a hiss, whether it tires after a minute, and the join."),
    shot("tw.aerie.launch", "TrackType: SFX. A tiny rocket launches with a quick airy hiss, a short light whoosh that flies away. "
         "Close dry recording, very short, fast decay.",
         0.24, heard="m", level="many", rendered=3,
         listen_for="A small missile leaving, eight times in a row; whether it is told apart from the Burst's throw."),
    shot("ui.upgrade", "TrackType: SFX. A soft thunk of a stone set down on wet stone, then two small warm notes rising from D to A. "
         "Game interface confirmation sound, dry, short, gentle.",
         0.39, heard="n", level="act", rendered=3,
         listen_for="Whether both the thunk and the small rise are there, and whether the notes clash with the music."),
    shot("sig.victory", "TrackType: SFX. Victory jingle, a short warm orchestral fanfare in D with horns, strings and bells, a rising "
         "cadence that resolves on a final held chord and rings out.",
         6, heard="r", level="big", rendered=6, reach=6, fade=0.15,
         listen_for="Whether it resolves, whether it is in D beside the music, and whether it ends or is cut off."),
]
# The reason for a flag left standing, by its name.
AS_IT_CAME = "the render's own, left in: nothing of this first batch is filtered but what lies under 25 Hz"
STANDING = {
    ("amb.rain", "SHORT"): "the sketch length of the other versions",
    ("amb.rain", "PULSE"): AS_IT_CAME,
    ("amb.rain", "LOUDER"): "each is levelled by its integrated loudness, and this one has louder moments",
    ("amb.wind", "OUT OF PHASE"): AS_IT_CAME,
    ("amb.wind", "LONE BAND"): AS_IT_CAME,
    ("amb.thunder.far", "LONG"): "its brief asks for 14 to 20 s",
    ("boss.thunder.clap", "SOFTER"): "levelled by its peak, like all thunder",
    ("boss.thunder.rumble", "LOUDER"): "levelled by its peak, like all thunder",
    ("boss.thunder.rumble", "PULSE"): AS_IT_CAME,
    ("tw.mortar.blast", "LONG"): "its brief gives the towers' heaviest sound up to 0.9 s",
    ("tw.mortar.blast", "HELD"): "take 3 has one crest that high, and the three keep one level",
    ("ui.upgrade", "HELD"): "take 2's hit is that sharp, and the three keep one level",
    ("tw.aerie.launch", "BRIGHT"): AS_IT_CAME,
}


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("wanted", nargs="*", default=[""])
    options.add_argument("--round", type=int, default=1)
    options.add_argument("--again", action="store_true", help="replace a round the owner has not been given yet")
    options.add_argument("--cut", action="store_true")
    options.add_argument("--repeat", action="store_true")
    options = options.parse_args()
    chosen = [cue for cue in CUES if any(cue["id"].startswith(word) for word in options.wanted)]
    if not chosen:
        sys.exit(f"no cue of {' '.join(options.wanted)}")
    model = Model()
    for cue in chosen:
        if options.repeat:
            repeat(cue, model)
            continue
        waves = []
        for seed in SEEDS:
            path = kept(cue, seed)
            if not path.exists():
                if options.cut:
                    sys.exit(f"{path.name} is not rendered")
                store(path, cue, seed, model)
            waves.append(soundfile.read(path, always_2d=True)[0])
        make(cue, waves, records.Take("L1", options.round, options.again))


class Model:
    """Loaded at the first render."""

    def __init__(self):
        self.loaded = None

    def render(self, prompt, seconds, seed):
        import torch
        if not self.loaded:
            self.loaded = load(torch)
        # generate() clamps what it decodes to full scale, which flattens the crests of loud sounds: so it is decoded here.
        with torch.inference_mode():
            latents = self.loaded.generate(prompt=prompt, duration=seconds, steps=STEPS, seed=seed, return_latents=True, disable_tqdm=True)
            wave = self.loaded.same.decode(latents)[0, :, :round(seconds * kernel.RATE)]
        return wave.numpy().T.copy()


def load(torch):
    torch.set_num_threads(THREADS)
    torch.set_num_interop_threads(1)
    from stable_audio_3.loading_utils import load_diffusion_cond
    from stable_audio_3.model import StableAudioModel
    config = json.loads((MODEL / "model_config.json").read_text(encoding="utf-8"))
    if config["sample_rate"] != kernel.RATE:
        sys.exit(f"the model renders at {config['sample_rate']} Hz, the set is at {kernel.RATE}")
    for part in config["model"]["conditioning"]["configs"]:
        if part["type"] == "t5gemma":
            part["config"]["model_path"] = str(MODEL)
    begun = time.perf_counter()
    model = load_diffusion_cond(config, str(MODEL / "model.safetensors"), device="cpu")
    print(f"model loaded in {time.perf_counter() - begun:.1f} s, {memory() / 2**30:.1f} GB in memory", flush=True)
    return StableAudioModel(model, config, "cpu", False)


def kept(cue, seed):
    asked = json.dumps([NAME, cue["prompt"], cue["rendered"], STEPS, seed])
    return RAW / f"{cue['id']}.{seed}.{hashlib.sha256(asked.encode()).hexdigest()[:8]}.wav"


def store(path, cue, seed, model):
    with Watch() as watch:
        wave = model.render(cue["prompt"], cue["rendered"], seed)
    if not np.isfinite(wave).all():
        sys.exit(f"{path.name}: the model gave values that are no numbers")
    RAW.mkdir(parents=True, exist_ok=True)
    soundfile.write(path, wave, kernel.RATE, subtype="FLOAT")
    line = {"file": path.name, "seconds": cue["rendered"], "took": round(watch.seconds, 1), "peak_gb": round(watch.peak / 2**30, 2),
            "top": round(float(np.abs(wave).max()), 3)}
    with (RAW / "renders.jsonl").open("a", encoding="utf-8", newline="\n") as log:
        log.write(json.dumps(line) + "\n")
    print(f"{path.name}: {cue['rendered']} s rendered in {line['took']} s, at most {line['peak_gb']} GB, peak {line['top']}", flush=True)


def repeat(cue, model):
    for seed in SEEDS:
        path = kept(cue, seed)
        if path.exists():
            old, new = soundfile.read(path, always_2d=True, dtype="float32")[0], model.render(cue["prompt"], cue["rendered"], seed)
            off = np.abs(old - new).max() if old.shape == new.shape else np.inf
            print(f"{path.name}: {'the same wave' if off == 0 else f'ANOTHER WAVE, off by up to {off:.2g} of full scale'}", flush=True)


class Watch:
    """The time of what runs inside it and the most memory this process held meanwhile, looked at 20 times a second."""

    def __enter__(self):
        self.done, self.peak, self.begun = threading.Event(), memory(), time.perf_counter()
        self.looker = threading.Thread(target=self.look, daemon=True)
        self.looker.start()
        return self

    def look(self):
        while not self.done.wait(0.05):
            self.peak = max(self.peak, memory())

    def __exit__(self, *_):
        self.seconds = time.perf_counter() - self.begun
        self.done.set()
        self.looker.join()


class Counters(ctypes.Structure):
    _fields_ = [("cb", wintypes.DWORD), ("faults", wintypes.DWORD)] + [(name, ctypes.c_size_t) for name in (
        "peak_working", "working", "peak_paged", "paged", "peak_nonpaged", "nonpaged", "pagefile", "peak_pagefile")]


def memory():
    """Bytes of this process in physical memory."""
    counters = Counters(cb=ctypes.sizeof(Counters))
    ask = ctypes.windll.kernel32.K32GetProcessMemoryInfo
    ask.argtypes = [wintypes.HANDLE, ctypes.POINTER(Counters), wintypes.DWORD]
    ctypes.windll.kernel32.GetCurrentProcess.restype = wintypes.HANDLE
    ask(ctypes.windll.kernel32.GetCurrentProcess(), ctypes.byref(counters), counters.cb)
    return counters.working


def make(cue, waves, take):
    looped = "loop" in cue
    measure, target = kernel.LEVELS[cue["level"]] if isinstance(cue["level"], str) else cue["level"]
    pieces, over = [], 0.0
    broken = [f"BROKEN RENDER, seed {seed}: peak {np.abs(wave).max():.1f} times full scale" for seed, wave in zip(SEEDS, waves)
              if np.abs(wave).max() > BROKEN]
    for wave in waves:
        x = kernel.filtered(wave.mean(axis=1, keepdims=True) if cue["channels"] == 1 else wave, "above", 25, 0.7, False)
        x = looped_cut(cue, x) if looped else event(cue, x)
        x = x * kernel.amplitude(target - kernel.level_of(x, measure, looped))
        over = max(over, 20 * np.log10(sounds.true_peak(x, looped)) - kernel.CEILING)
        pieces.append(x)
    files = {f"{cue['id']}.{number}.wav": x * kernel.amplitude(-max(over, 0)) for number, x in enumerate(pieces, 1)}
    take.save(files, kernel.RATE, cue["id"])

    standing = {name: why for (id, name), why in STANDING.items() if id == cue["id"]}
    notes = [records.explained(f"HELD {over:.1f} dB under its target by the true-peak ceiling", standing)] if over > 0.05 else []
    source = "recipes/L1/local_model.py"
    take.record({
        "id": cue["id"], "category": render.CATEGORIES[cue["id"].split(".")[0]], "heard": cue["heard"],
        "kind": "loop" if looped else "one-shot", "way": "model", "files": list(files), "measure": measure, "source": source,
        "licence": LICENCE, "author": f"jTD, with {NAME}", "listen_for": cue["listen_for"],
        "model": NAME, "prompt": cue["prompt"], "seeds": list(SEEDS), "steps": STEPS, "rendered_seconds": cue["rendered"]},
        standing, notes + broken + cue.get("notes", []))
    print(f"    {cue['id']}: target {target:g} {measure}", flush=True)
    enter(f"| `set1/L1/r*/{cue['id']}*` | `{source}` | {LICENCE} | jTD, with {NAME} |\n")


def event(cue, x):
    """The render's loudest event, from its start."""
    size = round(0.005 * kernel.RATE)
    level = np.sqrt(np.mean(x[:len(x) // size * size].reshape(-1, size, x.shape[1]) ** 2, axis=(1, 2)))
    top = int(level.argmax())
    quiet = np.flatnonzero(level[:top] < level[top] * kernel.amplitude(-30))
    start = max((quiet[-1] if len(quiet) else 0) * size, top * size - round(cue["reach"] * kernel.RATE), 0)
    x = x[start:start + round(cue["most"] * kernel.RATE)].copy()
    ramp = min(round(0.002 * kernel.RATE), len(x))
    x[:ramp] *= (np.sin(np.pi / 2 * np.arange(ramp) / ramp) ** 2)[:, None]
    ramp = round(cue["fade"] * len(x))
    x[-ramp:] *= (np.cos(np.pi / 2 * np.arange(1, ramp + 1) / ramp) ** 2)[:, None]
    return kernel.closed(x, 0.02)


def looped_cut(cue, x):
    """The loop's last sample is followed by the one that followed it in the render: the join lies inside the crossfade."""
    size, cross = round(cue["loop"] * kernel.RATE), round(cue["cross"] * kernel.RATE)
    whole = x[kernel.RATE:kernel.RATE + size + cross]
    way = (np.pi / 2 * np.arange(cross) / cross)[:, None]
    out = whole[:size].copy()
    out[:cross] = out[:cross] * np.sin(way) + whole[size:] * np.cos(way)
    return out


def enter(line):
    ledger = SOUND / "ledger.md"
    text = ledger.read_text(encoding="utf-8")
    if line not in text:
        with ledger.open("a", encoding="utf-8", newline="\n") as out:
            out.write(("" if text.endswith("\n") else "\n") + line)


if __name__ == "__main__":
    main()
