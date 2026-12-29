"""Viñedos y bebidas: JSON, recetas, textos y texturas. Idempotente (PYTHONHASHSEED=0)."""
import math

from res import *

RED, WHITE, LEAF, WOOD = (124, 40, 112), (184, 206, 92), (70, 130, 45), (130, 95, 55)
DRINKS = {"red_wine": ("Vino tinto", (120, 20, 50)), "white_wine": ("Vino blanco", (235, 220, 130)), "cider": ("Sidra", (225, 160, 50)),
          "beer": ("Cerveza", (215, 140, 30)), "mead": ("Hidromiel", (245, 180, 40)), "berry_liqueur": ("Licor de bayas", (190, 25, 45)),
          "glow_wine": ("Vino luminoso", (255, 190, 80)), "corn_chicha": ("Chicha de maíz", (240, 215, 100))}


def post(x, y, w, h):
    """Poste o travesaño con grosor (la textura de la celosía ya lo trae dibujado en ese sitio)."""
    side = {"uv": [x, 16 - y - h, x + w, 16 - y], "texture": "#t"}
    edge = {"uv": [0, 0, 1, 16], "texture": "#t"}
    faces = {"north": dict(side, uv=[16 - x - w, 16 - y - h, 16 - x, 16 - y]), "south": side}
    faces.update({"west": edge, "east": edge} if w == 1 else {"up": dict(side, uv=[0, 1, 16, 2]), "down": dict(side, uv=[0, 2, 16, 3])})
    return {"from": [x, y, 7], "to": [x + w, y + h, 9], "faces": faces}


def panel(tex, z0, z1):
    """Lámina vertical que ocupa el ancho del bloque."""
    return {"from": [0, 0, z0], "to": [16, 16, z1], "faces": {"north": {"texture": tex}, "south": {"texture": tex}}}


LEAVES = ([".32..", "3432.", "24331", ".2221", "..1.."], ["..23.", ".2343", "13342", "1222.", "..1.."], [".33.", "3432", "2321", ".1.."])


def grapes(img, cx, cy, fruit, rows=(3, 4, 3, 2, 1)):
    """Racimo: uvas redondas de 2×2 con brillo, por filas; las de abajo se pintan antes."""
    dark, mid, light = ramp(fruit, (0.5, 0.86, 1.2, 1, 1))[:3]
    shine = tuple((v + 255) // 2 for v in light[:3]) + (255,)
    for j in reversed(range(len(rows))):
        for i in range(rows[j]):
            x, y = int(cx - rows[j] + 2 * i + 0.5), cy + 2 * j
            draw(img, ["sm" if (i + 2 * j) % 3 == 0 else "lm", "md"], {"s": shine, "l": light, "m": mid, "d": dark}, x, y)


def foliage(img, seed, spots, leaf=LEAF):
    """Hojas lobuladas: las de atrás, en sombra; las de delante, al sol."""
    rng = random.Random(seed)
    for n, (x, y) in enumerate(spots):
        k = 0.66 + 0.5 * n / max(1, len(spots) - 1)
        shape = LEAVES[rng.randrange(3)]
        draw(img, [r[::-1] for r in shape] if rng.random() < 0.5 else shape, tones(main=tuple(v * k for v in leaf)), x - 2, y - 2)


def vine(stage, fruit, seed=5):
    """La vid sobre la celosía: retoño, media altura, llena con el fruto verde y con los racimos maduros."""
    img, rng = blank(), random.Random(seed)
    top = (11, 5, 0)[stage]
    for y in range(top, 16):
        x = 7 + round(1.6 * math.sin(y * 0.55))
        img.putpixel((x, y), (112, 82, 50, 255))
        img.putpixel((x + 1, y), (74, 52, 32, 255))
    spots = [(rng.randrange(0, 16), rng.randrange(top, 16)) for _ in range((5, 12, 22)[stage])]
    spots += [(8, top + 1)] if stage < 2 else [(1, 1), (6, 1), (11, 1), (15, 2)]
    foliage(img, seed, spots)
    if fruit:
        rows = (2, 3, 2, 1) if fruit != UNRIPE else (2, 1)
        for x, y in ((3, 4), (12, 3), (8, 8)):
            grapes(img, x, y, fruit, rows)
        foliage(img, seed + 1, [(2, 3), (13, 2), (7, 7)])
    return img


def bush(fruit):
    """Vid silvestre: mata baja que sale del suelo, con dos racimos."""
    img = blank()
    for x0, lean in ((5, -0.25), (8, 0.05), (10, 0.3)):
        for y in range(5, 16):
            img.putpixel((round(x0 + (15 - y) * lean), y), (112, 82, 50, 255) if y % 3 else (74, 52, 32, 255))
    foliage(img, 21, [(4, 12), (11, 12), (8, 10), (2, 8), (13, 8), (6, 7), (10, 6), (3, 5), (12, 4), (8, 3), (5, 3)])
    grapes(img, 4, 8, fruit, (2, 3, 2, 1))
    grapes(img, 11, 7, fruit, (3, 3, 2, 1))
    foliage(img, 22, [(4, 7), (11, 6), (8, 5)])
    return img


BOTTLE = ["......kffk......", "......kFfk......", "......kFfk......", "......kgGk......", "......kgGk......", ".....kkgGkk.....", "....kgG44Ggk....", "....kG4432gk....",
          "....kLLLLLLk....", "....kLLvvLlk....", "....kLvVVvlk....", "....kLLvvLlk....", "....kllllllk....", "....kG4322gk....", "....kg3221gk....", ".....kkkkkk....."]
FLUTE = [".......kk.......", "......kFfk......", "......kFfk......", "......kGgk......", "......kGgk......", "......kGgk......", ".....kG44gk.....", ".....kG43gk.....",
         ".....k5443k.....", ".....kLLLlk.....", ".....kLvvlk.....", ".....kLvvlk.....", ".....kllllk.....", ".....k4432k.....", ".....k3322k.....", "......kkkk......"]
JUG = ["................", "......kbbk......", "......kbak......", "......kGgk.kk...", "......kGgkkcck..", ".....kkGgkkckck.", "....kG4443gkkck.", "...kG544432gkck.",
       "...k5444432ckck.", "...kLLLLLLlkck..", "...kLvVLvVlcck..", "...kLVVLVVlkk...", "...kllllllk.....", "...k3332221k....", "....k22211k.....", ".....kkkkk......"]
MUG = ["................", "....ww.www......", "...wWWwWWWw.....", "..wWWWWWWWWw....", "..wWWwWWwWwwkk..", "..kwwGwwGwwkcck.", "..k54wk5kw3kkkck", "..k54k45k43k.kck",
       "..k54k45k43k.kck", "..k54k45k33k.kck", "..k44k44k32k.kck", "..k44k43k32kkck.", "..k43k33k22kck..", "..kggkggkggkk...", "...kkkkkkkk.....", "................"]
HORN = ["................", "..kkkkkkk.......", ".kF5445443k.....", ".kfFFFFFfak.....", ".kbffffffak.....", "..kcccbbbakk....", "..kccccbbbak....", "...kdcccbbbak...",
        "...kdcccbbbbak..", "....kdccccbbak..", ".....kddccbbbak.", "......kkdccbbak.", "........kkdccfk.", "..........kkfFfk", "............kFk.", ".............k.."]
DECANTER = [".......kk.......", "......kWGk......", "......kGgk......", ".......kk.......", "......kFfk......", "......kGgk......", ".....kG44gk.....", "...kkG5443gkk...",
            "..kG55444433gk..", ".kG5W44k44332gk.", ".k55WLLLL43322k.", ".k544LvvL43322k.", ".k444LLLL33221k.", "..k3333333221k..", "...kk222221kk...", ".....kkkkkk....."]
FLASK = ["................", "......kbak......", "......kbak......", ".....kfFFfk.....", "......kGgk......", "......k5gk......", ".....k5543k.....", "...kk55W443kk...",
         "..k555544W433k..", "..k5W55444433k..", ".k5555444W4433k.", ".k554444433322k.", "..k4444W33332k..", "..kk44333332kk..", "....kk3333kk....", "......kkkk......"]
CUP = ["................", "................", "...kkkkkkkkkk...", "..kdd554444cbk..", ".kdd5w5444w4cbk.", ".kccdddddddccbk.", ".kbccccccccbbak.", ".kbVccVccVcVbak.",
       ".kbcVVcVVcVcbak.", "..kbccccccbbak..", "..kbFFFFFFFFak..", "...kbccccbbak...", "...kabccbbbak...", "....kabbbbak....", ".....kkkkkk.....", "................"]
GLASS = {"g": (58, 92, 62, 255), "G": (120, 160, 118, 255), "f": (150, 36, 40, 255), "F": (206, 78, 70, 255), "L": (240, 230, 204, 255), "l": (206, 190, 158, 255),
         "v": (120, 40, 70, 255), "V": (150, 60, 90, 255), "w": (238, 230, 206, 255), "W": (255, 252, 238, 255)}
GOLD = {"f": (170, 116, 36, 255), "F": (240, 200, 92, 255)}
CLEAR = {"g": (120, 146, 150, 255), "G": (206, 226, 226, 255)}
# bebida: (envase, retoques de la paleta)
VESSELS = {"red_wine": (BOTTLE, {}), "white_wine": (FLUTE, {**GOLD, "g": (120, 140, 62, 255), "G": (206, 216, 130, 255), "v": (130, 160, 70, 255)}),
           "cider": (JUG, {**CLEAR, **tones(abcde=(140, 96, 56)), "v": (190, 40, 36, 255), "V": (226, 74, 58, 255), "c": (190, 150, 96, 255)}),
           "beer": (MUG, {**CLEAR, "c": (196, 216, 218, 255)}), "mead": (HORN, {**GOLD, **tones(abcde=(178, 142, 98))}),
           "berry_liqueur": (DECANTER, {**GOLD, **CLEAR}), "glow_wine": (FLASK, {**GOLD, **CLEAR, **tones(ab=(150, 104, 62))}),
           "corn_chicha": (CUP, {**tones(abcde=(176, 98, 58)), "V": (238, 206, 140, 255), "F": (96, 52, 34, 255)})}
UNRIPE = (120, 172, 62)


def lattice():
    """Celosía: dos postes, dos travesaños y listones cruzados que pasan por encima y por debajo."""
    img, p = blank(), ramp(WOOD)
    for y in range(16):
        for x in range(16):
            a, b = (x + y) % 8 == 7, (x - y) % 8 == 0
            if a or b:
                img.putpixel((x, y), p[3] if a and not (b and (x // 4 + y // 4) % 2) else p[2])
    for i in range(16):
        for at, tone in ((0, 3), (15, 1)):
            img.putpixel((at, i), p[tone])
        for y in (1, 13):
            img.putpixel((i, y), p[4 if i % 5 else 3])
            img.putpixel((i, y + 1), p[2 if i % 7 else 1])
    for x in (0, 15):
        for y in (1, 13):
            img.putpixel((x, y), (190, 194, 200, 255))
    return img


def barrel_end(inside):
    """Tapa vista desde arriba: duelas, aro de hierro y, dentro, `inside(x, y, radio, azar)`."""
    img, rng = blank(), random.Random(9)
    wood, iron = ramp((148, 108, 64)), ramp((104, 106, 116))
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                c = wood[1] if (x + y) % 4 == 0 else wood[3 if x == 0 or y == 0 else 2]
            elif edge == 1:
                c = iron[4 if (x + y) % 9 == 3 else 3 if x == 1 or y == 1 else 1]
            else:
                c = inside(x, y, edge, rng)
            img.putpixel((x, y), c)
    return img


def main():
    # enrejado: la celosía y, encima, la vid según uva y edad
    w(f"{A}/models/block/trellis.json", {"parent": "minecraft:block/block", "textures": {"particle": "mimod:block/trellis", "t": "mimod:block/trellis"},
                                         "elements": [panel("#t", 7.5, 8.5)] + [post(x, 0, 1, 16) for x in (0, 15)] + [post(0, y, 16, 2) for y in (1, 13)]})
    w(f"{A}/models/item/trellis.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "mimod:block/trellis"}})
    vines = {"0": ("grape_vine_0", 0, None), "1": ("grape_vine_1", 1, None), "2": ("grape_vine_2", 2, UNRIPE),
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
        save("block/" + name, vine(stage, fruit))
    w(f"{A}/blockstates/trellis.json", {"multipart": parts})
    save("block/trellis", lattice())
    # barril de crianza
    side, ends = "minecraft:block/barrel_side", "minecraft:block/barrel_bottom"
    for name, top in (("wine_barrel", "wine_barrel_open"), ("wine_barrel_sealed", "wine_barrel_top")):
        w(f"{A}/models/block/{name}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": f"mimod:block/{top}", "bottom": ends, "side": side}})
    w(f"{A}/models/item/wine_barrel.json", {"parent": "mimod:block/wine_barrel_sealed"})
    w(f"{A}/blockstates/wine_barrel.json", {"variants": {"sealed=false": {"model": "mimod:block/wine_barrel"}, "sealed=true": {"model": "mimod:block/wine_barrel_sealed"}}})
    wine, wood = ramp((122, 26, 62)), ramp((160, 118, 70))
    save("block/wine_barrel_open", barrel_end(lambda x, y, edge, rng: wine[0] if edge == 2 and (y == 2 or x == 2) else wine[4] if (x, y) in ((5, 5), (6, 5), (5, 6), (10, 11))
                                              else wine[3] if math.sin(x * 0.9 + y * 0.5) + math.sin(y * 1.1 - x * 0.3) > 1.05 else wine[2 if (x + y) % 7 else 1]))
    save("block/wine_barrel_top", draw(barrel_end(lambda x, y, edge, rng: wood[1] if x % 4 == 1 else wood[2] if rng.random() < 0.3 or x % 4 == 0 else wood[3]),
                                       ["", "", "", "", "", "......1111......", ".....1c43c1.....", ".....143321.....", ".....133221.....", ".....1c22c1.....", "......1111......"], dict(tones(main=(190, 146, 98)), c=(96, 98, 108, 255))))
    # vides silvestres
    for color, fruit in (("red", RED), ("white", WHITE)):
        name = f"wild_{color}_vine"
        save("block/" + name, bush(fruit))
        w(f"{D}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
            {"type": "minecraft:item", "name": f"mimod:{color}_grapes", "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 3}}]}]}]})
        w(f"{D}/worldgen/configured_feature/{name}.json", {"type": "minecraft:random_patch", "config": {"tries": 16, "xz_spread": 4, "y_spread": 2, "feature": {
            "feature": {"type": "minecraft:simple_block", "config": {"to_place": {"type": "minecraft:simple_state_provider", "state": {"Name": f"mimod:{name}"}}}},
            "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
                {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
                {"type": "minecraft:matching_block_tag", "offset": [0, -1, 0], "tag": "minecraft:dirt"}]}}]}}})
        w(f"{D}/worldgen/placed_feature/{name}.json", {"feature": f"mimod:{name}", "placement": [{"type": "minecraft:rarity_filter", "chance": 40},
            {"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}, {"type": "minecraft:biome"}]})
        img = draw(blank(), ["", "........kk......", ".......kk......."], {"k": (96, 70, 42, 255)})
        grapes(img, 7, 4, fruit, (4, 5, 4, 3, 2, 1))
        foliage(img, 3, [(4, 3), (11, 3)])
        save(f"item/{color}_grapes", img)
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
        rows, extra = VESSELS[name]
        save("item/" + name, draw(blank(), rows, {**GLASS, **tones(outline=(38, 40, 34), main=color), **extra}))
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
