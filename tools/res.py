"""Ayudas comunes de los generadores: JSON, etiquetas, textos, recetas y texturas.
Los modelos que el juego deduce solo (DefaultModels.java) no se escriben. `python3 tools/res.py` comprime todas las texturas sin pérdida."""
import io, json, os, random, sys
from PIL import Image

if os.environ.get("PYTHONHASHSEED") != "0":     # las texturas usan hash(nombre): siempre el mismo
    os.execve(sys.executable, [sys.executable] + sys.argv, {**os.environ, "PYTHONHASHSEED": "0"})

RES = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources"))
A, D = os.path.join(RES, "assets", "mimod"), os.path.join(RES, "data", "mimod")


FACING = {"north": 0, "east": 90, "south": 180, "west": 270}


def read(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def inferred(path, obj):
    """Lo mismo que daría DefaultModels: no hace falta archivo."""
    kind, name = os.path.relpath(os.path.dirname(path), A), os.path.basename(path)[:-5]
    return obj in {"models/item": [{"parent": f"mimod:block/{name}"}, {"parent": "minecraft:item/template_spawn_egg"},
                                   {"parent": "minecraft:item/generated", "textures": {"layer0": f"mimod:item/{name}"}}],
                   "models/block": [{"parent": "minecraft:block/cube_all", "textures": {"all": f"mimod:block/{name}"}},
                                    {"parent": "minecraft:block/cross", "textures": {"cross": f"mimod:block/{name}"}}],
                   "blockstates": [{"variants": {"": {"model": f"mimod:block/{name}"}}},
                                   {"variants": {f"facing={d}": {"model": f"mimod:block/{name}", **({"y": y} if y else {})} for d, y in FACING.items()}}]}.get(kind, [])


def w(path, obj, base=D):
    """Escribe un JSON (ruta absoluta o relativa a `base`) solo si cambia."""
    path = os.path.join(base, path)
    if inferred(path, obj) or os.path.exists(path) and read(path) == obj:
        return
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)


def tag_add(path, *values):
    """Añade valores a una etiqueta (`minecraft/tags/block/…`)."""
    path = os.path.join(RES, "data", path)
    data = read(path) if os.path.exists(path) else {"replace": False, "values": []}
    data["values"] += [v for v in values if v not in data["values"]]
    w(path, data)


def lang(texts):
    path = os.path.join(A, "lang", "es_es.json")
    w(path, {**read(path), **texts})


def simple(name, model):
    """Bloque de un solo modelo y su objeto."""
    w(f"blockstates/{name}.json", {"variants": {"": {"model": f"mimod:block/{name}"}}}, A)
    w(f"models/block/{name}.json", model, A)


def loot(name, entry=None):
    w(f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [entry or {"type": "minecraft:item", "name": f"mimod:{name}"}],
                                                                               "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


SHEARS = {"condition": "minecraft:any_of", "terms": [{"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}},
          {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}]}


def leaves_loot(name, stick, *extra):
    w(f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": f"mimod:{name}", "conditions": [SHEARS]}, *extra,
        {"type": "minecraft:item", "name": "minecraft:stick", "conditions": [{"condition": "minecraft:random_chance", "chance": stick}]}]}]}]})


def shaped(name, pattern, key, count=1, category="misc", result=None):
    """Receta con forma; en `key`, `#mimod:x` es una etiqueta."""
    w(f"recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern,
                              "key": {k: ({"tag": v[1:]} if v.startswith("#") else {"item": v}) for k, v in key.items()},
                              "result": {"id": result if ":" in (result or "") else f"mimod:{result or name}", "count": count}})


def shapeless(name, items, count=1):
    w(f"recipe/{name}.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                              "ingredients": [{"item": i} for i in items], "result": {"id": f"mimod:{name}", "count": count}})


def cook(raw, cooked):
    for kind, time in (("smelting", 200), ("smoking", 100), ("campfire_cooking", 600)):
        w(f"recipe/{cooked}_{kind}.json", {"type": f"minecraft:{kind}", "category": "food", "ingredient": {"item": f"mimod:{raw}"},
                                           "result": {"id": f"mimod:{cooked}"}, "experience": 0.35, "cookingtime": time})


# ------------------------------------------------------------------ texturas
def png(path, img):
    """Guarda una textura comprimida sin pérdida; si los píxeles son los mismos, no toca el archivo."""
    if os.path.exists(path):
        with Image.open(path) as old:
            if old.size == img.size and old.convert("RGBA").tobytes() == img.convert("RGBA").tobytes():
                return
    os.makedirs(os.path.dirname(path), exist_ok=True)
    data = io.BytesIO()
    img.save(data, "PNG")
    with open(path, "wb") as f:
        f.write(squeeze(data.getvalue()))


def squeeze(data):
    try:
        import oxipng                       # pip install pyoxipng (opcional)
        return min(oxipng.optimize_from_memory(data, level=4), data, key=len)
    except ImportError:
        return data


def texture(name, fn):
    """Textura de 16×16 pintada por `fn(x, y, azar)`."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    rng = random.Random(hash(name) & 0xFFFF)
    for y in range(16):
        for x in range(16):
            c = fn(x, y, rng)
            if c:
                img.putpixel((x, y), c)
    png(os.path.join(A, "textures", name + ".png"), img)


def shade(c, rng, a=18):
    return tuple(max(0, min(255, v + rng.randint(-a, a))) for v in c) + (255,)


def blob(cx, cy, r, color, rim=None):
    def fn(x, y, rng):
        d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
        if d <= r:
            return shade(rim if rim and d > r - 1.2 else color, rng, 12)
    return fn


if __name__ == "__main__":
    before = after = 0
    for folder, _, files in os.walk(os.path.join(RES, "assets")):
        for name in files:
            if name.endswith(".png"):
                path = os.path.join(folder, name)
                with open(path, "rb") as f:
                    old = f.read()
                new = squeeze(old)
                before, after = before + len(old), after + len(new)
                if new != old:
                    with open(path, "wb") as f:
                        f.write(new)
    print(f"texturas: {before // 1024} KB -> {after // 1024} KB")
