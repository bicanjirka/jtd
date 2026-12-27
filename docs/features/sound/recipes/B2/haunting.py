"""The Haunting: heavy cloth with no wind, a cold draught through it that has no chest and no throat, one lamp's hollow tone."""
from kernel import grains, layer, noise, note, rng, sequence, sound, tone, version, wander
from model import part, shot

STIRS = ("TrackType: SFX. A thick heavy wool blanket moves slowly and folds over itself, a soft low rustle of heavy fabric. Close dry "
         "recording, quiet, dark, slow.")
SWEPT = ("TrackType: SFX. A heavy wool blanket is swept away through the air in one quick pull, one soft low fabric whoosh. Close dry recording, "
         "dark, short, fast decay.")
TORN = ("TrackType: SFX. An old heavy linen cloth is torn into long strips, slow coarse low ripping of thick fabric. Close dry recording, dark, "
        "short.")
DROPS = ("TrackType: SFX. A big heavy velvet curtain drops to a stone floor in one heap, one soft heavy fabric thump and the folds settle. Close "
         "dry recording, low, short.")
SIGNAL = {"LOUD": "its row gives it the level of a signal", "LONG": "its row gives it this length"}


def cloth(name, seconds, at=0.0, gain=0.0, low=260, high=900):
    """Heavy folds that rub over each other: soft uneven brushes, no edge."""
    chance, points, now = rng("haunting cloth", name), [(0, -18)], 0.0
    while now < seconds - 0.05:
        step = chance.uniform(0.03, 0.08)
        points += [(now + step * 0.4, chance.uniform(-6, 0)), (now + step, chance.uniform(-16, -9))]
        now += step
    points = [(when, level - 10 * when / seconds) for when, level in points] + [(now + 0.06, -60)]
    return layer(name, noise("pink"), at=at, above=low * 0.6, around=[(0, high), (seconds, low)], q=0.7, below=2000, level=points, attack=0.008, gain=gain)


def drawn_in(name, seconds, at=0.0, gain=0.0, low=280, high=880):
    """The draught goes in: it swells, narrows and is cut off."""
    return [layer(name, noise("pink"), at=at, around=[(0, low), (seconds, high)], q=1.6, below=2400,
                  level=[(0, -22), (seconds * 0.45, -8), (seconds * 0.88, 0), (seconds, -60)], attack=0.012, gain=gain),
            layer(f"{name} under", noise("pink"), at=at, around=[(0, low * 0.6), (seconds, high * 0.5)], q=1.0,
                  level=[(0, -18), (seconds * 0.8, 0), (seconds, -60)], attack=0.012, gain=gain - 5)]


def let_out(name, seconds, at=0.0, gain=0.0, low=250, high=760):
    """The same draught comes out: at once, and thins as it goes."""
    return [layer(name, noise("pink"), at=at, around=[(0, high), (seconds, low)], q=1.5, below=2200,
                  level=[(0, -20), (seconds * 0.14, 0), (seconds * 0.45, -9), (seconds, -60)], attack=0.012, gain=gain),
            layer(f"{name} under", noise("pink"), at=at, around=[(0, high * 0.5), (seconds, low * 0.6)], q=1.0,
                  level=[(0, -20), (seconds * 0.2, 0), (seconds, -60)], attack=0.012, gain=gain - 5)]


def lamp(name, hz, level, at=0.0, gain=0.0):
    """A cold light that hums hollow: odd partials alone, and air blown over the same note."""
    return [layer(name, tone(hz, "square"), at=at, below=620, level=level, attack=0.03, gain=gain),
            layer(f"{name} air", noise("pink"), at=at, around=hz if not isinstance(hz, list) else [(t, f * 3) for t, f in hz], q=9, level=level,
                  attack=0.03, gain=gain - 5)]


ARRIVE = shot(
    "boss.haunting.arrive", STIRS, 2.6, heard="r", level="big", rendered=4, of="boss.haunting.stirs", unlined=True, reach=0.7, fade=0.5, attack=0.08,
    below=2200, drive=3, seeds=(1,),
    added=sound(
        "boss.haunting.arrive.code",
        *drawn_in("draught", 0.92, gain=-12),
        *lamp("lamp", [(0, note("A2") * 0.985), (0.25, note("A2"))], [(0, -24), (0.09, 0), (0.5, -4), (1.4, -13), (2.6, -60)], at=0.86, gain=0),
        *lamp("lamp fifth", note("D3"), [(0, -30), (0.3, -3), (0.9, -8), (2.4, -60)], at=0.9, gain=-6),
        *let_out("cold", 1.6, at=1.0, gain=-8),
        heard="r", level="big", seconds=3.7, air=-15, drive=3),
    adds="a draught drawn in, a hollow lamp on A and D lit at 0.9 s, and the cold after it", over=9,
    listen_for="Cloth where there is no wind, and a lamp that is lit behind it at 0.9 s: is it unease and not fright? Is there no footstep in it?")

def goes(at, over, seeds):
    """The cloth is swept after the draught."""
    return part("goes", SWEPT, 0.36, at=at, over=over, rendered=3, seeds=seeds, reach=0.05, fade=0.6, of="boss.haunting.swept", above=280, below=1900)


# Gone and back are one breath in two halves, 1.5 s apart in the game.
PASSES = shot(
    "boss.haunting.passes", STIRS, 0.45, heard="f", level="few", rendered=4, of="boss.haunting.stirs", unlined=True, reach=0.25, fade=0.4, attack=0.01,
    below=2200, seeds=(1, 3), parts=[goes(0.33, 7, (1, 3))],
    added=sound("boss.haunting.passes.code", *drawn_in("draught", 0.62), heard="f", level="few", seconds=0.8, air=-17),
    adds="a draught that is drawn in, before the cloth goes after it", over=5, standing=SIGNAL,
    listen_for="With boss.haunting.back 1.5 s after it: drawn in here and let out there? Is it cloth and air, and nobody?")

MIST = shot(
    "boss.haunting.mist", STIRS, 0.5, heard="f", level="signal", rendered=4, of="boss.haunting.stirs", unlined=True, reach=0.25, fade=0.4, attack=0.01,
    below=1700, drive=3, seeds=(1,), parts=[goes(0.42, 7, (1,))],
    added=sound(
        "boss.haunting.mist.code",
        *drawn_in("draught", 0.7, low=200, high=640),
        *lamp("taken", [(0, note("D3")), (0.35, note("D3")), (0.95, note("A2"))], [(0, -20), (0.3, -3), (0.6, 0), (1.05, -60)], gain=-3),
        layer("cold", grains([(0, 20), (0.4, 90), (0.9, 30), (1.0, 0)], hz=(700, 1700), fall=(0.03, 0.09), spread=14, rise=0.01), at=0.1, below=2200,
              level=[(0, -14), (0.5, 0), (0.95, -60)], gain=-9),
        heard="f", level="signal", seconds=1.08, air=-15, drive=2),
    adds="the same draught, lower, and the lamp's tone that goes with it from D down to A", over=7, standing=SIGNAL,
    listen_for="After boss.haunting.passes: is it another message, that you let it pass, or only a louder one?")

BACK = shot(
    "boss.haunting.back", SWEPT, 0.6, heard="f", level="few", rendered=3, of="boss.haunting.swept", unlined=True, reach=0.02, fade=0.6, above=280, below=1700,
    seeds=(2, 3),
    added=sound("boss.haunting.back.code", *let_out("draught", 0.7), heard="f", level="few", seconds=0.75, air=-17),
    adds="the draught of boss.haunting.passes, let out", over=1, standing=SIGNAL,
    listen_for="After boss.haunting.passes: the other half of one breath? Is there no body in it?")

WAIL = sound(
    "boss.haunting.wail",
    *let_out("draught", 1.05, gain=-3, low=230, high=600),
    *lamp("call", [(0, note("A2")), (0.22, note("D3")), (0.5, note("D3")), (1.12, note("A2") * 0.97)],
          [(0, -22), (0.2, 0), (0.5, -2), (0.8, -12), (1.12, -60)], gain=-5),
    layer("hollow", noise("pink"), around=[(0, 330), (0.22, 440), (0.5, 440), (1.12, 320)], q=7, level=[(0, -20), (0.2, 0), (0.55, -4), (1.12, -60)],
          attack=0.02, gain=-1),
    cloth("folds", 0.8, at=0.05, gain=-8),
    heard="f", level="signal", seconds=1.18, variants=2, vary=dict(pitch=70, gain=2, time=6, colour=14), air=-14, drive=3, standing=SIGNAL,
    listen_for="As it comes into sight from its second phase on: the same air as its return, now as a call? Is it hollow and not a voice, and would you look "
               "away?")

WAIL_AIR = version(
    WAIL, "air", **{"call": None, "call air": dict(gain=-3), "hollow": dict(gain=1), "draught under": dict(gain=2, below=230)},
    listen_for="Against the first take, which has the lamp's tone in it: here the call is air alone. Which one is the empty hood?")

OPENS = sound(
    "boss.haunting.opens",
    cloth("parts", 0.55, gain=0, low=300, high=1000), cloth("parts again", 0.5, at=0.12, gain=-4, low=240, high=700),
    layer("heavy", noise("brown"), above=60, below=260, attack=0.01, hold=0.08, fall=0.5, gain=-2, drive=5),
    *lamp("looks", [(0, note("A2")), (0.3, note("D3"))], [(0, -20), (0.14, -2), (0.35, 0), (0.8, -6), (1.65, -60)], at=0.05, gain=-1),
    *lamp("looks fifth", note("A3"), [(0, -34), (0.3, -4), (0.6, -4), (1.3, -60)], at=0.15, gain=-10),
    heard="r", level="big", seconds=1.78, air=-15, drive=3,
    listen_for="Folds that part at once and a hollow light behind them: does something look at you?")


def grave(name, at, gain, low, high, length=0.75):
    """One of them: earth and cloth, then a small breath out."""
    return [layer(f"{name} earth", grains([(0, 160), (length * 0.16, 25), (length * 0.33, 0)], hz=(160, 520), fall=(0.02, 0.07), spread=12), at=at, below=900, fall=0.8,
                  gain=gain - 3),
            cloth(f"{name} cloth", length * 0.55, at=at, gain=gain - 1, low=low, high=high),
            *let_out(f"{name} breath", length, at + 0.03, gain, low, high)]


def risen(times, gain=0.0):
    chance = rng("boss.haunting.shades", len(times))
    return [each for i, at in enumerate(times) for each in grave(f"grave {i}", at, gain - (0 if i == 0 else chance.uniform(0, 5)),
                                                                 chance.uniform(200, 330), (1050, 600, 860, 480)[i % 4], 0.17)]


SHADES = sequence(
    "boss.haunting.shades",
    [[*grave("grave 0", 0.0, 0, 240, 700), layer("ground", noise("brown"), above=50, below=170, attack=0.008, hold=0.05, fall=0.6, gain=-4, drive=5),
      *lamp("small light", note("D3"), [(0, -26), (0.4, 0), (1.5, -60)], at=0.2, gain=-11)],
     [*risen((0, 0.1, 0.17, 0.28, 0.34, 0.44, 0.5, 0.6)),
      layer("ground", noise("brown"), above=50, below=190, attack=0.008, hold=0.3, fall=1.0, gain=-11, drive=5),
      *drawn_in("away", 1.0, at=0.75, gain=-10), *let_out("drift", 1.7, at=1.1, gain=-9),
      *lamp("small lights", note("D3"), [(0, -26), (0.5, 0), (2.2, -60)], at=0.5, gain=-10)]],
    heard="r", level="big", seconds=2.95, air=-15, drive=3, trim=[-5, 0],
    listen_for="Take 1 is one grave, take 2 is eight within half a second: many graves one after another, or one long rustle? "
               "Does it say that every place you left is paid for now?")

EMPTY = sound(
    "boss.haunting.empty",
    layer("lamp", tone(wander(note("D3") * 0.996, note("D3") * 1.004, (0.6, 2.2)), "square"), below=560, level=wander(-5, 0, (0.7, 2.4), "flame"),
          gain=0),
    layer("lamp air", noise("pink"), around=note("D3") * 3, q=7, level=wander(-7, 0, (0.5, 1.8), "flame"), gain=-4),
    layer("low lamp", tone(wander(note("A2") * 0.997, note("A2") * 1.003, (0.8, 2.5)), "triangle"), level=wander(-9, -1, (0.9, 2.6)), gain=-5),
    layer("room", noise("pink"), above=120, below=wander(420, 800, (0.8, 2.4)), level=wander(-5, 0, (0.8, 2.2)), gain=-4),
    heard="r", level="loop", loop=7.9, air=None,
    standing={"LONE BAND": "the lamp's own hollow tone, D3 and its odd partials, meant to stand alone in the room"},
    listen_for="After a minute: a lamp left on in an empty room, or a hum you want gone? Do you know that it is not dead?")

LAST = shot(
    "boss.haunting.last", STIRS, 1.2, heard="r", level="big", rendered=4, of="boss.haunting.stirs", unlined=True, reach=0.9, fade=0.12, attack=0.06,
    above=160, below=2000, drive=4, seeds=(2,),
    parts=[part("torn", TORN, 1.1, at=1.2, over=5, rendered=3, seeds=(1,), reach=0.35, fade=0.5, of="boss.haunting.torn", slow=2, below=2000)],
    added=sound(
        "boss.haunting.last.code",
        *drawn_in("draught", 1.18, gain=-9),
        layer("rends", noise("pink"), at=1.2, around=[(0, 820), (0.4, 420)], q=0.7, below=2200, attack=0.004, hold=0.03, fall=0.55, gain=3),
        layer("thump", noise("brown"), at=1.2, above=55, below=240, attack=0.005, hold=0.08, fall=0.6, gain=4, drive=6),
        *lamp("burns", [(0, note("A2")), (0.12, note("D3"))], [(0, -12), (0.06, 0), (0.6, -4), (1.18, -60)], at=1.2, gain=0),
        *lamp("burns fifth", note("A3"), [(0, -16), (0.08, 0), (0.4, -6), (1.1, -60)], at=1.2, gain=-7),
        heard="r", level="big", seconds=2.4, air=-16, drive=3),
    adds="the draught drawn in to 1.2 s, a dull thump there and the lamp that burns through on D and A", over=12,
    listen_for="The hood is worn again, and at 1.2 s the cloth tears and the lamp burns through it: is it the same being, with less left to hide it?")


def light(name, hz, at, gain):
    """A corpse light: it comes up out of the ground and goes out."""
    return lamp(name, [(0, hz * 0.96), (0.35, hz)], [(0, -34), (0.3, 0), (0.55, -5), (0.8, -60)], at=at, gain=gain)


FALL = shot(
    "boss.haunting.fall", DROPS, 1.3, heard="r", level="big", rendered=3, unlined=True, reach=0.1, fade=0.6, below=2600, drive=4, seeds=(2,),
    added=sound(
        "boss.haunting.fall.code",
        layer("heap", noise("brown"), at=0.1, above=50, below=230, attack=0.006, hold=0.05, fall=0.5, gain=2, drive=6),
        *let_out("cold", 3.2, at=0.3, gain=-8, low=180, high=620),
        *light("light 1", note("D3"), 1.0, -7), *light("light 2", note("A3"), 1.65, -9), *light("light 3", note("F3"), 2.2, -10),
        *light("light 4", note("D4"), 2.8, -16), *light("light 5", note("A3"), 3.6, -21), *light("light 6", note("D3"), 4.6, -22),
        heard="r", level="big", seconds=5.8, air=-14, drive=2),
    adds="the heap's weight at 0.1 s, the cold that goes out, and six small hollow lights, each softer than the last", over=5,
    standing={"RINGS": "the small lights, which are notes and are meant to stand alone in the cold"},
    listen_for="The cloth drops, for nobody held it up; then the cold, and lights that go out one by one: does the last light at 4.7 s end it, "
               "or come after the end?")

HELD = sound(
    "boss.haunting.held",
    layer("rip", grains([(0, 260), (0.12, 120), (0.26, 0)], hz=(520, 1500), fall=(0.008, 0.03), spread=10), below=2300, attack=0.002, fall=0.32, gain=0),
    cloth("caught", 0.34, gain=-2, low=300, high=1100),
    layer("tug", noise("brown"), above=70, below=280, attack=0.004, hold=0.03, fall=0.22, gain=-3, drive=5),
    *lamp("flinches", [(0, note("D3")), (0.1, note("D3") * 0.97), (0.42, note("A2"))], [(0, -14), (0.03, 0), (0.16, -9), (0.45, -60)], gain=-7),
    heard="f", level="few", seconds=0.6, variants=2, vary=dict(pitch=60, gain=2, time=5, colour=14), air=-16, drive=2,
    listen_for="Once on each stretch, as it is hurt enough there: a short tear and a lamp that flinches. Does it say that this stretch is yours?")

HEALS = sound(
    "boss.haunting.heals",
    *drawn_in("home", 0.3, gain=-6, low=300, high=700),
    *lamp("fed", [(0, note("A2")), (0.24, note("A2")), (0.32, note("D3"))], [(0, -26), (0.2, -8), (0.3, 0), (0.46, -8), (0.76, -60)], gain=-5),
    *lamp("burns higher", [(0, note("D3")), (0.28, note("D3")), (0.36, note("A3"))], [(0, -40), (0.22, -14), (0.32, 0), (0.5, -7), (0.78, -60)], gain=0),
    *lamp("fed below", note("D2"), [(0, -30), (0.25, -6), (0.33, 0), (0.7, -60)], gain=-12),
    heard="f", level="few", seconds=0.82, variants=2, vary=dict(pitch=40, gain=2, time=4, colour=12), air=-15, drive=3, standing=SIGNAL,
    listen_for="A Shade that got through goes home and the lamp burns higher: is it plainly bad news, and another thing than a Shade that dies?")

SOUNDS = [WAIL, WAIL_AIR, OPENS, SHADES, EMPTY, HELD, HEALS]
CUES = [ARRIVE, PASSES, MIST, BACK, LAST, FALL]
