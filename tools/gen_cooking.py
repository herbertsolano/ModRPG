"""Cocina (ideas de Farmer's Delight): JSON, recetas, y textos (los dibujos, en gen_items.py). Idempotente."""
from res import *

FACES = ("north", "south", "east", "west", "up", "down")


def box(a, b, tex):
    return {"from": a, "to": b, "faces": {f: {"texture": tex} for f in FACES}}


def main():
    simple("cutting_board", {"parent": "minecraft:block/block", "textures": {"particle": "minecraft:block/stripped_oak_log", "w": "minecraft:block/stripped_oak_log"},
                                 "elements": [box([1, 0, 2], [15, 1, 14], "#w")]})
    simple("cooking_pot", {"parent": "minecraft:block/block", "textures": {"particle": "minecraft:block/iron_block", "i": "minecraft:block/iron_block",
                                                                              "s": "minecraft:block/water_still", "h": "minecraft:block/dark_oak_planks"},
                               "elements": [box([2, 0, 2], [14, 1, 14], "#i"), box([2, 1, 2], [14, 9, 3], "#i"), box([2, 1, 13], [14, 9, 14], "#i"),
                                            box([2, 1, 3], [3, 9, 13], "#i"), box([13, 1, 3], [14, 9, 13], "#i"),
                                            {"from": [3, 7, 3], "to": [13, 7, 13], "faces": {"up": {"texture": "#s", "tintindex": 0}}},
                                            box([0, 7, 7], [2, 8, 9], "#h"), box([14, 7, 7], [16, 8, 9], "#h")]})
    for name in ("cutting_board", "cooking_pot"):
        loot(name)
    tag_add("minecraft/tags/block/mineable/axe.json", "mimod:cutting_board")
    tag_add("minecraft/tags/block/mineable/pickaxe.json", "mimod:cooking_pot")
    for raw in ("beef_patty", "bacon", "chicken_cuts", "fish_fillet"):
        cook(raw, "cooked_" + raw)
    shapeless("burger", ["minecraft:bread", "mimod:cooked_beef_patty", "minecraft:carrot"])
    shaped("cutting_board", ["S", "P"], {"S": "minecraft:stick", "P": "#minecraft:wooden_slabs"})
    shaped("cooking_pot", ["I I", "IWI", "III"], {"I": "minecraft:iron_ingot", "W": "minecraft:water_bucket"})
    lang({"block.mimod.cutting_board": "Tabla de cortar", "block.mimod.cooking_pot": "Olla", "item.mimod.beef_patty": "Carne picada",
              "item.mimod.bacon": "Beicon", "item.mimod.chicken_cuts": "Trozos de pollo", "item.mimod.fish_fillet": "Filete de pescado",
              "item.mimod.cooked_beef_patty": "Hamburguesa a la plancha", "item.mimod.cooked_bacon": "Beicon frito", "item.mimod.cooked_chicken_cuts": "Pollo asado en trozos",
              "item.mimod.cooked_fish_fillet": "Filete de pescado frito", "item.mimod.burger": "Hamburguesa", "item.mimod.beef_stew": "Estofado de ternera",
              "item.mimod.chicken_soup": "Sopa de pollo", "item.mimod.fish_stew": "Guiso de pescado", "item.mimod.bacon_and_eggs": "Huevos con beicon",
              "pot.mimod.cold": "La olla necesita fuego debajo (hoguera, fuego, magma o lava).",
              "pot.mimod.no_recipe": "Con estos ingredientes no sale ningún guiso.", "pot.mimod.servings": "Quedan %s raciones de %s (usa un cuenco).",
              "pot.mimod.contents": "Olla: %s/%s — %s"})


if __name__ == "__main__":
    main()
