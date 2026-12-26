"""The Regrowth, life without measure: sinew, wet leaves, roots, torn hide. Everything in it is wet until it falls and dry after; nothing hums,
nothing is warm."""
from kernel import arc, grains, layer, noise, note, sound, tone, version
from model import bed, loop, part, shot

DRAG = ("TrackType: SFX. The heavy wet body of a huge lizard drags itself slowly over wet leaves and mud, one long low slithering squelch. Close "
        "dry recording, low and wet.")
TEAR = ("TrackType: SFX. A thick wet hide is torn apart, one slow strong rip of leather and sinew. Close dry recording, low, short.")
FLOP = ("TrackType: SFX. A big heavy wet lump of meat falls on wet mud with a deep dull slap, then wriggles and squelches. Close dry recording, "
        "low.")
ROOTS = ("TrackType: SFX. Thick roots burst out of wet ground, wood creaks and twists and wet earth is torn open. Close dry recording, low, "
         "powerful.")
SWALLOW = ("TrackType: SFX. A huge animal swallows slowly, thick wet gulps deep in its throat one after another. Very close dry recording, low, "
           "muffled.")
SINEW = ("TrackType: SFX. A tight thick tendon is cut and snaps back, one short wet slap. Close dry recording, low, very short, fast decay.")
LEAVES = ("TrackType: SFX. A gust sweeps dry dead leaves along a path, many crisp dry leaves rustle and tumble away into the distance. Outdoor "
          "recording, soft, fading.")
THRASH = ("TrackType: SFX. A heavy animal thrashes about in wet leaves, its thick tail lashes left and right with heavy wet slaps. Close dry "
          "recording, low.")


def roots(name, at, most, over, seeds, **more):
    return part(name, ROOTS, most, at=at, over=over, rendered=4, seeds=seeds, of="boss.regrowth.roots", **more)


def flop(name, at, most, over, seeds, **more):
    return part(name, FLOP, most, at=at, over=over, rendered=3, seeds=seeds, of="boss.regrowth.flop", reach=0.02, **more)


def slap(name, at, gain=0.0, size=1.0):
    """Wet flesh that lands. `size` 1 is a whole tail, 0.4 the end of a sinew."""
    return [layer(f"{name} flesh", noise("pink"), at=at, around=[(0, 560 / size ** 0.4), (0.1, 210 / size ** 0.4)], q=0.8, below=1800, attack=0.003, hold=0.015, fall=0.12 + 0.16 * size, gain=gain, drive=4),
            layer(f"{name} weight", tone([(0, 150 / size ** 0.4), (0.07, 66 / size ** 0.4)]), at=at, attack=0.004, hold=0.02 + 0.03 * size, fall=0.14 + 0.34 * size, gain=gain - 1, drive=6)]


def wet(name, at, seconds, gain, level, rate=30):
    """Flesh that goes on moving: small dull smacks that rise, as wet things do when they let go."""
    return layer(f"{name} wet", grains([(0, rate), (seconds, rate)], hz=(210, 760), fall=(0.025, 0.08), spread=12, tonal=0.45, rise=0.008), at=at, below=1500, level=level, attack=0.01,
                 gain=gain, drive=3)


def sinew(name, at, seconds, gain, level, low=95, high=165):
    """A cord drawn tight: fibres that slip one by one, ever faster."""
    return [layer(f"{name} fibres", arc([(0, 18), (seconds * 0.7, 36), (seconds, 62)], hz=(190, 460), fall=(0.01, 0.026), jitter=0.5, miss=0.1, spread=9), at=at, above=130, below=1500,
                  level=level, attack=0.01, gain=gain, drive=3),
            layer(f"{name} cord", tone([(0, low), (seconds, high)], "saw"), at=at, below=520, level=level, attack=0.02, gain=gain - 6, drive=4)]


def shoots(name, at, seconds, gain):
    """Small shoots that push up through leaves, one here and one there."""
    return layer(f"{name} shoots", grains([(0, 5), (seconds * 0.4, 13), (seconds, 2)], hz=(320, 1050), fall=(0.04, 0.11), spread=9, tonal=0.3, rise=0.02), at=at, below=1600, attack=0.05,
                 hold=seconds * 0.6, fall=seconds * 0.5, gain=gain, drive=2)


def gulp(name, at, gain=0.0, size=1.0):
    """One swallow: a throat that opens, a bulge that goes down it."""
    return [layer(f"{name} throat", tone([(0, 88), (0.13 * size, 172), (0.34 * size, 74)], "triangle"), at=at, below=640, level=[(0, -26), (0.12 * size, 0), (0.24 * size, -5), (0.5 * size, -60)],
                  attack=0.02, gain=gain, drive=5),
            layer(f"{name} slime", noise("pink"), at=at, around=[(0, 240), (0.14 * size, 620), (0.36 * size, 230)], q=1.6, below=1300,
                  level=[(0, -22), (0.1 * size, -4), (0.17 * size, 0), (0.45 * size, -60)], attack=0.015, gain=gain - 3, drive=3),
            layer(f"{name} lets go", grains([(0, 34), (0.16, 6)], hz=(300, 780), fall=(0.02, 0.05), spread=8, tonal=0.6, rise=0.006), at=at + 0.3 * size, below=1300, fall=0.24, gain=gain - 8)]


def coded(name, seconds, *layers, drive=2):
    return sound(name, *layers, heard="r", level="big", seconds=seconds, air=-19, drive=drive)


ARRIVE = shot(
    "boss.regrowth.arrive", DRAG, 2.9, heard="r", level="big", rendered=5, of="boss.regrowth.drag", unlined=True, reach=1.15, attack=0.1, fade=0.5, above=60, below=2600, drive=3, seeds=(1,),
    parts=[roots("push up", 1.9, 1.55, -9, (1,), reach=0.3, attack=0.1, fade=0.5, below=1800)],
    added=coded("boss.regrowth.arrive.body", 3.9, layer("body", noise("brown"), above=45, below=220, level=[(0, -18), (1.15, 0), (1.5, -5), (2.8, -60)], attack=0.05, gain=-2, drive=5),
                *slap("foot", 0.3, -11, 0.7), *slap("comes down", 1.2, 0, 1.0), *slap("foot too", 2.1, -10, 0.7), wet("under it", 0.1, 2.5, -8, [(0, -14), (1.1, 0), (2.5, -60)]),
                shoots("behind", 1.8, 1.5, -7)),
    adds="the weight of a low body, its feet, and small shoots behind it", over=2,
    listen_for="Meant as a big low body that is dragged out of the wet, with small things that push up behind it: is it alive, and wrong? Does it come nearest at the second push?")

SHEDS = shot(
    "boss.regrowth.sheds", TEAR, 0.62, heard="r", level="big", rendered=3, of="boss.regrowth.tear", unlined=True, slow=2, reach=0.012, attack=0.003, fade=0.4, below=2600, drive=4, seeds=(3,),
    parts=[flop("lands", 0.53, 1.0, -1, (3,), fade=0.45, below=2600)],
    added=coded("boss.regrowth.sheds.lands", 1.57, *sinew("tears", 0, 0.42, -3, [(0, 0), (0.3, -2), (0.42, -60)], 150, 85), *slap("off", 0, -3, 0.6), *slap("lands", 0.55, -2, 1.0),
                wet("goes on", 0.72, 0.8, -7, [(0, -4), (0.15, 0), (0.3, -12), (0.45, -2), (0.8, -60)], 34)),
    adds="sinew that gives, the weight that lands at 0.55 s, and what goes on moving", over=1,
    listen_for="Under the towers' fire: does hide tear, and does something heavy land and go on moving? Does the part live?")

OUTBREAK = shot(
    "boss.regrowth.outbreak", DRAG, 1.19, heard="r", level="big", rendered=5, of="boss.regrowth.drag", unlined=True, reach=0.9, attack=0.15, fade=0.03, above=60, below=1500, drive=3, seeds=(3,),
    parts=[roots("burst", 1.18, 0.95, 9, (3,), reach=0.02, fade=0.4, below=3800), roots("burst too", 1.3, 0.9, 5, (2,), reach=0.05, fade=0.5, below=3000)],
    added=coded("boss.regrowth.outbreak.grows", 2.55, # Three tendrils that creep, take hold and let go, each nearer: no breath drawn, as every other boss draws one.
                *sinew("first", 0.0, 0.36, -14, [(0, -12), (0.2, 0), (0.36, -60)], 80, 120), *sinew("second", 0.42, 0.34, -10, [(0, -12), (0.22, 0), (0.34, -60)], 90, 140),
                *sinew("third", 0.8, 0.38, -7, [(0, -12), (0.3, 0), (0.38, -60)], 100, 175), wet("creeps", 0, 1.18, -14, [(0, 0), (1.1, 0), (1.18, -60)], 22),
                layer("ground", noise("brown"), at=1.2, above=45, below=[(0, 700), (0.3, 200)], attack=0.004, hold=0.04, fall=0.45, gain=-4, drive=5),
                *slap("breaks out", 1.2, -1, 0.7), layer("torn", grains([(0, 130), (0.2, 80), (0.8, 14), (1.1, 0)], hz=(190, 950), fall=(0.02, 0.09), spread=12, rise=0.003), at=1.2,
                                                       below=[(0, 2800), (0.8, 900)], fall=1.7, gain=-1, drive=3),
                *sinew("twist", 1.26, 1.25, 0, [(0, -6), (0.2, 0), (0.42, -9), (0.6, -2), (0.8, -12), (0.95, -5), (1.25, -60)], 170, 75)),
    adds="tendrils that creep in and tighten, the ground that is torn open at 1.2 s, and cords that go on twisting", over=8,
    listen_for="The board stands still: does something creep in, and do roots and flesh then break out of the ground everywhere? Beside boss.phase, which it replaces: is it roots, or the same burst again?")

FEEDS = loop(
    "boss.regrowth.feeds", SWALLOW, 5.2, heard="r", level=("I", -22), cross=0.5, unlined=True, rendered=8, of="boss.regrowth.swallow", seeds=(1,), above=60, below=1500, apart=(5, 1), drive=7,
    parts=[*[bed(name, SWALLOW, 5.2, over=-2, cross=0.5, rendered=8, seeds=(seed,), of="boss.regrowth.swallow", above=120, below=900, tamed=(0.3, 5), turned=turned)
             for name, seed, turned in (("its throat", 2, 0), ("its throat too", 3, 1.9))],
           bed("what it lies in", DRAG, 5.2, over=-4, cross=0.5, rendered=5, seeds=(3,), of="boss.regrowth.drag", slow=2, above=100, below=900, tamed=(0.3, 4)),
           bed("and moves in", DRAG, 5.2, over=-4, cross=0.5, rendered=5, seeds=(2,), of="boss.regrowth.drag", slow=2, above=100, below=900, tamed=(0.3, 4), turned=2.6)],
    added=sound("boss.regrowth.feeds.gulps", *gulp("first", 0.24), *gulp("second", 1.76, -2, 0.92), *gulp("third", 2.95, -1, 1.06), *gulp("fourth", 3.7, -3, 0.9), *gulp("fifth", 4.62, -1, 0.95),
                layer("cord", arc(9, hz=(180, 420), fall=(0.012, 0.03), jitter=0.8, miss=0.35, spread=12), at=0.1, above=130, below=1000, hold=4.6, fall=0.4, gain=-14, drive=2),
                heard="r", level="big", seconds=5.15, air=None, drive=2),
    adds="five slow swallows at uneven times and the cord that creaks between them", over=0,
    standing={"PULSE": "five single swallows, 0.75 to 1.5 s apart: some rate always fits so few", "LONE BAND": "the throat of the swallows, meant",
              "SEAM HOLE": "a rest between two swallows, as there are others in it"},
    listen_for="Is something drinking, slowly, and is it a little sickening? Are the gulps clear, and do they tire, the same five every 5 seconds? Beside the Warden's sealed: is this the wet one, with no warmth and no hum?")

SNAPS = shot(
    "boss.regrowth.snaps", SINEW, 0.6, heard="r", level="signal", rendered=3, of="boss.regrowth.sinew", unlined=True, slow=2, reach=0.01, attack=0.002, fade=0.6, below=2600, drive=4, seeds=(1, 3),
    added=coded("boss.regrowth.snaps.end", 0.7, layer("parts", noise("pink"), above=300, below=[(0, 3200), (0.04, 1200)], attack=0.0015, fall=0.07, gain=0, drive=3),
                layer("springs", tone([(0, 330), (0.05, 150), (0.12, 82)], "saw"), below=1100, attack=0.002, hold=0.01, fall=0.16, gain=-3, drive=4), *slap("end", 0.09, 0, 0.45)),
    adds="the cut, the cord that springs back and its slap", over=1,
    listen_for="You killed the tail: is a tight cord cut through, and are the cut and the slap one act? Is it a reward? Is it told from boss.regrowth.sheds, which is bad news?")

FALL = shot(
    "boss.regrowth.fall", THRASH, 1.5, heard="r", level="big", rendered=4, of="boss.regrowth.thrash", unlined=True, reach=0.02, fade=0.5, below=2400, drive=4, seeds=(3,),
    parts=[part("dry out", LEAVES, 3.3, at=0.85, over=2, rendered=6, seeds=(1,), of="boss.regrowth.leaves", slow=2, reach=0.8, attack=0.35, fade=0.7, below=2400)],
    added=coded("boss.regrowth.fall.bud", 5.45, *slap("lashes", 0, 0, 1.2), *slap("lashes on", 0.52, -6, 0.8), *slap("once more", 0.97, -4, 0.9), *sinew("dries", 0.1, 1.1, -8, [(0, -6), (0.4, 0), (1.1, -60)], 140, 70),
                layer("withers", grains([(0, 60), (0.7, 200), (1.8, 60), (3.0, 6), (3.3, 0)], hz=(500, 1700), fall=(0.008, 0.03), spread=14), at=0.8, below=[(0, 1300), (0.7, 2400), (3.0, 900)],
                      attack=0.2, hold=0.9, fall=3.2, gain=-13),
                # One bud: a leaf that lets go, and two notes that leave a question open.
                layer("bud", noise("pink"), at=4.2, around=[(0, 300), (0.18, 700), (0.5, 420)], q=1.0, below=1500, level=[(0, -14), (0.12, 0), (0.6, -60)], attack=0.02, gain=-14),
                layer("opens", tone(note("D4"), "triangle"), at=4.2, below=1200, attack=0.03, hold=0.06, fall=0.8, gain=-16),
                layer("asks", tone(note("A4"), "triangle"), at=4.42, below=1500, attack=0.05, hold=0.1, fall=0.95, gain=-15)),
    adds="the lashes, the growth that dries, and a bud that opens at 4.2 s", over=2,
    standing={"RINGS": "the two soft notes of the bud, meant"},
    listen_for="It thrashes, and all that growth dries out and runs away along the lane: is it one breath, and not a triumph? Is the bud at the end heard, and does it ask something?")

FALL_BUD = FALL | dict(
    version="noteless", added=version(FALL["added"], "noteless", opens=None, asks=None, bud=dict(gain=-9)),
    adds="the lashes, the growth that dries, and a bud that opens at 4.2 s with no note in it",
    listen_for="Against the first take, whose bud has two soft notes: here it is only a leaf that lets go. Which bud leaves a question open?")

SOUNDS = []
CUES = [ARRIVE, SHEDS, OUTBREAK, FEEDS, SNAPS, FALL, FALL_BUD]
