package com.libri.gem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The light of heliodor: one goes with the player and dies out behind them, the other is a small flame that stays. */
public class GemLightBlock extends Block {
    public static final BooleanProperty LASTING = BooleanProperty.create("lasting");
    private static final VoxelShape FLAME = Block.box(6, 6, 6, 10, 10, 10);
    private static final int LIFE = 15;

    public GemLightBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LASTING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LASTING);
    }

    static void shine(ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).isAir()) return;
        level.setBlock(pos, ModGems.LIGHT.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, ModGems.LIGHT, LIFE);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LASTING)) return;
        boolean needed = level.players().stream().anyMatch(player -> !player.isSpectator() && BlockPos.containing(player.getEyePosition()).equals(pos) && GemPerks.armor(player, Gem.HELIODOR) > 0);
        if (needed) {
            level.scheduleTick(pos, this, LIFE);
        } else {
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LASTING)) level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5, pos.getY() + 0.45, pos.getZ() + 0.5, 0, 0.002, 0);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(LASTING) ? FLAME : Shapes.empty();
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return true;
    }
}
