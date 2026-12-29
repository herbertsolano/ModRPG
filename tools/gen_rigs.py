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
    return build("great_worm", [body], mats, legend={"M": (50, 14, 14, 255), "F": (235, 225, 200, 255)}, shadow=1.2, seed=91)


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
          glow_colors=[eye_color], legend={"F": (240, 240, 230, 255), "N": (5, 20, 30, 255)}, scale=1.0, shadow=0.0, seed=74)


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


def main(*names):
    """Todas las criaturas, repartidas entre los núcleos; con nombres (parte del de la función o del id), solo esas."""
    run([(f,) for f in (mine_worm, great_worm, raptor, vessels, leviathan, realm_devourer, villagers, village_people, stalkers, brutes, ghosts, wisps, ember_imp, storm_harpy, crawlers, creepers,
                        corrupted_golem, crystal_golem, *FAUNA)] + PEOPLE + [(ore_golem, *ore) for ore in ORE_GOLEMS] + [(dragon, element) for element in DRAGONS], names)
    print("Modelos generados en", os.path.abspath(RIG_DIR))


# ------------------------------------------------------------------ Bosque del Ocaso (dusk/)


if __name__ == "__main__":
    main(*sys.argv[1:])
