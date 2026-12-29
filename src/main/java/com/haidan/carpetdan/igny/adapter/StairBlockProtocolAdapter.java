// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.adapter;

import com.haidan.carpetdan.igny.api.BlockProtocolStateAdapter;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import org.jetbrains.annotations.Nullable;

public class StairBlockProtocolAdapter implements BlockProtocolStateAdapter {

    private static final Direction[] DIRECTIONS = Direction.values();

    @Override
    public int igny$toProtocolValue(int protocolValue, BlockState fromState) {
        int facingOrdinal = fromState.getValue(StairBlock.FACING).ordinal() - 2;
        int halfOrdinal = fromState.getValue(StairBlock.HALF).ordinal();
        int shapeOrdinal = fromState.getValue(StairBlock.SHAPE).ordinal();
        return (facingOrdinal & 0b0000_0011) |
        (halfOrdinal & 0b0000_0001) << 2 |
        (shapeOrdinal & 0b0000_0111) << 3;
    }

    @Override
    public @Nullable BlockState igny$fromProtocolValue(int extraProtocolValue, BlockState fromState, BlockPlaceContext context) {
        int facingOrdinal = (extraProtocolValue & 0b0000_0011) + 2;
        int halfOrdinal = (extraProtocolValue & 0b0000_0100) >>> 2;
        int shapeOrdinal = (extraProtocolValue & 0b0011_1000) >>> 3;
        if (shapeOrdinal >= StairsShape.values().length) return fromState;
        return fromState
                .setValue(StairBlock.FACING, DIRECTIONS[facingOrdinal])
                .setValue(StairBlock.HALF, Half.values()[halfOrdinal])
                .setValue(StairBlock.SHAPE, StairsShape.values()[shapeOrdinal]);
    }
}
