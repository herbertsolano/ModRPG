"""Texturas de todos los bloques a 16×16: `python3 gen_blocks.py` (con nombres, solo esas: `python3 gen_blocks.py jade_ore tomato`).
Materiales (`mat`), marcos (`niche`, `bevel`) y dibujos a mano (`draw`: una letra por píxel) con las paletas de `res.ramp`/`res.tones`."""
import math
import random
import sys

from PIL import Image

from res import A, blank, draw, ramp, rock, save, tones, w

WHITE = (255, 255, 255, 255)
R7 = (0.3, 0.46, 0.64, 0.82, 1.0, 1.2, 1.42)
ART = {}        # nombre de textura → función que la dibuja


def seven(c):
    """Siete tonos: 0 el contorno, 4 el color, 6 el brillo."""
    return ramp(c, R7)


def grain(c):
    """Siete tonos más juntos, para la madera."""
    return ramp(c, (0.42, 0.54, 0.7, 0.84, 0.94, 1.03, 1.14))


def paint(fn, base=None):
    img = base.copy() if base else blank()
    for y in range(16):
        for x in range(16):
            c = fn(x, y)
            if c:
                img.putpixel((x, y), tuple(c) if len(c) == 4 else (*c, 255))
    return img


def noise(seed, a=4, b=4):
    """Ruido 0..1 que encaja por los bordes, repartido por igual."""
    img = rock([(i, i, i, 255) for i in range(256)], seed, a, b, 0.2)
    return lambda x, y: img.getpixel((x % 16, y % 16))[0] / 255


# ------------------------------------------------------------------ materiales
def bricks(c, seed, w=8, h=4, joint=0.36, moss=None):
    s, rng = seven(c), random.Random(seed)
    tint = {(i, j): rng.choice((-1, 0, 0, 0, 1)) for i in range(8) for j in range(8)}
    n, m = noise(seed), noise(seed + 9)

    def at(x, y):
        j = y // h
        u = (x + (w // 2 if j % 2 else 0)) % 16
        i, a, b = u // w, u % w, y % h
        if moss and m(x, y) > 0.74:
            return moss[int(n(x, y) * 3.9)]
        if a == w - 1 or b == h - 1:
            return s[1]
        k = 4 + tint[i, j] + (1 if b == 0 or a == 0 else 0) - (1 if b == h - 2 or a == w - 2 else 0)
        return s[max(2, min(6, k - (n(x, y) < 0.14)))]
    return paint(at)


def scales(c, seed, glow=None):
    """Escamas que se montan unas sobre otras; `glow` enciende las juntas de algunas."""
    s, rng = seven(c), random.Random(seed)
    lit = {(rng.randrange(4), rng.randrange(4)) for _ in range(4)} if glow else ()

    def at(x, y):
        j = y // 4
        u = (x + (2 if j % 2 else 0)) % 16
        a, b = u % 4, y % 4
        shape = ("1431", "2542", "2543", "1220")[b][a]
        if glow and (u // 4, j) in lit and shape in "01":
            return glow
        return s[int(shape) + (1 if (u // 4 + j) % 3 == 0 else 0)]
    return paint(at)


def plates(c, seed, h=8):
    """Chapa de metal en franjas, con bisel y remaches."""
    s, n = seven(c), noise(seed, 8, 1)
    return paint(lambda x, y: s[5] if y % h == 0 else s[1] if y % h == h - 1 else s[2] if y % h == h - 2 else
                 s[6] if (x % 8, y % h) == (2, 2) else s[2] if (x % 8, y % h) == (2, 3) else s[4 if n(x, y) > 0.45 else 3])


def tiles(c, seed):
    """Baldosas irregulares, como la prismarina."""
    rng = random.Random(seed)
    s, pts = seven(c), [(rng.random() * 16, rng.random() * 16, rng.choice((-1, 0, 0, 1))) for _ in range(11)]

    def at(x, y):
        d = sorted((math.hypot(min(abs(x - a), 16 - abs(x - a)), min(abs(y - b), 16 - abs(y - b))), k, x < a and y <= b) for a, b, k in pts)
        return s[1] if d[1][0] - d[0][0] < 0.9 else s[4 + d[0][1] + d[0][2]]
    return paint(at)


def facets(c, seed, alpha=255):
    """Cristal tallado: triángulos planos de distinto tono."""
    s, rng = seven(c), random.Random(seed)
    tint = {(i, j, k): rng.randint(2, 5) for i in range(2) for j in range(2) for k in range(4)}

    def at(x, y):
        a, b = x % 8 - 3.5, y % 8 - 3.5
        k = (0 if b < 0 else 2) if abs(b) > abs(a) else (1 if a < 0 else 3)
        t = tint[x // 8, y // 8, k] + (1 if k < 2 else -1)
        return s[6][:3] + (alpha,) if abs(abs(a) - abs(b)) < 0.1 and k < 2 else s[max(1, min(6, t))][:3] + (alpha,)
    return paint(at)


def boards(c, seed, seam=None, wave=0):
    """Cuatro tablas con veta, junta oscura y clavos."""
    s, rng = grain(c), random.Random(seed)
    grid = [[0] * 16 for _ in range(16)]
    for j in range(4):
        base, cut = rng.choice((0, 0, -1)) if j else 0, (3 + j * 6 + rng.randint(0, 2)) % 16
        for b in range(4):
            for x in range(16):
                grid[j * 4 + b][x] = 1 if b == 3 else 4 + base + (1 if b == 0 else 0)
        for _ in range(5):
            x0, b, n, k = rng.randrange(16), rng.randrange(3), rng.randint(3, 7), rng.choice((-1, -1, 1))
            for i in range(n):
                grid[j * 4 + b][(x0 + i) % 16] += k
        for b in range(3 if j % 2 else 0):      # una tabla sí y otra no se corta
            grid[j * 4 + b][cut] = 1
            grid[j * 4 + b][(cut + 1) % 16] = 5 + base
        if j % 2: grid[j * 4 + 1][(cut - 2) % 16] = grid[j * 4 + 1][(cut + 3) % 16] = 2
    lit = {(rng.randrange(16), 3 + 4 * rng.randrange(4)) for _ in range(5)} if seam else ()
    lit = {((x + i) % 16, y) for x, y in lit for i in range(2)}
    return paint(lambda x, y: seam if (x, y) in lit else s[max(1, min(6, grid[(y + round(wave * math.sin(x * math.pi / 8))) % 16][x]))])


def bevel(img, x0, y0, x1, y1, s, sunk=False):
    """Marco de un píxel con luz arriba a la izquierda (hundido: al revés)."""
    hi, lo = (s[2], s[5]) if sunk else (s[5], s[2])
    for x in range(x0, x1 + 1):
        img.putpixel((x, y0), hi); img.putpixel((x, y1), lo)
    for y in range(y0, y1 + 1):
        img.putpixel((x0, y), hi); img.putpixel((x1, y), lo)
    img.putpixel((x0, y0), s[3] if sunk else s[6]); img.putpixel((x1, y1), s[6] if sunk else s[1])
    return img


SHAPES = {
    "square": lambda a, b: max(abs(a), abs(b)) < 5.4, "round": lambda a, b: a * a + b * b < 34, "diamond": lambda a, b: abs(a) + abs(b) < 7.4,
    "arch": lambda a, b: abs(a) < 5.4 and b < 5.4 and (b > -1 or a * a + (b + 0.6) ** 2 < 33), "octagon": lambda a, b: max(abs(a), abs(b)) < 5.4 and abs(a) + abs(b) < 8.6,
    "door": lambda a, b: abs(a) < 4.4 and b < 5.4 and b > -5.4, "hex": lambda a, b: abs(a) < 5.6 and abs(b) + abs(a) * 0.55 < 6.6,
}


def niche(img, shape, trim, dark):
    """Hueco oscuro con reborde de metal: la luz le da por arriba a la izquierda."""
    inside = lambda x, y: SHAPES[shape](x - 7.5, y - 7.5)
    for y in range(16):
        for x in range(16):
            if inside(x, y):
                shadow = not (inside(x, y - 1) and inside(x - 1, y))
                img.putpixel((x, y), dark[0] if shadow else dark[1])
            elif any(inside(x + a, y + b) for a in (-1, 0, 1) for b in (-1, 0, 1)):
                img.putpixel((x, y), trim[5] if inside(x, y + 1) or inside(x + 1, y) or inside(x + 1, y + 1) else trim[2])
    return img


def border(img, s, studs=True):
    bevel(img, 0, 0, 15, 15, s)
    if studs:
        for x in (1, 14):
            for y in (1, 14):
                img.putpixel((x, y), s[6]); img.putpixel((x + (1 if x == 1 else -1), y), s[3]); img.putpixel((x, y + (1 if y == 1 else -1)), s[3])
    return img


# ------------------------------------------------------------------ tronos, altares y núcleos
# emblema (1-5 = gema; a-e = segundo color), centrado en su hueco
EMBLEMS = {
    "skull": ["..23432..", ".2455542.", ".4555554.", ".4kk4kk4.", ".3kc4kc3.", ".2443442.", "..24k42..", "..2k3k2..", "..1k2k1.."],
    "snout": [".2.....2.", "243...342", ".2455542.", ".4k555k4.", ".4555554.", "e345554.e", "de3k3k3ed", ".dd333dd.", "..23332.."],
    "heart": [".34...43.", "3554.4543", "455434444", "455444443", "344444432", ".3444432.", "..34432..", "...332...", "....2...."],
    "crown": ["....5....", ".4..5..4.", ".5.454.5.", ".5445445.", ".4544454.", ".3444443.", ".3c3d3c3.", ".2333332.", "........."],
    "swords": ["54.....45", "344...443", ".344.443.", "..34443..", "...444...", "e.34443.e", ".ed3.3de.", ".bed.deb.", "bb.d.d.bb"],
    "trident": ["....5....", ".4..5..4.", ".5..5..5.", ".5..5..5.", ".45.5.54.", "..45554..", "....4....", "....4....", "....3...."],
    "eye": ["....4....", "..45554..", ".455k554.", "4555k5554", "4555k5554", "3455k5543", ".345k543.", "..34443..", "....3...."],
    "shield": ["4555.5554", "4544.4454", "454ddd454", "444dkd444", "344ddd443", "344.d.443", ".34...43.", "..34.43..", "...3.3..."],
    "echo": ["..34543..", ".4.....4.", "3..343..3", "4.4...4.4", "5.3.e.3.5", "4.4...4.4", "3..343..3", ".4.....4.", "..34543.."],
    "spider": ["3..4.4..3", ".4.454.4.", "..45554..", "345ded543", "..45554..", ".34ded43.", "4..454..4", "3...3...3", "3.......3"],
    "kraken": ["..34543..", ".4555554.", ".5e454e5.", ".4555554.", "..45554..", ".4.454.4.", "4.4.4.4.4", "3.3.3.3.3", ".2..2..2."],
    "rune": ["....5....", "...5.5...", "..5.4.5..", ".5.444.5.", "5.44e44.5", ".5.444.5.", "..5.4.5..", "...5.5...", "....5...."],
    "star": ["....5....", "....5....", "...454...", ".4.454.4.", "555454555", ".4.454.4.", "...454...", "....5....", "....5...."],
    "naga": ["..3454...", ".45k55e..", ".4554.e..", ".344.....", "..3443...", "....344..", ".2...44..", ".344443..", "..2332..."],
    "lich": ["5..5..5..", "5454545..", ".34443...", "..45554..", "..5k5k5..", "..45554..", "...4k4...", "..e4k4e..", ".e.....e."],
    "hydra": ["44..4..44", "5k4454k5.", ".44.5.44.", "..4.4.4..", "..44444..", "...444...", "..34443..", ".3444443.", "..33333.."],
    "flake": ["....5....", "5..454..5", ".4..5..4.", "..4.5.4..", ".5555555.", "..4.5.4..", ".4..5..4.", "5..454..5", "....5...."],
}
# núcleo: (material, color, metal del marco, forma del hueco, emblema, color, segundo color)
CORES = {
    "boss_altar": ("bricks", (74, 68, 70), (150, 40, 40), "arch", "skull", (236, 214, 170), (220, 40, 40)),
    "piglin_throne": ("bricks", (52, 44, 52), (226, 170, 50), "octagon", "snout", (232, 150, 130), (250, 240, 210)),
    "crystal_heart": ("facets", (112, 70, 170), (190, 130, 240), "diamond", "heart", (250, 130, 230), (255, 255, 255)),
    "castle_throne": ("bricks", (92, 88, 98), (232, 180, 52), "arch", "crown", (250, 200, 60), (214, 36, 50)),
    "arena_core": ("bricks", (186, 152, 100), (150, 74, 44), "round", "swords", (206, 214, 226), (190, 110, 50)),
    "abyss_throne": ("tiles", (52, 122, 122), (214, 190, 110), "arch", "trident", (110, 250, 220), (255, 255, 255)),
    "dragon_matriarch_throne": ("scales", (132, 40, 34), (210, 130, 50), "hex", "eye", (255, 178, 40), (255, 240, 150)),
    "scale_herald_throne": ("scales", (150, 112, 54), (190, 190, 200), "octagon", "shield", (226, 186, 70), (206, 44, 36)),
    "echo_guardian_throne": ("tiles", (26, 58, 70), (60, 100, 116), "round", "echo", (70, 230, 232), (220, 255, 255)),
    "sculk_weaver_throne": ("rock", (28, 38, 58), (120, 140, 176), "hex", "spider", (110, 170, 250), (240, 250, 255)),
    "abyssal_kraken_throne": ("tiles", (78, 42, 96), (70, 180, 160), "round", "kraken", (190, 100, 226), (130, 255, 210)),
    "dungeon_core": ("bricks", (50, 46, 56), (118, 112, 126), "diamond", "rune", (240, 60, 50), (255, 210, 120)),
    "mage_altar": ("bricks", (44, 62, 132), (232, 190, 74), "octagon", "star", (150, 220, 255), (255, 250, 200)),
}


def mat(kind, c, seed):
    return {"bricks": bricks, "facets": facets, "tiles": tiles, "scales": scales}.get(kind, lambda c, s: rock(seven(c)[1:6], s))(c, seed)


def emblem(img, name, main, extra, y=3):
    rows = EMBLEMS[name]
    return draw(img, rows, dict(tones(main=main, abcde=extra), k=(16, 12, 20, 255)), 3 if len(rows[0]) == 9 else 2, y)


def widen(rows):
    """Emblema de 9 de ancho a 10 (columna central doble) para que quede centrado."""
    return [r[:5] + r[4] + r[5:] for r in rows]


def core_side(name):
    kind, c, trim, shape, art, main, extra = CORES[name]
    s = seven(trim)
    img = niche(border(mat(kind, c, len(name) * 7), s), shape, s, ramp(tuple(v // 3 for v in c), (0.5, 0.95)))
    return draw(img, widen(EMBLEMS[art]), dict(tones(main=main, abcde=extra), k=(16, 12, 20, 255)), 3, 4 if shape in ("arch",) else 3)


def seal(c, trim, main, seed, kind="bricks", lit=True, rays=8):
    """Tapa redonda: anillo de metal, runas en los rayos y gema en el centro."""
    s, g = seven(trim), ramp(main) if lit else ramp(tuple(int(v * 0.25 + 26) for v in main))
    dark = ramp(tuple(v // 3 for v in c), (0.6, 1.0))

    def at(x, y):
        a, b = x - 7.5, y - 7.5
        d, ang = math.hypot(a, b), math.atan2(b, a)
        if d < 2.3: return g[4 if a + b < -1 else 3 if a + b < 1.5 else 2]
        if d < 3.2: return s[5 if a + b < 0 else 2]
        if d < 5.7: return g[3] if abs(math.sin(ang * rays / 2 + 0.4)) < 0.34 and d > 3.6 else dark[1]
        if d < 6.8: return s[5 if a + b < 0 else 2]
    return paint(at, border(mat(kind, c, seed), s))


for _n in CORES:
    ART[_n + "_side"] = lambda n=_n: core_side(n)
    ART[_n + "_top"] = lambda n=_n: seal(CORES[n][1], CORES[n][2], CORES[n][5], len(n) * 5, CORES[n][0], rays=6 + len(n) % 4)

DUSK = {"naga": ((58, 132, 62), (255, 220, 60), "naga"), "dusk_lich": ((84, 52, 124), (250, 170, 90), "lich"), "hydra": ((44, 84, 120), (250, 80, 60), "hydra"),
        "snow_queen": ((150, 190, 224), (240, 252, 255), "flake"), "minotaur_king": ((112, 70, 46), (255, 200, 70), None)}
MOSS = ramp((92, 130, 56), (0.5, 0.7, 0.9, 1.1))
ART["dusk_altar_side"] = lambda: draw(border(bricks((112, 118, 112), 31, moss=MOSS), seven((120, 104, 82))),
                                      ["", "", "", "...a........a..", "..aea......aea.", "...a..4554..a..", ".....5....5....", "....5..ee..5...", "....4.eeee.4...", "....4..ee..4...",
                                       ".....4....4....", "...a..3443..a..", "..aea......aea.", "...a........a.."], tones(main=(180, 160, 200), abcde=(240, 150, 80)))


def dusk_top(boss, used):
    body, glow, art = DUSK[boss]
    dead = lambda c: tuple(int(v * 0.25 + 30) for v in c)
    img = niche(border(bricks((104, 110, 104), 33, moss=MOSS), seven((120, 104, 82))), "octagon", seven(body), ramp(tuple(v // 3 for v in body), (0.6, 0.9)))
    return draw(img, widen(EMBLEMS[art]), dict(tones(main=dead(glow) if used else glow, abcde=dead(body) if used else (255, 90, 90)), k=(16, 12, 20, 255)), 3, 3)


for _n in list(DUSK)[:4]:
    for _u in (False, True):
        ART[f"{_n}_altar_top{'_used' if _u else ''}"] = lambda n=_n, u=_u: dusk_top(n, u)

# Trofeos: la cara del jefe, 16×16 estirados sobre una cabeza de 8 bloques de lado (se ve por las seis caras).
FACES = {
    "naga": ["3333333333333333", "3454534554354543", "2343423443243432", "3454534554354543", "2343423443243432", "3kkk45344354kkk3", "3keek453354keek3", "2keWek3443keWek2",
             "3keek453354keek3", "33kk34555543kk33", "2343345kk5433432", "3454455555544543", "k22222222222222k", "3W3W3W3WW3W3W3W3", "2W2323232323W232", "2222222222222222"],
    "dusk_lich": ["ee3eee3ee3eee3ee", "4edd4edddde4dde4", "3dcd3dcddcd3dcd3", "1111111111111111", "2455555555555542", "2555555555555552", "4555455555545554", "45kkkk5555kkkk54",
                  "45keWk5555kWek54", "45keek5445keek54", "355kk55kk55kk553", "245555kkkk555542", "2344555555554432", ".k4k5k4k5k4k5k4k", "2k5k5k5k5k5k5k52", "2344434443444432"],
    "hydra": ["2343423443243432", "3454534554354543", "2343423443243432", "34k4534554354k43", "3kkk42344324kkk3", "3kedk453354kdek3", "2keWek3443keWek2", "34kkk453354kkk43",
              "2343423443243432", "34545k4554k54543", "2343423443243432", "1111111111111111", "W3W3W33WW33W3W3W", "kWkWkkWkkWkkWkWk", "WkWkWWkWWkWWkWkW", "2222222222222222"],
    "snow_queen": ["5W5WW5WWWW5WW5W5", "W5dW5dWeeWd5Wd5W", "5dcd5ceddec5dcd5", "4544455555544454", "45WWWWWWWWWWWW54", "4WWWWWWWWWWWWWW4", "4WddWWWWWWWWddW4", "4WWkkkWWWWkkkWW4",
                   "4WkeekWWWWkeekW4", "4WWkkWWWWWWkkWW4", "45WWWWW55WWWWW54", "45WWWWW44WWWWW54", "445WWWWWWWWWW544", "4445WWddddWW5444", "44445WWWWWW54444", "4444455555544444"],
    "minotaur_king": ["2322332332332232", "3433443443443343", "3444344334434443", "2344433443344432", "3444344334434443", "34kkk443344kkk43", "3keek443344keek3", "34kkk443344kkk43",
                      "3444455555544443", "2344555555554432", "345kk555555kk543", "345kk5dddd5kk543", "2345555d5d555432", "234kkkkkkkkkk432", "2345W555555W5432", "2233333333333322"],
}
for _n, (_b, _g, _) in DUSK.items():
    ART[_n + "_trophy"] = lambda n=_n, b=_b, g=_g: draw(blank(), [r.replace(".", "k") for r in FACES[n]], dict(tones(main=(226, 218, 200) if n == "dusk_lich" else b, abcde=g),
                                                       k=(18, 14, 22, 255), W=(238, 244, 250, 255)))


# ------------------------------------------------------------------ máquinas
STEEL = (104, 108, 120)


def casing(trim, seed, body=STEEL):
    """Chapa atornillada con cantoneras del metal de su nivel."""
    img, s = plates(body, seed), seven(trim)
    bevel(img, 0, 0, 15, 15, seven(body))
    for a in range(5):          # cantoneras en L
        for x, y in ((a, 0), (0, a), (15 - a, 0), (15, a), (a, 15), (0, 15 - a), (15 - a, 15), (15, 15 - a)):
            img.putpixel((x, y), s[5 if x + y < 15 else 3])
        for x, y in ((a, 1), (1, a), (15 - a, 1), (14, a), (a, 14), (1, 15 - a), (15 - a, 14), (14, 15 - a)):
            if a and a < 4: img.putpixel((x, y), s[3 if x + y < 15 else 2])
    for x in (1, 14):
        for y in (1, 14): img.putpixel((x, y), s[6])
    return img


# k = hueco, m = metal oscuro, n = metal claro, 1-5 = fuego o fluido (se enciende), a-e = metal del nivel
FRONTS = {
    "basic_factory": ["", "", "...nnnnnnnnnn...", "..nkkkkkkkkkkm..", "..nkmkmkkmkmkm..", "..nkkkkkkkkkkm..", "..nmmmmmmmmmmm..", "", "....dddddddd....", "...dkkkkkkkkb...",
                      "..dkk1k22k1kkb..", "..dk1323k3231b..", "..dk2434243432b.", "..dcbbbbbbbbbb.."],
    "advanced_factory": ["", "", "..deedd..ddeed..", ".dkkkkkbdkkkkkb.", ".dk1k2kbdk2k1kb.", ".d13231bd13231b.", ".d24342bd24342b.", ".dbbbbbbbbbbbbb.", "..nnnnnnnnnnnn..", "..nk4k4k4k4k4m..",
                         "..nkkkkkkkkkkm..", "..nmmmmmmmmmmm..", "", "....e.d.d.e...."],
    "elite_factory": ["", "", "..ddd..ddd..ddd.", ".dk1kbdk1kbdk1kb", ".dk2kbdk2kbdk2kb", ".d1331d1331d133b", ".d2442d2442d244b", ".d2552d2552d255b", ".d2442d2442d244b", ".d1331d1331d133b",
                      "..bbb..bbb..bbb.", "...n....n....n..", "..nnnnnnnnnnnnn.", "..mmmmmmmmmmmmm."],
    "draconic_factory": [".e............e.", ".de..........ed.", ".cde.dddddd.edc.", "..cdddddddddddc.", "..dk4kdddddk4kd.", "..dkkddeeddkkdc.", "...ddddddddddc..", "..dWkWkWWkWkWdc.",
                         ".dk1k1k22k1k1kc.", ".dk12323323231c.", ".dk23434434332c.", ".dkWk3W33W3kWkc.", "..dWdWddddWdWdc.", "...ccccccccccc.."],
    "enrichment_chamber": ["", "", "....dddddddd....", "...dkkkkkkkkb...", "..dkkk2332kkkb..", "..dkk243342kkb..", "..dk24W55432kb..", "..dk345554431b..", "..dk244554421b..", "..dkk2444321kb..",
                           "..dkkk1221kkkb..", "...dkkkkkkkkb...", "....bbbbbbbb....", "..n4n......n4n.."],
    "crusher": ["", "..dddddddddddd..", "..dkkkkkkkkkkb..", "..dnknknnknknb..", "..dnnnnnnnnnnb..", "..dmnmnmmnmnmb..", "..dkmkmkkmkmkb..", "..d3k2k33k2k3b..", "..dkmkmkkmkmkb..", "..dmnmnmmnmnmb..",
                "..dnnnnnnnnnnb..", "..dnknknnknknb..", "..dkkkkkkkkkkb..", "..bbbbbbbbbbbb.."],
    "purification_chamber": ["", "...nn.nnnn.nn...", "...mm.mmmm.mm...", "..dddddddddddd..", "..dkkkkkkkkkkb..", "..dk5kkk4kkkkb..", "..d3443344334b..", "..d3W334443W3b..", "..d233W332233b..", "..d2332233W32b..",
                             "..d1223322221b..", "..d1112211111b..", "..bbbbbbbbbbbb..", "....n......n...."],
    "chemical_injection_chamber": ["", "......nnnn......", ".......mm.......", "....dddddddd....", "....dkknnkkb....", "....dknnnnkb....", "....dW4444wb....", "....d5444433....", "....d4433332....", "....d3332222....",
                                   "....bbb33bbb....", "..nn..n33m..nn..", "..n3nnn33mnn3m..", "..mm..m22m..mm.."],
    "storage_terminal": ["", "", "..nnnnnnnnnnnn..", "..nkkkkkkkkkkm..", "..nk44k33k55km..", "..nk44k33k55km..", "..nkkkkkkkkkkm..", "..nk33k55k44km..", "..nk33k55k44km..", "..nkkkkkkkkkkm..",
                         "..nk222k2222km..", "..nmmmmmmmmmmm..", "", "...dd.dd.dd.3..."],
    "drawer_controller": ["", "...d........d...", "..ded......ded..", "...d.dddddd.d...", "....dkkkkkkb....", "...dkk4554kkb...", "...dk4kkkk3kb...", "...dk5k33k3kb...", "...dk5k33k3kb...", "...dk4kkkk2kb...",
                          "...dkk3322kkb...", "....dkkkkkkb....", "...d.bbbbbb.d...", "..ded......ded..", "...d........d..."],
    "storage_importer": ["", "", "...dddddddddd...", "..dkkkkkkkkkkb..", "..dk3kkkkkk3kb..", "..dk43kkkk34kb..", "..dk543kk345kb..", "..dkk543345kkb..", "..dkkk5445kkkb..", "..dkkkk55kkkkb..",
                         "..dkkkkkkkkkkb..", "..dk33333333kb..", "..dkkkkkkkkkkb..", "...bbbbbbbbbb..."],
    "storage_exporter": ["", "", "...dddddddddd...", "..dkkkkkkkkkkb..", "..dk33333333kb..", "..dkkkkkkkkkkb..", "..dkkkk55kkkkb..", "..dkkk5445kkkb..", "..dkk543345kkb..", "..dk543kk345kb..",
                         "..dk43kkkk34kb..", "..dk3kkkkkk3kb..", "..dkkkkkkkkkkb..", "...bbbbbbbbbb..."],
}
FAN = ["", "", ".....dddddd.....", "....dkkkkkkb....", "...dkknkkmkkb...", "..dkknnkkmmkkb..", "..dkknnnmmmkkb..", "..dkkkn45mkkkb..", "..dkkkm54nkkkb..", "..dkkmmmnnnkkb..", "..dkkmmkknnkkb..",
       "...dkkmkknkkb...", "....dkkkkkkb....", ".....bbbbbb....."]
HATCH = ["", "", "....dddddddd....", "...dnnnnnnnnb...", "..dnn......mmb..", "..dn.dddddd.mb..", "..dn.d4554b.mb..", "..dn.d5444b.mb..", "..dn.d4443b.mb..", "..dn.d4332b.mb..", "..dn.bbbbbb.mb..",
         "..dnn......mmb..", "...dmmmmmmmmb...", "....bbbbbbbb...."]
PIPES = ["", "", "", "...nn......nn...", "...nm.ddd..nm...", "...nmdkkkb.nm...", "...nmdk4kbnnm...", "...nmdk4kbmmm...", "...nmdk3kb......", "...nmdkkkb.nnn..", "...nm.bbb..nkm..", "...nmnnnnnnnkm..",
         "...mmmmmmmmmmm.."]
SLATS = ["", "", "", "...nnnnnnnnnn...", "...kkkkkkkkkk...", "................", "...nnnnnnnnnn...", "...kkkkkkkkkk...", "................", "...nnnnnnnnnn...", "...kkkkkkkkkk...", "................",
         "....d.d..4.4...."]
FIRE = (250, 134, 34)
MACHINES = {  # metal del nivel, color del fluido o fuego, chapa, tapa
    "basic_factory": ((158, 156, 160), FIRE, (106, 104, 108), FAN, SLATS), "advanced_factory": ((236, 184, 60), FIRE, (96, 92, 96), FAN, SLATS),
    "elite_factory": ((84, 220, 220), (90, 214, 255), (74, 92, 108), FAN, PIPES), "draconic_factory": ((200, 44, 48), (255, 120, 40), (64, 48, 58), FAN, SLATS),
    "enrichment_chamber": ((110, 170, 100), (96, 224, 96), (104, 112, 108), HATCH, PIPES), "crusher": ((190, 150, 70), (255, 150, 50), (108, 104, 102), FAN, SLATS),
    "purification_chamber": ((90, 160, 214), (90, 190, 250), (108, 116, 128), HATCH, PIPES), "chemical_injection_chamber": ((196, 200, 90), (196, 240, 60), (96, 98, 110), HATCH, PIPES),
    "storage_terminal": ((150, 92, 232), (70, 236, 170), (84, 80, 104), HATCH, SLATS),
}


def machine(rows, name, lit=True):
    trim, glow, body, _, _ = MACHINES[name]
    metal = seven(tuple(min(255, int(v * 1.25)) for v in body))
    fluid = glow if lit else tuple(int(v * 0.22 + 24) for v in glow)
    return draw(casing(trim, len(name), body), rows, dict(tones(main=fluid, abcde=trim), k=(22, 20, 28, 255), m=metal[2], n=metal[5], w=metal[5], W=(244, 240, 226, 255)))


for _n in MACHINES:
    if _n != "storage_terminal":
        ART[_n + "_front_on"] = lambda n=_n: machine(FRONTS[n], n)
    ART[_n + "_front"] = lambda n=_n: machine(FRONTS[n], n, n == "storage_terminal")
    ART[_n + "_top"] = lambda n=_n: machine(MACHINES[n][3], n)
    ART[_n + "_side"] = lambda n=_n: machine(MACHINES[n][4], n)
for _n, _c in (("storage_importer", (90, 170, 255)), ("storage_exporter", (255, 160, 70))):
    ART[_n + "_front"] = lambda n=_n, c=_c: draw(casing((150, 92, 232), 9, (84, 80, 104)), FRONTS[n], dict(tones(main=c, abcde=(150, 92, 232)), k=(20, 18, 30, 255)))
ART["storage_cable"] = lambda: paint(lambda x, y: [(40, 36, 56), (112, 104, 140), (88, 80, 114), (190, 130, 255), (150, 92, 232), (74, 66, 98), (58, 52, 78), (40, 36, 56)][
    max(0, min(7, (y if 5 <= y <= 10 else 5) - 5 + 1))] if (x % 5) else (64, 58, 86))

# ------------------------------------------------------------------ menas y gemas
STONE = [(104, 104, 104, 255), (116, 116, 116, 255), (124, 124, 124, 255), (130, 130, 131, 255), (143, 143, 143, 255)]
DEEP = [(56, 56, 60, 255), (69, 69, 74, 255), (78, 78, 84, 255), (88, 88, 93, 255), (104, 104, 108, 255)]
END = [(190, 188, 130, 255), (206, 208, 142, 255), (219, 222, 158, 255), (228, 230, 172, 255), (238, 246, 184, 255)]
VOID = [(42, 32, 58, 255), (48, 37, 66, 255), (54, 42, 74, 255), (60, 48, 82, 255), (68, 55, 93, 255)]
# cada gema crece con su forma: k = sombra en la roca, 1-5 = gema, a-e = segundo color
VEINS = {
    "jade": ["................", "..2332..........", ".245542k...232..", ".2454442k.24542.", "..234442k.2342k.", "...k2232k..kkk..", ".....kkk........", "..........2333..", "...232...245543.",
             "..24542..2454442", "..23442k..234432", "...222k....2222k", "....kk......kkk.", ".......232......", ".......242k.....", "........kk......"],
    "opal": ["................", "...2cd..........", "..2d553k....34..", ".2c55e42k..3e5dk", ".2d4e432k..2d42k", "..2343ck....kkk.", "...kkkk.........", ".............2d.", "....3d......2e5d",
             "...2e54k....245c", "...2d43k.....2ck", "....2ck.......k.", ".....k...3d.....", "........2e54k...", "........2c42k...", ".........kkk...."],
    "garnet": ["..5544..........", ".554443...55....", ".544332k.5543...", ".443322k.4432k..", "..3221kk.3321k..", "...kkkk...kkk...", "................", ".........55544..",
               "..554....544432.", ".55443...443332k", ".44332k..433221k", ".33221k...3211kk", "..kkkk.....kkk..", "......554.......", "......432k......", ".......kk......."],
    "umbrite": ["......3.........", ".....35.....3...", "..3..352k..35...", ".35..342k..352k.", ".352.342k..342k.", ".342k232k.3232k.", ".232k12k.35212k.", "..12kkk..34212k.", "...kk....2321k..",
                "..........12k...", "....3......k....", "...35k.......3..", "...352k..3..352k", "...342k.352.342k", "...232k.342k232k", "....1k...12k.1k."],
    "draconite": ["................", "...4......4.....", "..453....45k....", "..3552k..352k...", ".24543k.2454k...", ".23432k.2343k.4.", "..222k...22k.45k", "...kk.....k.2453", ".....4......2342",
                  "....45k......22k", "...3552k......k.", "..24543k...4....", "..23432k..453k..", "...222k..2454k..", "....kk...2342k..", "..........22k..."],
    "resonite": ["..............3.", "..35.......3..5.", "..34.3....35..4k", "..34.4k...34k.4k", "..3444k...34..4k", "...24kk...34444k", "...24k.....224kk", "...23k......24k.", "....kk......23k.",
                 "...........k.kk.", "....3..3........", "....5..5k...3.3.", "....4..4k...4k4k", "....34443k..344k", ".....224kk...24k", "......23k....23k"],
}
GEMS = {"umbrite": ((214, 74, 206), None, VOID), "draconite": ((255, 118, 38), None, END), "resonite": ((74, 226, 150), None, DEEP),
        "jade": ((66, 184, 112), None, STONE), "opal": ((204, 222, 240), (250, 170, 220), STONE), "garnet": ((184, 34, 44), None, STONE)}


def ore(name, host, seed):
    gem, second, _ = GEMS[name]
    return draw(rock(host, seed, 4, 4, 0.6) if host is VOID else rock(host, seed, 8, 4), VEINS[name], tones(outline=tuple(int(v * 0.62) for v in host[0][:3]), main=gem, abcde=second or gem))


for _i, _n in enumerate(GEMS):
    ART[_n + "_ore"] = lambda n=_n, i=_i: ore(n, GEMS[n][2], 40 + i)
    if GEMS[_n][2] is STONE:
        ART[f"deepslate_{_n}_ore"] = lambda n=_n, i=_i: ore(n, DEEP, 50 + i)


def gem_block(c, cut, second=None):
    """Bloque de gema pulida: bisel ancho y talla distinta en cada una."""
    s, t = seven(c), seven(second or c)

    def at(x, y):
        a, b = x - 7.5, y - 7.5
        m = min(x, y, 15 - x, 15 - y)
        top = b < 0 and abs(b) >= abs(a) or a < 0 and abs(a) > abs(b)
        if m == 0: return s[2 if top else 1]
        if m == 1: return s[6 if top else 2]
        if m == 2: return s[5 if top else 3]
        if cut == "round":      # jade: disco pulido con agujero
            d = math.hypot(a, b)
            return s[2] if d < 1.6 else s[1] if d > 4.9 else s[5 if a + b < -2 else 4 if a + b < 3 else 3]
        if cut == "opal":       # irisado en diagonal
            return (t if (x + y * 2) % 7 < 2 else s)[5 if (x - y) % 5 == 0 else 4 if (x + y) % 3 else 6]
        if cut == "brilliant":  # granate: estrella de facetas
            k = int((math.atan2(b, a) + math.pi) / (math.pi / 4)) % 8
            return s[(4, 5, 6, 5, 4, 3, 2, 3)[k]] if max(abs(a), abs(b)) > 2 else s[6 if a + b < 0 else 5]
        if cut == "shards":     # umbrita: columnas de cristal
            k = (x + (y // 5) * 3) % 4
            return s[(6, 5, 3, 2)[k]] if y % 5 or k == 0 else s[2]
        if cut == "scales":     # draconita
            return s[int(("1431", "2542", "2553", "1220")[y % 4][(x + (2 if y // 4 % 2 else 0)) % 4]) + 1]
        d = max(abs(a), abs(b))     # resonita: ondas cuadradas
        return s[6 if int(d + 0.5) % 2 and top else 5 if int(d + 0.5) % 2 else 2]
    return paint(at)


for _n, _cut in (("jade", "round"), ("opal", "opal"), ("garnet", "brilliant"), ("umbrite", "shards"), ("draconite", "scales"), ("resonite", "waves")):
    ART[_n + "_block"] = lambda n=_n, k=_cut: gem_block(GEMS[n][0], k, GEMS[n][1])
ART["dragon_crystal_block"] = lambda: facets((112, 206, 246), 5, 215)
ART["glow_crystal"] = lambda: draw(facets((176, 112, 236), 8), ["", "...5", "..5W5", "...5", "", "", "", "...........5", "..........5W5", "...........5", "", "", "", "....5"], {"5": (250, 214, 255, 255), "W": WHITE})
ART["dragon_crystal_cluster"] = lambda: draw(blank(), [
    ".......4........", "......45c.......", "......45c.......", "......45c...4...", "......45cb.45...", "..4...45cb.45c..", "..45..45cb.4cb..", "..45c.44cb44cb..", "..44c.44cb44cb..", "...4cb44cb4cb.4.",
    "4..4cb43cb4cb45.", "45.33b43cb3bb4c.", ".43.3b33bb3b34b.", ".34333b3b33b33b.", "..33a33a3a33a3..", "...22a22a22a2..."], tones(main=(120, 220, 250), abcde=(136, 104, 236)))


# ------------------------------------------------------------------ cultivos: dos matas por textura (se cruzan en el modelo)
# 1-5 hojas, a-e fruto, s-w segundo color (tallo seco, flor); el fruto verde sale en la etapa 2
PLANTS = {
    "tomato": ["...45...", ".3454.3.", "35.4345.", ".4e34.4.", ".ddc.3..", ".cc434e.", "4534.ddc", "35.34cc.", ".3e3.45.", ".ddc343.", ".cc43.3.", "..343...", "...3....", "..23....", "...2...."],
    "onion": ["......5.", ".5..5.4.", ".45.4.4.", "..4.434.", "5.4.44..", "45.434..", ".4343.5.", ".34344..", "..3334..", "..2332..", "...dd...", "..eddc..", ".edcccb.", ".dcccbb.", "..bbba.."],
    "lettuce": ["...dee..", "..edded.", ".4eecde4", "45dcede5", "4dedcdd4", "3ecddce3", ".3dccd43", "34cbbc33", ".233332.", "..2112.."],
    "corn": ["...u....", "..tut.5.", "...u.45.", "5..4.4..", "45.4e34.", ".444ed3.", "..34dd3.", "...4dc3.", ".5.44c34", "45.44345", ".4344..4", "..434...", "...4.45.", "..3443..", "...4....", "...3...."],
    "garlic": [".5....5.", ".4.5.44.", ".45444..", "..4445..", "5.3443..", "45344.5.", ".3434.4.", "..34344.", "...334..", "...ed...", "..eddd..", ".eedcdc.", ".edcdcb.", "..cbbb.."],
    "chili": ["...55...", ".45445..", "45345.5.", ".343454.", "5e4434e.", "4d3454d4", ".d4e34c.", ".c3d4.b.", "..4c45..", ".5.b4.5.", "4e344e4.", ".d.34d..", ".c.3.c..", "...3.b..", "...2...."],
    "bell_pepper": ["...45...", ".45445..", "4534454.", ".4434345", "..4e34..", ".eddd4e.", ".edccddc", ".dccb4cb", "..bb344b", ".45344..", "4.e33.5.", ".eddc44.", ".dccb3..", "..bb3...", "...2...."],
    "cucumber": ["...u....", "..454.5.", ".4543445", "..43454.", "5.4u43.e", "454344.d", ".34e43.d", "..4d454c", ".45d34.c", ".3.c34.b", "..4c43..", ".45b345.", "..3.34..", "...33...", "...2...."],
    "eggplant": ["...45...", ".454455.", "4534454.", ".4u4344.", "..4345..", ".45434..", "..4e44e.", "4.edc4dc", "44dcc.dc", ".3dcb3cb", "..dcb.cb", "...b43..", "..343...", "...3....", "...2...."],
    "peanut": ["..45.45.", ".454454.", ".3445435", "45.u4.44", "4454.45.", ".34344..", "..4344..", "...43...", "..3434..", ".3.3..3.", ".ed..ed.", ".dcb.dcb", ".ed..ed.", "..cb.cb."],
    "strawberry": ["..45.5..", ".454454.", "4534345.", ".4u3444.", "4544.345", ".34.3.4.", ".3.e4.3.", "3.edde.3", "e.dcdc.e", "dd.cc.dd", "cc....cc"],
}
FRUIT = {"tomato": ((224, 48, 34), (70, 150, 52)), "onion": ((206, 142, 76), (96, 176, 84)), "lettuce": ((170, 222, 96), (78, 160, 60)), "corn": ((248, 206, 62), (98, 166, 58)),
         "garlic": ((236, 226, 226), (116, 170, 96)), "chili": ((222, 34, 24), (52, 134, 52)), "bell_pepper": ((250, 170, 30), (62, 140, 54)), "cucumber": ((92, 170, 58), (70, 146, 74)),
         "eggplant": ((112, 52, 142), (86, 142, 74)), "peanut": ((214, 170, 104), (92, 164, 66)), "strawberry": ((230, 44, 58), (62, 146, 58))}
FLOWER = {"corn": (214, 178, 96), "cucumber": (250, 214, 60), "eggplant": (190, 130, 230), "peanut": (250, 200, 40), "strawberry": (250, 246, 236)}
SPROUT = ["..5..5..", "..45.4..", "...434..", "....3..."]


def crop(name, stage):
    fruit, leaf = FRUIT[name]
    rows = PLANTS[name]
    if stage == 0:
        rows = SPROUT
    elif stage < 3:
        keep = max(5, round(len(rows) * (0.55 if stage == 1 else 0.82)))
        rows = [r if stage == 2 else (r.translate(str.maketrans("abcde", "12345")) if name == "lettuce" else "".join("." if c in "abcdestuvw" else c for c in r)) for r in rows[:keep]]
    young = tuple(int(a * 0.35 + b * 0.65) for a, b in zip(fruit, leaf))
    pal = tones(main=leaf, abcde=fruit if stage == 3 or name == "lettuce" else young, stuvw=FLOWER.get(name, leaf))
    img = draw(blank(), rows, pal, 0, 16 - len(rows))
    return draw(img, [r[::-1] for r in rows], pal, 8, 16 - len(rows) + (1 if stage and len(rows) > 9 else 0))


for _n in PLANTS:
    for _s in range(4):
        ART[f"{_n}_stage{_s}"] = lambda n=_n, s=_s: crop(n, s)

# ------------------------------------------------------------------ hierbas y flores: cada una con su silueta
HERBS = {
    "chamomile": ((112, 166, 72), (252, 250, 240), (250, 200, 50), ["....dd..........", "...dvud...dd....", "...dvud..dvud...", "....cc...dvud...", ".dd.4.....cc.dd.", "dvud4.dd..4.dvud", "dvud.dvud4..dvud", ".cc.4dvud4...cc.",
                                                       "..4.4.cc.4..4...", "..34434..434....", ".5..344.434..5..", ".45..43.43.544..", "..3444334444....", ".....34443......", "......333.......", "......22........"]),
    "aloe": ((92, 164, 116), (236, 120, 80), (240, 200, 120), [".......e........", ".......dd.......", "......edd.......", ".......dc.......", "..5....3....5...", "..45...3...54...", "...45..3..543...", ".5.445.3.5443..5", ".45.4435534435.4",
                                                      "..45344554345.43", "..3445445443443.", "...3445445443...", "...233444432....", "....2334332.....", ".....22222......", "................"]),
    "echinacea": ((84, 148, 72), (228, 106, 178), (190, 96, 40), ["......wvw.......", ".....vuuuv......", "...edduuudde....", "..edcdddddcde...", "..dc.dc4cd.cd...", "..c..c.4.c.wvw..", ".......4..euuue.", "....5..4.edddd.e", "...45..4.d.4c.d.",
                                                          "...44..4...4....", "....44.4..44.5..", ".....4444.4454..", "....5.344.444...", "....4434444.....", "......3443......", "......222......."]),
    "ginseng": ((72, 138, 60), (222, 40, 40), (222, 184, 124), [".......ed.......", "......eddc......", "......dccb......", "..55...4...55...", ".5445..4..5445..", ".4334544445433..", "..34.44444.43...", "...5445445445...", "..54434.4344544.",
                                                       "..433.443..334..", "......4.........", ".....vwv........", "....vwvuv.......", "....uv.vu.v.....", "...vu..vu..u....", "..u....t........"]),
    "healing_herb": ((66, 170, 84), (250, 96, 140), (255, 236, 160), ["......ed........", ".....dwwd..ed...", "..ed..dc..dwwd..", ".dwwd.4....dc...", "..dc..4.5..4....", "...4.54.45.4.5..", ".5.44.4444445...", ".454.54445.4454.", "..34454444543...",
                                                             "...3444454443...", ".5.4344444334.5.", ".4543344433.454.", "..3444344344443.", "...33.3443.33...", "......333.......", "......22........"]),
    "lavender": ((112, 150, 108), (160, 108, 224), (214, 180, 255), ["....d.....e.....", "...edc...edc....", ".d..dcb..dcb..e.", "edc.edc..edc.edc", "dcb.dcb..dcb.dcb", "edc..c.d..c..edc", "dcb.4.edc.4..dcb", ".c..4.dcb.4...c.", ".4..4.edc.4..4..",
                                                            "..4..4.c.4..4...", "..4..4.4.4.4....", "...4.4.4.4.4....", "...344444443....", "....3444443.....", ".....33433......", "......222......."]),
    "mandrake": ((60, 116, 58), (150, 84, 186), (170, 122, 78), ["......ed........", ".5...eddc...5...", ".45..dccb..54...", "..445.44.5443...", "5..4454454434..5", "455444444544454.", ".34444344443443.", "...3443344333...", "..54334433454...",
                                                        ".443.vwwv.344...", ".....vkwkv......", "....vwwwwu......", "...v.vkkv.u.....", "..u..uvvu..t....", "....uu..tu......", "....t....t......"]),
    "mint": ((76, 204, 122), (236, 224, 250), (180, 150, 230), [".......5........", ".....5445.......", "....454445...5..", "..5..3443..5445.", ".5445.44..454445", "45444544...3443.", ".34435445...44..", "...4454445.5445.", ".5445.34434544.4",
                                                       "4544454444544344", ".344344544.344..", "...445444544....", "..54443444445...", "...344.44.443...", "......344.......", "......22........"]),
    "void_bloom": ((56, 124, 118), (120, 226, 255), (244, 255, 255), ["......e.e.......", "..e..edwde..e...", "..ded.dvd.dede..", "...ddcdwdcdd....", "..eddwvwvwdde...", ".eddcvwwwvcdde..", "....dcvwvcd.....", "...dd.dcd.dd....", "..e...d4d...e...",
                                                              "......c4c.......", ".5.....4....5...", ".445...4..544...", "..3444.44443....", "....344443......", "......33........", "......22........"]),
}
for _n, (_l, _f, _g, _rows) in HERBS.items():
    ART[_n] = lambda l=_l, f=_f, g=_g, r=_rows: draw(blank(), r, dict(tones(main=l, abcde=f, stuvw=g), k=(40, 26, 20, 255)))
BUSH = [".....454........", "...454345.5.....", "..4534d454454...", ".45344ed4434 5..", ".34d5434454d44..", "4.ed4454344ed45.", "4534344e4534345.", "3443454d44344544", ".34544344d455434", "4544d434ed4443.4",
        ".434ed45434d4454", "..3443434344ed3.", ".5434444334343..", "..334343334433..", "....33.32.33....", "......2.22......"]


def bush(berry, leaf, stage):
    rows = [r.replace(" ", "4") for r in BUSH]
    if not stage:
        rows = [r[4:12] for r in BUSH[:4]] + [r[4:12] for r in BUSH[11:]]
    leafy = [r if stage == 2 else r.replace("e", "5").replace("d", "4").replace(" ", "4") for r in rows]
    return draw(blank(), leafy, tones(main=leaf, abcde=berry), 0 if stage else 4, 16 - len(leafy))


for _n, _c, _l in (("copper", (240, 124, 72), (74, 118, 54)), ("iron", (232, 226, 218), (58, 108, 88))):
    for _s, _t in enumerate(("_young", "", "_ripe")):
        ART[f"{_n}_berry_bush{_t}"] = lambda c=_c, l=_l, s=_s: bush(c, l, s)


# ------------------------------------------------------------------ maderas
def bark(kind, c, line, seed, glow=None):
    """Corteza: cada árbol con su relieve."""
    s, rng, n = seven(c), random.Random(seed), noise(seed, 2, 8)
    s[0] = s[1] = (*line, 255)
    cols = {"ridge": (1, 3, 5, 4, 2, 1, 4, 5, 3, 1, 3, 4, 5, 3, 2, 4), "smooth": (3, 4, 4, 5, 4, 4, 3, 4, 5, 5, 4, 3, 4, 4, 5, 4)}
    path = [7]
    for _ in range(15):
        path.append(max(4, min(11, path[-1] + rng.choice((-1, 0, 0, 1)))))
    knots = [(rng.randrange(16), rng.randrange(16)) for _ in range(6)]

    def at(x, y):
        if kind == "ridge":         # surcos hondos y verticales
            k = cols["ridge"][(x + (1 if noise_shift(y) else 0)) % 16]
        elif kind == "diamond":     # grietas en rombo
            a, b = (x * 2 + y) % 16, (x * 2 - y) % 16
            k = 1 if a < 2 or b < 2 else 5 if a < 4 or b in (2, 3) else 4
        elif kind == "fold":        # pliegues en horizontal
            k = (2, 4, 5, 4, 3, 4, 5, 3)[(y + round(1.4 * math.sin(x * math.pi / 8))) % 8]
        elif kind == "scale":
            k = int(("1431", "2542", "2543", "1220")[y % 4][(x + (2 if y // 4 % 2 else 0)) % 4])
        elif kind == "plate":       # placas que se levantan
            u = (y + (4 if x // 4 % 2 else 0)) % 8
            k = 1 if u == 7 or x % 4 == 3 and u != 3 else 5 if u == 0 or x % 4 == 0 else 4
        elif kind == "twist":       # tronco retorcido
            k = (1, 3, 5, 4, 3, 4, 2, 4)[(x + y // 2) % 8]
        else:                       # coral: liso con pólipos
            k = cols["smooth"][x]
            for a, b in knots:
                d = max(min(abs(x - a), 16 - abs(x - a)), min(abs(y - b), 16 - abs(y - b)))
                if d <= 1: k = 1 if d == 0 else 6
        if glow and kind == "ridge" and abs(x - path[y]) < 1: return glow
        if glow and kind == "scale" and k == 1 and (x // 4 + y // 4 * 3) % 5 == 0: return glow
        return s[max(1, min(6, k - (n(x, y) < 0.12) + (n(x, y) > 0.9)))]
    noise_shift = lambda y: 5 <= y < 11
    return paint(at)


def rings(edge, wood, dark, seed, glow=None):
    """Corte del tronco: corteza, anillos algo ovalados y una grieta."""
    e, s, d = seven(edge), grain(wood), grain(dark)

    def at(x, y):
        a, b = x - 7.5, y - 7.5
        r = (abs(a) ** 3 + abs(b * 1.04) ** 3) ** (1 / 3)
        if r > 7.2: return e[4 if (x + y) % 3 else 2]
        if r > 6.3: return d[3]
        if x == 9 + (y % 3 == 0) and y < 7 and seed % 2: return d[2]
        k = int(r + 0.4)
        return glow if glow and k == 0 else d[4] if k % 2 else s[5 if a + b < 0 else 4]
    return paint(at)


def stripped(c, dark, seed):
    s, d, n = grain(c), grain(dark), noise(seed, 2, 16)
    return paint(lambda x, y: d[3] if n(x, y) < 0.12 else d[4] if n(x, y) < 0.3 else s[5 if n(x, y) > 0.82 else 4])


LEAF = {  # hojas de cada árbol, de sombra (1) a luz (5)
    "needle": ["..5..", "4.5.4", ".454.", "3.4.3", ".343.", "..2.."], "strand": [".5", "54", "4.", "43", ".3", "32", "2."], "round": [".45.", "4554", "3443", ".32."],
    "maple": ["..5..", "5.5.5", ".454.", "45443", "..4..", "..2.."], "flame": ["..5.", ".55.", ".454", "4443", "343.", ".2.."], "fan": ["5.5.5", "45454", ".444.", "..3..", "..2.."],
    "oval": [".5.", "454", "443", "343", ".2."], "blossom": [".5.5.", "55455", ".4w4.", "55455", ".3.3."],
}


def foliage(kind, c, seed, flower=None, count=17):
    """Copa: hojas dibujadas una sobre otra que encajan por los bordes, con huecos."""
    rng, s, img = random.Random(seed), seven(c), blank()
    n = noise(seed, 4, 4)
    for y in range(16):
        for x in range(16):
            if n(x, y) > 0.2: img.putpixel((x, y), s[1 if n(x, y) < 0.62 else 2])
    leaf, bloom = ramp(c), ramp(flower) if flower else None
    for i in range(count):
        special = bloom and i >= count - 3
        rows = LEAF["blossom" if special else kind]
        x0, y0, dim = rng.randrange(16), rng.randrange(16), 1 if i < count // 2 else 0
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch != ".":
                    img.putpixel(((x0 + x) % 16, (y0 + y) % 16), (255, 236, 150, 255) if ch == "w" else (bloom if special else leaf)[max(0, int(ch) - 1 - dim)])
    return img


SAPLINGS = {
    "needle": [".......5........", "......454.......", "......444.......", ".....45443......", "....4544443.....", "......443.......", ".....45443......", "....4544443.....", "...344444432....", ".....45443......", "....4544443.....", "...454444433....",
               "..34433433443...", ".......s........", ".......t........", ".......s........"],
    "strand": ["......4554......", "....45544554....", "...4554554454...", "..454443444454..", "..44.4s34t44.4..", ".45..3.st..4.45.", ".4..44.st..43.4.", ".43.4..ts..4.43.", ".3..43.ts.43..3.", "..3.3..st..3.3..", "....2..st..2....", ".......st.......",
               ".......ts.......", ".......st.......", "......ssts......", "................"],
    "round": ["................", ".....4555.......", "....455544......", "...45544443.55..", "...44445443.4543", "....344433.44443", ".....333s...333.", "..55...st..ts...", ".45543.st.ts....", ".44443s.sts.....", "..333.sts.......", ".......st.......",
              ".......ts.......", ".......st.......", "......ssts......", "................"],
    "maple": ["......5..5......", "....5.4554.5....", "....4544544.....", "..5.44544543.5..", "..454444344454..", "...3444s44443...", ".5.44.3s43.44.5.", ".454443s3444543.", "...3443st4433...", "....33.ts.33....", ".......st.......", ".......st.......",
              ".......ts.......", ".......st.......", "......ssts......", "................"],
    "flame": [".......5........", "......45...5....", "...5..454.45....", "...45.4454454...", "...4544544443...", ".5..444344443.5.", ".45.34434433.45.", ".445.3s33s3.443.", "..343.st.ts433..", "...33s.sts.3....", "......sts.......", ".......st.......",
              ".......ts.......", ".......st.......", "......ssts......", "................"],
    "fan": ["....5...5..5....", ".5..45.45.45..5.", ".45.44.44.44.45.", "..44.444444.44..", "...44444444444..", ".5..344444443...", ".445.34s4433.45.", "..344.ss33.443..", "....33st.s33....", "......s.ts......", ".......st.......", ".......st.......",
            ".......ts.......", ".......st.......", "......ssts......", "................"],
}


def window(kind, a, b):
    """Hueco de la puerta visto desde su centro (a a la derecha, b hacia abajo)."""
    return {"twin": 1 < abs(a) < 4 and abs(b) < 4, "lattice": abs(a) < 4.6 and abs(b) < 4.6 and (abs(a) + abs(b)) % 3 > 0.9 and abs(a) + max(0, -b - 1) < 5, "porthole": a * a + b * b < 13 and abs(a) > 0.6,
            "petals": (abs(a) - 2.4) ** 2 + (abs(b) - 2.4) ** 2 < 3.4, "slit": abs(a) < 3.6 and abs(b) < 3.6 and (abs(b + abs(a) - 1) < 1.2), "bars": abs(b) < 4 and int(a + 8) % 3 == 1 and abs(a) < 5,
            "bubble": (a + 1.5) ** 2 + (b + 1) ** 2 < 5 or (a - 2) ** 2 + (b - 2) ** 2 < 2.6 or (a - 1.8) ** 2 + (b + 2.4) ** 2 < 1.5}[kind]


def door(c, metal, kind, half, seed):
    """Puerta con marco, tablas en vertical, ventana de su madera, bisagras y pomo."""
    s, m, n = grain(c), seven(metal), noise(seed, 2, 8)
    hole = lambda x, y: half == "top" and window(kind, x - 7.5, y - 7.5)

    def at(x, y):
        edge_y = y == 0 if half == "top" else y == 15
        if hole(x, y): return None
        if x in (0, 15) or edge_y: return s[2]
        if x == 1 or y == 1 and half == "top": return s[6]
        if x == 14 or y == 14 and half == "bottom": return s[3]
        if x < 4 and y in ((3, 4) if half == "top" else (11, 12)): return m[5 if y in (3, 11) else 2]        # bisagras
        if half == "bottom" and (x, y) in ((12, 1), (12, 2), (12, 3)): return m[(6, 5, 2)[y - 1]]
        if half == "top" and any(hole(x + i, y + j) for i, j in ((1, 0), (0, 1))): return s[1]
        if half == "top" and any(hole(x - i, y - j) for i, j in ((1, 0), (0, 1))): return s[6]
        if half == "bottom" and 3 <= x <= 12 and 5 <= y <= 11:       # cuarterón
            return s[2] if x == 3 or y == 5 else s[6] if x == 12 or y == 11 else s[3 if n(x, y) < 0.3 else 4]
        return s[2] if x in (5, 10) else s[5 if n(x, y) > 0.7 else 4]
    return paint(at)


def trapdoor(c, metal, kind, seed):
    s, m, n = grain(c), seven(metal), noise(seed, 8, 2)

    def at(x, y):
        a, b = x - 7.5, y - 7.5
        hole = window(kind, a, b) and max(abs(a), abs(b)) < 5
        if hole: return None
        d = max(abs(a), abs(b))
        if d > 7: return s[2]
        if d > 6: return s[6] if (a < 0 and abs(a) >= abs(b)) or (b < 0 and abs(b) > abs(a)) else s[3]
        if y in (2, 3) and x in (3, 4, 11, 12): return m[5 if y == 2 else 2]
        if any(window(kind, a + i, b + j) for i, j in ((1, 0), (0, 1))): return s[2]
        return s[2] if y in (5, 10) else s[5 if n(x, y) > 0.7 else 4]
    return paint(at)


# madera: corteza (relieve, color, surco), anillos claros y oscuros, tablas, copa (hoja, color, flor), ventana de la puerta, metal, brillo
IRON, GOLD = (120, 122, 132), (232, 186, 70)
WOODS = {
    "redwood": ("ridge", (122, 62, 42), (62, 30, 24), (206, 116, 76), (160, 78, 52), (178, 86, 54), "needle", (52, 108, 62), None, "twin", IRON, None),
    "willow": ("diamond", (104, 98, 72), (56, 54, 40), (206, 198, 140), (164, 154, 102), (190, 182, 126), "strand", (120, 168, 78), None, "lattice", IRON, None),
    "baobab": ("fold", (152, 116, 84), (98, 70, 50), (224, 178, 116), (184, 136, 82), (214, 160, 98), "round", (124, 160, 56), None, "porthole", IRON, None),
    "jacaranda": ("plate", (94, 80, 82), (50, 42, 46), (214, 170, 156), (180, 134, 124), (198, 148, 138), "oval", (138, 96, 206), (206, 160, 250), "petals", GOLD, None),
    "maple": ("ridge", (118, 86, 64), (62, 42, 32), (220, 162, 106), (182, 122, 76), (206, 138, 84), "maple", (216, 72, 32), None, None, IRON, None),
    "dragonwood": ("scale", (92, 34, 32), (44, 14, 16), (212, 100, 58), (156, 58, 36), (168, 62, 46), "flame", (216, 78, 32), (255, 190, 60), "slit", GOLD, (255, 150, 40, 255)),
    "sculkwood": ("ridge", (26, 58, 68), (10, 26, 34), (66, 158, 166), (34, 106, 116), (46, 104, 116), "strand", (24, 142, 154), (150, 255, 246), "bars", (90, 150, 170), (50, 230, 220, 255)),
    "coralwood": ("coral", (190, 104, 112), (128, 60, 72), (246, 178, 166), (218, 138, 128), (236, 146, 134), "fan", (64, 184, 174), (255, 128, 156), "bubble", (90, 180, 170), None),
    "void": ("twist", (66, 48, 86), (30, 20, 42), (140, 90, 182), (104, 60, 144), (116, 72, 150), "oval", (122, 48, 176), (190, 110, 240), None, IRON, None),
}
for _i, (_n, (_k, _b, _l, _r, _d, _p, _leaf, _lc, _fl, _win, _met, _glow)) in enumerate(WOODS.items()):
    ART[f"{_n}_log"] = lambda i=_i, k=_k, b=_b, l=_l, g=_glow: bark(k, b, l, 100 + i, g)
    ART[f"{_n}_log_top"] = lambda i=_i, b=_b, r=_r, d=_d, g=_glow: rings(b, r, d, i, g)
    ART[f"{_n}_planks"] = lambda i=_i, p=_p, g=_glow, n=_n: boards(p, 120 + i, g, 1 if n == "coralwood" else 0)
    ART[f"{_n}_leaves"] = lambda i=_i, k=_leaf, c=_lc, f=_fl: foliage(k, c, 140 + i, f, 26 if k in ("strand", "needle", "oval", "round") else 19)
    ART[f"{_n}_sapling"] = lambda k=_leaf, c=_lc, f=_fl, b=_b: draw(blank(), SAPLINGS["round" if k == "oval" else k], dict(tones(main=f if f and k == "oval" else c), s=(*seven(b)[3],), t=(*seven(b)[5],)))
    if _win:
        ART[f"stripped_{_n}_log"] = lambda i=_i, r=_r, d=_d: stripped(r, d, 160 + i)
        ART[f"stripped_{_n}_log_top"] = lambda i=_i, r=_r, d=_d, g=_glow: rings(d, r, d, i, g)
        ART[f"{_n}_trapdoor"] = lambda i=_i, p=_p, m=_met, w=_win: trapdoor(p, m, w, 180 + i)
        for _h in ("top", "bottom"):
            ART[f"{_n}_door_{_h}"] = lambda i=_i, p=_p, m=_met, w=_win, h=_h: door(p, m, w, h, 190 + i)


# ------------------------------------------------------------------ portales: 32 fotogramas que encajan por los cuatro lados
def portal(dark, mid, light, kind, frames=32):
    sheet, s = Image.new("RGBA", (16, 16 * frames)), [(*c, 255) for c in (dark, mid, light)]
    tone = [tuple(int(a + (b - a) * k) for a, b in zip(s[i], s[i + 1])) for i in (0, 1) for k in (0, 0.33, 0.66)] + [s[2], (255, 255, 255, 255)]
    rng = random.Random(kind)
    motes = [(rng.randrange(16), rng.randrange(16), rng.randrange(frames), rng.choice((1, 2))) for _ in range(7)]
    w = math.pi / 8
    for f in range(frames):
        t = f / frames * 2 * math.pi
        for y in range(16):
            for x in range(16):
                if kind == "rise":      # llamas que suben
                    v = math.sin(w * (x + 2.2 * math.sin(w * y + t)) * 2) * 0.55 + math.sin(w * y + t * 2 + 1.5 * math.sin(w * x)) * 0.6
                elif kind == "ring":    # pulsos
                    v = math.sin(1.9 * (math.sin(w * x) + math.sin(w * y)) - t * 2) + 0.35 * math.sin(w * (x * 2 - y) + t)
                elif kind == "drift":   # nubes que pasan
                    v = math.sin(w * x - t + 1.3 * math.sin(w * y)) * 0.6 + math.sin(w * (x + y * 2) - t) * 0.5
                elif kind == "caustic":  # reflejos en el agua
                    v = 1.1 - 2.4 * abs(math.sin(w / 1 * (x + 1.8 * math.sin(w * y + t))) * math.cos(w * (y + 1.8 * math.sin(w * x - t)))) ** 0.6
                else:                   # remolino
                    v = math.sin(w * (x + 3 * math.sin(w * y - t)) + 2 * math.cos(w * y * 1 + 2 * math.sin(w * x + t)) - t)
                k = max(0, min(5, int((v + 1.05) / 2.1 * 6)))
                sheet.putpixel((x, f * 16 + y), tone[k][:3] + (176 + k * 12,))
        for x, y, start, speed in motes:        # motas que nacen, brillan y se apagan
            life = (f - start) % frames
            if life < 12:
                sheet.putpixel((x, f * 16 + (y - life * speed // 3) % 16), (tone[7] if 3 < life < 8 else tone[6])[:3] + (240,))
    return sheet


for _n, _a in {"dragon": ((46, 6, 78), (150, 34, 190), (255, 130, 220), "rise"), "void": ((8, 12, 44), (24, 96, 130), (110, 246, 232), "swirl"), "sculk": ((2, 14, 22), (8, 82, 96), (50, 236, 220), "ring"),
               "sky": ((86, 142, 220), (166, 206, 246), (250, 252, 255), "drift"), "sea": ((8, 56, 92), (24, 134, 156), (140, 255, 226), "caustic"),
               "dusk": ((48, 22, 78), (150, 70, 110), (255, 184, 96), "drift")}.items():
    ART[_n + "_portal"] = lambda a=_a: portal(*a)


# ------------------------------------------------------------------ terreno
def turf_side(soil, grass):
    """Tierra con el césped colgando."""
    hang = (4, 3, 5, 4, 3, 3, 6, 4, 3, 5, 4, 3, 4, 6, 3, 4)
    return paint(lambda x, y: grass[1] if y == hang[x] - 1 else grass[4 if (x * 5 + y * 3) % 7 == 0 else 3 if y < 2 else 2] if y < hang[x] else None, soil)


SOIL = [(42, 28, 42, 255), (54, 37, 52, 255), (66, 46, 62, 255), (78, 56, 73, 255), (98, 74, 92, 255)]
TURF = ramp((116, 62, 180), (0.5, 0.7, 0.88, 1.05, 1.3))
ART.update({
    "void_stone": lambda: rock(VOID, 2, 4, 4, 0.6), "void_stone_bricks": lambda: bricks((72, 56, 98), 3), "void_soil": lambda: rock(SOIL, 4, 2, 2),
    "void_grass_top": lambda: rock(TURF, 5, 2, 2, 0.8), "void_grass_side": lambda: turf_side(rock(SOIL, 4, 2, 2), TURF),
    "dragon_ash": lambda: draw(rock(ramp((116, 106, 108), (0.7, 0.84, 0.94, 1.03, 1.16)), 6, 4, 2), ["", "..a", ".dec", "..c", "", "..........a", ".........cedc", "..........da", "", "", "....a", "...cec......a", "....c......ce", "............a"],
                               tones(abcde=(240, 120, 44))),
    "draconic_obsidian": lambda: cracked((26, 16, 42), 7, (176, 70, 244)), "sculk_obsidian": lambda: cracked((12, 26, 36), 19, (44, 226, 212)),
    "cloud": lambda: rock([(206, 218, 238, 255), (222, 232, 246, 255), (236, 242, 251, 255), (246, 249, 254, 255), WHITE], 9, 8, 4, 0.05),
    "thin_ice": lambda: draw(paint(lambda x, y: (176, 214, 246, 150) if (x + y) % 9 > 1 else (208, 234, 252, 165)), [".....w", "....w.......w", "...ww......w", "..w..w....w", "......w..w", ".......ww......w", "........w.....w", ".......w.w...w",
                             "......w...www", "w....w......w", ".w..w........w", "..ww..........w", "..w", ".w", "w"], {"w": (246, 252, 255, 215)}),
    "coconut": lambda: paint(lambda x, y: ramp((124, 82, 48))[(3, 2, 1, 3, 4, 2, 3, 1)[(x + (y // 5) * 3 + (y % 5 == 0)) % 8]] if (x, y) not in ((5, 3), (9, 3), (7, 6)) else (44, 26, 18, 255)),
    "seashell": lambda: paint(lambda x, y: ramp((240, 190, 176))[max(0, min(4, (4, 3, 1, 3)[int((math.atan2(15.5 - y, x - 7.5)) * 7) % 4] - (1 if int(math.hypot(x - 7.5, 16 - y)) % 5 == 0 else 0)))]),
})


def cracked(c, seed, glow):
    """Obsidiana en lascas con las grietas encendidas."""
    base, s, g = tiles(tuple(min(255, int(v * 1.5)) for v in c), seed), seven(c), ramp(glow)
    n, dark = noise(seed, 4, 4), base.getpixel
    crack = seven(tuple(min(255, int(v * 1.5)) for v in c))[1]
    return paint(lambda x, y: g[3 if n(x, y) > 0.93 else 2 if n(x, y) > 0.8 else 1 if n(x, y) > 0.68 else 0][:3] if dark((x, y)) == crack and n(x, y) > 0.52 else None, base)


for _n, _c, _g in (("fire", (170, 44, 26), (255, 170, 40, 255)), ("ice", (110, 178, 226), (236, 252, 255, 255)), ("lightning", (92, 70, 168), (255, 236, 110, 255))):
    ART[_n + "_dragon_egg"] = lambda c=_c, g=_g: scales(c, 12, g)

# ------------------------------------------------------------------ muebles y bloques de uso
OAK, DARK = (172, 128, 74), (106, 70, 40)
CLOTH = tones(main=(170, 40, 56), abcde=(236, 186, 74))
COUNTER = {     # dibujo del frente y de la tapa: k hueco, 1-5 color del oficio, a-e segundo
    "shop_counter": ((60, 170, 96), (240, 196, 70), ["", "", "", "..kkkkkkkkkkkk..", "..k..........k..", "..k...ded....k..", "..k..dcebc...k..", "..k..ec......k..", "..k..dedd....k..", "..k....ecd...k..", "..k..dcecb...k..", "..k...cbc....k..", "..kkkkkkkkkkkk.."],
                     ["", ".5555555555554..", ".5444444444443..", ".54..dd....443..", ".54.dedc.dd.43..", ".54.dccbdedc43..", ".54..bb.dccb43..", ".544.....bb443..", ".54.dd.444..43..", ".54dedc4444.43..", ".54dccb.44.443..", ".544bb44444443..",
                      ".5444444444443..", ".3333333333332.."]),
    "cobbler_bench": ((150, 84, 44), (196, 200, 210), ["", "", "", "...kkkkkkkkkk...", "...k........k...", "...k.45.....k...", "...k.44.....k...", "...k.444....k...", "...k.44444..k...", "...k.344443.k...", "...k.k1111k.k...", "...k........k...", "...kkkkkkkkkk..."],
                      ["", "..e.......55....", "..d......5444...", "..d......4443...", ".cdc.....443....", ".b.b....4443....", ".......4443.....", "..45...443......", ".4443...3..e....", ".34433.....d....", "..3443...dddd...", "...33....cccc...", ".........b..b..."]),
    "tailor_table": ((196, 48, 84), (240, 214, 130), ["", "", "", ".55.55.44.44.33.", ".44.44.33.33.22.", ".44.44.33.33.22.", ".33.33.22.22.11.", "kkkkkkkkkkkkkkkk", "", ".ee.dd.cc.dd.ee.", ".dd.cc.bb.cc.dd.", ".dd.cc.bb.cc.dd.", "kkkkkkkkkkkkkkkk"],
                     ["", "..555555555.....", "..5444444443....", "..5443444443.d..", "..5434344443.e..", "..5443444443.d..", "..5444444443....", "..5444434443.ed.", "..5444343443.dc.", "..5444434443.ed.", "..5444444443....", "...333333333....", "..d.d.....kk....",
                      "...e...kkk..kk..", "..d.d....kk....."]),
    "tavern_counter": ((206, 146, 50), (240, 234, 220), ["", "", "", "..kkkk.kk.kkkk..", "..k33k.kk.k33k..", ".k3443kkkk3443k.", ".k4554kkkk4554k.", ".k4554kkkk4554k.", ".k3443kkkk3443k.", "..k33k.kk.k33k..", "..kkkk.kk.kkkk..", "", "kkkkkkkkkkkkkkkk"],
                       ["", "...eed..........", "..eeddd...eed...", "..ed44dcc.eddd..", "..d4544.c.d44dcc", "..d5444.c.d45d.c", "..c4443cc.d44d.c", "..cc33c...c43dcc", "...ccc....ccc...", "................", "....k......kk...", "..kk....kk......", "................"]),
}


def counter(name, top):
    main, extra, front, lid = COUNTER[name]
    pal = dict(tones(main=main, abcde=extra), k=seven(DARK)[1])
    if top:
        return draw(bevel(boards(OAK, 21), 0, 0, 15, 15, seven(DARK)), lid, pal, 0, 1)
    img = boards(OAK, 22)
    for y, k in ((0, 5), (1, 4), (2, 1), (14, 4), (15, 2)):
        for x in range(16): img.putpixel((x, y), seven(DARK)[k])
    return draw(img, front, pal)


for _n in COUNTER:
    ART[_n + "_side"] = lambda n=_n: counter(n, False)
    ART[_n + "_top"] = lambda n=_n: counter(n, True)


def drawer(rows, metal=None):
    """Mueble de cajones: marco, frentes con bisel y tirador."""
    d, s, img = seven(DARK), seven(OAK), bevel(boards(OAK, 23), 0, 0, 15, 15, seven(DARK))
    edges = [1] + [1 + round(14 * i / rows) for i in range(1, rows + 1)]
    for a, b in zip(edges, edges[1:]):
        bevel(img, 1, a, 14, b - 1, s)
        if rows == 1: bevel(img, 3, 3, 12, 12, s, True)
        y = (a + b) // 2 - (rows == 1 and 0)
        for x in range(6, 10):
            img.putpixel((x, y - 1), seven(metal or IRON)[6 if x == 6 else 5]); img.putpixel((x, y), d[1])
        if metal:
            for x in (2, 13): img.putpixel((x, y - 1), seven(metal)[5]); img.putpixel((x, y), seven(metal)[2])
    return img


ART.update({
    "drawer_side": lambda: bevel(bevel(boards(OAK, 23), 0, 0, 15, 15, seven(DARK)), 2, 2, 13, 13, seven(OAK), True), "drawer_top": lambda: bevel(boards(OAK, 24), 0, 0, 15, 15, seven(DARK)),
    "oak_drawer_front": lambda: drawer(1), "compacting_drawer_2_front": lambda: drawer(2, (206, 170, 90)), "compacting_drawer_3_front": lambda: drawer(3, (120, 210, 220)),
    "drawer_controller": lambda: draw(casing(OAK, 5, (96, 94, 108)), FRONTS["drawer_controller"], dict(tones(main=(176, 112, 250), abcde=(200, 156, 90)), k=(24, 18, 34, 255))),
    "home_stone_side": lambda: draw(border(bricks((134, 132, 136), 25), seven((150, 146, 142)), False), ["", "", ".......dd.......", "......dccb......", ".....dcccbb.....", "....dcccccbb....", "...dcccccccbb...", "..dcccccccccbb..", "...3444444443...",
                              "...4WW4224WW3...", "...4WW2112WW3...", "...4442112443...", "...3442w12443...", "...3332112333..."], dict(tones(main=(196, 150, 96), abcde=(184, 70, 48)), W=(255, 220, 110, 255), w=GOLD + (255,))),
    "home_stone_top": lambda: seal((134, 132, 136), (170, 120, 70), (255, 206, 96), 26, rays=4),
    "wishing_well_side": lambda: bricks((136, 136, 142), 27, moss=MOSS),
    "wishing_well_top": lambda: draw(paint(lambda x, y: None if max(abs(x - 7.5), abs(y - 7.5)) > 5 else ramp((52, 120, 214))[1 if y < 4 or x < 4 else 2 + ((x + 2 * y) % 6 == 0)], bevel(bevel(bricks((136, 136, 142), 27), 2, 2, 13, 13, seven((120, 120, 126)), True), 0, 0, 15, 15, seven((150, 150, 156)))),
                                     ["", "", "", "", "......44........", ".....4..4.......", "......44..de....", "..........cb....", "....de..........", "....cb...44.....", "........4..4....", ".........44....."], tones(main=(120, 190, 250), abcde=(244, 200, 70))),
    "waystone_side": lambda: draw(border(rock(STONE, 28, 4, 8), seven((120, 122, 134)), False), ["", "", ".......4........", "......454.......", ".....45.54......", "......454.......", ".......4........", "....4..4..4.....", "....54.4.45.....", ".....45454......",
                            "......454.......", ".......4........", ".....4.4.4......", ".......4........"], dict(tones(main=(84, 220, 246)))),
    "waystone_top": lambda: seal((118, 120, 130), (150, 152, 164), (96, 230, 250), 29, "rock"),
    "runic_enchanter_side": lambda: draw(border(bricks((56, 36, 88), 30), seven((196, 150, 60)), False), ["", "", "", "kkkkkkkkkkkkkkkk", "", "..4....4....4...", ".4.4..444..4.4..", "..4....4....44..", ".4.4..4.4..4....", "..4...4.4...44..", "", "kkkkkkkkkkkkkkkk"],
                                          dict(tones(main=(196, 124, 255)), k=(196, 150, 60, 255))),
    "runic_enchanter_top": lambda: seal((62, 40, 96), (206, 160, 66), (200, 130, 255), 31, rays=10), "runic_enchanter_bottom": lambda: border(bricks((40, 28, 60), 32), seven((90, 66, 120))),
    "totem_altar_side": lambda: draw(boards(DARK, 33), ["..kkkkkkkkkkkk..", "..k4555555543k..", "..k4kk4554kk3k..", "..kkeek44keekk..", "..k4kk4334kk3k..", "..k44443344443..", "..k4WkWkWkWk3k..", "..k3kWkWkWkW3k..", "..k3333333332k..", "bdddddddddddddda".replace("a", "b"), "bcccccccccccccbb",
                                                        "..k4555555543k..", "..k4kk4554kk3k..", "..k44443344443..", "..k4kkkkkkkk3k..", "..kkkkkkkkkkkk.."], dict(tones(main=(70, 158, 92), abcde=(240, 196, 70)), k=(40, 24, 18, 255), W=(244, 236, 214, 255))),
    "totem_altar_top": lambda: seal(DARK, (232, 186, 70), (80, 220, 120), 34), "totem_altar_bottom": lambda: bevel(boards(DARK, 35), 0, 0, 15, 15, seven(DARK)),
    "upgrade_forge_side": lambda: draw(casing((200, 120, 60), 36, (84, 84, 94)), ["", "", "...dddddddddd...", "..dkkkkkkkkkkb..", "..dkkk1kk1kkkb..", "..dkk23k32kkkb..", "..dk1343431kkb..", "..dk2454542kkb..", "..dk3555553kkb..", "..dcbbbbbbbbbb..", "", "...nnn....nnn...",
                                 "...nmm.nn.nmm...", "...mm..mm..mm..."], dict(tones(main=FIRE, abcde=(200, 120, 60)), k=(24, 18, 24, 255), n=seven((130, 130, 144))[5], m=seven((130, 130, 144))[2])),
    "upgrade_forge_top": lambda: draw(casing((200, 120, 60), 37, (84, 84, 94)), ["", "", "", "..55555555555...", ".5444444444443..", ".344444444443...", "..3333444433....", ".....3443.......", ".....3443...d...", "....344443.ded..", "...34444443.d...", "...33333333.b...",
                                "............b..."], tones(main=(176, 180, 196), abcde=(110, 226, 255))),
    "firefly_jar": lambda: draw(paint(lambda x, y: (214, 240, 240, 230) if x in (0, 15) or y in (0, 15) else (246, 255, 255, 190) if x == 2 and 2 < y < 10 else (150, 196, 200, 70)), ["", "", "", "....e.....d.....", "...ewe...dwd....", "....e.....d.....", "", "......d.....e...",
                              ".....dwd...ewe..", "......d.....e...", "...e............", "..ewe....d......", "...e....dwd.....", ".........d......"], {"e": (250, 240, 90, 200), "d": (190, 240, 90, 200), "w": (255, 255, 214, 255)}),
    "dungeon_lock": lambda: draw(blank(), ["2222222222222222", "2k5kk5kk5k5kk5kk", "2k4kk4kk4k4kk4kk", "2k4kk4dddd4kk4kk", "444444d44d444444", "2222edddddde2222", "2k4kedkkkkdck4kk", "2k4kedkWWkdck4kk", "2k4kedkkkkdck4kk", "2k4kedd22ddck4kk", "4444eddkkddc4444", "2222ccccccccc222",
                               "2k4kk4kk4k4kk4kk", "2k4kk4kk4k4kk4kk", "2k3kk3kk3k3kk3kk", "2222222222222222"], dict(tones(main=(122, 124, 138), abcde=(232, 180, 60)), k=(26, 24, 32, 255), W=(230, 60, 50, 255))),
    "dungeon_exit": lambda: paint(lambda x, y: ramp((150, 84, 226), (0.35, 0.55, 0.8, 1.05, 1.4))[max(0, min(4, int(2.4 + 2.2 * math.sin(math.hypot(x - 7.5, y - 7.5) * 1.1 - 2 * math.atan2(y - 7.5, x - 7.5)))))]),
})


def core_models():
    """Los núcleos llevan pináculos en las esquinas y la gema en relieve (`boss_core`)."""
    box = lambda a, b, tex, uv=None, up=None, **k: dict({"from": a, "to": b, "faces": {f: {"uv": (up if f == "up" else uv) or [0, 0, 16, 16], "texture": "#top" if f == "up" else tex}
                                                                        for f in ("north", "south", "east", "west", "up")}}, **k)
    cube = {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: {"texture": {"up": "#top", "down": "#bottom"}.get(f, "#side"), "cullface": f} for f in ("north", "south", "east", "west", "up", "down")}}
    horns = [box([x, 16, z], [x + 3, 20, z + 3], "#side", [0, 0, 3, 4], [0, 0, 3, 3]) for x in (0, 13) for z in (0, 13)]
    tips = [box([x + 0.75, 20, z + 0.75], [x + 2.25, 23, z + 2.25], "#side", [1, 0, 2, 2], [1, 1, 2, 2]) for x in (0, 13) for z in (0, 13)]
    gem = box([6, 16, 6], [10, 18.5, 10], "#top", [6, 6, 10, 9], [6, 6, 10, 10], rotation={"origin": [8, 16, 8], "axis": "y", "angle": 45}, shade=False)
    w("models/block/boss_core.json", {"parent": "minecraft:block/block", "textures": {"particle": "#side"}, "elements": [cube, *horns, *tips, gem]}, A)
    for name in CORES:
        w(f"models/block/{name}.json", {"parent": "mimod:block/boss_core", "textures": {"top": f"mimod:block/{name}_top", "side": f"mimod:block/{name}_side", "bottom": f"mimod:block/{name}_side"}}, A)
    for name in list(DUSK)[:4]:
        for used in ("", "_used"):
            w(f"models/block/{name}_altar{used}.json", {"parent": "mimod:block/boss_core", "textures": {"top": f"mimod:block/{name}_altar_top{used}", "side": "mimod:block/dusk_altar_side",
                                                                                                    "bottom": "minecraft:block/mossy_stone_bricks"}}, A)


def generate(names=()):
    core_models()
    for name in ("dragon", "void", "sculk", "sky", "sea", "dusk"):
        w(f"textures/block/{name}_portal.png.mcmeta", {"animation": {"frametime": 2, "interpolate": True}}, A)
    for name, fn in ART.items():
        if not names or any(name == n or name.startswith(n + "_") for n in names):
            save("block/" + name, fn())


if __name__ == "__main__":
    generate(sys.argv[1:])
