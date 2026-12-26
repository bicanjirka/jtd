"""Instruments from a soundfont: a part becomes a MIDI file and FluidSynth renders it, faster than time, to a file."""

import os
import struct
import subprocess
import tempfile
from dataclasses import dataclass
from pathlib import Path

import numpy as np
import soundfile

from .clock import BEATS_PER_BAR

AUDITION = Path(os.environ.get('JTD_AUDITION') or Path(__file__).resolve().parents[2] / 'audition')
FLUIDSYNTH = AUDITION / 'tools/fluidsynth/fluidsynth-v2.6.4-win10-x64-cpp11/bin/fluidsynth.exe'
SOUNDFONT = AUDITION / 'soundfonts/MuseScore_General/MuseScore_General.sf3'
DIVISION = 960
LEAD_IN = 4
RING_OUT = 6
BREATH = 2
DRUM_BANK, DRUMS = 128, 9


@dataclass(frozen=True)
class Sampled:
    """A preset; with a `curve` of (bar, 0..1) points its loudness and colour swell under the notes (the soundfont's
    `Expr.` presets answer to the breath controller)."""

    bank: int
    program: int
    curve: tuple = ()

    def play(self, notes, clock):
        """The part on the circle, as FluidSynth plays it: no space, no chorus of its own."""
        with tempfile.TemporaryDirectory(dir=AUDITION) as folder:
            score, sound = Path(folder) / 'part.mid', Path(folder) / 'part.wav'
            score.write_bytes(self._midi(notes, clock))
            command = [FLUIDSYNTH, '-n', '-i', '-q', '-R', '0', '-C', '0', '-g', '0.5', '-r', str(clock.rate)]
            command += ['-o', 'synth.cpu-cores=1', '-o', 'synth.polyphony=256', '-O', 'float', '-T', 'wav']
            subprocess.run([*command, '-F', sound, SOUNDFONT, score], check=True, capture_output=True, timeout=120)
            samples, rate = soundfile.read(sound, always_2d=True)
        if rate != clock.rate or not np.abs(samples).max() > 0:
            raise RuntimeError(f'FluidSynth gave no usable sound for preset {self.bank}:{self.program}')
        return samples[:, :2]

    def _midi(self, notes, clock):
        channel = DRUMS if self.bank == DRUM_BANK else 0
        events = [(0, 1, bytes([0xC0 | channel, self.program]))]
        if channel != DRUMS:
            events.append((0, 0, bytes([0xB0, 0, self.bank])))
        ticks = lambda beats: round((beats + LEAD_IN) * DIVISION)
        for n in notes:
            events.append((ticks(n.start), 4, bytes([0x90 | channel, n.pitch, max(1, min(127, round(n.velocity * 127)))])))
            events.append((ticks(n.end), 3, bytes([0x80 | channel, n.pitch, 0])))
        if self.curve:
            bars, values = zip(*self.curve)
            last = None
            for step in range(-LEAD_IN * 8, clock.beats * 8 + 1):
                bar = (step / 8 % clock.beats) / BEATS_PER_BAR + 1
                value = round(127 * float(np.interp(bar, bars, values)))
                if value != last:
                    events.append((ticks(step / 8), 2, bytes([0xB0, BREATH, value])))
                    last = value
        end = ticks(clock.beats + RING_OUT)
        events.append((end, 5, b'\xff\x2f\x00'))
        track, now = b'\x00\xff\x51\x03' + round(60e6 / clock.bpm).to_bytes(3, 'big'), 0
        for at, _, message in sorted(events, key=lambda e: e[:2]):
            track += _length(at - now) + message
            now = at
        return (
            b'MThd' + struct.pack('>IHHH', 6, 0, 1, DIVISION) + b'MTrk' + struct.pack('>I', len(track)) + track
        )


def _length(value):
    out = [value & 0x7F]
    while value := value >> 7:
        out.append(value & 0x7F | 0x80)
    return bytes(reversed(out))
