"""
Piezas para modelar criaturas y vehículos («rigs»): cajas y partes, materiales que las pintan y build(), que guarda
assets/mimod/rigs/<nombre>.json (lo leen RigDefinition/RigModel en Java) y textures/entity/<nombre>.png (+_glow).

Coordenadas como en los modelos de Minecraft: Y hacia abajo, el suelo en y=24, el frente mira a -Z.
Animaciones por pieza: head, leg, arm_r, arm_l, wing, tail, cape, tendril, bob, spin, jaw, crawl, hop, breathe.
"""
import json
import math
import multiprocessing
import os
import random

from PIL import Image

from gen_textures import ROOT, _hash, _vnoise, clamp, glow_layer, hd_finish, jitter, mix, out, paint_box, plated, shade, surface

RIG_DIR = os.path.join(ROOT, "..", "rigs")


# ------------------------------------------------------------------------------------------- DSL

def box(x, y, z, w, h, d, mat, grow=0.0, face=None):
    return {"o": [x, y, z], "s": [w, h, d], "mat": mat, "grow": grow, "face": face}


def part(name, pivot, boxes=(), children=(), anim="none", phase=0.0, rot=(0, 0, 0)):
    return {"name": name, "pivot": list(pivot), "rot": list(rot), "anim": anim, "phase": phase,
            "boxes": list(boxes), "children": list(children)}


def mirror_box(b):
    """La caja simétrica en X; si no lleva dibujo (face) comparte el trozo de textura, que así ocupa la mitad."""
    x, y, z = b["o"]
    copy = dict(b, o=[-x - b["s"][0], y, z])
    return copy if b["face"] else dict(copy, twin=b)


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
    for W, H in [(64, 32), (64, 64), (128, 64), (128, 128), (256, 128), (256, 256), (512, 256), (512, 512)]:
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


def solid(base, amount=7, border=0.9):
    return lambda rng: surface(rng, base, amount, border)


def plates(base, tw=4, th=3, vein=None, chance=0.0):
    return kind("metal", lambda rng: plated(rng, base, tw, th, vein=vein, vein_chance=chance, vein_seed=rng.random() * 9))


def glow_tones(c):
    """El color que brilla, su luz y su sombra: los tres son emisivos."""
    c = tuple(c[:3])
    return (*c, 255), tuple(int(v + (255 - v) * 0.45) for v in c) + (255,), tuple(int(v * 0.8) for v in c) + (255,)


def glow(color):
    """Lo que brilla: cantos claros arriba a la izquierda y en sombra abajo a la derecha, como una gema."""
    mid, light, dark = glow_tones(color)

    def make(rng):
        def fn(f, x, y, fw, fh):
            if min(fw, fh) < 2:
                return light if y == 0 and fh > 1 else mid
            return light if x == 0 or y == 0 or x == y else dark if x == fw - 1 or y == fh - 1 else mid
        return fn
    make.glow = mid
    return make


def belly(base, under, dark=0.8):
    """Pelaje con vientre claro: aclara poco a poco por los costados, con el borde deshilachado."""
    def make(rng):
        top, low = fur(base, dark)(rng), fur(under, 0.88)(rng)
        seed = rng.randrange(9999)
        return lambda f, x, y, fw, fh: low(f, x, y, fw, fh) if f == "bottom" or f != "top" and y >= fh * (0.58 + 0.22 * _hash(x, 3, seed)) else top(f, x, y, fw, fh)
    return kind("fur", make)


def scales(base, line):
    """Escamas montadas unas sobre otras: cada una con su tono, el borde de abajo en sombra."""
    def make(rng):
        seed, edge = rng.randrange(9999), mix(base, line, 0.75)[:3]
        def fn(f, x, y, fw, fh):
            row = y // 2
            c = edge if y % 2 and (x + row) % 2 else shade(tuple(base[:3]), 0.86 + 0.3 * _hash((x + row) // 2, row, seed))
            return shade(jitter(rng, c, 3), 0.92 + 0.16 * _vnoise(x / 4, y / 4, seed))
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
    """Pelo: mechones de tres píxeles, cada uno con su tono entre `dark` y un poco más claro que el color."""
    def make(rng):
        seed = rng.randrange(9999)
        def fn(f, x, y, fw, fh):
            lock = (y + int(3 * _hash(x, 7, seed))) // 3
            c = shade(tuple(base[:3]), dark + (1.16 - dark) * (0.65 * _hash(x, lock, seed + len(f)) + 0.35 * _vnoise(x / 3, y / 3, seed)))
            return shade(jitter(rng, c, 3), 0.85 if f == "bottom" else 1)
        return fn
    return kind("fur", make)


def spotted(base, spot, chance):
    """Manchas redondeadas de otro color (chance = parte que cubren)."""
    def make(rng):
        seed = rng.randrange(9999)
        def fn(f, x, y, fw, fh):
            if _vnoise(x / 1.7 + 9 * len(f), y / 1.7, seed) > 0.84 - 0.8 * chance:
                return spot
            return shade(jitter(rng, tuple(base[:3]), 5), 0.9 + 0.2 * _vnoise(x / 3, y / 3, seed + 1))
        return fn
    return kind("skin", make)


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
                hot = vein and _vnoise(x / 5, y / 5, s + 9) > chance
                return glow_tones(vein)[1 if crack < 0.018 else 0] if hot else shade(jitter(rng, base, 4), 0.55)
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
    make = kind(texture, make)
    if under != flank:
        make.limb = hide(back, flank, flank, stripe, texture, every)     # en las patas, sin la banda clara del vientre
    return make


def feathers(base, tip):
    """Plumas: en alas y colas planas, remeras largas con la punta de otro color; en el cuerpo, filas de plumón."""
    def make(rng):
        seed = rng.randrange(9999)
        def fn(f, x, y, fw, fh):
            if f in ("top", "bottom") and fh > 5:
                t = y / (fh - 1)
                c = mix(base, tip, max(0, t * 1.5 - 0.5))[:3]
                k = 0.7 if x % 3 == 2 and t > 0.35 else 0.76 if t <= 0.35 and (y + x // 2) % 3 == 2 else 0.94 + 0.16 * _hash(x // 3, 1, seed)
                return shade(jitter(rng, c, 4), k * (0.85 if f == "bottom" else 1))
            k = 0.76 if (y + x // 2 % 2 * 2) % 4 == 3 else 0.92 + 0.2 * _hash(x // 2, (y + x // 2 % 2 * 2) // 4, seed)
            return shade(jitter(rng, mix(base, tip, 0.45 * y / max(1, fh - 1))[:3], 4), k)
        return fn
    return kind("fur", make)


def leafy(base, bloom=None):
    """Follaje: hojas en cuatro tonos con huecos en sombra y, si hay bloom, alguna flor o baya."""
    def make(rng):
        seed = rng.randrange(9999)
        def fn(f, x, y, fw, fh):
            n = 0.6 * _hash(x // 2 + y // 3, (y + x // 2) // 2, seed + len(f)) + 0.4 * _vnoise(x / 3, y / 3, seed)
            if bloom and _hash(x, y, seed + 5) > 0.97:
                return jitter(rng, bloom, 6)
            return shade(jitter(rng, base, 5), (0.55, 0.78, 0.96, 1.14, 1.34)[int(4.99 * n)])
        return fn
    return kind("skin", make)


def ore(rock, gem):
    """Roca con racimos de mineral incrustados (sombra alrededor y brillo dentro)."""
    def make(rng):
        stone, seed = rocky(rock)(rng), rng.randrange(9999)
        def fn(f, x, y, fw, fh):
            n = _vnoise(x / 1.9 + 7 * len(f), y / 1.9, seed)
            if n > 0.69:
                return jitter(rng, shade(gem, 1.3 if n > 0.86 else 1.05 if n > 0.76 else 0.8), 5)
            return shade(stone(f, x, y, fw, fh), 0.62) if n > 0.63 else stone(f, x, y, fw, fh)
        return fn
    return kind("bone", make)


def crystal(light, dark):
    """Cristal tallado: claro en la punta, una cara al sol y otra en sombra, y la arista brillante."""
    def make(rng):
        def fn(f, x, y, fw, fh):
            c = mix(light, dark, y / max(1, fh - 1))[:3]
            return shade(jitter(rng, c, 4), 1.25 if x == 0 or f == "top" and x == y else 1.06 if x < fw / 2 else 0.82)
        return fn
    return kind("generic", make)


def torn(base, dark=None, rows=4):
    """Tela raída: pliegues, más oscura hacia abajo y el borde de abajo deshilachado (transparente)."""
    def make(rng):
        seed = rng.randrange(9999)
        def fn(f, x, y, fw, fh):
            if f == "bottom":
                return None
            if f != "top" and y >= fh - rows * _hash(x, 5, seed + len(f)):
                return None
            c = mix(base, dark or shade(base, 0.5), y / max(1, fh - 1) if f != "top" else 0)[:3]
            return shade(jitter(rng, c, 4), 0.78 if x % 3 == 2 and f != "top" else 0.94 + 0.14 * _vnoise(x / 2, y / 4, seed))
        return fn
    return kind("canvas", make)


def membrane(root, tip, mote=None, worn=0.0, nerve=3):
    """Aleta: del color de la punta al de la raíz, con nervios, motas de luz y (worn) el borde mordido por los años."""
    def make(rng):
        seed = rng.randrange(9999)
        def fn(f, x, y, fw, fh):
            if worn and y < fh * worn * _vnoise(x / 1.7, 3, seed) or worn and _vnoise(x / 1.4, y / 1.4, seed + 2) > 0.95 - worn * 0.2:
                return None
            if mote and _hash(x, y, seed) > 0.975:
                return glow_tones(mote)[0]
            c = mix(tip, root, y / max(1, fh - 1))[:3]
            return shade(jitter(rng, c, 4), 0.8 if x % nerve == nerve - 1 else 0.95 + 0.12 * _vnoise(x / 3, y / 5, seed))
        return fn
    return kind("canvas", make)


def fleece(base):
    """Lana: rizos redondos con sombra entre ellos."""
    def make(rng):
        seed = rng.randrange(9999)
        def fn(f, x, y, fw, fh):
            u, v = (x + y // 3 % 2) % 3, y % 3
            k = 1.1 if (u, v) == (0, 0) else 0.8 if u == 2 and v == 2 else 1.0 if u < 2 and v < 2 else 0.9
            return shade(jitter(rng, base, 4), k * (0.92 + 0.14 * _vnoise(x / 4, y / 4, seed)))
        return fn
    return kind("fur", make)


def bark(base):
    """Corteza o raíz: surcos verticales."""
    def make(rng):
        seed = rng.randrange(9999)
        return lambda f, x, y, fw, fh: shade(jitter(rng, base, 5), 0.62 if _hash(x, y // 5, seed) < 0.24 else 0.88 + 0.3 * _hash(x, y // 3, seed + 1))
    return kind("wood", make)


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

def reduce(image, keep, colors=128):
    """Pocos colores (sin que se note) para que la textura ocupe la tercera parte; los que brillan quedan exactos."""
    small = image.convert("RGB").quantize(colors, method=Image.Quantize.MAXCOVERAGE).convert("RGB")
    src, dst = image.load(), small.load()
    out_ = Image.new("RGBA", image.size)
    new, keep = out_.load(), {c[:3] for c in keep}
    for y in range(image.height):
        for x in range(image.width):
            c = src[x, y]
            if c[3]:
                new[x, y] = c if c[:3] in keep else (*dst[x, y], c[3])
    return out_


def build(name, parts, mats, glow_colors=(), legend=None, scale=1.0, shadow=0.5,
          held_items=False, follow_pitch=False, slime_size=False, seed=1, variants=None):
    """Guarda modelo y textura (al doble de resolución, ver hd_finish).
    variants: {sufijo: (materiales, leyenda)} -> texturas extra entity/<nombre>_<sufijo>.png con las mismas UV."""
    def painted(b):
        return painted(b["twin"]) if "twin" in b else b
    boxes = list({id(b): b for b in (painted(b) for p in walk(parts) for b in p["boxes"])}.values())
    W, H = pack(boxes)
    limbs = {id(painted(b)) for p in walk(parts) if p["anim"] in ("leg", "crawl", "arm_r", "arm_l") for b in p["boxes"]}

    def paint(materials, faces):
        rng = random.Random(seed)
        image = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        for b in boxes:
            make = materials[b["mat"]]
            paint_box(image, *b["uv"], *b["s"], (getattr(make, "limb", make) if id(b) in limbs else make)(rng))
            if b["face"]:
                paint_face(image, b, faces or {})
        glowing = [b for b in boxes if getattr(materials[b["mat"]], "glow", None)]
        keep = [t for c in [*glow_colors, *(materials[b["mat"]].glow for b in glowing)] for t in glow_tones(c)]
        image = hd_finish(image, [(*b["uv"], *b["s"], None if b in glowing else getattr(materials[b["mat"]], "kind", "generic"))
                                  for b in boxes], keep, seed=seed)
        return reduce(image, keep)
    img = paint(mats, legend)
    out(f"entity/{name}.png", img)
    for suffix, (variant_mats, variant_legend) in (variants or {}).items():
        skin = paint(variant_mats, variant_legend)
        if skin.tobytes() != img.tobytes():         # la que es igual que la de base no se repite
            out(f"entity/{name}_{suffix}.png", skin)
    if glow_colors:
        out(f"entity/{name}_glow.png", glow_layer(img, [t for c in glow_colors for t in glow_tones(c)]))

    def strip(p):
        return {"name": p["name"], "pivot": p["pivot"], "rot": p["rot"], "anim": p["anim"], "phase": p["phase"],
                "boxes": [{"o": b["o"], "s": b["s"], "uv": painted(b)["uv"], "grow": b["grow"]} for b in p["boxes"]],
                "children": [strip(c) for c in p["children"]]}
    os.makedirs(RIG_DIR, exist_ok=True)
    with open(os.path.join(RIG_DIR, name + ".json"), "w") as f:
        json.dump({"texture": [W, H], "scale": scale, "shadow": shadow, "glow": bool(glow_colors),
                   "held_items": held_items, "follow_pitch": follow_pitch, "slime_size": slime_size,
                   "parts": [strip(p) for p in parts]}, f, separators=(",", ":"))


def four(x, y, front, back, limb, hind=None, bx=None):
    """Cuatro patas a juego: `limb` son las cajas de la delantera derecha (`hind`, las de detrás si son distintas)."""
    fr = part("leg_fr", (-x, y, front), limb, anim="leg")
    br = part("leg_br", (-(bx or x), y, back), hind or limb, anim="leg", phase=1)
    return [fr, mirror(fr), br, mirror(br)]


def paw(w, length, mat="coat", foot="foot", claw=None):
    """Pata con zarpa: muslo, caña y pie que asoma por delante (con uñas si hay claw)."""
    half = length // 2
    boxes = [box(-w / 2, -1, -w / 2, w, half + 1, w, mat, 0.1), box(-w / 2 + 0.5, half, -w / 2 + 0.5, w - 1, length - half - 1, w - 1, mat), box(-w / 2, length - 2, -w / 2 - 1, w, 2, w + 1, foot)]
    return boxes + ([box(x, length - 1, -w / 2 - 1.8, 1, 1, 1, claw) for x in ((-w / 2, w / 2 - 1) if w < 4 else (-w / 2, -0.5, w / 2 - 1))] if claw else [])


def hoof(w, length, mat="coat", foot="hoof", low=None):
    """Pata con pezuña: muslo ancho, caña fina y casco."""
    half = length // 2
    return [box(-w / 2, -1, -w / 2, w, half + 1, w, mat, 0.1), box(-w / 2 + 0.5, half, -w / 2 + 0.5, w - 1, length - half - 1, w - 1, low or mat), box(-w / 2, length - 2, -w / 2, w, 2, w, foot, 0.05)]


def shards(mat, *specs, name="shard"):
    """Pinchos o cristales inclinados: (x, y, z, alto, giro x, giro z[, ancho])."""
    out_ = []
    for i, (x, y, z, h, rx, rz, *w) in enumerate(specs):
        t = w[0] if w else 1
        out_.append(part(f"{name}{i}", (x, y, z), [box(-t / 2, -h, -t / 2, t, h, t, mat)], rot=(rx, 0, rz)))
    return out_


def run(jobs, names=()):
    """Lanza los trabajos repartidos entre los núcleos; con nombres, solo las funciones que los contengan."""
    global JOBS
    JOBS = [j for j in jobs if not names or any(n in str(j) for n in names)]
    with multiprocessing.get_context("fork").Pool() as pool:
        pool.map(_job, range(len(JOBS)), chunksize=1)


def _job(i):
    fn, *args = JOBS[i]
    fn(*args)
