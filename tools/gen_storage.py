"""Cajones (storage/Drawers): estados de bloque, modelos, recetas, botines, etiquetas y textos.
Se ejecuta con `cd tools && python3 gen_storage.py` (idempotente)."""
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


def shaped(name, pattern, key, count=1):
    w(f"recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
                              "key": {k: ({"tag": v[1:]} if v.startswith("#") else {"item": v}) for k, v in key.items()},
                              "result": {"id": f"mimod:{name}", "count": count}})


def shapeless(name, items):
    w(f"recipe/{name}.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                              "ingredients": [{"item": i} for i in items], "result": {"id": f"mimod:{name}", "count": 1}})


def tag_add(rel, values):
    path = os.path.join(RES, "data", "minecraft", "tags", "block", rel)
    with open(path) as f:
        t = json.load(f)
    t["values"] += [v for v in values if v not in t["values"]]
    with open(path, "w") as f:
        f.write(json.dumps(t, indent=2) + "\n")


def drawers():
    for name, es in (("oak_drawer", "Cajón"), ("compacting_drawer_2", "Cajón compactador (2 niveles)"),
                     ("compacting_drawer_3", "Cajón compactador (3 niveles)")):
        w(f"models/block/{name}.json", {"parent": "minecraft:block/orientable", "textures": {
            "front": f"mimod:block/{name}_front", "side": "mimod:block/drawer_side", "top": "mimod:block/drawer_top"}}, A)
        w(f"blockstates/{name}.json", {"variants": {f"facing={d}": {"model": f"mimod:block/{name}", **({"y": r} if r else {})}
                                                    for d, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}, A)
        w(f"models/item/{name}.json", {"parent": f"mimod:block/{name}"}, A)
        drop_self(name)
        LANG[f"block.mimod.{name}"] = es
    w("models/block/drawer_controller.json", {"parent": "minecraft:block/cube_column", "textures": {
        "end": "mimod:block/drawer_top", "side": "mimod:block/drawer_controller"}}, A)
    w("blockstates/drawer_controller.json", {"variants": {"": {"model": "mimod:block/drawer_controller"}}}, A)
    w("models/item/drawer_controller.json", {"parent": "mimod:block/drawer_controller"}, A)
    drop_self("drawer_controller")
    LANG["block.mimod.drawer_controller"] = "Controlador de cajones"
    tag_add("mineable/axe.json", ["mimod:oak_drawer", "mimod:compacting_drawer_2", "mimod:compacting_drawer_3"])
    tag_add("mineable/pickaxe.json", ["mimod:drawer_controller"])
    shaped("oak_drawer", ["PPP", "PCP", "PPP"], {"P": "#minecraft:planks", "C": "minecraft:chest"})
    shaped("compacting_drawer_2", ["SSS", "PDP", "SIS"], {"S": "minecraft:stone", "P": "minecraft:piston", "D": "mimod:oak_drawer", "I": "minecraft:iron_ingot"})
    shapeless("compacting_drawer_3", ["mimod:compacting_drawer_2", "minecraft:piston", "minecraft:diamond"])
    shaped("drawer_controller", ["SCS", "RDR", "SCS"], {"S": "minecraft:stone", "C": "minecraft:comparator", "R": "mimod:storage_cable", "D": "minecraft:diamond"})
    upgrades = {"capacity_1": ("Mejora de capacidad I", "minecraft:iron_ingot", "Capacidad ×2 (se suman)"),
                "capacity_2": ("Mejora de capacidad II", "minecraft:gold_block", "Capacidad +×3"),
                "capacity_3": ("Mejora de capacidad III", "minecraft:diamond_block", "Capacidad +×7"),
                "void": ("Mejora de vacío", "minecraft:obsidian", "Borra lo que no cabe"),
                "magnet": ("Mejora de imán", "mimod:magnet", "Recoge del suelo (5 bloques) los objetos de su tipo"),
                "hopper": ("Mejora de tolva", "minecraft:hopper", "Toma del inventario de arriba y deja en el de abajo"),
                "fill": ("Mejora de indicador", "minecraft:comparator", "Muestra una barra de llenado en el frente")}
    for key, (es, center, tip) in upgrades.items():
        name = f"{key}_upgrade"
        shaped(name, ["SSS", "SXS", "SSS"], {"S": "minecraft:stick", "X": center})
        w(f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"mimod:item/{name}"}}, A)
        LANG[f"item.mimod.{name}"] = es
        LANG[f"tooltip.mimod.{name}"] = tip + " (clic derecho en un cajón; agachado con la mano vacía la quitas)"
    keys = {"drawer_key": ("Llave de cajón", ["minecraft:gold_ingot", "minecraft:iron_nugget"], "Bloquea el tipo de objeto aunque se vacíe"),
            "quantify_key": ("Llave de cantidad", ["mimod:drawer_key", "minecraft:paper"], "Oculta o muestra la cantidad"),
            "personal_key": ("Llave personal", ["mimod:drawer_key", "minecraft:name_tag"], "Solo tú puedes usar el cajón a mano")}
    for name, (es, items, tip) in keys.items():
        shapeless(name, items)
        w(f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"mimod:item/{name}"}}, A)
        LANG[f"item.mimod.{name}"] = es
        LANG[f"tooltip.mimod.{name}"] = tip
    LANG.update({
        "tooltip.mimod.drawer": "Guarda un solo tipo de objeto. Clic derecho mete; doble clic mete todo; golpe saca (agachado, uno)",
        "tooltip.mimod.compacting_drawer": "Compacta en %s niveles (pepita ↔ lingote ↔ bloque)",
        "drawer.mimod.upgraded": "Mejora instalada", "drawer.mimod.upgrade_full": "No caben más mejoras (o ya la tiene)",
        "drawer.mimod.personal": "Este cajón es de otra persona",
        "drawer.mimod.key.lock.true": "Tipo bloqueado", "drawer.mimod.key.lock.false": "Tipo desbloqueado",
        "drawer.mimod.key.quantify.true": "Cantidad oculta", "drawer.mimod.key.quantify.false": "Cantidad visible",
        "drawer.mimod.key.personal.true": "Cajón personal", "drawer.mimod.key.personal.false": "Cajón compartido",
    })


def lang():
    path = os.path.join(A, "lang", "es_es.json")
    with open(path) as f:
        d = json.load(f, object_pairs_hook=collections.OrderedDict)
    d.update(LANG)
    with open(path, "w") as f:
        f.write(json.dumps(d, indent=2, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    drawers()
    lang()
