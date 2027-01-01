package com.libri.gem;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What gemstones do in weapons and armor, and everything that depends on time. Mining is in {@link GemMining}.
 * A power is 1 for a cut stone and 1.5 for a flawless one. Equal stones on several pieces of armor do not add up: the strongest counts.
 */
public final class GemPerks {
    private static final TagKey<Block> PATHS = TagKey.create(Registries.BLOCK, ModGems.id("paths"));
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int CHARGE_TIME = 40;
    private static final int CHARGE_LASTS = 200;
    private static final double ALLY_RANGE = 10;
    private static final long NEVER = -100_000;

    /** What the stones remember about a player; times are ticks of the server. */
    static final class State {
        int streak;
        long lastHit = NEVER;
        int mined;
        long lastMined = NEVER;
        int hungerBlocks;
        int pinHits;
        long lastHurt;
        int sneaking;
        long chargedUntil = NEVER;
        boolean weaponCharged, jumpCharged, toolCharged, leaping;
        long opalReady, layerReady, dashReady;
        Vec3 place = Vec3.ZERO;
        long stillSince;
        boolean enemyNear;
        // rare and legendary stones
        boolean ametrineWeapon, ametrineArmor, ametrineTool, bloodMining, blastArmed, airJumped;
        float overflow, lastLoss, lastYaw;
        int gaze, straight, minedForLight, stones;
        Entity gazeAt;
        UUID lastAttacker;
        long bloodUntil = NEVER, circleUntil = NEVER;
        float circleRange;
        GemActives.Place circle, solid, mark;
        final java.util.ArrayDeque<GemActives.Place> path = new java.util.ArrayDeque<>();
        final List<BlockPos> furnaces = new ArrayList<>();
        BlockPos cornerA, cornerB;
        ResourceKey<Level> cornerLevel;
        int food;
        GemMining.Broken lastBroken;
        int starHits;
        long savagesAngry = NEVER;
        private final Map<String, Long> cooldowns = new HashMap<>();

        /** Starts the rest of a power, unless it is still resting. */
        boolean ready(String power, int ticks) {
            if (waits(power) > 0) return false;
            cooldowns.put(power, (long) now + ticks);
            return true;
        }

        int waits(String power) {
            return (int) Math.max(0, cooldowns.getOrDefault(power, NEVER) - now);
        }
    }

    private record Echo(int time, LivingEntity victim, ServerPlayer player, float damage) {}

    private record Task(int time, Runnable action) {}

    private record Curse(long until, LivingEntity victim, Holder<Attribute> attribute, Identifier id) {}

    private static final Map<UUID, State> STATES = new HashMap<>();
    private static final List<Echo> ECHOES = new ArrayList<>();
    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Curse> CURSES = new ArrayList<>();
    private static final Map<UUID, Long> BLEEDING = new HashMap<>();
    private static final Map<UUID, Long> GROUNDED = new HashMap<>();
    private static int now;
    /** Damage and healing made by a stone must not wake other stones. */
    private static boolean echoing;
    private static boolean sharing;

    private GemPerks() {}

    static void register() {
        RarePerks.register();
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                echoing || entity.damageCooldownTime > 10 || !RarePerks.misses(source) && !(entity instanceof ServerPlayer player && stopsHit(player, source, amount)));
        ServerLivingEntityEvents.AFTER_DEATH.register(GemPerks::afterDeath);
        ServerTickEvents.END_SERVER_TICK.register(GemPerks::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            STATES.clear();
            ECHOES.clear();
            TASKS.clear();
            RarePerks.clear();
            MeteorPerks.clear();
            CURSES.clear();
            BLEEDING.clear();
            GROUNDED.clear();
            GemMining.forgetGround();
        });
    }

    static State state(Player player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    public static void forget(UUID player) {
        STATES.remove(player);
    }

    static void later(int ticks, Runnable action) {
        TASKS.add(new Task(now + ticks, action));
    }

    static int now() {
        return now;
    }

    // ---- power ----

    /** 0 when the gear has no such stone or the stone works differently in this kind of gear. */
    public static float power(ItemStack stack, Gem gem, GemKind kind) {
        Sockets sockets = stack.get(ModGems.SOCKETS);
        return sockets == null || !kind.matches(stack) ? 0 : sockets.strength(gem);
    }

    public static float armor(LivingEntity entity, Gem gem) {
        float best = 0;
        if (entity instanceof Player) {
            for (EquipmentSlot slot : ARMOR) {
                best = Math.max(best, power(entity.getItemBySlot(slot), gem, GemKind.ARMOR));
            }
        }
        return best;
    }

    private static float weapon(Player player, Gem gem) {
        return power(player.getMainHandItem(), gem, GemKind.WEAPON);
    }

    static float tool(Player player, Gem gem) {
        return power(player.getMainHandItem(), gem, GemKind.TOOL);
    }

    /** 0 at the sea level of the Overworld and above, 1 at its bottom. */
    private static float depth(Entity entity) {
        return Mth.clamp((64 - (float) entity.getY()) / 128, 0, 1);
    }

    // ---- damage ----

    /** The weapon a player strikes or shoots with, or an empty stack when the damage comes from something else. */
    private static ItemStack weaponOf(DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return ItemStack.EMPTY;
        boolean direct = source.getDirectEntity() == player && source.is(DamageTypeTags.IS_PLAYER_ATTACK);
        if (!direct && !(source.getDirectEntity() instanceof Projectile)) return ItemStack.EMPTY;
        ItemStack weapon = source.getWeaponItem();
        return weapon == null ? ItemStack.EMPTY : weapon;
    }

    public static float modifyDamage(LivingEntity victim, DamageSource source, float amount) {
        if (echoing || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        ItemStack weapon = weaponOf(source);
        if (!weapon.isEmpty() && weapon.has(ModGems.SOCKETS) && source.getEntity() != victim) {
            ServerPlayer player = (ServerPlayer) source.getEntity();
            amount = amount * attackBonus(player, weapon, victim) * RarePerks.attackBonus(player, state(player), weapon, victim) + RarePerks.takeOverflow(state(player), weapon);
        }
        amount *= RarePerks.weakened(source);
        if (victim instanceof ServerPlayer player) {
            float carnelian = armor(player, Gem.CARNELIAN);
            if (carnelian > 0 && enemies(player, player.position(), 8).size() >= 3) amount *= 1 - 0.25f * carnelian;
            amount *= 1 - 0.2f * armor(player, Gem.AZURITE) * depth(player);
            amount *= RarePerks.protect(player, state(player), source) * MeteorPerks.protect(player);
        }
        return amount;
    }

    private static float attackBonus(ServerPlayer player, ItemStack weapon, LivingEntity victim) {
        State state = state(player);
        float bonus = MeteorPerks.attackBonus(player, weapon);
        if (now - state.lastHit <= 60) bonus += 0.1f * Math.min(5, state.streak) * power(weapon, Gem.RUBY, GemKind.WEAPON);
        if (state.weaponCharged && now <= state.chargedUntil) bonus *= 1 + 1.5f * power(weapon, Gem.TOPAZ, GemKind.WEAPON);
        boolean criticalAlready = player.fallDistance > 0 && !player.onGround() && !player.isInWater();
        if (now - state.lastHit >= 60 && !criticalAlready) bonus *= 1 + 0.5f * power(weapon, Gem.JADE, GemKind.WEAPON);
        if (player.isSprinting()) bonus *= 1 + 0.5f * power(weapon, Gem.TURQUOISE, GemKind.WEAPON);
        if (victim.getHealth() > player.getHealth()) bonus *= 1 + 0.25f * power(weapon, Gem.CARNELIAN, GemKind.WEAPON);
        bonus *= 1 + 0.3f * depth(player) * power(weapon, Gem.AZURITE, GemKind.WEAPON);
        if (victim.isOnFire()) bonus *= 1 + 0.3f * power(weapon, Gem.PYROPE, GemKind.WEAPON);
        return bonus;
    }

    /** Onyx in a weapon: a part of what the armor held back goes through. */
    public static float pierceArmor(DamageSource source, float before, float after) {
        return echoing ? after : after + (before - after) * 0.5f * power(weaponOf(source), Gem.ONYX, GemKind.WEAPON);
    }

    /** Onyx in armor: 4 hearts is the most that one hit takes. */
    public static float capDamage(LivingEntity victim, DamageSource source, float amount) {
        float onyx = armor(victim, Gem.ONYX);
        if (onyx > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) amount = Math.min(amount, 8 / onyx);
        RarePerks.rememberBlow(amount);
        return amount;
    }

    /** Opal sends a hit back, agate stops it with a layer of stone. */
    private static boolean stopsHit(ServerPlayer player, DamageSource source, float amount) {
        if (echoing || amount <= 0 || player.damageCooldownTime > 10 || player.hasInfiniteMaterials() || player.isBlocking()
                || !(source.getEntity() instanceof LivingEntity attacker) || attacker == player || !attacker.isAlive()) return false;
        if (RarePerks.dodgesArrow(player, source)) return true;
        State state = state(player);
        float opal = armor(player, Gem.OPAL), agate = armor(player, Gem.AGATE);
        if (opal > 0 && now >= state.opalReady) {
            state.opalReady = now + Math.round(400 / opal);
            sound(player, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.4f);
            echo(attacker, player, amount);
        } else if (agate > 0 && now >= state.layerReady) {
            state.layerReady = now + Math.round(600 / agate);
            sound(player, SoundEvents.SHIELD_BREAK.value(), 0.8f);
        } else {
            return false;
        }
        player.damageCooldownTime = 20;
        return true;
    }

    /** @param dealt health the victim really lost */
    public static void afterDamage(ServerLevel level, LivingEntity victim, DamageSource source, float dealt) {
        if (victim instanceof com.libri.savage.InfectedSavage && source.getEntity() instanceof ServerPlayer attacker) state(attacker).savagesAngry = now;
        if (echoing) return;
        if (victim instanceof ServerPlayer player) {
            state(player).lastHurt = now;
            RarePerks.wounded(level, player, state(player), source, dealt);
            if (source.getEntity() instanceof LivingEntity attacker && attacker != player) {
                float amber = armor(player, Gem.AMBER), pyrope = armor(player, Gem.PYROPE);
                if (amber > 0) effect(attacker, MobEffects.SLOWNESS, 60 * amber, 1);
                if (pyrope > 0 && source.getDirectEntity() == attacker) attacker.igniteForSeconds(4 * pyrope);
            }
        }
        ItemStack weapon = weaponOf(source);
        if (weapon.isEmpty() || source.getEntity() == victim) return;
        ServerPlayer player = (ServerPlayer) source.getEntity();
        State state = state(player);
        boolean jadeWasReady = now - state.lastHit >= 60;
        state.streak = now - state.lastHit <= 60 ? state.streak + 1 : 1;
        state.lastHit = now;
        if (weapon.has(ModGems.SOCKETS)) strike(level, player, state, weapon, victim, Math.max(0, dealt), jadeWasReady);
    }

    private static void strike(ServerLevel level, ServerPlayer player, State state, ItemStack weapon, LivingEntity victim, float dealt, boolean jadeWasReady) {
        if (state.weaponCharged && power(weapon, Gem.TOPAZ, GemKind.WEAPON) > 0) {
            state.weaponCharged = false;
            sound(victim, SoundEvents.PLAYER_ATTACK_STRONG, 0.7f);
        }
        if (jadeWasReady && power(weapon, Gem.JADE, GemKind.WEAPON) > 0) player.crit(victim);

        float opal = power(weapon, Gem.OPAL, GemKind.WEAPON);
        if (opal > 0) ECHOES.add(new Echo(now + 20, victim, player, dealt * 0.4f * opal));
        float garnet = power(weapon, Gem.GARNET, GemKind.WEAPON);
        if (garnet > 0 && BLEEDING.getOrDefault(victim.getUUID(), NEVER) < now) {
            BLEEDING.put(victim.getUUID(), now + 60L);
            for (int second = 1; second <= 3; second++) ECHOES.add(new Echo(now + second * 20, victim, player, garnet));
        }
        float amber = power(weapon, Gem.AMBER, GemKind.WEAPON);
        if (amber > 0 && ++state.pinHits % 4 == 0) effect(victim, MobEffects.SLOWNESS, 30 * amber, 9);
        float agate = power(weapon, Gem.AGATE, GemKind.WEAPON);
        if (agate > 0) {
            Identifier id = ModGems.id("gem/agate");
            var armor = victim.getAttribute(Attributes.ARMOR);
            double lost = armor == null || armor.getModifier(id) == null ? 0 : -armor.getModifier(id).amount();
            curse(victim, Attributes.ARMOR, id, -Math.min(6 * agate, lost + agate), AttributeModifier.Operation.ADD_VALUE, 200);
        }
        effect(victim, MobEffects.POISON, 80 * power(weapon, Gem.PERIDOT, GemKind.WEAPON), 0);
        float galena = power(weapon, Gem.GALENA, GemKind.WEAPON);
        if (galena > 0) {
            GROUNDED.put(victim.getUUID(), (long) now + Math.round(100 * galena));
            curse(victim, Attributes.JUMP_STRENGTH, ModGems.id("gem/galena"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, Math.round(100 * galena));
        }
        float rhodonite = power(weapon, Gem.RHODONITE, GemKind.WEAPON);
        if (rhodonite > 0) allies(player).forEach(ally -> effect(ally, MobEffects.STRENGTH, 80 * rhodonite, 0));

        float hematite = power(weapon, Gem.HEMATITE, GemKind.WEAPON);
        if (hematite > 0 && player.fallDistance > 0 && !player.onGround()) {
            for (LivingEntity other : enemies(player, victim.position(), 3 * hematite)) {
                if (other != victim) echo(other, player, dealt * 0.5f);
            }
            level.sendParticles(ParticleTypes.POOF, victim.getX(), victim.getY() + 0.2, victim.getZ(), 20, 1.2, 0.1, 1.2, 0.05);
        }
        float sodalite = power(weapon, Gem.SODALITE, GemKind.WEAPON);
        if (sodalite > 0 && level.isRainingAt(player.blockPosition())) {
            enemies(player, victim.position(), 5).stream().filter(other -> other != victim)
                    .min(Comparator.comparingDouble(other -> other.distanceToSqr(victim)))
                    .ifPresent(other -> {
                        echo(other, player, dealt * 0.5f * sodalite);
                        level.sendParticles(ParticleTypes.SPLASH, other.getX(), other.getY(0.6), other.getZ(), 24, 0.3, 0.4, 0.3, 0.1);
                    });
        }
        RarePerks.strike(level, player, state, weapon, victim, dealt);
        MeteorPerks.strike(level, player, state, weapon, victim, dealt);
        float aquamarine = power(weapon, Gem.AQUAMARINE, GemKind.WEAPON);
        if (aquamarine > 0) wave(level, player, 4 * aquamarine);
    }

    private static void wave(ServerLevel level, ServerPlayer player, float range) {
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        for (LivingEntity other : enemies(player, player.position(), range)) {
            Vec3 way = other.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            if (way.dot(look) < 0.5) continue;
            double hold = 1 - other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            if (hold > 0) push(other, way.scale(0.9 * hold).add(0, 0.3 * hold, 0));
        }
        for (int i = 1; i <= range; i++) {
            level.sendParticles(ParticleTypes.SPLASH, player.getX() + look.x * i, player.getY() + 0.3, player.getZ() + look.z * i, 14, 0.2 + i * 0.2, 0.2, 0.2 + i * 0.2, 0.1);
        }
    }

    private static void afterDeath(LivingEntity victim, DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer player) || victim == player) return;
        if (!echoing) RarePerks.killed(player, victim);
        float ruby = armor(player, Gem.RUBY);
        if (ruby > 0) player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), Math.min(12 * ruby, player.getAbsorptionAmount() + 4 * ruby)));
        if (victim instanceof Mob && player.getRandom().nextFloat() < 0.25f * weapon(player, Gem.CITRINE)) {
            victim.spawnAtLocation((ServerLevel) victim.level(), new ItemStack(Items.GOLD_NUGGET, 1 + player.getRandom().nextInt(3)));
        }
    }

    /** Whether an animal slain with this weapon drops its loot a second time. */
    public static boolean doublesLoot(LivingEntity victim, DamageSource source) {
        return victim instanceof Animal && victim.getRandom().nextFloat() < power(weaponOf(source), Gem.MALACHITE, GemKind.WEAPON);
    }

    /** Hematite in armor: the fall hurts the enemies nearby. False when there is nobody to take it. */
    public static boolean passFall(LivingEntity entity, float damage) {
        float hematite = entity instanceof ServerPlayer ? armor(entity, Gem.HEMATITE) : 0;
        if (hematite == 0 || damage <= 0) return false;
        ServerPlayer player = (ServerPlayer) entity;
        List<LivingEntity> near = enemies(player, player.position(), 4);
        near.forEach(other -> echo(other, player, damage * hematite));
        if (!near.isEmpty()) {
            player.level().sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 0.1, player.getZ(), 30, 1.6, 0.1, 1.6, 0.06);
            sound(player, SoundEvents.PLAYER_BIG_FALL, 0.6f);
        }
        return !near.isEmpty();
    }

    /** Rhodonite in armor: allies get a half of the healing; nacre keeps what was not needed. */
    public static void shareHealing(LivingEntity entity, float healed, float spare) {
        if (entity instanceof ServerPlayer player && entity.isAlive()) RarePerks.keepHealing(player, spare);
        float rhodonite = healed > 0 && !sharing && entity instanceof ServerPlayer ? armor(entity, Gem.RHODONITE) : 0;
        if (rhodonite == 0) return;
        sharing = true;
        try {
            allies((ServerPlayer) entity).forEach(ally -> ally.heal(healed * 0.5f * rhodonite));
        } finally {
            sharing = false;
        }
    }

    public static boolean cannotTeleport(Entity entity) {
        return GROUNDED.getOrDefault(entity.getUUID(), NEVER) >= now && !entity.level().isClientSide();
    }

    // ---- helpers ----

    /** Damage of a stone itself: it ignores armor, because the hit behind it has already met it. */
    static void echo(LivingEntity victim, ServerPlayer player, float damage) {
        if (damage <= 0 || !victim.isAlive() || victim.level() != player.level()) return;
        boolean before = echoing;
        echoing = true;
        try {
            Vec3 movement = victim.getDeltaMovement();
            victim.damageCooldownTime = 0;
            victim.hurtServer(player.level(), player.damageSources().indirectMagic(player, player), damage);
            victim.setDeltaMovement(movement);
        } finally {
            echoing = before;
        }
    }

    private static void curse(LivingEntity victim, Holder<Attribute> attribute, Identifier id, double amount, AttributeModifier.Operation operation, int ticks) {
        var instance = victim.getAttribute(attribute);
        if (instance == null) return;
        instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        CURSES.removeIf(curse -> curse.victim() == victim && curse.id().equals(id));
        CURSES.add(new Curse(now + ticks, victim, attribute, id));
    }

    static void effect(LivingEntity entity, Holder<MobEffect> effect, float ticks, int amplifier) {
        if (ticks >= 1 && entity.isAlive()) entity.addEffect(new MobEffectInstance(effect, Math.round(ticks), amplifier));
    }

    static void push(LivingEntity entity, Vec3 speed) {
        entity.setDeltaMovement(speed);
        entity.needsSync = true;
        if (entity instanceof ServerPlayer player) {
            // At once: until the end of the tick the server would already slow the player down.
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        } else {
            entity.syncVelocity = true;
        }
    }

    static List<LivingEntity> enemies(ServerPlayer player, Vec3 center, double range) {
        return player.level().getEntitiesOfClass(LivingEntity.class, net.minecraft.world.phys.AABB.ofSize(center, range * 2, range * 2, range * 2),
                other -> other != player && other.isAlive() && other.position().distanceTo(center) <= range
                        && (other instanceof Enemy || other instanceof Mob mob && mob.getTarget() == player));
    }

    /** Other players and the player's own animals. */
    private static List<LivingEntity> allies(ServerPlayer player) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(ALLY_RANGE), other -> other != player && other.isAlive()
                && (other instanceof Player ally && !ally.isSpectator() || other instanceof TamableAnimal pet && pet.isOwnedBy(player)));
    }

    static void sound(Entity entity, SoundEvent sound, float pitch) {
        entity.level().playSound(null, entity.blockPosition(), sound, SoundSource.PLAYERS, 0.8f, pitch);
    }

    // ---- time ----

    /** Darkened or frightened creatures do not choose some targets. */
    public static boolean cannotTarget(Mob mob, LivingEntity target) {
        return !mob.level().isClientSide() && (RarePerks.cannotTarget(mob, target) || MeteorPerks.cannotTarget(mob, target));
    }

    public static boolean keepsTarget(Mob mob) {
        return !mob.level().isClientSide() && MeteorPerks.isMad(mob);
    }

    private static void tick(MinecraftServer server) {
        now++;
        RarePerks.tickWorld();
        MeteorPerks.tickWorld();
        if (!TASKS.isEmpty()) {
            List<Task> due = TASKS.stream().filter(task -> task.time() <= now).toList();
            TASKS.removeAll(due);
            due.forEach(task -> task.action().run());
        }
        if (!ECHOES.isEmpty()) {
            List<Echo> due = ECHOES.stream().filter(echo -> echo.time() <= now).toList();
            ECHOES.removeAll(due);
            due.forEach(echo -> echo(echo.victim(), echo.player(), echo.damage()));
        }
        CURSES.removeIf(curse -> {
            if (curse.until() > now && curse.victim().isAlive()) return false;
            var instance = curse.victim().getAttribute(curse.attribute());
            if (instance != null) instance.removeModifier(curse.id());
            return true;
        });
        if (now % 200 == 0) {
            BLEEDING.values().removeIf(until -> until < now);
            GROUNDED.values().removeIf(until -> until < now);
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isAlive() && !player.isSpectator()) tick(player);
        }
    }

    public static void tick(ServerPlayer player) {
        State state = state(player);
        ServerLevel level = player.level();
        if (player.position().distanceToSqr(state.place) > 0.0004) {
            state.place = player.position();
            state.stillSince = now;
        }
        if (now % 10 == 0) {
            state.enemyNear = tool(player, Gem.CARNELIAN) > 0 && !enemies(player, player.position(), 10).isEmpty();
        }
        charge(player, state);
        RarePerks.tick(player, state);
        MeteorPerks.tick(player);
        GemActives.tick(player, state);

        bonus(player, Attributes.ENTITY_INTERACTION_RANGE, "tourmaline", 1.5 * weapon(player, Gem.TOURMALINE), false);
        bonus(player, Attributes.BLOCK_INTERACTION_RANGE, "tourmaline", 3 * tool(player, Gem.TOURMALINE), false);
        int mined = now - state.lastMined <= 60 ? Math.min(10, state.mined) : 0;
        bonus(player, Attributes.BLOCK_BREAK_SPEED, "ruby", 0.1 * mined * tool(player, Gem.RUBY), true);
        bonus(player, Attributes.BLOCK_BREAK_SPEED, "carnelian", state.enemyNear ? 0.4 * tool(player, Gem.CARNELIAN) : 0, true);
        bonus(player, Attributes.BLOCK_BREAK_SPEED, "azurite", Math.round(depth(player) * 12) * 0.05 * tool(player, Gem.AZURITE), true);
        bonus(player, Attributes.BLOCK_BREAK_SPEED, "pyrope", level.dimension() == Level.NETHER ? 0.5 * tool(player, Gem.PYROPE) : 0, true);

        float jade = armor(player, Gem.JADE);
        boolean firm = jade > 0 && now - state.stillSince >= 10 / jade;
        bonus(player, Attributes.KNOCKBACK_RESISTANCE, "jade", firm ? 1 : 0, false);
        bonus(player, Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, "calm", firm || armor(player, Gem.GALENA) > 0 ? 1 : 0, false);
        bonus(player, Attributes.MAX_ABSORPTION, "ruby", 12 * armor(player, Gem.RUBY), false);
        float turquoise = armor(player, Gem.TURQUOISE);
        if (turquoise == 0 || player.onGround()) { // a jump keeps the speed of the path it began on
            bonus(player, Attributes.MOVEMENT_SPEED, "turquoise", turquoise > 0 && player.getBlockStateOn().is(PATHS) ? 0.2 * turquoise : 0, true);
        }

        float garnet = armor(player, Gem.GARNET);
        if (garnet > 0 && now - state.lastHurt >= 100 && now % Math.round(10 / garnet) == 0) heal(player);
        float sodalite = armor(player, Gem.SODALITE);
        if (sodalite > 0 && now % Math.round(40 / sodalite) == 0 && level.isRainingAt(player.blockPosition())) heal(player);
        float malachite = armor(player, Gem.MALACHITE);
        if (malachite > 0 && now % 20 == 0) growCrops(level, player, Math.round(12 * malachite));
        float rhodonite = tool(player, Gem.RHODONITE);
        if (rhodonite > 0 && now % 20 == 0) {
            for (LivingEntity ally : allies(player)) {
                if (ally instanceof Player) effect(ally, MobEffects.HASTE, 50, rhodonite > 1 ? 1 : 0);
            }
        }
        if (now % 5 == 0 && player.isShiftKeyDown() && tool(player, Gem.TURQUOISE) > 0) showHome(player);
    }

    private static void heal(ServerPlayer player) {
        if (player.getHealth() < player.getMaxHealth()) player.heal(1);
    }

    /** Topaz: two seconds of sneaking charge the weapon, the jump and the tool at once. */
    private static void charge(ServerPlayer player, State state) {
        float jump = armor(player, Gem.TOPAZ);
        boolean weapon = weapon(player, Gem.TOPAZ) > 0, tool = tool(player, Gem.TOPAZ) > 0;
        state.sneaking = player.isShiftKeyDown() && player.onGround() && (jump > 0 || weapon || tool) ? state.sneaking + 1 : 0;
        if (state.sneaking >= CHARGE_TIME) {
            state.chargedUntil = now + CHARGE_LASTS;
            if (state.sneaking == CHARGE_TIME) {
                state.weaponCharged = weapon;
                state.toolCharged = tool;
                state.jumpCharged = jump > 0;
                sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f);
                player.level().sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 0.8, player.getZ(), 24, 0.4, 0.6, 0.4, 0.1);
            }
        }
        if (now > state.chargedUntil) state.weaponCharged = state.toolCharged = state.jumpCharged = false;
        if (state.leaping && player.onGround()) state.leaping = false;
        if (state.jumpCharged && !player.onGround() && player.getY() > state.place.y - 0.01 && player.getKnownMovement().y > 0.3) {
            state.jumpCharged = false;
            state.leaping = true;
        }
        bonus(player, Attributes.JUMP_STRENGTH, "topaz", state.jumpCharged && jump > 0 ? 0.13 + 0.4 * jump : 0, false);
        bonus(player, Attributes.SAFE_FALL_DISTANCE, "topaz", state.jumpCharged || state.leaping ? 5 * jump : 0, false);
    }

    /** Morion in armor: food that no longer fits is kept and eaten later. */
    public static void storeFood(ServerPlayer player, int spare) {
        float morion = armor(player, Gem.MORION);
        if (morion > 0 && spare > 0) state(player).food = Math.min(Math.round(20 * morion), state(player).food + spare);
    }

    public static int takeFood(ServerPlayer player) {
        if (armor(player, Gem.MORION) == 0 || state(player).food <= 0) return 0;
        state(player).food--;
        return 1;
    }

    /** Labradorite in a tool: no monsters appear around a player who mines. */
    public static boolean isQuiet(ServerLevel level, BlockPos pos) {
        for (ServerPlayer player : level.players()) {
            float labradorite = tool(player, Gem.LABRADORITE);
            if (labradorite > 0 && now - state(player).lastMined <= 600 && player.blockPosition().closerThan(pos, 48 * labradorite)) return true;
        }
        return false;
    }

    /** Serpentine in armor: a sneaking player lies down before a gap one block high. */
    public static boolean crawls(Player player) {
        if (!player.isShiftKeyDown() || !player.onGround() || player.getAbilities().flying || armor(player, Gem.SERPENTINE) == 0) return false;
        Vec3 ahead = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(0.7));
        BlockPos feet = BlockPos.containing(ahead.x, player.getY() + 0.1, ahead.z);
        Level level = player.level();
        return level.getBlockState(feet).getCollisionShape(level, feet).isEmpty() && !level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
    }

    /** Keeps a modifier that exists only while its stone works; it is never saved with the player. */
    static void bonus(ServerPlayer player, Holder<Attribute> attribute, String name, double amount, boolean multiply) {
        var instance = player.getAttribute(attribute);
        if (instance == null) return;
        Identifier id = ModGems.id("gem/" + name);
        AttributeModifier current = instance.getModifier(id);
        if (amount == 0) {
            if (current != null) instance.removeModifier(id);
        } else if (current == null || Math.abs(current.amount() - amount) > 1e-4) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount,
                    multiply ? AttributeModifier.Operation.ADD_MULTIPLIED_BASE : AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void growCrops(ServerLevel level, ServerPlayer player, int tries) {
        for (int i = 0; i < tries; i++) {
            BlockPos pos = player.blockPosition().offset(level.getRandom().nextInt(11) - 5, level.getRandom().nextInt(3) - 1, level.getRandom().nextInt(11) - 5);
            var state = level.getBlockState(pos);
            if (state.is(BlockTags.CROPS)) state.randomTick(level, pos, level.getRandom());
        }
    }

    private static void showHome(ServerPlayer player) {
        var config = player.getRespawnConfig();
        var home = config != null ? config.respawnData() : player.level().getRespawnData();
        ResourceKey<Level> world = home.dimension();
        if (world != player.level().dimension()) {
            player.sendOverlayMessage(Component.translatable("message.libri.home.far"));
            return;
        }
        double dx = home.pos().getX() + 0.5 - player.getX(), dz = home.pos().getZ() + 0.5 - player.getZ();
        player.sendOverlayMessage(Component.translatable("message.libri.home", arrow(player, home.pos()), Math.round(Math.sqrt(dx * dx + dz * dz))));
    }

    /** Where to turn to look at a place. */
    static String arrow(ServerPlayer player, BlockPos place) {
        double dx = place.getX() + 0.5 - player.getX(), dz = place.getZ() + 0.5 - player.getZ();
        float turn = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - player.getYRot());
        return String.valueOf("↑↗→↘↓↙←↖".charAt(Math.floorMod(Math.round(turn / 45), 8)));
    }

    /** Tourmaline in armor: a quick step aside, asked for by the client. */
    public static void dash(ServerPlayer player, boolean right) {
        float tourmaline = armor(player, Gem.TOURMALINE);
        State state = state(player);
        if (tourmaline == 0 || now < state.dashReady || !player.isAlive() || player.isPassenger() || player.isSpectator()) return;
        state.dashReady = now + Math.round(30 / tourmaline);
        push(player, Vec3.directionFromRotation(0, player.getYRot() + (right ? 90 : -90)).scale(0.85).add(0, 0.22, 0));
        sound(player, SoundEvents.BREEZE_JUMP, 1.6f);
        player.level().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.2, player.getZ(), 10, 0.2, 0.1, 0.2, 0.03);
    }
}
