#!/usr/bin/env python3
"""
Genera las estructuras de las Tierras del Vacío (plantillas .nbt + JSON de worldgen).

  - Ruinas del Vacío: templo en ruinas, 1 cofre y un generador de Vigías.
  - Atalaya del Vacío: torre de 3 pisos con escaleras de mano, 2 cofres y un generador de Ballesteros.

Dentro de ambas los monstruos aparecen más (spawn_overrides). Los cofres usan
data/mimod/loot_table/chests/*.json (armadura: cuanto más rara, menos probable).

Uso (desde la raíz del proyecto): python3 tools/gen_structures.py
"""
import gzip
import json
import math
import os
import random
import struct

DATA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data", "mimod")
DATA_VERSION = 3955  # Minecraft 1.21.1


# ------------------------------------------------------------------------------------------- NBT mínimo
class Tag:
    def __init__(self, tid, value):
        self.tid, self.value = tid, value


def Byte(v): return Tag(1, v)
def Short(v): return Tag(2, v)
def Int(v): return Tag(3, v)
def Double(v): return Tag(6, v)
def String(v): return Tag(8, v)
def List(tid, items): return Tag(9, (tid, items))
def Compound(d): return Tag(10, d)


def _payload(tag):
    t, v = tag.tid, tag.value
    if t == 1: return struct.pack(">b", v)
    if t == 2: return struct.pack(">h", v)
    if t == 3: return struct.pack(">i", v)
    if t == 6: return struct.pack(">d", v)
    if t == 8:
        b = v.encode("utf-8")
        return struct.pack(">H", len(b)) + b
    if t == 9:
        tid, items = v
        return struct.pack(">bi", tid if items else 0, len(items)) + b"".join(_payload(i) for i in items)
    if t == 10:
        out = b""
        for name, child in v.items():
            n = name.encode("utf-8")
            out += struct.pack(">bH", child.tid, len(n)) + n + _payload(child)
        return out + b"\x00"
    raise ValueError(t)


def write_nbt(path, root):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with gzip.open(path, "wb") as f:
        f.write(struct.pack(">bH", 10, 0) + _payload(root))


def nbt(value):
    """Convierte dict/str/int de Python a etiquetas (int → Int, salvo que ya sea Tag)."""
    if isinstance(value, Tag): return value
    if isinstance(value, dict): return Compound({k: nbt(v) for k, v in value.items()})
    if isinstance(value, str): return String(value)
    if isinstance(value, int): return Int(value)
    raise TypeError(value)


# ------------------------------------------------------------------------------------------- plantilla
class Template:
    def __init__(self, size):
        self.size = size
        self.blocks = {}
        self.entities = []

    def entity(self, pos, entity_id, extra=None):
        """Criatura guardada en la plantilla (no desaparece). {@code extra}: más datos NBT (dict)."""
        data = {"id": String(entity_id), "PersistenceRequired": Byte(1)}
        data.update({k: nbt(v) for k, v in (extra or {}).items()})
        self.entities.append(Compound({
            "pos": List(6, [Double(c + 0.5 if i != 1 else float(c)) for i, c in enumerate(pos)]),
            "blockPos": List(3, [Int(c) for c in pos]),
            "nbt": Compound(data)}))

    def set(self, pos, name, props=None, be=None):
        if all(0 <= pos[i] < self.size[i] for i in range(3)):
            self.blocks[pos] = (name, tuple(sorted((props or {}).items())), be)

    def fill(self, a, b, name, props=None):
        for x in range(min(a[0], b[0]), max(a[0], b[0]) + 1):
            for y in range(min(a[1], b[1]), max(a[1], b[1]) + 1):
                for z in range(min(a[2], b[2]), max(a[2], b[2]) + 1):
                    self.set((x, y, z), name, props)

    def save(self, name):
        palette, blocks = [], []
        index = {}
        for pos, (block, props, be) in sorted(self.blocks.items()):
            key = (block, props)
            if key not in index:
                index[key] = len(palette)
                entry = {"Name": String(block)}
                if props:
                    entry["Properties"] = Compound({k: String(v) for k, v in props})
                palette.append(Compound(entry))
            b = {"pos": List(3, [Int(c) for c in pos]), "state": Int(index[key])}
            if be:
                b["nbt"] = nbt(be)
            blocks.append(Compound(b))
        root = Compound({
            "DataVersion": Int(DATA_VERSION),
            "size": List(3, [Int(c) for c in self.size]),
            "palette": List(10, palette),
            "blocks": List(10, blocks),
            "entities": List(10, self.entities),
        })
        write_nbt(os.path.join(DATA, "structure", name + ".nbt"), root)


def chest(loot, facing="north", water=False):
    return ("minecraft:chest", {"facing": facing, "type": "single", "waterlogged": str(water).lower()},
            {"id": "minecraft:chest", "LootTable": loot})


def spawner(entity):
    return ("minecraft:spawner", None, {
        "id": "minecraft:mob_spawner", "SpawnData": {"entity": {"id": entity}},
        "Delay": Short(20), "MinSpawnDelay": Short(200), "MaxSpawnDelay": Short(500), "SpawnCount": Short(3),
        "MaxNearbyEntities": Short(6), "RequiredPlayerRange": Short(16), "SpawnRange": Short(4)})


BRICKS, STONE, PLANKS, LOG = "mimod:void_stone_bricks", "mimod:void_stone", "mimod:void_planks", "mimod:void_log"
FRAME = "mimod:draconic_obsidian"


# ------------------------------------------------------------------------------------------- ruinas
def void_ruins():
    rng = random.Random(1)
    t = Template((13, 7, 13))
    for x in range(13):
        for z in range(13):
            if rng.random() < 0.92:
                t.set((x, 0, z), BRICKS if rng.random() < 0.7 else STONE)
    # muros rotos: más altos en las esquinas
    for i in range(13):
        for x, z in ((i, 0), (i, 12), (0, i), (12, i)):
            corner = min(i, 12 - i)
            height = max(0, 4 - corner // 2 - rng.randint(0, 2))
            for y in range(1, height + 1):
                if rng.random() < 0.85:
                    t.set((x, y, z), BRICKS if rng.random() < 0.8 else STONE)
    # pilares interiores
    for x, z in ((3, 3), (9, 3), (3, 9), (9, 9)):
        for y in range(1, rng.randint(3, 6) + 1):
            t.set((x, y, z), LOG, {"axis": "y"})
    # altar con el cofre y el generador de vigías
    t.fill((5, 1, 5), (7, 1, 7), BRICKS)
    for corner in ((5, 2, 5), (7, 2, 5), (5, 2, 7), (7, 2, 7)):
        t.set(corner, FRAME)
    name, props, be = chest("mimod:chests/void_ruins", "south")
    t.set((6, 2, 6), name, props, be)
    name, props, be = spawner("mimod:void_watcher")
    t.set((6, 1, 10), name, props, be)
    t.save("void_ruins")


# ------------------------------------------------------------------------------------------- atalaya
def void_watchtower():
    rng = random.Random(2)
    t = Template((9, 19, 9))
    t.fill((0, 0, 0), (8, 0, 8), BRICKS)
    for y in range(1, 16):
        for i in range(1, 8):
            for x, z in ((i, 1), (i, 7), (1, i), (7, i)):
                window = y % 5 in (2, 3) and i == 4 and (x, z) != (4, 1)
                door = (x, z) == (4, 1) and y in (1, 2)
                if not window and not door:
                    t.set((x, y, z), LOG if i in (1, 7) else (BRICKS if rng.random() < 0.85 else STONE),
                          {"axis": "y"} if i in (1, 7) else None)
        t.fill((2, y, 2), (6, y, 6), "minecraft:air")
    for y in (5, 10, 15):
        t.fill((2, y, 2), (6, y, 6), PLANKS)
        t.set((2, y, 6), "minecraft:air")                      # hueco de la escalera
    for y in range(1, 16):
        t.set((2, y, 6), "minecraft:ladder", {"facing": "north", "waterlogged": "false"})
    # almenas
    for i in range(1, 8):
        for x, z in ((i, 1), (i, 7), (1, i), (7, i)):
            if (x + z) % 2 == 0:
                t.set((x, 16, z), BRICKS)
    name, props, be = chest("mimod:chests/void_watchtower", "south")
    t.set((5, 6, 3), name, props, be)
    t.set((4, 16, 4), name, props, be)
    name, props, be = spawner("mimod:void_crossbowman")
    t.set((4, 11, 4), name, props, be)
    t.save("void_watchtower")


# ------------------------------------------------------------------------------------------- utilidades de construcción
WAYSTONE = "mimod:waystone"
AIR = "minecraft:air"


def box_walls(t, a, b, block, props=None):
    """Paredes de una caja (sin suelo ni techo)."""
    for y in range(a[1], b[1] + 1):
        for x in range(a[0], b[0] + 1):
            for z in range(a[2], b[2] + 1):
                if x in (a[0], b[0]) or z in (a[2], b[2]):
                    t.set((x, y, z), block, props)


def put(t, pos, block_tuple):
    name, props, be = block_tuple
    t.set(pos, name, props, be)


def lantern(hanging=False, soul=False):
    return ("minecraft:soul_lantern" if soul else "minecraft:lantern", {"hanging": str(hanging).lower(), "waterlogged": "false"}, None)


# ------------------------------------------------------------------------------------------- mundo normal (básicas)
def traveler_camp():
    """Campamento: tienda de lana, fogata, troncos para sentarse, cofre y una piedra de viaje."""
    t = Template((11, 6, 11))
    for x in range(11):
        for z in range(11):
            t.set((x, 0, z), "minecraft:coarse_dirt" if (x + z) % 3 else "minecraft:dirt_path")
    # tienda en A
    for z in range(1, 6):
        for i, y in enumerate(range(1, 5)):
            wool = "minecraft:white_wool" if z % 2 else "minecraft:red_wool"
            t.set((1 + i, y, z), wool)
            t.set((7 - i, y, z), wool)
        t.fill((2, 1, z), (6, 3, z), AIR)
    t.set((4, 4, 3), "minecraft:red_wool")
    t.fill((2, 1, 5), (6, 3, 5), "minecraft:white_wool")
    t.set((4, 1, 5), AIR)
    put(t, (3, 1, 4), chest("mimod:chests/traveler_camp", "north"))
    t.set((5, 1, 4), "minecraft:red_bed", {"facing": "north", "part": "head", "occupied": "false"})
    t.set((5, 1, 5), AIR)
    t.set((5, 1, 3), "minecraft:red_bed", {"facing": "north", "part": "foot", "occupied": "false"})
    # fogata con troncos
    t.set((5, 1, 8), "minecraft:campfire", {"facing": "north", "lit": "true", "signal_fire": "false", "waterlogged": "false"})
    t.set((3, 1, 8), "minecraft:oak_log", {"axis": "z"})
    t.set((7, 1, 8), "minecraft:oak_log", {"axis": "z"})
    t.set((5, 1, 10), "minecraft:oak_log", {"axis": "x"})
    t.set((9, 1, 2), WAYSTONE)
    t.set((9, 1, 9), "minecraft:barrel", {"facing": "up", "open": "false"})
    t.save("traveler_camp")


def bandit_camp(variant=0):
    """Campamento de bandidos: empalizada rota, 3 tiendas oscuras, fogata, botín robado y el jefe con sus bandidos."""
    S = 17
    rng = random.Random(55 + 1000 * variant)
    t = Template((S, 7, S))
    c = S // 2
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), rng.choice(["minecraft:coarse_dirt", "minecraft:dirt_path", "minecraft:coarse_dirt", "minecraft:gravel"]))
            if (x in (0, S - 1) or z in (0, S - 1)) and rng.random() < 0.7 and not (z == 0 and abs(x - c) <= 1):
                h = rng.choice([2, 3, 3])
                t.fill((x, 1, z), (x, h, z), "minecraft:stripped_spruce_log", {"axis": "y"})
    # tiendas en A (lana negra y marrón)
    for tx, tz in ((2, 2), (10, 2), (2, 10)):
        for z in range(tz, tz + 5):
            for i, y in enumerate(range(1, 4)):
                wool = "minecraft:black_wool" if z % 2 else "minecraft:brown_wool"
                t.set((tx + i, y, z), wool)
                t.set((tx + 4 - i, y, z), wool)
            t.fill((tx + 1, 1, z), (tx + 3, 2, z), AIR)
        t.set((tx + 2, 3, tz + 2), "minecraft:black_wool")
        put(t, (tx + 2, 1, tz + 3), chest("mimod:chests/bandit_camp", "south"))
    # fogata, troncos, barriles y la carreta del botín
    t.set((c, 1, c), "minecraft:campfire", {"facing": "north", "lit": "true", "signal_fire": "false", "waterlogged": "false"})
    for x, z, axis in ((c - 2, c, "z"), (c + 2, c, "z"), (c, c + 2, "x")):
        t.set((x, 1, z), "minecraft:spruce_log", {"axis": axis})
    for x, z in ((12, 11), (13, 11), (12, 12)):
        t.set((x, 1, z), "minecraft:barrel", {"facing": "up", "open": "false"})
    t.fill((11, 1, 13), (14, 1, 14), "minecraft:spruce_planks")
    put(t, (13, 2, 14), chest("mimod:chests/bandit_camp", "north"))
    t.set((14, 1, 9), "minecraft:target", {"power": "0"})
    t.set((c + 3, 1, c - 3), "minecraft:lantern", {"hanging": "false", "waterlogged": "false"})
    # el jefe y su banda
    t.entity((c, 1, c - 2), "mimod:bandit_chief")
    for x, z in ((c - 3, c + 1), (c + 3, c + 1), (4, 13)):
        t.entity((x, 1, z), "mimod:bandit")
    t.save(variant_name("bandit_camp", variant))


def stone_ruin(variant=0):
    """Ruina de piedra: muros rotos con musgo, columnas, cofre bajo los escombros y piedra de viaje."""
    rng = random.Random(21 + 1000 * variant)
    t = Template((13, 7, 13))
    stones = ["minecraft:stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks", "minecraft:cobblestone",
              "minecraft:mossy_cobblestone"]
    for x in range(13):
        for z in range(13):
            if rng.random() < 0.85:
                t.set((x, 0, z), rng.choice(stones))
    for i in range(13):
        for x, z in ((i, 0), (i, 12), (0, i), (12, i)):
            for y in range(1, rng.randint(0, 5) + 1):
                t.set((x, y, z), rng.choice(stones))
    for x, z in ((3, 3), (9, 3), (3, 9), (9, 9)):
        for y in range(1, rng.randint(2, 6) + 1):
            t.set((x, y, z), "minecraft:stone_brick_wall", {"up": "true", "east": "none", "west": "none", "north": "none", "south": "none",
                                                           "waterlogged": "false"})
    t.set((6, 1, 6), WAYSTONE)
    put(t, (6, 1, 10), chest("mimod:chests/stone_ruin", "north"))
    t.set((5, 1, 10), "minecraft:cobweb")
    t.set((2, 1, 2), "minecraft:mossy_cobblestone")
    t.save(variant_name("stone_ruin", variant))


def abandoned_cabin():
    """Cabaña abandonada de abeto: mesa, horno, estantería, telarañas y cofre."""
    t = Template((9, 8, 9))
    t.fill((0, 0, 0), (8, 0, 8), "minecraft:cobblestone")
    t.fill((1, 0, 1), (7, 0, 7), "minecraft:spruce_planks")
    box_walls(t, (1, 1, 1), (7, 3, 7), "minecraft:spruce_planks")
    for x, z in ((1, 1), (7, 1), (1, 7), (7, 7)):
        t.fill((x, 1, z), (x, 3, z), "minecraft:spruce_log", {"axis": "y"})
    t.fill((2, 1, 2), (6, 3, 6), AIR)
    t.set((4, 1, 1), AIR)
    t.set((4, 2, 1), AIR)
    for z in (4,):
        for x in (1, 7):
            t.set((x, 2, z), "minecraft:glass_pane")
    # tejado en escalones de losas
    for level, y in enumerate(range(4, 7)):
        t.fill((level, y, 0), (8 - level, y, 8), "minecraft:spruce_slab", {"type": "bottom", "waterlogged": "false"})
        t.fill((level + 1, y, 1), (7 - level, y, 7), "minecraft:spruce_planks")
    t.set((4, 7, 4), "minecraft:spruce_slab", {"type": "bottom", "waterlogged": "false"})
    t.set((2, 1, 6), "minecraft:crafting_table")
    t.set((3, 1, 6), "minecraft:furnace", {"facing": "north", "lit": "false"})
    t.set((6, 1, 6), "minecraft:bookshelf")
    t.set((6, 2, 6), "minecraft:bookshelf")
    put(t, (6, 1, 3), chest("mimod:chests/abandoned_cabin", "west"))
    put(t, (4, 3, 4), lantern(hanging=True))
    for pos in ((2, 3, 2), (6, 3, 2), (2, 3, 5)):
        t.set(pos, "minecraft:cobweb")
    t.save("abandoned_cabin")


# ------------------------------------------------------------------------------------------- dimensiones (complejas)
def void_fortress():
    """Fortaleza del Vacío: muralla con 4 torres, patio y torre del homenaje de 3 pisos (armería, biblioteca, trono)."""
    rng = random.Random(31)
    S, H = 31, 26
    t = Template((S, H, S))

    def brick():
        return BRICKS if rng.random() < 0.85 else STONE

    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), brick())
    # muralla
    for y in range(1, 8):
        for i in range(S):
            for x, z in ((i, 0), (i, S - 1), (0, i), (S - 1, i)):
                t.set((x, y, z), brick())
    for i in range(0, S, 2):
        for x, z in ((i, 0), (i, S - 1), (0, i), (S - 1, i)):
            t.set((x, 8, z), brick())
    t.fill((14, 1, 0), (16, 4, 0), AIR)                                    # puerta
    t.fill((14, 5, 0), (16, 5, 0), "minecraft:iron_bars")
    # torres de las esquinas (5x5, 12 de alto) con ballesteros
    for cx, cz in ((0, 0), (S - 5, 0), (0, S - 5), (S - 5, S - 5)):
        for y in range(1, 12):
            box_walls(t, (cx, y, cz), (cx + 4, y, cz + 4), LOG if y % 4 == 0 else brick(), {"axis": "y"} if y % 4 == 0 else None)
            t.fill((cx + 1, y, cz + 1), (cx + 3, y, cz + 3), AIR)
        t.fill((cx + 1, 6, cz + 1), (cx + 3, 6, cz + 3), PLANKS)
        t.fill((cx, 12, cz), (cx + 4, 12, cz + 4), BRICKS)
        put(t, (cx + 2, 7, cz + 2), spawner("mimod:void_crossbowman"))
        # entrada desde el patio
        dx = cx + 4 if cx == 0 else cx
        dz = cz + 2
        t.set((dx, 1, dz), AIR)
        t.set((dx, 2, dz), AIR)
    # patio: caminos y faroles
    for i in range(1, S - 1):
        t.set((15, 0, i), FRAME)
    for x, z in ((8, 6), (22, 6), (8, 24), (22, 24)):
        t.fill((x, 1, z), (x, 3, z), LOG, {"axis": "y"})
        put(t, (x, 4, z), lantern(soul=True))
    # torre del homenaje 13x13, 3 pisos
    k0, k1 = 9, 21
    for y in range(1, 22):
        box_walls(t, (k0, y, k0), (k1, y, k1), LOG if (y % 7 == 0) else brick(), {"axis": "y"} if y % 7 == 0 else None)
        t.fill((k0 + 1, y, k0 + 1), (k1 - 1, y, k1 - 1), AIR)
    for y in (7, 14):
        t.fill((k0 + 1, y, k0 + 1), (k1 - 1, y, k1 - 1), PLANKS)
        t.set((k0 + 1, y, k1 - 1), AIR)
    for y in range(1, 21):
        t.set((k0 + 1, y, k1 - 1), "minecraft:ladder", {"facing": "east", "waterlogged": "false"})
    t.fill((k0, 21, k0), (k1, 21, k1), BRICKS)
    for i in range(k0, k1 + 1, 2):
        for x, z in ((i, k0), (i, k1), (k0, i), (k1, i)):
            t.set((x, 22, z), brick())
    t.fill((14, 1, k0), (16, 3, k0), AIR)                                  # puerta del homenaje
    for y in (3, 10, 17):                                                  # ventanas
        for x, z in ((15, k0), (15, k1), (k0, 15), (k1, 15)):
            if y != 3 or z != k0:
                t.set((x, y, z), "minecraft:iron_bars")
    # piso 1: armería
    put(t, (k0 + 2, 1, k0 + 2), chest("mimod:chests/void_fortress", "south"))
    put(t, (k1 - 2, 1, k0 + 2), chest("mimod:chests/void_fortress", "south"))
    for x in range(k0 + 3, k1 - 2, 2):
        t.set((x, 1, k1 - 1), "minecraft:anvil", {"facing": "north"})
    put(t, (15, 1, 15), spawner("mimod:void_watcher"))
    # piso 2: biblioteca
    for x in range(k0 + 1, k1):
        for y in (8, 9):
            if x != k0 + 1:
                t.set((x, y, k1 - 1), "minecraft:bookshelf")
                t.set((x, y, k0 + 1), "minecraft:bookshelf")
    t.set((15, 8, 15), "minecraft:enchanting_table")
    put(t, (k1 - 2, 8, 15), chest("mimod:chests/void_fortress", "west"))
    # piso 3: sala del trono
    t.fill((14, 15, k1 - 3), (16, 15, k1 - 2), FRAME)
    t.set((15, 16, k1 - 2), "minecraft:crying_obsidian")
    put(t, (13, 15, k1 - 2), chest("mimod:chests/void_fortress", "north"))
    put(t, (17, 15, k1 - 2), chest("mimod:chests/void_fortress", "north"))
    put(t, (15, 15, 13), spawner("mimod:crystal_stalker"))
    t.set((15, 22, 15), WAYSTONE)
    t.save("void_fortress")


def dragon_citadel():
    """Ciudadela flotante del Reino del Dragón: isla de piedra del End con muralla, 4 santuarios y templo de 2 pisos."""
    rng = random.Random(41)
    S = 35
    c = S // 2
    t = Template((S, 32, S))
    BASE = 12                                                               # altura del suelo de la ciudadela
    for x in range(S):
        for z in range(S):
            d = math.hypot(x - c, z - c)
            if d > c:
                continue
            depth = int((c - d) * 0.75) + rng.randint(0, 2)                # cono invertido (isla flotante)
            for y in range(max(0, BASE - depth), BASE):
                t.set((x, y, z), "minecraft:end_stone")
            t.set((x, BASE, z), "minecraft:end_stone_bricks" if d < c - 1.5 else "minecraft:purpur_block")
            if c - 1.5 <= d <= c and rng.random() < 0.9:                    # muralla circular
                for y in range(BASE + 1, BASE + 4):
                    t.set((x, y, z), "minecraft:purpur_block")
    for x, z in ((c, 1), (c, S - 2), (1, c), (S - 2, c)):                    # entradas
        t.fill((x - 1, BASE + 1, z - 1), (x + 1, BASE + 3, z + 1), AIR)
    # santuarios con cofre y varilla del End
    for sx, sz in ((7, 7), (S - 8, 7), (7, S - 8), (S - 8, S - 8)):
        for x, z in ((sx - 1, sz - 1), (sx + 1, sz - 1), (sx - 1, sz + 1), (sx + 1, sz + 1)):
            t.fill((x, BASE + 1, z), (x, BASE + 4, z), "minecraft:purpur_pillar", {"axis": "y"})
        t.fill((sx - 1, BASE + 5, sz - 1), (sx + 1, BASE + 5, sz + 1), "minecraft:purpur_slab", {"type": "bottom", "waterlogged": "false"})
        put(t, (sx, BASE + 1, sz), chest("mimod:chests/dragon_citadel", "south"))
        t.set((sx, BASE + 4, sz), "minecraft:end_rod", {"facing": "down"})
    # templo central 11x11, 2 pisos
    a, b = c - 5, c + 5
    for y in range(BASE + 1, BASE + 13):
        box_walls(t, (a, y, a), (b, y, b), "minecraft:purpur_pillar" if y % 6 == 0 else "minecraft:end_stone_bricks",
                  {"axis": "y"} if y % 6 == 0 else None)
        t.fill((a + 1, y, a + 1), (b - 1, y, b - 1), AIR)
    for x, z in ((a, a), (b, a), (a, b), (b, b)):
        t.fill((x, BASE + 1, z), (x, BASE + 13, z), "minecraft:obsidian")
    t.fill((c - 1, BASE + 1, a), (c + 1, BASE + 4, a), AIR)
    t.fill((a + 1, BASE + 7, a + 1), (b - 1, BASE + 7, b - 1), "minecraft:purpur_block")
    t.set((a + 1, BASE + 7, b - 1), AIR)
    for y in range(BASE + 1, BASE + 13):
        t.set((a + 1, y, b - 1), "minecraft:ladder", {"facing": "east", "waterlogged": "false"})
    t.fill((a, BASE + 13, a), (b, BASE + 13, b), "minecraft:purpur_block")
    for i in range(a, b + 1, 2):
        for x, z in ((i, a), (i, b), (a, i), (b, i)):
            t.set((x, BASE + 14, z), "minecraft:end_stone_bricks")
    for y in (BASE + 3, BASE + 9):
        for x, z in ((c, b), (a, c), (b, c)):
            t.set((x, y, z), "minecraft:purple_stained_glass")
    # piso 1: altar con huevo... de bloque de dragón falso (obsidiana llorosa) y 2 cofres
    t.fill((c - 1, BASE + 1, c - 1), (c + 1, BASE + 1, c + 1), "minecraft:obsidian")
    t.set((c, BASE + 2, c), "minecraft:crying_obsidian")
    put(t, (c - 3, BASE + 1, b - 1), chest("mimod:chests/dragon_citadel", "north"))
    put(t, (c + 3, BASE + 1, b - 1), chest("mimod:chests/dragon_citadel", "north"))
    put(t, (c, BASE + 1, c + 3), spawner("minecraft:blaze"))
    # piso 2: tesoro y guardián
    put(t, (c, BASE + 8, c), chest("mimod:chests/dragon_citadel", "south"))
    put(t, (c + 3, BASE + 8, c + 3), spawner("mimod:void_wyvern"))
    for x, z in ((a + 2, a + 2), (b - 2, a + 2), (b - 2, b - 2)):
        t.set((x, BASE + 8, z), "minecraft:end_rod", {"facing": "up"})
    t.set((c, BASE + 14, c), WAYSTONE)
    t.save("dragon_citadel")


def sculk_cathedral():
    """Catedral de Sculk enterrada: nave con columnas, capillas laterales, altar y túnel de entrada."""
    rng = random.Random(51)
    W, H, L = 25, 20, 41
    t = Template((W, H, L))
    wall = lambda: rng.choice(["minecraft:deepslate_bricks", "minecraft:deepslate_bricks", "minecraft:cracked_deepslate_bricks",
                               "minecraft:deepslate_tiles"])
    n0, n1 = 4, W - 5                                                       # nave
    for z in range(6, L):
        for x in range(W):
            t.set((x, 0, z), "minecraft:polished_deepslate" if n0 < x < n1 else wall())
            if rng.random() < 0.15:
                t.set((x, 0, z), "minecraft:sculk")
        for y in range(1, H):
            for x in range(W):
                inside_nave = n0 < x < n1 and y < H - 2 - abs(x - W // 2) // 3
                if inside_nave:
                    t.set((x, y, z), AIR)
                elif x in (0, W - 1) or z in (6, L - 1) or y == H - 1 or not inside_nave:
                    t.set((x, y, z), wall())
    # columnas con sculk y faroles de almas
    for z in range(10, L - 4, 6):
        for x in (n0 + 2, n1 - 2):
            for y in range(1, 11):
                t.set((x, y, z), "minecraft:chiseled_deepslate" if y in (1, 10) else "minecraft:polished_deepslate")
            put(t, (x, 11, z), lantern(soul=True))
            t.set((x, 1, z + 1), "minecraft:sculk")
    # capillas laterales (huecos en los muros) con cofre
    for z in (14, 26):
        for side, cx in ((-1, n0), (1, n1)):
            for d in range(1, 4):
                t.fill((cx + side * d, 1, z - 1), (cx + side * d, 4, z + 1), AIR)
            put(t, (cx + side * 3, 1, z), chest("mimod:chests/sculk_cathedral", "east" if side < 0 else "west"))
            put(t, (cx + side * 3, 4, z), lantern(hanging=True, soul=True))
    # altar al fondo
    cx = W // 2
    t.fill((cx - 3, 1, L - 6), (cx + 3, 1, L - 3), "minecraft:deepslate_tiles")
    t.fill((cx - 1, 2, L - 5), (cx + 1, 2, L - 4), "minecraft:reinforced_deepslate")
    t.set((cx, 3, L - 5), "minecraft:sculk_catalyst", {"bloom": "false"})
    put(t, (cx - 2, 2, L - 4), chest("mimod:chests/sculk_cathedral", "north"))
    put(t, (cx + 2, 2, L - 4), chest("mimod:chests/sculk_cathedral", "north"))
    put(t, (cx, 1, 20), spawner("mimod:sculk_stalker"))
    put(t, (cx, 1, 32), spawner("mimod:echo_archer"))
    t.set((cx, 1, 8), WAYSTONE)
    # portada y túnel de entrada (z 0..6)
    t.fill((cx - 2, 1, 6), (cx + 2, 5, 6), AIR)
    for z in range(0, 6):
        for x in range(cx - 3, cx + 4):
            for y in range(0, 7):
                edge = x in (cx - 3, cx + 3) or y in (0, 6)
                t.set((x, y, z), wall() if edge else AIR)
    t.save("sculk_cathedral")


DUNGEON_PALETTES = [{}, {"minecraft:stone_bricks": "minecraft:deepslate_bricks", "minecraft:mossy_stone_bricks": "minecraft:deepslate_tiles",
                          "minecraft:cracked_stone_bricks": "minecraft:cracked_deepslate_bricks", "minecraft:chiseled_stone_bricks": "minecraft:chiseled_deepslate"},
                     {"minecraft:stone_bricks": "minecraft:polished_blackstone_bricks", "minecraft:mossy_stone_bricks": "minecraft:blackstone",
                      "minecraft:cracked_stone_bricks": "minecraft:cracked_polished_blackstone_bricks", "minecraft:chiseled_stone_bricks": "minecraft:chiseled_polished_blackstone"}]


def variant_name(name, variant):
    return name if variant == 0 else f"{name}_{variant + 1}"


def repaint(t, mapping):
    """Cambia la paleta de una plantilla (para variantes de la misma estructura)."""
    for pos, (block, props, be) in list(t.blocks.items()):
        if block in mapping:
            t.blocks[pos] = (mapping[block], props, be)


def dungeon(variant=0):
    """Mazmorra: sala de ladrillo con columnas y el núcleo en el centro (oleadas de monstruos y cofre final)."""
    rng = random.Random(77)
    H = 9  # 7 bloques libres: caben los jefes grandes (el Rey Cíclope mide 5,2)
    t = Template((15, H, 15))
    bricks = ["minecraft:stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks"]
    for x in range(15):
        for z in range(15):
            t.set((x, 0, z), rng.choice(bricks))
            t.set((x, H - 1, z), rng.choice(bricks))
            edge = x in (0, 14) or z in (0, 14)
            for y in range(1, H - 1):
                t.set((x, y, z), rng.choice(bricks) if edge else AIR)
    for y in (1, 2, 3):
        t.set((7, y, 0), AIR)
    for x, z in ((3, 3), (11, 3), (3, 11), (11, 11)):
        t.fill((x, 1, z), (x, H - 2, z), "minecraft:chiseled_stone_bricks")
        t.set((x, 3, z + (1 if z < 7 else -1)), "minecraft:wall_torch", {"facing": "south" if z < 7 else "north"})
    t.fill((6, 0, 6), (8, 0, 8), "minecraft:polished_blackstone_bricks")
    t.set((7, 1, 7), "mimod:dungeon_core")
    repaint(t, DUNGEON_PALETTES[variant])
    t.save(variant_name("dungeon", variant))


def wizard_tower():
    """Torre del mago: 5 pisos con biblioteca y escalera; arriba, el altar del archimago (sala de 13x13)."""
    rng = random.Random(88)
    S, FLOORS, FH = 15, 5, 7
    H = FLOORS * FH + 9
    t = Template((S, H, S))
    wall = lambda: rng.choice(["minecraft:stone_bricks", "minecraft:stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks"])
    corner = lambda x, z: (x in (0, S - 1)) and (z in (0, S - 1))
    for y in range(FLOORS * FH + 1):
        for x in range(S):
            for z in range(S):
                if corner(x, z):
                    continue
                edge = x in (0, S - 1) or z in (0, S - 1) or (x in (1, S - 2) and z in (1, S - 2))
                floor = y % FH == 0
                t.set((x, y, z), wall() if edge else ("minecraft:dark_oak_planks" if floor and y else "minecraft:polished_andesite" if floor else AIR))
    for f in range(FLOORS):
        y0 = f * FH
        for x, z in ((7, 0), (0, 7), (S - 1, 7)):                           # ventanas
            t.set((x, y0 + 3, z), "minecraft:blue_stained_glass_pane" if x == 7 else "minecraft:blue_stained_glass")
        if f < FLOORS - 1:                                                  # escalera de mano en la esquina
            for y in range(y0 + 1, y0 + FH + 1):
                t.set((2, y, S - 2), "minecraft:ladder", {"facing": "north", "waterlogged": "false"})
        t.set((7, y0 + 5, 7), "minecraft:lantern", {"hanging": "true", "waterlogged": "false"})
        if 0 < f < FLOORS - 1:                                              # pisos intermedios: biblioteca, cofres, guardianes
            for x in range(3, 12):
                if x != 7:
                    t.fill((x, y0 + 1, 2), (x, y0 + 3, 2), "minecraft:bookshelf")
            put(t, (11, y0 + 1, 11), chest("mimod:chests/wizard_tower", "west"))
            t.set((7, y0 + 1, 10), "minecraft:enchanting_table" if f == 1 else "minecraft:lectern", {"facing": "north", "has_book": "false", "powered": "false"} if f != 1 else None)
            put(t, (4, y0 + 1, 7), spawner("mimod:void_sorcerer" if f == 2 else "minecraft:witch"))
    t.fill((7, 1, 0), (7, 3, 0), AIR)                                       # puerta
    t.fill((6, 1, 0), (6, 3, 0), wall())
    top = (FLOORS - 1) * FH
    t.fill((1, top + 1, 1), (S - 2, top + FH - 1, S - 2), AIR)
    for x, z in ((1, 1), (S - 2, 1), (1, S - 2), (S - 2, S - 2)):
        t.fill((x, top + 1, z), (x, top + FH - 1, z), "minecraft:chiseled_stone_bricks")
    t.set((7, top + 1, 7), "mimod:mage_altar")
    t.set((7, top, 7), "minecraft:gold_block")
    # tejado cónico azul
    roof = FLOORS * FH
    for i in range(9):
        a, b = i, S - 1 - i
        if a > b:
            break
        for x in range(a, b + 1):
            for z in range(a, b + 1):
                if x in (a, b) or z in (a, b):
                    t.set((x, roof + i, z), "minecraft:blue_terracotta" if i % 2 else "minecraft:light_blue_terracotta")
    t.set((7, roof + 8, 7), "minecraft:end_rod", {"facing": "up"})
    t.save("wizard_tower")


VOID_WOOD = ("mimod:void_planks", "mimod:void_log")


def void_shipwreck():
    """Barco hundido del vacío: casco roto de madera del vacío con mástil y 3 cofres anegados (el interior se queda con agua)."""
    rng = random.Random(91)
    W, H, L = 9, 12, 23
    t = Template((W, H, L))
    c = W // 2
    for z in range(L):
        half = 4 if 3 < z < L - 4 else (3 if 1 < z < L - 2 else 2)
        for x in range(c - half, c + half + 1):
            if rng.random() < 0.1:
                continue                                                    # agujeros del casco
            t.set((x, 0, z), "mimod:void_planks")
            if x in (c - half, c + half) or z in (0, L - 1):
                for y in range(1, 4 if z < L - 5 else 6):
                    if rng.random() > 0.12:
                        t.set((x, y, z), "mimod:void_planks")
        if z % 4 == 2:
            t.set((c, 0, z), "mimod:void_log", {"axis": "z"})
    t.fill((c - 3, 5, L - 5), (c + 3, 5, L - 2), "mimod:void_planks")    # popa con cubierta
    for y in range(1, 11):
        t.set((c, y, 8), "mimod:void_log", {"axis": "y"})                  # mástil
    t.fill((c - 3, 8, 8), (c + 3, 8, 8), "mimod:void_log", {"axis": "x"})
    t.fill((c - 3, 9, 9), (c + 2, 10, 9), "minecraft:purple_wool")        # vela rota
    put(t, (c, 1, 3), chest("mimod:chests/void_shipwreck", "south", water=True))
    put(t, (c - 2, 1, L - 4), chest("mimod:chests/void_shipwreck", "north", water=True))
    put(t, (c + 2, 1, L - 4), chest("mimod:chests/void_shipwreck", "north", water=True))
    t.set((c, 1, 12), "minecraft:sea_lantern")
    t.set((c, 6, L - 3), "minecraft:sea_lantern")
    t.save("void_shipwreck")


def sunken_temple():
    """Templo submarino: pirámide escalonada de prismarina oscura y piedra del vacío, con sala central y 4 cofres anegados."""
    rng = random.Random(93)
    S, H = 21, 13
    t = Template((S, H, S))
    c = S // 2
    stone = lambda: rng.choice(["minecraft:dark_prismarine", "minecraft:dark_prismarine", "minecraft:prismarine_bricks", BRICKS])
    for level in range(6):
        a, b = level * 2, S - 1 - level * 2
        for y in (level * 2, level * 2 + 1):
            for x in range(a, b + 1):
                for z in range(a, b + 1):
                    inner = a + 2 <= x <= b - 2 and a + 2 <= z <= b - 2
                    if x in (a, b) or z in (a, b) or y == 0 or (y == level * 2 + 1 and not inner):
                        t.set((x, y, z), stone())
    t.fill((c - 1, 1, 0), (c + 1, 3, 4), AIR)                              # entrada (queda con agua al no fijar bloques)
    for x in (c - 1, c, c + 1):
        for y in (1, 2, 3):
            for z in range(0, 5):
                t.blocks.pop((x, y, z), None)
    for x, z in ((4, 4), (S - 5, 4), (4, S - 5), (S - 5, S - 5)):
        t.fill((x, 1, z), (x, 4, z), "minecraft:prismarine_bricks")
        t.set((x, 5, z), "minecraft:sea_lantern")
    t.fill((c - 1, 0, c - 1), (c + 1, 0, c + 1), "minecraft:gold_block")
    t.set((c, 1, c), "minecraft:conduit", {"waterlogged": "true"})
    for x, z, f in ((c - 3, c, "east"), (c + 3, c, "west"), (c, c - 3, "south"), (c, c + 3, "north")):
        put(t, (x, 1, z), chest("mimod:chests/sunken_temple", f, water=True))
    t.set((c, H - 1, c), "minecraft:sea_lantern")
    t.save("sunken_temple")


# ------------------------------------------------------------------------------------------- aventuras (cielo, enanos, pozo, geoda, bastión)
def wind_temple():
    """Templo del viento: plataforma de nubes con columnas de cuarzo, techo abierto y cofres."""
    S, H = 17, 12
    t = Template((S, H, S))
    c = S // 2
    for x in range(S):
        for z in range(S):
            d = math.hypot(x - c, z - c)
            if d <= 8.4:
                t.set((x, 0, z), "mimod:cloud")
            if d <= 6.4:
                t.set((x, 1, z), "minecraft:smooth_quartz" if (x + z) % 2 else "minecraft:quartz_bricks")
    for a in range(8):
        x, z = c + round(5.5 * math.cos(a * math.pi / 4)), c + round(5.5 * math.sin(a * math.pi / 4))
        t.fill((x, 2, z), (x, 8, z), "minecraft:quartz_pillar", {"axis": "y"})
        t.set((x, 9, z), "minecraft:chiseled_quartz_block")
    for x in range(S):
        for z in range(S):
            if 4.6 <= math.hypot(x - c, z - c) <= 6.4:
                t.set((x, 10, z), "minecraft:smooth_quartz_slab", {"type": "bottom", "waterlogged": "false"})
    t.fill((c - 1, 2, c - 1), (c + 1, 2, c + 1), "minecraft:quartz_bricks")
    t.set((c, 3, c), "minecraft:beacon")
    for x, z, f in ((c - 3, c, "east"), (c + 3, c, "west"), (c, c + 3, "north")):
        put(t, (x, 2, z), chest("mimod:chests/wind_temple", f))
    put(t, (c, 2, c - 3), spawner("mimod:roc"))
    t.save("wind_temple")


def dwarf_city():
    """Ciudad enana: gran sala de pizarra con forjas, casas, lava y tres herreros enanos."""
    W, H = 27, 10
    t = Template((W, H, W))
    for x in range(W):
        for z in range(W):
            t.set((x, 0, z), "minecraft:polished_deepslate" if (x + z) % 4 else "minecraft:deepslate_tiles")
            t.set((x, H - 1, z), "minecraft:deepslate_bricks")
            for y in range(1, H - 1):
                edge = x in (0, W - 1) or z in (0, W - 1)
                t.set((x, y, z), "minecraft:deepslate_bricks" if edge else AIR)
    for i in range(3, W - 3, 6):
        for x, z in ((i, 3), (i, W - 4)):
            t.fill((x, 1, z), (x, H - 2, z), "minecraft:chiseled_deepslate")
            put(t, (x, H - 2, z + (1 if z < W // 2 else -1)), lantern(hanging=True))
    c = W // 2
    # canal de lava en cruz, con rejas por encima
    for i in range(2, W - 2):
        if abs(i - c) > 2:
            t.set((i, 0, c), "minecraft:lava", {"level": "0"})
            t.set((i, 1, c), "minecraft:iron_bars", {"east": "true", "west": "true", "north": "false", "south": "false", "waterlogged": "false"})
    # tres forjas, cada una con su herrero
    for fx, fz in ((5, 6), (c, 6), (W - 6, 6)):
        t.fill((fx - 1, 1, fz), (fx + 1, 1, fz), "minecraft:blast_furnace", {"facing": "south", "lit": "true"})
        t.set((fx, 2, fz), "minecraft:smithing_table")
        t.set((fx, 1, fz + 2), "minecraft:anvil", {"facing": "north"})
        t.entity((fx, 1, fz + 3), "mimod:dwarf_smith")
    # casas
    for hx in (3, 10, 17):
        hz = W - 8
        box_walls(t, (hx, 1, hz), (hx + 5, 4, hz + 5), "minecraft:polished_blackstone_bricks")
        t.fill((hx, 5, hz), (hx + 5, 5, hz + 5), "minecraft:deepslate_tile_slab", {"type": "bottom", "waterlogged": "false"})
        t.set((hx + 2, 1, hz), AIR)
        t.set((hx + 2, 2, hz), AIR)
        put(t, (hx + 2, 1, hz + 4), chest("mimod:chests/dwarf_city", "north"))
        put(t, (hx + 4, 3, hz + 4), lantern())
    for y in (1, 2, 3):
        t.set((c, y, 0), AIR)
    t.save("dwarf_city")


def wishing_well():
    """Pozo de los deseos: anillo de piedra, techo de madera y el pozo en el centro."""
    t = Template((7, 6, 7))
    t.fill((0, 0, 0), (6, 0, 6), "minecraft:cobblestone")
    for x in range(1, 6):
        for z in range(1, 6):
            if x in (1, 5) or z in (1, 5):
                t.set((x, 1, z), "minecraft:stone_bricks")
            else:
                t.set((x, 1, z), "minecraft:water", {"level": "0"})
    t.set((3, 1, 3), "mimod:wishing_well")
    for x, z in ((1, 1), (5, 1), (1, 5), (5, 5)):
        t.fill((x, 2, z), (x, 3, z), "minecraft:oak_fence", {"east": "false", "west": "false", "north": "false", "south": "false", "waterlogged": "false"})
    t.fill((1, 4, 1), (5, 4, 5), "minecraft:spruce_slab", {"type": "bottom", "waterlogged": "false"})
    t.fill((2, 5, 2), (4, 5, 4), "minecraft:spruce_slab", {"type": "bottom", "waterlogged": "false"})
    put(t, (3, 3, 3), lantern(hanging=True))
    t.save("wishing_well")


def crystal_geode():
    """Geoda gigante: cáscara de basalto y calcita, cristales que dan luz y el corazón del gólem guardián."""
    R = 10
    S = 2 * R + 1
    rng = random.Random(55)
    t = Template((S, S, S))
    for x in range(S):
        for y in range(S):
            for z in range(S):
                d = math.dist((x, y * 1.2, z), (R, R * 1.2, R))
                if d > R + 0.5:
                    continue
                if d > R - 1:
                    t.set((x, y, z), "minecraft:smooth_basalt")
                elif d > R - 2:
                    t.set((x, y, z), "minecraft:calcite")
                elif d > R - 3:
                    t.set((x, y, z), "mimod:glow_crystal" if rng.random() < 0.18 else "minecraft:amethyst_block")
                else:
                    t.set((x, y, z), AIR)
    for _ in range(40):
        x, y, z = rng.randrange(S), rng.randrange(3, S - 3), rng.randrange(S)
        if t.blocks.get((x, y, z), (None,))[0] == AIR and t.blocks.get((x, y - 1, z), (None,))[0] in ("minecraft:amethyst_block", "mimod:glow_crystal"):
            t.set((x, y, z), "minecraft:amethyst_cluster", {"facing": "up", "waterlogged": "false"})
    floor = next(y for y in range(S) if t.blocks.get((R, y, R), (None,))[0] == AIR)
    t.fill((R - 1, floor, R - 1), (R + 1, floor, R + 1), "minecraft:amethyst_block")
    t.set((R, floor + 1, R), "mimod:crystal_heart")
    put(t, (R + 3, floor, R), chest("mimod:chests/crystal_geode", "west"))
    t.save("crystal_geode")


def grand_castle():
    """Castillo gigante: muralla con 4 torres, patio y torre del homenaje con el trono del Emperador del Castillo."""
    S, WALL, TOWER, KEEP = 63, 12, 22, 20
    rng = random.Random(88)
    t = Template((S, TOWER + 2, S))
    bricks = ["minecraft:stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks"]
    stone = lambda: rng.choices(bricks, (75, 15, 10))[0]
    # suelo de todo el castillo y aire en el patio (limpia el terreno)
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), "minecraft:cobblestone" if rng.random() < 0.3 else "minecraft:stone_bricks")
            for y in range(1, 8):
                t.set((x, y, z), AIR)
    # muralla de 2 de grueso con almenas
    for i in range(S):
        for x, z in ((i, 0), (i, 1), (i, S - 1), (i, S - 2), (0, i), (1, i), (S - 1, i), (S - 2, i)):
            for y in range(1, WALL):
                t.set((x, y, z), stone())
        for x, z in ((i, 0), (i, S - 1), (0, i), (S - 1, i)):
            if i % 2 == 0:
                t.set((x, WALL, z), "minecraft:stone_bricks")
    # puerta norte
    c = S // 2
    t.fill((c - 2, 1, 0), (c + 2, 7, 1), AIR)
    t.fill((c - 3, 8, 0), (c + 3, 8, 1), "minecraft:chiseled_stone_bricks")
    # torres de las esquinas (9x9, huecas, con cofres y escalera de mano)
    for x0, z0 in ((0, 0), (S - 9, 0), (0, S - 9), (S - 9, S - 9)):
        for x in range(x0, x0 + 9):
            for z in range(z0, z0 + 9):
                edge = x in (x0, x0 + 8) or z in (z0, z0 + 8)
                for y in range(1, TOWER):
                    t.set((x, y, z), stone() if edge or y in (WALL, TOWER - 1) else AIR)
                if edge and (x + z) % 2 == 0:
                    t.set((x, TOWER, z), "minecraft:stone_bricks")
        cx, cz = x0 + 4, z0 + 4
        for y in range(1, TOWER):
            t.set((cx, y, cz), "minecraft:ladder", {"facing": "north", "waterlogged": "false"})
            t.set((cx, y, cz + 1), "minecraft:stone_bricks")
        for y in (1, WALL + 1):
            put(t, (cx + 2, y, cz - 2), chest("mimod:chests/grand_castle", "south"))
        # entrada de la torre desde el patio
        dx = x0 + 8 if x0 == 0 else x0
        dz = z0 + 8 if z0 == 0 else z0
        t.fill((dx, 1, cz), (dx, 3, cz), AIR)
        t.fill((cx, 1, dz), (cx, 3, dz), AIR)
    # torre del homenaje (25x25) con la sala del trono
    k0, k1 = c - 12, c + 12
    for x in range(k0, k1 + 1):
        for z in range(k0, k1 + 1):
            edge = x in (k0, k1) or z in (k0, k1)
            t.set((x, 0, z), "minecraft:polished_deepslate" if not edge else "minecraft:stone_bricks")
            for y in range(1, KEEP):
                t.set((x, y, z), stone() if edge or y == KEEP - 1 else AIR)
            if edge and (x + z) % 2 == 0:
                t.set((x, KEEP, z), "minecraft:stone_bricks")
    t.fill((c - 2, 1, k0), (c + 2, 6, k0), AIR)
    # alfombra hasta el trono, columnas y luces
    t.fill((c - 1, 0, k0 + 1), (c + 1, 0, c - 3), "minecraft:red_concrete")
    for x, z in ((k0 + 4, k0 + 4), (k1 - 4, k0 + 4), (k0 + 4, k1 - 4), (k1 - 4, k1 - 4)):
        t.fill((x, 1, z), (x, KEEP - 2, z), "minecraft:chiseled_stone_bricks")
        t.set((x, KEEP - 3, z + (1 if z < c else -1)), "minecraft:wall_torch", {"facing": "south" if z < c else "north"})
    for x in range(k0 + 2, k1 - 1, 4):
        for z, f in ((k0 + 1, "south"), (k1 - 1, "north")):
            t.set((x, 8, z), "minecraft:wall_torch", {"facing": f})
    t.fill((c - 2, 0, c - 2), (c + 2, 0, c + 2), "minecraft:gold_block")
    t.set((c, 1, c), "mimod:castle_throne")
    for x, z, f in ((k0 + 2, k1 - 2, "north"), (k1 - 2, k1 - 2, "north")):
        put(t, (x, 1, z), chest("mimod:chests/grand_castle", f))
    t.save("grand_castle")


def piglin_fortress():
    """Bastión mejorado: torre de piedra negra con oro, cofres y el trono del Rey Piglin arriba."""
    S, H = 21, 18
    rng = random.Random(66)
    t = Template((S, H, S))
    bricks = ["minecraft:polished_blackstone_bricks", "minecraft:cracked_polished_blackstone_bricks", "minecraft:gilded_blackstone"]
    for x in range(S):
        for z in range(S):
            for y in range(0, H - 4):
                edge = x in (0, S - 1) or z in (0, S - 1)
                if y == 0 or edge or y in (6, 12):
                    t.set((x, y, z), rng.choices(bricks, (70, 25, 5))[0])
                else:
                    t.set((x, y, z), AIR)
    # escalera de caracol en una esquina
    for y in range(1, H - 4):
        a = y % 4
        x, z = ((2, 2), (3, 2), (3, 3), (2, 3))[a]
        t.set((x, y, z), "minecraft:blackstone")
        for dy in (1, 2):
            if y + dy in (6, 12):
                t.set((x, y + dy, z), AIR)
    t.fill((2, 6, 2), (4, 6, 4), AIR)
    t.fill((2, 12, 2), (4, 12, 4), AIR)
    for y in (1, 7):
        for x, z, f in ((S - 3, S - 3, "north"), (S - 3, 3, "south"), (3, S - 3, "east")):
            put(t, (x, y, z), chest("mimod:chests/piglin_fortress", f))
    for y in range(1, 4):
        t.set((S // 2, y, 0), AIR)
    c = S // 2
    # azotea con almenas, oro y el trono
    for i in range(S):
        for x, z in ((i, 0), (i, S - 1), (0, i), (S - 1, i)):
            if i % 2 == 0:
                t.set((x, H - 4, z), "minecraft:polished_blackstone_bricks")
    t.fill((c - 2, 13, c - 2), (c + 2, 13, c + 2), "minecraft:gold_block")
    t.set((c, 14, c), "mimod:piglin_throne")
    for x, z in ((c - 3, c - 3), (c + 3, c - 3), (c - 3, c + 3), (c + 3, c + 3)):
        t.fill((x, 13, z), (x, 15, z), "minecraft:polished_blackstone_wall",
               {"east": "none", "west": "none", "north": "none", "south": "none", "up": "true", "waterlogged": "false"})
        put(t, (x, 16, z), lantern(soul=True))
    t.fill((c - 1, 1, c - 1), (c + 1, 1, c + 1), "minecraft:magma_block")
    t.save("piglin_fortress")


# ------------------------------------------------------------------------------------------- torres de jefe por bioma
TOWER_PALETTES = {
    # bioma: (suelo, muro, muro2, columna, tejado, luz)
    "desert": ("minecraft:smooth_sandstone", "minecraft:cut_sandstone", "minecraft:chiseled_sandstone", "minecraft:smooth_red_sandstone",
               "minecraft:red_sandstone", "minecraft:lantern"),
    "snow": ("minecraft:packed_ice", "minecraft:stone_bricks", "minecraft:snow_block", "minecraft:blue_ice", "minecraft:spruce_planks", "minecraft:lantern"),
    "jungle": ("minecraft:mossy_cobblestone", "minecraft:mossy_stone_bricks", "minecraft:cobblestone", "minecraft:jungle_log",
               "minecraft:jungle_planks", "minecraft:lantern"),
    "swamp": ("minecraft:mud_bricks", "minecraft:mud_bricks", "minecraft:packed_mud", "minecraft:mangrove_log", "minecraft:dark_oak_planks",
              "minecraft:soul_lantern"),
    "mountain": ("minecraft:polished_andesite", "minecraft:stone_bricks", "minecraft:cracked_stone_bricks", "minecraft:polished_diorite",
                 "minecraft:deepslate_tiles", "minecraft:lantern"),
    "ocean": ("minecraft:prismarine_bricks", "minecraft:prismarine", "minecraft:dark_prismarine", "minecraft:prismarine_bricks",
              "minecraft:dark_prismarine", "minecraft:sea_lantern"),
    "savanna": ("minecraft:terracotta", "minecraft:orange_terracotta", "minecraft:acacia_planks", "minecraft:acacia_log",
                "minecraft:acacia_planks", "minecraft:lantern"),
    "forest": ("minecraft:cobblestone", "minecraft:stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:oak_log",
               "minecraft:spruce_planks", "minecraft:lantern"),
}


def biome_tower(key):
    """Arena amurallada de 17x17 con el altar del jefe en el centro y una torre de 4 pisos en la esquina con cofres."""
    floor, wall, wall2, column, roof, light = TOWER_PALETTES[key]
    water = key == "ocean"
    rng = random.Random(sum(map(ord, key)))
    S, H = 17, 22
    t = Template((S, H, S))
    fill_air = "minecraft:water" if water else AIR
    air_props = {"level": "0"} if water else None
    axis = {"axis": "y"} if column.endswith("_log") else None
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), floor)
            edge = x in (0, S - 1) or z in (0, S - 1)
            for y in range(1, 5):
                if edge:
                    if y < 4 or (x + z) % 2 == 0:
                        t.set((x, y, z), wall if rng.random() < 0.8 else wall2)
                elif not (x >= S - 7 and z >= S - 7):
                    t.set((x, y, z), fill_air, air_props)
    for y in (1, 2, 3):
        t.set((S // 2, y, 0), fill_air, air_props)
    # torre en la esquina (6x6, 4 pisos)
    a, b = S - 7, S - 1
    for y in range(1, H - 2):
        for x in range(a, b + 1):
            for z in range(a, b + 1):
                corner = x in (a, b) and z in (a, b)
                if x in (a, b) or z in (a, b):
                    t.set((x, y, z), column if corner else (wall if rng.random() < 0.85 else wall2), axis if corner else None)
                else:
                    t.set((x, y, z), fill_air, air_props)
        if y % 5 == 0:
            t.fill((a + 1, y, a + 1), (b - 1, y, b - 1), roof)
            t.set((a + 1, y, b - 1), fill_air, air_props)
            put(t, (b - 2, y + 1, b - 2), chest(f"mimod:chests/biome_tower_{key}", "north", water))
    for y in range(1, H - 2):
        t.set((a + 1, y, b - 1), "minecraft:ladder", {"facing": "west", "waterlogged": str(water).lower()})
    for y in (1, 2):
        t.set((a, y, a + 3), fill_air, air_props)
    for x in range(a, b + 1):
        for z in range(a, b + 1):
            if (x in (a, b) or z in (a, b)) and (x + z) % 2 == 0:
                t.set((x, H - 2, z), wall)
    t.fill((a + 1, H - 3, a + 1), (b - 1, H - 3, b - 1), roof)
    t.set((a + 1, H - 3, b - 1), fill_air, air_props)
    # altar del jefe en el centro
    c = (S - 7) // 2 + 1
    t.fill((c - 1, 0, c - 1), (c + 1, 0, c + 1), wall2)
    t.set((c, 1, c), "mimod:boss_altar")
    for x, z in ((1, 1), (1, S - 2), (S - 2, 1)):
        t.set((x, 1, z), column, axis)
        t.set((x, 2, z), light, None if light == "minecraft:sea_lantern" else {"hanging": "false", "waterlogged": str(water).lower()})
    t.save(f"biome_tower_{key}")


# ------------------------------------------------------------------------------------------- jefes del cielo
def cherry_pagoda():
    """Pagoda de cerezo de 3 pisos: el altar del Guardián en la planta baja y cofres arriba (se sube por escaleras de mano)."""
    S, H = 15, 20
    t = Template((S, H, S))
    c = S // 2
    t.fill((0, 0, 0), (S - 1, 0, S - 1), "minecraft:polished_andesite")
    t.fill((1, 0, 1), (S - 2, 0, S - 2), "minecraft:cherry_planks")
    tiers = [(2, 1, 5), (4, 7, 4), (5, 12, 3)]          # (margen, piso, alto)
    for n, (m, y0, h) in enumerate(tiers):
        a, b = m, S - 1 - m
        for y in range(y0, y0 + h):
            for x in range(a, b + 1):
                for z in range(a, b + 1):
                    if x in (a, b) or z in (a, b):
                        corner = x in (a, b) and z in (a, b)
                        window = not corner and y == y0 + 2 and (x + z) % 3 == 0
                        t.set((x, y, z), "minecraft:cherry_log" if corner else (AIR if window else "minecraft:cherry_planks"),
                              {"axis": "y"} if corner else None)
                    else:
                        t.set((x, y, z), AIR)
        # tejado con alero rosa
        t.fill((a - 1, y0 + h, a - 1), (b + 1, y0 + h, b + 1), "minecraft:pink_terracotta")
        for x, z in ((a - 1, a - 1), (a - 1, b + 1), (b + 1, a - 1), (b + 1, b + 1)):
            t.set((x, y0 + h + 1, z), "minecraft:cherry_leaves", {"persistent": "true", "distance": "1", "waterlogged": "false"})
            put(t, (x, y0 + h - 1, z), lantern(hanging=True))
        if n > 0:
            put(t, (a + 1, y0, b - 1), chest("mimod:chests/biome_tower_sky_gardens", "east"))
    # puerta, escaleras de mano entre pisos y aguja
    for y in (1, 2, 3):
        t.set((c, y, 2), AIR)
    for (m, y0, h), (m2, _, _) in zip(tiers, tiers[1:]):
        x = m2 + 1
        for y in range(y0, y0 + h + 1):
            t.set((x, y, c), "minecraft:ladder", {"facing": "east", "waterlogged": "false"})
    t.fill((c, 16, c), (c, 18, c), "minecraft:cherry_log", {"axis": "y"})
    put(t, (c, 19, c), lantern())
    t.fill((c - 1, 0, c - 1), (c + 1, 0, c + 1), "minecraft:chiseled_stone_bricks")
    t.set((c, 1, c), "mimod:boss_altar")
    t.save("biome_tower_sky_gardens")


def ice_fortress():
    """Fortaleza de hielo: muralla con almenas, 4 torres en las esquinas con cofres y el altar de la Reina en el patio."""
    S, H = 19, 14
    t = Template((S, H, S))
    c = S // 2
    rng = random.Random(77)
    t.fill((0, 0, 0), (S - 1, 0, S - 1), "minecraft:packed_ice")
    for x in range(S):
        for z in range(S):
            if x in (0, S - 1) or z in (0, S - 1):
                for y in range(1, 6):
                    t.set((x, y, z), "minecraft:blue_ice" if rng.random() < 0.3 else "minecraft:packed_ice")
                if (x + z) % 2 == 0:
                    t.set((x, 6, z), "minecraft:snow_block")
    for y in (1, 2, 3):
        t.set((c, y, 0), AIR)
    for tx, tz, face in ((0, 0, "south"), (S - 5, 0, "south"), (0, S - 5, "north"), (S - 5, S - 5, "north")):
        for y in range(1, 11):
            for x in range(tx, tx + 5):
                for z in range(tz, tz + 5):
                    edge = x in (tx, tx + 4) or z in (tz, tz + 4)
                    t.set((x, y, z), ("minecraft:blue_ice" if y % 4 == 0 else "minecraft:packed_ice") if edge else AIR)
        t.fill((tx, 11, tz), (tx + 4, 11, tz + 4), "minecraft:snow_block")
        for x, z in ((tx, tz), (tx + 4, tz), (tx, tz + 4), (tx + 4, tz + 4)):
            t.set((x, 12, z), "minecraft:ice")
        door_x, door_z = (tx + 2, tz + 4) if tz == 0 else (tx + 2, tz)
        for y in (1, 2):
            t.set((door_x, y, door_z), AIR)
        put(t, (tx + 2, 1, tz + 2), chest("mimod:chests/biome_tower_frost_spires", face))
        put(t, (tx + 1, 1, tz + 1), lantern(soul=True))
    # patio: estatuas de hielo y el altar
    for x, z in ((c - 4, c - 4), (c + 4, c - 4), (c - 4, c + 4), (c + 4, c + 4)):
        t.fill((x, 1, z), (x, 3, z), "minecraft:blue_ice")
        put(t, (x, 4, z), lantern(soul=True))
    t.fill((c - 1, 0, c - 1), (c + 1, 0, c + 1), "minecraft:blue_ice")
    t.set((c, 1, c), "mimod:boss_altar")
    t.save("biome_tower_frost_spires")


# ------------------------------------------------------------------------------------------- aldea medieval
def villager(t, pos, profession=None):
    data = {"VillagerData": {"profession": profession or "minecraft:none", "level": 2, "type": "minecraft:plains"}, "Xp": 1} if profession else {}
    t.entity(pos, "minecraft:villager", data)


def door(t, pos, facing):
    for half, dy in (("lower", 0), ("upper", 1)):
        t.set((pos[0], pos[1] + dy, pos[2]), "minecraft:spruce_door",
              {"facing": facing, "half": half, "hinge": "left", "open": "false", "powered": "false"})


def bed(t, head, facing, color="red"):
    dx, dz = {"north": (0, 1), "south": (0, -1), "east": (-1, 0), "west": (1, 0)}[facing]
    t.set(head, f"minecraft:{color}_bed", {"facing": facing, "part": "head", "occupied": "false"})
    t.set((head[0] + dx, head[1], head[2] + dz), f"minecraft:{color}_bed", {"facing": facing, "part": "foot", "occupied": "false"})


def building(t, x0, z0, w, d, floors=1, door_at=None, door_facing="north", wall="minecraft:white_terracotta",
             beam="minecraft:dark_oak_log", roof="minecraft:dark_oak", base="minecraft:cobblestone"):
    """Casa de entramado: zócalo de piedra, paredes claras con vigas, ventanas, pisos de madera y tejado a dos aguas."""
    h = 4 * floors
    x1, z1 = x0 + w - 1, z0 + d - 1
    t.fill((x0, 0, z0), (x1, 0, z1), "minecraft:spruce_planks")
    for y in range(1, h + 1):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                edge = x in (x0, x1) or z in (z0, z1)
                if not edge:
                    t.set((x, y, z), AIR)
                    continue
                corner = x in (x0, x1) and z in (z0, z1)
                if corner or y % 4 == 0:
                    t.set((x, y, z), beam, {"axis": "y"} if corner else {"axis": "x" if z in (z0, z1) else "z"})
                elif y % 4 == 1:
                    t.set((x, y, z), base)
                elif y % 4 == 2 and (x - x0) % 3 == 2 and z in (z0, z1) or y % 4 == 2 and (z - z0) % 3 == 2 and x in (x0, x1):
                    t.set((x, y, z), "minecraft:glass_pane", {"north": "false", "south": "false", "east": "false", "west": "false", "waterlogged": "false"})
                else:
                    t.set((x, y, z), wall)
        if y % 4 == 0 and y < h:
            t.fill((x0 + 1, y, z0 + 1), (x1 - 1, y, z1 - 1), "minecraft:spruce_planks")
            t.set((x0 + 1, y, z1 - 1), AIR)
    for y in range(1, h if floors > 1 else 1):
        t.set((x0 + 1, y, z1 - 1), "minecraft:ladder", {"facing": "north", "waterlogged": "false"})
    # tejado a dos aguas (cumbrera a lo largo de x)
    for k in range((d + 1) // 2):
        y = h + 1 + k
        for x in range(x0 - 1, x1 + 2):
            if z0 + k == z1 - k:
                t.set((x, y, z0 + k), roof + "_slab", {"type": "bottom", "waterlogged": "false"})
                continue
            t.set((x, y, z0 + k), roof + "_stairs", {"facing": "south", "half": "bottom", "shape": "straight", "waterlogged": "false"})
            t.set((x, y, z1 - k), roof + "_stairs", {"facing": "north", "half": "bottom", "shape": "straight", "waterlogged": "false"})
        for z in range(z0 + k + 1, z1 - k):
            for x in (x0, x1):
                t.set((x, y, z), wall)
    if door_at:
        door(t, (door_at[0], 1, door_at[1]), door_facing)
    put(t, (x0 + w // 2, h - 1 if floors == 1 else 3, z0 + d // 2), lantern(hanging=True))


def medieval_village():
    """Aldea medieval amurallada: puerta, calle, plaza con pozo, taberna, herrería, tienda, zapatería, sastrería y casas."""
    rng = random.Random(1201)
    S = 47
    t = Template((S, 16, S))
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), "minecraft:grass_block", {"snowy": "false"})
    # muralla con almenas y torres en las esquinas
    for i in range(S):
        for x, z in ((i, 0), (i, S - 1), (0, i), (S - 1, i)):
            for y in range(1, 6):
                t.set((x, y, z), "minecraft:stone_bricks" if rng.random() < 0.8 else "minecraft:mossy_stone_bricks")
            if i % 2 == 0:
                t.set((x, 6, z), "minecraft:stone_bricks")
    for cx, cz in ((0, 0), (S - 5, 0), (0, S - 5), (S - 5, S - 5)):
        for y in range(1, 10):
            box_walls(t, (cx, y, cz), (cx + 4, y, cz + 4), "minecraft:cobblestone")
        t.fill((cx + 1, 9, cz + 1), (cx + 3, 9, cz + 3), "minecraft:spruce_planks")
        for i in range(5):
            for x, z in ((cx + i, cz), (cx + i, cz + 4), (cx, cz + i), (cx + 4, cz + i)):
                if i % 2 == 0:
                    t.set((x, 10, z), "minecraft:cobblestone")
    c = S // 2
    for x in range(c - 1, c + 2):
        for y in range(1, 5):
            t.set((x, y, 0), AIR)
    # calle y plaza
    for z in range(0, c):
        for x in range(c - 1, c + 2):
            t.set((x, 0, z), "minecraft:dirt_path")
    for x in range(c - 6, c + 7):
        for z in range(c - 6, c + 7):
            if math.hypot(x - c, z - c) <= 6.5:
                t.set((x, 0, z), "minecraft:stone_bricks" if (x + z) % 3 else "minecraft:cobblestone")
    for x in range(c - 1, c + 2):
        for z in range(c - 1, c + 2):
            t.set((x, 0, z), "minecraft:water", {"level": "0"}) if (x, z) == (c, c) else t.set((x, 1, z), "minecraft:stone_brick_wall",
                {"east": "none", "west": "none", "north": "none", "south": "none", "up": "true", "waterlogged": "false"})
    t.set((c, 1, c), AIR)
    for x, z in ((c - 1, c - 1), (c + 1, c - 1), (c - 1, c + 1), (c + 1, c + 1)):
        t.fill((x, 2, z), (x, 3, z), "minecraft:oak_fence", {"east": "false", "west": "false", "north": "false", "south": "false", "waterlogged": "false"})
    t.fill((c - 1, 4, c - 1), (c + 1, 4, c + 1), "minecraft:oak_slab", {"type": "bottom", "waterlogged": "false"})
    put(t, (c, 3, c), lantern(hanging=True))
    # puestos del mercado en la plaza (cofres) con el minero y el comerciante para contratar
    for x, z in ((c - 5, c + 3), (c + 5, c + 3)):
        put(t, (x, 1, z), chest("mimod:chests/medieval_market", "south"))
        t.set((x, 3, z), "minecraft:red_wool")
    # tablones de los gremios alrededor de la plaza (mirando al pozo)
    for (x, z), name, facing in (((c - 6, c), "hunters_board", "east"), ((c + 6, c), "miners_board", "west"), ((c, c + 6), "mages_board", "north")):
        t.set((x, 1, z), "mimod:" + name, {"facing": facing})
    t.entity((c - 4, 1, c + 2), "mimod:hired_miner")
    t.entity((c + 4, 1, c + 2), "mimod:hired_merchant")
    # taberna (2 pisos)
    building(t, 3, 28, 13, 11, floors=2, door_at=(15, 33), door_facing="east")
    t.set((5, 1, 30), "mimod:tavern_counter")
    for x in range(6, 10):
        t.set((x, 1, 30), "minecraft:barrel", {"facing": "up", "open": "false"})
    for x, z in ((6, 34), (10, 34), (8, 36)):
        t.set((x, 1, z), "minecraft:spruce_fence", {"east": "false", "west": "false", "north": "false", "south": "false", "waterlogged": "false"})
        t.set((x, 2, z), "minecraft:oak_pressure_plate", {"powered": "false"})
    villager(t, (7, 1, 32), "mimod:tavern_keeper")
    bed(t, (5, 5, 36), "south")
    bed(t, (8, 5, 36), "south", "blue")
    # herrería: forja abierta con el herrero del pueblo, armero y herrero de armaduras
    building(t, 33, 28, 11, 11, door_at=(38, 28), door_facing="south")
    t.set((35, 1, 36), "minecraft:blast_furnace", {"facing": "south", "lit": "true"})
    t.set((37, 1, 36), "minecraft:smithing_table")
    t.set((39, 1, 36), "minecraft:grindstone", {"face": "floor", "facing": "south"})
    t.set((41, 1, 36), "minecraft:anvil", {"facing": "north"})
    t.set((41, 1, 30), "minecraft:lava_cauldron")
    put(t, (35, 1, 30), chest("mimod:chests/medieval_smithy", "south"))
    t.entity((38, 1, 32), "mimod:village_blacksmith")
    villager(t, (36, 1, 34), "minecraft:armorer")
    villager(t, (40, 1, 34), "minecraft:weaponsmith")
    # tienda general
    building(t, 35, 16, 9, 9, door_at=(35, 20), door_facing="west")
    t.set((40, 1, 20), "mimod:shop_counter")
    for z in (17, 18, 22, 23):
        t.set((42, 1, z), "minecraft:barrel", {"facing": "up", "open": "false"})
    villager(t, (38, 1, 20), "mimod:shopkeeper")
    # zapatería y sastrería
    building(t, 17, 38, 7, 7, door_at=(20, 38), door_facing="south")
    t.set((19, 1, 42), "mimod:cobbler_bench")
    villager(t, (21, 1, 41), "mimod:cobbler")
    building(t, 25, 38, 7, 7, door_at=(28, 38), door_facing="south")
    t.set((27, 1, 42), "mimod:tailor_table")
    t.set((29, 1, 42), "minecraft:loom", {"facing": "north"})
    villager(t, (28, 1, 40), "mimod:tailor")
    # casas grandes (2 pisos) con camas y aldeanos
    for x0, z0, facing, dz in ((3, 16, "east", 20), (3, 4, "east", 8), (35, 4, "west", 8)):
        building(t, x0, z0, 9, 9, floors=2, door_at=(x0 + 8 if facing == "east" else x0, dz), door_facing=facing)
        bed(t, (x0 + 2, 5, z0 + 2), "south")
        bed(t, (x0 + 5, 5, z0 + 2), "south", "white")
        put(t, (x0 + 6, 1, z0 + 6), chest("mimod:chests/medieval_house", "north"))
        t.set((x0 + 2, 1, z0 + 6), "minecraft:crafting_table")
        villager(t, (x0 + 4, 1, z0 + 4))
    # huerto con el granjero
    for x in range(15, 21):
        for z in range(4, 13):
            if x == 17:
                t.set((x, 0, z), "minecraft:water", {"level": "0"})
            else:
                t.set((x, 0, z), "minecraft:farmland", {"moisture": "7"})
                t.set((x, 1, z), rng.choice(["minecraft:wheat", "minecraft:carrots", "minecraft:potatoes"]), {"age": "7"})
    put(t, (15, 1, 13), chest("mimod:chests/medieval_house", "north"))
    t.entity((18, 1, 13), "mimod:hired_farmer")
    # leñador junto a unos árboles y guardias en la puerta
    for x, z in ((27, 6), (30, 10), (27, 12)):
        t.fill((x, 1, z), (x, 4, z), "minecraft:oak_log", {"axis": "y"})
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                for y in (4, 5):
                    if (dx, dz) != (0, 0) or y == 5:
                        t.set((x + dx, y, z + dz), "minecraft:oak_leaves", {"distance": "1", "persistent": "false", "waterlogged": "false"})
    put(t, (29, 1, 3), chest("mimod:chests/medieval_house", "north"))
    t.entity((28, 1, 4), "mimod:hired_lumberjack")
    t.entity((c - 3, 1, 2), "mimod:hired_guard")
    t.entity((c + 3, 1, 2), "mimod:hired_guard")
    for x in (c - 2, c + 2):
        put(t, (x, 3, 1), ("minecraft:wall_torch", {"facing": "north"}, None))
    t.save("medieval_village")


# ------------------------------------------------------------------------------------------- worldgen
# ------------------------------------------------------------------------------------------- subterráneo (fase 4)
def collapse(t, rng, chance, keep=lambda p: False):
    """Derrumba bloques al azar (los vuelve aire) para que la ruina se vea vieja."""
    for pos in list(t.blocks):
        if t.blocks[pos][0] != AIR and not keep(pos) and rng.random() < chance:
            t.set(pos, AIR)


def underground_ruins():
    """Ruinas enterradas: sala de ladrillo agrietado con columnas, telarañas, dos cofres y un generador."""
    S, H = 19, 8
    rng = random.Random(401)
    t = Template((S, H, S))
    bricks = ("minecraft:stone_bricks", "minecraft:cracked_stone_bricks", "minecraft:mossy_stone_bricks")
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), rng.choice(bricks))
            for y in range(1, H):
                edge = x in (0, S - 1) or z in (0, S - 1) or y == H - 1
                t.set((x, y, z), rng.choice(bricks) if edge else AIR)
    for x in (4, S - 5):
        for z in (4, S - 5):
            t.fill((x, 1, z), (x, H - 2, z), "minecraft:chiseled_stone_bricks")
    collapse(t, rng, 0.18, keep=lambda p: p[1] == 0)
    for _ in range(14):
        p = (rng.randrange(1, S - 1), rng.randrange(1, H - 1), rng.randrange(1, S - 1))
        if t.blocks.get(p, (AIR,))[0] == AIR:
            t.set(p, "minecraft:cobweb")
    c = S // 2
    put(t, (c, 1, c), spawner("minecraft:zombie"))
    put(t, (2, 1, 2), chest("mimod:chests/underground_ruins", "south"))
    put(t, (S - 3, 1, S - 3), chest("mimod:chests/underground_ruins", "north"))
    put(t, (c, H - 2, 3), lantern(hanging=True))
    t.save("underground_ruins")


def buried_temple():
    """Templo enterrado de arenisca: pasillo de entrada, sala con columnas, cámara del sumo sacerdote y su altar."""
    S, H = 21, 11
    t = Template((S, H, S))
    for x in range(S):
        for z in range(S):
            for y in range(H):
                edge = x in (0, S - 1) or z in (0, S - 1) or y in (0, H - 1)
                t.set((x, y, z), ("minecraft:chiseled_sandstone" if (x + z) % 6 == 0 else "minecraft:cut_sandstone") if edge else AIR)
    for x in range(1, S - 1):
        for z in range(1, S - 1):
            t.set((x, 0, z), "minecraft:smooth_sandstone" if (x + z) % 2 else "minecraft:orange_terracotta")
    for x in range(3, S - 3, 4):
        for z in (3, S - 4):
            t.fill((x, 1, z), (x, H - 2, z), "minecraft:chiseled_sandstone")
            put(t, (x, 3, z + (1 if z < 10 else -1)), ("minecraft:wall_torch", {"facing": "south" if z < 10 else "north"}, None))
    c = S // 2
    # cámara interior con el altar
    box_walls(t, (c - 4, 1, c - 4), (c + 4, 6, c + 4), "minecraft:sandstone")
    for y in (1, 2, 3):
        t.set((c, y, c - 4), AIR)
    t.fill((c - 1, 0, c - 1), (c + 1, 0, c + 1), "minecraft:gold_block")
    t.set((c, 1, c), "mimod:boss_altar", {"lair": "temple"})
    for x, z in ((c - 3, c + 3), (c + 3, c + 3)):
        put(t, (x, 1, z), chest("mimod:chests/buried_temple", "north"))
    for x, z in ((2, 2), (S - 3, 2), (2, S - 3), (S - 3, S - 3)):
        put(t, (x, 1, z), chest("mimod:chests/buried_temple", "north"))
    put(t, (c, 5, c), lantern(hanging=True))
    t.save("buried_temple")


def crypt():
    """Cripta: pasillo largo con nichos y sarcófagos, velas, generadores de esqueletos y el altar del Señor de la Cripta."""
    W, H, L = 13, 7, 29
    rng = random.Random(402)
    t = Template((W, H, L))
    stone = ("minecraft:polished_blackstone_bricks", "minecraft:cracked_polished_blackstone_bricks", "minecraft:deepslate_bricks")
    for x in range(W):
        for z in range(L):
            for y in range(H):
                edge = x in (0, W - 1) or z in (0, L - 1) or y in (0, H - 1)
                t.set((x, y, z), rng.choice(stone) if edge else AIR)
    c = W // 2
    for z in range(3, L - 8, 4):
        for x in (1, W - 2):  # sarcófagos en los lados
            t.set((x, 1, z), "minecraft:polished_deepslate")
            t.set((x, 2, z), "minecraft:deepslate_tile_slab", {"type": "bottom", "waterlogged": "false"})
            put(t, (x + (1 if x == 1 else -1), 1, z), ("minecraft:candle", {"candles": "3", "lit": "true", "waterlogged": "false"}, None))
        put(t, (c, H - 2, z), ("minecraft:soul_lantern", {"hanging": "true", "waterlogged": "false"}, None))
    put(t, (c - 2, 1, 9), spawner("minecraft:skeleton"))
    put(t, (c + 2, 1, 17), spawner("minecraft:zombie"))
    # sala del jefe al fondo
    t.fill((c - 1, 0, L - 5), (c + 1, 0, L - 3), "minecraft:soul_soil")
    t.set((c, 1, L - 4), "mimod:boss_altar", {"lair": "crypt"})
    for x in (2, W - 3):
        put(t, (x, 1, L - 2), chest("mimod:chests/crypt", "north"))
        t.set((x, 1, L - 5), "minecraft:soul_campfire", {"facing": "north", "lit": "true", "signal_fire": "false", "waterlogged": "false"})
    for y in (1, 2, 3):
        t.set((c, y, 0), AIR)
    collapse(t, rng, 0.04, keep=lambda p: p[1] == 0 or t.blocks[p][0] not in stone)
    t.save("crypt")


def lost_city():
    """Ciudad perdida: caverna enorme con calles, edificios en ruinas, sculk, faroles de alma y el altar en la plaza."""
    S, H = 37, 16
    rng = random.Random(403)
    t = Template((S, H, S))
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), "minecraft:deepslate_tiles" if (x % 6 == 0 or z % 6 == 0) else "minecraft:polished_deepslate")
            for y in range(1, H):
                t.set((x, y, z), "minecraft:deepslate" if x in (0, S - 1) or z in (0, S - 1) or y == H - 1 else AIR)
    c = S // 2
    buildings = [(3, 3), (3, 24), (24, 3), (24, 24), (3, 14), (24, 14), (14, 3), (14, 26)]
    for i, (bx, bz) in enumerate(buildings):
        h = rng.randint(5, 9)
        box_walls(t, (bx, 1, bz), (bx + 8, h, bz + 7), "minecraft:deepslate_bricks")
        t.fill((bx, h + 1, bz), (bx + 8, h + 1, bz + 7), "minecraft:deepslate_tile_slab", {"type": "bottom", "waterlogged": "false"})
        for y in (1, 2):
            t.set((bx + 4, y, bz + (7 if bz < c else 0)), AIR)
        put(t, (bx + 2, 1, bz + 2), chest("mimod:chests/lost_city", "east"))
        if i % 3 == 0:
            put(t, (bx + 6, 1, bz + 5), spawner("mimod:lost_miner"))
        put(t, (bx + 4, 3, bz + 3), ("minecraft:soul_lantern", {"hanging": "false", "waterlogged": "false"}, None))
    collapse(t, rng, 0.12, keep=lambda p: p[1] == 0 or p[0] in (0, S - 1) or p[2] in (0, S - 1) or p[1] == H - 1
             or t.blocks[p][0] != "minecraft:deepslate_bricks")
    for _ in range(60):
        x, z = rng.randrange(1, S - 1), rng.randrange(1, S - 1)
        t.set((x, 0, z), "minecraft:sculk")
    for _ in range(10):
        x, z = rng.randrange(1, S - 1), rng.randrange(1, S - 1)
        if t.blocks.get((x, 1, z), (AIR,))[0] == AIR:
            t.set((x, 1, z), "minecraft:sculk_vein", {"down": "true", "up": "false", "north": "false", "south": "false", "east": "false",
                                                      "west": "false", "waterlogged": "false"})
    # plaza central con el altar
    t.fill((c - 2, 0, c - 2), (c + 2, 0, c + 2), "minecraft:reinforced_deepslate")
    t.set((c, 1, c), "mimod:boss_altar", {"lair": "city"})
    for x, z in ((c - 3, c - 3), (c + 3, c - 3), (c - 3, c + 3), (c + 3, c + 3)):
        t.fill((x, 1, z), (x, 4, z), "minecraft:chiseled_deepslate")
        put(t, (x, 5, z), ("minecraft:soul_lantern", {"hanging": "false", "waterlogged": "false"}, None))
    t.save("lost_city")


# ------------------------------------------------------------------------------------------- dragones elementales
ROOST = {
    # suelo, borde, adornos (posición relativa al centro → bloque)
    "fire": (("minecraft:blackstone", "minecraft:basalt", "minecraft:coal_block", "minecraft:magma_block", "minecraft:blackstone"),
             ("minecraft:blackstone", "minecraft:basalt", "minecraft:gilded_blackstone")),
    "ice": (("minecraft:packed_ice", "minecraft:snow_block", "minecraft:blue_ice", "minecraft:packed_ice", "minecraft:snow_block"),
            ("minecraft:packed_ice", "minecraft:snow_block", "minecraft:blue_ice")),
    "lightning": (("minecraft:tuff", "minecraft:cobbled_deepslate", "minecraft:calcite", "minecraft:tuff", "minecraft:weathered_copper"),
                  ("minecraft:tuff", "minecraft:polished_tuff", "minecraft:oxidized_copper")),
}


def gold_pile(t, rng, cx, cz, radius, y=1):
    """Montón de oro: bloques de oro y oro en bruto en el centro, placas de oro (monedas) alrededor."""
    for x in range(cx - radius, cx + radius + 1):
        for z in range(cz - radius, cz + radius + 1):
            d = abs(x - cx) + abs(z - cz)
            if d <= radius // 2:
                t.set((x, y, z), rng.choice(("minecraft:gold_block", "minecraft:raw_gold_block", "minecraft:gold_block")))
                if d == 0:
                    t.set((x, y + 1, z), "minecraft:gold_block")
            elif d <= radius and rng.random() < 0.6:
                t.set((x, y, z), "minecraft:light_weighted_pressure_plate", {"power": "0"})


def dragon_roost(element):
    """Nido de dragón: cráter quemado, congelado o calcinado con un montón de oro, dos huevos, cofres y un adulto dormido."""
    S, H = 23, 8
    c = S // 2
    rng = random.Random(500 + len(element))
    floor, rim = ROOST[element]
    t = Template((S, H, S))
    for x in range(S):
        for z in range(S):
            r = ((x - c) ** 2 + (z - c) ** 2) ** 0.5
            if r > 11.4:
                continue
            t.set((x, 0, z), rng.choice(floor))
            mound = 2 if 8.5 <= r <= 10.2 else 1 if 7.5 <= r <= 11 else 0
            for y in range(1, H):
                t.set((x, y, z), rng.choice(rim) if y <= mound else AIR)
    gold_pile(t, rng, c, c, 4)
    for dx, dz in ((-2, 2), (2, 2)):
        t.set((c + dx, 1, c + dz), f"mimod:{element}_dragon_egg")
    put(t, (c - 4, 1, c - 2), chest(f"mimod:chests/dragon_roost_{element}", "east"))
    put(t, (c + 4, 1, c - 2), chest(f"mimod:chests/dragon_roost_{element}", "west"))
    # adornos del elemento en el borde (lejos de los huevos)
    for i in range(10):
        a = i * 0.628
        x, z = int(c + 7 * math.cos(a)), int(c + 7 * math.sin(a))
        if element == "fire":
            t.set((x, 0, z), "minecraft:netherrack")
            t.set((x, 1, z), "minecraft:fire", {"age": "0", "east": "false", "north": "false", "south": "false", "up": "false", "west": "false"})
        elif element == "ice":
            for y in range(1, 2 + i % 3):
                t.set((x, y, z), "minecraft:packed_ice")
        elif i % 2 == 0:
            t.set((x, 1, z), "minecraft:oxidized_copper")
            t.set((x, 2, z), "minecraft:lightning_rod", {"facing": "up", "powered": "false", "waterlogged": "false"})
    t.entity((c, 1, c - 5), f"mimod:{element}_dragon", {"PetLevel": 9})
    t.save(f"dragon_roost_{element}")


def dragon_hoard_cave(variant=0):
    """Cueva del tesoro: gruta bajo tierra con un dragón adulto sobre su botín (variante = elemento)."""
    element = ("fire", "ice", "lightning")[variant]
    W, H, L = 21, 11, 21
    c = W // 2
    rng = random.Random(530 + variant)
    wall = {"fire": ("minecraft:stone", "minecraft:blackstone", "minecraft:basalt"),
            "ice": ("minecraft:stone", "minecraft:packed_ice", "minecraft:calcite"),
            "lightning": ("minecraft:deepslate", "minecraft:tuff", "minecraft:amethyst_block")}[element]
    t = Template((W, H, L))
    for x in range(W):
        for y in range(H):
            for z in range(L):
                # elipsoide hueco: dentro aire, la cáscara de piedra del elemento
                e = ((x - c) / 9.5) ** 2 + ((y - 1) / 9.0) ** 2 + ((z - c) / 9.5) ** 2
                if y == 0 or e >= 1.0:
                    if e < 1.45 or y == 0:
                        t.set((x, y, z), rng.choice(wall))
                else:
                    t.set((x, y, z), AIR)
    gold_pile(t, rng, c, c, 5)
    for dx, dz in ((-5, 0), (5, 0), (0, 6)):
        put(t, (c + dx, 1, c + dz), chest("mimod:chests/dragon_hoard_cave", "north"))
    t.set((c + 3, 1, c + 3), f"mimod:{element}_dragon_egg")
    for x, z in ((c - 6, c - 5), (c + 6, c - 5), (c - 6, c + 5), (c + 6, c + 5)):
        t.set((x, 1, z), "minecraft:bone_block", {"axis": "y"})
        light = {"fire": "minecraft:magma_block", "ice": "minecraft:sea_lantern", "lightning": "minecraft:pearlescent_froglight"}[element]
        t.set((x, 2, z), light, {"axis": "y"} if element == "lightning" else None)
    t.entity((c, 1, c - 4), f"mimod:{element}_dragon", {"PetLevel": 10})
    t.save(variant_name("dragon_hoard_cave", variant))


def dragon_hunter_camp():
    """Campamento de cazadores de dragones: dos tiendas, ballestas apuntando al cielo, fogata, armero y un cazador que compra escamas."""
    S = 17
    rng = random.Random(560)
    t = Template((S, 7, S))
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), rng.choice(("minecraft:coarse_dirt", "minecraft:dirt_path", "minecraft:grass_block")))
            for y in range(1, 7):
                t.set((x, y, z), AIR)

    def tent(x0, z0, a, b):
        for z in range(z0, z0 + 5):
            for i, y in enumerate(range(1, 4)):
                wool = a if z % 2 else b
                t.set((x0 + i, y, z), wool)
                t.set((x0 + 4 - i, y, z), wool)
            t.set((x0 + 2, 4, z), b)
            t.fill((x0 + 1, 1, z), (x0 + 3, 2, z), AIR)
        t.fill((x0 + 1, 1, z0 + 4), (x0 + 3, 2, z0 + 4), a)
        t.set((x0 + 2, 1, z0 + 4), AIR)
        bed(t, (x0 + 1, 1, z0 + 1), "north", "brown")
    tent(1, 1, "minecraft:brown_wool", "minecraft:green_wool")
    tent(11, 1, "minecraft:brown_wool", "minecraft:green_wool")
    put(t, (3, 1, 2), chest("mimod:chests/dragon_hunter_camp", "south"))
    put(t, (13, 1, 2), chest("mimod:chests/dragon_hunter_camp", "south"))
    # ballestas: dispensador sobre poste mirando arriba, con flechas
    for x, z in ((2, 13), (14, 13), (8, 15)):
        t.set((x, 1, z), "minecraft:oak_fence", {"east": "false", "north": "false", "south": "false", "west": "false", "waterlogged": "false"})
        t.set((x, 2, z), "minecraft:dispenser", {"facing": "up", "triggered": "false"},
              {"id": "minecraft:dispenser", "Items": List(10, [Compound({"Slot": Byte(0), "id": String("minecraft:arrow"), "count": Int(32)})])})
    t.set((8, 1, 9), "minecraft:campfire", {"facing": "north", "lit": "true", "signal_fire": "false", "waterlogged": "false"})
    t.set((6, 1, 9), "minecraft:oak_log", {"axis": "z"})
    t.set((10, 1, 9), "minecraft:oak_log", {"axis": "z"})
    t.set((8, 1, 12), "minecraft:cauldron")
    t.set((15, 1, 8), "minecraft:fletching_table")
    t.set((1, 1, 8), "minecraft:smithing_table")
    # trofeo: cráneo y huesos
    t.set((8, 1, 6), "minecraft:bone_block", {"axis": "y"})
    t.set((8, 2, 6), "minecraft:skeleton_skull", {"rotation": "8", "powered": "false"})
    offer = lambda buy, n, sell, m, uses=12: {"buy": {"id": buy, "count": n}, "sell": {"id": sell, "count": m}, "maxUses": uses, "xp": 5}
    t.entity((8, 1, 10), "minecraft:villager", {
        "VillagerData": {"profession": "minecraft:leatherworker", "level": 5, "type": "minecraft:plains"}, "Xp": 250,
        "CustomName": '{"translate":"entity.mimod.dragon_hunter"}',
        "Offers": {"Recipes": List(10, [nbt(offer("mimod:fire_dragon_scale", 4, "minecraft:emerald", 8)),
                                        nbt(offer("mimod:ice_dragon_scale", 4, "minecraft:emerald", 8)),
                                        nbt(offer("mimod:lightning_dragon_scale", 4, "minecraft:emerald", 8)),
                                        nbt(offer("mimod:fire_dragon_egg", 1, "minecraft:emerald", 48, 2)),
                                        nbt(offer("mimod:ice_dragon_egg", 1, "minecraft:emerald", 48, 2)),
                                        nbt(offer("mimod:lightning_dragon_egg", 1, "minecraft:emerald", 48, 2)),
                                        nbt(offer("minecraft:emerald", 6, "minecraft:crossbow", 1)),
                                        nbt(offer("minecraft:emerald", 3, "minecraft:spectral_arrow", 16))])}})
    t.save("dragon_hunter_camp")


# ------------------------------------------------------------------------------------------- mundo normal (2)
def lighthouse():
    """Faro de la costa: torre a franjas blancas y rojas con escalera, linterna arriba y cofre junto a la luz."""
    S, H = 9, 27
    c = S // 2
    t = Template((S, H, S))
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), "minecraft:stone_bricks")
            for y in range(1, 4):  # roca de la base
                if abs(x - c) + abs(z - c) <= 6:
                    t.set((x, y, z), "minecraft:cobblestone" if (x + z + y) % 3 else "minecraft:mossy_cobblestone")
    for y in range(4, 21):
        band = "minecraft:white_terracotta" if (y // 3) % 2 == 0 else "minecraft:red_terracotta"
        for x in range(c - 2, c + 3):
            for z in range(c - 2, c + 3):
                edge = x in (c - 2, c + 2) or z in (c - 2, c + 2)
                t.set((x, y, z), band if edge else AIR)
        t.set((c, y, c - 1), "minecraft:ladder", {"facing": "south", "waterlogged": "false"})
        if y % 4 == 2:
            t.set((c + 2, y, c), "minecraft:glass_pane", {"east": "false", "north": "true", "south": "true", "west": "false", "waterlogged": "false"})
    for y in range(1, 4):
        for x in range(c - 2, c + 3):
            for z in range(c - 2, c + 3):
                if not (x in (c - 2, c + 2) or z in (c - 2, c + 2)):
                    t.set((x, y, z), AIR)
        t.set((c, y, c - 1), "minecraft:ladder", {"facing": "south", "waterlogged": "false"})
    door(t, (c, 1, c + 2), "south")
    # balcón y linterna
    t.fill((c - 3, 21, c - 3), (c + 3, 21, c + 3), "minecraft:polished_andesite")
    t.fill((c - 1, 21, c - 1), (c + 1, 21, c + 1), "minecraft:stone_bricks")
    t.set((c, 21, c - 1), "minecraft:ladder", {"facing": "south", "waterlogged": "false"})
    for x in range(c - 3, c + 4):
        for z in range(c - 3, c + 4):
            if x in (c - 3, c + 3) or z in (c - 3, c + 3):
                t.set((x, 22, z), "minecraft:iron_bars", {"east": "true", "north": "true", "south": "true", "west": "true", "waterlogged": "false"})
    for x in range(c - 1, c + 2):
        for z in range(c - 1, c + 2):
            for y in (22, 23):
                t.set((x, y, z), "minecraft:glass")
    t.set((c, 22, c), "minecraft:sea_lantern")
    t.set((c, 23, c), "minecraft:glowstone")
    t.fill((c - 2, 24, c - 2), (c + 2, 24, c + 2), "minecraft:red_terracotta")
    t.fill((c - 1, 25, c - 1), (c + 1, 25, c + 1), "minecraft:red_terracotta")
    t.set((c, 26, c), "minecraft:lightning_rod", {"facing": "up", "powered": "false", "waterlogged": "false"})
    put(t, (c - 2, 22, c + 2), chest("mimod:chests/lighthouse", "north"))
    t.save("lighthouse")


MINE_PALETTES = [
    # roca, mineral común (pesos), suelo de los túneles, madera de los soportes
    (("minecraft:stone", "minecraft:andesite", "minecraft:tuff", "minecraft:stone", "minecraft:cobblestone"),
     {"iron": 6, "coal": 6, "copper": 4, "gold": 3, "redstone": 1, "lapis": 1, "diamond": 1, "emerald": 1}, "", ("oak_log", "oak_fence", "oak_planks")),
    (("minecraft:deepslate", "minecraft:cobbled_deepslate", "minecraft:tuff", "minecraft:deepslate"),
     {"iron": 5, "coal": 2, "copper": 2, "gold": 4, "redstone": 3, "lapis": 2, "diamond": 2, "emerald": 1}, "deepslate_", ("dark_oak_log", "dark_oak_fence", "dark_oak_planks")),
    (("minecraft:granite", "minecraft:stone", "minecraft:diorite", "minecraft:mossy_cobblestone"),
     {"iron": 6, "coal": 4, "copper": 6, "gold": 2, "redstone": 1, "lapis": 2, "diamond": 1, "emerald": 2}, "", ("spruce_log", "spruce_fence", "spruce_planks")),
]


def abandoned_mine(variant=0):
    """Mina enana abandonada de dos pisos: red de galerías al azar con raíles y soportes, pozo con escaleras entre pisos y salas
    (forja enana, veta rica con gólems de mena, almacén, derrumbe con telarañas, lago subterráneo, caída de lava y campamento)."""
    S, H, STEP = 41, 14, 8
    rng = random.Random(610 + variant * 97)
    rock, weights, pre, (log, fence, planks) = MINE_PALETTES[variant]
    ores = [f"minecraft:{pre}{o}_ore" if o not in ("coal",) or pre == "" else f"minecraft:deepslate_{o}_ore" for o, w in weights.items() for _ in range(w)]
    t = Template((S, H, S))
    for x in range(S):  # roca maciza con vetas; luego se excava
        for z in range(S):
            for y in range(H):
                t.set((x, y, z), rng.choice(ores) if rng.random() < 0.07 else rng.choice(rock))
    floors = (1, 8)
    nodes = [4 + STEP * i for i in range(5)]
    fence_props = {"east": "false", "north": "false", "south": "false", "west": "false", "waterlogged": "false"}

    def carve(x0, x1, y0, y1, z0, z1, block=AIR, props=None):
        for x in range(max(0, x0), min(S, x1 + 1)):
            for y in range(max(0, y0), min(H, y1 + 1)):
                for z in range(max(0, z0), min(S, z1 + 1)):
                    t.set((x, y, z), block, props)

    def corridor(fy, a, b):
        (x0, z0), (x1, z1) = a, b
        along_x = z0 == z1
        carve(min(x0, x1) - 1, max(x0, x1) + 1, fy, fy + 3, min(z0, z1) - 1, max(z0, z1) + 1)
        length = abs(x1 - x0) + abs(z1 - z0)
        for i in range(length + 1):
            x, z = (min(x0, x1) + i, z0) if along_x else (x0, min(z0, z1) + i)
            if rng.random() < 0.85:  # raíles rotos aquí y allá
                t.set((x, fy, z), "minecraft:rail", {"shape": "east_west" if along_x else "north_south", "waterlogged": "false"})
            if rng.random() < 0.2:
                t.set((x, fy - 1, z), f"minecraft:{planks}")
            if i % 4 == 2:  # soporte: dos postes y una viga
                for side in (-1, 1):
                    sx, sz = (x, z + side) if along_x else (x + side, z)
                    for y in (fy, fy + 1, fy + 2):
                        t.set((sx, y, sz), f"minecraft:{fence}", fence_props)
                for side in (-1, 0, 1):
                    bx, bz = (x, z + side) if along_x else (x + side, z)
                    t.set((bx, fy + 3, bz), f"minecraft:{log}", {"axis": "z" if along_x else "x"})
                if rng.random() < 0.3:
                    t.set((x, fy + 2, z), "minecraft:lantern", {"hanging": "true", "waterlogged": "false"})
                elif rng.random() < 0.25:
                    t.set((x, fy + 2, z), "minecraft:cobweb")

    def tree():
        """Árbol al azar sobre la rejilla de nodos (todas las salas conectadas) + 2 atajos."""
        cells = [(x, z) for x in nodes for z in nodes]
        seen, edges, frontier = {cells[12]}, [], [cells[12]]
        while len(seen) < len(cells):
            n = rng.choice(frontier)
            nxt = [(n[0] + dx, n[1] + dz) for dx, dz in ((STEP, 0), (-STEP, 0), (0, STEP), (0, -STEP)) if (n[0] + dx, n[1] + dz) in cells
                   and (n[0] + dx, n[1] + dz) not in seen]
            if not nxt:
                frontier.remove(n)
                continue
            m = rng.choice(nxt)
            seen.add(m); frontier.append(m); edges.append((n, m))
        for _ in range(2):
            n = rng.choice(cells)
            m = (n[0] + STEP, n[1]) if n[0] + STEP <= nodes[-1] else (n[0] - STEP, n[1])
            edges.append((n, m))
        return cells, edges

    c = nodes[2]
    for level, fy in enumerate(floors):
        cells, edges = tree()
        for e in edges:
            corridor(fy, *e)
        rooms = ["vein", "forge", "storage", "collapse", "lake" if level == 0 else "lava", "camp"]
        spots = [n for n in cells if n != (c, c)]
        rng.shuffle(spots)
        for kind, (x, z) in zip(rooms, spots):
            carve(x - 3, x + 3, fy, fy + 4, z - 3, z + 3)
            if kind == "vein":  # paredes llenas de mena, con diamante seguro, y gólems de mena
                for wx in range(x - 4, x + 5):
                    for wz in range(z - 4, z + 5):
                        for y in range(fy, fy + 5):
                            if (abs(wx - x) == 4 or abs(wz - z) == 4) and rng.random() < 0.45:
                                t.set((wx, y, wz), rng.choice(ores))
                t.set((x - 4, fy + 1, z), f"minecraft:{pre}diamond_ore")
                t.set((x + 4, fy + 2, z), "minecraft:diamond_ore" if pre == "" else f"minecraft:{pre}diamond_ore")
                t.set((x, fy + 4, z - 4), "minecraft:amethyst_block")
                t.entity((x - 1, fy, z), "mimod:iron_golem" if level == 0 else "mimod:gold_golem")
                t.entity((x + 1, fy, z), "mimod:copper_golem" if level == 0 else "mimod:iron_golem")
            elif kind == "forge":
                t.set((x - 2, fy, z - 3), "minecraft:blast_furnace", {"facing": "south", "lit": "false"})
                t.set((x - 1, fy, z - 3), "minecraft:anvil", {"facing": "east"})
                t.set((x + 1, fy, z - 3), "minecraft:smithing_table")
                t.set((x + 2, fy, z - 3), "minecraft:grindstone", {"face": "floor", "facing": "south"})
                for dx in (-1, 0, 1):
                    t.set((x + dx, fy - 1, z), "minecraft:magma_block")
                put(t, (x + 3, fy, z + 2), chest("mimod:chests/abandoned_mine", "west"))
                t.set((x, fy + 4, z), "minecraft:chain", {"axis": "y", "waterlogged": "false"})
                t.set((x, fy + 3, z), "minecraft:lantern", {"hanging": "true", "waterlogged": "false"})
            elif kind == "storage":
                for dx, dz in ((-3, -3), (-3, 3), (3, -3), (3, 3), (-2, -3), (2, 3)):
                    t.set((x + dx, fy, z + dz), "minecraft:barrel", {"facing": "up", "open": "false"})
                put(t, (x - 3, fy, z), chest("mimod:chests/abandoned_mine", "east"))
                t.set((x + 3, fy, z), "minecraft:tnt", {"unstable": "false"})
                t.set((x + 3, fy + 1, z), "minecraft:tnt", {"unstable": "false"})
                t.entity((x, fy, z), "minecraft:chest_minecart", {"LootTable": "mimod:chests/abandoned_mine"})
                t.set((x, fy, z), "minecraft:rail", {"shape": "north_south", "waterlogged": "false"})
            elif kind == "collapse":
                for _ in range(26):
                    gx, gz = x + rng.randint(-3, 3), z + rng.randint(-3, 3)
                    for y in range(fy, fy + rng.randint(1, 4)):
                        t.set((gx, y, gz), rng.choice(("minecraft:gravel", "minecraft:cobblestone", rock[0])))
                for _ in range(8):
                    t.set((x + rng.randint(-3, 3), fy + rng.randint(2, 4), z + rng.randint(-3, 3)), "minecraft:cobweb")
                put(t, (x, fy, z + 3), spawner("minecraft:cave_spider"))
            elif kind == "lake":
                carve(x - 3, x + 3, fy - 1, fy, z - 3, z + 3, "minecraft:water")
                for dx in (-3, 3):
                    t.set((x + dx, fy + 4, z), "minecraft:glow_lichen", {"down": "false", "east": "false", "north": "false", "south": "false",
                                                                       "up": "true", "west": "false", "waterlogged": "false"})
                t.set((x, fy - 1, z), "minecraft:clay")
            elif kind == "lava":  # caída de lava a un foso protegido por una barandilla
                carve(x - 1, x + 1, fy - 1, fy - 1, z - 1, z + 1, "minecraft:lava", {"level": "0"})
                t.set((x, fy + 4, z), "minecraft:lava", {"level": "0"})
                for dx in (-2, 2):
                    for dz in range(-2, 3):
                        t.set((x + dx, fy, z + dz), f"minecraft:{fence}", fence_props)
                        t.set((x + dz, fy, z + dx), f"minecraft:{fence}", fence_props)
                t.set((x + 3, fy, z + 3), "minecraft:obsidian")
            elif kind == "camp":  # campamento de los mineros
                t.set((x, fy, z), "minecraft:campfire", {"facing": "north", "lit": "false", "signal_fire": "false", "waterlogged": "false"})
                bed(t, (x - 2, fy, z - 2), "south", "brown")
                bed(t, (x + 2, fy, z - 2), "south", "gray")
                t.set((x, fy, z + 3), "minecraft:crafting_table")
                put(t, (x + 3, fy, z + 1), chest("mimod:chests/abandoned_mine", "west"))
                for dx in (-1, 1):
                    t.set((x + dx, fy, z + 2), "minecraft:oak_log", {"axis": "x"})
        for (x, z) in rng.sample([n for n in cells if n != (c, c)], 3):
            t.entity((x, fy, z), "minecraft:chest_minecart", {"LootTable": "mimod:chests/abandoned_mine"})
            t.set((x, fy, z), "minecraft:rail", {"shape": "north_south", "waterlogged": "false"})
    # pozo central con escaleras que une los dos pisos, y un ascensor de cadenas
    carve(c - 3, c + 3, floors[0], floors[1] + 4, c - 3, c + 3)
    for x in range(c - 3, c + 4):  # pasarela del piso de arriba alrededor del hueco
        for z in range(c - 3, c + 4):
            if abs(x - c) >= 2 or abs(z - c) >= 2:
                t.set((x, floors[1] - 1, z), f"minecraft:{planks}")
    for y in range(floors[0], floors[1]):
        t.set((c - 1, y, c - 2), "minecraft:ladder", {"facing": "south", "waterlogged": "false"})
        t.set((c - 1, y, c - 3), f"minecraft:{planks}")
    for y in range(floors[0] + 1, floors[1] + 5):
        t.set((c + 1, y, c + 1), "minecraft:chain", {"axis": "y", "waterlogged": "false"})
    for x in (c - 3, c + 3):
        for z in (c - 3, c + 3):
            for y in range(floors[0], floors[1] + 5):
                t.set((x, y, z), f"minecraft:{log}", {"axis": "y"})
    for y in (floors[0] + 3, floors[1] + 3):
        put(t, (c, y, c), lantern(hanging=True))
    t.save(variant_name("abandoned_mine", variant))


def witch_tower():
    """Torre de la bruja: sobre pilotes en el pantano, 3 pisos con calderos, soporte de pociones y un huerto de plantas raras."""
    S, H = 13, 18
    c = S // 2
    t = Template((S, H, S))
    # huerto a ras de suelo con mandrágoras y hierbas
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), "minecraft:mud" if (x + z) % 4 == 0 else "minecraft:grass_block", {"snowy": "false"} if (x + z) % 4 else None)
    for i, (x, z) in enumerate(((1, 1), (2, 1), (1, 2), (11, 1), (10, 1), (11, 2), (1, 11), (2, 11), (11, 11), (10, 11), (11, 10), (1, 10))):
        t.set((x, 1, z), ("mimod:mandrake", "mimod:echinacea", "mimod:lavender", "mimod:mint", "mimod:ginseng", "mimod:mandrake")[i % 6])
    # pilotes
    for x, z in ((c - 3, c - 3), (c + 3, c - 3), (c - 3, c + 3), (c + 3, c + 3)):
        for y in range(1, 4):
            t.set((x, y, z), "minecraft:mangrove_log", {"axis": "y"})
    for floor in range(3):
        y0 = 4 + floor * 4
        r = 3 - (1 if floor == 2 else 0)
        for x in range(c - r, c + r + 1):
            for z in range(c - r, c + r + 1):
                t.set((x, y0, z), "minecraft:dark_oak_planks")
                for y in range(y0 + 1, y0 + 4):
                    edge = x in (c - r, c + r) or z in (c - r, c + r)
                    corner = x in (c - r, c + r) and z in (c - r, c + r)
                    t.set((x, y, z), ("minecraft:mangrove_log" if corner else "minecraft:mangrove_planks") if edge else AIR,
                          {"axis": "y"} if edge and corner else None)
        t.set((c + r, y0 + 2, c), "minecraft:glass_pane", {"east": "false", "north": "true", "south": "true", "west": "false", "waterlogged": "false"})
        t.set((c - r, y0 + 2, c), "minecraft:glass_pane", {"east": "false", "north": "true", "south": "true", "west": "false", "waterlogged": "false"})
        for y in range(y0, y0 + 4):  # escalera de mano
            t.set((c, y, c - r + 1), "minecraft:ladder", {"facing": "south", "waterlogged": "false"})
    for y in range(1, 4):
        t.set((c, y, c - 2), "minecraft:ladder", {"facing": "south", "waterlogged": "false"})
        t.set((c, y, c - 3), "minecraft:mangrove_planks")
    # planta 1: calderos; planta 2: pociones; planta 3: cofre y mesa de encantar
    for x in (c - 2, c + 2):
        t.set((x, 5, c + 2), "minecraft:water_cauldron", {"level": "3"})
    t.set((c, 5, c + 2), "minecraft:cauldron")
    t.set((c - 2, 9, c + 2), "minecraft:brewing_stand", {"has_bottle_0": "true", "has_bottle_1": "false", "has_bottle_2": "true"})
    t.set((c + 2, 9, c + 2), "minecraft:potted_red_mushroom")
    t.set((c + 2, 9, c - 2), "minecraft:potted_brown_mushroom")
    put(t, (c - 1, 13, c + 1), chest("mimod:chests/witch_tower", "north"))
    t.set((c + 1, 13, c + 1), "minecraft:crafting_table")
    # tejado puntiagudo
    for i, y in enumerate(range(16, 18)):
        rr = 2 - i
        t.fill((c - rr, y, c - rr), (c + rr, y, c + rr), "minecraft:dark_oak_planks")
    t.set((c + 1, 13, c - 1), "minecraft:cauldron")
    t.save("witch_tower")


def mountain_monastery():
    """Monasterio de montaña: claustro alrededor de un patio con fuente, capilla con campana y biblioteca con libros encantados."""
    S, H = 23, 13
    c = S // 2
    rng = random.Random(640)
    t = Template((S, H, S))
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), rng.choice(("minecraft:stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks")))
            for y in range(1, H):
                t.set((x, y, z), AIR)
    # muro exterior y tejado del claustro
    for x in range(S):
        for z in range(S):
            outer = x in (0, S - 1) or z in (0, S - 1)
            inner = x in (5, S - 6) and 5 <= z <= S - 6 or z in (5, S - 6) and 5 <= x <= S - 6
            if outer:
                for y in range(1, 6):
                    t.set((x, y, z), "minecraft:stone_bricks")
            if inner:
                if (x + z) % 3 == 0:
                    for y in range(1, 5):
                        t.set((x, y, z), "minecraft:stone_brick_wall", {"east": "none", "north": "none", "south": "none", "up": "true", "west": "none",
                                                                       "waterlogged": "false"})
            if 0 <= x < S and (x <= 5 or x >= S - 6 or z <= 5 or z >= S - 6):
                t.set((x, 5, z), "minecraft:spruce_planks")
                t.set((x, 6, z), "minecraft:deepslate_tiles" if outer else AIR)
    for x in range(c - 1, c + 2):  # puerta
        for y in range(1, 4):
            t.set((x, y, S - 1), AIR)
    # patio con fuente
    for x in range(6, S - 6):
        for z in range(6, S - 6):
            t.set((x, 0, z), "minecraft:grass_block", {"snowy": "false"})
    t.fill((c - 1, 0, c - 1), (c + 1, 0, c + 1), "minecraft:stone_bricks")
    t.set((c, 1, c), "minecraft:water")
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        t.set((c + dx, 1, c + dz), "minecraft:stone_brick_slab", {"type": "bottom", "waterlogged": "false"})
    # biblioteca (ala oeste) y capilla (ala norte)
    for z in range(1, S - 1, 2):
        for y in range(1, 4):
            t.set((1, y, z), "minecraft:bookshelf")
            if 2 <= z <= S - 3:
                t.set((3, y, z), "minecraft:bookshelf")
    t.set((2, 1, c), "minecraft:enchanting_table")
    t.set((2, 1, c + 2), "minecraft:lectern", {"facing": "east", "has_book": "false", "powered": "false"})
    put(t, (2, 1, 2), chest("mimod:chests/mountain_monastery", "south"))
    put(t, (2, 1, S - 3), chest("mimod:chests/mountain_monastery", "north"))
    t.set((c, 1, 2), "minecraft:bell", {"attachment": "floor", "facing": "south", "powered": "false"})
    for x in range(c - 4, c + 5, 2):
        t.set((x, 1, 3), "minecraft:spruce_stairs", {"facing": "north", "half": "bottom", "shape": "straight", "waterlogged": "false"})
    for x in (c - 3, c + 3):
        put(t, (x, 1, 1), ("minecraft:candle", {"candles": "4", "lit": "true", "waterlogged": "false"}, None))
    # celdas (ala este) con camas y monjes
    for z in (3, 8, 14, 19):
        bed(t, (S - 2, 1, z), "west", "brown")
    for pos, prof in (((c, 1, 8), "minecraft:librarian"), ((c + 3, 1, 14), "minecraft:cleric")):
        villager(t, pos, prof)
    for x, z in ((6, 6), (S - 7, 6), (6, S - 7), (S - 7, S - 7)):
        put(t, (x, 4, z), lantern(hanging=True))
    t.save("mountain_monastery")


def pirate_ship():
    """Barco pirata varado: casco de madera oscura medio enterrado en la arena, mástiles con velas, cañones y el cofre del capitán."""
    W, H, L = 11, 18, 29
    c = W // 2
    t = Template((W, H, L))
    hull = "minecraft:dark_oak_planks"
    for z in range(L):
        half = 4 if 4 <= z <= L - 5 else 3 if 2 <= z <= L - 3 else 2
        for y in range(0, 5):
            w = max(1, half - (2 - y if y < 2 else 0))
            for x in range(c - w, c + w + 1):
                edge = abs(x - c) == w or y == 0 or z in (0, L - 1)
                t.set((x, y, z), hull if edge else AIR)
        for x in range(c - half + 1, c + half):  # cubierta
            t.set((x, 4, z), "minecraft:spruce_planks")
        for x in (c - half, c + half):
            t.set((x, 5, z), "minecraft:dark_oak_fence", {"east": "false", "north": "true", "south": "true", "west": "false", "waterlogged": "false"})
    # popa elevada con camarote del capitán
    for z in range(L - 7, L - 1):
        for x in range(c - 3, c + 4):
            t.set((x, 7, z), "minecraft:spruce_planks")
            for y in (5, 6):
                edge = x in (c - 3, c + 3) or z in (L - 7, L - 2)
                t.set((x, y, z), hull if edge else AIR)
    door(t, (c, 5, L - 7), "north")
    put(t, (c, 5, L - 3), chest("mimod:chests/pirate_ship", "north"))
    put(t, (c - 2, 5, L - 3), chest("mimod:chests/pirate_ship", "north"))
    t.set((c + 2, 5, L - 3), "minecraft:cartography_table")
    # bodega con barriles y otro cofre
    for z in range(6, 12, 2):
        t.set((c - 2, 1, z), "minecraft:barrel", {"facing": "up", "open": "false"})
    put(t, (c + 2, 1, 8), chest("mimod:chests/pirate_ship", "west"))
    t.set((c, 4, 10), "minecraft:ladder", {"facing": "north", "waterlogged": "false"})
    t.set((c, 4, 10), AIR)
    # mástiles con velas y bandera negra
    for mz, top in ((9, 16), (18, 14)):
        for y in range(5, top + 1):
            t.set((c, y, mz), "minecraft:dark_oak_log", {"axis": "y"})
        for y in range(top - 6, top - 1):
            for x in range(c - 3, c + 4):
                if x != c:
                    t.set((x, y, mz + 1), "minecraft:white_wool")
        t.set((c, top + 1, mz), "minecraft:black_wool")
        t.set((c + 1, top + 1, mz), "minecraft:black_wool")
    # cañones
    for z in (7, 13, 19):
        for x, f in ((c - 3, "west"), (c + 3, "east")):
            t.set((x, 5, z), "minecraft:dispenser", {"facing": f, "triggered": "false"})
    t.set((c, 4, 0), "minecraft:dark_oak_log", {"axis": "z"})
    t.set((c, 5, 0), "minecraft:dark_oak_fence", {"east": "false", "north": "false", "south": "false", "west": "false", "waterlogged": "false"})
    t.save("pirate_ship")
    sink(t, "abyss_shipwreck", 5310)


def sink(t, name, seed):
    """Versión hundida de una plantilla: todo el aire pasa a agua, velas rotas, algas y corales, cofres del naufragio con pociones
    de respiración y la arena del fondo cubierta de grava."""
    rng = random.Random(seed)
    water = {"waterlogged": "true"}
    for pos, (block, props, be) in list(t.blocks.items()):
        if block == AIR:
            t.set(pos, "minecraft:water", {"level": "0"})
        elif block.endswith("_wool") and rng.random() < 0.5:
            t.set(pos, "minecraft:water", {"level": "0"})
        elif block == "minecraft:chest":
            t.set(pos, block, dict(dict(props or ()), **water), dict(be or {}, LootTable="mimod:chests/abyss_shipwreck"))
        elif props and "waterlogged" in dict(props):
            t.set(pos, block, dict(dict(props), **water), be)
        elif block in ("minecraft:sand", "minecraft:dirt_path"):
            t.set(pos, "minecraft:gravel")
    for _ in range(40):
        pos = (rng.randrange(t.size[0]), rng.randrange(1, t.size[1]), rng.randrange(t.size[2]))
        below = t.blocks.get((pos[0], pos[1] - 1, pos[2]))
        if t.blocks.get(pos, (None,))[0] == "minecraft:water" and below and below[0] not in ("minecraft:water",):
            plant = rng.choice(("minecraft:tube_coral", "minecraft:brain_coral", "minecraft:sea_pickle", "minecraft:seagrass"))
            t.set(pos, plant, {"pickles": "2", "waterlogged": "true"} if plant == "minecraft:sea_pickle" else (None if plant == "minecraft:seagrass" else water))
    t.save(name)


def cursed_cemetery():
    """Cementerio maldito: tumbas, verjas de hierro, podsol y un mausoleo con cofre; de noche salen no-muertos."""
    S, H = 25, 9
    c = S // 2
    rng = random.Random(1311)
    t = Template((S, H, S))
    fence = {"east": "false", "north": "false", "south": "false", "west": "false", "waterlogged": "false"}
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), rng.choice(("minecraft:podzol", "minecraft:coarse_dirt", "minecraft:podzol", "minecraft:soul_soil")))
            for y in range(1, H):
                t.set((x, y, z), AIR)
            if x in (0, S - 1) or z in (0, S - 1):
                if not (z == 0 and c - 1 <= x <= c + 1):
                    t.set((x, 1, z), "minecraft:iron_bars", dict(fence, **{"east": str(z in (0, S - 1)).lower(), "west": str(z in (0, S - 1)).lower(),
                                                                         "north": str(x in (0, S - 1)).lower(), "south": str(x in (0, S - 1)).lower()}))
                    if (x + z) % 6 == 0:
                        t.set((x, 1, z), "minecraft:cobblestone_wall", {"east": "none", "north": "none", "south": "none", "up": "true", "west": "none",
                                                                       "waterlogged": "false"})
                        put(t, (x, 2, z), lantern(False))
    # tumbas en filas: lápida + montículo de tierra
    for gx in range(3, S - 3, 4):
        for gz in range(3, 13, 4):
            if rng.random() < 0.15:
                continue
            t.set((gx, 1, gz), rng.choice(("minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks", "minecraft:stone_bricks")))
            t.set((gx, 2, gz), rng.choice(("minecraft:stone_brick_wall", "minecraft:mossy_stone_brick_wall")),
                  {"east": "none", "north": "none", "south": "none", "up": "true", "west": "none", "waterlogged": "false"})
            t.set((gx, 0, gz + 1), "minecraft:coarse_dirt")
            t.set((gx, 0, gz + 2), "minecraft:rooted_dirt")
            if rng.random() < 0.3:
                t.set((gx + 1, 1, gz + 1), "minecraft:wither_rose")
    for _ in range(10):
        x, z = rng.randrange(2, S - 2), rng.randrange(2, S - 2)
        if x % 4 != 3:
            t.set((x, 1, z), rng.choice(("minecraft:dead_bush", "minecraft:cobweb", "minecraft:skeleton_skull")))
    # mausoleo al fondo
    for x in range(c - 4, c + 5):
        for z in range(15, 23):
            edge = x in (c - 4, c + 4) or z in (15, 22)
            for y in range(1, 6):
                t.set((x, y, z), rng.choice(("minecraft:deepslate_bricks", "minecraft:cracked_deepslate_bricks", "minecraft:polished_blackstone_bricks"))
                      if edge else AIR)
            t.set((x, 0, z), "minecraft:polished_blackstone")
            t.set((x, 6, z), "minecraft:deepslate_tile_slab", {"type": "bottom", "waterlogged": "false"})
    for y in (1, 2, 3):
        t.set((c, y, 15), AIR)
    t.set((c, 4, 15), "minecraft:chiseled_deepslate")
    put(t, (c, 1, 21), chest("mimod:chests/cursed_cemetery", "north"))
    t.set((c - 2, 1, 20), "minecraft:soul_lantern", {"hanging": "false", "waterlogged": "false"})
    t.set((c + 2, 1, 20), "minecraft:soul_lantern", {"hanging": "false", "waterlogged": "false"})
    put(t, (c - 3, 1, 17), spawner("minecraft:zombie"))
    put(t, (c + 3, 1, 17), spawner("mimod:grave_wraith"))
    t.save("cursed_cemetery")


def realm_arena(name, throne, floor, wall, accent, light, mode, seed):
    """Arena de los jefes nuevos de las dimensiones (adventure/RealmBosses): disco con columnas, estrado y trono (oleadas + jefe).
    mode: float = flota sobre el vacío del Reino del Dragón; cave = sala cerrada en el Abismo Sculk; water = gruta llena de agua."""
    import math
    S, H = 27, 15
    c = S // 2
    rng = random.Random(seed)
    t = Template((S, H, S))
    pick = lambda opts: rng.choice(opts) if isinstance(opts, tuple) else opts
    inside = lambda x, z, r: (x - c) ** 2 + (z - c) ** 2 <= r * r
    fluid = "minecraft:water" if mode == "water" else AIR
    for x in range(S):
        for z in range(S):
            if not inside(x, z, 13):
                continue
            t.set((x, 2, z), pick(floor))
            if mode == "float":
                for y in range(0, 2):
                    if inside(x, z, 13 - (2 - y) * 4):
                        t.set((x, y, z), pick(wall))
            else:
                t.set((x, 1, z), pick(wall))
            edge = not inside(x, z, 12)
            for y in range(3, H):
                if mode == "cave" and (edge or y == H - 1):
                    t.set((x, y, z), pick(wall) if (y + x + z) % 9 else light)
                elif mode == "water" and edge and y < 8:
                    t.set((x, y, z), pick(wall))
                else:
                    t.set((x, y, z), fluid)
    # columnas en anillo con luz arriba
    for i in range(8):
        a = i * math.pi / 4
        px, pz = c + round(math.cos(a) * 9), c + round(math.sin(a) * 9)
        top = 8 + rng.randint(0, 3)
        for y in range(3, top):
            t.set((px, y, pz), pick(accent))
        t.set((px, top, pz), light)
    # entrada al sur (en la sala cerrada)
    if mode == "cave":
        for x in range(c - 2, c + 3):
            for y in range(3, 8):
                t.set((x, y, S - 2), AIR)
                t.set((x, y, S - 1), AIR)
    # estrado y trono al norte
    for x in range(c - 3, c + 4):
        for z in range(3, 8):
            t.set((x, 3, z), pick(accent))
    t.set((c, 4, 5), "mimod:" + throne)
    for dx in (-2, 2):
        t.set((c + dx, 4, 4), light)
    put(t, (c - 7, 3, c + 4), chest(f"mimod:chests/{name}", "east", water=mode == "water"))
    put(t, (c + 7, 3, c + 4), chest(f"mimod:chests/{name}", "west", water=mode == "water"))
    t.save(name)


def abyss_temple():
    """Templo del Abismo Marino: palacio sumergido de prismarina, lleno de agua, con el trono del leviatán (oleadas + jefe)."""
    S, H = 31, 17
    c = S // 2
    rng = random.Random(2777)
    t = Template((S, H, S))
    W = "minecraft:water"
    brick = lambda: rng.choice(("minecraft:prismarine_bricks", "minecraft:dark_prismarine", "minecraft:prismarine_bricks", "minecraft:prismarine"))
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), "minecraft:dark_prismarine")
            for y in range(1, H):
                t.set((x, y, z), W)
    # muros del palacio, techo y torres en las esquinas
    for x in range(2, S - 2):
        for z in range(2, S - 2):
            edge = x in (2, S - 3) or z in (2, S - 3)
            for y in range(1, 11):
                if edge:
                    t.set((x, y, z), "minecraft:sea_lantern" if y in (4, 8) and (x + z) % 6 == 0 else brick())
            t.set((x, 11, z), "minecraft:dark_prismarine" if (x + z) % 5 else "minecraft:sea_lantern")
            t.set((x, 1 if not edge else 0, z), "minecraft:prismarine_bricks" if not edge else "minecraft:dark_prismarine")
    for cx, cz in ((2, 2), (2, S - 3), (S - 3, 2), (S - 3, S - 3)):
        for y in range(1, 16):
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    x, z = cx + dx, cz + dz
                    if 0 <= x < S and 0 <= z < S:
                        t.set((x, y, z), "minecraft:sea_lantern" if y == 15 else brick())
    # puerta grande al sur
    for x in range(c - 2, c + 3):
        for y in range(2, 7):
            t.set((x, y, S - 3), W)
    # columnas interiores y alfombra de algas
    for x in (c - 7, c + 7):
        for z in range(7, S - 6, 5):
            for y in range(2, 11):
                t.set((x, y, z), "minecraft:prismarine" if y % 3 else "minecraft:sea_lantern")
    for z in range(6, S - 3):
        t.set((c, 1, z), "minecraft:dark_prismarine")
        if rng.random() < 0.5:
            t.set((c - 3 + rng.randrange(7), 2, z), "minecraft:sea_pickle", {"pickles": str(rng.randint(1, 4)), "waterlogged": "true"})
    # trono sobre un estrado al norte
    for x in range(c - 3, c + 4):
        for z in range(4, 9):
            t.set((x, 2, z), "minecraft:dark_prismarine")
    t.set((c, 3, 5), "mimod:abyss_throne")
    for dx in (-2, 2):
        for y in range(3, 7):
            t.set((c + dx, y, 4), "minecraft:prismarine_wall", {"east": "none", "north": "none", "south": "none", "up": "true", "west": "none",
                                                                 "waterlogged": "true"})
        t.set((c + dx, 7, 4), "minecraft:sea_lantern")
    put(t, (c - 10, 2, 6), chest("mimod:chests/abyss_temple_vault", "east"))
    put(t, (c + 10, 2, 6), chest("mimod:chests/abyss_temple_vault", "west"))
    for pos in ((c - 10, 2, S - 7), (c + 10, 2, S - 7)):
        put(t, pos, spawner("mimod:coral_brute"))
    for x, z in ((5, 20), (24, 12), (8, 9)):
        for y in range(2, 2 + rng.randint(2, 6)):
            t.set((x, y, z), "minecraft:kelp_plant")
    t.save("abyss_temple")


# Piezas nuevas para las aldeas de Minecraft (se añaden a minecraft:village/<bioma>/houses desde world/VillagePieces):
# entrada = bloque jigsaw «building_entrance» en el borde norte (z=0, y=0) mirando a la calle, como las casas vanilla.
VILLAGE_STYLES = {
    #        suelo, muro, tronco, tablas, losa, lana del toldo
    "plains": ("minecraft:cobblestone", "minecraft:oak_planks", "minecraft:oak_log", "oak", "minecraft:oak_slab", "red"),
    "desert": ("minecraft:smooth_sandstone", "minecraft:cut_sandstone", "minecraft:stripped_jungle_log", "jungle", "minecraft:sandstone_slab", "orange"),
    "savanna": ("minecraft:packed_mud", "minecraft:acacia_planks", "minecraft:acacia_log", "acacia", "minecraft:acacia_slab", "yellow"),
    "snowy": ("minecraft:stone_bricks", "minecraft:spruce_planks", "minecraft:stripped_spruce_log", "spruce", "minecraft:spruce_slab", "light_blue"),
    "taiga": ("minecraft:mossy_cobblestone", "minecraft:spruce_planks", "minecraft:spruce_log", "spruce", "minecraft:spruce_slab", "green"),
}
VILLAGE_PIECES = ("fountain", "market", "tavern")


def village_entrance(t, x, biome, floor):
    t.set((x, 0, 0), "minecraft:jigsaw", {"orientation": "north_up"},
          {"id": "minecraft:jigsaw", "name": "minecraft:building_entrance", "target": "minecraft:building_entrance",
           "pool": f"minecraft:village/{biome}/streets", "joint": "aligned", "final_state": floor})


def village_resident(t, pos, biome, floor):
    t.set(pos, "minecraft:jigsaw", {"orientation": "up_north"},
          {"id": "minecraft:jigsaw", "name": "minecraft:bottom", "target": "minecraft:bottom",
           "pool": f"minecraft:village/{biome}/villagers", "joint": "rollable", "final_state": floor})


def village_piece(kind, biome):
    floor, wall, log, wood, slab, wool = VILLAGE_STYLES[biome]
    planks = f"minecraft:{wood}_planks"
    fence = {"east": "false", "north": "false", "south": "false", "west": "false", "waterlogged": "false"}
    W, D = (9, 9) if kind != "tavern" else (9, 11)
    t = Template((W, 7, D))
    for x in range(W):
        for z in range(D):
            t.set((x, 0, z), floor if (x + z) % 4 else "minecraft:gravel" if biome != "snowy" else floor)
            for y in range(1, 7):
                t.set((x, y, z), AIR)
    c = W // 2
    if kind == "fountain":  # plaza con fuente, farolas, bancos y flores
        for x in range(c - 2, c + 3):
            for z in range(c - 2, c + 3):
                edge = x in (c - 2, c + 2) or z in (c - 2, c + 2)
                t.set((x, 1, z), "minecraft:stone_bricks" if edge else "minecraft:water", None if edge else {"level": "0"})
                if not edge:
                    t.set((x, 0, z), "minecraft:stone_bricks")
        for y in (1, 2):
            t.set((c, y, c), "minecraft:chiseled_stone_bricks")
        t.set((c, 3, c), "minecraft:water", {"level": "0"})
        for x, z in ((0, 1), (W - 1, 1), (0, D - 1), (W - 1, D - 1)):
            t.fill((x, 1, z), (x, 2, z), f"minecraft:{wood}_fence", fence)
            put(t, (x, 3, z), lantern())
        for x in (1, W - 2):
            for z in range(c - 1, c + 2):
                t.set((x, 1, z), f"minecraft:{wood}_stairs", {"facing": "east" if x == 1 else "west", "half": "bottom", "shape": "straight",
                                                              "waterlogged": "false"})
        for x in (c - 1, c + 1):
            t.set((x, 1, D - 1), "minecraft:potted_poppy" if x < c else "minecraft:potted_dandelion")
        village_resident(t, (c, 0, D - 2), biome, floor)
    elif kind == "market":  # tres puestos con toldo de lana, barriles y un cofre de mercado
        for i, x0 in enumerate((0, 3, 6)):
            for x in (x0, x0 + 2):
                for z in (D - 3, D - 1):
                    t.fill((x, 1, z), (x, 2, z), f"minecraft:{wood}_fence", fence)
            for x in range(x0, x0 + 3):
                for z in range(D - 4, D):
                    t.set((x, 3, z), f"minecraft:{wool if (x + i) % 2 else 'white'}_wool")
            t.set((x0 + 1, 1, D - 3), "minecraft:barrel", {"facing": "up", "open": "false"})
            t.set((x0 + 1, 1, D - 2), [planks, "minecraft:composter", "minecraft:smoker"][i] if i else "minecraft:hay_block",
                  {"axis": "y"} if i == 0 else ({"level": "3"} if i == 1 else {"facing": "north", "lit": "false"}))
        put(t, (c, 1, D - 1), chest("mimod:chests/village_market", "north"))
        village_resident(t, (1, 0, 3), biome, floor)
        village_resident(t, (W - 2, 0, 3), biome, floor)
    else:  # taberna pequeña: barra con el mostrador del tabernero, mesas, barriles y chimenea
        for x in range(W):
            for z in range(1, D):
                edge = x in (0, W - 1) or z in (1, D - 1)
                corner = x in (0, W - 1) and z in (1, D - 1)
                t.set((x, 0, z), planks)
                for y in range(1, 5):
                    if edge:
                        t.set((x, y, z), log if corner else ("minecraft:glass_pane" if y == 2 and (x + z) % 3 == 0 and not corner else wall),
                              {"axis": "y"} if corner else ({"east": "false", "north": "false", "south": "false", "west": "false", "waterlogged": "false"}
                                                            if y == 2 and (x + z) % 3 == 0 else None))
                t.set((x, 5, z), slab, {"type": "bottom", "waterlogged": "false"})
        door(t, (c, 1, 1), "north")
        t.set((c, 3, 1), wall)
        put(t, (c, 4, 0), lantern())
        t.set((2, 1, D - 3), "mimod:tavern_counter")
        for x in (1, 3):
            t.set((x, 1, D - 3), planks)
        for x, z in ((W - 3, 3), (W - 3, 6)):
            t.set((x, 1, z), f"minecraft:{wood}_fence", fence)
            t.set((x, 2, z), f"minecraft:{wood}_pressure_plate", {"powered": "false"})
            t.set((x - 1, 1, z), f"minecraft:{wood}_stairs", {"facing": "east", "half": "bottom", "shape": "straight", "waterlogged": "false"})
        for x in (1, 2, 3):
            t.set((x, 1, D - 2), "minecraft:barrel", {"facing": "up", "open": "false"})
        put(t, (1, 2, D - 2), chest("mimod:chests/village_tavern", "east"))
        t.set((W - 2, 1, D - 2), "minecraft:campfire", {"facing": "north", "lit": "true", "signal_fire": "false", "waterlogged": "false"})
        put(t, (c, 4, c), lantern(hanging=True))
        village_resident(t, (c, 0, 4), biome, planks)
    village_entrance(t, c, biome, floor)
    t.save(f"village/{biome}/{kind}")


def coral_ruins():
    """Ruinas de coral del Abismo Marino: columnas caídas de prismarina, muros rotos cubiertos de coral, faroles marinos
    y dos cofres sumergidos (pociones de respiración y tesoros del abismo)."""
    S, H = 19, 9
    rng = random.Random(4402)
    t = Template((S, H, S))
    corals = ("minecraft:tube_coral_block", "minecraft:brain_coral_block", "minecraft:bubble_coral_block", "minecraft:fire_coral_block",
              "minecraft:horn_coral_block")
    fans = ("minecraft:tube_coral_fan", "minecraft:brain_coral_fan", "minecraft:fire_coral_fan", "minecraft:horn_coral_fan")
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), rng.choice(("minecraft:prismarine_bricks", "minecraft:gravel", "minecraft:sand", "minecraft:prismarine")))
            for y in range(1, H):
                t.set((x, y, z), "minecraft:water", {"level": "0"})
    c = S // 2
    # anillo de columnas, algunas rotas a distinta altura
    for i in range(8):
        a = i * math.pi / 4
        x, z = int(c + math.cos(a) * 7), int(c + math.sin(a) * 7)
        top = rng.randint(2, 8)
        for y in range(1, top):
            t.set((x, y, z), "minecraft:prismarine_bricks" if y % 3 else "minecraft:dark_prismarine")
        t.set((x, top, z), rng.choice(corals))
    # sala central de muros rotos con techo hundido
    for x in range(c - 3, c + 4):
        for z in range(c - 3, c + 4):
            if x in (c - 3, c + 3) or z in (c - 3, c + 3):
                for y in range(1, rng.randint(2, 5)):
                    t.set((x, y, z), rng.choice(("minecraft:prismarine_bricks", "minecraft:prismarine_bricks", "minecraft:mossy_stone_bricks") + corals[:1]))
    for z in range(c - 3, c + 4):
        t.set((c, 1, z), "minecraft:water", {"level": "0"})
        t.set((c, 2, z), "minecraft:water", {"level": "0"})
    t.set((c, 1, c), "minecraft:sea_lantern")
    put(t, (c - 1, 1, c + 1), chest("mimod:chests/coral_ruins", "south", water=True))
    put(t, (c + 6, 1, c - 5), chest("mimod:chests/coral_ruins", "west", water=True))
    for _ in range(60):
        x, z = rng.randrange(S), rng.randrange(S)
        y = 1
        while y < H - 1 and t.blocks.get((x, y, z), ("",))[0] != "minecraft:water":
            y += 1
        if y < H - 1:
            choice = rng.random()
            if choice < 0.5:
                t.set((x, y, z), rng.choice(fans), {"waterlogged": "true"})
            elif choice < 0.8:
                for dy in range(rng.randint(1, 4)):
                    if y + dy < H:
                        t.set((x, y + dy, z), "minecraft:kelp_plant")
            else:
                t.set((x, y, z), "minecraft:sea_pickle", {"pickles": str(rng.randint(1, 4)), "waterlogged": "true"})
    t.save("coral_ruins")


def gladiator_arena():
    """Arena de gladiadores: anillo de gradas, suelo de arena, puertas y el núcleo de la arena (5 oleadas, cofre de premio)."""
    S, H = 33, 9
    c = S // 2
    rng = random.Random(670)
    t = Template((S, H, S))
    for x in range(S):
        for z in range(S):
            r = ((x - c) ** 2 + (z - c) ** 2) ** 0.5
            if r > 16.4:
                continue
            t.set((x, 0, z), "minecraft:sand" if r < 10 else "minecraft:smooth_sandstone")
            for y in range(1, H):
                t.set((x, y, z), AIR)
            if 10 <= r < 11:  # muro bajo del ruedo
                for y in (1, 2):
                    t.set((x, y, z), rng.choice(("minecraft:sandstone", "minecraft:cut_sandstone", "minecraft:chiseled_sandstone")))
            elif 11 <= r < 15:  # gradas
                step = int(r - 11) + 1
                for y in range(1, step + 2):
                    t.set((x, y, z), "minecraft:smooth_sandstone" if y < step + 1 else "minecraft:cut_sandstone_slab",
                          {"type": "bottom", "waterlogged": "false"} if y == step + 1 else None)
            elif 15 <= r <= 16.4:  # muro exterior con almenas
                for y in range(1, 7):
                    t.set((x, y, z), "minecraft:sandstone")
                if (x + z) % 2 == 0:
                    t.set((x, 7, z), "minecraft:sandstone_wall", {"east": "none", "north": "none", "south": "none", "up": "true", "west": "none",
                                                                 "waterlogged": "false"})
    # puertas norte y sur
    for z in (0, 1, 2, 3, 4, 5, 6, S - 7, S - 6, S - 5, S - 4, S - 3, S - 2, S - 1):
        for x in range(c - 1, c + 2):
            for y in range(1, 4):
                t.set((x, y, z), AIR)
            t.set((x, 0, z), "minecraft:smooth_sandstone")
    for x in (c - 2, c + 2):
        for z in (6, S - 7):
            put(t, (x, 3, z), ("minecraft:torch", None, None))
    # armas colgadas y estandartes; el núcleo en el centro
    t.set((c, 1, c), "mimod:arena_core")
    for dx, dz in ((-6, 0), (6, 0), (0, -6), (0, 6)):
        t.set((c + dx, 1, c + dz), "minecraft:chiseled_sandstone")
        t.set((c + dx, 2, c + dz), "minecraft:torch")
    put(t, (c + 13, 2, c), chest("mimod:chests/gladiator_arena_stands", "west"))
    t.save("gladiator_arena")


# ------------------------------------------------------------------------------------------- ideas de Explorify (hechas a mano)
SLAB = {"type": "bottom", "waterlogged": "false"}
WALL_POST = {"east": "none", "north": "none", "south": "none", "up": "true", "west": "none", "waterlogged": "false"}
FENCE = {"east": "false", "north": "false", "south": "false", "west": "false", "waterlogged": "false"}


def clear(t, h0=1):
    sx, sy, sz = t.size
    t.fill((0, h0, 0), (sx - 1, sy - 1, sz - 1), AIR)


def room(t, x0, z0, x1, z1, y0, y1, wall, floor, roof, corner=None):
    """Caja hueca: suelo en y0-1, paredes de y0 a y1, techo de losas en y1+1."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            t.set((x, y0 - 1, z), floor)
            edge = x in (x0, x1) or z in (z0, z1)
            corner_block = corner and x in (x0, x1) and z in (z0, z1)
            for y in range(y0, y1 + 1):
                t.set((x, y, z), (corner if corner_block else wall) if edge else AIR)
            t.set((x, y1 + 1, z), roof, SLAB)


def inn():
    """Posada: dos pisos de madera, barra con posadero, mesas, camas arriba y cofre del sótano."""
    t = Template((15, 12, 13))
    t.fill((0, 0, 0), (14, 0, 12), "minecraft:grass_block")
    clear(t)
    room(t, 1, 1, 13, 11, 1, 4, "minecraft:spruce_planks", "minecraft:spruce_planks", "minecraft:spruce_slab", corner="minecraft:stripped_spruce_log")
    room(t, 1, 1, 13, 11, 6, 8, "minecraft:white_terracotta", "minecraft:spruce_planks", "minecraft:dark_oak_slab", corner="minecraft:stripped_spruce_log")
    t.fill((1, 5, 1), (13, 5, 11), "minecraft:spruce_planks")
    for x in (4, 7, 10):
        for z in (1, 11):
            t.set((x, 2, z), "minecraft:glass_pane", {"east": "true", "west": "true", "north": "false", "south": "false", "waterlogged": "false"})
            t.set((x, 7, z), "minecraft:glass_pane", {"east": "true", "west": "true", "north": "false", "south": "false", "waterlogged": "false"})
    door(t, (7, 1, 1), "south")
    t.set((7, 0, 0), "minecraft:dirt_path")
    # barra y posadero
    for x in range(3, 8):
        t.set((x, 1, 8), "minecraft:barrel", {"facing": "up", "open": "false"})
    put(t, (2, 1, 10), chest("mimod:chests/inn", "east"))
    t.set((9, 1, 10), "minecraft:brewing_stand", {"has_bottle_0": "true", "has_bottle_1": "false", "has_bottle_2": "false"})
    villager(t, (5, 1, 9), "minecraft:butcher")
    for x, z in ((4, 4), (10, 4), (10, 7)):
        t.set((x, 1, z), "minecraft:oak_fence", FENCE)
        t.set((x, 2, z), "minecraft:oak_pressure_plate", {"powered": "false"})
        t.set((x + 1, 1, z), "minecraft:spruce_stairs", {"facing": "west", "half": "bottom", "shape": "straight", "waterlogged": "false"})
    put(t, (7, 4, 6), lantern(True))
    # escalera al piso de arriba y camas
    for i in range(4):
        t.set((12, 1 + i, 3 + i), "minecraft:spruce_stairs", {"facing": "south", "half": "bottom", "shape": "straight", "waterlogged": "false"})
        t.set((12, 5, 3 + i), AIR)
    for x in (3, 6, 9):
        bed(t, (x, 6, 10), "south", "blue")
    put(t, (7, 8, 6), lantern(True))
    t.set((7, 6, 2), "minecraft:crafting_table")
    t.set((10, 1, 2), "mimod:bounty_board", {"facing": "south"})
    t.save("inn")


def campsite():
    """Campamento: dos tiendas de lana, hoguera, troncos para sentarse y un cofre."""
    rng = random.Random(1411)
    t = Template((11, 5, 11))
    t.fill((0, 0, 0), (10, 0, 10), "minecraft:grass_block")
    clear(t)
    t.set((5, 0, 5), "minecraft:coarse_dirt")
    t.set((5, 1, 5), "minecraft:campfire", {"facing": "north", "lit": "true", "signal_fire": "false", "waterlogged": "false"})
    for x, z, axis in ((3, 5, "z"), (7, 5, "z"), (5, 7, "x")):
        t.set((x, 1, z), "minecraft:stripped_oak_log", {"axis": axis})
    for x0, color in ((1, "red"), (7, "green")):
        for z in range(1, 4):
            t.set((x0, 1, z), f"minecraft:{color}_wool")
            t.set((x0 + 2, 1, z), f"minecraft:{color}_wool")
            t.set((x0 + 1, 2, z), f"minecraft:{color}_wool")
        bed(t, (x0 + 1, 1, 3), "north", "brown")
    put(t, (9, 1, 9), chest("mimod:chests/campsite", "west"))
    t.set((1, 1, 9), "minecraft:barrel", {"facing": "up", "open": "false"})
    for _ in range(6):
        t.set((rng.randrange(11), 0, rng.randrange(11)), "minecraft:dirt_path")
    t.save("campsite")


def farmstead():
    """Granja: casita, huerto con cultivos y agua, corral con vacas y un granjero."""
    rng = random.Random(1412)
    t = Template((17, 8, 15))
    t.fill((0, 0, 0), (16, 0, 14), "minecraft:grass_block")
    clear(t)
    room(t, 1, 1, 6, 6, 1, 3, "minecraft:oak_planks", "minecraft:cobblestone", "minecraft:oak_slab", corner="minecraft:oak_log")
    door(t, (3, 1, 6), "north")
    bed(t, (2, 1, 2), "south", "yellow")
    t.set((5, 1, 2), "minecraft:composter", {"level": "3"})
    put(t, (5, 1, 4), chest("mimod:chests/farmstead", "west"))
    put(t, (3, 3, 3), lantern(True))
    villager(t, (4, 1, 8), "minecraft:farmer")
    # huerto 7x6 con un canal de agua en medio
    crops = ("minecraft:wheat", "minecraft:carrots", "minecraft:potatoes", "minecraft:beetroots")
    for x in range(8, 15):
        for z in range(1, 7):
            if z == 4:
                t.set((x, 0, z), "minecraft:water", {"level": "0"})
                continue
            t.set((x, 0, z), "minecraft:farmland", {"moisture": "7"})
            crop = crops[(x - 8) // 2 % len(crops)]
            age = str(rng.randrange(3, 8) if crop != "minecraft:beetroots" else rng.randrange(1, 4))
            t.set((x, 1, z), crop, {"age": age})
    # corral
    for x in range(8, 16):
        for z in range(8, 14):
            if x in (8, 15) or z in (8, 13):
                t.set((x, 1, z), "minecraft:oak_fence", dict(FENCE, east=str(z in (8, 13) and x < 15).lower(), west=str(z in (8, 13) and x > 8).lower(),
                                                                  south=str(x in (8, 15) and z < 13).lower(), north=str(x in (8, 15) and z > 8).lower()))
    t.set((11, 1, 8), "minecraft:oak_fence_gate", {"facing": "north", "in_wall": "false", "open": "false", "powered": "false"})
    t.set((12, 1, 11), "minecraft:hay_block", {"axis": "y"})
    for pos in ((10, 1, 10), (13, 1, 10)):
        t.entity(pos, "minecraft:cow")
    t.entity((10, 1, 12), "minecraft:sheep")
    t.save("farmstead")


def watchtower():
    """Atalaya: torre de piedra de 4x4 con escaleras de mano, mirador con almenas y cofre arriba."""
    t = Template((7, 18, 7))
    t.fill((0, 0, 0), (6, 0, 6), "minecraft:cobblestone")
    clear(t)
    for y in range(1, 13):
        for x in range(1, 6):
            for z in range(1, 6):
                edge = x in (1, 5) or z in (1, 5)
                t.set((x, y, z), ("minecraft:mossy_stone_bricks" if (x * y + z) % 5 == 0 else "minecraft:stone_bricks") if edge else AIR)
        t.set((3, y, 4), "minecraft:ladder", {"facing": "north", "waterlogged": "false"})
        if y % 4 == 2:
            t.set((3, y, 1), AIR)
    door(t, (3, 1, 1), "south")
    t.fill((0, 13, 0), (6, 13, 6), "minecraft:spruce_planks")
    t.set((3, 13, 4), "minecraft:ladder", {"facing": "north", "waterlogged": "false"})
    t.set((3, 13, 4), AIR)
    for x in range(7):
        for z in range(7):
            if x in (0, 6) or z in (0, 6):
                t.set((x, 14, z), "minecraft:stone_brick_wall", WALL_POST)
    for x, z in ((0, 0), (6, 0), (0, 6), (6, 6)):
        put(t, (x, 15, z), lantern())
    put(t, (1, 14, 1), chest("mimod:chests/watchtower", "south"))
    t.set((5, 14, 5), "minecraft:bell", {"attachment": "floor", "facing": "north", "powered": "false"})
    t.save("watchtower")


def mausoleum():
    """Mausoleo: panteón de piedra con columnas, cripta bajo el suelo con ataúdes y cofre, y generadores de no-muertos."""
    t = Template((11, 14, 13))
    t.fill((0, 0, 0), (10, 5, 12), "minecraft:stone")
    t.fill((0, 6, 0), (10, 6, 12), "minecraft:grass_block")
    clear(t, 7)
    room(t, 2, 3, 8, 11, 7, 11, "minecraft:polished_andesite", "minecraft:chiseled_stone_bricks", "minecraft:stone_brick_slab")
    for x in (2, 8):
        for y in range(7, 12):
            t.set((x, y, 1), "minecraft:quartz_pillar", {"axis": "y"})
    t.fill((2, 12, 1), (8, 12, 2), "minecraft:stone_brick_slab", SLAB)
    t.fill((4, 7, 3), (6, 9, 3), AIR)
    t.set((5, 10, 3), "minecraft:chiseled_stone_bricks")
    # cripta
    room(t, 1, 2, 9, 11, 1, 4, "minecraft:deepslate_tiles", "minecraft:deepslate_bricks", "minecraft:deepslate_tile_slab")
    t.fill((1, 5, 2), (9, 5, 11), "minecraft:deepslate_tiles")
    t.fill((2, 6, 4), (8, 6, 10), "minecraft:chiseled_stone_bricks")
    for i in range(5):
        t.set((5, 6 - i, 5 + i), "minecraft:stone_brick_stairs", {"facing": "south", "half": "bottom", "shape": "straight", "waterlogged": "false"})
        t.set((5, 7 - i, 5 + i), AIR)
    for x in (3, 7):
        for z in (4, 7, 10):
            t.set((x, 1, z), "minecraft:spruce_trapdoor", {"facing": "north", "half": "top", "open": "false", "powered": "false", "waterlogged": "false"})
    put(t, (5, 1, 10), chest("mimod:chests/mausoleum", "north"))
    put(t, (2, 2, 3), lantern(False, True))
    put(t, (8, 2, 3), lantern(False, True))
    put(t, (2, 1, 7), spawner("minecraft:skeleton"))
    put(t, (8, 1, 7), spawner("mimod:grave_wraith"))
    t.entity((7, 1, 10), "mimod:mimic")
    t.save("mausoleum")


def supply_cache():
    """Alijo de provisiones: carro roto con barriles, cajas y un cofre tapado con lona."""
    t = Template((7, 4, 7))
    t.fill((0, 0, 0), (6, 0, 6), "minecraft:coarse_dirt")
    clear(t)
    t.fill((1, 1, 2), (4, 1, 4), "minecraft:spruce_slab", SLAB)
    for x, z in ((1, 1), (4, 1), (1, 5)):
        t.set((x, 1, z), "minecraft:stripped_spruce_log", {"axis": "x"})
    for pos in ((2, 2, 3), (3, 2, 3), (5, 1, 5), (5, 2, 5), (0, 1, 3)):
        t.set(pos, "minecraft:barrel", {"facing": "up", "open": "false"})
    t.set((5, 1, 4), "minecraft:hay_block", {"axis": "y"})
    put(t, (2, 2, 2), chest("mimod:chests/supply_cache", "south"))
    t.fill((1, 3, 2), (3, 3, 3), "minecraft:brown_carpet")
    t.save("supply_cache")


def guidepost():
    """Cruce de caminos con poste indicador (mimod:guidepost señala la estructura más cercana) y farol."""
    t = Template((9, 4, 9))
    t.fill((0, 0, 0), (8, 0, 8), "minecraft:grass_block")
    clear(t)
    for i in range(9):
        t.set((i, 0, 4), "minecraft:dirt_path")
        t.set((4, 0, i), "minecraft:dirt_path")
    t.set((5, 1, 5), "mimod:guidepost", {"facing": "north"})
    t.set((3, 1, 3), "minecraft:cobblestone_wall", WALL_POST)
    put(t, (3, 2, 3), lantern())
    put(t, (3, 1, 5), chest("mimod:chests/supply_cache", "east"))
    t.save("guidepost")


def badlands_pyramid():
    """Pirámide de las badlands: terracota escalonada, cámara con trampas de TNT bajo placas y tesoro en el centro."""
    S = 21
    t = Template((S, 14, S))
    t.fill((0, 0, 0), (S - 1, 0, S - 1), "minecraft:red_sandstone")
    clear(t)
    colors = ("minecraft:orange_terracotta", "minecraft:terracotta", "minecraft:red_terracotta", "minecraft:yellow_terracotta")
    for level in range(10):
        a, b = level, S - 1 - level
        for x in range(a, b + 1):
            for z in range(a, b + 1):
                t.set((x, level + 1, z), colors[level % 4])
    # cámara hueca y pasillo
    t.fill((5, 1, 5), (15, 5, 15), AIR)
    t.fill((9, 1, 0), (11, 3, 5), AIR)
    t.fill((5, 0, 5), (15, 0, 15), "minecraft:cut_red_sandstone")
    for x, z in ((7, 7), (13, 7), (7, 13), (13, 13)):
        t.fill((x, 1, z), (x, 5, z), "minecraft:chiseled_red_sandstone")
    put(t, (10, 1, 13), chest("mimod:chests/badlands_pyramid", "north"))
    t.set((10, 1, 10), "minecraft:stone_pressure_plate", {"powered": "false"})
    t.set((10, -1 + 1, 10), "minecraft:tnt", {"unstable": "false"})
    put(t, (6, 1, 14), spawner("minecraft:husk"))
    put(t, (14, 1, 14), lantern(False))
    put(t, (6, 1, 6), lantern(False))
    t.entity((13, 1, 13), "mimod:mimic")
    t.save("badlands_pyramid")


def end_shipwreck():
    """Barco del End estrellado: casco de purpur inclinado, mástil roto y cofre en la bodega."""
    t = Template((9, 9, 17))
    t.fill((0, 0, 0), (8, 0, 16), "minecraft:end_stone")
    clear(t)
    for z in range(1, 16):
        half = 3 if 3 <= z <= 13 else 2
        y0 = 1 + (z > 10)
        for x in range(4 - half, 5 + half):
            t.set((x, y0, z), "minecraft:purpur_block")
            if x in (4 - half, 4 + half) or z in (1, 15):
                t.set((x, y0 + 1, z), "minecraft:purpur_pillar" if z % 3 == 0 else "minecraft:purpur_block", {"axis": "y"} if z % 3 == 0 else None)
            else:
                t.set((x, y0 + 1, z), AIR)
    t.fill((2, 2, 4), (6, 2, 8), AIR)
    for y in range(2, 7):
        t.set((4, y, 9), "minecraft:end_rod", {"facing": "up"})
    t.set((4, 3, 10), "minecraft:magenta_wool")
    t.set((5, 4, 10), "minecraft:magenta_wool")
    t.set((4, 2, 14), "minecraft:dragon_head", {"rotation": "0"})
    put(t, (4, 2, 6), chest("mimod:chests/end_shipwreck", "south"))
    t.set((2, 2, 11), "minecraft:ender_chest", {"facing": "east", "waterlogged": "false"})
    t.entity((5, 3, 6), "minecraft:shulker")
    t.save("end_shipwreck")


EXPLORIFY = ("inn", "campsite", "farmstead", "watchtower", "mausoleum", "supply_cache", "guidepost", "badlands_pyramid", "end_shipwreck")


# ------------------------------------------------------------------------------------------- Nether (ideas de Formations)
def basalt_hut():
    """Choza de basalto: paredes de basalto pulido, techo de piedra negra, cama de paja, cofre y farol de almas."""
    t = Template((9, 7, 9))
    t.fill((0, 0, 0), (8, 0, 8), "minecraft:basalt", {"axis": "y"})
    clear(t)
    room(t, 1, 1, 7, 7, 1, 3, "minecraft:polished_basalt", "minecraft:smooth_basalt", "minecraft:blackstone_slab", corner="minecraft:basalt")
    for y in (1, 2):
        t.set((4, y, 1), AIR)
    t.set((2, 1, 5), "minecraft:hay_block", {"axis": "x"})
    put(t, (6, 1, 6), chest("mimod:chests/basalt_hut", "west"))
    put(t, (4, 3, 4), lantern(True, True))
    t.set((6, 1, 2), "minecraft:smithing_table")
    t.save("basalt_hut")


def blackstone_ruin():
    """Ruina de piedra negra: muros rotos con oro incrustado, magma y un cofre medio enterrado."""
    rng = random.Random(1511)
    t = Template((13, 8, 13))
    t.fill((0, 0, 0), (12, 0, 12), "minecraft:blackstone")
    clear(t)
    for x in range(1, 12):
        for z in range(1, 12):
            if x in (1, 11) or z in (1, 11):
                for y in range(1, rng.randrange(1, 7)):
                    t.set((x, y, z), rng.choice(("minecraft:polished_blackstone_bricks", "minecraft:cracked_polished_blackstone_bricks",
                                                 "minecraft:gilded_blackstone", "minecraft:polished_blackstone_bricks")))
    for _ in range(8):
        t.set((rng.randrange(2, 11), 0, rng.randrange(2, 11)), "minecraft:magma_block")
    put(t, (6, 0, 6), chest("mimod:chests/blackstone_ruin", "north"))
    t.set((6, 1, 6), "minecraft:polished_blackstone_pressure_plate", {"powered": "false"})
    put(t, (3, 1, 9), spawner("minecraft:blaze"))
    t.save("blackstone_ruin")


def nether_camp():
    """Campamento del Nether: tiendas de lana carmesí y deformada, hoguera de almas y cofre de viajero."""
    t = Template((11, 5, 11))
    t.fill((0, 0, 0), (10, 0, 10), "minecraft:soul_soil")
    clear(t)
    t.set((5, 1, 5), "minecraft:soul_campfire", {"facing": "north", "lit": "true", "signal_fire": "false", "waterlogged": "false"})
    for x0, color in ((1, "red"), (7, "cyan")):
        for z in range(1, 4):
            t.set((x0, 1, z), f"minecraft:{color}_wool")
            t.set((x0 + 2, 1, z), f"minecraft:{color}_wool")
            t.set((x0 + 1, 2, z), f"minecraft:{color}_wool")
    for x, z in ((3, 5), (7, 5), (5, 7)):
        t.set((x, 1, z), "minecraft:crimson_stem", {"axis": "x" if z == 7 else "z"})
    put(t, (9, 1, 9), chest("mimod:chests/nether_camp", "west"))
    t.save("nether_camp")


def wart_farm():
    """Huerto de verrugas: arena de almas con verrugas maduras, vallas de ladrillo del Nether y un granjero piglin."""
    t = Template((11, 4, 9))
    t.fill((0, 0, 0), (10, 0, 8), "minecraft:netherrack")
    clear(t)
    for x in range(1, 10):
        for z in range(1, 8):
            if x in (1, 9) or z in (1, 7):
                t.set((x, 1, z), "minecraft:nether_brick_fence", FENCE)
            else:
                t.set((x, 0, z), "minecraft:soul_sand")
                t.set((x, 1, z), "minecraft:nether_wart", {"age": str(2 + (x + z) % 2)})
    t.set((5, 1, 1), AIR)
    put(t, (0, 1, 0), chest("mimod:chests/nether_camp", "south"))
    t.entity((5, 1, 0), "minecraft:piglin")
    t.save("wart_farm")


def giant_ribcage():
    """Costillar gigante: columna y costillas de bloques de hueso sobre arena de almas, con un cofre bajo el cráneo."""
    t = Template((9, 10, 19))
    t.fill((0, 0, 0), (8, 0, 18), "minecraft:soul_sand")
    clear(t)
    for z in range(1, 18):
        t.set((4, 7, z), "minecraft:bone_block", {"axis": "z"})
        if z % 3 == 1 and 3 < z < 16:
            for side in (-1, 1):
                for dx, y in ((1, 7), (2, 6), (3, 5), (3, 4), (3, 3), (3, 2), (2, 1)):
                    t.set((4 + side * dx, y, z), "minecraft:bone_block", {"axis": "y"})
    t.fill((2, 1, 0), (6, 5, 3), "minecraft:bone_block", {"axis": "y"})
    t.fill((3, 2, 0), (5, 3, 0), AIR)
    put(t, (4, 1, 2), chest("mimod:chests/giant_ribcage", "south"))
    t.save("giant_ribcage")


def quartz_spires():
    """Agujas de cuarzo: pinchos de cuarzo y mena de cuarzo que salen del suelo, con un cofre entre ellas."""
    rng = random.Random(1512)
    t = Template((13, 14, 13))
    t.fill((0, 0, 0), (12, 0, 12), "minecraft:netherrack")
    clear(t)
    for _ in range(7):
        x, z, h = rng.randrange(1, 12), rng.randrange(1, 12), rng.randrange(4, 13)
        for y in range(1, h):
            t.set((x, y, z), "minecraft:quartz_pillar" if y < h - 2 else "minecraft:nether_quartz_ore", {"axis": "y"} if y < h - 2 else None)
            if y < h // 2:
                for dx, dz in ((1, 0), (0, 1)):
                    t.set((x + dx, y, z + dz), "minecraft:quartz_block")
    put(t, (6, 1, 6), chest("mimod:chests/quartz_spires", "north"))
    t.save("quartz_spires")


def anchor_altar():
    """Altar del ancla: plataforma de obsidiana llorona con un ancla de reaparición cargada y piedras brillantes."""
    t = Template((9, 6, 9))
    t.fill((0, 0, 0), (8, 0, 8), "minecraft:blackstone")
    clear(t)
    t.fill((2, 1, 2), (6, 1, 6), "minecraft:polished_blackstone")
    t.fill((3, 2, 3), (5, 2, 5), "minecraft:crying_obsidian")
    t.set((4, 3, 4), "minecraft:respawn_anchor", {"charges": "4"})
    for x, z in ((2, 2), (6, 2), (2, 6), (6, 6)):
        t.set((x, 2, z), "minecraft:polished_blackstone_wall", WALL_POST)
        t.set((x, 3, z), "minecraft:glowstone")
    put(t, (4, 1, 7), chest("mimod:chests/anchor_altar", "north"))
    t.save("anchor_altar")


def lava_shrine():
    """Santuario de lava: anillo de ladrillo del Nether alrededor de un foso de lava con un pedestal y su cofre en el centro."""
    t = Template((13, 6, 13))
    t.fill((0, 0, 0), (12, 0, 12), "minecraft:nether_bricks")
    clear(t)
    for x in range(1, 12):
        for z in range(1, 12):
            d = max(abs(x - 6), abs(z - 6))
            if 2 <= d <= 4:
                t.set((x, 0, z), "minecraft:lava", {"level": "0"})
            if d == 5 and (x + z) % 2 == 0:
                t.set((x, 1, z), "minecraft:red_nether_bricks")
                t.set((x, 2, z), "minecraft:nether_brick_fence", FENCE)
    t.fill((5, 0, 5), (7, 1, 7), "minecraft:chiseled_nether_bricks")
    put(t, (6, 2, 6), chest("mimod:chests/lava_shrine", "south"))
    for i in range(2, 5):
        t.set((6, 0, 6 + i), "minecraft:nether_brick_slab", {"type": "top", "waterlogged": "false"})
    put(t, (1, 1, 1), spawner("minecraft:magma_cube"))
    t.save("lava_shrine")


FORMATIONS_NETHER = ("basalt_hut", "blackstone_ruin", "nether_camp", "wart_farm", "giant_ribcage", "quartz_spires", "anchor_altar", "lava_shrine")


def write_json(rel, obj):
    path = os.path.join(DATA, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


VOID_BIOMES = ["mimod:void_forest", "mimod:ashen_wastes", "mimod:crystal_fields"]
OVERWORLD_BIOMES = ["#minecraft:is_forest", "#minecraft:is_taiga", "#minecraft:is_savanna", "minecraft:plains",
                    "minecraft:sunflower_plains", "minecraft:meadow", "minecraft:snowy_plains"]


def placement(spacing, separation, salt, frequency, avoid_villages):
    p = {"type": "minecraft:random_spread", "spacing": spacing, "separation": separation, "salt": salt}
    if frequency < 1.0:
        p["frequency"] = frequency
    if avoid_villages:
        p["exclusion_zone"] = {"other_set": "minecraft:villages", "chunk_count": 8}
    return p


def write_weathering():
    """Envejecido al colocar: musgo y grietas al azar en ladrillos y piedra (no toca cofres ni bloques del mod)."""
    def rule(block, out, chance):
        return {"location_predicate": {"predicate_type": "minecraft:always_true"},
                "input_predicate": {"predicate_type": "minecraft:random_block_match", "block": block, "probability": chance},
                "output_state": {"Name": out}}
    write_json("worldgen/processor_list/weathering.json", {"processors": [{"processor_type": "minecraft:rule", "rules": [
        rule("minecraft:stone_bricks", "minecraft:mossy_stone_bricks", 0.12),
        rule("minecraft:stone_bricks", "minecraft:cracked_stone_bricks", 0.08),
        rule("minecraft:cobblestone", "minecraft:mossy_cobblestone", 0.15),
        rule("minecraft:deepslate_bricks", "minecraft:cracked_deepslate_bricks", 0.1),
        rule("minecraft:polished_blackstone_bricks", "minecraft:cracked_polished_blackstone_bricks", 0.1),
        rule("minecraft:oak_planks", "minecraft:stripped_oak_wood", 0.04)]}, {"processor_type": "mimod:biome_palette"}]})


def register(name, adaptation, spacing, separation, salt, spawns, biomes=VOID_BIOMES, height=None, step="surface_structures",
             heightmap="WORLD_SURFACE_WG", variants=1, frequency=1.0, avoid_villages=None, safe=False):
    """height=None: sobre la superficie; un número: altura fija (flotante o enterrada).
    variants: plantillas name, name_2, ... elegidas al azar. Todas pasan por el procesador mimod:weathering (musgo y grietas).
    avoid_villages: por defecto, las de superficie del mundo normal no salen a menos de 8 chunks de una aldea."""
    write_json(f"worldgen/template_pool/{name}/start.json", {
        "fallback": "minecraft:empty",
        "elements": [{"weight": 1, "element": {"element_type": "minecraft:single_pool_element", "location": f"mimod:{variant_name(name, v)}",
                                               "projection": "rigid", "processors": "mimod:weathering"}} for v in range(variants)]})
    structure = {
        "type": "minecraft:jigsaw",
        "biomes": f"#mimod:has_structure/{name}",
        "step": step,
        "terrain_adaptation": adaptation,
        "spawn_overrides": {"monster": {"bounding_box": "full", "spawns": [
            {"type": t if ":" in t else f"mimod:{t}", "weight": w, "minCount": a, "maxCount": b} for t, w, a, b in spawns]}} if spawns
        else {"monster": {"bounding_box": "full", "spawns": []}} if safe else {},  # safe: sin monstruos naturales dentro
        "start_pool": f"mimod:{name}/start",
        "size": 1,
        "start_height": {"absolute": 0 if height is None else height},
        "max_distance_from_center": 80,
        "use_expansion_hack": False}
    if height is None:
        structure["project_start_to_heightmap"] = heightmap
    write_json(f"worldgen/structure/{name}.json", structure)
    write_json(f"worldgen/structure_set/{name}.json", {
        "structures": [{"structure": f"mimod:{name}", "weight": 1}],
        "placement": placement(spacing, separation, salt, frequency,
                               height is None and biomes is not VOID_BIOMES if avoid_villages is None else avoid_villages)})
    write_json(f"tags/worldgen/biome/has_structure/{name}.json", {"replace": False, "values": biomes})


# ------------------------------------------------------------------------------------------- botín de los cofres nuevos
VALUABLE = ("diamond", "emerald", "netherite", "totem", "golden_apple", "elytra", "umbrite", "draconite", "resonite", "jade", "opal",
            "garnet", "refining_crystal", "heart_of_the_sea", "_block", "cyclops", "_sword", "_chestplate", "_axe", "trident", "template",
            "experience_bottle", "echo_shard", "nether_star", "backpack", "wind_totem", "dragon")


def valuable(entry):
    """Diamantes, gemas, tótems, manzanas de oro, bloques, equipo y todo lo encantado."""
    return len(entry) > 4 and bool(entry[4]) or any(word in entry[0] for word in VALUABLE)


def loot(name, rolls, entries):
    """entries: (objeto, peso, mín, máx[, encantar]). Lo valioso sale la mitad de veces; lo común, igual que antes."""
    pool_entries = []
    for e in entries:
        item, weight, lo, hi = e[:4]
        if not valuable(e):
            weight *= 2
        functions = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}] if hi > 1 else []
        if len(e) > 4 and e[4] == "levels":
            functions.append({"function": "minecraft:enchant_with_levels", "levels": {"type": "minecraft:uniform", "min": 30, "max": 39}})
        elif len(e) > 4 and e[4] == "treasure":
            functions.append({"function": "minecraft:enchant_randomly", "options": "#minecraft:treasure"})
        elif len(e) > 4 and e[0] == "minecraft:potion":
            functions.append({"function": "minecraft:set_potion", "id": "minecraft:" + e[4]})
        elif len(e) > 4 and e[4]:
            functions.append({"function": "minecraft:enchant_randomly"})
        entry = {"type": "minecraft:item", "name": item, "weight": weight}
        if functions:
            entry["functions"] = functions
        pool_entries.append(entry)
    # tirada vacía con el peso de lo valioso: cada tirada da algo valioso la mitad de veces que antes
    pool_entries.append({"type": "minecraft:empty", "weight": sum(e[1] for e in entries if valuable(e))})
    write_json(f"loot_table/chests/{name}.json", {"type": "minecraft:chest", "pools": [
        {"rolls": {"type": "minecraft:uniform", "min": rolls[0], "max": rolls[1]}, "entries": pool_entries}]})


def write_loot():
    basic = [("minecraft:bread", 20, 2, 6), ("minecraft:apple", 15, 1, 4), ("minecraft:torch", 15, 4, 12), ("minecraft:coal", 15, 2, 8),
             ("minecraft:iron_ingot", 10, 1, 4), ("minecraft:gold_ingot", 6, 1, 3), ("minecraft:string", 10, 2, 6),
             ("minecraft:map", 4, 1, 1), ("minecraft:compass", 3, 1, 1), ("mimod:waystone", 3, 1, 1), ("mimod:totem_core", 2, 1, 1)]
    loot("traveler_camp", (3, 6), basic + [("minecraft:leather", 10, 2, 5), ("minecraft:cooked_beef", 12, 2, 5), ("mimod:treasure_map", 3, 1, 1)])
    loot("stone_ruin", (3, 6), basic + [("minecraft:emerald", 6, 1, 3), ("minecraft:iron_sword", 4, 1, 1, True),
                                        ("minecraft:diamond", 2, 1, 2), ("minecraft:totem_of_undying", 1, 1, 1)])
    loot("abandoned_cabin", (3, 7), basic + [("minecraft:book", 8, 1, 3), ("minecraft:iron_axe", 4, 1, 1, True),
                                             ("minecraft:experience_bottle", 4, 2, 6), ("mimod:backpack", 2, 1, 1)])
    loot("dungeon", (5, 8), [("minecraft:diamond", 10, 1, 3), ("minecraft:emerald", 12, 2, 6), ("minecraft:golden_apple", 8, 1, 2),
                             ("mimod:refining_crystal", 6, 1, 2), ("mimod:totem_core", 5, 1, 1), ("minecraft:experience_bottle", 10, 3, 8),
                             ("minecraft:iron_sword", 5, 1, 1, True), ("minecraft:diamond_sword", 2, 1, 1, True), ("mimod:explorer_compass", 3, 1, 1),
                             ("minecraft:book", 6, 1, 1, True), ("minecraft:totem_of_undying", 1, 1, 1)])
    loot("void_fortress", (5, 9), [("mimod:void_shard", 20, 2, 6), ("minecraft:diamond", 10, 1, 4), ("minecraft:ender_pearl", 12, 2, 5),
                                   ("mimod:umbrite", 8, 1, 3), ("mimod:refining_crystal", 4, 1, 1), ("mimod:void_sword", 3, 1, 1, True),
                                   ("mimod:void_chestplate", 2, 1, 1, True), ("mimod:cyclops_eye", 4, 1, 1), ("mimod:totem_core", 5, 1, 2),
                                   ("minecraft:totem_of_undying", 2, 1, 1), ("minecraft:golden_apple", 6, 1, 2), ("mimod:wind_totem", 2, 1, 1)])
    loot("dragon_citadel", (5, 9), [("mimod:draconite", 12, 1, 3), ("minecraft:diamond", 10, 2, 5), ("minecraft:gold_block", 8, 1, 2),
                                    ("minecraft:enchanted_golden_apple", 2, 1, 1), ("mimod:refining_crystal", 5, 1, 2),
                                    ("minecraft:netherite_scrap", 4, 1, 2), ("mimod:flame_totem", 2, 1, 1), ("mimod:storm_totem", 2, 1, 1),
                                    ("minecraft:totem_of_undying", 3, 1, 1), ("minecraft:dragon_breath", 6, 1, 3), ("minecraft:elytra", 1, 1, 1),
                                    ("minecraft:diamond_sword", 4, 1, 1, True)])
    loot("sculk_cathedral", (5, 9), [("minecraft:echo_shard", 14, 1, 4), ("mimod:resonite", 8, 1, 2), ("minecraft:experience_bottle", 12, 4, 10),
                                     ("minecraft:sculk_catalyst", 6, 1, 1), ("mimod:refining_crystal", 5, 1, 2), ("mimod:echo_totem", 2, 1, 1),
                                     ("mimod:night_totem", 3, 1, 1), ("minecraft:totem_of_undying", 2, 1, 1), ("minecraft:diamond", 8, 2, 5),
                                     ("minecraft:book", 6, 1, 1, True), ("minecraft:disc_fragment_5", 4, 1, 3)])

    books = [("minecraft:book", 14, 1, 1, "levels"), ("minecraft:book", 6, 1, 1, "treasure")]
    loot("wizard_tower", (4, 7), books + [("minecraft:book", 10, 2, 5), ("minecraft:lapis_lazuli", 14, 4, 12),
                                          ("minecraft:experience_bottle", 12, 3, 8), ("minecraft:amethyst_shard", 8, 2, 6),
                                          ("minecraft:potion", 6, 1, 1), ("mimod:refining_crystal", 4, 1, 1), ("minecraft:ender_pearl", 6, 1, 3)])
    loot("mage_altar", (6, 9), books + [("minecraft:book", 16, 1, 1, "levels"), ("mimod:refining_crystal", 8, 1, 2), ("minecraft:diamond", 8, 2, 5),
                                        ("minecraft:totem_of_undying", 3, 1, 1), ("minecraft:enchanted_golden_apple", 1, 1, 1),
                                        ("minecraft:experience_bottle", 10, 6, 16), ("mimod:totem_core", 4, 1, 2)])
    loot("void_shipwreck", (4, 8), [("mimod:void_shard", 18, 2, 6), ("minecraft:emerald", 12, 2, 6), ("minecraft:gold_ingot", 12, 2, 6),
                                    ("minecraft:prismarine_crystals", 10, 2, 6), ("minecraft:nautilus_shell", 5, 1, 2), ("mimod:umbrite", 5, 1, 2),
                                    ("mimod:treasure_map", 6, 1, 1), ("minecraft:diamond", 5, 1, 2), ("minecraft:trident", 1, 1, 1, True),
                                    ("minecraft:book", 4, 1, 1, "treasure")])
    loot("sunken_temple", (5, 9), [("minecraft:heart_of_the_sea", 2, 1, 1), ("minecraft:prismarine_shard", 14, 3, 8), ("minecraft:sponge", 6, 1, 3),
                                   ("minecraft:gold_block", 6, 1, 2), ("minecraft:diamond", 8, 2, 4), ("mimod:resonite", 5, 1, 2),
                                   ("minecraft:trident", 2, 1, 1, True), ("minecraft:book", 6, 1, 1, "treasure"), ("mimod:refining_crystal", 4, 1, 1),
                                   ("minecraft:enchanted_golden_apple", 1, 1, 1), ("minecraft:totem_of_undying", 2, 1, 1)])

    # aventuras
    loot("wind_temple", (4, 8), [("mimod:roc_feather", 16, 1, 3), ("minecraft:phantom_membrane", 10, 1, 4), ("minecraft:diamond", 8, 1, 3),
                                 ("minecraft:elytra", 1, 1, 1), ("mimod:wind_totem", 3, 1, 1), ("mimod:treasure_map", 6, 1, 1),
                                 ("minecraft:feather", 14, 3, 9), ("mimod:refining_crystal", 4, 1, 2), ("minecraft:book", 5, 1, 1, True)])
    loot("dwarf_city", (4, 8), [("minecraft:iron_ingot", 18, 3, 9), ("minecraft:gold_ingot", 12, 2, 6), ("minecraft:diamond", 6, 1, 3),
                                ("minecraft:netherite_scrap", 2, 1, 1), ("mimod:refining_crystal", 6, 1, 2), ("minecraft:iron_pickaxe", 5, 1, 1, True),
                                ("minecraft:diamond_pickaxe", 2, 1, 1, True), ("mimod:ore_bag", 1, 1, 1), ("mimod:treasure_map", 5, 1, 1),
                                ("minecraft:coal", 14, 4, 12)])
    loot("crystal_geode", (6, 9), [("mimod:glow_crystal", 16, 2, 6), ("minecraft:amethyst_shard", 16, 4, 12), ("minecraft:diamond", 10, 2, 5),
                                   ("mimod:refining_crystal", 8, 1, 3), ("minecraft:emerald", 10, 2, 6), ("mimod:totem_core", 4, 1, 2),
                                   ("minecraft:totem_of_undying", 2, 1, 1), ("minecraft:enchanted_golden_apple", 1, 1, 1)])
    loot("piglin_fortress", (4, 8), [("minecraft:gold_ingot", 18, 3, 9), ("minecraft:gold_block", 6, 1, 2), ("minecraft:netherite_scrap", 4, 1, 2),
                                     ("minecraft:golden_carrot", 10, 2, 6), ("minecraft:crying_obsidian", 8, 1, 4), ("minecraft:golden_sword", 5, 1, 1, True),
                                     ("minecraft:fire_charge", 8, 2, 6), ("mimod:treasure_map", 4, 1, 1), ("minecraft:ancient_debris", 2, 1, 1)])
    loot("grand_castle", (5, 9), [("minecraft:iron_ingot", 20, 3, 8), ("minecraft:gold_ingot", 14, 2, 6), ("minecraft:diamond", 8, 1, 3),
                                  ("minecraft:emerald", 10, 2, 6), ("minecraft:golden_apple", 5, 1, 2), ("minecraft:diamond_sword", 3, 1, 1, "levels"),
                                  ("minecraft:diamond_chestplate", 3, 1, 1, "levels"), ("minecraft:book", 6, 1, 1, "treasure"),
                                  ("mimod:refining_crystal", 4, 1, 2), ("minecraft:bread", 20, 4, 10)])
    loot("castle_throne", (10, 14), [("minecraft:netherite_ingot", 6, 1, 3), ("minecraft:diamond_block", 6, 1, 3),
                                    ("minecraft:enchanted_golden_apple", 4, 1, 2), ("minecraft:totem_of_undying", 4, 1, 2),
                                    ("minecraft:nether_star", 3, 1, 1), ("mimod:refining_crystal", 10, 3, 6),
                                    ("minecraft:netherite_sword", 3, 1, 1, "levels"), ("minecraft:book", 8, 1, 2, "treasure"),
                                    ("minecraft:elytra", 2, 1, 1), ("minecraft:emerald_block", 8, 2, 5)])
    loot("piglin_throne", (6, 10), [("minecraft:netherite_ingot", 3, 1, 1), ("minecraft:netherite_scrap", 8, 1, 3), ("minecraft:gold_block", 12, 2, 4),
                                    ("minecraft:enchanted_golden_apple", 2, 1, 1), ("minecraft:golden_axe", 6, 1, 1, "levels"),
                                    ("mimod:refining_crystal", 8, 1, 3), ("mimod:flame_totem", 3, 1, 1), ("minecraft:totem_of_undying", 3, 1, 1),
                                    ("minecraft:netherite_upgrade_smithing_template", 2, 1, 1), ("minecraft:diamond", 10, 2, 6)])
    # aldea medieval
    loot("medieval_market", (3, 6), [("minecraft:bread", 14, 2, 6), ("minecraft:apple", 12, 2, 5), ("minecraft:emerald", 10, 1, 4),
                                     ("minecraft:leather", 8, 1, 4), ("minecraft:white_wool", 8, 1, 4), ("minecraft:pumpkin_pie", 6, 1, 3),
                                     ("minecraft:cookie", 6, 2, 6), ("mimod:treasure_map", 2, 1, 1)])
    loot("medieval_smithy", (3, 6), [("minecraft:iron_ingot", 16, 2, 6), ("minecraft:coal", 14, 3, 8), ("minecraft:iron_sword", 5, 1, 1),
                                     ("minecraft:iron_helmet", 4, 1, 1), ("minecraft:iron_boots", 4, 1, 1), ("minecraft:shield", 4, 1, 1),
                                     ("minecraft:gold_ingot", 6, 1, 3), ("mimod:refining_crystal", 2, 1, 1)])
    loot("medieval_house", (2, 5), [("minecraft:bread", 16, 1, 4), ("minecraft:wheat_seeds", 12, 2, 8), ("minecraft:carrot", 10, 1, 4),
                                    ("minecraft:torch", 10, 2, 6), ("minecraft:emerald", 6, 1, 2), ("minecraft:book", 4, 1, 2),
                                    ("minecraft:string", 6, 1, 4)])
    # torres de jefe por bioma (cofres de la torre y del altar; el jefe tira la tabla 1 + nivel/8 veces)
    tower_base = [("minecraft:emerald", 14, 2, 6), ("minecraft:diamond", 6, 1, 3), ("mimod:refining_crystal", 6, 1, 2),
                  ("minecraft:golden_apple", 5, 1, 2), ("minecraft:experience_bottle", 10, 2, 6), ("mimod:treasure_map", 3, 1, 1),
                  ("minecraft:book", 4, 1, 1, True), ("mimod:totem_core", 2, 1, 1)]
    extras = {
        "desert": [("minecraft:gold_ingot", 14, 3, 8), ("minecraft:golden_sword", 4, 1, 1, True), ("minecraft:sand", 6, 4, 12)],
        "snow": [("minecraft:blue_ice", 8, 2, 6), ("minecraft:bow", 4, 1, 1, True), ("minecraft:arrow", 10, 6, 16)],
        "jungle": [("minecraft:cocoa_beans", 10, 3, 8), ("minecraft:string", 12, 4, 10), ("minecraft:spider_eye", 8, 2, 5)],
        "swamp": [("minecraft:slime_ball", 12, 2, 6), ("minecraft:potion", 6, 1, 1), ("minecraft:glowstone_dust", 8, 2, 6)],
        "mountain": [("mimod:cyclops_eye", 6, 1, 2), ("minecraft:emerald", 10, 2, 5), ("minecraft:iron_block", 4, 1, 2)],
        "ocean": [("minecraft:prismarine_crystals", 12, 2, 6), ("minecraft:heart_of_the_sea", 1, 1, 1), ("minecraft:trident", 2, 1, 1, True)],
        "savanna": [("minecraft:saddle", 6, 1, 1), ("minecraft:crossbow", 4, 1, 1, True), ("minecraft:leather", 10, 3, 8)],
        "forest": [("minecraft:iron_ingot", 14, 3, 8), ("minecraft:iron_axe", 4, 1, 1, True), ("minecraft:apple", 10, 2, 6)],
    }
    for key, extra in extras.items():
        loot(f"biome_tower_{key}", (3, 6), tower_base + extra)
    loot("bandit_camp", (3, 6), [("minecraft:emerald", 12, 2, 6), ("minecraft:gold_ingot", 10, 1, 4), ("minecraft:iron_ingot", 10, 2, 5),
                                 ("minecraft:bread", 10, 2, 5), ("minecraft:leather", 8, 2, 5), ("minecraft:saddle", 3, 1, 1),
                                 ("minecraft:iron_sword", 4, 1, 1, True), ("minecraft:crossbow", 3, 1, 1, True), ("mimod:treasure_map", 3, 1, 1),
                                 ("minecraft:diamond", 2, 1, 2), ("mimod:garnet", 3, 1, 2)])
    loot("biome_tower_sky_gardens", (4, 7), tower_base + [("minecraft:cherry_sapling", 10, 1, 3), ("minecraft:honey_bottle", 10, 1, 3),
                                                          ("mimod:roc_feather", 8, 1, 2), ("mimod:jade", 5, 1, 3),
                                                          ("minecraft:golden_apple", 4, 1, 2), ("mimod:wind_totem", 2, 1, 1)])
    loot("biome_tower_frost_spires", (4, 7), tower_base + [("minecraft:blue_ice", 10, 2, 6), ("minecraft:powder_snow_bucket", 6, 1, 1),
                                                           ("mimod:roc_feather", 8, 1, 2), ("mimod:opal", 5, 1, 3),
                                                           ("minecraft:diamond_sword", 3, 1, 1, True), ("mimod:wind_totem", 2, 1, 1)])
    # subterráneo
    deep = [("minecraft:iron_ingot", 14, 2, 6), ("minecraft:gold_ingot", 10, 2, 5), ("minecraft:emerald", 10, 1, 4),
            ("minecraft:diamond", 4, 1, 2), ("minecraft:experience_bottle", 8, 2, 5), ("minecraft:book", 6, 1, 1, True)]
    loot("cave_ruin", (2, 4), [("minecraft:torch", 15, 3, 8), ("minecraft:bread", 12, 1, 3), ("minecraft:coal", 14, 2, 6),
                               ("minecraft:iron_nugget", 12, 3, 9), ("minecraft:raw_iron", 8, 1, 3), ("minecraft:bone", 10, 1, 4),
                               ("minecraft:name_tag", 2, 1, 1), ("mimod:treasure_map", 2, 1, 1)])
    loot("underground_ruins", (3, 6), deep + [("minecraft:iron_pickaxe", 4, 1, 1, True), ("minecraft:rail", 8, 4, 12)])
    loot("buried_temple", (4, 7), deep + [("minecraft:gold_block", 4, 1, 2), ("minecraft:golden_apple", 5, 1, 2),
                                           ("minecraft:totem_of_undying", 2, 1, 1), ("minecraft:enchanted_golden_apple", 1, 1, 1)])
    hoard = [("minecraft:gold_ingot", 20, 4, 12), ("minecraft:gold_nugget", 16, 8, 24), ("minecraft:diamond", 8, 1, 4),
             ("minecraft:emerald", 10, 2, 6), ("minecraft:golden_apple", 4, 1, 2), ("minecraft:enchanted_golden_apple", 1, 1, 1),
             ("minecraft:book", 6, 1, 1, "treasure"), ("minecraft:golden_sword", 4, 1, 1, "levels"), ("minecraft:diamond_chestplate", 2, 1, 1, True)]
    for element, extra in (("fire", "minecraft:blaze_powder"), ("ice", "minecraft:blue_ice"), ("lightning", "minecraft:lightning_rod")):
        loot(f"dragon_roost_{element}", (4, 7), hoard + [(f"mimod:{element}_dragon_scale", 12, 2, 6), (extra, 10, 2, 6)])
    loot("dragon_hoard_cave", (5, 8), hoard + [("mimod:fire_dragon_scale", 6, 2, 5), ("mimod:ice_dragon_scale", 6, 2, 5),
                                                ("mimod:lightning_dragon_scale", 6, 2, 5), ("minecraft:gold_block", 4, 1, 3)])
    loot("dragon_hunter_camp", (3, 6), [("minecraft:arrow", 20, 8, 24), ("minecraft:crossbow", 6, 1, 1, True), ("minecraft:iron_ingot", 12, 2, 6),
                                        ("minecraft:cooked_beef", 14, 2, 6), ("minecraft:leather", 10, 2, 6), ("minecraft:spectral_arrow", 8, 4, 12),
                                        ("mimod:fire_dragon_scale", 3, 1, 3), ("mimod:ice_dragon_scale", 3, 1, 3), ("mimod:lightning_dragon_scale", 3, 1, 3),
                                        ("mimod:treasure_map", 3, 1, 1)])
    loot("lighthouse", (3, 6), basic + [("minecraft:spyglass", 6, 1, 1), ("minecraft:cod", 12, 2, 6), ("minecraft:heart_of_the_sea", 1, 1, 1),
                                        ("minecraft:nautilus_shell", 6, 1, 2), ("mimod:treasure_map", 5, 1, 1), ("minecraft:prismarine_shard", 8, 2, 6)])
    loot("abandoned_mine", (4, 7), [("minecraft:raw_iron", 18, 3, 9), ("minecraft:raw_gold", 12, 2, 6), ("minecraft:raw_copper", 14, 4, 12),
                                    ("minecraft:coal", 16, 4, 12), ("minecraft:diamond", 5, 1, 3), ("minecraft:emerald", 6, 1, 3),
                                    ("minecraft:iron_pickaxe", 6, 1, 1, True), ("minecraft:rail", 12, 4, 12), ("minecraft:torch", 12, 4, 12),
                                    ("mimod:ore_bag", 1, 1, 1), ("minecraft:tnt", 4, 1, 3), ("minecraft:diamond_pickaxe", 1, 1, 1, True)])
    loot("witch_tower", (4, 7), [("mimod:mandrake", 10, 1, 3), ("mimod:echinacea", 10, 1, 3), ("mimod:lavender", 10, 1, 3),
                                 ("mimod:ginseng", 8, 1, 2), ("mimod:herbal_remedy", 8, 1, 3), ("mimod:herbal_elixir", 2, 1, 1),
                                 ("minecraft:glass_bottle", 12, 2, 6), ("minecraft:nether_wart", 10, 2, 6), ("minecraft:glowstone_dust", 10, 2, 6),
                                 ("minecraft:redstone", 10, 2, 8), ("minecraft:spider_eye", 10, 1, 4), ("minecraft:book", 4, 1, 1, "treasure")])
    loot("mountain_monastery", (4, 7), [("minecraft:book", 14, 1, 1, "treasure"), ("minecraft:book", 10, 1, 1, True),
                                        ("minecraft:experience_bottle", 10, 2, 6), ("minecraft:lapis_lazuli", 12, 4, 12),
                                        ("minecraft:paper", 12, 3, 9), ("minecraft:candle", 10, 2, 5), ("minecraft:golden_apple", 3, 1, 1),
                                        ("minecraft:bread", 12, 2, 6), ("minecraft:enchanted_golden_apple", 1, 1, 1)])
    loot("pirate_ship", (4, 8), [("mimod:treasure_map", 12, 1, 1), ("minecraft:gold_ingot", 16, 3, 9), ("minecraft:gold_nugget", 16, 8, 24),
                                 ("minecraft:emerald", 10, 2, 6), ("minecraft:diamond", 5, 1, 3), ("minecraft:gunpowder", 12, 2, 6), ("minecraft:iron_sword", 6, 1, 1, True), ("minecraft:crossbow", 4, 1, 1, True),
                                 ("minecraft:compass", 8, 1, 1), ("minecraft:spyglass", 5, 1, 1), ("minecraft:heart_of_the_sea", 1, 1, 1)])
    loot("gladiator_arena", (6, 9), [("minecraft:diamond", 12, 2, 5), ("minecraft:emerald", 14, 4, 10), ("minecraft:golden_apple", 8, 1, 3),
                                     ("minecraft:diamond_sword", 6, 1, 1, "levels"), ("minecraft:diamond_chestplate", 4, 1, 1, "levels"),
                                     ("minecraft:enchanted_golden_apple", 2, 1, 1), ("minecraft:totem_of_undying", 3, 1, 1),
                                     ("minecraft:experience_bottle", 12, 4, 10), ("mimod:refining_crystal", 6, 1, 2)])
    loot("inn", (4, 7), basic + [("minecraft:cooked_beef", 12, 2, 6), ("minecraft:cake", 4, 1, 1), ("minecraft:emerald", 8, 2, 6),
                                 ("minecraft:potion", 6, 1, 1, "healing"), ("minecraft:book", 4, 1, 1, True), ("mimod:endless_ration", 2, 1, 1, False), ("mimod:hero_badge", 2, 1, 1, False)])
    loot("campsite", (3, 6), basic + [("minecraft:cooked_porkchop", 12, 2, 5), ("minecraft:compass", 4, 1, 1), ("minecraft:lead", 6, 1, 2),
                                      ("minecraft:iron_ingot", 8, 1, 4)])
    loot("farmstead", (4, 8), basic + [("minecraft:wheat_seeds", 14, 4, 12), ("minecraft:carrot", 12, 2, 8), ("minecraft:pumpkin_seeds", 8, 2, 6),
                                       ("minecraft:bone_meal", 12, 4, 10), ("minecraft:golden_carrot", 4, 1, 3), ("minecraft:emerald", 6, 1, 4), ("mimod:antidote_amulet", 2, 1, 1, False)])
    loot("watchtower", (4, 7), basic + [("minecraft:arrow", 14, 6, 16), ("minecraft:crossbow", 4, 1, 1, True), ("minecraft:spyglass", 5, 1, 1),
                                        ("minecraft:iron_ingot", 10, 2, 5), ("minecraft:diamond", 2, 1, 2), ("mimod:swift_anklet", 2, 1, 1, False), ("mimod:owl_monocle", 2, 1, 1, False), ("mimod:long_arm_ring", 2, 1, 1, False)])
    loot("mausoleum", (5, 8), basic + [("minecraft:bone", 14, 2, 8), ("minecraft:gold_ingot", 10, 2, 5), ("minecraft:diamond", 3, 1, 2),
                                       ("minecraft:golden_apple", 3, 1, 1), ("minecraft:book", 6, 1, 1, True), ("minecraft:totem_of_undying", 1, 1, 1), ("mimod:bone_bracelet", 2, 1, 1, False), ("mimod:holy_cross", 2, 1, 1, False), ("mimod:shadow_scarf", 2, 1, 1, False)])
    loot("supply_cache", (3, 6), basic + [("minecraft:iron_ingot", 10, 1, 4), ("minecraft:arrow", 10, 4, 12), ("minecraft:cooked_cod", 10, 2, 5),
                                          ("minecraft:leather", 10, 2, 6), ("minecraft:map", 4, 1, 1), ("mimod:climber_belt", 2, 1, 1, False), ("mimod:miner_claws", 2, 1, 1, False)])
    loot("badlands_pyramid", (6, 9), basic + [("minecraft:gold_ingot", 14, 2, 7), ("minecraft:emerald", 10, 2, 6), ("minecraft:diamond", 5, 1, 3),
                                              ("minecraft:golden_apple", 4, 1, 2), ("minecraft:enchanted_golden_apple", 1, 1, 1),
                                              ("minecraft:book", 6, 1, 1, True), ("minecraft:golden_horse_armor", 4, 1, 1), ("mimod:magma_skull", 2, 1, 1, False), ("mimod:clover_scarf", 2, 1, 1, False), ("mimod:power_gauntlet", 2, 1, 1, False)])
    loot("end_shipwreck", (5, 8), [("minecraft:ender_pearl", 14, 1, 4), ("minecraft:chorus_fruit", 12, 2, 8), ("minecraft:diamond", 6, 1, 3),
                                   ("minecraft:shulker_shell", 6, 1, 2), ("minecraft:diamond_sword", 3, 1, 1, "levels"),
                                   ("minecraft:diamond_chestplate", 3, 1, 1, "levels"), ("minecraft:experience_bottle", 8, 2, 6),
                                   ("minecraft:elytra", 1, 1, 1), ("mimod:feather_charm", 2, 1, 1, False), ("mimod:return_totem", 2, 1, 1, False), ("mimod:pebble_charm", 2, 1, 1, False)])
    loot("basalt_hut", (3, 6), [("minecraft:gold_ingot", 14, 2, 6), ("minecraft:quartz", 12, 4, 12), ("minecraft:blaze_powder", 8, 1, 4),
                                ("minecraft:golden_carrot", 8, 2, 5), ("mimod:magma_skull", 2, 1, 1, False)])
    loot("blackstone_ruin", (4, 7), [("minecraft:gold_ingot", 14, 2, 7), ("minecraft:gilded_blackstone", 10, 1, 4), ("minecraft:netherite_scrap", 3, 1, 1),
                                     ("minecraft:golden_apple", 4, 1, 2), ("minecraft:book", 5, 1, 1, True), ("mimod:ember_gauntlet", 2, 1, 1, False)])
    loot("nether_camp", (3, 6), [("minecraft:cooked_porkchop", 14, 2, 6), ("minecraft:fire_charge", 10, 2, 5), ("minecraft:gold_nugget", 14, 6, 18),
                                 ("minecraft:potion", 6, 1, 1, "fire_resistance"), ("minecraft:crimson_fungus", 8, 1, 3)])
    loot("giant_ribcage", (4, 7), [("minecraft:bone", 16, 4, 12), ("minecraft:bone_block", 10, 2, 6), ("minecraft:ghast_tear", 6, 1, 2),
                                   ("minecraft:diamond", 3, 1, 2), ("mimod:bone_bracelet", 3, 1, 1, False)])
    loot("quartz_spires", (3, 6), [("minecraft:quartz", 16, 6, 18), ("minecraft:quartz_block", 10, 2, 6), ("minecraft:experience_bottle", 6, 2, 5),
                                   ("minecraft:diamond", 3, 1, 2)])
    loot("anchor_altar", (4, 6), [("minecraft:glowstone_dust", 14, 4, 12), ("minecraft:crying_obsidian", 10, 2, 5), ("minecraft:ender_pearl", 8, 1, 3),
                                  ("minecraft:respawn_anchor", 2, 1, 1), ("mimod:return_totem", 1, 1, 1, False)])
    loot("lava_shrine", (5, 8), [("minecraft:magma_cream", 14, 2, 6), ("minecraft:gold_block", 4, 1, 2), ("minecraft:netherite_scrap", 4, 1, 2),
                                 ("minecraft:enchanted_golden_apple", 1, 1, 1), ("minecraft:book", 6, 1, 1, True), ("mimod:spark_amulet", 2, 1, 1, False)])
    loot("cursed_cemetery", (4, 7), basic + [("minecraft:bone", 14, 2, 8), ("minecraft:rotten_flesh", 12, 2, 6), ("minecraft:gold_ingot", 8, 1, 4),
                                             ("minecraft:diamond", 3, 1, 2), ("minecraft:book", 4, 1, 1, True), ("minecraft:wither_skeleton_skull", 1, 1, 1)])
    loot("abyss_temple", (6, 9), [("minecraft:diamond", 12, 2, 5), ("minecraft:heart_of_the_sea", 6, 1, 1), ("minecraft:trident", 4, 1, 1),
                                  ("minecraft:prismarine_crystals", 14, 4, 12), ("minecraft:nautilus_shell", 10, 1, 3), ("minecraft:emerald", 12, 4, 10),
                                  ("minecraft:book", 6, 1, 1, True)])
    loot("abyss_temple_vault", (3, 6), basic + [("minecraft:prismarine_shard", 14, 4, 12), ("minecraft:gold_ingot", 10, 2, 6),
                                                ("minecraft:nautilus_shell", 6, 1, 2)])
    breathing = [("minecraft:potion", 14, 1, 2, "water_breathing"), ("minecraft:potion", 6, 1, 1, "long_water_breathing")]
    loot("abyss_shipwreck", (4, 7), basic + breathing + [("minecraft:gold_ingot", 10, 2, 6), ("minecraft:emerald", 8, 2, 6),
                                                         ("minecraft:heart_of_the_sea", 2, 1, 1), ("mimod:treasure_map", 3, 1, 1)])
    loot("coral_ruins", (3, 6), breathing + [("minecraft:prismarine_crystals", 14, 2, 8), ("minecraft:nautilus_shell", 8, 1, 2),
                                             ("minecraft:diamond", 4, 1, 2), ("minecraft:trident", 1, 1, 1), ("minecraft:book", 4, 1, 1, True)])
    loot("village_market", (3, 6), basic + [("minecraft:emerald", 10, 1, 4), ("minecraft:wheat", 12, 3, 9), ("minecraft:cooked_beef", 8, 2, 5),
                                            ("minecraft:leather", 8, 1, 4)])
    loot("village_tavern", (3, 6), [("minecraft:bread", 16, 2, 6), ("minecraft:cooked_porkchop", 12, 1, 4), ("minecraft:honey_bottle", 8, 1, 3),
                                    ("minecraft:potion", 6, 1, 2), ("minecraft:emerald", 8, 1, 3), ("minecraft:cake", 2, 1, 1)])
    loot("gladiator_arena_stands", (2, 5), basic + [("minecraft:arrow", 14, 4, 12), ("minecraft:iron_ingot", 10, 2, 5)])
    loot("crypt", (4, 7), deep + [("minecraft:bone", 14, 3, 8), ("minecraft:wither_skeleton_skull", 1, 1, 1),
                                   ("minecraft:iron_sword", 4, 1, 1, True), ("mimod:totem_core", 3, 1, 1)])
    loot("lost_city", (5, 8), deep + [("minecraft:echo_shard", 8, 1, 3), ("minecraft:diamond", 8, 1, 3),
                                       ("minecraft:music_disc_5", 1, 1, 1),
                                       ("mimod:refining_crystal", 5, 1, 2), ("minecraft:diamond_pickaxe", 3, 1, 1, True)])
    # cofres enterrados de los mapas del tesoro, según la dimensión
    gems = [("minecraft:diamond", 10, 1, 4), ("minecraft:emerald", 14, 2, 8), ("minecraft:gold_ingot", 14, 3, 9),
            ("mimod:refining_crystal", 6, 1, 2), ("minecraft:golden_apple", 6, 1, 2), ("mimod:treasure_map", 4, 1, 1)]
    loot("treasure_overworld", (5, 8), gems + [("minecraft:iron_ingot", 14, 3, 9), ("minecraft:heart_of_the_sea", 2, 1, 1),
                                               ("minecraft:book", 6, 1, 1, "treasure"), ("mimod:totem_core", 3, 1, 1)])
    loot("treasure_nether", (5, 8), gems + [("minecraft:netherite_scrap", 6, 1, 2), ("minecraft:gold_block", 6, 1, 2),
                                            ("minecraft:blaze_rod", 10, 2, 5), ("mimod:flame_totem", 2, 1, 1)])
    loot("treasure_end", (5, 8), gems + [("minecraft:ender_pearl", 12, 2, 6), ("minecraft:shulker_shell", 6, 1, 2),
                                         ("minecraft:elytra", 1, 1, 1), ("minecraft:dragon_breath", 6, 1, 3)])
    loot("treasure_void_lands", (5, 8), gems + [("mimod:void_shard", 14, 2, 6), ("mimod:umbrite", 8, 1, 3), ("mimod:wind_totem", 2, 1, 1)])
    loot("treasure_dragon_realm", (5, 8), gems + [("mimod:draconite", 10, 1, 3), ("minecraft:dragon_breath", 6, 1, 3),
                                                  ("mimod:storm_totem", 2, 1, 1)])
    loot("treasure_sculk_abyss", (5, 8), gems + [("minecraft:echo_shard", 10, 1, 4), ("mimod:resonite", 8, 1, 3),
                                                 ("mimod:echo_totem", 2, 1, 1)])
    loot("treasure_sky_realm", (5, 8), gems + [("mimod:roc_feather", 14, 1, 4), ("minecraft:phantom_membrane", 10, 2, 5),
                                               ("minecraft:elytra", 1, 1, 1), ("mimod:wind_totem", 3, 1, 1)])


if __name__ == "__main__":
    write_weathering()
    void_ruins()
    void_watchtower()
    register("void_ruins", "beard_thin", 16, 6, 74621503,
             [("void_watcher", 50, 2, 3), ("void_crossbowman", 30, 1, 3), ("crystal_stalker", 20, 1, 2)])
    register("void_watchtower", "beard_box", 28, 10, 91827364,
             [("void_crossbowman", 60, 2, 4), ("crystal_stalker", 40, 1, 3)])
    # mundo normal
    traveler_camp()
    for v in range(3):
        stone_ruin(v)
    abandoned_cabin()
    register("traveler_camp", "beard_thin", 26, 9, 51023847, [], OVERWORLD_BIOMES)
    register("stone_ruin", "beard_thin", 30, 11, 51023848, [], OVERWORLD_BIOMES, variants=3, frequency=0.85)
    register("abandoned_cabin", "beard_box", 34, 12, 51023849, [("minecraft:zombie", 60, 1, 2), ("minecraft:skeleton", 40, 1, 2)],
             ["#minecraft:is_forest", "#minecraft:is_taiga"])
    for v in range(3):
        dungeon(v)
    register("dungeon", "beard_box", 32, 12, 51023850, [], OVERWORLD_BIOMES + ["minecraft:desert", "#minecraft:is_jungle"], variants=3)
    wizard_tower()
    void_shipwreck()
    sunken_temple()
    register("wizard_tower", "beard_box", 40, 16, 51023851, [("minecraft:witch", 60, 1, 2), ("mimod:void_sorcerer", 40, 1, 1)],
             OVERWORLD_BIOMES + ["#minecraft:is_mountain"])
    register("void_shipwreck", "none", 28, 10, 51023852, [("minecraft:drowned", 100, 1, 3)], ["#minecraft:is_ocean"], heightmap="OCEAN_FLOOR_WG")
    register("sunken_temple", "none", 40, 16, 51023853, [("void_guardian", 100, 2, 4)], ["#minecraft:is_deep_ocean"], heightmap="OCEAN_FLOOR_WG")
    # dimensiones
    void_fortress()
    dragon_citadel()
    sculk_cathedral()
    register("void_fortress", "beard_box", 40, 16, 62034951,
             [("void_crossbowman", 40, 2, 4), ("void_watcher", 30, 1, 3), ("crystal_stalker", 30, 1, 2)])
    register("dragon_citadel", "none", 30, 12, 62034952, [("minecraft:enderman", 50, 1, 3), ("void_wyvern", 50, 1, 2)],
             ["mimod:dragon_highlands"], height=96)
    register("sculk_cathedral", "none", 36, 14, 62034953, [("sculk_stalker", 40, 1, 3), ("echo_archer", 30, 1, 2), ("echo_wraith", 30, 1, 2)],
             ["mimod:sculk_caverns", "mimod:echo_hollows", "mimod:silent_depths"], height=16, step="underground_structures")
    realm_arena("matriarch_nest", "dragon_matriarch_throne", ("minecraft:blackstone", "minecraft:polished_blackstone", "minecraft:magma_block"),
                ("minecraft:end_stone", "minecraft:end_stone_bricks"), ("minecraft:gilded_blackstone", "minecraft:polished_blackstone_bricks"),
                "minecraft:shroomlight", "float", 3101)
    realm_arena("herald_bastion", "scale_herald_throne", ("minecraft:end_stone_bricks", "minecraft:purpur_block"),
                ("minecraft:end_stone", "minecraft:end_stone_bricks"), ("minecraft:purpur_pillar", "minecraft:gold_block"),
                "minecraft:end_rod", "float", 3102)
    realm_arena("echo_sanctum", "echo_guardian_throne", ("minecraft:sculk", "minecraft:deepslate_tiles", "minecraft:sculk"),
                ("minecraft:deepslate_bricks", "minecraft:cracked_deepslate_bricks", "minecraft:sculk"), ("minecraft:reinforced_deepslate",),
                "minecraft:sea_lantern", "cave", 3103)
    realm_arena("weaver_lair", "sculk_weaver_throne", ("minecraft:sculk", "minecraft:tuff", "minecraft:sculk"),
                ("minecraft:tuff", "minecraft:deepslate", "minecraft:sculk"), ("minecraft:polished_tuff", "minecraft:sculk_catalyst"),
                "minecraft:ochre_froglight", "cave", 3104)
    realm_arena("kraken_grotto", "abyssal_kraken_throne", ("minecraft:dark_prismarine", "minecraft:gravel", "minecraft:sand"),
                ("minecraft:prismarine", "minecraft:dark_prismarine"), ("minecraft:prismarine_bricks", "minecraft:purpur_pillar"),
                "minecraft:sea_lantern", "water", 3105)
    register("matriarch_nest", "none", 32, 12, 62034961, [("drake_warrior", 50, 1, 2), ("wyrmling", 50, 1, 3)], ["mimod:dragon_highlands"], height=84)
    register("herald_bastion", "none", 32, 12, 62034962, [("drake_warrior", 60, 1, 2), ("scale_shaman", 40, 1, 1)], ["mimod:dragon_highlands"], height=104)
    register("echo_sanctum", "none", 30, 12, 62034963, [("echo_crawler", 60, 1, 2), ("resonant_wisp", 40, 1, 2)],
             ["mimod:sculk_caverns", "mimod:echo_hollows", "mimod:silent_depths"], height=30, step="underground_structures")
    register("weaver_lair", "none", 30, 12, 62034964, [("echo_crawler", 50, 1, 3), ("sculk_horror", 50, 1, 1)],
             ["mimod:sculk_caverns", "mimod:echo_hollows", "mimod:silent_depths"], height=44, step="underground_structures")
    register("kraken_grotto", "none", 36, 14, 62034965, [("abyss_angler", 50, 1, 2), ("trench_crab", 50, 1, 2)],
             ["mimod:abyssal_trench", "mimod:coral_depths"], heightmap="OCEAN_FLOOR_WG", avoid_villages=False)
    for arena, extra in (("matriarch_nest", "mimod:draconite"), ("herald_bastion", "mimod:draconite"), ("echo_sanctum", "mimod:resonite"),
                         ("weaver_lair", "mimod:resonite"), ("kraken_grotto", "minecraft:heart_of_the_sea")):
        loot(arena, (5, 8), [("minecraft:diamond", 12, 2, 5), (extra, 10, 1, 3), ("minecraft:netherite_scrap", 4, 1, 2),
                             ("minecraft:golden_apple", 6, 1, 2), ("minecraft:experience_bottle", 14, 3, 8), ("minecraft:diamond_sword", 4, 1, 1, "levels"),
                             ("minecraft:gold_ingot", 20, 3, 9), ("minecraft:enchanted_golden_apple", 1, 1, 1)])
    # aventuras
    wind_temple()
    dwarf_city()
    wishing_well()
    crystal_geode()
    piglin_fortress()
    grand_castle()
    register("wind_temple", "none", 24, 8, 73045161, [("roc", 100, 1, 2)], ["mimod:sky_islands", "mimod:sky_gardens", "mimod:frost_spires"], height=140)
    register("dwarf_city", "beard_box", 40, 16, 73045162, [], ["#minecraft:is_overworld"], height=-24, step="underground_structures")
    register("wishing_well", "beard_thin", 28, 10, 73045163, [], OVERWORLD_BIOMES + ["minecraft:desert"])
    register("crystal_geode", "none", 32, 12, 73045164, [], ["#minecraft:is_overworld"], height=-40, step="underground_structures")
    register("grand_castle", "beard_box", 80, 30, 73045166, [], ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow",
             "minecraft:savanna"])
    register("piglin_fortress", "beard_box", 30, 12, 73045165, [("minecraft:piglin", 60, 2, 4), ("magma_hound", 40, 1, 2)],
             ["#minecraft:is_nether"], height=40)
    # torres de jefe por bioma
    towers = {"desert": ["minecraft:desert", "#minecraft:is_badlands"],
              "snow": ["minecraft:snowy_plains", "minecraft:ice_spikes", "minecraft:snowy_taiga", "minecraft:frozen_river"],
              "jungle": ["#minecraft:is_jungle"], "swamp": ["minecraft:swamp", "minecraft:mangrove_swamp"],
              "mountain": ["#minecraft:is_mountain"], "ocean": ["#minecraft:is_ocean"], "savanna": ["#minecraft:is_savanna"],
              "forest": ["#minecraft:is_forest", "#minecraft:is_taiga", "minecraft:plains", "minecraft:meadow"]}
    for i, (key, biomes) in enumerate(towers.items()):
        biome_tower(key)
        register(f"biome_tower_{key}", "none" if key == "ocean" else "beard_box", 34, 12, 84056170 + i, [], biomes,
                 heightmap="OCEAN_FLOOR_WG" if key == "ocean" else "WORLD_SURFACE_WG")
    cherry_pagoda()
    ice_fortress()
    register("biome_tower_sky_gardens", "none", 26, 10, 84056190, [], ["mimod:sky_gardens"])
    register("biome_tower_frost_spires", "none", 26, 10, 84056191, [], ["mimod:frost_spires"])
    for v in range(3):
        bandit_camp(v)
    register("bandit_camp", "beard_thin", 32, 12, 95067199, [], ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow",
                                                                  "#minecraft:is_forest", "#minecraft:is_savanna"], variants=3)
    medieval_village()
    register("medieval_village", "beard_box", 44, 16, 95067181, [], OVERWORLD_BIOMES + ["#minecraft:is_savanna"], avoid_villages=False, safe=True)
    # subterráneo
    underground_ruins()
    buried_temple()
    crypt()
    lost_city()
    register("underground_ruins", "beard_box", 24, 8, 95067190, [], ["#minecraft:is_overworld"], height=-12, step="underground_structures")
    register("buried_temple", "beard_box", 36, 14, 95067191, [], ["minecraft:desert", "#minecraft:is_badlands", "#minecraft:is_jungle"],
             height=30, step="underground_structures")
    register("crypt", "beard_box", 32, 12, 95067192, [], ["#minecraft:is_overworld"], height=-4, step="underground_structures")
    register("lost_city", "beard_box", 48, 20, 95067193, [], ["#minecraft:is_overworld"], height=-50, step="underground_structures")
    dragon_roost("fire")
    dragon_roost("ice")
    dragon_roost("lightning")
    for v in range(3):
        dragon_hoard_cave(v)
    dragon_hunter_camp()
    register("dragon_roost_fire", "beard_thin", 48, 18, 96078201, [], ["#minecraft:is_badlands", "minecraft:desert", "minecraft:windswept_hills",
                                                                       "minecraft:stony_peaks"], safe=True)
    register("dragon_roost_ice", "beard_thin", 48, 18, 96078202, [], ["minecraft:snowy_plains", "minecraft:ice_spikes", "minecraft:snowy_slopes",
                                                                      "minecraft:frozen_peaks", "minecraft:jagged_peaks"], safe=True)
    register("dragon_roost_lightning", "beard_thin", 48, 18, 96078203, [], ["#minecraft:is_jungle", "#minecraft:is_savanna"], safe=True)
    register("dragon_hoard_cave", "beard_box", 44, 18, 96078204, [], ["#minecraft:is_overworld"], height=-20, step="underground_structures",
             variants=3, safe=True)
    register("dragon_hunter_camp", "beard_thin", 36, 14, 96078205, [], OVERWORLD_BIOMES + ["#minecraft:is_badlands", "#minecraft:is_jungle"],
             safe=True)
    lighthouse()
    for v in range(len(MINE_PALETTES)):
        abandoned_mine(v)
    witch_tower()
    mountain_monastery()
    pirate_ship()
    gladiator_arena()
    cursed_cemetery()
    abyss_temple()
    coral_ruins()
    register("abyss_shipwreck", "none", 30, 12, 96078214, [("mimod:abyss_angler", 60, 1, 2), ("minecraft:drowned", 40, 1, 2)],
             ["mimod:abyssal_trench", "mimod:coral_depths"], heightmap="OCEAN_FLOOR_WG", avoid_villages=False)
    register("coral_ruins", "none", 24, 9, 96078215, [("mimod:trench_crab", 60, 1, 3), ("mimod:coral_brute", 40, 1, 1)],
             ["mimod:coral_depths", "mimod:abyssal_trench"], heightmap="OCEAN_FLOOR_WG", avoid_villages=False)
    for biome in VILLAGE_STYLES:
        for kind in VILLAGE_PIECES:
            village_piece(kind, biome)
    register("cursed_cemetery", "beard_thin", 30, 12, 96078212, [("minecraft:zombie", 50, 1, 3), ("minecraft:skeleton", 30, 1, 2),
                                                                  ("mimod:grave_wraith", 20, 1, 1), ("mimod:cemetery_ghost", 35, 1, 2)],
             ["minecraft:plains", "minecraft:dark_forest", "minecraft:taiga", "minecraft:old_growth_spruce_taiga", "minecraft:swamp"])
    register("abyss_temple", "none", 40, 16, 96078213, [("mimod:abyss_angler", 50, 1, 2), ("mimod:trench_crab", 50, 1, 2)],
             ["mimod:abyssal_trench", "mimod:coral_depths"], heightmap="OCEAN_FLOOR_WG", avoid_villages=False)
    register("lighthouse", "beard_thin", 34, 12, 96078206, [], ["minecraft:beach", "minecraft:stony_shore", "minecraft:snowy_beach"],
             avoid_villages=False, safe=True)
    register("abandoned_mine", "beard_box", 36, 14, 96078207, [("minecraft:cave_spider", 60, 1, 2), ("minecraft:zombie", 40, 1, 2)],
             ["#minecraft:is_overworld"], height=-14, step="underground_structures", variants=len(MINE_PALETTES))
    register("witch_tower", "beard_thin", 28, 10, 96078208, [("minecraft:witch", 100, 1, 1)], ["minecraft:swamp", "minecraft:mangrove_swamp"])
    register("mountain_monastery", "beard_box", 40, 16, 96078209, [], ["minecraft:meadow", "minecraft:grove", "minecraft:cherry_grove",
                                                                        "minecraft:windswept_hills"], safe=True)
    register("pirate_ship", "beard_thin", 36, 14, 96078210, [("minecraft:skeleton", 60, 1, 2), ("minecraft:zombie", 40, 1, 2)],
             ["minecraft:beach", "minecraft:snowy_beach"], avoid_villages=False)
    register("gladiator_arena", "beard_box", 44, 18, 96078211, [], ["minecraft:plains", "minecraft:savanna", "minecraft:desert",
                                                                     "minecraft:sunflower_plains"], safe=True)
    for name in EXPLORIFY:
        globals()[name]()
    plains = ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow"]
    register("inn", "beard_box", 40, 16, 97089301, [], plains + ["#minecraft:is_forest", "#minecraft:is_taiga"], safe=True)
    register("campsite", "beard_thin", 26, 9, 97089302, [], OVERWORLD_BIOMES)
    register("farmstead", "beard_box", 34, 12, 97089303, [], plains + ["minecraft:savanna"], safe=True)
    register("watchtower", "beard_thin", 30, 11, 97089304, [], OVERWORLD_BIOMES + ["#minecraft:is_hill", "minecraft:windswept_hills"])
    register("mausoleum", "beard_box", 34, 12, 97089305, [("minecraft:zombie", 60, 1, 2), ("minecraft:skeleton", 40, 1, 2)],
             ["minecraft:dark_forest", "minecraft:plains", "minecraft:taiga", "minecraft:old_growth_spruce_taiga"])
    register("supply_cache", "beard_thin", 22, 8, 97089306, [], OVERWORLD_BIOMES + ["minecraft:desert", "#minecraft:is_badlands"])
    register("guidepost", "beard_thin", 24, 8, 97089307, [], OVERWORLD_BIOMES, safe=True)
    register("badlands_pyramid", "beard_box", 36, 14, 97089308, [("minecraft:husk", 70, 1, 2), ("minecraft:cave_spider", 30, 1, 1)],
             ["#minecraft:is_badlands"])
    register("end_shipwreck", "beard_thin", 24, 9, 97089309, [], ["minecraft:end_highlands", "minecraft:end_midlands"], avoid_villages=False)
    for name in FORMATIONS_NETHER:
        globals()[name]()
    nether = ["#minecraft:is_nether"]
    register("basalt_hut", "beard_box", 28, 10, 98090401, [], ["minecraft:basalt_deltas"], height=33, safe=True)
    register("blackstone_ruin", "beard_box", 28, 10, 98090402, [("minecraft:magma_cube", 60, 1, 2), ("minecraft:blaze", 40, 1, 1)], nether, height=33)
    register("nether_camp", "beard_box", 26, 9, 98090403, [], ["minecraft:soul_sand_valley", "minecraft:warped_forest", "minecraft:crimson_forest"],
             height=33, safe=True)
    register("wart_farm", "beard_box", 26, 9, 98090404, [], ["minecraft:crimson_forest", "minecraft:nether_wastes"], height=33, safe=True)
    register("giant_ribcage", "beard_box", 30, 11, 98090405, [("minecraft:skeleton", 70, 1, 2), ("minecraft:ghast", 30, 1, 1)],
             ["minecraft:soul_sand_valley"], height=33)
    register("quartz_spires", "beard_box", 26, 9, 98090406, [], ["minecraft:nether_wastes", "minecraft:basalt_deltas"], height=33)
    register("anchor_altar", "beard_box", 34, 12, 98090407, [], nether, height=33, safe=True)
    register("lava_shrine", "beard_box", 30, 11, 98090408, [("minecraft:magma_cube", 100, 1, 2)], ["minecraft:nether_wastes", "minecraft:basalt_deltas"],
             height=33)
    write_loot()
    print("Estructuras generadas en", os.path.normpath(DATA))
