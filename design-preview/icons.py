import math, os
from kit import *
W = (255, 255, 255)
def band(i, ramp, t=3.6): return i.add(ring(16, 20, 9.2, 9.2, t), ramp, 2.2)
def arc(cx, cy, rx, ry, a0, a1, n=30): return [(cx+rx*math.cos(math.radians(a0+(a1-a0)*k/n)), cy+ry*math.sin(math.radians(a0+(a1-a0)*k/n))) for k in range(n+1)]
def chain(i, pts, ramp):
    last = None; k = 0
    for x, y in pts:
        p = (int(x), int(y))
        if p == last: continue
        i.px(R[ramp][4 if k % 3 == 0 else 3 if k % 3 == 1 else 1], p); last = p; k += 1
    return i
def star(i, x, y, c=W, d=None):
    i.px(c, (x, y)); i.px(d or c, (x-1, y), (x+1, y), (x, y-1), (x, y+1)); return i
def cuff(i, ramp):
    i.add(ring(16, 13, 12, 6.5, 2.2, 1.8), ramp, 1.5, 1.6)
    front = (ell(16, 13, 13, 7.5) | ell(16, 20, 13, 7.5) | mask(lambda d: d.rectangle([3*S, 13*S, 29*S, 20*S], fill=255))) & ~ell(16, 12.2, 11, 6)
    front[:12] = False
    return i.add(front, ramp, 3)

def angel_ring():
    i = Icon()
    for sx in (-1, 1):
        f = lambda a: a if sx > 0 else 180-a
        for y, a, l, w in ((22, -28, 9.5, 2.1), (20, -4, 11.5, 2.4), (18, 20, 13, 2.6), (16, 42, 14, 2.6)):
            i.add(leaf(16+sx*5.5, y, f(a), l, w), 'feather', 2, 3.3, 1.2)
    i.add(ring(16, 21, 8, 8, 3.2), 'gold', 2)
    i.add(ring(16, 4, 6, 2.6, 1.6, 1.2), 'gold', 1, 4, .8, False)
    i.add(poly((16, 8.5), (20.5, 13), (16, 18), (11.5, 13)), 'gold', 2)
    i.gem(poly((16, 9.8), (19, 13), (16, 16.6), (13, 13)), 'cyan')
    return i.outline((38, 24, 40))
def salamander():
    i = band(Icon(), 'obsid')
    i.px(R['fire'][3], (8, 18), (9, 19), (8, 20), (9, 25), (10, 26), (22, 26), (23, 25), (23, 19), (22, 18), (15, 27), (16, 28), (17, 27))
    i.px(R['fire'][4], (8, 19), (10, 25), (22, 25), (23, 18), (16, 27))
    i.add(poly((16, 1), (18, 5), (20.5, 4.5), (22.5, 10), (20, 14.5), (16, 16), (12, 14.5), (9.5, 10), (11.5, 6), (13.5, 7)), 'fire', 4, 2.6, 1.2)
    i.add(poly((16, 6.5), (18.8, 11), (16, 14.8), (13.2, 11)), 'fire', 2, 4.3, .8, False)
    return i.outline((40, 8, 10))
def tide():
    i = band(Icon(), 'silver')
    for s in (-1, 1):
        i.add(stroke([(16+s*3, 14), (16+s*7, 13.5), (16+s*10, 10.5), (16+s*9.5, 7), (16+s*7, 7), (16+s*6.8, 9)], 2.2), 'blue', 1.3, 3)
    i.gem(poly((16, 2), (19, 7), (20.4, 10.5), (18.6, 14), (16, 15), (13.4, 14), (11.6, 10.5), (13, 7)), 'cyan')
    i.px(W, (14, 9), (14, 10), (15, 7))
    return i.outline((8, 18, 44))
def blood():
    i = band(Icon(), 'iron')
    for s in (-1, 1): i.add(poly((16+s*2, 12.5), (16+s*6.6, 11), (16+s*4.6, 20)), 'bone', 1.4, 3.6, 1)
    i.add(poly((16, 1), (23, 7.5), (20, 14), (12, 14), (9, 7.5)), 'iron', 2)
    i.gem(poly((16, 2.6), (21, 7.6), (18.8, 12.6), (13.2, 12.6), (11, 7.6)), 'red')
    i.add(ell(16, 22.5, 1.6, 2.2) | poly((16, 17.5), (17.5, 22), (14.5, 22)), 'red', 1.5, 3)
    return i.outline((20, 4, 12))
def dragon():
    i = Icon(); pts = arc(16, 8, 12.5, 14.5, 195, -15, 14)
    for k, (x, y) in enumerate(pts): i.add(ell(x, y, 2.3), 'obsid' if k % 2 else 'purple', 2, 2.8)
    for s in (-1, 1): i.add(poly((16+s*4, 16), (16+s*9, 17), (16+s*5, 30.5), (16+s*3, 27)), 'gold', 1.8)
    i.add(ell(16, 22, 6.3, 6.3), 'gold', 2); i.gem(ell(16, 22, 4.6, 4.6), 'purple')
    i.flat(ell(16, 22, 1.1, 4), (20, 4, 34)); i.px(W, (13, 20)); return i.outline((16, 6, 28))
def wolf():
    i = Icon(); i.add(stroke(arc(16, 5, 12.5, 13, 185, -5), 2), 'leather', 1.2, 3)
    for a, l in ((160, 7), (20, 7), (128, 9), (52, 9), (90, 12.5)):
        x, y = 16+12.5*math.cos(math.radians(a)), 5+13*math.sin(math.radians(a)); w = 1.7+l*.09
        dx = (16-x)*.10
        i.add(poly((x-w, y-.5), (x+w, y-.5), (x+w*.7+dx, y+l*.55), (x+dx*2, y+l)), 'bone', 1.8, 3.4, 1)
        i.add(mask(lambda d: d.rectangle([(x-w)*S, (y-1.5)*S, (x+w)*S, (y+1)*S], fill=255)), 'red', 1, 3)
    return i.outline((30, 14, 12))
def pend(i, ramp, y=11):
    chain(i, [(5+(k/24)*10.5, 1+(k/24)**1.3*y) for k in range(25)], ramp); return chain(i, [(26-(k/24)*10.5, 1+(k/24)**1.3*y) for k in range(25)], ramp)
def phoenix():
    i = chain(Icon(), arc(16, 1, 13, 13, 175, 5, 60), 'gold')
    for s in (-1, 1):
        f = lambda a: a if s > 0 else 180-a
        for a, l in ((-22, 9), (4, 11.5), (30, 13)): i.add(leaf(16+s*2, 20, f(a), l, 2.1), 'fire', 2, 2.8 if a < 30 else 3.6, 1.2)
        i.add(leaf(16+s, 23, -90+s*22, 8.5, 1.6), 'red', 1.5, 3)
    i.add(leaf(16, 23, -90, 8.8, 1.9), 'fire', 1.6, 3.4); i.add(ell(16, 13.2, 2.5, 2.5), 'gold', 2, 3)
    i.gem(poly((16, 14.5), (19.6, 19), (16, 25), (12.4, 19)), 'fire'); i.px(W, (15, 18)); i.px((40, 8, 10), (16, 12)); i.px(R['fire'][2], (19, 13), (20, 14)); i.px(R['fire'][4], (15, 9), (16, 8), (14, 8), (13, 9), (18, 9))
    return i.outline((52, 10, 8))
def moon():
    i = pend(Icon(), 'silver', 8); i.add(ell(16, 9.5, 2, 2), 'silver', 1.5, 3)
    i.add(ell(15.5, 20, 10, 10) & ~ell(19.8, 17.4, 7.9, 7.9), 'moon', 3, 3.1, 1.3)
    i.px(R['moon'][1], (8, 21), (9, 21), (11, 26), (12, 26), (8, 17)); i.gem(poly((20, 13), (22.8, 17.5), (20, 22), (17.2, 17.5)), 'blue')
    star(i, 27, 11, W, R['moon'][2]); star(i, 28, 24, W, R['moon'][2]); return i.outline((18, 22, 54))
def titan():
    i = cuff(Icon(), 'bronze')
    for x, y in ((6, 18), (25, 18), (9, 22), (22, 22)): i.px(R['bronze'][5], (x, y)); i.px(R['bronze'][0], (x+1, y+1), (x, y+1), (x+1, y))
    i.add(poly((11, 15.5), (21, 15.5), (24, 21), (20, 27.5), (12, 27.5), (8, 21)), 'iron', 2, 2.8)
    i.gem(poly((12.5, 17), (19.5, 17), (22, 21), (19, 26), (13, 26), (10, 21)), 'green'); return i.outline((30, 14, 10))
def thunder():
    i = cuff(Icon(), 'blue'); i.add(ring(16, 20.6, 12.4, 6.6, 1.3) & mask(lambda d: d.rectangle([0, 23*S, 32*S, 32*S], fill=255)), 'gold', 1, 3.5)
    i.add(poly((18.5, 6), (9.5, 20), (14.8, 20), (12, 31), (23.4, 16.2), (17.4, 16.2), (21.5, 6)), 'fire', 2, 4, 1)
    i.px(R['cyan'][5], (5, 9), (6, 8), (6, 7), (26, 9), (27, 8), (27, 10), (4, 25), (28, 25)); return i.outline((10, 14, 48))
def belt_base(i, ramp, trim):
    b = poly((1.5, 9.5), (8, 12), (16, 12.8), (24, 12), (30.5, 9.5), (30.5, 17.5), (24, 20.4), (16, 21.2), (8, 20.4), (1.5, 17.5)); i.add(b, ramp, 2)
    for k in range(2, 30, 2 if trim == 'bone' else 1):
        y = 1-abs(k-15.5)/14.5; y = 1-(1-y)**2
        i.px(R[trim][3], (k, int(10.8+y*2.6))); i.px(R[trim][2], (k, int(16+y*3.2)))
    return i
def wanderer():
    i = belt_base(Icon(), 'leather', 'bone')
    for x in (6.5, 25.5):
        i.add(poly((x-4.2, 16.5), (x+4.2, 16.5), (x+4.6, 26), (x+2.5, 28), (x-2.5, 28), (x-4.6, 26)), 'bronze', 2.5, 2.4)
        i.add(poly((x-4.6, 15.5), (x+4.6, 15.5), (x+4, 20), (x, 22.6), (x-4, 20)), 'leather', 2, 3); i.px(R['gold'][4], (int(x), 21)); i.px(R['gold'][5], (int(x), 20))
    i.add(mask(lambda d: d.rounded_rectangle([11*S, 10.5*S, 21*S, 23.5*S], 12, fill=255)) & ~mask(lambda d: d.rectangle([13.4*S, 13*S, 18.6*S, 21*S], fill=255)), 'gold', 1.6)
    i.add(mask(lambda d: d.rectangle([15*S, 15.8*S, 20*S, 18*S], fill=255)), 'gold', 1, 4); return i.outline((28, 14, 10))
def keeper():
    i = belt_base(Icon(), 'purple', 'gold')
    for x, y, g in ((3.6, 13.6, 'red'), (8.6, 15.8, 'green'), (23.4, 15.8, 'fire'), (28.4, 13.6, 'blue')): i.gem(ell(x, y, 1.7, 2.3), g)
    i.add(poly((16, 8), (21, 12), (21, 21.5), (16, 26), (11, 21.5), (11, 12)), 'gold', 2)
    i.gem(poly((16, 10.8), (19.2, 13.4), (19.2, 20), (16, 23.2), (12.8, 20), (12.8, 13.4)), 'cyan'); i.px(W, (14, 14), (14, 15))
    return i.outline((22, 8, 36))
def guard():
    i = belt_base(Icon(), 'blue', 'silver')
    for x, y in ((5, 14.5), (10, 16.2), (22, 16.2), (27, 14.5)): i.add(poly((x-1.9, y-4), (x+1.9, y-4), (x+1.9, y+4), (x-1.9, y+4)), 'silver', 1.5, 2.8); i.px(R['blue'][4], (int(x), int(y)))
    i.add(poly((16, 25.5), (10.5, 20.5), (10.5, 10), (16, 8.6), (21.5, 10), (21.5, 20.5)), 'silver', 2, 2.8)
    i.gem(poly((16, 22.6), (12.8, 19.4), (12.8, 12), (16, 11), (19.2, 12), (19.2, 19.4)), 'red'); return i.outline((12, 16, 40))
def clover():
    i = Icon(); i.add(stroke([(16, 16), (17, 23), (21, 29.5)], 2), 'green', 1.2, 2)
    for a in (45, 135, 225, 315):
        c, s = math.cos(math.radians(a)), -math.sin(math.radians(a)); x, y = 16+c*7, 14.5+s*7; q = 3.1
        i.add(ell(x+s*q, y-c*q, 4) | ell(x-s*q, y+c*q, 4) | poly((16, 14.5), (x+s*6.3, y-c*6.3), (x-s*6.3, y+c*6.3)), 'green', 3, 3, 1.2)
        for k in (3, 5, 7): i.px(R['green'][5], (int(16+c*k), int(14.5+s*k)))
    i.add(ell(16, 14.5, 2.6), 'gold', 1.6, 3.4); star(i, 27, 25, W, R['gold'][4]); return i.outline((6, 26, 14))
def abyss():
    i = Icon()
    for a in range(20, 380, 45): i.add(leaf(16+7*math.cos(math.radians(a)), 16-7*math.sin(math.radians(a)), a+18, 8.5, 1.7), 'sculk', 1.5, 2.6)
    i.add(ell(16, 16, 10.2), 'sculk', 4, 2, 1.2); i.flat(poly((5.8, 16), (11, 10.5), (16, 9.2), (21, 10.5), (26.2, 16), (21, 21.5), (16, 22.8), (11, 21.5)), R['sculk'][0])
    i.gem(ell(16, 16, 5.3), 'cyan'); i.flat(ell(16, 16, 1.4, 4), (1, 10, 16)); i.px(W, (13, 13), (14, 13), (13, 14)); return i.outline((1, 8, 14))
def hourglass():
    i = Icon(); i.flat(poly((8.5, 6), (23.5, 6), (22.5, 11), (17.4, 16), (22.5, 21), (23.5, 26), (8.5, 26), (9.5, 21), (14.6, 16), (9.5, 11)), (150, 196, 224))
    i.add(poly((10.6, 9.6), (21.4, 9.6), (20.4, 11.5), (16, 15.6), (11.6, 11.5)), 'purple', 2, 3); i.add(poly((16, 19.5), (20.5, 23), (22, 26), (10, 26), (11.5, 23)), 'purple', 2, 3)
    i.px(R['purple'][4], (15, 16), (16, 17), (15, 18), (16, 19)); i.px((232, 250, 255), (10, 7), (10, 8), (11, 11), (11, 21), (10, 23), (10, 24))
    for x in (6.3, 25.7): i.add(mask(lambda d: d.rectangle([(x-1)*S, 6*S, (x+1)*S, 26*S], fill=255)), 'bronze', 1, 3)
    for y in (4.5, 27.5): i.add(mask(lambda d: d.rounded_rectangle([4*S, (y-2)*S, 28*S, (y+2)*S], 10, fill=255)), 'gold', 2, 3)
    i.gem(ell(16, 4.5, 1.9), 'cyan'); return i.outline((36, 16, 22))
def star_pendant():
    i = pend(Icon(), 'silver', 7)
    pts = lambda R1, R2, o: [(16+(R1 if k % 2 == 0 else R2)*math.cos(math.radians(k*45-90+o)), 19.5+(R1 if k % 2 == 0 else R2)*math.sin(math.radians(k*45-90+o))) for k in range(8)]
    i.add(poly(*pts(8.5, 3.6, 45)), 'blue', 2, 2.6); i.add(poly(*pts(11.8, 3.8, 0)), 'gold', 3, 3.2); i.gem(ell(16, 19.5, 3), 'red')
    i.px(W, (15, 18)); return i.outline((26, 16, 40))
def miner():
    i = cuff(Icon(), 'iron')
    for x in (5, 9, 22, 26): i.px(R['gold'][4], (x, 19 if x in (5, 26) else 22)); i.px(R['gold'][2], (x, 20 if x in (5, 26) else 23))
    i.add(stroke([(16, 12.5), (16, 29.5)], 2.6), 'leather', 1.3, 3)
    i.add(poly((5.5, 18.5), (9, 13.5), (16, 11), (23, 13.5), (26.5, 18.5), (21.5, 16.6), (16, 15.8), (10.5, 16.6)), 'cyan', 2, 3)
    i.add(ell(16, 14, 2), 'gold', 1.5, 3.2); return i.outline((12, 14, 24))
ALL = dict(angel_ring=angel_ring, salamander_ring=salamander, tide_ring=tide, blood_ring=blood, dragon_necklace=dragon, wolf_necklace=wolf, phoenix_pendant=phoenix, moon_pendant=moon, star_pendant=star_pendant,
           titan_bracelet=titan, thunder_bracelet=thunder, miner_bracelet=miner, clover_charm=clover, abyss_eye=abyss, alchemist_hourglass=hourglass, wanderer_belt=wanderer, guard_belt=guard, keeper_belt=keeper)
os.makedirs('textures/item', exist_ok=True)
IMG = {k: f().img() for k, f in ALL.items()}
for k, v in IMG.items(): v.save(f'textures/item/{k}.png')
if __name__ == '__main__':
    s = Image.new('RGBA', (6*200, 3*230), (139, 139, 139, 255))
    for n, v in enumerate(IMG.values()):
        x, y = n % 6*200, n//6*230; b = v.resize((192, 192), 0); s.paste(b, (x+4, y+2), b); q = v.resize((32, 32), 0); s.paste(q, (x+84, y+196), q)
    s.save('C:/Users/Nick/AppData/Local/Temp/claude/s/582037256582/scratchpad/icons.png')
