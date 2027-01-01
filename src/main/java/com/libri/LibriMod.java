package com.libri;

import com.libri.block.WorkstationBlock;
import com.libri.artifact.ArtifactCombat;
import com.libri.artifact.ModArtifacts;
import com.libri.menu.AlchemyTableMenu;
import com.libri.menu.ForgeMenu;
import com.libri.menu.ModMenus;
import com.libri.menu.RuneAltarMenu;
import com.libri.meteorite.ModMeteorite;
import com.libri.savage.ModSavages;
import com.libri.savage.SavageGroups;
import com.libri.recipe.ModRecipes;
import com.libri.network.ModNetworking;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import com.libri.config.ModConfig;
import com.libri.enchantment.ParalysisEffect;
import com.libri.event.ModEventHandlers;
import com.libri.event.ModLootTables;
import com.libri.network.ConfigSyncPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import com.libri.block.CooledObsidianBlock;
import com.libri.gem.ModGems;
import com.libri.guide.Guide;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

public class LibriMod implements ModInitializer {
    public static final String MOD_ID = "libri";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final ResourceKey<Block> COOLED_OBSIDIAN_BLOCK_KEY = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(MOD_ID, "cooled_obsidian"));

    public static final Block COOLED_OBSIDIAN = new CooledObsidianBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK)
            .strength(1.2f)
            .sound(SoundType.BASALT)
            .lightLevel(state -> state.getValue(CooledObsidianBlock.AGE) * 2)
            .noLootTable()
            .setId(COOLED_OBSIDIAN_BLOCK_KEY));

    public static final ResourceKey<Block> ALCHEMY_TABLE_BLOCK_KEY = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(MOD_ID, "alchemy_table"));
    public static final ResourceKey<Item> ALCHEMY_TABLE_ITEM_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "alchemy_table"));
    public static final ResourceKey<Block> FORGE_BLOCK_KEY = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(MOD_ID, "forge"));
    public static final ResourceKey<Item> FORGE_ITEM_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "forge"));

    public static final Block ALCHEMY_TABLE = new WorkstationBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD)
            .strength(2.5f)
            .sound(SoundType.WOOD)
            .lightLevel(state -> 7)
            .noOcclusion()
            .setId(ALCHEMY_TABLE_BLOCK_KEY), Block.box(1, 0, 1, 15, 13, 15), AlchemyTableMenu::open);
    public static final Item ALCHEMY_TABLE_ITEM = new BlockItem(ALCHEMY_TABLE, new Item.Properties().setId(ALCHEMY_TABLE_ITEM_KEY).useBlockDescriptionPrefix());
    public static final Block FORGE = new WorkstationBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .requiresCorrectToolForDrops()
            .strength(3.5f)
            .sound(SoundType.STONE)
            .lightLevel(state -> 13)
            .noOcclusion()
            .setId(FORGE_BLOCK_KEY), Block.box(0, 0, 0, 16, 13, 16), ForgeMenu::open);
    public static final Item FORGE_ITEM = new BlockItem(FORGE, new Item.Properties().setId(FORGE_ITEM_KEY).useBlockDescriptionPrefix());

    public static final ResourceKey<Block> RUNE_ALTAR_BLOCK_KEY = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(MOD_ID, "rune_altar"));
    public static final ResourceKey<Item> RUNE_ALTAR_ITEM_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "rune_altar"));
    public static final ResourceKey<Item> ACHERONITE_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "acheronite"));

    public static final Block RUNE_ALTAR = new WorkstationBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PURPLE)
            .requiresCorrectToolForDrops()
            .strength(3.5f)
            .sound(SoundType.DEEPSLATE)
            .lightLevel(state -> 9)
            .noOcclusion()
            .setId(RUNE_ALTAR_BLOCK_KEY), Block.box(0, 0, 0, 16, 13, 16), RuneAltarMenu::open);
    public static final Item RUNE_ALTAR_ITEM = new BlockItem(RUNE_ALTAR, new Item.Properties().setId(RUNE_ALTAR_ITEM_KEY).useBlockDescriptionPrefix());
    /** The solidified soul of an infected savage, the price of higher enchantment levels. */
    public static final Item ACHERONITE = new Item(new Item.Properties().setId(ACHERONITE_KEY).rarity(Rarity.RARE));

    public static MobEffect PARALYSIS_EFFECT;
    public static Holder<MobEffect> PARALYSIS_EFFECT_HOLDER;

    @Override
    public void onInitialize() {
        PARALYSIS_EFFECT = new ParalysisEffect();
        PARALYSIS_EFFECT_HOLDER = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Identifier.fromNamespaceAndPath(MOD_ID, "paralysis"), PARALYSIS_EFFECT);

        ModConfig.load();
        PayloadTypeRegistry.clientboundPlay().register(ConfigSyncPayload.TYPE, ConfigSyncPayload.CODEC);
        ServerLifecycleEvents.SERVER_STARTING.register(ModConfig::onServerStarting);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ModConfig.onServerStopped());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                ServerPlayNetworking.send(handler.getPlayer(), new ConfigSyncPayload(ModConfig.toSyncJson())));

        ModEventHandlers.register();
        ModLootTables.register();
        ModCreativeTab.register();
        registerParalysisEvent();

        Registry.register(BuiltInRegistries.BLOCK, COOLED_OBSIDIAN_BLOCK_KEY, COOLED_OBSIDIAN);
        Registry.register(BuiltInRegistries.BLOCK, ALCHEMY_TABLE_BLOCK_KEY, ALCHEMY_TABLE);
        Registry.register(BuiltInRegistries.ITEM, ALCHEMY_TABLE_ITEM_KEY, ALCHEMY_TABLE_ITEM);
        Registry.register(BuiltInRegistries.BLOCK, FORGE_BLOCK_KEY, FORGE);
        Registry.register(BuiltInRegistries.ITEM, FORGE_ITEM_KEY, FORGE_ITEM);
        Registry.register(BuiltInRegistries.BLOCK, RUNE_ALTAR_BLOCK_KEY, RUNE_ALTAR);
        Registry.register(BuiltInRegistries.ITEM, RUNE_ALTAR_ITEM_KEY, RUNE_ALTAR_ITEM);
        Registry.register(BuiltInRegistries.ITEM, ACHERONITE_KEY, ACHERONITE);
        ModMeteorite.register();
        ModGems.register();
        ModSavages.register();
        SavageGroups.register();
        ModArtifacts.register();
        ArtifactCombat.register();
        Guide.register();
        ModMenus.register();
        ModRecipes.register();
        ModNetworking.register();

        LOGGER.info("Libri mod initialized with 21 enchantments and artifact slots");
    }

    private void registerParalysisEvent() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            Entity attacker = source.getEntity();
            Entity directSource = source.getDirectEntity();

            if (attacker instanceof LivingEntity livingAttacker) {
                if (PARALYSIS_EFFECT_HOLDER != null && livingAttacker.hasEffect(PARALYSIS_EFFECT_HOLDER)) {
                    return false;
                }
            }

            if (directSource instanceof AbstractArrow arrow && PARALYSIS_EFFECT_HOLDER != null) {
                var registryManager = entity.level().registryAccess();
                var enchantmentRegistry = registryManager.lookupOrThrow(Registries.ENCHANTMENT);
                Optional<Holder.Reference<Enchantment>> paralysisEnch = enchantmentRegistry.get(
                        ResourceKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath(MOD_ID, "paralysis")));

                if (paralysisEnch.isPresent()) {
                    int paralysisLvl = 0;
                    ItemStack weapon = arrow.getWeaponItem();
                    if (weapon != null && !weapon.isEmpty()) {
                        paralysisLvl = EnchantmentHelper.getItemEnchantmentLevel(paralysisEnch.get(), weapon);
                    } else if (attacker instanceof LivingEntity shooter) {
                        paralysisLvl = Math.max(
                                EnchantmentHelper.getItemEnchantmentLevel(paralysisEnch.get(), shooter.getMainHandItem()),
                                EnchantmentHelper.getItemEnchantmentLevel(paralysisEnch.get(), shooter.getOffhandItem())
                        );
                    }

                    if (paralysisLvl > 0) {
                        entity.addEffect(new MobEffectInstance(PARALYSIS_EFFECT_HOLDER, 600, 0));
                    }
                }
            }

            return true;
        });
    }
}
