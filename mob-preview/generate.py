"""Infected savages (club, sword, shield, small): models, textures and animations.
Writes <kind>.png, <kind>_glow.png, savages.json and preview.html.
Units are Minecraft pixels, y is up, the mob looks towards -z.
Positive x rotation tips the top of a part forward and swings a hanging limb back, as in vanilla models."""
import base64, io, json, math, random
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parent
SIZE = 128
hx = lambda s: [tuple(int(c[i:i+2], 16) for i in (0, 2, 4)) for c in s.split()]
PAL = dict(
    skin=hx('2a2f3d 353c4d 424b5e 515c70 647185'), vein=hx('6a2a8c 9a3fc4 cf6bf0'),
    bone=hx('6f604f 968570 bcaa8e dacbad f0e6cd'), fur=hx('1d2622 28352e 36473b 48604c 5e7a5c'),
    cloth=hx('3a2320 512f28 6d4032 86543f 9f6b50'), wood=hx('2c1f18 3f2c20 57402e 70553c 8a6c4d'),
    rope=hx('5a4a30 7a6540 9c8453 bca26b'), cry=hx('4a1470 7a24ad ad3fe0 dc7cf8 ffd6ff'), dark=hx('0d0a12 17111f'))
KINDS = dict(
    club=dict(label='Дубинщик', scale=1, pitch=1),
    sword=dict(label='Мечник', scale=1, pitch=1.1, fur=hx('2a1518 3d1d20 54292a 6c3835 854a42'), cloth=hx('1e2430 2b3344 3b465c 4d5a73 63718a')),
    shield=dict(label='Щитоносец', scale=1.12, pitch=.82, fur=hx('25221f 35302b 4a433b 5f574c 777062'), cloth=hx('2e3320 414a2b 58633a 707c4b 8a9560')),
    small=dict(label='Мелкий', scale=.62, pitch=1.5, fur=hx('4a2c14 67401c 875827 a67437 c29150'), cloth=hx('3a2320 512f28 6d4032 86543f 9f6b50')))
BASE = {k: PAL[k] for k in ('fur', 'cloth')}
tex = glow = rnd = shelf = bones = None

def start(kind):
    global tex, glow, rnd, shelf, bones
    tex = Image.new('RGBA', (SIZE, SIZE)); glow = Image.new('RGBA', (SIZE, SIZE)); rnd = random.Random(7); shelf = [0, 0, 0]; bones = []
    for k in BASE: PAL[k] = KINDS[kind].get(k, BASE[k])

def place(w, h):
    if shelf[0]+w > SIZE: shelf[0] = 0; shelf[1] += shelf[2]; shelf[2] = 0
    x, y = shelf[0], shelf[1]; shelf[0] += w; shelf[2] = max(shelf[2], h); assert y+h <= SIZE, 'texture is full'; return x, y

def shade(p, v): return p[max(0, min(len(p)-1, round(v)))]

def paint(mat, face, x, y, w, h):
    """Color and glow of one pixel; x and y run from the top left corner of the face as seen from outside."""
    top = 1-y/max(1, h-1); n = rnd.random(); edge = x in (0, w-1) or y in (0, h-1)
    lift = {'up': .8, 'down': -1.2}.get(face, 0)
    if mat == 'cry':
        d = (x*2+y) % 5; v = 1+top*2+(1 if d == 0 else 0)+(.7 if x == 0 else 0)-(.6 if x == w-1 else 0)+(n-.5)*.6
        c = shade(PAL['cry'], v); return c, True
    if mat == 'skin' or mat == 'sick':
        c = shade(PAL['skin'], 1.4+top*1.3+(n-.5)*1.3+lift-(.4 if edge else 0))
        if mat == 'sick' and (math.sin(x*1.7+y*.9)+math.sin(y*1.3-x*.6)) > 1.05: return PAL['vein'][1 if n < .6 else 2], True
        return c, False
    if mat == 'fur':
        strand = (x*7+(y//3)*3) % 4; c = shade(PAL['fur'], .8+top*1.6+(1 if strand == 0 else -.6 if strand == 2 else 0)+(n-.5)+lift)
        if face not in ('up', 'down') and y >= h-1-(x*5 % 3) and h > 3 and (x*5 % 3): return None, False
        return c, False
    if mat == 'cloth':
        if face not in ('up', 'down') and y >= h-(x*3 % 4) and h > 4: return None, False
        c = shade(PAL['cloth'], 1.4+top*1.2+(n-.5)*1.2+(.7 if y % 4 == 1 else 0))
        return (PAL['rope'][2] if h > 4 and y == h//2 and x % 2 == 0 else c), False
    if mat == 'rope': return shade(PAL['rope'], 1.5+((x+y) % 3-1)+(n-.5)), False
    if mat == 'wood': return shade(PAL['wood'], 1.8+(1 if (x*3+y//5) % 4 == 0 else 0)+(n-.5)*1.4+lift*.6), False
    if mat == 'bone': return shade(PAL['bone'], 2.4+top*1.2+(n-.5)*1+lift*.5-(1 if edge else 0)), False
    raise KeyError(mat)

# '.' bone  'o' dark hole  'g' glowing eye  'e' faint eye  'v' glowing crack  'r' rust paint  '#' shadow  ' ' nothing
MASKS = dict(club=['  ######  ',
        ' #..rr..# ',
        '#..rrrv..#',
        '#...rrv..#',
        '#oo..v.oo#',
        '#oeo.voggo',
        '#ooo..ogg#',
        '#.r..#.ov#',
        ' #r.##..v ',
        ' #..#...# ',
        ' .o.o.o.v ',
        ' .  .  .  '],
    sword=['   ####   ',
           '  #.rr.#  ',
           ' #..rr..# ',
           ' #..rr..# ',
           ' #......# ',
           ' oooovggo ',
           ' #.oo.vo# ',
           ' #....v.# ',
           '  #.oo.#  ',
           '  #.oo.#  ',
           '   #..#   ',
           '    ..    '],
    shield=['##########',
            '#.r....r.#',
            '#.r....r.#',
            '##.####.##',
            '#oo#..#oo#',
            '#ogo.vogo#',
            '#ooo.vooo#',
            '#...oo...#',
            '#r..oo..r#',
            '#oooooooo#',
            '#.o.oo.o.#',
            ' #.#..#.# '],
    small=['  ######  ',
           ' #......# ',
           '#..r..r..#',
           '#ooo..ooo#',
           '#ogo..ogo#',
           '#ooo..ooo#',
           '#...oo.v.#',
           '#r.....vr#',
           ' #.o..o.# ',
           ' #.oooo.# ',
           '  #....#  ',
           '   ####   '])
BOARD = ['  bbbbbbbb  ',
         ' bwwwbbwwwb ',
         'bwwwwbbwwwwb',
         'bwrrwbbwrrwb',
         'brrrrbbrrrrb',
         'brooobbooorb',
         'brogobbogorb',
         'brooobbooorb',
         'bwrrwbvwrrwb',
         'bwwwwvvwwwwb',
         'bbbbbbvvbbbb',
         'bwrwrwrvrwwb',
         'bwwrwrwrvwwb',
         'bwwwwbbwwvwb',
         ' bwwwbbwwwb ',
         '  bbbbbbbb  ']
def art(grid):
    def px(x, y):
        k = grid[y][x]; b = PAL['bone']
        if k == ' ': return None, False
        if k == '.': return shade(b, 3.4-y*.12+(rnd.random()-.5)*.9), False
        if k == '#': return b[1], False
        if k == 'b': return shade(b, 1.7+(rnd.random()-.5)*1.4), False
        if k == 'w': return shade(PAL['wood'], 2+(-1.3 if x % 3 == 0 else 0)+(rnd.random()-.5)*1.3), False
        if k == 'o': return PAL['dark'][0], False
        if k == 'r': return hx('86543f 7a4836')[rnd.random() < .4], False
        if k == 'e': return PAL['vein'][1], True
        return PAL['cry'][4 if k == 'g' else 2], k in 'gve'
    px.grid = grid; return px

def bone(name, parent, pivot, rot=(0, 0, 0), scale=1):
    bones.append(dict(scale=scale, name=name, parent=parent, pivot=list(pivot), rot=list(rot), cubes=[])); return bones[-1]

def cube(b, frm, size, mat, inflate=0, front=None):
    """frm is relative to the pivot of the bone."""
    w, h, d = size; u, v = place(2*(w+d), h+d); F = {}
    rect = dict(up=(u+d, v, w, d), down=(u+d+w, v, w, d), east=(u, v+d, d, h), north=(u+d, v+d, w, h), west=(u+d+w, v+d, d, h), south=(u+2*d+w, v+d, w, h))
    for f, (x0, y0, fw, fh) in rect.items():
        for y in range(fh):
            for x in range(fw):
                c, g = (front(x, y) if front and f == 'north' else paint(mat, f, x, y, fw, fh))
                # the back and the rims of a mask or shield follow the cut corners of its front
                if front:
                    G = front.grid
                    if {'south': lambda: G[y][fw-1-x], 'east': lambda: G[y][-1], 'west': lambda: G[y][0], 'up': lambda: G[0][x], 'down': lambda: G[-1][x]}.get(f, lambda: 'x')() == ' ': continue
                if c is None: continue
                tex.putpixel((x0+x, y0+y), (*c, 255))
                if g: glow.putpixel((x0+x, y0+y), (*c, 255))
        F[f] = [x0, y0, x0+fw, y0+fh]
    b['cubes'].append(dict(frm=list(frm), size=list(size), inflate=inflate, uv=[u, v], faces=F))

def crystal(name, parent, pivot, rot, w, h):
    """A shard with a narrower tip."""
    b = bone(name, parent, pivot, (-rot[0], *rot[1:])); cube(b, (-w/2, -1, -w/2), (w, h, w), 'cry')
    if w > 1: cube(b, (-(w-1)/2, h-1, -(w-1)/2), (w-1, 2, w-1), 'cry')

def model(kind):
    start(kind); small = kind == 'small'; shield = kind == 'shield'
    root = bone('root', None, (0, 0, 0), scale=KINDS[kind]['scale'])
    hips = bone('hips', 'root', (0, 10, 1), (12, 0, 0)); cube(hips, (-4, -1, -2.5), (8, 4, 5), 'skin'); cube(hips, (-4, 0, -2.5), (8, 2, 5), 'rope', .35)
    f = bone('cloth_front', 'hips', (0, 1, -3), (-8, 0, 0)); cube(f, (-3, -8, -.5), (6, 8, 1), 'cloth')
    f = bone('cloth_back', 'hips', (0, 1, 3), (4, 0, 0)); cube(f, (-3.5, -7, -.5), (7, 7, 1), 'cloth')
    chest = bone('chest', 'hips', (0, 3, 0), (15 if kind == 'sword' else 22, 0, 0)); cube(chest, (-5, 0, -3), (10, 8, 6), 'sick')
    mantle = bone('mantle', 'chest', (0, 8.5, 0)); cube(mantle, (-6.5, -4, -4), (13, 5, 8), 'fur', .7 if shield else .2); cube(mantle, (-5, -9, 2.6), (10, 6, 2), 'fur')
    crystal('crystal_back_1', 'chest', (2, 6.5, 3.4), (62, 0, -14), 3, 8)
    if not small: crystal('crystal_back_2', 'chest', (-1.5, 5, 3.4), (78, 0, 16), 2, 6)
    crystal('crystal_back_3', 'chest', (3.6, 3, 3), (92, 0, -34), 2, 4)
    if not small: crystal('crystal_back_4', 'chest', (4.4, 8.5, 1.5), (24, 0, -36), 2, 5)
    head = bone('head', 'chest', (0, 7.5, -3), (-25 if kind == 'sword' else -32, 0, 0), 1.3 if small else 1); cube(head, (-3.5, -1, -5), (7, 7, 7), 'sick')
    mask = bone('mask', 'head', (0, 2.5, -5.4), (4, 0, 0)); cube(mask, (-5, -5.5, -1), (10, 12, 1), 'bone', 0, art(MASKS[kind]))
    hair = bone('hair', 'head', (0, 6, 0)); cube(hair, (-4, -1, -4.6), (8, 2, 7), 'fur', .15); cube(hair, (-4, -8, 1.2), (8, 8, 2), 'fur', .15)
    t = bone('crest', 'head', (0, 6.5, -2), (-24, 0, 0)); cube(t, (-1.5, 0, -1), (3, 7 if kind == 'sword' else 4, 5), 'fur')
    if kind in ('club', 'shield'):
        for s, n in ((1, ''), (-1, '_right'))[:2 if shield else 1]:
            t = bone('tusk'+n, 'head', (4*s, 1.2, -4.6), (0, 0, -52*s)); cube(t, (-1, 0, -1), (2, 4, 2), 'bone')
            t = bone('tusk_tip'+n, 'tusk'+n, (0, 4, 0), (0, 0, 46*s)); cube(t, (-.5, -.4, -.5), (1, 4, 1), 'bone')
    if small:
        for s, n in ((1, 'left'), (-1, 'right')): t = bone('ear_'+n, 'head', (3*s, 4.5, -2), (0, 0, -58*s)); cube(t, (-1.5, 0, -.5), (3, 5, 1), 'fur')
    crystal('crystal_head_1', 'head', (-3, 5, -2.6), (-14, 0, 34), 2, 5)
    if not small: crystal('crystal_head_2', 'head', (-3.6, 2.6, -1), (10, 0, 66), 2, 3)
    # +x is the savage's own left when it looks at -z... the crystals of the head sit on the side of the glowing eye (-x).
    arm = bone('arm_club', 'chest', (6, 6.5, 0), (-6, 0, 10)); cube(arm, (-1, -8, -1.5), (3, 9, 3), 'skin')
    fore = bone('forearm_club', 'arm_club', (.5, -7.5, 0), (-34, 0, 0)); cube(fore, (-1.5, -8, -1.5), (3, 8, 3), 'skin'); cube(fore, (-1.5, -4.5, -1.5), (3, 3, 3), 'rope', .4)
    if kind == 'club':
        weapon = bone('weapon', 'forearm_club', (0, -7, 0), (78, 0, 0))
        cube(weapon, (-1, -5, -1), (2, 18, 2), 'wood')
        cube(weapon, (-1, -1, -1), (2, 4, 2), 'rope', .3)
        cube(weapon, (-1.5, 9, -1.5), (3, 3, 3), 'rope')
        crystal('club_shard_1', 'weapon', (0, 12.5, 0), (0, 0, 0), 4, 5)
        crystal('club_shard_2', 'weapon', (1.4, 11.5, 0), (0, 0, -58), 2, 4)
        crystal('club_shard_3', 'weapon', (-1.4, 12, .3), (0, 0, 50), 2, 3)
    elif kind == 'sword':
        weapon = bone('weapon', 'forearm_club', (0, -7, 0), (72, 0, 0)); cube(weapon, (-1, -3, -1), (2, 6, 2), 'rope'); cube(weapon, (-1.5, 3, -3.5), (3, 2, 7), 'bone'); cube(weapon, (-1, -4.5, -1), (2, 2, 2), 'bone', .2)
        cube(weapon, (-.5, 5, -2), (1, 12, 4), 'cry'); cube(weapon, (-.5, 17, -2), (1, 3, 3), 'cry'); cube(weapon, (-.5, 20, -2), (1, 2, 2), 'cry'); cube(weapon, (-.5, 8, 2), (1, 2, 1), 'cry'); cube(weapon, (-.5, 13, 2), (1, 2, 1), 'cry')
    elif shield:
        weapon = bone('weapon', 'forearm_club', (0, -7, 0), (74, 0, 0)); cube(weapon, (-1, -3, -1), (2, 12, 2), 'wood'); cube(weapon, (-2, 9, -2), (4, 4, 4), 'bone'); cube(weapon, (-.5, 13, -.5), (1, 2, 1), 'bone')
        cube(weapon, (-.5, 10.5, -4), (1, 1, 2), 'bone'); cube(weapon, (-.5, 10.5, 2), (1, 1, 2), 'bone'); cube(weapon, (2, 10.5, -.5), (2, 1, 1), 'bone'); cube(weapon, (-4, 10.5, -.5), (2, 1, 1), 'bone')
    else:
        weapon = bone('weapon', 'forearm_club', (0, -7.5, 0), (80, 0, 0)); cube(weapon, (-1, -2, -1), (2, 4, 2), 'rope'); crystal('shard', 'weapon', (0, 2.5, 0), (0, 0, 0), 3, 7)
    if shield:
        arm = bone('arm_claw', 'chest', (-6, 6.5, 0), (-44, 0, -10)); cube(arm, (-3, -8, -2), (4, 9, 4), 'sick'); crystal('crystal_arm_1', 'arm_claw', (-2.4, -.5, .4), (0, 0, 52), 3, 5)
        fore = bone('forearm_claw', 'arm_claw', (-1, -7.5, 0), (-62, 0, 10)); cube(fore, (-2, -8, -2), (4, 8, 4), 'skin'); cube(fore, (-2, -4, -2), (4, 3, 4), 'rope', .4)
        b = bone('shield', 'forearm_claw', (1.5, -8, 0), (72, 0, 0)); cube(b, (-6, -8, -1.5), (12, 16, 1), 'wood', 0, art(BOARD)); cube(b, (-1, -3, -.5), (2, 6, 1), 'rope')
        crystal('shield_crystal_1', 'shield', (-3.8, 6.6, -1), (-16, 0, 34), 3, 4); crystal('shield_crystal_2', 'shield', (-5.2, 3, -1), (-8, 0, 68), 2, 4); crystal('shield_crystal_3', 'shield', (5.2, -3, -1), (-8, 0, -72), 2, 3)
    else:
        arm = bone('arm_claw', 'chest', (-6, 6.5, 0), (-20, 0, -14)); cube(arm, (-3, -8, -2), (4, 9, 4), 'sick')
        fore = bone('forearm_claw', 'arm_claw', (-1, -7.5, 0), (-50, 0, 6)); cube(fore, (-2.5, -9, -2.5), (5, 9, 5), 'sick')
        for i, x in enumerate((-1.7, 0, 1.7)):
            c = bone(f'claw_{i+1}', 'forearm_claw', (x, -8.6, -1.2), (-14, 0, x*5)); cube(c, (-.5, -4, -.5), (1, 4, 1), 'cry')
        crystal('crystal_arm_1', 'arm_claw', (-2.4, -.5, .4), (0, 0, 52), 3, 5)
        crystal('crystal_arm_2', 'forearm_claw', (-2, -3, 1), (34, 0, 74), 2, 5)
        crystal('crystal_arm_3', 'forearm_claw', (-1, -6.4, 2), (76, 0, 24), 2, 4)
    for s, side in ((1, 'left'), (-1, 'right')):
        leg = bone(f'leg_{side}', 'root', (2.4*s, 10, 1), (-22, 0, 4*s)); cube(leg, (-2, -5.5, -2), (4, 6, 4), 'skin')
        shin = bone(f'shin_{side}', f'leg_{side}', (0, -5, 0), (36, 0, -4*s)); cube(shin, (-1.5, -5.4, -1.5), (3, 6, 3), 'skin'); cube(shin, (-1.5, -4.4, -1.5), (3, 3, 3), 'rope', .35)
        foot = bone(f'foot_{side}', f'shin_{side}', (0, -4.4, 0), (-14, 0, 0)); cube(foot, (-2, -1.2, -4), (4, 2, 6), 'skin')

# ---- animations: bone -> channel -> [time, x, y, z], added to the rest pose; rotations in degrees ----
def wave(length, steps, fn): return [[round(length*i/steps, 4), *fn(2*math.pi*i/steps)] for i in range(steps+1)]
sw = math.sin; cw = math.cos
A = {}
A['idle'] = dict(length=3.2, loop=True, bones=dict(
    chest=dict(rot=wave(3.2, 8, lambda a: (2.5*sw(a), 0, 0))), hips=dict(pos=wave(3.2, 8, lambda a: (0, .25*sw(a), 0))),
    head=dict(rot=[[0, 0, 0, 0], [.8, -2, 0, 0], [1.1, 2, 14, 12], [1.9, 2, 14, 12], [2.1, 0, -10, -4], [2.7, 0, -10, -4], [3.2, 0, 0, 0]]),
    arm_club=dict(rot=wave(3.2, 8, lambda a: (3*sw(a-.6), 0, 1.5*sw(a)))), arm_claw=dict(rot=wave(3.2, 8, lambda a: (-3*sw(a-.6), 0, -2*sw(a)))),
    claw_1=dict(rot=wave(3.2, 8, lambda a: (-12*max(0, sw(a*2)), 0, 0))), claw_2=dict(rot=wave(3.2, 8, lambda a: (-12*max(0, sw(a*2-.5)), 0, 0))), claw_3=dict(rot=wave(3.2, 8, lambda a: (-12*max(0, sw(a*2-1)), 0, 0))),
    mantle=dict(rot=wave(3.2, 8, lambda a: (1.5*sw(a-.4), 0, 0)))))
W = 1.0
def leg(ph): return dict(rot=wave(W, 12, lambda a: (32*sw(a+ph), 0, 0)))
def shin(ph): return dict(rot=wave(W, 12, lambda a: (26*max(0, cw(a+ph))-6, 0, 0)))
A['walk'] = dict(length=W, loop=True, bones=dict(
    root=dict(pos=wave(W, 12, lambda a: (0, .6*abs(cw(a)), 0))), hips=dict(rot=wave(W, 12, lambda a: (3, -5*sw(a), 3*cw(a)))),
    chest=dict(rot=wave(W, 12, lambda a: (3*cw(2*a), 9*sw(a), 0))), head=dict(rot=wave(W, 12, lambda a: (-4+3*sw(2*a), -5*sw(a), -3*cw(a)))),
    leg_left=leg(0), leg_right=leg(math.pi), shin_left=shin(math.pi), shin_right=shin(0),
    foot_left=dict(rot=wave(W, 12, lambda a: (-14*sw(a), 0, 0))), foot_right=dict(rot=wave(W, 12, lambda a: (14*sw(a), 0, 0))),
    arm_club=dict(rot=wave(W, 12, lambda a: (-20*sw(a), 0, 3))), forearm_club=dict(rot=wave(W, 12, lambda a: (-8-8*sw(a), 0, 0))),
    arm_claw=dict(rot=wave(W, 12, lambda a: (26*sw(a), 0, -3))), forearm_claw=dict(rot=wave(W, 12, lambda a: (-8+8*sw(a), 0, 0))),
    cloth_front=dict(rot=wave(W, 12, lambda a: (-14-10*abs(sw(a)), 0, 0))), cloth_back=dict(rot=wave(W, 12, lambda a: (8+12*abs(sw(a)), 0, 0))),
    mantle=dict(rot=wave(W, 12, lambda a: (3*sw(2*a), 0, 0))), hair=dict(rot=wave(W, 12, lambda a: (3*sw(2*a-.8), 0, 0)))))
A['attack'] = dict(length=1.3, loop=False, bones=dict(
    root=dict(pos=[[0, 0, 0, 0], [.4, 0, 0, 1.5], [.55, 0, 1, -2.5], [.65, 0, -.3, -4], [.95, 0, -.3, -4], [1.3, 0, 0, 0]]),
    hips=dict(rot=[[0, 0, 0, 0], [.4, -14, -12, 0], [.62, 18, 10, 0], [.95, 18, 10, 0], [1.3, 0, 0, 0]]),
    chest=dict(rot=[[0, 0, 0, 0], [.4, -26, -24, 0], [.62, 20, 22, 0], [.95, 22, 20, 0], [1.3, 0, 0, 0]]),
    head=dict(rot=[[0, 0, 0, 0], [.4, 18, 24, 0], [.62, -26, -20, 0], [.95, -28, -18, 0], [1.3, 0, 0, 0]]),
    arm_club=dict(rot=[[0, 0, 0, 0], [.4, -145, 0, 12], [.5, -145, 0, 12], [.65, -116, 0, -8], [.95, -114, 0, -8], [1.3, 0, 0, 0]]),
    forearm_club=dict(rot=[[0, 0, 0, 0], [.4, -28, 0, 0], [.5, -28, 0, 0], [.65, 24, 0, 0], [.95, 24, 0, 0], [1.3, 0, 0, 0]]),
    weapon=dict(rot=[[0, 0, 0, 0], [.4, 20, 0, 0], [.5, 20, 0, 0], [.65, 80, 0, 0], [.95, 80, 0, 0], [1.3, 0, 0, 0]]),
    arm_claw=dict(rot=[[0, 0, 0, 0], [.4, -46, 0, -26], [.65, 42, 0, -26], [.95, 40, 0, -24], [1.3, 0, 0, 0]]),
    leg_left=dict(rot=[[0, 0, 0, 0], [.4, 10, 0, 0], [.62, -30, 0, 0], [.95, -30, 0, 0], [1.3, 0, 0, 0]]), shin_left=dict(rot=[[0, 0, 0, 0], [.62, 14, 0, 0], [.95, 14, 0, 0], [1.3, 0, 0, 0]]),
    leg_right=dict(rot=[[0, 0, 0, 0], [.4, -10, 0, 0], [.62, 34, 0, 0], [.95, 34, 0, 0], [1.3, 0, 0, 0]]),
    cloth_front=dict(rot=[[0, 0, 0, 0], [.4, 6, 0, 0], [.65, -34, 0, 0], [.95, -20, 0, 0], [1.3, 0, 0, 0]])))
shake = lambda t0, t1, amp: [[round(t0+(t1-t0)*i/10, 3), 0, amp*(1 if i % 2 else -1), 0] for i in range(11)]
A['roar'] = dict(length=2.4, loop=False, pulse=[.7, 1.9], bones=dict(
    hips=dict(rot=[[0, 0, 0, 0], [.5, 14, 0, 0], [.8, -20, 0, 0], [1.9, -20, 0, 0], [2.4, 0, 0, 0]], pos=[[0, 0, 0, 0], [.5, 0, -1.5, 0], [.8, 0, .4, 0], [1.9, 0, .4, 0], [2.4, 0, 0, 0]]),
    chest=dict(rot=[[0, 0, 0, 0], [.5, 18, 0, 0], [.8, -32, 0, 0], [1.9, -32, 0, 0], [2.4, 0, 0, 0]]),
    head=dict(rot=[[0, 0, 0, 0], [.5, 26, 0, 0], *[[t, -14, y, z] for t, _, y, z in shake(.8, 1.9, 5)], [2.4, 0, 0, 0]]),
    arm_club=dict(rot=[[0, 0, 0, 0], [.5, -14, 0, -4], [.8, -34, 0, 62], [1.9, -34, 0, 62], [2.4, 0, 0, 0]]),
    arm_claw=dict(rot=[[0, 0, 0, 0], [.5, 16, 0, 4], [.8, -34, 0, -66], [1.9, -34, 0, -66], [2.4, 0, 0, 0]]), forearm_claw=dict(rot=[[0, 0, 0, 0], [.8, -34, 0, 0], [1.9, -34, 0, 0], [2.4, 0, 0, 0]]),
    weapon=dict(rot=[[0, 0, 0, 0], [.5, 0, 0, 0], [.8, -62, 0, 0], [1.9, -62, 0, 0], [2.4, 0, 0, 0]]),
    claw_1=dict(rot=[[0, 0, 0, 0], [.8, 20, 0, -18], [1.9, 20, 0, -18], [2.4, 0, 0, 0]]), claw_3=dict(rot=[[0, 0, 0, 0], [.8, 20, 0, 18], [1.9, 20, 0, 18], [2.4, 0, 0, 0]]),
    **{n: dict(scale=[[0, 1, 1, 1], [.5, .85, .85, .85], [.9, 1.3, 1.55, 1.3], [1.9, 1.25, 1.5, 1.25], [2.4, 1, 1, 1]]) for n in ('crystal_back_1', 'crystal_back_2', 'crystal_back_3', 'crystal_back_4', 'crystal_arm_1', 'crystal_arm_2', 'crystal_arm_3')}))
A['death'] = dict(length=2.2, loop=False, fade=[.5, 1.5], bones=dict(
    root=dict(pos=[[0, 0, 0, 0], [.3, 0, -.6, 0], [.6, 0, -3.2, 0], [.9, 0, -3.2, 0], [1.4, 0, -6, 3], [2.2, 0, -6, 3]]),
    hips=dict(rot=[[0, 0, 0, 0], [.6, 10, 0, 0], [.9, 10, 0, 0], [1.4, 50, 0, 0], [2.2, 50, 0, 0]]),
    chest=dict(rot=[[0, 0, 0, 0], [.2, -20, 14, 0], [.6, 14, 0, 0], [1.4, 0, 0, 0], [2.2, 0, 0, 0]]),
    head=dict(rot=[[0, 0, 0, 0], [.2, -24, -16, 0], [.6, 26, 0, 0], [1.4, -62, 22, 0], [2.2, -62, 22, 0]]),
    leg_left=dict(rot=[[0, 0, 0, 0], [.6, -4, 0, 0], [.9, -4, 0, 0], [1.4, 100, 0, 6], [2.2, 100, 0, 6]]), shin_left=dict(rot=[[0, 0, 0, 0], [.6, 72, 0, 0], [.9, 72, 0, 0], [1.4, -28, 0, 0], [2.2, -28, 0, 0]]),
    leg_right=dict(rot=[[0, 0, 0, 0], [.6, -4, 0, 0], [.9, -4, 0, 0], [1.4, 100, 0, -6], [2.2, 100, 0, -6]]), shin_right=dict(rot=[[0, 0, 0, 0], [.6, 72, 0, 0], [.9, 72, 0, 0], [1.4, -28, 0, 0], [2.2, -28, 0, 0]]),
    **{f'foot_{s}': dict(rot=[[0, 0, 0, 0], [.3, 15, 0, 0], [.6, 88, 0, 0], [.9, 88, 0, 0], [1.4, 74, 0, 0], [2.2, 74, 0, 0]]) for s in ('left', 'right')},
    arm_club=dict(rot=[[0, 0, 0, 0], [.2, 30, 0, 24], [.6, -84, 0, 8], [.9, -84, 0, 8], [1.4, -176, 0, 24], [2.2, -176, 0, 24]]), forearm_club=dict(rot=[[0, 0, 0, 0], [1.4, 34, 0, 0], [2.2, 34, 0, 0]]),
    weapon=dict(rot=[[0, 0, 0, 0], [.3, 20, 0, 0], [.6, 24, 0, 0], [.9, 24, 0, 0], [1.4, 104, 0, 0], [2.2, 104, 0, 0]]),
    arm_claw=dict(rot=[[0, 0, 0, 0], [.2, 24, 0, -30], [.6, -46, 0, -6], [1.4, -162, 0, -22], [2.2, -162, 0, -22]]), forearm_claw=dict(rot=[[0, 0, 0, 0], [1.4, 50, 0, 0], [2.2, 50, 0, 0]]),
    cloth_front=dict(rot=[[0, 0, 0, 0], [.6, -40, 0, 0], [1.4, 16, 0, 0], [2.2, 16, 0, 0]])))
A['hurt'] = dict(length=.6, loop=False, bones=dict(
    root=dict(pos=[[0, 0, 0, 0], [.1, 0, 0, 1.6], [.3, 0, 0, 1.2], [.6, 0, 0, 0]]), hips=dict(rot=[[0, 0, 0, 0], [.1, -10, 8, 0], [.6, 0, 0, 0]]),
    chest=dict(rot=[[0, 0, 0, 0], [.1, -24, 14, 0], [.3, -14, 8, 0], [.6, 0, 0, 0]]), head=dict(rot=[[0, 0, 0, 0], [.1, -10, -22, 14], [.3, 8, -10, 6], [.6, 0, 0, 0]]),
    arm_club=dict(rot=[[0, 0, 0, 0], [.12, 26, 0, 22], [.6, 0, 0, 0]]), arm_claw=dict(rot=[[0, 0, 0, 0], [.12, -30, 0, -26], [.6, 0, 0, 0]])))
A = {k: A[k] for k in ('idle', 'walk', 'attack', 'roar', 'hurt', 'death')}

E = [0, 0, 0]                                        # rest
def keys(*k): return [[t, *v] for t, v in k]
SWORD = dict(length=1.5, loop=False, bones=dict(     # two slashes: down across the body, then back up
    root=dict(pos=keys((0, E), (.35, [0, 0, 1]), (.5, [0, 0, -3]), (.8, [0, 0, -3]), (.95, [0, 0, -5]), (1.15, [0, 0, -5]), (1.5, E))),
    hips=dict(rot=keys((0, E), (.35, [-6, -14, 0]), (.5, [10, 14, 0]), (.8, [10, 16, 0]), (.95, [2, -10, 0]), (1.15, [2, -10, 0]), (1.5, E))),
    chest=dict(rot=keys((0, E), (.35, [-14, -34, 0]), (.5, [12, 34, 0]), (.8, [12, 38, 0]), (.95, [-6, -26, 0]), (1.15, [-6, -28, 0]), (1.5, E))),
    head=dict(rot=keys((0, E), (.35, [10, 34, 0]), (.5, [-14, -34, 0]), (.8, [-14, -38, 0]), (.95, [2, 26, 0]), (1.15, [2, 28, 0]), (1.5, E))),
    arm_club=dict(rot=keys((0, E), (.35, [-128, 0, 42]), (.5, [-74, 0, -30]), (.8, [-66, 0, -36]), (.95, [-96, 0, 52]), (1.15, [-98, 0, 56]), (1.5, E))),
    forearm_club=dict(rot=keys((0, E), (.35, [-34, 0, 0]), (.5, [18, 0, 0]), (.8, [12, 0, 0]), (.95, [18, 0, 0]), (1.15, [16, 0, 0]), (1.5, E))),
    weapon=dict(rot=keys((0, E), (.35, [6, 0, 0]), (.5, [58, 0, 0]), (.8, [60, 0, 0]), (.95, [46, 0, 0]), (1.15, [46, 0, 0]), (1.5, E))),
    arm_claw=dict(rot=keys((0, E), (.35, [-30, 0, -20]), (.5, [34, 0, -30]), (.8, [34, 0, -30]), (.95, [-6, 0, -30]), (1.15, [-6, 0, -30]), (1.5, E))),
    leg_left=dict(rot=keys((0, E), (.35, [8, 0, 0]), (.5, [-26, 0, 0]), (.8, [-26, 0, 0]), (.95, [16, 0, 0]), (1.15, [16, 0, 0]), (1.5, E))),
    leg_right=dict(rot=keys((0, E), (.35, [-8, 0, 0]), (.5, [28, 0, 0]), (.8, [28, 0, 0]), (.95, [-20, 0, 0]), (1.15, [-20, 0, 0]), (1.5, E)))))
BASH = dict(length=1.3, loop=False, bones=dict(      # pulls the shield in and rams with it
    root=dict(pos=keys((0, E), (.4, [0, -1, 2]), (.55, [0, 0, -6]), (.85, [0, 0, -6]), (1.3, E))),
    hips=dict(rot=keys((0, E), (.4, [6, 12, 0]), (.55, [8, -14, 0]), (.85, [8, -14, 0]), (1.3, E))),
    chest=dict(rot=keys((0, E), (.4, [6, 18, 0]), (.55, [4, -26, 0]), (.85, [4, -26, 0]), (1.3, E))),
    head=dict(rot=keys((0, E), (.4, [-8, -26, 0]), (.55, [-10, 36, 0]), (.85, [-10, 36, 0]), (1.3, E))),
    arm_claw=dict(rot=keys((0, E), (.4, [14, 0, 0]), (.55, [-58, 0, 0]), (.85, [-58, 0, 0]), (1.3, E))),
    forearm_claw=dict(rot=keys((0, E), (.4, [-22, 0, 0]), (.55, [42, 0, 0]), (.85, [42, 0, 0]), (1.3, E))),
    arm_club=dict(rot=keys((0, E), (.4, [-20, 0, 6]), (.55, [34, 0, 16]), (.85, [34, 0, 16]), (1.3, E))),
    leg_left=dict(rot=keys((0, E), (.4, [-6, 0, 0]), (.55, [30, 0, 0]), (.85, [30, 0, 0]), (1.3, E))), leg_right=dict(rot=keys((0, E), (.4, [6, 0, 0]), (.55, [-32, 0, 0]), (.85, [-32, 0, 0]), (1.3, E)))))
LEAP = dict(length=1.1, loop=False, bones=dict(      # crouches, jumps at the target and stabs
    root=dict(pos=keys((0, E), (.3, [0, -2, 1]), (.5, [0, 7, -6]), (.68, [0, 0, -12]), (.85, [0, 0, -12]), (1.1, E))),
    hips=dict(rot=keys((0, E), (.3, [12, 0, 0]), (.5, [-6, 0, 0]), (.68, [14, 0, 0]), (.85, [14, 0, 0]), (1.1, E))),
    chest=dict(rot=keys((0, E), (.3, [10, 0, 0]), (.5, [-22, -14, 0]), (.68, [14, 18, 0]), (.85, [14, 18, 0]), (1.1, E))),
    head=dict(rot=keys((0, E), (.3, [-20, 0, 0]), (.5, [16, 12, 0]), (.68, [-24, -16, 0]), (.85, [-24, -16, 0]), (1.1, E))),
    arm_club=dict(rot=keys((0, E), (.3, [20, 0, 6]), (.5, [-150, 0, 14]), (.68, [-92, 0, -8]), (.85, [-90, 0, -8]), (1.1, E))),
    weapon=dict(rot=keys((0, E), (.5, [30, 0, 0]), (.68, [70, 0, 0]), (.85, [70, 0, 0]), (1.1, E))),
    arm_claw=dict(rot=keys((0, E), (.3, [20, 0, -8]), (.5, [-120, 0, -22]), (.68, [-60, 0, 4]), (.85, [-60, 0, 4]), (1.1, E))),
    leg_left=dict(rot=keys((0, E), (.3, [-36, 0, 0]), (.5, [34, 0, 0]), (.68, [-26, 0, 0]), (.85, [-26, 0, 0]), (1.1, E))), shin_left=dict(rot=keys((0, E), (.3, [44, 0, 0]), (.5, [20, 0, 0]), (.68, [10, 0, 0]), (1.1, E))),
    leg_right=dict(rot=keys((0, E), (.3, [-36, 0, 0]), (.5, [48, 0, 0]), (.68, [30, 0, 0]), (.85, [30, 0, 0]), (1.1, E))), shin_right=dict(rot=keys((0, E), (.3, [44, 0, 0]), (.5, [26, 0, 0]), (.68, [0, 0, 0]), (1.1, E)))))

def at(track, t):
    if t <= track[0][0]: return track[0][1:]
    for a, b in zip(track, track[1:]):
        if t <= b[0]: u = (t-a[0])/(b[0]-a[0]); return [p+(q-p)*u for p, q in zip(a[1:], b[1:])]
    return track[-1][1:]

def animations(kind):
    """The shared set, with the attack, the pace and the arms of this kind; only bones it has."""
    D = json.loads(json.dumps(A)); names = {b['name'] for b in bones}
    D['attack'] = json.loads(json.dumps(dict(club=A['attack'], sword=SWORD, shield=BASH, small=LEAP)[kind]))
    if kind == 'shield':
        still = lambda n, l: dict(rot=[[0, *E], [l, *E]])
        for n in ('walk', 'idle'):
            for b in ('arm_claw', 'forearm_claw'): D[n]['bones'][b] = still(n, D[n]['length'])
        D['roar']['bones']['arm_claw'] = dict(rot=keys((0, E), (.5, [-34, 0, 0]), (.8, [-10, 0, -64]), (1.9, [-10, 0, -64]), (2.4, E)))
        D['hurt']['bones']['arm_claw'] = dict(rot=keys((0, E), (.12, [-14, 0, 6]), (.6, E)))
        for n, a in D.items():                       # keeps the shield upright whatever the body does
            if n == 'death': continue
            tr = [a['bones'][b]['rot'] for b in ('hips', 'chest', 'arm_claw', 'forearm_claw') if 'rot' in a['bones'].get(b, {})]
            a['bones']['shield'] = dict(rot=[[t, -sum(at(k, t)[0] for k in tr), 0, -sum(at(k, t)[2] for k in tr)] for t in sorted({k[0] for r in tr for k in r})])
        D['death']['bones'].update(arm_claw=dict(rot=keys((0, E), (.2, [20, 0, -20]), (.3, [-20, 0, -14]), (.6, [-62, 0, -6]), (.9, [-62, 0, -6]), (1.4, [-118, 0, -26]), (2.2, [-118, 0, -26]))),
            forearm_claw=dict(rot=keys((0, E), (.9, E), (1.4, [44, 0, 0]), (2.2, [44, 0, 0]))), shield=dict(rot=keys((0, E), (.3, [10, 0, 0]), (.6, [38, 0, 0]), (.9, [38, 0, 0]), (1.4, [108, 0, 0]), (2.2, [108, 0, 0]))))
    if kind in ('small', 'shield'):                  # the big head and the shield need more room when lying
        for key in D['death']['bones']['root']['pos'][-2:]: key[2] += 2.4
    if kind == 'small': D['walk'] = faster(D['walk'], .62)
    hit = dict(club=[[.3, 'attack'], [.63, 'hit']], sword=[[.22, 'attack'], [.4, 'slash'], [.84, 'slash']], shield=[[.28, 'attack'], [.53, 'bash']], small=[[.28, 'attack'], [.66, 'slash']])[kind]
    for n, v in SOUNDS.items(): D[n]['sounds'] = v
    D['attack']['sounds'] = hit; k = D['walk']['length']; D['walk']['sounds'] = [[round(e[0]*k, 3), *e[1:]] for e in SOUNDS['walk']]; D['idle']['every'] = 2
    for a in D.values(): a['bones'] = {b: v for b, v in a['bones'].items() if b in names}
    return D

def faster(a, k):
    a['length'] *= k
    for b in a['bones'].values():
        for tr in b.values():
            for key in tr: key[0] = round(key[0]*k, 4)
    return a

# sounds of each animation: [time, one of these files at random]; 'every' plays them only in each n-th loop
SOUNDS = dict(idle=[[.75, 'idle_1', 'idle_2', 'idle_3']], walk=[[.22, 'STEP_1', 'STEP_2', 'STEP_3'], [.72, 'STEP_1', 'STEP_2', 'STEP_3']], attack=[[.3, 'attack'], [.63, 'hit']],
              roar=[[.62, 'roar_2_mild']], hurt=[[0, 'hurt_1', 'hurt_2']], death=[[0, 'death'], [.55, 'STEP_1'], [1.36, 'fall']])

def uri(im): b = io.BytesIO(); im.save(b, 'PNG'); return 'data:image/png;base64,'+base64.b64encode(b.getvalue()).decode()
atlas = Image.new('RGBA', (SIZE*len(KINDS), SIZE)); atlas_glow = atlas.copy(); data = {}
for i, kind in enumerate(KINDS):
    model(kind); data[kind] = dict(label=KINDS[kind]['label'], scale=KINDS[kind]['scale'], pitch=KINDS[kind]['pitch'], u=i*SIZE, bones=bones, animations=animations(kind))
    tex.save(OUT/f'{kind}.png'); glow.save(OUT/f'{kind}_glow.png'); atlas.paste(tex, (i*SIZE, 0)); atlas_glow.paste(glow, (i*SIZE, 0))
    print(kind, len(bones), 'bones', sum(len(b['cubes']) for b in bones), 'cubes, texture used to row', shelf[1]+shelf[2])
(OUT/'savages.json').write_text(json.dumps(data), encoding='utf8')
wavs = {p.stem: 'data:audio/wav;base64,'+base64.b64encode(p.read_bytes()).decode() for p in sorted((OUT/'sounds').glob('*.wav'))}
used = {n for d in data.values() for a in d['animations'].values() for e in a.get('sounds', []) for n in e[1:]}
assert used <= set(wavs) | {'STEP_1', 'STEP_2', 'STEP_3'}, used-set(wavs)
html = (OUT/'viewer_template.html').read_text(encoding='utf8')
(OUT/'preview.html').write_text(html.replace('/*DATA*/', f'const K={json.dumps(data)},ATLAS=[{SIZE*len(KINDS)},{SIZE}],TEX="{uri(atlas)}",GLOW="{uri(atlas_glow)}",WAV={json.dumps(wavs)};'), encoding='utf8')
