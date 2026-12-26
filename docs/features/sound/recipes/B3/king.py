"""The Grandmaster, a king off a chessboard: ivory and turned stone, heavy at the foot, set down on a great board, and squares that click
shut. The owner refused a sound of wood on wood, so nothing here is a mallet's few partials: a set-down is a dense dry clack of ivory, the
stone's own body under it, and a foot that turns once on the board as the hand lets go."""
from kernel import STONE, grains, layer, noise, note, sound, strike, tone
from model import part, shot

IVORY = (1, 1.34, 1.79, 2.23, 2.71, 3.4)
SLAB = ("TrackType: SFX. A thick slab of polished stone breaks loose and falls flat onto a stone floor, one heavy dull slap of stone on stone. "
        "Close dry recording, short, fast decay.")


def piece(name, at, gain=0.0, size=1.0):
    """A turned piece set down on its square. `size` 1 is the king's own; a smaller one is shorter, higher and has less foot."""
    return [layer(f"{name} ivory", strike(690 / size ** 0.5, IVORY, hard=0.62, damp=0.8), at=at, above=300, below=3000, attack=0.0015, fall=0.1 + 0.06 * size,
                  gain=gain - 2),
            layer(f"{name} stone", strike(note("D3") / size ** 0.4, STONE, hard=0.5), at=at + 0.002, below=1500, attack=0.002, hold=0.012, fall=0.18 + 0.24 * size,
                  gain=gain - 1, drive=2),
            layer(f"{name} foot", tone([(0, 125 / size ** 0.3), (0.07, 73 / size ** 0.3)]), at=at + 0.002, attack=0.004, hold=0.03 * size, fall=0.16 + 0.44 * size,
                  gain=gain - 8 + 6 * size, drive=6)]


def turns(name, at, gain, seconds=0.3):
    """Stone on stone under a slow hand: the foot of a piece as it slides or turns on its square."""
    return layer(f"{name} slides", noise("pink"), at=at, around=[(0, 420), (seconds * 0.6, 620), (seconds, 380)], q=0.9, below=1800,
                 level=[(0, -24), (seconds * 0.35, 0), (seconds * 0.7, -5), (seconds, -60)], attack=0.01, gain=gain, drive=3)


def square(name, at, gain=0.0, hz=None):
    """One square of the board that clicks shut: flat, dry, stone in a stone frame."""
    hz = hz or note("A3")
    return [layer(f"{name} edge", noise("pink"), at=at, above=600, below=2600, attack=0.0015, fall=0.035, gain=gain - 4),
            layer(f"{name} tile", strike(hz, STONE, hard=0.55, damp=0.9), at=at, below=2200, attack=0.0015, hold=0.006, fall=0.13, gain=gain),
            layer(f"{name} seat", tone([(0, hz * 0.75), (0.04, hz * 0.5)]), at=at + 0.002, attack=0.003, hold=0.01, fall=0.15, gain=gain - 4, drive=4)]


def board(at, gain, seconds=2.0):
    """The great board answers: D and A, low in the stone, with no stroke of its own."""
    return [layer("board root", tone(note("D2"), "triangle"), at=at, attack=0.05, hold=0.15, fall=seconds, below=500, gain=gain, drive=4),
            layer("board fifth", tone(note("A3"), "triangle"), at=at, attack=0.09, hold=0.1, fall=seconds * 0.8, below=700, gain=gain - 7)]


def squares(times, gains, hzs):
    return [part for i, (at, gain, hz) in enumerate(zip(times, gains, hzs)) for part in square(f"square {i + 1}", at, gain, hz)]


A3, D4, A2, D3 = note("A3"), note("D4"), note("A2"), note("D3")

ARRIVE = sound(
    "boss.king.arrive",
    layer("comes", noise("brown"), above=50, below=[(0, 160), (0.95, 420)], level=[(0, -22), (0.5, -10), (0.93, 0), (0.99, -60)], attack=0.03, gain=-9, drive=4),
    turns("robe", 0, -17, 0.95),
    *piece("king", 1.0),
    turns("foot", 1.2, -19, 0.45),
    *board(1.03, -8, 2.0),
    *squares((1.62, 1.9, 2.18), (-10, -12, -15), (A3, D4, A3)),
    heard="r", level="big", seconds=3.4, air=-17, drive=3,
    listen_for="Is a great piece set down on its square, with weight and care, and does the board answer? Is it ivory and stone, or still wood knocked on "
               "wood, as tw.obelisk.rune once was?")

ORDER = sound(
    "boss.king.order",
    *piece("first", 0, -3, 0.45), *piece("second", 0.21, -2, 0.45), *piece("third", 0.42, -2, 0.45), *piece("fourth", 0.63, 0, 0.6),
    turns("dressed", 0.7, -14, 0.3),
    heard="r", level="signal", seconds=1.15, air=-19, drive=3,
    listen_for="Four pieces take their squares in one drill: is it order, and not a horde that is called? Are they his pieces, smaller than he is?")

TAKEN = sound(
    "boss.king.taken",
    *piece("knocked", 0, 0, 0.22),
    layer("tips", strike(840, IVORY, hard=0.55), at=0.115, above=350, below=2800, attack=0.002, fall=0.09, gain=-7),
    layer("rolls", grains([(0, 40), (0.12, 26), (0.25, 0)], hz=(420, 1300), fall=(0.012, 0.03), spread=8), at=0.15, below=2200, fall=0.5, gain=-12),
    layer("lies", strike(700, IVORY, hard=0.5), at=0.3, above=300, below=2400, attack=0.002, fall=0.08, gain=-13),
    heard="n", level="few", seconds=0.5, variants=3, air=-21, drive=2, vary=dict(pitch=110, gain=2, time=9, colour=12),
    listen_for="Small and dry: is it a piece taken off the board, and good news? Is the third take as welcome as the first, and the fifth time as the first time?")

SHIELD = shot(
    "boss.king.shield", SLAB, 0.6, heard="r", level="big", rendered=3, unlined=True, reach=0.015, fade=0.6, below=3200, drive=6, seeds=(3,),
    parts=[part("second", SLAB, 0.55, at=0.29, over=-1, rendered=3, seeds=(2,), of="boss.king.shield", reach=0.015, fade=0.6, below=3200),
           part("third", SLAB, 0.55, at=0.57, over=0, rendered=3, seeds=(1,), of="boss.king.shield", reach=0.015, fade=0.6, below=3200),
           part("last", SLAB, 1.0, at=0.84, over=3, rendered=3, seeds=(3,), of="boss.king.shield", reach=0.015, fade=0.7, below=2600)],
    added=sound("boss.king.shield.stone",
                *piece("one", 0, -3, 0.6), *square("two", 0.3, -3, A3), *square("three", 0.58, -2, A3), *piece("four", 0.85, 0, 1.0),
                *board(0.9, -10, 0.9),
                heard="r", level="big", seconds=1.95, air=-18, drive=2),
    adds="the ivory and the foot of the first and last slab, the squares of the two between", over=0,
    listen_for="Four slabs of his great shield come down one after another: do you hear a loss, and that he stands bare after the fourth, or is it a drill again, as in order?")

LEAVES = sound(
    "boss.king.leaves",
    *piece("decided", 0, 0, 0.65),
    turns("away", 0.1, -9, 0.42),
    *square("empty", 0.5, -5, A3),
    *piece("runs", 0.64, -10, 0.3), *piece("runs too", 0.77, -12, 0.27), *piece("runs last", 0.88, -15, 0.25),
    heard="n", level="signal", seconds=1.15, air=-18, drive=3,
    listen_for="Has he made a move: a piece leaves its square, the square shuts, and others run for him? Is it a decision and not a flight?")

RETURNS = sound(
    "boss.king.returns",
    *piece("back", 0, 0, 0.8),
    *squares((0.24, 0.38, 0.5, 0.6, 0.68), (-7, -6, -5, -4, -3), (D3, D3, A3, A3, D4)),
    *square("wall", 0.78, 0, D3),
    layer("shut", tone([(0, 110), (0.06, note("D2"))]), at=0.782, attack=0.004, hold=0.05, fall=0.5, gain=-2, drive=6),
    heard="n", level="signal", seconds=1.35, air=-18, drive=3,
    listen_for="He is back: do squares click shut into a wall in front of him? Against leaves: which of the two is him going, which him coming?")

LAST = sound(
    "boss.king.last",
    *piece("lifted", 0, -14, 0.4),
    layer("gathers", noise("brown"), above=60, below=[(0, 200), (1.17, 900)], level=[(0, -26), (0.6, -10), (1.13, 0), (1.18, -60)], attack=0.03, gain=-9, drive=4),
    layer("root", tone([(0, note("D2")), (0.6, note("D2")), (1.17, note("A2"))], "saw"), below=[(0, 200), (1.17, 800)],
          level=[(0, -22), (1.13, 0), (1.18, -60)], attack=0.03, gain=-13, drive=3),
    *[part for i, (at, gain) in enumerate(((0.32, -20), (0.56, -17), (0.75, -15), (0.9, -13), (1.02, -12), (1.11, -11)))
      for part in square(f"in {i + 1}", at, gain, (A3, D4)[i % 2])],
    *piece("set down", 1.2, 0, 1.2),
    *board(1.22, -8, 1.0),
    *[part for i, (at, gain) in enumerate(((1.34, -6), (1.44, -7), (1.55, -9), (1.67, -11), (1.8, -14), (1.95, -18)))
      for part in square(f"out {i + 1}", at, gain, (D4, A3, D3)[i % 3])],
    heard="r", level="big", seconds=2.4, air=-17, drive=3,
    listen_for="The board stands still: does he gather it and then set himself down once more, with the squares running outward over all of it?")

FALL = sound(
    "boss.king.fall",
    *square("struck", 0, -9, A3),
    layer("tilts", noise("pink"), at=0.05, around=[(0, 300), (0.78, 520)], q=1.0, below=1500, level=[(0, -14), (0.25, -4), (0.4, -12), (0.62, 0), (0.79, -60)],
          attack=0.02, gain=-17, drive=3),
    *piece("king", 0.85, 0, 1.35),
    layer("cloak", noise("pink"), at=0.86, above=350, below=[(0, 2600), (0.2, 800)], attack=0.003, fall=0.4, gain=-9),
    *piece("bounces", 1.12, -11, 0.6),
    # It rolls on its round foot: a slow rocking, each time shorter and softer, that ends as it lies still.
    layer("rolls", grains([(0, 130), (1.3, 60), (1.75, 0)], hz=(190, 800), fall=(0.02, 0.07), spread=10, rise=0.004), at=1.2, below=1300,
          level=[(0, -16), (0.22, 0), (0.45, -14), (0.68, -4), (0.9, -17), (1.08, -8), (1.25, -20), (1.4, -13), (1.55, -26), (1.75, -60)], gain=-13, drive=3),
    layer("under", noise("brown"), at=1.2, above=50, below=230,
          level=[(0, -16), (0.22, 0), (0.45, -14), (0.68, -4), (0.9, -17), (1.08, -8), (1.25, -20), (1.4, -13), (1.55, -26), (1.75, -60)], gain=-8, drive=5),
    *square("lies", 2.78, -17, D3),
    layer("root", tone(note("D2"), "triangle"), at=0.9, attack=0.06, hold=0.2, fall=2.0, below=400, gain=-11, drive=4),
    heard="r", level="big", seconds=3.5, air=-17, drive=3,
    listen_for="Checkmate: does a heavy piece tip, strike the board, roll and lie still? On the laptop, is the rolling heard? Is it an end, and not an explosion?")

SOUNDS = [ARRIVE, ORDER, TAKEN, LEAVES, RETURNS, LAST, FALL]
CUES = [SHIELD]
