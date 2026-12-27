package com.libri.mixin;

import com.libri.enchantment.EnchantmentSources;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractVillager.class)
public class AbstractVillagerMixin {
    @Inject(method = "getOffers", at = @At("RETURN"))
    private void libri$cleanOldOffers(CallbackInfoReturnable<MerchantOffers> cir) {
        EnchantmentSources.cleanOffers(cir.getReturnValue());
    }
}
