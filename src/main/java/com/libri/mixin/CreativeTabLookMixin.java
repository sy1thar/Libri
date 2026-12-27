package com.libri.mixin;

import com.libri.LibriMod;
import com.libri.ModCreativeTab;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Draws the Libri creative tab with its own tab, scroller and title color; its background is set on the tab itself. */
@Mixin(CreativeModeInventoryScreen.class)
public class CreativeTabLookMixin {
    @Shadow
    private static CreativeModeTab selectedTab;

    @Unique
    private static final Identifier LIBRI$SELECTED = libri$texture("creative_tab_selected");
    @Unique
    private static final Identifier LIBRI$UNSELECTED = libri$texture("creative_tab_unselected");
    @Unique
    private static final Identifier LIBRI$SCROLLER = libri$texture("creative_scroller");

    @Unique
    private static Identifier libri$texture(String name) {
        return Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "textures/gui/" + name + ".png");
    }

    @WrapOperation(method = "extractTabButton", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void libri$drawTab(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height,
                               Operation<Void> original, @Local(argsOnly = true) CreativeModeTab tab) {
        // The texture is drawn for the top row only.
        if (ModCreativeTab.isLibriTab(tab) && tab.row() == CreativeModeTab.Row.TOP) {
            graphics.blit(pipeline, tab == selectedTab ? LIBRI$SELECTED : LIBRI$UNSELECTED, x, y, 0.0f, 0.0f, width, height, width, height);
        } else {
            original.call(graphics, pipeline, sprite, x, y, width, height);
        }
    }

    @WrapOperation(method = "extractBackground", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void libri$drawScroller(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height,
                                    Operation<Void> original) {
        if (ModCreativeTab.isLibriTab(selectedTab)) {
            graphics.blit(pipeline, LIBRI$SCROLLER, x, y, 0.0f, 0.0f, width, height, width, height);
        } else {
            original.call(graphics, pipeline, sprite, x, y, width, height);
        }
    }

    @WrapOperation(method = "extractLabels", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"))
    private void libri$drawTitle(GuiGraphicsExtractor graphics, Font font, Component title, int x, int y, int color, boolean shadow,
                                 Operation<Void> original) {
        boolean libri = ModCreativeTab.isLibriTab(selectedTab);
        original.call(graphics, font, title, x, y, libri ? 0xFFFFE296 : color, libri || shadow);
    }
}
