package com.libri.config;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.impl.builders.SubCategoryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ModConfigScreen {
    public static Screen create(Screen parent) {
        ModConfig draft = ModConfig.createEditableDraft();
        boolean inLocalWorld = ModConfig.hasActiveLocalServer();
        final boolean[] saveForCurrentWorld = { inLocalWorld };

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.translatable("config.libri.title"));

        ConfigCategory general = builder.getOrCreateCategory(Component.translatable("config.libri.category.general"));
        ConfigEntryBuilder entryBuilder = builder.entryBuilder();

        if (inLocalWorld) {
            general.addEntry(entryBuilder
                    .startBooleanToggle(Component.translatable("config.libri.world_override"), saveForCurrentWorld[0])
                    .setDefaultValue(true)
                    .setTooltip(Component.translatable("config.libri.world_override.tooltip"))
                    .setSaveConsumer(val -> saveForCurrentWorld[0] = val)
                    .build());
        } else if (ModConfig.isConnectedToRemoteServer()) {
            general.addEntry(entryBuilder
                    .startTextDescription(Component.translatable("config.libri.remote_server_notice"))
                    .build());
        }

        general.addEntry(entryBuilder
                .startBooleanToggle(Component.translatable("config.libri.remove_anvil_cap"), draft.removeAnvilCap)
                .setDefaultValue(true)
                .setTooltip(Component.translatable("config.libri.remove_anvil_cap.tooltip"))
                .setSaveConsumer(val -> draft.removeAnvilCap = val)
                .build());

        general.addEntry(entryBuilder
                .startIntField(Component.translatable("config.libri.resonance_max_blocks"), draft.resonanceMaxBlocks)
                .setDefaultValue(16)
                .setMin(1)
                .setMax(512)
                .setTooltip(Component.translatable("config.libri.resonance_max_blocks.tooltip"))
                .setSaveConsumer(val -> draft.resonanceMaxBlocks = val)
                .build());

        general.addEntry(entryBuilder
                .startStrList(Component.translatable("config.libri.sifting_junk_blocks"), draft.siftingJunkBlocks)
                .setDefaultValue(ModConfig::getDefaultSiftingJunkBlocks)
                .setTooltip(Component.translatable("config.libri.sifting_junk_blocks.tooltip"))
                .setSaveConsumer(val -> draft.siftingJunkBlocks = val)
                .build());

        general.addEntry(entryBuilder
                .startBooleanToggle(Component.translatable("config.libri.star_fall"), draft.starFall)
                .setDefaultValue(true)
                .setTooltip(Component.translatable("config.libri.star_fall.tooltip"))
                .setSaveConsumer(val -> draft.starFall = val)
                .build());

        SubCategoryBuilder trophyCategory = entryBuilder
                .startSubCategory(Component.translatable("config.libri.category.trophy"));
        trophyCategory.add(entryBuilder
                .startFloatField(Component.translatable("config.libri.trophy_head_base_chance"), draft.trophyHeadBaseChance)
                .setDefaultValue(0.08f)
                .setMin(0.0f)
                .setMax(1.0f)
                .setTooltip(Component.translatable("config.libri.trophy_head_base_chance.tooltip"))
                .setSaveConsumer(val -> draft.trophyHeadBaseChance = val)
                .build());
        trophyCategory.add(entryBuilder
                .startFloatField(Component.translatable("config.libri.trophy_head_level_multiplier"), draft.trophyHeadLevelMultiplier)
                .setDefaultValue(0.0f)
                .setMin(0.0f)
                .setMax(1.0f)
                .setTooltip(Component.translatable("config.libri.trophy_head_level_multiplier.tooltip"))
                .setSaveConsumer(val -> draft.trophyHeadLevelMultiplier = val)
                .build());
        trophyCategory.add(entryBuilder
                .startIntField(Component.translatable("config.libri.trophy_egg_min_level"), draft.trophyEggMinLevel)
                .setDefaultValue(1)
                .setMin(1)
                .setMax(255)
                .setTooltip(Component.translatable("config.libri.trophy_egg_min_level.tooltip"))
                .setSaveConsumer(val -> draft.trophyEggMinLevel = val)
                .build());
        trophyCategory.add(entryBuilder
                .startFloatField(Component.translatable("config.libri.trophy_egg_chance"), draft.trophyEggChance)
                .setDefaultValue(0.02f)
                .setMin(0.0f)
                .setMax(1.0f)
                .setTooltip(Component.translatable("config.libri.trophy_egg_chance.tooltip"))
                .setSaveConsumer(val -> draft.trophyEggChance = val)
                .build());
        general.addEntry(trophyCategory.build());

        builder.setSavingRunnable(() -> ModConfig.saveDraft(draft, inLocalWorld && saveForCurrentWorld[0]));

        return builder.build();
    }
}
