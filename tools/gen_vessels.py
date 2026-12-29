"""Barcos y aeronaves: modelo e icono de los objetos, recetas y textos (los modelos grandes: vessels() en gen_rigs.py). Idempotente."""
from res import *

PALETTE = {**tones(outline=(38, 26, 18), main=(128, 86, 50), abcde=(150, 32, 40)), "m": (84, 56, 34, 255), "w": (250, 243, 226, 255), "s": (230, 219, 194, 255),
           "t": (188, 174, 148, 255), "G": (238, 196, 90, 255), "i": (72, 78, 90, 255), "I": (126, 134, 148, 255), "J": (196, 204, 214, 255), "B": (150, 200, 226, 255)}
ICONS = {
    "sloop": ["........mcd.....", "........mccd....", ".......wmcb.....", "......wsm.......", "......wsmmmmmm..", ".....wssmwwwsst.", ".....wsswwwssst.", "....wsstwwwssst.",
              "....wsstcccccbb.", "...wssttwwwssst.", "...wstt.mwwsstt.", "kk......m.....kk", "k54kkkkkmkkkkk4k", ".k5444444444332k", "..k33333333222k.", "...kkkkkkkkkkk.."],
    "galleon": ["......mcc.......", "..mcc.m....mcc..", "..m..mmmmm.m....", ".mmm.wwsst.mmmm.", ".wst.wddst.wsst.", ".wst.wcdst.wsst.", ".wdt.wwsst.wdst.", ".wst.mmmmm.wsst.",
                ".mmm..m....mmmk.", "k.m...m....m.k5k", "Gkm...m....mkGGk", "k5kkkkkkkkkkk54k", ".k55555555555G3k", ".kGGGGGGGGGGGG3k", "..k4k43k43k332k.", "...kkkkkkkkkkk.."],
    "airship": ["....kkkkkkkk....", "..kkedwwedwskk..", ".kwedwwwedwwsdk.", "kwwedwwwedwwsdck", "kwsdcwssdcwssccb", "kwsdcssscdsstcbb", ".ktcbsttcbsttbk.", "..kkcbttcbttkk..",
                "...mkkkkkkkkm...", "...m..m..m..m...", "...m...mm...m...", "...k5544444k.J..", "...k4343432kiI..", "...k3434342k.J..", "...k2222222k....", "....kkkkkkk....."],
    "gyrocopter": ["GJJJJJJIJJJJJJJG", ".......I........", ".......I........", ".......I.....kk.", "...BB..I.....kdk", "..BwB.kIk...kdck", ".kkkkkmmk..kkdck", "Jkedddddkkkeddck",
                   "JkGGGGGGGGGGGcbk", "Jkdccccccbkkkkk.", "Jkcccccbbk......", ".kkkkkkkkk......", "...i....i.......", "..iIi..iIi......", "..iii..iii......", "................"],
}


def main():
    for name, rows in ICONS.items():
        save("item/" + name, draw(blank(), rows, PALETTE))
    wool, planks, boat, iron, leather, engine = "#minecraft:wool", "#minecraft:planks", "#minecraft:chest_boats", "minecraft:iron_ingot", "minecraft:leather", "minecraft:blast_furnace"
    shaped("sloop", ["WWW", " S ", "PBP"], {"W": wool, "S": "minecraft:stick", "P": planks, "B": boat})
    shaped("galleon", ["WWW", "ISI", "PBP"], {"W": wool, "S": "minecraft:stick", "P": planks, "I": "minecraft:iron_block", "B": "mimod:sloop"})
    shaped("airship", ["WWW", "LEL", "PBP"], {"W": wool, "L": leather, "E": engine, "P": planks, "B": boat})
    shaped("gyrocopter", ["III", " E ", "LML"], {"I": iron, "E": engine, "L": leather, "M": "minecraft:minecart"})
    for name, text in {"sloop": "Balandra", "galleon": "Galeón", "airship": "Dirigible", "gyrocopter": "Girocóptero"}.items():
        lang({"item.mimod." + name: text, "entity.mimod." + name: text})
    lang({"vessel.mimod.stats": "%s plazas · %s huecos de carga · %s bloques/s", "vessel.mimod.sails": "Se pone en el agua. Agachado + clic derecho abre la bodega",
              "vessel.mimod.flies": "Vuela hacia donde miras y quema carbón de su bodega", "vessel.mimod.needs_water": "Los barcos se ponen en el agua.",
              "vessel.mimod.no_room": "No cabe aquí: busca un sitio más despejado.", "vessel.mimod.no_fuel": "Sin combustible: pon carbón en la bodega."})


if __name__ == "__main__":
    main()
