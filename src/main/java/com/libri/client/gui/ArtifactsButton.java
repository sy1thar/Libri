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
    private static final Identifier NORMAL = texture("normal");
    private static final Identifier HOVERED = texture("hover");
    private static final Identifier OPEN = texture("open");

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

    private static Identifier texture(String state) {
        return Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "textures/gui/artifact_button_" + state + ".png");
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
        Identifier texture = ArtifactsTabOverlay.isOpenFor(parent) ? OPEN : isHoveredOrFocused() ? HOVERED : NORMAL;
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, getX(), getY(), 0.0f, 0.0f, width, height, width, height);
    }
}
