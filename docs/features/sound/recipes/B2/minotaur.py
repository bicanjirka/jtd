"""The Minotaur: a bull's breath through a ring, hooves on flagstones, horn, leather, a chain; the maze's stone is Talos's wall."""
from kernel import MALLET, grains, layer, noise, note, rng, sound, strike, tone
from model import bed, loop, part, shot

SNORT = ("TrackType: SFX. A huge bull snorts once, one short deep wet snort of air blown hard out of its nostrils. Close dry recording, low, "
         "powerful.")
STAMP = ("TrackType: SFX. One heavy bull hoof stamps once on a stone floor, one hard low knock on flagstones in a stone corridor. Close "
         "recording, short, fast decay.")
BELLOW = ("TrackType: SFX. A huge bull lows deep and long in a far stone tunnel, slow very low animal moans with heavy breathing between them, "
          "muffled by the walls. Dark, soft, continuous.")
RIP = ("TrackType: SFX. A thick leather hide is ripped apart in one fast pull, coarse stitches tear open. Close dry recording, low, short, "
       "fast decay.")
SLIP = ("TrackType: SFX. Heavy hooves slip and scrape on a stone floor, a short rough skid and two clumsy knocks. Close dry recording, short.")
HORN = ("TrackType: SFX. A thick dry animal horn snaps in two, one single hollow dry crack like a thick branch breaking. Close dry recording, "
        "short, fast decay.")
BODY = ("TrackType: SFX. A very heavy animal falls on its side on a stone floor, one single dull soft deep body thud. Close dry recording, short, "
        "low.")
CLOAK = ("TrackType: SFX. A big heavy oxhide is thrown down on a stone floor, one thick leather flop with a dull slap. Close dry recording, "
         "low, short.")
CHAIN = ("TrackType: SFX. A heavy iron chain is slowly pulled tight, thick links creak and grind under growing tension. Close dry recording, "
         "low, dark.")
SNAPS = ("TrackType: SFX. A thick iron chain bursts under tension, one heavy crack, then a few big links drop on a stone floor. Close dry "
         "recording, low, short, fast decay.")
LAST_BREATH = ("TrackType: SFX. A huge bull breathes out slowly for the last time, one long deep tired breath through its nostrils that fades "
               "away. Close dry recording, low, soft.")
SINKS = ("TrackType: SFX. Massive stone walls sink into the ground, a deep heavy grinding of huge stone blocks that slowly moves away and fades "
         "into silence. Low, dark recording.")
WALL = ("TrackType: SFX. A thick wall of huge stone blocks collapses inside a stone hall, heavy blocks fall on flagstones, knock against each "
        "other and roll to rest. Close dry recording, deep, powerful.")


def snort(at, over, seed, most=0.7, **more):
    return part("snort", SNORT, most, at=at, over=over, rendered=3, seeds=(seed,), reach=0.04, fade=0.5, of="boss.minotaur.snort", below=3500, **more)


def stamp(at, over, seed, name="stamp"):
    """Its first knock alone: every render has a second one 0.18 s later."""
    return part(name, STAMP, 0.16, at=at, over=over, rendered=3, seeds=(seed,), reach=0.01, fade=0.7, of="boss.minotaur.stamp", below=4000)


def body(at, over, seed):
    return part("body", BODY, 0.8, at=at, over=over, rendered=3, seeds=(seed,), reach=0.02, fade=0.6, of="boss.minotaur.body", below=3000)


def hoof(name, at, gain=0.0, hz=150):
    """One hoof on a flagstone: a hollow knock, the stone's skin, and the weight behind it."""
    return [layer(name, strike(hz, MALLET, hard=0.42), at=at, attack=0.002, hold=0.008, fall=0.13, below=1900, gain=gain),
            layer(f"{name} stone", noise("pink"), at=at, above=280, below=[(0, 2300), (0.05, 700)], attack=0.002, hold=0.006, fall=0.09,
                  gain=gain + 2),
            layer(f"{name} weight", tone([(0, 130), (0.05, 72)]), at=at, attack=0.003, hold=0.025, fall=0.15, gain=gain - 3, drive=6)]


def puff(name, at, seconds, gain=0.0):
    """Breath pushed through a ring: a dull burst of air that falls. The long `fall` only keeps it from being a loop's bed."""
    return [layer(name, noise("pink"), at=at, around=[(0, 620), (seconds, 300)], q=0.9, below=1700,
                  level=[(0, -24), (seconds * 0.3, 0), (seconds, -60)], attack=0.01, fall=4, gain=gain)]


def weight(name, at=0.0, gain=0.0, fall=0.6):
    return layer(name, tone([(0, 120), (0.09, 65)]), at=at, attack=0.004, hold=0.06, fall=fall, gain=gain, drive=7)


ARRIVE = shot(
    "boss.minotaur.arrive", SNORT, 0.95, heard="r", level="big", rendered=3, of="boss.minotaur.snort", unlined=True, reach=0.3, fade=0.4, below=3000,
    drive=6, seeds=(3,),
    parts=[stamp(1.2, 4, 1), part("second snort", SNORT, 0.8, at=1.85, over=-3, rendered=3, seeds=(2,), reach=0.3, fade=0.5,
                                  of="boss.minotaur.snort", below=2600)],
    added=sound(
        "boss.minotaur.arrive.code",
        *hoof("far hoof", 0.62, -13), *hoof("near hoof", 0.9, -9), *hoof("stamp", 1.2, 0, hz=132), weight("ground", 1.2, gain=-3, fall=0.7),
        layer("tunnel fills", noise("pink"), at=0.3, around=[(0, 260), (0.9, 480)], q=0.8, below=1300, level=[(0, -26), (0.5, -8), (0.88, 0), (0.95, -60)], attack=0.05, gain=-8),
        layer("tunnel", noise("pink"), at=1.32, around=[(0, 520), (0.8, 280)], q=0.8, attack=0.05, hold=0.05, fall=1.1, gain=-7),
        heard="r", level="big", seconds=2.8, air=-15, drive=2),
    adds="two hooves that come nearer, the stamp's weight at 1.2 s and the passage after it", over=3,
    listen_for="Made as a breath in the dark, two hooves, a stamp and a second breath. Is something large in there with you? Is it a bull?")

BELLOWS = loop(
    "boss.minotaur.bellow", BELLOW, 7.1, heard="f", level="loop", cross=1.5, unlined=True, seeds=(3,), above=80, below=1400, tamed=(0.3, 3), drive=3,
    # One render falls silent for a second where the other swells. And the first render again without its lows, or a laptop would play nothing of it.
    parts=[bed("second", BELLOW, 7.1, over=0, cross=1.5, seeds=(1,), of="boss.minotaur.bellow", above=80, below=1400, tamed=(0.3, 3), turned=5.25),
           bed("throat", BELLOW, 7.1, over=-3, cross=1.5, seeds=(3,), of="boss.minotaur.bellow", above=260, below=1100, tamed=(0.3, 3))],
    listen_for="On a laptop: is it there at all? Under loop.jam and the towers' fire: an animal's low voice through corridors?")


# A gallop is three beats and a gap; no two strides weigh the same.
def stride(name, at, seconds, gain, breath=0):
    chance = rng("boss.minotaur.charge", name)
    beats = [each for i, (way, less, hz) in enumerate(((0, -3, 158), (0.24, -1, 143), (0.5, 0, 128)))
             for each in hoof(f"{name} {i}", at + seconds * way + chance.uniform(-0.006, 0.006), gain + less + chance.uniform(-1.5, 0.5), hz)]
    return beats + puff(f"{name} breath", at + seconds * 0.55, seconds * 0.5, gain + breath)


AT_FULL_SPEED = 0.008  # the first beat of the gallop held, in its own loop and after the run-up
CHARGE = sound(
    "boss.minotaur.charge",
    *[each for i in range(4) for each in stride(f"stride {i}", AT_FULL_SPEED + 0.4 * i, 0.4, 0)],
    heard="r", level="signal", loop=1.6, air=-20, drive=3,
    standing={"PULSE": "a gallop: its row asks for one held", "REPEAT": "four strides of one gallop",
              "SEAM HOLE": "the gap after a stride, as after each of the four"},
    listen_for="After boss.minotaur.gathers: a full gallop on stone with the breath in time? Over a long run: does the round of four strides show?")

# The game goes over to the gallop held at 3 s, so what follows there is that loop's own first stride.
TROT = (0.0, 0.44, 0.83, 1.18, 1.49, 1.76)
GATHERS = sound(
    "boss.minotaur.gathers",
    *[each for i, at in enumerate(TROT) for each in hoof(f"trot {i}", at, -11 + 1.3 * i, 150 if i % 2 else 138)],
    *puff("breath 1", 0.55, 0.34, -13), *puff("breath 2", 1.24, 0.3, -11),
    *stride("canter", 2.0, 0.52, -3), *stride("gallop", 2.55, 0.45, -1, breath=-1),
    *stride("stride 0", 3 + AT_FULL_SPEED, 0.4, 0),
    layer("nears", noise("brown"), above=45, below=[(0, 120), (3, 230)], level=[(0, -22), (2.6, 0), (3, -60), (3.4, -60)], attack=0.1, gain=-9),
    heard="r", level="signal", loop=3.4, air=-20, drive=3, trim=-0.27,  # its last stride as loud as the loop it goes over to
    standing={"PULSE": "hooves", "SEAM CHANGE": "a run-up that the game stops at 3 s: it never comes round",
              "SEAM CLICK": "a run-up that the game stops at 3 s: it never comes round"},
    listen_for="Six beats of a trot that draw together, two strides of a gallop, and boss.minotaur.charge takes over at 3 s: is it one run? Do you "
               "hear how much time is left?")

HIDE = shot(
    "boss.minotaur.hide", RIP, 0.5, heard="n", level="signal", rendered=3, unlined=True, reach=0.05, fade=0.4, slow=2, below=1900, drive=4, seeds=(1,),
    parts=[part("slip", SLIP, 0.6, at=0.26, over=-3, rendered=3, seeds=(1,), reach=0.05, fade=0.5, below=3000)],
    added=sound("boss.minotaur.hide.code", *hoof("caught", 0.0, 0), heard="n", level="signal", seconds=0.3, air=-20),
    adds="one hoof at 0 s", over=-5,
    listen_for="Leather rips, hooves slip: does it say that it is bare now? Is it told from the horn of boss.minotaur.stopped?")

STOPPED = shot(
    "boss.minotaur.stopped", HORN, 0.35, heard="n", level="signal", rendered=3, unlined=True, reach=0.01, fade=0.5, below=4000, drive=5, seeds=(2,),
    parts=[body(0.24, -3, 1)],
    added=sound("boss.minotaur.stopped.code", weight("down", 0.24, gain=0, fall=0.45), *puff("breath", 0.45, 0.45, -11),
                heard="n", level="signal", seconds=1.0, air=-19),
    adds="the weight of the fall at 0.24 s and a breath knocked out of it", over=-5,
    listen_for="A snap, then a weight that goes down: is the snap dry, or too sharp? Small and satisfying? Do you know that you won this one?")

BROKEN_WALL = shot(
    "boss.minotaur.wall", BODY, 0.24, heard="n", level="big", rendered=3, of="boss.minotaur.body", unlined=True, reach=0.02, fade=0.5, below=1500,
    drive=5, seeds=(1,),
    # The same render twice, in step: the second ends before a lone late stone, which is then left with the first's level alone.
    parts=[part("stones", WALL, 1.9, at=0.24, over=-2.6, rendered=4, seeds=(1,), reach=0.02, fade=0.55, of="boss.talos.wall", below=5000),
           part("stones near", WALL, 1.18, at=0.24, over=3.5, rendered=4, seeds=(1,), reach=0.02, fade=0.1, of="boss.talos.wall", below=5000)],
    added=sound(
        "boss.minotaur.wall.code",
        layer("bulge", grains([(0, 40), (0.22, 120), (0.24, 0)], hz=(200, 700), fall=(0.02, 0.06), spread=10), below=1100,
              level=[(0, -9), (0.22, 0), (0.25, -60)], gain=-9),
        weight("burst", 0.24, gain=0, fall=0.9),
        layer("burst stone", noise({63: -8, 125: -1, 250: 0, 500: -3, 1000: -8, 2000: -16, 4000: -26}), at=0.24, below=[(0, 3500), (0.4, 420)],
              attack=0.003, hold=0.05, fall=0.7, gain=0, drive=4),
        heard="n", level="big", seconds=1.6, air=-17, drive=2),
    adds="stone that gives before the burst, and the burst's weight at 0.24 s", over=6,
    listen_for="Beside boss.talos.wall, whose stone it is: here a body goes through it. Does the wall give first and then burst?")

RAGE = shot(
    "boss.minotaur.rage", CLOAK, 0.6, heard="r", level="big", rendered=3, unlined=True, reach=0.02, fade=0.5, below=3500, drive=4, seeds=(3,),
    parts=[stamp(0.42, 0, 2), snort(0.72, 1, 3)],
    added=sound("boss.minotaur.rage.code", weight("lands", 0.0, gain=-2, fall=0.4), weight("stamp", 0.42, gain=0, fall=0.5),
                heard="r", level="big", seconds=1.1, air=-18),
    adds="a low weight under the cloak and under the hoof", over=-7,
    listen_for="A cloak that lands, a hoof, a snort: is it anger? Is it told from boss.minotaur.hide, which rips?")

LAST = shot(
    "boss.minotaur.last", CHAIN, 1.2, heard="r", level="big", rendered=3, unlined=True, reach=1.0, fade=0.05, attack=0.05, below=2600, drive=9,
    seeds=(3,),
    parts=[part("snaps", SNAPS, 1.1, at=1.2, over=5, rendered=3, seeds=(1,), reach=0.01, fade=0.5, below=2600)],
    added=sound(
        "boss.minotaur.last.code",
        layer("drawn breath", noise("pink"), around=[(0, 260), (1.15, 720)], q=0.9, below=1900, level=[(0, -20), (0.5, -8), (1.1, 0), (1.18, -60)],
              attack=0.04, gain=-9),
        layer("pull", tone([(0, note("D2")), (1.18, note("A2"))], "saw"), below=[(0, 220), (1.17, 900)], level=[(0, -18), (1.14, 0), (1.19, -60)],
              attack=0.03, gain=-10, drive=3),
        weight("loose", 1.2, gain=-2, fall=0.8), *hoof("hoof", 1.2, 0, hz=128),
        layer("let out", noise("pink"), at=1.3, around=[(0, 560), (0.8, 240)], q=0.9, below=1600, level=[(0, -20), (0.15, 0), (0.8, -60)],
              attack=0.02, gain=-6),
        heard="r", level="big", seconds=2.35, air=-17, drive=2),
    adds="the drawn breath, a low pull from D to A, and the weight that is loose at 1.2 s", over=7,
    listen_for="A chain drawn tight, and at 1.2 s it snaps: does nothing hold it now?")

FALL = shot(
    "boss.minotaur.fall", LAST_BREATH, 1.76, heard="r", level="big", rendered=4, unlined=True, reach=0.5, fade=0.4, below=2400, drive=4, seeds=(2,),
    parts=[body(0.5, -3, 2), part("sinks", SINKS, 2.6, at=1.8, over=6, rendered=5, seeds=(3,), reach=0.05, fade=0.75, above=70, below=1800)],
    added=sound(
        "boss.minotaur.fall.code",
        layer("last breath", noise("pink"), around=[(0, 640), (1.75, 270)], q=0.9, below=1700,
              level=[(0, -24), (0.4, 0), (1.3, -6), (1.6, -12), (1.78, -60)], attack=0.02, gain=-7), weight("knees", 0.5, gain=-9, fall=0.5), weight("maze", 1.8, gain=-4, fall=1.0),
        layer("farther", grains([(0, 16), (0.8, 11), (1.8, 4), (2.4, 0)], hz=(180, 620), fall=(0.1, 0.4), spread=12, rise=0.01), at=1.8,
              below=[(0, 900), (2.4, 250)], level=[(0, 0), (0.6, -4), (1.6, -14), (2.5, -60)], gain=-3),
        layer("thread", strike(note("D3"), (1, 2, 3, 4, 5), hard=0.32, damp=0.5), at=1.8, attack=0.004, hold=0.05, fall=4.6, below=1300, gain=0),
        layer("thread body", tone(note("D2"), "triangle"), at=1.8, attack=0.01, hold=0.1, fall=3.8, gain=-6, drive=4),
        heard="r", level="big", seconds=4.8, air=-16),
    adds="the air of the breath, the knees' weight, the maze's at 1.8 s, stones ever farther out, and one plucked string on D3 with its octave under it", over=6,
    listen_for="Down on its knees, one last breath, then the stone sinks from the middle out. Is the one plucked thread what stays, and is it low "
               "enough? If it is the level's last sound: does it end the story?")

SOUNDS = [GATHERS, CHARGE]
CUES = [ARRIVE, BELLOWS, HIDE, STOPPED, BROKEN_WALL, RAGE, LAST, FALL]
