package com.libri.gem;

import net.minecraft.world.item.Item;

/** A gemstone as an item: raw from the ore, cut at the forge, or flawless, made of three cut ones. */
public class GemItem extends Item {
    public enum Stage { RAW, CUT, FLAWLESS }

    public final Gem gem;
    public final Stage stage;

    public GemItem(Properties properties, Gem gem, Stage stage) {
        super(properties);
        this.gem = gem;
        this.stage = stage;
    }

    /** How strong the powers are: a flawless stone is half as strong again. */
    public float strength() {
        return stage == Stage.FLAWLESS ? 1.5f : stage == Stage.CUT ? 1 : 0;
    }
}
