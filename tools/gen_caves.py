"""Cuevas raras (idea de Alex's Caves): biomas, generación, bloques, objetos, botines, recetas, texturas y textos. Idempotente."""
from gen_ecology import A, D, blob, drop_self, flat_item, json, os, shade, simple, tag_add, texture, w

# bioma: (niebla, agua, hierba, partícula, probabilidad, roca, mena, cristal, plantas)
CAVES = {
    "magnetic_caves": (0x3A4458, 0x4A5A78, 0x7A8494, "minecraft:electric_spark", 0.004, "magnetite", "magnetite_ore", "magnetite_shard", []),
    "toxic_caves": (0x3E5A1A, 0x7ACC20, 0x8AB030, "minecraft:spore_blossom_air", 0.01, "toxic_rock", "toxic_ore", "toxic_crystal", []),
    "primal_caves": (0x6A5A38, 0x3A9A8A, 0x5AA030, "minecraft:mycelium", 0.006, None, "amber_ore", "amber",
                     ["minecraft:fern", "minecraft:short_grass", "minecraft:moss_carpet", "minecraft:azalea", "minecraft:brown_mushroom"]),
}
VEGETATION = {"primal_caves": ["minecraft:glow_lichen", "minecraft:cave_vines", "minecraft:spore_blossom", "minecraft:classic_vines_cave_feature"]}
MOBS = ("lodestone_brute", "toxic_crawler", "primal_stalker")


def textures():
    def ore(base, gem):
        spots = [(4, 4), (11, 3), (7, 9), (12, 12), (3, 12)]
        return lambda x, y, r: shade(gem, r, 25) if any(abs(x - a) + abs(y - b) <= 1 + (a % 2) for a, b in spots) else shade(base, r)
    texture("block/magnetite", lambda x, y, r: shade((62, 68, 82) if (x // 4 + y // 4) % 2 else (74, 80, 96), r, 10))
    texture("block/magnetite_ore", ore((66, 72, 88), (150, 190, 240)))
    texture("block/toxic_rock", lambda x, y, r: shade((150, 210, 50) if (x * 7 + y * 5) % 17 < 3 else (66, 84, 44), r, 12))
    texture("block/toxic_ore", ore((66, 84, 44), (190, 255, 70)))
    texture("block/amber_ore", ore((112, 100, 84), (255, 170, 40)))
    diamond = lambda c: lambda x, y, r: shade(tuple(min(255, v + 40) for v in c) if x < 7 else c, r, 14) if abs(x - 7.5) * 1.4 + abs(y - 8) < 7 else None
    texture("item/magnetite_shard", diamond((90, 120, 170)))
    texture("item/toxic_crystal", diamond((130, 210, 40)))
    texture("item/amber", blob(7.5, 8, 5.5, (250, 165, 45), (190, 100, 20)))
    texture("item/raptor_egg", lambda x, y, r: shade((90, 120, 60) if (x * 3 + y * 5) % 11 < 3 else (214, 196, 150), r, 8)
            if ((x - 7.5) / (4 + y * 0.12)) ** 2 + ((y - 8.5) / 6.5) ** 2 <= 1 else None)
    texture("item/toxic_flask", lambda x, y, r: (shade((140, 220, 40), r) if y > 7 else (200, 230, 240, 180)) if abs(x - 7.5) < (2 if y < 6 else 5) and 2 < y < 15 else None)
    texture("item/magnetic_gauntlet", lambda x, y, r: shade((120, 170, 240), r) if 6 <= x <= 9 and 7 <= y <= 10 else shade((86, 94, 112), r, 14)
            if (3 < x < 13 and 5 < y < 15) or (y in (2, 3, 4, 5) and x in (4, 5, 7, 8, 10, 11)) else None)


def main():
    base = json.load(open(f"{D}/worldgen/biome/crystal_forest.json"))
    WG = f"{D}/worldgen/"
    for name, (fog, water, grass, particle, chance, rock, ore, gem, plants) in CAVES.items():
        biome = json.loads(json.dumps(base))
        biome["effects"].update({"fog_color": fog, "water_color": water, "water_fog_color": water // 2 & 0x7F7F7F, "grass_color": grass, "foliage_color": grass,
                                 "sky_color": 7907327, "particle": {"options": {"type": particle}, "probability": chance}})
        biome["effects"]["music"]["sound"] = "minecraft:music.overworld.dripstone_caves"
        biome["features"][7] = [f"mimod:{name}_patch"]
        biome["features"][9] = VEGETATION.get(name, ["minecraft:glow_lichen"])
        biome["spawners"]["creature"] = []
        w(WG + f"biome/{name}.json", biome)
        state = lambda b: {"Name": b}
        w(WG + f"configured_feature/{name}_patch.json", {"type": "mimod:cave_patch", "config": {
            "rock": state(f"mimod:{rock}" if rock else "minecraft:moss_block"), "ore": state(f"mimod:{ore}"), "plants": [state(p) for p in plants]}})
        w(WG + f"placed_feature/{name}_patch.json", {"feature": f"mimod:{name}_patch", "placement": [
            {"type": "minecraft:count", "count": 70}, {"type": "minecraft:in_square"},
            {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": -56}, "max_inclusive": {"absolute": 60}}},
            {"type": "minecraft:biome"}]})
        tag_add("minecraft/tags/worldgen/biome/is_overworld.json", f"mimod:{name}")
        flat_item(gem)
        silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
        pools = [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "name": f"mimod:{ore}", "conditions": [silk]},
            {"type": "minecraft:item", "name": f"mimod:{gem}", "functions": [
                {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 2}},
                {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {"function": "minecraft:explosion_decay"}]}]}]}]
        if ore == "amber_ore":  # a veces hay un huevo atrapado en el ámbar
            pools.append({"rolls": 1, "entries": [{"type": "minecraft:item", "name": "mimod:raptor_egg"}],
                          "conditions": [{"condition": "minecraft:random_chance", "chance": 0.03}, {"condition": "minecraft:inverted", "term": silk}]})
        w(f"{D}/loot_table/blocks/{ore}.json", {"type": "minecraft:block", "pools": pools})
        for b in filter(None, (rock, ore)):
            simple(b, {"parent": "minecraft:block/cube_all", "textures": {"all": f"mimod:block/{b}"}})
            tag_add("minecraft/tags/block/mineable/pickaxe.json", f"mimod:{b}")
        if rock:
            drop_self(rock)
        tag_add("minecraft/tags/block/needs_iron_tool.json", f"mimod:{ore}")
    for item in ("raptor_egg", "toxic_flask", "magnetic_gauntlet"):
        flat_item(item)
    drops = {"lodestone_brute": ("mimod:magnetite_shard", "minecraft:raw_iron"), "toxic_crawler": ("mimod:toxic_crystal", "minecraft:slime_ball"),
             "primal_stalker": ("minecraft:leather", "minecraft:bone"), "raptor": ("minecraft:chicken", "minecraft:bone")}
    for mob, (first, second) in drops.items():
        w(f"{A}/models/item/{mob}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
        w(f"{D}/loot_table/entities/{mob}.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": item, "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 0, "max": 2}},
            {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]}]}
            for item in (first, second)]})
    shaped = lambda name, pattern, key, count=1: w(f"{D}/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
        "key": {k: {"item": v} for k, v in key.items()}, "result": {"id": f"mimod:{name}", "count": count}})
    shaped("magnetic_gauntlet", ["MMM", "ILI", " I "], {"M": "mimod:magnetite_shard", "I": "minecraft:iron_ingot", "L": "minecraft:leather"})
    shaped("toxic_flask", ["T", "B"], {"T": "mimod:toxic_crystal", "B": "minecraft:glass_bottle"})
    shaped("raptor_egg", ["AAA", "AEA", "AAA"], {"A": "mimod:amber", "E": "minecraft:egg"})
    lang = os.path.join(A, "lang", "es_es.json")
    L = json.load(open(lang))
    L.update({"biome.mimod.magnetic_caves": "Cuevas imantadas", "biome.mimod.toxic_caves": "Cuevas tóxicas", "biome.mimod.primal_caves": "Cuevas primitivas",
              "block.mimod.magnetite": "Magnetita", "block.mimod.magnetite_ore": "Mena de magnetita", "block.mimod.toxic_rock": "Roca tóxica",
              "block.mimod.toxic_ore": "Mena de cristal tóxico", "block.mimod.amber_ore": "Mena de ámbar",
              "item.mimod.magnetite_shard": "Esquirla de magnetita", "item.mimod.toxic_crystal": "Cristal tóxico", "item.mimod.amber": "Ámbar",
              "item.mimod.magnetic_gauntlet": "Guantelete imantado", "item.mimod.magnetic_gauntlet.desc": "Atrae objetos y monstruos; agachado, los empuja",
              "item.mimod.toxic_flask": "Frasco tóxico", "item.mimod.toxic_flask.desc": "Deja una nube venenosa donde miras",
              "item.mimod.raptor_egg": "Huevo de raptor en ámbar", "item.mimod.raptor_egg.desc": "Nace un raptor domado que se puede montar",
              "entity.mimod.lodestone_brute": "Bruto imantado", "item.mimod.lodestone_brute_spawn_egg": "Huevo de bruto imantado",
              "entity.mimod.toxic_crawler": "Reptador tóxico", "item.mimod.toxic_crawler_spawn_egg": "Huevo de reptador tóxico",
              "entity.mimod.primal_stalker": "Colmillos de sable", "item.mimod.primal_stalker_spawn_egg": "Huevo de colmillos de sable",
              "entity.mimod.raptor": "Raptor", "item.mimod.raptor_spawn_egg": "Huevo de raptor"})
    json.dump(L, open(lang, "w"), ensure_ascii=False, indent=2)
    textures()


if __name__ == "__main__":
    main()
