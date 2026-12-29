"""
Armaduras con volumen: rigs/armor_<set>.json, su textura y los cuatro iconos (sacados del propio modelo).

Cada set = una función de SUITS que llama a `suit(...)` con lo que lleva cada pieza encima de su cáscara:
helm, chest, arm (brazo derecho), belt, leg (muslo derecho) y boot; el lado izquierdo es el espejo.
La cáscara tiene las medidas de la armadura vanilla (así encajan los adornos de herrería) y se pinta con filas de letras:
m metal, l claro, d oscuro, t adorno, u su sombra, s segundo material, v su sombra, b hueso, g gema que brilla, k rendija, «.» hueco.
Un set: `python3 gen_armor.py jade opal`.
"""
import json
import math
import os
import sys

from PIL import Image

from rigkit import (box, build, cloth, crystal, feathers, glow, gradient, kind, mirror, part, riveted, run, scales, shards, torn, RIG_DIR)
from gen_textures import ROOT, _hash, _vnoise, jitter, out, shade


# ------------------------------------------------------------------------------------------- pintura de la cáscara

def shell(pal, finish="plate", front=(), side=(), back=(), top=(), fill="m"):
    """Pinta una cáscara con sus filas de letras; las caras de los lados se escriben de delante a atrás."""
    faces = {"front": front, "left": side, "right": side, "back": back, "top": top}

    def make(rng):
        seed = rng.randrange(9999)

        def fn(f, x, y, fw, fh):
            rows = faces.get(f, ())
            if f == "top" and front and front[0][0] == ".":
                return None
            i = fw - 1 - x if f == "right" else x
            ch = rows[y][i] if y < len(rows) and i < len(rows[y]) else fill
            if ch == ".":
                return None
            if ch == "g":
                return pal["g"]
            base = pal[{"l": "m", "d": "m", "u": "t", "v": "s"}.get(ch, ch)]
            c = shade(tuple(base[:3]), {"l": 1.3, "d": 0.62, "u": 0.68, "v": 0.66}.get(ch, 1.0) * (1.12 - 0.26 * y / max(1, fh)))
            if ch in "mld":
                if finish == "scale":
                    row = y // 2
                    c = shade(c, 0.74 if y % 2 and (x + row) % 2 else 0.92 + 0.22 * _hash((x + row) // 2, row, seed))
                elif finish == "lamellar":
                    c = shade(c, 0.6 if y % 3 == 2 else 1.12 if y % 3 == 0 else 1.0)
                elif finish == "sculk":         # piel oscura con manchas, venas y motas de alma encendidas
                    n, vein = _vnoise(x / 2.2, y / 2.2, seed + len(f)), abs(_vnoise(x / 3, y / 3, seed + 9 * len(f)) - 0.5)
                    if _hash(x, y, seed + len(f)) > 0.984:
                        return pal["g"]
                    c = shade(tuple(pal["t"][:3]), 0.8) if vein < 0.035 else shade(c, 0.62 if n < 0.38 else 0.95 if n < 0.62 else 1.3)
                elif finish == "facet":         # tallada: rombos de tres tonos
                    c = shade(c, (0.74, 1.0, 1.32)[((x + y) // 3 * 2 + (x - y) // 3) % 3])
                elif finish == "ripple":        # ondas concéntricas, como el agua al sonar
                    c = shade(c, (1.24, 1.0, 0.8)[int(math.hypot(x - fw / 2 + 0.5, y - fh / 2 + 0.5)) % 3])
                elif finish == "bone":
                    c = shade(c, 0.86 + 0.24 * _vnoise(x / 2, y / 3, seed))
                elif x == 0 or y == 0:
                    c = shade(c, 1.18)
                elif x == fw - 1 or y == fh - 1:
                    c = shade(c, 0.78)
            return jitter(rng, c, 4)
        return fn
    return kind({"scale": "scales", "bone": "bone", "sculk": "bone"}.get(finish, "metal"), make)


CLOSED = ["mmmttmmm", "lmmttmml", "dddttddd", "kgguuggk", "dkkuukkd", "mdmuumdm", "mddkkddm", "mmmddmmm"]
OPEN = ["mmmttmmm", "tttttttt", "m......m", "m......m", "u......u", "mu....um", "mm....mm", "umu..umu"]
SPARTAN = ["mmmttmmm", "mmmttmmm", "tttuuttt", "t..uu..t", "mt.uu.tm", "mmt..tmm", "mmt..tmm", "mut..tum"]
SKULL = ["bbbbbbbb", "bbbbbbbb", "bkkbbkkb", "bkgbbgkb", "bkkbbkkb", "bbbkkbbb", "dbbbbbbd", "bkbkkbkb"]
CHEEK = ["mmmmmmmm", "mmmmmmmm", "tttttttt", "mmmmmmmm", "mmmmmmmm", "mdmmmmmd", "mmmmmmmm", "uuuuuuuu"]
RIDGE = ["mmmttmmm"] * 8

BREAST = ["tttddttt", "mmmmmmmm", "mlmmmmlm", "mmmmmmmm", "mmmmmmmm", "dmmmmmmd", "kddmmddk", "tuuuuuut", "mmmddmmm", "dddkkddd", "mmmddmmm", "tuuuuuut"]
BELLY = ["tmmmmmmt", "mmssssmm", "mssssssm", "mvvvvvvm", "mssssssm", "mvvvvvvm", "mssssssm", "mvvvvvvm", "mmssssmm", "mmvvvvmm", "mmssssmm", "tuuuuuut"]
RIBS = ["bbbddbbb", "kkkbbkkk", "bbbbbbbb", "bkkbbkkb", "kbbbbbbk", "bkkbbkkb", "kbbbbbbk", "kkkbbkkk", "kkkbbkkk", "dddbbddd", "kkkbbkkk", "bbbbbbbb"]
SPINE = ["tttttttt", "mmmuummm", "mmmttmmm", "mmmuummm", "mmmttmmm", "mmmuummm", "mmmttmmm", "mmmuummm", "mmmttmmm", "ddduuddd", "mmmttmmm", "tuuuuuut"]
SLEEVE = ["llll", "mmmm", "mmmm", "tttt", "ssss", "vsvs", "svsv", "vsvs", "tttt", "mmmm", "mmmm", "uuuu"]
BELT = ["........"] * 7 + ["uuuuuuuu", "tttggttt", "uuuuuuuu", "mmmddmmm", "mmmddmmm"]
BELT_SIDE = ["...."] * 7 + ["uuuu", "tttt", "uuuu", "mmmm", "mmmm"]
GREAVE = ["mmmm", "mlmm", "mmmm", "mmmm", "dddd", "ssss", "vsvs", "uuuu", "mlmm", "mmmm", "dddd", "uuuu"]
BOOT = ["...."] * 6 + ["tttt", "mlmm", "mmmm", "dddd", "mmmm", "kkkk"]


# ------------------------------------------------------------------------------------------- piezas

def horn(name, at, rot, segments, mat):
    """Cuerno de tramos encadenados: (grosor, largo, giro x, giro z) desde la base; el primero toma el giro de `rot`."""
    def chain(i):
        w, length, *bend = segments[i]
        kids = [chain(i + 1)] if i + 1 < len(segments) else []
        return part(name if i == 0 else f"s{i}", at if i == 0 else (0, 0.4 - segments[i - 1][1], 0),
                    [box(-w / 2, -length, -w / 2, w, length, w, mat[min(i, len(mat) - 1)] if isinstance(mat, list) else mat)], kids,
                    rot=rot if i == 0 else (bend[0], 0, bend[1]))
    return chain(0)


def spire(name, at, rot, w, h):
    """Cristal que se afila: tramos cada vez más finos y claros (materiales low, mid y tip)."""
    boxes, y = [], 0
    for i in range(w):
        length = round(h * {1: (1,), 2: (0.62, 0.38), 3: (0.46, 0.3, 0.24)}[w][i])
        boxes.append(box(-(w - i) / 2, -y - length, -(w - i) / 2, w - i, length, w - i, ("low", "mid", "tip")[i + 3 - w]))
        y += length
    return part(name, at, boxes, rot=rot)


def disc(name, at, rings, axis="z", anim="none", rot=(0, 0, 0)):
    """Discos octogonales apilados hacia fuera: (radio, material) de detrás a delante."""
    boxes = []
    for i, (radius, mat) in enumerate(rings):
        d = -0.5 - 0.45 * i
        for k, (a, b) in enumerate(((radius, radius - 1), (radius - 1, radius)) if radius > 1 else ((1, 1),)):      # el segundo, un pelo más fuera: así no parpadean
            boxes.append(box(-a, -b, d - 0.05 * k, 2 * a, 2 * b, 1, mat) if axis == "z" else box(d - 0.05 * k, -b, -a, 1, 2 * b, 2 * a, mat))
    return part(name, at, boxes, rot=rot, anim=anim)


def fan(name, at, rays, web=3, step=(0, 0, 0), rot=(0, 0, 0), anim="none"):
    """Aleta: espinas de hueso (giro, largo) con la membrana tendida hasta la siguiente; `step` separa sus bases."""
    return part(name, at, [], [part(f"ray{i}", tuple(i * v for v in step), [box(-0.5, -h, -0.5, 1, h, 1, "ivory", -0.12), *([box(0, 1 - h, 0, 0, h - 1, web, "web")] if i + 1 < len(rays) else [])], rot=(a, 0, 0))
                               for i, (a, h) in enumerate(rays)], rot=rot, anim=anim)


def both(*parts):
    """Cada pieza del lado derecho (nombre acabado en _r) y su simétrica."""
    return [q for p in parts for q in (p, mirror(p))]


def plate(name, at, size, mat, rot=(0, 0, 0), kids=(), more=(), anim="none", phase=0.0):
    """Placa que cuelga de su borde de arriba, centrada en x y z."""
    w, h, d = size
    return part(name, at, [box(-w / 2, 0, -d / 2, w, h, d, mat), *more], kids, rot=rot, anim=anim, phase=phase)


def pauldron(mat, trim, tiers=2, w=5, spread=12, kids=()):
    """Hombrera de placas escalonadas, cada una más caída que la anterior y con su ribete."""
    out_ = []
    for i in range(tiers):
        out_.append(part(f"tier{i}", (0.8, -3.6 + 1.9 * i, 0), [box(-w - 0.6 * i, -0.8, -3.5, w + 1, 2, 7, mat, 0.25 - 0.1 * i), box(-w - 0.6 * i, 0.7, -3.5, w + 1, 1, 7, trim, 0.32 - 0.1 * i)],
                         kids if i == 0 else (), rot=(0, 0, spread - 24 * i)))
    return out_


def cuff(mat, trim):
    """Guantelete que sobresale del antebrazo."""
    return [box(-4.5, 5.6, -3.5, 7, 3, 7, mat, 0.1), box(-4.5, 4.7, -3.5, 7, 1, 7, trim, 0.25)]


def knee(mat):
    return part("knee", (0, 5, -2.6), [box(-1.5, -1.5, -0.8, 3, 3, 1, mat, 0.2), box(-1, -1, -1.4, 2, 2, 1, mat)])


def tasset(mat, trim, length=4):
    """Faldón de placas: una al costado y otra delante de cada muslo."""
    return [plate("hip", (-2.3, -0.6, 0), (1, length, 5), mat, (0, 0, 9), more=[box(-0.6, length - 0.6, -2.6, 1, 1, 5, trim, 0.12)]),
            plate("thigh", (-0.1, -0.6, -2.5), (4, length, 1), mat, (-6, 0, 0), more=[box(-2, length - 0.6, -0.6, 4, 1, 1, trim, 0.12)])]


def toe(mat, claw=None):
    boxes = [box(-2, 10, -4, 4, 2, 2, mat, 0.75)]
    return boxes + ([box(x, 11.2, -5.8, 1, 1, 2, claw, 0.05) for x in (-2, -0.5, 1)] if claw else [])


def gem(x, y, z, w=2, h=3, trim="trim"):
    """Gema engastada en el pecho."""
    return [box(x - w / 2 - 1, y - h / 2 - 0.5, z, w + 2, h + 1, 1, trim, -0.1), box(x - w / 2, y - h / 2 - 1, z + 0.1, w, h + 2, 1, trim, -0.1), box(x - w / 2, y - h / 2, z - 0.35, w, h, 1, "gem")]


# ------------------------------------------------------------------------------------------- montaje

def suit(name, pal, mats, arts, helm, chest, arm, belt, leg, boot, finish="plate", seed=1, glows=()):
    """`arts` = filas de la cáscara por pieza (helm, chest, arm, belt, leg, boot); cada pieza = (cajas, partes hijas)."""
    plain = ["mmmmmmmm", "mmmmmmmm", "tttttttt"] + ["mmmmmmmm"] * 4 + ["uuuuuuuu"]
    default = {"helm": (OPEN, CHEEK, plain, RIDGE), "chest": (BREAST, ["tmmt"] + ["mmmm"] * 6 + ["uuuu", "mmmm", "dddd", "mmmm", "uuuu"], SPINE, ()), "arm": (SLEEVE,) * 3 + ((),), "belt": (BELT, BELT_SIDE, [r.replace("g", "t") for r in BELT], ()),
               "leg": (GREAVE,) * 3 + ((),), "boot": (BOOT,) * 3 + ((),)}

    def paint(piece, front=None, side=None, back=None, top=None, options=None):
        rows = [own if own is not None else base for own, base in zip((front, side, back, top), default[piece])]
        if back is None and piece in ("arm", "leg") and front is not None:
            rows[2] = front
        return shell(pal, front=rows[0], side=rows[1], back=rows[2], top=rows[3], **{"finish": finish, **(options or {})})
    materials = {**{piece: paint(piece, *arts.get(piece, ())) for piece in default}, "trim": riveted(pal["t"]), "metal": riveted(pal["m"]), "second": riveted(pal["s"]), "gem": glow(pal["g"]), "bone": gradient(pal["b"], shade(pal["b"], 0.72)),
                 **mats}
    piece = lambda n, base, extra: part(n, (0, 0, 0), [base, *extra[0]], extra[1])
    right_arm = part("right_arm", (-5, 2, 0), [box(-3, -2, -2, 4, 12, 4, "arm", 1.0), *arm[0]], arm[1])
    right_leg = part("right_leg", (-1.9, 12, 0), [], [piece("greave", box(-2, 0, -2, 4, 12, 4, "leg", 0.4), leg), piece("boot", box(-2, 0, -2, 4, 12, 4, "boot", 0.9), boot)])
    parts = [part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "helm", 1.0), *helm[0]], helm[1]), part("hat", (0, 0, 0)),
             part("body", (0, 0, 0), [], [piece("chest", box(-4, 0, -2, 8, 12, 4, "chest", 0.99), chest), piece("belt", box(-4, 0, -2, 8, 12, 4, "belt", 0.5), belt)]),
             right_arm, mirror(right_arm, "left_arm"), right_leg, mirror(right_leg, "left_leg")]
    build("armor_" + name, parts, materials, [pal["g"], *glows], {k: (*c[:3], 255) for k, c in pal.items()}, seed=seed)
    icons(name)


def palette(m, t, s, g, b=(214, 208, 186), k=(14, 10, 18)):
    return {"m": m, "t": t, "s": s, "g": (*g, 255), "b": b, "k": (*k, 255)}


# ------------------------------------------------------------------------------------------- sets

def void():
    """Caballero del vacío: yelmo cerrado con visor en T, cresta de cuchilla y cristales que le crecen por la espalda."""
    p = palette((78, 48, 132), (198, 178, 240), (38, 26, 62), (110, 235, 255), k=(14, 6, 24))
    fin = part("crest", (0, -9, 0), [box(-1, -0.6, -5.6, 2, 1, 11, "trim"), *(box(-0.5, y, z, 1, h, 3, "crystal") for y, z, h in ((-2.4, -5, 2), (-4, -2, 4), (-5.8, 1, 6), (-4.8, 4, 7)))])
    ear = part("ear_r", (-5, -5, 0), [box(-1, -2, -2, 1, 4, 4, "trim"), box(-1.4, -5, 1, 1, 5, 2, "crystal"), box(-1.2, -7, 2.6, 1, 4, 1, "crystal")], rot=(-22, 0, -8))
    suit("void", p, {"crystal": crystal((150, 240, 255), (92, 58, 178))}, {"helm": (CLOSED, CHEEK, ["mmmttmmm"] * 7 + ["uuuuuuuu"], RIDGE)},
         ([box(-4, -7.2, -5.9, 8, 1, 1, "trim"), box(-1, -6, -5.7, 2, 7, 1, "metal")], [fin, *both(ear)]),
         ([box(-4.5, 0.6, -3.8, 4, 5, 1, "metal"), box(0.5, 0.6, -3.8, 4, 5, 1, "metal"), *gem(0, 3.4, -4.4), box(-4, -1.8, -3.6, 8, 1, 7, "trim", 0.2)],
          shards("crystal", (-2.5, 3, 3, 6, -50, -18, 2), (2.5, 3, 3, 6, -50, 18, 2), (0, 6, 3, 5, -62, 0, 2), (-1.6, 9, 3, 3, -60, -20), (1.6, 9, 3, 3, -60, 20))),
         (cuff("metal", "trim"), pauldron("metal", "trim", kids=shards("crystal", (-3.6, -0.6, -1.5, 4, 14, -26, 2), (-2.4, -0.6, 1.8, 5, -16, -14, 2), (-4.6, 0, 1, 3, -8, -46)))),
         ([], []), ([], [knee("trim"), *tasset("metal", "trim")]), (toe("metal"), shards("crystal", (-2.6, 7.5, 1, 3, -26, -28))), seed=800)


def warden():
    """La piel del Warden: se mira desde dentro de sus fauces, con las antenas en alto y el corazón latiendo tras las costillas."""
    p = palette((22, 70, 84), (52, 164, 160), (10, 30, 38), (70, 250, 234), (216, 212, 186), (2, 9, 13))
    skin = lambda *rows: (list(rows) or ["mmmmmmmm"] * 8,)
    palm = box(-6, -6, -0.5, 4, 6, 1, "antler", 0, ["....", ".g..", ".g..", "..g.", "..gg", "...."])
    palm["both"] = True
    antler = part("tendril_r", (-4.8, -6.4, 0.6), [box(-3, -1.5, -0.5, 4, 3, 1, "antler"), palm, *(box(x, y, -0.5, w, h, 1, "antler") for x, y, w, h in ((-7, -9, 1, 5), (-5, -10, 1, 4), (-3, -8, 1, 2), (-9, -4, 3, 1), (-9, -6, 1, 2))),
                                                   *(box(x, y, -0.5, 1, 1, 1, "gem", 0.1) for x, y in ((-7, -10), (-5, -11), (-3, -9), (-9, -7)))], rot=(-8, 16, 0), anim="tendril")
    fangs = [box(x - 0.5, -5.6, -7, 1, h, 1, "bone") for x, h in ((-3.8, 2), (-2.2, 1), (-0.7, 1), (0.7, 1), (2.2, 1), (3.8, 2))] + [box(x - 0.5, -0.8 - h, -7, 1, h, 1, "bone") for x, h in ((-3, 2), (-1.5, 1), (0, 1), (1.5, 1), (3, 2))]
    ribs = both(*(part(f"rib{i}_r", (-0.7, 1 + 2.1 * i, -4), [box(-4, -0.5, -0.4, 4, 1, 1, "bone", 0.05), box(-4.7, -0.5, 0, 1, 1, 7, "bone", 0.05)], rot=(0, 0, -9 - 3 * i)) for i in range(4)))
    heart = part("heart", (0, 4.6, -3.5), [box(-2, -1.5, -0.5, 4, 3, 1, "gem"), box(-1, -2.5, -0.5, 2, 5, 1, "gem", 0.05)], anim="pulse")
    spine = [part(f"vert{i}", (0, 0.4 + 2.3 * i, 3), [box(-1.5, 0, -0.3, 3, 2, 1, "bone"), box(-0.5, 0.4, 0.6, 1, 1, 4 - i // 2, "bone")], rot=(24, 0, 0)) for i in range(5)]
    shrieker = part("shrieker", (-2, -2.6, 0), [box(-3.5, -1.5, -3.5, 7, 4, 7, "skin", 0.15), box(-2.5, -2, -2.5, 5, 1, 5, "second", 0.1)],
                    [part("soul", (0, -1.9, 0), [box(-1.5, -0.5, -1.5, 3, 1, 3, "gem")], anim="pulse"), *(horn(f"fang{i}", (x, -1.4, z), (z * -7, 0, x * 7), [(2, 2), (1, 3, z * 9, x * -9)], "bone") for i, (x, z) in enumerate(((-2.8, -2.8), (2.4, -2.8), (-2.8, 2.8), (2.4, 2.8))))], rot=(0, 0, -20))
    vines = lambda n, at, rot, *drops: part(n, at, [q for x, h in drops for q in (box(x, 0, -0.5, 2, h, 1, "skin", -0.05), box(x + 0.5, h - 0.3, -0.5, 1, 1, 1, "gem"))], rot=rot, anim="cape")
    suit("warden", p, {"skin": shell(p, "sculk"), "antler": gradient((92, 206, 198), (24, 96, 106))},
         {"helm": (["mmmmmmmm", "mmmmmmmm", "kkkkkkkk", "kkkkkkkk", "kggkkggk", "kkkkkkkk", "kkkkkkkk", "mmmmmmmm"], *(["mmmmmmmm"] * 8,) * 3),
          "chest": (["mmmmmmmm", "mkkkkkkm", *["kkkkkkkk"] * 7, "mkkkkkkm", "mmkkkkmm", "mmmmmmmm"], ["mmmm", "kkkk"] * 4 + ["mmmm"] * 4, ["mmmmmmmm"] * 12), "arm": (["mmmm"] * 12,) * 2, "leg": (["mmmm"] * 12,) * 2,
          "belt": (["........"] * 7 + ["mmmmmmmm"] * 5, ["...."] * 7 + ["mmmm"] * 5, ["........"] * 7 + ["mmmmmmmm"] * 5), "boot": (["...."] * 6 + ["mmmm"] * 5 + ["kkkk"],) * 2},
         ([box(-4.5, -9.6, -7, 9, 4, 4, "skin", 0.2), box(-3.5, -10.6, -5, 7, 1, 8, "skin", 0.2), box(-4.5, -0.8, -7, 9, 2, 5, "skin", 0.15), box(-3, -7, 4.6, 6, 5, 1, "skin", 0.1), *fangs], [*both(antler)]),
         ([box(-5, -1.7, -4, 10, 2, 8, "skin", 0.1)], [heart, *ribs, *spine]),
         ([box(-4.5, 5, -3.5, 7, 5, 7, "skin", 0.15), box(-5, 5.4, -2, 1, 4, 4, "bone", 0.05)], [shrieker, *(horn(f"claw{i}", (-3.9 + 2.5 * i, 9.6, -2.8), (-152, 0, 0), [(1, 2), (1, 2, -26, 0)], "bone") for i in range(3))]),
         ([box(-3, 8.2, -3.2, 6, 2, 1, "bone"), box(-1, 7.4, -3.4, 2, 4, 1, "bone"), *(box(s * 4.2 - 0.5, 7.6, -2.5, 1, 3, 5, "bone") for s in (-1, 1))],
          [vines("front", (0, 10.4, -2.9), (-6, 0, 0), (-3, 4), (-1, 7), (1, 5)), vines("back", (0, 10.4, 2.9), (9, 0, 0), (-4, 6), (-2, 9), (0, 7), (2, 10))]),
         ([], [knee("bone"), part("hip", (-2.4, -0.4, 0), [box(-0.6, 0.6 + 1.9 * i, -2.5, 1, 1, 5, "bone") for i in range(2)] + [box(-0.3, 0, -2.5, 1, 4, 5, "skin", 0.05)], rot=(0, 0, 10))]),
         ([box(-2, 9, -4.4, 4, 3, 3, "skin", 0.7), *(box(x, 10.8, -6.8, 1, 1, 3, "bone") for x in (-2.3, -0.5, 1.3))], []), finish="sculk", seed=870)


def wither():
    """Los tres cráneos del Wither: uno por yelmo y otro en cada hombro, sobre costillas quemadas."""
    p = palette((52, 50, 58), (96, 92, 104), (24, 22, 28), (240, 48, 40), (92, 88, 98), (6, 4, 6))
    skull = part("skull", (-1.2, -3.4, 0), [box(-3, -4, -3, 6, 5, 6, "char", 0.1, SHOULDER_SKULL), box(-2, 0.8, -3, 4, 1, 4, "teeth")], shards("char", (-2.4, -4, 1, 3, -30, -22), (2.4, -4, 1, 3, -30, 22)), rot=(6, 12, 0))
    spine = [part(f"vert{i}", (0, 0.6 + 2.4 * i, 2.9), [box(-1, 0, -0.2, 2, 2, 1, "char"), box(-0.5, 0.4, 0.6, 1, 1, 3 - (i > 2), "teeth")], rot=(18, 0, 0)) for i in range(5)]
    suit("wither", p, {"char": gradient((74, 70, 80), (34, 32, 38)), "teeth": gradient((186, 180, 176), (96, 90, 94)), "shroud": torn((48, 34, 40), (12, 10, 14), 5)},
         {"helm": (SKULL, ["bbbbbbbb"] * 5 + ["bdbbbbbb", "ddkbbbbb", "kkkddddd"], ["bbbbbbbb"] * 7 + ["dddddddd"], ["bbbbbbbb"] * 8), "chest": (RIBS, ["bbbb", "kkkk"] * 6, ["bbbbbbbb", "kkkbbkkk"] * 6)},
         ([box(-4, -6.6, -6, 8, 1, 2, "char"), box(-3, 0.4, -5.8, 6, 2, 4, "char"), *(box(x, -0.4, -5.9, 1, 1, 1, "teeth") for x in (-2.5, -0.5, 1.5))],
          [*both(horn("horn_r", (-3.6, -8, -1.5), (24, 0, -34), [(2, 3), (1, 4, 16, 22)], ["char", "teeth"])), *shards("char", (0, -8.6, -2, 3, 0, 0), (0, -8.6, 1.5, 2, -20, 0), (-2.2, -8.6, 2, 3, -24, -12), (2.2, -8.6, 2, 3, -24, 12))]),
         ([box(s * 2.6 - 2, 1.2 + 2 * i, -4 + 0.2 * i, 4, 1, 1, "char", 0.12) for i in range(4) for s in (-1, 1)] + [box(-1, 0.5, -4.3, 2, 9, 1, "char"), box(-1, 2.6, -4.7, 2, 2, 1, "gem")], spine),
         (cuff("char", "teeth"), [skull]), ([], [plate("shroud", (0, 10, 2.6), (8, 11, 1), "shroud", (8, 0, 0), anim="cape")]),
         ([], [knee("char"), *tasset("char", "teeth")]), (toe("char", "teeth"), []), seed=930)


SHOULDER_SKULL = ["......", ".kkkk.", ".gkkg.", "..kk..", "kbkkbk"]


def umbrite():
    """Caballero de sombra: placas oscuras talladas, visor en V y grandes cristales que le salen de la cresta, los hombros y la espalda."""
    p = palette((78, 44, 108), (196, 132, 222), (32, 18, 46), (255, 150, 242), k=(16, 5, 22))
    crest = [spire(f"crest{i}", (0, -8.6 + 0.5 * (i == 3), z), (rx, 0, 0), w, h) for i, (z, rx, w, h) in enumerate(((-3.6, -14, 2, 6), (-1.2, -30, 3, 10), (1.6, -50, 3, 9), (4, -76, 2, 7)))]
    side = both(spire("side_r", (-3.2, -8.4, -1.6), (-26, 0, -26), 2, 6), spire("low_r", (-4.6, -6.6, 1.4), (-52, 0, -42), 2, 6))
    wings = both(*(spire(f"wing{i}_r", (-1.8 - 0.3 * i, 2 + 2.3 * i, 3), (-34, 0, rz), w, h) for i, (rz, w, h) in enumerate(((-30, 3, 11), (-62, 2, 9), (-96, 2, 7)))))
    geode = part("geode", (-1.6, -2.7, 0), [box(-3.5, -1.5, -3.5, 7, 3, 7, "facet", 0.2), box(-3.5, 1.2, -3.5, 7, 1, 7, "trim", 0.28)],
                 [spire("c0", (-2, -0.6, 0), (0, 0, -38), 3, 9), spire("c1", (-0.6, -1, -2), (22, 0, -14), 2, 6), spire("c2", (-0.8, -1, 2.2), (-26, 0, -18), 2, 7), spire("c3", (-3, 0.4, -1.8), (16, 0, -76), 2, 5), spire("c4", (-3, 0.4, 2), (-20, 0, -70), 2, 5)], rot=(0, 0, 8))
    point = part("heart", (0, 0.4, -4), [box(-2, 0, -0.8, 4, 3, 2, "low"), box(-1.5, 3, -0.6, 3, 2, 1, "mid"), box(-1, 5, -0.5, 2, 2, 1, "mid"), box(-0.5, 7, -0.4, 1, 1, 1, "tip"), box(-0.5, 0.6, -1.2, 1, 4, 1, "gem")])
    vest = both(part("vest_r", (-0.4, 0.8, -3.4), [box(-4.6, -0.6, -0.5, 4, 5, 1, "facet"), box(-4.6, 4, -0.6, 4, 1, 1, "trim")], rot=(0, 0, 14)))
    suit("umbrite", p, {"facet": shell(p, "facet"), "low": crystal((226, 92, 214), (112, 26, 128)), "mid": crystal((250, 150, 240), (206, 74, 200)), "tip": glow((255, 176, 246)), "shade": torn((58, 28, 82), (18, 7, 26), 6)},
         {"helm": (["mmmmmmmm", "ummmmmmu", "tttuuttt", "kgkkkkgk", "kkgkkgkk", "mkkkkkkm", "mmkkkkmm", "mmmuummm"], ["mmmmmmmm", "mmmmmmmm", "tttttttt", "gkmmmmmm", "kkkmmmmm", "mmmmmmmm", "mmmmmmmm", "uuuuuuuu"], None, ["mmmmmmmm"] * 8),
          "chest": (["mmmmmmmm"] * 6 + ["kkmmmmkk", "ukmmmmku", "tuuuuuut", "kmmmmmmk", "kdmmmmdk", "tuuuuuut"], None, ["mmmmmmmm", "mmguugmm"] * 5 + ["mmmmmmmm", "tuuuuuut"])},
         ([box(-4.5, -7.8, -5.9, 9, 1, 1, "trim"), *(box(s * 4.5 - 1, -3, -5.7, 2, 4, 3, "facet") for s in (-1, 1)), box(-1.5, -1, -6, 3, 2, 2, "facet"), box(-0.5, -6.4, -5.8, 1, 5, 1, "facet", 0.1)], [part("jewel", (0, -7.4, -6), [box(-1, -1, -0.6, 2, 2, 1, "gem")], rot=(0, 0, 45)), *crest, *side]),
         ([box(-4, -1.8, -3.6, 8, 1, 7, "trim", 0.15)], [point, *vest, *wings]),
         (cuff("facet", "trim"), [geode, spire("blade", (-4.2, 8.4, 0), (-14, 0, -20), 2, 7)]),
         ([box(-4, 8.6, -2, 8, 1, 4, "trim", 0.75)], [part("buckle", (0, 9.2, -3), [box(-1, -1, -0.5, 2, 2, 1, "gem")], rot=(0, 0, 45)), plate("cape", (0, 10, 2.7), (8, 12, 1), "shade", (8, 0, 0), anim="cape"), plate("front", (0, 10, -2.7), (4, 8, 1), "shade", (-6, 0, 0))]),
         ([], [knee("mid"), *tasset("facet", "trim"), part("drop", (-3, 3.2, 0), [box(-0.5, 0, -1.5, 1, 2, 3, "mid"), box(-0.5, 2, -0.5, 1, 1, 1, "tip")], rot=(0, 0, 9))]),
         ([*toe("facet"), box(-2, 9.2, -4.6, 4, 1, 2, "trim", 0.3)], [spire("spur", (-2.6, 8.4, 1), (-30, 0, -26), 2, 5)]), finish="facet", seed=960, glows=[(255, 176, 246, 255)])


def draconite():
    """Caballero dragón: cuernos de carnero hacia atrás, escamas y crestas por la espalda."""
    p = palette((186, 66, 28), (250, 198, 98), (76, 28, 16), (255, 236, 150), (238, 222, 184), (40, 12, 4))
    horns = both(horn("horn_r", (-4.4, -7, -1), (-54, 0, -34), [(3, 3), (3, 3, -22, 4), (2, 4, -24, 10), (1, 4, 34, 18)], ["horn", "horn", "horn", "ivory"]))
    crest = [part(f"fin{i}", (0, -8.8 + 0.6 * i, -3 + 2.8 * i), [box(-0.5, -4 + 0.7 * i, -1, 1, 4, 3, "trim")], rot=(-30 - 14 * i, 0, 0)) for i in range(3)]
    back = [part(f"ridge{i}", (0, 0.5 + 2.7 * i, 2.8), [box(-0.5, -3 + 0.4 * i, -0.5, 1, 4, 3, "trim")], rot=(-58, 0, 0)) for i in range(4)]
    suit("draconite", p, {"horn": gradient((112, 78, 60), (64, 42, 36)), "ivory": gradient((248, 236, 206), (196, 160, 112))},
         {"helm": (["mmmttmmm", "mmmttmmm", "dttttttd", "k......k", "m......m", "mm....mm", "lmm..mml", "umm..mmu"], CHEEK, None, RIDGE), "chest": (BELLY, ["mmmm"] * 11 + ["uuuu"], SPINE)},
         ([box(-3, -7.4, -7, 6, 2, 3, "metal", 0.1), box(-2, -7.9, -6.6, 4, 1, 3, "trim"), *(box(s * 2.6 - 0.5, -5.4, -6.8, 1, 2, 1, "ivory") for s in (-1, 1))], horns + crest),
         ([box(-4.5, 0.4, -3.7, 3, 5, 1, "metal"), box(1.5, 0.4, -3.7, 3, 5, 1, "metal"), *gem(0, 2.6, -4.3)], back),
         ([*cuff("metal", "trim"), box(-5, 4, -0.5, 1, 4, 1, "ivory")], pauldron("metal", "trim", 3, spread=16, kids=[horn("spike", (-3.4, -0.6, 0), (0, 0, -38), [(2, 3), (1, 3, 0, 22)], ["horn", "ivory"])])),
         ([], []), ([], [knee("trim"), *tasset("metal", "trim", 5)]), (toe("metal", "ivory"), []), finish="scale", seed=990)


def resonite():
    """Caballero órgano: tubos de latón a la espalda, diapasones en las sienes, altavoces en pecho y hombros y campanillas en la cadera."""
    p = palette((36, 136, 106), (206, 236, 212), (12, 46, 42), (140, 255, 206), (214, 172, 92), (4, 20, 18))
    rings = lambda n, at, r, axis="z", rot=(0, 0, 0): part(n, at, [], [disc("rim", (0, 0, 0), [(r, "brass"), (r - 1, "second")], axis), disc("cone", (0, 0, -0.9) if axis == "z" else (-0.9, 0, 0), [(r - 2, "trim"), (1, "gem")], axis, "pulse")], rot=rot)
    fork = part("fork_r", (-0.6, -2.4, 0), [box(-0.5, -3, -0.5, 1, 4, 1, "brass", 0.15), box(-2.5, -4, -0.5, 5, 1, 1, "trim", 0.1), *(q for x in (-2.5, 1.5) for q in (box(x, -9, -0.5, 1, 5, 1, "trim"), box(x, -10, -0.5, 1, 1, 1, "gem", 0.1)))], rot=(-12, 0, -20), anim="tendril")
    ear = part("ear_r", (-5, -4, 0), [], [rings("disc", (0, 0, 0), 3, "x"), fork])
    pipes = part("pipes", (0, 10, 3.4), [q for x, h in ((-5, 15), (-3, 13), (-1, 11), (1, 13), (3, 15)) for q in (box(x, -h, 0, 2, h, 2, "pipe", -0.08), box(x, -h + 9, -0.1, 2, 1, 1, "brass"))] + [box(-5, -3, -0.4, 10, 2, 3, "metal", 0.05), box(-5, -7, -0.4, 10, 1, 3, "metal", 0.05)], rot=(-17, 0, 0))
    chimes = part("chimes_r", (-2.8, -0.4, 0), [box(-0.6, 0, -3, 1, 1, 6, "brass", 0.1)] + [box(-0.6, 1.2, z, 1, h, 1, "pipe") for z, h in ((-2.8, 4), (-1.2, 6), (0.4, 5), (1.9, 3))], rot=(0, 0, 9), anim="tendril")

    def pipe(rng):          # tubo de latón: canto claro, boca oscura y ranura encendida
        def fn(f, x, y, fw, fh):
            if f in ("top", "bottom"):
                return (*p["k"][:3], 255)
            if fh > 9 and fh - 10 <= y <= fh - 9:
                return p["g"] if y == fh - 10 else (*p["k"][:3], 255)
            return jitter(rng, shade(p["b"], (1.22 if x == 0 else 0.82) * (1.1 if y < 1 else 1.0 - 0.3 * y / fh)), 4)
        return fn
    suit("resonite", p, {"brass": riveted(p["b"]), "pipe": kind("metal", pipe), "ripple": shell(p, "ripple")},
         {"helm": (["mmmttmmm", "mmmttmmm", "tttttttt", "kkgddgkk", "gkgddgkg", "gkgddgkg", "ukgddgku", "mmuuuumm"], ["mmmmmmmm", "mmmmmmmm", "tttttttt", "kkmmmmmm", "kkmmmmmm", "ummmmmmm", "mmmmmmmm", "uuuuuuuu"], None, RIDGE),
          "chest": (["tttttttt"] + ["mmmmmmmm"] * 7 + ["uuuuuuuu", "skggggks", "gksgkskg", "uuuuuuuu"], None, SPINE), "arm": (["mmmm"] * 3 + ["uuuu", "ssss", "vsvs", "ssss", "gggg", "ssss", "gggg", "ssss", "uuuu"],) * 2},
         ([box(-4.5, -7.8, -6.2, 9, 1, 2, "brass"), box(-0.5, -10, -5.4, 1, 1, 11, "brass", 0.2), box(-3, -9.7, -3.5, 6, 1, 8, "ripple"), *(box(s * 4.5 - 0.5, -6.8, -6, 1, 7, 2, "brass") for s in (-1, 1)), box(-3, -0.8, -6.2, 6, 2, 3, "ripple"), box(-2, -0.2, -6.5, 4, 1, 1, "brass")], both(ear)),
         ([box(-4.8, -1.6, -3.7, 10, 1, 7, "brass", -0.1), box(-4.5, -0.6, -3.7, 9, 3, 1, "ripple")], [rings("horn", (0, 4.2, -3.5), 4), pipes]),
         ([*(box(-4.5, y, -3.5, 7, 1, 7, "brass", 0.1) for y in (4.8, 7.4, 9.9))], [part("dome", (-1.4, -2.8, 0), [box(-4, -1.6, -3.5, 7, 3, 7, "ripple", 0.2), box(-3, -2.6, -2.5, 5, 1, 5, "ripple", 0.2), box(-4, 1, -3.5, 7, 1, 7, "brass", 0.3)], [rings("disc", (-4.4, 0.2, 0), 3, "x")], rot=(0, 0, 10))]),
         ([box(-4, 8.4, -2, 8, 1, 4, "brass", 0.8)], [disc("buckle", (0, 9, -3), [(2, "brass"), (1, "gem")]), plate("front", (0, 10.4, -2.8), (4, 6, 1), "ripple", (-6, 0, 0), more=[box(-2, 5.4, -0.6, 4, 1, 1, "brass", 0.1)]), plate("back", (0, 10.4, 2.8), (6, 6, 1), "ripple", (6, 0, 0), more=[box(-3, 5.4, -0.4, 6, 1, 1, "brass", 0.1)])]),
         ([], [disc("knee", (0, 5, -2.7), [(2, "brass"), (1, "gem")]), chimes, plate("thigh", (-0.1, -0.4, -2.5), (4, 4, 1), "ripple", (-6, 0, 0))]),
         ([*toe("ripple"), box(-3, 6.4, -3, 6, 1, 6, "brass", 0.15), box(-2, 11, -4.8, 4, 1, 1, "brass", 0.3)], []), finish="ripple", seed=1020)


def leviathan():
    """Señor del abismo: escamas azul noche con luces en los costados, vela de espinas de la frente a la cola, cuernos de coral, señuelo y hombreras de concha."""
    p = palette((24, 88, 122), (150, 226, 212), (178, 224, 202), (104, 248, 232), (238, 228, 204), (3, 16, 26))
    branch = lambda x, y, z, h, rx, rz, name: part(name, (x, y, z), [box(-0.5, -h, -0.5, 1, h, 1, "coral"), box(-0.5, -h - 1, -0.5, 1, 1, 1, "bud", 0.12)], rot=(rx, 0, rz))
    coral = part("coral_r", (-4.4, -7.6, -0.6), [box(-1, -3, -1, 2, 4, 2, "coral")], [part("up", (0, -2.8, 0), [box(-1, -4, -0.5, 1, 4, 1, "coral", 0.2)], [branch(-0.4, -3.6, 0, 4, -24, 16, "b0"), branch(-0.6, -3, 0, 3, 14, -46, "b1")], rot=(-22, 0, 14)), branch(-0.6, -1.4, 0, 3, 10, -58, "b2"), branch(0, -2, 0.6, 3, -62, -10, "b3")], rot=(-14, 0, -38))
    lure = part("lure", (0, -8.6, -4.4), [box(-0.5, -4, -0.5, 1, 4, 1, "ivory", -0.1)], [part("bend", (0, -3.8, 0), [box(-0.5, -4, -0.5, 1, 4, 1, "ivory", -0.18)], [part("drop", (0, -3.8, 0), [box(-0.5, -2, -0.5, 1, 2, 1, "ivory", -0.22), box(-1, -4, -1, 2, 2, 2, "gem", 0.15)], rot=(62, 0, 0))], rot=(48, 0, 0))], rot=(18, 0, 0), anim="tendril")
    barb = part("barb_r", (-1.6, 0.6, -5.2), [box(-0.5, 0, -0.5, 1, 3, 1, "hide", -0.1)], [part("tip", (0, 2.8, 0), [box(-0.5, 0, -0.5, 1, 2, 1, "hide", -0.18), box(-0.5, 1.8, -0.5, 1, 1, 1, "gem", -0.05)], rot=(-20, 0, 0))], rot=(-16, 0, 12), anim="tendril")
    sail = fan("sail", (0, -8.2, -2), [(-4, 5), (-20, 8), (-38, 9), (-58, 9), (-80, 7), (-104, 5)], 3, (0, 0.25, 1.1))
    ears = fan("ear_r", (-4.8, -3.6, 0.6), [(-28, 5), (-54, 8), (-80, 8), (-108, 6)], 3, rot=(0, -46, 0), anim="tendril")
    dorsal = fan("dorsal", (0, 1, 2.8), [(-46, 5), (-56, 6), (-66, 6), (-78, 5), (-92, 4)], 3, (0, 2.1, 0))
    ribs = [part(f"rib{i}", (0, 0, 0), [box(-4.6, -0.9 - 0.1 * (i % 2), -1.5, 5, 1, 3, ("pearl", "rose")[i % 2])],
                 [part("lip", (-4.4, -0.4, 0), [box(-3.6, -0.5 - 0.1 * (i % 2), -2, 4, 1, 4, ("pearl", "rose")[i % 2]), box(-4.3, -0.4, -2, 1, 1, 4, "ivory", 0.1)], rot=(0, 0, -48))], rot=(0, a, 0)) for i, a in enumerate((-64, -32, 0, 32, 64))]
    conch = part("conch", (1.6, -3.9, 0), [box(-1, -1.5, -1.5, 2, 2, 3, "ivory")], ribs, rot=(0, 0, -8))
    wings = both(fan("wing_r", (-1.8, 2.4, 2.8), [(-34, 9), (-56, 11), (-78, 11), (-100, 9), (-122, 6)], 4, (0, 0.5, 0), rot=(0, -58, 0), anim="tendril"))
    scallop = part("scallop", (0, 6, -4), [box(-2, 0, -0.6, 4, 1, 1, "pearl", 0.1)], [part(f"rib{i}", (0, 0.4, 0), [box(-1, -5.4 + abs(i - 2) * 0.5, -0.5 - 0.05 * (i % 2), 2, 5, 1, ("pearl", "rose")[i % 2])], rot=(0, 0, -56 + 28 * i)) for i in range(5)]
                   + [part("pearl", (0, -0.8, -1), [box(-1, -1, -0.6, 2, 2, 2, "gem", 0.1)], anim="pulse")])
    lights = lambda y, n, z, step=2: [box(-0.5 - 0.1, y + step * i, z, 1, 1, 2, "gem", -0.1) for i in range(n)]
    tail = part("cape", (0, 10, 2.4), [box(-2, 0, -1, 4, 5, 3, "hide", 0.1), box(-0.5, 1, 1.9, 1, 1, 2, "ivory", -0.1)],
                [part("t1", (0, 4.8, 0.4), [box(-1.5, 0, -1, 3, 4, 2, "hide", 0.1), *(box(s_ * 1.6 - 0.5, 1, -0.5, 1, 2, 1, "gem", -0.05) for s_ in (-1, 1))],
                      [part("t2", (0, 3.8, 0), [box(-1, 0, -1, 2, 3, 2, "hide")], both(fan("fluke_r", (0, 2.2, 0.4), [(-104, 7), (-126, 7), (-150, 6), (-174, 4)], 3, rot=(0, -90, 0))), rot=(14, 0, 0))], rot=(-14, 0, 0))], rot=(30, 0, 0), anim="cape")

    def web(rng):           # membrana: borde claro, raíz oscura, nervios y alguna mota de luz
        def fn(f, x, y, fw, fh):
            t = y / max(1, fh - 1)
            return p["g"] if y == 1 and x == 1 and fh > 5 else jitter(rng, shade(tuple(int(a + (b - a) * t) for a, b in zip((116, 240, 226), (18, 78, 122))), 0.84 if x % 3 == 2 else 1), 4)
        return fn
    suit("leviathan", p, {"hide": shell(p, "scale"), "ivory": gradient((250, 244, 224), (196, 180, 148)), "web": kind("cloth", web), "coral": gradient((255, 138, 120), (196, 62, 84)), "bud": gradient((255, 214, 196), (255, 150, 132)),
                          "pearl": gradient((236, 244, 236), (150, 196, 200)), "rose": gradient((250, 206, 200), (206, 128, 142))},
         {"helm": (["mmmmmmmm", "mmmmmmmm", "ddmmmmdd", "kkkddkkk", "kggkkggk", "skkssk" + "ks", "ssssssss", "vsvssvsv"], ["mmmmmmmm", "mmmmmmmm", "mmmmmmmm", "kmmmmmmm", "kmgmgmmm", "smgmgmmm", "ssmmmmmm", "vssmmmmm"], ["mmmmmmmm"] * 8, ["mmmmmmmm"] * 8),
          "chest": (["mmmmmmmm", "mmssssmm", *["mssssssm", "mvvvvvvm"] * 5], ["mmmm", "mmmm", "mggm", "mmmm"] * 3, ["mmmmmmmm"] * 12), "arm": (["mmmm"] * 3 + ["mssm", "mvvm"] * 2 + ["mmmm"] * 5, ["mmmm"] * 12), "leg": (["mmmm"] * 5 + ["mssm", "mvvm"] * 2 + ["mmmm"] * 3, ["mmmm"] * 6 + ["mggm", "mmmm"] * 2 + ["mmmm"] * 2),
          "belt": (["........"] * 7 + ["mmmmmmmm"] + ["mssssssm", "mvvvvvvm"] * 2, ["...."] * 7 + ["mmmm", "mggm", "mmmm", "mmmm", "mmmm"], ["........"] * 7 + ["mmmmmmmm"] * 5), "boot": (["...."] * 6 + ["mmmm"] * 5 + ["kkkk"],) * 2},
         ([box(-4, -8.4, -6.4, 8, 2, 3, "hide", 0.15), box(-4.5, -6.6, -5.9, 9, 1, 2, "ivory", -0.05), box(-1, -7, -7, 2, 3, 2, "hide", 0.1), box(-3, -0.8, -6.4, 6, 2, 3, "hide", 0.1), *(box(x - 0.5, -1.6, -6.2, 1, 1, 1, "ivory") for x in (-2.6, -1, 1, 2.6)),
           *(box(s_ * 4.8 - 0.5, -5.8, -5, 1, 2, 3, "hide", 0.15) for s_ in (-1, 1))], [sail, *both(ears, coral, barb), lure]),
         ([box(-4.8, -1.4, -3.6, 10, 2, 7, "hide", -0.05), *(box(s_ * 3.9 - 1, 1, -3.8, 2, 6, 1, "hide") for s_ in (-1, 1)), *(box(-2.5, 7.4 + 1.6 * i, -3.7, 5, 1, 1, "pearl") for i in range(3))], [scallop, dorsal, *wings]),
         ([box(-4.4, 5.4, -3.4, 7, 5, 7, "hide", 0.1), box(-4.4, 4.7, -3.4, 7, 1, 7, "ivory", 0.12), box(-4.9, 6.6, -1.6, 1, 1, 3, "gem"), box(-4.9, 8.4, -1.6, 1, 1, 3, "gem"), box(-4.4, 1.6, -1.5, 1, 1, 3, "gem", -0.05), box(-3, -2, -2, 4, 2, 4, "rose", 1.12)],
          [conch, fan("fin", (-3.6, 9.6, 2), [(-14, 5), (-36, 7), (-60, 6), (-84, 4)], 3, rot=(0, -40, 0)),
           branch(-1.4, -4.6, 1.6, 3, -16, -22, "sprout0"), branch(-0.6, -4.6, 2, 4, -34, -4, "sprout1"), branch(-2.4, -4.2, 0.6, 2, 8, -44, "sprout2")]),
         ([box(-4, 8.6, -2, 8, 1, 4, "ivory", 0.75), box(-1, 8, -3.4, 2, 2, 1, "gem")], [tail, part("front", (0, 10.2, -2.8), [box(-2, 0, -0.5, 4, 3, 1, "hide", 0.1), box(-1.5, 2.6, -0.7, 3, 3, 1, "hide", 0.05), box(-1, 5, -0.9, 2, 2, 1, "hide"), box(-0.5, 6.8, -0.8, 1, 1, 1, "ivory")], rot=(-5, 0, 0))]),
         ([], [part("knee", (0, 5.4, -2.8), [box(-1, -2.6, -0.5, 2, 3, 1, "pearl", 0.1)], [part(f"rib{i}", (0, 0, 0), [box(-0.5, -2.6, -0.4, 1, 3, 1, "rose", 0.1)], rot=(0, 0, a)) for i, a in enumerate((-42, 42))]),
               part("hip", (-2.3, -0.5, 0), [box(-0.6, 0, -2.5, 1, 4, 5, "hide", 0.1), box(-0.9, 1.2, -1.5, 1, 1, 3, "gem", -0.05), box(-0.6, 3.8, -2.5, 1, 1, 5, "ivory", 0.12)], rot=(0, 0, 10)),
               plate("thigh", (-0.1, -0.5, -2.5), (4, 4, 1), "hide", (-6, 0, 0))]),
         ([box(-2, 9.4, -3.6, 4, 2, 2, "hide", 0.7), box(-2.5, 11.4, -7, 5, 0, 5, "web")], [*(part(f"toe{i}", (x * 0.6, 11.4, -3), [box(-0.5, -0.6, -4 - (i == 1), 1, 1, 4 + (i == 1), "ivory", -0.05)], rot=(0, a, 0)) for i, (x, a) in enumerate(((-2, 14), (0, 0), (2, -14)))), fan("fin", (0, 9.4, 2.6), [(-20, 4), (-48, 5), (-78, 4)], 3)]),
         finish="scale", seed=1050)


def lich_bone():
    """El rey liche: corona de huesos con zafiros, costillar abierto y mortaja morada."""
    p = palette((208, 202, 180), (150, 142, 122), (78, 42, 108), (110, 236, 255), (222, 216, 196), (24, 22, 32))
    crown = [part(f"spike{i}", (0, -8, 0), [box(-1, -5.5 + i % 2 * 2, -5.9, 2, 5 - i % 2 * 2, 1, "ivory"), *([box(-0.5, -2, -6.3, 1, 2, 1, "gem")] if i % 2 == 0 else [])], rot=(0, 45 * i, 0)) for i in range(8)]
    ribs = [box(s * 2.8 - 2, 1.2 + 2 * i, -4, 4, 1, 1, "ivory", 0.12) for i in range(4) for s in (-1, 1)] + [box(-1, 0.4, -4.4, 2, 9, 1, "ivory")]
    bones = [part(f"vert{i}", (0, 1 + 2.4 * i, 3), [box(-1, 0, -0.3, 2, 2, 1, "ivory"), box(-0.5, 0.5, 0.5, 1, 1, 2, "ivory")], rot=(20, 0, 0)) for i in range(4)]
    blade = part("blade", (-1, -3, 0), [box(-3, -1.4, -3, 6, 2, 6, "ivory", 0.2)], [horn(f"claw{i}", (-2.4, -0.6, z), (z * -6, 0, -50), [(2, 3), (1, 4, 0, 34)], "ivory") for i, z in enumerate((-2, 0, 2))], rot=(0, 0, 8))
    suit("lich_bone", p, {"ivory": gradient((240, 234, 214), (158, 148, 126)), "shroud": torn((98, 54, 136), (34, 18, 54), 6)},
         {"helm": (SKULL, ["bbbbbbbb"] * 5 + ["bbdbbbbb", "ddkbbbbb", "kkkssss"], ["bbbbbbbb"] * 6 + ["ssssssss", "vsvsvsvs"], ["bbbbbbbb"] * 8),
          "chest": (["ssssssss"] + ["kkkkkkkk"] * 7 + ["ssssssss", "vsvssvsv"] * 2, ["ssss"] + ["bbbb", "kkkk"] * 3 + ["ssss", "vsvs"] * 2 + ["ssss"], ["ssssssss", "svssssvs"] * 6),
          "arm": (["bbbb"] * 3 + ["tttt"] + ["ssss", "vsvs"] * 2 + ["tttt", "bbbb", "bbbb", "tttt"],) * 2, "leg": (["ssss", "vsvs"] * 6,) * 2},
         ([box(-3, 0.3, -5.8, 6, 2, 3, "ivory")], crown), (ribs, bones),
         ([box(-3, 6, -2, 4, 4, 4, "ivory", 1.25)], [blade, plate("sleeve", (-1, -0.6, 0), (7, 6, 7), "shroud")]),
         ([box(-2, 7.6, -3.2, 4, 3, 1, "ivory"), box(-1, 8.2, -3.7, 2, 1, 1, "gem")], [plate("front", (0, 10, -2.7), (5, 11, 1), "shroud", (-5, 0, 0)), plate("back", (0, 10, 2.7), (8, 12, 1), "shroud", (8, 0, 0), anim="cape")]),
         ([], [knee("ivory")]), (toe("ivory", "ivory"), []), finish="bone", seed=1300)


def jade():
    """Samurái: kabuto con media luna de oro, cubrenucas en abanico, hombreras cuadradas y faldones atados con seda roja."""
    p = palette((46, 142, 90), (234, 192, 92), (176, 34, 44), (180, 255, 206), k=(20, 14, 16))
    lames = lambda n, w, d: [box(-w / 2, 2 * i, -d / 2, w, 2, d, "lame", 0.12 * (i + 1)) for i in range(n)] + [box(-w / 2, 2 * n - 0.4, -d / 2, w, 1, d, "trim", 0.12 * n + 0.08)]
    moon = [q for s in (-1, 1) for q in [part("moon" + ("r" if s < 0 else "l"), (s * 1, -8, -5.6), [box(-0.5, -4, -0.5, 1, 4, 1, "trim", 0.15)], [part("tip", (0, -3.8, 0), [box(-0.5, -4, -0.5, 1, 4, 1, "trim")], rot=(0, 0, s * -34))], rot=(12, 0, s * 52))]]
    neck = [part("neck_r", (-5, -3, 0.5), lames(2, 1, 9), rot=(0, 0, 30)), part("neck_back", (0, -3, 5), lames(2, 10, 1), rot=(30, 0, 0))]
    suit("jade", p, {"lame": kind("metal", lambda rng: lambda f, x, y, fw, fh: jitter(rng, p["s"] if y == fh - 1 and x % 3 == 1 else shade(p["m"], 1.25 if y == 0 else 0.8 if y == fh - 1 else 1), 4)), "silk": cloth(p["s"])},
         {"helm": (["mmmttmmm", "lmmttmml", "tttttttt", "m......m", "k......k", "kkskkskk", "kskssksk", "kkkkkkkk"], ["mlmmlmml", "mlmmlmml", "tttttttt", "mmmmmmmm", "kkmmmmmm", "kkkmmmmm", "kkkmmmmm", "kkkmmmmm"], ["mlmmmmlm"] * 2 + ["tttttttt"] + ["mmmmmmmm"] * 5, ["mmmttmmm", "lmmttmml"] * 4),
          "chest": (["tttssttt", "mmmmmmmm", "mmmmmmmm", "smssssms", "mmmmmmmm", "mmmmmmmm", "smssssms", "mmmmmmmm", "ssssssss", "vsssgssv", "mmmmmmmm", "smssssms"], ["mmmm", "mmmm", "mmmm", "smsm"] * 2 + ["ssss", "vsvs", "mmmm", "smsm"], ["mmmmmmmm", "mmmmmmmm", "smssssms"] * 2 + ["mmmmmmmm", "mmmmmmmm", "ssssssss", "vsssssv", "mmmmmmmm", "smssssms"], (), {"finish": "lamellar"})},
         ([box(-4.5, -6.6, -7, 9, 1, 3, "metal", 0.1), box(-4.5, -5.8, -7.2, 9, 1, 1, "trim"), box(-1, -8.6, -6.2, 2, 2, 1, "gem"), box(-2, -10.2, -2, 4, 2, 4, "metal"), box(-1, -10.8, -1, 2, 1, 2, "trim")], [*moon, *both(neck[0]), neck[1]]),
         ([box(-4, 0, -3.7, 8, 1, 1, "trim"), box(-3.5, 0.8, -3.6, 1, 7, 1, "silk"), box(2.5, 0.8, -3.6, 1, 7, 1, "silk")], [part("knot", (0, 9.4, 3.2), [box(-1, -1, 0, 2, 2, 1, "silk")], [part("bow_r", (-0.6, 0, 0.6), [box(-3, -1, -0.5, 3, 2, 1, "silk")], rot=(0, 0, 20)), part("bow_l", (0.6, 0, 0.6), [box(0, -1, -0.5, 3, 2, 1, "silk")], rot=(0, 0, -20)), plate("tail", (0, 1, 0.6), (2, 6, 1), "silk", (8, 0, 0), anim="cape")])]),
         (cuff("metal", "trim"), [part("sode", (-3.6, -3.2, 0), lames(4, 1, 7), rot=(0, 0, 14)), box_part("strap", (-1, -3.4, 0), box(-3, -0.6, -2, 5, 1, 4, "silk"))]),
         ([], [part("front", (0, 10.6, -2.9), lames(3, 4, 1), rot=(-8, 0, 0)), part("back", (0, 10.6, 2.9), lames(3, 6, 1), rot=(8, 0, 0))]),
         ([], [part("hip", (-2.6, -0.4, 0), lames(3, 1, 5), rot=(0, 0, 14)), knee("trim")]), (toe("metal"), []), seed=1131)


def box_part(name, at, b):
    return part(name, at, [b])


def opal():
    """Alada: yelmo abierto con alas de pluma, coraza blanca y oro y faldones de seda irisada."""
    p = palette((216, 224, 240), (232, 194, 112), (206, 190, 236), (255, 190, 236), k=(60, 66, 96))
    wing = part("wing_r", (-5.2, -5.4, -1), [box(-0.6, -1, -1, 1, 3, 3, "trim", 0.1)], [part(f"plume{i}", (-0.2, 0.6 * i - 0.6, 1), [box(-0.5, -0.5, 0, 1, 2, 9 - 2 * i, "plume")], rot=(46 - 20 * i, -30 - 3 * i, 0)) for i in range(4)], rot=(0, -8, 0), anim="tendril")
    iris = [(255, 200, 232), (206, 226, 255), (214, 248, 232), (232, 214, 255)]
    silk = kind("cloth", lambda rng: lambda f, x, y, fw, fh: shade(jitter(rng, iris[(x + y // 3) // 2 % 4], 3), 0.86 if x % 3 == 2 else 1))
    suit("opal", p, {"plume": feathers((250, 250, 255), (250, 190, 228)), "silk": silk, "satin": gradient((250, 252, 255), (176, 188, 218))},
         {"helm": (["mmmttmmm", "mmtggtmm", "tttttttt", "m......m", "m......m", "u......u", "mm....mm", "tm....mt"], CHEEK, None, RIDGE)},
         ([box(-4, -7.4, -5.9, 8, 1, 1, "trim"), *(box(s * 4.6 - 0.5, -2.6, -5.7, 1, 4, 2, "trim") for s in (-1, 1)), box(-0.5, -10.4, -4.4, 1, 3, 9, "trim")], both(wing)),
         ([box(-4.2, 0.6, -3.9, 4, 4, 1, "satin"), box(0.2, 0.6, -3.9, 4, 4, 1, "satin"), *gem(0, 2.4, -4.4, 2, 2), box(-3, 5.4, -3.5, 6, 1, 1, "trim"), box(-2, 7.4, -3.4, 4, 1, 1, "trim")],
          both(part("mantle_r", (-2.6, 1, 3), [box(-1.5, 0, -0.5, 3, 10, 1, "plume")], rot=(9, 0, 7)))),
         (cuff("satin", "trim"), [*pauldron("satin", "trim", 2, 4, 14, kids=[part("plume", (-3.6, -0.6, 0), [box(-0.5, -1, -3, 1, 5, 6, "plume")], rot=(0, 0, 36))])]),
         ([], [plate("front", (0, 10, -2.8), (4, 9, 1), "silk", (-5, 0, 0), more=[box(-2, 8.4, -0.6, 4, 1, 1, "trim", 0.1)]), plate("back", (0, 10, 2.8), (7, 11, 1), "silk", (8, 0, 0), more=[box(-3.5, 10.4, -0.4, 7, 1, 1, "trim", 0.1)], anim="cape")]),
         ([], [knee("trim"), plate("hip", (-2.4, -0.6, 0), (1, 6, 5), "satin", (0, 0, 10))]), (toe("satin"), both(part("anklet_r", (-2.9, 8, 1), [box(-0.5, -2, 0, 1, 2, 3, "plume")], rot=(24, -20, 0)))[:1]), seed=1132)


def garnet():
    """Hoplita: yelmo corintio con penacho rojo, coraza musculada, tiras de cuero y capa corta."""
    p = palette((136, 26, 34), (206, 206, 218), (98, 58, 38), (255, 116, 88), k=(24, 6, 8))
    brush = part("crest", (0, -9, 0), [box(-0.5, -1, -5, 1, 2, 11, "trim"), box(-1, -4, -5.6, 2, 3, 10, "hair"), box(-1, -4, 4.2, 2, 9, 2, "hair")])
    strips = lambda n, w, rot, at, a="none": part(n, at, [box(-w / 2 + i * 2, 0, -0.5, 2, 5, 1, "strap", -0.08) for i in range(w // 2)], rot=rot, anim=a)
    muscles = ["tttttttt", "mmmmmmmm", "mmmmmmmm", "mmmmmmmm", "dmmddmmd", "kddmmddk", "mlmddmlm", "mddmmddm", "mlmddmlm", "mddmmddm", "mmmmmmmm", "tttttttt"]
    suit("garnet", p, {"hair": feathers((226, 40, 46), (116, 12, 24)), "strap": kind("wood", lambda rng: lambda f, x, y, fw, fh: jitter(rng, p["t"] if y == fh - 1 else shade(p["s"], 1.1 - 0.3 * x), 4)), "cape": cloth((150, 20, 30))},
         {"helm": (SPARTAN, ["mmmmmmmm", "mmmmmmmm", "tttttttt", "mmmmmmmm", "mmmmmmmm", "mmtmmmmm", "mmtddddd", "tttttttt"], None, RIDGE), "chest": (muscles, ["tmmt"] + ["mmmm"] * 10 + ["tttt"], SPINE)},
         ([box(-0.5, -6.4, -6, 1, 5, 1, "trim"), *(box(s * 2.8 - 1.5, -6.6, -5.8, 3, 1, 1, "trim") for s in (-1, 1)), *(box(s * 3.6 - 1, -2.4, -5.7, 2, 4, 1, "metal") for s in (-1, 1))], [brush]),
         ([box(-4, 0.8, -3.8, 4, 4, 1, "metal", -0.1), box(0, 0.8, -3.8, 4, 4, 1, "metal", -0.1), *(box(s * 3.4 - 0.5, -1.6, -3.6, 1, 3, 7, "trim") for s in (-1, 1)), box(-1, -0.6, -4, 2, 2, 1, "gem")],
          [plate("cape", (0, 0.2, 3.6), (9, 13, 1), "cape", (7, 0, 0), anim="cape")]),
         (cuff("metal", "trim"), [*pauldron("metal", "trim", 2, 5, 14), strips("strips", 6, (0, 90, 0), (-4.4, 0.6, 0))]),
         ([box(-4, 8, -2, 8, 2, 4, "trim", 0.75), box(-1, 8, -3.2, 2, 2, 1, "gem")], [strips("front", 8, (-8, 0, 0), (0, 10.4, -2.8)), strips("back", 8, (8, 0, 0), (0, 10.4, 2.8), "cape")]),
         ([], [knee("trim"), strips("hip", 4, (12, 90, 0), (-2.8, -0.8, 0))]), ([*toe("metal"), box(-1, 5, -3.4, 2, 6, 1, "trim")], []), seed=1133)


def dragon_scale(element):
    """Escamas de dragón: la cabeza del dragón por yelmo, garras en los hombros y las alas plegadas a la espalda."""
    pal, horns, mats = {
        "fire": (palette((156, 42, 24), (242, 172, 70), (238, 178, 98), (255, 206, 70), (246, 226, 190), (40, 8, 4)),
                 [horn("horn_r", (-3.6, -8.4, 1), (-62, 0, -20), [(2, 4), (2, 4, -14, 6), (1, 4, 26, 8)], ["horn", "horn", "ivory"]), horn("small_r", (-5, -5, 1), (-70, 0, -44), [(1, 4)], "ivory")],
                 {"horn": gradient((96, 58, 44), (46, 30, 28)), "web": gradient((250, 150, 54), (150, 34, 20))}),
        "ice": (palette((138, 196, 232), (240, 250, 255), (228, 244, 255), (120, 226, 255), (250, 254, 255), (24, 52, 82)),
                [*shards("spine", (-3.2, -8.4, 0, 7, -46, -22, 2), (-4.6, -6.6, 1.5, 6, -64, -40, 1), (-1.4, -8.8, 2, 6, -54, -8, 1), name="ice")],
                {"horn": crystal((250, 255, 255), (110, 176, 226)), "spine": crystal((244, 254, 255), (96, 176, 232)), "web": gradient((236, 250, 255), (110, 180, 226))}),
        "lightning": (palette((70, 56, 142), (196, 168, 255), (178, 158, 236), (232, 214, 255), (250, 232, 160), (12, 8, 30)),
                      [horn("horn_r", (-3.8, -8.4, -1), (-30, 0, -40), [(2, 4), (2, 3, 70, 20), (1, 5, -84, -14)], ["horn", "ivory", "ivory"]), horn("small_r", (-5, -4.6, 1), (-80, 0, -40), [(1, 3), (1, 3, 60, 0)], "ivory")],
                      {"horn": gradient((250, 236, 170), (190, 140, 70)), "web": gradient((214, 186, 255), (64, 44, 140))})}[element]
    if element == "ice":
        horns = [dict(h, name=f"ice{i}_r") for i, h in enumerate(horns)]
    jaw = [box(-3.5, -8, -9, 7, 3, 5, "hide", 0.1), box(-2.5, -8.8, -8.6, 5, 1, 4, "trim"), box(-3, -5, -8.6, 6, 1, 1, "ivory"), *(box(s * 3 - 0.5, -5, -7.4, 1, 1 + (s > 0), 1, "ivory") for s in (-1, 1)),
           *(box(s * 2.2 - 0.5, -8.6, -9.4, 1, 1, 1, "horn") for s in (-1, 1)), *(box(s * 3.6 - 0.5, -7.4, -6.4, 1, 1, 2, "gem") for s in (-1, 1))]
    wing = part("wing_r", (-1.6, 2, 3.2), [box(-1, -1, -0.5, 1, 9, 1, "hide"), box(-5, 0, -0.5, 4, 8, 1, "web", -0.25), box(-5.6, -1.8, -0.5, 5, 1, 1, "hide", 0.1)],
                [part("tip", (-5, -1, 0), [box(-0.5, -1, -0.5, 1, 12, 1, "hide"), box(-4, 1, -0.5, 4, 8, 1, "web", -0.25), box(-0.5, -3, -0.5, 1, 2, 1, "ivory")], rot=(0, -28, 12))], rot=(10, 34, 14))
    claw = lambda i, z: horn(f"claw{i}", (-3.8, -0.2, z), (z * 5, 0, -96), [(2, 2), (1, 3, 0, -44)], ["horn", "ivory"])
    suit(f"{element}_dragon_scale", pal, {"hide": scales(pal["m"], shade(pal["m"], 0.5)), "ivory": gradient(pal["b"], shade(pal["b"], 0.72)), **mats},
         {"helm": (["mmmmmmmm", "mmmmmmmm", "dddddddd", "k......k", "m......m", "m......m", "bm....mb", "mbmbbmbm"], ["mmmmmmmm", "mmmmmmmm", "mmmmmmmm", "tmmmmmmm", "mtmmmmmm", "mmtmmmmm", "mmmmmmmm", "uuuuuuuu"], None, RIDGE), "chest": (BELLY, ["mmmm"] * 11 + ["uuuu"], SPINE)},
         (jaw, [*both(*horns), *(part(f"ridge{i}", (0, -8.6 + i * i * 0.7, 0.5 + 2 * i), [box(-0.5, -3, -1, 1, 3, 2, "trim")], rot=(-34 - 22 * i, 0, 0)) for i in range(3))]),
         ([box(-4.5, 0.4, -3.6, 2, 6, 1, "hide"), box(2.5, 0.4, -3.6, 2, 6, 1, "hide"), box(-1, 1.6, -3.8, 2, 2, 1, "gem"), box(-2, 0.8, -3.6, 4, 4, 1, "trim", -0.1)], [*both(wing), *(part(f"spike{i}", (0, 1 + 3 * i, 3), [box(-0.5, -2, 0, 1, 3, 2, "trim")], rot=(-40, 0, 0)) for i in range(4))]),
         ([*cuff("hide", "trim")], [*pauldron("hide", "trim", 2, 5, 14), *(claw(i, z) for i, z in enumerate((-2.2, 0, 2.2)))]),
         ([], [part("tail", (0, 9.4, 2.6), [box(-1.5, 0, -0.5, 3, 4, 2, "hide")], [part("t2", (0, 3.8, 0.5), [box(-1, 0, -0.5, 2, 5, 1, "hide"), box(-0.5, 1, 0.3, 1, 3, 1, "trim")], rot=(10, 0, 0))], rot=(16, 0, 0), anim="cape")]),
         ([], [knee("trim"), *tasset("hide", "trim")]), (toe("hide", "ivory"), []), finish="scale", seed={"fire": 1100, "ice": 1110, "lightning": 1120}[element])


def ultimate():
    """Portador de los reinos: corona de fragmentos que gira tras la cabeza, hombreras dobles, el eclipse en el pecho y capa de noche."""
    p = palette((46, 32, 68), (250, 200, 88), (88, 26, 128), (255, 96, 224), k=(12, 4, 18))
    realms = {"r0": (255, 110, 50), "r1": (90, 235, 255), "r2": (190, 120, 255), "r3": (120, 255, 150), "r4": (255, 224, 110), "r5": (255, 90, 120)}
    halo = part("halo", (0, -6, 6.6), [box(-1, -1, -0.6, 2, 2, 1, "gem")], [part(f"ray{i}", (0, 0, 0), [box(-0.5, -7, -0.5, 1, 3, 1, "trim"), box(-1, -10 - i % 2, -0.5, 2, 4, 1, f"r{i % 6}"), box(-1.5, -6, -0.4, 3, 1, 1, "trim")], rot=(0, 0, 30 * i)) for i in range(12)], anim="roll")
    horns = both(horn("horn_r", (-4.6, -7.4, -2), (22, 0, -58), [(3, 3), (2, 4, -8, 34), (2, 3, -10, 20), (1, 4, -12, 8)], ["metal", "metal", "trim", "trim"]))
    crown = [box(-4.5, -8.4, -6, 9, 2, 1, "trim"), *(box(x - 0.5, -11 - (x == 0) * 2, -5.9, 1, 3 + (x == 0) * 2, 1, "trim") for x in (-3.5, -1.8, 0, 1.8, 3.5)), box(-1, -9, -6.5, 2, 2, 1, "gem")]
    star = lambda rng: lambda f, x, y, fw, fh: (255, 232, 170, 255) if _hash(x, y, 5) > 0.95 else (*p["t"], 255) if x in (0, fw - 1) or y == fh - 1 else jitter(rng, shade((64, 26, 104), 1.1 - 0.6 * y / fh), 5)
    disc = part("eclipse", (0, 3.6, -4.2), [box(-2, -2, -0.4, 4, 4, 1, "pit"), box(-3, -1, -0.2, 6, 2, 1, "gem"), box(-1, -3, -0.2, 2, 6, 1, "gem"), box(-2.5, -2.5, 0, 5, 5, 1, "trim")])
    suit("ultimate", p, {**{k: glow(c) for k, c in realms.items()}, "pit": gradient((24, 10, 34), (10, 4, 16)), "night": kind("canvas", star)}, {"helm": (["mmmttmmm", "mmmttmmm", "tttttttt", "kgguuggk", "tkkuukkt", "mtkuuktm", "mmtuutmm", "dmmttmmd"], CHEEK, None, RIDGE)},
         ([*crown, *(box(s * 3.4 - 1.5, -2.6, -5.8, 3, 4, 1, "metal") for s in (-1, 1))], [*horns, halo]),
         ([box(-4.5, 0.4, -3.8, 9, 6, 1, "metal"), box(-4.5, 6.2, -3.9, 9, 1, 1, "trim"), box(-4, -2, -3.8, 8, 2, 8, "metal", 0.1), box(-4, -2.6, -3.8, 8, 1, 8, "trim", 0.15), *(box(-3 + i, 7.8 + 1.8 * i, -3.6, 6 - 2 * i, 1, 1, "trim") for i in range(2))], [disc, plate("cape", (0, -0.4, 4.4), (12, 21, 1), "night", (6, 0, 0), anim="cape")]),
         ([*cuff("metal", "trim"), box(-4.9, 4.5, -1, 1, 4, 2, "gem", -0.1)], pauldron("metal", "trim", 3, 6, 20, kids=[horn("blade", (-4.4, -0.4, 0), (0, 0, -30), [(3, 3), (2, 3, 0, 14), (1, 4, 0, 16)], ["metal", "trim", "trim"]), *shards("r1", (-2.4, -0.8, -2.6, 3, 16, -14), name="ra"), *shards("r0", (-2.4, -0.8, 2.6, 3, -16, -14), name="rb")])),
         ([box(-4, 7.6, -2, 8, 2, 4, "trim", 0.8)], [plate("front", (0, 10, -3), (4, 10, 1), "night", (-6, 0, 0)), part("buckle", (0, 8.6, -3.2), [box(-1.5, -1.5, -0.5, 3, 3, 1, "gem")], rot=(0, 0, 45))]),
         ([], [knee("trim"), *tasset("metal", "trim", 5)]), ([*toe("metal", "trim"), box(-1, 5, -3.5, 2, 5, 1, "trim")], shards("trim", (-2.8, 6.5, 0.5, 4, -24, -30))), seed=1077, glows=[(*c, 255) for c in realms.values()])


# ------------------------------------------------------------------------------------------- iconos

def turn(rx, ry, rz):
    """Matriz de giro Z·Y·X en grados (la de ModelPart)."""
    (a, b), (c, d), (e, f) = ((math.cos(math.radians(r)), math.sin(math.radians(r))) for r in (rx, ry, rz))
    return ((e * c, e * d * b - f * a, e * d * a + f * b), (f * c, f * d * b + e * a, f * d * a - e * b), (-d, c * b, c * a))


def apply(m, v):
    return tuple(sum(m[i][j] * v[j] for j in range(3)) for i in range(3))


def quads(p, matrix, at):
    """Caras (tres esquinas, trozo de textura, luz) de una parte y sus hijas."""
    at = tuple(a + b for a, b in zip(at, apply(matrix, p["pivot"])))
    r = turn(*p["rot"])
    matrix = tuple(tuple(sum(matrix[i][k] * r[k][j] for k in range(3)) for j in range(3)) for i in range(3))
    for b in p["boxes"]:
        (x, y, z), (w, h, d), (u, v), g = b["o"], b["s"], b["uv"], b["grow"]
        x0, y0, z0, x1, y1, z1 = x - g, y - g, z - g, x + w + g, y + h + g, z + d + g
        for corners, rect, light in ((((x0, y0, z0), (x1, y0, z0), (x0, y1, z0)), (u + d, v + d, w, h), 1.0), (((x1, y0, z1), (x0, y0, z1), (x1, y1, z1)), (u + 2 * d + w, v + d, w, h), 0.8),
                                     (((x0, y0, z1), (x0, y0, z0), (x0, y1, z1)), (u, v + d, d, h), 0.78), (((x1, y0, z0), (x1, y0, z1), (x1, y1, z0)), (u + d + w, v + d, d, h), 0.78),
                                     (((x0, y0, z1), (x1, y0, z1), (x0, y0, z0)), (u + d, v, w, d), 1.15), (((x0, y1, z0), (x1, y1, z0), (x0, y1, z1)), (u + d + w, v, w, d), 0.6)):
            yield [tuple(a + c for a, c in zip(at, apply(matrix, q))) for q in corners], rect, light
    for c in p["children"]:
        yield from quads(c, matrix, at)


def trace(faces, pixels, scale, zoom, ox, oy, n):
    """Color de cada punto visible de las caras, con la más cercana delante."""
    depth, color = {}, {}
    for (o, a, b), (u, v, w, h), light in faces:
        ax, ay, az, bx, by, bz = (a[0] - o[0]) * zoom, (a[1] - o[1]) * zoom, a[2] - o[2], (b[0] - o[0]) * zoom, (b[1] - o[1]) * zoom, b[2] - o[2]
        det = ax * by - ay * bx
        if abs(det) < 1e-6:
            continue
        px, py = o[0] * zoom + ox, o[1] * zoom + oy
        xs, ys = (px, px + ax, px + bx, px + ax + bx), (py, py + ay, py + by, py + ay + by)
        for y in range(max(0, int(min(ys))), min(n, int(max(ys)) + 2)):
            for x in range(max(0, int(min(xs))), min(n, int(max(xs)) + 2)):
                dx, dy = x + 0.5 - px, y + 0.5 - py
                s, t = (dx * by - dy * bx) / det, (dy * ax - dx * ay) / det
                if not (0 <= s < 1 and 0 <= t < 1):
                    continue
                z = o[2] + s * az + t * bz
                if z >= depth.get((x, y), 1e9):
                    continue
                c = pixels[int((u + s * w) * scale), int((v + t * h) * scale)]
                if c[3] > 25:
                    depth[x, y], color[x, y] = z, shade(c[:3], light)
    return color


def picture(parts, texture, scale, yaw, pitch, size=32, sub=4):
    """Dibujo ortográfico en `size` píxeles: se calcula `sub` veces mayor, se promedia y se perfila en oscuro."""
    pixels, n = texture.load(), size * sub
    view = turn(pitch, yaw, 0)
    faces = [f for p in parts for f in quads(p, view, (0, 0, 0))]
    ends = [q for corners, _, _ in faces for q in corners]
    x0, x1, y0, y1 = min(q[0] for q in ends) - 2, max(q[0] for q in ends) + 2, min(q[1] for q in ends) - 2, max(q[1] for q in ends) + 2
    for attempt in range(2):        # el segundo encuadre se ajusta a lo que de verdad se ve
        zoom = (size - 2.2) * sub / max(x1 - x0, y1 - y0)
        ox, oy = n / 2 - (x0 + x1) / 2 * zoom, n / 2 - (y0 + y1) / 2 * zoom
        color = trace(faces, pixels, scale, zoom, ox, oy, n)
        (x0, x1), (y0, y1) = (((min(k[i] for k in color) - o) / zoom, (max(k[i] for k in color) + 1 - o) / zoom) for i, o in ((0, ox), (1, oy)))
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for y in range(size):
        for x in range(size):
            hits = [color[k] for k in ((x * sub + i, y * sub + j) for i in range(sub) for j in range(sub)) if k in color]
            if len(hits) * 2 >= sub * sub:
                img.putpixel((x, y), (*(min(255, int(sum(h[i] for h in hits) / len(hits) * 1.1)) for i in range(3)), 255))
    done = img.copy()
    for y in range(size):
        for x in range(size):
            if img.getpixel((x, y))[3] == 0:
                near = [c for c in (img.getpixel((x + i, y + j)) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= x + i < size and 0 <= y + j < size) if c[3]]
                if near:
                    done.putpixel((x, y), (*shade(tuple(sum(c[i] for c in near) // len(near) for i in range(3)), 0.28), 255))
    return done


def icons(name):
    """Los cuatro iconos de 32×32, dibujados desde el modelo recién guardado."""
    with open(os.path.join(RIG_DIR, f"armor_{name}.json")) as f:
        rig = json.load(f)
    texture = Image.open(os.path.join(ROOT, f"entity/armor_{name}.png")).convert("RGBA")
    bare = lambda q: dict(q, children=[bare(c) for c in q["children"] if c["name"] not in ("cape", "halo")])     # sin capa ni corona giratoria, que empequeñecen el dibujo
    p = {q["name"]: bare(q) for q in rig["parts"]}
    child = lambda part_, n, dx=0.0: dict(part_, pivot=[part_["pivot"][0] + dx, *part_["pivot"][1:]], boxes=[], children=[c for c in part_["children"] if c["name"] == n])
    legs = lambda n, dx: [child(p["right_leg"], n, -dx), child(p["left_leg"], n, dx)]
    for piece, parts, yaw, pitch in (("helmet", [p["head"]], 28, 14), ("chestplate", [child(p["body"], "chest"), p["right_arm"], p["left_arm"]], 14, 10),
                                     ("leggings", [child(p["body"], "belt"), *legs("greave", 0.8)], 14, 8), ("boots", legs("boot", 1.6), 30, 18)):
        out(f"item/{name}_{piece}.png", picture(parts, texture, texture.width / rig["texture"][0], yaw, pitch))


SUITS = [(f,) for f in (void, warden, wither, umbrite, draconite, resonite, leviathan, lich_bone, jade, opal, garnet, ultimate)] + [(dragon_scale, e) for e in ("fire", "ice", "lightning")]

if __name__ == "__main__":
    run(SUITS, sys.argv[1:])
