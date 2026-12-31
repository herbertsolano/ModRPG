#!/usr/bin/env python3
"""
Genera las texturas del mod Dragon Realm (bloques, objetos, armadura y criaturas).

Todas las texturas se pintan de cero con ruido y paletas propias. Los modelos y texturas de las
criaturas están en gen_rigs.py (se ejecuta al final de este script).

Uso (desde la raíz del proyecto):
    python3 tools/gen_textures.py

Requiere Pillow (pip install pillow). Cambia colores o semillas y vuelve a ejecutarlo.
"""
import math
import os
import random

from PIL import Image

from res import A, png

ROOT = os.path.join(A, "textures")


def out(path, img):
    png(os.path.join(ROOT, path), img)


def clamp(v):
    return max(0, min(255, int(v)))


def shade(c, f):
    return tuple(clamp(x * f) for x in c[:3]) + ((c[3],) if len(c) == 4 else ())


def jitter(rng, c, amount):
    d = rng.uniform(-amount, amount)
    return tuple(clamp(x + d) for x in c[:3]) + ((c[3],) if len(c) == 4 else (255,))


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


# ------------------------------------------------------------------------------------------- bloques

# ------------------------------------------------------------------------------------------- objetos

def item_from_art(art, palette):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(art):
        for x, ch in enumerate(row):
            if ch in palette:
                img.putpixel((x, y), palette[ch])
    return img


SHARD = [
    "................",
    "................",
    ".........O......",
    "........OAO.....",
    ".......OAALO....",
    "......OALLLO....",
    ".....OALLLO.....",
    "....OALLLDO.....",
    "...OALLLDO......",
    "...OLLLDO.......",
    "....OLDO........",
    ".....OO.........",
    "................",
    "................",
    "................",
    "................",
]

ESSENCE = [
    "................",
    "................",
    "......OOOO......",
    ".....OLLLLO.....",
    "....OLAALLLO....",
    "...OLADLLDLLO...",
    "...OLLDLLDLLO...",
    "...OLLLLLLLLO...",
    "...OLLDDDDLLO...",
    "....OLLLLLLO....",
    ".....OLDDLO.....",
    "......OOOO......",
    "................",
    "................",
    "................",
    "................",
]

HEART = [
    "................",
    "................",
    "...OOO...OOO....",
    "..OLALO.OLLLO...",
    ".OLAALLOLLLLDO..",
    ".OLALLLLLLLLDO..",
    ".OLLLLLLLLLLDO..",
    ".OLLLLLLLLLDDO..",
    "..OLLLLLLLLDO...",
    "...OLLLLLLDO....",
    "....OLLLLDO.....",
    ".....OLLDO......",
    "......OLO.......",
    ".......O........",
    "................",
    "................",
]

INGOT = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "......OOOOOO....",
    ".....OAAALLDO...",
    "....OALLLLLDO...",
    "...OALLLLLDDO...",
    "...ODDDDDDDO....",
    "...OOOOOOOO.....",
    "................",
    "................",
    "................",
    "................",
    "................",
]


QUEST_BOOK = [
    "................",
    "................",
    "...OOOOOOOOOO...",
    "..OLLLLLLLLLLO..",
    "..OLLLLGGLLLLAO.",
    "..OLLLGLLGLLLAO.",
    "..OLLLGGGGLLLAO.",
    "..OLLLLGGLLLLAO.",
    "..OLLLLGGLLLLAO.",
    "..OLLLLLLLLLLAO.",
    "..ODLLLLLLLLLAO.",
    "..ODDLLLLLLLLAO.",
    "..OOOOOOOOOOOAO.",
    "...OAAAAAAAAAAO.",
    "....OOOOOOOOOO..",
    "................",
]


RING = [
    "................",
    "................",
    "......OOOO......",
    ".....OPAPPO.....",
    "......OPPO......",
    ".....OLLLLO.....",
    "....OLAOOLLO....",
    "...OLAO..OLDO...",
    "...OLO....ODO...",
    "...OLO....ODO...",
    "...OLD....ODO...",
    "....OLDOODDO....",
    ".....ODDDDO.....",
    "......OOOO......",
    "................",
    "................",
]

AMULET = [
    "................",
    "...O........O...",
    "...OL......LO...",
    "....OL....LO....",
    ".....OL..LO.....",
    "......OLLO......",
    "......OGGO......",
    ".....OGAPGO.....",
    "....OGAPPPGO....",
    "....OGPPPPGO....",
    "....OGPPPDGO....",
    ".....OGPDGO.....",
    "......OGGO......",
    ".......OO.......",
    "................",
    "................",
]

BELT = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "OOOOOOOOOOOOOOOO",
    "OLLLLLGGGGLLLLLO",
    "OAAAAAGPPGAAAAAO",
    "OLLLLLGPPGLLLLLO",
    "ODDDDDGGGGDDDDDO",
    "OOOOOOOOOOOOOOOO",
    "................",
    "................",
    "................",
    "................",
    "................",
]

TALISMAN = [
    "................",
    ".......OO.......",
    "......OGGO......",
    ".....OGPPGO.....",
    "....OGPAPPGO....",
    "...OGPAPPPPGO...",
    "..OGPPPPPPPPGO..",
    "..OGPPPPPPPDGO..",
    "...OGPPPPPDGO...",
    "....OGPPPDGO....",
    ".....OGPDGO.....",
    "......OGGO......",
    ".......OO.......",
    "................",
    "................",
    "................",
]


def gen_artifacts():
    i = "item/"
    out(i + "life_ring.png", item_from_art(RING, {"O": (70, 45, 10, 255), "L": (240, 200, 70, 255), "A": (255, 245, 180, 255),
                                                   "D": (170, 120, 30, 255), "P": (220, 30, 50, 255)}))
    out(i + "echo_ring.png", item_from_art(RING, {"O": (4, 22, 28, 255), "L": (30, 90, 100, 255), "A": (120, 200, 200, 255),
                                                   "D": (12, 50, 58, 255), "P": (60, 230, 220, 255)}))
    out(i + "vitality_amulet.png", item_from_art(AMULET, {"O": (50, 20, 20, 255), "L": (190, 190, 200, 255), "G": (240, 190, 60, 255),
                                                          "P": (235, 55, 85, 255), "A": (255, 200, 210, 255), "D": (150, 20, 40, 255)}))
    out(i + "void_belt.png", item_from_art(BELT, {"O": (40, 22, 12, 255), "L": (120, 70, 40, 255), "A": (160, 100, 60, 255),
                                                   "D": (80, 45, 25, 255), "G": (150, 92, 232, 255), "P": (90, 220, 240, 255)}))
    out(i + "dragon_talisman.png", item_from_art(TALISMAN, {"O": (40, 6, 10, 255), "G": (240, 190, 60, 255), "P": (200, 30, 40, 255),
                                                            "A": (255, 170, 120, 255), "D": (120, 14, 24, 255)}))
    out(i + "bandit_ring.png", item_from_art(RING, {'O': (40, 30, 20, 255), 'L': (150, 150, 160, 255), 'A': (220, 220, 230, 255), 'D': (90, 90, 100, 255), 'P': (40, 200, 90, 255)}))
    out(i + "piglin_amulet.png", item_from_art(AMULET, {'O': (50, 20, 10, 255), 'L': (240, 190, 60, 255), 'G': (255, 220, 90, 255), 'P': (220, 60, 30, 255), 'A': (255, 200, 140, 255), 'D': (150, 80, 20, 255)}))
    out(i + "ender_talisman.png", item_from_art(TALISMAN, {'O': (10, 6, 20, 255), 'G': (230, 230, 170, 255), 'P': (160, 60, 220, 255), 'A': (220, 180, 255, 255), 'D': (60, 20, 90, 255)}))
    out(i + "void_lord_ring.png", item_from_art(RING, {'O': (20, 8, 30, 255), 'L': (90, 50, 140, 255), 'A': (170, 130, 230, 255), 'D': (50, 25, 80, 255), 'P': (90, 220, 240, 255)}))
    out(i + "dragon_knight_belt.png", item_from_art(BELT, {'O': (30, 8, 8, 255), 'L': (120, 30, 30, 255), 'A': (180, 60, 50, 255), 'D': (70, 15, 15, 255), 'G': (240, 190, 60, 255), 'P': (255, 120, 40, 255)}))
    out(i + "sculk_amulet.png", item_from_art(AMULET, {'O': (4, 18, 24, 255), 'L': (20, 60, 70, 255), 'G': (40, 120, 130, 255), 'P': (60, 230, 220, 255), 'A': (170, 255, 250, 255), 'D': (10, 40, 48, 255)}))
    out(i + "tide_pendant.png", item_from_art(AMULET, {"O": (6, 30, 40, 255), "L": (60, 160, 170, 255), "G": (240, 230, 200, 255),
                                                     "D": (20, 80, 100, 255), "P": (60, 230, 210, 255), "A": (200, 255, 250, 255)}))
    out(i + "lighthouse_lens.png", item_from_art(TALISMAN, {"O": (20, 40, 60, 255), "L": (240, 220, 120, 255), "G": (255, 250, 200, 255), "P": (255, 250, 200, 255), "A": (255, 255, 255, 255), "D": (120, 110, 60, 255)}))
    out(i + "foreman_lamp.png", item_from_art(BELT, {"O": (40, 26, 14, 255), "L": (130, 90, 50, 255), "G": (255, 210, 90, 255), "P": (255, 210, 90, 255), "A": (255, 255, 150, 255), "D": (65, 45, 25, 255)}))
    out(i + "witch_ring.png", item_from_art(RING, {"O": (20, 30, 20, 255), "L": (90, 60, 120, 255), "G": (120, 230, 90, 255), "P": (120, 230, 90, 255), "A": (180, 255, 150, 255), "D": (45, 30, 60, 255)}))
    out(i + "monk_rosary.png", item_from_art(AMULET, {"O": (40, 30, 20, 255), "L": (150, 110, 70, 255), "G": (230, 200, 120, 255), "P": (230, 200, 120, 255), "A": (255, 255, 180, 255), "D": (75, 55, 35, 255)}))
    out(i + "captain_doubloon.png", item_from_art(TALISMAN, {"O": (60, 40, 10, 255), "L": (240, 190, 60, 255), "G": (255, 240, 160, 255), "P": (255, 240, 160, 255), "A": (255, 255, 220, 255), "D": (120, 95, 30, 255)}))
    out(i + "champion_laurel.png", item_from_art(AMULET, {"O": (30, 50, 20, 255), "L": (90, 160, 60, 255), "G": (240, 200, 80, 255), "P": (240, 200, 80, 255), "A": (255, 255, 140, 255), "D": (45, 80, 30, 255)}))
    out(i + "gravedigger_ring.png", item_from_art(RING, {"O": (20, 20, 24, 255), "L": (100, 110, 100, 255), "G": (140, 250, 230, 255), "P": (140, 250, 230, 255), "A": (200, 255, 255, 255), "D": (50, 55, 50, 255)}))
    out(i + "leviathan_crown.png", item_from_art(AMULET, {"O": (6, 30, 40, 255), "L": (40, 140, 150, 255), "G": (120, 255, 220, 255), "P": (120, 255, 220, 255), "A": (180, 255, 255, 255), "D": (20, 70, 75, 255)}))
    out(i + "frost_talisman.png", item_from_art(TALISMAN, {'O': (20, 40, 70, 255), 'G': (230, 245, 255, 255), 'P': (120, 200, 255, 255), 'A': (240, 250, 255, 255), 'D': (60, 120, 180, 255)}))


TRINKETS = [("power_gauntlet", "RING", (200, 60, 40)), ("swift_anklet", "BELT", (90, 200, 230)), ("climber_belt", "BELT", (140, 110, 70)),
            ("miner_claws", "RING", (150, 150, 160)), ("anchor_belt", "BELT", (70, 80, 100)), ("clover_scarf", "AMULET", (70, 200, 80)),
            ("pebble_charm", "TALISMAN", (170, 170, 160)), ("long_arm_ring", "RING", (220, 180, 90)), ("owl_monocle", "TALISMAN", (240, 220, 90)),
            ("diving_mask", "TALISMAN", (60, 150, 220)), ("fin_belt", "BELT", (40, 170, 190)), ("hero_badge", "AMULET", (60, 200, 120)),
            ("angler_charm", "TALISMAN", (90, 120, 200)), ("feather_charm", "TALISMAN", (240, 240, 250)), ("shadow_scarf", "AMULET", (60, 50, 80)),
            ("bone_bracelet", "RING", (230, 225, 200)), ("antidote_amulet", "AMULET", (150, 220, 90)), ("leech_ring", "RING", (170, 20, 40)),
            ("ember_gauntlet", "RING", (255, 120, 30)), ("thorn_amulet", "AMULET", (80, 130, 50)), ("spark_amulet", "AMULET", (250, 240, 110)),
            ("panic_locket", "AMULET", (240, 120, 160)), ("holy_cross", "AMULET", (250, 230, 140)), ("magma_skull", "TALISMAN", (120, 40, 30)),
            ("magnet_charm", "TALISMAN", (210, 40, 40)), ("endless_ration", "BELT", (190, 110, 70)), ("return_totem", "TALISMAN", (160, 90, 200))]


def gen_trinkets():
    """Baratijas: la forma del artefacto con una paleta sacada de un color."""
    shapes = {"RING": RING, "AMULET": AMULET, "BELT": BELT, "TALISMAN": TALISMAN}
    for name, shape, c in TRINKETS:
        mix = lambda f: tuple(max(0, min(255, int(v * f))) for v in c) + (255,)
        pal = {"O": mix(0.25), "L": mix(0.8), "A": mix(1.25), "D": mix(0.5), "G": (240, 200, 80, 255), "P": mix(1.1)}
        out("item/" + name + ".png", item_from_art(shapes[shape], pal))


GEM = [
    "................",
    "................",
    "................",
    ".....OOOOOO.....",
    "....OAALLLLO....",
    "...OALLLLLLDO...",
    "..OALLLLLLLLDO..",
    "..OLLLLLLLLLDO..",
    "...OLLLLLLLDO...",
    "....OLLLLLDO....",
    ".....OLLLDO.....",
    "......OLDO......",
    ".......OO.......",
    "................",
    "................",
    "................",
]

# Gemas de las menas (una por dimensión): paleta O borde, L cuerpo, A brillo, D sombra.
ORE_GEMS = {
    "umbrite": ({"O": (50, 10, 45, 255), "L": (220, 70, 200, 255), "A": (255, 190, 250, 255), "D": (130, 30, 120, 255)},
                (54, 42, 72), (36, 28, 50), 21),
    "draconite": ({"O": (60, 15, 5, 255), "L": (255, 120, 40, 255), "A": (255, 220, 150, 255), "D": (170, 60, 15, 255)},
                  (219, 222, 158), (196, 196, 136), 22),
    "resonite": ({"O": (5, 40, 25, 255), "L": (80, 230, 140, 255), "A": (200, 255, 220, 255), "D": (30, 130, 80, 255)},
                 (78, 78, 84), (58, 58, 64), 23),
}


def gen_ores():
    for name, (pal, base, speckle, seed) in ORE_GEMS.items():
        out(f"item/{name}.png", item_from_art(GEM, pal))


def gen_items():
    void = {"O": (34, 14, 60, 255), "L": (150, 92, 232, 255), "A": (225, 195, 255, 255),
            "D": (90, 50, 150, 255), "H": (70, 46, 92, 255), "G": (90, 220, 240, 255), "P": (60, 200, 230, 255)}
    wither = {"O": (12, 12, 14, 255), "L": (64, 64, 70, 255), "A": (190, 190, 205, 255),
              "D": (30, 30, 34, 255), "H": (40, 30, 30, 255), "G": (25, 25, 28, 255), "P": (120, 20, 20, 255)}
    i = "item/"
    out(i + "void_shard.png", item_from_art(SHARD, void))
    out(i + "wither_essence.png", item_from_art(ESSENCE, wither))
    dragon = {"O": (40, 6, 10, 255), "L": (200, 30, 40, 255), "A": (255, 170, 120, 255),
              "D": (120, 14, 24, 255), "H": (70, 40, 20, 255), "G": (240, 190, 60, 255), "P": (190, 90, 255, 255)}
    out(i + "dragon_heart.png", item_from_art(HEART, dragon))
    warden = {"O": (4, 22, 28, 255), "L": (16, 72, 80, 255), "A": (60, 230, 220, 255), "D": (8, 44, 52, 255),
              "H": (20, 30, 36, 255), "G": (40, 200, 190, 255), "P": (60, 230, 220, 255)}
    out(i + "warden_ingot.png", item_from_art(INGOT, warden))
    crystal = {"O": (60, 24, 90, 255), "L": (200, 140, 255, 255), "A": (255, 240, 255, 255), "D": (130, 70, 200, 255),
               "H": (90, 40, 140, 255), "G": (255, 210, 90, 255), "P": (255, 230, 140, 255)}
    out(i + "refining_crystal.png", item_from_art(SHARD, crystal))
    out(i + "guide_book.png", item_from_art(QUEST_BOOK, {"O": (12, 24, 44, 255), "L": (44, 96, 168, 255), "D": (28, 62, 120, 255),
                                                         "A": (240, 230, 200, 255), "G": (240, 190, 60, 255)}))
    out(i + "quest_book.png", item_from_art(QUEST_BOOK, {"O": (40, 20, 10, 255), "L": (150, 70, 30, 255), "D": (100, 45, 20, 255),
                                                         "A": (240, 230, 200, 255), "G": (240, 190, 60, 255)}))
    gen_artifacts()


# ------------------------------------------------------------------------------------------- cajas UV

def face_rects(u, v, w, h, d):
    """Rectángulos (x, y, ancho, alto) de las 6 caras de una caja con la distribución UV estándar de Minecraft."""
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def paint_box(img, u, v, w, h, d, fn):
    """Pinta las 6 caras de una caja con la distribución UV estándar de Minecraft.
    fn(face, x, y, fw, fh) -> color (o None para dejar transparente)."""
    faces = face_rects(u, v, w, h, d)
    W, H = img.size
    for face, (fx, fy, fw, fh) in faces.items():
        for y in range(fh):
            for x in range(fw):
                px, py = fx + x, fy + y
                if 0 <= px < W and 0 <= py < H:
                    c = fn(face, x, y, fw, fh)
                    if c is not None:
                        img.putpixel((px, py), c)


def surface(rng, base, amount=12, border=0.75):
    def fn(face, x, y, fw, fh):
        c = jitter(rng, base, amount)
        if face == "bottom":
            c = shade(c, 0.8)
        if x == 0 or y == 0 or x == fw - 1 or y == fh - 1:
            c = shade(c, border)
        return c
    return fn


def scales(rng, a, b, glow=None, glow_chance=0.0):
    def fn(face, x, y, fw, fh):
        c = a if (x + (y // 2) % 2) % 2 == 0 else b
        if glow and rng.random() < glow_chance:
            return glow
        c = jitter(rng, c, 8)
        if x == 0 or y == 0 or x == fw - 1 or y == fh - 1:
            c = shade(c, 0.8)
        return c
    return fn


# ---------------------------------------------------------------- acabado de los jefes (doble resolución)
FACE_LIGHT = {"top": 1.12, "bottom": 0.72, "front": 1.0, "back": 0.9, "left": 0.92, "right": 0.92}


def hue_shade(c, k):
    """Como shade, pero las sombras tiran a frío (azul) y las luces a cálido: da más vida que oscurecer sin más."""
    d = k - 1
    m = ((k * (1 + 0.3 * d), k * (1 + 0.05 * d), k * (1 - 0.35 * d)) if d < 0
         else (k * (1 + 0.15 * d), k * (1 + 0.05 * d), k * (1 - 0.25 * d)))
    return tuple(clamp(c[i] * m[i]) for i in range(3)) + (c[3],)


def _hash(x, y, seed):
    n = (x * 374761393 + y * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def _vnoise(x, y, seed):
    """Ruido de valor suave (0..1): manchas grandes que rompen el color plano."""
    xi, yi = math.floor(x), math.floor(y)
    fx, fy = x - xi, y - yi
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a, b = _hash(xi, yi, seed), _hash(xi + 1, yi, seed)
    c, e = _hash(xi, yi + 1, seed), _hash(xi + 1, yi + 1, seed)
    return (a + (b - a) * fx) * (1 - fy) + (c + (e - c) * fx) * fy


def _lum(c):
    return 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]


def _detail(kind, X, Y, i, j, S, seed, wide):
    """Detalle fino por material, en píxeles de la textura doble."""
    h = _hash(X, Y, seed)
    if kind == "metal":   # arañazos en diagonal y destellos
        return 1.25 if _hash(X - Y, (X + Y) // 6, seed) > 0.97 else (1.08 if h > 0.96 else 1.0)
    if kind == "fur":     # mechones verticales
        return 1 + 0.16 * (_hash(X, Y // 3, seed) - 0.5)
    if kind == "wood":    # veta a lo largo de la tabla
        return 0.9 + 0.2 * _hash(X // 7 if wide else X, Y if wide else Y // 7, seed)
    if kind == "canvas":  # hilos
        return 0.97 + 0.06 * _hash(X // 5, Y, seed)
    if kind == "cloth":   # trama
        return 1.04 if (X + Y) % 2 == 0 else 0.96
    if kind == "scales":  # cada escama redondeada: brillo arriba a la izquierda, sombra abajo a la derecha
        return 1.14 if i == 0 and j == 0 else 0.88 if i == S - 1 and j == S - 1 else 1.0
    if kind == "bone":    # poros
        return 0.8 if h > 0.95 else 1.0
    return (1.12 if h > 0.97 else 0.88 if h < 0.03 else 1.0) * (1 + 0.08 * (_hash(Y, X, seed + 3) - 0.5))   # grano y motas


def hd_finish(img, boxes, keep=(), seed=1, scale=2):
    """Acabado de jefe: la textura al doble de resolución (las UV del modelo se normalizan, así que el modelo no cambia)
    con luz por cara en tonos fríos/cálidos, manchas suaves, relieve entre colores distintos (juntas, escamas, pliegues),
    detalle por material y el brillo de lo que brilla derramado sobre sus vecinos.
    boxes: (u, v, w, h, d, kind); kind None = caja que no se toca. Los colores de keep (capa brillante) quedan exactos."""
    S = scale
    W, H = img.size
    big = img.resize((W * S, H * S), Image.NEAREST)
    src, dst = img.load(), big.load()
    keep = {c[:3] for c in keep}
    sides = ((0, -1), (-1, 0), (1, 0), (0, 1))
    for n, (u, v, w, h, d, kind) in enumerate(boxes):
        if kind is None:
            continue
        for face, (fx, fy, fw, fh) in face_rects(u, v, w, h, d).items():
            fs = seed * 131 + n * 17 + len(face)

            def at(x, y):
                inside = 0 <= x < fw and 0 <= y < fh and 0 <= fx + x < W and 0 <= fy + y < H
                return src[fx + x, fy + y] if inside else None
            for y in range(fh):
                for x in range(fw):
                    c = at(x, y)
                    if c is None or c[3] == 0 or c[:3] in keep:
                        continue
                    L = _lum(c)
                    near = [(dx, dy, at(x + dx, y + dy)) for dx, dy in sides]
                    for j in range(S):
                        for i in range(S):
                            X, Y = x * S + i, y * S + j
                            k = FACE_LIGHT[face]
                            if face not in ("top", "bottom"):
                                k *= 1.06 - 0.2 * Y / max(1, fh * S - 1)
                            k *= 1 + 0.2 * (_vnoise(X / 7.0, Y / 7.0, fs) - 0.5)
                            if face not in ("top", "bottom"):   # suciedad que se acumula abajo
                                k *= 1 - 0.5 * max(0.0, _vnoise(X / 5.0, Y / 5.0, fs + 7) - 0.5) * (0.3 + 0.7 * Y / max(1, fh * S - 1))
                            k *= _detail(kind, X, Y, i, j, S, fs, fw >= fh)
                            spill = None
                            for dx, dy, o in near:
                                if not ((dx == -1 and i == 0) or (dx == 1 and i == S - 1) or (dy == -1 and j == 0) or (dy == 1 and j == S - 1)):
                                    continue
                                if o is None:      # borde de la cara: canto iluminado arriba, sombra de contacto abajo
                                    if face == "top":
                                        k *= 1.12
                                    elif face == "bottom":
                                        k *= 0.9
                                    else:
                                        k *= 1.2 if dy == -1 else 0.72 if dy == 1 else 0.86
                                elif o[3] == 0:    # contorno de los huecos
                                    k *= 0.78
                                elif o[:3] in keep:
                                    spill = o
                                else:              # relieve: lo más claro sobresale (luz de arriba a la izquierda)
                                    diff = L - _lum(o)
                                    s = min(0.28, max(0.0, abs(diff) - 20) / 255 * 1.4)
                                    if dx == -1 or dy == -1:
                                        k *= 1 + s if diff > 0 else 1 - s
                                    else:
                                        k *= 1 - 0.8 * s if diff > 0 else 1 + 0.5 * s
                            col = hue_shade(c, k)
                            if spill:
                                col = tuple(clamp(col[t] * 0.65 + spill[t] * 0.35) for t in range(3)) + (c[3],)
                            dst[(fx + x) * S + i, (fy + y) * S + j] = col
    return big


def glow_layer(img, colors):
    """Copia solo los píxeles de los colores dados (capa emisiva para GlowFeature)."""
    glow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    keys = {c[:3] for c in colors}
    for y in range(img.size[1]):
        for x in range(img.size[0]):
            px = img.getpixel((x, y))
            if px[3] and px[:3] in keys:
                glow.putpixel((x, y), px)
    return glow


def plated(rng, base, tile_w, tile_h, seam=0.55, light=1.25, amount=6, vein=None, vein_chance=0.0, vein_seed=0.0):
    """Placas tipo ladrillo con bisel (borde superior claro, inferior oscuro); las juntas pueden brillar (vein)."""
    def fn(f, x, y, fw, fh):
        row = y // tile_h
        ox = (tile_w // 2) * (row % 2)
        lx, ly = (x + ox) % tile_w, y % tile_h
        if lx == 0 or ly == 0:
            if vein and (math.sin((x + ox) * 0.7 + row * 2.1 + vein_seed) + math.sin(y * 0.45 + vein_seed)) > 2 - vein_chance * 4:
                return vein
            return shade(jitter(rng, base, amount), seam)
        c = jitter(rng, base, amount)
        if ly == 1 or lx == 1:
            c = shade(c, light)
        elif ly == tile_h - 1 or lx == tile_w - 1:
            c = shade(c, 0.8)
        if f == "bottom":
            c = shade(c, 0.75)
        return c
    return fn


# ---------------------------------------------------------------- Dragón Abisal (modelo propio, 128x64)
# Cajas (u, v, w, h, d): deben coincidir con AbyssalDragonModel.java.
DRAGON_GLOW = [(255, 90, 230, 255), (150, 245, 255, 255)]


def gen_abyssal_dragon():
    rng = random.Random(900)
    img = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
    scale_a, scale_b = (30, 18, 58), (44, 26, 82)
    belly = (120, 96, 150)
    bone = (215, 200, 230)
    eye = DRAGON_GLOW[0]
    scaly = scales(rng, scale_a, scale_b)

    def body(f, x, y, fw, fh):
        if f == "bottom":
            return shade(jitter(rng, belly, 6), 0.85 if y % 3 == 0 else 1.0)   # vientre con placas
        if f == "top" and fw // 2 - 1 <= x <= fw // 2:
            return shade(jitter(rng, scale_b, 6), 1.5)                           # línea del lomo
        return scaly(f, x, y, fw, fh)

    def head(f, x, y, fw, fh):
        if f == "front" and y == 1 and x in (0, 1, fw - 2, fw - 1):
            return eye
        if f == "front" and y == 0:
            return shade(jitter(rng, scale_b, 5), 1.4)                          # ceja
        return scaly(f, x, y, fw, fh)

    def snout(f, x, y, fw, fh):
        if f == "front":
            if y == 0 and x in (1, 3):
                return (8, 2, 12, 255)                                           # orificios
            if y == fh - 1:
                return jitter(rng, bone, 6) if x % 2 == 0 else (60, 10, 40, 255)  # dientes
        return scaly(f, x, y, fw, fh)

    def jaw(f, x, y, fw, fh):
        if f == "front" and y == 0:
            return jitter(rng, bone, 6) if x % 2 == 1 else (60, 10, 40, 255)
        if f == "top":
            return (90, 20, 60, 255)                                             # boca
        return scaly(f, x, y, fw, fh)

    hornish = lambda f, x, y, fw, fh: jitter(rng, mix(bone, (120, 90, 170), y / max(fh, 1)), 6)
    clawed = lambda f, x, y, fw, fh: jitter(rng, bone, 6) if y == fh - 1 else scaly(f, x, y, fw, fh)

    def spade(f, x, y, fw, fh):
        if x in (0, fw - 1) or y == fh - 1:
            return DRAGON_GLOW[0]
        return jitter(rng, (90, 30, 120), 8)

    def wing_bone(f, x, y, fw, fh):
        return shade(jitter(rng, scale_b, 6), 1.3 if x % 5 == 0 else 1.0)

    def membrane(f, x, y, fw, fh):
        # x = 0 es la punta del ala; nervaduras cada 5 píxeles; borde de salida irregular.
        rib = (x % 5 == 2)
        if y == fh - 1 and not rib and x % 5 in (0, 4):
            return None
        if rib:
            return shade(jitter(rng, scale_b, 5), 1.2)
        c = mix((150, 40, 170), (40, 16, 70), x / fw * 0.8 + y / fh * 0.2)
        return jitter(rng, c, 6)

    boxes = [  # (u, v, w, h, d, painter)
        (0, 0, 10, 8, 16, body), (52, 0, 5, 5, 8, scaly), (78, 0, 7, 6, 7, head),
        (106, 0, 5, 3, 5, snout), (106, 8, 5, 2, 5, jaw), (52, 13, 1, 1, 6, hornish),
        (66, 13, 3, 7, 3, clawed), (0, 24, 6, 5, 10, body), (32, 24, 4, 4, 10, body),
        (60, 24, 2, 3, 10, body), (84, 24, 6, 1, 4, spade), (104, 24, 1, 2, 2, hornish),
        (0, 40, 16, 2, 2, wing_bone), (0, 44, 16, 0, 12, membrane),
        (56, 40, 14, 1, 1, wing_bone), (56, 44, 14, 0, 10, membrane),
    ]
    for u, v, w, h, d, painter in boxes:
        paint_box(img, u, v, w, h, d, painter)
    kinds = {membrane: "generic", wing_bone: "bone", hornish: "bone", clawed: "bone", spade: "bone"}
    img = hd_finish(img, [(u, v, w, h, d, kinds.get(p, "scales")) for u, v, w, h, d, p in boxes], DRAGON_GLOW, seed=900)
    out("entity/abyssal_dragon.png", img)
    out("entity/abyssal_dragon_glow.png", glow_layer(img, DRAGON_GLOW))


# ---------------------------------------------------------------- portales
DUST_ART = [
    "................", "................", "................", "................", "................", "................",
    "................", ".......OO.......", "......OLAO......", ".....OLLAAO.....", "....OLLLLAAO....", "...OLDLLLLLAO...",
    "..OLDDLLLLLLAO..", "..ODDDDDDDDDDO..", "...OOOOOOOOOO...", "................"]
CLUMP_ART = [
    "................", "................", "................", "......OOOO......", "....OOLLAAOO....", "...OLLLLLAAAO...",
    "..OLLDLLLLLAAO..", "..OLDDLLLLLLAO..", "..OLDDDLLLLLLO..", "..OLDDDDLLLLLO..", "...OLDDDDLLLO...", "....OODDDDOO....",
    "......OOOO......", "................", "................", "................"]
CHIP_ART = [
    "................", "...O..O..O..O...", "..OOOOOOOOOOOO..", ".OOGGGGGGGGGGOO.", "..OGLLLLLLLLGO..", ".OOGLAAAAAALGOO.",
    "..OGLAPPPPALGO..", ".OOGLAPPPPALGOO.", "..OGLAPPPPALGO..", ".OOGLAPPPPALGOO.", "..OGLAAAAAALGO..", ".OOGLLLLLLLLGOO.",
    "..OGGGGGGGGGGO..", "..OOOOOOOOOOOO..", "...O..O..O..O...", "................"]
METAL_COLORS = {"iron": ((216, 216, 214), (160, 160, 158)), "gold": ((252, 222, 90), (205, 150, 30)), "copper": ((226, 132, 92), (160, 82, 52))}
# máquina: color del panel frontal
def gen_dusk():
    """Bosque del Ocaso (marcadores): portal, arbustos de bayas, frasco de luciérnagas, pepita de cobre y cecina."""
    rng = random.Random(3120)
    nugget = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(5, 12):
        for x in range(4, 12):
            if math.hypot(x - 7.5, (y - 8) * 1.3) <= 4:
                nugget.putpixel((x, y), shade((215, 120, 75, 255), 1.2 - 0.08 * (y - 5)))
    out("item/copper_nugget.png", nugget)
    jerky = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            if abs((x - y)) <= 3 and 2 <= x <= 13:
                jerky.putpixel((x, y), jitter(rng, (120, 50, 35, 255) if abs(x - y) < 3 else (80, 30, 20, 255), 12))
    out("item/jerky.png", jerky)
    gen_dusk_bosses()


def gen_dusk_bosses():
    """Altares, trofeos y objetos de jefe del Bosque del Ocaso (marcadores)."""
    rgba = lambda c: tuple(c) + (255,)
    out("item/naga_scale.png", item_from_art(SHARD, {"O": (20, 50, 25, 255), "L": (60, 140, 70, 255), "A": (150, 220, 130, 255), "D": (35, 90, 45, 255)}))
    out("item/labyrinth_key.png", item_from_art(KEY_ART, {"O": rgba((30, 40, 30)), "L": rgba((110, 130, 100)), "A": rgba((200, 220, 170)), "D": rgba((70, 90, 60))}))
    out("item/death_tome.png", item_from_art(BOOK_ART, {"O": (20, 10, 10, 255), "L": (90, 20, 30, 255), "A": (60, 12, 20, 255), "G": (200, 190, 170, 255),
                                                        "P": (30, 30, 30, 255), "D": (40, 8, 12, 255), "W": (230, 220, 200, 255)}))
    out("item/dusk_crown_ring.png", item_from_art(RING, {"O": (30, 14, 40, 255), "L": (200, 160, 60, 255), "A": (255, 230, 140, 255),
                                                          "D": (120, 90, 30, 255), "P": (250, 160, 90, 255)}))


def gen_seasons_home():
    """Calendario: hoja con cabecera roja, anillas y una casilla de cada estación."""
    img = Image.new("RGBA", (16, 16))
    for y in range(2, 15):
        for x in range(2, 14):
            c = (70, 60, 50) if x in (2, 13) or y in (2, 14) else (196, 52, 44) if y < 6 else (240, 234, 214)
            if y == 5 and 2 < x < 13: c = (150, 34, 30)
            img.putpixel((x, y), c + (255,))
    for x in (5, 10):
        for y in (1, 2, 3): img.putpixel((x, y), (190, 190, 200, 255) if y < 3 else (90, 90, 100, 255))
    for (x0, y0), c in zip(((4, 7), (8, 7), (4, 11), (8, 11)), ((110, 200, 80), (240, 200, 70), (214, 120, 40), (120, 180, 230))):
        for x in range(4):
            for y in range(3 if y0 == 7 else 2): img.putpixel((x0 + x, y0 + y), (c if x < 3 else shade(c + (255,), 0.75)[:3]) + (255,))
    out("item/calendar.png", img)


def gen_drawers():
    """Cajones (marcadores): madera con marco, frentes por niveles, controlador, mejoras y llaves."""
    rgba = lambda c: tuple(c) + (255,)
    rng = random.Random(3300)
    wood, dark = (150, 110, 65), (90, 62, 34)

    colors = {"capacity_1": (200, 200, 205), "capacity_2": (240, 200, 60), "capacity_3": (80, 220, 210), "void": (40, 20, 60),
              "magnet": (220, 60, 60), "hopper": (90, 90, 96), "fill": (90, 220, 90)}
    for key, c in colors.items():
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y in range(3, 13):
            for x in range(2, 14):
                edge = x in (2, 13) or y in (3, 12)
                img.putpixel((x, y), rgba(dark) if edge else rgba(wood))
        for y in range(5, 11):
            for x in range(5, 11):
                img.putpixel((x, y), shade(rgba(c), 1.15 if (x + y) % 2 else 0.9))
        out(f"item/{key}_upgrade.png", img)
    for name, c in (("drawer_key", (220, 170, 60)), ("quantify_key", (90, 160, 230)), ("personal_key", (210, 80, 160))):
        out(f"item/{name}.png", item_from_art(KEY_ART, {"O": rgba(shade(rgba(c), 0.35)[:3]), "L": rgba(c),
                                                      "A": rgba(shade(rgba(c), 1.3)[:3]), "D": rgba(shade(rgba(c), 0.7)[:3])}))


def gen_processing():
    rgba = lambda c: tuple(c) + (255,)
    for metal, (light, dark) in METAL_COLORS.items():
        pal = {"O": rgba(shade(rgba(dark), 0.55)[:3]), "L": rgba(light), "A": rgba(shade(rgba(light), 1.15)[:3]), "D": rgba(dark)}
        out(f"item/{metal}_dust.png", item_from_art(DUST_ART, pal))
        dirty = {k: rgba(mix(v, (90, 70, 50, 255), 0.45)[:3]) for k, v in pal.items()}
        out(f"item/dirty_{metal}_dust.png", item_from_art(DUST_ART, dirty))
        out(f"item/{metal}_clump.png", item_from_art(CLUMP_ART, pal))
        out(f"item/{metal}_shard.png", item_from_art(SHARD, pal))
    out("item/oxygen_capsule.png", item_from_art(FLASK, {"C": (150, 150, 160, 255), "G": (210, 230, 240, 255), **{k: v for k, v in zip("OLAD", [(40, 60, 80, 255), (120, 200, 255, 255), (220, 245, 255, 255), (70, 140, 210, 255)])}}))
    out("item/acid_vial.png", item_from_art(FLASK, {"C": (150, 150, 160, 255), "G": (210, 230, 240, 255), **{k: v for k, v in zip("OLAD", [(40, 70, 30, 255), (170, 240, 70, 255), (230, 255, 190, 255), (110, 180, 40, 255)])}}))
    out("item/speed_upgrade.png", item_from_art(CHIP_ART, {"O": (40, 40, 44, 255), "G": (60, 140, 60, 255), "L": (90, 200, 90, 255),
                                                           "A": (240, 200, 60, 255), "P": (255, 70, 60, 255)}))


FLASK = [
    "................",
    "......OOOO......",
    "......OCCO......",
    ".......OO.......",
    "......OGGO......",
    ".....OGGGGO.....",
    "....OGGLLGGO....",
    "...OGLLLLLLGO...",
    "...OLLALLLLLO...",
    "...OLAALLLLDO...",
    "...OLLLLLLLDO...",
    "...OLLLLLLDDO...",
    "....OLLLLDDO....",
    ".....OOOOOO.....",
    "................",
    "................",
]

BACKPACK = [
    "................",
    "......OOOO......",
    ".....O....O.....",
    "....OOOOOOOO....",
    "...OLLLLLLLLO...",
    "...OLAAAAAALO...",
    "...OLLLLLLLLO...",
    "...OLLLGGLLLO...",
    "...ODDDGGDDDO...",
    "...OLLLLLLLLO...",
    "...OLPPPPPPLO...",
    "...OLPLLLLPLO...",
    "...OLPPPPPPLO...",
    "...ODLLLLLLDO...",
    "....OOOOOOOO....",
    "................",
]

REMOTE = [
    "................",
    "........O.......",
    ".......OAO......",
    "........O.......",
    ".....OOOOOO.....",
    "....OLLLLLLO....",
    "....OLGGGGLO....",
    "....OLGPPGLO....",
    "....OLGGGGLO....",
    "....OLLLLLLO....",
    "....OLADALLO....",
    "....OLLLLLLO....",
    "....OLDADLLO....",
    "....OLLLLLLO....",
    ".....OOOOOO.....",
    "................",
]


def gen_utilities():
    i = "item/"
    out(i + "experience_flask.png", item_from_art(FLASK, {"O": (30, 50, 30, 255), "C": (140, 90, 50, 255), "G": (200, 230, 220, 255),
                                                          "L": (120, 230, 60, 255), "A": (230, 255, 160, 255), "D": (60, 150, 30, 255)}))
    out(i + "backpack.png", item_from_art(BACKPACK, {"O": (50, 28, 14, 255), "L": (140, 86, 46, 255), "A": (175, 115, 70, 255),
                                                     "D": (100, 58, 30, 255), "G": (200, 200, 205, 255), "P": (115, 70, 36, 255)}))
    out(i + "excellent_backpack.png", item_from_art(BACKPACK, {"O": (30, 12, 40, 255), "L": (110, 60, 170, 255), "A": (190, 150, 255, 255),
                                                               "D": (70, 35, 110, 255), "G": (240, 190, 60, 255), "P": (90, 220, 240, 255)}))
    ore_bag = [
        "................",
        "......OOOO......",
        ".....OGGGGO.....",
        "......OLLO......",
        "....OOLLLLOO....",
        "...OLLLLLLLLO...",
        "..OLLAALLLLLLO..",
        "..OLARLLLLBLLO..",
        "..OLLLLLLLLLLO..",
        "..OLLLLEELLLLO..",
        "..OLLDLLLLLLLO..",
        "..ODLLLLLLLLDO..",
        "...ODDLLLLDDO...",
        "....OOOOOOOO....",
        "................",
        "................",
    ]
    journal = [
        "................",
        "..OOOOOOOOOOO...",
        "..OLLLLLLLLLLO..",
        "..OLAAAAAAAALO..",
        "..OLLLLLLLLLLO..",
        "..OLLLGGGGLLLO..",
        "..OLLGRRBBGLLO..",
        "..OLLGRRBBGLLO..",
        "..OLLLGGGGLLLO..",
        "..OLLLLLLLLLLO..",
        "..OLLLLLLLLLLO..",
        "..OPPPPPPPPPPO..",
        "..OWWWWWWWWWWO..",
        "...OOOOOOOOOOO..",
        "................",
        "................",
    ]
    out(i + "explorer_journal.png", item_from_art(journal, {"O": (40, 24, 12, 255), "L": (110, 62, 30, 255), "A": (200, 160, 60, 255),
                                                            "G": (220, 190, 80, 255), "R": (220, 40, 40, 255), "B": (230, 230, 230, 255),
                                                            "P": (80, 44, 20, 255), "W": (235, 225, 200, 255)}))
    out(i + "ore_bag.png", item_from_art(ore_bag, {"O": (40, 26, 14, 255), "L": (120, 82, 46, 255), "A": (160, 112, 66, 255),
                                                    "D": (88, 58, 30, 255), "G": (230, 190, 60, 255), "R": (230, 40, 30, 255),
                                                    "B": (80, 230, 220, 255), "E": (60, 220, 90, 255)}))
    # Niveles de la bolsa: el cuero se tiñe del material (O borde, D sombra, L cuerpo, A brillo).
    for tier, (o, d, l, a) in {"iron": ((50, 50, 56), (120, 120, 128), (180, 180, 188), (230, 230, 236)),
                               "golden": ((70, 46, 6), (180, 130, 20), (230, 190, 50), (255, 236, 120)),
                               "diamond": ((10, 60, 66), (40, 160, 170), (90, 220, 220), (190, 255, 250)),
                               "netherite": ((20, 16, 18), (50, 42, 46), (76, 66, 70), (110, 100, 104)),
                               "resonite": ((8, 40, 46), (20, 110, 110), (48, 200, 190), (150, 255, 240))}.items():
        out(i + tier + "_ore_bag.png", item_from_art(ore_bag, {"O": o + (255,), "L": l + (255,), "A": a + (255,), "D": d + (255,),
                                                               "G": (230, 190, 60, 255), "R": (230, 40, 30, 255),
                                                               "B": (80, 230, 220, 255), "E": (60, 220, 90, 255)}))
    out(i + "wireless_terminal.png", item_from_art(REMOTE, {"O": (20, 20, 26, 255), "L": (90, 90, 100, 255), "G": (20, 60, 46, 255),
                                                            "P": (40, 230, 160, 255), "A": (150, 92, 232, 255), "D": (60, 60, 68, 255)}))



TOTEM = [
    "................",
    ".....OOOOOO.....",
    "....OLLLLLLO....",
    "....OLEALEAO....",
    "....OLLLLLLO....",
    "..OOOLDDDDLOOO..",
    ".OAAOLLLLLLOAAO.",
    ".OLLLOLAALOLLLO.",
    "..OOOLLLLLLOOO..",
    ".....OLDDLO.....",
    ".....OLAALO.....",
    ".....OLLLLO.....",
    "....OLLDDLLO....",
    "....OOOOOOOO....",
    "................",
    "................",
]

CYCLOPS_EYE = [
    "................",
    "................",
    ".....OOOOOO.....",
    "...OOWWWWWWOO...",
    "..OWWWWIIWWWWO..",
    ".OWWWWIIIIWWWWO.",
    ".OWWWIIPPIIWWWO.",
    ".OWWWIIPPIIWWWO.",
    ".OWWWWIIIIWWWWO.",
    "..OWWWWIIWWWWO..",
    "...OOWWWWWWOO...",
    ".....ORRRRO.....",
    "......ORRO......",
    ".......OO.......",
    "................",
    "................",
]

TOTEM_CORE = [
    "................",
    "................",
    "......OOOO......",
    "....OOGGGGOO....",
    "...OGGYYYYGGO...",
    "...OGYGEEGYGO...",
    "..OGYGEAAEGYGO..",
    "..OGYEAAAAEYGO..",
    "..OGYEAAAAEYGO..",
    "..OGYGEAAEGYGO..",
    "...OGYGEEGYGO...",
    "...OGGYYYYGGO...",
    "....OOGGGGOO....",
    "......OOOO......",
    "................",
    "................",
]

TOTEM_COLORS = {  # principal, oscuro, acento, ojos
    "flame_totem": ((230, 120, 40), (160, 60, 20), (255, 220, 80), (255, 250, 200)),
    "void_totem": ((100, 60, 150), (50, 25, 80), (110, 235, 250), (200, 160, 255)),
    "storm_totem": ((150, 170, 190), (80, 95, 120), (255, 240, 90), (200, 240, 255)),
    "life_totem": ((230, 190, 60), (170, 120, 30), (230, 60, 80), (120, 230, 120)),
    "echo_totem": ((30, 80, 90), (10, 40, 48), (40, 230, 215), (180, 255, 250)),
    "haste_totem": ((200, 150, 60), (130, 90, 30), (255, 220, 120), (90, 50, 20)),
    "wind_totem": ((210, 230, 235), (150, 170, 180), (120, 200, 255), (60, 90, 120)),
    "sea_totem": ((60, 160, 170), (30, 100, 110), (170, 240, 220), (20, 50, 80)),
    "night_totem": ((40, 40, 80), (20, 20, 45), (230, 230, 140), (250, 250, 200)),
}


def gen_totems():
    rgba = lambda c: tuple(c) + (255,)
    for name, (main, dark, accent, eyes) in TOTEM_COLORS.items():
        out(f"item/{name}.png", item_from_art(TOTEM, {"O": (25, 15, 10, 255), "L": rgba(main), "D": rgba(dark),
                                                      "A": rgba(accent), "E": rgba(eyes)}))
    out("item/cyclops_eye.png", item_from_art(CYCLOPS_EYE, {"O": (50, 20, 16, 255), "W": (238, 234, 220, 255), "I": (70, 140, 60, 255),
                                                            "P": (10, 10, 10, 255), "R": (170, 50, 45, 255)}))
    out("item/totem_core.png", item_from_art(TOTEM_CORE, {"O": (70, 45, 10, 255), "G": (200, 150, 40, 255), "Y": (250, 215, 90, 255),
                                                          "E": (30, 150, 70, 255), "A": (90, 230, 130, 255)}))


SOCKET_GEM = [
    "................",
    "................",
    "................",
    "................",
    "......OOOO......",
    ".....OAALLO.....",
    "....OALLLLDO....",
    "....OLLLLLDO....",
    "....OLLLLLDO....",
    "....OLLLLDDO....",
    ".....OLDDDO.....",
    "......OOOO......",
    "................",
    "................",
    "................",
    "................",
]

# Gemas encajables: paleta O borde, L cuerpo, A brillo, D sombra.
SOCKET_GEMS = {
    "ruby": ((70, 5, 15), (220, 30, 50), (255, 170, 180), (140, 10, 30)),
    "sapphire": ((5, 15, 70), (40, 90, 230), (170, 200, 255), (20, 45, 150)),
    "topaz": ((70, 50, 5), (240, 190, 40), (255, 240, 170), (170, 120, 10)),
    "bloodstone": ((25, 20, 15), (60, 90, 55), (200, 40, 40), (35, 55, 30)),
    "ember_gem": ((60, 15, 0), (255, 110, 20), (255, 230, 120), (190, 50, 0)),
}


def gen_gems_enchanter():
    rgba = lambda c: tuple(c) + (255,)
    for name, (o, l, a, d) in SOCKET_GEMS.items():
        out(f"item/{name}.png", item_from_art(SOCKET_GEM, {"O": rgba(o), "L": rgba(l), "A": rgba(a), "D": rgba(d)}))
    gold = {"O": (70, 45, 10, 255), "G": (210, 160, 40, 255), "Y": (255, 225, 100, 255), "E": (110, 30, 140, 255), "A": (200, 120, 240, 255)}
    out("item/cyclops_crown.png", item_from_art(TOTEM_CORE, gold))
    out("item/sculk_heart.png", item_from_art(SOCKET_GEM, {"O": rgba((2, 20, 26)), "L": rgba((20, 90, 100)), "A": rgba((60, 240, 225)), "D": rgba((8, 45, 55))}))
    out("item/void_sigil.png", item_from_art(GEM, {"O": rgba((20, 6, 34)), "L": rgba((90, 40, 150)), "A": rgba((110, 235, 250)), "D": rgba((50, 20, 90))}))
    out("item/abyssal_egg.png", item_from_art(SOCKET_GEM, {"O": rgba((14, 6, 22)), "L": rgba((60, 30, 90)), "A": rgba((210, 60, 255)), "D": rgba((30, 14, 46))}))
    # Ropa de los aldeanos nuevos (capa sobre el aldeano: túnica con ribete).
    for prof, robe, trim in (("jeweler", (110, 40, 150), (240, 200, 70)), ("totem_carver", (40, 110, 60), (230, 170, 60)),
                             ("shopkeeper", (40, 80, 140), (240, 230, 200)), ("cobbler", (100, 64, 36), (60, 36, 20)),
                             ("tailor", (150, 40, 90), (240, 220, 120)), ("tavern_keeper", (220, 210, 190), (120, 80, 40))):
        cloth = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        for x in range(28):
            for y in range(38, 64):
                if y < 44 and not 6 <= x < 22:
                    continue
                c = trim if y in (44, 45, 62, 63) or x in (6, 13, 20, 27) else robe
                cloth.putpixel((x, y), rgba(c))
        for x in range(16, 44):            # cuerpo: misma túnica bajo la capa
            for y in range(20, 38):
                cloth.putpixel((x, y), rgba(trim if y in (26, 27) else robe))
        for d in ("villager", "zombie_villager"):
            out(f"entity/{d}/profession/{prof}.png", cloth)



APPLE = [
    "................",
    ".......S........",
    "........SGG.....",
    "....OOO.SOGG....",
    "...OLLLOOLLO....",
    "..OLAALLLLLLO...",
    "..OLALLLLLLLO...",
    ".OLALLLLLLLLLO..",
    ".OLLLLLLLLLLDO..",
    ".OLLLLLLLLLLDO..",
    ".OLLLLLLLLLDDO..",
    "..OLLLLLLLLDO...",
    "..OLLLLLLLDDO...",
    "...OLLLOLLDO....",
    "....OOO.OOO.....",
    "................",
]

# Menas con manzana (el oro ya es vanilla): (id, color, brillo).
ORE_COLORS = [("coal", (60, 60, 64), (120, 120, 126)), ("copper", (192, 106, 71), (95, 184, 154)), ("iron", (200, 200, 200), (255, 255, 255)),
              ("redstone", (176, 26, 14), (255, 90, 70)), ("lapis", (35, 80, 168), (127, 166, 240)), ("quartz", (226, 218, 206), (255, 255, 250)),
              ("emerald", (44, 196, 90), (160, 255, 180)), ("diamond", (92, 228, 218), (220, 255, 252)), ("netherite", (74, 63, 66), (150, 130, 130)),
              ("umbrite", (110, 50, 160), (200, 140, 255)), ("draconite", (170, 40, 28), (255, 200, 70)), ("resonite", (20, 90, 100), (60, 240, 225))]


def gen_ore_apples():
    """Manzanas de mena: la normal con el color de la mena y la encantada más brillante (con borde dorado)."""
    rgba = lambda c: tuple(c) + (255,)
    for ore, color, shine in ORE_COLORS:
        dark = tuple(int(c * 0.6) for c in color)
        for prefix, outline in (("", tuple(int(c * 0.35) for c in color)), ("enchanted_", (230, 180, 40))):
            palette = {"O": rgba(outline), "L": rgba(color), "A": rgba(shine), "D": rgba(dark), "S": rgba((90, 60, 30)), "G": rgba((60, 160, 60))}
            out(f"item/{prefix}{ore}_apple.png", item_from_art(APPLE, palette))



def gen_boss_fragments():
    """Fragmentos de los 24 jefes (un color por jefe) y la armadura definitiva (item/BossFragments)."""
    import colorsys, re
    src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/java/com/mimod/item/BossFragments.java")).read()
    bosses = re.findall(r'"([a-z_]+)"', src[src.index("BOSSES = List.of("):src.index("public static final Map")])
    for i, boss in enumerate(bosses):
        r, g, b = (int(c * 255) for c in colorsys.hsv_to_rgb(i / len(bosses), 0.75, 0.95))
        pal = {"O": (r // 5, g // 5, b // 5, 255), "L": (r, g, b, 255), "A": (min(255, r + 90), min(255, g + 90), min(255, b + 90), 255),
               "D": (r // 2, g // 2, b // 2, 255)}
        out(f"item/{boss}_fragment.png", item_from_art(SHARD, dict(pal, G=pal["A"], P=pal["A"], H=pal["D"])))
    pal = {"O": (30, 10, 40, 255), "L": (120, 40, 160, 255), "A": (255, 210, 90, 255), "D": (70, 20, 90, 255)}
    out("item/realm_sigil.png", item_from_art(SOCKET_GEM, {"O": (20, 6, 28, 255), "L": (110, 30, 150, 255), "A": (255, 210, 90, 255),
                                                          "D": (60, 14, 80, 255)}))


def gen_leviathan_gear():
    """Escama de leviatán y el huevo de la cría."""
    rgba = lambda c: tuple(c) + (255,)
    pal = {"O": (6, 34, 44, 255), "L": (40, 150, 165, 255), "A": (160, 245, 230, 255), "D": (18, 80, 100, 255)}
    out("item/leviathan_scale.png", item_from_art(SHARD, dict(pal, G=pal["A"], P=pal["A"], H=pal["D"])))
    out("item/leviathan_egg.png", item_from_art(SOCKET_GEM, {"O": rgba((6, 30, 40)), "L": rgba((30, 120, 140)), "A": rgba((140, 250, 230)),
                                                             "D": rgba((14, 60, 76))}))


ELEMENTAL_DRAGON_GEAR = {
    # escama (borde, cuerpo, brillo, sombra), huevo (base, motas)
    "fire": (((60, 10, 6), (170, 40, 24), (250, 170, 70), (110, 22, 12)), ((120, 28, 18), (240, 150, 50))),
    "ice": (((70, 110, 150), (190, 225, 245), (250, 255, 255), (120, 170, 210)), ((176, 214, 238), (250, 255, 255))),
    "lightning": (((16, 12, 40), (70, 56, 130), (190, 160, 255), (40, 30, 90)), ((48, 40, 96), (170, 130, 255))),
}


FISH_ART = [
    "................",
    "................",
    "................",
    "................",
    "......OOOO......",
    "....OOLLLLOO...O",
    "...OLLLLLLLLO.OO",
    "..OLELLLAAALLOLO",
    "..OLLLLAAAALLLLO",
    "..OPLLLLDDDLLOLO",
    "...OPPDDDDDDO.OO",
    "....OODDDDOO...O",
    "......OOOO......",
    "................",
    "................",
    "................",
]
# pez: (contorno, cuerpo, aleta/vientre, brillo)  — de Fishing.java
FISHES = {
    "trout": ((40, 50, 40), (110, 140, 90), (220, 150, 140), (230, 220, 200)),
    "catfish": ((30, 26, 20), (90, 80, 60), (150, 140, 110), (200, 190, 160)),
    "piranha": ((40, 30, 30), (110, 120, 120), (220, 60, 40), (250, 200, 190)),
    "tuna": ((20, 30, 50), (50, 80, 130), (200, 210, 220), (240, 240, 250)),
    "ice_fish": ((60, 90, 120), (170, 220, 250), (230, 245, 255), (255, 255, 255)),
    "sunfish": ((70, 50, 20), (230, 170, 60), (250, 220, 120), (255, 250, 200)),
    "carp": ((60, 40, 20), (170, 120, 60), (220, 180, 110), (250, 230, 180)),
    "cave_fish": ((80, 70, 80), (230, 210, 220), (250, 230, 240), (255, 255, 255)),
    "abyss_eel": ((6, 20, 26), (20, 60, 70), (60, 230, 200), (150, 255, 230)),
    "lantern_fish": ((10, 14, 30), (30, 40, 80), (250, 230, 120), (255, 250, 200)),
    "cloud_koi": ((150, 160, 190), (250, 250, 255), (240, 160, 120), (255, 255, 255)),
    "ember_carp": ((60, 14, 6), (200, 60, 20), (255, 170, 40), (255, 230, 140)),
    "void_fish": ((20, 6, 34), (70, 30, 110), (190, 110, 255), (230, 200, 255)),
    "echo_fish": ((4, 20, 26), (14, 50, 60), (40, 210, 220), (170, 255, 250)),
    "ender_fish": ((10, 6, 20), (40, 20, 60), (200, 120, 240), (240, 220, 255)),
    "golden_koi": ((110, 70, 10), (250, 190, 40), (255, 240, 150), (255, 255, 230)),
    "abyss_king_eel": ((2, 30, 40), (10, 110, 120), (120, 255, 220), (230, 255, 250)),
    "star_fish": ((40, 30, 80), (110, 90, 220), (255, 240, 150), (255, 255, 255)),
    "flame_salmon": ((80, 10, 4), (240, 80, 20), (255, 200, 60), (255, 250, 200)),
}


def gen_fishing():
    """Peces nuevos (farm/Fishing) y cañas mejoradas (normal y lanzada) para el modelo vanilla de la caña."""
    rgba = lambda c: tuple(c) + (255,)
    for name, (o, l, a, d) in FISHES.items():
        out(f"item/{name}.png", item_from_art(FISH_ART, {"O": rgba(o), "L": rgba(l), "A": rgba(a), "D": rgba(shade(rgba(l), 0.75)[:3]),
                                                         "P": rgba(a), "E": (10, 10, 10, 255)}))


def gen_lich_gear():
    """Hueso del rey liche."""
    rgba = lambda c: tuple(c) + (255,)
    pal = {"O": rgba((60, 56, 48)), "L": rgba((214, 208, 186)), "A": rgba((245, 240, 225)), "D": rgba((150, 144, 126))}
    out("item/lich_bone.png", item_from_art(SHARD, dict(pal, G=rgba((120, 240, 255)), P=rgba((120, 240, 255)), H=pal["D"])))


BOOK_ART = [
    "................",
    "...OOOOOOOOOO...",
    "..OLLLLLLLLLLO..",
    "..OLAAAAAAAALO..",
    "..OLAGGGGGGALO..",
    "..OLAGPPPPGALO..",
    "..OLAGPPPPGALO..",
    "..OLAGPPPPGALO..",
    "..OLAGGGGGGALO..",
    "..OLAAAAAAAALO..",
    "..OLLLLLLLLLLO..",
    "..ODDDDDDDDDDO..",
    "..OWWWWWWWWWWO..",
    "...OOOOOOOOOO...",
    "................",
    "................",
]
# escuela: (tapa, símbolo)
SCHOOLS = {"fire": ((150, 40, 20), (255, 170, 40)), "ice": ((50, 90, 150), (200, 240, 255)), "lightning": ((90, 80, 30), (255, 240, 90)),
           "life": ((40, 120, 50), (240, 110, 130)), "shadow": ((40, 20, 60), (170, 80, 220)), "earth": ((90, 70, 40), (150, 200, 90))}
# borde del lomo por rango: bajo, medio, alto, rey, divino
TIER_COLORS = [(120, 100, 70), (190, 190, 200), (240, 200, 60), (170, 80, 230), (120, 250, 255)]


def gen_magic():
    """Báculos y libros de hechizo (magic/Magic)."""
    rgba = lambda c: tuple(c) + (255,)
    for school, (cover, symbol) in SCHOOLS.items():         # una tapa por escuela y rango (Magic.Spell.look)
        for tier in range(5):
            out(f"item/spell_book/{school}_{tier}.png", item_from_art(BOOK_ART, {"O": (24, 16, 12, 255), "L": rgba(cover), "A": rgba(shade(rgba(cover), 0.7)[:3]),
                                                                         "G": rgba(shade(rgba(symbol), 0.7)[:3]), "P": rgba(symbol),
                                                                         "D": rgba(TIER_COLORS[tier]), "W": (235, 225, 200, 255),
                                                                         "O": rgba(shade(rgba(TIER_COLORS[tier]), 0.35)[:3]) if tier >= 3 else (24, 16, 12, 255)}))


KEY_ART = [
    "................",
    "................",
    "...OOOO.........",
    "..OLLLLO........",
    ".OLA..LDO.......",
    ".OL....LO.......",
    ".OL....LO.......",
    ".OLD..DLOOOOOOO.",
    "..OLLLLLLLLLLLLO",
    "...OOOODDDODODO.",
    "........OO.O.O..",
    "................",
    "................",
    "................",
    "................",
    "................",
]


def gen_dungeon_gear():
    """Llave de mazmorra, llave del jefe, reja cerrada y salida (world/RandomDungeons)."""
    rgba = lambda c: tuple(c) + (255,)
    out("item/dungeon_key.png", item_from_art(KEY_ART, {"O": rgba((70, 50, 10)), "L": rgba((220, 170, 60)), "A": rgba((255, 240, 160)), "D": rgba((150, 110, 30))}))
    out("item/boss_key.png", item_from_art(KEY_ART, {"O": rgba((40, 10, 10)), "L": rgba((200, 40, 40)), "A": rgba((255, 160, 140)), "D": rgba((120, 20, 20))}))


def gen_elemental_dragon_gear():
    """Escamas de dragón de fuego, hielo y rayo y los huevos (bloque)."""
    rgba = lambda c: tuple(c) + (255,)
    for i, (element, ((o, l, a, d), (egg, spots))) in enumerate(ELEMENTAL_DRAGON_GEAR.items()):
        name = f"{element}_dragon_scale"
        pal = {"O": rgba(o), "L": rgba(l), "A": rgba(a), "D": rgba(d)}
        out(f"item/{name}.png", item_from_art(SHARD, dict(pal, G=pal["A"], P=pal["A"], H=pal["D"])))



# Menas del mundo normal: (paleta de la gema, metal, brillo, semilla).
OVERWORLD_GEMS = {
    "jade": ({"O": (10, 50, 30, 255), "L": (60, 180, 110, 255), "A": (190, 250, 210, 255), "D": (25, 110, 65, 255)}, (40, 120, 70), (170, 240, 200), 31),
    "opal": ({"O": (60, 70, 90, 255), "L": (210, 225, 240, 255), "A": (255, 200, 240, 255), "D": (120, 170, 210, 255)}, (150, 170, 195), (255, 220, 250), 32),
    "garnet": ({"O": (50, 8, 10, 255), "L": (150, 25, 30, 255), "A": (240, 110, 80, 255), "D": (90, 12, 18, 255)}, (110, 20, 25), (240, 120, 90), 33),
}


def gen_overworld_gems():
    """Jade, ópalo y granate: mena (piedra y pizarra), bloque y gema."""
    rgba = lambda c: tuple(c) + (255,)
    for name, (pal, metal, shine, seed) in OVERWORLD_GEMS.items():
        out(f"item/{name}.png", item_from_art(GEM, pal))


def gen_adventures():
    feather = [
        "................",
        "............OO..",
        "...........OWWO.",
        "..........OWWLO.",
        ".........OWWLO..",
        "........OWWLWO..",
        ".......OWWLWO...",
        "......OWWLWO....",
        ".....OWWLWO.....",
        "....OWWLWO......",
        "...OWALWO.......",
        "...OAAWO........",
        "..OQOOO.........",
        ".OQ.............",
        "OQ..............",
        "................",
    ]
    out("item/roc_feather.png", item_from_art(feather, {"O": (60, 40, 30, 255), "W": (210, 160, 90, 255), "L": (120, 80, 40, 255),
                                                       "A": (160, 110, 60, 255), "Q": (230, 220, 200, 255)}))
    tmap = [
        "................",
        ".OOOOOOOOOOOOOO.",
        ".OPPPPPPPPPPPPO.",
        ".OPPGPPPPPPPPPO.",
        ".OPPGGPPPPPBBPO.",
        ".OPPPGGPPPBBBPO.",
        ".OPPPPGGPPPBPPO.",
        ".OPPPPPGPPPPPPO.",
        ".OPPPPPGGPPPPPO.",
        ".OPPPPPPGGPRPRO.",
        ".OPPPPPPPGPPRPO.",
        ".OPPBBPPPPPRPRO.",
        ".OPBBBPPPPPPPPO.",
        ".OPPPPPPPPPPPPO.",
        ".OOOOOOOOOOOOOO.",
        "................",
    ]
    ring = [
        "................",
        "................",
        "......DDDD......",
        ".....DWWWWD.....",
        "......DDDD......",
        ".....GGGGGG.....",
        "....GG....GG....",
        "...GG......GG...",
        "...G........G...",
        "...G........G...",
        "...GG......GG...",
        "....GG....GG....",
        ".....GGGGGG.....",
        "................",
        "................",
        "................",
    ]
    out("item/engagement_ring.png", item_from_art(ring, {"G": (240, 190, 60, 255), "D": (80, 200, 230, 255), "W": (220, 255, 255, 255)}))
    out("item/treasure_map.png", item_from_art(tmap, {"O": (90, 60, 30, 255), "P": (220, 200, 150, 255), "G": (150, 110, 60, 255),
                                                     "B": (80, 150, 90, 255), "R": (220, 30, 30, 255)}))


# ------------------------------------------------------------------------------------------- agricultura (fase 6)
CROP_COLORS = {  # fruto, hoja
    "tomato": ((220, 40, 30), (60, 140, 50)), "onion": ((200, 150, 90), (90, 170, 70)),
    "lettuce": ((140, 210, 90), (80, 170, 60)), "corn": ((240, 200, 60), (100, 160, 60)),
    "garlic": ((236, 230, 214), (120, 170, 90)), "chili": ((200, 30, 20), (50, 130, 40)),
}


def blob(img, cx, cy, r, color, rng, spec=True):
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, (y - cy) * 1.1)
            if d <= r:
                f = 1.15 - 0.35 * d / max(r, 1)
                img.putpixel((x, y), tuple(clamp(c * f + rng.randint(-8, 8)) for c in color) + (255,))
    if spec and r >= 2:
        img.putpixel((int(cx - r / 2), int(cy - r / 2)), (255, 255, 255, 200))


def produce_sprite(seed, key, fruit, leaf):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    if key == "corn":
        for y in range(3, 14):
            for x in range(6, 10):
                img.putpixel((x, y), jitter(rng, fruit if (x + y) % 2 else shade(fruit, 0.8), 10))
        for y in range(6, 15):
            img.putpixel((5, y), jitter(rng, leaf, 10))
            img.putpixel((10, y), jitter(rng, leaf, 10))
    elif key == "chili":
        for i in range(9):
            x, y = 4 + i, 5 + int(i * 0.8)
            blob(img, x, y, 1.3, fruit, rng, spec=False)
        img.putpixel((4, 3), leaf + (255,))
        img.putpixel((4, 4), leaf + (255,))
    else:
        blob(img, 8, 9, 5 if key in ("tomato", "lettuce") else 4.2, fruit, rng)
        for x in range(7, 10):
            img.putpixel((x, 3), leaf + (255,))
        img.putpixel((8, 2), leaf + (255,))
    return img


def seeds_sprite(seed, color):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for _ in range(7):
        x, y = rng.randint(3, 11), rng.randint(4, 11)
        img.putpixel((x, y), jitter(rng, color, 12))
        img.putpixel((x + 1, y), jitter(rng, shade(color, 0.8), 12))
    return img


def bowl_sprite(seed, colors):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(8, 14):
        for x in range(2 + (y - 8) // 2, 14 - (y - 8) // 2):
            img.putpixel((x, y), jitter(rng, (130, 90, 50), 10))
    for x in range(3, 13):
        for y in (6, 7):
            img.putpixel((x, y), jitter(rng, rng.choice(colors), 16))
    return img


def gen_farming():
    i = "item/"
    for n, (key, (fruit, leaf)) in enumerate(CROP_COLORS.items()):
        out(f"{i}{key}.png", produce_sprite(1730 + n, key, fruit, leaf))
        out(f"{i}{key}_seeds.png", seeds_sprite(1740 + n, shade(fruit, 0.7) if key != "lettuce" else (90, 70, 40)))
    remedy = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(5, 15):
        for x in range(4, 12):
            if y > 6 or 6 <= x <= 9:
                edge = x in (4, 11) or y in (5, 14)
                remedy.putpixel((x, y), (200, 220, 230, 255) if edge else (70, 170, 90, 255))
    for x in (6, 7, 8, 9):
        remedy.putpixel((x, 3), (130, 90, 50, 255))
        remedy.putpixel((x, 4), (130, 90, 50, 255))
    out(i + "herbal_remedy.png", remedy)
    elixir = remedy.copy()
    for y in range(7, 14):
        for x in range(5, 11):
            elixir.putpixel((x, y), (170, 70, 200, 255) if (x + y) % 3 else (240, 190, 255, 255))
    out(i + "herbal_elixir.png", elixir)
    rc = produce_sprite(1760, "corn", (200, 140, 40), (90, 120, 40))
    out(i + "roasted_corn.png", rc)
    out(i + "salad.png", bowl_sprite(1761, [(140, 210, 90), (220, 40, 30), (200, 150, 90)]))
    out(i + "salsa.png", bowl_sprite(1762, [(220, 40, 30), (200, 30, 20), (240, 120, 60)]))
    out(i + "vegetable_soup.png", bowl_sprite(1763, [(210, 110, 50), (240, 200, 60), (230, 150, 80)]))
    bread = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    rng = random.Random(1764)
    for y in range(6, 12):
        for x in range(2, 14):
            if abs(x - 8) + abs(y - 9) * 2 < 9:
                bread.putpixel((x, y), jitter(rng, (210, 150, 70) if y > 7 else (236, 230, 200), 12))
    out(i + "garlic_bread.png", bread)
    def meat_sprite(seed, flesh, fat, bone=True):
        rng = random.Random(seed)
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y in range(3, 13):
            for x in range(2, 13):
                if (x - 7) ** 2 / 30 + (y - 8) ** 2 / 20 < 1:
                    edge = (x - 7) ** 2 / 30 + (y - 8) ** 2 / 20 > 0.7
                    img.putpixel((x, y), jitter(rng, fat if edge else flesh, 12))
        if bone:
            for k in range(4):
                img.putpixel((11 + k, 11 + k // 2), (236, 230, 214, 255))
            img.putpixel((14, 12), (250, 246, 236, 255))
        return img
    out(i + "raw_boar.png", meat_sprite(1765, (200, 90, 90), (240, 210, 200)))
    out(i + "cooked_boar.png", meat_sprite(1766, (150, 90, 50), (200, 150, 90)))
    out(i + "raw_moose.png", meat_sprite(1767, (160, 40, 50), (220, 170, 170), False))
    out(i + "cooked_moose.png", meat_sprite(1768, (110, 60, 35), (170, 110, 60), False))
    out(i + "boar_stew.png", bowl_sprite(1769, [(150, 90, 50), (230, 130, 40), (220, 200, 140)]))
    out(i + "spicy_chili.png", bowl_sprite(1774, [(180, 30, 20), (110, 60, 35), (230, 80, 30)]))
    skewer = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    rng = random.Random(1775)
    for k in range(14):
        skewer.putpixel((1 + k, 14 - k), (140, 110, 70, 255))
    for k, c in enumerate([(150, 90, 50), (220, 40, 30), (240, 200, 60), (150, 90, 50)]):
        blob(skewer, 4 + k * 3, 11 - k * 3, 1.5, c, rng, spec=False)
    out(i + "hunter_skewer.png", skewer)
    roast = meat_sprite(1776, (120, 65, 35), (180, 120, 60))
    for x in range(1, 15):
        roast.putpixel((x, 13), (210, 210, 220, 255))
        roast.putpixel((x, 14), (170, 170, 180, 255))
    out(i + "moose_roast.png", roast)



if __name__ == "__main__":
    import gen_blocks
    gen_blocks.generate()
    gen_items()
    gen_ores()
    gen_utilities()
    gen_totems()
    gen_gems_enchanter()
    gen_ore_apples()
    import weapons
    weapons.generate()
    gen_leviathan_gear()
    gen_boss_fragments()
    gen_elemental_dragon_gear()
    gen_fishing()
    gen_magic()
    gen_processing()
    gen_dusk()
    gen_seasons_home()
    gen_drawers()
    gen_trinkets()
    gen_lich_gear()
    gen_dungeon_gear()
    gen_overworld_gems()
    gen_abyssal_dragon()
    gen_adventures()
    gen_farming()
    import gen_rigs
    gen_rigs.main()
    print("Texturas generadas en", os.path.normpath(ROOT))
