"""Puts the savages (models, animations, textures, sounds) and the art that belongs to them into the mod.
Needs savages.json and sounds/*.wav (generate.py, sounds.py) and the soundfile package for OGG Vorbis."""
import json, math, random, sys
from pathlib import Path
import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent; ROOT = HERE.parent; ASSETS = ROOT/'src/main/resources/assets/libri'; DATA = ROOT/'src/main/resources/data'
sys.path.insert(0, str(ROOT/'design-preview'))
from kit import *
import soundfile

def js(path, data):
    path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(data, indent=2)+'\n', encoding='utf8')
def png(im, name): p = ASSETS/'textures'/(name+'.png'); p.parent.mkdir(parents=True, exist_ok=True); im.save(p)

# ---- models and animations ----
savages = json.loads((HERE/'savages.json').read_text(encoding='utf8'))
for kind, m in savages.items():
    bones = [dict(name=b['name'], parent=b['parent'], pivot=b['pivot'], rot=b['rot'], scale=b['scale'],
                  cubes=[dict(frm=c['frm'], size=c['size'], inflate=c['inflate'], uv=c['uv']) for c in b['cubes']]) for b in m['bones']]
    anims = {n: dict(length=a['length'], bones=a['bones']) for n, a in m['animations'].items()}
    p = ASSETS/'savage'/f'{kind}.json'; p.parent.mkdir(exist_ok=True); p.write_text(json.dumps(dict(bones=bones, animations=anims), separators=(',', ':')), encoding='utf8')
    for s in ('', '_glow'): png(Image.open(HERE/f'{kind}{s}.png'), f'entity/savage/{kind}{s}')

# ---- sounds ----
events = dict(idle=['idle_1', 'idle_2', 'idle_3'], hurt=['hurt_1', 'hurt_2'], death=['death'], roar=['roar_2_mild'], attack=['attack'], hit=['hit'], slash=['slash'], bash=['bash'], fall=['fall'])
out = ASSETS/'sounds/savage'; out.mkdir(parents=True, exist_ok=True)
for f in sum(events.values(), []):
    y, sr = soundfile.read(HERE/'sounds'/f'{f}.wav'); soundfile.write(out/f'{f}.ogg', y, sr, format='OGG', subtype='VORBIS')
js(ASSETS/'sounds.json', {f'entity.savage.{e}': dict(subtitle=f'subtitles.libri.savage.{e}', sounds=[f'libri:savage/{f}' for f in fs]) for e, fs in events.items()})

# ---- items ----
def item(name, model=None):
    js(ASSETS/f'items/{name}.json', dict(model=dict(type='minecraft:model', model=model or f'libri:item/{name}')))
def flat(name, im):
    png(im, f'item/{name}'); js(ASSETS/f'models/item/{name}.json', dict(parent='minecraft:item/generated', textures=dict(layer0=f'libri:item/{name}'))); item(name)

def acheronite():
    """One crystal with many crisp facets. The hue runs from pink at the tip through violet to deep blue; the soul inside tints the facets around it."""
    ramp = [(0, (255, 176, 232)), (.18, (240, 132, 240)), (.38, (186, 98, 246)), (.6, (128, 74, 232)), (.8, (82, 70, 214)), (1, (48, 84, 190))]
    A, F = (19.5, 2), (13, 29.8)                                            # tip and foot
    l1, l2, l3, l4 = (14, 7), (9.6, 13.8), (9, 21), (10, 26.6); r1, r2, r3, r4 = (23, 7.4), (24.4, 13.6), (22.8, 21), (18.8, 27)
    m1, m2, m3 = (17.4, 9.4), (13.4, 15.6), (13, 23.8); n1, n2, n3 = (21, 10.6), (20.4, 16.4), (18, 24)
    faces = [([A, l1, m1], 1.16), ([A, m1, n1], 1.34), ([A, n1, r1], .92), ([l1, l2, m2, m1], 1.04), ([m1, m2, n2, n1], 1.18), ([n1, n2, r2, r1], .76),
             ([l2, l3, m3, m2], .86), ([m2, m3, n3, n2], 1.0), ([n2, n3, r3, r2], .6), ([l3, l4, F, m3], .68), ([m3, F, n3], .88), ([n3, F, r4, r3], .5)]
    res = np.zeros((32, 32, 4), np.uint8); own = np.zeros((32, 32), int)-1
    for k, (pts, light) in enumerate(faces):
        for y, x in np.argwhere(mask(lambda d: d.polygon(P(*pts), fill=255))):
            t = np.clip((y-2)/27+(x-16)*.012, 0, 1); t = round(t*13)/13      # small steps keep it pixel art
            c = np.array([np.interp(t, [q[0] for q in ramp], [q[1][j] for q in ramp]) for j in range(3)])
            c = c*light if light <= 1 else c+(255-c)*(light-1)*1.5
            g = max(0, 1-math.hypot((x-16.4)/7.5, (y-18.5)/9.5)); c = c+(np.array((70, 226, 232))-c)*(round(g*5)/5)*.55
            if k in (2, 5, 8, 11) and x >= 21 and y > 9: c = c+(np.array((64, 190, 235))-c)*.28   # cool light on the far edge
            res[y, x] = (*np.clip(c, 0, 255).astype(int), 255); own[y, x] = k
    hull = mask(lambda d: d.polygon(P(A, l1, l2, l3, l4, F, r4, r3, r2, r1), fill=255))
    for y, x in np.argwhere(hull & (own < 0)):                            # pixels lost where several facets meet
        q = min(np.argwhere(own >= 0), key=lambda v: (v[0]-y)**2+(v[1]-x)**2); res[y, x] = res[q[0], q[1]]
    res[~hull] = 0; own[~hull] = -1; own[hull & (own < 0)] = 99; m = hull
    for y, x in np.argwhere(m):                                           # bright ridges between facets that face the light
        if x and own[y, x-1] >= 0 and own[y, x-1] != own[y, x] and own[y, x] in (1, 4, 7): res[y, x, :3] = (res[y, x, :3]*.45+np.array((255, 226, 255))*.55).astype(int)
    soul = hx('38b6e0 6cf0e2 b8fff0 ffffff')
    for y, x in np.argwhere(m):                                           # a small flame
        v = (y-13)/10.5
        if 0 <= v <= 1:
            w = 2.9*math.sin(math.pi*v**1.5)**.9; d = abs(x-16.2+.9*math.sin(v*5))
            if d < w: res[y, x, :3] = soul[3 if d < w*.3 and .45 < v < .85 else 2 if d < w*.55 and v > .3 else 1 if d < w*.8 else 0]
    for x, y in ((18, 4), (17, 5), (12, 11), (11, 12), (11, 13), (22, 9)): res[y, x, :3] = (255, 244, 255)
    p = np.pad(m, 1); o = (p[2:, 1:-1] | p[:-2, 1:-1] | p[1:-1, 2:] | p[1:-1, :-2]) & ~m
    for y, x in np.argwhere(o): res[y, x] = (*((84, 24, 92) if y < 10 else (52, 20, 96) if y < 20 else (22, 24, 84)), 255)
    return Image.fromarray(res)
flat('acheronite', acheronite())

EGG = ['......####......', '.....#abba#.....', '....#abaaca#....', '...#abaaaaca#...', '...#aammmmaa#...', '..#aammmmmmaa#..', '..#ammmmmmmmc#..', '..#amoommoomc#..',
       '..#amogmmogmc#..', '..#ammmmmmmmc#..', '..#aammoommac#..', '..#caamomoacc#..', '...#caaaaacc#...', '...#ccvaaccc#...', '....##cccc##....', '......####......']
from importlib import util
spec = util.spec_from_file_location('gen', HERE/'generate.py'); gen = util.module_from_spec(spec); spec.loader.exec_module(gen)
for kind in savages:
    fur = gen.KINDS[kind].get('fur', gen.BASE['fur']); im = Image.new('RGBA', (16, 16)); rnd = random.Random(kind)
    col = {'#': tuple(v//2 for v in fur[0]), 'a': fur[2], 'b': fur[4], 'c': fur[1], 'm': (218, 203, 173), 'o': (13, 10, 18), 'g': (255, 170, 255) , 'v': (173, 63, 224)}
    for y, row in enumerate(EGG):
        for x, k in enumerate(row):
            if k == '.': continue
            c = col[k]
            if k == 'm': c = tuple(v-rnd.choice((0, 0, 14, 28)) for v in c)
            im.putpixel((x, y), (*c, 255))
    mark = {'club': [(3, 6), (3, 7)], 'sword': [(7, 5), (7, 6), (7, 7), (8, 5)], 'shield': [(5, 6), (10, 6), (6, 6), (9, 6)], 'small': [(5, 9), (10, 9)]}[kind]
    for p in mark: im.putpixel(p, (134, 84, 63, 255) if kind != 'club' else (240, 230, 205, 255))
    for p in ((2, 10), (12, 5), (13, 9)): im.putpixel(p, (220, 124, 248, 255))
    flat(f'savage_{kind}_spawn_egg', im)

# ---- blocks ----
def tile(name, fn, seed=3):
    r = random.Random(seed); im = Image.new('RGBA', (16, 16)); px = [[fn(x, y, r) for x in range(16)] for y in range(16)]
    for y in range(16):
        for x in range(16): im.putpixel((x, y), (*px[y][x], 255))
    png(im, f'block/{name}')
def rock(x, y, r):
    v = math.sin(x*math.pi/4+1.3*math.sin(y*math.pi/8*2))+math.sin(y*math.pi/4+1.1*math.cos(x*math.pi/8*2))
    if .05 < v < .22 and r.random() < .55: return hx('7a24ad ad3fe0')[r.random() < .3]
    return hx('241e2d 332b40 443a54 584c6c')[max(0, min(3, int(1.4+v*.8+r.uniform(-.8, .8))))]
tile('meteorite', rock)
def shard(x, y, r):
    f = (x+y//2) % 6; g = (x*2-y) % 9
    return R['purple'][max(1, min(5, (4 if f == 0 else 3 if f < 3 else 2)+(1 if g == 0 else 0)+r.choice((0, 0, 0, -1))))]
tile('meteor_crystal', shard)
for n in ('meteorite', 'meteor_crystal'):
    js(ASSETS/f'models/block/{n}.json', dict(parent='minecraft:block/cube_all', textures=dict(all=f'libri:block/{n}')))
    js(ASSETS/f'blockstates/{n}.json', dict(variants={'': dict(model=f'libri:block/{n}')})); item(n, f'libri:block/{n}')

tile('altar_stone', lambda x, y, r: hx('4b4068')[0] if x in (0,) or y in (0,) else hx('1c1728')[0] if x == 15 or y == 15 else r.choice(hx('2e2740 352d4a 292238 3b3252')), 2)
def top(x, y, r):
    d = math.hypot(x-7.5, y-7.5); a = math.degrees(math.atan2(y-7.5, x-7.5)) % 45
    if x in (0, 15) or y in (0, 15): return hx('5a4c80 4b4068')[r.random() < .5]
    if 5.7 <= d < 6.7: return R['cyan'][3 if r.random() < .8 else 4]
    if 3 <= d < 3.9: return R['purple'][4]
    if d < 5.7 and a < 9 and d > 3.8: return R['purple'][3]
    return r.choice(hx('241d33 2a2340 1f192c'))
tile('altar_top', top, 5)
def rune(x, y, r):
    G = {3: '..#...##..#..#..', 4: '..##..#..#.#.#..', 5: '..#.#..##..##...', 6: '..#...#..#.#.#..', 7: '..#...##...#..#.'}
    if G.get(y % 10, '.'*16)[x] == '#': return R['cyan'][4 if r.random() < .3 else 3]
    return r.choice(hx('2e2740 352d4a 292238'))
tile('altar_rune', rune, 6)

def uv(f, a, b):
    (x1, y1, z1), (x2, y2, z2) = a, b
    return dict(up=[x1, z1, x2, z2], down=[x1, 16-z2, x2, 16-z1], north=[16-x2, 16-y2, 16-x1, 16-y1], south=[x1, 16-y2, x2, 16-y1], west=[z1, 16-y2, z2, 16-y1], east=[16-z2, 16-y2, 16-z1, 16-y1])[f]
def box(a, b, tex, rot=None, glow=False, **faces):
    e = {'from': a, 'to': b}
    if rot: e['rotation'] = dict(angle=rot[1], axis=rot[0], origin=rot[2])
    if glow: e['light_emission'] = 15; e['shade'] = False
    e['faces'] = {f: dict(uv=[max(0, min(16, v)) for v in uv(f, a, b)], texture='#'+faces.get(f, tex)) for f in ('north', 'east', 'south', 'west', 'up', 'down')}; return e
E = [box([1, 0, 1], [15, 2, 15], 'altar_stone'), box([4, 2, 4], [12, 8, 12], 'altar_stone', north='altar_rune', south='altar_rune', east='altar_rune', west='altar_rune'),
     box([2.5, 2, 2.5], [13.5, 3, 13.5], 'libri_gold'), box([0, 8, 0], [16, 10.5, 16], 'altar_stone', up='altar_top')]
for x, z, s in ((1.2, 1.2, -1), (12.8, 1.2, 1), (1.2, 12.8, -1), (12.8, 12.8, 1)):   # crystals on the corners
    E += [box([x-.4, 10.5, z-.4], [x+2.4, 11.2, z+2.4], 'libri_gold'), box([x+.3, 11, z+.3], [x+1.7, 14.4, z+1.7], 'meteor_crystal', ('z', 22.5*-s, [x+1, 11, z+1]), True)]
E += [box([3.8, 12.2, 5], [8, 12.6, 11.4], 'libri_leather', ('z', -22.5, [8, 12.2, 8])), box([8, 12.2, 5], [12.2, 12.6, 11.4], 'libri_leather', ('z', 22.5, [8, 12.2, 8])),   # the open book floats
      box([4.2, 12.6, 5.4], [8, 13.3, 11], 'alchemy_page', ('z', -22.5, [8, 12.2, 8])), box([8, 12.6, 5.4], [11.8, 13.3, 11], 'alchemy_page', ('z', 22.5, [8, 12.2, 8])), box([7.3, 10.5, 7.3], [8.7, 11.8, 8.7], 'meteor_crystal', None, True)]
used = sorted({f['texture'][1:] for e in E for f in e['faces'].values()})
js(ASSETS/'models/block/rune_altar.json', dict(parent='minecraft:block/block', ambientocclusion=True, textures=dict(particle='libri:block/altar_stone', **{t: f'libri:block/{t}' for t in used}), elements=E))
js(ASSETS/'blockstates/rune_altar.json', dict(variants={f'facing={d}': dict(model='libri:block/rune_altar', **({'y': y} if y else {})) for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}))
item('rune_altar', 'libri:block/rune_altar')

# ---- the altar's screen, 176x190 ----
src = (ROOT/'design-preview/gui.py').read_text(encoding='utf8'); src = src[src.index('G = R['):src.index('def van(n)')]; exec(src)
a = Gui(176, 190, 'libri'); a.panel(0, 0, 176, 190)
a.r(8, 18, 160, 82, a.t['d']); a.r(9, 19, 159, 81, a.t['l']); a.r(9, 19, 158, 80, (19, 14, 34))
for _ in range(70): a.im.putpixel((9+a.rnd.randrange(158), 19+a.rnd.randrange(80)), (*a.rnd.choice([(33, 26, 58), (22, 44, 62), (92, 64, 128)]), 255))
def circ(cx, cy, rad, c):
    for k in range(720): a.im.putpixel((round(cx+rad*math.cos(math.radians(k/2))), round(cy+rad*math.sin(math.radians(k/2)))), (*c, 255))
def spark(x, y):
    for p, q in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)): a.im.putpixel((round(x)+p, round(y)+q), (*R['cyan'][5 if (p, q) == (0, 0) else 3], 255))
cy = 55
for cx, k in ((36, 'purple'), (82, 'cyan'), (142, 'purple')):   # book, shards, finished book
    r = 21 if cx == 142 else 18; circ(cx, cy, r, R[k][2]); circ(cx, cy, r-2, R[k][1])
    for q in range(4): spark(cx+r*math.cos(math.radians(q*90+45)), cy+r*math.sin(math.radians(q*90+45)))
a.r(57, cy, 5, 1, R['cyan'][4]); a.r(59, cy-2, 1, 5, R['cyan'][4])
a.slot(26, 45, 20, (G[3], G[4])); a.slot(73, 46, 18, (R['cyan'][2], R['cyan'][3])); a.slot(129, 42, 26, (G[3], G[4]))
for k in range(15): h = 1 if k < 8 else 7-(k-8); a.r(103+k, cy-h, 1, 2*h+1, R['cyan'][3]); a.im.putpixel((103+k, cy+h), (*R['cyan'][1], 255))
a.rule(8, 104, 160); a.inv(7, 107)
c = Image.new('RGBA', (256, 256)); c.paste(a.im, (0, 0)); png(c, 'gui/rune_altar')

# a sheet to look at
W = Image.new('RGBA', (880, 420), (60, 64, 76, 255)); x = 10
for n in ['item/acheronite']+[f'item/savage_{k}_spawn_egg' for k in savages]+['block/meteorite', 'block/meteor_crystal', 'block/altar_top', 'block/altar_rune']:
    q = Image.open(ASSETS/'textures'/(n+'.png')).resize((90, 90), 0); W.alpha_composite(q, (x, 10)); x += 96
W.alpha_composite(a.im.resize((352, 380), 0).crop((0, 0, 352, 300)), (10, 110)); W.save(sys.argv[1]); print('ok')
