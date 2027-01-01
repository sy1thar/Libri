package com.libri.client;

import com.libri.client.gui.AlchemyTableScreen;
import com.libri.client.gui.ForgeCombineScreen;
import com.libri.client.gui.ForgeDisenchantScreen;
import com.libri.client.gui.ForgeGemsScreen;
import com.libri.client.gui.GuideScreen;
import com.libri.client.gui.RuneAltarScreen;
import com.libri.client.savage.SavageRenderer;
import com.libri.item.ArtifactItem;
import com.libri.item.BeltItem;
import com.libri.LibriMod;
import com.libri.menu.ModMenus;
import com.libri.artifact.ArtifactHolder;
import com.libri.client.gui.ArtifactsButton;
import com.libri.client.gui.ArtifactsTabOverlay;
import com.libri.network.ModNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import com.libri.config.ModConfig;
import com.libri.enchantment.ModEnchantmentHelper;
import com.libri.mixin.CreativeModeTabsAccessor;
import com.libri.network.ConfigSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class LibriClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModConfig.setOnConfigChanged(() -> {
            Minecraft client = Minecraft.getInstance();
            if (client != null) {
                client.execute(() -> CreativeModeTabsAccessor.libri$setCachedParameters(null));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(ConfigSyncPayload.TYPE, (payload, context) ->
                context.client().execute(() -> ModConfig.applyRemoteSync(payload.json())));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ModConfig.clearRemoteSync());

        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.ArtifactSyncPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    var player = context.client().player;
                    if (player != null) {
                        ((ArtifactHolder) player).libri$getArtifacts().applySync(payload.items());
                    }
                })
        );

        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.OpenGuidePayload.TYPE, (payload, context) ->
                context.client().execute(() -> context.client().gui.setScreen(new GuideScreen(Set.copyOf(payload.done())))));

        MenuScreens.register(ModMenus.ALCHEMY_TABLE, AlchemyTableScreen::new);
        MenuScreens.register(ModMenus.FORGE_COMBINE, ForgeCombineScreen::new);
        MenuScreens.register(ModMenus.FORGE_DISENCHANT, ForgeDisenchantScreen::new);
        MenuScreens.register(ModMenus.FORGE_GEMS, ForgeGemsScreen::new);
        MenuScreens.register(ModMenus.RUNE_ALTAR, RuneAltarScreen::new);
        SavageRenderer.register();
        GemClient.register();

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof InventoryScreen inventoryScreen) {
                if (ArtifactsTabOverlay.isOpen()) {
                    var recipeBook = ((com.libri.mixin.AbstractRecipeBookScreenAccessor) inventoryScreen).libri$getRecipeBookComponent();
                    if (recipeBook.isVisible()) {
                        ArtifactsTabOverlay.setOpen(false);
                    }
                }
                Screens.getWidgets(screen).add(new ArtifactsButton(inventoryScreen, 78, 45));
            } else if (screen instanceof CreativeModeInventoryScreen creativeScreen) {
                ArtifactsButton btn = new ArtifactsButton(creativeScreen, 128, 7);
                Screens.getWidgets(screen).add(btn);
                ScreenEvents.afterTick(screen).register(ignored -> btn.syncState());
            }
        });

        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (stack.getItem() instanceof ArtifactItem artifact) {
                lines.add(artifact.type().tooltip().copy().withStyle(ChatFormatting.DARK_GRAY));
                addArtifactText(stack, lines);
            } else if (stack.getItem() instanceof BeltItem) {
                lines.add(Component.translatable("tooltip.libri.belt").withStyle(ChatFormatting.DARK_GRAY));
                addArtifactText(stack, lines);
            }

            if (stack.is(LibriMod.ACHERONITE)) {
                addArtifactText(stack, lines);
            }

            GemClient.addTooltip(stack, lines);

            Set<String> added = new HashSet<>();
            addDescriptions(stack.getEnchantments(), lines, added);
            addDescriptions(stack.get(DataComponents.STORED_ENCHANTMENTS), lines, added);

            int sharpnessLevel = ModEnchantmentHelper.getLevel(Enchantments.SHARPNESS, stack);
            if (sharpnessLevel <= 0) return;

            float baseDamage = 1f; // the player's own attack damage, as in the vanilla tooltip
            var attrModifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
            for (var modifier : attrModifiers.modifiers()) {
                if (modifier.attribute() == Attributes.ATTACK_DAMAGE
                        && modifier.slot() == EquipmentSlotGroup.MAINHAND) {
                    baseDamage += (float) modifier.modifier().amount();
                }
            }

            float vanillaBonus = 1.0f + (sharpnessLevel - 1) * 0.5f;
            float totalBonus = sharpnessLevel > 5
                    ? vanillaBonus * (1.0f + (sharpnessLevel - 5) * 0.4f)
                    : vanillaBonus;

            float totalDamage = baseDamage + totalBonus;
            lines.add(Component.translatable("tooltip.libri.sharpness_damage", String.format("%.1f", totalDamage))
                    .withStyle(ChatFormatting.GRAY));
        });
    }

    private static void addArtifactText(ItemStack stack, List<Component> lines) {
        String key = stack.getItem().getDescriptionId();
        addWrappedTooltip(lines, Component.translatable(key + ".lore"),
                Style.EMPTY.withColor(ChatFormatting.GRAY).withItalic(true), 155);
        addWrappedTooltip(lines, Component.translatable(key + ".desc"),
                Style.EMPTY.withColor(ChatFormatting.AQUA), 155);
    }

    static void addWrappedTooltip(List<Component> lines, Component text, Style style, int maxWidthPx) {
        var font = Minecraft.getInstance().font;
        if (font == null) {
            lines.add(text.copy().withStyle(style));
            return;
        }
        for (FormattedText splitLine : font.getSplitter().splitLines(text, maxWidthPx, style)) {
            lines.add(Component.literal(splitLine.getString()).withStyle(style));
        }
    }

    private static void addDescriptions(ItemEnchantments enchantments, List<Component> lines, Set<String> added) {
        if (enchantments == null || enchantments.isEmpty()) return;
        for (var entry : enchantments.entrySet()) {
            var key = entry.getKey().unwrapKey().orElse(null);
            if (key != null && key.identifier().getNamespace().equals("libri")) {
                String descKey = key.identifier().toLanguageKey("enchantment") + ".desc";
                if (added.add(descKey)) {
                    lines.add(Component.translatable(descKey).withStyle(ChatFormatting.DARK_GRAY));
                }
            }
        }
    }
}
