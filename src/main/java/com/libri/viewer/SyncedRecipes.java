package com.libri.viewer;

import com.libri.recipe.AlchemyRecipe;
import com.libri.recipe.ModRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.Comparator;
import java.util.List;

/** The alchemy recipes the server has sent to this client. */
public final class SyncedRecipes {
    private SyncedRecipes() {}

    public static List<RecipeHolder<AlchemyRecipe>> alchemy() {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return List.of();
        }
        return connection.recipes().getSynchronizedRecipes().getAllOfType(ModRecipes.ALCHEMY).stream()
                .sorted(Comparator.comparing(holder -> holder.id().identifier()))
                .toList();
    }
}
