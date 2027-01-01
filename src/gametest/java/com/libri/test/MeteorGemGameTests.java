package com.libri.test;

import com.libri.gem.Gem;
import com.libri.gem.GemPerks;
import com.libri.gem.ModGems;
import com.libri.meteorite.MeteoriteSize;
import com.libri.meteorite.ModMeteorite;
import com.libri.meteorite.StarFall;
import com.libri.savage.ModSavages;
import com.libri.savage.SavageGroups;
import com.libri.savage.SavageKind;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import static com.libri.test.GemGameTests.*;

/** Stones of the meteorites, and how meteorites of different sizes call the savages. */
public class MeteorGemGameTests {
    private static final BlockPos CENTER = new BlockPos(3, 3, 3);

    @GameTest
    public void smallMeteoritesCallFewer(GameTestHelper h) {
        var random = h.getLevel().getRandom();
        Object[][] table = {{MeteoriteSize.ORDINARY, 0, 12, 16}, {MeteoriteSize.ORDINARY, 700, 7, 8}, {MeteoriteSize.SHARD, 0, 7, 9}, {MeteoriteSize.SHARD, 400, 7, 8}};
        for (Object[] row : table) for (int i = 0; i < 100; i++) {
            int size = SavageGroups.size((MeteoriteSize) row[0], (int) row[1], random);
            h.assertTrue(size >= (int) row[2] && size <= (int) row[3], size + " savages at " + row[0] + " " + row[1]);
        }
        done(h);
    }

    private static void darken(net.minecraft.world.level.Level level, int darkness) {
        try {
            var field = net.minecraft.world.level.Level.class.getDeclaredField("skyDarken");
            field.setAccessible(true);
            field.setInt(level, darkness);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    @GameTest
    public void alexandriteKnowsTheHour(GameTestHelper h) {
        var level = h.getLevel();
        LivingEntity golem = golem(h);
        golem.setOnGround(true);
        ServerPlayer weapon = player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.ALEXANDRITE)));
        ServerPlayer armor = player(h, ItemStack.EMPTY, ModGems.cut(Gem.ALEXANDRITE));
        ServerPlayer tool = player(h, gear(Items.DIAMOND_PICKAXE, ModGems.cut(Gem.ALEXANDRITE)));
        var bite = level.damageSources().mobAttack(zombie(h, CENTER.north(3)));
        int darkness = level.getSkyDarken();
        try {
            darken(level, 0);
            near(h, 13, hit(h, weapon, golem, 10), "day, damage");
            near(h, 10, hurt(armor, bite, 10), "day, no protection");
            GemPerks.tick(armor);
            GemPerks.tick(tool);
            near(h, 0.12, armor.getAttributeValue(Attributes.MOVEMENT_SPEED), "day, speed");
            near(h, 1.5, tool.getAttributeValue(Attributes.BLOCK_BREAK_SPEED), "day, mining");
            darken(level, 11);
            golem.setHealth(golem.getMaxHealth());
            weapon.setHealth(10);
            near(h, 10, hit(h, weapon, golem, 10), "night, usual damage");
            near(h, 11.5, weapon.getHealth(), "night, healing");
            near(h, 7.5, hurt(armor, bite, 10), "night, protection");
            GemPerks.tick(armor);
            near(h, 0.1, armor.getAttributeValue(Attributes.MOVEMENT_SPEED), "night, usual speed");
            int coal = 0;
            for (int i = 0; i < 30; i++) {
                h.setBlock(CENTER, Blocks.COAL_ORE);
                mine(h, tool, CENTER);
            }
            coal = dropped(h, Items.COAL);
            h.assertTrue(coal > 36, "night, Fortune: " + coal + " from 30 ores");
        } finally {
            darken(level, darkness);
        }
        done(h);
    }

    @GameTest(maxTicks = 60)
    public void tektiteFallsAndCollects(GameTestHelper h) {
        LivingEntity golem = golem(h);
        golem.setNoGravity(true);
        ServerPlayer weapon = player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.TEKTITE)));
        for (int i = 0; i < 20; i++) {
            golem.setHealth(golem.getMaxHealth());
            hit(h, weapon, golem, 1);
        }
        golem.discard(); // not an enemy, so the meteorite would spare it
        Zombie zombie = zombie(h, CENTER);
        zombie.setNoGravity(true);
        zombie.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 200)); // the sun
        ServerPlayer armor = player(h, ItemStack.EMPTY, ModGems.cut(Gem.TEKTITE));
        double gravity = armor.getAttributeValue(Attributes.GRAVITY), jump = armor.getAttributeValue(Attributes.JUMP_STRENGTH);
        GemPerks.tick(armor);
        h.assertTrue(armor.getAttributeValue(Attributes.GRAVITY) < gravity && armor.getAttributeValue(Attributes.JUMP_STRENGTH) > jump, "tektite jumps");

        ServerPlayer plain = player(h, new ItemStack(Items.DIAMOND_PICKAXE)), tool = player(h, gear(Items.DIAMOND_PICKAXE, ModGems.cut(Gem.TEKTITE)));
        BlockPos crystal = CENTER.north(2).west(2);
        h.setBlock(crystal, ModMeteorite.CRYSTAL);
        mine(h, plain, crystal);
        near(h, 1, dropped(h, com.libri.LibriMod.ACHERONITE), "one crystal");
        h.setBlock(crystal, ModMeteorite.CRYSTAL);
        mine(h, tool, crystal);
        near(h, 3, dropped(h, com.libri.LibriMod.ACHERONITE), "tektite doubles the second one");
        h.runAfterDelay(20, () -> {
            near(h, 10, zombie.getMaxHealth() - zombie.getHealth(), "the small meteorite");
            done(h);
        });
    }

    @GameTest
    public void moissaniteTurnsTheInfected(GameTestHelper h) {
        ServerPlayer weapon = player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.MOISSANITE)));
        Zombie first = zombie(h, CENTER), second = zombie(h, CENTER.east(2));
        first.setTarget(weapon);
        hit(h, weapon, first, 1);
        h.assertTrue(first.getTarget() == second, "the victim attacks its own kind");
        first.setTarget(weapon);
        h.assertTrue(first.getTarget() == second, "and does not change its mind");

        ServerPlayer armor = player(h, ItemStack.EMPTY, ModGems.cut(Gem.MOISSANITE)), plain = player(h, ItemStack.EMPTY);
        var savage = ModSavages.TYPES.get(SavageKind.CLUB).spawn(h.getLevel(), h.absolutePos(CENTER.north(2)), net.minecraft.world.entity.EntitySpawnReason.EVENT);
        savage.setTarget(armor);
        h.assertTrue(savage.getTarget() == null, "savages do not begin");
        savage.setTarget(plain);
        h.assertTrue(savage.getTarget() == plain, "others are not protected");
        savage.setTarget(null);
        savage.hurtServer(h.getLevel(), armor.damageSources().playerAttack(armor), 1);
        savage.setTarget(armor);
        h.assertTrue(savage.getTarget() == armor, "a struck savage fights back");
        h.assertTrue(StarFall.stars(h.getLevel()).isEmpty(), "no stars in a test world");
        done(h);
    }
}
