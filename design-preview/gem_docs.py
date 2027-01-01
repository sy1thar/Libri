"""Writes GEMS.md, the list of gemstones, from gem_table.py and the vanilla biome names of the game's language."""
import json, sys
from pathlib import Path
import gem_table as table

RANKS = {'c': 'Обычные', 'r': 'Редкие', 'l': 'Легендарные'}
VEINS = {'c': 'жила 2–3 блока, одна на 2 чанка', 'r': 'жила 1–2 блока, одна на 6 чанков', 'l': 'один блок, один на 20 чанков'}
SKY = {'alexandrite': 'под метеоритом', 'tektite': 'кора кратера', 'moissanite': 'сердце метеорита'}
biome_names = json.loads(Path(sys.argv[1]).read_text(encoding='utf-8')) if len(sys.argv) > 1 else {}
rows = [line.split('|') for line in table.TABLE.strip().splitlines()]


def biomes(names):
    return ', '.join(biome_names.get('biome.minecraft.' + n.strip(), n.strip()) for n in names.split(','))


out = ['# Самоцветы', '', 'Файл создаёт `design-preview/gem_docs.py`, править нужно `gem_table.py`. R — клавиша «Сила самоцвета», её можно сменить в настройках управления.', '']
for rank, title in RANKS.items():
    stones = [r for r in rows if r[1] == rank and r[4]]
    out += [f'## {title} ({len(stones)})', '', f'Руда: {VEINS[rank]} в своём биоме.', '']
    out += ['| Камень | Биом | Высота |' + (' Оружие | Броня | Инструмент |'), '| :--- | :--- | :---: |' + (' :--- | :--- | :--- |')]
    for r in stones:
        row = f"| **{r[8]}** | {biomes(r[4])} | {r[3].replace('..', ' … ')} |"
        row += ''.join(f' {texts[1]} |' for texts in table.PERKS[r[0]]).replace('%s', 'R')
        out.append(row)
    out.append('')
stones = [r for r in rows if not r[4]]
out += [f'## Метеоритные ({len(stones)})', '', 'Руда есть только у метеоритов: в великом её больше всего, в обычном меньше, в осколке иногда попадается тектит. В сундуках этих камней нет. Гранятся по цене легендарных.', '',
        '| Камень | Где | Оружие | Броня | Инструмент |', '| :--- | :--- | :--- | :--- | :--- |']
for r in stones:
    out.append(f"| **{r[8]}** | {SKY[r[0]]} |" + ''.join(f' {texts[1]} |' for texts in table.PERKS[r[0]]))
out.append('')
Path(__file__).parent.parent.joinpath('GEMS.md').write_text('\n'.join(out), encoding='utf-8', newline='\n')
