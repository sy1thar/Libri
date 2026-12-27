package com.libri.test;

import com.mojang.blaze3d.platform.InputConstants;
import com.libri.ModCreativeTab;
import com.libri.artifact.ArtifactContainer;
import com.libri.artifact.ArtifactHolder;
import com.libri.artifact.ArtifactSlotType;
import com.libri.artifact.ModArtifacts;
import com.libri.client.gui.AlchemyTableScreen;
import com.libri.client.gui.ArtifactsTabOverlay;
import com.libri.client.gui.ForgeCombineScreen;
import com.libri.client.gui.ForgeDisenchantScreen;
import com.libri.client.gui.ForgeGemsScreen;
import com.libri.mixin.AbstractContainerScreenAccessor;
import com.libri.network.ModNetworking;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import com.libri.LibriMod;
import com.libri.client.gui.RuneAltarScreen;
import com.libri.savage.InfectedSavage;
import com.libri.savage.ModSavages;
import com.libri.savage.SavageKind;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;

import java.util.ArrayList;
import java.util.List;

/** Client-only behaviour: Hush sounds and the Sharpness tooltip. */
public class LibriClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!"screens".equals(System.getProperty("libri.test.part", "screens"))) return;
        try (var world = context.worldBuilder().create()) {
            context.waitTicks(40);
            world.getServer().runCommand("execute at @p run setblock ~ ~-1 ~ stone");
            context.waitTicks(20);
            List<String> ordinary = blockSounds(context);
            check(ordinary.equals(List.of("block.stone.hit", "block.stone.break")), "ordinary mining must play a hit and a break sound: " + ordinary);

            world.getServer().runCommand("item replace entity @a armor.legs with iron_leggings[enchantments={\"libri:hush\":1}]");
            context.waitTicks(10);
            List<String> hushed = blockSounds(context);
            check(hushed.isEmpty(), "Hush must mute both sounds: " + hushed);

            world.getServer().runCommand("item replace entity @a weapon.mainhand with diamond_sword[enchantments={\"minecraft:sharpness\":1}]");
            context.waitTicks(10);
            List<String> tooltip = context.computeOnClient(client -> client.player.getMainHandItem()
                    .getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL)
                    .stream().map(line -> line.getString()).toList());
            // 1 (player) + 6 (diamond sword) + 1 (Sharpness I)
            check(tooltip.stream().anyMatch(line -> line.contains("8.0") || line.contains("8,0")), "Sharpness tooltip: " + tooltip);

            stationScreens(context, world.getServer());
            artifactPanel(context, world.getServer());
            creativeTab(context, world.getServer());
            savages(context, world.getServer());
        }
    }

    private static void stationScreens(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("gamemode survival @a");
        server.runCommand("experience set @a 30 levels");
        server.runCommand("item replace entity @a weapon.offhand with air");
        server.runCommand("execute at @p run setblock ~1 ~ ~ libri:forge");
        server.runCommand("execute at @p run setblock ~-1 ~ ~ libri:alchemy_table");
        context.waitTicks(5);

        openStation(server, 1);
        context.waitForScreen(ForgeCombineScreen.class);
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.setDamageValue(1000);
            player.containerMenu.getSlot(0).set(sword);
            player.containerMenu.getSlot(1).set(new ItemStack(Items.DIAMOND, 3));
        });
        context.waitTicks(5);
        context.getInput().pressKey(options -> options.keyInventory);
        context.getInput().typeChars("e");
        context.waitTicks(5);
        check(context.computeOnClient(client -> client.gui.screen() instanceof ForgeCombineScreen), "typing a name must not close the forge");
        String renamed = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().containerMenu.getSlot(2).getItem().getHoverName().getString());
        check(renamed.endsWith("e"), "the typed name must reach the server: " + renamed);
        clearToasts(context);
        context.takeScreenshot("forge_combine");

        clickForgeTab(context, 1);
        context.waitForScreen(ForgeDisenchantScreen.class);
        server.runCommand("item replace entity @a hotbar.4 with iron_pickaxe[enchantments={\"minecraft:efficiency\":4}]");
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            player.containerMenu.quickMoveStack(player, 3 + 27 + 4);
        });
        context.waitTicks(5);
        clearToasts(context);
        context.takeScreenshot("forge_disenchant");

        clickForgeTab(context, 2);
        context.waitForScreen(ForgeGemsScreen.class);
        context.waitTicks(5);
        clearToasts(context);
        context.takeScreenshot("forge_gems");
        clickForgeTab(context, 0);
        context.waitForScreen(ForgeCombineScreen.class);

        openStation(server, -1);
        context.waitForScreen(AlchemyTableScreen.class);
        server.runOnServer(s -> {
            var menu = s.getPlayerList().getPlayers().getFirst().containerMenu;
            menu.getSlot(0).set(new ItemStack(Items.BOOK));
            menu.getSlot(1).set(new ItemStack(Items.SLIME_BALL, 4));
            menu.getSlot(2).set(new ItemStack(Items.STICK, 8));
            menu.getSlot(3).set(new ItemStack(Items.PISTON));
            menu.getSlot(4).set(new ItemStack(Items.LAPIS_LAZULI, 4));
        });
        context.waitTicks(5);
        clearToasts(context);
        context.takeScreenshot("alchemy_table");
        clickAt(context, 147, 59);
        check(context.computeOnClient(client -> client.player.containerMenu.getCarried().is(Items.ENCHANTED_BOOK)), "the book must be taken");
        check(context.computeOnClient(client -> !client.player.containerMenu.getSlot(1).hasItem()), "the client must see the ingredients spent");
        closeScreen(context);
        runeAltar(context, server);
        String books = context.computeOnClient(client -> {
            CreativeModeTabs.tryRebuildTabContents(client.level.enabledFeatures(), true, client.level.registryAccess());
            int count = 0;
            for (ItemStack stack : CreativeModeTabs.searchTab().getDisplayItems()) {
                var stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
                if (!stack.is(Items.ENCHANTED_BOOK) || stored == null) continue;
                for (var entry : stored.entrySet()) {
                    if (entry.getIntValue() != 1) return entry.getKey().getRegisteredName() + " " + entry.getIntValue();
                    count++;
                }
            }
            return Integer.toString(count);
        });
        check(books.equals("64"), "the creative list must hold 64 books of level I, got " + books);
    }

    private static void runeAltar(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("execute at @p run setblock ~-1 ~ ~ libri:rune_altar");
        openStation(server, -1);
        context.waitForScreen(RuneAltarScreen.class);
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            book.enchant(s.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(com.libri.enchantment.ModEnchantments.WISDOM), 3);
            com.libri.enchantment.ModEnchantmentHelper.applyCustomBookModel(book);
            player.setExperienceLevels(30);
            player.containerMenu.getSlot(0).set(book);
            player.containerMenu.getSlot(1).set(new ItemStack(LibriMod.ACHERONITE, 23));
        });
        context.waitTicks(5);
        clearToasts(context);
        context.takeScreenshot("rune_altar");
        moveTo(context, 142, 55);
        context.takeScreenshot("rune_altar_result");
        clickAt(context, 142, 55);
        check(context.computeOnClient(client -> client.player.containerMenu.getCarried().is(Items.ENCHANTED_BOOK) && client.player.containerMenu.getSlot(1).getItem().getCount() == 14), "the altar must take 9 shards");
        closeScreen(context);
    }

    private static void savages(ClientGameTestContext context, TestServerContext server) {
        List<String> roars = context.computeOnClient(client -> {
            var event = client.getSoundManager().getSoundEvent(ModSavages.ROAR.location());
            var found = new java.util.TreeSet<String>();
            var random = net.minecraft.util.RandomSource.create(1);
            for (int i = 0; i < 300; i++) {
                var sound = event.getSound(random);
                check(client.getResourceManager().getResource(sound.getPath()).isPresent(), "no file " + sound.getPath());
                found.add(sound.getPath().getPath());
            }
            return List.copyOf(found);
        });
        check(roars.equals(List.of("sounds/savage/roar_2_mild.ogg")), "only the soft deep roar is expected: " + roars);
        server.runCommand("time set noon");
        server.runCommand("kill @e[type=!player]");
        server.runCommand("execute at @p run fill ~-6 ~ ~-6 ~6 ~4 ~12 air");
        server.runCommand("gamemode creative @a");
        server.runCommand("clear @a");
        server.runCommand("execute as @p at @s align xyz run tp @s ~.5 ~ ~.5 0 8");
        int x = -3;
        for (SavageKind kind : SavageKind.values()) {
            server.runCommand("execute at @p run summon libri:" + kind.entityName() + " ~" + x + " ~ ~5 {NoAI:1b,Rotation:[180f,0f]}");
            x += 2;
        }
        server.runCommand("execute at @p run setblock ~3 ~ ~2 libri:rune_altar");
        server.runCommand("execute at @p run setblock ~-3 ~ ~2 libri:meteor_crystal");
        context.waitTicks(40);
        context.runOnClient(client -> client.gui.hud.setOverlayMessage(net.minecraft.network.chat.Component.empty(), false));
        clearToasts(context);
        context.takeScreenshot("savages");
        server.runCommand("kill @e[type=!player]");
        context.waitTicks(16);
        context.takeScreenshot("savages_dying");
        context.waitTicks(20);
        context.takeScreenshot("savages_dead");
        context.waitTicks(30);

        // a fight: eggs in hand, one golem
        server.runCommand("execute at @p run summon iron_golem ~ ~ ~6 {NoAI:1b,Health:100f}");
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            int i = 0;
            for (Item egg : ModSavages.SPAWN_EGGS.values()) {
                BlockPos below = player.blockPosition().offset(i++ * 2 - 3, -1, 4);
                ItemStack stack = new ItemStack(egg);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
                stack.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(below).add(0, 0.5, 0), Direction.UP, below, false)));
            }
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            int count = player.level().getEntitiesOfClass(InfectedSavage.class, player.getBoundingBox().inflate(20), InfectedSavage::isAlive).size();
            check(count == 4, "four eggs must give four savages: " + count);
        });
        for (int i = 0; i < 4; i++) {
            context.waitTicks(25);
            context.takeScreenshot("savages_fight_" + i);
        }
    }

    private static void openStation(TestServerContext server, int dx) {
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            BlockPos pos = player.blockPosition().offset(dx, 0, 0);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, hit);
        });
    }

    private static void clickForgeTab(ClientGameTestContext context, int tab) {
        clickAt(context, 14, 12 + 13 + tab * 28);
    }

    /** Clicks a point given relative to the corner of the open container screen. */
    private static void clickAt(ClientGameTestContext context, int x, int y) {
        moveTo(context, x, y);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(5);
    }

    private static void moveTo(ClientGameTestContext context, int x, int y) {
        double[] point = context.computeOnClient(client -> {
            var screen = (AbstractContainerScreenAccessor) client.gui.screen();
            double scale = client.getWindow().getGuiScale();
            return new double[] {(screen.libri$getLeftPos() + x) * scale, (screen.libri$getTopPos() + y) * scale};
        });
        context.getInput().setCursorPos(point[0], point[1]);
        context.waitTicks(2);
    }

    /** Advancement pop-ups would cover the screens. */
    private static void clearToasts(ClientGameTestContext context) {
        context.runOnClient(client -> client.gui.toastManager().clear());
        context.waitTick();
    }

    private static void closeScreen(ClientGameTestContext context) {
        context.runOnClient(client -> client.player.closeContainer());
        context.waitTicks(5);
    }

    private static void artifactPanel(ClientGameTestContext context, TestServerContext server) {
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitForScreen(InventoryScreen.class);
        context.waitTicks(5);
        clearToasts(context);
        context.takeScreenshot("artifact_button");
        clickAt(context, 78 + 7, 45 + 7);
        check(context.computeOnClient(client -> ArtifactsTabOverlay.isOpenFor((AbstractContainerScreen<?>) client.gui.screen())), "the button must open the panel, state: " + context.computeOnClient(client -> {
            double scale = client.getWindow().getGuiScale();
            double x = client.mouseHandler.xpos() / scale;
            double y = client.mouseHandler.ypos() / scale;
            return ArtifactsTabOverlay.isOpen() + " " + x + " " + y + " " + client.gui.screen() + " " + client.gui.screen().getChildAt(x, y)
                    + " " + client.gui.screen().children();
        }));
        clearToasts(context);
        context.takeScreenshot("artifacts_empty");

        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            ArtifactContainer artifacts = ((ArtifactHolder) player).libri$getArtifacts();
            artifacts.setItem(ArtifactSlotType.BELT.index(), new ItemStack(ModArtifacts.KEEPER_BELT));
            for (Item artifact : ModArtifacts.artifacts()) {
                artifacts.setItem(artifacts.findFreeSlot(new ItemStack(artifact)), new ItemStack(artifact));
            }
            ModNetworking.onArtifactsChanged(player);
        });
        context.waitTicks(5);
        // Main column, second row: the necklace.
        moveTo(context, -28 + 6 + 9, 4 + 12 + 18 + 9);
        clearToasts(context);
        context.takeScreenshot("artifacts_keeper_belt");

        // Taking the belt off by hand must hand back everything it carried.
        clickAt(context, -28 + 6 + 9, 4 + 122 + 9);
        int left = server.computeOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            int count = 0;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                if (ArtifactSlotType.isArtifact(player.getInventory().getItem(i))) count++;
            }
            return count;
        });
        check(left == 10, "10 artifacts must return to the inventory: " + left);
        clearToasts(context);
        context.takeScreenshot("artifacts_belt_removed");
        closeScreen(context);
    }

    private static void creativeTab(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("gamemode creative @a");
        context.waitTicks(5);
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitForScreen(CreativeModeInventoryScreen.class);
        context.runOnClient(client -> {
            var screen = (FabricCreativeModeInventoryScreen) client.gui.screen();
            CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.stream().filter(ModCreativeTab::isLibriTab).findFirst().orElseThrow();
            check(screen.setSelectedTab(tab), "the Libri tab must be selectable");
        });
        context.waitTicks(5);
        moveTo(context, 9 + 9, 18 + 9);
        clearToasts(context);
        context.takeScreenshot("creative_tab");
        moveTo(context, 90, 60);
        context.getInput().scroll(-10);
        context.waitTicks(5);
        clearToasts(context);
        context.takeScreenshot("creative_tab_artifacts");
        closeScreen(context);
    }

    private static List<String> blockSounds(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            List<String> heard = new ArrayList<>();
            SoundEventListener listener = (sound, events, range) -> {
                heard.add(sound.getIdentifier().getPath());
            };
            BlockPos pos = client.player.blockPosition().below();
            check(client.level.getBlockState(pos).is(Blocks.STONE), "no stone under the player: " + client.level.getBlockState(pos));
            client.getSoundManager().addListener(listener);
            try {
                client.level.addBreakingBlockEffects(pos, Direction.UP, true);
                client.level.levelEvent(client.player, LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, pos, Block.getId(Blocks.STONE.defaultBlockState()));
            } finally {
                client.getSoundManager().removeListener(listener);
            }
            return heard;
        });
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
