"""The Iron Colossus, cast to hold a crossing. Its things: cast iron, dull and thick, rivets, a bolt and a door, and a fire that is near or behind a wall."""
from kernel import arc, grains, layer, noise, note, sound, strike, tone, wander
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
GROANS = ("TrackType: SFX. Thick cast iron plates bend slowly under a huge pressure from inside, one long low groan of heavy metal that grows stronger. "
          "Close dry recording, deep, dark.")
TEARS = ("TrackType: SFX. Thick riveted iron plates are torn off by a great burst of fire from inside, one deep heavy blast and a strong roar of flames after it. "
         "Close dry recording, powerful, low.")
# The words of boss.core.runs, whose renders are taken: the fire inside him is the Core.
FLAME = ("TrackType: SFX. A bare strong flame rushes through the air like a running torch, fast fluttering fire that spits and never stops. Close dry "
         "recording, constant.")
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

def alive(name, level, gain, at=0.0, low=300, high=700, below=2600):
    """What it was built to keep in: boss.core.runs's flame, torn into flutters."""
    return layer(name, noise({63: -8, 125: -2, 250: 0, 500: 0, 1000: -4, 2000: -11, 4000: -22}), at=at, around=wander(low, high, hold=(0.04, 0.13)), q=0.7,
                 below=below, level=level, attack=0.01, gain=gain, drive=3)


D2, A2, D3 = note("D2"), note("A2"), note("D3")

# The fire once the plates are off, in seconds from there: it swells until the Core's own blow and is gone soon after it.
GROWS = [(0, -20), (0.3, -13), (0.8, -4), (1.18, 0), (1.3, -2), (1.5, -4), (1.66, -9), (1.78, -60)]

# It strains, bursts at 1.2 s and then only grows: boss.core.arrive begins at 2.45 s on the same flame and the same D, and this one goes out under it.
FREED = sound(
    "boss.colossus.emptied.freed",
    weight("heaves", at=0.0, gain=-9, low=52, fall=0.5),
    weight("heaves again", at=0.62, gain=-7, low=56, fall=0.5),
    shut_in("behind steel", [(0, -12), (0.6, -6), (1.17, 0), (1.2, -60)], -5, below=[(0, 200), (0.4, 300), (1.17, 330)]),
    layer("swells", tone([(0, D2), (0.5, D2), (1.17, A2)], "saw", voices=(-7, 6)), below=[(0, 160), (1.17, 340)], level=[(0, -20), (0.6, -9), (1.15, 0), (1.19, -60)],
          attack=0.02, gain=-3, drive=4),
    *[iron(f"rivet {i}", hz, at=at, gain=gain, fall=0.12, hard=0.6) for i, (hz, at, gain) in enumerate(
        [(270, 0.0, -5), (250, 0.3, -8), (285, 0.55, -9), (265, 0.75, -9), (310, 0.9, -8), (290, 1.01, -8), (335, 1.09, -8)])],
    alive("through the seams", [(0, 0), (0.2, 0), (0.45, -7), (1.17, -5), (1.2, -60)], -12, low=350, high=850),
    layer("sparks", grains([(0, 45), (0.7, 45), (1.15, 90), (1.3, 40), (1.8, 0)], hz=(500, 1700), fall=(0.008, 0.03), spread=12), below=2400,
          level=[(0, 0), (0.2, 0), (0.45, -7), (1.17, -7), (1.21, 0), (1.8, -60)], gain=-13),
    weight("torn", at=1.2, gain=7, low=50, fall=1.1),
    iron("torn plate", 104, at=1.2, gain=5, fall=0.5),
    layer("front", noise("pink"), at=1.2, above=110, below=[(0, 3000), (0.1, 900), (0.5, 350)], attack=0.002, hold=0.03, fall=0.4, gain=8, drive=4),
    iron("second plate", 141, at=1.47, gain=-6, fall=0.28),
    iron("third plate", 125, at=1.7, gain=-9, fall=0.28),
    alive("bare", GROWS, 4, at=1.22, low=420, high=1000),
    layer("root", tone(D2, "triangle"), at=1.22, level=GROWS, attack=0.03, gain=-3, drive=6),
    layer("white", tone(D3, "saw", voices=(-9, 8)), at=1.22, below=[(0, 500), (1.2, 1900), (1.75, 900)],
          level=GROWS, attack=0.03, gain=-2, drive=3),
    layer("fifth", tone(A2, "saw", voices=(-6, 7)), at=1.22, below=[(0, 400), (1.2, 1300), (1.75, 600)],
          level=GROWS, attack=0.03, gain=-4, drive=3),
    heard="r", level="big", seconds=3.0, air=-18, drive=3)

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
    shot("boss.colossus.emptied", FURNACE, 1.22, heard="r", level="big", rendered=9, unlined=True, reach=0.6, attack=0.9, fade=0.04, below=600, drive=4,
         of="boss.colossus.furnace", seeds=(2,), added=FREED, adds="the heaves, the rivets, the weight of the burst, and the fire on D that grows after it", over=9,
         parts=[part("groans", GROANS, 1.2, at=0.0, over=-1, rendered=4, seeds=(4,), reach=0.9, attack=0.4, fade=0.06, above=110, below=1800),
                part("tears", TEARS, 1.0, at=1.195, over=10, rendered=4, seeds=(3,), reach=0.01, fade=0.8, above=60, below=3600),
                part("plate", PLATE, 0.5, at=1.45, over=7, rendered=3, seeds=(2,), reach=0.02, fade=0.6, below=2600),
                part("another plate", PLATE, 0.5, at=1.68, over=4, rendered=3, seeds=(3,), reach=0.02, fade=0.6, below=2400, of="boss.colossus.emptied.plate"),
                part("flame", FLAME, 1.8, at=1.2, over=4, rendered=8, seeds=(3,), reach=1.4, attack=1.2, fade=0.24, above=180, below=3200, of="boss.core.runs")],
         listen_for="Meant as a living flame that breaks out of the steel round it: does the iron strain and give, rivet by rivet? With boss.core.arrive 2.45 s after it: do the "
                    "two run into each other as one event?")]
