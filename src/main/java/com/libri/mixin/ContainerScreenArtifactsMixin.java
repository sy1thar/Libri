package com.libri.mixin;

import com.libri.client.gui.ArtifactsTabOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public class ContainerScreenArtifactsMixin {

    @Inject(method = "extractBackground", at = @At("TAIL"))
    private void libri$drawArtifactPanelBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ArtifactsTabOverlay.renderPanelBackground((AbstractContainerScreen<?>) (Object) this, graphics);
    }

    @Inject(method = "extractContents", at = @At("TAIL"))
    private void libri$drawArtifactPanelItems(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ArtifactsTabOverlay.renderPanelItems((AbstractContainerScreen<?>) (Object) this, graphics, mouseX, mouseY);
    }

    @Inject(method = "extractTooltip", at = @At("TAIL"))
    private void libri$drawArtifactSlotTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        ArtifactsTabOverlay.renderTooltip((AbstractContainerScreen<?>) (Object) this, graphics, mouseX, mouseY);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void libri$handleArtifactPanelClick(MouseButtonEvent event, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        if (ArtifactsTabOverlay.handleMouseClicked(screen, event.x(), event.y(), event.button())) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
    private void libri$preventOutsideDropInsideArtifacts(double mouseX, double mouseY, int leftPos, int topPos, CallbackInfoReturnable<Boolean> cir) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        if (ArtifactsTabOverlay.isInsidePanel(screen, mouseX, mouseY)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
    private void libri$quickEquipFromInventory(Slot slot, int slotId, int button, ContainerInput input, CallbackInfo ci) {
        if (input == ContainerInput.QUICK_MOVE) {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
            if (ArtifactsTabOverlay.handleQuickMoveFromInventory(screen, slot)) {
                ci.cancel();
            }
        }
    }
}
