"""Cuevas raras (idea de Alex's Caves): biomas, generación, bloques, objetos, botines, recetas, texturas y textos (criaturas: cave_mobs() en gen_rigs.py). Idempotente."""
from res import *

# bioma: (niebla, agua, hierba, partícula, probabilidad, roca, mena, cristal, plantas)
CAVES = {
    "magnetic_caves": (0x3A4458, 0x4A5A78, 0x7A8494, "minecraft:electric_spark", 0.004, "magnetite", "magnetite_ore", "magnetite_shard", []),
    "toxic_caves": (0x3E5A1A, 0x7ACC20, 0x8AB030, "minecraft:spore_blossom_air", 0.01, "toxic_rock", "toxic_ore", "toxic_crystal", []),
    "primal_caves": (0x6A5A38, 0x3A9A8A, 0x5AA030, "minecraft:mycelium", 0.006, None, "amber_ore", "amber",
                     ["minecraft:fern", "minecraft:short_grass", "minecraft:moss_carpet", "minecraft:azalea", "minecraft:brown_mushroom"]),
}
VEGETATION = {"primal_caves": ["minecraft:glow_lichen", "minecraft:cave_vines", "minecraft:spore_blossom", "minecraft:classic_vines_cave_feature"]}
MOBS = ("lodestone_brute", "toxic_crawler", "primal_stalker")


# manchas de la mena: k = sombra en la roca, 1..5 = la gema
ORE = ["................", "...234..........", "..134541...23...", "..123432k.13452.", "...k122k..12342k", "....kk.....k22k.",
       "......45.....k..", ".23..13452......", "1342.123443.....", "1232k.k1232k.24.", ".k2k...k12k.1354", "..k......k.k1343",
       "....24......k123", "...13542.....kk.", "...k1231k.......", "....kkkk........"]
SLIME = ["..........2.....", "..121......2....", ".13431.....2121.", ".2454311....1...", ".13443421.......", "..1221.2........", ".......2....1...",
         "......121..1321.", "...........2442.", "..1........1332.", ".131........22..", ".121.....1..2...", "....2...1321.2..", "...2...134531...",
         "....2..124421...", "......2.1221...."]


def textures():
    magnetite = [(38, 41, 53, 255), (50, 55, 69, 255), (59, 65, 81, 255), (68, 75, 93, 255), (80, 89, 110, 255), (104, 116, 142, 255)]
    toxic = [(37, 48, 29, 255), (47, 62, 33, 255), (57, 75, 38, 255), (67, 88, 44, 255), (82, 104, 53, 255)]
    earth = [(84, 72, 60, 255), (98, 86, 71, 255), (112, 99, 82, 255), (124, 111, 92, 255), (139, 126, 105, 255)]
    save("block/magnetite", draw(rock(magnetite[:5], 11, 8, 4), ["", "...........66...", "..........6.....", "", "", "..66............", ".6..............", "", "",
                                                                  ".........66.....", "........6.......", "", "", "...6............", "..6..........66.", "............6..."], {"6": magnetite[5]}))
    slime = tones(main=(150, 214, 48))
    slime.update({"1": (74, 108, 34, 255), "2": (112, 164, 38, 255)})
    save("block/toxic_rock", draw(rock(toxic, 12, 4, 4), SLIME, slime))
    for name, base, gem in (("magnetite_ore", rock(magnetite[:5], 13, 8, 4), (122, 170, 236)), ("toxic_ore", rock(toxic, 14), (164, 236, 60)),
                            ("amber_ore", rock(earth, 15, 8, 4), (244, 158, 38))):
        save("block/" + name, draw(base, ORE, tones(outline=ramp(base.getpixel((8, 8))[:3])[1][:3], main=gem)))

    save("item/magnetite_shard", draw(blank(), [
        "............w...", "..........kk....", ".........k54k...", "........k543k...", "....k..k5432k...", "...k5k.k5432kw..", "...k54kk4432k...", "..k5432k4321k...",
        "..k4432k4321kk..", "w.k4321k3321k5k.", "...k321k3211k43k", "...k3211321k432k", "....k21k321k321k", ".....k1k211k21k.", "......kkkkkkkk..", "................"],
        dict(tones(outline=(24, 27, 40), main=(94, 108, 142)), w=(150, 200, 255, 255), **{"5": (176, 200, 238, 255)})))
    save("item/toxic_crystal", draw(blank(), [
        ".......kk.......", "......k54k......", ".....k5543k.....", ".....k5443k.....", "..kk.k5443k.....", ".k54kk5443k.kk..", ".k543k5433kk54k.", ".k443k5433k543k.",
        ".k4432k433k443k.", "..k432k432k432k.", "..k432k432k432k.", "..kk321322k32k..", ".kbk321221321kk.", ".kcbbaaaabbabbk.", "..kkkkkkkkkkkk..", "................"],
        tones(outline=(26, 40, 14), main=(146, 220, 46), abcde=(78, 102, 48))))
    amber = orb(blank(), 7.5, 8, 6.6, 6.2, ramp((240, 146, 30)))
    save("item/amber", draw(amber, ["", "", "", "", "....ww..........", "....w..k..k.....", "........kk......", ".......kkkk.....", "......k.kk.k....", ".......kkkk.....",
                                    "......k.kk.k....", "........kk......", ".........55.....", "..........5....."],
                            {"w": (255, 246, 206, 255), "k": (112, 52, 14, 255), "5": (255, 200, 90, 255)}))
    egg = orb(blank(), 7.5, 8.2, 5.3, 7.3, ramp((206, 188, 144)), taper=0.22)
    save("item/raptor_egg", draw(egg, ["", "", "", ".......ab.......", ".....a..a...b...", ".....ab.........", "....b......ab...", "........aab.b...", "...a....ab......", "...bb.......a...",
                                       "....b...b..ab...", "......a.........", ".....ab...ab....", "......b....a...."],
                                 {"a": (96, 122, 62, 255), "b": (70, 92, 48, 255)}))
    save("item/toxic_flask", draw(blank(), [
        "................", "......abba......", "......bccb......", ".....gggggg.....", "......gWhg......", "......gWhg......", ".....gWhhhg.....", "....gWhhhhhg....",
        "...g55444443g...", "...g54443443g...", "..g4454444332g..", "..g4444454332g..", "..g3443443322g..", "...g33333222g...", "....gg2222gg....", "......gggg......"],
        dict(tones(main=(140, 214, 44), abcde=(176, 124, 74)), g=(70, 92, 104, 255), h=(168, 200, 208, 190), W=(236, 250, 255, 230))))
    save("item/magnetic_gauntlet", draw(blank(), [
        "................", "..kk.kk.kk......", ".k43k43k43kkk...", ".k32k32k32k43k..", ".k43k43k43k32k..", ".k32k32k32k32k..", ".k5444444433k...", ".k44kwwk4332k...",
        ".k4kwWWwk332k...", ".k3kwWWwk322k...", ".k333wwk3221k...", "..k33333222k....", "..kabbbbbbak....", ".kabccccccbak...", ".kaabbbbbbaak...", "..kkkkkkkkkk...."],
        dict(tones(outline=(26, 29, 42), main=(98, 110, 138), abcde=(176, 44, 48)), w=(90, 150, 240, 255), W=(206, 232, 255, 255))))


def main():
    base = read(f"{D}/worldgen/biome/crystal_forest.json")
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
            tag_add("minecraft/tags/block/mineable/pickaxe.json", f"mimod:{b}")
        if rock:
            loot(rock)
        tag_add("minecraft/tags/block/needs_iron_tool.json", f"mimod:{ore}")
    drops = {"lodestone_brute": ("mimod:magnetite_shard", "minecraft:raw_iron"), "toxic_crawler": ("mimod:toxic_crystal", "minecraft:slime_ball"),
             "primal_stalker": ("minecraft:leather", "minecraft:bone"), "raptor": ("minecraft:chicken", "minecraft:bone")}
    for mob, (first, second) in drops.items():
        w(f"{D}/loot_table/entities/{mob}.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": item, "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 0, "max": 2}},
            {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]}]}
            for item in (first, second)]})
    shaped("magnetic_gauntlet", ["MMM", "ILI", " I "], {"M": "mimod:magnetite_shard", "I": "minecraft:iron_ingot", "L": "minecraft:leather"})
    shaped("toxic_flask", ["T", "B"], {"T": "mimod:toxic_crystal", "B": "minecraft:glass_bottle"})
    shaped("raptor_egg", ["AAA", "AEA", "AAA"], {"A": "mimod:amber", "E": "minecraft:egg"})
    lang({"biome.mimod.magnetic_caves": "Cuevas imantadas", "biome.mimod.toxic_caves": "Cuevas tóxicas", "biome.mimod.primal_caves": "Cuevas primitivas",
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
    textures()


if __name__ == "__main__":
    main()
