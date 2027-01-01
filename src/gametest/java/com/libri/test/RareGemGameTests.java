package com.libri.test;

import com.libri.gem.Gem;
import com.libri.gem.GemActives;
import com.libri.gem.GemLightBlock;
import com.libri.gem.GemPerks;
import com.libri.gem.ModGems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.libri.test.GemGameTests.*;

/** What the rare and the legendary stones do. */
public class RareGemGameTests {
    private static final BlockPos CENTER = new BlockPos(3, 3, 3);

    private static ServerPlayer armed(GameTestHelper h, Gem gem) {
        return player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(gem)));
    }

    private static ServerPlayer digger(GameTestHelper h, Gem gem) {
        return player(h, gear(Items.DIAMOND_PICKAXE, ModGems.cut(gem)));
    }

    private static ServerPlayer worn(GameTestHelper h, Gem gem) {
        return player(h, ItemStack.EMPTY, ModGems.cut(gem));
    }

    /** A victim on the ground that faces the player. */
    private static LivingEntity dummy(GameTestHelper h) {
        LivingEntity golem = golem(h);
        golem.setOnGround(true);
        golem.setYHeadRot(90);
        return golem;
    }

    private static float fresh(GameTestHelper h, ServerPlayer player, LivingEntity victim) {
        victim.setHealth(victim.getMaxHealth());
        return hit(h, player, victim, 10);
    }

    private static void lookAt(ServerPlayer player, LivingEntity target) {
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
    }

    private static DamageSource bite(GameTestHelper h, LivingEntity attacker) {
        return h.getLevel().damageSources().mobAttack(attacker);
    }

    // ---- weapons ----

    @GameTest
    public void rareWeaponsAddDamage(GameTestHelper h) {
        LivingEntity golem = dummy(h);
        ServerPlayer labradorite = armed(h, Gem.LABRADORITE);
        near(h, 30, fresh(h, labradorite, golem), "labradorite, unaware");
        near(h, 10, fresh(h, labradorite, golem), "labradorite, aware");
        near(h, 12, fresh(h, armed(h, Gem.AMETRINE), golem), "ametrine, damage");
        ServerPlayer quick = armed(h, Gem.AMETRINE);
        double speed = quick.getAttributeValue(Attributes.ATTACK_SPEED);
        GemActives.use(quick, false);
        GemPerks.tick(quick);
        near(h, 10, fresh(h, quick, golem), "ametrine, no damage");
        h.assertTrue(quick.getAttributeValue(Attributes.ATTACK_SPEED) > speed + 0.3, "ametrine, attack speed");
        ServerPlayer serpentine = armed(h, Gem.SERPENTINE);
        near(h, 10, fresh(h, serpentine, golem), "serpentine, face to face");
        golem.setYHeadRot(-90);
        near(h, 20, fresh(h, serpentine, golem), "serpentine, in the back");
        golem.setYHeadRot(90);
        golem.setOnGround(false);
        near(h, 15, fresh(h, armed(h, Gem.CELESTINE), golem), "celestine, in the air");
        golem.setOnGround(true);
        near(h, 14, fresh(h, armed(h, Gem.CARBONADO), golem), "carbonado");
        ServerPlayer sugilite = armed(h, Gem.SUGILITE);
        sugilite.giveExperienceLevels(20);
        near(h, 12, fresh(h, sugilite, golem), "sugilite, 20 levels");
        ServerPlayer cinnabar = armed(h, Gem.CINNABAR);
        near(h, 10, fresh(h, cinnabar, golem), "cinnabar, asleep");
        GemActives.use(cinnabar, false);
        near(h, 14, cinnabar.getHealth(), "cinnabar takes 3 hearts");
        near(h, 20, fresh(h, cinnabar, golem), "cinnabar, awake");
        ServerPlayer dioptase = armed(h, Gem.DIOPTASE);
        GemActives.use(dioptase, false);
        near(h, 12.5, fresh(h, dioptase, golem), "dioptase, in the circle");
        float larimar = fresh(h, armed(h, Gem.LARIMAR), golem);
        h.assertTrue(larimar >= 10 && larimar <= 14, "larimar: " + larimar);
        ServerPlayer spinel = armed(h, Gem.SPINEL);
        near(h, 10, fresh(h, spinel, golem), "spinel, no kills");
        spinel.getStats().setValue(spinel, net.minecraft.stats.Stats.ENTITY_KILLED.get(EntityTypes.IRON_GOLEM), 50);
        near(h, 13, fresh(h, spinel, golem), "spinel, many kills");
        ServerPlayer gaze = armed(h, Gem.CHRYSOBERYL);
        lookAt(gaze, golem);
        for (int i = 0; i < 80; i++) GemPerks.tick(gaze);
        h.assertTrue(fresh(h, gaze, golem) >= 10, "chrysoberyl");

        Zombie zombie = zombie(h, CENTER.west(2));
        zombie.setOnGround(true);
        zombie.setTarget(gaze);
        near(h, 14, hit(h, armed(h, Gem.HELIODOR), zombie, 10), "heliodor, undead");
        h.assertTrue(zombie.getTarget() == null, "heliodor blinds");
        zombie.setTarget(gaze);
        h.assertTrue(zombie.getTarget() == null, "a blinded zombie finds nobody");
        done(h);
    }

    @GameTest(maxTicks = 60)
    public void rareWeaponsLeaveEffects(GameTestHelper h) {
        LivingEntity golem = dummy(h);
        ServerPlayer plain = player(h, ItemStack.EMPTY);
        fresh(h, armed(h, Gem.MORION), golem);
        near(h, 7.5, hurt(plain, bite(h, golem), 10), "morion weakens");
        golem.discard();
        LivingEntity other = dummy(h);
        fresh(h, armed(h, Gem.TANZANITE), other);
        near(h, 0, hurt(plain, bite(h, other), 10), "tanzanite, the first attack misses");
        near(h, 10, hurt(plain, bite(h, other), 10), "tanzanite, the second one hits");

        ServerPlayer fluorite = armed(h, Gem.FLUORITE);
        hurt(fluorite, bite(h, zombie(h, CENTER.north(3))), 8);
        fresh(h, fluorite, other);
        near(h, 16, fluorite.getHealth(), "fluorite returns a half");

        ServerPlayer nacre = armed(h, Gem.NACRE);
        LivingEntity weak = h.spawn(EntityTypes.CHICKEN, CENTER);
        hit(h, nacre, weak, 10);
        near(h, 16, fresh(h, nacre, other), "nacre keeps the spare damage");

        // in a row behind the victim and beside the player
        Zombie behind = zombie(h, CENTER.east(4));
        ServerPlayer kyanite = armed(h, Gem.KYANITE);
        other.setPos(kyanite.position().add(2, 0, 0));
        behind.setPos(kyanite.position().add(4, 0, 0));
        fresh(h, kyanite, other);
        near(h, 10, behind.getHealth(), "kyanite pierces");
        Zombie beside = zombie(h, CENTER.south(2));
        ServerPlayer staurolite = armed(h, Gem.STAUROLITE);
        staurolite.setYRot(-90);
        fresh(h, staurolite, other);
        near(h, 15, beside.getHealth(), "staurolite reaches the side");
        beside.setHealth(20);
        weak = h.spawn(EntityTypes.CHICKEN, CENTER.south(1));
        hit(h, armed(h, Gem.VULCANITE), weak, 10);
        near(h, 14, beside.getHealth(), "vulcanite blows up");

        LivingEntity flying = h.spawn(EntityTypes.COW, CENTER.north(1));
        fresh(h, armed(h, Gem.ZIRCON), flying);
        h.runAfterDelay(2, () -> {
            h.assertTrue(flying.getDeltaMovement().y > 0.3, "zircon tosses: " + flying.getDeltaMovement());
            done(h);
        });
    }

    @GameTest(maxTicks = 120)
    public void weaponKeyPowers(GameTestHelper h) {
        LivingEntity far = h.spawn(EntityTypes.COW, CENTER.east(3));
        far.setNoGravity(true);
        ServerPlayer benitoite = armed(h, Gem.BENITOITE);
        Vec3 mine = benitoite.position(), its = far.position();
        lookAt(benitoite, far);
        GemActives.use(benitoite, false);
        h.assertTrue(benitoite.position().distanceTo(its) < 0.1 && far.position().distanceTo(mine) < 0.1, "benitoite trades places");
        ServerPlayer quartz = armed(h, Gem.VOID_QUARTZ);
        far.setPos(its.x, its.y, its.z);
        lookAt(quartz, far);
        GemActives.use(quartz, false);
        h.assertTrue(far.getDeltaMovement().x < -0.4, "void quartz pulls: " + far.getDeltaMovement());
        far.discard();

        Zombie zombie = zombie(h, CENTER.east(3));
        zombie.setNoGravity(true);
        ServerPlayer iolite = armed(h, Gem.IOLITE);
        lookAt(iolite, zombie);
        GemActives.use(iolite, false);
        h.assertTrue(!h.getLevel().getEntitiesOfClass(Display.ItemDisplay.class, new AABB(h.absolutePos(CENTER)).inflate(6)).isEmpty(), "the image of the weapon flies");
        h.runAfterDelay(60, () -> {
            h.assertTrue(zombie.getHealth() < 20, "iolite hits");
            h.assertTrue(h.getLevel().getEntitiesOfClass(Display.ItemDisplay.class, new AABB(h.absolutePos(CENTER)).inflate(30)).isEmpty(), "the weapon came back");
            h.assertTrue(iolite.getMainHandItem().is(Items.DIAMOND_SWORD), "the sword stays");
            done(h);
        });
    }

    // ---- armor ----

    @GameTest
    public void rareArmorStopsDamage(GameTestHelper h) {
        Zombie zombie = zombie(h, CENTER.east(2));
        DamageSource bite = bite(h, zombie);
        ServerPlayer spinel = worn(h, Gem.SPINEL);
        near(h, 10, hurt(spinel, bite, 10), "spinel, a new enemy");
        near(h, 7.5, hurt(spinel, bite, 10), "spinel, the same enemy");
        ServerPlayer ametrine = worn(h, Gem.AMETRINE);
        near(h, 8.5, hurt(ametrine, bite, 10), "ametrine, protection");
        GemActives.use(ametrine, true);
        GemPerks.tick(ametrine);
        near(h, 10, hurt(ametrine, bite, 10), "ametrine, no protection");
        near(h, 0.115, ametrine.getAttributeValue(Attributes.MOVEMENT_SPEED), "ametrine, speed");
        ServerPlayer staurolite = worn(h, Gem.STAUROLITE);
        staurolite.setYHeadRot(90); // the zombie in the east is behind
        near(h, 6.5, hurt(staurolite, bite, 10), "staurolite, from behind");
        ServerPlayer dioptase = worn(h, Gem.DIOPTASE);
        GemActives.use(dioptase, true);
        near(h, 7.5, hurt(dioptase, bite, 10), "dioptase, in the circle");
        near(h, 5, hurt(worn(h, Gem.VULCANITE), h.getLevel().damageSources().explosion(null, null), 10), "vulcanite, explosion");
        ServerPlayer carbonado = worn(h, Gem.CARBONADO);
        GemPerks.tick(carbonado);
        near(h, 12, carbonado.getMaxHealth(), "carbonado, health");
        near(h, 6.5, hurt(carbonado, bite, 10), "carbonado, protection");
        near(h, 12, hurt(armed(h, Gem.CARBONADO), bite, 10), "carbonado weapon, the price");

        ServerPlayer sugilite = worn(h, Gem.SUGILITE);
        sugilite.giveExperienceLevels(15);
        hurt(sugilite, bite, 100);
        h.assertTrue(sugilite.isAlive() && sugilite.experienceLevel == 5, "sugilite pays with levels: " + sugilite.experienceLevel);
        hurt(sugilite, bite, 100);
        h.assertTrue(sugilite.getHealth() <= 0, "sugilite without levels");

        ServerPlayer benitoite = worn(h, Gem.BENITOITE);
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-3, -1, -3), CENTER.offset(3, -1, 3))) h.setBlock(pos.immutable(), Blocks.STONE);
        Arrow arrow = new Arrow(h.getLevel(), zombie, new ItemStack(Items.ARROW), null);
        near(h, 0, hurt(benitoite, h.getLevel().damageSources().arrow(arrow, zombie), 10), "benitoite, an arrow");
        near(h, 10, hurt(benitoite, h.getLevel().damageSources().arrow(arrow, zombie), 10), "benitoite needs time");

        ServerPlayer pyrite = worn(h, Gem.PYRITE);
        zombie.setTarget(pyrite);
        hurt(pyrite, bite, 15);
        var doubles = h.getLevel().getEntitiesOfClass(Mannequin.class, new AABB(h.absolutePos(CENTER)).inflate(4));
        h.assertTrue(doubles.size() == 1 && zombie.getTarget() == doubles.getFirst(), "pyrite leaves a double");
        int before = dropped(h, Items.ELYTRA); // of the player who died above
        doubles.getFirst().hurtServer(h.getLevel(), bite, 1000);
        h.assertTrue(!doubles.getFirst().isAlive(), "the double can die");
        near(h, before, dropped(h, Items.ELYTRA), "the double drops nothing");
        done(h);
    }

    @GameTest
    public void rareArmorHelps(GameTestHelper h) {
        ServerPlayer nacre = worn(h, Gem.NACRE);
        GemPerks.tick(nacre);
        nacre.heal(5);
        near(h, 5, nacre.getAbsorptionAmount(), "nacre keeps healing");
        ServerPlayer cinnabar = worn(h, Gem.CINNABAR);
        cinnabar.setHealth(10);
        GemPerks.tick(cinnabar);
        near(h, 0.13, cinnabar.getAttributeValue(Attributes.MOVEMENT_SPEED), "cinnabar, half of the health");
        ServerPlayer kyanite = worn(h, Gem.KYANITE);
        kyanite.setSprinting(true);
        double speed = kyanite.getAttributeValue(Attributes.MOVEMENT_SPEED);
        for (int i = 0; i < 100; i++) GemPerks.tick(kyanite);
        h.assertTrue(kyanite.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed * 1.25, "kyanite speeds up");
        ServerPlayer celestine = worn(h, Gem.CELESTINE);
        celestine.setOnGround(false);
        GemActives.airJump(celestine);
        h.assertTrue(celestine.getDeltaMovement().y > 0.45, "celestine jumps in the air");
        celestine.setDeltaMovement(Vec3.ZERO);
        GemActives.airJump(celestine);
        h.assertTrue(celestine.getDeltaMovement().y == 0, "only once");
        ServerPlayer labradorite = worn(h, Gem.LABRADORITE);
        labradorite.setShiftKeyDown(true);
        near(h, 0.5 * player(h, ItemStack.EMPTY).getVisibilityPercent(h.getLevel(), null), labradorite.getVisibilityPercent(h.getLevel(), null) / 0.8 * 1, "labradorite hides");
        ServerPlayer morion = worn(h, Gem.MORION);
        morion.getFoodData().setFoodLevel(18);
        morion.getFoodData().tick(morion);
        morion.getFoodData().eat(8, 0.1f);
        morion.getFoodData().setFoodLevel(10);
        for (int i = 0; i < 10; i++) morion.getFoodData().tick(morion);
        near(h, 16, morion.getFoodData().getFoodLevel(), "morion keeps 6 points");
        ServerPlayer heliodor = worn(h, Gem.HELIODOR);
        for (int i = 0; i < 4; i++) GemPerks.tick(heliodor);
        ServerPlayer zircon = worn(h, Gem.ZIRCON);
        zircon.setShiftKeyDown(true);
        zircon.setOnGround(false);
        GemPerks.tick(zircon);
        h.assertTrue(zircon.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "zircon falls slowly");
        done(h);
    }

    // ---- tools ----

    @GameTest
    public void rareToolsBreakMore(GameTestHelper h) {
        rock(h, Blocks.STONE);
        ServerPlayer kyanite = digger(h, Gem.KYANITE);
        mine(h, kyanite, CENTER.above(2)); // the player looks at the south by default
        h.assertTrue(isAir(h, CENTER.above(2).relative(kyanite.getNearestViewDirection(), 2)), "kyanite digs deep");
        rock(h, Blocks.STONE);
        ServerPlayer staurolite = digger(h, Gem.STAUROLITE);
        mine(h, staurolite, CENTER);
        int cross = 0;
        for (Direction side : Direction.values()) if (isAir(h, CENTER.relative(side))) cross++;
        near(h, 4, cross, "staurolite digs a cross");
        rock(h, Blocks.STONE);
        ServerPlayer vulcanite = digger(h, Gem.VULCANITE);
        GemActives.use(vulcanite, false);
        mine(h, vulcanite, CENTER);
        int cube = 0;
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-1, -1, -1), CENTER.offset(1, 1, 1))) if (isAir(h, pos)) cube++;
        near(h, 27, cube, "vulcanite blows a cube out");
        rock(h, Blocks.STONE);
        ServerPlayer serpentine = digger(h, Gem.SERPENTINE);
        serpentine.setShiftKeyDown(true);
        BlockPos top = CENTER.above();
        mine(h, serpentine, top);
        Direction ahead = serpentine.getDirection();
        h.assertTrue(isAir(h, top.relative(ahead).below()) && isAir(h, top.relative(ahead, 2).below(2)) && !isAir(h, top.below()), "serpentine digs stairs");

        rock(h, Blocks.STONE);
        ServerPlayer benitoite = digger(h, Gem.BENITOITE);
        h.setBlock(CENTER.below(), Blocks.DIAMOND_ORE);
        benitoite.setPos(Vec3.atBottomCenterOf(h.absolutePos(CENTER.above(3))));
        benitoite.setXRot(90);
        h.setBlock(CENTER.above(), Blocks.AIR);
        h.setBlock(CENTER.above(2), Blocks.AIR);
        GemActives.use(benitoite, false);
        h.assertTrue(!isAir(h, CENTER) && isAir(h, CENTER.below()) && dropped(h, Items.DIAMOND) >= 1, "benitoite takes the block behind");
        done(h);
    }

    @GameTest
    public void rareToolsChangeLoot(GameTestHelper h) {
        ServerPlayer ametrine = digger(h, Gem.AMETRINE);
        GemActives.use(ametrine, false);
        h.setBlock(CENTER, Blocks.STONE);
        mine(h, ametrine, CENTER);
        h.assertTrue(dropped(h, Items.STONE) == 1 && !ametrine.getMainHandItem().isEnchanted(), "ametrine, Silk Touch");
        ServerPlayer quartz = digger(h, Gem.VOID_QUARTZ);
        h.setBlock(CENTER, Blocks.DIAMOND_ORE);
        mine(h, quartz, CENTER);
        near(h, 1, quartz.getEnderChestInventory().countItem(Items.DIAMOND), "void quartz, the ender chest");
        near(h, 0, dropped(h, Items.DIAMOND), "nothing falls");

        ServerPlayer fluorite = digger(h, Gem.FLUORITE);
        h.setBlock(CENTER, Blocks.STONE);
        mine(h, fluorite, CENTER);
        GemActives.use(fluorite, false);
        h.assertTrue(isAir(h, CENTER), "fluorite asks for the loot");
        fluorite.getInventory().setItem(5, new ItemStack(Items.COBBLESTONE));
        GemActives.use(fluorite, false);
        h.assertTrue(!isAir(h, CENTER) && fluorite.getInventory().countItem(Items.COBBLESTONE) == 0, "fluorite puts the block back");

        ServerPlayer cinnabar = digger(h, Gem.CINNABAR);
        var obsidian = Blocks.OBSIDIAN.defaultBlockState();
        h.setBlock(CENTER, Blocks.OBSIDIAN);
        h.assertTrue(obsidian.getDestroyProgress(cinnabar, h.getLevel(), h.absolutePos(CENTER)) < 0.1, "cinnabar, asleep");
        GemActives.use(cinnabar, false);
        h.assertTrue(obsidian.getDestroyProgress(cinnabar, h.getLevel(), h.absolutePos(CENTER)) >= 1, "cinnabar breaks at once");
        mine(h, cinnabar, CENTER);
        near(h, 19, cinnabar.getHealth(), "cinnabar costs health");

        ServerPlayer carbonado = digger(h, Gem.CARBONADO);
        h.setBlock(CENTER, Blocks.STONE);
        mine(h, carbonado, CENTER);
        near(h, 2, carbonado.getMainHandItem().getDamageValue(), "carbonado wears out twice as fast");

        ServerPlayer morion = digger(h, Gem.MORION);
        morion.getMainHandItem().setDamageValue(50);
        for (int i = 0; i < 9; i++) {
            h.setBlock(CENTER, Blocks.STONE);
            mine(h, morion, CENTER);
        }
        near(h, 50 + 9 - 12, morion.getMainHandItem().getDamageValue(), "morion repairs");

        ServerPlayer nacre = digger(h, Gem.NACRE);
        com.libri.gem.GemMining.repair(nacre.getMainHandItem(), 2);
        for (int i = 0; i < 3; i++) {
            h.setBlock(CENTER, Blocks.STONE);
            mine(h, nacre, CENTER);
        }
        near(h, 1, nacre.getMainHandItem().getDamageValue(), "nacre spends the reserve first");

        ServerPlayer sugilite = player(h, gear(Items.DIAMOND_PICKAXE, ModGems.cut(Gem.SUGILITE)), ModGems.cut(Gem.RUBY));
        ItemStack elytra = sugilite.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
        elytra.setDamageValue(20);
        h.setBlock(CENTER, Blocks.COAL_ORE);
        mine(h, sugilite, CENTER);
        near(h, 14, elytra.getDamageValue(), "sugilite mends armor");
        done(h);
    }

    @GameTest(maxTicks = 80)
    public void rareToolsHelp(GameTestHelper h) {
        ServerPlayer dioptase = digger(h, Gem.DIOPTASE);
        h.setBlock(CENTER.below(), Blocks.STONE);
        dioptase.setXRot(90);
        GemActives.use(dioptase, false);
        GemActives.use(dioptase, false);
        h.setBlock(CENTER.east(2), Blocks.STONE);
        h.assertTrue(!dioptase.gameMode.destroyBlock(h.absolutePos(CENTER.east(2))), "dioptase protects what is outside");
        mine(h, dioptase, CENTER.below());

        ServerPlayer iolite = digger(h, Gem.IOLITE);
        Vec3 mark = iolite.position();
        GemActives.use(iolite, false);
        iolite.setPos(mark.add(2, 1, 0));
        GemActives.use(iolite, false);
        h.assertTrue(iolite.position().distanceTo(mark) < 0.01, "iolite returns to the mark");

        ServerPlayer zircon = digger(h, Gem.ZIRCON);
        zircon.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIRT, 2));
        zircon.setXRot(0);
        zircon.setYRot(0);
        GemActives.placeInAir(zircon, h.getLevel(), InteractionHand.OFF_HAND);
        near(h, 1, zircon.getOffhandItem().getCount(), "zircon places a block in the air");

        ServerPlayer celestine = digger(h, Gem.CELESTINE);
        var stone = Blocks.STONE.defaultBlockState();
        BlockPos above = h.absolutePos(CENTER.above(2)), level = h.absolutePos(CENTER);
        near(h, 1.6, stone.getDestroyProgress(celestine, h.getLevel(), above) / stone.getDestroyProgress(celestine, h.getLevel(), level), "celestine overhead");

        ServerPlayer labradorite = digger(h, Gem.LABRADORITE);
        h.setBlock(CENTER, Blocks.STONE);
        mine(h, labradorite, CENTER);

        ServerPlayer heliodor = digger(h, Gem.HELIODOR);
        for (int i = 0; i < 8; i++) {
            h.setBlock(CENTER, Blocks.STONE);
            mine(h, heliodor, CENTER);
        }
        h.assertTrue(h.getLevel().getBlockState(h.absolutePos(CENTER)).is(ModGems.LIGHT), "heliodor leaves a flame");

        ServerPlayer tanzanite = digger(h, Gem.TANZANITE);
        h.setBlock(CENTER.west(2), Blocks.FURNACE);
        var furnace = (AbstractFurnaceBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(CENTER.west(2)));
        furnace.setItem(0, new ItemStack(Items.RAW_IRON, 2));
        furnace.setItem(1, new ItemStack(Items.COAL));
        h.onEachTick(() -> GemPerks.tick(tanzanite));
        h.runAfterDelay(60, () -> {
            var data = furnace.saveWithoutMetadata(h.getLevel().registryAccess());
            int cooked = data.getIntOr("cooking_time_spent", 0);
            h.assertTrue(cooked > 75, "tanzanite heats the furnace: " + cooked);
            done(h);
        });
    }
}
