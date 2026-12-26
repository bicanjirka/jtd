"""The Caldera, a volcano shut in its crust: slabs of basalt, dull and final, and behind them a heat, muffled while they are shut and bare
while they stand open. No metal is in it, and no gravel."""
from kernel import STONE, grains, layer, noise, sound, strike, tone
from model import bed, loop, part, shot

GRIND = ("TrackType: SFX. Two enormous slabs of rough rock grind slowly against each other, one long deep heavy grinding of stone. Close dry "
         "recording, low and dark.")
SPLIT = ("TrackType: SFX. A big hot stone splits with one hard loud crack and two heavy plates of rock fall apart onto stony ground. Close dry "
         "recording, low, short, fast decay.")
SLAM = ("TrackType: SFX. A massive stone door falls shut, one heavy dull thud of thick stone slabs closing. Close dry recording, low, dead, "
        "very short.")
FURNACE = ("TrackType: SFX. A huge open furnace burns far down in a cave, one deep steady breathing roar of fire that never stops. Distant, low "
           "and dark, constant.")
ERUPTION = ("TrackType: SFX. A volcano erupts, one huge violent blast and a tall column of fire and gas roars up, then slowly dies away. Outdoor "
            "recording, powerful, deep.")
STONES = ("TrackType: SFX. Heavy stones rain down on rocky ground one after another, big dull thuds of falling rocks near and far. Outdoor "
          "recording, low, thinning out.")
SETTLE = ("TrackType: SFX. Large rocks settle after a slide, a few slow dull knocks of stone on stone with quiet between them, then still. Close "
          "dry recording, low.")


def grind(name, at, most, over, seeds, **more):
    return part(name, GRIND, most, at=at, over=over, rendered=5, seeds=seeds, of="boss.caldera.grind", above=90, **more)


def furnace(name, at, most, over, seeds, **more):
    return part(name, FURNACE, most, at=at, over=over, rendered=10, seeds=seeds, of="boss.caldera.furnace", above=80, **more)


def slam(name, at, over, seeds, most=0.7, **more):
    return part(name, SLAM, most, at=at, over=over, rendered=3, seeds=seeds, of="boss.caldera.slam", above=65, reach=0.02, fade=0.6, **more)


def slab(name, at, gain=0.0, hz=98, fall=0.34):
    """A plate of basalt that comes down: thick, dead, no ring and no crumbs."""
    return [layer(f"{name} plate", strike(hz * 2.2, STONE, hard=0.42, damp=1.5), at=at, below=1500, attack=0.002, hold=0.012, fall=fall, gain=gain, drive=3),
            layer(f"{name} face", noise("pink"), at=at, around=[(0, 620), (0.09, 300)], q=0.7, below=1700, attack=0.002, hold=0.015, fall=fall * 0.6, gain=gain, drive=3),
            layer(f"{name} weight", tone([(0, hz * 1.25), (0.07, hz * 0.6)]), at=at, attack=0.004, hold=0.04, fall=fall * 1.5, gain=gain - 1, drive=7)]


def heat(name, at, level, gain, below):
    """The fire in it. `below` says how much stone is before it: 200 Hz is a shut crust, 1400 an open one."""
    return [layer(f"{name} roar", noise({63: -3, 125: 0, 250: 0, 500: -4, 1000: -10, 2000: -19, 4000: -32}), at=at, below=below, level=level, attack=0.03, gain=gain, drive=3),
            layer(f"{name} licks", grains(26, hz=(110, 420), fall=(0.06, 0.2), spread=12, rise=0.02), at=at, below=below, level=level, attack=0.03, gain=gain - 1, drive=3)]


def coded(name, seconds, *layers, drive=2):
    return sound(name, *layers, heard="r", level="big", seconds=seconds, air=-18, drive=drive)


ARRIVE = shot(
    "boss.caldera.arrive", SLAM, 0.9, heard="r", level="big", rendered=3, of="boss.caldera.slam", unlined=True, reach=0.008, fade=0.6, above=65, below=2200, drive=3, seeds=(1,),
    parts=[grind("grinds", 0.2, 1.95, -4, (1,), reach=1.74, attack=0.6, fade=0.35, below=1500), grind("drags on", 1.1, 1.9, -8, (3,), reach=0.8, attack=0.4, fade=0.5, below=1200)],
    added=coded("boss.caldera.arrive.step", 3.6, *slab("step", 0, 0, 88, 0.6),
                *heat("behind it", 0, [(0, -4), (0.2, 0), (1.4, -5), (3.3, -60)], -9, [(0, 380), (0.8, 230)])),
    adds="the weight of the step, and a heat behind stone through all of it", over=2,
    listen_for="The slow step now falls as the glowing stones are thrown out; the grinding and the heat follow it. Does it go with the picture? Is it still a mountain that has got up?")

OPENS = shot(
    "boss.caldera.opens", SPLIT, 0.85, heard="f", level="signal", rendered=3, of="boss.caldera.split", unlined=True, reach=0.012, fade=0.5, below=3000, drive=4,
    seeds=(1, 2, 3, 4), parts=[furnace("fire", 0.1, 1.15, 0, (2, 3, 2, 3), reach=0.4, attack=0.14, fade=0.6, below=2200)],
    added=coded("boss.caldera.opens.plates", 1.25,
                layer("crack", noise("pink"), above=350, below=[(0, 4500), (0.06, 1400)], attack=0.0015, fall=0.14, gain=1, drive=3),
                *slab("splits", 0, -3, 130, 0.2), *slab("falls", 0.17, -4, 104, 0.24), *slab("falls too", 0.27, -5, 92, 0.24),
                *heat("bare", 0.06, [(0, -20), (0.2, 0), (0.5, -4), (1.15, -60)], -5, [(0, 300), (0.2, 1500), (1.1, 500)])),
    adds="the crack, two plates that fall outward by 0.3 s, and the heat bare behind them", over=0, standing={"LOUD": "its row sets the level of a signal", "LONG": "its row gives it this length"},
    listen_for="Every few seconds: does a hot stone split, do its plates fall, and is there a fire for a moment? Beside boss.colossus.opens: is this stone, and that an iron door? With boss.caldera.shuts: "
               "is it one door that opens and shuts?")

SHUTS = shot(
    "boss.caldera.shuts", SLAM, 0.7, heard="f", level="signal", rendered=3, of="boss.caldera.slam", unlined=True, reach=0.012, fade=0.7, above=100, below=2400, drive=6,
    seeds=(1, 2, 3, 4),
    # What tells the four apart: the face of another stone on each, and a second slab that seats sooner or later.
    parts=[part("face", SETTLE, 0.4, at=0, over=(1, 2, 1, 2), rendered=5, seeds=(1, 2, 3, 4), of="boss.caldera.settle", reach=0.012, fade=0.7, below=1700),
           part("seats", SLAM, 0.5, at=(0.06, 0.1, 0.045, 0.13), over=(-2, -3, -1, -3), rendered=3, seeds=(3, 1, 4, 2), of="boss.caldera.slam", above=80, reach=0.012,
                fade=0.7, below=2000)],
    added=coded("boss.caldera.shuts.slabs", 0.85, *slab("shuts", 0, 0, 98, 0.32),
                *heat("behind", 0.02, [(0, -3), (0.1, -2), (0.7, -60)], -12, 190)),
    adds="the weight of a slab, and the last of the heat behind them", over=-1, standing={"LOUD": "its row sets the level of a signal", "LONG": "its row gives it this length"},
    listen_for="Is it stone that falls shut, dull and final, with the heat behind it again? Does it say too late? Is there anything of iron in it, which is the Colossus's?")

ERUPTS = shot(
    "boss.caldera.erupts", GRIND, 1.19, heard="r", level="big", rendered=5, of="boss.caldera.grind", unlined=True, reach=0.9, attack=0.9, fade=0.03, above=90, below=1500, drive=3, seeds=(2,),
    parts=[part("burst", ERUPTION, 2.6, at=1.18, over=3, rendered=5, seeds=(3,), of="boss.caldera.eruption", reach=0.02, fade=0.6, below=4500),
           furnace("column", 1.25, 2.4, 2, (3,), reach=0.3, attack=0.1, fade=0.7, below=2600),
           part("stones", STONES, 1.8, at=1.95, over=1, rendered=4, seeds=(1,), of="boss.caldera.stones", reach=0.6, attack=0.05, fade=0.5, below=2600)],
    added=coded("boss.caldera.erupts.burst", 4.4,
                *heat("strains", 0, [(0, -16), (1.12, 0), (1.18, -60)], -10, [(0, 180), (1.17, 700)]),
                *slab("gives", 0.02, -13, 84, 0.3), *slab("gives more", 0.52, -11, 92, 0.3), *slab("gives most", 0.9, -9, 104, 0.25),
                layer("crack", noise("pink"), at=1.2, above=400, below=[(0, 4500), (0.12, 1500)], attack=0.002, fall=0.34, gain=5, drive=3),
                layer("burst", noise({32: -10, 63: -4, 125: 0, 250: 0, 500: -4, 1000: -10, 2000: -19, 4000: -29}), at=1.2, below=[(0, 3500), (0.7, 500)], attack=0.003, hold=0.1,
                      fall=1.3, gain=2, drive=5),
                layer("low", tone([(0, 115), (0.12, 46)]), at=1.2, attack=0.004, hold=0.14, fall=1.2, gain=0, drive=7),
                # The mountain breathes out once it is empty.
                layer("spent", noise("pink"), at=1.6, around=[(0, 760), (2.7, 190)], q=0.8, below=2000, level=[(0, -24), (0.5, 0), (1.3, -8), (2.75, -60)], attack=0.05, gain=-9)),
    adds="the strain, the burst itself, and the long breath that falls after it", over=12,
    listen_for="The board stands still: does the mountain strain and then give up all it held, with stones that rain down after it? Is the last stone an end or a leftover? Beside tw.mortar.nuke: is it a volcano, "
               "and no shell? Is it empty at the end?")

LAVA = loop(
    "boss.caldera.lava", FURNACE, 6.1, heard="r", level="loop", cross=1.5, unlined=True, of="boss.caldera.furnace", seeds=(2,), above=80, below=1600, tamed=(0.1, 3), drive=2,
    rendered=10, parts=[bed("its throat", FURNACE, 6.1, over=-2, cross=1.5, rendered=10, seeds=(3,), of="boss.caldera.furnace", above=330, below=1800, tamed=(0.1, 3))],
    added=sound("boss.caldera.lava.plop",
                layer("wells", tone([(0, 62), (0.16, 118), (0.24, 74)], "triangle"), at=3.3, below=700, level=[(0, -20), (0.14, 0), (0.5, -60)], attack=0.03, gain=0, drive=4),
                layer("skin", noise("pink"), at=3.42, around=[(0, 420), (0.12, 220)], q=1.0, below=1200, attack=0.01, hold=0.02, fall=0.35, gain=-4, drive=2),
                heard="r", level="big", seconds=4.2, air=-20),
    adds="one slow plop in each round", over=2,
    listen_for="Is it a furnace that stands open and is heard from afar, low and steady? Is it told from loop.zone.tar, do you hear the plop at all, and does it come round?")

FALL = shot(
    "boss.caldera.fall", GRIND, 1.5, heard="r", level="big", rendered=5, of="boss.caldera.grind", unlined=True, reach=0.1, attack=0.01, fade=0.08, above=90, below=1500, drive=3, seeds=(2,),
    parts=[furnace("dies down", 0, 3.6, 1, (2,), reach=0.1, attack=0.02, fade=0.9, below=900)],
    added=coded("boss.caldera.fall.floes", 3.9, *slab("sinks", 0, 0, 88, 0.6), *slab("stops", 1.42, -7, 98, 0.35), *slab("settles", 2.15, -12, 110, 0.28), *slab("lies", 3.0, -16, 92, 0.3),
                *heat("goes out", 0, [(0, 0), (0.6, -5), (2.0, -12), (3.3, -25), (3.8, -60)], -6, [(0, 900), (3.3, 220)])),
    adds="the weight as it sinks, floes that stop, and the heat that goes out behind them", over=9,
    listen_for="Does the fire go out, with plates that grind to a stop and stone that settles? Against boss.caldera.erupts: is it no second explosion?")

SOUNDS = []
CUES = [ARRIVE, OPENS, SHUTS, ERUPTS, LAVA, FALL]
