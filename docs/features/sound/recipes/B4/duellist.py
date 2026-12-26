"""The Untouchable, a duellist: one long thin blade with a body to its ring, a boot, a cape, felt, and the stillness between them. The towers'
dodges are air alone, so each stroke here has steel in it; none has a boom."""
from kernel import grains, layer, noise, note, sound, strike, tone
from model import part, shot

DRAW = ("TrackType: SFX. A long sword is drawn slowly out of a leather scabbard, one smooth low scrape of steel. Close dry recording, soft.")
CAPE = ("TrackType: SFX. A heavy cloak of thick cloth swings round and settles, one soft low flap of fabric and a rustle. Close dry recording, "
        "short, dark.")
APART = ("TrackType: SFX. A thick stone pillar that was cut clean through slides apart slowly, stone grates on stone and the upper half drops to "
         "the ground with a dull thud. Close dry recording, low.")
GRATES = ("TrackType: SFX. The upper half of a cut stone pillar slides slowly down over the lower half, stone grates evenly on stone without a pause. "
          "Close dry recording, low, rough.")
BLADE = (1, 1.98, 2.74, 4.1, 5.3)
A3, D4, A4 = note("A3"), note("D4"), note("A4")


def cape(name, at, most, over, seeds, **more):
    return part(name, CAPE, most, at=at, over=over, rendered=3, seeds=seeds, of="boss.duellist.cape", **more)


def ring(name, at, hz=A4, gain=0.0, fall=0.8, hard=0.42):
    """The blade sounds: its own note, a few partials that die sooner, and a body an octave down."""
    return [layer(f"{name} blade", strike(hz, BLADE, hard=hard, damp=0.5), at=at, below=3000, attack=0.002, hold=0.01, fall=fall, gain=gain),
            layer(f"{name} body", tone(hz / 2, "triangle"), at=at, below=900, attack=0.004, hold=0.02, fall=fall * 0.6, gain=gain - 5, drive=2)]


def stroke(name, at, gain=0.0, hz=D4, opens=0.045):
    """One cut: the air opens and shuts within 0.1 s, and the blade that did it is heard in it. The air opens for `opens` before the cut: 0 where the
    picture strikes at once."""
    before = [[(0, 420)], [(0, -30)]] if opens else [[], []]
    return [layer(f"{name} air", noise("pink"), at=at - opens, around=[*before[0], (opens, 1700), (opens + 0.085, 480)], q=0.9, below=3200,
                  level=[*before[1], (opens, 0), (opens + 0.03, -9), (opens + 0.145, -60)], attack=0.004, gain=gain, drive=2),
            layer(f"{name} edge", strike(hz * 2, BLADE, hard=0.5, damp=0.6), at=at, above=250, below=3000, attack=0.0015, fall=0.4, gain=gain - 4),
            layer(f"{name} steel", tone([(0, hz * 1.12), (0.05, hz)], "triangle"), at=at, below=1200, attack=0.002, hold=0.012, fall=0.28, gain=gain - 3, drive=3)]


def scrape(name, at, seconds, level, gain=0.0, low=430, high=1050):
    """Steel along the mouth of a scabbard: a rough edge and the blade's note in it, which rises as the free part grows longer."""
    return [layer(f"{name} edge", noise("pink"), at=at, around=[(0, low), (seconds, high)], q=2.2, below=2600, level=level, attack=0.01, gain=gain, drive=3),
            layer(f"{name} grain", grains([(0, 70), (seconds, 190)], hz=(low, high * 1.4), fall=(0.006, 0.018), spread=10), at=at, below=2400, level=level, attack=0.01, gain=gain - 5),
            layer(f"{name} note", tone([(0, low * 0.51), (seconds, high * 0.42)], "triangle"), at=at, below=1500, level=level, attack=0.01, gain=gain - 7, drive=2)]


def boot(name, at, gain=0.0):
    """One boot set down with care: leather, a heel, no more weight than a man's."""
    return [layer(f"{name} heel", tone([(0, 175), (0.03, 92)]), at=at, attack=0.002, hold=0.015, fall=0.2, gain=gain, drive=5),
            layer(f"{name} leather", noise("pink"), at=at, around=[(0, 620), (0.06, 330)], q=0.8, below=1500, attack=0.003, hold=0.01, fall=0.13, gain=gain - 2)]


def dull(name, at, gain=0.0, hz=310):
    """Steel held fast: a clack that has no ring left."""
    return [layer(f"{name} clack", strike(hz, BLADE, hard=0.55, damp=1.6), at=at, below=1900, attack=0.0015, hold=0.006, fall=0.12, gain=gain, drive=3),
            layer(f"{name} knock", noise("pink"), at=at, around=[(0, 760), (0.05, 380)], q=0.8, below=1900, attack=0.0015, hold=0.004, fall=0.1, gain=gain - 1, drive=2)]


def felt(name, at, gain=0.0):
    """A wide hat that comes down: soft all round, no edge."""
    return [layer(f"{name} brim", noise("pink"), at=at, around=[(0, 330), (0.15, 210)], q=0.8, below=900, attack=0.012, hold=0.02, fall=0.26, gain=gain, drive=2),
            layer(f"{name} drops", tone([(0, 128), (0.08, 86)]), at=at, attack=0.012, hold=0.01, fall=0.2, gain=gain - 2, drive=4)]


def cloth(name, at, seconds, gain=0.0):
    """A cape in slow air."""
    return layer(f"{name} cloth", noise("pink"), at=at, around=[(0, 260), (seconds * 0.35, 520), (seconds, 240)], q=0.8, below=1500,
                 level=[(0, -24), (seconds * 0.3, 0), (seconds * 0.5, -9), (seconds * 0.65, -4), (seconds, -60)], attack=0.015, gain=gain, drive=2)


ARRIVE = shot(
    "boss.duellist.arrive", DRAW, 0.6, heard="r", level="big", rendered=3, of="boss.duellist.draw", unlined=True, slow=3, reach=0.01, attack=0.004, fade=0.95, below=3400, drive=3, seeds=(3,),
    parts=[cape("cape", 0.2, 1.4, -13, (3,), reach=0.3, attack=0.03, fade=0.5, below=1800)],
    # Nothing swells after the cut: steel that rises is the stance's, and means that a stroke is coming.
    added=sound("boss.duellist.arrive.cut", *stroke("cut", 0, 0, opens=0), *ring("left", 0.01, A4, -6, 1.6), cloth("swings", 0.1, 1.0, -12), *boot("stands", 1.22, -14),
                heard="r", level="big", seconds=2.4, air=-16, drive=2),
    adds="the cut at 0 s and its ring, the air of the cape, and the last boot", over=2,
    listen_for="The cut now falls as the blade of light crosses the board; the blade only rings out and the cape settles. Does it go with the picture? Is it still the greeting you kept, one thin blade and a vain man?")

RISES = [(0, -13), (0.4, -5), (0.75, 0), (0.95, 0)]

STANCE = sound(
    "boss.duellist.stance",
    *boot("sets", 0.0, 1),
    *scrape("raised", 0, 0.95, RISES, 0, 360, 900),
    layer("held", tone([(0, note("A2")), (0.75, note("D3")), (0.95, note("D3"))], "saw"), below=[(0, 260), (0.75, 900), (0.95, 900)], level=RISES, gain=-6, drive=3),
    heard="f", level="few", loop=0.95, air=None, drive=3,
    standing={name: "a wind-up: it rises through its whole length and is cut before it could come round"
              for name in ("SEAM CLICK", "SEAM CHANGE", "SEAM HOLE", "PULSE", "LOUDER", "REPEAT", "SHORT", "LONE BAND")},
    listen_for="Every 8 seconds, with boss.duellist.ready or .broken right after it: do you know at once that he is raising the blade, and that you have less than a second?")

READY = sound(
    "boss.duellist.ready",
    *ring("one more", 0, A4, 0, 0.55, 0.4),
    layer("steps out", noise("pink"), around=[(0, 380), (0.07, 900), (0.2, 420)], q=0.8, below=2000, level=[(0, -12), (0.05, 0), (0.24, -60)], attack=0.006, gain=-8),
    layer("answer", strike(D4, BLADE, hard=0.3, damp=0.6), at=0.075, below=2000, attack=0.004, fall=0.42, gain=-8),
    heard="f", level="few", seconds=0.58, variants=2, air=-19, vary=dict(pitch=0, gain=2, time=8, colour=12),
    listen_for="A single light ring of steel: does it say that there is one more of him? Beside boss.pilgrim.toll: is it steel or a handbell?")

BROKEN = sound(
    "boss.duellist.broken",
    *dull("knocked", 0, 0, 294), *dull("aside", 0.085, -6, 220),
    layer("slips", noise("pink"), at=0.02, around=[(0, 900), (0.2, 330)], q=1.8, below=2000, level=[(0, -6), (0.03, 0), (0.22, -60)], attack=0.004, gain=-8, drive=2),
    layer("falters", tone([(0, D4), (0.18, note("A2"))], "triangle"), at=0.01, below=900, attack=0.004, hold=0.03, fall=0.24, gain=-6, drive=3),
    *boot("stumbles", 0.23, -4),
    heard="n", level="signal", seconds=0.57, variants=2, air=-20, drive=3, vary=dict(pitch=90, gain=2, time=8, colour=12),
    listen_for="Right after boss.duellist.stance: did you make him falter? Is the second knock a stumble? Is the blade knocked aside with no ring, so that it is told at once from boss.duellist.ready?")

GUARD = sound(
    "boss.duellist.guard",
    *ring("first", 0, D4, 0, 0.8, 0.5), *ring("second", 0.035, A4, -2, 0.7, 0.5),
    layer("meet", noise("pink"), above=350, below=[(0, 3400), (0.08, 1300)], attack=0.0015, fall=0.12, gain=-3, drive=3),
    layer("under", tone([(0, 150), (0.05, 98)]), attack=0.003, hold=0.02, fall=0.26, gain=-4, drive=5),
    *scrape("slide", 0.08, 0.36, [(0, -14), (0.28, 0), (0.36, -60)], -8, 480, 980),
    *dull("lock", 0.45, -1, 262), *ring("locked", 0.455, A3, -6, 0.75, 0.35),
    heard="r", level="big", seconds=1.38, air=-17, drive=3, standing={"RINGS": "the two blades as they hold each other: their ring, meant"},
    listen_for="Under the towers' fire: do two blades lock? Does he mean it now? Is it told from the Vigil's plate, by thin steel?")

CUT = shot(
    "boss.duellist.cut", CAPE, 0.6, heard="r", level="big", rendered=3, of="boss.duellist.cape", unlined=True, reach=0.1, attack=0.02, fade=0.7, below=1300, drive=7, seeds=(1,),
    parts=[part("grates", GRATES, 0.68, at=1.44, over=10, rendered=3, seeds=(1,), of="boss.duellist.grates", reach=0.4, attack=0.18, fade=0.15, below=2400),
           part("drops", APART, 0.46, at=2.09, over=11, rendered=3, seeds=(1,), of="boss.duellist.apart", reach=0.012, fade=0.7, below=1400)],
    added=sound("boss.duellist.cut.stroke", *boot("sets", 0.02, -19),
                # The held breath before it: the blade's own note, hardly there.
                layer("held", tone(A3, "triangle"), at=0.25, below=700, level=[(0, -20), (0.7, 0), (0.9, -60)], attack=0.1, gain=-27),
                *stroke("cut", 1.2, 0, D4), *ring("after", 1.205, A4, -5, 0.9),
                heard="r", level="big", seconds=2.55, air=-17, drive=2),
    adds="the boot, the one stroke at 1.2 s and its ring", over=18,
    listen_for="The board stands still: is there one stroke out of a held stillness, and only then what it cut that slides apart? Beside tw.sniper.execute: is it a blade, and no shot?")

QUIVER = [(0, 0)] + [(round(0.03 + i * 0.036 + i * i * 0.0006, 4), (-15 if i % 2 else 0) - i * 1.05) for i in range(1, 26)] + [(1.6, -60)]

FALL = sound(
    "boss.duellist.fall",
    layer("caught", noise("pink"), around=[(0, 480), (0.22, 1050)], q=1.1, below=2200, level=[(0, -10), (0.15, 0), (0.24, -60)], attack=0.01, gain=-9),
    *boot("falters", 0.0, -10), cloth("sways", 0.2, 0.6, -19),
    *stroke("touched", 0.9, -7, D4), *ring("goes", 0.905, A4, -16, 0.6),
    layer("earth", noise("pink"), at=1.6, around=[(0, 520), (0.1, 260)], q=0.8, below=1300, attack=0.003, hold=0.015, fall=0.2, gain=-3, drive=3),
    layer("point", tone([(0, 165), (0.05, 104)]), at=1.6, attack=0.003, hold=0.015, fall=0.22, gain=-4, drive=5),
    layer("quivers", strike(A3, BLADE, hard=0.5, damp=0.35), at=1.605, below=2200, attack=0.003, hold=0.3, fall=2.4, level=QUIVER, gain=-3, drive=2),
    *felt("hat", 1.86, -5),
    cloth("cape", 2.25, 1.1, -15),
    heard="r", level="big", seconds=3.9, air=-16, drive=2,
    listen_for="He is touched at last: a caught breath, one stroke that is not his own, then his blade that quivers in the ground and a hat that drops on it. Is it an end without a blow? "
               "Do you smile, or is it only odd?")

SOUNDS = [STANCE, READY, BROKEN, GUARD, FALL]
CUES = [ARRIVE, CUT]
