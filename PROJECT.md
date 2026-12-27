# Libri — паспорт проекта (для контекста ИИ)

Fabric-мод, оверхоул зачарований и механик снаряжения.
**Версия ветки `1.8.x`:** `1.8.8+26.3` (включает `1.7.14` из `main`) | **MC:** `26.3` | **Java:** `25` | **Fabric Loader:** `≥0.20.1` | **Fabric API:** `0.166.0+26.3` | **Cloth Config:** `26.3.159` | **ModMenu:** `21.0.0` (опционально).
**MOD_ID:** `libri`. Серверно-клиентский мод (тултипы и локализация в `LibriClient`, экран наковальни `AnvilScreenMixin`).
**Ветки:** `main` (`26.3`, зачарования) и `1.8.x` (артефакты, стол и кузня). Старые порты `1.7.7` для `1.20.1`–`26.2` лежат в тегах `v1.7.7+<mc>`. Собранные JAR: `releases/` и `releases/legacy/`.

---

## Структура (`com.libri`)

- **`LibriMod`**: Точка входа `ModInitializer`. Регистрация `PARALYSIS_EFFECT_HOLDER` (`libri:paralysis`), блока `COOLED_OBSIDIAN`, инициализация конфига, событий, таблиц лута и креативной вкладки.
  - Обработчик `ServerLivingEntityEvents.ALLOW_DAMAGE`: парализованная сущность не может наносить урон; стрела игрока с `Paralysis` на луке/арбалете (`mainHand`/`offHand`) накладывает паралич на 600 тиков (30 сек). Лог инициализации: `"Libri mod initialized with 21 enchantments"`.
- **`block/CooledObsidianBlock`**: Временный блок Лавохода, тает обратно в лаву.
- **`client/LibriClient`**: Клиентская точка входа (`ItemTooltipCallback.EVENT`):
  - Выводит `.desc`-описания для зачарований `libri` как на обычных/экипированных предметах (`stack.getEnchantments()`), так и на зачарованных книгах (`DataComponents.STORED_ENCHANTMENTS`).
  - Локализованный предпросмотр урона для `Sharpness` (`tooltip.libri.sharpness_damage`).
- **`client/ModMenuIntegration`**, **`config/ModConfigScreen`**: Экран Cloth Config через ModMenu (редактирует `removeAnvilCap`, `enchantmentMaxLevelMode`, `enchantmentCustomMaxLevel` в диапазоне 1–255).
- **`config/ModConfig`**: GSON-конфигурация (`config/libri.json`): `removeAnvilCap` (`true`), `enchantmentMaxLevelMode` (`CUSTOM`), `enchantmentCustomMaxLevel` (`10`, clamp `1..255`), `resonanceMaxBlocks` (`16`), `siftingJunkBlocks`, настройки `Trophy`.
- **`config/FurnaceEnchantmentData`**: Duck-интерфейс для `AbstractFurnaceBlockEntity` (`smeltingSpeed`, `fuelEfficiency`, `baseCookTimeTotal`).
- **`enchantment/ModEnchantments`**, **`ModEnchantmentHelper`**, **`ParalysisEffect`**: 21 зачарование + статус-эффект паралича.
- **`event/ModEventHandlers`**:
  - `Swift Strike` (тиковый модификатор скорости атаки с кэшем и очисткой на disconnect/respawn);
  - `Phoenix` (пассивный ремонт всех слотов инвентаря);
  - `Soulbound` (`COPY_FROM` при возрождении);
  - `Resonance` (цепочечная добыча руд через BFS с проверкой тега `ores`, сбором в `TelepathyHelper.RESONANCE_DROPS`).
- **`event/ModLootTables`**: Лут-таблицы сундуков подземелий и Древнего города (26.3 Loot API).
- **`ModCreativeTab`**: Вкладка `libri:main` с зачарованными книгами.

---

## Зачарования (21)

| Чара | Макс. уровень | Реализация | Допустимые предметы / слоты | Способ получения |
| :--- | :---: | :--- | :--- | :--- |
| **Eternity** | 1 | `ItemStackMixin` (`applyDamage`) | `#minecraft:enchantable/durability` | Сундуки (15%), вкладка |
| **Phoenix** | 1 | `ModEventHandlers` (пассивный тик ремонта) | `#minecraft:enchantable/durability` | Сундуки (15%), вкладка |
| **Telekinesis** | 1 | `BlockDropMixin` + `EntityDropMixin` + `TelepathyHelper` | `#libri:enchantable/telekinesis` | Сундуки (15%), вкладка |
| **Smelting Touch** | 1 | `BlockDropMixin` (переплавка с поддержкой multi-stack) | `#libri:enchantable/smelting_touch` | Вкладка, лут, торговля |
| **Smelting Speed** | 5 | `FurnaceBlockEntityMixin` | `#libri:enchantable/furnace` | Случайный лут, торговля |
| **Fuel Efficiency** | 5 | `FurnaceBlockEntityMixin` | `#libri:enchantable/furnace` | Случайный лут, торговля |
| **Sacrifice** | 2 | `SacrificeMixin` + `EntityDropMixin` | Оружие (`mainhand`) | Сундуки (15%), вкладка |
| **Swift Strike** | 2 | `ModEventHandlers` | Оружие (`mainhand`) | Сундуки (15%), вкладка |
| **Hush** | 1 | `HushMixin` (сервер: `GameEvent.STEP`, `HIT_GROUND`, `BLOCK_DESTROY`, `levelEvent` 2001) + `HushClientLevelMixin` (звуки самого игрока) | Поножи | Вкладка, лут, торговля, стол |
| **Soulbound** | 1 | `PlayerDropMixin` + `COPY_FROM` | Любые с прочностью/предметы | Древний город (5%), торговля, вкладка |
| **Sifting** | 1 | `BlockDropMixin` (`siftingJunkBlocks`) | `#libri:enchantable/sifting` | Вкладка, лут, торговля |
| **Resonance** | 1 | `ModEventHandlers` + `TelepathyHelper` | `#libri:enchantable/resonance` | Вкладка, лут, торговля |
| **Trophy** | 1 | `LivingEntityDropMixin` (головы и спавн-яйца) | `#libri:enchantable/trophy` | Вкладка, лут, торговля |
| **Paralysis** | 1 | `LibriMod` + `ParalysisEffect` | Луки и арбалеты | Сундуки (15%), вкладка |
| **Kiln Touch** | 1 | `BlockDropMixin` | Инструменты добычи | Лут, торговля, стол |
| **Crusher** | 1 | `ModEventHandlers` (3x3) | Кирки, лопаты, топоры | Лут, торговля, стол |
| **Lumberjack** | 1 | `ModEventHandlers` | Топоры | Лут, торговля, стол |
| **Wisdom** | 3 | JSON-эффекты `block_experience`, `mob_experience` | Инструменты и оружие | Лут, торговля, стол |
| **Snow Walker** | 1 | `PowderSnowBlockMixin` | Ботинки | Лут, торговля, стол |
| **Night Vision** | 1 | `ModEventHandlers` | Шлемы | Лут, торговля, стол |
| **Lava Walker** | 2 | JSON `replace_disk` + `CooledObsidianBlock` | Ботинки | Лут, торговля, стол |

---

## Миксины

- **Уровни и баланс:** `EnchantmentLevelMixin`, `EnchantmentMixin` (`areCompatible`), `EnchantmentIsAcceptableMixin` (`canEnchant`/`isSupportedItem`), `EnchantmentHelperMixin` (`canStoreEnchantments`), `SharpnessMixin` (`modifyDamage`), `LootingMixin`.
- **Наковальня:** `AnvilScreenHandlerMixin` (`createResult`), `AnvilScreenMixin` (Client, `extractLabels`), `ForgingScreenHandlerAccessor` (`access`, зарегистрирован в `libri.mixins.json`). Оба миксина снимают лимит 40 при `ModConfig.get().removeAnvilCap`.
- **Точило:** `GrindstoneSlotMixin` (`GrindstoneMenu$2`, `$3`), `GrindstoneDisenchantMixin`, `GrindstoneTakeMixin` (`GrindstoneMenu$4`), `GrindstoneScreenHandlerAccessor`.
- **Печи:** `FurnaceBlockEntityMixin` (`ValueInput`/`ValueOutput`/`serverTick`), `FurnaceBlockEntityAccessor`, `BlockItemMixin`.
- **Дроп и сущности:** `BlockDropMixin`, `EntityDropMixin`, `LivingEntityDropMixin`, `SacrificeMixin`, `PlayerDropMixin`, `ItemStackMixin`, `HushMixin`.

---

## Тесты

`src/gametest` — игровые тесты на все 21 чару (сервер) и на клиентскую часть Тишины и Остроты. В обычную сборку не входят:

`gradlew runGameTest runClientGameTest -Pgametest`

## Исправления в `1.7.14`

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
