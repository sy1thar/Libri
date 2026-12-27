package com.libri.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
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
        }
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
