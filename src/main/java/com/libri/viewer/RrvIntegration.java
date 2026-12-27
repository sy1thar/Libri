package com.libri.viewer;

import cc.cassian.rrv.api.ReliableRecipeViewerClientPlugin;
import cc.cassian.rrv.api.client.RecipeScreenContext;
import cc.cassian.rrv.api.recipe.ItemView;
import cc.cassian.rrv.api.recipe.ReliableClientRecipe;
import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
import cc.cassian.rrv.api.recipe.SlotPlacementDefinition;
import cc.cassian.rrv.common.recipe.inventory.SlotContent;
import com.libri.LibriMod;
import com.libri.recipe.AlchemyRecipe;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.List;
import java.util.stream.Stream;

/** Shows the alchemy table's book recipes in Reliable Recipe Viewer. */
public class RrvIntegration implements ReliableRecipeViewerClientPlugin {
    @Override
    public void onIntegrationInitialize() {
        ItemView.addClientRecipeProvider(recipes -> SyncedRecipes.alchemy().forEach(holder -> recipes.add(new AlchemyView(holder))));
    }

    private static final class AlchemyType implements ReliableClientRecipeType {
        static final AlchemyType INSTANCE = new AlchemyType();

        @Override
        public Component getDisplayName() {
            return AlchemyRecipeLayout.title();
        }

        @Override
        public int getDisplayWidth() {
            return AlchemyRecipeLayout.WIDTH;
        }

        @Override
        public int getDisplayHeight() {
            return AlchemyRecipeLayout.HEIGHT;
        }

        @Override
        public Identifier getGuiTexture() {
            return AlchemyRecipeLayout.TEXTURE;
        }

        @Override
        public Identifier getId() {
            return AlchemyRecipeLayout.ID;
        }

        @Override
        public ItemStack getIcon() {
            return new ItemStack(LibriMod.ALCHEMY_TABLE);
        }

        @Override
        public List<ItemStack> getCraftReferences() {
            return List.of(getIcon());
        }
    }

    private static final class AlchemyView implements ReliableClientRecipe {
        private final Identifier id;
        private final SlotContent book = SlotContent.of(Items.BOOK);
        private final List<SlotContent> ingredients;
        private final SlotContent result;
        private final ItemEnchantments enchantments;
        private final Component cost;

        AlchemyView(RecipeHolder<AlchemyRecipe> holder) {
            AlchemyRecipe recipe = holder.value();
            id = holder.id().identifier();
            ingredients = recipe.ingredients().stream().map(part -> SlotContent.of(part.stacks())).toList();
            result = SlotContent.of(recipe.book());
            enchantments = recipe.book().get(DataComponents.STORED_ENCHANTMENTS);
            cost = AlchemyRecipeLayout.cost(recipe.cost());
        }

        @Override
        public ReliableClientRecipeType getType() {
            return AlchemyType.INSTANCE;
        }

        @Override
        public Identifier getId() {
            return id;
        }

        @Override
        public void addSlots(SlotPlacementDefinition builder) {
            builder.addItemSlot(book, AlchemyRecipeLayout.BOOK_X, AlchemyRecipeLayout.BOOK_Y);
            for (int i = 0; i < ingredients.size(); i++) {
                builder.addItemSlot(ingredients.get(i), AlchemyRecipeLayout.INGREDIENTS[i][0], AlchemyRecipeLayout.INGREDIENTS[i][1]);
            }
            builder.addItemSlot(result, AlchemyRecipeLayout.RESULT_X, AlchemyRecipeLayout.RESULT_Y);
        }

        @Override
        public List<SlotContent> getIngredients() {
            return Stream.concat(Stream.of(book), ingredients.stream()).toList();
        }

        @Override
        public List<SlotContent> getResults() {
            return List.of(result);
        }

        /** Compares only the enchantments: RRV would also compare the item model, which not every Libri book carries. */
        @Override
        public boolean redirectsAsResult(ItemStack stack) {
            return stack.is(Items.ENCHANTED_BOOK) && enchantments.equals(stack.get(DataComponents.STORED_ENCHANTMENTS));
        }

        @Override
        public void renderRecipe(RecipeScreenContext context) {
            context.guiGraphics().text(context.font(), cost, AlchemyRecipeLayout.COST_X - context.font().width(cost) / 2,
                    AlchemyRecipeLayout.COST_Y, AlchemyRecipeLayout.COST_COLOR, true);
        }
    }
}
