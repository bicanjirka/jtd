"""The Keeper of Hours, a walking hourglass. Its things: a tall clock's brass, sand through a narrow waist, thick glass, a mainspring. Turning back is
one gesture in three sizes: everything runs backward, ever faster, and ends on one clean tick."""
from kernel import arc, grains, layer, noise, note, sound, strike, tone
from model import part, shot

BRASS = (1, 1.51, 2.02, 2.74, 4.1)
GLASS = (1, 1.63, 2.32, 3.1, 4.25)

SACK = ("TrackType: SFX. A heavy sack of dry sand bursts open on stone, a dull soft thump and then the sand spills out. Close dry recording, "
        "short, fast decay.")
FEET = ("TrackType: SFX. Many small feet scurry away over dry sand, quick soft crunching steps. Close dry recording, short.")
GRASP = ("TrackType: SFX. A huge thick glass vessel is gripped and strains, a dull heavy knock on thick glass and a low glassy groan. Close dry "
         "recording, short.")
AXLE = ("TrackType: SFX. A huge heavy brass axle turns slowly in its bearing, one long deep metal groan under great weight. Close dry recording, "
        "low.")
POUR = ("TrackType: SFX. A great heap of dry sand pours down onto stone, a dense soft rushing stream that slowly thins out and stops. Close dry "
        "recording, low and dark.")
RACE = ("TrackType: SFX. The brass works of an old tower clock run away, gears whirr and rattle faster and faster, then jam and stop. Close dry "
        "recording, mechanical.")
BREAKS = ("TrackType: SFX. A very large thick glass vessel breaks apart, one deep heavy crunch of thick glass, big pieces and brass fittings fall "
          "on stone. Close dry recording, powerful, fast decay.")


def tick(name, at=0.0, gain=0.0, hz=560, fall=0.1, **shape):
    """One tooth of brass let go: short, with a body, and exact."""
    return layer(name, strike(hz, BRASS, hard=0.5, damp=1.3), at=at, attack=0.0015, fall=fall, below=3000, gain=gain, drive=2, **shape)


def works(name, rate, gain, at=0.0, below=2600, **shape):
    """The teeth of the clockwork running: exact, none of them missing."""
    return layer(name, arc(rate, hz=(420, 950), fall=(0.006, 0.016), jitter=0.05, miss=0, spread=4), at=at, above=300, below=below, gain=gain,
                 drive=3, **shape)


def sand(name, way, gain, at=0.0, **shape):
    """A stream of dry sand; `way` is where its middle lies."""
    return layer(name, noise({125: -14, 250: -6, 500: -2, 1000: 0, 2000: -3, 4000: -12, 8000: -26}), at=at, around=way, q=0.6, gain=gain, **shape)


def stroke(at, gain, fall=1.0, hz=note("D3")):
    """The clock's strike: the hammer's knock, a short dry note, the case under it."""
    return [layer("hammer", noise("pink"), at=at, above=250, below=2200, attack=0.0015, hold=0.004, fall=0.06, gain=gain - 3),
            layer("bar", strike(hz * 2, BRASS, hard=0.42, damp=1.1), at=at, attack=0.002, hold=0.03, fall=fall, below=2600, gain=gain),
            layer("bar low", strike(hz, BRASS, hard=0.25), at=at, attack=0.003, hold=0.04, fall=fall, below=1500, gain=gain, drive=3),
            layer("case", tone([(0, 118), (0.06, note("D2"))]), at=at, attack=0.004, hold=0.04, fall=0.5, gain=gain - 2, drive=6)]


ARRIVE = sound(
    "boss.keeper.arrive",
    sand("wakes", [(0, 500), (0.5, 900)], -12, level=[(0, -20), (0.45, 0), (0.56, -60)]),
    works("lifts", [(0, 9), (0.4, 24)], -8, level=[(0, -12), (0.38, 0), (0.42, -60)]),
    tick("catch", at=0.44, gain=-9, hz=430),
    *stroke(0.55, 2, fall=1.15),
    layer("glass", strike(330, GLASS, hard=0.3), at=0.56, attack=0.01, hold=0.05, fall=1.3, gain=-10),
    sand("runs", [(0, 700), (1.0, 1300), (3, 800)], -7, at=0.85, level=[(0, -26), (0.8, 0), (1.7, -3), (3.0, -60)]),
    layer("grains", grains([(0, 20), (0.8, 160), (1.8, 90), (2.9, 0)], hz=(700, 2000), fall=(0.004, 0.014), spread=14), at=0.85, below=2800,
          level=[(0, -20), (0.8, 0), (1.8, -5), (3.0, -60)], gain=-11),
    heard="r", level="big", seconds=3.9, air=-18, drive=2,
    listen_for="Meant as an hour that strikes once, by its works and its hammer, before sand begins to run: is it exact and calm? Beside "
               "boss.pilgrim.toll and the Obelisk: is it a clock's strike and no toll?")

def trickle(*runs):
    """Runs of (start, length, grains a second at its height): each comes on quickly and thins out."""
    points = [(0, 0)]
    for at, length, rate in runs:
        points += [(at, 0), (at + 0.15 * length, rate), (at + length, 0)]
    return points


CLOCK = sound(
    "boss.keeper.clock",
    layer("grains", grains(1.8, hz=(400, 1050), fall=(0.06, 0.11), spread=4, rise=0.003), below=1900, gain=-12, drive=12),
    layer("runs", grains(trickle((0.3, 0.9, 11), (2.2, 0.7, 12), (3.1, 1.2, 10), (6.2, 0.9, 12), (7.4, 1.4, 11), (9.9, 1.2, 12), (12.0, 0.7, 10), (12.9, 0.8, 12)),
                         hz=(520, 1400), fall=(0.045, 0.08), spread=5, rise=0.003), below=2200, gain=-12, drive=12),
    tick("tick 1", at=1.9, gain=12.6, hz=520, fall=0.14),
    tick("tick 2", at=5.35, gain=10.6, hz=430, fall=0.16),
    tick("tick 3", at=11.6, gain=11.6, hz=585, fall=0.13),
    # The ticks lead and set the level, by their crest: with only single grains under them the whole lies far below a loop's usual loudness.
    heard="r", level=("peak", -12.8), loop=13.9, air=None,
    standing={"PULSE": "single grains and three ticks: what is measured is how high they stand over the air between them; the runs begin at uneven distances, so that nothing is counted"},
    listen_for="The wind is taken out, the ticks are as they were and lead: is it now sand that falls under them grain by grain, slowly, with air between? Or is "
               "it something else that drips or crackles?")

WINDS = sound(
    "boss.keeper.winds",
    works("ratchet", [(0, 8), (0.8, 13), (1.7, 26)], 0, below=1700, level=[(0, -9), (1.5, 0), (1.7, 0)]),
    layer("spring", tone([(0, note("D3")), (1.7, note("A3"))], "saw"), below=[(0, 380), (1.7, 1200)], level=[(0, -14), (1.5, 0), (1.7, 0)], gain=-4, drive=3),
    layer("coil", strike(note("D3"), BRASS, hard=0.3), at=0.0, attack=0.01, fall=0.5, below=900, gain=-5),
    sand("sand runs up", [(0, 380), (1.7, 1000)], -3, level=[(0, -14), (1.5, 0), (1.7, 0)]),
    layer("strain", tone([(0, note("D2")), (1.7, note("A2"))], "triangle"), level=[(0, -9), (1.5, 0), (1.7, 0)], gain=-3, drive=6),
    heard="f", level="signal", loop=1.7, air=None, drive=7,
    standing={name: "a wind-up: it rises through its whole length and is cut before it could come round"
              for name in ("SEAM CLICK", "SEAM CHANGE", "SEAM HOLE", "PULSE", "LOUDER")},
    listen_for="Meant as sand that runs up while a mainspring is wound: does it say stop it, now? Is it told from the common en.cast? Is there any thin "
               "or high sound in it?")


def undone(at, length, gain, hz=note("D3")):
    """The gesture of turning back: sand, teeth and a strike run backward from `at` and stop `length` seconds later on one tick."""
    end = at + length
    rush = lambda share: [(0, -24), (length * share, -8), (length * 0.97, 0), (length, -60)]
    return [sand("sucked back", [(0, 420), (length, 1500)], gain, at=at, level=rush(0.5), attack=0.02),
            layer("draught", noise("pink"), at=at, around=[(0, 220), (length, 750)], q=0.8, level=rush(0.5), attack=0.02, gain=gain - 1, drive=2),
            works("teeth back", [(0, 9), (length, 34)], gain - 2, at=at, level=rush(0.4)),
            layer("strike back", strike(hz, BRASS, hard=0.35), at=end - min(length, 0.95), attack=0.004, fall=min(length, 0.95), below=1300, reverse=True,
                  gain=gain - 3, drive=2),
            layer("low back", tone([(0, note("A1")), (length, note("D2"))], "triangle"), at=at, level=rush(0.6), attack=0.02, gain=gain - 1, drive=6)]


TURNS = sound(
    "boss.keeper.turns",
    layer("caught", noise("pink"), above=200, below=1500, attack=0.002, hold=0.01, fall=0.12, gain=-9),
    *undone(0.0, 1.27, 0),
    tick("clean tick", at=1.3, gain=7, hz=note("D5"), fall=0.1),
    layer("tick low", tone([(0, 210), (0.03, note("D3"))]), at=1.3, attack=0.002, hold=0.01, fall=0.13, gain=4, drive=4),
    heard="f", level="signal", seconds=1.5, air=-24, drive=2, standing={"LONG": "its row's length: the standstill it fills lasts 1.5 s", "LOUD": "its row's level: a signature is a signal"},
    listen_for="Meant as three seconds that run backward and stop on one clean tick: is it heard that something is taken back from you? Beside "
               "tw.obelisk.yesterday, your own way back: are the two told apart?")

HOUR = sound(
    "boss.keeper.hour",
    works("hands whirl", [(0, 9), (0.8, 46)], -3, level=[(0, -9), (0.7, 0), (0.82, -60)]),
    layer("whirr", tone([(0, note("D3")), (0.8, note("D4"))], "saw"), below=[(0, 400), (0.8, 1500)], level=[(0, -20), (0.72, 0), (0.86, -60)], attack=0.02, gain=-10),
    sand("sand climbs", [(0, 400), (0.8, 1100), (2.0, 700)], -5, level=[(0, -22), (0.75, -4), (1.6, 0), (2.02, -60)], attack=0.02),
    layer("skips", noise("pink"), at=0.8, around=[(0, 300), (0.7, 900), (1.22, 420)], q=0.8, level=[(0, -20), (0.8, 0), (1.12, -4), (1.23, -60)], attack=0.03,
          gain=-3, drive=2),
    *stroke(2.03, 3, fall=0.8),
    layer("foot", noise("brown"), at=2.03, above=50, below=260, attack=0.004, hold=0.05, fall=0.5, gain=3, drive=6),
    layer("pane", strike(265, GLASS, hard=0.4, damp=1.2), at=2.79, attack=0.003, hold=0.02, fall=0.4, below=2400, gain=-1, drive=3),
    layer("pane shuts", noise("pink"), at=2.79, above=120, below=[(0, 1600), (0.1, 500)], attack=0.003, hold=0.02, fall=0.22, gain=0, drive=4),
    *undone(2.86, 1.55, 1),
    tick("clean tick", at=4.43, gain=6, hz=note("D5"), fall=0.09),
    layer("tick low", tone([(0, 210), (0.03, note("D3"))]), at=4.43, attack=0.002, hold=0.01, fall=0.09, gain=1, drive=4),
    heard="r", level="big", seconds=4.6, air=-25, drive=2,
    listen_for="Meant as four things in a row: hands whirl, it lands on brass at 2.03 s, a pane shuts at 2.79 s, and the whole hour pours back. Are all four "
               "heard? Beside boss.keeper.turns: is it the same gesture, grown?")

OVER = sound(
    "boss.keeper.glass.over",
    *undone(0.05, 2.08, -3),
    tick("stops", at=2.16, gain=0, hz=note("D4"), fall=0.2),
    layer("stops low", tone([(0, 125), (0.06, note("D2"))]), at=2.16, attack=0.004, hold=0.04, fall=0.4, gain=0, drive=6),
    layer("hangs", strike(note("A2"), GLASS, hard=0.25), at=2.18, attack=0.12, hold=0.2, fall=0.7, gain=-9),
    layer("tips", tone([(0, 104), (0.1, note("D2")), (1.2, note("A1"))]), at=2.88, attack=0.01, hold=0.25, fall=1.3, gain=2, drive=7),
    layer("bearing", noise("pink"), at=2.88, around=[(0, 420), (0.8, 260)], q=0.9, below=1200, attack=0.006, hold=0.05, fall=0.8, gain=0, drive=3),
    sand("falls the other way", [(0, 500), (0.6, 1200), (1.7, 600)], 1, at=2.95, level=[(0, -20), (0.55, 0), (1.2, -3), (1.8, -60)], attack=0.02),
    layer("weight of it", noise("brown"), at=3.0, above=70, below=300, level=[(0, -18), (0.6, 0), (1.2, -4), (1.75, -60)], attack=0.02, gain=0, drive=5),
    heard="r", level="big", seconds=4.8, air=-19, drive=2)

STOPS = sound(
    "boss.keeper.fall.stops",
    works("race", [(0, 11), (1.6, 44)], -4, level=[(0, -9), (1.5, 0), (1.62, -2), (1.66, -60)]),
    layer("spring", tone([(0, note("D3")), (1.6, note("A3"))], "saw"), below=[(0, 400), (1.6, 1400)], level=[(0, -14), (1.55, 0), (1.66, -60)], attack=0.02, gain=-9),
    sand("last sand", [(0, 700), (1.6, 1200)], -10, level=[(0, -12), (1.4, 0), (1.66, -60)], attack=0.02),
    layer("crack", noise("pink"), at=1.8, above=280, below=[(0, 4200), (0.1, 1500)], attack=0.002, hold=0.02, fall=0.25, gain=1, drive=3),
    layer("glass", strike(210, GLASS, hard=0.5, damp=1.3), at=1.8, attack=0.002, hold=0.03, fall=0.6, below=2400, gain=1, drive=4),
    layer("brass", strike(note("D3"), BRASS, hard=0.4), at=1.81, attack=0.003, hold=0.02, fall=0.8, below=2000, gain=-3, drive=3),
    layer("mass", tone([(0, 125), (0.1, note("D2")), (0.9, note("A1"))]), at=1.8, attack=0.004, hold=0.12, fall=1.2, gain=3, drive=7),
    sand("pours out", [(0, 1100), (2.7, 550)], -5, at=1.9, level=[(0, -12), (0.25, 0), (1.3, -6), (2.8, -60)], attack=0.03),
    heard="r", level="big", seconds=4.8, air=-18, drive=2)

CUES = [
    shot("boss.keeper.horde", SACK, 0.85, heard="f", level="few", rendered=3, unlined=True, reach=0.02, fade=0.6, below=3200, drive=3, seeds=(2, 3),
         parts=[part("feet", FEET, 0.75, at=0.28, over=-5, rendered=3, seeds=(1, 3), reach=0.2, fade=0.5, below=3000, attack=0.05)],
         standing={"LONG": "its row gives it up to 1.1 s: every eight to ten seconds, and it holds two events"},
         listen_for="Meant as a sack of sand that bursts, and sand that gets feet: do the later steps read as feet? Is it modest enough for every eight seconds?"),
    shot("boss.keeper.glass", GRASP, 1.3, heard="r", level="big", rendered=3, unlined=True, reach=0.03, fade=0.6, below=3000, drive=9, seeds=(1,),
         added=OVER, adds="the hour drawn back, the stop on the axle and the weight that tips", over=5,
         parts=[part("axle", AXLE, 1.7, at=2.87, over=3, rendered=4, seeds=(3,), reach=0.3, fade=0.6, below=2200),
                part("sand", POUR, 1.7, at=2.95, over=4, rendered=5, seeds=(3,), reach=0.6, fade=0.45, attack=0.3, below=3000)],
         listen_for="Meant as a glass as large as the board: it is grasped, hangs still, tips at 2.88 s, and all its sand falls the other way. Is the glass "
                    "heard to hang, or does the sound seem to have ended? Is it huge?"),
    shot("boss.keeper.fall", RACE, 1.68, heard="r", level="big", rendered=4, unlined=True, reach=1.5, attack=0.03, fade=0.04, below=1500, drive=4, seeds=(1,),
         added=STOPS, adds="the spring that runs down, and the mass of glass and brass", over=8,
         parts=[part("glass", BREAKS, 1.6, at=1.77, over=8, rendered=3, seeds=(1,), reach=0.03, fade=0.6, below=3200),
                part("sand", POUR, 2.9, at=1.95, over=2, rendered=5, seeds=(1,), reach=0.3, fade=0.7, attack=0.1, below=2200, of="boss.keeper.glass.sand")],
         listen_for="Meant as works that race and stop, a thick glass that breaks with its brass, and sand that runs out until the clock is quiet. Is it told "
                    "from the shields and tw.shatter by its weight? Is the end quiet enough?")]

SOUNDS = [ARRIVE, CLOCK, WINDS, TURNS, HOUR]
