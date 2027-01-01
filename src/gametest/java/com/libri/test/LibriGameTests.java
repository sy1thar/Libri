package com.libri.test;

import com.libri.LibriMod;
import com.libri.artifact.ArtifactCombat;
import com.libri.artifact.ArtifactContainer;
import com.libri.artifact.ArtifactEffects;
import com.libri.artifact.ArtifactHolder;
import com.libri.artifact.ArtifactSlotType;
import com.libri.artifact.ModArtifacts;
import com.libri.menu.AlchemyTableMenu;
import com.libri.menu.ForgeCombineMenu;
import com.libri.menu.ForgeDisenchantMenu;
import com.libri.gem.Gem;
import com.libri.gem.GemKind;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.Difficulty;
import com.libri.guide.Guide;
import com.libri.menu.RuneAltarMenu;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import java.util.ArrayList;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import com.libri.savage.InfectedSavage;
import com.libri.savage.ModSavages;
import com.libri.savage.SavageGroups;
import com.libri.savage.SavageKind;
import com.libri.recipe.AlchemyRecipe;
import com.libri.config.ModConfig;
import com.libri.enchantment.ModEnchantmentHelper;
import com.libri.enchantment.ModEnchantments;
import com.libri.event.ModEventHandlers;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Behaviour checks for every Libri enchantment on a real server level. */
public class LibriGameTests {
    private static final BlockPos CENTER = new BlockPos(3, 3, 3);
    private static final Map<ResourceKey<Enchantment>, Integer> MAX_LEVELS = Map.ofEntries(
            Map.entry(ModEnchantments.ETERNITY, 1), Map.entry(ModEnchantments.PHOENIX, 1),
            Map.entry(ModEnchantments.TELEKINESIS, 1), Map.entry(ModEnchantments.TROPHY, 1),
            Map.entry(ModEnchantments.SMELTING_TOUCH, 1), Map.entry(ModEnchantments.KILN_TOUCH, 1),
            Map.entry(ModEnchantments.RESONANCE, 1), Map.entry(ModEnchantments.SIFTING, 1),
            Map.entry(ModEnchantments.CRUSHER, 1), Map.entry(ModEnchantments.LUMBERJACK, 1),
            Map.entry(ModEnchantments.SWIFT_STRIKE, 1), Map.entry(ModEnchantments.SACRIFICE, 1),
            Map.entry(ModEnchantments.WISDOM, 1), Map.entry(ModEnchantments.PARALYSIS, 1),
            Map.entry(ModEnchantments.HUSH, 1), Map.entry(ModEnchantments.SNOW_WALKER, 1),
            Map.entry(ModEnchantments.NIGHT_VISION, 1), Map.entry(ModEnchantments.LAVA_WALKER, 1),
            Map.entry(ModEnchantments.SOULBOUND, 1), Map.entry(ModEnchantments.SMELTING_SPEED, 1),
            Map.entry(ModEnchantments.FUEL_EFFICIENCY, 1));

    // ---------- helpers ----------

    private static Holder<Enchantment> ench(GameTestHelper h, ResourceKey<Enchantment> key) {
        return h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static ItemStack with(GameTestHelper h, Item item, Object... enchantments) {
        ItemStack stack = new ItemStack(item);
        for (int i = 0; i < enchantments.length; i += 2) {
            @SuppressWarnings("unchecked")
            ResourceKey<Enchantment> key = (ResourceKey<Enchantment>) enchantments[i];
            stack.enchant(ench(h, key), (Integer) enchantments[i + 1]);
        }
        return stack;
    }

    private static ServerPlayer player(GameTestHelper h, ItemStack mainHand) {
        ServerPlayer player = FakePlayer.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "libri_test"));
        Vec3 pos = Vec3.atBottomCenterOf(h.absolutePos(CENTER.above(3)));
        player.setPos(pos.x, pos.y, pos.z);
        player.setXRot(90);
        player.setItemInHand(InteractionHand.MAIN_HAND, mainHand);
        return player;
    }

    private static AABB area(GameTestHelper h) {
        return new AABB(h.absolutePos(CENTER)).inflate(7);
    }

    private static int dropped(GameTestHelper h, Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, area(h)).stream()
                .map(ItemEntity::getItem).filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static int carried(ServerPlayer player, Item item) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private static int orbs(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ExperienceOrb.class, area(h)).stream().mapToInt(ExperienceOrb::getValue).sum();
    }

    private static void clear(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(Entity.class, area(h), e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
    }

    private static boolean mine(GameTestHelper h, ServerPlayer player, BlockPos pos) {
        return player.gameMode.destroyBlock(h.absolutePos(pos));
    }

    private static boolean isAir(GameTestHelper h, BlockPos pos) {
        return h.getLevel().getBlockState(h.absolutePos(pos)).isAir();
    }

    private static void kill(GameTestHelper h, ServerPlayer player, LivingEntity victim) {
        victim.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(player), 10000);
    }

    private static void handler(String name, ServerPlayer player) {
        try {
            Method method = ModEventHandlers.class.getDeclaredMethod(name, ServerPlayer.class);
            method.setAccessible(true);
            method.invoke(null, player);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void eq(GameTestHelper h, Object expected, Object actual, String what) {
        h.assertTrue(expected.equals(actual), what + ": expected " + expected + ", got " + actual);
    }

    private static TagKey<Enchantment> tag(String name) {
        return TagKey.create(Registries.ENCHANTMENT, Identifier.withDefaultNamespace(name));
    }

    // ---------- data ----------

    @GameTest
    public void enchantmentDataIsConsistent(GameTestHelper h) {
        var registry = h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        eq(h, (long) MAX_LEVELS.size(),
                registry.listElements().filter(ModEnchantmentHelper::isModEnchantment).count(), "enchantment count");
        MAX_LEVELS.forEach((key, max) -> {
            Holder<Enchantment> holder = ench(h, key);
            String name = key.identifier().getPath();
            eq(h, max, holder.value().getMaxLevel(), name + " max level");
            boolean treasure = holder.is(EnchantmentTags.TREASURE);
            h.assertTrue(treasure != holder.is(tag("non_treasure")), name + " must be either treasure or non-treasure");
        });
        h.succeed();
    }

    @GameTest
    public void modBooksUseLibriModel(GameTestHelper h) {
        ItemStack book = with(h, Items.ENCHANTED_BOOK, ModEnchantments.WISDOM, 1);
        eq(h, ModEnchantmentHelper.BOOK_MODEL_ID, book.get(DataComponents.ITEM_MODEL), "book model");
        ItemStack vanilla = with(h, Items.ENCHANTED_BOOK, Enchantments.MENDING, 1);
        h.assertTrue(!ModEnchantmentHelper.BOOK_MODEL_ID.equals(vanilla.get(DataComponents.ITEM_MODEL)), "vanilla book must keep its model");
        h.succeed();
    }

    private static boolean enchanted(ItemStack stack) {
        return stack.isEnchanted() || stack.is(Items.ENCHANTED_BOOK);
    }

    @GameTest
    public void lootHasNoEnchantments(GameTestHelper h) {
        int books = 0;
        for (String table : List.of("chests/simple_dungeon", "chests/ancient_city", "chests/end_city_treasure", "chests/stronghold_library",
                "chests/bastion_treasure", "chests/trial_chambers/reward_ominous", "chests/woodland_mansion")) {
            for (int i = 0; i < 300; i++) {
                for (ItemStack stack : chest(h, table)) {
                    h.assertTrue(!enchanted(stack), "enchanted " + stack + " in " + table);
                    if (stack.is(Items.BOOK)) books++;
                }
            }
        }
        h.assertTrue(books > 0, "former enchanted books become plain ones");
        var fishing = h.getLevel().getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING_TREASURE);
        for (int i = 0; i < 500; i++) {
            for (ItemStack stack : fishing.getRandomItems(new LootParams.Builder(h.getLevel())
                    .withParameter(LootContextParams.ORIGIN, Vec3.ZERO).withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                    .create(LootContextParamSets.FISHING))) {
                h.assertTrue(!enchanted(stack), "fished " + stack);
            }
        }
        h.succeed();
    }

    @GameTest
    public void mobsSpawnWithoutEnchantments(GameTestHelper h) {
        var hard = new DifficultyInstance(Difficulty.HARD, 10_000_000L, 10_000_000L, 1.0f);
        int armed = 0;
        for (int i = 0; i < 200; i++) {
            Mob skeleton = EntityTypes.SKELETON.create(h.getLevel(), EntitySpawnReason.NATURAL);
            skeleton.finalizeSpawn(h.getLevel(), hard, EntitySpawnReason.NATURAL, null);
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stack = skeleton.getItemBySlot(slot);
                if (!stack.isEmpty()) armed++;
                h.assertTrue(!stack.isEnchanted(), "a skeleton spawned with " + stack);
            }
        }
        h.assertTrue(armed >= 200, "skeletons still carry bows");
        h.succeed();
    }

    @GameTest
    public void villagersSellNoEnchantments(GameTestHelper h) {
        int gear = 0;
        for (var profession : List.of(VillagerProfession.LIBRARIAN, VillagerProfession.ARMORER, VillagerProfession.WEAPONSMITH,
                VillagerProfession.TOOLSMITH, VillagerProfession.FLETCHER, VillagerProfession.FISHERMAN)) {
            for (int i = 0; i < 20; i++) {
                Villager villager = h.spawn(EntityTypes.VILLAGER, CENTER);
                var professions = h.getLevel().registryAccess().lookupOrThrow(Registries.VILLAGER_PROFESSION);
                for (int level = 1; level <= 5; level++) {
                    villager.setVillagerData(villager.getVillagerData().withProfession(professions.getOrThrow(profession)).withLevel(level));
                    villager.setOffers(null);
                    var offers = villager.getOffers();
                    h.assertTrue(!offers.isEmpty(), profession.identifier() + " of level " + level + " must still trade");
                    for (var offer : offers) {
                        h.assertTrue(!enchanted(offer.getResult()), profession.identifier() + " sells " + offer.getResult());
                        if (offer.getResult().is(Items.DIAMOND_CHESTPLATE) || offer.getResult().is(Items.DIAMOND_SWORD)) gear++;
                    }
                }
                // Trades saved before the change.
                var old = new MerchantOffers();
                old.add(new MerchantOffer(new ItemCost(Items.EMERALD), with(h, Items.ENCHANTED_BOOK, Enchantments.MENDING, 1), 1, 1, 1));
                old.add(new MerchantOffer(new ItemCost(Items.EMERALD), with(h, Items.IRON_SWORD, Enchantments.SHARPNESS, 1), 1, 1, 1));
                villager.setOffers(old);
                eq(h, 1, villager.getOffers().size(), "old book offers disappear");
                h.assertTrue(!villager.getOffers().getFirst().getResult().isEnchanted(), "old gear offers lose enchantments");
                villager.discard();
            }
        }
        h.assertTrue(gear > 0, "diamond gear is still sold");
        h.succeed();
    }

    @GameTest
    public void enchantingTableIsRemoved(GameTestHelper h) {
        var key = ResourceKey.create(Registries.RECIPE, Identifier.withDefaultNamespace("enchanting_table"));
        h.assertTrue(h.getLevel().getServer().getRecipeManager().byKey(key).isEmpty(), "the table must not be craftable");
        h.setBlock(CENTER, Blocks.ENCHANTING_TABLE);
        ServerPlayer player = player(h, ItemStack.EMPTY);
        BlockPos pos = h.absolutePos(CENTER);
        h.getLevel().getBlockState(pos).useWithoutItem(h.getLevel(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        h.assertTrue(player.containerMenu == player.inventoryMenu, "an old table must not open");
        h.succeed();
    }

    private static List<ItemStack> chest(GameTestHelper h, String table) {
        LootTable loot = h.getLevel().getServer().reloadableRegistries()
                .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(table)));
        return loot.getRandomItems(new LootParams.Builder(h.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(CENTER))).create(LootContextParamSets.CHEST));
    }

    // ---------- durability ----------

    @GameTest
    public void eternityBlocksAllDurabilityLoss(GameTestHelper h) {
        ItemStack trident = with(h, Items.TRIDENT, ModEnchantments.ETERNITY, 1);
        ServerPlayer player = player(h, trident);
        trident.hurtAndBreak(5, player, EquipmentSlot.MAINHAND);
        eq(h, 0, trident.getDamageValue(), "damage after a hit");
        trident.hurtWithoutBreaking(1, player);
        eq(h, 0, trident.getDamageValue(), "damage after a throw");
        h.succeed();
    }

    @GameTest
    public void phoenixRepairsButDoesNotInterruptMining(GameTestHelper h) {
        ItemStack pick = with(h, Items.DIAMOND_PICKAXE, ModEnchantments.PHOENIX, 1);
        pick.setDamageValue(10);
        ServerPlayer player = player(h, pick);
        player.tickCount = 40;
        handler("handlePhoenix", player);
        eq(h, 9, pick.getDamageValue(), "damage after one repair");
        try {
            // Changing the held stack mid-swing makes the client restart mining from zero.
            var field = ServerPlayerGameMode.class.getDeclaredField("isDestroyingBlock");
            field.setAccessible(true);
            field.set(player.gameMode, true);
            handler("handlePhoenix", player);
            eq(h, 9, pick.getDamageValue(), "held tool must not change while mining");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        h.succeed();
    }

    @GameTest
    public void soulboundSurvivesDropAll(GameTestHelper h) {
        ServerPlayer player = player(h, with(h, Items.DIAMOND_SWORD, ModEnchantments.SOULBOUND, 1));
        player.getInventory().setItem(9, new ItemStack(Items.DIRT, 5));
        player.setItemSlot(EquipmentSlot.CHEST, with(h, Items.IRON_CHESTPLATE, ModEnchantments.SOULBOUND, 1));
        player.getInventory().dropAll();
        eq(h, 1, carried(player, Items.DIAMOND_SWORD), "kept sword");
        h.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE), "kept armour");
        eq(h, 0, carried(player, Items.DIRT), "ordinary items");
        eq(h, 0, dropped(h, Items.DIAMOND_SWORD), "no duplicate");
        h.succeed();
    }

    // ---------- mining ----------

    @GameTest
    public void telekinesisCollectsBlocksAndMobDrops(GameTestHelper h) {
        ServerPlayer player = player(h, with(h, Items.DIAMOND_PICKAXE, ModEnchantments.TELEKINESIS, 1));
        h.setBlock(CENTER, Blocks.STONE);
        mine(h, player, CENTER);
        eq(h, 1, carried(player, Items.COBBLESTONE), "cobblestone in inventory");
        eq(h, 0, dropped(h, Items.COBBLESTONE), "cobblestone on the ground");
        player.setItemInHand(InteractionHand.MAIN_HAND, with(h, Items.DIAMOND_SWORD, ModEnchantments.TELEKINESIS, 1));
        for (int i = 0; i < 5; i++) kill(h, player, h.spawn(EntityTypes.COW, CENTER));
        h.assertTrue(carried(player, Items.BEEF) >= 5, "beef in inventory");
        eq(h, 0, dropped(h, Items.BEEF), "beef on the ground");
        h.succeed();
    }

    @GameTest
    public void smeltingTouchOnlySmeltsOres(GameTestHelper h) {
        ServerPlayer player = player(h, with(h, Items.DIAMOND_PICKAXE, ModEnchantments.SMELTING_TOUCH, 1));
        h.setBlock(CENTER, Blocks.IRON_ORE);
        mine(h, player, CENTER);
        h.setBlock(CENTER, Blocks.STONE);
        mine(h, player, CENTER);
        eq(h, 1, dropped(h, Items.IRON_INGOT), "iron ingots");
        eq(h, 1, dropped(h, Items.COBBLESTONE), "cobblestone");
        h.succeed();
    }

    @GameTest
    public void kilnTouchSmeltsEverythingButOres(GameTestHelper h) {
        ServerPlayer player = player(h, with(h, Items.DIAMOND_PICKAXE, ModEnchantments.KILN_TOUCH, 1));
        h.setBlock(CENTER, Blocks.IRON_ORE);
        mine(h, player, CENTER);
        h.setBlock(CENTER, Blocks.STONE);
        mine(h, player, CENTER);
        h.setBlock(CENTER, Blocks.SAND);
        mine(h, player, CENTER);
        eq(h, 1, dropped(h, Items.RAW_IRON), "raw iron");
        eq(h, 1, dropped(h, Items.STONE), "stone");
        eq(h, 1, dropped(h, Items.GLASS), "glass");
        h.succeed();
    }

    @GameTest
    public void siftingRemovesJunk(GameTestHelper h) {
        ServerPlayer player = player(h, with(h, Items.DIAMOND_PICKAXE, ModEnchantments.SIFTING, 1));
        h.setBlock(CENTER, Blocks.STONE);
        mine(h, player, CENTER);
        h.setBlock(CENTER, Blocks.DIAMOND_ORE);
        mine(h, player, CENTER);
        eq(h, 0, dropped(h, Items.COBBLESTONE), "cobblestone");
        eq(h, 1, dropped(h, Items.DIAMOND), "diamonds");
        h.succeed();
    }

    @GameTest
    public void resonanceMinesVeinAndStopsWhenToolBreaks(GameTestHelper h) {
        ItemStack pick = with(h, Items.DIAMOND_PICKAXE, ModEnchantments.RESONANCE, 1);
        ServerPlayer player = player(h, pick);
        for (int i = 0; i < 5; i++) h.setBlock(CENTER.east(i - 2), i % 2 == 0 ? Blocks.DIAMOND_ORE : Blocks.DEEPSLATE_DIAMOND_ORE);
        mine(h, player, CENTER);
        eq(h, 5, dropped(h, Items.DIAMOND), "diamonds from the vein");
        clear(h);

        for (int i = 0; i < 5; i++) h.setBlock(CENTER.east(i - 2), Blocks.DIAMOND_ORE);
        pick.setDamageValue(pick.getMaxDamage() - 2);
        mine(h, player, CENTER);
        int left = 0;
        for (int i = 0; i < 5; i++) if (!isAir(h, CENTER.east(i - 2))) left++;
        eq(h, 5, left + dropped(h, Items.DIAMOND), "ores must not be destroyed without drops after the tool breaks");
        h.succeed();
    }

    @GameTest
    public void crusherMinesThreeByThree(GameTestHelper h) {
        ServerPlayer player = player(h, with(h, Items.DIAMOND_PICKAXE, ModEnchantments.CRUSHER, 1));
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-1, 0, -1), CENTER.offset(1, 0, 1))) h.setBlock(pos, Blocks.STONE);
        mine(h, player, CENTER);
        eq(h, 9, dropped(h, Items.COBBLESTONE), "blocks mined in 3x3");
        clear(h);
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-1, 0, -1), CENTER.offset(1, 0, 1))) h.setBlock(pos, Blocks.STONE);
        player.setShiftKeyDown(true);
        mine(h, player, CENTER);
        eq(h, 1, dropped(h, Items.COBBLESTONE), "blocks mined while sneaking");
        h.succeed();
    }

    @GameTest
    public void lumberjackFellsTreesOnly(GameTestHelper h) {
        ServerPlayer player = player(h, with(h, Items.DIAMOND_AXE, ModEnchantments.LUMBERJACK, 1));
        BlockPos base = new BlockPos(3, 1, 3);
        for (int i = 0; i < 4; i++) h.setBlock(base.above(i), Blocks.OAK_LOG);
        mine(h, player, base);
        h.assertTrue(!isAir(h, base.above()), "a bare pillar must stay");
        fell(h, player, base, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        fell(h, player, base, Blocks.CRIMSON_STEM, Blocks.NETHER_WART_BLOCK);
        h.succeed();
    }

    private static void fell(GameTestHelper h, ServerPlayer player, BlockPos base, Block log, Block leaves) {
        for (Direction side : Direction.Plane.HORIZONTAL) h.setBlock(base.above(3).relative(side), leaves);
        for (int i = 0; i < 4; i++) h.setBlock(base.above(i), log);
        mine(h, player, base);
        for (int i = 0; i < 4; i++) h.assertTrue(isAir(h, base.above(i)), log + " " + i + " must be felled");
        for (Direction side : Direction.Plane.HORIZONTAL) h.setBlock(base.above(3).relative(side), Blocks.AIR);
        clear(h);
    }

    // ---------- combat ----------

    @GameTest
    public void swiftStrikeScalesAttackSpeed(GameTestHelper h) {
        ServerPlayer player = player(h, new ItemStack(Items.DIAMOND_SWORD));
        handler("handleWeaponEffects", player);
        double base = player.getAttributeValue(Attributes.ATTACK_SPEED);
        player.setItemInHand(InteractionHand.MAIN_HAND, with(h, Items.DIAMOND_SWORD, ModEnchantments.SWIFT_STRIKE, 1));
        handler("handleWeaponEffects", player);
        double one = player.getAttributeValue(Attributes.ATTACK_SPEED);
        player.setItemInHand(InteractionHand.MAIN_HAND, with(h, Items.DIAMOND_SWORD, ModEnchantments.SWIFT_STRIKE, 2));
        handler("handleWeaponEffects", player);
        double two = player.getAttributeValue(Attributes.ATTACK_SPEED);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        handler("handleWeaponEffects", player);
        h.assertTrue(one > base && two > one, "attack speed " + base + " < " + one + " < " + two);
        eq(h, base, player.getAttributeValue(Attributes.ATTACK_SPEED), "speed after unequipping");
        h.succeed();
    }

    private static int sacrificeXp(GameTestHelper h, int level, int looting, int kills, net.minecraft.world.entity.EntityType<? extends LivingEntity> type) {
        clear(h);
        ServerPlayer player = player(h, looting > 0
                ? with(h, Items.DIAMOND_SWORD, ModEnchantments.SACRIFICE, level, Enchantments.LOOTING, looting)
                : with(h, Items.DIAMOND_SWORD, ModEnchantments.SACRIFICE, level));
        int xp = 0;
        for (int i = 0; i < kills; i++) {
            LivingEntity victim = h.spawn(type, CENTER);
            kill(h, player, victim);
            xp += orbs(h);
            h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, area(h)).isEmpty(), "Sacrifice must leave no items");
            clear(h);
        }
        return xp;
    }

    @GameTest
    public void sacrificeConvertsPlayerOnlyDrops(GameTestHelper h) {
        // Blaze rods require a player kill, so the loot roll has to know about the player.
        h.assertTrue(sacrificeXp(h, 1, 3, 25, EntityTypes.BLAZE) > 25 * 10, "blaze rods must add to the usual 10 experience");
        h.succeed();
    }

    @GameTest
    public void sacrificeSecondLevelIsStronger(GameTestHelper h) {
        int one = sacrificeXp(h, 1, 0, 60, EntityTypes.COW);
        int two = sacrificeXp(h, 2, 0, 60, EntityTypes.COW);
        h.assertTrue(two > one * 1.2, "level II must give more than level I: " + one + " vs " + two);
        h.succeed();
    }

    private static void dropLoot(GameTestHelper h, LivingEntity victim, DamageSource source) {
        try {
            Method method = LivingEntity.class.getDeclaredMethod("dropAllDeathLoot", ServerLevel.class, DamageSource.class);
            method.setAccessible(true);
            method.invoke(victim, h.getLevel(), source);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @GameTest
    public void trophyDropsHeadsAndEggs(GameTestHelper h) {
        ServerPlayer player = player(h, with(h, Items.DIAMOND_SWORD, ModEnchantments.TROPHY, 1));
        ServerPlayer victim = player(h, ItemStack.EMPTY);
        ModConfig config = ModConfig.get();
        float head = config.trophyHeadBaseChance;
        float egg = config.trophyEggChance;
        config.trophyHeadBaseChance = 1;
        config.trophyEggChance = 1;
        try {
            kill(h, player, h.spawn(EntityTypes.ZOMBIE, CENTER));
            eq(h, 1, dropped(h, Items.ZOMBIE_HEAD), "zombie heads");
            eq(h, 1, dropped(h, Items.ZOMBIE_SPAWN_EGG), "zombie eggs");
            dropLoot(h, victim, h.getLevel().damageSources().playerAttack(player));
            eq(h, 1, dropped(h, Items.PLAYER_HEAD), "player heads");
        } finally {
            config.trophyHeadBaseChance = head;
            config.trophyEggChance = egg;
        }
        h.succeed();
    }

    @GameTest
    public void wisdomMultipliesExperience(GameTestHelper h) {
        ServerPlayer player = player(h, ItemStack.EMPTY);
        LivingEntity mob = h.spawn(EntityTypes.COW, CENTER);
        for (int level = 1; level <= 3; level++) {
            ItemStack tool = with(h, Items.DIAMOND_PICKAXE, ModEnchantments.WISDOM, level);
            eq(h, 10 * (level + 1), EnchantmentHelper.processBlockExperience(h.getLevel(), tool, 10), "block xp at level " + level);
            player.setItemInHand(InteractionHand.MAIN_HAND, with(h, Items.DIAMOND_SWORD, ModEnchantments.WISDOM, level));
            eq(h, 10 * (level + 1), EnchantmentHelper.processMobExperience(h.getLevel(), player, mob, 10), "mob xp at level " + level);
        }
        h.succeed();
    }

    @GameTest
    public void paralysisStopsMobs(GameTestHelper h) {
        ItemStack bow = with(h, Items.BOW, ModEnchantments.PARALYSIS, 1);
        ServerPlayer player = player(h, bow);
        LivingEntity phantom = h.spawn(EntityTypes.PHANTOM, CENTER);
        LivingEntity zombie = h.spawn(EntityTypes.ZOMBIE, CENTER);
        LivingEntity cow = h.spawn(EntityTypes.COW, CENTER);
        for (LivingEntity mob : List.of(phantom, zombie)) {
            Arrow arrow = new Arrow(h.getLevel(), player, new ItemStack(Items.ARROW), bow);
            mob.hurtServer(h.getLevel(), h.getLevel().damageSources().arrow(arrow, player), 0.5f);
            h.assertTrue(mob.hasEffect(LibriMod.PARALYSIS_EFFECT_HOLDER), mob + " must be paralysed");
            eq(h, 0.0, mob.getAttributeValue(Attributes.MOVEMENT_SPEED), "movement speed");
        }
        float health = cow.getHealth();
        cow.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(zombie), 3);
        eq(h, health, cow.getHealth(), "paralysed mobs must not deal damage");

        LivingEntity bee = h.spawn(EntityTypes.BEE, CENTER);
        bee.addEffect(new MobEffectInstance(LibriMod.PARALYSIS_EFFECT_HOLDER, 600));
        eq(h, 0.0, bee.getAttributeValue(Attributes.FLYING_SPEED), "flying speed");
        h.succeed();
    }

    // ---------- armour ----------

    @GameTest(maxTicks = 100)
    public void hushHidesStepsFromSculk(GameTestHelper h) {
        h.setBlock(CENTER, Blocks.SCULK_SENSOR);
        ServerPlayer player = player(h, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.LEGS, with(h, Items.IRON_LEGGINGS, ModEnchantments.HUSH, 1));
        step(h, player);
        h.runAfterDelay(20, () -> {
            h.assertTrue(!sensorActive(h), "sensor must not hear Hush");
            player.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
            step(h, player);
            h.runAfterDelay(10, () -> {
                h.assertTrue(sensorActive(h), "sensor must hear ordinary steps");
                h.succeed();
            });
        });
    }

    private static void step(GameTestHelper h, ServerPlayer player) {
        h.getLevel().gameEvent(GameEvent.STEP, Vec3.atCenterOf(h.absolutePos(CENTER.east(2))), GameEvent.Context.of(player));
    }

    private static boolean sensorActive(GameTestHelper h) {
        return !h.getLevel().getBlockState(h.absolutePos(CENTER)).toString().contains("sculk_sensor_phase=inactive");
    }

    @GameTest
    public void snowWalkerWorksWithAnyBoots(GameTestHelper h) {
        ServerPlayer player = player(h, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        h.assertTrue(!PowderSnowBlock.canEntityWalkOnPowderSnow(player), "plain boots must sink");
        player.setItemSlot(EquipmentSlot.FEET, with(h, Items.IRON_BOOTS, ModEnchantments.SNOW_WALKER, 1));
        h.assertTrue(PowderSnowBlock.canEntityWalkOnPowderSnow(player), "enchanted boots must walk");
        h.succeed();
    }

    @GameTest
    public void nightVisionFollowsHelmet(GameTestHelper h) {
        ServerPlayer player = player(h, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, with(h, Items.IRON_HELMET, ModEnchantments.NIGHT_VISION, 1));
        handler("handleArmorEffects", player);
        h.assertTrue(player.hasEffect(MobEffects.NIGHT_VISION), "helmet must give night vision");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        handler("handleArmorEffects", player);
        h.assertTrue(!player.hasEffect(MobEffects.NIGHT_VISION), "effect must end with the helmet");
        h.succeed();
    }

    @GameTest(maxTicks = 500)
    public void lavaWalkerFreezesAndMelts(GameTestHelper h) {
        BlockPos lava = new BlockPos(3, 1, 3);
        for (BlockPos pos : BlockPos.betweenClosed(lava.offset(-2, -1, -2), lava.offset(2, 0, 2))) h.setBlock(pos, Blocks.STONE);
        h.setBlock(lava, Blocks.LAVA);
        ServerPlayer player = player(h, ItemStack.EMPTY);
        Vec3 pos = Vec3.atBottomCenterOf(h.absolutePos(lava.above()));
        player.setPos(pos.x, pos.y, pos.z);
        player.setOnGround(true);
        player.setItemSlot(EquipmentSlot.FEET, with(h, Items.IRON_BOOTS, ModEnchantments.LAVA_WALKER, 1));
        EnchantmentHelper.runLocationChangedEffects(h.getLevel(), player);
        h.assertTrue(h.getLevel().getBlockState(h.absolutePos(lava)).is(LibriMod.COOLED_OBSIDIAN), "lava must freeze");
        h.succeedWhen(() -> h.assertTrue(h.getLevel().getBlockState(h.absolutePos(lava)).is(Blocks.LAVA), "lava must melt back"));
    }

    // ---------- furnaces and menus ----------

    @GameTest(maxTicks = 60)
    public void furnaceEnchantmentsWorkAndAreKept(GameTestHelper h) {
        ItemStack stack = with(h, Items.FURNACE, ModEnchantments.SMELTING_SPEED, 5, ModEnchantments.FUEL_EFFICIENCY, 3);
        BlockPos pos = h.absolutePos(CENTER);
        ((BlockItem) Items.FURNACE).place(new BlockPlaceContext(h.getLevel(), null, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
        AbstractFurnaceBlockEntity furnace = (AbstractFurnaceBlockEntity) h.getLevel().getBlockEntity(pos);
        furnace.setItem(0, new ItemStack(Items.RAW_IRON, 4));
        furnace.setItem(1, new ItemStack(Items.COAL));
        h.runAfterDelay(30, () -> {
            eq(h, 4, furnace.getItem(2).getCount(), "ingots after 30 ticks");
            furnace.clearContent();
            mine(h, player(h, new ItemStack(Items.DIAMOND_PICKAXE)), CENTER);
            ItemStack drop = h.getLevel().getEntitiesOfClass(ItemEntity.class, area(h)).stream()
                    .map(ItemEntity::getItem).filter(s -> s.is(Items.FURNACE)).findFirst().orElse(ItemStack.EMPTY);
            eq(h, 5, ModEnchantmentHelper.getLevel(ModEnchantments.SMELTING_SPEED, drop), "kept Smelting Speed");
            eq(h, 3, ModEnchantmentHelper.getLevel(ModEnchantments.FUEL_EFFICIENCY, drop), "kept Fuel Efficiency");
            h.succeed();
        });
    }

    @GameTest
    public void grindstoneExtractsAndCleansBooks(GameTestHelper h) {
        ServerPlayer player = player(h, ItemStack.EMPTY);
        var access = ContainerLevelAccess.create(h.getLevel(), h.absolutePos(CENTER));
        GrindstoneMenu menu = new GrindstoneMenu(1, player.getInventory(), access);
        menu.getSlot(0).set(with(h, Items.DIAMOND_PICKAXE, ModEnchantments.CRUSHER, 1, Enchantments.EFFICIENCY, 3));
        menu.getSlot(1).set(new ItemStack(Items.BOOK, 2));
        ItemStack result = menu.getSlot(2).getItem().copy();
        h.assertTrue(result.is(Items.ENCHANTED_BOOK), "result must be an enchanted book");
        menu.getSlot(2).onTake(player, result);
        eq(h, 1, EnchantmentHelper.getEnchantmentsForCrafting(menu.getSlot(0).getItem()).size(), "enchantments left on the tool");
        eq(h, 1, menu.getSlot(1).getItem().getCount(), "books left");

        GrindstoneMenu clean = new GrindstoneMenu(2, player.getInventory(), access);
        clean.getSlot(0).set(with(h, Items.ENCHANTED_BOOK, ModEnchantments.CRUSHER, 1));
        ItemStack book = clean.getSlot(2).getItem();
        h.assertTrue(book.is(Items.BOOK), "a disenchanted book must be a book");
        eq(h, new ItemStack(Items.BOOK).get(DataComponents.ITEM_MODEL), book.get(DataComponents.ITEM_MODEL), "model of a disenchanted book");
        h.assertTrue(!book.has(DataComponents.CUSTOM_MODEL_DATA), "a disenchanted book must have no custom model data");
        h.succeed();
    }

    @GameTest
    public void anvilCostStaysReasonableForStacks(GameTestHelper h) {
        ServerPlayer player = player(h, ItemStack.EMPTY);
        AnvilMenu menu = new AnvilMenu(1, player.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(CENTER)));
        menu.getSlot(0).set(new ItemStack(Items.FURNACE, 2));
        menu.getSlot(1).set(with(h, Items.ENCHANTED_BOOK, ModEnchantments.SMELTING_SPEED, 1));
        h.assertTrue(!menu.getSlot(2).getItem().isEmpty(), "a stack of furnaces must be enchantable");
        h.assertTrue(menu.getCost() <= 40, "cost for a stack must not explode, got " + menu.getCost());

        ItemStack worn = with(h, Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 1);
        worn.set(DataComponents.REPAIR_COST, 63);
        menu.getSlot(0).set(worn);
        menu.getSlot(1).set(with(h, Items.ENCHANTED_BOOK, Enchantments.UNBREAKING, 3));
        h.assertTrue(menu.getCost() > 40 && !menu.getSlot(2).getItem().isEmpty(), "the 40 level cap must be removed");
        h.succeed();
    }

    // ---------- 1.8.x: workstations and artifacts ----------

    @GameTest
    public void nothingCanBePlacedOnWorkstations(GameTestHelper h) {
        for (Block station : List.of(LibriMod.ALCHEMY_TABLE, LibriMod.FORGE, Blocks.STONE)) {
            h.setBlock(CENTER, station);
            h.setBlock(CENTER.above(), Blocks.AIR);
            BlockPos pos = h.absolutePos(CENTER.above());
            ((BlockItem) Items.DIRT).place(new BlockPlaceContext(h.getLevel(), null, InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT),
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
            eq(h, station != Blocks.STONE, isAir(h, CENTER.above()), "space above " + station + " stays empty");
        }
        h.succeed();
    }

    @GameTest
    public void artifactsAreFoundInAnyChest(GameTestHelper h) {
        for (String table : List.of("minecraft:chests/village/village_plains_house", "minecraft:chests/simple_dungeon",
                "minecraft:chests/shipwreck_supply", "minecraft:chests/trial_chambers/reward", "othermod:treasure/crate")) {
            int found = 0;
            for (int i = 0; i < 3000; i++) {
                found += (int) chest(h, table).stream().filter(ArtifactSlotType::isArtifact).count();
            }
            // 5% of 3000 is 150; six standard deviations are about 72.
            h.assertTrue(found > 78 && found < 222, "artifacts in 3000 chests of " + table + ": " + found);
        }
        int bastion = 0;
        int dungeon = 0;
        for (int i = 0; i < 3000; i++) {
            bastion += (int) chest(h, "chests/bastion_treasure").stream().filter(s -> s.is(ModArtifacts.ANGEL_RING)).count();
            dungeon += (int) chest(h, "chests/simple_dungeon").stream().filter(s -> s.is(ModArtifacts.ANGEL_RING)).count();
        }
        h.assertTrue(bastion > 60 && dungeon < 12, "Angel Rings: bastion " + bastion + ", dungeon " + dungeon);
        h.succeed();
    }

    /** A player that, unlike FakePlayer, can be hurt. */
    private static ServerPlayer mortal(GameTestHelper h, Item... worn) {
        ServerPlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "libri_mortal")) {
            @Override
            public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
                return false;
            }
        };
        Vec3 pos = Vec3.atBottomCenterOf(h.absolutePos(CENTER));
        player.setPos(pos.x, pos.y, pos.z);
        player.setGameMode(GameType.SURVIVAL);
        for (Item item : worn) wear(player, item);
        ArtifactEffects.refresh(player);
        return player;
    }

    private static ArtifactContainer artifacts(ServerPlayer player) {
        return ((ArtifactHolder) player).libri$getArtifacts();
    }

    private static void wear(ServerPlayer player, Item item) {
        int slot = artifacts(player).findFreeSlot(new ItemStack(item));
        if (slot < 0) throw new IllegalStateException("no slot for " + item);
        artifacts(player).setItem(slot, new ItemStack(item));
    }

    private static float hurt(ServerPlayer player, DamageSource source, float amount) {
        player.setHealth(player.getMaxHealth());
        player.damageCooldownTime = 0;
        float before = player.getHealth();
        player.hurtServer(player.level(), source, amount);
        return before - player.getHealth();
    }

    @GameTest
    public void beltsOnlyAddSlots(GameTestHelper h) {
        h.assertTrue(ModArtifacts.artifacts().size() == 15 && ModArtifacts.belts().size() == 3, "15 artifacts and 3 belts");
        for (Item belt : ModArtifacts.belts()) {
            h.assertTrue(!ArtifactSlotType.isArtifact(new ItemStack(belt)), "a belt is not an artifact");
        }
        ServerPlayer player = player(h, ItemStack.EMPTY);
        ArtifactContainer worn = artifacts(player);
        int free = ArtifactContainer.BASE_SLOTS;
        h.assertTrue(!worn.canPlaceItem(free, new ItemStack(ModArtifacts.TIDE_RING)), "without a belt only the typed slots are open");
        int[] expected = {5, 10, 15};
        for (int i = 0; i < 3; i++) {
            worn.setItem(ArtifactSlotType.BELT.index(), new ItemStack(ModArtifacts.belts().get(i)));
            eq(h, expected[i], worn.extraSlots(), "slots of belt " + (i + 1));
            h.assertTrue(worn.isOpen(free + expected[i] - 1) && !worn.isOpen(free + expected[i]), "exactly these slots are open");
        }
        h.assertTrue(!worn.canPlaceItem(free, new ItemStack(ModArtifacts.WANDERER_BELT)), "belts do not fit universal slots");
        h.assertTrue(!worn.canPlaceItem(free, new ItemStack(Items.DIAMOND)), "other items do not fit");
        for (Item artifact : ModArtifacts.artifacts()) wear(player, artifact);

        // A smaller belt keeps what still fits and returns the rest.
        worn.setItem(ArtifactSlotType.BELT.index(), new ItemStack(ModArtifacts.WANDERER_BELT));
        List<ItemStack> returned = worn.takeOutOfClosedSlots();
        eq(h, 5, returned.size(), "15 artifacts, 10 places left");
        for (Item artifact : ModArtifacts.artifacts()) {
            h.assertTrue(worn.hasItem(artifact) || returned.stream().anyMatch(s -> s.is(artifact)), artifact + " must not vanish");
        }
        h.succeed();
    }

    @GameTest
    public void artifactsProtectFromDamage(GameTestHelper h) {
        var sources = h.getLevel().damageSources();
        ServerPlayer plain = mortal(h);
        near(h, 4, hurt(plain, sources.onFire(), 4), "fire hurts without artifacts");
        near(h, 4, hurt(plain, sources.lava(), 4), "lava hurts without artifacts");
        ServerPlayer salamander = mortal(h, ModArtifacts.SALAMANDER_RING);
        near(h, 0, hurt(salamander, sources.onFire(), 4), "Salamander Ring: fire");
        near(h, 2, hurt(salamander, sources.lava(), 4), "Salamander Ring: lava");
        near(h, 4, hurt(plain, sources.lightningBolt(), 4), "lightning hurts without artifacts");
        near(h, 0, hurt(mortal(h, ModArtifacts.THUNDER_BRACELET), sources.lightningBolt(), 4), "Thunder Bracelet: lightning");

        ServerPlayer phoenix = mortal(h, ModArtifacts.PHOENIX_PENDANT);
        phoenix.hurtServer(h.getLevel(), sources.magic(), 100);
        near(h, 8, phoenix.getHealth(), "Phoenix Pendant saves once");
        h.assertTrue(phoenix.hasEffect(MobEffects.FIRE_RESISTANCE), "and grants fire resistance");
        phoenix.damageCooldownTime = 0;
        h.assertTrue(((ArtifactHolder) phoenix).libri$getPhoenixReadyAt() == h.getLevel().getGameTime() + ArtifactCombat.PHOENIX_COOLDOWN, "cooldown is 10 minutes");
        h.assertTrue(!ServerLivingEntityEvents.ALLOW_DEATH.invoker().allowDeath(mortal(h, ModArtifacts.PHOENIX_PENDANT), sources.magic(), 1), "a fresh pendant works");
        h.assertTrue(ServerLivingEntityEvents.ALLOW_DEATH.invoker().allowDeath(phoenix, sources.magic(), 1), "a used one does not");
        h.succeed();
    }

    @GameTest
    public void artifactsChangeCombat(GameTestHelper h) {
        near(h, 10, attack(h, mortal(h), 10), "plain hit");
        near(h, 11.5f, attack(h, mortal(h, ModArtifacts.DRAGON_NECKLACE), 10), "Dragon Necklace");
        ServerPlayer vampire = mortal(h, ModArtifacts.BLOOD_RING);
        vampire.setHealth(5);
        attack(h, vampire, 10);
        near(h, 6, vampire.getHealth(), "Blood Ring heals 10%");

        ServerPlayer thunder = mortal(h, ModArtifacts.THUNDER_BRACELET);
        for (int i = 1; i <= 10; i++) {
            near(h, i % 5 == 0 ? 15 : 10, attack(h, thunder, 10), "Thunder Bracelet, hit " + i);
        }

        for (Item necklace : List.of(Items.AIR, ModArtifacts.WOLF_NECKLACE)) {
            ServerPlayer owner = necklace == Items.AIR ? mortal(h) : mortal(h, necklace);
            Wolf wolf = h.spawn(EntityTypes.WOLF, CENTER);
            wolf.tame(owner);
            LivingEntity target = h.spawn(EntityTypes.IRON_GOLEM, CENTER);
            // Test players do not join the level, but the wolf looks its owner up there.
            h.getLevel().players().add(owner);
            float dealt = ArtifactCombat.modifyDamage(target, h.getLevel().damageSources().mobAttack(wolf), 10);
            boolean found = wolf.getOwner() == owner;
            h.getLevel().players().remove(owner);
            h.assertTrue(found, "the wolf must know its owner");
            near(h, necklace == Items.AIR ? 10 : 13, dealt, "wolf damage");
        }
        clear(h);
        h.succeed();
    }

    private static float attack(GameTestHelper h, ServerPlayer attacker, float amount) {
        LivingEntity golem = h.spawn(EntityTypes.IRON_GOLEM, CENTER);
        float before = golem.getHealth();
        golem.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(attacker), amount);
        float dealt = before - golem.getHealth();
        golem.discard();
        return dealt;
    }

    @GameTest
    public void artifactsGrantPassiveBonuses(GameTestHelper h) {
        ServerPlayer player = mortal(h, ModArtifacts.TITAN_BRACELET, ModArtifacts.WOLF_NECKLACE, ModArtifacts.CLOVER_CHARM);
        near(h, 28, player.getMaxHealth(), "Titan Bracelet health");
        near(h, 0.5f, (float) player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), "Titan Bracelet knockback");
        near(h, 0.11f, (float) player.getAttributeValue(Attributes.MOVEMENT_SPEED), "Wolf Necklace speed");
        near(h, 1, (float) player.getAttributeValue(Attributes.LUCK), "Lucky Clover luck");
        near(h, 1.25f, (float) mortal(h, ModArtifacts.MINER_BRACELET).getAttributeValue(Attributes.BLOCK_BREAK_SPEED), "Miner Bracelet speed");
        near(h, 1, (float) mortal(h, ModArtifacts.TIDE_RING).getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY), "Tide Ring swimming");
        player.setHealth(28);
        artifacts(player).clearContent();
        ArtifactEffects.refresh(player);
        near(h, 20, player.getHealth(), "taking the bracelet off removes the extra hearts");
        near(h, 0.1f, (float) player.getAttributeValue(Attributes.MOVEMENT_SPEED), "and the speed");

        ServerPlayer diver = mortal(h, ModArtifacts.TIDE_RING);
        diver.setAirSupply(5);
        ArtifactEffects.tick(diver);
        eq(h, diver.getMaxAirSupply(), diver.getAirSupply(), "Tide Ring air");

        ServerPlayer eye = mortal(h, ModArtifacts.ABYSS_EYE);
        eye.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200));
        h.assertTrue(!eye.hasEffect(MobEffects.DARKNESS), "Eye of the Abyss ignores Darkness");

        ServerPlayer alchemist = mortal(h, ModArtifacts.ALCHEMIST_HOURGLASS);
        PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS).get(DataComponents.POTION_CONTENTS).applyToLivingEntity(alchemist, 1);
        PotionContents.createItemStack(Items.POTION, Potions.POISON).get(DataComponents.POTION_CONTENTS).applyToLivingEntity(alchemist, 1);
        eq(h, 5400, alchemist.getEffect(MobEffects.SPEED).getDuration(), "3 minutes of Swiftness become 4.5");
        eq(h, 900, alchemist.getEffect(MobEffects.POISON).getDuration(), "harmful effects are not extended");

        ServerPlayer moon = mortal(h, ModArtifacts.MOON_PENDANT);
        ArtifactEffects.tick(moon);
        eq(h, h.getLevel().isDarkOutside(), moon.hasEffect(MobEffects.NIGHT_VISION), "Moon Pendant works at night only");
        h.succeed();
    }

    @GameTest
    public void starPendantPullsItems(GameTestHelper h) {
        ServerPlayer player = mortal(h, ModArtifacts.STAR_PENDANT);
        Vec3 pos = player.position().add(4, 0, 0);
        ItemEntity item = new ItemEntity(h.getLevel(), pos.x, pos.y, pos.z, new ItemStack(Items.DIAMOND), 0, 0, 0);
        h.getLevel().addFreshEntity(item);
        ArtifactEffects.tick(player);
        h.assertTrue(item.getDeltaMovement().x < -0.3, "the item must fly to the player: " + item.getDeltaMovement());
        item.setDeltaMovement(Vec3.ZERO);
        player.setShiftKeyDown(true);
        ArtifactEffects.tick(player);
        h.assertTrue(item.getDeltaMovement().equals(Vec3.ZERO), "sneaking pauses the pendant");
        clear(h);
        h.succeed();
    }

    @GameTest
    public void cloverDoublesLoot(GameTestHelper h) {
        int plain = 0;
        int lucky = 0;
        for (int i = 0; i < 400; i++) {
            plain += steaks(h, mortal(h));
            lucky += steaks(h, mortal(h, ModArtifacts.CLOVER_CHARM));
        }
        double ratio = (double) lucky / plain;
        h.assertTrue(ratio > 1.08 && ratio < 1.35, "loot with the clover: x" + ratio);
        h.succeed();
    }

    private static int steaks(GameTestHelper h, ServerPlayer killer) {
        LivingEntity cow = h.spawn(EntityTypes.COW, CENTER);
        cow.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(killer), 1000);
        int count = dropped(h, Items.BEEF);
        clear(h);
        return count;
    }

    // ---------- alchemy table and forge menus ----------

    private static ContainerLevelAccess station(GameTestHelper h, Block block) {
        h.setBlock(CENTER, block);
        return ContainerLevelAccess.create(h.getLevel(), h.absolutePos(CENTER));
    }

    @GameTest
    public void forgeCombinesLikeAnvil(GameTestHelper h) {
        ServerPlayer player = player(h, ItemStack.EMPTY);
        player.giveExperienceLevels(30);
        AnvilMenu anvil = new AnvilMenu(1, player.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(CENTER)));
        ForgeCombineMenu forge = new ForgeCombineMenu(2, player.getInventory(), station(h, LibriMod.FORGE));
        for (AnvilMenu menu : List.of(anvil, forge)) {
            menu.getSlot(0).set(new ItemStack(Items.DIAMOND_SWORD));
            menu.getSlot(1).set(with(h, Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 3));
            menu.setItemName("Dawn");
        }
        eq(h, anvil.getCost(), forge.getCost(), "same price as the anvil");
        h.assertTrue(ItemStack.matches(anvil.getSlot(2).getItem(), forge.getSlot(2).getItem()) && !forge.getSlot(2).getItem().isEmpty(), "same result as the anvil");
        h.assertTrue(forge.stillValid(player) && !anvil.stillValid(player), "the forge menu belongs to the forge");
        forge.getSlot(2).onTake(player, forge.getSlot(2).getItem());
        h.assertTrue(forge.getSlot(0).getItem().isEmpty() && forge.getSlot(1).getItem().isEmpty(), "taking the result spends the inputs");
        h.assertBlockPresent(LibriMod.FORGE, CENTER);
        h.succeed();
    }

    @GameTest
    public void forgeDisenchantsLikeGrindstone(GameTestHelper h) {
        ServerPlayer player = player(h, ItemStack.EMPTY);
        ForgeDisenchantMenu menu = new ForgeDisenchantMenu(1, player.getInventory(), station(h, LibriMod.FORGE));
        h.assertTrue(menu.stillValid(player), "the menu belongs to the forge");
        menu.getSlot(0).set(with(h, Items.DIAMOND_PICKAXE, Enchantments.EFFICIENCY, 4));
        h.assertTrue(menu.getSlot(2).getItem().is(Items.DIAMOND_PICKAXE) && !menu.getSlot(2).getItem().isEnchanted(), "enchantments are removed");
        menu.getSlot(1).set(new ItemStack(Items.BOOK));
        h.assertTrue(menu.getSlot(2).getItem().is(Items.ENCHANTED_BOOK), "with a book the enchantment moves onto it");
        h.succeed();
    }

    private static List<AlchemyRecipe> alchemyRecipes(GameTestHelper h) {
        return h.getLevel().getServer().getRecipeManager().getRecipes().stream().map(RecipeHolder::value)
                .filter(AlchemyRecipe.class::isInstance).map(AlchemyRecipe.class::cast).toList();
    }

    @GameTest
    public void everyEnchantmentIsCraftable(GameTestHelper h) {
        ServerPlayer player = player(h, ItemStack.EMPTY);
        List<AlchemyRecipe> recipes = alchemyRecipes(h);
        h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements()
                .filter(e -> List.of("minecraft", "libri").contains(e.key().identifier().getNamespace()))
                .forEach(e -> eq(h, 1L, recipes.stream().filter(r -> r.enchantment().is(e.key())).count(), "recipes of " + e.key().identifier()));
        eq(h, 64, recipes.size(), "recipe count");
        for (AlchemyRecipe recipe : recipes) {
            String name = recipe.enchantment().getRegisteredName();
            AlchemyTableMenu menu = new AlchemyTableMenu(1, player.getInventory(), station(h, LibriMod.ALCHEMY_TABLE));
            menu.getSlot(0).set(new ItemStack(Items.BOOK, 2));
            for (int i = 0; i < 4; i++) {
                // Reversed on purpose: the order must not matter.
                var part = recipe.ingredients().get(3 - i);
                ItemStack stack = new ItemStack(part.ingredient().items().findFirst().orElseThrow(), part.count());
                h.assertTrue(stack.getCount() <= stack.getMaxStackSize(), name + " asks for more " + stack + " than fits a slot");
                menu.getSlot(1 + i).set(stack);
            }
            ItemStack book = menu.getSlot(5).getItem();
            h.assertTrue(book.is(Items.ENCHANTED_BOOK), name + " makes no book");
            eq(h, 1, EnchantmentHelper.getEnchantmentsForCrafting(book).getLevel(recipe.enchantment()), name + " level");
            eq(h, recipe.cost(), menu.cost(), name + " price");
        }
        h.succeed();
    }

    @GameTest
    public void alchemyTableSpendsIngredientsAndLevels(GameTestHelper h) {
        ServerPlayer player = player(h, ItemStack.EMPTY);
        AlchemyTableMenu menu = new AlchemyTableMenu(1, player.getInventory(), station(h, LibriMod.ALCHEMY_TABLE));
        h.assertTrue(menu.stillValid(player), "the menu belongs to the table");
        h.assertTrue(!menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT)) && !menu.getSlot(5).mayPlace(new ItemStack(Items.BOOK)), "slot rules");
        menu.getSlot(0).set(new ItemStack(Items.BOOK, 3));
        menu.getSlot(1).set(new ItemStack(Items.SLIME_BALL, 9));
        menu.getSlot(2).set(new ItemStack(Items.STICK, 16));
        menu.getSlot(3).set(new ItemStack(Items.PISTON, 2));
        h.assertTrue(menu.getSlot(5).getItem().isEmpty(), "three ingredients are not enough");
        menu.getSlot(4).set(new ItemStack(Items.LAPIS_LAZULI, 3));
        h.assertTrue(menu.getSlot(5).getItem().isEmpty(), "too little lapis");
        menu.getSlot(4).set(new ItemStack(Items.LAPIS_LAZULI, 12));
        h.assertTrue(menu.getSlot(5).hasItem(), "Knockback");

        player.setExperienceLevels(3);
        h.assertTrue(!menu.getSlot(5).mayPickup(player), "4 levels are needed");
        h.assertTrue(menu.quickMoveStack(player, 5).isEmpty(), "shift-click must not bypass the price");
        player.setExperienceLevels(5);
        menu.clicked(5, 0, ContainerInput.QUICK_MOVE, player);
        eq(h, 1, carried(player, Items.ENCHANTED_BOOK), "5 levels pay for one book only");
        eq(h, 1, player.experienceLevel, "levels left");
        eq(h, 2, menu.getSlot(0).getItem().getCount(), "books left");
        eq(h, 5, menu.getSlot(1).getItem().getCount(), "slime left");
        eq(h, 8, menu.getSlot(2).getItem().getCount(), "sticks left");
        eq(h, 1, menu.getSlot(3).getItem().getCount(), "pistons left");
        eq(h, 8, menu.getSlot(4).getItem().getCount(), "lapis left");

        player.setExperienceLevels(10);
        menu.clicked(5, 0, ContainerInput.PICKUP, player);
        h.assertTrue(menu.getCarried().is(Items.ENCHANTED_BOOK) && player.experienceLevel == 6, "a normal click works too");
        h.assertTrue(menu.getSlot(5).getItem().isEmpty(), "nothing left to craft");
        menu.removed(player);
        eq(h, 4, carried(player, Items.LAPIS_LAZULI) + dropped(h, Items.LAPIS_LAZULI), "closing returns the rest");
        clear(h);
        h.succeed();
    }

    @GameTest
    public void stationsAndBeltsAreCraftable(GameTestHelper h) {
        for (String name : List.of("alchemy_table", "forge", "rune_altar", "wanderer_belt", "guard_belt", "keeper_belt", "guide")) {
            var key = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("libri", name));
            h.assertTrue(h.getLevel().getServer().getRecipeManager().byKey(key).isPresent(), "recipe of " + name);
        }
        h.succeed();
    }

    // ---------- savages, acheronite and the rune altar ----------

    private static InfectedSavage savage(GameTestHelper h, SavageKind kind, double x, double z) {
        InfectedSavage savage = ModSavages.TYPES.get(kind).create(h.getLevel(), EntitySpawnReason.EVENT);
        Vec3 pos = h.absoluteVec(new Vec3(x, 2, z));
        savage.snapTo(pos.x, pos.y, pos.z);
        h.getLevel().addFreshEntity(savage);
        return savage;
    }

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) {
            h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            if (x == 0 || z == 0 || x == 7 || z == 7) for (int y = 2; y < 5; y++) h.setBlock(new BlockPos(x, y, z), Blocks.GLASS);
        }
    }

    @GameTest(maxTicks = 300)
    public void savagesStrikeEachAtItsOwnTime(GameTestHelper h) {
        floor(h);
        LivingEntity victim = h.spawn(EntityTypes.IRON_GOLEM, new BlockPos(3, 2, 3));
        ((Mob) victim).setNoAi(true);
        List<InfectedSavage> group = java.util.Arrays.stream(SavageKind.values())
                .map(kind -> savage(h, kind, kind.ordinal() % 2 == 0 ? 1.7 : 6.3, kind.ordinal() < 2 ? 1.7 : 6.3)).toList();
        Set<Long> starts = new HashSet<>();
        h.onEachTick(() -> {
            victim.setHealth(Math.max(victim.getHealth(), 60));
            for (InfectedSavage savage : group) if (savage.attackAge() == 0) starts.add(h.getTick() * 10 + savage.kind.ordinal());
        });
        h.succeedWhen(() -> {
            for (SavageKind kind : SavageKind.values()) {
                h.assertTrue(starts.stream().anyMatch(start -> start % 10 == kind.ordinal()), kind + " never attacked");
            }
            h.assertTrue(victim.getHealth() < victim.getMaxHealth(), "nobody hurt the victim");
            h.assertTrue(starts.stream().map(start -> start / 10).distinct().count() >= 3, "the attacks are synchronous: " + starts);
            group.forEach(savage -> eq(h, savage.getMaxHealth(), savage.getHealth(), "savages must not hurt each other"));
        });
    }

    @GameTest
    public void shieldStopsBlowsFromTheFront(GameTestHelper h) {
        float[] lost = new float[2];
        for (int side = 0; side < 2; side++) {
            InfectedSavage savage = savage(h, SavageKind.SHIELD, 3.5, 3.5);
            savage.setYBodyRot(0); // looks to +z
            Zombie attacker = EntityTypes.ZOMBIE.create(h.getLevel(), EntitySpawnReason.EVENT);
            attacker.snapTo(savage.getX(), savage.getY(), savage.getZ() + (side == 0 ? 2 : -2));
            savage.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(attacker), 10);
            lost[side] = savage.getMaxHealth() - savage.getHealth();
            savage.discard();
        }
        h.assertTrue(lost[0] > 0 && lost[0] < lost[1] * 0.5f, "front " + lost[0] + ", back " + lost[1]);
        h.succeed();
    }

    @GameTest
    public void savagesDropAcheronite(GameTestHelper h) {
        ServerPlayer player = player(h, new ItemStack(Items.DIAMOND_SWORD));
        for (SavageKind kind : SavageKind.values()) {
            clear(h);
            for (int i = 0; i < 40; i++) kill(h, player, savage(h, kind, 3.5, 3.5));
            int count = dropped(h, LibriMod.ACHERONITE);
            int low = kind == SavageKind.SHIELD ? 60 : kind == SavageKind.SMALL ? 8 : 20, high = kind == SavageKind.SHIELD ? 100 : kind == SavageKind.SMALL ? 32 : 60;
            h.assertTrue(count >= low && count <= high, kind + " dropped " + count + " from 40");
            eq(h, ModSavages.TYPES.get(kind), net.minecraft.world.item.SpawnEggItem.getType(new ItemStack(ModSavages.SPAWN_EGGS.get(kind))), "egg of " + kind);
        }
        clear(h);
        h.succeed();
    }

    @GameTest(maxTicks = 80)
    public void savageBodyStaysForItsAnimation(GameTestHelper h) {
        floor(h);
        InfectedSavage savage = savage(h, SavageKind.CLUB, 3.5, 3.5);
        kill(h, player(h, ItemStack.EMPTY), savage);
        h.runAfterDelay(InfectedSavage.DEATH_TICKS - 6, () -> h.assertTrue(!savage.isRemoved(), "the body vanished too early"));
        h.runAfterDelay(InfectedSavage.DEATH_TICKS + 6, () -> {
            h.assertTrue(savage.isRemoved(), "the body must vanish");
            clear(h);
            h.succeed();
        });
    }

    @GameTest
    public void groupsGrowTowardsTheMeteorite(GameTestHelper h) {
        var random = h.getLevel().getRandom();
        for (double[] expected : new double[][] {{Double.MAX_VALUE, 7, 8}, {2500, 7, 8}, {1500, 9, 10}, {1000, 12, 14}, {500, 15, 18}, {0, 20, 24}}) {
            for (int i = 0; i < 200; i++) {
                int size = SavageGroups.size(com.libri.meteorite.MeteoriteSize.GREAT, expected[0], random);
                h.assertTrue(size >= expected[1] && size <= expected[2], size + " savages at " + expected[0]);
            }
        }
        h.succeed();
    }

    @GameTest
    public void runeAltarRaisesBooks(GameTestHelper h) {
        ServerPlayer player = player(h, ItemStack.EMPTY);
        RuneAltarMenu menu = new RuneAltarMenu(1, player.getInventory(), station(h, LibriMod.RUNE_ALTAR));
        h.assertTrue(menu.stillValid(player), "the menu belongs to the altar");
        eq(h, 39, menu.slots.size(), "three slots and the inventory");
        for (ItemStack wrong : List.of(new ItemStack(Items.BOOK), with(h, Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 1),
                with(h, Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 1, Enchantments.LOOTING, 1), with(h, Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 255))) {
            h.assertTrue(!menu.getSlot(0).mayPlace(wrong), wrong + " cannot be raised");
        }
        h.assertTrue(!menu.getSlot(1).mayPlace(new ItemStack(Items.AMETHYST_SHARD)) && menu.getSlot(1).mayPlace(new ItemStack(LibriMod.ACHERONITE)), "only acheronite");

        h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().forEach(any -> {
            ItemStack book = EnchantmentHelper.createBook(new EnchantmentInstance(any, 1));
            boolean raisable = ModEnchantmentHelper.isModEnchantment(any)
                    ? List.of("wisdom", "lava_walker", "swift_strike", "sacrifice", "smelting_speed", "fuel_efficiency", "phoenix").contains(any.key().identifier().getPath())
                    : any.value().getMaxLevel() > 1;
            eq(h, raisable, menu.getSlot(0).mayPlace(book), any.key().identifier() + " can be raised");
        });

        menu.getSlot(0).set(with(h, Items.ENCHANTED_BOOK, ModEnchantments.WISDOM, 1));
        menu.getSlot(1).set(new ItemStack(LibriMod.ACHERONITE));
        h.assertTrue(menu.getSlot(2).getItem().isEmpty() && menu.shardCost() == 2 && menu.experienceCost() == 2, "one shard is not enough");
        menu.getSlot(1).set(new ItemStack(LibriMod.ACHERONITE, 9));
        player.setExperienceLevels(1);
        h.assertTrue(menu.quickMoveStack(player, 2).isEmpty(), "too little experience");
        player.setExperienceLevels(10);
        menu.clicked(2, 0, ContainerInput.PICKUP, player);
        ItemStack book = menu.getCarried();
        eq(h, 2, ModEnchantmentHelper.getLevel(ModEnchantments.WISDOM, book), "level");
        eq(h, ModEnchantmentHelper.BOOK_MODEL_ID, book.get(DataComponents.ITEM_MODEL), "book model");
        h.assertTrue(player.experienceLevel == 8 && menu.getSlot(1).getItem().getCount() == 7 && !menu.getSlot(0).hasItem() && !menu.getSlot(2).hasItem(), "price");

        // far beyond the vanilla limit; every step must fit one stack of shards
        player.setExperienceLevels(100000);
        book = with(h, Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 1);
        int spent = 0;
        for (int level = 1; level < 255; level++) {
            menu.getSlot(0).set(book);
            menu.getSlot(1).set(new ItemStack(LibriMod.ACHERONITE, 64));
            if (level < 10) spent += menu.shardCost();
            menu.setCarried(ItemStack.EMPTY);
            menu.clicked(2, 0, ContainerInput.PICKUP, player);
            book = menu.getCarried();
            eq(h, level + 1, ModEnchantmentHelper.getLevel(Enchantments.SHARPNESS, book), "level");
        }
        eq(h, 210, spent, "shards up to the tenth level");
        menu.setCarried(ItemStack.EMPTY);
        menu.removed(player);
        clear(h);
        h.succeed();
    }

    @GameTest
    public void anvilKeepsLevelsButNeverRaisesThem(GameTestHelper h) {
        ServerPlayer player = player(h, ItemStack.EMPTY);
        player.setExperienceLevels(1000);
        AnvilMenu menu = new AnvilMenu(1, player.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(CENTER)));
        int[][] cases = {{3, 3, -1}, {2, 4, 4}, {4, 2, -1}, {0, 5, 5}, {0, 37, 37}, {37, 5, -1}, {12, 40, 40}, {255, 255, -1}};
        for (int[] c : cases) {
            menu.getSlot(0).set(c[0] == 0 ? new ItemStack(Items.DIAMOND_SWORD) : with(h, Items.DIAMOND_SWORD, Enchantments.SHARPNESS, c[0]));
            menu.getSlot(1).set(with(h, Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, c[1]));
            ItemStack out = menu.getSlot(2).getItem();
            eq(h, c[2], out.isEmpty() ? -1 : ModEnchantmentHelper.getLevel(Enchantments.SHARPNESS, out), c[0] + " with " + c[1]);
        }
        menu.getSlot(0).set(new ItemStack(Items.DIAMOND_PICKAXE));
        menu.getSlot(1).set(with(h, Items.ENCHANTED_BOOK, ModEnchantments.CRUSHER, 3));
        eq(h, 3, ModEnchantmentHelper.getLevel(ModEnchantments.CRUSHER, menu.getSlot(2).getItem()), "raised single-level enchantment");
        eq(h, 5, ench(h, Enchantments.SHARPNESS).value().getMaxLevel(), "vanilla maximum");
        String name = Enchantment.getFullname(ench(h, Enchantments.SHARPNESS), 37).getString();
        h.assertTrue(name.endsWith(" 37"), "name of a high level: " + name);
        h.succeed();
    }

    /** Every page must have its texts in all languages, an existing advancement and a true crafting recipe. */
    @GameTest
    public void guidePagesAreComplete(GameTestHelper h) throws java.io.IOException {
        var server = h.getLevel().getServer();
        List<String> keys = new ArrayList<>(List.of("item.libri.guide", "gui.libri.guide.new_entry", "guide.libri.locked", "guide.libri.stats", "guide.libri.levels.row",
                "guide.libri.hint.slay", "guide.libri.charm.raisable", "guide.libri.charm.single", "guide.libri.hint." + Guide.CHARMS_UNLOCK,
                "guide.libri.hint.gem", "guide.libri.gem.place", "gem.libri.raw", "gem.libri.reserve", "key.libri.gem", "gem.libri.flawless", "message.libri.home", "message.libri.home.far"));
        for (Gem.Rank rank : Gem.Rank.values()) keys.add("gem.libri.rank." + rank.name().toLowerCase(java.util.Locale.ROOT));
        for (GemKind kind : GemKind.values()) keys.add("gem.libri.kind." + kind.id);
        for (Guide.Section section : Guide.Section.values()) keys.add(section.key());
        for (Guide.Entry entry : Guide.entries()) {
            keys.add(entry.title());
            if (entry.gem() != null) {
                h.assertTrue(server.getAdvancements().get(libri(entry.unlock())) != null, "no advancement " + entry.unlock());
                for (GemKind kind : GemKind.values()) keys.add("gem.libri." + entry.id() + "." + kind.id);
                continue;
            }
            if (entry.savage() == null) {
                keys.add(entry.text());
            } else {
                keys.add("guide.libri." + entry.id() + ".note");
                keys.add("guide.libri." + entry.id() + ".lore");
                h.assertTrue(server.getAdvancements().get(libri("book/slain_" + entry.savage().id)) != null, "kill of " + entry.id());
            }
            if (entry.unlock() != null) {
                keys.add(entry.hint());
                h.assertTrue(server.getAdvancements().get(libri(entry.unlock())) != null, "no advancement " + entry.unlock());
            }
            if (!entry.grid().isEmpty()) {
                eq(h, 9, entry.grid().size(), "cells of " + entry.id());
                var input = CraftingInput.of(3, 3, entry.grid().stream().map(item -> item == null ? ItemStack.EMPTY : new ItemStack(item)).toList());
                var recipe = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel());
                h.assertTrue(recipe.isPresent() && recipe.get().value().assemble(input).is(entry.icon()), "the picture of " + entry.id() + " must be craftable");
            }
        }
        int shown = 0;
        for (var advancement : server.getAdvancements().getAllAdvancements()) {
            if (!advancement.id().getNamespace().equals("libri")) continue;
            boolean hidden = advancement.id().getPath().startsWith("book/");
            eq(h, hidden, advancement.value().display().isEmpty(), "display of " + advancement.id());
            if (hidden) continue;
            shown++;
            keys.add("advancements.libri." + advancement.id().getPath() + ".title");
            keys.add("advancements.libri." + advancement.id().getPath() + ".description");
        }
        eq(h, 21, shown, "advancements in the tab");
        for (String language : List.of("ru_ru", "en_us", "uk_ua")) {
            try (var stream = LibriMod.class.getResourceAsStream("/assets/libri/lang/" + language + ".json")) {
                var texts = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                for (String key : keys) h.assertTrue(texts.has(key), language + " has no " + key);
            }
        }
        h.succeed();
    }

    /** Playing through the mod must complete the advancements one by one. */
    @GameTest
    public void advancementsFollowTheGame(GameTestHelper h) {
        // a FakePlayer never completes advancements
        ServerPlayer player = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), new GameProfile(UUID.randomUUID(), "libri_learner"), net.minecraft.server.level.ClientInformation.createDefault());
        player.connection = player(h, ItemStack.EMPTY).connection;
        player.snapTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5)));
        gains(h, player, LibriMod.ALCHEMY_TABLE_ITEM, "alchemy_table");
        gains(h, player, LibriMod.FORGE_ITEM, "forge");
        gains(h, player, ModArtifacts.TIDE_RING, "first_artifact");
        gains(h, player, ModArtifacts.ANGEL_RING, "angel_ring");
        gains(h, player, ModArtifacts.WANDERER_BELT, "belt");
        gains(h, player, ModArtifacts.GUARD_BELT, "guard_belt");
        gains(h, player, ModArtifacts.KEEPER_BELT, "keeper_belt");
        gains(h, player, LibriMod.ACHERONITE, "acheronite");
        gains(h, player, LibriMod.RUNE_ALTAR_ITEM, "rune_altar");
        for (Item artifact : ModArtifacts.artifacts()) {
            h.assertTrue(!done(player, "all_artifacts") || artifact == null, "not all artifacts yet");
            CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), new ItemStack(artifact));
        }
        h.assertTrue(done(player, "all_artifacts"), "all artifacts");

        AlchemyTableMenu table = new AlchemyTableMenu(1, player.getInventory(), station(h, LibriMod.ALCHEMY_TABLE));
        table.getSlot(0).set(new ItemStack(Items.BOOK));
        table.getSlot(1).set(new ItemStack(Items.SLIME_BALL, 4));
        table.getSlot(2).set(new ItemStack(Items.STICK, 8));
        table.getSlot(3).set(new ItemStack(Items.PISTON));
        table.getSlot(4).set(new ItemStack(Items.LAPIS_LAZULI, 4));
        player.setExperienceLevels(100);
        table.clicked(5, 0, ContainerInput.PICKUP, player);
        h.assertTrue(done(player, "first_book") && !done(player, "raised") && !done(player, "all_books"), "a book from the table");
        for (Identifier id : h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElementIds().map(ResourceKey::identifier).toList()) {
            if (id.getNamespace().equals("libri")) {
                CriteriaTriggers.ENCHANTED_ITEM.trigger(player, with(h, Items.ENCHANTED_BOOK, ResourceKey.create(Registries.ENCHANTMENT, id), 1), 1);
            }
        }
        h.assertTrue(done(player, "all_books"), "all 21 books");

        RuneAltarMenu altar = new RuneAltarMenu(1, player.getInventory(), station(h, LibriMod.RUNE_ALTAR));
        for (int level : new int[] {1, 9}) {
            altar.getSlot(0).set(with(h, Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, level));
            altar.getSlot(1).set(new ItemStack(LibriMod.ACHERONITE, 64));
            altar.setCarried(ItemStack.EMPTY);
            h.assertTrue(!done(player, level == 1 ? "raised" : "level_ten"), "not before the step from " + level);
            altar.clicked(2, 0, ContainerInput.PICKUP, player);
            h.assertTrue(done(player, level == 1 ? "raised" : "level_ten"), "the step from " + level);
        }

        for (SavageKind kind : SavageKind.values()) {
            h.assertTrue(!done(player, "book/met_" + kind.id) && !done(player, "all_savages"), "not met yet: " + kind);
            InfectedSavage savage = savage(h, kind, 3.5, 3.5);
            savage.hurtServer(h.getLevel(), player.damageSources().playerAttack(player), 1);
            h.assertTrue(done(player, "book/met_" + kind.id) && !done(player, "book/slain_" + kind.id), "a wound is a meeting: " + kind);
            kill(h, player, savage);
            h.assertTrue(done(player, "book/slain_" + kind.id) && done(player, "savage"), "victory over " + kind);
        }
        h.assertTrue(done(player, "all_savages"), "all four savages");
        h.assertTrue(Guide.progress(player).containsAll(List.of("alchemy_table", "level_ten", "book/slain_small")), "the book sees the progress");
        player.getInventory().clearContent();
        clear(h);
        h.succeed();
    }

    private static void gains(GameTestHelper h, ServerPlayer player, Item item, String advancement) {
        h.assertTrue(!done(player, advancement), advancement + " came too early");
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), new ItemStack(item));
        h.assertTrue(done(player, advancement), advancement);
    }

    private static boolean done(ServerPlayer player, String advancement) {
        var holder = player.level().getServer().getAdvancements().get(libri(advancement));
        return player.getAdvancements().getOrStartProgress(holder).isDone();
    }

    private static Identifier libri(String path) {
        return Identifier.fromNamespaceAndPath("libri", path);
    }

    private static void near(GameTestHelper h, float expected, float actual, String what) {
        h.assertTrue(Math.abs(expected - actual) < 0.01f, what + ": expected " + expected + ", got " + actual);
    }
}
