"""The Last Lap: light quick feet, a cloak, a short breath, and his own lit line, a fuse."""
from kernel import arc, grains, layer, noise, note, rng, sound, strike, tone
from model import part, shot

PASSES = ("TrackType: SFX. A light runner in soft shoes sprints past very close on a dirt track, very quick light footsteps, a cloth cape "
          "flapping, short fast breaths, then away into the distance. Dry outdoor recording.")
CLOAK = ("TrackType: SFX. A light cloth cape falls on the ground, one soft fabric flutter and a small dull flop. Close dry recording, short, "
         "quiet.")
TUMBLE = ("TrackType: SFX. A running man trips and tumbles over a dirt track, soft body thuds, cloth and sliding gravel, rolls and lies still. "
          "Close dry outdoor recording, short.")
BURST = ("TrackType: SFX. One festive firework bursts close, a single round soft boom, then paper confetti and streamers flutter down. Outdoor "
         "recording, warm, short.")
BREATH = ("TrackType: SFX. A tired runner takes one single deep full breath in through the mouth. Close dry recording, soft, low, short.")
GATE = ("TrackType: SFX. One deep blast throws dirt and broken boards out over a dry track, a heavy low thump, then small shards and gravel rain down. "
        "Close dry outdoor recording, powerful, short.")
SAIL = ("TrackType: SFX. A big heavy canvas sail cracks once in a sudden strong gust, one hard loud whip of cloth, then a short flutter. Close dry "
        "outdoor recording.")
RUSHES = ("TrackType: SFX. A huge heavy object rushes past very close at great speed, one deep powerful whoosh of torn air that swells fast and "
          "drops away behind. Dry outdoor recording, low.")
POWDER = ("TrackType: SFX. A big heap of black powder flashes up all at once, one huge deep thump with a short hot burst. Close dry outdoor recording, "
          "powerful, fast decay.")
FUSE = ("TrackType: SFX. A thick fuse burns very fast along the ground, a sharp dense sputtering crackle of sparks that races away into the distance. "
        "Dry outdoor recording.")
CORD = ("TrackType: SFX. A thick taut rope snaps under great tension, one hard low crack and the loose end whips through the air. Close dry recording, "
        "short, fast decay.")

def step(name, at, gain=0.0, hz=560):
    """One light foot on the track: a brush and a small push, gone in a twentieth of a second."""
    return [layer(name, noise("pink"), at=at, around=hz, q=0.8, below=2300, attack=0.002, hold=0.008, fall=0.075, gain=gain),
            layer(f"{name} push", tone([(0, hz * 0.32), (0.04, hz * 0.19)]), at=at, attack=0.003, hold=0.01, fall=0.09, gain=gain - 1, drive=5)]


def run(name, times, gains, hz=560):
    """Feet in a row: left and right differ, and none falls quite like another."""
    chance = rng("runner", name)
    return [each for i, (at, gain) in enumerate(zip(times, gains))
            for each in step(f"{name} {i}", at, gain + chance.uniform(-2, 0), hz * (1.09 if i % 2 else 0.95) * chance.uniform(0.95, 1.05))]


def under(name, times, gains, hz=120):
    """The mass that those light feet carry: a low push under each step."""
    return [layer(f"{name} {i}", tone([(0, hz), (0.05, hz * 0.55)]), at=at, attack=0.004, hold=0.025, fall=0.17, gain=gain, drive=6)
            for i, (at, gain) in enumerate(zip(times, gains))]


def even(first, last, rate):
    count = round((last - first) * rate)
    return [first + i / rate for i in range(count)]


def fuse(name, seconds, level, at=0.0, gain=0.0):
    """A lit line that spits: soft fizz, held down on top, with sparks of a body in it."""
    return [layer(name, grains(320, hz=(500, 2100), fall=(0.004, 0.018), spread=16), at=at, above=250, below=2700, level=level, attack=0.01, gain=gain),
            layer(f"{name} spits", arc(26, hz=(450, 1300), fall=(0.003, 0.012), jitter=0.8, miss=0.2, spread=10), at=at, below=2600, level=level,
                  attack=0.01, gain=gain - 5, drive=3),
            layer(f"{name} body", noise("pink"), at=at, around=420, q=0.8, below=1200, level=level, attack=0.01, gain=gain - 4)]


FEET = even(0.06, 2.3, 6.1)
NEAREST = [-13 + 13 * (t / 0.9) if t < 0.9 else -13 * (t - 0.9) / 0.9 for t in FEET]
ARRIVE = shot(
    "boss.runner.arrive", GATE, 0.9, heard="r", level="big", rendered=3, of="boss.runner.gate", unlined=True, reach=0.006, fade=0.6, below=3800,
    drive=4, seeds=(1,),
    parts=[part("sail", SAIL, 0.5, at=0.0, over=-2, rendered=3, seeds=(2,), reach=0.006, above=150, fade=0.6, of="boss.runner.sail", below=3500),
           part("passes", PASSES, 2.3, at=0.0, over=2, rendered=4, seeds=(1,), reach=0.9, fade=0.4, attack=0.85, of="boss.runner.passes", below=4000),
           part("rushes", RUSHES, 1.6, at=0.4, over=0, rendered=3, seeds=(3,), reach=0.5, fade=0.6, attack=0.45, of="boss.runner.rushes", above=90, below=2600)],
    added=sound(
        "boss.runner.arrive.code",
        layer("out", tone([(0, 135), (0.1, 58)]), attack=0.003, hold=0.06, fall=0.55, gain=1, drive=7),
        layer("dust", noise({63: -6, 125: 0, 250: 0, 500: -2, 1000: -5, 2000: -12, 4000: -24}), below=[(0, 3800), (0.35, 500)], attack=0.003, hold=0.03, fall=0.5,
              gain=0, drive=4),
        layer("cloak", noise({250: -4, 500: 0, 1000: 0, 2000: -5, 4000: -18}), above=300, below=[(0, 4200), (0.12, 1200)], attack=0.001, hold=0.006, fall=0.13,
              gain=2, drive=3),
        layer("cloak past", noise({250: -2, 500: 0, 1000: -1, 2000: -6, 4000: -18}), at=0.89, above=280, below=[(0, 3800), (0.3, 500)], attack=0.004, hold=0.01, fall=0.3,
              gain=1, drive=3),
        layer("past", tone([(0, 125), (0.12, 55)]), at=0.89, attack=0.006, hold=0.05, fall=0.5, gain=-1, drive=7),
        layer("shards", grains([(0, 60), (0.5, 14), (0.8, 0)], hz=(450, 1700), fall=(0.01, 0.05), spread=16), at=0.04, below=2800, level=[(0, 0), (0.5, -8), (0.85, -60)], gain=-11),
        *run("feet", FEET, [gain - 2 for gain in NEAREST]), *under("mass", FEET, [1.6 * gain - 1 for gain in NEAREST]),
        layer("rush", noise("pink"), around=[(0, 330), (0.88, 780), (1.7, 300)], q=0.8, below=1700,
              level=[(0, -30), (0.6, -12), (0.9, 0), (1.1, -9), (2.0, -60)], attack=0.03, gain=0),
        layer("wake", noise("brown"), above=45, below=[(0, 110), (0.9, 260), (2.2, 90)], level=[(0, -40), (0.5, -24), (0.8, -6), (0.92, 0), (1.15, -8), (2.3, -60)],
              attack=0.05, gain=0, drive=3),
        heard="r", level="big", seconds=2.45, air=-16, drive=2),
    adds="the weight and dust of the burst at 0 s, feet with a mass under them, and the air that closes behind him after 0.9 s", over=5,
    listen_for="He bursts out at once and tears past you at 0.9 s: is there weight behind the speed now? Is it the entrance of a boss and still a runner, "
               "not hooves?")

LAP = shot(
    "boss.runner.lap", CLOAK, 0.8, heard="r", level="big", rendered=3, of="boss.runner.cloak", unlined=True, reach=0.05, fade=0.5, below=3000, drive=4,
    seeds=(1,),
    parts=[part("snaps", CORD, 0.6, at=0.49, over=10, rendered=3, seeds=(3,), reach=0.01, fade=0.6, of="boss.runner.cord", below=3500)],
    added=sound(
        "boss.runner.lap.code",
        *fuse("line", 0.5, [(0, -14), (0.1, -10), (0.45, 0), (0.5, -60)], gain=-8),
        *run("own", [0.03, 0.18, 0.33, 0.47], [-12, -10, -8, -6]),
        layer("stroke", strike(note("A3"), (1, 2, 3, 4, 5, 6), hard=0.5, damp=0.45), at=0.5, attack=0.002, hold=0.03, fall=1.35, below=2200, gain=1, drive=2),
        layer("stroke body", tone([(0, note("A2") * 1.12), (0.05, note("A2"))], "triangle"), at=0.5, attack=0.003, hold=0.06, fall=0.9, gain=0, drive=5),
        layer("flares", noise({250: -2, 500: 0, 1000: -2, 2000: -7, 4000: -18}), at=0.5, above=250, below=[(0, 4200), (0.3, 900)], attack=0.003, hold=0.02,
              fall=0.4, gain=0, drive=3),
        layer("sparks", grains([(0, 160), (0.5, 40), (0.9, 0)], hz=(600, 2200), fall=(0.004, 0.02), spread=18), at=0.51, below=2800, level=[(0, 0), (0.5, -10), (0.95, -60)], gain=-8),
        # The shadow, already ahead of him: a trace of the feet that boss.runner.gains is made of.
        *run("other", even(0.94, 1.75, 6.4), [-9 - 2.5 * i for i in range(5)], hz=900),
        heard="r", level="big", seconds=1.95, air=-16, drive=3),
    adds="the lit line that is drawn tight, snaps and flares at 0.5 s with one stroke on A, and a trace of the second pair of feet after it", over=8,
    listen_for="His own lit line is stretched across the way, he runs through it at 0.5 s and it is struck once: do you know that a lap is over? Is there "
               "still another sound in the game that you would take it for?")

PATTER = [0.0, 0.21, 0.42, 0.61, 0.79, 0.94, 1.06]  # two beats, that draw together
SCUTTLE = even(0.6, 1.17, 11)
CLOSER = [0.9, 1.0, 1.035, 1.105, 1.14, 1.17]
AWAY = [1.32 + 0.072 * i - 0.0009 * i * i for i in range(13)]
LAST = shot(
    "boss.runner.last", PASSES, 1.1, heard="r", level="big", rendered=4, of="boss.runner.passes", unlined=True, reach=0.6, fade=0.1, attack=0.05,
    above=350, below=1800, drive=2, seeds=(2,),
    parts=[part("powder", POWDER, 0.42, at=1.2, over=5, rendered=3, seeds=(2,), reach=0.006, fade=0.85, of="boss.runner.powder", below=3600),
           part("fuse", FUSE, 1.1, at=1.22, over=1, rendered=3, seeds=(2,), reach=0.05, fade=0.95, of="boss.runner.fuse", above=350, below=2300)],
    added=sound(
        "boss.runner.last.code",
        *run("two", PATTER, [2, 2, 2, 1, -2, -4, -4]), *under("two mass", PATTER, [-3, -3, -3, -3.5, -5, -4.5, -4]),
        *run("four", SCUTTLE, [-5 + 9 * min(1, t / 1.2) for t in SCUTTLE], hz=430), *under("four mass", SCUTTLE, [-10 + 10 * min(1, t / 1.2) for t in SCUTTLE], hz=150),
        *run("closer", CLOSER, [1, 2, 2, 3, 3, 4], hz=470),
        layer("takes", tone([(0, 160), (0.1, note("D2"))]), at=1.2, attack=0.003, hold=0.07, fall=0.65, gain=4, drive=7),
        layer("flash", noise({63: -8, 125: -2, 250: 0, 500: 0, 1000: -3, 2000: -8, 4000: -20}), at=1.2, below=[(0, 4500), (0.3, 900)], attack=0.002, hold=0.03,
              fall=0.42, gain=9, drive=4),
        *run("away", AWAY, [-1 - 1.6 * i for i in range(13)], hz=470), *under("away mass", AWAY, [-5 - 1.7 * i for i in range(13)], hz=135),
        layer("races", grains(150, hz=(600, 2200), fall=(0.003, 0.014), spread=18), at=1.24, above=350, below=[(0, 3400), (1.1, 900)],
              level=[(0, -6), (0.08, 0), (0.5, -9), (1.1, -34), (1.14, -60)], attack=0.01, gain=-3),
        heard="r", level="big", seconds=2.38, air=-17, drive=2),
    adds="the patter as it was with a low mass under it, the blow of the fire at 1.2 s, and feet and sparks that run away from it", over=3,
    listen_for="The patter gathers, the line catches at 1.2 s in one blow, and the fuse races off: is it big enough now? Is anything left in it that "
               "sounds like a roar?")


def drifting():
    """The shadow's steps against its own: half a step behind them, then nearer and nearer until they all but fall together, and off again."""
    size, count = 3.7, 24
    beat = size / count
    for i in range(count):
        way = i / count
        apart = 0.5 - 0.4 * (way / 0.82) if way < 0.82 else 0.1 + 0.4 * (way - 0.82) / 0.18
        yield 0.006 + i * beat, 0.006 + (i + apart) * beat, -8 + 6 * min(1, way / 0.82) - (0 if way < 0.82 else 6 * (way - 0.82) / 0.18)


MEET = list(drifting())
GAINS = sound(
    "boss.runner.gains",
    *run("own", [own for own, _, _ in MEET], [0] * len(MEET)),
    *run("other", [other for _, other, _ in MEET], [gain for _, _, gain in MEET], hz=900),
    layer("air", noise("pink"), around=[(0, 330), (3.0, 620), (3.7, 330)], q=0.8, below=1500, level=[(0, -9), (3.0, 0), (3.7, -9)], gain=-9),
    heard="r", level="signal", loop=3.7, air=None, drive=3,
    standing={"PULSE": "feet that run: its row asks for two sets of them", "REPEAT": "steps of one runner"},
    listen_for="Two pairs of feet that draw together: do you know that it is about to catch the other? Does it say slow it now, and not only that "
               "somebody runs?")

CATCH = shot(
    "boss.runner.catch", BREATH, 1.1, heard="r", level="signal", rendered=3, unlined=True, reach=0.45, fade=0.3, attack=0.12, slow=2, above=220, below=3000, drive=4,
    seeds=(2,),
    added=sound(
        "boss.runner.catch.code",
        *step("own", 0.0, 0), *step("other", 0.018, -3, hz=900),
        layer("one", tone([(0, 160), (0.07, note("D2"))]), attack=0.003, hold=0.05, fall=0.5, gain=2, drive=7),
        layer("whole", tone([(0, note("D3") * 0.98), (0.5, note("D3"))], "triangle"), at=0.05, level=[(0, -24), (0.75, 0), (1.25, -60)], below=700,
              attack=0.05, gain=-10),
        layer("whole fifth", tone(note("A3"), "triangle"), at=0.2, level=[(0, -24), (0.6, 0), (1.05, -60)], below=900, attack=0.05, gain=-10),
        heard="r", level="signal", seconds=1.35, air=-18, drive=2),
    adds="two feet that fall as one at 0 s, and a warmth on D and A that fills with the breath", over=2,
    listen_for="Two pairs of feet fall into one and it draws one full breath: do you know that it has healed?")

LOST = shot(
    "boss.runner.lost", PASSES, 1.3, heard="r", level="signal", rendered=4, of="boss.runner.passes", unlined=True, reach=0.03, fade=0.85, below=2200,
    seeds=(2,),
    added=sound(
        "boss.runner.lost.code",
        *run("other", even(0.0, 1.15, 7.2), [-2.6 * i for i in range(8)], hz=820),
        layer("away", noise("pink"), around=[(0, 760), (1.2, 260)], q=0.9, below=1500, level=[(0, -6), (0.1, 0), (1.25, -60)], attack=0.01, gain=-7),
        heard="r", level="signal", seconds=1.35, air=-13),
    adds="the second pair of feet of boss.runner.lap, that runs out of hearing", over=2,
    listen_for="The other's feet run out of hearing: do you know that there is nothing left to catch, and that this lap was yours?")

NEARS = [(0, -30), (0.6, -22), (1.4, -13), (2.1, -6), (2.52, 0), (2.55, -60)]
FALL = shot(
    "boss.runner.fall", TUMBLE, 1.5, heard="r", level="big", rendered=3, unlined=True, reach=0.25, fade=0.5, below=2600, drive=4, seeds=(3,),
    parts=[part("bursts", BURST, 1.3, at=2.8, over=9, rendered=4, seeds=(2,), reach=0.01, fade=0.5, of="boss.runner.burst", below=5000)],
    added=sound(
        "boss.runner.fall.code",
        *step("trips", 0.0, -9, hz=430), layer("falls", tone([(0, 120), (0.07, 74)]), at=0.12, attack=0.004, hold=0.03, fall=0.35, gain=-9, drive=6),
        *fuse("nears", 2.55, NEARS, at=0.25, gain=-7),
        layer("boom", tone([(0, 150), (0.12, note("D2"))]), at=2.8, attack=0.004, hold=0.08, fall=0.9, gain=0, drive=7),
        layer("bright", noise("pink"), at=2.8, around=[(0, 1100), (0.35, 420)], q=0.7, below=3200, attack=0.003, hold=0.04, fall=0.6, gain=0, drive=3),
        layer("over", tone(note("D4"), "triangle"), at=2.82, attack=0.03, hold=0.1, fall=1.6, below=1500, gain=-10),
        layer("over fifth", tone(note("A3"), "triangle"), at=2.82, attack=0.03, hold=0.1, fall=1.7, below=1500, gain=-9),
        layer("paper", grains([(0, 0), (0.3, 26), (0.9, 18), (1.9, 0)], hz=(420, 1500), fall=(0.03, 0.09), spread=14, rise=0.012), at=2.85, below=2400,
              level=[(0, -12), (0.4, 0), (1.9, -40), (2.0, -60)], gain=-11),
        heard="r", level="big", seconds=4.9, air=-15, drive=2),
    adds="the fuse that nears from 0.25 s, the burst's body on D at 2.8 s and paper after it", over=8,
    listen_for="A quiet tumble, a fuse that comes nearer from far down the lane, and one burst at 2.8 s: is he over the line at last? Do you hear him "
               "fall at your usual volume, or only the burst?")

SOUNDS = [GAINS]
CUES = [ARRIVE, LAP, LAST, CATCH, LOST, FALL]
