// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.adapter;

import com.haidan.carpetdan.igny.api.BlockProtocolStateAdapter;
import com.haidan.carpetdan.igny.api.MultiStageBlockProtocolStateAdapter;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

public class FlowerBedBlockProtocolAdapter implements MultiStageBlockProtocolStateAdapter, BlockProtocolStateAdapter {

    private static final Direction[] DIRECTIONS = Direction.values();

    private static final Property<Direction> FACING = net.minecraft.world.level.block.FlowerBedBlock.FACING;
    private static final IntegerProperty AMOUNT = net.minecraft.world.level.block.FlowerBedBlock.AMOUNT;

    private static boolean isTarget(BlockState state) {
        return state.getBlock() instanceof net.minecraft.world.level.block.FlowerBedBlock;
    }

    @Override
    public void igny$setLoopCount(LoopContext ctx) {
        int curAmount = isTarget(ctx.stateClient) ? ctx.stateClient.getValue(AMOUNT) : 0;
        int targetAmount = ctx.stateSchematic.getValue(AMOUNT);

        if (targetAmount > curAmount) {
            ctx.loopCount = targetAmount - curAmount;
        } else {
            ctx.loopCount = 0;
        }
    }

    @Override
    public int igny$toProtocolValueLoop(LoopContext ctx) {
        int facingOrdinal = ctx.stateSchematic.getValue(FACING).ordinal() - 2;
        int maxAmount = ctx.stateSchematic.getValue(AMOUNT) - 1;

        return ((facingOrdinal & 0b0011) << 2) |
        (maxAmount & 0b0011);
    }

    @Override
    public @Nullable BlockState igny$fromProtocolValue(int extraProtocolValue, BlockState fromState, BlockPlaceContext context) {
        int facingOrdinal = ((extraProtocolValue & 0b1100) >>> 2) + 2;
        int maxAmount = (extraProtocolValue & 0b0011) + 1;

        Level world = context.getLevel();
        BlockState blockWorldState = world.getBlockState(context.getClickedPos());

        BlockState newState = fromState;

        if (!isTarget(blockWorldState)) {
            newState = newState.setValue(FACING, DIRECTIONS[facingOrdinal]);
        }

        if (newState.getValue(AMOUNT) > maxAmount) {
            return null;
        }

        return newState;
    }

    @Override
    public int igny$toProtocolValue(int protocolValue, BlockState fromState) {
        return 0;
    }
}
