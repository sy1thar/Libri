package com.libri.enchantment;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.function.Supplier;

/**
 * Enchantments come from the alchemy table only. Loot functions and mob equipment are switched off in
 * LootEnchantmentMixin and EnchantmentHelperMixin; this class cleans the villager trades.
 */
public final class EnchantmentSources {
    private static final ThreadLocal<Boolean> CREATING_TRADE = ThreadLocal.withInitial(() -> false);

    private EnchantmentSources() {}

    /** Trades still roll their enchantments, because an offer that ends up without any is discarded by its own rules. */
    public static <T> T whileCreatingTrade(Supplier<T> action) {
        CREATING_TRADE.set(true);
        try {
            return action.get();
        } finally {
            CREATING_TRADE.set(false);
        }
    }

    public static boolean isLootEnchantingDisabled() {
        return !CREATING_TRADE.get();
    }

    public static boolean isEnchantedBook(ItemStack stack) {
        return !stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty();
    }

    /** Gear is still sold, but without enchantments. */
    public static void stripGear(ItemStack stack) {
        if (stack.isEnchanted()) {
            stack.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        }
    }

    /** Also covers villagers that got their trades before this rule existed, and trades of other mods. */
    public static void cleanOffers(MerchantOffers offers) {
        offers.removeIf(offer -> isEnchantedBook(offer.getResult()));
        offers.forEach(offer -> stripGear(offer.getResult()));
    }
}
