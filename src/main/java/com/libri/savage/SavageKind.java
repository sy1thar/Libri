package com.libri.savage;

import java.util.List;

/**
 * The four infected savages. Times are ticks from the start of the attack animation and match the animations
 * in {@code assets/libri/savage}.
 */
public enum SavageKind {
    CLUB("club", 0.8f, 1.6f, 1.0f, 26, 6, 0.24, 0, 0, 1.0f, 8, 26, List.of(13),
            List.of(new Cue(6, Sound.ATTACK), new Cue(12, Sound.HIT))),
    // Two cuts; they are ten ticks apart because the victim is invulnerable in between.
    SWORD("sword", 0.75f, 1.6f, 1.1f, 22, 4, 0.27, 0, 0, 0.6f, 8, 30, List.of(8, 18),
            List.of(new Cue(4, Sound.ATTACK), new Cue(8, Sound.SLASH), new Cue(17, Sound.SLASH))),
    SHIELD("shield", 0.95f, 1.85f, 0.82f, 34, 5, 0.21, 8, 0.5, 1.8f, 10, 26, List.of(11),
            List.of(new Cue(5, Sound.ATTACK), new Cue(10, Sound.BASH))),
    SMALL("small", 0.5f, 1.0f, 1.5f, 10, 3, 0.34, 0, 0, 0.3f, 4, 22, List.of(13),
            List.of(new Cue(5, Sound.ATTACK), new Cue(13, Sound.SLASH)));

    public enum Sound { ATTACK, HIT, SLASH, BASH }

    /** A sound at a moment of the attack. */
    public record Cue(int tick, Sound sound) {}

    public final String id;
    public final float width;
    public final float height;
    public final float pitch;
    public final double health;
    public final double damage;
    public final double speed;
    public final double armor;
    public final double knockbackResistance;
    public final float knockback;
    public final int experience;
    public final int attackTicks;
    public final List<Integer> hits;
    public final List<Cue> cues;

    SavageKind(String id, float width, float height, float pitch, double health, double damage, double speed, double armor,
               double knockbackResistance, float knockback, int experience, int attackTicks, List<Integer> hits, List<Cue> cues) {
        this.id = id;
        this.width = width;
        this.height = height;
        this.pitch = pitch;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.armor = armor;
        this.knockbackResistance = knockbackResistance;
        this.knockback = knockback;
        this.experience = experience;
        this.attackTicks = attackTicks;
        this.hits = hits;
        this.cues = cues;
    }

    public String entityName() {
        return "savage_" + id;
    }
}
