package com.libri.block;

import com.libri.LibriMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.BiConsumer;

/**
 * Rotatable workstation whose model is slightly taller than a block, so the space above must stay free.
 */
public class WorkstationBlock extends HorizontalDirectionalBlock {
    /** Blocks that refuse to have another block placed on top; enforced by BlockItemMixin. */
    public static final TagKey<Block> NO_BLOCK_ABOVE = TagKey.create(Registries.BLOCK,
            Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "no_block_above"));

    private final VoxelShape shape;
    private final BiConsumer<ServerPlayer, ContainerLevelAccess> openMenu;

    public WorkstationBlock(Properties settings, VoxelShape shape, BiConsumer<ServerPlayer, ContainerLevelAccess> openMenu) {
        super(settings);
        this.shape = shape;
        this.openMenu = openMenu;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        if (!context.getLevel().getBlockState(above).canBeReplaced()) {
            return null;
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            openMenu.accept(serverPlayer, ContainerLevelAccess.create(level, pos));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
}
