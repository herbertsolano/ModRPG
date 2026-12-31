#!/usr/bin/env python3
"""
Rehace todas las texturas (bloques en gen_blocks.py, objetos en gen_items.py, armas en weapons.py, criaturas en gen_rigs.py) y pinta aquí
la ropa de los aldeanos y el dragón abisal; `hd_finish` y las demás ayudas de criaturas también viven aquí.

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


# Gemas de las menas (una por dimensión): paleta O borde, L cuerpo, A brillo, D sombra.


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
# máquina: color del panel frontal


# Gemas encajables: paleta O borde, L cuerpo, A brillo, D sombra.


def gen_villager_clothes():
    """Ropa de los aldeanos nuevos (capa sobre el aldeano: túnica con ribete)."""
    rgba = lambda c: tuple(c) + (255,)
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


# Menas con manzana (el oro ya es vanilla): (id, color, brillo).


# pez: (contorno, cuerpo, aleta/vientre, brillo)  — de Fishing.java


# escuela: (tapa, símbolo)
# borde del lomo por rango: bajo, medio, alto, rey, divino


# Menas del mundo normal: (paleta de la gema, metal, brillo, semilla).


# ------------------------------------------------------------------------------------------- agricultura (fase 6)


if __name__ == "__main__":
    import gen_blocks
    import gen_items
    import gen_rigs
    import weapons
    gen_blocks.generate()
    gen_items.generate()
    weapons.generate()
    gen_villager_clothes()
    gen_abyssal_dragon()
    gen_rigs.main()
    print("Texturas generadas en", os.path.normpath(ROOT))
