"""
Armas y herramientas dibujadas por piezas (lo llama gen_textures.py): lanzas y guadañas a 64×64, el resto a 32×32.

Cada píxel se mide en diagonal: `p` avanza del pomo (abajo a la izquierda) a la punta y `q` cruza el arma (negativo = lado con luz).
Una pieza es una condición sobre (p, q) y un tono 0..6 sobre la rampa de su material; al final se oscurece el contorno.
Material nuevo = una línea en THEMES; forma de hoja nueva = una función en BLADES.
"""
import math

from PIL import Image

from gen_textures import _hash, mix, out


def ramp7(c):
    """Siete tonos con cambio de matiz: sombras frías y luces cálidas."""
    dark, light = (22, 10, 46), (255, 252, 232)
    return [tuple(int(v) for v in mix(c, dark, k)[:3]) for k in (0.84, 0.62, 0.38, 0.17)] + [tuple(c)] + [tuple(int(v) for v in mix(c, light, k)[:3]) for k in (0.38, 0.8)]


# material: metal de la hoja, cómo brilla (steel, crystal, opal), madera o hueso del mango, cuero de la empuñadura, herrajes, gema, veta que brilla y forma de la hoja
def theme(metal, finish, wood, wrap, trim, gem=None, vein=None, blade="leaf"):
    return {"metal": ramp7(metal), "finish": finish, "wood": ramp7(wood), "wrap": ramp7(wrap), "trim": ramp7(trim), "gem": gem and ramp7(gem), "vein": vein, "blade": blade}


OAK, GOLD, IRON = (134, 92, 52), (226, 172, 56), (128, 130, 142)
THEMES = {
    "wooden": theme((168, 124, 72), "wood", OAK, (96, 64, 42), (112, 78, 46)),
    "stone": theme((132, 132, 136), "stone", OAK, (110, 74, 46), (96, 96, 102)),
    "iron": theme((196, 200, 210), "steel", OAK, (124, 62, 44), (120, 124, 138), blade="leaf"),
    "golden": theme((244, 196, 62), "steel", (112, 58, 38), (160, 34, 44), (250, 214, 110), (226, 50, 60), blade="wing"),
    "diamond": theme((86, 222, 214), "crystal", (70, 84, 112), (40, 62, 104), (206, 226, 236), (240, 255, 255), blade="shard"),
    "netherite": theme((92, 82, 92), "steel", (62, 44, 42), (106, 32, 30), (206, 156, 62), (255, 122, 44), blade="barb"),
    "void": theme((150, 88, 226), "crystal", (62, 40, 88), (40, 28, 62), (84, 214, 236), (170, 250, 255), (120, 240, 255), blade="shard"),
    "wither": theme((62, 60, 72), "steel", (44, 34, 38), (84, 20, 26), (196, 190, 176), (240, 40, 40), (226, 60, 50), blade="barb"),
    "dragon": theme((206, 38, 42), "steel", (222, 208, 174), (74, 26, 40), GOLD, (214, 90, 255), (255, 190, 70), blade="flame"),
    "warden": theme((22, 74, 86), "stone", (18, 38, 48), (24, 56, 66), (212, 218, 200), (60, 250, 236), (60, 240, 226), blade="fork"),
    "umbrite": theme((142, 84, 214), "steel", (54, 38, 72), (84, 44, 128), (176, 178, 198), (232, 186, 255), (226, 170, 255), blade="moon"),
    "draconite": theme((206, 58, 34), "steel", (84, 40, 32), (56, 24, 26), GOLD, (255, 214, 90), (255, 206, 80), blade="flame"),
    "resonite": theme((34, 138, 150), "steel", (24, 50, 62), (18, 84, 96), (206, 214, 200), (120, 255, 240), (110, 255, 238), blade="fork"),
    "leviathan": theme((36, 128, 154), "steel", (206, 190, 160), (24, 72, 92), (232, 216, 184), (250, 238, 246), (130, 250, 232), blade="tide"),
    "jade": theme((60, 180, 110), "crystal", (84, 40, 36), (150, 30, 40), GOLD, (190, 250, 210), blade="glaive"),
    "opal": theme((206, 218, 238), "opal", (226, 220, 232), (110, 100, 160), (222, 190, 120), (255, 170, 226), blade="lance"),
    "garnet": theme((170, 30, 42), "crystal", (58, 46, 52), (88, 24, 32), (192, 196, 208), (255, 110, 90), blade="axe"),
}
OPAL = [ramp7(c) for c in ((255, 176, 220), (176, 214, 255), (206, 250, 226), (236, 214, 255), (255, 232, 196))]


class Art:
    def __init__(self, n):
        self.n, self.px = n, {}

    def put(self, inside, tone, ramp, solid=False):
        """Pinta una pieza; `tone(p, q, d)` recibe también la distancia al borde. Lo que queda justo debajo se ensombrece."""
        n = self.n
        mask = {(x, y): (x + n - 1 - y, x - n + 1 + y) for y in range(n) for x in range(n) if inside(x + n - 1 - y, x - n + 1 + y)}
        near = lambda x, y: ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1))
        edge, depth, left = 0, {}, set(mask)
        while left:
            rim = {c for c in left if any(o not in left for o in near(*c))}
            depth.update(dict.fromkeys(rim, edge))
            left -= rim
            edge += 1
        for c in {o for c in mask for o in near(*c)} - set(mask):
            if c in self.px and not self.px[c][2]:
                self.px[c][1] -= 1
        for c, (p, q) in mask.items():
            t = tone(p, q, depth[c])
            if t is not None:
                self.px[c] = [ramp(p, q) if callable(ramp) else ramp, t, solid]
        return self

    def glow(self, inside, color, only_on=True):
        """Luz: color exacto, sin contorno."""
        n = self.n
        for y in range(n):
            for x in range(n):
                p, q = x + n - 1 - y, x - n + 1 + y
                k = inside(p, q)
                if k and (not only_on or (x, y) in self.px):
                    self.px[x, y] = [[tuple(int(v) for v in mix(color, (255, 255, 255), 0.6)[:3]) if k > 1 else tuple(color)] * 7, 3, True]
        return self

    def image(self):
        img = Image.new("RGBA", (self.n, self.n), (0, 0, 0, 0))
        for (x, y), (shades, t, solid) in self.px.items():
            rim = not solid and any(o not in self.px for o in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)))
            img.putpixel((x, y), (*shades[0 if rim else max(0 if solid else 1, min(6, int(t)))], 255))
        return img


# ------------------------------------------------------------------------------------------- superficies

def surface(th, seed=1, curve=lambda p: 0):
    """Tono de una hoja: bisel con luz arriba y sombra abajo, nervio brillante y acabado del material."""
    finish = th["finish"]

    def tone(p, q, d):
        side = round(q - curve(p))
        if finish == "crystal":     # facetas: cada una con su luz, y las aristas claras
            a, b = (p + 2 * side) // 9, (p - 2 * side) // 9
            if (p + 2 * side) % 9 == 0 and side < 0 or side == 0:
                return 6
            return 2 + int(3.4 * _hash(a, b, seed)) + (1 if side < 0 else 0)
        if finish in ("stone", "wood"):
            grain = _hash(p // 3, (side + 40) // 2, seed) if finish == "stone" else _hash(p // 6, side, seed)
            return (4 if side <= 0 else 2) + (1 if grain > 0.72 else -1 if grain < 0.22 else 0)
        if d == 1 and side < 0:
            return 6
        if abs(side) < 1:
            return 6 if (p + seed) % 11 else 5
        glint = _hash((p - side) // 5, 3, seed) > 0.74
        return (5 if glint else 4) if side < 0 else (3 if d == 1 or glint else 2)
    return tone


def metal(th):
    return (lambda p, q: OPAL[(p // 4 + q // 5) % 5]) if th["finish"] == "opal" else th["metal"]


round_ = lambda w: (lambda p, q, d: 5 - (q + w) * 4.2 / (2 * w + 0.01))      # cilindro con la luz a un lado
band = lambda a, b, w: (lambda p, q: a <= p <= b and abs(q) <= w)
disc = lambda cp, cq, r: (lambda p, q: (p - cp) ** 2 + (q - cq) ** 2 <= r * r)
both = lambda f: (lambda p, q: f(p, q) or f(p, -q))


def lerp(points):
    """Función a trozos: [(p, valor)…]; fuera de rango, -99."""
    def at(p):
        for (a, u), (b, v) in zip(points, points[1:]):
            if a <= p <= b:
                return u + (v - u) * (p - a) / max(1e-6, b - a)
        return -99
    return at


def poly(*pts):
    """Polígono en (p, q)."""
    def inside(p, q):
        hit = False
        for (a, b), (c, d) in zip(pts, pts[1:] + pts[:1]):
            if (b > q) != (d > q) and p < (c - a) * (q - b) / (d - b) + a:
                hit = not hit
        return hit
    return inside


def gem(art, th, p, q, r):
    """Gema engastada: aro de metal y piedra con destello."""
    art.put(disc(p, q, r + 1.6), lambda a, b, d: 5 if b - q < 0 else 2, th["trim"])
    art.put(disc(p, q, r), lambda a, b, d: 6 if (a - p) + 1.6 * (q - b) > r * 0.9 else 4 if b <= q else 2, th["gem"] or th["trim"], True)


def shaft(art, th, a, b, w, wrap=None, rings=(), butt=True):
    """Mango torneado con veta, empuñadura encordada, anillos y contera."""
    art.put(band(a, b, w), lambda p, q, d: round_(w)(p, q, d) + (0.9 if _hash(p // 5, q, 7) > 0.7 else -0.9 if _hash(p // 7, q, 8) < 0.2 else 0), th["wood"])
    if wrap:
        art.put(band(*wrap, w + 1), lambda p, q, d: round_(w + 1)(p, q, d) - (1.7 if (p - q // 2) % 5 < 2 else -0.3), th["wrap"])
    for r in rings:
        art.put(band(r, r + 2, w + 2), round_(w + 2), th["trim"])
    if butt:
        art.put(lambda p, q: a - 3 <= p <= a + 4 and abs(q) <= min(w + 1, (p - a + 4) * 0.7), round_(w + 1), th["trim"])


# ------------------------------------------------------------------------------------------- hojas: del arranque `a` a la punta `b`, media anchura `w`

def slab(art, th, points, curve=lambda p: 0, seed=1, ramp=None, notch=lambda p, side: 0):
    """Hoja simétrica alrededor de `curve(p)`, con la media anchura de `points`."""
    half = lerp(points)
    return art.put(lambda p, q: abs(q - curve(p)) <= half(p) - notch(p, q - curve(p)), surface(th, seed, curve), ramp or metal(th))


def vein(art, th, a, b, curve=lambda p: 0, w=0.6):
    if th["vein"]:
        art.glow(lambda p, q: (2 if (p - a) % 7 < 3 else 1) if a <= p <= b and abs(q - curve(p)) <= w and (p - a) % 9 != 8 else 0, th["vein"])


def leaf(art, th, a, b, w, pole):
    n = b - a
    if pole:    # aletas de la lanza de caza
        art.put(both(poly((a - 3, 2), (a + 1, 2), (a + 4, w + 5), (a, w + 4), (a - 5, w + 1))), lambda p, q, d: 5 if q < 0 else 3, th["trim"])
    slab(art, th, [(a, w * 0.35), (a + n * 0.12, w * 0.5), (a + n * 0.34, w), (a + n * 0.55, w * 0.9), (a + n * 0.85, w * 0.42), (b, 0)] if pole else [(a, w), (b - n * 0.24, w * 0.86), (b, 0)])
    art.put(lambda p, q: a + n * 0.14 <= p <= a + n * 0.6 and abs(q) <= 0.9, lambda p, q, d: 2, th["metal"], True)     # acanaladura


def wing(art, th, a, b, w, pole):
    n = b - a
    art.put(both(poly((a - 2, 2), (a + 1, w + 2), (a + n * 0.12, w * 1.9), (a + n * 0.42, w * 2.2), (a + n * 0.26, w * 1.25), (a + n * 0.2, w * 0.5))), surface(th, 5), th["metal"])
    slab(art, th, [(a, w * 0.6), (a + n * 0.2, w), (a + n * 0.5, w * 0.72), (a + n * 0.85, w * 0.4), (b, 0)])
    art.put(lambda p, q: a + n * 0.16 <= p <= a + n * 0.72 and abs(q) <= (1.8 if int(p - a) % 8 < 3 else 0.7), lambda p, q, d: 3, th["wrap"], True)
    gem(art, th, a + n * 0.1, 0, w * 0.3)


def shard(art, th, a, b, w, pole):
    n = b - a
    for side in (-1, 1):
        for reach, off, wide in (((0.68, 1.45, 0.52), (0.42, 2.4, 0.46)) if pole else ((0.3, 1.15, 0.45),)):
            c = lambda p, off=off, side=side: side * w * off * (0.3 + 0.7 * min(1.0, (p - a) / (n * reach)))
            slab(art, th, [(a - 1, w * wide * 0.6), (a + n * reach * 0.6, w * wide), (a + n * reach, 0)], c, 11 + side + int(off * 9))
    slab(art, th, [(a, w * 0.62), (a + n * 0.26, w * (0.8 if pole else 1)), (a + n * 0.62, w * (0.66 if pole else 0.86)), (b, 0)], seed=3)
    vein(art, th, a + 4, b - n * 0.3)


def barb(art, th, a, b, w, pole):
    n = b - a
    if pole:
        art.put(both(poly((a + n * 0.42, w * 0.5), (a + n * 0.06, w * 2.1), (a + n * 0.1, w * 1.5), (a + n * 0.12, w * 0.4))), surface(th, 6), th["metal"])
        art.put(both(poly((a + n * 0.12, w * 0.4), (a - n * 0.14, w * 1.4), (a - n * 0.02, w * 0.3))), surface(th, 7), th["trim"])
    slab(art, th, [(a, w * 0.7), (a + n * 0.3, w), (a + n * 0.72, w * 0.92), (b, 0)], notch=lambda p, s: (1.7 if pole else 1.1) if p < b - n * 0.2 and (p + (3 if s > 0 else 0)) % 7 < 3 else 0)
    art.put(lambda p, q: a + n * 0.1 <= p <= a + n * 0.7 and abs(q) == (1 if int(p - a) % 6 < 3 else 0), lambda p, q, d: 5, th["trim"], True)
    vein(art, th, a + n * 0.14, a + n * 0.66, w=0)


def moon(art, th, a, b, w, pole):
    n = b - a
    r = w * (2.1 if pole else 1.5)
    mid = a + n * (0.3 if pole else 0.1)
    art.put(lambda p, q: (p - mid) ** 2 + q * q <= r * r and (p - mid - r * 0.5) ** 2 + q * q > (r * 0.92) ** 2, lambda p, q, d: 6 if d == 1 and p < mid - r * 0.4 else 4 if q < 0 else 2, th["metal"])
    slab(art, th, [(a, w * 0.42), (a + n * 0.4, w * 0.62), (a + n * 0.7, w * 0.5), (b, 0)] if pole else [(a, w * 0.9), (a + n * 0.4, w * 0.7), (a + n * 0.75, w * 0.8), (b, 0)])
    vein(art, th, a + 4, b - n * 0.22)


def flame(art, th, a, b, w, pole):
    n = b - a
    curve = lambda p: w * 0.42 * math.sin((p - a) / n * math.pi * 3) * min(1, (b - p) / (n * 0.3) + 0.15)
    art.put(both(poly((a - 3, 1), (a + n * 0.04, w * 1.5), (a + n * 0.3, w * 1.9), (a + n * 0.16, w * 1.1), (a + n * 0.12, w * 0.3))), surface(dict(th, finish="steel"), 4), th["trim"])   # garras de oro
    if pole:
        art.put(both(poly((a - 6, 1), (a - 9, w * 1.1), (a + 2, w * 1.3), (a - 1, w * 0.7), (a, 1))), surface(dict(th, finish="steel"), 9), th["trim"])
    slab(art, th, [(a, w * 0.6), (a + n * 0.2, w), (a + n * 0.6, w * 0.8), (b, 0)], curve)
    vein(art, th, a + 3, b - n * 0.16, curve)


def fork(art, th, a, b, w, pole):
    n = b - a
    if not pole:    # espada partida: dos filos que se juntan en la punta y luz entre ellos
        slab(art, th, [(a, w), (b - n * 0.24, w), (b, 0)], seed=6)
        art.glow(lambda p, q: (2 if abs(q) < 1 and (p - a) % 9 < 5 else 1) if a + 4 <= p <= b - n * 0.3 and abs(q) <= (1.2 if (p - a) % 13 < 9 else 0.2) else 0, th["vein"] or (255, 255, 255))
        art.put(lambda p, q: a + 2 <= p <= b - n * 0.2 and abs(q) == int(w) and (p - a) % 8 < 2, lambda p, q, d: 5, th["trim"], True)
        return
    for s in (-1, 1):
        c = lambda p, s=s: s * w * (1.15 * math.sin(min(1, (p - a) / (n * 0.3)) * math.pi / 2) + 0.12 * math.sin((p - a) / n * 6))
        slab(art, th, [(a - 2, w * 0.4), (a + n * 0.3, w * 0.42), (a + n * 0.8, w * 0.4), (b - (3 if s > 0 else 0), 0)], c, 8 + s)
        art.put(lambda p, q, c=c: a + n * 0.3 < p < b - n * 0.2 and abs(q - c(p)) < 1 and p % 8 < 3, lambda p, q, d: 5, th["trim"], True)
    core = a + n * 0.52
    art.glow(lambda p, q: (2 if abs(p - core) + 2 * abs(q) < n * 0.12 else 1) if abs(p - core) + 2 * abs(q) <= n * 0.24 else 0, th["vein"], False)
    art.glow(lambda p, q: 1 if abs(abs(p - core) - n * 0.36) < 1 and abs(q) <= w * 0.45 and (p + q) % 4 < 3 else 0, th["vein"], False)


def tide(art, th, a, b, w, pole):
    n = b - a
    if pole:    # tridente con lengüetas
        for s in (-1, 1):
            c = lambda p, s=s: s * w * 1.55 * math.sin(max(0, min(1, (p - a) / (n * 0.34))) * math.pi / 2)
            slab(art, th, [(a - 2, w * 0.36), (a + n * 0.5, w * 0.36), (a + n * 0.84, 0)], c, 8 + s)
            art.put(poly((a + n * 0.72, s * w * 1.7), (a + n * 0.5, s * w * 2.4), (a + n * 0.56, s * w * 1.6)), surface(th, 3), th["metal"])
            art.put(poly((a - 2, s * 2), (a - 10, s * w * 1.2), (a - 5, s * w * 1.35), (a + 4, s * w)), lambda p, q, d: 5 if (p + q) % 5 else 2, th["wrap"])     # aletas
        slab(art, th, [(a, w * 0.42), (a + n * 0.6, w * 0.36), (a + n * 0.72, w * 0.8), (b, 0)])
        art.put(both(poly((a + n * 0.76, w * 0.5), (a + n * 0.6, w * 1.05), (a + n * 0.68, w * 0.3))), surface(th, 2), th["metal"])
        gem(art, th, a + n * 0.06, 0, w * 0.34)
    else:       # sable con cresta de aleta
        curve = lambda p: -w * 1.1 * ((p - a) / n) ** 2 + w * 0.3
        art.put(lambda p, q: a + n * 0.1 <= p <= a + n * 0.7 and 0 <= q - curve(p) <= w * 1.75 - (p % 8) * 0.42, lambda p, q, d: 5 if p % 8 < 2 else 3, th["wrap"])
        slab(art, th, [(a, w * 0.72), (a + n * 0.6, w), (b, 0)], curve)
    vein(art, th, a + 5, a + n * 0.6, (lambda p: 0) if pole else curve, 0.5)


def glaive(art, th, a, b, w, pole):
    n = b - a
    if pole:    # guandao: lomo recto, filo panzudo y punta hacia atrás
        t = lambda p: (p - a) / n
        back = lambda p: w * (0.55 - 0.2 * t(p))
        front = lambda p: w * (0.75 * t(p) - 0.4 - 1.55 * max(0, math.sin(math.pi * t(p) ** 1.25)) ** 0.8)
        art.put(poly((a + n * 0.3, w * 0.3), (a + n * 0.36, w * 1.7), (a + n * 0.46, w * 0.9), (a + n * 0.6, w * 0.3)), surface(th, 3), th["metal"])       # garfio del lomo
        facets = surface(th, 3, lambda p: -w * 0.5)
        art.put(lambda p, q: a <= p <= b and front(p) <= q <= back(p), lambda p, q, d: 6 if q < front(p) + 2 else 5 if q < front(p) + 3.6 else facets(p, q, d), th["metal"])
        art.put(lambda p, q: a + 2 <= p <= a + n * 0.8 and 1.6 <= back(p) - q <= 2.8 + (int(p) % 9 < 3), lambda p, q, d: 5 if int(p) % 9 else 3, th["trim"], True)
        art.put(both(poly((a - 5, 1), (a - 2, w * 1.4), (a + 4, w * 1.0), (a + 4, 1))), lambda p, q, d: 5 if q < 0 else 3, th["trim"])
    else:       # jian recta
        slab(art, th, [(a, w * 0.85), (b - n * 0.14, w * 0.7), (b, 0)])
        art.put(lambda p, q: a + 2 <= p <= a + n * 0.4 and abs(q) <= (0.9 if p % 6 < 4 else 0), lambda p, q, d: 5, th["trim"], True)


def lance(art, th, a, b, w, pole):
    n = b - a
    if pole:
        art.put(lambda p, q: a - 6 <= p <= a + 2 and abs(q) <= w * 1.35 - abs(p - a + 1) * 0.5, lambda p, q, d: round_(w * 1.35)(p, q, d) + (0.8 if p % 4 == 0 else 0), th["trim"])
    half = [(a, w * (0.95 if pole else 0.72)), (b - n * 0.1, w * (0.3 if pole else 0.5)), (b, 0)]
    slab(art, th, half, ramp=lambda p, q: OPAL[int((p + 1.6 * q) // 7) % 5])
    art.put(lambda p, q: abs(q) <= lerp(half)(p) and int(p + 1.6 * q) % 7 == 0, lambda p, q, d: 2 if q > 0 else 3, th["metal"], True)     # espiral


def axe(art, th, a, b, w, pole):
    n = b - a
    if pole:    # alabarda: hacha a un lado, garfio al otro
        c = a + n * 0.24
        art.put(lambda p, q: -w * 2.2 + (p - c) ** 2 / (n * 0.9) <= q <= -1 and abs(p - c) <= 4.5 + max(0, -q - 5) * 1.05, lambda p, q, d: 6 if q < -w * 2.2 + (p - c) ** 2 / (n * 0.9) + 2.5 else surface(th, 5, lambda p: -w * 3)(p, q, d) + (p > c), th["metal"])
        art.put(poly((c + 4, 1), (c + 5, w * 1.1), (c - n * 0.24, w * 1.9), (c - 2, w * 0.8), (c - 4, 1)), surface(th, 9, lambda p: w), th["metal"])
        slab(art, th, [(a, w * 0.5), (a + n * 0.42, w * 0.5), (a + n * 0.56, w * 0.72), (b, 0)])
        gem(art, th, c, 0, w * 0.34)
    else:
        slab(art, th, [(a, w * 0.8), (a + n * 0.5, w), (b - n * 0.2, w * 1.1), (b, 0)])


BLADES = {f.__name__: f for f in (leaf, wing, shard, barb, moon, flame, fork, tide, glaive, lance, axe)}


# ------------------------------------------------------------------------------------------- piezas completas

def tail(art, th, name, p):
    """Adorno que cuelga bajo la cabeza de la lanza: banderín, borla, plumas o cinta según el material."""
    kind = {"iron": "tassel", "golden": "flag", "diamond": "ribbon", "netherite": "flag", "umbrite": "ribbon", "draconite": "flag", "resonite": "ribbon", "leviathan": "tassel", "jade": "tassel", "opal": "feather", "garnet": "flag"}[name]
    cloth = th["wrap"]
    if kind == "flag":      # banderín de dos puntas que ondea hacia atrás
        wave = lambda p_: 1.6 * math.sin((p - p_) / 5)
        art.put(lambda a, q: p - 34 <= a <= p and (3 if a > p - 5 else 6) + wave(a) <= q <= 17 + wave(a) - (p - a) * 0.08 and not (a < p - 22 and abs(q - 11 - wave(a)) < (p - 22 - a) * 0.36),
                lambda a, q, d: 5 if abs(q - 7.6 - wave(a)) < 1 else 4 + 1.4 * math.sin((p - a) / 5 + 1) - (q > 13), cloth)
        art.put(lambda a, q: p - 20 <= a <= p - 8 and abs(a - p + 14) + abs(q - 11.5 - wave(a)) <= 4, lambda a, q, d: 5 if q < 11 else 4, th["trim"], True)
    elif kind == "ribbon":  # dos cintas largas
        for k, (long, off) in enumerate(((34, 5), (26, 9))):
            art.put(lambda a, q: p - long <= a <= p and abs(q - off - 2.4 * math.sin((p - a) / 5.5 + k * 2) - (p - a) * 0.1 * k) <= 1.9, lambda a, q, d: 5 - (int(p - a) // 5) % 3, cloth)
    elif kind == "feather":
        for k, (long, spread) in enumerate(((28, 0.62), (32, 0.36), (24, 0.14))):
            line = lambda a: 2 + (p - a) * spread
            art.put(lambda a, q: p - long <= a <= p and abs(q - line(a)) <= 3.2 * math.sin(max(0, min(1, (p - a) / long)) * math.pi) ** 0.6, lambda a, q, d: 6 if abs(q - line(a)) < 0.8 else 5 if (a + 2 * int(abs(q))) % 4 else 3, OPAL[k * 2 % 5])
    else:                   # borla: nudo y flecos
        art.put(lambda a, q: p - 26 - 2 * ((int(q) * 7) % 3) <= a <= p - 6 and 2 <= q <= 4 + (p - a) * 0.36, lambda a, q, d: 2 if int(q * 3 - a * 0.4) % 4 == 0 else 5 if int(q) % 3 == 0 else 4, cloth)
        art.put(disc(p - 5, 5, 3.6), lambda a, q, d: 5 if q < 5 else 3, th["trim"])


def spear(name):
    art, th = Art(64), THEMES[name]
    tail(art, th, name, 80)
    shaft(art, th, 5, 88, 2, (34, 58), (16, 31, 59, 71))
    art.put(lambda p, q: 78 <= p <= 92 and abs(q) <= 2.4 + (p - 78) / 6, round_(4.6), th["trim"])                      # cubo
    art.put(both(lambda p, q: 62 <= p <= 80 and 1 <= q <= 2), lambda p, q, d: 6 if (p - 64) % 6 == 0 else 3 if q > 0 else 4, th["trim"], True)     # pletinas con remaches
    BLADES[th["blade"]](art, th, 90, 125, {"leaf": 9, "barb": 8, "shard": 7, "lance": 8, "tide": 7, "axe": 8, "fork": 7}.get(th["blade"], 8), True)
    art.put(band(76, 78, 5), round_(5), th["trim"])
    if th["gem"] and th["blade"] not in ("tide", "axe", "wing"):
        gem(art, th, 85, 0, 2.6)
    return art.image()


def circle(a, b, c):
    """Círculo por tres puntos (x, y): centro y radio."""
    (x1, y1), (x2, y2), (x3, y3) = a, b, c
    d = 2 * (x1 * (y2 - y3) + x2 * (y3 - y1) + x3 * (y1 - y2))
    s1, s2, s3 = x1 * x1 + y1 * y1, x2 * x2 + y2 * y2, x3 * x3 + y3 * y3
    cx, cy = (s1 * (y2 - y3) + s2 * (y3 - y1) + s3 * (y1 - y2)) / d, (s1 * (x3 - x2) + s2 * (x1 - x3) + s3 * (x2 - x1)) / d
    return cx, cy, math.hypot(x1 - cx, y1 - cy)


def scythe(name):
    """Guadaña: media luna que sale de lo alto del mango y cae hacia la izquierda, con lomo, filo, espuelas y runas."""
    art, th = Art(64), THEMES[name]
    shaft(art, th, 5, 104, 2, (30, 52), (16, 27, 53, 92))
    art.put(lambda p, q: 58 <= p <= 66 and 0 <= q <= 9 and abs(p - 62) <= 3 - (q > 7), lambda p, q, d: 4 if p < 62 else 3, th["wood"])       # segunda agarradera
    xy = lambda f: (lambda p, q: f((p + q) / 2, 63 - (p - q) / 2))
    tip = (3, 30)
    ox, oy, r1 = circle(tip, (26, 5), (56, 9))
    ix, iy, r2 = circle(tip, (28, 16), (55, 20))
    spine = lambda x, y: r1 - math.hypot(x - ox, y - oy)      # distancia al lomo
    edge = lambda x, y: math.hypot(x - ix, y - iy) - r2       # distancia al filo
    wavy = {"flame": lambda x: 1.6 * math.sin(x / 2.6), "barb": lambda x: 1.8 * (int(x) % 6 < 3)}.get(th["blade"], lambda x: 0)
    if th["blade"] in ("barb", "flame", "axe", "wing"):       # púas en el lomo
        for x in (18, 30, 42):
            y = oy - math.sqrt(r1 ** 2 - (x - ox) ** 2)
            art.put(xy(lambda u, v, x=x, y=y: abs(u - x - (y + 2 - v) * 0.8) <= (v - y + 5) * 0.55 and y - 5 <= v <= y + 3), lambda p, q, d: 5 if d else 3, th["trim"])
    steel = surface(th, 4)

    def tone(p, q, d):
        x, y = (p + q) / 2, 63 - (p - q) / 2
        s, e = spine(x, y), edge(x, y)
        if e < 2.6:
            return 6 if e < 1.8 else 5
        if th["finish"] in ("crystal", "stone"):
            return steel(p, q, d)
        return 2 if s < 2.4 else 3 if s < 4.4 else 4 + (int(x + s) % 15 < 2)
    art.put(xy(lambda x, y: x <= 57 and y <= 32 and x + y < 78 and spine(x, y) >= 0 and edge(x, y) >= wavy(x) * (x > 8)), tone, (lambda p, q: OPAL[int((p + q) // 9) % 5]) if th["finish"] == "opal" else th["metal"])
    if th["vein"]:
        art.glow(xy(lambda x, y: (2 if int(x) % 7 == 3 else 1) if 10 < x < 50 and y < 32 and 4.2 <= spine(x, y) <= 5.4 and int(x) % 7 < 5 else 0), th["vein"])
    else:
        art.put(xy(lambda x, y: 12 < x < 50 and y < 32 and 3.4 <= spine(x, y) <= 4.6 and int(x) % 5 < 4), lambda p, q, d: 5, th["trim"], True)
    art.put(poly((100, 3), (96, 16), (104, 12), (110, 4)), lambda p, q, d: 5 if d else 3, th["trim"])     # espolón
    art.put(lambda p, q: 92 <= p <= 110 and abs(q) <= 5 - abs(p - 101) * 0.18, round_(5), th["trim"])
    gem(art, th, 101, 0, 2.8)
    return art.image()


GUARDS = {
    "leaf": lambda a, w: both(poly((a - 1, 0), (a - 1, w * 2.0), (a + 2, w * 2.3), (a + 3, w * 1.7), (a + 3, 0))),
    "wing": lambda a, w: both(poly((a - 1, 0), (a - 2, w * 1.4), (a + 5, w * 2.6), (a + 4, w * 1.4), (a + 3, 0))),
    "shard": lambda a, w: both(poly((a - 1, 0), (a - 4, w * 1.3), (a + 3, w * 2.5), (a + 4, w * 1.2), (a + 3, 0))),
    "barb": lambda a, w: both(poly((a - 1, 0), (a + 1, w * 1.5), (a - 5, w * 2.3), (a + 3, w * 2.0), (a + 4, 0))),
    "moon": lambda a, w: (lambda p, q: (p - a - 3) ** 2 + q * q <= (w * 2.1) ** 2 and (p - a - 7) ** 2 + q * q > (w * 1.9) ** 2),
    "flame": lambda a, w: both(poly((a - 2, 0), (a - 3, w * 1.3), (a + 7, w * 2.5), (a + 3, w * 1.2), (a + 3, 0))),
    "tide": lambda a, w: (lambda p, q: (p - a) ** 2 / 14 + q * q / (w * 2) ** 2 <= 1),
    "lance": lambda a, w: (lambda p, q: abs(p - a - 1) <= 1.6 and abs(q) <= w * 1.7 or q > 0 and 34 < (p - a + 5) ** 2 + q * q * 0.9 <= 74),
}


def sword(name, dagger=False):
    art, th = Art(32), THEMES[name]
    a, b, w = (22, 50, 3.6) if dagger else (21, 61, 4.4)
    if name in ("jade", "opal"):        # borla en el pomo
        art.put(lambda p, q: 0 <= p <= 9 and 3 <= q <= 10 and (p + 2 * q) % 5, lambda p, q, d: 4 if q % 2 else 2, th["wrap"])
    shaft(art, th, 6, a, 1.4, (7, a - 3), butt=False)
    BLADES[th["blade"]](art, th, a, b, w, False)
    art.put(GUARDS.get(th["blade"], GUARDS["leaf"])(a - 2, w), lambda p, q, d: (6 if d else 5) if q < 0 else 3, th["trim"])
    if name in ("wither", "warden"):    # calavera en la guarda
        art.put(disc(a, 0, 4.4), lambda p, q, d: 5 if q < 1 else 4, th["trim"])
        art.glow(lambda p, q: 1 if p in (a, a + 1) and abs(q) == 2 else 0, th["gem"][4])
    else:
        gem(art, th, a - 1, 0, 1.5)
    gem(art, th, 5, 0, 1.6 if dagger else 2.2)
    return art.image()


def handle(art, th, top):
    shaft(art, th, 5, top, 1.4, (8, 20), (22,))


def motif(art, th, inside):
    """Veta que brilla sobre la cabeza de una herramienta."""
    if th["vein"]:
        art.glow(lambda p, q: (2 if (p + q) % 5 == 0 else 1) if inside(p, q) else 0, th["vein"])


def pickaxe(name):
    art, th = Art(32), THEMES[name]
    handle(art, th, 52)
    top = lambda q: 57 - 0.047 * q * q - (1.3 if th["blade"] in ("barb", "flame") and int(abs(q)) % 6 < 2 and abs(q) > 6 else 0)
    thick = lambda q: 9 * max(0, 1 - (abs(q) / 25) ** 2) + 1.6
    art.put(lambda p, q: abs(q) <= 23 and top(q) - thick(q) <= p <= top(q), lambda p, q, d: surface(th, 3)(p, q, d) if th["finish"] in ("crystal", "stone") else
            6 if top(q) - p < 2.4 and q < 4 else 5 if top(q) - p < 4 and q < 0 else 4 if q < 0 else 3 if top(q) - p < 4 else 2, metal(th))
    motif(art, th, lambda p, q: 7 <= abs(q) <= 19 and abs(top(q) - thick(q) / 2 - p) < 0.9 and abs(q) % 6 < 4)
    art.put(lambda p, q: 45 <= p <= 59 and abs(q) <= 4 - (p > 57), round_(4), th["trim"])
    gem(art, th, 52, 0, 1.6)
    return art.image()


def axe_tool(name):
    art, th = Art(32), THEMES[name]
    handle(art, th, 50)
    double = th["blade"] in ("shard", "flame", "moon")
    head = lambda p, s: 2 <= s <= 19 - (p - 39) ** 2 / 17 and abs(p - 39) <= 4 + max(0, s - 4) * 0.62 - (1 if s < 5 else 0)
    for side in ((-1, 1) if double else (-1,)):
        art.put(lambda p, q: head(p, q * side), lambda p, q, d: surface(th, 5, lambda p: 10 * side)(p, q, d) if th["finish"] in ("crystal", "stone") else
                6 if q * side > 16 - (p - 39) ** 2 / 17 else (5 if p > 41 else 4 if p > 36 else 3) - (side > 0), metal(th))
        motif(art, th, lambda p, q: 7 <= q * side <= 13 and abs(p - 39) == (q * side - 6) // 2)
    if not double:          # contrapeso
        art.put(poly((44, 2), (43, 8), (47, 14), (37, 11), (34, 2)), lambda p, q, d: 4 if d else 2, th["trim"])
    art.put(lambda p, q: 34 <= p <= 45 and abs(q) <= 3, round_(3), th["trim"])
    gem(art, th, 39, 0, 1.6)
    return art.image()


def shovel(name):
    art, th = Art(32), THEMES[name]
    handle(art, th, 42)
    slab(art, th, [(37, 3), (40, 6.6), (46, 7.6), (54, 6.6), (58, 4), (61.5, 0)] if th["blade"] != "flame" else [(37, 3), (40, 7), (45, 7.6), (47, 6), (52, 7), (61.5, 0)], seed=4)
    art.put(lambda p, q: 40 <= p <= 52 and abs(q) == (3 if p < 49 else 2) or p == 53 and abs(q) < 2, lambda p, q, d: 2 if q < 0 else 5, th["metal"], True)
    motif(art, th, lambda p, q: 42 <= p <= 54 and q == 0)
    art.put(lambda p, q: 33 <= p <= 41 and abs(q) <= 2 + (p - 33) / 4, round_(3.6), th["trim"])
    if th["gem"]:
        gem(art, th, 38, 0, 1.4)
    return art.image()


def hoe(name):
    art, th = Art(32), THEMES[name]
    handle(art, th, 50)
    art.put(lambda p, q: -19 <= q <= 2 and 45 + q * 0.42 <= p <= 53 + q * 0.42 - (q < -12) * (-12 - q) * 0.2, lambda p, q, d: surface(th, 6, lambda p: -8)(p, q, d) if th["finish"] in ("crystal", "stone") else 6 if p - q * 0.42 > 51 else 4, metal(th))
    art.put(poly((46, -10), (43, -19), (26, -20), (32, -13)), surface(th, 8, lambda p: -17), metal(th))
    motif(art, th, lambda p, q: -14 <= q <= -5 and abs(p - 49 - q * 0.42) < 0.8)
    art.put(lambda p, q: 43 <= p <= 54 and abs(q) <= 3, round_(3), th["trim"])
    gem(art, th, 48, 0, 1.4)
    return art.image()


# mazos grandes: color del núcleo, refuerzos y púas
HAMMER_KINDS = {"": (None, False, False), "reinforced": ((130, 84, 190), True, False), "impact": ((236, 52, 40), False, False), "reinforced_impact": ((250, 146, 34), True, False), "destructor": ((236, 66, 226), True, True)}
DARK_IRON = ramp7((74, 72, 88))


def hammer(name, kind=""):
    art, th = Art(32), THEMES[name]
    core, bands, spikes = HAMMER_KINDS[kind]
    shaft(art, th, 5, 40, 1.8, (8, 20), (22, 28))
    c, big = 40, 1 if kind else 0
    if spikes:
        for s in (-1, 1):
            art.put(lambda p, q: any(abs(p - m) <= (22 - q * s) * 0.6 for m in (35, 41)) and 14 <= q * s <= 22, lambda p, q, d: 5 if p > c else 3, DARK_IRON)
        art.put(lambda p, q: 46 <= p <= 54 and abs(q) <= (54 - p) * 0.6, round_(4), DARK_IRON)
    art.put(lambda p, q: abs(q) <= 13 and abs(p - c) <= 6 + big, lambda p, q, d: surface(th, 2, lambda p: 0)(p, q * 0.4 - (p - c), d) if th["finish"] in ("crystal", "stone", "wood") else
            6 if p - c > 4 else 5 if p - c > 2 else 4 if p - c > -2 else 3 if p - c > -5 else 2, metal(th))
    for s in (-1, 1):       # caras que golpean
        art.put(lambda p, q: 11 <= q * s <= 16 + big and abs(p - c) <= 8 + big and q * s + abs(p - c) <= 22 + big, lambda p, q, d: (6 if p - c > 5 else 5 if p - c > 1 else 4 if p - c > -4 else 2) - (q * s < 13) - (s > 0 and p - c > -4), metal(th))
        if bands:
            art.put(lambda p, q: 6 <= q * s <= 9 and abs(p - c) <= 8, lambda p, q, d: 6 if (p - c) % 5 == 0 and q * s in (7, 8) else 4 if p > c else 2, DARK_IRON)
    motif(art, th, lambda p, q: 4 <= abs(q) <= 12 and abs(p - c - (1 if q % 4 < 2 else -1)) < 1 and not bands)
    art.put(lambda p, q: abs(p - c) <= 8 + big and abs(q) <= 4, lambda p, q, d: 6 if p - c > 6 else 5 if p - c > 1 else 4 if p - c > -5 else 2, DARK_IRON if core else th["trim"])
    if core:                # núcleo que brilla
        art.put(disc(c, 0, 4.4), lambda p, q, d: 2, DARK_IRON)
        art.glow(lambda p, q: (2 if (p - c - 1) ** 2 + (q + 1) ** 2 <= 2 else 1) if (p - c) ** 2 + q * q <= 11 else 0, core)
        if spikes:
            art.glow(lambda p, q: 1 if 5 <= abs(q) <= 15 and abs(p - c - ((q * 3) % 5 - 2)) < 1 else 0, core)
    else:
        gem(art, th, c, 0, 2)
    return art.image()


def staff(wood, orb, look):
    """Báculo: vara nudosa y una cabeza distinta para cada uno (raíz, cristal, tentáculo, garra, nieve o calavera) alrededor de la gema."""
    th = theme(wood, "steel", wood, tuple(int(v * 0.6) for v in wood), {"skull": GOLD, "claw": GOLD, "snow": (214, 236, 250), "crystal": (206, 226, 236)}.get(look, IRON), orb, orb)
    art = Art(32)
    shaft(art, th, 5, 44, 1.6, (12, 22), (24, 36))
    c = 50
    cup = lambda r, open_, s: (lambda p, q: abs(math.hypot(p - c, q) - r) <= 2 and q * s >= 0 and p < c + open_)
    if look == "crystal" or look == "snow":
        for q0, long in ((-6, 9), (6, 9), (-10, 5), (10, 5)):
            art.put(lambda p, q: 42 - abs(q0) * 0.3 <= p <= 43 + long + (look == "snow") * 2 and abs(q - q0 * (0.5 + (p - 40) / 20)) <= (45 + long - p) * 0.34, lambda p, q, d: 5 if q < q0 else 3, ramp7(orb if look == "crystal" else (170, 220, 250)))
    elif look == "skull":
        art.put(both(poly((44, 2), (47, 9), (56, 10), (50, 6), (49, 2))), lambda p, q, d: 5 if q < 0 else 3, th["trim"])
        art.put(lambda p, q: (p - 51) ** 2 / 1.3 + q * q <= 34 or 43 <= p <= 47 and abs(q) <= 3, lambda p, q, d: 6 if q < -2 else 5 if q < 2 else 4, ramp7((214, 206, 182)))
        art.glow(lambda p, q: 1 if 49 <= p <= 51 and 2 <= abs(q) <= 3 else 0, orb)
        art.put(lambda p, q: p == 47 and q == 0 or p in (43, 44) and abs(q) in (0, 2), lambda p, q, d: 1, th["wood"], True)
        return art.image()
    else:
        for s in (-1, 1):
            art.put(cup(8, 6 if look == "claw" else 2 + 5 * (s > 0), s), lambda p, q, d: 5 if q < 0 else 3, th["trim"] if look == "claw" else th["wood"])
        if look == "claw":
            art.put(both(poly((52, 6), (60, 1.5), (56, 7), (51, 9))), lambda p, q, d: 6 if q < 0 else 4, ramp7((236, 226, 200)))
    art.put(disc(c, 0, 5), lambda p, q, d: 5 if q < 0 else 3, th["gem"])
    art.glow(lambda p, q: (2 if (p - c - 2) ** 2 + (q + 2) ** 2 <= 3 else 1) if (p - c) ** 2 + q * q <= 14 else 0, orb)
    return art.image()


def chain_ball():
    """Bola de cadena del rey minotauro: mango, eslabones y bola de púas."""
    art, th = Art(32), THEMES["netherite"]
    shaft(art, th, 5, 24, 1.8, (8, 18), (20,))
    for i in range(4):
        art.put(lambda p, q: 1 < abs(p - 27 - i * 4) + abs(q) * (0.9 if i % 2 else 1.6) <= 3.4, lambda p, q, d: 5 if q < 0 else 3, ramp7((150, 152, 166)), True)
    c = 47
    for k in range(8):
        u, v = math.cos(k * math.pi / 4), math.sin(k * math.pi / 4)
        art.put(lambda p, q: 7 <= (p - c) * u + q * v <= 14 and abs((p - c) * v - q * u) <= (16 - ((p - c) * u + q * v)) * 0.46, lambda p, q, d: 5 if q < 0 else 3, ramp7((206, 208, 218)))
    art.put(disc(c, 0, 9), lambda p, q, d: 6 - math.hypot(p - c - 3, q + 3) * 0.44, ramp7((132, 130, 150)))
    art.put(lambda p, q: abs(p - c) <= 1 and abs(q) <= 9, lambda p, q, d: 5 if q < 0 else 3, th["trim"])
    gem(art, th, c, 0, 2)
    return art.image()


def rod(name, cast):
    """Caña de pescar: vara flexible con anillas, carrete y, si no está lanzada, sedal con anzuelo."""
    dark, light = {"iron": ((96, 98, 110), (206, 210, 222)), "diamond": ((40, 120, 130), (110, 236, 226)), "netherite": ((66, 52, 58), (196, 146, 62))}[name]
    art, th = Art(32), theme(dark, "steel", dark, (104, 62, 40), light, light)
    if not cast:
        line = lambda x, y: x == 28 and 5 <= y <= 24 or (x, y) in ((28, 25), (28, 26), (27, 27), (26, 27), (25, 26), (25, 25))
        art.glow(lambda p, q: line((p + q) / 2, 31 - (p - q) / 2), (226, 230, 236), False)
        art.put(lambda p, q: abs((p + q) / 2 - 28) <= 1 and 17 <= 31 - (p - q) / 2 <= 20, lambda p, q, d: 5 if 31 - (p - q) / 2 < 19 else 3, ramp7((220, 60, 50)), True)
    bend = lambda p: -0.0024 * max(0, p - 22) ** 2
    art.put(lambda p, q: 5 <= p <= 58 and abs(q - bend(p)) <= 1.7 - p / 70, lambda p, q, d: 5 if q < bend(p) else 3, th["wood"])
    shaft(art, th, 5, 20, 1.4, (6, 18))
    for p0 in (22, 32, 42, 51):
        art.put(lambda p, q: abs(p - p0) <= 1 and abs(q - bend(p)) <= 2.2, lambda p, q, d: 5 if q < 1 else 3, th["trim"])
    art.put(disc(21, 4, 4), lambda p, q, d: 5 if q < 4 else 3, th["trim"])
    art.put(disc(21, 4, 1.6), lambda p, q, d: 2, th["wood"], True)
    return art.image()


def magnet(body, tips):
    """Imán de herradura con polos de metal y chispas."""
    art, red, steel = Art(32), ramp7(body), ramp7(tips)
    c = 34
    shape = lambda p, q: (36 <= (p - c) ** 2 + q * q <= 196 and p <= c) or (6 <= abs(q) <= 14 and c <= p <= c + 13)
    art.put(shape, lambda p, q, d: (5 if q < -10 or 0 < q < 9 else 4 if q < 0 else 3) + (1 if d == 1 and q < 0 else 0), red)
    art.put(lambda p, q: shape(p, q) and p > c + 6, lambda p, q, d: 6 if q < -10 or 5 < q < 9 else 4 if q < 0 else 3, steel)
    art.glow(lambda p, q: 1 if p in (c + 17, c + 18, c + 21) and abs(q) in (6, 10, 14) and (p + q) % 4 < 3 else 0, tuple(int(v) for v in mix(tips, (255, 255, 255), 0.5)[:3]), False)
    return art.image()


def core(kind):
    """Núcleo de mazo: esfera que brilla dentro de un armazón de hierro oscuro."""
    art, (color, bands, spikes) = Art(32), HAMMER_KINDS[kind]
    c = 31
    for k in range(4 if not spikes else 8):
        u, v = math.cos(k * math.pi / (4 if spikes else 2)), math.sin(k * math.pi / (4 if spikes else 2))
        art.put(lambda p, q: 0 <= (p - c) * u + q * v <= 24 and abs((p - c) * v - q * u) <= (3.4 if not spikes else (26 - ((p - c) * u + q * v)) * 0.24), lambda p, q, d: 5 if q < 0 else 3, DARK_IRON)
    art.put(disc(c, 0, 17), lambda p, q, d: 6 - math.hypot(p - c - 5, q + 6) * 0.2, ramp7((112, 110, 130)))
    art.put(disc(c, 0, 12), lambda p, q, d: 1, DARK_IRON, True)
    art.put(disc(c, 0, 10.5), lambda p, q, d: 6 if math.hypot(p - c - 3, q + 4) < 3 else 5.4 - math.hypot(p - c - 3, q + 4) * 0.26, ramp7(color), True)
    if bands:
        art.put(lambda p, q: abs(abs(q) - 7) <= 1 and (p - c) ** 2 + q * q <= 289, lambda p, q, d: (4 if q < 0 else 2) + (p % 6 == 0), DARK_IRON, True)
    return art.image()


def generate():
    """Todas las armas y herramientas con textura propia."""
    ores = ("iron", "golden", "diamond", "netherite", "umbrite", "draconite", "resonite", "leviathan", "jade", "opal", "garnet")
    for name in ores:
        for kind, fn in (("spear", spear), ("scythe", scythe), ("dagger", lambda n: sword(n, True))):
            out(f"item/{name}_{kind}.png", fn(name))
    for name in ("void", "wither", "dragon", "warden", "leviathan", "jade", "opal", "garnet"):
        out(f"item/{name}_sword.png", sword(name))
    for name in ("void", "umbrite", "draconite", "resonite", "leviathan", "jade", "opal", "garnet"):
        for kind, fn in (("pickaxe", pickaxe), ("axe", axe_tool), ("shovel", shovel), ("hoe", hoe)):
            if not (name == "void" and kind == "shovel" or name in ores[:7] + ("void",) and kind == "hoe"):
                out(f"item/{name}_{kind}.png", fn(name))
    for name in ("wooden", "stone", *ores, "void", "wither", "dragon"):
        out(f"item/{name}_hammer.png", hammer(name))
    for kind in list(HAMMER_KINDS)[1:]:
        for name in ("stone", *ores):
            out(f"item/{kind}_{name}_hammer.png", hammer(name, kind))
    for name, (wood, orb, look) in {"wooden_staff": ((130, 90, 52), (184, 124, 236), "root"), "crystal_staff": ((92, 150, 184), (176, 244, 255), "crystal"), "abyss_staff": ((36, 72, 104), (50, 226, 210), "tentacle"), "dragon_staff": ((84, 32, 40), (255, 128, 44), "claw"),
                                     "frost_scepter": ((120, 170, 220), (170, 236, 255), "snow"), "lich_scepter": ((86, 60, 104), (255, 160, 90), "skull")}.items():
        out(f"item/{name}.png", staff(wood, orb, look))
    out("item/chain_ball.png", chain_ball())
    for name in ("iron", "diamond", "netherite"):
        for cast in (False, True):
            out(f"item/{name}_fishing_rod{'_cast' * cast}.png", rod(name, cast))
    out("item/magnet.png", magnet((206, 40, 40), (212, 214, 224)))
    out("item/resonite_magnet.png", magnet((30, 132, 146), (120, 255, 238)))
    for kind in list(HAMMER_KINDS)[1:]:
        out(f"item/{kind}_core.png", core(kind))


if __name__ == "__main__":
    generate()
