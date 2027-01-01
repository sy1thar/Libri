package com.libri.gem;

import com.libri.event.ModEventHandlers;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/** What gemstones do in tools. */
public final class GemMining {
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));
    /** How long amber and sodalite keep sand and liquids away from a place. */
    private static final int HOLD_TIME = 12_000;
    private static final float VERY_HARD = 20;
    private static final Map<ResourceKey<Level>, Map<BlockPos, Integer>> HELD = new HashMap<>();

    private GemMining() {}

    /** The last block broken by hand and what fell out of it, for fluorite. */
    record Broken(ResourceKey<Level> level, BlockPos pos, BlockState state, List<ItemStack> drops) {}

    /** The player whose block is breaking right now. */
    private static ServerPlayer breaker;
    private static List<ItemStack> drops;

    static void register() {
        UseItemCallback.EVENT.register(GemActives::placeInAir);
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> {
            if (!(player instanceof ServerPlayer serverPlayer) || !GemActives.isProtected(serverPlayer, pos)) return true;
            serverPlayer.sendOverlayMessage(Component.translatable("message.libri.gem.dioptase.outside"));
            return false;
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, entity) -> {
            if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
                afterBreak(serverLevel, serverPlayer, pos.immutable(), state);
            }
        });
    }

    static void forgetGround() {
        HELD.clear();
    }

    public static boolean watch(ServerPlayer player, BlockPos pos, BooleanSupplier destroy) {
        ServerPlayer breakerBefore = breaker;
        List<ItemStack> dropsBefore = drops;
        BlockState state = player.level().getBlockState(pos);
        GemPerks.State memory = GemPerks.state(player);
        boolean first = breaker == null;
        breaker = player;
        drops = new ArrayList<>();
        try {
            boolean destroyed = destroy.getAsBoolean();
            if (destroyed && first && !player.hasInfiniteMaterials()) memory.lastBroken = new Broken(player.level().dimension(), pos.immutable(), state, drops);
            return destroyed;
        } finally {
            breaker = breakerBefore;
            drops = dropsBefore;
        }
    }

    public static void rememberDrops(List<ItemStack> found) {
        if (drops != null) found.forEach(stack -> drops.add(stack.copy()));
    }

    /** Void quartz in a tool: the loot goes to the ender chest. False leaves the rest of the stack to fall as usual. */
    public static boolean sendToEnderChest(ItemStack stack) {
        if (breaker == null || GemPerks.tool(breaker, Gem.VOID_QUARTZ) == 0) return false;
        ItemStack left = breaker.getEnderChestInventory().addItem(stack.copy());
        stack.setCount(left.getCount());
        return stack.isEmpty();
    }

    /** Ametrine in a tool, and alexandrite at night: a copy of the tool with more Fortune or with Silk Touch gives the loot. */
    public static ItemStack lootTool(Entity entity, ItemStack tool) {
        float ametrine = entity instanceof ServerPlayer ? GemPerks.power(tool, Gem.AMETRINE, GemKind.TOOL) : 0;
        float alexandrite = entity instanceof ServerPlayer && !MeteorPerks.isDay(entity.level()) ? GemPerks.power(tool, Gem.ALEXANDRITE, GemKind.TOOL) : 0;
        if (ametrine == 0 && alexandrite == 0) return tool;
        boolean silk = ametrine > 0 && GemPerks.state((ServerPlayer) entity).ametrineTool;
        var enchantment = entity.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(silk ? Enchantments.SILK_TOUCH : Enchantments.FORTUNE);
        ItemStack copy = tool.copy();
        EnchantmentHelper.updateEnchantments(copy, list -> list.set(enchantment, silk ? 1 : list.getLevel(enchantment) + Math.round(2 * (ametrine + alexandrite))));
        return copy;
    }

    /** Fluorite in a tool: puts the last block back for everything that fell out of it. */
    static void putBack(ServerPlayer player, GemPerks.State memory) {
        Broken broken = memory.lastBroken;
        ServerLevel level = player.level();
        if (broken == null || broken.level() != level.dimension() || !player.blockPosition().closerThan(broken.pos(), 16)) return;
        boolean allowed = !broken.state().is(ORES) && !(broken.state().getBlock() instanceof net.minecraft.world.level.block.DropExperienceBlock) && !broken.state().hasBlockEntity() && level.getBlockState(broken.pos()).canBeReplaced()
                && broken.state().canSurvive(level, broken.pos()) && level.isUnobstructed(broken.state(), broken.pos(), net.minecraft.world.phys.shapes.CollisionContext.empty());
        if (!allowed || !pay(player, broken.drops())) {
            player.sendOverlayMessage(Component.translatable("message.libri.gem.fluorite"));
            return;
        }
        memory.lastBroken = null;
        level.setBlock(broken.pos(), broken.state(), Block.UPDATE_ALL);
        level.playSound(null, broken.pos(), broken.state().getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1, 1);
    }

    private static boolean pay(ServerPlayer player, List<ItemStack> price) {
        var inventory = player.getInventory();
        Map<net.minecraft.world.item.Item, Integer> counts = new HashMap<>();
        price.forEach(stack -> counts.merge(stack.getItem(), stack.getCount(), Integer::sum));
        counts.remove(Items.AIR);
        for (var entry : counts.entrySet()) {
            if (inventory.countItem(entry.getKey()) < entry.getValue()) return false;
        }
        for (var entry : counts.entrySet()) {
            for (int i = 0, left = entry.getValue(); i < inventory.getContainerSize() && left > 0; i++) {
                if (inventory.getItem(i).is(entry.getKey())) left -= inventory.removeItem(i, left).getCount();
            }
        }
        return true;
    }

    // ---- repair ----

    public static boolean canStoreRepair(ItemStack stack) {
        float nacre = GemPerks.power(stack, Gem.NACRE, GemKind.TOOL);
        return nacre > 0 && stack.getOrDefault(ModGems.RESERVE, 0) < 200 * nacre;
    }

    /** Repairs a stack; what it does not need goes into the reserve of nacre. */
    public static void repair(ItemStack stack, int points) {
        int used = Math.min(points, stack.getDamageValue());
        if (used > 0) stack.setDamageValue(stack.getDamageValue() - used);
        if (points > used && canStoreRepair(stack)) {
            int limit = Math.round(200 * GemPerks.power(stack, Gem.NACRE, GemKind.TOOL));
            stack.set(ModGems.RESERVE, Math.min(limit, stack.getOrDefault(ModGems.RESERVE, 0) + points - used));
        }
    }

    public static boolean spendReserve(ItemStack stack, int wear) {
        int reserve = stack.getOrDefault(ModGems.RESERVE, 0);
        if (reserve <= 0 || wear <= 0 || wear > reserve) return false;
        if (wear == reserve) stack.remove(ModGems.RESERVE);
        else stack.set(ModGems.RESERVE, reserve - wear);
        return true;
    }

    /** Experience that Mending could not use fills the reserve. Returns what is still left for the player. */
    public static int storeExperience(ServerPlayer player, int left) {
        ItemStack tool = player.getMainHandItem();
        if (left <= 0 || tool.getDamageValue() > 0 || !canStoreRepair(tool)
                || EnchantmentHelper.getItemEnchantmentLevel(player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.MENDING), tool) == 0) return left;
        repair(tool, left * 2);
        return 0;
    }

    // ---- speed and wear ----

    /** What depends on the place of the block: celestine for the blocks overhead, cinnabar for everything. */
    public static float progress(Player player, BlockState state, BlockPos pos, float progress) {
        if (progress <= 0) return progress;
        if (pos.getY() >= player.getY() + 1.9) progress *= 1 + 0.6f * GemPerks.tool(player, Gem.CELESTINE);
        if (player instanceof ServerPlayer serverPlayer && paysWithBlood(serverPlayer, state)) return 1;
        return progress;
    }

    private static boolean paysWithBlood(ServerPlayer player, BlockState state) {
        return GemPerks.tool(player, Gem.CINNABAR) > 0 && GemPerks.state(player).bloodMining && player.getHealth() > 4 && player.hasCorrectToolForDrops(state);
    }

    /** The part of the mining speed that depends on the block; the rest are attributes. Runs on both sides. */
    public static float speed(Player player, BlockState state, float speed) {
        ItemStack tool = player.getMainHandItem();
        if (!tool.has(ModGems.SOCKETS) || isAsleep(tool)) return speed;
        float onyx = GemPerks.tool(player, Gem.ONYX);
        if (onyx > 0 && state.getBlock().defaultDestroyTime() >= VERY_HARD) speed *= 1 + 3 * onyx;
        if (GemPerks.tool(player, Gem.JADE) > 0) {
            if (!player.onGround()) speed *= 5;
            double submerged = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.SUBMERGED_MINING_SPEED);
            if (player.isEyeInFluid(FluidTags.WATER) && submerged > 0 && submerged < 1) speed /= (float) submerged;
        }
        if (GemPerks.tool(player, Gem.PERIDOT) > 0 && isPlantWeb(state)) speed = Math.max(speed, 1000);
        return speed;
    }

    private static boolean isPlantWeb(BlockState state) {
        return state.is(BlockTags.LEAVES) || state.is(BlockTags.CAVE_VINES) || state.is(Blocks.COBWEB) || state.is(Blocks.VINE) || state.is(Blocks.GLOW_LICHEN)
                || state.is(Blocks.WEEPING_VINES) || state.is(Blocks.WEEPING_VINES_PLANT) || state.is(Blocks.TWISTING_VINES) || state.is(Blocks.TWISTING_VINES_PLANT);
    }

    /** A tool with jasper stops one step before it breaks and does nothing until it is repaired. */
    public static boolean isAsleep(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1 && GemPerks.power(stack, Gem.JASPER, GemKind.TOOL) > 0;
    }

    public static boolean fallsAsleep(ItemStack stack, int damage) {
        return stack.isDamageableItem() && damage >= stack.getMaxDamage() && GemPerks.power(stack, Gem.JASPER, GemKind.TOOL) > 0;
    }

    // ---- breaking ----

    private static void afterBreak(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state) {
        ItemStack tool = player.getMainHandItem();
        if (!tool.has(ModGems.SOCKETS) || !GemKind.TOOL.matches(tool)) return;
        GemPerks.State memory = GemPerks.state(player);
        int now = GemPerks.now();
        if (ModEventHandlers.isFirstBlock(pos) && paysWithBlood(player, state)) player.setHealth(player.getHealth() - 1 / GemPerks.tool(player, Gem.CINNABAR));
        memory.mined = now - memory.lastMined <= 60 ? memory.mined + 1 : 1;
        memory.lastMined = now;
        if (GemPerks.tool(player, Gem.AMBER) > 0) hold(level, pos);
        float sodalite = GemPerks.tool(player, Gem.SODALITE);
        if (sodalite > 0) dry(level, pos, Math.round(2 * sodalite));
        if (GemPerks.tool(player, Gem.MALACHITE) > 0) replant(level, pos, state);
        if (!player.hasInfiniteMaterials()) reward(level, player, memory, tool, pos, state);
        if (ModEventHandlers.isFirstBlock(pos)) ModEventHandlers.breakMore(player, extraBlocks(level, player, memory, pos, state));
    }

    private static void reward(ServerLevel level, ServerPlayer player, GemPerks.State memory, ItemStack tool, BlockPos pos, BlockState state) {
        float garnet = GemPerks.tool(player, Gem.GARNET);
        if (garnet > 0 && state.getBlock().defaultDestroyTime() > 0 && ++memory.hungerBlocks >= 30 / garnet) {
            memory.hungerBlocks = 0;
            player.getFoodData().eat(2, 0.5f);
        }
        boolean silk = EnchantmentHelper.getItemEnchantmentLevel(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), tool) > 0;
        boolean harvested = tool.isCorrectToolForDrops(state);
        if (harvested && state.is(BlockTags.BASE_STONE_OVERWORLD) && level.getRandom().nextFloat() < 0.05f * GemPerks.tool(player, Gem.CITRINE)) {
            Block.popResource(level, pos, new ItemStack(Items.GOLD_NUGGET));
        }
        if (harvested && state.is(BlockTags.BASE_STONE_OVERWORLD)) {
            float pyrite = 0.05f * GemPerks.tool(player, Gem.PYRITE);
            if (level.getRandom().nextFloat() < pyrite) Block.popResource(level, pos, new ItemStack(Items.FLINT));
            if (level.getRandom().nextFloat() < pyrite) Block.popResource(level, pos, new ItemStack(Items.COAL));
        }
        float morion = GemPerks.tool(player, Gem.MORION);
        if (morion > 0 && harvested && (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER)) && ++memory.stones >= 3 / morion) {
            memory.stones = 0;
            repair(tool, 4);
        }
        if (harvested && !silk && !memory.ametrineTool && state.is(ORES)) mendArmor(player, 6 * GemPerks.tool(player, Gem.SUGILITE));
        float spinel = state.is(ORES) ? GemPerks.tool(player, Gem.SPINEL) : 0;
        if (spinel > 0 && ModEventHandlers.isFirstBlock(pos)) GemSight.showOre(player, pos, state, spinel);
        float heliodor = GemPerks.tool(player, Gem.HELIODOR);
        if (heliodor > 0 && ++memory.minedForLight >= 8 / heliodor && level.getBlockState(pos).isAir() && level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos) < 8) {
            memory.minedForLight = 0;
            level.setBlockAndUpdate(pos, ModGems.LIGHT.defaultBlockState().setValue(GemLightBlock.LASTING, true));
        }
        if (GemPerks.tool(player, Gem.CARBONADO) > 0) tool.hurtAndBreak(1, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        if (harvested && !silk && state.is(ORES) && level.getBlockState(pos).isAir() && level.getRandom().nextFloat() < 0.15f * GemPerks.tool(player, Gem.OPAL)) {
            level.setBlock(pos, state, Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.BLOCKS, 1, 1.3f);
        }
    }

    private static void mendArmor(ServerPlayer player, float points) {
        if (points <= 0) return;
        for (var slot : new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
            ItemStack piece = player.getItemBySlot(slot);
            if (piece.getDamageValue() > 0) {
                repair(piece, Math.round(points));
                return;
            }
        }
    }

    private static void replant(ServerLevel level, BlockPos pos, BlockState state) {
        BlockState plant = null;
        if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
            plant = crop.getStateForAge(0);
        } else if (state.is(BlockTags.LOGS) && (level.getBlockState(pos.above()).is(BlockTags.LOGS) || level.getBlockState(pos.above()).is(BlockTags.LEAVES))) {
            plant = sapling(state);
        }
        if (plant != null && level.getBlockState(pos).isAir() && plant.canSurvive(level, pos)) level.setBlock(pos, plant, Block.UPDATE_ALL);
    }

    private static BlockState sapling(BlockState log) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(log.getBlock());
        String wood = id.getPath().replaceFirst("^stripped_", "").replaceFirst("_(log|wood|stem|hyphae)$", "");
        for (String kind : new String[]{"_sapling", "_propagule", "_fungus"}) {
            var plant = BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath(id.getNamespace(), wood + kind));
            if (plant.isPresent()) return plant.get().defaultBlockState();
        }
        return null;
    }

    private static List<BlockPos> extraBlocks(ServerLevel level, ServerPlayer player, GemPerks.State memory, BlockPos pos, BlockState state) {
        List<BlockPos> wanted = new ArrayList<>();
        float topaz = GemPerks.tool(player, Gem.TOPAZ), galena = GemPerks.tool(player, Gem.GALENA);
        float hematite = GemPerks.tool(player, Gem.HEMATITE), agate = GemPerks.tool(player, Gem.AGATE);
        for (int i = 1; i <= 2 * hematite; i++) wanted.add(pos.below(i));
        if (agate > 0) {
            Direction side = player.getDirection().getClockWise();
            for (int i = 1; i <= Math.round(agate); i++) {
                wanted.add(pos.relative(side, i));
                wanted.add(pos.relative(side, -i));
            }
        }
        if (topaz > 0 && memory.toolCharged && GemPerks.now() <= memory.chargedUntil) {
            memory.toolCharged = false;
            Direction ahead = player.getNearestViewDirection();
            for (int i = 1; i < 8 * topaz; i++) wanted.add(pos.relative(ahead, i));
            level.playSound(null, pos, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.3f, 1.8f);
        }
        Direction view = player.getNearestViewDirection();
        for (int i = 1; i < Math.round(3 * GemPerks.tool(player, Gem.KYANITE)); i++) wanted.add(pos.relative(view, i));
        for (int i = 1; i <= Math.round(GemPerks.tool(player, Gem.STAUROLITE)); i++) {
            for (Direction side : Direction.values()) {
                if (side.getAxis() != view.getAxis()) wanted.add(pos.relative(side, i));
            }
        }
        float serpentine = player.isShiftKeyDown() ? GemPerks.tool(player, Gem.SERPENTINE) : 0;
        if (serpentine > 0) {
            Direction ahead = player.getDirection();
            int slope = player.getXRot() < -20 ? 1 : -1;
            for (int i = 0; i < 8 * serpentine; i++) {
                for (int height = 0; height < 3; height++) wanted.add(pos.relative(ahead, i).above(slope * i + height));
            }
            wanted.remove(pos);
        }
        if (GemPerks.tool(player, Gem.VULCANITE) > 0 && memory.blastArmed) {
            memory.blastArmed = false;
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                if (!near.equals(pos)) wanted.add(near.immutable());
            }
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.6, 0.6, 0.6, 0);
            level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7f, 1.3f);
        }
        float hardest = Math.max(3, 3 * state.getDestroySpeed(level, pos));
        wanted.removeIf(target -> !canBreak(level, player, target, hardest));
        if (galena > 0 && state.getBlock() instanceof FallingBlock) {
            for (int i = 1; i < 16 * galena && level.getBlockState(pos.above(i)).getBlock() instanceof FallingBlock; i++) wanted.add(pos.above(i));
        }
        return wanted;
    }

    static boolean canBreak(ServerLevel level, ServerPlayer player, BlockPos pos, float hardest) {
        BlockState state = level.getBlockState(pos);
        float hardness = state.getDestroySpeed(level, pos);
        return !state.isAir() && hardness >= 0 && hardness <= hardest && !state.hasBlockEntity()
                && (!state.requiresCorrectToolForDrops() || player.getMainHandItem().isCorrectToolForDrops(state));
    }

    // ---- held ground ----

    private static void hold(ServerLevel level, BlockPos pos) {
        Map<BlockPos, Integer> held = HELD.computeIfAbsent(level.dimension(), key -> new HashMap<>());
        if (held.size() > 4000) held.values().removeIf(until -> until < GemPerks.now());
        held.put(pos.immutable(), GemPerks.now() + HOLD_TIME);
    }

    /** Liquids do not flow into such a place and sand above it does not fall. */
    public static boolean isHeld(Level level, BlockPos pos) {
        Map<BlockPos, Integer> held = level.isClientSide() ? null : HELD.get(level.dimension());
        return held != null && held.getOrDefault(pos, -1) >= GemPerks.now();
    }

    private static void dry(ServerLevel level, BlockPos center, int range) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-range, -range, -range), center.offset(range, range, range))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof LiquidBlock && state.getFluidState().is(FluidTags.WATER)) {
                hold(level, pos);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        hold(level, center);
    }
}
