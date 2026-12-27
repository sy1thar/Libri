package com.libri.test;

import com.libri.LibriMod;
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
            Map.entry(ModEnchantments.SWIFT_STRIKE, 2), Map.entry(ModEnchantments.SACRIFICE, 2),
            Map.entry(ModEnchantments.WISDOM, 3), Map.entry(ModEnchantments.PARALYSIS, 1),
            Map.entry(ModEnchantments.HUSH, 1), Map.entry(ModEnchantments.SNOW_WALKER, 1),
            Map.entry(ModEnchantments.NIGHT_VISION, 1), Map.entry(ModEnchantments.LAVA_WALKER, 2),
            Map.entry(ModEnchantments.SOULBOUND, 1), Map.entry(ModEnchantments.SMELTING_SPEED, 5),
            Map.entry(ModEnchantments.FUEL_EFFICIENCY, 5));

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
            h.assertTrue(holder.is(EnchantmentTags.TRADEABLE), name + " must be tradeable");
            boolean treasure = holder.is(EnchantmentTags.TREASURE);
            h.assertTrue(treasure != holder.is(tag("non_treasure")), name + " must be either treasure or non-treasure");
            h.assertTrue(treasure != holder.is(tag("in_enchanting_table")), name + " treasure must not be in the enchanting table");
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

    @GameTest
    public void chestLoot(GameTestHelper h) {
        int dungeon = 0;
        Set<ResourceKey<Enchantment>> kinds = new HashSet<>();
        int soulboundInDungeon = 0;
        int soulboundInCity = 0;
        for (int i = 0; i < 1500; i++) {
            for (ItemStack stack : chest(h, "chests/simple_dungeon")) {
                h.assertTrue(!stack.is(Items.ENCHANTED_BOOK) || !EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty(), "empty enchanted book in a chest");
                if (!ModEnchantmentHelper.hasModEnchantment(stack)) continue;
                dungeon++;
                EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet().forEach(e -> e.unwrapKey().ifPresent(kinds::add));
                if (ModEnchantmentHelper.getLevel(ModEnchantments.SOULBOUND, stack) > 0) soulboundInDungeon++;
            }
            for (ItemStack stack : chest(h, "chests/ancient_city")) {
                if (stack.is(Items.ENCHANTED_BOOK) && ModEnchantmentHelper.getLevel(ModEnchantments.SOULBOUND, stack) > 0) soulboundInCity++;
            }
        }
        h.assertTrue(dungeon > 180, "dungeon chests must contain Libri books, got " + dungeon);
        for (ResourceKey<Enchantment> key : MAX_LEVELS.keySet()) {
            h.assertTrue(key == ModEnchantments.SOULBOUND || kinds.contains(key), "dungeons never contain " + key.identifier());
        }
        eq(h, 0, soulboundInDungeon, "Soulbound books in dungeons");
        h.assertTrue(soulboundInCity > 30, "ancient city must contain Soulbound, got " + soulboundInCity);
        h.succeed();
    }

    private static List<ItemStack> chest(GameTestHelper h, String table) {
        LootTable loot = h.getLevel().getServer().reloadableRegistries()
                .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace(table)));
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
    public void angelRingIsFoundOnlyInNetherChests(GameTestHelper h) {
        int bastion = 0;
        int dungeon = 0;
        for (int i = 0; i < 1500; i++) {
            bastion += (int) chest(h, "chests/bastion_treasure").stream().filter(s -> s.is(LibriMod.ANGEL_RING)).count();
            dungeon += (int) chest(h, "chests/simple_dungeon").stream().filter(s -> s.is(LibriMod.ANGEL_RING)).count();
        }
        h.assertTrue(bastion > 25 && dungeon == 0, "Angel Rings: bastion " + bastion + ", dungeon " + dungeon);
        h.succeed();
    }
}
