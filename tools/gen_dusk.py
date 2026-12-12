"""Bosque del Ocaso (dimensión mimod:dusk_forest): genera dimensión, biomas, rasgos, bloques, botines, recetas y textos.
Se ejecuta con `cd tools && python3 gen_dusk.py` (idempotente)."""
import json, os, collections

RES = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
D, A = os.path.join(RES, "data", "mimod"), os.path.join(RES, "assets", "mimod")
LANG = {}


def w(rel, obj, base=D):
    path = os.path.join(base, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        f.write(json.dumps(obj, indent=2, ensure_ascii=False) + "\n")


def drop_self(name):
    w(f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": f"mimod:{name}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def entity_loot(name, entries):
    w(f"loot_table/entities/{name}.json", {"type": "minecraft:entity", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": item, "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]}]}
        for item, lo, hi in entries]})


def spawn_egg(name, es, egg_es):
    w(f"models/item/{name}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"}, A)
    LANG[f"entity.mimod.{name}"] = es
    LANG[f"item.mimod.{name}_spawn_egg"] = egg_es


def item_model(name, parent="minecraft:item/generated"):
    w(f"models/item/{name}.json", {"parent": parent, "textures": {"layer0": f"mimod:item/{name}"}}, A)


# ------------------------------------------------------------------ dimensión y biomas
STEPS = 11
# Orden global de rasgos por paso: todos los biomas los usan en este mismo orden (si no, «feature order cycle»).
ORDER = {
    1: ["minecraft:lake_lava_underground"],
    2: ["minecraft:forest_rock"],
    4: ["mimod:naga_altar", "mimod:dusk_lich_altar", "mimod:hydra_altar", "mimod:snow_queen_altar"],
    6: ["minecraft:ore_dirt", "minecraft:ore_gravel", "minecraft:ore_coal_upper", "minecraft:ore_coal_lower", "minecraft:ore_iron_upper",
        "minecraft:ore_iron_middle", "minecraft:ore_iron_small", "minecraft:ore_gold", "minecraft:ore_redstone", "minecraft:ore_diamond",
        "minecraft:ore_lapis", "minecraft:ore_copper"],
    8: ["minecraft:spring_water"],
    9: ["minecraft:dark_forest_vegetation", "minecraft:trees_swamp", "minecraft:trees_snowy", "minecraft:trees_old_growth_spruce_taiga",
        "minecraft:patch_waterlily", "minecraft:patch_grass_forest", "minecraft:brown_mushroom_normal", "minecraft:red_mushroom_normal",
        "mimod:copper_berry_bush_patch", "mimod:iron_berry_bush_patch"],
    10: ["minecraft:freeze_top_layer"],
}
COMMON = {"minecraft:lake_lava_underground", "minecraft:spring_water", "minecraft:freeze_top_layer", *ORDER[6]}


def features(*extra):
    chosen = COMMON | set(extra)
    return [[f for f in ORDER.get(i, []) if f in chosen] for i in range(STEPS)]


def spawn(t, weight, lo, hi):
    return {"type": t, "weight": weight, "minCount": lo, "maxCount": hi}


def biome(name, es, temp, downfall, sky, fog, water, grass, feats, creatures, monsters, ambient=(), particle=None):
    effects = {"sky_color": sky, "fog_color": fog, "water_color": water, "water_fog_color": water, "grass_color": grass,
               "foliage_color": grass, "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}}
    if particle:
        effects["particle"] = {"options": {"type": particle}, "probability": 0.006}
    w(f"worldgen/biome/{name}.json", {
        "has_precipitation": True, "temperature": temp, "downfall": downfall, "creature_spawn_probability": 0.1, "effects": effects,
        "spawners": {"monster": list(monsters), "creature": list(creatures), "ambient": list(ambient), "axolotls": [],
                     "underground_water_creature": [], "water_creature": [], "water_ambient": [], "misc": []},
        "spawn_costs": {}, "carvers": {"air": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"]},
        "features": feats})
    LANG[f"biome.mimod.{name}"] = es


def dimension():
    undead = [spawn("minecraft:zombie", 80, 2, 4), spawn("minecraft:skeleton", 80, 2, 4), spawn("minecraft:spider", 60, 1, 3)]
    fireflies = [spawn("mimod:firefly", 20, 3, 6)]
    biome("dusk_woods", "Bosque del Ocaso", 0.6, 0.6, 0x7A5A9A, 0x8A6A8A, 0x3A4A7A, 0x4A7A3A,
          features("minecraft:dark_forest_vegetation", "minecraft:patch_grass_forest", "minecraft:brown_mushroom_normal",
                   "minecraft:red_mushroom_normal", "mimod:copper_berry_bush_patch", "mimod:iron_berry_bush_patch", "mimod:naga_altar"),
          [spawn("mimod:deer", 10, 2, 4), spawn("mimod:squirrel", 10, 1, 3), spawn("mimod:raven", 6, 2, 4), spawn("mimod:boar", 5, 2, 3)],
          undead, fireflies)
    biome("dusk_ruins", "Ruinas del Ocaso", 0.5, 0.4, 0x5A4A7A, 0x6A5A7A, 0x3A3A6A, 0x5A6A3A,
          features("minecraft:forest_rock", "minecraft:trees_old_growth_spruce_taiga", "minecraft:patch_grass_forest", "mimod:dusk_lich_altar"),
          [spawn("mimod:raven", 10, 2, 5)], undead + [spawn("minecraft:witch", 10, 1, 1)], fireflies, "minecraft:ash")
    biome("dusk_swamp", "Pantano del Ocaso", 0.8, 0.9, 0x6A6A5A, 0x5A6A4A, 0x3A5A3A, 0x4A5A2A,
          features("minecraft:trees_swamp", "minecraft:patch_waterlily", "minecraft:patch_grass_forest", "minecraft:brown_mushroom_normal",
                   "mimod:iron_berry_bush_patch", "mimod:hydra_altar"),
          [spawn("minecraft:frog", 10, 2, 4), spawn("mimod:raven", 4, 1, 2)], undead + [spawn("minecraft:slime", 40, 1, 3)], fireflies)
    biome("dusk_glacier", "Glaciar del Ocaso", -0.6, 0.5, 0x8A9ACA, 0xB0B8D8, 0x3A5ACA, 0x6A8A7A,
          features("minecraft:trees_snowy", "mimod:snow_queen_altar"),
          [spawn("mimod:penguin", 12, 3, 6), spawn("minecraft:polar_bear", 2, 1, 2)], [spawn("minecraft:stray", 80, 2, 4), spawn("minecraft:spider", 40, 1, 2)],
          particle="minecraft:snowflake")

    def point(name, temp, humid, weird):
        return {"biome": f"mimod:{name}", "parameters": {"temperature": temp, "humidity": humid, "continentalness": [-1.0, 1.0],
                                                         "erosion": [-1.0, 1.0], "weirdness": weird, "depth": 0.0, "offset": 0.0}}
    w("dimension/dusk_forest.json", {"type": "mimod:dusk_forest_type", "generator": {
        "type": "minecraft:noise", "settings": "minecraft:overworld", "biome_source": {"type": "minecraft:multi_noise", "biomes": [
            point("dusk_woods", [-0.3, 1.0], [-1.0, 0.35], [-1.0, 0.5]),
            point("dusk_ruins", [-0.3, 1.0], [-1.0, 0.35], [0.5, 1.0]),
            point("dusk_swamp", [-0.3, 1.0], [0.35, 1.0], [-1.0, 1.0]),
            point("dusk_glacier", [-1.0, -0.3], [-1.0, 1.0], [-1.0, 1.0])]}}})
    w("dimension_type/dusk_forest_type.json", {
        "ambient_light": 0.05, "bed_works": True, "coordinate_scale": 1.0, "effects": "minecraft:overworld", "fixed_time": 12600,
        "has_ceiling": False, "has_raids": False, "has_skylight": True, "height": 384, "infiniburn": "#minecraft:infiniburn_overworld",
        "logical_height": 384, "min_y": -64, "monster_spawn_block_light_limit": 0,
        "monster_spawn_light_level": {"type": "minecraft:uniform", "max_inclusive": 7, "min_inclusive": 0},
        "natural": True, "piglin_safe": False, "respawn_anchor_works": False, "ultrawarm": False})
    LANG["dimension.mimod.dusk_forest"] = "Bosque del Ocaso"
    # portal
    w("tags/block/dusk_portal_frame.json", {"values": ["minecraft:moss_block", "minecraft:mossy_stone_bricks"]})
    w("blockstates/dusk_portal.json", {"variants": {"axis=x": {"model": "mimod:block/dusk_portal_ns"},
                                                    "axis=z": {"model": "mimod:block/dusk_portal_ew"}}}, A)
    for suffix in ("ns", "ew"):
        with open(os.path.join(A, f"models/block/sea_portal_{suffix}.json")) as f:
            model = json.load(f)
        w(f"models/block/dusk_portal_{suffix}.json", json.loads(json.dumps(model).replace("sea_portal", "dusk_portal")), A)
    LANG["block.mimod.dusk_portal"] = "Portal del Ocaso"
    w("advancement/dusk_forest.json", {
        "display": {"icon": {"id": "minecraft:glow_berries"}, "title": {"translate": "advancements.mimod.dusk_forest.title"},
                    "description": {"translate": "advancements.mimod.dusk_forest.description"}, "frame": "goal",
                    "show_toast": True, "announce_to_chat": True, "hidden": False},
        "criteria": {"k": {"trigger": "minecraft:changed_dimension", "conditions": {"to": "mimod:dusk_forest"}}},
        "parent": "mimod:root", "rewards": {"experience": 100, "loot": ["mimod:advancement/dusk_forest"]}})
    w("loot_table/advancement/dusk_forest.json", {"type": "minecraft:advancement_reward", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": "mimod:jerky", "functions": [{"function": "minecraft:set_count", "count": 6}]}]}]})
    LANG["advancements.mimod.dusk_forest.title"] = "Atardecer eterno"
    LANG["advancements.mimod.dusk_forest.description"] = "Entra en el Bosque del Ocaso (marco de musgo + bayas luminosas)"
    with open(os.path.join(D, "loot_table/chests/treasure_sea_abyss.json")) as f:
        treasure = json.load(f)
    w("loot_table/chests/treasure_dusk_forest.json", json.loads(json.dumps(treasure)
        .replace("minecraft:heart_of_the_sea", "minecraft:glow_berries").replace("minecraft:nautilus_shell", "mimod:copper_nugget")))


# ------------------------------------------------------------------ granja y fauna
def patch(name, block, chance, tries=10):
    w(f"worldgen/configured_feature/{name}.json", {"type": "minecraft:random_patch", "config": {"tries": tries, "xz_spread": 5, "y_spread": 2,
        "feature": {"feature": {"type": "minecraft:simple_block", "config": {"to_place": {"type": "minecraft:simple_state_provider",
            "state": block}}}, "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
                {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}, {"type": "minecraft:would_survive", "state": block}]}}]}}})
    w(f"worldgen/placed_feature/{name}.json", {"feature": f"mimod:{name}", "placement": [
        {"type": "minecraft:rarity_filter", "chance": chance}, {"type": "minecraft:in_square"},
        {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING_NO_LEAVES"}, {"type": "minecraft:biome"}]})


def farm():
    for metal, es in (("copper", "cobre"), ("iron", "hierro")):
        name = f"{metal}_berry_bush"
        w(f"blockstates/{name}.json", {"variants": {f"age={a}": {"model": f"mimod:block/{name}" + ("_ripe" if a == 3 else "_young" if a == 0 else "")}
                                                    for a in range(4)}}, A)
        for suffix in ("", "_ripe", "_young"):
            w(f"models/block/{name}{suffix}.json", {"parent": "minecraft:block/cross", "textures": {"cross": f"mimod:block/{name}{suffix}"}}, A)
        w(f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"mimod:block/{name}_ripe"}}, A)
        drop_self(name)
        patch(f"{name}_patch", {"Name": f"mimod:{name}", "Properties": {"age": "3"}}, 6 if metal == "copper" else 8, 6)
        LANG[f"block.mimod.{name}"] = f"Arbusto de bayas de {es}"
    item_model("copper_nugget")
    item_model("jerky")
    LANG["item.mimod.copper_nugget"] = "Pepita de cobre"
    LANG["item.mimod.jerky"] = "Cecina"
    w("recipe/copper_ingot_from_nuggets.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["NNN", "NNN", "NNN"],
        "key": {"N": {"item": "mimod:copper_nugget"}}, "result": {"id": "minecraft:copper_ingot", "count": 1}})
    w("recipe/copper_nugget.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [{"item": "minecraft:copper_ingot"}], "result": {"id": "mimod:copper_nugget", "count": 9}})
    # tendedero: dos postes y un travesaño
    wood = "minecraft:block/spruce_planks"
    posts = [{"from": [0, 0, 7], "to": [2, 16, 9]}, {"from": [14, 0, 7], "to": [16, 16, 9]}, {"from": [2, 13, 7.5], "to": [14, 14, 8.5]},
             {"from": [2, 3, 7.5], "to": [14, 4, 8.5]}]
    for e in posts:
        e["faces"] = {f: {"texture": "#wood"} for f in ("north", "south", "east", "west", "up", "down")}
    w("models/block/drying_rack.json", {"textures": {"wood": wood, "particle": wood}, "elements": posts}, A)
    w("blockstates/drying_rack.json", {"variants": {f"facing={d}": {"model": "mimod:block/drying_rack", **({"y": r} if r else {})}
                                                    for d, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}, A)
    w("models/item/drying_rack.json", {"parent": "mimod:block/drying_rack"}, A)
    drop_self("drying_rack")
    w("recipe/drying_rack.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["SSS", "S S"],
        "key": {"S": {"item": "minecraft:stick"}}, "result": {"id": "mimod:drying_rack", "count": 1}})
    LANG["block.mimod.drying_rack"] = "Tendedero de secado"
    # frasco de luciérnagas
    jar = [{"from": [4, 0, 4], "to": [12, 9, 12], "faces": {f: {"texture": "#jar"} for f in ("north", "south", "east", "west", "up", "down")}},
           {"from": [5, 9, 5], "to": [11, 11, 11], "faces": {f: {"texture": "#lid"} for f in ("north", "south", "east", "west", "up", "down")}}]
    w("models/block/firefly_jar.json", {"textures": {"jar": "mimod:block/firefly_jar", "lid": "minecraft:block/spruce_planks",
                                                     "particle": "mimod:block/firefly_jar"}, "elements": jar}, A)
    w("blockstates/firefly_jar.json", {"variants": {"": {"model": "mimod:block/firefly_jar"}}}, A)
    w("models/item/firefly_jar.json", {"parent": "mimod:block/firefly_jar"}, A)
    drop_self("firefly_jar")
    LANG["block.mimod.firefly_jar"] = "Frasco de luciérnagas"
    for name, es, loot in (("squirrel", "Ardilla", [("minecraft:rabbit_hide", 0, 1)]), ("penguin", "Pingüino", [("minecraft:feather", 0, 2), ("minecraft:cod", 0, 1)]),
                           ("raven", "Cuervo", [("minecraft:feather", 1, 2)]), ("firefly", "Luciérnaga", [("minecraft:glow_berries", 0, 1)])):
        spawn_egg(name, es, f"Huevo de {es.lower()}")
        entity_loot(name, loot)


BOSSES = [("naga", "Naga", "dusk_woods"), ("dusk_lich", "Liche del Ocaso", "dusk_ruins"), ("minotaur_king", "Rey minotauro", None),
          ("hydra", "Hidra", "dusk_swamp"), ("snow_queen", "Reina de las nieves", "dusk_glacier")]
BOSS_LOOT = {"naga": [("mimod:naga_scale", 6, 10)], "dusk_lich": [("mimod:lich_scepter", 1, 1), ("mimod:labyrinth_key", 1, 1), ("minecraft:ender_pearl", 2, 4)],
             "minotaur_king": [("mimod:chain_ball", 1, 1), ("minecraft:gold_ingot", 4, 8)], "hydra": [("mimod:death_tome", 1, 1), ("minecraft:diamond", 2, 4)],
             "snow_queen": [("mimod:frost_scepter", 1, 1), ("minecraft:diamond", 3, 6), ("minecraft:blue_ice", 4, 8)]}


def bosses():
    for name, es, biome in BOSSES:
        spawn_egg(name, es, f"Huevo de {es[0].lower() + es[1:]}")
        entity_loot(name, BOSS_LOOT[name] + [(f"mimod:{name}_trophy", 1, 1)])
        # trofeo: busto sobre peana
        tex = f"mimod:block/{name}_trophy"
        faces = lambda t: {f: {"texture": t} for f in ("north", "south", "east", "west", "up", "down")}
        w(f"models/block/{name}_trophy.json", {"textures": {"head": tex, "base": "minecraft:block/polished_deepslate", "particle": tex},
            "elements": [{"from": [3, 0, 3], "to": [13, 2, 13], "faces": faces("#base")},
                         {"from": [4, 2, 4], "to": [12, 10, 12], "faces": faces("#head")}]}, A)
        w(f"blockstates/{name}_trophy.json", {"variants": {f"facing={d}": {"model": f"mimod:block/{name}_trophy", **({"y": r} if r else {})}
                                                         for d, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}, A)
        w(f"models/item/{name}_trophy.json", {"parent": f"mimod:block/{name}_trophy"}, A)
        drop_self(f"{name}_trophy")
        LANG[f"block.mimod.{name}_trophy"] = f"Trofeo: {es}"
        if biome is None:
            continue
        altar = f"{name}_altar"
        for used in (False, True):
            w(f"models/block/{altar}{'_used' if used else ''}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
                "top": f"mimod:block/{altar}_top{'_used' if used else ''}", "side": "mimod:block/dusk_altar_side", "bottom": "minecraft:block/mossy_stone_bricks"}}, A)
        w(f"blockstates/{altar}.json", {"variants": {"used=false": {"model": f"mimod:block/{altar}"}, "used=true": {"model": f"mimod:block/{altar}_used"}}}, A)
        w(f"models/item/{altar}.json", {"parent": f"mimod:block/{altar}"}, A)
        w(f"loot_table/blocks/{altar}.json", {"type": "minecraft:block", "pools": []})
        w(f"worldgen/configured_feature/{altar}.json", {"type": "minecraft:simple_block", "config": {"to_place": {
            "type": "minecraft:simple_state_provider", "state": {"Name": f"mimod:{altar}", "Properties": {"used": "false"}}}}})
        w(f"worldgen/placed_feature/{altar}.json", {"feature": f"mimod:{altar}", "placement": [
            {"type": "minecraft:rarity_filter", "chance": 28}, {"type": "minecraft:in_square"},
            {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING_NO_LEAVES"},
            {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}},
            {"type": "minecraft:biome"}]})
        LANG[f"block.mimod.{altar}"] = f"Altar: {es}"
    spawn_egg("ice_shield", "Escudo de hielo", "Huevo de escudo de hielo")
    entity_loot("ice_shield", [("minecraft:packed_ice", 0, 1)])
    spawn_egg("minotaur", "Minotauro", "Huevo de minotauro")
    entity_loot("minotaur", [("minecraft:beef", 1, 3), ("minecraft:leather", 0, 2)])
    for name, parent in (("naga_scale", "generated"), ("labyrinth_key", "generated"), ("lich_scepter", "handheld"), ("death_tome", "generated"),
                         ("frost_scepter", "handheld"), ("chain_ball", "handheld")):
        item_model(name, "minecraft:item/" + parent)
    item_model("dusk_crown_ring")
    LANG.update({
        "item.mimod.naga_scale": "Escama de naga", "item.mimod.labyrinth_key": "Llave del laberinto",
        "item.mimod.lich_scepter": "Cetro del liche", "item.mimod.death_tome": "Tomo de muerte",
        "item.mimod.frost_scepter": "Cetro de escarcha", "item.mimod.chain_ball": "Bola de cadena",
        "tooltip.mimod.lich_charged": "Clic derecho: rayo arcano",
        "tooltip.mimod.death_charged": "Clic derecho: roba vida",
        "tooltip.mimod.frost_charged": "Clic derecho: rayo helado que congela",
        "tooltip.mimod.charges": "Cargas: %s / %s (recarga en el yunque con escamas de naga)",
        "tooltip.mimod.chain_ball": "Clic derecho: barrido que golpea todo lo que tienes delante",
        "dusk.mimod.altar_used": "El altar está apagado",
        "dusk.mimod.shielded": "Los escudos de hielo la protegen: rómpelos primero",
        "dusk.mimod.key_wrong_place": "La llave solo funciona en el Bosque del Ocaso",
        "dusk.mimod.labyrinth_enter": "Entras en el laberinto del minotauro. Su rey espera en lo más hondo",
        "dusk.mimod.no_charges": "Sin cargas",
        "item.mimod.dusk_crown_ring": "Anillo de la corona del ocaso",
        "story.mimod.dusk_forest_0": "Dicen que tras un marco de musgo el sol nunca termina de ponerse. Enciéndelo con bayas luminosas y entra en el Bosque del Ocaso.",
        "story.mimod.dusk_forest_1": "Una serpiente gigante guarda el bosque. Busca su altar entre los árboles y vence a la naga.",
        "story.mimod.dusk_forest_2": "Las ruinas rechazan a quien no venció a la naga. Ahora puedes entrar: despierta al liche del ocaso en su altar.",
        "story.mimod.dusk_forest_3": "El liche guardaba la llave del laberinto. Úsala en el bosque y derrota al rey minotauro en su centro.",
        "story.mimod.dusk_forest_4": "El pantano ya no te envenena. En él duerme la hidra: corta sus cabezas y quema los muñones para que no vuelvan a crecer.",
        "story.mimod.dusk_forest_5": "Solo queda el glaciar. Rompe los escudos de hielo de la reina de las nieves y vence a la última guardiana.",
    })


def lang():
    path = os.path.join(A, "lang", "es_es.json")
    with open(path) as f:
        d = json.load(f, object_pairs_hook=collections.OrderedDict)
    d.update(LANG)
    with open(path, "w") as f:
        f.write(json.dumps(d, indent=2, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    dimension()
    farm()
    bosses()
    LANG.update({
        "dusk.mimod.locked": "Una fuerza antigua te rechaza: vence antes a %s",
        "dusk.mimod.unlocked": "Se abre el camino hacia %s",
        "dusk.mimod.completed": "Has vencido a todos los guardianes del Bosque del Ocaso",
    })
    lang()
