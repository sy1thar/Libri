"""Generates the alchemy table and forge block models, their textures and preview.html."""
import base64, io, json, math, random
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parent
TEX = OUT / "textures" / "block"
MOD = OUT / "models" / "block"
TEX.mkdir(parents=True, exist_ok=True)
MOD.mkdir(parents=True, exist_ok=True)
textures = {}


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def save(name, px):
    im = Image.new("RGBA", (16, 16))
    for (x, y), c in px.items():
        im.putpixel((x, y), (rgb(c) if isinstance(c, str) else c) + (255,))
    im.save(TEX / f"{name}.png")
    buf = io.BytesIO()
    im.save(buf, "PNG")
    textures[name] = "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()


def noise(name, colors, seed, edge=None):
    r = random.Random(seed)
    px = {(x, y): r.choice(colors) for x in range(16) for y in range(16)}
    if edge:
        for i in range(16):
            px[i, 0] = px[0, i] = edge[0]
            px[i, 15] = px[15, i] = edge[1]
    save(name, px)
    return px


def planks(name, cols, dark, seed):
    r = random.Random(seed)
    px = {}
    for y in range(16):
        base = r.choice(cols)
        for x in range(16):
            if y % 4 == 3 or (x == (5 if (y // 4) % 2 else 12)):
                px[x, y] = dark
            else:
                px[x, y] = base if r.random() < .7 else r.choice(cols)
    save(name, px)


def bricks(name, cols, mortar, hi, seed):
    r = random.Random(seed)
    px = {}
    for y in range(16):
        for x in range(16):
            off = 4 if (y // 4) % 2 else 0
            if y % 4 == 3 or (x + off) % 8 == 7:
                px[x, y] = mortar
            elif y % 4 == 0:
                px[x, y] = hi
            else:
                px[x, y] = r.choice(cols)
    save(name, px)


# ---------- textures ----------
planks("alchemy_wood", ["4a2d16", "523319", "42270f"], "2c1908", 1)
noise("alchemy_stone", ["2e2740", "352d4a", "292238", "3b3252"], 2, ("4b4068", "1c1728"))
noise("libri_gold", ["fdd61d", "f5c518", "e0a510", "fff066"], 3)
noise("libri_leather", ["66491a", "5c4116", "6e5120"], 4)
noise("libri_ribbon", ["c4123a", "a81733", "8a1f24"], 5)
noise("alchemy_cork", ["a9794a", "94683c"], 6)
noise("alchemy_wax", ["efe6cf", "e2d6b8", "f7f1e0"], 7)
noise("alchemy_flame", ["ffe66b", "ffb92e", "fff6c0"], 8)
noise("alchemy_crystal", ["b06cf0", "9450dc", "cf9bff", "7d3cc4"], 9)


def liquid(name, glass, body, hi):
    px = {}
    for y in range(16):
        for x in range(16):
            px[x, y] = body[(x * 3 + y * 5) % len(body)]
            if x % 4 == 1:
                px[x, y] = hi
            if y % 8 == 5:
                px[x, y] = glass
    save(name, px)


liquid("alchemy_potion_blue", "bfe9f5", ["2aa7d8", "2393c4", "37b8e6"], "8fe3ff")
liquid("alchemy_potion_red", "f6c9d4", ["d02a55", "b91f47", "e23b67"], "ff9db5")
noise("alchemy_glass", ["cfe6ee", "bcd9e4", "dff1f6"], 10)

px = {}
r = random.Random(11)
for y in range(16):
    for x in range(16):
        px[x, y] = r.choice(["f1e6c8", "eadcb8", "f6eed6"])
        if y % 2 == 0 and x not in (7, 8) and r.random() < .75:
            px[x, y] = "c2ad84"
save("alchemy_page", px)

# Table top: dark wood, gold rim and a glowing transmutation circle.
px = {}
r = random.Random(12)
for y in range(16):
    for x in range(16):
        px[x, y] = r.choice(["4a2d16", "523319", "42270f"]) if y % 4 != 3 else "2f1b09"
        d = math.hypot(x - 7.5, y - 7.5)
        if 6.1 <= d < 7.1:
            px[x, y] = "a86ff0"
        if x in (0, 15) or y in (0, 15):
            px[x, y] = "e0a510"
for x, y in ((0, 0), (15, 0), (0, 15), (15, 15)):
    px[x, y] = "fff066"
save("alchemy_top", px)

# Table edge: only rows 6..7 are visible (y 8..10), so gold studs repeat on every row.
save("alchemy_edge", {(x, y): ("fdd61d" if x % 5 == 0 else "b07f12") if y % 2 == 0 else "6e4a10"
                      for x in range(16) for y in range(16)})

bricks("forge_bricks", ["57565c", "4f4e54", "615f66"], "323136", "716f77", 20)
noise("forge_stone", ["3a3a40", "333338", "424248", "2d2d32"], 21, ("4d4d54", "232327"))
noise("forge_iron", ["8f949c", "858a92", "9aa0a8"], 22, ("b9bfc7", "62666d"))
noise("forge_dark_iron", ["4a4e55", "42464d", "52575f"], 23, ("686e77", "2f3237"))
noise("forge_coals", ["ff8a1f", "ffb52e", "e0480f", "2b1a14", "8f2408", "ffd95a", "3a211a"], 24)
noise("forge_hot_metal", ["ffd257", "ffb032", "fff0a8"], 25)
noise("forge_handle", ["7a5228", "6b4620", "87602f"], 26)
noise("forge_soot", ["1f1d20", "262427", "19171a"], 27)

GLOW = {"alchemy_flame", "forge_coals", "forge_hot_metal", "alchemy_crystal"}


# ---------- models ----------
def default_uv(f, a, b):
    (x1, y1, z1), (x2, y2, z2) = a, b
    return {"up": [x1, z1, x2, z2], "down": [x1, 16 - z2, x2, 16 - z1],
            "north": [16 - x2, 16 - y2, 16 - x1, 16 - y1], "south": [x1, 16 - y2, x2, 16 - y1],
            "west": [z1, 16 - y2, z2, 16 - y1], "east": [16 - z2, 16 - y2, 16 - z1, 16 - y1]}[f]


def box(name, a, b, tex, rot=None, **faces):
    e = {"name": name, "from": a, "to": b}
    if rot:
        e["rotation"] = {"angle": rot[1], "axis": rot[0], "origin": rot[2]}
    if tex in GLOW:
        e["light_emission"] = 15
        e["shade"] = False
    e["faces"] = {f: {"uv": default_uv(f, a, b), "texture": "#" + faces.get(f, tex)}
                  for f in ("north", "east", "south", "west", "up", "down")}
    return e


def write(name, particle, elements):
    used = sorted({fc["texture"][1:] for e in elements for fc in e["faces"].values()})
    model = {"parent": "minecraft:block/block", "ambientocclusion": True,
             "textures": {"particle": f"libri:block/{particle}", **{t: f"libri:block/{t}" for t in used}},
             "elements": elements}
    for e in elements:
        for k in ("from", "to"):
            assert all(-16 <= v <= 32 for v in e[k]), (name, e["name"])
        if "rotation" in e:
            assert e["rotation"]["angle"] in (-45, -22.5, 0, 22.5, 45)
    (MOD / f"{name}.json").write_text(json.dumps(model, indent=2), encoding="utf-8")
    return model


T = []
T.append(box("base", [2, 0, 2], [14, 1.5, 14], "alchemy_stone"))
T.append(box("pedestal", [5, 1.5, 5], [11, 8, 11], "alchemy_stone"))
T.append(box("pedestal_ring", [4.5, 4, 4.5], [11.5, 5, 11.5], "libri_gold"))
for i, (x, z) in enumerate(((1, 1), (13, 1), (1, 13), (13, 13))):
    T.append(box(f"leg_{i}", [x, 0, z], [x + 2, 8, z + 2], "alchemy_wood"))
    T.append(box(f"leg_cap_{i}", [x - .3, 0, z - .3], [x + 2.3, 1, z + 2.3], "libri_gold"))
T.append(box("top", [0, 8, 0], [16, 10, 16], "alchemy_edge", up="alchemy_top", down="alchemy_wood"))
# open Libri book
T.append(box("book_cover_l", [3.6, 10, 5], [8, 10.4, 11.4], "libri_leather", ("z", -22.5, [8, 10, 8])))
T.append(box("book_cover_r", [8, 10, 5], [12.4, 10.4, 11.4], "libri_leather", ("z", 22.5, [8, 10, 8])))
T.append(box("book_pages_l", [4, 10.4, 5.4], [8, 11.2, 11], "alchemy_page", ("z", -22.5, [8, 10, 8])))
T.append(box("book_pages_r", [8, 10.4, 5.4], [12, 11.2, 11], "alchemy_page", ("z", 22.5, [8, 10, 8])))
T.append(box("bookmark", [7.6, 11.1, 4.4], [8.4, 11.4, 11.2], "libri_ribbon"))
# potions
T.append(box("flask_blue", [1.2, 10, 1.4], [4.2, 13, 4.4], "alchemy_potion_blue"))
T.append(box("flask_blue_neck", [2.1, 13, 2.3], [3.3, 14.6, 3.5], "alchemy_glass"))
T.append(box("flask_blue_cork", [1.95, 14.6, 2.15], [3.45, 15.4, 3.65], "alchemy_cork"))
T.append(box("flask_red", [5.4, 10, 1.4], [7.4, 12.6, 3.4], "alchemy_potion_red"))
T.append(box("flask_red_neck", [5.9, 12.6, 1.9], [6.9, 13.4, 2.9], "alchemy_glass"))
T.append(box("flask_red_cork", [5.8, 13.4, 1.8], [7, 14, 3], "alchemy_cork"))
# candle
T.append(box("candle_plate", [11.8, 10, 1.4], [14.8, 10.5, 4.4], "libri_gold"))
T.append(box("candle", [12.5, 10.5, 2.1], [14.1, 13.5, 3.7], "alchemy_wax"))
T.append(box("candle_flame", [12.9, 13.7, 2.5], [13.7, 15.3, 3.3], "alchemy_flame"))
# amethyst cluster
T.append(box("crystal_big", [1.9, 10, 12.6], [3.3, 14, 14], "alchemy_crystal", ("z", 22.5, [2.6, 10, 13.3])))
T.append(box("crystal_mid", [2.8, 10, 12.2], [3.9, 12.8, 13.3], "alchemy_crystal", ("z", -22.5, [3.3, 10, 12.7])))
T.append(box("crystal_small", [2.4, 10, 13.6], [3.3, 12, 14.5], "alchemy_crystal", ("x", 22.5, [2.8, 10, 14])))

F = []
F.append(box("base", [0, 0, 0], [16, 2, 16], "forge_stone"))
F.append(box("pillar_l", [1, 2, 1], [4, 9, 5], "forge_bricks"))
F.append(box("pillar_r", [12, 2, 1], [15, 9, 5], "forge_bricks"))
F.append(box("lintel", [4, 7, 1], [12, 9, 5], "forge_bricks"))
F.append(box("body", [1, 2, 5], [15, 9, 15], "forge_bricks", north="forge_soot"))
F.append(box("firebox_coals", [4, 2, 2], [12, 3.6, 5], "forge_coals"))
for i, x in enumerate((5.2, 7.6, 10)):
    F.append(box(f"grate_{i}", [x, 2, 1.2], [x + .8, 7, 1.8], "forge_dark_iron"))
F.append(box("slab", [0, 9, 0], [16, 10, 16], "forge_dark_iron"))
# open hearth on the west side of the top
F.append(box("rim_n", [.5, 10, 3], [9, 12, 4.2], "forge_bricks"))
F.append(box("rim_w", [.5, 10, 4.2], [1.7, 12, 11], "forge_bricks"))
F.append(box("rim_e", [7.8, 10, 4.2], [9, 12, 11], "forge_bricks"))
F.append(box("hearth_coals", [1.7, 10, 4.2], [7.8, 11.3, 11], "forge_coals"))
F.append(box("chimney_low", [.5, 10, 11], [9, 14, 15.5], "forge_bricks", up="forge_stone"))
F.append(box("chimney_top", [2, 14, 11.8], [7.5, 16, 15], "forge_bricks", up="forge_soot"))
F.append(box("blade_hot", [4.2, 11.4, 5.4], [5.4, 11.9, 9.4], "forge_hot_metal"))
F.append(box("blade", [4.2, 12, 1], [5.4, 12.5, 5.4], "forge_iron"))
# small anvil with a hammer
F.append(box("anvil_foot", [10.2, 10, 5], [15, 11, 11.4], "forge_dark_iron"))
F.append(box("anvil_waist", [11.4, 11, 6.4], [13.8, 12, 10], "forge_dark_iron"))
F.append(box("anvil_head", [10.4, 12, 3.6], [14.8, 14, 12], "forge_dark_iron", up="forge_iron"))
F.append(box("anvil_horn", [11.6, 12.5, 1.8], [13.6, 13.7, 3.6], "forge_dark_iron", up="forge_iron"))
F.append(box("hammer_handle", [12.2, 14.4, 6], [13, 15.2, 12.2], "forge_handle", ("y", 22.5, [12.6, 14.8, 8])))
F.append(box("hammer_head", [10.9, 14, 5], [14.3, 15.7, 6.8], "forge_iron", ("y", 22.5, [12.6, 14.8, 8])))



def reshape(elements, low, high, lift, scale_xz=1):
    """Scale the footprint and stretch everything between low and high upwards by lift pixels."""
    def fy(y):
        if y <= low:
            return y
        return y + lift * min(1, (y - low) / (high - low))

    def fxz(v):
        return 8 + (v - 8) * scale_xz

    def point(p):
        return [round(fxz(p[0]), 3), round(fy(p[1]), 3), round(fxz(p[2]), 3)]

    for e in elements:
        stretched = e["to"][1] <= high and e["to"][1] > low
        e["from"], e["to"] = point(e["from"]), point(e["to"])
        if "rotation" in e:
            e["rotation"]["origin"] = point(e["rotation"]["origin"])
        if stretched:  # keep pixels square on the taller walls and legs
            for f in ("north", "east", "south", "west"):
                uv = e["faces"][f]["uv"]
                uv[1], uv[3] = 16 - e["to"][1], 16 - e["from"][1]


reshape(T, 1.5, 8, 3, scale_xz=0.875)  # 14 px wide
reshape(F, 2, 9, 3)
models = {"alchemy_table": write("alchemy_table", "alchemy_wood", T),
          "forge": write("forge", "forge_bricks", F)}
html = (OUT / "viewer_template.html").read_text(encoding="utf-8")
(OUT / "preview.html").write_text(
    html.replace("/*DATA*/", "const TEX=" + json.dumps(textures) + ";const MODELS=" + json.dumps(models) + ";"),
    encoding="utf-8")
print({k: len(v["elements"]) for k, v in models.items()}, len(textures), "textures")
