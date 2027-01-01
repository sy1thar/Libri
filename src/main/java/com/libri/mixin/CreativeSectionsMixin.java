package com.libri.mixin;

import com.libri.ModCreativeTab;
import com.libri.client.gui.CreativeSections;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;

/** Splits the Libri creative tab into sections. */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeSectionsMixin {
    @Shadow
    private static CreativeModeTab selectedTab;

    @Shadow
    protected abstract void selectTab(CreativeModeTab tab);

    @Unique
    private int libri$left() {
        return ((AbstractContainerScreenAccessor) this).libri$getLeftPos();
    }

    @Unique
    private int libri$top() {
        return ((AbstractContainerScreenAccessor) this).libri$getTopPos();
    }

    @ModifyExpressionValue(method = "selectTab", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CreativeModeTab;getDisplayItems()Ljava/util/Collection;"))
    private Collection<ItemStack> libri$showSection(Collection<ItemStack> items) {
        return ModCreativeTab.isLibriTab(selectedTab) ? CreativeSections.filter(items) : items;
    }

    @ModifyVariable(method = "refreshCurrentTabContents", at = @At("HEAD"), argsOnly = true)
    private Collection<ItemStack> libri$refreshSection(Collection<ItemStack> items) {
        return ModCreativeTab.isLibriTab(selectedTab) ? CreativeSections.filter(items) : items;
    }

    @Inject(method = "extractBackground", at = @At("TAIL"))
    private void libri$drawSections(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (ModCreativeTab.isLibriTab(selectedTab)) CreativeSections.draw(graphics, libri$left(), libri$top());
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void libri$nameSection(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (ModCreativeTab.isLibriTab(selectedTab)) CreativeSections.drawTooltip(graphics, Minecraft.getInstance().font, mouseX, mouseY, libri$left(), libri$top());
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void libri$chooseSection(MouseButtonEvent event, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        if (!ModCreativeTab.isLibriTab(selectedTab)) return;
        var section = CreativeSections.at(event.x(), event.y(), libri$left(), libri$top());
        if (section == null) return;
        CreativeSections.choose(section);
        selectTab(selectedTab);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        cir.setReturnValue(true);
    }

    /** A click on a section must not throw away the item on the cursor. */
    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
    private void libri$sectionsAreInside(double mouseX, double mouseY, int left, int top, CallbackInfoReturnable<Boolean> cir) {
        if (ModCreativeTab.isLibriTab(selectedTab) && CreativeSections.at(mouseX, mouseY, left, top) != null) cir.setReturnValue(false);
    }
}
