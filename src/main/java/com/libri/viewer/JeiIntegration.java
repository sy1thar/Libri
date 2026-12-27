package com.libri.viewer;

import com.libri.LibriMod;
import com.libri.recipe.AlchemyRecipe;
import com.libri.recipe.ModRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

/** Shows the alchemy table's book recipes in JEI. */
public class JeiIntegration implements IModPlugin {
    private static final IRecipeHolderType<AlchemyRecipe> TYPE = IRecipeHolderType.create(ModRecipes.ALCHEMY);

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new AlchemyCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(TYPE, SyncedRecipes.alchemy());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(TYPE, LibriMod.ALCHEMY_TABLE);
    }

    private static final class AlchemyCategory extends AbstractRecipeCategory<RecipeHolder<AlchemyRecipe>> {
        AlchemyCategory(IGuiHelper gui) {
            super(TYPE, AlchemyRecipeLayout.title(), gui.createDrawableItemLike(LibriMod.ALCHEMY_TABLE),
                    AlchemyRecipeLayout.WIDTH, AlchemyRecipeLayout.HEIGHT);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<AlchemyRecipe> holder, IFocusGroup focuses) {
            AlchemyRecipe recipe = holder.value();
            builder.addInputSlot(AlchemyRecipeLayout.BOOK_X, AlchemyRecipeLayout.BOOK_Y).add(Items.BOOK);
            List<AlchemyRecipe.Part> parts = recipe.ingredients();
            for (int i = 0; i < parts.size(); i++) {
                int[] place = AlchemyRecipeLayout.INGREDIENTS[i];
                builder.addInputSlot(place[0], place[1]).addItemStacks(parts.get(i).stacks());
            }
            builder.addOutputSlot(AlchemyRecipeLayout.RESULT_X, AlchemyRecipeLayout.RESULT_Y).add(recipe.book());
        }

        @Override
        public void draw(RecipeHolder<AlchemyRecipe> holder, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, AlchemyRecipeLayout.TEXTURE, 0, 0, 0.0f, 0.0f, AlchemyRecipeLayout.WIDTH, AlchemyRecipeLayout.HEIGHT,
                    AlchemyRecipeLayout.WIDTH, AlchemyRecipeLayout.HEIGHT);
            Component cost = AlchemyRecipeLayout.cost(holder.value().cost());
            graphics.text(Minecraft.getInstance().font, cost,
                    AlchemyRecipeLayout.COST_X - Minecraft.getInstance().font.width(cost) / 2, AlchemyRecipeLayout.COST_Y,
                    AlchemyRecipeLayout.COST_COLOR, true);
        }
    }
}
