"""The air and the sand of The Last Hour: dry, close and slow, inside a glass as large as the board. No tick and no bell, which are the
Keeper's, and no steady hiss: the owner heard fast wind in one, `boss.keeper.clock`, and asked for slower, other sand."""
from kernel import grains, layer, noise, sound, version, wander

# Still air in a closed space: its weight lies under 500 Hz, and what moves in it moves over many seconds.
STILL_AIR = {63: -6, 125: 0, 250: -1, 500: -6, 1000: -13, 2000: -21, 4000: -30, 8000: -42, 16000: -54}
AIR = sound(
    "amb.glassair",
    layer("room", noise(STILL_AIR, wide=0.5), level=wander(-2, 1, (3, 8)), gain=0, dry=True),
    layer("draught", noise(STILL_AIR, wide=0.8), above=180, below=wander(500, 1100, (3, 9), "slow"), level=wander(-12, 0, (3, 9), "slow"), gain=-3, dry=True),
    heard="always", level="ambience", loop=37.0, stereo=True, air=None,
    listen_for="Meant as still air inside a great glass: is it a place, or only a hum? Is it told from the Ridge's wind, which has gusts?")

DRY = dict(fall=(0.025, 0.06), rise=0.004, spread=12)
# So far under the grains that it is no hiss of its own: without it each of them would stand in a void and click.
SIFT = {125: -14, 250: -6, 500: 0, 1000: 0, 2000: -5, 4000: -16, 8000: -32, 16000: -48}
SAND = sound(
    "amb.sand",
    layer("sift", noise(SIFT, wide=0.7), below=2400, level=wander(-5, 1, (2, 6)), gain=-24, dry=True),
    # Grains one by one, slow enough to be told apart, and now and then a run of them that thins out.
    layer("grains", grains(wander(3, 9, (1, 4)), hz=(700, 2200), wide=0.6, **DRY), below=3000, gain=0, drive=8),
    layer("run", grains(wander(0, 34, (1.5, 5), "run"), hz=(900, 2600), wide=0.8, **DRY), below=3200, drive=8, level=wander(-12, 0, (1.5, 5), "run"), gain=-3),
    layer("deep", grains(wander(0.4, 2, (2, 5)), hz=(260, 620), fall=(0.05, 0.11), spread=10, wide=0.4, rise=0.004), below=1500, gain=-4),
    # By its peaks: so few grains measure low, and at the loudness of a rain each would be as loud as a shot.
    heard="always", level=("peak", -20), loop=31.0, stereo=True, air=None,
    listen_for="Meant as grains that fall one by one and now and then run: is it sand, or does it drip or crackle?")

SLIDES = version(
    SAND, "slides", level=("peak", -18),
    grains=dict(gain=-8), deep=dict(gain=-9),
    run=dict(source=grains(wander(20, 260, (2, 5), "run"), hz=(500, 1900), fall=(0.02, 0.05), rise=0.004, spread=18, wide=0.8), below=2600,
             level=wander(-20, 0, (2, 5), "run"), gain=0),
    listen_for="Against the first: meant as small slides of sand that come, thin out and leave quiet behind. Or is it wind or waves?")

SOUNDS = [AIR, SAND, SLIDES]
