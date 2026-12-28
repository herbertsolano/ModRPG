"""Viñedos y bebidas: JSON, recetas, textos y texturas de marcador. Idempotente (PYTHONHASHSEED=0)."""
from res import *

RED, WHITE, LEAF, WOOD = (130, 30, 80), (170, 200, 80), (70, 130, 45), (130, 95, 55)
DRINKS = {"red_wine": ("Vino tinto", (120, 20, 50)), "white_wine": ("Vino blanco", (235, 220, 130)), "cider": ("Sidra", (225, 160, 50)),
          "beer": ("Cerveza", (215, 140, 30)), "mead": ("Hidromiel", (245, 180, 40)), "berry_liqueur": ("Licor de bayas", (190, 25, 45)),
          "glow_wine": ("Vino luminoso", (255, 190, 80)), "corn_chicha": ("Chicha de maíz", (240, 215, 100))}


def panel(tex, z0, z1):
    """Lámina vertical que ocupa el ancho del bloque."""
    return {"from": [0, 0, z0], "to": [16, 16, z1], "faces": {"north": {"texture": tex}, "south": {"texture": tex}}}


def bunch(x, y):
    """Racimos: tres triángulos de uvas."""
    return any(0 <= y - cy < 5 and abs(x - cx) <= (4 - (y - cy)) // 2 for cx, cy in ((3, 3), (11, 2), (7, 9)))


def vine(stage, fruit):
    def fn(x, y, r):
        if fruit and bunch(x, y):
            return shade(fruit, r, 22)
        if y < 16 - 6 * (stage + 1):
            return None
        if abs(x - (7 + (y // 3) % 3)) < 1:
            return shade((95, 70, 40), r, 10)
        return shade(LEAF, r, 22) if r.random() < 0.28 + 0.14 * stage else None
    return fn


def bottle(color):
    def fn(x, y, r):
        if y < 3:
            return shade((150, 110, 70), r, 10) if 7 <= x <= 8 and y > 0 else None
        half = 1 if y < 7 else 3
        d = abs(x - 7.5)
        if y > 14 or d > half + 0.5:
            return None
        if d > half - 0.5 or y == 14:
            return (60, 80, 60, 255)
        if 9 <= y <= 11:
            return shade((235, 225, 200), r, 8)
        return shade(color, r, 12)
    return fn


def main():
    # enrejado: la celosía y, encima, la vid según uva y edad
    w(f"{A}/models/block/trellis.json", {"parent": "minecraft:block/block", "textures": {"particle": "mimod:block/trellis", "t": "mimod:block/trellis"},
                                         "elements": [panel("#t", 7.5, 8.5)]})
    w(f"{A}/models/item/trellis.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "mimod:block/trellis"}})
    vines = {"0": ("grape_vine_0", 0, None), "1": ("grape_vine_1", 1, None), "2": ("grape_vine_2", 2, (110, 160, 60)),
             "red": ("grape_vine_red", 2, RED), "white": ("grape_vine_white", 2, WHITE)}
    parts = []
    for axis, y in (("x", 0), ("z", 90)):
        parts.append({"when": {"axis": axis}, "apply": {"model": "mimod:block/trellis", "y": y}})
        for key, (name, stage, fruit) in vines.items():
            when = {"axis": axis, "grape": "red|white", "age": key} if key.isdigit() else {"axis": axis, "grape": key, "age": "3"}
            parts.append({"when": when, "apply": {"model": f"mimod:block/{name}", "y": y}})
    for name, stage, fruit in vines.values():
        w(f"{A}/models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {"particle": f"mimod:block/{name}", "v": f"mimod:block/{name}"},
                                            "elements": [panel("#v", 6.5, 9.5)]})
        texture("block/" + name, vine(stage, fruit))
    w(f"{A}/blockstates/trellis.json", {"multipart": parts})
    texture("block/trellis", lambda x, y, r: shade(WOOD, r, 14) if x in (0, 15) or (x + y) % 8 == 0 or (x - y) % 8 == 0 else None)
    # barril de crianza
    side, ends = "minecraft:block/barrel_side", "minecraft:block/barrel_bottom"
    for name, top in (("wine_barrel", "wine_barrel_open"), ("wine_barrel_sealed", "wine_barrel_top")):
        w(f"{A}/models/block/{name}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": f"mimod:block/{top}", "bottom": ends, "side": side}})
    w(f"{A}/models/item/wine_barrel.json", {"parent": "mimod:block/wine_barrel_sealed"})
    w(f"{A}/blockstates/wine_barrel.json", {"variants": {"sealed=false": {"model": "mimod:block/wine_barrel"}, "sealed=true": {"model": "mimod:block/wine_barrel_sealed"}}})
    rim = lambda x, y: x in (0, 15) or y in (0, 15)
    texture("block/wine_barrel_open", lambda x, y, r: shade((90, 62, 34) if rim(x, y) else (105, 25, 60), r, 12))
    texture("block/wine_barrel_top", lambda x, y, r: shade((90, 62, 34) if rim(x, y) else (200, 170, 120) if (x - 7.5) ** 2 + (y - 7.5) ** 2 < 5
                                                                   else (110, 80, 45) if x % 4 == 0 else (140, 104, 62), r, 9))
    # vides silvestres
    for color, fruit in (("red", RED), ("white", WHITE)):
        name = f"wild_{color}_vine"
        texture("block/" + name, vine(1.5, fruit))
        w(f"{D}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
            {"type": "minecraft:item", "name": f"mimod:{color}_grapes", "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 3}}]}]}]})
        w(f"{D}/worldgen/configured_feature/{name}.json", {"type": "minecraft:random_patch", "config": {"tries": 16, "xz_spread": 4, "y_spread": 2, "feature": {
            "feature": {"type": "minecraft:simple_block", "config": {"to_place": {"type": "minecraft:simple_state_provider", "state": {"Name": f"mimod:{name}"}}}},
            "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
                {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
                {"type": "minecraft:matching_block_tag", "offset": [0, -1, 0], "tag": "minecraft:dirt"}]}}]}}})
        w(f"{D}/worldgen/placed_feature/{name}.json", {"feature": f"mimod:{name}", "placement": [{"type": "minecraft:rarity_filter", "chance": 40},
            {"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}, {"type": "minecraft:biome"}]})
        texture(f"item/{color}_grapes", lambda x, y, r, c=fruit: shade((95, 70, 40), r, 8) if y < 4 and x in (7, 8) else
                    shade(c, r, 26) if 4 <= y <= 14 and abs(x - 7.5) <= (15 - y) / 2 + 0.5 else None)
    for name in ("trellis", "wine_barrel"):
        loot(name)
        tag_add("minecraft/tags/block/mineable/axe.json", f"mimod:{name}")
    # al romper un enrejado plantado se recupera la uva
    path = f"{D}/loot_table/blocks/trellis.json"
    table = read(path)
    for color in ("red", "white"):
        table["pools"].append({"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"mimod:{color}_grapes"}], "conditions": [
            {"condition": "minecraft:block_state_property", "block": "mimod:trellis", "properties": {"grape": color}}]})
    w(path, table)
    for name, (_, color) in DRINKS.items():
        texture("item/" + name, bottle(color))
    shaped("trellis", ["S S", " T ", "S S"], {"S": "minecraft:stick", "T": "minecraft:string"}, 4)
    shaped("wine_barrel", ["PIP", "PBP", "PIP"], {"P": "#minecraft:planks", "I": "minecraft:iron_ingot", "B": "minecraft:barrel"})
    lang({"block.mimod.trellis": "Enrejado", "block.mimod.wine_barrel": "Barril de crianza", "block.mimod.wild_red_vine": "Vid silvestre tinta",
              "block.mimod.wild_white_vine": "Vid silvestre blanca", "item.mimod.red_grapes": "Uvas tintas", "item.mimod.white_grapes": "Uvas blancas",
              "vintage.mimod.0": "Joven", "vintage.mimod.1": "Crianza", "vintage.mimod.2": "Reserva", "vintage.mimod.3": "Gran reserva",
              "winery.mimod.needs_soil": "La vid se planta en un enrejado puesto sobre tierra; después trepa a los de al lado.",
              "winery.mimod.empty": "Barril vacío: echa %s frutos iguales y ciérralo con azúcar.",
              "winery.mimod.filling": "%s: %s/%s. Cuando esté lleno, ciérralo con azúcar.",
              "winery.mimod.fermenting": "%s: fermentando%s", "winery.mimod.ready": "%s (%s): quedan %s botellas%s",
              "winery.mimod.next": " · %s días para %s"})
    lang({f"item.mimod.{k}": v[0] for k, v in DRINKS.items()})


if __name__ == "__main__":
    main()
