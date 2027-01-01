package com.libri.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.libri.LibriMod;
import com.libri.gem.Gem;
import com.libri.gem.GemKind;
import com.libri.gem.ModGems;
import com.libri.guide.Guide;
import com.libri.guide.Guide.Section;
import com.libri.menu.RuneAltarMenu;
import com.libri.recipe.AlchemyRecipe;
import com.libri.savage.ModSavages;
import com.libri.viewer.SyncedRecipes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** The open Book of Libri: sections on the bookmarks, the contents on the left page, the chosen entry on the right one. */
public class GuideScreen extends Screen {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "textures/gui/guide.png");
    public static final int WIDTH = 312;
    public static final int HEIGHT = 196;
    private static final int LEFT_PAGE = 34;
    private static final int RIGHT_PAGE = 176;
    private static final int PAGE_WIDTH = 122;
    private static final int TOP = 36;
    private static final int LINE = 9;
    /** Lines of text on a page without a picture. */
    private static final int LINES = 15;
    private static final int ROWS = 7;
    private static final int ROW_HEIGHT = 19;
    private static final int TAB_TOP = 14;
    private static final int TAB_STEP = 27;
    private static final int TAB_HEIGHT = 24;
    private static final int NAV_Y = 174;
    private static final int PICTURE_LINES = 7;

    private static final int INK = 0xFF3A2218;
    private static final int HEADING = 0xFF6A2C8E;
    private static final int FADED = 0xFF9A7C58;
    private static final int HOVER = 0x28703A10;
    private static final int CHOSEN = 0x406D1FA8;

    /** One line of the contents: an entry of the guide or an alchemy recipe. */
    private record Row(Component title, ItemStack icon, boolean open, Component hint, Guide.@Nullable Entry entry, @Nullable AlchemyRecipe charm) {}

    // The book reopens where it was closed.
    private static Section section = Section.GUIDES;
    private static int listPage;
    private static int chosen;

    private final Set<String> done;
    private List<Row> rows = List.of();
    private List<FormattedCharSequence> lines = List.of();
    private int textPage;
    private int left;
    private int top;
    private int ticks;
    private @Nullable LivingEntity creature;
    private ItemStack hoveredStack = ItemStack.EMPTY;

    public GuideScreen(Set<String> done) {
        super(Guide.ITEM.getName(new ItemStack(Guide.ITEM)));
        this.done = done;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        int page = textPage;
        rows = rows(section);
        if (chosen >= rows.size()) chosen = 0;
        listPage = Math.min(listPage, listPages() - 1);
        choose(chosen);
        textPage = Math.min(page, textPages() - 1);
    }

    private List<Row> rows(Section section) {
        List<Row> list = new ArrayList<>();
        if (section == Section.CHARMS) {
            boolean open = done.contains(Guide.CHARMS_UNLOCK);
            Component hint = Component.translatable("guide.libri.hint." + Guide.CHARMS_UNLOCK);
            if (!open) return List.of(new Row(Component.literal("???"), ItemStack.EMPTY, false, hint, null, null));
            for (var holder : SyncedRecipes.alchemy()) {
                AlchemyRecipe recipe = holder.value();
                list.add(new Row(recipe.enchantment().value().description(), recipe.book(), true, hint, null, recipe));
            }
            list.sort(Comparator.comparing((Row row) -> !isLibri(row.charm())).thenComparing(row -> row.title().getString()));
            return list;
        }
        for (Guide.Entry entry : Guide.entries()) {
            if (entry.section() != section) continue;
            boolean open = entry.isOpen(done);
            Component hint = entry.gem() != null ? Component.translatable("guide.libri.hint.gem", entry.gem().place(), entry.gem().rank.title().withColor(INK))
                    : Component.translatable(open ? entry.title() : entry.hint());
            list.add(new Row(open ? Component.translatable(entry.title()) : Component.literal("???"), new ItemStack(entry.icon()), open, hint, entry, null));
        }
        return list;
    }

    private static boolean isLibri(AlchemyRecipe recipe) {
        return recipe.enchantment().unwrapKey().map(key -> key.identifier().getNamespace().equals(LibriMod.MOD_ID)).orElse(false);
    }

    private void choose(int index) {
        chosen = index;
        textPage = 0;
        creature = null;
        lines = List.of();
        if (rows.isEmpty()) return;
        Row row = rows.get(chosen);
        if (row.open() && row.entry() != null && row.entry().savage() != null) {
            creature = ModSavages.TYPES.get(row.entry().savage()).create(minecraft.level, EntitySpawnReason.LOAD);
            // it never enters the world, but the renderer asks for an id
            if (creature != null) creature.setId(-1 - row.entry().savage().ordinal());
        }
        lines = new ArrayList<>(font.split(text(row), PAGE_WIDTH));
        if (creature != null && row.entry().isSlain(done)) { // the numbers and the tale start on a page of their own
            while (lines.size() < linesOnFirstPage()) lines.add(FormattedCharSequence.EMPTY);
            lines.addAll(font.split(knowledge(row.entry()), PAGE_WIDTH));
        }
    }

    private Component text(Row row) {
        if (!row.open()) return row.hint();
        if (row.charm() != null) {
            var enchantment = row.charm().enchantment();
            MutableComponent text = Component.empty();
            if (isLibri(row.charm())) {
                text.append(Component.translatable(enchantment.unwrapKey().orElseThrow().identifier().toLanguageKey("enchantment") + ".desc")).append(".\n\n");
            }
            return text.append(Component.translatable(RuneAltarMenu.canBeRaised(enchantment) ? "guide.libri.charm.raisable" : "guide.libri.charm.single"));
        }
        Guide.Entry entry = row.entry();
        if (entry.savage() != null) {
            MutableComponent text = Component.translatable("guide.libri." + entry.id() + ".note");
            return entry.isSlain(done) ? text : text.append("\n\n").append(Component.translatable("guide.libri.hint.slay").withColor(FADED));
        }
        if (entry.gem() != null) return gemText(entry.gem());
        MutableComponent text = Component.translatable(entry.text(), Component.keybind(GemKind.KEY));
        if (entry.id().equals("levels")) {
            text.append("\n");
            for (int level = 1; level < 10; level++) {
                text.append("\n").append(Component.translatable("guide.libri.levels.row", level, level + 1, RuneAltarMenu.shardCost(level), RuneAltarMenu.experienceCost(level)));
            }
        }
        return text;
    }

    private static Component gemText(Gem gem) {
        MutableComponent text = gem.fromSky() ? Component.translatable("guide.libri.gem.place_sky", gem.rank.title().withColor(HEADING), gem.place())
                : Component.translatable("guide.libri.gem.place", gem.rank.title().withColor(HEADING), gem.place(), gem.minY, gem.maxY);
        for (GemKind kind : GemKind.values()) {
            text.append("\n\n").append(kind.title().withColor(HEADING)).append(": ").append(gem.power(kind)).append(".");
        }
        return text;
    }

    /** What a victory teaches about a creature. */
    private static Component knowledge(Guide.Entry entry) {
        var kind = entry.savage();
        return Component.translatable("guide.libri.stats", (int) kind.health, (int) kind.damage, (int) kind.armor, LibriMod.ACHERONITE.getName(new ItemStack(LibriMod.ACHERONITE)))
                .append("\n\n").append(Component.translatable("guide.libri." + entry.id() + ".lore").withColor(HEADING));
    }

    private boolean hasPicture() {
        if (rows.isEmpty() || !rows.get(chosen).open()) return false;
        Row row = rows.get(chosen);
        return row.charm() != null || creature != null || row.entry().gem() != null || !row.entry().grid().isEmpty();
    }

    private int pictureLines() {
        Guide.Entry entry = rows.get(chosen).entry();
        return entry != null && entry.gem() != null ? 3 : PICTURE_LINES;
    }

    private int linesOnFirstPage() {
        return hasPicture() ? LINES - pictureLines() : LINES;
    }

    private int textPages() {
        return 1 + Math.max(0, (lines.size() - linesOnFirstPage() + LINES - 1) / LINES);
    }

    private int listPages() {
        return Math.max(1, (rows.size() + ROWS - 1) / ROWS);
    }

    @Override
    public void tick() {
        ticks++;
        if (creature != null) creature.tickCount++;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        for (Section tab : Section.values()) {
            if (tab != section) tab(graphics, tab);
        }
        sprite(graphics, 0, 0, 0, 0, WIDTH, HEIGHT);
        tab(graphics, section);
    }

    private void tab(GuiGraphicsExtractor graphics, Section tab) {
        int y = TAB_TOP + tab.ordinal() * TAB_STEP;
        sprite(graphics, 0, y, tab == section ? 28 : 0, 200, 26, TAB_HEIGHT);
        graphics.item(tabIcon(tab), left + (tab == section ? 4 : 3), top + y + 4);
    }

    private static ItemStack tabIcon(Section tab) {
        return new ItemStack(switch (tab) {
            case GUIDES -> Guide.ITEM;
            case CHARMS -> Items.ENCHANTED_BOOK;
            case UPGRADES -> LibriMod.RUNE_ALTAR_ITEM;
            case GEMS -> ModGems.cut(Gem.RUBY);
            case LORE -> Items.WRITABLE_BOOK;
            case BESTIARY -> Items.IRON_SWORD;
        });
    }

    /** Draws a part of the sheet at a point of the book. */
    private void sprite(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, left + x, top + y, u, v, width, height, 512, 256);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        hoveredStack = ItemStack.EMPTY;
        int x = mouseX - left, y = mouseY - top;
        contents(graphics, x, y);
        if (!rows.isEmpty()) entry(graphics, x, y, mouseX, mouseY);
        arrows(graphics, LEFT_PAGE, listPage, listPages(), x, y);
        arrows(graphics, RIGHT_PAGE, textPage, textPages(), x, y);

        Section tab = tabAt(x, y);
        if (tab != null) {
            graphics.setTooltipForNextFrame(font, Component.translatable(tab.key()), mouseX, mouseY);
        } else if (!hoveredStack.isEmpty()) {
            graphics.setTooltipForNextFrame(font, hoveredStack, mouseX, mouseY);
        }
    }

    private void contents(GuiGraphicsExtractor graphics, int x, int y) {
        heading(graphics, Component.translatable(section.key()), LEFT_PAGE);
        int hovered = rowAt(x, y);
        for (int i = 0; i < ROWS && listPage * ROWS + i < rows.size(); i++) {
            int index = listPage * ROWS + i, rowY = top + TOP + i * ROW_HEIGHT;
            Row row = rows.get(index);
            if (index == chosen || index == hovered) {
                graphics.fill(left + LEFT_PAGE - 2, rowY, left + LEFT_PAGE + PAGE_WIDTH, rowY + ROW_HEIGHT - 1, index == chosen ? CHOSEN : HOVER);
            }
            if (row.open()) {
                graphics.item(row.icon(), left + LEFT_PAGE, rowY + 1);
            } else {
                sprite(graphics, LEFT_PAGE + 2, TOP + i * ROW_HEIGHT + 2, 120, 200, 12, 14);
            }
            List<FormattedCharSequence> title = font.split(row.title(), PAGE_WIDTH - 21);
            int count = Math.min(2, title.size());
            for (int line = 0; line < count; line++) {
                graphics.text(font, title.get(line), left + LEFT_PAGE + 20, rowY + (count == 1 ? 5 : line * LINE), row.open() ? INK : FADED, false);
            }
        }
    }

    private void heading(GuiGraphicsExtractor graphics, Component text, int pageX) {
        List<FormattedCharSequence> title = font.split(text, PAGE_WIDTH);
        int count = Math.min(2, title.size());
        for (int i = 0; i < count; i++) {
            FormattedCharSequence line = title.get(i);
            graphics.text(font, line, left + pageX + (PAGE_WIDTH - font.width(line)) / 2, top + (count == 1 ? 16 : 10 + i * LINE), HEADING, false);
        }
    }

    private void entry(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
        Row row = rows.get(chosen);
        heading(graphics, row.open() ? row.title() : Component.translatable("guide.libri.locked"), RIGHT_PAGE);
        int textY = TOP, first = 0, count = LINES;
        if (textPage == 0) {
            count = linesOnFirstPage();
            if (hasPicture()) {
                picture(graphics, row, x, y, mouseX, mouseY);
                textY += pictureLines() * LINE;
            }
        } else {
            first = linesOnFirstPage() + (textPage - 1) * LINES;
        }
        for (int i = first; i < Math.min(lines.size(), first + count); i++) {
            graphics.text(font, lines.get(i), left + RIGHT_PAGE, top + textY + (i - first) * LINE, INK, false);
        }
    }

    private void picture(GuiGraphicsExtractor graphics, Row row, int x, int y, int mouseX, int mouseY) {
        if (creature != null) {
            int scale = Math.round(24 / Math.max(1, row.entry().savage().height / 1.7f));
            InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, left + RIGHT_PAGE, top + TOP - 4, left + RIGHT_PAGE + PAGE_WIDTH,
                    top + TOP + PICTURE_LINES * LINE - 6, scale, 0.0625f, mouseX, mouseY, creature);
            return;
        }
        if (row.entry() != null && row.entry().gem() != null) {
            Gem gem = row.entry().gem();
            Item[] stages = {ModGems.ore(gem).asItem(), ModGems.raw(gem), ModGems.cut(gem), ModGems.flawless(gem)};
            for (int i = 0; i < stages.length; i++) {
                slot(graphics, new ItemStack(stages[i]), RIGHT_PAGE + 13 + i * 26, TOP + 2, x, y);
            }
            return;
        }
        int gridX = RIGHT_PAGE + 8, gridY = TOP;
        if (row.charm() != null) {
            int[][] around = {{19, 0}, {38, 19}, {19, 38}, {0, 19}};
            slot(graphics, new ItemStack(Items.BOOK), gridX + 19, gridY + 19, x, y);
            for (int i = 0; i < around.length; i++) {
                List<ItemStack> stacks = row.charm().ingredients().get(i).stacks();
                slot(graphics, stacks.isEmpty() ? ItemStack.EMPTY : stacks.get(ticks / 25 % stacks.size()), gridX + around[i][0], gridY + around[i][1], x, y);
            }
            Component cost = Component.translatable("container.libri.alchemy_table.cost", row.charm().cost());
            graphics.text(font, cost, left + gridX + 93 - font.width(cost) / 2, top + gridY + 46, 0xFF2E7A1E, false);
        } else {
            for (int i = 0; i < 9; i++) {
                Item item = row.entry().grid().get(i);
                slot(graphics, item == null ? ItemStack.EMPTY : new ItemStack(item), gridX + i % 3 * 19, gridY + i / 3 * 19, x, y);
            }
        }
        sprite(graphics, gridX + 60, gridY + 22, 184, 200, 16, 12);
        sprite(graphics, gridX + 80, gridY + 15, 156, 200, 26, 26);
        stack(graphics, row.charm() != null ? row.charm().book() : row.icon(), gridX + 85, gridY + 20, x, y);
    }

    private void slot(GuiGraphicsExtractor graphics, ItemStack stack, int slotX, int slotY, int x, int y) {
        sprite(graphics, slotX, slotY, 136, 200, 18, 18);
        stack(graphics, stack, slotX + 1, slotY + 1, x, y);
    }

    private void stack(GuiGraphicsExtractor graphics, ItemStack stack, int stackX, int stackY, int x, int y) {
        if (stack.isEmpty()) return;
        graphics.item(stack, left + stackX, top + stackY);
        graphics.itemDecorations(font, stack, left + stackX, top + stackY);
        if (x >= stackX && x < stackX + 16 && y >= stackY && y < stackY + 16) hoveredStack = stack;
    }

    private void arrows(GuiGraphicsExtractor graphics, int pageX, int page, int pages, int x, int y) {
        if (pages < 2) return;
        String number = (page + 1) + " / " + pages;
        graphics.text(font, number, left + pageX + (PAGE_WIDTH - font.width(number)) / 2, top + NAV_Y + 1, FADED, false);
        int hovered = arrowAt(pageX, x, y);
        if (page > 0) sprite(graphics, pageX, NAV_Y, hovered < 0 ? 104 : 88, 200, 14, 10);
        if (page < pages - 1) sprite(graphics, pageX + PAGE_WIDTH - 14, NAV_Y, hovered > 0 ? 72 : 56, 200, 14, 10);
    }

    /** -1 over the arrow back, 1 over the arrow forward, otherwise 0. */
    private static int arrowAt(int pageX, double x, double y) {
        if (y < NAV_Y - 3 || y >= NAV_Y + 13) return 0;
        if (x >= pageX - 3 && x < pageX + 17) return -1;
        return x >= pageX + PAGE_WIDTH - 17 && x < pageX + PAGE_WIDTH + 3 ? 1 : 0;
    }

    private static @Nullable Section tabAt(double x, double y) {
        double offset = y - TAB_TOP;
        if (x < 0 || x >= 26 || offset < 0 || offset >= TAB_STEP * Section.values().length || offset % TAB_STEP >= TAB_HEIGHT) return null;
        return Section.values()[(int) offset / TAB_STEP];
    }

    private int rowAt(double x, double y) {
        if (x < LEFT_PAGE - 2 || x >= LEFT_PAGE + PAGE_WIDTH || y < TOP || y >= TOP + ROWS * ROW_HEIGHT) return -1;
        int index = listPage * ROWS + (int) (y - TOP) / ROW_HEIGHT;
        return index < rows.size() ? index : -1;
    }

    private void pageSound() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0f));
    }

    public void show(Section other) {
        section = other;
        listPage = 0;
        rows = rows(section);
        choose(0);
    }

    private void turnList(int step) {
        int page = Math.clamp(listPage + step, 0, listPages() - 1);
        if (page == listPage) return;
        listPage = page;
        pageSound();
    }

    private void turnText(int step) {
        int page = Math.clamp(textPage + step, 0, textPages() - 1);
        if (page == textPage) return;
        textPage = page;
        pageSound();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        double x = event.x() - left, y = event.y() - top;
        Section tab = tabAt(x, y);
        int row = rowAt(x, y);
        if (tab != null) {
            if (tab != section) {
                show(tab);
                pageSound();
            }
        } else if (row >= 0) {
            if (row != chosen) {
                choose(row);
                pageSound();
            }
        } else if (arrowAt(LEFT_PAGE, x, y) != 0) {
            turnList(arrowAt(LEFT_PAGE, x, y));
        } else if (arrowAt(RIGHT_PAGE, x, y) != 0) {
            turnText(arrowAt(RIGHT_PAGE, x, y));
        } else {
            return super.mouseClicked(event, doubled);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int step = scrollY > 0 ? -1 : scrollY < 0 ? 1 : 0;
        if (mouseX - left < WIDTH / 2.0 + 10) turnList(step);
        else turnText(step);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_RIGHT || event.key() == InputConstants.KEY_LEFT) {
            turnText(event.key() == InputConstants.KEY_RIGHT ? 1 : -1);
            return true;
        }
        if (minecraft.options.keyInventory.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
