"""Renders prompts with Stable Audio 3 Small SFX on the processor: audition/.venv/Scripts/python -I recipes/L1/local_model.py [start of an id]... [--round N]

Without --round, or with 0, it writes a draft, which nobody listens to: audition/set1/L1/draft/, with no record and no ledger line.
--seeds makes a draft of every wording with each of the seeds given, to choose a cue's own from.

The model's own output is kept in audition/set1/L1/raw/, one file for each prompt, seed, length and number of steps, and is
rendered only where it is missing (renders.jsonl there has the time and memory of each). From it the sounds are cut, looped
and levelled, a round into r<N>/ with their records in manifest.json and their ledger lines. --cut stops where a render is missing;
--repeat renders again what raw/ holds, says whether each wave is the same and writes nothing.

One process renders at a time: another that needs the model waits for its turn, and says so.

Beside tools/requirements.txt the venv needs torch 2.7.1+cpu, torchaudio 2.7.1+cpu (from https://download.pytorch.org/whl/cpu),
transformers 5.27.1, safetensors 0.8.0, einops 0.8.2 and einops-exts 0.0.4. The model lies in audition/models/sa3-small-sfx/ and
its code, a clone of https://github.com/Stability-AI/stable-audio-3, in audition/src/stable-audio-3/. Nothing is fetched here.
"""
import argparse
import ctypes
import hashlib
import json
import msvcrt
import os
import sys
import threading
import time
from ctypes import wintypes
from fractions import Fraction
from pathlib import Path

sys.dont_write_bytecode = True
SOUND = Path(__file__).resolve().parents[2]
AUDITION = Path(os.environ.get("JTD_AUDITION") or SOUND / "audition")
CODE = AUDITION / "src" / "stable-audio-3"
MODEL = AUDITION / "models" / "sa3-small-sfx"
RAW = AUDITION / "set1" / "L1" / "raw"
THREADS = 7  # half the cores; another number of threads may round the wave differently
os.environ |= {"HF_HOME": str(AUDITION / "hf"), "HF_HUB_OFFLINE": "1", "OMP_NUM_THREADS": str(THREADS), "TOKENIZERS_PARALLELISM": "false"}
sys.path[:0] = [str(SOUND / "recipes"), str(CODE)]

import numpy as np  # noqa: E402
import soundfile  # noqa: E402
from scipy import signal  # noqa: E402

import kernel  # noqa: E402
import records  # noqa: E402
import render  # noqa: E402
import sounds  # noqa: E402
from model import bed, loop, part, shot  # noqa: E402

NAME = "Stable Audio 3 Small SFX (stabilityai/stable-audio-3-small-sfx)"
LICENCE = ("Output of a model under the Stability AI Community License, which leaves outputs to their maker (4.c.iii) and forbids "
           "using them to create or improve a foundational generative AI model (4.b)")
STEPS = 8  # what the model was post-trained for
SEEDS = (1, 2, 3)  # of a cue that names none
LINES, LINED = kernel.RATE / 256, 1700  # Hz: how far apart the lines of the model's decoder lie, and where the taking out begins
BROKEN = 2.0  # a render with a higher peak, times full scale, is marked as a failed one: the rest stayed under 1.7


RAIN_THINS = kernel.sound(
    "boss.end.rain",
    kernel.layer("hush", kernel.noise({63: -6, 125: -6, 250: -5, 500: -5, 1000: -6, 2000: 0, 4000: 0, 8000: -5, 16000: -24}), above=300,
                 below=[(0, 6500), (3, 2500)], level=[(0, -14), (0.35, 0), (1.2, -7), (2.6, -22), (3.6, -60)], attack=0.05, gain=0),
    kernel.layer("drops", kernel.grains([(0, 200), (0.8, 90), (1.8, 22), (2.8, 6), (3.8, 2)], hz=(900, 3200), fall=(0.01, 0.04), spread=16),
                 below=5000, attack=0.2, hold=3.3, fall=1.2, gain=-1),
    heard="r", level="big", seconds=4.0, air=-14)

# What the model's packed snow lacks of a spell: tw.aerie.hit's own thump and glimmer.
FROST = kernel.sound(
    "tw.aerie.hit.frost",
    kernel.layer("thump", kernel.tone([(0, 260), (0.05, 105)]), attack=0.003, hold=0.012, fall=0.13, gain=0, drive=5),
    kernel.layer("glimmer", kernel.tone([(0, kernel.note("D5") * 1.02), (0.06, kernel.note("D5"))], fm=(1.414, [(0, 0.9), (0.2, 0.1)])),
                 at=0.015, attack=0.02, hold=0.03, fall=0.33, gain=-7),
    kernel.layer("fifth", kernel.tone(kernel.note("A5")), at=0.03, attack=0.025, hold=0.02, fall=0.32, gain=-11),
    heard="m", level="many", seconds=0.32, air=-18)

# The weight a splash keeps once no knock carries it: a swell with no edge and no note.
WET = kernel.sound(
    "en.raincloud.burst.wet",
    kernel.layer("swell", kernel.noise("pink"), around=[(0, 650), (0.15, 330)], q=0.7, below=1500, attack=0.012, hold=0.03, fall=0.26, gain=0),
    heard="f", level="few", seconds=0.35, air=-20)

# The depth of the pond under its leap and its falling back, for the heavier version: a swell with no edge, which a knock would be. It
# comes after the leap's loudest moment, so that the pond itself stays as loud as in the plain version.
POND_DEPTH = kernel.sound(
    "sp.splash.depth",
    kernel.layer("depth", kernel.noise("brown"), above=50, below=[(0, 420), (0.25, 260), (1.2, 130)], attack=0.25, hold=0.55, fall=1.1, gain=0, drive=6),
    kernel.layer("body", kernel.noise("pink"), at=0.01, above=180, below=[(0, 1100), (0.4, 500)], attack=0.02, hold=0.06, fall=0.8, gain=-14, drive=3),
    heard="r", level="signal", seconds=1.9, air=-20)

SACK = kernel.sound(
    "ui.sell.sack",
    kernel.layer("sack", kernel.noise("pink"), above=90, below=[(0, 650), (0.1, 260)], attack=0.006, hold=0.02, fall=0.2, gain=0, drive=3),
    kernel.layer("weight", kernel.tone([(0, 135), (0.07, 88)]), at=0.002, attack=0.005, hold=0.02, fall=0.2, gain=0, drive=6),
    heard="n", level="act", seconds=0.35, air=-20)

LAUNCHES = ["TrackType: SFX. A small toy rocket glides off with a soft gentle hiss of air, a light muffled whoosh"
            f"{way}. Quiet, warm, close dry recording, very short, fast decay."
            for way in ("", " that fades away", " with a faint flutter", ", round and breathy")]


STRIKES = ["TrackType: SFX. An electric arc strikes: a sharp high-voltage spark snap, then crackling and buzzing "
           f"electricity{way}. Tesla coil, close dry recording, short, fast decay."
           for way in ("", " that sputters out", ", one long zap that breaks up")]


def bolt(name, at, over, *takes):
    """One more bolt of a discharge: `takes` has the seed of a strike for each take, of which 1 to 3 are the kept sp.thunderstrike."""
    return part(name, [STRIKES[(seed - 1) % 3] for seed in takes], 0.16, at=at, over=over, rendered=3, seeds=takes, reach=0.01,
                fade=0.8, of="sp.thunderstrike", below=4000)


def missile(name, at, over, *takes):
    """One more missile of a volley: `takes` has the seed of a launch for each take, of which 1 to 4 are the kept tw.aerie.launch."""
    return part(name, [LAUNCHES[(seed - 1) % 4] for seed in takes], 0.16, at=at, over=over, rendered=3, seeds=takes, fade=0.8,
                of="tw.aerie.launch", below=1800, attack=0.006)


ARC = ("TrackType: SFX. An electric arc sputters softly, low irregular crackling and buzzing electricity that never stops. Close dry "
       "recording, quiet.")
CAMPFIRE = ("TrackType: SFX. A small campfire burns steadily on the ground, many soft even crackles over a gentle flutter of flames. Close "
            "dry outdoor recording, constant.")
TAR = ("TrackType: SFX. Thick hot tar bubbles slowly, many large soft viscous bubbles swell and burst one after another. Close dry "
       "recording, low and dark, continuous.")


STORM = ("TrackType: SFX. An intense thunderstorm directly overhead, violent thunder rolls on and on without a pause, lightning cracks again and again "
         "inside it. Close outdoor recording, powerful, continuous, no rain.")
FURY = ("TrackType: SFX. One long continuous roar of rolling thunder with crackling electric lightning flashes in it. Outdoor recording, heavy, dense, no rain, "
        "no silence.")
SMOOTH_BOLT = ("TrackType: SFX. One soft lightning strike, a smooth deep crack of thunder that opens at once and rolls off quickly. Outdoor field recording, "
               "natural, dark, short, fading into silence.")
ENDS = ("TrackType: SFX. A small storm cloud breaks up and drifts away, one last soft low rumble and a breath of wind that fades into "
        "silence. Outdoor recording, dark.")


# Every render of a campfire thins out toward its end, so a second one lies over it, half a round on.
FIRE = loop("loop.zone.fire", CAMPFIRE, 5.6, heard="n", level="loop", cross=0.4, unlined=True, seeds=(4,), tamed=(0.01, 9),
            parts=[bed("second crackle", CAMPFIRE, 5.6, over=0, cross=0.4, seeds=(3,), of="loop.zone.fire", tamed=(0.01, 9), turned=2.8)],
            listen_for="Beside tw.scorcher.flame: is it a small fire on the ground, and not a stream? Does any one crackle come round?")


def flames(name, seed, **more):
    """A low flutter under the crackle. One render of it swells once and nearly goes, so two lie together, each where the other is low."""
    return bed(name, "TrackType: SFX. A small low fire burns on the ground, a soft breathy flutter of flames without a pause. Close dry "
               "outdoor recording, gentle, steady.", 5.6, over=-5, cross=0.4, seeds=(seed,), of="loop.zone.fire", tamed=(0.1, 3), **more)


FUSE = ("TrackType: SFX. A long fuse burns with a steady fizz, a soft dense sputter of sparks that never stops. Close dry recording, "
        "constant.")


def flare(below, listen_for, **more):
    """Two fuses, half a round apart, as each sputters most in its first seconds. As they came, two thirds of the fizz lay over 5 kHz."""
    shape = dict(above=500, below=below, tamed=(0.02, 2))
    return loop("loop.zone.flare", FUSE, 5.9, heard="r", level="loop", cross=1, unlined=True, seeds=(1,), **shape,
                parts=[bed("second fuse", FUSE, 5.9, over=0, cross=1, seeds=(4,), of="loop.zone.flare", turned=2.95, **shape)],
                listen_for=listen_for, **more)


SHATTER = shot("tw.shatter", "TrackType: SFX. A thin sheet of ice shatters, brittle ice cracks and small shards scatter on packed snow. "
               "Close dry recording, crisp, very short, fast decay.",
               0.39, heard="f", level="few", rendered=3, unlined=True, reach=0.02, fade=0.7, seeds=(2, 4, 5, 6), below=3000, drive=3,
               listen_for="Is it ice that bursts, and not glass? Is it as cold as tw.aerie.hit?")

# The ground of three levels, alive between two waves (recipes/E1/grounds.py has the timetable and the same sounds from code).
NEAR_STRIKE = ("TrackType: SFX. Lightning strikes bare rock close by, one sudden dry ripping crack of thunder and a short hard thud. Outdoor field "
               "recording, short, fast decay.")
NEAR_ROLL = ("TrackType: SFX. Thunder rolls away behind a mountain ridge, one deep soft uneven rumble that swells and slowly dies down. Outdoor field "
             "recording, dark, fading into silence.")
# One wording gave the sand that is pushed and none of its weight, the other a deep rumble and no sand: so the worm is both.
DRAGS = ("TrackType: SFX. Something huge and very heavy drags itself slowly through deep dry desert sand, a dense heavy mass of sand is pushed aside and slides "
         "down, continuous and slow. Close dry recording, low and dark.")
SLIDES = ("TrackType: SFX. A dense stream of heavy dry desert sand slides slowly down the side of a dune, one deep soft rushing rumble that never stops. Close "
          "dry recording, low and dark, continuous.")
TEARS = ("TrackType: SFX. The ground slowly tears open, a thick crust of rock grinds and splits apart with a deep low groan, a few small stones fall into "
         "the depth. Close dry outdoor recording, dark and slow.")

# No render kept to the 1.8 s in which the tear widens, slow, fast and slow; so what moves under it does.
GAPES = kernel.sound(
    "amb.rift.opens.gapes",
    kernel.layer("mass", kernel.tone([(0, 88), (0.9, 70), (1.8, 60), (3.2, 55)], "triangle"),
                 level=[(0, -26), (0.45, -11), (0.9, 0), (1.35, -9), (1.8, -20), (3.1, -60)], attack=0.02, gain=-5, drive=7),
    kernel.layer("crust", kernel.noise("pink"), above=110, below=[(0, 240), (0.9, 1100), (1.8, 260)],
                 level=[(0, -30), (0.45, -13), (0.9, 0), (1.35, -11), (1.8, -24), (2.3, -60)], attack=0.02, gain=-2, drive=3),
    heard="r", level="big", seconds=3.3, air=-20)

MUD_LIFTS = ("TrackType: SFX. A boot lifts out of thick sticky mud, one small round wet squelch that clings. Close dry recording, low and soft, very "
             "short, fast decay.")
CHOCOLATE = ("TrackType: SFX. Molten chocolate pours in a thick wide stream into a deep pool of chocolate, silky smooth, heavy, bubbling softly. Close dry "
             "recording, low and dark, continuous.")
CREAM = ("TrackType: SFX. A huge wave of thick cream pours and rolls over in one smooth slow swell, heavy creamy liquid sloshing and glugging. Close dry "
         "recording, low and dark, continuous.")
BATTER = ("TrackType: SFX. Thick creamy batter pours from a big bucket into a full vat, a smooth heavy stream that folds over itself with deep round glugs. "
          "Close dry recording, low and dark, continuous.")
TANK = ("TrackType: SFX. A heavy mass of thick liquid sloshes across a large tank, one deep smooth swell that rolls over and runs back gurgling. Close dry "
        "recording, low and dark.")
YOGHURT = ("TrackType: SFX. A large pot of thick yoghurt is poured out all at once, soft wet slosh, creamy gulps and folds, slow and smooth. Close dry "
           "recording, low and dark.")
RUNS_OFF = ("TrackType: SFX. Thick creamy liquid runs off over a ledge and drains away, wet lively gurgles and soft plops, slower and slower. Close dry "
            "recording, low and dark.")
# The level of the honey's wave: the body that swells, the crest that opens as it rolls over, and what runs off.
BODY = [(0, -9), (0.5, -7), (0.95, -4), (1.25, 0), (1.45, 0), (1.75, -4), (2.2, -8), (2.7, -13), (3.05, -26), (3.2, -60)]
CREST = [(0, -27), (0.6, -15), (1.0, -7), (1.28, 0), (1.5, -1), (1.8, -8), (2.3, -17), (2.8, -28), (3.2, -60)]
RUN = [(1.3, -14), (1.7, -3), (1.95, 0), (2.4, -4), (2.8, -9), (3.0, -18), (3.2, -60)]


def honey(lower, *, creamy=-3, silky, runs, deep=None, evened=0.12, dulled=2400, **more):
    """One thick wave out of many pours, none of which is one alone: `lower` moves them all by so many semitones, `creamy`, `silky` and `runs`
    are the levels of its folds, its surface and its running off, `deep` that of two slower pours under it, or none. What runs off is kept low,
    since its renders tick; one more pour does where it is raised, and `dulled` is that one's low-pass."""
    def pour(name, words, seed, over, semitones, curve, at=0.0, reach=1.3, below=2400, within=0.06):
        points = dict(sorted((max(0, round(when - at, 2)), level) for when, level in curve if when >= at - 0.6))
        return part(name, words, round(3.15 - at, 2), at=at, over=over, rendered=4, seeds=(seed,), reach=reach, attack=0.08, fade=0.15,
                    of="sp.honey", pitched=(semitones,), swell=(within, 12, list(points.items())), below=below)

    pours = [pour("flow", CHOCOLATE, 3, 0, lower - 7, BODY), pour("flow2", CHOCOLATE, 2, -1, lower - 4, BODY), pour("flow3", CHOCOLATE, 6, -2, lower - 9, BODY, below=dulled),
             pour("cream", CREAM, 2, creamy, lower - 7, CREST), pour("batter", BATTER, 3, creamy, lower - 9, BODY),
             pour("rolls", TANK, 2, -1, lower - 7, CREST, 0.4, 0.9), pour("rolls2", TANK, 5, -2, lower - 4, CREST, 0.5, 0.8),
             pour("silk", YOGHURT, 2, silky, lower - 13, CREST, below=1800),
             pour("runs", RUNS_OFF, 2, runs, lower - 4, RUN, 1.3, 0.05, 1000, evened), pour("runs2", RUNS_OFF, 4, runs - 1, lower - 7, RUN, 1.42, 0.05, 1000, evened)]
    if deep is not None:
        pours += [pour("deep", TANK, 3, deep, -14, BODY, 0.2, 1.1, 500, 0.07), pour("deep2", CHOCOLATE, 1, deep - 1, -16, BODY, below=500, within=0.07)]
    first = {key: pours[0][key] for key in ("rendered", "seeds", "reach", "attack", "fade", "pitched", "swell", "below")}
    return shot("sp.honey", CHOCOLATE, pours[0]["most"], heard="r", level="signal", unlined=True, drive=5, parts=pours[1:], **first, **more)


HONEY = [honey(0, silky=-10, runs=-8,
               listen_for="Meant as one great thick wave of honey: it swells, rolls over at 1.3 s and runs off. Is it creamy and runny? Is it a wave, or a pot that gulps?"),
         honey(4, silky=-9, runs=-8, evened=0.06, dulled=1200, version="runnier",
               listen_for="Beside the plain version, the same wave thinner and livelier, with more running off: which one is the honey?"),
         honey(-4, silky=-11, runs=-9, deep=-1, version="greater",
               listen_for="Beside the plain version, the same wave slower and deeper, with more mass under it: which one is the honey?")]
# One bare crest of a quarter of a millisecond stands alone in the falling back: the short dip of the level is there for it.
SPLASH = shot("sp.splash", "TrackType: SFX. One huge splash of water in a pond, a great mass of water leaps up at once, then it falls back as heavy drops and "
              "runs off. Close dry outdoor recording, clean, fading out.",
              2.49, heard="r", level="signal", rendered=4, unlined=True, reach=0.05, fade=0.5, drive=3, seeds=(4,),
              ride=([(0, 0), (1.5415, 0), (1.5432, -10), (1.5456, -10), (1.5475, 0)],),
              listen_for="Meant as a pond that leaps over its banks and falls back. Is it one great splash? Is it larger than en.raincloud.burst?")

# What follows the leap: the water runs back with whom it carries, and closes over them. Two sounds, since the spell's rule times each: the
# first is loudest where the pull ends, which is where the second begins.
RUNS_BACK = ("TrackType: SFX. A wave of shallow water runs back over smooth ground and drains away, one flowing rush that gathers speed and "
             "is sucked in. Close dry outdoor recording, clean, liquid.")
DRAIN = ("TrackType: SFX. Water is drawn strongly down a wide drain, a liquid slurping rush that swells and ends in a gulp. "
         "Close dry recording, clean, deep.")
CLOSES_OVER = ("TrackType: SFX. A heavy body of water slaps together and closes over in a pond, one deep round plunge, then it laps gently at the "
               "bank. Close dry outdoor recording, clean, fading out.")
SINKS = ("TrackType: SFX. Something large sinks into deep water, a deep soft gulp as the water closes over it, then a few slow bubbles. "
         "Close dry recording, clean, round.")
PULL = [(0, -18), (0.3, -10), (0.6, -3), (0.78, 0), (0.86, -2), (1.0, -13), (1.15, -40)]
SPLASH_EBB = shot("sp.splash.ebb", RUNS_BACK, 1.15, heard="r", level="act", rendered=3, unlined=True, reach=0.3, attack=0.03, fade=0.2, drive=3, seeds=(1,),
                  swell=(0.08, 9, PULL),
                  listen_for="Meant as the water running back into the pond and taking everyone along. Does it draw them in, or only run?")
SPLASH_HOME = shot("sp.splash.home", CLOSES_OVER, 1.3, heard="r", level="act", rendered=3, unlined=True, reach=0.06, fade=0.4, drive=3, seeds=(2,),
                   listen_for="Meant as the pond closing over whom it has taken, and rocking until it lies still. Is it an end, or one more splash?")


# A prompt names the source, what it does and for how long, and the recording, as the model's prompt guide asks, with the tag
# that guide gives for effects. The model takes no "not": what must be absent is left unsaid or put as its opposite.
BLOW = kernel.sound(
    "boss.down.blow",
    kernel.layer("crack", kernel.noise("pink"), above=450, below=[(0, 5200), (0.1, 1600)], fall=0.25, gain=3),
    kernel.layer("low", kernel.tone([(0, 130), (0.12, kernel.note("D2"))]), attack=0.004, hold=0.08, fall=0.5, gain=0, drive=7),
    heard="r", level="big", seconds=0.6, air=-18)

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
         # `over` is how many dB the event lies over the loop, by their loudest 200 ms; `blend` how long it takes to come in.
         start=dict(prompt="TrackType: SFX. A flamethrower ignites, a soft gas whoomp as the flame catches and flares up. Close dry "
                    "outdoor recording, short.", rendered=3, seconds=0.6, over=1, blend=0.004, reach=0.1, fade=0.5),
         end=dict(prompt="TrackType: SFX. A flamethrower is shut off, the roaring flame dies down with a last soft flutter and a "
                  "breath of air. Close dry outdoor recording, short.", rendered=3, seconds=0.8, over=-3, blend=0.06, reach=0.02, fade=0.7),
         listen_for="The loop is round 1's, unchanged; new are its start and its end. Does the flame catch, and die away, as one with "
                    "the stream?"),
    # The owner on round 1: softer and quieter. So other words, 3 dB down.
    shot("tw.aerie.launch", LAUNCHES,
         # No words gave a hiss that is soft too: darker ones a rumble under 150 Hz, these up to 64% of the energy over 5 kHz.
         0.24, heard="m", level=("L200", -27), rendered=3, seeds=(1, 2, 3, 4), below=1800, attack=0.02,
         listen_for="Against round 1: is it soft and quiet enough, eight in a row too? Is it still a small missile that leaves?"),
    shot("sp.thunderstrike", STRIKES,
         0.95, heard="n", level="signal", rendered=3, fade=0.3, below=4000,  # as they came, over 80% of their energy lay over 5 kHz
         listen_for="Is it an electric spark now? Against the other version: which one is electricity? Is it too sharp?"),
    shot("boss.end", "TrackType: SFX. The end of a thunderstorm: one last soft thunder rolls away into the distance while the rain "
         "thins out to a few single drops and stops. Outdoor field recording, calm, fading into silence.",
         # Of seeds 1 to 4 the one with the lowest true peak. None of the four held rain that could be measured, so that is coded.
         4, heard="r", level="big", rendered=5, reach=0.6, fade=0.4, seeds=(2,), added=RAIN_THINS, adds="thinning rain", over=-9,
         listen_for="After the clap and the count: is the storm over? Is the rain heard to thin out under the thunder?"),
    # The owner on round 2: its high wet sound is good, the part like a pebble on an empty can is not. That was a knock at 441 and
    # 641 Hz in two of the takes, half of the blow's energy within 60 Hz of it: a balloon, a stone. So neither is in the words now.
    shot("en.raincloud.burst", ["TrackType: SFX. A small rain cloud bursts softly, a wet splash of fine spray and then many light drops "
                                "pattering onto wet grass. Close dry recording, soft, short, fast decay."]
         + ["TrackType: SFX. A handful of water splashes softly onto wet moss, a round wet burst with fine drizzle falling after it. "
            "Close dry recording, gentle, short, fast decay."] * 2,
         0.59, heard="f", level="few", rendered=3, reach=0.02, seeds=(1, 1, 2), below=3800, added=WET, adds="a soft swell without a note",
         over=-5,
         listen_for="Is the pebble on the tin can gone, and is the high wet sound still there?"),
    shot("en.raindrop.death", [f"TrackType: SFX. A single {drop} water drop falls into a small puddle, one tiny plip. Close dry "
                               "recording, very short, soft." for drop in ("small", "tiny high", "round low", "light quick")],
         0.14, heard="m", level="many", rendered=3, reach=0.02, seeds=(1, 5, 3, 4),
         listen_for="Is it one tiny drop? Is it heard over the rain at all, and does it tire at many a second?"),
    shot("ui.build", ["TrackType: SFX. A single thrust of a metal shovel digging into the ground, the blade cuts into "
                      f"{earth} and a little earth falls. Close dry recording, short, fast decay."
                      for earth in ("gravelly soil", "damp soft soil", "wet stony ground")],
         0.6, heard="n", level="act", rendered=3, reach=0.15, fade=0.35,
         listen_for="Is it a shovel going into the ground? Against the other version: which of the two digs?"),
    # Words for the magic gave a tone with no hit in it, words for both a rumble; so the words are for the snow alone.
    shot("tw.aerie.hit", "TrackType: SFX. A snowball packed with ice hits a frozen wall, a soft crunchy impact, then frost crackles quietly as "
         "it freezes. Close dry recording, very short, fast decay.",
         0.32, heard="m", level=("L200", -26), rendered=3, seeds=(1, 2, 3, 4), below=3200, added=FROST, adds="a muffled thump and a glimmer on D and A",
         over=-1,
         listen_for="Is it frost and magic now? Against the other version: which one freezes? Does it tire at many a second?"),
    # Every wording gave coins of 5 to 16 kHz: played at half speed they are larger and lie an octave lower.
    shot("ui.sell", "TrackType: SFX. A small sack of coins is dropped on a wooden table, the coins clink dully inside the cloth. Close dry "
         "recording, mid-range, warm, short, fast decay.",
         0.55, heard="n", level="act", rendered=3, reach=0.02, fade=0.5, slow=2, below=3200, added=SACK, adds="the sack's weight", over=-2,
         listen_for="Are they coins that drop into a sack, and is it deep enough? Against the other version: which one pays you back?"),
    shot("ui.upgrade", "TrackType: SFX. A soft thunk of a stone set down on wet stone, then two small warm notes rising from D to A. "
         "Game interface confirmation sound, dry, short, gentle.",
         0.39, heard="n", level="act", rendered=3,
         listen_for="Whether both the thunk and the small rise are there, and whether the notes clash with the music."),
    shot("sig.victory", "TrackType: SFX. Victory jingle, a short warm orchestral fanfare in D with horns, strings and bells, a rising "
         "cadence that resolves on a final held chord and rings out.",
         6, heard="r", level="big", rendered=6, reach=6, fade=0.15,
         listen_for="Whether it resolves, whether it is in D beside the music, and whether it ends or is cut off."),
    shot("tw.sniper.ricochet", "TrackType: SFX. Bullet ricochet, a bullet glances off a rock and whines away through the air, falling in pitch. "
         "Outdoor recording, short, fast decay.",
         0.29, heard="f", level="few", rendered=3, unlined=True, reach=0.02, seeds=(1, 2, 3, 4),
         listen_for="Does it glance off and go somewhere? Is it smaller than tw.sniper.shot?"),
    shot("tw.aerie.release", "TrackType: SFX. A volley of many small toy rockets glides off at once, one soft rush of overlapping gentle "
         "hisses and light muffled whooshes. Quiet, warm, close dry recording, short, fast decay.",
         0.88, heard="n", level="few", rendered=3, unlined=True, seeds=(1, 3), below=2500, attack=0.01,
         listen_for="Beside tw.aerie.launch: is it many of that missile leaving at once? Is it soft enough?"),
    # The volley from the kept launches themselves, cut shorter so that each still begins on its own.
    shot("tw.aerie.release", [LAUNCHES[0], LAUNCHES[1]], 0.16, version="staggered", heard="n", level="few", rendered=3, of="tw.aerie.launch",
         unlined=True, seeds=(1, 6), fade=0.8, below=1800, attack=0.006,
         parts=[missile("second", (0.09, 0.07), 0, 2, 8), missile("third", (0.17, 0.18), -1, 3, 5), missile("fourth", (0.27, 0.25), 0, 4, 7),
                missile("fifth", (0.35, 0.36), -2, 5, 3), missile("sixth", (0.46, 0.44), -3, 6, 2), missile("seventh", (0.57, 0.55), -5, 7, 4)],
         listen_for="Beside the other version, one rush: is this the nest that leaves at once, or a row of single missiles?"),
    SHATTER,
    SHATTER | dict(version="glimmer", added=FROST, adds="the thump and the glimmer of tw.aerie.hit", over=-5,
                   listen_for="Beside the plain version: does the glimmer of tw.aerie.hit make it the same ice, or one sound too many?"),
    # The words for both gave the air alone; so the crackle is a render of its own, played at half speed, as low as the cloud.
    shot("sp.stormcloud", "TrackType: SFX. A small dark storm cloud gathers, a low rush of swirling wind swells up with faint electric "
         "crackling inside it. Outdoor recording, dark, short, fading out.",
         1.45, heard="r", level="signal", rendered=3, unlined=True, reach=0.8, seeds=(1, 2),
         parts=[part("crackle", "TrackType: SFX. An electric arc sputters softly, low irregular crackling and buzzing electricity that comes and "
                     "goes. Close dry recording, quiet.", 1.0, at=0.3, over=(-11, -7), rendered=3, seeds=(3, 2), reach=0.4, slow=2, below=2500)],
         listen_for="Is it air that gathers, with a crackle inside? Beside sp.thunderstrike: is it the same storm?"),
    shot("sp.airstrike", "TrackType: SFX. An old propeller plane flies by very low overhead, its engine drone swells up, passes close and "
         "fades into the distance. Outdoor field recording.",
         2.9, heard="r", level="signal", rendered=5, unlined=True, reach=1.4, seeds=(2, 4),
         listen_for="Does a plane come in low, pass and leave? Is there room in it for the shells' blasts?"),
    # The fire's words gave no beat that can be measured, the wings' words no fire: so three single beats are laid over the fire.
    shot("sp.dragonflight", "TrackType: SFX. A dragon breathes a long roaring stream of fire as it flies past, with slow deep whooshing wing "
         "beats. Outdoor recording, fading into the distance.",
         2.9, heard="r", level="signal", rendered=4, unlined=True, reach=1.2, seeds=(3, 1),
         parts=[part(name, "TrackType: SFX. One single slow flap of a huge leathery wing, a deep soft whoosh of air. Close dry recording, short.",
                     0.6, at=at, over=over, rendered=3, seeds=seeds, reach=0.2, fade=0.6, of="sp.dragonflight.beat")
                for name, at, over, seeds in (("first beat", 0.1, 0, (1, 2)), ("second beat", 0.75, 3, (2, 3)), ("third beat", 1.4, 0, (3, 1)))],
         listen_for="Are there great wings and fire in it, and does it pass by?"),
    shot("sp.whiteout.roar", "TrackType: SFX. A yeti roars, one long guttural animal roar like a big bear, hoarse and deep, then a last breath. "
         "Close recording, powerful, fading out.",
         1.45, heard="r", level="signal", rendered=3, unlined=True, reach=0.15, attack=0.04, seeds=(1, 4),
         listen_for="Is it a Yeti that roars, and not a bear? Does it end the storm?"),
    # As it came the cry lay at 2.4 to 4 kHz, and nothing of the wings was in it: so it is played at half speed, over wings of their own.
    shot("sp.eagles", "TrackType: SFX. An eagle gives one high piercing cry while large feathered wings flap as it takes off. Outdoor field "
         "recording, close, short.",
         0.95, heard="r", level="signal", rendered=3, unlined=True, reach=0.3, attack=0.06, slow=2, drive=3, seeds=(1, 4),
         parts=[part("wings", "TrackType: SFX. A large bird takes off, big feathered wings flap four times, soft strong whooshes of air. Close "
                     "outdoor recording, dry, short.", 1.3, at=0.12, over=-1, rendered=3, seeds=(1, 2), reach=0.3)],
         listen_for="Are both the cry and the wings in it? Is the cry low enough not to be sharp?"),
    shot("sp.menhir", "TrackType: SFX. One single deep thud of a massive boulder landing on soft wet earth, the ground shakes and mud squelches "
         "under its weight. Close dry outdoor recording, short.",
         1.15, heard="r", level="signal", rendered=3, unlined=True, reach=0.02, fade=0.85, drive=4, seeds=(2, 3),
         listen_for="Is it one heavy stone on wet ground? What is left of its weight on the laptop?"),
    shot("sp.menhir.end", "TrackType: SFX. A big stone cracks and breaks apart, heavy chunks of rock crumble and rubble falls to the ground. "
         "Close dry outdoor recording, short, fast decay.",
         0.95, heard="r", level="signal", rendered=3, unlined=True, below=7000, drive=5, seeds=(2, 3),
         listen_for="Does the stone of sp.menhir break up here?"),
    # Words for several arcs gave one snap, or two with half a second between: so it is the kept strike's own words, five bolts within
    # a third of a second, each cut so short that its snap stands alone.
    shot("sp.shockwave", STRIKES, 0.6, heard="n", level="signal", rendered=3, unlined=True, reach=0.01, fade=0.8, of="sp.thunderstrike",
         seeds=(1, 2, 3), below=4000,
         parts=[bolt("second", (0.07, 0.06, 0.09), 0, 5, 6, 4), bolt("third", (0.13, 0.15, 0.16), -1, 3, 1, 2),
                bolt("fourth", (0.22, 0.21, 0.24), -1, 6, 4, 5), bolt("fifth", (0.33, 0.35, 0.31), -3, 2, 3, 1)],
         listen_for="Beside sp.thunderstrike: is it the same electricity, several bolts at once and each smaller?"),
    # The owner on round 51: no sound for each bolt, but one intense storm, a thunder that never stops with its lightning inside it.
    loop("loop.stormcloud", STORM, 15.2, heard="r", level=("I", -24), cross=1.5, unlined=True, seeds=(3,), below=5000, drive=3,
         parts=[bed("fury", FURY, 15.2, over=-2, cross=1.5, seeds=(2,), turned=7.1, below=5000),
                bed("mass", FURY, 15.2, over=-3, cross=1.5, seeds=(4,), turned=3.4, below=2500, of="loop.stormcloud.fury")], tamed=(0.15, 5),
         standing={"LONE BAND": "a third of a decibel over the limit, in the lows of a thunder"},
         end=dict(prompt=ENDS, rendered=3, seconds=1.5, over=-10, blend=0.2, reach=0.1, fade=0.8, seeds=(1,), below=2200),
         listen_for="Meant as one intense storm: a thunder that never stops, with lightning in it. Against the other version: which one is the storm?"),
    # The owner on round 51: too buzzy, unnatural, too high and not smooth. So it is thunder without any electricity, as dark as a recorded clap.
    shot("tw.burst.arc", SMOOTH_BOLT, 0.75, heard="m", level=("L200", -26), rendered=3, unlined=True, reach=0.02,
         attack=0.005, fade=0.7, above=90, below=1800, drive=3, seeds=(1, 2, 3, 4),
         # Every seed is a knock, a gap and a second hit: two others lie in the gap, so that it runs on.
         parts=[part("runs", SMOOTH_BOLT, 0.5, at=0.045, over=-1, rendered=3, seeds=(2, 3, 4, 1), of="tw.burst.arc", reach=0.02, attack=0.02, fade=0.8, above=90, below=1300),
                part("on", SMOOTH_BOLT, 0.5, at=0.095, over=-3, rendered=3, seeds=(3, 4, 1, 2), of="tw.burst.arc", reach=0.02, attack=0.02, fade=0.8, above=90, below=1000)],
         standing={"LONG": "a longer, smoother one was ordered, and the game starts it four times a second at the most"},
         listen_for="Meant as a small smooth stroke of thunder. Of the three: which one is the Stormcaller's lightning?"),
    shot("boss.down", "TrackType: SFX. A giant stone colossus is struck down, one huge heavy blow, then its massive body crashes to the ground and "
         "rubble falls. Close dry outdoor recording, powerful, fading out.",
         2.8, heard="r", level="big", rendered=5, unlined=True, reach=0.02, fade=0.6, drive=5, below=7000, seeds=(2,), added=BLOW, adds="the blow itself", over=0,
         # In none of four seeds did the blow lead: what falls after it was as loud.
         listen_for="Is this the end of something far greater than en.death.big, the blow first and the falling after it? Does it fit every boss?"),
    shot("sp.breach", "TrackType: SFX. The ground tears open, earth and rock rip apart with a deep rumble and loose soil pours down into the hole. "
         "Close dry outdoor recording, short.",
         1.35, heard="r", level="signal", rendered=3, unlined=True, reach=0.05, fade=0.6, drive=4, below=6000, seeds=(1, 3),
         listen_for="Does the ground tear open and swallow? Is it told from sp.menhir.end, where a stone breaks up?"),
    FIRE,
    FIRE | dict(version="flames", parts=FIRE["parts"] + [flames("flames", 2), flames("more flames", 3, turned=3.0)],
        listen_for="Beside the plain version: a low flutter lies under the same crackle. Is it more of a fire, or too large a one?"),
    # The owner on the first, two renders laid together with some 60 bubbles in the loop: slower. A render played slower
    # is lower too, which nobody asked for: so the bubbles of the same render keep their pitch and are laid out one at a time, over a
    # second one of which only slow lows are left.
    loop("loop.zone.tar", TAR, 7.6, heard="n", level="loop", cross=0.4, unlined=True, seeds=(2,), rendered=10, below=1200, apart=(14, 7),
         parts=[bed("the tar itself", TAR, 7.6, over=-12, cross=0.8, seeds=(3,), of="loop.zone.tar", rendered=10, slow=3, below=320,
                    tamed=(0.1, 2))],
         listen_for="Is the bubbling slow enough now, a bubble at a time? Is it still the same thick tar, or has it become single drops?"),
    flare(5000, "Is it a flare that burns, or only a hiss? Under amb.rain: is it told from the rain? Is it ever sharp?"),
    flare(2500, "Beside the plain version, the same fizz with less of its highs: which one can stay until the wave ends? Is this one still bright?",
          version="darker"),
    shot("amb.thunder.near", NEAR_STRIKE, 1.5, heard="n", level=("L200", -22), rendered=3, unlined=True, reach=0.008, fade=0.75, below=3200, drive=6, seeds=(4, 5, 6),
         parts=[part("roll", NEAR_ROLL, 2.6, at=0.82, over=-5, rendered=6, seeds=(4, 5, 6), reach=0.35, fade=0.75, attack=0.25, below=1200)],
         listen_for="Meant as a bolt that strikes the board at once and a cloud that answers a second later: is it one crack or several blows, weather or an attack? "
                    "Beside sp.thunderstrike and boss.thunder.clap: is it told from both? Against the other version: which one is real?"),
    # Every render thins out toward its end: each lies beside another, half a round apart.
    loop("amb.sand.worm", DRAGS, 17.3, heard="n", level="ambience", cross=1.5, unlined=True, slow=2, above=110, below=1300, seeds=(2,), tamed=(0.01, 8),
         parts=[bed("second drag", DRAGS, 17.3, over=0, cross=1.5, seeds=(1,), slow=2, above=110, below=1300, tamed=(0.01, 8), turned=8.65, of="amb.sand.worm"),
                bed("weight", SLIDES, 17.3, over=-7, cross=1.5, seeds=(1,), slow=2, turned=5, tamed=(0.3, 3), of="amb.sand.worm"),
                bed("more weight", SLIDES, 17.3, over=-8, cross=1.5, seeds=(2,), slow=2, turned=13.65, tamed=(0.3, 3), of="amb.sand.worm")],
         start=dict(prompt="TrackType: SFX. A great mound of dry sand slowly heaves up and slides apart, one soft heavy swell. Close dry recording, low and dark.",
                    rendered=3, seconds=1.4, over=-1, blend=0.3, reach=0.7, fade=0.5, seeds=(1,)),
         end=dict(prompt="TrackType: SFX. A heavy mass of dry sand sinks and closes over a hollow, a deep soft sigh of sliding sand that thins out and stops. "
                  "Close dry recording, low and dark.", rendered=3, seconds=2.2, over=0, blend=0.3, reach=0.3, fade=0.95, seeds=(1,), below=1300),
         listen_for="Meant as sand pushed aside by something huge that crawls. Against the other version: is it sand, or wind, and which one has the "
                    "weight? Is there a groan in its start?"),
    shot("amb.rift.opens", TEARS, 3.2, heard="r", level=("L200", -20), rendered=5, unlined=True, reach=0.9, fade=0.6, attack=0.4, below=2400, drive=8, seeds=(2,),
         added=GAPES, adds="the mass and the crust that move with the widening", over=-1,
         listen_for="Meant as a tear that widens, slow, fast, slow. Against the other version: which one is stone? Do its late knocks disturb? Beside "
                    "boss.monolith.fall: is it clearly the smaller?"),
    # The Amber Hive's four spells (round 34).
    # The words for resin gave the thud and little of the wet: so what sticks is the render of sp.amber.taken, at half speed, right after it.
    # The levels moved take out a second landing: the first cling's letting go, and a late knock of the second lump.
    shot("sp.amber", "TrackType: SFX. A heavy lump of sticky tree resin drops onto packed earth, one thick dull thud with a wet gooey smack, and it stays "
         "stuck. Close dry recording, short, fast decay.",
         0.76, heard="n", level="signal", rendered=3, unlined=True, reach=0.02, fade=0.65, drive=4, above=60, below=4000, seeds=(3, 4),
         ride=([(0, 0), (1, 0)], [(0, 0), (0.52, 0), (0.6, -16)]),
         parts=[part("cling", MUD_LIFTS, 0.55, at=0.05, over=-5, rendered=3, seeds=(1, 2), reach=0.03, attack=0.01, fade=0.7, slow=2, above=60, below=1800,
                     ride=([(0, 0), (0.12, 0), (0.2, -13)], [(0, 0), (1, 0)]), of="sp.amber.taken")],
         listen_for="Meant as a heavy sticky lump that lands and stays. Is it told from sp.menhir, the stone, and from ui.build?"),
    # As they came, 60 to 90% of their energy lay over 2 kHz, and all three let go with a second hit at 0.255 s: it is one cling, so that goes.
    shot("sp.amber.taken", MUD_LIFTS,
         0.38, heard="n", level="few", rendered=3, unlined=True, reach=0.03, fade=0.5, above=60, below=1700, drive=3, seeds=(3, 4, 5),
         ride=([(0, 0), (0.1, 0), (0.15, -12)], [(0, 0), (0.19, 0), (0.23, -12)], [(0, 0), (0.16, 0), (0.21, -12)]),
         listen_for="Meant as amber that sticks to who touched it. Is it clearly smaller than sp.amber, and of the same stuff?"),
    *HONEY,
    SPLASH_EBB,
    SPLASH_EBB | dict(version="deeper", listen_for="Beside the plain version, with the slurp of a drain under it: which one pulls?",
                      parts=[part("drain", DRAIN, 1.15, at=0, over=-3, rendered=3, seeds=(2,), reach=0.3, attack=0.03, fade=0.2, of="sp.splash.ebb",
                                  pitched=(-3,), swell=(0.08, 9, PULL), below=1800)]),
    SPLASH_HOME,
    SPLASH_HOME | dict(version="deeper", listen_for="Beside the plain version, with a deep gulp under it: which one closes over them?",
                       parts=[part("gulp", SINKS, 1.0, at=0.02, over=-3, rendered=3, seeds=(4,), reach=0.03, fade=0.4, of="sp.splash.home", pitched=(-2,),
                                   below=1800)]),
    SPLASH,
    SPLASH | dict(version="heavier", added=POND_DEPTH, adds="a low swell under the leap and the falling back", over=-7,
                  listen_for="Beside the plain version, the same with more depth under the leap: which one is the pond?"),
    # The words for both gave the steps alone, the words for a bow being drawn one knock: so the creak is a bending beam's:
    # of its seeds 1 to 10 the first two are one knock, 4 and 10 creak unevenly, and the rest tick like a ratchet.
    shot("sp.archers", "TrackType: SFX. A few quick footsteps of men in soft leather boots on a wooden roof, then a wooden bow creaks as it is drawn. Close dry "
         "outdoor recording, small, short.",
         0.9, heard="n", level="signal", rendered=3, unlined=True, reach=0.5, fade=0.35, drive=8, seeds=(3, 1),
         parts=[part("creak", "TrackType: SFX. Dry wood bends and creaks slowly, one soft low groaning creak of a wooden beam under strain. Close dry recording, quiet.",
                     0.5, at=(0.44, 0.48), over=-7, rendered=3, seeds=(10, 4), reach=0.3, attack=0.03, fade=0.5, below=2500)],
         listen_for="Meant as bowmen who step onto a roof and bend their bows. Are they people, and few? Is the wood a roof's?"),
    # Words for two arrows at once gave a low thump with no flight in it, words for a pluck one bare note. Seeds 1 and 4 hold a note
    # outside the key, at 469 Hz, which three a second would drum in; seed 7 is a row of five even beats. All
    # lay in one band round 830 Hz: it is dipped, and each take has a pitch of its own.
    shot("sp.archers.shot", "TrackType: SFX. A wooden bow shoots an arrow, a soft low twang of the string and a short thin whoosh of the arrow leaving. Close "
         "dry recording, quiet, very short, fast decay.",
         0.24, heard="m", level=("L200", -27), rendered=3, unlined=True, reach=0.02, fade=0.7, attack=0.004, below=4500, dipped=(830, 1.5, -7),
         pitched=(-2, -1, 0, 1, 2), seeds=(2, 3, 5, 6, 8),
         listen_for="Meant as a bow's string and a short thin flight. Three a second for 20 s: does it tire? Is it told from tw.burst.throw?"),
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
    ("amb.sand.worm", "SHORT"): "it lasts as long as the worm crawls, 14 s at the most, so it never comes round",
    ("amb.sand.worm", "LATE"): "the sand heaves up out of nothing",
    ("amb.sand.worm", "IDLE"): "the sand comes to rest: what is left lies under the loop's own fading",
    ("tw.mortar.blast", "LONG"): "its brief gives the towers' heaviest sound up to 0.9 s",
    ("tw.mortar.blast", "HELD"): "take 3 has one crest that high, and the three keep one level",
    ("ui.upgrade", "HELD"): "take 2's hit is that sharp, and the three keep one level",
    ("tw.aerie.launch", "BRIGHT"): AS_IT_CAME,
    ("en.raincloud.burst", "LONG"): "its brief gives it up to 0.6 s",
    ("en.raindrop.death", "HIGHS APART"): "the render's own, left in: they hold 2% of its energy",
    ("ui.build", "HIGHS APART"): "the render's own, left in: a metal blade in stony ground",
    ("en.raindrop.death", "DULLER"): "its prompt asks for a low round drop, so that the four differ",
    ("loop.zone.tar", "PULSE"): "chance: 14 single bubbles 0.29 to 0.79 s apart are so few that some rate always fits them. Laid out in "
                                "eight other ways they raised it too, at 1.05 to 2.11 Hz",
    ("loop.zone.flare", "LONE BAND"): "what the filter leaves of the decoder's lines: the octave they lie in is 40 dB and more under the whole",
}


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("wanted", nargs="*", default=[""])
    options.add_argument("--round", type=int)
    options.add_argument("--seeds", type=int, nargs="+")
    options.add_argument("--again", action="store_true", help="replace a round the owner has not been given yet")
    options.add_argument("--cut", action="store_true")
    options.add_argument("--repeat", action="store_true")
    options = options.parse_args()
    chosen = [(path, cue) for path, cue in [*((None, cue) for cue in CUES), *render.recipes("CUES")]
              if any(cue["id"].startswith(word) for word in options.wanted)]
    if options.seeds and options.round:
        sys.exit("--seeds is for a draft: a round takes the seeds its cues name")
    if options.seeds:
        chosen = [(path, widened(cue, options.seeds)) for path, cue in chosen]
    if not chosen:
        sys.exit(f"no cue of {' '.join(options.wanted)}")
    model = Model()
    for path_of, cue in chosen:
        if options.repeat:
            repeat(cue, model)
            continue
        rendered = {}
        for part in (cue, *edges(cue), *parts(cue)):
            for prompt, seed in asks(part):
                path = kept(part, prompt, seed)
                if not path.exists():
                    if options.cut:
                        sys.exit(f"{path.name} is not rendered")
                    store(path, part, prompt, seed, model)
                rendered.setdefault(part["id"], []).append(soundfile.read(path, always_2d=True)[0])
        source = path_of or Path(__file__).resolve()
        make(cue, rendered, records.Take(source.parent.name, options.round, options.again), source.relative_to(SOUND).as_posix())


def widened(cue, seeds):
    """The cue with a take for every one of its wordings and each of these seeds."""
    prompts = [cue["prompt"]] if isinstance(cue["prompt"], str) else list(dict.fromkeys(cue["prompt"]))
    edges = {name: widened(cue[name], seeds) for name in ("start", "end") if name in cue}
    edges |= {"parts": [widened(part, seeds) for part in cue["parts"]]} if "parts" in cue else {}
    return cue | {"prompt": [prompt for prompt in prompts for _ in seeds], "seeds": list(seeds) * len(prompts)} | edges


def asks(cue):
    """The prompt and the seed of each take."""
    seeds = cue.get("seeds", SEEDS)
    prompts = [cue["prompt"]] * len(seeds) if isinstance(cue["prompt"], str) else cue["prompt"]
    return list(zip(prompts, seeds, strict=True))


def edges(cue):
    return [cue[name] | {"id": f"{cue['id']}.{name}", "channels": cue["channels"]} for name in ("start", "end") if name in cue]


def parts(cue):
    return [part | {"id": f"{cue['id']}.{part['name']}", "channels": cue["channels"]} for part in cue.get("parts", [])]


class Model:
    """Loaded at the first render."""

    def __init__(self):
        self.loaded = self.turn = None

    def render(self, prompt, seconds, seed):
        import torch
        if not self.loaded:
            self.turn = turn()
            self.loaded = load(torch)
        # generate() clamps what it decodes to full scale, which flattens the crests of loud sounds: so it is decoded here.
        with torch.inference_mode():
            latents = self.loaded.generate(prompt=prompt, duration=seconds, steps=STEPS, seed=seed, return_latents=True, disable_tqdm=True)
            wave = self.loaded.same.decode(latents)[0, :, :round(seconds * kernel.RATE)]
        return wave.numpy().T.copy()


def turn():
    """The one place at the model, held until this process ends."""
    RAW.mkdir(parents=True, exist_ok=True)
    place, told = (RAW / "turn.lock").open("a+b"), False
    while True:
        try:
            place.seek(0)
            msvcrt.locking(place.fileno(), msvcrt.LK_NBLCK, 1)
            return place
        except OSError:
            if not told:
                print("waiting for the model, which another process has", flush=True)
            told = True
            time.sleep(1)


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


def kept(cue, prompt, seed):
    asked = json.dumps([NAME, prompt, cue["rendered"], STEPS, seed])
    return RAW / f"{cue.get('of', cue['id'])}.{seed}.{hashlib.sha256(asked.encode()).hexdigest()[:8]}.wav"


def store(path, cue, prompt, seed, model):
    with Watch() as watch:
        wave = model.render(prompt, cue["rendered"], seed)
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
    for part in (cue, *edges(cue), *parts(cue)):
        for prompt, seed in asks(part):
            path = kept(part, prompt, seed)
            if path.exists():
                old, new = soundfile.read(path, always_2d=True, dtype="float32")[0], model.render(prompt, part["rendered"], seed)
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


def make(cue, rendered, take, source):
    waves, seeds = rendered[cue["id"]], [seed for _, seed in asks(cue)]
    looped = "loop" in cue
    measure, target = kernel.LEVELS[cue["level"]] if isinstance(cue["level"], str) else cue["level"]
    pieces, over = [], 0.0
    broken = [f"BROKEN RENDER, seed {seed}: peak {np.abs(wave).max():.1f} times full scale" for seed, wave in zip(seeds, waves)
              if np.abs(wave).max() > BROKEN]
    for number, wave in enumerate(waves):
        x = played(cue, wave, number)
        if "apart" in cue:
            x = spaced(cue, shaped(cue, x), seeds[number])
        else:
            x = tamed(cue, looped_cut(cue, shaped(cue, x))) if looped else ridden(cue, event(cue, shaped(cue, x)), number)
        own = kernel.level_of(x, "I" if looped else "L200", looped)
        for part in parts(cue):
            layer = shaped(part, played(part | {"unlined": cue.get("unlined")}, rendered[part["id"]][number], number))
            if looped:
                layer = turned(part, tamed(part, looped_cut(part, layer)))
                x = x + layer * kernel.amplitude(own + part["over"] - kernel.level_of(layer, "I", True))
            else:
                at, over_it = (part[key][number] if isinstance(part[key], tuple) else part[key] for key in ("at", "over"))
                x = joined(x, ridden(part, event(part, layer), number), own + over_it, at)
        if "added" in cue:
            x = joined(x, kernel.family(cue["added"])[0][0][""], own + cue["over"])
        x = kernel.driven(x, cue["drive"], looped) if "drive" in cue else x
        x = x * kernel.amplitude(target - kernel.level_of(x, measure, looped))
        over = max(over, 20 * np.log10(sounds.true_peak(x, looped)) - kernel.CEILING)
        pieces.append(x)
    pieces = [x * kernel.amplitude(-max(over, 0)) for x in pieces]
    many, family = len(pieces) > 1, ".".join(filter(None, (cue["id"], cue.get("version"))))
    files = {}
    for number, x in enumerate(pieces, 1):
        ends = {"": x} | {name: edge(cue, name, x, rendered[f"{cue['id']}.{name}"][number - 1]) for name in ("start", "end") if name in cue}
        for name, samples in ends.items():
            files[".".join(filter(None, (family, name, str(number) if many else None))) + ".wav"] = samples
    take.save(files, kernel.RATE, family)

    standing = cue.get("standing", {}) | {name: why for (id, name), why in STANDING.items() if id == cue["id"]}
    notes = [records.explained(f"HELD {over:.1f} dB under its target by the true-peak ceiling", standing)] if over > 0.05 else []
    licence = LICENCE + ("; its coded layer PolyForm-Noncommercial-1.0.0" if "added" in cue else "")
    take.record({
        "id": cue["id"], "category": render.CATEGORIES[cue["id"].split(".")[0]], "heard": cue["heard"],
        "kind": "loop" if looped else "one-shot", "way": ", ".join(filter(None, ("model", cue.get("version")))), "files": list(files),
        "measure": measure, "source": source, "licence": licence, "author": f"jTD, with {NAME}", "listen_for": cue["listen_for"],
        "model": NAME, "prompt": cue["prompt"], "seeds": seeds, "steps": STEPS, "rendered_seconds": cue["rendered"]}
        | {part["id"].rsplit(".", 1)[1]: {"prompt": part["prompt"], "seeds": [seed for _, seed in asks(part)],
                                          "rendered_seconds": part["rendered"]} for part in edges(cue)}
        | ({"parts": [{key: part[key] for key in ("name", "of", "prompt", "seeds", "rendered", "cross", "at", "over", "slow", "above", "below", "ride", "swell", "pitched", "tamed",
                                                    "turned") if key in part}
                       for part in cue["parts"]]} if "parts" in cue else {})
        | ({"added": f"a layer from code, {cue['over']} dB against the render: {cue['adds']}"} if "added" in cue else {})
        | ({"driven": f"its crests rounded by a drive of {cue['drive']} dB"} if "drive" in cue else {})
        | ({"ridden": f"the render's level moved along (seconds, dB), a list for each take: {list(cue['ride'])}"} if "ride" in cue else {})
        | ({"swollen": f"drawn along a curve of (seconds, dB) within {cue['swell'][0]} s, raised by {cue['swell'][1]} dB at most: {list(cue['swell'][2])}"}
           if "swell" in cue else {})
        | ({"pitched": f"moved by {', '.join(f'{steps:+g}' for steps in cue['pitched'])} semitones, and as much faster or slower"} if "pitched" in cue else {})
        | ({"dipped": f"{cue['dipped'][2]} dB in a band round {cue['dipped'][0]} Hz, Q {cue['dipped'][1]}"} if "dipped" in cue else {})
        | ({"order": cue["order"]} if "order" in cue else {})
        | ({"slowed": f"played {cue['slow']} times slower, and so lower"} if "slow" in cue else {})
        | ({"thinned": f"high-pass at {cue['above']} Hz, 12 dB an octave"} if "above" in cue else {})
        | ({"tamed": f"no {cue['tamed'][0]} s stay more than {cue['tamed'][1]} dB over the loop's mean"} if "tamed" in cue else {})
        | ({"apart": f"{cue['apart'][0]} of the render's own events, laid one after another round the loop"} if "apart" in cue else {})
        | ({"unlined": f"6 to 12 Hz taken out at every multiple of {LINES:.1f} Hz over {LINED} Hz, where the model's decoder leaves steady lines"}
           if cue.get("unlined") else {})
        | ({"shaped": f"low-pass at {cue['below']} Hz, 12 dB an octave" + (f"; the first {cue['attack']} s fade in" if "attack" in cue else "")}
           if "below" in cue else {"shaped": f"the first {cue['attack']} s fade in"} if "attack" in cue else {}),
        standing, notes + broken + cue.get("notes", []))
    print(f"    {family}: target {target:g} {measure}", flush=True)
    if take.number:
        enter(f"| `set1/{take.package}/r*/{family}*` | `{source}` | {licence} | jTD, with {NAME} |\n")


def played(cue, wave, number=0):
    """The render in the cue's channels, without its rumble, the decoder's lines where they go, and at the cue's speed and the take's pitch."""
    x = kernel.filtered(wave.mean(axis=1, keepdims=True) if cue["channels"] == 1 else wave, "above", 25, 0.7, False)
    x = unlined(x) if cue.get("unlined") else x
    x = signal.resample_poly(x, cue["slow"], 1, axis=0) if "slow" in cue else x
    if "pitched" in cue:
        speed = Fraction(2 ** (cue["pitched"][number] / 12)).limit_denominator(100)
        x = signal.resample_poly(x, speed.denominator, speed.numerator, axis=0)
    return x


def shaped(cue, x):
    """The render within its cue's filters, if it has any: only for a sound whose renders miss the palette by measurement."""
    for kind in ("above", "below"):
        x = kernel.filtered(x, kind, cue[kind], 0.7, False) if kind in cue else x
    if "dipped" in cue:
        hz, q, db = cue["dipped"]
        x = x + (kernel.amplitude(db) - 1) * kernel.filtered(x, "around", hz, q, False)
    return x


def ridden(cue, x, number):
    """The take with its level moved along the points of its `ride`, their corners rounded so that no bend makes an edge."""
    x = swollen(cue, x)
    if "ride" not in cue:
        return x
    points = cue["ride"][number]
    n, soft = len(x), min(round(0.012 * kernel.RATE), max(1, round(min(np.diff([at for at, _ in points])) * kernel.RATE / 2)))
    window = np.hanning(soft + 2)[1:-1]
    level = np.interp(np.arange(-soft, n + soft) / kernel.RATE, *np.array(points, dtype=float).T)
    return x * kernel.amplitude(np.convolve(level, window / window.sum(), "same")[soft:soft + n])[:, None]


def swollen(cue, x):
    """The render drawn along the curve of its `swell`: where it runs thin it is raised and where a gulp stands out it is lowered, so
    that one wave comes of a pour that gulps as it likes."""
    if "swell" not in cue:
        return x
    seconds, most, points = cue["swell"]
    window = np.hanning(round(2 * seconds * kernel.RATE) + 2)[1:-1]
    power = signal.fftconvolve(np.mean(x ** 2, axis=1), window / window.sum(), "same")
    curve = np.interp(np.arange(len(x)) / kernel.RATE, *np.array(points, dtype=float).T)
    off = curve - 10 * np.log10(np.maximum(power, 1e-12))
    gain = np.clip(off - np.median(off), -np.inf, most)
    return x * kernel.amplitude(signal.fftconvolve(np.pad(gain, len(window) // 2, "edge"), window / window.sum(), "same")
                                [len(window) // 2:len(window) // 2 + len(x)])[:, None]


def unlined(x):
    """The render without the thin steady lines that the model's decoder leaves at the multiples of RATE / 256: in 113 renders
    most stood 9 to 20 dB over what lies beside them from 4 kHz up, and in dark ones the one at 1723 Hz too. No prompt asks for them."""
    hz = np.fft.rfftfreq(len(x), 1 / kernel.RATE)
    off = np.abs(hz - np.round(hz / LINES) * LINES)
    keep = np.where(hz > LINED, np.clip((off - 3) / 3, 0, 1), 1)
    return np.fft.irfft(np.fft.rfft(x, axis=0) * keep[:, None], len(x), axis=0)


def event(cue, x):
    """The render's loudest event, from its start."""
    size = round(0.005 * kernel.RATE)
    level = np.sqrt(np.mean(x[:len(x) // size * size].reshape(-1, size, x.shape[1]) ** 2, axis=(1, 2)))
    top = int(level.argmax())
    quiet = np.flatnonzero(level[:top] < level[top] * kernel.amplitude(-30))
    start = max((quiet[-1] if len(quiet) else 0) * size, top * size - round(cue["reach"] * kernel.RATE), 0)
    x = x[start:start + round(cue["most"] * kernel.RATE)].copy()
    ramp = min(round(cue.get("attack", 0.002) * kernel.RATE), len(x))
    x[:ramp] *= (np.sin(np.pi / 2 * np.arange(ramp) / ramp) ** 2)[:, None]
    ramp = round(cue["fade"] * len(x))
    x[-ramp:] *= (np.cos(np.pi / 2 * np.arange(1, ramp + 1) / ramp) ** 2)[:, None]
    return kernel.closed(x, 0.02)


def edge(cue, name, loop, wave):
    """What leads into a loop, or away from it: the loop's own stream opening or closing under an event of the model's."""
    asked = cue[name]
    n = round(asked["seconds"] * kernel.RATE)
    way = np.arange(n) / n
    if name == "start":
        bed = loop[-n:] * (np.sin(np.pi / 2 * way) ** 2)[:, None]
    else:
        bed = kernel.filtered(loop[:n], "below", 14000 * (300 / 14000) ** way, 0.7, False) * kernel.silenced(kernel.SILENCE ** way)[:, None]
    x = kernel.filtered(wave.mean(axis=1, keepdims=True) if cue["channels"] == 1 else wave, "above", 25, 0.7, False)
    x = event(asked | {"most": asked["seconds"]}, shaped(asked, x))
    x = x * kernel.amplitude(kernel.level_of(loop, "L200", True) + asked["over"] - kernel.level_of(x, "L200", False))
    ramp = min(round(asked["blend"] * kernel.RATE), len(x))
    x[:ramp] *= (np.sin(np.pi / 2 * np.arange(ramp) / ramp) ** 2)[:, None]
    bed[:len(x)] += x
    return kernel.eased(bed, name)


def joined(x, layer, level, at=0.0):
    """The sound with a layer laid in `at` seconds after its start, its loudest 200 ms at `level`."""
    first = round(at * kernel.RATE)
    layer = layer * kernel.amplitude(level - kernel.level_of(layer, "L200", False))
    out = np.zeros((max(len(x), first + len(layer)), x.shape[1]))
    out[:len(x)] += x
    out[first:first + len(layer)] += layer
    return out


def looped_cut(cue, x):
    """The loop's last sample is followed by the one that followed it in the render: the join lies inside the crossfade."""
    size, cross = round(cue["loop"] * kernel.RATE), round(cue["cross"] * kernel.RATE)
    whole = x[kernel.RATE:kernel.RATE + size + cross]
    way = (np.pi / 2 * np.arange(cross) / cross)[:, None]
    out = whole[:size].copy()
    out[:cross] = out[:cross] * np.sin(way) + whole[size:] * np.cos(way)
    return out


def spaced(cue, x, seed):
    """The render's loudest events, each cut where it is quietest on either side, laid round the loop at uneven distances."""
    (count, spread), size, step = cue["apart"], round(cue["loop"] * kernel.RATE), round(0.005 * kernel.RATE)
    window = np.hanning(round(0.05 * kernel.RATE) + 2)[1:-1]
    level = np.sqrt(np.maximum(signal.fftconvolve(np.mean(x ** 2, axis=1), window / window.sum(), "same"), 0))[::step] + 1e-9
    tops, _ = signal.find_peaks(20 * np.log10(level), prominence=6)
    chosen = sorted(tops, key=lambda top: -level[top])[:count]
    if len(chosen) < count:
        sys.exit(f"{cue['id']}: the render holds only {len(chosen)} events that stand alone")
    chance = kernel.rng(cue["id"], "single", seed)
    gaps = chance.uniform(0.45, 1.55, count)
    places = (np.cumsum(gaps) - gaps[-1] / 2) / gaps.sum() * size  # so the wrap falls between two of them
    out, most = np.zeros((size, x.shape[1])), round(0.45 * kernel.RATE)
    for place, top in zip(places, chance.permutation(chosen)):
        before = np.flatnonzero(np.diff(level[:top + 1]) < 0)
        after = np.flatnonzero(np.diff(level[top:]) > 0)
        first = (before[-1] + 1 if len(before) else 0) * step
        last = min((top + after[0] if len(after) else len(level)) * step, first + most)
        piece = x[first:last].copy()
        rise, fall = round(0.01 * kernel.RATE), len(piece) // 3
        piece[:rise] *= (np.sin(np.pi / 2 * np.arange(rise) / rise) ** 2)[:, None]
        piece[-fall:] *= (np.cos(np.pi / 2 * np.arange(1, fall + 1) / fall) ** 2)[:, None]
        kernel.lay(out, int(place), piece * kernel.amplitude(-chance.uniform(0, spread)) / kernel.loudest(piece), True)
    return out


def tamed(cue, x):
    """The loop with its loudest moments brought down to what `tamed` allows over the mean of what is left. It is gone round as it
    plays, so the wrap stays as it was."""
    if "tamed" not in cue:
        return x
    seconds, most = cue["tamed"]
    window = np.hanning(round(2 * seconds * kernel.RATE) + 1)
    around = np.fft.rfft(np.roll(np.pad(window / window.sum(), (0, len(x) - len(window))), -(len(window) // 2)))

    def smooth(y):
        return np.maximum(np.fft.irfft(np.fft.rfft(y) * around, len(y)), 1e-15)

    power = np.mean(x ** 2, axis=1)
    level, gain = smooth(power), np.ones(len(x))
    for _ in range(20):
        gain = np.minimum(1, np.sqrt(np.mean(power * gain ** 2) * 10 ** (most / 10) / level))
    return x * smooth(gain)[:, None]


def turned(cue, x):
    return np.roll(x, -round(cue.get("turned", 0) * kernel.RATE), axis=0)


def enter(line):
    ledger = SOUND / "ledger.md"
    text = ledger.read_text(encoding="utf-8")
    if line not in text:
        with ledger.open("a", encoding="utf-8", newline="\n") as out:
            out.write(("" if text.endswith("\n") else "\n") + line)


if __name__ == "__main__":
    main()
