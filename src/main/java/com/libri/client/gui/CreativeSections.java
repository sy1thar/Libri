package com.libri.client.gui;

import com.libri.LibriMod;
import com.libri.artifact.ModArtifacts;
import com.libri.gem.Gem;
import com.libri.gem.GemItem;
import com.libri.gem.ModGems;
import com.libri.savage.ModSavages;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Buttons to the left of the Libri creative tab; each shows one kind of items. */
public final class CreativeSections {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "textures/gui/creative_section.png");
    private static final int WIDTH = 26;
    private static final int HEIGHT = 19;
    private static final int TOP = 2;
    private static Section chosen = Section.ALL;

    public enum Section {
        ALL(() -> new ItemStack(Items.COMPASS), stack -> true),
        BOOKS(() -> new ItemStack(Items.ENCHANTED_BOOK), stack -> stack.is(Items.ENCHANTED_BOOK)),
        BLOCKS(() -> new ItemStack(LibriMod.FORGE_ITEM), null),
        GEMS(() -> new ItemStack(ModGems.cut(Gem.RUBY)), stack -> stack.getItem() instanceof GemItem),
        ORES(() -> new ItemStack(ModGems.ore(Gem.TOPAZ)), stack -> ModGems.oreItems().contains(stack.getItem())),
        ARTIFACTS(() -> new ItemStack(ModArtifacts.PHOENIX_PENDANT),
                stack -> ModArtifacts.artifacts().contains(stack.getItem()) || ModArtifacts.belts().contains(stack.getItem())),
        CREATURES(() -> new ItemStack(ModSavages.SPAWN_EGGS.values().iterator().next()), stack -> ModSavages.SPAWN_EGGS.containsValue(stack.getItem()));

        private final Supplier<ItemStack> icon;
        private final Predicate<ItemStack> items;

        Section(Supplier<ItemStack> icon, Predicate<ItemStack> items) {
            this.icon = icon;
            this.items = items;
        }

        /** Everything that has no section of its own lies beside the workstations. */
        boolean holds(ItemStack stack) {
            if (items != null) return items.test(stack);
            for (Section other : values()) {
                if (other != ALL && other.items != null && other.items.test(stack)) return false;
            }
            return true;
        }

        Component title() {
            return Component.translatable("itemGroup.libri." + name().toLowerCase(Locale.ROOT));
        }
    }

    private CreativeSections() {}

    public static List<ItemStack> filter(Collection<ItemStack> all) {
        return all.stream().filter(chosen::holds).toList();
    }

    public static void choose(Section section) {
        chosen = section;
    }

    public static Section at(double mouseX, double mouseY, int left, int top) {
        int row = (int) Math.floor((mouseY - top - TOP) / HEIGHT);
        return mouseX >= left - WIDTH + 2 && mouseX < left && row >= 0 && row < Section.values().length ? Section.values()[row] : null;
    }

    public static void draw(GuiGraphicsExtractor graphics, int left, int top) {
        for (Section section : Section.values()) {
            int y = top + TOP + section.ordinal() * HEIGHT;
            graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, left - WIDTH + 2, y, section == chosen ? 32 : 0, 0, WIDTH, HEIGHT, 64, 32);
            graphics.item(section.icon.get(), left - WIDTH + 7, y + 1);
        }
    }

    public static void drawTooltip(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY, int left, int top) {
        Section section = at(mouseX, mouseY, left, top);
        if (section != null) graphics.setTooltipForNextFrame(font, section.title(), mouseX, mouseY);
    }
}
