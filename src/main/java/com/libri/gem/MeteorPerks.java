package com.libri.gem;

import com.libri.meteorite.Meteorites;
import com.libri.meteorite.ModMeteorite;
import com.libri.savage.InfectedSavage;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The stones of the meteorites: alexandrite lives by day and night, tektite by the fall, moissanite by the infection. */
final class MeteorPerks {
    private static final int FALL_TIME = 12;
    /** Savages that were struck fight back for this long, even against moissanite. */
    private static final int ANGER = 600;

    private record Madness(Mob mob, long until, LivingEntity victim) {}

    private static final Map<UUID, Madness> MAD = new HashMap<>();

    private MeteorPerks() {}

    static void clear() {
        MAD.clear();
    }

    static boolean isDay(Level level) {
        return !level.isDarkOutside();
    }

    static float attackBonus(ServerPlayer player, ItemStack weapon) {
        return isDay(player.level()) ? 1 + 0.3f * GemPerks.power(weapon, Gem.ALEXANDRITE, GemKind.WEAPON) : 1;
    }

    static float protect(ServerPlayer player) {
        return isDay(player.level()) ? 1 : 1 - 0.25f * GemPerks.armor(player, Gem.ALEXANDRITE);
    }

    static void strike(ServerLevel level, ServerPlayer player, GemPerks.State state, ItemStack weapon, LivingEntity victim, float dealt) {
        float alexandrite = GemPerks.power(weapon, Gem.ALEXANDRITE, GemKind.WEAPON);
        if (alexandrite > 0 && !isDay(level)) player.heal(dealt * 0.15f * alexandrite);

        float tektite = GemPerks.power(weapon, Gem.TEKTITE, GemKind.WEAPON);
        if (tektite > 0 && ++state.starHits >= Math.round(20 / tektite)) {
            state.starHits = 0;
            dropStar(level, player, victim.position(), tektite);
        }

        float moissanite = GemPerks.power(weapon, Gem.MOISSANITE, GemKind.WEAPON);
        if (moissanite > 0 && victim instanceof Mob mob && mob.isAlive() && mob.getMaxHealth() < 150 && mob.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
            for (LivingEntity other : GemPerks.enemies(player, victim.position(), 12)) {
                if (other == victim || !state.ready("madness", Math.round(160 / moissanite))) continue;
                MAD.put(mob.getUUID(), new Madness(mob, GemPerks.now() + Math.round(100 * moissanite), other));
                mob.setTarget(other);
                level.sendParticles(ParticleTypes.WITCH, mob.getX(), mob.getY(0.8), mob.getZ(), 16, 0.3, 0.4, 0.3, 0);
                break;
            }
        }
    }

    /** A small meteorite that hurts enemies only and leaves no crater. */
    private static void dropStar(ServerLevel level, ServerPlayer player, Vec3 place, float power) {
        var image = RarePerks.image(level, new ItemStack(ModMeteorite.METEORITE_ITEM), place.add(-4, 14, 0), FALL_TIME + 20);
        for (int i = 1; i <= FALL_TIME; i++) {
            double part = (double) i / FALL_TIME;
            GemPerks.later(i, () -> {
                Vec3 now = place.add(-4 * (1 - part), 14 * (1 - part) + 0.5, 0);
                if (image != null) image.snapTo(now.x, now.y, now.z, image.getYRot() + 20, image.getXRot() + 30);
                level.sendParticles(ParticleTypes.FLAME, now.x, now.y, now.z, 6, 0.15, 0.15, 0.15, 0.01);
            });
        }
        GemPerks.later(FALL_TIME + 1, () -> {
            if (image != null) image.discard();
            level.sendParticles(ParticleTypes.EXPLOSION, place.x, place.y + 0.5, place.z, 3, 0.8, 0.3, 0.8, 0);
            level.playSound(null, place.x, place.y, place.z, SoundEvents.GENERIC_EXPLODE.value(), player.getSoundSource(), 0.8f, 1.4f);
            for (LivingEntity enemy : GemPerks.enemies(player, place, 3 * power)) GemPerks.echo(enemy, player, 10 * power);
        });
    }

    static boolean isMad(Mob mob) {
        Madness madness = MAD.get(mob.getUUID());
        return madness != null && madness.until >= GemPerks.now() && madness.victim.isAlive();
    }

    /** A maddened creature fights only its victim; savages do not begin a fight with the wearer of moissanite. */
    static boolean cannotTarget(Mob mob, LivingEntity target) {
        if (isMad(mob)) return target != MAD.get(mob.getUUID()).victim;
        return mob instanceof InfectedSavage && target instanceof ServerPlayer player && GemPerks.armor(player, Gem.MOISSANITE) > 0
                && GemPerks.now() - GemPerks.state(player).savagesAngry > ANGER;
    }

    static void tickWorld() {
        MAD.values().removeIf(madness -> {
            if (madness.until >= GemPerks.now() && madness.victim.isAlive() && madness.mob.isAlive()) return false;
            if (madness.mob.getTarget() == madness.victim) madness.mob.setTarget(null);
            return true;
        });
    }

    static void tick(ServerPlayer player) {
        boolean day = isDay(player.level());
        GemPerks.bonus(player, Attributes.MOVEMENT_SPEED, "alexandrite", day ? 0.2 * GemPerks.armor(player, Gem.ALEXANDRITE) : 0, true);
        GemPerks.bonus(player, Attributes.BLOCK_BREAK_SPEED, "alexandrite", day ? 0.5 * GemPerks.tool(player, Gem.ALEXANDRITE) : 0, true);
        float tektite = GemPerks.armor(player, Gem.TEKTITE);
        GemPerks.bonus(player, Attributes.JUMP_STRENGTH, "tektite", 0.25 * tektite, true);
        GemPerks.bonus(player, Attributes.GRAVITY, "tektite", -0.3 * tektite, true);
        GemPerks.bonus(player, Attributes.SAFE_FALL_DISTANCE, "tektite", 6 * tektite, false);
        float moissanite = GemPerks.tool(player, Gem.MOISSANITE);
        if (moissanite > 0 && player.isShiftKeyDown() && GemPerks.now() % 10 == 0) sense(player, Math.round(1000 * moissanite));
    }

    private static void sense(ServerPlayer player, int range) {
        Meteorites.Found found = Meteorites.nearest(player.level(), player.blockPosition(), range);
        player.sendOverlayMessage(found == null ? Component.translatable("message.libri.meteorite.far")
                : Component.translatable("message.libri.meteorite", GemPerks.arrow(player, found.pos()), Math.round(found.distance(player.blockPosition()))));
    }
}
