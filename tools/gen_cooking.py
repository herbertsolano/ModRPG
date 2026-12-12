"""Cocina (ideas de Farmer's Delight): JSON, recetas, textos y texturas de marcador. Idempotente."""
import json, os, random
from PIL import Image
import gen_ecology as eco

A, D, w = eco.A, eco.D, eco.w
FACES = ("north", "south", "east", "west", "up", "down")


def box(a, b, tex):
    return {"from": a, "to": b, "faces": {f: {"texture": tex} for f in FACES}}


def main():
    eco.simple("cutting_board", {"parent": "minecraft:block/block", "textures": {"particle": "minecraft:block/stripped_oak_log", "w": "minecraft:block/stripped_oak_log"},
                                 "elements": [box([1, 0, 2], [15, 1, 14], "#w")]})
    eco.simple("cooking_pot", {"parent": "minecraft:block/block", "textures": {"particle": "minecraft:block/iron_block", "i": "minecraft:block/iron_block",
                                                                              "s": "minecraft:block/water_still", "h": "minecraft:block/dark_oak_planks"},
                               "elements": [box([2, 0, 2], [14, 1, 14], "#i"), box([2, 1, 2], [14, 9, 3], "#i"), box([2, 1, 13], [14, 9, 14], "#i"),
                                            box([2, 1, 3], [3, 9, 13], "#i"), box([13, 1, 3], [14, 9, 13], "#i"),
                                            {"from": [3, 7, 3], "to": [13, 7, 13], "faces": {"up": {"texture": "#s", "tintindex": 0}}},
                                            box([0, 7, 7], [2, 8, 9], "#h"), box([14, 7, 7], [16, 8, 9], "#h")]})
    for name in ("cutting_board", "cooking_pot"):
        eco.drop_self(name)
    eco.tag_add("minecraft/tags/block/mineable/axe.json", "mimod:cutting_board")
    eco.tag_add("minecraft/tags/block/mineable/pickaxe.json", "mimod:cooking_pot")
    colors = {"beef_patty": (200, 70, 70), "bacon": (230, 130, 130), "chicken_cuts": (240, 190, 170), "fish_fillet": (240, 160, 120),
              "cooked_beef_patty": (110, 60, 35), "cooked_bacon": (170, 70, 50), "cooked_chicken_cuts": (210, 150, 80), "cooked_fish_fillet": (220, 180, 120),
              "burger": (210, 150, 70), "beef_stew": (130, 70, 40), "chicken_soup": (230, 200, 120), "fish_stew": (210, 120, 70), "bacon_and_eggs": (250, 230, 150)}
    bowls = ("beef_stew", "chicken_soup", "fish_stew", "bacon_and_eggs")
    for name, c in colors.items():
        eco.flat_item(name)
        if name in bowls:
            eco.texture("item/" + name, lambda x, y, r, c=c: (eco.shade(c, r, 20) if y < 10 else eco.shade((120, 80, 45), r, 10))
                        if abs(x - 7.5) < (6.5 if y < 10 else 6.5 - (y - 9)) and 6 < y < 15 else None)
        elif name == "burger":
            eco.texture("item/burger", lambda x, y, r: eco.shade((210, 150, 70) if y < 7 or y > 11 else ((110, 60, 35) if y < 10 else (80, 170, 60)), r, 12)
                        if abs(x - 7.5) < 6.5 and 3 < y < 14 else None)
        else:
            eco.texture("item/" + name, lambda x, y, r, c=c: eco.shade(c, r, 18) if abs(x - 7.5) < 5.5 and abs(y - 8) < 3.5 + (x % 3 == 0) else None)
    R = f"{D}/recipe/"
    for raw in ("beef_patty", "bacon", "chicken_cuts", "fish_fillet"):
        for kind, time in (("smelting", 200), ("smoking", 100), ("campfire_cooking", 600)):
            w(R + f"cooked_{raw}_{kind}.json", {"type": f"minecraft:{kind}", "category": "food", "ingredient": {"item": f"mimod:{raw}"},
                                                "result": {"id": f"mimod:cooked_{raw}"}, "experience": 0.35, "cookingtime": time})
    w(R + "burger.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "minecraft:bread"}, {"item": "mimod:cooked_beef_patty"},
                          {"item": "minecraft:carrot"}], "result": {"id": "mimod:burger"}})
    w(R + "cutting_board.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["S", "P"],
                                 "key": {"S": {"item": "minecraft:stick"}, "P": {"tag": "minecraft:wooden_slabs"}}, "result": {"id": "mimod:cutting_board"}})
    w(R + "cooking_pot.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["I I", "IWI", "III"],
                               "key": {"I": {"item": "minecraft:iron_ingot"}, "W": {"item": "minecraft:water_bucket"}}, "result": {"id": "mimod:cooking_pot"}})
    lang = os.path.join(A, "lang", "es_es.json")
    L = json.load(open(lang))
    L.update({"block.mimod.cutting_board": "Tabla de cortar", "block.mimod.cooking_pot": "Olla", "item.mimod.beef_patty": "Carne picada",
              "item.mimod.bacon": "Beicon", "item.mimod.chicken_cuts": "Trozos de pollo", "item.mimod.fish_fillet": "Filete de pescado",
              "item.mimod.cooked_beef_patty": "Hamburguesa a la plancha", "item.mimod.cooked_bacon": "Beicon frito", "item.mimod.cooked_chicken_cuts": "Pollo asado en trozos",
              "item.mimod.cooked_fish_fillet": "Filete de pescado frito", "item.mimod.burger": "Hamburguesa", "item.mimod.beef_stew": "Estofado de ternera",
              "item.mimod.chicken_soup": "Sopa de pollo", "item.mimod.fish_stew": "Guiso de pescado", "item.mimod.bacon_and_eggs": "Huevos con beicon",
              "pot.mimod.cold": "La olla necesita fuego debajo (hoguera, fuego, magma o lava).",
              "pot.mimod.no_recipe": "Con estos ingredientes no sale ningún guiso.", "pot.mimod.servings": "Quedan %s raciones de %s (usa un cuenco).",
              "pot.mimod.contents": "Olla: %s/%s — %s"})
    json.dump(L, open(lang, "w"), ensure_ascii=False, indent=2)


if __name__ == "__main__":
    main()
