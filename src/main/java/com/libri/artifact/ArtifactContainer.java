package com.libri.artifact;

import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

public class ArtifactContainer extends SimpleContainer {
    public static final int SLOT_COUNT = ArtifactSlotType.values().length;

    public ArtifactContainer() {
        super(SLOT_COUNT);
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
        return type != null && type.accepts(stack);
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
