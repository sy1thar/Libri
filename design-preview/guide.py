"""Draws the Book of Libri: its item, its screen (textures/gui/guide.png) and the background of the advancements tab."""
import os, random
from kit import *
OUT = '../src/main/resources/assets/libri/textures/'
G, PU, W = R['gold'], R['purple'], (255, 255, 255)

# ---- item, 32x32 ----
def item():
    i = Icon()
    i.add(poly((7, 5), (25, 3), (28, 6), (28, 27), (10, 30), (7, 27)), 'bone', 1.5, 3)
    i.add(poly((5, 5), (23, 3), (25, 5), (25, 25), (7, 28), (5, 26)), 'purple', 2.5, 2)
    i.add(poly((5, 5), (8, 4.6), (8, 27.8), (7, 28), (5, 26)), 'gold', 1.2, 2.2)
    for x, y in ((21, 4), (21, 21.5)): i.add(poly((x, y), (25, y), (25, y+4.5), (x+1.5, y+4)), 'gold', 1.2, 3)
    i.add(ell(15.8, 15.2, 5.4, 6), 'gold', 1.6, 2.8)
    i.gem(poly((15.8, 10.6), (19.4, 15.2), (15.8, 19.8), (12.2, 15.2)), 'cyan')
    i.add(poly((20, 26), (23, 25.4), (23, 31), (21.5, 29.6), (20, 31)), 'red', 1.2, 3)
    return i.outline((22, 6, 36)).img()
item().save(OUT+'item/guide.png')

# ---- screen, 312x196 in a 512x256 sheet ----
rnd = random.Random(11)
im = Image.new('RGBA', (512, 256)); d = ImageDraw.Draw(im)
def r(x, y, w, h, c): d.rectangle([x, y, x+w-1, y+h-1], fill=c)
INK, PAPER, PAPER2, EDGE = (58, 34, 24), (236, 219, 180), (229, 210, 168), (196, 168, 118)
def cover(x, y, w, h):
    r(x+2, y, w-4, h, (16, 6, 22)); r(x, y+2, w, h-4, (16, 6, 22)); r(x+1, y+1, w-2, h-2, (16, 6, 22))
    r(x+2, y+1, w-4, h-2, (66, 28, 92)); r(x+1, y+2, w-2, h-4, (66, 28, 92)); r(x+2, y+1, w-4, 1, (112, 58, 146)); r(x+1, y+2, 1, h-4, (112, 58, 146)); r(x+2, y+h-2, w-4, 1, (40, 14, 58))
    for _ in range(w*h//14): im.putpixel((x+3+rnd.randrange(w-6), y+3+rnd.randrange(h-6)), (*rnd.choice([(58, 24, 82), (74, 33, 102)]), 255))
def paper(x, y, w, h, spine):  # spine: side on which the page bends into the book, 1 right, -1 left
    r(x, y, w, h, EDGE); r(x, y, w-1, h-1, PAPER)
    for j in range(h-1):
        for i in range(w-1):
            c = PAPER2 if rnd.random() < .07 else PAPER; k = (w-1-i) if spine > 0 else i+1
            if k <= 9: f = .72+.028*k; c = tuple(int(v*f) for v in c)
            elif min(i, w-2-i, j, h-2-j) == 0: c = (214, 191, 145)
            im.putpixel((x+i, y+j), (*c, 255))
cover(20, 0, 292, 196)
for k in range(3): r(27+k, 189-k, 278-2*k, 1, EDGE if k % 2 else (222, 203, 160))
paper(27, 7, 139, 181, 1); paper(166, 7, 139, 181, -1); r(165, 7, 2, 181, (120, 92, 62))
for cx, sx in ((21, 1), (310, -1)):  # gold corners
    for cy, sy in ((1, 1), (194, -1)):
        for a in range(12):
            for b in range(12-a):
                c = G[4] if a+b < 3 else G[1] if a+b == 11 else G[3] if (a+b) % 5 else G[2]
                if a < 5 or b < 5: im.putpixel((cx+a*sx, cy+b*sy), (*c, 255))
for x in (34, 176):  # rule below both headings
    r(x, 28, 122, 1, (176, 138, 84)); r(x+49, 28, 24, 1, (132, 84, 40))
    for a, b in ((0, -2), (-1, -1), (0, -1), (1, -1), (-2, 0), (-1, 0), (0, 0), (1, 0), (2, 0), (-1, 1), (0, 1), (1, 1), (0, 2)): im.putpixel((x+61+a, 28+b), (*(PU[3] if abs(a)+abs(b) < 2 else PU[1]), 255))

def spr(x, y, fn, w, h, c, dark):
    m = mask(fn, w, h); n = np.pad(m, 1); o = (n[2:, 1:-1] | n[:-2, 1:-1] | n[1:-1, 2:] | n[1:-1, :-2]) & ~m
    for b, a in np.argwhere(o): im.putpixel((x+int(a), y+int(b)), (*dark, 255))
    for b, a in np.argwhere(m): im.putpixel((x+int(a), y+int(b)), (*c, 255))
# tabs, 26x24: closed at v=200 u=0, open at u=28
for u, open_ in ((0, False), (28, True)):
    c = (104, 50, 136) if open_ else (62, 28, 84); x0 = u if open_ else u+3
    r(x0+1, 200, u+26-x0-1, 24, (16, 6, 22)); r(x0, 201, u+26-x0, 22, (16, 6, 22)); r(x0+1, 201, u+26-x0-1, 22, c)
    r(x0+1, 201, u+26-x0-1, 1, G[4] if open_ else (104, 58, 132)); r(x0+1, 222, u+26-x0-1, 1, G[2] if open_ else (38, 14, 54)); r(x0+1, 201, 1, 22, G[4] if open_ else (104, 58, 132))
# page arrows 14x10: right at u=56, hovered 72; left at 88, hovered 104
for u, sgn, c in ((56, 1, (132, 84, 40)), (72, 1, PU[3]), (88, -1, (132, 84, 40)), (104, -1, PU[3])):
    q = lambda *p: P(*[(x if sgn > 0 else 14-x, y) for x, y in p])
    spr(u, 200, lambda dr: dr.polygon(q((1, 3.5), (7, 3.5), (7, 1), (13, 5), (7, 9), (7, 6.5), (1, 6.5)), fill=255), 14, 10, c, INK)
def lock(dr): dr.ellipse([2.5*S, 1*S, 9.5*S, 9*S], fill=255); dr.ellipse([4.2*S, 2.7*S, 7.8*S, 8*S], fill=0); dr.rectangle([1.2*S, 6*S, 10.8*S, 12.8*S], fill=255)
spr(120, 200, lock, 12, 14, (150, 112, 62), INK); r(125, 208, 2, 3, INK)
def slot(x, y, n, c): r(x, y, n, n, c); r(x+1, y+1, n-2, n-2, (205, 180, 134)); r(x+1, y+1, n-2, 1, (176, 146, 98)); r(x+1, y+1, 1, n-2, (176, 146, 98))
slot(136, 200, 18, (132, 98, 58)); slot(156, 200, 26, PU[2])          # ingredient, result
spr(184, 200, lambda dr: dr.polygon(P((1, 4), (9, 4), (9, 1), (15, 6), (9, 11), (9, 8), (1, 8)), fill=255), 16, 12, (150, 104, 56), INK)
im.save(OUT+'gui/guide.png')

# ---- advancements background, a 16x16 tile ----
t = Image.new('RGBA', (16, 16)); rnd = random.Random(3)
for y in range(16):
    for x in range(16): t.putpixel((x, y), (*rnd.choice([(38, 24, 50), (42, 27, 55), (35, 22, 46)]), 255))
for y, off in ((0, 0), (8, 8)):
    for x in range(16): t.putpixel((x, y+7), (22, 13, 30, 255)); t.putpixel((x, y), (54, 36, 69, 255))
    for k in range(8): t.putpixel(((off+15) % 16, y+k), (22, 13, 30, 255))
os.makedirs(OUT+'gui/advancements/backgrounds', exist_ok=True); t.save(OUT+'gui/advancements/backgrounds/libri.png')

if __name__ == '__main__':
    os.makedirs('mock', exist_ok=True); b = Image.new('RGBA', (1024+280, 512), (90, 90, 90, 255)); q = im.resize((1024, 512), 0); b.paste(q, (0, 0), q)
    q = item().resize((256, 256), 0); b.paste(q, (1036, 0), q); b.paste(t.resize((128, 128), 0), (1036, 300)); b.save('mock/guide.png')
