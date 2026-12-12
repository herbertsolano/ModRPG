"""Ecología (ideas de Ecologics): JSON de bloques, objetos, botines, etiquetas, recetas, generación y textos. Idempotente."""
import json, os, random
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
A, D = os.path.join(ROOT, "assets", "mimod"), os.path.join(ROOT, "data", "mimod")


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=2)


def tag_add(path, *values):
    full = os.path.join(ROOT, "data", path)
    data = json.load(open(full)) if os.path.exists(full) else {"replace": False, "values": []}
    for v in values:
        if v not in data["values"]:
            data["values"].append(v)
    w(full, data)


def simple(name, model):
    w(f"{A}/blockstates/{name}.json", {"variants": {"": {"model": f"mimod:block/{name}"}}})
    w(f"{A}/models/block/{name}.json", model)
    w(f"{A}/models/item/{name}.json", {"parent": f"mimod:block/{name}"})


def flat_item(name):
    w(f"{A}/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"mimod:item/{name}"}})


def drop_self(name):
    w(f"{D}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"mimod:{name}"}],
                                                                                   "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def leaves_loot(name):
    shears = {"condition": "minecraft:any_of", "terms": [{"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}},
             {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}]}
    w(f"{D}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": f"mimod:{name}", "conditions": [shears]},
        {"type": "minecraft:item", "name": "minecraft:stick", "conditions": [{"condition": "minecraft:random_chance", "chance": 0.05}]}]}]}]})


def texture(name, fn):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    rng = random.Random(hash(name) & 0xFFFF)
    for y in range(16):
        for x in range(16):
            c = fn(x, y, rng)
            if c:
                img.putpixel((x, y), c)
    path = os.path.join(A, "textures", name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def shade(c, rng, a=18):
    return tuple(max(0, min(255, v + rng.randint(-a, a))) for v in c) + (255,)


def blob(cx, cy, r, color, rim=None):
    def fn(x, y, rng):
        d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
        if d <= r:
            return shade(rim if rim and d > r - 1.2 else color, rng, 12)
    return fn


def textures():
    texture("block/thin_ice", lambda x, y, r: (200, 230, 255, 150) if (x * 3 + y * 5) % 11 else (255, 255, 255, 200))
    texture("block/coconut", lambda x, y, r: shade((110, 70, 40), r, 25))
    texture("block/seashell", lambda x, y, r: shade((240, 210, 190) if (x + y) % 3 else (220, 160, 150), r, 10))
    texture("item/coconut", blob(7.5, 8, 6, (110, 70, 40), (70, 45, 25)))
    texture("item/seashell", lambda x, y, r: shade((240, 200, 180) if x % 3 else (210, 150, 140), r, 8) if abs(x - 7.5) + (14 - y) * 0.6 < 7 and y > 3 else None)
    texture("item/coconut_slice", lambda x, y, r: (shade((245, 245, 235), r, 6) if y < 12 else shade((110, 70, 40), r)) if abs(x - 7.5) < 6 and 6 < y < 14 else None)
    texture("item/maple_syrup", lambda x, y, r: (shade((170, 90, 30), r) if y > 6 else (200, 230, 240, 180)) if abs(x - 7.5) < (2 if y < 6 else 4.5) and 2 < y < 15 else None)
    texture("item/pancakes", lambda x, y, r: shade((210, 160, 90) if y % 3 else (240, 200, 120), r) if abs(x - 7.5) < 6.5 and 5 < y < 14 else None)
    texture("item/crab_meat", blob(8, 8, 5, (230, 140, 130)))
    texture("item/cooked_crab", blob(8, 8, 5, (230, 100, 60), (180, 60, 40)))
    texture("item/crab_claw", lambda x, y, r: shade((200, 60, 40), r) if (abs(x - 8) < 3 and y > 7) or (abs(x - 5) < 2 and 2 < y < 9) or (abs(x - 11) < 2 and 4 < y < 9) else None)
    texture("item/prickly_pear", blob(8, 8, 5, (200, 50, 90), (120, 160, 60)))
    texture("item/cooked_prickly_pear", blob(8, 8, 5, (160, 40, 70), (110, 80, 40)))


def main():
    # bloques
    simple("thin_ice", {"parent": "minecraft:block/cube_all", "textures": {"all": "mimod:block/thin_ice"}})
    simple("coconut", {"parent": "minecraft:block/block", "textures": {"particle": "mimod:block/coconut", "c": "mimod:block/coconut"},
                       "elements": [{"from": [4, 6, 4], "to": [12, 14, 12], "faces": {d: {"texture": "#c"} for d in ("north", "south", "east", "west", "up", "down")}},
                                    {"from": [7, 14, 7], "to": [9, 16, 9], "faces": {d: {"texture": "#c"} for d in ("north", "south", "east", "west", "up")}}]})
    simple("seashell", {"parent": "minecraft:block/block", "textures": {"particle": "mimod:block/seashell", "s": "mimod:block/seashell"},
                        "elements": [{"from": [5, 0, 4], "to": [11, 2, 12], "faces": {d: {"texture": "#s"} for d in ("north", "south", "east", "west", "up", "down")}}]})
    for name in ("coconut", "seashell"):
        flat_item(name)
    for name in ("coconut", "seashell"):
        drop_self(name)
    w(f"{D}/loot_table/blocks/thin_ice.json", {"type": "minecraft:block", "pools": []})
    tag_add("minecraft/tags/block/mineable/axe.json", "mimod:coconut")
    for item in ("coconut_slice", "maple_syrup", "pancakes", "crab_meat", "cooked_crab", "crab_claw", "prickly_pear", "cooked_prickly_pear"):
        flat_item(item)
    # botín del cangrejo
    w(f"{D}/loot_table/entities/coconut_crab.json", {"type": "minecraft:entity", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "mimod:crab_meat", "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 2}},
            {"function": "minecraft:furnace_smelt", "conditions": [{"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"flags": {"is_on_fire": True}}}]}]}]},
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "mimod:crab_claw"}], "conditions": [{"condition": "minecraft:random_chance", "chance": 0.35}]}]})
    w(f"{A}/models/item/coconut_crab_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
    # recetas
    R = f"{D}/recipe/"
    w(R + "coconut_slice.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "mimod:coconut"}],
                                 "result": {"id": "mimod:coconut_slice", "count": 2}})
    w(R + "pancakes.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "minecraft:wheat"}, {"item": "minecraft:wheat"},
                            {"item": "minecraft:egg"}, {"item": "mimod:maple_syrup"}], "result": {"id": "mimod:pancakes", "count": 2}})
    for raw, cooked in (("crab_meat", "cooked_crab"), ("prickly_pear", "cooked_prickly_pear")):
        for kind, time in (("smelting", 200), ("smoking", 100), ("campfire_cooking", 600)):
            w(R + f"{cooked}_{kind}.json", {"type": f"minecraft:{kind}", "category": "food", "ingredient": {"item": f"mimod:{raw}"},
                                            "result": {"id": f"mimod:{cooked}"}, "experience": 0.35, "cookingtime": time})
    w(R + "long_arm_ring_from_claws.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["C C", " G "],
                                            "key": {"C": {"item": "mimod:crab_claw"}, "G": {"item": "minecraft:gold_ingot"}}, "result": {"id": "mimod:long_arm_ring"}})
    w(R + "diving_mask_from_shells.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["SSS", "GLG"],
                                           "key": {"S": {"item": "mimod:seashell"}, "G": {"item": "minecraft:glass_pane"}, "L": {"item": "minecraft:leather"}},
                                           "result": {"id": "mimod:diving_mask"}})
    # generación
    WG = f"{D}/worldgen/"
    state = lambda name, props=None: {"type": "minecraft:simple_state_provider", "state": dict({"Name": name}, **({"Properties": props} if props else {}))}
    w(WG + "configured_feature/palm_tree.json", {"type": "minecraft:tree", "config": {
        "trunk_provider": state("minecraft:jungle_log", {"axis": "y"}),
        "trunk_placer": {"type": "minecraft:bending_trunk_placer", "base_height": 6, "height_rand_a": 2, "height_rand_b": 0, "min_height_for_leaves": 5,
                         "bend_length": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2}},
        "foliage_provider": state("minecraft:jungle_leaves", {"distance": "7", "persistent": "false", "waterlogged": "false"}),
        "foliage_placer": {"type": "minecraft:acacia_foliage_placer", "radius": 2, "offset": 0},
        "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 2},
        "dirt_provider": state("minecraft:sand"), "force_dirt": False, "ignore_vines": True,
        "decorators": [{"type": "minecraft:attached_to_leaves", "probability": 0.3, "exclusion_radius_xz": 1, "exclusion_radius_y": 0,
                        "required_empty_blocks": 1, "block_provider": state("mimod:coconut"), "directions": ["down"]}]}})
    w(WG + "placed_feature/palm_tree.json", {"feature": "mimod:palm_tree", "placement": [
        {"type": "minecraft:rarity_filter", "chance": 3}, {"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"},
        {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
            {"type": "minecraft:matching_blocks", "offset": [0, -1, 0], "blocks": "minecraft:sand"}, {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}]}},
        {"type": "minecraft:biome"}]})
    patch = lambda block, predicate: {"type": "minecraft:random_patch", "config": {"tries": 24, "xz_spread": 6, "y_spread": 2, "feature": {
        "feature": {"type": "minecraft:simple_block", "config": {"to_place": state(block)}},
        "placement": [{"type": "minecraft:block_predicate_filter", "predicate": predicate}]}}}
    air_above = {"type": "minecraft:matching_blocks", "offset": [0, 1, 0], "blocks": "minecraft:air"}
    w(WG + "configured_feature/thin_ice.json", patch("mimod:thin_ice", {"type": "minecraft:all_of", "predicates": [
        {"type": "minecraft:matching_blocks", "blocks": "minecraft:water"}, air_above]}))
    w(WG + "configured_feature/seashells.json", patch("mimod:seashell", {"type": "minecraft:all_of", "predicates": [
        {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}, {"type": "minecraft:matching_blocks", "offset": [0, -1, 0], "blocks": "minecraft:sand"}]}))
    for name, chance in (("thin_ice", 2), ("seashells", 3)):
        w(WG + f"placed_feature/{name}.json", {"feature": f"mimod:{name}", "placement": [
            {"type": "minecraft:rarity_filter", "chance": chance}, {"type": "minecraft:in_square"},
            {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"}, {"type": "minecraft:biome"}]})
    # textos
    lang = os.path.join(A, "lang", "es_es.json")
    L = json.load(open(lang))
    L.update({"block.mimod.coconut": "Coco", "block.mimod.seashell": "Concha", "block.mimod.thin_ice": "Hielo fino",
              "item.mimod.coconut_slice": "Trozo de coco", "item.mimod.maple_syrup": "Jarabe de arce", "item.mimod.pancakes": "Tortitas con jarabe",
              "item.mimod.crab_meat": "Carne de cangrejo", "item.mimod.cooked_crab": "Cangrejo cocinado", "item.mimod.crab_claw": "Pinza de cangrejo",
              "item.mimod.prickly_pear": "Higo chumbo", "item.mimod.cooked_prickly_pear": "Higo chumbo asado",
              "entity.mimod.coconut_crab": "Cangrejo cocotero", "item.mimod.coconut_crab_spawn_egg": "Huevo de cangrejo cocotero"})
    json.dump(L, open(lang, "w"), ensure_ascii=False, indent=2)
    textures()


if __name__ == "__main__":
    main()
