package com.libri.mixin;

import com.libri.client.gui.ArtifactsTabOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CreativeModeInventoryScreen.class)
public class CreativeScreenArtifactsMixin {

    @Inject(method = "extractBackground", at = @At("TAIL"))
    private void libri$drawCreativeArtifactPanelBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ArtifactsTabOverlay.renderPanelBackground((AbstractContainerScreen<?>) (Object) this, graphics);
    }

    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
    private void libri$preventCreativeOutsideDrop(double mouseX, double mouseY, int leftPos, int topPos, CallbackInfoReturnable<Boolean> cir) {
        if (ArtifactsTabOverlay.isInsidePanel((AbstractContainerScreen<?>) (Object) this, mouseX, mouseY)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("HEAD"), cancellable = true)
    private void libri$creativeQuickEquip(Slot slot, int slotId, int button, ContainerInput input, CallbackInfo ci) {
        if (input == ContainerInput.QUICK_MOVE) {
            if (ArtifactsTabOverlay.handleQuickMoveFromInventory((AbstractContainerScreen<?>) (Object) this, slot)) {
                ci.cancel();
            }
        }
    }
}
