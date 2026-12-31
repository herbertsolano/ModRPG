"""Objetos pequeños a 16×16 (comida, artefactos, libros, fragmentos, gemas, llaves…): `python3 gen_items.py [nombres]`.
Cada dibujo es texto: una letra por píxel y un material por letra. `sprite` pone solo la luz (arriba a la izquierda) y el contorno.
Minúscula = material con volumen; mayúscula = el mismo color, plano y brillante; cifras 1..5 = tonos de `main`, para facetas; `*` = destello."""
import sys

from res import blank, ramp, save

COLORS = dict(g=(236, 184, 58), s=(188, 194, 208), i=(104, 110, 126), b=(134, 82, 46), w=(170, 118, 68), c=(234, 224, 198), r=(208, 42, 44),
              l=(86, 162, 62), n=(48, 42, 66), t=(44, 200, 204), p=(142, 72, 212), u=(62, 120, 222), o=(244, 132, 40), y=(250, 220, 92),
              m=(240, 122, 160), h=(128, 130, 134), k=(30, 26, 34), d=(92, 56, 34), a=(200, 60, 60), e=(255, 236, 150), x=(40, 28, 40), v=(222, 160, 90))
ART = {}


def sprite(rows, main=(200, 200, 200), **colors):
    """Dibuja el texto centrado, con luz por zonas (una zona = letras iguales que se tocan) y contorno oscuro del color vecino."""
    width, height = max(map(len, rows)), len(rows)
    assert width <= 16 and height <= 16, (width, height, rows)
    ox, oy = (16 - width) // 2, (16 - height) // 2
    cell = {(x + ox, y + oy): ch for y, row in enumerate(rows) for x, ch in enumerate(row) if ch != " "}
    palette = {ch: ramp(c, (0.3, 0.6, 0.82, 1.04, 1.3)) for ch, c in {**COLORS, **{k.lower(): c for k, c in colors.items()}, "#": main}.items()}
    shades = lambda ch: palette["#" if ch.isdigit() else ch.lower()]
    zone = {}                                               # tamaño de la zona de cada píxel: las motas no alteran la luz de alrededor
    for start in cell:
        if start not in zone:
            found, todo = {start}, [start]
            while todo:
                x, y = todo.pop()
                near = {p for p in ((x, y - 1), (x - 1, y), (x + 1, y), (x, y + 1)) if cell.get(p) == cell[start]} - found
                found |= near
                todo += near
            zone.update(dict.fromkeys(found, len(found)))
    img = blank()
    for (x, y), ch in cell.items():
        if ch == "*":
            color = (255, 255, 255, 255)
        elif ch.isdigit():
            color = shades(ch)[int(ch) - 1]
        elif ch.isupper():
            color = shades(ch)[3]
        else:
            other = lambda a, b: cell.get((x + a, y + b), " ").lower() != ch and zone.get((x + a, y + b), 9) > 3
            light = 0.55 * (other(-1, 0) + other(0, -1) - other(1, 0) - other(0, 1)) + (15 - x - y) / 13
            color = shades(ch)[1 if light < -0.75 else 2 if light < 0.15 else 3 if light < 0.95 else 4]
        img.putpixel((x, y), color)
    for y in range(16):
        for x in range(16):
            near = [cell[p] for p in ((x, y - 1), (x - 1, y), (x + 1, y), (x, y + 1)) if cell.get(p, "*") != "*"]
            if (x, y) not in cell and near:
                img.putpixel((x, y), shades(near[0])[0])
    return img


def item(name, rows, main=(200, 200, 200), **colors):
    ART[name] = lambda: sprite(rows, main, **colors)


def sym(*half):
    """Espejo: se dibuja la mitad izquierda."""
    width = max(map(len, half))
    return [r.ljust(width) + r.ljust(width)[::-1] for r in half]


def odd(*half):
    """Espejo con columna central: la última letra de cada fila es el centro."""
    width = max(map(len, half))
    return [r.ljust(width) + r.ljust(width)[:-1][::-1] for r in half]


def over(base, top, x, y):
    """Pone un dibujo encima de otro."""
    grid = [list(r.ljust(max(map(len, base)))) for r in base]
    for j, row in enumerate(top):
        for i, ch in enumerate(row):
            if ch != " ":
                grid[y + j][x + i] = ch
    return ["".join(r) for r in grid]


def stack(*parts):
    """Apila dibujos, centrados."""
    width = max(len(r) for p in parts for r in p)
    return [r.center(width) for p in parts for r in (row.ljust(max(map(len, p))) for row in p)]


# ── Emblemas de 7 de ancho: E brilla, x es el hueco ──────────────────────────────────────────────────────────────────
EMBLEM = {
    "dragon": odd("E", "EE E", "EEEE", " xEE", " EEE", "  EE", "  xE"), "kraken": odd("  EE", " EEE", " xEE", "EEEE", "E EE", "EE E", " E E"),
    "hat": odd("   E", "  EE", "  EE", " EEE", " xxx", "EEEE"), "crown": odd("E  E", "EE E", "EEEE", "ExEx", "EEEE"),
    "flower": odd("  EE", "E EE", "EE x", "EExx", "EE x", " EEE", " E E"), "golem": odd("EEEE", "EEEE", "ExxE", "EEEE", "E xx", "EEEE"),
    "eye": odd("  EE", " EEE", "EExx", "EExE", "EExx", " EEE", "  EE"), "egg": odd("   E", "  EE", " EEx", " EEE", "ExEE", "EEEE", " EEE"),
    "skull": odd(" EEE", "EEEE", "ExxE", "ExxE", " EEx", " EEE", " E E"), "echo": odd("  EE", " E  ", "E  E", "E EE", "E  E", " E  ", "  EE"),
    "hammer": odd("EEEE", "EEEE", "EEEE", "   E", "   E", "   E", "   E"), "flake": odd("E  E", " E E", "  EE", "EEEx", "  EE", " E E", "E  E"),
    "heads": odd("E  E", "EE E", "EE E", " E E", " EEE", "  EE", " EEE"), "fluke": odd("EE", "EEE", " EEE", "  EE", "   E", "  EE", " EEE"),
    "king": odd("E  E", "EE E", "EEEE", "    ", "EEEE", "ExxE", " EEE"), "bull": odd("E   ", "E   ", "EEEE", " xEE", " EEE", "  EE", "  xE"),
    "cobra": odd("  EE", " EEE", "ExEE", "EEEE", " EEE", "  xE", "   E"), "snout": odd("E  E", "EEEE", " xEE", " EEE", "EExE", " EEE"),
    "shield": odd("EEEE", "ExEE", "EEEx", "ExEE", " EEx", "  EE", "   E"), "horns": odd("E  E", "E EE", "EEEx", " Exx", "EEEx", " EEE", " E E"),
    "spider": odd("E  E", " E E", "E EE", " EEx", "E EE", " E E", "E   "), "ice": odd("   E", "E EE", "EE E", "EEEE", "ExEx", "EEEE", "E E "),
    "sword": odd("   E", "   E", "   E", "   E", " EEE", "   E", "   E"), "star": odd("   E", "   E", " EEE", "EEEx", " EEE", "   E", "   E"),
    "flame": ["   E   ", "  EE   ", "  EEE E", " EEEEEE", "EEExEEE", "EExxxEE", " EExEE "], "bolt": ["   EEE ", "  EEE  ", " EEE   ", "EEEEEE ", "   EE  ", "  EE   ", "  E    "],
    "heart": odd(" EE", "EEEE", "EEEE", "EEEE", " EEE", "  EE", "   E"), "moon": ["  EEE  ", " EEE   ", "EEE   E", "EEE    ", "EEE    ", " EEE  E", "  EEEE "],
    "leaf": ["    EEE", "  EEEEE", " EEExEE", " EExEE ", " ExEEE ", " xEE   ", "x      "], "bang": odd("  EE", "  EE", "  EE", "  EE", "    ", "  EE", "  EE"),
    "ask": [" EEEEE ", "EE   EE", "    EEE", "   EE  ", "   EE  ", "       ", "   EE  "], "magnet": odd(" rrr", "rrrr", "rr  ", "rr  ", "rr  ", "EE  ", "EE  "),
    "down": odd("   E", "   E", "   E", "EEEE", " EEE", "  EE", "   E"), "cycle": ["  EEE E", " E   EE", "E   EEE", "       ", "EEE   E", "EE   E ", "E EEE  "],
    "apple": ["   l   ", " EElEE ", "EEEEEEE", "EEEEEEE", "EEEEEEE", " EEEEE ", " EE EE "], "funnel": odd("EEEE", "EEEE", " EEE", "  EE", "  EE", "   E"),
    "hole": odd(" EEE", "E   ", "E  E", "E EE", "E  E", "E   ", " EEE"), "full": odd("EEEE", "    ", "EEEE", "    ", "EEEE", "    ", "EEEE"),
    "one": odd("   E", "  EE", "   E", "   E", "   E", "  EE"), "two": odd("  EE", "  EE", " E E", " E E", " E E", "  EE"),
    "tower": odd("E E ", "EEEE", " EEE", " EEx", " EEE", " EEE", "EEEx"),
}

# ── Fragmentos de jefe: un cuarto de medallón con su emblema; el cuarto cambia de lado ───────────────────────────────
BOSSES = {
    "abyssal_dragon": ("dragon", (58, 34, 104), (190, 120, 255)), "abyssal_kraken": ("kraken", (20, 78, 104), (255, 120, 170)),
    "archmage": ("hat", (52, 58, 150), (120, 230, 255)), "castle_emperor": ("crown", (130, 26, 40), (255, 214, 90)),
    "cherry_guardian": ("flower", (150, 74, 104), (255, 196, 220)), "corrupted_golem": ("golem", (86, 90, 92), (120, 250, 90)),
    "cyclops_king": ("eye", (140, 92, 52), (250, 240, 214)), "dragon_matriarch": ("egg", (106, 18, 30), (255, 150, 50)),
    "dusk_lich": ("skull", (74, 44, 116), (250, 190, 90)), "echo_guardian": ("echo", (12, 58, 70), (60, 240, 226)),
    "forge_lord": ("hammer", (54, 46, 48), (255, 130, 30)), "frost_queen": ("flake", (62, 122, 186), (230, 250, 255)),
    "hydra": ("heads", (40, 98, 60), (200, 250, 90)), "leviathan": ("fluke", (12, 74, 98), (100, 250, 220)),
    "lich_king": ("king", (84, 82, 74), (130, 250, 255)), "minotaur_king": ("bull", (104, 60, 34), (246, 226, 180)),
    "naga": ("cobra", (72, 112, 40), (240, 240, 120)), "piglin_king": ("snout", (168, 120, 30), (255, 178, 170)),
    "scale_herald": ("shield", (156, 62, 26), (255, 210, 120)), "sculk_queen": ("horns", (10, 40, 54), (40, 220, 230)),
    "sculk_weaver": ("spider", (26, 34, 44), (90, 255, 190)), "snow_queen": ("ice", (128, 160, 200), (255, 255, 255)),
    "void_lord": ("sword", (40, 22, 62), (110, 240, 255)), "void_titan": ("star", (80, 28, 120), (255, 130, 240)),
}
QUARTER = ["        ggggg ", "     ggggggga ", "   gggaaaaaaaa", "  ggaaaaaaaaa ", "  gaaaaaaaaaaa", " ggaaaaaaaaaaa", " gaaaaaaaaaaa ", " gaaaaaaaaaaa ",
           "ggaaaaaaaaaaaa", "ggaaaaaaaaaaa ", "ggaaaaaaaaaa  ", "ggaaaaaaaaaaa ", "ggga aaaaa aa ", "     aaa   a  "]
for _i, (_n, (_e, _c, _g)) in enumerate(BOSSES.items()):
    _q = [r[::-1] if _i % 2 else r for r in (QUARTER[::-1] if _i % 4 > 1 else QUARTER)]
    item(_n + "_fragment", over(_q, EMBLEM[_e], 3 if _i % 2 else 4, 3 if _i % 4 > 1 else 4), a=_c, E=_g, x=tuple(v // 3 for v in _c))

# ── Libros: tapa, lomo y hojas; el rango se ve en las cantoneras ─────────────────────────────────────────────────────
BOOK = ["  aaaaaaaaaaa", " daaaaaaaaaaa"] + ["ddaaaaaaaaaaa"] * 8 + ["ddaaaaaaaaaaa", "dcccccccccccc", "ddaaaaaaaaaaa"]
SCHOOLS = {"fire": ("flame", (150, 36, 24), (255, 176, 50)), "ice": ("flake", (46, 96, 168), (214, 244, 255)), "lightning": ("bolt", (74, 66, 104), (255, 236, 84)),
           "life": ("heart", (40, 116, 58), (255, 128, 150)), "shadow": ("moon", (46, 26, 72), (196, 116, 250)), "earth": ("leaf", (112, 80, 42), (160, 216, 90))}
TIERS = [None, (190, 194, 206), (240, 190, 56), (190, 96, 246), (110, 246, 255)]


def book(emblem, cover, glow, metal=None, tier=0):
    rows = over(BOOK, EMBLEM[emblem], 4, 2 + (len(EMBLEM[emblem]) < 7))
    if metal:                                               # cantoneras; desde el rango 2 el lomo lleva nervios y desde el 3, filo
        for x, y, corner in ((2, 0, ["gg", "g"]), (11, 0, ["gg", " g"]), (2, 9, ["g", "gg"]), (11, 9, [" g", "gg"])):
            rows = over(rows, corner, x, y)
        if tier > 1:
            rows = over(rows, ["gg", "  ", "  ", "gg"], 0, 3)
        if tier > 2:
            rows = over(rows, ["G"] * 5, 12, 3)
        if tier > 3:
            rows = over(rows, ["GGGGG"], 5, 10)
    return dict(rows=rows, a=cover, d=tuple(int(v * 0.62) for v in cover), E=glow, x=tuple(int(v * 0.45) for v in cover), **({"g": metal} if metal else {}))


for _s, (_e, _c, _g) in SCHOOLS.items():
    for _t, _m in enumerate(TIERS):
        item(f"spell_book/{_s}_{_t}", **book(_e, _c, _g, _m, _t))
item("death_tome", **book("skull", (44, 22, 28), (232, 222, 200), (150, 30, 40), 2))
item("guide_book", **book("ask", (38, 92, 160), (255, 226, 120), (236, 184, 58), 2))
item("quest_book", **book("bang", (156, 70, 30), (255, 220, 90), (236, 184, 58), 1))
item("explorer_journal", **book("star", (98, 72, 48), (240, 210, 150), (150, 110, 64), 2))

# ── Anillos: aro común y engaste propio ──────────────────────────────────────────────────────────────────────────────
BAND = sym(" gggg", "ggg  ", "gg   ", "gg   ", "gg   ", "ggg  ", " gggg", "  ggg")


def ring(name, head, metal, stone, **more):
    item(name, stack(head, BAND), g=metal, a=stone, **more)


ring("life_ring", sym(" aa", "aaaa", "*aaa", " aaa", "  aa"), COLORS["g"], (232, 40, 62))
ring("echo_ring", sym("a  a", "aa a", " aaa", " aTT", "gaaa"), (26, 84, 98), (18, 128, 140))
ring("bandit_ring", sym("ssss", "saaa", "saaa", "saaa", "ssss"), COLORS["i"], (48, 196, 92))
ring("void_lord_ring", sym("g   a", "gg aa", "gggaa", " ggga"), (96, 56, 156), (100, 236, 250))
ring("witch_ring", sym("  gg", " gaa", "gaak", "gaak", " gaa"), (92, 60, 128), (130, 240, 90))
ring("gravedigger_ring", sym(" ccc", "cccc", "cAAc", "cccc", " ckc"), (92, 98, 104), (130, 250, 232))
ring("dusk_crown_ring", sym("a  a", "g  g", "gg g", "gggg", "gaga"), (214, 160, 60), (176, 80, 230))
ring("engagement_ring", sym(" AAa", "AAaa", " Aaa", "  Aa", " g g"), COLORS["g"], (128, 226, 250))
ring("leech_ring", sym("  aa", " aaa", "aa*a", "aaaa", "c aa"), (110, 26, 36), (196, 24, 44))
ring("long_arm_ring", sym("vv v", "vvvv", " vvv", " vvv", " ggg"), (222, 178, 84), (222, 178, 84), v=(232, 184, 146))
item("bone_bracelet", ["   cc  cc   ", "  cccccccc  ", " cc      cc ", "ccc      ccc", " c        c ", "ccc      ccc", " c        c ", "ccc      ccc", " cc      cc ", "  cccrrccc  ", "   ccrrcc   ", "     rr     "], c=(236, 230, 206))
FIST = ["  aa aa aa ", " aabaabaabb", " aabaabaabb", " aabaabaabb", "aaaaaaaaaab", "aaaaaaaaaab", "aaaaEEaaaab", " aaaEEaaab ", "  aaaaaab  ", "  gggggggg ", " gggggggggg", " bbbbbbbbbb"]
item("power_gauntlet", FIST, a=(196, 60, 44), b=(120, 30, 30), E=(255, 226, 120))
item("ember_gauntlet", ["   o  o  o ", *FIST], a=(70, 54, 56), b=(255, 120, 30), E=(255, 200, 80), g=(150, 60, 34))
item("miner_claws", ["s   s   s ", "ss  ss  ss", " s   s   s", " ss  ss  ss", "  s   s   s", " bbbbbbbbbb", " bgbbbgbbbg", " bbbbbbbbbb", "  bbbbbbb ", "  dddddddd", "  bbbbbbb "])

# ── Colgantes: cadena común y pieza propia ───────────────────────────────────────────────────────────────────────────
CHAIN = sym("g     ", " g    ", " g    ", "  g   ", "   gg ")


def amulet(name, piece, metal, stone, **more):
    item(name, stack(CHAIN, piece), g=metal, a=stone, **more)


amulet("vitality_amulet", sym(" ggg", "gaaga"[:4], "a*aa", "aaaa", " aaa", "  aa"), COLORS["g"], (236, 52, 84))
amulet("piglin_amulet", sym("gggg", "gaag", "aaaa", "akaa", "aaaa", " c  "), COLORS["g"], (232, 146, 130))
amulet("sculk_amulet", sym("a  a", "aa a", " aaa", "aaTT", " aTT", "  aa"), (40, 104, 118), (14, 66, 80))
amulet("tide_pendant", sym("   a", "  aa", " aaa", " aAA", " aAa", "  aa"), (226, 214, 180), (44, 176, 200))
amulet("antidote_amulet", ["  gggg", "  gaag", " gaaaag", " gaAAag", " gaaaag", "  gggg "], (190, 196, 206), (146, 222, 76))
amulet("thorn_amulet", sym("l  l", " lll", "llaa", " laa", "llaa", "l ll"), (112, 84, 50), (222, 60, 80), l=(74, 126, 50))
amulet("spark_amulet", ["   aaa", "  aaa ", " aaaaa", "   aa ", "  aa  ", "  a   "], (150, 156, 176), (255, 226, 60))
amulet("panic_locket", sym(" gg", "gggg", "gaag", "gaaa", " gga", "  gg"), (232, 184, 96), (246, 110, 150))
amulet("holy_cross", sym("   a", "   a", " aaa", " aae", "   a", "   a", "   a"), (206, 210, 220), (250, 214, 90))
item("monk_rosary", sym("  oo o", " o    ", "oo    ", "o     ", "oo    ", " o    ", " oo   ", "   o o", "    oo", "    gg", "   ggg", "    gg", "    gg"), o=(146, 84, 48))
item("champion_laurel", sym(" l    ", "ll l  ", "l ll  ", "lll   ", " l l  ", "ll ll ", "llll  ", " l  l ", " llll ", "  lll ", "   lll", "    gg", "   gg "), l=(92, 164, 58))
item("leviathan_crown", sym("a     a", "aa    a", "aa a aa", "aaaa aa", "aaaaaaa", "ggaaaag", "ggggggg", "gTgggTg", "ggggggg", " gggggg"), a=(34, 140, 156), g=(30, 92, 112), T=(130, 255, 226))
SCARF = ["   aaaaaaa   ", " aaabbbbbaaa ", "aaab     baaa", "aaaab   baaaa", " aaaaaaaaaaa ", "  aaaaaaaaa  ", "    bbaaab   ", "     aaaaa   ", "     abbba   ", "     aaaaa   ", "     aaaaaa  ", "     abbbba  ", "      a a a  "]
item("shadow_scarf", SCARF, a=(74, 58, 106), b=(40, 30, 62))
item("clover_scarf", over(SCARF, [" L L", "LLLL", " LL ", "LLLL", " L L"], 8, 6), a=(48, 142, 66), b=(232, 226, 190), L=(150, 240, 100))
item("hero_badge", ["  uuuuuuuu  ", "  uuccccuu  ", "   uccccu   ", "    uccu    ", *sym("     g", "     g", "gggggg", " ggggg", "  ggaa", "  ggaa", " ggggg", " gg   ")], a=(60, 200, 120))

# ── Cinturones y tobillera ───────────────────────────────────────────────────────────────────────────────────────────
def belt(name, buckle, leather, metal=COLORS["g"], x=4, y=3, **more):
    rows = sym("  bbbbb", " bb    ", "bb     ", "bb     ", "bbb    ", "bbbbbbb", " bbbbbb", "  bbbbb")
    rows += [""] * max(0, y + len(buckle) - len(rows))
    item(name, over(rows, buckle, x, y), b=leather, g=metal, **more)


belt("void_belt", sym("ggg", "gaa", "gAA", "gAA", "gaa", "ggg"), (74, 50, 104), (170, 130, 236), a=(70, 220, 240))
belt("dragon_knight_belt", sym("g  ", "gg ", "ggg", "oggg"[1:], "ogg", " gg", "  g"), (124, 28, 32), o=(255, 120, 40))
belt("anchor_belt", odd("   s", "  s ", "   s", " sss", "   s", "s  s", "ss s", " sss", "  ss"), (52, 66, 100), y=2, s=(236, 240, 248))
belt("climber_belt", ["     ss ", "    s  s", "    s  s", "    s  s", "w wss ss", "wwww s  ", " wwwws  ", "wwwww   ", " www    "], (150, 104, 60), w=(226, 196, 140), y=2)
belt("fin_belt", sym("a      ", "aa     ", "aaa    ", "aaaa  g", "aaaa gg", " aaa gA", "  aa gg", "      g"), (24, 92, 116), a=(48, 200, 206), x=0, y=1)
item("swift_anklet", ["ss      ss   ", "ssss  ssss   ", " sssssss     ", "  ssss  uuu  ", "    uuuu uuu ", "   uu     uu ", "  uu       uu", "  uu       uu", "  uuu     uuu", "   uuuuAuuuu ", "     uuuuu   "], s=(236, 242, 250), u=(64, 168, 214), a=(255, 255, 255))
item("foreman_lamp", sym("   ii", "  i  ", " i   ", "iiiii", "gggggg"[:5], "iAAAA", "iAAyy", "iAAyy", "iAAAA", "ggggg", "iiiii"), a=(255, 190, 60), y=(255, 246, 180), i=(96, 74, 56), g=(206, 150, 60))
item("endless_ration", ["        cc  ", "        ccc ", "       cccc ", "    aaaacc  ", "  aaaaaaa   ", " aaaaaaaa   ", "aaa*aaaaa   ", "aa*aaaaaa   ", "bbbaaaaab   ", "gbbbbbbbg   ", " bgbbbgb    ", "  bbgbb     "], a=(196, 98, 52), b=(110, 150, 84), g=(236, 214, 130))

# ── Talismanes y rarezas ─────────────────────────────────────────────────────────────────────────────────────────────
item("dragon_talisman", stack(sym("   gg", "  g  ", "   gg"), sym("g    ", "gg  a", "ggaaa", " aaaa", "aaEaa", " aaaa", "  aaa", "  aka", "   aa")), a=(178, 34, 38), E=(255, 226, 90))
item("ender_talisman", sym("   ggg", "  gppp", " gpppp", "gppEEE", "gpEEkk", "gpEEkk", "gppEEE", " gpppp", "  gppp", "   ggg", "    gg", "    pp"), g=(216, 212, 150), p=(66, 32, 104), E=(150, 246, 190))
item("frost_talisman", odd("      a", "    a a", " a   aa", " aa   a", "  aa  a", "   aa a", "aaaaaaE", "   aa a", "  aa  a", " aa   a", " a   aa", "    a a", "      a"), a=(134, 208, 250), E=(255, 255, 255))
item("lighthouse_lens", sym("  gggg", " gyyyy", "gyycyc", "gycycy", "gyyccc", "gycc**", "gycc**", "gyyccc", "gycycy", "gyycyc", " gyyyy", "  gggg"), y=(250, 210, 90), c=(255, 246, 200), g=(150, 104, 40))
item("captain_doubloon", over(odd("    ggg", "  ggggg", " gggaaa", " ggaaaa", "ggaaaaa", "ggaaaaa", "ggaaaaa", "ggaaaaa", "ggaaaaa", " ggaaaa", " gggaaa", "  ggggg", "    ggg"), EMBLEM["skull"], 3, 3), a=(206, 146, 34), E=(255, 240, 160), x=(120, 74, 16))
item("pebble_charm", ["     ww     ", "    w  w    ", "     ww     ", "   hhhhhh   ", "  hhhhhhhhh ", " hhhEhhhhhh ", " hhhEEEhhhhh", "hhhhEhEhhhhh", "hhhEEhhhhhhh", " hhhhhhhhhh ", "  hhhhhhhh  "], h=(150, 152, 150), E=(120, 230, 210))
item("owl_monocle", ["   gggggg   ", "  gaaaaaag  ", " gaaaaaaaag ", "gaa*aaaaaaag", "ga*aakkaaaag", "gaaakkkkaaag", "gaaakkkkaaag", " gaaakkaaag ", "  gaaaaaag g", "   gggggg  g", "           g", "          g ", "        gg  "], a=(250, 200, 70))
item("diving_mask", ["ss          ", "ss          ", "ss kkkkkkkkk", "ss kuuuuuuuk", "sskku*uuuuuk", "sskk*uuuuuuk", "ss kuuuuuuuk", "ss kkukkkukk", " s  kkk kkk ", " ss         ", "  sss       "], k=(44, 52, 66), u=(96, 200, 240), s=(246, 150, 50))
item("angler_charm", ["     ss     ", "    s  s    ", "     ss     ", "      s     ", "      s  aa ", "      s aaaa", " s    saaka ", " ss   saaaa ", " s    saaaa ", " ss  sss aa ", "  ssss  aaaa"], a=(84, 140, 222))
item("feather_charm", ["         aaa", "       aaaaa", "      aacaaa", "     aacaaa ", "    aacaaaa ", "   aacaaaa  ", "  aacaaaa   ", "  acaaaa    ", "  caaa      ", " gg         ", "gtg         ", " g          "], a=(240, 244, 252), c=(170, 184, 208))
item("magma_skull", sym("  rr r", " aaaaa", "aaaaaa", "aaraaa", "akkkaa", "akOOaa", "akkkra", "aaaaak", " aaaaa", " kakak", " aaaaa"), a=(98, 52, 46), r=(255, 120, 30), O=(255, 210, 70), k=(40, 18, 20))
item("magnet_charm", ["    gggg    ", "    g  g    ", "    gggg    ", *sym(" aaaaa", "aaaaaa", "aaaaaa", "aaa   ", "aaa   ", "aaa   ", "sss   ", "sss   ")], a=(212, 40, 44))
item("return_totem", sym("    pp", "   ppp", "  pppp", "  pppp", " ppEEE", " pE   ", "ppE  E", "ppE EE", "ppEE E", " ppEEE", " ppppp", "  pppp", "ssssss"), p=(112, 60, 160), E=(236, 170, 255), s=(128, 130, 134))

# ── Tótems: el mismo cuerpo con remate, brazos y color propios ───────────────────────────────────────────────────────
TOTEM = sym("   aaaa", "  aaaaa", "  aEEaa", "  aEEaa", "  aaaab", "  aabbb", "aaaaaaa", "aabaaXX", " abaaXX", "   aaaa", "   abbb")
TOTEMS = {"flame": (["  x  x  ", "  xx x  ", " xxxxxx "], (222, 104, 36), (255, 214, 70), (255, 246, 190)), "void": (sym("x    ", "xx   ", " xxaa"), (92, 54, 146), (90, 236, 250), (200, 160, 255)),
          "storm": (["    xx  ", "  xxx   ", "    xx  "], (136, 154, 184), (255, 236, 80), (190, 240, 255)), "life": (sym(" xx", "xxxx", " xxx"), (226, 176, 56), (234, 62, 84), (130, 236, 120)),
          "echo": (sym("x    ", " x  x", " xxaa"), (22, 74, 88), (48, 236, 220), (190, 255, 250)), "haste": (sym(" xxx", "x  x", "   a"), (206, 142, 62), (250, 214, 90), (80, 40, 20)),
          "wind": (["  xxxx  ", " x    x ", "   xxxx "], (206, 224, 232), (120, 206, 250), (62, 96, 130)), "sea": (sym("x  x", "x  x", "xxxx"), (50, 146, 164), (230, 210, 130), (20, 54, 88)),
          "night": (["  xxx   ", " xx     ", "  xxx   "], (54, 52, 104), (236, 232, 160), (255, 246, 150))}
for _n, (_top, _c, _x, _e) in TOTEMS.items():
    item(_n + "_totem", stack(_top, TOTEM), a=_c, b=tuple(int(v * 0.55) for v in _c), x=_x, E=_e)

# ── Gemas: una talla por piedra ──────────────────────────────────────────────────────────────────────────────────────
item("ruby", ["   444443   ", "  45555432  ", " 4544444332 ", "454*44443322", "444444433322", "343333333212", " 3433332212 ", "  34332212  ", "   332212   ", "    3221    ", "     21     "], (226, 30, 52))
item("sapphire", ["  5555443 ", " 544444432", "5454444322", "54*4433322", "5444433322", "5444433322", "5444433322", "4433333222", "4332222212", " 33222221 ", "  2222211 "], (46, 96, 236))
item("topaz", ["     5     ", "    554    ", "    544    ", "   55443   ", "   54443   ", "  5444433  ", " 54*444332 ", " 544443332 ", " 444433322 ", "  4433322  ", "   33222   "], (244, 184, 36))
item("bloodstone", ["   44433   ", "  4r444332 ", " 44444rr332", " 4*44443332", "44r44433r32", "444443rr322", " 43333r3222", " 3r3332222 ", "  33322r2  ", "    2222   "], (56, 108, 66), r=(226, 40, 40))
item("ember_gem", ["     5     ", "    55   5 ", "   554  54 ", "  5544 544 ", "  5yy44443 ", " 55y*y4443 ", " 54yyy4433 ", " 544y44332 ", "  54444332 ", "   443332  ", "    332    "], (250, 98, 24), y=(255, 230, 110))
item("draconite", ["5    5    4", "55  554  43", " 555544433 ", " 554444433 ", "55*44443322", " 544443332 ", " 344443322 ", "  4443322  ", "  3443322  ", "   33222   ", "    322    ", "     2     "], (240, 96, 30))
item("garnet", ["    555    ", "  5544443  ", " 554444433 ", "55444444333", "54*44443332", "44444433332", "34444333322", " 333333322 ", "  3333222  ", "    322    "], (156, 24, 40))
item("jade", ["   55544   ", " 555444443 ", " 54*444443 ", "5544   4433", "544     433", "544     433", "544     332", "4443   3332", " 443333332 ", " 333333322 ", "   33222   "], (52, 172, 104))
item("opal", ["    4444    ", "  44mmmtt3  ", " 4mm444ttt3 ", " mm*44tttyy ", "4m444tttyy33", "4444tt4yy4m3", "44tttt44mm33", " ttt444mm33 ", " 4yy44mm333 ", "  4yymm333  ", "    3333    "], (206, 218, 238), m=(255, 170, 214), t=(120, 222, 232), y=(255, 228, 140))
item("resonite", ["      5     ", "     554    ", "    55443   ", "   5*54433  ", "   5554433  ", " 5 5554433 4", "554555443343", "554555443343", "554555443343", " 544554433  ", "  44544333  ", "    4433    "], (48, 206, 140))
item("umbrite", ["     55     ", "    5544    ", "   555443   ", "  55544433  ", " 555 44 333 ", "5555    3332", "4444    2222", " 444 33 222 ", "  44433322  ", "   443322   ", "    4332    ", "     32     "], (206, 60, 200))
item("refining_crystal", ["     55     ", "    5544    ", "   555443   ", "   555443   ", " 5 555443   ", "55455544334 ", "554555443343", "554455443343", "544 544334 2", " 444443322  ", "  3333322   "], (196, 140, 250))
item("void_shard", ["         55 ", "        5554", "       5554 ", "   5  5T54  ", "  55 55443  ", "  5455T43   ", "   555443   ", "  55T433  5 ", " 5554433 54 ", " 5T443   43 ", "544433      ", "443         "], (130, 80, 226), t=(110, 240, 255))

# ── Menas procesadas ─────────────────────────────────────────────────────────────────────────────────────────────────
DUST = ["      a      ", "     aaa  a  ", "    aaa*a    ", "   aabaaaa   ", " a aaaaabaa  ", "  abaa*aaaa  ", " aaaaaaaaaba ", " aaabaaabaaaa", "aabaaaaaaaaba"]
CLUMP = ["     555    ", "   5544433  ", "   54*4433  ", "   4444332  ", " 555433322  ", "5544432 5553", "54*443255443", "444433254432", "343322244332", " 3222 33322 "]
METALS = {"copper": (226, 122, 82), "iron": (214, 212, 210), "gold": (250, 200, 60)}
for _m, _c in METALS.items():
    item(_m + "_dust", DUST, a=_c, b=_c)
    item(f"dirty_{_m}_dust", DUST, a=tuple((v + w) // 2 for v, w in zip(_c, (96, 78, 66))), b=(92, 70, 56))
    item(_m + "_clump", CLUMP, _c)
    item(_m + "_shard", ["       5    ", "      554   ", "      5443  ", "  5   5443  ", " 554 554433 ", " 5443544432 ", " 54435*44325", "  544544 354", "  544544 543", "   54443343 ", "    333222  "], _c)
item("copper_nugget", ["  5554  ", " 5*4443 ", "55444433", "54443332", " 433322 ", "  222   "], METALS["copper"])
SCALE = ["   55554443  ", "  5444444433 ", " 544445444332", " 54*445444332", " 544445444332", " 544445443332", " 444445443322", "  44445443322", "  4444443332 ", "   44444332  ", "    444332   ", "     4332    ", "      32     "]
for _n, _c in dict(fire_dragon=(196, 48, 28), ice_dragon=(160, 210, 244), lightning_dragon=(98, 74, 186), leviathan=(34, 144, 164), naga=(76, 156, 74)).items():
    item(_n + "_scale", over(SCALE, {"fire_dragon": ["E  E", " EE ", " E E"], "ice_dragon": ["  E ", "EEEE", "  E "], "lightning_dragon": [" EE ", "EE  ", " EE ", "EE  "], "leviathan": ["E   E", " E E ", "  E  "], "naga": ["E E", " E ", "E E"]}[_n], 5, 7),
         _c, E={"fire_dragon": (255, 170, 50), "ice_dragon": (255, 255, 255), "lightning_dragon": (240, 220, 90), "leviathan": (130, 255, 226), "naga": (222, 240, 120)}[_n])
item("lich_bone", ["         cc ", "        cccc", "        cccc", "       cccc ", "      cTc   ", "     cccc   ", "    cTcc    ", "   cccc     ", "  cTcc      ", " cccc       ", "cccc        ", "cccc        ", " cc         "], c=(220, 212, 188), T=(110, 236, 250))
item("warden_ingot", ["     555554 ", "   55555544 ", "  5555TT5443", " 5555TT54433", "55555554433 ", "4444444333  ", "4T44T44332  ", "444444432   "], (26, 92, 108), t=(80, 250, 230))
item("wither_essence", ["     h      ", "    h    h  ", "   hh   h   ", "   kkhhkk   ", "  kkkkkkkk  ", " kkhkkkkkkk ", "kkkccccckkkk", "kkccccccckkk", "kkckkckkckkk", " kccccccckk ", " kkckckckk  ", "  kkkkkkkk  ", "    kkkk    "], k=(52, 48, 58), h=(96, 92, 106), c=(196, 196, 200))
item("forge_ember", ["      E     ", "   E     o  ", "     oo     ", "    oooo  E ", "  kkoEEokk  ", " kkooEEEokk ", " kooEEEEook ", "kkoEE**Eookk", "kkooE**Eookk", " kooEEEEook ", " kkooEEookk ", "  kkkookkk  ", "    kkkk    "], k=(66, 48, 48), o=(236, 84, 24), E=(255, 200, 70))

# ── Manzanas de mineral ──────────────────────────────────────────────────────────────────────────────────────────────
APPLE = ["      d ll ", "      dlll ", "  aaa daaa ", " aaaaadaaaa", "aaaaaaaaaaa", "aa*aaaaaaaa", "a*aaaaaaaaa", "aaaaaaaaaaa", "aaaaaaaaaaa", " aaaaaaaaa ", " aaaaaaaaa ", "  aaa aaa  "]
FLECKS = {"metal": ["", "", "", "", "", "", "      E E", "     E E", "    E E", "   E E"], "rock": ["", "", "", "      x", "   x", "         x", "     xx", "  x     x", "      x", "   xx   x", "      x"],
          "gem": ["", "", "", "    E   E", "   E   E", "  E   E   x", "     E   x", "        x", "  x    x", "   x", "    x"]}
APPLES = dict(coal=((62, 60, 66), "rock", (112, 110, 120)), copper=((222, 116, 76), "metal", (255, 190, 150)), diamond=((78, 220, 226), "gem", (214, 255, 255)),
              draconite=((214, 74, 30), "gem", (255, 196, 90)), emerald=((40, 188, 88), "gem", (170, 255, 190)), iron=((206, 204, 204), "metal", (255, 255, 255)),
              lapis=((42, 78, 188), "rock", (236, 206, 96)), netherite=((78, 66, 70), "metal", (150, 130, 130)), quartz=((234, 226, 218), "rock", (190, 170, 164)),
              redstone=((178, 24, 20), "rock", (255, 100, 80)), resonite=((36, 170, 130), "gem", (170, 255, 214)), umbrite=((126, 50, 170), "gem", (240, 150, 255)))
for _n, (_c, _f, _x) in APPLES.items():
    _a = [r.ljust(11) for r in over(APPLE, FLECKS[_f], 0, 0)]
    item(_n + "_apple", _a, a=_c, x=_x, E=_x)
    item(f"enchanted_{_n}_apple", over([r.replace("l", "g") for r in stack(_a, [""])], ["g         g", "ggaaaaaaagg", " ggggEgggg ", "   ggEgg   "], 0, 7), a=_c, x=_x, E=_x)

# ── Peces ────────────────────────────────────────────────────────────────────────────────────────────────────────────
TROUT = ["      fff     ", "    aaaaaa   f", "  aaaxaaxaa ff", " a*kaaxaaxaaff", "aaaaaaaaaaaaf ", " bbbbbbbbaaaff", "  bbbbbbbb  ff", "    ff  f    f"]
KOI = ["      ffff    ", "    aaaafff  f", "  aaaaxxxaa ff", " a*kaaxxxaaaff", "aaaaaaaaaaaff ", " aabbbbbxxaaff", "c bbbbbbxx  ff", "   fff  ff   f", "  fff   f     "]
EEL = ["  aaaa        ", " a*kaaa       ", "aaaaaaaff     ", " bbb aaaf     ", "      aaaf    ", "   aaaaaaf    ", " aaaaaaaa     ", "aaaabbb       ", "aaab       aa ", "aaaaaaaaaaaaaa", " bbaaaaaaaaaa ", "   bbbbbbbb   "]
SUN = ["      fff     ", "     ffff     ", "   aaaaaa     ", "  aaaaxaaa   f", " a*kaaxaaaa ff", "aaaaaaxaaxaaf ", "aaaaaaxaaxaaf ", " aaaaaxaaaa ff", "  bbbbxbbb   f", "   bbbbbb     ", "     ffff     ", "      fff     "]
PIRANHA = ["      fff     ", "   aaaaaaa   f", "  aaaaaaaaa ff", " a**kaaaaaaaff", " a**kaaaaaaaf ", "cbcbcaaaaaaaff", " bbbbbbbbba ff", "cbcbbbbbbb   f", " bbbbbbbb     ", "     fff      "]
ANGLER = ["  EE          ", " EEEE         ", "  EE aaa      ", "   aa aaaa    ", "    aaaaaaa  f", "  aaakkaaaaaff", " aaaakkaaaaaf ", "ccccccaaaaaaf ", " xxxxxxaaaaaff", "cccccccbbba  f", " bbbbbbbbb    ", "   bb ff      "]
CATFISH = ["       fff    ", "    aaaaaaa  f", "  aaaaaaaaa ff", " a*kaaaaaaaaff", "aaaaaaaaaaaaf ", "ccaabbbbbbaaff", "c bbbbbbbb  ff", "cc c ff      f", "   cc         "]
SLIM = ["     f f f    ", "    ffffff   f", "  aaaaaaaaa ff", " a*kaaxaaxaaff", "aaaaaaxaaxaaf ", " bbbbbbbbbbaff", "   bbbbbb   ff", "     ff      f"]
STAR = odd("      a", "      a", "     aa", "     aa", "aaaaaaa", " aakaaa", "  aaaax", "  aaaxx", "  aaaaa", " aaaaaa", " aaa  a", "aaa    ", "a      ")
CROWN = ["  g g g       ", "  ggggg       "]
FISH = dict(trout=(TROUT, (112, 146, 84), (224, 216, 180), (196, 74, 64), (150, 120, 70)), catfish=(CATFISH, (98, 86, 66), (194, 180, 146), (66, 58, 46), (120, 100, 72)),
            piranha=(PIRANHA, (110, 124, 132), (222, 58, 42), (74, 84, 92), (160, 40, 36)), tuna=(SLIM, (44, 84, 148), (222, 230, 240), (90, 140, 200), (236, 200, 80)),
            ice_fish=(SLIM, (150, 214, 248), (242, 252, 255), (255, 255, 255), (206, 240, 255)), sunfish=(SUN, (236, 172, 54), (252, 226, 130), (214, 110, 40), (240, 128, 44)),
            carp=(TROUT, (176, 124, 62), (238, 208, 146), (134, 88, 42), (206, 116, 50)), cave_fish=(TROUT, (232, 208, 216), (250, 236, 240), (240, 180, 196), (244, 176, 190)),
            abyss_eel=(EEL, (20, 70, 84), (46, 120, 130), (70, 246, 214), (40, 190, 180)), lantern_fish=(ANGLER, (44, 54, 104), (80, 84, 140), (18, 16, 40), (90, 110, 190)),
            cloud_koi=(KOI, (246, 248, 255), (206, 220, 244), (250, 156, 110), (190, 216, 250)), ember_carp=(KOI, (150, 40, 22), (255, 150, 40), (255, 210, 80), (255, 110, 24)),
            void_fish=(PIRANHA, (76, 40, 124), (150, 80, 220), (110, 240, 255), (170, 100, 246)), echo_fish=(SLIM, (14, 62, 76), (24, 98, 112), (60, 240, 228), (30, 170, 176)),
            ender_fish=(SUN, (42, 24, 62), (70, 40, 100), (222, 130, 255), (130, 60, 180)), golden_koi=(KOI, (250, 190, 44), (255, 236, 150), (255, 250, 220), (255, 214, 90)),
            abyss_king_eel=(CROWN + EEL[1:], (16, 116, 130), (40, 176, 176), (200, 255, 244), (110, 250, 220)), star_fish=(STAR, (116, 98, 230), (150, 130, 250), (255, 240, 150), (255, 240, 150)),
            flame_salmon=(["   o  o  o    ", *TROUT], (232, 74, 30), (255, 180, 70), (255, 226, 100), (255, 200, 60)))
for _n, (_s, _a, _b, _x, _f) in FISH.items():
    item(_n, [r.replace("*k", "aa") for r in _s] if _n == "cave_fish" else _s, a=_a, b=_b, x=_x, f=_f, c=(250, 246, 230) if _n != "catfish" else (70, 60, 48), E=(255, 240, 140))

# ── Huerta ───────────────────────────────────────────────────────────────────────────────────────────────────────────
item("tomato", ["    l d l   ", "   lll ll   ", "  aallllaa  ", " aaaalaaaaa ", "aaaaaaaaaaaa", "aa*aaaaaaaaa", "a**aaaaaaaaa", "aaaaaaaaaaaa", "aaaaaaaaaaaa", " aaaaaaaaaa ", "  aaaaaaaa  "], a=(226, 48, 34))
item("bell_pepper", ["      l     ", "     ll     ", "  aallllaa  ", " aaaalaaaaa ", "aaa*aabaaaaa", "aa*aaabaabaa", "aa*aaabaabaa", "aaaaaabaabaa", " aaaaabaaaa ", " aaaaabaaaa ", "  aaaaaaaa  ", "  aaa aaa   "], a=(248, 184, 34), b=(214, 138, 22))
item("onion", ["      l     ", "     ll l   ", "     lll    ", "      a     ", "    aaaaa   ", "  aabaabaaa ", " aabaaabaaa ", " aab*aaabaaa", " aaabaaabaaa", "  aabaabaaa ", "   aaaaaa   ", "    c cc    "], a=(206, 138, 78), b=(160, 92, 54))
item("garlic", ["      c     ", "     cc     ", "     cc     ", "    cccc    ", "   ccmccc   ", "  ccmccmcc  ", " cccmccmccc ", " ccmcccmccc ", " ccmcccmccc ", "  cccccccc  ", "    vv v    "], c=(244, 240, 230), m=(214, 190, 210))
item("lettuce", ["    aaaa    ", "  aaaaaaaa  ", " aa eaa aaa ", "aaaaeaaeaaaa", "a aaeaeaa aa", "aaaaeeaaaaaa", " aeaeaaaeaa ", " aaeeaeeaaa ", "  aaeeeaaa  ", "   aeeeaa   ", "    eee     "], a=(112, 192, 62), e=(206, 236, 150))
item("cucumber", ["         ll ", "       aaal ", "      aaaaa ", "     aabaaa ", "    aaaabaa ", "   aabaaaa  ", "  aaaaaba   ", " aabaaaa    ", " aaaaba     ", " aabaa      ", "  aaa       "], a=(68, 142, 56), b=(140, 196, 96))
item("eggplant", ["         ll ", "        ll  ", "     llll   ", "    lllalaa ", "   aalaaaaa ", "  aa*aaaaaa ", " aa*aaaaaa  ", " aaaaaaaaa  ", "aaaaaaaaa   ", "aaaaaaaa    ", " aaaaaa     ", "  aaa       "], a=(104, 40, 128))
item("chili", ["          l ", "        ll  ", "      lll   ", "     aaal   ", "    a*aaa   ", "   a*aaa    ", "   aaaa     ", "  aaaa      ", "  aaa       ", " aaa        ", "aa          "], a=(224, 34, 28))
item("corn", ["       yyy  ", "      yoyoy ", "     yoyoyoy", "    yoyoyoyy", " l yoyoyoyy ", " llloyoyoyl ", " lllyoyoyll ", " llllyoylll ", "  lllllll   ", "  llllll    ", " lll        "], y=(252, 218, 74), o=(232, 170, 40), l=(98, 166, 62))
item("roasted_corn", ["       yyy  ", "      yoyky ", "     yoyoyoy", "    kyoykyoy", "   yoyoyoyy ", "   ykyoyky  ", "   yoyoyy   ", "    oyy     ", "   ww       ", "  ww        ", " ww         "], y=(236, 166, 48), o=(188, 104, 30), k=(96, 50, 22))
item("peanut", ["       aaa  ", "      abaaa ", "     aaabaab", "     abaaaa ", "     aaaba  ", "    aabaa   ", "  aaaaaa    ", " aabaab     ", " aaaaaaa    ", " abaaba     ", "  aaaa      "], a=(218, 170, 104), b=(168, 120, 66))
item("strawberry", ["     l      ", "  ll ll ll  ", "   llllll   ", "  aallllaa  ", " aaealaaeaa ", " a*aaaeaaaa ", " aaaeaaaaea ", "  aaaaeaaa  ", "  aeaaaaea  ", "   aaaeaa   ", "    aaaa    ", "     aa     "], a=(228, 40, 56), e=(255, 222, 120))
SEEDS = ["  ss    s   ", " sss   sss  ", " ss    sss  ", "           s", "    ss    ss", "s   sss  sss", "ss  ss    s ", "sss    ss   ", " s     sss  ", "       ss   "]
KERNELS = ["  sss       ", " sssss  sss ", " sssss sssss", "  scs  sssss", "   c    scs ", "    sss  c  ", "   sssss    ", "   sssss    ", "    scs     ", "     c      "]
BULBS = ["     s      ", "    ss    s ", "   ssss  ss ", "   ssss ssss", "    ss  ssss", "  s   s  ss ", " ss  ss     ", "sssssssss   ", "ssss ssss   ", " ss   ss    "]
for _n, (_s, _c) in dict(tomato=(SEEDS, (238, 200, 140)), bell_pepper=(SEEDS, (250, 236, 176)), cucumber=(SEEDS, (196, 226, 160)), eggplant=(SEEDS, (150, 104, 130)), lettuce=(SEEDS, (88, 70, 54)),
                         strawberry=(SEEDS, (212, 84, 60)), chili=(SEEDS, (250, 170, 70)), corn=(KERNELS, (250, 206, 64)), peanut=(KERNELS, (200, 92, 60)), garlic=(BULBS, (240, 232, 226)), onion=(BULBS, (200, 120, 70))).items():
    item(_n + "_seeds", _s, s=_c, c=(255, 246, 214))

# ── Platos ───────────────────────────────────────────────────────────────────────────────────────────────────────────
BOWL = ["wbbbbbbbbbbbbw", "wwwwwwwwwwwwww", " wwwwwwwwwwww ", " bwwwwwwwwwwb ", "  wwwwwwwwww  ", "   bbbbbbbb   "]


def dish(name, food, soup, **more):
    item(name, stack(food, BOWL), a=soup, w=(166, 112, 64), b=(118, 74, 42), **more)


dish("beef_stew", ["    c   c     ", "     c   c    ", "   aar aaoa   ", " aarraaaoorra ", "waaaaolaarraaw"], (120, 64, 34), r=(150, 66, 44), c=(220, 220, 224))
dish("boar_stew", ["      cc      ", "    c cc      ", "   ac aarra   ", " aaaaarrraala ", "waoolaaraaalaw"], (166, 92, 44), r=(206, 124, 96), c=(244, 236, 216))
dish("chicken_soup", ["   c   c      ", "    c   c     ", "   ayyaavv    ", " aayaayavvvla ", "waaoaaayylaaaw"], (240, 200, 96), y=(255, 240, 180), c=(224, 224, 228))
dish("fish_stew", ["       u  u   ", "       uuu    ", "   aaa uua    ", " alaaauuuuaoa ", "waaaoaauuaalaw"], (226, 118, 60), u=(120, 170, 206))
dish("peanut_stew", ["     c   c    ", "    c   c     ", "   avvaaava   ", " aavvaaovvaaa ", "waalaavvaaovaw"], (184, 116, 58), v=(236, 196, 128), c=(224, 224, 228))
dish("ratatouille", ["   rr yy pp   ", "  rrryyyppp   ", " rrlryylppllr ", " rryyyppplllr ", "wryyppllrryypw"], (200, 70, 50), p=(126, 60, 146))
dish("salad", ["   ll  ll l   ", "  llell elll  ", " lrrllelloolr ", " lrrlecllolll ", "wlllleellrrllw"], (110, 180, 60), e=(196, 232, 140), l=(94, 176, 58))
dish("salsa", ["         yy   ", "        yyyy  ", "  aarayyyyyy  ", " alaaacyyyyaa ", "waaacaalaacaaw"], (210, 40, 30), r=(240, 90, 60), y=(244, 200, 96))
dish("spicy_chili", ["  r       c   ", "   rr    c    ", "  llrraaakka  ", " aaakaarraaaa ", "wakkaaarrakkaw"], (150, 36, 20), r=(240, 50, 30), k=(74, 28, 24), c=(226, 226, 230))
dish("vegetable_soup", ["    c   c     ", "     c   c    ", "   ooallaya   ", " aaooallayyaa ", "wllaaayyaaoolw"], (232, 158, 56), c=(224, 224, 228))
item("bacon_and_eggs", ["   aaa  aaa   ", "  accca accca ", " hcyycaccyyca ", "hccyyccccyycch", "hhcccaacccccah", "hrrcrrrcrrrcrh", "hhccrrccrrccrh", " hhhhhhhhhhhh ", "   hhhhhhhh   "], h=(196, 204, 216), a=(255, 255, 250), c=(255, 252, 240), r=(190, 60, 46), y=(255, 190, 40))
item("burger", ["   vvvvvvv   ", "  vvcvvvcvvv ", " vvvvvcvvvvvv", " vvcvvvvvcvvv", " llllllllllll", "lrrrrllrrrrll", " yyyyyyyyyyyy", " ddddddydddd ", " dddddddddddd", " vvvvvvvvvvvv", "  vvvvvvvvvv "], v=(222, 150, 70), c=(255, 232, 170), d=(108, 58, 34))
item("garlic_bread", ["       vvvv ", "     vvyyyvv", "   vvyylyyvv", "  vyylyyyvv ", " vyyyyylvv  ", "vylyylyvv   ", "vyyyyyvv    ", "vvylyvv     ", " vvvvv      "], v=(202, 128, 56), y=(255, 226, 140))
item("pancakes", ["      yy     ", "     yyyy    ", "  vvooooovv  ", " vvooooooovv ", " bbbvoobbobb ", " vvvvoovvovv ", " bbbbbobbbbb ", " vvvvvvvvvvv ", " bbbbbbbbbbb ", "hhhhhhhhhhhhh", " hhhhhhhhhhh "], v=(238, 188, 108), b=(188, 122, 58), o=(200, 98, 26), h=(212, 218, 228), y=(255, 238, 140))
item("hunter_skewer", ["           w", "         rw ", "        rrr ", "       rrr  ", "     llr    ", "    lll     ", "   oool     ", "  oooo      ", " rroo       ", " rrr        ", " wr         ", "w           "], r=(150, 70, 40), o=(246, 170, 50))
_strip = ["        aa  ", "       abca ", "  aa   abca ", " abca  aabca", " abca   abca", "  abca abca ", "  abca abca ", " abca  aabca", " abcaa  abca", "  abca  abca", "  abca abca ", " abca   aa  ", "  aa        "]
item("bacon", _strip, a=(214, 72, 74), b=(240, 130, 124), c=(255, 222, 206))
item("cooked_bacon", _strip, a=(138, 46, 28), b=(182, 74, 40), c=(236, 172, 100))
_patty = ["    aaaaa    ", "  aaaaabaaa  ", " aabaaaaaaba ", "aaaaabaaaaaaa", "aabaaaaabaaaa", "aaaaabaaaabaa", " aabaaaaaaaa ", " bbaaabaaabb ", "  bbbbbbbbb  "]
item("beef_patty", _patty, a=(206, 74, 70), b=(238, 150, 140))
item("cooked_beef_patty", over(_patty, ["  k  k  k", " k  k  k", "k  k  k"], 2, 2), a=(128, 72, 42), b=(92, 48, 28), k=(58, 30, 20))
_cuts = ["       aaa  ", "     aa*aab ", "    a*aaaab ", "   aaaaaab  ", "   aaaabb   ", "aaa bbb  aaa", "a*aaa  aa*ab", "aaaaab aaaab", " aaaab aaab ", "  bbb   bb  "]
item("chicken_cuts", _cuts, a=(248, 196, 178), b=(230, 158, 146))
item("cooked_chicken_cuts", _cuts, a=(222, 150, 72), b=(166, 94, 40))
_fillet = ["         aaa", "       aabaa", "     aabaaba", "   aabaabaac", "  abaabaabcc", " aabaabaacc ", "aabaabaacc  ", "aaabaaccc   ", "caaaaccc    ", " ccccc      "]
item("fish_fillet", _fillet, a=(248, 144, 112), b=(255, 206, 180), c=(172, 186, 200))
item("cooked_fish_fillet", _fillet, a=(226, 158, 88), b=(250, 214, 146), c=(140, 88, 52))
_crab = ["    aaaaa    ", "  aabaabaaa  ", " aabaabaabaa ", " abaabaabaac ", "aabaabaabaacc", "aaaaaaaaaaacc", " cccaaaaaccc ", "  cccccccc   "]
item("crab_meat", _crab, a=(248, 186, 176), b=(255, 226, 216), c=(232, 96, 80))
item("cooked_crab", ["aa        aa", "aa a    a aa", " aaa    aaa ", "  a kaak a  ", " aaaaaaaaaa ", "a aa*aaaaa a", " aaaaaaaaaa ", "a aabbbbaa a", " a aaaaaa a ", "a  a    a  a"], a=(236, 86, 36), b=(255, 176, 90), k=(30, 20, 20))
item("crab_claw", ["    aaa     ", "   aaaaa aa ", "  aa*aaa aaa", "  a*aac  aaa", " aaaacc  aaa", " aaaaac caaa", " aaaaaaaaaaa", "  aaaaaaaaa ", "   aaaaaaa  ", "    aaaa    ", "    bbb     ", "   aaaa     ", "   aaa      "], a=(212, 58, 40), b=(150, 30, 26), c=(255, 206, 170))
_haunch = ["         cc ", "         ccc", "        ccc ", "    aaaacc  ", "  aaaaaaa   ", " aabbbaaaa  ", "aabccbaaaa  ", "abcccbaaaa  ", "abccbbaaaa  ", "aabbbaaaa   ", " aaaaaaaa   ", "  aaaaa     "]
item("raw_boar", _haunch, a=(222, 96, 96), b=(250, 190, 180), c=(250, 240, 224))
item("cooked_boar", _haunch, a=(158, 84, 42), b=(212, 140, 78), c=(250, 240, 224))
_steak = ["   aaaaaa   ", " aaabbbbaaa ", "aabbbbbbbbaa", "abbebbbbbbba", "abbbebbcccba", "abebbbbcccba", "aabbbbbbccba", " aabbebbbba ", "  aaabbbaa  ", "    aaaa    "]
item("raw_moose", _steak, a=(250, 214, 200), b=(178, 36, 52), c=(255, 246, 232), e=(230, 120, 120))
item("cooked_moose", _steak, a=(206, 146, 84), b=(120, 64, 36), c=(250, 236, 210), e=(176, 108, 60))
item("moose_roast", ["      aaaa    ", "    aaaaaaa   ", "   aaekaekaa  ", "  aaekaekaea  ", " caaaaaaaaaac ", " cckaekaekacc ", "  aaaaaaaaaa  ", "llollrrllollrl", "hhhhhhhhhhhhhh", " hhhhhhhhhhhh "], a=(156, 84, 44), e=(214, 140, 74), k=(84, 42, 24), h=(208, 214, 224))
item("jerky", ["         aa ", "       aaba ", "      aabaa ", "     abaaa  ", "    aabab   ", "   aabaa aa ", "   abaa aba ", "  abaa aabaa", " aabb aabaa ", " abaa abaa  ", " aaa  aaaa  ", "      aa    "], a=(134, 52, 34), b=(188, 92, 58))
_pear = ["    mmm mm  ", "   mmmmmmm  ", "   aaaaaaa  ", "  aaeaaaeaa ", " aa*aaaaaaa ", " a*aaaeaaea ", " aaeaaaaaaa ", " aaaaaeaaaa ", "  aaeaaaea  ", "  aaaaaaaa  ", "    aaaa    "]
item("prickly_pear", _pear, a=(208, 46, 96), e=(255, 214, 160), m=(122, 172, 70))
item("cooked_prickly_pear", _pear, a=(142, 40, 58), e=(240, 170, 90), m=(92, 88, 44))
item("coconut", ["    aaaaaa  ", "  aabaaabaa ", " aabaabaaaba", " abaaaaabaaa", "aabaabaaaaba", "aaaaaaaabaaa", "abaakkakkaba", "aabakkakkaaa", " aaaaakaaaa ", " aabaakkaba ", "  aaabaaaa  ", "    aaaa    "], a=(126, 82, 48), b=(174, 124, 78), k=(50, 28, 20))
item("coconut_slice", ["a          a", "acc      cca", "aaccc  cccaa", "aacccccccca ", "aaacceeccaaa", " aaaccccaaa ", "  aaaaaaaa  ", "   baaaab   "], a=(120, 74, 42), b=(90, 52, 30), c=(255, 255, 248), e=(214, 236, 240))
item("seashell", sym("    ab", "  baab", " baabb"[:6], "baabaa", "baabaa", "bbabaa", " babaa", " bbbaa", "  bbab", "   bab", "    ba", "   aaa", "   aaa"), a=(252, 218, 196), b=(226, 138, 128))
item("maple_syrup", ["      ww    ", "      ww    ", "     ccc    ", "     c cccc ", "   ccccc  c ", "  coooooc c ", " cooEooooc  ", " coEooaoooc ", " cooaaaaooc ", " coooaaoooc ", " cooooaoooc ", "  coooooc   ", "   ccccc    "], c=(206, 226, 234), o=(186, 92, 24), E=(255, 190, 90), a=(240, 60, 40))

# ── Frascos y remedios ───────────────────────────────────────────────────────────────────────────────────────────────
FLASK = ["    www     ", "    www     ", "   ccccc    ", "    c c     ", "    cac     ", "   caaac    ", "  caaaaac   ", " caEaaaaac  ", " cEaaaaaac  ", " caaaaaaac  ", "  caaaaac   ", "   ccccc    "]
item("experience_flask", over(FLASK, ["  *  ", " *E  ", "   * "], 3, 6), a=(136, 224, 56), c=(214, 232, 226), E=(240, 255, 150))
item("herbal_elixir", over(FLASK, ["m", " m  m", "   m"], 3, 7), a=(170, 90, 214), c=(222, 214, 236), m=(255, 190, 240), E=(240, 200, 255))
item("herbal_remedy", ["   wwwwww   ", "   wwwwww   ", "  cccccccc  ", "  aaaaaaaa  ", "  aaaaaaaa  ", "  yyyyyyyy  ", "  yylyylyy  ", "  yyllllyy  ", "  yyylyyyy  ", "  yyyyyyyy  ", "  aaaaaaaa  ", "  cccccccc  "], a=(104, 176, 84), c=(214, 232, 226), y=(246, 236, 200), l=(56, 130, 60))
CAPSULE = ["    ssss    ", "     ss     ", "   iiiiii   ", "  aEaaaaaa  ", "  aEaaaaaa  ", "  ssssssss  ", "  aEaaaaaa  ", "  aEaaaaaa  ", "  aaaaaaaa  ", "  ssssssss  ", "   iiiiii   "]
item("oxygen_capsule", CAPSULE, a=(96, 186, 244), E=(226, 248, 255))
item("acid_vial", ["         ii ", "        iiii", "       ciii ", "      ccc   ", "     caac   ", "    caEac   ", "   caEac  a ", "  caaac     ", " caaac   a  ", " caac   aaa ", "  cc     a  "], a=(164, 236, 50), c=(214, 230, 224), i=(110, 112, 122), E=(236, 255, 150))

# ── Llaves, sellos y mapa ────────────────────────────────────────────────────────────────────────────────────────────
KEYS = dict(dungeon=(odd(" ggg", "ggEg", "gE E", "ggEg", " ggg", "  gg"), ["gggg", "g   ", "ggg "], (226, 170, 56), (120, 236, 255)),
            boss=(odd("g  g", "gggg", "gEgg", "gggg", " gkg", "  gg"), ["gggg", "g  g", "gggg"], (178, 36, 40), (255, 214, 80)),
            drawer=(odd(" ggg", "gg  ", "g   ", "gg  ", " ggg", "   g"), ["ggg ", "g   ", "ggg "], (196, 156, 96), (255, 255, 255)),
            labyrinth=(odd("gggg", "g   ", "g gg", "g g ", "g gg", "gg g"), ["ggg ", "g   ", "gggg"], (112, 146, 104), (210, 250, 160)),
            quantify=(odd("gggg", "gEEg", "gEgg", "gEEg", "gEgg", "gggg"), ["gg  ", "ggg ", "gggg"], (70, 130, 220), (230, 246, 255)),
            personal=(odd(" ggg", "ggEE", "ggEE", "gggE", "gEEE", " ggg"), ["ggg ", "g   ", "gg  "], (206, 74, 154), (255, 230, 244)))
for _n, (_h, _bits, _c, _g) in KEYS.items():
    _shaft = ["   g   "] * 4 + ["   " + b for b in _bits]
    item(_n + "_key", _h + [r.ljust(7) for r in _shaft], g=_c, E=_g)
item("tower_sigil", over(sym("  ggg", " gaaa", "gaaaa", "gaaaa", "gaaaa", "gaaaa", "gaaaa", "gaaaa", "gaaaa", "gaaaa", " gaaa", "  gaa", "   gg"), EMBLEM["tower"] + ["EEExEEE"], 1, 2), a=(74, 34, 110), g=(196, 120, 240), E=(250, 206, 255), x=(40, 16, 62))
item("realm_sigil", sym("     g", "    gg", "  gggr", " guaar", " guakk", "gguakE", "gguakE", " gpakk", " gpaao", "  gggo", "    gg", "     g"), a=(74, 24, 104), E=(255, 240, 170), k=(20, 8, 30))
item("void_sigil", sym("a     ", "aa  aa", " aaaaa", "  aaTT", " aaT  ", " aT  T", " aT  T", " aaT  ", "  aaTT", " aaaaa", "aa  aa", "a     "), a=(92, 48, 152), T=(110, 240, 255))
item("treasure_map", ["cc        cc ", "bccccccccccbb", " cccccccuuuu ", " clllcccccuu ", " clllccccccc ", " ccccrccrccc ", " ccrccccccrc ", " crcccccXcXc ", " cccccccrXrc ", " uucccccXcXc ", " uuuuccccccc ", "bccccccccccbb", "cc        cc "], c=(236, 214, 160), b=(178, 138, 80), r=(150, 90, 50), X=(224, 30, 30), l=(110, 160, 80), u=(90, 160, 200))
ART["appearance_mirror"] = lambda: sprite(over(sym("  g gg", "  gggg", " gguuu", "gguuuu", "gguuuu", "gguuuu", "gguuuu", " gguuu", "  gggg", "    gg", "    pp", "    gg", "   ggg"), ["   *", "  * ", " *  "], 2, 3), u=(150, 210, 240))
item("calendar", ["  s      s  ", "rrsrrrrrrsrr", "rrrrrrrrrrrr", "aaaaaaaaaaaa", "ccccccccccca", "cGGGGcYYYYca", "cGGGGcYYYYca", "cGGGGcYYYYca", "ccccccccccca", "cOOOOcUUUUca", "cOOOOcUUUUca", "ccccccccccca"],
     c=(242, 236, 216), a=(196, 184, 156), G=(110, 200, 80), Y=(246, 206, 70), O=(226, 126, 44), U=(120, 184, 236))
item("roc_feather", ["          aa", "        aaab", "       aacab", "      aacaab", "     aacaab ", "    aacaab  ", "   aacaab   ", "  aacaabb   ", "  acaab     ", "  caabb     ", " cc         ", "cc          "], a=(222, 160, 80), b=(140, 78, 42), c=(246, 234, 206))

# ── Reliquias de jefe y huevos ───────────────────────────────────────────────────────────────────────────────────────
item("cyclops_crown", sym("     g", "g    g", "g   gg", "gg ggg", "gggggg", "gggwww", "ggwwaa", "gggwww", "gggggg", "rgbgrg"), w=(244, 238, 222), a=(60, 150, 70), b=(70, 110, 220))
item("cyclops_eye", ["    cccc    ", "  cccccccc  ", " crcccccccc ", " ccaaaaacccc", "ccaallaaaccc", "ccalkkkaarcc", "ccalk*kaaccc", "ccaakkkaaccc", " ccaaaaacrc ", " cccccccccc ", "  rrccccr   ", "   r rr r   ", "     r      "], c=(244, 236, 220), a=(70, 140, 62), l=(150, 206, 90), r=(200, 50, 50), k=(20, 14, 20))
item("dragon_heart", ["   rr   oo  ", "   rr  oo   ", "  arroaaa   ", " aaaaoaaaaa ", "aaoaaaaoaaaa", "a*aoaaoaaaaa", "aaaaEEaaaoaa", "aaoEEEEoaaaa", " aaaEEaaoaa ", "  aoaaoaaa  ", "   aaaaaa   ", "    aaaa    ", "     aa     "], a=(176, 22, 34), r=(120, 30, 40), o=(255, 120, 40), E=(255, 220, 90))
item("sculk_heart", ["   aa   aa  ", "   a   aa   ", "  aaaaaaa   ", " aaTaaaaTaa ", "aaaaaTaaaaaa", "aaTaTTTaaTaa", "aaaTT*TTaaaa", "aaaaTTTaaaTa", " aTaaTaaaaa ", "  aaaaaaTa  ", "   aTaaaa   ", "    aaaa    ", "   a  a a   "], a=(12, 62, 76), T=(64, 240, 226))
item("totem_core", sym("    gg", "  gggg", " ggyyy", " gyyyy", "ggyEEE", "ggyE**", "ggyE**", "ggyEEE", " gyyyy", " ggyyy", "  gggg", "    gg"), y=(196, 130, 30), E=(80, 226, 130))
EGG = ["     aaa    ", "    aaaaa   ", "   aa*aaaa  ", "  aa*aaaaaa ", "  aaaaaaaaa ", " aaaaaaaaaaa", " aaaaaaaaaaa", " aaaaaaaaaaa", " aaaaaaaaaaa", "  aaaaaaaaa ", "  aaaaaaaaa ", "    aaaaa   "]
item("abyssal_egg", over(EGG, ["     E", "E   E E", " E E", "  E  E", " E E E E", "E   E", "     E"], 2, 4), a=(58, 32, 94), E=(214, 90, 255))
item("leviathan_egg", over(EGG, [" bb  bb", "b EbbE b", "  bb  bb", "b  bb  b", " Ebb  bE", "  b  bb"], 2, 5), a=(30, 124, 146), b=(18, 82, 108), E=(140, 255, 226))

# ── Mejoras: parche de cuero (mochila), marco de madera (cajón) y chip (máquina) ─────────────────────────────────────
PATCH = sym(" bbbbb", "bcbcbc", "baaaaa", "caaaaa", "baaaaa", "caaaaa", "baaaaa", "caaaaa", "baaaaa", "caaaaa", "bcbcbc", " bbbbb")
PLATE = sym("sswwww", "swwwww", "wwaaaa", "wwaaaa", "wwaaaa", "wwaaaa", "wwaaaa", "wwaaaa", "wwaaaa", "wwaaaa", "swwwww", "sswwww")


def upgrade(name, emblem, base, back, glow, **more):
    rows = [r + r[-1] for r in base]                         # 13 de ancho: el emblema, de 7, queda en el centro
    item(name, over(rows, EMBLEM[emblem], 3, 2 + (9 - len(EMBLEM[emblem])) // 2 - (base is PLATE)), a=back, E=glow, **more)


upgrade("feeding_backpack_upgrade", "apple", PATCH, (150, 100, 58), (236, 60, 50), b=(110, 68, 38), l=(110, 200, 70))
upgrade("pickup_backpack_upgrade", "down", PATCH, (150, 100, 58), (130, 236, 90), b=(110, 68, 38))
upgrade("restock_backpack_upgrade", "cycle", PATCH, (150, 100, 58), (120, 190, 255), b=(110, 68, 38))
upgrade("magnet_backpack_upgrade", "magnet", PATCH, (150, 100, 58), (236, 240, 248), b=(110, 68, 38))
upgrade("magnet_upgrade", "magnet", PLATE, (74, 52, 38), (236, 240, 248))
upgrade("fill_upgrade", "full", PLATE, (40, 74, 44), (130, 240, 110))
upgrade("hopper_upgrade", "funnel", PLATE, (74, 52, 38), (170, 176, 190))
upgrade("void_upgrade", "hole", PLATE, (28, 14, 44), (176, 96, 250))
for _i, _m in enumerate(((206, 210, 220), (250, 204, 64), (92, 236, 236))):
    _bars = [r for _ in range(_i + 1) for r in ("EEEEEEE", "       ")][:-1]
    item(f"capacity_{_i + 1}_upgrade", over([r + r[-1] for r in PLATE], [r for r in _bars], 3, 5 - _i), a=(74, 52, 38), s=_m, E=_m)
item("speed_upgrade", over(sym(" s s s", "saaaaa", " aaaaa", "saaaaa", " aaaaa", "saaaaa", " aaaaa", "saaaaa", " aaaaa", "saaaaa", " aaaaa", " s s s"), EMBLEM["bolt"], 3, 2), a=(34, 104, 66), E=(255, 236, 90), s=(200, 206, 214))

# ── Bolsas, mochilas y terminal ──────────────────────────────────────────────────────────────────────────────────────
SACK = ["    b  bb   ", "   bbbbbb   ", "    gggg    ", "   bbbbbbg  ", "  bbbbbbbbg ", " bbbbbbbbbb ", "bbb*bbbbbbbb", "bb*bEEbbbbbb", "bbbEEEEbbbbb", "bbbbEEbbbbbb", " bbbbbbbbbb ", "  bbbbbbbb  "]
for _n, _c, _g in (("ore_bag", (140, 90, 50), (190, 190, 196)), ("iron_ore_bag", (176, 178, 186), (240, 130, 80)), ("golden_ore_bag", (222, 168, 44), (255, 250, 200)),
                   ("diamond_ore_bag", (60, 188, 200), (220, 255, 255)), ("netherite_ore_bag", (74, 64, 72), (250, 150, 60)), ("resonite_ore_bag", (30, 140, 112), (160, 255, 214))):
    item(_n, SACK, b=_c, E=_g, g=COLORS["g"] if _n != "golden_ore_bag" else (170, 60, 40))
item("food_bag", ["      vv    ", "  ll vvvv   ", " lrr vvv l  ", " rrrrvvooo  ", "bbbbbbbbbbbb", " cbcbcbcbcb ", " bbbbbbbbbb ", " bbbbbbbbbb ", " bbbbbbbbbb ", " cbcbcbcbcb ", "  bbbbbbbb  "], b=(176, 124, 72), c=(232, 206, 150))
item("large_food_bag", ["    ggggg     ", "   g     g    ", " l vv yy  ll  ", "rrrvvvyy ooo  ", "rrrvvvyyyoooo ", "bbbbbbbbbbbbbb", "bcbcbcbcbcbcbb", "bbbbbbbbbbbbbb", "bbbbggggggbbbb", "bbbbbbbbbbbbbb", "bcbcbcbcbcbcbb", " bbbbbbbbbbbb "], b=(150, 86, 48), c=(226, 190, 130))
PACK = sym("    ss", "  bbbb", " bbbbb", " baaaa", " baaaa", "bbbbbb", "bbbbgg", "abaaaa", "abaaaa", "abaaag", "abaaaa", "bbbbbb", " bbbbb")
item("backpack", PACK, b=(134, 78, 42), a=(174, 112, 62), s=(96, 60, 36))
item("excellent_backpack", over(PACK, ["TT"], 5, 3), b=(74, 44, 130), a=(124, 82, 196), s=(236, 184, 58), T=(110, 240, 255))
item("wireless_terminal", ["         t ", "  t   t  i ", "   ttt   i ", " iiiiiiiiii", " iTTTTTTTTi", " iTnnTTnTTi", " iTTTTTTTTi", " iTnTTnnTTi", " iTTTTTTTTi", " iiiiiiiiii", " isisisiiri", " isisisiiii", " iiiiiiiiii"], T=(40, 150, 160), i=(84, 90, 108), n=(170, 255, 246), t=(40, 180, 190))


def generate(names=()):
    for name in names or ART:
        save("item/" + name, ART[name]())


if __name__ == "__main__":
    generate(sys.argv[1:])
