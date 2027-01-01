package com.libri.test;

import com.libri.LibriMod;
import com.libri.gem.Gem;
import com.libri.gem.GemKind;
import com.libri.gem.GemMining;
import com.libri.gem.GemPerks;
import com.libri.gem.ModGems;
import com.libri.gem.Sockets;
import com.libri.menu.ForgeGemsMenu;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.UUID;

/** Gemstones: cutting, sockets and what the common stones do. */
public class GemGameTests {
    private static final BlockPos CENTER = new BlockPos(3, 3, 3);

    static ItemStack gear(Item item, Item... stones) {
        ItemStack stack = new ItemStack(item);
        if (stones.length > 0) stack.set(ModGems.SOCKETS, new Sockets(Arrays.asList(stones)));
        return stack;
    }

    static ServerPlayer player(GameTestHelper h, ItemStack hand, Item... chestStones) {
        ServerPlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "libri_gems")) {
            @Override
            public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
                return false;
            }
        };
        Vec3 pos = Vec3.atBottomCenterOf(h.absolutePos(CENTER));
        player.setPos(pos.x, pos.y, pos.z);
        player.setGameMode(GameType.SURVIVAL);
        player.setOnGround(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, hand);
        if (chestStones.length > 0) player.setItemSlot(EquipmentSlot.CHEST, gear(Items.ELYTRA, chestStones)); // no armor points
        return player;
    }

    static float hit(GameTestHelper h, ServerPlayer player, LivingEntity victim, float amount) {
        victim.damageCooldownTime = 0;
        float before = victim.getHealth();
        victim.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(player), amount);
        return before - victim.getHealth();
    }

    static LivingEntity golem(GameTestHelper h) {
        LivingEntity golem = h.spawn(EntityTypes.IRON_GOLEM, CENTER.east(2));
        golem.setNoGravity(true);
        return golem;
    }

    static Zombie zombie(GameTestHelper h, BlockPos pos) {
        Zombie zombie = h.spawn(EntityTypes.ZOMBIE, pos);
        zombie.setNoAi(true);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0);
        return zombie;
    }

    static float hurt(ServerPlayer player, DamageSource source, float amount) {
        player.setHealth(player.getMaxHealth());
        player.damageCooldownTime = 0;
        float before = player.getHealth();
        player.hurtServer(player.level(), source, amount);
        return before - player.getHealth();
    }

    static void near(GameTestHelper h, double expected, double actual, String what) {
        h.assertTrue(Math.abs(expected - actual) < 0.02, what + ": expected " + expected + ", got " + actual);
    }

    static int dropped(GameTestHelper h, Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(CENTER)).inflate(8)).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    static void done(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(Entity.class, new AABB(h.absolutePos(CENTER)).inflate(8), e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
        h.succeed();
    }

    static boolean isAir(GameTestHelper h, BlockPos pos) {
        return h.getLevel().getBlockState(h.absolutePos(pos)).isAir();
    }

    static void mine(GameTestHelper h, ServerPlayer player, BlockPos pos) {
        h.assertTrue(player.gameMode.destroyBlock(h.absolutePos(pos)), "the block must break");
    }

    // ---- forge ----

    @GameTest
    public void forgeOpensSocketsAndSetsStones(GameTestHelper h) {
        h.setBlock(CENTER, LibriMod.FORGE);
        ServerPlayer player = player(h, ItemStack.EMPTY);
        ForgeGemsMenu menu = new ForgeGemsMenu(1, player.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(CENTER)));
        for (Item gear : new Item[]{Items.DIAMOND_SWORD, Items.IRON_PICKAXE, Items.BOW, Items.LEATHER_BOOTS, Items.MACE}) {
            h.assertTrue(menu.getSlot(0).mayPlace(new ItemStack(gear)), gear + " is gear");
        }
        for (Item other : new Item[]{Items.EMERALD, Items.BOOK, Items.STICK, Items.CARVED_PUMPKIN}) {
            h.assertTrue(!menu.getSlot(0).mayPlace(new ItemStack(other)), other + " is not gear");
        }
        menu.getSlot(0).set(new ItemStack(Items.DIAMOND_SWORD));
        h.assertTrue(!menu.getSlot(1).mayPlace(new ItemStack(ModGems.cut(Gem.RUBY))), "a closed socket takes nothing");
        h.assertTrue(!menu.clickMenuButton(player, 0), "no acheronite, no socket");
        player.getInventory().setItem(9, new ItemStack(LibriMod.ACHERONITE, 50));
        h.assertTrue(menu.clickMenuButton(player, 0) && menu.clickMenuButton(player, 0) && menu.clickMenuButton(player, 0), "three sockets");
        near(h, 50 - 4 - 12 - 32, player.getInventory().getItem(9).getCount(), "acheronite left");
        h.assertTrue(!menu.clickMenuButton(player, 0) && menu.openSockets() == 3, "there is no fourth socket");
        h.assertTrue(!menu.getSlot(1).mayPlace(new ItemStack(ModGems.raw(Gem.RUBY))), "a raw stone does not fit");

        player.getInventory().setItem(10, new ItemStack(ModGems.cut(Gem.RUBY), 2));
        menu.quickMoveStack(player, 6 + 1);
        h.assertTrue(menu.getSlot(1).getItem().is(ModGems.cut(Gem.RUBY)) && !menu.getSlot(2).hasItem(), "shift-click sets one stone only");
        near(h, 1, GemPerks.power(menu.gear(), Gem.RUBY, GemKind.WEAPON), "power of the cut stone");
        h.assertTrue(!menu.getSlot(2).mayPlace(new ItemStack(ModGems.flawless(Gem.RUBY))), "the same stone twice");

        h.assertTrue(!menu.getSlot(1).mayPickup(player), "taking out costs levels");
        player.giveExperienceLevels(10);
        menu.quickMoveStack(player, 1);
        near(h, 10 - Gem.RUBY.rank.removeCost, player.experienceLevel, "levels after taking out");
        near(h, 0, GemPerks.power(menu.gear(), Gem.RUBY, GemKind.WEAPON), "power without the stone");
        h.assertTrue(menu.openSockets() == 3, "the sockets stay open");
        menu.getSlot(2).set(new ItemStack(ModGems.flawless(Gem.ONYX)));
        menu.removed(player);
        int swords = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Items.DIAMOND_SWORD)) {
                swords++;
                near(h, 1.5, GemPerks.power(stack, Gem.ONYX, GemKind.WEAPON), "the stone leaves with the sword");
            }
            h.assertTrue(!stack.is(ModGems.flawless(Gem.ONYX)), "the stone must not be doubled");
        }
        near(h, 1, swords + dropped(h, Items.DIAMOND_SWORD), "swords");
        done(h);
    }

    @GameTest
    public void forgeCutsStones(GameTestHelper h) {
        h.setBlock(CENTER, LibriMod.FORGE);
        for (Gem gem : Gem.values()) {
            ServerPlayer player = player(h, ItemStack.EMPTY);
            ForgeGemsMenu menu = new ForgeGemsMenu(1, player.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(CENTER)));
            menu.getSlot(4).set(new ItemStack(ModGems.raw(gem), 3));
            h.assertTrue(menu.getSlot(5).getItem().is(ModGems.cut(gem)) && !menu.getSlot(5).mayPickup(player), "cutting costs levels");
            player.giveExperienceLevels(gem.rank.cutCost * 3 + gem.rank.flawlessCost);
            for (int i = 0; i < 3; i++) menu.quickMoveStack(player, 5);
            near(h, gem.rank.flawlessCost, player.experienceLevel, "levels after cutting " + gem);
            h.assertTrue(player.getInventory().countItem(ModGems.cut(gem)) == 3 && !menu.getSlot(4).hasItem(), "three cut stones of " + gem);
            menu.getSlot(4).set(new ItemStack(ModGems.cut(gem), 2));
            h.assertTrue(!menu.getSlot(5).hasItem(), "two stones are not enough");
            menu.getSlot(4).set(new ItemStack(ModGems.cut(gem), 3));
            menu.quickMoveStack(player, 5);
            h.assertTrue(player.experienceLevel == 0 && player.getInventory().countItem(ModGems.flawless(gem)) == 1, "a flawless " + gem);
        }
        done(h);
    }

    @GameTest
    public void oresDropRawStones(GameTestHelper h) {
        for (Gem gem : Gem.values()) {
            boolean hard = gem == Gem.RUBY || gem == Gem.ONYX || gem.rank == Gem.Rank.LEGENDARY;
            ServerPlayer player = player(h, new ItemStack(hard ? Items.DIAMOND_PICKAXE : Items.IRON_PICKAXE));
            h.setBlock(CENTER.above(), ModGems.ore(gem));
            mine(h, player, CENTER.above());
            h.assertTrue(dropped(h, ModGems.raw(gem)) >= 1, gem + " ore must drop the stone");
            ItemStack weak = new ItemStack(hard ? Items.IRON_PICKAXE : Items.STONE_PICKAXE);
            h.assertTrue(!weak.isCorrectToolForDrops(ModGems.ore(gem).defaultBlockState()), gem + " ore asks for a better pickaxe");
        }
        done(h);
    }

    // ---- weapons ----

    @GameTest
    public void weaponStonesAddDamage(GameTestHelper h) {
        ServerPlayer plain = player(h, gear(Items.STICK));
        LivingEntity golem = golem(h);
        near(h, 10, hit(h, plain, golem, 10), "without stones");

        ServerPlayer ruby = player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.RUBY)));
        golem.setHealth(100);
        hit(h, ruby, golem, 10);
        near(h, 11, hit(h, ruby, golem, 10), "ruby, second hit");
        near(h, 12, hit(h, ruby, golem, 10), "ruby, third hit");

        // a stronger victim: 100 against 20 health
        golem.setHealth(100);
        near(h, 12.5, hit(h, player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.CARNELIAN))), golem, 10), "carnelian");
        golem.setHealth(100);
        near(h, 13.75, hit(h, player(h, gear(Items.DIAMOND_SWORD, ModGems.flawless(Gem.CARNELIAN))), golem, 10), "flawless carnelian");
        near(h, 15, hit(h, player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.JADE))), golem, 10), "jade after a pause");
        ServerPlayer runner = player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.TURQUOISE)));
        runner.setSprinting(true);
        near(h, 15, hit(h, runner, golem, 10), "turquoise while running");
        golem.setHealth(100);
        golem.igniteForSeconds(5);
        near(h, 13, hit(h, player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.PYROPE))), golem, 10), "pyrope against fire");
        golem.clearFire();

        golem.getAttribute(Attributes.ARMOR).setBaseValue(20);
        golem.setHealth(100);
        float held = 10 - hit(h, plain, golem, 10);
        h.assertTrue(held > 1, "armor must hold something back");
        near(h, 10 - held / 2, hit(h, player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.ONYX))), golem, 10), "onyx");
        ServerPlayer agate = player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.AGATE)));
        for (int i = 0; i < 9; i++) {
            golem.setHealth(100);
            hit(h, agate, golem, 1);
        }
        near(h, 14, golem.getAttributeValue(Attributes.ARMOR), "agate takes 6 armor at most");
        done(h);
    }

    @GameTest
    public void weaponStonesLeaveEffects(GameTestHelper h) {
        LivingEntity golem = golem(h);
        ServerPlayer player = player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.PERIDOT), ModGems.cut(Gem.AMBER), ModGems.cut(Gem.GALENA)));
        for (int i = 1; i <= 4; i++) {
            golem.setHealth(100);
            h.assertTrue(!golem.hasEffect(MobEffects.SLOWNESS), "amber waits for the fourth hit");
            hit(h, player, golem, 1);
        }
        h.assertTrue(golem.hasEffect(MobEffects.SLOWNESS), "amber pins the victim");
        h.assertTrue(GemPerks.cannotTeleport(golem) && golem.getAttributeValue(Attributes.JUMP_STRENGTH) == 0, "galena keeps it on the ground");
        Zombie spider = zombie(h, CENTER.west(2)); // undead are immune to poison, so only the wave is checked on it
        hit(h, player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.RHODONITE))), spider, 1);
        LivingEntity cow = h.spawn(EntityTypes.COW, CENTER.north(2));
        hit(h, player, cow, 1);
        h.assertTrue(cow.hasEffect(MobEffects.POISON), "peridot poisons");
        ServerPlayer wave = player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.AQUAMARINE)));
        wave.setYRot(90); // to the west, where the zombie is
        spider.setDeltaMovement(Vec3.ZERO);
        hit(h, wave, spider, 1);
        h.assertTrue(spider.getDeltaMovement().x < -0.6, "aquamarine pushes away: " + spider.getDeltaMovement());
        done(h);
    }

    /** Opal strikes again a second later, garnet three times in three seconds. */
    @GameTest(maxTicks = 120)
    public void opalEchoesAndGarnetBleeds(GameTestHelper h) {
        LivingEntity first = golem(h);
        LivingEntity second = h.spawn(EntityTypes.IRON_GOLEM, CENTER.west(2));
        second.setNoGravity(true);
        hit(h, player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.OPAL))), first, 10);
        hit(h, player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.GARNET))), second, 10);
        near(h, 90, first.getHealth(), "the hit itself");
        h.runAfterDelay(25, () -> near(h, 86, first.getHealth(), "opal repeats 40%"));
        h.runAfterDelay(70, () -> {
            near(h, 86, first.getHealth(), "opal repeats once");
            near(h, 87, second.getHealth(), "garnet bleeds for 3");
            done(h);
        });
    }

    @GameTest
    public void malachiteDoublesAnimalLoot(GameTestHelper h) {
        ServerPlayer player = player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.MALACHITE)));
        for (int i = 0; i < 20; i++) hit(h, player, h.spawn(EntityTypes.CHICKEN, CENTER), 100);
        near(h, 40, dropped(h, Items.CHICKEN), "chicken from 20 birds");
        done(h);
    }

    // ---- armor ----

    @GameTest
    public void armorStonesStopDamage(GameTestHelper h) {
        Zombie zombie = zombie(h, CENTER.east(2));
        DamageSource bite = h.getLevel().damageSources().mobAttack(zombie);
        near(h, 15, hurt(player(h, ItemStack.EMPTY), bite, 15), "without stones");
        near(h, 8, hurt(player(h, ItemStack.EMPTY, ModGems.cut(Gem.ONYX)), bite, 15), "onyx");

        ServerPlayer agate = player(h, ItemStack.EMPTY, ModGems.cut(Gem.AGATE));
        near(h, 0, hurt(agate, bite, 15), "agate stops the first hit");
        near(h, 15, hurt(agate, bite, 15), "agate needs time");

        ServerPlayer opal = player(h, ItemStack.EMPTY, ModGems.cut(Gem.OPAL));
        near(h, 0, hurt(opal, bite, 6), "opal stops the hit");
        near(h, 14, zombie.getHealth(), "opal sends it back");

        ServerPlayer pyrope = player(h, ItemStack.EMPTY, ModGems.cut(Gem.PYROPE), ModGems.cut(Gem.AMBER));
        hurt(pyrope, bite, 2);
        h.assertTrue(zombie.isOnFire() && zombie.hasEffect(MobEffects.SLOWNESS), "pyrope burns, amber slows");

        ServerPlayer carnelian = player(h, ItemStack.EMPTY, ModGems.cut(Gem.CARNELIAN));
        near(h, 10, hurt(carnelian, bite, 10), "carnelian against one");
        zombie(h, CENTER.west(2));
        zombie(h, CENTER.north(2));
        near(h, 7.5, hurt(carnelian, bite, 10), "carnelian against three");

        ServerPlayer peridot = player(h, ItemStack.EMPTY, ModGems.cut(Gem.PERIDOT));
        h.assertTrue(!peridot.addEffect(new MobEffectInstance(MobEffects.POISON, 100)) && peridot.addEffect(new MobEffectInstance(MobEffects.HASTE, 100)), "no poison");

        ServerPlayer hematite = player(h, ItemStack.EMPTY, ModGems.cut(Gem.HEMATITE));
        float before = zombie.getHealth();
        h.assertTrue(!hematite.causeFallDamage(8, 1, h.getLevel().damageSources().fall()) && hematite.getHealth() == 20, "hematite passes the fall on");
        near(h, before - 5, zombie.getHealth(), "the enemy takes the fall");
        done(h);
    }

    @GameTest
    public void armorStonesHelp(GameTestHelper h) {
        ServerPlayer ruby = player(h, gear(Items.DIAMOND_SWORD), ModGems.cut(Gem.RUBY));
        GemPerks.tick(ruby);
        hit(h, ruby, zombie(h, CENTER), 100);
        near(h, 4, ruby.getAbsorptionAmount(), "ruby, a kill");

        ServerPlayer turquoise = player(h, ItemStack.EMPTY, ModGems.cut(Gem.TURQUOISE));
        h.setBlock(CENTER.below(), Blocks.DIRT_PATH);
        turquoise.setOnGround(true);
        GemPerks.tick(turquoise);
        near(h, 0.12, turquoise.getAttributeValue(Attributes.MOVEMENT_SPEED), "turquoise on a path");

        ServerPlayer tourmaline = player(h, ItemStack.EMPTY, ModGems.cut(Gem.TOURMALINE));
        tourmaline.setYRot(0); // to the south, so the right hand is in the west
        GemPerks.dash(tourmaline, true);
        h.assertTrue(tourmaline.getDeltaMovement().x < -0.8, "tourmaline dashes to the right: " + tourmaline.getDeltaMovement());
        tourmaline.setDeltaMovement(Vec3.ZERO);
        GemPerks.dash(tourmaline, true);
        h.assertTrue(tourmaline.getDeltaMovement().x == 0, "the dash needs time");

        ServerPlayer jasper = player(h, ItemStack.EMPTY, ModGems.cut(Gem.JASPER));
        jasper.setSprinting(true);
        for (int i = 0; i < 20; i++) jasper.causeFoodExhaustion(4);
        h.assertTrue(jasper.getFoodData().getSaturationLevel() == 5, "jasper runs for free");

        ServerPlayer topaz = player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.TOPAZ)), ModGems.cut(Gem.TOPAZ));
        topaz.setShiftKeyDown(true);
        double jump = topaz.getAttributeValue(Attributes.JUMP_STRENGTH);
        for (int i = 0; i < 39; i++) GemPerks.tick(topaz);
        near(h, jump, topaz.getAttributeValue(Attributes.JUMP_STRENGTH), "topaz is not charged yet");
        GemPerks.tick(topaz);
        near(h, jump + 0.53, topaz.getAttributeValue(Attributes.JUMP_STRENGTH), "topaz jump");
        LivingEntity golem = golem(h);
        near(h, 25, hit(h, topaz, golem, 10), "topaz hit");
        near(h, 10, hit(h, topaz, golem, 10), "only one hit is charged");
        done(h);
    }

    // ---- tools ----

    static void rock(GameTestHelper h, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-2, -2, -2), CENTER.offset(2, 2, 2))) h.setBlock(pos.immutable(), block);
    }

    @GameTest
    public void toolStonesBreakMore(GameTestHelper h) {
        rock(h, Blocks.STONE);
        ServerPlayer hematite = player(h, gear(Items.DIAMOND_PICKAXE, ModGems.cut(Gem.HEMATITE)));
        mine(h, hematite, CENTER.above(2));
        h.assertTrue(isAir(h, CENTER.above()) && isAir(h, CENTER) && !isAir(h, CENTER.below()), "hematite digs two more blocks down");
        near(h, 3, hematite.getMainHandItem().getDamageValue(), "wear for three blocks");

        rock(h, Blocks.STONE);
        ServerPlayer agate = player(h, gear(Items.DIAMOND_PICKAXE, ModGems.cut(Gem.AGATE)));
        agate.setYRot(0);
        mine(h, agate, CENTER);
        h.assertTrue(isAir(h, CENTER.east()) && isAir(h, CENTER.west()) && !isAir(h, CENTER.east(2)) && !isAir(h, CENTER.north()), "agate digs a row");

        rock(h, Blocks.STONE);
        h.setBlock(CENTER.below(), Blocks.OBSIDIAN);
        mine(h, hematite, CENTER);
        h.assertTrue(!isAir(h, CENTER.below()), "much harder blocks stay");

        rock(h, Blocks.AIR);
        for (int i = 0; i < 5; i++) h.getLevel().setBlock(h.absolutePos(CENTER.above(i)), Blocks.GRAVEL.defaultBlockState(), Block.UPDATE_CLIENTS);
        mine(h, player(h, gear(Items.DIAMOND_SHOVEL, ModGems.cut(Gem.GALENA))), CENTER);
        h.assertTrue(isAir(h, CENTER.above()) && isAir(h, CENTER.above(4)), "galena takes the whole column");

        rock(h, Blocks.AIR);
        h.setBlock(CENTER, Blocks.STONE);
        h.setBlock(CENTER.east(2), Blocks.WATER);
        mine(h, player(h, gear(Items.DIAMOND_PICKAXE, ModGems.cut(Gem.SODALITE))), CENTER);
        h.assertTrue(isAir(h, CENTER.east(2)) && GemMining.isHeld(h.getLevel(), h.absolutePos(CENTER.east(2))), "sodalite dries water");
        done(h);
    }

    @GameTest
    public void toolStonesChangeSpeedAndDrops(GameTestHelper h) {
        var obsidian = Blocks.OBSIDIAN.defaultBlockState();
        ServerPlayer plain = player(h, gear(Items.DIAMOND_PICKAXE));
        float speed = plain.getDestroySpeed(obsidian);
        near(h, speed * 4, player(h, gear(Items.DIAMOND_PICKAXE, ModGems.cut(Gem.ONYX))).getDestroySpeed(obsidian), "onyx on obsidian");
        ServerPlayer jade = player(h, gear(Items.DIAMOND_PICKAXE, ModGems.cut(Gem.JADE)));
        jade.setOnGround(false);
        near(h, speed, jade.getDestroySpeed(obsidian), "jade in the air");

        ItemStack sleeping = gear(Items.DIAMOND_PICKAXE, ModGems.cut(Gem.JASPER));
        sleeping.setDamageValue(sleeping.getMaxDamage() - 2);
        ServerPlayer jasper = player(h, sleeping);
        for (int i = 0; i < 4; i++) {
            h.setBlock(CENTER, Blocks.STONE);
            mine(h, jasper, CENTER);
        }
        h.assertTrue(!jasper.getMainHandItem().isEmpty() && GemMining.isAsleep(jasper.getMainHandItem()), "jasper saves the pickaxe");
        h.assertTrue(!jasper.getMainHandItem().isCorrectToolForDrops(obsidian), "a sleeping pickaxe harvests nothing");

        h.setBlock(CENTER.below(), Blocks.FARMLAND);
        h.setBlock(CENTER, ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        mine(h, player(h, gear(Items.DIAMOND_HOE, ModGems.cut(Gem.MALACHITE))), CENTER);
        h.assertTrue(h.getLevel().getBlockState(h.absolutePos(CENTER)).is(Blocks.WHEAT) && dropped(h, Items.WHEAT) == 1, "malachite plants again");

        ServerPlayer opal = player(h, gear(Items.NETHERITE_PICKAXE, ModGems.flawless(Gem.OPAL)));
        int stayed = 0;
        for (int i = 0; i < 200; i++) {
            h.setBlock(CENTER.above(2), Blocks.COAL_ORE);
            mine(h, opal, CENTER.above(2));
            if (!isAir(h, CENTER.above(2))) stayed++;
        }
        h.assertTrue(stayed > 20 && stayed < 75, "opal keeps 22.5% of the ore: " + stayed + " of 200");
        done(h);
    }
}
