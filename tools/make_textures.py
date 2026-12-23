#!/usr/bin/env python3
"""Generates every material texture procedurally. Output is original work, no source images.

Each material is one tileable RGBA data texture:
  R = brightness, G = feature mask (pores, veins, cracks), B/A = tangent-space normal x/y.
Usage: python3 tools/make_textures.py   (needs numpy, scipy, pillow)
"""
import os
import numpy as np
from PIL import Image
from scipy import ndimage as nd

OUT = os.path.join(os.path.dirname(__file__), '..', 'assets', 'tex')
os.makedirs(OUT, exist_ok=True)
N = 512
rng = np.random.default_rng(20261223)
Y, X = np.mgrid[0:N, 0:N] / N


def spectrum(beta, ax=1.0, ay=1.0, lo=0.0, hi=1e9, seed=None):
    """Periodic Gaussian noise with a power-law spectrum; ax/ay stretch it along an axis."""
    r = np.random.default_rng(seed) if seed is not None else rng
    fx = np.fft.fftfreq(N) * N * ax
    fy = np.fft.fftfreq(N) * N * ay
    f = np.hypot(*np.meshgrid(fx, fy))
    amp = np.where((f > lo) & (f < hi), np.maximum(f, 1e-6) ** -beta, 0)
    n = np.fft.ifft2(np.fft.fft2(r.normal(size=(N, N))) * amp).real
    return (n - n.mean()) / n.std()


def unit(a, lo=1, hi=99):
    p, q = np.percentile(a, [lo, hi])
    return np.clip((a - p) / (q - p), 0, 1)


def wrap(img, y, x):
    return nd.map_coordinates(img, [y * N, x * N], order=1, mode='grid-wrap')


def normal(height, strength):
    dx = (np.roll(height, -1, 1) - np.roll(height, 1, 1)) * strength
    dy = (np.roll(height, 1, 0) - np.roll(height, -1, 0)) * strength  # image y is down
    l = np.sqrt(dx * dx + dy * dy + 1)
    return -dx / l * .5 + .5, -dy / l * .5 + .5


def save(name, r, g, nx, ny):
    a = np.dstack([r, g, nx, ny])
    Image.fromarray((np.clip(a, 0, 1) * 255 + .5).astype(np.uint8), 'RGBA').save(f'{OUT}/{name}.png', optimize=True)


# Wood: growth rings warped along the grain, fibres, and dark pores.
warp = spectrum(1.9, ax=2.2, ay=.8, lo=0, hi=14, seed=3)
phase = Y * 13 + warp * .85
ring = phase % 1.0
ring = np.where(ring < .82, (ring / .82) ** 1.7, 1 - (ring - .82) / .18)       # slow early wood, sharp late wood
fibre = spectrum(.55, ax=12, ay=.55, lo=6, hi=260, seed=5)
streak = spectrum(1.1, ax=9, ay=1, lo=2, hi=60, seed=6)
pore_seed = (np.random.default_rng(8).random((N, N)) > .9965).astype(float)
pores = nd.gaussian_filter(pore_seed, [.55, 7], mode='wrap')
pores = np.clip(pores / np.percentile(pores, 99.3), 0, 1) * (.35 + .65 * ring)
r = .80 - .36 * ring + .055 * fibre + .06 * streak - .16 * pores
nx, ny = normal(-ring * .7 + fibre * .16 - pores * 1.2, .5)
save('wood', np.clip(r, 0, 1), pores, nx, ny)

# Marble: domain-warped clouds with thin ridged veins at two scales.
w1, w2 = spectrum(1.9, seed=11, hi=30), spectrum(1.9, seed=12, hi=30)
cloud = wrap(spectrum(1.7, seed=13), Y + w1 * .05, X + w2 * .05)


def veins(seed, width, amount, hi):
    n = spectrum(1.75, seed=seed, hi=hi)
    n = wrap(n, Y + w2 * .045, X + w1 * .045)
    v = np.clip(1 - np.abs(n) / width, 0, 1) ** 1.6
    return v * unit(spectrum(2, seed=seed + 50, hi=8), 30, 85) * amount


v = np.maximum(veins(21, .085, 1, 16), veins(22, .06, .55, 40))
r = .60 + .34 * unit(cloud) - .1 * unit(nd.gaussian_filter(v, 6, mode='wrap'))
save('marble', r, np.clip(v, 0, 1), np.full((N, N), .5), np.full((N, N), .5))

# Metal: brushed streaks and a few longer scratches.
brush = spectrum(.35, ax=40, ay=.6, lo=20, hi=256, seed=31)
broad = spectrum(1.2, ax=20, ay=1, lo=2, hi=50, seed=32)
scratch = nd.gaussian_filter((np.random.default_rng(33).random((N, N)) > .9994).astype(float), [.5, 16], mode='wrap')
scratch = np.clip(scratch / np.percentile(scratch, 99.6), 0, 1)
nx, ny = normal(brush * .22 + broad * .1 - scratch * .3, .55)
save('metal', .62 + .07 * brush + .06 * broad, scratch, nx, ny)

# Crystal: Voronoi fracture planes, each with its own tilt.
P = np.random.default_rng(41).random((46, 2))
d1 = np.full((N, N), 9.)
d2 = np.full((N, N), 9.)
idx = np.zeros((N, N), int)
wx, wy = X + w1 * .006, Y + w2 * .006
for i, (px, py) in enumerate(P):
    dx = np.abs((wx - px + .5) % 1 - .5)
    dy = np.abs((wy - py + .5) % 1 - .5)
    d = np.hypot(dx, dy)
    closer = d < d1
    d2 = np.where(closer, d1, np.minimum(d2, d))
    idx = np.where(closer, i, idx)
    d1 = np.where(closer, d, d1)
edge = np.clip(1 - (d2 - d1) / .009, 0, 1) ** 1.5
tilt = np.random.default_rng(42).uniform(-1, 1, (46, 2))
shade = np.random.default_rng(43).uniform(.25, .9, 46)[idx]
grad = ((X * N % 97) / 97 - .5) * 0
r = shade + .1 * unit(cloud) + grad
nx = .5 + tilt[idx][..., 0] * .30
ny = .5 + tilt[idx][..., 1] * .30
save('crystal', nd.gaussian_filter(r, .7, mode='wrap'), edge, nd.gaussian_filter(nx, .8, mode='wrap'),
     nd.gaussian_filter(ny, .8, mode='wrap'))

# Neon: smoked glass with a faint printed-circuit trace layer.
grid = np.zeros((N, N))
r2 = np.random.default_rng(51)
for _ in range(70):
    x, y = r2.integers(0, 32, 2) * 16
    for _ in range(r2.integers(2, 5)):
        horiz, ln = r2.random() < .5, int(r2.integers(1, 6)) * 16
        for t in range(ln):
            px, py = ((x + t) % N, y) if horiz else (x, (y + t) % N)
            grid[py, px] = 1
        x, y = ((x + ln) % N, y) if horiz else (x, (y + ln) % N)
    yy, xx = np.ogrid[-4:5, -4:5]
    for dy, dx in zip(*np.where(yy ** 2 + xx ** 2 <= 12)):
        grid[(y + dy - 4) % N, (x + dx - 4) % N] = 1
trace = np.clip(nd.gaussian_filter(grid, .9, mode='wrap') * 1.9, 0, 1)
nx, ny = normal(trace, .5)
save('neon', .5 + .12 * unit(cloud), trace, nx, ny)

# Studio light seen in reflections, as a sphere map (rg of the reflected direction). Values are
# square-root encoded with a peak of 4.
M = 256
v, u = np.mgrid[0:M, 0:M] / (M - 1) * 2 - 1
v = -v
z = np.sqrt(np.clip(1 - np.minimum(u * u + v * v, 1), 0, 1))
env = .10 + .22 * (v * .5 + .5) + .10 * z


def softbox(cx, cy, w, h, rot, power, soft=.05):
    c, s = np.cos(rot), np.sin(rot)
    a, b = (u - cx) * c + (v - cy) * s, -(u - cx) * s + (v - cy) * c
    dx, dy = np.abs(a) - w, np.abs(b) - h
    d = np.hypot(np.maximum(dx, 0), np.maximum(dy, 0)) + np.minimum(np.maximum(dx, dy), 0)
    return power * 1 / (1 + np.exp(np.clip(d / soft * 4, -30, 30)))


env += softbox(-.42, .50, .26, .16, .55, 3.0)
env += softbox(.62, .10, .05, .46, -.12, 1.1)
env += softbox(-.72, -.42, .05, .25, .5, .5)
env += softbox(.1, -.78, .35, .05, 0, .45)
Image.fromarray((np.sqrt(np.clip(env / 4, 0, 1)) * 255).astype(np.uint8), 'L').save(f'{OUT}/env.png', optimize=True)

# Decal atlas, 4x4 tiles of 128 px, white with alpha.
T = 128
atlas = np.zeros((T * 4, T * 4))
q, p = np.mgrid[0:T, 0:T]
p = (p + .5) / T * 2 - 1
q = (q + .5) / T * 2 - 1
rad = np.hypot(p, q)
ang = np.arctan2(q, p)


def rsq(half, r_, soft):
    dx, dy = np.abs(p) - half + r_, np.abs(q) - half + r_
    d = np.hypot(np.maximum(dx, 0), np.maximum(dy, 0)) + np.minimum(np.maximum(dx, dy), 0) - r_
    return d, np.clip(.5 - d / soft, 0, 1)


def smooth(a): return a * a * (3 - 2 * a)


tiles = [
    smooth(rsq(.62, .2, .70)[1]),                                                   # 0 block shadow
    np.clip(1 - rad, 0, 1) ** 2.2,                                                  # 1 soft glow
    np.exp(-(rad * 5) ** 2) + .8 * np.exp(-np.abs(p) * 30) * np.exp(-np.abs(q) * 5)
    + .8 * np.exp(-np.abs(q) * 30) * np.exp(-np.abs(p) * 5),                        # 2 star glint
    np.exp(-((rad - .78) / .07) ** 2) + .25 * np.exp(-((rad - .7) / .16) ** 2),     # 3 shock ring
    np.exp(-(rsq(.66, .16, 1)[0] / .06) ** 2) + .4 * np.exp(-np.abs(rsq(.66, .16, 1)[0]) / .13),   # 4 glow outline
    rsq(.86, .2, .04)[1],                                                           # 5 rounded cell
    np.clip(1 - rad, 0, 1) ** 1.3 * unit(spectrum(1.6, seed=61)[:T * 2:2, :T * 2:2]),   # 6 dust puff
    np.exp(-np.abs(q) * 16) * np.clip(1 - np.abs(p), 0, 1) ** 1.5,                  # 7 beam
    np.where(rad < .5, 1, 0) * 1.0,                                                 # 8 dot (hard)
    smooth(rsq(.80, .22, .34)[1]),                                                  # 9 tight contact shadow
]
edge_fade = np.clip((1 - np.maximum(np.abs(p), np.abs(q))) / .06, 0, 1)
for i, t in enumerate(tiles):
    atlas[i // 4 * T:i // 4 * T + T, i % 4 * T:i % 4 * T + T] = np.clip(t, 0, 1) * edge_fade
a8 = (atlas * 255).astype(np.uint8)
Image.fromarray(np.dstack([np.full_like(a8, 255)] * 3 + [a8]), 'RGBA').save(f'{OUT}/fx.png', optimize=True)

# Tileable fine grain that hides banding in dark gradients.
g = unit(spectrum(.0, seed=71), .5, 99.5)[:128, :128]
Image.fromarray((g * 255).astype(np.uint8), 'L').save(f'{OUT}/grain.png', optimize=True)
print({f: os.path.getsize(f'{OUT}/{f}') // 1024 for f in sorted(os.listdir(OUT))}, 'KB')
