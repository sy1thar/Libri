package com.libri.network;

import com.libri.LibriMod;
import com.libri.gem.GemActives;
import com.libri.gem.GemPerks;
import com.libri.artifact.ArtifactContainer;
import com.libri.artifact.ArtifactEffects;
import com.libri.artifact.ArtifactHolder;
import com.libri.menu.ForgeMenu;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class ModNetworking {
    private ModNetworking() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(ArtifactSyncPayload.TYPE, ArtifactSyncPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(OpenGuidePayload.TYPE, OpenGuidePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ArtifactSlotClickPayload.TYPE, ArtifactSlotClickPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ArtifactQuickEquipPayload.TYPE, ArtifactQuickEquipPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ArtifactCreativeSetPayload.TYPE, ArtifactCreativeSetPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ForgeTabPayload.TYPE, ForgeTabPayload.CODEC);

        PayloadTypeRegistry.serverboundPlay().register(GemDashPayload.TYPE, GemDashPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(GemPowerPayload.TYPE, GemPowerPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(GemSightPayload.TYPE, GemSightPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(GemPowerPayload.TYPE, (payload, context) -> context.server().execute(() -> {
            if (payload.jump()) GemActives.airJump(context.player());
            else GemActives.use(context.player(), payload.armor());
        }));

        ServerPlayNetworking.registerGlobalReceiver(GemDashPayload.TYPE, (payload, context) ->
                context.server().execute(() -> GemPerks.dash(context.player(), payload.right()))
        );

        ServerPlayNetworking.registerGlobalReceiver(ForgeTabPayload.TYPE, (payload, context) ->
                context.server().execute(() -> ForgeMenu.switchTab(context.player(), payload.tab()))
        );

        ServerPlayNetworking.registerGlobalReceiver(ArtifactSlotClickPayload.TYPE, (payload, context) ->
                context.server().execute(() -> handleSurvivalSlotClick(context.player(), payload))
        );

        ServerPlayNetworking.registerGlobalReceiver(ArtifactQuickEquipPayload.TYPE, (payload, context) ->
                context.server().execute(() -> handleQuickEquip(context.player(), payload.inventorySlot()))
        );

        ServerPlayNetworking.registerGlobalReceiver(ArtifactCreativeSetPayload.TYPE, (payload, context) ->
                context.server().execute(() -> handleCreativeSet(context.player(), payload))
        );
    }

    public static void syncToClient(ServerPlayer player) {
        ArtifactContainer artifacts = ((ArtifactHolder) player).libri$getArtifacts();
        ServerPlayNetworking.send(player, new ArtifactSyncPayload(artifacts.toSyncList()));
    }

    /** Call after any change of worn artifacts: returns items a smaller belt no longer holds, then updates effects and client. */
    public static void onArtifactsChanged(ServerPlayer player) {
        for (ItemStack stack : ((ArtifactHolder) player).libri$getArtifacts().takeOutOfClosedSlots()) {
            player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
        }
        ArtifactEffects.refresh(player);
        syncToClient(player);
    }

    private static void handleSurvivalSlotClick(ServerPlayer player, ArtifactSlotClickPayload payload) {
        int slot = payload.slotIndex();
        ArtifactContainer artifacts = ((ArtifactHolder) player).libri$getArtifacts();
        if (!artifacts.isOpen(slot) || player.isCreative()) {
            return;
        }

        ItemStack current = artifacts.getItem(slot);
        ItemStack carried = player.containerMenu.getCarried();

        if (payload.shiftClick()) {
            if (!current.isEmpty()) {
                ItemStack moving = current.copy();
                if (player.getInventory().add(moving)) {
                    artifacts.setItem(slot, ItemStack.EMPTY);
                } else if (moving.getCount() != current.getCount()) {
                    artifacts.setItem(slot, moving);
                }
            }
        } else if (carried.isEmpty()) {
            if (!current.isEmpty()) {
                player.containerMenu.setCarried(current.copy());
                artifacts.setItem(slot, ItemStack.EMPTY);
            }
        } else if (artifacts.canPlaceItem(slot, carried)) {
            if (current.isEmpty()) {
                ItemStack one = carried.split(1);
                artifacts.setItem(slot, one);
                player.containerMenu.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
            } else if (carried.getCount() == 1) {
                artifacts.setItem(slot, carried.copy());
                player.containerMenu.setCarried(current.copy());
            }
        }

        player.containerMenu.broadcastChanges();
        onArtifactsChanged(player);
    }

    private static void handleQuickEquip(ServerPlayer player, int invSlot) {
        Inventory inv = player.getInventory();
        if (invSlot < 0 || invSlot >= inv.getContainerSize()) {
            return;
        }

        ItemStack stack = inv.getItem(invSlot);
        if (stack.isEmpty()) {
            return;
        }

        ArtifactContainer artifacts = ((ArtifactHolder) player).libri$getArtifacts();
        int targetSlot = artifacts.findFreeSlot(stack);
        if (targetSlot < 0) {
            return;
        }

        ItemStack one = stack.split(1);
        artifacts.setItem(targetSlot, one);
        inv.setChanged();
        player.containerMenu.broadcastChanges();
        onArtifactsChanged(player);
    }

    private static void handleCreativeSet(ServerPlayer player, ArtifactCreativeSetPayload payload) {
        if (!player.isCreative()) {
            return;
        }

        int slot = payload.slotIndex();
        ArtifactContainer artifacts = ((ArtifactHolder) player).libri$getArtifacts();
        if (!artifacts.isOpen(slot)) {
            return;
        }

        ItemStack incoming = payload.stack();
        if (!incoming.isEmpty()) {
            if (!artifacts.canPlaceItem(slot, incoming)) {
                return;
            }
            if (incoming.getCount() > 1) {
                incoming = incoming.copyWithCount(1);
            }
        }

        artifacts.setItem(slot, incoming);
        onArtifactsChanged(player);
    }

    /** Opens the Book of Libri; carries the completed advancements, which decide what pages are open. */
    public record OpenGuidePayload(List<String> done) implements CustomPacketPayload {
        public static final Type<OpenGuidePayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "open_guide"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenGuidePayload> CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), OpenGuidePayload::done,
                        OpenGuidePayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ArtifactSyncPayload(List<ItemStack> items) implements CustomPacketPayload {
        public static final Type<ArtifactSyncPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "artifact_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ArtifactSyncPayload> CODEC =
                StreamCodec.composite(
                        ItemStack.OPTIONAL_LIST_STREAM_CODEC, ArtifactSyncPayload::items,
                        ArtifactSyncPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ArtifactSlotClickPayload(int slotIndex, int button, boolean shiftClick) implements CustomPacketPayload {
        public static final Type<ArtifactSlotClickPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "artifact_slot_click"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ArtifactSlotClickPayload> CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, ArtifactSlotClickPayload::slotIndex,
                        ByteBufCodecs.VAR_INT, ArtifactSlotClickPayload::button,
                        ByteBufCodecs.BOOL, ArtifactSlotClickPayload::shiftClick,
                        ArtifactSlotClickPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ArtifactQuickEquipPayload(int inventorySlot) implements CustomPacketPayload {
        public static final Type<ArtifactQuickEquipPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "artifact_quick_equip"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ArtifactQuickEquipPayload> CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, ArtifactQuickEquipPayload::inventorySlot,
                        ArtifactQuickEquipPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ArtifactCreativeSetPayload(int slotIndex, ItemStack stack) implements CustomPacketPayload {
        public static final Type<ArtifactCreativeSetPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "artifact_creative_set"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ArtifactCreativeSetPayload> CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, ArtifactCreativeSetPayload::slotIndex,
                        ItemStack.OPTIONAL_STREAM_CODEC, ArtifactCreativeSetPayload::stack,
                        ArtifactCreativeSetPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The player pressed a side key twice while wearing tourmaline. */
    public record GemDashPayload(boolean right) implements CustomPacketPayload {
        public static final Type<GemDashPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "gem_dash"));
        public static final StreamCodec<RegistryFriendlyByteBuf, GemDashPayload> CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.BOOL, GemDashPayload::right,
                        GemDashPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The gemstone key, or a second jump in the air. */
    public record GemPowerPayload(boolean armor, boolean jump) implements CustomPacketPayload {
        public static final Type<GemPowerPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "gem_power"));
        public static final StreamCodec<RegistryFriendlyByteBuf, GemPowerPayload> CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, GemPowerPayload::armor, ByteBufCodecs.BOOL, GemPowerPayload::jump, GemPowerPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Blocks to outline through walls; a box is given by two corners. */
    public record GemSightPayload(List<BlockPos> blocks, int color, int millis, boolean box) implements CustomPacketPayload {
        public static final Type<GemSightPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "gem_sight"));
        public static final StreamCodec<RegistryFriendlyByteBuf, GemSightPayload> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), GemSightPayload::blocks, ByteBufCodecs.INT, GemSightPayload::color,
                ByteBufCodecs.VAR_INT, GemSightPayload::millis, ByteBufCodecs.BOOL, GemSightPayload::box, GemSightPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ForgeTabPayload(int tab) implements CustomPacketPayload {
        public static final Type<ForgeTabPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "forge_tab"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ForgeTabPayload> CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, ForgeTabPayload::tab,
                        ForgeTabPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
