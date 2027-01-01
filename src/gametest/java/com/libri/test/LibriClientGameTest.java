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
import com.libri.client.gui.GuideScreen;
import com.libri.client.gui.RuneAltarScreen;
import com.libri.gem.Gem;
import com.libri.gem.ModGems;
import com.libri.gem.Sockets;
import com.libri.guide.Guide;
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
        if ("sounds".equals(System.getProperty("libri.test.part"))) {
            savageVoices(context);
            return;
        }
        if (!"screens".equals(System.getProperty("libri.test.part", "screens"))) return;
        try (var world = context.worldBuilder().create()) {
            context.waitTicks(40);
            guide(context, world.getServer());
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
            gemKeys(context, world.getServer());
            context.runOnClient(client -> client.gui.setScreen(com.libri.config.ModConfigScreen.create(null)));
            context.waitTicks(5);
            clearToasts(context);
            context.takeScreenshot("config");
            context.runOnClient(client -> client.gui.setScreen(null));
            creativeTab(context, world.getServer());
            savages(context, world.getServer());
        }
    }

    /** The book arrives by itself, opens by a click and shows only what the player has seen. */
    private static void guide(ClientGameTestContext context, TestServerContext server) {
        int books = context.computeOnClient(client -> client.player.getInventory().countItem(Guide.ITEM));
        check(books == 1, "a new player must get one book: " + books);
        server.runCommand("gamemode survival @a");
        openGuide(context);
        clearToasts(context);
        context.takeScreenshot("guide_start");
        guideSection(context, Guide.Section.CHARMS, 0, "guide_charms_closed");
        guideSection(context, Guide.Section.BESTIARY, 0, "guide_bestiary_closed");

        // a look at a savage is a meeting, through a wall it is not
        context.runOnClient(client -> client.gui.setScreen(null));
        server.runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 5");
        server.runCommand("execute at @p run summon libri:savage_club ~ ~ ~6 {NoAI:1b,NoGravity:1b}");
        server.runCommand("execute at @p run fill ~-1 ~ ~3 ~1 ~2 ~3 stone");
        context.waitTicks(45);
        check(!progress(server).contains("book/met_club"), "a savage behind a wall is not met");
        server.runCommand("execute at @p run fill ~-1 ~ ~3 ~1 ~2 ~3 air");
        context.waitTicks(45);
        check(progress(server).contains("book/met_club"), "a savage in sight must open its page");
        check(!progress(server).contains("book/slain_club") && !progress(server).contains("savage"), "it is still alive");
        context.takeScreenshot("guide_new_entry");
        server.runCommand("kill @e[type=!player]");
        server.runCommand("advancement revoke @a only libri:book/met_club");

        for (String name : List.of("alchemy_table", "belt", "acheronite", "rune_altar", "savage", "first_artifact", "book/met_sword", "book/met_shield", "book/slain_sword", "book/gem_ruby", "book/gem_zircon")) {
            server.runCommand("advancement grant @a only libri:" + name);
        }
        context.waitTicks(5);
        openGuide(context);
        guideSection(context, Guide.Section.GUIDES, 1, "guide_table");
        guideSection(context, Guide.Section.GUIDES, 6, "guide_search");
        guideClick(context, 291, 179);
        context.takeScreenshot("guide_search_2");
        guideSection(context, Guide.Section.CHARMS, 4, "guide_charms");
        guideSection(context, Guide.Section.UPGRADES, 1, "guide_belt");
        guideSection(context, Guide.Section.UPGRADES, 4, "guide_levels");
        guideSection(context, Guide.Section.LORE, 2, "guide_lore");
        guideSection(context, Guide.Section.GEMS, 1, "guide_gems");
        guideSection(context, Guide.Section.GEMS, 2, "guide_gem_first");
        guideSection(context, Guide.Section.GEMS, 3, "guide_gem_second");
        guideSection(context, Guide.Section.BESTIARY, 1, "guide_bestiary");
        guideClick(context, 291, 179);
        context.takeScreenshot("guide_bestiary_page_2");
        guideSection(context, Guide.Section.BESTIARY, 2, "guide_bestiary_met");
        context.runOnClient(client -> client.gui.setScreen(null));
        check(context.computeOnClient(client -> client.player.getInventory().countItem(Guide.ITEM)) == 1, "the book must come only once");

        context.runOnClient(client -> {
            var advancements = client.player.connection.getAdvancements();
            advancements.setSelectedTab(advancements.get(net.minecraft.resources.Identifier.fromNamespaceAndPath("libri", "root")), true);
        });
        context.getInput().pressKey(options -> options.keyAdvancements);
        context.waitTicks(10);
        clearToasts(context);
        context.takeScreenshot("advancements");
        context.runOnClient(client -> client.gui.setScreen(null));
        server.runCommand("advancement revoke @a from libri:alchemy_table");
        context.waitTicks(5);
    }

    private static java.util.Set<String> progress(TestServerContext server) {
        return server.computeOnServer(s -> Guide.progress(s.getPlayerList().getPlayers().getFirst()));
    }

    private static void openGuide(ClientGameTestContext context) {
        context.runOnClient(client -> {
            client.gui.setScreen(null);
            client.gameMode.useItem(client.player, net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        context.waitForScreen(GuideScreen.class);
        context.waitTicks(3);
    }

    private static void guideSection(ClientGameTestContext context, Guide.Section section, int row, String screenshot) {
        guideClick(context, 10, 14 + 12 + section.ordinal() * 27);
        guideClick(context, 90, 36 + 9 + row * 19);
        clearToasts(context);
        context.takeScreenshot(screenshot);
    }

    private static void guideClick(ClientGameTestContext context, int x, int y) {
        double[] point = context.computeOnClient(client -> {
            var screen = client.gui.screen();
            double scale = client.getWindow().getGuiScale();
            return new double[] {((screen.width - GuideScreen.WIDTH) / 2 + x) * scale, ((screen.height - GuideScreen.HEIGHT) / 2 + y) * scale};
        });
        context.getInput().setCursorPos(point[0], point[1]);
        context.waitTicks(2);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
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
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            player.giveExperienceLevels(40);
            player.getInventory().setItem(9, new ItemStack(com.libri.LibriMod.ACHERONITE, 10));
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.set(ModGems.SOCKETS, new Sockets(List.of(ModGems.cut(Gem.RUBY))));
            player.containerMenu.getSlot(0).set(sword);
            player.containerMenu.getSlot(4).set(new ItemStack(ModGems.raw(Gem.OPAL), 5));
        });
        context.waitTicks(5);
        clickAt(context, 131 + 8, 29 + 8); // the lock of the second socket: 12 acheronite are needed, there are 10
        check(context.computeOnClient(client -> ((com.libri.menu.ForgeGemsMenu) client.player.containerMenu).openSockets()) == 1, "the socket must stay closed");
        context.takeScreenshot("forge_gems_locked");
        server.runCommand("give @a libri:acheronite 20");
        context.waitTicks(3);
        clickAt(context, 131 + 8, 29 + 8);
        clickAt(context, 127 + 8, 67 + 8);
        check(context.computeOnClient(client -> ((com.libri.menu.ForgeGemsMenu) client.player.containerMenu).openSockets()) == 2, "the click must open the socket");
        check(context.computeOnClient(client -> client.player.containerMenu.getCarried().is(ModGems.cut(Gem.OPAL))), "the click must cut the stone");
        clickAt(context, 131 + 8, 29 + 8);
        moveTo(context, 61 + 8, 29 + 8);
        clearToasts(context);
        context.takeScreenshot("forge_gems_sword");
        check(server.computeOnServer(s -> Sockets.of(s.getPlayerList().getPlayers().getFirst().containerMenu.getSlot(0).getItem()).strength(Gem.OPAL)) == 1, "the stone must be in the sword");
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            player.containerMenu.getSlot(0).set(ItemStack.EMPTY);
            player.containerMenu.getSlot(4).set(ItemStack.EMPTY);
        });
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

    /** Needs no world: the recordings are read from the resources. */
    private static void savageVoices(ClientGameTestContext context) {
        int clips = context.computeOnClient(client -> {
            var found = new java.util.TreeSet<String>();
            var random = net.minecraft.util.RandomSource.create(1);
            ModSavages.VOICES.forEach((kind, voice) -> {
                for (var cue : List.of(voice.idle(), voice.hurt(), voice.death(), voice.roar(), voice.attack())) {
                    var event = client.getSoundManager().getSoundEvent(cue.location());
                    check(event != null, "no sounds for " + cue.location());
                    for (int i = 0; i < 100; i++) {
                        var path = event.getSound(random).getPath();
                        check(path.getPath().startsWith("sounds/savage/" + kind.id + "/"), cue.location() + " plays " + path);
                        try (var in = client.getResourceManager().open(path); var ogg = new net.minecraft.client.sounds.JOrbisAudioStream(in)) {
                            check(ogg.getFormat().getChannels() == 1, "only mono sounds fade with distance: " + path);
                            if (found.add(path.getPath())) check(ogg.readAll().remaining() > 2000, "empty " + path);
                        } catch (java.io.IOException e) {
                            throw new AssertionError("cannot play " + path, e);
                        }
                    }
                }
            });
            return found.size();
        });
        check(ModSavages.VOICES.size() == 4 && clips == 35, "every recording must be used: " + clips);
    }

    private static void savages(ClientGameTestContext context, TestServerContext server) {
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

    /** Powers that begin with a key on the client: dash, second jump, crawling, the gemstone key. */
    private static void gemKeys(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("gamemode survival @a");
        server.runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 0");
        server.runCommand("execute at @p run fill ~-8 ~ ~-8 ~8 ~5 ~8 air");
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS), sword = new ItemStack(Items.DIAMOND_SWORD);
            ((com.libri.artifact.ArtifactHolder) player).libri$getArtifacts().clearContent(); // the angel ring would fly instead of jumping
            boots.set(ModGems.SOCKETS, new Sockets(List.of(ModGems.cut(Gem.TOURMALINE), ModGems.cut(Gem.CELESTINE), ModGems.cut(Gem.SERPENTINE))));
            sword.set(ModGems.SOCKETS, new Sockets(List.of(ModGems.cut(Gem.AMETRINE))));
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, boots);
            player.getInventory().setItem(player.getInventory().getSelectedSlot(), sword);
        });
        context.waitTicks(20);
        double x = context.computeOnClient(client -> client.player.getX());
        for (int i = 0; i < 2; i++) {
            context.getInput().holdKeyFor(options -> options.keyLeft, 1);
            context.waitTicks(1);
        }
        context.waitTicks(20);
        double dashed = context.computeOnClient(client -> client.player.getX()) - x;
        check(dashed > 2.5, "tourmaline must dash to the left: " + dashed);

        double y = context.computeOnClient(client -> client.player.getY());
        context.getInput().holdKeyFor(options -> options.keyJump, 1);
        context.waitTicks(5);
        context.getInput().holdKeyFor(options -> options.keyJump, 1);
        double top = y;
        for (int i = 0; i < 20; i++) {
            context.waitTicks(1);
            top = Math.max(top, context.computeOnClient(client -> client.player.getY()));
        }
        check(top - y > 1.8, "celestine must jump twice: " + (top - y));

        server.runCommand("execute at @p run fill ~-1 ~1 ~2 ~1 ~2 ~5 stone");
        server.runCommand("execute at @p run fill ~-1 ~ ~2 ~-1 ~ ~5 stone");
        server.runCommand("execute at @p run fill ~1 ~ ~2 ~1 ~ ~5 stone");
        server.runCommand("execute as @p at @s align xz run tp @s ~0.5 ~ ~0.5 0 0");
        context.waitTicks(5);
        double z = context.computeOnClient(client -> client.player.getZ());
        context.getInput().holdKey(options -> options.keyShift);
        context.getInput().holdKey(options -> options.keyUp);
        context.waitTicks(80);
        double crawled = context.computeOnClient(client -> client.player.getZ()) - z;
        context.takeScreenshot("gem_crawl");
        context.getInput().releaseKey(options -> options.keyUp);
        context.getInput().releaseKey(options -> options.keyShift);
        check(crawled > 2.5, "serpentine must crawl into the gap: " + crawled);
        server.runCommand("execute at @p run fill ~-3 ~ ~-6 ~3 ~3 ~6 air");

        context.getInput().pressKey(InputConstants.KEY_R);
        context.waitTicks(5);
        context.takeScreenshot("gem_key");
        check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED)) > 1.8, "the gemstone key must switch ametrine");

        // a few ores behind a wall, one of them broken with spinel
        server.runCommand("execute at @p run fill ~-4 ~ ~4 ~4 ~4 ~4 stone");
        server.runCommand("execute at @p run setblock ~2 ~1 ~6 iron_ore");
        server.runCommand("execute at @p run setblock ~-2 ~2 ~6 deepslate_iron_ore");
        server.runCommand("execute at @p run setblock ~ ~1 ~3 iron_ore");
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
            pickaxe.set(ModGems.SOCKETS, new Sockets(List.of(ModGems.cut(Gem.SPINEL))));
            player.getInventory().setItem(player.getInventory().getSelectedSlot(), pickaxe);
            player.gameMode.destroyBlock(player.blockPosition().offset(0, 1, 3));
        });
        context.waitTicks(10);
        context.takeScreenshot("gem_sight");
        server.runCommand("execute at @p run fill ~-4 ~ ~1 ~4 ~4 ~7 air");
        server.runCommand("clear @a diamond_boots");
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
        int[] sizes = new int[com.libri.client.gui.CreativeSections.Section.values().length];
        for (int i = 0; i < sizes.length; i++) {
            moveTo(context, -10, 2 + 9 + i * 19);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(3);
            sizes[i] = context.computeOnClient(client -> ((CreativeModeInventoryScreen) client.gui.screen()).getMenu().items.size());
            context.takeScreenshot("creative_section_" + i);
        }
        int sum = 0;
        for (int i = 1; i < sizes.length; i++) sum += sizes[i];
        check(sizes[0] == sum && sizes[1] == 21 && sizes[3] == 49 * 3 && sizes[5] == 18 && sizes[6] == 4, "sections of the tab: " + java.util.Arrays.toString(sizes));
        moveTo(context, -10, 2 + 9);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(2);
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
