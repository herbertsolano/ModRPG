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

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "mimod", "textures")


def out(path, img):
    full = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    img.save(full)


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

def noise_tex(seed, base, amount, speckle=None, speckle_chance=0.0):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = jitter(rng, base, amount)
            if speckle and rng.random() < speckle_chance:
                c = jitter(rng, speckle, amount / 2)
            img.putpixel((x, y), c)
    return img


def bricks_tex(seed, base, mortar):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        row = y // 4
        for x in range(16):
            offset = 4 if row % 2 else 0
            if y % 4 == 3 or (x + offset) % 8 == 7:
                c = jitter(rng, mortar, 6)
            else:
                edge = 1.12 if y % 4 == 0 else (0.9 if y % 4 == 2 else 1.0)
                c = jitter(rng, shade(base, edge), 10)
            img.putpixel((x, y), c)
    return img


def grass_side_tex(seed, soil, moss):
    rng = random.Random(seed)
    img = noise_tex(seed, soil, 12, (90, 70, 85), 0.08)
    for x in range(16):
        depth = 3 + rng.randint(0, 2)
        for y in range(depth):
            img.putpixel((x, y), jitter(rng, moss, 14))
    return img


def log_side_tex(seed, bark, line):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    cols = [rng.random() < 0.3 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            c = jitter(rng, line if cols[x] else bark, 8)
            img.putpixel((x, y), c)
    return img


def log_top_tex(seed, bark, ring_a, ring_b):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                c = jitter(rng, bark, 8)
            else:
                r = math.hypot(x - 7.5, y - 7.5)
                c = jitter(rng, ring_a if int(r) % 2 == 0 else ring_b, 6)
            img.putpixel((x, y), c)
    return img


def planks_tex(seed, base):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if y % 4 == 3:
                c = jitter(rng, shade(base, 0.6), 4)
            elif (x == 7 and (y // 4) % 2 == 0) or (x == 15 and (y // 4) % 2 == 1):
                c = jitter(rng, shade(base, 0.7), 4)
            else:
                c = jitter(rng, shade(base, 1.0 + 0.08 * math.sin(x * 1.3 + y)), 6)
            img.putpixel((x, y), c)
    return img


def leaves_tex(seed, base):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if rng.random() < 0.22:
                img.putpixel((x, y), (0, 0, 0, 0))
            else:
                img.putpixel((x, y), jitter(rng, shade(base, rng.choice([0.8, 1.0, 1.15])), 10))
    return img


def crystal_tex(seed, a, b, alpha):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            t = (math.sin((x + y) * 0.7) + math.sin((x - y) * 0.5) + 2) / 4
            c = jitter(rng, mix(a, b, t), 8)
            if x in (0, 15) or y in (0, 15):
                c = shade(c, 1.25)
            img.putpixel((x, y), c[:3] + (alpha,))
    return img


def cross_sprite(art, palette):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(art):
        for x, ch in enumerate(row):
            if ch in palette:
                img.putpixel((x, y), palette[ch])
    return img


SAPLING = [
    "................",
    "................",
    "......LL........",
    ".....LLLL..L....",
    "....LLLLLLLLL...",
    "....LDLLLLDLL...",
    ".....LLLDLLL....",
    "......LLSLL.....",
    "....LL..S.......",
    "...LLLL.S.......",
    "....LL..S.LL....",
    "........SLLLL...",
    "........S.LL....",
    "........S.......",
    "........S.......",
    "................",
]

BLOOM = [
    "................",
    "................",
    "......P.P.......",
    ".....PCPCP......",
    "....PCCWCCP.....",
    ".....PCCCP......",
    "......PSP.......",
    ".......S........",
    ".......S..LL....",
    "...LL..S.LL.....",
    "....LL.SLL......",
    ".....LLS........",
    ".......S........",
    ".......S........",
    ".......S........",
    "................",
]

CLUSTER = [
    "................",
    "................",
    ".......W........",
    "......WCL.......",
    "......CCL...W...",
    "..W...CCL..WCL..",
    "..CL..CCL..CCL..",
    "..CL..CCL..CCL..",
    ".WCCL.CCL..CCL..",
    ".CCCL.CCCL.CCL..",
    ".CCCLCCCCLCCCL..",
    ".DCCLDCCCLDCCL..",
    "..DDDDDDDDDDD...",
    "................",
    "................",
    "................",
]


def gen_blocks():
    b = "block/"
    out(b + "void_stone.png", noise_tex(1, (54, 42, 72), 10, (36, 28, 50), 0.12))
    out(b + "void_stone_bricks.png", bricks_tex(2, (66, 52, 88), (30, 22, 40)))
    out(b + "void_soil.png", noise_tex(3, (66, 46, 60), 12, (90, 70, 85), 0.08))
    out(b + "void_grass_top.png", noise_tex(4, (96, 52, 150), 16, (140, 90, 200), 0.1))
    out(b + "void_grass_side.png", grass_side_tex(5, (66, 46, 60), (96, 52, 150)))
    out(b + "dragon_ash.png", noise_tex(6, (112, 104, 104), 14, (235, 120, 45), 0.04))
    out(b + "void_log.png", log_side_tex(7, (46, 32, 60), (30, 20, 40)))
    out(b + "void_log_top.png", log_top_tex(8, (46, 32, 60), (130, 80, 170), (100, 55, 140)))
    out(b + "void_planks.png", planks_tex(9, (108, 66, 140)))
    out(b + "void_leaves.png", leaves_tex(10, (120, 44, 170)))
    out(b + "draconic_obsidian.png", noise_tex(12, (22, 14, 34), 8, (150, 60, 220), 0.07))
    out(b + "sculk_obsidian.png", noise_tex(13, (10, 22, 28), 6, (40, 230, 215), 0.08))
    out(b + "dragon_crystal_block.png", crystal_tex(11, (90, 220, 240), (170, 110, 255), 215))
    out(b + "void_sapling.png", cross_sprite(SAPLING, {
        "L": (130, 60, 190, 255), "D": (90, 35, 140, 255), "S": (60, 40, 70, 255)}))
    out(b + "void_bloom.png", cross_sprite(BLOOM, {
        "P": (120, 230, 255, 255), "C": (70, 180, 240, 255), "W": (240, 255, 255, 255),
        "S": (40, 90, 90, 255), "L": (50, 120, 110, 255)}))
    out(b + "dragon_crystal_cluster.png", cross_sprite(CLUSTER, {
        "W": (235, 255, 255, 255), "C": (110, 210, 245, 255), "L": (170, 120, 255, 255), "D": (70, 60, 120, 255)}))


# ------------------------------------------------------------------------------------------- objetos

def item_from_art(art, palette):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(art):
        for x, ch in enumerate(row):
            if ch in palette:
                img.putpixel((x, y), palette[ch])
    return img


SWORD = [
    "................",
    "............OOO.",
    "...........OLAO.",
    "..........OLAO..",
    ".........OLAO...",
    "........OLAO....",
    ".......OLAO.....",
    "......OLAO......",
    "..GG.OLAO.......",
    "...GGLAO........",
    "....GGO.........",
    "....HGG.........",
    "...H..GG........",
    "..H.............",
    ".PP.............",
    ".PP.............",
]

AXE = [
    "................",
    "....OOO.........",
    "...OLLAO........",
    "..OLLLLAO.H.....",
    "..OLLLLLOH......",
    "...OLLLOH.......",
    "....OOOH........",
    "......H.........",
    ".....H..........",
    "....H...........",
    "...H............",
    "..H.............",
    ".H..............",
    "................",
    "................",
    "................",
]

PICKAXE = [
    "................",
    "...OOOOOOO......",
    "..OAAALLLLO.....",
    ".OLO....HOLO....",
    ".OO....H..OO....",
    "......H.........",
    ".....H..........",
    "....H...........",
    "...H............",
    "..H.............",
    ".H..............",
    "................",
    "................",
    "................",
    "................",
    "................",
]

HELMET = [
    "................",
    "................",
    "................",
    "....OOOOOOOO....",
    "...OLAAAALLLO...",
    "...OLLLLLLLLO...",
    "...OLOOOOOOLO...",
    "...OO......OO...",
    "...OO......OO...",
    "................",
]

CHESTPLATE = [
    "................",
    "..OOO....OOO....",
    ".OLAAOOOOLLLO...",
    ".OLLLLLLLLLLO...",
    ".OOOLLAALLOOO...",
    "...OLLLLLLO.....",
    "...OLLAALLO.....",
    "...OLLLLLLO.....",
    "...OLLLLLLO.....",
    "...OOOOOOOO.....",
]

LEGGINGS = [
    "................",
    "...OOOOOOOOO....",
    "...OLAAAALLO....",
    "...OLLLOLLLO....",
    "...OLLO.OLLO....",
    "...OLLO.OLLO....",
    "...OLAO.OLAO....",
    "...OLLO.OLLO....",
    "...OOOO.OOOO....",
]

BOOTS = [
    "................",
    "................",
    "................",
    "................",
    "...OOO...OOO....",
    "...OAO...OAO....",
    "...OLO...OLO....",
    "..OLLO..OLLO....",
    "..OLLO..OLLO....",
    "..OOOO..OOOO....",
]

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


def hammer_sprite(pal):
    """Mazo en diagonal: mango de abajo-izquierda al centro y cabeza perpendicular arriba a la derecha."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    handle = pal.get("H", (110, 80, 45, 255))
    for y in range(16):
        for x in range(16):
            # distancia a la recta x + y = 16 (diagonal del mango), entre (1, 15) y (9, 7)
            if abs(x + y - 15) <= 1 and 1 <= x <= 9:
                c = shade(handle, 0.7 if x + y == 16 else 1.0)
                img.putpixel((x, y), shade(c, 0.85) if x % 3 == 0 else c)
    cx, cy = 9.6, 5.6
    head = {}
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            u, v = (dx + dy) / math.sqrt(2), (dx - dy) / math.sqrt(2)
            if abs(u) <= 5.4 and abs(v) <= 3.3:
                head[(x, y)] = (u, v)
    for (x, y), (u, v) in head.items():
        edge = any((x + ox, y + oy) not in head for ox, oy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if edge:
            c = pal["O"]
        elif abs(u) < 0.8 and "P" in pal:
            c = pal["P"]
        elif v > 1.0:
            c = pal["A"]
        elif v < -1.0:
            c = pal["D"]
        else:
            c = pal["L"]
        img.putpixel((x, y), c)
    return img


HAMMER_PALETTES = {
    "wooden": {"O": (60, 40, 20, 255), "L": (150, 110, 60, 255), "A": (190, 150, 90, 255), "D": (105, 75, 40, 255)},
    "stone": {"O": (45, 45, 45, 255), "L": (125, 125, 125, 255), "A": (165, 165, 165, 255), "D": (90, 90, 90, 255)},
    "iron": {"O": (70, 70, 70, 255), "L": (210, 210, 210, 255), "A": (250, 250, 250, 255), "D": (160, 160, 160, 255)},
    "golden": {"O": (120, 70, 10, 255), "L": (250, 210, 60, 255), "A": (255, 250, 160, 255), "D": (210, 150, 20, 255)},
    "diamond": {"O": (15, 60, 60, 255), "L": (75, 215, 200, 255), "A": (180, 255, 245, 255), "D": (40, 160, 150, 255)},
    "netherite": {"O": (25, 20, 25, 255), "L": (75, 65, 75, 255), "A": (115, 100, 110, 255), "D": (50, 42, 50, 255),
                  "H": (60, 45, 40, 255)},
}


def shift(art, dy):
    blank = "." * 16
    rows = ([blank] * dy + list(art))[:16]
    return rows + [blank] * (16 - len(rows))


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


def ore_tex(seed, base, speckle, pal):
    """Piedra de la dimensión con cuatro incrustaciones de la gema."""
    img = noise_tex(seed, base, 10, speckle, 0.15)
    for cx, cy in ((3, 3), (11, 2), (6, 9), (12, 11)):
        for dx, dy, key in ((0, 0, "L"), (1, 0, "A"), (0, 1, "D"), (1, 1, "L"), (-1, 1, "O"), (2, 1, "O")):
            img.putpixel((cx + dx, cy + dy), pal[key])
    return img


def gen_ores():
    for name, (pal, base, speckle, seed) in ORE_GEMS.items():
        out(f"block/{name}_ore.png", ore_tex(seed, base, speckle, pal))
        out(f"item/{name}.png", item_from_art(GEM, pal))
        armor = dict(pal, H=shade(pal["O"], 1.4), G=pal["A"], P=pal["A"])
        out(f"item/{name}_helmet.png", item_from_art(shift(HELMET, 2), armor))
        out(f"item/{name}_chestplate.png", item_from_art(shift(CHESTPLATE, 3), armor))
        out(f"item/{name}_leggings.png", item_from_art(shift(LEGGINGS, 3), armor))
        out(f"item/{name}_boots.png", item_from_art(shift(BOOTS, 2), armor))


def gen_items():
    void = {"O": (34, 14, 60, 255), "L": (150, 92, 232, 255), "A": (225, 195, 255, 255),
            "D": (90, 50, 150, 255), "H": (70, 46, 92, 255), "G": (90, 220, 240, 255), "P": (60, 200, 230, 255)}
    wither = {"O": (12, 12, 14, 255), "L": (64, 64, 70, 255), "A": (190, 190, 205, 255),
              "D": (30, 30, 34, 255), "H": (40, 30, 30, 255), "G": (25, 25, 28, 255), "P": (120, 20, 20, 255)}
    i = "item/"
    out(i + "void_sword.png", item_from_art(SWORD, void))
    out(i + "void_axe.png", item_from_art(AXE, void))
    out(i + "void_pickaxe.png", item_from_art(PICKAXE, void))
    out(i + "void_helmet.png", item_from_art(shift(HELMET, 2), void))
    out(i + "void_chestplate.png", item_from_art(shift(CHESTPLATE, 3), void))
    out(i + "void_leggings.png", item_from_art(shift(LEGGINGS, 3), void))
    out(i + "void_boots.png", item_from_art(shift(BOOTS, 2), void))
    out(i + "void_shard.png", item_from_art(SHARD, void))
    out(i + "wither_sword.png", item_from_art(SWORD, wither))
    out(i + "wither_essence.png", item_from_art(ESSENCE, wither))
    wither_armor = dict(wither, L=(58, 56, 64, 255), A=(205, 200, 215, 255), G=(150, 30, 30, 255))
    out(i + "wither_helmet.png", item_from_art(shift(HELMET, 2), wither_armor))
    out(i + "wither_chestplate.png", item_from_art(shift(CHESTPLATE, 3), wither_armor))
    out(i + "wither_leggings.png", item_from_art(shift(LEGGINGS, 3), wither_armor))
    out(i + "wither_boots.png", item_from_art(shift(BOOTS, 2), wither_armor))
    dragon = {"O": (40, 6, 10, 255), "L": (200, 30, 40, 255), "A": (255, 170, 120, 255),
              "D": (120, 14, 24, 255), "H": (70, 40, 20, 255), "G": (240, 190, 60, 255), "P": (190, 90, 255, 255)}
    out(i + "dragon_sword.png", item_from_art(SWORD, dragon))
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
    out(i + "warden_sword.png", item_from_art(SWORD, warden))
    out(i + "warden_helmet.png", item_from_art(shift(HELMET, 2), warden))
    out(i + "warden_chestplate.png", item_from_art(shift(CHESTPLATE, 3), warden))
    out(i + "warden_leggings.png", item_from_art(shift(LEGGINGS, 3), warden))
    out(i + "warden_boots.png", item_from_art(shift(BOOTS, 2), warden))
    for name, pal in HAMMER_PALETTES.items():
        out(i + name + "_hammer.png", hammer_sprite(pal))
    out(i + "void_hammer.png", hammer_sprite(void))
    out(i + "wither_hammer.png", hammer_sprite(wither))
    out(i + "dragon_hammer.png", hammer_sprite(dict(dragon, P=dragon["G"])))
    gen_big_hammers()
    gen_artifacts()


def gen_storage_cable():
    """Tubo de almacenamiento (marcador): metal oscuro con una veta morada como el terminal."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            c = (150, 92, 232, 255) if 7 <= x <= 8 or 7 <= y <= 8 else (88, 90, 98, 255)
            if (x + y) % 5 == 0 and c[0] == 88:
                c = (100, 102, 110, 255)
            img.putpixel((x, y), shade(c, 0.7) if edge == 0 else c)
    out("block/storage_cable.png", img)
    for name, arrow_in in (("storage_importer", True), ("storage_exporter", False)):
        front = factory_casing(1210 + arrow_in, (150, 92, 232))
        color = (90, 220, 120, 255) if arrow_in else (240, 150, 60, 255)
        for y in range(4, 12):  # flecha: hacia dentro (importa) o hacia fuera (exporta)
            half = (y - 4) // 2 if arrow_in else (11 - y) // 2
            for x in range(8 - half - 1, 8 + half + 1):
                front.putpixel((x, y), color)
        out("block/" + name + "_front.png", front)


BIG_HAMMER_ACCENTS = {"reinforced": (90, 60, 130, 255), "impact": (220, 50, 40, 255),
                      "reinforced_impact": (240, 140, 30, 255), "destructor": (230, 60, 220, 255)}


def gen_big_hammers():
    """Mazos grandes (marcador): el mazo del material con un núcleo de color en la cabeza, y los núcleos sueltos."""
    i = "item/"
    palettes = dict(HAMMER_PALETTES)
    for name in ("umbrite", "draconite", "resonite", "leviathan", "jade", "opal", "garnet"):
        o, l, a = (c + (255,) for c in WEAPON_COLORS[name])
        palettes[name] = {"O": o, "L": l, "A": a, "D": mix(o, l, 0.5)}
        out(i + name + "_hammer.png", hammer_sprite(palettes[name]))
    for kind, accent in BIG_HAMMER_ACCENTS.items():
        for name, pal in palettes.items():
            if name == "wooden":
                continue
            img = hammer_sprite(pal)
            for x, y in ((9, 5), (10, 5), (9, 6), (10, 6), (8, 4), (11, 7)):
                img.putpixel((x, y), accent if (x, y) in ((9, 5), (10, 6)) else shade(accent, 0.7))
            if kind in ("reinforced", "reinforced_impact", "destructor"):
                for x, y in ((6, 4), (13, 7), (7, 2), (12, 9)):
                    if img.getpixel((x, y))[3]:
                        img.putpixel((x, y), (40, 30, 50, 255))
            out(i + kind + "_" + name + "_hammer.png", img)
        core = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                if d <= 6.5:
                    c = (60, 60, 70, 255) if d > 5.2 else shade(accent, 1.25 - d / 6)
                    core.putpixel((x, y), c)
        out(i + kind + "_core.png", core)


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


def _detail(kind, X, Y, i, j, S, seed):
    """Detalle fino por material, en píxeles de la textura doble."""
    h = _hash(X, Y, seed)
    if kind == "metal":   # arañazos en diagonal y destellos
        return 1.25 if _hash(X - Y, (X + Y) // 6, seed) > 0.97 else (1.08 if h > 0.96 else 1.0)
    if kind == "fur":     # mechones verticales
        return 1 + 0.16 * (_hash(X, Y // 3, seed) - 0.5)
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
                            k *= _detail(kind, X, Y, i, j, S, fs)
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


# ---------------------------------------------------------------- armadura del vacío
def gen_armor(name="void", seed=800, metal=(66, 36, 110), trim=(196, 172, 236), gem=(110, 235, 255, 255), slit=(14, 6, 24, 255)):
    rng = random.Random(seed)

    def metal_at(f, x, y, fw, fh, base=metal):
        c = jitter(rng, shade(base, 1.15 - 0.35 * y / max(fh, 1)), 5)       # degradado de arriba abajo
        if x == 0 or y == 0:
            c = shade(c, 1.3)                                                  # bisel claro
        elif x == fw - 1 or y == fh - 1:
            c = shade(c, 0.65)                                                 # bisel oscuro
        return shade(c, 0.8) if f == "bottom" else c

    def helmet(f, x, y, fw, fh):
        if f == "front":
            if y == 1:
                return jitter(rng, trim, 6)
            if y == 3 and x not in (3, 4):
                return gem if x in (2, 5) else slit                           # visor en T con brillo
            if x in (3, 4) and 3 <= y <= 6:
                return shade(jitter(rng, trim, 6), 0.85)                      # nasal
        if f == "top" and x in (3, 4):
            return jitter(rng, trim, 6)                                        # cresta
        if f in ("left", "right") and y == fh - 2:
            return jitter(rng, trim, 6)
        return metal_at(f, x, y, fw, fh)

    def chest(f, x, y, fw, fh):
        if y == 0:
            return jitter(rng, trim, 6)                                        # cuello
        if f == "front":
            if 3 <= x <= 4 and 3 <= y <= 4:
                return gem                                                     # gema
            if (x, y) in ((2, 3), (5, 3), (2, 4), (5, 4), (3, 2), (4, 2), (3, 5), (4, 5)):
                return jitter(rng, trim, 6)                                    # engaste
            if y in (7, 9, 11):
                return shade(metal_at(f, x, y, fw, fh), 0.6)                   # placas del abdomen
        if f == "back" and x in (3, 4) and y < 10:
            return shade(metal_at(f, x, y, fw, fh), 0.75)                      # columna
        return metal_at(f, x, y, fw, fh)

    def arm(f, x, y, fw, fh):
        if y == 4 or y == fh - 4:
            return jitter(rng, trim, 6)                                        # borde de hombrera y guantelete
        if y < 4:
            return metal_at(f, x, y, fw, 4, shade(metal, 1.2))                # hombrera
        if y > fh - 4:
            return metal_at(f, x, y - (fh - 3), fw, 3, shade(metal, 0.85))    # guantelete
        return metal_at(f, x, y, fw, fh)

    def boots(f, x, y, fw, fh):
        if y < 7:
            return None
        if y == 7:
            return jitter(rng, trim, 6)
        if y == fh - 1:
            return shade(jitter(rng, metal, 4), 0.45)                          # suela
        return metal_at(f, x, y - 7, fw, fh - 7, shade(metal, 0.95))

    def belt(f, x, y, fw, fh):
        if y < 8:
            return None
        if y == 8:
            return gem if f == "front" and x in (3, 4) else jitter(rng, trim, 6)
        return metal_at(f, x, y - 8, fw, fh - 8)

    def legs(f, x, y, fw, fh):
        if y > 9:
            return None
        if y in (4, 5):
            return gem if f == "front" and y == 4 and x in (1, 2) else shade(jitter(rng, trim, 6), 0.9 if y == 5 else 1.0)
        return metal_at(f, x, y, fw, 10)

    layer1 = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    paint_box(layer1, 0, 0, 8, 8, 8, helmet)
    paint_box(layer1, 16, 16, 8, 12, 4, chest)
    paint_box(layer1, 40, 16, 4, 12, 4, arm)
    paint_box(layer1, 0, 16, 4, 12, 4, boots)
    out(f"models/armor/{name}_layer_1.png", layer1)

    layer2 = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    paint_box(layer2, 16, 16, 8, 12, 4, belt)
    paint_box(layer2, 0, 16, 4, 12, 4, legs)
    out(f"models/armor/{name}_layer_2.png", layer2)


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
def portal_tex(c1, c2):
    """Textura animada (32 fotogramas) para los bloques de portal."""
    frames = 32
    img = Image.new("RGBA", (16, 16 * frames))
    for f in range(frames):
        t = f / frames * 2 * math.pi
        for y in range(16):
            for x in range(16):
                dx, dy = x - 7.5, y - 7.5
                v = 0.5 + 0.5 * math.sin(math.atan2(dy, dx) * 3 + math.hypot(dx, dy) * 0.9 - t * 2)
                w = 0.5 + 0.5 * math.sin(x * 0.8 + t) * math.cos(y * 0.7 - t)
                k = 0.55 * v + 0.45 * w
                c = mix(c1, c2, k)
                img.putpixel((x, f * 16 + y), c[:3] + (int(170 + 60 * k),))
    return img


def gen_portals():
    out("block/dragon_portal.png", portal_tex((60, 10, 110), (180, 50, 255)))
    out("block/void_portal.png", portal_tex((10, 60, 80), (90, 240, 230)))
    out("block/sculk_portal.png", portal_tex((2, 20, 26), (40, 230, 215)))
    out("block/sky_portal.png", portal_tex((120, 170, 230), (250, 250, 255)))
    out("block/sea_portal.png", portal_tex((20, 90, 120), (90, 240, 220)))


# ------------------------------------------------------------------------------------------- horno factoría

FACTORY_TIERS = {"basic": (150, 150, 158), "advanced": (220, 170, 60), "elite": (80, 210, 220), "draconic": (220, 50, 60)}


def factory_casing(seed, accent):
    """Chapa metálica gris con borde del color del nivel."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = jitter(rng, (92, 92, 100), 6)
            if x in (0, 15) or y in (0, 15):
                c = jitter(rng, accent, 8)
            elif x in (1, 14) or y in (1, 14):
                c = shade(c, 0.7)
            img.putpixel((x, y), c)
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        img.putpixel((x, y), shade(accent, 1.15) + (255,))
    return img


def factory_front(seed, accent, lit):
    img = factory_casing(seed, accent)
    for x in range(3, 13):
        for y in range(7, 13):
            if lit:
                t = (y - 7) / 5
                img.putpixel((x, y), mix((255, 230, 120), (220, 70, 10), t) if (x + y) % 3 else (255, 250, 200, 255))
            else:
                img.putpixel((x, y), (24, 22, 26, 255) if (x % 2) else (40, 38, 44, 255))
    for x in range(3, 13):
        img.putpixel((x, 6), (50, 50, 56, 255))
    for i, x in enumerate((4, 7, 10)):
        img.putpixel((x, 3), shade(accent, 1.2) + (255,))
        img.putpixel((x + 1, 3), (40, 40, 44, 255))
    return img


def factory_top(seed, accent):
    img = factory_casing(seed, accent)
    for y in range(4, 12, 2):
        for x in range(4, 12):
            img.putpixel((x, y), (40, 40, 46, 255))
    return img


def gen_factories():
    for i, (tier, accent) in enumerate(FACTORY_TIERS.items()):
        seed = 1100 + i * 10
        out(f"block/{tier}_factory_side.png", factory_casing(seed, accent))
        out(f"block/{tier}_factory_top.png", factory_top(seed + 1, accent))
        out(f"block/{tier}_factory_front.png", factory_front(seed + 2, accent, False))
        out(f"block/{tier}_factory_front_on.png", factory_front(seed + 2, accent, True))


# ------------------------------------------------------------------------------------------- procesado de minerales (machine/Processing)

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
PROCESS_MACHINES = {"enrichment_chamber": (90, 200, 90), "crusher": (200, 200, 200), "purification_chamber": (90, 170, 250),
                    "chemical_injection_chamber": (170, 240, 70)}


def berry_bush(seed, leaf, berry, stage):
    """Arbusto (cruz): mata de hojas; stage 0 pequeño, 1 grande, 2 con bayas de mena."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    radius = 4.5 if stage == 0 else 7.2
    cy = 16 - radius
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, (y - cy) * 1.15)
            if d <= radius and rng.random() < 0.85:
                img.putpixel((x, y), jitter(rng, shade(leaf + (255,), 0.75 + 0.35 * (1 - d / radius)), 14))
    if stage == 2:
        for _ in range(9):
            x, y = rng.randint(3, 12), rng.randint(int(cy - radius) + 2, 14)
            if img.getpixel((x, y))[3]:
                img.putpixel((x, y), berry + (255,))
                img.putpixel((min(15, x + 1), y), shade(berry + (255,), 0.7))
    return img


def gen_dusk():
    """Bosque del Ocaso (marcadores): portal, arbustos de bayas, frasco de luciérnagas, pepita de cobre y cecina."""
    out("block/dusk_portal.png", portal_tex((60, 30, 90), (250, 160, 90)))
    for metal, berry in (("copper", (225, 120, 70)), ("iron", (220, 215, 205))):
        seed = 3100 + len(metal)
        out(f"block/{metal}_berry_bush_young.png", berry_bush(seed, (50, 90, 50), berry, 0))
        out(f"block/{metal}_berry_bush.png", berry_bush(seed, (50, 90, 50), berry, 1))
        out(f"block/{metal}_berry_bush_ripe.png", berry_bush(seed, (50, 90, 50), berry, 2))
    rng = random.Random(3120)
    jar = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            jar.putpixel((x, y), (200, 230, 230, 220) if edge else (150, 190, 190, 90))
    for _ in range(7):
        jar.putpixel((rng.randint(2, 13), rng.randint(2, 13)), (250, 250, 120, 255))
    out("block/firefly_jar.png", jar)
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


DUSK_BOSS_COLORS = {"naga": ((50, 120, 60), (255, 220, 40)), "dusk_lich": ((60, 30, 90), (250, 160, 90)),
                    "minotaur_king": ((110, 70, 40), (255, 60, 40)), "hydra": ((60, 90, 70), (255, 120, 30)),
                    "snow_queen": ((150, 200, 240), (150, 230, 255))}


def gen_dusk_bosses():
    """Altares, trofeos y objetos de jefe del Bosque del Ocaso (marcadores)."""
    rgba = lambda c: tuple(c) + (255,)
    rng = random.Random(3200)
    side = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = (70, 90, 70) if (y % 8 in (0, 7) or x % 8 == 0) else (110, 120, 105)
            side.putpixel((x, y), jitter(rng, rgba(c), 10))
    for x in range(4, 12):
        side.putpixel((x, 4), (250, 160, 90, 255))
    out("block/dusk_altar_side.png", side)
    for name, (body, glow_c) in DUSK_BOSS_COLORS.items():
        for used in (False, True):
            top = Image.new("RGBA", (16, 16))
            for y in range(16):
                for x in range(16):
                    d = math.hypot(x - 7.5, y - 7.5)
                    c = rgba(glow_c) if 4.5 <= d <= 6 or d < 1.6 else rgba(body)
                    top.putpixel((x, y), shade(c, 0.35) if used and c[:3] == tuple(glow_c) else jitter(rng, c, 8))
            if name != "minotaur_king":
                out(f"block/{name}_altar_top{'_used' if used else ''}.png", top)
        face = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                face.putpixel((x, y), jitter(rng, rgba(body), 12))
        for x in (4, 5, 10, 11):
            face.putpixel((x, 6), rgba(glow_c))
            face.putpixel((x, 7), rgba(glow_c))
        out(f"block/{name}_trophy.png", face)
    out("item/naga_scale.png", item_from_art(SHARD, {"O": (20, 50, 25, 255), "L": (60, 140, 70, 255), "A": (150, 220, 130, 255), "D": (35, 90, 45, 255)}))
    out("item/labyrinth_key.png", item_from_art(KEY_ART, {"O": rgba((30, 40, 30)), "L": rgba((110, 130, 100)), "A": rgba((200, 220, 170)), "D": rgba((70, 90, 60))}))
    staff = lambda wood, gem: item_from_art(STAFF_ART, {"O": (30, 22, 16, 255), "H": rgba(wood), "G": rgba(shade(rgba(gem), 0.6)[:3]),
                                                        "P": rgba(gem), "A": (255, 255, 255, 255)})
    out("item/lich_scepter.png", staff((200, 160, 60), (250, 160, 90)))
    out("item/frost_scepter.png", staff((150, 200, 240), (150, 230, 255)))
    out("item/death_tome.png", item_from_art(BOOK_ART, {"O": (20, 10, 10, 255), "L": (90, 20, 30, 255), "A": (60, 12, 20, 255), "G": (200, 190, 170, 255),
                                                        "P": (30, 30, 30, 255), "D": (40, 8, 12, 255), "W": (230, 220, 200, 255)}))
    ball = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for k in range(7):
        ball.putpixel((1 + k, 14 - k), (120, 120, 130, 255) if k % 2 else (80, 80, 90, 255))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 10.5, y - 5.5)
            if d <= 4.2:
                ball.putpixel((x, y), shade((150, 150, 160, 255), 1.2 - d / 8))
    for x, y in ((10, 0), (15, 5), (10, 11), (5, 5), (14, 2), (14, 9), (7, 2)):
        if 0 <= x < 16 and 0 <= y < 16:
            ball.putpixel((x, y), (60, 60, 70, 255))
    out("item/chain_ball.png", ball)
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
    # Piedra del hogar: ladrillo de piedra con una casita de ventanas encendidas
    rng = random.Random(77)
    def stone():
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                joint = y % 8 == 7 or (x + (4 if y // 8 else 0)) % 8 == 7
                img.putpixel((x, y), jitter(rng, ((92, 92, 96) if joint else (134, 134, 138)) + (255,), 7))
        return img
    side, top = stone(), stone()
    for y in range(2, 14):
        half = min(y - 1, 6) if y < 8 else 5
        for x in range(8 - half, 8 + half):
            c = (150, 62, 44) if y < 8 else (178, 134, 84)
            if y >= 9 and y <= 10 and x in (4, 5, 10, 11): c = (255, 214, 110)
            if y >= 10 and x in (7, 8): c = (92, 58, 32)
            side.putpixel((x, y), jitter(rng, c + (255,), 6))
    for y in range(3, 13):
        for x in range(3, 13):
            d = abs(x - 7.5) + abs(y - 7.5)
            if d <= 5: top.putpixel((x, y), jitter(rng, ((255, 214, 110) if d <= 2 else (214, 150, 60) if d <= 3.5 else (120, 84, 44)) + (255,), 6))
    out("block/home_stone_side.png", side)
    out("block/home_stone_top.png", top)


def gen_drawers():
    """Cajones (marcadores): madera con marco, frentes por niveles, controlador, mejoras y llaves."""
    rgba = lambda c: tuple(c) + (255,)
    rng = random.Random(3300)
    wood, dark = (150, 110, 65), (90, 62, 34)

    def plank(frame=True):
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                edge = frame and (x in (0, 15) or y in (0, 15))
                c = dark if edge else shade(rgba(wood), 0.92 if y % 4 == 0 else 1.0)[:3]
                img.putpixel((x, y), jitter(rng, rgba(c), 8))
        return img
    out("block/drawer_side.png", plank())
    out("block/drawer_top.png", plank())
    for name, tiers in (("oak_drawer", 1), ("compacting_drawer_2", 2), ("compacting_drawer_3", 3)):
        img = plank()
        h = 14 // tiers
        for t in range(tiers):
            y0 = 1 + t * h
            for x in range(1, 15):
                img.putpixel((x, y0), rgba(dark))
            for x in range(6, 10):  # tirador
                img.putpixel((x, y0 + h - 2), (60, 60, 64, 255))
        if tiers > 1:
            for y in range(1, 15):
                img.putpixel((1, y), (120, 120, 130, 255))
                img.putpixel((14, y), (120, 120, 130, 255))
        out(f"block/{name}_front.png", img)
    ctrl = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            c = (70, 70, 76) if edge else (120, 120, 128)
            ctrl.putpixel((x, y), jitter(rng, rgba(c), 6))
    for x in range(4, 12):
        for y in range(4, 12):
            ctrl.putpixel((x, y), (150, 92, 232, 255) if (x + y) % 3 else (230, 200, 255, 255))
    out("block/drawer_controller.png", ctrl)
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
    for i, (name, panel) in enumerate(PROCESS_MACHINES.items()):
        seed = 1500 + i * 10
        out(f"block/{name}_side.png", factory_casing(seed, panel))
        out(f"block/{name}_top.png", factory_top(seed + 1, panel))
        for lit in (False, True):
            img = factory_casing(seed + 2, panel)
            for x in range(3, 13):
                for y in range(4, 12):
                    edge = x in (3, 12) or y in (4, 11)
                    img.putpixel((x, y), (40, 40, 46, 255) if edge else (shade(rgba(panel), 1.2 if lit else 0.5) if (x + y) % 4 else (255, 255, 255, 255) if lit else (30, 30, 34, 255)))
            out(f"block/{name}_front{'_on' if lit else ''}.png", img)


# ------------------------------------------------------------------------------------------- utilidades (frasco, mochilas, almacenamiento)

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


def terminal_front(seed):
    img = factory_casing(seed, (150, 92, 232))
    for y in range(3, 12):
        for x in range(3, 13):
            on = (x % 3 != 0) and (y % 3 != 0)
            img.putpixel((x, y), (40, 230, 160, 255) if on and (x * 7 + y * 3) % 5 else (10, 30, 24, 255))
    for x in range(5, 11):
        img.putpixel((x, 13), (40, 40, 46, 255))
    return img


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
    out("block/storage_terminal_front.png", terminal_front(1200))
    out("block/storage_terminal_side.png", factory_casing(1201, (150, 92, 232)))
    out("block/storage_terminal_top.png", factory_top(1202, (150, 92, 232)))
    gen_storage_cable()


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


def gen_waystone():
    """Piedra de viaje: piedra gris con runas brillantes."""
    rune = (110, 235, 250, 255)
    side = noise_tex(1300, (118, 118, 128), 12, (90, 90, 100), 0.15)
    for y in range(1, 15):                                   # canto superior e inferior más oscuros
        for x in (0, 15):
            side.putpixel((x, y), (80, 80, 90, 255))
    for y, row in enumerate(["..R..", ".R.R.", "..R..", ".....", ".RRR.", "..R..", ".....", "R...R", ".R.R.", "..R..", "....."]):
        for x, ch in enumerate(row):
            if ch == "R":
                side.putpixel((5 + x + 1, 2 + y), rune)
    top = noise_tex(1301, (110, 110, 120), 10, (85, 85, 95), 0.12)
    for x in range(4, 12):
        for y in range(4, 12):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 2.5 < d < 3.6 or d < 1.2:
                top.putpixel((x, y), rune)
    out("block/waystone_side.png", side)
    out("block/waystone_top.png", top)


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
    rune = (180, 110, 255, 255)
    side = noise_tex(1400, (40, 26, 60), 10, (24, 14, 38), 0.18)
    for x in range(16):
        side.putpixel((x, 4), (110, 70, 160, 255))
    for x in (3, 7, 11):
        side.putpixel((x, 8), rune)
        side.putpixel((x + 1, 9), rune)
    top = noise_tex(1401, (50, 30, 75), 10, (30, 18, 46), 0.15)
    for x in range(16):
        for y in range(16):
            dd = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 5 < dd < 6.2 or 1.5 < dd < 2.4:
                top.putpixel((x, y), rune)
    bottom = noise_tex(1402, (20, 14, 30), 8, (12, 8, 18), 0.12)
    gold = {"O": (70, 45, 10, 255), "G": (210, 160, 40, 255), "Y": (255, 225, 100, 255), "E": (110, 30, 140, 255), "A": (200, 120, 240, 255)}
    out("item/cyclops_crown.png", item_from_art(TOTEM_CORE, gold))
    out("item/sculk_heart.png", item_from_art(SOCKET_GEM, {"O": rgba((2, 20, 26)), "L": rgba((20, 90, 100)), "A": rgba((60, 240, 225)), "D": rgba((8, 45, 55))}))
    out("item/void_sigil.png", item_from_art(GEM, {"O": rgba((20, 6, 34)), "L": rgba((90, 40, 150)), "A": rgba((110, 235, 250)), "D": rgba((50, 20, 90))}))
    out("item/abyssal_egg.png", item_from_art(SOCKET_GEM, {"O": rgba((14, 6, 22)), "L": rgba((60, 30, 90)), "A": rgba((210, 60, 255)), "D": rgba((30, 14, 46))}))
    # Altar de tótems y ropa de los aldeanos nuevos (capa sobre el aldeano: túnica con ribete).
    wood = noise_tex(1410, (120, 82, 46), 12, (90, 60, 32), 0.2)
    for y in range(16):
        wood.putpixel((7, y), (60, 160, 80, 255))
        wood.putpixel((8, y), (240, 200, 70, 255))
    out("block/totem_altar_side.png", wood)
    out("block/totem_altar_top.png", noise_tex(1411, (200, 160, 60), 10, (150, 110, 40), 0.2))
    out("block/totem_altar_bottom.png", noise_tex(1412, (90, 60, 34), 10, (70, 46, 26), 0.2))
    # Núcleo de mazmorra: piedra negra con runas rojas que brillan.
    core = noise_tex(1420, (34, 30, 38), 10, (20, 18, 24), 0.25)
    for i in range(2, 14):
        for x, y in ((i, 2), (i, 13), (2, i), (13, i)):
            core.putpixel((x, y), (200, 30, 40, 255))
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8), (5, 5), (10, 10), (5, 10), (10, 5)):
        core.putpixel((x, y), (255, 90, 60, 255))
    out("block/dungeon_core_side.png", core)
    top = core.copy()
    for i in range(4, 12):
        top.putpixel((i, i), (255, 60, 50, 255))
        top.putpixel((15 - i, i), (255, 60, 50, 255))
    out("block/dungeon_core_top.png", top)
    # Altar del mago: piedra azul con runas doradas.
    altar = noise_tex(1430, (30, 44, 100), 10, (20, 28, 70), 0.25)
    for i in range(2, 14):
        for x, y in ((i, 2), (i, 13), (2, i), (13, i)):
            altar.putpixel((x, y), (240, 200, 80, 255))
    for x, y in ((7, 5), (8, 5), (5, 7), (5, 8), (10, 7), (10, 8), (7, 10), (8, 10), (7, 7), (8, 8)):
        altar.putpixel((x, y), (255, 240, 150, 255))
    out("block/mage_altar_side.png", altar)
    altar_top = altar.copy()
    for i in range(4, 12):
        altar_top.putpixel((i, 7), (120, 200, 255, 255))
        altar_top.putpixel((7, i), (120, 200, 255, 255))
    out("block/mage_altar_top.png", altar_top)
    # Forja de mejora: hierro oscuro con remaches y un cristal de refinamiento encastrado arriba.
    forge = noise_tex(1440, (70, 72, 80), 10, (48, 50, 56), 0.25)
    for i in range(16):
        forge.putpixel((i, 0), (120, 122, 130, 255))
        forge.putpixel((i, 15), (30, 30, 36, 255))
        forge.putpixel((i, 4), (40, 40, 46, 255))
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        forge.putpixel((x, y), (190, 190, 200, 255))
    out("block/upgrade_forge_side.png", forge)
    forge_top = noise_tex(1441, (90, 92, 100), 10, (60, 62, 70), 0.2)
    for x in range(5, 11):
        for y in range(5, 11):
            d = abs(x - 7.5) + abs(y - 7.5)
            if d < 3.5:
                forge_top.putpixel((x, y), (120, 230, 255, 255) if d < 2 else (60, 150, 220, 255))
    out("block/upgrade_forge_top.png", forge_top)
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
    out("block/runic_enchanter_side.png", side)
    out("block/runic_enchanter_top.png", top)
    out("block/runic_enchanter_bottom.png", bottom)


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
    for name, base, spot in (("umbrite", (90, 40, 140), (200, 140, 255)), ("draconite", (150, 34, 24), (255, 200, 70)),
                             ("resonite", (16, 70, 80), (60, 240, 225))):
        img = noise_tex(1500 + len(name), base, 10, spot, 0.08)
        for i in range(16):
            for x, y in ((i, 0), (i, 15), (0, i), (15, i)):
                img.putpixel((x, y), rgba(tuple(int(c * 0.6) for c in base)))
        out(f"block/{name}_block.png", img)


DAGGER = [
    "................",
    "................",
    "................",
    "................",
    "..........OOO...",
    ".........OLAO...",
    "........OLAO....",
    ".......OLAO.....",
    "......OLAO......",
    "...GG.LAO.......",
    "....GGAO........",
    "....HGG.........",
    "...H..GG........",
    "..P.............",
    "................",
    "................",
]

SPEAR = [
    "............OO..",
    "...........OAAO.",
    "..........OLAO..",
    "..........LLO...",
    ".........HOO....",
    "........H.......",
    ".......H........",
    "......H.........",
    ".....H..........",
    "....H...........",
    "...H............",
    "..H.............",
    ".H..............",
    "P...............",
    "................",
    "................",
]

SCYTHE = [
    "................",
    "..OOOOOO........",
    ".OLLLLAAOH......",
    "OLO.....OH......",
    "OO.......H......",
    "O.........H.....",
    "..........H.....",
    "...........H....",
    "...........H....",
    "............H...",
    "............H...",
    ".............H..",
    ".............H..",
    "..............P.",
    "................",
    "................",
]

SHOVEL = [
    "................",
    "..........OOO...",
    ".........OLAAO..",
    "........OLLLAO..",
    "........OLLLO...",
    ".........OOH....",
    "..........H.....",
    ".........H......",
    "........H.......",
    ".......H........",
    "......H.........",
    ".....H..........",
    "....H...........",
    "................",
    "................",
    "................",
]

MAGNET = [
    "................",
    "................",
    "....OOOOOOOO....",
    "...OLLLLLLLLO...",
    "..OLLAAAAAALLO..",
    "..OLAO....OALO..",
    "..OLLO....OLLO..",
    "..OLLO....OLLO..",
    "..OLLO....OLLO..",
    "..ODDO....ODDO..",
    "..OSSO....OSSO..",
    "..OSSO....OSSO..",
    "..OOOO....OOOO..",
    "................",
    "................",
    "................",
]

# Paletas de armas y herramientas nuevas: (borde, claro, brillo).
WEAPON_COLORS = {"iron": ((60, 60, 64), (200, 200, 205), (250, 250, 255)), "golden": ((90, 60, 10), (240, 200, 60), (255, 245, 160)),
                 "diamond": ((14, 70, 70), (80, 220, 210), (210, 255, 250)), "netherite": ((24, 18, 20), (80, 70, 74), (140, 125, 128)),
                 "umbrite": ((34, 12, 54), (140, 80, 210), (220, 180, 255)), "draconite": ((60, 10, 6), (200, 50, 30), (255, 200, 70)),
                 "resonite": ((4, 30, 36), (30, 140, 150), (90, 250, 235)),
                 "leviathan": ((6, 34, 44), (30, 130, 150), (140, 240, 225)),
                 "jade": ((8, 50, 30), (50, 170, 100), (170, 245, 200)), "opal": ((60, 70, 90), (200, 215, 235), (255, 220, 250)),
                 "garnet": ((50, 8, 10), (150, 25, 30), (240, 120, 90))}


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
    armor = dict(pal, H=shade(pal["O"], 1.4), G=pal["A"], P=pal["A"])
    for piece, art, dy in (("helmet", HELMET, 2), ("chestplate", CHESTPLATE, 3), ("leggings", LEGGINGS, 3), ("boots", BOOTS, 2)):
        out(f"item/ultimate_{piece}.png", item_from_art(shift(art, dy), armor))
    out("item/realm_sigil.png", item_from_art(SOCKET_GEM, {"O": (20, 6, 28, 255), "L": (110, 30, 150, 255), "A": (255, 210, 90, 255),
                                                          "D": (60, 14, 80, 255)}))
    gen_armor("ultimate", 1077, metal=(90, 30, 120), trim=(250, 200, 80), gem=(255, 90, 220, 255), slit=(20, 6, 26, 255))


def gen_leviathan_gear():
    """Escama de leviatán, su armadura (objetos y capas), espada y herramientas, y el huevo de la cría."""
    rgba = lambda c: tuple(c) + (255,)
    pal = {"O": (6, 34, 44, 255), "L": (40, 150, 165, 255), "A": (160, 245, 230, 255), "D": (18, 80, 100, 255)}
    out("item/leviathan_scale.png", item_from_art(SHARD, dict(pal, G=pal["A"], P=pal["A"], H=pal["D"])))
    armor = dict(pal, H=shade(pal["O"], 1.4), G=pal["A"], P=pal["A"])
    out("item/leviathan_helmet.png", item_from_art(shift(HELMET, 2), armor))
    out("item/leviathan_chestplate.png", item_from_art(shift(CHESTPLATE, 3), armor))
    out("item/leviathan_leggings.png", item_from_art(shift(LEGGINGS, 3), armor))
    out("item/leviathan_boots.png", item_from_art(shift(BOOTS, 2), armor))
    o, l, a = WEAPON_COLORS["leviathan"]
    tools = {"H": rgba((110, 75, 40)), "G": rgba((70, 60, 70)), "P": rgba((90, 80, 90)), "O": rgba(o), "L": rgba(l), "A": rgba(a)}
    for kind, art in (("sword", SWORD), ("pickaxe", PICKAXE), ("axe", AXE), ("shovel", SHOVEL), ("hoe", HOE)):
        out(f"item/leviathan_{kind}.png", item_from_art(art, tools))
    out("item/leviathan_egg.png", item_from_art(SOCKET_GEM, {"O": rgba((6, 30, 40)), "L": rgba((30, 120, 140)), "A": rgba((140, 250, 230)),
                                                             "D": rgba((14, 60, 76))}))
    gen_armor("leviathan", 1050, metal=(24, 100, 120), trim=(150, 240, 225), gem=(200, 255, 245, 255), slit=(4, 26, 34, 255))


ELEMENTAL_DRAGON_GEAR = {
    # escama (borde, cuerpo, brillo, sombra), armadura (metal, adorno, gema, rendija), huevo (base, motas)
    "fire": (((60, 10, 6), (170, 40, 24), (250, 170, 70), (110, 22, 12)), ((140, 36, 22), (240, 170, 70), (255, 210, 90, 255), (40, 8, 4, 255)),
             ((120, 28, 18), (240, 150, 50))),
    "ice": (((70, 110, 150), (190, 225, 245), (250, 255, 255), (120, 170, 210)), ((150, 200, 230), (245, 252, 255), (120, 220, 255, 255), (30, 60, 90, 255)),
            ((176, 214, 238), (250, 255, 255))),
    "lightning": (((16, 12, 40), (70, 56, 130), (190, 160, 255), (40, 30, 90)), ((60, 48, 120), (190, 160, 255), (220, 200, 255, 255), (12, 8, 30, 255)),
                  ((48, 40, 96), (170, 130, 255))),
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
ROD_ART = [
    "................",
    "............HH..",
    "...........HHS..",
    "..........HH.S..",
    ".........HH..S..",
    "........HH...S..",
    ".......HH....S..",
    "......HH.....S..",
    ".....HH......S..",
    "....GG.......S..",
    "...GG........K..",
    "..GG..........K.",
    ".GG.............",
    "GG..............",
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
RODS = {"iron": ((90, 90, 96), (200, 200, 210)), "diamond": ((30, 110, 110), (110, 235, 225)), "netherite": ((40, 34, 38), (110, 96, 100))}


def gen_fishing():
    """Peces nuevos (farm/Fishing) y cañas mejoradas (normal y lanzada) para el modelo vanilla de la caña."""
    rgba = lambda c: tuple(c) + (255,)
    for name, (o, l, a, d) in FISHES.items():
        out(f"item/{name}.png", item_from_art(FISH_ART, {"O": rgba(o), "L": rgba(l), "A": rgba(a), "D": rgba(shade(rgba(l), 0.75)[:3]),
                                                         "P": rgba(a), "E": (10, 10, 10, 255)}))
    for name, (dark, light) in RODS.items():
        pal = {"H": rgba(light), "G": rgba(dark), "S": (230, 230, 230, 255), "K": (150, 150, 160, 255)}
        out(f"item/{name}_fishing_rod.png", item_from_art(ROD_ART, pal))
        out(f"item/{name}_fishing_rod_cast.png", item_from_art(ROD_ART, {k: v for k, v in pal.items() if k not in "SK"}))


def gen_lich_gear():
    """Hueso del rey liche y su set de armadura de hueso (objetos y capas)."""
    rgba = lambda c: tuple(c) + (255,)
    pal = {"O": rgba((60, 56, 48)), "L": rgba((214, 208, 186)), "A": rgba((245, 240, 225)), "D": rgba((150, 144, 126))}
    out("item/lich_bone.png", item_from_art(SHARD, dict(pal, G=rgba((120, 240, 255)), P=rgba((120, 240, 255)), H=pal["D"])))
    armor = dict(pal, H=rgba((40, 60, 70)), G=rgba((120, 240, 255)), P=rgba((120, 240, 255)))
    out("item/lich_bone_helmet.png", item_from_art(shift(HELMET, 2), armor))
    out("item/lich_bone_chestplate.png", item_from_art(shift(CHESTPLATE, 3), armor))
    out("item/lich_bone_leggings.png", item_from_art(shift(LEGGINGS, 3), armor))
    out("item/lich_bone_boots.png", item_from_art(shift(BOOTS, 2), armor))
    gen_armor("lich_bone", 1300, metal=(200, 194, 172), trim=(240, 236, 220), gem=(120, 240, 255, 255), slit=(20, 30, 36, 255))


STAFF_ART = [
    "...........GGG..",
    "..........GPPG..",
    "..........GPAG..",
    "...........GGOO.",
    "..........OHO...",
    ".........OHO....",
    "........OHO.....",
    ".......OHO......",
    "......OHO.......",
    ".....OHO........",
    "....OHO.........",
    "...OHO..........",
    "..OHO...........",
    ".OHO............",
    ".OO.............",
    "................",
]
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
# báculo: (madera, gema)
STAFFS = {"wooden_staff": ((120, 84, 48), (180, 120, 230)), "crystal_staff": ((90, 170, 200), (200, 250, 255)),
          "abyss_staff": ((30, 60, 90), (40, 210, 200)), "dragon_staff": ((60, 20, 30), (250, 120, 40))}
# escuela: (tapa, símbolo)
SCHOOLS = {"fire": ((150, 40, 20), (255, 170, 40)), "ice": ((50, 90, 150), (200, 240, 255)), "lightning": ((90, 80, 30), (255, 240, 90)),
           "life": ((40, 120, 50), (240, 110, 130)), "shadow": ((40, 20, 60), (170, 80, 220)), "earth": ((90, 70, 40), (150, 200, 90))}
# hechizo: (escuela, rango 0..4)  — de magic/Magic.Spell
SPELLS = {}
for _school, _names in {"fire": ["fireball", "fire_rain", "flame_wave", "meteor", "inferno"],
                        "ice": ["frost_bolt", "frost_nova", "blizzard", "ice_prison", "absolute_zero"],
                        "lightning": ["spark", "lightning", "chain_lightning", "storm", "wrath_of_heaven"],
                        "life": ["heal", "regeneration", "purify", "sanctuary", "rebirth"],
                        "shadow": ["drain", "shadow_wolves", "curse", "shadow_step", "eclipse"],
                        "earth": ["push", "stone_wall", "earthquake", "stone_skin", "cataclysm"]}.items():
    for _tier, _name in enumerate(_names):
        SPELLS[_name] = (_school, _tier)
# plantillas generadas (id, rango) — igual que Magic.Spell.TEMPLATES
TEMPLATES = [("dart", 0), ("touch", 0), ("shard", 0), ("pulse", 0), ("strike", 0), ("breath", 0), ("fist", 0), ("sting", 0),
             ("flash", 0), ("orb", 0), ("mark", 0), ("ward", 0), ("stride", 0), ("blessing", 0),
             ("spear", 1), ("wave", 1), ("burst", 1), ("fan", 1), ("volley", 1), ("armor", 1), ("rush", 1), ("aura", 1),
             ("whirlwind", 2), ("ray", 2), ("barrage", 2), ("aegis", 2), ("tempest", 2), ("onslaught", 2),
             ("judgment", 3), ("dominion", 3), ("avatar", 3), ("deluge", 3), ("apocalypse", 4), ("ascension", 4)]
for _school in ["fire", "ice", "lightning", "life", "shadow", "earth"]:
    for _id, _tier in TEMPLATES:
        SPELLS[f"{_school}_{_id}"] = (_school, _tier)
# borde del lomo por rango: bajo, medio, alto, rey, divino
TIER_COLORS = [(120, 100, 70), (190, 190, 200), (240, 200, 60), (170, 80, 230), (120, 250, 255)]


def gen_magic():
    """Báculos y libros de hechizo (magic/Magic)."""
    rgba = lambda c: tuple(c) + (255,)
    for name, (wood, gem) in STAFFS.items():
        out(f"item/{name}.png", item_from_art(STAFF_ART, {"O": (30, 22, 16, 255), "H": rgba(wood), "G": rgba(shade(rgba(gem), 0.6)[:3]),
                                                          "P": rgba(gem), "A": (255, 255, 255, 255)}))
    for spell, (school, tier) in SPELLS.items():
        cover, symbol = SCHOOLS[school]
        out(f"item/spell_book_{spell}.png", item_from_art(BOOK_ART, {"O": (24, 16, 12, 255), "L": rgba(cover), "A": rgba(shade(rgba(cover), 0.7)[:3]),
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
    lock = noise_tex(1401, (60, 60, 66), 10)
    for x in range(16):
        for y in range(16):
            if x % 4 == 1:
                lock.putpixel((x, y), (40, 40, 44, 255))
    for x, y in ((7, 6), (8, 6), (7, 7), (8, 7), (7, 8), (7, 9), (8, 9)):
        lock.putpixel((x, y), (230, 180, 60, 255))
    out("block/dungeon_lock.png", lock)
    exit_tex = noise_tex(1402, (90, 40, 150), 30, (220, 180, 255), 0.15)
    out("block/dungeon_exit.png", exit_tex)


def gen_elemental_dragon_gear():
    """Escamas de dragón de fuego, hielo y rayo, su armadura (objetos y capas) y los huevos (bloque)."""
    rgba = lambda c: tuple(c) + (255,)
    for i, (element, ((o, l, a, d), (metal, trim, gem, slit), (egg, spots))) in enumerate(ELEMENTAL_DRAGON_GEAR.items()):
        name = f"{element}_dragon_scale"
        pal = {"O": rgba(o), "L": rgba(l), "A": rgba(a), "D": rgba(d)}
        out(f"item/{name}.png", item_from_art(SHARD, dict(pal, G=pal["A"], P=pal["A"], H=pal["D"])))
        armor = dict(pal, H=shade(pal["O"], 1.4), G=pal["A"], P=pal["A"])
        out(f"item/{name}_helmet.png", item_from_art(shift(HELMET, 2), armor))
        out(f"item/{name}_chestplate.png", item_from_art(shift(CHESTPLATE, 3), armor))
        out(f"item/{name}_leggings.png", item_from_art(shift(LEGGINGS, 3), armor))
        out(f"item/{name}_boots.png", item_from_art(shift(BOOTS, 2), armor))
        gen_armor(name, 1100 + i * 10, metal=metal, trim=trim, gem=gem, slit=slit)
        out(f"block/{element}_dragon_egg.png", noise_tex(1200 + i, egg, 14, spots, 0.12))


def gen_weapons_tools():
    """Dagas, lanzas, guadañas, herramientas de gema e imanes."""
    rgba = lambda c: tuple(c) + (255,)
    wood = {"H": rgba((110, 75, 40)), "G": rgba((70, 60, 70)), "P": rgba((90, 80, 90))}
    for name, (o, l, a) in WEAPON_COLORS.items():
        pal = dict(wood, O=rgba(o), L=rgba(l), A=rgba(a))
        for kind, art in (("dagger", DAGGER), ("spear", SPEAR), ("scythe", SCYTHE)):
            out(f"item/{name}_{kind}.png", item_from_art(art, pal))
        if name in ("umbrite", "draconite", "resonite"):
            for kind, art in (("pickaxe", PICKAXE), ("axe", AXE), ("shovel", SHOVEL)):
                out(f"item/{name}_{kind}.png", item_from_art(art, pal))
    for name, body, tips in (("magnet", (200, 30, 30), (210, 210, 215)), ("resonite_magnet", (30, 140, 150), (90, 250, 235))):
        pal = {"O": rgba(tuple(c // 3 for c in body)), "L": rgba(body), "A": rgba(tuple(min(255, c + 70) for c in body)),
               "D": rgba(tuple(c // 2 for c in body)), "S": rgba(tips)}
        out(f"item/{name}.png", item_from_art(MAGNET, pal))


HOE = [
    "................",
    "....OOOO........",
    "...OLLAAO.......",
    "...OO..OH.......",
    "........H.......",
    ".......H........",
    "......H.........",
    ".....H..........",
    "....H...........",
    "...H............",
    "..H.............",
    "................",
    "................",
    "................",
    "................",
    "................",
]

# Menas del mundo normal: (paleta de la gema, metal, brillo, semilla).
OVERWORLD_GEMS = {
    "jade": ({"O": (10, 50, 30, 255), "L": (60, 180, 110, 255), "A": (190, 250, 210, 255), "D": (25, 110, 65, 255)}, (40, 120, 70), (170, 240, 200), 31),
    "opal": ({"O": (60, 70, 90, 255), "L": (210, 225, 240, 255), "A": (255, 200, 240, 255), "D": (120, 170, 210, 255)}, (150, 170, 195), (255, 220, 250), 32),
    "garnet": ({"O": (50, 8, 10, 255), "L": (150, 25, 30, 255), "A": (240, 110, 80, 255), "D": (90, 12, 18, 255)}, (110, 20, 25), (240, 120, 90), 33),
}


def gen_overworld_gems():
    """Jade, ópalo y granate: mena (piedra y pizarra), bloque, gema, armadura, espada y herramientas."""
    rgba = lambda c: tuple(c) + (255,)
    wood = {"H": rgba((110, 75, 40)), "G": rgba((70, 60, 70)), "P": rgba((90, 80, 90))}
    for name, (pal, metal, shine, seed) in OVERWORLD_GEMS.items():
        out(f"block/{name}_ore.png", ore_tex(seed, (125, 125, 125), (100, 100, 100), pal))
        out(f"block/deepslate_{name}_ore.png", ore_tex(seed + 50, (78, 78, 84), (58, 58, 64), pal))
        block = noise_tex(1700 + seed, metal, 10, shine, 0.08)
        for i in range(16):
            for x, y in ((i, 0), (i, 15), (0, i), (15, i)):
                block.putpixel((x, y), rgba(shade(metal, 0.6)))
        out(f"block/{name}_block.png", block)
        out(f"item/{name}.png", item_from_art(GEM, pal))
        armor = dict(pal, H=shade(pal["O"], 1.4), G=pal["A"], P=pal["A"])
        for part, art, dy in (("helmet", HELMET, 2), ("chestplate", CHESTPLATE, 3), ("leggings", LEGGINGS, 3), ("boots", BOOTS, 2)):
            out(f"item/{name}_{part}.png", item_from_art(shift(art, dy), armor))
        tools = dict(wood, O=pal["O"], L=pal["L"], A=pal["A"])
        for kind, art in (("sword", SWORD), ("pickaxe", PICKAXE), ("axe", AXE), ("shovel", SHOVEL), ("hoe", HOE)):
            out(f"item/{name}_{kind}.png", item_from_art(art, tools))
        gen_armor(name, 1100 + seed, metal=metal, trim=shine, gem=pal["A"], slit=pal["O"])


def gen_adventures():
    # Nube sólida, cristal luminoso, pozo de los deseos y núcleos del Rey Piglin y del gólem de cristal.
    out("block/cloud.png", noise_tex(1600, (236, 240, 248), 6, (255, 255, 255), 0.3))
    out("block/glow_crystal.png", crystal_tex(1601, (150, 90, 230), (250, 200, 255), 255))
    well = bricks_tex(1602, (130, 130, 136), (70, 70, 76))
    out("block/wishing_well_side.png", well)
    top = well.copy()
    for x in range(3, 13):
        for y in range(3, 13):
            top.putpixel((x, y), (40, 90, 200, 255) if (x + y) % 5 else (120, 200, 255, 255))
    for x, y in ((6, 6), (9, 8), (7, 10)):
        top.putpixel((x, y), (60, 220, 90, 255))
    out("block/wishing_well_top.png", top)
    for name, seed, base, rune, gem in (("boss_altar", 1630, (70, 64, 58), (200, 40, 40), (255, 210, 80)),
                                        ("piglin_throne", 1610, (60, 34, 30), (230, 180, 40), (255, 240, 120)),
                                        ("crystal_heart", 1620, (60, 40, 90), (200, 120, 255), (255, 220, 255)),
                                        ("castle_throne", 1640, (40, 30, 20), (240, 190, 50), (220, 30, 40)),
                                        ("arena_core", 1650, (150, 120, 80), (200, 60, 30), (250, 220, 120)),
                                        ("abyss_throne", 1651, (30, 70, 80), (20, 140, 150), (120, 255, 220)),
                                        ("dragon_matriarch_throne", 1652, (70, 30, 20), (230, 120, 30), (255, 220, 90)),
                                        ("scale_herald_throne", 1653, (90, 70, 40), (200, 40, 30), (255, 200, 60)),
                                        ("echo_guardian_throne", 1654, (20, 30, 40), (30, 180, 200), (160, 255, 255)),
                                        ("sculk_weaver_throne", 1655, (15, 25, 35), (60, 120, 200), (200, 240, 255)),
                                        ("abyssal_kraken_throne", 1656, (40, 20, 50), (140, 60, 180), (100, 255, 210))):
        side = noise_tex(seed, base, 10, tuple(c // 2 for c in base), 0.25)
        for i in range(2, 14):
            for x, y in ((i, 2), (i, 13), (2, i), (13, i)):
                side.putpixel((x, y), rune + (255,))
        for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):
            side.putpixel((x, y), gem + (255,))
        out(f"block/{name}_side.png", side)
        t = side.copy()
        for i in range(4, 12):
            t.putpixel((i, i), gem + (255,))
            t.putpixel((15 - i, i), gem + (255,))
        out(f"block/{name}_top.png", t)
    # muebles de las tiendas medievales: madera con un detalle del oficio
    for name, seed, top_color, mark in (("shop_counter", 1640, (150, 110, 60), (60, 200, 90)), ("cobbler_bench", 1641, (120, 80, 45), (90, 55, 30)),
                                        ("tailor_table", 1642, (150, 115, 70), (200, 40, 60)), ("tavern_counter", 1643, (110, 75, 40), (230, 180, 60))):
        side = planks_tex(seed, (130, 95, 55))
        for x in range(16):
            side.putpixel((x, 0), (70, 50, 30, 255))
            side.putpixel((x, 15), (70, 50, 30, 255))
        top = noise_tex(seed + 10, top_color, 8, tuple(c // 2 for c in top_color), 0.15)
        for x, y in ((6, 6), (7, 6), (8, 6), (9, 6), (6, 9), (7, 9), (8, 9), (9, 9), (6, 7), (6, 8), (9, 7), (9, 8)):
            top.putpixel((x, y), mark + (255,))
        out(f"block/{name}_side.png", side)
        out(f"block/{name}_top.png", top)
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


def crop_stage(seed, fruit, leaf, stage):
    """Tallos que crecen con la etapa; en la última, con el fruto."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    height = 4 + stage * 3
    for sx in (3, 8, 12):
        for y in range(16 - height, 16):
            img.putpixel((sx, y), jitter(rng, leaf, 14))
            if y % 3 == 0 and y < 15:
                img.putpixel((sx - 1, y), jitter(rng, shade(leaf, 1.2), 14))
                img.putpixel((min(15, sx + 1), y - 1), jitter(rng, shade(leaf, 0.85), 14))
        if stage == 3:
            blob(img, sx, 16 - height + 2, 1.6, fruit, rng, spec=False)
    return img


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


def herb_sprite(seed, leaf, flower):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for stem in (5, 8, 11):
        top = rng.randint(4, 7)
        for y in range(top, 16):
            img.putpixel((stem, y), jitter(rng, leaf, 12))
            if (y + stem) % 3 == 0:
                img.putpixel((stem + rng.choice((-1, 1)), y), jitter(rng, shade(leaf, 1.15), 12))
        if flower:
            for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 0)):
                img.putpixel((stem + dx, top + dy), flower + (255,))
    return img


def gen_farming():
    b, i = "block/", "item/"
    for n, (key, (fruit, leaf)) in enumerate(CROP_COLORS.items()):
        for stage in range(4):
            out(f"{b}{key}_stage{stage}.png", crop_stage(1700 + n * 4 + stage, fruit, leaf, stage))
        out(f"{i}{key}.png", produce_sprite(1730 + n, key, fruit, leaf))
        out(f"{i}{key}_seeds.png", seeds_sprite(1740 + n, shade(fruit, 0.7) if key != "lettuce" else (90, 70, 40)))
    out(b + "healing_herb.png", herb_sprite(1750, (60, 160, 70), (240, 80, 120)))
    out(b + "chamomile.png", herb_sprite(1751, (100, 170, 80), (250, 250, 240)))
    out(b + "aloe.png", herb_sprite(1752, (110, 170, 120), None))
    for n, (name, leaf, flower) in enumerate((("ginseng", (70, 130, 60), (220, 40, 40)), ("lavender", (110, 150, 100), (160, 110, 220)),
                                             ("mint", (70, 200, 110), None), ("echinacea", (80, 150, 70), (230, 110, 190)),
                                             ("mandrake", (50, 100, 50), (120, 60, 150)))):
        out(b + name + ".png", herb_sprite(1753 + n, leaf, flower))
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
    out(b + "maple_log.png", log_side_tex(1770, (92, 60, 40), (60, 38, 24)))
    out(b + "maple_log_top.png", log_top_tex(1771, (92, 60, 40), (200, 140, 90), (170, 110, 70)))
    out(b + "maple_planks.png", planks_tex(1772, (190, 120, 70)))
    out(b + "maple_leaves.png", leaves_tex(1773, (200, 60, 30)))
    out(b + "maple_sapling.png", cross_sprite(SAPLING, {"L": (220, 70, 30, 255), "D": (160, 40, 20, 255), "S": (92, 60, 40, 255)}))


if __name__ == "__main__":
    gen_portals()
    gen_blocks()
    gen_items()
    gen_armor()
    gen_armor("warden", 870, metal=(14, 52, 60), trim=(60, 200, 190), gem=(90, 255, 240, 255), slit=(2, 10, 14, 255))
    gen_armor("wither", 930, metal=(30, 28, 34), trim=(150, 146, 160), gem=(220, 40, 40, 255), slit=(6, 4, 6, 255))
    gen_ores()
    gen_factories()
    gen_utilities()
    gen_totems()
    gen_waystone()
    gen_gems_enchanter()
    gen_ore_apples()
    gen_weapons_tools()
    gen_armor("umbrite", 960, metal=(110, 30, 100), trim=(240, 150, 230), gem=(255, 190, 250, 255), slit=(30, 6, 28, 255))
    gen_armor("draconite", 990, metal=(150, 60, 20), trim=(255, 200, 120), gem=(255, 240, 180, 255), slit=(40, 12, 4, 255))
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
    gen_armor("resonite", 1020, metal=(20, 100, 60), trim=(150, 240, 190), gem=(210, 255, 230, 255), slit=(4, 30, 18, 255))
    gen_overworld_gems()
    gen_abyssal_dragon()
    gen_adventures()
    gen_farming()
    import gen_rigs
    gen_rigs.main()
    print("Texturas generadas en", os.path.normpath(ROOT))
