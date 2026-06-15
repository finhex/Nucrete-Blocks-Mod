package com.nucrete.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * A block that remembers the horizontal direction it was placed facing (like a furnace).
 * Its {@code front} texture points toward the player who placed it.
 */
public class DirectionalBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<DirectionalBlock> CODEC = simpleCodec(DirectionalBlock::new);

    public DirectionalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // face the player: front toward where they're looking from
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }
}
