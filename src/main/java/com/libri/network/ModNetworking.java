package com.libri.network;

import com.libri.LibriMod;
import com.libri.artifact.ArtifactContainer;
import com.libri.artifact.ArtifactEffects;
import com.libri.artifact.ArtifactHolder;
import com.libri.artifact.ArtifactSlotType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class ModNetworking {
    private ModNetworking() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(ArtifactSyncPayload.TYPE, ArtifactSyncPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ArtifactSlotClickPayload.TYPE, ArtifactSlotClickPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ArtifactQuickEquipPayload.TYPE, ArtifactQuickEquipPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ArtifactCreativeSetPayload.TYPE, ArtifactCreativeSetPayload.CODEC);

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

    private static void handleSurvivalSlotClick(ServerPlayer player, ArtifactSlotClickPayload payload) {
        ArtifactSlotType type = ArtifactSlotType.byIndex(payload.slotIndex());
        if (type == null || player.isCreative()) {
            return;
        }

        ArtifactContainer artifacts = ((ArtifactHolder) player).libri$getArtifacts();
        ItemStack current = artifacts.getItem(type.index());
        ItemStack carried = player.containerMenu.getCarried();

        if (payload.shiftClick()) {
            if (!current.isEmpty()) {
                ItemStack moving = current.copy();
                if (player.getInventory().add(moving)) {
                    artifacts.setItem(type.index(), ItemStack.EMPTY);
                } else if (moving.getCount() != current.getCount()) {
                    artifacts.setItem(type.index(), moving);
                }
            }
        } else if (carried.isEmpty()) {
            if (!current.isEmpty()) {
                player.containerMenu.setCarried(current.copy());
                artifacts.setItem(type.index(), ItemStack.EMPTY);
            }
        } else if (type.accepts(carried)) {
            if (current.isEmpty()) {
                ItemStack one = carried.split(1);
                artifacts.setItem(type.index(), one);
                player.containerMenu.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
            } else if (carried.getCount() == 1) {
                artifacts.setItem(type.index(), carried.copy());
                player.containerMenu.setCarried(current.copy());
            }
        }

        player.containerMenu.broadcastChanges();
        ArtifactEffects.syncFlight(player);
        syncToClient(player);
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
        int targetSlot = ArtifactSlotType.findCompatibleSlot(artifacts, stack);
        if (targetSlot < 0) {
            return;
        }

        ItemStack one = stack.split(1);
        artifacts.setItem(targetSlot, one);
        inv.setChanged();
        player.containerMenu.broadcastChanges();
        ArtifactEffects.syncFlight(player);
        syncToClient(player);
    }

    private static void handleCreativeSet(ServerPlayer player, ArtifactCreativeSetPayload payload) {
        if (!player.isCreative()) {
            return;
        }

        ArtifactSlotType type = ArtifactSlotType.byIndex(payload.slotIndex());
        if (type == null) {
            return;
        }

        ItemStack incoming = payload.stack();
        if (!incoming.isEmpty()) {
            if (!type.accepts(incoming)) {
                return;
            }
            if (incoming.getCount() > 1) {
                incoming = incoming.copyWithCount(1);
            }
        }

        ArtifactContainer artifacts = ((ArtifactHolder) player).libri$getArtifacts();
        artifacts.setItem(type.index(), incoming);
        ArtifactEffects.syncFlight(player);
        syncToClient(player);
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
}
