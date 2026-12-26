"""The Regrowth, life without measure: sinew, wet leaves, roots, torn hide. Everything in it is wet until it falls and dry after; nothing hums,
nothing is warm."""
from kernel import arc, grains, layer, noise, note, sound, tone, version, wander
from model import bed, loop, part, shot

DRAG = ("TrackType: SFX. The heavy wet body of a huge lizard drags itself slowly over wet leaves and mud, one long low slithering squelch. Close "
        "dry recording, low and wet.")
FLOP = ("TrackType: SFX. A big heavy wet lump of meat falls on wet mud with a deep dull slap, then wriggles and squelches. Close dry recording, "
        "low.")
HEAVES = ("TrackType: SFX. A huge fat wet animal heaves its body out of deep thick mud, wet skin slides over wet skin and the mud lets go slowly. Very "
          "close dry recording, low, muffled, soft.")
PEELS = ("TrackType: SFX. A big piece of raw meat is pulled slowly apart by hand, thick wet sinews stretch, slip and give way one after another, sticky "
         "and soft. Very close dry recording, low, muffled.")
SWELLS = ("TrackType: SFX. Thick wet flesh swells up under deep mud and breaks open all at once, heavy slime and mud pour out and go on sliding. Very "
          "close dry recording, low, muffled, powerful.")
SAPPY = ("TrackType: SFX. Big fresh wet leaves and thick juicy green stems are slowly pushed aside and bent, soft and damp. Very close dry "
         "recording, low, quiet.")
SWALLOW = ("TrackType: SFX. A huge animal swallows slowly, thick wet gulps deep in its throat one after another. Very close dry recording, low, "
           "muffled.")
SINEW = ("TrackType: SFX. A tight thick tendon is cut and snaps back, one short wet slap. Close dry recording, low, very short, fast decay.")
LEAVES = ("TrackType: SFX. A gust sweeps dry dead leaves along a path, many crisp dry leaves rustle and tumble away into the distance. Outdoor "
          "recording, soft, fading.")
THRASH = ("TrackType: SFX. A heavy animal thrashes about in wet leaves, its thick tail lashes left and right with heavy wet slaps. Close dry "
          "recording, low.")


def drags(name, at, most, over, seeds, above=100, **more):
    return part(name, DRAG, most, at=at, over=over, rendered=5, seeds=seeds, of="boss.regrowth.drag", above=above, **more)


def heaves(name, at, most, over, seeds, above=90, **more):
    return part(name, HEAVES, most, at=at, over=over, rendered=5, seeds=seeds, of="boss.regrowth.heaves", above=above, **more)


def peels(name, at, most, over, seeds, **more):
    return part(name, PEELS, most, at=at, over=over, rendered=4, seeds=seeds, of="boss.regrowth.peels", above=150, **more)


def swells(name, at, most, over, seeds, **more):
    return part(name, SWELLS, most, at=at, over=over, rendered=4, seeds=seeds, of="boss.regrowth.swells", slow=2, **more)


def leaves(name, at, most, over, seeds, **more):
    return part(name, SAPPY, most, at=at, over=over, rendered=4, seeds=seeds, of="boss.regrowth.sappy", slow=2, **more)


def swallows(name, at, most, over, seeds, **more):
    return part(name, SWALLOW, most, at=at, over=over, rendered=8, seeds=seeds, of="boss.regrowth.swallow", above=70, **more)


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


def gives(name, at, seconds, gain, level, rate=9):
    """Skin and sinew that stretch and give a little at a time: soft, sticky, never at an even pace."""
    return layer(f"{name} gives", grains(wander(rate * 0.4, rate * 2.2, (0.08, 0.35)), hz=(150, 520), fall=(0.05, 0.15), spread=10, tonal=0.25, rise=0.022), at=at, below=950, level=level,
                 attack=0.02, gain=gain, drive=3)


def body(name, at, gain=0.0, fall=0.7):
    """A great soft weight that comes down and spreads: no knock in it, and no note."""
    return [layer(f"{name} mass", noise("brown"), at=at, above=40, below=[(0, 420), (0.12, 170)], attack=0.005, hold=0.05, fall=fall, gain=gain, drive=5),
            layer(f"{name} skin", noise("pink"), at=at, around=[(0, 470), (0.09, 260), (0.3, 180)], q=0.8, below=1100, attack=0.006, hold=0.03, fall=fall * 0.45, gain=gain - 1, drive=4)]


def breath(name, at, seconds, gain):
    """A breath through a wet throat, which carries over from one heave to the next."""
    return layer(f"{name} breath", noise("pink"), at=at, around=[(0, 300), (seconds * 0.35, 520), (seconds, 260)], q=1.1, below=800,
                 level=[(0, -14), (seconds * 0.3, 0), (seconds * 0.6, -6), (seconds, -60)], attack=0.04, gain=gain, drive=2)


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
    "boss.regrowth.arrive", FLOP, 0.9, heard="r", level="big", rendered=3, of="boss.regrowth.flop", unlined=True, reach=0.008, attack=0.004, fade=0.6, below=1500, drive=4, seeds=(1,),
    parts=[drags("drags", 0.06, 2.2, -4, (1,), reach=0.45, attack=0.1, fade=0.7, above=130, below=700),
           leaves("leaves", 0.08, 1.1, -6, (1,), reach=0.3, attack=0.08, fade=0.5, below=1100),
           heaves("heaves", 0.3, 1.2, -7, (3,), reach=0.1, attack=0.08, fade=0.4, above=170, below=700),
           heaves("heaves on", 0.72, 1.6, -9, (1,), reach=0.95, attack=0.2, fade=0.4, above=170, below=750), swallows("swallows", 1.05, 0.6, -6, (2,), reach=0.15, attack=0.05, below=1000),
           leaves("push up", 1.35, 1.4, -13, (3,), reach=0.6, attack=0.25, fade=0.6, below=1000)],
    added=coded("boss.regrowth.arrive.body", 3.8, *body("comes down", 0, 1, 0.45), wet("under it", 0.12, 1.9, -9, [(0, -5), (0.4, 0), (0.75, -5), (1.1, -1), (1.9, -60)], 24),
                breath("draws", 0.38, 0.8, -12), breath("lets go", 1.22, 1.5, -11),
                gives("behind", 1.35, 1.4, -10, [(0, -14), (0.4, 0), (0.8, -7), (1.1, -1), (1.6, -60)])),
    adds="the mass of a soft body that comes down at 0 s, wet flesh that moves under it, a breath, and small shoots that give way behind it", over=1,
    listen_for="Your word was more organic: now a wet body comes down as it appears, leaves full of sap give, and it breathes and heaves itself on without a stop. Is it flesh, and alive? Beside boss.regrowth.feeds, which you "
               "called organic: is it the same being?")

SHEDS = shot(
    "boss.regrowth.sheds", PEELS, 0.5, heard="r", level="big", rendered=4, of="boss.regrowth.peels", above=150, unlined=True, reach=0.008, attack=0.004, fade=0.45, below=1600, drive=4, seeds=(4,),
    parts=[flop("lands", 0.53, 1.0, -2, (3,), fade=0.45, below=1500),
           drags("drags", 0.05, 1.35, -12, (2,), reach=0.3, attack=0.1, fade=0.4, below=1100),
           heaves("moves", 0.7, 0.85, -5, (1,), reach=0.3, attack=0.1, fade=0.4, below=1200)],
    added=coded("boss.regrowth.sheds.lands", 1.57, *body("tears off", 0, 0, 0.3), gives("sinews", 0.0, 0.52, -3, [(0, -4), (0.2, -1), (0.27, -6), (0.42, 0), (0.52, -60)], 22), *body("lands", 0.545, -3, 0.5),
                wet("goes on", 0.74, 0.8, -8, [(0, -6), (0.12, 0), (0.3, -13), (0.47, -3), (0.6, -10), (0.8, -60)], 21)),
    adds="the soft weight of the part that lets go, sinews that stretch and give, its landing at 0.55 s, and what goes on moving", over=1,
    listen_for="More organic: does living flesh stretch and give, and does the part that lands go on moving by itself? Is it bad news, told from boss.regrowth.snaps, your reward?")

OUTBREAK = shot(
    "boss.regrowth.outbreak", DRAG, 1.45, heard="r", level="big", rendered=5, of="boss.regrowth.drag", unlined=True, reach=0.9, attack=0.03, fade=0.3, above=100, below=1100, drive=4, seeds=(1,),
    parts=[peels("creeps", 0.1, 1.08, -5, (4,), reach=0.7, attack=0.25, fade=0.06, below=1200), swells("bursts", 1.19, 1.35, 8, (4,), reach=0.012, attack=0.006, fade=0.5, above=90, below=1300),
           heaves("wells up", 1.3, 1.25, 4, (3,), reach=0.3, attack=0.05, fade=0.5, below=1300),
           drags("goes on", 1.25, 1.3, 2, (3,), reach=0.3, attack=0.05, fade=0.7, below=1100), swallows("throat", 1.5, 0.5, 4, (1,), reach=0.12, attack=0.04, below=1100),
           swallows("throat again", 1.88, 0.5, 1, (3,), reach=0.12, attack=0.04, below=1000), leaves("sprouts", 1.32, 1.2, -1, (3,), reach=0.3, attack=0.1, fade=0.5, below=1400)],
    added=coded("boss.regrowth.outbreak.grows", 2.58, # Three tendrils that creep, take hold and let go, each nearer: no breath drawn, as every other boss draws one.
                gives("first", 0.0, 0.4, -14, [(0, -5), (0.22, 0), (0.4, -60)], 14), gives("second", 0.37, 0.36, -11, [(0, -10), (0.2, 0), (0.36, -60)], 17),
                gives("third", 0.79, 0.4, -8, [(0, -10), (0.32, 0), (0.4, -60)], 21),
                *body("breaks out", 1.2, 0, 0.6), wet("pours", 1.24, 1.2, -5, [(0, 0), (0.25, -8), (0.42, -1), (0.7, -9), (0.86, -4), (1.2, -60)], 27)),
    adds="tendrils that creep in and take hold, the mass that breaks out at 1.2 s, and flesh that wells up after it", over=8,
    listen_for="The board stands still. More organic: does something creep in, and does flesh then well up out of the ground everywhere, wet and alive, with no timber in it? Beside boss.phase, which it replaces?")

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
