"""The player's actions."""
from kernel import grains, layer, noise, sound, strike, tone

BUILD = sound(
    "ui.build",
    layer("tap", noise("pink"), above=700, below=3000, attack=0.002, fall=0.02, gain=-11),
    layer("thunk", strike(205, hard=0.35), attack=0.002, hold=0.005, fall=0.19, gain=0),
    layer("low", tone(98), attack=0.004, hold=0.01, fall=0.2, gain=-4, drive=6),
    layer("wet", grains(90, hz=(1200, 3200), fall=(0.008, 0.025)), at=0.035, fall=0.2, gain=-17),
    heard="n", level="act", seconds=0.3, variants=3, air=-18, drive=2,
    vary=dict(pitch=80, gain=1.5, time=12, colour=18),
    listen_for="Is it one stone set down on wet stone, or a drum? Is it soft enough for something heard at every build?",
    standing={"CLIPPED": "three equal samples on a slope of variant 2, 5 dB under full scale; nothing cuts the wave there"})

SOUNDS = [BUILD]
