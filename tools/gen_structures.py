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
import math
import os
import random
import struct

import res
from buildkit import *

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
    data = struct.pack(">bH", 10, 0) + _payload(root)
    if os.path.exists(path):
        with gzip.open(path) as f:
            if f.read() == data:            # igual: no se toca el archivo
                return
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(gzip.compress(data, 9, mtime=0))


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

    def free(self, pos):
        """¿Está dentro de la plantilla y sin nada puesto?"""
        return all(0 <= pos[i] < self.size[i] for i in range(3)) and self.blocks.get(pos, (AIR,))[0] == AIR

    def grow(self, margin, up=0):
        """Ensancha la plantilla: lo ya construido se corre `margin` en x y z, y gana `up` de altura."""
        self.blocks = {(x + margin, y, z + margin): b for (x, y, z), b in self.blocks.items()}
        for e in self.entities:
            e["pos"][0], e["pos"][2] = Double(float(e["pos"][0]) + margin), Double(float(e["pos"][2]) + margin)
            e["blockPos"][0], e["blockPos"][2] = Int(int(e["blockPos"][0]) + margin), Int(int(e["blockPos"][2]) + margin)
        self.size = (self.size[0] + 2 * margin, self.size[1] + up, self.size[2] + 2 * margin)

    def fill(self, a, b, name, props=None):
        for x in range(min(a[0], b[0]), max(a[0], b[0]) + 1):
            for y in range(min(a[1], b[1]), max(a[1], b[1]) + 1):
                for z in range(min(a[2], b[2]), max(a[2], b[2]) + 1):
                    self.set((x, y, z), name, props)

    def save(self, name):
        finish(self)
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
        write_nbt(os.path.join(res.D, "structure", name + ".nbt"), root)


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
    t.grow(1, 12)
    stone, dark = "minecraft:polished_blackstone_bricks", "minecraft:polished_blackstone"
    relief(t, 2, 2, 8, 8, 1, 5, stone, LOG, 9, lambda x, z: x == 5 and z < 3)
    battlement(t, 2, 2, 8, 8, 15, stone)
    for x, z in ((3, 5), (7, 5), (5, 3), (5, 7)):
        t.fill((x, 16, z), (x, 19, z), LOG, {"axis": "y"})
    hip(t, 3, 3, 7, 7, 20, stone, steep=3, solid=FRAME, cap=(("mimod:glow_crystal", None), ("minecraft:end_rod", {"facing": "up"})))
    t.fill((4, 19, 5), (6, 19, 5), LOG, {"axis": "x"})
    light(t, (5, 18, 5), True, True)
    for y in (4, 9, 14):
        light(t, (4, y, 4), True, True)
    for y in (7, 12):
        for x, z in ((5, 1), (1, 5), (9, 5), (5, 9)):
            slab(t, (x, y - 1, z), stone, True)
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
    """Campamento: tienda a rayas, fogata con troncos, farol, cofre y una piedra de viaje."""
    t = Template((13, 6, 13))
    rng = random.Random(234)
    disc(t, 6, 6, 6.4, 0, lambda x, z: "minecraft:dirt_path" if math.hypot(x - 6, z - 8) < 3 else rng.choice(("minecraft:coarse_dirt", "minecraft:grass_block", "minecraft:grass_block")))
    disc(t, 6, 6, 6.4, 1, AIR)
    tent(t, 3, 1, 5, ("minecraft:white_wool", "minecraft:red_wool"), 7)
    bed(t, (7, 1, 2), "north", "red")
    put(t, (5, 1, 2), chest("mimod:chests/traveler_camp", "south"))
    t.set((6, 1, 9), "minecraft:campfire", {"facing": "north", "lit": "true", "signal_fire": "false", "waterlogged": "false"})
    for x, z, axis in ((4, 9, "z"), (8, 9, "z"), (6, 11, "x")):
        t.set((x, 1, z), "minecraft:stripped_oak_log", {"axis": axis})
    t.set((10, 1, 4), WAYSTONE)
    t.set((10, 1, 8), "minecraft:barrel", {"facing": "up", "open": "false"})
    lamp(t, 2, 1, 9, "oak", h=1)
    garden(t, rng, 0.35)
    t.save("traveler_camp")


def bandit_camp(variant=0):
    """Campamento de bandidos: empalizada de puntas con portón y atalaya, tiendas oscuras, fogata, botín robado y el jefe con su banda."""
    S = 23
    rng = random.Random(55 + 1000 * variant)
    t = Template((S, 12, S))
    c = S // 2
    log = "minecraft:stripped_spruce_log"
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), rng.choice(("minecraft:coarse_dirt", "minecraft:dirt_path", "minecraft:coarse_dirt", "minecraft:gravel", "minecraft:podzol")))
            t.fill((x, 1, z), (x, 11, z), AIR)
    for x, z, _ in border(1, 1, S - 2, S - 2):  # empalizada de troncos afilados, con huecos
        if z == 1 and abs(x - c) <= 1 or rng.random() < 0.06:
            continue
        h = 3 + (x + z) % 2
        t.fill((x, 1, z), (x, h, z), log if rng.random() < 0.8 else "minecraft:spruce_log", {"axis": "y"})
        fence(t, (x, h + 1, z))
    for x in (c - 2, c + 2):  # portón
        t.fill((x, 1, 1), (x, 6, 1), "minecraft:spruce_log", {"axis": "y"})
        bracket(t, (x, 4, 2), "north")
    t.fill((c - 2, 6, 1), (c + 2, 6, 1), "minecraft:spruce_log", {"axis": "x"})
    t.set((c, 7, 1), "minecraft:skeleton_skull", {"rotation": "0", "powered": "false"})
    for x in (c - 1, c + 1):
        t.fill((x, 4, 1), (x, 5, 1), "minecraft:black_wool" if x < c else "minecraft:brown_wool")
    # atalaya de la esquina
    ax, az = S - 6, 3
    for x, z in ((ax, az), (ax + 3, az), (ax, az + 3), (ax + 3, az + 3)):
        t.fill((x, 1, z), (x, 8, z), "minecraft:spruce_log", {"axis": "y"})
    t.fill((ax, 5, az), (ax + 3, 5, az + 3), "minecraft:spruce_planks")
    for x, z, _ in border(ax, az, ax + 3, az + 3):
        if t.free((x, 6, z)) or t.blocks[(x, 6, z)][0] == AIR:
            fence(t, (x, 6, z))
    hip(t, ax, az, ax + 3, az + 3, 9, "minecraft:dark_oak_planks")
    for y in range(1, 6):
        t.set((ax + 1, y, az + 1), "minecraft:ladder", st(facing="east", waterlogged=False))
        t.set((ax, y, az + 1), "minecraft:spruce_log", {"axis": "y"})
    # tiendas
    for tx, tz in ((3, 3), (3, 13), (15, 12)):
        tent(t, tx, tz, 5, ("minecraft:black_wool", "minecraft:brown_wool"))
        put(t, (tx + 2, 1, tz + 1), chest("mimod:chests/bandit_camp", "south"))
        t.set((tx + 1, 1, tz + 2), "minecraft:hay_block", {"axis": "z"})
    # fogata, troncos, carreta del botín y diana
    t.set((c, 1, c), "minecraft:campfire", {"facing": "north", "lit": "true", "signal_fire": "false", "waterlogged": "false"})
    for x, z, axis in ((c - 3, c, "z"), (c + 3, c, "z"), (c, c + 3, "x")):
        t.set((x, 1, z), "minecraft:spruce_log", {"axis": axis})
    t.fill((9, 1, 18), (13, 1, 19), "minecraft:spruce_slab", {"type": "top", "waterlogged": "false"})
    for x in (9, 13):
        for z, f in ((17, "north"), (20, "south")):
            trapdoor(t, (x, 1, z), f, "dark_oak")
    put(t, (12, 2, 19), chest("mimod:chests/bandit_camp", "north"))
    for x, z in ((9, 18), (10, 18), (9, 19)):
        t.set((x, 2, z), "minecraft:barrel", {"facing": "up", "open": "false"})
    t.set((S - 3, 1, 9), "minecraft:hay_block", {"axis": "y"})
    t.set((S - 3, 2, 9), "minecraft:target", {"power": "0"})
    for x, z in ((9, 6), (13, 15)):
        lamp(t, x, 1, z)
    # el jefe y su banda
    t.entity((c, 1, c - 2), "mimod:bandit_chief")
    for x, z in ((c - 3, c + 2), (c + 3, c + 2), (c - 2, 17)):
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
    """Cabaña abandonada: casa de madera con el tejado hundido, telarañas, musgo, chimenea fría y cofre."""
    rng = random.Random(330)
    t = Template((13, 12, 13))
    t.fill((1, 0, 1), (11, 0, 11), "minecraft:grass_block")
    t.fill((1, 1, 1), (11, 5, 11), AIR)
    building(t, 2, 3, 9, 7, door_at=(5, 3), door_facing="south", wall="minecraft:oak_planks", beam="minecraft:oak_log", roof="minecraft:spruce_planks",
             trim="minecraft:dark_oak_planks", smoke=False, base="minecraft:mossy_cobblestone")
    # el tejado y las paredes se caen a trozos por el lado este
    for pos, (block, _, _) in list(t.blocks.items()):
        x, y, z = pos
        if y >= 2 and block != AIR and "_log" not in block and "door" not in block.replace("trapdoor", "") and rng.random() < (0.45 if x > 7 and y > 4 else 0.08):
            t.set(pos, AIR)
    t.set((3, 1, 8), "minecraft:crafting_table")
    t.set((4, 1, 8), "minecraft:furnace", {"facing": "north", "lit": "false"})
    t.set((9, 1, 8), "minecraft:bookshelf")
    put(t, (9, 1, 5), chest("mimod:chests/abandoned_cabin", "west"))
    for pos in ((3, 3, 4), (9, 3, 8), (3, 3, 7), (6, 5, 5)):
        t.set(pos, "minecraft:cobweb")
    for x, z in ((8, 7), (8, 6), (7, 8), (9, 7)):
        t.set((x, 1, z), "minecraft:moss_carpet")
    for x, z in ((1, 2), (11, 9), (10, 2)):
        t.set((x, 1, z), "minecraft:mossy_cobblestone")
    garden(t, rng, 0.45, 1, ("short_grass", "fern", "short_grass", "brown_mushroom", "dead_bush"))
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
    t.set((k0 + 1, 21, k1 - 1), "minecraft:ladder", st(facing="east", waterlogged=False))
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
    # por fuera: talud, contrafuertes de cristal, almenas voladas y agujas de obsidiana
    t.grow(1, 18)
    S, k0, k1, c = S + 2, k0 + 1, k1 + 1, 16
    stone = "minecraft:polished_blackstone_bricks"
    gate = lambda x, z: z < 1 and abs(x - c) <= 2
    relief(t, 1, 1, S - 2, S - 2, 1, 6, stone, LOG, 5, gate)
    for x in (c - 2, c + 2):
        t.fill((x, 1, 0), (x, 7, 0), FRAME)
        light(t, (x, 8, 0), soul=True)
    t.fill((c - 1, 6, 0), (c + 1, 7, 0), stone)
    for cx, cz in ((1, 1), (S - 6, 1), (1, S - 6), (S - 6, S - 6)):
        battlement(t, cx, cz, cx + 4, cz + 4, 12, stone)
        for x, z in ((cx + 1, cz + 1), (cx + 3, cz + 1), (cx + 1, cz + 3), (cx + 3, cz + 3)):
            t.fill((x, 13, z), (x, 15, z), LOG, {"axis": "y"})
        hip(t, cx + 1, cz + 1, cx + 3, cz + 3, 16, stone, steep=3, solid=FRAME, cap=(("mimod:glow_crystal", None),))
    front = lambda x, z: z < k0 and abs(x - c) <= 2
    relief(t, k0, k0, k1, k1, 1, 18, stone, LOG, 6, front)
    battlement(t, k0, k0, k1, k1, 21, stone)
    for y in (3, 9, 16):  # vidrieras moradas
        for i in (-3, 3):
            for x, z in ((c + i, k0), (c + i, k1), (k0, c + i), (k1, c + i)):
                t.fill((x, y, z), (x, y + 2, z), "minecraft:purple_stained_glass")
    for x, z in ((c - 3, c - 3), (c + 3, c - 3), (c - 3, c + 3), (c + 3, c + 3)):
        t.fill((x, 22, z), (x, 26, z), LOG, {"axis": "y"})
        light(t, (x + (1 if x < c else -1), 22, z), soul=True)
    t.fill((c - 3, 26, c - 3), (c + 3, 26, c + 3), stone)
    hip(t, c - 3, c - 3, c + 3, c + 3, 27, stone, steep=3, solid=FRAME, cap=(("mimod:glow_crystal", None), ("mimod:glow_crystal", None), ("minecraft:end_rod", {"facing": "up"})))
    for y in (6, 13, 20):
        for x, z in ((c - 3, c - 3), (c + 3, c + 3)):
            light(t, (x, y, z), True, True)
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
    t.set((a + 1, BASE + 13, b - 1), "minecraft:ladder", st(facing="east", waterlogged=False))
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
    # tejados de purpur, agujas, puertas con arco y torrecillas en la muralla
    t.grow(0, 14)
    pur, end = "minecraft:purpur_block", "minecraft:end_stone_bricks"
    for x in range(a, b + 1):
        for z in range(a, b + 1):
            t.set((x, BASE + 14, z), AIR)
    battlement(t, a, a, b, b, BASE + 13, end)
    for x, z in ((a + 1, a + 1), (b - 1, a + 1), (a + 1, b - 3), (b - 1, b - 1)):  # deja libre la esquina de la escalera de mano
        t.fill((x, BASE + 14, z), (x, BASE + 17, z), "minecraft:purpur_pillar", {"axis": "y"})
    t.fill((a + 1, BASE + 18, a + 1), (b - 1, BASE + 18, b - 1), pur)
    tip = hip(t, a + 1, a + 1, b - 1, b - 1, BASE + 19, pur, steep=2, solid=pur, cap=(("minecraft:obsidian", None), ("minecraft:end_rod", {"facing": "up"})))
    t.set((c, BASE + 14, c), WAYSTONE)
    relief(t, a, a, b, b, BASE + 1, BASE + 6, end, "minecraft:purpur_pillar", 5, lambda x, z: z < a and abs(x - c) <= 2)
    for x in (c - 2, c + 2):
        t.fill((x, BASE + 1, a - 1), (x, BASE + 6, a - 1), "minecraft:purpur_pillar", {"axis": "y"})
    t.fill((c - 2, BASE + 6, a - 1), (c + 2, BASE + 6, a - 1), pur)
    for sx, sz in ((7, 7), (S - 8, 7), (7, S - 8), (S - 8, S - 8)):
        t.fill((sx - 1, BASE + 5, sz - 1), (sx + 1, BASE + 5, sz + 1), end)
        hip(t, sx - 1, sz - 1, sx + 1, sz + 1, BASE + 6, pur, steep=2, cap=(("minecraft:end_rod", {"facing": "up"}),))
    for i in range(12):  # torrecillas de la muralla
        ang = (i + 0.5) * math.pi / 6
        x, z = c + round(math.cos(ang) * 16), c + round(math.sin(ang) * 16)
        t.fill((x, BASE + 1, z), (x, BASE + 5, z), "minecraft:purpur_pillar", {"axis": "y"})
        t.set((x, BASE + 6, z), "minecraft:end_rod", {"facing": "up"})
    for x, z in ((c - 3, c - 2), (c + 3, c - 2)):
        t.set((x, BASE + 6, z), "minecraft:end_rod", {"facing": "down"})
    speckle(t, rng, 0.12)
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
    cx = W // 2
    for z in range(10, L - 4, 6):  # arcos fajones de la bóveda, vidrieras iluminadas por detrás
        for i in range(n1 - n0 - 1):
            x = n0 + 1 + i
            y = H - 3 - abs(x - cx) // 3
            if t.blocks[(x, y, z)][0] == AIR:
                t.set((x, y, z), "minecraft:chiseled_deepslate" if x == cx else "minecraft:polished_deepslate")
        light(t, (cx, H - 4, z), True, True)
        for x, d in ((n0, -1), (n1, 1)):
            for y in range(4, 10):
                t.set((x, y, z + 3), "minecraft:cyan_stained_glass" if y < 9 else "minecraft:light_blue_stained_glass")
                t.set((x + d, y, z + 3), "minecraft:sea_lantern" if y in (5, 8) else "minecraft:cyan_stained_glass")
            t.set((x, 3, z + 3), "minecraft:chiseled_deepslate")
    columns(t, "minecraft:polished_deepslate", "minecraft:deepslate_tiles")
    for z in range(11, L - 9, 2):  # bancos a los lados del pasillo central
        for x in (cx - 4, cx - 3, cx - 2, cx + 2, cx + 3, cx + 4):
            if z not in (19, 21, 31, 33) and rng.random() < 0.85:
                stair(t, (x, 1, z), "minecraft:deepslate_tiles", "north")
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
    for x, f in ((cx - 2, "west"), (cx + 2, "east")):
        for z in range(0, 7):
            stair(t, (x, 5, z), "minecraft:deepslate_bricks", f, True)
    for z in (1, 4):
        light(t, (cx, 5, z), True, True)
    t.save("sculk_cathedral")


DUNGEON_PALETTES = [{}, {"minecraft:stone_bricks": "minecraft:deepslate_bricks", "minecraft:mossy_stone_bricks": "minecraft:deepslate_tiles",
                          "minecraft:cracked_stone_bricks": "minecraft:cracked_deepslate_bricks", "minecraft:chiseled_stone_bricks": "minecraft:chiseled_deepslate"},
                     {"minecraft:stone_bricks": "minecraft:polished_blackstone_bricks", "minecraft:mossy_stone_bricks": "minecraft:blackstone",
                      "minecraft:cracked_stone_bricks": "minecraft:cracked_polished_blackstone_bricks", "minecraft:chiseled_stone_bricks": "minecraft:chiseled_polished_blackstone"}]


def variant_name(name, variant):
    return name if variant == 0 else f"{name}_{variant + 1}"


def repaint(t, mapping):
    """Cambia la paleta de una plantilla (para variantes de la misma estructura)."""
    mapping = {**{shape(a, f): shape(b, f) for a, b in mapping.items() for f in ("stairs", "slab", "wall")}, **mapping}
    for pos, (block, props, be) in list(t.blocks.items()):
        if block in mapping:
            t.blocks[pos] = (mapping[block], props, be)


def dungeon(variant=0):
    """Mazmorra: fortín con almenas y, dentro, una sala alta con columnas y el núcleo en el centro (oleadas, jefe y cofre).
    La sala deja 13×13 libres y 9 de alto entre columnas: el Titán del Vacío mide 5×5,5."""
    rng = random.Random(77)
    S, TOP = 25, 11
    t = Template((S, TOP + 9, S))
    bricks = ["minecraft:stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks"]
    c = S // 2
    main, accent = "minecraft:stone_bricks", "minecraft:chiseled_stone_bricks"
    gate = lambda x, z: z < 3 and abs(x - c) <= 2
    for x in range(1, S - 1):
        for z in range(1, S - 1):
            t.set((x, 0, z), rng.choice(bricks))
            t.set((x, TOP, z), rng.choice(bricks))
            for y in range(1, TOP):
                t.set((x, y, z), rng.choice(bricks) if x in (1, S - 2) or z in (1, S - 2) else AIR)
    relief(t, 1, 1, S - 2, S - 2, 1, TOP - 2, main, main, 5, gate)
    battlement(t, 1, 1, S - 2, S - 2, TOP, main)
    # portada
    t.fill((c - 2, 0, 0), (c + 2, 0, 0), main)
    for x in (c - 2, c + 2):
        t.fill((x, 1, 0), (x, 6, 0), accent)
    t.fill((c - 1, 6, 0), (c + 1, 6, 0), main)
    t.fill((c - 1, 1, 0), (c + 1, 4, 2), AIR)
    for x, f in ((c - 1, "west"), (c + 1, "east")):
        for z in (0, 1):
            stair(t, (x, 4, z), main, f, True)
    for x in (c - 2, c + 2):
        light(t, (x, 7, 0), soul=True)
    # columnas, nervios del techo y braseros
    for x in (4, S - 5):
        for z in (4, S - 5):
            t.fill((x, 1, z), (x, TOP - 1, z), accent)
    columns(t, accent, main)
    for i in range(2, S - 2):
        for x, z in ((i, 4), (i, S - 5), (4, i), (S - 5, i)):
            if t.free((x, TOP - 1, z)):
                t.set((x, TOP - 1, z), main)
    cornice(t, 2, 2, S - 3, S - 3, TOP - 1, main)
    for x, z in ((c, 4), (c, S - 5), (4, c), (S - 5, c)):
        hang(t, (x, TOP - 2, z), 1, True)
    for x, z in ((2, 2), (S - 3, 2), (2, S - 3), (S - 3, S - 3)):
        t.set((x, 1, z), main)
        t.set((x, 2, z), "minecraft:campfire", st(facing="north", lit=True, signal_fire=False, waterlogged=False))
    disc(t, c, c, 5.5, 0, "minecraft:polished_blackstone_bricks", 4.5)
    t.fill((c - 1, 0, c - 1), (c + 1, 0, c + 1), "minecraft:polished_blackstone_bricks")
    t.set((c, 1, c), "mimod:dungeon_core")
    # linterna de la azotea
    t.fill((c - 3, TOP + 1, c - 3), (c + 3, TOP + 2, c + 3), main)
    t.fill((c - 2, TOP + 1, c - 2), (c + 2, TOP + 2, c + 2), AIR)
    for x, z, side in border(c - 3, c - 3, c + 3, c + 3):
        if (x - c) % 3 and (z - c) % 3 == 0 or (z - c) % 3 and (x - c) % 3 == 0:
            continue
        pane(t, (x, TOP + 2, z), "minecraft:iron_bars")
    hip(t, c - 3, c - 3, c + 3, c + 3, TOP + 3, "minecraft:stone_bricks", cap=((accent, None),))
    repaint(t, DUNGEON_PALETTES[variant])
    t.save(variant_name("dungeon", variant))


def wizard_tower():
    """Torre del mago: fuste redondo con biblioteca, laboratorio y torrecilla; arriba, volada, la sala del altar del archimago
    (15 de ancho y 7 de alto) bajo un gran tejado cónico."""
    rng = random.Random(88)
    S, FH, FLOORS = 23, 7, 5
    c, top = S // 2, FH * 4
    t = Template((S, 58, S))
    tones = (("minecraft:cobbled_deepslate", "minecraft:deepslate_bricks"), ("minecraft:cobblestone", "minecraft:stone_bricks"),
             ("minecraft:stone_bricks", "minecraft:mossy_stone_bricks"), ("minecraft:stone_bricks", "minecraft:andesite"), ("minecraft:stone_bricks", "minecraft:polished_andesite"))
    mix = lambda y: lambda x, z: rng.choice(tones[max(0, min(4, (y + rng.randint(-2, 2)) // 6))])
    for y in range(0, top):
        r = 6.5 + (1 if y < 2 else 0.6 if y < 4 else 0)
        disc(t, c, c, r, y, mix(y))
        disc(t, c, c, 5.5, y, "minecraft:dark_oak_planks" if y % FH == 0 else AIR)
    for y in (6, 13, 20):  # molduras
        disc(t, c, c, 7.3, y, "minecraft:polished_andesite", 6.5)
    # vuelo y sala del altar
    for i, r in enumerate((7.3, 8.3, 9.0)):
        disc(t, c, c, r, top - 3 + i, "minecraft:polished_andesite" if i == 2 else "minecraft:stone_bricks", 5.5 if i < 2 else 0)
    for y in range(top, top + 8):
        disc(t, c, c, 9.0, y, mix(y))
        disc(t, c, c, 8.0, y, "minecraft:dark_oak_planks" if y == top else AIR)
    disc(t, c, c, 9.9, top, "minecraft:polished_andesite", 9.0)
    disc(t, c, c, 9.9, top + 7, "minecraft:polished_andesite", 9.0)
    for a in range(8):  # ventanales y pilastras alternos
        dx, dz = math.cos(a * math.pi / 4), math.sin(a * math.pi / 4)
        x, z = c + round(dx * 8.6), c + round(dz * 8.6)
        t.fill((x, top + 2, z), (x, top + 5, z), "minecraft:blue_stained_glass")
        a2 = (a + 0.5) * math.pi / 4
        x, z = c + round(math.cos(a2) * 7.2), c + round(math.sin(a2) * 7.2)
        t.fill((x, top + 1, z), (x, top + 7, z), "minecraft:chiseled_stone_bricks")
        light(t, (c + round(math.cos(a2) * 6.2), top + 1, c + round(math.sin(a2) * 6.2)))
    peak = cone(t, c, c, 10.5, top + 8, 19, ("minecraft:blue_terracotta", "minecraft:blue_terracotta", "minecraft:light_blue_terracotta"))
    t.fill((c, peak, c), (c, peak, c), "minecraft:amethyst_block")
    t.set((c, peak + 1, c), "minecraft:end_rod", {"facing": "up"})
    disc(t, c, c, 8.0, top + 8, "minecraft:dark_oak_planks")
    # puerta con escalinata
    t.fill((c, 1, c - 8), (c, 3, c - 6), AIR)
    for x in (c - 1, c + 1):
        t.fill((x, 1, c - 8), (x, 3, c - 7), "minecraft:polished_andesite")
    t.fill((c - 1, 4, c - 8), (c + 1, 4, c - 7), "minecraft:polished_andesite")
    t.fill((c - 1, 0, c - 9), (c + 1, 0, c - 7), "minecraft:polished_andesite")
    door(t, (c, 1, c - 6), "south")
    t.set((c, 3, c - 6), "minecraft:chiseled_stone_bricks")
    for x in (c - 1, c + 1):
        light(t, (x, 5, c - 8))
    # pisos
    for f in range(4):
        y0 = f * FH
        for y in range(y0 + 1, y0 + FH + 1):
            t.set((c, y, c + 5), "minecraft:ladder", st(facing="north", waterlogged=False))
        for x, z in ((c - 6, c), (c + 6, c)) + (((c, c - 6),) if f else ()):
            t.fill((x, y0 + 2, z), (x, y0 + 4, z), "minecraft:blue_stained_glass")
        hang(t, (c, y0 + FH - 1, c), 1)
        if f:
            for x in range(c - 5, c + 6):
                for z in range(c - 5, c + 6):
                    if 4.4 < math.hypot(x - c, z - c) <= 5.5 and abs(x - c) > 1 and abs(z - c) > 1:
                        t.fill((x, y0 + 1, z), (x, y0 + 3, z), "minecraft:bookshelf")
            put(t, (c + 3, y0 + 1, c + 2), chest("mimod:chests/wizard_tower", "west"))
            if f == 1:
                t.set((c - 3, y0 + 1, c), "minecraft:enchanting_table")
            else:
                t.set((c - 3, y0 + 1, c), "minecraft:lectern", {"facing": "east", "has_book": "false", "powered": "false"})
            put(t, (c, y0 + 1, c - 2), spawner("mimod:void_sorcerer" if f == 2 else "minecraft:witch"))
        else:
            for x, z in ((c - 4, c - 2), (c - 4, c + 2)):
                t.set((x, 1, z), "minecraft:water_cauldron", {"level": "3"})
            t.set((c + 4, 1, c + 2), "minecraft:brewing_stand", {"has_bottle_0": "true", "has_bottle_1": "true", "has_bottle_2": "false"})
            t.set((c + 4, 1, c - 2), "minecraft:cartography_table")
    # torrecilla colgada
    tx, tz = c + 7, c + 3
    for i in range(3):
        disc(t, tx, tz, 0.5 + i * 0.7, 11 + i, "minecraft:stone_bricks")
    for y in range(14, 20):
        disc(t, tx, tz, 2.3, y, mix(y), 1.5)
    t.set((tx + 2, 16, tz), "minecraft:blue_stained_glass")
    cone(t, tx, tz, 2.9, 20, 7, ("minecraft:blue_terracotta", "minecraft:light_blue_terracotta"), 1.1)
    t.set((c, top, c), "minecraft:gold_block")
    disc(t, c, c, 3.4, top, "minecraft:lapis_block", 2.4)
    t.set((c, top + 1, c), "mimod:mage_altar")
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
    """Templo del viento: islote de nube, escalinata, columnas de cuarzo con capitel y cúpula abierta de nervios con un faro."""
    S, H = 23, 19
    t = Template((S, H, S))
    c = S // 2
    q, brick = "minecraft:smooth_quartz", "minecraft:quartz_bricks"
    disc(t, c, c, 9, 0, "mimod:cloud")
    disc(t, c, c, 11, 1, "mimod:cloud")
    disc(t, c, c, 9.4, 2, lambda x, z: q if (x + z) % 2 else brick)
    for x in range(S):
        for z in range(S):
            r = math.hypot(x - c, z - c)
            if r <= 11:
                t.fill((x, 3, z), (x, H - 1, z), AIR)
            if 8.4 < r <= 9.4:  # escalón exterior
                dx, dz = x - c, z - c
                stair(t, (x, 2, z), q, ("west" if dx > 0 else "east") if abs(dx) > abs(dz) else ("north" if dz > 0 else "south"))
            elif r <= 8.4:
                t.set((x, 3, z), "minecraft:light_blue_glazed_terracotta" if 5 < r <= 5.9 else q if (x + z) % 2 else brick,
                      {"facing": "north"} if 5 < r <= 5.9 else None)
            if 7.4 < r <= 8.4:
                dx, dz = x - c, z - c
                stair(t, (x, 3, z), q, ("west" if dx > 0 else "east") if abs(dx) > abs(dz) else ("north" if dz > 0 else "south"))
    ring = [(c + round(7 * math.cos(a * math.pi / 6)), c + round(7 * math.sin(a * math.pi / 6))) for a in range(12)]
    for x, z in ring:
        t.set((x, 3, z), brick)
        t.fill((x, 4, z), (x, 10, z), "minecraft:quartz_pillar", {"axis": "y"})
    columns(t, "minecraft:quartz_pillar", q)
    disc(t, c, c, 8.4, 11, brick, 5.8)
    disc(t, c, c, 7.4, 12, q, 5.8)
    for y, r in ((13, 6.4), (14, 5.6), (15, 4.4), (16, 3)):  # cúpula calada: ocho nervios y aros
        for x in range(S):
            for z in range(S):
                d = math.hypot(x - c, z - c)
                a = (math.atan2(z - c, x - c) / math.pi * 4) % 1
                if r - 1.2 < d <= r + 0.3 and (min(a, 1 - a) * d < 0.62 or y in (13, 16)):
                    t.set((x, y, z), q if y in (13, 16) else brick)
    disc(t, c, c, 3.3, 17, "minecraft:gold_block", 2.4)
    for i, (x, z) in enumerate(ring):
        if i % 3 == 0:
            light(t, (x, 13, z))
        else:
            hang(t, (c + round(6 * math.cos(i * math.pi / 6)), 10, c + round(6 * math.sin(i * math.pi / 6))), 1) if t.blocks[(c + round(6 * math.cos(i * math.pi / 6)), 11, c + round(6 * math.sin(i * math.pi / 6)))][0] != AIR else None
    t.fill((c - 1, 4, c - 1), (c + 1, 4, c + 1), "minecraft:iron_block")
    for x, z, side in border(c - 2, c - 2, c + 2, c + 2):
        stair(t, (x, 4, z), q, OPPOSITE[side])
    t.set((c, 5, c), "minecraft:beacon")
    for x, z, f in ((c - 4, c, "east"), (c + 4, c, "west"), (c, c + 4, "north")):
        put(t, (x, 4, z), chest("mimod:chests/wind_temple", f))
    put(t, (c, 4, c - 4), spawner("mimod:roc"))
    t.save("wind_temple")


def dwarf_city():
    """Ciudad enana: gran sala de pizarra con forjas, casas, lava y tres herreros enanos."""
    W, H = 27, 13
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
            hang(t, (x, H - 2, z + (1 if z < W // 2 else -1)), 2)
    cornice(t, 1, 1, W - 2, W - 2, H - 2, "minecraft:deepslate_tiles")
    columns(t, "minecraft:chiseled_deepslate", "minecraft:polished_deepslate")
    for i in range(6, W - 3, 6):  # pilastras y estandartes en los muros
        for x, f in ((1, "west"), (W - 2, "east")):
            t.fill((x, 1, i), (x, H - 2, i), "minecraft:polished_deepslate")
            stair(t, (x + (1 if x == 1 else -1), H - 2, i), "minecraft:deepslate_tiles", f, True)
    c = W // 2
    # canal de lava en cruz, con rejas por encima
    for i in range(2, W - 2):
        if abs(i - c) > 2:
            t.set((i, 0, c), "minecraft:lava", {"level": "0"})
            t.set((i, 1, c), "minecraft:iron_bars", {"east": "true", "west": "true", "north": "false", "south": "false", "waterlogged": "false"})
    # tres forjas, cada una con su herrero
    for fx, fz in ((5, 6), (c, 6), (W - 6, 6)):
        t.fill((fx - 1, 1, fz), (fx + 1, 1, fz), "minecraft:blast_furnace", {"facing": "south", "lit": "true"})
        t.set((fx, 1, fz), "minecraft:smithing_table")
        t.fill((fx - 1, 2, fz), (fx + 1, 2, fz), "minecraft:deepslate_brick_slab", {"type": "bottom", "waterlogged": "false"})
        for x in (fx - 2, fx + 2):  # campana de la forja sobre dos pilares
            t.fill((x, 1, fz), (x, 4, fz), "minecraft:polished_deepslate")
        t.fill((fx - 2, 5, fz), (fx + 2, 5, fz), "minecraft:deepslate_bricks")
        t.fill((fx - 1, 6, fz), (fx + 1, 6, fz), "minecraft:deepslate_bricks")
        t.fill((fx, 7, fz), (fx, H - 2, fz), "minecraft:deepslate_brick_wall", WALL_POST)
        light(t, (fx, 4, fz), True)
        t.set((fx, 1, fz + 2), "minecraft:anvil", {"facing": "north"})
        t.entity((fx, 1, fz + 3), "mimod:dwarf_smith")
    # casas
    for hx in (3, 10, 17):
        hz = W - 8
        box_walls(t, (hx, 1, hz), (hx + 5, 4, hz + 5), "minecraft:polished_blackstone_bricks")
        for x, z, side in border(hx, hz, hx + 5, hz + 5):
            if x in (hx, hx + 5) and z in (hz, hz + 5):
                t.fill((x, 1, z), (x, 4, z), "minecraft:chiseled_polished_blackstone")
        hip(t, hx, hz, hx + 5, hz + 5, 5, "minecraft:deepslate_tiles", solid="minecraft:deepslate_tiles")
        t.fill((hx + 1, 5, hz + 1), (hx + 4, 5, hz + 4), "minecraft:deepslate_tiles")
        for x in (hx + 1, hx + 4):
            window(t, x, 2, hz, "north", 1, "minecraft:iron_bars")
        t.set((hx + 2, 1, hz), AIR)
        t.set((hx + 2, 2, hz), AIR)
        put(t, (hx + 2, 1, hz + 4), chest("mimod:chests/dwarf_city", "north"))
        light(t, (hx + 3, 4, hz + 3), True)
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
    """Geoda gigante: cáscara de basalto y calcita, cristales que dan luz y un ruedo llano de 15 de ancho para el gólem guardián."""
    R = 13
    S = 2 * R + 1
    F = 7  # altura del ruedo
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
                elif d > R - 3 or y <= F:
                    t.set((x, y, z), "mimod:glow_crystal" if rng.random() < 0.18 else "minecraft:amethyst_block")
                else:
                    t.set((x, y, z), AIR)
    for _ in range(120):
        x, y, z = rng.randrange(S), rng.randrange(F, S - 3), rng.randrange(S)
        if t.free((x, y, z)) and t.blocks.get((x, y - 1, z), (None,))[0] in ("minecraft:amethyst_block", "mimod:glow_crystal"):
            t.set((x, y, z), "minecraft:amethyst_cluster", {"facing": "up", "waterlogged": "false"})
    for x, z, h in ((R - 6, R - 3, 6), (R + 6, R + 2, 5), (R - 3, R + 7, 4), (R + 4, R - 6, 5)):  # agujas de cristal
        for dx, dz, k in ((0, 0, h), (1, 0, h - 2), (0, 1, h - 3)):
            t.fill((x + dx, F + 1, z + dz), (x + dx, F + k, z + dz), "mimod:glow_crystal" if dx + dz == 0 else "minecraft:amethyst_block")
    disc(t, R, R, 4.4, F, "minecraft:calcite", 3.4)
    t.set((R, F + 1, R), "mimod:crystal_heart")
    put(t, (R + 6, F + 1, R - 1), chest("mimod:chests/crystal_geode", "west"))
    t.save("crystal_geode")


def round_tower(t, cx, cz, r, h, mix, trim, roof, y0=1, spire=11, door_to=None, floors=(), flag=None):
    """Torre redonda hueca: base en talud, pisos con farol, remate volado y aguja. `door_to` = lados con puerta."""
    for y in range(y0, h):
        disc(t, cx, cz, r + (1 if y < y0 + 2 else 0), y, mix, r - 1)
        disc(t, cx, cz, r - 1, y, AIR)
    for y in floors:
        disc(t, cx, cz, r - 1, y, "minecraft:spruce_planks")
    disc(t, cx, cz, r + 1, h - 1, trim)
    disc(t, cx, cz, r + 1, h, trim, r - 1)
    disc(t, cx, cz, r - 1, h, AIR)
    k = int(r)
    for side, (dx, dz) in DIRS.items():
        for y in range(y0 + 5, h - 4, 6):
            t.fill((cx + dx * k, y, cz + dz * k), (cx + dx * k, y + 1, cz + dz * k), "minecraft:iron_bars", FENCE)
        t.fill((cx + dx * (k + 1), h, cz + dz * (k + 1)), (cx + dx * (k + 1), h, cz + dz * (k + 1)), AIR)
    tip = cone(t, cx, cz, r + 1, h + 1, spire, (roof,), 1.2)
    fence(t, (cx, tip, cz), "dark_oak")
    if flag:
        t.set((cx, tip + 1, cz), "minecraft:dark_oak_fence", FENCE)
        t.fill((cx + 1, tip, cz), (cx + 2, tip + 1, cz), f"minecraft:{flag}_wool")
    for side in door_to or ():
        dx, dz = DIRS[side]
        for i in range(k - 1, k + 2):
            t.fill((cx + dx * i, y0, cz + dz * i), (cx + dx * i, y0 + 2, cz + dz * i), AIR)


def grand_castle():
    """Castillo gigante: barbacana, muralla con adarve y torres redondas, patio con cuadras, forja, pozo y jardín, y la torre del homenaje
    con la gran sala del trono del Emperador (25×25 y 19 de alto, con las columnas pegadas a los muros para que quepa la pelea)."""
    S, WALL, KEEP = 63, 11, 20
    c = S // 2
    rng = random.Random(88)
    t = Template((S, 46, S))
    main, base, trim, slate = "minecraft:stone_bricks", "minecraft:deepslate_bricks", "minecraft:polished_andesite", "minecraft:deepslate_tiles"
    tones = lambda y: (base, "minecraft:cobbled_deepslate") if y < 2 else ("minecraft:cobblestone", main) if y < 4 else (main, main, main, main, "minecraft:andesite", "minecraft:cracked_stone_bricks")
    mix = lambda y: lambda *_: rng.choice(tones(y))
    old = lambda *_: rng.choice((main, main, main, "minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks", "minecraft:cobblestone"))
    # suelo: hierba en el patio, calzada de la puerta a la torre
    for x in range(S):
        for z in range(S):
            road = abs(x - c) <= 2 and z < 20 or 14 < max(abs(x - c), abs(z - c)) <= 16
            t.set((x, 0, z), old() if road or not (5 < x < S - 6 and 5 < z < S - 6) else "minecraft:grass_block")
            if 4 < x < S - 5 and 4 < z < S - 5:
                t.fill((x, 1, z), (x, 12, z), AIR)
    # muralla (3-4) con adarve por dentro y por fuera
    lo, hi = 3, S - 4
    for i in range(lo, hi + 1):
        for x, z in ((i, lo), (i, lo + 1), (i, hi), (i, hi - 1), (lo, i), (lo + 1, i), (hi, i), (hi - 1, i)):
            for y in range(1, WALL + 1):
                t.set((x, y, z), mix(y)())
    near_gate = lambda x, z: z < lo and abs(x - c) <= 9
    relief(t, lo, lo, hi, hi, 1, WALL - 3, base, main, 7, near_gate)
    battlement(t, lo, lo, hi, hi, WALL, main, skip=near_gate)
    for x, z, side in border(lo + 2, lo + 2, hi - 2, hi - 2):  # paso de ronda de madera
        slab(t, (x, WALL, z), "minecraft:spruce_planks", True)
        if (x + z) % 5 == 0:
            stair(t, (x, WALL - 1, z), "minecraft:spruce_planks", side, True)
        if (x + z) % 10 == 0:
            light(t, (x, WALL + 1, z))
    for i in range(11, S - 11, 8):  # saeteras y faroles del patio
        for x, z, side in ((lo, i, "west"), (hi, i, "east"), (i, hi, "south")):
            t.fill((x, 5, z), (x, 6, z), "minecraft:iron_bars", FENCE)
            dx, dz = DIRS[side]
            t.fill((x - dx, 5, z - dz), (x - dx, 6, z - dz), AIR)
            bracket(t, (x - 2 * dx, 5, z - 2 * dz), OPPOSITE[side])
    # torres de las esquinas, con escalera de mano hasta el adarve y cofres
    for tx, tz in ((6, 6), (S - 7, 6), (6, S - 7), (S - 7, S - 7)):
        sx, sz = "east" if tx < c else "west", "south" if tz < c else "north"
        round_tower(t, tx, tz, 4.6, 21, old, trim, slate, floors=(WALL,), spire=14, door_to=(sx, sz), flag="red")
        lx, lz = tx - DIRS[sx][0] * 3, tz
        t.fill((lx - DIRS[sx][0], 1, lz), (lx - DIRS[sx][0], WALL, lz), main)
        for y in range(1, WALL + 1):
            t.set((lx, y, lz), "minecraft:ladder", st(facing=sx, waterlogged=False))
        for side in (sx, sz):  # salida al adarve
            dx, dz = DIRS[side]
            for i in (3, 4, 5):
                t.fill((tx + dx * i, WALL + 1, tz + dz * i), (tx + dx * i, WALL + 2, tz + dz * i), AIR)
        put(t, (tx, 1, tz - DIRS[sz][1] * 3), chest("mimod:chests/grand_castle", sz))
        put(t, (tx, WALL + 1, tz - DIRS[sz][1] * 3), chest("mimod:chests/grand_castle", sz))
        light(t, (tx, WALL - 1, tz), True)
        light(t, (tx + 1, WALL + 1, tz + 1))
    # barbacana: dos torres, paso abovedado con rastrillo y matacán
    for tx in (c - 7, c + 7):
        round_tower(t, tx, 5, 3.6, 17, old, trim, slate, spire=10, door_to=("south",), flag="red")
        t.set((tx, 16, 5), main)
        light(t, (tx, 15, 5), True)
    t.fill((c - 4, 1, 1), (c + 4, 14, 7), main)
    t.fill((c - 2, 1, 0), (c + 2, 6, 8), AIR)
    t.fill((c - 3, 9, 2), (c + 3, 12, 6), AIR)
    for z in range(1, 8):
        for x, f in ((c - 2, "west"), (c + 2, "east")):
            stair(t, (x, 6, z), main, f, True)
    for x in range(c - 4, c + 5):
        stair(t, (x, 8, 0), main, "south", True)
        t.fill((x, 9, 0), (x, 10, 0), main)
        for z in (0, 8) if (x - c) % 3 else ():
            t.set((x, 15 if z else 11, z if z == 0 else 7), main)
    for x in (c - 2, c, c + 2):
        window(t, x, 11, 1, "north", 2, "minecraft:iron_bars")
    t.fill((c - 2, 6, 3), (c + 2, 6, 3), "minecraft:iron_bars", FENCE)
    t.fill((c - 1, 5, 3), (c + 1, 5, 3), "minecraft:iron_bars", FENCE)
    t.fill((c - 3, 13, 1), (c + 3, 14, 6), main)
    light(t, (c, 6, 5), True)
    for x in (c - 3, c + 3):
        banner(t, (x, 6, 0), "north")
        light(t, (x, 11, 0))
    for x in (c - 4, c + 4):
        t.fill((x, 1, 0), (x, 1, 0), base)
        light(t, (x, 2, 0))
    # torre del homenaje
    k0, k1 = c - 12, c + 12
    for x in range(k0, k1 + 1):
        for z in range(k0, k1 + 1):
            wall = x in (k0, k1) or z in (k0, k1)
            d = max(abs(x - c), abs(z - c))
            t.set((x, 0, z), main if wall else "minecraft:polished_deepslate" if (x + z) % 2 or d in (5, 9) else "minecraft:polished_andesite")
            for y in range(1, KEEP + 1):
                t.set((x, y, z), old() if wall and y > 2 else base if wall else main if y == KEEP else AIR)
    front = lambda x, z: z < k0 and abs(x - c) <= 3
    relief(t, k0, k0, k1, k1, 1, KEEP - 3, base, main, 6, front)
    battlement(t, k0, k0, k1, k1, KEEP, main)
    for i in (-9, -5, 5, 9):  # vidrieras altas
        for x, z, side in ((c + i, k0, "north"), (c + i, k1, "south"), (k0, c + i, "west"), (k1, c + i, "east")):
            window(t, x, 8, z, side, 6, "minecraft:red_stained_glass_pane" if abs(i) == 5 else "minecraft:yellow_stained_glass_pane", trim)
    t.fill((c - 2, 1, k0 - 1), (c + 2, 6, k0), AIR)
    for x, f in ((c - 2, "west"), (c + 2, "east")):
        stair(t, (x, 6, k0), main, f, True)
    for x in (c - 3, c + 3):
        t.fill((x, 1, k0 - 1), (x, 8, k0 - 1), trim)
        light(t, (x, 9, k0 - 1))
    t.fill((c - 3, 7, k0 - 1), (c + 3, 8, k0 - 1), trim)
    t.fill((c - 1, 9, k0 - 1), (c + 1, 9, k0 - 1), "minecraft:chiseled_stone_bricks")
    banner(t, (c - 1, 14, k0 - 1), "north")
    banner(t, (c + 1, 14, k0 - 1), "north")
    # torreones y gran tejado de pizarra
    for x, z in ((k0, k0), (k1, k0), (k0, k1), (k1, k1)):
        for i in range(3):
            disc(t, x, z, 1 + i * 0.7, KEEP - 3 + i, trim)
        round_tower(t, x, z, 2.6, KEEP + 7, old, trim, slate, KEEP, 9)
    r0, r1 = c - 8, c + 8
    t.fill((r0, KEEP + 1, r0), (r1, KEEP + 4, r1), main)
    t.fill((r0 + 1, KEEP + 1, r0 + 1), (r1 - 1, KEEP + 4, r1 - 1), AIR)
    for i in (-4, 0, 4):
        for x, z, side in ((c + i, r0, "north"), (c + i, r1, "south"), (r0, c + i, "west"), (r1, c + i, "east")):
            window(t, x, KEEP + 2, z, side, 2, "minecraft:glass_pane", trim)
    hip(t, r0, r0, r1, r1, KEEP + 5, slate, cap=((slate, None), ("minecraft:gold_block", None), ("minecraft:lightning_rod", {"facing": "up", "powered": "false", "waterlogged": "false"})))
    # gran sala: columnas junto a los muros, moldura, arañas de luz, estandartes y chimeneas
    cornice(t, k0 + 1, k0 + 1, k1 - 1, k1 - 1, KEEP - 1, main)
    for i in (-9, -3, 3, 9):
        for x, z in ((k0 + 2, c + i), (k1 - 2, c + i)):
            t.fill((x, 1, z), (x, KEEP - 1, z), "minecraft:chiseled_stone_bricks")
            inner = x + (1 if x < c else -1)
            fence(t, (inner, 6, z), "dark_oak")
            light(t, (inner, 5, z), True)
    columns(t, "minecraft:chiseled_stone_bricks", main)
    for x, z in ((c - 5, c - 5), (c + 5, c - 5), (c - 5, c + 5), (c + 5, c + 5), (c, c)):
        hang(t, (x, KEEP - 1, z), 5)
        y = KEEP - 7
        t.set((x, y + 1, z), "minecraft:dark_oak_planks")
        for side, (dx, dz) in DIRS.items():
            fence(t, (x + dx, y + 1, z + dz), "dark_oak")
            light(t, (x + dx, y + 2, z + dz))
    for x in (c - 7, c - 3, c + 3, c + 7):
        banner(t, (x, 6, k1 - 1), "north", "red" if abs(x - c) == 3 else "black")
    for x, side in ((k0 + 1, "east"), (k1 - 1, "west")):
        t.fill((x, 1, c - 1), (x, 3, c + 1), "minecraft:bricks")
        t.set((x, 1, c), "minecraft:campfire", st(facing=side, lit=True, signal_fire=False, waterlogged=False))
        t.set((x, 2, c), AIR)
    t.fill((c - 1, 0, k0 + 1), (c + 1, 0, c - 3), "minecraft:red_concrete")
    t.fill((c - 2, 0, c - 2), (c + 2, 0, c + 2), "minecraft:gold_block")
    t.set((c, 1, c), "mimod:castle_throne")
    for x in (k0 + 4, k1 - 4):
        put(t, (x, 1, k1 - 1), chest("mimod:chests/grand_castle", "north"))
        for z in (k0 + 1,):
            t.set((x, 1, z), "minecraft:bookshelf")
            t.set((x, 2, z), "minecraft:bookshelf")
    # patio: cuadras al oeste, forja y almacén al este, pozo, jardín y maniquíes
    building(t, 9, 14, 8, 15, door_at=(16, 21), door_facing="west", wall="minecraft:spruce_planks", base="minecraft:cobblestone", axis="z", smoke=False)
    for z in (16, 19, 24, 27):
        t.set((10, 1, z), "minecraft:hay_block", {"axis": "y"})
    t.entity((13, 1, 18), "minecraft:horse")
    building(t, S - 17, 14, 8, 13, door_at=(S - 17, 20), door_facing="east", axis="z", wall="minecraft:cobblestone")
    for z, block, props in ((16, "minecraft:blast_furnace", {"facing": "west", "lit": "true"}), (18, "minecraft:anvil", {"facing": "north"}),
                            (20, "minecraft:smithing_table", None), (22, "minecraft:grindstone", {"face": "floor", "facing": "south"}), (24, "minecraft:lava_cauldron", None)):
        t.set((S - 11, 1, z), block, props)
    for x in range(12, 17):  # pozo con tejadillo
        for z in range(S - 18, S - 13):
            ring = x in (12, 16) or z in (S - 18, S - 14)
            if not ring or (x in (12, 16)) != (z in (S - 18, S - 14)):
                t.set((x, 1, z), main) if ring else t.set((x, 0, z), "minecraft:water", {"level": "0"})
    for x, z in ((12, S - 18), (16, S - 18), (12, S - 14), (16, S - 14)):
        t.fill((x, 1, z), (x, 3, z), "minecraft:spruce_fence", FENCE)
    hip(t, 12, S - 18, 16, S - 14, 4, "minecraft:spruce_planks", over=0)
    hang(t, (14, 5, S - 16), 1)
    t.set((14, 6, S - 16), "minecraft:spruce_planks")
    for x, z in ((S - 20, S - 18), (S - 14, S - 13), (S - 20, S - 11), (22, S - 12)):
        tree(t, x, 1, z)
    for x, z in ((S - 13, S - 19), (S - 13, S - 22), (S - 16, S - 20)):
        fence(t, (x, 1, z))
        t.set((x, 2, z), "minecraft:hay_block", {"axis": "y"})
        t.set((x, 3, z), "minecraft:carved_pumpkin", {"facing": "north"})
    for x, z in ((c - 4, 12), (c + 4, 12), (c - 4, 17), (c + 4, 17), (17, c), (S - 18, c), (c - 8, S - 12), (c + 8, S - 12)):
        lamp(t, x, 1, z)
    garden(t, rng, 0.18)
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
    # por fuera: contrafuertes, almenas voladas, portada con oro y braseros
    t.grow(1, 4)
    S, c, stone = S + 2, c + 1, "minecraft:polished_blackstone_bricks"
    gate = lambda x, z: z < 1 and abs(x - c) <= 3
    relief(t, 1, 1, S - 2, S - 2, 1, H - 7, "minecraft:blackstone", stone, 5, gate)
    battlement(t, 1, 1, S - 2, S - 2, H - 5, stone)
    t.fill((c - 1, 1, 0), (c + 1, 4, 1), AIR)
    for x in (c - 3, c - 2, c + 2, c + 3):
        t.fill((x, 1, 0), (x, 7 if abs(x - c) == 2 else 5, 0), stone if abs(x - c) == 2 else "minecraft:gilded_blackstone")
        t.set((x, 8 if abs(x - c) == 2 else 6, 0), "minecraft:soul_campfire" if abs(x - c) == 3 else "minecraft:gold_block",
              {"facing": "north", "lit": "true", "signal_fire": "false", "waterlogged": "false"} if abs(x - c) == 3 else None)
    t.fill((c - 1, 5, 0), (c + 1, 7, 0), stone)
    t.fill((c, 6, 0), (c, 6, 0), "minecraft:gold_block")
    for x, f in ((c - 1, "west"), (c + 1, "east")):
        stair(t, (x, 4, 0), stone, f, True)
    for i in (-6, 0, 6):  # ventanas de barrotes de ladrillo del Nether
        for y in (3, 9):
            for x, z, side in ((c + i, 1, "north"), (c + i, S - 2, "south"), (1, c + i, "west"), (S - 2, c + i, "east")):
                if side != "north" or i:
                    window(t, x, y, z, side, 2, "minecraft:iron_bars", stone)
    for y in (5, 11):
        cornice(t, 2, 2, S - 3, S - 3, y, stone)
        for x, z in ((c - 5, c - 5), (c + 5, c - 5), (c - 5, c + 5), (c + 5, c + 5)):
            t.fill((x, y - 4, z), (x, y, z), "minecraft:polished_basalt", {"axis": "y"})
        for x, z in ((c - 5, c), (c + 5, c), (c, c + 6)):
            hang(t, (x, y, z), 1, True)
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
    """Recinto del jefe del bioma: arena amurallada de 23×23 con el altar y, en la esquina, una torre de 4 pisos con cofres y aguja."""
    floor, wall, wall2, column, roof, light_block = TOWER_PALETTES[key]
    rng = random.Random(sum(map(ord, key)))
    S, H, C = 27, 36, 10  # C = centro del altar
    t = Template((S, H, S))
    axis = {"axis": "y"} if column.endswith("_log") else None
    lamp_at = lambda pos: t.set(pos, light_block, None if light_block == "minecraft:sea_lantern" else st(hanging=False, waterlogged=False))
    stone = lambda: wall if rng.random() < 0.85 else wall2
    t.fill((0, 0, 0), (S - 1, 0, S - 1), floor)
    t.fill((1, 1, 1), (S - 2, 9, S - 2), AIR)
    gate = lambda x, z: z < 2 and abs(x - C) <= 3
    for x, z, side in border(1, 1, S - 2, S - 2):
        for y in range(1, 6):
            t.set((x, y, z), stone())
        if (x + z) % 3:
            t.set((x, 6, z), wall)
        else:
            slab(t, (x, 6, z), wall)
    relief(t, 1, 1, S - 2, S - 2, 1, 5, wall, column, 5, gate)
    # puerta con arco y faroles
    t.fill((C - 1, 1, 0), (C + 1, 5, 1), AIR)
    for x in (C - 3, C - 2, C + 2, C + 3):
        t.fill((x, 1, 0), (x, 6 if abs(x - C) == 3 else 5, 1), column if abs(x - C) == 3 else wall, axis if abs(x - C) == 3 else None)
        if abs(x - C) == 3:
            lamp_at((x, 7, 0))
    t.fill((C - 2, 6, 0), (C + 2, 7, 1), wall)
    for x, f in ((C - 1, "west"), (C + 1, "east")):
        for z in (0, 1):
            stair(t, (x, 5, z), wall, f, True)
    for x in range(C - 2, C + 3):
        slab(t, (x, 8, 0), wall)
    # torre
    a, b = S - 9, S - 3
    m = (a + b) // 2
    for y in range(1, 20):
        for x in range(a, b + 1):
            for z in range(a, b + 1):
                corner = x in (a, b) and z in (a, b)
                t.set((x, y, z), AIR if a < x < b and a < z < b else column if corner else stone(), axis if corner else None)
    for y in (5, 10, 15, 20):
        t.fill((a, y, a), (b, y, b), roof)
        for x, z, side in border(a - 1, a - 1, b + 1, b + 1):  # moldura de cada piso
            if y < 20 and t.free((x, y, z)):
                slab(t, (x, y, z), wall, True)
    relief(t, a, a, b, b, 1, 4, wall, wall, 9, lambda x, z: x == a - 1 and abs(z - m) <= 1 or x > b or z > b)
    for y in (7, 12, 17):
        for x, z, side in ((a, m, "west"), (m, a, "north"), (b, m, "east"), (m, b, "south")):
            if side != "south":
                window(t, x, y, z, side, 2, "minecraft:iron_bars", wall)
        put(t, (b - 1, y - 1, b - 1), chest(f"mimod:chests/biome_tower_{key}", "north"))
    battlement(t, a, a, b, b, 20, wall)
    for x, z in ((a + 1, a + 1), (b - 1, a + 1), (a + 1, b - 1), (b - 1, b - 1)):
        t.fill((x, 21, z), (x, 24, z), column, axis)
    hip(t, a + 1, a + 1, b - 1, b - 1, 25, roof, steep=2, cap=((column, axis), ("minecraft:lightning_rod", {"facing": "up", "powered": "false", "waterlogged": "false"})))
    t.fill((a + 2, 24, m), (b - 2, 24, m), column, {"axis": "x"} if axis else None)
    t.fill((a + 1, 24, m), (b - 1, 24, m), column, {"axis": "x"} if axis else None)
    for y in range(1, 21):
        t.set((m, y, b - 1), "minecraft:ladder", st(facing="north", waterlogged=False))
    for y in (4, 9, 14, 19, 23):
        light(t, (m, y, m), True, light_block.endswith("soul_lantern")) if light_block != "minecraft:sea_lantern" else t.set((m, y, m), light_block)
    t.fill((a - 1, 1, m), (a, 2, m), AIR)
    t.set((a, 3, m), column, {"axis": "z"} if axis else None)
    # altar y faroles de la arena
    disc(t, C, C, 6.4, 0, wall2, 5.4)
    t.fill((C - 1, 0, C - 1), (C + 1, 0, C + 1), wall2)
    t.set((C, 1, C), "mimod:boss_altar")
    for x, z in ((3, 3), (S - 4, 3), (3, S - 4)):
        t.fill((x, 1, z), (x, 3, z), column, axis)
        lamp_at((x, 4, z))
    pot = {"desert": "cactus", "snow": "spruce_sapling", "jungle": "bamboo", "swamp": "red_mushroom", "mountain": "azalea_bush", "savanna": "acacia_sapling",
           "forest": "poppy"}.get(key)
    if pot:
        for x, z in ((C - 4, 2), (C + 4, 2), (2, C), (a - 1, a - 1)):
            t.set((x, 1, z), wall)
            t.set((x, 2, z), "minecraft:potted_" + pot)
        color = {"desert": "orange", "snow": "light_blue", "jungle": "lime", "swamp": "purple", "mountain": "white", "savanna": "yellow", "forest": "green"}[key]
        for x, z, side in ((C - 3, 2, "south"), (C + 3, 2, "south"), (a - 1, m, "west"), (m, a - 1, "north")):
            banner(t, (x, 4 if side == "south" else 14, z), side, color)
    speckle(t, rng, 0.12)
    if key == "ocean":
        flood(t)
    t.save(f"biome_tower_{key}")


# ------------------------------------------------------------------------------------------- jefes del cielo
def cherry_pagoda():
    """Pagoda de cerezo de 3 pisos con aleros curvos: el altar del Guardián en la planta baja (6 de alto) y cofres arriba."""
    S, H = 21, 30
    t = Template((S, H, S))
    c = S // 2
    rng = random.Random(1044)
    log, planks, roof = "minecraft:cherry_log", "minecraft:cherry_planks", "minecraft:crimson_planks"
    t.fill((1, 0, 1), (S - 2, 0, S - 2), "minecraft:polished_andesite")
    t.fill((3, 0, 3), (S - 4, 0, S - 4), planks)
    t.fill((1, 1, 1), (S - 2, H - 1, S - 2), AIR)
    tiers = [(3, 1, 6), (5, 9, 4), (7, 15, 4)]          # (margen, primera fila, alto)
    for n, (m, y0, h) in enumerate(tiers):
        a, b = m, S - 1 - m
        for x, z, side in border(a, a, b, b):
            i = (x if side in ("north", "south") else z) - a
            post = i % 4 == 0 or i == b - a
            for y in range(y0, y0 + h):
                t.set((x, y, z), log if post or y == y0 + h - 1 else planks if y == y0 else "minecraft:white_terracotta",
                      {"axis": "y" if post else "x" if side in ("north", "south") else "z"} if post or y == y0 + h - 1 else None)
            if i % 4 == 2:
                for y in range(y0 + 1, y0 + h - 1):
                    pane(t, (x, y, z), "minecraft:pink_stained_glass_pane")
        t.fill((a, y0 + h, a), (b, y0 + h, b), planks)
        if n == 2:
            tip = hip(t, a, a, b, b, y0 + h + 1, roof, over=2, cap=((log, {"axis": "y"}), (log, {"axis": "y"})))
        else:  # suelo del piso siguiente y faldón de dos filas alrededor
            t.fill((a + 2, y0 + h + 1, a + 2), (b - 2, y0 + h + 1, b - 2), planks)
            for k in range(-2, 2):
                for x, z, side in border(a + k, a + k, b - k, b - k):
                    stair(t, (x, y0 + h + (k if k > -2 else -1), z), roof, OPPOSITE[side])
            for x, z, side in border(a + 1, a + 1, b - 1, b - 1):
                t.set((x, y0 + h, z), planks)
        q = a - 2
        for x in (q, S - 1 - q):  # puntas levantadas con farol
            for z in (q, S - 1 - q):
                t.set((x, y0 + h - 1, z), roof)
                slab(t, (x, y0 + h, z), roof)
                light(t, (x, y0 + h - 2, z), True)
        if n:
            put(t, (a + 1, y0, b - 1), chest("mimod:chests/biome_tower_sky_gardens", "east"))
            light(t, (c, y0 + h - 1, c), True)
    light(t, (c + 3, 6, c), True)
    light(t, (c - 3, 6, c), True)
    light(t, (c, tip + 1, c))
    # puerta y subida por un poste
    t.fill((c - 1, 1, 3), (c + 1, 4, 3), AIR)
    for x, f in ((c - 1, "west"), (c + 1, "east")):
        stair(t, (x, 4, 3), planks, f, True)
    for (m, y0, h), (m2, y2, _) in zip(tiers, tiers[1:]):
        t.fill((c, y0, S - 2 - m2), (c, y2 - 1, S - 2 - m2), log, {"axis": "y"})
        for y in range(y0, y2):
            t.set((c, y, S - 3 - m2), "minecraft:ladder", st(facing="north", waterlogged=False))
    t.fill((c - 1, 0, c - 1), (c + 1, 0, c + 1), "minecraft:chiseled_stone_bricks")
    t.set((c, 1, c), "mimod:boss_altar")
    for x, z in ((1, 1), (S - 2, 1), (1, S - 2), (S - 2, S - 2)):
        t.set((x, 1, z), "minecraft:moss_block")
        t.set((x, 2, z), "minecraft:potted_cherry_sapling")
    t.save("biome_tower_sky_gardens")


def ice_fortress():
    """Fortaleza de hielo: muralla con merlones de nieve, cuatro torres redondas con agujas de hielo azul, cofres y el altar de la Reina."""
    S = 27
    t = Template((S, 27, S))
    c = S // 2
    rng = random.Random(77)
    ice, blue, snow, trim = "minecraft:packed_ice", "minecraft:blue_ice", "minecraft:snow_block", "minecraft:polished_diorite"
    t.fill((1, 0, 1), (S - 2, 0, S - 2), ice)
    t.fill((2, 1, 2), (S - 3, 8, S - 3), AIR)
    for x, z, side in border(2, 2, S - 3, S - 3):
        for y in range(1, 7):
            t.set((x, y, z), blue if y == 1 or rng.random() < 0.15 else ice)
        if (x + z) % 3:
            t.set((x, 7, z), snow)
    relief(t, 2, 2, S - 3, S - 3, 1, 6, trim, blue, 5, lambda x, z: z < 3 and abs(x - c) <= 2)
    t.fill((c - 1, 1, 1), (c + 1, 4, 2), AIR)
    for x in (c - 2, c + 2):
        t.fill((x, 1, 1), (x, 7, 1), blue)
        light(t, (x, 8, 1), soul=True)
    t.fill((c - 1, 5, 1), (c + 1, 6, 1), trim)
    for x, f in ((c - 1, "west"), (c + 1, "east")):
        stair(t, (x, 4, 1), trim, f, True)
        stair(t, (x, 4, 2), trim, f, True)
    for tx, tz in ((4, 4), (S - 5, 4), (4, S - 5), (S - 5, S - 5)):
        for y in range(1, 13):
            disc(t, tx, tz, 3.4, y, blue if y % 5 == 0 else ice)
            disc(t, tx, tz, 2.3, y, AIR)
        disc(t, tx, tz, 4.3, 12, trim, 2.3)
        cone(t, tx, tz, 4.3, 13, 11, (blue, ice, blue), 1.2)
        t.set((tx, 24, tz), "minecraft:end_rod", {"facing": "up"})
        dx, dz = (1 if tx < c else -1), (1 if tz < c else -1)
        t.fill((tx + 3 * dx, 1, tz), (tx + 3 * dx, 2, tz), AIR)
        for x, z in ((tx - 3 * dx, tz), (tx, tz - 3 * dz)):
            t.fill((x, 7, z), (x, 9, z), "minecraft:light_blue_stained_glass")
        put(t, (tx, 1, tz + dz), chest("mimod:chests/biome_tower_frost_spires", "north" if dz > 0 else "south"))
        light(t, (tx - dx, 1, tz - dz), soul=True)
    # estatuas de hielo y el altar
    for x, z in ((c - 6, c), (c + 6, c), (c, c + 7)):
        t.set((x, 1, z), trim)
        t.fill((x, 2, z), (x, 4, z), blue)
        light(t, (x, 5, z), soul=True)
    disc(t, c, c, 5.4, 0, snow, 4.4)
    t.fill((c - 1, 0, c - 1), (c + 1, 0, c + 1), blue)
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


def bays(n):
    """Reparte postes cada 3-5 bloques en una pared de n: posiciones de los postes, extremos incluidos."""
    k = max(1, round((n - 1) / 4))
    return [round(i * (n - 1) / k) for i in range(k + 1)]


def building(t, x0, z0, w, d, floors=1, door_at=None, door_facing="north", wall="minecraft:white_terracotta",
             beam="minecraft:dark_oak_log", roof="minecraft:dark_oak_planks", base="minecraft:cobblestone", trim="minecraft:spruce_planks",
             axis="x", smoke=True, floor="minecraft:spruce_planks", glass="minecraft:glass_pane", shutters="spruce"):
    """Casa de entramado: zócalo, postes cada 3-5 bloques, ventanas con contraventanas o flores, vigas vistas, tejado con alero y chimenea."""
    h = 4 * floors
    x1, z1 = x0 + w - 1, z0 + d - 1
    t.fill((x0, 0, z0), (x1, 0, z1), floor)
    t.fill((x0 + 1, 1, z0 + 1), (x1 - 1, h, z1 - 1), AIR)
    posts_x, posts_z = {x0 + p for p in bays(w)}, {z0 + p for p in bays(d)}
    for x, z, side in border(x0, z0, x1, z1):
        post = (x in posts_x) if side in ("north", "south") else (z in posts_z)
        for y in range(1, h + 1):
            if post:
                t.set((x, y, z), beam, {"axis": "y"})
            elif y % 4 == 0:
                t.set((x, y, z), beam, {"axis": "x" if side in ("north", "south") else "z"})
            else:
                t.set((x, y, z), base if y == 1 else wall)
    for y in range(4, h, 4):
        t.fill((x0 + 1, y, z0 + 1), (x1 - 1, y, z1 - 1), floor)
        t.set((x0 + 1, y, z1 - 1), AIR)
    for y in range(1, h if floors > 1 else 1):
        t.set((x0 + 1, y, z1 - 1), "minecraft:ladder", st(facing="north", waterlogged=False))
    # ventanas en el centro de cada paño (menos donde va la puerta o la escalera de mano)
    for y in range(2, h, 4):
        for posts, sides in ((sorted(posts_x), (("north", z0), ("south", z1))), (sorted(posts_z), (("west", x0), ("east", x1)))):
            for n, (a, b) in enumerate(zip(posts, posts[1:])):
                m, wide = a + (b - a) // 2, 1 if b - a < 5 else 2
                for side, fixed in sides:
                    x, z = (m, fixed) if side in ("north", "south") else (fixed, m)
                    if b - a < 3 or (door_at and y == 2 and abs(x - door_at[0]) + abs(z - door_at[1]) < 3) \
                            or (floors > 1 and abs(x - x0 - 1) + abs(z - z1 + 1) < 2):
                        continue
                    dx, dz = DIRS[side]
                    room_out = all(t.free((x + dx + i * abs(dz), y, z + dz + i * abs(dx))) for i in (-1, 0, wide))
                    window(t, x, y, z, side, 2, glass, w=wide, shutters=shutters if room_out and b - a >= 4 else None,
                           flowers=shutters if room_out and (n + y) % 2 == 0 else None)
    # vigas a la vista bajo el techo, con su farol
    mx, mz = x0 + w // 2, z0 + d // 2
    if floors == 1 or h > 4:
        for p in ({mz} if d < 10 else {z0 + d // 3, z1 - d // 3}):
            t.fill((x0 + 1, h, p), (x1 - 1, h, p), beam, {"axis": "x"})
            light(t, (mx, h - 1, p), True)
    if floors > 1:
        light(t, (mx, 3, mz), True)
    gable(t, x0, z0, x1, z1, h + 1, roof, trim, axis, wall, window=glass)
    if smoke:
        cx, cz, up = (x1 - 1, z0 + 2, 2) if axis == "x" else (x0 + 2, z0 + 1, 2)
        chimney(t, cx, cz, h + 1, h + up + 3, base)
    if door_at:
        x, z = door_at
        side = "west" if x == x0 else "east" if x == x1 else "north" if z == z0 else "south"
        dx, dz = DIRS[side]
        t.set((x, 3, z), beam, {"axis": "x" if dz else "z"})
        door(t, (x, 1, z), door_facing)
        out = (x + dx + abs(dz), 4, z + dz + abs(dx))
        if t.free(out):
            fence(t, out, "spruce")
        light(t, (out[0], 3, out[2]), True)


def medieval_village():
    """Aldea medieval amurallada: puerta, calle, plaza con pozo, taberna, herrería, tienda, zapatería, sastrería y casas."""
    rng = random.Random(1201)
    S = 47
    t = Template((S, 20, S))
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), "minecraft:grass_block", {"snowy": "false"})
    # muralla con almenas y torres en las esquinas
    c = S // 2
    gate = lambda x, z: z < 1 and abs(x - c) <= 4
    for x, z, _ in border(1, 1, S - 2, S - 2):
        for y in range(1, 6):
            t.set((x, y, z), "minecraft:cobblestone" if y < 2 or rng.random() < 0.2 else "minecraft:stone_bricks")
    relief(t, 1, 1, S - 2, S - 2, 1, 4, "minecraft:cobblestone", "minecraft:stone_bricks", 6, gate)
    battlement(t, 1, 1, S - 2, S - 2, 5, "minecraft:stone_bricks", corbel=False, skip=gate)
    for cx, cz in ((0, 0), (S - 5, 0), (0, S - 5), (S - 5, S - 5)):
        for y in range(1, 10):
            box_walls(t, (cx, y, cz), (cx + 4, y, cz + 4), "minecraft:cobblestone" if y < 4 else "minecraft:stone_bricks")
        t.fill((cx, 9, cz), (cx + 4, 9, cz + 4), "minecraft:spruce_planks")
        for x, z, side in border(cx, cz, cx + 4, cz + 4):
            if x in (cx, cx + 4) and z in (cz, cz + 4):
                t.fill((x, 9, z), (x, 12, z), "minecraft:stripped_spruce_log", {"axis": "y"})
            else:
                fence(t, (x, 10, z), "spruce")
        hip(t, cx, cz, cx + 4, cz + 4, 13, "minecraft:dark_oak_planks", steep=2, cap=(("minecraft:dark_oak_fence", FENCE),))
        t.set((cx + 2, 13, cz + 2), "minecraft:spruce_planks")
        t.fill((cx + 1, 13, cz + 2), (cx + 3, 13, cz + 2), "minecraft:spruce_planks")
        light(t, (cx + 2, 12, cz + 2), True)
    # puerta con torreones y matacán de madera
    for x0 in (c - 4, c + 2):
        t.fill((x0, 1, 0), (x0 + 2, 8, 2), "minecraft:stone_bricks")
        t.fill((x0, 1, 0), (x0 + 2, 1, 2), "minecraft:cobblestone")
        hip(t, x0, 0, x0 + 2, 2, 9, "minecraft:dark_oak_planks", over=0, steep=2, cap=(("minecraft:dark_oak_fence", FENCE),))
    t.fill((c - 1, 1, 0), (c + 1, 4, 2), AIR)
    t.fill((c - 1, 5, 0), (c + 1, 7, 2), "minecraft:spruce_planks")
    for x, f in ((c - 1, "west"), (c + 1, "east")):
        for z in range(3):
            stair(t, (x, 4, z), "minecraft:stone_bricks", f, True)
    gable(t, c - 1, 0, c + 1, 2, 8, "minecraft:dark_oak_planks", axis="z", over=0)
    window(t, c, 6, 0, "north", 1)
    for x in (c - 3, c + 3):
        banner(t, (x, 5, 3), "south")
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
    hip(t, c - 1, c - 1, c + 1, c + 1, 4, "minecraft:dark_oak_planks", cap=(("minecraft:dark_oak_planks", None),))
    t.set((c, 4, c), "minecraft:spruce_planks")
    light(t, (c, 3, c), True)
    # puestos del mercado en la plaza (cofres) con el minero y el comerciante para contratar
    for x, z in ((c - 5, c + 3), (c + 5, c + 3)):
        stall(t, x, z, "south", ("red", "white") if x < c else ("green", "white"), "spruce")
        put(t, (x, 1, z), chest("mimod:chests/medieval_market", "south"))
    # tablones de los gremios alrededor de la plaza (mirando al pozo)
    for (x, z), name, facing in (((c - 6, c), "hunters_board", "east"), ((c + 6, c), "miners_board", "west"), ((c, c + 6), "mages_board", "north")):
        t.set((x, 1, z), "mimod:" + name, {"facing": facing})
    t.entity((c - 3, 1, c + 4), "mimod:hired_miner")
    t.entity((c + 3, 1, c + 4), "mimod:hired_merchant")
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
        tree(t, x, 1, z)
    for x, y in ((31, 1), (32, 1), (33, 1), (32, 2)):  # leña del leñador
        t.set((x, y, 3), "minecraft:oak_log", {"axis": "z"})
    put(t, (29, 1, 3), chest("mimod:chests/medieval_house", "north"))
    t.entity((28, 1, 4), "mimod:hired_lumberjack")
    t.entity((c - 2, 1, 3), "mimod:hired_guard")
    t.entity((c + 2, 1, 3), "mimod:hired_guard")
    for x, z in ((c - 2, 6), (c + 2, 10), (c - 2, 14), (c - 5, c - 5), (c + 5, c - 5), (16, 26), (30, 26), (16, 36), (32, 36)):
        lamp(t, x, 1, z)
    garden(t, rng, 0.16)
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
    S, H = 19, 9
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
    columns(t, "minecraft:chiseled_stone_bricks", "minecraft:stone_bricks")
    cornice(t, 1, 1, S - 2, S - 2, H - 2, "minecraft:stone_bricks")
    relief_in = [(x, z, side) for x, z, side in border(1, 1, S - 2, S - 2) if (x + z) % 6 == 0]
    for x, z, side in relief_in:  # pilastras de los muros
        t.fill((x, 1, z), (x, H - 2, z), "minecraft:stone_bricks")
    t.fill((S // 2 - 1, 1, 0), (S // 2 + 1, 3, 0), AIR)
    collapse(t, rng, 0.13, keep=lambda p: p[1] == 0)
    for _ in range(18):  # escombros
        x, z = rng.randrange(1, S - 1), rng.randrange(1, S - 1)
        if t.blocks[(x, 1, z)][0] == AIR:
            slab(t, (x, 1, z), rng.choice(("minecraft:cobblestone", "minecraft:stone_bricks", "minecraft:mossy_cobblestone")))
    for _ in range(14):
        p = (rng.randrange(1, S - 1), rng.randrange(1, H - 1), rng.randrange(1, S - 1))
        if t.blocks.get(p, (AIR,))[0] == AIR:
            t.set(p, "minecraft:cobweb")
    c = S // 2
    put(t, (c, 1, c), spawner("minecraft:zombie"))
    put(t, (2, 1, 2), chest("mimod:chests/underground_ruins", "south"))
    put(t, (S - 3, 1, S - 3), chest("mimod:chests/underground_ruins", "north"))
    t.set((c, H - 1, 4), "minecraft:stone_bricks")
    hang(t, (c, H - 2, 4), 1)
    t.save("underground_ruins")


def buried_temple():
    """Templo enterrado de arenisca: pasillo de entrada, sala con columnas, cámara del sumo sacerdote y su altar."""
    S, H = 21, 12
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
    cornice(t, 1, 1, S - 2, S - 2, H - 2, "minecraft:smooth_sandstone")
    columns(t, "minecraft:chiseled_sandstone", "minecraft:smooth_sandstone", low=4)
    c = S // 2
    for i in (5, 10, 15):
        for x in (2, S - 3):
            hang(t, (x, H - 2, i), 3)
    # cámara interior con el altar
    box_walls(t, (c - 4, 1, c - 4), (c + 4, 6, c + 4), "minecraft:sandstone")
    t.fill((c - 4, 7, c - 4), (c + 4, 7, c + 4), "minecraft:cut_sandstone")
    for x, z, side in border(c - 5, c - 5, c + 5, c + 5):
        stair(t, (x, 7, z), "minecraft:smooth_sandstone", OPPOSITE[side], True)
    for k in range(3):
        t.fill((c - 3 + k, 8 + k, c - 3 + k), (c + 3 - k, 8 + k, c + 3 - k), "minecraft:gold_block" if k == 2 else "minecraft:smooth_sandstone")
    cornice(t, c - 3, c - 3, c + 3, c + 3, 6, "minecraft:smooth_sandstone")
    for x, z in ((c - 4, c - 4), (c + 4, c - 4), (c - 4, c + 4), (c + 4, c + 4), (c - 2, c - 4), (c + 2, c - 4)):
        t.fill((x, 1, z), (x, 6, z), "minecraft:chiseled_sandstone")
    for x in (c - 1, c + 1):
        t.fill((x, 1, c - 4), (x, 3, c - 4), AIR)
        stair(t, (x, 3, c - 4), "minecraft:smooth_sandstone", "west" if x < c else "east", True)
    for y in (1, 2, 3):
        t.set((c, y, c - 4), AIR)
    t.fill((c - 1, 0, c - 1), (c + 1, 0, c + 1), "minecraft:gold_block")
    t.set((c, 1, c), "mimod:boss_altar", {"lair": "temple"})
    for x, z in ((c - 3, c + 3), (c + 3, c + 3)):
        put(t, (x, 1, z), chest("mimod:chests/buried_temple", "north"))
    for x, z in ((2, 2), (S - 3, 2), (2, S - 3), (S - 3, S - 3)):
        put(t, (x, 1, z), chest("mimod:chests/buried_temple", "north"))
    light(t, (c, 6, c), True)
    for x in (c - 1, c, c + 1):  # entrada desde la cueva
        t.fill((x, 1, 0), (x, 3, 0), AIR)
    t.save("buried_temple")


def crypt():
    """Cripta: pasillo largo con nichos y sarcófagos, velas, generadores de esqueletos y el altar del Señor de la Cripta."""
    W, H, L = 15, 9, 29
    rng = random.Random(402)
    t = Template((W, H, L))
    stone = ("minecraft:polished_blackstone_bricks", "minecraft:cracked_polished_blackstone_bricks", "minecraft:deepslate_bricks")
    for x in range(W):
        for z in range(L):
            for y in range(H):
                edge = x in (0, W - 1) or z in (0, L - 1) or y in (0, H - 1)
                t.set((x, y, z), rng.choice(stone) if edge else AIR)
    c = W // 2
    for z in range(1, L - 8, 4):  # arcos fajones con pilastras y bóveda
        for x, f in ((1, "west"), (W - 2, "east")):
            t.fill((x, 1, z), (x, H - 2, z), "minecraft:polished_deepslate")
            stair(t, (x + (1 if x == 1 else -1), H - 2, z), "minecraft:deepslate_bricks", f, True)
    cornice(t, 1, 1, W - 2, L - 2, H - 2, "minecraft:deepslate_bricks")
    for z in range(1, L - 5):
        t.set((c, 0, z), "minecraft:polished_deepslate")
        for x in (c - 1, c + 1):
            t.set((x, 0, z), "minecraft:deepslate_tiles")
    for z in range(3, L - 8, 4):
        for x in (1, W - 2):  # sarcófagos en los lados
            t.set((x, 1, z), "minecraft:polished_deepslate")
            t.set((x, 2, z), "minecraft:deepslate_tile_slab", {"type": "bottom", "waterlogged": "false"})
            put(t, (x + (1 if x == 1 else -1), 1, z), ("minecraft:candle", {"candles": "3", "lit": "true", "waterlogged": "false"}, None))
        hang(t, (c, H - 2, z), 1, True)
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
    S, H = 37, 18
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
        north = bz >= c  # fachada que da a la plaza
        for x, z, side in border(bx, bz, bx + 8, bz + 7):
            corner = x in (bx, bx + 8) and z in (bz, bz + 7)
            if corner:
                t.fill((x, 1, z), (x, h, z), "minecraft:polished_deepslate")
            t.set((x, 1, z), "minecraft:cobbled_deepslate")
            if not corner and (x - bx + z - bz) % 3 == 2:
                for y in range(2, h - 1, 4):
                    bars = rng.random() < 0.6
                    t.fill((x, y, z), (x, y + 1, z), "minecraft:iron_bars" if bars else AIR, FENCE if bars else None)
        t.fill((bx + 1, h + 1, bz + 1), (bx + 7, h + 1, bz + 6), "minecraft:deepslate_tile_slab", {"type": "bottom", "waterlogged": "false"})
        for x, z, side in border(bx, bz, bx + 8, bz + 7):  # cornisa rota
            if rng.random() < 0.8:
                stair(t, (x, h + 1, z), "minecraft:deepslate_tiles", OPPOSITE[side])
        for y in (1, 2):
            t.set((bx + 4, y, bz + (7 if bz < c else 0)), AIR)
        put(t, (bx + 2, 1, bz + 2), chest("mimod:chests/lost_city", "east"))
        if i % 3 == 0:
            put(t, (bx + 6, 1, bz + 5), spawner("mimod:lost_miner"))
        light(t, (bx + 4, 1, bz + 3), False, True)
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
    for i in (-1, 0, 1):  # cuatro bocas a las cuevas de alrededor
        for x, z in ((c + i, 0), (c + i, S - 1), (0, c + i), (S - 1, c + i)):
            t.fill((x, 1, z), (x, 3, z), AIR)
    # plaza central con el altar
    t.fill((c - 2, 0, c - 2), (c + 2, 0, c + 2), "minecraft:reinforced_deepslate")
    t.set((c, 1, c), "mimod:boss_altar", {"lair": "city"})
    for x, z in ((c - 3, c - 3), (c + 3, c - 3), (c - 3, c + 3), (c + 3, c + 3)):
        t.fill((x, 1, z), (x, 4, z), "minecraft:chiseled_deepslate")
        light(t, (x, 5, z), False, True)
    for x, z in ((c - 7, c - 3), (c + 7, c + 3), (c - 3, c + 7), (c + 3, c - 7)):  # farolas de las calles
        if t.free((x, 1, z)) or t.blocks[(x, 1, z)][0] == AIR:
            t.fill((x, 1, z), (x, 3, z), "minecraft:deepslate_brick_wall", WALL_POST)
            light(t, (x, 4, z), False, True)
    for x, z, side in border(1, 1, S - 2, S - 2):  # la bóveda de la caverna se redondea
        t.set((x, H - 2, z), "minecraft:deepslate")
        if rng.random() < 0.6:
            t.set((x, H - 3, z), "minecraft:deepslate")
    for _ in range(26):  # estalactitas de pizarra
        x, z = rng.randrange(2, S - 2), rng.randrange(2, S - 2)
        if t.blocks[(x, H - 2, z)][0] == AIR and max(abs(x - c), abs(z - c)) > 5:
            t.fill((x, H - 2, z), (x, H - 1 - rng.randint(1, 3), z), "minecraft:cobbled_deepslate")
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

    for x0 in (1, 11):
        tent(t, x0, 1, 5, ("minecraft:brown_wool", "minecraft:green_wool"))
        bed(t, (x0 + 1, 1, 3), "north", "brown")
    for x, z in ((8, 4), (3, 10), (13, 10)):
        lamp(t, x, 1, z)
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
    """Faro: torre redonda que se estrecha, a franjas rojas y blancas, sobre un peñasco; galería con linterna y cofre, y la casa del farero."""
    S, W = 15, 26
    c = S // 2
    rng = random.Random(2706)
    t = Template((W, 38, S))
    rock = ("minecraft:cobblestone", "minecraft:stone", "minecraft:mossy_cobblestone", "minecraft:andesite")
    disc(t, c, c, 7.4, 0, lambda x, z: rng.choice(rock))
    t.fill((c, 0, 1), (W - 2, 0, S - 2), "minecraft:stone_bricks")
    t.fill((0, 1, 0), (W - 1, 8, S - 1), AIR)
    for x in range(S):
        for z in range(S):
            d = math.hypot(x - c, z - c)
            if d <= 7.2 and x < c + 3:
                t.fill((x, 1, z), (x, max(0, min(3, int(7.6 - d + rng.random()))), z), rng.choice(rock)) if 7.6 - d >= 1 else None
    radius = lambda y: 4.6 if y < 8 else 4.1 if y < 16 else 3.6
    for y in range(1, 26):
        band = "minecraft:stone_bricks" if y < 5 else "minecraft:white_concrete" if (y - 5) // 4 % 2 == 0 else "minecraft:red_concrete"
        disc(t, c, c, radius(y), y, band)
        disc(t, c, c, 2.9, y, "minecraft:spruce_planks" if y in (9, 17) else AIR)
        t.set((c, y, c), "minecraft:stone_bricks")
        t.set((c, y, c + 1), "minecraft:ladder", st(facing="south", waterlogged=False))
    for y, side in ((7, "north"), (11, "west"), (13, "south"), (19, "north"), (22, "east")):
        dx, dz = DIRS[side]
        for k in (3, 4):
            if t.blocks.get((c + dx * k, y, c + dz * k), (AIR,))[0] != AIR:
                t.fill((c + dx * k, y, c + dz * k), (c + dx * k, y + 1, c + dz * k), "minecraft:glass" if k == 4 or y > 15 else AIR)
    for y in (6, 14, 22):
        light(t, (c - 2, y, c), True) if t.set((c - 2, y + 1, c), "minecraft:stone_bricks") is None else None
    # entrada por el este, desde la casa del farero
    t.fill((c + 3, 1, c), (c + 5, 2, c), AIR)
    door(t, (c + 4, 1, c), "west")
    # galería y linterna
    disc(t, c, c, 4.7, 25, "minecraft:polished_andesite", 3.6)
    disc(t, c, c, 5.6, 26, "minecraft:polished_andesite")
    disc(t, c, c, 5.6, 27, "minecraft:iron_bars", 4.7, st(east=False, north=False, south=False, west=False, waterlogged=False))
    t.set((c, 26, c + 1), "minecraft:ladder", st(facing="south", waterlogged=False))
    for y in (27, 28, 29, 30):
        disc(t, c, c, 2.9, y, "minecraft:glass" if y < 30 else "minecraft:polished_andesite", 1.9)
        disc(t, c, c, 1.9, y, AIR)
    for x, z in ((c - 2, c - 2), (c + 2, c - 2), (c - 2, c + 2), (c + 2, c + 2)):
        t.fill((x, 27, z), (x, 30, z), "minecraft:polished_andesite")
    t.set((c, 27, c), "minecraft:polished_andesite")
    t.set((c, 28, c), "minecraft:sea_lantern")
    t.set((c, 29, c), "minecraft:glowstone")
    t.fill((c, 27, c + 2), (c, 28, c + 2), AIR)
    peak = cone(t, c, c, 4.3, 31, 5, ("minecraft:red_concrete",), 1.0)
    t.set((c, peak, c), "minecraft:lightning_rod", {"facing": "up", "powered": "false", "waterlogged": "false"})
    put(t, (c - 3, 27, c + 3), chest("mimod:chests/lighthouse", "east"))
    # casa del farero
    building(t, 16, 3, 8, 7, door_at=(16, 7), door_facing="east", beam="minecraft:stripped_spruce_log", roof="minecraft:dark_oak_planks", base="minecraft:stone_bricks")
    bed(t, (22, 1, 4), "north", "blue")
    t.set((22, 1, 8), "minecraft:crafting_table")
    t.set((21, 1, 8), "minecraft:furnace", {"facing": "north", "lit": "false"})
    t.set((17, 1, 4), "minecraft:barrel", {"facing": "up", "open": "false"})
    t.set((17, 1, 8), "minecraft:cartography_table")
    for x, z in ((14, 4), (14, 10)):
        lamp(t, x, 1, z)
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
        t.fill((c - 3, y + 1, c), (c + 3, y + 1, c), f"minecraft:{log}", {"axis": "x"})
        light(t, (c, y, c), True)
    t.save(variant_name("abandoned_mine", variant))


def witch_tower():
    """Torre de la bruja: casa torcida sobre pilotes alrededor de un tronco, con calderos, pociones, sombrero de tejas y huerto raro."""
    S, H = 17, 29
    c = S // 2
    rng = random.Random(1809)
    t = Template((S, H, S))
    planks, dark, log = "minecraft:mangrove_planks", "minecraft:dark_oak_planks", "minecraft:mangrove_log"
    for x in range(S):
        for z in range(S):
            wet = rng.random() < 0.25
            t.set((x, 0, z), "minecraft:mud" if wet else "minecraft:grass_block", None if wet else {"snowy": "false"})
    t.fill((0, 1, 0), (S - 1, H - 1, S - 1), AIR)
    plants = ("mimod:mandrake", "mimod:echinacea", "mimod:lavender", "mimod:mint", "mimod:ginseng")
    for i, (x, z) in enumerate((a, b) for a in (1, 2, S - 3, S - 2) for b in (1, 2, S - 3, S - 2)):
        t.set((x, 0, z), "minecraft:grass_block", {"snowy": "false"})
        t.set((x, 1, z), plants[i % 5])
    # pilotes con riostras; tronco central con la escalera de mano
    for x, z in ((c - 3, c - 3), (c + 3, c - 3), (c - 3, c + 3), (c + 3, c + 3)):
        t.fill((x, 0, z), (x, 3, z), log, {"axis": "y"})
        stair(t, (x + (1 if x < c else -1), 3, z), dark, "west" if x < c else "east", True)
        stair(t, (x, 3, z + (1 if z < c else -1)), dark, "north" if z < c else "south", True)
    # plantas: (desvío x, desvío z, radio, suelo)
    plan = ((0, 0, 3, 4), (1, 0, 4, 9), (0, 1, 3, 14))
    for n, (ox, oz, r, y0) in enumerate(plan):
        x0, x1, z0, z1 = c + ox - r, c + ox + r, c + oz - r, c + oz + r
        t.fill((x0, y0, z0), (x1, y0, z1), dark)
        for x, z, side in border(x0, z0, x1, z1):
            post = x in (x0, x1) and z in (z0, z1)
            t.fill((x, y0 + 1, z), (x, y0 + 4, z), log if post else planks if n != 1 else "minecraft:mud_bricks", {"axis": "y"} if post else None)
            if n == 1 and t.free((x, y0 - 1, z)):  # ménsulas del piso volado
                stair(t, (x, y0 - 1, z), dark, OPPOSITE[side], True)
        for side, x, z in (("east", x1, c + oz + 1), ("west", x0, c + oz - 1), ("north", c + ox - 1 if n else c + ox + 2, z0), ("south", c + ox + 1, z1)):
            window(t, x, y0 + 2, z, side, 2, "minecraft:yellow_stained_glass_pane", shutters="dark_oak" if n == 1 else None, flowers="dark_oak" if n == 0 and side != "north" else None)
    t.fill((c, 1, c), (c, 18, c), log, {"axis": "y"})
    for y in range(1, 15):
        t.set((c, y, c - 1), "minecraft:ladder", st(facing="north", waterlogged=False))
    # tejado de sombrero, con la punta torcida
    ox, oz, r, y0 = plan[2]
    tip = hip(t, c + ox - r, c + oz - r, c + ox + r, c + oz + r, 19, dark, over=2, steep=2, solid=dark)
    t.fill((c, tip, c + 1), (c, tip + 1, c + 1), "minecraft:dark_oak_log", {"axis": "y"})
    t.set((c + 1, tip + 1, c + 1), "minecraft:dark_oak_log", {"axis": "x"})
    light(t, (c + 1, tip, c + 1), True, True)
    # interiores
    for x in (c - 2, c + 2):
        t.set((x, 5, c + 2), "minecraft:water_cauldron", {"level": "3"})
    t.set((c, 5, c + 2), "minecraft:lava_cauldron")
    t.set((c - 2, 10, c + 3), "minecraft:brewing_stand", {"has_bottle_0": "true", "has_bottle_1": "false", "has_bottle_2": "true"})
    for x, z, plant in ((c + 4, c + 3, "red_mushroom"), (c + 4, c - 3, "brown_mushroom"), (c - 2, c - 3, "fern")):
        t.set((x, 10, z), "minecraft:potted_" + plant)
    t.fill((c + 1, 10, c + 3), (c + 3, 11, c + 3), "minecraft:bookshelf")
    put(t, (c - 1, 15, c + 3), chest("mimod:chests/witch_tower", "north"))
    t.set((c + 1, 15, c + 3), "minecraft:crafting_table")
    t.set((c + 2, 15, c - 1), "minecraft:enchanting_table")
    for x, y, z in ((c - 2, 7, c - 2), (c + 2, 12, c - 2), (c - 2, 17, c + 1)):
        t.set((x, y + 1, z), "minecraft:chain", st(axis="y", waterlogged=False)) if t.blocks[(x, y + 2, z)][0] != AIR else t.set((x, y + 1, z), dark)
        light(t, (x, y, z), True, True)
    for x, z in ((c - 4, c), (c + 4, c + 4)):
        lamp(t, x, 1, z, "mangrove", True, 1)
    garden(t, rng, 0.3, 1, ("brown_mushroom", "fern", "short_grass", "short_grass", "red_mushroom", "blue_orchid"))
    t.save("witch_tower")


def mountain_monastery():
    """Monasterio de montaña: claustro con tejado a dos aguas alrededor de un jardín con fuente, torre campanario, capilla,
    biblioteca con libros encantados y celdas de los monjes."""
    S, H, o = 29, 27, 2
    c = S // 2
    e = S - 1 - o  # muro exterior: de o a e
    rng = random.Random(640)
    t = Template((S, H, S))
    main, slate, wood = "minecraft:stone_bricks", "minecraft:deepslate_tiles", "minecraft:spruce_planks"
    for x in range(o - 1, e + 2):
        for z in range(o - 1, e + 2):
            t.set((x, 0, z), rng.choice((main, main, "minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks")))
            t.fill((x, 1, z), (x, 9, z), AIR)
    gate = lambda x, z: z > e and abs(x - c) <= 2
    for x, z, side in border(o, o, e, e):
        for y in range(1, 6):
            t.set((x, y, z), "minecraft:cobblestone" if y == 1 else "minecraft:white_terracotta" if y < 5 else main)
        i = (x if side in ("north", "south") else z) - o
        if i % 4 == 0:
            t.fill((x, 1, z), (x, 5, z), "minecraft:stripped_spruce_log", {"axis": "y"})
        elif i % 4 == 2 and abs(i - (c - o)) > 2:
            window(t, x, 3, z, side, 1, frame=main)
    # galería: arcos sobre columnas, seis de fondo
    a, b = o + 6, e - 6
    for x, z, side in border(a, a, b, b):
        i = (x if side in ("north", "south") else z) - a
        if i % 4 == 0:
            t.fill((x, 1, z), (x, 4, z), "minecraft:stripped_spruce_log", {"axis": "y"})
        else:
            along = ("west", "east") if side in ("north", "south") else ("north", "south")
            if i % 4 != 2:
                stair(t, (x, 4, z), wood, along[0] if i % 4 == 1 else along[1], True)
            if i != (b - a) // 2:
                fence(t, (x, 1, z), "spruce")
        t.set((x, 5, z), "minecraft:stripped_spruce_log", {"axis": "x" if side in ("north", "south") else "z"})
    for x in range(o + 1, e):
        for z in range(o + 1, e):
            if not (a < x < b and a < z < b) and t.free((x, 5, z)):
                slab(t, (x, 5, z), wood, True)
    for k in range(-1, 8):  # tejado: sube desde fuera y baja hacia el patio
        y = 6 + min(k, 6 - k)
        for x, z, side in border(o + k, o + k, e - k, e - k):
            if k == 3:
                t.set((x, y, z), slate)
                slab(t, (x, y + 1, z), slate)
            else:
                stair(t, (x, y, z), slate, OPPOSITE[side] if k < 3 else side)
    # puerta sur con tejadillo
    t.fill((c - 1, 1, e), (c + 1, 3, e), AIR)
    for x, f in ((c - 1, "west"), (c + 1, "east")):
        stair(t, (x, 3, e), wood, f, True)
        light(t, (x + (1 if f == "east" else -1), 4, e + 1), True)
    # jardín con fuente, cerezos y farolas de piedra
    for x in range(a + 1, b):
        for z in range(a + 1, b):
            t.set((x, 0, z), "minecraft:gravel" if x == c or z == c else "minecraft:grass_block")
    disc(t, c, c, 2.3, 1, "minecraft:stone_brick_slab", 1.5, {"type": "bottom", "waterlogged": "false"})
    disc(t, c, c, 1.5, 0, "minecraft:water", 0.5, {"level": "0"})
    t.fill((c, 0, c), (c, 2, c), "minecraft:chiseled_stone_bricks")
    light(t, (c, 3, c))
    for x, z in ((a + 3, a + 3), (b - 3, b - 3)):
        tree(t, x, 1, z, "cherry", 4)
    for x, z in ((b - 3, a + 3), (a + 3, b - 3)):
        t.set((x, 1, z), "minecraft:stone_brick_wall", WALL_POST)
        t.set((x, 2, z), "minecraft:chiseled_stone_bricks")
        light(t, (x, 3, z))
    # campanario sobre la capilla (ala norte)
    x0, x1, z0, z1 = c - 3, c + 3, o, o + 6
    for y in range(5, 17):
        for x, z, side in border(x0, z0, x1, z1):
            post = x in (x0, x1) and z in (z0, z1)
            t.set((x, y, z), "minecraft:stripped_spruce_log" if post else wood if y in (10, 16) else "minecraft:white_terracotta" if y < 13 else AIR, {"axis": "y"} if post else None)
        t.fill((x0 + 1, y, z0 + 1), (x1 - 1, y, z1 - 1), wood if y in (5, 12) else AIR)
    for side, x, z in (("north", c, z0), ("south", c, z1), ("west", x0, z0 + 3), ("east", x1, z0 + 3)):
        window(t, x, 10 if side in ("south", "west", "east") else 7, z, side, 2, frame=wood)
    for x, z, _ in border(x0, z0, x1, z1):
        if t.free((x, 13, z)):
            fence(t, (x, 13, z), "spruce")
    hip(t, x0, z0, x1, z1, 17, slate, over=2, cap=(("minecraft:gold_block", None), ("minecraft:lightning_rod", {"facing": "up", "powered": "false", "waterlogged": "false"})))
    t.fill((c, 17, z0), (c, 17, z1), "minecraft:stripped_spruce_log", {"axis": "z"})
    t.set((c, 16, z0 + 3), "minecraft:bell", {"attachment": "ceiling", "facing": "south", "powered": "false"})
    # la capilla es más alta: hueco hasta el campanario con escalera de mano
    for y in range(1, 13):
        t.set((x0 + 1, y, z0 + 1), "minecraft:ladder", st(facing="south", waterlogged=False))
    t.set((c, 1, o + 1), "minecraft:chiseled_stone_bricks")
    t.set((c, 2, o + 1), "minecraft:candle", {"candles": "4", "lit": "true", "waterlogged": "false"})
    for x in (c - 2, c + 1):
        for z in (o + 4, o + 5):
            for i in (0, 1):
                stair(t, (x + i, 1, z), wood, "south")
    for x in (c - 1, c + 1):
        put(t, (x, 1, o + 1), ("minecraft:candle", {"candles": "4", "lit": "true", "waterlogged": "false"}, None))
    # biblioteca (ala oeste)
    for z in range(o + 2, e - 1, 2):
        t.fill((o + 1, 1, z), (o + 1, 3, z), "minecraft:bookshelf")
        if a <= z <= b and z != c:
            t.fill((o + 4, 1, z), (o + 4, 2, z), "minecraft:bookshelf")
    t.set((o + 3, 1, c), "minecraft:enchanting_table")
    t.set((o + 3, 1, c + 3), "minecraft:lectern", {"facing": "east", "has_book": "false", "powered": "false"})
    put(t, (o + 2, 1, o + 1), chest("mimod:chests/mountain_monastery", "south"))
    put(t, (o + 2, 1, e - 1), chest("mimod:chests/mountain_monastery", "north"))
    # celdas (ala este): tabiques, camas y cofres vacíos de barril
    for z in (o + 4, o + 9, c + 2, c + 7):
        bed(t, (e - 1, 1, z), "east", "brown")
        t.set((e - 1, 1, z + 1), "minecraft:barrel", {"facing": "up", "open": "false"})
        t.fill((e - 3, 1, z + 2), (e - 1, 3, z + 2), wood)
        t.fill((e - 3, 4, z + 2), (e - 1, 4, z + 2), wood)
    for i in range(o + 3, e - 1, 6):
        for x, z in ((i, o + 3), (i, e - 3), (o + 3, i), (e - 4, i)):
            if t.free((x, 4, z)) and not x0 <= x <= x1:
                light(t, (x, 4, z), True)
    light(t, (c, 4, o + 3), True)
    light(t, (c + 1, 11, o + 3), True)
    for pos, prof in (((c, 1, a + 2), "minecraft:librarian"), ((c + 3, 1, b - 2), "minecraft:cleric")):
        villager(t, pos, prof)
    garden(t, rng, 0.3)
    t.save("mountain_monastery")


def pirate_ship():
    """Barco pirata varado: casco curvo con brecha en la bodega, castillos de proa y popa, camarote del capitán con ventanales,
    tres mástiles con velas hinchadas, cofa, bauprés, cañones y bandera negra."""
    W, H, L = 17, 28, 42
    c = W // 2
    t = Template((W, H, L))
    rng = random.Random(1717)
    hull, stripe, deck, log = "minecraft:dark_oak_planks", "minecraft:stripped_spruce_log", "minecraft:spruce_planks", "minecraft:dark_oak_log"
    z0, z1 = 7, 38  # proa y popa
    half = lambda z: min(5, 1 + round((z - z0) * 0.85)) if z < z0 + 6 else 5 if z < z1 - 4 else 4
    for z in range(z0, z1 + 1):
        for y in range(0, 7):
            keel = {0: 3, 1: 1.6, 2: 0.7}.get(y, 0)
            w = round(half(z) - keel)
            if y < 3 and (z < z0 + 3 - y or z > z1 - 2 + y):
                continue
            for x in range(c - w, c + w + 1):
                shell = abs(x - c) == w or y == 0 or z in (z0, z1) or z < z0 + 3 - y + 1
                if y == 6:
                    if shell:
                        t.set((x, y, z), hull)
                elif y == 5 and not shell:
                    t.set((x, y, z), deck)
                else:
                    t.set((x, y, z), (stripe if y == 4 else hull) if shell else AIR, {"axis": "z"} if shell and y == 4 else None)
        for x in (c - half(z), c + half(z)):  # borda
            if z0 + 2 < z < z1 - 9:
                fence(t, (x, 7, z), "dark_oak")
        for y in (0, 1, 2):  # el tablazón de cada altura cierra con el de arriba
            a, b = round(half(z) - {0: 3, 1: 1.6}.get(y, 0.7)), round(half(z) - {0: 1.6, 1: 0.7}.get(y, 0))
            if not (y < 3 and (z < z0 + 3 - y or z > z1 - 2 + y)):
                for w in range(a, b):
                    for x in (c - w, c + w):
                        if t.free((x, y + 1, z)) or t.blocks[(x, y + 1, z)][0] == AIR and w < b - 1:
                            t.set((x, y + 1, z), hull)
    # castillo de proa y bauprés
    for z in range(z0 + 1, z0 + 7):
        w = half(z)
        for x in range(c - w, c + w + 1):
            t.set((x, 7, z), hull if abs(x - c) == w else deck)
        for x in (c - w, c + w):
            fence(t, (x, 8, z), "dark_oak")
    for x in range(c - 5, c + 6):
        stair(t, (x, 7, z0 + 7), deck, "north") if abs(x - c) < 5 else None
        if abs(x - c) < 5:
            stair(t, (x, 6, z0 + 8), deck, "north")
            t.set((x, 6, z0 + 7), deck)
    for i in range(8):
        t.set((c, 7 + i // 2, z0 - i), log, {"axis": "z"})
    light(t, (c, 6, z0 - 1), True)
    # castillo de popa: camarote, ventanales y cubierta con escalera
    p0 = z1 - 9
    for z in range(p0, z1 + 1):
        w = half(z)
        for x in range(c - w, c + w + 1):
            shell = abs(x - c) == w or z in (p0, z1)
            for y in (6, 7, 8):
                post = shell and (abs(x - c) == w and (z in (p0, z1) or (z - p0) % 3 == 0) or z in (p0, z1) and abs(x - c) in (w, 0))
                t.set((x, y, z), (stripe if post else hull) if shell else AIR, {"axis": "y"} if post else None)
            t.set((x, 9, z), hull if shell else deck)
            if shell:
                fence(t, (x, 10, z), "dark_oak")
    t.fill((c - 3, 10, p0), (c - 2, 10, p0), AIR)
    for z in (p0 + 1, p0 + 4, p0 + 7):
        for x, side in ((c - 5, "west"), (c + 5, "east")):
            if half(z) == 5:
                window(t, x, 7, z, side, 1, w=2)
    for x in (c - 3, c - 2, c - 1, c + 1, c + 2, c + 3):
        window(t, x, 7, z1, "south", 2, "minecraft:yellow_stained_glass_pane")
    for i, y in enumerate((6, 7, 8, 9)):
        for x in (c - 3, c - 2):
            stair(t, (x, y, p0 - 4 + i), deck, "south")
            if i:
                t.fill((x, 6, p0 - 4 + i), (x, y - 1, p0 - 4 + i), hull)
    t.fill((c, 6, p0), (c, 8, p0), stripe, {"axis": "y"})
    door(t, (c + 1, 6, p0), "north")
    light(t, (c + 3, 8, p0 - 1), True)
    t.set((c + 3, 9, p0 - 1), deck)
    for x in (c - 4, c + 4):
        light(t, (x, 11, z1), False)
    t.set((c, 10, z1 - 2), "minecraft:lectern", {"facing": "north", "has_book": "false", "powered": "false"})
    put(t, (c, 6, z1 - 1), chest("mimod:chests/pirate_ship", "north"))
    put(t, (c - 2, 6, z1 - 1), chest("mimod:chests/pirate_ship", "north"))
    t.set((c + 2, 6, z1 - 1), "minecraft:cartography_table")
    t.set((c + 3, 6, z1 - 3), "minecraft:bookshelf")
    bed(t, (c - 3, 6, z1 - 3), "south", "red")
    light(t, (c, 8, z1 - 4), True)
    t.fill((c - 1, 5, z1 - 5), (c + 1, 5, z1 - 2), "minecraft:red_concrete")
    # bodega: barriles, cofre, brecha en el casco y escalera a cubierta
    for z in (z0 + 10, z0 + 12, z0 + 13):
        t.set((c - 3, 1, z), "minecraft:barrel", {"facing": "up", "open": "false"})
        t.set((c - 3, 2, z), "minecraft:barrel", {"facing": "up", "open": "false"}) if z > z0 + 11 else None
    put(t, (c - 3, 1, z0 + 15), chest("mimod:chests/pirate_ship", "east"))
    for z in range(z0 + 8, z1 - 3, 8):
        light(t, (c + 2, 4, z), True)
    # mástiles: (z, alto, media verga, nº de velas)
    for mz, top, span, rows in ((z0 + 5, 20, 5, 2), (z0 + 16, 25, 7, 2), (z1 - 5, 18, 4, 1)):
        t.fill((c, 1, mz), (c, top, mz), log, {"axis": "y"})
        for row in range(rows):
            s, hi = span - 2 * row, top - 2 - 7 * (rows - 1 - row) if rows > 1 else top - 2
            lo = hi - (5 if row == 0 else 4)
            t.fill((c - s, hi, mz - 1), (c + s, hi, mz - 1), log, {"axis": "x"})
            for y in range(lo, hi):
                billow = 1 if lo < y < hi - 1 else 0
                for x in range(c - s + 1, c + s):
                    if not (y == lo and rng.random() < 0.45 or rng.random() < 0.05):
                        t.set((x, y, mz - 1 - billow), "minecraft:white_wool" if (y - lo) % 3 else "minecraft:light_gray_wool")
        t.fill((c, top + 1, mz), (c, top + 1, mz), "minecraft:dark_oak_fence", FENCE)
        t.fill((c + 1, top, mz), (c + 3, top + 1, mz), "minecraft:black_wool")
        t.set((c + 3, top, mz), AIR)
    mz = z0 + 16  # escalera de mano del palo mayor, de la bodega a la cofa
    for y in range(1, 19):
        t.set((c, y, mz + 1), "minecraft:ladder", st(facing="south", waterlogged=False))
    for x in range(c - 2, c + 3):
        for z in range(mz - 2, mz + 3):
            if abs(x - c) + abs(z - mz) < 4 and (x, z) not in ((c, mz), (c, mz + 1)):
                if t.free((x, 18, z)):
                    slab(t, (x, 18, z), deck, True)
                if max(abs(x - c), abs(z - mz)) == 2 and t.free((x, 19, z)):
                    fence(t, (x, 19, z), "dark_oak")
    # cañones por las portas
    for z in (z0 + 11, z0 + 15, z0 + 19):
        for x, f in ((c - 5, "west"), (c + 5, "east")):
            t.set((x, 6, z), "minecraft:dispenser", {"facing": f, "triggered": "false"})
            t.set((x + (1 if f == "west" else -1), 6, z), "minecraft:spruce_slab", {"type": "bottom", "waterlogged": "false"})
    t.fill((c + 3, 1, z0 + 14), (c + 6, 3, z0 + 17), AIR)
    for x, y, z in ((c + 5, 3, z0 + 14), (c + 4, 1, z0 + 14), (c + 5, 3, z0 + 17)):
        t.set((x, y, z), hull)
    for z in range(z0 + 13, z0 + 19):
        for x in range(c + 3, c + 8):
            if (x - c - 4) + abs(z - z0 - 15.5) < 5:
                t.set((x, 0, z), "minecraft:sand")
    t.save("pirate_ship")
    sink(t, "abyss_shipwreck", 5310)


def flood(t):
    """Llena de agua la plantilla: el aire pasa a agua y lo que puede mojarse queda mojado."""
    for pos, (block, props, be) in list(t.blocks.items()):
        if block == AIR:
            t.set(pos, "minecraft:water", {"level": "0"})
        elif props and "waterlogged" in dict(props):
            t.set(pos, block, dict(dict(props), waterlogged="true"), be)


def sink(t, name, seed):
    """Versión hundida de una plantilla: todo el aire pasa a agua, velas rotas, algas y corales, cofres del naufragio con pociones
    de respiración y la arena del fondo cubierta de grava."""
    rng = random.Random(seed)
    water = {"waterlogged": "true"}
    flood(t)
    for pos, (block, props, be) in list(t.blocks.items()):
        if block.endswith("_wool") and rng.random() < 0.5:
            t.set(pos, "minecraft:water", {"level": "0"})
        elif block == "minecraft:chest":
            t.set(pos, block, dict(props), dict(be or {}, LootTable="mimod:chests/abyss_shipwreck"))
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
    S, H = 25, 16
    c = S // 2
    rng = random.Random(1311)
    t = Template((S, H, S))
    for x in range(S):
        for z in range(S):
            t.set((x, 0, z), rng.choice(("minecraft:podzol", "minecraft:coarse_dirt", "minecraft:podzol", "minecraft:soul_soil")))
            for y in range(1, H):
                t.set((x, y, z), AIR)
            if x in (0, S - 1) or z in (0, S - 1):
                if not (z == 0 and c - 1 <= x <= c + 1):
                    t.set((x, 1, z), "minecraft:iron_bars", dict(FENCE, **{"east": str(z in (0, S - 1)).lower(), "west": str(z in (0, S - 1)).lower(),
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
            t.set((x, 0, z), "minecraft:coarse_dirt")
    # camino, puerta con arco, árboles muertos y el panteón al fondo
    for z in range(0, 15):
        for x in (c - 1, c, c + 1):
            t.set((x, 0, z), rng.choice(("minecraft:gravel", "minecraft:cobblestone", "minecraft:mossy_cobblestone")))
            if t.blocks[(x, 1, z)][0] not in (AIR, "minecraft:iron_bars"):
                t.fill((x, 1, z), (x, 2, z), AIR)
    for x in (c - 2, c + 2):
        t.fill((x, 1, 0), (x, 4, 0), "minecraft:polished_blackstone_bricks")
        light(t, (x, 5, 0), soul=True)
    t.fill((c - 1, 4, 0), (c + 1, 4, 0), "minecraft:iron_bars", FENCE)
    for x, z, h in ((3, 20, 6), (S - 4, 18, 5), (S - 3, 4, 4)):
        t.fill((x, 0, z), (x, h, z), "minecraft:dark_oak_log", {"axis": "y"})
        for k, (side, (dx, dz)) in enumerate(DIRS.items()):
            y = h - k % 3
            t.set((x + dx, y, z + dz), "minecraft:dark_oak_log", {"axis": "x" if dx else "z"})
            fence(t, (x + 2 * dx, y, z + 2 * dz), "dark_oak")
            if k % 2:
                light(t, (x + 2 * dx, y - 1, z + 2 * dz), True, True)
    chapel(t, c - 4, 14, c + 4, 23, 1, "minecraft:deepslate_bricks", "minecraft:polished_blackstone_bricks", "minecraft:deepslate_tiles",
           "minecraft:polished_basalt", "minecraft:polished_blackstone", "minecraft:red_stained_glass_pane", h=6)
    put(t, (c, 1, 22), chest("mimod:chests/cursed_cemetery", "north"))
    t.set((c - 2, 1, 20), "minecraft:soul_lantern", {"hanging": "false", "waterlogged": "false"})
    t.set((c + 2, 1, 20), "minecraft:soul_lantern", {"hanging": "false", "waterlogged": "false"})
    put(t, (c - 3, 1, 18), spawner("minecraft:zombie"))
    put(t, (c + 3, 1, 18), spawner("mimod:grave_wraith"))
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
    S, H = 31, 27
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
    # por fuera: zócalo, pilastras, almenas, torres con aguja y cúpula de cristal sobre la sala del trono
    front = lambda x, z: z > S - 3 and abs(x - c) <= 3
    relief(t, 2, 2, S - 3, S - 3, 1, 9, "minecraft:dark_prismarine", "minecraft:prismarine_bricks", 5, front)
    battlement(t, 2, 2, S - 3, S - 3, 11, "minecraft:prismarine_bricks", skip=lambda x, z: False)
    for x in (3, S - 4):
        for z in (3, S - 4):
            hip(t, x - 2, z - 2, x + 1 if x < c else x + 2, z + 1 if z < c else z + 2, 16, "minecraft:dark_prismarine", over=0, steep=3, solid="minecraft:dark_prismarine",
                cap=(("minecraft:sea_lantern", None),))
    disc(t, c, c, 7.4, 11, "minecraft:dark_prismarine", 6)
    for y, r in ((12, 7), (13, 6.6), (14, 6), (15, 5), (16, 3.6), (17, 1.8)):
        for x in range(S):
            for z in range(S):
                d = math.hypot(x - c, z - c)
                a = (math.atan2(z - c, x - c) / math.pi * 4) % 1
                if r - 1.5 < d <= r + 0.3:
                    t.set((x, y, z), "minecraft:dark_prismarine" if min(a, 1 - a) * d < 0.7 else "minecraft:cyan_stained_glass")
                elif d <= r - 1.5:
                    t.set((x, y, z), W)
    disc(t, c, c, 5.9, 11, W)
    t.fill((c, 18, c), (c, 20, c), "minecraft:prismarine_wall", WALL_POST)
    t.set((c, 21, c), "minecraft:sea_lantern")
    for x in (c - 4, c + 4):  # portada
        t.fill((x, 1, S - 2), (x, 9, S - 2), "minecraft:dark_prismarine")
        t.set((x, 10, S - 2), "minecraft:sea_lantern")
    t.fill((c - 4, 8, S - 2), (c + 4, 9, S - 2), "minecraft:prismarine_bricks")
    for k in range(4):
        t.fill((c - 3 + k, 10 + k, S - 2), (c + 3 - k, 10 + k, S - 2), "minecraft:dark_prismarine")
    # puerta grande al sur
    for x in range(c - 2, c + 3):
        for y in range(2, 7):
            t.set((x, y, S - 3), W)
    # columnas interiores y alfombra de algas
    for x in (c - 8, c + 8):     # nave ancha: el leviatán mide 5 de grueso
        for z in range(7, S - 6, 5):
            for y in range(2, 11):
                t.set((x, y, z), "minecraft:prismarine" if y % 3 else "minecraft:sea_lantern")
    for z in range(6, S - 3):
        t.set((c, 1, z), "minecraft:dark_prismarine")
        if rng.random() < 0.5:
            t.set((c + (10 if rng.randrange(7) > 2 else -10), 2, z), "minecraft:sea_pickle", {"pickles": str(rng.randint(1, 4)), "waterlogged": "true"})
    columns(t, "minecraft:prismarine", "minecraft:prismarine_bricks")
    cornice(t, 3, 3, S - 4, S - 4, 10, "minecraft:dark_prismarine")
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
    flood(t)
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
    floor, wall, log, wood, _, wool = VILLAGE_STYLES[biome]
    planks = f"minecraft:{wood}_planks"
    W, D = (9, 9) if kind != "tavern" else (9, 11)
    t = Template((W, 12 if kind == "tavern" else 7, D))
    for x in range(W):
        for z in range(D):
            t.set((x, 0, z), floor if (x + z) % 4 else "minecraft:gravel" if biome != "snowy" else floor)
            for y in range(1, t.size[1]):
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
            lamp(t, x, 1, z, wood)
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
                    t.fill((x, 1, z), (x, 2 if z == D - 3 else 3, z), f"minecraft:{wood}_fence", FENCE)
            for x in range(x0, x0 + 3):  # toldo inclinado hacia la calle, con faldón
                for z in range(D - 4, D):
                    t.set((x, 3 if z < D - 2 else 4, z), f"minecraft:{wool if (x + i) % 2 else 'white'}_wool")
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
                    elif y == 4 and z % 4 == 2:
                        t.set((x, y, z), log, {"axis": "x"})
        for x in (0, W - 1):  # viga de carga, tejado a dos aguas y chimenea de piedra
            t.fill((x, 4, 1), (x, 4, D - 1), log, {"axis": "z"})
        gable(t, 0, 1, W - 1, D - 1, 5, planks, "minecraft:cobblestone", "z", wall, over=0, window="minecraft:glass_pane")
        chimney(t, W - 2, D - 2, 2, 11)
        door(t, (c, 1, 1), "north")
        t.set((c, 3, 1), wall)
        trapdoor(t, (c, 3, 0), "north", wood, False, True)
        t.set((2, 1, D - 3), "mimod:tavern_counter")
        for x in (1, 3):
            t.set((x, 1, D - 3), planks)
        for x, z in ((W - 3, 3), (W - 3, 6)):
            t.set((x, 1, z), f"minecraft:{wood}_fence", FENCE)
            t.set((x, 2, z), f"minecraft:{wood}_pressure_plate", {"powered": "false"})
            t.set((x - 1, 1, z), f"minecraft:{wood}_stairs", {"facing": "east", "half": "bottom", "shape": "straight", "waterlogged": "false"})
        for x in (1, 2, 3):
            t.set((x, 1, D - 2), "minecraft:barrel", {"facing": "up", "open": "false"})
        put(t, (1, 2, D - 2), chest("mimod:chests/village_tavern", "east"))
        t.set((W - 2, 1, D - 2), "minecraft:campfire", {"facing": "north", "lit": "true", "signal_fire": "false", "waterlogged": "false"})
        light(t, (c, 3, 6), True)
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
            if choice < 0.5 and not PARTIAL.search(t.blocks.get((x, y - 1, z), (AIR,))[0]):
                t.set((x, y, z), rng.choice(fans), {"waterlogged": "true"})
            elif choice < 0.8:
                for dy in range(rng.randint(1, 4)):
                    if y + dy < H:
                        t.set((x, y + dy, z), "minecraft:kelp_plant")
            else:
                t.set((x, y, z), "minecraft:sea_pickle", {"pickles": str(rng.randint(1, 4)), "waterlogged": "true"})
    t.save("coral_ruins")


def gladiator_arena():
    """Arena de gladiadores: coliseo con dos pisos de arcos, gradas, toldo a rayas, puertas monumentales, foso de arena despejado
    y el núcleo (5 oleadas, cofre de premio)."""
    S, H = 45, 17
    c = S // 2
    rng = random.Random(670)
    t = Template((S, H, S))
    stone = lambda: rng.choice(("minecraft:sandstone", "minecraft:sandstone", "minecraft:cut_sandstone", "minecraft:smooth_sandstone"))
    gate = lambda x, z: abs(x - c) <= 2
    for x in range(S):
        for z in range(S):
            dx, dz = x - c, z - c
            r = math.hypot(dx, dz)
            if r > 21.6:
                continue
            side = ("east" if dx > 0 else "west") if abs(dx) > abs(dz) else ("south" if dz > 0 else "north")
            turn = (math.atan2(dz, dx) / (2 * math.pi) * 32) % 1  # 32 arcos
            t.set((x, 0, z), rng.choice(("minecraft:sand", "minecraft:sand", "minecraft:sand", "minecraft:red_sand")) if r < 12 else "minecraft:smooth_sandstone")
            t.fill((x, 1, z), (x, H - 1, z), AIR)
            if 12 <= r < 13:  # podio
                t.set((x, 1, z), "minecraft:red_sandstone")
                t.set((x, 2, z), stone())
                t.set((x, 3, z), "minecraft:chiseled_sandstone" if (x + z) % 3 == 0 else "minecraft:cut_sandstone")
            elif 13 <= r < 18:  # gradas: asientos de escalón mirando al ruedo
                top = int(r - 13) + 3
                for y in range(1, top):
                    t.set((x, y, z), stone())
                stair(t, (x, top, z), "minecraft:smooth_sandstone" if int(r) % 2 else "minecraft:smooth_red_sandstone", side)
            elif 18 <= r < 19:  # galería alta
                t.fill((x, 1, z), (x, 7, z), "minecraft:sandstone")
            elif 19 <= r < 20:  # muro con arcos ciegos
                for y in range(1, 13):
                    t.set((x, y, z), stone())
                if 0.3 < turn < 0.7:
                    t.fill((x, 9, z), (x, 11, z), AIR)
            elif 20 <= r < 21:
                for y in range(1, 13):
                    arch = 0.25 < turn < 0.75 and (1 <= y <= 4 or 8 <= y <= 11)
                    t.set((x, y, z), AIR if arch else "minecraft:cut_sandstone" if not 0.25 < turn < 0.75 else stone())
                if (x + z) % 2 == 0:
                    t.set((x, 13, z), "minecraft:sandstone_wall", WALL_POST)
            if 20 <= r < 21.6:  # cornisas
                for y in (6, 12):
                    slab(t, (x, y, z), "minecraft:smooth_red_sandstone" if y == 6 else "minecraft:smooth_sandstone", True) if t.blocks[(x, y, z)][0] == AIR else None
                if r >= 21:
                    t.set((x, 0, z), "minecraft:smooth_red_sandstone")
            if 14.2 <= r < 19 and (math.atan2(dz, dx) / (2 * math.pi) * 24) % 2 < 1.6:  # toldo a rayas
                k = int((math.atan2(dz, dx) / (2 * math.pi) * 24) % 24)
                t.set((x, 12 + (r >= 16.5), z), "minecraft:red_wool" if k % 2 else "minecraft:white_wool")
    for i in range(16):  # mástiles del toldo
        a = (i + 0.5) * math.pi / 8
        x, z = c + round(math.cos(a) * 18), c + round(math.sin(a) * 18)
        if abs(x - c) > 4:
            t.fill((x, 8, z), (x, 12, z), "minecraft:stripped_spruce_log", {"axis": "y"})
    # puertas norte y sur: pasadizo abovedado con portada y rastrillo levantado
    for sign, side in ((-1, "north"), (1, "south")):
        for d in range(12, 23):
            z = c + sign * d
            for x in range(c - 3, c + 4):
                wall = abs(x - c) == 3
                for y in range(1, 7 if d > 12 else 5):
                    t.set((x, y, z), "minecraft:cut_sandstone" if wall or y >= 5 else AIR)
                t.set((x, 0, z), "minecraft:smooth_red_sandstone" if abs(x - c) == 1 else "minecraft:smooth_sandstone")
            for x, f in ((c - 2, "west"), (c + 2, "east")):
                stair(t, (x, 4, z), "minecraft:smooth_sandstone", f, True)
        z = c + sign * 22
        for x in (c - 4, c - 3, c + 3, c + 4):
            t.fill((x, 1, z), (x, 9, z), "minecraft:chiseled_sandstone" if abs(x - c) == 3 else "minecraft:cut_sandstone")
        t.fill((c - 4, 7, z), (c + 4, 9, z), "minecraft:cut_sandstone")
        t.fill((c - 2, 8, z), (c + 2, 8, z), "minecraft:gold_block")
        for i in range(5):
            t.fill((c - 4 + i, 10 + i, z), (c + 4 - i, 10 + i, z), "minecraft:smooth_red_sandstone")
        t.fill((c - 2, 4, c + sign * 13), (c + 2, 4, c + sign * 13), "minecraft:iron_bars", FENCE)
        for x in (c - 3, c + 3):
            light(t, (x, 5, c + sign * 12))
        light(t, (c, 4, c + sign * 17), True)
    # subida del ruedo a las gradas, palco con el cofre y trofeos fuera de la zona de pelea
    for i in range(3):
        for z in (c - 1, c, c + 1):
            t.fill((c + 11 + i, 1, z), (c + 11 + i, 6, z), AIR)
            t.fill((c + 11 + i, 1, z), (c + 11 + i, 1 + i, z), "minecraft:cut_sandstone")
            stair(t, (c + 11 + i, 1 + i, z), "minecraft:smooth_sandstone", "east")
    t.fill((c - 18, 7, c - 3), (c - 15, 7, c + 3), "minecraft:smooth_red_sandstone")
    t.fill((c - 18, 8, c - 3), (c - 15, 11, c + 3), AIR)
    for z in (c - 3, c + 3):
        t.fill((c - 15, 1, z), (c - 15, 11, z), "minecraft:cut_sandstone")
        light(t, (c - 16, 8, z))
    t.fill((c - 15, 1, c - 2), (c - 15, 6, c + 2), "minecraft:sandstone")
    for z in (c - 1, c, c + 1):
        stair(t, (c - 17, 8, z), "minecraft:red_sandstone", "west")
    t.fill((c - 18, 12, c - 3), (c - 14, 12, c + 3), "minecraft:red_wool")
    for z in (c - 2, c - 1, c, c + 1, c + 2):
        t.set((c - 15, 8, z), "minecraft:sandstone_wall", WALL_POST)
    put(t, (c - 17, 8, c + 2), chest("mimod:chests/gladiator_arena_stands", "east"))
    for x, z in ((c - 8, c - 8), (c + 8, c - 8), (c - 8, c + 8), (c + 8, c + 8)):
        t.set((x, 1, z), "minecraft:chiseled_sandstone")
        t.set((x, 2, z), "minecraft:campfire", st(facing="north", lit=True, signal_fire=False, waterlogged=False))
    t.set((c, 1, c), "mimod:arena_core")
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


def stall(t, x, z, side, colors, wood="oak", goods=("minecraft:barrel", "minecraft:hay_block", "minecraft:barrel")):
    """Puesto de mercado de 3×3 con toldo a rayas; `side` = lado del mostrador."""
    dx, dz = DIRS[side]
    ax, az = abs(dz), abs(dx)
    for i in (-1, 1):
        for j, h in ((-1, 3), (1, 2)):
            t.fill((x + ax * i + dx * j, 1, z + az * i + dz * j), (x + ax * i + dx * j, h, z + az * i + dz * j), f"minecraft:{wood}_fence", FENCE)
    for i in range(-1, 2):
        for j in range(-1, 3):
            t.set((x + ax * i + dx * j, 4 if j < 1 else 3, z + az * i + dz * j), f"minecraft:{colors[i % 2]}_wool")
        block = goods[i + 1]
        t.set((x + ax * i + dx, 1, z + az * i + dz), block, {"facing": "up", "open": "false"} if block == "minecraft:barrel" else {"axis": "y"} if "hay" in block else None)
    light(t, (x, 3, z), True)


def inn():
    """Posada: dos pisos de entramado con porche, chimenea y cuadra; barra con posadero, mesas, camas arriba y cofre."""
    rng = random.Random(1410)
    t = Template((23, 17, 17))
    t.fill((0, 0, 0), (22, 0, 16), "minecraft:grass_block")
    clear(t)
    # porche (la casa lo recorta después)
    gable(t, 7, 2, 11, 5, 4, "minecraft:spruce_planks", "minecraft:dark_oak_planks", "z", "minecraft:white_terracotta")
    t.fill((7, 0, 2), (11, 0, 4), "minecraft:spruce_planks")
    for x in (7, 11):
        t.fill((x, 1, 2), (x, 3, 2), "minecraft:stripped_spruce_log", {"axis": "y"})
        fence(t, (x, 1, 3), "spruce")
    building(t, 3, 5, 13, 9, floors=2, door_at=(9, 5), door_facing="south", beam="minecraft:stripped_spruce_log")
    t.set((9, 4, 1), "minecraft:stripped_spruce_log", {"axis": "z"})
    light(t, (9, 3, 1), True)
    t.fill((9, 0, 0), (9, 0, 1), "minecraft:dirt_path")
    # barra y posadero
    for x in range(5, 10):
        t.set((x, 1, 10), "minecraft:barrel", {"facing": "up", "open": "false"})
    put(t, (4, 1, 10), chest("mimod:chests/inn", "east"))
    t.set((9, 2, 10), "minecraft:brewing_stand", {"has_bottle_0": "true", "has_bottle_1": "false", "has_bottle_2": "false"})
    for x in range(6, 12, 2):
        t.set((x, 1, 12), "minecraft:barrel", {"facing": "north", "open": "false"})
        t.set((x, 2, 12), "minecraft:barrel", {"facing": "north", "open": "false"})
    villager(t, (7, 1, 11), "minecraft:butcher")
    for x, z in ((5, 7), (12, 7), (12, 10)):
        fence(t, (x, 1, z))
        t.set((x, 2, z), "minecraft:brown_carpet")
        for side in ("west", "east"):
            stair(t, (x + DIRS[side][0], 1, z), "minecraft:spruce_planks", side)
    t.set((14, 1, 12), "minecraft:campfire", {"facing": "west", "lit": "true", "signal_fire": "false", "waterlogged": "false"})
    # dormitorios
    for x in (6, 9, 12):
        bed(t, (x, 5, 7), "north", "blue")
        t.set((x + 1, 5, 6), "minecraft:barrel", {"facing": "up", "open": "false"})
    for x in range(4, 15):
        t.set((x, 5, 10), "minecraft:red_carpet")
    t.set((14, 5, 12), "minecraft:crafting_table")
    t.set((13, 1, 3), "mimod:bounty_board", {"facing": "north"})
    # cuadra adosada
    for z in range(6, 13):
        for x in range(17, 21):
            t.set((x, 0, z), "minecraft:coarse_dirt")
        for x, y in ((16, 5), (17, 5), (18, 4), (19, 4), (20, 3), (21, 3)):
            slab(t, (x, y, z), "minecraft:dark_oak_planks", x % 2 == 0)
    for z in (6, 9, 12):
        t.fill((20, 1, z), (20, 2 if z == 9 else 2, z), "minecraft:spruce_log", {"axis": "y"})
    for x in range(17, 20):
        for z in (6, 12):
            fence(t, (x, 1, z), "spruce")
    t.set((20, 1, 10), "minecraft:spruce_fence_gate", {"facing": "east", "in_wall": "false", "open": "false", "powered": "false"})
    fence(t, (20, 1, 11), "spruce")
    for z in (7, 8):
        fence(t, (20, 1, z), "spruce")
    t.set((17, 1, 7), "minecraft:hay_block", {"axis": "y"})
    t.set((17, 1, 11), "minecraft:water_cauldron", {"level": "3"})
    t.entity((18, 1, 9), "minecraft:horse")
    for x, z in ((2, 2), (16, 2)):
        lamp(t, x, 1, z)
    garden(t, rng)
    t.save("inn")


def campsite():
    """Campamento: dos tiendas de lona, hoguera con asador, leña apilada, faroles y un cofre."""
    rng = random.Random(1411)
    t = Template((17, 6, 15))
    t.fill((0, 0, 0), (16, 0, 14), "minecraft:grass_block")
    clear(t)
    for x0, colors in ((2, ("red", "white")), (10, ("green", "white"))):
        tent(t, x0, 1, 5, [f"minecraft:{k}_wool" for k in colors])
        bed(t, (x0 + 2, 1, 2), "north", "brown")
    disc(t, 8, 9, 3.4, 0, lambda x, z: rng.choice(("minecraft:coarse_dirt", "minecraft:dirt_path", "minecraft:gravel")))
    t.set((8, 1, 9), "minecraft:campfire", {"facing": "north", "lit": "true", "signal_fire": "false", "waterlogged": "false"})
    for x in (7, 9):
        fence(t, (x, 1, 9))
        fence(t, (x, 2, 9))
    fence(t, (8, 2, 9))
    for x, z, axis in ((5, 9, "z"), (11, 9, "z"), (8, 12, "x")):
        t.set((x, 1, z), "minecraft:stripped_oak_log", {"axis": axis})
    for x, y in ((13, 1), (14, 1), (15, 1), (14, 2)):
        t.set((x, y, 12), "minecraft:oak_log", {"axis": "z"})
    put(t, (13, 1, 10), chest("mimod:chests/campsite", "west"))
    t.set((2, 1, 11), "minecraft:barrel", {"facing": "up", "open": "false"})
    t.set((3, 1, 12), "minecraft:crafting_table")
    lamp(t, 8, 1, 4, "oak", h=1)
    garden(t, rng, 0.3)
    t.save("campsite")


def farmstead():
    """Granja: casa de entramado, granero de tablas con el heno, huerto cercado con espantapájaros y corral con vacas y granjero."""
    rng = random.Random(1412)
    t = Template((25, 13, 21))
    t.fill((0, 0, 0), (24, 0, 20), "minecraft:grass_block")
    clear(t)
    building(t, 2, 2, 9, 7, door_at=(6, 8), door_facing="north", beam="minecraft:oak_log")
    bed(t, (3, 1, 3), "north", "yellow")
    t.set((9, 1, 3), "minecraft:crafting_table")
    t.set((9, 1, 4), "minecraft:furnace", {"facing": "west", "lit": "false"})
    t.set((3, 1, 7), "minecraft:composter", {"level": "3"})
    put(t, (9, 1, 7), chest("mimod:chests/farmstead", "west"))
    villager(t, (6, 1, 5), "minecraft:farmer")
    # granero abierto, con altillo de heno
    t.fill((14, 0, 2), (22, 0, 9), "minecraft:coarse_dirt")
    for x, z, side in border(14, 2, 22, 9):
        post = (x in (14, 18, 22)) if side in ("north", "south") else z in (2, 5, 9)
        t.set((x, 1, z), "minecraft:cobblestone")
        t.fill((x, 2, z), (x, 4, z), "minecraft:stripped_oak_log" if post else "minecraft:oak_planks", {"axis": "y"} if post else None)
    gable(t, 14, 2, 22, 9, 5, "minecraft:dark_oak_planks", "minecraft:spruce_planks", "x", "minecraft:oak_planks")
    t.fill((17, 1, 9), (19, 3, 9), AIR)
    t.fill((16, 4, 9), (20, 4, 9), "minecraft:stripped_oak_log", {"axis": "x"})
    for x, side in ((16, "south"), (20, "south")):  # hojas del portón abiertas
        for y in (1, 2, 3):
            trapdoor(t, (x, y, 10), side)
    t.fill((15, 4, 3), (21, 4, 4), "minecraft:oak_slab", {"type": "top", "waterlogged": "false"})
    for x, y, z in ((15, 1, 3), (16, 1, 3), (15, 2, 3), (21, 1, 3), (21, 1, 4), (16, 5, 3), (17, 5, 3), (20, 5, 3)):
        t.set((x, y, z), "minecraft:hay_block", {"axis": "y" if y == 1 else "x"})
    t.fill((18, 5, 5), (18, 5, 7), "minecraft:oak_log", {"axis": "z"})
    t.fill((18, 5, 2), (18, 6, 2), "minecraft:oak_log", {"axis": "y"})
    light(t, (18, 4, 6), True)
    t.set((21, 1, 7), "minecraft:barrel", {"facing": "up", "open": "false"})
    # huerto cercado con canal de agua y espantapájaros
    crops = ("minecraft:wheat", "minecraft:carrots", "minecraft:potatoes", "minecraft:beetroots")
    for x, z, _ in border(1, 11, 11, 19):
        fence(t, (x, 1, z))
    t.set((6, 1, 11), "minecraft:oak_fence_gate", {"facing": "north", "in_wall": "false", "open": "false", "powered": "false"})
    for x in range(2, 11):
        for z in range(12, 19):
            if z == 15:
                t.set((x, 0, z), "minecraft:water", {"level": "0"})
                continue
            t.set((x, 0, z), "minecraft:farmland", {"moisture": "7"})
            crop = crops[(z - 12) // 2 % 4]
            t.set((x, 1, z), crop, {"age": str(rng.randrange(3, 8) if crop != "minecraft:beetroots" else rng.randrange(1, 4))})
    slab(t, (6, 0, 15), "minecraft:oak_planks", True)
    t.set((6, 0, 17), "minecraft:coarse_dirt")
    fence(t, (6, 1, 17))
    t.set((6, 2, 17), "minecraft:hay_block", {"axis": "y"})
    for x in (5, 7):
        fence(t, (x, 2, 17))
    t.set((6, 3, 17), "minecraft:carved_pumpkin", {"facing": "north"})
    # corral
    for x, z, _ in border(14, 12, 23, 19):
        fence(t, (x, 1, z))
    t.set((18, 1, 12), "minecraft:oak_fence_gate", {"facing": "north", "in_wall": "false", "open": "false", "powered": "false"})
    t.set((15, 1, 18), "minecraft:hay_block", {"axis": "y"})
    t.set((22, 1, 18), "minecraft:water_cauldron", {"level": "3"})
    for pos, kind in (((17, 1, 15), "cow"), ((20, 1, 16), "cow"), ((18, 1, 17), "sheep")):
        t.entity(pos, "minecraft:" + kind)
    for z in range(9, 21):
        t.set((12, 0, z), "minecraft:dirt_path")
    for x in range(6, 19):
        t.set((x, 0, 10), "minecraft:dirt_path")
    t.set((6, 0, 9), "minecraft:dirt_path")
    for x, z in ((12, 8), (13, 20)):
        lamp(t, x, 1, z, "oak")
    garden(t, rng)
    t.save("farmstead")


def watchtower():
    """Atalaya: torre de piedra en talud con saeteras y, arriba, mirador de madera volado con campana, tejado y cofre."""
    t = Template((11, 24, 11))
    c = 5
    t.fill((1, 0, 1), (9, 0, 9), "minecraft:cobblestone")
    for y in range(1, 14):
        for x in range(3, 8):
            for z in range(3, 8):
                wall = x in (3, 7) or z in (3, 7)
                t.set((x, y, z), ("minecraft:cobblestone" if y < 4 else "minecraft:stone_bricks") if wall else AIR)
        t.set((c, y, 6), "minecraft:ladder", st(facing="north", waterlogged=False))
    relief(t, 3, 3, 7, 7, 1, 5, "minecraft:cobblestone", "minecraft:cobblestone", 9, lambda x, z: x == c and z < 3, "minecraft:stone_bricks")
    for y in (6, 10):
        for x, z, side in ((c, 3, "north"), (3, c, "west"), (7, c, "east")):
            window(t, x, y, z, side, 2, "minecraft:iron_bars", "minecraft:stone_bricks")
        light(t, (4, y - 1, 4)) if y == 6 else None
    for y in (5, 9):
        for x, z in ((4, 4), (6, 4)):
            slab(t, (x, y - 1, z), "minecraft:spruce_planks", True)
    light(t, (6, 9, 4))
    door(t, (c, 1, 3), "south")
    t.set((c, 3, 2), "minecraft:stone_brick_slab", {"type": "top", "waterlogged": "false"})
    # mirador
    for x, z, side in border(2, 2, 8, 8):
        stair(t, (x, 13, z), "minecraft:spruce_planks", OPPOSITE[side], True)
    t.fill((1, 14, 1), (9, 14, 9), "minecraft:spruce_planks")
    t.set((c, 14, 6), "minecraft:ladder", st(facing="north", waterlogged=False))
    t.fill((2, 15, 2), (8, 18, 8), AIR)
    for x, z, side in border(1, 1, 9, 9):
        if x in (1, 9) and z in (1, 9):
            t.fill((x, 13, z), (x, 18, z), "minecraft:stripped_spruce_log", {"axis": "y"})
        else:
            t.set((x, 14, z), "minecraft:stripped_spruce_log", {"axis": "x" if side in ("north", "south") else "z"})
            t.set((x, 15, z), "minecraft:spruce_planks" if (x + z) % 4 else "minecraft:stone_bricks")
            t.set((x, 18, z), "minecraft:stripped_spruce_log", {"axis": "x" if side in ("north", "south") else "z"})
            if (x if side in ("north", "south") else z) == c:
                t.fill((x, 15, z), (x, 17, z), "minecraft:stripped_spruce_log", {"axis": "y"})
    t.fill((2, 18, c), (8, 18, c), "minecraft:stripped_spruce_log", {"axis": "x"})
    hip(t, 1, 1, 9, 9, 19, "minecraft:dark_oak_planks", cap=(("minecraft:spruce_fence", FENCE),))
    light(t, (3, 17, c), True)
    light(t, (7, 17, c), True)
    put(t, (2, 15, 2), chest("mimod:chests/watchtower", "south"))
    t.set((8, 15, 8), "minecraft:bell", {"attachment": "floor", "facing": "north", "powered": "false"})
    t.set((2, 15, 8), "minecraft:barrel", {"facing": "up", "open": "false"})
    banner(t, (c, 12, 2), "north")
    t.save("watchtower")


def chapel(t, x0, z0, x1, z1, y, wall, trim, roof, column, floor, glass="minecraft:purple_stained_glass_pane", soul=True, h=5):
    """Panteón con pórtico al norte: columnas en z0, sala desde z0+2, frontón y tejado de piedra a dos aguas."""
    c = (x0 + x1) // 2
    t.fill((x0, y - 1, z0), (x1, y - 1, z1), floor)
    t.fill((x0, y, z0), (x1, y + h - 1, z1), AIR)
    for x, z, side in border(x0, z0 + 2, x1, z1):
        t.set((x, y, z), trim)
        t.fill((x, y + 1, z), (x, y + h - 1, z), trim if x in (x0, x1) and z in (z0 + 2, z1) else wall)
    for x in {x0, x0 + 2, x1 - 2, x1} if x1 - x0 >= 8 else {x0, x1}:
        t.fill((x, y, z0), (x, y + h - 1, z0), column, {"axis": "y"})
    t.fill((x0, y + h, z0), (x1, y + h, z1), trim)
    t.fill((x0 + 1, y + h, z0 + 3), (x1 - 1, y + h, z1 - 1), AIR)
    gable(t, x0, z0, x1, z1, y + h + 1, roof, trim, "z", wall)
    t.fill((c - 1, y, z0 + 2), (c + 1, y + 2, z0 + 2), AIR)
    t.set((c, y + 3, z0 + 2), AIR)
    for x, f in ((c - 1, "west"), (c + 1, "east")):
        stair(t, (x, y + 3, z0 + 2), trim, f, True)
    for z in range(z0 + 5, z1 - 1, 4):
        for x, side in ((x0, "west"), (x1, "east")):
            window(t, x, y + 1, z, side, 3, glass)
    t.set((c, y + h + 2, z0), glass.replace("_pane", ""))
    t.fill((x0 + 1, y + h, z1 - 3), (x1 - 1, y + h, z1 - 3), trim)
    hang(t, (c, y + h - 1, z1 - 3), 1, soul)
    light(t, (c, y + h - 1, z0 + 1), True, soul) if t.blocks[(c, y + h, z0 + 1)][0] != AIR else None


def mausoleum():
    """Mausoleo: panteón con pórtico y, bajo el suelo, la cripta con ataúdes, cofre y generadores de no-muertos."""
    rng = random.Random(1415)
    t = Template((15, 21, 17))
    c = 7
    t.fill((0, 0, 0), (14, 5, 16), "minecraft:stone")
    t.fill((0, 6, 0), (14, 6, 16), "minecraft:grass_block")
    clear(t, 7)
    chapel(t, 3, 3, 11, 14, 7, "minecraft:stone_bricks", "minecraft:polished_andesite", "minecraft:deepslate_tiles", "minecraft:quartz_pillar",
           "minecraft:polished_andesite")
    for x in range(c - 1, c + 2):
        t.set((x, 6, 1), "minecraft:gravel")
        t.set((x, 6, 0), "minecraft:gravel")
        stair(t, (x, 6, 2), "minecraft:polished_andesite", "south")
    # cripta
    t.fill((2, 0, 4), (12, 5, 14), "minecraft:deepslate_bricks")
    t.fill((3, 1, 5), (11, 4, 13), AIR)
    t.fill((3, 5, 5), (11, 5, 13), "minecraft:deepslate_tiles")
    cornice(t, 3, 5, 11, 13, 4, "minecraft:deepslate_tiles")
    for i in range(6):
        stair(t, (c, 6 - i, 7 + i), "minecraft:stone_bricks", "north")
        t.fill((c, 7 - i, 7 + i), (c, 10 - i if i < 3 else 6 - i + 3, 7 + i), AIR)
        for j in range(1, 6 - i):
            t.set((c, j, 7 + i), "minecraft:deepslate_bricks")
    for x in (4, 10):
        for z in (6, 9, 12):
            for dz in (0, 1):
                trapdoor(t, (x, 1, z + dz if z < 12 else z - 1 + dz), "north", opened=False, top=True)
            t.set((x, 1, z), "minecraft:polished_deepslate")
        t.fill((x + (1 if x < c else -1), 1, 10), (x + (1 if x < c else -1), 4, 10), "minecraft:polished_deepslate")
    t.set((4, 2, 6), "minecraft:candle", st(candles=3, lit=True, waterlogged=False))
    t.set((10, 2, 9), "minecraft:skeleton_skull", {"rotation": "8"})
    put(t, (c, 1, 6), chest("mimod:chests/mausoleum", "south"))
    light(t, (3, 1, 13), soul=True)
    light(t, (11, 1, 5), soul=True)
    put(t, (3, 1, 8), spawner("minecraft:skeleton"))
    put(t, (11, 1, 8), spawner("mimod:grave_wraith"))
    t.entity((9, 1, 6), "mimod:mimic")
    for x, z in ((1, 2), (13, 2), (1, 9), (13, 9)):
        t.set((x, 7, z), "minecraft:stone_brick_wall", WALL_POST)
        light(t, (x, 8, z), soul=True)
    garden(t, rng, 0.2, 7, ("short_grass", "fern", "wither_rose", "azure_bluet"))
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
    t.fill((2, 3, 3), (3, 3, 3), "minecraft:brown_carpet")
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
    """Pirámide de las badlands: talud escalonado de terracota con franjas, templete en la cima, portada con obeliscos, trampa de TNT,
    cámara con columnas y el tesoro al fondo."""
    S = 27
    t = Template((S, 19, S))
    rng = random.Random(3131)
    c = S // 2
    t.fill((0, 0, 0), (S - 1, 0, S - 1), "minecraft:red_sandstone")
    clear(t)
    bands = ("minecraft:orange_terracotta", "minecraft:terracotta", "minecraft:red_terracotta", "minecraft:yellow_terracotta")
    for y in range(1, 11):
        a, b = 1 + y, S - 2 - y
        t.fill((a, y, a), (b, y, b), bands[(y // 2) % 4])
        for x, z, side in border(a, a, b, b):
            corner = x in (a, b) and z in (a, b)
            if corner or y % 5 == 0:
                t.set((x, y, z), "minecraft:cut_red_sandstone")
            elif (x + z) % 7 == 0:
                stair(t, (x, y, z), "minecraft:smooth_red_sandstone", OPPOSITE[side])
    # escalinata frontal a la cima y templete
    for y in range(6, 11):
        for x in range(c - 1, c + 2):
            stair(t, (x, y, y), "minecraft:smooth_red_sandstone", "south")
            t.set((x, y - 1, y + 1), "minecraft:cut_red_sandstone")
    t.fill((c - 2, 11, c - 2), (c + 2, 15, c + 2), AIR)
    for x, z in ((c - 1, c - 1), (c + 1, c - 1), (c - 1, c + 1), (c + 1, c + 1)):
        t.fill((x, 11, z), (x, 13, z), "minecraft:chiseled_red_sandstone")
    hip(t, c - 1, c - 1, c + 1, c + 1, 14, "minecraft:smooth_red_sandstone", over=0, solid="minecraft:gold_block", cap=(("minecraft:gold_block", None),))
    light(t, (c, 11, c))
    # cámara y pasillo
    t.fill((7, 1, 7), (S - 8, 5, S - 8), AIR)
    t.fill((c - 1, 1, 0), (c + 1, 3, 7), AIR)
    t.fill((7, 0, 7), (S - 8, 0, S - 8), "minecraft:cut_red_sandstone")
    for x in range(7, S - 7):
        for z in range(7, S - 7):
            if (x + z) % 2 == 0:
                t.set((x, 0, z), "minecraft:smooth_red_sandstone")
    cornice(t, 7, 7, S - 8, S - 8, 5, "minecraft:smooth_red_sandstone")
    for x, z in ((9, 9), (S - 10, 9), (9, S - 10), (S - 10, S - 10)):
        t.fill((x, 1, z), (x, 5, z), "minecraft:chiseled_red_sandstone")
        light(t, (x + (1 if x < c else -1), 5, z), True)
    columns(t, "minecraft:chiseled_red_sandstone", "minecraft:smooth_red_sandstone")
    # portada: jambas, dintel y dos obeliscos
    for x in (c - 2, c + 2):
        t.fill((x, 1, 1), (x, 5, 3), "minecraft:cut_red_sandstone")
        light(t, (x, 6, 1))
    t.fill((c - 2, 4, 1), (c + 2, 5, 3), "minecraft:cut_red_sandstone")
    t.set((c, 5, 0), "minecraft:chiseled_red_sandstone")
    t.fill((c - 1, 4, 0), (c + 1, 4, 0), "minecraft:chiseled_red_sandstone")
    for x in (c - 6, c + 6):
        t.fill((x - 1, 0, 0), (x + 1, 0, 2), "minecraft:smooth_red_sandstone")
        t.fill((x, 1, 1), (x, 7, 1), "minecraft:chiseled_red_sandstone")
        for side, (dx, dz) in DIRS.items():
            stair(t, (x + dx, 1, 1 + dz), "minecraft:smooth_red_sandstone", OPPOSITE[side])
        t.set((x, 8, 1), "minecraft:gold_block")
    # tesoro, trampa y guardianes
    t.fill((c - 1, 0, c - 1), (c + 1, 0, c + 1), "minecraft:gold_block")
    t.fill((c - 2, 1, S - 9), (c + 2, 1, S - 8), "minecraft:cut_red_sandstone")
    for x in range(c - 2, c + 3):
        stair(t, (x, 1, S - 10), "minecraft:smooth_red_sandstone", "south")
    put(t, (c, 2, S - 9), chest("mimod:chests/badlands_pyramid", "north"))
    t.set((c, 1, c), "minecraft:stone_pressure_plate", {"powered": "false"})
    t.set((c, 0, c), "minecraft:tnt", {"unstable": "false"})
    put(t, (8, 1, S - 9), spawner("minecraft:husk"))
    t.entity((S - 9, 1, S - 9), "mimod:mimic")
    speckle(t, rng, 0.15)
    t.save("badlands_pyramid")


def end_shipwreck():
    """Barco del End estrellado: casco de purpur partido, mástil quebrado con vela, cabeza de dragón en la proa y cofre en la bodega."""
    W, L, c = 13, 27, 6
    rng = random.Random(909)
    t = Template((W, 17, L))
    pur, pillar = "minecraft:purpur_block", "minecraft:purpur_pillar"
    disc(t, c, 13, 13, 0, lambda x, z: "minecraft:end_stone")
    for x in range(W):
        for z in range(L):
            t.set((x, 0, z), "minecraft:end_stone")
            t.fill((x, 1, z), (x, 16, z), AIR)
    for z in range(2, 24):  # la proa se levanta y el casco se abre hacia el centro
        lift = max(0, (8 - z) // 3)
        half = min(4, 1 + (z - 2)) if z < 6 else 4 if z < 21 else 3
        broken = 11 <= z <= 13
        for y in range(1, 6):
            w = half - (y == 1)
            for x in range(c - w, c + w + 1):
                shell = abs(x - c) == w or y == 1 or z in (2, 23)
                if not shell:
                    if y == 5 and not (broken and rng.random() < 0.7):
                        t.set((x, y + lift, z), "minecraft:end_stone_bricks")
                    continue
                if broken and rng.random() < 0.55 and x > c:
                    continue
                t.set((x, y + lift, z), pillar if y == 3 else pur, {"axis": "z"} if y == 3 else None)
            if y == 5 and z > 3:
                for x in (c - w, c + w):
                    if not broken or x < c:
                        slab(t, (x, 6 + lift, z), pur)
        for y in range(1, 1 + lift):
            t.fill((c - 1, y, z), (c + 1, y, z), "minecraft:end_stone")
    # popa: camarote pequeño
    for x, z, side in border(c - 3, 18, c + 3, 23):
        t.fill((x, 6, z), (x, 8, z), pillar if x in (c - 3, c + 3) and z in (18, 23) else pur, {"axis": "y"} if x in (c - 3, c + 3) and z in (18, 23) else None)
        if (x, z) in ((c - 1, 23), (c + 1, 23), (c - 3, 21), (c + 3, 21)):
            window(t, x, 7, z, side, 1, "minecraft:magenta_stained_glass")
    t.fill((c - 2, 6, 19), (c + 2, 8, 22), AIR)
    t.fill((c, 6, 18), (c, 7, 18), AIR)
    hip(t, c - 3, 18, c + 3, 23, 9, pur, over=0, solid=pur)
    t.set((c - 2, 6, 22), "minecraft:ender_chest", {"facing": "north", "waterlogged": "false"})
    t.set((c + 2, 6, 22), "minecraft:brewing_stand", {"has_bottle_0": "false", "has_bottle_1": "false", "has_bottle_2": "false"})
    # mástil quebrado: el pie sigue en su sitio y la verga con la vela cae a un lado
    t.fill((c, 1, 9), (c, 11, 9), pillar, {"axis": "y"})
    t.fill((c - 4, 11, 8), (c + 4, 11, 8), pillar, {"axis": "x"})
    for y in range(7, 11):
        for x in range(c - 3, c + 4):
            if rng.random() < 0.82:
                t.set((x, y, 7 if 7 < y < 10 else 8), "minecraft:magenta_wool" if (x + c) % 3 else "minecraft:purple_wool")
    for y in (12, 13):
        t.set((c, y, 9), "minecraft:end_rod", {"facing": "up"})
    t.set((c, 5 + 2 + 1, 1), "minecraft:dragon_wall_head", {"facing": "north", "powered": "false"})
    t.set((c, 8, 2), pur)
    for y in range(2, 6):
        t.set((c, y, 15), "minecraft:ladder", st(facing="north", waterlogged=False))
        t.set((c, y, 16), pillar, {"axis": "y"})
    for x, z in ((c - 3, 8), (c + 3, 16)):
        t.set((x, 4, z), "minecraft:end_rod", {"facing": "east" if x < c else "west"})
    put(t, (c, 2, 21), chest("mimod:chests/end_shipwreck", "north"))
    t.entity((c + 1, 2, 19), "minecraft:shulker")
    for _ in range(10):  # restos por la arena
        x, z = rng.randrange(W), rng.randrange(L)
        if t.blocks[(x, 1, z)][0] == AIR:
            t.set((x, 1, z), rng.choice((pur, "minecraft:purpur_slab", "minecraft:end_stone")), None)
    t.save("end_shipwreck")


EXPLORIFY = ("inn", "campsite", "farmstead", "watchtower", "mausoleum", "supply_cache", "guidepost", "badlands_pyramid", "end_shipwreck")


# ------------------------------------------------------------------------------------------- Nether (ideas de Formations)
def basalt_hut():
    """Choza de basalto: columnas en las esquinas, tejado puntiagudo de piedra negra, cama de paja, chimenea, cofre y farol de almas."""
    t = Template((13, 13, 13))
    c = 6
    t.fill((1, 0, 1), (11, 0, 11), "minecraft:basalt", {"axis": "y"})
    t.fill((1, 1, 1), (11, 8, 11), AIR)
    t.fill((3, 0, 3), (9, 0, 9), "minecraft:smooth_basalt")
    for x, z, side in border(2, 2, 10, 10):
        post = x in (2, c, 10) and z in (2, c, 10) and (x, z) != (c, 2)
        t.fill((x, 1, z), (x, 4, z), "minecraft:polished_basalt" if post else "minecraft:blackstone", {"axis": "y"} if post else None)
        t.set((x, 1, z), "minecraft:polished_blackstone")
    relief(t, 2, 2, 10, 10, 1, 4, "minecraft:polished_blackstone", "minecraft:polished_basalt", 9, lambda x, z: x == c and z < 2)
    for x, z, side in ((4, 2, "north"), (8, 2, "north"), (2, 4, "west"), (10, 8, "east"), (4, 10, "south")):
        window(t, x, 2, z, side, 2, "minecraft:iron_bars")
    t.fill((c, 1, 2), (c, 2, 2), AIR)
    hip(t, 2, 2, 10, 10, 5, "minecraft:polished_blackstone_bricks", cap=(("minecraft:gilded_blackstone", None),))
    t.fill((3, 5, c), (9, 5, c), "minecraft:polished_basalt", {"axis": "x"})
    light(t, (c, 4, c), True, True)
    t.fill((3, 1, 8), (3, 1, 9), "minecraft:hay_block", {"axis": "z"})
    put(t, (9, 1, 9), chest("mimod:chests/basalt_hut", "west"))
    t.set((9, 1, 3), "minecraft:smithing_table")
    t.set((9, 1, 4), "minecraft:blast_furnace", {"facing": "west", "lit": "true"})
    lamp(t, 4, 1, 1, "crimson", True, 1)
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
    put(t, (3, 1, 9), spawner("minecraft:blaze"))
    t.save("blackstone_ruin")


def nether_camp():
    """Campamento del Nether: tiendas de lana sobre micelio, hoguera de almas, barriles y cofre."""
    t = Template((15, 6, 13))
    rng = random.Random(2697)
    t.fill((0, 0, 0), (14, 0, 12), "minecraft:soul_soil")
    clear(t)
    disc(t, 7, 7, 4.4, 0, lambda x, z: rng.choice(("minecraft:netherrack", "minecraft:blackstone", "minecraft:soul_soil")))
    for x0, colors, seat in ((1, ("cyan", "black"), "crimson"), (9, ("red", "black"), "warped")):
        tent(t, x0, 0, 5, [f"minecraft:{k}_wool" for k in colors], pole=seat)
        t.set((x0 + 2, 1, 1), "minecraft:hay_block", {"axis": "z"})
        t.set((x0 + 2, 1, 2), "minecraft:hay_block", {"axis": "z"})
    t.set((7, 1, 7), "minecraft:soul_campfire", {"facing": "north", "lit": "true", "signal_fire": "false", "waterlogged": "false"})
    for x, z, axis in ((4, 7, "z"), (10, 7, "z"), (7, 10, "x")):
        t.set((x, 1, z), "minecraft:crimson_stem", {"axis": axis})
    put(t, (7, 1, 2), chest("mimod:chests/nether_camp", "south"))
    for x, z in ((12, 10), (13, 10), (12, 11)):
        t.set((x, 1, z), "minecraft:barrel", {"facing": "up", "open": "false"})
    for x, z in ((2, 10), (7, 0)):
        lamp(t, x, 1, z, "crimson", True, 1)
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
    res.w("worldgen/processor_list/weathering.json", {"processors": [{"processor_type": "minecraft:rule", "rules": [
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
    res.w(f"worldgen/template_pool/{name}/start.json", {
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
    res.w(f"worldgen/structure/{name}.json", structure)
    res.w(f"worldgen/structure_set/{name}.json", {
        "structures": [{"structure": f"mimod:{name}", "weight": 1}],
        "placement": placement(spacing, separation, salt, frequency,
                               height is None and biomes is not VOID_BIOMES if avoid_villages is None else avoid_villages)})
    res.w(f"tags/worldgen/biome/has_structure/{name}.json", {"replace": False, "values": biomes})


# ------------------------------------------------------------------------------------------- botín de los cofres nuevos
VALUABLE = ("diamond", "emerald", "netherite", "totem", "golden_apple", "elytra", "umbrite", "draconite", "resonite", "jade", "opal",
            "garnet", "refining_crystal", "heart_of_the_sea", "_block", "cyclops", "_sword", "_chestplate", "_axe", "trident", "template",
            "experience_bottle", "echo_shard", "nether_star", "backpack", "wind_totem", "dragon")


def valuable(entry):
    """Diamantes, gemas, tótems, manzanas de oro, bloques, equipo y todo lo encantado."""
    return len(entry) > 4 and bool(entry[4]) or any(word in entry[0] for word in VALUABLE)


def loot(name, rolls, entries):
    """entries: (objeto, peso, mín, máx[, encantar]). Lo valioso sale la mitad de veces; lo común, igual que antes.
    Un botín que ya existe no se toca (varios tienen retoques a mano): para rehacerlo, borra antes su JSON."""
    if os.path.exists(os.path.join(res.D, f"loot_table/chests/{name}.json")):
        return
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
    res.w(f"loot_table/chests/{name}.json", {"type": "minecraft:chest", "pools": [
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
    print("Estructuras generadas en", res.D)
