"""What the towers' upgrades add: a moment of their own beside the shot and the hit of towers.py. Most are heard every few seconds
or less, so each is kin to a kept sound of its tower."""
from kernel import MALLET, grains, impulse, layer, noise, note, sound, strike, tone, version

# Kin to tw.sniper.hit, not to the shot: the tap of a glance, then the bullet leaves. What leaves is a narrow band of air that falls,
# with a little tone in it, and stays under 1.5 kHz: a zip that runs upward was called unpleasant in boss.arrive.
RICOCHET = sound(
    "tw.sniper.ricochet",
    layer("tap", noise("pink"), above=450, below=2600, attack=0.001, hold=0.002, fall=0.022, gain=0, drive=3),
    layer("knock", tone([(0, 340), (0.03, 190)]), attack=0.002, hold=0.004, fall=0.07, gain=-3, drive=4),
    layer("flight", noise("pink"), at=0.012, around=[(0, 1350), (0.12, 820), (0.26, 520)], q=4,
          level=[(0, -10), (0.03, 0), (0.12, -7), (0.26, -60)], attack=0.006, gain=-4),
    layer("whirr", tone([(0, 1180), (0.12, 760), (0.26, 520)], fm=(0.09, [(0, 1.2), (0.26, 3)])), at=0.012,
          level=[(0, -12), (0.03, 0), (0.12, -9), (0.25, -60)], attack=0.006, gain=-11),
    heard="f", level="few", seconds=0.29, variants=4, air=-20, drive=3, vary=dict(pitch=130, gain=2, time=14, colour=16),
    listen_for="A moment after tw.sniper.shot: does the bullet glance off and go somewhere? Is it smaller than the shot?")

# tw.sniper.hit with everything under it: the same tap and thud, deeper, longer, and nothing after them.
EXECUTE = sound(
    "tw.sniper.execute",
    layer("tap", noise("pink"), above=300, below=2400, attack=0.001, hold=0.003, fall=0.03, gain=-3, drive=4),
    layer("thud", tone([(0, 200), (0.05, 88), (0.3, 58)]), attack=0.002, hold=0.03, fall=0.36, gain=0, drive=8),
    layer("body", noise("pink"), around=[(0, 420), (0.12, 170)], q=0.8, below=1200, attack=0.002, hold=0.02, fall=0.26, gain=-2, drive=4),
    layer("ground", noise("brown"), above=70, below=280, at=0.02, attack=0.015, hold=0.03, fall=0.4, gain=-6, drive=4),
    heard="n", level="few", seconds=0.49, variants=3, air=-18, drive=4, vary=dict(pitch=80, gain=1.5, time=12, colour=16),
    listen_for="Against tw.sniper.hit: is this the hit that ends it? Is it told from the shot that comes just before?")

EXECUTE_CLOSED = version(
    EXECUTE, "closed",
    steps=[[*EXECUTE["steps"][0],
            layer("latch", strike(148, hard=0.3), at=0.13, attack=0.003, hold=0.004, fall=0.17, gain=-1),
            layer("seat", noise("pink"), at=0.13, above=180, below=750, attack=0.003, fall=0.06, gain=-7)]],
    thud=dict(fall=0.22, hold=0.015), ground=dict(fall=0.25),
    listen_for="Against the first take, which has no second knock: does the knock make it more final, or is it one too many?")

# The kept shot without its weight's length and its air: over before the shot would be.
SNAP = sound(
    "tw.sniper.snap",
    layer("snap", impulse(1250), hold=0.001, fall=0.008, gain=0),
    layer("crack", noise("pink"), above=420, below=[(0, 5500), (0.015, 2400), (0.045, 1000)], attack=0.0006, hold=0.004, fall=0.036, gain=2,
          drive=5),
    layer("punch", tone([(0, 230), (0.035, 105), (0.12, 84)]), at=0.004, attack=0.002, hold=0.018, fall=0.12, gain=0, drive=7),
    layer("body", noise("pink"), around=[(0, 380), (0.06, 210)], q=0.8, below=1100, at=0.004, attack=0.002, hold=0.01, fall=0.11, gain=-3,
          drive=5),
    heard="n", level="few", seconds=0.24, variants=3, air=-24, drive=6, vary=dict(pitch=70, gain=1.5, time=12, colour=16),
    listen_for="Beside tw.sniper.shot: the same rifle, quicker and drier? Does it cut something off?")

# The dive falls for a fifth of a second; then the jaws, two stones a moment apart, on something soft.
DOOMBITE = sound(
    "tw.burst.doombite",
    layer("dive", noise("pink"), around=[(0, 950), (0.19, 260)], q=1.8, level=[(0, -22), (0.15, 0), (0.19, -8), (0.22, -60)], attack=0.01,
          gain=-8),
    layer("throat", tone([(0, note("D4")), (0.19, note("D3"))], "triangle"), level=[(0, -22), (0.15, 0), (0.2, -60)], attack=0.01,
          gain=-11),
    layer("jaw", strike(310, hard=0.4), at=0.19, attack=0.0015, hold=0.003, fall=0.07, gain=-4),
    layer("jaw2", strike(235, hard=0.4), at=0.222, attack=0.0015, hold=0.003, fall=0.1, gain=-2),
    layer("flesh", noise("pink"), at=0.19, around=[(0, 600), (0.08, 260)], q=0.8, below=1500, attack=0.002, hold=0.02, fall=0.18, gain=-2,
          drive=4),
    layer("weight", tone([(0, 175), (0.05, 80)]), at=0.195, attack=0.003, hold=0.02, fall=0.23, gain=0, drive=7),
    heard="n", level="few", seconds=0.48, variants=3, air=-19, drive=3, vary=dict(pitch=110, gain=1.5, time=5, colour=18),
    listen_for="Does something dive and then bite? Beside tw.burst.soul: the same dark hand, and the larger of the two?")

# A fourth, open and kind; its upper note sinks onto the lower one's neighbour and roughens, and there the hurt lands.
BACKLASH = sound(
    "tw.burst.backlash",
    layer("kind", tone(note("E4"), "triangle"), attack=0.015, level=[(0, -4), (0.05, 0), (0.2, -3), (0.36, -60)], gain=-4),
    layer("turns", tone([(0, note("A4")), (0.075, note("A4")), (0.125, note("F4"))], fm=(0.5, [(0, 0), (0.075, 0.1), (0.13, 2.4), (0.36, 1.4)])),
          attack=0.015, level=[(0, -4), (0.06, -1), (0.13, 0), (0.21, -2), (0.36, -60)], gain=0),
    layer("sting", noise("pink"), at=0.12, around=[(0, 1300), (0.1, 420)], q=0.9, attack=0.003, hold=0.006, fall=0.13, gain=-2, drive=4),
    layer("low", tone([(0, 190), (0.06, 95)]), at=0.12, attack=0.003, hold=0.012, fall=0.17, gain=-1, drive=6),
    heard="n", level="few", seconds=0.38, variants=3, air=-19, drive=2, vary=dict(gain=2, time=5, colour=18),
    standing={"RINGS": "the kind note is meant to be bare, and the hurt covers it"},
    listen_for="Does something kind begin and then turn? Is the turn heard, or only a hit with a tone before it?")

# One breath in two parts: it opens as it jumps, is gone for a moment, and lands low.
LEAP = sound(
    "tw.scorcher.leap",
    layer("jump", noise("pink"), around=[(0, 330), (0.15, 980), (0.24, 760)], q=2.4, level=[(0, -18), (0.13, 0), (0.18, -9), (0.26, -60)],
          attack=0.01, gain=0),
    layer("hollow", tone([(0, note("D3")), (0.15, note("A3")), (0.24, note("G3"))], "triangle"),
          level=[(0, -16), (0.13, 0), (0.18, -9), (0.26, -60)], attack=0.012, gain=-3),
    layer("land", tone([(0, 185), (0.06, 92)]), at=0.27, attack=0.005, hold=0.015, fall=0.18, gain=-1, drive=6),
    layer("puff", noise("pink"), at=0.268, around=[(0, 620), (0.12, 280)], q=0.9, below=1400, attack=0.008, hold=0.012, fall=0.19, gain=-3),
    heard="f", level="few", seconds=0.48, variants=3, air=-18, drive=2, vary=dict(pitch=90, gain=2, time=5, colour=18),
    listen_for="Does a soul jump and land? Over tw.scorcher.flame: is it heard at all?")

# Kin to the thrown stone's whoosh, darker, and with the blow inside it.
SHADOW = sound(
    "tw.obelisk.shadow",
    layer("pass", noise("pink"), around=[(0, 210), (0.075, 470), (0.24, 190)], q=0.9, below=800,
          level=[(0, -18), (0.075, 0), (0.12, -7), (0.26, -60)], attack=0.01, gain=-3),
    layer("blow", tone([(0, 165), (0.06, 84)]), at=0.075, attack=0.006, hold=0.015, fall=0.16, gain=0, drive=8),
    layer("dusk", tone([(0, note("F3")), (0.2, note("D3"))], "triangle"), at=0.03, attack=0.03, hold=0.03, fall=0.18, gain=-7),
    heard="f", level="few", seconds=0.28, variants=4, air=-20, drive=3, vary=dict(pitch=100, gain=1.5, time=9, colour=18),
    listen_for="Does something dark pass and touch? Beside tw.burst.throw: is it told from a thrown stone?")

# The owner on the first: "this is like drummimg with a bamboo on each other". That was a struck body: its lowest partial, at 270 Hz, held
# most of the front and stopped short. So nothing is struck now and nothing sounds under 500 Hz: the stone is grit that splits, all
# noise, and the sign swells up out of it, as a note that starts with the hit would be a knock again.
# The variants differ by which of the sign's three notes leads and how long each stays, given here as (gain, fall): by the gains of `vary`
# alone, four in a row were nearer to each other than those of any kept family.
def rune(sign, sign2, glow):
    return [
        layer("split", noise("pink"), above=1000, below=[(0, 5200), (0.03, 2400)], attack=0.001, hold=0.004, fall=0.045, gain=0, drive=3),
        layer("grit", grains([(0, 1500), (0.05, 700), (0.14, 60), (0.2, 0)], hz=(1000, 3200), fall=(0.003, 0.009), spread=12), at=0.004,
              above=800, below=3800, fall=0.26, gain=-2),
        layer("sign", tone(note("A5"), "triangle"), at=0.008, attack=0.035, hold=0.02, gain=sign[0], fall=sign[1]),
        layer("sign2", tone(note("D6")), at=0.014, attack=0.045, hold=0.02, gain=sign2[0], fall=sign2[1]),
        layer("glow", tone(note("D5")), at=0.008, attack=0.045, hold=0.02, gain=glow[0], fall=glow[1])]


EVEN = rune((-4, 0.24), (-7, 0.22), (-10, 0.24))
RUNE = dict(sound(
    "tw.obelisk.rune", *EVEN,
    heard="f", level="few", seconds=0.29, variants=4, air=-19, drive=2, vary=dict(gain=2, time=14, colour=18),
    listen_for="Is the knock of hollow wood gone? Is it now a small stone sign that goes off, grit first and light after? Is it ever sharp?"),
    steps=[EVEN,
           rune((-7, 0.17), (-4, 0.24), (-13, 0.17)),
           rune((-5, 0.24), (-10, 0.14), (-7, 0.26)),
           rune((-2, 0.15), (-10, 0.13), (-13, 0.15))])

# D3 with D2 under it, struck with a soft hand. The partials are low, few and in the key: meant as a stone that rings, and no bell.
KNELL = sound(
    "tw.obelisk.knell",
    layer("stroke", tone(note("D3")), attack=0.012, hold=0.05, fall=1.5, gain=0),
    layer("under", tone(note("D2")), attack=0.016, hold=0.05, fall=1.2, gain=-5),
    layer("fifth", tone(note("A3")), attack=0.014, hold=0.04, fall=1.2, gain=-9),
    layer("octave", tone(note("D4")), attack=0.01, hold=0.03, fall=1.0, gain=-7),
    layer("hand", noise("pink"), around=[(0, 380), (0.06, 200)], q=0.8, below=900, attack=0.006, hold=0.006, fall=0.12, gain=-8),
    layer("stone", strike(210, hard=0.25), attack=0.005, fall=0.2, gain=-10),
    heard="f", level="few", seconds=1.18, variants=2, air=-17, vary=dict(gain=2.5, time=12, colour=20),
    standing={"LONG": "its brief gives the knell up to 1.2 s: one stroke that rings out"},
    listen_for="Heard every few seconds for minutes: is it soft enough to stay? Does it sit in the music, and is it a stone, no bell?")


def step(number, pitch, at, gain):
    return [layer(f"step{number}", tone(note(pitch), "triangle"), at=at, attack=0.008, hold=0.04, fall=0.4, gain=gain),
            layer(f"wood{number}", strike(note(pitch), MALLET, hard=0.25), at=at, attack=0.003, fall=0.22, gain=gain - 6)]


# The day's hours walked down again, quicker and quicker, to the deep note where it began. Nothing in it is played in reverse.
YESTERDAY = sound(
    "tw.obelisk.yesterday",
    *step(1, "D5", 0.0, -5), *step(2, "C5", 0.22, -4), *step(3, "A4", 0.41, -3), *step(4, "G4", 0.57, -3), *step(5, "F4", 0.70, -2),
    *step(6, "E4", 0.80, -2),
    layer("home", tone(note("D4"), "triangle"), at=0.89, attack=0.01, hold=0.08, fall=0.62, gain=0),
    layer("homelow", tone(note("D3"), "triangle"), at=0.89, attack=0.014, hold=0.08, fall=0.62, gain=-3, drive=3),
    layer("shade", noise("pink"), around=[(0, 900), (0.9, 260), (1.4, 200)], q=0.9, level=[(0, -20), (0.85, 0), (1.45, -60)], attack=0.05,
          gain=-12),
    heard="r", level="few", seconds=1.49, air=-15, drive=1,
    listen_for="Does it say 'back'? Is it told from sig.wave.clear, which falls too?")

# The other telling, without notes: meant as a stone wheel turned back.
YESTERDAY_WHEEL = version(sound(
    "tw.obelisk.yesterday",
    layer("grind", grains([(0, 90), (0.5, 420), (0.95, 700), (1.04, 0)], hz=(220, 900), fall=(0.01, 0.035), spread=14), below=1500,
          level=[(0, -16), (0.9, 0), (1.0, -4), (1.07, -60)], attack=0.03, gain=-3),
    layer("turn", tone([(0, note("D4")), (1.08, note("D3"))], "triangle"), level=[(0, -14), (0.9, 0), (1.0, -3), (1.08, -60)], attack=0.05,
          gain=-7),
    layer("shade", noise("pink"), around=[(0, 1000), (1.08, 260)], q=1.6, level=[(0, -18), (0.9, 0), (1.08, -60)], attack=0.05, gain=-7),
    layer("stop", strike(138, hard=0.3), at=1.09, attack=0.003, hold=0.006, fall=0.26, gain=0),
    layer("seat", tone([(0, 160), (0.06, 82)]), at=1.09, attack=0.004, hold=0.02, fall=0.3, gain=0, drive=6),
    heard="r", level="few", seconds=1.45, air=-17, drive=2,
    listen_for="Against the first take, which is made of notes, and this of stone: which of the two says that the day runs backward?"), "wheel")

# One long slowing and one stop, where ui.refuse has two short taps a tenth of a second apart: what ran drags for a fifth of a second,
# without a gap, and is held.
STOPPED = sound(
    "tw.stopped",
    layer("run", grains([(0, 420), (0.12, 200), (0.21, 90), (0.23, 0)], hz=(300, 1100), fall=(0.008, 0.024), spread=12), below=1700,
          level=[(0, -6), (0.06, 0), (0.19, -2), (0.25, -60)], attack=0.012, gain=-12),
    layer("slow", tone([(0, 370), (0.21, 165)], "saw"), below=[(0, 1200), (0.21, 420)], level=[(0, -8), (0.07, 0), (0.2, -1), (0.26, -60)],
          attack=0.015, gain=-9),
    layer("held", tone([(0, 185), (0.05, 122)]), at=0.2, attack=0.006, hold=0.02, fall=0.2, gain=0, drive=8),
    layer("clamp", noise("pink"), at=0.2, around=[(0, 480), (0.07, 260)], q=0.9, below=1000, attack=0.003, hold=0.012, fall=0.15, gain=-3),
    heard="n", level="few", seconds=0.45, variants=3, air=-21, drive=3, vary=dict(pitch=80, gain=1, time=5, colour=16),
    listen_for="Right after ui.refuse, then alone: are the two told apart? Does it say that a tower stopped, without scolding?")

# The owner asked for a device that comes back on, shorter and rising. tw.stopped's parts in the other order: the hold
# lets go, and what had run down runs up again. 2 dB under its class, as it is good news and may come from several towers at once.
RESUMED = sound(
    "tw.resumed",
    layer("frees", tone([(0, 122), (0.04, 172)]), attack=0.005, hold=0.008, fall=0.11, gain=-3, drive=6),
    layer("lets", noise("pink"), around=[(0, 300), (0.05, 560)], q=0.9, below=1200, attack=0.003, hold=0.006, fall=0.08, gain=-7),
    layer("fast", tone([(0, 165), (0.2, 370)], "saw"), at=0.03, below=[(0, 420), (0.2, 1350)], level=[(0, -12), (0.14, 0), (0.18, -6), (0.25, -60)],
          attack=0.012, gain=0),
    layer("run", grains([(0, 70), (0.12, 220), (0.2, 430), (0.24, 0)], hz=(300, 1200), fall=(0.008, 0.022), spread=12), at=0.03, below=1800,
          level=[(0, -10), (0.15, 0), (0.23, -60)], attack=0.01, gain=-8),
    heard="n", level="few", trim=-2, seconds=0.345, variants=3, air=-24, drive=3, vary=dict(pitch=80, gain=1, time=5, colour=16),
    listen_for="Right after tw.stopped: is it the same device, turned back on? Is it shorter and smaller than the stop?")

SOUNDS = [RICOCHET, EXECUTE, EXECUTE_CLOSED, SNAP, DOOMBITE, BACKLASH, LEAP, SHADOW, RUNE, KNELL, YESTERDAY, YESTERDAY_WHEEL, STOPPED, RESUMED]
