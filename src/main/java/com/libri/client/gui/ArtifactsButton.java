package com.libri.client.gui;

import com.libri.LibriMod;
import com.libri.mixin.AbstractContainerScreenAccessor;
import com.libri.network.ModNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class ArtifactsButton extends Button {
    private static final ItemStack ICON_STACK = new ItemStack(LibriMod.ANGEL_RING);

    private final AbstractContainerScreen<?> parent;
    private final int offsetX;
    private final int offsetY;

    public ArtifactsButton(AbstractContainerScreen<?> parent, int offsetX, int offsetY, int width, int height) {
        super(
                ((AbstractContainerScreenAccessor) parent).libri$getLeftPos() + offsetX,
                ((AbstractContainerScreenAccessor) parent).libri$getTopPos() + offsetY,
                width,
                height,
                Component.empty(),
                btn -> ClientPlayNetworking.send(ModNetworking.OpenArtifactsPayload.INSTANCE),
                DEFAULT_NARRATION
        );
        this.parent = parent;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        setTooltip(Tooltip.create(Component.translatable("gui.libri.artifacts.button")));
    }

    public void syncPosition() {
        AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) parent;
        this.setX(accessor.libri$getLeftPos() + offsetX);
        this.setY(accessor.libri$getTopPos() + offsetY);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        syncPosition();
        this.extractDefaultSprite(graphics);
        int iconX = this.getX() + (this.width - 16) / 2;
        int iconY = this.getY() + (this.height - 16) / 2;
        graphics.item(ICON_STACK, iconX, iconY);
    }
}
