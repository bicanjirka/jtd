"""The Citadel, a keep that walks: cut blocks that slide and lock, iron, a fire inside, one cloth flag. Built, never loose: every
stone of it is a block that is dragged, seated or thrown."""
from kernel import grains, layer, noise, note, sound, strike, tone
from model import bed, loop, part, shot

IRON = (1, 1.58, 2.24, 2.92, 3.6)

DRAGGED = ("TrackType: SFX. A huge block of cut stone is dragged slowly over stone, one long deep grinding scrape without a pause. Close dry "
           "recording, heavy and low.")
TREAD = ("TrackType: SFX. One single huge stone foot slams down on a paved road, a deep heavy thud and the paving cracks under it. Close dry "
         "outdoor recording, short.")
SEATED = ("TrackType: SFX. A massive cut stone block drops into its place between other blocks, one deep solid thud of stone on stone. Close "
          "dry recording, short, fast decay.")
BROKEN = ("TrackType: SFX. A castle wall is broken through, one huge heavy blow and big blocks of masonry fly out and thud onto the ground. "
          "Close dry outdoor recording, powerful, fading out.")
FIRE = ("TrackType: SFX. A large fire roars low inside a stone hearth, a deep steady breathing roar of flames that never stops. Dry "
        "recording, constant and dark.")
RUBBLE = ("TrackType: SFX. Heavy blocks of masonry settle after a wall has fallen, stones shift and slide down one after another. Close dry "
          "recording, quiet and low.")
COLLAPSE = ("TrackType: SFX. A stone tower collapses straight down upon itself, heavy masonry blocks pour down in one long deep crash. Close "
            "outdoor recording, powerful, then dying away.")
FLAG = ("TrackType: SFX. A small heavy linen flag snaps once in the wind, one soft flap of cloth. Close dry outdoor recording, short.")


def dragged(name, at, most, over, seeds, **more):
    return part(name, DRAGGED, most, at=at, over=over, rendered=5, seeds=seeds, of="boss.citadel.arrive", **more)


def tread(name, at, over, seeds, **more):
    return part(name, TREAD, 1.1, at=at, over=over, rendered=3, seeds=seeds, of="boss.citadel.tread", reach=0.03, fade=0.6, **more)


def seated(name, at, over, seeds, most=0.6, first=0.02, **more):
    return part(name, SEATED, most, at=at, over=over, rendered=3, seeds=seeds, of="boss.citadel.seated", reach=first, fade=0.6, **more)


def cloth(name, at, over, seed):
    return part(name, FLAG, 0.42, at=at, over=over, rendered=3, seeds=(seed,), of="boss.citadel.fall.flag", reach=0.04, attack=0.015, fade=0.5, above=200, below=2600)


def weight(name, at, gain=0.0, fall=0.7):
    """What a block of the keep has under it."""
    return [layer(f"{name} low", tone([(0, 118), (0.09, 56)]), at=at, attack=0.004, hold=0.05, fall=fall, gain=gain, drive=7),
            layer(f"{name} skin", noise("pink"), at=at, around=[(0, 520), (0.2, 230)], q=0.7, below=1700, attack=0.003, hold=0.02,
                  fall=fall * 0.5, gain=gain - 1, drive=3)]


def locked(name, at, gain=0.0):
    """An iron bolt that goes home as a block is seated: the shot of it and the short dull iron after it."""
    return [layer(f"{name} bolt", noise("pink"), at=at, above=500, below=2600, attack=0.002, fall=0.05, gain=gain - 3),
            layer(f"{name} iron", strike(296, IRON, hard=0.6, damp=0.7), at=at + 0.004, below=2400, attack=0.002, hold=0.01, fall=0.22,
                  gain=gain)]


def coded(name, seconds, *layers):
    return sound(name, *layers, heard="r", level="big", seconds=seconds, air=-18, drive=2)


# The blocks at the mouth of the lane fly from the first moment, so the keep's foot is what a listener hears first.
ARRIVE = shot(
    "boss.citadel.arrive", TREAD, 1.1, heard="r", level="big", rendered=3, unlined=True, of="boss.citadel.tread", reach=0.006, fade=0.6, drive=3, seeds=(2,),
    parts=[dragged("drags after it", 0.12, 1.6, -10, (3,), reach=0.1, attack=0.75, fade=0.4, below=2500), dragged("dragged on", 0.8, 1.8, -8, (1,), attack=0.35, fade=0.1, below=2500),
           tread("second tread", 2.48, -1, (3,))],
    added=coded("boss.citadel.arrive.weight", 3.5, *weight("first", 0), *weight("second", 2.5, -1), *locked("first", 0.15, -9), *locked("second", 2.65, -10),
                layer("grinds", noise("brown"), at=1.55, above=70, below=500, level=[(0, -9), (0.8, 0), (0.95, -60)], attack=0.004, gain=-15)),
    adds="the weight under both treads, a bolt that rattles home after each and the low grinding before the second", over=0,
    listen_for="Now the first tread falls as the blocks at the mouth of the lane fly, and the drag comes after it: does it go with the picture? Is it still the sound you called great?")

BULWARK = shot(
    "boss.citadel.bulwark", DRAGGED, 1.05, heard="r", level="big", rendered=5, unlined=True, reach=1.0, fade=0.15, attack=0.01, below=3000, drive=4,
    of="boss.citadel.arrive", seeds=(1, 3), order="sequence",
    parts=[seated("blow", 0, 7, (1, 3), most=0.75, first=0.004), seated("first course", 0.3, (-24, -2), (2, 1)), seated("second course", 0.64, (-24, -3.5), (2, 2)),
           seated("shut", 0.985, -2, (1, 3), most=0.7)],
    added=coded("boss.citadel.bulwark.lock", 1.7, layer("ground", noise("brown"), above=45, below=200, attack=0.004, hold=0.1, fall=0.8, gain=-7, drive=5),
                *weight("blow", 0), *locked("blow", 0, -4), *weight("shut", 1.0, -9, 0.5), *locked("shut", 1.0, -10)),
    adds="the weight and the iron of the blow, the ground that gives under it, and a lighter bolt as the wall locks", over=7,
    listen_for="Two takes in order, a parapet and a wall: is the blow there as the old ramparts burst, and does the wall build after it and close softer? Does it go with the picture now?")

BREACH = shot(
    "boss.citadel.breach", BROKEN, 1.7, heard="n", level="big", rendered=4, unlined=True, reach=0.02, fade=0.5, below=5000, drive=5, seeds=(2,),
    parts=[seated("block", 0.42, -5, (2,)), seated("another block", 0.63, -7, (3,)), tread("staggers", 1.02, -8, (2,))],
    added=coded("boss.citadel.breach.blow", 1.4, layer("crack", noise("pink"), above=450, below=[(0, 5000), (0.1, 1500)], fall=0.25, gain=2),
                *weight("blow", 0), *weight("staggers", 1.04, -8, 0.5), *locked("bolt", 0.012, -4)),
    adds="the blow, the bolts that give, and the keep's weight as it staggers", over=1,
    listen_for="Under the towers' fire: is it heard at once that the wall is through, and that you did it? Does the keep stagger after it?")

REELS = loop(
    "boss.citadel.reels", FIRE, 4.5, heard="n", level=("I", -22), cross=1, unlined=True, seeds=(3,), below=2500, tamed=(0.1, 3), drive=3,
    parts=[bed("settling", RUBBLE, 4.5, over=-2, cross=0.5, seeds=(2,), unlined=True, below=3000, tamed=(0.05, 7))],
    end=dict(prompt=DRAGGED, rendered=5, of="boss.citadel.arrive", seconds=0.7, over=-4, blend=0.2, reach=0.2, fade=0.35, seeds=(1,)),
    listen_for="Its wall is broken and it stands: do you hear a fire through a gap, and do the blocks that settle read as steps? Do you hear that you may strike now? Does its end "
               "say that the chance is over?")

LAST = shot(
    "boss.citadel.last", DRAGGED, 1.2, heard="r", level="big", rendered=5, unlined=True, reach=0.05, fade=0.1, attack=0.15, below=1400, drive=3,
    of="boss.citadel.arrive", seeds=(3,),
    parts=[dragged("thrust up", 1.2, 1.02, 7, (2,), fade=0.12, below=3200),
           part("fire", FIRE, 1.35, at=1.22, over=3, rendered=8, seeds=(3,), of="boss.citadel.reels", reach=0.3, attack=0.25, fade=0.3, below=2500),
           seated("first course", 1.5, 4, (2,)), seated("second course", 1.84, 6, (3,)), seated("shut", 2.18, 11, (1,), most=0.42)],
    added=coded("boss.citadel.last.lock", 2.6,
                layer("line", noise("pink"), around=[(0, 500), (0.55, 760), (0.6, 540), (1.15, 900)], q=1.2, below=2200,
                      level=[(0, -10), (0.5, -4), (0.57, -20), (0.64, -6), (1.14, 0), (1.2, -60)], attack=0.02, gain=-17),
                layer("ground", noise("brown"), at=1.2, above=45, below=220, attack=0.006, hold=0.1, fall=0.9, gain=-5, drive=5),
                *weight("shut", 2.2, 0, 0.4), *locked("shut", 2.2, -3)),
    adds="the line drawn on the ground, the ground that gives at 1.2 s, the weight and the bolt at 2.2 s", over=11,
    listen_for="The board stands still: is a plan drawn first, then thrust up with a fire behind it, and locked? Is the fire heard at all? Is it the largest of the three walls?")

FALL = shot(
    "boss.citadel.fall", COLLAPSE, 2.5, heard="r", level="big", rendered=5, unlined=True, reach=0.9, fade=0.55, attack=0.004, below=4500, drive=5, seeds=(2,),
    parts=[seated("last block", 1.18, 2, (1,)), *[cloth(*flap) for flap in (("flag", 2.88, -16, 1), ("flag again", 3.1, -17.5, 3), ("flag last", 3.36, -18.5, 2))]],
    added=coded("boss.citadel.fall.weight", 4.1, *weight("gives", 0, -6, 0.6), *locked("gives", 0.0, -8), *weight("down", 1.2, 0, 0.9),
                layer("dust", noise("pink"), at=1.3, around=[(0, 700), (1.0, 380), (2.7, 520)], q=0.7, below=1800,
                      level=[(0, -14), (0.35, 0), (1.1, -9), (1.6, -7), (1.95, -3), (2.25, -7), (2.8, -60)], attack=0.2, gain=-16)),
    adds="the weight as it gives and as it is down, and the dust and wind that stay to the end", over=2,
    listen_for="Does a keep come down upon itself, and is it quiet then? Is the small cloth at the end heard, and does it say what is left?")

CUES = [ARRIVE, BULWARK, BREACH, REELS, LAST, FALL]
