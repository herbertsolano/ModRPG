"""
Modelos de la fauna, las monturas, los animales del Nether y los bichos (herramientas en rigkit.py).
Las patas salen de `paw` (zarpa) u `hoof` (pezuña) y se reparten con `four`.
"""
from rigkit import *
from rigs_beasts import CYAN_GLOW, DARK, VOID_GLOW, crab

KEEN = {"E": (28, 20, 16, 255), "W": (236, 232, 222, 255), "N": (30, 22, 22, 255)}
IVORY = crystal((244, 236, 210), (164, 140, 100))


def ears(x, y, z, w=2, h=3, mat="coat", inner="inner", tilt=12):
    """Par de orejas con el interior de otro color."""
    ear = part("ear_r", (-x, y, z), [box(-w / 2, -h, -0.5, w, h, 1, mat), box(-w / 2 + 0.5, -h + 1, -0.7, max(1, w - 1), h - 1, 1, inner)], rot=(0, 10, -tilt))
    return [ear, mirror(ear)]


def pair(*boxes):
    """Las cajas y su reflejo."""
    return [c for b in boxes for c in (b, mirror_box(b))]


# ------------------------------------------------------------------------------- mamíferos

def giant_wolf():
    """Lobo gigante: gorguera clara, lomo oscuro, orejas en punta y cola espesa."""
    head = part("head", (0, 9, -8), [box(-3, -3, -4, 6, 6, 5, "coat", face=[".D..D.", "DEWWED", "..WW..", "WWWWWW", "WWWWWW", ".WWWW."]), box(-4, -2, -1, 8, 6, 3, "mane", 0.1), box(-1.5, 0, -8, 3, 2, 4, "coat"),
                                    box(-1, -0.5, -8.4, 2, 1, 1, "nose")] + pair(box(-1.3, 1.6, -7.8, 1, 1, 1, "tooth")), ears(2, -2, -1, 2, 4) + [part("jaw", (0, 2, -4), [box(-1, 0, -3.5, 2, 1, 4, "mane")], anim="jaw")], anim="head")
    body = part("body", (0, 12, 0), [box(-4, -4, -5, 8, 8, 6, "coat"), box(-3.5, -3.5, 1, 7, 7, 8, "coat"), box(-4.5, -5, -8, 9, 9, 6, "mane", 0.1), box(-3, -5, -2, 6, 1, 8, "dark"), box(-3, 3.5, -6, 6, 2, 5, "mane")])
    tail = part("tail", (0, 9.5, 8), [box(-1.5, -1.5, 0, 3, 3, 4, "coat")], [part("brush", (0, 0, 4), [box(-2, -2, -0.5, 4, 4, 6, "coat"), box(-1.5, -1.5, 5, 3, 3, 3, "mane")], anim="tail", phase=0.4)], anim="tail", rot=(-45, 0, 0))
    hind = [box(-2, -3, -2.5, 4, 6, 5, "coat", 0.1), box(-1.5, 3, -0.5, 3, 5, 3, "coat"), box(-1.5, 7, -2, 3, 2, 4, "mane"), *pair(box(-1.5, 8, -2.6, 1, 1, 1, "nose"))]
    build("giant_wolf", [head, body, tail] + four(2.5, 15, -5, 6, paw(3, 9, foot="mane", claw="nose"), hind),
          {"coat": hide((92, 94, 106), (146, 148, 158), (206, 206, 212), (78, 80, 92), "fur", 7), "mane": fur((216, 216, 224), 0.8), "dark": fur((78, 80, 92)), "inner": solid((206, 160, 150)), "nose": solid((34, 30, 34)), "tooth": IVORY},
          legend={"E": (250, 200, 60, 255), "W": (222, 222, 230, 255), "D": (78, 80, 92, 255)}, scale=1.5, shadow=1.0, seed=70)


def griffin():
    """Grifo: cabeza, pecho y alas de águila; cuerpo, patas traseras y cola de león."""
    crest = part("crest", (0, -5, 0), [box(-0.5, -2, -2, 1, 3, 5, "gold"), box(-2, -1, 0, 4, 2, 4, "white")], rot=(-20, 0, 0))
    head = part("head", (0, 6, -7), [box(-3, -5, -4, 6, 6, 6, "white", face=["......", "DDDDDD", "DE..ED", "......", "......", "......"]), box(-1, -3, -7, 2, 2, 3, "beak"), box(-1, -1.5, -7.6, 2, 2, 1, "beak"), box(-3.5, -1, -3, 7, 4, 5, "white", 0.1)], [crest] + ears(2.4, -4, 1, 2, 3, "gold"), anim="head")
    body = part("body", (0, 12, 0), [box(-4, -4, -2, 8, 8, 10, "coat"), box(-4.5, -5.5, -8, 9, 9, 7, "white"), box(-3.5, 2.5, -7, 7, 3, 5, "white")])
    tip = part("wing_tip_r", (-10, 0, 0), [box(-12, -0.5, -1, 12, 1, 12, "wing")], anim="wing", rot=(0, 10, 10))
    wing = part("wing_r", (-4, 8.5, -4), [box(-10, -1, -1.5, 10, 2, 3, "gold"), box(-10, -0.5, 0, 10, 1, 12, "wing")], [tip], anim="wing", rot=(0, 0, 12))
    tail = part("tail", (0, 9, 8), [box(-0.5, -0.5, 0, 1, 1, 9, "coat")], [part("tuft", (0, 0, 9), [box(-1.5, -1.5, -1, 3, 3, 4, "dark")], anim="tail", phase=0.4)], anim="tail", rot=(-35, 0, 0))
    talon = [box(-1.5, -1, -1.5, 3, 4, 3, "white", 0.1), box(-1, 3, -1, 2, 4, 2, "beak"), *[box(x, 7, -3, 1, 1, 3, "beak") for x in (-1.5, -0.5, 0.5)], box(-0.5, 7, 0.5, 1, 1, 2, "beak")]
    hind = [box(-2, -3, -2.5, 4, 6, 5, "coat", 0.1), box(-1.5, 3, -0.5, 3, 4, 3, "coat"), box(-1.5, 6, -2, 3, 2, 4, "coat")]
    build("griffin", [head, body, wing, mirror(wing), tail] + four(2.8, 16, -5, 5.5, talon, hind),
          {"coat": fur((186, 132, 66)), "dark": fur((92, 58, 30)), "white": feathers((242, 238, 226), (204, 186, 150)), "gold": feathers((150, 98, 48), (104, 66, 32)), "wing": feathers((158, 106, 54), (70, 44, 24)), "beak": solid((242, 186, 52)),
           "inner": solid((226, 180, 150))}, legend={"E": (250, 170, 40, 255), "D": (120, 78, 40, 255)}, scale=1.5, shadow=1.0, follow_pitch=True, seed=72)


def deer():
    """Ciervo: cuello esbelto, cornamenta de cuatro puntas, lomo moteado y cola blanca."""
    antler = part("antler_r", (-1.3, -3.5, 0), [box(-0.5, -4, -0.5, 1, 4, 1, "antler")], [
        part("beam", (0, -3.5, 0), [box(-0.5, -5, -0.5, 1, 5, 1, "antler"), box(-0.5, -3, -2.5, 1, 1, 2, "antler"), box(-0.5, -5, -2.5, 1, 2, 1, "antler"), box(0, -6, -0.5, 1, 2, 1, "antler"), box(-2, -5, -0.5, 2, 1, 1, "antler")], rot=(-20, 0, -28))], rot=(-12, 0, -24))
    head = part("head", (0, -5, -0.5), [box(-2, -4, -4, 4, 4, 5, "coat", face=["....", "E..E", "W..W", "WWWW"]), box(-1.5, -2.5, -7, 3, 2, 3, "coat"), box(-1, -2.8, -7.4, 2, 1, 1, "nose"), box(-1, -0.8, -6.5, 2, 1, 4, "belly")],
                [antler, mirror(antler)] + ears(2.2, -3, 0, 2, 3, tilt=60), anim="head")
    neck = part("neck", (0, 6, -6), [box(-1.5, -6, -2, 3, 8, 3, "coat"), box(-2, 0, -2, 4, 4, 4, "coat"), box(-1, -4, -2.4, 2, 7, 1, "belly")], [head], rot=(18, 0, 0))
    body = part("body", (0, 9, 0), [box(-3.5, -3, -7, 7, 7, 7, "coat"), box(-3, -2.5, 0, 6, 6, 7, "coat"), box(-2.5, 3.2, -6, 5, 1, 12, "belly")])
    tail = part("tail", (0, 7, 6.5), [box(-1, 0, 0, 2, 4, 1, "belly"), box(-1, -0.4, 0.4, 2, 3, 1, "coat")], anim="tail", rot=(20, 0, 0))
    hind = [box(-1.5, -3, -2, 3, 5, 4, "coat", 0.1), box(-1, 2, -0.5, 2, 7, 2, "leg"), box(-1, 9, -1, 2, 2, 2, "nose", 0.05)]
    build("deer", [neck, body, tail] + four(2, 13, -5, 5, hoof(3, 11, foot="nose", low="leg"), hind, bx=2.2),
          {"coat": hide((112, 68, 36), (158, 104, 60), (222, 198, 160), (226, 200, 160), "fur", 8), "belly": fur((238, 224, 198), 0.9), "nose": solid((42, 30, 26)), "antler": bark((206, 184, 144)), "leg": fur((122, 78, 44)), "inner": solid((226, 190, 170))},
          legend=KEEN, shadow=0.6, seed=91)


def brown_bear():
    """Oso pardo: joroba, hocico claro, orejas redondas, zarpas anchas con garras."""
    head = part("head", (0, 9.5, -9), [box(-4, -4, -5, 8, 7, 6, "coat", face=["........", "........", ".E....E.", "...WW...", "...WW...", "........", "........"]), box(-2, -0.5, -9, 4, 3, 4, "muzzle"), box(-1, -0.9, -9.4, 2, 1, 1, "nose"), box(-4.5, -1, -2, 9, 5, 3, "coat", 0.1)],
                ears(3, -3.5, -1, 3, 2) + [part("jaw", (0, 2.5, -5), [box(-1.5, 0, -3.5, 3, 1, 4, "muzzle")], anim="jaw")], anim="head")
    body = part("body", (0, 12, 0), [box(-6, -5, -9, 12, 11, 10, "coat"), box(-5.5, -4, 1, 11, 10, 9, "coat"), box(-4.5, -7, -7, 9, 3, 8, "dark"), box(-5, 5.5, -7, 10, 1, 15, "dark")])
    tail = part("tail", (0, 10, 10), [box(-1.5, -1, 0, 3, 3, 2, "dark")], anim="tail")
    build("brown_bear", [head, body, tail] + four(3.6, 16, -6, 6.5, paw(5, 8, foot="dark", claw="claw"), [box(-3, -4, -3, 6, 8, 6, "coat", 0.1), *paw(5, 8, foot="dark", claw="claw")[1:]]),
          {"coat": fur((112, 72, 40), 0.7), "dark": fur((74, 46, 26)), "muzzle": fur((184, 142, 98), 0.88), "claw": IVORY, "nose": solid((26, 20, 20)), "inner": solid((150, 104, 74))}, legend=KEEN | {"W": (184, 142, 98, 255)}, scale=1.1, shadow=1.0, seed=92)


def seal():
    """Foca: cuerpo de gota con motas, hocico con bigotes y aletas en dos dedos."""
    whisker = part("whisker_r", (-1.5, 0, -5), [box(-3, 0, 0, 3, 0, 1, "white"), box(-3, 1, 0, 3, 0, 1, "white")], rot=(0, 20, 6))
    head = part("head", (0, 18, -6), [box(-2.5, -3, -4, 5, 5, 5, "skin", face=["DD.DD", "KE.EK", "KK.KK", ".....", "....."]), box(-2, -0.5, -5.6, 4, 2, 2, "white"), box(-1, -1, -6, 2, 1, 1, "dark")], [whisker, mirror(whisker)], anim="head")
    tail = part("tail", (0, 0, 9), [box(-1.5, -1, 0, 3, 2, 3, "skin")], [part("fluke_r", (-0.5, 0, 2), [box(-2, -0.5, 0, 2, 1, 5, "dark")], rot=(0, -25, 0)), part("fluke_l", (0.5, 0, 2), [box(0, -0.5, 0, 2, 1, 5, "dark")], rot=(0, 25, 0))], anim="tail")
    body = part("body", (0, 20.5, 0), [box(-3.5, -3.5, -6, 7, 7, 7, "skin"), box(-3, -2.5, 1, 6, 6, 4, "skin"), box(-2.5, -1.5, 5, 5, 4, 4, "skin"), box(-3, 2.6, -5, 6, 1, 9, "white")], [tail])
    flipper = part("leg_r", (-3.5, 22, -3), [box(-4, 0, -1, 4, 1, 4, "dark"), box(-5, 0, 0, 1, 1, 3, "dark")], anim="leg", rot=(0, 25, -10))
    build("seal", [head, body, flipper, mirror(flipper)], {"skin": spotted((142, 148, 160), (92, 98, 112), 0.16), "dark": solid((66, 70, 82)), "white": fur((222, 222, 226), 0.92)},
          legend={"E": (16, 16, 22, 255), "K": (52, 54, 64, 255), "D": (120, 126, 138, 255)}, shadow=0.5, seed=93)


def monkey():
    """Mono: cara clara con ceño, orejas grandes, manos y pies, barriga y cola enroscada."""
    head = part("head", (0, 8, 0), [box(-3, -6, -3, 6, 6, 5, "coat"), box(-2.5, -5, -3.5, 5, 4, 1, "skin", face=[".CCC.", "WE.EW", ".....", "....."]), box(-1.5, -2.5, -4.5, 3, 2, 2, "skin", face=["N.N", "MMM"]), box(-1.5, -7, -2, 3, 1, 3, "coat"), *pair(box(-4.5, -4.5, -1, 2, 3, 1, "skin"))], anim="head")
    curl = part("curl", (0, 0, 7), [box(-0.5, -5, -1, 1, 6, 1, "coat"), box(-0.5, -6, -4, 1, 1, 4, "coat"), box(-0.5, -5, -4, 1, 2, 1, "coat")], anim="tail", phase=0.4)
    tail = part("tail", (0, 14, 1.5), [box(-0.5, 0, 0, 1, 1, 7, "coat")], [curl], anim="tail", rot=(20, 0, 0))
    body = part("body", (0, 8, 0), [box(-3, 0, -2, 6, 8, 4, "coat"), box(-2, 1, -2.4, 4, 6, 1, "skin")])
    arm = part("arm_r", (-3.5, 9, 0), [box(-2, -1, -1, 2, 10, 2, "coat"), box(-2, 9, -1.5, 2, 2, 3, "skin")], anim="arm_r")
    leg = part("leg_r", (-1.6, 15, 0), [box(-1, 0, -1, 2, 7, 2, "coat"), box(-1, 7, -2.5, 2, 2, 4, "skin")], anim="leg")
    build("monkey", [head, body, arm, mirror(arm), leg, mirror(leg), tail], {"coat": fur((122, 78, 42), 0.72), "skin": solid((222, 184, 142))}, legend=KEEN | {"C": (180, 140, 100, 255), "M": (120, 70, 56, 255)}, scale=0.8, shadow=0.3, seed=94)


def crocodile():
    """Cocodrilo: morro largo con dientes, ojos en bultos, tres filas de crestas y cola en dos tramos."""
    teeth = pair(*[box(-2.8, 0.6, z, 1, 1, 1, "tooth") for z in (-10, -8, -6, -4)])
    jaw = part("jaw", (0, 1, -3), [box(-2.5, 0, -8, 5, 1, 8, "belly"), *pair(box(-2.4, -0.6, -7, 1, 1, 1, "tooth"), box(-2.4, -0.6, -5, 1, 1, 1, "tooth"))], anim="jaw")
    head = part("head", (0, 19, -9), [box(-3.5, -2, -4, 7, 3, 5, "scale"), box(-2.5, -1, -11, 5, 2, 7, "scale"), box(-2, -1.6, -11, 4, 1, 2, "ridge"), *teeth, *pair(box(-3, -3.4, -3, 2, 2, 2, "ridge"), box(-3.3, -3, -3.2, 1, 1, 1, "eye"))], [jaw], anim="head")
    crest = [box(x, -3.4, z, 1, 1, 2, "ridge") for x in (-3, -0.5, 2) for z in (-7, -4, -1, 2, 5)]
    body = part("body", (0, 20, 0), [box(-4.5, -2.5, -9, 9, 4, 10, "scale"), box(-4, -2.4, 1, 8, 4, 8, "scale"), box(-3.5, 1.2, -8, 7, 1, 16, "belly")] + crest)
    end = part("tail_end", (0, 0.2, 8), [box(-1.5, -1, 0, 3, 2, 9, "scale"), *[box(-0.5, -2.6, z, 1, 2, 2, "ridge") for z in (0, 3, 6)]], anim="tail", phase=0.4)
    tail = part("tail", (0, 19, 9), [box(-2.5, -1.2, 0, 5, 3, 8, "scale"), *pair(*[box(-2, -2.2, z, 1, 1, 2, "ridge") for z in (0, 3, 6)])], [end], anim="tail")
    limb = part("leg_fr", (-4, 20.5, -6), [box(-3, -1, -1.5, 3, 2, 3, "scale"), box(-4, 0, -1.5, 2, 4, 3, "scale"), box(-4.5, 2.6, -3, 3, 1, 3, "ridge")], anim="leg")
    back = part("leg_br", (-3.5, 20.5, 6), limb["boxes"], anim="leg", phase=1)
    build("crocodile", [head, body, tail, limb, mirror(limb), back, mirror(back)],
          {"scale": hide((52, 74, 36), (84, 110, 54), (166, 172, 104), (40, 58, 28)), "ridge": rocky((46, 64, 32)), "belly": scales((200, 200, 136), (158, 156, 96)), "tooth": IVORY, "eye": solid((240, 200, 40))}, scale=1.2, shadow=0.9, seed=95)


def boar():
    """Jabalí: morro con jeta, colmillos curvos, cresta de cerdas y pezuñas."""
    tusk = part("tusk_r", (-2, 2, -7), [box(-1, -1, -1, 1, 1, 2, "tusk"), box(-1.4, -3, -1, 1, 2, 1, "tusk")], rot=(0, 0, -14))
    head = part("head", (0, 14, -7), [box(-3, -4, -5, 6, 7, 6, "coat", face=["......", ".D..D.", "EW..WE", "......", "......", "......", "......"]), box(-2, -1, -9, 4, 4, 4, "coat"), box(-2.5, -1.2, -10, 5, 4, 1, "snout", face=[".....", ".N.N.", ".N.N.", "....."]), box(-1, -5, -3, 2, 2, 4, "bristle")],
                [tusk, mirror(tusk)] + ears(2.6, -3, -1, 2, 3, tilt=30), anim="head")
    crest = [box(-1, h, z, 2, 2, 2, "bristle") for z, h in ((-7, -6.6), (-5, -7), (-3, -6.8), (-1, -6.2), (1, -5.6), (3, -5.2))]
    body = part("body", (0, 15, 0), [box(-4.5, -5, -7, 9, 9, 8, "coat"), box(-4, -4, 1, 8, 7, 7, "coat")] + crest)
    tail = part("tail", (0, 12, 8), [box(-0.5, 0, 0, 1, 4, 1, "coat"), box(-1, 3, -0.5, 2, 2, 2, "bristle")], anim="tail", rot=(15, 0, 0))
    build("boar", [head, body, tail] + four(2.6, 18, -5, 5, hoof(3, 6), [box(-2, -3, -2, 4, 5, 4, "coat", 0.1), *hoof(3, 6)[1:]]),
          {"coat": hide((70, 48, 32), (112, 80, 54), (142, 110, 80), (58, 38, 26), "fur", 6), "bristle": fur((42, 28, 20), 0.6), "snout": solid((184, 128, 108)), "tusk": IVORY, "hoof": solid((36, 28, 24)), "inner": solid((160, 110, 92))},
          legend=KEEN | {"D": (42, 28, 20, 255)}, shadow=0.6, seed=96)


def moose():
    """Alce: joroba, papada, morro caído y palas de cuerno con puntas."""
    tines = [box(-10, -4 - h, z, 1, h, 1, "antler") for z, h in ((-3, 2), (-1, 4), (1, 4), (3, 3))] + [box(-7, -6, -3.6, 1, 3, 1, "antler"), box(-4, -5, -3.6, 1, 2, 1, "antler")]
    antler = part("antler_r", (-2, -4, 0), [box(-3, -1, -0.5, 3, 1, 1, "antler"), box(-10, -2, -3, 7, 1, 7, "antler"), box(-10, -4, -3, 1, 2, 7, "antler"), *tines], rot=(0, -10, 8))
    head = part("head", (0, -4, -1), [box(-2.5, -4, -4, 5, 6, 6, "coat", face=[".....", "E...E", ".....", ".....", ".....", "....."]), box(-2, -2, -9, 4, 4, 5, "coat"), box(-2.5, -1.5, -11, 5, 5, 3, "muzzle", face=[".....", "N...N", "N...N", ".....", "....."]), box(-1, 2, -5, 2, 4, 2, "dark")],
                [antler, mirror(antler)] + ears(2.4, -3, 1, 2, 3, tilt=70), anim="head")
    neck = part("neck", (0, 6, -8), [box(-2.5, -5, -2, 5, 8, 5, "coat"), box(-3, -1, -1, 6, 6, 5, "dark")], [head], rot=(30, 0, 0))
    body = part("body", (0, 8, 0), [box(-5, -5, -9, 10, 10, 9, "coat"), box(-4.5, -4, 0, 9, 9, 9, "coat"), box(-3.5, -7, -8, 7, 3, 8, "dark")])
    tail = part("tail", (0, 5, 9), [box(-1, 0, 0, 2, 3, 1, "dark")], anim="tail")
    build("moose", [neck, body, tail] + four(3, 13, -6, 6, hoof(4, 11, low="leg"), [box(-2.5, -4, -2.5, 5, 7, 5, "coat", 0.1), *hoof(4, 11, low="leg")[1:]]),
          {"coat": fur((92, 62, 40), 0.72), "dark": fur((52, 34, 24), 0.7), "muzzle": fur((128, 98, 74), 0.85), "antler": bark((214, 192, 150)), "leg": fur((172, 152, 122)), "hoof": solid((34, 28, 26)), "inner": solid((170, 130, 104))},
          legend=KEEN, scale=1.3, shadow=1.0, seed=98)


def capybara():
    """Capibara: barril peludo, morro cuadrado, orejitas, dedos y una naranja en la cabeza."""
    orange = [box(-1.5, -7.6, -3.5, 3, 3, 3, "orange"), box(-0.5, -8.4, -2.5, 1, 1, 1, "leaf"), box(0, -8, -2.5, 2, 0, 1, "leaf")]
    head = part("head", (0, 15, -6), [box(-3, -4.6, -5, 6, 6, 6, "coat", face=["......", "EL..LE", "......", "......", "......", "......"]), box(-2.5, -3.6, -8, 5, 5, 3, "nose", face=[".....", "N...N", ".....", "MMMMM", "....."]), *orange], ears(2.4, -4, 0, 2, 2), anim="head")
    body = part("body", (0, 17, 1), [box(-4.5, -4.5, -7, 9, 8, 7, "coat"), box(-5, -5, 0, 10, 9, 8, "coat"), box(-1, -2, 7.6, 2, 2, 1, "dark")])
    build("capybara", [head, body] + four(2.7, 20, -4, 6, paw(3, 4, "dark", "dark", "claw")),
          {"coat": fur((172, 118, 70), 0.72), "nose": fur((112, 76, 48), 0.85), "dark": fur((104, 68, 42)), "claw": solid((46, 34, 28)), "inner": solid((92, 60, 40)), "orange": spotted((244, 146, 30), (255, 190, 80), 0.12), "leaf": solid((70, 150, 50))},
          legend=KEEN | {"L": (208, 160, 110, 255), "M": (70, 44, 30, 255)}, shadow=0.6, seed=99)


def squirrel():
    """Ardilla: orejas con pincel, barriga clara, bellota en las manos y cola en espiral."""
    head = part("head", (0, 17, -3), [box(-2, -3, -3, 4, 3, 4, "coat", face=["....", "E..E", ".WW."]), box(-1, -1.5, -4, 2, 1, 1, "belly"), box(-0.5, -1.9, -4.3, 1, 1, 1, "nose"), *pair(box(-2, -5, -0.5, 1, 2, 1, "coat"), box(-2, -6, -0.5, 1, 1, 1, "dark"))], anim="head")
    body = part("body", (0, 20, 0), [box(-2, -3, -3, 4, 5, 3, "coat"), box(-2.5, -2, 0, 5, 4, 4, "coat"), box(-1.5, -2, -3.4, 3, 4, 1, "belly"), box(-1, -0.5, -5, 2, 2, 2, "acorn"), box(-1, -1.2, -5, 2, 1, 2, "dark")])
    tail = part("tail", (0, 21, 3.5), [box(-1, -1, 0, 2, 2, 3, "coat")], [part("brush", (0, 0, 2), [box(-1.5, -8, 0, 3, 8, 3, "tail"), box(-2, -7, 0.5, 4, 5, 3, "tail")], [part("curl", (0, -8, 1), [box(-1.5, -2, -0.5, 3, 3, 4, "tail"), box(-1, -1, 3, 2, 3, 2, "belly")], anim="tail", phase=0.6)], anim="tail", phase=0.3)], anim="tail")
    build("squirrel", [head, body, tail] + four(1.2, 22, -2, 2.5, [box(-0.5, 0, -0.5, 1, 2, 1, "coat"), box(-0.5, 1.2, -1.5, 1, 1, 1, "belly")], [box(-1, -1, -1.5, 2, 2, 3, "coat"), box(-1, 1.2, -2.5, 1, 1, 3, "belly")], bx=2),
          {"coat": fur((190, 98, 46)), "tail": fur((206, 112, 54), 0.7), "belly": fur((244, 222, 188), 0.9), "dark": solid((104, 60, 34)), "acorn": solid((206, 150, 80)), "nose": solid((60, 34, 30))}, legend=KEEN, shadow=0.3, seed=301)


def raccoon():
    """Mapache: antifaz, cejas blancas, cola anillada y manitas oscuras."""
    head = part("head", (0, 17, -5), [box(-3, -4, -5, 6, 5, 5, "coat", face=["..DD..", "WW..WW", "KEKKEK", "KKWWKK", ".WWWW."]), box(-1, -1.5, -7.4, 2, 2, 3, "white"), box(-0.5, -1.9, -7.8, 1, 1, 1, "mask"), *pair(box(-4, -2, -3, 1, 3, 3, "white"))], ears(2.2, -3.4, -2, 2, 2, inner="white"), anim="head")
    body = part("body", (0, 19, 1), [box(-3, -3, -5, 6, 6, 5, "coat"), box(-3.5, -4, 0, 7, 7, 6, "coat"), box(-2, 2.4, -4, 4, 1, 9, "white")])
    seg = None
    for i in reversed(range(5)):
        w = 3 if 0 < i < 4 else 2
        seg = part(f"ring{i}", (0, 0, 2 if i else 0), [box(-w / 2, -w / 2, 0, w, w, 2, "coat" if i % 2 else "mask")], [seg] if seg else [], rot=(-6, 0, 0))
    tail = part("tail", (0, 17, 6.5), [], [seg], anim="tail", rot=(-10, 0, 0))
    build("raccoon", [head, body, tail] + four(2, 21, -3, 4.5, [box(-1, -1, -1, 2, 3, 2, "coat"), box(-1, 2, -2, 2, 1, 3, "mask")]),
          {"coat": hide((92, 92, 100), (138, 138, 146), (200, 198, 196), (74, 74, 82), "fur", 6), "mask": fur((34, 32, 38), 0.85), "white": fur((232, 230, 226), 0.9)}, legend={"E": (250, 246, 236, 255), "K": (30, 28, 34, 255), "W": (236, 234, 230, 255), "D": (92, 92, 100, 255)},
          shadow=0.45, seed=340, held_items=True)


def pangolin():
    """Pangolín: hileras de escamas que se montan, hocico fino, lengua y garras para cavar."""
    tongue = part("tongue", (0, 0, -7), [box(-0.5, 0, -4, 1, 0, 4, "tongue")], anim="jaw")
    head = part("head", (0, 19, -6), [box(-2, -2, -4, 4, 3, 4, "skin", face=["....", "E..E", "...."]), box(-1, -1, -7, 2, 2, 3, "skin"), box(-2.5, -2.6, -3, 5, 1, 4, "plate")], [tongue], anim="head")
    row = lambda y, z, w, d: box(-w / 2, y, z, w, 1, d, "plate")
    body = part("body", (0, 19, 1), [box(-3.5, -3.6, -6, 7, 6, 12, "skin"), box(-4, -4, -6, 8, 4, 4, "scales", 0.1), box(-4.5, -4.5, -3, 9, 5, 4, "scales", 0.1), box(-4.5, -4.5, 0, 9, 5, 4, "scales", 0.3), box(-4, -4, 3, 8, 4, 4, "scales", 0.2),
                                     row(-5.6, -4, 4, 3), row(-6, -1, 5, 3), row(-5.8, 2, 4, 3)], anim="breathe")
    tail = part("tail", (0, 17.5, 7), [box(-3, -1.5, 0, 6, 3, 4, "scales")], [part("tail_mid", (0, 0, 3.5), [box(-2.5, -1.2, 0, 5, 3, 4, "scales", -0.1)], [part("tail_end", (0, 0, 3.5), [box(-1.5, -0.8, 0, 3, 2, 5, "scales")], anim="tail", phase=0.6)], anim="tail", phase=0.3)], anim="tail", rot=(-12, 0, 0))
    build("pangolin", [head, body, tail] + four(2.5, 21, -3, 4.5, [box(-1, 0, -1, 2, 3, 2, "scales"), box(-1, 2.2, -2.6, 1, 1, 2, "claw"), box(0, 2.2, -2.6, 1, 1, 2, "claw")]),
          {"scales": scales((168, 122, 72), (92, 60, 34)), "plate": crystal((196, 150, 92), (112, 76, 44)), "skin": fur((196, 160, 130), 0.88), "claw": IVORY, "tongue": solid((226, 110, 130))}, legend=KEEN, shadow=0.5, seed=341)


def mole():
    """Topo: hocico rosa en estrella, palas con uñas y un montoncito de tierra encima."""
    star = [box(-1.5, -1.5, -5.6, 3, 3, 1, "nose")] + [box(x, y, -6, 1, 1, 1, "nose") for x, y in ((-2, -2), (1, -2), (-2, 1), (1, 1), (-0.5, -2.5))]
    whisker = part("whisker_r", (-1.5, 0, -4), [box(-3, 0, 0, 3, 0, 1, "claw")], rot=(0, 20, 0))
    head = part("head", (0, 20.5, -3), [box(-2.5, -2.5, -3, 5, 4, 4, "coat", face=[".....", ".E.E.", ".....", "....."]), box(-1.5, -1.5, -5, 3, 3, 2, "coat"), *star], [whisker, mirror(whisker)], anim="head")
    body = part("body", (0, 20.5, 1), [box(-3.5, -3.5, -3, 7, 6, 8, "coat"), box(-2, -4.4, -1, 4, 1, 4, "dirt"), box(-1, -5, 0, 2, 1, 2, "dirt")], [part("tail", (0, 1, 5), [box(-0.5, -0.5, 0, 1, 1, 3, "nose")], anim="tail")], anim="breathe")
    hand = part("leg_fr", (-3, 22, -2), [box(-3, -0.5, -2, 4, 2, 3, "nose"), *[box(-3 + i, 0.5, -3.6, 1, 1, 2, "claw") for i in range(4)]], anim="leg", rot=(0, 15, 0))
    back = part("leg_br", (-2.4, 22, 4), [box(-1, 0, -2, 2, 2, 3, "nose")], anim="leg", phase=1)
    build("mole", [head, body, hand, mirror(hand), back, mirror(back)], {"coat": fur((66, 60, 76), 0.75), "nose": solid((240, 160, 172)), "claw": IVORY, "dirt": rocky((122, 86, 56))}, legend={"E": (14, 12, 18, 255)}, shadow=0.35, seed=342)


def fire_fox():
    """Zorro de fuego: hocico blanco, calcetines negros y cola que arde."""
    head = part("head", (0, 15, -5), [box(-3, -3, -3, 6, 5, 5, "coat", face=["......", ".E..E.", "WW..WW", "WWWWWW", ".WWWW."]), box(-1, -0.4, -6, 2, 2, 3, "white"), box(-0.5, -0.8, -6.4, 1, 1, 1, "sock"), box(-0.5, -4.6, -2, 1, 2, 4, "glow")], ears(2, -2.4, 0, 2, 4, inner="flame"), anim="head")
    flick = part("flick", (0, 0, 6), [box(-1.5, -2, -0.5, 3, 4, 4, "flame"), box(-1, -1.5, 3, 2, 2, 3, "glow")], anim="tail", phase=0.5, rot=(-20, 0, 0))
    tail = part("tail", (0, 15, 5), [box(-1, -1, 0, 2, 2, 2, "coat"), box(-2, -2, 1, 4, 4, 6, "flame")], [flick], anim="tail", rot=(-28, 0, 0))
    body = part("body", (0, 17, 0), [box(-3, -3, -4, 6, 6, 5, "coat"), box(-2.5, -2.5, 1, 5, 5, 5, "coat"), box(-2, -1, -4.6, 4, 4, 1, "white"), *[box(-0.5, -4.4, z, 1, 2, 2, "glow") for z in (-3, 0, 3)]])
    hot = (255, 214, 90)
    build("fire_fox", [head, body, tail] + four(1.8, 19, -2.5, 4, [box(-1, -1, -1, 2, 3, 2, "coat", 0.1), box(-1, 2, -1, 2, 3, 2, "sock"), box(-1, 4, -1.6, 2, 1, 1, "sock")]),
          {"coat": fur((232, 108, 34), 0.76), "white": fur((250, 236, 214), 0.9), "sock": fur((52, 32, 28)), "flame": gradient((255, 210, 80), (226, 56, 20)), "glow": glow(hot)}, [hot], {"E": (*hot, 255), "W": (250, 236, 214, 255)}, shadow=0.4, seed=73)


# ------------------------------------------------------------------------------- aves

def bird_leg(mat="beak", length=4):
    return [box(-0.5, 0, -0.5, 1, length, 1, mat), box(-1.5, length - 1, -2, 1, 1, 2, mat), box(0.5, length - 1, -2, 1, 1, 2, mat), box(-0.5, length - 1, -2.5, 1, 1, 2, mat), box(-0.5, length - 1, 0.5, 1, 1, 1, mat)]


def owl():
    """Búho: disco facial, penachos, pecho barrado, alas con puntas y garras."""
    head = part("head", (0, 14, 0), [box(-3.5, -7, -3, 7, 7, 6, "feather"), box(-3, -6, -3.6, 6, 5, 1, "disc", face=["R....R", "EKRRKE", "EERREE", "R....R", ".RRRR."]), box(-0.5, -3.6, -4.6, 1, 2, 1, "beak"), *pair(box(-3.6, -8.6, -2, 2, 2, 1, "dark"), box(-3.8, -10, -2, 1, 2, 1, "dark"))], anim="head")
    body = part("body", (0, 14, 0), [box(-3.5, 0, -3, 7, 7, 6, "feather"), box(-3, 0.5, -3.6, 6, 6, 1, "chest")], [part("tail", (0, 6, 2.5), [box(-2, 0, 0, 4, 4, 1, "wing")], anim="tail", rot=(30, 0, 0))])
    wing = part("wing_r", (-3.5, 14.5, 0), [box(-1, 0, -2.5, 1, 6, 6, "wing"), box(-1, 6, -0.5, 1, 2, 4, "dark")], anim="arm_r")
    leg = part("leg_r", (-1.6, 20.5, 0), bird_leg("beak", 3) + [box(-1, 0, -1, 2, 1, 2, "feather")], anim="leg")
    build("owl", [head, body, wing, mirror(wing), leg, mirror(leg)],
          {"feather": feathers((140, 102, 66), (100, 70, 44)), "dark": feathers((82, 56, 38), (60, 40, 28)), "wing": feathers((112, 80, 52), (64, 44, 30)), "disc": fur((222, 200, 164), 0.9), "chest": stripes((232, 216, 186), (150, 112, 74), 1), "beak": solid((226, 168, 54))},
          legend={"E": (255, 184, 40, 255), "K": (24, 16, 12, 255), "R": (150, 110, 70, 255)}, shadow=0.3, seed=74)


def raven():
    """Cuervo: barba en el cuello, pico curvo, alas de tres filas y cola en cuña."""
    head = part("head", (0, 15, -3), [box(-1.5, -3, -3, 3, 3, 4, "black", face=["...", "E.E", "..."]), box(-0.5, -2.4, -6, 1, 1, 3, "beak"), box(-0.5, -1.6, -5.4, 1, 1, 2, "beak"), box(-1, -0.6, -2, 2, 2, 2, "black")], anim="head")
    tail = part("tail", (0, 17, 3), [box(-1.5, -0.5, 0, 3, 1, 4, "wing"), box(-0.5, -0.4, 3, 1, 1, 2, "wing")], anim="tail", rot=(-12, 0, 0))
    body = part("body", (0, 18, 0), [box(-2, -3, -3, 4, 4, 6, "black"), box(-1.5, -2.5, -3.8, 3, 3, 1, "black")])
    wing = part("wing_r", (-2, 15.5, -2), [box(-1, 0, 0, 1, 3, 5, "wing"), box(-0.8, 0.5, 4, 1, 2, 3, "wing")], anim="wing")
    leg = part("leg_r", (-1, 19, 0), bird_leg("beak", 5), anim="leg")
    build("raven", [head, body, tail, wing, mirror(wing), leg, mirror(leg)], {"black": feathers((40, 40, 58), (26, 26, 40)), "wing": feathers((52, 54, 92), (22, 22, 36)), "beak": solid((58, 56, 62))}, legend={"E": (214, 220, 255, 255)}, shadow=0.3, seed=303)


def penguin():
    """Pingüino: babero blanco, mancha amarilla, aletas curvas y patas palmeadas."""
    head = part("head", (0, 8, 0), [box(-2.5, -5, -2.5, 5, 5, 5, "black", face=["DDDDD", "WE.EW", "WW.WW", ".....", "....."]), box(-0.5, -3, -5, 1, 1, 3, "beak"), box(-1, -2.6, -4, 2, 1, 2, "beak"), *pair(box(-2.8, -3.6, -1, 1, 3, 2, "gold"))], anim="head")
    body = part("body", (0, 8, 0), [box(-3, 0, -2.5, 6, 3, 5, "black"), box(-3.5, 2, -3, 7, 11, 6, "black"), box(-2.5, 0.6, -3.4, 5, 12, 1, "white"), box(-1.5, 0.2, -3, 3, 2, 1, "gold"), box(-1.5, 11, 2.6, 3, 3, 1, "black")], anim="breathe")
    flipper = part("wing_r", (-3.5, 10, 0), [box(-1, 0, -1.5, 1, 7, 3, "black"), box(-1, 7, -1, 1, 2, 2, "black")], anim="wing", rot=(0, 0, 14))
    foot = part("leg_r", (-1.7, 21, 0), [box(-1.5, 0, -1, 3, 2, 2, "black"), box(-1.5, 2, -3, 3, 1, 4, "beak"), box(-1.5, 2, -4, 1, 1, 1, "beak"), box(0.5, 2, -4, 1, 1, 1, "beak")], anim="leg")
    build("penguin", [head, body, flipper, mirror(flipper), foot, mirror(foot)], {"black": feathers((44, 48, 64), (28, 30, 42)), "white": fur((244, 244, 246), 0.92), "gold": solid((250, 190, 60)), "beak": solid((244, 146, 44))},
          legend={"E": (16, 16, 22, 255), "W": (240, 240, 244, 255), "D": (30, 32, 44, 255)}, shadow=0.4, seed=302)


def ostrich():
    """Avestruz: cuello en S, plumón revuelto, alas y cola blancas y patas musculosas de dos dedos."""
    head = part("head", (0, -9, 0), [box(-1.5, -3, -2, 3, 3, 4, "skin", face=["LLL", "E.E", "..."]), box(-1, -2, -5, 2, 1, 3, "beak"), box(-1, -1.2, -4.4, 2, 1, 2, "beak"), box(-0.5, -4, -1, 1, 1, 2, "down")], anim="head")
    neck = part("neck", (0, 7, -5), [box(-1, -9, -1, 2, 9, 2, "skin"), box(-1.5, -2, -1.5, 3, 4, 3, "white")], [head], rot=(6, 0, 0))
    body = part("body", (0, 10, 0), [box(-4, -4, -6, 8, 7, 7, "feather"), box(-4.5, -4.5, -2, 9, 8, 8, "feather"), box(-3, 2.6, -4, 6, 1, 8, "down")])
    wing = part("wing_r", (-4.5, 6.5, -2), [box(-1, 0, -2, 1, 6, 9, "feather"), box(-1.4, 4, 0, 1, 4, 8, "white")], anim="wing", rot=(0, -8, 12))
    tail = part("tail", (0, 6.5, 5.5), [box(-3, -3, 0, 6, 5, 2, "feather"), box(-3.5, -5, 1.5, 7, 6, 2, "white"), box(-2, -7, 2, 4, 2, 1, "white")], anim="tail", rot=(-35, 0, 0))
    leg = part("leg_r", (-2.2, 12, 0), [box(-1.5, 0, -2, 3, 5, 4, "leg"), box(-1, 5, -1, 2, 6, 2, "leg"), box(-1, 10.6, -3, 1, 1, 4, "beak"), box(0, 10.6, -2, 1, 1, 3, "beak")], anim="leg")
    build("ostrich", [neck, body, wing, mirror(wing), tail, leg, mirror(leg)],
          {"feather": feathers((52, 46, 46), (28, 24, 26)), "white": feathers((250, 246, 238), (214, 204, 190)), "down": fur((120, 104, 94)), "skin": fur((222, 168, 152), 0.88), "beak": solid((228, 188, 110)), "leg": scales((222, 170, 148), (172, 116, 98))},
          legend={"E": (20, 14, 12, 255), "L": (96, 70, 62, 255)}, scale=1.1, shadow=0.6, seed=97)


def roc():
    """Roc: águila gigante con cejas, pico ganchudo, alas de dos tramos con dedos y cola en abanico."""
    head = part("head", (0, 0, -4), [box(-2.5, -3, -5, 5, 5, 6, "white", face=["DD.DD", "DE.ED", ".....", ".....", "....."]), box(-1, -1.4, -8, 2, 2, 3, "beak"), box(-1, 0, -8.6, 2, 2, 1, "beak"), box(-1.5, -4, -1, 3, 2, 4, "white")], anim="head")
    neck = part("neck", (0, 19, -6), [box(-2.5, -2.5, -4, 5, 5, 5, "white")], [head])
    fingers = [box(-15 + i, -0.4, 3 + i * 2, 4, 1, 2, "dark") for i in range(3)]
    tip = part("tip_r", (-12, 0, 0), [box(-12, -0.5, -2, 12, 1, 10, "wing"), *fingers], anim="wing")
    wing = part("wing_r", (-3, 18.5, -2), [box(-12, -1, -3.5, 12, 2, 3, "brown"), box(-12, -0.5, -1, 12, 1, 11, "wing")], [tip], anim="wing")
    fan = part("tail", (0, 19.5, 6), [box(-3, -0.5, 0, 6, 1, 5, "brown"), box(-4, -0.4, 4, 8, 1, 6, "white")], anim="tail", rot=(-6, 0, 0))
    body = part("body", (0, 20, 0), [box(-3.5, -3, -6, 7, 6, 7, "brown"), box(-3, -2.5, 1, 6, 5, 6, "brown")])
    claw = part("claw_r", (-1.8, 22, 3), [box(-1.5, 0, -1.5, 3, 2, 3, "brown"), *[c | {"o": [c["o"][0], c["o"][1] + 1, c["o"][2]]} for c in bird_leg("beak", 3)]])
    build("roc", [body, neck, wing, mirror(wing), fan, claw, mirror(claw)],
          {"white": feathers((246, 242, 232), (216, 204, 180)), "brown": feathers((138, 92, 50), (96, 62, 34)), "wing": feathers((148, 98, 54), (58, 38, 24)), "dark": feathers((74, 48, 30), (44, 30, 20)), "beak": solid((246, 190, 48))},
          legend={"E": (255, 200, 60, 255), "D": (150, 110, 66, 255)}, scale=1.6, shadow=1.0, follow_pitch=True, seed=85)


def fowl(name, mats, shine, seed, comb, tail, legend=None):
    """Ave de corral del Nether: cresta, barbas, alas plegadas y cola encendida."""
    head = part("head", (0, -4, 0), [box(-2, -4, -3, 4, 4, 4, "feather", face=["DDDD", "E..E", "....", "...."]), box(-1, -2.4, -5, 2, 1, 2, "beak"), box(-1, -1.6, -4.6, 2, 1, 2, "beak"), box(-0.5, -0.6, -3.6, 1, 2, 1, "glow"), *comb], anim="head")
    neck = part("neck", (0, 16, -3), [box(-1.5, -4, -1.5, 3, 5, 3, "feather"), box(-2, -1, -2, 4, 3, 4, "chest")], [head], rot=(8, 0, 0))
    body = part("body", (0, 18, 0), [box(-3, -3, -4, 6, 6, 5, "feather"), box(-2.5, -3.5, 0, 5, 5, 5, "feather")])
    wing = part("wing_r", (-3, 15.5, -1), [box(-1, 0, -2, 1, 4, 6, "wing"), box(-0.8, 1, 3, 1, 2, 3, "glow")], anim="wing")
    leg = part("leg_r", (-1.6, 20, 0), [box(-1, 0, -1, 2, 1, 2, "feather"), *bird_leg("beak", 4)], anim="leg")
    build(name, [body, neck, wing, mirror(wing), part("tailfan", (0, 15.5, 4), tail, anim="tail", rot=(-30, 0, 0)), leg, mirror(leg)], {"beak": solid((236, 150, 44)), "glow": glow(shine), **mats}, [shine], {"E": (*shine, 255), "D": DARK, **(legend or {})}, shadow=0.35, seed=seed)


def fowls():
    ember = (255, 120, 40)
    fowl("ash_fowl", {"feather": feathers((134, 124, 126), (84, 74, 78)), "chest": feathers((170, 160, 160), (120, 110, 112)), "wing": feathers((92, 82, 86), (52, 44, 48))}, ember, 32,
         [box(-0.5, -7, -3, 1, 3, 1, "glow"), box(-0.5, -6.4, -1.6, 1, 3, 1, "glow"), box(-0.5, -5.8, -0.2, 1, 2, 1, "glow")], [box(-2, -4, 0, 4, 6, 1, "wing")] + [box(x, -h, 0.6, 1, h, 1, "glow") for x, h in ((-2.5, 6), (-0.5, 8), (1.5, 6))])
    flame = (255, 150, 40)
    fowl("ember_hen", {"feather": feathers((92, 56, 48), (58, 34, 32)), "chest": feathers((150, 74, 44), (92, 48, 36)), "wing": feathers((70, 42, 38), (40, 26, 26))}, flame, 332,
         [box(-0.5, -6, -2.6, 1, 2, 1, "glow"), box(-0.5, -5.4, -1.2, 1, 2, 2, "glow")], [box(-1.5, -3, 0, 3, 5, 2, "wing"), box(-1, -5, 0.4, 2, 2, 1, "glow")])


# ------------------------------------------------------------------------------- otras dimensiones y Nether

def void_bison():
    """Bisonte del vacío: giba lanuda, barba, cuernos anchos y estrellas en el lomo."""
    horn = part("horn_r", (-4, -2, -3), [box(-3, -1, -1, 3, 2, 2, "horn"), box(-4, -3, -0.5, 2, 2, 1, "horn"), box(-4, -5, -0.5, 1, 2, 1, "horn")], rot=(0, 10, 0))
    head = part("head", (0, 10, -9), [box(-4, -4, -7, 8, 9, 8, "coat", face=["MMMMMMMM", "MMMMMMMM", "ME....EM", "........", "........", "........", "........", "........", "........"]), box(-2.5, 1, -9, 5, 4, 3, "muzzle", face=[".....", "N...N", ".....", "....."]), box(-2, 5, -6, 4, 4, 4, "mane"), box(-4.5, -5, -5, 9, 4, 7, "mane", 0.1)],
                [horn, mirror(horn)] + ears(4, 0, -2, 2, 2, "mane", tilt=80), anim="head")
    body = part("body", (0, 12, 0), [box(-6, -6, -8, 12, 12, 9, "mane"), box(-5, -4, 1, 10, 9, 9, "coat"), box(-4.5, -9, -7, 9, 4, 7, "mane"), box(-3.5, -5, 1, 7, 1, 7, "star")])
    tail = part("tail", (0, 9, 10), [box(-0.5, 0, 0, 1, 7, 1, "coat"), box(-1, 6, -0.5, 2, 4, 2, "mane")], anim="tail", rot=(12, 0, 0))
    build("void_bison", [head, body, tail] + four(3.5, 17, -5, 7, [box(-2.5, -1, -2.5, 5, 4, 5, "mane", 0.1), *hoof(4, 7)[1:]], hoof(4, 7)),
          {"coat": fur((62, 48, 118)), "mane": fur((124, 100, 204), 0.62), "star": spotted((52, 40, 104), CYAN_GLOW, 0.2), "muzzle": solid((40, 30, 66)), "horn": IVORY, "hoof": solid((24, 18, 44)), "inner": solid((90, 60, 130))},
          [CYAN_GLOW], KEEN | {"E": CYAN_GLOW, "M": (124, 100, 204, 255)}, shadow=0.7, seed=31)


def crystal_hare():
    """Liebre de cristal: orejas translúcidas, cristales en el lomo y colita de nieve."""
    ear = part("ear_r", (-1.4, -3, -1), [box(-1, -4, -0.5, 2, 4, 1, "coat"), box(-1, -8, -0.5, 2, 4, 1, "gem"), box(-0.5, -6, -0.8, 1, 5, 1, "inner")], rot=(-10, 0, -12), anim="tendril")
    head = part("head", (0, -3, -3), [box(-2.5, -3, -4, 5, 5, 5, "coat", face=[".....", "E...E", "E...E", ".WWW.", ".WWW."]), box(-1, 0, -4.8, 2, 2, 1, "white"), box(-0.5, -0.4, -5.1, 1, 1, 1, "inner")], [ear, mirror(ear)], anim="head")
    body = part("body", (0, 0, 1), [box(-2.5, -2.5, -4, 5, 5, 4, "coat"), box(-3, -3, 0, 6, 6, 5, "coat"), box(-1.5, -1.5, 4.6, 3, 3, 2, "white")], shards("gem", (-1, -2, -1, 4, -20, -15, 2), (1.5, -3, 1, 5, -25, 15, 2), (-1, -3, 3, 4, -40, -8, 2)))
    back = part("leg_r", (-2.6, 1, 3), [box(-1, -2, -2, 2, 4, 4, "coat"), box(-1, 3, -4, 2, 1, 6, "white")], anim="leg")
    front = part("front_r", (-1.5, 1, -3), [box(-0.5, 0, -0.5, 1, 4, 1, "coat"), box(-0.5, 3, -1.5, 1, 1, 1, "white")], anim="leg", phase=1)
    core = part("core", (0, 19, 0), [], [head, body, back, mirror(back), front, mirror(front)], anim="hop")
    build("crystal_hare", [core], {"coat": fur((186, 222, 240), 0.85), "white": fur((248, 252, 255), 0.93), "gem": crystal((226, 250, 255), (70, 160, 230)), "inner": solid((250, 176, 200))}, legend={"E": (74, 40, 150, 255), "W": (248, 252, 255, 255)}, shadow=0.25, seed=33)


def magma_hound():
    """Sabueso de magma: placas de basalto, fauces de lava, púas y cola llameante."""
    lava = (255, 130, 30)
    head = part("head", (0, 12, -7), [box(-3.5, -4, -4, 7, 7, 6, "rock", face=["DDDDDDD", "D.D.D.D", "DE...ED", ".......", ".......", ".......", "......."]), box(-2, -0.6, -8, 4, 2, 4, "crust"), box(-1.5, 1.2, -7.4, 3, 1, 4, "glow"), *pair(box(-1.8, 1.2, -7.8, 1, 2, 1, "tooth"), box(-3.6, -7, -1, 2, 3, 2, "crust"))],
                [part("jaw", (0, 2.4, -3), [box(-1.5, 0, -4, 3, 1, 5, "crust")], anim="jaw")], anim="head")
    body = part("body", (0, 14, 0), [box(-4, -4, -6, 8, 8, 7, "rock"), box(-3.5, -3, 1, 7, 6, 6, "rock"), box(-2.5, -4.6, -5, 5, 1, 11, "glow"), box(-4.4, -4.6, -5, 2, 3, 5, "crust"), box(2.4, -4.6, -5, 2, 3, 5, "crust")], shards("crust", (0, -4, -4, 4, -25, 0, 2), (0, -4, 0, 4, -30, 0, 2), (0, -4, 4, 3, -35, 0, 2)))
    tail = part("tail", (0, 11.5, 6.5), [box(-1, -1, 0, 2, 2, 5, "rock")], [part("flame", (0, 0, 5), [box(-1.5, -2, -0.5, 3, 3, 4, "glow"), box(-0.5, -3, 2, 1, 2, 3, "glow")], anim="tail", phase=0.4)], anim="tail", rot=(-35, 0, 0))
    build("magma_hound", [head, body, tail] + four(2.4, 17, -4, 4.5, paw(3, 7, "rock", "crust", "tooth")), {"rock": rocky((62, 52, 56), lava, 0.5), "crust": rocky((42, 35, 39)), "tooth": IVORY, "glow": glow(lava)}, [lava], {"E": (*lava, 255), "D": (34, 28, 32, 255)}, shadow=0.6, seed=82)


def nether_beasts():
    """Animales de granja del Nether (nether/NetherBeasts)."""
    lava = (255, 120, 30)
    nostril = ["......", ".N..N.", "......", "......"]
    # Toro de magma: testuz ancha, cuernos hacia delante, anilla y giba
    horn = part("horn_r", (-4, -3, -2), [box(-3, -1, -1, 3, 2, 2, "horn"), box(-4, -1.5, -4, 2, 2, 4, "horn"), box(-3.5, -2, -7, 1, 1, 3, "horn")], rot=(0, 12, 10))
    head = part("head", (0, 9, -9), [box(-4, -4, -6, 8, 8, 7, "hide", face=["DDDDDDDD", "D......D", "DEE..EED", "........", "........", "........", "........", "........"]), box(-3, 0, -9, 6, 4, 3, "snout", face=nostril), box(-1, 3, -9.6, 2, 2, 1, "gold")], [horn, mirror(horn)] + ears(4, -1, 0, 2, 3, "crust", "snout", 80), anim="head")
    body = part("body", (0, 11, 0), [box(-6, -5, -9, 12, 11, 10, "hide"), box(-5.5, -4, 1, 11, 9, 9, "hide"), box(-4, -7, -7, 8, 3, 8, "crust"), box(-1.5, -7.6, -6, 3, 1, 6, "glow"), box(-1, -4.6, 1, 2, 1, 7, "glow")])
    tail = part("tail", (0, 7, 10), [box(-0.5, 0, 0, 1, 8, 1, "crust"), box(-1, 7, -0.5, 2, 3, 2, "glow")], anim="tail", rot=(15, 0, 0))
    build("magma_bull", [head, body, tail] + four(3.5, 16, -6, 7, hoof(4, 8, "hide", "crust", "crust"), [box(-2.5, -4, -2.5, 5, 7, 5, "hide", 0.1), *hoof(4, 8, "hide", "crust", "crust")[1:]]),
          {"hide": rocky((80, 44, 36), lava, 0.55), "crust": rocky((46, 32, 32)), "snout": solid((120, 68, 56)), "horn": crystal((90, 84, 90), (30, 26, 30)), "gold": solid((250, 190, 60)), "glow": glow(lava)}, [lava], {"E": (*lava, 255), "N": (30, 10, 8, 255), "D": (40, 26, 26, 255)}, shadow=0.8, seed=330)
    # Oveja carmesí: vellón de hongo con setas y espinas
    eyes = (255, 90, 60)
    shroom = [box(-3, -8, -3, 1, 2, 1, "stem"), box(-4.5, -10, -4.5, 4, 2, 4, "cap"), box(2, -7, 3, 1, 1, 1, "stem"), box(1, -9, 2, 3, 2, 3, "cap")]
    head = part("head", (0, 12, -7), [box(-2.5, -3, -5, 5, 6, 6, "face", face=[".....", "E...E", ".....", ".....", ".N.N.", "....."]), box(-3, -4.6, -3, 6, 3, 5, "wool", 0.1)], ears(2.8, -1, -1, 2, 3, "face", "cap", 80), anim="head")
    body = part("body", (0, 14, 0), [box(-5, -5.5, -7, 10, 9, 7, "wool"), box(-4.5, -5, 0, 9, 9, 7, "wool"), *shroom], shards("spike", (0, -5, -5, 3, -20, 0), (3, -5, -4, 3, -20, 25), (-3, -5, 4, 3, -30, -25), (0, -5, 1, 3, -30, 0), (-5, -1, -3, 3, 0, -70), (5, -1, 1, 3, 0, 70)) + [part("tail", (0, -2, 7), [box(-1, 0, 0, 2, 3, 2, "wool")], anim="tail")])
    build("crimson_sheep", [head, body] + four(2.6, 18, -5, 5, [box(-2, -1, -2, 4, 3, 4, "wool", 0.1), *hoof(3, 6, "face", "hoof")[1:]]),
          {"wool": fleece((172, 34, 46)), "face": fur((74, 28, 34)), "cap": spotted((190, 40, 40), (255, 190, 90), 0.22), "stem": solid((236, 200, 160)), "spike": IVORY, "hoof": solid((34, 16, 20))}, legend={"E": (*eyes, 255), "N": (30, 10, 14, 255)}, shadow=0.6, seed=331)
    # Conejo de ceniza: orejas con brasas, ojos rojos y paletas
    head = part("head", (0, 17, -3), [box(-2, -4, -4, 4, 4, 5, "coat", face=["....", "E..E", "....", ".TT."]), box(-1, -1.4, -4.8, 2, 1, 1, "belly"), box(-1, -0.4, -4.4, 2, 1, 1, "tooth")], ears(1.2, -3.6, 0, 2, 6, inner="ember", tilt=10), anim="head")
    body = part("body", (0, 20, 1), [box(-2.5, -3, -3, 5, 5, 4, "coat"), box(-3, -3.5, 1, 6, 6, 4, "coat"), box(-1, -2, 4.8, 2, 2, 2, "ember")])
    build("ash_hare", [head, body] + four(1.5, 21, -1.5, 4, [box(-1, 0, -1, 2, 3, 2, "coat"), box(-1, 2.2, -1.8, 2, 1, 1, "belly")], [box(-1, -2, -1.5, 2, 4, 4, "coat"), box(-1, 2, -3, 2, 1, 5, "belly")], bx=2.4),
          {"coat": fur((98, 92, 98), 0.72), "belly": fur((160, 152, 156), 0.9), "ember": gradient((250, 150, 60), (180, 50, 30)), "tooth": IVORY}, legend={"E": (240, 50, 40, 255), "T": (240, 234, 214, 255)}, shadow=0.4, seed=333)
    # Cabra de basalto: cuernos en espiral, barba y lomo de columnas
    horn = part("horn_r", (-1.6, -3, -2), [box(-1, -3, -1, 2, 3, 2, "horn")], [part("bend", (0, -3, 0), [box(-1, -1.4, 0, 2, 2, 4, "horn"), box(-0.5, 0, 3, 1, 3, 1, "horn")], rot=(-10, 0, 0))], rot=(-20, 0, -14))
    head = part("head", (0, 9, -7), [box(-2.5, -3, -6, 5, 5, 7, "coat", face=[".....", "E...E", ".....", ".....", "....."]), box(-1.5, -0.4, -7.6, 3, 2, 2, "beard"), box(-1, 2, -5, 2, 4, 2, "beard")], [horn, mirror(horn)] + ears(2.4, -1, 0, 2, 3, tilt=80), anim="head")
    rock = [box(x, -h, z, 2, h - 3, 2, "rock") for x, z, h in ((-3, -5, 7), (-1, -4, 8), (1, -5, 7), (-2, -1, 7), (0, 0, 8), (2, -1, 6), (-1, 3, 7), (1, 4, 6))]
    body = part("body", (0, 13, 0), [box(-4.5, -5, -7, 9, 9, 7, "coat"), box(-4, -4.5, 0, 8, 8, 7, "coat"), box(-3.5, 3.4, -5, 7, 2, 10, "beard"), *rock], [part("tail", (0, -3, 7), [box(-1, -2, 0, 2, 3, 1, "beard")], anim="tail")])
    build("basalt_goat", [head, body] + four(2.6, 17, -5, 5, hoof(3, 7, foot="hoof")),
          {"coat": fur((84, 80, 90), 0.72), "rock": stripes((98, 96, 104), (66, 64, 72), 2), "horn": stripes((230, 218, 196), (186, 170, 142), 1), "beard": fur((210, 200, 188), 0.82), "hoof": solid((36, 34, 40)), "inner": solid((190, 130, 120))}, legend={"E": (255, 150, 40, 255)}, shadow=0.6, seed=334)
    fowls()


def void_beetle():
    """Escarabajo del vacío: cuerno en Y, élitros partidos con luz entre ellos y patas articuladas."""
    horn = part("horn", (0, -2, -3), [box(-1, -6, -1, 2, 6, 2, "horn"), *pair(box(-3, -8, -0.5, 2, 3, 1, "horn"))], rot=(35, 0, 0))
    mandible = part("mandible_r", (-2, 1, -4), [box(-1, -0.5, -4, 1, 1, 4, "horn"), box(0, -0.5, -4, 1, 1, 1, "horn")], anim="jaw")
    head = part("head", (0, 17, -8), [box(-3.5, -2.5, -4, 7, 5, 5, "chitin", face=[".......", "EE...EE", ".......", ".......", "......."])], [horn, mandible, mirror(mandible)], anim="head")
    wing = [box(-6.5, -6, -3, 6, 5, 11, "shell"), box(0.5, -6, -3, 6, 5, 11, "shell"), box(-0.5, -5.6, -3, 1, 4, 11, "glow"), box(-6, -5, 7, 12, 4, 2, "shell")]
    body = part("body", (0, 16, 0), [box(-6, -2, -8, 12, 5, 16, "chitin"), box(-6.5, -5, -8, 13, 4, 5, "plate"), box(-1, -6, -8, 2, 2, 4, "horn"), *wing])
    legs_ = []
    for i, (z, turn) in enumerate(((-5, -20), (0, 0), (5, 20))):
        shin = part("shin", (-5, 0, 0), [box(-7, -0.5, -0.5, 7, 1, 1, "horn")], rot=(0, 0, -75))
        leg = part(f"leg_{i}_r", (-5.5, 17.5, z), [box(-6, -1, -1, 6, 2, 2, "chitin")], [shin], anim="leg", phase=i % 2, rot=(0, turn, 16))
        legs_ += [leg, mirror(leg)]
    build("void_beetle", [head, body] + legs_, {"chitin": rocky((40, 24, 60)), "plate": rocky((64, 34, 104), VOID_GLOW, 0.68), "shell": crystal((132, 76, 200), (44, 22, 84)), "horn": crystal((222, 206, 240), (98, 70, 134)), "glow": glow(VOID_GLOW)},
          [VOID_GLOW], {"E": CYAN_GLOW}, scale=1.4, shadow=1.0, seed=71)


# ------------------------------------------------------------------------------- mar

def leviathan_hatchling():
    """Cría de leviatán: cuernitos de coral, branquias, aletas con radios y cola de abanico."""
    shine = (90, 255, 230)
    gill = part("gill_r", (-2.2, -1, -1), [box(-3, -2, 0, 3, 4, 0, "fin")], anim="tendril", rot=(0, -30, 0))
    horn = part("horn_r", (-1.5, -3, -1), [box(-0.5, -3, -0.5, 1, 3, 1, "bone")], rot=(-30, 0, -14))
    head = part("head", (0, -1, -3), [box(-2.5, -3, -5, 5, 5, 5, "scales"), box(-1.5, -1, -7.6, 3, 2, 3, "scales"), *pair(box(-3, -2, -4, 1, 2, 2, "eye")), box(0, -5.4, -4, 0, 3, 5, "fin")],
                [horn, mirror(horn), gill, mirror(gill), part("jaw", (0, 1, -4), [box(-1, 0, -3, 2, 1, 4, "belly")], anim="jaw")], anim="head")
    fin = lambda n, z, ph: part(n, (-2.4, 2, z), [box(-5, 0, -1, 5, 0, 4, "fin"), box(-4, -0.4, -1, 4, 1, 1, "bone")], anim="leg", phase=ph, rot=(0, 15, -14))
    segs = None
    for i in reversed(range(4)):
        w = 5 - i
        boxes = [box(-w / 2, -w / 2, 0, w, w, 4, "scales"), box(0, -w / 2 - 2, 0, 0, 2, 4, "fin")]
        if i == 3:
            boxes += [box(0, -5, 3, 0, 9, 6, "fin"), box(-3, 0, 3, 6, 0, 4, "fin")]
        segs = part(f"seg{i}", (0, 0, 4), boxes, [segs] if segs else [], anim="tail", phase=0.25 * (i + 1))
    front, back = fin("fin_fr", -1, 0), fin("fin_br", 2.6, 1)
    body = part("body", (0, 20, -2), [box(-3, -2.5, -3, 6, 5, 7, "scales"), box(-2, 1.7, -2, 4, 1, 5, "belly"), box(0, -4.5, -2, 0, 2, 6, "fin")], [head, front, mirror(front), back, mirror(back), segs], anim="breathe")
    build("leviathan_hatchling", [body], {"scales": hide((22, 84, 112), (46, 146, 156), (160, 220, 196), (16, 60, 84)), "belly": scales((190, 236, 206), (130, 190, 170)), "bone": gradient((255, 214, 180), (224, 120, 110)), "fin": gradient((110, 236, 220), (24, 100, 130)), "eye": glow(shine)},
          [shine], shadow=0.5, seed=75)


def abyssal_manta():
    """Manta abisal: alas en dos tramos, cuernos cefálicos, branquias, lunares de luz y cola con aguijón."""
    shine = (43, 220, 200)
    body = part("body", (0, 21, 0), [box(-5, -2, -7, 10, 3, 13, "skin"), box(-3.5, -2.8, -5, 7, 1, 9, "skin"), box(-4, -1, -9, 8, 2, 2, "skin", face=["E......E", "KKKKKKKK"]), box(-4, 0.6, -6, 8, 1, 10, "belly"), *[box(-1, -3.2, z, 2, 1, 1, "glow") for z in (-3, 0, 3)]], anim="bob")
    horn = part("horn_r", (-3, 21, -8.6), [box(-1, -1, -4, 1, 2, 4, "skin"), box(-0.6, -0.6, -5, 1, 1, 1, "belly")], rot=(0, -12, 0))
    tip = part("wing_tip_r", (-10, 0, 0), [box(-7, -0.5, -3, 7, 1, 7, "skin"), box(-10, -0.4, 0, 3, 1, 3, "belly")], anim="wing")
    wing = part("wing_r", (-5, 20.5, -1), [box(-10, -1, -6, 10, 1, 12, "skin"), *[box(-3 - i * 3, -1.4, -2 + i, 2, 1, 2, "glow") for i in range(3)]], [tip], anim="wing")
    tail = part("tail", (0, 20.5, 6), [box(-0.5, -0.5, 0, 1, 1, 9, "belly")], [part("sting", (0, 0, 9), [box(-0.5, -0.5, 0, 1, 1, 8, "belly"), box(0, -2.5, 0, 0, 3, 3, "skin"), box(-0.5, -1, 7, 1, 2, 2, "glow")], anim="tail", phase=0.5)], anim="tail")
    build("abyssal_manta", [body, horn, mirror(horn), wing, mirror(wing), tail], {"skin": spotted((24, 56, 122), (54, 116, 190), 0.16), "belly": fur((206, 232, 240), 0.92), "glow": glow(shine)}, [shine], {"E": (*shine, 255), "K": (10, 22, 50, 255)}, scale=1.6, shadow=0.6, seed=73)


def coconut_crab():
    """Cangrejo cocotero: caparazón violeta y naranja con un coco a cuestas."""
    crab("coconut_crab", {"shell": spotted((96, 62, 118), (214, 110, 60), 0.3), "plate": rocky((78, 48, 92)), "claw": gradient((240, 140, 70), (150, 70, 60)), "belly": solid((236, 194, 150)), "eye": solid((22, 18, 22)), "coco": bark((112, 74, 44)), "leaf": solid((92, 160, 60))}, 331, shadow=0.5, scale=0.8,
         back=[box(-3, -10, 0, 6, 5, 6, "coco"), box(-2, -11, 1, 4, 1, 4, "coco"), box(-2, -11.4, 2, 5, 0, 2, "leaf")])


# ------------------------------------------------------------------------------- bichos

def scorpion():
    """Escorpión: caparazón en placas, pinzas que se abren, patas articuladas y cola con aguijón."""
    head = part("head", (0, 19, -6), [box(-3, -2, -4, 6, 4, 4, "shell", face=["......", "E.EE.E", "......", ".KKKK."]), *pair(box(-2, 1, -5, 1, 1, 2, "plate"))], anim="head")
    body = part("body", (0, 19, 0), [box(-4, -2, -6, 8, 4, 12, "shell"), *[box(-4.5, -3, z, 9, 2, 3, "plate") for z in (-6, -2, 2)], box(-3, -3.4, 5, 6, 3, 2, "plate")])
    finger = part("finger", (0.5, 0, -8), [box(-0.5, -1, -4, 1, 2, 4, "sting")], anim="jaw", rot=(0, -14, 0))
    claw = part("arm_r", (-4, 20, -6), [box(-4, -1, -2, 4, 2, 2, "shell"), box(-4, -1, -5, 2, 2, 4, "shell"), box(-4.5, -1.5, -9, 4, 3, 5, "plate"), box(-4.5, -1, -12, 1, 2, 4, "sting")], [part("hand", (-2, 0, 0), [], [finger])], anim="arm_r", rot=(0, 12, 0))
    sting = part("sting", (0, 0, 4), [box(-1.5, -1.5, 0, 3, 3, 3, "plate"), box(-0.5, -0.5, 3, 1, 1, 3, "sting"), box(-0.5, 0.4, 5, 1, 1, 1, "sting")], rot=(35, 0, 0))
    seg = sting
    for i, w in ((3, 2), (2, 3), (1, 3)):
        seg = part(f"tail{i}", (0, 0, 4), [box(-w / 2, -w / 2, 0, w, w, 4, "shell"), box(-w / 2, -w / 2 - 0.6, 1, w, 1, 2, "plate")], [seg], rot=(42, 0, 0))
    tail = part("tail", (0, 17.5, 6), [box(-2, -1.5, 0, 4, 3, 4, "shell")], [seg], anim="tail", rot=(30, 0, 0))
    legs_ = []
    for i, (z, turn) in enumerate(((-4, -26), (-1, -8), (2, 10), (4, 28))):
        shin = part("shin", (-6, 0, 0), [box(-7, -0.5, -0.5, 7, 1, 1, "sting")], rot=(0, 0, -80))
        leg = part(f"leg_{i}_r", (-4, 19.5, z), [box(-6, -0.5, -1, 6, 1, 2, "shell")], [shin], anim="leg", phase=i % 2, rot=(0, turn, 25))
        legs_ += [leg, mirror(leg)]
    build("scorpion", [head, body, claw, mirror(claw), tail] + legs_, {"shell": rocky((176, 118, 52)), "plate": gradient((214, 156, 76), (130, 82, 38)), "sting": gradient((92, 54, 30), (36, 20, 14))}, legend={"E": (20, 10, 10, 255), "K": (70, 40, 20, 255)}, scale=1.1, shadow=0.8, seed=102)


def spider(name, mats, shine, seed, face, back=(), sides=(), scale=1.0, web=()):
    """Araña: cabeza con quelíceros, tórax, abdomen en tres piezas y ocho patas con rodilla."""
    fang = part("fang_r", (-1.6, 2, -5.6), [box(-1, 0, -1, 2, 2, 2, "shell"), box(-0.5, 2, -0.5, 1, 2, 1, "fang")], anim="jaw", rot=(10, 0, 0))
    head = part("head", (0, 0, -3), [box(-3.5, -4, -6, 7, 6, 6, "shell", face=face), box(-2.5, -5, -4, 5, 1, 4, "shell")], [fang, mirror(fang)], anim="head")
    thorax = part("thorax", (0, 16, 0), [box(-3.5, -3, -3, 7, 6, 7, "shell")], [head])
    abdomen = part("abdomen", (0, 15, 4), [box(-3, -3, -1, 6, 5, 2, "shell"), box(-5, -6, 1, 10, 9, 9, "body"), box(-4, -5, 9, 8, 7, 3, "body"), box(-4, -7, 2, 8, 1, 7, "body"), box(-1, 0, 12, 2, 2, 1, "fang"), *back], list(sides), anim="breathe")
    legs_ = []
    for i, (z, yaw) in enumerate(((-2, 40), (-0.7, 15), (0.7, -15), (2, -40))):
        foot = part("foot", (-9, 0, 0), [box(-6, -0.5, -0.5, 6, 1, 1, "claw")], rot=(0, 0, -20))
        knee = part("knee", (-9, 0, 0), [box(-9, -1, -1, 9, 2, 2, "leg")], [foot], rot=(0, 0, -75))
        leg = part(f"leg{i}_r", (-3, 16, z), [box(-9, -1, -1, 10, 2, 2, "leg", 0.15)], [knee], anim="crawl", phase=i % 2, rot=(0, yaw, 28))
        legs_ += [leg, mirror(leg)]
    build(name, [thorax, abdomen] + legs_, mats, [shine], {"E": (*shine, 255), "K": DARK}, scale=scale, shadow=0.9, seed=seed)


def spiders():
    red = (255, 60, 40)
    spider("mine_weaver", {"shell": fur((74, 66, 64), 0.7), "body": spotted((66, 58, 56), (214, 206, 196), 0.12), "leg": stripes((84, 74, 70), (48, 42, 42), 2), "claw": solid((38, 32, 32)), "fang": IVORY, "lamp": glow((255, 210, 110)), "iron": riveted((120, 112, 104))},
           red, 22, [".......", "KEKKKEK", "KKE.EKK", ".E...E.", ".......", "......."], back=[box(-2, -8.4, 4, 4, 2, 4, "iron"), box(-1.5, -10.4, 4.5, 3, 2, 3, "lamp"), box(-2, -11, 4, 4, 1, 4, "iron")])
    glowing = (255, 110, 60)
    spider("crimson_spider", {"shell": leafy((140, 28, 40)), "body": leafy((158, 34, 46), (70, 200, 184)), "leg": bark((112, 28, 42)), "claw": solid((52, 14, 22)), "fang": IVORY, "cap": spotted((196, 44, 44), (255, 190, 90), 0.2), "stem": solid((236, 196, 160)), "glow": glow(glowing)},
           glowing, 84, [".......", ".E.E.E.", "KEE.EEK", ".......", ".......", "......."], back=[box(-3, -9, 4, 1, 2, 1, "stem"), box(-4.5, -11, 2.5, 4, 2, 4, "cap"), box(2, -9, 6, 1, 2, 1, "stem"), box(1, -10.4, 5, 3, 2, 3, "cap"), *pair(box(-3, 0, 11.6, 2, 2, 1, "glow"))])


def sculk_bugs():
    """Bichos del Abismo de Sculk: ácaro y rastreador profundo de cuatro anillos."""
    shine = (40, 230, 215)
    base = {"shell": spotted((18, 52, 62), (34, 104, 112), 0.2), "plate": rocky((12, 36, 46), shine, 0.6), "claw": gradient((60, 120, 124), (10, 26, 32)), "bone": IVORY, "glow": glow(shine), "horn": gradient((60, 170, 170), (12, 44, 52))}
    antenna = part("antenna_r", (-1.5, -2, -2), [box(-0.5, -4, -0.5, 1, 4, 1, "horn"), box(-1, -5, -1, 2, 1, 2, "glow")], anim="tendril", rot=(20, 0, -20))
    head = part("head", (0, 0, -4), [box(-2.5, -2, -3, 5, 4, 3, "shell", face=[".....", "EE.EE", ".....", "....."]), *pair(box(-2, 1, -4.4, 1, 1, 2, "bone"))], [antenna, mirror(antenna)], anim="head")
    legs_ = []
    for i, (z, yaw) in enumerate(((-2, -25), (0, 0), (2, 25))):
        leg = part(f"leg{i}_r", (-3, 1, z), [box(-3, -0.5, -0.5, 3, 1, 1, "claw"), box(-3, 0, -0.5, 1, 3, 1, "claw")], anim="crawl", phase=i % 2, rot=(0, yaw, 10))
        legs_ += [leg, mirror(leg)]
    body = part("body", (0, 20.5, 0), [box(-3, -2, -4, 6, 4, 8, "shell"), box(-3.5, -3, -3, 7, 2, 3, "plate", 0.1), box(-3.5, -3, 1, 7, 2, 3, "plate", 0.1), box(-1, -3.6, -2, 2, 1, 5, "glow"), box(-1, -1, 4, 2, 2, 2, "claw")], [head] + legs_, anim="breathe")
    build("sculk_mite", [body], base, [shine], {"E": (*shine, 255)}, shadow=0.3, seed=46)

    feeler = part("feeler_r", (-2.5, -2, -4), [box(-0.5, -0.5, -7, 1, 1, 7, "horn"), box(-1, -1, -8, 2, 2, 1, "glow")], anim="tendril", rot=(-20, 25, 0))
    mandible = part("mandible_r", (-3, 1, -5), [box(-1, -0.5, -3, 1, 1, 3, "bone"), box(0, -0.5, -3, 1, 1, 1, "bone")], anim="jaw", rot=(0, -10, 0))
    seg = part("sting", (0, 0, 6), [box(-0.5, -4, 1, 1, 4, 1, "bone"), box(-1, -1.5, 0, 2, 3, 3, "glow"), box(-0.5, -6, 2, 1, 3, 1, "glow")], anim="tail")
    for i in reversed(range(4)):
        w = (10, 10, 9, 7)[i]
        leg = part("leg_r", (-w / 2, 1.5, 3), [box(-6, -1, -1, 6, 2, 2, "claw")], [part("shin", (-5.5, 0, 0), [box(-5, -0.5, -0.5, 5, 1, 1, "bone")], rot=(0, 0, -55))], anim="crawl", phase=i % 2, rot=(0, 0, -10))
        extra = []
        if i == 0:
            face = ["........", ".EE..EE.", "........", "..E..E..", "........", "........"]
            extra = [part("head", (0, 0, 0), [box(-4, -3, -5, 8, 6, 5, "shell", face=face), box(-4.5, -4, -4, 9, 2, 4, "plate")], [feeler, mirror(feeler), mandible, mirror(mandible)], anim="head")]
        seg = part(f"seg{i + 1}", (0, 18, -8) if i == 0 else (0, 0, 6), [box(-w / 2, -3, 0, w, 6, 6, "shell"), box(-w / 2 - 0.5, -4, 0.5, w + 1, 3, 5, "plate"), box(-1, -4.6, 1, 2, 1, 3, "glow")], extra + [seg, leg, mirror(leg)], anim="tail" if i else "none", phase=0.3 * i)
    build("deep_crawler", [seg], base, [shine], {"E": (*shine, 255)}, shadow=0.8, seed=44)


def firefly():
    """Luciérnaga: tórax rojo, élitros abiertos, alas y farolillo que brilla."""
    shine = (250, 250, 110)
    body = part("body", (0, 22, 0), [box(-1, -1, -2, 2, 2, 2, "shell"), box(-1, -1, 0, 2, 2, 3, "light"), box(-0.5, -1, -3, 1, 1, 1, "red"), *pair(box(-1, -2, -4, 1, 1, 2, "shell")), *pair(box(-1, 1, -1, 1, 1, 1, "shell"))], anim="bob")
    case = part("case_r", (-0.5, 21, -1.5), [box(-0.5, -1, 0, 1, 1, 3, "shell")], rot=(12, -18, 0))
    wing = part("wing_r", (-1, 20.6, -1), [box(-4, 0, 0, 4, 0, 3, "wing")], anim="wing")
    build("firefly", [body, case, mirror(case), wing, mirror(wing)], {"shell": solid((58, 48, 30), 6), "red": solid((200, 70, 40)), "light": glow(shine), "wing": solid((214, 232, 236), 4)}, [shine], shadow=0.1, seed=304)


def ore_slime():
    """Limo de mena: corteza de piedra resquebrajada sobre gelatina, con pepitas y lágrimas de mineral."""
    gem = lambda i, x, y, z, rx, rz, w, m: part(f"gem{i}", (x, y, z), [box(-w / 2, -w / 2, -w / 2, w, w, w, m)], rot=(rx, 25, rz))
    chunks = [gem(0, 2.6, -4.6, -1, 20, 12, 3, "iron"), gem(1, -4.4, -1, 1, 0, 30, 3, "gold"), gem(2, -1.4, -5, 2, 30, 0, 3, "copper"), gem(3, 4.4, 1, 2, 15, 20, 3, "gold"), gem(4, -2.8, -4.4, -2.6, 35, 20, 2, "gem"), gem(5, 1.4, 2, 4.4, 20, 20, 3, "iron")]
    body = part("body", (0, 20, 0), [box(-4, -4, -4, 8, 8, 8, "goo", face=["........", ".EE..EE.", ".EK..KE.", "........", ".MMMMMM.", ".MTMMTM.", "........", "........"]), box(-4.5, 1, -4.5, 3, 3, 9, "rock"), box(2, -4.5, -4.5, 3, 3, 3, "rock"), box(-1, -4.5, -1, 5, 2, 5, "rock")], chunks, anim="breathe")
    build("ore_slime", [body], {"goo": spotted((132, 146, 156), (176, 192, 200), 0.2), "rock": rocky((108, 108, 112)), "iron": crystal((240, 206, 180), (170, 118, 90)), "gold": crystal((255, 232, 120), (200, 140, 30)), "copper": spotted((214, 122, 80), (96, 176, 150), 0.3), "gem": crystal((170, 250, 240), (40, 160, 170))},
          legend={"E": (250, 250, 240, 255), "K": (24, 24, 30, 255), "M": (44, 48, 58, 255), "T": (236, 236, 226, 255)}, shadow=0.25, slime_size=True, seed=24)


def soul_wisp():
    """Fuego fatuo de almas: calavera con mandíbula suelta, melena de llamas y tres almas que giran."""
    shine = (90, 230, 255)
    head = part("head", (0, 14, 0), [box(-3.5, -7, -3.5, 7, 6, 7, "bone", face=[".......", ".KK.KK.", ".KE.EK.", ".KK.KK.", "...K...", "......."]), box(-2.5, -1, -3.4, 5, 1, 5, "bone", face=["K.K.K"])],
                [part("jaw", (0, 0, 0), [box(-2.5, 0, -3.2, 5, 2, 5, "bone", face=["K.K.K", "....."])], anim="jaw", rot=(10, 0, 0)), *[part(f"hair{i}", (x, -6.6, z), [box(-1, -h, -1, 2, h, 2, "flame"), box(-0.5, -h - 2, -0.5, 1, 2, 1, "glow")], anim="tendril", phase=i * 0.7, rot=(-r, 0, x * 6)) for i, (x, z, h, r) in enumerate(((-2.4, 0, 3, 5), (0, -1, 5, 0), (2.4, 0, 4, 5), (-1.4, 2.4, 4, 25), (1.6, 2.4, 3, 25)))]], anim="bob")
    tail = part("tail", (0, 16, 0), [box(-2, 0, -2, 4, 3, 4, "flame"), box(-1.5, 3, -1.5, 3, 2, 3, "flame"), box(-0.5, 5, -0.5, 1, 2, 1, "glow")], anim="tendril")
    souls = part("flames", (0, 14, 0), [], [part(f"soul{i}", (7 * math.cos(a), (-2, 1, -4)[i], 7 * math.sin(a)), [box(-1, -1, -1, 2, 2, 2, "glow"), box(-0.5, -3, -0.5, 1, 2, 1, "flame")]) for i, a in enumerate((0.5, 2.6, 4.7))], anim="spin")
    build("soul_wisp", [head, tail, souls], {"bone": fur((226, 238, 236), 0.86), "flame": gradient((190, 250, 255), (30, 130, 200)), "glow": glow(shine)}, [shine], {"E": (*shine, 255), "K": (22, 44, 58, 255)}, shadow=0.3, seed=83)


def mimic():
    """Mímico: cofre de tablones con herrajes, dientes en las dos mitades, ojos bajo la tapa, lengua y patitas."""
    shine = (255, 210, 70)
    row = lambda y, z0: [box(x, y, z0, 1, 2, 1, "tooth") for x in (-6, -4, -2, 1, 3, 5)]
    side = lambda y, z0: pair(*[box(-6.5, y, z0 + z, 1, 2, 1, "tooth") for z in (-3, 0, 3)])
    eye = part("eye_r", (-3, 0.5, -8), [box(-1, -1, -1, 2, 2, 2, "glow"), box(-0.5, -0.5, -1.3, 1, 1, 1, "gum")])
    lid = part("lid", (0, -10, 7), [box(-7, -5, -14, 14, 5, 14, "wood"), box(-7.5, -5.5, -11, 15, 6, 2, "metal"), box(-7.5, -5.5, -4, 15, 6, 2, "metal"), box(-1, -2, -15, 2, 4, 1, "gold"), box(-6, -0.4, -13, 12, 1, 12, "gum"), *row(0, -13.6), *side(0, -7)], [eye, mirror(eye)], anim="lid")
    tongue = part("tongue", (0, -10, -5), [box(-2, -1, 0, 4, 1, 8, "tongue")], [part("tip", (0, -0.5, 0), [box(-1.5, -4, -0.5, 3, 4, 1, "tongue")], anim="lid", phase=1)])   # cerrado, la punta queda dentro de la tapa
    foot = pair(box(-6, -2, -8, 3, 2, 3, "metal"), box(-6, -2, 5, 3, 2, 3, "metal"))
    base = part("base", (0, 24, 0), [box(-7, -10, -7, 14, 9, 14, "wood"), box(-6, -10.6, -6, 12, 1, 12, "gum"), box(-7.5, -10, -4, 15, 9, 2, "metal"), box(-7.5, -10, 3, 15, 9, 2, "metal"), *row(-11.6, -6.8), *side(-11.6, 0), *foot], [lid, tongue])
    build("mimic", [base], {"wood": planking((156, 104, 54)), "metal": riveted((104, 104, 114)), "gold": solid((236, 186, 70)), "tooth": IVORY, "tongue": spotted((206, 60, 84), (236, 110, 124), 0.2), "gum": solid((96, 22, 38)), "glow": glow(shine)}, [shine], shadow=0.6, seed=330)


FAUNA = [giant_wolf, griffin, deer, brown_bear, seal, monkey, crocodile, boar, moose, capybara, squirrel, raccoon, pangolin, mole, fire_fox, owl, raven, penguin, ostrich, roc, void_bison, crystal_hare, magma_hound, nether_beasts,
         void_beetle, leviathan_hatchling, abyssal_manta, coconut_crab, scorpion, spiders, sculk_bugs, firefly, ore_slime, soul_wisp, mimic]
