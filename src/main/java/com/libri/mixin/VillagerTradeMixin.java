package com.libri.mixin;

import com.libri.enchantment.EnchantmentSources;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.LootContext;
import org.spongepowered.asm.mixin.Mixin;

/** Without an offer for the enchanted book the villager picks another trade instead. */
@Mixin(VillagerTrade.class)
public class VillagerTradeMixin {
    @WrapMethod(method = "getOffer")
    private MerchantOffer libri$sellNoEnchantments(LootContext context, Operation<MerchantOffer> original) {
        MerchantOffer offer = EnchantmentSources.whileCreatingTrade(() -> original.call(context));
        if (offer == null || EnchantmentSources.isEnchantedBook(offer.getResult())) {
            return null;
        }
        EnchantmentSources.stripGear(offer.getResult());
        return offer;
    }
}
