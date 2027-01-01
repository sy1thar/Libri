package com.libri.mixin;

import com.libri.gem.Gem;
import com.libri.gem.GemPerks;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
public class VillagerGemMixin {
    @Inject(method = "updateSpecialPrices", at = @At("TAIL"))
    private void libri$discountForCitrine(Player player, CallbackInfo ci) {
        float citrine = GemPerks.armor(player, Gem.CITRINE);
        if (citrine == 0) return;
        for (var offer : ((Villager) (Object) this).getOffers()) {
            offer.addToSpecialPriceDiff(-Math.max(1, Math.round(offer.getBaseCostA().getCount() * 0.1f * citrine)));
        }
    }
}
