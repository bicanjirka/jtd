"""The Iron Colossus, cast to hold a crossing. Its things: cast iron, dull and thick, rivets, a bolt and a door, and a fire that is near or behind a wall."""
from kernel import arc, grains, layer, noise, sound, strike, tone
from model import bed, loop, part, shot

IRON = (1, 1.37, 1.79, 2.23, 2.91, 3.67, 4.7, 6.1)

BEHIND = ("TrackType: SFX. A big fire mutters inside a closed cast iron furnace, a low muffled rumble behind thick metal walls. Close dry recording, "
          "dark, steady.")
STEP = ("TrackType: SFX. One single step of a giant cast iron foot coming down on a stone road, a deep dull heavy iron thud, and stone cracking under "
        "it. Close dry outdoor recording, short, fast decay.")
DOOR = ("TrackType: SFX. A heavy iron bolt is drawn back with a clunk and a big cast iron furnace door swings open on its hinge. Close dry recording, "
        "low, short.")
INHALE = ("TrackType: SFX. A furnace fire flares up as air rushes in, one deep soft whoomp and then a strong roar of flames. Close dry recording, "
          "powerful, low.")
FURNACE = ("TrackType: SFX. A big furnace roars with its door wide open, a strong deep steady roar of fire with a low flutter. Close dry recording, "
           "constant, powerful.")
SLAM = ("TrackType: SFX. A heavy cast iron furnace door slams shut, one dull thick iron clunk and the latch drops. Close dry recording, short, very "
        "fast decay.")
GUTTERS = ("TrackType: SFX. A furnace fire gutters and dies, the roar breaks up into a few weak low gasps of flame and goes out. Close dry recording, "
           "dark.")
PLATE = ("TrackType: SFX. One thick cast iron plate drops onto a stone floor, a single dull heavy clank. Close dry recording, short, very fast decay.")


def iron(name, hz, at=0.0, gain=0.0, fall=0.35, hard=0.5, **shape):
    """Thick cast iron: struck, it answers dull and short, and in no key."""
    return layer(name, strike(hz, IRON, hard=hard, damp=1.5), at=at, attack=0.002, hold=0.01, fall=fall, below=2400, gain=gain, drive=4, **shape)


def weight(name, at=0.0, gain=0.0, low=58, fall=0.8):
    """What stands behind every blow of it: tons that come down."""
    return layer(name, tone([(0, low * 2.1), (0.08, low), (0.8, low * 0.9)]), at=at, attack=0.004, hold=0.07, fall=fall, gain=gain, drive=7)


def shut_in(name, level, gain, at=0.0, below=260):
    """Its fire behind the wall."""
    return layer(name, noise("brown"), at=at, above=70, below=below, level=level, attack=0.02, gain=gain, drive=5)


FOOT = sound(
    "boss.colossus.arrive.foot",
    layer("lifts", arc([(0, 16), (1.1, 34)], hz=(160, 420), fall=(0.012, 0.03), jitter=0.35, miss=0.05, spread=8), at=0.15, above=140, below=900,
          level=[(0, -20), (0.85, 0), (1.05, -8), (1.12, -60)], gain=-6, drive=3),
    shut_in("mutters", [(0, -14), (0.9, -5), (2.2, -4), (3.7, -60)], -9, below=420),
    weight("step", at=1.29, gain=3, low=54, fall=1.3),
    iron("plate", 118, at=1.29, gain=0, fall=0.5),
    layer("road", noise("pink"), at=1.29, above=60, below=[(0, 2000), (0.12, 500), (0.6, 220)], attack=0.003, hold=0.05, fall=0.7, gain=2, drive=4),
    layer("gives", grains([(0, 50), (0.3, 22), (0.9, 3), (1.0, 0)], hz=(280, 1300), fall=(0.015, 0.07), spread=15), at=1.33, below=2000, fall=3, gain=-7),
    *[iron(f"rivet {i}", hz, at=at, gain=gain, fall=0.13, hard=0.6) for i, (hz, at, gain) in enumerate(
        [(340, 1.47, -10), (290, 1.58, -12), (375, 1.74, -13), (315, 1.98, -16)])],
    heard="r", level="big", seconds=3.9, air=-18, drive=3)

DRAWN = sound(
    "boss.colossus.opens.drawn",
    iron("bolt", 230, at=0.0, gain=-4, fall=0.16),
    iron("bolt home", 165, at=0.13, gain=-2, fall=0.2),
    layer("swings", arc([(0, 30), (0.3, 55)], hz=(180, 420), fall=(0.01, 0.025), jitter=0.3, miss=0.05, spread=7), at=0.17, above=150, below=950,
          level=[(0, -12), (0.2, 0), (0.32, -60)], gain=-8, drive=3),
    weight("against its stop", at=0.45, gain=0, low=70, fall=0.35),
    iron("stop", 140, at=0.45, gain=-3, fall=0.24),
    layer("inhales", noise("pink"), at=0.3, around=[(0, 260), (0.2, 520), (0.9, 330)], q=0.7, below=1800, level=[(0, -20), (0.2, 0), (0.55, -5), (1.0, -60)],
          attack=0.02, gain=0, drive=4),
    heard="n", level="signal", seconds=1.35, air=-20, drive=3)

SHUT = sound(
    "boss.colossus.slams.shut",
    weight("door", at=0.25, gain=2, low=66, fall=0.5),
    iron("iron", 132, at=0.25, gain=2, fall=0.3, hard=0.55),
    layer("front", noise("pink"), at=0.25, above=180, below=[(0, 2600), (0.06, 900)], attack=0.0015, hold=0.01, fall=0.14, gain=1, drive=4),
    iron("latch", 260, at=0.37, gain=-8, fall=0.1),
    shut_in("behind", [(0, -4), (0.1, 0), (0.6, -60)], -9, at=0.3),
    heard="n", level="signal", seconds=0.95, air=-20, drive=3)

ARMOUR = sound(
    "boss.colossus.emptied.armour",
    shut_in("goes out", [(0, 0), (0.3, -3), (0.45, -14), (0.6, -4), (0.85, -18), (0.95, -9), (1.15, -60)], -4, below=420),
    weight("first", at=1.2, gain=2, low=62, fall=0.5),
    iron("first plate", 125, at=1.2, gain=1, fall=0.32),
    layer("front", noise("pink"), at=1.2, above=150, below=[(0, 2400), (0.08, 700)], attack=0.002, hold=0.015, fall=0.2, gain=0, drive=4),
    iron("second plate", 158, at=1.46, gain=-3, fall=0.26),
    weight("second", at=1.46, gain=-3, low=70, fall=0.3),
    iron("third plate", 141, at=1.68, gain=-5, fall=0.26),
    iron("last plate", 187, at=1.97, gain=-7, fall=0.22),
    layer("hollow", noise("pink"), at=1.24, around=190, q=5, attack=0.03, hold=0.2, fall=1.0, gain=-5),
    heard="r", level="big", seconds=2.4, air=-18, drive=3)

CUES = [
    shot("boss.colossus.arrive", BEHIND, 3.8, heard="r", level="big", rendered=5, unlined=True, reach=3.4, attack=0.5, fade=0.4, below=900, drive=7, seeds=(1,),
         added=FOOT, adds="the lift, the weight of the step and rivets that answer", over=8,
         parts=[part("step", STEP, 0.44, at=1.275, over=7, rendered=3, seeds=(1,), reach=0.02, fade=0.6, below=3000)],
         listen_for="Meant as something cast that puts its foot down at 1.3 s, with a furnace behind a shut door: is it iron, dull and thick? Beside "
                    "boss.talos.arrive: is it told from bronze?"),
    shot("boss.colossus.opens", DOOR, 0.9, heard="n", level="signal", rendered=3, unlined=True, reach=0.03, fade=0.5, below=3200, drive=4, seeds=(2,),
         added=DRAWN, adds="the bolt, the door against its stop and the breath of the fire", over=1,
         parts=[part("inhales", INHALE, 1.0, at=0.3, over=1, rendered=3, seeds=(2,), reach=0.2, fade=0.6, attack=0.05, below=2400)],
         listen_for="Meant as a bolt, a door and a fire that draws breath: does it say strike now? Is the door open by half a second?"),
    loop("boss.colossus.furnace", FURNACE, 5.1, heard="n", level=("I", -22), cross=1, unlined=True, seeds=(2,), above=130, below=3000, tamed=(0.1, 2),
         parts=[bed("second roar", FURNACE, 5.1, over=0, cross=1, seeds=(3,), of="boss.colossus.furnace", above=130, below=3000, tamed=(0.1, 2), turned=2.5)],
         listen_for="Meant as a look right into an open furnace: is it steady enough for 8 seconds, or does it breathe? Beside tw.scorcher.flame and "
                    "boss.caldera.lava: is it neither a jet nor lava?"),
    shot("boss.colossus.slams", FURNACE, 0.4, heard="n", level="signal", rendered=9, unlined=True, reach=0.24, attack=0.04, fade=0.35, below=2200, drive=4,
         seeds=(1,), of="boss.colossus.furnace", added=SHUT, adds="the weight of the door, and the fire behind it", over=3,
         parts=[part("slam", SLAM, 0.7, at=0.24, over=2, rendered=3, seeds=(2,), reach=0.02, fade=0.6, below=3200)],
         listen_for="Meant as iron on iron at 0.25 s, with the roar cut off behind it: is it heard to be shut off, or gone before the door closes? Is there a ring in the iron?"),
    shot("boss.colossus.emptied", GUTTERS, 1.3, heard="r", level="big", rendered=3, unlined=True, reach=0.4, attack=0.03, fade=0.35, below=1800, drive=4,
         seeds=(1,), added=ARMOUR, adds="the last of the fire, and the weight of the plates", over=5,
         parts=[part("plate", PLATE, 0.6, at=1.18, over=4, rendered=3, seeds=(1,), reach=0.02, fade=0.6, below=3200),
                part("second plate", PLATE, 0.5, at=1.44, over=1, rendered=3, seeds=(2,), reach=0.02, fade=0.6, below=2800, of="boss.colossus.emptied.plate"),
                part("third plate", PLATE, 0.5, at=1.66, over=-1, rendered=3, seeds=(3,), reach=0.02, fade=0.6, below=2600, of="boss.colossus.emptied.plate"),
                part("last plate", PLATE, 0.24, at=1.95, over=-4, rendered=3, seeds=(1,), reach=0.02, fade=0.6, below=2200, of="boss.colossus.emptied.plate")],
         listen_for="Meant as a fire that goes out and plates that drop off one by one: does an empty suit of armour stand there at the end? It must not promise "
                    "a victory: does it?")]
