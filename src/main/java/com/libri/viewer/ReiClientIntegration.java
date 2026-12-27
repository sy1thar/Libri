package com.libri.viewer;

import com.libri.LibriMod;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Slot;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Draws the alchemy table's book recipes in REI. */
public class ReiClientIntegration implements REIClientPlugin {
    private static final int BORDER = 5;

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new AlchemyCategory());
        registry.addWorkstations(AlchemyDisplay.CATEGORY, EntryStacks.of(LibriMod.ALCHEMY_TABLE));
    }

    private static final class AlchemyCategory implements DisplayCategory<AlchemyDisplay> {
        @Override
        public CategoryIdentifier<? extends AlchemyDisplay> getCategoryIdentifier() {
            return AlchemyDisplay.CATEGORY;
        }

        @Override
        public Component getTitle() {
            return AlchemyRecipeLayout.title();
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(LibriMod.ALCHEMY_TABLE);
        }

        @Override
        public int getDisplayWidth(AlchemyDisplay display) {
            return AlchemyRecipeLayout.WIDTH + BORDER * 2;
        }

        @Override
        public int getDisplayHeight() {
            return AlchemyRecipeLayout.HEIGHT + BORDER * 2;
        }

        @Override
        public List<Widget> setupDisplay(AlchemyDisplay display, Rectangle bounds) {
            int x = bounds.x + BORDER, y = bounds.y + BORDER;
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            widgets.add(Widgets.createTexturedWidget(AlchemyRecipeLayout.TEXTURE, x, y, 0.0f, 0.0f, AlchemyRecipeLayout.WIDTH, AlchemyRecipeLayout.HEIGHT,
                    AlchemyRecipeLayout.WIDTH, AlchemyRecipeLayout.HEIGHT));
            List<EntryIngredient> inputs = display.getInputEntries();
            widgets.add(slot(x + AlchemyRecipeLayout.BOOK_X, y + AlchemyRecipeLayout.BOOK_Y, inputs.getFirst()).markInput());
            for (int i = 1; i < inputs.size(); i++) {
                int[] place = AlchemyRecipeLayout.INGREDIENTS[i - 1];
                widgets.add(slot(x + place[0], y + place[1], inputs.get(i)).markInput());
            }
            widgets.add(slot(x + AlchemyRecipeLayout.RESULT_X, y + AlchemyRecipeLayout.RESULT_Y, display.getOutputEntries().getFirst()).markOutput());
            widgets.add(Widgets.createLabel(new Point(x + AlchemyRecipeLayout.COST_X, y + AlchemyRecipeLayout.COST_Y), AlchemyRecipeLayout.cost(display.cost()))
                    .color(AlchemyRecipeLayout.COST_COLOR).shadow().centered());
            return widgets;
        }

        private static Slot slot(int x, int y, EntryIngredient entries) {
            return Widgets.createSlot(new Point(x, y)).entries(entries).disableBackground();
        }
    }
}
