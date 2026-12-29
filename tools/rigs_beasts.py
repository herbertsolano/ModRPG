"""
Modelos de monstruos de dimensión, cuevas raras, gólems de mena, creepers, arañas y toda la fauna (herramientas en rigkit.py).
Cada familia comparte cuerpo (stalker, brute, ghost, wisp, crawler, crab, golem, creeper, spider) y cambia de piel y adornos.
"""
from rigkit import *
from rigkit import _hash, _vnoise

VOID_GLOW, CYAN_GLOW = (200, 90, 255, 255), (110, 235, 250, 255)
DARK = (24, 20, 22, 255)
# Cara de cuadrúpedo: ceño, ojos a los lados del hocico y mofletes.
BEAST_FACE = [".......", "DD...DD", "EK...KE", ".......", ".......", "......."]


# ------------------------------------------------------------------------------- monstruos de dimensión

def stalker(name, mats, shine, legend, seed, face=BEAST_FACE, head=(), kids=(), back=(), sides=(), tail=(), tip=(), limb=None, snout=(4, 3, 3), scale=1.0, glows=True):
    """Fiera de cuatro patas: cabeza con hocico y mandíbula, lomo alto, patas con garras y cola en dos tramos."""
    w, h, d = snout
    fang = box(-w / 2, h - 1, -6 - d + 0.2, 1, 2, 1, "claw")
    jaw = part("jaw", (0, h - 1, -5), [box(-w / 2 + 0.5, 0, -d - 0.5, w - 1, 1, d + 1, "under")], anim="jaw")
    parts = [part("head", (0, 12, -7), [box(-3.5, -4, -6, 7, 7, 6, "coat", face=face), box(-w / 2, -1, -6 - d, w, h, d, "snout"), box(-1, -1.4, -6.3 - d, 2, 1, 1, "nose"),
                                        fang, mirror_box(fang), *head], [jaw, *kids], anim="head"),
             part("body", (0, 13, 0), [box(-4.5, -4.5, -7, 9, 8, 8, "coat"), box(-4, -3.5, 1, 8, 7, 7, "coat"), box(-3.5, 3, -6, 7, 1, 13, "under"), *back], list(sides)),
             part("tail", (0, 11, 7), list(tail) or [box(-1, -1, 0, 2, 2, 7, "coat")], [part("tuft", (0, 0, 7), list(tip), anim="tail", phase=0.4, rot=(20, 0, 0))] if tip else [], anim="tail", rot=(-35, 0, 0))]
    limb = limb or paw(4, 10, claw="claw")
    base = {"nose": solid((40, 30, 32)), "claw": crystal((240, 232, 206), (150, 130, 100))}
    build(name, parts + four(3, 14, -4, 5, limb, bx=2.5), {**base, **mats}, [shine] if glows else [], {"E": (*shine, 255), "K": DARK, "D": DARK, **legend}, scale=scale, shadow=0.6, seed=seed)


def stalkers():
    # Acechador espinoso: lobo de hojas y raíces cubierto de espinas
    shine = (160, 230, 70)
    ear = box(-4, -7, -3, 2, 3, 1, "coat")
    stalker("thorn_stalker", {"coat": leafy((62, 112, 40), (214, 70, 120)), "under": bark((96, 66, 38)), "snout": bark((112, 78, 44)), "foot": bark((84, 58, 34)), "thorn": crystal((196, 170, 110), (90, 62, 34)),
                              "vine": bark((74, 96, 40))}, shine, {}, 213, head=[ear, mirror_box(ear), box(-4, -4.5, -2, 8, 8, 2, "vine", 0.1)],
            sides=shards("thorn", (-2, -4, -5, 4, -25, -20), (2, -4, -4, 5, -25, 20), (0, -4, -1, 5, -30, 0), (-2, -3, 3, 4, -30, -20), (2, -3, 4, 4, -30, 20), (0, -3, 6, 3, -40, 0), (-4, -1, -4, 3, 0, -70), (4, -1, -4, 3, 0, 70)),
            tail=[box(-1, -1, 0, 2, 2, 7, "vine")], tip=[box(-1.5, -1.5, 0, 3, 3, 4, "coat")])
    # Merodeador del vacío: pantera de sombra con cristales en el lomo
    shine = (200, 110, 255)
    ear = box(-3.5, -6, -2, 2, 2, 1, "coat")
    stalker("void_prowler", {"coat": hide((20, 9, 34), (44, 22, 72), (66, 40, 104), (110, 58, 176), "fur", 5), "under": fur((58, 36, 92)), "snout": fur((34, 18, 54)), "foot": fur((22, 10, 36)), "glow": glow(shine),
                             "gem": crystal((236, 190, 255), (112, 40, 190)), "claw": crystal((220, 190, 255), (120, 80, 170))}, shine, {}, 212, head=[ear, mirror_box(ear)],
            sides=shards("gem", (-2, -4, -5, 5, -20, -18, 2), (2, -4, -3, 7, -25, 14, 2), (-1, -4, 0, 4, -30, -8, 2)) + shards("glow", (1, -3, 3, 4, -30, 20), (-2, -3, 5, 3, -40, -20), name="spark"),
            tip=[box(-1, -1, 0, 2, 2, 5, "coat"), box(-1, -2, 4, 2, 3, 3, "gem")])
    # Draquillo: dragón terrestre joven con cuernos, alitas y púas
    shine = (255, 220, 80)
    horn = lambda s: part("horn_l" if s > 0 else "horn_r", (2.5 * s, -4, -1), [box(-0.5, -0.5, 0, 1, 1, 4, "horn")], rot=(35, 12 * s, 0))
    wing = part("wing_r", (-3.5, -3, -3), [box(-10, -0.5, -0.5, 10, 1, 1, "horn"), box(-10, 0, 0, 10, 0, 8, "membrane")], anim="wing", rot=(0, 20, 18))
    stalker("wyrmling", {"coat": scales((172, 50, 28), (96, 22, 14)), "under": scales((244, 200, 100), (200, 140, 50)), "snout": scales((186, 62, 32), (110, 28, 16)), "foot": scales((130, 36, 22), (70, 18, 12)),
                         "horn": crystal((250, 226, 160), (150, 96, 40)), "membrane": gradient((232, 130, 50), (150, 40, 26))}, shine, {}, 208, kids=[horn(1), horn(-1)],
            back=[box(-0.5, -6.5, z, 1, 2, 2, "horn") for z in (-6, -3, 0)] + [box(-0.5, -5, 4, 1, 2, 2, "horn")], sides=[wing, mirror(wing)], tail=[box(-1.5, -1.5, 0, 3, 3, 7, "coat"), box(-0.5, -2.5, 2, 1, 1, 3, "horn")],
            tip=[box(-1, -1, 0, 2, 2, 6, "coat"), box(-2, -0.5, 5, 4, 1, 3, "horn")], snout=(4, 3, 4))
    # Carnero de nube: lana esponjosa, cara oscura y cuernos enroscados
    shine = (200, 220, 255)
    curl = lambda s: part("curl_l" if s > 0 else "curl_r", (4 * s, -3, -2), [box(-1, -2, -1, 2, 2, 4, "horn"), box(-1, 0, 2, 2, 4, 2, "horn"), box(-1, 3, -1, 2, 2, 3, "horn"), box(-1, 2, -2, 2, 2, 1, "horn")], rot=(0, -14 * s, 0))
    stalker("cloud_ram", {"coat": fleece((238, 241, 250)), "under": fleece((204, 214, 236)), "snout": fur((92, 104, 136)), "foot": solid((58, 66, 92)), "hoof": solid((52, 58, 80)), "leg": fur((84, 96, 128)),
                          "horn": stripes((218, 196, 146), (170, 144, 98), 1), "nose": solid((50, 54, 74))}, shine, {}, 209, head=[box(-4, -6, -4, 8, 4, 6, "coat", 0.2)], kids=[curl(1), curl(-1)],
            back=[box(-5.5, -6, -6, 11, 9, 13, "coat", 0.2), box(-3.5, -7.5, -4, 7, 2, 9, "coat")], tail=[box(-1.5, -1, 0, 3, 3, 3, "coat")], limb=hoof(3, 10, "leg"))
    # Rape abisal: mandíbula enorme con dientes, aletas y señuelo
    shine = (96, 255, 208)
    lure = part("lure", (0, -4, -3), [box(-0.5, -6, -0.5, 1, 6, 1, "coat"), box(-0.5, -6, -4, 1, 1, 4, "coat"), box(-1.5, -5.5, -6, 3, 3, 3, "glow")], anim="tendril", rot=(10, 0, 0))
    teeth = [box(x, 0.5 if x % 2 else 1, -10.3, 1, 2, 1, "claw") for x in (-3, -2, 0, 1, 2)]
    fin = part("fin_r", (-4.5, 0, -2), [box(-5, 0, 0, 5, 0, 6, "membrane")], anim="wing", rot=(0, 20, -20))
    stalker("abyss_angler", {"coat": spotted((22, 46, 60), (54, 150, 150), 0.14), "under": solid((70, 104, 108)), "snout": solid((26, 50, 62)), "foot": gradient((30, 70, 80), (14, 32, 42)), "membrane": gradient((44, 140, 150), (14, 44, 64)),
                             "glow": glow(shine), "claw": crystal((236, 250, 236), (150, 190, 176))}, shine, {}, 212, snout=(6, 2, 4), head=teeth, kids=[lure],
            back=[box(0, -9, -4, 0, 5, 10, "membrane")], sides=[fin, mirror(fin)], tip=[box(-0.5, -4, 0, 1, 8, 5, "membrane")])
    # Acechador primitivo (cuevas): felino de colmillos largos, melena y rayas
    amber = (255, 190, 60)
    ear, saber = box(-3.5, -6, -3, 2, 2, 1, "coat"), box(-2, 2, -8.8, 1, 4, 1, "claw")
    stalker("primal_stalker", {"coat": hide((142, 92, 44), (186, 134, 72), (222, 194, 146), (74, 44, 24), "fur"), "under": fur((226, 204, 162), 0.9), "snout": fur((226, 204, 162), 0.9), "foot": fur((220, 196, 152), 0.9),
                               "mane": fur((96, 54, 30), 0.72), "nose": solid((122, 66, 58))}, amber, {"D": (74, 44, 24, 255), "C": (226, 204, 162, 255)}, 214,
            face=["..D.D..", "D.D.D.D", "EK...KE", "C.....C", "CC...CC", "CC...CC"], head=[box(-4.5, -5, -2, 9, 9, 3, "mane", 0.25), ear, mirror_box(ear), saber, mirror_box(saber)],
            back=[box(-1.5, -6, -6, 3, 2, 9, "mane")], tip=[box(-1.5, -1.5, 0, 3, 3, 4, "mane")])


BRUTE_FACE = ["DDDDDDD", "DEEDEED", "DDDDDDD"]


def brute(name, mats, shine, seed, face=BRUTE_FACE, head=(), kids=(), body=(), sides=(), arm=(), left=None, legend=None, flesh=False, scale=1.25, shadow=0.9, skull=(7, 7, 7), glows=True, variants=None):
    """Bruto de espalda ancha y puños enormes. flesh: brazos y piernas seguidos, de carne; si no, bloques unidos por piezas de «band»."""
    w, h, d = skull
    if flesh:
        limb = [box(-4, -3, -3, 5, 8, 6, "hide"), box(-4.5, 5, -3.5, 6, 8, 7, "hide"), box(-4, 13, -3, 5, 3, 6, "fist")]
        foot = [box(-3, -1, -3, 5, 7, 6, "cloth"), box(-2.5, 6, -2.5, 4, 5, 5, "hide"), box(-3, 11, -4, 5, 2, 7, "fist")]
        trunk = [box(-7, 0, -4, 14, 9, 8, "hide"), box(-5, 9, -3.5, 10, 5, 7, "hide")]
    else:
        limb = [box(-5, -3, -3.5, 6, 6, 7, "hide"), box(-4, 3, -2.5, 4, 5, 5, "band"), box(-5.5, 8, -3.5, 7, 7, 7, "hide")]
        foot = [box(-2, -1, -2, 4, 6, 4, "band"), box(-3.5, 5, -3.5, 6, 8, 7, "hide")]
        trunk = [box(-7, 0, -4, 14, 9, 8, "hide"), box(-4.5, 9, -3, 9, 5, 6, "band")]
    right = part("arm_r", (-8, -1, 0), limb + list(arm), anim="arm_r")
    other = mirror(right) if left is None else mirror(part("arm_r", (-8, -1, 0), limb + list(left), anim="arm_r"))
    leg = part("leg_r", (-3.5, 11, 0), foot, anim="leg")
    build(name, [part("head", (0, -3, -2), [box(-w / 2, -h, -d / 2 - 0.5, w, h, d, "hide", face=face), *head], list(kids), anim="head"), part("body", (0, -3, 0), trunk + list(body), list(sides)),
                 right, other, leg, mirror(leg)], mats, [shine] if glows else [], {"E": (*shine, 255), "D": DARK, **(legend or {})}, scale=scale, shadow=shadow, seed=seed, variants=variants)


def brutes():
    tusk = box(-3, -4, -5.3, 1, 3, 1, "bone")
    ivory = crystal((244, 234, 204), (160, 136, 96))
    # Trol de las tierras altas: piel verrugosa, narizota, musgo en los hombros y garrote
    club = [box(-3, 13, -14, 2, 2, 13, "wood"), box(-4.5, 11.5, -24, 5, 5, 11, "wood"), box(-5, 12.5, -21, 6, 1, 1, "bone"), box(-5, 14.5, -17, 6, 1, 1, "bone")]
    ear = box(-6.5, -6, -1, 3, 4, 1, "hide")
    brute("highland_troll", {"hide": spotted((112, 126, 92), (84, 98, 66), 0.3), "cloth": torn((92, 66, 42), (54, 38, 26), 2), "fist": solid((92, 104, 76)), "moss": leafy((78, 112, 46), (226, 214, 120)), "wood": bark((98, 70, 42)), "bone": ivory},
          (230, 200, 90), 214, face=[".......", "DDDDDDD", "KEE.EEK", ".......", ".......", ".KKKKK.", "......."], legend={"D": (70, 80, 52, 255), "K": (40, 42, 30, 255)}, flesh=True,
          head=[box(-1.5, -4.5, -6.5, 3, 3, 3, "fist"), tusk, mirror_box(tusk), ear, mirror_box(ear), box(-3, -8, -3, 6, 1, 6, "moss")], body=[box(-6, -2, 0, 12, 3, 5, "moss"), box(-5.5, 11, -4, 11, 7, 8, "cloth")],
          arm=club + [box(-4.5, -4, -3.5, 6, 2, 7, "moss")], left=[box(-4.5, -4, -3.5, 6, 2, 7, "moss")])
    # Bruto de basalto: columnas hexagonales y lava en las grietas
    lava, column = (255, 120, 30), lambda x, z, h: box(x, -h, z, 3, h + 1, 3, "column")
    brute("basalt_brute", {"hide": rocky((66, 63, 68), lava, 0.52), "band": rocky((40, 37, 41)), "column": stripes((92, 90, 96), (62, 60, 66), 2), "glow": glow(lava)}, lava, 212,
          head=[box(-3, -2, -5, 6, 2, 1, "band"), column(-3.5, -1, 9), column(-0.5, 0, 11), column(1.5, -2, 8)], body=[column(-6, 1, 5), column(-3, 2, 8), column(0, 2, 6), column(3, 1, 9), box(-3, 2, -5, 6, 5, 1, "band"), box(-2, 3, -5.5, 4, 3, 1, "glow")],
          arm=[column(-5, -2, 6), column(-3, 0, 5)])
    # Centinela del End: piedra del End, placas de púrpura y cristales
    shine = (220, 160, 255)
    brute("end_sentinel", {"hide": rocky((222, 224, 166)), "band": plates((150, 96, 166), 4, 4), "gem": crystal((248, 220, 255), (150, 70, 200)), "glow": glow(shine)}, shine, 212,
          head=[box(-4, -8, -4.5, 8, 2, 8, "band"), box(-3, -2, -5, 6, 2, 1, "band"), box(-1, -12, -1, 2, 4, 2, "gem")], body=[box(-7.5, -1, -4.5, 15, 3, 9, "band"), box(-3, 3, -5, 6, 5, 1, "band"), box(-1.5, 4, -5.5, 3, 3, 1, "glow")],
          sides=shards("gem", (-5, -1, 2, 6, -15, -20, 2), (5, -1, 2, 7, -15, 20, 2), (0, -1, 3, 5, -30, 0, 2)), arm=[box(-5.5, -4, -4, 7, 3, 8, "band"), box(-6, 10, -4, 8, 2, 8, "band")])
    # Bruto ceniciento: tierra quemada, costillas al aire y brasas pálidas
    shine = (226, 216, 206)
    broken = [box(-5.5, -9, -2, 2, 3, 2, "bone"), box(3.5, -12, -2, 2, 6, 2, "bone"), box(4.5, -14, -2, 2, 3, 2, "bone")]
    brute("ashen_brute", {"hide": rocky((86, 78, 82), shine, 0.62), "band": rocky((50, 45, 49)), "bone": solid((206, 196, 180)), "glow": glow(shine)}, shine, 211, head=[box(-3, -2, -5, 6, 2, 1, "bone"), *broken],
          body=[box(-5, y, -4.6, 10, 1, 1, "bone") for y in (1, 3, 5, 7)] + [box(-0.5, 0, -5, 1, 9, 1, "bone"), box(-6, -2, 2, 12, 3, 3, "band")], sides=shards("bone", (-4, -1, 4, 6, -35, -12), (0, -1, 4, 7, -35, 0), (4, -1, 4, 5, -35, 12)))
    # Guerrero draconiano: escamas rojas, armadura dorada y cola
    horn = part("horn_r", (-3, -6, 0), [box(-1, -1, 0, 2, 2, 4, "bone"), box(-0.5, -0.5, 4, 1, 1, 3, "bone")], rot=(40, -14, 0))
    snout = [box(-2.5, -4, -8, 5, 3, 4, "hide"), box(-2, -1, -7.5, 4, 1, 4, "gold"), box(-3.5, -8, -4.3, 7, 2, 7, "gold", 0.3), box(-0.5, -11, -3, 1, 3, 6, "crest")]
    tail = part("tail", (0, 12, 3), [box(-2, -2, 0, 4, 4, 7, "hide")], [part("tail_tip", (0, 0, 7), [box(-1.5, -1.5, 0, 3, 3, 7, "hide"), box(-0.5, -3, 1, 1, 2, 5, "crest")], anim="tail", phase=0.4)], anim="tail", rot=(-30, 0, 0))
    brute("drake_warrior", {"hide": scales((158, 48, 28), (84, 20, 14)), "fist": scales((126, 36, 22), (66, 16, 10)), "cloth": plates((206, 150, 48), 4, 3), "gold": riveted((224, 168, 56)), "crest": gradient((250, 170, 50), (170, 40, 26)), "bone": ivory},
          (255, 200, 60), 213, face=[".......", ".......", "KEE.EEK", ".......", ".......", ".......", "......."], legend={"K": (60, 14, 10, 255)}, flesh=True, head=snout, kids=[horn, mirror(horn)], sides=[tail],
          body=[box(-7.5, -0.5, -4.5, 15, 7, 9, "gold"), box(-1.5, 2, -5, 3, 3, 1, "crest"), box(-5.5, 11, -4, 11, 5, 8, "cloth")], arm=[box(-5, -4, -4, 6, 4, 8, "gold", 0.1), box(-5, 8, -4, 7, 3, 8, "gold", 0.1)])
    # Horror de sculk: carne de sculk, pecho abierto con costillas y cuernos de zarcillo
    shine = (64, 240, 224)
    tendril = part("tendril_r", (-3, -6, 0), [box(-6, -3, 0, 6, 3, 1, "horn"), box(-7, -8, 0, 2, 6, 1, "horn"), box(-4, -6, 0, 1, 3, 1, "glow")], anim="tendril")
    brute("sculk_horror", {"hide": spotted((12, 38, 50), (30, 96, 104), 0.16), "fist": rocky((10, 28, 38), shine, 0.6), "cloth": rocky((10, 28, 38), shine, 0.6), "horn": gradient((214, 220, 196), (30, 90, 96)), "bone": solid((206, 214, 196)), "maw": solid((4, 14, 18)),
                           "glow": glow(shine)}, shine, 212, face=[".......", ".......", "DEEDEED", ".......", ".TDTDT.", ".DDDDD.", ".TDTDT."], legend={"D": (4, 12, 16, 255), "T": (206, 214, 196, 255)}, flesh=True, kids=[tendril, mirror(tendril)],
          body=[box(-5, 1, -4.3, 10, 9, 1, "maw"), box(-2, 3, -4.8, 4, 4, 1, "glow")] + [box(x, y, -5.3, 3, 1, 2, "bone") for y in (1, 4, 7) for x in (-5, 2)],
          sides=shards("bone", (-4, 0, 4, 5, -40, -15), (0, 0, 4, 6, -40, 0), (4, 0, 4, 5, -40, 15)) + shards("glow", (-6, -1, 0, 3, 0, -25), (6, -1, 0, 3, 0, 25), name="spark"), scale=1.25)
    # Bruto de coral: ramas de coral, percebes y conchas en los hombros
    shine = (255, 200, 120)
    branch = lambda n, x, z, r: part(n, (x, -1, z), [box(-1, -6, -1, 2, 6, 2, "branch"), box(-3, -7, -0.5, 2, 4, 1, "branch"), box(1, -9, -0.5, 1, 5, 1, "branch"), box(-0.5, -9, -0.5, 1, 3, 1, "tipc")], rot=(-20, 0, r))
    brute("coral_brute", {"hide": spotted((206, 78, 112), (250, 150, 160), 0.2), "band": rocky((150, 104, 92)), "branch": gradient((255, 176, 96), (222, 92, 60)), "tipc": solid((255, 236, 200)), "shell": stripes((250, 214, 170), (226, 160, 130), 1), "glow": glow(shine)},
          shine, 211, head=[box(-3, -2, -5, 6, 2, 1, "shell"), box(-2, -9, -1, 1, 2, 1, "branch"), box(1, -10, 0, 1, 3, 1, "branch"), box(0, -8, -3, 1, 1, 1, "tipc")], sides=[branch("coral0", -5, 2, -20), branch("coral1", 0, 3, 5), branch("coral2", 5, 2, 25)],
          body=[box(-3, 2, -5, 6, 5, 1, "shell"), box(-1.5, 3, -5.5, 3, 3, 1, "glow")], arm=[box(-6, -4, -4, 7, 4, 8, "shell", 0.1), box(-6, 9, -1, 1, 2, 2, "tipc"), box(-6, 12, 1, 1, 2, 2, "tipc")])
    # Bruto de magnetita (cuevas): un imán de herradura en la cabeza y otro que le sirve de corazón
    blue = (120, 190, 255)
    brute("lodestone_brute", {"hide": rocky((78, 88, 110), blue, 0.68), "band": riveted((66, 72, 86)), "red": solid((186, 40, 42), 6), "steel": riveted((196, 204, 216)), "gem": crystal((190, 222, 255), (70, 100, 160)), "glow": glow(blue)}, blue, 215,
          head=[box(-3, -2, -5, 6, 2, 1, "band"), box(-5, -7, -2, 10, 3, 3, "red", 0.1), box(-6, -13, -2, 3, 7, 3, "red"), box(3, -13, -2, 3, 7, 3, "red"), box(-6, -16, -2, 3, 3, 3, "steel"), box(3, -16, -2, 3, 3, 3, "steel")],
          body=[box(-3, 2, -5, 6, 6, 1, "band"), box(-1.5, 3.5, -5.5, 3, 3, 1, "glow")], sides=shards("gem", (-4, 0, 2, 5, -15, -15, 2), (3, 0, 3, 6, -15, 12, 2), (0, 0, 4, 4, -30, 0, 2)),
          arm=[box(-5, 15, -3, 6, 1, 6, "red"), box(-4, -5, -1, 2, 3, 2, "gem")])


# Capucha con la cara en la sombra: solo se ven los ojos.
HOODED = ["........", ".KKKKKK.", "KKKKKKKK", "KEEKKEEK", "KKKKKKKK", ".KKKKKK.", "..KKKK.."]


def ghost(name, mats, shine, seed, face, legend=None, head=(), kids=(), body=(), sides=(), right=(), left=(), scale=1.0, hands="hand", glows=True):
    """Espectro que flota: cabeza encapuchada, mangas anchas con manos huesudas y túnica raída en tres capas."""
    claws = [box(-2, 10, -1.5, 3, 2, 3, hands), box(-2, 12, -1.5, 1, 2, 1, hands), box(0, 12, -1.5, 1, 2, 1, hands)]
    sleeve = [box(-2.5, -1, -2, 4, 6, 4, "robe"), box(-3, 5, -2.5, 5, 6, 5, "hem")] + claws
    arm = lambda extra: part("arm_r", (-5.5, 3, 0), sleeve + list(extra), anim="arm_r")
    skirt = part("skirt", (0, 10, 0), [box(-4.5, 0, -3, 9, 7, 6, "robe"), box(-4, 5, -2.5, 8, 8, 5, "hem")], [part("trail", (0, 11, 0), [box(-3, 0, -2, 6, 6, 4, "hem")], anim="cape")], anim="cape")
    torso = part("body", (0, 2, 0), [box(-4, 0, -2.5, 8, 11, 5, "robe"), box(-5, -0.5, -3, 10, 3, 6, "cowl", 0.1), *body], [skirt, *sides])
    skull = part("head", (0, 2, 0), [box(-4, -8, -4, 8, 8, 8, "cowl", face=face), *head], list(kids), anim="head")
    build(name, [part("orb", (0, 1, 0), [], [skull, torso, arm(right), mirror(arm(left))], anim="bob")], mats, [shine] if glows else [], {"E": (*shine, 255), "K": (6, 6, 10, 255), **(legend or {})}, scale=scale, shadow=0.4, seed=seed)


def ghosts():
    ivory = crystal((236, 228, 200), (150, 134, 104))
    # Espectro de la tumba: capucha en pico y farol de almas
    shine = (140, 250, 230)
    lantern = [box(-1, 13, -5, 1, 1, 5, "iron"), box(-2.5, 14, -7, 4, 1, 4, "iron"), box(-2, 15, -6.5, 3, 4, 3, "glow"), box(-2.5, 19, -7, 4, 1, 4, "iron")]
    ghost("grave_wraith", {"cowl": torn((50, 62, 64), (34, 44, 46), 0), "robe": torn((58, 72, 72), (38, 48, 50)), "hem": torn((44, 56, 58), (18, 24, 28)), "hand": solid((196, 204, 186)), "iron": riveted((70, 74, 84)), "glow": glow(shine)}, shine, 212, HOODED,
          head=[box(-3, -10, -1, 6, 3, 5, "cowl"), box(-2, -11, 3, 4, 3, 4, "cowl")], left=lantern, body=[box(-3, 3, -3, 6, 1, 1, "iron"), box(-3, 6, -3, 6, 1, 1, "iron")])
    # Chamán de escamas: máscara de cráneo de dragón y báculo con brasa
    shine = (255, 160, 60)
    staff = [box(-1.5, -4, -2.5, 1, 26, 1, "wood"), box(-2.5, -8, -3.5, 3, 4, 3, "glow"), box(-3.5, -6, -3, 1, 5, 2, "bone"), box(0.5, -6, -3, 1, 5, 2, "bone")]
    horn = part("horn_r", (-3.5, -7, 0), [box(-1, -1, 0, 2, 2, 4, "bone"), box(-0.5, -2, 3, 1, 2, 4, "bone")], rot=(30, -25, 0))
    ghost("scale_shaman", {"cowl": torn((112, 34, 78), (80, 22, 56), 0), "robe": scales((146, 46, 90), (80, 20, 52)), "hem": torn((104, 30, 72), (44, 12, 34)), "hand": scales((222, 110, 56), (150, 60, 30)), "bone": ivory, "wood": bark((92, 60, 40)), "glow": glow(shine),
                           "gold": riveted((226, 160, 60))}, shine, 212, HOODED, legend={"K": (30, 8, 22, 255)}, head=[box(-3, -6, -5.5, 6, 2, 2, "bone"), box(-2, -4, -8, 4, 2, 4, "bone"), box(-0.5, -9.5, -4, 1, 2, 8, "gold")], kids=[horn, mirror(horn)],
          right=staff, body=[box(-5.5, -1, -3.5, 11, 2, 7, "gold"), box(-1, 2, -3.3, 2, 9, 1, "gold")])
    # Fantasma del cementerio: sudario pálido, boca abierta y grilletes
    shine = (200, 255, 250)
    chain = [box(-3.5, 8, -3, 6, 2, 6, "iron", 0.1), box(-1, 12, 1, 1, 2, 1, "iron"), box(-1.5, 14, 1, 2, 1, 1, "iron"), box(-1, 15, 1, 1, 2, 1, "iron"), box(-1.5, 17, 1, 2, 1, 1, "iron")]
    ghost("cemetery_ghost", {"cowl": torn((226, 238, 244), (190, 212, 224), 0), "robe": torn((220, 234, 242), (170, 200, 216)), "hem": torn((196, 220, 232), (120, 164, 188)), "hand": solid((210, 226, 236)), "iron": riveted((88, 94, 106))}, shine, 214,
          ["........", "........", ".KK..KK.", ".EK..KE.", "........", "..KKKK..", "..KKKK..", "...KK..."], legend={"K": (44, 62, 82, 255)}, left=chain, right=chain[:1])


def wisps():
    """Fuegos fatuos y duendes: núcleo que brilla, cara y piezas que flotan alrededor."""
    def wisp(name, mats, shine, seed, core, orbit, trail, legend=None, scale=1.0, kids=()):
        head = part("head", (0, 12, 0), core, list(kids), anim="head")
        ring = part("ring", (0, 13, 0), [], [part(f"orbit{i}", (x, y, z), [b], rot=r) for i, (x, y, z, b, r) in enumerate(orbit)], anim="spin")
        tails = [part(f"tendril{i}", (x, 15, z), bs, anim="tendril", phase=i * 0.5) for i, (x, z, bs) in enumerate(trail)]
        build(name, [part("orb", (0, 0, 0), [], [head, ring] + tails, anim="bob")], {**mats, "glow": glow(shine)}, [shine], {"E": (*shine, 255), "K": DARK, **(legend or {})}, scale=scale, shadow=0.4, seed=seed)
    # Prisma: diamante tallado que reparte la luz
    gem = lambda h: box(-1, -h / 2, -1, 2, h, 2, "gem")
    wisp("prism_wisp", {"gem": crystal((240, 255, 255), (70, 170, 220)), "deep": crystal((150, 230, 250), (40, 100, 190))}, (255, 255, 255), 210,
         [box(-4, -5, -4, 8, 8, 8, "deep", face=["........", "........", ".EE..EE.", ".EE..EE.", "........", "...EE...", "........"]), box(-3, -8, -3, 6, 3, 6, "gem"), box(-1.5, -11, -1.5, 3, 3, 3, "gem"), box(-3, 3, -3, 6, 3, 6, "gem"), box(-1.5, 6, -1.5, 3, 3, 3, "gem")],
         [(8 * math.cos(a), (-3, 1, 3, -1)[i], 8 * math.sin(a), gem((6, 4, 5, 4)[i]), (15, 0, 20)) for i, a in enumerate((0.4, 2, 3.6, 5.1))], [])
    # Flor de coro: capullo morado con pétalos y tallos colgantes
    petal = lambda n, ry: part(n, (0, -4, 0), [box(-2.5, -0.5, -8, 5, 1, 6, "petal"), box(-1.5, -1.5, -9.5, 3, 1, 2, "petal")], rot=(-28, ry, 0))
    wisp("chorus_wisp", {"bud": spotted((150, 104, 152), (196, 150, 196), 0.2), "petal": gradient((246, 214, 246), (178, 112, 184)), "stem": bark((112, 74, 116))}, (245, 200, 245), 211,
         [box(-4, -4, -4, 8, 8, 8, "bud", face=["........", "........", ".KE..EK.", ".EE..EE.", "........", "..K..K..", "...KK..."]), box(-2, -7, -2, 4, 3, 4, "glow"), box(-3, 4, -3, 6, 2, 6, "stem")],
         [(7, 0, 0, box(-1, -1, -1, 2, 2, 2, "petal"), (20, 0, 30)), (-4, 3, 6, box(-1, -1, -1, 2, 2, 2, "petal"), (0, 40, 30)), (-4, -3, -6, box(-1, -1, -1, 2, 2, 2, "petal"), (40, 0, 0))],
         [(x, z, [box(-0.5, 2, -0.5, 1, 6 + i, 1, "stem"), box(-1, 8 + i, -1, 2, 2, 2, "glow")]) for i, (x, z) in enumerate(((-2, -1), (2, 0), (0, 2)))], {"K": (70, 34, 78, 255)}, kids=[petal(f"petal{i}", i * 60 + 30) for i in range(6)])
    # Resonante: medusa de sculk con campana y zarcillos de luz
    wisp("resonant_wisp", {"bell": spotted((24, 64, 80), (60, 150, 160), 0.2), "rim": gradient((60, 140, 156), (20, 52, 70)), "deep": solid((10, 28, 38))}, (154, 248, 255), 213,
         [box(-5, -6, -5, 10, 6, 10, "bell"), box(-3.5, -8, -3.5, 7, 2, 7, "bell"), box(-6, -1, -6, 12, 2, 12, "rim"), box(-3, 0, -3, 6, 6, 6, "deep", face=["......", "EE..EE", "EE..EE", "......", ".E..E.", "......"]), box(-1, -10, -1, 2, 2, 2, "glow")],
         [(0, -3, -9, box(-1, -1, -0.5, 2, 2, 1, "glow"), (0, 0, 45)), (8, 1, 5, box(-1, -1, -0.5, 2, 2, 1, "glow"), (0, 0, 45)), (-8, 0, 5, box(-1, -1, -0.5, 2, 2, 1, "glow"), (0, 0, 45))],
         [(x, z, [box(-0.5, -1, -0.5, 1, n, 1, "rim"), box(-0.5, n - 1, -0.5, 1, 3, 1, "glow")]) for x, z, n in ((-4, -4, 8), (4, -4, 7), (-4, 4, 9), (4, 4, 6), (0, 5, 10))])
    # Duende de escarcha: copo de nieve con carita y púas de hielo
    spikes = [part(f"spike{i}", (0, 0, 1), [box(-1, -10, -1, 2, 6, 2, "ice"), box(-2.5, -8, -0.5, 5, 1, 1, "ice")], rot=(0, 0, a)) for i, a in enumerate((0, 60, 120, 180, 240, 300))]
    wisp("frost_sprite", {"ice": crystal((246, 253, 255), (120, 190, 236)), "snow": fleece((232, 244, 252)), "deep": gradient((130, 180, 226), (70, 120, 190))}, (180, 240, 255), 212,
         [box(-4, -4, -4, 8, 8, 8, "snow", face=["........", "........", ".KK..KK.", ".KE..EK.", "........", "..K..K..", "...KK..."]), box(-2, 4, -2, 4, 4, 4, "deep"), box(-1, 8, -1, 2, 4, 2, "deep")],
         [(8, 2, 0, box(-1, -1, -1, 2, 2, 2, "ice"), (45, 45, 0)), (-6, 5, 5, box(-1, -1, -1, 2, 2, 2, "ice"), (45, 0, 45)), (-3, 7, -7, box(-0.5, -0.5, -0.5, 1, 1, 1, "ice"), (0, 45, 0))], [], {"K": (50, 90, 150, 255)}, kids=spikes)


def ember_imp():
    """Diablillo de brasa: cuernos, alas de murciélago, cola con llama y patas con pezuña."""
    shine = (255, 180, 50)
    horn = part("horn_r", (-3, -6, -1), [box(-1, -3, -1, 2, 3, 2, "horn"), box(-1.5, -5, -0.5, 1, 3, 1, "horn")], rot=(0, 0, -20))
    ear = box(-6, -5, 0, 2, 2, 1, "skin")
    head = part("head", (0, 5, 0), [box(-4, -7, -4, 8, 7, 7, "skin", face=["........", "KK....KK", ".EK..KE.", ".EE..EE.", "........", ".KTKTKK.", "..KKKK.."]), box(-1, -3.5, -5, 2, 2, 1, "skin"), ear, mirror_box(ear)], [horn, mirror(horn)], anim="head")
    wing = part("wing_r", (-2, 7, 2), [box(-11, -6, 0, 11, 1, 1, "horn"), box(-11, -5, 0.5, 11, 9, 0, "membrane")], anim="wing", rot=(0, 20, 0))
    tail = part("tail", (0, 13, 2), [box(-0.5, -0.5, 0, 1, 1, 7, "skin")], [part("flame", (0, 0, 7), [box(-1.5, -3, 0, 3, 4, 3, "glow"), box(-0.5, -5, 1, 1, 2, 1, "glow")], anim="tail", phase=0.4)], anim="tail", rot=(-20, 0, 0))
    body = part("body", (0, 5, 0), [box(-3, 0, -2, 6, 9, 4, "skin"), box(-2, 1, -2.4, 4, 4, 1, "core"), box(-3.5, 7, -2.5, 7, 4, 5, "cloth")])
    arm = part("arm_r", (-4, 6.5, 0), [box(-2, -1, -1, 2, 6, 2, "skin"), box(-2.5, 5, -1.5, 3, 3, 3, "dark"), box(-2.5, 8, -1.5, 1, 1, 1, "horn"), box(-0.5, 8, -1.5, 1, 1, 1, "horn")], anim="arm_r")
    leg = part("leg_r", (-1.7, 15, 0), [box(-1, 0, -1, 2, 4, 2, "skin"), box(-1.5, 4, -2, 3, 2, 3, "dark")], anim="leg")
    build("ember_imp", [part("orb", (0, 0, 0), [], [head, body, arm, mirror(arm), leg, mirror(leg), wing, mirror(wing), tail], anim="bob")],
          {"skin": rocky((164, 54, 24), shine, 0.62), "dark": rocky((76, 26, 14)), "core": rocky((200, 90, 30), shine, 0.3), "horn": crystal((90, 60, 50), (34, 20, 18)), "membrane": gradient((190, 60, 24), (70, 18, 12)), "cloth": torn((70, 34, 22), (40, 18, 12), 3), "glow": glow(shine)},
          [shine], {"E": (*shine, 255), "K": (40, 10, 6, 255), "T": (250, 236, 200, 255)}, scale=1.0, shadow=0.4, seed=209)


def storm_harpy():
    """Arpía de tormenta: mujer pájaro con cresta, alas grandes en dos tramos, garras y cola en abanico."""
    shine = (240, 224, 96)
    crest = part("crest", (0, -7, 1), [box(-0.5, -4, -2, 1, 5, 3, "crest"), box(-2.5, -3, -1, 1, 4, 3, "crest"), box(1.5, -3, -1, 1, 4, 3, "crest")], rot=(-35, 0, 0))
    head = part("head", (0, 2, 0), [box(-3.5, -7, -3.5, 7, 7, 7, "skin", face=["PPPPPPP", "PP...PP", "KEE.EEK", "P.....P", ".......", "..KKK.."]), box(-4, -8, -2, 8, 8, 6, "plume"), box(-4, -8, -4, 8, 2, 2, "plume"), box(-1, -4, -5.5, 2, 2, 2, "beak")], [crest], anim="head")
    body = part("body", (0, 2, 0), [box(-3.5, 0, -2, 7, 11, 5, "plume"), box(-4, 1, -2.6, 8, 5, 2, "chest"), box(-4, 9, -2.5, 8, 4, 6, "plume")])
    tip = part("wing_tip_r", (-9, 0, 0), [box(-10, -0.5, -1, 10, 1, 10, "wing")], anim="wing", rot=(0, 10, 12))
    wing = part("wing_r", (-3.5, 4, 1), [box(-9, -1, -1.5, 9, 2, 2, "plume"), box(-9, -0.5, 0, 9, 1, 10, "wing")], [tip], anim="wing", rot=(0, 0, 12))
    fan = part("tail", (0, 13, 3), [box(-3.5, 0, 0, 7, 1, 8, "wing")], anim="tail", rot=(-35, 0, 0))
    leg = part("leg_r", (-2, 14, 0), [box(-1.5, 0, -1.5, 3, 4, 3, "plume"), box(-0.5, 4, -0.5, 1, 4, 1, "beak"), box(-1.5, 8, -2.5, 1, 1, 3, "beak"), box(0.5, 8, -2.5, 1, 1, 3, "beak"), box(-0.5, 8, 0, 1, 1, 2, "beak")], anim="leg")
    build("storm_harpy", [part("orb", (0, 0, 0), [], [head, body, wing, mirror(wing), fan, leg, mirror(leg)], anim="bob")],
          {"skin": solid((196, 176, 180)), "plume": feathers((112, 114, 150), (70, 70, 104)), "chest": feathers((198, 202, 224), (150, 154, 190)), "wing": feathers((104, 106, 144), (236, 214, 96)), "crest": gradient((244, 226, 110), (120, 110, 150)), "beak": solid((222, 178, 70))},
          [shine], {"E": (*shine, 255), "K": (50, 46, 74, 255), "P": (112, 114, 150, 255)}, scale=1.0, shadow=0.4, seed=211)


def crawler(name, mats, shine, seed, head=(), back=(), sides=(), body=None, eyes=("......", "E.EE.E", "......", ".E..E."), scale=1.0, fangs=True, kids=()):
    """Reptador de seis patas articuladas: cabeza con mandíbulas, tórax y abdomen acorazado."""
    skull = part("head", (0, 18, -6), [box(-3, -3, -5, 6, 5, 5, "shell", face=list(eyes)), box(-2, -4, -4, 4, 1, 4, "plate"), *([box(-3, 1, -8, 1, 2, 4, "fang"), box(2, 1, -8, 1, 2, 4, "fang")] if fangs else []), *head], list(kids), anim="head")
    trunk = part("body", (0, 18, 0), list(body or [box(-4, -3, -6, 8, 5, 7, "shell"), box(-6, -5, 1, 12, 7, 10, "shell"), box(-3.5, -4, -5, 7, 1, 5, "plate"), box(-5, -6, 1, 10, 1, 3, "plate"),
                                                   box(-4, -6, 8, 8, 1, 3, "plate"), box(-3, -4, 11, 6, 5, 2, "plate")]) + list(back), list(sides))
    legs_ = []
    for i, (z, turn) in enumerate(((-4, -30), (0, 0), (4, 28))):
        shin = part("shin", (-7, 0, 0), [box(-10, -0.5, -0.5, 10, 1, 1, "claw"), box(-3, -1, -1, 4, 2, 2, "plate", 0.2)], rot=(0, 0, -82))
        leg = part(f"leg_{i}_r", (-3.5, 17, z), [box(-8, -1, -1, 8, 2, 2, "shell")], [shin], anim="leg", phase=i % 2, rot=(0, turn, 24))
        legs_ += [leg, mirror(leg)]
    base = {"fang": gradient((226, 218, 168), (150, 130, 80))}
    build(name, [skull, trunk] + legs_, {**base, **mats}, [shine], {"E": (*shine, 255), "K": DARK}, scale=scale, shadow=0.8, seed=seed)


def crawlers():
    # Tóxico (cuevas): bolsas de veneno
    ooze = (190, 255, 70)
    crawler("toxic_crawler", {"shell": hide((52, 66, 36), (84, 104, 50), (120, 128, 74)), "plate": rocky((58, 70, 40), ooze, 0.72), "claw": gradient((60, 66, 40), (24, 28, 16)), "ooze": glow(ooze), "sac": spotted((150, 226, 48), (190, 255, 70, 255), 0.35)}, ooze, 213,
            head=[box(-2, 2, -6, 1, 2, 1, "ooze"), box(1, 2, -6, 1, 2, 1, "ooze")], back=[box(-4, -9, 3, 4, 4, 4, "sac"), box(1, -8, 5, 3, 3, 3, "sac"), box(-1, -7.2, 8.4, 2, 2, 2, "sac"), box(1, -7, 2, 2, 2, 2, "sac")])
    # De almas: lleva a cuestas una calavera con fuego azul
    soul = (80, 230, 245)
    crawler("soul_crawler", {"shell": rocky((84, 62, 48)), "plate": rocky((64, 46, 36), soul, 0.7), "claw": gradient((110, 84, 64), (44, 30, 22)), "bone": solid((218, 214, 194)), "hole": solid((26, 18, 16)), "glow": glow(soul)}, soul, 212, sides=[
        part("skull", (0, -5, 6), [box(-4, -7, -4, 8, 7, 7, "bone", face=["........", "........", ".KK..KK.", ".EK..KE.", "........", ".K.KK.K."]), box(-3, 0, -4, 6, 1, 5, "bone"), box(-1, -10, -1, 2, 3, 2, "glow"), box(-3, -9, 0, 1, 2, 1, "glow"), box(2, -9, -1, 1, 2, 1, "glow")], rot=(-10, 0, 0))])
    # Del End: obsidiana con racimo de cristales
    shine = (210, 130, 255)
    gem = crystal((240, 200, 255), (120, 50, 190))
    crawler("ender_crawler", {"shell": rocky((42, 28, 62)), "plate": rocky((26, 16, 40), shine, 0.6), "claw": gradient((90, 60, 130), (24, 14, 38)), "gem": gem, "glow": glow(shine), "fang": gem}, shine, 213,
            sides=shards("gem", (-2, -5, 4, 6, -10, -20, 2), (1, -5, 6, 8, -20, 8, 2), (3, -5, 3, 4, 10, 28, 2)) + shards("glow", (-3, -5, 8, 4, -30, -25), (0, -5, 2, 3, 15, 0), (3, -5, 9, 4, -35, 20), name="spark"))
    # De eco: sculk con sensores que vibran
    shine = (48, 208, 224)
    sensor = lambda n, x: part(n, (x, -4, -2), [box(-0.5, -5, 0, 1, 5, 1, "horn"), box(-1.5, -7, 0, 3, 3, 1, "glow")], anim="tendril", phase=0 if x < 0 else 1)
    crawler("echo_crawler", {"shell": spotted((14, 42, 52), (34, 104, 114), 0.18), "plate": rocky((10, 30, 40), shine, 0.55), "claw": gradient((40, 100, 110), (8, 22, 30)), "horn": gradient((40, 130, 140), (12, 40, 50)), "glow": glow(shine), "gem": crystal((130, 246, 250), (14, 80, 110))},
            shine, 212, kids=[sensor("sensor_r", -2), sensor("sensor_l", 2)], sides=shards("gem", (0, -5, 5, 7, -25, 0, 2), (-3, -5, 4, 5, -20, -20, 2), (3, -5, 7, 5, -30, 20, 2)))
    crab("trench_crab", {"shell": spotted((156, 62, 38), (230, 120, 70), 0.22), "plate": rocky((120, 48, 32)), "claw": gradient((250, 150, 90), (150, 56, 36)), "belly": solid((232, 176, 130)), "eye": glow((255, 220, 120)), "extra": solid((214, 206, 186))}, 211,
         [(255, 220, 120)], back=[box(-4, -6, 1, 2, 2, 2, "extra"), box(2, -7, 3, 3, 3, 3, "extra"), box(3, -6, -2, 1, 1, 1, "extra")], sides=shards("claw", (-5, -4, -3, 3, 0, -35), (5, -4, -3, 3, 0, 35), (-5, -4, 1, 3, 0, -35), (5, -4, 1, 3, 0, 35), (-5, -4, 5, 3, 0, -35), (5, -4, 5, 3, 0, 35)))


def crab(name, mats, seed, glows=(), back=(), sides=(), scale=1.0, shadow=0.8, claw=1.0):
    """Cangrejo: caparazón ancho en escalones, ojos en pedúnculos, dos pinzas con dedo móvil y ocho patas articuladas."""
    finger = part("finger", (-1, -1, -5), [box(-1.5, -2, -5, 3, 2, 5, "claw")], anim="jaw", rot=(-14, 0, 0))
    pincer = part("arm_r", (-6, 18, -4), [box(-3, -1, -4, 3, 3, 5, "shell"), box(-4, -1.5, -8, 5, 4, 5, "shell"), box(-3, 0, -12, 3, 2, 4, "claw")], [part("wrist", (-0.5, -1, -3), [], [finger])], anim="arm_r", rot=(0, -18, 0))
    stalks = part("head", (0, 15, -4), [box(-3, -3, -1, 1, 3, 1, "shell"), box(-3.5, -5, -1.5, 2, 2, 2, "eye"), box(2, -3, -1, 1, 3, 1, "shell"), box(1.5, -5, -1.5, 2, 2, 2, "eye"), box(-1, 0, -2, 2, 2, 1, "plate")], anim="head")
    trunk = part("body", (0, 18, 0), [box(-7, -3, -5, 14, 4, 11, "shell"), box(-5.5, -5, -4, 11, 2, 9, "shell"), box(-5, 1, -4, 10, 2, 9, "belly"), box(-4, -3.2, -5.6, 8, 2, 1, "plate"), *back], list(sides), anim="breathe")
    legs_ = []
    for i, (z, turn) in enumerate(((-2, -24), (1, -6), (4, 12), (6, 30))):
        shin = part("shin", (-6, 0, 0), [box(-7, -0.5, -0.5, 7, 1, 1, "claw")], rot=(0, 0, -86))
        leg = part(f"leg_{i}_r", (-6, 18.5, z), [box(-6, -1, -1, 6, 2, 2, "shell")], [shin], anim="leg", phase=i % 2, rot=(0, turn, 22))
        legs_ += [leg, mirror(leg)]
    build(name, [trunk, stalks, pincer, mirror(pincer)] + legs_, mats, glows, {}, scale=scale, shadow=shadow, seed=seed)


# ------------------------------------------------------------------------------- gólems y creepers
ORE_GOLEMS = [("coal", (50, 50, 54), (110, 110, 116)), ("copper", (192, 106, 71), (95, 184, 154)), ("gold", (245, 209, 74), (179, 138, 30)),
              ("redstone", (120, 110, 110), (255, 50, 30)), ("lapis", (35, 80, 168), (127, 166, 240)), ("quartz", (226, 218, 206), (184, 174, 158)),
              ("emerald", (44, 196, 90), (15, 122, 48)), ("diamond", (92, 228, 218), (30, 154, 152)), ("netherite", (74, 63, 66), (42, 34, 36)),
              ("umbrite", (90, 44, 140), (176, 112, 255)), ("draconite", (160, 38, 28), (255, 192, 64)), ("resonite", (14, 58, 68), (48, 232, 216))]
GOLEM_ROCK = {"copper": (128, 118, 112), "gold": (126, 122, 116), "quartz": (118, 48, 46), "netherite": (104, 42, 40), "umbrite": (52, 40, 66), "draconite": (74, 52, 50), "resonite": (24, 44, 54)}
METALS = {"copper", "gold", "netherite", "iron"}
GOLEM_FACE = ["........", "........", "........", "DDDDDDDD", "DEEDDEED", "DDDDDDDD", "........", "........", "........", "........"]


def golem(name, mats, legend, seed, glows=(), head=(), sides=(), scale=1.1, variants=None):
    """Gólem de mena: torso de roca con racimos, hombreras y puños del mineral macizo, y brazos hasta las rodillas."""
    nugget = lambda x, y, z, s: box(x, y, z, s, s, s, "gem")
    skull = part("head", (0, -6, -1), [box(-4, -10, -5, 8, 10, 8, "rock", face=GOLEM_FACE), box(-4.5, -8.5, -5.5, 9, 2, 3, "band"), box(-1, -5, -7, 2, 4, 2, "band"), box(-2, -11.5, -2, 4, 2, 4, "gem"), *head], anim="head")
    trunk = part("body", (0, 0, 0), [box(-9, -6, -5, 18, 9, 10, "rock"), box(-7, 3, -4, 14, 4, 8, "rock"), box(-5, 7, -3, 10, 5, 6, "band"), box(-3, -4, -5.6, 6, 5, 1, "band"), box(-2, -3, -6, 4, 3, 1, "gem"),
                                     nugget(-8, -8, 1, 4), nugget(3, -9, 0, 4), nugget(-2, -8, 3, 3), nugget(-6, -2, 4, 3), nugget(3, -1, 4, 3)], list(sides))
    arm = part("arm_r", (-11, -4, 0), [box(-4, -3, -4, 6, 7, 8, "rock"), box(-4.5, -4.5, -4.5, 7, 3, 9, "gem"), box(-2.5, 4, -2.5, 4, 6, 5, "band"), box(-4, 10, -3.5, 6, 9, 7, "rock"), box(-4.5, 17, -4, 7, 4, 8, "gem"), nugget(-5, 12, -1, 2)], anim="arm_r")
    leg = part("leg_r", (-4, 12, 0), [box(-2.5, -1, -2.5, 5, 6, 5, "band"), box(-3.5, 5, -3.5, 6, 7, 7, "rock"), box(-4, 9.9, -4.5, 7, 2, 3, "gem")], anim="leg")
    build(name, [skull, trunk, arm, mirror(arm), leg, mirror(leg)], mats, glows, legend, scale=scale, shadow=1.0, seed=seed, variants=variants)


def ore_mats(name, color, vein, dark=1.0):
    k = lambda c: tuple(int(v * dark) for v in c)
    rock, big, hot = k(GOLEM_ROCK.get(name, (116, 116, 120))), k(color), k(vein)
    accent = hot if name == "redstone" else big
    solid_gem = riveted(big) if name in METALS else rocky(big) if name == "coal" else crystal(shade(accent, 1.3), shade(accent, 0.6))
    return {"rock": ore(rock, accent), "gem": spotted(big, (*hot, 255), 0.3) if name == "copper" else solid_gem, "band": rocky(shade(rock, 0.7))}


def ore_golem(name, color, vein):
    eye = shade(vein if name in ("redstone", "umbrite", "draconite", "resonite", "lapis") else color, 1.25)
    golem(f"{name}_golem", ore_mats(name, color, vein), {"E": (*eye[:3], 255), "D": DARK}, 60)


def corrupted_golem():
    """Gólem de mena corrupto: el de su mena, ennegrecido y atravesado por cristales del vacío; una textura por mena."""
    ores = {n: (c, v) for n, c, v in ORE_GOLEMS}
    ores["iron"] = ((216, 216, 216), (216, 175, 147))
    legend = {"E": VOID_GLOW, "D": DARK}

    def mats(n):
        m = ore_mats(n, *ores[n], dark=0.6)
        return {**m, "band": rocky((46, 30, 62), VOID_GLOW, 0.5), "crack": glow(VOID_GLOW), "shard": crystal((244, 200, 255), (110, 30, 170))}
    variants = {n: (mats(n), legend) for n in ("coal", "copper", "iron", "gold", "redstone", "lapis", "emerald", "diamond")}
    golem("corrupted_golem", variants["coal"][0], legend, 61, [VOID_GLOW], variants=variants, scale=1.15, head=[box(-3.5, -13, 0, 2, 4, 2, "crack"), box(2, -12, 1, 1, 3, 1, "crack")],
          sides=shards("shard", (-6, -6, 3, 7, -20, -25, 2), (0, -6, 4, 9, -25, 0, 2), (6, -6, 3, 6, -20, 25, 2), (-3, -6, 2, 5, -5, -10, 2)) + shards("crack", (3, -6, 4, 6, -30, 14), (-8, -5, 0, 4, 0, -40), (8, -5, 0, 4, 0, 40), name="spark"))


def crystal_golem():
    """Gólem de cristal: calcita con geodas de amatista y una cresta de cristales en la espalda."""
    shine = (210, 150, 255)
    golem("crystal_golem", {"rock": ore((224, 220, 230), (150, 92, 212)), "band": rocky((94, 72, 128)), "gem": crystal((236, 200, 255), (112, 56, 180)), "glow": glow(shine)}, {"E": (230, 180, 255, 255), "D": (60, 40, 84, 255)}, 81, [shine],
          head=[box(-3, -14, 0, 2, 4, 2, "glow"), box(1, -13, 1, 1, 3, 1, "glow")], sides=shards("gem", (-6, -6, 3, 8, -20, -28, 3), (0, -6, 4, 11, -25, 0, 3), (6, -6, 3, 8, -20, 28, 3), (-3, -6, 4, 6, -35, -12, 2), (3, -6, 4, 6, -35, 12, 2))
          + shards("glow", (-8, -5, 0, 5, 0, -35), (8, -5, 0, 5, 0, 35), (0, -6, 1, 4, 0, 0), name="spark"))


def creeper(name, mats, eyes, seed, head=(), kids=(), body=(), sides=(), legend=None, glows=False):
    """Creeper con pies de dos dedos y los adornos de su variante."""
    face = ["........", "........", ".EE..EE.", ".EE..EE.", "...EE...", "..EEEE..", "..EEEE..", "..E..E.."]
    skull = part("head", (0, 6, 0), [box(-4, -8, -4, 8, 8, 8, "skin", face=face), *head], list(kids), anim="head")
    trunk = part("body", (0, 6, 0), [box(-4, 0, -2, 8, 12, 4, "skin"), *body], list(sides))
    foot = [box(-2, 0, -2, 4, 6, 4, "skin"), box(-2, 4, -2.6, 1, 2, 1, "toe"), box(1, 4, -2.6, 1, 2, 1, "toe")]
    legs_ = [part("leg_fr", (-2, 18, -4), foot, anim="leg"), part("leg_fl", (2, 18, -4), foot, anim="leg", phase=0.5),
             part("leg_br", (-2, 18, 4), foot[:1], anim="leg", phase=0.5), part("leg_bl", (2, 18, 4), foot[:1], anim="leg")]
    build(name, [skull, trunk] + legs_, mats, [eyes] if glows else [], {"E": eyes, **(legend or {})}, seed=seed)


def creepers():
    # Escarcha: hielo agrietado con carámbanos
    creeper("frost_creeper", {"skin": rocky((176, 216, 238)), "toe": solid((90, 140, 190)), "ice": crystal((244, 253, 255), (110, 180, 230)), "snow": fleece((240, 248, 252))}, (20, 50, 90, 255), 81,
            head=[box(-4.5, -9, -4.5, 9, 2, 9, "snow")] + [box(x, -7.5, z, 1, h, 1, "ice") for x, z, h in ((-4.4, -4.6, 3), (-2, -4.6, 2), (3.4, -4.6, 4), (3.6, 0, 3), (-4.6, 1, 4))],
            sides=shards("ice", (-3, 1, 2, 6, -50, -20, 2), (3, 2, 2, 5, -50, 20, 2), (0, 5, 2, 5, -60, 0, 2)), body=[box(-4.5, -0.5, -2.5, 9, 2, 5, "snow")])
    # Magma: roca con ríos de lava
    lava = (255, 200, 60, 255)
    hot = (255, 130, 30)
    creeper("magma_creeper", {"skin": rocky((78, 40, 32), (*lava[:3], 255), 0.34), "toe": solid((30, 18, 16)), "crust": rocky((44, 30, 30)), "glow": glow(hot)}, lava, 82, glows=True,
            head=[box(-3, -10, -2, 3, 2, 3, "crust"), box(1, -11, 0, 3, 3, 3, "crust"), box(-1, -9, -3, 2, 1, 5, "glow")], body=[box(-4.4, 2, -2.4, 3, 5, 1, "crust"), box(1.4, 5, -2.4, 3, 4, 1, "crust")],
            sides=shards("crust", (-2, 3, 2, 4, -60, -12, 3), (2, 6, 2, 4, -60, 12, 3)))
    # Tóxico: hongos y bolsas que gotean
    creeper("toxic_creeper", {"skin": leafy((96, 134, 40)), "toe": solid((50, 66, 24)), "sac": spotted((168, 226, 52), (214, 255, 120, 255), 0.3), "cap": spotted((150, 60, 120), (240, 220, 160), 0.2), "stem": solid((226, 216, 180))}, (26, 34, 10, 255), 83,
            head=[box(-3, -10, 0, 1, 2, 1, "stem"), box(-4.5, -12, -1.5, 4, 2, 4, "cap"), box(2, -9, -2, 1, 1, 1, "stem"), box(1, -10.5, -3, 3, 2, 3, "cap"), box(2.5, -5, 3, 3, 3, 2, "sac")],
            body=[box(-5, 2, -1.5, 2, 3, 3, "sac"), box(1, 5, -3.4, 3, 3, 2, "sac"), box(-2.5, 1, 1.5, 4, 4, 2, "sac"), box(3, 1, 0, 2, 2, 2, "sac")])
    # Tormenta: nubarrón con pararrayos de cobre
    bolt = (245, 230, 90, 255)
    creeper("storm_creeper", {"skin": rocky((104, 116, 132), bolt, 0.6), "toe": solid((48, 54, 64)), "cloud": fleece((74, 80, 96)), "rod": riveted((206, 122, 84)), "glow": glow(bolt)}, bolt, 84, glows=True,
            head=[box(-5, -10, -5, 10, 4, 10, "cloud"), box(-3, -12, -3, 7, 2, 6, "cloud"), box(-0.5, -18, -0.5, 1, 6, 1, "rod"), box(-1, -20, -1, 2, 2, 2, "glow")], body=[box(-4.5, 8, -2.5, 9, 1, 5, "rod"), box(-4.5, 2, -2.5, 9, 1, 5, "rod")])
    # Ender: obsidiana llorona con cristales
    shine = (200, 125, 255, 255)
    creeper("ender_creeper", {"skin": rocky((44, 28, 62), shine, 0.6), "toe": solid((150, 90, 200)), "gem": crystal((240, 200, 255), (110, 40, 180)), "glow": glow(shine)}, shine, 85, glows=True,
            kids=shards("gem", (-2, -8, 0, 5, -10, -22, 2), (2, -8, 1, 6, -14, 18, 2), (0, -8, -2, 3, 10, 0, 2)), sides=shards("glow", (-2, 2, 2, 4, -60, -15), (2, 4, 2, 5, -60, 15), (0, 8, 2, 3, -70, 0)))
