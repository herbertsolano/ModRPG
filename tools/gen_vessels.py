"""Barcos y aeronaves: modelo e icono de los objetos, recetas y textos (los modelos grandes: vessels() en gen_rigs.py). Idempotente."""
import json, os
import gen_ecology as eco

A, D, w = eco.A, eco.D, eco.w
WOOD, SAIL, RED, STEEL = (112, 76, 44), (232, 224, 204), (150, 34, 40), (150, 156, 162)


def ship(masts):
    def fn(x, y, r):
        if 11 <= y <= 14 and y - 11 <= x <= 26 - y:
            return eco.shade(WOOD, r, 14)
        if x in masts and 1 <= y < 11:
            return eco.shade((78, 52, 30), r, 8)
        return eco.shade(SAIL, r, 8) if 2 <= y <= 8 and any(0 < x - m <= 1 + y // 2 for m in masts) else None
    return fn


def airship(x, y, r):
    if ((x - 7.5) / 7.5) ** 2 + ((y - 5) / 4.5) ** 2 <= 1:
        return eco.shade(RED if x % 5 == 2 else SAIL, r, 10)
    return eco.shade(WOOD, r, 12) if 12 <= y <= 14 and 4 <= x <= 11 else (78, 52, 30, 255) if y in (10, 11) and x in (5, 10) else None


def gyro(x, y, r):
    if y == 3:
        return eco.shade(STEEL, r, 12)
    if x == 6 and 4 <= y <= 7:
        return eco.shade(STEEL, r, 8)
    if 8 <= y <= 12 and 2 <= x <= 9 or y == 9 and x > 9 or x == 14 and 6 <= y <= 9:
        return eco.shade(RED, r, 14)
    return (40, 38, 40, 255) if y in (13, 14) and x in (3, 4, 8, 9) else None


def main():
    for name, fn in {"sloop": ship((5,)), "galleon": ship((3, 9)), "airship": airship, "gyrocopter": gyro}.items():
        eco.flat_item(name)
        eco.texture("item/" + name, fn)
    wool, planks, stick = {"tag": "minecraft:wool"}, {"tag": "minecraft:planks"}, {"item": "minecraft:stick"}
    boat, iron, leather, engine = {"tag": "minecraft:chest_boats"}, {"item": "minecraft:iron_ingot"}, {"item": "minecraft:leather"}, {"item": "minecraft:blast_furnace"}
    for name, pattern, key in (("sloop", ["WWW", " S ", "PBP"], {"W": wool, "S": stick, "P": planks, "B": boat}),
                               ("galleon", ["WWW", "ISI", "PBP"], {"W": wool, "S": stick, "P": planks, "I": {"item": "minecraft:iron_block"}, "B": {"item": "mimod:sloop"}}),
                               ("airship", ["WWW", "LEL", "PBP"], {"W": wool, "L": leather, "E": engine, "P": planks, "B": boat}),
                               ("gyrocopter", ["III", " E ", "LML"], {"I": iron, "E": engine, "L": leather, "M": {"item": "minecraft:minecart"}})):
        w(f"{D}/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": key, "result": {"id": f"mimod:{name}"}})
    lang = os.path.join(A, "lang", "es_es.json")
    L = json.load(open(lang))
    for name, text in {"sloop": "Balandra", "galleon": "Galeón", "airship": "Dirigible", "gyrocopter": "Girocóptero"}.items():
        L["item.mimod." + name] = L["entity.mimod." + name] = text
    L.update({"vessel.mimod.stats": "%s plazas · %s huecos de carga · %s bloques/s", "vessel.mimod.sails": "Se pone en el agua. Agachado + clic derecho abre la bodega",
              "vessel.mimod.flies": "Vuela hacia donde miras y quema carbón de su bodega", "vessel.mimod.needs_water": "Los barcos se ponen en el agua.",
              "vessel.mimod.no_room": "No cabe aquí: busca un sitio más despejado.", "vessel.mimod.no_fuel": "Sin combustible: pon carbón en la bodega."})
    json.dump(L, open(lang, "w"), ensure_ascii=False, indent=2)


if __name__ == "__main__":
    main()
