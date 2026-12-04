package com.libri.mixin;

import com.libri.config.ModConfig;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
public class EnchantmentLevelMixin {

    @Inject(method = "getMaxLevel", at = @At("RETURN"), cancellable = true)
    private void onGetMaxLevel(CallbackInfoReturnable<Integer> cir) {
        ModConfig config = ModConfig.get();
        if (config.enchantmentMaxLevelMode == ModConfig.EnchantmentMaxLevelMode.VANILLA) return;
        if (cir.getReturnValueI() >= 2) {
            cir.setReturnValue(config.enchantmentCustomMaxLevel);
        }
    }

    @Inject(method = "getMinCost", at = @At("RETURN"), cancellable = true)
    private void onGetMinPower(int level, CallbackInfoReturnable<Integer> cir) {
        ModConfig config = ModConfig.get();
        if (config.enchantmentMaxLevelMode == ModConfig.EnchantmentMaxLevelMode.VANILLA) return;

        Enchantment self = (Enchantment) (Object) this;
        int vanillaMax = self.definition().maxLevel();
        if (vanillaMax < 2) return;

        int maxLvl = config.enchantmentCustomMaxLevel;
        if (maxLvl <= 1) return;

        int clampedLevel = Math.max(1, Math.min(level, maxLvl));
        int min1 = Math.min(self.definition().minCost().calculate(1), 25);
        int vanillaTopMin = self.definition().minCost().calculate(vanillaMax);
        int topMin = Math.max(min1, Math.min(vanillaTopMin, 28));

        int scaledMin = min1 + (int) Math.round((double) (clampedLevel - 1) * (topMin - min1) / Math.max(1, maxLvl - 1));
        cir.setReturnValue(scaledMin);
    }

    @Inject(method = "getMaxCost", at = @At("RETURN"), cancellable = true)
    private void onGetMaxPower(int level, CallbackInfoReturnable<Integer> cir) {
        ModConfig config = ModConfig.get();
        if (config.enchantmentMaxLevelMode == ModConfig.EnchantmentMaxLevelMode.VANILLA) return;

        Enchantment self = (Enchantment) (Object) this;
        if (self.definition().maxLevel() < 2) return;

        int minCost = self.getMinCost(level);
        cir.setReturnValue(Math.max(minCost + 25, Math.max(cir.getReturnValueI(), 50)));
    }
}
