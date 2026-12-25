"""The one kernel of every effect and ambience: sources, shaping, spaces, variants, loops and levels. README.md says how
a recipe is written; render.py writes the files.

Units: seconds, Hz and dB. Whatever moves is one value: a number, a list of (seconds, value) points, or wander(...).
A signal is an array of samples by channels.
"""
import hashlib
import sys
from pathlib import Path
from types import SimpleNamespace

import numpy as np
from scipy import signal

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "tools"))
import sounds  # noqa: E402  the measuring tool: what levels a sound is also what judges it

RATE = 44100  # another rate draws other noise: the same recipes, not the same waves
CEILING = -1.02  # rounding to 16 bits may lift a peak by a hair

# The classes of first-set.md section 4: what is measured (the loudest 200 ms, integrated loudness or the true peak) and its
# target. A recipe may give such a pair itself: thunder goes by ("peak", dB), as loudness discounts lows and would make it
# far too strong.
LEVELS = {"act": ("L200", -20), "many": ("L200", -24), "few": ("L200", -22), "signal": ("L200", -18), "big": ("L200", -16),
          "ambience": ("I", -30), "loop": ("I", -28)}

# Partials of a struck thing over its lowest. STONE is dense and in no simple ratio, so no note stands out of it.
STONE = (1, 1.43, 1.91, 2.37, 3.13, 4.21, 5.67)
MALLET = (1, 3.93, 9.2)
CHIME = (1, 2.76, 5.4, 8.93)

SILENCE = 0.001


# ---- A recipe: plain data, so that a correction is one value in one place

def layer(name, source, at=0.0, gain=0.0, attack=0.001, hold=0.0, fall=None, level=None, above=None, below=None,
          around=None, q=0.7, drive=0.0, reverse=False, dry=False):
    """One part of a sound. `gain` is where its loudest 10 ms lie against the other layers' (its mean, for a bed), after
    all shaping, so a darker or shorter layer keeps its weight. `fall` is the time to die away by 60 dB. In a loop, a
    layer with no `fall` is a bed: it lasts the whole loop. `dry` keeps it out of the space."""
    return dict(locals())


def sound(id, *layers, heard, level, seconds=None, loop=None, variants=1, vary=None, air=-16.0, space="open",
          stereo=False, drive=0.0, trim=0.0, lead=0.0, start=None, end=None, listen_for="", standing=None, steps=None):
    """`seconds` is the most a one-shot may last, after `lead` seconds of silence; `loop` the exact length of a loop. `vary` bounds what variants differ by:
    pitch (cents, the whole sound), gain (dB), time (%) and colour (% of every cutoff), each layer by itself.
    `start` and `end` of a loop are (seconds, [layers]). `standing` gives the reason for each flag left standing.
    `level` is a class of LEVELS or a pair like its values; `trim` moves it, by what the owner's slider said."""
    if (seconds is None) == (loop is None):
        raise ValueError(f"{id}: give seconds or loop")
    if variants > 1 and not vary:
        raise ValueError(f"{id}: say what its variants vary by")
    order = "sequence" if steps else None
    steps = steps or [layers]
    for step in steps:
        names = [part["name"] for part in [*step, *(start or (0, []))[1], *(end or (0, []))[1]]]
        if len(set(names)) < len(names):
            raise ValueError(f"{id}: two layers share a name, and with it their random numbers")
    return dict(id=id, steps=steps, order=order, heard=heard, level=level, seconds=seconds, loop=loop, variants=variants,
                vary=vary, air=air, space=space, stereo=stereo, drive=drive, trim=trim, lead=lead, start=start, end=end,
                listen_for=listen_for, standing=standing, way="code", version=None)


def sequence(id, steps, **values):
    """One-shots the game plays in order, a list of layers for each. `trim` may be a list too, for one that grows."""
    return sound(id, steps=steps, variants=len(steps), vary={"pitch": 0}, **values)


def version(original, name, **changes):
    """The same sound changed in one direction: version(SPLASH, "heavier", low=dict(gain=0), chips=None, air=-12)."""
    changed = dict(original, version=name, way=f"code, {name}")
    known = {part["name"] for step in original["steps"] for part in step}
    for key, value in changes.items():
        if key in known:
            changed["steps"] = [[dict(part, **(value or {})) if part["name"] == key else part for part in step
                                 if part["name"] != key or value is not None] for step in changed["steps"]]
        elif key in original:
            changed[key] = value
        else:
            raise ValueError(f"{original['id']} has no layer or value {key}")
    return changed


# ---- Chance: every number comes from the names above it, so a change to one layer leaves the others as they were

def rng(*names):
    digest = hashlib.sha256("/".join(map(str, names)).encode()).digest()
    return np.random.default_rng(int.from_bytes(digest[:8], "little"))


def drawn(spec, variant, *names):
    """-1..1 for a variant, 0 for the first, which is the recipe as written. The others stand evenly apart."""
    if variant == 0:
        return 0.0
    count = spec["variants"]
    places = np.linspace(-1, 1, count)
    places = places[places != 0]
    return float(rng(spec["id"], "vary", *names).permutation(places)[variant - 1])


def take_of(spec, part, variant, wrap):
    vary = {"pitch": 0, "gain": 0, "time": 0, "colour": 0} | (spec["vary"] or {})
    name = part["name"]
    time = 1 + drawn(spec, variant, "time", name) * vary["time"] / 100
    return SimpleNamespace(
        whole=(spec["id"], variant), names=(spec["id"], variant, name), wrap=wrap, channels=2 if spec["stereo"] else 1,
        pitch=2 ** (drawn(spec, variant, "pitch") * vary["pitch"] / 1200), time=time,
        gain=drawn(spec, variant, "gain", name) * vary["gain"],
        colour=(1 + vary["colour"] / 100) ** drawn(spec, variant, "colour", name),
        fall=part["fall"] and part["fall"] * time)


# ---- Values that move

def wander(low, high, hold=(0.5, 3.0), name=None):
    """Slow motion with no cycle: random targets, each reached after a random time within `hold`. Wanderers of one name and
    hold move together, each in its own range: a gust that grows louder and brighter."""
    def path(n, take, key):
        chance = rng(*take.whole, name) if name else rng(*take.names, key)
        total, times, targets = n / RATE, [0.0], [chance.random()]
        while times[-1] < total:
            times.append(times[-1] + chance.uniform(*hold))
            targets.append(chance.random())
        times, targets = np.array(times), np.array(targets)
        if take.wrap:
            times *= total / times[-1]
            targets[-1] = targets[0]
        now = np.arange(n) / RATE
        leg = np.clip(np.searchsorted(times, now, side="right") - 1, 0, len(times) - 2)
        way = (now - times[leg]) / (times[leg + 1] - times[leg])
        return targets[leg] + (targets[leg + 1] - targets[leg]) * (0.5 - 0.5 * np.cos(np.pi * way))
    return SimpleNamespace(low=low, high=high, path=path)


def curve(value, n, take, key, ratio=False):
    """The value at each sample, or one number. `ratio` moves evenly in octaves, as pitch and cutoffs do."""
    into, back = (np.log, np.exp) if ratio else (np.asarray, np.asarray)
    if isinstance(value, SimpleNamespace):
        return back(into(value.low) + (into(value.high) - into(value.low)) * value.path(n, take, key))
    if isinstance(value, (list, tuple)):
        times, values = np.array(value, dtype=float).T
        return back(np.interp(np.arange(n) / RATE, times * take.time, into(values)))
    return float(value)


def amplitude(db):
    return 10 ** (np.asarray(db) / 20)


def silenced(ratio):
    """The last 60 dB brought to a true zero, so that no layer stops with a step."""
    return np.maximum(0, ratio - SILENCE) / (1 - SILENCE)


def note(name):
    """note("D4") in Hz, A4 = 440."""
    steps = {"C": 0, "D": 2, "E": 4, "F": 5, "G": 7, "A": 9, "B": 11}[name[0]] + name.count("#") - name.count("b")
    return 440 * 2 ** ((steps - 9) / 12 + int(name.strip("ABCDEFG#b")) - 4)


# ---- Sources: each returns make(n, take), a signal of n samples

def tone(hz, shape="sine", voices=(0,), fm=None, wide=0.0):
    """A sine, saw, square or triangle, no partial above hearing. `voices` are cents of detune, spread by `wide`. `fm` is
    (ratio, index): a sine bent by another."""
    def make(n, take):
        pitch = np.broadcast_to(curve(hz, n, take, "hz", ratio=True) * take.pitch, n)
        out = np.zeros((n, take.channels))
        for i, cents in enumerate(voices):
            heard = pitch * 2 ** (cents / 1200)
            turns = turned(heard, take.wrap) + (rng(*take.names, "phase", i).random() if len(voices) > 1 else 0)
            if fm:
                ratio, index = fm[0], curve(fm[1], n, take, "index")
                if np.max(heard * (1 + ratio * (index + 2))) > RATE / 2:
                    raise ValueError(f"{'/'.join(map(str, take.names))}: this fm folds back under {RATE / 2:.0f} Hz")
                wave = np.sin(2 * np.pi * turns + index * np.sin(2 * np.pi * turned(heard * ratio, take.wrap)))
            else:
                wave = partials(turns, heard, shape)
            place = wide * (2 * i / (len(voices) - 1) - 1) if len(voices) > 1 else 0
            out += wave[:, None] * panned(place, take.channels)
        return out
    return make


def turned(hz, wrap):
    """Turns of a phase; in a loop pulled to a whole number, so the end meets the start."""
    total = hz.sum() / RATE
    scale = max(1, round(total)) / total if wrap else 1
    return np.concatenate([[0], np.cumsum(hz[:-1])]) * scale / RATE


def partials(turns, hz, shape):
    if shape == "sine":
        return np.sin(2 * np.pi * turns)
    step, power = {"saw": (1, 1), "square": (2, 1), "triangle": (2, 2)}[shape]
    spin = np.exp(2j * np.pi * turns)
    each, now, out = spin ** step, spin, np.zeros(len(turns))
    top = min(18000, RATE / 2.2)
    for k in range(1, int(top / hz.min()) + 1, step):
        sign = -1 if shape == "triangle" and k % 4 == 3 else 1
        out += sign / k ** power * np.clip((top - k * hz) / 2000, 0, 1) * now.imag
        now = now * each
    return out


def panned(place, channels):
    if channels == 1:
        return np.ones(1)
    return np.sqrt(2) * np.array([np.cos((place + 1) * np.pi / 4), np.sin((place + 1) * np.pi / 4)])


def noise(colour="white", wide=0.0):
    """white, pink or brown, or the level of each octave as {centre in Hz: dB}. `wide` spreads what lies over 300 Hz."""
    def make(n, take):
        chance = rng(*take.names, "noise")
        return coloured(chance, n if take.wrap else max(n, 4096), colour, wide, take.channels)[:n]
    return make


def coloured(chance, n, colour, wide, channels):
    hz = np.fft.rfftfreq(n, 1 / RATE)
    octaves = np.log2(np.maximum(hz, 1) / 1000)
    if isinstance(colour, dict):
        centres = np.log2(np.array(list(colour)) / 1000)
        # An octave of white noise holds 3 dB more than the one below it.
        shape = np.interp(octaves, centres, np.array(list(colour.values())) - 3.01 * centres)
    else:
        shape = octaves * {"white": 0, "pink": -3.01, "brown": -6.02}[colour]
    response = amplitude(shape) * (hz >= 25)
    white = lambda: np.fft.rfft(chance.standard_normal(n))
    middle = np.fft.irfft(white() * response, n)
    if channels == 1:
        return middle[:, None]
    side = np.fft.irfft(white() * response * hz ** 2 / (hz ** 2 + 300 ** 2), n) * wide
    return np.stack([middle + side, middle - side], axis=1)


def strike(hz, ratios=STONE, hard=0.5, damp=1.0):
    """A struck body: its partials die away, the higher the sooner (`damp`), the lowest in the layer's `fall`. `hard`, 0 to
    1, is how much of them the blow wakes. Each variant is struck at another spot: its partials weigh differently."""
    def make(n, take):
        if not take.fall:
            raise ValueError(f"{'/'.join(map(str, take.names))}: a strike needs a fall")
        chance, now = rng(*take.names, "strike"), np.arange(n) / RATE
        pitch, out = hz * take.pitch, np.zeros(n)
        for i, ratio in enumerate(ratios):
            bent = ratio * (1 + 0.012 * chance.uniform(-1, 1) * (i > 0))
            weight = ratio ** (-3 * (1 - hard)) * amplitude(chance.uniform(-4, 4))
            if pitch * bent < 18000:
                out += weight * np.sin(2 * np.pi * pitch * bent * now) * SILENCE ** (now / take.fall * (ratio ** damp - 1))
        return np.repeat(out[:, None], take.channels, axis=1)
    return make


def grains(rate, hz, fall, spread=24.0, q=0.7, tonal=0.0, wide=0.0, rise=0.0012):
    """A cloud of small events, `rate` a second: drops, debris, crackle. Each is a burst of noise round a pitch within `hz`,
    dying within `fall` = (shortest, longest), up to `spread` dB under the loudest, at its own place across `wide`. Keep q
    under 1: a narrow band beeps. `tonal`, 0 to 1, turns noise into a blip that rises, for water. `rise` is each event's own
    attack: long events that swell are the surges of thunder."""
    def make(n, take):
        chance = rng(*take.names, "grains")
        density = np.broadcast_to(np.maximum(0, curve(rate, n, take, "rate")), n) / RATE
        due = np.cumsum(density)
        places = np.searchsorted(due, chance.random(chance.poisson(due[-1])) * due[-1])
        out = np.zeros((n, take.channels))
        for place in places:
            size = chance.uniform(*fall)
            now = np.arange(max(8, round(size * RATE))) / RATE
            pitch = np.exp(chance.uniform(*np.log(hz))) * take.colour
            burst = signal.lfilter(*signal.iirpeak(min(pitch, RATE * 0.45), q, fs=RATE), chance.standard_normal(len(now)))
            burst /= np.sqrt(np.mean(burst ** 2)) + 1e-9
            if tonal:
                burst = burst * (1 - tonal) + tonal * 1.4 * np.sin(2 * np.pi * pitch * now * (1 + 0.15 * now / size))
            # A burst that begins at once is a key being pressed.
            soft = np.sin(np.pi / 2 * np.minimum(1, now / min(rise, size / 4))) ** 2
            burst *= soft * silenced(SILENCE ** (now / size)) * amplitude(-chance.uniform(0, spread))
            lay(out, place, burst[:, None] * panned(chance.uniform(-wide, wide), take.channels), take.wrap)
        return out
    return make


def arc(rate, hz, fall=(0.0008, 0.003), jitter=0.3, miss=0.15, spread=12.0):
    """An electric discharge: snaps that come nearly, but not quite, on a beat of `rate` a second, some of them missing. Fast
    enough they are a buzz, slower a sputter. Each is a bare burst of noise from `hz` = (low, high) up, dying within `fall`, up
    to `spread` dB under the loudest; `jitter` is how far each interval strays, as a share of it."""
    def make(n, take):
        chance = rng(*take.names, "arc")
        speed = np.broadcast_to(curve(rate, n, take, "rate", ratio=True), n)
        out, at = np.zeros((n, take.channels)), 0.0
        while at < n:
            size = max(16, round(chance.uniform(*fall) * RATE))
            low = min(np.exp(chance.uniform(*np.log(hz))) * take.colour, RATE * 0.4)
            burst = signal.lfilter(*signal.butter(1, low, "highpass", fs=RATE), chance.standard_normal(size))
            burst *= silenced(SILENCE ** (np.arange(size) / size)) * np.minimum(1, np.arange(1, size + 1) / 6)
            if chance.random() >= miss:
                burst *= amplitude(-chance.uniform(0, spread)) / (np.sqrt(np.mean(burst ** 2)) + 1e-9)
                lay(out, int(at), np.repeat(burst[:, None], take.channels, axis=1), take.wrap)
            at += RATE / speed[int(at)] * (1 + jitter * chance.uniform(-1, 1))
        return out
    return make


def impulse(hz):
    """One smooth cycle and nothing after it: the dry front of a crack or a click."""
    def make(n, take):
        now = np.arange(n) / RATE * hz * take.pitch
        wave = np.where(now < 1, np.sin(2 * np.pi * now) * np.sin(np.pi * np.minimum(now, 1)) ** 2, 0)
        return np.repeat(wave[:, None], take.channels, axis=1)
    return make


# ---- Shaping

def lay(out, at, part, wrap):
    while len(part) and (wrap or at < len(out)):
        at %= len(out)
        fits = min(len(part), len(out) - at)
        out[at:at + fits] += part[:fits]
        part, at = part[fits:], len(out)


def filtered(x, kind, cutoff, q, wrap):
    """`above`, `below` (12 dB an octave) or `around` (a band of width 1/q). A cutoff that moves is a row of still filters
    faded into each other: one filter whose numbers change ticks as they do."""
    def still(hz):
        hz = min(hz, RATE * 0.45)
        if kind == "around":
            sos = signal.tf2sos(*signal.iirpeak(hz, q, fs=RATE))
        else:
            sos = signal.butter(2, hz, {"above": "highpass", "below": "lowpass"}[kind], fs=RATE, output="sos")
        if not wrap:
            return signal.sosfilt(sos, x, axis=0)
        response = signal.sosfreqz(sos, np.fft.rfftfreq(len(x), 1 / RATE), fs=RATE)[1]
        return np.fft.irfft(np.fft.rfft(x, axis=0) * response[:, None], len(x), axis=0)

    low, high = np.min(cutoff), np.max(cutoff)
    if high / low < 1.02:
        return still(float(np.sqrt(low * high)))
    corners = np.geomspace(low, high, int(np.ceil(np.log2(high / low) * 4 * max(1, q))) + 1)
    place = np.log(cutoff / low) / np.log(high / low) * (len(corners) - 1)
    return sum(still(hz) * np.maximum(0, 1 - np.abs(place - i))[:, None] for i, hz in enumerate(corners))


def driven(x, db, wrap):
    """Soft saturation: `db` pushes the peak into it. It adds the partials that carry a low sound on small speakers."""
    if not db:
        return x
    push, edge = amplitude(db), 64
    wide = np.take(x, np.arange(-edge, len(x) + edge), axis=0, mode="wrap") if wrap else np.pad(x, ((edge, edge), (0, 0)))
    fine = signal.resample_poly(wide / (np.abs(x).max() + 1e-12), 4, 1, axis=0)
    return signal.resample_poly(np.tanh(push * fine) / np.tanh(push), 1, 4, axis=0)[edge:edge + len(x)]


def loudest(x):
    """RMS of the loudest 10 ms, silence round a shorter sound."""
    size = round(0.01 * RATE)
    total = np.concatenate([[0], np.cumsum(np.mean(x * x, axis=1))])
    total = np.pad(total, (size, size), mode="edge")
    return np.sqrt(np.max(total[size:] - total[:-size]) / size)


def shaped(part, take, whole):
    """One layer, ready to be laid in: `whole` is the length of the loop it may last, or None."""
    attack, hold, level = part["attack"], part["hold"] * take.time, part["level"]
    bed = not take.fall and whole is not None
    if take.fall:
        n = round((attack + hold + take.fall) * RATE)
    elif bed:
        n = whole
    elif isinstance(level, list):
        n = round(level[-1][0] * take.time * RATE)
    else:
        raise ValueError(f"{'/'.join(map(str, take.names))}: a layer needs a fall, or a level that ends")
    take.wrap = bed
    x = part["source"](n, take)
    for kind in ("above", "below", "around"):
        if part[kind] is not None:
            x = filtered(x, kind, curve(part[kind], n, take, kind, ratio=True) * take.colour, part["q"], bed)
    now = np.arange(n) / RATE
    if take.fall:
        x = x * silenced(SILENCE ** (np.maximum(0, now - attack - hold) / take.fall))[:, None]
    if level is not None:
        moved = curve(level, n, take, "level")
        x = x * (silenced(amplitude(moved)) if isinstance(level, list) else amplitude(moved) * np.ones(n))[:, None]
    if attack and not bed:
        x = x * (np.sin(np.pi / 2 * np.minimum(1, now / attack)) ** 2)[:, None]
    x = driven(x, part["drive"], bed)
    if part["reverse"]:
        x = x[::-1]
    size = np.sqrt(np.mean(x * x)) if bed else loudest(x)
    return x * amplitude(part["gain"] + take.gain) / (size + 1e-12)


# ---- The spaces: one for the set, one for thunder alone

def impulse_response(name):
    """open: three dark returns of wet rock at uneven times and a breath of air, no room. thunder: the long dark roll.
    The lows of the first stay dry, and so in the centre; what is spread is only the highs."""
    chance = rng("space", name)
    if name == "open":
        n = round(0.22 * RATE)
        now = np.arange(n) / RATE
        out = coloured(chance, n, "pink", 0.8, 2) * (SILENCE ** (now / 0.2) * np.minimum(1, now / 0.012))[:, None]
        out *= 0.7 / np.sqrt(np.mean(np.sum(out ** 2, axis=0)))
        for seconds, gain in ((0.017, 0.55), (0.031, 0.38), (0.053, 0.24)):
            for side, late in ((0, 1.0), (1, 1.06)):
                out[round(seconds * late * RATE), side] += gain
        out = filtered(filtered(out, "below", 1900, 0.7, False), "above", 260, 0.7, False)
    else:
        n = round(7 * RATE)
        now = np.arange(n) / RATE
        slow = filtered(coloured(chance, n, "white", 0.3, 2), "below", 140, 0.7, False) * (SILENCE ** (now / 7))[:, None]
        quick = filtered(coloured(chance, n, "white", 0.8, 2), "below", 700, 0.7, False) * (SILENCE ** (now / 2.6))[:, None]
        out = (slow / slow.std() + 0.5 * quick / quick.std()) * np.minimum(1, now / 0.05)[:, None]
    out[-441:] *= np.linspace(1, 0, 441)[:, None]
    return out / np.sqrt(np.mean(np.sum(out ** 2, axis=0)))


def in_space(x, name, db, wrap):
    response = impulse_response(name)[:, :x.shape[1]]
    if not wrap:
        return signal.fftconvolve(x, response, axes=0)[:len(x)] * amplitude(db)
    folded = np.zeros_like(x)
    lay(folded, 0, response, True)
    return np.fft.irfft(np.fft.rfft(x, axis=0) * np.fft.rfft(folded, axis=0), len(x), axis=0) * amplitude(db)


# ---- From a recipe to its samples

def mixed(spec, layers, variant, n, wrap):
    dry, sent = np.zeros((n, 2 if spec["stereo"] else 1)), np.zeros((n, 2 if spec["stereo"] else 1))
    for part in layers:
        take = take_of(spec, part, variant, wrap)
        made = shaped(part, take, n if wrap else None)
        for bus in (dry,) if part["dry"] else (dry, sent):
            lay(bus, round(part["at"] * take.time * RATE), made, wrap)
    whole = dry if spec["air"] is None else dry + in_space(sent, spec["space"], spec["air"], wrap)
    return driven(filtered(whole, "above", 25, 0.7, wrap), spec["drive"], wrap)


def closed(x, fade):
    """Cut where the last 60 dB end, faded to zero."""
    alive = np.flatnonzero(np.abs(x).max(axis=1) > SILENCE * np.abs(x).max())
    x = x[:alive[-1] + 1].copy()
    size = min(len(x) // 2, round(fade * RATE))
    x[-size:] *= (np.cos(np.pi / 2 * np.arange(1, size + 1) / size) ** 2)[:, None]
    return x


def cut_short(x, fade):
    """How far under its loudest 10 ms, in dB, a sound that still runs in its last 10 lies where its closing fade begins; None
    for one that has died before. The fade hides the cut from whoever measures the file."""
    size, end = round(0.01 * RATE), len(x) - round(fade * RATE)
    if np.abs(x[-size:]).max() <= SILENCE * np.abs(x).max():
        return None
    return float(20 * np.log10(np.sqrt(np.mean(x[end - size:end] ** 2)) / loudest(x) + 1e-9))


def rendered(spec, variant):
    """{part: samples} before levelling: "" for the sound itself, "start" and "end" for the edges of a loop; and what
    cut_short says of a one-shot."""
    layers = spec["steps"][variant % len(spec["steps"])]
    if spec["loop"] is None:
        n = round(spec["seconds"] * RATE)
        whole, fade = mixed(spec, layers, variant, n, False), min(0.05, spec["seconds"] * 0.12)
        silence = np.zeros((round(spec["lead"] * RATE), whole.shape[1]))
        return {"": np.concatenate([silence, closed(whole, fade)])}, cut_short(whole, fade)
    loop = mixed(spec, layers, variant, round(spec["loop"] * RATE), True)
    parts = {"": loop}
    for edge in ("start", "end"):
        if not spec[edge]:
            continue
        seconds, extras = spec[edge]
        n = round(seconds * RATE)
        way = np.arange(n) / n
        if edge == "start":
            bed = loop[-n:] * (np.sin(np.pi / 2 * way) ** 2)[:, None]
        else:
            bed = filtered(loop[:n], "below", 14000 * (300 / 14000) ** way, 0.7, False)
            bed = bed * silenced(SILENCE ** way)[:, None]
        extra = mixed(spec, extras, variant, n, False) if extras else np.zeros_like(bed)
        extra[-441:] *= np.linspace(1, 0, 441)[:, None]
        parts[edge] = eased(bed + extra, edge)
    return parts, None


def eased(x, edge):
    """The game lays the start over the loop's own first seconds and the end over its fading: so the one goes and the other comes by
    itself, or each is a click there."""
    size = round((0.06 if edge == "start" else 0.008) * RATE)
    ramp = np.sin(np.pi / 2 * np.arange(size) / size)[:, None] ** 2
    if edge == "start":
        x[-size:] *= ramp[::-1]
    else:
        x[:size] *= ramp
    return x


def level_of(x, measure, looped):
    if measure == "peak":
        return float(20 * np.log10(sounds.true_peak(x, looped)))
    l200, integrated = sounds.loudness(x, RATE, looped)
    return l200 if measure == "L200" else integrated


def aim(spec, variant=0):
    """What a sound is measured by, and what it should come to."""
    measure, target = LEVELS[spec["level"]] if isinstance(spec["level"], str) else spec["level"]
    return measure, target + (spec["trim"][variant] if isinstance(spec["trim"], list) else spec["trim"])


def family(spec):
    """Every variant at its level; and the flags that no file shows: how far the true-peak ceiling held the whole family under
    its target, and which variants `seconds` cut short."""
    takes, ends = zip(*(rendered(spec, variant) for variant in range(spec["variants"])))
    looped, over, most = spec["loop"] is not None, 0.0, sounds.limit("cut tail", "any")
    said = [f"CUT SHORT variant {variant} lies {end:.0f} dB from its loudest where `seconds` fades it out (max {most:g})"
            for variant, end in enumerate(ends, 1) if end is not None and end > most]
    for variant, take in enumerate(takes):
        measure, target = aim(spec, variant)
        gain = amplitude(target - level_of(take[""], measure, looped))
        for part in take:
            take[part] = take[part] * gain
            over = max(over, 20 * np.log10(sounds.true_peak(take[part], looped and not part)) - CEILING)
    if over > 0.05:
        said.append(f"HELD {over:.1f} dB under its target by the true-peak ceiling")
    return [{part: x * amplitude(-over) for part, x in take.items()} for take in takes], said
