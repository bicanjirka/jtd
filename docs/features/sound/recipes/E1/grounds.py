"""The ground of three levels, alive between two waves: a bolt on the ridge, a worm in the sand and time that runs back over it, energy under the Rift's
crust. Picture and sound read one timetable, so every time in here is a time on the screen and no variant moves it (`vary` holds no time)."""
import math

from kernel import arc, grains, layer, noise, note, sound, tone, version, wander

SWELLS = "it comes out of nothing with the picture, and its place in time is its middle"
WORM_STANDS = {"SHORT": "it lasts as long as the worm crawls, 14 s at the most, so it never comes round",
               "LATE": "the sand heaves up out of nothing", "IDLE": "the sand comes to rest: what is left lies under the loop's own fading"}
RIFT_STANDS = {"LATE": SWELLS, "LONG": "its row's 9 s, the length of the light under the crust",
               "FAINT": "three of them are always heard at once, so each is a third of a bed and is levelled as one"}

# ---- The Storm Ridge: the bolt at 0, the cloud's glow at 1.1 s, dark again at 2.7 s

NEAR = sound(
    "amb.thunder.near",
    layer("crack", noise("pink"), above=260, below=[(0, 4200), (0.05, 1900), (0.3, 700)], attack=0.0015, hold=0.012, fall=0.55, gain=2, drive=4),
    layer("rips", arc([(0, 170), (0.4, 45)], hz=(260, 800), fall=(0.004, 0.014), jitter=0.6, miss=0.25, spread=14), below=2600,
          level=[(0, 0), (0.2, -9), (0.52, -60)], gain=-3, drive=3),
    layer("rock", tone([(0, 120), (0.09, 58)]), attack=0.003, hold=0.03, fall=0.5, gain=-6, drive=6),
    layer("roll", grains(24, hz=(45, 130), fall=(0.2, 0.9), spread=14, rise=0.05), at=0.82, below=240, level=[(0, -24), (0.28, 0), (0.7, -4), (1.88, -13), (3.8, -60)],
          gain=-3, drive=3),
    layer("roll laptop", grains(26, hz=(190, 480), fall=(0.15, 0.8), spread=14, rise=0.05), at=0.82, above=180, below=620,
          level=[(0, -24), (0.28, 0), (0.7, -4), (1.88, -13), (3.8, -60)], gain=-6),
    heard="n", level=("L200", -22), seconds=4.9, variants=3, vary=dict(gain=1.5, colour=10, pitch=60), space="thunder", air=-22,
    listen_for="Meant as a bolt that strikes the board at once and a cloud that answers a second later: is it one crack or several blows, weather or an attack? Beside "
               "sp.thunderstrike and boss.thunder.clap: is it told from both? After ten of them in the rain: does it tire?")

# ---- The Last Hour: the worm, up to 14 s at a time, so the loop is longer than it ever crawls

PUSH = (0.9, 2.3)  # s: how long one push of the body lasts, uneven and shared by every layer

WORM = sound(
    "amb.sand.worm",
    layer("sand", noise({63: -10, 125: -3, 250: 0, 500: -2, 1000: -8, 2000: -17, 4000: -30, 8000: -46}), below=wander(420, 1300, PUSH, "body"),
          level=wander(-9, 0, PUSH, "body"), gain=0, dry=True),
    layer("body", noise("brown"), above=45, below=wander(110, 210, PUSH, "body"), level=wander(-8, 0, PUSH, "body"), gain=1, drive=4, dry=True),
    layer("slides", grains(wander(40, 260, PUSH, "body"), hz=(420, 1500), fall=(0.02, 0.06), spread=18, rise=0.005), below=2000,
          level=wander(-16, 0, PUSH, "body"), gain=-8, dry=True),
    heard="n", level="ambience", loop=17.3, air=None,
    start=(1.4, [layer("swells up", noise("brown"), above=60, below=[(0, 160), (0.9, 420), (1.4, 260)], level=[(0, -26), (0.8, 0), (1.4, -60)], attack=0.05, gain=-26, drive=3)]),
    end=(2.2, [layer("sand closes", noise({125: -8, 250: 0, 500: 0, 1000: -6, 2000: -14, 4000: -28}), below=[(0, 1200), (2.0, 350)], attack=0.12,
                     level=[(0, -6), (0.35, 0), (1.0, -9), (2.1, -60)], gain=-27)]),
    standing=WORM_STANDS,
    listen_for="Meant as sand pushed aside by something huge that crawls: is it sand and weight, or wind, or waves? Is it slow enough, and is there no "
               "monster in it?")

# ---- The Last Hour: time runs back for 5 s, fastest in the middle

BACK = 5.0


def pace(low, high):
    """What follows the speed of time: still at both ends, `high` in the middle."""
    return [(BACK * i / 40, low + (high - low) * math.sin(math.pi * i / 40) ** 2) for i in range(41)]


def turning(low):
    """The level of what runs back: out of nothing, `low` while time is slow, and into nothing again. The kernel cuts off what lies under -60 dB and
    fades what is left, so the end stays over that, or the file would be shorter than the picture."""
    return [(0, -60), *((at, level) for at, level in pace(low, 0) if 0.12 <= at <= BACK - 0.12), (BACK, -42)]


def pitch(low, high):
    return [(at, math.exp(value)) for at, value in pace(math.log(low), math.log(high))]


HOUR_BACK = sound(
    "amb.hour.back",
    layer("sand climbs", noise({125: -14, 250: -6, 500: -2, 1000: 0, 2000: -3, 4000: -12, 8000: -26}, wide=0.7), around=pitch(340, 1150), q=0.6,
          level=turning(-20), gain=0),
    layer("wind drawn in", noise("pink", wide=0.6), around=pitch(170, 620), q=0.8, level=turning(-19), gain=-1, drive=2),
    # Grains that swell and stop: each is a fall of sand heard from its end.
    layer("grains back", grains(pace(3, 90), hz=(500, 1700), fall=(0.05, 0.13), spread=14, wide=0.7, rise=0.002), below=2400, level=turning(-17), gain=-6, reverse=True),
    layer("undertow", noise("brown"), above=50, below=pitch(90, 230), level=turning(-17), gain=-4, drive=4),
    heard="n", level=("L200", -27), seconds=BACK, variants=2, vary=dict(gain=1.5, colour=12), stereo=True, air=None,
    standing={"LATE": SWELLS, "FAINT": "it comes every 20 s under quiet music, so it lies 5 dB under what a rare sound usually has"},
    listen_for="Meant as wind and sand that run backward, fastest in the middle: is it heard as time that turns back, or as a gust? Beside "
               "boss.keeper.turns: the same idea, and clearly the smaller one? Every 20 s: does it tire?")

# ---- The Rift: a swell lasts 9 s, beats every 1.5 s from 0.375 s on, and a new one begins every 3 s

SWELL, BEAT, CREST = 9.0, 1.5, 0.375
STEP = 0.025


def swell(depth, drawn=False, power=1.4, low=-60):
    """The level of a swell: nothing, its height in the middle, nothing; and on it a beat `depth` dB from top to bottom. `drawn`: each beat grows slowly
    and goes at once, as if it were pulled away."""
    points = []
    for i in range(round(SWELL / STEP) + 1):
        now = i * STEP
        whole = 20 * power * math.log10(max(math.sin(math.pi * now / SWELL), 1e-4))
        turn = ((now - CREST - (0.04 if drawn else 0)) / BEAT) % 1  # a crest with a steep far side is heard before its top
        if drawn:
            turn = 0.5 * turn / 0.34 if turn < 0.34 else 0.5 + 0.5 * (turn - 0.34) / 0.66
        beat = depth * (0.5 + 0.5 * math.cos(2 * math.pi * turn) - 1)
        points.append((now, max(low, whole + beat)))
    return points


def arch(low, high):
    """A colour that rises to the middle of a swell and sinks again."""
    return [(SWELL * i / 30, low * (high / low) ** math.sin(math.pi * i / 30)) for i in range(31)]


def trembling(depth, tremor):
    """A swell whose level also trembles, `tremor` dB from top to bottom: slowly as it begins, faster the stronger it is. Three swells 3 s apart add up to an
    even power, as each is a half wave of a sine."""
    turns, points = 0.0, []
    beats = swell(depth, power=1, low=-90)
    for i in range(round(SWELL / TREMBLE) + 1):
        now = i * TREMBLE
        at = min(now / STEP, len(beats) - 1.001)
        beat = beats[int(at)][1] + (beats[int(at) + 1][1] - beats[int(at)][1]) * (at % 1)
        points.append((now, max(-60, beat + tremor * (0.5 * math.cos(2 * math.pi * turns) - 0.5))))
        turns += TREMBLE * (SLOW + (QUICK - SLOW) * math.sin(math.pi * now / SWELL))
    return points


def alive(name):
    """A note that drifts by three cents at the most, in each take by another way: three takes on one note never lock into each other."""
    return wander(note(name) * 0.9983, note(name) * 1.0017, (0.8, 2.2))


TREMBLE, SLOW, QUICK = 0.0125, 3.8, 6.4  # s of a step; times a second


def resting(root, over, gain, rich):
    """One take: a low note, one high over it at `gain`, and the overtones of `rich`."""
    return [layer("root", tone(alive(root)), level=trembling(5, 4), gain=0, drive=4),
            layer("over", tone(alive(over), voices=(-3, 3), wide=0.3), level=trembling(6, 6), gain=gain),
            layer("overtones", tone(alive(rich), "saw", voices=(-4, 4), wide=0.7), above=250, around=arch(300, 640), q=1.4, level=trembling(7, 8), gain=-15)]


# The open fifth D and A of the level's own music, with no third. No two takes share a note, so that three at once are a chord and do not lock into each
# other. The versions differ in one value: how loud the overtones are.
RIFT_ENERGY = dict(sound(
    "amb.rift.swell", steps=[resting("D2", "A3", -3, "A3"), resting("A2", "D4", -5, "D4"), resting("D3", "A4", -9, "D3")],
    heard="n", level=("L200", -33), seconds=SWELL, variants=3, vary=dict(gain=1.5, colour=10), stereo=True, air=None,
    standing=RIFT_STANDS,
    listen_for="This page plays one alone; in the game three overlap, 3 s apart. Meant as energy that vibrates beneath the ground, on the notes of the level's own "
               "music: is it energy, or still a tide? Is there something spiritual in it, or is it a machine that hums? Is it told from amb.rift.ghost? For a "
               "minute under the music: does it rub, or tire?"), order=None)

RIFT_PURE = version(RIFT_ENERGY, "pure")
RIFT_RICH = version(RIFT_ENERGY, "rich", overtones=dict(gain=-3))

RIFT_GHOST = sound(
    "amb.rift.ghost",
    layer("hollow", noise("pink", wide=0.5), around=[(0, 175), (4.5, 150), (9, 105)], q=1.6, level=swell(5.5, drawn=True), gain=0),
    layer("hollow third", noise("pink", wide=0.8), around=[(0, 525), (4.5, 450), (9, 315)], q=1.8, level=swell(6.5, drawn=True), gain=-6),
    layer("cold", noise("pink", wide=0.9), above=600, below=[(0, 1700), (4.5, 1500), (9, 700)], level=swell(8, drawn=True), gain=-17),
    layer("deep", noise("brown"), above=90, below=150, level=swell(4.5, drawn=True), gain=-5, drive=3),
    heard="n", level=("L200", -33), seconds=SWELL, variants=3, vary=dict(gain=1.5, colour=12), stereo=True, air=None,
    standing=RIFT_STANDS,
    listen_for="One alone here, three at once in the game, as amb.rift.swell. Meant as the same ground gone cold, each beat drawn back into the tear: is it told from the "
               "other? Is it hollow, and is no voice heard in it?")

# ---- The Rift: the tear widens for 1.8 s, slow, fast, slow

OPENS = 1.8


def widening(low, high, after):
    """Follows the speed of the widening, then `after`: further points."""
    return [(OPENS * i / 24, low + (high - low) * math.sin(math.pi * i / 24) ** 2) for i in range(25)] + after


RIFT_OPENS = sound(
    "amb.rift.opens",
    layer("tears", arc([(0, 12), (0.9, 52), (1.8, 14)], hz=(100, 300), fall=(0.018, 0.05), jitter=0.4, miss=0.08, spread=10), above=70,
          below=[(0, 300), (0.9, 1100), (1.8, 320)], level=widening(-26, 0, [(2.2, -60)]), gain=0, drive=4),
    layer("crust", noise("pink"), above=110, below=[(0, 240), (0.9, 1300), (1.8, 260)], level=widening(-30, 0, [(2.3, -60)]), gain=-3, drive=3),
    layer("mass", tone([(0, 88), (0.9, 70), (1.8, 60), (3.2, 55)], "triangle"), level=widening(-24, 0, [(3.1, -60)]), gain=-5, drive=7),
    layer("depth below", noise("brown"), at=0.7, above=50, below=[(0, 160), (1.0, 330), (2.6, 110)], level=[(0, -28), (0.9, 0), (1.4, -4), (2.7, -60)], attack=0.05, gain=-3, drive=4),
    layer("stones", grains([(0, 0), (0.5, 9), (1.1, 12), (1.9, 3), (2.1, 0)], hz=(300, 1000), fall=(0.02, 0.06), spread=12, rise=0.004), at=0.4, below=1500,
          attack=0.2, hold=1.4, fall=1.2, gain=-10),
    heard="r", level=("L200", -20), seconds=3.5, air=-20,
    listen_for="Meant as a tear that widens, slow, fast, slow, over a depth: is it the ground that opens, or an enemy? Beside boss.monolith.fall, which came "
               "seconds before: is it clearly the smaller?")

SOUNDS = [NEAR, WORM, HOUR_BACK, RIFT_PURE, RIFT_RICH, RIFT_GHOST, RIFT_OPENS]
