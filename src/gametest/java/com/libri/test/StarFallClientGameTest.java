package com.libri.test;

import com.libri.gem.Gem;
import com.libri.gem.ModGems;
import com.libri.meteorite.MeteoriteSize;
import com.libri.meteorite.MeteoriteStructure;
import com.libri.meteorite.Meteorites;
import com.libri.meteorite.ModMeteorite;
import com.libri.meteorite.StarFall;
import com.libri.savage.InfectedSavage;
import com.libri.savage.SavageGroups;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.TreeMap;

/** Small meteorites, the cluster and the starfall in an ordinary generated world. */
public class StarFallClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if ("quiet".equals(System.getProperty("libri.test.part"))) {
            try (var world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> settings.setSeed("libri")).create()) {
                world.getServer().runCommand("gamemode creative @a");
                context.waitTicks(40);
                quietMining(context, world.getServer());
            }
        }
        if (!"stars".equals(System.getProperty("libri.test.part"))) return;
        try (var world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> {
            settings.setSeed(System.getProperty("libri.test.seed", "libri"));
            settings.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.CREATIVE);
        }).create()) {
            var server = world.getServer();
            context.runOnClient(client -> {
                if (!client.gui.hud.isHidden()) client.gui.hud.toggle();
            });
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("gamemode spectator @a");
            server.runCommand("time set noon");

            // the cluster
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                BlockPos great = Meteorites.great(level);
                var cluster = Meteorites.cluster(level);
                System.out.println("[libri-test] great " + great + ", cluster " + cluster);
                int standing = 0;
                check(cluster.size() >= 3 && cluster.size() <= 4, "cluster " + cluster);
                for (var chunk : cluster) {
                    double distance = Math.hypot(chunk.getMiddleBlockX() - great.getX(), chunk.getMiddleBlockZ() - great.getZ());
                    check(distance > 180 && distance < 620 && MeteoriteStructure.isFarEnough(MeteoriteSize.ORDINARY, chunk), "distance " + distance);
                }
                for (var chunk : cluster) {
                    BlockPos middle = chunk.getMiddleBlockPosition(0);
                    var found = Meteorites.nearest(level, middle, 20);
                    System.out.println("[libri-test] cluster " + chunk + " holds " + found);
                    if (found != null) standing++;
                }
                System.out.println("[libri-test] standing in the cluster " + standing + " of " + cluster.size());
                check(standing >= 2, "the cluster is empty");
                check(SavageGroups.call(level, great).size() == MeteoriteSize.GREAT, "the great one is the loudest");
                check(SavageGroups.call(level, BlockPos.ZERO).strength() < 0.25, "the centre of the world is calm");
            });

            // how often the small ones lie in a square of 12000 blocks, by land and distance only
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                var counts = new TreeMap<String, Integer>();
                for (var set : level.getChunkSource().getGeneratorState().possibleStructureSets()) {
                    if (!(set.value().placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement spread)
                            || !(set.value().structures().getFirst().structure().value() instanceof MeteoriteStructure structure)) continue;
                    int cells = 6000 / 16 / spread.spacing();
                    long seed = level.getChunkSource().getGeneratorState().getLevelSeed();
                    for (int i = -cells; i <= cells; i++) for (int j = -cells; j <= cells; j++) {
                        var chunk = spread.getPotentialStructureChunk(seed, i * spread.spacing(), j * spread.spacing());
                        boolean land = MeteoriteStructure.isLand(level.getUncachedNoiseBiome(chunk.getMiddleBlockX() >> 2, 18, chunk.getMiddleBlockZ() >> 2));
                        counts.merge(structure.size + (land ? " land" : " sea"), 1, Integer::sum);
                    }
                }
                System.out.println("[libri-test] places " + counts);
            });

            // one of each, in the ground
            for (MeteoriteSize size : new MeteoriteSize[] {MeteoriteSize.ORDINARY, MeteoriteSize.SHARD}) {
                BlockPos place = server.computeOnServer(s -> {
                    ServerLevel level = s.overworld();
                    if (size == MeteoriteSize.ORDINARY) return Meteorites.cluster(level).getFirst().getMiddleBlockPosition(0);
                    for (int distance = 900; distance < 4000; distance += 300) for (int i = 0; i < 8; i++) {
                        BlockPos from = BlockPos.containing(Math.cos(i * Math.PI / 4) * distance, 0, Math.sin(i * Math.PI / 4) * distance);
                        long began = System.nanoTime();
                        Meteorites.Found found = Meteorites.nearest(level, from, 1000);
                        System.out.println("[libri-test] search " + (System.nanoTime() - began) / 1_000_000 + " ms: " + found);
                        if (found != null && found.size() == size) return found.pos();
                    }
                    return null;
                });
                check(place != null, "no " + size);
                server.runCommand("execute in overworld run tp @a " + place.getX() + " 150 " + place.getZ() + " 0 60");
                context.waitTicks(80);
                BlockPos exact = server.computeOnServer(s -> Meteorites.nearest(s.overworld(), place, 150).pos());
                String blocks = server.computeOnServer(s -> blocks(s.overworld(), exact, size));
                System.out.println("[libri-test] " + size + " at " + exact + ": " + blocks);
                check(blocks.contains("libri:meteorite="), size + " is not there");
                if (size == MeteoriteSize.ORDINARY) check(blocks.contains("tektite") && blocks.contains("alexandrite"), "ores: " + blocks);
                look(context, server, exact, size.crater + 12);
                context.takeScreenshot("meteorite_" + size.getSerializedName());
                server.runCommand("advancement revoke @a only libri:meteorite");
                server.runCommand("execute in overworld run tp @a " + exact.getX() + " " + exact.getY() + " " + exact.getZ());
                context.waitTicks(45);
                check(server.computeOnServer(s -> com.libri.guide.Guide.progress(s.getPlayerList().getPlayers().getFirst())).contains("meteorite"), size + " must count as found");
            }

            // the starfall, begun by the calendar
            server.runCommand("execute in overworld run tp @a 0 140 0 0 -25");
            server.runCommand("gamemode creative @a");
            server.runOnServer(s -> s.getPlayerList().getPlayers().forEach(player -> {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            }));
            context.waitTicks(30);
            check(server.computeOnServer(s -> StarFall.stars(s.overworld()).isEmpty()), "no stars before their day");
            server.runOnServer(s -> com.libri.config.ModConfig.get().starFall = false);
            server.runCommand("time add 30d");
            server.runCommand("time set midnight");
            context.waitTicks(260);
            check(server.computeOnServer(s -> !StarFall.isFalling() && StarFall.stars(s.overworld()).isEmpty()), "the setting must turn the starfall off");
            server.runOnServer(s -> com.libri.config.ModConfig.get().starFall = true);
            List<String> heard = new java.util.concurrent.CopyOnWriteArrayList<>();
            net.minecraft.client.sounds.SoundEventListener listener = (sound, events, range) -> heard.add(sound.getIdentifier().getPath());
            context.runOnClient(client -> client.getSoundManager().addListener(listener));
            int waited = 0;
            boolean pictured = false;
            while (server.computeOnServer(s -> StarFall.stars(s.overworld()).isEmpty()) && waited < 5000) {
                context.waitTicks(5);
                waited += 5;
                float[] turn = server.computeOnServer(s -> StarFall.direction(s.getPlayerList().getPlayers().getFirst()));
                if (turn != null) {
                    context.runOnClient(client -> {
                        client.player.setYRot(turn[0]);
                        client.player.setXRot(turn[1]);
                    });
                    context.waitTicks(1);
                    context.takeScreenshot("star_trail_" + waited);
                    pictured = true;
                }
            }
            System.out.println("[libri-test] the star fell after " + waited + " ticks");
            var star = server.computeOnServer(s -> StarFall.stars(s.overworld()).isEmpty() ? null : StarFall.stars(s.overworld()).getFirst());
            check(star != null && pictured, "no star has fallen");
            context.waitTicks(3);
            context.runOnClient(client -> client.getSoundManager().removeListener(listener));
            System.out.println("[libri-test] heard " + new java.util.TreeSet<>(heard));
            check(heard.contains("entity.generic.explode") && heard.contains("entity.lightning_bolt.thunder"), "the impact must be heard: " + heard);
            double distance = Math.hypot(star.pos().getX(), star.pos().getZ());
            check(distance > 290 && distance < 610, "the star fell at " + distance);
            check(server.computeOnServer(s -> StarFall.isHot(s.overworld(), star.pos())), "the star must be hot");
            server.runCommand("gamerule spawn_mobs true");
            server.runCommand("execute in overworld run tp @a " + (star.pos().getX() + 30) + " " + (star.pos().getY() + 12) + " " + star.pos().getZ() + " 90 30");
            context.waitTicks(80);
            System.out.println("[libri-test] star " + star + ": " + server.computeOnServer(s -> blocks(s.overworld(), star.pos(), star.size())));
            int guards = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(InfectedSavage.class, new AABB(star.pos()).inflate(60)).size());
            System.out.println("[libri-test] guards " + guards);
            check(guards >= 7, "guards " + guards);
            server.runCommand("time set noon");
            look(context, server, star.pos(), star.size().crater + 12);
            context.takeScreenshot("star_fallen");
            server.runCommand("execute in overworld run tp @a " + star.pos().getX() + " " + (star.pos().getY() + 5) + " " + star.pos().getZ());
            server.runCommand("time add 1d");
            server.runCommand("time set midnight");
            context.waitTicks(100);
            check(server.computeOnServer(s -> StarFall.stars(s.overworld()).size()) == 1, "the next star must wait for its day");

            // crystals of the hot star, and the arrows of moissanite and turquoise
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("kill @e[type=!player]");
            server.runCommand("gamemode survival @a");
            server.runCommand("effect give @a resistance 600 4");
            for (Gem gem : new Gem[] {null, Gem.TEKTITE}) {
                int drops = server.computeOnServer(s -> {
                    ServerLevel level = s.overworld();
                    ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                    player.getInventory().setItem(player.getInventory().getSelectedSlot(), gem == null ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_PICKAXE)
                            : GemGameTests.gear(net.minecraft.world.item.Items.NETHERITE_PICKAXE, ModGems.cut(gem)));
                    BlockPos pos = star.pos().above(7);
                    level.setBlockAndUpdate(pos, ModMeteorite.CRYSTAL.defaultBlockState());
                    player.gameMode.destroyBlock(pos);
                    var items = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3));
                    int count = items.stream().filter(item -> item.getItem().is(com.libri.LibriMod.ACHERONITE)).mapToInt(item -> item.getItem().getCount()).sum();
                    items.forEach(net.minecraft.world.entity.Entity::discard);
                    return count;
                });
                check(drops == (gem == null ? 2 : 3), "a hot crystal, " + gem + ": " + drops);
            }
            server.runCommand("gamemode creative @a");
            server.runCommand("time set noon");
            server.runCommand("execute in overworld run tp @a " + star.pos().getX() + " " + (star.pos().getY() + 60) + " " + (star.pos().getZ() - 150) + " 0 20");
            for (Gem gem : new Gem[] {Gem.MOISSANITE, Gem.TURQUOISE}) {
                server.runOnServer(s -> {
                    ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                    player.getAbilities().flying = true;
                    player.onUpdateAbilities();
                    player.getInventory().setItem(player.getInventory().getSelectedSlot(), GemGameTests.gear(net.minecraft.world.item.Items.DIAMOND_PICKAXE, ModGems.cut(gem)));
                });
                context.waitTicks(60);
                context.runOnClient(client -> {
                    client.gui.hud.getChat().clearMessages(true);
                    if (client.gui.hud.isHidden()) client.gui.hud.toggle();
                    client.gui.toastManager().clear();
                });
                context.getInput().holdKey(options -> options.keyShift);
                context.waitTicks(25);
                context.takeScreenshot("arrow_" + gem.id);
                context.getInput().releaseKey(options -> options.keyShift);
            }

            // a night that was slept through: the star falls in the morning; then a larger one
            server.runCommand("time add 30d");
            server.runCommand("time set day");
            for (waited = 0; waited < 5000 && server.computeOnServer(s -> StarFall.stars(s.overworld()).size()) < 2; waited += 20) context.waitTicks(20);
            System.out.println("[libri-test] the morning star fell after " + waited + " ticks");
            check(server.computeOnServer(s -> StarFall.stars(s.overworld()).size()) == 2, "a star must not be missed in sleep");
            server.runOnServer(s -> {
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                BlockPos below = player.blockPosition();
                StarFall.land(s.overworld(), s.overworld().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, below), MeteoriteSize.ORDINARY);
            });
            context.waitTicks(20);
            BlockPos large = server.computeOnServer(s -> StarFall.stars(s.overworld()).getLast().pos());
            System.out.println("[libri-test] a large star " + large + ": " + server.computeOnServer(s -> blocks(s.overworld(), large, MeteoriteSize.ORDINARY)));
            look(context, server, large, MeteoriteSize.ORDINARY.crater + 12);
            context.takeScreenshot("star_large");
        }
    }

    /** Monsters that appear within 44 blocks of a player who has just mined, with labradorite and without it. */
    private static void quietMining(ClientGameTestContext context, net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext server) {
        server.runCommand("time set midnight");
        server.runCommand("gamerule spawn_mobs true");
        int[] counts = new int[2];
        for (int i = 0; i < 2; i++) {
            boolean stone = i == 0;
            server.runOnServer(s -> {
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().setItem(player.getInventory().getSelectedSlot(), stone ? GemGameTests.gear(net.minecraft.world.item.Items.DIAMOND_PICKAXE, ModGems.cut(Gem.LABRADORITE)) : net.minecraft.world.item.ItemStack.EMPTY);
                BlockPos pos = player.blockPosition().above(3);
                player.level().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                player.gameMode.destroyBlock(pos);
            });
            context.waitTicks(1);
            server.runCommand("kill @e[type=!player]");
            for (int j = 0; j < 40; j++) {
                context.waitTicks(10);
                counts[i] += server.computeOnServer(s -> {
                    ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                    return s.overworld().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, player.getBoundingBox().inflate(44),
                            monster -> monster.tickCount <= 10 && monster.distanceTo(player) < 44 && !(monster instanceof InfectedSavage)).size();
                });
            }
        }
        System.out.println("[libri-test] new monsters with labradorite " + counts[0] + ", without it " + counts[1]);
        check(counts[0] == 0 && counts[1] > 0, "labradorite: " + counts[0] + " " + counts[1]);
    }

    private static void look(ClientGameTestContext context, net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext server, BlockPos place, int away) {
        server.runCommand("execute in overworld run tp @a " + place.getX() + " " + (place.getY() + away * 3 / 4) + " " + (place.getZ() - away) + " 0 36");
        context.waitTicks(50);
    }

    private static String blocks(ServerLevel level, BlockPos place, MeteoriteSize size) {
        var counts = new TreeMap<String, Integer>();
        int reach = size.crater + size.rim;
        for (BlockPos pos : BlockPos.betweenClosed(place.offset(-reach, -40, -reach), place.offset(reach, 30, reach))) {
            BlockState state = level.getBlockState(pos);
            Block block = state.getBlock();
            String name = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).toString();
            if (name.startsWith("libri:")) counts.merge(name, 1, Integer::sum);
        }
        return counts.toString();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
