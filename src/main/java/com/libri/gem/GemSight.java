package com.libri.gem;

import com.libri.network.ModNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;

/** Blocks that stones show through walls; the client draws their outlines. */
final class GemSight {
    private static final int LIMIT = 128;

    private GemSight() {}

    private static void send(ServerPlayer player, List<BlockPos> blocks, int color, int millis, boolean box) {
        if (!blocks.isEmpty() && player.connection != null && ServerPlayNetworking.canSend(player, ModNetworking.GemSightPayload.TYPE)) {
            ServerPlayNetworking.send(player, new ModNetworking.GemSightPayload(blocks, color, millis, box));
        }
    }

    static void sendBox(ServerPlayer player, BlockPos from, BlockPos to, int color) {
        send(player, List.of(from, to), color, 1050, true);
    }

    static List<BlockPos> sameOre(ServerLevel level, BlockPos center, BlockState ore, int range) {
        String name = plainName(ore.getBlock());
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-range, -range, -range), center.offset(range, range, range))) {
            if (found.size() < LIMIT && !pos.equals(center) && plainName(level.getBlockState(pos).getBlock()).equals(name)) found.add(pos.immutable());
        }
        return found;
    }

    /** The ore in stone and in deepslate is the same ore. */
    private static String plainName(Block block) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).toString().replace(":deepslate_", ":");
    }

    static void showOre(ServerPlayer player, BlockPos center, BlockState ore, float power) {
        send(player, sameOre(player.level(), center, ore, Math.round(8 * power)), 0xFFE82C68, 6000, false);
    }

    /** Chrysoberyl: lava and empty space behind the wall in front of the player. */
    static void lookThroughWall(ServerPlayer player, float power) {
        if (power == 0 || !(player.pick(player.blockInteractionRange(), 1, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        ServerLevel level = player.level();
        Direction ahead = hit.getDirection().getOpposite();
        List<BlockPos> lava = new ArrayList<>(), empty = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(hit.getBlockPos().offset(-3, -3, -3), hit.getBlockPos().offset(3, 3, 3))) {
            BlockPos place = pos.relative(ahead, 4).immutable(); // the cube begins one block behind the wall
            for (int i = 0; i < (power > 1 ? 2 : 1); i++, place = place.relative(ahead, 7)) {
                BlockState state = level.getBlockState(place);
                if (state.getFluidState().is(FluidTags.LAVA) && lava.size() < LIMIT) lava.add(place);
                else if (state.isAir() && empty.size() < LIMIT && hasWall(level, place)) empty.add(place);
            }
        }
        send(player, lava, 0xFFFF5A1C, 1050, false);
        send(player, empty, 0xFFD0E0E8, 1050, false);
    }

    private static boolean hasWall(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            if (level.getBlockState(pos.relative(side)).isSolid()) return true;
        }
        return false;
    }
}
