package com.libri.artifact;

import com.libri.LibriMod;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Passive effects of worn artifacts. Damage-related ones are in {@link ArtifactCombat}. */
public final class ArtifactEffects {
    private static final double MAGNET_RANGE = 6.0;
    private static final float HOURGLASS_SCALE = 1.5f;
    private static final Set<UUID> MOONLIT = new HashSet<>();

    private record Bonus(Item artifact, Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
        Identifier id() {
            return Identifier.fromNamespaceAndPath(LibriMod.MOD_ID,
                    "artifact/" + artifact.builtInRegistryHolder().key().identifier().getPath());
        }
    }

    // Each artifact changes an attribute at most once, so the artifact name is enough for the modifier id.
    private static final List<Bonus> BONUSES = List.of(
            new Bonus(ModArtifacts.TIDE_RING, Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0, AttributeModifier.Operation.ADD_VALUE),
            new Bonus(ModArtifacts.WOLF_NECKLACE, Attributes.MOVEMENT_SPEED, 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            new Bonus(ModArtifacts.TITAN_BRACELET, Attributes.MAX_HEALTH, 8.0, AttributeModifier.Operation.ADD_VALUE),
            new Bonus(ModArtifacts.TITAN_BRACELET, Attributes.KNOCKBACK_RESISTANCE, 0.5, AttributeModifier.Operation.ADD_VALUE),
            new Bonus(ModArtifacts.MINER_BRACELET, Attributes.BLOCK_BREAK_SPEED, 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            new Bonus(ModArtifacts.CLOVER_CHARM, Attributes.LUCK, 1.0, AttributeModifier.Operation.ADD_VALUE));

    private ArtifactEffects() {}

    public static boolean isWearing(Entity entity, Item artifact) {
        return entity instanceof ArtifactHolder holder && holder.libri$getArtifacts().hasItem(artifact);
    }

    /** Everything that only depends on what is worn. */
    public static void refresh(ServerPlayer player) {
        syncFlight(player);
        for (Bonus bonus : BONUSES) {
            var attribute = player.getAttribute(bonus.attribute());
            if (attribute == null) {
                continue;
            }
            boolean worn = isWearing(player, bonus.artifact());
            if (worn && !attribute.hasModifier(bonus.id())) {
                // Saved with the player: a transient health bonus would cut the extra hearts on every login.
                attribute.addPermanentModifier(new AttributeModifier(bonus.id(), bonus.amount(), bonus.operation()));
            } else if (!worn && attribute.hasModifier(bonus.id())) {
                attribute.removeModifier(bonus.id());
                if (player.getHealth() > player.getMaxHealth()) {
                    player.setHealth(player.getMaxHealth());
                }
            }
        }
    }

    public static void tick(ServerPlayer player) {
        refresh(player);
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        if (isWearing(player, ModArtifacts.TIDE_RING)) {
            player.setAirSupply(player.getMaxAirSupply());
        }
        if (isWearing(player, ModArtifacts.ABYSS_EYE)) {
            player.removeEffect(MobEffects.DARKNESS);
        }
        tickMoonlight(player);
        if (isWearing(player, ModArtifacts.STAR_PENDANT) && !player.isShiftKeyDown()) {
            attractLoot(player);
        }
    }

    public static void forget(UUID player) {
        MOONLIT.remove(player);
        ArtifactCombat.forget(player);
    }

    public static void syncFlight(ServerPlayer player) {
        ArtifactHolder holder = (ArtifactHolder) player;
        if (player.isCreative() || player.isSpectator()) {
            holder.libri$setFlightGrantedByRing(false);
            return;
        }

        boolean granted = holder.libri$isFlightGrantedByRing();
        if (isWearing(player, ModArtifacts.ANGEL_RING)) {
            if (!player.getAbilities().mayfly) {
                player.getAbilities().mayfly = true;
                holder.libri$setFlightGrantedByRing(true);
                player.onUpdateAbilities();
            }
        } else if (granted) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            holder.libri$setFlightGrantedByRing(false);
            player.onUpdateAbilities();
        }
    }

    private static void tickMoonlight(ServerPlayer player) {
        if (isWearing(player, ModArtifacts.MOON_PENDANT) && player.level().isDarkOutside()) {
            MOONLIT.add(player.getUUID());
            keepEffect(player, MobEffects.NIGHT_VISION);
            keepEffect(player, MobEffects.SPEED);
        } else if (MOONLIT.remove(player.getUUID())) {
            dropEffect(player, MobEffects.NIGHT_VISION);
            dropEffect(player, MobEffects.SPEED);
        }
    }

    private static void keepEffect(Player player, Holder<MobEffect> effect) {
        MobEffectInstance current = player.getEffect(effect);
        // Night vision flickers during its last 200 ticks, so renew it earlier.
        if (current == null || !current.isInfiniteDuration() && current.getDuration() < 260) {
            player.addEffect(new MobEffectInstance(effect, 400, 0, true, false, false));
        }
    }

    /** Ends only what {@link #keepEffect} gave: potions are not ambient. */
    private static void dropEffect(Player player, Holder<MobEffect> effect) {
        MobEffectInstance current = player.getEffect(effect);
        if (current != null && current.isAmbient() && !current.isVisible() && current.getDuration() <= 400) {
            player.removeEffect(effect);
        }
    }

    private static void attractLoot(ServerPlayer player) {
        var box = player.getBoundingBox().inflate(MAGNET_RANGE);
        for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, box, item -> !item.hasPickUpDelay())) {
            if (hasRoom(player, item.getItem())) {
                pull(item, player);
            }
        }
        for (ExperienceOrb orb : player.level().getEntitiesOfClass(ExperienceOrb.class, box)) {
            pull(orb, player);
        }
    }

    private static boolean hasRoom(Player player, ItemStack stack) {
        return player.getInventory().getFreeSlot() >= 0 || player.getInventory().getSlotWithRemainingSpace(stack) >= 0;
    }

    private static void pull(Entity entity, Player player) {
        Vec3 way = player.position().add(0, player.getBbHeight() / 2, 0).subtract(entity.position());
        double distance = way.length();
        if (distance <= MAGNET_RANGE + 1 && distance > 0.1) {
            entity.setDeltaMovement(way.scale(Math.min(0.45, distance) / distance));
        }
    }

    /** Alchemist's Hourglass: helpful effects from potions last longer. */
    public static MobEffectInstance extendPotion(Entity target, MobEffectInstance effect) {
        if (effect.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL
                && isWearing(target, ModArtifacts.ALCHEMIST_HOURGLASS)) {
            return effect.withScaledDuration(HOURGLASS_SCALE);
        }
        return effect;
    }
}
