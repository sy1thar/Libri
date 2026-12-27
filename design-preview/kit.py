"""Small pixel-art toolkit: masks are drawn 8x larger, then shaded per pixel with a light from the top left."""
import math, json, zipfile, io
import numpy as np
from PIL import Image, ImageDraw
S = 8
def hx(s): return [tuple(int(c[i:i+2], 16) for i in (0, 2, 4)) for c in s.split()]
R = dict(
 gold=hx('4a2408 7d430d b8701a e0a02c f8cf52 fff3a8'), silver=hx('23283a 4a5570 76849f a5b3c8 d3deea ffffff'),
 bronze=hx('2e160c 5a2e17 8a4d25 b87339 dca05a f6d594'), iron=hx('111218 24262f 3c404c 5a606e 868d9b bfc5cf'),
 obsid=hx('0b0712 1a1026 2c1b41 46305f 6d5290 a48cc4'), purple=hx('240a3d 451270 6d1fa8 9a3fdc c47af5 eec8ff'),
 cyan=hx('06303f 0a5a70 1090a5 25c9d0 78f2ea e4fffb'), red=hx('2c0410 5e0a1c 98142a d32c3a f5686a ffc9bd'),
 fire=hx('5a1006 9c2408 dc4a0c f98a1c ffc848 fff6b8'), blue=hx('0a1645 15307e 2558bb 3f8de8 7fc2fa e0f5ff'),
 green=hx('07290f 0f4a1c 1d762b 38a53c 74d354 cff59a'), bone=hx('4b3b2e 8a745a bfa983 e2d3ae f6edd0 ffffff'),
 leather=hx('1f0f0a 3b1e12 5b311c 7d482a a0653d c98e5c'), feather=hx('4a6b9c 86a9d3 b4d0ec d9ebfa f3fbff ffffff'),
 moon=hx('39456e 6a79a6 9fb0d2 cbd9ee edf5ff ffffff'), sculk=hx('020d14 05202c 0a3a48 11606a 1f9696 6ff0dc'))

def mask(fn, w=32, h=32):
    im = Image.new('L', (w*S, h*S)); fn(ImageDraw.Draw(im))
    return np.asarray(im.resize((w, h), Image.BOX)) > 118
def P(*pts): return [(x*S, y*S) for x, y in pts]
def ell(cx, cy, rx, ry=None):
    ry = ry or rx; return mask(lambda d: d.ellipse([(cx-rx)*S, (cy-ry)*S, (cx+rx)*S, (cy+ry)*S], fill=255))
def poly(*pts): return mask(lambda d: d.polygon(P(*pts), fill=255))
def ring(cx, cy, rx, ry, t, ty=None): return ell(cx, cy, rx, ry) & ~ell(cx, cy, rx-t, ry-(ty or t))
def stroke(pts, t):
    def f(d):
        d.line(P(*pts), fill=255, width=int(t*S), joint='curve')
        for x, y in pts: d.ellipse([(x-t/2)*S, (y-t/2)*S, (x+t/2)*S, (y+t/2)*S], fill=255)
    return mask(f)
def leaf(x, y, ang, ln, w):
    a = math.radians(ang); c, s = math.cos(a), -math.sin(a); pts = []
    for i in range(25):
        t = i/24; r = w*math.sin(math.pi*t**.75); pts.append((x+c*ln*t - s*r, y+s*ln*t + c*r))
    for i in range(24, -1, -1):
        t = i/24; r = -w*math.sin(math.pi*t**.75); pts.append((x+c*ln*t - s*r, y+s*ln*t + c*r))
    return poly(*pts)
def depth(m):
    p = np.pad(m, 1); out = np.argwhere(~p); d = np.zeros(p.shape)
    for y, x in np.argwhere(p): d[y, x] = np.sqrt(((out-(y, x))**2).sum(1).min())
    return d

class Icon:
    def __init__(s, w=32, h=32): s.a = np.zeros((h, w, 4), np.uint8)
    def add(s, m, ramp, bulge=3., base=2.4, gain=1.5, edge=True):
        r = R[ramp]; d = np.minimum(depth(m), bulge); gy, gx = np.gradient(d)
        v = (base + gain*(gx+gy)*1.15)[1:-1, 1:-1]; idx = np.clip(np.rint(v), 1 if edge else 0, 5).astype(int)
        if edge:  # separate the part from what lies below it
            n = np.pad(m, 1); rim = m & ~(n[2:, 1:-1] & n[1:-1, 2:]); idx[rim] = np.minimum(idx[rim], 1)
        for y, x in np.argwhere(m): s.a[y, x] = (*r[idx[y, x]], 255)
        return s
    def flat(s, m, c):
        s.a[m] = (*c, 255); return s
    def px(s, c, *pts):
        for x, y in pts: s.a[y, x] = (*c, 255)
        return s
    def gem(s, m, ramp):
        r = R[ramp]; ys, xs = np.nonzero(m); cx, cy = (xs.min()+xs.max())/2, (ys.min()+ys.max())/2
        rx, ry = max((xs.max()-xs.min())/2, 1), max((ys.max()-ys.min())/2, 1); n = np.pad(m, 1)
        for y, x in zip(ys, xs):
            u, v = (x-cx)/rx, (y-cy)/ry; inner = max(abs(u), abs(v)) < .45
            k = 3 if inner else (4 if u+v < -.35 else 2 if u+v < .5 else 1)
            if not inner and v < -.5 and u < .3: k = 5 if u < -.2 else 4
            s.a[y, x] = (*r[k], 255)
        s.a[int(round(cy-ry*.3)), int(round(cx-rx*.3))] = (*r[5], 255); return s
    def outline(s, c=(18, 9, 20)):
        m = s.a[..., 3] > 0; n = np.pad(m, 1)
        o = (n[2:, 1:-1] | n[:-2, 1:-1] | n[1:-1, 2:] | n[1:-1, :-2]) & ~m; s.a[o] = (*c, 255); return s
    def img(s): return Image.fromarray(s.a)

# ---- Minecraft font (read from the local game jar, used only for the mockups) ----
JAR = 'C:/Users/Nick/.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged-deobf/26.3/minecraft-merged-deobf-26.3.jar'
Z = zipfile.ZipFile(JAR)
def vanilla(p): return Image.open(io.BytesIO(Z.read('assets/minecraft/textures/'+p))).convert('RGBA')
GL = {}; UP = {}
for pr in json.loads(Z.read('assets/minecraft/font/include/default.json'))['providers']:
    im = np.asarray(vanilla('font/'+pr['file'].split('/')[-1]))[..., 3] > 0
    ch = im.shape[0]//len(pr['chars']); cw = im.shape[1]//16
    for r, row in enumerate(pr['chars']):
        for c, x in enumerate(row):
            if x == '\0' or x in GL: continue
            g = im[r*ch:r*ch+ch, c*cw:c*cw+cw]; cols = np.nonzero(g.any(0))[0]
            if len(cols): GL[x] = g[:, :cols.max()+1]; UP[x] = pr['ascent']-7
ALT = {'—': '-', '–': '-', '«': '"', '»': '"', '×': 'x'}
def tw(t): return sum(4 if c == ' ' else GL[ALT.get(c, c) if c not in GL else c].shape[1]+1 for c in t)
def text(im, x, y, t, col, shadow=None, center=False):
    if center: x -= tw(t)//2
    for c in t:
        if c == ' ': x += 4; continue
        c = c if c in GL else ALT[c]; g = GL[c]; u = UP[c]
        for o, cc in (((1, shadow),) if shadow else ()) + ((0, col),):
            for gy, gx in np.argwhere(g):
                if 0 <= x+gx+o < im.width and 0 <= y+gy+o-u < im.height: im.putpixel((x+int(gx)+o, y+int(gy)+o-u), (*cc, 255))
        x += g.shape[1]+1
    return x
def wrap(t, w):
    out = ['']
    for wd in t.split(' '):
        n = (out[-1]+' '+wd).strip()
        if tw(n) <= w: out[-1] = n
        else: out.append(wd)
    return out
