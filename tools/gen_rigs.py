#!/usr/bin/env python3
"""
Modelos propios de las criaturas (herramientas y materiales en rigkit.py; monstruos de dimensión, gólems y creepers en rigs_beasts.py; fauna en rigs_fauna.py).

Uso: python3 tools/gen_rigs.py [nombres…] (también lo llama gen_textures.py).
"""
import sys

from rigkit import *
from rigkit import _hash, _vnoise
from rigs_beasts import *
from rigs_fauna import FAUNA
from rigs_fauna import IVORY, pair
from rigs_people import PEOPLE


# ------------------------------------------------------------------------------------------- Abismo de Sculk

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
    """Gusano de mina: boca redonda con dientes y ganchos, cinco anillos con placas que ondulan; una textura por dimensión."""
    seg = part("tip", (0, 0, 4), [box(-1.5, -1.5, 0, 3, 3, 3, "skin"), box(-0.5, -0.5, 2.6, 1, 1, 2, "tooth")], anim="tail", phase=1.2)
    for i in (4, 3, 2):
        w = 4 if i == 4 else 5
        seg = part(f"seg{i}", (0, 0.5 if i == 4 else 0, 4), [box(-w / 2, -w / 2, 0, w, w, 4, "skin"), box(-w / 2, -w / 2, 1, w, w - 1, 2, "ring", 0.3)], [seg], anim="tail", phase=0.3 * (i - 1))
    hook = part("hook_r", (-2.4, 0, -4), [box(-1, -1, -2, 1, 2, 2, "tooth"), box(-0.6, -0.5, -3, 1, 1, 1, "tooth")], anim="jaw", rot=(0, -8, 0))
    head = part("head", (0, 0, 0), [box(-3, -3, -4, 6, 6, 4, "skin", face=[".MMMM.", "MTMMTM", "MMMMMM", "MMMMMM", "MTMMTM", ".MMMM."]), box(-3, -3, -3, 6, 5, 2, "ring", 0.35)], [hook, mirror(hook)], anim="head")
    body = part("body", (0, 21, -2), [box(-2.5, -2.5, 0, 5, 5, 4, "skin"), box(-2.5, -2.5, 1, 5, 4, 2, "ring", 0.3)], [head, seg], anim="breathe")
    variants = {key: ({"skin": spotted(skin, shade(skin, 0.8), 0.25), "ring": rocky(ring), "tooth": IVORY}, {"M": mouth, "T": (240, 232, 206, 255)}) for key, (skin, ring, mouth) in WORM_VARIANTS.items()}
    build("mine_worm", [body], *variants["overworld"][:1], legend=variants["overworld"][1], shadow=0.35, seed=47, variants=variants)


def great_worm():
    """Gusano colosal (sub-jefe): fauces de cuatro pétalos que se abren al atacar, garganta encendida con anillos de dientes,
    placas de roca montadas sobre el lomo, púas a los lados, vientre blando y cola de taladro."""
    fire = (255, 150, 50, 255)

    def gullet(x, y):
        r, odd = math.hypot(x - 6.5, y - 6.5), (x + y) % 2
        return "G" if r < 1.6 else "K" if r < 2.6 else "KF"[odd] if r < 3.6 else "M" if r < 4.8 else "MF"[odd] if r < 5.8 else "R"
    mouth = ["".join(gullet(x, y) for x in range(14)) for y in range(14)]
    flap = [box(-5, -1, -6, 10, 2, 6, "skin"), box(-4.5, -1.6, -6, 9, 1, 6, "gum"), box(-3, -1, -10, 6, 2, 4, "skin"), box(-2.5, -1.6, -10, 5, 1, 4, "gum"), box(-3.5, 0.5, -7, 7, 1, 7, "crust"), box(-1, -2, -13, 2, 2, 4, "fang"),
            *pair(box(-4.6, -3.4, -5.4, 1, 2, 1, "fang"), box(-4.6, -3.4, -2.6, 1, 2, 1, "fang"), box(-2.8, -3.4, -9.4, 1, 2, 1, "fang"))]
    petals = [part(f"petal{i}", (0, 0, 0), [], [part("flap", (0, 6, -9), [dict(b, twin=b) if i else b for b in flap], anim="jaw", rot=(-13, 0, 0))], rot=(0, 0, 90 * i)) for i in range(4)]
    collar = [part(f"collar{i}", (0, 0, -2), shards_ring, rot=(0, 0, a)) for i, (a, shards_ring) in enumerate((a, [box(-1, -10, -1, 2, 4, 2, "fang")]) for a in range(-105, 106, 35))]
    head = part("head", (0, 0, 0), [box(-7, -7, -10, 14, 14, 10, "skin", face=mouth), box(-7.5, -7.6, -7, 15, 7, 6, "crust")], petals + collar, anim="head")

    def ring(w, i):
        spike = pair(box(-w / 2 - 2, -1, 2, 2, 1, 2, "fang")) if w > 5 else []
        return [box(-w / 2, -w / 2, 0, w, w, 7, "skin"), box(-w / 2 - 0.6, -w / 2 - 0.8, 0.6, w + 1, max(2, w * 2 // 3), 5, "crust"), box(-w / 2 + 1, w / 2 - 0.6, 0, w - 2, 1, 7, "belly"),
                box(-1, -w / 2 - 2.6, 1.6, 2, 2, 3, "crust"), box(-0.5, -w / 2 - 3.8, 2.6, 1, 2, 2, "fang"), *spike]
    sizes, seg = [13, 12, 11, 10, 9, 8, 6, 4], None
    for i in reversed(range(len(sizes))):
        w, before = sizes[i], sizes[max(0, i - 1)]
        kids = [seg] if seg else [part("drill", (0, 0, 7), [box(-1.5, -1.5, 0, 3, 3, 3, "crust"), box(-1, -1, 3, 2, 2, 3, "fang"), box(-0.5, -0.5, 6, 1, 1, 2, "fang")], shards("fang", *[(2.2 * math.sin(math.radians(a)), -2.2 * math.cos(math.radians(a)), 1, 4, -60, a) for a in (0, 120, 240)], name="barb"), anim="tail", phase=2.2)]
        seg = part(f"seg{i}", (0, (before - w) / 2, 7 if i else 0), ring(w, i), kids, anim="tail", phase=0.25 * (i + 1))   # el vientre queda siempre a ras de suelo
    body = part("body", (0, 17, -8), [box(-6.5, -6.5, 0, 13, 13, 6, "skin")], [head, seg], anim="breathe")
    build("great_worm", [body], {"skin": hide((112, 72, 58), (158, 106, 82), (206, 160, 124), (88, 54, 46), every=5), "belly": stripes((222, 182, 146), (182, 136, 106), 2), "crust": rocky((104, 80, 66), fire, 0.62), "gum": spotted((146, 48, 44), (190, 80, 66), 0.25), "fang": IVORY},
          [fire], {"M": (112, 28, 28, 255), "R": (150, 56, 48, 255), "K": (34, 8, 10, 255), "F": (240, 228, 198, 255), "G": fire}, scale=1.4, shadow=1.6, seed=91)


def plaid(a, b, size=2):
    """Tela a cuadros (camisa de leñador)."""
    def make(rng):
        return lambda f, x, y, fw, fh: jitter(rng, a if (x // size + y // size) % 2 == 0 else (b if (x // size) % 2 else mix(a, b, 0.5)), 6)
    return make


def held(handle_mat, head_boxes):
    """Herramienta empuñada: el mango sale hacia arriba desde el puño, por delante del brazo."""
    return [box(-1, 1, -5, 2, 10, 2, handle_mat)] + head_boxes


CLEAR = lambda rng: (lambda f, x, y, fw, fh: (0, 0, 0, 0))


folk_skin = lambda tone: fur(tone, 0.92)
FOLK_FACE = ["........", "........", ".BB..BB.", ".WE..EW.", "........", "........", "........", "........", "..MMMM..", "........"]
FOLK = {"W": (240, 236, 228, 255), "B": (84, 58, 42, 255), "M": (150, 92, 78, 255)}


def townsfolk(name, mats, head_extra=(), body_extra=(), tool=(), left_extra=(), arm_mat="shirt", leg_mat="pants",
              face=None, glow_colors=(), legend=None, seed=1, scale=1.0):
    """Gente de la aldea medieval: cabeza alta de aldeano con nariz grande y una silueta propia de cada oficio."""
    face = face or FOLK_FACE
    # pelo y falda: transparentes en ellos, visibles en las variantes de mujer (f0..f3)
    hair = [box(-4, -10, -4, 8, 3, 8, "hair", grow=0.3), box(-4, -10, 3, 8, 15, 2, "hair", grow=0.45),
            box(-5, -9, -3, 1, 9, 6, "hair"), box(4, -9, -3, 1, 9, 6, "hair")]
    head = part("head", (0, 0, 0), [box(-4, -10, -4, 8, 10, 8, "skin", face=face), box(-1, -4, -6, 2, 4, 2, "skin")] + hair + list(head_extra),
                anim="head")
    body = part("body", (0, 0, 0), [box(-4, 0, -3, 8, 12, 6, "shirt"), box(-4, 9, -3, 8, 2, 6, "belt", grow=0.1),
                                    box(-4, 10, -3, 8, 8, 6, "skirt", grow=0.6)] + list(body_extra))
    arm_r = part("arm_r", (-6, 2, 0), [box(-2, -2, -2, 4, 12, 4, arm_mat), box(-2, 8, -2, 4, 2, 4, "skin", 0.03), box(-2, 7, -2, 4, 1, 4, "belt", 0.15)] + list(tool), anim="arm_r")
    arm_l = mirror(part("arm_r", (-6, 2, 0), [box(-2, -2, -2, 4, 12, 4, arm_mat), box(-2, 8, -2, 4, 2, 4, "skin", 0.03), box(-2, 7, -2, 4, 1, 4, "belt", 0.15)] + list(left_extra), anim="arm_r"))
    leg = lambda n, x, ph: part(n, (x, 12, 0), [box(-2, 0, -2, 4, 12, 4, leg_mat), box(-2, 8, -2, 4, 4, 4, "boot", 0.15), box(-2, 10, -3, 4, 2, 2, "boot", 0.1)],
                                anim="leg", phase=ph)
    base = {"skin": folk_skin((200, 150, 120)), "belt": solid((60, 40, 24)), "boot": solid((52, 36, 24)), "wood": bark((120, 84, 48)),
            "iron": riveted((190, 194, 206)), "beard": fur((110, 70, 40))}
    base.update(mats)
    skirt = mats.get("skirt", mats.get("coat", mats.get("pants")))
    base.update(hair=CLEAR, skirt=CLEAR)
    legend = {**FOLK, "E": (40, 60, 40, 255), **(legend or {})}
    # tonos de piel: cada aldeano usa uno según su UUID (townsfolkSkin en el cliente); f0..f3 = mujeres (pelo largo, falda, sin barba)
    tones = ((200, 150, 120), (150, 100, 70), (96, 62, 44), (232, 196, 160))
    variants = {f"skin{i}": (dict(base, skin=folk_skin(tone)), legend) for i, tone in enumerate(tones[1:], 1)}
    hair_colors = ((70, 44, 26), (30, 22, 18), (180, 120, 50), (150, 50, 30))
    woman_legend = dict(legend, E=(70, 50, 120, 255), M=(176, 74, 78, 255))
    for i, tone in enumerate(tones):
        variants[f"f{i}"] = (dict(base, skin=folk_skin(tone), hair=fur(hair_colors[(i + seed) % 4]), skirt=skirt, beard=CLEAR), woman_legend)
    build(name, [head, body, arm_r, arm_l, leg("leg_r", -2, 0), leg("leg_l", 2, 1)], base, glow_colors=glow_colors,
          legend=legend, scale=scale, shadow=0.5, seed=seed, variants=variants)


def villagers():
    # Herrero: calvo con barba y bigote enormes, delantal largo de cuero, guantes y martillo.
    townsfolk("village_blacksmith", {"shirt": cloth((70, 66, 62)), "pants": cloth((50, 40, 30)), "apron": cloth((120, 74, 40)),
                                     "glove": solid((80, 50, 30)), "beard": fur((60, 40, 30))},
              head_extra=[box(-4, -3, -4.5, 8, 5, 1, "beard"), box(-3, 2, -4.5, 6, 3, 1, "beard"), box(-3, -4, -6.5, 6, 1, 1, "beard")],
              body_extra=[box(-4, 1, -3.5, 8, 16, 1, "apron"), box(-1, 0, -3.6, 2, 1, 1, "belt")],
              tool=held("wood", [box(-2.5, -2, -6, 5, 3, 4, "iron")]) + [box(-2, 7, -2, 4, 3, 4, "glove", grow=0.2)],
              left_extra=[box(-2, 7, -2, 4, 3, 4, "glove", grow=0.2)], seed=91, scale=1.05)
    # Granjero: sombrero de paja de ala ancha, peto con tirantes, paja en la boca y bieldo.
    townsfolk("hired_farmer", {"shirt": cloth((220, 200, 170)), "pants": cloth((70, 100, 150)), "straw": plates((220, 190, 100), 2, 1),
                               "band": solid((150, 40, 30))},
              head_extra=[box(-7, -9, -7, 14, 1, 14, "straw"), box(-4.5, -12, -4.5, 9, 3, 9, "straw"), box(-4.5, -10, -4.5, 9, 1, 9, "band", grow=0.15),
                          box(1, -2, -5.5, 4, 1, 1, "straw")],
              body_extra=[box(-4, 4, -3.4, 8, 8, 1, "pants"), box(-3, 0, -3.4, 1, 4, 1, "pants"), box(2, 0, -3.4, 1, 4, 1, "pants")],
              tool=held("wood", [box(-1.5, -1, -5, 3, 1, 2, "iron"), box(-1.5, -3, -5, 1, 2, 2, "iron"), box(0.5, -3, -5, 1, 2, 2, "iron")]),
              seed=92)
    # Minero: casco con farol que brilla, cara tiznada, mochila con cuerda y pico.
    townsfolk("hired_miner", {"shirt": cloth((110, 100, 90)), "pants": cloth((70, 60, 50)), "helmet": solid((230, 180, 50), 6),
                              "lamp": glow((255, 240, 160, 255)), "bag": solid((100, 70, 40)), "rope": stripes((200, 180, 120), (150, 130, 90), 1),
                              "soot": solid((90, 80, 76))},
              head_extra=[box(-4.5, -11, -4.5, 9, 4, 9, "helmet"), box(-5, -8, -5, 10, 1, 10, "helmet"), box(-1.5, -10, -5.5, 3, 2, 1, "lamp"),
                          box(-4, -3, -4.1, 8, 3, 1, "soot", grow=-0.4)],
              body_extra=[box(-3.5, 1, 3, 7, 8, 3, "bag"), box(-3, 8, 2.5, 6, 2, 4, "rope"), box(-4.5, 0, -3, 1, 9, 6, "rope", grow=0.2)],
              tool=held("wood", [box(-5, -2, -5, 10, 2, 2, "iron"), box(-5, 0, -5, 1, 1, 2, "iron"), box(4, 0, -5, 1, 1, 2, "iron")]),
              face=FOLK_FACE,
              glow_colors=[(255, 240, 160, 255)], seed=93)
    # Guardia: yelmo con nasal y penacho, cota de malla, tabardo con el emblema, escudo y lanza.
    townsfolk("hired_guard", {"shirt": plates((150, 150, 160), 2, 1), "pants": cloth((50, 50, 60)), "helmet": solid((180, 180, 190), 5),
                              "plume": solid((200, 30, 30)), "tabard": solid((40, 70, 160)), "emblem": solid((240, 200, 60)),
                              "shield": plates((120, 80, 40), 3, 6), "rim": solid((150, 150, 160))},
              head_extra=[box(-4.5, -11, -4.5, 9, 5, 9, "helmet"), box(-0.5, -7, -5, 1, 4, 1, "helmet"), box(-0.5, -14, -2, 1, 3, 6, "plume")],
              body_extra=[box(-3, 0, -3.5, 6, 13, 1, "tabard"), box(-1, 3, -3.7, 2, 3, 1, "emblem")], arm_mat="shirt",
              tool=[box(-1, -10, -5, 2, 22, 2, "wood"), box(-1.5, -14, -5.5, 3, 4, 3, "iron")],
              left_extra=[box(-7, 0, -5, 1, 10, 8, "shield"), box(-7.5, -0.5, -5.5, 1, 11, 9, "rim", grow=-0.3), box(-8, 4, -2, 1, 2, 2, "emblem")],
              seed=94)
    # Leñador: camisa a cuadros, gorro de lana con pompón, barba roja tupida y hacha grande.
    townsfolk("hired_lumberjack", {"shirt": plaid((170, 30, 30), (30, 20, 20)), "pants": cloth((60, 70, 90)), "beanie": stripes((60, 90, 60), (40, 60, 40), 2),
                                   "pom": solid((230, 230, 220)), "beard": fur((170, 80, 30)), "suspender": solid((60, 40, 24))},
              head_extra=[box(-4.5, -12, -4.5, 9, 4, 9, "beanie"), box(-1.5, -14, -1.5, 3, 2, 3, "pom"), box(-4, -4, -4.5, 8, 6, 1, "beard"),
                          box(-3, 2, -4.5, 6, 2, 1, "beard")],
              body_extra=[box(-3, 0, -3, 1, 9, 6, "suspender", grow=0.2), box(2, 0, -3, 1, 9, 6, "suspender", grow=0.2)],
              tool=held("wood", [box(-1, -3, -8, 2, 5, 4, "iron")]), seed=95, scale=1.08)
    # Comerciante: sombrero alto con pluma, abrigo largo con ribetes de oro, cadena, bolsa de monedas y una lupa.
    townsfolk("hired_merchant", {"shirt": gradient((130, 30, 60), (80, 20, 40), (230, 190, 90)), "pants": cloth((50, 40, 70)),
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
    face = FOLK_FACE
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
    arm_r = part("arm_r", (-6, 2, 0), [box(-2, -2, -2, 4, 12, 4, "shirt"), box(-2, 8, -2, 4, 2, 4, "skin", 0.03), box(-2, 7, -2, 4, 1, 4, "belt", 0.15)], anim="arm_r")
    leg = lambda n, x, ph: part(n, (x, 12, 0), [box(-2, 0, -2, 4, 12, 4, "pants"), box(-2, 8, -2, 4, 4, 4, "boot", 0.15), box(-2, 10, -3, 4, 2, 2, "boot", 0.1)],
                                anim="leg", phase=ph)
    parts = [head, body, arm_r, mirror(arm_r), leg("leg_r", -2, 0), leg("leg_l", 2, 1)]
    legend, woman = {**FOLK, "E": (40, 60, 40, 255)}, {**FOLK, "E": (70, 50, 120, 255), "M": (176, 74, 78, 255)}
    tones = ((200, 150, 120), (110, 72, 50))
    hair_colors = ((70, 44, 26), (30, 22, 18), (180, 120, 50), (150, 50, 30))
    variants, first = {}, None
    for n, (job, (shirt, pants, extra)) in enumerate(VILLAGE_PEOPLE.items()):
        for t, tone in enumerate(tones):
            for female in (False, True):
                m = {"skin": folk_skin(tone), "shirt": cloth(shirt), "pants": cloth(pants), "belt": solid((60, 40, 24)), "boot": solid((52, 36, 24)),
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


LEVIATHAN_SEGMENT = 11      # píxeles de cada tramo del cuerpo: igual que LeviathanEntity.SEGMENT (2,75 bloques, a 4 px por bloque)


def leviathan():
    """Leviatán: el terror del Abismo Marino, unos 50 bloques. Fauces que se abren hasta la garganta encendida, corona de cuernos, cuatro ojos,
    señuelo, capucha de aletas, coraza de placas con arpones de quien lo intentó antes y cola en media luna.
    Los 16 tramos son piezas sueltas (anim "trail"): el cuerpo sigue el rastro de la cabeza (SerpentBody). En la última fase pierde las placas (plate_N)."""
    shine, ember = (90, 255, 230), (255, 120, 84)
    fang = lambda x, y, z, h, up=1: [box(x - 1, min(y, y + up * h * 0.55), z - 1, 2, round(h * 0.55), 2, "tooth"), box(x - 0.5, y + (h * 0.55 if up > 0 else -h * 0.55 - round(h * 0.45)), z - 0.5, 1, round(h * 0.45), 1, "tooth")]

    def horn(name, at, rot, w, spans, bend):        # cuerno curvo: tramos cada vez más finos, hacia atrás (+z)
        kids = [horn("h", (0, 0, spans[0] - 0.6), bend, w - 1, spans[1:], bend)] if len(spans) > 1 else []
        return part(name, at, [box(-w / 2, -w / 2, 0, w, w, spans[0], "bone")], kids, rot=rot)

    def finned(name, at, rays, web, rot, anim, mat="fin", phase=0.0):     # abanico de radios (giro, largo) con membrana entre ellos
        return part(name, at, [], [part(f"ray{i}", (0, 0, 0), [box(-0.5, -h, -0.5, 1, h, 1, "bone")] + ([box(0, 1 - h, 0, 0, h - 1, web, mat)] if i + 1 < len(rays) else []), rot=(a, 0, 0))
                                   for i, (a, h) in enumerate(rays)], rot=rot, anim=anim, phase=phase)
    both = lambda *ps: [q for p_ in ps for q in (p_, mirror(p_))]
    # ---- cabeza (mira a -z, centro en el pivote)
    barbel = lambda i, x, z, h: part(f"barbel{i}", (x, 6, z), [box(-0.5, 0, -0.5, 1, h, 1, "hide")], [part("tip", (0, h - 0.5, 0), [box(-0.5, 0, -0.5, 1, h - 2, 1, "fin"), box(-1, h - 2.5, -1, 2, 2, 2, "eye")], rot=(16, 0, 0))], anim="tendril", phase=i / 3, rot=(24, 0, 0))
    jaw = part("jaw", (0, 3.5, -1), [box(-9.5, 0, -14, 19, 6, 14, "throat"), box(-7.5, 0.5, -25, 15, 5, 11, "throat"), box(-5.5, 0, -30, 11, 5, 6, "hide"), box(-6.5, -0.6, -24, 13, 1, 23, "gum"), box(-2.5, -1.6, -21, 5, 1, 17, "tongue"), box(-1.5, 4, -29, 3, 3, 8, "plate"),
                                     *pair(box(-10.4, -1.5, -13.5, 2, 6, 13, "plate"), box(-8.3, -1, -24.5, 2, 4, 11, "plate"), *fang(-4.2, 0.4, -28.6, 9, -1), *fang(-6.6, 0.4, -22.4, 6, -1), *fang(-6.8, 0.4, -17.6, 5, -1), *fang(-8.2, 0.4, -12, 6, -1), *fang(-8.2, 0.4, -7.4, 4, -1),
                                           box(-1.8, -1.6, -29.4, 1, 2, 1, "tooth"))],
               [barbel(0, -5, -24, 8), barbel(1, 5, -24, 8), barbel(2, -2.5, -28, 6), barbel(3, 2.5, -28, 6)], anim="jaw")
    brow = part("brow_r", (-6.5, -7.6, -14), [box(-3.6, -1.5, -9, 6, 3, 15, "plate"), box(-4.4, -2.4, 3, 3, 3, 6, "plate"), box(-3.2, -0.6, -11, 3, 2, 3, "bone")], rot=(13, 6, 13))
    lure = part("lure", (0, -11, -15), [box(-1, -8, -1, 2, 9, 2, "hide")], [part("l1", (0, -7.6, 0), [box(-0.5, -9, -0.5, 1, 9, 1, "hide", 0.2)], [part("l2", (0, -8.8, 0), [box(-0.5, -7, -0.5, 1, 7, 1, "hide")], [
        part("orb", (0, -8.5, 0), [box(-2, -2, -2, 4, 4, 4, "eye"), box(-2.5, -0.5, -0.5, 5, 1, 1, "bone", 0.1)], [part("drip", (0, 2, 0), [box(-0.5, 0, 0, 1, 4, 0, "fin"), box(0, 0, -0.5, 0, 4, 1, "fin")])])], rot=(52, 0, 0))], rot=(44, 0, 0))], rot=(14, 0, 0), anim="tendril")
    crown = both(horn("horn_a_r", (-5.5, -8, -5), (10, -24, 0), 5, (13, 12, 11, 9, 6), (17, 6, 0)), horn("horn_b_r", (-9, -4, -4), (4, -46, 0), 4, (11, 10, 9, 6), (12, 14, 0)), horn("horn_c_r", (-9.4, 2, -5), (-14, -52, 0), 3, (9, 8, 5), (4, 18, 0)),
                 horn("spur_r", (-2.6, -10.4, -9), (42, -8, 0), 2, (6, 4), (-14, 0, 0)))
    hood = both(finned("frill_r", (-8.5, 0, 1.5), [(-8, 17), (-34, 20), (-62, 21), (-92, 20), (-122, 17), (-150, 13)], 9, (0, -58, 0), "none"))
    head = part("head", (0, 16, 0), [box(-10, -8, -15, 20, 12, 17, "hide"), box(-8, -5.5, -27, 16, 8, 13, "hide"), box(-6, -4, -31, 12, 6, 5, "hide", face=["............", ".NN......NN.", "..NN....NN..", "............"]), box(-8.5, -10, -13, 17, 3, 14, "plate"), box(-2, -8, -27, 4, 4, 15, "plate"),
                                     box(-7, 2, -26, 14, 1, 25, "gum"), box(-6, -2.5, -4.5, 12, 7, 2, "maw"), box(-5, -7, -30, 10, 2, 5, "plate"),
                                     *pair(box(-11.5, -4, -10, 3, 9, 10, "plate"), box(-8.7, -6.4, -21.6, 2, 7, 8, "pupil"), box(-9.1, -5.4, -20.8, 2, 5, 6, "eye"), box(-9.4, -5.6, -18.6, 2, 5, 2, "pupil"), box(-8.5, -3.8, -25.6, 1, 3, 3, "pupil"), box(-8.8, -3.2, -25.2, 1, 2, 2, "eye"), box(-8.5, -1, -23.2, 1, 1, 1, "eye"), box(-8.8, 0.6, -26.5, 2, 3, 12, "plate"),
                                           *fang(-4.6, 1.6, -29.4, 10), *fang(-1.9, 1.6, -30, 5), *fang(-7.2, 2, -25, 8), *fang(-7.4, 2, -20.4, 6), *fang(-7.4, 2, -16, 9), *fang(-8.8, 3, -11.6, 5), *fang(-8.8, 3, -7, 4))],
                [jaw, brow, mirror(brow), lure, *crown, *hood], anim="head")
    # ---- cuerpo
    widths = [15, 18, 20, 20, 19, 18, 17, 15, 14, 12, 11, 9, 8, 6, 5, 4]
    sails = [9, 13, 16, 18, 18, 17, 15, 14, 12, 11, 9, 8, 6, 5, 4, 0]
    n, long = len(widths), LEVIATHAN_SEGMENT
    arm = lambda name, at, k, rot: part(name, at, [box(-10 * k, -1.5, -1.5, round(11 * k), 3, 4, "hide"), box(-10.5 * k, -1, -2, round(10 * k), 2, 1, "plate")],
                                        [part("fan", (-9.5 * k, 0, 0), [box(-1.5, -1.5, -1.5, 3, 3, 3, "plate")], [finned("web", (0, 0, 0), [(4, round(24 * k)), (-20, round(23 * k)), (-44, round(20 * k)), (-68, round(16 * k)), (-92, round(12 * k)), (-116, round(8 * k))], round(9 * k), (0, 0, -90), "none")], rot=(0, 8, 0), anim="wing")], rot=rot, anim="wing")
    extras = {2: both(arm("fin_r", (-8, 5, 3), 1, (0, 12, -16))), 9: both(arm("pelvic_r", (-4.5, 3.5, 3), 0.5, (0, 20, -24)))}
    harpoon = lambda name, at, rot, h: part(name, at, [box(-0.5, -h, -0.5, 1, h, 1, "shaft"), box(-1, -h - 1, -1, 2, 2, 2, "iron"), box(-1.5, -3, -0.5, 3, 1, 1, "iron")], [part("rope", (0, -h, 0), [box(-0.5, 0, 0, 1, 9, 0, "rope")], rot=(-24, 0, 0), anim="tendril")], rot=rot)
    scars = {3: harpoon("harpoon_a", (-7, -7, 6), (-34, 0, -36), 15), 5: harpoon("harpoon_b", (6, -6, 4), (-48, 0, 30), 12), 8: harpoon("harpoon_c", (-3, -6, 5), (-58, 0, -14), 10)}
    segs = []
    for i, w in enumerate(widths):
        h, H = round(w * 0.86), sails[i]
        boxes = [box(-w / 2, -h / 2, -1, w, h, long + 2, "hide", 0.05 * (i % 2)), box(-w / 2 + 1.5, h / 2 - 1.2, -1, w - 3, 2, long + 2, "belly", 0.05 * (i % 2)), box(-w / 2 + 1, -h / 2 - 0.4, 0, w - 2, 2, long, "scar")]
        boxes += pair(*(box(-w / 2 - 0.5, -0.5, z, 1, 2 if w > 8 else 1, 3, "eye") for z in (1, 6)))
        if i < 2:           # branquias encendidas
            boxes += pair(*(box(-w / 2 - 0.4, 2.5 - z % 2, z, 1, 4, 1, "eye") for z in (0, 3, 5, 9)))
        plates_ = [box(-w / 2 - 0.6, -h / 2 - 1.2, 0.5, w + 1.2, max(3, h // 3), long - 2, "plate"), box(-w / 4, -h / 2 - 2.4, 1, w / 2, 2, long - 4, "plate")] if w % 2 else [box(-w / 2 - 1, -h / 2 - 1.2, 0.5, w + 2, max(3, h // 3), long - 2, "plate"), box(-w // 4, -h / 2 - 2.4, 1, w // 4 * 2, 2, long - 4, "plate")]
        plates_ = [dict(b_, s=[round(v) for v in b_["s"]]) for b_ in plates_]
        for b_ in plates_:
            b_["o"][0] = -b_["s"][0] / 2
        kids = [part(f"plate_{i}", (0, 0, 0), plates_)]
        if H:
            kids.append(part(f"sail_{i}", (0, -h / 2 - 1, 0), [box(0, -H, 0, 0, H, long, "fin"), box(-0.5, -H - 3, 0, 1, H + 3, 1, "bone"), box(-0.5, -H - 1, long // 2, 1, H + 1, 1, "bone")], rot=(-10, 0, 0)))
        if i < 12 and i % 2 == 0:
            kids += both(horn("spine_r", (-w / 2 + 0.5, -h / 5, 4), (6, -40, 0), 3 if i < 8 else 2, (5, 4, 3) if i < 8 else (4, 3), (0, 10, 0)))
        kids += extras.get(i, []) + ([scars[i]] if i in scars else [])
        if i == n - 1:      # media luna
            lobe = lambda name, k: finned(name, (0, 0, long - 1), [(a_ * k, l_) for a_, l_ in ((-24, 26), (-44, 25), (-62, 18), (-80, 11))], 9, (0, 0, 0), "none") if k > 0 else part(name, (0, 0, long - 1), [], [dict(finned("half", (0, 0, 0), ((-24, 22), (-44, 21), (-62, 15), (-80, 9)), 9, (0, 0, 0), "none"))], rot=(0, 0, 180))
            kids += [lobe("lobe_up", 1), lobe("lobe_down", -1)]
        segs.append(part(f"seg{i}", (0, 16, i * long), boxes, kids, anim="trail", phase=float(i)))
    build("leviathan", [head, *segs], {"hide": hide((6, 26, 46), (12, 60, 86), (70, 138, 140), (4, 15, 28), "scales", 6), "belly": stripes((190, 230, 206), (118, 172, 160), 3), "throat": stripes((206, 232, 206), (96, 150, 146), 3), "plate": rocky((44, 92, 112), shine, 0.86),
                                    "scar": rocky((44, 20, 34), ember, 0.25), "bone": IVORY, "tooth": crystal((252, 248, 230), (186, 168, 124)), "gum": solid((132, 38, 66)), "tongue": solid((186, 66, 92)), "maw": glow(ember), "fin": membrane((12, 62, 104), (92, 232, 220), shine, 0.22),
                                    "eye": glow(shine), "pupil": solid((2, 10, 16)), "shaft": bark((96, 68, 44)), "iron": riveted((92, 100, 108)), "rope": rope((150, 124, 84), lambda x, y, fw, fh: True)}, [(*shine, 255), (*ember, 255)], {"N": (4, 14, 24, 255)}, scale=1.0, shadow=0.0, seed=74)


DRAGONS = {
    # lomo, flanco, vientre, membrana (arriba, abajo), cuernos, púas, ojos
    "fire": ((112, 22, 16), (178, 48, 26), (240, 182, 84), ((232, 104, 40), (112, 24, 14)), (92, 66, 50), (62, 32, 24), (255, 200, 40)),
    "ice": ((150, 192, 224), (212, 234, 248), (246, 252, 255), ((176, 226, 248), (78, 140, 208)), (240, 248, 255), (110, 176, 228), (80, 200, 255)),
    "lightning": ((40, 34, 78), (76, 66, 132), (150, 132, 214), ((116, 76, 200), (40, 20, 98)), (70, 66, 100), (172, 132, 255), (206, 176, 255)),
    "matriarch": ((78, 14, 26), (138, 30, 38), (236, 190, 96), ((200, 60, 60), (76, 10, 30)), (246, 224, 170), (236, 184, 66), (255, 150, 40)),
}


def dragon(element):
    """Dragón elemental (ideas de Ice and Fire, modelo propio) y Matriarca Dracónica: cuello en tres tramos, alas con dedos que se pliegan,
    cola de cinco segmentos con remate propio y cuernos, cresta o corona distintos para cada uno."""
    back_c, flank_c, belly_c, membrane_c, horn_c, spike_c, eye_c = DRAGONS[element]
    matriarch = element == "matriarch"
    bright = element == "lightning"
    # Cabeza: ceño, mofletes, hocico con dientes y mandíbula que se abre al atacar.
    head_boxes = [box(-3.5, -3, -7, 7, 6, 7, "scale", face=[".......", "DD...DD", ".......", ".......", ".......", "......."]), box(-2.5, -1.6, -12, 5, 3, 5, "scale"), box(-1.5, -2.4, -11, 3, 1, 4, "scale"),
                  *pair(box(-2.4, -2.2, -12.2, 1, 1, 1, "horn"), box(-4, -1, -5.4, 1, 1, 2, "eye"), box(-4.2, -2.4, -6, 2, 1, 4, "horn"), box(-4, 0, -3, 1, 3, 3, "scale"), box(-2.4, 1.2, -11.8, 1, 1, 1, "tooth"), box(-2.4, 1.2, -9.6, 1, 1, 1, "tooth"))]
    horn = lambda *boxes, **k: (lambda p: [p, mirror(p)])(part("horn_r", (-2.4, -3, -1), boxes, **k))
    if element == "fire":   # cuernos largos curvados hacia atrás
        kids = horn(box(-1, -1, 0, 2, 2, 4, "horn"), box(-0.5, -2, 3, 1, 2, 4, "horn"), box(-0.5, -4, 6, 1, 3, 2, "horn"), rot=(18, -14, 0))
    elif element == "ice":  # cresta de púas y gorguera
        kids = horn(box(-0.5, -1, 0, 1, 2, 7, "spike"), box(-3, 1, 1, 3, 4, 0, "membrane"), rot=(14, -18, 0))
        head_boxes += [box(0, -7, -6, 0, 4, 8, "membrane"), *[box(-0.5, -6 - k, -5 + 3 * k, 1, 3 + k, 1, "spike") for k in range(3)]]
    elif bright:            # dos pares de cuernos rectos con punta brillante
        kids = horn(box(-0.5, -1, 0, 1, 1, 7, "horn"), box(-0.5, -1, 7, 1, 1, 2, "spike"), box(-1.6, 2, 0, 1, 1, 4, "horn"), box(-1.6, 2, 4, 1, 1, 1, "spike"), rot=(16, -16, 0))
    else:                   # corona de cuernos con aros de oro
        kids = horn(box(-1, -1, 0, 2, 2, 5, "horn"), box(-1, -1, 2, 2, 2, 1, "gold", 0.2), box(-0.5, -3, 4, 1, 3, 2, "horn"), box(-0.5, -6, 5, 1, 3, 1, "horn"), rot=(24, -20, 0)) + shards("horn", (-1.6, -3, -4, 4, -30, -14), (0, -3, -5, 6, -34, 0), (1.6, -3, -4, 4, -30, 14), name="crown")
    jaw = part("jaw", (0, 2, -6), [box(-2.5, 0, -6, 5, 2, 6, "belly"), *pair(box(-2.2, -1, -5.6, 1, 1, 1, "tooth"), box(-2.2, -1, -3, 1, 1, 1, "tooth")), box(-1, -0.4, -5, 2, 1, 4, "tongue")] + ([box(-0.5, 1.6, -5.6, 1, 2, 1, "horn")] if element == "fire" else []), anim="jaw")
    head = part("head", (0, -1, -6), head_boxes, [jaw, *kids], anim="head", rot=(28, 0, 0))
    gem = lambda y, z: box(-0.5, y, z, 1, 3, 3, "spike")
    neck2 = part("neck2", (0, -1, -5), [box(-2.5, -2.5, -6, 5, 5, 7, "scale"), gem(-4.6, -5), gem(-4.2, -1.6), box(-2, 1.8, -6, 4, 1, 6, "belly")], [head], anim="neck", phase=0.5, rot=(-14, 0, 0))
    neck1 = part("neck1", (0, -2, -8), [box(-3, -3, -6, 6, 6, 7, "scale"), gem(-5.4, -5), gem(-5.2, -1.6), box(-2.5, 2.4, -6, 5, 1, 6, "belly")] + ([box(-3.5, -3.5, -3, 7, 7, 2, "gold")] if matriarch else []), [neck2], anim="neck", rot=(-16, 0, 0))
    # Alas: hueso del brazo, dedos y membrana; la punta se pliega aparte.
    finger = lambda x, n: box(-x, -0.4, 0, 1, 1, n, "bone")
    tip = part("wingtip_r", (-14, 0, 0), [box(-12, -0.5, -0.5, 12, 1, 1, "bone"), box(-12, 0, 0, 12, 0, 11, "membrane"), finger(6.5, 10), finger(12, 6), box(-14, -0.5, -0.5, 2, 1, 1, "horn")], anim="dragon_tip")
    wing = part("wing_r", (-4.5, -4, -5), [box(-14, -1, -1, 14, 2, 2, "bone"), box(-14, 0, 0, 14, 0, 13, "membrane"), finger(14, 12), finger(7.5, 12), box(-14.5, -1, -4, 1, 1, 3, "horn"), box(-4, -1.5, -1.5, 4, 3, 4, "scale")], [tip], anim="dragon_wing")

    def leg(name, z, t, phase):  # muslo, caña y pie con garras: del cuerpo (y=13) al suelo (y=24)
        return part(name, (-4, 3, z), [box(-t / 2 - 1, -3, -t / 2 - 1, t + 2, 7, t + 2, "scale"), box(-t / 2, 4, -t / 2, t, 6, t, "scale"), box(-2.5, 9, -3.5, 5, 2, 6, "scale"), *[box(x, 10, -5, 1, 1, 2, "tooth") for x in (-2.5, -0.5, 1.5)], box(-0.5, 9.6, 2, 1, 1, 2, "tooth"), box(-0.5, 2, t / 2, 1, 2, 2, "spike")], anim="leg", phase=phase)
    front, back = leg("leg_fr", -6, 3, 0.0), leg("leg_br", 6, 4, 1.0)
    # Cola en 5 segmentos que se balancean con retraso; remate propio.
    end = {"fire": [box(-4, 0, 5, 8, 0, 7, "membrane"), box(-0.5, -0.5, 6, 1, 1, 6, "spike")], "ice": shard_tail([(0, 0), (-2, 26), (2, -26)]), "lightning": [box(-0.5, -2, 6, 1, 4, 3, "spike"), box(-0.5, -1, 9, 1, 2, 4, "spike")],
           "matriarch": [box(-2, -2, 5, 4, 4, 4, "gold"), *pair(box(-4, -0.5, 6, 2, 1, 2, "horn")), box(-0.5, -4, 6, 1, 2, 2, "horn"), box(-0.5, -0.5, 9, 1, 1, 3, "horn")]}[element]
    seg = None
    for i in reversed(range(5)):
        w = 6 - i
        boxes = [box(-w / 2, -w / 2, 0, w, w, 7, "scale", 0.03 * (i % 2)), box(-0.5, -w / 2 - 2, 0.5, 1, 2, 2, "spike"), box(-0.5, -w / 2 - 2, 4, 1, 2, 2, "spike"), *([box(1 - w / 2, w / 2 - 0.7, 0, w - 2, 1, 7, "belly")] if w > 2 else [])]
        seg = part(f"tail{i}", (0, -1 if i == 0 else 0, 9 if i == 0 else 7), boxes + (end if i == 4 and isinstance(end[0], dict) and "o" in end[0] else []), ([seg] if seg else []) + (end if i == 4 and "o" not in end[0] else []), anim="tail", phase=0.2 * (i + 1))
    spikes = [box(-0.5, -8 + abs(z) // 5, z, 1, 3, 2, "spike") for z in range(-8, 9, 4)]
    body = part("body", (0, 10, 0), [box(-5, -5, -9, 10, 10, 10, "scale"), box(-4.5, -4.5, 1, 9, 9, 8, "scale"), box(-4, 4, -8, 8, 2, 16, "belly"), *spikes], [neck1, wing, mirror(wing), front, mirror(front), back, mirror(back), seg], anim="breathe")
    build("dragon_matriarch" if matriarch else f"{element}_dragon", [body], {
        "scale": hide(back_c, flank_c, belly_c, shade(back_c, 0.7), "scales", 6), "belly": scales(belly_c, shade(belly_c, 0.72)), "membrane": gradient(*membrane_c), "bone": solid(flank_c, 6), "tooth": IVORY, "tongue": solid((190, 60, 70)),
        "horn": crystal(horn_c, shade(horn_c, 0.5)), "spike": glow(spike_c) if bright else crystal(shade(spike_c, 1.3), shade(spike_c, 0.7)), "eye": glow(eye_c), "gold": riveted((236, 184, 66))},
        [eye_c] + ([spike_c] if bright else []), {"D": (*shade(back_c, 0.55)[:3], 255)}, scale=1.7 if matriarch else 2.2, shadow=1.2 if matriarch else 2.2, follow_pitch=not matriarch, seed=90 + len(element))


def shard_tail(spread):
    """Remate de la cola del dragón de hielo: abanico de carámbanos."""
    return [part(f"ice{i}", (0, 0, 6), [box(-1, -1, 0, 2, 2, 6 - abs(x), "spike")], rot=(0, a, 0)) for i, (x, a) in enumerate(spread)]

def raptor():
    """Raptor de las cuevas primitivas: patas de tres tramos con garra de hoz, brazos con plumas y zarpas que levanta al atacar,
    cresta en abanico, hocico con dientes y cola emplumada de contrapeso."""
    plume = lambda n, x, y, z, w, long, rx, ry=0, rz=0: part(n, (x, y, z), [box(-w / 2, 0, 0, w, 0, long, "plume")], rot=(rx, ry, rz))
    jaw = part("jaw", (0, 0.4, -4), [box(-1.5, 0, -6, 3, 1, 7, "belly"), box(-1, -0.4, -5, 2, 1, 5, "gum"), *pair(*[box(-1.4, -0.8, z, 1, 1, 1, "tooth", -0.15) for z in (-5.8, -4, -2.2)])], anim="jaw")
    crest = [plume(f"crest{i}", x, -4, 0, 2, long, rx, ry) for i, (x, long, rx, ry) in enumerate(((0, 7, 62, 0), (-1, 7, 42, -14), (1, 7, 42, 14), (-1.6, 6, 22, -26), (1.6, 6, 22, 26)))]
    head = part("head", (0, -8, -1), [box(-2.5, -4, -5, 5, 5, 6, "skin"), box(-2, -3, -8, 4, 3, 3, "skin"), box(-1.5, -2.6, -11, 3, 3, 3, "skin", face=["...", "N.N", "..."]), box(-1, -3.6, -9.6, 2, 1, 5, "ridge"),
                                      *pair(box(-3, -4.8, -5.4, 2, 1, 5, "ridge"), box(-2.8, -3.6, -4.4, 1, 2, 2, "eye"), box(-3, -3.6, -3.9, 1, 2, 1, "pupil"), *[box(-1.7 - (z > -8) * 0.5, 0, z, 1, 1, 1, "tooth", -0.1) for z in (-10.8, -9, -7.2, -5.6)])], [jaw, *crest], anim="head", rot=(-22, 0, 0))
    neck = part("neck", (0, 9, -6), [box(-2, -8, -2.5, 4, 10, 5, "skin"), box(-1.5, -7, -3, 3, 8, 1, "belly")], [head, plume("mane0", 0, -6, 2.4, 4, 5, -40), plume("mane1", 0, -3, 2.4, 5, 5, -30), plume("mane2", 0, 0, 2.4, 5, 5, -20)], anim="neck", rot=(22, 0, 0))
    ruffs = [plume(f"ruff{i}", 0, -4, z, 5, 6, 16) for i, z in enumerate((-5, -1, 3))]
    body = part("body", (0, 11, 0), [box(-3.5, -4, -8, 7, 8, 8, "skin"), box(-3, -3.6, 0, 6, 7, 7, "skin"), box(-2.5, 3.4, -7, 5, 1, 12, "belly"), *[box(-0.5, -4.8, z, 1, 1, 2, "ridge") for z in (-7, -4, -1, 2, 5)]], ruffs, anim="breathe")
    fan = [plume(f"fan{i}", 0, 0, 7, 3, 9, 4 - abs(a) / 9, a) for i, a in enumerate((-34, -17, 0, 17, 34))]
    tail = None
    for i, (w, h, long, kids) in enumerate(((2, 2, 8, fan), (3, 3, 8, [plume("tuft", 0, -1.4, 2, 5, 6, 10)]), (4, 5, 7, []))):   # de la punta a la base
        tail = part(f"tail{2 - i}", (0, 8.6, 6) if i == 2 else (0, -0.4, 6.6 if i == 1 else 7.6), [box(-w / 2, -h / 2, 0, w, h, long, "skin"), box(-0.5, -h / 2 - 0.8, 1, 1, 1, 2, "ridge"), box(-0.5, -h / 2 - 0.8, 4, 1, 1, 2, "ridge")], kids + ([tail] if tail else []), anim="tail", phase=0.3 * (3 - i), rot=(6, 0, 0) if i == 2 else (0, 0, 0))
    talons = lambda xs, y, z: [box(x, y, z, 1, 1, 2, "claw") for x in xs]
    fore = part("fore", (0, 4, 0), [box(-1, 0, -1, 2, 5, 2, "skin"), box(-1.2, 5, -1.4, 1, 2, 1, "claw"), box(0, 5, -1.4, 1, 2, 1, "claw"), box(-0.6, 5, 0, 1, 2, 1, "claw"), box(-0.8, 0, 1, 0, 5, 5, "plume")], rot=(-58, 0, 0))
    arm = part("arm_r", (-3.6, 11, -6), [box(-1.5, -1, -1.5, 2, 6, 3, "skin"), box(-1.7, 0, 1.4, 0, 5, 4, "plume")], [fore], anim="arm_r", rot=(34, 0, 6))
    # Pata: muslo hacia delante, caña hacia atrás, metatarso y pie con la hoz levantada.
    foot = part("foot_r", (0, 3.6, 0), [box(-1.5, -0.6, -2.4, 3, 1, 4, "skin"), *[box(x, -0.6, -4.4, 1, 1, 2, "skin") for x in (-1.6, 0.6)], *[box(x, -0.4, -5.6, 1, 1, 2, "claw", -0.1) for x in (-1.6, 0.6)], box(0.9, -3.4, -2.6, 1, 2, 1, "claw"), box(0.9, -1.8, -2, 1, 1, 1, "skin")], rot=(15, 0, 0))
    meta = part("meta_r", (0, 5, 0), [box(-1, -1, -1, 2, 5, 2, "skin")], [foot], rot=(-55, 0, 0))
    shin = part("shin_r", (0, 6, 0), [box(-1.5, -1, -1.5, 3, 6, 3, "skin")], [meta], rot=(65, 0, 0))
    leg = part("leg_r", (-3.2, 11, 2), [box(-2, -2.5, -3, 4, 8, 6, "skin"), box(-2.2, -1, 2.6, 0, 6, 3, "plume")], [shin], anim="leg", rot=(-25, 0, 0))
    build("raptor", [neck, body, tail, arm, mirror(arm), leg, mirror(leg)],
          {"skin": hide((42, 72, 48), (94, 132, 64), (206, 194, 140), (26, 44, 34)), "belly": stripes((224, 208, 160), (190, 168, 120), 2), "ridge": rocky((40, 58, 42)), "plume": feathers((232, 128, 40), (52, 30, 44)), "gum": solid((160, 60, 64)),
           "tooth": solid((250, 246, 226)), "claw": gradient((92, 84, 80), (28, 24, 24)), "eye": solid((255, 206, 50)), "pupil": solid((20, 16, 12))},
          legend={"N": (26, 34, 26, 255)}, scale=1.35, shadow=0.7, follow_pitch=True, seed=340)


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
            box(-h + 2, -3, -half, w - 4, 3, length, "hull"), side, mirror_box(side), rail, mirror_box(rail), wale, mirror_box(wale),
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
    basket = part("basket", (0, 24, 0), [box(-7, -2, -12, 14, 2, 24, "deck"), side, mirror_box(side), rail, mirror_box(rail), box(-7, -8, -13, 14, 7, 1, "wicker"), box(-7, -8, 12, 14, 7, 1, "wicker"),
                                         box(-7, -9, -13.5, 14, 1, 2, "trim"), box(-7, -9, 11.5, 14, 1, 2, "trim"), box(-4, -7, 7, 8, 5, 5, "crate"), bag, mirror_box(bag), dict(mirror_box(bag), o=[8, -6, 5]),
                                         dict(mirror_box(bag), o=[-10, -6, 5]), stays, mirror_box(stays), post, mirror_box(post), dict(mirror_box(post), o=[-8, -24, 11]), dict(mirror_box(post), o=[7, -24, 11]),
                                         box(-3, -9, 13, 6, 6, 3, "iron"), box(-5, -10, 14, 2, 5, 2, "iron"), box(-1, -12, -14, 2, 3, 2, "lamp")])
    fin = box(-15, -10, 13, 9, 1, 11, "flag")
    balloon = part("balloon", (0, 2, 0), [box(-10, -17, -18, 20, 14, 36, "gore"), box(-7, -21, -15, 14, 22, 30, "gore"), box(-7, -16, -23, 14, 12, 46, "gore_tip"), box(-12, -14, -12, 24, 8, 24, "gore"),
                                          box(-4, -13, -26, 8, 6, 52, "gore_tip"), box(-0.5, -25, 13, 1, 10, 11, "flag"), box(-0.5, -5, 14, 1, 7, 9, "flag"), fin, mirror_box(fin),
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
        box(-5, -4, -10, 10, 3, 24, "red"), box(-5, -9, -14, 10, 8, 4, "body"), box(-3, -8, -17, 6, 6, 3, "steel"), side, mirror_box(side), box(-5, -9, 14, 10, 8, 3, "red"), box(-3, -8, 17, 6, 6, 4, "iron"),
        box(-4, -5, -4, 8, 1, 5, "seat"), box(-4, -11, 1, 8, 7, 1, "seat"), box(-4, -5, 6, 8, 1, 6, "seat"), box(-4, -11, 12, 8, 7, 1, "seat"),
        box(-1.5, -7, 21, 3, 3, 9, "red"), box(-0.5, -17, 26, 1, 11, 6, "red"), box(-7, -7, 26, 14, 1, 5, "red"), box(-0.5, -18, 25.5, 1, 1, 7, "gold"),
        box(-1, -30, 2, 2, 26, 2, "steel"), box(-5, -1, -8, 10, 1, 2, "steel"), wheel, mirror_box(wheel), box(-1, -1, 12, 2, 3, 3, "tire"),
        box(-5, -10, 17, 2, 2, 5, "gold"), box(3, -10, 17, 2, 2, 5, "gold")],
        [part("windscreen", (0, -9, -12), [box(-5, -6, 0, 10, 6, 0, "glass")], rot=(-24, 0, 0))])
    build("gyrocopter", [cockpit, part("rotor", (0, -9, 3), [box(-28, 0, -2, 56, 1, 3, "blade"), box(-2, -1, -2, 4, 3, 4, "gold")]),
                         part("prop", (0, 17, -18), [box(-6, -1, 0, 12, 2, 1, "blade"), box(-1, -1, -1, 2, 2, 3, "gold")])],
          metal, scale=1.5, shadow=1.1, seed=404)


# ------------------------------------------------------------------------------------------- fauna realista (fase 5)
# ------------------------------------------------------------------------------------------- jefes del cielo


def realm_devourer():
    """Devorador de Reinos (jefe final): titán de obsidiana agrietada, encorvado, con el pecho abierto y el sol que devoró ardiendo entre las costillas.
    Detrás, el portal roto de los seis reinos con un eclipse; máscara sin rostro con seis ojos (uno por reino), mandíbulas laterales y cornamenta inmensa.
    Hombro izquierdo: el cráneo del primer dragón. Mano izquierda: garra descomunal. Derecha: espada de seis fragmentos, uno de cada reino."""
    realms = {"fire": (255, 120, 40), "sculk": (60, 230, 230), "sea": (90, 255, 190), "sky": (250, 200, 240), "dusk": (150, 235, 90), "abyss": (190, 80, 255)}
    corona, ember, wrath = (255, 226, 150, 255), (255, 160, 56, 255), (255, 58, 30, 255)

    def night(rng):
        """Vacío del pecho y del eclipse: negro con alguna estrella."""
        return lambda f, x, y, fw, fh: (150, 140, 190, 255) if rng.random() < 0.025 else jitter(rng, (9, 6, 15), 3)

    def molten(rng):
        """Obsidiana lisa que se rompe por la luz de dentro: grietas finas de ascua."""
        seed = rng.randint(0, 999)
        def fn(f, x, y, fw, fh):
            n = _vnoise(x / 4 + ord(f[0]), y / 4, seed)
            if min(fw, fh) >= 4 and 0 < y < fh - 1 and abs(n - 0.5) < 0.035:
                return corona if _hash(x, y, seed) > 0.6 else ember
            return jitter(rng, mix((50, 46, 62), (22, 19, 30), y / max(1, fh - 1))[:3], 4)
        return fn
    # Cornamenta: media luna de cinco tramos anillados y otra que cae por las mejillas
    def horn(name, pivot, sizes, turns, rot):
        tip = None
        for i, (long, thick) in reversed(list(enumerate(sizes))):
            rings = [box(-k - 1, -thick / 2 - 0.4, -thick / 2 - 0.4, 1, thick + 1, thick + 1, "ridge") for k in range(1, long - 1, 3)] if thick > 2 else []
            tip = part(f"{name}{i}_r" if i == 0 else f"{name}{i}", (-sizes[i - 1][0] + 0.6, 0, 0) if i else pivot, [box(-long, -thick / 2, -thick / 2, long, thick, thick, f"horn{min(4, i + 5 - len(sizes))}"), *rings], [tip] if tip else [], rot=turns[i - 1] if i else rot)
        return tip
    great = horn("horn", (-3.6, -10.5, 1), ((7, 5), (8, 4), (8, 3), (7, 2), (6, 1)), ((0, 10, 24), (0, 6, 30), (0, -8, 32), (0, -14, 26)), (0, 24, 14))
    ram = horn("tusk", (-4, -4, 1), ((5, 3), (5, 2), (5, 1)), ((0, -52, -14), (0, -44, 22)), (0, 14, -34))
    spire = horn("spire", (-1.6, -12, 1), ((5, 2), (5, 1)), ((0, 20, 10),), (0, 40, 66))
    # Cabeza: máscara partida por una grieta de luz, seis ojos y cuatro mandíbulas que se abren hacia los lados
    mask = ["....C....", "...CC....", "...C.....", "E..CC...E", "EEE.C.EEE", "..E.CCE..", ".....C...", "E...CC..E", ".EE.C.EE.", "...CC....", ".E.C...E.", "..ECC.E..", "....C...."]
    mandible = lambda y, long, roll: part(f"side{y}_r", (-2.6, y, -3.4), [], [part("fang", (0, 0, 0), [box(-1, -1, -long, 2, 2, long + 1, "bone")], [part("hook", (0, 0.5, -long + 0.5), [box(-0.5, -1, -5, 1, 1, 5, "claw")], rot=(-38, 0, 0))], anim="jaw")], rot=(16, 0, roll))
    jaws = [mandible(2, 5, 76), mandible(5, 4, 112)]
    head = part("head", (0, -5, -1), [box(-4.5, -12, -5, 9, 13, 8, "mask", face=mask), box(-3.5, 0.6, -5.6, 7, 3, 6, "mask"), box(-2.5, 3, -5.8, 5, 3, 4, "mask"), box(-1, 5.4, -6, 2, 5, 2, "claw"), box(-3, 1.6, -3.4, 6, 5, 5, "pit"),
                                      *pair(box(-6, -11, -5.6, 2, 12, 6, "plate"), box(-5, -13, -5, 4, 2, 8, "plate")), box(-1, -15, -5.4, 2, 5, 9, "plate")],
                [great, mirror(great), ram, mirror(ram), spire, mirror(spire), *jaws, *map(mirror, jaws)], anim="head", rot=(-42, 0, 0))
    neck = part("neck", (0, -21, -3), [box(-2.5, -6, -2.5, 5, 8, 5, "flesh"), box(-1.5, -5.5, 2, 3, 2, 2, "bone"), box(-1.5, -2.5, 2, 3, 2, 2, "bone")], [head], rot=(30, 0, 0))
    # Pecho abierto: costillas, el sol devorado y el yugo de los hombros
    rib = lambda i, y, hw, front, tilt: part(f"rib{i}_r", (0, y, 4), [box(-hw, 0, -10, 1, 2, 10, "bone"), box(-hw, 0, -11, front, 2, 1, "bone"), box(-hw + front - 1, 0.6, -11.6, 2, 1, 1, "claw"), box(-hw + 0.6, 0, -0.4, int(hw) - 1, 2, 1, "bone")], rot=(tilt, 0, 0))
    ribs = [rib(i, *r) for i, r in enumerate(((-16.5, 9, 6, 2), (-13, 10, 6, 6), (-9.5, 9, 4, 10), (-6, 8, 4, 16), (-2.6, 7, 3, 22)))]
    ball = lambda n, s, m, rot: part(n, (0, 0, 0), [box(-s / 2, -s / 2, -s / 2, s, s, s, m)], rot=rot)
    sun = part("sun", (0, -8.5, -4), [box(-3.5, -3.5, -3.5, 7, 7, 7, "sun")], [ball("sun_b", 7, "sun", (45, 0, 45)), ball("flare_a", 7, "flare", (0, 45, 20)), part("flare_b", (0, 0, 0), [box(-0.5, -7, -0.5, 1, 14, 1, "flare"), box(-7, -0.5, -0.5, 14, 1, 1, "flare")], rot=(20, 30, 10))], anim="spin")
    # Hombro izquierdo: cráneo del primer dragón, con sus cuernos y las cuencas aún encendidas
    fangs = lambda x, y, z0, n, h: [box(x, y, z0 + k * 2.4, 1, h + (k == 0), 1, "claw") for k in range(n)]
    crest = lambda n, x, y, h, r, turn: part(n + "_r", (x, y, 4), [box(-1.5, -1.5, 0, 3, 3, h, "horn2")], [part("mid", (0, 0, h - 0.6), [box(-1, -1, 0, 2, 2, h, "horn3")], [part("end", (0, 0, h - 0.5), [box(-0.5, -0.5, 0, 1, 1, h - 1, "horn4")], rot=(16, 0, 0))], rot=(18, 0, 0))], rot=(r, turn, 0))
    crests = [crest("crest_a", -3.4, -4, 6, 20, -22), crest("crest_b", -4.4, -0.6, 4, -4, -34)]
    dragon = part("trophy", (-2, -5.5, -1), [box(-5, -5, -3, 10, 7, 8, "bone", face=["..........", "DDD....DDD", "DaaD..DaaD", ".DDD..DDD.", "..........", "..........", ".........."]), box(-3, -3, -12, 6, 4, 9, "bone", face=["......", "......", ".D..D.", "......"]), box(-1, -4.4, -11, 2, 2, 9, "bone"),
                                                *pair(box(-5.6, -6, -4.4, 4, 2, 6, "bone"), box(-5.4, -1.4, -4, 2, 3, 6, "bone")), *fangs(-3, 1, -11.8, 4, 2), *fangs(2, 1, -11.8, 4, 2)],
                  [*crests, *(mirror(c, c["name"][:-2] + "_in") for c in crests), part("maxilla", (0, 2, 2), [box(-3.6, 0, -4, 7, 2, 6, "bone"), box(-2.5, 0, -12, 5, 2, 9, "bone"), *fangs(-2.5, -1.6, -11.8, 3, 2), *fangs(1.5, -1.6, -11.8, 3, 2)], rot=(16, 0, 0))], rot=(24, 26, 10))
    # Brazo izquierdo: antebrazo encadenado y garra de cuatro dedos de tres falanges
    finger = lambda n, x, z, r, s, turn=0: part(n, (x, 5, z), [box(-1, -0.5, -1, 2, s, 2, "flesh"), box(-1.2, -0.8, -1.4, 2, 2, 1, "plate")], [part("mid", (0, s - 0.8, 0), [box(-0.5, 0, -1, 1, s, 2, "plate")], [part("nail", (0, s - 0.4, -0.4), [box(-0.5, 0, -0.5, 1, s + 2, 1, "claw")], rot=(26, 0, 0))], rot=(24, 0, 0))], rot=(r, 0, turn))
    claw = part("claw", (0, 12, 0), [box(-4, 0, -2.5, 8, 6, 5, "flesh"), box(-4.4, -0.6, -3, 9, 3, 6, "plate")], [finger("f1", -3, -0.6, -30, 5, 8), finger("f2", -0.4, -1, -34, 6), finger("f3", 2.2, -0.6, -30, 5, -8), finger("thumb", 2.6, 1.6, 30, 4, -30)])
    link = lambda n, x, y, z, count: part(n, (x, y, z), [box(-1, i * 2, -0.5, 2, 2, 1, "chain") if i % 2 else box(-0.5, i * 2, -1, 1, 2, 2, "chain") for i in range(count)], anim="tendril", phase=x / 9)
    left = mirror(part("arm_r", (-10.5, -19, 0), [box(-3, -2, -3, 6, 13, 6, "flesh"), box(-3.6, 2, -3.6, 7, 5, 7, "plate")], [dragon, part("fore", (0, 10.4, 0), [box(-3.5, -1, -3.5, 7, 13, 7, "flesh"), box(-4, 5, -4, 8, 6, 8, "plate"), *[box(-4.4, y, -4.4, 9, 1, 9, "chain") for y in (1, 3.4)], box(-1, -2, 2.6, 2, 2, 7, "claw")],
                       [claw, link("chain_a", -3.6, 4, 2, 5), link("chain_b", 3, 4, -3, 3)], rot=(-20, 0, 0))], anim="arm_r", rot=(-24, 0, 6)))
    # Brazo derecho: hombrera de esquirlas y la espada de los seis reinos, rota y unida solo por la luz
    pads = shards("mask", (-2, -3, 0, 12, 0, -24, 3), (-4, -2, -3, 9, 18, -42, 2), (-4, -2, 3, 10, -20, -40, 2), (0, -3, -3, 8, 14, -8, 2), (0.6, -3, 3, 9, -16, -6, 2), (-5, 0, 0, 7, 0, -66, 2), name="pad")
    blade = []
    for i, k in enumerate(realms):
        w, y = (9, 8, 8, 7, 6, 5)[i], -11 - i * 5.4
        blade.append(part(f"shard_{k}", ((0.4, -0.5, 0.4, -0.3, 0.3, 0)[i], y, 0), [box(-w / 2, -2.4, -1, w, 5, 2, "blade_" + k), box(-w / 2 + 0.5, 2.5, -0.5, w - 1, 1, 1, k), box(-0.5, -2.4, -1.3, 1, 5, 3, k), box(-w / 2 - 0.6, -2.4, -0.5, 1, 5, 1, "horn4"), box(w / 2 - 0.4, -2.4, -0.5, 1, 5, 1, "horn4")],
                          [part(f"barb{s}", (s * (w / 2 - 0.5), 1, 0), [box(-0.5, -6, -0.5, 1, 6, 1, "horn4")], rot=(0, 0, s * 36)) for s in ((-1, 1) if i in (0, 3) else ())], rot=(0, 0, (3, -4, 3, -4, 3, -2)[i])))
    point = part("point", (0, -41.6, 0), [box(-2, -2, -1, 4, 4, 2, "blade_abyss")], [part("prick", (0, -2, 0), [box(-1.5, -1.5, -0.5, 3, 3, 1, "horn4")], rot=(0, 0, 45))])
    sword = part("sword", (0, 12, -1), [box(-1, -5, -1, 2, 14, 2, "wrap"), box(-1.5, 8.4, -1.5, 3, 3, 3, "claw"), box(-0.5, -40, -0.5, 1, 35, 1, "sun"), box(-3, -8, -2, 6, 4, 4, "plate"), box(-1.5, -7.4, -2.6, 3, 3, 5, "sun")],
                 [*blade, point, *[part(f"guard{s}", (s * 2, -6, 0), [box(-1.5, -8, -1, 3, 8, 2, "horn2")], [part("spur", (0, -7.4, 0), [box(-0.5, -6, -0.5, 1, 6, 1, "horn4")], rot=(0, 0, -s * 50))], rot=(0, 0, s * 96)) for s in (-1, 1)]], rot=(80, 46, 0))
    right = part("arm_r", (-10.5, -19, 0), [box(-3, -2, -3, 6, 13, 6, "flesh"), box(-6, -4, -4.5, 9, 5, 9, "plate"), box(-3.6, 5, -3.6, 7, 4, 7, "plate")], [*pads, part("fore", (0, 10.4, 0), [box(-3, -1, -3, 6, 12, 6, "flesh"), box(-3.6, 3, -3.6, 7, 6, 7, "plate"), box(-1, -2, 2, 2, 2, 6, "claw"), box(-3, 10, -3.4, 6, 5, 6, "flesh"),
                 *[box(-3.6, 10.4 + k * 1.2, -4, 7, 1, 2, "plate") for k in range(3)]], [sword], rot=(-78, 0, 6))], anim="arm_r", rot=(-22, 0, 20))
    chest = part("chest", (0, -11, 0), [box(-5.5, -17, -2.5, 11, 17, 7, "pit"), box(-10, -22, -5, 20, 5, 10, "flesh"), box(-7, -24, -2.6, 14, 3, 8, "flesh"), box(-3, -18.6, -7, 6, 3, 3, "bone"), *pair(box(-10.4, -22.6, -5.6, 7, 3, 5, "plate"))],
                 [*ribs, *map(mirror, ribs), sun, neck, right, left, *shards("mask", (0, -22, 4, 11, -40, 0, 3), (-4, -22, 4, 8, -44, -16, 2), (4, -22, 4, 8, -44, 16, 2), (0, -16, 4, 8, -58, 0, 2), (0, -10, 4, 7, -66, 0, 2), name="back"),
                  *[part(f"mantle{i}", (x, -21, 4.6), [box(-2.5, 0, 0, 5, long, 1, "shroud")], anim="cape", phase=i * 0.4, rot=(-16, 0, -x * 0.8)) for i, (x, long) in enumerate(((-7, 15), (-2.4, 19), (2.4, 17), (7, 14)))]], anim="breathe", rot=(10, 0, 0))
    spine = part("spine", (0, 1, 1), [box(-1.5, -12, -1.5, 3, 13, 3, "flesh"), *[box(-2.5, -11 + i * 3, -2, 5, 2, 4, "bone") for i in range(4)], *[box(-0.5, -11 + i * 3, 2, 1, 1, 3, "claw") for i in range(4)]], [chest], rot=(14, 0, 0))
    # Cadera: faldón de jirones, y colgando, las calaveras coronadas de los reyes que se comió
    king = lambda n, x, z, long: part(n, (x, 3, z), [box(-0.5, 0, -0.5, 1, long, 1, "chain"), box(-2, long, -2, 4, 4, 4, "bone", face=["....", "D..D", ".DD.", "T.T."]), box(-1.5, long + 3.6, -1.6, 3, 1, 3, "bone"), box(-2, long - 1, -2, 4, 1, 4, "gold", 0.2), *[box(a, long - 2.4, b, 1, 2, 1, "gold") for a, b in ((-2, -2), (1, -2), (-0.5, 1))]], anim="tendril", phase=x / 5)
    flaps = [part(f"flap{i}", (x, 3, z), [box(-w / 2, 0, -0.5, w, long, 1, m)], anim="cape" if z > 2 else "none", phase=i * 0.5, rot=(rx, ry, 0)) for i, (x, z, w, long, m, rx, ry) in enumerate(
        ((0, -4, 5, 15, "banner", -6, 0), (-3, 4, 6, 20, "shroud", 10, 0), (3, 4, 6, 18, "shroud", 10, 0), (-6.6, 1, 6, 17, "shroud", 0, 80), (6.6, 1, 6, 15, "shroud", 0, 80), (0, 4.6, 5, 21, "banner", 12, 0)))]
    hips = part("hips", (0, 0, 0), [box(-6, 0, -3.5, 12, 4, 7, "flesh"), box(-6.6, 1, -4.2, 13, 2, 8, "plate"), box(-2, 0, -5, 4, 4, 2, "bone")], [spine, *flaps, king("king_a", -5, -4.6, 3), king("king_b", 4, -5, 5), king("king_c", 7, -1, 4)])
    # Piernas de bestia, con la rodilla adelante y el talón alto
    toe = lambda x: box(x, -1.4, -6, 2, 2, 5, "claw")
    foot = part("foot", (0, 5, 0), [box(-3, -1.4, -3, 6, 2, 5, "flesh"), toe(-3.4), toe(-1), toe(1.4), box(-0.5, -1.4, 2, 1, 2, 3, "claw")], rot=(15, 0, 0))
    hock = part("hock", (0, 9, 0), [box(-1.5, -1, -1.5, 3, 7, 3, "flesh"), box(-1, -2, 1, 2, 2, 4, "claw")], [foot], rot=(-45, 0, 0))
    shin = part("shin", (0, 9.6, 0), [box(-2, -1, -2, 4, 11, 4, "flesh"), box(-2.6, -1.4, -2.8, 5, 6, 3, "plate"), box(-1, -4, -3, 2, 4, 2, "claw")], [hock], rot=(60, 0, 0))
    leg = part("leg_r", (-4.6, 2, 0), [box(-3, -1.5, -3.5, 6, 12, 7, "flesh"), box(-3.6, -1, -4, 6, 7, 8, "plate")], [shin], anim="leg", rot=(-30, 0, 4))
    # Portal roto: aro de obsidiana con las seis claves de los reinos y, dentro, el eclipse con su corona
    keys, blocks, segments = list(realms), {}, []
    share = lambda n, b: dict(b, twin=blocks[n]) if n in blocks else blocks.setdefault(n, b)       # los bloques iguales comparten textura
    for i in range(12):
        off, tilt = {1: (4, 10), 2: (9, -16), 8: (3, -7)}.get(i, (0, 0))        # trozos sueltos
        r = -23 - off
        segments.append(part(f"seg{i}", (0, 0, 0), [share(f"stone{i % 3}", box(-6, r, -2, 12, 5, 4, "mask")), share("rim", box(-5, r - 1, -1, 10, 1, 2, "plate")), share("lip", box(-5, r + 4.6, -1.5, 10, 1, 3, "plate"))]
                             + ([box(-1, r + 0.5, -2.5, 2, 4, 5, keys[i // 2]), *(share(f"key{s}", box(s * 2 - 1, r - 1.6, -2.4, 2, 7, 5, "plate")) for s in (-1, 1))] if i % 2 == 0 else [share("spur", box(-1, r - 5, -0.5, 2, 5, 1, "horn3"))]), rot=(0, 0, 30 * i + tilt)))
    rays = [part(f"ray{i}", (0, 0, 0), [share("ray", box(-0.5, -18.5 - (i % 3) * 1.2, 0.5, 1, 5, 1, "flare"))], rot=(0, 0, 15 * i + 7)) for i in range(24)]
    disc = [share(f"{m}{w}", box(-w / 2 - g, -h / 2 - g, z, w + 2 * g, h + 2 * g, 1, m)) for g, z, m in ((0, -0.5, "pit"), (1, 0.2, "sun"), (0, 0.9, "pit")) for w, h in ((28, 10), (24, 18), (18, 24), (10, 28))]
    portal = part("portal", (0, -25, 14), disc, [*segments, *rays], anim="bob")
    mats = {"flesh": kind("stone", molten), "mask": gradient((56, 52, 68), (24, 21, 32)), "plate": riveted((58, 54, 72)), "pit": kind("canvas", night), "bone": IVORY, "horn": gradient((70, 60, 62), (26, 22, 30)), **{f"horn{i}": solid(c) for i, c in enumerate(((40, 34, 42), (58, 49, 52), (88, 76, 72), (138, 122, 106), (212, 200, 174)))}, "ridge": solid((92, 80, 76)), "claw": gradient((60, 52, 62), (214, 204, 184)),
            "sun": glow(corona), "flare": glow(ember), "gold": riveted((214, 164, 66)), "chain": riveted((98, 96, 108)), "wrap": cloth((92, 26, 30)), "shroud": torn((44, 38, 52), (14, 11, 20), 6), "banner": torn((142, 24, 34), (44, 8, 16), 6),
            **{k: glow(c) for k, c in realms.items()}, **{"blade_" + k: riveted(tuple(int(38 + v * 0.12) for v in c)) for k, c in realms.items()}}
    build("realm_devourer", [portal, hips, leg, mirror(leg)], mats, [corona, ember, wrath, *[(*c, 255) for c in realms.values()]],
          {"C": corona, "D": (14, 10, 18, 255), "T": (60, 50, 50, 255), "E": wrath, "a": (255, 120, 40, 255)}, scale=2.0, shadow=1.6, seed=96)


def main(*names):
    """Todas las criaturas, repartidas entre los núcleos; con nombres (parte del de la función o del id), solo esas."""
    run([(f,) for f in (mine_worm, great_worm, raptor, vessels, leviathan, realm_devourer, villagers, village_people, stalkers, brutes, ghosts, wisps, ember_imp, storm_harpy, crawlers, creepers,
                        corrupted_golem, crystal_golem, *FAUNA)] + PEOPLE + [(ore_golem, *ore) for ore in ORE_GOLEMS] + [(dragon, element) for element in DRAGONS], names)
    print("Modelos generados en", os.path.abspath(RIG_DIR))


# ------------------------------------------------------------------ Bosque del Ocaso (dusk/)


if __name__ == "__main__":
    main(*sys.argv[1:])
