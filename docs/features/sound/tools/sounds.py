"""Looks at sounds for someone who cannot hear them: text first, a picture second, the owner's ear last.
Run it with the job's own Python: docs/features/sound/audition/.venv/Scripts/python docs/features/sound/tools/sounds.py ...

sounds.py stats <file, folder or glob>... [kind=...] [seconds=...] [family=all] [rate=44100]   one line a sound, its flags last
sounds.py readout <sound> [kind=...] [slices=14]              one sound as a table: level of each octave over time, its tones
sounds.py compare <old> <new> [kind=...] [seconds=...]        what changed between two rounds, sounds matched by file name
sounds.py sheet <file, folder or glob>... <out.png> [kind=...] [from=0] [to=end]   a row a sound: waveform and spectrogram,
                                                              one time, level and colour scale; out-1.png, ... past one picture
sounds.py seam <loop> <out.png>                               the wrap enlarged, the end joined to the start, with its numbers
sounds.py limits                                              every threshold with its reason and source
sounds.py refresh <manifest.json>...                          measures a package's files again and brings its records in step

The text holds the exact values; a picture only shows where to ask for them. Order: stats, then readout of what is in
doubt, then one sheet of the family.

kind= is frequent (many a second), few (every few seconds), rare, interface, loop, ambience, music (it loops) or piece
(music played once: an intro, an end, a sketch). Without it the record of the file in its package's manifest.json decides,
then a word of the file's or its folder's name (loop, amb, ambience, music, ui, interface, frequent, rare). A sound of no
known kind (kind "any") is checked for faults only, never for loudness or length. Loops, ambience and music are measured as
they play, end joined to start.
seconds= is the length the brief sets: at most that for a sound that plays once, that length for a loop. Without it the
usual length of the kind counts (sounds.py limits). stats, compare and sheet take it.
Variants of one sound (arrow-1, arrow-2 or arrow.1, arrow.2: names alike up to a number after - _ . or a space, in one
folder) are compared with each other: two for a copy, three for one that stands out. A bare number (t07, t08) makes no
family; family=all takes all the given sounds as one.

Reading a stats line
  peak, tp    highest sample and true peak between the samples, dB of full scale
  L200        loudness of the loudest 200 ms (LUFS), silence filled in round a shorter sound: compares sounds of any length.
              Looked for in steps of 5 ms, so a sharp hit may read up to 0.2 dB low.
  I           integrated loudness (LUFS), only from 1 s up. A mono file counts as one speaker, as the standard has it.
  laptop      what is lost on speakers that play nothing under 200 Hz
  crest       peak over RMS; dc: offset, share of full scale; clip: samples on a flat top
  sil a/b     ms before the sound is audible / after it has died; attack: to 70% of the peak
  tail        from the loudest moment to 40 dB under it; end: level where the sound stops, against its loudest
  bands       share of the energy: under 200 | 200-600 | 600-2k | 2k-5k | over 5k Hz; centre: spectral centroid
  width       side against mid, dB, and the correlation of left and right (below 0 it thins out in mono)
  seam        step and slope at the wrap as multiples of the largest within 20 ms of it; spectrum: change across the wrap in dB
              against the most usual elsewhere (99 of 100 places); hole: how far the level falls below the loop's quietest
  pulse       the strongest regular cycle in a bed's level, top to bottom, or the height its ticks have at least;
              repeat: likeness of its two most alike seconds

What the flags on a sound's character mean, and what they cannot tell apart
  PULSE         a bed swells on one steady beat, whole or in one band. Not seen: a cycle with under 8 rounds in the file.
                A machine that is meant to throb raises it too.
  REPEAT        a second or more of a bed comes again. A layer that repeats well under fresh sound is not seen.
  LONE BAND     a whistle, hum or strip of static stands out of a broad bed all the time, from 45 Hz up. A band 6 dB over
                the bed may read as little as 2 dB where gusts cover it: seen surely from about 9 dB. A hum that is meant
                raises it too.
  RINGS         one bare note goes on in a broad, noisy hit. A soft note meant to follow a loud knock looks the same. A
                sound made of notes, or a dull thunk of a few low tones, never raises these two, so a wrong note in it is
                not seen; nor is a chord of ringing notes, a ring under 250 Hz, or one that the rest covers.
  SPED COPY     two variants are one sound at two speeds. Notes made alike at several pitches raise it: it is what they are.
  PRESSED       crests held against a soft ceiling. Mild drive passes: up to about 3 dB on a tone, 6 dB on a noisy hit; and
                any drive on a recorded blast whose single crests stand far over the rest.
                An organ-like tone with square shoulders raises it undriven.
  HIGHS APART   more in 4-8 kHz than in 2-4 kHz, by more than white noise has: a hiss or tick laid over a duller sound.
                Highs raised less than that are not seen, and glass, sparks or a cymbal may have it by nature.
  SEAM HOLE     in music a silent wrap passes if the piece has other rests: there it may be one.
  BASS ONLY     a small speaker plays hardly any of it. Thunder that is meant to be low raises it: say so and let it stand.
Where one fault brings others with it (an offset the jumps at both ends, a cut tail a click, a repeat a pulse) only the
first is flagged, and its line says what follows.

What nothing here can tell: whether a sound fits its brief, is pleasant, real or tiring, or is in tune with the music it
plays over, and how it sits in a full mix. No flag means no known fault, never "good": only the owner's ear says that.
Known blind spots: mild distortion and hoarse synthesis, clipping of high tones (flat tops under 4 samples), a tone at
the wrong pitch, a file whose rate is mislabelled. A square wave reads as clipped, a crackle as clicks.
"""
import glob
import json
import os
import re
import sys
from collections import namedtuple

import numpy as np
import soundfile
from PIL import Image, ImageDraw, ImageFont
from scipy import signal
from scipy.ndimage import maximum_filter1d

# The makers import this file as sounds and as tools.sounds: its neighbour must be found either way.
sys.path.append(os.path.dirname(os.path.abspath(__file__)))
import character  # noqa: E402

KINDS = ("frequent", "few", "rare", "interface", "loop", "ambience", "music", "piece", "any")
LOOPED = ("loop", "ambience", "music")

# ---- Thresholds: the one place to change them. "all" holds for each kind that has no value of its own; a kind without
# any value is not checked. Sources are sections of the research notes "Game sound design for jTD", kept in the memory archive.
Limit = namedtuple("Limit", "unit reason source values")
LIMITS = {
    "true peak": Limit("dBTP at most", "above it the converter or a lossy encoder clips",
                       "craft_principles 2 and ai_practice 1 (-1 dBTP)", {"all": -1.0}),
    "loudness": Limit("LUFS from-to, L200 for effects, I for loops",
                      "what is heard often must be softest, a bed lies under the effects; effects stack, so each is made quieter than alone",
                      "proposal round ai_practice 1 and 4 (repeated -24, interface -20 to -27, impact -16 to -18, beds 7-21 dB under the "
                      "loudest effect), craft_principles 2 and 3 (the order), music_from_text (music -16 to -18); few: a start value round "
                      "first-set.md 4 (-22, a blast -20)",
                      {"frequent": (-34, -22), "few": (-32, -19), "interface": (-32, -19), "rare": (-26, -13), "loop": (-38, -19),
                       "ambience": (-42, -23), "music": (-28, -16), "piece": (-28, -16)}),
    "longest": Limit("s", "a long frequent sound overlaps itself into mud",
                     "craft_principles 3 (footsteps under a third of a second, Microsoft under 1 s); few: a start value, its table's half a "
                     "second for what is heard every few seconds; rare: proposal",
                     {"frequent": 0.33, "few": 0.5, "interface": 1.0, "rare": 8.0}),
    "shortest": Limit("s", "a short bed is soon heard repeating", "music_ambience_direction, ambience recipe (30-90 s)",
                      {"ambience": 30.0}),
    "rate": Limit("Hz", "one rate for the whole game, no resampling while it plays",
                  "proposal: 44100 as in java_playback; 48000 if the game takes Opus", {"all": 44100}),
    "clipped": Limit("samples at most", "a flat top is distortion", "proposal (ai_practice 1 counts samples at full scale; this finds "
                     "tops clipped at any level); three equal samples are also how 16 bits round one smooth crest", {"all": 3}),
    "dc": Limit("of full scale at most", "an offset clicks at both ends and eats headroom",
                "ai_practice 1 (-50 dB in one skill, -60 in the other)", {"all": 0.003}),
    "click": Limit("bend of the wave, share of the peak", "a lone sharp bend is heard as a tick; a far smaller one drowns in the sound",
                   "proposal, near the -40 dB of peak of ai_practice 1", {"all": 0.015}),
    "click alone": Limit("times the bends 20 ms either side", "inside noise, an attack or a buzzing tone the same bend is no click",
                         "proposal, the idea from ai_practice 1 (a jump far over its surroundings)", {"all": 6.0}),
    "silence before": Limit("ms at most", "the sound comes late after what is seen",
                            "proposal between the 1 ms (interface) and 30 ms (hits) of ai_practice 1",
                            {"all": 20, "frequent": 10, "interface": 10, "loop": None, "ambience": None, "music": None}),
    "cut head": Limit("dB of the peak at most, the first sample", "a sound that begins mid-wave starts with a tick", "ai_practice 1 (-40 dB)",
                      {"all": -40.0, "loop": None, "ambience": None, "music": None}),
    "silence after": Limit("ms at most", "holds a voice and memory for nothing; a piece may end in a written rest", "proposal",
                           {"all": 150, "loop": None, "ambience": None, "music": None, "piece": None}),
    "cut tail": Limit("dB of the loudest at most, where it stops", "the ear hears the sound chopped off",
                      "proposal; ai_practice 1 asks -40, which also flags a soft low decay that nobody hears stop",
                      {"all": -30.0, "loop": None, "ambience": None, "music": None}),
    "laptop": Limit("dB lost under 200 Hz at most", "small speakers play little bass, so the sound vanishes on them",
                    "craft_principles 2 and ai_practice 1 (all-low); the figure: proposal, 10 dB less is heard as half as loud",
                    {"frequent": 10.0, "few": 10.0, "interface": 10.0, "rare": 10.0}),
    "harsh": Limit("% of the energy in 2-5 kHz at most", "the ear is keenest there and tires first",
                   "claude_ears 7 (harsh is 2.5-5 kHz); the figure: proposal, for few a start value", {"frequent": 60, "few": 60, "interface": 60}),
    "bright": Limit("% of the energy over 5 kHz at most", "bright and often is what grates",
                    "ai_practice 1 (interface: half the energy); frequent: proposal, few: a start value", {"frequent": 50, "few": 50, "interface": 50}),
    "squashed": Limit("dB of crest at least", "music with no peaks left tires and buries the effects",
                      "ai_practice 4 (under about 8 dB)", {"music": 8.0, "piece": 8.0}),
    "out of phase": Limit("correlation at least", "it thins out or vanishes on one speaker", "ai_practice 1", {"all": -0.2}),
    "pulse": Limit("dB from top to bottom at most", "a bed that swells on a beat is heard as a machine; about 1 dB is the least tremolo "
                   "the ear finds in a noise", "first-set.md 3 (nothing in a bed on a regular cycle); the figure: textbook hearing, not in the notes",
                   {"loop": 1.0, "ambience": 1.0}),
    "pulse alone": Limit("times the cycles near it", "chance moves a level at every rate at once, a machine at one", "proposal", {"all": 5.0}),
    "repeat": Limit("likeness of two seconds of the loop at most", "a stretch heard twice gives the loop away; two stretches of true noise "
                    "stay under 0.1", "music_ambience_direction (short beds are caught repeating); the figure: proposal, the repeated layer "
                    "about 4 dB under the rest", {"loop": 0.3, "ambience": 0.3}),
    "lone band": Limit("dB over both sides, in a 48th of an octave", "a tone is heard through noise from about 4 dB under the noise of its "
                       "critical band, which is about 5 dB here and reads lower where the bed moves", "textbook hearing (masking of a tone by "
                       "noise), not in the notes; the figure: over the 3.4 dB that clean rain reads", {"loop": 3.7, "ambience": 3.7}),
    "ring": Limit("s of one bare note at most", "in a noisy hit it reads as a bell; a tenth of a second is about what a note needs to be heard "
                  "as one", "first-set.md 3 (long ringing partials read as a bell); the figure: proposal",
                  {"all": 0.1, "loop": None, "ambience": None, "music": None, "piece": None}),
    "broad": Limit("twelfths of an octave filled at least", "only in a sound two octaves broad is a tone a stranger; made of notes, it is the "
                   "sound", "proposal: sounds of notes fill under 20, noisy ones over 30", {"all": 24}),
    "lone share": Limit("of the energy at most", "a tone that holds nearly all of the energy is the sound itself", "proposal, a rest 10 dB "
                        "under the tone", {"all": 0.9}),
    "pressed": Limit("% of the samples within 1 dB of the peak at most, the highest 0.5% left out of the peak", "a hit that dies away spends "
                     "1-3% there; more is a wave held at a ceiling, over which a few samples may still shoot", "proposal", {"all": 4}),
    "pressed crests": Limit("width near the top against half way down at most", "a steady tone also stays near its peak, but its crests are "
                            "round (a sine 0.43); 3 dB of soft drive makes 0.56", "proposal, from the shape of a driven sine", {"all": 0.55}),
    "highs apart": Limit("dB of 4-8 kHz over 2-4 kHz at most", "struck things and weather fall with height, white noise rises 3 dB: more is a "
                         "layer of its own on top", "proposal, white noise and half a dB for chance", {"all": 3.5, "music": None, "piece": None}),
    "highs heard": Limit("dB of 4-8 kHz against the whole sound at least", "fainter highs are not heard over the rest", "proposal", {"all": -30.0}),
    "seam click": Limit("times the largest step or bend of the 20 ms either side", "a jump at the wrap ticks once a round",
                        "ai_practice 1 (2x the largest step)", {"all": 2.0}),
    "seam click floor": Limit("share of the peak", "a smaller jump is not heard; lossy files always have one",
                              "ai_practice 1 (-40 dB of peak)", {"all": 0.01}),
    "seam change": Limit("times the most usual change", "the sound turns into another at the wrap (or the loop's only hit is its first beat)",
                         "proposal", {"all": 1.3}),
    "seam change floor": Limit("dB", "a smaller change passes unheard", "proposal", {"all": 6.0}),
    "seam hole": Limit("dB below the loop's quietest", "the loop breathes at every round",
                       "music_ambience_direction (tail mixed into the start), ai_practice 1 (6 dB)", {"all": -6.0}),
    "seam silence": Limit("dB below the loop's middle", "a loop with more than a hundredth of silence has silence as its quietest; in music "
                          "it may be a rest", "proposal", {"loop": -30.0, "ambience": -30.0}),
    "sibling loudness": Limit("dB from the family's middle", "one variant stands out; the game adds the wanted spread itself",
                              "proposal, looser than the 0.5 dB of ai_practice 1", {"all": 1.5}),
    "sibling brightness": Limit("octaves from the family's middle", "one variant stands out of its family",
                                "proposal, well over the pitch spread of craft_principles 3", {"all": 0.7}),
    "sibling timing": Limit("ms from the family's middle", "one variant lands late", "ai_practice 1 (struck variants within 20 ms)",
                            {"frequent": 20, "few": 20, "interface": 20, "any": 20}),
    "sibling copy": Limit("likeness of the waves", "a variant that is a copy hides no repetition", "claude_ears 7 (variant similarity); "
                          "the figure: proposal", {"all": 0.98}),
    "sibling speed": Limit("likeness of the waves at the best speed", "variants that differ by pitch alone are heard as one sound; at 0.95 a "
                           "tenth of the energy is new", "first-set.md 4 (differ by more than pitch alone); the figure: proposal", {"all": 0.95}),
}
SAME_PITCH = 5  # cents

BANDS = (200, 600, 2000, 5000)
EXTENSIONS = (".wav", ".flac", ".ogg", ".opus", ".mp3", ".aif", ".aiff")
LSB = 1 / 32768
SILENT = 1e-4
LOUDEST_WINDOW, INTEGRATED_BLOCK, INTEGRATED_FROM = 0.2, 0.4, 1.0


def limit(name, kind):
    values = LIMITS[name].values
    return values[kind] if kind in values else values.get("all")


def db(ratio, floor=-120.0):
    return 20 * np.log10(np.maximum(ratio, 10 ** (floor / 20)))


# ---- Files

def sound_files(paths):
    if not paths:
        sys.exit("name a file, a folder or a glob; sounds.py alone prints its help")
    found = []
    for path in paths:
        if os.path.isdir(path):
            inside = sorted(f for f in os.listdir(path) if f.lower().endswith(EXTENSIONS))
            found += [os.path.join(path, f) for f in inside]
        elif any(c in path for c in "*?["):
            found += sorted(f for f in glob.glob(path) if f.lower().endswith(EXTENSIONS))
        elif os.path.isfile(path):
            found.append(path)
        else:
            sys.exit(f"no such file or folder: {path}")
    if not found:
        sys.exit(f"no sound ({', '.join(EXTENSIONS)}) in {' '.join(paths)}")
    return found


def kind_for(id, heard, looped):
    """The kind of a sound of the set, by what its recipe or record says of it."""
    group = id.split(".")[0]
    if group == "mus":
        return "music" if looped else "piece"
    if looped:
        return "ambience" if group == "amb" else "loop"
    return "interface" if group == "ui" else {"m": "frequent", "f": "few"}.get(heard, "rare")


def recorded_kind(path):
    """What the manifest over the file's folder says, None if it does not know the name."""
    folder, name = os.path.split(os.path.abspath(path))
    manifest = os.path.join(os.path.dirname(folder), "manifest.json")
    if os.path.isfile(manifest):
        with open(manifest, encoding="utf-8") as text:
            for record in json.load(text):
                if name in map(os.path.basename, record["files"]):
                    looped = record["kind"] == "loop"
                    return "any" if looped and is_edge(name) else kind_for(record["id"], record["heard"], looped)
    return None


def is_edge(name):
    """The start or the end of a loop, a file of its own: checked for faults only."""
    return re.search(r"\.(start|end)(\.\d+)?\.wav$", name) is not None


def kind_of(path, wanted=None):
    if wanted:
        if wanted not in KINDS:
            sys.exit(f"kind={wanted} is none of {', '.join(KINDS)}")
        return wanted
    named = {"music": "music", "ambience": "ambience", "ambient": "ambience", "amb": "ambience", "loop": "loop", "loops": "loop",
             "ui": "interface", "interface": "interface", "frequent": "frequent", "rare": "rare"}
    if known := recorded_kind(path):
        return known
    folder, name = os.path.split(os.path.abspath(path))
    for text in (os.path.splitext(name)[0], os.path.basename(folder)):
        words = re.split(r"[^a-z]+", text.lower())
        for word, kind in named.items():
            if word in words:
                return kind
    return "any"


def load(path):
    """Samples as (frames, channels) in -1..1, and the rate."""
    try:
        samples, rate = soundfile.read(path, dtype="float64", always_2d=True)
    except soundfile.LibsndfileError as error:
        sys.exit(f"{path} cannot be read: {error}")
    if len(samples) < 16:
        sys.exit(f"{path} is empty: {len(samples)} samples")
    return samples, rate


def around(x, before, after, looped):
    """The sound with what is heard before and after it: itself again in a loop, silence otherwise."""
    if looped:
        return np.take(x, np.arange(-before, len(x) + after), axis=0, mode="wrap")
    return np.pad(x, ((before, after), (0, 0)))


# ---- Measures

def k_weighted(x, rate):
    """The hearing filter of ITU-R BS.1770, its two stages worked out for any rate."""
    k, q = np.tan(np.pi * 1681.974450955533 / rate), 0.7071752369554196
    high = 10 ** (3.999843853973347 / 20)
    band = high ** 0.4996667741545416
    norm = 1 + k / q + k * k
    shelf = [(high + band * k / q + k * k) / norm, 2 * (k * k - high) / norm, (high - band * k / q + k * k) / norm,
             1, 2 * (k * k - 1) / norm, (1 - k / q + k * k) / norm]
    k, q = np.tan(np.pi * 38.13547087602444 / rate), 0.5003270373238773
    norm = 1 + k / q + k * k
    low_cut = [1, -2, 1, 1, 2 * (k * k - 1) / norm, (1 - k / q + k * k) / norm]
    return signal.sosfilt([shelf, low_cut], x, axis=0)


def window_power(x, size, hop):
    """Mean power of each window, summed over the channels."""
    total = np.concatenate([[0.0], np.cumsum(np.sum(x * x, axis=1))])
    starts = np.arange(0, max(1, len(x) - size + 1), hop)
    return np.maximum(0, total[np.minimum(starts + size, len(x))] - total[starts]) / size


def lufs(power):
    return -0.691 + 10 * np.log10(np.maximum(power, 1e-12))


def loudness(x, rate, looped):
    """Loudest 200 ms and, for a sound long enough, integrated loudness with its two gates."""
    window, block = round(LOUDEST_WINDOW * rate), round(INTEGRATED_BLOCK * rate)
    # A second of the loop before its start, so the filter is in full swing at the first sample.
    lead = rate if looped else window
    heard = k_weighted(around(x, lead, block, looped), rate)
    loudest = float(lufs(window_power(heard[lead:] if looped else heard, window, max(1, rate // 200)).max()))
    if len(x) < INTEGRATED_FROM * rate:
        return loudest, None
    powers = window_power(heard[lead:] if looped else heard[lead:lead + len(x)], block, block // 4)
    powers = powers[lufs(powers) > -70]
    if len(powers) == 0:
        return loudest, None
    return loudest, float(lufs(powers[lufs(powers) > lufs(powers.mean()) - 10].mean()))


def true_peak(x, looped):
    return max(np.abs(x).max(), np.abs(signal.resample_poly(around(x, 32, 32, looped), 4, 1, axis=0)).max())


def flat_tops(channel):
    """Runs of samples on flat tops at the wave's limit, at whatever level it was clipped. A smooth crest falls, within its
    own width again, about 9 times what it bends inside; a clipped one falls far more."""
    spans = []
    for wave in (channel, -channel):
        top = wave.max()
        if top < 0.01:
            continue
        still = np.concatenate([[False], (np.abs(np.diff(wave)) <= LSB / 2) & (wave[1:] >= 0.98 * top), [False]])
        edges = np.flatnonzero(np.diff(still.astype(int)))
        for first, last in zip(edges[::2], edges[1::2]):
            size = last - first + 1
            if size < 3:
                continue
            run = wave[first:last + 1]
            fall = run.min() - min(wave[max(0, first - size)], wave[min(len(wave) - 1, last + size)])
            if fall > max(24 * LSB, 20 * (run.max() - run.min())):
                spans.append((int(first), int(last) + 1))
    return spans


def clicks(x, rate, looped):
    """Samples where the wave bends sharply once, with nothing like it 20 ms before or after: a saw or square tone bends
    that sharply at every turn."""
    reach, gap = round(0.02 * rate), max(3, round(0.0004 * rate))
    pad = reach + gap + 2
    bend = np.pad(np.abs(np.diff(around(x, pad, pad, looped), 2, axis=0)).max(axis=1), 1)
    most = maximum_filter1d(bend, reach)
    shift = gap + reach // 2
    before, after = np.roll(most, shift), np.roll(most, -shift)
    lone = (bend > limit("click", "any") * np.abs(x).max()) & (bend > limit("click alone", "any") * np.maximum(before, after))
    lone &= bend >= maximum_filter1d(bend, 2 * gap + 1)
    at = np.flatnonzero(lone) - pad
    at = at[np.diff(at, prepend=-pad) > gap]
    # The two bends that span the wrap are the seam's to report.
    return at[(at > 0) & (at < len(x) - 1)] if looped else np.clip(at, 0, len(x) - 1)


def level_curve(x, rate, looped):
    """RMS over 10 ms, a value a millisecond, and the seconds between two values."""
    size, hop = round(0.01 * rate), max(1, rate // 1000)
    return np.sqrt(window_power(around(x, size // 2, size // 2, looped), size, hop) / x.shape[1]), hop / rate


def band_levels(x, rate, size, hop, floor=50):
    """Level in dB of 24 bands from 60 Hz up, a row a window, nothing lower than the floor under the loudest band."""
    edges = np.geomspace(60, min(16000, rate / 2), 25)
    points = max(size, 2048)
    place = np.digitize(np.fft.rfftfreq(points, 1 / rate), edges) - 1
    member = np.stack([place == b for b in range(24)]).astype(float)
    window = np.hanning(size)
    frames = np.lib.stride_tricks.sliding_window_view(x, size, axis=0)[::hop]
    rows = [np.sum(np.abs(np.fft.rfft(frames[i:i + 256] * window, points, axis=2)) ** 2, axis=1) @ member.T
            for i in range(0, len(frames), 256)]
    levels = 10 * np.log10(np.concatenate(rows) + 1e-20)
    return np.maximum(levels, levels.max() - floor)


def onsets(x, rate, looped):
    """Times where many bands rise at once, at least 50 ms apart."""
    size, hop = round(0.023 * rate), max(1, round(0.005 * rate))
    lead = size + 4 * hop
    levels = band_levels(around(x, lead, size, looped), rate, size, hop)
    rise = np.maximum(0, levels[3:] - levels[:-3]).mean(axis=1)
    # Noise rises and falls by itself all the time: an onset stands far out of that.
    usual = np.median(rise)
    height = max(3.0, usual + 8 * np.median(np.abs(rise - usual)))
    peaks, _ = signal.find_peaks(np.pad(rise, 1), height=height, distance=10, prominence=2.0)
    times = ((peaks - 1 + 3) * hop + size - lead) / rate
    return [max(0.0, float(t)) for t in times if t < len(x) / rate]


def spectrum(x, rate):
    power = np.sum(np.abs(np.fft.rfft(x, axis=0)) ** 2, axis=1)
    frequencies = np.fft.rfftfreq(len(x), 1 / rate)
    heard = frequencies >= 20
    power, frequencies = power[heard], frequencies[heard]
    total = power.sum() or 1e-20
    shares = np.bincount(np.digitize(frequencies, BANDS), weights=power, minlength=len(BANDS) + 1) / total * 100
    return shares, float((frequencies * power).sum() / total)


def seam_numbers(x, rate):
    side = max(8, min(round(0.02 * rate), len(x) // 2 - 2))
    ring = np.concatenate([x[-side:], x[:side]])
    step, bend = np.abs(np.diff(ring, axis=0)), np.abs(np.diff(ring, 2, axis=0))
    at_step, at_bend = step[side - 1], bend[side - 2:side].max(axis=0)
    # One bad sample at the wrap also bends the wave on its other side: the neighbours are no measure of what is usual.
    usual_step = np.delete(step, slice(side - 2, side + 1), axis=0).max(axis=0)
    usual_bend = np.delete(bend, slice(side - 3, side + 1), axis=0).max(axis=0)

    hop = max(1, min(round(0.025 * rate), len(x) // 8))
    levels = band_levels(around(x, 2 * hop, 2 * hop, True), rate, 2 * hop, hop)
    # Each change is between a window and the one that starts where it ends; the first pair meets at the wrap.
    changed = np.abs(levels[2:] - levels[:-2]).mean(axis=1)
    curve, _ = level_curve(x, rate, True)
    near = min(60, len(curve) // 4)
    lowest = min(curve[:near].min(), curve[-near:].min())
    return {
        "step": float(at_step.max()), "step_x": float((at_step / np.maximum(usual_step, 2 * LSB)).max()),
        "bend": float(at_bend.max()), "bend_x": float((at_bend / np.maximum(usual_bend, 2 * LSB)).max()),
        "change": float(changed[0]), "usual_change": float(np.percentile(changed[2:-2], 99)),
        "hole": float(min(0.0, db(lowest, -80) - db(np.percentile(curve[near:-near], 1), -80))),
        "silence": float(min(0.0, db(lowest, -80) - db(np.median(curve), -80))),
    }


def measure(path, wanted=None, rate_wanted=None, seconds=None):
    x, rate = load(path)
    kind = kind_of(path, wanted)
    looped = kind in LOOPED
    loudest = np.abs(x).max(axis=1)
    peak = loudest.max()
    m = {"path": path, "name": os.path.basename(path), "kind": kind, "looped": looped, "rate": rate, "channels": x.shape[1],
         "seconds": len(x) / rate, "x": x, "silent": bool(peak < SILENT)}
    if m["silent"]:
        return m | {"flags": ["SILENT nothing above -80 dB"]}
    m["peak"], m["true_peak"] = float(db(peak)), float(db(true_peak(x, looped)))
    m["l200"], m["integrated"] = loudness(x, rate, looped)
    m["measure"] = "I" if (looped or kind == "piece") and m["integrated"] is not None else "L200"
    m["loudness"] = m["integrated"] if m["measure"] == "I" else m["l200"]
    small = signal.sosfilt(signal.butter(4, 200, "highpass", fs=rate, output="sos"), around(x, 0, rate // 10, looped), axis=0)
    m["laptop"] = loudness(small, rate, looped)[0] - m["l200"]
    m["crest"] = float(db(peak) - db(np.sqrt(np.mean(x * x))))
    m["dc"] = float(max(x.mean(axis=0), key=abs))
    m["clipped"] = sorted({span for c in range(x.shape[1]) for span in flat_tops(x[:, c])})
    m["clip"] = sum(last - first for first, last in m["clipped"])
    m["bands"], m["centre"] = spectrum(x, rate)
    m["onsets"] = onsets(x, rate, looped)
    # The edges are judged without the offset, or it would pass for a cut head, a cut tail and a click as well.
    level = x - x.mean(axis=0)
    m["shifted"] = abs(m["dc"]) > limit("dc", kind) and np.abs(level[[0, -1]]).max() < np.abs(x[[0, -1]]).max()
    if m["shifted"]:
        x, loudest = level, np.abs(level).max(axis=1)
        peak = loudest.max()
    m["head"] = float(db(loudest[0] / peak))
    audible, alive = np.flatnonzero(loudest >= 0.01 * peak), np.flatnonzero(loudest >= max(SILENT, 0.001 * peak))
    m["before"], m["after"] = audible[0] / rate * 1000, (len(x) - 1 - alive[-1]) / rate * 1000
    m["lands"] = np.argmax(loudest >= 0.7 * peak) / rate * 1000
    m["attack"] = m["lands"] - m["before"]
    # The first bend of a one-shot is its attack; a start in mid-wave is flagged as a cut head.
    begins = 0 if looped else m["before"] / 1000 + 0.001
    m["clicks"] = [float(at / rate) for at in clicks(x, rate, looped) if at / rate >= begins]
    curve, step = level_curve(x, rate, False)
    top = curve.argmax()
    m["tail"] = float((np.flatnonzero(curve >= curve[top] * 0.01)[-1] - top) * step)
    last = x[max(0, alive[-1] + 1 - round(0.01 * rate)):alive[-1] + 1]
    m["end"] = float(db(np.sqrt(np.mean(last * last)) / curve[top]))
    if x.shape[1] == 2:
        left, right = x[:, 0], x[:, 1]
        m["width"] = float(db(np.sqrt(np.mean((left - right) ** 2) / max(1e-20, np.mean((left + right) ** 2))), -99))
        m["correlation"] = float(np.mean(left * right) / max(1e-20, np.sqrt(np.mean(left ** 2) * np.mean(right ** 2))))
    if looped:
        m["seam"] = seam_numbers(x, rate)
    m |= character_of(x, rate, kind)
    m["flags"] = flags(m, rate_wanted, float(seconds) if seconds else None)
    return m


def character_of(x, rate, kind):
    c = {"broad": character.breadth(x, rate) >= limit("broad", kind), "pressed": character.pressed(x), "highs": character.highs(x, rate)}
    if limit("pulse", kind):
        c["pulse"], c["repeat"] = character.pulse(x, rate, limit("pulse alone", kind)), character.repeat(x, rate)
        c["bands standing"] = character.standing_bands(x, rate, limit("lone band", kind))
    if limit("ring", kind):
        c["ring"] = character.bare_ring(x, rate)
    return c


# ---- Flags: a fault's name in capitals, the number, the limit in brackets

def flags(m, rate_wanted=None, seconds=None):
    kind, found = m["kind"], []

    def check(name, value, text, over=True, bound=None):
        bound = limit(name, kind) if bound is None else bound
        if bound is not None and (value > bound if over else value < bound):
            found.append(f"{text} ({'max' if over else 'min'} {bound:g})")

    check("clipped", m["clip"], f"CLIPPED {m['clip']} samples, first at {m['clipped'][0][0] / m['rate']:.3f}s" if m["clipped"] else "")
    check("true peak", m["true_peak"], f"HOT true peak {m['true_peak']:.1f} dBTP")
    check("dc", abs(m["dc"]), f"DC OFFSET {m['dc']:+.3f}{', so it starts or ends with a jump' if m['shifted'] else ''}")
    cut = limit("cut tail", kind) is not None and m["end"] > limit("cut tail", kind)
    lone = [t for t in m["clicks"] if not (cut and t > m["seconds"] - 0.002)]
    if lone:
        times = ", ".join(f"{t:.3f}s" for t in lone[:3])
        found.append(f"CLICK {len(lone)}x at {times}{', ...' if len(lone) > 3 else ''}"
                     f" (bend over {limit('click', kind):g} of the peak, alone {limit('click alone', kind):g}x)")
    check("silence before", m["before"], f"LATE {m['before']:.0f} ms of silence in front")
    check("cut head", m["head"], f"CUT HEAD first sample {m['head']:.0f} dB of the peak")
    check("silence after", m["after"], f"IDLE {m['after']:.0f} ms of silence behind")
    check("cut tail", m["end"], f"CUT TAIL ends at {m['end']:.0f} dB of its loudest{', with a click' if len(lone) < len(m['clicks']) else ''}")
    rate = int(rate_wanted or limit("rate", kind))
    if m["rate"] != rate:
        found.append(f"RATE {m['rate']} Hz (want {rate})")
    bounds = limit("loudness", kind)
    if bounds:
        check("loudness", m["loudness"], f"LOUD {m['loudness']:.1f} LUFS {m['measure']}", bound=bounds[1])
        check("loudness", m["loudness"], f"FAINT {m['loudness']:.1f} LUFS {m['measure']}", over=False, bound=bounds[0])
    # Bars of music rarely come to a round figure: a loop may miss the asked length by a hundredth.
    longest = seconds * (1.01 if m["looped"] else 1) if seconds else limit("longest", kind)
    rings = ring_flags(m)
    if rings and longest and m["ring"][1] < longest < m["seconds"]:
        rings = [f"{rings[0]}, which alone makes it LONG, {m['seconds']:.2f}s (max {longest:g})"]
    else:
        check("longest", m["seconds"], f"LONG {m['seconds']:.2f}s", bound=longest)
    check("shortest", m["seconds"], f"SHORT {m['seconds']:.1f}s", over=False, bound=seconds * 0.99 if seconds and m["looped"] else None)
    check("laptop", -m["laptop"], f"BASS ONLY loses {-m['laptop']:.0f} dB on a laptop")
    check("harsh", m["bands"][3], f"HARSH {m['bands'][3]:.0f}% in 2-5 kHz")
    check("bright", m["bands"][4], f"BRIGHT {m['bands'][4]:.0f}% over 5 kHz")
    check("squashed", m["crest"], f"SQUASHED crest {m['crest']:.1f} dB", over=False)
    if "correlation" in m:
        check("out of phase", m["correlation"], f"OUT OF PHASE correlation {m['correlation']:.2f}", over=False)
    if m["highs"][1] > limit("highs heard", kind):
        check("highs apart", m["highs"][0], f"HIGHS APART 4-8 kHz {m['highs'][0]:.1f} dB over 2-4 kHz")
    if m["pressed"][1] > limit("pressed crests", kind) and m["clip"] <= limit("clipped", kind):
        check("pressed", m["pressed"][0] * 100, f"PRESSED {m['pressed'][0] * 100:.0f}% of the samples held near the peak")
    found += rings + bed_flags(m)
    if m["looped"]:
        found += seam_flags(m)
    return found


def ring_flags(m):
    kind = m["kind"]
    if "ring" not in m or m["ring"][0] <= limit("ring", kind):
        return []
    seconds, _, hz, share = m["ring"]
    if share > limit("lone share", kind) or character.breadth(m["x"], m["rate"], [hz]) < limit("broad", kind):
        return []
    return [f"RINGS a bare note at {hertz(hz)}Hz for {seconds:.2f}s (max {limit('ring', kind):g})"]


def bed_flags(m):
    """Only a broad bed can repeat or hold a stranger: a steady hum repeats at every round and is a band by itself."""
    if "pulse" not in m:
        return []
    kind, found, again = m["kind"], [], 0
    if m["broad"] and m["repeat"][0] > limit("repeat", kind):
        alike, at, again = m["repeat"]
        found.append(f"REPEAT the second at {at:.1f}s comes again {again:.2f}s later, {alike:.2f} alike (max {limit('repeat', kind):g})")
    hz, swing = m["pulse"]
    # A stretch that comes round and round brings its own beat: a pulse in step with it is no second fault.
    in_step = again and abs(hz * again - round(hz * again)) < 0.1
    if swing > limit("pulse", kind) and not in_step:
        found.append(f"PULSE {swing:.1f} dB at {hz:.2f} Hz (max {limit('pulse', kind):g})")
    bands = m["bands standing"]
    if bands and sum(share for _, _, share in bands) <= limit("lone share", kind) and (
            character.breadth(m["x"], m["rate"], [hz for hz, _, _ in bands]) >= limit("broad", kind)):
        strongest = sorted(bands, key=lambda band: -band[1])[:3]
        found.append(f"LONE BAND at {', '.join(f'{hertz(hz)}Hz {over:.0f} dB' for hz, over, _ in strongest)} over its sides"
                     f" (max {limit('lone band', kind):g})")
    return found


def seam_flags(m):
    seam, kind, found = m["seam"], m["kind"], []
    times, floor = limit("seam click", kind), limit("seam click floor", kind) * np.abs(m["x"]).max()
    if seam["step"] > floor and seam["step_x"] > times:
        found.append(f"SEAM CLICK step {seam['step']:.3f}, {seam['step_x']:.0f}x the largest near it (max {times:g})")
    elif seam["bend"] > floor and seam["bend_x"] > times:
        found.append(f"SEAM CLICK slope jump {seam['bend']:.3f}, {seam['bend_x']:.0f}x the largest near it (max {times:g})")
    if seam["change"] > max(limit("seam change floor", kind), limit("seam change", kind) * seam["usual_change"]):
        found.append(f"SEAM CHANGE {seam['change']:.0f} dB, elsewhere {seam['usual_change']:.0f} (max {limit('seam change', kind):g}x)")
    if seam["hole"] < limit("seam hole", kind):
        found.append(f"SEAM HOLE {seam['hole']:.0f} dB (min {limit('seam hole', kind):g})")
    elif limit("seam silence", kind) and seam["silence"] < limit("seam silence", kind):
        found.append(f"SEAM HOLE {seam['silence']:.0f} dB under the loop's middle (min {limit('seam silence', kind):g})")
    if m["name"].lower().endswith(".mp3"):
        found.append("MP3 LOOP the format cannot say its exact length, so use ogg, flac or wav")
    return found


def family_name(path):
    stem = os.path.splitext(os.path.basename(path))[0]
    return os.path.join(os.path.dirname(os.path.abspath(path)), re.sub(r"[-_ .]\d+$", "", stem))


def likeness(a, b):
    """1 for the same wave at any level and any delay."""
    a, b = a.mean(axis=1), b.mean(axis=1)
    size = 2 ** int(np.ceil(np.log2(len(a) + len(b))))
    product = np.fft.irfft(np.fft.rfft(a, size) * np.conj(np.fft.rfft(b, size)), size)
    return float(np.abs(product).max() / max(1e-20, np.linalg.norm(a) * np.linalg.norm(b)))


def copy_flag(m, other):
    if os.path.splitext(m["name"])[0] == os.path.splitext(other["name"])[0]:
        return []  # one sound in two formats
    if m["rate"] != other["rate"] or max(m["seconds"], other["seconds"]) >= 10:
        return []
    alike, most = likeness(m["x"], other["x"]), limit("sibling copy", m["kind"])
    if alike > most:
        return [f"COPY of {other['name']}, {alike:.3f} alike (max {most:g})"]
    alike, cents = character.speed_likeness(m["x"], other["x"], m["rate"])
    most = limit("sibling speed", m["kind"])
    if alike > most and abs(cents) >= SAME_PITCH:
        return [f"SPED COPY of {other['name']}, {alike:.3f} alike when played {-cents:+.0f} cents (max {most:g})"]
    return []


def flag_siblings(measured, family=None):
    families = {}
    for m in measured:
        if not m["silent"]:
            families.setdefault("all" if family == "all" else family_name(m["path"]), []).append(m)
    for members in families.values():
        for i, m in enumerate(members):
            m["flags"] += next(filter(None, (copy_flag(m, other) for other in members[:i])), [])
        if len(members) < 3:
            continue
        middle = {key: np.median([m[key] for m in members]) for key in ("l200", "centre", "lands")}
        for m in members:
            for name, off, unit, more, less in (
                    ("sibling loudness", m["l200"] - middle["l200"], "dB", "LOUDER", "SOFTER"),
                    ("sibling brightness", np.log2(m["centre"] / middle["centre"]), "octaves", "BRIGHTER", "DULLER"),
                    ("sibling timing", m["lands"] - middle["lands"], "ms", "LATER", "EARLIER")):
                most = limit(name, m["kind"])
                if most is not None and abs(off) > most:
                    m["flags"].append(f"{more if off > 0 else less} than its {len(members) - 1} siblings by {abs(off):.1f} {unit} (max {most:g})")


# ---- Commands

def hertz(value):
    return f"{value / 1000:.1f}k" if value >= 1000 else f"{value:.0f}"


def line(m):
    channels = {1: "mono", 2: "stereo"}.get(m["channels"], f"{m['channels']} channels")
    parts = [f"{m['name']} [{m['kind']}] {m['seconds']:.3f}s {m['rate'] / 1000:g}kHz {channels}"]
    if not m["silent"]:
        integrated = f"I {m['integrated']:.1f} " if m["integrated"] is not None else ""
        parts.append(f"peak {m['peak']:.1f} tp {m['true_peak']:.1f}")
        parts.append(f"{integrated}L200 {m['l200']:.1f} LUFS laptop {m['laptop']:+.0f}")
        parts.append(f"crest {m['crest']:.0f} dc {m['dc']:+.3f} clip {m['clip']}")
        if not m["looped"]:
            parts.append(f"sil {m['before']:.0f}/{m['after']:.0f}ms attack {m['attack']:.0f}ms tail {m['tail']:.2f}s end {m['end']:.0f}dB")
        parts.append(f"bands {' '.join(f'{share:.0f}' for share in m['bands'])}% centre {hertz(m['centre'])}Hz")
        if "width" in m:
            parts.append(f"width {m['width']:.0f}dB corr {m['correlation']:.2f}")
        parts.append(f"onsets {len(m['onsets'])}")
        if "pulse" in m:
            parts.append(f"pulse {m['pulse'][1]:.1f}dB repeat {m['repeat'][0]:.2f}")
        if m["looped"]:
            parts.append(seam_text(m["seam"]))
    return " | ".join(parts) + " | " + ("!! " + "; ".join(m["flags"]) if m["flags"] else "no flags")


def seam_text(seam):
    return (f"seam step {seam['step_x']:.1f}x slope {seam['bend_x']:.1f}x spectrum {seam['change']:.0f}/{seam['usual_change']:.0f}dB "
            f"hole {seam['hole']:.0f}dB")


def stats(*paths, kind=None, family=None, rate=None, seconds=None):
    measured = [measure(path, kind, rate, seconds) for path in sound_files(paths)]
    flag_siblings(measured, family)
    for m in measured:
        print(line(m))
    levels = {}
    for m in measured:
        if not m["silent"]:
            levels.setdefault(m["kind"], []).append(m["l200"])
    if len(levels) > 1:
        ranked = sorted(levels.items(), key=lambda entry: -np.median(entry[1]))
        print("loudest kind first, L200 middle (range): " + ", ".join(
            f"{name} {np.median(values):.0f} ({min(values):.0f} to {max(values):.0f})" for name, values in ranked))
    flagged = sum(bool(m["flags"]) for m in measured)
    print(f"{len(measured)} sounds, {flagged} flagged. No flag is no known fault, never a verdict: the owner's ear is.")


def note_name(hz):
    steps = 12 * np.log2(hz / 440) + 69
    note = round(steps)
    return f"{('C', 'C#', 'D', 'D#', 'E', 'F', 'F#', 'G', 'G#', 'A', 'A#', 'B')[note % 12]}{note // 12 - 1}{(steps - note) * 100:+.0f}"


def readout(path, kind=None, slices=14):
    m = measure(path, kind)
    print(line(m))
    if m["silent"]:
        return
    x, rate = m["x"], m["rate"]
    slices = min(int(slices), max(1, int(m["seconds"] / 0.005)))
    size = min(len(x), max(round(0.04 * rate), len(x) // slices))
    centres = [c for c in (63, 125, 250, 500, 1000, 2000, 4000, 8000, 16000) if c / 2 ** 0.5 < rate / 2]
    edges = [c / 2 ** 0.5 for c in centres] + [centres[-1] * 2 ** 0.5]
    window = np.hanning(size)[:, None]
    place = np.digitize(np.fft.rfftfreq(size, 1 / rate), edges)
    padded = np.pad(x, ((size, size), (0, 0)))
    print(f"level of each octave (centre in Hz) in dB of a full-scale sine, over {size / rate * 1000:.0f} ms round the time; . is under -80")
    print("     time   all " + "".join(f"{hertz(c).replace('.0', ''):>5}" for c in centres))
    shown = lambda value: f"{value:5.0f}" if value >= -80 else "    ."
    for i in range(slices):
        middle = int((i + 0.5) * len(x) / slices)
        part = padded[middle + size - size // 2:][:size] * window
        power = np.mean(np.abs(np.fft.rfft(part, axis=0)) ** 2, axis=1) * 4 / (size * np.sum(window ** 2))
        bands = np.bincount(place, weights=power, minlength=len(edges) + 1)[1:len(edges)]
        print(f"{middle / rate:8.3f}s{shown(10 * np.log10(power.sum() + 1e-20))} " + "".join(shown(v) for v in 10 * np.log10(bands + 1e-20)))
    if m["onsets"]:
        print(f"onsets at {' '.join(f'{t:.2f}' for t in m['onsets'][:24])}{' ...' if len(m['onsets']) > 24 else ''} s")
    points = 4 * rate
    frequencies, power = signal.welch(x, rate, "hann", nperseg=min(len(x), 2 * rate), nfft=points, axis=0)
    power = 10 * np.log10(power.mean(axis=1) + 1e-20)
    peaks, _ = signal.find_peaks(power, height=power.max() - 40, prominence=15, distance=15 * points // rate)
    # A tone stands far over what lies a quarter octave round it; the ragged top of a noise does not.
    peaks = np.array([p for p in peaks if frequencies[p] > 30
                      and power[p] > 15 + np.median(power[int(p * 0.84):int(p * 1.19) + 1])], dtype=int)
    strongest = sorted(peaks[np.argsort(-power[peaks])][:8])
    tones = ", ".join(f"{frequencies[p]:.0f}Hz {note_name(frequencies[p])} {power[p] - power.max():.0f}dB" for p in strongest)
    print(f"tones (note and cents, dB under the strongest): {tones or 'none stands out'}")


def limits():
    for name, entry in LIMITS.items():
        values = ", ".join(f"{kind} {value}" for kind, value in entry.values.items() if value is not None)
        print(f"{name}: {values} [{entry.unit}]\n    why: {entry.reason}\n    source: {entry.source}")


COMPARED = (  # label, value, how it is written, the smallest change worth a word
    ("length s", lambda m: m["seconds"], "{:.3f}", 0.005),
    ("rate", lambda m: m["rate"], "{:.0f}", 1),
    ("channels", lambda m: m["channels"], "{:.0f}", 1),
    ("true peak dB", lambda m: m["true_peak"], "{:.1f}", 0.5),
    ("L200 LUFS", lambda m: m["l200"], "{:.1f}", 0.5),
    ("I LUFS", lambda m: m["integrated"], "{:.1f}", 0.5),
    ("laptop dB", lambda m: m["laptop"], "{:.1f}", 1),
    ("crest dB", lambda m: m["crest"], "{:.1f}", 1),
    ("attack ms", lambda m: m["attack"], "{:.0f}", 3),
    ("tail s", lambda m: m["tail"], "{:.2f}", 0.02),
    ("under 200 Hz %", lambda m: m["bands"][0], "{:.0f}", 5),
    ("200-600 %", lambda m: m["bands"][1], "{:.0f}", 5),
    ("600-2k %", lambda m: m["bands"][2], "{:.0f}", 5),
    ("2k-5k %", lambda m: m["bands"][3], "{:.0f}", 5),
    ("over 5k %", lambda m: m["bands"][4], "{:.0f}", 5),
    ("width dB", lambda m: m.get("width"), "{:.0f}", 2),
    ("onsets", lambda m: len(m["onsets"]), "{:.0f}", 1),
)


def changes(old, new):
    if old["silent"] or new["silent"]:
        return ["silent before"] * old["silent"] + ["silent now"] * new["silent"]
    said = []
    for label, value, form, least in COMPARED:
        a, b = value(old), value(new)
        if a is None or b is None:
            if a is not b:
                said.append(f"{label} {'none' if a is None else form.format(a)} -> {'none' if b is None else form.format(b)}")
        elif abs(b - a) >= least:
            said.append(f"{label} {form.format(a)} -> {form.format(b)}")
    octaves = np.log2(new["centre"] / old["centre"])
    if abs(octaves) >= 0.1:
        said.append(f"centre {hertz(old['centre'])} -> {hertz(new['centre'])}Hz ({octaves:+.1f} octaves)")
    return said


def fault(flag):
    return re.match(r"[A-Z0-9 ]*[A-Z]\b", flag).group()


def compare(old, new, kind=None, seconds=None):
    before, after = sound_files([old]), sound_files([new])
    gone, added = [], []
    if os.path.isfile(old) and os.path.isfile(new):
        pairs = [(old, new)]
    else:
        stem = lambda path: os.path.splitext(os.path.basename(path))[0]
        olds, news = {stem(p): p for p in before}, {stem(p): p for p in after}
        pairs = [(olds[n], news[n]) for n in olds if n in news]
        gone, added = [n for n in olds if n not in news], [n for n in news if n not in olds]
    olds, news = ([measure(pair[side], kind, seconds=seconds) for pair in pairs] for side in (0, 1))
    flag_siblings(olds)
    flag_siblings(news)
    same = []
    for a, b in zip(olds, news):
        had, has = {fault(f) for f in a["flags"]}, {fault(f) for f in b["flags"]}
        if a["rate"] == b["rate"] and np.array_equal(a["x"], b["x"]) and had == has:
            same.append(b["name"])
            continue
        comparable = a["rate"] == b["rate"] and max(a["seconds"], b["seconds"]) < 60
        alike = f", wave {likeness(a['x'], b['x']):.2f} alike" if comparable else ""
        print(f"{b['name']} [{b['kind']}]{alike}: {'; '.join(changes(a, b)) or 'no number here moved enough to name'}")
        for word, some in (("cured", had - has), ("still", had & has)):
            if some:
                print(f"    {word}: {', '.join(sorted(some))}")
        for flag in b["flags"]:
            if fault(flag) not in had:
                print(f"    NEW: {flag}")
    for word, names in (("the same samples", same), ("gone", gone), ("added", added)):
        if names:
            print(f"{word}: {', '.join(names)}")


# ---- Pictures

BACK, PANEL, BEYOND = (0x16, 0x18, 0x1C), (0x20, 0x23, 0x29), (0x0C, 0x0D, 0x0F)
TEXT, DIM, GRID = (225, 225, 225), (160, 165, 175), (70, 75, 85)
WAVE, BAD, CENTRE = (120, 190, 235), (255, 90, 80), (90, 240, 150)
HEAT = ((0, (0, 0, 8)), (0.25, (60, 15, 110)), (0.5, (165, 45, 95)), (0.75, (240, 120, 40)), (1, (255, 250, 170)))
RANGE_DB = 80
LOWEST_HZ = 40
WIDEST = 1560


def font(size):
    return ImageFont.load_default(size)


def spectrogram(x, rate, start, end, width, height, highest, looped):
    """Power in dB of a full-scale sine, a column a pixel over start..end, log frequency upwards. A loop runs on into itself
    at both edges, so a streak there is its seam."""
    size = 1024 if end - start < 2 else 2048
    padded = around(x, size, 2 * size, looped)
    a_pixel = (end - start) / width
    # A pixel longer than a window's quarter holds several windows and shows the loudest, so no short event falls between.
    windows = int(np.clip(np.ceil(a_pixel * rate / (size / 4)), 1, 8))
    window = np.hanning(size)
    scale = (window.sum() / 2) ** 2
    rows = np.geomspace(highest, LOWEST_HZ, height)
    frequencies = np.fft.rfftfreq(4 * size, 1 / rate)
    picture = np.full((height, width), -200.0)
    for column in range(width):
        middles = ((start + (column + (np.arange(windows) + 0.5) / windows) * a_pixel) * rate).astype(int)
        firsts = middles[middles < len(x)] - size // 2 + size
        if len(firsts) == 0:
            break
        power = np.max([(np.abs(np.fft.rfft(padded[f:f + size] * window[:, None], 4 * size, axis=0)) ** 2).mean(axis=1) for f in firsts], axis=0)
        picture[:, column] = np.where(rows < rate / 2, np.interp(rows, frequencies, 10 * np.log10(power / scale + 1e-20)), -200)
    return picture


def heat(levels):
    place = np.clip((levels + RANGE_DB) / RANGE_DB, 0, 1)
    stops = [stop for stop, _ in HEAT]
    return np.stack([np.interp(place, stops, [colour[c] for _, colour in HEAT]) for c in range(3)], axis=-1).astype(np.uint8)


def draw_wave(draw, box, x, rate, start, end, scale, marks=(), clipped=()):
    """Highest and lowest sample a column, or the samples joined when enlarged; marks and flat tops in red."""
    left, top, right, bottom = box
    width, middle, half = right - left, (top + bottom) / 2, (bottom - top) / 2 - 1
    across = lambda seconds: left + (seconds - start) / (end - start) * width
    down = lambda value: float(middle - np.clip(value / scale, -1, 1) * half)
    draw.rectangle(box, fill=PANEL)
    stop = across(len(x) / rate)
    if stop < right:
        draw.rectangle((max(left, stop), top, right, bottom), fill=BEYOND)
        draw.line((stop, top, stop, bottom), fill=DIM)
    draw.line((left, middle, right, middle), fill=GRID)
    if (end - start) * rate < 2 * width:
        first, last = max(0, int(np.ceil(start * rate))), min(len(x), int(end * rate) + 1)
        for c in range(x.shape[1]):
            points = [(across(i / rate), down(x[i, c])) for i in range(first, last)]
            draw.line(points, fill=WAVE, width=2)
            if len(points) < width / 6:
                for px, py in points:
                    draw.ellipse((px - 2, py - 2, px + 2, py + 2), fill=TEXT)
    else:
        for column in range(width):
            first = int((start + column / width * (end - start)) * rate)
            part = x[first:max(first + 1, int((start + (column + 1) / width * (end - start)) * rate))]
            if len(part):
                draw.line((left + column, down(part.max()), left + column, down(part.min())), fill=WAVE)
    for first, last in clipped:
        px, py = across(first / rate), down(x[first, np.abs(x[first]).argmax()])
        if left <= px <= right:
            draw.line((px, py - 2, px, py + 2), fill=BAD, width=3)
    for at in marks:
        px = across(at)
        if left <= px <= right:
            draw.polygon(((px - 6, top), (px + 6, top), (px, top + 11)), fill=BAD)
            draw.line((px, top, px, bottom), fill=BAD)


def draw_spectrogram(picture, draw, box, x, rate, start, end, highest, looped=False, centre=None):
    left, top, right, bottom = box
    height = bottom - top
    picture.paste(Image.fromarray(heat(spectrogram(x, rate, start, end, right - left, height, highest, looped))), (left, top))
    down = lambda hz: top + np.log(highest / hz) / np.log(highest / LOWEST_HZ) * height
    for hz in (100, 1000, 5000):
        draw.line((left - 4, down(hz), left, down(hz)), fill=DIM)
        draw.text((left - 6, down(hz)), hertz(hz).replace(".0", ""), fill=DIM, font=font(11), anchor="rm")
    if centre and LOWEST_HZ < centre < highest:
        for px in range(left, right, 12):
            draw.line((px, down(centre), px + 5, down(centre)), fill=CENTRE)


def ticks(draw, left, right, y, start, end, unit="s"):
    span = end - start
    step = next(s for s in (n * 10.0 ** p for p in range(-5, 4) for n in (1, 2, 5)) if span / s <= 8)
    for i in range(int(np.ceil(start / step - 1e-9)), int(end / step + 1e-9) + 1):
        px = left + (i * step - start) / span * (right - left)
        draw.line((px, y, px, y + 4), fill=DIM)
        draw.text((px, y + 6), f"{i * step * (1000 if unit == 'ms' else 1):g}{unit}", fill=DIM, font=font(11), anchor="mt")


def wrapped(draw, text, face, width, most):
    lines = [""]
    for word in text.split():
        joined = f"{lines[-1]} {word}".strip()
        if draw.textlength(joined, font=face) <= width:
            lines[-1] = joined
        else:
            lines.append(word)
    return lines if len(lines) <= most else lines[:most - 1] + [lines[most - 1] + " ..."]


def sheet(*args, kind=None, start=0, end=None, family=None, rate=None, seconds=None):
    if len(args) < 2 or not args[-1].lower().endswith(".png"):
        sys.exit("sheet <file, folder or glob>... <out.png>")
    out = args[-1]
    measured = [measure(path, kind, rate, seconds) for path in sound_files(args[:-1])]
    flag_siblings(measured, family)
    lengths = [m["seconds"] for m in measured]
    if end is None and max(lengths) > 8 * min(lengths):
        print("The shortest sound is a sliver beside the longest: give the short ones a sheet of their own, or to= seconds.")
    start, end = float(start), float(end or max(lengths))
    scale = max(np.abs(m["x"]).max() for m in measured)
    highest = min(20000, max(m["rate"] for m in measured) / 2)
    row, a_page, wave, picture_left = 122, 12, (285, 745), 785
    pages = [measured[i:i + a_page] for i in range(0, len(measured), a_page)]
    for number, page in enumerate(pages, 1):
        picture = Image.new("RGB", (WIDEST, 30 + row * len(page) + 26), BACK)
        draw = ImageDraw.Draw(picture)
        draw.text((wave[0], 8), f"waveform, full height is {db(scale):.1f} dBFS; red: click, clipped; dark: over", fill=DIM, font=font(12))
        draw.text((picture_left, 8), f"spectrogram in Hz, black {-RANGE_DB} dB to pale yellow 0 dB; green dashes: centroid", fill=DIM, font=font(12))
        for i, m in enumerate(page):
            top, bottom = 30 + row * i, 30 + row * (i + 1) - 6
            draw.text((8, top), m["name"], fill=TEXT, font=font(15))
            facts = [f"{m['kind']}  {m['seconds']:.2f}s  {m['rate'] / 1000:g}kHz"]
            if not m["silent"]:
                facts.append(f"{m['measure']} {m['loudness']:.1f} LUFS  tp {m['true_peak']:.1f}  {hertz(m['centre'])}Hz")
            for j, fact in enumerate(facts):
                draw.text((8, top + 19 + 14 * j), fact, fill=DIM, font=font(12))
            short = "; ".join(re.sub(r" \((max|min|want|bend)[^)]*\)", "", flag) for flag in m["flags"]) or "no flags"
            for j, text in enumerate(wrapped(draw, short, font(12), wave[0] - 20, 5)):
                draw.text((8, top + 49 + 13 * j), text, fill=BAD if m["flags"] else DIM, font=font(12))
            draw_wave(draw, (wave[0], top, wave[1], bottom), m["x"], m["rate"], start, end, scale, m.get("clicks", ()), m.get("clipped", ()))
            draw_spectrogram(picture, draw, (picture_left, top, WIDEST - 8, bottom), m["x"], m["rate"], start, end, highest, m["looped"], m.get("centre"))
        foot = 30 + row * len(page) - 4
        ticks(draw, *wave, foot, start, end)
        ticks(draw, picture_left, WIDEST - 8, foot, start, end)
        path = out if len(pages) == 1 else f"{out[:-4]}-{number}.png"
        picture.save(path)
        print(path)


def seam(path, out):
    if not out.lower().endswith(".png"):
        sys.exit("seam <loop> <out.png>")
    m = measure(path, None if kind_of(path) in LOOPED else "loop")
    if m["silent"]:
        sys.exit(f"{path} is silent")
    x, rate = m["x"], m["rate"]
    # More of the loop on both sides than is drawn, so the spectrogram's own edges stay out of the picture.
    drawn, margin = min(rate, len(x) // 2), 4096
    ring = np.take(x, np.arange(-drawn - margin, drawn + margin), axis=0, mode="wrap")
    side, wrap = drawn / rate, (drawn + margin) / rate
    found = seam_flags(m)
    picture = Image.new("RGB", (WIDEST, 760), BACK)
    draw = ImageDraw.Draw(picture)
    draw.text((8, 6), f"{m['name']}: the end (left) joined to the start (right), the wrap at 0", fill=TEXT, font=font(16))
    draw.text((8, 28), f"{seam_text(m['seam'])}    {'; '.join(found) or 'no seam flags'}", fill=BAD if found else DIM, font=font(14))
    left, right, top = 60, WIDEST - 12, 54
    for half, height, unit in ((0.0015, 190, "ms"), (0.06, 170, "ms"), (side, 100, "s")):
        half = min(half, side)
        near = ring[max(0, int((wrap - half) * rate)):int((wrap + half) * rate) + 1]
        scale = max(np.abs(near).max(), 1e-3)
        draw_wave(draw, (left, top, right, top + height), ring, rate, wrap - half, wrap + half, scale)
        draw.text((left - 6, top + 6), f"{db(scale):.0f}dB", fill=DIM, font=font(11), anchor="rm")
        draw.line(((left + right) / 2, top, (left + right) / 2, top + height), fill=BAD)
        ticks(draw, left, right, top + height, -half, half, unit)
        top += height + 26
    draw_spectrogram(picture, draw, (left, top, right, top + 150), ring, rate, wrap - side, wrap + side, min(20000, rate / 2))
    for y in range(top, top + 150, 10):
        draw.line(((left + right) / 2, y, (left + right) / 2, y + 3), fill=BAD)
    picture.save(out)
    print(f"{m['name']}: {seam_text(m['seam'])} | {'!! ' + '; '.join(found) if found else 'no seam flags'}\n{out}")


def refresh(*manifests):
    import records  # builds on this file
    records.refresh(manifests)


def main(arguments):
    commands = {"stats": stats, "readout": readout, "compare": compare, "sheet": sheet, "seam": seam, "limits": limits, "refresh": refresh}
    if not arguments or arguments[0] not in commands:
        sys.exit(__doc__)
    option = re.compile(r"(kind|family|rate|from|to|slices|seconds)=(.+)")
    positional = [a for a in arguments[1:] if not option.fullmatch(a)]
    named = dict(option.fullmatch(a).groups() for a in arguments[1:] if option.fullmatch(a))
    renamed = {"from": "start", "to": "end"}
    try:
        commands[arguments[0]](*positional, **{renamed.get(k, k): v for k, v in named.items()})
    except TypeError as error:
        # Only a call that does not fit its command; anything raised deeper is a fault of this script.
        if error.__traceback__.tb_next is None:
            sys.exit(f"{error}\nRun sounds.py alone for its help.")
        raise


if __name__ == "__main__":
    main(sys.argv[1:])
