package com.libri.viewer;

import com.libri.recipe.AlchemyRecipe;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** An alchemy recipe for REI: the server makes it from the recipe and sends it to the client. */
public class AlchemyDisplay extends BasicDisplay {
    static final CategoryIdentifier<AlchemyDisplay> CATEGORY = CategoryIdentifier.of(AlchemyRecipeLayout.ID);
    static final DisplaySerializer<AlchemyDisplay> SERIALIZER = DisplaySerializer.of(
            RecordCodecBuilder.mapCodec(instance -> instance.group(
                    EntryIngredient.codec().listOf().fieldOf("inputs").forGetter(AlchemyDisplay::getInputEntries),
                    EntryIngredient.codec().listOf().fieldOf("outputs").forGetter(AlchemyDisplay::getOutputEntries),
                    Identifier.CODEC.optionalFieldOf("location").forGetter(AlchemyDisplay::getDisplayLocation),
                    Codec.INT.fieldOf("cost").forGetter(AlchemyDisplay::cost)
            ).apply(instance, AlchemyDisplay::new)),
            StreamCodec.composite(
                    EntryIngredient.streamCodec().apply(ByteBufCodecs.list()), AlchemyDisplay::getInputEntries,
                    EntryIngredient.streamCodec().apply(ByteBufCodecs.list()), AlchemyDisplay::getOutputEntries,
                    ByteBufCodecs.optional(Identifier.STREAM_CODEC), AlchemyDisplay::getDisplayLocation,
                    ByteBufCodecs.VAR_INT, AlchemyDisplay::cost,
                    AlchemyDisplay::new));

    private final int cost;

    /** Inputs are the book and then the four ingredients. */
    private AlchemyDisplay(List<EntryIngredient> inputs, List<EntryIngredient> outputs, Optional<Identifier> location, int cost) {
        super(inputs, outputs, location);
        this.cost = cost;
    }

    static AlchemyDisplay of(RecipeHolder<AlchemyRecipe> holder) {
        AlchemyRecipe recipe = holder.value();
        return new AlchemyDisplay(
                Stream.concat(Stream.of(EntryIngredients.of(Items.BOOK)),
                        recipe.ingredients().stream().map(part -> EntryIngredients.ofItemStacks(part.stacks()))).toList(),
                List.of(EntryIngredients.of(recipe.book())), Optional.of(holder.id().identifier()), recipe.cost());
    }

    int cost() {
        return cost;
    }

    @Override
    public CategoryIdentifier<?> getCategoryIdentifier() {
        return CATEGORY;
    }

    @Override
    public DisplaySerializer<? extends Display> getSerializer() {
        return SERIALIZER;
    }
}
