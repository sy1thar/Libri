# 📖 Libri

[![en](https://img.shields.io/badge/lang-English-blue.svg)](#english) [![ru](https://img.shields.io/badge/lang-Русский-green.svg)](#русский)

![Minecraft](https://img.shields.io/badge/Minecraft-26.3-2E8B57?style=for-the-badge&logo=minecraft&logoColor=white)
![Mod Loader](https://img.shields.io/badge/Fabric-0.20.1+-D32F2F?style=for-the-badge)
![API](https://img.shields.io/badge/Fabric_API-Required-1976D2?style=for-the-badge)
![License](https://img.shields.io/badge/License-MIT-FBC02D?style=for-the-badge)

---

<a name="english"></a>
## 🇬🇧 English

> **Libri** is a magic mod for Minecraft: enchanted books brewed at an alchemy table, runes that raise them without a limit, artifacts, and a meteorite whose infection turns the living into savages.

### ✨ Features

- **📕 Custom Libri Enchanted Books:** All Libri enchantments feature their own distinctive book textures, glowing gold tooltip titles, and every alchemy recipe is shown in **JEI**, **REI** and **Reliable Recipe Viewer**.
- **🪄 Balanced Disenchantment:** Place an enchanted item and a regular book into a **Grindstone** to safely extract enchantments into an enchanted book.
- **🛠️ Anvil & Level Control:** Completely remove or adjust the vanilla anvil level cap ("Too Expensive!").
- **☄️ The Meteorite:** One meteorite lies 1,700–3,500 blocks from the centre of every world. Its infection turns the living into savages that hunt in groups.
- **⬆️ Unlimited Levels:** The Rune Altar raises the level of a book for acheronite and experience, for as long as you can pay (the game stores up to `255`).
- **⚙️ Per-World Configs:** Save separate settings per world (`serverconfig/libri.json`).
- **🖥️ Universal Compatibility:** Fully friendly for both singleplayer worlds and multiplayer servers.
- **🎨 In-Game Config:** Seamlessly integrated with ModMenu and Cloth Config for real-time adjustments.

### 🔮 Enchantments (21 Unique Enchantments)

Every book is made at level `I`. Enchantments marked **`I` and up** are then raised at the Rune Altar to any level you want: 3, 10, 100. The others do the same thing at every level, so they stay at `I`.

#### 🛡️ Durability & Maintenance
| Enchantment | Level | Effect |
| :--- | :---: | :--- |
| **Eternity** | `I` | The item becomes indestructible and will never lose durability (Treasure). |
| **Phoenix** | `I` | Steadily and passively repairs the item's durability over time (1 durability every 2 seconds). |
| **Soulbound** | `I` | Prevents the item from dropping on death; keeps it safely in your inventory instead. |

#### ⛏️ Mining & Utility
| Enchantment | Level | Effect |
| :--- | :---: | :--- |
| **Crusher** | `I` | Mined blocks break in a 3x3 area with per-tool filtering (sneak to break 1 block). |
| **Lumberjack** | `I` | Chops down entire connected tree trunks when leaves are present (sneak to break 1 block). |
| **Telekinesis** | `I` | Mined blocks and drops go directly into your inventory. |
| **Smelting Touch** | `I` | Automatically smelts mined ores only (e.g., Iron Ore drops Iron Ingot; does not smelt stone/wood). |
| **Kiln Touch** | `I` | Automatically smelts everything smeltable except ores (e.g., Cobblestone → Stone, Sand → Glass, Logs → Charcoal). |
| **Smelting Speed** | `I` and up | Speeds up furnace smelting time per level. |
| **Fuel Efficiency** | `I` and up | Increases fuel burn time per level. |
| **Sifting** | `I` | Automatically destroys junk blocks like cobblestone and diorite while mining. |
| **Resonance** | `I` | Vein mines identical ores in a chain reaction and perfectly stacks the drops. |
| **Hush** | `I` | Makes block breaking completely silent and hides footsteps from sculk sensors. |

#### ⚔️ Combat & Hunting
| Enchantment | Level | Effect |
| :--- | :---: | :--- |
| **Sacrifice** | `I` and up | Converts mob drops directly into extra XP (+50% per level above I, +50% per *Looting* level). |
| **Swift Strike** | `I` and up | Increases your weapon's attack speed. |
| **Trophy** | `I` | Increases the chance of dropping mob and player heads and rarely drops spawn eggs. |
| **Paralysis** | `I` | Immobilizes targets hit by arrows shot from a bow/crossbow and prevents paralyzed attackers from dealing damage. |
| **Wisdom** | `I` and up | Multiplies experience gained from mining ores and killing mobs (`×2` at level I, one more per level) while keeping all item drops. |

#### 🛡️ Armor & Mobility
| Enchantment | Level | Effect |
| :--- | :---: | :--- |
| **Snow Walker** | `I` | Allows walking on powder snow without sinking while wearing any boots. |
| **Night Vision** | `I` | Grants permanent Night Vision while wearing the enchanted helmet. |
| **Lava Walker** | `I` and up | Turns lava beneath your feet into temporary Cooled Obsidian and grants immunity to magma/campfire stepping damage. |

### 💍 Artifacts, Belts and Workstations

Artifacts are worn in a panel next to the inventory (ring, necklace, pendant, bracelet, charm). Any structure chest, including chests of other mods, has a 5% chance to hold one.

| Artifact | Effect |
| :--- | :--- |
| **Angel Ring** | When worn: flight and no fall damage. |
| **Salamander Ring** | Fire deals no damage, lava burns half as much. |
| **Tide Ring** | Breathe underwater and swim fast. |
| **Blood Ring** | 10% of melee damage dealt returns as health. |
| **Dragon Necklace** | +15% damage, dragon breath does no harm. |
| **Wolf Pack Necklace** | +10% speed. Your wolves nearby hit 30% harder. |
| **Phoenix Pendant** | Once every 10 minutes saves you from death, leaving 4 hearts and fire resistance. |
| **Moon Pendant** | Grants Night Vision and Speed I at night. |
| **Guiding Star Pendant** | Pulls items and experience from 6 blocks away. Sneak to pause. |
| **Titan Bracelet** | +4 hearts, half the knockback. |
| **Thunder Bracelet** | Every fifth hit strikes the target with lightning. Lightning does not harm you. |
| **Miner Bracelet** | Blocks break 25% faster. |
| **Lucky Clover** | Luck I, 20% chance of double loot from mobs. |
| **Eye of the Abyss** | Sneak to see mobs within 16 blocks outlined. Immune to Darkness. |
| **Alchemist's Hourglass** | Helpful potions last 50% longer. |

Belts are not artifacts: they have a slot of their own and only open universal artifact slots. Each one is crafted from the previous one.

| Belt | Effect |
| :--- | :--- |
| **Wanderer Belt** | +5 artifact slots. |
| **Guard Belt** | +10 artifact slots. |
| **Keeper Belt** | +15 artifact slots. |

Crafting the workstations (three rows, top to bottom):

| Block | Recipe |
| :--- | :--- |
| **Alchemy Table** | amethyst shard, book, amethyst shard / gold ingot, planks, gold ingot / planks, empty, planks |
| **Forge** | stone bricks, anvil, stone bricks / stone bricks, blast furnace, stone bricks / three stone bricks |
| **Rune Altar** | acheronite, book, acheronite / diamond, obsidian, diamond / three obsidian |

- **Forge:** combines items like an anvil (without wearing out), removes enchantments like a grindstone, and has a tab prepared for future gems.
- **Alchemy Table:** the only source of enchantments. A book, four ingredients and experience levels make a level I book; there is a recipe for each of the 21 Libri and 43 vanilla enchantments.
- **Rune Altar:** raises an enchanted book by one level. Put in a book with a single enchantment and acheronite, and pay with experience. Enchantments that have only level I cannot be raised. The anvil and the forge keep high levels but no longer raise them.
- **No other sources:** the enchanting table is removed, and chests, fishing, bartering, mobs and villagers no longer give enchantments. Villagers still sell the gear itself.

| Rune Altar step | Acheronite | Levels |
| :--- | :---: | :---: |
| I → II | 2 | 2 |
| II → III | 5 | 6 |
| III → IV | 9 | 10 |
| IV → V | 14 | 14 |
| V → VI | 20 | 20 |
| IX → X | 54 | 50 |
| far beyond X | 64 | 100 |

### ☄️ Infected Savages

Clubbers, swordsmen, shieldbearers and runts appear in groups of at least 7. The closer the meteorite, the larger the groups (20–24 beside it) and the more often they come. Far away they appear only at night, within 1,000 blocks of the meteorite at any time. A shield stops most of the damage from the front, so go around it. Savages drop **acheronite**, and meteor crystals contain it too. `/locate structure libri:meteorite` shows the way.

The creative tab has a spawn egg for each of the four savages.

### 📦 Requirements & Dependencies

Download: [latest release](https://github.com/sy1thar/Libri/releases/latest). Put the `.jar` into the `mods` folder.

To run **Libri**, ensure you have the following installed:

* **Minecraft:** `26.3`
* **Mod Loader:** [Fabric Loader](https://fabricmc.net/) `>= 0.20.1`
* **Java:** `25` or newer
* **Dependencies:**
  * [Fabric API](https://modrinth.com/mod/fabric-api)
  * [Cloth Config API](https://modrinth.com/mod/cloth-config) (matching your Minecraft version)
* **Optional (Recommended):**
  * [ModMenu](https://modrinth.com/mod/modmenu) *(for accessing the in-game configuration screen)*
  * [JEI](https://modrinth.com/mod/jei) / [REI](https://modrinth.com/mod/rei) / [RRV](https://modrinth.com/mod/rrv) *(for recipe & enchanted book lookup)*

---

<a name="русский"></a>
## 🇷🇺 Русский

> **Libri** — это магический мод для Minecraft: книги чар, которые создаются в алхимическом столе, руны, поднимающие их уровень без предела, артефакты и метеорит, чья зараза превращает живых в дикарей.

### ✨ Особенности

- **📕 Уникальные книги зачарований Libri:** Все чары мода имеют собственные текстуры книг, золотое свечение названий и все рецепты алхимического стола видны в **JEI**, **REI** и **Reliable Recipe Viewer**.
- **🪄 Сбалансированное снятие чар:** Положите зачарованный предмет и обычную книгу в **точило (Grindstone)**, чтобы безопасно перенести зачарования в книгу.
- **🛠️ Контроль наковальни:** Полное отключение или настройка стандартного лимита уровней наковальни («Слишком дорого!»).
- **☄️ Метеорит:** в каждом мире на расстоянии 1700–3500 блоков от центра лежит один метеорит. Его зараза превращает живых в дикарей, которые охотятся группами.
- **⬆️ Уровни без предела:** рунный алтарь поднимает уровень книги за ахеронит и опыт, пока хватает ресурсов (игра хранит до `255`).
- **⚙️ Настройки для каждого мира:** отдельные настройки сохраняются в `serverconfig/libri.json`.
- **🖥️ Универсальность:** работает и в одиночной игре, и на серверах.
- **🎨 Внутриигровое меню:** Полная интеграция с ModMenu и Cloth Config для удобного изменения настроек прямо в игре.

### 🔮 Зачарования (21 уникальное зачарование)

Любая книга создаётся с уровнем `I`. Чары с пометкой **от `I`** вы сами поднимаете на рунном алтаре до любого уровня: хоть 3, хоть 10, хоть 100. Остальные на любом уровне действуют одинаково, поэтому у них всегда `I`.

#### 🛡️ Прочность и обслуживание
| Зачарование | Уровень | Эффект |
| :--- | :---: | :--- |
| **Eternity (Вечность)** | `I` | Предмет становится неразрушимым и больше никогда не теряет прочность (Сокровище). |
| **Phoenix (Феникс)** | `I` | Постепенно и пассивно восстанавливает прочность предмета со временем (1 ед. каждые 2 секунды). |
| **Soulbound (Завещание)** | `I` | Предмет не выпадает при смерти, а гарантированно сохраняется в инвентаре. |

#### ⛏️ Добыча и утилиты
| Зачарование | Уровень | Эффект |
| :--- | :---: | :--- |
| **Crusher (Крушитель)** | `I` | Ломает породу в области 3x3 с фильтрацией по инструменту (Shift — 1 блок). |
| **Lumberjack (Лесоруб)** | `I` | Срубает дерево целиком при наличии листвы (Shift — 1 блок). |
| **Telekinesis (Телекинез)** | `I` | Добытые блоки и лут попадают сразу к вам в инвентарь. |
| **Smelting Touch (Автоплавка)** | `I` | Автоматически переплавляет **только добытую руду** (булыжник, песок и прочее не плавит). |
| **Kiln Touch (Обжиг)** | `I` | Автоматически переплавляет **всё добытое, кроме руды** (булыжник → камень, песок → стекло, брёвна → уголь и т.д.). |
| **Smelting Speed (Скорость переплавки)** | от `I` | Ускоряет процесс переплавки в печи с каждым уровнем. |
| **Fuel Efficiency (Эффективность топлива)** | от `I` | Увеличивает время горения топлива с каждым уровнем. |
| **Sifting (Просеивание)** | `I` | Автоматически удаляет мусорные блоки (булыжник, диорит и др.) при копании. |
| **Resonance (Резонанс)** | `I` | Ломает цепочку из одинаковых руд за один удар и собирает лут в один стак. |
| **Hush (Тишина)** | `I` | Ломание блоков становится полностью бесшумным, а скалк-сенсоры больше не чувствуют ваши шаги. |

#### ⚔️ Бой и охота
| Зачарование | Уровень | Эффект |
| :--- | :---: | :--- |
| **Sacrifice (Жертвоприношение)** | от `I` | Превращает лут из мобов напрямую в дополнительный опыт (+50% за каждый уровень выше I, +50% за каждый уровень *Добычи / Looting*). |
| **Swift Strike (Быстрый удар)** | от `I` | Увеличивает скорость атаки вашим оружием. |
| **Trophy (Трофей)** | `I` | Повышает шанс выбить голову моба или игрока и с небольшим шансом выбивает яйцо призыва. |
| **Paralysis (Паралич)** | `I` | Обездвиживает цель при попадании стрелой и не даёт парализованным атаковать. |
| **Wisdom (Мудрость)** | от `I` | Умножает опыт, получаемый за добычу руд и убийство мобов (`×2` на уровне I, ещё +1 за каждый следующий), не уничтожая дроп предметов. |

#### 🛡️ Броня и передвижение
| Зачарование | Уровень | Эффект |
| :--- | :---: | :--- |
| **Snow Walker (Снегоступ)** | `I` | Позволяет ходить по рыхлому снегу не проваливаясь в любых ботинках. |
| **Night Vision (Ночное зрение)** | `I` | Даёт постоянное ночное зрение, пока надет зачарованный шлем. |
| **Lava Walker (Лавоход)** | от `I` | Замораживает лаву под ногами во временный остывший обсидиан и защищает от ожогов при ходьбе по магме. |

### 💍 Артефакты, пояса и рабочие блоки

Артефакты надеваются в панели рядом с инвентарём (кольцо, ожерелье, кулон, браслет, талисман). В любом сундуке структуры, в том числе из других модов, артефакт лежит с шансом 5%.

| Артефакт | Эффект |
| :--- | :--- |
| **Кольцо ангела** | При ношении: полёт и отсутствие урона от падения. |
| **Кольцо саламандры** | Огонь не наносит урона, лава жжёт вдвое слабее. |
| **Кольцо приливов** | Дыхание под водой и быстрое плавание. |
| **Кольцо крови** | 10% урона в ближнем бою возвращается здоровьем. |
| **Ожерелье дракона** | +15% урона, дыхание дракона не вредит. |
| **Ожерелье волчьей стаи** | +10% скорости. Твои волки рядом бьют на 30% сильнее. |
| **Кулон феникса** | Раз в 10 минут спасает от смерти: оставляет 4 сердца и защиту от огня. |
| **Лунный кулон** | Ночью даёт ночное зрение и Скорость I. |
| **Кулон путеводной звезды** | Притягивает предметы и опыт в радиусе 6 блоков. Присядь, чтобы остановить. |
| **Браслет титана** | +4 сердца, отбрасывание вдвое слабее. |
| **Браслет громовержца** | Каждый пятый удар бьёт цель молнией. Тебе молнии не вредят. |
| **Браслет рудокопа** | Блоки ломаются на 25% быстрее. |
| **Клевер удачи** | Удача I, шанс 20% на двойную добычу с мобов. |
| **Око бездны** | Присядь, и мобы в радиусе 16 блоков подсветятся. Эффект «Тьма» не действует. |
| **Песочные часы алхимика** | Полезные зелья действуют на 50% дольше. |

Пояс не артефакт: у него отдельный слот, и он только открывает универсальные слоты под артефакты. Каждый следующий пояс крафтится из предыдущего.

| Пояс | Эффект |
| :--- | :--- |
| **Пояс странника** | +5 мест под артефакты. |
| **Пояс стража** | +10 мест под артефакты. |
| **Пояс хранителя** | +15 мест под артефакты. |

Крафт рабочих блоков (три ряда сверху вниз):

| Блок | Рецепт |
| :--- | :--- |
| **Алхимический стол** | осколок аметиста, книга, осколок аметиста / золотой слиток, доски, золотой слиток / доски, пусто, доски |
| **Кузня** | каменные кирпичи, наковальня, каменные кирпичи / каменные кирпичи, плавильная печь, каменные кирпичи / три каменных кирпича |
| **Рунный алтарь** | ахеронит, книга, ахеронит / алмаз, обсидиан, алмаз / три обсидиана |

- **Кузня:** объединяет предметы как наковальня (но не изнашивается), снимает чары как точило; вкладка самоцветов подготовлена на будущее.
- **Алхимический стол:** единственный источник зачарований. Книга, четыре ингредиента и уровни опыта дают книгу I уровня; рецепт есть у каждого из 21 зачарования Libri и 43 ванильных.
- **Рунный алтарь:** поднимает уровень зачарованной книги на один. Нужны книга с одним зачарованием, ахеронит и опыт. Чары, у которых есть только I уровень, не повышаются. Наковальня и кузня сохраняют высокие уровни, но сами их больше не поднимают.
- **Других источников нет:** стол зачарований убран, а сундуки, рыбалка, обмен с пиглинами, мобы и жители больше не дают чар. Само снаряжение жители продают.

| Шаг на алтаре | Ахеронит | Уровни опыта |
| :--- | :---: | :---: |
| I → II | 2 | 2 |
| II → III | 5 | 6 |
| III → IV | 9 | 10 |
| IV → V | 14 | 14 |
| V → VI | 20 | 20 |
| IX → X | 54 | 50 |
| далеко за X | 64 | 100 |

### ☄️ Заражённые дикари

Дубинщики, мечники, щитоносцы и мелкие появляются группами не меньше 7. Чем ближе метеорит, тем больше группы (рядом с ним 20–24) и тем чаще они приходят. Вдали они появляются только ночью, ближе 1000 блоков от метеорита в любое время. Щит гасит большую часть урона спереди, поэтому щитоносца лучше обходить. Из дикарей выпадает **ахеронит**, он же есть в метеоритных кристаллах. Дорогу покажет `/locate structure libri:meteorite`.

Во вкладке мода в творческом режиме есть яйцо призыва для каждого из четырёх дикарей.

### 📦 Требования и зависимости

Скачать: [последний релиз](https://github.com/sy1thar/Libri/releases/latest). Положите `.jar` в папку `mods`.

Для работы мода **Libri** убедитесь, что у вас установлено следующее:

* **Minecraft:** `26.3`
* **Загрузчик модов:** [Fabric Loader](https://fabricmc.net/) `>= 0.20.1`
* **Java:** `25` или новее
* **Зависимости:**
  * [Fabric API](https://modrinth.com/mod/fabric-api)
  * [Cloth Config API](https://modrinth.com/mod/cloth-config) (под вашу версию Minecraft)
* **Опционально (Рекомендуется):**
  * [ModMenu](https://modrinth.com/mod/modmenu) *(для доступа к экрану конфигурации внутри игры)*
  * [JEI](https://modrinth.com/mod/jei) / [REI](https://modrinth.com/mod/rei) / [RRV](https://modrinth.com/mod/rrv) *(для поиска рецептов и просмотра зачарованных книг)*

---

## 📄 License / Лицензия

This project is licensed under the **MIT License** — feel free to use it in your modpacks!  
Проект распространяется под лицензией **MIT** — вы можете свободно использовать его в своих сборках модов!
