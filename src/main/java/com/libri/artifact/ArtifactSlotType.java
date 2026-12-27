package com.libri.artifact;

import com.libri.LibriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public enum ArtifactSlotType {
    RING(0, "ring"),
    NECKLACE(1, "necklace"),
    PENDANT(2, "pendant"),
    BRACELET(3, "bracelet"),
    BELT(4, "belt"),
    CHARM(5, "charm");

    private final int index;
    private final String id;
    private final TagKey<Item> itemTag;
    private final Identifier emptySlotTexture;
    private final Component tooltip;

    ArtifactSlotType(int index, String id) {
        this.index = index;
        this.id = id;
        this.itemTag = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "artifacts/" + id));
        this.emptySlotTexture = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "textures/gui/slot/empty_slot_" + id + ".png");
        this.tooltip = Component.translatable("tooltip.libri.artifact_slot." + id);
    }

    public int index() {
        return index;
    }

    public String id() {
        return id;
    }

    public TagKey<Item> itemTag() {
        return itemTag;
    }

    public Identifier emptySlotTexture() {
        return emptySlotTexture;
    }

    public Component tooltip() {
        return tooltip;
    }

    public boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && stack.is(itemTag);
    }

    public static ArtifactSlotType byIndex(int index) {
        ArtifactSlotType[] values = values();
        if (index < 0 || index >= values.length) {
            return null;
        }
        return values[index];
    }

    /** True for everything that fits an artifact slot. Belts only add slots, so they do not count. */
    public static boolean isArtifact(ItemStack stack) {
        for (ArtifactSlotType type : values()) {
            if (type != BELT && type.accepts(stack)) {
                return true;
            }
        }
        return false;
    }
}
