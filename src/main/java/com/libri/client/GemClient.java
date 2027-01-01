package com.libri.client;

import com.libri.gem.Gem;
import com.libri.gem.GemItem;
import com.libri.gem.GemKind;
import com.libri.gem.GemPerks;
import com.libri.gem.ModGems;
import com.libri.gem.Sockets;
import com.libri.network.ModNetworking;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/** Tooltips of gemstones and the double press of a side key. */
final class GemClient {
    private static final int DOUBLE_PRESS = 7;
    private static final KeyMapping KEY = new KeyMapping(GemKind.KEY, InputConstants.KEY_R, KeyMapping.Category.GAMEPLAY);
    private static final List<ModNetworking.GemSightPayload> SIGHTS = new ArrayList<>();
    private static boolean leftDown, rightDown, jumpDown;
    private static int airTicks;
    private static int ticks;
    private static int leftPress = -100, rightPress = -100;

    private GemClient() {}

    static void register() {
        KeyMappingHelper.registerKeyMapping(KEY);
        ClientTickEvents.END_CLIENT_TICK.register(GemClient::tick);
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.GemSightPayload.TYPE, (payload, context) -> context.client().execute(() -> SIGHTS.add(payload)));
    }

    private static void tick(Minecraft client) {
        ticks++;
        boolean left = client.options.keyLeft.isDown(), right = client.options.keyRight.isDown();
        if (client.player == null) {
            SIGHTS.clear();
            return;
        }
        SIGHTS.forEach(GemClient::outline);
        SIGHTS.clear();
        while (KEY.consumeClick()) ClientPlayNetworking.send(new ModNetworking.GemPowerPayload(client.player.isShiftKeyDown(), false));
        boolean jump = client.options.keyJump.isDown();
        airTicks = client.player.onGround() ? 0 : airTicks + 1;
        if (jump && !jumpDown && airTicks > 2 && GemPerks.armor(client.player, Gem.CELESTINE) > 0) ClientPlayNetworking.send(new ModNetworking.GemPowerPayload(false, true));
        jumpDown = jump;
        if (left && !leftDown) {
            if (ticks - leftPress <= DOUBLE_PRESS) dash(client, false);
            leftPress = ticks;
        }
        if (right && !rightDown) {
            if (ticks - rightPress <= DOUBLE_PRESS) dash(client, true);
            rightPress = ticks;
        }
        leftDown = left;
        rightDown = right;
    }

    private static void outline(ModNetworking.GemSightPayload sight) {
        GizmoStyle style = GizmoStyle.stroke(sight.color(), 2);
        if (sight.box()) {
            AABB box = new AABB(sight.blocks().getFirst()).minmax(new AABB(sight.blocks().getLast()));
            Gizmos.cuboid(box.inflate(0.01), style).setAlwaysOnTop().persistForMillis(sight.millis());
            return;
        }
        for (var pos : sight.blocks()) Gizmos.cuboid(pos, style).setAlwaysOnTop().persistForMillis(sight.millis());
    }

    private static void dash(Minecraft client, boolean right) {
        if (GemPerks.armor(client.player, Gem.TOURMALINE) > 0) ClientPlayNetworking.send(new ModNetworking.GemDashPayload(right));
    }

    static void addTooltip(ItemStack stack, List<Component> lines) {
        if (stack.getItem() instanceof GemItem stone) {
            lines.add(stone.gem.rank.title());
            if (stone.stage == GemItem.Stage.RAW) {
                LibriClient.addWrappedTooltip(lines, Component.translatable("gem.libri.raw"), Style.EMPTY.withColor(ChatFormatting.GRAY), 190);
            } else {
                for (GemKind kind : GemKind.values()) addPower(lines, kind.title(), stone.gem, kind);
                if (stone.stage == GemItem.Stage.FLAWLESS) {
                    LibriClient.addWrappedTooltip(lines, Component.translatable("gem.libri.flawless"), Style.EMPTY.withColor(ChatFormatting.GOLD), 190);
                }
            }
            return;
        }
        int reserve = stack.getOrDefault(ModGems.RESERVE, 0);
        if (reserve > 0) lines.add(Component.translatable("gem.libri.reserve", reserve).withStyle(ChatFormatting.GRAY));
        for (Item item : Sockets.of(stack).stones()) {
            if (!(item instanceof GemItem stone)) {
                lines.add(Component.literal("◇ ").append(Component.translatable("container.libri.forge.gems.empty")).withStyle(ChatFormatting.DARK_GRAY));
                continue;
            }
            lines.add(Component.literal("◆ ").append(stone.getName(new ItemStack(stone))).withColor(readable(stone.gem.color)));
            for (GemKind kind : GemKind.values()) {
                if (kind.matches(stack)) LibriClient.addWrappedTooltip(lines, stone.gem.power(kind), Style.EMPTY.withColor(ChatFormatting.GRAY), 190);
            }
        }
    }

    private static void addPower(List<Component> lines, Component title, Gem gem, GemKind kind) {
        lines.add(title.copy().append(":").withColor(readable(gem.color)));
        LibriClient.addWrappedTooltip(lines, gem.power(kind), Style.EMPTY.withColor(ChatFormatting.GRAY), 190);
    }

    /** Dark stones would be lost on the dark tooltip. */
    private static int readable(int color) {
        int brightest = Math.max(color >> 16 & 255, Math.max(color >> 8 & 255, color & 255));
        if (brightest >= 190) return color;
        int lift = 190 - brightest;
        return (color >> 16 & 255) + lift << 16 | (color >> 8 & 255) + lift << 8 | (color & 255) + lift;
    }
}
