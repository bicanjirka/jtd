"""The Landslide, eight golems that sleep as one mountain: cold deep stone, earth, roots, pebbles, pines and small lamps. Nothing in it is hot
and nothing is cut; whatever comes loose lies down again."""
from kernel import STONE, arc, grains, layer, noise, note, sound, strike, tone
from model import part, shot

HILL = ("TrackType: SFX. A whole hillside shifts slowly, deep heavy earth and rock slide a little way with a long low rumble, then come to rest. "
        "Outdoor field recording, low and dark.")
PEBBLES = ("TrackType: SFX. Pebbles and loose earth trickle down a slope, small stones roll and tick against roots and come to rest. Close dry "
           "outdoor recording, soft.")
BEDROCK = ("TrackType: SFX. A mountain of solid rock splits apart, one long tearing crack through thick bedrock. Outdoor recording, powerful, "
           "deep, dry.")
SLIDE = ("TrackType: SFX. A landslide, a mass of boulders and earth roars down a slope and comes to a stop. Outdoor field recording, deep, "
         "powerful.")
LANDS = ("TrackType: SFX. One enormous boulder drops onto soft earth, one deep dull heavy thud. Close dry outdoor recording, short.")
SPLITS = ("TrackType: SFX. One big cold boulder splits in two, one dry heavy crack of stone. Close dry recording, short, fast decay.")
CAIRN = ("TrackType: SFX. A hand sets a few rounded stones one upon another, soft small clacks of stone on stone with pauses. Close dry "
         "recording, quiet.")
PINES = ("TrackType: SFX. A gentle wind moves through a forest of tall pine trees, one soft broad sigh of needles that slowly rises and fades. "
         "Outdoor field recording, calm, quiet night.")
D3, A3, D4, A4, D5 = (note(name) for name in ("D3", "A3", "D4", "A4", "D5"))


def hill(name, at, most, over, seeds, **more):
    return part(name, HILL, most, at=at, over=over, rendered=6, seeds=seeds, of="boss.landslide.hill", **more)


def pebbles(name, at, most, over, seeds, **more):
    return part(name, PEBBLES, most, at=at, over=over, rendered=4, seeds=seeds, of="boss.landslide.pebbles", slow=2, **more)


def lands(name, at, over, seeds, most=0.8, **more):
    return part(name, LANDS, most, at=at, over=over, rendered=3, seeds=seeds, of="boss.landslide.lands", reach=0.02, fade=0.6, **more)


def boulder(name, at, gain=0.0, size=1.0):
    """A boulder that lies down on earth. `size` 1 is a half of the mountain, 0.3 a small one."""
    return [layer(f"{name} earth", noise("brown"), at=at, above=45, below=260 / size ** 0.4, attack=0.006, hold=0.05 * size, fall=0.3 + 0.5 * size, gain=gain - 1, drive=6),
            layer(f"{name} stone", strike(132 / size ** 0.45, STONE, hard=0.32, damp=1.3), at=at, below=1200, attack=0.003, hold=0.015, fall=0.2 + 0.25 * size, gain=gain - 3, drive=3),
            layer(f"{name} weight", tone([(0, 98 / size ** 0.3), (0.1, 47 / size ** 0.3)]), at=at, attack=0.006, hold=0.05, fall=0.3 + 0.5 * size, gain=gain, drive=7)]


def rubs(name, at, seconds, gain, level):
    """Boulders that lean on each other, with a root drawn tight between them: a creak too slow and too low for a hinge."""
    return layer(f"{name} rubs", arc([(0, 11), (seconds * 0.7, 21), (seconds, 34)], hz=(170, 420), fall=(0.014, 0.04), jitter=0.55, miss=0.15, spread=10), at=at,
                 above=130, below=1300, level=level, attack=0.02, gain=gain, drive=3)


def clack(name, at, gain=0.0, hz=310):
    """One small rounded stone set on another."""
    return [layer(f"{name} clack", strike(hz, STONE, hard=0.5, damp=1.1), at=at, below=2300, attack=0.0015, fall=0.11, gain=gain),
            layer(f"{name} under", tone([(0, hz * 0.62), (0.04, hz * 0.4)]), at=at + 0.002, attack=0.003, hold=0.008, fall=0.13, gain=gain - 4, drive=4)]


def lamp(name, at, hz=D4, gain=0.0, fall=1.0):
    """A small lamp that is lit: a breath of flame, and a warm light that comes after it."""
    return [layer(f"{name} takes", noise("pink"), at=at, around=[(0, 340), (0.12, 560), (0.3, 380)], q=0.9, below=1500, attack=0.03, hold=0.02, fall=0.24, gain=gain - 8),
            layer(f"{name} light", tone(hz, "triangle"), at=at + 0.02, below=1500, attack=0.07, hold=0.06, fall=fall, gain=gain)]


def coded(name, seconds, *layers, drive=2, level="big"):
    return sound(name, *layers, heard="r", level=level, seconds=seconds, air=-17, drive=drive)


ARRIVE = shot(
    "boss.landslide.arrive", LANDS, 1.1, heard="r", level="big", rendered=3, of="boss.landslide.lands", unlined=True, reach=0.008, fade=0.6, below=1800, drive=3, seeds=(3,),
    parts=[hill("hillside", 0.02, 2.6, -2, (2,), reach=1.8, attack=0.8, fade=0.4, above=120, below=2400), pebbles("runs down", 0.5, 1.6, -5, (1,), attack=0.2, below=2800),
           pebbles("runs out", 1.7, 2.2, -10, (3,), reach=0.3, attack=0.08, fade=0.5, below=2800)],
    added=coded("boss.landslide.arrive.settles", 3.9, rubs("roots", 0.0, 1.75, -9, [(0, -9), (1.6, 0), (1.75, -60)]), *boulder("settles", 0, 0, 1.0),
                layer("gives", noise("pink"), above=220, below=[(0, 1300), (0.12, 500)], attack=0.004, hold=0.03, fall=0.3, gain=2, drive=4),
                rubs("sleeps on", 1.9, 1.1, -16, [(0, -10), (0.3, 0), (1.1, -60)])),
    adds="roots that are drawn tight, the weight of the blow and the stone that is heard in it on small speakers", over=2,
    listen_for="The slope now gives as the stones are thrown, and the hillside, roots and pebbles run down after it until they settle. Does it go with the picture? Is it still a hill that was no hill?")

SUNDER = shot(
    "boss.landslide.sunder", HILL, 1.19, heard="r", level="big", rendered=6, of="boss.landslide.hill", unlined=True, reach=0.9, attack=0.9, fade=0.03, above=60, below=2000, drive=6, seeds=(3,),
    parts=[part("splits", BEDROCK, 1.2, at=1.18, over=9, rendered=4, seeds=(1,), of="boss.landslide.bedrock", reach=0.02, fade=0.6, below=4500),
           part("slides", SLIDE, 1.9, at=1.32, over=3, rendered=5, seeds=(2,), of="boss.landslide.slide", reach=0.5, attack=0.12, fade=0.5, below=2600),
           lands("one half", 1.97, 9, (3,), most=1.0, below=2400), lands("the other", 2.16, 3, (2,), most=1.0, below=2400),
           pebbles("after it", 2.5, 0.6, -12, (2,), attack=0.1, fade=0.6, below=2600)],
    added=coded("boss.landslide.sunder.halves", 3.7, rubs("lifts", 0, 1.18, -9, [(0, -14), (1.1, 0), (1.18, -60)]), *boulder("knocks", 0.03, -14, 0.4), *boulder("knocks on", 0.7, -13, 0.4),
                layer("tears", grains([(0, 90), (0.12, 150), (0.5, 30), (0.8, 0)], hz=(160, 1100), fall=(0.03, 0.16), spread=14, rise=0.003), at=1.2, below=[(0, 3500), (0.6, 800)], fall=1.2,
                      gain=1, drive=3),
                layer("low", tone([(0, 110), (0.1, 50)]), at=1.2, attack=0.004, hold=0.08, fall=0.7, gain=-2, drive=7),
                *boulder("one half", 2.0, 0, 1.1), *boulder("the other", 2.18, -6, 0.8)),
    adds="stones that creak as they lift, the tear itself, and the weight of the two halves", over=8,
    listen_for="The board stands still: does a mountain come apart, slide, and do two great weights land? Do you know that there are two of them now?")

BREAKS = shot(
    "boss.landslide.breaks", SPLITS, 0.4, heard="n", level="signal", rendered=3, of="boss.landslide.splits", unlined=True, reach=0.012, fade=0.5, below=3000, drive=4, seeds=(1, 2, 3),
    parts=[lands("half", 0.53, -4, (1, 2, 3), most=0.6, below=2000), lands("half too", (0.64, 0.66, 0.62), -6, (2, 3, 1), most=0.6, below=2000)],
    added=coded("boss.landslide.breaks.halves", 1.25,
                layer("tears", grains([(0, 110), (0.05, 140), (0.25, 20), (0.35, 0)], hz=(240, 1300), fall=(0.02, 0.09), spread=12, rise=0.002), below=[(0, 3500), (0.3, 1000)], fall=0.5, gain=0, drive=3),
                *boulder("body", 0, -3, 0.45), *boulder("half", 0.55, -3, 0.5), *boulder("half too", 0.66, -5, 0.42)),
    adds="the tear, and the weight of the boulder and of both its halves", over=0,
    listen_for="Under the towers' fire: does one boulder split, and do two halves drop? Does it say more of them, and not that one has died?")

CAIRNED = shot(
    "boss.landslide.cairn", CAIRN, 0.35, heard="n", level="few", rendered=4, of="boss.landslide.cairn", unlined=True, reach=0.02, attack=0.004, fade=0.7, slow=2, below=2600, drive=6, seeds=(1, 3),
    parts=[part("second stone", CAIRN, 0.3, at=(0.28, 0.24), over=(-1, 0), rendered=4, seeds=(2, 1), of="boss.landslide.cairn", reach=0.01, fade=0.6, slow=2, below=2600),
           part("third stone", CAIRN, 0.3, at=(0.53, 0.55), over=(-3, -4), rendered=4, seeds=(3, 2), of="boss.landslide.cairn", reach=0.01, fade=0.6, slow=2, below=2300)],
    added=coded("boss.landslide.cairn.lamp", 1.58, *clack("first", 0.0, -5, 270), *lamp("its lamp", 0.8, D4, -6, 0.65)),
    adds="the weight of the first stone, and a lamp lit at 0.8 s", over=0,
    listen_for="Seven times in a fight, after boss.landslide.breaks: does it say that this one stays down? Are a few stones set down by hand, and is the lamp a small light or a signal? Is it quiet enough "
               "to be a grave?")

EIGHT = ((2.45, D4), (2.72, A4), (2.93, A3), (3.24, D5), (3.42, D4), (3.74, A4), (4.02, D5), (4.36, A4))

FALL = shot(
    "boss.landslide.fall", SLIDE, 1.79, heard="r", level="big", rendered=5, of="boss.landslide.slide", unlined=True, reach=1.5, attack=1.3, fade=0.05, below=1000, drive=3, seeds=(1,),
    parts=[pebbles("roll home", 0.05, 1.6, -4, (1,), reach=0.6, attack=0.1, fade=0.1, below=2600),
           part("pines", PINES, 4.0, at=1.9, over=-3, rendered=7, seeds=(1,), of="boss.landslide.pines", reach=0.9, attack=0.5, fade=0.5, below=3000)],
    added=coded("boss.landslide.fall.stars", 5.95,
                *[part for i, (at, gain) in enumerate(((0.05, -14), (0.42, -13), (0.75, -12), (1.03, -11), (1.25, -11), (1.42, -10), (1.55, -9), (1.66, -9)))
                  for part in clack(f"home {i + 1}", at, gain, (300, 255, 340, 275, 320, 245, 290, 230)[i])],
                # Light, and no blast: it opens wide, with the mountain's own weight under it once more.
                layer("bursts", noise("pink"), at=1.8, around=[(0, 380), (0.2, 900), (1.2, 420)], q=0.6, below=2600, attack=0.008, hold=0.08, fall=1.2, gain=0, drive=2),
                *boulder("stands", 1.8, -1, 1.1),
                layer("light", tone(D3, "triangle"), at=1.81, below=900, attack=0.05, hold=0.3, fall=2.6, gain=-7),
                layer("wide", tone(A3, "triangle"), at=1.81, below=1100, attack=0.08, hold=0.3, fall=2.4, gain=-8),
                layer("high", tone(D4, "triangle"), at=1.83, below=1300, attack=0.12, hold=0.2, fall=2.0, gain=-11),
                *[part for i, (at, hz) in enumerate(EIGHT) for part in lamp(f"star {i + 1}", at, hz, -15 - i * 0.4 - (hz == D5) * 2, 1.3)]),
    adds="the eight that click home, the light that opens at 1.8 s, and eight small lamps", over=8,
    standing={"LATE": "it swells out of nothing: the first of it is under 0.1 s"},
    listen_for="All eight lie down together, and then there is a forest and stars: is it mourning and not a triumph? How many lights do you hear? Is the wind in pines heard, with no rubble "
               "after the burst?")

SOUNDS = []
CUES = [ARRIVE, SUNDER, BREAKS, CAIRNED, FALL]
