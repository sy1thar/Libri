package com.libri.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;

import java.util.List;

/** A book and four counted ingredients, in any order, make one enchanted book. */
public record AlchemyRecipe(List<Part> ingredients, Holder<Enchantment> enchantment, int level, int cost) implements Recipe<AlchemyInput> {
    public static final int INGREDIENTS = 4;

    public record Part(Ingredient ingredient, int count) {
        static final Codec<Part> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Ingredient.CODEC.fieldOf("ingredient").forGetter(Part::ingredient),
                Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Part::count)
        ).apply(instance, Part::new));

        /** Every item that fits, in the needed amount. */
        public List<ItemStack> stacks() {
            return ingredient.items().map(item -> new ItemStack(item, count)).toList();
        }

        boolean accepts(ItemStack stack) {
            return stack.getCount() >= count && ingredient.test(stack);
        }
    }

    public static final MapCodec<AlchemyRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Part.CODEC.listOf(INGREDIENTS, INGREDIENTS).fieldOf("ingredients").forGetter(AlchemyRecipe::ingredients),
            Enchantment.CODEC.fieldOf("enchantment").forGetter(AlchemyRecipe::enchantment),
            Codec.intRange(1, 255).optionalFieldOf("level", 1).forGetter(AlchemyRecipe::level),
            Codec.intRange(0, 255).fieldOf("cost").forGetter(AlchemyRecipe::cost)
    ).apply(instance, AlchemyRecipe::new));

    /** How many items to take from each slot, or null when the items do not fit this recipe. */
    public int[] amounts(AlchemyInput input) {
        int[] amounts = new int[input.size()];
        return input.size() == ingredients.size() && assign(input, 0, amounts) ? amounts : null;
    }

    private boolean assign(AlchemyInput input, int part, int[] amounts) {
        if (part == ingredients.size()) {
            return true;
        }
        for (int slot = 0; slot < amounts.length; slot++) {
            if (amounts[slot] == 0 && ingredients.get(part).accepts(input.getItem(slot))) {
                amounts[slot] = ingredients.get(part).count();
                if (assign(input, part + 1, amounts)) {
                    return true;
                }
                amounts[slot] = 0;
            }
        }
        return false;
    }

    @Override
    public boolean matches(AlchemyInput input, Level level) {
        return amounts(input) != null;
    }

    @Override
    public ItemStack assemble(AlchemyInput input) {
        return book();
    }

    /** The finished book. */
    public ItemStack book() {
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.enchant(enchantment, level);
        return book;
    }

    /** Keeps these recipes out of the vanilla recipe book, which cannot show them. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public RecipeSerializer<AlchemyRecipe> getSerializer() {
        return ModRecipes.ALCHEMY_SERIALIZER;
    }

    @Override
    public RecipeType<AlchemyRecipe> getType() {
        return ModRecipes.ALCHEMY;
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }
}
