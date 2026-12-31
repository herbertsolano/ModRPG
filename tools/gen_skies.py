"""Cielos de las dimensiones: texturas (`textures/environment`) y su composición (`skies/<dimensión>.json`, la lee client/SkyDefinition).
`python3 gen_skies.py` rehace todo; `python3 gen_skies.py vista salida.png` dibuja cómo se ven, con los mismos datos que el juego."""
import json
import os
import sys

import numpy as np
from PIL import Image

from res import A, save, w

STATIC = [1, 1]                                             # [día, noche]
BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16 - 0.47


# ── Ayudas de dibujo ─────────────────────────────────────────────────────────────────────────────────────────────────
def grid(n):
    axis = (np.arange(n) + 0.5) / n * 2 - 1
    x, y = np.meshgrid(axis, axis)
    return x, y, np.hypot(x, y), np.arctan2(y, x)


def noise(height, width, cells_y, cells_x, seed, octaves=4):
    """Ruido que encaja por los lados, de 0 a 1."""
    rng, total, weight = np.random.default_rng(seed), np.zeros((height, width)), 0
    for o in range(octaves):
        cy, cx = cells_y << o, cells_x << o
        lattice = rng.random((cy, cx))
        fy, fx = np.arange(height) / height * cy, np.arange(width) / width * cx
        y0, x0 = fy.astype(int), fx.astype(int)
        ty, tx = ((t * t * (3 - 2 * t)) for t in (fy - y0, fx - x0))
        at = lambda b, a: lattice[np.ix_((y0 + b) % cy, (x0 + a) % cx)]
        row = lambda b: at(b, 0) * (1 - tx) + at(b, 1) * tx
        total += (row(0) * (1 - ty)[:, None] + row(1) * ty[:, None]) / 2 ** o
        weight += 1 / 2 ** o
    return total / weight


def smooth(a, b, v):
    t = np.clip((v - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def colors(value, stops):
    """Rampa de color: valor 0..1 → color entre paradas (posición, color)."""
    pos, cols = [p for p, _ in stops], np.array([c for _, c in stops], float)
    return np.stack([np.interp(value, pos, cols[:, i]) for i in range(3)], -1)


def steps(value, n=9):
    """Escalones con trama: aspecto de píxel, sin degradados lisos."""
    dither = np.tile(BAYER, (value.shape[0] // 4 + 1, value.shape[1] // 4 + 1))[:value.shape[0], :value.shape[1]]
    return np.clip(np.floor(np.clip(value, 0, 1) * n + 0.5 + dither * 0.9) / n, 0, 1)


def picture(name, rgb, alpha):
    data = np.dstack([np.clip(rgb, 0, 255), steps(alpha, 14) * 255]).astype(np.uint8)
    data[data[..., 3] == 0] = 0
    save("environment/" + name, Image.fromarray(data, "RGBA"))


def sphere(x, y, r, light=(-0.55, -0.6, 0.58)):
    """Luz sobre una bola de radio r: 0 en sombra, 1 de cara a la luz."""
    z = np.sqrt(np.clip(1 - (x * x + y * y) / (r * r), 0, 1))
    return np.clip(x / r * light[0] + y / r * light[1] + z * light[2], 0, 1)


def craters(x, y, seed, count, reach):
    rng, relief = np.random.default_rng(seed), np.zeros_like(x)
    for _ in range(count):
        a, d, r = rng.random() * 6.28, rng.random() ** 0.6 * reach, rng.uniform(0.03, 0.12)
        far = np.hypot(x - np.cos(a) * d, y - np.sin(a) * d) / r
        relief += np.where(far < 1, -0.2 * (1 - far ** 4), 0) + np.where((far >= 1) & (far < 1.35), 0.12, 0)
    return relief


# ── Astros ───────────────────────────────────────────────────────────────────────────────────────────────────────────
def dragon_eye(n=192):
    """El sol del Reino del Dragón: un ojo ardiente con la pupila rasgada."""
    x, y, r, a = grid(n)
    turn = (a / 6.2832 + 0.5) * n
    ray = noise(n, n, 3, 18, 5)[(r * n / 3).astype(int) % n, turn.astype(int) % n]
    slit = np.abs(x) / (0.075 * np.sqrt(np.clip(1 - (y / 0.37) ** 2, 1e-4, 1)))
    iris = np.clip(1.15 - r / 0.42 + (ray - 0.5) * 0.9, 0, 1)
    rgb = colors(steps(iris), [(0, (92, 12, 8)), (0.35, (196, 44, 12)), (0.65, (250, 130, 24)), (1, (255, 232, 130))])
    rgb *= np.where(r > 0.385, 0.45, 1)[..., None]
    rgb = np.where(((slit < 1) & (np.abs(y) < 0.37))[..., None], (10, 3, 8), rgb)
    rgb = np.where(((slit >= 1) & (slit < 1.45) & (np.abs(y) < 0.37))[..., None], (255, 240, 170), rgb)
    flame = np.clip(1 - (r - 0.42) / (0.12 + 0.55 * ray ** 1.6), 0, 1)
    fire = colors(steps(flame), [(0, (120, 10, 24)), (0.5, (226, 60, 20)), (1, (255, 196, 84))])
    inside = r < 0.42
    picture("dragon_eye", np.where(inside[..., None], rgb, fire), np.where(inside, 1, flame ** 1.5 * 0.95))


def broken_moon(n=160):
    """Luna partida: los trozos de un lado se alejan."""
    x, y, _, _ = grid(n)
    rng = np.random.default_rng(12)
    seeds = rng.uniform(-0.62, 0.62, (34, 2))
    rgb, alpha = np.zeros((n, n, 3)), np.zeros((n, n))
    rough = noise(n, n, 6, 6, 3)
    for k, (sx, sy) in enumerate(seeds):
        near = np.clip(1 - np.hypot(sx - 0.42, sy + 0.34) / 0.62, 0, 1) ** 1.3
        px, py = x - near * (sx + 0.35) * 0.62, y - near * (sy - 0.3) * 0.62
        own = np.argmin([(px - a) ** 2 + (py - b) ** 2 for a, b in seeds], 0) == k
        mask = own & (np.hypot(px, py) < 0.62)
        edge = np.sort([(px - a) ** 2 + (py - b) ** 2 for a, b in seeds], 0)
        light = sphere(px, py, 0.62) * 0.95 + 0.1 + craters(px, py, 8, 16, 0.55) + (rough - 0.5) * 0.35
        hot = near > 0.12
        tone = colors(steps(light, 8), [(0, (42, 26, 50)), (0.5, (128, 100, 122)), (1, (236, 214, 206))])
        lava = (edge[1] - edge[0] < 0.018) & hot                # el corte aún brilla
        rgb = np.where(mask[..., None], np.where(lava[..., None], (255, 130, 50), tone), rgb)
        alpha = np.where(mask, 1, alpha)
    picture("broken_moon", rgb, alpha)


def black_hole(n=256):
    """Agujero negro con su disco, y la luz del disco doblada por encima y por debajo."""
    x, y, r, a = grid(n)
    x, y = x * 0.96 - y * 0.28, x * 0.28 + y * 0.96
    r, a = np.hypot(x, y), np.arctan2(y, x)
    heat = [(0, (48, 10, 84)), (0.35, (150, 40, 190)), (0.65, (255, 120, 170)), (0.85, (255, 206, 150)), (1, (255, 252, 236))]
    grain = noise(n, n, 20, 4, 21)
    disc = np.hypot(x, y / 0.2)
    swirl = grain[(np.clip(disc, 0, 1.4) * n / 1.4).astype(int) % n, ((np.arctan2(y / 0.2, x) / 6.2832 + 0.5) * n).astype(int) % n]
    band = smooth(0.34, 0.42, disc) * np.clip((0.98 - disc) / 0.56, 0, 1) ** 1.1 * (0.55 + 0.75 * swirl)
    band *= 1.12 - 0.35 * x                                   # el lado que se acerca brilla más
    halo = np.exp(-((r - 0.355) / 0.035) ** 2) + 0.45 * np.exp(-np.clip(r - 0.355, 0, 9) / 0.09) * (r > 0.355)
    hole = r < 0.325
    front = (y > 0) & (band > 0.12)
    glow = np.where(hole & ~front, 0, np.maximum(band, halo))
    rgb = colors(steps(np.clip(glow, 0, 1), 11), heat)
    rgb = np.where((hole & ~front)[..., None], (4, 0, 8), rgb)
    picture("black_hole", rgb, np.where(hole, 1, np.clip(glow * 1.35, 0, 1)))


def galaxy(n=192):
    x, y, _, _ = grid(n)
    x, y = x * 0.9 + y * 0.42, (-x * 0.42 + y * 0.9) * 1.9
    r, a = np.hypot(x, y) + 1e-6, np.arctan2(y, x)
    arm = np.cos(2 * a - 5.2 * np.log(r + 0.06)) * 0.5 + 0.5
    dust = noise(n, n, 8, 8, 31)
    light = np.exp(-r * 3.1) * (0.35 + 1.5 * arm ** 2 * (0.4 + dust)) + np.exp(-(r / 0.13) ** 2)
    light *= smooth(1, 0.7, r)
    sparkle = (np.random.default_rng(4).random((n, n)) > 0.985) & (light > 0.12)
    value = np.clip(light + sparkle * 0.5, 0, 1)
    picture("galaxy", colors(steps(value), [(0, (70, 40, 190)), (0.4, (170, 90, 240)), (0.7, (255, 170, 220)), (1, (255, 250, 230))]), np.clip(value * 1.3, 0, 1))


def ringed_planet(n=256):
    x, y, _, _ = grid(n)
    x, y = x * 0.94 + y * 0.34, -x * 0.34 + y * 0.94
    r, size = np.hypot(x, y), 0.46
    wave = noise(n, n, 5, 5, 41)
    stripe = noise(n, 4, 9, 1, 44)[(np.clip((y + (wave - 0.5) * 0.09) / size * 0.5 + 0.5, 0, 0.999) * n).astype(int), 0]
    light = sphere(x, y, size) * 1.05 + 0.12
    rgb = colors(steps(stripe * 1.5 - 0.25, 7), [(0, (120, 150, 206)), (0.4, (170, 200, 236)), (0.7, (240, 226, 214)), (1, (250, 196, 176))])
    storm = np.hypot((x - 0.12) / 0.11, (y - 0.14) / 0.05)
    rgb = np.where((storm < 1)[..., None], (236, 150, 140), rgb)
    rgb = rgb * (0.4 + 0.75 * steps(light, 8))[..., None] + np.array([26, 40, 84]) * (1 - steps(light, 8))[..., None]
    alpha = (r < size).astype(float)
    flat = np.hypot(x, y / 0.24)
    lines = noise(4, n, 1, 26, 47)[0][(np.clip((flat - 0.56) / 0.42, 0, 0.999) * n).astype(int)]
    ring = (flat > 0.58) & (flat < 0.96) & ~((flat > 0.78) & (flat < 0.81)) & ((r > size) | (y > 0))
    shadow = np.where((x > 0.12) & (y < 0) & (r < 0.7), 0.5, 1)
    ring_rgb = colors(steps(lines, 6), [(0, (176, 160, 190)), (1, (255, 240, 222))]) * shadow[..., None]
    rgb = np.where(ring[..., None], ring_rgb, rgb)
    picture("ringed_planet", rgb, np.where(ring, 0.55 + 0.45 * lines, alpha))


def sky_sun(n=128):
    x, y, r, a = grid(n)
    beams = np.clip(np.cos(a * 4) * 0.5 + 0.5, 0, 1) ** 14 * 0.6 + np.clip(np.cos(a * 4 + np.pi) * 0.5 + 0.5, 0, 1) ** 20 * 0.35
    glow = np.exp(-np.clip(r - 0.24, 0, 9) / 0.13) * 0.8 + beams * np.clip(1 - r / 0.95, 0, 1)
    square = np.maximum(np.abs(x), np.abs(y)) * 0.55 + r * 0.45                                  # disco algo cuadrado, como el del juego
    core = square < 0.24
    rgb = colors(steps(np.where(core, 1.15 - square, glow)), [(0, (255, 170, 90)), (0.5, (255, 220, 140)), (1, (255, 255, 240))])
    picture("sky_sun", rgb, np.where(core, 1, np.clip(glow, 0, 1) * smooth(1, 0.8, r)))


def sea_moon(n=160):
    x, y, r, _ = grid(n)
    size = 0.56
    seas = noise(n, n, 4, 4, 52)
    light = sphere(x, y, size) * 0.9 + 0.18 + craters(x, y, 50, 22, 0.5) - smooth(0.5, 0.62, seas) * 0.28
    rgb = colors(steps(light, 8), [(0, (10, 52, 84)), (0.45, (60, 158, 176)), (0.8, (170, 238, 226)), (1, (244, 255, 246))])
    glow = np.clip(1 - (r - size) / 0.42, 0, 1) ** 2.2 * 0.5
    picture("sea_moon", np.where((r < size)[..., None], rgb, (90, 220, 220)), np.where(r < size, 1, glow))


def dusk_sun(n=192):
    """Sol enorme que nunca acaba de ponerse, cortado por jirones de bruma."""
    x, y, r, _ = grid(n)
    size = 0.5
    haze = noise(n, n, 36, 2, 61)
    height = y / size * 0.5 + 0.5
    rgb = colors(steps(np.clip(height, 0, 1), 10), [(0, (255, 236, 150)), (0.45, (255, 156, 84)), (0.8, (240, 80, 96)), (1, (176, 44, 120))])
    cut = (haze > 0.68 - 0.13 * np.clip(height, 0, 1)) & (height > 0.3)
    glow = np.exp(-np.clip(r - size, 0, 9) / 0.17) * 0.55 * smooth(1, 0.7, r)
    picture("dusk_sun", np.where((r < size)[..., None], rgb, (255, 120, 90)), np.where(r < size, np.where(cut, 0.45, 1), glow))


# ── Bandas que rodean el horizonte (en blanco; el color lo pone el cielo) ────────────────────────────────────────────
def bands(width=256):
    white = lambda h: np.full((h, width, 3), 255.0)
    edge = lambda h, p=1.0: np.sin(np.linspace(0, np.pi, h))[:, None] ** p
    cloud, veil = noise(128, width, 3, 5, 71, 5), noise(128, width, 2, 4, 72, 4)
    body = np.clip((cloud * 0.65 + veil * 0.5 - 0.5) * 3.2, 0, 1)
    rgb = colors(steps(body, 8), [(0, (150, 150, 150)), (1, (255, 255, 255))])
    picture("nebula", rgb, body * edge(128, 0.8))
    rows = np.linspace(0, 1, 64)[:, None]
    foot = 0.72 + 0.2 * (noise(8, width, 1, 5, 81, 3)[:1] - 0.5) * 2
    rays = noise(8, width, 1, 40, 82, 2)[:1]
    power = noise(8, width, 1, 6, 83, 2)[:1]
    curtain = smooth(foot + 0.05, foot, rows) * np.clip(1 - (foot - rows) / (0.35 + 0.45 * rays), 0, 1) ** 1.6 * smooth(0.3, 0.6, power) * (0.45 + 0.75 * rays)
    picture("aurora", white(64), np.clip(curtain * 1.2, 0, 1))
    streak = noise(64, width, 12, 3, 91, 3)
    picture("streaks", white(64), np.clip((streak - 0.5) * 4, 0, 1) * edge(64))
    isles(width)


def isles(width):
    """Islas flotantes muy lejanas, con sus cascadas."""
    h, rng = 64, np.random.default_rng(7)
    alpha, rgb = np.zeros((h, width)), np.full((h, width, 3), 255.0)
    for cx, top, half in ((26, 30, 17), (78, 18, 9), (122, 36, 22), (176, 24, 12), (206, 40, 9), (238, 30, 13)):
        for dx in range(-half, half + 1):
            u = 1 - abs(dx) / (half + 1)
            up, down = int(3 * u + rng.random() * 1.6), int(half * 0.95 * u ** 1.3 + rng.random() * 3)
            col = (cx + dx) % width
            alpha[top - up:min(h, top + down), col] = 1
            rgb[top - up:top + 1, col] = (222, 255, 226)
            rgb[top + 1:min(h, top + down), col] = (196, 206, 236) if dx < half * 0.2 else (170, 180, 222)
            if rng.random() < 0.3:                             # árboles
                alpha[top - up - 2:top - up, col] = 1
                rgb[top - up - 2:top - up, col] = (186, 232, 206)
        fall = (cx + half // 3) % width
        alpha[top:min(h, top + half + 14), fall] = np.maximum(alpha[top:min(h, top + half + 14), fall], 0.6)
        rgb[top:min(h, top + half + 14), fall] = 255
    picture("far_isles", rgb, alpha)


# ── Composición ──────────────────────────────────────────────────────────────────────────────────────────────────────
def color(text):
    return int(text, 16)


def body(texture, yaw, pitch, size, alpha=STATIC, tint="ffffff", roll=0, spin=0, orbit=False, add=False):
    """Astro: `yaw` 0 = sur, 90 = oeste; `size` en grados; `orbit` = gira con la hora (yaw = grados tras el sol)."""
    return dict(texture=texture, yaw=yaw, pitch=pitch, size=size, alpha=alpha, color=color(tint), roll=roll, spin=spin, orbit=orbit, add=add)


def band(texture, low, high, repeat, drift, alpha=STATIC, tint="ffffff", add=True):
    """Banda alrededor del horizonte entre dos alturas; `drift` = vueltas de textura por minuto."""
    return dict(texture=texture, band=True, low=low, high=high, repeat=repeat, drift=drift, alpha=alpha, color=color(tint), add=add)


def sky(zenith, middle, stars, layers, glow=None, meteors=0):
    """`zenith`/`middle` = [día, noche]; el horizonte es siempre el color de la niebla, para que el terreno se funda con él."""
    count, tints, size, alpha = stars
    out = dict(zenith=[color(c) for c in zenith], middle=[color(c) for c in middle],
               stars=dict(count=count, colors=[color(c) for c in tints], size=size, alpha=alpha), meteors=meteors, layers=layers)
    if glow:
        out["glow"] = dict(yaw=glow[0], color=color(glow[1]), strength=glow[2])
    return out


SKIES = {
    "dragon_realm": sky(["0a0410"] * 2, ["3a1026"] * 2, (900, ["ffd0a0", "ff9a70", "ffffff"], 0.5, STATIC), [
        band("nebula", 8, 74, 2, 0.02, [0.55, 0.55], "c02828"), band("nebula", 30, 88, 3, -0.03, [0.35, 0.35], "7a2ac0"),
        body("broken_moon", 118, 40, 30, roll=-14), body("dragon_eye", 0, 34, 58)], glow=(0, "ff5a1e", 0.8), meteors=9),
    "void_lands": sky(["05020c"] * 2, ["1e0c3a"] * 2, (1600, ["ffffff", "c8b0ff", "90f0ff", "ffb0e8"], 0.45, STATIC), [
        band("nebula", 2, 60, 2, 0.015, [0.5, 0.5], "6a2ad0"), band("nebula", 24, 86, 3, -0.02, [0.32, 0.32], "2090c0"),
        body("galaxy", 205, 48, 46, spin=0.25, add=True), body("black_hole", 20, 36, 74)], glow=(20, "a040ff", 0.5), meteors=14),
    "sky_realm": sky(["2f7fe6", "081034"], ["9ad4ff", "24346e"], (1100, ["ffffff", "ffe9c0", "c0dcff"], 0.45, [0, 1]), [
        band("aurora", 10, 62, 2, 0.12, [0, 0.8], "60ffc0"), band("aurora", 22, 78, 3, -0.08, [0, 0.5], "c080ff"), body("ringed_planet", 150, 38, 50, [0.6, 1], roll=8),
        body("sky_sun", 0, 0, 40, [1, 1], orbit=True), body("sea_moon", 180, 0, 16, [0.2, 1], "ffe6d8", orbit=True),
        band("streaks", 12, 50, 3, 0.1, [0.35, 0.08], add=False), band("far_isles", -9, 11, 2, 0.01, [0.8, 0.35], "dcecff", add=False)], meteors=12),
    "sea_abyss": sky(["1a5a86", "020a1c"], ["5cb8c4", "0a3a54"], (1000, ["ffffff", "a0fff0", "80c8ff"], 0.45, [0, 1]), [
        band("nebula", 6, 60, 2, 0.02, [0, 0.4], "10a0a0"), body("sky_sun", 0, 0, 30, [1, 1], "d8fff4", orbit=True),
        body("sea_moon", 200, 26, 44, [0.55, 1]), body("broken_moon", 245, 44, 13, [0.45, 1], "a8e8ff", roll=40),
        band("aurora", 6, 56, 3, 0.16, [0, 0.95], "30ffd8"), band("streaks", 6, 40, 2, 0.12, [0.45, 0.12], "e0fffa", add=False)], meteors=16),
    "dusk_forest": sky(["1c1450"] * 2, ["a8487c"] * 2, (1000, ["ffffff", "ffd8f0", "ffe8b0"], 0.45, [0.8, 0.8]), [
        band("nebula", 34, 88, 2, 0.02, [0.3, 0.3], "6a4ae0"), body("dusk_sun", 90, 9, 62), body("sea_moon", 268, 44, 15, tint="ffe0f0"),
        band("aurora", 30, 80, 2, 0.08, [0.45, 0.45], "ffb060"), band("streaks", 3, 34, 2, 0.05, [0.7, 0.7], "ff9a7a", add=False),
        band("streaks", 14, 52, 3, -0.04, [0.4, 0.4], "c070c0", add=False)], glow=(90, "ff8a3c", 1), meteors=18),
}


def generate():
    for draw in (dragon_eye, broken_moon, black_hole, galaxy, ringed_planet, sky_sun, sea_moon, dusk_sun, bands):
        draw()
    for name, data in SKIES.items():
        w(f"{A}/skies/{name}.json", data)


# ── Vista previa: las mismas cuentas que client/DimensionSky ─────────────────────────────────────────────────────────
def preview(path):
    width, height = 760, 428
    rgb = lambda c: np.array([c >> 16 & 255, c >> 8 & 255, c & 255], float)
    lerp = lambda a, b, t: a + (b - a) * t
    shots = (("dragon_realm", 25, 24, 0.5, "141014"), ("void_lands", 4, 22, 0.5, "1a0d26"), ("sky_realm", 145, 24, 0.12, "c0e4ff"),
             ("sky_realm", 150, 26, 0.5, "141c38"), ("sea_abyss", 212, 24, 0.5, "06202e"), ("dusk_forest", 82, 20, 0.4, "a0587a"))
    sheet = Image.new("RGB", (width * 2, height * 3))
    for i, (name, yaw, pitch, angle, fog) in enumerate(shots):
        data, day = SKIES[name], float(np.clip(np.cos(angle * 2 * np.pi) * 2 + 0.5, 0, 1))
        pick = lambda pair: lerp(np.asarray(pair[1], float), np.asarray(pair[0], float), day)
        direction = lambda yy, pp: np.array([-np.sin(yy) * np.cos(pp), np.sin(pp), np.cos(yy) * np.cos(pp)])
        yy, pp = np.radians(yaw), np.radians(pitch)
        forward, right = direction(yy, pp), np.array([-np.cos(yy), 0, -np.sin(yy)])
        up = -np.cross(forward, right) if np.cross(forward, right)[1] < 0 else np.cross(forward, right)
        sx, sy = np.meshgrid((np.arange(width) + 0.5) / width * 2 - 1, 1 - (np.arange(height) + 0.5) / height * 2)
        tan = np.tan(np.radians(37))
        rays = forward + right * (sx * tan * width / height)[..., None] + up * (sy * tan)[..., None]
        rays /= np.linalg.norm(rays, axis=-1, keepdims=True)
        elevation, turn = np.degrees(np.arcsin(rays[..., 1])), np.degrees(np.arctan2(-rays[..., 0], rays[..., 2]))
        base = rgb(color(fog))
        zenith, middle = pick([rgb(c) for c in data["zenith"]]), pick([rgb(c) for c in data["middle"]])
        t1, t2 = np.clip(elevation / 14, 0, 1)[..., None], np.clip((elevation - 14) / 56, 0, 1)[..., None]
        img = lerp(lerp(base, middle, t1), zenith, t2)
        if "glow" in data:
            g = data["glow"]
            near = np.clip(np.cos(np.radians(turn - g["yaw"])), 0, 1) ** 3 * np.clip(1 - np.abs(elevation - 6) / 40, 0, 1)
            img = lerp(img, rgb(g["color"]), (near * g["strength"] * 0.6)[..., None])
        rng, stars = np.random.default_rng(1), data["stars"]
        for _ in range(stars["count"]):
            v = rng.normal(size=3)
            v /= np.linalg.norm(v)
            f = v @ forward
            if f > 0.2 and v[1] > -0.1:
                px, py = (v @ right / f / (tan * width / height) + 1) / 2 * width, (1 - v @ up / f / tan) / 2 * height
                if 1 < px < width - 2 and 1 < py < height - 2:
                    s = rng.integers(1, 3)
                    tint = rgb(stars["colors"][rng.integers(len(stars["colors"]))])
                    img[int(py):int(py) + s, int(px):int(px) + s] += tint * pick(stars["alpha"]) * rng.uniform(0.4, 1)
        for layer in data["layers"]:
            tex = np.asarray(Image.open(f"{A}/textures/environment/{layer['texture']}.png").convert("RGBA"), float)
            if layer.get("band"):
                u, v = turn / 360 * layer["repeat"] % 1, (layer["high"] - elevation) / (layer["high"] - layer["low"])
                hit, fade = (v >= 0) & (v < 1), 1
            else:
                if layer["orbit"]:
                    a = (angle + layer["yaw"] / 360) * 2 * np.pi
                    n, r, q = np.array([-np.sin(a), np.cos(a), 0]), np.array([0, 0, 1.0]), np.array([-np.cos(a), -np.sin(a), 0])
                else:
                    a, b = np.radians(layer["yaw"]), np.radians(layer["pitch"])
                    n, r = direction(a, b), np.array([-np.cos(a), 0, -np.sin(a)])
                    q = np.array([np.sin(a) * np.sin(b), np.cos(b), -np.cos(a) * np.sin(b)])
                c, s = np.cos(np.radians(layer["roll"])), np.sin(np.radians(layer["roll"]))
                r, q = r * c + q * s, q * c - r * s
                depth, half = rays @ n, np.tan(np.radians(layer["size"] / 2))
                u, v = (rays @ r / depth / half + 1) / 2, (1 - rays @ q / depth / half) / 2
                hit, fade = (depth > 0) & (u >= 0) & (u < 1) & (v >= 0) & (v < 1), np.clip((n[1] + 0.12) * 6, 0, 1)
            texel = tex[(np.clip(v, 0, 0.999) * tex.shape[0]).astype(int), (np.clip(u, 0, 0.999) * tex.shape[1]).astype(int)]
            alpha = (texel[..., 3] / 255 * pick(layer["alpha"]) * fade * hit)[..., None]
            tint = texel[..., :3] * rgb(layer["color"]) / 255
            img = img + tint * alpha if layer["add"] else img * (1 - alpha) + tint * alpha
            img = np.clip(img, 0, 255)
        shape = noise(4, width, 1, 6, 5 + i, 5)[0] * 60 + height * 0.86
        ground = np.arange(height)[:, None] > shape
        img = np.where((ground if name != "sky_realm" else np.zeros_like(ground))[..., None], base * 0.35, img)
        sheet.paste(Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)), (i % 2 * width, i // 2 * height))
    sheet.save(path)


if __name__ == "__main__":
    generate()
    if len(sys.argv) > 2 and sys.argv[1] == "vista":
        preview(sys.argv[2])
