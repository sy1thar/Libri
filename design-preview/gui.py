"""Draws the GUI textures at game size (textures/gui) and 4x mockups (mock)."""
import os, random, math
from icons import IMG
from kit import *
os.makedirs('textures/gui', exist_ok=True); os.makedirs('mock', exist_ok=True)
A = '../src/main/resources/assets/libri/textures/'
G = R['gold']
TH = {  # outline, frame light/mid/dark, fill, fill2, slot fill, slot dark, slot light, title
 'libri':  dict(o=(20,8,22), f=(G[4],G[3],G[1]), a=(50,30,62), b=(56,35,69), s=(30,17,39), d=(17,8,24), l=(104,70,124), t=(255,226,150)),
 'alch':   dict(o=(22,10,8), f=(G[4],G[3],G[1]), a=(68,41,27), b=(76,47,31), s=(37,21,16), d=(20,10,8), l=(122,80,50), t=(255,226,150)),
 'forge':  dict(o=(10,10,14), f=((150,156,170),(96,102,116),(46,50,60)), a=(47,49,57), b=(53,55,64), s=(25,26,32), d=(11,12,16), l=(98,102,116), t=(255,190,96))}
class Gui:
    def __init__(s, w, h, th): s.im = Image.new('RGBA', (w, h)); s.t = TH[th]; s.d = ImageDraw.Draw(s.im); s.rnd = random.Random(7); s.items = []
    def r(s, x, y, w, h, c): s.d.rectangle([x, y, x+w-1, y+h-1], fill=c)
    def panel(s, x, y, w, h, orn=True):
        t = s.t; s.r(x+2, y, w-4, h, t['o']); s.r(x+1, y+1, w-2, h-2, t['o']); s.r(x, y+2, w, h-4, t['o'])
        s.r(x+2, y+1, w-4, h-2, t['f'][1]); s.r(x+1, y+2, w-2, h-4, t['f'][1])
        s.r(x+2, y+1, w-4, 1, t['f'][0]); s.r(x+1, y+2, 1, h-4, t['f'][0]); s.r(x+2, y+h-2, w-4, 1, t['f'][2]); s.r(x+w-2, y+2, 1, h-4, t['f'][2])
        s.r(x+3, y+3, w-6, h-6, t['o'])
        s.fill(x+4, y+4, w-8, h-8)
        if orn:
            for cx, sx in ((x+4, 1), (x+w-5, -1)):
                for cy, sy in ((y+4, 1), (y+h-5, -1)):
                    for a, b, k in ((0,0,1),(1,0,0),(2,0,0),(3,0,1),(4,0,2),(0,1,0),(0,2,0),(0,3,1),(0,4,2),(1,1,2)): s.im.putpixel((cx+a*sx, cy+b*sy), t['f'][k])
    def fill(s, x, y, w, h):
        t = s.t
        for j in range(h):
            for i in range(w):
                c = t['b'] if s.rnd.random() < .16 else t['a']
                if t is TH['alch'] and (y+j) % 12 == 0: c = t['s']
                if t is TH['alch'] and (y+j) % 12 != 0 and (x+i+((y+j)//12)*37) % 74 == 0: c = t['s']
                if t is TH['forge']:
                    ro = (y+j)//12
                    if (y+j) % 12 == 0 or (x+i+(ro % 2)*12) % 24 == 0: c = tuple(v-9 for v in t['a'])
                s.im.putpixel((x+i, y+j), (*c, 255))
    def slot(s, x, y, n=18, accent=None):  # x, y is the item corner minus one, as in vanilla
        t = s.t; s.r(x, y, n, n, t['l']); s.r(x, y, n-1, n-1, t['d']); s.r(x+1, y+1, n-2, n-2, t['s'])
        if accent:
            for k in range(n):
                for px in ((x+k, y-1), (x+k, y+n), (x-1, y+k), (x+n, y+k)): s.im.putpixel(px, (*accent[1 if k in (0, n-1) else 0], 255))
    def inv(s, x, y):
        for r in range(3):
            for c in range(9): s.slot(x+c*18, y+r*18)
        for c in range(9): s.slot(x+c*18, y+58)
    def rule(s, x, y, w):
        t = s.t; s.r(x, y, w, 1, t['f'][2]); s.r(x+w//2-6, y, 12, 1, t['f'][1])
        for a, b in ((0,-2),(-1,-1),(0,-1),(1,-1),(-2,0),(-1,0),(0,0),(1,0),(2,0),(-1,1),(0,1),(1,1),(0,2)): s.im.putpixel((x+w//2+a, y+b), t['f'][0 if b < 1 else 1])
    def arrow(s, x, y, c, dk):
        for k in range(22):
            h = 1 if k < 14 else 7-(k-14)
            s.r(x+k, y-h, 1, 2*h+1, c); s.im.putpixel((x+k, y+h), (*dk, 255))
    def put(s, it, x, y, n=''): s.items.append((it, x, y, n)); return s
    def copy(s):
        g = object.__new__(Gui); g.__dict__ = dict(s.__dict__); g.im = s.im.copy(); g.d = ImageDraw.Draw(g.im); g.items = []; return g
    def tex(s, name, w=256, h=256):
        c = Image.new('RGBA', (w, h)); c.paste(s.im, (0, 0)); c.save(f'textures/gui/{name}.png')
def van(n): return vanilla(f'item/{n}.png')
BOOK = Image.open(A+'item/book.png').convert('RGBA')
shot = Image.open('C:/Users/Nick/AppData/Local/Temp/claude/cc17f8763009184d/195342dc-858b-49b4-8b81-243113bbb913/images/1.png').convert('RGBA')
def crop(x, y):
    b = np.array(shot.crop((x, y, x+64, y+64))); b[(np.abs(b[..., :3].astype(int)-139) < 3).all(-1)] = 0; e = np.ones((64, 64), bool); e[6:-6, 6:-6] = False; q = b[..., :3].astype(int); e &= (q.max(-1)-q.min(-1) < 4) & ((q.min(-1) > 200) | (abs(q.mean(-1)-55) < 3)); b[e] = 0; return Image.fromarray(b)
TABLE, FORGE = crop(320, 384), crop(391, 384)
def render(parts, w, h, name, tip=None, bg=(44, 47, 60)):
    """parts: (gui, x, y). Items are pasted after the 4x upscale so 32px icons keep their detail."""
    b = Image.new('RGBA', (w, h), (*bg, 255))
    for g, x, y in parts: b.alpha_composite(g.im, (x, y))
    big = b.resize((w*4, h*4), 0)
    for g, x, y in parts:
        for it, ix, iy, n in g.items:
            q = it.resize((64, 64), 0); big.alpha_composite(q, ((x+ix)*4, (y+iy)*4))
            if n:
                l = Image.new('RGBA', (20, 10)); text(l, 18-tw(n), 1, n, (255,255,255), (62,62,62)); big.alpha_composite(l.resize((80, 40), 0), ((x+ix-1)*4, (y+iy+8)*4))
    if tip:
        lines, tx, ty = tip; W = max(tw(l) for l, _ in lines)+8; H = len(lines)*10+8
        l = Image.new('RGBA', (W, H)); d = ImageDraw.Draw(l); d.rectangle([1, 0, W-2, H-1], fill=(22,8,28,246)); d.rectangle([0, 1, W-1, H-2], fill=(22,8,28,246)); d.rectangle([1, 1, W-2, H-2], outline=(*G[2], 255))
        for k, (s_, c) in enumerate(lines): text(l, 4, 5+k*10, s_, c, tuple(v//4 for v in c))
        big.alpha_composite(l.resize((W*4, H*4), 0), (tx*4, ty*4))
    big.convert('RGB').save(f'mock/{name}.png'); return big
WHITE, GREY, LORE, GOLD, GREEN = (255,255,255), (190,180,200), (196,140,240), (255,206,90), (128,255,110)

# ---- 1. creative tab, 195x136 as in vanilla ----
t = Gui(195, 136, 'libri'); t.panel(0, 0, 195, 136)
for r in range(5):
    for c in range(9): t.slot(8+c*18, 17+r*18)
for c in range(9): t.slot(8+c*18, 111)
t.r(174, 17, 14, 112, t.t['l']); t.r(174, 17, 13, 111, t.t['d']); t.r(175, 18, 12, 110, t.t['s'])
t.r(8, 109, 162, 1, G[1]); t.r(76, 109, 26, 1, G[3]); t.tex('creative_tab')
sc = Gui(12, 15, 'libri'); sc.r(0, 0, 12, 15, sc.t['o']); sc.r(1, 1, 10, 13, G[3]); sc.r(1, 1, 10, 1, G[4]); sc.r(1, 1, 1, 13, G[4]); sc.r(1, 13, 10, 1, G[1]); sc.r(10, 1, 1, 13, G[1])
sc.im.alpha_composite(Image.fromarray(Icon(12, 15).gem(mask(lambda d: d.polygon(P((6, 3), (9, 7.5), (6, 12), (3, 7.5)), fill=255), 12, 15), 'cyan').a)); sc.im.save('textures/gui/creative_scroller.png')
def tabspr(sel):
    g = Gui(26, 44, 'libri'); g.panel(0, 0 if sel else 2, 26, 40, False); g.im = g.im.crop((0, 0, 26, 32)); g.d = ImageDraw.Draw(g.im)
    if sel: g.fill(4, 28, 18, 4)
    return g
for n, v in (('creative_tab_selected', True), ('creative_tab_unselected', False)): tabspr(v).im.save(f'textures/gui/{n}.png')
m = t.copy(); text(m.im, 8, 6, 'Libri', m.t['t'], (40, 16, 30))
its = [BOOK]*21+[TABLE, FORGE]+[v for k, v in IMG.items()]
for k, v in enumerate(its): m.put(v, 9+k % 9*18, 18+k//9*18)
m.im.alpha_composite(sc.im, (175, 18))
tb = tabspr(True); tb.put(BOOK, 5, 9)
class V:  # vanilla neighbours
    def __init__(s, p, it, x, y): s.im = vanilla(p); s.items = [(it, x, y, '')]
C = 'gui/sprites/container/creative_inventory/'
render([(V(C+'tab_top_unselected_6.png', vanilla('block/bookshelf.png'), 5, 9), 149, 10), (V(C+'tab_top_unselected_7.png', van('compass_16'), 5, 9), 176, 10), (m, 8, 38), (tb, 8, 10)], 211, 182, 'creative_tab')

# ---- 2. alchemy table: enchanted books are crafted here, 176x190 ----
a = Gui(176, 190, 'alch'); a.panel(0, 0, 176, 190)
a.r(8, 18, 160, 82, a.t['d']); a.r(9, 19, 159, 81, a.t['l']); a.r(9, 19, 158, 80, (34, 22, 48))
for _ in range(60): a.im.putpixel((9+a.rnd.randrange(158), 19+a.rnd.randrange(80)), (*a.rnd.choice([(48,32,68),(62,42,88),(92,64,128)]), 255))
cx, cy = 59, 59
def circ(rad, c, step=1):
    for k in range(0, 720, step): a.im.putpixel((round(cx+rad*math.cos(math.radians(k/2))), round(cy+rad*math.sin(math.radians(k/2)))), (*c, 255))
circ(38, R['purple'][2]); circ(37, R['purple'][3]); circ(33, R['purple'][1]); circ(20, R['purple'][2])
pts = [(cx+33*math.cos(math.radians(k*90-90)), cy+33*math.sin(math.radians(k*90-90))) for k in range(4)]
for k in range(4): a.d.line([pts[k], pts[(k+1) % 4]], fill=(*R['purple'][2], 255))
for k in range(16):
    if k % 4 == 0: continue
    x, y = cx+35.2*math.cos(math.radians(k*22.5)), cy+35.2*math.sin(math.radians(k*22.5)); a.im.putpixel((round(x), round(y)), (*R['cyan'][4], 255))
    if k % 4 == 2: star_ = [(0,0),(1,0),(-1,0),(0,1),(0,-1)]; [a.im.putpixel((round(x)+p, round(y)+q), (*R['cyan'][4 if (p, q) == (0, 0) else 3], 255)) for p, q in star_]
GP = (R['purple'][3], R['purple'][4])
for x, y in ((50, 21), (79, 50), (50, 79), (21, 50)): a.slot(x, y, 18, GP)
a.slot(49, 49, 20, (G[3], G[4])); a.arrow(103, 59, R['purple'][3], R['purple'][1]); a.slot(134, 46, 26, (G[3], G[4]))
a.rule(8, 104, 160); a.inv(7, 107); a.tex('alchemy_table')
m = a.copy(); text(m.im, 8, 7, 'Алхимический стол', m.t['t'], (30, 14, 8)); text(m.im, 147, 80, '12 ур.', GREEN, (20, 50, 16), True)
m.put(van('book'), 51, 51).put(van('blaze_powder'), 51, 22).put(van('lapis_lazuli'), 80, 51, '8').put(van('ender_pearl'), 51, 80, '2').put(van('amethyst_shard'), 22, 51, '4').put(BOOK, 139, 51)
for k, (i, n) in enumerate((('book', '5'), ('lapis_lazuli', '40'), ('ender_pearl', '9'), ('amethyst_shard', '23'), ('blaze_powder', '12'))): m.put(van(i), 8+k*18, 108, n)
render([(m, 8, 8)], 192, 206, 'alchemy_table')

# ---- 3. forge: three modes, tabs on the left ----
def forge(mode):
    g = Gui(204, 190, 'forge')
    for k in range(3):
        y = 12+k*28; sel = k == mode; g.panel(0 if sel else 3, y, 36, 27, False)
        if not sel: g.im.paste(Image.blend(g.im, Image.new('RGBA', g.im.size, (0, 0, 0, 255)), .28).crop((3, y, 39, y+27)), (3, y), g.im.crop((3, y, 39, y+27)))
    g.panel(28, 0, 176, 190)
    y = 12+mode*28; g.r(26, y+4, 6, 19, g.t['a']); g.r(26, y+1, 3, 1, g.t['f'][0]); g.r(26, y+25, 3, 1, g.t['f'][2])
    g.r(36, 18, 160, 82, g.t['d']); g.r(37, 19, 159, 81, g.t['l']); g.r(37, 19, 158, 80, (30, 27, 31))
    for x in range(158):  # embers under the work area
        h = 5+3*math.sin(x*.31)+3*math.sin(x*.13+1)+g.rnd.random()*3
        for j in range(int(h)):
            q = j/h; g.im.putpixel((37+x, 98-j), (*(R['fire'][4] if q < .2 and g.rnd.random() < .55 else R['fire'][3] if q < .4 else R['fire'][2] if q < .65 else R['fire'][1] if q < .85 else R['fire'][0]), 255))
    for _ in range(22):
        g.im.putpixel((40+g.rnd.randrange(152), 60+g.rnd.randrange(28)), (*g.rnd.choice(R['fire'][2:5]), 255))
    F = (R['fire'][2], R['fire'][3])
    if mode == 0:
        g.r(62, 25, 118, 16, g.t['l']); g.r(62, 25, 117, 15, g.t['d']); g.r(63, 26, 116, 14, (14, 13, 16))
        g.slot(54, 54, 18, F); g.slot(98, 54, 18, F); g.r(81, 62, 9, 3, g.t['f'][0]); g.r(84, 59, 3, 9, g.t['f'][0]); g.arrow(124, 63, R['fire'][3], R['fire'][1]); g.slot(158, 50, 26, (G[3], G[4]))
    if mode == 1:
        g.slot(66, 32, 18, F); g.slot(66, 58, 18, F); g.arrow(100, 54, R['cyan'][3], R['cyan'][1]); g.slot(140, 41, 26, (R['cyan'][2], R['cyan'][3]))
    if mode == 2:
        g.slot(56, 41, 26, F)
        for k in range(3):
            x = 104+k*26; g.slot(x, 45, 18, (R['purple'][2], R['purple'][4]))
            g.r(84 if k == 0 else x-7, 53, 19 if k == 0 else 6, 2, R['purple'][2])
    g.rule(36, 104, 160); g.inv(35, 107); return g
def gem_icon():
    i = Icon(); i.add(poly((16, 3), (27, 11), (23, 26), (16, 30), (9, 26), (5, 11)), 'gold', 2)
    i.gem(poly((16, 6), (24, 12), (21, 24), (16, 27), (11, 24), (8, 12)), 'purple'); i.gem(poly((16, 11), (19.5, 15), (16, 21), (12.5, 15)), 'cyan'); return i.outline().img()
GEM = gem_icon(); GEM.save('textures/gui/forge_tab_gems.png')
NAMES = ('Объединение', 'Снятие чар', 'Самоцветы')
for k, n in enumerate(('forge_combine', 'forge_disenchant', 'forge_gems')):
    g = forge(k); g.tex(n); m = g.copy(); text(m.im, 36, 7, 'Кузня: '+NAMES[k], m.t['t'], (30, 14, 8))
    for j, ic in enumerate((vanilla('item/iron_ingot.png'), van('experience_bottle'), GEM)): m.put(ic, (8 if j == k else 10), 17+j*28)
    if k == 0:
        text(m.im, 66, 29, 'Клинок рассвета', WHITE, (50, 50, 50)); m.put(van('diamond_sword'), 55, 55).put(BOOK, 99, 55).put(van('diamond_sword'), 163, 55); text(m.im, 116, 77, 'Цена: 7 ур.', GREEN, (20, 50, 16), True)
    if k == 1: m.put(van('diamond_pickaxe'), 67, 33).put(van('diamond_pickaxe'), 145, 46); text(m.im, 116, 77, 'Вернётся опыт', GREEN, (20, 50, 16), True)
    if k == 2: m.put(van('diamond_chestplate'), 61, 46)
    for j, it in enumerate((van('diamond_sword'), van('diamond_pickaxe'), van('diamond_chestplate'), BOOK)): m.put(it, 36+j*18, 108)
    render([(m, 8, 8)], 220, 206, n)

# ---- 4. artifact menu: 5 artifact slots; the belt has a slot of its own and only adds universal slots ----
KINDS = ('ring', 'necklace', 'pendant', 'bracelet', 'charm', 'belt')
def ghost(n):
    im = np.array(Image.open(A+f'gui/slot/empty_slot_{n}.png').convert('RGBA')); q = im[..., 3] > 0; v = im[..., :3].mean(-1)/140
    for j in range(3): im[..., j][q] = np.clip((112, 78, 136)[j]*v[q], 0, 255)
    return Image.fromarray(im)
def arts(cols):
    ex = cols*18+8 if cols else 0; g = Gui(30+ex, 146, 'libri')
    if cols:  # the belt opens whole columns of five universal slots
        g.panel(0, 0, ex+8, 114)
        for c in range(cols):
            for k in range(5): g.slot(6+c*18, 12+k*18)
        g.r(ex//2+2, 113, 4, 21, g.t['o']); g.r(ex//2+3, 113, 2, 20, G[3]); g.r(ex//2+3, 130, ex//2, 4, g.t['o']); g.r(ex//2+3, 131, ex//2, 2, G[3])
    g.panel(ex, 0, 30, 114)
    for k in range(5): g.slot(ex+6, 12+k*18)
    g.panel(ex, 116, 30, 30, False); g.slot(ex+6, 122, 18, (G[3], G[4]))
    for q in (4, 23): g.r(ex+q, 113, 3, 4, G[1]); g.r(ex+q, 113, 2, 4, G[4])
    g.im.alpha_composite(Image.fromarray(Icon(8, 8).gem(mask(lambda d: d.polygon(P((4, 0), (8, 4), (4, 8), (0, 4)), fill=255), 8, 8), 'cyan').a), (ex+11, 3)); return g
for n in range(4): arts(n).im.save(f'textures/gui/artifact_panel_{n}.png')
os.makedirs('textures/gui/slot', exist_ok=True)
for k in KINDS: ghost(k).save(f'textures/gui/slot/empty_slot_{k}.png')
def button(state):
    g = Gui(14, 14, 'libri'); g.r(1, 0, 12, 14, g.t['o']); g.r(0, 1, 14, 12, g.t['o']); c = {'normal': (G[3], G[1]), 'hover': (G[5], G[3]), 'open': (R['cyan'][3], R['cyan'][1])}[state]
    g.r(1, 1, 12, 12, c[0]); g.r(2, 2, 11, 11, c[1]); g.r(2, 2, 10, 10, {'normal': (50,30,62), 'hover': (82,50,102), 'open': (34,58,78)}[state])
    ic = Icon(14, 14); ic.add(mask(lambda d: (d.ellipse([3.2*S, 4.6*S, 10.8*S, 12*S], fill=255), d.ellipse([5*S, 6.6*S, 9*S, 10.4*S], fill=0)), 14, 14), 'gold', 1.4, 3.2)
    ic.gem(mask(lambda d: d.polygon(P((7, 1.6), (10, 4.3), (7, 7), (4, 4.3)), fill=255), 14, 14), 'cyan'); g.im.alpha_composite(ic.img()); return g
for s in ('normal', 'hover', 'open'): button(s).im.save(f'textures/gui/artifact_button_{s}.png')
class Inv:
    def __init__(s): s.im = vanilla('gui/container/inventory.png').crop((0, 0, 176, 166)); s.items = []
    def put(s, *a): s.items.append((*a, '')); return s
WEAR0 = ('angel_ring', None, 'moon_pendant', None, 'clover_charm', None); WEAR = ('angel_ring', 'dragon_necklace', 'moon_pendant', 'thunder_bracelet', 'clover_charm', 'keeper_belt'); SY = [13+k*18 for k in range(5)]+[123]
def artmock(cols, wear, ext, name, tip=None):
    g = arts(cols); ex = cols*18+8 if cols else 0
    for k, n in enumerate(wear):
        if n: g.put(IMG[n], ex+7, SY[k])
        else: g.im.alpha_composite(ghost(KINDS[k]), (ex+7, SY[k]))
    for k, n in enumerate(ext): g.put(IMG[n], 7+(cols-1-k//5)*18, 13+k % 5*18)
    v = Inv(); b = button('open'); v.im.alpha_composite(b.im, (128, 61))
    for k, n in enumerate([n for n in ARTS if n not in wear and n not in ext][:9]): v.put(IMG[n], 8+k*18, 84)
    render([(v, 96, 12), (g, 68-ex, 16)], 280, 188, name, tip)
ARTS = [n for n in IMG if not n.endswith('_belt')]
artmock(0, WEAR0, (), 'artifacts_plain')
REST = [n for n in ARTS if n not in WEAR]
for c, b in ((1, 'wanderer_belt'), (2, 'guard_belt'), (3, 'keeper_belt')):
    artmock(c, WEAR[:5]+(b,), REST[:[0, 3, 7, 10][c]], f'artifacts_belt_{c}')
s = Image.new('RGBA', (3*24, 22), (198, 198, 198, 255))
for k, n in enumerate(('normal', 'hover', 'open')): s.alpha_composite(button(n).im, (5+k*24, 4))
s.resize((72*8, 22*8), 0).convert('RGB').save('mock/button.png')
