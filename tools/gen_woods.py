"""JSON, texturas, etiquetas, recetas, botines y árboles de las maderas nuevas (world/Woods)."""
from res import *
import gen_blocks as blocks

# id: nombre (los colores y el dibujo de cada una están en gen_blocks.WOODS)
WOODS = {"redwood": "secuoya", "willow": "sauce", "baobab": "baobab", "jacaranda": "jacarandá", "dragonwood": "draconia", "sculkwood": "susurro", "coralwood": "coralina"}
# suelo del brote en otras dimensiones (para el filtro de colocación) y colocación propia
GROUNDS = {"dragonwood": ["minecraft:end_stone"], "sculkwood": ["minecraft:sculk", "minecraft:deepslate", "minecraft:tuff"],
           "coralwood": ["minecraft:sand", "minecraft:gravel", "minecraft:stone", "minecraft:calcite", "minecraft:mud", "minecraft:dirt"]}
DIRS = ["north", "east", "south", "west"]
YROT = {"north": 0, "east": 90, "south": 180, "west": 270}


def variants(name, table):
    w(f"{A}/blockstates/{name}.json", {"variants": table})


def var(model_name, x=0, y=0, uvlock=False):
    v = {"model": f"mimod:block/{model_name}"}
    if x: v["x"] = x
    if y % 360: v["y"] = y % 360
    if uvlock: v["uvlock"] = True
    return v


# ------------------------------------------------------------------ texturas
def door_icon(wid):
    """Icono de la puerta: las dos mitades a la mitad de tamaño (las texturas de bloque son de gen_blocks.py)."""
    icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, half in enumerate(("top", "bottom")):
        icon.paste(blocks.ART[f"{wid}_door_{half}"]().resize((8, 8), Image.NEAREST), (4, y * 8))
    save(f"item/{wid}_door", icon)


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


def wood(wid, es):
    p = f"mimod:block/{wid}_planks"
    # texturas
    door_icon(wid)
    # estados (los modelos son los del abeto: DefaultModels)
    s, sl, fe, fg, do, td = (f"{wid}_{kind}" for kind in ("stairs", "slab", "fence", "fence_gate", "door", "trapdoor"))
    stairs_states(s)
    variants(sl, {"type=bottom": var(sl), "type=top": var(sl + "_top"), "type=double": var(f"{wid}_planks")})
    w(f"{A}/blockstates/{fe}.json", {"multipart": [{"apply": {"model": f"mimod:block/{fe}_post"}}] + [
        {"when": {d: "true"}, "apply": dict(var(fe + "_side", 0, YROT[d]), uvlock=True)} for d in DIRS]})
    fence_gate_states(fg)
    door_states(do)
    trapdoor_states(td)
    # botines
    for n in (f"{wid}_log", f"stripped_{wid}_log", f"{wid}_planks", s, fe, fg, td, f"{wid}_sapling"):
        loot(n)
    loot(sl, entry={"type": "minecraft:item", "name": f"mimod:{sl}", "functions": [{"function": "minecraft:set_count", "add": False, "count": 2,
         "conditions": [{"condition": "minecraft:block_state_property", "block": f"mimod:{sl}", "properties": {"type": "double"}}]}]})
    loot(do, entry={"type": "minecraft:item", "name": f"mimod:{do}", "conditions": [{"condition": "minecraft:block_state_property",
         "block": f"mimod:{do}", "properties": {"half": "lower"}}]})
    leaves_loot(f"{wid}_leaves", 0.04, {"type": "minecraft:item", "name": f"mimod:{wid}_sapling", "conditions": [{"condition": "minecraft:survives_explosion"},
        {"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.05, 0.0625, 0.083333336, 0.1]}]})
    # recetas
    logs_tag = f"mimod:{wid}_logs"
    w(f"{D}/tags/item/{wid}_logs.json", {"values": [f"mimod:{wid}_log", f"mimod:stripped_{wid}_log"]})
    w(f"{D}/recipe/{wid}_planks.json", {"type": "minecraft:crafting_shapeless", "category": "building", "group": "planks",
                                        "ingredients": [{"tag": logs_tag}], "result": {"id": f"mimod:{wid}_planks", "count": 4}})
    P, S = f"mimod:{wid}_planks", "minecraft:stick"
    for name, pattern, count in ((s, ["P  ", "PP ", "PPP"], 4), (sl, ["PPP"], 6), (fe, ["PSP", "PSP"], 3), (fg, ["SPS", "SPS"], 1), (do, ["PP", "PP", "PP"], 3), (td, ["PPP", "PPP"], 2)):
        shaped(name, pattern, {k: v for k, v in {"P": P, "S": S}.items() if k in "".join(pattern)}, count, "building")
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
    texts = {}
    for wid, es in WOODS.items():
        texts.update(wood(wid, es))
    trees()
    lang(texts)
