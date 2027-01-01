package com.libri.test;

import com.libri.meteorite.ModMeteorite;
import com.libri.savage.InfectedSavage;
import com.libri.savage.SavageGroups;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** The meteorite in an ordinary generated world and the groups around it. */
public class MeteoriteClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!"world".equals(System.getProperty("libri.test.part", "world"))) return;
        try (var world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> {
            settings.setSeed(System.getProperty("libri.test.seed", "libri"));
            settings.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.CREATIVE);
        }).create()) {
            var server = world.getServer();
            // Places in other worlds, without generating them: the meteorite must always have land around it.
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                var registries = s.registryAccess();
                var source = level.getChunkSource().getGenerator().getBiomeSource();
                var noise = (net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
                var lands = registries.lookupOrThrow(net.minecraft.core.registries.Registries.BIOME).getOrThrow(net.minecraft.tags.TagKey.create(
                        net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.Identifier.fromNamespaceAndPath("libri", "meteorite_lands")));
                int wet = 0;
                long began = System.currentTimeMillis();
                for (long seed = 1; seed <= 40; seed++) {
                    var random = net.minecraft.world.level.levelgen.RandomState.create(registries.lookupOrThrow(net.minecraft.core.registries.Registries.NOISE), seed, noise.generatorSettings().value());
                    var biomes = source.createCachingResolver(random);
                    var chunk = com.libri.meteorite.MeteoritePlace.choose(seed, lands, biomes);
                    if (!lands.contains(biomes.getNoiseBiome(chunk.getMiddleBlockX() >> 2, 18, chunk.getMiddleBlockZ() >> 2))) wet++;
                }
                System.out.println("[libri-test] 40 seeds in " + (System.currentTimeMillis() - began) + " ms, without land: " + wet);
                check(wet == 0, wet + " of 40 worlds have the meteorite outside land");
            });
            BlockPos marked = server.computeOnServer(s -> com.libri.meteorite.Meteorites.great(s.overworld()));
            check(marked != null, "the world has no meteorite");
            BlockPos place = server.computeOnServer(s -> s.overworld().getChunk(marked).getAllStarts().values().stream()
                    .filter(start -> start.getStructure() instanceof com.libri.meteorite.MeteoriteStructure)
                    .map(start -> start.getBoundingBox().getCenter()).findFirst().orElseThrow());
            check(Math.hypot(place.getX() - marked.getX(), place.getZ() - marked.getZ()) < 105, place + " is far from " + marked);
            double distance = Math.hypot(place.getX(), place.getZ());
            System.out.println("[libri-test] meteorite at " + place + ", " + (int) distance + " blocks from the origin");
            check(distance > 1600 && distance < 3650, "distance " + distance);
            server.runCommand("locate structure libri:meteorite");
            context.runOnClient(client -> {
                if (!client.gui.hud.isHidden()) client.gui.hud.toggle();
            });
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("time set noon");
            server.runCommand("gamemode spectator @a");
            server.runCommand("execute in overworld run tp @a " + place.getX() + " 140 " + (place.getZ() - 40) + " 0 60");
            context.waitTicks(100);
            int[] found = server.computeOnServer(s -> {
                ServerLevel level = s.overworld();
                int rock = 0, crystal = 0, minY = 999, maxY = -999;
                for (int x = -32; x <= 32; x++) for (int z = -32; z <= 32; z++) {
                    for (int y = 0; y < 200; y++) {
                        BlockState state = level.getBlockState(new BlockPos(place.getX() + x, y, place.getZ() + z));
                        if (state.is(ModMeteorite.METEORITE)) rock++;
                        if (state.is(ModMeteorite.CRYSTAL)) crystal++;
                        if (state.is(ModMeteorite.METEORITE) || state.is(ModMeteorite.CRYSTAL)) {
                            minY = Math.min(minY, y);
                            maxY = Math.max(maxY, y);
                        }
                    }
                }
                return new int[] {rock, crystal, minY, maxY};
            });
            System.out.println("[libri-test] biome " + server.computeOnServer(s -> s.overworld().getBiome(place.atY(80)).getRegisteredName()));
            System.out.println("[libri-test] rock " + found[0] + ", crystal " + found[1] + ", y " + found[2] + ".." + found[3]);
            check(found[0] > 1000 && found[1] > 100, "the meteorite is not there");
            String veins = server.computeOnServer(s -> {
                ServerLevel level = s.overworld();
                var counts = new java.util.TreeMap<String, Integer>();
                int chunks = 0;
                for (int cx = -6; cx <= 6; cx++) for (int cz = -6; cz <= 6; cz++) {
                    var chunk = level.getChunkSource().getChunkNow((place.getX() >> 4) + cx, (place.getZ() >> 4) + cz);
                    if (chunk == null) continue;
                    chunks++;
                    for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = -64; y < 180; y++) {
                        BlockState state = chunk.getBlockState(new BlockPos(x, y, z));
                        String name = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
                        if (name.startsWith("libri:") && name.endsWith("_ore")) counts.merge(name + " in " + level.getBiome(chunk.getPos().getBlockAt(x, y, z)).getRegisteredName(), 1, Integer::sum);
                    }
                }
                return chunks + " chunks " + counts;
            });
            System.out.println("[libri-test] gem ores " + veins);
            int look = found[3];
            server.runCommand("execute in overworld run tp @a " + (place.getX() - 6) + " " + (look + 14) + " " + (place.getZ() - 44) + " 0 28");
            context.waitTicks(60);
            context.takeScreenshot("meteorite");
            server.runCommand("execute in overworld run tp @a " + place.getX() + " " + (look - 3) + " " + (place.getZ() - 24) + " 0 12");
            context.waitTicks(30);
            context.takeScreenshot("meteorite_near");
            // on the ground beside the rock and on its very top
            for (int[] spot : new int[][] {{-14, server.computeOnServer(s -> s.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, place.getX() - 14, place.getZ()))}, {0, look + 1}}) {
                server.runCommand("advancement revoke @a only libri:meteorite");
                server.runCommand("execute in overworld run tp @a " + (place.getX() + spot[0]) + " " + spot[1] + " " + place.getZ());
                context.waitTicks(45);
                check(server.computeOnServer(s -> com.libri.guide.Guide.progress(s.getPlayerList().getPlayers().getFirst())).contains("meteorite"), "the meteorite must count as found at " + spot[0] + ", y " + spot[1]);
            }

            int sent = server.computeOnServer(s -> {
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                player.level().getChunkSource().addTicketWithRadius(net.minecraft.server.level.TicketType.FORCED, player.chunkPosition(), 5);
                for (int attempt = 0; attempt < 20; attempt++) {
                    List<InfectedSavage> group = SavageGroups.send(player.level(), player);
                    if (!group.isEmpty()) {
                        InfectedSavage first = group.getFirst();
                        player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                        player.teleportTo(first.getX(), first.getY() + 9, first.getZ() - 13);
                        player.setXRot(38);
                        player.setYRot(0);
                        player.connection.teleport(first.getX(), first.getY() + 9, first.getZ() - 13, 0, 38);
                        return group.size();
                    }
                }
                return 0;
            });
            System.out.println("[libri-test] group near the meteorite: " + sent);
            check(sent >= 7, "group near the meteorite: " + sent);
            context.waitTicks(40);
            context.takeScreenshot("group");
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
