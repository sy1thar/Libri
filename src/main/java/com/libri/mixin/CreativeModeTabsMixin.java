package com.libri.mixin;

import com.libri.enchantment.ModEnchantmentHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreativeModeTabs.class)
public class CreativeModeTabsMixin {

    /** Every book has level I, higher levels come from the rune altar only. Libri's own books are in Libri's tab. */
    @Inject(
            method = {
                    "generateEnchantmentBookTypesOnlyMaxLevel(Lnet/minecraft/world/item/CreativeModeTab$Output;Lnet/minecraft/core/HolderLookup;Lnet/minecraft/world/item/CreativeModeTab$TabVisibility;)V",
                    "generateEnchantmentBookTypesAllLevels(Lnet/minecraft/world/item/CreativeModeTab$Output;Lnet/minecraft/core/HolderLookup;Lnet/minecraft/world/item/CreativeModeTab$TabVisibility;)V"
            },
            at = @At("HEAD"),
            cancellable = true
    )
    private static void libri$onlyFirstLevel(CreativeModeTab.Output output, HolderLookup<Enchantment> lookup, CreativeModeTab.TabVisibility visibility, CallbackInfo ci) {
        lookup.listElements().filter(enchantment -> !ModEnchantmentHelper.isModEnchantment(enchantment))
                .forEach(enchantment -> output.accept(EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, 1)), visibility));
        ci.cancel();
    }
}
