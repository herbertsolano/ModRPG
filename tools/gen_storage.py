"""Cajones (storage/Drawers): estados de bloque, modelos, recetas, botines, etiquetas y textos.
Se ejecuta con `cd tools && python3 gen_storage.py` (idempotente)."""
from res import *

LANG = {}


def drawers():
    for name, es in (("oak_drawer", "Cajón"), ("compacting_drawer_2", "Cajón compactador (2 niveles)"),
                     ("compacting_drawer_3", "Cajón compactador (3 niveles)")):
        w(f"models/block/{name}.json", {"parent": "minecraft:block/orientable", "textures": {
            "front": f"mimod:block/{name}_front", "side": "mimod:block/drawer_side", "top": "mimod:block/drawer_top"}}, A)
        loot(name)
        LANG[f"block.mimod.{name}"] = es
    w("models/block/drawer_controller.json", {"parent": "minecraft:block/cube_column", "textures": {
        "end": "mimod:block/drawer_top", "side": "mimod:block/drawer_controller"}}, A)
    loot("drawer_controller")
    LANG["block.mimod.drawer_controller"] = "Controlador de cajones"
    tag_add("minecraft/tags/block/mineable/axe.json", "mimod:oak_drawer", "mimod:compacting_drawer_2", "mimod:compacting_drawer_3")
    tag_add("minecraft/tags/block/mineable/pickaxe.json", "mimod:drawer_controller")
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
        LANG[f"item.mimod.{name}"] = es
        LANG[f"item.mimod.{name}.desc"] = tip + " (clic derecho en un cajón; agachado con la mano vacía la quitas)"
    keys = {"drawer_key": ("Llave de cajón", ["minecraft:gold_ingot", "minecraft:iron_nugget"], "Bloquea el tipo de objeto aunque se vacíe"),
            "quantify_key": ("Llave de cantidad", ["mimod:drawer_key", "minecraft:paper"], "Oculta o muestra la cantidad"),
            "personal_key": ("Llave personal", ["mimod:drawer_key", "minecraft:name_tag"], "Solo tú puedes usar el cajón a mano")}
    for name, (es, items, tip) in keys.items():
        shapeless(name, items)
        LANG[f"item.mimod.{name}"] = es
        LANG[f"item.mimod.{name}.desc"] = tip
    LANG.update({
        "block.mimod.drawer.desc": "Guarda un solo tipo de objeto. Clic derecho mete; doble clic mete todo; golpe saca (agachado, uno)",
        **{f"block.mimod.compacting_drawer_{n}.desc": f"Compacta en {n} niveles (pepita ↔ lingote ↔ bloque)" for n in (2, 3)},
        "drawer.mimod.upgraded": "Mejora instalada", "drawer.mimod.upgrade_full": "No caben más mejoras (o ya la tiene)",
        "drawer.mimod.personal": "Este cajón es de otra persona",
        "drawer.mimod.key.lock.true": "Tipo bloqueado", "drawer.mimod.key.lock.false": "Tipo desbloqueado",
        "drawer.mimod.key.quantify.true": "Cantidad oculta", "drawer.mimod.key.quantify.false": "Cantidad visible",
        "drawer.mimod.key.personal.true": "Cajón personal", "drawer.mimod.key.personal.false": "Cajón compartido",
    })


if __name__ == "__main__":
    drawers()
    lang(LANG)
