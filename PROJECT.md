# Libri — паспорт проекта (для контекста ИИ)

Магический мод (Fabric).
**Актуальная версия (`main`):** `1.17.2+26.3` | **MC:** `26.3` | **Java:** `25` | **Fabric Loader:** `≥0.20.1` | **Fabric API:** `0.166.0+26.3` | **Cloth Config:** `26.3.159` | **ModMenu:** `21.0.0` (опционально).
**MOD_ID:** `libri`. Серверно-клиентский мод (тултипы и локализация в `LibriClient`, экран наковальни `AnvilScreenMixin`, окна и модели в `client/`).
**Ветки:** только `main` (`26.3`), вся разработка идёт в ней. Код старых портов `1.7.7` для `1.20.1`–`26.2` лежит в тегах `v1.7.7+<mc>`, готовых файлов для них больше нет. Последняя сборка всегда одна, в `releases/` (папка не в git).
**Последний релиз на GitHub:** `v1.17.2` (файл `libri-1.17.2+26.3.jar`).

---

## Структура (`com.libri`)

- **`LibriMod`**: Точка входа `ModInitializer`. Регистрация `PARALYSIS_EFFECT_HOLDER` (`libri:paralysis`), блока `COOLED_OBSIDIAN`, инициализация конфига, событий, таблиц лута и креативной вкладки.
  - Обработчик `ServerLivingEntityEvents.ALLOW_DAMAGE`: парализованная сущность не может наносить урон; стрела игрока с `Paralysis` на луке/арбалете (`mainHand`/`offHand`) накладывает паралич на 600 тиков (30 сек). Лог инициализации: `"Libri mod initialized with 21 enchantments"`.
- **`block/CooledObsidianBlock`**: Временный блок Лавохода, тает обратно в лаву.
- **`block/WorkstationBlock`**: Поворотный рабочий блок (кузня, алхимический стол, рунный алтарь). Модель выше блока, поэтому сверху ничего не поставить (`BlockItemMixin`).
- **`client/LibriClient`**: Клиентская точка входа (`ItemTooltipCallback.EVENT`):
  - Выводит `.desc`-описания для зачарований `libri` как на обычных/экипированных предметах (`stack.getEnchantments()`), так и на зачарованных книгах (`DataComponents.STORED_ENCHANTMENTS`).
  - Локализованный предпросмотр урона для `Sharpness` (`tooltip.libri.sharpness_damage`).
- **`client/ModMenuIntegration`**, **`config/ModConfigScreen`**: Экран Cloth Config через ModMenu (настроек уровней нет: предел чар снят, уровни поднимает рунный алтарь).
- **`config/ModConfig`**: GSON-конфигурация (`config/libri.json`, для мира `serverconfig/libri.json` в его папке): `removeAnvilCap` (`true`), `resonanceMaxBlocks` (`16`), `starFall` (`true`), `siftingJunkBlocks`, настройки `Trophy`.
- **`config/FurnaceEnchantmentData`**: Duck-интерфейс для `AbstractFurnaceBlockEntity` (`smeltingSpeed`, `fuelEfficiency`, `baseCookTimeTotal`).
- **`enchantment/ModEnchantments`**, **`ModEnchantmentHelper`**, **`ParalysisEffect`**: 21 зачарование + статус-эффект паралича.
- **`event/ModEventHandlers`**:
  - `Swift Strike` (тиковый модификатор скорости атаки с кэшем и очисткой на disconnect/respawn);
  - `Phoenix` (пассивный ремонт всех слотов инвентаря);
  - `Soulbound` (`COPY_FROM` при возрождении);
  - `Resonance` (цепочечная добыча руд через BFS с проверкой тега `ores`, сбором в `TelepathyHelper.RESONANCE_DROPS`).
- **`event/ModLootTables`**: Артефакты в сундуках. Книг в луте нет.
- **`recipe/`**: Тип рецепта `libri:alchemy` (книга + 4 ингредиента). Файлы `data/libri/recipe/alchemy/*.json` создаёт `design-preview/recipes.py`, он же рисует картинки: править рецепты в нём.
- **`viewer/`**: рецепты алхимического стола в JEI (`JeiIntegration`), REI (`ReiIntegration`, `ReiClientIntegration`, `AlchemyDisplay`) и RRV (`RrvIntegration`). Общий вид в `AlchemyRecipeLayout`, фон `textures/gui/alchemy_recipe.png` вырезан из окна стола. Моды необязательные (`compileOnly`), классы грузятся только через точки входа. Рецепты попадают на клиент через `RecipeSynchronization`. Версии EMI для 26.3 нет. Проверка: `RecipeViewerClientGameTest` с `-Dlibri.test.part=viewer` и модом в папке `mods`.
- **Источник чар только один, алхимический стол.** Остальные закрыты: `LootEnchantmentMixin` (лут), `EnchantmentHelperMixin` (снаряжение мобов), `VillagerTradeMixin` + `AbstractVillagerMixin` (торговля), `EnchantingTableBlockMixin` (старые столы), рецепт стола отключён через `fabric:load_conditions`.
- **`ModCreativeTab`** + `CreativeTabLookMixin`: Вкладка `libri:main` с собственным фоном, ярлыком и ползунком. Подвкладки слева рисует и фильтрует `client/gui/CreativeSections` (`CreativeSectionsMixin`): новый предмет без своей подвкладки сам попадает к рабочим блокам.
- **`artifact/`**: `ModArtifacts` (15 артефактов и 3 пояса), `ArtifactContainer` (слоты 0–5 типизированные, 6–20 открывает пояс; индексы сохраняются, менять нельзя), `ArtifactEffects` (пассивные эффекты), `ArtifactCombat` (урон, Феникс, молния).
- **`item/`**: `ArtifactItem`, `BeltItem`. **`helper/TelepathyHelper`**: сбор дропа для Телекинеза и Резонанса.
- **`guide/`**, **`client/gui/GuideScreen`**: Книга Libri. Оглавление в `Guide.create()`: раздел, рецепт, достижение, которое открывает страницу. Своего прогресса у книги нет: сервер шлёт список выполненных достижений `libri` (`OpenGuidePayload`). Раздел «Чары» клиент строит из рецептов алхимического стола. Тексты `guide.libri.*` в языковых файлах, рисунки делает `design-preview/guide.py`.
- **`data/libri/advancement/`**: 21 достижение вкладки Libri. `root` выдаёт книгу один раз (`loot_table/gameplay/guide`). `book/gem_*` без окна открывают страницы самоцветов, `book/met_*` и `book/slain_*` тоже без окна, они открывают бестиарий: встреча (взгляд ближе 24 блоков или удар) и победа.
- **`network/`**: пакеты слотов артефактов, вкладок кузни, книги и настроек (`ModNetworking`, `ConfigSyncPayload`).
- **`menu/`**, **`client/gui/`**: Алхимический стол и кузня. Каждая вкладка кузни — отдельное меню: `ForgeCombineMenu` наследует наковальню, `ForgeDisenchantMenu` — точило, `ForgeGemsMenu` открывает гнёзда, вставляет и гранит самоцветы (слоты гнёзд только отражают компонент предмета).
- **`gem/`**: самоцветы. `Gem` (49 камней: редкость, биомы, высоты), `ModGems` (предметы, руды, компонент `libri:sockets`), `Sockets`, `GemVeins` (генерация, раз на чанк), `GemPerks` (обычные камни: оружие, броня, время, состояние игрока `State`), `RarePerks` (редкие и легендарные), `MeteorPerks` (александрит, тектит, муассанит), `GemActives` (силы по клавише: R для предмета в руке, Shift+R для брони), `GemMining` (инструменты, `watch` следит за добычей), `GemSight` (контуры сквозь стены), `GemLightBlock` (свет гелиодора). Двойник пирита и брошенное иолитом оружие временные: метка `libri_gem_temporary`, после сбоя игры удаляются при загрузке. Сила 1 у огранённого камня, 1,5 у безупречного. Одинаковые камни на разной броне не складываются. Текстуры, модели, теги, луты и тексты создаёт `design-preview/gems.py` из `gem_table.py`, список `GEMS.md` создаёт `gem_docs.py`. Клиент: `client/GemClient` (подсказки, клавиша, рывок турмалина, второй прыжок, контуры).
- **`savage/`**, **`client/savage/`**: четыре дикаря одним классом `InfectedSavage` + `SavageKind` (характеристики, тики ударов и звуков). Модели и анимации лежат в `assets/libri/savage/*.json`; их, текстуры, звуки, осколок, яйца и окно алтаря создаёт `mob-preview/export.py`: править там. `SavageGroups` отправляет группы к игрокам, размер и частота зависят от расстояния до ближайших метеоритов: решает самый сильный (`Call`), они не складываются.
- **`meteorite/`**: метеориты трёх размеров (`MeteoriteSize`: кратер, расстояния, сила зова дикарей). `Crater` строит кратер и при генерации мира, и для упавшей звезды. Структуры `libri:meteorite` (великий), `meteorite_ordinary`, `meteorite_shard`. Великий и скопление вокруг него размещает `MeteoritePlace` (через `MeteoritePlaceMixin`), остальные `random_spread`; шаг сетки меньше обещанного расстояния, потому что часть мест выпадает на море. `Meteorites` находит их без генерации земли (в старых землях проверяет, есть ли метеорит на самом деле). `StarFall`: звездопад, хранится в данных мира `libri:stars`, отключается настройкой `starFall`.
- **`menu/RuneAltarMenu`**: три слота (книга, ахеронит, результат), +1 уровень. Цена: `n(n+3)/2` осколков (не больше 64) и `n(n+5)/2.5` уровней опыта (не больше 100).
- Артефакты лежат в любых сундуках структур, включая другие моды (`ModLootTables`, 5%), там же необработанные самоцветы (3%).

---

## Зачарования (21)

У любой книги уровень I: `max_level` в JSON всегда 1, в творческих списках (`CreativeModeTabsMixin`) ванильные книги тоже только I. Рунный алтарь (`RuneAltarMenu.canBeRaised`) поднимает до 255 ванильные чары с несколькими уровнями и чары Libri из тега `libri:raisable`: Мудрость, Лавоход, Быстрый удар, Жертвоприношение, Скорость плавки, Экономия топлива и Феникс. Остальные повысить нельзя.

| Чара | Уровень | Реализация | Допустимые предметы / слоты | Способ получения |
| :--- | :---: | :--- | :--- | :--- |
| **Eternity** | 1 | `ItemStackMixin` (`applyDamage`) | `#minecraft:enchantable/durability` | Алхимический стол |
| **Phoenix** | 1 | `ModEventHandlers` (пассивный тик ремонта) | `#minecraft:enchantable/durability` | Алхимический стол |
| **Telekinesis** | 1 | `BlockDropMixin` + `EntityDropMixin` + `TelepathyHelper` | `#libri:enchantable/telekinesis` | Алхимический стол |
| **Smelting Touch** | 1 | `BlockDropMixin` (переплавка с поддержкой multi-stack) | `#libri:enchantable/smelting_touch` | Алхимический стол |
| **Smelting Speed** | 1 | `FurnaceBlockEntityMixin` | `#libri:enchantable/furnace` | Алхимический стол |
| **Fuel Efficiency** | 1 | `FurnaceBlockEntityMixin` | `#libri:enchantable/furnace` | Алхимический стол |
| **Sacrifice** | 1 | `SacrificeMixin` + `EntityDropMixin` | Оружие (`mainhand`) | Алхимический стол |
| **Swift Strike** | 1 | `ModEventHandlers` | Оружие (`mainhand`) | Алхимический стол |
| **Hush** | 1 | `HushMixin` (сервер: `GameEvent.STEP`, `HIT_GROUND`, `BLOCK_DESTROY`, `levelEvent` 2001) + `HushClientLevelMixin` (звуки самого игрока) | Поножи | Алхимический стол |
| **Soulbound** | 1 | `PlayerDropMixin` + `COPY_FROM` | Любые с прочностью/предметы | Алхимический стол |
| **Sifting** | 1 | `BlockDropMixin` (`siftingJunkBlocks`) | `#libri:enchantable/sifting` | Алхимический стол |
| **Resonance** | 1 | `ModEventHandlers` + `TelepathyHelper` | `#libri:enchantable/resonance` | Алхимический стол |
| **Trophy** | 1 | `LivingEntityDropMixin` (головы и спавн-яйца) | `#libri:enchantable/trophy` | Алхимический стол |
| **Paralysis** | 1 | `LibriMod` + `ParalysisEffect` | Луки и арбалеты | Алхимический стол |
| **Kiln Touch** | 1 | `BlockDropMixin` | Инструменты добычи | Алхимический стол |
| **Crusher** | 1 | `ModEventHandlers` (3x3) | Кирки, лопаты, топоры | Алхимический стол |
| **Lumberjack** | 1 | `ModEventHandlers` | Топоры | Алхимический стол |
| **Wisdom** | 1 | JSON-эффекты `block_experience`, `mob_experience` | Инструменты и оружие | Алхимический стол |
| **Snow Walker** | 1 | `PowderSnowBlockMixin` | Ботинки | Алхимический стол |
| **Night Vision** | 1 | `ModEventHandlers` | Шлемы | Алхимический стол |
| **Lava Walker** | 1 | JSON `replace_disk` + `CooledObsidianBlock` | Ботинки | Алхимический стол |

---

## Миксины

- **Уровни и баланс:** `EnchantmentNameMixin` (уровни выше X пишутся числом), `EnchantmentMixin` (`areCompatible`), `EnchantmentIsAcceptableMixin` (`canEnchant`/`isSupportedItem`), `EnchantmentHelperMixin` (`canStoreEnchantments`), `SharpnessMixin` (`modifyDamage`), `LootingMixin`.
- **Наковальня:** `AnvilScreenHandlerMixin` (`createResult`), `AnvilScreenMixin` (Client, `extractLabels`), `ForgingScreenHandlerAccessor` (`access`, зарегистрирован в `libri.mixins.json`). Оба миксина снимают лимит 40 при `ModConfig.get().removeAnvilCap`. Первый также не даёт складывать равные уровни и сохраняет уровни выше ванильных.
- **Точило:** `GrindstoneSlotMixin` (`GrindstoneMenu$2`, `$3`), `GrindstoneDisenchantMixin`, `GrindstoneTakeMixin` (`GrindstoneMenu$4`), `GrindstoneScreenHandlerAccessor`.
- **Печи:** `FurnaceBlockEntityMixin` (`ValueInput`/`ValueOutput`/`serverTick`), `FurnaceBlockEntityAccessor`, `BlockItemMixin`.
- **Дроп и сущности:** `BlockDropMixin`, `EntityDropMixin`, `LivingEntityDropMixin`, `SacrificeMixin`, `PlayerDropMixin`, `ItemStackMixin`, `HushMixin`, `BlockBehaviourDropMixin`.
- **Источники чар:** `LootEnchantmentMixin`, `VillagerTradeMixin`, `AbstractVillagerMixin`, `EnchantingTableBlockMixin`.
- **Паралич:** `ParalysisLivingEntityMixin` (прыжок), `ParalysisCreeperMixin` (взрыв), `ParalysisEndermanMixin` (телепорт).
- **Артефакты:** `PlayerArtifactMixin` (сохранение и выпадение при смерти), `LivingEntityArtifactMixin` (урон, двойная добыча, эффекты), `PotionContentsMixin` и `ThrownPotionMixin` (Песочные часы алхимика), `MinecraftGlowMixin` (Око бездны), панель слотов: `ContainerScreenArtifactsMixin`, `InventoryScreenArtifactsMixin`, `CreativeScreenArtifactsMixin`, `RecipeBookScreenArtifactsMixin`.
- **Вкладка и вид книг:** `CreativeTabLookMixin`, `CreativeSectionsMixin`, `CreativeModeTabsMixin`, `ItemModelResolverMixin`, `CustomModelDataPropertyMixin`.
- **Метеорит:** `MeteoritePlaceMixin`.
- **Самоцветы:** `LivingEntityGemMixin`, `PlayerGemMixin`, `FallingBlockMixin`, `FlowingFluidMixin`, `VillagerGemMixin`, `MobGemMixin`, `FoodDataGemMixin`, `NaturalSpawnerGemMixin`, `BlockStateGemMixin`, `GameModeGemMixin`, `BlockGemMixin`, `ExperienceOrbGemMixin`, а также `LivingEntityArtifactMixin` и `ItemStackMixin`.

---

## Тесты

`src/gametest`, в обычную сборку не входят:

`gradlew runGameTest runClientGameTest -Pgametest`

- `LibriGameTests`: сервер, чары и остальные механики. `GemGameTests`: самоцветы.
- Клиентские, часть выбирает `-Dlibri.test.part` у самой игры: `LibriClientGameTest` (`screens`, окна; `sounds`, только голоса дикарей), `StarFallClientGameTest` (`stars`, мелкие метеориты и звездопад; `quiet`, лабрадорит и монстры), `GemPlayClientGameTest` (`play`, камни в руках живого игрока), `MeteoriteClientGameTest` (`world`, генерация метеорита, семя мира в `-Dlibri.test.seed`), `RecipeViewerClientGameTest` (`viewer`, нужен JEI, REI или RRV в `mods`).

## Генераторы ресурсов

В git лежат только скрипты, всё, что они создают рядом с собой, исключено в `.gitignore`.

- `design-preview/`: вкладка, окна, значки, книга, самоцветы и рецепты алхимического стола.
- `model-preview/`: модели и текстуры алхимического стола и кузни.
- `mob-preview/`: дикари, их звуки (голоса делает `voices.py` из готовых записей, оружие и падение `sounds.py`), ахеронит, яйца призыва, окно алтаря.

## История версий

- **1.17.2:** мечник говорит голосом рыцаря, голос колдуна оставлен для будущих колдунов.
- **1.17.1:** у каждого дикаря свой голос из готовых записей.
- **1.17.0:** метеориты трёх размеров, скопление вокруг великого, звездопад, александрит, тектит и муассанит.
- **1.16.0:** силы 18 редких и 6 легендарных самоцветов, клавиша самоцвета, подвкладки в творческом меню.
- **1.15.0:** самоцветы: 46 камней и руд, огранка, гнёзда, силы 22 обычных камней.
- **1.14.0:** Книга Libri с бестиарием, вкладка достижений.
- **1.13.1:** чары с одним уровнем на рунном алтаре не повышаются.
- **1.13.0:** все книги только I уровня, рунный алтарь поднимает любую чару.
- **1.12.0:** рецепты алхимического стола в JEI, REI и RRV.
- **До 1.11.1:** алхимический стол, кузня, артефакты и пояса; прочие источники чар закрыты; заражённые дикари, метеорит, ахеронит, рунный алтарь; уровни чар больше не настраиваются в конфиге.

## Исправления в `1.7.14`

Список относится к той версии: книги в сундуках (пункт 1) с тех пор убраны.

1. **Сундуки:** книги Libri снова выпадают (15%) и охватывают весь список чар; раньше пул отдавал пустую книгу. Книги добавляются и в таблицы, заменённые датапаком (в том числе экспериментом `trade_rebalance`).
2. **Вечность:** прочность не тратится и при броске трезубца.
3. **Феникс:** ремонт не сбивает копание блока.
4. **Резонанс:** цепочка останавливается, когда инструмент сломался, руда не пропадает.
5. **Крушитель:** плоскость 3x3 берётся по текущему взгляду, а не по прошлому тику.
6. **Лесоруб:** работает на незерских деревьях.
7. **Тишина:** игрок сам не слышит удары и ломание; действует только с поножей.
8. **Трофей:** выпадают головы игроков (со скином).
9. **Жертвоприношение:** уровень II даёт +50% опыта; учитывается дроп «только от игрока» (стержни ифрита).
10. **Паралич:** останавливает и летающих мобов.
11. **Наковальня:** стопка предметов снова стоит 40 уровней, а не 99999.
12. **Точило:** очищенная книга Libri становится обычной книгой.
13. **Острота:** подсказка учитывает базовый урон игрока.
14. Теги: Тишина и Автоплавка — обычные чары, Завещание — сокровище; остывший обсидиан добывается киркой.
