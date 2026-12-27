package com.libri.event;

import com.libri.LibriMod;
import com.libri.enchantment.ModEnchantments;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;

import java.util.List;

public class ModLootTables {
    private static final Identifier[] CHEST_TABLES = {
            Identifier.fromNamespaceAndPath("minecraft", "chests/simple_dungeon"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/abandoned_mineshaft"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/stronghold_library"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/stronghold_corridor"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/desert_pyramid"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/jungle_temple"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/woodland_mansion"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/ancient_city"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/end_city_treasure"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/bastion_treasure"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/pillager_outpost"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/nether_bridge"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/trial_chambers/reward")
    };

    private static final Identifier NETHER_BRIDGE = Identifier.fromNamespaceAndPath("minecraft", "chests/nether_bridge");
    private static final Identifier BASTION_TREASURE = Identifier.fromNamespaceAndPath("minecraft", "chests/bastion_treasure");
    private static final Identifier[] BASTION_COMMON_TABLES = {
            Identifier.fromNamespaceAndPath("minecraft", "chests/bastion_other"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/bastion_bridge"),
            Identifier.fromNamespaceAndPath("minecraft", "chests/bastion_hoglin_stable")
    };

    public static void register() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            // The source is not checked on purpose: vanilla's own trade_rebalance pack counts as a data pack
            // and replaces several of these tables, which would make Soulbound impossible to find.
            if (isChestTable(key)) {
                tableBuilder.withPool(createBookPool(registries, 0.15f, CHEST_ENCHANTMENTS));
            }
            if (key.identifier().equals(Identifier.fromNamespaceAndPath("minecraft", "chests/ancient_city"))) {
                tableBuilder.withPool(createBookPool(registries, 0.05f, List.of(ModEnchantments.SOULBOUND)));
            }

            float angelRingChance = getAngelRingNetherChance(key);
            if (angelRingChance > 0f) {
                tableBuilder.withPool(createAngelRingPool(angelRingChance));
            }
        });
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
                .add(LootItem.lootTableItem(LibriMod.ANGEL_RING));
    }

    private static boolean isChestTable(ResourceKey<LootTable> key) {
        for (Identifier id : CHEST_TABLES) {
            if (key.identifier().equals(id)) return true;
        }
        return false;
    }

    private static final List<ResourceKey<Enchantment>> CHEST_ENCHANTMENTS = List.of(
            ModEnchantments.ETERNITY,
            ModEnchantments.TELEKINESIS,
            ModEnchantments.PHOENIX,
            ModEnchantments.SACRIFICE,
            ModEnchantments.SWIFT_STRIKE,
            ModEnchantments.SMELTING_SPEED,
            ModEnchantments.FUEL_EFFICIENCY,
            ModEnchantments.SMELTING_TOUCH,
            ModEnchantments.KILN_TOUCH,
            ModEnchantments.HUSH,
            ModEnchantments.SIFTING,
            ModEnchantments.RESONANCE,
            ModEnchantments.TROPHY,
            ModEnchantments.PARALYSIS,
            ModEnchantments.CRUSHER,
            ModEnchantments.LUMBERJACK,
            ModEnchantments.SNOW_WALKER,
            ModEnchantments.NIGHT_VISION,
            ModEnchantments.LAVA_WALKER,
            ModEnchantments.WISDOM
    );

    private static LootPool.Builder createBookPool(HolderLookup.Provider registries, float chance, List<ResourceKey<Enchantment>> keys) {
        HolderLookup.RegistryLookup<Enchantment> registry = registries.lookupOrThrow(Registries.ENCHANTMENT);
        List<Holder.Reference<Enchantment>> options = keys.stream().map(registry::getOrThrow).toList();

        // Start from a plain book: the function turns it into an enchanted one. An enchanted book as
        // input fails the compatibility check for every enchantment and stays empty.
        return LootPool.lootPool()
                .setRolls(Holder.direct(new ConstantValue(1)))
                .when(LootItemRandomChanceCondition.randomChance(chance))
                .add(LootItem.lootTableItem(Items.BOOK))
                .apply(EnchantRandomlyFunction.randomEnchantment()
                        .withOneOf(HolderSet.direct(options))
                        .allowingIncompatibleEnchantments());
    }
}
