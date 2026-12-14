"""Texturas de los cofres grandes y de los kits de mejora (storage/BigChests)."""
import os, random
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "mimod", "textures")

# material: (metal base, madera base, destello)
TIERS = {
    "copper":    ((196, 112, 74), (132, 94, 56), (240, 170, 120)),
    "iron":      ((196, 198, 204), (110, 80, 50), (245, 245, 250)),
    "gold":      ((236, 190, 58), (78, 52, 30), (255, 245, 160)),
    "diamond":   ((92, 222, 214), (196, 180, 140), (225, 255, 252)),
    "netherite": ((104, 92, 102), (44, 32, 38), (190, 160, 185)),
}


def mul(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)


def noise(c, rng, a=8):
    return tuple(max(0, min(255, v + rng.randint(-a, a))) for v in c[:3]) + (255,)


def wood(x, y, base, rng, vertical=False):
    u, v = (y, x) if vertical else (x, y)
    if v % 4 == 3:                          # junta entre tablas
        return mul(base, 0.62)
    plank = v // 4
    f = (0.92, 1.0, 0.96, 1.04)[plank % 4]
    if (u + plank * 5) % 11 == 0:           # nudo / veta
        f *= 0.85
    return noise(mul(base, f), rng, 6)


def frame(img, metal, shine, rng, band_y=None):
    """Marco de 2 px con biselado, remaches en las esquinas y una banda opcional."""
    dark, mid, light = mul(metal, 0.55), metal, mul(metal, 1.18)
    for i in range(16):
        for (x, y) in ((i, 0), (i, 15), (0, i), (15, i)):
            img.putpixel((x, y), dark)
        for (x, y) in ((i, 1), (1, i)):
            if 0 < i < 15:
                img.putpixel((x, y), noise(light, rng, 5))
        for (x, y) in ((i, 14), (14, i)):
            if 0 < i < 15:
                img.putpixel((x, y), noise(mul(mid, 0.8), rng, 5))
    if band_y is not None:
        for x in range(1, 15):
            img.putpixel((x, band_y), noise(light, rng, 5))
            img.putpixel((x, band_y + 1), noise(mul(mid, 0.75), rng, 5))
    for (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):   # remaches
        img.putpixel((x, y), shine)
        img.putpixel((x + 1 if x < 8 else x - 1, y + 1 if y < 8 else y - 1), mul(metal, 0.6))


def lock(img, metal, shine):
    dark, light = mul(metal, 0.5), mul(metal, 1.15)
    for x in range(6, 10):
        for y in range(4, 10):
            edge = x in (6, 9) or y in (4, 9)
            img.putpixel((x, y), dark if edge else light)
    img.putpixel((7, 5), shine)
    for (x, y) in ((7, 6), (8, 6), (7, 7), (7, 8)):       # ojo de la cerradura
        img.putpixel((x, y), (24, 20, 22, 255))


def save(img, path):
    full = os.path.join(ROOT, path + ".png")
    os.makedirs(os.path.dirname(full), exist_ok=True)
    img.save(full)


def chest(name, metal, wood_c, shine):
    rng = random.Random(name)
    for face in ("side", "front", "top"):
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                img.putpixel((x, y), wood(x, y, wood_c, rng, vertical=face == "top"))
        frame(img, metal, shine, rng, band_y=None if face == "top" else 5)
        if face == "front":
            lock(img, metal, shine)
        if face == "top":                       # cinchas cruzadas
            for i in range(2, 14):
                img.putpixel((7, i), noise(mul(metal, 1.05), rng, 4))
                img.putpixel((8, i), noise(mul(metal, 0.8), rng, 4))
        if name == "diamond":                   # destellos
            for (x, y) in ((4, 3), (11, 11), (12, 4)):
                img.putpixel((x, y), shine)
        save(img, f"block/{name}_chest_{face}")


def kit(name, metal, wood_c, shine):
    rng = random.Random("kit" + name)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    outline = (30, 24, 20, 255)
    for y in range(6, 15):                      # tablilla de madera con marco
        for x in range(2, 14):
            if x in (2, 13) or y in (6, 14):
                img.putpixel((x, y), outline)
            elif x in (3, 12) or y in (7, 13):
                img.putpixel((x, y), mul(metal, 1.1) if (x == 3 or y == 7) else mul(metal, 0.7))
            else:
                img.putpixel((x, y), wood(x, y, wood_c, rng))
    for (x, y) in ((4, 8), (11, 8), (4, 12), (11, 12)):
        img.putpixel((x, y), shine)
    arrow = ["...#...", "..#O#..", ".#OOO#.", "#OOOOO#", "###O###", "..#O#..", "..###.."]
    for j, row in enumerate(arrow):             # flecha de mejora
        for i, ch in enumerate(row):
            if ch == "#":
                img.putpixel((4 + i, j), outline)
            elif ch == "O":
                img.putpixel((4 + i, j), shine if j < 2 else mul(metal, 1.15 if i <= 3 else 0.85))
    save(img, f"item/chest_upgrade_{name}")


if __name__ == "__main__":
    for n, (m, w, s) in TIERS.items():
        chest(n, m, w, s + (255,))
        kit(n, m, w, s + (255,))
