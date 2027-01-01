package com.libri.gem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Powers that wait for the gemstone key: alone it wakes the gear in the hand, with Shift the armor. */
public final class GemActives {
    public record Place(ResourceKey<Level> level, Vec3 pos) {}

    private static final int CIRCLE_TIME = 400;

    private GemActives() {}

    public static void use(ServerPlayer player, boolean armor) {
        if (!player.isAlive() || player.isSpectator()) return;
        GemPerks.State state = GemPerks.state(player);
        if (armor) {
            useArmor(player, state);
        } else {
            useWeapon(player, state);
            useTool(player, state);
        }
    }

    private static void useWeapon(ServerPlayer player, GemPerks.State state) {
        ItemStack weapon = player.getMainHandItem();
        float ametrine = weapon(weapon, Gem.AMETRINE), cinnabar = weapon(weapon, Gem.CINNABAR), dioptase = weapon(weapon, Gem.DIOPTASE);
        float iolite = weapon(weapon, Gem.IOLITE), benitoite = weapon(weapon, Gem.BENITOITE), quartz = weapon(weapon, Gem.VOID_QUARTZ);
        if (ametrine > 0) {
            state.ametrineWeapon = !state.ametrineWeapon;
            tell(player, state.ametrineWeapon ? "ametrine.speed" : "ametrine.damage");
        }
        if (cinnabar > 0 && player.getHealth() > 6 && cooled(player, state, "blood", 400)) {
            player.setHealth(player.getHealth() - 6);
            state.bloodUntil = GemPerks.now() + Math.round(200 * cinnabar);
            GemPerks.sound(player, SoundEvents.WARDEN_HEARTBEAT, 1);
            player.level().sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY(0.6), player.getZ(), 8, 0.3, 0.3, 0.3, 0.1);
        }
        if (dioptase > 0) drawCircle(player, state, dioptase);
        if (iolite > 0 && cooled(player, state, "throw", Math.round(60 / iolite))) RarePerks.throwWeapon(player, weapon, iolite);
        if (benitoite > 0 && target(player) instanceof LivingEntity target && cooled(player, state, "swap", Math.round(100 / benitoite))) swap(player, target);
        if (quartz > 0 && target(player) instanceof LivingEntity target && cooled(player, state, "pull", Math.round(60 / quartz))) {
            Vec3 way = player.position().subtract(target.position());
            double hold = 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            GemPerks.push(target, way.scale(0.2 * hold).add(0, 0.25 * hold, 0));
            GemPerks.sound(target, SoundEvents.ENDER_EYE_LAUNCH, 0.7f);
        }
    }

    private static void useArmor(ServerPlayer player, GemPerks.State state) {
        ServerLevel level = player.level();
        float fluorite = GemPerks.armor(player, Gem.FLUORITE), iolite = GemPerks.armor(player, Gem.IOLITE), dioptase = GemPerks.armor(player, Gem.DIOPTASE);
        if (GemPerks.armor(player, Gem.AMETRINE) > 0) {
            state.ametrineArmor = !state.ametrineArmor;
            tell(player, state.ametrineArmor ? "ametrine.run" : "ametrine.defence");
        }
        if (fluorite > 0 && !state.path.isEmpty() && state.path.getFirst().level() == level.dimension() && cooled(player, state, "back", Math.round(600 / fluorite))) {
            Vec3 past = state.path.getFirst().pos();
            state.path.clear();
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY(0.5), player.getZ(), 30, 0.3, 0.6, 0.3, 0.05);
            player.teleportTo(past.x, past.y, past.z);
            player.resetFallDistance();
            GemPerks.sound(player, SoundEvents.PLAYER_TELEPORT, 1.4f);
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (iolite > 0 && LivingEntity.canGlideUsing(chest, EquipmentSlot.CHEST) && !player.isFallFlying() && cooled(player, state, "fly", Math.round(100 / iolite))) {
            GemPerks.push(player, player.getLookAngle().multiply(0.5, 0, 0.5).add(0, 1.3, 0));
            GemPerks.later(8, () -> {
                if (player.isAlive() && !player.onGround()) player.startFallFlying();
            });
            GemPerks.sound(player, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.8f);
        }
        if (dioptase > 0) drawCircle(player, state, dioptase);
    }

    private static void useTool(ServerPlayer player, GemPerks.State state) {
        ServerLevel level = player.level();
        float benitoite = GemPerks.tool(player, Gem.BENITOITE), iolite = GemPerks.tool(player, Gem.IOLITE), vulcanite = GemPerks.tool(player, Gem.VULCANITE);
        if (GemPerks.tool(player, Gem.AMETRINE) > 0) {
            state.ametrineTool = !state.ametrineTool;
            tell(player, state.ametrineTool ? "ametrine.silk" : "ametrine.fortune");
        }
        if (GemPerks.tool(player, Gem.FLUORITE) > 0) GemMining.putBack(player, state);
        if (GemPerks.tool(player, Gem.DIOPTASE) > 0) markCorner(player, state);
        if (GemPerks.tool(player, Gem.CINNABAR) > 0) {
            state.bloodMining = !state.bloodMining;
            tell(player, state.bloodMining ? "cinnabar.on" : "cinnabar.off");
        }
        if (vulcanite > 0 && !state.blastArmed && cooled(player, state, "blast", Math.round(200 / vulcanite))) {
            state.blastArmed = true;
            tell(player, "vulcanite");
            GemPerks.sound(player, SoundEvents.TNT_PRIMED, 1.3f);
        }
        if (benitoite > 0 && look(player, player.blockInteractionRange()) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos behind = hit.getBlockPos().relative(hit.getDirection().getOpposite());
            if (GemMining.canBreak(level, player, behind, 5) && cooled(player, state, "reach", Math.round(20 / benitoite))) {
                com.libri.event.ModEventHandlers.breakMore(player, java.util.List.of(behind));
                GemPerks.sound(player, SoundEvents.PLAYER_TELEPORT, 1.8f);
            }
        }
        if (iolite > 0) {
            if (state.mark == null || state.mark.level() != level.dimension()) {
                state.mark = new Place(level.dimension(), player.position());
                tell(player, "iolite");
                GemPerks.sound(player, SoundEvents.LODESTONE_PLACE, 1.2f);
            } else if (cooled(player, state, "return", Math.round(600 / iolite))) {
                Vec3 mark = state.mark.pos();
                state.mark = null;
                player.teleportTo(mark.x, mark.y, mark.z);
                player.resetFallDistance();
                GemPerks.sound(player, SoundEvents.PLAYER_TELEPORT, 1);
            }
        }
    }

    private static float weapon(ItemStack weapon, Gem gem) {
        return GemPerks.power(weapon, gem, GemKind.WEAPON);
    }

    private static HitResult look(ServerPlayer player, double range) {
        return player.pick(range, 1, false);
    }

    private static Entity target(ServerPlayer player) {
        // The Wither and the dragon do not obey stones.
        return RarePerks.look(player, 24) instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living && living.getMaxHealth() < 150 ? living : null;
    }

    private static boolean cooled(ServerPlayer player, GemPerks.State state, String power, int ticks) {
        if (state.ready(power, ticks)) return true;
        player.sendOverlayMessage(Component.translatable("message.libri.gem.wait", (state.waits(power) + 19) / 20));
        return false;
    }

    private static void tell(ServerPlayer player, String message) {
        player.sendOverlayMessage(Component.translatable("message.libri.gem." + message));
    }

    private static void swap(ServerPlayer player, LivingEntity target) {
        Vec3 mine = player.position(), other = target.position();
        target.stopRiding();
        player.stopRiding();
        target.teleportTo(mine.x, mine.y, mine.z);
        player.teleportTo(other.x, other.y, other.z);
        player.resetFallDistance();
        for (Vec3 place : new Vec3[]{mine, other}) player.level().sendParticles(ParticleTypes.PORTAL, place.x, place.y + 1, place.z, 24, 0.3, 0.6, 0.3, 0.3);
        GemPerks.sound(player, SoundEvents.PLAYER_TELEPORT, 1);
    }

    // ---- dioptase ----

    private static void drawCircle(ServerPlayer player, GemPerks.State state, float power) {
        if (!cooled(player, state, "circle", 800)) return;
        state.circle = new Place(player.level().dimension(), player.position());
        state.circleRange = 6 * power;
        state.circleUntil = GemPerks.now() + CIRCLE_TIME;
        GemPerks.sound(player, SoundEvents.BEACON_ACTIVATE, 1.5f);
    }

    static boolean inCircle(ServerPlayer owner, Entity entity) {
        GemPerks.State state = GemPerks.state(owner);
        return state.circle != null && GemPerks.now() <= state.circleUntil && state.circle.level() == entity.level().dimension()
                && state.circle.pos().distanceTo(entity.position()) <= state.circleRange;
    }

    private static void markCorner(ServerPlayer player, GemPerks.State state) {
        if (state.cornerB != null) {
            state.cornerA = state.cornerB = null;
            tell(player, "dioptase.clear");
        } else if (look(player, 32) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            state.cornerLevel = player.level().dimension();
            if (state.cornerA == null) {
                state.cornerA = hit.getBlockPos().immutable();
                tell(player, "dioptase.first");
            } else {
                state.cornerB = hit.getBlockPos().immutable();
                tell(player, "dioptase.second");
            }
            GemPerks.sound(player, SoundEvents.AMETHYST_BLOCK_PLACE, 1.4f);
        }
    }

    /** With an area marked, dioptase in the tool protects everything outside of it. */
    static boolean isProtected(ServerPlayer player, BlockPos pos) {
        GemPerks.State state = GemPerks.state(player);
        if (state.cornerB == null || state.cornerLevel != player.level().dimension() || GemPerks.tool(player, Gem.DIOPTASE) == 0) return false;
        BlockPos a = state.cornerA, b = state.cornerB;
        return pos.getX() < Math.min(a.getX(), b.getX()) || pos.getX() > Math.max(a.getX(), b.getX())
                || pos.getY() < Math.min(a.getY(), b.getY()) || pos.getY() > Math.max(a.getY(), b.getY())
                || pos.getZ() < Math.min(a.getZ(), b.getZ()) || pos.getZ() > Math.max(a.getZ(), b.getZ());
    }

    static void tick(ServerPlayer player, GemPerks.State state) {
        int now = GemPerks.now();
        if (now % 10 == 0 && state.circle != null && now <= state.circleUntil && state.circle.level() == player.level().dimension()) {
            Vec3 center = state.circle.pos();
            for (int i = 0; i < 32; i++) {
                double angle = Math.PI * 2 * i / 32;
                player.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, center.x + Math.cos(angle) * state.circleRange, center.y + 0.2, center.z + Math.sin(angle) * state.circleRange, 1, 0, 0, 0, 0);
            }
        }
        if (now % 20 == 0 && state.cornerA != null && state.cornerLevel == player.level().dimension() && GemPerks.tool(player, Gem.DIOPTASE) > 0) {
            BlockPos other = state.cornerB == null ? state.cornerA : state.cornerB;
            GemSight.sendBox(player, state.cornerA, other, 0xFF08B488);
        }
        if (now % 20 == 0) GemSight.lookThroughWall(player, GemPerks.tool(player, Gem.CHRYSOBERYL));
    }

    // ---- celestine, zircon ----

    /** Celestine in armor: one more jump in the air, asked for by the client. */
    public static void airJump(ServerPlayer player) {
        float celestine = GemPerks.armor(player, Gem.CELESTINE);
        GemPerks.State state = GemPerks.state(player);
        if (celestine == 0 || state.airJumped || player.onGround() || player.isInWater() || player.isPassenger() || player.isFallFlying() || player.getAbilities().flying || !player.isAlive()) return;
        state.airJumped = true;
        Vec3 movement = player.getKnownMovement();
        GemPerks.push(player, new Vec3(movement.x, 0.4 + 0.12 * celestine, movement.z));
        player.resetFallDistance();
        player.level().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 10, 0.3, 0.05, 0.3, 0.02);
        GemPerks.sound(player, SoundEvents.BREEZE_JUMP, 1.4f);
    }

    /** Zircon in a tool: a block from the other hand is placed in the empty air, three blocks ahead. */
    public static InteractionResult placeInAir(Player player, Level level, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.OFF_HAND || !(stack.getItem() instanceof BlockItem) || player.isSpectator() || GemPerks.tool(player, Gem.ZIRCON) == 0) return InteractionResult.PASS;
        Vec3 spot = player.getEyePosition().add(player.getLookAngle().scale(3));
        BlockPos pos = BlockPos.containing(spot);
        if (!level.getBlockState(pos).isAir()) return InteractionResult.PASS;
        Direction face = player.getNearestViewDirection().getOpposite();
        return stack.useOn(new UseOnContext(player, hand, new BlockHitResult(spot, face, pos, true)));
    }
}
