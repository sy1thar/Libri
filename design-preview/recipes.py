"""Source of all book recipes: draws the pictures and writes the recipe files of the mod."""
import json, os, zipfile
from kit import *
K = 4
FLAT_BLOCK = {'cobweb', 'iron_bars', 'amethyst_cluster', 'oak_sapling'}
CUBE = dict(obsidian='obsidian', soul_sand='soul_sand', coal_block='coal_block', magma_block='magma', smooth_stone='smooth_stone', white_wool='white_wool',
    sand='sand', blue_ice='blue_ice', bone_block=('bone_block_top', 'bone_block_side', 'bone_block_side'), tnt=('tnt_top', 'tnt_side', 'tnt_side'),
    piston=('piston_top', 'piston_side', 'piston_side'), bookshelf=('oak_planks', 'bookshelf', 'bookshelf'),
    blast_furnace=('blast_furnace_top', 'blast_furnace_front', 'blast_furnace_side'), sculk_sensor=('sculk_sensor_top', 'sculk_sensor_side', 'sculk_sensor_side'))
def cube(t, half=False):
    t = (t,)*3 if isinstance(t, str) else t
    top, left, right = [np.array(vanilla('block/'+x+'.png').crop((0, 0, 16, 16))).astype(float) for x in t]
    n = 16*K; o = np.zeros((n, n, 4), 'uint8'); W, H = n*.46, n*.23; V = n*.54*(.5 if half else 1); cx = n/2; ty = (n-(2*H+V))/2
    for y in range(n):
        for x in range(n):
            px, py = x+.5-cx, y+.5-ty
            a, b = (px/W+py/H)/2, (py/H-px/W)/2
            if 0 <= a < 1 and 0 <= b < 1: c, s = top[int(b*16), int(a*16)], 1
            elif abs(px) < W:
                v = (py-(2*H-H*abs(px)/W))/V
                if not 0 <= v < 1: continue
                if half: v = .5+v/2
                u = (px+W)/W if px < 0 else px/W; tex, s = (left, .8) if px < 0 else (right, .6)
                c = tex[int(v*16), min(15, int(u*16))]
            else: continue
            if c[3] > 0: o[y, x] = (*(c[:3]*s), 255)
    return Image.fromarray(o)
def icon(i):
    if i in CUBE: return cube(CUBE[i], i == 'sculk_sensor')
    i = {'crossbow': 'crossbow_standby'}.get(i, i)
    im = vanilla(('block/' if i in FLAT_BLOCK else 'item/')+i+'.png').crop((0, 0, 16, 16))
    return im.resize((16*K, 16*K), 0)
R_ = [  # id, cost, four ingredients (item, count, name)
 ('eternity', 30, ('netherite_ingot',1,'Незеритовый слиток'), ('nether_star',1,'Звезда Нижнего мира'), ('obsidian',16,'Обсидиан'), ('lapis_lazuli',16,'Лазурит')),
 ('telekinesis', 15, ('ender_pearl',8,'Жемчуг Края'), ('hopper',1,'Воронка'), ('amethyst_shard',8,'Осколок аметиста'), ('lapis_lazuli',8,'Лазурит')),
 ('phoenix', 15, ('ghast_tear',2,'Слеза гаста'), ('blaze_powder',8,'Огненный порошок'), ('golden_apple',1,'Золотое яблоко'), ('lapis_lazuli',8,'Лазурит')),
 ('sacrifice', 12, ('rotten_flesh',16,'Гнилая плоть'), ('bone',16,'Кость'), ('soul_sand',8,'Песок душ'), ('lapis_lazuli',8,'Лазурит')),
 ('swift_strike', 12, ('sugar',16,'Сахар'), ('feather',8,'Перо'), ('rabbit_foot',1,'Кроличья лапка'), ('lapis_lazuli',8,'Лазурит')),
 ('paralysis', 14, ('cobweb',4,'Паутина'), ('fermented_spider_eye',2,'Маринов. паучий глаз'), ('slime_ball',8,'Сгусток слизи'), ('lapis_lazuli',8,'Лазурит')),
 ('smelting_speed', 8, ('coal_block',2,'Угольный блок'), ('blast_furnace',1,'Плавильная печь'), ('blaze_powder',4,'Огненный порошок'), ('lapis_lazuli',8,'Лазурит')),
 ('fuel_efficiency', 8, ('coal_block',4,'Угольный блок'), ('magma_block',4,'Магмовый блок'), ('blaze_rod',2,'Огненный стержень'), ('lapis_lazuli',8,'Лазурит')),
 ('smelting_touch', 14, ('blaze_rod',4,'Огненный стержень'), ('raw_iron',8,'Рудное железо'), ('raw_gold',8,'Рудное золото'), ('lapis_lazuli',8,'Лазурит')),
 ('kiln_touch', 14, ('brick',16,'Кирпич'), ('magma_cream',4,'Сгусток магмы'), ('smooth_stone',8,'Гладкий камень'), ('lapis_lazuli',8,'Лазурит')),
 ('hush', 14, ('white_wool',16,'Белая шерсть'), ('sculk_sensor',1,'Скалк-сенсор'), ('phantom_membrane',2,'Мембрана фантома'), ('lapis_lazuli',8,'Лазурит')),
 ('soulbound', 30, ('echo_shard',2,'Осколок эха'), ('totem_of_undying',1,'Тотем бессмертия'), ('ghast_tear',4,'Слеза гаста'), ('lapis_lazuli',16,'Лазурит')),
 ('sifting', 10, ('flint',8,'Кремень'), ('sand',16,'Песок'), ('iron_bars',8,'Железная решётка'), ('lapis_lazuli',8,'Лазурит')),
 ('resonance', 18, ('amethyst_shard',16,'Осколок аметиста'), ('diamond',2,'Алмаз'), ('redstone',16,'Редстоун'), ('lapis_lazuli',8,'Лазурит')),
 ('trophy', 16, ('bone_block',4,'Костный блок'), ('gold_ingot',8,'Золотой слиток'), ('diamond',2,'Алмаз'), ('lapis_lazuli',8,'Лазурит')),
 ('crusher', 20, ('piston',4,'Поршень'), ('tnt',4,'Динамит'), ('diamond',4,'Алмаз'), ('lapis_lazuli',8,'Лазурит')),
 ('lumberjack', 14, ('iron_axe',1,'Железный топор'), ('oak_sapling',8,'Саженец дуба'), ('emerald',4,'Изумруд'), ('lapis_lazuli',8,'Лазурит')),
 ('snow_walker', 8, ('leather',8,'Кожа'), ('snowball',16,'Снежок'), ('rabbit_hide',4,'Кроличья шкурка'), ('lapis_lazuli',8,'Лазурит')),
 ('night_vision', 12, ('golden_carrot',4,'Золотая морковь'), ('glowstone_dust',8,'Светопыль'), ('spider_eye',4,'Паучий глаз'), ('lapis_lazuli',8,'Лазурит')),
 ('lava_walker', 16, ('obsidian',8,'Обсидиан'), ('magma_cream',4,'Сгусток магмы'), ('blue_ice',1,'Синий лёд'), ('lapis_lazuli',8,'Лазурит')),
 ('wisdom', 14, ('experience_bottle',4,'Пузырёк опыта'), ('emerald',8,'Изумруд'), ('bookshelf',2,'Книжная полка'), ('lapis_lazuli',8,'Лазурит')),
]
V_ = """
protection 5 iron_ingot:8 copper_ingot:8 leather:4 lapis_lazuli:4
fire_protection 5 iron_ingot:4 magma_cream:2 blaze_powder:2 lapis_lazuli:4
blast_protection 5 iron_ingot:4 gunpowder:8 obsidian:4 lapis_lazuli:4
projectile_protection 5 iron_ingot:4 arrow:16 leather:4 lapis_lazuli:4
feather_falling 5 feather:16 slime_ball:4 white_wool:4 lapis_lazuli:4
thorns 6 sweet_berries:16 pointed_dripstone:8 iron_nugget:16 lapis_lazuli:4
respiration 5 turtle_scute:1 pufferfish:2 glass_bottle:4 lapis_lazuli:4
aqua_affinity 8 turtle_scute:1 nautilus_shell:1 prismarine_crystals:4 lapis_lazuli:8
depth_strider 6 prismarine_shard:8 kelp:16 leather:4 lapis_lazuli:4
frost_walker 10 blue_ice:2 snowball:16 leather:4 lapis_lazuli:8
soul_speed 8 soul_sand:8 gold_ingot:4 leather:4 lapis_lazuli:4
swift_sneak 10 echo_shard:1 rabbit_foot:1 phantom_membrane:1 lapis_lazuli:4
sharpness 5 iron_sword:1 flint:8 quartz:8 lapis_lazuli:4
smite 4 gold_ingot:4 bone:8 glowstone_dust:4 lapis_lazuli:4
bane_of_arthropods 3 spider_eye:4 string:8 sugar:4 lapis_lazuli:4
knockback 4 slime_ball:4 stick:8 piston:1 lapis_lazuli:4
fire_aspect 8 iron_sword:1 blaze_powder:4 fire_charge:4 lapis_lazuli:4
looting 8 gold_ingot:8 emerald:2 rabbit_foot:1 lapis_lazuli:4
sweeping_edge 5 iron_sword:1 feather:8 iron_ingot:4 lapis_lazuli:4
lunge 5 iron_spear:1 sugar:8 feather:8 lapis_lazuli:4
density 6 iron_ingot:16 obsidian:4 breeze_rod:2 lapis_lazuli:4
breach 6 diamond:1 flint:8 breeze_rod:2 lapis_lazuli:4
wind_burst 10 breeze_rod:4 wind_charge:16 phantom_membrane:2 lapis_lazuli:8
efficiency 5 iron_pickaxe:1 redstone:8 sugar:8 lapis_lazuli:4
silk_touch 15 white_wool:4 slime_ball:8 diamond:2 lapis_lazuli:8
unbreaking 6 iron_ingot:8 diamond:1 obsidian:4 lapis_lazuli:4
fortune 10 diamond:2 emerald:4 gold_ingot:4 lapis_lazuli:4
power 5 bow:1 flint:8 string:8 lapis_lazuli:4
punch 5 bow:1 slime_ball:4 piston:1 lapis_lazuli:4
flame 10 bow:1 blaze_powder:8 fire_charge:4 lapis_lazuli:8
infinity 20 bow:1 arrow:64 ender_pearl:4 lapis_lazuli:8
multishot 15 crossbow:1 arrow:32 redstone:8 lapis_lazuli:8
quick_charge 5 crossbow:1 sugar:8 string:8 lapis_lazuli:4
piercing 4 crossbow:1 flint:8 quartz:8 lapis_lazuli:4
loyalty 6 ender_pearl:2 string:8 prismarine_shard:8 lapis_lazuli:4
impaling 5 prismarine_shard:8 pointed_dripstone:8 flint:8 lapis_lazuli:4
riptide 8 prismarine_crystals:4 nautilus_shell:1 feather:8 lapis_lazuli:4
channeling 15 copper_ingot:16 prismarine_shard:8 amethyst_shard:4 lapis_lazuli:8
luck_of_the_sea 6 fishing_rod:1 gold_nugget:16 nautilus_shell:1 lapis_lazuli:4
lure 5 fishing_rod:1 cod:4 spider_eye:4 lapis_lazuli:4
mending 30 experience_bottle:8 diamond:4 echo_shard:1 lapis_lazuli:16
binding_curse 3 fermented_spider_eye:1 string:16 bone:8 lapis_lazuli:4
vanishing_curse 3 fermented_spider_eye:1 ender_pearl:1 rotten_flesh:8 lapis_lazuli:4
"""
L = json.load(open('../src/main/resources/assets/libri/lang/ru_ru.json', encoding='utf8'))
MC = json.load(open('C:/Users/Nick/.minecraftx/assets/objects/6e/6e99abd3bef550b1723b2e0af539467192e56baa', encoding='utf8'))
def ru(i): return MC.get('item.minecraft.'+i) or MC['block.minecraft.'+i]
V = []
for l in V_.split('\n'):
    if l:
        n, c, *p = l.split(); V.append((n, int(c), *[(q.split(':')[0], int(q.split(':')[1]), ru(q.split(':')[0])) for q in p]))
ALL = [('libri', r) for r in R_]+[('minecraft', r) for r in V]
vanilla_ids = {n.split('/')[-1][:-5] for n in Z.namelist() if n.startswith('data/minecraft/enchantment/') and n.endswith('.json')}
assert vanilla_ids == {r[0] for r in V}, vanilla_ids ^ {r[0] for r in V}
sets = [frozenset(q[0] for q in r[2:]) for _, r in ALL]; assert len(set(sets)) == len(sets) and all(len(x) == 4 for x in sets), 'two recipes share their ingredients'
OUT = '../src/main/resources/data/libri/recipe/alchemy'; os.makedirs(OUT, exist_ok=True)
for ns, r in ALL:
    d = {'type': 'libri:alchemy', 'ingredients': [{'ingredient': 'minecraft:'+q[0], 'count': q[1]} for q in r[2:]], 'enchantment': f'{ns}:{r[0]}', 'cost': r[1]}
    open(f'{OUT}/{r[0]}.json', 'w', newline='\n').write(json.dumps(d, indent=2)+'\n')
TEX = Image.open('textures/gui/alchemy_table.png').convert('RGBA')
os.makedirs('recipes', exist_ok=True)
def card(n, r):
    W, H = 176, 160
    im = Image.new('RGBA', (W, H)); im.paste(TEX.crop((0, 0, W, 104)), (0, 0)); im.paste(TEX.crop((0, 100, W, 104)).resize((W, H-104), 0), (0, 104)); im.paste(TEX.crop((0, 184, W, 190)), (0, H-6))
    ImageDraw.Draw(im).rectangle((9, 106, W-10, H-8), fill=(34, 22, 18, 255))
    text(im, 8, 7, f"{n}. {L.get('enchantment.libri.'+r[0]) or MC['enchantment.minecraft.'+r[0]]}", (255, 226, 150), (30, 14, 8)); text(im, 147, 80, f'{r[1]} ур.', (128, 255, 110), (20, 50, 16), True)
    for k, (_, c, name) in enumerate(r[2:]): text(im, 14, 110+k*10, fit(f'{c} x {name}', 150), (232, 214, 190), (20, 12, 8))
    big = im.resize((W*K, H*K), 0); pos = [(51, 22), (80, 51), (51, 80), (22, 51)]
    for i, (x, y) in [(q[0], p) for q, p in zip(r[2:], pos)]+[('book', (51, 51)), ('enchanted_book', (139, 51))]:
        t = icon(i); big.paste(t, (x*K, y*K), t)
    over = Image.new('RGBA', (W, H))
    for (_, c, _), (x, y) in zip(r[2:], pos):
        if c > 1:
            for dx, dy in ((-1, 0), (0, -1), (-1, -1), (1, -1), (-1, 1)): text(over, x+17-tw(str(c))+dx, y+9+dy, str(c), (24, 18, 22))
            text(over, x+17-tw(str(c)), y+9, str(c), (255, 255, 255), (62, 62, 62))
    over = over.resize((W*K, H*K), 0); big.paste(over, (0, 0), over); return big
def fit(t, w):
    while tw(t) > w: t = t[:-2]+'.'
    return t
def sheets(rs, first, prefix):
    cards = [card(first+k, r) for k, r in enumerate(rs)]
    for r, c in zip(rs, cards): c.save(f'recipes/{r[0]}.png')
    w, h = cards[0].size
    for s in range((len(cards)+(8 if prefix else 5))//(9 if prefix else 6)):
        n = 9 if prefix else 6; part = cards[s*n:s*n+n]
        o = Image.new('RGB', (w*3+80, (h+20)*((len(part)+2)//3)+20), (20, 16, 24))
        for k, c in enumerate(part): o.paste(c, (20+k % 3*(w+20), 20+k//3*(h+20)), c)
        o.save(f'recipes/_{prefix or "list"}_{s+1}.png')
sheets(R_, 1, ''); sheets(V, 22, 'vanilla')
