package com.libri.artifact;

import com.libri.item.BeltItem;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

public class ArtifactContainer extends SimpleContainer {
    /** Typed slots; their indices are saved with the player, so they must not move. */
    public static final int BASE_SLOTS = ArtifactSlotType.values().length;
    public static final int SLOTS_PER_COLUMN = 5;
    public static final int MAX_BELT_COLUMNS = 3;
    public static final int SLOT_COUNT = BASE_SLOTS + MAX_BELT_COLUMNS * SLOTS_PER_COLUMN;

    public ArtifactContainer() {
        super(SLOT_COUNT);
    }

    /** Universal slots opened by the worn belt. */
    public int extraSlots() {
        return getItem(ArtifactSlotType.BELT.index()).getItem() instanceof BeltItem belt ? belt.extraSlots() : 0;
    }

    public boolean isOpen(int slot) {
        return slot >= 0 && slot < BASE_SLOTS + extraSlots();
    }

    /** First free slot for the stack: its own typed slot, then the universal ones. */
    public int findFreeSlot(ItemStack stack) {
        for (int i = 0; i < BASE_SLOTS + extraSlots(); i++) {
            if (getItem(i).isEmpty() && canPlaceItem(i, stack)) {
                return i;
            }
        }
        return -1;
    }

    /** Takes out everything that lies in slots the current belt no longer opens. */
    public List<ItemStack> takeOutOfClosedSlots() {
        List<ItemStack> removed = new ArrayList<>();
        for (int i = BASE_SLOTS + extraSlots(); i < SLOT_COUNT; i++) {
            if (!getItem(i).isEmpty()) {
                removed.add(getItem(i));
                setItem(i, ItemStack.EMPTY);
            }
        }
        return removed;
    }

    public boolean hasItem(Item item) {
        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack stack = getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        ArtifactSlotType type = ArtifactSlotType.byIndex(slot);
        return type != null ? type.accepts(stack) : isOpen(slot) && ArtifactSlotType.isArtifact(stack);
    }

    public void copyFrom(ArtifactContainer other) {
        for (int i = 0; i < getContainerSize(); i++) {
            setItem(i, other.getItem(i).copy());
        }
    }

    public List<ItemStack> toSyncList() {
        List<ItemStack> list = new ArrayList<>(SLOT_COUNT);
        for (int i = 0; i < SLOT_COUNT; i++) {
            list.add(getItem(i).copy());
        }
        return list;
    }

    public void applySync(List<ItemStack> items) {
        clearContent();
        int count = Math.min(SLOT_COUNT, items.size());
        for (int i = 0; i < count; i++) {
            setItem(i, items.get(i).copy());
        }
    }

    public void save(ValueOutput output) {
        ContainerHelper.saveAllItems(output, getItems());
    }

    public void load(ValueInput input) {
        clearContent();
        ContainerHelper.loadAllItems(input, getItems());
    }
}
