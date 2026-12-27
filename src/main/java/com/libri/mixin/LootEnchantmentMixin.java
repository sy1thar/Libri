package com.libri.mixin;

import com.libri.enchantment.EnchantmentSources;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import net.minecraft.world.level.storage.loot.functions.SetEnchantmentsFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Chests, fishing, bartering and every other loot table give plain items, in other mods too. */
@Mixin({EnchantRandomlyFunction.class, EnchantWithLevelsFunction.class, SetEnchantmentsFunction.class})
public class LootEnchantmentMixin {
    @Inject(method = "run", at = @At("HEAD"), cancellable = true)
    private void libri$keepLootPlain(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        if (EnchantmentSources.isLootEnchantingDisabled()) {
            cir.setReturnValue(stack);
        }
    }
}
