package com.libri.test;

import com.libri.gem.Gem;
import com.libri.gem.GemPerks;
import com.libri.gem.ModGems;
import com.libri.meteorite.MeteoriteSize;
import com.libri.meteorite.StarFall;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.TreeMap;

import static com.libri.test.GemGameTests.*;

/** Powers of stones that the other tests do not reach. */
public class GemCheckGameTests {
    private static final BlockPos CENTER = new BlockPos(3, 3, 3);

    private static ServerPlayer digger(GameTestHelper h, Gem gem) {
        return player(h, gear(Items.DIAMOND_PICKAXE, ModGems.cut(gem)));
    }

    private static ServerPlayer worn(GameTestHelper h, Gem gem) {
        return player(h, ItemStack.EMPTY, ModGems.cut(gem));
    }

    @GameTest
    public void commonToolsSpeedUp(GameTestHelper h) {
        ServerPlayer ruby = digger(h, Gem.RUBY);
        for (int i = 0; i < 12; i++) {
            h.setBlock(CENTER, Blocks.STONE);
            mine(h, ruby, CENTER);
        }
        GemPerks.tick(ruby);
        near(h, 2, ruby.getAttributeValue(Attributes.BLOCK_BREAK_SPEED), "ruby, double speed");

        ServerPlayer tourmaline = digger(h, Gem.TOURMALINE), sword = player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.TOURMALINE)));
        double blocks = tourmaline.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE), enemies = sword.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        GemPerks.tick(tourmaline);
        GemPerks.tick(sword);
        near(h, blocks + 3, tourmaline.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE), "tourmaline, blocks");
        near(h, enemies + 1.5, sword.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE), "tourmaline, reach");

        ServerPlayer garnet = digger(h, Gem.GARNET);
        garnet.getFoodData().setFoodLevel(10);
        for (int i = 0; i < 30; i++) {
            h.setBlock(CENTER, Blocks.STONE);
            mine(h, garnet, CENTER);
        }
        near(h, 12, garnet.getFoodData().getFoodLevel(), "garnet feeds");

        ServerPlayer azurite = digger(h, Gem.AZURITE);
        azurite.setPos(azurite.getX(), -64, azurite.getZ());
        GemPerks.tick(azurite);
        near(h, 1.6, azurite.getAttributeValue(Attributes.BLOCK_BREAK_SPEED), "azurite at the bottom");
        ServerPlayer deep = player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.AZURITE)), ModGems.cut(Gem.AZURITE));
        LivingEntity golem = golem(h);
        Zombie zombie = zombie(h, CENTER.west(2));
        deep.setPos(deep.getX(), -64, deep.getZ());
        near(h, 13, hit(h, deep, golem, 10), "azurite, damage");
        near(h, 8, hurt(deep, h.getLevel().damageSources().mobAttack(zombie), 10), "azurite, protection");

        ServerPlayer pyrope = digger(h, Gem.PYROPE);
        GemPerks.tick(pyrope);
        near(h, 1, pyrope.getAttributeValue(Attributes.BLOCK_BREAK_SPEED), "pyrope in the Overworld");
        ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
        if (nether != null) {
            pyrope.setServerLevel(nether);
            GemPerks.tick(pyrope);
            near(h, 1.5, pyrope.getAttributeValue(Attributes.BLOCK_BREAK_SPEED), "pyrope in the Nether");
        }

        h.setBlock(CENTER, Blocks.COBWEB);
        h.assertTrue(Blocks.COBWEB.defaultBlockState().getDestroyProgress(digger(h, Gem.PERIDOT), h.getLevel(), h.absolutePos(CENTER)) >= 1, "peridot cuts a cobweb at once");
        done(h);
    }

    @GameTest
    public void citrineBringsGold(GameTestHelper h) {
        ServerPlayer pickaxe = player(h, gear(Items.NETHERITE_PICKAXE, ModGems.cut(Gem.CITRINE)));
        for (int i = 0; i < 400; i++) {
            h.setBlock(CENTER, Blocks.STONE);
            mine(h, pickaxe, CENTER);
        }
        int nuggets = dropped(h, Items.GOLD_NUGGET);
        h.assertTrue(nuggets > 5 && nuggets < 45, "citrine, 5% of 400 stones: " + nuggets);
        ServerPlayer sword = player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.CITRINE)));
        for (int i = 0; i < 100; i++) hit(h, sword, zombie(h, CENTER), 1000);
        int more = dropped(h, Items.GOLD_NUGGET) - nuggets;
        h.assertTrue(more > 15 && more < 100, "citrine, 25% of 100 enemies: " + more);

        var villager = h.spawn(EntityTypes.VILLAGER, CENTER.east());
        villager.getOffers().clear();
        for (int price : new int[] {20, 4}) {
            villager.getOffers().add(new net.minecraft.world.item.trading.MerchantOffer(new net.minecraft.world.item.trading.ItemCost(Items.EMERALD, price), new ItemStack(Items.BREAD), 9, 1, 0));
        }
        ServerPlayer buyer = worn(h, Gem.CITRINE);
        villager.mobInteract(buyer, net.minecraft.world.InteractionHand.MAIN_HAND);
        near(h, 18, villager.getOffers().get(0).getCostA().getCount(), "citrine, 20 emeralds");
        near(h, 3, villager.getOffers().get(1).getCostA().getCount(), "citrine, 4 emeralds");
        villager.setTradingPlayer(null);
        villager.mobInteract(buyer, net.minecraft.world.InteractionHand.MAIN_HAND);
        near(h, 18, villager.getOffers().get(0).getCostA().getCount(), "the discount does not grow");
        villager.setTradingPlayer(null);
        villager.mobInteract(player(h, ItemStack.EMPTY), net.minecraft.world.InteractionHand.MAIN_HAND);
        near(h, 20, villager.getOffers().get(0).getCostA().getCount(), "the next buyer pays in full");
        done(h);
    }

    @GameTest(maxTicks = 100)
    public void malachiteGrowsAndPlants(GameTestHelper h) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) {
            h.setBlock(new BlockPos(x, 2, z), Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmlandBlock.MOISTURE, 7));
            h.setBlock(new BlockPos(x, 3, z), Blocks.WHEAT);
            h.setBlock(new BlockPos(x, 6, z), Blocks.GLOWSTONE);
        }
        // twenty wearers do in a second what one does in twenty, so nature has no time to help
        ServerPlayer malachite = worn(h, Gem.MALACHITE);
        h.onEachTick(() -> {
            for (int i = 0; i < 20; i++) GemPerks.tick(malachite);
        });
        h.succeedWhen(() -> {
            int grown = 0;
            for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) {
                var state = h.getLevel().getBlockState(h.absolutePos(new BlockPos(x, 3, z)));
                if (state.getBlock() instanceof CropBlock crop) grown += crop.getAge(state);
            }
            h.assertTrue(grown >= 8, "malachite grows crops: " + grown);
        });
    }

    @GameTest
    public void malachitePlantsTrees(GameTestHelper h) {
        h.setBlock(CENTER.below(), Blocks.DIRT);
        for (int i = 0; i < 3; i++) h.setBlock(CENTER.above(i), Blocks.OAK_LOG);
        mine(h, player(h, gear(Items.DIAMOND_AXE, ModGems.cut(Gem.MALACHITE))), CENTER);
        h.assertTrue(h.getLevel().getBlockState(h.absolutePos(CENTER)).is(Blocks.OAK_SAPLING), "malachite plants a tree");
        done(h);
    }

    @GameTest(maxTicks = 60)
    public void rhodoniteSharesAndCreepersFlee(GameTestHelper h) {
        ServerPlayer friend = player(h, ItemStack.EMPTY);
        h.getLevel().addNewPlayer(friend);
        friend.setHealth(10);
        ServerPlayer armor = worn(h, Gem.RHODONITE);
        armor.setHealth(10);
        armor.heal(4);
        near(h, 12, friend.getHealth(), "rhodonite shares healing");
        LivingEntity golem = golem(h);
        hit(h, player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.RHODONITE))), golem, 1);
        h.assertTrue(friend.hasEffect(MobEffects.STRENGTH), "rhodonite, strength");
        ServerPlayer tool = digger(h, Gem.RHODONITE), labradorite = digger(h, Gem.LABRADORITE);
        h.onEachTick(() -> GemPerks.tick(tool));
        h.runAfterDelay(25, () -> {
            h.assertTrue(friend.hasEffect(MobEffects.HASTE), "rhodonite, haste");
            friend.discard();
            h.getLevel().addNewPlayer(labradorite);
            BlockPos near = h.absolutePos(CENTER).east(20), far = near.east(60);
            h.assertTrue(!GemPerks.isQuiet(h.getLevel(), near), "labradorite, before mining");
            h.setBlock(CENTER, Blocks.STONE);
            mine(h, labradorite, CENTER);
            h.assertTrue(GemPerks.isQuiet(h.getLevel(), near) && !GemPerks.isQuiet(h.getLevel(), far), "labradorite, 48 blocks around");
            labradorite.discard();
            done(h);
        });
    }

    @GameTest(maxTicks = 130)
    public void garnetHealsAndCalmStonesHold(GameTestHelper h) {
        ServerPlayer garnet = worn(h, Gem.GARNET), jade = worn(h, Gem.JADE), galena = worn(h, Gem.GALENA);
        garnet.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 12);
        near(h, 8, garnet.getHealth(), "the wound");
        h.onEachTick(() -> {
            GemPerks.tick(garnet);
            GemPerks.tick(jade);
            GemPerks.tick(galena);
        });
        h.runAfterDelay(90, () -> near(h, 8, garnet.getHealth(), "garnet waits for 5 seconds"));
        h.runAfterDelay(125, () -> {
            h.assertTrue(garnet.getHealth() >= 10, "garnet heals: " + garnet.getHealth());
            near(h, 1, jade.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), "jade stands firm");
            near(h, 1, galena.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE), "galena and explosions");
            done(h);
        });
    }

    @GameTest
    public void galenaHoldsEndermen(GameTestHelper h) {
        var enderman = h.spawn(EntityTypes.ENDERMAN, CENTER.east());
        enderman.setNoAi(true);
        ServerPlayer galena = player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.GALENA)));
        h.setBlock(CENTER.below(), Blocks.STONE);
        hit(h, galena, enderman, 1);
        Vec3 place = Vec3.atBottomCenterOf(h.absolutePos(CENTER));
        h.assertTrue(!enderman.randomTeleport(place.x, place.y + 1, place.z, false, net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD), "galena stops a teleport");
        done(h);
    }

    @GameTest
    public void rainStones(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer armor = worn(h, Gem.SODALITE), weapon = player(h, gear(Items.DIAMOND_SWORD, ModGems.cut(Gem.SODALITE)));
        Zombie first = zombie(h, CENTER.east()), second = zombie(h, CENTER.west());
        float before = level.getRainLevel(1);
        try {
            hit(h, weapon, first, 4);
            near(h, 20, second.getHealth(), "sodalite without rain");
            level.setRainLevel(1);
            if (level.isRainingAt(weapon.blockPosition())) {
                hit(h, weapon, first, 4);
                near(h, 18, second.getHealth(), "sodalite, the second enemy");
            } else {
                System.out.println("[libri-test] no rain here; GemPlayClientGameTest checks it");
            }
        } finally {
            level.setRainLevel(before);
        }
        done(h);
    }

    @GameTest
    public void chestsHoldStones(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var counts = new TreeMap<Gem.Rank, Integer>();
        int total = 0, chests = 20000;
        for (String name : new String[] {"chests/simple_dungeon", "chests/village/village_weaponsmith", "chests/nether_bridge", "chests/end_city_treasure"}) {
            var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace(name)));
            var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
            int found = 0;
            for (int i = 0; i < chests / 4; i++) {
                for (ItemStack stack : table.getRandomItems(params)) {
                    for (Gem gem : Gem.values()) {
                        if (!stack.is(ModGems.raw(gem))) continue;
                        h.assertTrue(!gem.fromSky(), gem + " must not be in a chest");
                        counts.merge(gem.rank, 1, Integer::sum);
                        found++;
                    }
                }
            }
            h.assertTrue(found > chests / 4 * 0.02 && found < chests / 4 * 0.04, "3% of " + name + ": " + found);
            total += found;
        }
        System.out.println("[libri-test] stones in " + chests + " chests: " + total + " " + counts);
        h.assertTrue(counts.get(Gem.Rank.COMMON) > counts.get(Gem.Rank.RARE) && counts.get(Gem.Rank.RARE) > counts.get(Gem.Rank.LEGENDARY), "ranks " + counts);
        done(h);
    }

    @GameTest
    public void everyFifthStarIsOrdinary(GameTestHelper h) {
        int[] ordinary = java.util.stream.IntStream.range(0, 15).filter(i -> StarFall.sizeAfter(i) == MeteoriteSize.ORDINARY).toArray();
        h.assertTrue(Arrays.equals(ordinary, new int[] {4, 9, 14}), Arrays.toString(ordinary));
        done(h);
    }
}
