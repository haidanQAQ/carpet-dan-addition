// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.adapter;

import com.haidan.carpetdan.igny.api.BlockProtocolStateAdapter;
import com.haidan.carpetdan.igny.api.MultiStageBlockProtocolStateAdapter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class VineBlockProtocolAdapter implements MultiStageBlockProtocolStateAdapter, BlockProtocolStateAdapter {

    private static final Direction[] DIRECTIONS =
            Arrays.stream(Direction.values())
                    .filter(d -> d != Direction.DOWN)
                    .toArray(Direction[]::new);

    private static boolean hasDirection(BlockState state, Direction direction) {
        if (!(state.getBlock() instanceof VineBlock)) {
            return false;
        }

        BooleanProperty booleanProperty = VineBlock.getPropertyForFace(direction);
        return state.hasProperty(booleanProperty) && state.getValue(booleanProperty);
    }

    @Override
    public void igny$setLoopCount(LoopContext ctx) {
        List<Integer> requireDirection = new ArrayList<>();
        ctx.data = requireDirection;

        for (int i = 0; i < DIRECTIONS.length; ++i) {
            Direction direction = DIRECTIONS[i];

            if (hasDirection(ctx.stateSchematic, direction) &&
                    !hasDirection(ctx.stateClient, direction)) {
                requireDirection.add(i);
                ++ctx.loopCount;
            }
        }
    }

    @Override
    public int igny$toProtocolValueLoop(LoopContext ctx) {
        @SuppressWarnings("unchecked")
        List<Integer> requireDirection = (List<Integer>) ctx.data;
        int loopIndex = ctx.loopIndex;

        if (loopIndex >= requireDirection.size()) {
            return 0b0111;
        }

        return requireDirection.get(loopIndex) & 0b0111;
    }

    private static @Nullable BlockState withDirection(BlockState state, BlockGetter world, BlockPos pos, Direction direction) {
        BooleanProperty property = VineBlock.getPropertyForFace(direction);
        boolean isVine = state.getBlock() instanceof VineBlock;

        if (isVine && state.getValue(property)) {
            return null;
        }

        if (!VineBlock.isAcceptableNeighbour(world, pos.relative(direction), direction)) {
            return null;
        }

        BlockState baseState = isVine ? state : Blocks.VINE.defaultBlockState();
        return baseState.setValue(property, true);
    }

    @Override
    public @Nullable BlockState igny$fromProtocolValue(int extraProtocolValue, BlockState fromState, BlockPlaceContext context) {
        int index = extraProtocolValue & 0b0111;
        if (index >= DIRECTIONS.length) {
            return null;
        }

        Level world = context.getLevel();
        BlockPos blockPos = context.getClickedPos();
        BlockState blockWorldState = world.getBlockState(blockPos);

        return withDirection(blockWorldState, world, blockPos, DIRECTIONS[index]);
    }

    @Override
    public int igny$toProtocolValue(int protocolValue, BlockState fromState) {
        return 0;
    }
}
