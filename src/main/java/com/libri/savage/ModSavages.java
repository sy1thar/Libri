package com.libri.savage;

import com.libri.LibriMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

import java.util.EnumMap;
import java.util.Map;

/** Entity types, spawn eggs and sounds of the savages. */
public final class ModSavages {
    public static final Map<SavageKind, EntityType<InfectedSavage>> TYPES = new EnumMap<>(SavageKind.class);
    public static final Map<SavageKind, Item> SPAWN_EGGS = new EnumMap<>(SavageKind.class);

    public static final Map<SavageKind, Voice> VOICES = new EnumMap<>(SavageKind.class);
    public static final SoundEvent FALL = sound("savage.fall");
    private static final Map<SavageKind.Sound, SoundEvent> CUES = new EnumMap<>(Map.of(
            SavageKind.Sound.HIT, sound("savage.hit"),
            SavageKind.Sound.SLASH, sound("savage.slash"),
            SavageKind.Sound.BASH, sound("savage.bash")));

    /** What one kind of savage says. */
    public record Voice(SoundEvent idle, SoundEvent hurt, SoundEvent death, SoundEvent roar, SoundEvent attack) {
        private static Voice of(String entity) {
            return new Voice(sound(entity + ".idle"), sound(entity + ".hurt"), sound(entity + ".death"),
                    sound(entity + ".roar"), sound(entity + ".attack"));
        }
    }

    private ModSavages() {}

    public static void register() {
        for (SavageKind kind : SavageKind.values()) {
            Identifier id = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, kind.entityName());
            EntityType<InfectedSavage> type = EntityType.Builder
                    .<InfectedSavage>of((entityType, level) -> new InfectedSavage(entityType, level, kind), MobCategory.MONSTER)
                    .sized(kind.width, kind.height)
                    .eyeHeight(kind.height * 0.8f)
                    .clientTrackingRange(8)
                    .notInPeaceful()
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id));
            VOICES.put(kind, Voice.of(kind.entityName()));
            TYPES.put(kind, Registry.register(BuiltInRegistries.ENTITY_TYPE, id, type));
            FabricDefaultAttributeRegistry.register(type, attributes(kind));

            Identifier eggId = id.withSuffix("_spawn_egg");
            Item egg = new SpawnEggItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, eggId)).spawnEgg(type));
            SPAWN_EGGS.put(kind, Registry.register(BuiltInRegistries.ITEM, eggId, egg));
        }
    }

    /** The sound of a weapon; the cry of an attack belongs to the voice. */
    static SoundEvent sound(SavageKind.Sound cue) {
        return CUES.get(cue);
    }

    private static AttributeSupplier.Builder attributes(SavageKind kind) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, kind.health)
                .add(Attributes.ATTACK_DAMAGE, kind.damage)
                .add(Attributes.ATTACK_KNOCKBACK, 0)
                .add(Attributes.MOVEMENT_SPEED, kind.speed)
                .add(Attributes.ARMOR, kind.armor)
                .add(Attributes.KNOCKBACK_RESISTANCE, kind.knockbackResistance)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    private static SoundEvent sound(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "entity." + name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }
}
