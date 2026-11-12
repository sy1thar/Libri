package com.libri.artifact;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class ArtifactMenu extends AbstractContainerMenu {
    public static final int ARTIFACT_SLOT_X = 35;
    public static final int ARTIFACT_SLOT_Y = 20;
    public static MenuType<ArtifactMenu> TYPE;

    private final Container artifactContainer;

    public ArtifactMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new ArtifactContainer());
    }

    public ArtifactMenu(int containerId, Inventory playerInventory, Container artifactContainer) {
        super(TYPE, containerId);
        checkContainerSize(artifactContainer, ArtifactContainer.SLOT_COUNT);
        this.artifactContainer = artifactContainer;
        artifactContainer.startOpen(playerInventory.player);

        for (int i = 0; i < ArtifactContainer.SLOT_COUNT; i++) {
            addSlot(new Slot(artifactContainer, i, ARTIFACT_SLOT_X + i * 18, ARTIFACT_SLOT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return ArtifactContainer.isArtifact(stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }

        addStandardInventorySlots(playerInventory, 8, 54);
    }

    @Override
    public boolean stillValid(Player player) {
        return artifactContainer.stillValid(player);
    }

    @Override
    public void clicked(int slotIndex, int buttonNum, ContainerInput containerInput, Player player) {
        super.clicked(slotIndex, buttonNum, containerInput, player);
        if (player instanceof ServerPlayer serverPlayer) {
            ArtifactEffects.syncFlight(serverPlayer);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack slotStack = slot.getItem();
        ItemStack copy = slotStack.copy();

        if (index < ArtifactContainer.SLOT_COUNT) {
            if (!moveItemStackTo(slotStack, ArtifactContainer.SLOT_COUNT, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (ArtifactContainer.isArtifact(slotStack)) {
            if (!moveItemStackTo(slotStack, 0, ArtifactContainer.SLOT_COUNT, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }

        if (slotStack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        if (player instanceof ServerPlayer serverPlayer) {
            ArtifactEffects.syncFlight(serverPlayer);
        }
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        artifactContainer.stopOpen(player);
        if (player instanceof ServerPlayer serverPlayer) {
            ArtifactEffects.syncFlight(serverPlayer);
        }
    }
}
