package com.libri;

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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import com.libri.block.AdvancedAnvilBlock;
import com.libri.block.CooledObsidianBlock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

public class LibriMod implements ModInitializer {
    public static final String MOD_ID = "libri";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final ResourceKey<Block> ADVANCED_ANVIL_BLOCK_KEY = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(MOD_ID, "advanced_anvil"));
    public static final ResourceKey<Item> ADVANCED_ANVIL_ITEM_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "advanced_anvil"));
    public static final ResourceKey<Block> COOLED_OBSIDIAN_BLOCK_KEY = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(MOD_ID, "cooled_obsidian"));

    public static final Block ADVANCED_ANVIL = new AdvancedAnvilBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ANVIL).setId(ADVANCED_ANVIL_BLOCK_KEY));
    public static final Item ADVANCED_ANVIL_ITEM = new BlockItem(ADVANCED_ANVIL, new Item.Properties().setId(ADVANCED_ANVIL_ITEM_KEY).useBlockDescriptionPrefix());
    public static final Block COOLED_OBSIDIAN = new CooledObsidianBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK)
            .strength(1.2f)
            .sound(SoundType.BASALT)
            .lightLevel(state -> state.getValue(CooledObsidianBlock.AGE) * 2)
            .noLootTable()
            .setId(COOLED_OBSIDIAN_BLOCK_KEY));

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

        Registry.register(BuiltInRegistries.BLOCK, ADVANCED_ANVIL_BLOCK_KEY, ADVANCED_ANVIL);
        Registry.register(BuiltInRegistries.ITEM, ADVANCED_ANVIL_ITEM_KEY, ADVANCED_ANVIL_ITEM);
        Registry.register(BuiltInRegistries.BLOCK, COOLED_OBSIDIAN_BLOCK_KEY, COOLED_OBSIDIAN);

        LOGGER.info("Libri mod initialized with 20 enchantments");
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
