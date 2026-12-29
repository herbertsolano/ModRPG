"""
Modelos de personas, muertos vivientes, magos, caballeros y jefes (herramientas en rigkit.py).
Cuerpos compartidos: `person` (ropa, manos y botas), `mage` (túnica en capas) y `knight` (armadura); los gigantes usan `brute` de rigs_beasts.py.
"""
from rigkit import *
from rigs_beasts import CYAN_GLOW, DARK, HOODED, VOID_GLOW, brute
from rigs_fauna import IVORY, ears, pair, spider

STEEL, SHADOW = riveted((150, 154, 166)), (10, 8, 14, 255)
# Cara humana: cejas, ojos con blanco, boca y mejillas.
FACE = ["........", "........", ".BB..BB.", ".WE..EW.", "........", "........", "..MMMM..", "........"]


def person(name, mats, legend, seed, face, head=(), kids=(), body=(), sides=(), right=(), left=(), leg=(), scale=1.0, held=False, glows=(), w=4, bare=False, shadow=0.5, variants=None):
    """Persona: brazos con manga, puño y mano; piernas con bota. w = grosor de los miembros; bare = sin botas ni puños."""
    limb = [box(-w + 1, -2, -w / 2, w, 9, w, "sleeve"), box(-w + 1, 7, -w / 2, w, 3, w, "skin")] + ([] if bare else [box(-w + 1, 5, -w / 2, w, 2, w, "cuff", 0.25)])
    foot = [box(-w / 2, 0, -w / 2, w, 12 if bare else 8, w, "pants")] + ([] if bare else [box(-w / 2, 7, -w / 2, w, 5, w, "boot", 0.2), box(-w / 2, 10, -w / 2 - 1, w, 2, 1, "boot", 0.2)])
    r = part("arm_r", (-5 if w > 2 else -4.5, 2, 0), limb + list(right), anim="arm_r")
    l = mirror(part("arm_r", (-5 if w > 2 else -4.5, 2, 0), limb + list(left), anim="arm_r"))
    lr = part("leg_r", (-2, 12, 0), foot + list(leg), anim="leg")
    build(name, [part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "skin", face=face), *head], list(kids), anim="head"), part("body", (0, 0, 0), [box(-4, 0, -2, 8, 12, 4, "shirt"), *body], list(sides)), r, l, lr, mirror(lr)],
          {"cuff": solid((70, 48, 32)), **mats}, glows, legend, scale=scale, shadow=shadow, held_items=held, seed=seed, variants=variants)


def mage(name, mats, legend, seed, face, glows, head=(), kids=(), body=(), sides=(), right=(), left=(), scale=1.0, cape=True, extra=()):
    """Mago: esclavina, mangas anchas, fajín y falda en dos vuelos; `robe` arriba, `hem` abajo y `trim` en los bordes."""
    sleeve = [box(-3, -2, -2, 4, 6, 4, "robe"), box(-3.5, 4, -2.5, 5, 5, 5, "hem"), box(-3.5, 8, -2.5, 5, 1, 5, "trim", 0.15), box(-2, 9, -1, 2, 3, 2, "skin")]
    arm = lambda more: part("arm_r", (-5.5, 2, 0), sleeve + list(more), anim="arm_r")
    trunk = [box(-4, 0, -2.5, 8, 12, 5, "robe"), box(-5.5, -0.6, -3.5, 11, 3, 7, "mantle"), box(-4.5, 8, -3, 9, 2, 6, "trim"), box(-1.5, 10, -3.6, 3, 11, 1, "panel"), box(-4.5, 10, -3, 9, 6, 6, "robe", 0.05), box(-5, 15, -3.5, 10, 9, 7, "hem")]
    back = [part("cape", (0, 1, 3.4), [box(-5, 0, 0, 10, 20, 1, "cape")], anim="cape")] if cape else []
    build(name, [part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "skin", face=face), *head], list(kids), anim="head"), part("body", (0, 0, 0), trunk + list(body), back + list(sides)), arm(right), mirror(arm(left)), *extra], mats, glows, legend, scale=scale, shadow=scale * 0.5, seed=seed)


def knight(name, mats, legend, seed, face, glows, head=(), kids=(), body=(), sides=(), right=(), scale=1.2, w=4, leg_x=2.1):
    """Caballero: yelmo con visera, peto, hombreras dobles, faldares, guanteletes, rodilleras y capa."""
    limb = [box(-3, -2, -2, 4, 12, 4, "metal"), box(-4.5, -4, -3, 6, 3, 6, "trim"), box(-4, -1, -2.5, 5, 2, 5, "plate", 0.2), box(-3.5, 5, -2.5, 5, 4, 5, "plate"), box(-3.5, 4, -2.5, 5, 1, 5, "trim", 0.15)]
    r = part("arm_r", (-5.3, 2, 0), limb + list(right), anim="arm_r")
    l = mirror(part("arm_r", (-5.3, 2, 0), limb, anim="arm_r"))
    leg = part("leg_r", (-leg_x, 12, 0), [box(-2, 0, -2, 4, 12, 4, "metal"), box(-2, 3, -2.8, 4, 3, 2, "trim"), box(-2, 6, -2, 4, 6, 4, "plate", 0.3), box(-2, 10, -3.4, 4, 2, 2, "trim", 0.2)], anim="leg")
    helm = [box(-4, -8, -4, 8, 8, 8, "metal", face=face), box(-4, -8, -4.6, 8, 3, 2, "plate", 0.1), box(-3, -3, -5, 6, 3, 2, "plate"), *head]
    trunk = [box(-4, 0, -2, 8, 12, 4, "metal"), box(-4.5, 0, -3, 9, 7, 6, "plate"), box(-1.5, 1.6, -3.6, 3, 3, 1, "gem"), box(-4.5, 9, -2.5, 9, 2, 5, "trim"), *pair(box(-4.8, 11, -2.6, 4, 5, 5, "plate", 0.1)), box(-1, 11, -3, 2, 6, 1, "cape"), *body]
    cape = part("cape", (0, 0, 3), [box(-5, 0, 0, 10, 20, 1, "cape")], anim="cape")
    build(name, [part("head", (0, 0, 0), helm, list(kids), anim="head"), part("body", (0, 0, 0), trunk, [cape, *sides]), r, l, leg, mirror(leg)], mats, glows, legend, scale=scale, shadow=scale * 0.5, held_items=True, seed=seed)


# ------------------------------------------------------------------------------- Tierras del Vacío

def void_sorcerer(name="void_sorcerer", scale=1.0, robe=(48, 24, 74), trim=(200, 160, 255)):
    """Hechicero del vacío (y el Señor del Vacío y el Archimago): capucha en pico, corona de cristales y tres orbes."""
    crown = part("crown", (0, -12, 0), [], shards("gem", (0, 0, -6, 4, -10, 0), (6, 0, 0, 4, 0, 10), (-6, 0, 0, 4, 0, -10), (0, 0, 6, 4, 10, 0)) + ([part("ring", (0, 0, 0), pair(box(-6, 0, -6, 1, 1, 12, "trim")) + [box(-6, 0, z, 12, 1, 1, "trim") for z in (-6, 5)])] if scale > 1 else []), anim="spin")
    orbs = part("orbs", (0, 8, 0), [], [part(f"orb{i}", (10 * math.cos(a), 0, 10 * math.sin(a)), [box(-1, -1, -1, 2, 2, 2, "glow")], rot=(45, 0, 45)) for i, a in enumerate((0, 2.1, 4.2))], anim="spin", phase=0.4)
    dark = shade(robe, 0.45)
    book = [box(-6, 9, -3.6, 3, 4, 2, "leather"), box(-5.8, 9.2, -3.8, 3, 4, 1, "page", -0.2)]
    mage(name, {"skin": fur((132, 112, 154), 0.9), "robe": cloth(robe), "hem": gradient(robe, dark, (*trim, 255)), "mantle": gradient(shade(robe, 1.35), robe, (*trim, 255)), "panel": gradient(trim, shade(trim, 0.5)), "trim": riveted(trim), "hood": cloth(shade(robe, 0.8)), "cape": gradient(shade(robe, 1.2), dark, (*trim, 255)),
                "gem": crystal((246, 214, 255), (130, 40, 200)), "glow": glow(VOID_GLOW), "leather": solid((96, 60, 40)), "page": solid((226, 214, 180))}, {"E": VOID_GLOW, "K": SHADOW}, 12, ["KKKKKKKK", "KKKKKKKK", ".KKKKKK.", ".EEKKEE.", "........", "........", "........", "........"], [VOID_GLOW],
         head=[box(-1, -4, -6, 2, 4, 2, "skin"), box(-4.5, -9, -4.5, 9, 3, 9, "hood"), box(-4.5, -6, -2, 9, 7, 7, "hood"), box(-3, -11, -1, 6, 2, 6, "hood"), box(-2, -12, 3, 4, 3, 4, "hood"), box(-1.5, -9.4, -5, 3, 2, 1, "glow")], kids=[crown], body=book, scale=scale, extra=[orbs])


def void_wyvern():
    """Guiverno del vacío: hocico con mandíbula, alas con dedos y membrana, patas traseras recogidas y cola con aguijón."""
    horn = part("horn_r", (-1.6, -2, 0), [box(-0.5, -0.5, 0, 1, 1, 4, "horn"), box(-0.5, -1.5, 3, 1, 1, 2, "horn")], rot=(20, -14, 0))
    jaw = part("jaw", (0, 1, -3), [box(-1.5, 0, -5, 3, 1, 5, "belly")], anim="jaw")
    head = part("head", (0, 0, -4), [box(-2.5, -2, -4, 5, 4, 4, "scale", face=["DD.DD", "DE.ED", ".....", "....."]), box(-1.5, -1, -8, 3, 2, 4, "scale"), *pair(box(-1.6, 0.4, -7.8, 1, 1, 1, "horn"))], [horn, mirror(horn), jaw], anim="head")
    neck = part("neck", (0, 19, -6), [box(-1.5, -1.5, -4, 3, 3, 5, "scale"), box(-0.5, -2.6, -3, 1, 1, 2, "spine")], [head])
    fingers = lambda n, long: [box(-long, -0.5, -0.5, long, 1, 1, "horn")] + [box(-x, -0.3, 0, 1, 1, n, "horn") for x in (long, long // 2)]
    tip = part("tip_r", (-12, 0, 0), [box(-11, 0, 0, 11, 0, 8, "membrane"), *fingers(7, 11)], anim="wing")
    wing = part("wing_r", (-3, 18.5, -3), [box(-12, 0, 0, 12, 0, 11, "membrane"), box(-12, -1, -1, 12, 2, 2, "scale"), *fingers(9, 12)[1:]], [tip], anim="wing")
    tail2 = part("tail2", (0, 0, 7), [box(-1, -0.5, 0, 2, 1, 6, "scale"), box(-2.5, 0, 4, 5, 0, 4, "membrane"), box(-0.5, -0.5, 6, 1, 1, 3, "spine")], anim="tail", phase=0.5)
    tail = part("tail", (0, 20, 6), [box(-1.5, -1, 0, 3, 2, 7, "scale"), box(-0.5, -1.8, 1, 1, 1, 2, "spine"), box(-0.5, -1.8, 4, 1, 1, 2, "spine")], [tail2], anim="tail")
    leg = part("claw_r", (-2, 21.4, 3), [box(-1, 0, -1, 2, 2, 3, "scale"), *[box(x, 1.6, -2, 1, 1, 2, "horn") for x in (-1, 0)]], rot=(20, 0, 0))
    body = part("body", (0, 20, 0), [box(-3, -2.5, -6, 6, 5, 7, "scale"), box(-2.5, -2, 1, 5, 4, 5, "scale"), box(-2, 1.8, -5, 4, 1, 10, "belly"), *[box(-0.5, -3.8, z, 1, 2, 2, "spine") for z in (-5, -2, 1, 4)]])
    build("void_wyvern", [body, neck, wing, mirror(wing), tail, leg, mirror(leg)], {"scale": hide((40, 18, 70), (74, 38, 120), (122, 80, 164), (96, 50, 150)), "belly": scales((150, 110, 190), (104, 66, 144)), "membrane": gradient((126, 60, 196), (52, 16, 90)), "horn": crystal((236, 224, 250), (120, 90, 150)), "spine": glow(VOID_GLOW)},
          [VOID_GLOW], {"E": CYAN_GLOW, "D": (30, 12, 52, 255)}, shadow=0.6, follow_pitch=True, seed=13)


def void_titan():
    """Titán del vacío: bestia de obsidiana con geodas en el lomo, colmillos, cuernos de cristal y grietas de luz."""
    pink, violet = (255, 70, 220, 255), (190, 90, 255, 255)
    tooth = pair(*[box(x, -2, -9.4, 1, 3, 1, "bone") for x in (-6, -4, -2)])
    jaw = part("jaw", (0, 3, -2), [box(-6, 0, -9, 12, 3, 9, "crust"), *tooth, *pair(box(-7, -3, -9, 1, 5, 1, "bone"))], anim="jaw")
    horn = part("horn_r", (-6, -5, -4), [box(-2, -3, -1.5, 3, 4, 3, "crust"), box(-1.5, -9, -1, 2, 6, 2, "gem")], rot=(-20, 0, -24))
    head = part("head", (0, 0, -6), [box(-7, -6, -10, 14, 9, 10, "rock", face=["KKKKKKKKKKKKKK", "KKKKK....KKKKK", ".EEEK....KEEE.", "..EEE....EEE.."]), box(-7.5, -7, -10.6, 15, 3, 4, "crust"), box(-2, -8.6, -8, 4, 3, 3, "gem")], [jaw, horn, mirror(horn)], anim="head")
    neck = part("neck", (0, 6, -10), [box(-5, -5, -6, 10, 9, 6, "rock"), box(-5.5, -6, -4, 11, 4, 4, "crust")], [head])
    crystals = shards("gem", (-3, -6, -8, 8, -15, -22, 3), (3, -6, -6, 10, -18, 16, 3), (0, -6, -1, 12, -22, -4, 3), (-5, -6, 3, 7, -25, -28, 2), (4, -6, 5, 9, -30, 18, 3), (0, -6, 9, 6, -40, 0, 2)) + shards("glow", (-6, -6, -4, 5, 0, -38), (6, -6, 0, 5, 0, 38), (-1, -6, 5, 6, -30, -10), name="spark")
    body = part("body", (0, 9, 2), [box(-8, -7, -12, 16, 14, 13, "rock"), box(-7, -6, 1, 14, 12, 11, "rock"), box(-6, -8, -11, 12, 2, 20, "crust"), *pair(box(-9, -5, -9, 2, 8, 6, "crust"))], crystals + [part("tail", (0, -2, 12), [box(-2, -2, 0, 4, 4, 8, "rock"), box(-1.5, -1.5, 8, 3, 3, 4, "gem")], anim="tail", rot=(-20, 0, 0))])
    leg = [box(-3.5, -4, -3.5, 7, 8, 7, "rock"), box(-3, 4, -3, 6, 4, 6, "crust"), box(-3.5, 7, -4, 7, 3, 8, "bone"), *[box(x, 8.2, -5.2, 2, 2, 2, "gem") for x in (-3.5, -1, 1.5)]]
    build("void_titan", [body, neck] + four(5.4, 14, -6, 9, leg), {"rock": rocky((62, 50, 84), pink, 0.55), "crust": rocky((38, 30, 54)), "gem": crystal((242, 200, 255), (110, 40, 180)), "glow": glow(violet), "bone": rocky((176, 162, 190))}, [violet, pink, CYAN_GLOW], {"E": CYAN_GLOW, "K": SHADOW}, shadow=1.2, seed=14)


def void_watcher():
    """Vigía del vacío: ojo dentro de un anillo de obsidiana, hombreras flotantes y faldón de placas."""
    pink = (255, 80, 200, 255)
    plate = lambda n, a: part(n, (0, -4, 0), [box(-1.5, -9.5, -1, 3, 3, 2, "trim"), box(-0.5, -11.5, -0.5, 1, 2, 1, "gem")], rot=(0, 0, a))
    halo = part("halo", (0, 0, 3), [], [plate(f"plate{i}", a) for i, a in enumerate(range(-120, 121, 40))])
    lid = part("lid", (0, -6, -4), [box(-4.5, -3, -1, 9, 3, 3, "trim")], rot=(-10, 0, 0))
    head = part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "plate", face=["KKWWWWKK", "KWIIIIWK", "WIIPPIIW", "WIPPPPIW", "WIPPPPIW", "WIIPPIIW", "KWIIIIWK", "KKWWWWKK"]), box(-4.5, -1.6, -4.6, 9, 2, 3, "trim")], [halo, lid], anim="head")
    skirt2 = part("skirt2", (0, 4, 0), [box(-2, 0, -1.5, 4, 4, 3, "plate"), box(-0.5, 4, -0.5, 1, 3, 1, "gem")], anim="tendril", phase=0.5)
    skirt = part("skirt", (0, 10, 0), [box(-3.5, 0, -2, 7, 4, 4, "plate"), box(-4, -0.4, -2.5, 8, 1, 5, "trim")], [skirt2], anim="tendril")
    body = part("body", (0, 0, 0), [box(-4, 1, -2, 8, 9, 4, "plate"), box(-3.5, 1.4, -3, 7, 6, 1, "trim"), box(-1.5, 2.6, -3.6, 3, 3, 1, "glow")])
    pad = part("pad_r", (-7.5, -1, 0), [box(-3, -1, -3, 5, 3, 6, "trim"), box(-2, -4, -1, 2, 3, 2, "gem"), box(-2, 2, -2, 3, 1, 4, "plate")], anim="bob", phase=0.5)
    arm = part("arm_r", (-5.5, 3, 0), [box(-2, -1, -1.5, 3, 5, 3, "plate"), box(-3, 5, -2, 5, 5, 4, "plate"), box(-3, 9.6, -2, 1, 3, 1, "gem"), box(-0.5, 9.6, -2, 1, 3, 1, "gem"), box(1, 9.6, -1, 1, 2, 1, "gem"), box(-3.2, 5, -2.2, 5, 1, 4, "trim", 0.2)], anim="arm_r")
    core = part("core", (0, 2, 0), [], [head, body, skirt, pad, mirror(pad), arm, mirror(arm)], anim="bob")
    build("void_watcher", [core], {"plate": rocky((76, 44, 120), CYAN_GLOW, 0.62), "trim": riveted((196, 172, 236)), "gem": crystal((190, 250, 255), (40, 130, 200)), "glow": glow(CYAN_GLOW)}, [CYAN_GLOW, pink], {"W": (238, 232, 248, 255), "I": pink, "P": (10, 4, 14, 255), "K": (44, 24, 70, 255)}, seed=15)


def ranger(name, robe, hood, trim, eye, crystal_=None, seed=16):
    """Tirador encapuchado: máscara, carcaj con flechas, capa raída y brazales; el de cristal, con púas en los hombros."""
    trim, gem = trim[:3], crystal_ is not None
    quiver = part("quiver", (1, 1, 2.6), [box(-1.5, -2, 0, 3, 10, 3, "leather"), box(-1.5, -2.4, 0, 3, 1, 3, "trim", 0.2), *[box(x, -5 - i % 2, z, 1, 3, 1, "feather") for i, (x, z) in enumerate(((-1.4, 0.2), (0.4, 0.4), (-0.6, 1.6)))]], rot=(0, 0, 28))
    cape = part("cape", (0, 0, 2.4), [box(-4.5, 0, 0, 9, 17, 1, "cape")], anim="cape")
    head = [box(-4.5, -9, -4.5, 9, 4, 9, "hood"), box(-4.5, -5, -1, 9, 6, 6, "hood"), box(-3, -11, 0, 6, 2, 5, "hood"), box(-1.5, -10, 4, 3, 4, 3, "hood"), box(-4, -3.4, -4.6, 8, 4, 2, "mask")]
    spikes = shards("gem", (-1.6, -9, 0, 5, -20, -14, 2), (1.4, -9, 1, 7, -26, 10, 2)) if gem else []
    straps = [box(-4.5, 8.4, -2.5, 9, 2, 5, "leather"), box(-1, 8, -3, 2, 3, 1, "trim"), box(-5, -0.6, -2.8, 10, 3, 6, "hood", 0.1), *pair(box(-4.6, 9, -3, 2, 3, 2, "leather"))]
    mats = {"skin": solid(SHADOW[:3]), "hood": cloth(hood), "mask": cloth(shade(hood, 0.7)), "shirt": cloth(robe), "sleeve": cloth(robe), "pants": cloth(shade(robe, 0.7)), "cape": torn(hood, shade(hood, 0.5), 5), "boot": solid((74, 50, 34)), "cuff": riveted(trim), "trim": riveted(trim), "leather": solid((94, 62, 40)), "feather": gradient(trim, (236, 236, 240))}
    if gem:
        mats["gem"] = crystal((236, 254, 255), (60, 160, 210))
    person(name, mats, {"E": eye, "K": SHADOW}, seed, ["KKKKKKKK", "KKKKKKKK", "KKKKKKKK", "KEEKKEEK", "KKKKKKKK", "KKKKKKKK", "KKKKKKKK", "KKKKKKKK"], head, spikes, straps, [quiver, cape] + (shards("gem", (-5, -1, 0, 5, 0, -24, 2), (5, -1, 0, 6, 0, 24, 2), name="pad") if gem else []), held=True, glows=[eye])


# ------------------------------------------------------------------------------- minas y Abismo de Sculk

def lost_miner():
    """Minero perdido: zombi con casco de lámpara, barba, mochila con manta, cantimplora y camisa rota."""
    lamp = (255, 230, 140)
    pack_ = part("pack", (0, 1, 2), [box(-3.5, 0, 0, 7, 8, 4, "leather"), box(-3, 3, 3.4, 6, 4, 1, "strap"), box(-4.5, -2, 0.5, 9, 3, 3, "roll"), box(3.4, 2, 1, 2, 4, 2, "iron"), box(-5, 1, 1, 2, 9, 1, "wood"), box(-6, 0, 1, 4, 1, 1, "iron")])
    person("lost_miner", {"skin": spotted((104, 134, 92), (78, 104, 70), 0.25), "shirt": plaid_shirt((66, 92, 142), (48, 68, 110)), "sleeve": torn((62, 86, 134), (46, 64, 102), 3), "pants": torn((94, 78, 60), (66, 54, 42), 0), "boot": solid((60, 42, 30)), "helmet": riveted((226, 178, 50)), "beard": fur((112, 88, 72), 0.65), "leather": solid((122, 80, 48)),
                          "strap": solid((82, 54, 34)), "roll": stripes((166, 52, 48), (222, 200, 170), 2), "lamp": glow(lamp), "iron": STEEL, "wood": bark((120, 84, 50))}, {"E": (240, 70, 46, 255), "K": (50, 66, 44, 255), "T": (210, 206, 180, 255)}, 21,
           ["........", "........", "........", ".KKKKKK.", ".KEKKEK.", "...KK...", "..TKTT..", "........"], [box(-4.5, -9, -4.5, 9, 4, 9, "helmet"), box(-5, -5.4, -6, 10, 1, 11, "helmet"), box(-0.5, -10, -4, 1, 1, 8, "helmet"), box(-1.5, -8.6, -5.6, 3, 3, 2, "lamp"), box(-2, -9, -5, 4, 4, 1, "iron"), box(-3.5, -2, -4.6, 7, 4, 1, "beard"), box(-2.5, 2, -4.6, 5, 2, 1, "beard"), box(-1, -4, -5, 2, 2, 1, "skin")],
           body=[*pair(box(-3.4, 0, -2.4, 1, 10, 1, "strap")), box(-4, 9.4, -2, 8, 2, 4, "strap", 0.2), box(-1, 9, -2.6, 2, 3, 1, "iron")], sides=[pack_], held=True, glows=[(*lamp, 255)])


def plaid_shirt(a, b):
    """Camisa de cuadros grandes."""
    return kind("cloth", lambda rng: lambda f, x, y, fw, fh: shade(jitter(rng, b if (x // 2 + y // 2) % 2 else a, 4), 0.8 if x % 4 == 3 or y % 4 == 3 else 1))


def shaft_wraith():
    """Espectro del pozo: sábana raída con cadenas rotas y manos de hueso."""
    shine = (120, 220, 255)
    chain = lambda n, x, y: part(n, (x, y, -2.6), [box(-1, i * 2, -0.5 if i % 2 else 0, 2 if i % 2 else 1, 2, 1, "chain") for i in range(4)], anim="tendril", phase=x / 8)
    t3 = part("t3", (0, 6, 0), [box(-1, 0, -1, 2, 6, 2, "hem")], anim="tendril", phase=0.8)
    t2 = part("t2", (0, 5, 0), [box(-2.5, 0, -1.5, 5, 7, 3, "hem")], [t3], anim="tendril", phase=0.4)
    tail = part("tail", (0, 9, 0), [box(-3.5, 0, -2, 7, 7, 4, "hem")], [t2], anim="tendril")
    head = part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "cloak", face=HOODED), box(-3, -9.6, -1, 6, 2, 6, "cloak"), box(-1.5, -9, 4, 3, 4, 3, "cloak")], anim="head")
    body = part("body", (0, 0, 0), [box(-4, 0, -2, 8, 10, 4, "cloak"), box(-5, -0.6, -3, 10, 3, 6, "cloak", 0.1), box(-4.5, 4, -2.5, 9, 1, 5, "chain")], [chain("chain0", -2, 5), chain("chain1", 2.4, 5)])
    arm = part("arm_r", (-5, 2, 0), [box(-2.5, -1, -1.5, 3, 5, 3, "cloak"), box(-3, 4, -2, 4, 5, 4, "hem"), box(-2, 7, -1, 2, 3, 2, "bone"), box(-2.4, 10, -1.4, 1, 3, 1, "bone"), box(-0.6, 10, -1.4, 1, 3, 1, "bone")], anim="arm_r")
    build("shaft_wraith", [part("core", (0, -6, 0), [], [head, body, tail, arm, mirror(arm)], anim="bob")], {"cloak": torn((178, 198, 208), (130, 152, 166), 0), "hem": torn((150, 172, 184), (70, 90, 104)), "chain": riveted((104, 106, 118)), "bone": IVORY}, [(*shine, 255)], {"E": (*shine, 255), "K": (14, 22, 30, 255)}, scale=0.45, shadow=0.3, seed=23)


PULSE = (40, 230, 215, 255)
SCULK = {"sculk": spotted((14, 42, 52), (32, 106, 114), 0.2), "crust": rocky((12, 34, 44), PULSE, 0.6), "bone": solid((206, 214, 198)), "horn": gradient((70, 190, 186), (14, 52, 62)), "maw": solid((4, 12, 16)), "glow": glow(PULSE), "rag": torn((22, 74, 84), (8, 26, 34)), "skull": fur((212, 220, 204), 0.86)}
SKULL = ["........", "........", ".KK..KK.", ".KE..EK.", ".KK..KK.", "...KK...", ".KTKTKT.", "........"]


def sculk_stalker():
    """Acechador de sculk: alto y encorvado, sin ojos, boca vertical, orejas-sensor y brazos hasta el suelo."""
    ear = part("ear_r", (-3, -6, 0), [box(-3, -1, 0, 3, 2, 1, "horn"), box(-6, -5, 0, 4, 6, 1, "horn"), box(-5, -4, -0.3, 2, 4, 1, "glow")], anim="tendril", rot=(0, -20, 0))
    head = part("head", (0, -2, -1), [box(-3, -7, -3, 6, 7, 6, "sculk", face=["......", "......", "..KK..", ".TKKT.", "..KK..", ".TKKT.", "..KK.."]), box(-3.5, -7.6, -2, 7, 3, 6, "crust")], [ear, mirror(ear)], anim="head")
    ribs_ = [box(x, y, -3, 3, 1, 1, "bone") for y in (2, 4, 6, 8) for x in (-3.5, 0.5)]
    body = part("body", (0, -2, 0), [box(-3.5, 0, -2, 7, 9, 4, "sculk"), box(-2, 9, -1.5, 4, 4, 3, "crust"), box(-1, 2, -2.4, 2, 7, 1, "glow"), box(-4.5, -0.6, -2.5, 9, 3, 5, "crust"), *ribs_], shards("horn", (0, 1, 2, 4, -70, 0), (0, 4, 2, 5, -75, 0), (0, 7, 2, 3, -80, 0)))
    arm = part("arm_r", (-5, 0, 0), [box(-2, -1, -1.5, 3, 8, 3, "sculk"), box(-1.5, 7, -1, 2, 7, 2, "crust"), box(-2, 13, -1.5, 3, 2, 3, "sculk"), *[box(x, 15, z, 1, 4, 1, "bone") for x, z in ((-2, -1.5), (0, -1.5), (-1, 0.5))]], anim="arm_r", rot=(0, 0, 4))
    leg = part("leg_r", (-1.9, 11, 0), [box(-1.5, 0, -2, 3, 6, 4, "sculk"), box(-1, 5, 0, 2, 5, 2, "crust"), box(-1.5, 10, -3, 3, 3, 5, "sculk"), *pair(box(-1.5, 12, -4, 1, 1, 1, "bone"))], anim="leg")
    build("sculk_stalker", [head, body, arm, mirror(arm), leg, mirror(leg)], SCULK, [PULSE], {"K": (2, 8, 12, 255), "T": PULSE}, seed=41)


def echo_wraith():
    """Espectro del eco: calavera con cornamenta sensora, alas de jirones, costillas y cola de luz."""
    shine = (150, 255, 250, 255)
    jaw = part("jaw", (0, 0, 0), [box(-2.5, 0, -3.2, 5, 2, 5, "skull", face=["TKTKT", "....."])], anim="jaw")
    horn = part("tendril_r", (-3, -5, 0), [box(-4, -1, -0.5, 4, 1, 1, "horn"), box(-5, -5, -0.5, 1, 5, 1, "horn"), box(-3, -4, -0.5, 1, 3, 1, "horn"), box(-5.5, -7, -1, 2, 2, 2, "glow")], anim="tendril")
    head = part("head", (0, 0, 0), [box(-3, -6, -3, 6, 6, 6, "skull", face=["......", "KK..KK", "KE..EK", "KK..KK", "..KK..", "TKTKTK"]), box(-3.5, -7, -2, 7, 3, 6, "crust")], [jaw, horn, mirror(horn)], anim="head")
    t3 = part("t3", (0, 5, 0), [box(-0.5, 0, -0.5, 1, 6, 1, "glow")], anim="tendril", phase=0.7)
    t2 = part("t2", (0, 5, 0), [box(-1, 0, -1, 2, 5, 2, "crust")], [t3], anim="tendril", phase=0.3)
    tail = part("tail", (0, 7, 0), [box(-1.5, 0, -1.5, 3, 5, 3, "sculk"), box(-3, -1, -2, 6, 6, 4, "rag")], [t2], anim="tendril")
    body = part("body", (0, 0, 0), [box(-1.5, 0, -1, 3, 8, 2, "crust"), *pair(*[box(-3.5, y, -2, 3, 1, 4, "bone") for y in (1, 3, 5)]), box(-1, 2, -1.6, 2, 3, 1, "glow")])
    tip = part("wing_tip_r", (-7, 0, 0), [box(-7, -1, 0, 7, 1, 1, "bone"), box(-7, 0, 0.5, 7, 9, 0, "rag")], anim="wing", rot=(0, 14, 0))
    wing = part("wing_r", (-2, 1, 1), [box(-7, -1, 0, 7, 1, 1, "bone"), box(-7, 0, 0.5, 7, 11, 0, "rag")], [tip], anim="wing", rot=(0, 14, 0))
    build("echo_wraith", [part("core", (0, 4, 0), [], [head, body, tail, wing, mirror(wing)], anim="bob")], SCULK, [PULSE, shine], {"E": shine, "K": (4, 14, 18, 255), "T": (226, 232, 214, 255)}, scale=0.7, shadow=0.4, seed=42)


def sculk_brute(name="sculk_brute", scale=1.1, crown=False):
    """Bruto de sculk: pecho hueco con costillas, catalizadores en la espalda y puños de hueso; la reina, con corona de zarcillos y velo."""
    ear = part("tendril_r", (-3.5, -6, 0), [box(-3, -2, 0, 3, 2, 1, "horn"), box(-5, -7, 0, 3, 6, 1, "horn"), box(-4.4, -6, -0.3, 2, 3, 1, "glow")], anim="tendril")
    queen = shards("horn", (-3, -7, -2, 7, 10, -18), (-1, -7, -3, 9, 12, -5), (1, -7, -3, 9, 12, 5), (3, -7, -2, 7, 10, 18), name="crown") + [part("cape", (0, -4, 3.6), [box(-5, 0, 0, 10, 20, 1, "rag")], anim="cape")] if crown else []
    ribs_ = pair(*[box(-6, y, -5.4, 4, 1, 2, "bone") for y in (1, 4, 7)])
    pod = lambda x, z, s: [box(x, -s - 0.5, z, s + 1, s, s + 1, "crust"), box(x + 0.5, -s - 1, z + 0.5, s, 1, s, "glow")]
    knuckle = [box(-5, 11, -4, 7, 5, 8, "bone"), *[box(x, 14.4, -4.6, 2, 2, 1, "bone") for x in (-5, -2.5, 0)], box(-4.6, -4, -3.6, 6, 3, 7, "crust")]
    brute(name, {**SCULK, "hide": SCULK["sculk"], "cloth": rocky((10, 28, 38), PULSE, 0.62), "fist": rocky((16, 50, 60))}, PULSE[:3], 43, [".......", ".......", "KEEKEEK", "KKKKKKK", ".TKTKT.", ".KKKKK.", ".TKTKT."], flesh=True, scale=scale, shadow=round(scale / 1.1, 2),
          legend={"K": (4, 12, 16, 255), "T": (210, 218, 200, 255)}, head=[box(-4, -7.6, -3, 8, 3, 7, "crust")], kids=[ear, mirror(ear)] + queen, body=[box(-3, 1, -4.4, 6, 8, 1, "maw"), box(-1.5, 3, -4.8, 3, 3, 1, "glow"), *ribs_, *pod(-6, 0, 4), *pod(1, 1, 5), *pod(-2, 2, 3)], arm=knuckle, left=knuckle)


def echo_archer():
    """Arquero del eco: esqueleto con costillar, capucha de sculk, hombreras y carcaj de esquirlas."""
    quiver = part("quiver", (1, 1, 2), [box(-1.5, -2, 0, 3, 10, 3, "maw"), box(-1.5, -2.4, 0, 3, 1, 3, "horn", 0.2), *[box(x, -5, z, 1, 3, 1, "glow") for x, z in ((-1.4, 0.4), (0.3, 1.4))]], rot=(0, 0, 28))
    ribs_ = pair(*[box(-4, y, -2.2, 4, 1, 4, "bone") for y in (1, 3, 5, 7)])
    build("echo_archer", [part("head", (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, "skull", face=SKULL), box(-4.5, -9, -4.5, 9, 4, 9, "sculk"), box(-4.5, -5, 0, 9, 6, 5, "sculk"), box(-2, -8, 4, 4, 4, 3, "crust"), box(-1, -7.6, -5, 2, 2, 1, "glow")], anim="head"),
                          part("body", (0, 0, 0), [box(-1, 0, -1, 2, 12, 2, "bone"), *ribs_, box(-3, 10, -2, 6, 3, 4, "crust"), box(-2.5, 12, -2.4, 5, 5, 1, "rag"), box(-2.5, 2, -1.4, 5, 5, 2, "maw")], [quiver, part("cape", (0, 0, 2.2), [box(-4, 0, 0, 8, 14, 1, "rag")], anim="cape")])]
          + [q for p in (part("arm_r", (-5, 2, 0), [box(-1, -2, -1, 2, 12, 2, "bone"), box(-2.5, -3, -2.5, 4, 4, 5, "sculk"), box(-1.5, 6, -1.5, 3, 3, 3, "crust")], anim="arm_r"), part("leg_r", (-2, 12, 0), [box(-1, 0, -1, 2, 12, 2, "bone"), box(-1.5, 7, -1.5, 3, 3, 3, "crust"), box(-1, 11, -3, 2, 1, 4, "bone")], anim="leg")) for q in (p, mirror(p))],
          SCULK, [PULSE], {"E": PULSE, "K": (24, 34, 32, 255), "T": (240, 240, 226, 255)}, held_items=True, seed=45)


# ------------------------------------------------------------------------------- gigantes

CYCLOPS_VARIANTS = {  # piel, taparrabos, iris
    "overworld": ((150, 118, 88), (100, 70, 40), (60, 120, 50, 255)),
    "nether": ((150, 52, 40), (60, 30, 22), (255, 160, 40, 255)),
    "end": ((214, 208, 160), (110, 70, 130), (200, 120, 255, 255)),
    "void_lands": ((84, 62, 112), (40, 20, 60), (110, 235, 250, 255)),
    "dragon_realm": ((122, 42, 30), (200, 160, 60), (255, 220, 80, 255)),
    "sculk_abyss": ((24, 54, 64), (10, 26, 32), (40, 230, 215, 255)),
}


def cyclops(king=False):
    """Cíclope: gigante de un solo ojo con ceño, barriga, taparrabos, muñequeras y garrote con clavos; una textura por dimensión."""
    face = ["DDDDDDDDD", ".DWWWWWD.", ".WWIIIWW.", ".WIPPPIW.", ".WIPPPIW.", ".WWIIIWW.", "..WWWWW..", ".........", ".MTMMMTM.", "........."]
    horn = part("horn", (0, -10, -1), [box(-1.5, -3, -1.5, 3, 3, 3, "horn"), box(-1, -6, -1, 2, 3, 2, "horn"), box(-0.5, -8, -0.5, 1, 2, 1, "horn")], rot=(-10, 0, 0))
    rim = [box(-5, -12, z, 10, 3, 1, "gold", 0.1) for z in (-5.4, 4)] + pair(box(-5.6, -12, -4.4, 1, 3, 9, "gold")) + [box(x, -14, -5.4, 2, 2, 1, "gold") for x in (-5, -1, 3)] + [box(-1, -11.6, -5.9, 2, 2, 1, "gem")]
    club = [box(-3, 13, -13, 2, 2, 13, "wood"), box(-4.5, 11.5, -24, 5, 5, 12, "wood"), *[box(x, y, z, 1, 1, 1, "horn") for x, y, z in ((-5.4, 13, -22), (0.4, 14, -20), (-3, 10.6, -18), (-2, 16.4, -21), (-5.4, 14, -16))]]
    ear = box(-6, -6, -1, 2, 3, 2, "hide")
    wrist = [box(-4.6, 9, -3.6, 6, 3, 7, "cloth", 0.1)]
    looks = {key: ({"hide": spotted(skin, shade(skin, 0.78), 0.2), "fist": solid(shade(skin, 0.86)), "cloth": torn(shade(cloth_, 1.15), shade(cloth_, 0.6), 2), "horn": IVORY, "wood": bark((104, 72, 44))},
                   {"W": (240, 236, 222, 255), "I": iris, "P": (12, 10, 10, 255), "M": (52, 18, 14, 255), "T": (236, 226, 196, 255), "D": (*shade(skin, 0.62)[:3], 255)}) for key, (skin, cloth_, iris) in CYCLOPS_VARIANTS.items()}
    mats, legend = looks["overworld"]
    if king:
        mats = {**mats, "cloth": gradient((140, 50, 176), (70, 20, 96), (235, 185, 50, 255)), "gold": riveted((240, 190, 56)), "gem": crystal((255, 150, 160), (180, 20, 50))}
    brute("cyclops_king" if king else "cyclops", mats, (0, 0, 0), 49 if king else 48, face, legend=legend, flesh=True, glows=False, skull=(9, 10, 9), scale=2.2 if king else 1.25, shadow=2.0 if king else 1.0, head=[ear, mirror_box(ear), box(-1, -4, -5.6, 2, 2, 1, "hide"), *(rim if king else [])], kids=[horn],
          body=[box(-6, 9, -5, 12, 5, 9, "hide"), box(-6.5, 12, -5.5, 13, 5, 10, "cloth"), box(-5, -0.5, -4.6, 3, 13, 9, "cloth")] + ([box(-7.5, -1.5, -4.5, 15, 3, 9, "gold")] if king else []), arm=club + wrist, left=wrist, variants=None if king else looks)


def minotaur(name="minotaur", scale=1.3, crown=False, seed=309):
    """Minotauro: testuz de toro con anilla, crines, cuernos anchos, faldón, pezuñas y hacha de dos filos (el rey, con corona y hombreras)."""
    horn = part("horn_r", (-3.5, -6, -1), [box(-4, -1, -1, 4, 2, 2, "horn"), box(-5, -4, -1, 2, 4, 2, "horn"), box(-5, -6, -0.5, 1, 2, 1, "horn")], rot=(0, 10, 6))
    muzzle = [box(-2.5, -4, -8, 5, 4, 4, "nose", face=[".....", "N...N", ".....", "....."]), box(-1, -1.4, -8.7, 2, 2, 1, "gold")]
    axe = [box(-2.4, 13, -16, 1, 1, 26, "wood"), *[box(-2.9, 13 + dy, -15, 2, 4, 6, "steel") for dy in (1, -4)], *[box(-2.4, 13 + dy, -16.4, 1, 6, 9, "edge") for dy in (4, -9)]]
    regal = [box(-4, -9, -4.5, 8, 2, 8, "gold", 0.2), *[box(x, -11, -4.7, 1, 2, 1, "gold") for x in (-4, -0.5, 3)]] if crown else []
    pads = [box(-5, -5, -4, 7, 3, 8, "gold"), box(-4, -7, -1, 2, 2, 2, "horn")] if crown else [box(-4.5, -4, -3.5, 6, 3, 7, "mane")]
    brute(name, {"hide": fur((132, 84, 48), 0.7), "mane": fur((74, 44, 28), 0.6), "fist": solid((52, 40, 36)), "nose": fur((188, 144, 112), 0.88), "cloth": torn((120, 40, 40) if not crown else (110, 34, 140), (60, 20, 24) if not crown else (56, 16, 80), 3), "horn": IVORY, "wood": bark((104, 72, 44)), "steel": STEEL, "edge": gradient((226, 230, 240), (150, 156, 170)), "gold": riveted((236, 190, 62))},
          (255, 70, 40), seed, ["MMMMMMM", "MMMMMMM", "KEE.EEK", ".......", ".......", ".......", "......."], legend={"K": (40, 24, 18, 255), "M": (74, 44, 28, 255), "N": (50, 28, 24, 255)}, flesh=True, glows=False, scale=scale, shadow=0.9, head=[*muzzle, box(-4, -8, -2, 8, 7, 6, "mane", 0.1), *regal], kids=[horn, mirror(horn)] + ears(3.6, -4, 0, 2, 3, "hide", "nose", 80),
          body=[box(-6, -1, -4.5, 12, 4, 9, "mane"), box(-5.5, 11, -4, 11, 6, 8, "cloth"), box(-5.5, 10, -4, 11, 2, 8, "gold" if crown else "mane", 0.1), box(-1.5, 9.6, -4.8, 3, 3, 1, "gold")], sides=[part("tail", (0, 12, 4), [box(-0.5, 0, 0, 1, 9, 1, "hide"), box(-1, 8, -0.5, 2, 3, 2, "mane")], anim="tail", rot=(20, 0, 0))], arm=axe + pads, left=pads)


def giants():
    # Guardián de los cerezos: raíces, corteza, farolillos y copa en flor
    shine = (255, 120, 200)
    crown = part("crown", (0, -7, 1), [box(-7, -5, -7, 14, 5, 14, "bloom"), box(-5, -9, -5, 10, 4, 10, "bloom"), box(-9, -3, -4, 3, 4, 7, "bloom"), box(6, -4, -2, 4, 4, 6, "bloom")])
    lantern = [box(-2, 16, -1, 1, 3, 1, "bark"), box(-3.5, 19, -2.5, 4, 5, 4, "lamp"), box(-3.5, 18.6, -2.5, 4, 1, 4, "bark", 0.2)]
    brute("cherry_guardian", {"hide": bark((122, 72, 66)), "fist": bark((92, 52, 48)), "cloth": leafy((244, 168, 196), (255, 240, 246)), "bark": bark((84, 46, 42)), "bloom": leafy((248, 178, 206), (255, 244, 250)), "wood": planking((206, 136, 120)), "lamp": glow((255, 190, 150)), "glow": glow(shine)}, shine, 111,
          ["KKKKKKK", "KKK.KKK", "KEE.EEK", ".KK.KK.", ".......", "..KKK..", "......."], legend={"K": (52, 26, 26, 255)}, flesh=True, scale=1.4, shadow=1.0, head=[box(-1, -4, -5.4, 2, 5, 2, "bark"), *pair(box(-4.6, -5, -1, 1, 6, 2, "bark"))], kids=[crown],
          body=[box(-5, 0, -4.8, 10, 8, 1, "wood"), box(-1.5, 2, -5.4, 3, 3, 1, "glow"), box(-6, 10, -4, 12, 4, 8, "cloth"), box(-7, -2, -1, 4, 3, 5, "cloth"), box(3, -2.6, -2, 5, 3, 6, "cloth")], arm=[box(-5, -4, -3, 5, 3, 6, "cloth"), box(-5.4, 5, -1, 1, 6, 1, "bark")] + lantern, left=[box(-5, -4, -3, 5, 3, 6, "cloth"), box(-5.4, 3, 0, 1, 8, 1, "bark")])
    # Guardián del eco: coloso de pizarra con un corazón que late
    shine = (110, 255, 250)
    ear = part("tendril_r", (-3.5, -6, 1), [box(-3, -3, 0, 3, 3, 1, "horn"), box(-5, -9, 0, 3, 7, 1, "horn"), box(-4.4, -8, -0.3, 2, 4, 1, "glow")], anim="tendril")
    brute("echo_guardian", {"hide": rocky((38, 58, 72), shine, 0.64), "band": SCULK["sculk"], "horn": SCULK["horn"], "gem": crystal((190, 255, 252), (20, 120, 140)), "glow": glow(shine), "steel": riveted((70, 100, 116))}, shine, 93, head=[box(-4, -8, -4.4, 8, 3, 8, "steel"), box(-3, -2, -5, 6, 2, 1, "band")], kids=[ear, mirror(ear)], scale=1.45, shadow=0.9,
          body=[box(-7.5, -1, -4.5, 15, 3, 9, "steel"), box(-3.5, 2, -5, 7, 7, 1, "band"), box(-2.5, 3, -5.6, 5, 5, 1, "glow")], sides=shards("gem", (-5, -1, 3, 8, -25, -22, 3), (0, -1, 4, 10, -30, 0, 3), (5, -1, 3, 8, -25, 22, 3)), arm=[box(-5.5, -4.6, -4, 7, 3, 8, "steel"), box(-6, 10, -4, 8, 1, 8, "glow", -0.1), *[box(x, 14.6, -3, 2, 2, 6, "gem") for x in (-5.5, -3, -0.5)]])


# ------------------------------------------------------------------------------- gente

def dwarf_smith():
    """Enano herrero: cejas pobladas, barba en trenzas, delantal con herramientas, guantes y martillo."""
    head = part("head", (0, 6, 0), [box(-4, -6, -4, 8, 6, 8, "skin", face=["........", "BBB..BBB", ".WE..EW.", "........", "........", "........"]), box(-4.5, -2, -5, 9, 5, 3, "beard"), box(-3.5, 3, -5, 7, 3, 2, "beard"), *pair(box(-3, 6, -4.8, 2, 2, 2, "beard"), box(-3, 7.6, -4.8, 2, 1, 2, "gold", 0.1), box(-5, -4, -1, 1, 3, 2, "skin")),
                                     box(-1.5, -3.6, -6, 3, 3, 2, "skin"), box(-4.5, -7, -4.5, 9, 2, 9, "hat"), box(-3.5, -9, -3.5, 7, 2, 7, "hat"), box(-4, -7.4, -5.4, 8, 2, 1, "gold")], anim="head")
    body = part("body", (0, 6, 0), [box(-4.5, 0, -3, 9, 9, 6, "shirt"), box(-4, 1, -3.6, 8, 11, 1, "apron"), box(-4.5, 6.4, -3, 9, 2, 6, "belt", 0.2), box(-1.5, 6, -4.2, 3, 3, 1, "gold"), box(-4.6, 7, -3.8, 1, 4, 1, "iron"), box(3, 7, -3.8, 2, 3, 1, "wood")])
    limb = [box(-2.5, -1.5, -2, 4, 5, 4, "shirt"), box(-2, 3, -1.5, 3, 3, 3, "skin"), box(-2.5, 5, -2, 4, 3, 4, "belt")]
    hammer = [box(-1.5, 7, -10, 2, 2, 12, "wood"), box(-3.5, 5, -13, 6, 6, 4, "iron"), box(-3.5, 5.5, -13.6, 6, 5, 1, "gold", -0.2)]
    arm = lambda more: part("arm_r", (-5.5, 8, 0), limb + more, anim="arm_r")
    leg = part("leg_r", (-2.2, 15, 0), [box(-2, 0, -2, 4, 5, 4, "pants"), box(-2, 5, -2, 4, 4, 4, "boot", 0.2), box(-2, 7, -3.4, 4, 2, 2, "boot", 0.2)], anim="leg")
    build("dwarf_smith", [head, body, arm(hammer), mirror(arm([])), leg, mirror(leg)], {"skin": fur((228, 176, 138), 0.92), "beard": fur((196, 104, 44), 0.66), "hat": riveted((120, 84, 52)), "gold": riveted((232, 182, 64)), "shirt": cloth((74, 100, 148)), "apron": solid((134, 86, 50)), "belt": solid((70, 44, 30)), "wood": bark((124, 86, 50)), "iron": STEEL,
          "pants": cloth((84, 70, 58)), "boot": solid((58, 40, 30))}, legend={"E": (40, 60, 110, 255), "W": (244, 242, 236, 255), "B": (150, 76, 34, 255)}, shadow=0.5, seed=86)


def piglin_king():
    """Rey Piglin: barriga, hocico con anilla, orejas caídas, corona alta con rubíes, collar de monedas y manto de piel."""
    ruby = (255, 60, 60, 255)
    ear = part("ear_r", (-5, -6, 0), [box(-1, 0, -2, 1, 6, 4, "skin"), box(-1.6, 3, -1, 1, 2, 2, "gold")], rot=(0, 0, 30))
    crown = [box(-5, -10, -4.5, 10, 3, 9, "gold", 0.1), *[box(x, -13 if i % 2 else -12, z, 1, 3 if i % 2 else 2, 1, "gold") for i, (x, z) in enumerate(((-5, -4.5), (-0.5, -4.5), (4, -4.5), (4, 0), (4, 3.5), (-0.5, 3.5), (-5, 3.5), (-5, 0)))], box(-1, -10, -5.2, 2, 2, 1, "gem"), *pair(box(-4, -9.6, -5, 1, 1, 1, "gem"))]
    head = part("head", (0, 0, 0), [box(-5, -8, -4, 10, 8, 8, "skin", face=["..........", ".DDD..DDD.", ".WE....EW.", "..........", "..........", "..........", "..........", ".........."]), box(-2.5, -4, -6, 5, 4, 2, "snout", face=[".....", ".N.N.", ".....", "....."]), box(-0.5, -1, -6.6, 1, 2, 1, "gold"), *pair(box(-3.5, -3, -5.4, 1, 4, 1, "tusk")), box(-4, -0.6, -3.6, 8, 2, 6, "skin")], [ear, mirror(ear)], anim="head")
    head["boxes"] += crown
    body = part("body", (0, 0, 0), [box(-5, 0, -3, 10, 12, 6, "mail"), box(-4.5, 5, -4, 9, 6, 2, "skin"), box(-6, -1, -3.5, 12, 3, 7, "fur"), box(-5.2, 10, -3.6, 10, 2, 7, "leather", 0.1), box(-1.5, 9.4, -4.4, 3, 3, 1, "gold"), *[box(x, 2 + (abs(x + 0.5) < 2) * 1, -4.2, 1, 1, 1, "gold") for x in (-3.5, -1.5, 0.5, 2.5)], box(-3.5, 12, -3.2, 7, 6, 1, "cape")])
    cape = part("cape", (0, 0, 3.4), [box(-6, 0, 0, 12, 21, 1, "cape"), box(-6, 19, -0.3, 12, 3, 2, "fur")], anim="cape")
    arm = part("arm_r", (-6, 2, 0), [box(-3, -2, -2, 4, 12, 4, "skin"), box(-4.5, -3, -3, 6, 4, 6, "gold"), box(-3.5, 5, -2.5, 5, 3, 5, "gold"), box(-4, -5, -1, 2, 2, 2, "tusk")], anim="arm_r")
    leg = part("leg_r", (-2.4, 12, 0), [box(-2, 0, -2, 4, 8, 4, "leather"), box(-2, 6, -2, 4, 6, 4, "gold", 0.2), box(-2, 10, -3.4, 4, 2, 2, "gold", 0.1)], anim="leg")
    build("piglin_king", [head, body, cape, arm, mirror(arm), leg, mirror(leg)], {"skin": fur((236, 160, 148), 0.88), "snout": solid((222, 128, 126)), "tusk": IVORY, "gold": riveted((248, 204, 66)), "gem": glow(ruby), "mail": plates((232, 180, 56), 3, 3), "leather": solid((104, 66, 40)), "fur": fleece((238, 230, 214)), "cape": gradient((176, 26, 40), (84, 10, 22), (245, 205, 60, 255))},
          [ruby], {"E": (30, 16, 10, 255), "W": (250, 246, 236, 255), "D": (190, 112, 104, 255), "N": (110, 44, 46, 255)}, scale=1.6, shadow=1.0, held_items=True, seed=80)


def bandit(name="bandit", chief=False):
    """Bandido: capucha con pico, pañuelo, bandolera con dagas y capa rota. El jefe: tricornio con pluma, abrigo de piel y parche."""
    red = (166, 36, 36)
    hat = [box(-6.5, -9, -5, 13, 1, 11, "leather"), box(-4, -12, -4, 8, 3, 8, "leather"), box(-4.5, -9.8, -4.5, 9, 1, 9, "gold"), *pair(box(-7, -11, -5, 1, 3, 10, "leather")), box(-4, -12, -5.6, 8, 4, 1, "leather"), box(4, -16, 0, 1, 6, 3, "feather")] if chief else \
          [box(-4.5, -9, -4.5, 9, 4, 9, "hood"), box(-4.5, -5, -1, 9, 6, 6, "hood"), box(-2, -8.6, 4, 4, 4, 3, "hood"), box(-3, -10, -2, 6, 1, 6, "hood")]
    scarf = [box(-4.5, -4, -4.6, 9, 4, 9, "scarf", 0.05), box(-3, 0, -5, 6, 2, 2, "scarf"), box(1, -2, 4, 2, 6, 1, "scarf")]
    knives = [box(-3 + i * 2, 2 + i * 1.6, -3.2, 1, 3, 1, "steel") for i in range(3)]
    belt = [box(-4, 9, -2, 8, 2, 4, "leather", 0.25), box(-1, 8.8, -2.8, 2, 2, 1, "gold"), box(2.6, 9.6, -3, 2, 3, 2, "leather"), *knives]
    strap = part("strap", (0, 5, -2.3), [box(-1, -7, -0.4, 2, 14, 1, "leather")], rot=(0, 0, -36))
    coat = [box(-5.5, -1, -3.4, 11, 4, 7, "pelt"), box(-4.5, 10, -2.6, 9, 7, 5, "shirt")] if chief else [box(-5, -0.6, -2.8, 10, 2, 6, "hood", 0.1)]
    cape = part("cape", (0, 0, 2.6), [box(-5, 0, 0, 10, 18 if chief else 14, 1, "cape")], anim="cape")
    pad = [box(-4, -3, -3, 5, 3, 6, "gold" if chief else "leather")]
    person(name, {"skin": fur((206, 154, 116), 0.9), "hood": cloth((86, 62, 46)), "shirt": cloth((112, 40, 40) if chief else (126, 96, 62)), "sleeve": cloth((96, 34, 36) if chief else (142, 110, 74)), "pants": cloth((74, 62, 52), 0.85, 4), "boot": solid((56, 38, 26)), "cuff": riveted((214, 162, 50)) if chief else solid((74, 50, 32)), "leather": solid((78, 52, 34)),
                  "scarf": plaid_shirt(red, shade(red, 0.8)), "steel": STEEL, "gold": riveted((224, 172, 52)), "pelt": fur((120, 96, 78), 0.6), "cape": fur((92, 74, 62), 0.62) if chief else torn((104, 38, 36), (60, 22, 24), 5), "feather": gradient((230, 60, 50), (120, 20, 30))}, {"E": (30, 22, 20, 255), "W": (240, 236, 226, 255), "B": (74, 48, 34, 255), "K": (30, 24, 24, 255)}, 101 + chief,
           ["........", "........", ".BB..BB.", ".WE..KKK" if chief else ".WE..EW.", "......KK" if chief else "........", "........", "........", "........"], hat + scarf, body=belt + coat, sides=[strap, cape], right=pad, left=pad, held=True, scale=1.15 if chief else 1.0)


def goblin_trader(name, skin, coat, pack_, seed):
    """Comerciante goblin: orejotas con aro, nariz ganchuda, gorro caído, chaleco y una mochila con farol, cazo y pergaminos."""
    ear = part("ear_r", (-4, -4, 0), [box(-5, -2, -0.5, 5, 3, 1, "skin"), box(-7, -2, -0.5, 2, 2, 1, "skin"), box(-5, 1, -0.4, 1, 2, 1, "gold")], rot=(0, 16, 14))
    cap = part("cap_tip", (0, -10, 3), [box(-1.5, -1, 0, 3, 3, 4, "hat"), box(-1, 0, 4, 2, 3, 2, "hat"), box(-1, 3, 4, 2, 2, 2, "gold")], anim="tail", rot=(-20, 0, 0))
    head = part("head", (0, 5, 0), [box(-4, -8, -4, 8, 8, 8, "skin", face=["........", "........", "BBB..BBB", ".WE..EW.", "........", "........", ".MTMMTM.", "........"]), box(-1, -4.6, -6, 2, 3, 2, "skin"), box(-1, -3, -7, 2, 2, 1, "skin"), box(-4.5, -9, -4.5, 9, 3, 9, "hat"), box(-3, -11, -2, 6, 2, 6, "hat"), box(-4.6, -6.6, -4.6, 9, 1, 9, "gold")], [ear, mirror(ear), cap], anim="head")
    lamp = (255, 206, 100)
    bag = part("pack", (0, 0, 2), [box(-4.5, -1, 0, 9, 10, 5, "pack"), box(-4, -3, 0.5, 8, 2, 4, "pack"), box(-3, 3, 4.6, 6, 5, 1, "belt"), *[box(x, -8, z, 2, 6, 2, "page") for x, z in ((-3.6, 1), (-1, 2.4))], box(5, 1, 1, 2, 1, 2, "belt"), box(4.6, 2, 0.6, 3, 4, 3, "lamp"), box(-6.4, 0, 2, 2, 6, 1, "iron"), box(-7, 5, 1, 3, 3, 3, "iron"), box(1.6, -6, 1, 3, 3, 3, "gold")])
    body = part("body", (0, 5, 0), [box(-4, 0, -2, 8, 9, 4, "shirt"), *pair(box(-4.4, 0, -2.6, 3, 8, 5, "coat")), box(-4, 6.4, -2.4, 8, 2, 5, "belt", 0.2), box(-1, 6.2, -3.4, 2, 2, 1, "gold"), box(1.6, 7, -3.6, 2, 3, 2, "belt")], [bag])
    arm = part("arm_r", (-5, 7, 0), [box(-2, -2, -1.5, 3, 5, 3, "coat", 0.2), box(-2, 3, -1.5, 3, 5, 3, "skin"), *[box(x, 8, -1.4, 1, 1, 1, "skin") for x in (-2, 0)], box(-2, 5, -1.5, 3, 1, 3, "gold", 0.2)], anim="arm_r")
    leg = part("leg_r", (-2, 14, 0), [box(-1.5, 0, -1.5, 3, 6, 3, "pants"), box(-1.5, 6, -1.5, 3, 4, 3, "belt", 0.2), box(-1.5, 8, -4, 3, 2, 3, "belt"), box(-1, 7, -5, 2, 2, 1, "belt")], anim="leg")
    build(name, [head, body, arm, mirror(arm), leg, mirror(leg)], {"skin": spotted(skin, shade(skin, 0.82), 0.15), "coat": cloth(coat), "shirt": cloth((206, 186, 150)), "hat": cloth(shade(coat, 0.8)), "pants": plaid_shirt(shade(coat, 0.62), shade(coat, 0.5)), "belt": solid((96, 62, 40)), "pack": wicker(pack_), "gold": riveted((234, 184, 62)), "iron": STEEL, "page": solid((232, 218, 184)), "lamp": glow(lamp)}, [(*lamp, 255)],
          {"E": (250, 210, 60, 255), "W": (40, 26, 20, 255), "B": shade((*skin, 255), 0.6), "M": (50, 26, 22, 255), "T": (240, 232, 200, 255)}, scale=0.8, shadow=0.4, seed=seed)


def bog_lurker():
    """Acechador del pantano: jorobado, algas colgando, nenúfar con flor en la cabeza y manos de garfio."""
    shine = (200, 255, 80)
    weed = lambda n, x, y, z, h: part(n, (x, y, z), [box(-0.5, 0, -0.5, 1, h, 1, "weed")], anim="tendril", phase=x / 6)
    head = part("head", (0, 1, -4), [box(-4, -7, -4, 8, 7, 8, "skin", face=["........", "KKK..KKK", "KEE..EEK", "........", ".KTKKTK.", ".KKKKKK.", "........"]), box(-6, -8, -6, 12, 1, 12, "pad"), box(-1, -10, 0, 4, 2, 4, "bloom"), box(0, -11, 1, 2, 1, 2, "yellow"), box(-5, -9, -4, 1, 1, 1, "yellow")], [weed(f"weed{i}", x, -7, z, h) for i, (x, z, h) in enumerate(((-5, -5, 5), (5, -4, 7), (-5, 3, 6), (4.6, 4, 4)))], anim="head")
    body = part("body", (0, 0, 0), [box(-5, 0, -3, 10, 12, 6, "moss"), box(-4.5, -3, 0, 9, 7, 6, "moss"), box(-3, 2, -3.6, 6, 7, 1, "skin"), box(-5, 10, -3.6, 10, 5, 7, "rag"), box(-3, -4, 3, 3, 2, 3, "cap"), box(1, 0, 5.6, 3, 2, 2, "cap")], [weed("weed4", -3, 4, -4, 6), weed("weed5", 2.6, 6, -4, 5)], rot=(12, 0, 0))
    arm = part("arm_r", (-6, 2, -1), [box(-3, -2, -2, 4, 9, 4, "moss"), box(-2.5, 7, -1.5, 3, 6, 3, "skin"), box(-3, 12, -2, 4, 3, 4, "skin"), *[box(x, 15, -2, 1, 3, 1, "claw") for x in (-3, -1.4, 0.2)]], [weed("weed", -1, 5, 2, 6)], anim="arm_r", rot=(-8, 0, 3))
    leg = part("leg_r", (-2.6, 12, 0), [box(-2, 0, -2, 4, 8, 4, "moss"), box(-2, 8, -2, 4, 4, 4, "skin", 0.1), box(-2.5, 11, -4.4, 5, 1, 4, "skin")], anim="leg")
    build("bog_lurker", [head, body, arm, mirror(arm), leg, mirror(leg)], {"skin": spotted((100, 126, 70), (62, 88, 46), 0.25), "moss": leafy((74, 104, 46), (150, 170, 70)), "pad": spotted((78, 156, 56), (50, 116, 42), 0.25), "bloom": gradient((255, 236, 246), (240, 150, 190)), "yellow": solid((250, 210, 70)), "weed": leafy((52, 90, 40)), "rag": torn((86, 74, 50), (46, 42, 30), 4), "cap": spotted((170, 110, 70), (230, 200, 150), 0.2), "claw": IVORY},
          [(*shine, 255)], {"E": (*shine, 255), "K": (24, 34, 16, 255), "T": (220, 220, 170, 255)}, shadow=0.6, seed=103)


# ------------------------------------------------------------------------------- magos y reinas

def casters():
    # Espectro helado
    ice = (120, 240, 255, 255)
    frost = {"gem": crystal((240, 252, 255), (90, 170, 230)), "glow": glow(ice)}
    halo = part("shards", (0, 6, 0), [], [part(f"ice{i}", (9 * math.cos(a), (0, 3, -2, 4)[i], 9 * math.sin(a)), [box(-1, -3, -1, 2, 6, 2, "gem")], rot=(10, 0, 14)) for i, a in enumerate((0.2, 1.8, 3.4, 5))], anim="spin")
    mage("frost_wraith", {**frost, "skin": solid((176, 206, 230)), "robe": torn((116, 158, 208), (76, 112, 170), 0), "hem": torn((86, 126, 184), (24, 42, 92), 6), "mantle": fleece((236, 246, 252)), "panel": gradient((200, 232, 250), (70, 120, 190)), "trim": riveted((170, 210, 236)), "hood": torn((78, 116, 172), (54, 84, 136), 0), "cape": torn((70, 104, 162), (20, 34, 78), 7)}, {"E": ice, "K": (12, 24, 48, 255)}, 104, HOODED, [ice],
         head=[box(-4.5, -9, -4.5, 9, 3, 9, "hood"), box(-4.5, -6, -2, 9, 7, 7, "hood"), box(-2, -8, 4, 4, 4, 3, "hood")], kids=shards("gem", (-3, -8, -3, 4, 8, -16), (-1, -8, -4, 6, 10, -4), (1.4, -8, -4, 5, 10, 6), (3.4, -8, -2, 4, 6, 18), name="crown"), extra=[halo])
    # Reina de Escarcha y Reina de las Nieves: tocado de hielo, melena, vestido con vuelo y bastón
    def queen(name, skin, dress, dark, seed, scale, hair, staff, wings):
        lady = ["HHHHHHHH", "HH....HH", "H.B..B.H", "..E..E..", "..E..E..", "........", "...MM...", "........"]
        rod = [box(-1.5, -6, -3.5, 1, 30, 1, "trim"), box(-2.5, -11, -4.5, 3, 5, 3, "gem"), box(-4, -8, -3.5, 6, 1, 1, "trim")] if staff else []
        ice_wing = part("ice_r", (-2, 3, 3.6), [box(-12, -8, 0, 10, 3, 1, "gem"), box(-10, -4, 0, 8, 2, 1, "gem"), box(-7, -1, 0, 5, 2, 1, "gem")], anim="wing", rot=(0, 20, 0)) if wings else None
        mage(name, {**frost, "skin": fur(skin, 0.94), "robe": cloth(dress), "hem": gradient(dress, dark, (236, 248, 255, 255)), "mantle": fleece((240, 248, 254)), "panel": gradient((226, 244, 255), (120, 180, 236)), "trim": riveted((206, 230, 246)), "hair": fur(hair, 0.8), "cape": gradient(shade(dress, 0.9), dark, (206, 236, 255, 255))},
             {"E": ice, "H": (*hair, 255), "B": (*shade(hair, 0.7)[:3], 255), "M": (120, 130, 190, 255)}, seed, lady, [ice], head=[box(-4.5, -9, -4.5, 9, 2, 9, "hair"), box(-4.5, -6, 0, 9, 12, 5, "hair"), *pair(box(-5, -6, -3.4, 1, 10, 3, "hair")), box(-5, -9.6, -5, 10, 2, 2, "trim"), box(-1, -10, -5.4, 2, 3, 1, "glow")],
             kids=shards("gem", (-3.6, -9, -3, 5, 6, -26), (-2, -9, -4, 8, 8, -12), (0, -9, -4, 11, 10, 0, 2), (2, -9, -4, 8, 8, 12), (3.6, -9, -3, 5, 6, 26), name="crown"), right=rod, scale=scale, sides=[ice_wing, mirror(ice_wing)] if wings else [], extra=[halo] if not staff else [])
    queen("frost_queen", (206, 226, 246), (84, 134, 212), (28, 50, 120), 112, 1.3, (232, 244, 255), False, True)
    queen("snow_queen", (240, 232, 236), (170, 212, 244), (96, 150, 206), 310, 1.25, (250, 236, 190), True, False)
    # Liche del ocaso: calavera coronada, túnica morada raída, hombreras de hueso y bastón
    ember = (250, 160, 90, 255)
    staff = [box(-1.5, -6, -3.5, 1, 30, 1, "wood"), box(-2.5, -10, -4.5, 3, 4, 3, "glow"), box(-4, -9, -3.5, 1, 5, 1, "bone"), box(1, -9, -3.5, 1, 5, 1, "bone")]
    mage("dusk_lich", {"skin": fur((222, 212, 190), 0.88), "robe": cloth((82, 44, 122)), "hem": torn((72, 38, 108), (30, 14, 50), 5), "mantle": gradient((120, 66, 168), (70, 34, 104), (214, 170, 66, 255)), "panel": gradient((214, 170, 66), (120, 80, 30)), "trim": riveted((214, 170, 66)), "cape": torn((62, 30, 96), (22, 8, 38), 6), "bone": IVORY, "wood": bark((92, 66, 48)), "glow": glow(ember)},
         {"E": ember, "K": (40, 26, 34, 255), "T": (244, 236, 214, 255)}, 306, SKULL, [ember], head=[box(-4.5, -9, -4.5, 9, 2, 9, "trim"), *[box(x, -12 if x == -0.5 else -11, -4.5, 1, 3 if x == -0.5 else 2, 1, "trim") for x in (-4.5, -0.5, 3.5)], *pair(box(-4.5, -11, 3.5, 1, 2, 1, "trim")), box(-1, -9.4, -5, 2, 2, 1, "glow")],
         body=pair(box(-7.5, -2, -3, 4, 3, 6, "bone"), box(-8, -4, -1, 2, 3, 2, "bone")), right=staff, scale=1.3)
    # Rey liche: calavera con corona de hielo, hombreras de cráneo, túnica negra raída y báculo de alma
    soul = (120, 240, 255, 255)
    rod = [box(-1.5, -8, -3.5, 1, 32, 1, "wood"), box(-2.5, -13, -4.5, 3, 4, 3, "glow"), box(-3, -9, -5, 4, 1, 4, "trim"), *[box(x, -13, z, 1, 5, 1, "bone") for x, z in ((-3.4, -5.2), (0.4, -5.2), (-3.4, -1.8), (0.4, -1.8))]]
    mage("lich_king", {"skin": fur((214, 210, 192), 0.86), "robe": cloth((44, 58, 76)), "hem": torn((38, 52, 70), (10, 18, 28), 6), "mantle": fur((96, 104, 124), 0.6), "panel": gradient((86, 150, 170), (22, 50, 66)), "trim": riveted((168, 160, 186)), "hood": torn((34, 46, 62), (22, 32, 46), 0), "cape": torn((30, 44, 62), (8, 60, 74), 7),
                      "bone": IVORY, "wood": bark((78, 66, 84)), "glow": glow(soul), "gem": crystal((230, 253, 255), (60, 170, 210))}, {"E": soul, "K": (18, 26, 34, 255), "T": (236, 232, 214, 255)}, 210, SKULL, [soul],
         head=[box(-4.5, -9, -4.5, 9, 3, 9, "trim"), box(-4.5, -6, 0, 9, 8, 5, "hood"), box(-1, -8.6, -5, 2, 2, 1, "glow")], kids=shards("gem", (-4, -9, -4, 4, 4, -10), (0, -9, -4, 6, 4, 0, 2), (4, -9, -4, 4, 4, 10), (4, -9, 4, 4, -4, 10), (-4, -9, 4, 4, -4, -10), (0, -9, 4, 5, -4, 0), name="crown"),
         body=[*pair(box(-8, -3, -3, 5, 4, 5, "bone"), box(-7.4, -1.6, -3.4, 1, 1, 1, "glow"), box(-5.4, -1.6, -3.4, 1, 1, 1, "glow"))], right=rod, scale=1.3)


# ------------------------------------------------------------------------------- caballeros

def knights():
    slit = ["........", "........", "........", "........", "KEEKKEEK", "KKKKKKKK", "..KKKK..", "........"]
    horn = lambda x, r: part("horn_r", (-x, -7, 0), [box(-1, -3, -1, 2, 4, 2, "horn"), box(-1, -6, -0.5, 1, 3, 1, "horn"), box(-0.5, -8, -0.5, 1, 2, 1, "horn")], rot=(-20, 0, -r))
    crest = [box(-0.5, -11, -5, 1, 3, 9, "trim"), box(-0.5, -9, 3, 1, 5, 3, "trim")]
    base = {"horn": crystal((86, 74, 84), (26, 18, 26))}
    h = horn(3.4, 32)
    knight("dragon_knight", {**base, "metal": scales((58, 30, 90), (28, 12, 48)), "plate": riveted((82, 48, 124)), "trim": riveted((206, 164, 70)), "gem": glow(VOID_GLOW), "cape": gradient((164, 28, 44), (60, 8, 22), (206, 164, 70, 255))}, {"E": VOID_GLOW, "K": SHADOW}, 11, slit, [VOID_GLOW], head=crest, kids=[h, mirror(h)], sides=shards("trim", (0, 2, 3, 3, -60, 0), (0, 5, 3, 3, -60, 0)))
    gold = (255, 200, 60, 255)
    points = [box(x, -12 - (x == -0.5) * 2, z, 1, 3 + (x == -0.5) * 2, 1, "trim") for x, z in ((-4.6, -4.6), (-0.5, -4.6), (3.6, -4.6), (-4.6, 3.6), (3.6, 3.6), (-0.5, 3.6))]
    knight("castle_emperor", {**base, "metal": plates((52, 42, 34), 4, 3), "plate": riveted((72, 60, 52)), "trim": riveted((246, 196, 60)), "gem": crystal((255, 130, 140), (170, 14, 40)), "fur": fleece((240, 236, 226)), "cape": gradient((186, 26, 40), (84, 8, 24), (246, 196, 60, 255))}, {"E": gold, "K": SHADOW}, 71, slit, [gold], head=[box(-4.6, -10, -4.6, 9, 2, 9, "trim", 0.1), *points, box(-1, -11, -5.2, 2, 3, 1, "gem")], body=[box(-5.5, -1.4, -3.6, 11, 3, 7, "fur"), box(-3, 6, -3.4, 6, 1, 1, "trim")])
    ember = (255, 140, 50, 255)
    h2 = horn(3, 50)
    tail = part("tail", (0, 11, 2.4), [box(-1.5, -1.5, 0, 3, 3, 7, "metal")], [part("tail_tip", (0, 0, 7), [box(-1, -1, 0, 2, 2, 6, "metal"), box(-1.5, -0.5, 5, 3, 1, 3, "trim")], anim="tail", phase=0.4)], anim="tail", rot=(-35, 0, 0))
    spear = [box(-1.5, 8.6, -22, 1, 1, 34, "wood"), box(-2, 8, -27, 2, 2, 6, "edge"), box(-3, 8.6, -22, 4, 1, 1, "trim"), box(-1.4, 9.6, -20, 1, 6, 5, "cape")]
    knight("scale_herald", {"horn": IVORY, "metal": scales((150, 50, 36), (80, 20, 16)), "plate": riveted((176, 66, 44)), "trim": riveted((236, 184, 66)), "gem": glow(ember), "wood": bark((96, 66, 42)), "edge": gradient((255, 236, 170), (220, 130, 50)), "cape": gradient((150, 24, 34), (70, 8, 16), (236, 184, 66, 255))}, {"E": ember, "K": SHADOW}, 92, slit, [ember],
           head=[box(-2, -3, -7.4, 4, 3, 3, "plate"), box(-0.5, -11, -4, 1, 3, 8, "trim")], kids=[h2, mirror(h2)], sides=[tail], right=spear, scale=1.35)


def forge_lord():
    """Señor de la Forja: autómata enano con caldera en el pecho, chimeneas que brillan, barba de cadenas y martillo de yunque."""
    fire = (255, 150, 50, 255)
    chains = [box(x, 4 + i % 2, -6.4, 1, 4, 1, "steel") for i, x in enumerate((-3.6, -1.6, 0.6, 2.6))]
    head = part("head", (0, 0, 0), [box(-5, -9, -5, 10, 9, 10, "iron", face=["..........", "..........", "KKKKKKKKKK", "KEEEKKEEEK", "KKKKKKKKKK", "..........", "..........", "..........", ".........."]), box(-5.5, -10, -5.5, 11, 3, 11, "dark"), box(-1, -12, -5, 2, 3, 10, "gold"), box(-4.5, -3, -6.4, 9, 7, 3, "beard"), *chains, *pair(box(-7.5, -8, -2, 3, 4, 4, "gold"), box(-8.5, -11, -1, 2, 5, 2, "horn"))], anim="head")
    pipes = pair(box(-6, -8, 4, 3, 9, 3, "dark"), box(-6.5, -8.6, 3.5, 4, 2, 4, "gold"), box(-5.5, -9.4, 4.5, 2, 1, 2, "fire"))
    body = part("body", (0, 0, 0), [box(-7, 0, -4, 14, 12, 8, "iron"), box(-5, 1, -5, 10, 8, 2, "dark"), box(-3.5, 2, -5.4, 7, 6, 1, "fire"), *[box(x, 2, -6, 1, 6, 1, "steel") for x in (-3, -0.5, 2)], box(-7.5, 10, -4.5, 15, 3, 9, "gold"), box(-4, 13, -4.4, 8, 4, 1, "beard"), *pipes])
    limb = [box(-4, -2, -3, 5, 8, 6, "iron"), box(-5.5, -4, -4, 8, 4, 8, "gold"), box(-3.5, -5.4, -1.5, 3, 2, 3, "horn"), box(-3.5, 5, -2.5, 4, 3, 5, "dark"), box(-4.5, 7, -3.5, 6, 5, 7, "iron"), box(-4.6, 7, -3.6, 6, 1, 7, "fire", 0.05)]
    hammer = [box(-2.5, 10, -1, 2, 10, 2, "wood"), box(-7, 19, -4, 11, 7, 8, "dark"), box(-8, 20, -3.5, 1, 5, 7, "steel"), box(4, 20, -3.5, 1, 5, 7, "steel"), box(-5, 18.4, -4.4, 2, 8, 9, "gold"), box(0, 18.4, -4.4, 2, 8, 9, "gold"), box(-2.5, 21, -4.6, 2, 3, 1, "fire")]
    arm = part("arm_r", (-8, 2, 0), limb + hammer, anim="arm_r")
    leg = part("leg_r", (-3.5, 12, 0), [box(-2.5, 0, -2.5, 5, 6, 5, "dark"), box(-3, 5, -3, 6, 7, 6, "iron"), box(-3, 4.6, -3.6, 6, 3, 2, "gold"), box(-3, 10, -4.4, 6, 2, 2, "gold")], anim="leg")
    build("forge_lord", [head, body, arm, mirror(part("arm_r", (-8, 2, 0), limb, anim="arm_r")), leg, mirror(leg)], {"iron": riveted((124, 126, 138)), "dark": rocky((66, 62, 70)), "steel": gradient((206, 210, 220), (110, 114, 126)), "gold": riveted((196, 140, 60)), "beard": fur((120, 122, 134), 0.66), "horn": IVORY, "fire": glow(fire), "wood": bark((110, 76, 46))}, [fire],
          {"E": fire, "K": (24, 20, 24, 255)}, scale=1.6, shadow=1.2, seed=350)


# ------------------------------------------------------------------------------- bestias jefe

def beasts():
    # Naga: capuchón, colmillos y púas a lo largo del lomo
    sizes, seg = [11, 11, 10, 10, 9, 8, 7, 6, 5, 4], None
    for i in reversed(range(len(sizes))):
        w = sizes[i]
        fan = [box(-3, 0, 6, 6, 0, 6, "crest")] if i == 9 else []
        seg = part(f"seg{i}", (0, 0, 8 if i else 0), [box(-w / 2, -w / 2, 0, w, w, 8, "scale", 0.04 * (i % 2)), box(-w / 2 + 1, w / 2 - 0.6, 0, w - 2, 1, 8, "belly"), box(-0.5, -w / 2 - 2, 1, 1, 2, 3, "crest"), box(-0.5, -w / 2 - 1.4, 5, 1, 2, 2, "crest"), *fan], [seg] if seg else [], anim="tail", phase=0.3 * (i + 1))
    hood = part("hood_r", (-4, -1, -2), [box(-7, -6, 0, 7, 11, 1, "hood"), box(-6, -4, -0.4, 3, 4, 1, "crest")], rot=(0, -14, 0))
    fang = pair(box(-3.5, 0.6, -9.6, 1, 4, 1, "tooth"))
    jaw = part("jaw", (0, 2, -2), [box(-3.5, 0, -8, 7, 2, 9, "belly"), box(-0.5, -0.6, -12, 1, 0, 6, "tongue")], anim="jaw")
    head = part("head", (0, 0, 0), [box(-5, -6, -6, 10, 8, 8, "scale", face=["..........", "DDDD..DDDD", ".EEE..EEE.", "..EE..EE..", "..........", "..........", "..........", ".........."]), box(-4, -3, -10, 8, 5, 5, "scale"), *fang, *[box(-0.5, -9, -5 + k * 2, 1, 3, 2, "crest") for k in range(3)], *pair(box(-4, -8, -3, 1, 3, 4, "tooth"))], [jaw, hood, mirror(hood)], anim="head")
    build("naga", [part("body", (0, 18, -6), [box(-5.5, -5.5, -1, 11, 11, 3, "scale", 0.1)], [head, seg], anim="breathe")], {"scale": hide((36, 96, 50), (62, 150, 72), (206, 200, 120), (24, 66, 40), "scales", 4), "belly": stripes((226, 214, 138), (184, 168, 96), 2), "hood": spotted((58, 140, 70), (230, 200, 70), 0.14), "crest": gradient((250, 110, 60), (150, 26, 30)), "tooth": IVORY, "tongue": solid((210, 50, 70))},
          legend={"E": (255, 220, 40, 255), "D": (20, 56, 32, 255)}, scale=1.5, shadow=1.4, seed=305)
    # Hidra: tres cuellos en dos tramos (neck_1..3), cabezas con cuernos y dientes, lomo de placas y zarpas
    necks = []
    for i, (x, yaw) in enumerate(((-6, 20), (0, 0), (6, -20)), 1):
        horn_ = part("horn_r", (-2.6, -4, -1), [box(-1, -1, 0, 2, 2, 4, "horn"), box(-0.5, -1, 4, 1, 1, 3, "horn")], rot=(24, -14, 0))
        jaw = part("jaw", (0, 1.6, -2), [box(-2.5, 0, -9, 5, 2, 9, "belly"), *pair(box(-2.4, -1, -8.6, 1, 1, 1, "horn"), box(-2.4, -1, -5, 1, 1, 1, "horn"))], anim="jaw")
        head = part(f"head_{i}", (0, -9, 0), [box(-4, -4, -6, 8, 6, 8, "scale", face=["........", "DDD..DDD", ".EE..EE.", "........", "........", "........"]), box(-3, -2, -11, 6, 4, 5, "scale"), *pair(box(-2.8, 1.6, -10.8, 1, 2, 1, "horn"), box(-2.8, 1.6, -7.6, 1, 2, 1, "horn")), box(-0.5, -6, -4, 1, 2, 6, "crest")], [horn_, mirror(horn_), jaw], anim="head", rot=(24, 0, 0))
        upper = part("upper", (0, -9, 0), [box(-2.5, -9, -2.5, 5, 10, 5, "scale"), box(-1.5, -8, -3.2, 3, 9, 1, "belly"), box(-0.5, -8, 2, 1, 3, 2, "crest"), box(-0.5, -3, 2, 1, 3, 2, "crest")], [head], rot=(-28, 0, 0))
        necks.append(part(f"neck_{i}", (x, -5, -9), [box(-3, -9, -3, 6, 11, 6, "scale"), box(-2, -8, -3.6, 4, 9, 1, "belly"), box(-0.5, -7, 2.6, 1, 3, 2, "crest")], [upper], anim="neck", phase=0.4 * i, rot=(26, yaw, 0)))
    spikes = [box(-1, -9 - (z % 8 == 0), z, 2, 4, 3, "crest") for z in range(-8, 10, 4)]
    body = part("body", (0, 6, 0), [box(-10, -6, -12, 20, 14, 13, "scale"), box(-9, -5, 1, 18, 13, 12, "scale"), box(-8, 7.4, -10, 16, 2, 20, "belly"), box(-6, -7, -10, 12, 2, 20, "plate"), *spikes], necks, anim="breathe")
    end = part("tail_end", (0, 0, 12), [box(-2.5, -2, 0, 5, 4, 12, "scale"), box(-0.5, -4, 1, 1, 2, 3, "crest"), box(-0.5, -4, 6, 1, 2, 3, "crest"), box(-3, -0.5, 10, 6, 1, 5, "crest")], anim="tail", phase=0.4)
    tail = part("tail", (0, 4, 13), [box(-4, -3, 0, 8, 6, 12, "scale"), box(-0.5, -5, 2, 1, 2, 3, "crest"), box(-0.5, -5, 7, 1, 2, 3, "crest")], [end], anim="tail")
    leg = [box(-3.5, -5, -3.5, 7, 9, 7, "scale"), box(-3, 4, -3, 6, 5, 6, "scale"), box(-3.5, 9, -4.5, 7, 2, 8, "plate"), *[box(x, 9.4, -6, 1, 2, 2, "horn") for x in (-3, -0.5, 2)]]
    build("hydra", [body, tail] + four(8, 13, -7, 8, leg), {"scale": hide((40, 80, 66), (74, 124, 92), (190, 182, 124), (28, 56, 48)), "belly": stripes((214, 202, 146), (172, 158, 104), 2), "plate": rocky((46, 78, 66)), "horn": IVORY, "crest": gradient((226, 120, 50), (110, 36, 30))}, legend={"E": (255, 150, 40, 255), "D": (22, 44, 38, 255)}, scale=2.2, shadow=2.5, seed=307)
    # Escudo de hielo de la reina de las nieves
    ice = (170, 220, 255, 255)
    build("ice_shield", [part("body", (0, 16, 0), [box(-3, -6, -3, 6, 12, 6, "gem"), box(-2, -9, -2, 4, 3, 4, "gem"), box(-1, -11, -1, 2, 2, 2, "glow"), box(-2, 6, -2, 4, 3, 4, "gem"), box(-1, 9, -1, 2, 2, 2, "glow")], shards("gem", (-4, 2, 0, 7, 0, -24, 2), (4, 2, 0, 7, 0, 24, 2), (0, 2, -4, 7, 24, 0, 2), (0, 2, 4, 7, -24, 0, 2)), anim="spin")],
          {"gem": crystal((246, 253, 255), (110, 180, 236)), "glow": glow(ice)}, [ice], shadow=0.3, seed=308)
    # Tejedora de sculk
    pulse = (120, 230, 255)
    spider("sculk_weaver", {"shell": rocky((26, 44, 58), pulse, 0.64), "body": spotted((18, 46, 62), (120, 230, 255, 255), 0.16), "leg": stripes((34, 60, 74), (18, 36, 48), 2), "claw": crystal((170, 240, 255), (30, 90, 120)), "fang": IVORY, "gem": crystal((200, 250, 255), (30, 130, 170))}, pulse, 94, [".......", "E.EKE.E", ".EE.EE.", "K.....K", ".......", "......."], scale=1.3,
           sides=shards("gem", (-3, -6, 4, 6, -14, -24, 2), (0, -7, 6, 9, -20, 0, 2), (3, -6, 4, 6, -14, 24, 2), (0, -6, 9, 5, -45, 0, 2)))
    # Kraken abisal: manto con aleta, ojos enormes, pico y ocho tentáculos en tres tramos con ventosas
    shine = (100, 255, 210, 255)
    fin = part("fin_r", (-5, -14, 1), [box(-6, 0, 0, 6, 8, 1, "fin")], anim="wing", rot=(0, 0, 10))
    eye = pair(box(-7, -5, -5, 2, 4, 4, "eye"), box(-7.4, -4, -4.4, 1, 2, 2, "pupil"))
    beak = [box(-1.5, 4, -4, 3, 3, 3, "beak"), box(-1, 6, -4.6, 2, 2, 1, "beak")]
    head = part("head", (0, 4, 0), [box(-6, -8, -6, 12, 12, 12, "skin"), box(-5, -14, -4, 10, 6, 10, "skin"), box(-3, -18, -2, 6, 4, 6, "skin"), box(-6.5, 1, -6.5, 13, 3, 13, "rim"), *eye, *beak, *pair(box(-3.4, -11, -4.6, 2, 2, 1, "glow")), box(-1, -13, -4.6, 2, 2, 1, "glow")], [fin, mirror(fin)], anim="bob")
    arms_ = []
    for i in range(8):
        a = math.radians(i * 45 + 22)
        x, z = 4.6 * math.sin(a), 4.6 * math.cos(a)
        end = part("tip", (0, 7, 0), [box(-0.5, 0, -0.5, 1, 6, 1, "glow")], anim="tendril", phase=i / 8 + 0.6, rot=(-26, 0, 0))
        mid = part("mid", (0, 7, 0), [box(-1, 0, -1, 2, 7, 2, "skin"), box(-0.5, 0.5, -1.4, 1, 6, 1, "sucker")], [end], anim="tendril", phase=i / 8 + 0.3, rot=(-22, 0, 0))
        arms_.append(part(f"tentacle_{i}", (x, 7, z), [box(-1.5, 0, -1.5, 3, 7, 3, "skin"), box(-0.5, 0.5, -1.9, 1, 6, 1, "sucker")], [mid], anim="tendril", phase=i / 8, rot=(38, math.degrees(a), 0)))
    build("abyssal_kraken", [head] + arms_, {"skin": spotted((92, 38, 112), (150, 70, 160), 0.24), "rim": gradient((150, 70, 160), (70, 26, 90)), "fin": gradient((190, 90, 190), (70, 26, 90)), "sucker": solid((230, 180, 214)), "eye": glow((255, 220, 110)), "pupil": solid((20, 8, 24)), "beak": rocky((60, 40, 44)), "glow": glow(shine)}, [shine, (255, 220, 110, 255)], scale=1.6, shadow=1.2, seed=95)


PEOPLE = [(f,) for f in (void_sorcerer, void_wyvern, void_titan, void_watcher, lost_miner, shaft_wraith, sculk_stalker, echo_wraith, sculk_brute, echo_archer, cyclops, minotaur, giants, dwarf_smith, piglin_king, bandit, bog_lurker, casters, knights, forge_lord, beasts)] + [
    (void_sorcerer, "void_lord", 1.7, (30, 16, 46), (110, 235, 250)), (void_sorcerer, "archmage", 1.3, (38, 62, 150), (240, 208, 96)), (sculk_brute, "sculk_queen", 1.8, True), (cyclops, True), (minotaur, "minotaur_king", 1.8, True, 311), (bandit, "bandit_chief", True),
    (ranger, "void_crossbowman", (74, 46, 118), (46, 26, 78), (156, 107, 255), CYAN_GLOW), (ranger, "crystal_stalker", (112, 176, 196), (48, 118, 140), (47, 143, 157), (60, 220, 255, 255), True, 17),
    (goblin_trader, "goblin_trader", (104, 164, 68), (140, 92, 56), (186, 142, 86), 320), (goblin_trader, "nether_goblin_trader", (190, 82, 58), (84, 44, 48), (150, 90, 56), 321)]
