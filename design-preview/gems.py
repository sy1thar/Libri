"""Turns gem_table.py into textures, models, loot tables, tags, advancements and lang entries of the gemstones."""
import os, json, random, colorsys, zlib
from kit import *
from gem_table import GEMS, PERKS
RES = '../src/main/resources/'; AS = RES+'assets/libri/'; DA = RES+'data/'
def rgb(h): return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))
def ramp(h):
    hh, l, s = colorsys.rgb_to_hls(*[v/255 for v in rgb(h)]); out = []
    for i, k in enumerate((.3, .52, .78, 1, 1.25, 1.6)):
        ll = l*k if k <= 1 else l+(1-l)*(k-1)*(.75 if k < 1.5 else 1.15)
        hue = (hh + (.02 if k < 1 else -.012)*(1 if .1 < hh < .6 else -1)*abs(1-k)) % 1
        out.append(tuple(int(255*min(1, max(0, v))) for v in colorsys.hls_to_rgb(hue, min(.97, max(.03, ll)), min(1, s*(1.1 if k < 1 else 1)))))
    return out
CUTS = dict(
 cushion=((9, 6), (23, 6), (27, 10), (27, 22), (23, 26), (9, 26), (5, 22), (5, 10)), square=((7, 7), (25, 7), (25, 25), (7, 25)),
 hex=((16, 4), (26.5, 10), (26.5, 22), (16, 28), (5.5, 22), (5.5, 10)), baton=((11, 3), (21, 3), (24, 6), (24, 26), (21, 29), (11, 29), (8, 26), (8, 6)),
 pear=((16, 2.5), (21, 10), (25.5, 18), (24, 25), (16, 29), (8, 25), (6.5, 18), (11, 10)), shield=((6, 6), (26, 6), (26.5, 16), (22, 23.5), (16, 29), (10, 23.5), (5.5, 16)),
 kite=((16, 2), (26, 12), (16, 30), (6, 12)), triangle=((16, 4), (28.5, 26), (3.5, 26)),
 star=((16, 2), (20, 11), (29.5, 12), (22.5, 18.5), (25, 28.5), (16, 23), (7, 28.5), (9.5, 18.5), (2.5, 12), (12, 11)),
 cross=((12, 3), (20, 3), (20, 12), (29, 12), (29, 20), (20, 20), (20, 29), (12, 29), (12, 20), (3, 20), (3, 12), (12, 12)),
 heart=((9, 6), (13, 6), (16, 9), (19, 6), (23, 6), (28, 11), (27, 17), (16, 29), (5, 17), (4, 11)))
def shape(cut):
    if cut == 'round': return ell(16, 16, 11.5)
    if cut == 'oval': return ell(16, 16, 9.5, 12.5)
    if cut == 'drop': return ell(16, 19, 9.5, 9.8) | poly((16, 2), (22.5, 12.5), (9.5, 12.5))
    return poly(*CUTS[cut])
def facet(g, flawless=False):
    """A cut stone: a bright table in the middle, facets around it, the second colour as bands or a split."""
    i = Icon(); m = shape(g['cut']); rs = [ramp(c) for c in g['colors']]; d = depth(m)[1:-1, 1:-1]; top = d.max(); rnd = random.Random(zlib.crc32(g['id'].encode()))
    ys, xs = np.nonzero(m); cx, cy = xs.mean(), ys.mean(); opal = len(rs) == 3
    for y, x in zip(ys, xs):
        a = math.atan2(y-cy, x-cx); q = d[y, x]/top; sector = math.floor((a+math.pi)/(math.pi/4)); light = math.cos(a+math.pi*.75)
        if q > .52: k = 3+(1 if (x+y) % 11 in (0, 1, 2) and x+y < cx+cy+4 else 0)
        else: k = 2.1+light*1.7+(.45 if sector % 2 else -.15)
        if d[y, x] < 1.5: k = 1 if light < .3 else 2
        r = rs[0]
        if len(rs) == 2:
            if g['id'] in ('tourmaline', 'ametrine', 'fluorite', 'aquamarine', 'alexandrite'): r = rs[1] if x+y > cx+cy+1 else rs[0]
            else: r = rs[1] if math.sin((x*.55+y*.85)+1.6*math.sin(x*.32)) > .45 else rs[0]
        if opal and rnd.random() < .34: r = rs[1+rnd.randrange(2)]; k = max(k, 3)
        i.a[y, x] = (*r[int(np.clip(round(k), 0, 5))], 255)
    def glint(x, y, n, c=(255, 255, 255)):
        for t in range(-n, n+1):
            for px, py in ((x+t, y), (x, y+t)):
                if 0 <= px < 32 and 0 <= py < 32: i.a[py, px] = (*c, 255)
    i.a[int(cy-5), int(cx-4)] = i.a[int(cy-5), int(cx-3)] = i.a[int(cy-4), int(cx-4)] = (255, 255, 255, 255)
    i.outline(tuple(int(v*.45) for v in rs[0][0]))
    if flawless:
        halo = i.a[..., 3] > 0; n = np.pad(halo, 1); o = (n[2:, 1:-1] | n[:-2, 1:-1] | n[1:-1, 2:] | n[1:-1, :-2]) & ~halo
        for y, x in np.argwhere(o): i.a[y, x] = (*(R['gold'][5] if x+y < 28 else R['gold'][3] if x+y < 40 else R['gold'][2]), 255)
        glint(24, 7, 3); glint(7, 23, 2)
    return i.img()
def rough(g):
    """A raw stone: an uneven lump of crystals with bits of rock."""
    rnd = random.Random(zlib.crc32(g['id'].encode())+1); i = Icon(); R['_a'] = ramp(g['colors'][0]); R['_b'] = ramp(g['colors'][-1]); R['_s'] = hx(HOST[g['host']])
    j = lambda v: v+rnd.uniform(-1.6, 1.6)
    i.add(poly((j(5), j(20)), (j(12), j(14)), (j(24), j(16)), (j(28), j(23)), (j(22), 28.5), (j(8), 28)), '_s', 3, 2.2)
    for n, (x, y, w, h, lean) in enumerate(((10, 24, 3.6, 13, -3), (22, 25, 3.8, 14, 3.5), (16, 25, 4.6, 20, 0))):
        h += rnd.uniform(-2, 2); lean += rnd.uniform(-1, 1)
        i.add(poly((x-w, y), (x-w+lean*.7, y-h*.7), (x+lean, y-h), (x+w+lean*.7, y-h*.66), (x+w, y)), '_b' if n == 1 and len(g['colors']) > 1 else '_a', 3, 2.9, 1.7)
    i.add(poly((j(7), 25), (j(14), 23.5), (j(25), 25), (j(23), 28.5), (j(10), 28.5)), '_s', 2, 2.3)
    return i.outline(tuple(int(v*.45) for v in R['_a'][0])).img()
HOST = dict(over='2a2a2e 48484c 66666a 7e7e82 9a9a9e b8b8bc', crater='16161a 2a2a30 42424a 585862 74747e 94949c', meteor='120e18 201a28 322a3c 463c52 5c5068 786a86', nether='2a0a0c 4a1618 6a2426 863234 a04a48 c07068', basalt='16161a 2a2a30 42424a 585862 74747e 94949c', end='6a6a44 8e8e60 b4b480 d4d4a0 e8e8bc f8f8dc')
def ore(g):
    """Only the stones of the ore, 16x16; the rock below comes from the game's own texture."""
    rnd = random.Random(zlib.crc32(g['id'].encode())+2); im = Image.new('RGBA', (16, 16)); rs = [ramp(c) for c in g['colors']]; spots = []
    for _ in range(300):
        x, y = rnd.randrange(1, 13), rnd.randrange(1, 13)
        if all(abs(x-a) > 4 or abs(y-b) > 3 for a, b in spots): spots.append((x, y))
        if len(spots) == 6: break
    forms = {'square': ((0,0),(1,0),(0,1),(1,1),(2,1),(2,0)), 'baton': ((0,0),(0,1),(0,2),(1,1),(1,2),(1,3)), 'kite': ((1,0),(0,1),(1,1),(2,1),(1,2)), 'star': ((1,0),(0,1),(1,1),(2,1),(1,2),(3,1)),
             'cross': ((1,0),(0,1),(1,1),(2,1),(1,2)), 'triangle': ((1,0),(0,1),(1,1),(2,1),(1,0))}
    form = forms.get(g['cut'], ((1,0),(2,0),(0,1),(1,1),(2,1),(1,2),(0,2)))
    for n, (x, y) in enumerate(spots):
        r = rs[n % len(rs)]; flip = rnd.random() < .5; cells = [((2-a if flip else a)+x, b+y) for a, b in form]; cells = [c for c in cells if 0 <= c[0] < 16 and 0 <= c[1] < 16]
        for a, b in cells:
            if (a+1, b+1) not in cells and a < 15 and b < 15: im.putpixel((a+1, b+1), (*r[0], 190))
        lo = min(a+b for a, b in cells); hi = max(a+b for a, b in cells)
        for a, b in cells: k = (a+b-lo)/max(1, hi-lo); im.putpixel((a, b), (*r[5 if k < .15 else 4 if k < .4 else 3 if k < .7 else 2], 255))
    return im

def dump(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f: f.write(json.dumps(data, ensure_ascii=False, indent=2)+'\n')
def save(path, im): os.makedirs(os.path.dirname(path), exist_ok=True); im.save(path)
TEX = dict(stone='stone', deepslate='deepslate', basalt='smooth_basalt', nether='netherrack', end='end_stone', crater='smooth_basalt', meteor='libri:block/meteorite')
def ores(g): return [(g['id']+'_ore', 'stone'), ('deepslate_'+g['id']+'_ore', 'deepslate')] if g['host'] == 'over' else [(g['id']+'_ore', g['host'])]
def item_def(name, model): dump(AS+f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': model}})
def has(*items): return {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': items[0] if len(items) == 1 else list(items)}]}}

if __name__ == '__main__':
    cube = lambda t: {f: {'uv': [0, 0, 16, 16], 'texture': t, 'cullface': f} for f in ('down', 'up', 'north', 'south', 'west', 'east')}
    dump(AS+'models/block/gem_ore.json', {'parent': 'minecraft:block/block', 'textures': {'particle': '#rock'},
         'elements': [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': cube('#rock')}, {'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': cube('#gem')}]})
    blocks, iron, diamond = [], [], []; sheet = Image.new('RGBA', (len(GEMS)*36, 4*36), (70, 70, 74, 255))
    for n, g in enumerate(GEMS):
        k = g['id']; pics = (rough(g), facet(g), facet(g, True)); o = ore(g); save(AS+f'textures/block/gem/{k}.png', o)
        for name, im in zip(('raw_'+k, k, 'flawless_'+k), pics):
            save(AS+f'textures/item/gem/{name}.png', im); item_def(name, f'libri:item/gem/{name}')
            dump(AS+f'models/item/gem/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'libri:item/gem/{name}'}})
        for r, im in enumerate((*pics, o.resize((32, 32), 0))): sheet.paste(im, (n*36+2, r*36+2), im)
        for name, rock in ores(g):
            blocks.append('libri:'+name); (diamond if g['rarity'] == 'l' or k in ('ruby', 'onyx') else iron).append('libri:'+name)
            dump(AS+f'blockstates/{name}.json', {'variants': {'': {'model': f'libri:block/gem/{name}'}}}); item_def(name, f'libri:block/gem/{name}')
            dump(AS+f'models/block/gem/{name}.json', {'parent': 'libri:block/gem_ore', 'textures': {'rock': TEX[rock] if ':' in TEX[rock] else f'minecraft:block/{TEX[rock]}', 'gem': f'libri:block/gem/{k}'}})
            dump(DA+f'libri/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'entries': [{'type': 'minecraft:alternatives', 'children': [
                {'type': 'minecraft:item', 'condition': 'minecraft:tool/can_silk_touch', 'name': 'libri:'+name},
                {'type': 'minecraft:item', 'modifier': [{'type': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'}, {'type': 'minecraft:explosion_decay'}], 'name': 'libri:raw_'+k}]}], 'rolls': 1}],
                'random_sequence': f'libri:blocks/{name}'})
        dump(DA+f'libri/advancement/book/gem_{k}.json', {'criteria': {'has': has('libri:raw_'+k, 'libri:'+k, 'libri:flawless_'+k)}, 'requirements': [['has']], 'rewards': {'function': 'libri:guide_note'}})
    os.makedirs('mock', exist_ok=True); w = 17*36
    grid = Image.new('RGBA', (w, 12*36), (70, 70, 74, 255))
    for p in range(3): grid.paste(sheet.crop((p*w, 0, p*w+w, 144)), (0, p*144))
    grid.resize((w*2, 12*72), 0).save('mock/gems.png')

    tag = lambda *v: {'replace': False, 'values': list(v)}
    dump(DA+'libri/tags/block/gem_ores.json', tag(*blocks)); dump(DA+'libri/tags/item/gem_ores.json', tag(*blocks))
    dump(DA+'libri/tags/item/gems/raw.json', tag(*['libri:raw_'+g['id'] for g in GEMS])); dump(DA+'libri/tags/item/gems/cut.json', tag(*['libri:'+g['id'] for g in GEMS])); dump(DA+'libri/tags/item/gems/flawless.json', tag(*['libri:flawless_'+g['id'] for g in GEMS]))
    for kind in ('block', 'item'): dump(DA+f'c/tags/{kind}/ores.json', tag('#libri:gem_ores'))
    dump(AS+'blockstates/gem_light.json', {'variants': {'': {'model': 'minecraft:block/air'}}})
    dump(DA+'minecraft/tags/block/needs_iron_tool.json', tag(*iron)); dump(DA+'minecraft/tags/block/needs_diamond_tool.json', tag(*diamond))
    path = DA+'minecraft/tags/block/mineable/pickaxe.json'; t = json.load(open(path, encoding='utf-8'))
    if '#libri:gem_ores' not in t['values']: t['values'].append('#libri:gem_ores'); dump(path, t)
    for name, parent, icon, items, frame, xp in (('first_gem', 'root', 'raw_opal', '#libri:gems/raw', 0, 0), ('cut_gem', 'first_gem', 'ruby', '#libri:gems/cut', 0, 0), ('flawless_gem', 'cut_gem', 'flawless_azurite', '#libri:gems/flawless', 1, 50)):
        a = {'parent': 'libri:'+parent, 'display': {'title': {'translate': f'advancements.libri.{name}.title'}, 'description': {'translate': f'advancements.libri.{name}.description'}, 'icon': {'id': 'libri:'+icon}}, 'criteria': {'has': has(items)}, 'requirements': [['has']]}
        if frame: a['display']['frame'] = 'goal'
        if xp: a['rewards'] = {'experience': xp}
        dump(DA+f'libri/advancement/{name}.json', a)

    fem = {'turquoise', 'jasper', 'spinel', 'cinnabar'}
    for li, lang in enumerate(('en_us', 'ru_ru', 'uk_ua')):
        path = AS+f'lang/{lang}.json'; d = {k: v for k, v in json.load(open(path, encoding='utf-8')).items() if not k.endswith(('.weapon', '.armor', '.tool')) or k.startswith('gem.libri.kind.')}
        for g in GEMS:
            k, f = g['id'], g['id'] in fem; low = [g['en'], g['ru'].lower(), g['uk'].lower()][li]
            d[f'item.libri.{k}'] = [g['en'], g['ru'], g['uk']][li]
            d[f'item.libri.raw_{k}'] = ['Raw ', 'Необработанная ' if f else 'Необработанный ', 'Необроблена ' if f else 'Необроблений '][li]+low
            d[f'item.libri.flawless_{k}'] = ['Flawless ', 'Безупречная ' if f else 'Безупречный ', 'Бездоганна ' if f else 'Бездоганний '][li]+low
            d[f'block.libri.{k}_ore'] = [g['en']+' Ore', g['ruore']+' руда', g['ukore']+' руда'][li]
            if g['host'] == 'over': d[f'block.libri.deepslate_{k}_ore'] = ['Deepslate '+g['en']+' Ore', 'Глубинносланцевая '+g['ruore'].lower()+' руда', 'Глибосланцева '+g['ukore'].lower()+' руда'][li]
            for part, texts in zip(('weapon', 'armor', 'tool'), PERKS.get(k, ())): d[f'gem.libri.{k}.{part}'] = texts[li].replace('%', '%%').replace('%%s', '%s')
        with open(path, 'w', encoding='utf-8', newline='\n') as fo: fo.write(json.dumps(d, ensure_ascii=False, indent=4)+'\n')

    # ---- the gems tab of the forge: gear and sockets above, the cutting wheel below ----
    im = Image.open(AS+'textures/gui/forge_gems.png').convert('RGBA'); dr = ImageDraw.Draw(im); rnd = random.Random(7)
    def r(x, y, w, h, c): dr.rectangle([x, y, x+w-1, y+h-1], fill=c)
    def slot(x, y, n, a, b):
        r(x-1, y-1, n+2, n+2, a); r(x, y, n, n, (98, 102, 116)); r(x, y, n-1, n-1, (11, 12, 16)); r(x+1, y+1, n-2, n-2, (25, 26, 32))
        for px in ((x-1, y-1), (x+n, y-1), (x-1, y+n), (x+n, y+n)): im.putpixel(px, (*b, 255))
    F, PP, C = R['fire'], R['purple'], R['cyan']; r(37, 19, 158, 80, (30, 27, 31))
    for x in range(158):
        h = 4+2*math.sin(x*.31)+2*math.sin(x*.13+1)+rnd.random()*3
        for j in range(int(h)): q = j/h; im.putpixel((37+x, 98-j), (*(F[3] if q < .3 else F[2] if q < .6 else F[1] if q < .85 else F[0]), 255))
    r(82, 36, 78, 2, PP[2]); r(82, 36, 78, 1, PP[3]); slot(56, 24, 26, F[2], F[3])
    for k in range(3): slot(104+k*26, 28, 18, PP[2], PP[4])
    r(44, 56, 144, 1, (52, 48, 56)); r(108, 56, 16, 1, F[1])
    slot(60, 66, 18, C[2], C[3]); slot(122, 62, 26, C[2], C[3])
    for k in range(22): h = 1 if k < 14 else 7-(k-14); r(89+k, 75-h, 1, 2*h+1, C[3]); im.putpixel((89+k, 75+h), (*C[1], 255))
    r(208, 0, 48, 48, (0, 0, 0, 0)); L = (150, 156, 170)   # a closed socket: crossed chains and a lock, 16x16
    r(208, 0, 16, 16, (14, 13, 18))
    for t in range(16):
        for y in (t, 15-t): im.putpixel((208+t, y), (*((96, 102, 116) if t % 3 else (46, 50, 60)), 255))
    r(212, 7, 8, 6, (20, 16, 24)); r(213, 8, 6, 4, R['gold'][3]); r(213, 8, 6, 1, R['gold'][4]); r(213, 4, 1, 4, L); r(218, 4, 1, 4, L); r(214, 3, 4, 1, L); r(215, 9, 2, 2, (40, 22, 8))
    im.save(AS+'textures/gui/forge_gems.png')
