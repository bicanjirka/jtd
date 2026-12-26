"""Talos: big bronze plates, struck dull and short, stone passages round them, ichor that is poured out."""
from kernel import grains, layer, noise, note, sound, strike, tone
from model import part, shot

BRONZE = (1, 1.47, 2.09, 2.56, 3.39, 4.08)  # a thick plate: in no simple ratio, so that it does not toll
STRAIN = ("TrackType: SFX. A very heavy bronze door drags slowly over a stone floor, a long low metallic groan and scrape. Close dry "
          "recording, deep, dark, slow.")
STEP = ("TrackType: SFX. A huge hollow bronze statue sets one heavy foot down on a stone floor, one single dull metallic thud in a stone "
        "corridor. Close recording, low, powerful, fast decay.")
PLATES = ("TrackType: SFX. Several large thick bronze plates break loose and fall onto stone flagstones, heavy dull metal clanks one after "
          "another. Close dry recording, low, short.")
WALL = ("TrackType: SFX. A thick wall of huge stone blocks collapses inside a stone hall, heavy blocks fall on flagstones, knock against each "
        "other and roll to rest. Close dry recording, deep, powerful.")


SIGNAL = {"LOUD": "its row gives it the level of a signal", "LONG": "its row gives it this length"}


def plate(name, hz, at=0.0, gain=0.0, fall=0.3, hard=0.45):
    """One plate that is struck and held: a dull clang with an edge, gone at once."""
    return [layer(name, strike(hz, BRONZE, hard=hard, damp=0.9), at=at, attack=0.002, hold=0.02, fall=fall, below=2200, gain=gain, drive=2),
            layer(f"{name} edge", noise("pink"), at=at, above=220, below=[(0, 2600), (0.06, 650)], attack=0.002, hold=0.012, fall=0.13,
                  gain=gain - 4)]


def slide(name, seconds, low, high, at=0.0, gain=0.0, level=None):
    """A plate drawn along another: a coarse dark rub that climbs as it nears its seat."""
    level = level or [(0, -26), (seconds * 0.25, -8), (seconds * 0.9, 0), (seconds, -60)]
    return [layer(name, noise("pink"), at=at, around=[(0, low), (seconds, high)], q=1.3, level=level, attack=0.01, gain=gain),
            layer(f"{name} teeth", grains([(0, 25), (seconds, 95)], hz=(low, high * 1.6), fall=(0.008, 0.03), spread=12), at=at, below=1800,
                  level=level, attack=0.01, gain=gain - 4)]


def passage(name, at, gain=0.0):
    """What the stone passages give back of a blow: three dull returns, each farther down."""
    return [layer(f"{name} {i}", noise("pink"), at=at + late, around=hz, q=0.8, attack=0.012, hold=0.03, fall=0.35, gain=gain - 4 * i)
            for i, (late, hz) in enumerate(((0.13, 420), (0.27, 330), (0.46, 260)))]


def weight(name, at=0.0, gain=0.0, fall=0.6):
    return layer(name, tone([(0, 125), (0.08, note("D2"))]), at=at, attack=0.004, hold=0.06, fall=fall, gain=gain, drive=7)


def hollow(name, hz, seconds, level, at=0.0, gain=0.0):
    """The air inside the bronze: it answers in the plate's own partials, with no blow."""
    return [layer(f"{name} {i}", noise("pink"), at=at, around=hz * ratio, q=16, level=level, attack=0.04, gain=gain - 2 * i) for i, ratio in enumerate(BRONZE[:5])]


ARRIVE = shot(
    "boss.talos.arrive", STRAIN, 1.95, heard="r", level="big", rendered=4, of="boss.talos.strain", unlined=True, reach=0.9, fade=0.25, attack=0.12,
    below=1800, drive=3, seeds=(2,),
    parts=[part("step", STEP, 1.9, at=1.89, over=11, rendered=3, seeds=(1,), reach=0.02, fade=0.6, of="boss.talos.step", below=4000)],
    added=sound(
        "boss.talos.arrive.code",
        layer("hollow", tone([(0, note("D2")), (1.9, note("A2"))], "saw"), below=[(0, 220), (1.85, 620)],
              level=[(0, -14), (1.0, -8), (1.8, -2), (1.9, -60)], attack=0.05, gain=-20),
        *hollow("inside", 185, 1.9, [(0, -20), (0.9, -8), (1.8, 0), (1.89, -60)], gain=-8),
        *plate("foot", 185, 1.9, gain=1, fall=0.6, hard=0.6), weight("ground", 1.9, gain=-6, fall=0.5),
        layer("rings hollow", strike(263, BRONZE, hard=0.6, damp=0.5), at=1.9, attack=0.003, hold=0.03, fall=1.5, below=2600, gain=-2),
        *hollow("rings inside", 185, 1.4, [(0, 0), (0.5, -10), (1.4, -60)], at=1.92, gain=-7),
        *plate("settles", 330, 2.36, gain=-12, fall=0.3), *plate("settles again", 278, 2.62, gain=-16, fall=0.3), *passage("back", 1.9, gain=-9),
        heard="r", level="big", seconds=3.7, air=-17, drive=2),
    adds="a swell in the bronze's own partials, one hollow plate at 1.9 s that rings for a second, two that settle, and the passages' returns", over=14,
    listen_for="Right after boss.colossus.arrive: do you know which one steps? Is this one hollow bronze, and still no bell?")

RAISES = sound(
    "boss.talos.raises",
    *slide("low plate", 1.2, 190, 420, gain=0, level=[(0, -20), (0.5, -8), (1.0, 0), (1.2, 0)]),
    *slide("high plate", 1.2, 330, 800, gain=-3, level=[(0, -40), (0.35, -26), (0.6, -6), (1.0, 0), (1.2, 0)]),
    layer("vein", tone([(0, note("D2")), (1.0, note("A2")), (1.2, note("A2"))], "saw"), below=[(0, 260), (1.0, 900), (1.2, 900)],
          level=[(0, -18), (1.0, 0), (1.2, 0)], gain=-4, drive=3),
    heard="f", level="few", loop=1.2, air=None,
    standing={"SEAM CHANGE": "a wind-up: it stops before it comes round", "SEAM CLICK": "a wind-up: it stops before it comes round",
              "PULSE": "a wind-up that rises once", "LONE BAND": "the vein's note, meant"},
    listen_for="With boss.talos.shell right after it: do big plates begin to slide, and do you know that they are about to shut?")

SHELL = sound(
    "boss.talos.shell",
    *plate("first", 220, 0.0, gain=-6, fall=0.14), *plate("second", 185, 0.07, gain=-5, fall=0.14), *plate("third", 247, 0.15, gain=-7, fall=0.14),
    *slide("home", 0.26, 380, 900, gain=-9),
    *plate("last", note("D3"), 0.27, gain=0, fall=0.36),
    layer("last seats", noise("pink"), at=0.27, around=420, q=0.7, below=1500, attack=0.002, hold=0.03, fall=0.24, gain=3), weight("seat", 0.27, gain=-2, fall=0.4), *passage("back", 0.27, gain=-14),
    heard="f", level="signal", seconds=0.95, variants=2, vary=dict(pitch=60, gain=2, time=4, colour=12), air=-19, drive=3, standing=SIGNAL,
    listen_for="On a laptop too: do you hear a last, heaviest plate, and does it say too late? Is it a door of bronze and not of the Colossus's iron?")

BARE = shot(
    "boss.talos.bare", STRAIN, 1.2, heard="r", level="big", rendered=4, of="boss.talos.strain", unlined=True, reach=0.8, fade=0.05, attack=0.1,
    below=2600, drive=4, seeds=(3,),
    parts=[part("plates", PLATES, 1.2, at=1.2, over=7, rendered=4, seeds=(3,), reach=0.02, fade=0.45, of="boss.talos.plates", below=4500)],
    added=sound(
        "boss.talos.bare.code",
        layer("strain", tone([(0, note("D2")), (0.4, note("D2")), (1.18, note("A2") * 1.03)], "saw"), below=[(0, 240), (1.17, 1100)],
              level=[(0, -16), (1.14, 0), (1.19, -60)], attack=0.03, gain=-8, drive=4),
        layer("ticks", grains([(0, 4), (0.8, 14), (1.15, 45), (1.19, 0)], hz=(350, 1100), fall=(0.01, 0.04), spread=10), below=2200,
              level=[(0, -10), (1.15, 0), (1.19, -60)], gain=-10),
        *plate("burst", 131, 1.2, gain=0, fall=0.5, hard=0.55), weight("low", 1.2, gain=0, fall=0.7),
        layer("light", tone(note("D4"), "triangle"), at=1.3, attack=0.3, hold=0.25, fall=1.1, below=1400, gain=-15),
        layer("light fifth", tone(note("A4"), "triangle"), at=1.38, attack=0.35, hold=0.2, fall=1.0, below=1400, gain=-19),
        heard="r", level="big", seconds=2.4, air=-17, drive=2),
    adds="a strain up to 1.2 s, one plate that bursts there with a low weight, and an open fifth on D for the light", over=7,
    standing={"RINGS": "the light, a soft D that is meant to stay once the plates have fallen"},
    listen_for="The unbreakable breaks at 1.2 s: is it good news? Is the plate at 1.8 s part of the falling, or a second "
               "blow? Is the light one thing too many?")

BREAKS = shot(
    "boss.talos.breaks", PLATES, 0.85, heard="f", level="signal", rendered=4, of="boss.talos.plates", unlined=True, reach=0.02, fade=0.5, below=4000,
    drive=4, seeds=(2, 3),
    added=sound(
        "boss.talos.breaks.code", *plate("burst", 139, 0.0, gain=0, fall=0.34, hard=0.55), weight("low", 0.0, gain=-3, fall=0.4),
        heard="f", level="signal", seconds=0.6, air=-19, drive=2),
    adds="the one plate that bursts in boss.talos.bare, shorter", over=1, standing=SIGNAL,
    listen_for="Beside boss.talos.bare: the same bronze that gives way again, smaller? Does it say now?")

FALL = sound(
    "boss.talos.fall",
    *slide("sinks", 0.44, 240, 420, gain=-7, level=[(0, -6), (0.1, -3), (0.42, 0), (0.44, -60)]),
    *plate("knee", 104, 0.45, gain=3, fall=0.45, hard=0.5), weight("stone", 0.43, gain=1, fall=0.45),
    *slide("nail", 0.1, 600, 850, at=0.56, gain=-9), *plate("nail out", 330, 0.665, gain=-12, fall=0.07),
    layer("pour", grains([(0, 60), (0.12, 130), (0.25, 40), (0.3, 0)], hz=(260, 800), fall=(0.02, 0.07), spread=12, tonal=0.55), at=0.62,
          below=1500, fall=1.2, gain=-3),
    layer("stream", noise("pink"), at=0.62, around=[(0, 700), (0.28, 330)], q=1.2, level=[(0, -12), (0.07, 0), (0.18, -5), (0.3, -60)],
          attack=0.02, gain=-8),
    layer("throw", noise("pink"), at=0.9, around=[(0, 260), (0.16, 620), (0.5, 420)], q=0.8, below=1900,
          level=[(0, -18), (0.14, 0), (0.3, -8), (0.5, -60)], attack=0.03, gain=-3),
    layer("flight", noise("pink"), at=1.05, around=[(0, 480), (0.75, 270)], q=1.6,
          level=[(0, -14), (0.05, -3), (0.1, -12), (0.16, -4), (0.22, -14), (0.29, -6), (0.36, -16), (0.44, -8), (0.52, -19), (0.61, -11),
                 (0.7, -26), (0.75, -60)], attack=0.02, gain=-5),
    layer("disc", tone([(0, note("A2") * 1.02), (0.75, note("A2") * 0.94)], "triangle"), at=1.05,
          level=[(0, -14), (0.05, -3), (0.1, -12), (0.16, -4), (0.22, -14), (0.29, -6), (0.36, -16), (0.44, -8), (0.52, -19), (0.61, -11),
                 (0.7, -26), (0.75, -60)], attack=0.02, gain=-10, drive=3),
    heard="r", level="big", seconds=1.8, air=-17, drive=3,
    standing={"CUT SHORT": "the disc is still in flight as boss.talos.wall takes over"},
    listen_for="A knee, a nail, something poured out, and a throw: are they told apart? With boss.talos.wall right after it: does the disc fly there?")

FALLEN_WALL = shot(
    "boss.talos.wall", WALL, 2.5, heard="r", level="big", rendered=4, unlined=True, reach=0.02, fade=0.55, below=5000, drive=5, seeds=(2,),
    added=sound(
        "boss.talos.wall.code",
        weight("blow", 0.0, gain=0, fall=0.7), *plate("disc", 118, 0.0, gain=-5, fall=0.3), *passage("back", 0.0, gain=-10),
        heard="r", level="big", seconds=1.3, air=-17, drive=2),
    adds="the disc's own plate and a low weight at 0 s", over=0,
    listen_for="Stone blocks on stone after one blow: is it a wall of a maze that comes down, and is it quiet afterwards? Beside "
               "boss.citadel.breach and sp.menhir.end: another stone?")

SOUNDS = [RAISES, SHELL, FALL]
CUES = [ARRIVE, BARE, BREAKS, FALLEN_WALL]
