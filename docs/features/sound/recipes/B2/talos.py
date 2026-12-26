"""Talos: big bronze plates, struck dull and short, stone passages round them, ichor that is poured out."""
from kernel import grains, layer, noise, note, sound, strike, tone
from model import part, shot

BRONZE = (1, 1.47, 2.09, 2.56, 3.39, 4.08)  # a thick plate: in no simple ratio, so that it does not toll
STRAIN = ("TrackType: SFX. A very heavy bronze door drags slowly over a stone floor, a long low metallic groan and scrape. Close dry "
          "recording, deep, dark, slow.")
KICKED = ("TrackType: SFX. A thick wall of big sandstone blocks is kicked in with one massive blow, a deep dull stone thud, then heavy blocks tumble "
          "and roll over a stone floor. Close dry recording, deep, powerful.")
LOCKS = ("TrackType: SFX. Two thick heavy bronze shields slam together and lock, one hard dull metal clank with a very short ring. Close dry "
         "recording, powerful, fast decay.")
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


def tread(name, at, gain, dark):
    """One step in the passage behind the wall: weight, the flagstones, the grit it shakes loose; the bronze is only a hint in it."""
    return [weight(f"{name} weight", at, gain=gain - 1, fall=0.6),
            layer(f"{name} stone", noise({63: -6, 125: 0, 250: 0, 500: -3, 1000: -8, 2000: -16}), at=at, below=[(0, dark), (0.25, dark * 0.45)], attack=0.002,
                  hold=0.012, fall=0.4, gain=gain + 2, drive=4),
            layer(f"{name} bronze", strike(185, BRONZE, hard=0.45, damp=0.9), at=at + 0.01, attack=0.004, hold=0.03, fall=0.6, below=dark * 0.8, gain=gain - 11),
            layer(f"{name} grit", grains([(0, 0), (0.08, 34), (0.55, 0)], hz=(300, 900), fall=(0.02, 0.07), spread=14), at=at, below=dark, gain=gain - 19),
            *passage(f"{name} back", at, gain=gain - 8)]


STEPS = sound(
    "boss.talos.steps",
    # The game fades every loop in, so nothing before the first step carries weight.
    *[each | dict(fall=3) for each in slide("foot drawn up", 0.28, 180, 330, at=0.01, gain=-20)],
    *tread("first", 0.3, -9, 560), *tread("second", 1.1, -4.5, 950), *tread("third", 1.9, 0, 1700),
    layer("passage air", noise("pink"), around=[(0, 230), (2.7, 420), (3.8, 230)], q=0.8, below=1200, level=[(0, -14), (2.6, 0), (3.4, -20), (3.8, -14)], gain=-24),
    heard="r", level="signal", loop=3.8, air=-16, drive=3,
    standing={"PULSE": "three steps of a run-up that his arrival cuts off: it never comes round"},
    listen_for="Three heavy steps behind the wall, each nearer, before anything is seen, and the kick of boss.talos.arrive falls as the fourth: do you "
               "know that something is coming up the passage?")

ARRIVE = shot(
    "boss.talos.arrive", KICKED, 1.5, heard="r", level="big", rendered=4, of="boss.talos.kicked", unlined=True, reach=0.006, fade=0.5, below=4000,
    drive=5, seeds=(1,),
    parts=[part("blocks", WALL, 1.15, at=0.0, over=-2, rendered=4, seeds=(1,), reach=0.006, fade=0.3, of="boss.talos.wall", below=4000),
           part("more blocks", WALL, 1.1, at=0.0, over=-4, rendered=4, seeds=(2,), reach=0.006, fade=0.3, of="boss.talos.wall", below=3000),
           part("step", STEP, 1.9, at=1.09, over=-3, rendered=3, seeds=(1,), reach=0.02, fade=0.6, of="boss.talos.step", below=4000)],
    added=sound(
        "boss.talos.arrive.code",
        weight("kick", 0.0, gain=2, fall=0.8),
        layer("kick stone", noise({63: -6, 125: 0, 250: 0, 500: -2, 1000: -8, 2000: -16, 4000: -28}), below=[(0, 3000), (0.4, 380)], attack=0.003,
              hold=0.05, fall=1.0, gain=2, drive=4),
        *plate("foot", 185, 1.1, gain=-3, fall=0.6, hard=0.6), weight("ground", 1.1, gain=-8, fall=0.5),
        layer("rings hollow", strike(263, BRONZE, hard=0.6, damp=0.5), at=1.1, attack=0.003, hold=0.03, fall=1.5, below=2600, gain=-6),
        *hollow("rings inside", 185, 1.4, [(0, 0), (0.5, -10), (1.4, -60)], at=1.12, gain=-11),
        *plate("settles", 330, 1.56, gain=-16, fall=0.3), *plate("settles again", 278, 1.82, gain=-20, fall=0.3), *passage("back", 1.1, gain=-13),
        heard="r", level="big", seconds=2.9, air=-17, drive=2),
    adds="the kick's weight and stone at 0 s, and at 1.1 s the hollow plate, its ring and its settling as they were", over=4,
    listen_for="After boss.talos.steps: a stone wall is kicked in at once, with no metal in the blow, and the bronze foot comes down inside at 1.1 s. Is "
               "the thud stone now? Is he still hollow bronze?")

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

def catches(name, hz, at, gain):
    """A plate that only touches its seat: over before the next one comes."""
    return [each | dict(hold=0.003, fall=0.045) for each in plate(name, hz, at, gain=gain, hard=0.7)]


def locks(name, at, over, seeds, most=0.024, fade=0.6):
    return part(name, LOCKS, most, at=at, over=over, rendered=3, seeds=seeds, reach=0.004, fade=fade, of="boss.talos.locks", above=180, below=3000)


SHELL = shot(
    "boss.talos.shell", LOCKS, 0.024, heard="f", level="signal", rendered=3, of="boss.talos.locks", unlined=True, reach=0.004, fade=0.6, above=180, below=3000,
    drive=2, seeds=(1, 3),
    parts=[locks("second lock", 0.034, -2, (3, 1)), locks("third lock", 0.066, -2, (1, 3)), locks("last lock", 0.1, 3, (3, 1), most=0.5, fade=0.6)],
    added=sound(
        "boss.talos.shell.code",
        *catches("first", 415, 0.0, 2), *catches("second", 349, 0.034, 0), *catches("third", 392, 0.066, 0),
        *plate("last", 294, 0.1, gain=0, fall=0.3, hard=0.65),
        weight("seat", 0.1, gain=-12, fall=0.2),
        *hollow("closed", 294, 0.85, [(0, -14), (0.08, 0), (0.3, -4), (0.85, -60)], at=0.1, gain=-12),
        layer("vein", tone([(0, note("A2")), (0.12, note("D3")), (0.85, note("D3"))], "saw"), at=0.09, below=[(0, 600), (0.85, 300)],
              level=[(0, -20), (0.1, 0), (0.35, -5), (0.85, -60)], attack=0.02, gain=-11.5, drive=2),
        heard="f", level="signal", seconds=0.95, air=-19),
    adds="four plates that seat one after another within 0.1 s, a small weight, and the hum of boss.talos.raises closed in behind them", over=1, standing=SIGNAL,
    listen_for="After boss.talos.raises: do thick plates lock one after another at once, and is something charged and closed behind them? A shield now and no "
               "drum? Is it told from boss.talos.breaks, which means the opposite?")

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

SOUNDS = [STEPS, RAISES, FALL]
CUES = [ARRIVE, SHELL, BARE, BREAKS, FALLEN_WALL]
