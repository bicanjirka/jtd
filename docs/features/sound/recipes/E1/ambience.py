"""The weather of the ridge: what lies under everything, darker and quieter than any effect."""
from kernel import grains, layer, noise, sound, wander

# Levels of the octaves after a recorded courtyard rain, as first-set.md section 3 puts them: brightest at 2 to 4 kHz, the
# body from 60 Hz to 1 kHz 4 to 6 dB under it, little above 10 kHz.
RAIN = {63: -6, 125: -6, 250: -5, 500: -5, 1000: -6, 2000: 0, 4000: 0, 8000: -5, 16000: -24}

RAIN_LOOP = sound(
    "amb.rain",
    # Two halves of one hush that move apart from each other, so that it never stands still.
    layer("body", noise(RAIN, wide=0.4), below=900, level=wander(-2, 2, (0.8, 4)), gain=-2, dry=True),
    layer("hush", noise(RAIN, wide=0.8), above=900, level=wander(-2.5, 2.5, (0.5, 3)), gain=0, dry=True),
    layer("far", grains(wander(150, 320, (0.4, 3)), hz=(1500, 4500), fall=(0.008, 0.025), wide=0.4), below=6500, gain=-6),
    layer("mid", grains(wander(10, 60, (0.2, 1.6)), hz=(1200, 4000), fall=(0.01, 0.035), wide=0.7), below=6500, gain=-9),
    layer("near", grains(wander(0.5, 9, (0.3, 2.5)), hz=(700, 3000), fall=(0.012, 0.045), spread=14, wide=0.95), below=6500, gain=-13),
    heard="always", level="ambience", loop=20.0, stereo=True, air=-9,
    listen_for="Rain on rock against a hiss: the single drops near you, whether anything repeats, and the join.",
    standing={"SHORT": "a sketch length, enough to judge the way; the final bed is 45 to 90 s"})

SOUNDS = [RAIN_LOOP]
