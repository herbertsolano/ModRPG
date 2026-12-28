"""Barcos y aeronaves: modelo e icono de los objetos, recetas y textos (los modelos grandes: vessels() en gen_rigs.py). Idempotente."""
from res import *

WOOD, SAIL, RED, STEEL = (112, 76, 44), (232, 224, 204), (150, 34, 40), (150, 156, 162)


def ship(masts):
    def fn(x, y, r):
        if 11 <= y <= 14 and y - 11 <= x <= 26 - y:
            return shade(WOOD, r, 14)
        if x in masts and 1 <= y < 11:
            return shade((78, 52, 30), r, 8)
        return shade(SAIL, r, 8) if 2 <= y <= 8 and any(0 < x - m <= 1 + y // 2 for m in masts) else None
    return fn


def airship(x, y, r):
    if ((x - 7.5) / 7.5) ** 2 + ((y - 5) / 4.5) ** 2 <= 1:
        return shade(RED if x % 5 == 2 else SAIL, r, 10)
    return shade(WOOD, r, 12) if 12 <= y <= 14 and 4 <= x <= 11 else (78, 52, 30, 255) if y in (10, 11) and x in (5, 10) else None


def gyro(x, y, r):
    if y == 3:
        return shade(STEEL, r, 12)
    if x == 6 and 4 <= y <= 7:
        return shade(STEEL, r, 8)
    if 8 <= y <= 12 and 2 <= x <= 9 or y == 9 and x > 9 or x == 14 and 6 <= y <= 9:
        return shade(RED, r, 14)
    return (40, 38, 40, 255) if y in (13, 14) and x in (3, 4, 8, 9) else None


def main():
    for name, fn in {"sloop": ship((5,)), "galleon": ship((3, 9)), "airship": airship, "gyrocopter": gyro}.items():
        texture("item/" + name, fn)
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
