#!/usr/bin/env python3
"""
Modelos propios de las criaturas ("rigs"). Cada rig genera:
  assets/mimod/rigs/<nombre>.json        -> lo lee RigDefinition/RigModel en Java
  textures/entity/<nombre>.png (+_glow)  -> pintada con las mismas UV (empaquetado automático)

Coordenadas como en los modelos de Minecraft: Y hacia abajo, el suelo en y=24, el frente mira a -Z.
Animaciones por pieza: head, leg, arm_r, arm_l, wing, tail, cape, tendril, bob, spin, jaw, crawl, hop, breathe.

Uso: python3 tools/gen_rigs.py (también lo llama gen_textures.py).
"""
import json
import math
import os
import random

from PIL import Image

from gen_textures import ROOT, _hash, _vnoise, clamp, glow_layer, hd_finish, jitter, out, paint_box, plated, shade, surface

RIG_DIR = os.path.join(ROOT, "..", "rigs")
# Jefes: su textura sale al doble de resolución con el acabado hd_finish (luz, relieve, detalle por material).
BOSS_RIGS = {"void_titan", "cyclops_king", "sculk_queen", "void_lord", "archmage", "piglin_king", "castle_emperor", "leviathan",
             "corrupted_golem", "forge_lord", "lich_king", "cherry_guardian", "frost_queen", "naga", "dusk_lich", "minotaur_king",
             "hydra", "snow_queen", "dragon_matriarch", "scale_herald", "echo_guardian", "sculk_weaver", "abyssal_kraken",
             "realm_devourer", "great_worm", "highland_troll", "sculk_horror", "crystal_golem"}
# También con ese acabado, sin ser jefes: vehículos y criaturas de las cuevas raras.
HD_RIGS = BOSS_RIGS | {"sloop", "galleon", "airship", "gyrocopter", "lodestone_brute", "toxic_crawler", "primal_stalker", "raptor"}


# ------------------------------------------------------------------------------------------- DSL

def box(x, y, z, w, h, d, mat, grow=0.0, face=None):
    return {"o": [x, y, z], "s": [w, h, d], "mat": mat, "grow": grow, "face": face}


def twin(b):
    """La caja simétrica en X con el mismo trozo de textura (ahorra sitio en modelos grandes)."""
    return dict(mirror_box(b), twin=b)


def part(name, pivot, boxes=(), children=(), anim="none", phase=0.0, rot=(0, 0, 0)):
    return {"name": name, "pivot": list(pivot), "rot": list(rot), "anim": anim, "phase": phase,
            "boxes": list(boxes), "children": list(children)}


def mirror_box(b):
    x, y, z = b["o"]
    w = b["s"][0]
    return dict(b, o=[-x - w, y, z])


def mirror(p, name=None):
    """Copia simétrica en X (pivote, cajas y giros Y/Z); intercambia _r/_l y la fase de alas/patas."""
    swap = {"arm_r": "arm_l", "arm_l": "arm_r"}
    n = p["name"]
    n = n.replace("_r", "_l") if "_r" in n else (n[:-1] + "l" if len(n) > 3 and n[-3] == "_" and n[-1] == "r" else n)
    return {"name": name or n, "pivot": [-p["pivot"][0]] + p["pivot"][1:],
            "rot": [p["rot"][0], -p["rot"][1], -p["rot"][2]], "anim": swap.get(p["anim"], p["anim"]),
            "phase": 1.0 - p["phase"] if p["anim"] in ("wing", "leg", "crawl", "dragon_wing", "dragon_tip") else p["phase"],
            "boxes": [mirror_box(b) for b in p["boxes"]],
            "children": [mirror(c) for c in p["children"]]}


def walk(parts):
    for p in parts:
        yield p
        yield from walk(p["children"])


def pack(boxes):
    """Empaquetado por estantes: devuelve el tamaño de textura y asigna uv a cada caja."""
    items = sorted(boxes, key=lambda b: -(b["s"][1] + b["s"][2]))
    for W, H in [(64, 32), (64, 64), (128, 64), (128, 128), (256, 128), (256, 256)]:
        x = y = shelf = 0
        ok = True
        for b in items:
            w, h, d = b["s"]
            fw, fh = 2 * (w + d), h + d
            if x + fw > W:
                x, y, shelf = 0, y + shelf, 0
            if fw > W or y + fh > H:
                ok = False
                break
            b["uv"] = [x, y]
            x += fw
            shelf = max(shelf, fh)
        if ok:
            return W, H
    raise ValueError("Textura demasiado grande")


# ------------------------------------------------------------------------------------------- pinturas

def kind(name, make):
    """Marca un material para el acabado de jefe: metal, fur, cloth, scales, bone (sin marca = generic)."""
    make.kind = name
    return make


def solid(base, amount=10, border=0.75):
    return lambda rng: surface(rng, base, amount, border)


def plates(base, tw=4, th=3, vein=None, chance=0.0):
    return kind("metal", lambda rng: plated(rng, base, tw, th, vein=vein, vein_chance=chance, vein_seed=rng.random() * 9))


def glow(color):
    make = lambda rng: (lambda f, x, y, fw, fh: color)
    make.glow = True
    return make


LIGHT = {"top": 1.12, "bottom": 0.7, "front": 1.0, "back": 0.9, "left": 0.92, "right": 0.92}


def lit(fn):
    """Luz de arriba: tapa clara, base oscura, costados más oscuros y degradado vertical (con sombra al pie de cada cara)."""
    def g(f, x, y, fw, fh):
        c = fn(f, x, y, fw, fh)
        if c is None or (len(c) == 4 and c[3] == 0):
            return c
        k = LIGHT[f]
        if f not in ("top", "bottom"):
            k *= 1.06 - 0.2 * y / max(1, fh - 1)
            if y == fh - 1 and fh > 2:
                k *= 0.85
        return shade(c, k)
    return g


def belly(base, under, dark=0.8):
    """Pelaje con vientre claro: la base y la mitad baja de los costados más claras."""
    def make(rng):
        top = fur(base, dark)(rng)
        def fn(f, x, y, fw, fh):
            if f == "bottom" or (f in ("left", "right") and y > fh * 0.6):
                return jitter(rng, under, 10)
            return top(f, x, y, fw, fh)
        return fn
    return kind("fur", make)


def scales(base, line):
    """Escamas en filas desplazadas (patas de ave, reptiles)."""
    def make(rng):
        def fn(f, x, y, fw, fh):
            if y % 2 == 1 and (x + y // 2) % 2 == 0:
                return jitter(rng, line, 6)
            return jitter(rng, base, 8)
        return fn
    return kind("scales", make)


def cloth(base, fold=0.82, every=3):
    """Tela con pliegues verticales y costuras en los bordes."""
    def make(rng):
        def fn(f, x, y, fw, fh):
            c = jitter(rng, base, 6)
            if f in ("front", "back", "left", "right") and x % every == every - 1:
                c = shade(c, fold)
            if y == 0:
                c = shade(c, 0.75)
            return c
        return fn
    return kind("cloth", make)


def fur(base, dark=0.8):
    def make(rng):
        def fn(f, x, y, fw, fh):
            c = jitter(rng, base, 12)
            if (x * 7 + y // 2 * 3) % 5 == 0:
                c = shade(c, dark)
            return shade(c, 0.8) if f == "bottom" else c
        return fn
    return kind("fur", make)


def spotted(base, spot, chance):
    def make(rng):
        def fn(f, x, y, fw, fh):
            if rng.random() < chance:
                return spot
            c = jitter(rng, base, 8)
            return shade(c, 0.7) if x in (0, fw - 1) or y in (0, fh - 1) else c
        return fn
    return make


def ribs(bone, gap):
    def make(rng):
        def fn(f, x, y, fw, fh):
            if f in ("front", "back", "left", "right") and y % 3 == 2 and 0 < x < fw - 1:
                return jitter(rng, gap, 4)
            return jitter(rng, bone, 10)
        return fn
    return kind("bone", make)


def stripes(a, b, every=3):
    def make(rng):
        return lambda f, x, y, fw, fh: jitter(rng, a if (y // every) % 2 == 0 else b, 8)
    return kind("fur", make)


def gradient(top, bottom, trim=None):
    def make(rng):
        def fn(f, x, y, fw, fh):
            if trim and x in (0, fw - 1):
                return trim
            t = y / max(1, fh - 1)
            return jitter(rng, tuple(clamp(top[i] + (bottom[i] - top[i]) * t) for i in range(3)) + (255,), 8)
        return fn
    return kind("cloth", make)


def planking(base, h=3, stripe=None):
    """Tablazón: tablas a lo largo de la cara con juntas, clavos y tono propio. stripe: {fila: color} en los costados."""
    def make(rng):
        seed = rng.randrange(9999)
        def fn(f, x, y, fw, fh):
            a, b = (x, y) if fw >= fh else (y, x)
            row, at = b // h, (a + b // h * 7) % 16
            if stripe and f in ("left", "right") and y in stripe:
                return jitter(rng, stripe[y], 5)
            c = shade(jitter(rng, base, 5), 0.86 + 0.28 * _hash(row, (a + row * 7) // 16, seed))
            if min(fw, fh) > h and b % h == h - 1:
                return shade(c, 0.6)
            if max(fw, fh) > 12 and at == 0:
                return shade(c, 0.66)
            return shade(c, 0.55 if max(fw, fh) > 12 and at in (2, 14) and b % h == h // 2 else 0.94 + 0.12 * _hash(a // 4, b, seed))
        return fn
    return kind("wood", make)


def wicker(base):
    """Mimbre: varas verticales y mimbres que pasan por delante y por detrás."""
    def make(rng):
        def fn(f, x, y, fw, fh):
            c = jitter(rng, base, 7)
            return shade(c, 0.62) if x % 4 == 3 else shade(c, 1.14 if (x // 4 + y) % 2 else 0.84)
        return fn
    return kind("wood", make)


def canvas(base, stripe=None):
    """Lona: paños cosidos, arrugas suaves, dobladillo y, si hay stripe, una franja de ese color abajo."""
    def make(rng):
        seed = rng.randrange(9999)
        def fn(f, x, y, fw, fh):
            c = jitter(rng, stripe if stripe and fh > 8 and fh - 7 <= y < fh - 3 else base, 3)
            c = shade(c, 0.9 + 0.2 * _vnoise(x / 6, y / 2.5, seed))
            if fw > 8 and (x % 8 == 0 or x == fw - 1):
                c = shade(c, 0.84)
            return shade(c, 0.86) if fh > 8 and y % 9 == 8 else c
        return fn
    return kind("canvas", make)


def gores(a, b, front):
    """Gajos del globo: franjas que casan entre cajas (todas centradas en z=0), con costuras y una red de cuerda."""
    def make(rng):
        def fn(f, x, y, fw, fh):
            if f in ("front", "back"):
                return shade(jitter(rng, front, 4), 0.8 if x in (0, fw - 1) or y in (0, fh - 1) else 1)
            z, n = (y, fh) if f in ("top", "bottom") else (x, fw)
            t = int(abs(2 * z - (n - 1)) / 2 + 3)
            c = jitter(rng, b if t // 6 % 2 else a, 4)
            return shade(c, 0.74) if t % 6 == 0 else c
        return fn
    return kind("canvas", make)


def rope(color, pattern):
    """Cuerdas sobre un plano: solo se pintan los píxeles donde pattern(x, y, ancho, alto) es cierto; el resto, transparente."""
    return lambda rng: lambda f, x, y, fw, fh: shade(jitter(rng, color, 6), 0.8 if y % 2 else 1.05) if pattern(x, y, fw, fh) else None


def riveted(base, stripe=None, step=4):
    """Chapa con remaches junto a los bordes; stripe: {fila: color} en los costados."""
    def make(rng):
        def fn(f, x, y, fw, fh):
            c = jitter(rng, stripe[y] if stripe and f in ("left", "right") and y in stripe else base, 5)
            border = min(x, y, fw - 1 - x, fh - 1 - y)
            if min(fw, fh) > 4 and border == 1 and (x + y) % step == 0:
                return shade(c, 1.45)
            if fw > 14 and x % 11 == 10 or fh > 14 and y % 11 == 10:
                return shade(c, 0.62)
            return shade(c, 0.8) if border == 0 and min(fw, fh) > 2 else c
        return fn
    return kind("metal", make)


def rocky(base, vein=None, chance=0.6):
    """Roca: manchas en cinco tonos, grietas y, donde toca, vetas de otro color."""
    def make(rng):
        seed = rng.randrange(9999)
        def fn(f, x, y, fw, fh):
            s = seed + len(f)
            crack = abs(_vnoise(x / 3.2, y / 3.2, s + 5) - 0.5)
            if crack < 0.05:
                return vein if vein and _vnoise(x / 5, y / 5, s + 9) > chance else shade(jitter(rng, base, 4), 0.55)
            return shade(jitter(rng, base, 5), (0.78, 0.9, 1.0, 1.12, 1.28)[int(4.99 * _vnoise(x / 2.4, y / 1.6, s))])
        return fn
    return kind("bone", make)


def hide(back, flank, under, stripe=None, texture="scales", every=4):
    """Piel de animal: lomo oscuro, costado, vientre claro y rayas que bajan desde el lomo."""
    def make(rng):
        seed = rng.randrange(9999)
        def fn(f, x, y, fw, fh):
            along = y if f in ("top", "bottom") else x if f == "left" else fw - 1 - x
            t = 0 if f == "top" else 1 if f == "bottom" else y / max(1, fh - 1)
            c = tuple(int(v) for v in (mix(back, flank, t / 0.45) if t < 0.45 else mix(flank, under, (t - 0.45) / 0.55) if t > 0.7 else flank)[:3])
            wave = along + round(1.1 * math.sin((x if f == "top" else y) * 0.8 + seed))
            if stripe and f in ("top", "left", "right") and wave % every == 0 and t < 0.45 + 0.3 * _hash(wave, 1, seed):
                c = stripe
            c = jitter(rng, c, 6)
            return shade(c, 0.86) if (x + y // 2) % 2 == 0 and texture == "scales" and y % 2 else c
        return fn
    return kind(texture, make)


def paint_face(img, b, legend):
    """Dibujo centrado en la cara frontal de la caja (las letras que no están en la leyenda no se pintan)."""
    rows = b["face"]
    u, v = b["uv"]
    w, h, d = b["s"]
    ox = u + d + (w - len(rows[0])) // 2
    oy = v + d + (h - len(rows)) // 2
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in legend:
                img.putpixel((ox + x, oy + y), legend[ch])
                if b.get("both"):
                    img.putpixel((ox + x + w + d, oy + y), legend[ch])


# ------------------------------------------------------------------------------------------- salida

def build(name, parts, mats, glow_colors=(), legend=None, scale=1.0, shadow=0.5,
          held_items=False, follow_pitch=False, slime_size=False, seed=1, variants=None, lighting=False):
    """variants: {sufijo: (materiales, leyenda)} -> texturas extra entity/<nombre>_<sufijo>.png con las mismas UV."""
    every = [b for p in walk(parts) for b in p["boxes"]]
    boxes = [b for b in every if "twin" not in b]
    W, H = pack(boxes)
    for b in every:
        if "twin" in b:
            b["uv"] = b["twin"]["uv"]

    boss = name in HD_RIGS

    def paint(materials, faces):
        rng = random.Random(seed)
        image = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        for b in boxes:
            w, h, d = b["s"]
            fn = materials[b["mat"]](rng)
            if lighting and not boss and not getattr(materials[b["mat"]], "glow", False):
                fn = lit(fn)
            paint_box(image, b["uv"][0], b["uv"][1], w, h, d, fn)
            if b["face"]:
                paint_face(image, b, faces or {})
        if boss:
            glowing = [b for b in boxes if getattr(materials[b["mat"]], "glow", False)]
            keep = list(glow_colors) + [materials[b["mat"]](None)("front", 0, 0, 1, 1) for b in glowing]
            image = hd_finish(image, [(*b["uv"], *b["s"], None if b in glowing else getattr(materials[b["mat"]], "kind", "generic"))
                                      for b in boxes], keep, seed=seed)
            if W * H > 128 * 128:        # las grandes, a 255 colores: no se nota y ocupan la tercera parte
                alpha = image.getchannel("A")
                image = Image.composite(image.convert("RGB").quantize(255).convert("RGB"), Image.new("RGB", image.size), alpha.point(lambda a: 255 if a else 0)).convert("RGBA")
                image.putalpha(alpha)
        return image
    img = paint(mats, legend)
    out(f"entity/{name}.png", img)
    for suffix, (variant_mats, variant_legend) in (variants or {}).items():
        skin = paint(variant_mats, variant_legend)
        if skin.tobytes() != img.tobytes():         # la que es igual que la de base no se repite
            out(f"entity/{name}_{suffix}.png", skin)
    if glow_colors:
        out(f"entity/{name}_glow.png", glow_layer(img, list(glow_colors)))

    def strip(p):
        return {"name": p["name"], "pivot": p["pivot"], "rot": p["rot"], "anim": p["anim"], "phase": p["phase"],
                "boxes": [{"o": b["o"], "s": b["s"], "uv": b["uv"], "grow": b["grow"]} for b in p["boxes"]],
                "children": [strip(c) for c in p["children"]]}
    os.makedirs(RIG_DIR, exist_ok=True)
    with open(os.path.join(RIG_DIR, name + ".json"), "w") as f:
        json.dump({"texture": [W, H], "scale": scale, "shadow": shadow, "glow": bool(glow_colors),
                   "held_items": held_items, "follow_pitch": follow_pitch, "slime_size": slime_size,
                   "parts": [strip(p) for p in parts]}, f, separators=(",", ":"))


def legs(y, length, w=4, mat="leg", x=1.9):
    r = part("leg_r", (-x, y, 0), [box(-w / 2, 0, -w / 2, w, length, w, mat)], anim="leg", phase=0)
    return [r, mirror(r)]


def arms(pivot_x, pivot_y, length, mat, w=4, extra_r=()):
    r = part("arm_r", (-pivot_x, pivot_y, 0), [box(-w + 1, -2, -w / 2, w, length, w, mat)] + list(extra_r), anim="arm_r")
    return [r, mirror(r)]


# ------------------------------------------------------------------------------------------- Tierras del Vacío

VOID_GLOW = (200, 90, 255, 255)
CYAN_GLOW = (110, 235, 250, 255)
EYES = ["........", "........", "........", ".EE..EE.", "........"]


def dragon_knight():
    metal, trim = (40, 18, 64), (190, 150, 60)
    visor = ["........", "........", "........", ".EEEEEE.", "........", "........"]
    horn = part("horn_r", (-4, -6, -1), [box(-1, -5, -1, 2, 5, 2, "horn"), box(-0.5, -8, -0.5, 1, 3, 1, "horn")], rot=(-15, 0, -30))
    head = part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "metal", face=visor), box(-0.5, -11, -4, 1, 3, 9, "trim")],
                [horn, mirror(horn)], anim="head")
    body = part("body", (0, 0, 0), [box(-4, 0, -2, 8, 12, 4, "metal"), box(-3, 1, -3, 6, 6, 1, "trim"),
                                     box(-4.5, 10, -2.5, 9, 2, 5, "leather"), box(-4.5, 12, -2.5, 9, 3, 5, "metal")])
    cape = part("cape", (0, 0, 2.5), [box(-4.5, 0, 0, 9, 19, 1, "cape")], anim="cape")
    pauldron = box(-4, -3.5, -3, 5, 4, 6, "trim")
    return build("dragon_knight", [head, body, cape] + arms(5, 2, 12, "metal", extra_r=[pauldron]) + legs(12, 12, mat="metal"),
                 {"metal": plates(metal, 4, 3, VOID_GLOW, 0.15), "trim": solid(trim, 14), "horn": solid((30, 20, 24), 8),
                  "leather": solid((60, 30, 20)), "cape": gradient((120, 20, 30), (50, 8, 20), (190, 150, 60, 255))},
                 [VOID_GLOW], {"E": VOID_GLOW}, scale=1.2, held_items=True, seed=11)


def castle_emperor():
    gold, dark = (240, 190, 50), (30, 22, 14)
    visor = ["........", "........", "........", ".EEEEEE.", "........", "........"]
    spike = part("spike_r", (-3, -8, 0), [box(-0.5, -3, -0.5, 1, 3, 1, "crown")])
    crown = part("crown", (0, 0, 0), [box(-4.5, -10, -4.5, 9, 2, 9, "crown")], [spike, mirror(spike),
                 part("spike_c", (0, -8, -4), [box(-0.5, -4, -0.5, 1, 4, 1, "gem")])])
    head = part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "metal", face=visor)], [crown], anim="head")
    body = part("body", (0, 0, 0), [box(-4, 0, -2, 8, 12, 4, "metal"), box(-3, 1, -3, 6, 6, 1, "crown"),
                                     box(-4.5, 10, -2.5, 9, 2, 5, "crown"), box(-4.5, 12, -2.5, 9, 3, 5, "metal")])
    cape = part("cape", (0, 0, 2.5), [box(-5, 0, 0, 10, 20, 1, "cape")], anim="cape")
    pauldron = box(-4, -3.5, -3, 5, 4, 6, "crown")
    return build("castle_emperor", [head, body, cape] + arms(5, 2, 12, "metal", extra_r=[pauldron]) + legs(12, 12, mat="metal"),
                 {"metal": plates(dark, 4, 3, (255, 200, 60, 255), 0.15), "crown": solid(gold, 14), "gem": solid((220, 30, 40), 6),
                  "cape": gradient((150, 20, 30), (60, 8, 16), (240, 190, 50, 255))},
                 [(255, 200, 60, 255)], {"E": (255, 200, 60, 255)}, scale=1.2, held_items=True, seed=71)


def void_sorcerer(name="void_sorcerer", scale=1.0, robe=(34, 16, 52), trim=(200, 160, 255)):
    skin = (120, 100, 140)
    face = ["........", "........", "........", "........", ".EE..EE.", "........", "........"]
    shard = lambda x, z: box(x, -2, z, 1, 3, 1, "glow")
    crown = part("crown", (0, -12, 0), [shard(-0.5, -6), shard(5, -0.5), shard(-6, -0.5), shard(-0.5, 5)], anim="spin")
    head = part("head", (0, 0, 0), [box(-4, -10, -4, 8, 10, 8, "skin", face=face), box(-1, -3, -6, 2, 4, 2, "skin"),
                                     box(-4.5, -11, -4.5, 9, 3, 9, "hood"), box(-4.5, -8, 1.5, 9, 8, 3, "hood")], [crown], anim="head")
    body = part("body", (0, 0, 0), [box(-4, 0, -3, 8, 12, 6, "robe"), box(-4.5, 12, -3.5, 9, 12, 7, "robe")])
    orbs = part("orbs", (0, 8, 0), [box(-10, -1, -1, 2, 2, 2, "glow"), box(8, -1, -1, 2, 2, 2, "glow"), box(-1, -1, 8, 2, 2, 2, "glow")],
                anim="spin", phase=0.4)
    cuff = box(-2.5, 7, -2.5, 5, 3, 5, "trimrobe")
    return build(name, [head, body, orbs] + arms(5, 2, 12, "robe", extra_r=[cuff]),
                 {"skin": solid(skin), "hood": solid((24, 10, 38), 8), "robe": gradient(robe, (14, 6, 22), trim + (255,)),
                  "trimrobe": solid(trim, 10), "glow": glow(VOID_GLOW)},
                 [VOID_GLOW, trim + (255,)], {"E": VOID_GLOW}, scale=scale, shadow=scale * 0.5, seed=12)


def void_wyvern():
    eyes = [".....", "E...E", "....."]
    horn = box(-2.5, -4, -1, 1, 3, 1, "horn")
    head = part("head", (0, 0, -4), [box(-2.5, -2, -5, 5, 4, 5, "scale", face=eyes), box(-2, 1, -5, 4, 1, 4, "belly"),
                                      horn, mirror_box(horn)], anim="head")
    neck = part("neck", (0, 19, -6), [box(-1.5, -1.5, -4, 3, 3, 4, "scale")], [head])
    tip = part("tip_r", (-12, 0, 0), [box(-10, -0.5, -2, 10, 1, 7, "membrane")], anim="wing")
    wing = part("wing_r", (-3, 18.5, -2), [box(-12, -0.5, -3, 12, 1, 9, "membrane"), box(-12, -1, -3.5, 12, 2, 1, "scale")], [tip], anim="wing")
    tail2 = part("tail2", (0, 0, 7), [box(-1, -0.5, 0, 2, 1, 6, "scale"), box(-2.5, -0.5, 4, 5, 1, 3, "membrane")], anim="tail", phase=0.5)
    tail = part("tail", (0, 20, 6), [box(-1.5, -1, 0, 3, 2, 7, "scale")], [tail2], anim="tail")
    body = part("body", (0, 20, 0), [box(-3, -2, -6, 6, 4, 12, "scale"), box(-1, -3, -4, 2, 1, 8, "spine")])
    return build("void_wyvern", [body, neck, wing, mirror(wing), tail],
                 {"scale": plates((40, 18, 70), 3, 2, VOID_GLOW, 0.1), "belly": solid((90, 60, 120)),
                  "membrane": gradient((90, 40, 150), (40, 10, 70)), "horn": solid((220, 210, 230), 6), "spine": glow(VOID_GLOW)},
                 [VOID_GLOW], {"E": CYAN_GLOW}, shadow=0.6, follow_pitch=True, seed=13)


def void_titan():
    plate, crystal = (44, 36, 60), (190, 90, 255, 255)
    eyes = ["..............", "..EE......EE..", "..EE......EE..", ".............."]
    spike = lambda x, y, z, h: box(x, y, z, 2, h, 2, "crystal")
    body = part("body", (0, 9, 2), [box(-8, -7, -12, 16, 14, 24, "plate"), spike(-1, -12, -8, 5), spike(-1, -13, -2, 6),
                                     spike(-1, -11, 4, 4), spike(-6, -10, -4, 3), spike(4, -10, 0, 3)])
    jaw = part("jaw", (0, 3, -2), [box(-6, 0, -9, 12, 3, 9, "plate"), box(-5, -1, -9, 1, 1, 1, "bone"), box(4, -1, -9, 1, 1, 1, "bone")], anim="jaw")
    head = part("head", (0, 0, -6), [box(-7, -6, -10, 14, 9, 10, "plate", face=eyes), spike(-9, -10, -4, 6), spike(7, -10, -4, 6)], [jaw], anim="head")
    neck = part("neck", (0, 6, -10), [box(-5, -5, -6, 10, 9, 6, "plate")], [head])
    leg = lambda n, x, z, ph: part(n, (x, 14, z), [box(-3, 0, -3, 6, 10, 6, "plate"), box(-3.5, 7, -3.5, 7, 3, 7, "bone")], anim="leg", phase=ph)
    return build("void_titan", [body, neck, leg("leg_fr", -5, -6, 0), leg("leg_fl", 5, -6, 1), leg("leg_br", -5, 10, 1), leg("leg_bl", 5, 10, 0)],
                 {"plate": plates(plate, 4, 3, (255, 70, 220, 255), 0.18), "crystal": glow(crystal), "bone": solid((150, 140, 160))},
                 [crystal, (255, 70, 220, 255), CYAN_GLOW], {"E": CYAN_GLOW}, shadow=1.2, seed=14)


def void_watcher():
    eye = ["..WWWW..", ".WIIIIW.", ".WIPPIW.", "..WWWW.."]
    spike = lambda x: box(x, -11, -1, 1, 3, 1, "trim")
    head = part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "plate", face=eye), spike(-3), spike(-0.5), spike(2)], anim="head")
    body = part("body", (0, 0, 0), [box(-4, 0, -2, 8, 10, 4, "plate"), box(-1, 2, -3, 2, 2, 1, "glow")])
    skirt2 = part("skirt2", (0, 4, 0), [box(-2, 0, -1, 4, 4, 2, "plate")], anim="tendril", phase=0.5)
    skirt = part("skirt", (0, 10, 0), [box(-3, 0, -1.5, 6, 4, 3, "plate")], [skirt2], anim="tendril")
    pad = part("pad_r", (-7, -1, 0), [box(-2, -1, -3, 4, 3, 6, "trim")], anim="bob", phase=0.5)
    core = part("core", (0, 2, 0), [], [head, body, skirt, pad, mirror(pad)] + arms(5, 2, 10, "plate"), anim="bob")
    return build("void_watcher", [core],
                 {"plate": plates((58, 30, 96), 4, 3, (110, 230, 250, 255), 0.2), "trim": solid((196, 172, 236), 8), "glow": glow(CYAN_GLOW)},
                 [CYAN_GLOW, (255, 80, 200, 255)], {"W": (235, 230, 245, 255), "I": (255, 80, 200, 255), "P": (10, 4, 14, 255)}, seed=15)


def ranger(name, robe, hood, trim, eye, crystal=None, seed=16):
    face = ["........", "........", "........", "........", ".EE..EE.", "........", "........"]
    extra_head = [box(-1.5, -14, -1, 3, 4, 2, "crystal"), box(-4, -12, 0, 2, 3, 2, "crystal")] if crystal else [box(-1, -13, 1, 2, 3, 3, "hood")]
    head = part("head", (0, 0, 0), [box(-4, -10, -4, 8, 10, 8, "skin", face=face), box(-4.5, -11, -4.5, 9, 4, 9, "hood"),
                                     box(-4, -4, -5, 8, 4, 1, "mask")] + extra_head, anim="head")
    quiver = part("quiver", (0, 1, 3), [box(-1.5, -2, 0, 3, 10, 3, "leather"), box(-1, -5, 0.5, 2, 3, 2, "feather")], rot=(0, 0, 25))
    cape = part("cape", (0, 0, 3), [box(-4, 0, 0, 8, 13, 1, "robe")], anim="cape")
    body = part("body", (0, 0, 0), [box(-4, 0, -3, 8, 12, 6, "robe"), box(-4.5, 9, -3.5, 9, 2, 7, "leather")]
                + ([box(-6, -3, -1, 2, 4, 2, "crystal"), box(4, -4, -1, 2, 5, 2, "crystal")] if crystal else []), [quiver, cape])
    bracer = box(-2.5, 6, -2.5, 5, 4, 5, "leather")
    mats = {"skin": solid((90, 80, 100)), "hood": solid(hood, 8), "mask": solid(shade(hood, 0.6), 6), "robe": gradient(robe, shade(robe, 0.5), trim),
            "leather": solid((70, 46, 30)), "feather": solid((230, 230, 230), 6), "leg": solid(shade(robe, 0.7))}
    glows = [eye]
    if crystal:
        mats["crystal"] = glow(crystal)
        glows.append(crystal)
    return build(name, [head, body] + arms(5, 2, 12, "robe", extra_r=[bracer]) + legs(12, 12), mats, glows, {"E": eye},
                 held_items=True, seed=seed)


# ------------------------------------------------------------------------------------------- minas

def lost_miner():
    face = ["........", "........", "........", "........", ".EE..EE.", "........", "........", "........"]
    head = part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "skin", face=face), box(-4.5, -9, -4.5, 9, 4, 9, "helmet"),
                                     box(-1.5, -8, -5.5, 3, 2, 1, "lamp"), box(-3, -3, -4.5, 6, 4, 1, "beard")], anim="head")
    pack_ = part("pack", (0, 1, 2), [box(-3.5, 0, 0, 7, 8, 3, "leather"), box(-4.5, -1, 0.5, 9, 2, 2, "roll")])
    body = part("body", (0, 0, 0), [box(-4, 0, -2, 8, 12, 4, "shirt"), box(-3, 0, -2.5, 1, 9, 1, "leather"), box(2, 0, -2.5, 1, 9, 1, "leather")], [pack_])
    return build("lost_miner", [head, body] + arms(5, 2, 12, "shirt") + legs(12, 12, mat="pants"),
                 {"skin": solid((96, 120, 84)), "helmet": solid((200, 160, 40), 12), "lamp": glow((255, 230, 140, 255)),
                  "beard": fur((90, 70, 60)), "leather": solid((80, 52, 30)), "roll": stripes((140, 40, 40), (110, 30, 30), 1),
                  "shirt": stripes((60, 80, 120), (50, 66, 100), 2), "pants": solid((70, 60, 50))},
                 [(255, 230, 140, 255)], {"E": (230, 60, 40, 255)}, held_items=True, seed=21)


def mine_weaver():
    eyes = ["........", ".E.EE.E.", "..E..E..", "........"]
    fang = box(-2, 2, -7, 1, 3, 1, "fang")
    head = part("head", (0, 0, -3), [box(-4, -4, -6, 8, 7, 6, "chitin", face=eyes), fang, mirror_box(fang)], anim="head")
    thorax = part("thorax", (0, 16, 0), [box(-3, -3, -3, 6, 6, 6, "chitin")], [head])
    abdomen = part("abdomen", (0, 15, 3), [box(-5, -4, 0, 10, 8, 12, "pattern"), box(-1, -1, 12, 2, 2, 1, "chitin")], anim="breathe")
    leg_parts = []
    for i, (z, yaw) in enumerate([(-2, 40), (-0.7, 15), (0.7, -15), (2, -40)]):
        knee = part(f"knee{i}_r", (-10, 0, 0), [box(-12, -1, -1, 12, 2, 2, "leg")], rot=(0, 0, -75))
        r = part(f"leg{i}_r", (-3, 17, z), [box(-10, -1, -1, 10, 2, 2, "leg")], [knee], anim="crawl", phase=i % 2, rot=(0, yaw, 20))
        leg_parts += [r, mirror(r)]
    return build("mine_weaver", [thorax, abdomen] + leg_parts,
                 {"chitin": solid((54, 50, 48), 8), "pattern": spotted((70, 64, 60), (220, 220, 220, 255), 0.06),
                  "fang": solid((230, 230, 210)), "leg": stripes((50, 46, 44), (90, 84, 80), 2)},
                 [(255, 60, 40, 255)], {"E": (255, 60, 40, 255)}, shadow=0.9, seed=22)


def shaft_wraith():
    face = ["........", "........", "........", "..E..E..", "........"]
    head = part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "cloak", face=face), box(-1, -10, -1, 2, 3, 5, "cloak")], anim="head")
    t3 = part("t3", (0, 6, 0), [box(-1, 0, -0.5, 2, 5, 1, "cloak")], anim="tendril", phase=0.8)
    t2 = part("t2", (0, 6, 0), [box(-2, 0, -1, 4, 6, 2, "cloak")], [t3], anim="tendril", phase=0.4)
    tail = part("tail", (0, 10, 0), [box(-3, 0, -1.5, 6, 6, 3, "cloak")], [t2], anim="tendril")
    body = part("body", (0, 0, 0), [box(-4, 0, -2, 8, 10, 4, "cloak"), box(-4.5, 2, -2.5, 9, 1, 5, "chain")])
    claw = box(-2, 9, -2, 3, 3, 1, "bone")
    core = part("core", (0, -6, 0), [], [head, body, tail] + arms(5, 2, 10, "cloak", w=3, extra_r=[claw]), anim="bob")
    return build("shaft_wraith", [core],
                 {"cloak": gradient((160, 180, 190), (60, 76, 84)), "chain": stripes((120, 120, 130), (70, 70, 80), 1),
                  "bone": solid((220, 220, 210))},
                 [(120, 220, 255, 255)], {"E": (120, 220, 255, 255)}, scale=0.45, shadow=0.3, seed=23)


def ore_slime():
    face = ["........", ".EE..EE.", ".EE..EE.", "........", "..MMMM..", "........"]
    ore = lambda x, y, z, m: box(x, y, z, 3, 3, 3, m)
    body = part("body", (0, 20, 0), [box(-4, -4, -4, 8, 8, 8, "goo", face=face), ore(2, -5, -2, "iron"), ore(-5, -2, 0, "gold"),
                                     ore(-1, -6, 1, "copper"), ore(3, -1, 2, "iron")], anim="breathe")
    return build("ore_slime", [body],
                 {"goo": spotted((110, 110, 112), (150, 150, 152, 255), 0.15), "iron": spotted((216, 175, 147), (130, 100, 80, 255), 0.3),
                  "gold": spotted((250, 210, 70), (180, 130, 30, 255), 0.3), "copper": spotted((200, 110, 70), (90, 160, 140, 255), 0.3)},
                 legend={"E": (30, 30, 30, 255), "M": (60, 60, 60, 255)}, shadow=0.25, slime_size=True, seed=24)


# ------------------------------------------------------------------------------------------- fauna

def void_bison():
    face = ["........", "........", ".E....E.", "........"]
    horn = part("horn_r", (-4, -2, -4), [box(-3, -1, -1, 3, 2, 2, "horn"), box(-3, -4, -1, 2, 3, 2, "horn")])
    head = part("head", (0, 9, -9), [box(-4, -3, -7, 8, 8, 7, "fur", face=face), box(-2.5, 2, -8, 5, 3, 2, "muzzle"),
                                      box(-2, 5, -6, 4, 4, 2, "mane")], [horn, mirror(horn)], anim="head")
    body = part("body", (0, 12, 0), [box(-6, -5, -8, 12, 10, 17, "fur"), box(-5, -9, -7, 10, 5, 8, "mane")])
    tail = part("tail", (0, 9, 9), [box(-0.5, 0, 0, 1, 8, 1, "fur"), box(-1, 7, -0.5, 2, 3, 2, "mane")], anim="tail")
    leg = lambda n, x, z, ph: part(n, (x, 17, z), [box(-2, 0, -2, 4, 7, 4, "leg")], anim="leg", phase=ph)
    return build("void_bison", [head, body, tail, leg("leg_fr", -3.5, -5, 0), leg("leg_fl", 3.5, -5, 1), leg("leg_br", -3.5, 6, 1), leg("leg_bl", 3.5, 6, 0)],
                 {"fur": fur((44, 36, 92)), "mane": fur((120, 100, 200), 0.7), "muzzle": solid((30, 24, 50)),
                  "horn": solid((230, 220, 245), 6), "leg": solid((36, 30, 70))},
                 legend={"E": CYAN_GLOW}, glow_colors=[CYAN_GLOW], shadow=0.7, seed=31)


def ash_fowl():
    face = ["....", "E..E", "...."]
    head = part("head", (0, -4, 0), [box(-2, -4, -3, 4, 4, 4, "feather", face=face), box(-1, -2, -5, 2, 2, 2, "beak"),
                                      box(-0.5, -7, -2.5, 1, 3, 4, "ember"), box(-0.5, 0, -3, 1, 2, 1, "ember")], anim="head")
    neck = part("neck", (0, 16, -3), [box(-1.5, -4, -1.5, 3, 4, 3, "feather")], [head])
    body = part("body", (0, 18, 0), [box(-3, -3, -4, 6, 5, 8, "feather")])
    wing = part("wing_r", (-3, 16, 0), [box(-1, 0, -3, 1, 4, 6, "dark")], anim="wing")
    tailfan = part("tailfan", (0, 16, 4), [box(-3, -5, 0, 6, 6, 1, "ember")], anim="tail", rot=(-30, 0, 0))
    leg = part("leg_r", (-1.5, 20, 0), [box(-0.5, 0, -0.5, 1, 4, 1, "beak"), box(-1, 3, -2, 2, 1, 2, "beak")], anim="leg")
    return build("ash_fowl", [body, neck, wing, mirror(wing), tailfan, leg, mirror(leg)],
                 {"feather": fur((120, 112, 112)), "dark": fur((70, 64, 64)), "beak": solid((230, 140, 40)),
                  "ember": glow((255, 120, 40, 255))},
                 [(255, 120, 40, 255)], {"E": (20, 20, 20, 255)}, shadow=0.3, seed=32)


def crystal_hare():
    face = [".....", "E...E", "....."]
    ear = part("ear_r", (-1.5, -3, -1), [box(-1, -7, -0.5, 2, 7, 1, "ear")], rot=(-10, 0, -12), anim="tendril")
    head = part("head", (0, -3, -3), [box(-2.5, -3, -4, 5, 4, 5, "fur", face=face)], [ear, mirror(ear)], anim="head")
    body = part("body", (0, 0, 1), [box(-3, -3, -4, 6, 5, 8, "fur"), box(-1, -5, -2, 2, 2, 2, "crystal"), box(-1.5, -6, 1, 2, 3, 2, "crystal"),
                                     box(-1.5, -1, 4, 3, 3, 2, "tailfluff")])
    back = part("leg_r", (-2.5, 1, 3), [box(-1, 0, -3, 2, 4, 5, "fur")], anim="leg")
    front = part("front_r", (-1.5, 1, -3), [box(-0.5, 0, -0.5, 1, 4, 1, "fur")], anim="leg", phase=1)
    core = part("core", (0, 19, 0), [], [head, body, back, mirror(back), front, mirror(front)], anim="hop")
    return build("crystal_hare", [core],
                 {"fur": fur((200, 235, 245)), "ear": gradient((200, 235, 245), (110, 210, 245)), "tailfluff": solid((250, 252, 255), 4),
                  "crystal": glow((120, 220, 255, 255))},
                 [(120, 220, 255, 255)], {"E": (90, 40, 160, 255)}, shadow=0.25, seed=33)


# ------------------------------------------------------------------------------------------- Abismo de Sculk

SCULK, VEIN, BONE = (8, 30, 38), (40, 230, 215, 255), (196, 206, 196)
SCULK_MATS = {"sculk": plates(SCULK, 3, 2, VEIN, 0.25), "bone": ribs(BONE, (40, 50, 46)), "vein": glow(VEIN),
              "dark": solid((4, 12, 16), 4), "membrane": gradient((14, 60, 70), (4, 18, 24))}


def sculk_stalker():
    mouth = ["......", "......", "......", "......", ".MMMM.", "......"]
    ear = part("ear_r", (-3, -6, 0), [box(-5, -4, 0, 5, 6, 1, "vein")], anim="tendril", rot=(0, -20, 0))
    head = part("head", (0, -2, 0), [box(-3, -7, -3, 6, 7, 6, "sculk", face=mouth)], [ear, mirror(ear)], anim="head")
    body = part("body", (0, -2, 0), [box(-3.5, 0, -2, 7, 13, 4, "sculk"), box(-3, 2, -2.5, 6, 6, 1, "bone")])
    claw = box(-2.5, 14, -2.5, 3, 3, 1, "bone")
    return build("sculk_stalker", [head, body] + arms(4.5, 0, 16, "sculk", w=3, extra_r=[claw]) + legs(11, 13, w=3, mat="sculk", x=1.8),
                 SCULK_MATS, [VEIN], {"M": VEIN}, seed=41)


def echo_wraith():
    skull = ["......", "......", ".EE.EE", "......"]
    jaw = part("jaw", (0, 0, 0), [box(-2.5, 0, -3, 5, 2, 5, "bone")], anim="jaw")
    tendril = part("tendril_r", (-3, -5, 0), [box(-4, 0, -0.5, 4, 1, 1, "vein"), box(-5, -3, -0.5, 1, 4, 1, "vein")], anim="tendril")
    head = part("head", (0, 0, 0), [box(-3, -6, -3, 6, 6, 6, "bone", face=skull)], [jaw, tendril, mirror(tendril)], anim="head")
    t3 = part("t3", (0, 5, 0), [box(-0.5, 0, -0.5, 1, 5, 1, "vein")], anim="tendril", phase=0.7)
    t2 = part("t2", (0, 5, 0), [box(-1, 0, -1, 2, 5, 2, "sculk")], [t3], anim="tendril", phase=0.3)
    tail = part("tail", (0, 7, 0), [box(-1.5, 0, -1.5, 3, 5, 3, "sculk")], [t2], anim="tendril")
    body = part("body", (0, 0, 0), [box(-3, 0, -1.5, 6, 7, 3, "bone")])
    wing = part("wing_r", (-2, 1, 1), [box(-10, -1, 0, 10, 8, 1, "membrane")], anim="wing")
    core = part("core", (0, 4, 0), [], [head, body, tail, wing, mirror(wing)], anim="bob")
    return build("echo_wraith", [core], SCULK_MATS, [VEIN, (150, 255, 250, 255)], {"E": (150, 255, 250, 255)},
                 scale=0.7, shadow=0.4, seed=42)


def sculk_brute(name="sculk_brute", scale=1.1, crown=False):
    face = ["........", "........", ".EE..EE.", "........", ".MMMMMM.", "........", "........"]
    spikes = [box(x, -10, -2, 1, 4, 1, "vein") for x in (-3.5, -1.5, 0.5, 2.5)] if crown else []
    head = part("head", (0, -2, -5), [box(-4, -5, -5, 8, 7, 6, "sculk", face=face), box(-5, -7, -2, 2, 3, 2, "vein"), box(3, -8, -2, 2, 4, 2, "vein")] + spikes, anim="head")
    body = part("body", (0, 4, 0), [box(-8, -6, -5, 16, 14, 10, "sculk"), box(-6, -9, -1, 4, 3, 4, "growth"), box(2, -8, 1, 4, 2, 4, "growth"),
                                     box(-5, -2, -6, 10, 6, 1, "bone")], rot=(15, 0, 0))
    fist = box(-5.5, 16, -3.5, 7, 5, 7, "bone")
    return build(name, [head, body] + arms(9, 0, 18, "sculk", w=6, extra_r=[fist]) + legs(12, 12, w=6, mat="sculk", x=4),
                 dict(SCULK_MATS, growth=spotted((20, 70, 80), VEIN, 0.3)), [VEIN], {"E": VEIN, "M": (2, 6, 8, 255)},
                 scale=scale, shadow=round(scale / 1.1, 2), seed=43)


def deep_crawler():
    eyes = ["........", ".E.EE.E.", "........"]
    mand = box(-3.5, 1, -7, 1, 1, 3, "bone")
    head = part("head", (0, 0, 0), [box(-4, -3, -5, 8, 6, 5, "shell", face=eyes), mand, mirror_box(mand)], anim="head")
    def leg_parts(z, ph):
        r = part("leg_r", (-4, 2, z), [box(-8, -1, -1, 8, 2, 2, "dark")], anim="crawl", phase=ph, rot=(0, 0, -35))
        return [r, mirror(r)]
    sting = part("sting", (0, 0, 6), [box(-0.5, -3, 0, 1, 3, 3, "vein")], anim="tail")
    seg3 = part("seg3", (0, 0, 6), [box(-3.5, -2.5, 0, 7, 5, 6, "shell")], [sting] + leg_parts(3, 0), anim="tail", phase=0.6)
    seg2 = part("seg2", (0, 0.5, 6), [box(-4, -3, 0, 8, 6, 6, "shell")], [seg3] + leg_parts(3, 1), anim="tail", phase=0.3)
    seg1 = part("seg1", (0, 18, -8), [box(-4.5, -3.5, 0, 9, 7, 6, "shell")], [head, seg2] + leg_parts(3, 0))
    return build("deep_crawler", [seg1], dict(SCULK_MATS, shell=spotted((12, 40, 48), VEIN, 0.05)), [VEIN], {"E": VEIN},
                 shadow=0.8, seed=44)


def echo_archer():
    skull = ["........", "........", "........", ".EE..EE.", "........", "..MMMM..", "........", "........"]
    head = part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "bone", face=skull), box(-4.5, -9, -4.5, 9, 4, 9, "sculk"),
                                     box(-4.5, -5, 2, 9, 5, 3, "sculk")], anim="head")
    quiver = part("quiver", (0, 1, 2), [box(-1.5, -2, 0, 3, 10, 3, "dark"), box(-1, -5, 0.5, 2, 3, 2, "vein")], rot=(0, 0, 25))
    body = part("body", (0, 0, 0), [box(-4, 0, -2, 8, 12, 4, "bone"), box(-5, -1, -2.5, 3, 3, 5, "sculk"), box(2, -1, -2.5, 3, 3, 5, "sculk")], [quiver])
    return build("echo_archer", [head, body] + arms(5, 2, 12, "bone", w=2) + legs(12, 12, w=2, mat="bone", x=2),
                 SCULK_MATS, [VEIN], {"E": VEIN, "M": (30, 40, 36, 255)}, held_items=True, seed=45)


def sculk_mite():
    eyes = ["....", "E..E", "...."]
    antenna = box(-2, -5, -3, 1, 3, 1, "vein")
    head = part("head", (0, 0, -4), [box(-2, -2, -3, 4, 3, 3, "shell", face=eyes), antenna, mirror_box(antenna)], anim="head")
    leg = lambda z, ph: part(f"leg{int(z + 5)}_r", (-3, 1, z), [box(-3, -0.5, -0.5, 3, 1, 1, "dark")], anim="crawl", phase=ph, rot=(0, 0, -30))
    leg_list = []
    for z, ph in [(-2, 0), (0, 1), (2, 0)]:
        leg_list += [leg(z, ph), mirror(leg(z, ph))]
    body = part("body", (0, 21, 0), [box(-3, -2, -4, 6, 4, 8, "shell"), box(-3.5, -3, -3, 7, 2, 7, "vein")], [head] + leg_list, anim="breathe")
    return build("sculk_mite", [body], dict(SCULK_MATS, shell=spotted((10, 36, 44), (30, 90, 100, 255), 0.1)), [VEIN], {"E": VEIN},
                 shadow=0.3, seed=46)


# ------------------------------------------------------------------------------------------- todas las dimensiones

WORM_VARIANTS = {
    "overworld": ((170, 100, 90), (205, 135, 120), (60, 25, 25, 255)),
    "nether": ((140, 36, 28), (245, 125, 35), (40, 6, 4, 255)),
    "end": ((222, 218, 165), (150, 95, 175), (60, 30, 70, 255)),
    "void_lands": ((70, 44, 100), (160, 100, 240), (20, 8, 30, 255)),
    "dragon_realm": ((115, 28, 22), (240, 190, 60), (30, 6, 4, 255)),
    "sculk_abyss": ((12, 40, 48), (40, 230, 215), (2, 8, 10, 255)),
}


def mine_worm():
    """Gusano de mina: cinco anillos que ondulan; una textura por dimensión."""
    mouth = [".MMMM.", "M....M", ".MMMM."]
    tip = part("tip", (0, 0, 4), [box(-1.5, -1.5, 0, 3, 3, 3, "skin")], anim="tail", phase=1.2)
    seg4 = part("seg4", (0, 0.5, 4), [box(-2, -2, 0, 4, 4, 4, "ring")], [tip], anim="tail", phase=0.9)
    seg3 = part("seg3", (0, 0, 4), [box(-2.5, -2.5, 0, 5, 5, 4, "skin")], [seg4], anim="tail", phase=0.6)
    seg2 = part("seg2", (0, 0, 4), [box(-2.5, -2.5, 0, 5, 5, 4, "ring")], [seg3], anim="tail", phase=0.3)
    head = part("head", (0, 0, 0), [box(-3, -3, -4, 6, 6, 4, "skin", face=mouth)], anim="head")
    body = part("body", (0, 21, -2), [box(-2.5, -2.5, 0, 5, 5, 4, "skin")], [head, seg2], anim="breathe")
    variants = {}
    for key, (skin, ring, mouth_color) in WORM_VARIANTS.items():
        variants[key] = ({"skin": solid(skin + (255,), 12), "ring": stripes(ring + (255,), skin + (255,), 2)}, {"M": mouth_color})
    first_mats, first_legend = variants["overworld"]
    return build("mine_worm", [body], first_mats, legend=first_legend, shadow=0.35, seed=47, variants=variants)


def great_worm():
    """Gusano colosal (sub-jefe): cabeza con colmillos y ocho anillos que ondulan."""
    mouth = ["..MMMMMMMM..", ".MFMMMMMMFM.", "MMMMMMMMMMMM", "MFMMMMMMMMFM", ".MMMMMMMMMM.", "..MMMMMMMM.."]
    sizes = [12, 12, 11, 10, 9, 8, 6, 4]
    seg = None
    for i in reversed(range(len(sizes))):
        w = sizes[i]
        mat = "ring" if i % 2 == 0 else "skin"
        seg = part(f"seg{i}", (0, 0, 7 if i else 0), [box(-w / 2, -w / 2, 0, w, w, 7, mat)], [seg] if seg else [], anim="tail", phase=0.25 * (i + 1))
    fangs = [box(-6, 2, -14, 2, 2, 4, "fang"), box(4, 2, -14, 2, 2, 4, "fang"), box(-6, -5, -14, 2, 2, 4, "fang"), box(4, -5, -14, 2, 2, 4, "fang")]
    head = part("head", (0, 0, 0), [box(-7, -7, -10, 14, 14, 10, "skin", face=mouth)] + fangs, anim="head")
    body = part("body", (0, 17, -8), [box(-6.5, -6.5, 0, 13, 13, 7, "ring")], [head, seg], anim="breathe")
    mats = {"skin": solid((150, 104, 84, 255), 14), "ring": stripes((112, 70, 58, 255), (170, 120, 96, 255), 2), "fang": solid((235, 225, 200, 255), 6)}
    return build("great_worm", [body], mats, legend={"M": (50, 14, 14, 255), "F": (235, 225, 200, 255)}, shadow=1.2, seed=91, lighting=True)


CYCLOPS_VARIANTS = {  # piel, taparrabos, iris
    "overworld": ((150, 118, 88), (100, 70, 40), (60, 120, 50, 255)),
    "nether": ((150, 52, 40), (60, 30, 22), (255, 160, 40, 255)),
    "end": ((214, 208, 160), (110, 70, 130), (200, 120, 255, 255)),
    "void_lands": ((84, 62, 112), (40, 20, 60), (110, 235, 250, 255)),
    "dragon_realm": ((122, 42, 30), (200, 160, 60), (255, 220, 80, 255)),
    "sculk_abyss": ((24, 54, 64), (10, 26, 32), (40, 230, 215, 255)),
}


def cyclops(king=False):
    """Cíclope: gigante de un solo ojo con cuerno y garrote; una textura por dimensión."""
    face = ["..........", "..WWWWWW..", ".WWWIIWWW.", ".WWIPPIWW.", ".WWIPPIWW.", ".WWWIIWWW.", "..WWWWWW..",
            "..........", "..MMMMMM..", ".........."]
    horn = part("horn", (0, -10, -1), [box(-1, -3, -1, 2, 3, 2, "horn"), box(-0.5, -5, -0.5, 1, 2, 1, "horn")], rot=(-10, 0, 0))
    crown = [part("crown", (0, -10, 0), [box(-5.5, -3, -5.5, 11, 3, 1, "gold"), box(-5.5, -3, 3.5, 11, 3, 1, "gold"),
                                         box(-5.5, -3, -4.5, 1, 3, 8, "gold"), box(4.5, -3, -4.5, 1, 3, 8, "gold"),
                                         box(-0.5, -5, -5.5, 1, 2, 1, "gold")])] if king else []
    head = part("head", (0, -4, 0), [box(-5, -10, -5, 10, 10, 9, "skin", face=face)], [horn] + crown, anim="head")
    body = part("body", (0, 0, 0), [box(-6, -4, -3.5, 12, 16, 7, "skin"), box(-6.5, 8, -4, 13, 6, 8, "hide"),
                                     box(-5, -4, -4, 3, 12, 1, "hide")])
    club = [box(-3, 13, -2, 3, 3, 3, "wood"), box(-4.5, 14, -11, 6, 5, 9, "wood")]
    variants = {}
    for key, (skin, hide, iris) in CYCLOPS_VARIANTS.items():
        variants[key] = ({"skin": solid(skin, 12), "hide": stripes(hide + (255,), tuple(c // 2 for c in hide) + (255,), 3),
                          "horn": solid((215, 205, 180), 8), "wood": solid((90, 62, 36), 14)},
                         {"W": (238, 236, 222, 255), "I": iris, "P": (12, 10, 10, 255), "M": (40, 14, 10, 255)})
    if king:
        mats, legend = variants["overworld"]
        mats = dict(mats, hide=stripes((110, 30, 140, 255), (60, 14, 80, 255), 3), gold=solid((235, 185, 50), 10))
        return build("cyclops_king", [head, body] + arms(8, -2, 16, "skin", w=5, extra_r=club) + legs(12, 12, w=6, mat="skin", x=3),
                     mats, legend=legend, scale=2.2, shadow=2.0, seed=49)
    mats, legend = variants["overworld"]
    return build("cyclops", [head, body] + arms(8, -2, 16, "skin", w=5, extra_r=club) + legs(12, 12, w=6, mat="skin", x=3),
                 mats, legend=legend, scale=1.25, shadow=1.0, seed=48, variants=variants)


# (id, color, veta): gólems de mena (el de hierro ya es vanilla).
ORE_GOLEMS = [("coal", (50, 50, 54), (110, 110, 116)), ("copper", (192, 106, 71), (95, 184, 154)), ("gold", (245, 209, 74), (179, 138, 30)),
              ("redstone", (120, 110, 110), (255, 50, 30)), ("lapis", (35, 80, 168), (127, 166, 240)), ("quartz", (226, 218, 206), (184, 174, 158)),
              ("emerald", (44, 196, 90), (15, 122, 48)), ("diamond", (92, 228, 218), (30, 154, 152)), ("netherite", (74, 63, 66), (42, 34, 36)),
              ("umbrite", (90, 44, 140), (176, 112, 255)), ("draconite", (160, 38, 28), (255, 192, 64)), ("resonite", (14, 58, 68), (48, 232, 216))]


def ore_golem(name, color, vein):
    """Gólem de mena: forma del gólem de hierro (nariz, brazos largos) hecho del bloque de su mena."""
    face = ["........", "........", "........", "........", ".EE..EE.", "........", "........", "........", "........", "........"]
    nose = part("nose", (0, -4, -4.5), [box(-1, -1, -2, 2, 4, 2, "body")])
    head = part("head", (0, -6, 0), [box(-4, -10, -4.5, 8, 10, 8, "body", face=face)], [nose], anim="head")
    body = part("body", (0, 0, 0), [box(-9, -6, -5, 18, 12, 10, "body"), box(-4.5, 6, -3, 9, 6, 6, "body")])
    mats = {"body": spotted(color + (255,), vein + (255,), 0.18), "leg": spotted(color + (255,), vein + (255,), 0.12)}
    build(f"{name}_golem", [head, body] + arms(9, -4, 26, "body", w=5) + legs(12, 12, w=6, x=4),
          mats, legend={"E": vein + (255,)}, scale=1.1, shadow=1.0, seed=60)


def corrupted_golem():
    """Gólem de mena corrupto: el gólem de mena ennegrecido, con vetas de vacío; una textura por mena."""
    face = ["........", "........", "........", "........", ".EE..EE.", "........", "........", "........", "........", "........"]
    nose = part("nose", (0, -4, -4.5), [box(-1, -1, -2, 2, 4, 2, "body")])
    spike = box(-1, -13, -1, 2, 4, 2, "crack")
    head = part("head", (0, -6, 0), [box(-4, -10, -4.5, 8, 10, 8, "body", face=face), spike], [nose], anim="head")
    body = part("body", (0, 0, 0), [box(-9, -6, -5, 18, 12, 10, "body"), box(-4.5, 6, -3, 9, 6, 6, "body"),
                                     box(-6, -9, -3, 3, 3, 3, "crack"), box(3, -9, -3, 3, 3, 3, "crack")])
    dark = lambda c: tuple(int(v * 0.45) for v in c)

    def mats(color, vein):
        return ({"body": spotted(dark(color) + (255,), vein + (255,), 0.2), "leg": spotted(dark(color) + (255,), vein + (255,), 0.14),
                 "crack": glow(VOID_GLOW)}, {"E": VOID_GLOW})
    ores = dict((n, (c, v)) for n, c, v in ORE_GOLEMS)
    ores["iron"] = ((216, 216, 216), (216, 175, 147))
    variants = {n: mats(*ores[n]) for n in ("coal", "copper", "iron", "gold", "redstone", "lapis", "emerald", "diamond")}
    base_mats, legend = variants["coal"]
    build("corrupted_golem", [head, body] + arms(9, -4, 26, "body", w=5) + legs(12, 12, w=6, x=4),
          base_mats, glow_colors=[VOID_GLOW], legend=legend, scale=1.15, shadow=1.0, seed=61, variants=variants)


def fire_fox():
    """Zorro de fuego: mascota de la sabana; cola y orejas en llamas."""
    face = ["......", ".E..E.", "......"]
    ear = box(-3, -5, -1, 2, 2, 1, "flame")
    head = part("head", (0, 15, -5), [box(-3, -3, -3, 6, 5, 4, "fur", face=face), box(-1, 0, -6, 2, 2, 3, "muzzle"), ear, mirror_box(ear)], anim="head")
    body = part("body", (0, 17, 0), [box(-3, -3, -4, 6, 5, 9, "fur")])
    tail = part("tail", (0, 15, 5), [box(-2, 0, -1, 4, 9, 4, "flame")], anim="tail", rot=(50, 0, 0))
    leg = lambda n, x, z, ph: part(n, (x, 19, z), [box(-1, 0, -1, 2, 5, 2, "paw")], anim="leg", phase=ph)
    build("fire_fox", [head, body, tail, leg("leg_fr", -1.8, -2.5, 0), leg("leg_fl", 1.8, -2.5, 1), leg("leg_br", -1.8, 3.5, 1), leg("leg_bl", 1.8, 3.5, 0)],
          {"fur": fur((226, 110, 34)), "muzzle": solid((245, 235, 220)), "paw": solid((50, 30, 24)),
           "flame": gradient((255, 220, 80), (230, 60, 20))},
          glow_colors=[(255, 220, 80, 255)], legend={"E": (255, 230, 120, 255)}, scale=1.0, shadow=0.4, seed=73)


def owl():
    """Búho: mascota de los bosques oscuros; avisa de los monstruos."""
    face = ["......", "EE..EE", "EE..EE", "..BB..", "......", "......"]
    tuft = box(-3, -8, -1, 1, 2, 1, "dark")
    head = part("head", (0, 14, 0), [box(-3, -6, -3, 6, 6, 6, "feather", face=face), tuft, mirror_box(tuft)], anim="head")
    body = part("body", (0, 14, 0), [box(-3, 0, -2.5, 6, 7, 5, "feather"), box(-2, 1, -3, 4, 5, 1, "chest")])
    wing = part("wing_r", (-3, 15, 0), [box(-1, 0, -2, 1, 6, 4, "dark")], anim="arm_r")
    leg = lambda n, x: part(n, (x, 21, 0), [box(-0.5, 0, -1, 1, 3, 2, "talon")], anim="leg", phase=0 if x < 0 else 1)
    build("owl", [head, body, wing, mirror(wing), leg("leg_r", -1.2), leg("leg_l", 1.2)],
          {"feather": fur((120, 90, 60)), "dark": fur((80, 58, 40)), "chest": spotted((215, 200, 170, 255), (120, 90, 60, 255), 0.2),
           "talon": solid((210, 170, 60))},
          legend={"E": (250, 180, 40, 255), "B": (60, 50, 40, 255)}, scale=1.0, shadow=0.3, seed=74)


def piglin_king():
    """Rey Piglin: piglin enorme con corona de oro, capa y armadura dorada."""
    face = ["..........", "..........", ".EE....EE.", "..........", "..........", ".........."]
    ear = part("ear_r", (-5, -6, 0), [box(-1, 0, -2, 1, 5, 4, "skin")], rot=(0, 0, 30))
    crown = [box(-5, -10, -4.5, 10, 2, 9, "gold"), box(-5, -12, -4.5, 1, 2, 1, "gold"), box(4, -12, -4.5, 1, 2, 1, "gold"),
             box(-0.5, -12.5, -4.5, 1, 3, 1, "gem"), box(-5, -12, 3.5, 1, 2, 1, "gold"), box(4, -12, 3.5, 1, 2, 1, "gold")]
    head = part("head", (0, 0, 0), [box(-5, -8, -4, 10, 8, 8, "skin", face=face), box(-2, -4, -5, 4, 3, 1, "snout"),
                                     box(-2.5, -1, -5, 1, 2, 1, "tusk"), box(1.5, -1, -5, 1, 2, 1, "tusk")] + crown, [ear, mirror(ear)], anim="head")
    body = part("body", (0, 0, 0), [box(-4.5, 0, -2.5, 9, 12, 5, "gold_armor"), box(-4.5, 10, -2.5, 9, 2, 5, "leather", grow=0.1)])
    cape = part("cape", (0, 0, 2.6), [box(-5, 0, 0, 10, 20, 1, "cape")], anim="cape")
    pauldron = box(-4.5, -3, -3, 5, 4, 6, "gold")
    build("piglin_king", [head, body, cape] + arms(5, 2, 12, "skin", extra_r=[pauldron]) + legs(12, 12, mat="leather"),
          {"skin": fur((226, 150, 140), 0.9), "snout": solid((210, 120, 120)), "tusk": solid((245, 240, 220)), "gold": solid((245, 205, 60), 12),
           "gem": glow((255, 60, 60, 255)), "gold_armor": plates((230, 180, 50), 3, 3), "leather": solid((80, 50, 30)),
           "cape": gradient((150, 20, 30), (60, 8, 16), (245, 205, 60, 255))},
          [(255, 60, 60, 255)], {"E": (40, 20, 10, 255)}, scale=1.6, shadow=1.0, held_items=True, seed=80)


def crystal_golem():
    """Gólem de cristal: cuerpo de calcita y amatista con cristales que brillan en la espalda."""
    face = ["........", "........", "........", "........", ".EE..EE.", "........", "........", "........", "........", "........"]
    head = part("head", (0, -6, 0), [box(-4, -10, -4.5, 8, 10, 8, "body", face=face), box(-1, -14, -1, 2, 4, 2, "crystal")], anim="head")
    spikes = [box(-6, -10, 2, 2, 5, 2, "crystal"), box(4, -11, 2, 2, 6, 2, "crystal"), box(-1, -12, 3, 2, 7, 2, "crystal"),
              box(-8, -8, -1, 2, 4, 2, "crystal"), box(6, -8, -1, 2, 4, 2, "crystal")]
    body = part("body", (0, 0, 0), [box(-9, -6, -5, 18, 12, 10, "body"), box(-4.5, 6, -3, 9, 6, 6, "body")] + spikes)
    build("crystal_golem", [head, body] + arms(9, -4, 26, "body", w=5) + legs(12, 12, w=6, x=4),
          {"body": spotted((230, 225, 235, 255), (150, 90, 210, 255), 0.22), "leg": spotted((230, 225, 235, 255), (150, 90, 210, 255), 0.15),
           "crystal": glow((210, 150, 255, 255))},
          [(210, 150, 255, 255)], {"E": (230, 180, 255, 255)}, scale=1.1, shadow=1.0, seed=81)


def magma_hound():
    """Sabueso de magma: perro de basalto con grietas de lava."""
    face = ["......", ".E..E.", "......"]
    ear = box(-3, -5, -1, 2, 2, 1, "rock")
    head = part("head", (0, 12, -7), [box(-3, -3, -4, 6, 6, 4, "rock", face=face), box(-1.5, 0, -7, 3, 3, 3, "magma"), ear, mirror_box(ear)], anim="head")
    body = part("body", (0, 14, 0), [box(-3.5, -3, -6, 7, 6, 12, "rock"), box(-1, -4, -5, 2, 1, 10, "magma")])
    tail = part("tail", (0, 12, 6), [box(-1, 0, -1, 2, 7, 2, "magma")], anim="tail", rot=(40, 0, 0))
    leg = lambda n, x, z, ph: part(n, (x, 17, z), [box(-1.5, 0, -1.5, 3, 7, 3, "rock")], anim="leg", phase=ph)
    build("magma_hound", [head, body, tail, leg("leg_fr", -2, -4, 0), leg("leg_fl", 2, -4, 1), leg("leg_br", -2, 4.5, 1), leg("leg_bl", 2, 4.5, 0)],
          {"rock": plates((44, 36, 40), 3, 2, (255, 120, 20, 255), 0.18), "magma": glow((255, 130, 30, 255))},
          [(255, 120, 20, 255), (255, 130, 30, 255)], {"E": (255, 220, 60, 255)}, scale=1.0, shadow=0.6, seed=82)


def soul_wisp():
    """Fuego fatuo de almas: calavera flotante envuelta en llamas azules."""
    face = ["......", "EE..EE", "EE..EE", "......", ".MMMM.", "......"]
    head = part("head", (0, 8, 0), [box(-3, -6, -3, 6, 6, 6, "bone", face=face)], anim="bob")
    flames = part("flames", (0, 14, 0), [box(-2.5, -2, -2.5, 5, 6, 5, "flame"), box(-1.5, 4, -1.5, 3, 4, 3, "flame"),
                                           box(-6, -4, -0.5, 2, 5, 1, "flame"), box(4, -4, -0.5, 2, 5, 1, "flame")], anim="spin")
    build("soul_wisp", [head, flames], {"bone": solid((210, 230, 230), 8), "flame": glow((90, 230, 255, 255))},
          [(90, 230, 255, 255)], {"E": (60, 240, 255, 255), "M": (20, 40, 50, 255)}, scale=1.0, shadow=0.3, seed=83)


def crimson_spider():
    """Araña carmesí: araña de hongo carmesí con ojos que brillan."""
    face = ["........", ".E.EE.E.", "........", "........"]
    head = part("head", (0, 15, -3), [box(-4, -4, -8, 8, 8, 8, "shell", face=face)], anim="head")
    neck = part("neck", (0, 15, 0), [box(-3, -3, -3, 6, 6, 6, "shell")])
    body = part("body", (0, 15, 9), [box(-5, -4, -6, 10, 8, 12, "body")])
    legs_ = []
    for i, z in enumerate((-1, 0, 1, 2)):
        legs_.append(part(f"leg_r{i}", (-4, 15, z * 2), [box(-15, -1, -1, 16, 2, 2, "leg")], anim="leg", phase=i % 2, rot=(0, (i - 1.5) * 20, -25)))
        legs_.append(part(f"leg_l{i}", (4, 15, z * 2), [box(-1, -1, -1, 16, 2, 2, "leg")], anim="leg", phase=(i + 1) % 2, rot=(0, -(i - 1.5) * 20, 25)))
    build("crimson_spider", [head, neck, body] + legs_,
          {"shell": solid((120, 20, 30), 10), "body": spotted((140, 24, 34, 255), (40, 160, 150, 255), 0.1), "leg": solid((90, 14, 22), 8)},
          [(255, 80, 40, 255)], {"E": (255, 80, 40, 255)}, scale=1.0, shadow=0.8, seed=84)


def roc():
    """Roc: águila gigante de la Isla del Cielo."""
    face = ["......", "E....E", "......"]
    head = part("head", (0, 0, -4), [box(-2.5, -2.5, -5, 5, 5, 5, "white", face=face), box(-1, -1, -8, 2, 2, 3, "beak")], anim="head")
    neck = part("neck", (0, 19, -6), [box(-2, -2, -4, 4, 4, 4, "white")], [head])
    tip = part("tip_r", (-12, 0, 0), [box(-12, -0.5, -2, 12, 1, 8, "feather")], anim="wing")
    wing = part("wing_r", (-3, 18.5, -2), [box(-12, -0.5, -3, 12, 1, 10, "feather")], [tip], anim="wing")
    tail = part("tail", (0, 20, 6), [box(-3, -0.5, 0, 6, 1, 8, "feather")], anim="tail")
    body = part("body", (0, 20, 0), [box(-3.5, -2.5, -6, 7, 5, 12, "brown")])
    claw = lambda n, x: part(n, (x, 22, 3), [box(-0.5, 0, -1, 1, 3, 2, "beak")])
    build("roc", [body, neck, wing, mirror(wing), tail, claw("claw_r", -1.5), claw("claw_l", 1.5)],
          {"white": fur((236, 232, 222), 0.9), "brown": fur((130, 86, 46)), "feather": gradient((150, 100, 56), (90, 58, 30)),
           "beak": solid((240, 190, 50))},
          legend={"E": (30, 20, 10, 255)}, scale=1.6, shadow=1.0, follow_pitch=True, seed=85)


def dwarf_smith():
    """Enano herrero: bajito, barba larga, delantal de cuero y martillo."""
    face = ["........", "........", ".EE..EE.", "........", "........", "........"]
    head = part("head", (0, 6, 0), [box(-4, -6, -4, 8, 6, 8, "skin", face=face), box(-4, -2, -4.5, 8, 6, 1, "beard"), box(-3, 4, -4.5, 6, 3, 1, "beard"),
                                     box(-1, -3, -5, 2, 2, 1, "skin"), box(-4.5, -7, -4.5, 9, 2, 9, "hat")], anim="head")
    body = part("body", (0, 6, 0), [box(-4.5, 0, -3, 9, 9, 6, "shirt"), box(-4, 1, -3.5, 8, 9, 1, "apron"), box(-4.5, 7, -3, 9, 1, 6, "belt", grow=0.1)])
    hammer = [box(-2, 7, -1, 2, 6, 1, "wood"), box(-3.5, 12, -2, 5, 3, 3, "iron")]
    arm_r = part("arm_r", (-5.5, 8, 0), [box(-2, -1, -1.5, 3, 8, 3, "shirt")] + hammer, anim="arm_r")
    leg = lambda n, x, ph: part(n, (x, 15, 0), [box(-1.5, 0, -1.5, 3, 9, 3, "boot")], anim="leg", phase=ph)
    build("dwarf_smith", [head, body, arm_r, mirror(part("arm_r", (-5.5, 8, 0), [box(-2, -1, -1.5, 3, 8, 3, "shirt")], anim="arm_r")),
                          leg("leg_r", -2, 0), leg("leg_l", 2, 1)],
          {"skin": solid((220, 170, 130)), "beard": fur((170, 90, 40)), "hat": solid((90, 60, 40)), "shirt": solid((70, 90, 130)),
           "apron": solid((110, 70, 40)), "belt": solid((50, 30, 20)), "wood": solid((110, 75, 40)), "iron": solid((180, 180, 190)),
           "boot": solid((60, 40, 28))},
          legend={"E": (40, 40, 60, 255)}, scale=1.0, shadow=0.5, seed=86)


def plaid(a, b, size=2):
    """Tela a cuadros (camisa de leñador)."""
    def make(rng):
        return lambda f, x, y, fw, fh: jitter(rng, a if (x // size + y // size) % 2 == 0 else (b if (x // size) % 2 else mix(a, b, 0.5)), 6)
    return make


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def held(handle_mat, head_boxes):
    """Herramienta empuñada: el mango sale hacia arriba desde el puño, por delante del brazo."""
    return [box(-1, 1, -5, 2, 10, 2, handle_mat)] + head_boxes


CLEAR = lambda rng: (lambda f, x, y, fw, fh: (0, 0, 0, 0))


def townsfolk(name, mats, head_extra=(), body_extra=(), tool=(), left_extra=(), arm_mat="shirt", leg_mat="pants",
              face=None, glow_colors=(), legend=None, seed=1, scale=1.0):
    """Gente de la aldea medieval: cabeza alta de aldeano con nariz grande y una silueta propia de cada oficio."""
    face = face or ["........", "........", "........", ".EE..EE.", "........", "........", "........", "........", "........", "........"]
    # pelo y falda: transparentes en ellos, visibles en las variantes de mujer (f0..f3)
    hair = [box(-4, -10, -4, 8, 3, 8, "hair", grow=0.3), box(-4, -10, 3, 8, 15, 2, "hair", grow=0.45),
            box(-5, -9, -3, 1, 9, 6, "hair"), box(4, -9, -3, 1, 9, 6, "hair")]
    head = part("head", (0, 0, 0), [box(-4, -10, -4, 8, 10, 8, "skin", face=face), box(-1, -4, -6, 2, 4, 2, "skin")] + hair + list(head_extra),
                anim="head")
    body = part("body", (0, 0, 0), [box(-4, 0, -3, 8, 12, 6, "shirt"), box(-4, 9, -3, 8, 2, 6, "belt", grow=0.1),
                                    box(-4, 10, -3, 8, 8, 6, "skirt", grow=0.6)] + list(body_extra))
    arm_r = part("arm_r", (-6, 2, 0), [box(-2, -2, -2, 4, 12, 4, arm_mat)] + list(tool), anim="arm_r")
    arm_l = mirror(part("arm_r", (-6, 2, 0), [box(-2, -2, -2, 4, 12, 4, arm_mat)] + list(left_extra), anim="arm_r"))
    leg = lambda n, x, ph: part(n, (x, 12, 0), [box(-2, 0, -2, 4, 12, 4, leg_mat), box(-2, 10, -2.5, 4, 2, 5, "boot", grow=0.05)],
                                anim="leg", phase=ph)
    base = {"skin": solid((200, 150, 120)), "belt": solid((60, 40, 24)), "boot": solid((52, 36, 24)), "wood": solid((110, 75, 40)),
            "iron": solid((190, 190, 200), 6), "beard": fur((110, 70, 40))}
    base.update(mats)
    skirt = mats.get("skirt", mats.get("coat", mats.get("pants")))
    base.update(hair=CLEAR, skirt=CLEAR)
    legend = legend or {"E": (40, 60, 40, 255)}
    # tonos de piel: cada aldeano usa uno según su UUID (townsfolkSkin en el cliente); f0..f3 = mujeres (pelo largo, falda, sin barba)
    tones = ((200, 150, 120), (150, 100, 70), (96, 62, 44), (232, 196, 160))
    variants = {f"skin{i}": (dict(base, skin=solid(tone)), legend) for i, tone in enumerate(tones[1:], 1)}
    hair_colors = ((70, 44, 26), (30, 22, 18), (180, 120, 50), (150, 50, 30))
    woman_legend = dict(legend, E=(70, 50, 120, 255))
    for i, tone in enumerate(tones):
        variants[f"f{i}"] = (dict(base, skin=solid(tone), hair=fur(hair_colors[(i + seed) % 4]), skirt=skirt, beard=CLEAR), woman_legend)
    build(name, [head, body, arm_r, arm_l, leg("leg_r", -2, 0), leg("leg_l", 2, 1)], base, glow_colors=glow_colors,
          legend=legend, scale=scale, shadow=0.5, seed=seed, variants=variants)


def villagers():
    # Herrero: calvo con barba y bigote enormes, delantal largo de cuero, guantes y martillo.
    townsfolk("village_blacksmith", {"shirt": solid((70, 66, 62)), "pants": solid((50, 40, 30)), "apron": solid((120, 74, 40)),
                                     "glove": solid((80, 50, 30)), "beard": fur((60, 40, 30))},
              head_extra=[box(-4, -3, -4.5, 8, 5, 1, "beard"), box(-3, 2, -4.5, 6, 3, 1, "beard"), box(-3, -4, -6.5, 6, 1, 1, "beard")],
              body_extra=[box(-4, 1, -3.5, 8, 16, 1, "apron"), box(-1, 0, -3.6, 2, 1, 1, "belt")],
              tool=held("wood", [box(-2.5, -2, -6, 5, 3, 4, "iron")]) + [box(-2, 7, -2, 4, 3, 4, "glove", grow=0.2)],
              left_extra=[box(-2, 7, -2, 4, 3, 4, "glove", grow=0.2)], seed=91, scale=1.05)
    # Granjero: sombrero de paja de ala ancha, peto con tirantes, paja en la boca y bieldo.
    townsfolk("hired_farmer", {"shirt": solid((220, 200, 170)), "pants": solid((70, 100, 150)), "straw": plates((220, 190, 100), 2, 1),
                               "band": solid((150, 40, 30))},
              head_extra=[box(-7, -9, -7, 14, 1, 14, "straw"), box(-4.5, -12, -4.5, 9, 3, 9, "straw"), box(-4.5, -10, -4.5, 9, 1, 9, "band", grow=0.15),
                          box(1, -2, -5.5, 4, 1, 1, "straw")],
              body_extra=[box(-4, 4, -3.4, 8, 8, 1, "pants"), box(-3, 0, -3.4, 1, 4, 1, "pants"), box(2, 0, -3.4, 1, 4, 1, "pants")],
              tool=held("wood", [box(-1.5, -1, -5, 3, 1, 2, "iron"), box(-1.5, -3, -5, 1, 2, 2, "iron"), box(0.5, -3, -5, 1, 2, 2, "iron")]),
              seed=92)
    # Minero: casco con farol que brilla, cara tiznada, mochila con cuerda y pico.
    townsfolk("hired_miner", {"shirt": solid((110, 100, 90)), "pants": solid((70, 60, 50)), "helmet": solid((230, 180, 50), 6),
                              "lamp": glow((255, 240, 160, 255)), "bag": solid((100, 70, 40)), "rope": stripes((200, 180, 120), (150, 130, 90), 1),
                              "soot": solid((90, 80, 76))},
              head_extra=[box(-4.5, -11, -4.5, 9, 4, 9, "helmet"), box(-5, -8, -5, 10, 1, 10, "helmet"), box(-1.5, -10, -5.5, 3, 2, 1, "lamp"),
                          box(-4, -3, -4.1, 8, 3, 1, "soot", grow=-0.4)],
              body_extra=[box(-3.5, 1, 3, 7, 8, 3, "bag"), box(-3, 8, 2.5, 6, 2, 4, "rope"), box(-4.5, 0, -3, 1, 9, 6, "rope", grow=0.2)],
              tool=held("wood", [box(-5, -2, -5, 10, 2, 2, "iron"), box(-5, 0, -5, 1, 1, 2, "iron"), box(4, 0, -5, 1, 1, 2, "iron")]),
              face=["........", "........", "........", ".EE..EE.", "........", "........", "........", "........", "........", "........"],
              glow_colors=[(255, 240, 160, 255)], seed=93)
    # Guardia: yelmo con nasal y penacho, cota de malla, tabardo con el emblema, escudo y lanza.
    townsfolk("hired_guard", {"shirt": plates((150, 150, 160), 2, 1), "pants": solid((50, 50, 60)), "helmet": solid((180, 180, 190), 5),
                              "plume": solid((200, 30, 30)), "tabard": solid((40, 70, 160)), "emblem": solid((240, 200, 60)),
                              "shield": plates((120, 80, 40), 3, 6), "rim": solid((150, 150, 160))},
              head_extra=[box(-4.5, -11, -4.5, 9, 5, 9, "helmet"), box(-0.5, -7, -5, 1, 4, 1, "helmet"), box(-0.5, -14, -2, 1, 3, 6, "plume")],
              body_extra=[box(-3, 0, -3.5, 6, 13, 1, "tabard"), box(-1, 3, -3.7, 2, 3, 1, "emblem")], arm_mat="shirt",
              tool=[box(-1, -10, -5, 2, 22, 2, "wood"), box(-1.5, -14, -5.5, 3, 4, 3, "iron")],
              left_extra=[box(-7, 0, -5, 1, 10, 8, "shield"), box(-7.5, -0.5, -5.5, 1, 11, 9, "rim", grow=-0.3), box(-8, 4, -2, 1, 2, 2, "emblem")],
              seed=94)
    # Leñador: camisa a cuadros, gorro de lana con pompón, barba roja tupida y hacha grande.
    townsfolk("hired_lumberjack", {"shirt": plaid((170, 30, 30), (30, 20, 20)), "pants": solid((60, 70, 90)), "beanie": stripes((60, 90, 60), (40, 60, 40), 2),
                                   "pom": solid((230, 230, 220)), "beard": fur((170, 80, 30)), "suspender": solid((60, 40, 24))},
              head_extra=[box(-4.5, -12, -4.5, 9, 4, 9, "beanie"), box(-1.5, -14, -1.5, 3, 2, 3, "pom"), box(-4, -4, -4.5, 8, 6, 1, "beard"),
                          box(-3, 2, -4.5, 6, 2, 1, "beard")],
              body_extra=[box(-3, 0, -3, 1, 9, 6, "suspender", grow=0.2), box(2, 0, -3, 1, 9, 6, "suspender", grow=0.2)],
              tool=held("wood", [box(-1, -3, -8, 2, 5, 4, "iron")]), seed=95, scale=1.08)
    # Comerciante: sombrero alto con pluma, abrigo largo con ribetes de oro, cadena, bolsa de monedas y una lupa.
    townsfolk("hired_merchant", {"shirt": gradient((130, 30, 60), (80, 20, 40), (230, 190, 90)), "pants": solid((50, 40, 70)),
                                 "hat": solid((40, 30, 50)), "feather": gradient((250, 250, 250), (60, 160, 80)), "gold": solid((240, 200, 80), 6),
                                 "pouch": solid((120, 80, 40)), "glass": glow((180, 230, 255, 255)), "coat": gradient((130, 30, 60), (80, 20, 40))},
              head_extra=[box(-5, -11, -5, 10, 1, 10, "hat"), box(-3.5, -16, -3.5, 7, 5, 7, "hat"), box(-3.5, -12, -3.5, 7, 1, 7, "gold", grow=0.15),
                          box(3, -19, 0, 1, 6, 2, "feather")],
              body_extra=[box(-4.5, 8, -3.5, 9, 9, 7, "coat"), box(-2, 2, -3.4, 4, 1, 1, "gold"), box(-1, 3, -3.4, 2, 2, 1, "gold"),
                          box(3.5, 9, -2, 2, 3, 3, "pouch")],
              tool=[box(-0.5, 2, -5, 1, 6, 1, "gold"), box(-1.5, -1, -5.5, 3, 3, 1, "glass")], glow_colors=[(180, 230, 255, 255)], seed=96)


# Aldeanos normales con aspecto de gente: un solo rig con todas las prendas; cada oficio pinta las suyas y oculta (CLEAR) el resto.
# oficio: (camisa, pantalón, {prenda: color})  prendas: brim/crown (sombrero), hood (capucha), apron (delantal), robe (túnica larga)
VILLAGE_PEOPLE = {
    "none": ((150, 120, 90), (90, 70, 50), {}),
    "nitwit": ((60, 130, 60), (70, 90, 60), {"crown": (60, 130, 60)}),
    "farmer": ((220, 200, 170), (70, 100, 150), {"brim": (220, 190, 100), "crown": (220, 190, 100)}),
    "fisherman": ((60, 100, 140), (70, 80, 90), {"brim": (230, 200, 60), "crown": (230, 200, 60), "apron": (90, 110, 80)}),
    "shepherd": ((230, 230, 220), (100, 80, 60), {"brim": (120, 90, 60), "crown": (120, 90, 60)}),
    "fletcher": ((70, 110, 60), (90, 70, 50), {"crown": (70, 110, 60), "apron": (120, 90, 60)}),
    "librarian": ((120, 30, 40), (60, 40, 40), {"robe": (120, 30, 40), "crown": (200, 180, 120)}),
    "cartographer": ((200, 180, 120), (70, 60, 50), {"robe": (90, 110, 70), "crown": (90, 60, 40)}),
    "cleric": ((110, 50, 140), (60, 40, 70), {"robe": (110, 50, 140), "hood": (110, 50, 140)}),
    "armorer": ((70, 66, 62), (50, 40, 30), {"apron": (60, 60, 64), "crown": (160, 160, 170)}),
    "weaponsmith": ((40, 40, 46), (50, 40, 30), {"apron": (110, 70, 40), "hood": (30, 30, 34)}),
    "toolsmith": ((100, 70, 50), (50, 40, 30), {"apron": (110, 70, 40)}),
    "butcher": ((230, 230, 225), (80, 60, 50), {"apron": (230, 230, 225), "crown": (180, 40, 40)}),
    "leatherworker": ((140, 90, 50), (90, 60, 40), {"apron": (120, 80, 40), "hood": (140, 90, 50)}),
    "mason": ((150, 150, 150), (70, 70, 80), {"apron": (110, 70, 40), "crown": (150, 150, 150)}),
    "jeweler": ((40, 60, 130), (40, 40, 60), {"robe": (40, 60, 130), "crown": (240, 200, 80)}),
    "totem_carver": ((60, 120, 90), (80, 60, 40), {"hood": (60, 120, 90), "apron": (120, 90, 60)}),
    "shopkeeper": ((130, 30, 60), (50, 40, 70), {"apron": (220, 210, 190), "brim": (40, 30, 50), "crown": (40, 30, 50)}),
    "cobbler": ((110, 80, 60), (60, 50, 40), {"apron": (80, 50, 30)}),
    "tailor": ((180, 80, 140), (60, 50, 80), {"robe": (180, 80, 140), "crown": (240, 220, 200)}),
    "tavern_keeper": ((220, 210, 190), (80, 60, 40), {"apron": (230, 225, 210)}),
}


def village_people():
    face = ["........", "........", "........", ".EE..EE.", "........", "........", "........", "........", "........", "........"]
    head = part("head", (0, 0, 0), [box(-4, -10, -4, 8, 10, 8, "skin", face=face), box(-1, -4, -6, 2, 4, 2, "skin"),
                                     box(-4, -10, -4, 8, 3, 8, "hair", grow=0.3), box(-4, -10, 3, 8, 15, 2, "hair", grow=0.45),
                                     box(-5, -9, -3, 1, 9, 6, "hair"), box(4, -9, -3, 1, 9, 6, "hair"),
                                     box(-4, -3, -5, 8, 5, 1, "beard"), box(-3, 2, -5, 6, 2, 1, "beard"),
                                     box(-4, -10, -4, 8, 2, 8, "hood", grow=0.7), box(-4, -10, 3, 8, 10, 2, "hood", grow=0.7),
                                     box(-5, -9, -4, 1, 9, 8, "hood", grow=0.3), box(4, -9, -4, 1, 9, 8, "hood", grow=0.3),
                                     box(-7, -9, -7, 14, 1, 14, "brim"), box(-4, -12, -4, 8, 3, 8, "crown", grow=0.5)], anim="head")
    body = part("body", (0, 0, 0), [box(-4, 0, -3, 8, 12, 6, "shirt"), box(-4, 9, -3, 8, 2, 6, "belt", grow=0.1),
                                    box(-4, 1, -4, 8, 15, 1, "apron"), box(-4, 10, -3, 8, 8, 6, "skirt", grow=0.6),
                                    box(-4, 10, -3, 8, 12, 6, "robe", grow=0.8)])
    arm_r = part("arm_r", (-6, 2, 0), [box(-2, -2, -2, 4, 12, 4, "shirt")], anim="arm_r")
    leg = lambda n, x, ph: part(n, (x, 12, 0), [box(-2, 0, -2, 4, 12, 4, "pants"), box(-2, 10, -2.5, 4, 2, 5, "boot", grow=0.05)],
                                anim="leg", phase=ph)
    parts = [head, body, arm_r, mirror(arm_r), leg("leg_r", -2, 0), leg("leg_l", 2, 1)]
    legend, woman = {"E": (40, 60, 40, 255)}, {"E": (70, 50, 120, 255)}
    tones = ((200, 150, 120), (110, 72, 50))
    hair_colors = ((70, 44, 26), (30, 22, 18), (180, 120, 50), (150, 50, 30))
    variants, first = {}, None
    for n, (job, (shirt, pants, extra)) in enumerate(VILLAGE_PEOPLE.items()):
        for t, tone in enumerate(tones):
            for female in (False, True):
                m = {"skin": solid(tone), "shirt": cloth(shirt), "pants": solid(pants), "belt": solid((60, 40, 24)), "boot": solid((52, 36, 24)),
                     "hair": CLEAR, "beard": CLEAR, "skirt": CLEAR, "hood": CLEAR, "brim": CLEAR, "crown": CLEAR, "apron": CLEAR, "robe": CLEAR}
                for k, c in extra.items():
                    m[k] = cloth(c) if k in ("robe", "hood", "apron") else solid(c)
                if female:
                    m["hair"] = fur(hair_colors[(n + t) % 4])
                    m["skirt"] = cloth(pants)
                elif (n + t) % 3 == 0:
                    m["beard"] = fur(hair_colors[(n + t + 1) % 4])
                key = f"{job}_{t}{'f' if female else 'm'}"
                variants[key] = (m, woman if female else legend)
                first = first or m
    build("village_person", parts, first, legend=legend, scale=0.95, shadow=0.5, seed=97, variants=variants)


def forge_lord():
    """Señor de la Forja: autómata enano acorazado con yelmo de visor encendido, barba de hierro, horno en el pecho y un martillo enorme."""
    face = ["..........", "..........", ".EEEEEEEE.", "..........", "..........", "..........", "..........", ".........."]
    head = part("head", (0, 0, 0), [box(-5, -9, -5, 10, 9, 10, "iron", face=face), box(-4, -2, -6, 8, 6, 2, "beard"),
                                     box(-7, -8, -1, 2, 2, 2, "dark"), box(5, -8, -1, 2, 2, 2, "dark"), box(-5, -10, -5, 10, 1, 10, "dark")], anim="head")
    body = part("body", (0, 0, 0), [box(-7, 0, -4, 14, 12, 8, "iron"), box(-3, 3, -4.5, 6, 5, 1, "fire"), box(-7.5, 10, -4.5, 15, 2, 9, "dark")])
    hammer = [box(-2.5, 10, -1, 2, 10, 2, "wood"), box(-6, 19, -3.5, 9, 6, 7, "dark"), box(-5.5, 20, -4, 8, 4, 8, "iron")]
    arm = part("arm_r", (-8, 2, 0), [box(-4, -2, -3, 5, 13, 6, "iron"), box(-4.5, -3, -3.5, 6, 4, 7, "dark")] + hammer, anim="arm_r")
    arm_l = mirror(part("arm_r", (-8, 2, 0), [box(-4, -2, -3, 5, 13, 6, "iron"), box(-4.5, -3, -3.5, 6, 4, 7, "dark")], anim="arm_r"))
    build("forge_lord", [head, body, arm, arm_l] + legs(12, 12, w=5, mat="dark", x=3.5),
          {"iron": plates((120, 120, 130)), "dark": solid((52, 50, 56), 8), "beard": solid((90, 92, 100), 10), "fire": glow((255, 140, 40, 255)),
           "wood": solid((92, 62, 38), 10)}, [(255, 140, 40, 255)], {"E": (255, 170, 60, 255)}, scale=1.6, shadow=1.2, seed=350, lighting=True)


def lich_king():
    """Rey liche: esqueleto alto con corona, capa y túnica rasgadas, ojos que brillan y báculo con una gema helada."""
    face = ["........", "........", ".EE..EE.", ".EE..EE.", "........", "..TTTT..", "........", "........"]
    head = part("head", (0, -4, 0), [box(-4, -8, -4, 8, 8, 8, "bone", face=face), box(-3, -1, -4, 6, 2, 1, "bone"),
                                      box(-4, -11, -4, 8, 3, 8, "gold", grow=0.4), box(-4, -13, -4, 1, 2, 1, "gem"), box(3, -13, -4, 1, 2, 1, "gem"),
                                      box(-0.5, -14, -4.5, 1, 3, 1, "gem"), box(-4, -8, 2, 8, 9, 2, "hood", grow=0.6)], anim="head")
    body = part("body", (0, -4, 0), [box(-4, 0, -2, 8, 12, 4, "robe"), box(-1, 1, -2.5, 2, 9, 1, "bone"), box(-5, 0, 1, 10, 22, 1, "cape", grow=0.2),
                                     box(-4, 12, -2, 8, 14, 4, "robe", grow=0.5), box(-4, 8, -2.5, 8, 1, 5, "gold", grow=0.2)])
    staff = [box(-1, -12, -5, 1, 26, 1, "wood"), box(-2, -15, -6, 3, 3, 3, "gem"), box(-2.5, -12, -6.5, 4, 1, 4, "gold")]
    arm_r = part("arm_r", (-5, -2, 0), [box(-2, -2, -1.5, 3, 14, 3, "bone"), box(-2.5, -2.5, -2, 4, 5, 4, "robe", grow=0.2)] + staff, anim="arm_r")
    arm_l = mirror(part("arm_r", (-5, -2, 0), [box(-2, -2, -1.5, 3, 14, 3, "bone"), box(-2.5, -2.5, -2, 4, 5, 4, "robe", grow=0.2)], anim="arm_r"))
    leg = lambda n, x, ph: part(n, (x, 10, 0), [box(-1.5, 0, -1.5, 3, 14, 3, "bone")], anim="leg", phase=ph)
    build("lich_king", [head, body, arm_r, arm_l, leg("leg_r", -2, 0), leg("leg_l", 2, 1)],
          {"bone": solid((214, 208, 186), 10), "gold": solid((150, 140, 160), 8), "gem": glow((120, 240, 255, 255)), "robe": cloth((30, 40, 52)),
           "cape": gradient((20, 26, 36), (10, 60, 70)), "hood": cloth((22, 30, 40)), "wood": solid((60, 50, 60))},
          [(120, 240, 255, 255)], {"E": (120, 255, 240, 255), "T": (40, 34, 30, 255)}, scale=1.3, shadow=0.8, seed=210, lighting=True)


def giant_wolf():
    """Lobo gigante: montura rápida de las taigas, con melena clara."""
    face = ["......", ".E..E.", "......"]
    ear = box(-3, -5, -1, 2, 2, 1, "fur")
    head = part("head", (0, 9, -8), [box(-3, -3, -4, 6, 6, 4, "fur", face=face), box(-1.5, 0, -7, 3, 3, 3, "muzzle"), ear, mirror_box(ear)], anim="head")
    body = part("body", (0, 12, 0), [box(-4, -4, -6, 8, 7, 14, "fur"), box(-4.5, -5, -8, 9, 8, 6, "mane")])
    tail = part("tail", (0, 10, 8), [box(-1, 0, -1, 2, 8, 2, "mane")], anim="tail", rot=(40, 0, 0))
    leg = lambda n, x, z, ph: part(n, (x, 15, z), [box(-1.5, 0, -1.5, 3, 9, 3, "fur")], anim="leg", phase=ph)
    build("giant_wolf", [head, body, tail, leg("leg_fr", -2.5, -5, 0), leg("leg_fl", 2.5, -5, 1), leg("leg_br", -2.5, 6, 1), leg("leg_bl", 2.5, 6, 0)],
          {"fur": fur((140, 140, 148)), "mane": fur((220, 220, 228), 0.85), "muzzle": solid((60, 56, 60))},
          legend={"E": (250, 200, 60, 255)}, scale=1.5, shadow=1.0, seed=70)


def void_beetle():
    """Escarabajo del vacío: montura acorazada que trepa paredes."""
    face = ["......", "E....E", "......", "......"]
    mandible = box(-3, 0, -7, 1, 1, 3, "horn")
    head = part("head", (0, 17, -8), [box(-3, -2, -4, 6, 4, 4, "chitin", face=face), mandible, mirror_box(mandible),
                                      box(-0.5, -6, -6, 1, 5, 1, "horn")], anim="head")
    body = part("body", (0, 16, 0), [box(-6, -3, -8, 12, 6, 16, "chitin"), box(-6.5, -5, -7, 13, 2, 14, "shell")])
    legs_ = []
    for i, z in enumerate((-5, 0, 5)):
        legs_.append(part(f"leg_r{i}", (-6, 18, z), [box(-1, 0, -1, 2, 6, 2, "chitin")], anim="leg", phase=i % 2, rot=(0, 0, 25)))
        legs_.append(part(f"leg_l{i}", (6, 18, z), [box(-1, 0, -1, 2, 6, 2, "chitin")], anim="leg", phase=(i + 1) % 2, rot=(0, 0, -25)))
    build("void_beetle", [head, body] + legs_, {"chitin": solid((30, 16, 46)), "shell": plates((40, 18, 70), 3, 2, VOID_GLOW, 0.12),
                                                 "horn": solid((210, 200, 230), 6)},
          glow_colors=[VOID_GLOW], legend={"E": CYAN_GLOW}, scale=1.4, shadow=1.0, seed=71)


def leviathan():
    """Leviatán: serpiente marina mítica. Cabeza con cuernos y cresta, mandíbula con colmillos, ojos que brillan,
    aletas y un cuerpo de 8 segmentos con púas que ondula al nadar (anim "tail" con fase creciente)."""
    eye_color = (90, 255, 230)
    snout_face = ["F.F..F.F", "........", ".N....N."]
    horn = box(-5, -9, -3, 2, 6, 2, "bone")
    head = part("head", (0, -1, 0), [
        box(-5, -4, -10, 10, 7, 10, "scales"),
        box(-3.5, -2, -16, 7, 4, 6, "scales", face=snout_face),
        box(-5.5, -2, -8, 1, 1, 2, "eye"), box(4.5, -2, -8, 1, 1, 2, "eye"),
        horn, mirror_box(horn),
        box(-0.5, -7, -8, 1, 3, 8, "fin"),
    ], [part("jaw", (0, 3, -2), [box(-4.5, 0, -14, 9, 2, 14, "belly"), box(-3.5, -1, -14, 1, 1, 1, "bone"),
                                  box(2.5, -1, -14, 1, 1, 1, "bone")], anim="jaw")], anim="head")
    fin = part("fin_r", (-5, 3, 2), [box(-9, 0, -2, 9, 1, 7, "fin")], anim="wing")
    segs = None
    widths = [9, 8, 7, 6, 5, 4, 3, 2]
    for i in reversed(range(len(widths))):
        w = widths[i]
        boxes = [box(-w / 2, -w / 2, 0, w, w, 8, "scales"), box(-0.5, -w / 2 - 3, 2, 1, 3, 4, "bone")]
        if i == len(widths) - 1:
            boxes.append(box(-0.5, -5, 6, 1, 10, 7, "fin"))
        segs = part(f"seg{i}", (0, 0, 8), boxes, [segs] if segs else [], anim="tail", phase=0.25 * (i + 1))
    body = part("body", (0, 17, -6), [box(-5, -5, 0, 10, 10, 8, "scales"), box(-0.5, -8, 2, 1, 3, 4, "bone")],
                [head, fin, mirror(fin), segs], anim="breathe")
    build("leviathan", [body], {"scales": scales((18, 70, 92), (8, 36, 52)), "belly": solid((120, 190, 170)),
                                "bone": solid((225, 215, 185), 6), "fin": gradient((40, 150, 160), (10, 60, 80)), "eye": glow(eye_color)},
          glow_colors=[eye_color], legend={"F": (240, 240, 230, 255), "N": (5, 20, 30, 255)}, scale=1.0, shadow=0.0, seed=74, lighting=True)


def leviathan_hatchling():
    """Cría de leviatán: serpiente marina pequeña con cuernitos, aletas para andar y cola que ondula."""
    eye_color = (90, 255, 230)
    horn = box(-2, -5, -2, 1, 2, 1, "bone")
    head = part("head", (0, -1, -3), [box(-2, -3, -5, 4, 4, 5, "scales", face=["......", ".E..E.", "......"]),
                                      box(-1, -1, -7, 2, 2, 2, "scales"), box(-2.5, -2, -4, 1, 1, 1, "eye"), box(1.5, -2, -4, 1, 1, 1, "eye"),
                                      horn, mirror_box(horn), box(0, -4, -4, 0, 2, 4, "fin")], anim="head")
    fin = lambda n, z, ph: part(n, (-2, 2, z), [box(-3, 0, -1, 3, 1, 3, "fin")], anim="leg", phase=ph)
    segs = None
    for i in reversed(range(4)):
        w = 4 - i
        boxes = [box(-w / 2, -w / 2, 0, w, w, 4, "scales"), box(0, -w / 2 - 1, 1, 0, 1, 2, "bone")]
        if i == 3:
            boxes.append(box(0, -3, 3, 0, 6, 4, "fin"))
        segs = part(f"seg{i}", (0, 0, 4), boxes, [segs] if segs else [], anim="tail", phase=0.25 * (i + 1))
    front, back = fin("fin_fr", -1, 0), fin("fin_br", 2, 1)
    body = part("body", (0, 20, -2), [box(-2.5, -2, -3, 5, 4, 7, "scales"), box(-1.5, 1, -2, 3, 1, 5, "belly")],
                [head, front, mirror(front), back, mirror(back), segs], anim="breathe")
    build("leviathan_hatchling", [body], {"scales": scales((30, 110, 130), (12, 52, 70)), "belly": solid((150, 210, 190)),
                                          "bone": solid((230, 220, 190), 6), "fin": gradient((60, 190, 190), (20, 80, 100)),
                                          "eye": glow(eye_color)},
          glow_colors=[eye_color], legend={"E": (5, 20, 30, 255)}, scale=1.0, shadow=0.5, seed=75, lighting=True)


ELEMENTAL_DRAGONS = {
    # escamas, línea entre escamas, vientre, membrana (arriba, abajo), cuernos, púas, ojos
    "fire": ((150, 32, 20), (88, 16, 10), (232, 168, 72), ((206, 76, 32), (110, 22, 10)), (58, 40, 30), (40, 20, 14), (255, 200, 40)),
    "ice": ((204, 230, 246), (128, 178, 214), (242, 250, 255), ((156, 214, 242), (78, 140, 200)), (236, 246, 255), (104, 168, 220), (80, 200, 255)),
    "lightning": ((52, 46, 92), (28, 24, 60), (132, 112, 204), ((96, 62, 176), (38, 20, 90)), (30, 30, 42), (172, 132, 255), (206, 176, 255)),
}


def elemental_dragon(element):
    """Dragón elemental (ideas de Ice and Fire, modelo propio): cuello en 3 segmentos, alas con dedo y membrana que se pliegan,
    cola de 5 segmentos con remate según el elemento, cuernos/cresta distintos para fuego, hielo y rayo."""
    scale_c, line, belly_c, (mem_top, mem_bottom), horn_c, spike_c, eye_c = ELEMENTAL_DRAGONS[element]
    eyes = [".......", "E.....E", "......."]
    # Cabeza: cráneo, hocico, mandíbula que se abre al atacar; adornos según el elemento.
    head_boxes = [box(-3.5, -3, -7, 7, 6, 7, "scale", face=eyes), box(-2.5, -2, -12, 5, 3, 5, "scale"),
                  box(-2, -2.5, -12, 1, 1, 1, "horn"), box(1, -2.5, -12, 1, 1, 1, "horn"),
                  box(-4, -1, -5, 1, 1, 1, "eye"), box(3, -1, -5, 1, 1, 1, "eye")]
    if element == "fire":   # cuernos largos curvados hacia atrás
        horn = [box(-3.5, -4, -2, 2, 2, 5, "horn"), box(-3, -5, 3, 1, 2, 4, "horn")]
    elif element == "ice":  # cresta de púas y gorguera
        horn = [box(-2.5, -5, -3, 1, 2, 6, "spike"), box(-3.5, -2, 0, 0, 4, 5, "membrane")]
        head_boxes.append(box(0, -7, -6, 0, 4, 8, "membrane"))
    else:                   # dos pares de cuernos rectos con punta brillante
        horn = [box(-3, -5, -1, 1, 1, 6, "horn"), box(-3, -5, 5, 1, 1, 1, "spike"), box(-4, -2, 0, 1, 1, 4, "horn")]
    head_boxes += horn + [mirror_box(b) for b in horn]
    jaw = part("jaw", (0, 2, -6), [box(-2.5, 0, -6, 5, 2, 6, "belly"), box(-2, -1, -6, 1, 1, 1, "horn"), box(1, -1, -6, 1, 1, 1, "horn")], anim="jaw")
    head = part("head", (0, -1, -6), head_boxes, [jaw], anim="head", rot=(28, 0, 0))
    neck2 = part("neck2", (0, -1, -5), [box(-2.5, -2.5, -6, 5, 5, 6, "scale"), box(-0.5, -4, -5, 1, 2, 3, "spike"),
                                         box(-2, 2, -6, 4, 1, 6, "belly")], [head], anim="neck", phase=0.5, rot=(-14, 0, 0))
    neck1 = part("neck1", (0, -2, -8), [box(-3, -3, -6, 6, 6, 6, "scale"), box(-0.5, -5, -5, 1, 2, 3, "spike"),
                                         box(-2.5, 2.5, -6, 5, 1, 6, "belly")], [neck2], anim="neck", rot=(-16, 0, 0))
    # Alas: hueso del brazo + membrana; la punta (dedo) se pliega aparte.
    tip = part("wingtip_r", (-14, 0, 0), [box(-12, -0.5, -0.5, 12, 1, 1, "bone"), box(-12, 0, 0, 12, 0, 11, "membrane"),
                                          box(-13, -0.5, -0.5, 1, 1, 1, "horn")], anim="dragon_tip")
    wing = part("wing_r", (-4.5, -4, -5), [box(-14, -1, -1, 14, 2, 2, "bone"), box(-14, 0, 0, 14, 0, 13, "membrane")], [tip], anim="dragon_wing")
    # Patas largas (muslo, pierna y pie con garras); las traseras, más gruesas. Del cuerpo (y=13) al suelo (y=24).
    def leg(name, z, thick, phase):
        t = thick
        return part(name, (-4, 3, z), [box(-t / 2 - 0.5, -2, -t / 2 - 0.5, t + 1, 7, t + 1, "scale"), box(-t / 2, 5, -t / 2, t, 5, t, "scale"),
                                       box(-2, 10, -3.5, 4, 1, 5, "scale"), box(-2, 10, -4.5, 1, 1, 1, "horn"),
                                       box(-0.5, 10, -4.5, 1, 1, 1, "horn"), box(1, 10, -4.5, 1, 1, 1, "horn")], anim="leg", phase=phase)
    front = leg("leg_fr", -6, 3, 0.0)
    back = leg("leg_br", 6, 4, 1.0)
    # Cola en 5 segmentos que se balancean con retraso; remate por elemento.
    seg = None
    for i in reversed(range(5)):
        w = 6 - i
        boxes = [box(-w / 2, -w / 2, 0, w, w, 7, "scale"), box(-0.5, -w / 2 - 2, 2, 1, 2, 2, "spike")]
        if i == 4:
            if element == "fire":
                boxes.append(box(-3, -0.5, 6, 6, 1, 4, "membrane"))
            elif element == "ice":
                boxes += [box(-0.5, -4, 4, 1, 3, 4, "spike"), box(-3, -0.5, 6, 2, 1, 3, "spike"), box(1, -0.5, 6, 2, 1, 3, "spike")]
            else:
                boxes.append(box(-0.5, -1, 6, 1, 3, 5, "spike"))
        seg = part(f"tail{i}", (0, -1 if i == 0 else 0, 9 if i == 0 else 7), boxes, [seg] if seg else [], anim="tail", phase=0.2 * (i + 1))
    spikes = [box(-0.5, -7, z, 1, 2, 2, "spike") for z in range(-8, 9, 4)]
    body = part("body", (0, 10, 0), [box(-5, -5, -9, 10, 10, 18, "scale"), box(-4, 4, -8, 8, 2, 16, "belly")] + spikes,
                [neck1, wing, mirror(wing), front, mirror(front), back, mirror(back), seg], anim="breathe")
    spike_mat = glow(spike_c) if element == "lightning" else solid(spike_c, 8)
    build(f"{element}_dragon", [body], {"scale": scales(scale_c, line), "belly": solid(belly_c, 8), "membrane": gradient(mem_top, mem_bottom),
                                        "bone": solid(tuple(int(c * 0.8) for c in scale_c), 6), "horn": solid(horn_c, 6), "spike": spike_mat,
                                        "eye": glow(eye_c)},
          glow_colors=[eye_c] + ([spike_c] if element == "lightning" else []), legend={"E": (20, 10, 10, 255)},
          scale=2.2, shadow=2.2, follow_pitch=True, seed=90 + len(element), lighting=True)


# Criaturas por dimensión (entity/DimensionMobs): 4 cuerpos con la paleta y los adornos de cada una.
# id: (cuerpo, color principal, secundario, brillo, adorno)
DIMENSION_MOBS = {
    "grave_wraith": ("floater", (54, 66, 66), (24, 30, 30), (140, 250, 230), "hood"),
    "highland_troll": ("brute", (106, 112, 88), (70, 64, 46), (230, 200, 90), "tusks"),
    "thorn_stalker": ("stalker", (46, 90, 30), (110, 70, 30), (160, 230, 70), "thorns"),
    "ember_imp": ("floater", (140, 42, 16), (60, 20, 10), (255, 180, 50), "horns"),
    "basalt_brute": ("brute", (58, 54, 56), (30, 28, 30), (255, 120, 30), "cracks"),
    "soul_crawler": ("crawler", (66, 46, 34), (36, 26, 20), (80, 230, 245), "skull"),
    "ender_crawler": ("crawler", (26, 16, 40), (12, 8, 20), (210, 130, 255), "crystal"),
    "end_sentinel": ("brute", (232, 228, 176), (138, 80, 192), (220, 160, 255), "crystal"),
    "chorus_wisp": ("floater", (138, 90, 138), (90, 50, 90), (245, 200, 245), "petals"),
    "void_prowler": ("stalker", (36, 16, 58), (18, 8, 30), (200, 110, 255), "crystal"),
    "ashen_brute": ("brute", (74, 68, 72), (40, 36, 40), (220, 210, 200), "cracks"),
    "prism_wisp": ("floater", (112, 216, 240), (60, 140, 200), (255, 255, 255), "crystal"),
    "drake_warrior": ("brute", (122, 42, 24), (224, 160, 48), (255, 200, 60), "horns"),
    "wyrmling": ("stalker", (160, 48, 24), (240, 192, 64), (255, 220, 80), "horns"),
    "scale_shaman": ("floater", (90, 26, 64), (255, 128, 64), (255, 160, 60), "hood"),
    "echo_crawler": ("crawler", (10, 30, 38), (20, 60, 70), (48, 208, 224), "crystal"),
    "sculk_horror": ("brute", (12, 32, 48), (20, 50, 60), (64, 240, 224), "tendrils"),
    "resonant_wisp": ("floater", (26, 58, 74), (14, 30, 40), (154, 248, 255), "tendrils"),
    "storm_harpy": ("floater", (106, 106, 138), (60, 60, 90), (240, 224, 96), "wings"),
    "cloud_ram": ("stalker", (240, 240, 248), (160, 176, 208), (200, 220, 255), "horns"),
    "frost_sprite": ("floater", (208, 240, 255), (80, 144, 208), (180, 240, 255), "crystal"),
    "abyss_angler": ("stalker", (16, 32, 42), (10, 20, 26), (96, 255, 208), "lure"),
    "coral_brute": ("brute", (192, 64, 96), (240, 160, 64), (255, 200, 120), "coral"),
    "cemetery_ghost": ("floater", (216, 232, 240), (150, 190, 205), (200, 255, 250), "tendrils"),
    "trench_crab": ("crawler", (106, 42, 26), (240, 112, 64), (255, 220, 120), "claws"),
}


def dimension_mob(name):
    body, main, second, shine, extra = DIMENSION_MOBS[name]
    eyes4 = ["........", "........", ".EE..EE.", "........"]
    deco = []

    def ornaments(px, py, pz):
        """Adorno sobre la cabeza/lomo según la criatura (cajas relativas al punto dado)."""
        if extra == "horns":
            h = box(px - 3, py - 3, pz, 1, 3, 1, "extra")
            return [h, mirror_box(h)]
        if extra == "tusks":
            t = box(px - 2.5, py + 1, pz - 1, 1, 2, 1, "extra")
            return [t, mirror_box(t)]
        if extra == "crystal":
            return [box(px - 1, py - 4, pz, 2, 4, 2, "glow"), box(px + 1, py - 2, pz + 2, 1, 2, 1, "glow")]
        if extra in ("thorns", "coral"):
            return [box(px - 2, py - 2, pz, 1, 2, 1, "extra"), box(px + 1, py - 3, pz + 1, 1, 3, 1, "extra"), box(px - 0.5, py - 2, pz + 3, 1, 2, 1, "extra")]
        if extra == "cracks":
            return [box(px - 2, py - 1, pz, 4, 1, 1, "glow")]
        if extra == "lure":
            return [box(px - 0.5, py - 4, pz - 2, 1, 4, 1, "extra"), box(px - 1, py - 6, pz - 4, 2, 2, 2, "glow")]
        if extra == "skull":
            return [box(px - 2, py - 3, pz, 4, 3, 3, "bone")]
        return []

    if body == "stalker":
        face = ["......", ".E..E.", "......"]
        head = part("head", (0, 13, -7), [box(-3, -3, -5, 6, 6, 5, "main", face=face), box(-2, 0, -8, 4, 3, 3, "second")]
                    + ornaments(0, -3, -3), anim="head")
        torso = part("body", (0, 14, 0), [box(-4, -3.5, -6, 8, 7, 13, "main"), box(-3, 3, -5, 6, 1, 11, "second")] + ornaments(0, -3.5, -4))
        tail = part("tail", (0, 12, 7), [box(-1, -1, 0, 2, 2, 8, "second")], anim="tail", rot=(-20, 0, 0))
        leg = lambda n, x, z, ph: part(n, (x, 17, z), [box(-1.5, 0, -1.5, 3, 7, 3, "main"), box(-2, 6, -2.5, 4, 1, 4, "second")], anim="leg", phase=ph)
        parts = [head, torso, tail, leg("leg_fr", -2.5, -4, 0), leg("leg_fl", 2.5, -4, 1), leg("leg_br", -2.5, 5, 1), leg("leg_bl", 2.5, 5, 0)]
        scale, shadow = 1.0, 0.6
    elif body == "brute":
        head = part("head", (0, -2, -1), [box(-4, -8, -4, 8, 8, 8, "main", face=["........", "........", "........", ".EE..EE.", "........", "........"]),
                                           box(-3, -2, -5, 6, 3, 1, "second")] + ornaments(0, -8, -1), anim="head")
        torso = part("body", (0, -2, 0), [box(-6, 0, -3, 12, 13, 7, "main"), box(-5, 2, -4, 10, 6, 1, "second"), box(-6.5, 12, -3.5, 13, 2, 8, "second")]
                     + ornaments(0, 0, 2))
        arm = part("arm_r", (-7, 0, 0), [box(-4, -2, -2.5, 5, 16, 5, "main"), box(-4.5, 12, -3, 6, 4, 6, "second")], anim="arm_r")
        leg = part("leg_r", (-3, 12, 0), [box(-2.5, 0, -2.5, 5, 12, 5, "second")], anim="leg")
        parts = [head, torso, arm, mirror(arm), leg, mirror(leg)]
        scale, shadow = 1.25, 0.9
    elif body == "floater":
        head = part("head", (0, 2, 0), [box(-3.5, -7, -3.5, 7, 7, 7, "main", face=["......."[:7], "......."[:7], ".EE.EE.", ".......", "......."]),
                                         ] + ornaments(0, -7, -1), anim="head")
        if extra == "hood":
            head["boxes"].append(box(-4, -8, -3, 8, 8, 8, "second"))
        robe = part("body", (0, 2, 0), [box(-4, 0, -2.5, 8, 10, 5, "second"), box(-3, 10, -2, 6, 5, 4, "second"), box(-2, 15, -1.5, 4, 3, 3, "main")],
                    anim="cape")
        arm = part("arm_r", (-5, 2, 0), [box(-2, -1, -1, 2, 10, 2, "main")], anim="arm_r")
        parts = [head, robe, arm, mirror(arm)]
        if extra == "wings":
            w = part("wing_r", (-3, 3, 2), [box(-12, 0, 0, 12, 1, 6, "second")], anim="wing")
            parts += [w, mirror(w)]
        elif extra in ("tendrils", "petals"):
            for i, x in enumerate((-3, 0, 3)):
                parts.append(part(f"tendril{i}", (x, 18, 0), [box(-0.5, 0, -0.5, 1, 5, 1, "glow" if extra == "tendrils" else "extra")], anim="tendril", phase=i * 0.6))
        orb = part("orb", (0, 2, 0), [], anim="bob")
        orb["children"] = parts
        parts = [orb]
        scale, shadow = 1.0, 0.4
    else:  # crawler: cuerpo bajo y ancho con 6 patas
        head = part("head", (0, 18, -7), [box(-3.5, -3, -5, 7, 5, 5, "main", face=["........"[:7], ".E.E.E."[:7], "......."[:7]])] + ornaments(0, -3, -3),
                    anim="head")
        torso = part("body", (0, 18, 2), [box(-6, -3, -8, 12, 5, 16, "main"), box(-5, -4, -6, 10, 1, 12, "second")] + ornaments(0, -4, 0))
        parts = [head, torso]
        for i, z in enumerate((-5, 1, 7)):
            parts.append(part(f"leg_r{i}", (-6, 18, z), [box(-10, -1, -1, 10, 2, 2, "second")], anim="leg", phase=i % 2, rot=(0, (i - 1) * 25, -30)))
            parts.append(part(f"leg_l{i}", (6, 18, z), [box(0, -1, -1, 10, 2, 2, "second")], anim="leg", phase=(i + 1) % 2, rot=(0, -(i - 1) * 25, 30)))
        if extra == "claws":
            claw = part("claw_r", (-4, 18, -8), [box(-3, -2, -6, 3, 3, 6, "extra"), box(-3, -3, -8, 3, 2, 3, "extra")], anim="arm_r")
            parts += [claw, mirror(claw)]
        scale, shadow = 1.0, 0.8
    build(name, parts, {"main": scales(main, second) if body in ("stalker", "crawler") else plates(main, 3, 2, shine + (255,), 0.06),
                        "second": solid(second, 8), "extra": solid(tuple(min(255, c + 60) for c in second), 8), "glow": glow(shine + (255,)),
                        "bone": solid((220, 220, 200), 6)},
          [shine + (255,)], {"E": shine + (255,)}, scale=scale, shadow=shadow, seed=200 + len(name), lighting=True)


def abyssal_manta():
    """Manta abisal: montura submarina plana con alas que ondulan y cola larga."""
    body = part("body", (0, 21, 0), [box(-5, -2, -7, 10, 3, 13, "skin"), box(-3, -1, -9, 6, 2, 2, "skin")], anim="bob")
    horn = part("horn_r", (-2, 21, -9), [box(-1, -1, -3, 1, 1, 3, "belly")])
    wing = part("wing_r", (-5, 21, -1), [box(-11, -1, -5, 11, 1, 10, "skin"), box(-16, -1, -2, 5, 1, 5, "skin")], anim="wing")
    tail = part("tail", (0, 21, 6), [box(-0.5, -0.5, 0, 1, 1, 14, "belly")], anim="tail")
    build("abyssal_manta", [body, horn, mirror(horn), wing, mirror(wing), tail],
          {"skin": spotted((20, 48, 107), (43, 196, 184), 0.05), "belly": solid((200, 230, 235))},
          glow_colors=[(43, 196, 184)], scale=1.6, shadow=0.6, seed=73)


def cave_mobs():
    """Criaturas de las cuevas raras: bruto de magnetita, reptador tóxico y acechador primitivo."""
    # Bruto: gólem de magnetita con un imán de herradura en la cabeza y otro que le sirve de corazón.
    blue, eye = (120, 190, 255, 255), {"E": (150, 215, 255, 255), "D": (18, 22, 32, 255)}
    head = part("head", (0, -3, -2), [box(-3.5, -7, -4, 7, 7, 7, "rock", face=["DDDDDDD", "DEEDEED", "DDDDDDD"]), box(-3, -2, -5, 6, 2, 1, "iron"),
                                      box(-5, -7, -2, 10, 3, 3, "red", 0.1), box(-6, -13, -2, 3, 7, 3, "red"), box(3, -13, -2, 3, 7, 3, "red"),
                                      box(-6, -16, -2, 3, 3, 3, "steel"), box(3, -16, -2, 3, 3, 3, "steel")], anim="head")
    body = part("body", (0, -3, 0), [box(-7, 0, -4, 14, 9, 8, "rock"), box(-4.5, 9, -3, 9, 5, 6, "iron"), box(-3, 2, -5, 6, 6, 1, "iron"), box(-1.5, 3.5, -5.5, 3, 3, 1, "glow"),
                                     box(-5, -3, 1, 2, 4, 2, "crystal"), box(2, -5, 2, 2, 6, 2, "crystal"), box(-1, -2, 3, 2, 3, 2, "crystal")])
    arm = part("arm_r", (-8, -1, 0), [box(-5, -3, -3.5, 6, 6, 7, "rock"), box(-4, 3, -2.5, 4, 5, 5, "iron"), box(-5.5, 8, -3.5, 7, 7, 7, "rock"),
                                      box(-5, 15, -3, 6, 1, 6, "red"), box(-4, -5, -1, 2, 3, 2, "crystal")], anim="arm_r")
    leg = part("leg_r", (-3.5, 11, 0), [box(-2, -1, -2, 4, 6, 4, "iron"), box(-3.5, 5, -3.5, 6, 8, 7, "rock")], anim="leg")
    build("lodestone_brute", [head, body, arm, mirror(arm), leg, mirror(leg)],
          {"rock": rocky((78, 88, 110), blue, 0.68), "iron": riveted((66, 72, 86)), "red": solid((186, 40, 42), 6, 0.85), "steel": riveted((196, 204, 216)),
           "crystal": gradient((190, 222, 255), (70, 100, 160)), "glow": glow(blue)},
          [blue, eye["E"]], eye, scale=1.25, shadow=0.9, seed=215)

    # Reptador: caparazón en placas con bolsas de veneno y seis patas articuladas.
    ooze = (190, 255, 70, 255)
    head = part("head", (0, 18, -6), [box(-3, -3, -5, 6, 5, 5, "shell", face=["......", "E.EE.E", "......", ".E..E."]), box(-2, -4, -4, 4, 1, 4, "plate"),
                                      box(-3, 1, -8, 1, 2, 4, "fang"), box(2, 1, -8, 1, 2, 4, "fang"), box(-2, 2, -6, 1, 2, 1, "ooze"), box(1, 2, -6, 1, 2, 1, "ooze")], anim="head")
    body = part("body", (0, 18, 0), [box(-4, -3, -6, 8, 5, 7, "shell"), box(-6, -5, 1, 12, 7, 10, "shell"), box(-3.5, -4, -5, 7, 1, 5, "plate"),
                                     box(-5, -6, 1, 10, 1, 3, "plate"), box(-4, -6, 8, 8, 1, 3, "plate"), box(-3, -4, 11, 6, 5, 2, "plate"),
                                     box(-4, -9, 3, 4, 4, 4, "sac"), box(1, -8, 5, 3, 3, 3, "sac"), box(-1, -7.2, 8.4, 2, 2, 2, "sac"), box(1, -7, 2, 2, 2, 2, "sac")])
    legs6 = []
    for i, (z, turn) in enumerate(((-4, -30), (0, 0), (4, 28))):
        shin = part("shin", (-7, 0, 0), [box(-10, -0.5, -0.5, 10, 1, 1, "claw"), box(-3, -1, -1, 4, 2, 2, "plate", 0.2)], rot=(0, 0, -82))
        leg = part(f"leg_{i}_r", (-3.5, 17, z), [box(-8, -1, -1, 8, 2, 2, "shell")], [shin], anim="leg", phase=i % 2, rot=(0, turn, 24))
        legs6 += [leg, mirror(leg)]
    build("toxic_crawler", [head, body] + legs6,
          {"shell": hide((52, 66, 36), (84, 104, 50), (120, 128, 74), texture="scales"), "plate": rocky((58, 70, 40), ooze, 0.72), "claw": gradient((60, 66, 40), (24, 28, 16)),
           "fang": gradient((226, 218, 168), (150, 130, 80)), "ooze": glow(ooze), "sac": spotted((150, 226, 48), ooze, 0.35)},
          [ooze], {"E": ooze}, scale=1.0, shadow=0.8, seed=213)

    # Acechador: felino de colmillos largos, melena y rayas.
    amber = (255, 190, 60, 255)
    ear, fang = box(-3.5, -6, -3, 2, 2, 1, "coat"), box(-2, 2, -8.8, 1, 4, 1, "fang")
    head = part("head", (0, 12, -7), [box(-3.5, -4, -6, 7, 7, 6, "coat", face=["..D.D..", "D.D.D.D", "EK...KE", "C.....C", "CC...CC", "CC...CC"]), box(-2, -1, -9, 4, 3, 3, "cream"), box(-1, -1.4, -9.3, 2, 1, 1, "nose"),
                                      box(-4.5, -5, -2, 9, 9, 3, "mane", 0.25), ear, mirror_box(ear), fang, mirror_box(fang)],
                [part("jaw", (0, 2, -5), [box(-1.5, 0, -3.5, 3, 1, 4, "cream")], anim="jaw")], anim="head")
    torso = part("body", (0, 13, 0), [box(-4.5, -4.5, -7, 9, 8, 8, "coat"), box(-4, -3.5, 1, 8, 7, 7, "coat"), box(-1.5, -6, -6, 3, 2, 9, "mane"), box(-3.5, 3, -6, 7, 1, 13, "cream")])
    tail = part("tail", (0, 11, 7), [box(-1, -1, 0, 2, 2, 7, "coat")], [part("tuft", (0, 0, 7), [box(-1.5, -1.5, 0, 3, 3, 4, "mane")], anim="tail", rot=(20, 0, 0))], anim="tail", rot=(-35, 0, 0))

    def paw(name, x, z, phase, w):
        return part(name, (x, 14, z), [box(-w / 2, -1, -2, w, 6, 4, "coat"), box(-1.5, 5, -1.5, 3, 3, 3, "coat"), box(-2, 8, -3, 4, 2, 5, "cream")]
                    + [box(cx, 9, -4, 1, 1, 1, "claw") for cx in (-2, -0.5, 1)], anim="leg", phase=phase)
    build("primal_stalker", [head, torso, tail, paw("leg_fr", -3, -4, 0, 4), paw("leg_fl", 3, -4, 1, 4), paw("leg_br", -2.5, 5, 1, 4), paw("leg_bl", 2.5, 5, 0, 4)],
          {"coat": hide((142, 92, 44), (186, 134, 72), (222, 194, 146), (74, 44, 24), "fur"), "cream": fur((226, 204, 162), 0.9), "mane": fur((96, 54, 30), 0.72),
           "fang": gradient((250, 244, 220), (206, 186, 140)), "claw": solid((44, 34, 30), 6), "nose": solid((122, 66, 58), 6)},
          [amber], {"E": amber, "K": (30, 20, 14, 255), "D": (74, 44, 24, 255), "C": (226, 204, 162, 255)}, scale=1.0, shadow=0.6, seed=214)


def raptor():
    """Raptor de las cuevas primitivas: dos patas, cola larga de contrapeso, hocico con dientes, plumas y garra de hoz."""
    face = ["......", "EK..KE", "......", "......", "......"]
    teeth = [box(-1.5, -1, z, 3, 1, 1, "tooth") for z in (-4.9, -2.9)]
    jaw = part("jaw", (0, -1, -5), [box(-1.5, 0, -5, 3, 1, 5, "belly")] + teeth, anim="jaw")
    head = part("head", (0, -7, -3), [box(-2.5, -4, -5, 5, 5, 6, "skin", face=face), box(-1.5, -3, -10, 3, 2, 5, "snout"), box(-2.5, -5, -4, 1, 1, 4, "ridge"), box(1.5, -5, -4, 1, 1, 4, "ridge"),
                                      box(-1, -6, -2, 2, 2, 5, "crest"), box(-0.5, -8, 1, 1, 3, 4, "crest")], [jaw], anim="head")
    neck = part("neck", (0, 9, -7), [box(-1.5, -8, -3, 3, 9, 4, "skin"), box(-0.5, -8, 1, 1, 6, 2, "crest")], [head], rot=(20, 0, 0))
    body = part("body", (0, 11, 0), [box(-3.5, -4, -8, 7, 8, 14, "skin"), box(-2.5, 4, -7, 5, 1, 11, "belly"), box(-0.5, -5, -6, 1, 1, 11, "ridge")])
    tip = part("tail_tip", (0, 0, 9), [box(-1, -1, 0, 2, 2, 9, "skin"), box(-3, -0.5, 4, 6, 1, 7, "crest")], anim="tail")
    tail = part("tail", (0, 9, 6), [box(-2, -2, 0, 4, 4, 9, "skin")], [tip], anim="tail")
    arm = part("arm_r", (-3.5, 12, -7), [box(-1, 0, -1, 1, 5, 2, "skin"), box(-1, 5, -2, 1, 2, 2, "claw"), box(-1.3, 2, 0.5, 1, 3, 3, "crest")])
    leg = part("leg_r", (-3, 12, 2), [box(-2, 0, -2, 3, 6, 5, "skin"), box(-1.5, 6, 1, 2, 5, 2, "snout"), box(-2, 11, -3, 3, 1, 5, "snout"),
                                      box(-2, 11.2, -4, 1, 1, 1, "claw"), box(0, 11.2, -4, 1, 1, 1, "claw"), box(-0.5, 9, -2, 1, 2, 2, "claw")], anim="leg")
    build("raptor", [neck, body, tail, arm, mirror(arm), leg, mirror(leg)],
          {"skin": hide((48, 82, 50), (98, 136, 66), (206, 194, 140), (30, 50, 36)), "snout": hide((66, 96, 54), (112, 144, 74), (190, 182, 128)), "belly": scales((222, 206, 160), (190, 168, 120)),
           "ridge": solid((36, 56, 38), 6), "crest": gradient((240, 150, 44), (150, 40, 34)), "tooth": rope((250, 246, 226), lambda x, y, fw, fh: (x + y) % 2 == 0), "claw": solid((44, 38, 36), 6)},
          legend={"E": (255, 200, 40, 255), "K": (24, 20, 16, 255)}, scale=1.35, shadow=0.7, follow_pitch=True, seed=340)


DRAGON = ["E.....E.E.....E", "EE...EEEEE...EE", "EEE..EGEGE..EEE", "EEEE..EEE..EEEE", "EEEEE.EEE.EEEEE", "EEEEEEEEEEEEEEE", ".E.EEEGGGEEE.E.", "...E.EGGGE.E...",
          ".....EGGGE.....", "......EEE...E..", ".......EE..EEE.", "........EEEE..."]


def vessels():
    """Barcos y aeronaves (no son criaturas: los dibuja VesselRenderer). Proa hacia -z, quilla en y=24; 1 px = scale/16 bloques."""
    crimson, gold, cream, iron = (152, 32, 40), (226, 178, 72), (236, 226, 204), (92, 98, 110)
    legend = {"E": (*crimson, 255), "G": (*gold, 255)}
    ladder = rope((150, 122, 82), lambda x, y, fw, fh: x in (0, fw - 1) or y % 4 == 0)
    wood = {"hull": planking((122, 82, 48)), "strake": planking((122, 82, 48), stripe={1: crimson, 2: gold}), "deck": planking((176, 136, 86)), "trim": planking((82, 54, 32)),
            "mast": planking((134, 94, 56), 2), "sail": canvas(cream), "striped": canvas(cream, crimson), "crate": planking((166, 124, 74)), "flag": canvas(crimson), "gold": riveted(gold),
            "iron": riveted(iron), "ladder": ladder, "lamp": lambda rng: lambda f, x, y, fw, fh: (255, 214, 110, 255) if 0 < y < fh - 1 else (*iron, 255),
            "glass": lambda rng: lambda f, x, y, fw, fh: (*gold, 255) if x in (0, fw - 1) or y in (0, fh - 1) or f not in ("front", "back") else (255, 206, 104, 255),
            "jib": lambda rng: lambda f, x, y, fw, fh: (lambda t: None if t > y * fw / fh else shade(jitter(rng, cream, 4), 0.9 if t > y * fw / fh - 1 or y % 7 == 6 else 1.12))(fw - 1 - x if f == "left" else x),
            "wicker": wicker((184, 142, 84)), "bag": canvas((190, 164, 112)), "gore": gores(cream, crimson, cream), "gore_tip": gores(cream, crimson, crimson),
            "stay": rope((120, 92, 58), lambda x, y, fw, fh: abs(y / fh - x / fw) < 0.055 or abs(1 - y / fh - x / fw) < 0.055)}

    def mast(name, z, height, width, w, sail, nest):
        """Palo con verga, vela hinchada en tres tramos, gallardete, obenques a las bordas y, en el mayor, la cofa."""
        tall, run = height - 16, height - 11
        lean = math.degrees(math.atan2(w / 2 - 1, run))
        shroud = part("shroud_r", (-w / 2, -5, 0), [box(0, -round(math.hypot(w / 2 - 1, run)), 1, 0, round(math.hypot(w / 2 - 1, run)), 6, "ladder")], rot=(0, 0, lean))
        boxes = [box(-1, -height, -1, 2, height, 2, "mast"), box(-width // 2 - 1, -height + 4, -2.5, width + 2, 1, 2, "trim"),
                 box(-width // 2, -height + 5, -2, width, 3, 1, "sail"), box(-width // 2, -14, -2, width, 3, 1, "sail"),
                 dict(box(-width // 2, -height + 8, -3, width, tall - 6, 1, sail, face=DRAGON if sail == "sail" and width > 30 else None), both=True),
                 box(0, -height - 3, 1, 0, 3, 8, "flag"), box(-1, -height - 4, -1, 2, 1, 2, "gold")]
        return part(name, (0, 18, z), boxes + ([box(-3, -height + 1, -3, 6, 2, 6, "trim")] if nest else []), [shroud, mirror(shroud)])

    def ship(name, w, length, scale, masts, shadow, seed, castle):
        h, half, big = w // 2, length // 2, castle > 5
        side, rail = box(-h, -10, -half + 2, 2, 7, length - 6, "strake"), box(-h - 0.5, -11, -half + 2, 3, 1, length - 6, "trim")
        wale = box(-h - 0.5, -6, -half + 2, 1, 1, length - 6, "trim")
        windows = [box(x, -8 - castle, half - 0.5, 3, 4, 1, "glass") for x in ((-8, -4, 1, 5) if big else (-5, 2))]
        hull = part("hull", (0, 24, 0), [
            box(-h + 2, -3, -half, w - 4, 3, length, "hull"), side, twin(side), rail, twin(rail), wale, twin(wale),
            box(-h + 2, -6, -half + 2, w - 4, 1, length - 4, "deck"), box(-h + 2, -11, -half - 2, w - 4, 8, 4, "hull"), box(-h + 5, -12, -half - 6, w - 10, 8, 4, "hull"),
            box(-2, -12, -half - 9, 4, 7, 3, "hull"), box(-1, -14, -half - 10, 2, 12, 2, "trim"), box(-h + 1.5, -12, -half - 2.5, w - 3, 1, 5, "trim"), box(-h + 4.5, -13, -half - 6.5, w - 9, 1, 5, "trim"),
            box(-h, -10 - castle, half - 4, w, 7 + castle, 4, "hull"), box(-h - 1, -11 - castle, half - 5, w + 2, 1, 6, "trim"), box(-h - 0.5, -5 - castle // 2, half - 0.5, w + 1, 1, 1, "gold"),
            box(-1, -8, half, 2, 8, 3, "trim"), box(-1, -15 - castle, half - 2, 2, 4, 2, "lamp"), box(-4, -10, half - 10, 8, 4, 5, "crate"), *windows],
            [part("bowsprit", (0, -13, -half - 6), [box(-1, -1, -14, 2, 2, 14, "mast"), box(-1, -1, -15, 2, 2, 1, "gold", 0.2)], rot=(-18, 0, 0))]
            + ([part("figurehead", (0, -13, -half - 9), [box(-1.5, -3, -4, 3, 6, 4, "gold"), box(-2, -5, -7, 4, 3, 5, "gold"), box(-1, -4, -10, 2, 2, 3, "gold"), box(-2, -7, -3, 1, 2, 3, "gold"), box(1, -7, -3, 1, 2, 3, "gold")])]
               if big else [part("jib", (0, -14, -half - 14), [box(0, -24, 0, 0, 24, 20, "jib")])]))
        build(name, [hull] + [mast(f"mast_{i}", z, tall, wide, w, "sail" if big else "striped", big and i == 1) for i, (z, tall, wide) in enumerate(masts)],
              wood, legend=legend, scale=scale, shadow=shadow, seed=seed)

    ship("sloop", 18, 38, 2.0, [(-4, 42, 28)], 1.6, 401, 2)
    ship("galleon", 22, 54, 2.8, [(-16, 40, 28), (2, 50, 36), (14, 34, 22)], 2.6, 402, 7)

    side, rail, bag = box(-8, -8, -12, 1, 7, 24, "wicker"), box(-8.5, -9, -13, 2, 1, 26, "trim"), box(-10, -6, -8, 2, 4, 3, "bag")
    stays, post = box(-7.5, -23, -11, 0, 15, 22, "stay"), box(-8, -24, -12, 1, 16, 1, "trim")
    basket = part("basket", (0, 24, 0), [box(-7, -2, -12, 14, 2, 24, "deck"), side, twin(side), rail, twin(rail), box(-7, -8, -13, 14, 7, 1, "wicker"), box(-7, -8, 12, 14, 7, 1, "wicker"),
                                         box(-7, -9, -13.5, 14, 1, 2, "trim"), box(-7, -9, 11.5, 14, 1, 2, "trim"), box(-4, -7, 7, 8, 5, 5, "crate"), bag, twin(bag), dict(twin(bag), o=[8, -6, 5]),
                                         dict(twin(bag), o=[-10, -6, 5]), stays, twin(stays), post, twin(post), dict(twin(post), o=[-8, -24, 11]), dict(twin(post), o=[7, -24, 11]),
                                         box(-3, -9, 13, 6, 6, 3, "iron"), box(-5, -10, 14, 2, 5, 2, "iron"), box(-1, -12, -14, 2, 3, 2, "lamp")])
    fin = box(-15, -10, 13, 9, 1, 11, "flag")
    balloon = part("balloon", (0, 2, 0), [box(-10, -17, -18, 20, 14, 36, "gore"), box(-7, -21, -15, 14, 22, 30, "gore"), box(-7, -16, -23, 14, 12, 46, "gore_tip"), box(-12, -14, -12, 24, 8, 24, "gore"),
                                          box(-4, -13, -26, 8, 6, 52, "gore_tip"), box(-0.5, -25, 13, 1, 10, 11, "flag"), box(-0.5, -5, 14, 1, 7, 9, "flag"), fin, twin(fin),
                                          box(-2, 1, -2, 4, 3, 4, "iron"), box(-1, -11, -28, 2, 2, 2, "gold")])
    build("airship", [basket, balloon, part("prop", (0, 18, 16), [box(-1, -1, -1, 2, 2, 3, "gold"), box(-6, -1, 0, 12, 2, 1, "mast"), box(-1, -6, 0, 2, 12, 1, "mast")])],
          wood, scale=2.0, shadow=1.4, seed=403)

    red = (168, 46, 40)
    tip = lambda rng: lambda f, x, y, fw, fh: (*gold, 255) if fw > 10 and (x < 3 or x > fw - 4) else (150, 156, 166, 255) if fw > 10 and y == 0 and fh > 1 else jitter(rng, (206, 212, 220), 5)
    metal = {"body": riveted(red, {2: cream, 3: cream}), "red": riveted(red), "seat": canvas((112, 72, 44)), "steel": riveted((150, 156, 166)), "iron": riveted((74, 78, 88)), "gold": riveted(gold), "blade": tip,
             "tire": lambda rng: lambda f, x, y, fw, fh: (180, 186, 194, 255) if f in ("left", "right") and 0 < x < fw - 1 and 0 < y < fh - 1 else jitter(rng, (44, 42, 46), 5),
             "glass": lambda rng: lambda f, x, y, fw, fh: (150, 156, 166, 255) if x in (0, fw - 1) or y in (0, fh - 1) else (226, 244, 252, 255) if (x + y) % 6 == 0 else None}
    side, wheel, strut = box(-6, -9, -10, 1, 6, 24, "body"), box(-8, -2, -9, 2, 4, 4, "tire"), box(-7, -10, 0, 1, 1, 13, "steel")
    cockpit = part("body", (0, 22, 0), [
        box(-5, -4, -10, 10, 3, 24, "red"), box(-5, -9, -14, 10, 8, 4, "body"), box(-3, -8, -17, 6, 6, 3, "steel"), side, twin(side), box(-5, -9, 14, 10, 8, 3, "red"), box(-3, -8, 17, 6, 6, 4, "iron"),
        box(-4, -5, -4, 8, 1, 5, "seat"), box(-4, -11, 1, 8, 7, 1, "seat"), box(-4, -5, 6, 8, 1, 6, "seat"), box(-4, -11, 12, 8, 7, 1, "seat"),
        box(-1.5, -7, 21, 3, 3, 9, "red"), box(-0.5, -17, 26, 1, 11, 6, "red"), box(-7, -7, 26, 14, 1, 5, "red"), box(-0.5, -18, 25.5, 1, 1, 7, "gold"),
        box(-1, -30, 2, 2, 26, 2, "steel"), box(-5, -1, -8, 10, 1, 2, "steel"), wheel, twin(wheel), box(-1, -1, 12, 2, 3, 3, "tire"),
        box(-5, -10, 17, 2, 2, 5, "gold"), box(3, -10, 17, 2, 2, 5, "gold")],
        [part("windscreen", (0, -9, -12), [box(-5, -6, 0, 10, 6, 0, "glass")], rot=(-24, 0, 0))])
    build("gyrocopter", [cockpit, part("rotor", (0, -9, 3), [box(-28, 0, -2, 56, 1, 3, "blade"), box(-2, -1, -2, 4, 3, 4, "gold")]),
                         part("prop", (0, 17, -18), [box(-6, -1, 0, 12, 2, 1, "blade"), box(-1, -1, -1, 2, 2, 3, "gold")])],
          metal, scale=1.5, shadow=1.1, seed=404)


def griffin():
    """Grifo: cabeza y alas de águila, cuerpo de león; montura voladora."""
    face = ["......", ".E..E.", "......", "......", "......"]
    head = part("head", (0, 7, -7), [box(-3, -6, -4, 6, 6, 5, "feather", face=face), box(-1, -4, -7, 2, 3, 3, "beak")], anim="head")
    body = part("body", (0, 12, 0), [box(-4, -4, -7, 8, 8, 14, "fur"), box(-4.5, -5, -8, 9, 7, 5, "feather")])
    wing = part("wing_r", (-4, 9, -3), [box(-14, -0.5, -3, 14, 1, 10, "wing")], anim="wing")
    tail = part("tail", (0, 10, 7), [box(-1, 0, -1, 2, 9, 2, "fur"), box(-1.5, 8, -1.5, 3, 3, 3, "feather")], anim="tail", rot=(30, 0, 0))
    leg = lambda n, x, z, ph, mat: part(n, (x, 16, z), [box(-1.5, 0, -1.5, 3, 8, 3, mat)], anim="leg", phase=ph)
    build("griffin", [head, body, wing, mirror(wing), tail, leg("leg_fr", -2.5, -5, 0, "claw"), leg("leg_fl", 2.5, -5, 1, "claw"),
                      leg("leg_br", -2.5, 5, 1, "fur"), leg("leg_bl", 2.5, 5, 0, "fur")],
          {"fur": fur((170, 120, 60)), "feather": fur((236, 236, 230), 0.9), "beak": solid((240, 190, 50)),
           "wing": gradient((150, 100, 50), (90, 60, 30)), "claw": solid((230, 190, 60))},
          legend={"E": (30, 20, 10, 255)}, scale=1.5, shadow=1.0, follow_pitch=True, seed=72)


# ------------------------------------------------------------------------------------------- fauna realista (fase 5)
def quad_leg(n, x, y, z, ph, w, length, mat):
    return part(n, (x, y, z), [box(-w / 2, 0, -w / 2, w, length, w, mat)], anim="leg", phase=ph)


def deer():
    """Ciervo: patas largas, cuello alto, cornamenta ramificada y cola blanca."""
    face = ["......", "E....E", "......", "......"]
    antler = part("antler_r", (-1.5, -4, -1), [box(-0.5, -3, -0.5, 1, 3, 1, "antler"), box(-2, -3, -0.5, 2, 1, 1, "antler"),
                                               box(-2, -5, -0.5, 1, 2, 1, "antler"), box(-0.5, -5, -0.5, 1, 2, 1, "antler")], rot=(0, 0, -15))
    ear = box(-4, -3, 0, 2, 1, 1, "fur")
    head = part("head", (0, -5, -0.5), [box(-2, -4, -4, 4, 4, 5, "fur", face=face), box(-1.5, -2, -7, 3, 2, 3, "muzzle"), ear, mirror_box(ear)],
                [antler, mirror(antler)], anim="head")
    neck = part("neck", (0, 6, -6), [box(-1.5, -5, -2, 3, 7, 3, "fur")], [head], rot=(15, 0, 0))
    body = part("body", (0, 9, 0), [box(-3.5, -3, -7, 7, 7, 14, "fur"), box(-2.5, 3.5, -6, 5, 1, 12, "belly")])
    tail = part("tail", (0, 7, 7), [box(-1, 0, 0, 2, 3, 1, "belly")], anim="tail")
    return build("deer", [neck, body, tail, quad_leg("leg_fr", -2, 13, -5, 0, 2, 11, "leg"), quad_leg("leg_fl", 2, 13, -5, 1, 2, 11, "leg"),
                          quad_leg("leg_br", -2, 13, 5, 1, 2, 11, "leg"), quad_leg("leg_bl", 2, 13, 5, 0, 2, 11, "leg")],
                 {"fur": fur((140, 92, 52)), "belly": solid((232, 216, 186)), "muzzle": solid((60, 40, 30)),
                  "antler": solid((214, 196, 160), 6), "leg": fur((110, 72, 40))},
                 legend={"E": (20, 14, 10, 255)}, shadow=0.6, seed=91)


def brown_bear():
    """Oso pardo: cuerpo enorme con joroba, hocico claro y garras."""
    face = ["........", ".E....E.", "........", "........"]
    ear = box(-4, -6, -1, 2, 2, 1, "fur")
    head = part("head", (0, 10, -10), [box(-3.5, -4, -5, 7, 6, 5, "fur", face=face), box(-2, -1, -8, 4, 3, 3, "muzzle"), ear, mirror_box(ear)],
                anim="head")
    body = part("body", (0, 12, 0), [box(-6, -5, -9, 12, 10, 18, "fur"), box(-5, -8, -8, 10, 3, 8, "dark")])
    leg = lambda n, x, z, ph: part(n, (x, 16, z), [box(-2.5, 0, -2.5, 5, 8, 5, "fur"), box(-2.5, 7, -3.5, 5, 1, 1, "claw")], anim="leg", phase=ph)
    return build("brown_bear", [head, body, leg("leg_fr", -3.5, -6, 0), leg("leg_fl", 3.5, -6, 1), leg("leg_br", -3.5, 6, 1), leg("leg_bl", 3.5, 6, 0)],
                 {"fur": fur((98, 62, 34)), "dark": fur((70, 44, 24)), "muzzle": solid((170, 130, 90)), "claw": solid((230, 225, 210))},
                 legend={"E": (10, 8, 6, 255)}, scale=1.1, shadow=1.0, seed=92)


def seal():
    """Foca: cuerpo de gota, aletas y bigotes."""
    face = ["......", ".E..E.", "......", ".W..W."]
    head = part("head", (0, 18, -6), [box(-2.5, -3, -4, 5, 5, 4, "skin", face=face), box(-1.5, -1, -5, 3, 2, 1, "muzzle")], anim="head")
    body = part("body", (0, 20, 0), [box(-3.5, -3, -6, 7, 6, 9, "skin"), box(-2.5, -1, 3, 5, 4, 4, "skin"), box(-1.5, 1, 7, 3, 2, 2, "skin")])
    flipper = part("leg_r", (-3.5, 22, -3), [box(-3, 0, -1, 3, 1, 3, "dark")], anim="leg")
    tail = part("tail", (0, 22, 9), [box(-3, -0.5, 0, 6, 1, 3, "dark")], anim="tail")
    return build("seal", [head, body, flipper, mirror(flipper), tail],
                 {"skin": spotted((128, 132, 140, 255), (88, 92, 100, 255), 0.18), "dark": solid((60, 64, 70)), "muzzle": solid((160, 160, 165))},
                 legend={"E": (10, 10, 12, 255), "W": (220, 220, 220, 255)}, shadow=0.5, seed=93)


def monkey():
    """Mono: cuerpo pequeño, cara clara, brazos largos y cola en espiral."""
    face = [".....", "E...E", ".....", "....."]
    ear = box(-4, -3, -1, 1, 2, 1, "face")
    head = part("head", (0, 8, 0), [box(-2.5, -5, -3, 5, 5, 5, "fur"), box(-2, -4, -3.5, 4, 4, 1, "face", face=face), ear, mirror_box(ear)],
                anim="head")
    body = part("body", (0, 8, 0), [box(-2.5, 0, -1.5, 5, 7, 3, "fur")])
    arm = part("arm_r", (-3, 9, 0), [box(-2, -1, -1, 2, 10, 2, "fur")], anim="arm_r")
    leg = part("leg_r", (-1.3, 15, 0), [box(-1, 0, -1, 2, 9, 2, "fur")], anim="leg")
    tail = part("tail", (0, 14, 1.5), [box(-0.5, 0, 0, 1, 1, 7, "fur"), box(-0.5, -4, 6, 1, 4, 1, "fur")], anim="tail", rot=(-20, 0, 0))
    return build("monkey", [head, body, arm, mirror(arm), leg, mirror(leg), tail],
                 {"fur": fur((106, 70, 40)), "face": solid((216, 184, 144))},
                 legend={"E": (20, 14, 10, 255)}, scale=0.8, shadow=0.3, seed=94)


def crocodile():
    """Cocodrilo: largo y bajo, hocico alargado con dientes, escamas en el lomo y cola gruesa."""
    face = [".......", "E.....E", "......."]
    tooth = box(-2.5, 1, -11, 1, 1, 7, "tooth")
    jaw = part("jaw", (0, 1, -3), [box(-2.5, 0, -9, 5, 1, 9, "belly")], anim="jaw")
    head = part("head", (0, 19, -9), [box(-3, -2, -4, 6, 3, 5, "scale", face=face), box(-2.5, -1, -11, 5, 2, 7, "scale"), tooth, mirror_box(tooth)],
                [jaw], anim="head")
    body = part("body", (0, 20, 0), [box(-4, -2, -9, 8, 4, 18, "scale"), box(-2.5, -3, -8, 5, 1, 16, "ridge")])
    tail = part("tail", (0, 19, 9), [box(-2.5, -1, 0, 5, 3, 8, "scale"), box(-1.5, -0.5, 8, 3, 2, 8, "scale"), box(-0.5, -1.5, 0, 1, 1, 14, "ridge")],
                anim="tail")
    leg = lambda n, x, z, ph: part(n, (x, 21, z), [box(-1.5, 0, -1.5, 3, 3, 3, "scale")], anim="leg", phase=ph, rot=(0, 0, 25 if x < 0 else -25))
    return build("crocodile", [head, body, tail, leg("leg_fr", -4, -6, 0), leg("leg_fl", 4, -6, 1), leg("leg_br", -4, 6, 1), leg("leg_bl", 4, 6, 0)],
                 {"scale": plates((58, 86, 40), 3, 2), "ridge": solid((40, 60, 28)), "belly": solid((168, 176, 96)), "tooth": solid((240, 236, 220))},
                 legend={"E": (230, 200, 40, 255)}, scale=1.2, shadow=0.9, seed=95)


def boar():
    """Jabalí: lomo con cerdas, hocico de cerdo y colmillos."""
    face = ["......", "WE..EW", "......"]
    tusk = box(-3, 1, -9, 1, 2, 1, "tusk")
    ear = box(-3.5, -4, -1, 2, 2, 1, "fur")
    head = part("head", (0, 14, -7), [box(-3, -3, -5, 6, 6, 5, "fur", face=face), box(-2, 0, -8, 4, 3, 3, "snout", face=["....", ".NN.", "...."]), tusk, mirror_box(tusk),
                                      ear, mirror_box(ear)], anim="head")
    body = part("body", (0, 15, 0), [box(-4, -4, -7, 8, 7, 14, "fur"), box(-1, -5, -7, 2, 1, 11, "bristle")])
    tail = part("tail", (0, 13, 7), [box(-0.5, 0, 0, 1, 3, 1, "bristle")], anim="tail")
    return build("boar", [head, body, tail, quad_leg("leg_fr", -2.5, 18, -5, 0, 3, 6, "leg"), quad_leg("leg_fl", 2.5, 18, -5, 1, 3, 6, "leg"),
                          quad_leg("leg_br", -2.5, 18, 5, 1, 3, 6, "leg"), quad_leg("leg_bl", 2.5, 18, 5, 0, 3, 6, "leg")],
                 {"fur": belly((90, 62, 42), (122, 92, 66)), "bristle": fur((50, 34, 24), 0.6), "snout": solid((170, 120, 100)),
                  "tusk": solid((236, 230, 214), 4), "leg": fur((60, 42, 28))},
                 legend={"E": (14, 10, 8, 255), "W": (220, 200, 180, 255), "N": (70, 40, 34, 255)}, shadow=0.6, seed=96, lighting=True)


def ostrich():
    """Avestruz: patas y cuello muy largos, plumaje negro con alas y cola blancas."""
    face = ["...", "E.E", "..."]
    head = part("head", (0, -9, 0), [box(-1.5, -3, -2, 3, 3, 3, "skin", face=face), box(-1, -2, -4, 2, 1, 2, "beak")], anim="head")
    neck = part("neck", (0, 7, -5), [box(-1, -9, -1, 2, 10, 2, "skin")], [head])
    body = part("body", (0, 10, 0), [box(-4, -3, -6, 8, 7, 11, "feather")])
    wing = part("wing_r", (-4, 8, -1), [box(-1, 0, -4, 1, 4, 8, "white")], rot=(0, 0, 10))
    tail = part("tail", (0, 8, 5), [box(-3, -2, 0, 6, 4, 3, "white")], anim="tail", rot=(-30, 0, 0))
    return build("ostrich", [neck, body, wing, mirror(wing), tail, quad_leg("leg_r", -2, 13, 0, 0, 2, 11, "leg"),
                             quad_leg("leg_l", 2, 13, 0, 1, 2, 11, "leg")],
                 {"feather": fur((34, 30, 28), 0.6), "white": cloth((240, 234, 226), 0.88, 2), "skin": solid((206, 156, 140)),
                  "beak": solid((222, 190, 120)), "leg": scales((200, 150, 130), (160, 112, 96))},
                 legend={"E": (14, 10, 8, 255)}, scale=1.1, shadow=0.6, seed=97, lighting=True)


def moose():
    """Alce: enorme, con joroba, papada y cuernos planos en forma de pala."""
    face = ["......", "E....E", "......"]
    antler = part("antler_r", (-2, -4, -1), [box(-1, -1, -0.5, 2, 1, 1, "antler"), box(-6, -3, -1, 5, 2, 3, "antler"),
                                             box(-7, -6, -1, 1, 3, 1, "antler"), box(-5, -5, 0, 1, 2, 1, "antler"), box(-3, -5, 0, 1, 2, 1, "antler")])
    head = part("head", (0, -4, -1), [box(-2.5, -4, -4, 5, 5, 5, "fur", face=face), box(-2, -3, -9, 4, 4, 5, "muzzle", face=["....", "N..N", "....", "...."]),
                                      box(-1, 1, -4, 2, 3, 1, "dark")], [antler, mirror(antler)], anim="head")
    neck = part("neck", (0, 6, -8), [box(-2, -4, -2, 4, 6, 4, "fur")], [head], rot=(30, 0, 0))
    body = part("body", (0, 8, 0), [box(-5, -4, -9, 10, 9, 18, "fur"), box(-4, -6, -8, 8, 2, 7, "dark")])
    tail = part("tail", (0, 5, 9), [box(-1, 0, 0, 2, 2, 1, "dark")], anim="tail")
    return build("moose", [neck, body, tail, quad_leg("leg_fr", -3, 13, -6, 0, 3, 11, "leg"), quad_leg("leg_fl", 3, 13, -6, 1, 3, 11, "leg"),
                           quad_leg("leg_br", -3, 13, 6, 1, 3, 11, "leg"), quad_leg("leg_bl", 3, 13, 6, 0, 3, 11, "leg")],
                 {"fur": belly((74, 50, 32), (98, 70, 46)), "dark": fur((46, 30, 20), 0.7), "muzzle": solid((90, 64, 44)),
                  "antler": plates((206, 186, 146), 3, 2), "leg": fur((150, 130, 100))},
                 legend={"E": (10, 8, 6, 255), "N": (30, 20, 14, 255)}, scale=1.3, shadow=1.0, seed=98, lighting=True)


def capybara():
    """Capibara: barril peludo, cabeza cuadrada y patas cortas."""
    face = ["......", "E....E", "......"]
    ear = box(-3, -5, 0, 1, 1, 1, "fur")
    head = part("head", (0, 15, -6), [box(-3, -4, -6, 6, 6, 6, "fur", face=face), box(-2.5, -2, -8, 5, 4, 2, "nose", face=[".....", "N...N", ".....", "....."]), ear, mirror_box(ear)],
                anim="head")
    body = part("body", (0, 17, 1), [box(-4.5, -4, -7, 9, 8, 14, "fur")])
    return build("capybara", [head, body, quad_leg("leg_fr", -2.5, 20, -4, 0, 3, 4, "dark"), quad_leg("leg_fl", 2.5, 20, -4, 1, 3, 4, "dark"),
                              quad_leg("leg_br", -2.5, 20, 5, 1, 3, 4, "dark"), quad_leg("leg_bl", 2.5, 20, 5, 0, 3, 4, "dark")],
                 {"fur": belly((154, 106, 64), (176, 132, 90)), "nose": solid((96, 64, 40)), "dark": fur((110, 74, 44))},
                 legend={"E": (14, 10, 8, 255), "N": (40, 26, 18, 255)}, shadow=0.6, seed=99, lighting=True)


# ------------------------------------------------------------------------------------------- enemigos del mundo normal

def bandit(name="bandit", chief=False):
    """Bandido: capucha, pañuelo rojo tapando la cara, capa y el arma en la mano. El jefe: sombrero de ala ancha, capa de piel y hombreras."""
    face = ["........", "........", "........", ".EE..EE.", "MMMMMMMM", "MMMMMMMM", "MMMMMMMM", "........"]
    hat = [box(-6, -9, -6, 12, 1, 12, "hat"), box(-4, -12, -4, 8, 3, 8, "hat"), box(-4.5, -10, -4.5, 9, 1, 9, "gold")] if chief else \
          [box(-4.5, -9, -4.5, 9, 4, 9, "hood"), box(-4.5, -5, 0.5, 9, 5, 4, "hood")]
    head = part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "skin", face=face)] + hat, anim="head")
    cape = part("cape", (0, 0, 2.5), [box(-5 if chief else -4.5, 0, 0, 10 if chief else 9, 16 if chief else 14, 1, "cloak")], anim="cape")
    extra = [box(-6, -1, -3, 3, 3, 6, "gold"), box(3, -1, -3, 3, 3, 6, "gold")] if chief else []
    body = part("body", (0, 0, 0), [box(-4, 0, -2, 8, 12, 4, "shirt"), box(-4, 9, -2, 8, 2, 4, "belt", grow=0.1),
                                     box(-2, 1, -2.5, 1, 8, 1, "belt"), box(1, 1, -2.5, 1, 8, 1, "belt")] + extra, [cape])
    return build(name, [head, body] + arms(5, 2, 12, "shirt") + legs(12, 12, mat="pants"),
                 {"skin": solid((170, 120, 90)), "hood": cloth((60, 40, 30)), "shirt": cloth((80, 30, 30) if chief else (110, 80, 50)),
                  "pants": cloth((60, 50, 40), 0.85, 4), "belt": solid((40, 28, 18)), "cloak": fur((60, 50, 44)) if chief else cloth((80, 30, 30)),
                  "hat": solid((40, 28, 20), 8), "gold": plates((212, 160, 32), 3, 2)},
                 legend={"E": (20, 20, 20, 255), "M": (150, 30, 30, 255)}, held_items=True, scale=1.15 if chief else 1.0, seed=101 + chief,
                 lighting=True)


def creeper_variant(name, skin, spots, eyes, glow_eyes=False, seed=80):
    """Creeper: cabeza 8x8x8, cuerpo 8x12x4 y cuatro patas cortas; la cara la da la leyenda."""
    face = ["........", "........", ".EE..EE.", ".EE..EE.", "...EE...", "..EEEE..", "..EEEE..", "..E..E.."]
    head = part("head", (0, 6, 0), [box(-4, -8, -4, 8, 8, 8, "skin", face=face)], anim="head")
    body = part("body", (0, 6, 0), [box(-4, 0, -2, 8, 12, 4, "skin")])
    legs_ = [quad_leg(n, x, 18, z, ph, 4, 6, "skin") for n, x, z, ph in
             (("leg_fr", -2, -4, 0), ("leg_fl", 2, -4, 0.5), ("leg_br", -2, 4, 0.5), ("leg_bl", 2, 4, 0))]
    return build(name, [head, body] + legs_, {"skin": spotted(skin, spots, 0.3)},
                 [eyes] if glow_eyes else [], {"E": eyes}, seed=seed)


def scorpion():
    """Escorpión: cuerpo bajo con placas, pinzas grandes y cola curvada con aguijón."""
    face = ["......", "E.EE.E", "......"]
    head = part("head", (0, 19, -6), [box(-3, -2, -4, 6, 3, 4, "shell", face=face)], anim="head")
    body = part("body", (0, 19, 0), [box(-4, -2, -6, 8, 4, 12, "shell"), box(-3, -3, -5, 6, 1, 10, "plate")])
    claw = part("arm_r", (-4, 20, -8), [box(-1, -1, -5, 2, 2, 5, "shell"), box(-2.5, -1.5, -9, 4, 3, 4, "plate"),
                                        box(-2.5, -1, -11, 1, 2, 2, "plate"), box(0.5, -1, -11, 1, 2, 2, "plate")], anim="arm_r", rot=(0, 20, 0))
    sting = part("sting", (0, 0, 4), [box(-1, -1, 0, 2, 2, 2, "sting"), box(-0.5, -0.5, 2, 1, 1, 2, "sting")], rot=(30, 0, 0))
    tail3 = part("tail3", (0, 0, 4), [box(-1, -1, 0, 2, 2, 4, "shell")], [sting], rot=(45, 0, 0))
    tail2 = part("tail2", (0, 0, 4), [box(-1.5, -1.5, 0, 3, 3, 4, "shell")], [tail3], rot=(45, 0, 0))
    tail = part("tail", (0, 18, 6), [box(-1.5, -1.5, 0, 3, 3, 4, "shell")], [tail2], anim="tail", rot=(45, 0, 0))
    legs_ = []
    for i in range(3):
        legs_.append(part(f"leg_r{i}", (-4, 20, -3 + i * 3), [box(-8, -1, -1, 8, 2, 2, "leg")], anim="leg", phase=i % 2,
                          rot=(0, (i - 1) * 20, -25)))
        legs_.append(mirror(legs_[-1]))
    return build("scorpion", [head, body, claw, mirror(claw), tail] + legs_,
                 {"shell": plates((150, 100, 40), 3, 2), "plate": solid((120, 80, 30)), "leg": solid((110, 74, 30)), "sting": solid((40, 20, 10))},
                 legend={"E": (20, 10, 10, 255)}, scale=1.1, shadow=0.8, seed=102, lighting=True)


def bog_lurker():
    """Acechador del pantano: jorobado, cubierto de musgo y algas, con un nenúfar en la cabeza y ojos que brillan."""
    face = ["........", "........", ".EE..EE.", "........", "..MMMM..", "........"]
    head = part("head", (0, 0, -2), [box(-4, -7, -4, 8, 7, 8, "skin", face=face), box(-5, -8, -5, 10, 1, 10, "pad")], anim="head")
    body = part("body", (0, 0, 0), [box(-5, 0, -3, 10, 12, 6, "moss"), box(-4, 12, -3.5, 1, 4, 1, "weed"), box(0, 12, -3.5, 1, 5, 1, "weed"),
                                     box(3, 12, -3.5, 1, 3, 1, "weed")], rot=(15, 0, 0))
    return build("bog_lurker", [head, body] + arms(6, 2, 15, "skin") + legs(12, 12, mat="moss"),
                 {"skin": spotted((70, 90, 50, 255), (40, 60, 30, 255), 0.2), "moss": fur((60, 80, 40)), "pad": solid((60, 130, 40)),
                  "weed": solid((40, 70, 30))},
                 [(200, 255, 80, 255)], {"E": (200, 255, 80, 255), "M": (20, 30, 10, 255)}, shadow=0.6, seed=103, lighting=True)


def frost_wraith():
    """Espectro helado: túnica larga sin piernas, corona de cristales de hielo y esquirlas girando a su alrededor."""
    face = ["........", "........", ".EE..EE.", "........", "........", "........"]
    head = part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "ice", face=face), box(-4.5, -9, -4.5, 9, 4, 9, "hood"),
                                     box(-3, -12, -1, 1, 3, 1, "crystal"), box(-1, -13, -1, 2, 4, 1, "crystal"), box(2, -12, -1, 1, 3, 1, "crystal")],
                anim="head")
    body = part("body", (0, 0, 0), [box(-4, 0, -2, 8, 12, 4, "robe"), box(-5, 12, -3, 10, 8, 6, "robe"),
                                     box(-5, 20, -3, 2, 2, 1, "robe"), box(-1, 20, -3, 2, 3, 1, "robe"), box(3, 20, -3, 2, 2, 1, "robe")])
    shards = part("shards", (0, 6, 0), [box(-9, 0, -1, 2, 3, 2, "crystal"), box(7, 2, -1, 2, 3, 2, "crystal"), box(-1, 4, 7, 2, 3, 2, "crystal")],
                  anim="spin")
    return build("frost_wraith", [head, body, shards] + arms(5, 2, 12, "robe"),
                 {"ice": solid((200, 225, 240)), "hood": solid((60, 90, 140), 8), "robe": gradient((130, 170, 215), (40, 60, 110)),
                  "crystal": glow((150, 230, 255, 255))},
                 [(150, 230, 255, 255), (120, 240, 255, 255)], {"E": (120, 240, 255, 255)}, shadow=0.5, seed=104, lighting=True)


# ------------------------------------------------------------------------------------------- jefes del cielo

def cherry_guardian():
    """Guardián de los Cerezos: gigante de madera de cerezo con copa en flor, hombreras de corteza y ojos rosa."""
    face = ["........", "........", ".EE..EE.", "........", "........", "........", "........", "........"]
    crown = part("crown", (0, -8, 0), [box(-6, -5, -6, 12, 5, 12, "blossom"), box(-4, -7, -4, 8, 2, 8, "blossom"),
                                        box(-1, -2, -1, 2, 2, 2, "bark")])
    head = part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "wood", face=face)], [crown], anim="head")
    body = part("body", (0, 0, 0), [box(-5, 0, -3, 10, 12, 6, "bark"), box(-7, -1, -3.5, 3, 3, 7, "wood"), box(4, -1, -3.5, 3, 3, 7, "wood"),
                                     box(-3, 3, -3.5, 2, 2, 1, "blossom"), box(1, 6, -3.5, 2, 2, 1, "blossom")])
    return build("cherry_guardian", [head, body] + arms(6.5, 2, 13, "bark", w=5) + legs(12, 12, w=5, mat="bark", x=2.5),
                 {"wood": plates((190, 120, 110), 4, 3), "bark": fur((92, 52, 48)), "blossom": spotted((246, 182, 204, 255), (255, 230, 240, 255), 0.25)},
                 [(255, 120, 200, 255)], {"E": (255, 120, 200, 255)}, scale=1.4, shadow=1.0, seed=111, lighting=True)


def frost_queen():
    """Reina de Escarcha: piel azul pálida, corona de cristales, capa y falda larga de hielo."""
    face = ["........", "........", ".EE..EE.", "........", "...MM...", "........", "........", "........"]
    head = part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "skin", face=face), box(-4.5, -8.5, 0, 9, 9, 5, "hair"),
                                     box(-4, -10, -4, 1, 2, 1, "crystal"), box(-2, -12, -4, 1, 4, 1, "crystal"), box(0, -13, -4, 1, 5, 1, "crystal"),
                                     box(2, -12, -4, 1, 4, 1, "crystal"), box(3, -10, -4, 1, 2, 1, "crystal")], anim="head")
    cape = part("cape", (0, 0, 2.5), [box(-5, 0, 0, 10, 20, 1, "cape")], anim="cape")
    body = part("body", (0, 0, 0), [box(-4, 0, -2, 8, 12, 4, "dress"), box(-5, 9, -3, 10, 13, 6, "skirt"), box(-4.5, 0, -2.5, 9, 2, 5, "crystal")],
                [cape])
    shards = part("shards", (0, 4, 0), [box(-10, 0, -1, 2, 4, 2, "crystal"), box(8, 3, -1, 2, 4, 2, "crystal"), box(-1, 6, 8, 2, 4, 2, "crystal")],
                  anim="spin")
    return build("frost_queen", [head, body, shards] + arms(5, 2, 12, "dress", w=3),
                 {"skin": solid((200, 225, 245)), "hair": gradient((240, 250, 255), (150, 190, 230)), "dress": cloth((70, 120, 200)),
                  "skirt": gradient((110, 160, 225), (30, 60, 130)), "cape": gradient((40, 70, 150), (20, 30, 80)), "crystal": glow((170, 235, 255, 255))},
                 [(170, 235, 255, 255), (120, 240, 255, 255)], {"E": (120, 240, 255, 255), "M": (60, 90, 150, 255)}, scale=1.3, shadow=0.7, seed=112,
                 lighting=True)


def nether_beasts():
    """Animales de granja del Nether (nether/NetherBeasts)."""
    # Toro de magma: grande, cuernos y grietas de lava
    face = ["......", ".EE.EE", "......"]
    horn = box(-6, -4, -3, 3, 2, 2, "horn")
    tip = box(-7, -7, -3, 1, 3, 2, "horn")
    head = part("head", (0, 9, -9), [box(-4, -4, -6, 8, 8, 6, "hide", face=face), box(-3, 0, -8, 6, 4, 2, "snout", face=["......", ".N..N.", "......"]),
                                    horn, mirror_box(horn), tip, mirror_box(tip)], anim="head")
    body = part("body", (0, 11, 0), [box(-6, -5, -9, 12, 10, 18, "hide"), box(-2, -6, -7, 4, 1, 12, "magma")])
    tail = part("tail", (0, 7, 9), [box(-0.5, 0, 0, 1, 9, 1, "hide"), box(-1, 8, -0.5, 2, 2, 2, "magma")], anim="tail", rot=(15, 0, 0))
    build("magma_bull", [head, body, tail, quad_leg("leg_fr", -3.5, 16, -6, 0, 4, 8, "leg"), quad_leg("leg_fl", 3.5, 16, -6, 1, 4, 8, "leg"),
                         quad_leg("leg_br", -3.5, 16, 6, 1, 4, 8, "leg"), quad_leg("leg_bl", 3.5, 16, 6, 0, 4, 8, "leg")],
          {"hide": plates((52, 30, 26), 4, 3, (255, 110, 20, 255), 0.12), "magma": glow((255, 120, 30, 255)), "horn": solid((40, 36, 38), 6),
           "snout": solid((90, 50, 40)), "leg": solid((40, 26, 22), 8)},
          [(255, 110, 20, 255), (255, 120, 30, 255)], {"E": (255, 200, 40, 255), "N": (30, 10, 8, 255)}, shadow=0.8, seed=330, lighting=True)
    # Oveja carmesí: lana de hongo carmesí con espinas
    head = part("head", (0, 12, -7), [box(-2.5, -3, -5, 5, 5, 5, "face", face=[".....", "E...E", "....."]), box(-3.5, -4, -3, 7, 2, 3, "wool")], anim="head")
    spike = lambda x, z: box(x, -7, z, 1, 2, 1, "spike")
    body = part("body", (0, 14, 0), [box(-4.5, -5, -7, 9, 9, 14, "wool")] + [spike(x, z) for x in (-3, 0, 3) for z in (-5, 0, 5)])
    build("crimson_sheep", [head, body, quad_leg("leg_fr", -2.5, 18, -5, 0, 3, 6, "leg"), quad_leg("leg_fl", 2.5, 18, -5, 1, 3, 6, "leg"),
                            quad_leg("leg_br", -2.5, 18, 5, 1, 3, 6, "leg"), quad_leg("leg_bl", 2.5, 18, 5, 0, 3, 6, "leg")],
          {"wool": fur((150, 24, 36), 0.7), "face": solid((50, 18, 22), 8), "spike": solid((230, 200, 120), 6), "leg": solid((44, 16, 20), 8)},
          [], {"E": (255, 80, 60, 255)}, shadow=0.6, seed=331, lighting=True)
    # Gallina de brasa: plumas de ceniza, cresta encendida
    head = part("head", (0, 13, -3), [box(-1.5, -5, -2, 3, 5, 3, "feather", face=["...", "E.E", "..."]), box(-1, -3, -4, 2, 2, 2, "beak"),
                                     box(-0.5, -7, -1.5, 1, 2, 3, "comb")], anim="head")
    body = part("body", (0, 17, 0), [box(-3, -4, -3, 6, 6, 7, "feather"), box(-3.5, -3, -2, 1, 4, 5, "wing"), box(2.5, -3, -2, 1, 4, 5, "wing"),
                                    box(-1, -6, 3, 2, 3, 2, "comb")])
    leg = lambda n, x, ph: part(n, (x, 19, 1), [box(-0.5, 0, 0, 1, 5, 1, "leg"), box(-1, 4, -1, 2, 1, 2, "leg")], anim="leg", phase=ph)
    build("ember_hen", [head, body, leg("leg_r", -1.5, 0), leg("leg_l", 1.5, 1)],
          {"feather": fur((70, 50, 46), 0.75), "wing": fur((50, 36, 32), 0.7), "beak": solid((240, 170, 40)), "comb": glow((255, 140, 30, 255)),
           "leg": solid((200, 120, 40))},
          [(255, 140, 30, 255)], {"E": (255, 220, 80, 255)}, shadow=0.4, seed=332, lighting=True)
    # Conejo de ceniza: gris, ojos rojos y dientes
    ear = box(-2, -9, -1, 1, 5, 1, "fur")
    head = part("head", (0, 17, -3), [box(-2, -4, -4, 4, 4, 4, "fur", face=["....", "E..E", ".TT."]), ear, mirror_box(ear)], anim="head")
    body = part("body", (0, 20, 1), [box(-2.5, -3, -3, 5, 5, 7, "fur"), box(-1, -2, 4, 2, 2, 2, "tail")])
    build("ash_hare", [head, body, quad_leg("leg_fr", -1.5, 21, -1, 0, 2, 3, "leg"), quad_leg("leg_fl", 1.5, 21, -1, 1, 2, 3, "leg"),
                       quad_leg("leg_br", -2, 21, 4, 1, 2, 3, "leg"), quad_leg("leg_bl", 2, 21, 4, 0, 2, 3, "leg")],
          {"fur": fur((74, 70, 74), 0.75), "tail": solid((170, 60, 40)), "leg": fur((56, 52, 56), 0.8)},
          [], {"E": (230, 30, 30, 255), "T": (230, 225, 210, 255)}, shadow=0.4, seed=333, lighting=True)
    # Cabra de basalto: cuernos curvos de hueso y pelaje de basalto
    horn = part("horn_r", (-2, -4, -2), [box(-1, -5, 0, 2, 5, 2, "horn"), box(-1, -6, 2, 2, 2, 2, "horn")], rot=(-25, 0, 0))
    head = part("head", (0, 9, -7), [box(-2.5, -3, -6, 5, 5, 6, "rock", face=[".....", "E...E", "....."]), box(-1, 2, -5, 2, 3, 2, "beard")],
                [horn, mirror(horn, "horn_l")], anim="head")
    body = part("body", (0, 13, 0), [box(-4.5, -5, -7, 9, 9, 14, "rock")])
    build("basalt_goat", [head, body, quad_leg("leg_fr", -2.5, 17, -5, 0, 3, 7, "leg"), quad_leg("leg_fl", 2.5, 17, -5, 1, 3, 7, "leg"),
                          quad_leg("leg_br", -2.5, 17, 5, 1, 3, 7, "leg"), quad_leg("leg_bl", 2.5, 17, 5, 0, 3, 7, "leg")],
          {"rock": plates((48, 46, 52), 3, 2), "horn": solid((224, 214, 196), 6), "beard": fur((200, 190, 176), 0.8), "leg": solid((36, 34, 38), 8)},
          [], {"E": (255, 150, 40, 255)}, shadow=0.6, seed=334, lighting=True)


def realm_bosses():
    """Jefes nuevos del Reino del Dragón, el Abismo Sculk y el Abismo Marino (adventure/RealmBosses)."""
    eyes = ["......", ".E..E.", "......"]
    # Matriarca Dracónica: dragona cuadrúpeda con alas, cuello y corona de cuernos
    horn = box(-3, -7, -2, 1, 4, 1, "horn")
    head = part("head", (0, -2, -5), [box(-3, -4, -6, 6, 5, 6, "scale", face=eyes), box(-2, -2, -10, 4, 3, 4, "scale"), horn, mirror_box(horn)], anim="head")
    neck = part("neck", (0, 9, -7), [box(-2, -3, -6, 4, 4, 7, "scale")], [head], anim="neck", rot=(-25, 0, 0))
    body = part("body", (0, 12, 0), [box(-5, -4, -8, 10, 8, 16, "scale"), box(-3, 3, -7, 6, 2, 14, "belly")])
    wing = part("wing_r", (-4, 9, -3), [box(-16, -1, 0, 16, 1, 10, "wing")], anim="dragon_wing", phase=0)
    tail = part("tail", (0, 11, 8), [box(-2, -2, 0, 4, 4, 12, "scale"), box(-1, -1, 12, 2, 2, 6, "horn")], anim="tail")
    build("dragon_matriarch", [neck, body, wing, mirror(wing), tail, quad_leg("leg_fr", -4, 15, -5, 0, 4, 9, "scale"),
                               quad_leg("leg_fl", 4, 15, -5, 1, 4, 9, "scale"), quad_leg("leg_br", -4, 15, 5, 1, 4, 9, "scale"),
                               quad_leg("leg_bl", 4, 15, 5, 0, 4, 9, "scale")],
          {"scale": plates((130, 34, 22), 4, 2, (255, 150, 40, 255), 0.12), "belly": belly((130, 34, 22), (230, 170, 60)), "horn": solid((240, 220, 170), 8),
           "wing": solid((170, 60, 40), 10)}, [(255, 150, 40, 255)], {"E": (255, 230, 80, 255)}, scale=1.7, shadow=1.2, seed=91)
    # Heraldo de Escamas: caballero dracónico con lanza y capa
    helm = part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "armor", face=["........", "........", ".EEEEEE.", "........"]),
                                    box(-1, -11, -1, 2, 3, 6, "gold")], anim="head")
    torso = part("body", (0, 0, 0), [box(-4, 0, -2, 8, 12, 4, "armor"), box(-5, 0, -3, 10, 3, 6, "gold")])
    cape = part("cape", (0, 1, 2), [box(-4, 0, 0, 8, 18, 1, "cloth")], anim="cape")
    spear = box(-4, 8, -12, 1, 1, 22, "gold")
    build("scale_herald", [helm, torso, cape] + arms(5, 2, 12, "armor", extra_r=[spear]) + legs(12, 12, mat="armor"),
          {"armor": plates((110, 40, 34), 4, 2, (240, 190, 70, 255), 0.15), "gold": solid((230, 180, 60), 10), "cloth": solid((140, 20, 30), 12)},
          [(240, 190, 70, 255)], {"E": (255, 120, 40, 255)}, scale=1.35, shadow=0.7, seed=92)
    # Guardián del Eco: coloso de sculk con el pecho que late
    ghead = part("head", (0, 0, 0), [box(-5, -9, -4, 10, 9, 8, "sculk", face=[".........", "..E...E..", "........."]),
                                     box(-6, -13, 0, 2, 5, 1, "glow"), box(4, -13, 0, 2, 5, 1, "glow")], anim="head")
    gbody = part("body", (0, 0, 0), [box(-6, 0, -3, 12, 12, 6, "sculk"), box(-2, 3, -4, 4, 4, 1, "glow")], anim="breathe")
    build("echo_guardian", [ghead, gbody] + arms(7, 2, 15, "sculk", w=5) + legs(12, 12, w=5, mat="sculk", x=2.5),
          {"sculk": spotted((14, 34, 44, 255), (40, 200, 210, 255), 0.08), "glow": glow((110, 255, 250, 255))},
          [(110, 255, 250, 255), (40, 200, 210, 255)], {"E": (160, 255, 255, 255)}, scale=1.45, shadow=0.9, seed=93)
    # Tejedor Sculk: araña enorme con abdomen de sculk brillante
    shead = part("head", (0, 15, -5), [box(-4, -3, -6, 8, 6, 6, "shell", face=["........", ".E.EE.E.", "........"])], anim="head")
    sbody = part("body", (0, 14, 4), [box(-6, -5, -2, 12, 9, 13, "abdomen")], anim="breathe")
    slegs = []
    for i in range(4):
        slegs.append(part(f"leg_r{i}", (-4, 15, -3 + i * 2), [box(-16, -1, -1, 17, 2, 2, "shell")], anim="leg", phase=i % 2, rot=(0, (i - 1.5) * 22, -28)))
        slegs.append(part(f"leg_l{i}", (4, 15, -3 + i * 2), [box(-1, -1, -1, 17, 2, 2, "shell")], anim="leg", phase=(i + 1) % 2, rot=(0, -(i - 1.5) * 22, 28)))
    build("sculk_weaver", [shead, sbody] + slegs,
          {"shell": solid((16, 28, 38), 8), "abdomen": spotted((12, 30, 44, 255), (120, 230, 255, 255), 0.12)},
          [(120, 230, 255, 255)], {"E": (140, 255, 255, 255)}, scale=1.3, shadow=1.0, seed=94)
    # Kraken Abisal: cabeza bulbosa y ocho tentáculos
    khead = part("head", (0, 4, 0), [box(-6, -10, -6, 12, 14, 12, "skin", face=["............", "..EE....EE..", "............"])], anim="bob")
    tents = []
    for i in range(8):
        ang = i * 45
        import math
        x, z = round(math.sin(math.radians(ang)) * 4), round(math.cos(math.radians(ang)) * 4)
        tents.append(part(f"tentacle_{i}", (x, 8, z), [box(-1, 0, -1, 3, 16, 3, "skin"), box(-0.5, 16, -0.5, 2, 4, 2, "glow")],
                          anim="tendril", phase=i / 8, rot=(z * 6, 0, -x * 6)))
    build("abyssal_kraken", [khead] + tents,
          {"skin": spotted((70, 26, 86, 255), (120, 255, 210, 255), 0.06), "glow": glow((100, 255, 210, 255))},
          [(100, 255, 210, 255)], {"E": (255, 230, 120, 255)}, scale=1.6, shadow=1.2, seed=95)


def realm_devourer():
    """Devorador de Reinos (jefe final): coloso de armadura rúnica con yelmo-calavera y mandíbula, cuernos, corona con gema,
    halo de esquirlas, hombreras con púas, guanteletes con garras, alas desgarradas, capa en tiras y las 6 esquirlas
    de los reinos que devoró orbitando a su alrededor."""
    D, E, T = (10, 0, 14, 255), (255, 70, 220, 255), (222, 212, 186, 255)
    RUNE = (205, 95, 255, 255)
    visor = ["D.......D", "DD.....DD", ".EEE.EEE.", "..D...D..", "....D....", ".TDTDTDT.", "..TDTDT.."]

    def runic(base):
        def make(rng):
            inner = plates(base, 4, 3)(rng)
            def fn(f, x, y, fw, fh):
                if f in ("front", "back", "left", "right") and fw >= 4 and fh >= 4 and 0 < x < fw - 1 and 0 < y < fh - 1:
                    if (x == fw // 2 and y % 4 != 0) or (y % 4 == 2 and abs(x - fw // 2) == 1):
                        return RUNE
                return inner(f, x, y, fw, fh)
            return fn
        return make

    def tattered(top, bottom, vein):
        """Membrana con degradado, nervios y el borde de abajo roto (transparente)."""
        def make(rng):
            ragged = [rng.randint(0, 4) for _ in range(64)]
            def fn(f, x, y, fw, fh):
                if y >= fh - ragged[x % 64] or rng.random() < 0.03:
                    return (0, 0, 0, 0)
                if x % 6 == 0:
                    return jitter(rng, vein, 6)
                t = y / max(1, fh - 1)
                return jitter(rng, tuple(clamp(top[i] + (bottom[i] - top[i]) * t) for i in range(3)) + (255,), 8)
            return fn
        return make

    def torn_cloth(base, hem):
        def make(rng):
            inner = cloth(base)(rng)
            ragged = [rng.randint(0, 3) for _ in range(32)]
            def fn(f, x, y, fw, fh):
                if f in ("front", "back") and y >= fh - ragged[x % 32]:
                    return (0, 0, 0, 0)
                if f in ("front", "back") and y in (0, 1):
                    return jitter(rng, hem, 8)
                return inner(f, x, y, fw, fh)
            return fn
        return make

    # Cabeza: yelmo-calavera, mandíbula, cuernos en 3 tramos y corona con gema
    horn = [box(-6.5, -9, -1, 3, 3, 3, "bone"), box(-9, -12, 0, 3, 4, 2, "bone"), box(-10, -16, 1, 2, 4, 2, "bone"), box(-10, -18, 1.5, 1, 2, 1, "claw")]
    crown = [box(-5, -11, -5, 10, 2, 10, "gold"), box(-1, -16, -5.5, 2, 5, 1, "gold"), box(-0.5, -14, -6, 1, 1, 1, "gem"),
             box(-4, -14, -5.5, 2, 3, 1, "gold"), box(2, -14, -5.5, 2, 3, 1, "gold"), box(-5.5, -14, -2, 1, 3, 2, "gold"),
             box(4.5, -14, -2, 1, 3, 2, "gold"), box(-1, -15, 4.5, 2, 4, 1, "gold"), box(-4, -13, 4.5, 2, 2, 1, "gold"), box(2, -13, 4.5, 2, 2, 1, "gold")]
    cheek = box(-5.5, -5, -4, 1, 5, 6, "armor")
    jaw = part("jaw", (0, 0, -1), [box(-3.5, 0, -4, 7, 2, 5, "armor"), box(-3, -1, -4.5, 1, 2, 1, "bone"), box(2, -1, -4.5, 1, 2, 1, "bone")], anim="jaw")
    head = part("head", (0, -2, 0), [box(-4.5, -9, -4.5, 9, 9, 9, "armor", face=visor), box(-5, -9, -5.5, 10, 1, 2, "gold_dark"),
                                     cheek, mirror_box(cheek)] + horn + [mirror_box(b) for b in horn] + crown, [jaw], anim="head")
    halo = part("halo", (0, -22, 0), [box(round(math.cos(a) * 7) - 0.5, -1.5, round(math.sin(a) * 7) - 0.5, 1, 3, 1, "halo")
                                      for a in [i * math.pi / 4 for i in range(8)]], anim="spin")
    # Torso: armadura rúnica, pectorales, núcleo, gorguera, cinturón con calavera, púas en la espalda, cadenas y faldones
    pec = box(-6.5, 0.5, -4.5, 5, 5, 1, "armor")
    tasset = box(-7.5, 10, -3, 2, 5, 6, "armor")
    chain = box(-5, 12, -4.5, 1, 5, 1, "chain")
    body = part("body", (0, 0, 0), [
        box(-6, 0, -3.5, 12, 12, 7, "rune"), pec, mirror_box(pec), box(-1.5, 1, -5, 3, 4, 1, "core"),
        box(-2, 0, -5, 4, 1, 1, "gold"), box(-2, 5, -5, 4, 1, 1, "gold"),
        box(-4, 6.5, -4.2, 8, 1, 1, "armor"), box(-3.5, 8, -4.2, 7, 1, 1, "armor"),
        box(-5, -1, -4, 10, 2, 8, "gold_dark"), box(-6.5, 10, -4.5, 13, 2, 9, "gold"),
        box(-1.5, 9.5, -5.5, 3, 3, 1, "bone", face=["D.D", "...", "DDD"]),
        box(-0.5, 1, 3.5, 1, 2, 3, "bone"), box(-0.5, 4, 3.5, 1, 2, 4, "bone"), box(-0.5, 7, 3.5, 1, 2, 3, "bone"),
        tasset, mirror_box(tasset), chain, mirror_box(chain)], anim="breathe")
    loin = part("loincloth", (0, 12, -4.6), [box(-3, 0, 0, 6, 9, 1, "cape")], anim="cape")
    capes = [part(f"cape_{i}", (x, 0, 4.2), [box(-2, 0, 0, 4, length, 1, "cape")], anim="cape", phase=i * 0.3)
             for i, (x, length) in enumerate(((-4, 21), (0, 23), (4, 21)))]
    # Alas desgarradas (hueso, dedos y membrana) a la espalda
    wing = part("wing_r", (-3, 2, 5), [box(-20, -1, -1, 20, 2, 2, "bone"), box(-21, -4, -0.5, 1, 4, 1, "claw"),
                                       box(-20, 1, 0, 20, 16, 0, "membrane"), box(-14, 1, -0.5, 1, 12, 1, "bone"),
                                       box(-7, 1, -0.5, 1, 9, 1, "bone")], anim="wing", phase=0, rot=(0, -25, 15))
    # Brazos: hombrera con púas, brazo, guantelete rúnico con puño de oro y garras
    arm = part("arm_r", (-7, 2, 0), [
        box(-5.5, -4, -4.5, 8, 5, 9, "armor"), box(-6, -1, -5, 9, 1, 10, "gold"),
        box(-4.5, -7, -2, 1, 3, 1, "bone"), box(-2.5, -8, -0.5, 1, 4, 1, "bone"), box(-4.5, -7, 1.5, 1, 3, 1, "bone"),
        box(-4, -2, -2.5, 5, 8, 5, "armor"), box(-4.5, 6, -3, 6, 6, 6, "rune"), box(-5, 6, -3.5, 7, 1, 7, "gold"),
        box(-6, 8, -0.5, 1, 2, 1, "bone"),
        box(-4, 12, -2.5, 1, 4, 1, "claw"), box(-2, 12, -2.5, 1, 5, 1, "claw"), box(0, 12, -2.5, 1, 4, 1, "claw")], anim="arm_r")
    # Piernas: muslo, rodillera con púa, greba rúnica y escarpe con garras
    leg = part("leg_r", (-3.5, 12, 0), [
        box(-3, 0, -3, 6, 6, 6, "armor"), box(-3.5, 5, -4, 7, 3, 2, "gold_dark"), box(-0.5, 5, -6, 1, 2, 2, "bone"),
        box(-3, 6, -3, 6, 6, 6, "rune"), box(-3.5, 10, -5, 7, 2, 3, "armor"),
        box(-3, 11, -6, 1, 1, 1, "claw"), box(-0.5, 11, -6, 1, 1, 1, "claw"), box(2, 11, -6, 1, 1, 1, "claw")], anim="leg", phase=0)
    # Las esquirlas de los 6 reinos que devoró, girando alrededor
    realms = ("shard_fire", "shard_sculk", "shard_sea", "shard_sky", "shard_dusk", "shard_void")
    orbit = part("realm_shards", (0, 4, 0), [b for i, m in enumerate(realms) for b in (
        box(round(math.cos(i * math.pi / 3) * 15) - 1, -2, round(math.sin(i * math.pi / 3) * 15) - 1, 2, 4, 2, m),
        box(round(math.cos(i * math.pi / 3) * 15) - 0.5, 2, round(math.sin(i * math.pi / 3) * 15) - 0.5, 1, 1, 1, m))], anim="spin")
    shard_colors = {"shard_fire": (255, 120, 40, 255), "shard_sculk": (60, 230, 230, 255), "shard_sea": (90, 255, 190, 255),
                    "shard_sky": (250, 220, 240, 255), "shard_dusk": (140, 230, 90, 255), "shard_void": (190, 80, 255, 255)}
    mats = {"armor": plates((44, 22, 58), 4, 3, (120, 55, 160, 255), 0.12), "rune": runic((36, 18, 48)),
            "gold": solid((232, 182, 58), 12), "gold_dark": plates((150, 105, 30), 3, 2, (250, 210, 90, 255), 0.2),
            "bone": solid((222, 212, 186), 8), "claw": gradient((215, 200, 230), (90, 30, 110)), "core": glow((255, 205, 90, 255)),
            "gem": glow((255, 60, 90, 255)), "halo": glow((255, 240, 170, 255)), "chain": stripes((95, 95, 108), (45, 45, 55), 1),
            "membrane": tattered((95, 28, 125), (18, 5, 28), (40, 12, 55)), "cape": torn_cloth((72, 12, 40), (232, 182, 58))}
    mats.update({k: glow(c) for k, c in shard_colors.items()})
    build("realm_devourer", [head, halo, body, loin] + capes + [wing, mirror(wing), arm, mirror(arm), leg, mirror(leg), orbit], mats,
          [RUNE, E, (255, 205, 90, 255), (255, 60, 90, 255), (255, 240, 170, 255)] + list(shard_colors.values()),
          {"E": E, "T": T, "D": D}, scale=2.0, shadow=1.4, seed=96)


def main():
    dragon_knight()
    castle_emperor()
    void_sorcerer()
    void_wyvern()
    void_titan()
    void_watcher()
    ranger("void_crossbowman", (42, 24, 72), (30, 16, 52), (156, 107, 255, 255), CYAN_GLOW, seed=16)
    ranger("crystal_stalker", (150, 200, 215), (60, 140, 160), (47, 143, 157, 255), (60, 220, 255, 255), crystal=(150, 240, 255, 255), seed=17)
    lost_miner()
    mine_weaver()
    shaft_wraith()
    ore_slime()
    void_bison()
    ash_fowl()
    crystal_hare()
    sculk_stalker()
    echo_wraith()
    sculk_brute()
    deep_crawler()
    echo_archer()
    sculk_mite()
    mine_worm()
    great_worm()
    dusk_rigs()
    mimic()
    coconut_crab()
    raccoon()
    pangolin()
    mole()
    goblin_trader("goblin_trader", (90, 150, 60), (120, 80, 50), (150, 110, 70), 320)
    goblin_trader("nether_goblin_trader", (170, 70, 50), (60, 30, 30), (200, 150, 50), 321)
    cyclops()
    cyclops(king=True)
    sculk_brute("sculk_queen", 1.8, crown=True)
    void_sorcerer("void_lord", 1.7, robe=(10, 4, 18), trim=(110, 235, 250))
    for name, color, vein in ORE_GOLEMS:
        ore_golem(name, color, vein)
    giant_wolf()
    void_beetle()
    griffin()
    cave_mobs()
    raptor()
    vessels()
    abyssal_manta()
    leviathan()
    leviathan_hatchling()
    for element in ELEMENTAL_DRAGONS:
        elemental_dragon(element)
    for name in DIMENSION_MOBS:
        dimension_mob(name)
    void_sorcerer("archmage", 1.3, robe=(26, 42, 110), trim=(240, 208, 96))
    corrupted_golem()
    fire_fox()
    owl()
    piglin_king()
    crystal_golem()
    magma_hound()
    realm_bosses()
    realm_devourer()
    nether_beasts()
    soul_wisp()
    crimson_spider()
    roc()
    dwarf_smith()
    villagers()
    village_people()
    lich_king()
    forge_lord()
    creeper_variant("frost_creeper", (190, 225, 240), (120, 170, 210), (20, 50, 90, 255), seed=81)
    creeper_variant("magma_creeper", (70, 26, 12), (230, 110, 20), (255, 200, 60, 255), glow_eyes=True, seed=82)
    creeper_variant("toxic_creeper", (80, 110, 30), (160, 220, 40), (30, 40, 10, 255), seed=83)
    creeper_variant("storm_creeper", (90, 100, 112), (60, 66, 76), (245, 230, 90, 255), glow_eyes=True, seed=84)
    creeper_variant("ender_creeper", (26, 16, 36), (60, 30, 80), (200, 125, 255, 255), glow_eyes=True, seed=85)
    for animal in (deer, brown_bear, seal, monkey, crocodile, boar, ostrich, moose, capybara, bandit, scorpion, bog_lurker, frost_wraith,
                   cherry_guardian, frost_queen):
        animal()
    bandit("bandit_chief", chief=True)
    print("Modelos generados en", os.path.abspath(RIG_DIR))


# ------------------------------------------------------------------ Bosque del Ocaso (dusk/)
def squirrel():
    """Ardilla: cuerpo pequeño, orejas puntiagudas y cola peluda enroscada hacia arriba."""
    face = ["....", "E..E", "...."]
    ear = box(-2, -4, -1, 1, 2, 1, "fur")
    head = part("head", (0, 17, -3), [box(-2, -3, -3, 4, 3, 3, "fur", face=face), ear, mirror_box(ear)], anim="head")
    body = part("body", (0, 20, 0), [box(-2, -2, -3, 4, 4, 6, "fur")])
    tail = part("tail", (0, 19, 3), [box(-1.5, -7, 0, 3, 8, 3, "tail"), box(-1.5, -9, -2, 3, 3, 3, "tail")], anim="tail")
    return build("squirrel", [head, body, tail, quad_leg("leg_fr", -1, 22, -2, 0, 1, 2, "fur"), quad_leg("leg_fl", 1, 22, -2, 1, 1, 2, "fur"),
                              quad_leg("leg_br", -1, 22, 2, 1, 1, 2, "fur"), quad_leg("leg_bl", 1, 22, 2, 0, 1, 2, "fur")],
                 {"fur": belly((170, 90, 45, 255), (235, 210, 170, 255)), "tail": fur((180, 100, 50, 255))},
                 legend={"E": (20, 14, 10, 255)}, shadow=0.3, seed=301)


def penguin():
    """Pingüino: cuerpo de huevo negro con pecho blanco, pico naranja y aletas."""
    face = ["......", ".E..E.", "......"]
    head = part("head", (0, 8, 0), [box(-2.5, -5, -2.5, 5, 5, 5, "black", face=face), box(-1, -3, -4, 2, 1, 2, "beak")], anim="head")
    body = part("body", (0, 8, 0), [box(-3.5, 0, -3, 7, 13, 6, "black"), box(-2.5, 1, -3.3, 5, 11, 1, "white")], anim="breathe")
    flipper = part("wing_r", (-3.5, 10, 0), [box(-1, 0, -1.5, 1, 8, 3, "black")], anim="wing")
    feet = [part("leg_r", (-1.5, 21, 0), [box(-1, 0, -2, 2, 3, 3, "beak")], anim="leg"),
            part("leg_l", (1.5, 21, 0), [box(-1, 0, -2, 2, 3, 3, "beak")], anim="leg", phase=1)]
    return build("penguin", [head, body, flipper, mirror(flipper)] + feet,
                 {"black": solid((26, 28, 36), 8), "white": solid((240, 240, 240), 6), "beak": solid((240, 140, 40), 8)},
                 legend={"E": (250, 250, 250, 255)}, shadow=0.4, seed=302)


def raven():
    """Cuervo: pájaro negro con brillo azulado, pico grueso y alas plegadas que aletean."""
    face = ["....", "E..E", "...."]
    head = part("head", (0, 15, -3), [box(-1.5, -3, -3, 3, 3, 3, "black", face=face), box(-0.5, -2, -5, 1, 1, 2, "beak")], anim="head")
    body = part("body", (0, 18, 0), [box(-2, -3, -3, 4, 4, 6, "black"), box(-1.5, -2, 3, 3, 1, 3, "black")])
    wing = part("wing_r", (-2, 15, -1), [box(-1, 0, 0, 1, 3, 6, "wing")], anim="wing")
    legs_ = [part("leg_r", (-1, 19, 0), [box(-0.5, 0, 0, 1, 5, 1, "beak")], anim="leg"),
             part("leg_l", (1, 19, 0), [box(-0.5, 0, 0, 1, 5, 1, "beak")], anim="leg", phase=1)]
    return build("raven", [head, body, wing, mirror(wing)] + legs_,
                 {"black": solid((22, 22, 30), 8), "wing": gradient((30, 30, 50), (14, 14, 20)), "beak": solid((40, 40, 44), 6)},
                 legend={"E": (200, 200, 230, 255)}, shadow=0.3, seed=303)


def firefly():
    """Luciérnaga: cuerpecito oscuro con el abdomen que brilla y alas transparentes."""
    body = part("body", (0, 22, 0), [box(-1, -1, -2, 2, 2, 2, "shell"), box(-1, -1, 0, 2, 2, 2, "light")], anim="bob")
    wing = part("wing_r", (-1, 21, -1), [box(-2, 0, 0, 2, 0, 2, "wing")], anim="wing")
    return build("firefly", [body, wing, mirror(wing)],
                 {"shell": solid((40, 50, 20), 6), "light": glow((250, 250, 110, 255)), "wing": solid((200, 220, 220), 4)},
                 [(250, 250, 110, 255)], shadow=0.1, seed=304)


def naga():
    """Naga (jefe): serpiente enorme de escamas verdes con cresta y diez segmentos que ondulan."""
    face = ["..........", ".EE....EE.", "..........", "..FF..FF..", ".........."]
    seg = None
    sizes = [10, 10, 10, 9, 9, 8, 7, 6, 5, 4]
    for i in reversed(range(len(sizes))):
        w = sizes[i]
        seg = part(f"seg{i}", (0, 0, 8 if i else 0), [box(-w / 2, -w / 2, 0, w, w, 8, "scale" if i % 2 else "belly")],
                   [seg] if seg else [], anim="tail", phase=0.3 * (i + 1))
    crest = [box(-0.5, -9, -6 + k * 2, 1, 2, 1, "crest") for k in range(4)]
    head = part("head", (0, 0, 0), [box(-5, -6, -9, 10, 7, 9, "scale", face=face), box(-4, 1, -9, 8, 2, 8, "belly")] + crest, anim="head")
    body = part("body", (0, 18, -6), [box(-5.5, -5.5, 0, 11, 11, 8, "scale")], [head, seg], anim="breathe")
    return build("naga", [body], {"scale": scales((50, 120, 60, 255), (30, 80, 40, 255)), "belly": stripes((200, 190, 110, 255), (170, 160, 90, 255), 2),
                                  "crest": solid((200, 60, 40), 8)},
                 legend={"E": (255, 220, 40, 255), "F": (240, 240, 230, 255)}, scale=1.5, shadow=1.4, seed=305, lighting=True)


def robed_caster(name, robe, trim, gem, scale, crown_color, seed, skirt=False):
    """Hechicero con túnica (liche del ocaso, reina de las nieves): cabeza, corona, capa y bastón con gema."""
    face = ["........", "........", ".EE..EE.", ".EE..EE.", "........", "........", "........", "........"]
    head = part("head", (0, -4, 0), [box(-4, -8, -4, 8, 8, 8, "skin", face=face), box(-4, -10, -4, 8, 2, 8, "crown", grow=0.4),
                                      box(-1, -13, -4.2, 2, 3, 1, "gem"), box(-4, -12, -4.2, 1, 2, 1, "crown"), box(3, -12, -4.2, 1, 2, 1, "crown")],
                anim="head")
    body = part("body", (0, -4, 0), [box(-4, 0, -2, 8, 12, 4, "robe"), box(-5, 0, 1, 10, 24, 1, "cape", grow=0.2),
                                     box(-4 - (1 if skirt else 0), 12, -2 - (1 if skirt else 0), 8 + (2 if skirt else 0), 14, 4 + (2 if skirt else 0), "robe", grow=0.5),
                                     box(-4, 8, -2.5, 8, 1, 5, "crown", grow=0.2)])
    staff = [box(-1, -12, -5, 1, 26, 1, "crown"), box(-2, -15, -6, 3, 3, 3, "gem")]
    arm = lambda extra: part("arm_r", (-5, -2, 0), [box(-2, -2, -1.5, 3, 14, 3, "skin"), box(-2.5, -2.5, -2, 4, 6, 4, "robe", grow=0.2)] + extra, anim="arm_r")
    leg = lambda n, x, ph: part(n, (x, 10, 0), [box(-1.5, 0, -1.5, 3, 14, 3, "skin")], anim="leg", phase=ph)
    build(name, [head, body, arm(staff), mirror(arm([])), leg("leg_r", -2, 0), leg("leg_l", 2, 1)],
          {"skin": solid(trim, 8), "crown": solid(crown_color, 8), "gem": glow(gem), "robe": cloth(robe), "cape": gradient(robe, shade(robe + (255,), 0.5)[:3])},
          [gem], {"E": gem}, scale=scale, shadow=0.8, seed=seed, lighting=True)


def hydra():
    """Hidra (jefe): cuerpo enorme de cuatro patas y tres cuellos con cabeza (neck_1..3; el cliente oculta las perdidas)."""
    face = ["........", ".EE..EE.", "........", "FFFFFFFF"]
    necks = []
    for i, (x, yaw) in enumerate(((-6, 0.35), (0, 0.0), (6, -0.35)), 1):
        head = part(f"head_{i}", (0, -14, -2), [box(-4, -4, -9, 8, 6, 9, "scale", face=face), box(-3, 2, -8, 6, 2, 7, "belly"),
                                                 box(-3, -7, -2, 1, 3, 1, "horn"), box(2, -7, -2, 1, 3, 1, "horn")], anim="head")
        necks.append(part(f"neck_{i}", (x, -6, -10), [box(-2.5, -15, -2.5, 5, 16, 5, "scale")], [head], anim="neck", phase=0.4 * i,
                          rot=(-0.3, yaw, 0)))
    body = part("body", (0, 6, 0), [box(-10, -6, -12, 20, 14, 24, "scale"), box(-8, 7, -10, 16, 2, 20, "belly")], necks, anim="breathe")
    tail = part("tail", (0, 4, 12), [box(-4, -3, 0, 8, 6, 14, "scale"), box(-2, -2, 14, 4, 4, 10, "scale")], anim="tail")
    legs_ = [quad_leg("leg_fr", -8, 13, -8, 0, 6, 11, "scale"), quad_leg("leg_fl", 8, 13, -8, 1, 6, 11, "scale"),
             quad_leg("leg_br", -8, 13, 8, 1, 6, 11, "scale"), quad_leg("leg_bl", 8, 13, 8, 0, 6, 11, "scale")]
    return build("hydra", [body, tail] + legs_, {"scale": scales((60, 90, 70, 255), (30, 60, 45, 255)),
                                                  "belly": stripes((180, 170, 120, 255), (150, 140, 100, 255), 2), "horn": solid((230, 220, 190), 6)},
                 legend={"E": (255, 120, 30, 255), "F": (240, 240, 230, 255)}, scale=2.2, shadow=2.5, seed=307, lighting=True)


def ice_shield():
    """Escudo de hielo de la reina de las nieves: cristal flotante que gira."""
    body = part("body", (0, 16, 0), [box(-3, -6, -3, 6, 12, 6, "ice"), box(-2, -9, -2, 4, 3, 4, "ice"), box(-2, 6, -2, 4, 3, 4, "ice")], anim="spin")
    return build("ice_shield", [body], {"ice": glow((170, 220, 255, 220))}, [(170, 220, 255, 255)], shadow=0.3, seed=308)


def minotaur(name="minotaur", scale=1.3, crown=False, seed=309):
    """Minotauro: cuerpo de hombre fornido con cabeza de toro, cuernos y hacha (el rey lleva corona)."""
    face = ["........", ".EE..EE.", "........", "..NNNN..", "..N..N.."]
    horn = [box(-7, -7, -2, 3, 2, 2, "horn"), box(-8, -10, -2, 2, 3, 2, "horn")]
    head = part("head", (0, -4, 0), [box(-4, -8, -5, 8, 8, 7, "fur", face=face), box(-3, -4, -7, 6, 4, 2, "nose")] + horn + [mirror_box(b) for b in horn]
                + ([box(-4, -11, -4, 8, 2, 7, "gold", grow=0.3)] if crown else []), anim="head")
    body = part("body", (0, -4, 0), [box(-6, 0, -3, 12, 12, 6, "fur"), box(-5, 12, -2.5, 10, 2, 5, "belt")])
    axe = [box(-1, -6, -8, 1, 22, 1, "wood"), box(-1, -8, -13, 1, 7, 6, "metal")]
    arm = lambda extra: part("arm_r", (-7, -2, 0), [box(-3, -2, -2, 4, 14, 4, "fur")] + extra, anim="arm_r")
    leg = lambda n, x, ph: part(n, (x, 10, 0), [box(-2, 0, -2, 4, 14, 4, "fur"), box(-2, 11, -2.5, 4, 3, 5, "horn")], anim="leg", phase=ph)
    build(name, [head, body, arm(axe), mirror(arm([])), leg("leg_r", -3, 0), leg("leg_l", 3, 1)],
          {"fur": fur((110, 70, 40, 255)), "nose": solid((60, 40, 30), 6), "horn": solid((230, 220, 190), 6), "belt": solid((60, 40, 25), 6),
           "wood": solid((90, 60, 35), 6), "metal": solid((170, 170, 180), 8), "gold": solid((230, 190, 60), 8)},
          legend={"E": (255, 60, 40, 255), "N": (30, 20, 15, 255)}, scale=scale, shadow=0.9, seed=seed, lighting=True)


def goblin_trader(name, skin, coat, pack, seed):
    """Comerciante goblin: bajito, cabeza grande, orejas largas, nariz y mochila llena."""
    face = ["........", ".EE..EE.", ".EE..EE.", "...NN...", "...NN...", "..MMMM..", "........", "........"]
    head = part("head", (0, 2, 0), [box(-4, -8, -4, 8, 8, 8, "skin", face=face), box(-1, -4, -6, 2, 3, 2, "skin"),
                                     box(-9, -7, -1, 5, 2, 1, "skin"), box(4, -7, -1, 5, 2, 1, "skin"),
                                     box(-4, -9, -4, 8, 2, 8, "coat", grow=0.3)], anim="head")
    body = part("body", (0, 2, 0), [box(-4, 0, -2, 8, 10, 4, "coat"), box(-4, 7, -2.5, 8, 1, 5, "belt", grow=0.2),
                                     box(-4, 0, 2, 8, 9, 5, "pack"), box(-3, -2, 3, 6, 2, 4, "pack")])
    arm = part("arm_r", (-5, 4, 0), [box(-2, -2, -1.5, 3, 10, 3, "skin"), box(-2.5, -2.5, -2, 4, 5, 4, "coat", grow=0.2)], anim="arm_r")
    leg = lambda n, x, ph: part(n, (x, 12, 0), [box(-1.5, 0, -1.5, 3, 12, 3, "belt")], anim="leg", phase=ph)
    build(name, [head, body, arm, mirror(arm), leg("leg_r", -2, 0), leg("leg_l", 2, 1)],
          {"skin": solid(skin, 10), "coat": cloth(coat), "belt": solid((70, 45, 30), 8), "pack": cloth(pack)},
          legend={"E": (250, 210, 60, 255), "N": shade(skin + (255,), 0.7), "M": (50, 30, 20, 255)}, scale=0.8, shadow=0.4,
          seed=seed, lighting=True)


def raccoon():
    """Mapache: gris con antifaz negro, orejas, cola anillada y manitas."""
    face = ["......", "E....E", "......"]
    ear = box(-3, -6, -1, 2, 2, 1, "fur")
    head = part("head", (0, 17, -5), [box(-3, -4, -5, 6, 5, 5, "fur", face=face), box(-3, -3, -5.1, 6, 2, 1, "mask"),
                                      box(-1, -2, -7, 2, 2, 2, "mask"), ear, mirror_box(ear)], anim="head")
    body = part("body", (0, 19, 1), [box(-3, -3, -5, 6, 6, 10, "fur")])
    tail = part("tail", (0, 17, 6), [box(-1, -1, 0, 2, 2, 2, "ring"), box(-1, -1, 2, 2, 2, 2, "fur"), box(-1, -1, 4, 2, 2, 2, "ring")],
                anim="tail", rot=(-20, 0, 0))
    return build("raccoon", [head, body, tail, quad_leg("leg_fr", -2, 21, -3, 0, 2, 3, "mask"), quad_leg("leg_fl", 2, 21, -3, 1, 2, 3, "mask"),
                             quad_leg("leg_br", -2, 21, 4, 1, 2, 3, "mask"), quad_leg("leg_bl", 2, 21, 4, 0, 2, 3, "mask")],
                 {"fur": belly((128, 128, 132), (200, 200, 200)), "mask": solid((30, 30, 34)), "ring": solid((45, 45, 50))},
                 legend={"E": (230, 230, 230, 255)}, shadow=0.45, seed=340, held_items=True, lighting=True)


def pangolin():
    """Pangolín: cuerpo largo cubierto de escamas en placas, cabeza fina y cola gruesa."""
    face = ["....", "E..E", "...."]
    head = part("head", (0, 19, -6), [box(-2, -2, -4, 4, 3, 4, "skin", face=face), box(-1, -1, -6, 2, 2, 2, "skin")], anim="head")
    body = part("body", (0, 19, 1), [box(-3.5, -4, -6, 7, 6, 12, "scales"), box(-3, -5, -4, 6, 1, 8, "scales")], anim="breathe")
    tail = part("tail", (0, 18, 7), [box(-2.5, -2, 0, 5, 4, 4, "scales"), box(-1.5, -1, 4, 3, 3, 4, "scales")], anim="tail", rot=(15, 0, 0))
    return build("pangolin", [head, body, tail, quad_leg("leg_fr", -2.5, 21, -3, 0, 2, 3, "skin"), quad_leg("leg_fl", 2.5, 21, -3, 1, 2, 3, "skin"),
                              quad_leg("leg_br", -2.5, 21, 4, 1, 2, 3, "skin"), quad_leg("leg_bl", 2.5, 21, 4, 0, 2, 3, "skin")],
                 {"scales": plates((140, 104, 64)), "skin": solid((176, 140, 110))}, legend={"E": (20, 16, 12, 255)}, shadow=0.5, seed=341, lighting=True)


def mole():
    """Topo: bola de terciopelo oscuro, hocico rosa, manos anchas para cavar y ojos diminutos."""
    head = part("head", (0, 21, -3), [box(-2, -2, -3, 4, 3, 3, "fur"), box(-1, -1, -5, 2, 2, 2, "nose")], anim="head")
    body = part("body", (0, 21, 1), [box(-3, -3, -3, 6, 5, 7, "fur")], anim="breathe")
    paw = part("leg_fr", (-3, 22, -2), [box(-2, 0, -2, 3, 2, 3, "nose")], anim="leg")
    back = part("leg_br", (-2, 22, 3), [box(-1, 0, -1, 2, 2, 2, "fur")], anim="leg", phase=1)
    return build("mole", [head, body, paw, mirror(paw), back, mirror(back)], {"fur": fur((44, 42, 50)), "nose": solid((232, 150, 160))},
                 shadow=0.35, seed=342, lighting=True)


def coconut_crab():
    """Cangrejo cocotero: caparazón ancho, dos pinzas grandes, ojos en pedúnculos y seis patas."""
    claw = part("arm_r", (-6, 18, -5), [box(-2, -1, -5, 3, 3, 5, "shell"), box(-3, -2, -9, 4, 4, 4, "shell")], anim="arm_r")
    eye = part("head", (0, 16, -5), [box(-3, -4, -1, 1, 4, 1, "eye"), box(2, -4, -1, 1, 4, 1, "eye")], anim="head")
    body = part("body", (0, 19, 0), [box(-6, -3, -5, 12, 5, 10, "shell"), box(-5, 2, -4, 10, 1, 8, "belly")], anim="breathe")
    legs_ = []
    for i, z in enumerate((-2, 1, 4)):
        leg = part(f"leg_r{i}", (-6, 20, z), [box(-5, 0, -1, 5, 1, 1, "shell"), box(-5, 0, -1, 1, 4, 1, "shell")], anim="leg", phase=i % 2)
        legs_ += [leg, mirror(leg)]
    build("coconut_crab", [body, eye, claw, mirror(claw)] + legs_, {"shell": solid((190, 70, 45), 14), "belly": solid((230, 190, 150), 8),
                                                                     "eye": solid((20, 20, 20), 4)}, shadow=0.5, seed=331, lighting=True)


def mimic():
    """Mímico: cofre de madera con tapa que muerde (anim jaw), dientes y lengua."""
    lid = part("lid", (0, 14, 7), [box(-7, -5, -14, 14, 5, 14, "wood"), box(-1, -2, -15, 2, 4, 1, "metal"),
                                   box(-6, 0, -13, 12, 1, 1, "tooth"), box(-6, 0, -13, 1, 1, 12, "tooth"), box(5, 0, -13, 1, 1, 12, "tooth")],
               anim="jaw", rot=(0, 0, 0))
    base = part("base", (0, 24, 0), [box(-7, -10, -7, 14, 10, 14, "wood"), box(-6, -11, -6, 12, 1, 12, "tongue"),
                                     box(-6, -11, -6, 12, 1, 1, "tooth")], [lid])
    build("mimic", [base], {"wood": solid((150, 100, 50), 12), "metal": solid((90, 90, 95), 8), "tooth": solid((240, 235, 220), 4),
                            "tongue": solid((170, 40, 60), 10)}, shadow=0.6, seed=330, lighting=True)


def dusk_rigs():
    squirrel()
    penguin()
    raven()
    firefly()
    naga()
    robed_caster("dusk_lich", (60, 30, 90), (210, 200, 180), (250, 160, 90, 255), 1.3, (200, 160, 60), 306)
    robed_caster("snow_queen", (150, 200, 240), (235, 240, 250), (150, 230, 255, 255), 1.25, (220, 240, 255), 310, skirt=True)
    hydra()
    ice_shield()
    minotaur()
    minotaur("minotaur_king", 1.8, crown=True, seed=311)


if __name__ == "__main__":
    main()
