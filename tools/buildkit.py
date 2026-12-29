"""Piezas de construcción para gen_structures.py: tejados, almenas, relieve, ventanas, tiendas… y `finish`, el repaso final.

Reglas que sigue: base oscura y pared clara, postes cada 3-5 bloques, aleros de 1, huecos con marco y luz cada 8-10 bloques.
`side`/`facing` = punto cardinal. Todas dibujan sobre una Template `t` (`t.set(pos, bloque, propiedades)`)."""
import math, re

AIR = "minecraft:air"
DIRS = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}
OPPOSITE = {"north": "south", "south": "north", "east": "west", "west": "east"}
CLOCKWISE = {"north": "east", "east": "south", "south": "west", "west": "north"}
MIX = {  # hermanos de cada bloque para romper la textura (los de piedra normal los pone el procesador al generar)
    "minecraft:cut_sandstone": ("minecraft:sandstone", "minecraft:smooth_sandstone"),
    "minecraft:orange_terracotta": ("minecraft:terracotta", "minecraft:brown_terracotta"),
    "minecraft:mud_bricks": ("minecraft:packed_mud",), "minecraft:prismarine": ("minecraft:prismarine_bricks",),
    "minecraft:end_stone_bricks": ("minecraft:end_stone",), "minecraft:packed_ice": ("minecraft:blue_ice", "minecraft:snow_block"),
    "mimod:void_stone_bricks": ("mimod:void_stone",), "minecraft:white_terracotta": ("minecraft:calcite",),
    "minecraft:polished_andesite": ("minecraft:andesite",)}


def st(**props):
    return {k: str(v).lower() for k, v in props.items()}


def shape(block, form):
    """El bloque hermano con otra forma: shape("minecraft:stone_bricks", "stairs") = "minecraft:stone_brick_stairs"."""
    special = {"cut_sandstone": "sandstone", "chiseled_sandstone": "sandstone", "smooth_red_sandstone": "red_sandstone" if form == "wall" else "smooth_red_sandstone",
               "smooth_sandstone": "sandstone" if form == "wall" else "smooth_sandstone", "packed_ice": "diorite", "blue_ice": "diorite", "snow_block": "diorite",
               "terracotta": "granite", "orange_terracotta": "granite", "void_stone_bricks": "polished_blackstone_brick",
               "end_stone": "end_stone_brick", "dark_prismarine": "prismarine" if form == "wall" else "dark_prismarine",
               "prismarine_bricks": "prismarine" if form == "wall" else "prismarine_brick", "blackstone": "blackstone"}
    space, name = block.split(":")
    name = special.get(name) or re.sub(r"(_planks|_block|(?<=brick)s|(?<=tile)s)$", "", name)
    return f"{space if name not in special.values() else 'minecraft'}:{name}_{form}"


def stair(t, pos, block, facing, top=False):
    """`facing` = lado alto. `block` = bloque entero hermano."""
    t.set(pos, shape(block, "stairs"), st(facing=facing, half="top" if top else "bottom", shape="straight", waterlogged=False))


def slab(t, pos, block, top=False):
    t.set(pos, shape(block, "slab"), st(type="top" if top else "bottom", waterlogged=False))


def fence(t, pos, wood="oak"):
    t.set(pos, f"minecraft:{wood}_fence", st(east=False, north=False, south=False, west=False, waterlogged=False))


def trapdoor(t, pos, facing, wood="spruce", opened=True, top=False):
    t.set(pos, f"minecraft:{wood}_trapdoor", st(facing=facing, half="top" if top else "bottom", open=opened, powered=False, waterlogged=False))


def light(t, pos, hanging=False, soul=False):
    t.set(pos, "minecraft:soul_lantern" if soul else "minecraft:lantern", st(hanging=hanging, waterlogged=False))


def hang(t, pos, drop=1, soul=False):
    """Farol colgado de una cadena: `pos` toca el techo."""
    x, y, z = pos
    for i in range(drop):
        t.set((x, y - i, z), "minecraft:chain", st(axis="y", waterlogged=False))
    light(t, (x, y - drop, z), True, soul)


def lamp(t, x, y, z, wood="spruce", soul=False, h=2):
    for i in range(h):
        fence(t, (x, y + i, z), wood)
    light(t, (x, y + h, z), soul=soul)


def bracket(t, pos, side, wood="spruce", soul=False):
    """Farol en un brazo de valla que sale de la pared (`pos` = hueco junto a ella)."""
    x, y, z = pos
    fence(t, pos, wood)
    light(t, (x, y - 1, z), True, soul)


def leaves(t, pos, wood="oak"):
    t.set(pos, f"minecraft:{wood}_leaves", st(distance=1, persistent=True, waterlogged=False))


def tree(t, x, y, z, wood="oak", h=4, r=2):
    for dy in range(h - 2, h + 2):
        k = r if dy < h else r - 1
        for dx in range(-k, k + 1):
            for dz in range(-k, k + 1):
                if abs(dx) + abs(dz) < 2 * k and t.free((x + dx, y + dy, z + dz)):
                    leaves(t, (x + dx, y + dy, z + dz), wood)
    t.fill((x, y, z), (x, y + h - 1, z), f"minecraft:{wood}_log", {"axis": "y"})


def garden(t, rng, chance=0.25, y=1, plants=("short_grass", "short_grass", "fern", "dandelion", "poppy", "oxeye_daisy")):
    """Hierba y flores sueltas sobre la hierba libre."""
    for (x, yy, z), (block, _, _) in list(t.blocks.items()):
        if yy == y - 1 and block == "minecraft:grass_block" and t.free((x, y, z)) and rng.random() < chance:
            t.set((x, y, z), "minecraft:" + rng.choice(plants))


def border(x0, z0, x1, z1):
    """(x, z, lado de fuera) del contorno; las esquinas miran al norte o al sur."""
    for z, side in ((z0, "north"), (z1, "south")):
        for x in range(x0, x1 + 1):
            yield x, z, side
    for x, side in ((x0, "west"), (x1, "east")):
        for z in range(z0 + 1, z1):
            yield x, z, side


# ------------------------------------------------------------------------------------------- tejados
def gable(t, x0, z0, x1, z1, y, roof, trim=None, axis="x", fill=None, over=1, window=None):
    """Tejado a dos aguas sobre el muro x0..x1, z0..z1 (la primera fila apoya en y). `trim` = remate de los costados; `fill` = hastial."""
    trim = trim or roof
    u0, u1, v0, v1 = (x0, x1, z0, z1) if axis == "x" else (z0, z1, x0, x1)
    at = (lambda u, v, h: (u, h, v)) if axis == "x" else (lambda u, v, h: (v, h, u))
    up, down = ("south", "north") if axis == "x" else ("east", "west")
    for k in range(-over, (v1 - v0) // 2 + 1):
        h, a, b = y + k, v0 + k, v1 - k
        for u in range(u0 - over, u1 + over + 1):
            rake = u in (u0 - over, u1 + over)
            block = trim if rake else roof
            if a == b:
                slab(t, at(u, a, h), block)
                if rake:
                    t.set(at(u, a, h - 1), trim)
                continue
            stair(t, at(u, a, h), block, up)
            stair(t, at(u, b, h), block, down)
            if rake and k > -over:
                stair(t, at(u, a, h - 1), trim, down, True)
                stair(t, at(u, b, h - 1), trim, up, True)
            for v in range(a + 1, b):
                if k >= 0 and u0 <= u <= u1:
                    t.set(at(u, v, h), fill if fill and u in (u0, u1) else AIR)
    if window:
        m = (v0 + v1) // 2
        for u in (u0, u1):
            for v in {m, v0 + v1 - m}:
                pane(t, at(u, v, y + 1), window)


def hip(t, x0, z0, x1, z1, y, roof, over=1, steep=1, cap=None, solid=None):
    """Tejado a cuatro aguas; `steep` > 1 = aguja (filas de bloque `solid` entre las de escaleras). Devuelve la altura de la punta."""
    k, h = -over, y - over
    while x0 + k <= x1 - k and z0 + k <= z1 - k:
        a, b, c, d = x0 + k, z0 + k, x1 - k, z1 - k
        for i in range(steep if k >= 0 else 1):
            if k >= 0:
                t.fill((a, h, b), (c, h, d), AIR)
            for x, z, side in border(a, b, c, d):
                if a == c or b == d:
                    t.set((x, h, z), solid or roof) if i < steep - 1 else slab(t, (x, h, z), roof)
                elif i < steep - 1:
                    t.set((x, h, z), solid or roof)
                else:
                    stair(t, (x, h, z), roof, OPPOSITE[side])
            h += 1
        k += 1
    if cap:
        c, d = (x0 + x1) // 2, (z0 + z1) // 2
        for i, (block, props) in enumerate(cap):
            t.set((c, h - 1 + i, d), block, props)
    return h - 1


def disc(t, cx, cz, r, y, block, hole=-1.0, props=None):
    """Círculo macizo o anillo (`hole` = radio interior que queda libre). `block` puede ser función(x, z)."""
    R = int(r) + 1
    for x in range(cx - R, cx + R + 1):
        for z in range(cz - R, cz + R + 1):
            if hole < math.hypot(x - cx, z - cz) <= r:
                t.set((x, y, z), block(x, z) if callable(block) else block, props)


def cone(t, cx, cz, r, y, h, blocks, curve=1.35):
    """Tejado cónico con caída curva; alterna los bloques por filas."""
    radius = lambda i: r * (1 - i / h) ** curve
    for i in range(h):
        disc(t, cx, cz, max(radius(i), 0.5), y + i, blocks[i % len(blocks)])
        if radius(i + 1) > 1.5:
            disc(t, cx, cz, radius(i + 1) - 1, y + i, AIR)
    return y + h


# ------------------------------------------------------------------------------------------- muros
def relief(t, x0, z0, x1, z1, y0, y1, base, pillar=None, every=5, skip=lambda x, z: False, trim=None):
    """Relieve por fuera del muro: zócalo en talud, contrafuertes desde el centro cada `every` y cornisa en y1."""
    pillar, trim = pillar or base, trim or base
    mx, mz = (x0 + x1) / 2, (z0 + z1) / 2
    corners = {(x0, z0), (x1, z0), (x0, z1), (x1, z1)}
    for x, z, side in border(x0 - 1, z0 - 1, x1 + 1, z1 + 1):
        inward = OPPOSITE[side]
        if skip(x, z):
            continue
        t.set((x, y0, z), base)
        along, middle, a, b = (x, mx, x0, x1) if side in ("north", "south") else (z, mz, z0, z1)
        off = abs(along - middle)
        if along in (a, b) or (off >= every / 2 - 0.5 and round(off + every / 2) % every == 0 and a + 2 < along < b - 2):
            t.fill((x, y0 + 1, z), (x, y1 - 1, z), pillar, {"axis": "y"} if pillar.endswith(("_log", "pillar", "basalt")) else None)
            stair(t, (x, y1, z), trim, inward)
        else:
            stair(t, (x, y0 + 1, z), base, inward)


def battlement(t, x0, z0, x1, z1, y, wall, corbel=True, tall=True, skip=lambda x, z: False):
    """Adarve que vuela 1 bloque: ménsulas en y-1, suelo en y, antepecho en y+1 y merlones en y+2."""
    a, b, c, d = x0 - 1, z0 - 1, x1 + 1, z1 + 1
    for x, z, side in border(a, b, c, d):
        if skip(x, z):
            continue
        if corbel:
            stair(t, (x, y - 1, z), wall, OPPOSITE[side], True)
        t.set((x, y, z), wall)
        t.set((x, y + 1, z), wall)
        i, n = (x - a, c - a) if side in ("north", "south") else (z - b, d - b)
        i = min(i, n - i)
        if tall and (i % 3 != 2):
            t.set((x, y + 2, z), shape(wall, "wall") if i and i % 3 else wall,
                  st(east="none", north="none", south="none", west="none", up=True, waterlogged=False) if i and i % 3 else None)


def pane(t, pos, glass="minecraft:glass_pane"):
    t.set(pos, glass, st(east=False, north=False, south=False, west=False, waterlogged=False) if glass.endswith(("pane", "bars")) else None)


def window(t, x, y, z, side, h=2, glass="minecraft:glass_pane", frame=None, shutters=None, flowers=None, w=1):
    """Ventana de w×h con dintel y alféizar salientes (`frame`), contraventanas o jardinera por fuera."""
    dx, dz = DIRS[side]
    ax, az = (1, 0) if dx == 0 else (0, 1)
    for i in range(w):
        for j in range(h):
            pane(t, (x + ax * i, y + j, z + az * i), glass)
        out = (x + ax * i + dx, z + az * i + dz)
        if frame:
            stair(t, (out[0], y - 1, out[1]), frame, OPPOSITE[side], True)
            stair(t, (out[0], y + h, out[1]), frame, OPPOSITE[side])
        if flowers:
            trapdoor(t, (out[0], y - 1, out[1]), side, flowers, False, True)
            t.set((out[0], y, out[1]), "minecraft:potted_" + ("red_tulip", "oxeye_daisy", "cornflower", "dandelion")[(x + z + i) % 4])
    if shutters:
        for i in (-1, w):
            for j in range(h):
                trapdoor(t, (x + ax * i + dx, y + j, z + az * i + dz), side, shutters)


def cornice(t, x0, z0, x1, z1, y, block):
    """Moldura interior: escaleras invertidas en el encuentro de pared y techo (x0..x1 = hueco interior)."""
    for x, z, side in border(x0, z0, x1, z1):
        if t.free((x, y, z)):
            stair(t, (x, y, z), block, side, True)


def columns(t, block, stairs=None, foot=True, low=3):
    """Basa y capitel a las columnas sueltas de 1×1 hechas de `block`, si hay sitio a los cuatro lados."""
    free = lambda p: t.blocks.get(p, (AIR,))[0] in (AIR, "minecraft:water") and p in t.blocks
    here = {p for p, b in t.blocks.items() if b[0] == block}
    for x, y, z in here:
        if (x, y - 1, z) in here:
            continue
        top = y
        while (x, top + 1, z) in here:
            top += 1
        if top - y < low:
            continue
        for h in ((y, top) if foot else (top,)):
            if all(free((x + dx, h, z + dz)) for dx, dz in DIRS.values()):
                wet = t.blocks[(x + 1, h, z)][0] == "minecraft:water"
                for side, (dx, dz) in DIRS.items():
                    t.set((x + dx, h, z + dz), shape(stairs or block, "stairs"),
                          st(facing=OPPOSITE[side], half="top" if h == top else "bottom", shape="straight", waterlogged=wet))


def chimney(t, x, z, y0, y1, block="minecraft:cobblestone"):
    t.fill((x, y0, z), (x, y1, z), block)
    t.set((x, y1 + 1, z), "minecraft:campfire", st(facing="north", lit=True, signal_fire=False, waterlogged=False))
    for side, (dx, dz) in DIRS.items():
        trapdoor(t, (x + dx, y1 + 1, z + dz), side)


def tent(t, x, z, length, wools, w=5, axis="z", back=True, pole="spruce"):
    """Tienda en A de w bloques de ancho: franjas de lana, faldones, postes y fondo cerrado. La boca mira a z (o x) creciente."""
    at = (lambda i, y, j: (x + i, y, z + j)) if axis == "z" else (lambda i, y, j: (x + j, y, z + i))
    m = w // 2
    for j in range(length):
        for i in range(w):
            top = min(i, w - 1 - i) + 1
            for y in range(1, top + 1):
                t.set(at(i, y, j), wools[j % len(wools)] if y == top or (back and j == 0) else AIR)
        for y in range(m + 2, m + 3):
            t.set(at(m, y, j), AIR)
    fence(t, at(m, m + 2, 0), pole)
    fence(t, at(m, m + 2, length - 1), pole)
    fence(t, at(m, m, length - 1), pole)
    light(t, at(m, m - 1, length - 1), True)


def speckle(t, rng, chance=0.2):
    """Rompe la textura de los muros con un bloque hermano (MIX)."""
    for pos, (block, props, be) in list(t.blocks.items()):
        if block in MIX and rng.random() < chance:
            t.blocks[pos] = (rng.choice(MIX[block]), props, be)


def banner(t, pos, side, color="red"):
    t.set(pos, f"minecraft:{color}_wall_banner", {"facing": side}, {"id": "minecraft:banner"})


# ------------------------------------------------------------------------------------------- repaso final
# Con las piezas jigsaw el juego no recalcula las conexiones al generar el mundo: hay que guardarlas ya hechas.
PARTIAL = re.compile(r"_(slab|stairs|fence|fence_gate|wall|pane|carpet|door|trapdoor|leaves|bed|banner|head|skull|sign|button|pressure_plate|candle|fan|egg|coral|board|rod"
                     r"|cluster|bud|gate|sapling|tulip|daisy|vein|lichen|shelf_mushroom|plant)$"
                     r"|:(air|cave_air|water|lava|ladder|chain|chest|trapped_chest|ender_chest|lantern|soul_lantern|torch|wall_torch|soul_torch|soul_wall_torch|end_rod|iron_bars"
                     r"|campfire|soul_campfire|candle|bell|anvil|lectern|brewing_stand|grindstone|hopper|composter|.*cauldron|.*rail|cobweb|vine|potted_.*|spawner|beacon"
                     r"|conduit|enchanting_table|farmland|dirt_path|fire|soul_fire|wheat|carrots|potatoes|beetroots|nether_wart|poppy|dandelion|cornflower|allium|short_grass|fern"
                     r"|large_fern|tall_grass|seagrass|kelp|kelp_plant|dead_bush|wither_rose|sea_pickle|red_mushroom|brown_mushroom|lily_pad|decorated_pot|flower_pot|stonecutter"
                     r"|melon|pumpkin|carved_pumpkin|jack_o_lantern|barrier|scaffolding|pointed_dripstone|sugar_cane|bamboo|jigsaw|snow|moss_carpet|crimson_roots|warped_roots"
                     r"|crimson_fungus|warped_fungus|.*orchid|azure_bluet|lily_of_the_valley|lilac|peony|.*_bush|sunflower|torchflower|nether_sprouts|waystone|echinacea|ginseng|lavender|mandrake|mint|guidepost|sculk_shrieker|sculk_sensor|heavy_core)$")
STAIRS, WALL = "_stairs", re.compile(r"_wall$")
is_pane = lambda b: b.endswith("_pane") or b == "minecraft:iron_bars"


def solid_side(entry, side):
    """¿El bloque tiene entera la cara que mira a `side`?"""
    name, props = entry[0], dict(entry[1])
    if name.endswith(STAIRS):
        shape_, facing = props.get("shape", "straight"), props["facing"]
        if side == facing:
            return not shape_.startswith("outer")
        return shape_ == "inner_left" and side == OPPOSITE[CLOCKWISE[facing]] or shape_ == "inner_right" and side == CLOCKWISE[facing]
    if name.endswith("_slab"):
        return props.get("type") == "double"
    if name.endswith("_trapdoor"):
        return props.get("open") == "true" and side == OPPOSITE[props["facing"]]
    if name.endswith("_door"):
        return props.get("open") == "false" and side == OPPOSITE[props["facing"]]
    if name == "minecraft:ladder":
        return side == OPPOSITE[props["facing"]]
    return not PARTIAL.search(name)


def finish(t):
    """Une vallas, muros, cristales y esquinas de escalera con sus vecinos."""
    B = t.blocks
    get = lambda p: B.get(p, (AIR, (), None))

    def step(p, side):
        dx, dz = DIRS[side]
        return (p[0] + dx, p[1], p[2] + dz)

    def put(p, **props):
        name, old, be = B[p]
        B[p] = (name, tuple(sorted({**dict(old), **st(**props)}.items())), be)

    for (x, y, z), (name, props, be) in list(B.items()):  # lo que el juego cambiaría o soltaría al tocar un vecino
        if name == "minecraft:dirt_path" and get((x, y + 1, z))[0] != AIR:
            B[(x, y, z)] = ("minecraft:dirt", (), None)
        elif name in ("minecraft:red_mushroom", "minecraft:brown_mushroom") and get((x, y - 1, z))[0] in ("minecraft:grass_block", "minecraft:dirt", "minecraft:coarse_dirt"):
            B[(x, y - 1, z)] = ("minecraft:podzol", (("snowy", "false"),), None)
        elif name.endswith((":lantern", ":soul_lantern", ":chain")) and dict(get((x, y + 1, z))[1]).get("type") == "top":
            put((x, y + 1, z), type="double")
    for p in [p for p, b in B.items() if b[0].endswith(STAIRS)]:
        props = dict(B[p][1])
        f, half = props["facing"], props["half"]

        def other(q):  # orientación de la escalera vecina si es perpendicular y de la misma mitad
            n = get(q)
            d = dict(n[1])
            return d["facing"] if n[0].endswith(STAIRS) and d["half"] == half and d["facing"] not in (f, OPPOSITE[f]) else None

        def distinct(side):
            n = get(step(p, side))
            d = dict(n[1])
            return not (n[0].endswith(STAIRS) and d["facing"] == f and d["half"] == half)

        kind, left = "straight", OPPOSITE[CLOCKWISE[f]]
        back, front = other(step(p, f)), other(step(p, OPPOSITE[f]))
        if back and distinct(OPPOSITE[back]):
            kind = "outer_left" if back == left else "outer_right"
        elif front and distinct(front):
            kind = "inner_left" if front == left else "inner_right"
        put(p, shape=kind)

    gate = lambda n, side: n[0].endswith("_fence_gate") and dict(n[1])["facing"] in (CLOCKWISE[side], OPPOSITE[CLOCKWISE[side]])
    for p, (name, props, be) in list(B.items()):
        if name.endswith("_fence"):
            kin = lambda n: n[0].endswith("_fence") and ("nether_brick" in n[0]) == ("nether_brick" in name)
            put(p, **{s: kin(n) or gate(n, s) or solid_side(n, OPPOSITE[s]) for s in DIRS for n in [get(step(p, s))]})
        elif is_pane(name):
            put(p, **{s: is_pane(n[0]) or bool(WALL.search(n[0])) or solid_side(n, OPPOSITE[s]) for s in DIRS for n in [get(step(p, s))]})
    walls = sorted((p for p, b in B.items() if WALL.search(b[0])), key=lambda p: -p[1])  # de arriba abajo: la altura depende del de encima
    for p in walls:
        above = get((p[0], p[1] + 1, p[2]))
        up_props = dict(above[1])
        over_full = solid_below(above)
        on = {}
        for s in DIRS:
            n = get(step(p, s))
            joined = bool(WALL.search(n[0])) or is_pane(n[0]) or gate(n, s) or solid_side(n, OPPOSITE[s])
            tall = over_full or (WALL.search(above[0]) and up_props[s] != "none") or ((is_pane(above[0]) or above[0].endswith("_fence")) and up_props[s] == "true")
            on[s] = ("tall" if tall else "low") if joined else "none"
        same = all((on[a] == "none") == (on[b] == "none") for a, b in (("north", "south"), ("east", "west")))
        post = not same or all(v == "none" for v in on.values()) or (WALL.search(above[0]) and up_props["up"] == "true")
        if not post:
            tall_line = (on["north"] == on["south"] == "tall") or (on["east"] == on["west"] == "tall")
            post = not tall_line and covers_post(above)
        put(p, up=bool(post), **on)


def solid_below(entry):
    """¿La cara de abajo del bloque tapa todo el muro que hay debajo?"""
    name, props = entry[0], dict(entry[1])
    if name.endswith(STAIRS):
        return props["half"] == "bottom"
    if name.endswith("_slab"):
        return props["type"] != "top"
    if name.endswith("_trapdoor"):
        return props["half"] == "bottom" and props["open"] == "false"
    if name.endswith("carpet"):
        return True
    return not PARTIAL.search(name)


def covers_post(entry):
    """Bloques que se apoyan en el poste central del muro (o la etiqueta wall_post_override: antorchas, carteles, estandartes, placas)."""
    name = entry[0]
    return solid_below(entry) or name.endswith(("lantern", "_fence", "_pane", "torch", "_banner", "_sign", "pressure_plate", "end_rod", "iron_bars", "_candle", ":candle",
                                                "campfire", "chain", "_skull", "_head", "tripwire"))
