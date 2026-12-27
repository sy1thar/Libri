package com.libri.viewer;

import com.libri.LibriMod;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** One look of an alchemy recipe for every recipe viewer: the upper part of the alchemy table's screen. */
final class AlchemyRecipeLayout {
    static final Identifier ID = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "alchemy");
    /** Exactly WIDTH by HEIGHT: RRV stretches the whole file over the recipe. */
    static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "textures/gui/alchemy_recipe.png");
    static final int WIDTH = 160;
    static final int HEIGHT = 82;
    static final int BOOK_X = 43;
    static final int BOOK_Y = 33;
    static final int RESULT_X = 131;
    static final int RESULT_Y = 33;
    /** Slots of the four ingredients, clockwise from the top as in the menu. */
    static final int[][] INGREDIENTS = {{43, 4}, {72, 33}, {43, 62}, {14, 33}};
    static final int COST_X = 139;
    static final int COST_Y = 62;
    static final int COST_COLOR = 0xFF80FF6E;

    private AlchemyRecipeLayout() {}

    static Component title() {
        return LibriMod.ALCHEMY_TABLE.getName();
    }

    static Component cost(int levels) {
        return Component.translatable("container.libri.alchemy_table.cost", levels);
    }
}
