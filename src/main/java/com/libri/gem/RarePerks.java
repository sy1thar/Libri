package com.libri.gem;

import com.libri.mixin.DisplayAccessor;
import com.libri.mixin.MannequinAccessor;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Passive powers of the rare and the legendary stones in weapons and armor; {@link GemPerks} calls them. */
final class RarePerks {
    /** Entities made by stones; one that survives a crash of the game is removed as soon as it loads. */
    private static final String TEMPORARY = "libri_gem_temporary";
    private static final int WAVE = 200;

    private record Weakness(long until, float share) {}

    private static final class Slowed {
        long until;
        int attacks;
    }

    private static final class Thrown {
        Display.ItemDisplay entity;
        ServerPlayer player;
        Vec3 direction;
        float damage;
        int age;
        boolean returning;
        final Set<Entity> hit = new HashSet<>();
    }

    private static final Map<UUID, Weakness> WEAKENED = new HashMap<>();
    private static final Map<UUID, Slowed> SLOWED = new HashMap<>();
    private static final Map<UUID, Long> BLINDED = new HashMap<>();
    private static final Map<Entity, Long> TEMPORARIES = new HashMap<>();
    private static final List<Thrown> THROWN = new ArrayList<>();
    private static final Set<AbstractFurnaceBlockEntity> HEATED = new HashSet<>();
    /** What the last blow would take from its victim, before the victim's health runs out. */
    private static float lastBlow;

    private RarePerks() {}

    static void register() {
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !(entity instanceof ServerPlayer player && survives(player, source)));
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity.entityTags().contains(TEMPORARY) && !TEMPORARIES.containsKey(entity)) entity.discard();
        });
    }

    static void clear() {
        TEMPORARIES.keySet().forEach(Entity::discard);
        TEMPORARIES.clear();
        WEAKENED.clear();
        SLOWED.clear();
        BLINDED.clear();
        THROWN.clear();
        HEATED.clear();
    }

    /** From 0 to 1 and back within ten seconds. */
    static float wave() {
        return (1 + Mth.sin(Mth.TWO_PI * GemPerks.now() / WAVE)) / 2;
    }

    // ---- damage ----

    static float attackBonus(ServerPlayer player, GemPerks.State state, ItemStack weapon, LivingEntity victim) {
        float bonus = 1;
        if (victim instanceof Mob mob && mob.getTarget() == null && mob.getLastHurtByMob() != player) bonus *= 1 + 2 * of(weapon, Gem.LABRADORITE);
        if (victim.is(EntityTypeTags.UNDEAD)) bonus *= 1 + 0.4f * of(weapon, Gem.HELIODOR);
        float spinel = of(weapon, Gem.SPINEL);
        if (spinel > 0) bonus *= 1 + 0.01f * spinel * Math.min(30, player.getStats().getValue(Stats.ENTITY_KILLED.get(victim.getType())));
        if (!state.ametrineWeapon) bonus *= 1 + 0.2f * of(weapon, Gem.AMETRINE);
        if (!victim.onGround() && !victim.isInWater() && !victim.isPassenger()) bonus *= 1 + 0.5f * of(weapon, Gem.CELESTINE);
        if (isBehind(victim, player.position())) bonus *= 1 + of(weapon, Gem.SERPENTINE);
        if (state.gazeAt == victim && state.gaze >= 40) bonus *= 1 + 0.5f * of(weapon, Gem.CHRYSOBERYL);
        if (GemActives.inCircle(player, victim)) bonus *= 1 + 0.25f * of(weapon, Gem.DIOPTASE);
        bonus *= 1 + 0.4f * wave() * of(weapon, Gem.LARIMAR);
        bonus *= 1 + 0.4f * of(weapon, Gem.CARBONADO);
        if (GemPerks.now() <= state.bloodUntil && of(weapon, Gem.CINNABAR) > 0) bonus *= 2;
        bonus *= 1 + 0.01f * Math.min(30, player.experienceLevel) * of(weapon, Gem.SUGILITE);
        return bonus;
    }

    /** Nacre in a weapon: what the last enemy did not need goes to the next one. */
    static float takeOverflow(GemPerks.State state, ItemStack weapon) {
        return of(weapon, Gem.NACRE) > 0 ? state.overflow : 0;
    }

    static float protect(ServerPlayer player, GemPerks.State state, DamageSource source) {
        float share = 1;
        Entity attacker = source.getEntity();
        if (attacker != null && attacker.getUUID().equals(state.lastAttacker)) share *= 1 - 0.25f * GemPerks.armor(player, Gem.SPINEL);
        if (!state.ametrineArmor) share *= 1 - 0.15f * GemPerks.armor(player, Gem.AMETRINE);
        Vec3 from = source.getSourcePosition();
        if (from != null && isBehind(player, from)) share *= 1 - 0.35f * GemPerks.armor(player, Gem.STAUROLITE);
        if (GemActives.inCircle(player, player)) share *= 1 - 0.25f * GemPerks.armor(player, Gem.DIOPTASE);
        share *= 1 - 0.3f * wave() * GemPerks.armor(player, Gem.LARIMAR);
        if (source.is(DamageTypeTags.IS_EXPLOSION)) share *= 1 - 0.5f * GemPerks.armor(player, Gem.VULCANITE);
        share *= 1 - 0.35f * GemPerks.armor(player, Gem.CARBONADO);
        if (of(player.getMainHandItem(), Gem.CARBONADO) > 0) share *= 1.2f;
        return share;
    }

    static float weakened(DamageSource source) {
        Weakness weakness = source.getEntity() == null ? null : WEAKENED.get(source.getEntity().getUUID());
        return weakness != null && weakness.until() >= GemPerks.now() ? 1 - weakness.share() : 1;
    }

    /** Tanzanite lets every second attack of its victim miss. */
    static boolean misses(DamageSource source) {
        Slowed slowed = source.getEntity() == null ? null : SLOWED.get(source.getEntity().getUUID());
        return slowed != null && slowed.until >= GemPerks.now() && ++slowed.attacks % 2 == 1;
    }

    static void rememberBlow(float amount) {
        lastBlow = amount;
    }

    static void strike(ServerLevel level, ServerPlayer player, GemPerks.State state, ItemStack weapon, LivingEntity victim, float dealt) {
        long now = GemPerks.now();
        if (of(weapon, Gem.NACRE) > 0) state.overflow = victim.isAlive() ? 0 : Mth.clamp(lastBlow - dealt, 0, 20) * of(weapon, Gem.NACRE);
        float zircon = of(weapon, Gem.ZIRCON);
        if (zircon > 0) {
            double hold = 1 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            // The knockback of the hit itself comes later and would cut the throw.
            if (hold > 0) GemPerks.later(1, () -> GemPerks.push(victim, victim.getDeltaMovement().multiply(1, 0, 1).add(0, 0.6 * zircon * hold, 0)));
        }
        float heliodor = of(weapon, Gem.HELIODOR);
        if (heliodor > 0 && victim instanceof Mob mob && mob.is(EntityTypeTags.UNDEAD) && now > BLINDED.getOrDefault(mob.getUUID(), -1000L) + 160) {
            mob.setTarget(null);
            BLINDED.put(mob.getUUID(), now + Math.round(40 * heliodor));
            level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getEyeY(), mob.getZ(), 12, 0.2, 0.2, 0.2, 0.05);
        }
        float fluorite = of(weapon, Gem.FLUORITE);
        if (fluorite > 0 && state.lastLoss > 0) {
            player.heal(state.lastLoss * 0.5f * fluorite);
            state.lastLoss = 0;
        }
        float pyrite = of(weapon, Gem.PYRITE);
        if (pyrite > 0 && victim instanceof Mob mob && mob.isAlive() && mob.getAttribute(Attributes.ATTACK_DAMAGE) != null && player.getRandom().nextFloat() < 0.25f * pyrite) {
            for (LivingEntity other : GemPerks.enemies(player, victim.position(), 4)) {
                if (other == victim) continue;
                other.damageCooldownTime = 0;
                mob.doHurtTarget(level, other);
                break;
            }
        }
        if (of(weapon, Gem.CHRYSOBERYL) > 0 && state.gaze >= 40 && state.gazeAt == victim) {
            player.crit(victim);
            state.gaze = 0;
        }
        float tanzanite = of(weapon, Gem.TANZANITE);
        if (tanzanite > 0) SLOWED.computeIfAbsent(victim.getUUID(), id -> new Slowed()).until = now + Math.round(100 * tanzanite);
        float morion = of(weapon, Gem.MORION);
        if (morion > 0) WEAKENED.put(victim.getUUID(), new Weakness(now + 100, 0.25f * morion));

        float kyanite = of(weapon, Gem.KYANITE);
        if (kyanite > 0) {
            Vec3 way = victim.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            for (LivingEntity other : GemPerks.enemies(player, victim.position(), 3 * kyanite + 0.5)) {
                Vec3 offset = other.position().subtract(victim.position()).multiply(1, 0, 1);
                double along = offset.dot(way);
                if (other != victim && along > 0 && offset.subtract(way.scale(along)).length() < 1) GemPerks.echo(other, player, dealt);
            }
        }
        float staurolite = of(weapon, Gem.STAUROLITE);
        if (staurolite > 0) {
            Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
            for (LivingEntity other : GemPerks.enemies(player, player.position(), 3 * staurolite)) {
                Vec3 way = other.position().subtract(player.position()).multiply(1, 0, 1).normalize();
                if (other != victim && way.dot(look) > -0.5) GemPerks.echo(other, player, dealt * 0.5f);
            }
        }
    }

    static void wounded(ServerLevel level, ServerPlayer player, GemPerks.State state, DamageSource source, float dealt) {
        if (dealt > 0) state.lastLoss = dealt;
        state.lastAttacker = source.getEntity() == null ? null : source.getEntity().getUUID();
        float pyrite = GemPerks.armor(player, Gem.PYRITE);
        if (pyrite > 0 && player.isAlive() && player.getHealth() <= player.getMaxHealth() * 0.4f && state.ready("decoy", Math.round(800 / pyrite))) decoy(level, player, pyrite);
    }

    private static void decoy(ServerLevel level, ServerPlayer player, float power) {
        Mannequin decoy = EntityTypes.MANNEQUIN.create(level, EntitySpawnReason.TRIGGERED);
        if (decoy == null) return;
        decoy.setComponent(net.minecraft.core.component.DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
        ((MannequinAccessor) decoy).libri$setHideDescription(true);
        decoy.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        decoy.setYHeadRot(player.getYHeadRot());
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.ANIMAL_ARMOR && slot.getType() != EquipmentSlot.Type.SADDLE) decoy.setItemSlot(slot, player.getItemBySlot(slot).copy());
        }
        addTemporary(level, decoy, Math.round(160 * power));
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(20), mob -> mob.getTarget() == player)) mob.setTarget(decoy);
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false));
        GemPerks.sound(player, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1);
    }

    private static void addTemporary(ServerLevel level, Entity entity, int ticks) {
        entity.addTag(TEMPORARY);
        TEMPORARIES.put(entity, GemPerks.now() + (long) ticks);
        level.addFreshEntity(entity);
    }

    /** A volcanite blast takes health only: blocks and friends stay whole. */
    static void killed(ServerPlayer player, LivingEntity victim) {
        float vulcanite = of(player.getMainHandItem(), Gem.VULCANITE);
        if (vulcanite == 0) return;
        player.level().sendParticles(ParticleTypes.EXPLOSION, victim.getX(), victim.getY(0.5), victim.getZ(), 4, 0.8, 0.5, 0.8, 0);
        GemPerks.sound(victim, SoundEvents.GENERIC_EXPLODE.value(), 1.2f);
        for (LivingEntity other : GemPerks.enemies(player, victim.position(), 3 * vulcanite)) {
            if (other != victim) GemPerks.echo(other, player, 6 * vulcanite);
        }
    }

    static boolean dodgesArrow(ServerPlayer player, DamageSource source) {
        float benitoite = source.is(DamageTypeTags.IS_PROJECTILE) ? GemPerks.armor(player, Gem.BENITOITE) : 0;
        if (benitoite == 0 || !GemPerks.state(player).ready("dodge", Math.round(200 / benitoite))) return false;
        for (int i = 0; i < 16; i++) {
            double x = player.getX() + (player.getRandom().nextDouble() - 0.5) * 12, z = player.getZ() + (player.getRandom().nextDouble() - 0.5) * 12;
            if (player.randomTeleport(x, player.getY() + player.getRandom().nextInt(4) - 1, z, true, BlockState::isSolid)) break;
        }
        GemPerks.sound(player, SoundEvents.PLAYER_TELEPORT, 1.2f);
        return true;
    }

    private static boolean survives(ServerPlayer player, DamageSource source) {
        float sugilite = GemPerks.armor(player, Gem.SUGILITE);
        int price = sugilite > 0 ? Math.round(10 / sugilite) : 0;
        if (price == 0 || player.experienceLevel < price || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        player.giveExperienceLevels(-price);
        player.setHealth(4);
        GemPerks.sound(player, SoundEvents.TOTEM_USE, 1.3f);
        player.level().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY(0.5), player.getZ(), 40, 0.4, 0.8, 0.4, 0.3);
        return true;
    }

    /** Nacre in armor: healing beyond the full health becomes golden hearts. */
    static void keepHealing(ServerPlayer player, float spare) {
        float nacre = GemPerks.armor(player, Gem.NACRE);
        if (nacre > 0 && spare > 0.01f) player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), Math.min(8 * nacre, player.getAbsorptionAmount() + spare)));
    }

    /** Whether this creature may not choose this target now. */
    static boolean cannotTarget(Mob mob, LivingEntity target) {
        if (mob.level().isClientSide()) return false;
        return BLINDED.getOrDefault(mob.getUUID(), -1L) >= GemPerks.now() || mob instanceof Creeper && GemPerks.armor(target, Gem.CHRYSOBERYL) > 0;
    }

    static boolean isBehind(LivingEntity entity, Vec3 from) {
        Vec3 way = from.subtract(entity.position()).multiply(1, 0, 1);
        return way.lengthSqr() > 0.01 && way.normalize().dot(Vec3.directionFromRotation(0, entity.getYHeadRot())) < -0.35;
    }

    private static float of(ItemStack weapon, Gem gem) {
        return GemPerks.power(weapon, gem, GemKind.WEAPON);
    }

    // ---- time ----

    static void tickWorld() {
        long now = GemPerks.now();
        HEATED.clear();
        TEMPORARIES.entrySet().removeIf(entry -> {
            if (entry.getValue() > now && entry.getKey().isAlive()) return false;
            entry.getKey().discard();
            return true;
        });
        for (Iterator<Thrown> it = THROWN.iterator(); it.hasNext(); ) {
            if (fly(it.next())) it.remove();
        }
        if (now % 200 == 0) {
            WEAKENED.values().removeIf(weakness -> weakness.until() < now);
            SLOWED.values().removeIf(slowed -> slowed.until < now);
            BLINDED.values().removeIf(until -> until + 200 < now);
        }
    }

    static void tick(ServerPlayer player, GemPerks.State state) {
        ServerLevel level = player.level();
        int now = GemPerks.now();
        ItemStack hand = player.getMainHandItem();
        if (player.onGround() || player.isInWater()) state.airJumped = false;

        if (GemPerks.armor(player, Gem.ZIRCON) > 0 && player.isShiftKeyDown() && !player.onGround() && !player.isFallFlying() && !player.getAbilities().flying) {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOW_FALLING, 5, 0, true, false, false));
        }
        if (now % 4 == 0 && GemPerks.armor(player, Gem.HELIODOR) > 0) GemLightBlock.shine(level, BlockPos.containing(player.getEyePosition()));

        float speed = of(hand, Gem.AMETRINE) > 0 && state.ametrineWeapon ? 0.2f * of(hand, Gem.AMETRINE) : 0;
        GemPerks.bonus(player, Attributes.ATTACK_SPEED, "ametrine", speed, true);
        GemPerks.bonus(player, Attributes.MOVEMENT_SPEED, "ametrine", state.ametrineArmor ? 0.15 * GemPerks.armor(player, Gem.AMETRINE) : 0, true);
        GemPerks.bonus(player, Attributes.BLOCK_BREAK_SPEED, "larimar", Math.round(wave() * 12) * 0.05 * GemPerks.tool(player, Gem.LARIMAR), true);
        float carbonadoTool = GemPerks.tool(player, Gem.CARBONADO);
        GemPerks.bonus(player, Attributes.BLOCK_BREAK_SPEED, "carbonado", carbonadoTool, true);
        GemPerks.bonus(player, Attributes.MAX_HEALTH, "carbonado", GemPerks.armor(player, Gem.CARBONADO) > 0 ? -8 : 0, false);
        GemPerks.bonus(player, Attributes.MAX_ABSORPTION, "nacre", 8 * GemPerks.armor(player, Gem.NACRE), false);
        float lost = 1 - player.getHealth() / player.getMaxHealth();
        GemPerks.bonus(player, Attributes.MOVEMENT_SPEED, "cinnabar", Math.round(lost * 10) * 0.06 * GemPerks.armor(player, Gem.CINNABAR), true);

        float kyanite = GemPerks.armor(player, Gem.KYANITE);
        boolean straight = kyanite > 0 && player.isSprinting() && Math.abs(Mth.wrapDegrees(player.getYRot() - state.lastYaw)) < 6;
        state.lastYaw = player.getYRot();
        state.straight = straight ? state.straight + 1 : 0;
        GemPerks.bonus(player, Attributes.MOVEMENT_SPEED, "kyanite", Math.min(8, state.straight / 10) * 0.05 * kyanite, true);

        if (now % 10 == 0) {
            if (GemPerks.armor(player, Gem.FLUORITE) > 0) {
                state.path.addLast(new GemActives.Place(level.dimension(), player.position()));
                if (state.path.size() > 11) state.path.removeFirst();
            } else {
                state.path.clear();
            }
            if (GemPerks.armor(player, Gem.VOID_QUARTZ) > 0 && player.onGround()) {
                BlockPos below = player.getBlockPosBelowThatAffectsMyMovement();
                if (level.getBlockState(below).isCollisionShapeFullBlock(level, below)) state.solid = new GemActives.Place(level.dimension(), Vec3.atBottomCenterOf(below.above()));
            }
            float tanzanite = GemPerks.armor(player, Gem.TANZANITE);
            if (tanzanite > 0 && player.getHealth() <= player.getMaxHealth() * 0.4f) {
                GemPerks.enemies(player, player.position(), 8 * tanzanite).forEach(enemy -> GemPerks.effect(enemy, MobEffects.SLOWNESS, 30, 2));
            }
        }
        rescue(level, player, state);
        if (now % 5 == 0) {
            gaze(player, state, hand);
            float chrysoberyl = GemPerks.armor(player, Gem.CHRYSOBERYL);
            if (chrysoberyl > 0) scareCreepers(level, player, 8 * chrysoberyl);
        }
        float heat = GemPerks.tool(player, Gem.TANZANITE);
        if (heat > 0) heatFurnaces(level, player, state, Math.round(6 * heat));
    }

    /** Void quartz in armor: back to the last whole block from below the world. */
    private static void rescue(ServerLevel level, ServerPlayer player, GemPerks.State state) {
        float quartz = GemPerks.armor(player, Gem.VOID_QUARTZ);
        if (quartz == 0 || state.solid == null || player.getY() > level.getMinY() - 12 || state.solid.level() != level.dimension() || !state.ready("rescue", Math.round(1200 / quartz))) return;
        Vec3 place = state.solid.pos();
        player.teleportTo(place.x, place.y, place.z);
        GemPerks.push(player, Vec3.ZERO);
        player.resetFallDistance();
        GemPerks.sound(player, SoundEvents.PLAYER_TELEPORT, 0.7f);
    }

    private static void gaze(ServerPlayer player, GemPerks.State state, ItemStack hand) {
        Entity seen = of(hand, Gem.CHRYSOBERYL) > 0 && look(player, 24) instanceof EntityHitResult hit ? hit.getEntity() : null;
        state.gaze = seen != null && seen == state.gazeAt ? state.gaze + 5 : 0;
        state.gazeAt = seen;
        if (state.gaze == 40) GemPerks.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f);
    }

    static HitResult look(ServerPlayer player, double range) {
        return net.minecraft.world.entity.projectile.ProjectileUtil.getHitResultOnViewVector(player,
                entity -> entity instanceof LivingEntity && entity.isAlive() && !entity.isSpectator(), range);
    }

    private static void scareCreepers(ServerLevel level, ServerPlayer player, float range) {
        for (Creeper creeper : level.getEntitiesOfClass(Creeper.class, player.getBoundingBox().inflate(range))) {
            if (creeper.getTarget() == player) creeper.setTarget(null);
            creeper.setSwellDir(-1);
            if (!creeper.getNavigation().isDone()) continue;
            Vec3 away = DefaultRandomPos.getPosAway(creeper, 16, 7, player.position());
            if (away != null) creeper.getNavigation().moveTo(away.x, away.y, away.z, 1.2);
        }
    }

    private static void heatFurnaces(ServerLevel level, ServerPlayer player, GemPerks.State state, int range) {
        if (GemPerks.now() % 20 == 0) {
            state.furnaces.clear();
            for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-range, -3, -range), player.blockPosition().offset(range, 3, range))) {
                if (level.getBlockState(pos).hasBlockEntity() && level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity) state.furnaces.add(pos.immutable());
            }
        }
        for (BlockPos pos : state.furnaces) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace && HEATED.add(furnace)) {
                AbstractFurnaceBlockEntity.serverTick(level, pos, level.getBlockState(pos), furnace);
            }
        }
    }

    // ---- iolite: the thrown weapon ----

    /** The weapon itself never leaves the hand, only its image flies, so it cannot be lost. */
    static void throwWeapon(ServerPlayer player, ItemStack weapon, float power) {
        ServerLevel level = player.level();
        Display.ItemDisplay image = image(level, weapon, player.getEyePosition().add(0, -0.3, 0), 80);
        if (image == null) return;
        image.setYRot(player.getYRot() + 90);
        Thrown thrown = new Thrown();
        thrown.entity = image;
        thrown.player = player;
        thrown.direction = player.getLookAngle();
        thrown.damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * power;
        THROWN.add(thrown);
        player.getCooldowns().addCooldown(weapon, 20);
        GemPerks.sound(player, SoundEvents.TRIDENT_THROW.value(), 1.2f);
    }

    /** A flying picture of an item, without a body. */
    static Display.@org.jspecify.annotations.Nullable ItemDisplay image(ServerLevel level, ItemStack item, Vec3 place, int ticks) {
        Display.ItemDisplay image = EntityTypes.ITEM_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
        if (image == null) return null;
        image.getSlot(0).set(item.copy());
        ((DisplayAccessor) image).libri$setMovementDuration(1);
        image.snapTo(place.x, place.y, place.z, 0, 0);
        addTemporary(level, image, ticks);
        return image;
    }

    private static boolean fly(Thrown thrown) {
        Display.ItemDisplay image = thrown.entity;
        ServerPlayer player = thrown.player;
        if (!image.isAlive() || !player.isAlive() || player.level() != image.level()) {
            image.discard();
            return true;
        }
        thrown.age++;
        Vec3 from = image.position();
        Vec3 home = player.getEyePosition().add(0, -0.3, 0).subtract(from);
        if (thrown.returning && home.length() < 1.8 || thrown.age > 70) {
            image.discard();
            GemPerks.sound(player, SoundEvents.TRIDENT_RETURN, 1.2f);
            return true;
        }
        Vec3 to = from.add(thrown.returning ? home.normalize().scale(1.6) : thrown.direction.scale(1.6));
        if (thrown.age >= 10 || player.level().getBlockState(BlockPos.containing(to)).isSolid()) {
            if (!thrown.returning) thrown.hit.clear();
            thrown.returning = true;
        }
        if (!thrown.returning || thrown.age > 10) image.snapTo(to.x, to.y, to.z, image.getYRot(), image.getXRot() + 45);
        for (LivingEntity enemy : GemPerks.enemies(player, image.position().add(0, -0.8, 0), 2)) {
            if (!thrown.hit.add(enemy)) continue;
            enemy.damageCooldownTime = 0;
            enemy.hurtServer(player.level(), player.damageSources().playerAttack(player), thrown.damage);
        }
        return false;
    }
}
