"""The Last Lap: light quick feet, a cloak, a short breath, and his own lit line, a fuse."""
from kernel import arc, grains, layer, noise, note, rng, sound, tone
from model import part, shot

PASSES = ("TrackType: SFX. A light runner in soft shoes sprints past very close on a dirt track, very quick light footsteps, a cloth cape "
          "flapping, short fast breaths, then away into the distance. Dry outdoor recording.")
CLOAK = ("TrackType: SFX. A light cloth cape falls on the ground, one soft fabric flutter and a small dull flop. Close dry recording, short, "
         "quiet.")
TUMBLE = ("TrackType: SFX. A running man trips and tumbles over a dirt track, soft body thuds, cloth and sliding gravel, rolls and lies still. "
          "Close dry outdoor recording, short.")
BURST = ("TrackType: SFX. One festive firework bursts close, a single round soft boom, then paper confetti and streamers flutter down. Outdoor "
         "recording, warm, short.")
IGNITES = ("TrackType: SFX. A trail of gunpowder catches fire, one soft low whoomp, then a fast dense sputtering burn. Close dry outdoor recording, "
           "short.")
BREATH = ("TrackType: SFX. A tired runner takes one single deep full breath in through the mouth. Close dry recording, soft, low, short.")


def step(name, at, gain=0.0, hz=560):
    """One light foot on the track: a brush and a small push, gone in a twentieth of a second."""
    return [layer(name, noise("pink"), at=at, around=hz, q=0.8, below=2300, attack=0.002, hold=0.008, fall=0.075, gain=gain),
            layer(f"{name} push", tone([(0, hz * 0.32), (0.04, hz * 0.19)]), at=at, attack=0.003, hold=0.01, fall=0.09, gain=gain - 1, drive=5)]


def run(name, times, gains, hz=560):
    """Feet in a row: left and right differ, and none falls quite like another."""
    chance = rng("runner", name)
    return [each for i, (at, gain) in enumerate(zip(times, gains))
            for each in step(f"{name} {i}", at, gain + chance.uniform(-2, 0), hz * (1.09 if i % 2 else 0.95) * chance.uniform(0.95, 1.05))]


def even(first, last, rate):
    count = round((last - first) * rate)
    return [first + i / rate for i in range(count)]


def fuse(name, seconds, level, at=0.0, gain=0.0):
    """A lit line that spits: soft fizz, held down on top, with sparks of a body in it."""
    return [layer(name, grains(320, hz=(500, 2100), fall=(0.004, 0.018), spread=16), at=at, above=250, below=2700, level=level, attack=0.01, gain=gain),
            layer(f"{name} spits", arc(26, hz=(450, 1300), fall=(0.003, 0.012), jitter=0.8, miss=0.2, spread=10), at=at, below=2600, level=level,
                  attack=0.01, gain=gain - 5, drive=3),
            layer(f"{name} body", noise("pink"), at=at, around=420, q=0.8, below=1200, level=level, attack=0.01, gain=gain - 4)]


ARRIVE = shot(
    "boss.runner.arrive", PASSES, 2.4, heard="r", level="big", rendered=4, of="boss.runner.passes", unlined=True, reach=0.9, fade=0.4, attack=0.85,
    below=4000, drive=4, seeds=(1,),
    added=sound(
        "boss.runner.arrive.code",
        *run("feet", even(0.06, 2.3, 6.1), [-13 + 13 * (t / 0.9) if t < 0.9 else -13 * (t - 0.9) / 0.9 for t in even(0.06, 2.3, 6.1)]),
        layer("rush", noise("pink"), around=[(0, 330), (0.88, 780), (1.7, 300)], q=0.8, below=1700,
              level=[(0, -30), (0.6, -9), (0.9, 0), (1.15, -8), (2.0, -60)], attack=0.03, gain=-3),
        heard="r", level="big", seconds=2.4, air=-17, drive=3),
    adds="feet at six a second and the air of a body that is nearest at 0.9 s", over=5,
    listen_for="It passes you nearest at 0.9 s: does it come to run and not to fight? Are they light feet and not hooves?")

LAP = shot(
    "boss.runner.lap", CLOAK, 0.8, heard="r", level="big", rendered=3, of="boss.runner.cloak", unlined=True, reach=0.05, fade=0.5, below=3000, drive=4,
    seeds=(1,),
    added=sound(
        "boss.runner.lap.code",
        layer("line", noise("pink"), around=[(0, 420), (0.07, 900), (0.3, 380)], q=0.8, below=2000, level=[(0, -12), (0.06, 0), (0.32, -60)], attack=0.008,
              gain=0),
        layer("push", tone([(0, 130), (0.07, 74)]), at=0.5, attack=0.004, hold=0.03, fall=0.35, gain=-1, drive=6),
        *run("own", even(0.5, 1.75, 6.4), [-1.2 * i for i in range(8)]),
        # The other's feet: higher, softer, ahead, and always between its own.
        *run("other", even(0.73, 1.98, 6.4), [-7 - 0.7 * i for i in range(8)], hz=900),
        heard="r", level="big", seconds=1.95, air=-16, drive=3),
    adds="the line that is crossed at 0 s, its own feet back at 0.5 s and a second, lighter pair ahead of them", over=5,
    listen_for="Over the line, the cloak stays behind, and there are two that run: is it round again? Is the second pair of feet heard as another?")

PATTER = [0.0, 0.21, 0.42, 0.61, 0.79, 0.94, 1.06]  # two beats, that draw together
SCUTTLE = even(0.6, 1.17, 11) + even(1.24, 2.3, 13)
LAST = shot(
    "boss.runner.last", PASSES, 1.1, heard="r", level="big", rendered=4, of="boss.runner.passes", unlined=True, reach=0.6, fade=0.3, attack=0.05,
    above=350, below=1800, drive=5, seeds=(2,),
    parts=[part("takes", IGNITES, 1.15, at=1.2, over=7, rendered=3, seeds=(2,), reach=0.03, fade=0.4, above=350, below=3400)],
    added=sound(
        "boss.runner.last.code",
        *run("two", PATTER, [-7] * 7),
        *run("four", SCUTTLE, [-7 + 7 * min(1, t / 1.2) for t in SCUTTLE], hz=430),
        layer("push", tone([(0, 150), (0.08, note("D2"))]), at=1.2, attack=0.004, hold=0.03, fall=0.16, gain=-10, drive=7),
        layer("catches", noise("pink"), at=1.2, around=[(0, 320), (0.1, 900), (0.8, 420)], q=0.8, below=2400, level=[(0, -14), (0.05, 0), (0.2, -12), (0.5, -60)],
              attack=0.004, gain=2),
        *fuse("spine", 1.15, [(0, -3), (0.7, 0), (1.05, 0), (1.15, -60)], at=1.22, gain=4),
        heard="r", level="big", seconds=2.38, air=-17, drive=3),
    adds="feet that go from two beats to a low quick patter, and the fuse that takes there", over=6,
    listen_for="Two feet become something that scuttles, and at 1.2 s a fuse takes along its spine: is only speed left? Beside boss.warden.frenzy: "
               "another thing that burns? Beside boss.lightning.sprint: no electricity?")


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
