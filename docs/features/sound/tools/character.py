"""Measures of a sound's character for sounds.py: a pulse, a repeat, a lone band, a ring, one sound at two speeds, pressed
tops, highs that stand apart. Numbers only: sounds.py holds the limits and says what a flag means. A sound comes as samples
by channels."""
import numpy as np
from scipy import signal
from scipy.ndimage import median_filter, uniform_filter1d

NOTHING = 1e-20


def fft_size(least):
    return 2 ** int(np.ceil(np.log2(least)))


# ---- Beds

PULSE_WINDOW, PULSE_ROUNDS, PULSE_FASTEST = 0.02, 8, 16.0
# They overlap, or a beat that lies across two of them would be thinned in both.
PULSE_BANDS = ((60, 16000), (60, 300), (130, 550), (300, 1000), (550, 1600), (1000, 2500), (1600, 3500), (2500, 5000), (3500, 8000), (5000, 12000))
TICK_CERTAIN = 6.0  # times the error of a middle
TICK_FASTEST = 4.0  # Hz: of a faster one the cycle shows enough


def pulse(x, rate, apart):
    """The strongest regular cycle in the level: its Hz and the dB from its top to its bottom, (0, 0) if none stands `apart`
    times over the cycles near it and no tick marks its rounds. Slower than eight rounds in the sound a cycle cannot be told
    from chance."""
    size = round(PULSE_WINDOW * rate)
    count = len(x) // size
    if count < 4 * PULSE_ROUNDS:
        return 0.0, 0.0
    spectra, frequencies = np.fft.rfft(x, axis=0), np.fft.rfftfreq(len(x), 1 / rate)
    cycles = np.arange(count // 2 + 1) * rate / (count * size)
    asked = (np.arange(len(cycles)) >= PULSE_ROUNDS) & (cycles <= PULSE_FASTEST)
    strongest = 0.0, 0.0
    # Band by band as well as whole: a machine under the rain moves only the band it sounds in.
    for low, high in PULSE_BANDS:
        inside = (frequencies >= low) & (frequencies < high)
        band = np.fft.irfft(np.where(inside[:, None], spectra, 0), len(x), axis=0)[:count * size]
        power = np.sum(band ** 2, axis=1).reshape(count, size).mean(axis=1)
        if power.max() < NOTHING:
            continue
        level = 10 * np.log10(np.maximum(power, power.max() * 1e-5))
        swing = 4 * np.abs(np.fft.rfft(level - level.mean())) / count
        alone = swing > apart * np.maximum(median_filter(swing, 41, mode="nearest"), 0.01)
        swing = np.where(asked & alone, swing, 0)
        at = int(swing.argmax())
        ticks = [(float(cycles[k]), ticking(level, k)) for k in np.flatnonzero(asked & (cycles <= TICK_FASTEST))]
        strongest = max([strongest, (float(cycles[at]), float(swing[at]))] + ticks, key=lambda found: found[1])
    return strongest


def ticking(level, rounds):
    """The dB by which one moment of every round stands out of the round, at least: a short tick swings a whole cycle little."""
    count = len(level)
    laid = level[(np.arange(rounds)[:, None] * count / rounds + np.arange(max(2, count // rounds))).astype(int) % count]
    laid = laid - np.median(laid, axis=1, keepdims=True)
    # The middle over the rounds, not their mean: two loud drops are no tick.
    shape = np.median(laid, axis=0)
    error = 1.25 * 1.48 * np.median(np.abs(laid - shape)) / np.sqrt(rounds)
    return float(np.abs(shape).max() - TICK_CERTAIN * error)


REPEAT_NEAREST, REPEAT_BLOCK, REPEAT_BLOCKS, REPEAT_TRIES = 0.25, 0.05, 20, 12


def repeat(x, rate):
    """The second of a loop that comes again most alike: how alike (1 the same wave), when it begins, how much later it comes
    again. Whitened first, or the lows alone would make any two stretches alike."""
    wave = x.sum(axis=1)
    n, block = len(wave), round(REPEAT_BLOCK * rate)
    if n < 3 * rate or not wave.any():
        return 0.0, 0.0, 0.0
    frequencies, power = signal.welch(wave, rate, nperseg=8192)
    colour = np.sqrt(np.maximum(power, power.max() * 1e-6))
    white = np.fft.irfft(np.fft.rfft(wave) / np.interp(np.fft.rfftfreq(n, 1 / rate), frequencies, colour), n)
    again = np.abs(np.fft.irfft(np.abs(np.fft.rfft(white)) ** 2, n))[:n // 2 + 1]
    again[:round(REPEAT_NEAREST * rate)] = 0
    in_blocks = lambda product: product[:n // block * block].reshape(-1, block).sum(axis=1)
    most = 0.0, 0.0, 0.0
    for _ in range(REPEAT_TRIES):
        lag = int(again.argmax())
        again[max(0, lag - 50):lag + 50] = 0
        other = np.roll(white, -lag)
        alike = np.abs(in_blocks(white * other)) / np.sqrt(in_blocks(white ** 2) * in_blocks(other ** 2) + NOTHING)
        # The middle of the blocks, not their sum: one loud drop that falls twice is no repeated stretch.
        held = np.median(np.lib.stride_tricks.sliding_window_view(np.concatenate([alike, alike[:REPEAT_BLOCKS]]), REPEAT_BLOCKS), axis=1)
        at = int(held.argmax())
        if held[at] > most[0]:
            most = float(held[at]), at * block / rate, lag / rate
    return most


BAND_LOWEST, BAND_HIGHEST, BANDS_AN_OCTAVE = 45, 16000, 48
BAND_SIDE, BAND_GAP, BAND_PARTS = 8, 3, 5


def standing_bands(x, rate, over):
    """Bands a forty-eighth of an octave wide that stand `over` dB above both their sides nearly all the time, those side by
    side as one: (Hz, dB over the sides, share of the energy) each."""
    if len(x) < BAND_PARTS * rate:
        return []
    lowest, highest = BAND_LOWEST / 1.5, min(BAND_HIGHEST * 1.5, rate / 2)
    edges = np.geomspace(lowest, highest, 1 + int(BANDS_AN_OCTAVE * np.log2(highest / lowest)))
    middles = np.sqrt(edges[1:] * edges[:-1])
    stands, powers, whole = [], [], 0.0
    for part in np.array_split(x, BAND_PARTS):
        frequencies, power = signal.welch(part, rate, nperseg=rate, axis=0)
        total = np.cumsum(power.sum(axis=1))
        powers.append(np.diff(np.interp(edges, frequencies + 0.5, total)))
        whole += total[-1]
        level = 10 * np.log10(powers[-1] / np.diff(edges) + NOTHING)
        sides = np.median(np.lib.stride_tricks.sliding_window_view(np.pad(level, BAND_SIDE + BAND_GAP, mode="edge"), BAND_SIDE), axis=1)
        under, above = sides[:len(level)], sides[BAND_SIDE + 2 * BAND_GAP + 1:][:len(level)]
        # Over the line between its sides, as a spectrum slopes; the second term keeps the brink of a filter from counting.
        stands.append(np.minimum(level - (under + above) / 2, 2 * (level - np.maximum(under, above))))
    stands, powers = np.sort(stands, axis=0)[1], np.sum(powers, axis=0)
    high = np.flatnonzero((stands > over) & (middles >= BAND_LOWEST) & (middles <= BAND_HIGHEST))
    groups = np.split(high, np.flatnonzero(np.diff(high) > BAND_GAP) + 1) if len(high) else []
    return [(float(middles[g[stands[g].argmax()]]), float(stands[g].max()), float(powers[g[0]:g[-1] + 1].sum() / whole)) for g in groups]


# ---- One-shots

RING_LOWEST, RING_FAINTEST = 250, 1e-5


def bare_ring(x, rate, bare=0.9):
    """The longest time one unmoving tone is all that sounds in the octave under it and the octave over it: seconds, when
    it begins, Hz, its share of the energy of the whole sound. Not under 250 Hz, where a bare tone is weight and no bell."""
    size, hop = fft_size(0.045 * rate), max(1, round(0.006 * rate))
    wave = x[:, np.abs(x).max(axis=0).argmax()]
    frames = np.lib.stride_tricks.sliding_window_view(np.pad(wave, (size // 2, size)), size)[::hop] * np.hanning(size)
    power, frequencies = np.abs(np.fft.rfft(frames, axis=1)) ** 2, np.fft.rfftfreq(size, 1 / rate)
    strongest = np.where(frequencies >= RING_LOWEST, power, 0).argmax(axis=1)
    loudest, longest, first = power.sum(axis=1).max(), (0, 0, 0), None
    for i, place in enumerate(strongest):
        tone = power[i, max(0, place - 2):place + 3].sum()
        if tone < max(RING_FAINTEST * loudest, bare * power[i, place // 2:2 * place + 1].sum()):
            first = None
            continue
        if first is None or abs(place - strongest[first]) > 1:
            first = i
        longest = max(longest, (i + 1 - first, first, int(place)))
    windows, first, place = longest
    hz = float(frequencies[place])
    whole, fine = np.abs(np.fft.rfft(wave)) ** 2, np.fft.rfftfreq(len(wave), 1 / rate)
    share = whole[np.abs(fine - hz) <= 2 * rate / size].sum() / max(NOTHING, whole.sum())
    return windows * hop / rate, first * hop / rate, hz, float(share)


# ---- Any sound

def breadth(x, rate, without=()):
    """How many twelfths of an octave the energy fills, the tones in `without` left out: a few notes under 20, noise over 30."""
    wave = x[:, np.abs(x).max(axis=0).argmax()]
    power, frequencies = np.abs(np.fft.rfft(wave)) ** 2, np.fft.rfftfreq(len(wave), 1 / rate)
    kept = (frequencies > 50) & (frequencies < BAND_HIGHEST)
    for hz in without:
        kept &= np.abs(frequencies - hz) > max(50, 0.03 * hz)
    filled = np.bincount((12 * np.log2(frequencies[kept] / 50)).astype(int), weights=power[kept])
    filled = filled[filled > 0] / max(NOTHING, filled.sum())
    return float(np.exp(-np.sum(filled * np.log(filled))))


def pressed(x):
    """The share of samples within 1 dB of the peak, and how wide those crests are near the top against half way down: a
    sine 0.43, a sine pushed 3 dB into a soft ceiling 0.56, 6 dB 0.65. The highest 0.5% do not make the peak: heavy drive
    leaves a few overshoots over the ceiling."""
    wave = x[:, np.abs(x).max(axis=0).argmax()]
    near = 0.89 * np.percentile(np.abs(wave), 99.5)
    shapes = []
    for side in (wave, -wave):
        crests, _ = signal.find_peaks(side, height=near)
        for crest in crests[::max(1, len(crests) // 400)]:
            width = []
            for part in (0.9, 0.5):
                before = np.flatnonzero(side[max(0, crest - 4000):crest][::-1] < part * side[crest])
                after = np.flatnonzero(side[crest:crest + 4000] < part * side[crest])
                width.append((before[0] + 1 if len(before) else 4000) + (after[0] if len(after) else 4000))
            shapes.append(width[0] / width[1])
    return float(np.mean(np.abs(wave) > near)), float(np.median(shapes)) if shapes else 0.0


def highs(x, rate):
    """dB of the octave from 4 kHz over the octave under it, and over the whole sound."""
    power, frequencies = np.sum(np.abs(np.fft.rfft(x, axis=0)) ** 2, axis=1), np.fft.rfftfreq(len(x), 1 / rate)
    level = lambda low, high: 10 * np.log10(power[(frequencies >= low) & (frequencies < high)].sum() + NOTHING)
    upper = level(4000, 8000)
    return float(upper - level(2000, 4000)), float(upper - level(20, rate))


# ---- Two sounds

SPEED_REACH = 4  # semitones


def speed_likeness(a, b, rate):
    """How alike two sounds are with one played faster or slower, and by how many cents `a` is the higher; (0, 0) for
    two sounds whose spectra already differ at every speed."""
    a, b = a.mean(axis=1), b.mean(axis=1)
    longest = max(len(a), len(b)) / rate
    size = fft_size(4 * longest * rate)
    # Another speed moves a whole spectrum sideways on a scale of octaves: the best shift says which speed to try.
    step = 1 / (12000 * longest)
    scale = np.exp(np.arange(np.log(80), np.log(min(8000, rate / 2.5)), step))
    frequencies = np.fft.rfftfreq(size, 1 / rate)
    spectra = [np.interp(scale, frequencies, np.abs(np.fft.rfft(wave, size))) * np.sqrt(scale) for wave in (a, b)]
    spectra = [s - uniform_filter1d(s, max(3, round(0.3 / step))) for s in spectra]
    points = fft_size(2 * len(scale))
    match = np.fft.irfft(np.fft.rfft(spectra[1], points) * np.conj(np.fft.rfft(spectra[0], points)), points)
    reach = min(len(scale) - 1, int(SPEED_REACH / 12 * np.log(2) / step))
    shifts = np.arange(-reach, reach + 1)
    if match[shifts].max() < 0.5 * np.linalg.norm(spectra[0]) * np.linalg.norm(spectra[1]):
        return 0.0, 0.0
    best = 0.0, 0.0
    for shift in shifts[match[shifts].argmax()] + np.linspace(-4, 4, 33):
        faster = float(np.exp(shift * step))
        other = np.interp(np.arange(0, len(a) - 1, faster), np.arange(len(a)), a)
        points = fft_size(len(other) + len(b))
        product = np.fft.irfft(np.fft.rfft(other, points) * np.conj(np.fft.rfft(b, points)), points)
        alike = float(np.abs(product).max() / max(NOTHING, np.linalg.norm(other) * np.linalg.norm(b)))
        if alike > best[0]:
            best = alike, -1200 * float(np.log2(faster))
    return best
