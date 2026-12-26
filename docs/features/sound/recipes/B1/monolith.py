"""The Monolith, going home into the tear it came from. Its things: one very old stone, low and resonant, that groans as it moves; and the light in it, a
wide soft chord on D of which more is heard each time it opens: D and A, then E, then B over them. Only its fall closes the chord on D."""
from kernel import STONE, arc, grains, impulse, layer, noise, note, sound, strike, tone, wander
from model import part, shot

CRACK = ("TrackType: SFX. One huge old standing stone splits, a single deep hard crack through solid rock with a hollow low boom inside. Close dry outdoor "
         "recording, powerful, fast decay.")
SLAB = ("TrackType: SFX. A heavy stone slab slides shut into its place, one short low grind and a deep dull thud. Close dry recording, very short, fast "
        "decay.")


def stone(name, hz=62, at=0.0, gain=0.0, fall=1.4, hard=0.35, attack=0.003, **shape):
    """The one stone, sounding whole: dense low partials and no note."""
    return layer(name, strike(hz, STONE, hard=hard, damp=0.8), at=at, attack=attack, hold=0.03, fall=fall, below=1300, gain=gain, drive=5, **shape)


def groan(name, level, gain, at=0.0, rate=wander(26, 38, hold=(0.15, 0.5)), below=520, **shape):
    """Stone that moves on stone: it sticks and gives, some thirty times a second, and the whole of it answers."""
    return layer(name, arc(rate, hz=(90, 240), fall=(0.02, 0.05), jitter=0.22, miss=0.04, spread=7), at=at, above=70, below=below, level=level, attack=0.04,
                 gain=gain, drive=4, **shape)


def light(pitch, level, gain, at=0.0, below=1100, label=""):
    """One note of the light: soft, with no edge, and never quite still."""
    hz = note(pitch)
    return layer(f"light {pitch}{label}", tone(wander(hz * 0.997, hz * 1.003, hold=(0.3, 1.0)), "triangle", voices=(-6, 0, 5)), at=at, level=level, attack=0.05,
                 below=below, gain=gain, drive=1)


def rests(name, at, gain, over=0.5):
    """A very great weight that comes to rest, with no knock."""
    return layer(name, tone([(0, 74), (over, 55), (over + 1.2, 52)], "triangle"), at=at, attack=over, hold=0.15, fall=1.5, gain=gain, drive=8)


ARRIVE = sound(
    "boss.monolith.arrive",
    rests("weight", 0.72, 0, over=0.52),
    layer("ground", noise("brown"), at=0.62, above=55, below=[(0, 200), (0.6, 560), (1.8, 200)], attack=0.55, hold=0.1, fall=1.3, gain=1, drive=6),
    groan("groan", [(0, -5), (0.6, -2), (1.2, 0), (2.4, -2), (3.0, -9), (3.8, -60)], 7, at=0.0,
          rate=[(0, 37), (1.2, 31), (2.4, 26), (3.7, 21)], below=[(0, 520), (1.2, 900), (3.7, 380)]),
    layer("answers", noise("pink"), at=0.7, around=[(0, 330), (1.6, 270)], q=3, attack=0.5, hold=0.9, fall=2.0, gain=0, drive=3),
    layer("small stones", grains([(0, 3), (0.7, 13), (1.4, 8), (2.4, 2), (2.6, 0)], hz=(420, 1300), fall=(0.015, 0.05), spread=13, rise=0.004), at=0.55, below=1800,
          attack=0.3, hold=1.4, fall=2.4, gain=-12),
    light("D3", [(0, -24), (0.9, 0), (1.5, -5), (2.6, -60)], -15, at=1.0, below=700),
    heard="r", level="big", seconds=3.9, air=-17, drive=2, standing={"LATE": "it swells out of nothing, as every entrance does"},
    listen_for="Meant as a very great weight that comes to rest without a knock, with one long groan of stone: is it old and patient, and no threat? Beside "
               "boss.colossus.arrive: a stone that rests and an iron foot that steps, or twice the same rumble?")

TEAR = sound(
    "boss.monolith.tear",
    light("D3", [(0, -30), (1.0, 0), (1.6, -3), (3.1, -60)], 0, at=0.4, below=900),
    light("A3", [(0, -36), (1.2, 0), (1.7, -4), (3.0, -60)], -4, at=0.45, below=1200),
    layer("call", noise("pink"), at=0.3, around=[(0, 330), (1.2, 620), (2.9, 300)], q=1.2, level=[(0, -30), (1.1, 0), (1.7, -5), (3.0, -60)], attack=0.05, gain=-4),
    groan("answer", [(0, -26), (0.8, 0), (1.5, -4), (2.9, -60)], 0, at=3.75, rate=[(0, 33), (1.0, 30), (2.9, 23)], below=[(0, 320), (0.8, 640), (2.9, 260)]),
    layer("answer low", tone([(0, 66), (1.2, 58), (2.9, 54)], "triangle"), at=3.75, level=[(0, -24), (0.9, 0), (1.5, -4), (2.9, -60)], attack=0.05, gain=-3, drive=6),
    layer("air", noise("pink"), above=120, below=520, level=wander(-5, 0, (0.8, 2.4)), gain=-19),
    heard="r", level="loop", loop=7.7, air=None,
    standing={"PULSE": "one call and one answer in a round: they are what its row asks for"},
    listen_for="Meant as a call from the tear and, a breath later, the stone's answer: do the pauses sound meant? For a minute: does it draw you, "
               "or does it nag?")

THROUGH = sound(
    "boss.monolith.breaks.through",
    layer("crack", noise("pink"), above=160, below=[(0, 3400), (0.1, 1000)], attack=0.002, hold=0.015, fall=0.3, gain=1, drive=4),
    stone("stone", 78, gain=2, fall=1.0, hard=0.45),
    layer("low", tone([(0, 118), (0.12, 57)]), attack=0.004, hold=0.1, fall=1.0, gain=2, drive=7),
    groan("parts", [(0, 0), (0.3, -4), (1.0, -60)], -6, at=0.08, rate=[(0, 42), (1.0, 24)], below=700),
    light("D3", [(0, -20), (0.5, 0), (0.95, -4), (1.6, -60)], -3, at=0.12, below=2000),
    light("A3", [(0, -22), (0.55, 0), (0.95, -4), (1.6, -60)], -2, at=0.14, below=2200),
    light("E4", [(0, -24), (0.6, 0), (0.95, -5), (1.6, -60)], -6, at=0.16, below=2200),
    heard="r", level="big", seconds=1.75, air=-17, drive=3)

# The shutting is what is heard: grind and light are there in full for a tenth of a second, and stop together as the slab seats.
HOME = sound(
    "boss.monolith.skin.home",
    layer("slides", grains(170, hz=(260, 900), fall=(0.006, 0.02), spread=8), above=180, below=2200, level=[(0, -8), (0.07, 0), (0.085, -60)], gain=0, drive=4),
    light("D3", [(0, 0), (0.075, 0), (0.095, -26), (0.8, -60)], 2, below=[(0, 1800), (0.075, 1800), (0.1, 220)]),
    light("A3", [(0, 0), (0.075, 0), (0.095, -60)], 1, below=2000),
    light("E4", [(0, 0), (0.075, 0), (0.095, -60)], -2, below=2200),
    layer("seats", impulse(170), at=0.08, fall=0.03, gain=1, drive=4),
    stone("slab", 150, at=0.08, gain=1, fall=0.22, hard=0.55),
    layer("behind it", tone(note("D2") * 1.5, "triangle"), at=0.09, attack=0.01, hold=0.05, fall=0.6, below=300, gain=-10, drive=5),
    heard="n", level="signal", seconds=0.95, air=-26, drive=3)

OPENS = sound(
    "boss.monolith.opens",
    groan("strains", [(0, -14), (0.7, -5), (1.14, 0), (1.22, -60)], -3, rate=[(0, 22), (1.2, 44)], below=[(0, 320), (1.2, 900)]),
    layer("holds", tone([(0, 58), (1.18, 66)], "triangle"), level=[(0, -14), (1.12, 0), (1.22, -60)], attack=0.03, gain=-2, drive=7),
    light("D3", [(0, -24), (1.0, -4), (1.15, 0), (1.22, -60)], -13, below=500, label=" within"),
    stone("leaf", 70, at=1.2, gain=1, fall=0.8, hard=0.35, attack=0.008),
    layer("swings", tone([(0, 112), (0.14, note("D2"))]), at=1.2, attack=0.008, hold=0.12, fall=0.9, gain=1, drive=6),
    layer("air", noise("pink"), at=1.2, around=[(0, 420), (0.25, 900), (1.1, 420)], q=0.7, below=2200, level=[(0, -8), (0.1, 0), (0.5, -8), (1.15, -60)],
          attack=0.008, gain=-1, drive=2),
    *[light(pitch, [(0, -14), (0.12, 0), (0.7, -3), (1.18, -60)], gain, at=at, below=2200) for pitch, gain, at in (
        ("D3", 3, 1.2), ("A3", 3, 1.2), ("E4", 1, 1.21), ("B4", -4, 1.22))],
    groan("gate", [(0, -18), (0.5, 0), (0.8, -3), (1.15, -60)], -8, at=1.23, rate=[(0, 24), (1.1, 32)], below=430),
    heard="r", level="big", seconds=2.4, air=-17, drive=2,
    listen_for="Meant as the last leaf of a stone that swings aside at 1.2 s, with a wide gold light behind it: is it almost beautiful? Does the chord hang open, "
               "as if something is still to come? Beside boss.monolith.breaks: is it the same light, and more of it?")

# Three stones, one after another and each as long as it takes: none begins or ends with an edge.
DRAGS = [(0, -40), (0.45, -14), (0.75, 0), (0.95, -2), (1.25, -15), (1.62, -1), (1.85, -3), (2.15, -16), (2.65, -1), (2.9, -4), (3.5, -60)]

FALL = sound(
    "boss.monolith.fall",
    stone("lets go", 74, gain=-6, fall=0.9, attack=0.012),
    light("D3", [(0, -6), (0.3, 0), (1.0, -3), (2.4, 0), (2.68, -60)], -5, below=[(0, 1300), (1.2, 900), (2.4, 1700)]),
    light("A3", [(0, -6), (0.3, 0), (1.0, -3), (2.4, 0), (2.68, -60)], -7, below=[(0, 1500), (1.2, 900), (2.4, 1900)]),
    light("E4", [(0, -8), (0.35, 0), (1.0, -4), (2.4, -1), (2.68, -60)], -10, below=1900),
    layer("stones hang", grains([(0, 12), (0.5, 8), (1.1, 2), (1.2, 0)], hz=(380, 1200), fall=(0.02, 0.06), spread=13, rise=0.004), at=0.03, below=1700, fall=3, gain=-9),
    layer("breath in", noise("pink"), at=0.95, around=[(0, 230), (1.4, 820), (1.72, 520)], q=0.8, below=1800, level=[(0, -28), (0.8, -9), (1.42, 0), (1.6, -3), (1.74, -60)],
          attack=0.05, gain=-2, drive=3),
    layer("draws", tone([(0, 52), (1.7, 70)], "triangle"), at=0.95, level=[(0, -24), (1.4, 0), (1.74, -60)], attack=0.05, gain=-3, drive=7),
    layer("shuts", tone([(0, 124), (0.12, note("D2")), (1.5, note("D2"))]), at=2.69, attack=0.008, hold=0.1, fall=0.9, gain=4, drive=7),
    stone("closed", 66, at=2.69, gain=3, fall=1.3, attack=0.006),
    layer("hush", noise("pink"), at=2.69, around=[(0, 620), (0.4, 240)], q=0.7, below=1700, attack=0.006, hold=0.04, fall=0.6, gain=1, drive=3),
    light("D3", [(0, -6), (0.1, 0), (0.5, -7), (1.6, -60)], -4, at=2.69, below=[(0, 1200), (1.6, 350)], label=" closes"),
    light("A3", [(0, -6), (0.1, 0), (0.5, -8), (1.5, -60)], -4, at=2.69, below=[(0, 1300), (1.5, 450)], label=" closes"),
    light("D4", [(0, -6), (0.1, 0), (0.4, -7), (1.3, -60)], -7, at=2.69, below=[(0, 1300), (1.3, 500)], label=" closes"),
    groan("dragged home", DRAGS, -5, at=3.0, rate=wander(20, 30, hold=(0.3, 0.8)),
          below=[(0, 720), (3.5, 380)]),
    layer("under it", noise("brown"), at=3.0, above=60, below=[(0, 300), (3.5, 170)], level=DRAGS,
          attack=0.1, gain=-9, drive=5),
    heard="r", level="big", seconds=6.55, air=-16, drive=2,
    listen_for="Meant as a stone that is taken home, and no death: do its stones hang, does the rift breathe in, and is it shut at 2.7 s for good? Does the slow drag "
               "after it move you, or is it too long?")

CUES = [
    shot("boss.monolith.breaks", CRACK, 1.4, heard="r", level="big", rendered=3, unlined=True, reach=0.02, fade=0.65, below=3200, drive=7, seeds=(1,),
         added=THROUGH, adds="the weight of the stone, and the first of the light", over=1,
         listen_for="Meant as a crack through a hill with light where stone should be: is the light heard after the crack? Beside boss.landslide.breaks: is this one "
                    "stone, hollow, and not rubble?"),
    shot("boss.monolith.skin", SLAB, 0.3, heard="n", level="signal", rendered=3, unlined=True, reach=0.08, fade=0.6, above=160, below=2600, drive=4, seeds=(1,),
         added=HOME, adds="the slide, the seat and the light it shuts in", over=5,
         listen_for="Under a Mortar's fire: do you hear that something shut, or one more blast? Half a second after boss.monolith.breaks: do the two make one line?")]

SOUNDS = [ARRIVE, TEAR, OPENS, FALL]
