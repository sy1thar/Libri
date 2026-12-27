package com.libri.enchantment;

import com.libri.LibriMod;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.List;
import java.util.Optional;

public class ModEnchantmentHelper {
    public static final CustomModelData CUSTOM_BOOK_MODEL =
            new CustomModelData(List.of(1.0f), List.of(), List.of(), List.of());
    public static final Identifier BOOK_MODEL_ID = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "book");

    public static int getLevel(ResourceKey<Enchantment> key, ItemStack stack) {
        if (stack.isEmpty()) return 0;
        return getLevel(key, EnchantmentHelper.getEnchantmentsForCrafting(stack));
    }

    public static int getLevel(ResourceKey<Enchantment> key, ItemEnchantments enchantments) {
        for (var entry : enchantments.entrySet()) {
            if (entry.getKey().is(key)) {
                return entry.getIntValue();
            }
        }
        return 0;
    }

    /** Experience Sacrifice gives for one stack: +50% per Looting level and per Sacrifice level above the first. */
    public static int getSacrificeXp(ItemStack stack, ItemEnchantments weapon) {
        int baseXp = stack.isDamageableItem() ? 5 : 2;
        float looting = 1.0f + getLevel(Enchantments.LOOTING, weapon) * 0.5f;
        float sacrifice = 1.0f + (getLevel(ModEnchantments.SACRIFICE, weapon) - 1) * 0.5f;
        return (int) (stack.getCount() * baseXp * looting * sacrifice);
    }

    public static boolean isModEnchantment(Holder<Enchantment> holder) {
        if (holder == null) return false;
        Optional<ResourceKey<Enchantment>> key = holder.unwrapKey();
        if (key.isPresent()) {
            return key.get().identifier().getNamespace().equals(LibriMod.MOD_ID);
        }
        Optional<String> registeredName = holder.getRegisteredNameIfPresent();
        if (registeredName.isPresent()) {
            return registeredName.get().startsWith(LibriMod.MOD_ID + ":");
        }
        return false;
    }

    public static boolean hasModEnchantment(ItemEnchantments enchantments) {
        if (enchantments == null || enchantments.isEmpty()) return false;
        for (var entry : enchantments.entrySet()) {
            if (isModEnchantment(entry.getKey())) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasModEnchantment(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (!stack.is(Items.ENCHANTED_BOOK)) return false;

        ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        if (hasModEnchantment(stored)) return true;

        ItemEnchantments regular = stack.get(DataComponents.ENCHANTMENTS);
        return hasModEnchantment(regular);
    }

    public static void applyCustomBookModel(ItemStack stack) {
        stack.set(DataComponents.CUSTOM_MODEL_DATA, CUSTOM_BOOK_MODEL);
        stack.set(DataComponents.ITEM_MODEL, BOOK_MODEL_ID);
    }

    public static void applyCustomBookModelIfModEnchanted(ItemStack stack) {
        if (hasModEnchantment(stack)) {
            applyCustomBookModel(stack);
        }
    }
}
