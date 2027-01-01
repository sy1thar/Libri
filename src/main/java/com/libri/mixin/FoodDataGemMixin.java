package com.libri.mixin;

import com.libri.gem.GemPerks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FoodData.class)
public class FoodDataGemMixin {
    @Shadow
    private int foodLevel;

    /** Food knows nothing about its owner; the owner comes with every tick. */
    @Unique
    private ServerPlayer libri$owner;

    @Inject(method = "tick", at = @At("HEAD"))
    private void libri$eatReserve(ServerPlayer player, CallbackInfo ci) {
        libri$owner = player;
        if (foodLevel < 20) foodLevel += GemPerks.takeFood(player);
    }

    @Inject(method = "add", at = @At("HEAD"))
    private void libri$keepSpareFood(int food, float saturation, CallbackInfo ci) {
        if (libri$owner != null) GemPerks.storeFood(libri$owner, foodLevel + food - 20);
    }
}
