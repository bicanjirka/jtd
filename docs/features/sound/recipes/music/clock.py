"""Time of a piece: beats to samples, on a timeline that is a circle, since most stems are loops; for a piece played
once see `score.Once`."""

from dataclasses import dataclass

SAMPLE_RATE = 44_100
BEATS_PER_BAR = 4


@dataclass(frozen=True)
class Clock:
    bpm: int
    bars: int
    rate: int = SAMPLE_RATE

    def __post_init__(self):
        if self.rate * 60 % self.bpm:
            raise ValueError(f'{self.bpm} BPM gives no whole samples a beat at {self.rate} Hz')

    @property
    def beat(self):
        return self.rate * 60 // self.bpm

    @property
    def beats(self):
        return self.bars * BEATS_PER_BAR

    @property
    def length(self):
        return self.beats * self.beat

    def at(self, beats, lean_ms=0.0):
        """The sample a beat falls on; `lean_ms` moves it for an instrument that speaks late."""
        return round(beats * self.beat + lean_ms * self.rate / 1000)
