package com.libri.artifact;

import com.libri.LibriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class ArtifactContainer extends SimpleContainer {
    public static final int SLOT_COUNT = 6;
    public static final TagKey<Item> ARTIFACT_TAG = TagKey.create(
            Registries.ITEM,
            Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "artifacts")
    );

    public ArtifactContainer() {
        super(SLOT_COUNT);
    }

    public static boolean isArtifact(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ARTIFACT_TAG);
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
        return isArtifact(stack);
    }

    public void copyFrom(ArtifactContainer other) {
        for (int i = 0; i < getContainerSize(); i++) {
            setItem(i, other.getItem(i).copy());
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
