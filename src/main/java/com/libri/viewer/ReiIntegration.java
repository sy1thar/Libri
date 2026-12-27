package com.libri.viewer;

import com.libri.recipe.AlchemyRecipe;
import com.libri.recipe.ModRecipes;
import me.shedaniel.rei.api.common.display.DisplaySerializerRegistry;
import me.shedaniel.rei.api.common.plugins.REICommonPlugin;
import me.shedaniel.rei.api.common.registry.display.ServerDisplayRegistry;

/** Gives the alchemy table's book recipes to REI. */
public class ReiIntegration implements REICommonPlugin {
    @Override
    public void registerDisplays(ServerDisplayRegistry registry) {
        registry.beginRecipeFiller(AlchemyRecipe.class).filterType(ModRecipes.ALCHEMY).fill(AlchemyDisplay::of);
    }

    @Override
    public void registerDisplaySerializer(DisplaySerializerRegistry registry) {
        registry.register(AlchemyRecipeLayout.ID, AlchemyDisplay.SERIALIZER);
    }
}
