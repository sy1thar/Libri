package com.libri.artifact;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Artifact effects that change, cause or prevent damage. */
public final class ArtifactCombat {
    public static final int PHOENIX_COOLDOWN = 10 * 60 * 20;
    private static final double PACK_RANGE = 16.0;
    private static final int HITS_PER_BOLT = 5;
    private static final float BOLT_DAMAGE = 5.0f;
    private static final Map<UUID, Integer> THUNDER_HITS = new HashMap<>();

    private ArtifactCombat() {}

    public static void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !isImmune(entity, source));
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) ->
                !(entity instanceof ServerPlayer player && reviveWithPhoenix(player, source)));
    }

    static void forget(UUID player) {
        THUNDER_HITS.remove(player);
    }

    private static boolean isImmune(LivingEntity entity, DamageSource source) {
        if (source.is(DamageTypeTags.IS_FIRE) && !source.is(DamageTypes.LAVA)) {
            return ArtifactEffects.isWearing(entity, ModArtifacts.SALAMANDER_RING);
        }
        if (source.is(DamageTypeTags.IS_LIGHTNING)) {
            return ArtifactEffects.isWearing(entity, ModArtifacts.THUNDER_BRACELET);
        }
        // The breath hurts through an effect cloud owned by the dragon.
        if (source.is(DamageTypes.DRAGON_BREATH)
                || source.getDirectEntity() instanceof AreaEffectCloud && source.getEntity() instanceof EnderDragon) {
            return ArtifactEffects.isWearing(entity, ModArtifacts.DRAGON_NECKLACE);
        }
        return false;
    }

    public static float modifyDamage(LivingEntity victim, DamageSource source, float amount) {
        if (source.is(DamageTypes.LAVA) && ArtifactEffects.isWearing(victim, ModArtifacts.SALAMANDER_RING)) {
            amount *= 0.5f;
        }
        Entity attacker = source.getEntity();
        if (ArtifactEffects.isWearing(attacker, ModArtifacts.DRAGON_NECKLACE)) {
            amount *= 1.15f;
        }
        if (attacker instanceof Wolf wolf && wolf.getOwner() instanceof ServerPlayer owner
                && wolf.level() == owner.level() && wolf.distanceTo(owner) <= PACK_RANGE
                && ArtifactEffects.isWearing(owner, ModArtifacts.WOLF_NECKLACE)) {
            amount *= 1.3f;
        }
        return amount;
    }

    /** @param dealt health the victim really lost */
    public static void afterDamage(ServerLevel level, LivingEntity victim, DamageSource source, float dealt) {
        if (dealt <= 0 || !(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player || victim == player) {
            return;
        }
        if (ArtifactEffects.isWearing(player, ModArtifacts.BLOOD_RING)) {
            player.heal(dealt * 0.1f);
        }
        if (ArtifactEffects.isWearing(player, ModArtifacts.THUNDER_BRACELET)
                && THUNDER_HITS.merge(player.getUUID(), 1, Integer::sum) >= HITS_PER_BOLT) {
            THUNDER_HITS.remove(player.getUUID());
            strike(level, player, victim);
        }
    }

    private static void strike(ServerLevel level, ServerPlayer player, LivingEntity victim) {
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt == null) {
            return;
        }
        // A real bolt would set the surroundings on fire and hit bystanders.
        bolt.setVisualOnly(true);
        bolt.setPos(victim.position());
        level.addFreshEntity(bolt);
        if (victim.isAlive()) {
            victim.damageCooldownTime = 0;
            victim.hurtServer(level, new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE)
                    .getOrThrow(DamageTypes.LIGHTNING_BOLT), bolt, player), BOLT_DAMAGE);
        }
    }

    private static boolean reviveWithPhoenix(ServerPlayer player, DamageSource source) {
        ArtifactHolder holder = (ArtifactHolder) player;
        long now = player.level().getGameTime();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || now < holder.libri$getPhoenixReadyAt()
                || !ArtifactEffects.isWearing(player, ModArtifacts.PHOENIX_PENDANT)) {
            return false;
        }
        holder.libri$setPhoenixReadyAt(now + PHOENIX_COOLDOWN);
        player.setHealth(8.0f);
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));
        player.level().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.2f);
        player.level().sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(1.0) - 0.8, player.getZ(), 60, 0.4, 0.7, 0.4, 0.08);
        player.sendSystemMessage(Component.translatable("message.libri.phoenix_pendant"), true);
        return true;
    }
}
