package com.libri.mixin;

import com.libri.client.gui.ArtifactsTabOverlay;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public class InventoryScreenArtifactsMixin {
    @Inject(method = "onRecipeBookButtonClick", at = @At("HEAD"))
    private void libri$closeArtifactsOnRecipeBook(CallbackInfo ci) {
        ArtifactsTabOverlay.setOpen(false);
    }
}
