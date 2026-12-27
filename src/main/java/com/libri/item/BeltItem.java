package com.libri.item;

import net.minecraft.world.item.Item;

/** Not an artifact: it only opens additional universal artifact slots. */
public class BeltItem extends Item {
    private final int extraSlots;

    public BeltItem(Properties properties, int extraSlots) {
        super(properties);
        this.extraSlots = extraSlots;
    }

    public int extraSlots() {
        return extraSlots;
    }
}
