import base64, html
b = lambda p: 'data:image/png;base64,'+base64.b64encode(open(p, 'rb').read()).decode()
A = [
('salamander_ring','Кольцо саламандры','Кольцо','Огонь не наносит урона, лава жжёт вдвое слабее.','Саламандра спала в лаве тысячу лет. Кузнец унёс её последний выдох, заперев его в обсидиане.'),
('tide_ring','Кольцо приливов','Кольцо','Дыхание под водой и быстрое плавание.','Море отдало его утопленнику, чтобы он наконец вернулся домой.'),
('blood_ring','Кольцо крови','Кольцо','10% урона в ближнем бою возвращается здоровьем.','Камень был прозрачным, пока его не надел первый хозяин.'),
('dragon_necklace','Ожерелье дракона','Ожерелье','+15% урона, дыхание дракона не вредит.','Глаз ещё моргает. Обычно перед боем.'),
('wolf_necklace','Ожерелье волчьей стаи','Ожерелье','+10% скорости. Твои волки рядом бьют на 30% сильнее.','Пять клыков от пяти вожаков. Каждый отдал свой сам.'),
('phoenix_pendant','Кулон феникса','Кулон','Раз в 10 минут спасает от смерти: оставляет 4 сердца и защиту от огня.','Он сгорает вместе с тобой и возвращается вместе с тобой.'),
('moon_pendant','Лунный кулон','Кулон','Ночью даёт ночное зрение и Скорость I.','Осколок упал в озеро, и всю ту ночь луна была ущербной.'),
('star_pendant','Кулон путеводной звезды','Кулон','Притягивает предметы и опыт в радиусе 6 блоков.','Моряки шли за звездой. Эта звезда сама идёт за тобой.'),
('titan_bracelet','Браслет титана','Браслет','+4 сердца, отбрасывание вдвое слабее.','Титану он был кольцом на мизинец.'),
('thunder_bracelet','Браслет громовержца','Браслет','Каждый пятый удар бьёт цель молнией. Тебе молнии не вредят.','Кто-то поймал грозу за хвост и застегнул на запястье.'),
('miner_bracelet','Браслет рудокопа','Браслет','Блоки ломаются на 25% быстрее.','На внутренней стороне выцарапано: «Глубже. Ещё глубже».'),
('clover_charm','Клевер удачи','Амулет','Удача I, шанс 20% на двойную добычу с мобов.','Четвёртый лист вырос там, где ударила радуга.'),
('abyss_eye','Око бездны','Амулет','Присядь, и мобы в радиусе 16 блоков подсветятся. Эффект «Тьма» не действует.','Не смотри в него долго. Оно уже посмотрело.'),
('alchemist_hourglass','Песочные часы алхимика','Амулет','Полезные зелья действуют на 50% дольше.','Песок в них сыплется вверх, если никто не видит.')]
B = [('wanderer_belt','Пояс странника','I уровень','+5 мест под артефакты.','В его сумках побывало полмира.'),
('guard_belt','Пояс стража','II уровень','+10 мест под артефакты.','Стража давно нет, а пост он всё ещё держит.'),
('keeper_belt','Пояс хранителя','III уровень','+15 мест под артефакты.','Каждый камень помнит имя прежнего владельца.')]
def cards(L): return '<div class=cards>'+''.join(f'<article><img class=ic src="{b(f"textures/item/{i}.png")}" alt=""><div><h3>{n}</h3><p class=k>{k}</p><p>{e}</p><p class=l>{l}</p></div></article>' for i, n, k, e, l in L)+'</div>'
def fig(n, c): return f'<figure><img src="{b(f"mock/{n}.png")}" alt="{html.escape(c)}"><figcaption>{c}</figcaption></figure>'
OLD = '../src/main/resources/assets/libri/textures/'
P = f'''<!DOCTYPE html><html lang=ru><meta charset=utf-8><meta name=viewport content="width=device-width"><title>Libri: макеты</title><style>
*{{box-sizing:border-box}}body{{margin:0;background:#1b1522;color:#eee6f2;font:16px/1.5 "Segoe UI",system-ui,sans-serif}}main{{max-width:1180px;margin:auto;padding:32px 20px 64px}}
h1{{font-size:30px;margin:0 0 4px}}h2{{font-size:22px;color:#ffd67a;margin:48px 0 14px}}h3{{margin:0;font-size:17px}}p{{margin:4px 0}}img{{image-rendering:pixelated;max-width:100%;display:block}}
.row{{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,420px),1fr));gap:20px}}figure{{margin:0}}figcaption{{padding:8px 2px;color:#c9bcd3}}
.cards{{display:grid;grid-template-columns:repeat(auto-fill,minmax(min(100%,340px),1fr));gap:14px}}article{{display:flex;gap:14px;background:#2a2033;border-radius:8px;padding:14px}}.ic{{width:96px;height:96px;flex:none}}
.k{{color:#b9a6c8;font-size:14px;margin:0 0 4px}}.l{{color:#cda2ee;font-style:italic;font-size:15px}}.pair{{display:flex;gap:40px;align-items:end}}.pair img{{width:160px;height:160px}}</style><main>
<h1>Libri: макеты</h1><p>В мод ещё ничего не внесено. Картинки нарисованы в размере, в котором встанут в игру.</p>
<h2>1. Вкладка творческого режима</h2><div class=row>{fig('creative_tab','Свой фон, вкладка и ползунок')}</div>
<h2>2. Алхимический стол</h2><div class=row>{fig('alchemy_table','Книга в центре, четыре ингредиента вокруг, справа зачарованная книга. Рецепт на картинке условный')}</div>
<h2>Кузня</h2><div class=row>{fig('forge_combine','Объединение: то же, что наковальня')}{fig('forge_disenchant','Снятие чар: то же, что точило')}{fig('forge_gems','Самоцветы: кладётся только броня и инструменты. Слоты справа пустые, положить в них пока ничего нельзя')}</div>
<h2>3. Кольцо ангела</h2><div class=pair><figure><img src="{b(OLD+'item/angel_ring.png')}" alt=""><figcaption>Было</figcaption></figure><figure><img src="{b('textures/item/angel_ring.png')}" alt=""><figcaption>Стало</figcaption></figure></div>
<h2>Меню артефактов и кнопка</h2><div class=row>{fig('artifacts_plain','Без пояса: 5 мест. Пояс лежит в отдельном слоте снизу')}{fig('artifacts_belt_1','Пояс странника: +5')}{fig('artifacts_belt_2','Пояс стража: +10')}{fig('artifacts_belt_3','Пояс хранителя: +15')}</div>
<figure style="max-width:432px;margin-top:20px"><img src="{b('mock/button.png')}" alt=""><figcaption>Кнопка: обычная, под курсором, меню открыто</figcaption></figure>
<h2>Пояса</h2><p>Не артефакты: только добавляют места. В новые места подходит любой артефакт.</p><br>{cards(B)}
<h2>4. Новые артефакты: 14</h2>{cards(A)}</main></html>'''
assert len(A) == 14
open('preview.html', 'w', encoding='utf8').write(P)
