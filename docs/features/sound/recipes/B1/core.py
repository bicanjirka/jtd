"""The Molten Core, the Colossus's burning heart. Its things: a naked white flame, heavy drops of metal, crust that cools and ticks."""
from kernel import grains, layer, noise, note, sound, strike, tone, wander
from model import bed, loop, part, shot

SPLITS = ("TrackType: SFX. Thick cast iron armour bursts open from inside, one hard heavy dull metal crack, broken plates thrown out onto stone. Close "
          "dry recording, powerful, fast decay.")
FLAME = ("TrackType: SFX. A bare strong flame rushes through the air like a running torch, fast fluttering fire that spits and never stops. Close dry "
         "recording, constant.")
GOUT = ("TrackType: SFX. A heavy gout of molten metal is thrown onto stone, one thick wet splat, then it hisses and spits. Close dry recording, low, "
        "short, fast decay.")
BURSTS = ("TrackType: SFX. A great mass of molten metal bursts apart, one deep heavy blast of fire, then many heavy drops rain down and splatter on stone. "
          "Close dry recording, powerful.")
COOLS = ("TrackType: SFX. Hot metal cools on stone, a soft low hiss slowly fades while the crust cracks with small dull ticks. Close dry recording, "
         "quiet.")


# The words of loop.zone.fire, whose renders are taken for the spitting: the flame's own words gave the rush of it alone.
SPITS = ("TrackType: SFX. A small campfire burns steadily on the ground, many soft even crackles over a gentle flutter of flames. Close "
         "dry outdoor recording, constant.")


def naked(name, level, gain, at=0.0, low=350, high=750, **shape):
    """The flame itself, with nothing round it: air torn into flutters."""
    return layer(name, noise({63: -10, 125: -4, 250: 0, 500: 0, 1000: -4, 2000: -11, 4000: -22}), at=at, around=wander(low, high, hold=(0.03, 0.11)), q=0.7,
                 level=level, gain=gain, drive=3, **shape)


def drop(name, at, gain, hz=150):
    """One heavy drop of metal: it lands thick and spits once."""
    return [layer(name, tone([(0, hz * 1.9), (0.05, hz)]), at=at, attack=0.003, hold=0.01, fall=0.16, gain=gain, drive=5),
            layer(f"{name} spits", noise("pink"), at=at, around=[(0, 1100), (0.12, 500)], q=0.8, below=2400, attack=0.002, fall=0.13, gain=gain - 4, drive=2)]


def spark(name, at, over, *takes):
    """A small drop of the same metal that sets off by itself: the gout's own renders, cut to their first blow."""
    return part(name, GOUT, 0.13, at=at, over=over, rendered=3, seeds=takes, reach=0.01, fade=0.8, of="boss.core.embers", above=220, below=2600)


def crust(name, level, gain, at=0.0, rate=7):
    """Slag that ticks as it cools."""
    return layer(name, grains(rate, hz=(420, 1300), fall=(0.008, 0.028), spread=12), at=at, below=2200, level=level, gain=gain)


OUT = sound(
    "boss.core.arrive.out",
    layer("splits", noise("pink"), above=200, below=[(0, 3800), (0.1, 1200)], attack=0.002, hold=0.02, fall=0.28, gain=1, drive=4),
    layer("shell", strike(122, (1, 1.37, 1.79, 2.23, 2.91, 3.67), hard=0.5, damp=1.4), attack=0.002, hold=0.01, fall=0.4, below=2200, gain=-1, drive=4),
    layer("low", tone([(0, 125), (0.09, 60)]), attack=0.004, hold=0.08, fall=0.8, gain=2, drive=6),
    layer("white", tone([(0, note("D3")), (0.6, note("D3")), (1.7, note("F3")), (2.5, note("F3"))], "saw", voices=(-9, 8)), at=0.12,
          below=[(0, 300), (1.4, 1300), (2.4, 500)], level=[(0, -24), (0.5, -8), (1.5, 0), (1.8, -4), (2.4, -60)], attack=0.02, gain=-6, drive=3),
    naked("alive", [(0, -18), (0.25, -4), (1.4, 0), (1.8, -5), (2.42, -60)], -2, at=0.1),
    heard="r", level="big", seconds=2.55, air=-19, drive=3)

THROWN = sound(
    "boss.core.embers.thrown",
    *drop("gout", 0.0, 0, hz=120),
    layer("hiss", noise("pink"), at=0.02, above=350, below=[(0, 2200), (0.5, 900)], attack=0.02, fall=0.6, gain=-15),
    heard="n", level="few", seconds=0.85, air=-22, drive=3)

# What tells it from every other fire that burns on: it is torn as it runs, in gusts of no length.
TORN = sound(
    "boss.core.runs.torn",
    layer("torn", noise({63: -10, 125: -4, 250: 0, 500: 0, 1000: -4, 2000: -11, 4000: -22}), around=wander(420, 1050, hold=(0.05, 0.16), name="gust"), q=0.8,
          above=250, level=wander(-20, 0, hold=(0.05, 0.16), name="gust"), gain=0, drive=2),
    heard="r", level="loop", loop=4.9, air=None)

DRAWN = sound(
    "boss.core.fall.drawn",
    naked("draws in", [(0, -8), (1.0, -5), (1.7, 0), (1.77, -60)], -4, low=300, high=900, attack=0.02),
    layer("light", tone([(0, note("A2")), (0.5, note("A2")), (1.72, note("D3"))], "saw", voices=(-9, 8)), below=[(0, 700), (1.2, 1300), (1.75, 420)],
          level=[(0, -12), (1.4, 0), (1.77, -60)], attack=0.02, gain=-5, drive=3),
    layer("heart", tone([(0, note("D2")), (1.74, note("A1"))], "triangle"), level=[(0, -12), (1.5, 0), (1.77, -60)], attack=0.02, gain=-3, drive=6),
    layer("burst", noise("pink"), at=1.8, above=120, below=[(0, 4000), (0.12, 1300), (0.7, 350)], attack=0.003, hold=0.06, fall=0.8, gain=3, drive=4),
    layer("low", tone([(0, 130), (0.1, note("D2")), (1.0, note("A1"))]), at=1.8, attack=0.004, hold=0.12, fall=1.2, gain=4, drive=7),
    layer("rain", grains([(0, 10), (0.2, 26), (0.8, 13), (1.6, 3), (1.9, 0)], hz=(170, 620), fall=(0.03, 0.12), spread=14, rise=0.003), at=1.95, below=1500,
          fall=5, gain=-3, drive=3),
    layer("hiss", noise("pink"), at=2.0, above=300, below=[(0, 1700), (2.6, 650)], level=[(0, -14), (0.35, 0), (1.3, -8), (2.7, -60)], attack=0.05, gain=-12),
    crust("ticks", [(0, -14), (0.7, 0), (1.8, -6), (2.7, -60)], -5, at=2.1, rate=[(0, 4), (0.8, 11), (2.6, 4)]),
    heard="r", level="big", seconds=4.85, air=-17, drive=3)

CUES = [
    shot("boss.core.arrive", SPLITS, 1.4, heard="r", level="big", rendered=3, unlined=True, reach=0.02, fade=0.6, below=4000, drive=5, seeds=(3,),
         added=OUT, adds="the weight of the split, and a flame that rises from D to F", over=2,
         parts=[part("flame", FLAME, 2.1, at=0.3, over=-2, rendered=8, seeds=(3,), reach=0.6, attack=0.4, fade=0.4, below=2600, of="boss.core.runs")],
         listen_for="Meant as armour that splits, and what was in it out and alive: does the relief turn to alarm? Beside boss.colossus.emptied: is it clear that "
                    "the fight goes on?"),
    loop("boss.core.runs", FLAME, 4.9, heard="r", level="loop", cross=1, rendered=8, unlined=True, seeds=(1,), above=300, below=3800, tamed=(0.05, 4),
         added=TORN, adds="a flame torn into gusts", over=8,
         parts=[bed(name, SPITS, 4.9, over=-5, cross=0.4, rendered=8, seeds=(seed,), of="loop.zone.fire", above=300, below=3000, tamed=(0.01, 7), turned=turned)
                for name, seed, turned in (("spits", 4, 0), ("more spits", 3, 2.45))],
         listen_for="Meant as a naked flame on the run, torn into gusts: is it fast and small, and does it bear a minute? Beside boss.colossus.furnace: did the fire "
                    "get out of its wall? Beside loop.scorcher.frost and loop.zone.fire: does this one run?"),
    shot("boss.core.embers", GOUT, 0.11, heard="n", level="few", rendered=3, unlined=True, reach=0.02, fade=0.5, below=3000, drive=4, seeds=(1, 2),
         added=THROWN, adds="the weight of the gout", over=0,
         parts=[spark("first spark", (0.24, 0.2), -4, 3, 2), spark("second spark", (0.41, 0.31), -6, 1, 3), spark("third spark", (0.51, 0.49), -7, 2, 1)],
         listen_for="Meant as a gout of metal and three sparks that start to run: are there three? Is it small enough for up to seven times?"),
    shot("boss.core.fall", FLAME, 1.76, heard="r", level="big", rendered=8, unlined=True, reach=1.6, attack=0.05, fade=0.06, below=2400, drive=4, seeds=(2,),
         of="boss.core.runs", added=DRAWN, adds="the light drawn in, the weight of the burst and the ticking crust", over=6,
         parts=[part("burst", BURSTS, 2.0, at=1.785, over=6, rendered=4, seeds=(1,), reach=0.03, fade=0.6, below=3500),
                part("cools", COOLS, 2.6, at=2.2, over=-6, rendered=5, seeds=(2,), reach=0.4, attack=0.3, fade=0.6, below=2600)],
         listen_for="Meant as light drawn back into a heart that bursts at 1.8 s, then metal that rains, crusts and ticks: do you hear it cool? Is it the end of "
                    "the whole fight, as boss.colossus.emptied was not?")]
