package com.libri.test;

import com.libri.mixin.AbstractContainerScreenAccessor;
import com.libri.recipe.ModRecipes;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/** Book recipes in the recipe viewer lying in the game's mods folder (-Dlibri.test.part=viewer). Works like a player: R and U. */
public class RecipeViewerClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!"viewer".equals(System.getProperty("libri.test.part"))) return;
        try (var world = context.worldBuilder().create()) {
            var server = world.getServer();
            server.runCommand("gamemode survival @a");
            server.runCommand("item replace entity @a hotbar.0 with enchanted_book[stored_enchantments={\"libri:lumberjack\":1}]");
            server.runCommand("item replace entity @a hotbar.1 with enchanted_book[stored_enchantments={\"minecraft:sharpness\":1}]");
            server.runCommand("item replace entity @a hotbar.2 with libri:alchemy_table");
            server.runCommand("item replace entity @a hotbar.3 with lapis_lazuli");
            server.runCommand("item replace entity @a hotbar.4 with libri:forge");
            server.runCommand("item replace entity @a hotbar.5 with libri:rune_altar");
            server.runOnServer(s -> {
                var level = s.overworld();
                var recipe = level.recipeAccess().getRecipes().stream()
                        .filter(holder -> holder.value() instanceof com.libri.recipe.AlchemyRecipe && holder.id().identifier().getPath().endsWith("lumberjack"))
                        .map(holder -> (com.libri.recipe.AlchemyRecipe) holder.value()).findFirst().orElseThrow();
                s.getPlayerList().getPlayers().getFirst().getInventory().setItem(6, recipe.book());
            });
            context.waitTicks(100);
            int recipes = context.computeOnClient(client -> client.getConnection().recipes().getSynchronizedRecipes().getAllOfType(ModRecipes.ALCHEMY).size());
            System.out.println("[libri-test] alchemy recipes on the client: " + recipes);
            check(recipes == 64, "all alchemy recipes must reach the client: " + recipes);

            show(context, 0, InputConstants.KEY_R, "viewer_lumberjack");
            show(context, 1, InputConstants.KEY_R, "viewer_sharpness");
            show(context, 2, InputConstants.KEY_U, "viewer_table_uses");
            show(context, 3, InputConstants.KEY_U, "viewer_lapis_uses");
            show(context, 2, InputConstants.KEY_R, "viewer_craft_alchemy_table");
            show(context, 4, InputConstants.KEY_R, "viewer_craft_forge");
            show(context, 5, InputConstants.KEY_R, "viewer_craft_rune_altar");
            show(context, 6, InputConstants.KEY_R, "viewer_made_lumberjack");
            check(failed.isEmpty(), "the viewer did not open for " + failed);
        }
    }

    private final java.util.List<String> failed = new java.util.ArrayList<>();

    private void show(ClientGameTestContext context, int hotbar, int key, String name) {
        context.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
        context.waitTicks(10);
        double[] cursor = context.computeOnClient(client -> {
            var screen = (AbstractContainerScreenAccessor) client.gui.screen();
            double scale = client.getWindow().getGuiScale();
            return new double[]{(screen.libri$getLeftPos() + 16 + 18 * hotbar) * scale, (screen.libri$getTopPos() + 150) * scale};
        });
        context.getInput().setCursorPos(cursor[0], cursor[1]);
        context.waitTicks(5);
        context.getInput().pressKey(key);
        context.waitTicks(15);
        context.getInput().setCursorPos(2, 2);
        context.waitTicks(5);
        context.runOnClient(client -> client.gui.toastManager().clear());
        context.takeScreenshot(name);
        String screen = context.computeOnClient(client -> {
            Screen current = client.gui.screen();
            return current == null ? "none" : current.getClass().getName();
        });
        System.out.println("[libri-test] " + name + ": " + screen);
        if (screen.equals("none") || screen.equals(InventoryScreen.class.getName())) failed.add(name);
        context.setScreen(() -> null);
        context.waitTicks(5);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
