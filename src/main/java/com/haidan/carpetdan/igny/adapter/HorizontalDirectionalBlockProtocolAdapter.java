// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.adapter;

import com.haidan.carpetdan.igny.api.BlockProtocolStateAdapter;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class HorizontalDirectionalBlockProtocolAdapter implements BlockProtocolStateAdapter {

    @Override
    public int igny$toProtocolValue(int protocolValue, BlockState fromState) {
        Direction facing = fromState.getValue(HorizontalDirectionalBlock.FACING);
        return switch (facing) {
            case NORTH -> 0b0000;
            case EAST -> 0b0001;
            case SOUTH -> 0b0010;
            case WEST -> 0b0011;
            default -> 0b0000;
        };
    }

    @Override
    public @Nullable BlockState igny$fromProtocolValue(int extraProtocolValue, BlockState fromState, BlockPlaceContext context) {
        int directionIndex = extraProtocolValue & 0b0011;

        Direction facing = switch (directionIndex) {
            case 0 -> Direction.NORTH;
            case 1 -> Direction.EAST;
            case 2 -> Direction.SOUTH;
            case 3 -> Direction.WEST;
            default -> Direction.NORTH;
        };

        return fromState.setValue(HorizontalDirectionalBlock.FACING, facing);
    }
}
