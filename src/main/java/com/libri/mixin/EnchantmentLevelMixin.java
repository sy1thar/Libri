package com.libri.mixin;

import com.libri.config.ModConfig;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
public class EnchantmentLevelMixin {

    @Unique
    private static boolean libri$isPhoenix(Enchantment self) {
        return self.description().getContents() instanceof TranslatableContents tc
                && tc.getKey().equals("enchantment.libri.phoenix");
    }

    @Unique
    private static boolean libri$isModEnchantment(Enchantment self) {
        return self.description().getContents() instanceof TranslatableContents tc
                && tc.getKey().startsWith("enchantment.libri.");
    }

    @Unique
    private static int libri$getConfiguredMaxLevel(Enchantment self, int baseMaxLevel) {
        if (baseMaxLevel < 2 || libri$isPhoenix(self)) {
            return baseMaxLevel;
        }
        ModConfig config = ModConfig.get();
        if (libri$isModEnchantment(self)) {
            return config.modEnchantmentMaxLevelMode == ModConfig.EnchantmentMaxLevelMode.CUSTOM
                    ? config.modEnchantmentCustomMaxLevel
                    : baseMaxLevel;
        }
        return config.enchantmentMaxLevelMode == ModConfig.EnchantmentMaxLevelMode.CUSTOM
                ? config.enchantmentCustomMaxLevel
                : baseMaxLevel;
    }

    @Inject(method = "getMaxLevel", at = @At("RETURN"), cancellable = true)
    private void onGetMaxLevel(CallbackInfoReturnable<Integer> cir) {
        Enchantment self = (Enchantment) (Object) this;
        int baseMax = cir.getReturnValueI();
        int targetMax = libri$getConfiguredMaxLevel(self, baseMax);
        if (targetMax != baseMax) {
            cir.setReturnValue(targetMax);
        }
    }

    @Inject(method = "getMinCost", at = @At("RETURN"), cancellable = true)
    private void onGetMinPower(int level, CallbackInfoReturnable<Integer> cir) {
        Enchantment self = (Enchantment) (Object) this;
        int vanillaMax = self.definition().maxLevel();
        int maxLvl = libri$getConfiguredMaxLevel(self, vanillaMax);
        if (maxLvl == vanillaMax || maxLvl <= 1) return;

        int clampedLevel = Math.max(1, Math.min(level, maxLvl));
        int min1 = Math.min(self.definition().minCost().calculate(1), 25);
        int vanillaTopMin = self.definition().minCost().calculate(vanillaMax);
        int topMin = Math.max(min1, Math.min(vanillaTopMin, 28));

        int scaledMin = min1 + (int) Math.round((double) (clampedLevel - 1) * (topMin - min1) / Math.max(1, maxLvl - 1));
        cir.setReturnValue(scaledMin);
    }

    @Inject(method = "getMaxCost", at = @At("RETURN"), cancellable = true)
    private void onGetMaxPower(int level, CallbackInfoReturnable<Integer> cir) {
        Enchantment self = (Enchantment) (Object) this;
        int vanillaMax = self.definition().maxLevel();
        int maxLvl = libri$getConfiguredMaxLevel(self, vanillaMax);
        if (maxLvl == vanillaMax) return;

        int minCost = self.getMinCost(level);
        cir.setReturnValue(Math.max(minCost + 25, Math.max(cir.getReturnValueI(), 50)));
    }
}
