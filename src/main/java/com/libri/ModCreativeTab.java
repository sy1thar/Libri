package com.libri;

import com.libri.artifact.ModArtifacts;
import com.libri.enchantment.ModEnchantmentHelper;
import com.libri.gem.Gem;
import com.libri.gem.ModGems;
import com.libri.guide.Guide;
import com.libri.meteorite.ModMeteorite;
import com.libri.savage.ModSavages;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import com.libri.enchantment.ModEnchantments;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public class ModCreativeTab {
    private static CreativeModeTab tab;

    public static boolean isLibriTab(CreativeModeTab other) {
        return other == tab;
    }

    public static void register() {
        CreativeModeTabEvents.MODIFY_OUTPUT_ALL.register((other, entries) -> {
            entries.getDisplayStacks().removeIf(stack -> stack.is(Items.ENCHANTING_TABLE));
            entries.getSearchTabStacks().removeIf(stack -> stack.is(Items.ENCHANTING_TABLE));
        });
        tab = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,
                Identifier.fromNamespaceAndPath("libri", "main"),
                FabricCreativeModeTab.builder()
                        .icon(() -> {
                            ItemStack iconStack = new ItemStack(Items.ENCHANTED_BOOK);
                            ModEnchantmentHelper.applyCustomBookModel(iconStack);
                            return iconStack;
                        })
                        .title(Component.translatable("itemGroup.libri"))
                        .backgroundTexture(Identifier.fromNamespaceAndPath("libri", "textures/gui/creative_tab.png"))
                        .displayItems((context, entries) -> {
                            context.holders().lookup(Registries.ENCHANTMENT).ifPresent(registry -> {
                                addEnchantedBook(entries, registry, ModEnchantments.ETERNITY);
                                addEnchantedBook(entries, registry, ModEnchantments.TELEKINESIS);
                                addEnchantedBook(entries, registry, ModEnchantments.PHOENIX);
                                addEnchantedBook(entries, registry, ModEnchantments.SACRIFICE);
                                addEnchantedBook(entries, registry, ModEnchantments.SWIFT_STRIKE);
                                addEnchantedBook(entries, registry, ModEnchantments.SMELTING_SPEED);
                                addEnchantedBook(entries, registry, ModEnchantments.FUEL_EFFICIENCY);
                                addEnchantedBook(entries, registry, ModEnchantments.SMELTING_TOUCH);
                                addEnchantedBook(entries, registry, ModEnchantments.KILN_TOUCH);
                                addEnchantedBook(entries, registry, ModEnchantments.HUSH);
                                addEnchantedBook(entries, registry, ModEnchantments.SOULBOUND);
                                addEnchantedBook(entries, registry, ModEnchantments.SIFTING);
                                addEnchantedBook(entries, registry, ModEnchantments.RESONANCE);
                                addEnchantedBook(entries, registry, ModEnchantments.TROPHY);
                                addEnchantedBook(entries, registry, ModEnchantments.PARALYSIS);
                                addEnchantedBook(entries, registry, ModEnchantments.CRUSHER);
                                addEnchantedBook(entries, registry, ModEnchantments.LUMBERJACK);
                                addEnchantedBook(entries, registry, ModEnchantments.SNOW_WALKER);
                                addEnchantedBook(entries, registry, ModEnchantments.NIGHT_VISION);
                                addEnchantedBook(entries, registry, ModEnchantments.LAVA_WALKER);
                                addEnchantedBook(entries, registry, ModEnchantments.WISDOM);
                            });
                            entries.accept(Guide.ITEM);
                            entries.accept(LibriMod.ALCHEMY_TABLE_ITEM);
                            entries.accept(LibriMod.FORGE_ITEM);
                            entries.accept(LibriMod.RUNE_ALTAR_ITEM);
                            entries.accept(LibriMod.ACHERONITE);
                            entries.accept(ModMeteorite.METEORITE_ITEM);
                            entries.accept(ModMeteorite.CRYSTAL_ITEM);
                            for (Gem gem : Gem.values()) {
                                entries.accept(ModGems.raw(gem));
                                entries.accept(ModGems.cut(gem));
                                entries.accept(ModGems.flawless(gem));
                            }
                            ModGems.oreItems().forEach(entries::accept);
                            ModSavages.SPAWN_EGGS.values().forEach(entries::accept);
                            ModArtifacts.artifacts().forEach(entries::accept);
                            ModArtifacts.belts().forEach(entries::accept);
                        })
                        .build()
        );
    }

    private static void addEnchantedBook(CreativeModeTab.Output entries, HolderLookup.RegistryLookup<net.minecraft.world.item.enchantment.Enchantment> registry,
                                          net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key) {
        registry.get(key).ifPresent(entry -> {
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            var builder = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            builder.upgrade(entry, 1);
            book.set(DataComponents.STORED_ENCHANTMENTS, builder.toImmutable());
            ModEnchantmentHelper.applyCustomBookModel(book);
            entries.accept(book);
        });
    }
}
