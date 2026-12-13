"""Render original 16-bar race loops with Python, NumPy and FFmpeg."""
from pathlib import Path
import subprocess
import numpy as np

RATE = 32000
RAW = Path(__file__).resolve().parents[1] / "app/res/raw"
# Tempo, tonic, chord roots, lead intervals and sixteenth-note accents.
SCORES = [
    (138, 45, [0, -4, 3, -2], [12, 19, 15, 14, 12, 7, 10, 14], [0, 3, 6, 8, 11, 14]),
    (146, 50, [0, 3, -2, -5], [19, 24, 22, 19, 15, 17, 12, 15], [0, 2, 4, 7, 9, 12, 14]),
    (158, 42, [0, 0, 5, 3], [7, 10, 12, 15, 12, 10, 7, 5], [0, 3, 5, 8, 10, 11, 14]),
    (144, 47, [0, -2, -4, -5], [12, 15, 17, 19, 17, 15, 10, 7], [0, 3, 6, 9, 12, 13]),
    (166, 48, [0, -4, -2, 3], [24, 19, 22, 15, 19, 14, 17, 12], [0, 2, 6, 7, 10, 12, 14]),
    (174, 43, [0, 5, 3, -2], [12, 7, 12, 15, 14, 10, 7, 3], [0, 1, 4, 6, 8, 11, 14, 15]),
]


def render(index, score):
    bpm, tonic, roots, melody, accents = score
    rng = np.random.default_rng(180 + index)
    step = 15 / bpm
    mix = np.zeros(round(RATE * step * 256))

    def put(pos, samples):
        start = round(pos * step * RATE) % len(mix)
        length = min(len(samples), len(mix) - start)
        mix[start:start + length] += samples[:length]
        mix[:len(samples) - length] += samples[length:]

    def synth(pos, pitch, duration, volume, voice):
        t = np.arange(round(duration * step * RATE)) / RATE
        a = 2*np.pi*440 * 2**((pitch - 69) / 12) * t
        if voice == 'bass':
            signal = np.tanh(1.7*np.sin(a) + .52*np.sin(2*a) + .4*np.sin(3*a)*np.exp(-14*t))
        elif voice == 'chord':
            signal = np.sin(a) + .42*np.sin(a*2.003) + .3*np.sin(a*.996)
        else:
            signal = np.sin(a + (1 + index*.31)*np.exp(-11*t)*np.sin((1+index%3)*a))
            signal += .32*np.sin(a*1.006) + .18*np.sin(a*2)
        env = np.minimum(1, t*250)*np.minimum(1, (t[-1]-t)*60)
        env *= np.exp(-t*(4 if voice == 'lead' else 1.6))
        put(pos, volume*signal*env)

    for bar in range(16):
        start = bar*16
        offset = roots[bar%4]
        root = tonic + offset
        third = 3 if offset in (0, 5, -5) else 4
        for n in range(16):
            pos = start+n
            kicks = ([0, 4, 8, 12], [0, 4, 8, 11, 12], [0, 6, 10], [0, 3, 8, 11], [0, 7, 10], [0, 6, 10, 15])[index]
            if n in kicks:
                t = np.arange(7300)/RATE
                put(pos, .89*np.sin(2*np.pi*(51*t+2.7*(1-np.exp(-58*t))))*np.exp(-17*t))
            if n in (4, 12) or (bar%4 == 3 and n in (14, 15)):
                t = np.arange(5500)/RATE
                noise = rng.normal(size=len(t))
                put(pos, (.28*noise+.32*np.sin(2*np.pi*192*t))*np.exp(-28*t))
            if n%2 == 0 or bar%4 == 3:
                t = np.arange(3400)/RATE
                put(pos, .075*np.diff(rng.normal(size=len(t)+1))*np.exp(-(36 if n%4 == 2 else 92)*t))
            if n in (0, 3, 6, 8, 10, 14):
                synth(pos, root-12+(12 if n in (3, 10) else 0), 1.85, .42, 'bass')
            if n in (2, 6, 10, 14):
                for interval in (0, third, 7):
                    synth(pos, root+12+interval, 1.35, .074, 'chord')
            if n in accents and bar not in (7, 8):
                pitch = tonic + melody[(accents.index(n)+bar*2)%8]
                if bar%4 == 3 and n >= 12:
                    pitch = tonic+12
                synth(pos, pitch, 1.76, .23, 'lead')
                synth(pos+3, pitch, 1.5, .054, 'lead')
            if bar >= 8 and n%2:
                synth(pos, root+24+[0, third, 7, 12][(n//2)%4], .85, .085, 'lead')
    audio = (.72*np.tanh(mix*1.48)).astype('<f4')
    # Headroom for Vorbis reconstruction and a short de-click at the loop point.
    audio[:64] *= np.linspace(0, 1, 64)
    audio[-128:] *= np.linspace(1, 0, 128)
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(RATE), '-ac', '1',
                    '-i', '-', '-c:a', 'libvorbis', '-q:a', '3', str(RAW/f'circuit_{index}.ogg')],
                   input=audio.tobytes(), check=True)


if __name__ == '__main__':
    for number, score in enumerate(SCORES):
        render(number, score)
