"""JSON, texturas, etiquetas, recetas, botines y árboles de las maderas nuevas (world/Woods)."""
import json, os, random
from PIL import Image
import gen_textures as g
from gen_ecology import A, D, w, tag_add, shade

# id: (nombre, corteza, línea corteza, anillo claro, anillo oscuro, tablón, hojas, flor de hoja o None)
WOODS = {
    "redwood":   ("secuoya", (98, 46, 34), (66, 28, 20), (190, 96, 70), (160, 74, 52), (168, 78, 56), (52, 96, 52), None),
    "willow":    ("sauce", (96, 92, 70), (68, 64, 48), (196, 190, 150), (170, 160, 120), (184, 176, 128), (110, 160, 70), None),
    "baobab":    ("baobab", (150, 128, 108), (112, 94, 78), (212, 170, 120), (186, 140, 96), (200, 150, 100), (120, 150, 50), (240, 240, 220)),
    "jacaranda": ("jacarandá", (82, 70, 72), (56, 46, 48), (204, 160, 150), (178, 132, 124), (190, 140, 132), (150, 100, 210), (200, 160, 245)),
    # árboles de otras dimensiones
    "dragonwood": ("draconia", (70, 22, 20), (40, 10, 10), (200, 90, 50), (150, 50, 30), (150, 50, 40), (220, 80, 30), (255, 200, 60)),
    "sculkwood": ("susurro", (20, 44, 52), (10, 26, 32), (60, 150, 160), (30, 100, 110), (40, 90, 100), (20, 170, 180), (150, 255, 250)),
    "coralwood": ("coralina", (150, 80, 90), (110, 50, 60), (240, 170, 160), (210, 130, 120), (230, 140, 130), (60, 180, 170), (255, 120, 150)),
}
# suelo del brote en otras dimensiones (para el filtro de colocación) y colocación propia
GROUNDS = {"dragonwood": ["minecraft:end_stone"], "sculkwood": ["minecraft:sculk", "minecraft:deepslate", "minecraft:tuff"],
           "coralwood": ["minecraft:sand", "minecraft:gravel", "minecraft:stone", "minecraft:calcite", "minecraft:mud", "minecraft:dirt"]}
DIRS = ["north", "east", "south", "west"]
YROT = {"north": 0, "east": 90, "south": 180, "west": 270}


def model(name, parent, **tex):
    w(f"{A}/models/block/{name}.json", {"parent": parent, "textures": tex})


def variants(name, table):
    w(f"{A}/blockstates/{name}.json", {"variants": table})


def var(model_name, x=0, y=0, uvlock=False):
    v = {"model": f"mimod:block/{model_name}"}
    if x: v["x"] = x
    if y % 360: v["y"] = y % 360
    if uvlock: v["uvlock"] = True
    return v


def item_block(name, model_name=None):
    w(f"{A}/models/item/{name}.json", {"parent": f"mimod:block/{model_name or name}"})


def item_flat(name, tex=None):
    w(f"{A}/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": tex or f"mimod:item/{name}"}})


def loot(name, pool_extra=None, entry=None):
    e = entry or {"type": "minecraft:item", "name": f"mimod:{name}"}
    pool = {"rolls": 1, "entries": [e], "conditions": [{"condition": "minecraft:survives_explosion"}]}
    if pool_extra: pool.update(pool_extra)
    w(f"{D}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [pool]})


def recipe(name, pattern, key, count=1, result=None):
    w(f"{D}/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": pattern, "key": key,
                                   "result": {"id": f"mimod:{result or name}", "count": count}})


# ------------------------------------------------------------------ texturas
def door_textures(wid, plank, bark):
    rng = random.Random(wid + "door")
    for half in ("top", "bottom"):
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                frame = x in (0, 15) or (half == "top" and y == 0) or (half == "bottom" and y == 15)
                c = shade(g_dark(plank, 0.7) if frame else plank, rng, 8)
                if half == "top" and 3 <= x <= 12 and 3 <= y <= 11 and not (x in (7, 8) or y == 7):
                    c = (0, 0, 0, 0)                       # ventanita
                elif not frame and x % 5 == 0:
                    c = shade(g_dark(plank, 0.85), rng, 4)   # tablas verticales
                img.putpixel((x, y), c)
        if half == "bottom":
            for (x, y) in ((12, 2), (12, 3)):
                img.putpixel((x, y), (60, 60, 64, 255))      # pomo
        g.out(f"block/{wid}_door_{half}.png", img)
    icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    top = Image.open(os.path.join(g.ROOT, f"block/{wid}_door_top.png")).resize((8, 8), Image.NEAREST)
    bottom = Image.open(os.path.join(g.ROOT, f"block/{wid}_door_bottom.png")).resize((8, 8), Image.NEAREST)
    icon.paste(top, (4, 0)); icon.paste(bottom, (4, 8))
    g.out(f"item/{wid}_door.png", icon)


def trapdoor_texture(wid, plank):
    rng = random.Random(wid + "trap")
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            hole = (3 <= x <= 6 or 9 <= x <= 12) and (3 <= y <= 6 or 9 <= y <= 12)
            img.putpixel((x, y), (0, 0, 0, 0) if hole else shade(g_dark(plank, 0.7) if edge else plank, rng, 8))
    g.out(f"block/{wid}_trapdoor.png", img)


def g_dark(c, f):
    return tuple(int(v * f) for v in c[:3])


def leaves_with_flowers(seed, base, flower):
    img = g.leaves_tex(seed, base)
    if flower:
        rng = random.Random(seed)
        for _ in range(14):
            x, y = rng.randrange(16), rng.randrange(16)
            if img.getpixel((x, y))[3]:
                img.putpixel((x, y), flower + (255,))
    return img


def sapling_sprite(leaf, bark, flower):
    return g.cross_sprite(g.SAPLING, {"L": tuple(leaf) + (255,), "D": g_dark(leaf, 0.7) + (255,), "S": tuple(bark) + (255,)} if not flower else
                          {"L": tuple(flower) + (255,), "D": tuple(leaf) + (255,), "S": tuple(bark) + (255,)})


# ------------------------------------------------------------------ bloques
def stairs_states(name):
    table = {}
    for f in DIRS:
        base = {"east": 0, "south": 90, "west": 180, "north": 270}[f]
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                m = name + ("_inner" if shape.startswith("inner") else "_outer" if shape.startswith("outer") else "")
                y = base
                if half == "bottom" and shape in ("inner_left", "outer_left"): y += 270
                if half == "top" and shape in ("inner_right", "outer_right"): y += 90
                table[f"facing={f},half={half},shape={shape}"] = var(m, 180 if half == "top" else 0, y, uvlock=bool(y % 360 or half == "top"))
    variants(name, table)


def door_states(name):
    table = {}
    for f in DIRS:
        base = {"east": 0, "south": 90, "west": 180, "north": 270}[f]
        for half in ("lower", "upper"):
            part = "bottom" if half == "lower" else "top"
            for hinge in ("left", "right"):
                for open_ in ("false", "true"):
                    m = f"{name}_{part}_{hinge}" + ("_open" if open_ == "true" else "")
                    y = base + ((90 if hinge == "left" else 270) if open_ == "true" else 0)
                    table[f"facing={f},half={half},hinge={hinge},open={open_}"] = var(m, 0, y)
    variants(name, table)


def trapdoor_states(name):
    table = {}
    for f in DIRS:
        for half in ("bottom", "top"):
            for open_ in ("false", "true"):
                if open_ == "true":
                    v = var(f"{name}_open", 180 if half == "top" else 0, YROT[f] + (180 if half == "top" else 0))
                else:
                    v = var(f"{name}_{half}", 0, YROT[f])
                table[f"facing={f},half={half},open={open_}"] = v
    variants(name, table)


def fence_gate_states(name):
    table = {}
    for f in DIRS:
        y = {"south": 0, "west": 90, "north": 180, "east": 270}[f]
        for wall in ("false", "true"):
            for open_ in ("false", "true"):
                m = name + ("_wall" if wall == "true" else "") + ("_open" if open_ == "true" else "")
                table[f"facing={f},in_wall={wall},open={open_}"] = var(m, 0, y, uvlock=True)
    variants(name, table)


def wood(wid, spec):
    es, bark, line, ring_a, ring_b, plank, leaf, flower = spec
    seed = sum(map(ord, wid)) * 7
    p = f"mimod:block/{wid}_planks"
    # texturas
    g.out(f"block/{wid}_log.png", g.log_side_tex(seed, bark, line))
    g.out(f"block/{wid}_log_top.png", g.log_top_tex(seed + 1, bark, ring_a, ring_b))
    g.out(f"block/stripped_{wid}_log.png", g.log_side_tex(seed + 2, ring_a, ring_b))
    g.out(f"block/stripped_{wid}_log_top.png", g.log_top_tex(seed + 3, ring_b, ring_a, ring_b))
    g.out(f"block/{wid}_planks.png", g.planks_tex(seed + 4, plank))
    g.out(f"block/{wid}_leaves.png", leaves_with_flowers(seed + 5, leaf, flower))
    g.out(f"block/{wid}_sapling.png", sapling_sprite(leaf, bark, flower))
    door_textures(wid, plank, bark)
    trapdoor_texture(wid, plank)
    # troncos
    for log in (f"{wid}_log", f"stripped_{wid}_log"):
        model(log, "minecraft:block/cube_column", end=f"mimod:block/{log}_top", side=f"mimod:block/{log}")
        model(log + "_horizontal", "minecraft:block/cube_column_horizontal", end=f"mimod:block/{log}_top", side=f"mimod:block/{log}")
        variants(log, {"axis=y": var(log), "axis=z": var(log + "_horizontal", 90), "axis=x": var(log + "_horizontal", 90, 90)})
        item_block(log)
    model(f"{wid}_planks", "minecraft:block/cube_all", all=p)
    variants(f"{wid}_planks", {"": var(f"{wid}_planks")}); item_block(f"{wid}_planks")
    model(f"{wid}_leaves", "minecraft:block/leaves", all=f"mimod:block/{wid}_leaves")
    variants(f"{wid}_leaves", {"": var(f"{wid}_leaves")}); item_block(f"{wid}_leaves")
    model(f"{wid}_sapling", "minecraft:block/cross", cross=f"mimod:block/{wid}_sapling")
    variants(f"{wid}_sapling", {"": var(f"{wid}_sapling")}); item_flat(f"{wid}_sapling", f"mimod:block/{wid}_sapling")
    # escaleras y losas
    s = f"{wid}_stairs"
    for suf, par in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        model(s + suf, f"minecraft:block/{par}", bottom=p, top=p, side=p)
    stairs_states(s); item_block(s)
    sl = f"{wid}_slab"
    model(sl, "minecraft:block/slab", bottom=p, top=p, side=p)
    model(sl + "_top", "minecraft:block/slab_top", bottom=p, top=p, side=p)
    variants(sl, {"type=bottom": var(sl), "type=top": var(sl + "_top"), "type=double": var(f"{wid}_planks")}); item_block(sl)
    # valla y puerta de valla
    fe = f"{wid}_fence"
    model(fe + "_post", "minecraft:block/fence_post", texture=p)
    model(fe + "_side", "minecraft:block/fence_side", texture=p)
    model(fe + "_inventory", "minecraft:block/fence_inventory", texture=p)
    w(f"{A}/blockstates/{fe}.json", {"multipart": [{"apply": {"model": f"mimod:block/{fe}_post"}}] + [
        {"when": {d: "true"}, "apply": dict(var(fe + "_side", 0, YROT[d]), uvlock=True)} for d in DIRS]})
    item_block(fe, fe + "_inventory")
    fg = f"{wid}_fence_gate"
    for suf, par in (("", "template_fence_gate"), ("_open", "template_fence_gate_open"), ("_wall", "template_fence_gate_wall"), ("_wall_open", "template_fence_gate_wall_open")):
        model(fg + suf, f"minecraft:block/{par}", texture=p)
    fence_gate_states(fg); item_block(fg)
    # puerta y trampilla
    do = f"{wid}_door"
    for part in ("bottom", "top"):
        for hinge in ("left", "right"):
            for op in ("", "_open"):
                model(f"{do}_{part}_{hinge}{op}", f"minecraft:block/door_{part}_{hinge}{op}",
                      bottom=f"mimod:block/{do}_bottom", top=f"mimod:block/{do}_top")
    door_states(do); item_flat(do)
    td = f"{wid}_trapdoor"
    for suf in ("bottom", "top", "open"):
        model(f"{td}_{suf}", f"minecraft:block/template_orientable_trapdoor_{suf}", texture=f"mimod:block/{td}")
    trapdoor_states(td); item_block(td, td + "_bottom")
    # botines
    for n in (f"{wid}_log", f"stripped_{wid}_log", f"{wid}_planks", s, fe, fg, td, f"{wid}_sapling"):
        loot(n)
    loot(sl, entry={"type": "minecraft:item", "name": f"mimod:{sl}", "functions": [{"function": "minecraft:set_count", "add": False, "count": 2,
         "conditions": [{"condition": "minecraft:block_state_property", "block": f"mimod:{sl}", "properties": {"type": "double"}}]}]})
    loot(do, entry={"type": "minecraft:item", "name": f"mimod:{do}", "conditions": [{"condition": "minecraft:block_state_property",
         "block": f"mimod:{do}", "properties": {"half": "lower"}}]})
    shears = {"condition": "minecraft:any_of", "terms": [{"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}},
              {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}]}
    w(f"{D}/loot_table/blocks/{wid}_leaves.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": f"mimod:{wid}_leaves", "conditions": [shears]},
        {"type": "minecraft:item", "name": f"mimod:{wid}_sapling", "conditions": [{"condition": "minecraft:survives_explosion"},
         {"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.05, 0.0625, 0.083333336, 0.1]}]},
        {"type": "minecraft:item", "name": "minecraft:stick", "conditions": [{"condition": "minecraft:random_chance", "chance": 0.04}]}]}]}]})
    # recetas
    logs_tag = f"mimod:{wid}_logs"
    w(f"{D}/tags/item/{wid}_logs.json", {"values": [f"mimod:{wid}_log", f"mimod:stripped_{wid}_log"]})
    w(f"{D}/recipe/{wid}_planks.json", {"type": "minecraft:crafting_shapeless", "category": "building", "group": "planks",
                                        "ingredients": [{"tag": logs_tag}], "result": {"id": f"mimod:{wid}_planks", "count": 4}})
    P, S = {"item": f"mimod:{wid}_planks"}, {"item": "minecraft:stick"}
    recipe(s, ["P  ", "PP ", "PPP"], {"P": P}, 4)
    recipe(sl, ["PPP"], {"P": P}, 6)
    recipe(fe, ["PSP", "PSP"], {"P": P, "S": S}, 3)
    recipe(fg, ["SPS", "SPS"], {"P": P, "S": S})
    recipe(do, ["PP", "PP", "PP"], {"P": P}, 3)
    recipe(td, ["PPP", "PPP"], {"P": P}, 2)
    # etiquetas
    ids = lambda *n: [f"mimod:{x}" for x in n]
    for kind in ("block", "item"):
        tag_add(f"minecraft/tags/{kind}/logs_that_burn.json", *ids(f"{wid}_log", f"stripped_{wid}_log"))
        tag_add(f"minecraft/tags/{kind}/planks.json", *ids(f"{wid}_planks"))
        tag_add(f"minecraft/tags/{kind}/wooden_stairs.json", *ids(s))
        tag_add(f"minecraft/tags/{kind}/wooden_slabs.json", *ids(sl))
        tag_add(f"minecraft/tags/{kind}/wooden_fences.json", *ids(fe))
        tag_add(f"minecraft/tags/{kind}/fence_gates.json", *ids(fg))
        tag_add(f"minecraft/tags/{kind}/wooden_doors.json", *ids(do))
        tag_add(f"minecraft/tags/{kind}/wooden_trapdoors.json", *ids(td))
        tag_add(f"minecraft/tags/{kind}/leaves.json", *ids(f"{wid}_leaves"))
        tag_add(f"minecraft/tags/{kind}/saplings.json", *ids(f"{wid}_sapling"))
    tag_add("minecraft/tags/block/mineable/axe.json", *ids(f"{wid}_log", f"stripped_{wid}_log", f"{wid}_planks", s, sl, fe, fg, do, td))
    tag_add("minecraft/tags/block/mineable/hoe.json", *ids(f"{wid}_leaves"))
    # lang
    cap = es[0].upper() + es[1:]
    return {f"block.mimod.{wid}_log": f"Tronco de {es}", f"block.mimod.stripped_{wid}_log": f"Tronco de {es} sin corteza",
            f"block.mimod.{wid}_planks": f"Tablones de {es}", f"block.mimod.{wid}_stairs": f"Escaleras de {es}",
            f"block.mimod.{wid}_slab": f"Losa de {es}", f"block.mimod.{wid}_fence": f"Valla de {es}",
            f"block.mimod.{wid}_fence_gate": f"Puerta de valla de {es}", f"block.mimod.{wid}_door": f"Puerta de {es}",
            f"block.mimod.{wid}_trapdoor": f"Trampilla de {es}", f"block.mimod.{wid}_leaves": f"Hojas de {es}",
            f"block.mimod.{wid}_sapling": f"Brote de {es}", f"wood.mimod.{wid}": cap}


# ------------------------------------------------------------------ árboles
def state(name, **props):
    s = {"Name": name}
    if props: s["Properties"] = props
    return {"type": "minecraft:simple_state_provider", "state": s}


def tree(wid, trunk, foliage, size, decorators=()):
    w(f"{D}/worldgen/configured_feature/{wid}_tree.json", {"type": "minecraft:tree", "config": {
        "decorators": list(decorators), "dirt_provider": state(GROUNDS.get(wid, ["minecraft:dirt"])[0]), "force_dirt": False, "ignore_vines": True,
        "foliage_placer": foliage, "foliage_provider": state(f"mimod:{wid}_leaves", distance="7", persistent="false", waterlogged="false"),
        "minimum_size": size, "trunk_placer": trunk, "trunk_provider": state(f"mimod:{wid}_log", axis="y")}})


def placed(wid, chance, mode="surface"):
    """mode: surface (aire libre), floor (fondo del mar: sin límite de agua) o layers (dimensiones con techo, en cada piso de cueva)."""
    survive = {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:would_survive",
               "state": {"Name": f"mimod:{wid}_sapling", "Properties": {"stage": "0"}}}}
    if mode == "layers":
        steps = [{"type": "minecraft:count_on_every_layer", "count": chance}, {"type": "minecraft:biome"}, survive]
    else:
        steps = [{"type": "minecraft:rarity_filter", "chance": chance}, {"type": "minecraft:in_square"}]
        if mode == "surface":
            steps.append({"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0})
        steps += [{"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR" if mode != "end" else "MOTION_BLOCKING"}, {"type": "minecraft:biome"}, survive]
    w(f"{D}/worldgen/placed_feature/{wid}_trees.json", {"feature": f"mimod:{wid}_tree", "placement": steps})


def two_layers(limit=1, lower=0, upper=1):
    return {"type": "minecraft:two_layers_feature_size", "limit": limit, "lower_size": lower, "upper_size": upper}


def trees():
    tree("redwood", {"type": "minecraft:giant_trunk_placer", "base_height": 18, "height_rand_a": 6, "height_rand_b": 6},
         {"type": "minecraft:mega_pine_foliage_placer", "radius": 0, "offset": 0, "crown_height": {"type": "minecraft:uniform", "min_inclusive": 10, "max_inclusive": 14}},
         two_layers(1, 1, 2))
    tree("willow", {"type": "minecraft:straight_trunk_placer", "base_height": 5, "height_rand_a": 2, "height_rand_b": 0},
         {"type": "minecraft:blob_foliage_placer", "radius": 3, "offset": 0, "height": 3}, two_layers(1, 0, 1),
         [{"type": "minecraft:leave_vine", "probability": 0.35}])
    tree("baobab", {"type": "minecraft:giant_trunk_placer", "base_height": 7, "height_rand_a": 2, "height_rand_b": 1},
         {"type": "minecraft:acacia_foliage_placer", "radius": 3, "offset": 0}, two_layers(1, 1, 2))
    tree("jacaranda", {"type": "minecraft:fancy_trunk_placer", "base_height": 5, "height_rand_a": 3, "height_rand_b": 0},
         {"type": "minecraft:fancy_foliage_placer", "radius": 2, "offset": 4, "height": 4},
         {"type": "minecraft:two_layers_feature_size", "limit": 0, "lower_size": 0, "upper_size": 0, "min_clipped_height": 4})
    tree("dragonwood", {"type": "minecraft:forking_trunk_placer", "base_height": 6, "height_rand_a": 2, "height_rand_b": 2},
         {"type": "minecraft:acacia_foliage_placer", "radius": 3, "offset": 0}, two_layers(1, 0, 2))
    tree("sculkwood", {"type": "minecraft:straight_trunk_placer", "base_height": 5, "height_rand_a": 3, "height_rand_b": 0},
         {"type": "minecraft:blob_foliage_placer", "radius": 2, "offset": 0, "height": 3}, two_layers(1, 0, 1))
    tree("coralwood", {"type": "minecraft:straight_trunk_placer", "base_height": 5, "height_rand_a": 2, "height_rand_b": 1},
         {"type": "minecraft:random_spread_foliage_placer", "radius": 3, "offset": 0, "foliage_height": 2, "leaf_placement_attempts": 70},
         two_layers(1, 0, 1))
    for wid, chance in (("redwood", 3), ("willow", 4), ("baobab", 12), ("jacaranda", 10)):
        placed(wid, chance)
    placed("dragonwood", 3, "end")
    placed("sculkwood", 2, "layers")
    placed("coralwood", 2, "floor")


if __name__ == "__main__":
    lang = {}
    for wid, spec in WOODS.items():
        lang.update(wood(wid, spec))
    trees()
    lp = os.path.join(os.path.dirname(A), "mimod", "lang", "es_es.json")
    data = json.load(open(lp))
    data.update(lang)
    with open(lp, "w") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
