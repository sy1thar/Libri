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

    public static final SoundEvent IDLE = sound("idle");
    public static final SoundEvent HURT = sound("hurt");
    public static final SoundEvent DEATH = sound("death");
    public static final SoundEvent FALL = sound("fall");
    public static final SoundEvent ROAR = sound("roar");
    private static final Map<SavageKind.Sound, SoundEvent> CUES = new EnumMap<>(Map.of(
            SavageKind.Sound.ATTACK, sound("attack"),
            SavageKind.Sound.HIT, sound("hit"),
            SavageKind.Sound.SLASH, sound("slash"),
            SavageKind.Sound.BASH, sound("bash")));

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
            TYPES.put(kind, Registry.register(BuiltInRegistries.ENTITY_TYPE, id, type));
            FabricDefaultAttributeRegistry.register(type, attributes(kind));

            Identifier eggId = id.withSuffix("_spawn_egg");
            Item egg = new SpawnEggItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, eggId)).spawnEgg(type));
            SPAWN_EGGS.put(kind, Registry.register(BuiltInRegistries.ITEM, eggId, egg));
        }
    }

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
        Identifier id = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "entity.savage." + name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }
}
