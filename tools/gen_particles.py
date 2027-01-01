"""Partículas propias: dibujos (`textures/particle`) y sus listas de cuadros (`particles/<id>.json`).
`python3 gen_particles.py` rehace todo; `python3 gen_particles.py vista salida.png` los enseña en una hoja. Cómo se mueven: client/ParticleStyles."""
import math
import os
import sys

import numpy as np
from PIL import Image

from gen_skies import grid, noise, smooth
from res import A, png, w


def color(text):
    return np.array([int(text[i:i + 2], 16) for i in (0, 2, 4)], float)


def paint(heat, ramp, alpha=1.0):
    """Imagen de pocos tonos: `heat` 0..1 elige color en `ramp` (de borde a centro); 0 o menos es transparente."""
    steps = np.array([color(c) for c in ramp.split()])
    index = np.clip((heat * len(steps)).astype(int), 0, len(steps) - 1)
    out = np.zeros((*heat.shape, 4))
    out[..., :3] = steps[index]
    out[..., 3] = np.where(heat > 0, 255 * np.clip(alpha, 0, 1), 0)
    return Image.fromarray(out.round().astype(np.uint8), "RGBA")


def letters(rows, **colors):
    img = Image.new("RGBA", (len(rows[0]), len(rows)))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                img.putpixel((x, y), (*color(colors[c]).astype(int).tolist(), 255))
    return img


# ── Fuego, humo y espíritus ──────────────────────────────────────────────────────────────────────────────────────────
def flame(t, hot, cold, seed=3):
    """Llamarada: nace redonda y blanca, se estira en lenguas y acaba en jirones oscuros."""
    n = 16
    x, y, _, _ = grid(n)
    wob = noise(n * 4, n, 8, 3, seed, 3)[int(t * 40):int(t * 40) + n]
    up = (1 - y) / 2                                         # 0 abajo, 1 arriba
    wide = (0.8 + 0.25 * math.sin(t * math.pi)) * np.sqrt(np.clip(up * 2.6, 0, 1)) * (1 - up ** (2.6 - 1.4 * t))
    body = 1 - np.abs(x + (wob - 0.5) * up * 1.3) / np.maximum(wide, 0.01)
    body = np.where(up > 0.05, body, 0) - smooth(0.35, 1, t) * (wob * 1.5 - 0.15)
    return paint(np.clip(body * (1.25 - 0.8 * t) + 0.12 * (body > 0), 0, 0.999) * (body > 0.06), hot if t < 0.62 else cold, 1 - 0.55 * smooth(0.6, 1, t))


def shade(t):
    """Espectro: calavera de humo que se deshace por abajo."""
    n = 16
    x, y, _, _ = grid(n)
    wob = noise(n * 3, n, 6, 3, 21, 3)[int(t * 30):int(t * 30) + n]
    skull = 1 - np.hypot(x * 1.5, (y + 0.38) * 1.75)
    trail = (1 - np.abs(x + np.sin(y * 4 + t * 6.28) * 0.18) / np.clip(0.62 - 0.55 * (y + 0.2), 0.05, 1)) * (y > -0.3) * 0.75
    body = np.maximum(skull, trail) - (wob - 0.42) * (0.5 + 1.3 * t) * smooth(-0.5, 0.6, y + t)
    eyes = (np.hypot((np.abs(x) - 0.26) * 1.1, y + 0.36) < 0.16) | ((np.abs(x) < 0.14) & (np.abs(y + 0.02) < 0.1))
    heat = np.clip(body + 0.15, 0, 0.999) * (body > 0.05)
    img = paint(heat, "141a2c 24385a 3c6a8c 78bcc4 d4fff4", 0.95 - 0.5 * t)
    for i, j in zip(*np.nonzero(eyes & (heat > 0))):
        img.putpixel((int(j), int(i)), (10, 8, 24, 255))
    return img


# ── Hielo, rayo, roca y magia ────────────────────────────────────────────────────────────────────────────────────────
def frost(seed):
    """Copo de seis puntas, distinto en cada dibujo."""
    n = 15
    heat, rng = np.zeros((n, n)), np.random.default_rng(seed)
    c, twig, twig2 = n // 2, rng.integers(2, 5), rng.integers(4, 7)
    for arm in range(6):
        a = math.pi / 3 * arm + math.pi / 6 * (seed % 2)
        for r in np.arange(0, 7.3, 0.4):
            heat[round(c + math.sin(a) * r), round(c + math.cos(a) * r)] = 0.95 if r < 4 else 0.7
        for start, long in ((twig, 2.4), (twig2, 1.5)):
            for side in (-1, 1):
                for r in np.arange(0, long, 0.5):
                    py, px = c + math.sin(a) * start + math.sin(a + side) * r, c + math.cos(a) * start + math.cos(a + side) * r
                    if 0 <= round(py) < n and 0 <= round(px) < n:
                        heat[round(py), round(px)] = max(heat[round(py), round(px)], 0.45)
    halo = sum(np.roll(heat, s, a) for s in (-1, 1) for a in (0, 1)) > 0
    return paint(np.where(heat > 0, heat, 0.1 * halo), "4f9be0 8fd0fa c8f0ff ffffff", np.where(heat > 0, 1, 0.45))


def bolt(seed):
    """Chispa: un rayo quebrado con una rama."""
    n, rng = 16, np.random.default_rng(seed)
    core = np.zeros((n, n), bool)

    def crack(x, y, dx, dy, steps):
        for i in range(steps):
            if i % 3 == 0:
                bend = rng.uniform(-0.9, 0.9)
            x, y = x + dx + bend * dy, y + dy - bend * dx
            if not (1 <= round(x) < n - 1 and 1 <= round(y) < n - 1):
                return
            core[round(y), round(x)] = True
            if i == steps // 3:
                yield x, y
    for x, y in list(crack(2, 2 + rng.integers(0, 4), 0.72, 0.6, 20)):
        list(crack(x, y, 0.3 * rng.choice([-1, 1]), 0.8, 7))
    near = core | sum(np.roll(core, s, a) for s in (-1, 1) for a in (0, 1)) > 0
    return paint(np.where(core, 0.99, 0.5 * near), "6a5cff 8f9bff ffffff", np.where(core, 1, 0.6))


def rubble(seed):
    """Esquirla de roca con luz arriba a la izquierda."""
    n, rng = 9, np.random.default_rng(seed)
    x, y, r, a = grid(n)
    sides = rng.integers(4, 7)
    cuts = [(k * 2 * math.pi / sides + rng.uniform(-0.3, 0.3), rng.uniform(0.5, 0.9)) for k in range(sides)]
    inside = np.min([reach - (x * math.cos(k) + y * math.sin(k)) for k, reach in cuts], axis=0)
    light = 0.5 - 0.32 * (x + y) + (noise(n, n, 4, 4, seed, 1) - 0.5) * 0.35
    return paint(np.where(inside > 0, np.clip(np.where(inside < 0.16, light - 0.25, light), 0.02, 0.99), 0), "39322c 594d42 7d6d5b a39279 cdbd9f")


def void(t):
    """Fragmento de vacío: un rombo negro con filo violeta que se pliega sobre sí mismo."""
    x, y, r, a = grid(13)
    turn = t * 0.9
    u, v = x * math.cos(turn) + y * math.sin(turn), y * math.cos(turn) - x * math.sin(turn)
    edge = (0.95 - 0.65 * t) - (np.abs(u) * (1.5 + t) + np.abs(v))
    img = np.where(edge > 0.34, 0.05, np.where(edge > 0.16, 0.55, np.where(edge > 0, 0.95, 0)))
    rays = ((np.abs(x) < 0.09) | (np.abs(y) < 0.09)) & (r < 0.95 - 0.5 * t) & (edge <= 0)
    return paint(np.where(rays, 0.3, img), "0a0416 5a1fb0 a450ff f0c8ff", np.where(rays, 0.6, 1))


GLYPHS = ["..#..|.#.#.|#.#.#|.#.#.|..#..|..#..|.###.", "#...#|##.##|#.#.#|#...#|#.#.#|##.##|#...#", "..#..|..##.|..#.#|..##.|.##..|#.#..|..#..",
          "#####|....#|..##.|.#...|.###.|...#.|####.", ".#.#.|.#.#.|#####|..#..|#####|.#.#.|.#.#.", "#..#.|#..#.|##.#.|#.##.|#..#.|#...#|#..#.",
          ".###.|#...#|#.#.#|#.###|#....|.#..#|..##.", "..#..|.###.|#.#.#|..#..|..#..|.#.#.|#...#"]


def rune(rows):
    core = np.pad(np.array([[c == "#" for c in row] for row in rows.split("|")]), 2)
    near = sum(np.roll(core, s, a) for s in (-1, 1) for a in (0, 1)) > 0
    return paint(np.where(core, 0.99, 0.3 * near), "7a30d8 c080ff fff0ff", np.where(core, 1, 0.45))


# ── Luces, ondas y tajos ─────────────────────────────────────────────────────────────────────────────────────────────
def orb(n, size, ramp, halo=0.45):
    """Bolita de luz con su resplandor."""
    _, _, r, _ = grid(n)
    return paint(np.where(r < size, 0.999 - 0.5 * (r / size) ** 2, np.where(r < 0.98, 0.45 * (1 - r), 0)), ramp, np.where(r < size, 1, halo * (1 - r) / (1 - size)))


def jellyfish(t):
    """Medusa diminuta que late."""
    n = 13
    x, y, r, _ = grid(n)
    pulse = 0.5 + 0.12 * math.cos(t * 6.28)
    bell = (np.hypot(x / pulse, (y + 0.25) / 0.5) < 1) & (y < 0.02)
    arms = (np.abs(np.abs(x) - 0.3 - 0.1 * np.sin(y * 6 + t * 6.28)) < 0.09) & (y >= 0) & (y < 0.75) | (np.abs(x - 0.12 * np.sin(y * 7 + t * 6.28)) < 0.08) & (y >= 0) & (y < 0.9)
    shine = np.where(bell, 0.72 - 0.35 * y - 0.3 * np.abs(x), np.where(arms, 0.42, np.where(r < 0.95, 0.1, 0)))
    return paint(np.clip(shine, 0, 0.99), "1aa0b0 30d8c8 8cffe0 f0fff8", np.where(bell, 1, np.where(arms, 0.75, 0.28 * (1 - r))))


def firefly(t):
    glow = 0.25 + 0.75 * (0.5 - 0.5 * math.cos(t * 6.28))
    return orb(11, 0.2 + 0.1 * glow, "c8a020 e8e040 f8ff90 ffffff", 0.6 * glow)


def glint(t):
    """Destello de cuatro puntas que se abre y se cierra."""
    x, y, r, _ = grid(15)
    size = math.sin(math.pi * (0.12 + 0.8 * t))
    star = size - (np.sqrt(np.abs(x)) + np.sqrt(np.abs(y))) ** 2 * 0.95
    return paint(np.clip(star * 1.4, 0, 0.999) * (star > 0), "70c8ff b8e8ff fff6d8 ffffff")


def echo(t):
    """Latido de sculk: un aro que se abre, con cuatro marcas."""
    _, _, r, a = grid(24)
    at = 0.15 + 0.75 * t
    near = np.abs(r - at) < 0.1 - 0.05 * t
    marks = (np.abs(r - at * 0.55) < 0.06) & (np.abs(np.sin(a * 2)) > 0.75)
    return paint(np.where(near, 0.95 - 0.5 * t, np.where(marks, 0.3, 0)), "0c6078 18a8b8 60f0e8 e0fffc", 1 - 0.7 * t)


def shockwave(t):
    """Onda en el suelo, en grises: el juego la tiñe y la hace crecer."""
    n = 64
    _, _, r, a = grid(n)
    at, rough = 0.2 + 0.72 * t, noise(n, n, 8, 8, 5, 3)
    front = smooth(at - 0.34 + 0.12 * t, at, r + (rough - 0.5) * 0.12) * (r < at + 0.03)
    crest = np.abs(r - at) < 0.035
    dust = np.where(crest, 0.99, front * (0.35 + 0.5 * rough))
    keep = (rough + front * 0.5 > 0.5 + 0.32 * t) | crest & (rough > 0.28 + 0.3 * t)
    return paint(np.where(keep & (dust > 0.12), dust, 0), "8c8c8c b0b0b0 d4d4d4 ffffff", np.where(crest, 1, 0.75 * front) * (1 - 0.6 * t))


def slash(t):
    """Tajo: media luna que barre de izquierda a derecha y se afila al apagarse."""
    n = 32
    x, y, r, a = grid(n)
    along = np.mod(a + math.pi * 1.06, 2 * math.pi) / (1.12 * math.pi)         # 0 a la izquierda, 1 a la derecha, por arriba
    head, tail = min(1, 0.25 + t * 1.5), max(0, t * 1.45 - 0.5)
    inside = (along < head) & (along > tail)
    way = np.clip((along - tail) / max(head - tail, 0.01), 0, 1)
    thick = 0.46 * np.sqrt(way) * (1 - 0.6 * t) * np.clip((1.02 - way) * 9, 0, 1)
    depth = (r - (0.88 - thick)) / np.maximum(thick, 0.01)
    return paint(np.where(inside & (depth > 0) & (r < 0.9), np.clip(depth, 0.02, 0.99), 0), "7fb4e8 b8dcf8 eef8ff ffffff", 0.35 + 0.65 * np.clip(depth, 0, 1))


LEAVES = [["....gg.", "..gGGg.", ".gGlGg.", ".GlGGg.", "gGGgg..", "sgg....", "s......"], [".......", ".gGGGg.", "gGlllGg", "sgGGGg.", "..ggg..", "......."],
          ["..g..", ".gGg.", ".GlG.", "gGlGg", "gGlGg", ".GGg.", "..g..", "..s.."], ["gg.....", "gGGg...", ".GlGGg.", "..gGlGg", "...gGGs", ".....ss"]]
PETALS = [["..pp.", ".pPPp", "pPwPp", "pPPp.", ".pp.."], [".ppp..", "pPwPp.", ".pPPPp", "..ppp."], ["pp.", "pPp", "pwP", "pPp", ".p."]]

EMBER = "a01808 e04808 ff9820 ffe878 ffffff"
FRAMES = {
    "dragon_flame": [flame(i / 7, "b01c04 f05008 ff9a18 ffd850 fffbe0", "33191a 642414 b03a10 f0741c") for i in range(8)],
    "soul_flame": [flame(i / 7, "0c5a7c 1496b0 38d8d8 9cfff0 f4fffc", "0e2836 124a5c 1c8090 40c8cc", 9) for i in range(8)],
    "ember": [orb(7, s, EMBER) for s in (0.3, 0.45, 0.6)],
    "frost": [frost(s) for s in range(4)],
    "spark": [bolt(s) for s in (2, 5, 9, 14)],
    "shade": [shade(i / 5) for i in range(6)],
    "leaf": [letters(r, g="2f8a3a", G="5cc850", l="c8f890", s="6a4a28") for r in LEAVES],
    "petal": [letters(r, p="e888b0", P="ffb8d0", w="fff0f4") for r in PETALS],
    "rubble": [rubble(s) for s in range(4)],
    "void_mote": [void(i / 5) for i in range(6)],
    "echo": [echo(i / 6) for i in range(7)],
    "jellyfish": [jellyfish(i / 6) for i in range(6)],
    "spore": [orb(9, s, "4a7a10 8ac820 d0ff50 f8ffc0", 0.5) for s in (0.35, 0.5, 0.65)],
    "firefly": [firefly(i / 8) for i in range(8)],
    "rune": [rune(g) for g in GLYPHS],
    "glint": [glint(i / 6) for i in range(7)],
    "shockwave": [shockwave(i / 7) for i in range(8)],
    "slash": [slash(i / 6) for i in range(7)],
}


def generate():
    for name, frames in FRAMES.items():
        for i, img in enumerate(frames):
            png(os.path.join(A, "textures", "particle", f"{name}_{i}.png"), img)
        w(f"particles/{name}.json", {"textures": [f"mimod:{name}_{i}" for i in range(len(frames))]}, A)


def sheet(path):
    cell, sheet = 72, Image.new("RGBA", (72 * 17 + 8, 72 * 9), (22, 24, 34, 255))
    for i, frames in enumerate(FRAMES.values()):
        for j, img in enumerate(frames):
            k = max(1, 64 // max(img.size))
            big = img.resize((img.width * k, img.height * k), Image.NEAREST)
            x, y = (i % 2) * (cell * 8 + cell + 8) + j * cell, i // 2 * cell
            sheet.alpha_composite(big, (x + (cell - big.width) // 2, y + (cell - big.height) // 2))
    sheet.save(path)


if __name__ == "__main__":
    sheet(sys.argv[2]) if sys.argv[1:2] == ["vista"] else generate()
