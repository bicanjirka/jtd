"""The Vigil, a paladin who keeps watch: a wick that takes, soft flame, stained glass in lead, plate on mail, one sword. Flame and breath
carry it; its glass is thick, sounds low and is held by lead. No pulse on D, which is the twins' count, and no choir."""
from kernel import arc, grains, layer, noise, note, sequence, sound, strike, tone
from model import part, shot

GLASS = (1, 1.98, 2.83, 3.97)
STEEL = (1, 1.71, 2.42, 3.33, 4.5)
D2, A2, D3, E3, F3, G3, A3, D4, F4, A4 = (note(name) for name in ("D2", "A2", "D3", "E3", "F3", "G3", "A3", "D4", "F4", "A4"))

ARMOUR = ("TrackType: SFX. A knight in heavy plate armor takes one slow step on stone, iron plates shift and settle over chain mail. Close dry recording, "
          "low, short.")
WINDOW = ("TrackType: SFX. A thick stained glass window bursts out of its lead frame, heavy dull panes of glass break and drop. Close dry recording, short, "
          "fast decay.")
LEAD = ("TrackType: SFX. A heavy lead frame is pressed shut around thick glass, one firm dull metal clunk and a short low creak. Close dry recording, short.")
THROWN = ("TrackType: SFX. Heavy pieces of plate armor are thrown off and crash onto a stone floor, dull iron plates clatter and lie still. Close dry "
          "recording, short.")
BAREFOOT = ("TrackType: SFX. A man runs barefoot over stone, quick soft slaps of bare feet. Close dry recording, quiet.")


def wick(name, at, gain=0.0, seconds=0.34):
    """A wick takes: a soft puff of air, and a small flame that flutters after it."""
    return [layer(f"{name} takes", noise("pink"), at=at, around=[(0, 820), (0.05, 560), (seconds, 320)], q=0.8, below=2200, attack=0.007, hold=0.015, fall=seconds, gain=gain),
            layer(f"{name} flutters", grains([(0, 60), (seconds, 25)], hz=(320, 1100), fall=(0.015, 0.05), spread=10, rise=0.005), at=at + 0.02, below=1800, attack=0.01,
                  hold=seconds * 0.3, fall=seconds, gain=gain - 9)]


def brighter(level, high):
    """The louder a flame, the brighter: its cutoff follows its level."""
    return [(time, high * 2 ** (max(db, -24) / 12)) for time, db in level]


def flame(level, gain, name="flame", at=0.0, high=700):
    """A flame that burns on: `level` is its way over time."""
    return [layer(f"{name} burns", noise({63: -8, 125: -2, 250: 0, 500: -3, 1000: -9, 2000: -18, 4000: -30}), at=at, below=brighter(level, high), level=level, attack=0.01, gain=gain),
            layer(f"{name} laps", grains(16, hz=(160, 520), fall=(0.05, 0.16), spread=10, rise=0.02), at=at, below=900, level=level, attack=0.01, gain=gain - 3)]


def pane(name, at, hz, gain=0.0, fall=0.7):
    """A thick pane set in its lead: its note, low and covered, and the lead's dull seat under it."""
    return [layer(f"{name} glass", strike(hz, GLASS, hard=0.36, damp=0.8), at=at, below=1900, attack=0.006, hold=0.02, fall=fall, gain=gain),
            layer(f"{name} lead", noise("pink"), at=at, above=130, below=700, attack=0.003, hold=0.008, fall=0.1, gain=gain - 5, drive=3)]


def light(name, at, hzs, gain, seconds, swell):
    """Light through a coloured window: a soft held chord."""
    return [layer(f"{name} light {i + 1}", tone(hz, "triangle"), at=at, below=1500, attack=swell, hold=seconds * 0.15, fall=seconds, gain=gain - 2 * i)
            for i, hz in enumerate(hzs)]


def sword(name, at, gain=0.0, ring=0.5, ground=0.0, stays=0.55):
    """The one sword, set down on its tip: earth under it, and as much of its steel as `ring` leaves."""
    return [layer(f"{name} steel", strike(D3 * 1.5, STEEL, hard=0.5, damp=0.8), at=at, below=2000, attack=0.002, fall=ring, gain=gain - 3),
            layer(f"{name} tip", noise("pink"), at=at, above=250, below=[(0, 2600), (0.06, 700)], attack=0.002, hold=0.01, fall=0.14, gain=gain),
            layer(f"{name} ground", tone([(0, 118), (0.08, 60)]), at=at, attack=0.004, hold=0.05, fall=stays, gain=gain + ground, drive=7)]


ARRIVE = shot(
    "boss.vigil.arrive", ARMOUR, 1.3, heard="r", level="big", rendered=3, unlined=True, reach=0.3, attack=0.7, fade=0.5, below=2800, drive=2, seeds=(3,),
    parts=[part("second step", ARMOUR, 1.0, at=0.66, over=-3, rendered=3, seeds=(2,), of="boss.vigil.arrive", reach=0.05, fade=0.5, below=2800)],
    added=sound("boss.vigil.arrive.sword",
                layer("breath", noise("pink"), around=[(0, 260), (1.2, 480)], q=0.8, below=1200, level=[(0, -9), (1.1, -4), (1.35, -14), (2.6, -60)], attack=0.01, gain=-14),
                layer("foot", tone([(0, 104), (0.06, 72)]), at=0.65, attack=0.012, hold=0.03, fall=0.2, gain=-9, drive=4),
                layer("sole", noise("pink"), at=0.65, above=120, below=600, attack=0.01, hold=0.02, fall=0.1, gain=-12),
                *sword("sword", 0, 2, 1.1, -9, 0.16), *light("vow", 0.05, (D3, A3), -13, 1.8, 0.25),
                *pane("lead", 1.3, D3, -16, 0.6),
                heard="r", level="big", seconds=2.9, air=-16, drive=2),
    adds="the sword set upright at 0 s and a fifth on D that stays, a held breath, and one light foot at 0.65 s", over=14,
    listen_for="The sword is now set upright as the golden blades burst out; plate and one slow step follow it. Does it go with the picture? Is it still the watch you kept, solemn and not evil?")

CANDLE = sequence(
    "boss.vigil.candle",
    [[*wick("wick", 0, 0, 0.3), layer("prayer", tone(hz, "triangle"), at=0.02, below=1300, attack=0.03, hold=0.05, fall=0.36, gain=-3),
      layer("over", tone(hz * 2, "triangle"), at=0.02, below=1600, attack=0.03, hold=0.05, fall=0.3, gain=-11),
      layer("under", tone(hz / 2), at=0.02, attack=0.03, hold=0.05, fall=0.34, gain=-6)] for hz in (D3, F3, A3, note("C4"), D4)],
    heard="f", level="many", seconds=0.48, air=-20, trim=[-2, -1.5, -1, -0.5, 0],
    standing={"RINGS": "the step of the prayer, meant to be heard as a soft note under the flame",
              "LATER": "one lap of its flame is its loudest moment; the wick takes at once in all five"},
    listen_for="Five in order: does a wick take, each a step higher than the last? After the fifth, do you know that one more is too many? Does it tire?")


def absolution(breath):
    """All six wicks flare as one, and a breath of `breath` seconds is let go."""
    return [*[part for i in range(3) for part in wick(f"wick {i + 1}", 0.012 * i, -3 - i, 0.42)],
            layer("whoomp", noise("brown"), above=70, below=[(0, 700), (0.3, 220)], attack=0.012, hold=0.03, fall=0.4, gain=0, drive=4),
            layer("breath", noise("pink"), at=0.12, around=[(0, 1000), (breath, 300)], q=0.9, below=2000,
                  level=[(0, -24), (breath * 0.25, 0), (breath * 0.6, -7), (breath, -60)], attack=0.03, gain=-7)]


ABSOLVE = sound(
    "boss.vigil.absolve",
    *absolution(1.8), *pane("window", 0.02, D4, -3, 0.9), *pane("window too", 0.34, A4, -7, 1.1), *light("window", 0.2, (D3, A3, D4, F4), -3, 1.7, 0.22),
    heard="n", level="signal", seconds=1.95, air=-17, drive=2,
    listen_for="All you laid on him is gone at once: do six flames flare as one, and does light come through a window? Is it his good and your loss?")

PANES = sound(
    "boss.vigil.panes",
    *absolution(0.8), *light("window", 0.15, (D3, A3, D4), -9, 1.5, 0.2),
    *pane("first", 0.3, D3, -1, 0.6), *pane("second", 0.5, A3, -1, 0.6), *pane("third", 0.69, D4, -1, 0.6), *pane("fourth", 0.85, F4, -1, 0.6), *pane("shut", 1.0, D3, 4, 0.95),
    layer("shut low", tone([(0, 115), (0.07, D2)]), at=1.0, attack=0.004, hold=0.05, fall=0.6, gain=1, drive=6),
    heard="n", level="signal", seconds=2.1, air=-17, drive=2,
    listen_for="The same as absolve, and then panes of glass stand up round him, the last at one second: is a shield heard, and is it stained glass in lead?")

SHIELD = shot(
    "boss.vigil.shield", WINDOW, 0.95, heard="n", level="signal", rendered=3, unlined=True, reach=0.012, fade=0.6, below=2800, drive=4, seeds=(1,),
    added=sound("boss.vigil.shield.lead", layer("lead", noise("pink"), above=120, below=900, attack=0.002, hold=0.02, fall=0.2, gain=0, drive=4),
                layer("pane", strike(D3, GLASS, hard=0.5), below=1800, attack=0.002, fall=0.4, gain=-2),
                layer("low", tone([(0, 125), (0.07, 70)]), attack=0.003, hold=0.03, fall=0.35, gain=0, drive=6),
                heard="n", level="signal", seconds=0.8, air=-19),
    adds="the lead that gives, and the largest pane's own low note", over=-1,
    listen_for="His window bursts outward: do you hear that he can be marked again? Is it stained glass, told from tw.shatter's ice, or is it another shot?")

SECOND = shot(
    "boss.vigil.second", LEAD, 0.9, heard="r", level="big", rendered=3, unlined=True, reach=0.015, fade=0.5, below=2400, drive=4, seeds=(1,),
    added=sound("boss.vigil.second.window", *pane("seated", 0, D3, 1, 0.6), *pane("over it", 0.3, A2, 1, 0.7),
                layer("low", tone([(0, 118), (0.08, 62)]), attack=0.004, hold=0.04, fall=0.3, gain=0, drive=7),
                layer("creaks", arc([(0, 26), (0.45, 58), (0.9, 30)], hz=(240, 620), fall=(0.012, 0.03), jitter=0.2, miss=0.05, spread=6), at=0.36, below=1300, level=[(0, -14), (0.35, 0), (0.85, -60)], attack=0.03, gain=-10, drive=3),
                layer("drawn round", noise("pink"), at=0.06, around=[(0, 240), (0.5, 420), (0.9, 300)], q=1.2, below=900, level=[(0, -12), (0.4, 0), (1.0, -60)], attack=0.03, gain=-6, drive=3),
                heard="r", level="big", seconds=1.55, air=-17, drive=2),
    adds="two low panes seated in it, their short weight, and the lead that creaks as it is drawn round", over=-1,
    listen_for="Lead is drawn round glass for the first time: is it lead and glass, low and firm, and not a chord? Does it say that from now on his prayer is answered with a window?")

MARTYR = shot(
    "boss.vigil.martyr", ARMOUR, 1.1, heard="r", level="big", rendered=3, unlined=True, reach=0.3, attack=0.08, fade=0.15, below=1800, seeds=(3,), of="boss.vigil.arrive",
    parts=[part("thrown", THROWN, 0.85, at=1.19, over=13, rendered=3, seeds=(2,), reach=0.015, fade=0.6, below=2800),
           part("glass", WINDOW, 0.6, at=1.21, over=8, rendered=3, seeds=(3,), of="boss.vigil.shield", reach=0.015, fade=0.7, below=2400),
           part("bare feet", BAREFOOT, 0.62, at=1.76, over=4, rendered=3, seeds=(1,), reach=0.03, fade=0.25, below=900)],
    added=sound("boss.vigil.martyr.flame",
                layer("breath", noise("pink"), around=[(0, 300), (1.12, 900)], q=0.9, below=1800, level=[(0, -20), (0.6, -8), (1.1, 0), (1.18, -60)], attack=0.02, gain=-11),
                *light("prayer", 0.05, (D3, A3), -15, 0.8, 0.5),
                layer("off", noise("pink"), at=1.2, above=250, below=[(0, 3000), (0.1, 900)], attack=0.002, hold=0.02, fall=0.3, gain=0, drive=3),
                layer("low", tone([(0, 125), (0.09, D2)]), at=1.2, attack=0.004, hold=0.07, fall=0.65, gain=1, drive=7),
                *flame([(0, -18), (0.25, -3), (0.45, -8), (0.65, 0), (0.85, -5), (1.0, -1), (1.19, -60)], -10, at=1.2, high=900),
                *[layer(f"sole {i}", tone([(0, 135), (0.05, 95)]), at=at, below=500, attack=0.006, hold=0.015, fall=0.1, gain=-13) for i, at in enumerate((1.79, 2.11))],
                heard="r", level="big", seconds=2.4, air=-17, drive=2),
    adds="a held breath, the throw itself at 1.2 s, and wind on one flame", over=13,
    listen_for="The board stands still: does he cast plate and glass off at one moment, and is he then a man on bare feet with one flame in the wind?")

KNEEL_TAKES = (0.2, 0.66, 1.12, 1.58, 2.04, 2.5)
KNEEL = sound(
    "boss.vigil.kneel",
    *sword("sword", 0, -3, 0.12),
    *[part for i, at in enumerate(KNEEL_TAKES) for part in wick(f"wick {i + 1}", at, -6 + 2.1 * i, 0.4 + 0.03 * i)],
    *flame([(0, -34), (0.6, -21), (1.6, -13), (2.6, -6), (3.3, 0)], -6, high=1300),
    layer("breath", noise("pink"), around=[(0, 260), (3.3, 1150)], q=0.9, below=2200, level=[(0, -34), (1.0, -19), (2.5, -7), (3.3, 0)], gain=-10),
    heard="r", level="signal", loop=3.3, air=None,
    standing={"SEAM CLICK": "a wait of 3 s, stopped before its end: the wrap is never heard", "SEAM CHANGE": "as the wrap is never heard",
              "SEAM HOLE": "as the wrap is never heard", "PULSE": "six wicks take, half a second apart, as they are seen to"},
    listen_for="His sword is in the ground and six wicks take one after another: does it make you hurry? Is it flame and breath only, or is their evenness a count, like the twins'?")

RISES = sound(
    "boss.vigil.rises",
    layer("drawn", noise("pink"), above=300, below=[(0, 2400), (0.12, 900)], attack=0.003, hold=0.02, fall=0.22, gain=2, drive=2),
    layer("whoomp", noise("brown"), above=70, below=[(0, 800), (0.4, 250)], attack=0.005, hold=0.03, fall=0.16, gain=-3, drive=5),
    layer("blade", strike(D3 * 1.5, STEEL, hard=0.6, damp=0.7), below=2400, attack=0.002, fall=0.9, gain=3),
    layer("scrapes", noise("pink"), at=0.04, around=[(0, 480), (0.46, 1500)], q=2.5, below=2600, level=[(0, -14), (0.4, 0), (0.48, -60)], attack=0.02, gain=-6, drive=3),
    *flame([(0, -6), (0.2, -12), (0.6, 0), (0.9, -3), (1.65, -60)], -6, high=1500),
    layer("breath", noise("pink"), at=0.1, around=[(0, 320), (0.5, 950), (1.4, 300)], q=0.9, below=2000, level=[(0, -20), (0.45, 0), (1.5, -60)], attack=0.03, gain=-5),
    *sword("stands", 0.52, 0, 0.9, -7, 0.2),
    heard="r", level="big", seconds=1.75, air=-17, drive=3,
    listen_for="His prayer was heard: do flame, breath and steel say that he stands up again, stronger? Do you know that you were too slow?")

FALL = sound(
    "boss.vigil.fall",
    layer("falls", noise("pink"), around=[(0, 1100), (0.33, 420)], q=1.0, below=2000, level=[(0, -10), (0.3, 0), (0.345, -60)], attack=0.008, gain=-11),
    layer("tip", noise("pink"), at=0.35, above=200, below=[(0, 2400), (0.06, 600)], attack=0.002, hold=0.012, fall=0.16, gain=2),
    layer("steel", strike(D3 * 1.5, STEEL, hard=0.5), at=0.35, below=1400, attack=0.002, fall=0.12, gain=-1),
    layer("earth", tone([(0, 120), (0.08, 56)]), at=0.35, attack=0.004, hold=0.05, fall=0.36, gain=3, drive=7),
    *[part for i in range(6) for part in wick(f"wick {i + 1}", 0.72 + 0.014 * i, -12 - (i % 3), 0.7)],
    *flame([(0, -20), (0.2, 0), (0.8, -5), (2.2, -15), (3.9, -60)], -10, at=0.72, high=800),
    *light("dawn", 0.75, (D3, A3, D4), -10, 3.2, 0.5),
    *pane("pane 1", 0.95, D3, -5, 1.6), *pane("pane 2", 1.35, A3, -6, 1.5), *pane("pane 3", 1.75, D4, -7, 1.5), *pane("pane 4", 2.15, A3, -8, 1.5),
    *pane("pane 5", 2.57, A4, -11, 1.4), *pane("pane 6", 3.0, D3, -7, 1.7),
    heard="r", level="big", seconds=4.85, air=-15, drive=2,
    listen_for="A sword falls out of the dark and stands dead in the earth, then stillness, then six flames and a window that opens pane after pane: is it the "
               "gentlest end of all the bosses?")

SOUNDS = [CANDLE, ABSOLVE, PANES, KNEEL, RISES, FALL]
CUES = [ARRIVE, SHIELD, SECOND, MARTYR]
