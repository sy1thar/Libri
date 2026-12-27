package com.libri.client.gui;

import com.libri.LibriMod;
import com.libri.mixin.AbstractContainerScreenAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class ArtifactsButton extends Button {
    private static final Identifier ICON_TEXTURE =
            Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "textures/gui/artifact_button.png");

    private final AbstractContainerScreen<?> parent;
    private final int offsetX;
    private final int offsetY;

    public ArtifactsButton(AbstractContainerScreen<?> parent, int offsetX, int offsetY) {
        super(
                ((AbstractContainerScreenAccessor) parent).libri$getLeftPos() + offsetX,
                ((AbstractContainerScreenAccessor) parent).libri$getTopPos() + offsetY,
                14,
                14,
                Component.empty(),
                btn -> ArtifactsTabOverlay.toggle(parent),
                DEFAULT_NARRATION
        );
        this.parent = parent;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        setTooltip(Tooltip.create(Component.translatable("gui.libri.artifacts.button")));
        syncState();
    }

    public void syncState() {
        boolean supported = ArtifactsTabOverlay.isSupportedScreen(parent);
        this.visible = supported;
        this.active = supported;
        if (!supported && parent instanceof CreativeModeInventoryScreen) {
            ArtifactsTabOverlay.setOpen(false);
        }

        AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) parent;
        this.setX(accessor.libri$getLeftPos() + offsetX);
        this.setY(accessor.libri$getTopPos() + offsetY);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        syncState();
        if (!this.visible) {
            return;
        }
        this.extractDefaultSprite(graphics);
        graphics.blit(RenderPipelines.GUI_TEXTURED, ICON_TEXTURE, this.getX() + 2, this.getY() + 2, 0.0f, 0.0f, 10, 10, 10, 10);
        if (ArtifactsTabOverlay.isOpenFor(parent)) {
            graphics.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + 1, 0xFFE6C24C);
            graphics.fill(this.getX(), this.getY() + this.height - 1, this.getX() + this.width, this.getY() + this.height, 0xFFE6C24C);
            graphics.fill(this.getX(), this.getY(), this.getX() + 1, this.getY() + this.height, 0xFFE6C24C);
            graphics.fill(this.getX() + this.width - 1, this.getY(), this.getX() + this.width, this.getY() + this.height, 0xFFE6C24C);
        }
    }
}
