"""A ready sound for each spell the player casts: the shared chime of ui.spell.ready, a little back, and over it a short soft
echo of the spell itself. The owner wants one for each, by its lore."""
from kernel import MALLET, arc, grains, layer, noise, note, sound, strike, tone


def ready(spell, *echo, listen_for):
    """The chime is the family's, the same in all; `echo` is the spell's own."""
    return sound(
        f"ui.spell.ready.{spell}",
        layer("chime", tone(note("D5")), attack=0.006, hold=0.03, fall=0.5, gain=-3),
        layer("under", tone(note("D4"), "triangle"), attack=0.012, hold=0.03, fall=0.45, gain=-8),
        *echo,
        heard="n", level="act", trim=-2, seconds=0.49, air=-18, listen_for=listen_for)


SOUNDS = [
    # A breath held, then the bolt goes home.
    ready("longshot",
          layer("breath", noise("pink"), around=[(0, 350), (0.16, 800)], q=0.9, level=[(0, -20), (0.14, 0), (0.17, -60)], attack=0.01, gain=-9),
          layer("bolt", strike(420, hard=0.35), at=0.17, attack=0.002, fall=0.07, gain=-3),
          layer("home", strike(240, hard=0.35), at=0.235, attack=0.002, fall=0.12, gain=0),
          listen_for="A breath held and a rifle's bolt closed: is it the Sniper's Long Shot?"),
    # The kept thunderstrike's crackle, far down, in a small cloud's rumble.
    ready("stormcloud",
          layer("crackle", arc([(0, 130), (0.2, 70), (0.4, 40)], hz=(400, 1400), fall=(0.003, 0.009), spread=10), above=300, below=2200,
                level=[(0, -8), (0.05, 0), (0.15, -7), (0.22, -2), (0.42, -60)], attack=0.004, gain=-3, drive=5),
          layer("cloud", grains([(0, 30), (0.35, 12)], hz=(90, 260), fall=(0.08, 0.25), spread=10, rise=0.02), below=420, fall=0.9, gain=-3),
          listen_for="A small cloud that crackles, after the kept thunderstrike: is it soft enough for a signal?"),
    # A straw doll bound: the cord creaks tight, and a minor third hangs over it.
    ready("effigy",
          layer("cord", grains([(0, 50), (0.2, 150), (0.22, 0)], hz=(380, 800), fall=(0.006, 0.016), spread=8), below=1500,
                level=[(0, -12), (0.2, 0), (0.24, -60)], gain=-3),
          layer("knot", strike(note("D4"), MALLET, hard=0.35), at=0.215, attack=0.002, fall=0.2, gain=-2),
          layer("third", tone(note("F5")), at=0.03, attack=0.03, hold=0.05, fall=0.4, gain=-7),
          listen_for="A cord pulled tight round a doll, and a darker chord: is it a curse, softly?"),
    # The plane passes: its engine's beat, a little lower as it goes.
    ready("airstrike",
          layer("engine", tone([(0, note("D3") * 1.03), (0.2, note("D3")), (0.45, note("D3") * 0.95)], "saw"),
                below=[(0, 400), (0.2, 1000), (0.45, 380)],
                level=[(i * 0.02, (-9 if i % 2 else 0) - 14 * abs(i - 9) / 9) for i in range(22)] + [(0.46, -60)], attack=0.006, gain=2),
          layer("wash", noise("pink"), around=[(0, 500), (0.2, 900), (0.45, 400)], q=0.8, level=[(0, -20), (0.19, 0), (0.46, -60)],
                attack=0.01, gain=-9),
          listen_for="An engine that passes over the board: is it a plane, and not an insect?"),
    # The daemon stirs: a growl under a flame's breath.
    ready("soulhunt",
          layer("growl", tone([(0, 92), (0.15, 118), (0.42, 78)], fm=(0.5, [(0, 1), (0.15, 3.2), (0.42, 1)])), above=80,
                below=[(0, 400), (0.15, 1000), (0.42, 350)], level=[(0, -14), (0.13, 0), (0.25, -4), (0.44, -60)], attack=0.01, gain=2, drive=6),
          layer("breath", noise("pink"), around=[(0, 900), (0.4, 350)], q=0.8, level=[(0, -16), (0.12, 0), (0.42, -60)], attack=0.01, gain=-7),
          listen_for="Something growls awake under the chime: is it a daemon, and quiet enough?"),
    # Two beats of a great wing, embers after them.
    ready("dragonflight",
          layer("wing", noise("pink"), around=[(0, 170), (0.07, 420), (0.18, 180)], q=0.8, level=[(0, -20), (0.07, 0), (0.19, -60)],
                attack=0.01, gain=-1),
          layer("wing2", noise("pink"), at=0.2, around=[(0, 190), (0.07, 520), (0.2, 180)], q=0.8, level=[(0, -20), (0.07, 0), (0.24, -60)],
                attack=0.01, gain=1),
          layer("embers", grains([(0, 30), (0.2, 80), (0.35, 20)], hz=(500, 1700), fall=(0.004, 0.012), spread=14), at=0.08, below=2200,
                fall=0.8, gain=-12),
          listen_for="Two beats of a large wing with a few embers: is it a dragon, beside the eagles' lighter wings?"),
    # The storm rises, white and cold.
    ready("whiteout",
          layer("wind", noise("pink"), around=[(0, 350), (0.26, 1300), (0.46, 700)], q=1.1, level=[(0, -20), (0.26, 0), (0.33, -5), (0.47, -60)],
                attack=0.01, gain=1),
          layer("cold", tone(note("E6")), at=0.1, attack=0.08, hold=0.05, fall=0.3, gain=-13),
          listen_for="A gust that rises, cold: is it told from the Gale's shove?"),
    # Light wings, and a call that glides down, as round as a flute.
    ready("eagles",
          layer("call", tone([(0, note("A5")), (0.05, note("B5")), (0.24, note("E5"))]), at=0.05, attack=0.02, hold=0.09, fall=0.25, gain=-1),
          layer("air", noise("pink"), at=0.05, around=[(0, 1700), (0.2, 1100)], q=1.5, attack=0.02, hold=0.08, fall=0.2, gain=-15),
          layer("flap", noise("pink"), above=200, below=900, attack=0.012, hold=0.01, fall=0.07, gain=-7),
          layer("flap2", noise("pink"), at=0.11, above=200, below=900, attack=0.012, hold=0.01, fall=0.07, gain=-8),
          layer("flap3", noise("pink"), at=0.22, above=200, below=900, attack=0.012, hold=0.01, fall=0.07, gain=-9),
          listen_for="A soft far call and light wings: is it a bird of prey, and never shrill?"),
    # The frost of tw.aerie.hit, opening outward.
    ready("iceshockwave",
          layer("thump", tone([(0, 200), (0.06, 95)]), attack=0.004, hold=0.015, fall=0.16, gain=0, drive=4),
          layer("ring", grains([(0, 500), (0.12, 320), (0.4, 40)], hz=(700, 2600), fall=(0.004, 0.012), spread=14), below=[(0, 900), (0.3, 2800)],
                attack=0.01, fall=0.9, gain=-6),
          layer("glimmer", tone([(0, note("A5") * 1.015), (0.06, note("A5"))], fm=(1.414, [(0, 0.8), (0.25, 0.1)])), at=0.03, attack=0.02,
                hold=0.04, fall=0.4, gain=-6),
          listen_for="The frost of the Aerie's new hit (the version from code), spreading: do the two belong together?"),
    # The kept lightfall's bloom and open chord, small.
    ready("lightfall",
          layer("fifth", tone(note("A5"), "triangle"), at=0.06, attack=0.05, hold=0.06, fall=0.36, gain=-1),
          layer("octave", tone(note("D6"), "triangle"), at=0.11, attack=0.05, hold=0.05, fall=0.32, gain=-4),
          layer("open", noise("pink"), around=[(0, 600), (0.18, 1900), (0.45, 1000)], q=0.8, level=[(0, -24), (0.17, 0), (0.46, -60)],
                attack=0.01, gain=-9),
          listen_for="After the kept Lightfall: is it that light, only small and near?"),
    # A standing stone set down, and what crumbles off it.
    ready("menhir",
          layer("stone", strike(135, hard=0.45), at=0.05, attack=0.003, hold=0.01, fall=0.26, gain=2),
          layer("ground", noise("brown"), at=0.05, above=60, below=240, attack=0.004, hold=0.03, fall=0.22, gain=0, drive=5),
          layer("grit", grains([(0, 90), (0.25, 20)], hz=(350, 1300), fall=(0.006, 0.02), spread=14), at=0.1, below=1700, fall=0.6, gain=-9),
          listen_for="A heavy stone set down: is it told from a tower being built?"),
    # The ground gives, and something is drawn down.
    ready(
          "breach",
          layer("crack", grains([(0, 130), (0.1, 60), (0.25, 0)], hz=(300, 1300), fall=(0.008, 0.03), spread=14), at=0.02, below=1900, fall=0.6, gain=-4),
          layer("pull", tone([(0, note("D3")), (0.3, note("D2"))], "triangle"), at=0.03, level=[(0, -14), (0.12, 0), (0.42, -60)], attack=0.02, gain=1, drive=4),
          layer("breath", noise("pink"), at=0.04, around=[(0, 900), (0.36, 220)], q=1.6, level=[(0, -18), (0.12, 0), (0.42, -60)], attack=0.02, gain=-6),
          listen_for="The chime of every ready spell, and under it the ground that gives: is it told from the Menhir's?"),
    # A thick drop that lets go late, rounds itself and lies down, over a low warm fifth.
    ready("honey",
          layer("warm", tone(note("D3"), "triangle"), level=[(0, -16), (0.14, 0), (0.28, -4), (0.47, -60)], attack=0.03, gain=-6, drive=4),
          layer("fifth", tone(note("A3"), "triangle"), level=[(0, -18), (0.18, 0), (0.32, -4), (0.47, -60)], attack=0.03, gain=-4),
          layer("flow", noise("pink"), above=200, below=[(0, 1300), (0.2, 700), (0.45, 350)], level=[(0, -16), (0.14, 0), (0.26, -5), (0.46, -60)],
                attack=0.03, gain=-5),
          layer("drop", tone([(0, 210), (0.05, 350), (0.14, 270)]), at=0.19, attack=0.012, hold=0.04, fall=0.26, gain=-1, drive=3),
          listen_for="The chime of every ready spell, and under it something slow and thick: is it honey, and is it told from the Menhir's and the Breach's?"),
]
