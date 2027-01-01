package com.libri.event;

import com.libri.artifact.ModArtifacts;
import com.libri.gem.Gem;
import com.libri.gem.ModGems;
import com.libri.mixin.LootTableBuilderAccessor;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;

import java.util.regex.Pattern;

public class ModLootTables {
    private static final Identifier NETHER_BRIDGE = Identifier.fromNamespaceAndPath("minecraft", "chests/nether_bridge");
    private static final Identifier BASTION_TREASURE = Identifier.fromNamespaceAndPath("minecraft", "chests/bastion_treasure");
    private static final Identifier[] BASTION_COMMON_TABLES = {
            Identifier.fromNamespaceAndPath("minecraft", "chests/bastion_other"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/bastion_bridge"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/bastion_hoglin_stable")
    };

    public static final float ARTIFACT_CHANCE = 0.05f;
    public static final float GEM_CHANCE = 0.03f;
    // These are rolled through chests/trial_chambers/reward and reward_ominous; counting them too would multiply the chance.
    private static final Pattern NESTED_REWARD = Pattern.compile("chests/trial_chambers/reward(_ominous)?_(common|rare|unique)");

    public static void register() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (isArtifactChest(key, tableBuilder)) {
                tableBuilder.withPool(createArtifactPool());
                tableBuilder.withPool(createGemPool());
            }

            float angelRingChance = getAngelRingNetherChance(key);
            if (angelRingChance > 0f) {
                tableBuilder.withPool(createAngelRingPool(angelRingChance));
            }
        });
    }

    /** Any structure chest, from the base game or another mod. */
    private static boolean isArtifactChest(ResourceKey<LootTable> key, LootTable.Builder table) {
        String path = key.identifier().getPath();
        if (path.contains("dispenser") || NESTED_REWARD.matcher(path).matches()) {
            return false;
        }
        if (path.startsWith("chests/")) {
            return true;
        }
        return !key.identifier().getNamespace().equals("minecraft")
                && ((LootTableBuilderAccessor) table).libri$getParamSet() == LootContextParamSets.CHEST;
    }

    private static LootPool.Builder createArtifactPool() {
        LootPool.Builder pool = LootPool.lootPool()
                .setRolls(Holder.direct(new ConstantValue(1)))
                .when(LootItemRandomChanceCondition.randomChance(ARTIFACT_CHANCE));
        for (Item artifact : ModArtifacts.artifacts()) {
            // Flight is far stronger than the rest, so the Angel Ring stays ten times rarer.
            pool.add(LootItem.lootTableItem(artifact).setWeight(artifact == ModArtifacts.ANGEL_RING ? 1 : 10));
        }
        return pool;
    }

    /** One raw stone; the legendary ones are the rarest. */
    private static LootPool.Builder createGemPool() {
        LootPool.Builder pool = LootPool.lootPool()
                .setRolls(Holder.direct(new ConstantValue(1)))
                .when(LootItemRandomChanceCondition.randomChance(GEM_CHANCE));
        for (Gem gem : Gem.values()) {
            if (gem.fromSky()) continue;
            pool.add(LootItem.lootTableItem(ModGems.raw(gem)).setWeight(switch (gem.rank) {
                case COMMON -> 12;
                case RARE -> 5;
                case LEGENDARY -> 1;
            }));
        }
        return pool;
    }

    private static float getAngelRingNetherChance(ResourceKey<LootTable> key) {
        Identifier id = key.identifier();
        if (id.equals(BASTION_TREASURE)) {
            return 0.04f;
        }
        if (id.equals(NETHER_BRIDGE)) {
            return 0.025f;
        }
        for (Identifier bastionTable : BASTION_COMMON_TABLES) {
            if (id.equals(bastionTable)) {
                return 0.015f;
            }
        }
        return 0f;
    }

    private static LootPool.Builder createAngelRingPool(float chance) {
        return LootPool.lootPool()
                .setRolls(Holder.direct(new ConstantValue(1)))
                .when(LootItemRandomChanceCondition.randomChance(chance))
                .add(LootItem.lootTableItem(ModArtifacts.ANGEL_RING));
    }

}
