"""The Warden, queen of the Amber Hive. Her things: a low hum of many wings on D and A, wings of wax, thick honey, dry light resin."""
from kernel import arc, grains, layer, noise, note, sound, strike, tone, wander
from model import part, shot

HIVE = ("TrackType: SFX. The deep drone of a huge beehive, thousands of bees humming together inside a hollow log, low and warm, slowly "
        "swelling. Close recording, dark, continuous.")
OPENING = ("TrackType: SFX. A pair of huge stiff waxy wings opens with one heavy dry flutter, a papery rustle and a deep soft whoosh of air. "
           "Close dry recording, short.")
HONEY = ("TrackType: SFX. A big mass of thick honey folds over and closes with one heavy slow wet glug, dense and viscous, soft and low. "
         "Close dry recording, short.")
LID = ("TrackType: SFX. A thick slab of hard wax is pressed shut, one dull tight creak and a soft low thud. Close dry recording, short, fast "
       "decay.")
RESIN = ("TrackType: SFX. A big lump of dry brittle resin bursts apart, one sharp dry crack, then large light flakes break off and fall on wood. "
         "Close dry recording, short, fast decay.")
UNFOLD = ("TrackType: SFX. Large wet leathery membranes peel apart and unfold, a sticky heavy stretching sound with a low soft flap. Close dry "
          "recording, short.")
SHAKE = ("TrackType: SFX. A very large insect shakes its wet wings dry, one heavy fast fluttering burst that dies down. Close dry recording, low, "
         "short.")


def hum(name, pitch, level, gain, at=0.0, below=800, bend=1.0):
    """Many wings on nearly one note: four voices that never quite agree, on a pitch that strays. `bend` is where the note ends."""
    hz, end = note(pitch), level[-1][0]
    return layer(name, tone([(0, hz), (end, hz * bend)] if bend != 1 else wander(hz * 0.985, hz * 1.015, hold=(0.07, 0.3)), "saw",
                            voices=(-19, -6, 7, 17)), at=at, level=level, attack=0.02, below=below, gain=gain, drive=3)


def wings(name, rate, at=0.0, gain=0.0, below=1100, **shape):
    """Wing beats: soft bursts of low noise that come nearly on a beat."""
    return layer(name, arc(rate, hz=(110, 260), fall=(0.045, 0.085), jitter=0.13, miss=0.03, spread=5), at=at, above=90, below=below,
                 gain=gain, drive=3, **shape)


COMB = sound(
    "boss.warden.arrive.comb",
    hum("hive", "A2", [(0, -18), (1.15, 0), (1.6, -3), (3.7, -60)], 0, below=[(0, 400), (1.2, 2000), (3.7, 400)]),
    hum("queen", "D3", [(0, -26), (1.18, 0), (1.9, -3), (3.6, -60)], 2, below=[(0, 400), (1.2, 2400), (3.6, 450)]),
    layer("step", tone([(0, 120), (0.1, note("D2"))]), at=1.19, attack=0.006, hold=0.08, fall=1.0, gain=3, drive=6),
    layer("comb", noise("pink"), at=1.19, around=[(0, 480), (0.3, 230)], q=0.7, below=1500, attack=0.005, hold=0.03, fall=0.5, gain=2, drive=3),
    layer("wood", strike(note("A2"), hard=0.35), at=1.19, attack=0.004, fall=0.6, gain=-6),
    heard="r", level="big", seconds=3.9, air=-17, drive=2)

SHUT = sound(
    "boss.warden.seal.shut",
    layer("over her", tone([(0, 130), (0.14, note("D2")), (0.7, note("D2"))]), attack=0.004, hold=0.1, fall=0.8, gain=0, drive=6),
    layer("fold", noise("pink"), around=[(0, 520), (0.7, 200)], q=0.8, below=1400, attack=0.004, hold=0.04, fall=0.5, gain=0, drive=3),
    hum("hum", "D3", [(0, 0), (0.35, -3), (0.78, -16), (1.6, -60)], 0, below=[(0, 2200), (0.4, 800), (0.78, 170)]),
    layer("set", strike(note("D3"), hard=0.4), at=0.76, attack=0.003, hold=0.01, fall=0.3, gain=-4, drive=3),
    layer("set low", tone([(0, 110), (0.08, note("D2"))]), at=0.76, attack=0.004, hold=0.05, fall=0.5, gain=-2, drive=5),
    heard="r", level="big", seconds=1.7, air=-20, drive=2)

BARE = sound(
    "boss.warden.shell.bare",
    layer("give", tone([(0, 170), (0.07, 98)]), attack=0.003, hold=0.03, fall=0.35, gain=0, drive=6),
    layer("crack", noise("pink"), above=350, below=[(0, 4200), (0.08, 1500)], attack=0.002, hold=0.01, fall=0.16, gain=0),
    hum("queen", "D3", [(0, -22), (0.14, 0), (0.55, -5), (1.25, -60)], 1, at=0.05, below=2200),
    hum("hive", "A3", [(0, -26), (0.2, 0), (0.55, -6), (1.15, -60)], -4, at=0.07, below=2000),
    heard="r", level="signal", seconds=1.35, air=-19, drive=2)

LARGER = sound(
    "boss.warden.hatch.larger",
    layer("out", tone([(0, 125), (0.1, note("D2"))]), attack=0.004, hold=0.08, fall=0.9, gain=0, drive=6),
    layer("wet", noise("pink"), around=[(0, 700), (0.3, 300)], q=0.8, below=1800, attack=0.004, hold=0.03, fall=0.4, gain=-1, drive=3),
    hum("low", "D2", [(0, -20), (0.7, 0), (1.05, -3), (1.6, -60)], -8, at=0.1, below=[(0, 300), (0.7, 900), (1.6, 350)]),
    hum("queen", "D3", [(0, -24), (0.75, 0), (1.05, -3), (1.6, -60)], -2, at=0.1, below=[(0, 400), (0.75, 2200), (1.6, 600)]),
    wings("shake", [(0, 9), (0.35, 17), (0.9, 12)], at=0.62, gain=-6, level=[(0, -12), (0.2, 0), (0.55, -5), (1.0, -60)]),
    heard="r", level="big", seconds=1.75, air=-18, drive=2)

SINKS = sound(
    "boss.warden.fall.sinks",
    hum("queen", "D3", [(0, -10), (0.3, -2), (1.72, 0), (1.95, -14), (2.3, -60)], 1, below=[(0, 280), (1.3, 220), (2.3, 200)]),
    hum("first", "A3", [(0, -12), (0.2, 0), (0.66, -1), (0.76, -60)], 4, below=2000, bend=0.94),
    hum("second", "D4", [(0, -14), (0.2, 0), (1.2, -1), (1.3, -60)], 3, below=2000, bend=0.94),
    hum("third", "A2", [(0, -14), (0.6, 0), (2.4, -4), (2.75, -60)], -3, below=[(0, 320), (2.7, 260)], bend=0.94),
    hum("last", "D2", [(0, -14), (0.8, -2), (3.2, -8), (4.5, -60)], -2, below=[(0, 400), (1.8, 700), (4.5, 380)], bend=0.95),
    layer("closes", tone([(0, 125), (0.14, note("D2")), (1.6, 66)]), at=1.79, attack=0.005, hold=0.14, fall=1.6, gain=5, drive=6),
    layer("fold", noise("pink"), at=1.79, around=[(0, 560), (0.9, 170)], q=0.8, below=1500, attack=0.006, hold=0.06, fall=1.1, gain=4, drive=3),
    heard="r", level="big", seconds=4.7, air=-17, drive=2)

CUES = [
    shot("boss.warden.arrive", HIVE, 3.8, heard="r", level="big", rendered=5, unlined=True, reach=1.2, attack=0.7, fade=0.55, below=2200, drive=3,
         seeds=(3,), added=COMB, adds="her hum on D and A, and the comb that takes her weight", over=4,
         parts=[part("wings", OPENING, 1.5, at=1.17, over=2, rendered=3, seeds=(3,), reach=0.04, fade=0.6, below=3500)],
         listen_for="Meant as a queen carried in by her whole hive: is there an arrival at 1.2 s, or only a hum that swells and goes? Is it awe, and no attack? "
                    "Beside boss.keeper.arrive and boss.colossus.arrive: is she the living one?"),
    # At its own speed the honey crackled: played at half speed its folds are larger and lie an octave lower.
    shot("boss.warden.seal", HONEY, 0.76, heard="r", level="big", rendered=3, unlined=True, reach=0.03, fade=0.6, slow=2, below=2000, drive=8, seeds=(2,),
         added=SHUT, adds="her hum going under and the weight of the honey", over=-1,
         parts=[part("lid", LID, 0.8, at=0.74, over=-4, rendered=3, seeds=(2,), reach=0.03, fade=0.7, below=2400)],
         listen_for="Meant as thick honey that closes over her and sets by 0.8 s: is she shut away, out of your reach? Is it amber, not stone and "
                    "not ice?"),
    shot("boss.warden.shell", RESIN, 1.3, heard="r", level="signal", rendered=3, unlined=True, reach=0.02, fade=0.6, below=4000, drive=8, seeds=(2,),
         added=BARE, adds="the give of the shell, and her hum laid bare", over=-4,
         listen_for="Meant as the player's success: is it dry resin in big flakes? Beside en.shield.break and tw.shatter: is it told from both? Is "
                    "the hum heard to lie open after it?"),
    shot("boss.warden.hatch", UNFOLD, 1.2, heard="r", level="big", rendered=3, unlined=True, reach=0.03, fade=0.6, below=3500, drive=7, seeds=(1,),
         added=LARGER, adds="a larger hum, and the first beats of the new wings", over=0,
         parts=[part("shake", SHAKE, 1.1, at=0.6, over=-6, rendered=3, seeds=(1,), reach=0.2, fade=0.6, below=3500)],
         listen_for="Meant as new wet wings that unfold and shake dry: is she larger than she went in? Beside boss.warden.shell, which is good news: "
                    "is this the bad one?"),
    shot("boss.warden.fall", HIVE, 1.5, heard="r", level="big", rendered=5, unlined=True, reach=1.4, attack=0.12, fade=0.8, below=2000, drive=7,
         seeds=(3,), of="boss.warden.arrive", added=SINKS, adds="the voices of the hum, stopping one after another, and the weight that closes", over=4,
         parts=[part("honey", HONEY, 0.7, at=1.78, over=2, rendered=3, seeds=(2,), reach=0.03, fade=0.9, slow=2, below=1800, of="boss.warden.seal")],
         listen_for="Meant as a hum that loses its queen, voice by voice, while honey closes over her: is it an end, and a grave one? Do the "
                    "voices go one at a time?")]


def gulp(i, at, gain):
    """One swallow through a cord: it closes, sinks and lets go."""
    return [layer(f"swallow {i}", tone([(0, 165), (0.13, 84), (0.34, 112)], "triangle"), at=at, attack=0.03, hold=0.12, fall=0.42, below=500,
                  gain=gain, drive=5),
            layer(f"thick {i}", noise("pink"), at=at + 0.02, around=[(0, 520), (0.16, 290), (0.36, 430)], q=1.4, below=900, attack=0.04, hold=0.1,
                  fall=0.4, gain=gain - 1, drive=3),
            layer(f"heart {i}", tone([(0, 95), (0.06, 62)]), at=at - 0.17, attack=0.008, hold=0.03, fall=0.22, gain=gain - 4, drive=5)]


SEALED = sound(
    "boss.warden.sealed",
    *[one for i, (at, gain) in enumerate([(0.5, 0), (1.62, -2), (2.55, -1), (3.86, 0), (4.83, -3)]) for one in gulp(i, at, gain)],
    layer("her", tone(wander(note("D2") * 0.985, note("D2") * 1.015, hold=(0.2, 0.8)), "saw"), below=330, level=wander(-5, 0, (0.3, 1.2)), gain=-11, drive=2),
    layer("hive", tone(wander(note("A2") * 0.985, note("A2") * 1.015, hold=(0.2, 0.8)), "saw"), below=380, level=wander(-6, 0, (0.3, 1.2)), gain=-14, drive=2),
    layer("amber", noise("brown"), above=120, below=420, level=wander(-5, 0, (0.4, 1.5)), gain=-17),
    heard="n", level=("I", -22), loop=5.5, air=None, standing={"PULSE": "five gulps 0.93 to 1.31 s apart: so few that some rate always fits them"},
    listen_for="Meant as a heart in amber that drinks through cords: is it warm and still not peaceful? On small speakers: does it still drink, or only thud? "
               "Beside boss.regrowth.feeds: honey here, sinew there?")

FRENZY = sound(
    "boss.warden.frenzy",
    layer("tight low", tone([(0, note("D2")), (0.4, note("D2")), (1.17, note("A2"))], "saw", voices=(-17, -5, 6, 16)), below=[(0, 260), (1.17, 1300)],
          level=[(0, -14), (0.7, -5), (1.15, 0), (1.19, -60)], attack=0.02, gain=-3, drive=3),
    layer("tight", tone([(0, note("D3")), (0.4, note("D3")), (1.17, note("A3"))], "saw", voices=(-17, -5, 6, 16)), below=[(0, 400), (1.17, 1900)],
          level=[(0, -18), (0.7, -6), (1.15, 0), (1.19, -60)], attack=0.02, gain=-5, drive=3),
    wings("held in", [(0, 7), (1.17, 21)], gain=-9, below=700, level=[(0, -16), (1.1, 0), (1.18, -60)]),
    layer("break", noise("pink"), at=1.2, above=300, below=[(0, 4200), (0.12, 1500)], attack=0.002, hold=0.02, fall=0.35, gain=2, drive=3),
    layer("low", tone([(0, 135), (0.1, note("D2"))]), at=1.2, attack=0.004, hold=0.1, fall=0.8, gain=2, drive=6),
    layer("flare", noise("pink"), at=1.2, around=[(0, 420), (0.15, 800), (0.9, 350)], q=0.7, below=2400, level=[(0, -4), (0.08, 0), (0.4, -7), (1.15, -60)],
          attack=0.004, gain=1, drive=3),
    wings("beat", 13.5, at=1.21, gain=2, below=1600, level=[(0, 0), (0.5, -3), (0.9, -9), (1.18, -60)]),
    hum("out", "A3", [(0, 0), (0.4, -4), (1.15, -60)], -5, at=1.2, below=[(0, 2200), (1.1, 700)]),
    layer("embers", grains([(0, 45), (0.4, 24), (1.0, 6), (1.1, 0)], hz=(600, 1900), fall=(0.006, 0.02), spread=14), at=1.22, below=2800, fall=3.5, gain=-8),
    heard="r", level="big", seconds=2.4, air=-18, drive=3,
    listen_for="Meant as a queen out of patience: is her hum drawn tight, and do dry burning wings then break out at 1.2 s? Beside boss.warden.hatch: is "
               "it told that this is the last of her?")

WINGS = sound(
    "boss.warden.wings",
    layer("wing", arc(12.5, hz=(110, 240), fall=(0.05, 0.085), jitter=0.16, miss=0.02, spread=5), above=90, below=950, level=wander(-3, 0, (0.3, 1.1), "effort"),
          gain=0, drive=3),
    layer("other wing", arc(11.6, hz=(150, 320), fall=(0.03, 0.065), jitter=0.2, miss=0.05, spread=7), above=140, below=1400,
          level=wander(-4, 0, (0.3, 1.1)), gain=-5, drive=3),
    layer("edges", arc(12, hz=(500, 900), fall=(0.01, 0.03), jitter=0.3, miss=0.12, spread=9), below=2400, gain=-13),
    layer("hum", tone(wander(note("A2") * 0.98, note("A2") * 1.02, hold=(0.08, 0.4)), "saw"), below=850, level=wander(-5, 0, (0.2, 0.7)), gain=-10, drive=2),
    layer("scorched", grains(9, hz=(600, 1700), fall=(0.005, 0.02), spread=14), below=2500, gain=-13),
    heard="n", level="loop", loop=4.1, air=None,
    standing={"PULSE": "it is a wing beat: near 12 beats a second, each off the beat by up to a sixth, is what it is made of"},
    listen_for="Meant as two scorched wings on the run: is she fast and heavy? After a minute of some 13 beats a second: does it tire?")

SOUNDS = [SEALED, FRENZY, WINGS]
