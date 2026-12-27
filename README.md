# 📖 Libri

[![en](https://img.shields.io/badge/lang-English-blue.svg)](#english) [![ru](https://img.shields.io/badge/lang-Русский-green.svg)](#русский)

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1_--_26.3-2E8B57?style=for-the-badge&logo=minecraft&logoColor=white)
![Mod Loader](https://img.shields.io/badge/Fabric-0.16.0+-D32F2F?style=for-the-badge)
![API](https://img.shields.io/badge/Fabric_API-Required-1976D2?style=for-the-badge)
![License](https://img.shields.io/badge/License-MIT-FBC02D?style=for-the-badge)

---

<a name="english"></a>
## 🇬🇧 English

> **Libri** is a lightweight enchantment overhaul for Minecraft that introduces unique enchantments, custom enchanted books, quality-of-life improvements, and deep customization—all while maintaining balanced progression.

### ✨ Features

- **📕 Custom Libri Enchanted Books:** All Libri enchantments feature their own distinctive book textures, glowing gold tooltip titles, and full compatibility with **JEI**, **REI**, and **EMI**.
- **🪄 Balanced Disenchantment:** Place an enchanted item and a regular book into a **Grindstone** to safely extract enchantments into an enchanted book.
- **🛠️ Anvil & Level Control:** Completely remove or adjust the vanilla anvil level cap ("Too Expensive!").
- **⚙️ Deep Customization & Per-World Configs:** Choose between vanilla caps or extended maximum enchantment levels (from `1` up to `255`) independently for vanilla and mod enchantments, and save separate settings per world (`serverconfig/libri.json`).
- **🖥️ Universal Compatibility:** Fully friendly for both singleplayer worlds and multiplayer servers.
- **🎨 In-Game Config:** Seamlessly integrated with ModMenu and Cloth Config for real-time adjustments.

### 🔮 Enchantments (21 Unique Enchantments)

#### 🛡️ Durability & Maintenance
| Enchantment | Max Level | Effect |
| :--- | :---: | :--- |
| **Eternity** | `I` | The item becomes indestructible and will never lose durability (Treasure). |
| **Phoenix** | `I` | Steadily and passively repairs the item's durability over time (1 durability every 2 seconds). |
| **Soulbound** | `I` | Prevents the item from dropping on death; keeps it safely in your inventory instead. |

#### ⛏️ Mining & Utility
| Enchantment | Max Level | Effect |
| :--- | :---: | :--- |
| **Crusher** | `I` | Mined blocks break in a 3x3 area with per-tool filtering (sneak to break 1 block). |
| **Lumberjack** | `I` | Chops down entire connected tree trunks when leaves are present (sneak to break 1 block). |
| **Telekinesis** | `I` | Mined blocks and drops go directly into your inventory. |
| **Smelting Touch** | `I` | Automatically smelts mined ores only (e.g., Iron Ore drops Iron Ingot; does not smelt stone/wood). |
| **Kiln Touch** | `I` | Automatically smelts everything smeltable except ores (e.g., Cobblestone → Stone, Sand → Glass, Logs → Charcoal). |
| **Smelting Speed** | `V` | Speeds up furnace smelting time per level. |
| **Fuel Efficiency** | `V` | Increases fuel burn time per level. |
| **Sifting** | `I` | Automatically destroys junk blocks like cobblestone and diorite while mining. |
| **Resonance** | `I` | Vein mines identical ores in a chain reaction and perfectly stacks the drops. |
| **Hush** | `I` | Makes block breaking completely silent and hides footsteps from sculk sensors. |

#### ⚔️ Combat & Hunting
| Enchantment | Max Level | Effect |
| :--- | :---: | :--- |
| **Sacrifice** | `II` | Converts mob drops directly into extra XP (+50% at level II, +50% per *Looting* level). |
| **Swift Strike** | `II` | Increases your weapon's attack speed. |
| **Trophy** | `I` | Increases the chance of dropping mob and player heads and rarely drops spawn eggs. |
| **Paralysis** | `I` | Immobilizes targets hit by arrows shot from a bow/crossbow and prevents paralyzed attackers from dealing damage. |
| **Wisdom** | `III` | Multiplies experience gained from mining ores and killing mobs (`×2`–`×4`) while keeping all item drops. |

#### 🛡️ Armor & Mobility
| Enchantment | Max Level | Effect |
| :--- | :---: | :--- |
| **Snow Walker** | `I` | Allows walking on powder snow without sinking while wearing any boots. |
| **Night Vision** | `I` | Grants permanent Night Vision while wearing the enchanted helmet. |
| **Lava Walker** | `II` | Turns lava beneath your feet into temporary Cooled Obsidian and grants immunity to magma/campfire stepping damage. |

### 📦 Requirements & Dependencies

To run **Libri**, ensure you have the following installed:

* **Minecraft:** `26.3` for the current version; `1.20.1 – 26.2` are covered by the older `1.7.7` builds
* **Mod Loader:** [Fabric Loader](https://fabricmc.net/) `>= 0.16.0` (`>= 0.20.1` for `26.3`)
* **Dependencies:**
  * [Fabric API](https://modrinth.com/mod/fabric-api)
  * [Cloth Config API](https://modrinth.com/mod/cloth-config) (matching your Minecraft version)
* **Optional (Recommended):**
  * [ModMenu](https://modrinth.com/mod/modmenu) *(for accessing the in-game configuration screen)*
  * [JEI](https://modrinth.com/mod/jei) / [REI](https://modrinth.com/mod/rei) / [EMI](https://modrinth.com/mod/emi) *(for recipe & enchanted book lookup)*

---

<a name="русский"></a>
## 🇷🇺 Русский

> **Libri** — это лёгкий мод на переработку системы зачарований для Minecraft, который добавляет уникальные эффекты, уникальные книги зачарований, улучшения качества жизни (QoL) и глубокую настройку, сохраняя при этом игровой баланс.

### ✨ Особенности

- **📕 Уникальные книги зачарований Libri:** Все чары мода имеют собственные текстуры книг, золотое свечение названий и полную поддержку **JEI**, **REI** и **EMI**.
- **🪄 Сбалансированное снятие чар:** Положите зачарованный предмет и обычную книгу в **точило (Grindstone)**, чтобы безопасно перенести зачарования в книгу.
- **🛠️ Контроль наковальни:** Полное отключение или настройка стандартного лимита уровней наковальни («Слишком дорого!»).
- **⚙️ Глубокая настройка и по-мировые конфиги:** Возможность раздельно выбирать ванильные лимиты или кастомные уровни (`1–255`) для ванильных и модовых чар, а также сохранять отдельные настройки для каждого мира (`serverconfig/libri.json`).
- **🎨 Внутриигровое меню:** Полная интеграция с ModMenu и Cloth Config для удобного изменения настроек прямо в игре.

### 🔮 Зачарования (21 уникальное зачарование)

#### 🛡️ Прочность и обслуживание
| Зачарование | Макс. уровень | Эффект |
| :--- | :---: | :--- |
| **Eternity (Вечность)** | `I` | Предмет становится неразрушимым и больше никогда не теряет прочность (Сокровище). |
| **Phoenix (Феникс)** | `I` | Постепенно и пассивно восстанавливает прочность предмета со временем (1 ед. каждые 2 секунды). |
| **Soulbound (Завещание)** | `I` | Предмет не выпадает при смерти, а гарантированно сохраняется в инвентаре. |

#### ⛏️ Добыча и утилиты
| Зачарование | Макс. уровень | Эффект |
| :--- | :---: | :--- |
| **Crusher (Крушитель)** | `I` | Ломает породу в области 3x3 с фильтрацией по инструменту (Shift — 1 блок). |
| **Lumberjack (Лесоруб)** | `I` | Срубает дерево целиком при наличии листвы (Shift — 1 блок). |
| **Telekinesis (Телекинез)** | `I` | Добытые блоки и лут попадают сразу к вам в инвентарь. |
| **Smelting Touch (Автоплавка)** | `I` | Автоматически переплавляет **только добытую руду** (булыжник, песок и прочее не плавит). |
| **Kiln Touch (Обжиг)** | `I` | Автоматически переплавляет **всё добытое, кроме руды** (булыжник → камень, песок → стекло, брёвна → уголь и т.д.). |
| **Smelting Speed (Скорость переплавки)** | `V` | Ускоряет процесс переплавки в печи с каждым уровнем. |
| **Fuel Efficiency (Эффективность топлива)** | `V` | Увеличивает время горения топлива с каждым уровнем. |
| **Sifting (Просеивание)** | `I` | Автоматически удаляет мусорные блоки (булыжник, диорит и др.) при копании. |
| **Resonance (Резонанс)** | `I` | Ломает цепочку из одинаковых руд за один удар и собирает лут в один стак. |
| **Hush (Тишина)** | `I` | Ломание блоков становится полностью бесшумным, а скалк-сенсоры больше не чувствуют ваши шаги. |

#### ⚔️ Бой и охота
| Зачарование | Макс. уровень | Эффект |
| :--- | :---: | :--- |
| **Sacrifice (Жертвоприношение)** | `II` | Превращает лут из мобов напрямую в дополнительный опыт (+50% на уровне II, +50% за каждый уровень *Добычи / Looting*). |
| **Swift Strike (Быстрый удар)** | `II` | Увеличивает скорость атаки вашим оружием. |
| **Trophy (Трофей)** | `I` | Повышает шанс выбить голову моба или игрока и с небольшим шансом выбивает яйцо призыва. |
| **Paralysis (Паралич)** | `I` | Обездвиживает цель при попадании стрелой и не даёт парализованным атаковать. |
| **Wisdom (Мудрость)** | `III` | Умножает опыт, получаемый за добычу руд и убийство мобов (`×2`–`×4`), не уничтожая дроп предметов. |

#### 🛡️ Броня и передвижение
| Зачарование | Макс. уровень | Эффект |
| :--- | :---: | :--- |
| **Snow Walker (Снегоступ)** | `I` | Позволяет ходить по рыхлому снегу не проваливаясь в любых ботинках. |
| **Night Vision (Ночное зрение)** | `I` | Даёт постоянное ночное зрение, пока надет зачарованный шлем. |
| **Lava Walker (Лавоход)** | `II` | Замораживает лаву под ногами во временный остывший обсидиан и защищает от ожогов при ходьбе по магме. |

### 📦 Требования и зависимости

Для работы мода **Libri** убедитесь, что у вас установлено следующее:

* **Minecraft:** `26.3` для текущей версии; для `1.20.1 – 26.2` есть старые сборки `1.7.7`
* **Загрузчик модов:** [Fabric Loader](https://fabricmc.net/) `>= 0.16.0` (`>= 0.20.1` для `26.3`)
* **Зависимости:**
  * [Fabric API](https://modrinth.com/mod/fabric-api)
  * [Cloth Config API](https://modrinth.com/mod/cloth-config) (под вашу версию Minecraft)
* **Опционально (Рекомендуется):**
  * [ModMenu](https://modrinth.com/mod/modmenu) *(для доступа к экрану конфигурации внутри игры)*
  * [JEI](https://modrinth.com/mod/jei) / [REI](https://modrinth.com/mod/rei) / [EMI](https://modrinth.com/mod/emi) *(для поиска рецептов и просмотра зачарованных книг)*

---

## 📄 License / Лицензия

This project is licensed under the **MIT License** — feel free to use it in your modpacks!  
Проект распространяется под лицензией **MIT** — вы можете свободно использовать его в своих сборках модов!
