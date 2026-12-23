#!/usr/bin/env python3
"""Synthesises every sound effect and the music loop. Original work, no samples.
Usage: python3 tools/make_audio.py   (needs numpy, scipy, ffmpeg)
"""
import os
import subprocess
import numpy as np
from scipy.signal import butter, sosfilt

OUT = os.path.join(os.path.dirname(__file__), '..', 'assets', 'audio')
os.makedirs(OUT, exist_ok=True)
SR = 44100
rng = np.random.default_rng(7)


def t(sec): return np.arange(int(SR * sec)) / SR


def filt(x, kind, f, order=2): return sosfilt(butter(order, f, kind, fs=SR, output='sos'), x)


def modal(sec, freqs, decays, amps, detune=0.0):
    x = t(sec)
    out = np.zeros_like(x)
    for f, d, a in zip(freqs, decays, amps):
        out += a * np.sin(2 * np.pi * f * (1 + rng.uniform(-detune, detune)) * x + rng.uniform(0, 1)) * np.exp(-x / d)
    return out


def click(sec, lo, hi, decay):
    x = t(sec)
    return filt(filt(rng.normal(size=len(x)), 'high', lo), 'low', hi) * np.exp(-x / decay)


def mix(*parts):
    n = max(int(o * SR) + len(p) for o, p in parts)
    out = np.zeros(n)
    for o, p in parts:
        i = int(o * SR)
        out[i:i + len(p)] += p
    return out


def room(x, sec=.35, wet=.12):
    ir = rng.normal(size=int(SR * sec)) * np.exp(-t(sec) / (sec / 5))
    ir = filt(ir, 'low', 5200)
    ir /= np.sqrt((ir ** 2).sum())
    tail = np.convolve(x, ir)
    out = np.zeros(len(tail))
    out[:len(x)] = x
    return out + wet * tail


def write(name, x, peak=.8, q=4, stereo=False):
    x = x / np.abs(x).max() * peak
    if not stereo:
        n = min(int(.003 * SR), len(x))
        x[-int(.01 * SR):] *= np.linspace(1, 0, int(.01 * SR))
        x[:n // 3] *= np.linspace(0, 1, n // 3)
    raw = (x * 32767).astype('<i2').tobytes()
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 's16le', '-ar', str(SR), '-ac', '2' if stereo else '1',
                    '-i', '-', '-c:a', 'libvorbis', '-q:a', str(q), '-map_metadata', '-1', '-fflags', '+bitexact',
                    f'{OUT}/{name}.ogg'], input=raw, check=True)


def wood(p=1.0, v=1.0):
    return v * (modal(.22, [310 * p, 742 * p, 1390 * p, 2260 * p], [.05, .034, .018, .010], [1, .55, .3, .16], .01)
                + .9 * modal(.22, [118], [.045], [1]) + .35 * click(.22, 900, 6500, .004))


def marble(p=1.0, v=1.0):
    return v * (modal(.3, [980 * p, 2210 * p, 3720 * p, 5480 * p], [.05, .035, .022, .012], [.8, .6, .4, .2], .01)
                + .9 * modal(.3, [150], [.05], [1]) + .4 * click(.3, 2000, 9000, .003))


def metal(p=1.0, v=1.0):
    return v * (modal(.9, [523 * p, 1267 * p, 2105 * p, 3390 * p, 4822 * p], [.30, .22, .15, .1, .05],
                      [.7, .5, .35, .22, .12], .004) + .8 * modal(.9, [165], [.06], [1]) + .3 * click(.9, 2500, 11000, .003))


def crystal(p=1.0, v=1.0):
    return v * (modal(1.1, [1318 * p, 2637 * p, 4180 * p, 6271 * p], [.34, .24, .14, .08], [.8, .4, .28, .16], .003)
                + .3 * click(1.1, 4000, 14000, .002) + .35 * modal(1.1, [220], [.05], [1]))


def neon(p=1.0, v=1.0):
    x = t(.28)
    f = 220 * p * (1 + 1.6 * np.exp(-x / .018))
    ph = 2 * np.pi * np.cumsum(f) / SR
    s = sum(np.sin(ph * k) / k for k in range(1, 8))
    return v * (filt(s, 'low', 2600) * np.exp(-x / .07) + .6 * modal(.28, [880 * p], [.06], [1]))


mats = dict(wood=wood, marble=marble, metal=metal, crystal=crystal, neon=neon)
for name, m in mats.items():
    write(f'{name}_place', room(mix((0, m()), (.012, m(1.07, .35))), .3, .10), .85)
    # Clear: a run of eight pieces letting go, accelerating slightly, plus debris.
    seq = [(.034 * i + rng.uniform(0, .008), m(.92 + .075 * i, .55 + .05 * i)) for i in range(8)]
    debris = [(.10 + .30 * rng.random() ** 1.2, m(rng.uniform(1.5, 2.4), rng.uniform(.06, .2))) for _ in range(16)]
    air = click(.55, 700, 7000, .12) * .16
    write(f'{name}_clear', room(mix(*seq, *debris, (.02, air)), .5, .16), .85)

write('pick', mix((0, wood(1.7, .5)), (0, click(.09, 1500, 7000, .006) * .4)), .32)
write('back', mix((0, wood(.8, .6)), (.05, wood(.7, .3))), .38)
write('ui', wood(2.1, .6) + .2 * marble(1.2)[:len(wood())], .35)


def pluck(f, sec=1.4, v=1.0):
    """Kalimba-like tine."""
    return v * (modal(sec, [f, f * 2.0, f * 5.4, f * 8.9], [.42, .22, .05, .02], [1, .22, .16, .07])
                + .10 * click(sec, 1200, 6000, .004))


write('chime', room(pluck(523.25), .6, .2), .6)
penta = [523.25, 587.33, 659.25, 783.99, 880, 1046.5, 1174.66, 1318.5, 1568]
write('perfect', room(mix(*[(.075 * i, pluck(f, 1.6, .7)) for i, f in enumerate(penta)]), 1.2, .3), .7)
write('levelup', room(mix((0, pluck(392)), (.13, pluck(523.25)), (.26, pluck(659.25)), (.42, pluck(783.99)),
                          (.42, pluck(1046.5, 1.8, .7))), 1.0, .3), .7)
write('reward', room(mix((0, pluck(659.25)), (.1, pluck(987.77, 1.6))), .9, .28), .6)
write('gameover', room(mix((0, pluck(523.25)), (.2, pluck(440)), (.42, pluck(349.23)), (.7, pluck(261.63, 2.2))), 1.2, .3), .6)
write('tick', wood(2.6, .5), .4)
chip = mix(*[(.05 * i, wood(1.3 + .25 * i, 1) + .5 * marble(.9 + .1 * i)[:len(wood())]) for i in range(3)],
           (.14, click(.4, 1800, 9000, .07) * .5))
write('mallet', room(chip, .4, .14), .85)

# Music: 72 s at 60 bpm, built in a circular buffer so that the loop has no seam.
LEN = 72 * SR
L, R = np.zeros(LEN), np.zeros(LEN)


def put(at, x, pan=.5, g=1.0):
    i = (int(at * SR) + np.arange(len(x))) % LEN
    np.add.at(L, i, x * g * np.cos(pan * np.pi / 2))
    np.add.at(R, i, x * g * np.sin(pan * np.pi / 2))


def hz(m): return 440 * 2 ** ((m - 69) / 12)


chords = [(41, [57, 60, 64, 67]), (45, [55, 60, 64, 71]), (38, [57, 60, 65, 69]), (43, [55, 59, 62, 69]),
          (41, [57, 60, 64, 69]), (40, [55, 59, 64, 67]), (38, [57, 60, 64, 65]), (43, [55, 60, 62, 67]),
          (36, [55, 59, 64, 67])]
for i, (bass, notes) in enumerate(chords):
    at, dur = i * 8, 11.0
    x = t(dur)
    e = np.clip(x / 3.2, 0, 1) ** 1.5 * np.clip((dur - x) / 3.6, 0, 1) ** 1.5
    for k, n in enumerate(notes):
        for det, pan in ((-.0016, .25), (.0016, .75)):
            f = hz(n) * (1 + det)
            s = np.sin(2 * np.pi * f * x) + .28 * np.sin(4 * np.pi * f * x + k) + .08 * np.sin(6 * np.pi * f * x)
            s *= 1 + .12 * np.sin(2 * np.pi * (.11 + .03 * k) * x + k)
            put(at, s * e, pan, .055)
    put(at, (np.sin(2 * np.pi * hz(bass) * x) + .2 * np.sin(4 * np.pi * hz(bass) * x)) * e, .5, .13)
    beats = sorted(rng.choice(np.arange(0, 16), size=6, replace=False) * .5)
    pool = [n + 12 for n in notes] + [notes[-1] + 24 - 12, notes[0] + 24]
    for b in beats:
        n = pool[rng.integers(len(pool))]
        put(at + b + rng.uniform(0, .02), pluck(hz(n), 2.6), rng.uniform(.25, .75), rng.uniform(.05, .10))
for buf in (L, R):
    ir = np.zeros(LEN)
    k = int(3.2 * SR)
    ir[:k] = filt(rng.normal(size=k), 'low', 2800) * np.exp(-t(3.2)[:k] / .75)
    ir /= np.sqrt((ir ** 2).sum())
    buf += .5 * np.fft.irfft(np.fft.rfft(buf) * np.fft.rfft(ir), LEN)
write('music', np.stack([L, R], 1).reshape(-1), .55, 1, stereo=True)
print(sum(os.path.getsize(f'{OUT}/{f}') for f in os.listdir(OUT)) // 1024, 'KB total,',
      os.path.getsize(f'{OUT}/music.ogg') // 1024, 'KB music')
