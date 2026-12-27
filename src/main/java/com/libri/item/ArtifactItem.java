package com.libri.item;

import com.libri.artifact.ArtifactSlotType;
import net.minecraft.world.item.Item;

/** Wearable artifact. Its effect lives in {@link com.libri.artifact.ArtifactEffects}, its text in the language files. */
public class ArtifactItem extends Item {
    private final ArtifactSlotType type;

    public ArtifactItem(Properties properties, ArtifactSlotType type) {
        super(properties);
        this.type = type;
    }

    public ArtifactSlotType type() {
        return type;
    }
}
