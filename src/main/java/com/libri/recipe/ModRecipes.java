package com.libri.recipe;

import com.libri.LibriMod;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public final class ModRecipes {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "alchemy");

    public static final RecipeType<AlchemyRecipe> ALCHEMY = Registry.register(BuiltInRegistries.RECIPE_TYPE, ID, new RecipeType<>() {
        @Override
        public String toString() {
            return ID.toString();
        }
    });
    public static final RecipeSerializer<AlchemyRecipe> ALCHEMY_SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, ID,
            new RecipeSerializer<>(AlchemyRecipe.CODEC, ByteBufCodecs.fromCodecWithRegistries(AlchemyRecipe.CODEC.codec())));

    private ModRecipes() {}

    /** Registers the recipe type and sends its recipes to clients, where the recipe viewers read them. */
    public static void register() {
        RecipeSynchronization.synchronizeRecipeSerializer(ALCHEMY_SERIALIZER);
    }
}
