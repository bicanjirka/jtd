"""The Long Winter, a season that walks: thick low ice, deep snow under a great weight, a huge slow breath. It never roars, and its ice is
never thin or bright: both are the player's captive yeti's."""
from kernel import STONE, arc, grains, layer, noise, note, sound, strike, tone
from model import bed, loop, part, shot

EXHALE = ("TrackType: SFX. A huge animal breathes out once, one long slow heavy breath of cold air from a very big chest, soft and airy. Close "
          "dry recording, low and dark, fading away.")
STEP = ("TrackType: SFX. One very heavy foot sinks slowly into deep snow, one deep muffled crunch of packed snow giving way under a great "
        "weight. Close dry outdoor recording, short.")
WIND = ("TrackType: SFX. A low winter wind blows over a snowfield, dry snow drifts along the ground with a soft steady hiss. Outdoor field "
        "recording, dark, continuous.")
CREAK = ("TrackType: SFX. The thick ice of a frozen lake creaks slowly under a great weight, deep low groans and dull creaks one after "
         "another. Close outdoor recording, low and dark.")
CRACK = ("TrackType: SFX. The thick ice of a large frozen lake cracks, one long deep booming crack that runs away across the lake. Outdoor "
         "field recording, low and powerful, fading into the distance.")
SNOWFALL = ("TrackType: SFX. A huge mass of snow falls from above and lands at once, one deep soft heavy whoomp of powder snow and air. "
            "Outdoor recording, powerful, low, then silence.")
BURST = ("TrackType: SFX. A huge block of thick ice bursts apart, one heavy deep crack and big dull chunks of ice fall on snow. Close dry "
         "recording, low, powerful, fast decay.")
THAW = ("TrackType: SFX. Snow melts in spring, single water drops fall into a small pool faster and faster and become a gentle trickle of "
        "water. Close outdoor recording, calm, soft.")


def exhale(name, at, most, over, seeds, **more):
    return part(name, EXHALE, most, at=at, over=over, rendered=4, seeds=seeds, of="boss.winter.exhale", above=130, **more)


def creak(name, at, most, over, seeds, **more):
    return part(name, CREAK, most, at=at, over=over, rendered=12, seeds=seeds, of="boss.winter.creak", above=90, **more)


def ice(name, at, gain=0.0, hz=note("D3"), fall=0.6):
    """Thick ice that gives: a body with no note of its own, and the drop in pitch of a crack that runs off through a whole sheet."""
    return [layer(f"{name} sheet", strike(hz, STONE, hard=0.45, damp=1.1), at=at, below=1500, attack=0.002, hold=0.01, fall=fall * 0.6, gain=gain - 2, drive=3),
            layer(f"{name} runs", tone([(0, hz * 4), (0.035, hz * 1.7), (0.12, hz), (0.4, hz * 0.75)], "triangle"), at=at, below=1300, attack=0.002,
                  hold=0.01, fall=fall, gain=gain, drive=4),
            layer(f"{name} skin", noise("pink"), at=at, above=180, below=[(0, 2600), (0.1, 700)], attack=0.002, fall=fall * 0.4, gain=gain - 1, drive=3)]


def strain(name, at, seconds, gain, level):
    """Ice under a load that slips and holds: dull knocks that nearly keep a rate as the load grows."""
    return layer(f"{name} strain", arc([(0, 13), (seconds * 0.6, 24), (seconds, 46)], hz=(130, 330), fall=(0.012, 0.035), jitter=0.45, miss=0.12, spread=9),
                 at=at, above=110, below=[(0, 700), (seconds, 1400)], level=level, attack=0.01, gain=gain, drive=3)


def snow(name, at, gain=0.0):
    """A great foot in deep snow: it goes on sinking after it is down."""
    return [layer(f"{name} weight", tone([(0, 105), (0.12, 52)]), at=at, attack=0.008, hold=0.06, fall=0.75, gain=gain, drive=7),
            layer(f"{name} packs", grains([(0, 260), (0.12, 200), (0.4, 0)], hz=(260, 1100), fall=(0.012, 0.045), spread=12, rise=0.003), at=at, below=1700,
                  attack=0.006, hold=0.08, fall=0.5, gain=gain - 2, drive=3)]


def chest(name, at, level, gain, below=190):
    """What a breath of this size moves under its air."""
    return layer(f"{name} chest", noise("brown"), at=at, above=45, below=below, level=level, attack=0.03, gain=gain, drive=5)


def coded(name, seconds, *layers, drive=2):
    return sound(name, *layers, heard="r", level="big", seconds=seconds, air=-17, drive=drive)


ARRIVE = shot(
    "boss.winter.arrive", WIND, 4.3, heard="r", level="big", rendered=12, of="boss.winter.wind", unlined=True, reach=1.6, attack=0.2, fade=0.55, above=130, below=2600,
    drive=6, seeds=(2,),
    parts=[creak("ice", 0.55, 0.95, -4, (2,), fade=0.4, below=1500), part("step", STEP, 0.36, at=1.57, over=7, rendered=3, seeds=(1,), of="boss.winter.step", reach=0.03, below=3000),
           exhale("breath", 2.3, 2.0, 1, (1,), reach=0.4, attack=0.25, fade=0.6, below=1000)],
    added=coded("boss.winter.arrive.weight", 4.4, *snow("step", 1.6), *ice("under it", 1.72, -9),
                chest("breath", 2.3, [(0, -30), (0.45, 0), (0.9, -4), (2.0, -60)], -8),
                layer("breath air", noise("pink"), at=2.2, around=[(0, 620), (0.5, 480), (1.8, 260)], q=0.8, below=1700, level=[(0, -26), (0.35, 0), (0.8, -4), (1.95, -60)],
                      attack=0.05, gain=-4, drive=2)),
    adds="the weight under the step, the ice that takes it and the chest and the air of the breath", over=6, standing={"LATE": "it swells out of nothing: the first of it is under 0.1 s"},
    listen_for="Meant as a first frost that comes over a hill, one step in deep snow, and something huge that breathes: is it a season that comes, and not an "
               "animal in a rage?")

STANDS = loop(
    "boss.winter.stands", WIND, 8.3, heard="n", level="loop", cross=1.5, unlined=True, of="boss.winter.wind", seeds=(2,), above=150, below=2600, tamed=(0.5, 0.8),
    parts=[bed("second wind", WIND, 8.3, over=0, cross=1.5, rendered=12, seeds=(1,), of="boss.winter.wind", above=150, below=2600, tamed=(0.5, 0.8), turned=4.1),
           bed("ice", CREAK, 8.3, over=-1, cross=1.0, seeds=(3,), of="boss.winter.creak", above=180, below=1100, tamed=(0.4, 1)),
           bed("more ice", CREAK, 8.3, over=-1, cross=1.0, seeds=(1,), of="boss.winter.creak", above=180, below=1100, tamed=(0.4, 1), turned=5.5)],
    listen_for="Over loop.jam and beside amb.wind: is it a winter that you stand in, wind with dry snow in it and thick ice under a weight? Does one creak come round?")

INHALES = sound(
    "boss.winter.inhales",
    # The fuller the chest, the deeper the air sounds: so its colour sinks as it swells, where a plate that is drawn along another climbs.
    layer("air", noise("pink"), around=[(0, 1150), (0.4, 800), (1.0, 400), (1.2, 380)], q=0.7, below=2600, level=[(0, -13), (0.3, -4), (0.5, -7), (1.0, 0), (1.2, 0)], gain=0, drive=2),
    chest("draws", 0, [(0, -34), (0.4, -16), (1.0, 0), (1.2, 0)], 2, below=[(0, 110), (1.2, 210)]),
    layer("throat", grains([(0, 16), (1.0, 34), (1.2, 34)], hz=(170, 430), fall=(0.02, 0.06), spread=10, rise=0.006), below=800,
          level=[(0, -24), (1.0, 0), (1.2, 0)], gain=-9, drive=3),
    layer("snow", grains([(0, 150), (0.4, 170), (1.2, 40)], hz=(700, 1900), fall=(0.008, 0.02), spread=12), below=2400, level=[(0, -8), (0.3, 0), (1.2, -8)], gain=-10),
    strain("cold", 0, 1.2, -9, [(0, -16), (1.0, 0), (1.2, 0)]),
    heard="f", level="few", loop=1.2, air=None, drive=3,
    standing={name: "a wind-up: it rises through its whole length and is cut before it could come round"
              for name in ("SEAM CLICK", "SEAM CHANGE", "SEAM HOLE", "PULSE", "LOUDER")},
    listen_for="With boss.winter.breath right after it: do you know that a breath is coming? Beside boss.talos.raises: is this one a breath, and the other sliding bronze?")

BREATH = shot(
    "boss.winter.breath", EXHALE, 1.75, heard="f", level="signal", rendered=4, of="boss.winter.exhale", unlined=True, reach=0.1, attack=0.03, fade=0.6, above=190, below=1000,
    drive=3, seeds=(1, 2),
    added=coded("boss.winter.breath.chest", 1.7,
                layer("let go", noise("pink"), around=[(0, 520), (0.3, 380), (1.4, 200)], q=0.8, below=2000, level=[(0, -3), (0.1, 0), (0.5, -7), (1.5, -60)], attack=0.03, gain=0, drive=2),
                chest("push", 0, [(0, -4), (0.12, 0), (0.6, -8), (1.5, -60)], 0),
                layer("frost", grains([(0, 60), (0.4, 90), (1.2, 10)], hz=(420, 1300), fall=(0.01, 0.03), spread=14), at=0.15, below=1700, fall=1.4, gain=-13)),
    adds="the push of a big chest and frost that ticks after it", over=2, standing={"LOUD": "its row sets the level of a signal", "LONG": "its row gives it this length"},
    listen_for="Heard every 8 seconds: is it one long cold breath from a very big chest, with no roar in it? Do you notice that there are only two of them?")

DEEPENS = shot(
    "boss.winter.deepens", CRACK, 2.35, heard="r", level="big", rendered=5, of="boss.winter.crack", unlined=True, reach=0.02, fade=0.6, above=60, below=3000, drive=4, seeds=(2,),
    added=coded("boss.winter.deepens.sheet", 2.3, *ice("near", 0, 0, note("D3"), 0.8), *ice("on", 0.27, -6, note("A2"), 0.7), *ice("further", 0.62, -12, note("D3"), 0.6),
                layer("far", tone([(0, note("D3")), (1.4, note("D2"))], "triangle"), at=0.7, level=[(0, -20), (0.2, 0), (1.5, -60)], below=500, gain=-11, drive=4)),
    adds="the body of the sheet where it gives, three times and ever further off", over=0,
    listen_for="Under the towers' fire: is it the ice of a whole lake that takes the strain, one crack that travels, or several? Is it told from tw.shatter, thin ice?")

WHITEOUT = shot(
    "boss.winter.whiteout", WIND, 1.19, heard="r", level="big", rendered=12, of="boss.winter.wind", unlined=True, reach=0.9, attack=1.1, fade=0.03, above=130, below=3000, drive=3,
    seeds=(3,), parts=[part("falls", SNOWFALL, 1.25, at=1.18, over=9, rendered=4, seeds=(3,), of="boss.winter.snowfall", reach=0.03, fade=0.6, below=3500)],
    added=coded("boss.winter.whiteout.front", 2.5,
                layer("sucked in", noise("pink"), around=[(0, 230), (1.17, 900)], q=0.9, below=2600, level=[(0, -22), (0.6, -9), (1.14, 0), (1.18, -60)], attack=0.03, gain=-12),
                layer("snow in", grains([(0, 30), (1.1, 320), (1.17, 0)], hz=(600, 1800), fall=(0.008, 0.02), spread=12), below=2400, level=[(0, -20), (1.12, 0), (1.18, -60)], gain=-17),
                layer("front", noise({63: -2, 125: 0, 250: 0, 500: -3, 1000: -9, 2000: -17, 4000: -28}), at=1.2, below=[(0, 2600), (0.5, 400)], attack=0.006, hold=0.1, fall=0.95, gain=0, drive=4),
                layer("low", tone([(0, 110), (0.12, 50)]), at=1.2, attack=0.006, hold=0.1, fall=0.8, gain=-3, drive=7)),
    adds="the snow that is sucked in, and the front of the wind as it falls", over=9, standing={"LATE": "it swells out of nothing: the first of it is under 0.1 s"},
    listen_for="The board stands still: is the snow drawn in, and does the wind then fall on everything at once and lie dead still? Beside boss.regrowth.outbreak and boss.pilgrim.last: is it wind and snow? Beside sp.whiteout.roar: is it the "
               "greater storm, with no voice in it?")

def drop(i, at):
    """One drop of melt water: a round blip that rises, at one of five heights."""
    hz = (620, 880, 540, 1010, 740)[i % 5]
    return layer(f"drop {i + 1}", tone([(0, hz), (0.06, hz * 1.22)]), at=at, attack=0.004, hold=0.012, fall=0.08, gain=-8 - (i * 7 % 5))


# Single drops at first, each sooner after the last, until they run together.
QUICKER = [round(1.86 + 4.2 * (1 - 0.9 ** i), 3) for i in range(18)]

FALL = shot(
    "boss.winter.fall", CREAK, 1.19, heard="r", level="big", rendered=12, of="boss.winter.creak", unlined=True, reach=0.6, attack=0.02, fade=0.05, above=90, below=1800, drive=6, seeds=(3,),
    parts=[part("bursts", BURST, 1.2, at=1.18, over=6, rendered=3, seeds=(1,), of="boss.winter.burst", reach=0.02, below=3500),
           part("thaw", THAW, 3.0, at=3.0, over=-4, rendered=6, seeds=(3,), of="boss.winter.thaw", slow=2, reach=1.0, attack=1.1, fade=0.35, below=2600)],
    added=coded("boss.winter.fall.spring", 5.9,
                strain("freezes", 0, 1.18, -8, [(0, -10), (1.1, 0), (1.18, -60)]), *ice("gives", 0, -10, note("A2"), 0.5),
                *ice("bursts", 1.2, 0, note("D3"), 0.8), layer("low", tone([(0, 125), (0.1, 55)]), at=1.2, attack=0.004, hold=0.08, fall=0.8, gain=-2, drive=7),
                *[drop(i, at) for i, at in enumerate(QUICKER)],
                layer("ground", grains([(0, 3), (0.8, 8), (2.0, 7), (3.2, 0)], hz=(190, 620), fall=(0.06, 0.16), spread=8, rise=0.05), at=2.2, below=1100, attack=0.1, hold=2.0,
                      fall=1.5, gain=-13, drive=2)),
    adds="the ice that closes and strains, the body of its burst, drops that quicken, and small soft stirrings in wet ground from 2.2 s", over=6,
    listen_for="It freezes solid and bursts, and then: is the thaw heard, drops that become a trickle, and small things that push up through wet ground? Is it relief?")

SOUNDS = [INHALES]
CUES = [ARRIVE, STANDS, BREATH, DEEPENS, WHITEOUT, FALL]
