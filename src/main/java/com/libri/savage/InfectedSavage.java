package com.libri.savage;

import com.libri.gem.GemPerks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

/**
 * A being changed by the meteorite. Savages live in groups, but every one decides for itself: they notice a victim,
 * roar and strike at different moments.
 */
public class InfectedSavage extends Monster {
    public static final int DEATH_TICKS = 44;
    public static final int ROAR_TICKS = 48;
    private static final int ROAR_SOUND_TICK = 12;
    private static final int FALL_SOUND_TICK = 27;
    private static final byte ATTACK_EVENT = 100;
    private static final byte ROAR_EVENT = 101;
    private static final int NEVER = -10000;

    public final SavageKind kind;

    // Start of the current action in this entity's own ticks; used by the server for hits and by the client for animations.
    private int attackStart = NEVER;
    private int roarStart = NEVER;
    private int hurtStart = NEVER;

    private int nextAttack;
    private int nextRoar;
    private int noticeAt;

    public InfectedSavage(EntityType<? extends InfectedSavage> type, Level level, SavageKind kind) {
        super(type, level);
        this.kind = kind;
        this.xpReward = kind.experience;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StandAndRoarGoal());
        goalSelector.addGoal(2, new StrikeGoal());
        goalSelector.addGoal(4, new StayWithGroupGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, InfectedSavage.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, false));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    public boolean isAttacking() {
        return tickCount - attackStart < kind.attackTicks;
    }

    public boolean isRoaring() {
        return tickCount - roarStart < ROAR_TICKS;
    }

    /** Ticks since the last attack, roar and wound began; large numbers when there was none. */
    public int attackAge() {
        return tickCount - attackStart;
    }

    public int roarAge() {
        return tickCount - roarStart;
    }

    public int hurtAge() {
        return tickCount - hurtStart;
    }

    @Override
    public void setTarget(LivingEntity target) {
        if (target != null && GemPerks.cannotTarget(this, target)) return;
        if (target != null && getTarget() == null && !level().isClientSide()) {
            noticeAt = tickCount + random.nextInt(16);
            if (tickCount >= nextRoar && random.nextInt(3) == 0) {
                roarStart = tickCount + 1;
                nextRoar = tickCount + 400 + random.nextInt(400);
                level().broadcastEntityEvent(this, ROAR_EVENT);
            }
        }
        super.setTarget(target);
    }

    private void startAttack() {
        attackStart = tickCount;
        nextAttack = tickCount + kind.attackTicks + 6 + random.nextInt(24);
        level().broadcastEntityEvent(this, ATTACK_EVENT);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (isRoaring() && roarAge() == ROAR_SOUND_TICK) {
            playSound(voice().roar(), 1.6f, getVoicePitch());
        }
        if (isAttacking()) {
            for (SavageKind.Cue cue : kind.cues) {
                if (cue.tick() == attackAge()) {
                    if (cue.sound() == SavageKind.Sound.ATTACK) {
                        playSound(voice().attack(), 1.0f, getVoicePitch());
                    } else {
                        playSound(ModSavages.sound(cue.sound()), 1.0f, weaponPitch());
                    }
                }
            }
            if (kind.hits.contains(attackAge())) {
                strike(level);
            }
        }
    }

    /** The blow lands only if the victim is still close and in front, so it can be dodged. */
    private void strike(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;
        double reach = getBbWidth() / 2 + target.getBbWidth() / 2 + (kind == SavageKind.SMALL ? 1.3 : 1.9);
        Vec3 toTarget = target.position().subtract(position());
        if (toTarget.horizontalDistanceSqr() > reach * reach || Math.abs(toTarget.y) > getBbHeight() + 0.5) return;
        if (toTarget.horizontalDistanceSqr() > 0.3 && facing(toTarget) < 0.2) return;
        if (doHurtTarget(level, target)) {
            target.knockback(kind.knockback * 0.4, -toTarget.x, -toTarget.z, damageSources().mobAttack(this), 0);
        }
    }

    /** Cosine of the angle between the body and a direction. */
    private double facing(Vec3 direction) {
        Vec3 flat = new Vec3(direction.x, 0, direction.z).normalize();
        return Vec3.directionFromRotation(0, yBodyRot).dot(flat);
    }

    /** The shield takes most of every blow from the front. */
    public boolean blocksWithShield(DamageSource source) {
        Vec3 from = source.getSourcePosition();
        return kind == SavageKind.SHIELD && from != null && isAlive() && !source.is(DamageTypeTags.BYPASSES_SHIELD)
                && facing(from.subtract(position())) > 0.4;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean blocked = blocksWithShield(source);
        boolean hurt = super.hurtServer(level, source, blocked ? amount * 0.4f : amount);
        if (hurt && blocked) {
            level.playSound(null, blockPosition(), SoundEvents.SHIELD_BLOCK.value(), getSoundSource(), 0.7f, 0.8f + random.nextFloat() * 0.2f);
        }
        return hurt;
    }

    @Override
    public void handleEntityEvent(byte event) {
        switch (event) {
            case ATTACK_EVENT -> attackStart = tickCount;
            case ROAR_EVENT -> roarStart = tickCount;
            default -> super.handleEntityEvent(event);
        }
    }

    @Override
    public void handleDamageEvent(DamageSource source) {
        super.handleDamageEvent(source);
        hurtStart = tickCount;
    }

    /** The body falls slowly, so it stays longer than the usual second. */
    @Override
    protected void tickDeath() {
        deathTime++;
        if (deathTime == FALL_SOUND_TICK && !level().isClientSide()) {
            playSound(ModSavages.FALL, 1.0f, weaponPitch());
        }
        if (deathTime >= DEATH_TICKS && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(Entity.RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isRoaring() || isAttacking() ? null : voice().idle();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return voice().hurt();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return voice().death();
    }

    @Override
    public float getVoicePitch() {
        return 0.94f + random.nextFloat() * 0.12f;
    }

    /** Every kind has its own recordings of the voice, but shares the sounds of weapons and of the falling body. */
    private float weaponPitch() {
        return kind.pitch * getVoicePitch();
    }

    private ModSavages.Voice voice() {
        return ModSavages.VOICES.get(kind);
    }

    /** Keeps the savage in place while it roars. */
    private class StandAndRoarGoal extends Goal {
        StandAndRoarGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isRoaring();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (getTarget() != null) {
                getLookControl().setLookAt(getTarget(), 30, 30);
            }
        }
    }

    private class StrikeGoal extends MeleeAttackGoal {
        StrikeGoal() {
            super(InfectedSavage.this, 1.0, true);
        }

        @Override
        public boolean canUse() {
            return tickCount >= noticeAt && super.canUse();
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target) {
            if (tickCount >= nextAttack && canPerformAttack(target)) {
                startAttack();
            }
        }
    }

    /** Without a victim the group stays together, but nobody stands shoulder to shoulder. */
    private class StayWithGroupGoal extends Goal {
        private Vec3 centre;

        StayWithGroupGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || random.nextInt(reducedTickDelay(60)) != 0) return false;
            List<InfectedSavage> fellows = level().getEntitiesOfClass(InfectedSavage.class, getBoundingBox().inflate(28, 8, 28), other -> other != InfectedSavage.this && other.isAlive());
            if (fellows.isEmpty()) return false;
            Vec3 sum = Vec3.ZERO;
            for (InfectedSavage fellow : fellows) sum = sum.add(fellow.position());
            centre = sum.scale(1.0 / fellows.size());
            return centre.distanceToSqr(position()) > 64;
        }

        @Override
        public void start() {
            getNavigation().moveTo(centre.x + random.nextInt(7) - 3, centre.y, centre.z + random.nextInt(7) - 3, 0.9);
        }

        @Override
        public boolean canContinueToUse() {
            return getTarget() == null && !getNavigation().isDone();
        }
    }
}
