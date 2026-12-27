package com.libri.client.gui;

import com.libri.LibriMod;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import com.libri.artifact.ArtifactContainer;
import com.libri.artifact.ArtifactHolder;
import com.libri.artifact.ArtifactSlotType;
import com.libri.mixin.AbstractContainerScreenAccessor;
import com.libri.mixin.AbstractRecipeBookScreenAccessor;
import com.libri.network.ModNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ArtifactsTabOverlay {
    // Measured on textures/gui/artifact_panel_<belt columns>.png. The main column touches the inventory on its left side.
    private static final int MAIN_WIDTH = 30;
    private static final int PANEL_OVERLAP = 2;
    private static final int PANEL_OFFSET_Y = 4;
    private static final int PANEL_HEIGHT = 146;
    private static final int COLUMN_HEIGHT = 114;
    private static final int SLOT_X = 6;
    private static final int SLOT_Y = 12;
    private static final int BELT_SLOT_Y = 122;
    private static final int SLOT_STEP = 18;
    private static final Identifier[] PANELS = new Identifier[ArtifactContainer.MAX_BELT_COLUMNS + 1];

    static {
        for (int i = 0; i < PANELS.length; i++) {
            PANELS[i] = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "textures/gui/artifact_panel_" + i + ".png");
        }
    }

    /** Place of the panel for the belt that is worn right now. */
    private record Layout(int x, int y, int columns) {
        static Layout of(AbstractContainerScreen<?> screen, ArtifactContainer artifacts) {
            AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) screen;
            int columns = artifacts.extraSlots() / ArtifactContainer.SLOTS_PER_COLUMN;
            int x = accessor.libri$getLeftPos() + PANEL_OVERLAP - MAIN_WIDTH - extraWidth(columns);
            return new Layout(x, accessor.libri$getTopPos() + PANEL_OFFSET_Y, columns);
        }

        private static int extraWidth(int columns) {
            return columns == 0 ? 0 : columns * SLOT_STEP + 8;
        }

        int width() {
            return MAIN_WIDTH + extraWidth(columns);
        }

        int slotCount() {
            return ArtifactContainer.BASE_SLOTS + columns * ArtifactContainer.SLOTS_PER_COLUMN;
        }

        int slotX(int slot) {
            if (slot < ArtifactContainer.BASE_SLOTS) {
                return x + extraWidth(columns) + SLOT_X;
            }
            // The first belt column lies next to the main one.
            int column = (slot - ArtifactContainer.BASE_SLOTS) / ArtifactContainer.SLOTS_PER_COLUMN;
            return x + SLOT_X + (columns - 1 - column) * SLOT_STEP;
        }

        int slotY(int slot) {
            if (slot == ArtifactSlotType.BELT.index()) {
                return y + BELT_SLOT_Y;
            }
            int row = slot < ArtifactContainer.BASE_SLOTS
                    ? (slot > ArtifactSlotType.BELT.index() ? slot - 1 : slot)
                    : (slot - ArtifactContainer.BASE_SLOTS) % ArtifactContainer.SLOTS_PER_COLUMN;
            return y + SLOT_Y + row * SLOT_STEP;
        }

        boolean contains(double mouseX, double mouseY) {
            int mainX = x + extraWidth(columns);
            return mouseY >= y && mouseX < x + width()
                    && (mouseX >= mainX ? mouseY < y + PANEL_HEIGHT : mouseX >= x && mouseY < y + COLUMN_HEIGHT);
        }
    }

    private static ArtifactContainer artifacts() {
        Player player = Minecraft.getInstance().player;
        return player == null ? null : ((ArtifactHolder) player).libri$getArtifacts();
    }

    private static boolean open = false;

    private ArtifactsTabOverlay() {}

    public static boolean isOpen() {
        return open;
    }

    public static void setOpen(boolean value) {
        open = value;
    }

    public static void toggle(AbstractContainerScreen<?> screen) {
        open = !open;
        if (open && screen instanceof AbstractRecipeBookScreen<?> recipeScreen) {
            var recipeBook = ((AbstractRecipeBookScreenAccessor) recipeScreen).libri$getRecipeBookComponent();
            if (recipeBook.isVisible()) {
                recipeBook.toggleVisibility();
                AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) screen;
                accessor.libri$setLeftPos(recipeBook.updateScreenPosition(screen.width, accessor.libri$getImageWidth()));
            }
        }
    }

    public static boolean isSupportedScreen(AbstractContainerScreen<?> screen) {
        if (screen instanceof InventoryScreen) {
            return true;
        }
        return screen instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen();
    }

    public static boolean isOpenFor(AbstractContainerScreen<?> screen) {
        if (!open) {
            return false;
        }
        if (!isSupportedScreen(screen)) {
            if (screen instanceof CreativeModeInventoryScreen) {
                open = false;
            }
            return false;
        }
        return true;
    }

    public static boolean isInsidePanel(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        ArtifactContainer artifacts = artifacts();
        return artifacts != null && isOpenFor(screen) && Layout.of(screen, artifacts).contains(mouseX, mouseY);
    }

    public static int getHoveredSlot(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        ArtifactContainer artifacts = artifacts();
        if (artifacts == null || !isOpenFor(screen)) {
            return -1;
        }
        Layout layout = Layout.of(screen, artifacts);
        for (int i = 0; i < layout.slotCount(); i++) {
            int x = layout.slotX(i);
            int y = layout.slotY(i);
            if (mouseX >= x && mouseX < x + SLOT_STEP && mouseY >= y && mouseY < y + SLOT_STEP) {
                return i;
            }
        }
        return -1;
    }

    public static void renderPanelBackground(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics) {
        ArtifactContainer artifacts = artifacts();
        if (artifacts == null || !isOpenFor(screen)) {
            return;
        }
        Layout layout = Layout.of(screen, artifacts);
        graphics.blit(RenderPipelines.GUI_TEXTURED, PANELS[layout.columns()], layout.x(), layout.y(), 0.0f, 0.0f,
                layout.width(), PANEL_HEIGHT, layout.width(), PANEL_HEIGHT);
        for (ArtifactSlotType type : ArtifactSlotType.values()) {
            if (artifacts.getItem(type.index()).isEmpty()) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, type.emptySlotTexture(),
                        layout.slotX(type.index()) + 1, layout.slotY(type.index()) + 1, 0.0f, 0.0f, 16, 16, 16, 16);
            }
        }
    }

    public static void renderPanelItems(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        ArtifactContainer artifacts = artifacts();
        if (artifacts == null || !isOpenFor(screen)) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        Layout layout = Layout.of(screen, artifacts);
        int hovered = getHoveredSlot(screen, mouseX, mouseY);
        for (int i = 0; i < layout.slotCount(); i++) {
            int x = layout.slotX(i) + 1;
            int y = layout.slotY(i) + 1;
            ItemStack stack = artifacts.getItem(i);
            if (!stack.isEmpty()) {
                graphics.item(stack, x, y);
                graphics.itemDecorations(font, stack, x, y);
            }
            if (i == hovered) {
                graphics.fill(x, y, x + 16, y + 16, 0x80FFFFFF);
            }
        }
    }

    public static void renderTooltip(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int slot = getHoveredSlot(screen, mouseX, mouseY);
        if (slot < 0 || !screen.getMenu().getCarried().isEmpty()) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        ItemStack stack = artifacts().getItem(slot);
        if (!stack.isEmpty()) {
            graphics.setTooltipForNextFrame(font, stack, mouseX, mouseY);
            return;
        }
        ArtifactSlotType type = ArtifactSlotType.byIndex(slot);
        graphics.setTooltipForNextFrame(font,
                type != null ? type.tooltip() : Component.translatable("tooltip.libri.artifact_slot.any"), mouseX, mouseY);
    }

    public static boolean handleMouseClicked(AbstractContainerScreen<?> screen, double mouseX, double mouseY, int button) {
        int slotIndex = getHoveredSlot(screen, mouseX, mouseY);
        if (slotIndex < 0) {
            return false;
        }

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) {
            return false;
        }

        if (!player.isCreative()) {
            ClientPlayNetworking.send(new ModNetworking.ArtifactSlotClickPayload(slotIndex, button, mc.hasShiftDown()));
            return true;
        }

        ArtifactContainer artifacts = ((ArtifactHolder) player).libri$getArtifacts();
        ItemStack current = artifacts.getItem(slotIndex);
        ItemStack carried = screen.getMenu().getCarried();

        if (mc.hasShiftDown()) {
            if (!current.isEmpty()) {
                int free = player.getInventory().getFreeSlot();
                if (free >= 0) {
                    player.getInventory().setItem(free, current.copy());
                    int menuSlot = free < 9 ? 36 + free : free;
                    if (mc.gameMode != null) {
                        mc.gameMode.handleCreativeModeItemAdd(current.copy(), menuSlot);
                    }
                }
                artifacts.setItem(slotIndex, ItemStack.EMPTY);
                ClientPlayNetworking.send(new ModNetworking.ArtifactCreativeSetPayload(slotIndex, ItemStack.EMPTY));
            }
            return true;
        }

        if (carried.isEmpty()) {
            if (!current.isEmpty()) {
                screen.getMenu().setCarried(current.copy());
                artifacts.setItem(slotIndex, ItemStack.EMPTY);
                ClientPlayNetworking.send(new ModNetworking.ArtifactCreativeSetPayload(slotIndex, ItemStack.EMPTY));
            }
        } else if (artifacts.canPlaceItem(slotIndex, carried)) {
            if (current.isEmpty()) {
                ItemStack one = carried.split(1);
                screen.getMenu().setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
                artifacts.setItem(slotIndex, one);
                ClientPlayNetworking.send(new ModNetworking.ArtifactCreativeSetPayload(slotIndex, one));
            } else if (carried.getCount() == 1) {
                ItemStack newStack = carried.copy();
                screen.getMenu().setCarried(current.copy());
                artifacts.setItem(slotIndex, newStack);
                ClientPlayNetworking.send(new ModNetworking.ArtifactCreativeSetPayload(slotIndex, newStack));
            }
        }
        return true;
    }

    public static boolean handleQuickMoveFromInventory(AbstractContainerScreen<?> screen, Slot slot) {
        if (!isOpenFor(screen) || slot == null || !slot.hasItem()) {
            return false;
        }

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || slot.container != player.getInventory()) {
            return false;
        }

        ArtifactContainer artifacts = ((ArtifactHolder) player).libri$getArtifacts();
        int targetSlot = artifacts.findFreeSlot(slot.getItem());
        if (targetSlot < 0) {
            return false;
        }

        if (!player.isCreative()) {
            ClientPlayNetworking.send(new ModNetworking.ArtifactQuickEquipPayload(slot.getContainerSlot()));
            return true;
        }

        ItemStack stack = slot.getItem().copy();
        ItemStack one = stack.split(1);
        slot.set(stack);
        int invSlot = slot.getContainerSlot();
        int menuSlot = invSlot < 9 ? 36 + invSlot : invSlot;
        if (mc.gameMode != null) {
            mc.gameMode.handleCreativeModeItemAdd(stack, menuSlot);
        }
        artifacts.setItem(targetSlot, one);
        ClientPlayNetworking.send(new ModNetworking.ArtifactCreativeSetPayload(targetSlot, one));
        return true;
    }
}
