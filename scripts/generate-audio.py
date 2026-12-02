#!/usr/bin/env python3
"""Render the game's original launch theme and short cues as mono PCM."""
from math import exp, pi, sin
from pathlib import Path
from struct import pack
import wave

RATE = 22050
OUTPUT = Path(__file__).resolve().parents[1] / "app/res/raw"


def note(t, freq, duration, attack, decay):
    if not 0 <= t < duration:
        return 0
    envelope = min(1, t / attack, (duration - t) / decay)
    return envelope * (sin(2 * pi * freq * t) + 0.24 * sin(4 * pi * freq * t))


def write(name, duration, synthesize):
    with wave.open(str(OUTPUT / (name + ".wav")), "wb") as file:
        file.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        frames = bytearray()
        for i in range(round(duration * RATE)):
            sample = max(-1, min(1, synthesize(i / RATE)))
            frames.extend(pack("<h", round(sample * 32767)))
        file.writeframes(frames)


def launch(t):
    chords = ((130.81, 155.56, 196.0), (103.83, 130.81, 155.56),
              (116.54, 146.83, 174.61), (98.0, 130.81, 155.56))
    melody = (523.25, 622.25, 783.99, 698.46, 622.25, 466.16, 523.25, 587.33,
              698.46, 783.99, 622.25, 523.25)
    pad = 0.095 * sum(note(t - idx * 0.84, freq, 1.36, 0.28, 0.55)
                      for idx, chord in enumerate(chords) for freq in chord)
    bells = 0.13 * sum(note(t - idx * 0.275 - 0.18, freq, 0.61, 0.015, 0.48)
                       for idx, freq in enumerate(melody))
    bass = 0.10 * sum(note(t - idx * 0.84, chord[0] / 2, 1.08, 0.14, 0.45)
                      for idx, chord in enumerate(chords))
    return (pad + bells + bass) * min(1, (4.0 - t) / 0.45)


def chime(name, tones, interval, length):
    write(name, (len(tones) - 1) * interval + length,
          lambda t: 0.26 * sum(note(t - i * interval, f, length, 0.008, length * 0.84)
                               for i, f in enumerate(tones)))


def tip(t):
    return 0.42 * exp(-6 * t) * (sin(2 * pi * (85 * t - 57 * t * t))
                                + 0.27 * sin(2 * pi * (281 * t - 197 * t * t)))


def engine(t):
    return (0.27 * sin(2 * pi * 77 * t) + 0.18 * sin(2 * pi * 154 * t)
            + 0.11 * sin(2 * pi * 231 * t) + 0.07 * sin(2 * pi * 386 * t)
            + 0.035 * sin(2 * pi * 521 * t)) * (0.86 + 0.13 * sin(2 * pi * 11 * t))


def ignition(t):
    crank = 0
    if t < 0.39:
        envelope = min(1, t / 0.025) * min(1, (0.39 - t) / 0.08)
        pulse = 0.55 + 0.45 * sin(2 * pi * 13 * t)
        crank = envelope * pulse * (0.38 * sin(2 * pi * (46 * t + 28 * t * t))
                                    + 0.16 * sin(2 * pi * 293 * t)
                                    + 0.075 * sin(2 * pi * 697 * t))
    rev = 0
    if t >= 0.30:
        u = t - 0.30
        phase = 2 * pi * (62 * u + 91 * u * u - 31 * u ** 3)
        envelope = min(1, u / 0.09) * max(0, min(1, (1.13 - u) / 0.47))
        rev = envelope * (0.34 * sin(phase) + 0.24 * sin(2 * phase)
                          + 0.11 * sin(3 * phase) + 0.057 * sin(5 * phase))
    return crank + rev


if __name__ == "__main__":
    OUTPUT.mkdir(parents=True, exist_ok=True)
    write("space_intro", 4, launch)
    chime("pilot_selected", (392, 587.33, 783.99), 0.063, 0.22)
    chime("car_selected", (174.61, 261.63, 349.23), 0.055, 0.21)
    chime("track_selected", (523.25, 659.25), 0.058, 0.18)
    chime("race_start", (294, 294, 440), 0.09, 0.20)
    chime("race_win", (392, 523.25, 659.25, 783.99, 1046.5), 0.11, 0.33)
    write("race_rollover", 0.72, tip)
    chime("race_jump", (220, 329.63, 523.25), 0.038, 0.15)
    chime("race_landing", (164.81, 246.94), 0.034, 0.13)
    chime("race_trick", (392, 659.25, 880, 1318.51), 0.052, 0.23)
    write("race_engine", 1, engine)
    write("car_ignition", 1.43, ignition)
