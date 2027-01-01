"""Every gemstone of Libri: id, rarity, host rock, height, biomes, look and names. gems.py turns the table into files."""
# id | rarity | host | y from..to | biomes | colour(s) | cut | en | ru | uk | ru ore | uk ore
TABLE = '''
ruby|c|basalt|20..110|basalt_deltas|d81e3c|cushion|Ruby|Рубин|Рубін|Рубиновая|Рубінова
topaz|c|over|20..75|badlands|f2a51c|pear|Topaz|Топаз|Топаз|Топазовая|Топазова
onyx|c|over|-60..-36|jagged_peaks|2c2a38|square|Onyx|Оникс|Онікс|Ониксовая|Оніксова
tourmaline|c|over|20..110|windswept_hills|e04a8c,38b070|baton|Tourmaline|Турмалин|Турмалін|Турмалиновая|Турмалінова
opal|c|over|-50..50|lush_caves|dfe9f2,5cc8d8,f08ab0|oval|Opal|Опал|Опал|Опаловая|Опалова
garnet|c|over|-24..56|savanna|9c1c2a|hex|Garnet|Гранат|Гранат|Гранатовая|Гранатова
amber|c|over|-8..60|taiga|e88a10|drop|Amber|Янтарь|Бурштин|Янтарная|Бурштинова
jade|c|over|-24..56|jungle|3fa566|round|Jade|Нефрит|Нефрит|Нефритовая|Нефритова
malachite|c|over|-24..56|swamp|149a62,0a5c40|oval|Malachite|Малахит|Малахіт|Малахитовая|Малахітова
hematite|c|over|-50..50|dripstone_caves|6b6f7c,8c3a34|round|Hematite|Гематит|Гематит|Гематитовая|Гематитова
turquoise|c|over|-8..60|sunflower_plains|2cc4bc|oval|Turquoise|Бирюза|Бірюза|Бирюзовая|Бірюзова
carnelian|c|over|0..90|windswept_savanna|d8521e|shield|Carnelian|Сердолик|Сердолік|Сердоликовая|Сердолікова
jasper|c|over|10..75|wooded_badlands|a8452c,d09048|square|Jasper|Яшма|Яшма|Яшмовая|Яшмова
citrine|c|over|10..75|eroded_badlands|f4d43c|hex|Citrine|Цитрин|Цитрин|Цитриновая|Цитринова
agate|c|over|-24..56|birch_forest|b87858,ead2b8|oval|Agate|Агат|Агат|Агатовая|Агатова
peridot|c|over|-24..50|mangrove_swamp|9cc42c|cushion|Peridot|Перидот|Перидот|Перидотовая|Перидотова
sodalite|c|over|-24..50|river|2c4cb0,d8def0|shield|Sodalite|Содалит|Содаліт|Содалитовая|Содалітова
galena|c|over|0..100|windswept_gravelly_hills|8a90a4|square|Galena|Галенит|Галеніт|Галенитовая|Галенітова
azurite|c|over|-60..0|deep_ocean|1c50d8|kite|Azurite|Азурит|Азурит|Азуритовая|Азуритова
rhodonite|c|over|-24..56|forest|e0607c,40262e|heart|Rhodonite|Родонит|Родоніт|Родонитовая|Родонітова
aquamarine|c|over|-40..36|lukewarm_ocean|6cd8ea|baton|Aquamarine|Аквамарин|Аквамарин|Аквамариновая|Аквамаринова
pyrope|c|nether|12..115|nether_wastes|f0441c|drop|Pyrope|Пироп|Піроп|Пироповая|Піропова
zircon|r|over|30..150|frozen_peaks|b8e4f4|kite|Zircon|Циркон|Циркон|Цирконовая|Цирконова
labradorite|r|over|-60..-12|dark_forest|3c5470,48c8d0|shield|Labradorite|Лабрадорит|Лабрадорит|Лабрадоритовая|Лабрадоритова
heliodor|r|over|-60..-12|desert|fae868|baton|Heliodor|Гелиодор|Геліодор|Гелиодоровая|Геліодорова
spinel|r|nether|12..115|crimson_forest|e82c68|star|Spinel|Шпинель|Шпінель|Шпинелевая|Шпінелева
ametrine|r|over|-40..50|flower_forest|9a48d8,f4c040|square|Ametrine|Аметрин|Аметрин|Аметриновая|Аметринова
fluorite|r|over|-40..60|ice_spikes|6cd0a0,8c64d8|hex|Fluorite|Флюорит|Флюорит|Флюоритовая|Флюоритова
celestine|r|over|10..120|cherry_grove|9cc8f8|kite|Celestine|Целестин|Целестин|Целестиновая|Целестинова
pyrite|r|over|-40..50|plains|d8b848|square|Pyrite|Пирит|Пірит|Пиритовая|Піритова
serpentine|r|over|-40..50|bamboo_jungle|5c9c3c,243c20|drop|Serpentine|Серпентин|Серпентин|Серпентиновая|Серпентинова
chrysoberyl|r|over|-40..50|sparse_jungle|d0d048,6c8c18|round|Chrysoberyl|Хризоберилл|Хризоберил|Хризоберилловая|Хризоберилова
tanzanite|r|over|-40..50|old_growth_pine_taiga,old_growth_spruce_taiga|5848d8|cushion|Tanzanite|Танзанит|Танзаніт|Танзанитовая|Танзанітова
dioptase|r|over|20..130|stony_peaks|08b488|kite|Dioptase|Диоптаз|Діоптаз|Диоптазовая|Діоптазова
morion|r|over|-40..40|pale_garden|40302c,8c7468|pear|Morion|Морион|Моріон|Морионовая|Моріонова
kyanite|r|over|-40..56|snowy_plains|4c84d0|baton|Kyanite|Кианит|Кіаніт|Кианитовая|Кіанітова
staurolite|r|over|0..110|grove|8c4c2c|cross|Staurolite|Ставролит|Ставроліт|Ставролитовая|Ставролітова
nacre|r|over|-40..36|warm_ocean|f4e8ec,c8d8f0,f0c8dc|round|Nacre|Перламутр|Перламутр|Перламутровая|Перламутрова
larimar|r|over|-40..36|cold_ocean|58b8e0,e8f8fc|oval|Larimar|Ларимар|Ларимар|Ларимаровая|Ларимарова
vulcanite|r|nether|12..115|warped_forest|48342c,f87818|shield|Vulcanite|Вулканит|Вулканіт|Вулканитовая|Вулканітова
carbonado|l|nether|6..34|soul_sand_valley|24242c,68687c|star|Carbonado|Карбонадо|Карбонадо|Карбонадовая|Карбонадова
cinnabar|l|over|-50..44|mushroom_fields|e03418,701010|heart|Cinnabar|Киноварь|Кіновар|Киноварная|Кіноварна
sugilite|l|over|-60..-8|deep_dark|8828b0,c868e0|cushion|Sugilite|Сугилит|Сугіліт|Сугилитовая|Сугілітова
iolite|l|end|20..75|end_highlands|5050b8,8c94e0|kite|Iolite|Иолит|Іоліт|Иолитовая|Іолітова
benitoite|l|end|20..70|end_midlands|2c58f0,70c0ff|triangle|Benitoite|Бенитоит|Бенітоїт|Бенитоитовая|Бенітоїтова
void_quartz|l|end|30..75|small_end_islands|1c1030,a040f0|star|Void Quartz|Пустотный кварц|Порожнечний кварц|Пустотно-кварцевая|Порожнечно-кварцова
alexandrite|l|over|0..0||1c8c6c,b02858|hex|Alexandrite|Александрит|Олександрит|Александритовая|Олександритова
tektite|l|crater|0..0||586c38,2c3820|drop|Tektite|Тектит|Тектит|Тектитовая|Тектитова
moissanite|l|meteor|0..0||b8e8e0,c8a0ff|star|Moissanite|Муассанит|Муасаніт|Муассанитовая|Муасанітова
'''
GEMS = []
for line in TABLE.strip().splitlines():
    f = line.split('|'); lo, hi = f[3].split('..')
    GEMS.append(dict(id=f[0], rarity=f[1], host=f[2], lo=int(lo), hi=int(hi), biomes=f[4].split(','), colors=f[5].split(','), cut=f[6],
                     en=f[7], ru=f[8], uk=f[9], ruore=f[10], ukore=f[11]))

# Stones without biomes lie only in meteorites.

# id: weapon, armor, tool; each in en, ru, uk. Gems without a line have no powers yet.
PERKS = {k: [[x.strip() for x in part.split('/')] for part in v.split('|')] for k, v in {
'ruby': '''each hit in a row is 10% stronger, up to +50%; a 3 second pause resets it / каждый удар подряд на 10% сильнее, до +50%; пауза в 3 секунды сбрасывает / кожен удар поспіль на 10% сильніший, до +50%; пауза в 3 секунди скидає
| a kill gives 2 temporary hearts, up to 6 / убийство даёт 2 временных сердца, до 6 / вбивство дає 2 тимчасові серця, до 6
| mining without a pause speeds up to double / копаешь без остановки: скорость растёт до двойной / копаєш без зупинки: швидкість росте до подвійної''',
'topaz': '''sneak for 2 seconds: the next hit deals 2.5 times the damage / присядь на 2 секунды: следующий удар в 2,5 раза сильнее / присядь на 2 секунди: наступний удар у 2,5 раза сильніший
| sneak for 2 seconds: the next jump is 5 blocks high / присядь на 2 секунды: следующий прыжок на 5 блоков / присядь на 2 секунди: наступний стрибок на 5 блоків
| sneak for 2 seconds: the next block opens a tunnel 8 blocks long / присядь на 2 секунды: следующий блок пробивает тоннель на 8 блоков / присядь на 2 секунди: наступний блок пробиває тунель на 8 блоків''',
'onyx': '''ignores half of the armor / удар проходит сквозь половину брони / удар проходить крізь половину броні
| one hit takes at most 4 hearts / один удар снимает не больше 4 сердец / один удар знімає не більше 4 сердець
| obsidian and other very hard blocks break 4 times faster / обсидиан и другие очень твёрдые блоки ломаются в 4 раза быстрее / обсидіан та інші дуже тверді блоки ламаються в 4 рази швидше''',
'tourmaline': '''reach +1.5 blocks / дальность удара +1,5 блока / дальність удару +1,5 блока
| press left or right twice to dash 4 blocks / дважды нажми влево или вправо: рывок на 4 блока / двічі натисни ліворуч або праворуч: ривок на 4 блоки
| mines and places 3 blocks farther / копает и ставит блоки на 3 блока дальше / копає і ставить блоки на 3 блоки далі''',
'opal': '''a second later the hit repeats with 40% of its damage / через секунду удар повторяется на 40% урона / за секунду удар повторюється на 40% шкоди
| once in 20 seconds a hit returns to the enemy / раз в 20 секунд полученный удар возвращается врагу / раз на 20 секунд отриманий удар повертається ворогу
| ore stays in place with a 15% chance; not with Silk Touch / руда с шансом 15% остаётся на месте; не работает с шёлковым касанием / руда з шансом 15% лишається на місці; не працює з шовковим дотиком''',
'garnet': '''opens a wound: 3 damage over 3 seconds / открывает рану: 3 урона за 3 секунды / відкриває рану: 3 шкоди за 3 секунди
| 5 seconds without damage, and health returns quickly / 5 секунд без урона, и здоровье быстро растёт / 5 секунд без шкоди, і здоров'я швидко росте
| every 30 blocks restore hunger / каждые 30 блоков восстанавливают голод / кожні 30 блоків відновлюють голод''',
'amber': '''every 4th hit pins the enemy for 1.5 seconds / каждый 4-й удар приковывает врага на 1,5 секунды / кожен 4-й удар приковує ворога на 1,5 секунди
| whoever hits you slows down for 3 seconds / ударивший тебя замедляется на 3 секунды / той, хто вдарив тебе, сповільнюється на 3 секунди
| sand does not fall and liquids do not flow into the tunnel / песок не сыплется, а вода и лава не затекают в тоннель / пісок не сиплеться, а вода й лава не затікають у тунель''',
'jade': '''after a 3 second pause the hit is always critical / после паузы в 3 секунды удар всегда критический / після паузи в 3 секунди удар завжди критичний
| stand still, and nothing can push you / стоишь на месте: тебя не сдвинуть / стоїш на місці: тебе не зрушити
| full speed under water and in the air / полная скорость под водой и в прыжке / повна швидкість під водою і в стрибку''',
'malachite': '''animals drop twice as much / с животных вдвое больше добычи / з тварин удвічі більше здобичі
| crops around you grow faster / посевы рядом растут быстрее / посіви поруч ростуть швидше
| trees and crops are planted again / дерево и урожай сажаются заново / дерево і врожай саджаються знову''',
'hematite': '''a hit in a fall strikes everyone within 3 blocks for half the damage / удар в падении бьёт всех в 3 блоках на половину урона / удар у падінні б'є всіх у 3 блоках на половину шкоди
| enemies nearby take your fall damage instead of you / урон от твоего падения получают враги рядом / шкоду від твого падіння отримують вороги поруч
| breaks 2 more blocks below / ломает ещё 2 блока снизу / ламає ще 2 блоки знизу''',
'turquoise': '''a hit at a run is 50% stronger / удар с разбега на 50% сильнее / удар з розбігу на 50% сильніший
| on paths, gravel and bricks you are 20% faster / по тропам, гравию и кирпичу бежишь на 20% быстрее / стежками, гравієм і цеглою біжиш на 20% швидше
| sneak to see the way home / присядь: увидишь дорогу домой / присядь: побачиш дорогу додому''',
'carnelian': '''+25% damage if the enemy has more health than you / +25% урона, если у врага больше здоровья, чем у тебя / +25% шкоди, якщо у ворога більше здоров'я, ніж у тебе
| with three enemies around you take 25% less damage / трое врагов рядом: урон по тебе меньше на 25% / троє ворогів поруч: шкода по тобі менша на 25%
| mines 40% faster near an enemy / рядом с врагом копает на 40% быстрее / поруч із ворогом копає на 40% швидше''',
'jasper': '''a miss does not reset the swing / промах не сбивает замах / промах не збиває замах
| running does not use hunger / бег не тратит голод / біг не витрачає голод
| does not break: it falls asleep until repaired / не ломается, а засыпает до починки / не ламається, а засинає до ремонту''',
'citrine': '''25% chance of gold nuggets from a kill / с шансом 25% убитый враг роняет золотые самородки / з шансом 25% убитий ворог губить золоті самородки
| villagers sell 10% cheaper / жители продают на 10% дешевле / селяни продають на 10% дешевше
| 5% chance of a gold nugget in stone / с шансом 5% в камне попадается золотой самородок / з шансом 5% у камені трапляється золотий самородок''',
'agate': '''each hit takes 1 armor off the enemy for 10 seconds, up to 6 / каждый удар снимает с врага 1 броню на 10 секунд, до 6 / кожен удар знімає з ворога 1 броню на 10 секунд, до 6
| once in 30 seconds a layer grows that stops one hit / раз в 30 секунд нарастает слой, который гасит один удар / раз на 30 секунд наростає шар, який гасить один удар
| breaks a row of 3 blocks / ломает ряд из 3 блоков / ламає ряд із 3 блоків''',
'peridot': '''poisons for 4 seconds / отравляет на 4 секунды / отруює на 4 секунди
| poison does not work on you / яд на тебя не действует / отрута на тебе не діє
| cobwebs, vines and leaves break at once / паутина, лозы и листва ломаются мгновенно / павутина, ліани й листя ламаються миттєво''',
'sodalite': '''in the rain the hit also strikes a second enemy for half the damage / в дождь удар задевает второго врага на половину урона / у дощ удар зачіпає другого ворога на половину шкоди
| rain heals you: 1 health every 2 seconds / дождь лечит: 1 здоровье за 2 секунды / дощ лікує: 1 здоров'я за 2 секунди
| dries up the water within 2 blocks / осушает воду в 2 блоках вокруг / осушує воду у 2 блоках навколо''',
'galena': '''for 5 seconds the enemy cannot jump or teleport / 5 секунд враг не прыгает и не телепортируется / 5 секунд ворог не стрибає і не телепортується
| explosions do not throw you / взрывы тебя не отбрасывают / вибухи тебе не відкидають
| breaks a whole column of sand or gravel, up to 16 blocks / столб песка или гравия ломается целиком, до 16 блоков / стовп піску чи гравію ламається цілком, до 16 блоків''',
'azurite': '''the deeper, the stronger the hit: up to +30% / чем ниже, тем сильнее удар: до +30% / що нижче, то сильніший удар: до +30%
| the deeper, the less damage you take: up to -20% / чем ниже, тем меньше урона по тебе: до -20% / що нижче, то менше шкоди по тобі: до -20%
| the deeper, the faster it mines: up to +60% / чем ниже, тем быстрее копает: до +60% / що нижче, то швидше копає: до +60%''',
'rhodonite': '''a hit gives allies within 10 blocks Strength for 4 seconds / удар даёт союзникам в 10 блоках силу на 4 секунды / удар дає союзникам у 10 блоках силу на 4 секунди
| allies within 10 blocks get half of your healing / союзники в 10 блоках получают половину твоего лечения / союзники в 10 блоках отримують половину твого лікування
| players within 10 blocks mine faster / игроки в 10 блоках копают быстрее / гравці в 10 блоках копають швидше''',
'aquamarine': '''a wave pushes away enemies within 4 blocks in front of you / волна смывает врагов в 4 блоках перед тобой / хвиля змиває ворогів у 4 блоках перед тобою
| you run on water / бегаешь по воде / бігаєш по воді
| does not wear out under water / не изнашивается под водой / не зношується під водою''',
'pyrope': '''+30% damage to burning enemies / +30% урона горящим врагам / +30% шкоди ворогам, що горять
| whoever hits you by hand catches fire for 4 seconds / ударивший тебя вблизи загорается на 4 секунды / той, хто вдарив тебе зблизька, спалахує на 4 секунди
| mines 50% faster in the Nether / в Незере копает на 50% быстрее / у Незері копає на 50% швидше''',
'zircon': '''tosses the enemy into the air / подбрасывает врага в воздух / підкидає ворога в повітря
| Shift in the air: a slow descent / Shift в воздухе: плавный спуск / Shift у повітрі: плавний спуск
| right click at the sky places a block from the other hand in the air / правый клик в пустоту ставит блок из второй руки в воздух / правий клік у порожнечу ставить блок з другої руки в повітря''',
'labradorite': '''triple damage to those who have not noticed you / втрое сильнее бьёт тех, кто тебя не заметил / втричі сильніше б’є тих, хто тебе не помітив
| while you sneak, creatures see you from half the distance / присел: мобы видят тебя вдвое ближе / присів: моби бачать тебе вдвічі ближче
| no monsters appear within 48 blocks while you mine / пока копаешь, в 48 блоках не появляются монстры / поки копаєш, у 48 блоках не з’являються монстри''',
'heliodor': '''+40% damage to the undead and blinds them for 2 seconds / +40% урона нежити и слепит её на 2 секунды / +40% шкоди нежиті й засліплює її на 2 секунди
| it is light around you / вокруг тебя светло / навколо тебе світло
| leaves a flame in the dark every 8 blocks / в темноте оставляет огонёк каждые 8 блоков / у темряві лишає вогник кожні 8 блоків''',
'spinel': '''every kill makes you 1% stronger against that kind, up to +30% / каждый убитый даёт +1% урона по его виду, до +30% / кожен убитий дає +1% шкоди по його виду, до +30%
| -25% damage from the one who hit you last / -25% урона от того, кто ударил тебя последним / -25% шкоди від того, хто вдарив тебе останнім
| a broken ore shows the same ore within 8 blocks through walls / сломанная руда показывает сквозь стены такую же в 8 блоках / зламана руда показує крізь стіни таку саму у 8 блоках''',
'ametrine': '''key %s: +20% damage or +20% attack speed / клавиша %s: +20% урона или +20% скорости удара / клавіша %s: +20% шкоди або +20% швидкості удару
| Shift+%s: -15% damage taken or +15% speed / Shift+%s: -15% урона по тебе или +15% скорости бега / Shift+%s: -15% шкоди по тобі або +15% швидкості бігу
| key %s: +2 Fortune or Silk Touch / клавиша %s: +2 к Удаче или Шёлковое касание / клавіша %s: +2 до Удачі або Шовковий дотик''',
'fluorite': '''a hit returns half of the last damage you took / удар возвращает половину последнего полученного урона / удар повертає половину останньої отриманої шкоди
| Shift+%s: back to where you were 5 seconds ago, every 30 seconds / Shift+%s: туда, где ты был 5 секунд назад, раз в 30 секунд / Shift+%s: туди, де ти був 5 секунд тому, раз на 30 секунд
| key %s: puts the last block back for what fell out of it; not for ores / клавиша %s: ставит последний блок обратно за то, что из него выпало; кроме руд / клавіша %s: ставить останній блок назад за те, що з нього випало; крім руд''',
'celestine': '''+50% damage to those in the air / +50% урона тем, кто в воздухе / +50% шкоди тим, хто в повітрі
| a second jump in the air / второй прыжок в воздухе / другий стрибок у повітрі
| blocks above your head break 60% faster / блоки над головой ломаются на 60% быстрее / блоки над головою ламаються на 60% швидше''',
'pyrite': '''25% chance that the enemy hits its neighbour / с шансом 25% враг бьёт своего соседа / з шансом 25% ворог б’є свого сусіда
| low health leaves a double of you to the enemies, every 40 seconds / при малом здоровье оставляет врагам твоего двойника, раз в 40 секунд / при малому здоров’ї лишає ворогам твого двійника, раз на 40 секунд
| stone gives flint and coal, 5% chance each / из камня выпадают кремень и уголь, шанс каждого 5% / з каменю випадають кремінь і вугілля, шанс кожного 5%''',
'serpentine': '''double damage in the back / вдвое сильнее бьёт в спину / удвічі сильніше б’є у спину
| Shift before a gap: you crawl where only one block is free / Shift перед щелью: пролезаешь туда, где свободен один блок / Shift перед щілиною: пролазиш туди, де вільний один блок
| with Shift digs a staircase of 8 steps; look up to dig up / с Shift копает лестницу на 8 ступеней; смотри вверх, чтобы копать вверх / із Shift копає сходи на 8 сходинок; дивись угору, щоб копати вгору''',
'chrysoberyl': '''look at the enemy for 2 seconds: +50% to the next hit / смотри на врага 2 секунды: следующий удар +50% / дивись на ворога 2 секунди: наступний удар +50%
| creepers keep 8 blocks away from you / криперы обходят тебя за 8 блоков / кріпери обходять тебе за 8 блоків
| shows lava and caves 7 blocks behind the wall / показывает лаву и пустоты на 7 блоков за стеной / показує лаву й порожнечі на 7 блоків за стіною''',
'tanzanite': '''every second attack of the victim misses for 5 seconds / 5 секунд каждая вторая атака врага проходит мимо / 5 секунд кожна друга атака ворога минає ціль
| low health slows the enemies within 8 blocks / при малом здоровье враги в 8 блоках замедлены / при малому здоров’ї вороги у 8 блоках сповільнені
| furnaces within 6 blocks work twice as fast / печи в 6 блоках работают вдвое быстрее / печі у 6 блоках працюють удвічі швидше''',
'dioptase': '''key %s: a circle of 6 blocks for 20 seconds, enemies in it take +25% / клавиша %s: круг на 6 блоков и 20 секунд, враги в нём получают +25% урона / клавіша %s: коло на 6 блоків і 20 секунд, вороги в ньому отримують +25% шкоди
| Shift+%s: a circle of 6 blocks for 20 seconds, in it you take -25% / Shift+%s: круг на 6 блоков и 20 секунд, в нём по тебе -25% урона / Shift+%s: коло на 6 блоків і 20 секунд, у ньому по тобі -25% шкоди
| key %s marks two corners: nothing outside of them breaks / клавиша %s отмечает два угла: за их пределами ничего не сломать / клавіша %s позначає два кути: поза ними нічого не зламати''',
'morion': '''the enemy loses a quarter of its strength for 5 seconds / враг на 5 секунд теряет четверть силы / ворог на 5 секунд втрачає чверть сили
| food you have no room for is kept, up to 20 points / лишняя еда идёт в запас, до 20 единиц / зайва їжа йде в запас, до 20 одиниць
| every third block of stone repairs the tool by 4 / каждый третий камень чинит инструмент на 4 / кожен третій камінь лагодить інструмент на 4''',
'kyanite': '''pierces the enemies 3 blocks behind the victim / прошивает врагов на 3 блока за жертвой / прошиває ворогів на 3 блоки за жертвою
| running straight speeds you up to +40% / бег по прямой разгоняет до +40% / біг по прямій розганяє до +40%
| digs 3 blocks deep / копает на 3 блока в глубину / копає на 3 блоки в глибину''',
'staurolite': '''half of the damage also hits the enemies beside you / половина урона достаётся врагам по бокам / половина шкоди дістається ворогам з боків
| -35% damage from behind / -35% урона со спины / -35% шкоди зі спини
| digs a cross of 5 blocks / копает крест из 5 блоков / копає хрест із 5 блоків''',
'nacre': '''damage the dead did not need goes into the next hit / лишний для убитого урон уходит в следующий удар / зайва для вбитого шкода йде в наступний удар
| healing beyond full health gives up to 4 temporary hearts / лишнее лечение даёт до 4 временных сердец / зайве лікування дає до 4 тимчасових сердець
| spare repair is kept, up to 200 points / лишняя починка копится, до 200 единиц / зайвий ремонт накопичується, до 200 одиниць''',
'larimar': '''damage comes in waves, up to +40% / урон идёт волнами, до +40% / шкода йде хвилями, до +40%
| protection comes in waves, up to -30% / защита идёт волнами, до -30% урона / захист іде хвилями, до -30% шкоди
| speed comes in waves, up to +60% / скорость идёт волнами, до +60% / швидкість іде хвилями, до +60%''',
'vulcanite': '''the dead explode: 3 hearts to enemies within 3 blocks, blocks stay whole / убитый взрывается: 3 сердца врагам в 3 блоках, блоки целы / убитий вибухає: 3 серця ворогам у 3 блоках, блоки цілі
| -50% damage from explosions / -50% урона от взрывов / -50% шкоди від вибухів
| key %s: the next block blows out a cube of 3x3x3, every 10 seconds / клавиша %s: следующий блок вышибает куб 3×3×3, раз в 10 секунд / клавіша %s: наступний блок вибиває куб 3×3×3, раз на 10 секунд''',
'carbonado': '''+40% damage, but +20% to you / +40% урона, но и по тебе +20% / +40% шкоди, але й по тобі +20%
| -4 hearts, but -35% damage taken / -4 сердца, зато -35% урона по тебе / -4 серця, зате -35% шкоди по тобі
| digs twice as fast and wears out twice as fast / копает вдвое быстрее и вдвое быстрее ломается / копає вдвічі швидше і вдвічі швидше ламається''',
'cinnabar': '''key %s: 3 hearts for double damage for 10 seconds / клавиша %s: 3 сердца за двойной урон на 10 секунд / клавіша %s: 3 серця за подвійну шкоду на 10 секунд
| the less health, the faster you run, up to +60% / чем меньше здоровья, тем быстрее бег, до +60% / що менше здоров’я, то швидший біг, до +60%
| key %s: blocks break at once, half a heart each / клавиша %s: блоки ломаются мгновенно, по полсердца за каждый / клавіша %s: блоки ламаються миттєво, по пів серця за кожен''',
'sugilite': '''+1% damage for every level of experience, up to +30% / +1% урона за каждый уровень опыта, до +30% / +1% шкоди за кожен рівень досвіду, до +30%
| a deadly blow takes 10 levels instead of your life / смертельный удар забирает 10 уровней вместо жизни / смертельний удар забирає 10 рівнів замість життя
| ores repair your armor by 6 / руда чинит твою броню на 6 / руда лагодить твою броню на 6''',
'iolite': '''key %s: throws the weapon, and it comes back / клавиша %s: бросает оружие, и оно возвращается / клавіша %s: кидає зброю, і вона повертається
| Shift+%s: takes off from the ground on elytra / Shift+%s: взлетает на элитрах с места / Shift+%s: злітає на елітрах з місця
| key %s leaves a mark, the next press brings you back to it / клавиша %s ставит метку, следующее нажатие возвращает к ней / клавіша %s ставить мітку, наступне натискання повертає до неї''',
'benitoite': '''key %s: trades places with the one you look at / клавиша %s: меняет тебя местами с тем, на кого смотришь / клавіша %s: міняє тебе місцями з тим, на кого дивишся
| carries you away from an arrow, every 10 seconds / уносит тебя из-под стрелы, раз в 10 секунд / відносить тебе з-під стріли, раз на 10 секунд
| key %s: takes the block hidden behind the one you look at / клавиша %s: берёт блок за тем, на который смотришь / клавіша %s: бере блок за тим, на який дивишся''',
'void_quartz': '''key %s: pulls a distant enemy to you / клавиша %s: притягивает дальнего врага / клавіша %s: притягує далекого ворога
| brings you back from the void onto solid ground, once a minute / из бездны возвращает на твёрдый блок, раз в минуту / з безодні повертає на твердий блок, раз на хвилину
| the loot goes into your ender chest / добыча уходит в твой эндер-сундук / здобич іде у твою ендер-скриню''',
'alexandrite': '''by day +30% damage, at night returns 15% of the damage as health / днём +30% урона, ночью возвращает здоровьем 15% урона / вдень +30% шкоди, вночі повертає здоров’ям 15% шкоди
| by day +20% speed, at night -25% damage taken / днём +20% скорости, ночью -25% урона по тебе / вдень +20% швидкості, вночі -25% шкоди по тобі
| by day mines 50% faster, at night +2 Fortune / днём копает на 50% быстрее, ночью +2 к Удаче / вдень копає на 50% швидше, вночі +2 до Удачі''',
'tektite': '''every 20th hit calls down a small meteorite: 5 hearts to enemies within 3 blocks / каждый 20-й удар роняет малый метеорит: 5 сердец врагам в 3 блоках / кожен 20-й удар скидає малий метеорит: 5 сердець ворогам у 3 блоках
| high and gentle jumps / высокие и плавные прыжки / високі й плавні стрибки
| twice as much acheronite from meteor crystals / вдвое больше ахеронита из метеоритных кристаллов / удвічі більше ахероніту з метеоритних кристалів''',
'moissanite': '''the enemy turns on its own kind for 5 seconds, every 8 seconds / враг на 5 секунд нападает на своих, раз в 8 секунд / ворог на 5 секунд нападає на своїх, раз на 8 секунд
| savages do not attack first / дикари не нападают первыми / дикуни не нападають першими
| Shift shows the nearest meteorite within 1000 blocks / Shift показывает ближайший метеорит в 1000 блоках / Shift показує найближчий метеорит у 1000 блоках''',
}.items()}
