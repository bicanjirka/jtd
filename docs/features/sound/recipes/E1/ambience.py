"""The weather of the ridge: what lies under everything, darker and quieter than any effect."""
from kernel import grains, layer, noise, sound, version, wander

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

# Level from 125 Hz to 2 kHz; each layer's own filter takes the highs away, and a gust gives them back.
WIND = {63: -5, 125: 0, 250: 0, 500: 0, 1000: 0, 2000: 0, 4000: -3, 8000: -8, 16000: -20}
GUST = (1.2, 5.5)
# Recorded wind also shakes by 2 dB from one tenth of a second to the next; without it a gust is a fader being moved.
SHAKE = (0.08, 0.6)

WIND_LOOP = sound(
    "amb.wind",
    layer("air", noise(WIND, wide=0.5), below=wander(900, 1800, (1.5, 6)), level=wander(-3, 1, (1.5, 6)), gain=-9, dry=True),
    layer("gust", noise(WIND, wide=0.7), below=wander(500, 5000, GUST, "west"), level=wander(-13, 5, GUST, "west"), gain=0,
          dry=True),
    layer("buffet", noise(WIND), below=450, level=wander(-15, 4, SHAKE), gain=-1, dry=True),
    layer("edge", noise(WIND, wide=0.8), above=600, below=wander(1200, 5000, (0.4, 2.2)), level=wander(-15, 4, SHAKE), gain=-4,
          dry=True),
    heard="always", level="ambience", loop=30.0, stereo=True, air=None,
    listen_for="Gusts over bare rock: whether they come and go by chance or on a beat, whether anything whistles or hisses "
               "like static, and the join.")

# Recorded rolls never glide: they jump by 4 to 6 dB several times a second inside slow surges of 10 dB and more. So many short
# swells lie under one uneven motion that lows and highs share.
SURGE = dict(level=wander(-13, 0, (0.4, 2.8), "surge"), attack=0.4, hold=12.0, fall=8.0)

THUNDER_FAR = sound(
    "amb.thunder.far",
    layer("roll", grains(6, hz=(28, 85), fall=(0.15, 1.6), spread=24, rise=0.04), below=200, gain=0, **SURGE),
    layer("laptop", grains(7, hz=(200, 520), fall=(0.15, 1.2), spread=24, rise=0.03, wide=0.5), above=200, below=600, gain=-6, **SURGE),
    heard="r", level=("peak", -14), seconds=20.0, variants=4, stereo=True, space="thunder", air=-14, drive=2,
    vary=dict(gain=1, time=5, colour=8),
    listen_for="Thunder far behind the ridge, rolling away: whether the surges are uneven like weather, and whether anything is "
               "left of it on the laptop's own speakers.",
    standing={"LATE": "a far roll swells out of nothing, and nothing on the screen waits for it",
              "LONG": "far thunder rolls for 14 s and more, plays rarely and lies under everything",
              "BASS ONLY": "recorded far thunder is nearly all low; this take asks whether that is worth losing it on a laptop"})

THUNDER_FAR_HEAVIER = version(
    THUNDER_FAR, "heavier", laptop=None, roll=dict(below=110),
    listen_for="The same rolls with nearly everything over 200 Hz taken away: whether they lie farther off and heavier on "
               "headphones, and whether anything is left on the laptop.")

SOUNDS = [RAIN_LOOP, WIND_LOOP, THUNDER_FAR, THUNDER_FAR_HEAVIER]
